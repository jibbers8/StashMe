// Held Breath: core simulation. Pure functions over a plain JSON state. No DOM, no Date, no Math.random.
// Coordinates: x right, y DOWN, floor at y = 0 (so standing fighters have y = 0 at the feet, airborne y < 0).
import { sind, cosd, clamp, approach, sign, overlap, len } from './math.js';
import { FIGHTERS, OBJECTS, findReaction } from './registry.js';
import { COMMON } from './common.js';
import { tickFloor, floorAt, friction, traction, verb, FL, CELLS } from './chem.js';
import { setMods, modTick, modMove, modDmg, modHit, modParry, inPlay } from './mods.js'; // mods

export const C = {
  TPS: 60, HALF: 640, CEIL: -620, GRAV: 0.62, MAXFALL: 17, FW: 34, FH: 92, HP: 1000,
  SPIRIT: 300, BREATH: 3, RUPTURE: 100, POISE: 100, LIMIT: 5400, SOON: 18, LIFE: 0.64, DEEP: 0.36, START: 130, MAXOBJ: 40,
};

// ───────────────────────── state ─────────────────────────
function mkFighter(i, kind) {
  const d = FIGHTERS[kind];
  const hp = Math.round(((d.hp || C.HP) * C.LIFE) / 10) * 10; // C.LIFE sets how long every fight lasts
  const f = {
    i, kind, x: i ? C.START : -C.START, y: 0, vx: 0, vy: 0, face: i ? -1 : 1,
    hp, maxhp: hp, spirit: 100, breath: 2, breathT: 0, rupture: C.RUPTURE, poise: C.POISE,
    st: 'idle', m: null, t: 0, p: {}, fe: 0, iasa: 0, hitMask: 0, hitOk: 0, blkOk: 0, pend: null,
    stun: 0, tumble: 0, kd: 0, inv: 0, combo: 0, comboDmg: 0, used: {}, splat: 0,
    dix: 0, diy: 0, air: 0, airOpts: d.airOpts || 2, ground: 1, on: 0,
    fx: { wet: 0, burn: 0, chill: 0, frozen: 0, root: 0, slow: 0 },
    q: null, retreat: 0, stale: 0, paid: 0, brace: 0, gd: null, res: d.init ? d.init() : {},
  };
  return f;
}
/** goes up whenever the same choices could lead to a different fight: codes and online partners must agree on it */
export const RULES = 2;
export function createMatch({ a, b, seed = 1, stage = 0, mods }) {
  const s = {
    v: RULES, tick: 0, turn: 0, rng: seed | 0, stage, stop: 0, over: 0, win: -1, nid: 1,
    f: [mkFighter(0, a), mkFighter(1, b)], o: [], ev: [], want: [],
    fl: new Array(CELLS).fill(0), ft: new Array(CELLS).fill(0),
  };
  if (mods) setMods(s, mods); // mods
  return s;
}
export function clone(v) {
  if (v === null || typeof v !== 'object') return v;
  if (Array.isArray(v)) { const n = v.length, r = new Array(n); for (let i = 0; i < n; i++) r[i] = clone(v[i]); return r; }
  const r = {}; for (const k in v) r[k] = clone(v[k]); return r;
}
/** 32-bit hash of the state (events excluded): used to detect desync between two machines */
export function hash(s) {
  const str = JSON.stringify(s, (k, v) => (k === 'ev' ? undefined : v));
  let h = 0x811c9dc5;
  for (let i = 0; i < str.length; i++) { h ^= str.charCodeAt(i); h = Math.imul(h, 0x01000193); }
  return h >>> 0;
}

// ───────────────────────── helpers offered to content ─────────────────────────
export const foe = (s, f) => s.f[1 - f.i];
export const emit = (s, type, d) => { s.ev.push(Object.assign({ e: type }, d)); };
export const moveOf = (f) => (f.m ? moveDef(f, f.m) : null);
Object.setPrototypeOf(COMMON, null);
export const moveDef = (f, id) => FIGHTERS[f.kind].byId[id] || COMMON[id];
export const allMoves = (f) => FIGHTERS[f.kind].moves;
/** direction vector for a facing-relative angle: 0 = forward, 90 = straight up */
export const aim = (f, deg) => [cosd(deg) * f.face, -sind(deg)];
export const grounded = (f) => f.ground === 1;

export function spawn(s, k, props) {
  const D = OBJECTS[k]; if (!D) throw new Error('no object ' + k);
  const o = {
    id: s.nid++, k, own: -1, x: 0, y: 0, w: D.w || 20, h: D.h || 20, vx: 0, vy: 0, t: 0, life: D.life ?? 0,
    hp: D.hp ?? 0, dead: 0, mask: 0, cd: {}, d: {}, ...props,
  };
  if (D.max) { // oldest of the same owner makes room
    const mine = s.o.filter((q) => q.k === k && q.own === o.own && !q.dead);
    if (mine.length >= D.max) kill(s, mine[0], 'limit');
  }
  s.o.push(o);
  if (D.init) D.init(s, o);
  emit(s, 'spawn', { k, x: o.x, y: o.y, own: o.own, id: o.id });
  return o;
}
export function kill(s, o, why = 'gone') {
  if (o.dead) return; o.dead = 1;
  const D = OBJECTS[o.k]; if (D.gone) D.gone(s, o, why);
  emit(s, 'gone', { k: o.k, x: o.x, y: o.y, w: o.w, h: o.h, why, own: o.own });
}
export const isSolid = (o) => { const D = OBJECTS[o.k]; return !o.dead && (typeof D.solid === 'function' ? D.solid(o) : D.solid); };
export const matOf = (o) => { const D = OBJECTS[o.k]; return typeof D.mat === 'function' ? D.mat(o) : D.mat; };
export const objs = (s, k, own) => s.o.filter((o) => !o.dead && o.k === k && (own === undefined || o.own === own));
/** nearest live object matching pred, measured from (x,y) */
export function nearest(s, x, y, pred, max = 1e9) {
  let best = null, bd = max;
  for (const o of s.o) { if (o.dead || !pred(o)) continue; const d = len(o.x - x, o.y - y); if (d < bd) { bd = d; best = o; } }
  return best;
}
export const status = (s, f, name, ticks) => { if (f.fx[name] < ticks) { if (!f.fx[name]) emit(s, 'status', { i: f.i, n: name, x: f.x, y: f.y - 46 }); f.fx[name] = ticks; } };
export function gain(f, spirit) { if (!f.stale) f.spirit = clamp(f.spirit + spirit, 0, C.SPIRIT); }
export function giveBreath(s, f, n = 1) { const b = f.breath; f.breath = clamp(f.breath + n, 0, C.BREATH); if (f.breath > b) emit(s, 'breath', { i: f.i }); }
/** force a fighter into another of its moves right now (for counters and follow-ups) */
export function force(s, f, id, p = {}) { startMove(s, f, id, p, 0); }
export function toIdle(f) { f.st = 'idle'; f.m = null; f.t = 0; f.fe = 0; f.pend = null; }

// ───────────────────────── turns ─────────────────────────
// Every move has two clocks. At `iasa` it is over and its owner may act: that is what opens a turn. At the earlier
// `intr` it can be interrupted, but only on a turn somebody else opened. So tempo is earned, yet both sides keep deciding.
// Modes: 'free' may pick any move; 'feint' may keep or drop the current move; 'late' is committed recovery and may pay
// a Breath to stop; 'stun' picks Sway, Brace or Rupture; 'busy' has nothing to choose.
export const ready = (f) => f.st === 'idle' || (f.st === 'move' && f.t >= f.iasa);
export function intrOf(f) {
  const m = moveOf(f); if (!m) return 0;
  if (typeof m.intr === 'function') return m.intr(f);
  if (m.intr !== undefined) return m.intr;
  if (m.cat === 'super') return f.iasa;
  return Math.min(f.iasa, m.startup + m.active + Math.ceil(m.recovery * 0.5));
}
/** Ticks until this fighter may begin something new on a turn that the other one opened: 0 is now, Infinity is not foreseeable.
 *  A move counts from the end of its dangerous part, so nobody plans past an attack that has yet to land. */
export function waitOf(f) {
  if (ready(f)) return 0; const ice = f.fx.frozen > 0 ? f.fx.frozen : 0;
  if (f.st === 'move') { const m = moveOf(f), i = intrOf(f); if (f.t >= i) return ice; return m.cat === 'super' || f.t < m.startup + m.active ? Infinity : i - f.t + ice; }
  if (f.st === 'down') return Math.max(1, 16 - f.t);
  if (f.st === 'block' || (f.st === 'hit' && (f.ground || !(f.tumble || f.kd)))) return Math.max(1, f.stun) + (f.st === 'hit' ? ice : 0);
  return Infinity;
}
/** Close enough to being free to choose together with the other one: the choice waits in `f.q` and begins on the very tick the
 *  body is ready, so tempo is worth exactly what it was, but the slower side can no longer look first and answer afterwards. */
export const soon = (f) => waitOf(f) <= C.SOON;
export function modeOf(s, f) {
  if (ready(f)) return 'free';
  if (ready(foe(s, f)) && soon(f)) return 'free';
  if (f.st === 'move') {
    const m = moveOf(f);
    if (!ready(foe(s, f))) return 'busy';
    if (f.t >= intrOf(f)) return 'free';
    if (f.fe && f.t < m.startup) return 'feint';
    if (f.t >= m.startup + m.active && f.breath > 0 && m.cat !== 'super' && !m.nolate) return 'late';
    return 'busy';
  }
  return f.st === 'hit' || f.st === 'block' || f.st === 'down' ? 'stun' : 'busy';
}
/** a turn is open when nobody is mid-hitstop and at least one fighter can act */
export function isOpen(s) {
  if (s.over || s.stop > 0) return false;
  return ready(s.f[0]) || ready(s.f[1]);
}
/** '' when legal, otherwise a short reason */
/** `now`: judge a choice that was made early at the moment it begins */
export function why(s, i, id, now = 0) {
  const f = s.f[i], mode = now ? 'free' : modeOf(s, f), m = moveDef(f, id);
  if (!m) return 'Unknown move';
  if (s.mods && !inPlay(s, f, id)) return 'Not part of a quick duel'; // mods
  if (id === 'keep') return mode === 'feint' || mode === 'late' || mode === 'busy' || mode === 'stun' ? '' : 'You are free to act';
  if (id === 'rupture') return f.st !== 'hit' && f.st !== 'block' ? 'Only while being hit' : f.rupture < C.RUPTURE ? 'Rupture is not ready' : f.fx.frozen ? 'Frozen' : '';
  if (id === 'brace') return f.st === 'hit' ? '' : 'Only while being hit';
  if (id === 'exhale') return mode === 'late' ? '' : 'Only in recovery';
  if (mode !== 'free' && mode !== 'feint') return 'Busy';
  if (m.hidden) return 'Follow-up only';
  if (m.air === 'g' && !f.ground) return 'Ground only';
  if (m.air === 'a' && f.ground) return 'Air only';
  if (m.airCost && !f.ground && f.airOpts < m.airCost) return 'No air actions left';
  if (m.cost) {
    if (m.cost.spirit && f.spirit < m.cost.spirit) return 'Needs ' + m.cost.spirit + ' Spirit';
    if (m.cost.breath && f.breath < m.cost.breath) return 'Needs ' + m.cost.breath + ' Breath';
  }
  if (f.fx.root > 0 && m.cat === 'move' && !m.rootOk) return 'Feet are stuck';
  if (m.can) { const r = m.can(s, f, foe(s, f)); if (r !== true) return r || 'Not now'; }
  return '';
}
export function legal(s, i) {
  const f = s.f[i], out = [];
  for (const m of allMoves(f)) if (!m.hidden) out.push({ id: m.id, why: why(s, i, m.id) });
  for (const id of ['keep', 'brace', 'rupture', 'exhale']) out.push({ id, why: why(s, i, id) });
  return out;
}
/** default value of every parameter; `s` allows context-dependent defaults */
export function defaults(s, i, id) {
  const f = s.f[i], m = moveDef(f, id), p = {};
  for (const q of m.params) {
    const d = typeof q.def === 'function' ? q.def(s, f, foe(s, f)) : q.def;
    if (q.type === 'aim') { p[q.id] = d ?? 0; if (q.pow) p[q.id + 'r'] = q.powDef ?? 70; }
    else if (q.type === 'pad') { p[q.id + 'x'] = d ? d[0] : 0; p[q.id + 'y'] = d ? d[1] : 0; }
    else p[q.id] = d ?? q.min ?? 0;
  }
  return p;
}
/** clamps every parameter into range, so a hostile or stale peer cannot send nonsense */
export function sanitize(s, i, act) {
  const f = s.f[i], int = (v, a, b, d) => { v = Math.round(Number(v)); return Number.isFinite(v) ? clamp(v, a, b) : d; };
  const mode = modeOf(s, f);
  let id = act && typeof act.m === 'string' ? act.m : '';
  if (!id || !moveDef(f, id) || why(s, i, id)) id = mode === 'free' ? 'wait' : 'keep';
  const m = moveDef(f, id), dflt = defaults(s, i, id), src = (act && act.m === id && act.p) || {}, p = {};
  for (const q of m.params) {
    if (q.type === 'aim') {
      p[q.id] = int(src[q.id], q.min ?? -180, q.max ?? 180, dflt[q.id]);
      if (q.pow) p[q.id + 'r'] = int(src[q.id + 'r'], q.powMin ?? 0, 100, dflt[q.id + 'r']);
    } else if (q.type === 'pad') { for (const k of ['x', 'y']) p[q.id + k] = int(src[q.id + k], -100, 100, dflt[q.id + k]); }
    else if (q.type === 'toggle') p[q.id] = int(src[q.id], 0, 1, dflt[q.id]);
    else if (q.type === 'choice') p[q.id] = int(src[q.id], 0, q.opts.length - 1, dflt[q.id]);
    else p[q.id] = int(src[q.id], q.min, q.max, dflt[q.id]);
  }
  const A = act || {};
  return { m: id, p, dx: int(A.dx, -100, 100, 0), dy: int(A.dy, -100, 100, 0), fe: A.fe && f.breath > (m.cost?.breath || 0) && canFeint(m) ? 1 : 0 };
}
export const canFeint = (m) => m.cat !== 'move' && m.cat !== 'guard' && m.cat !== 'super' && m.cat !== 'sys' && !m.nofeint;

function startMove(s, f, id, p, fe) {
  const m = moveDef(f, id), o = foe(s, f);
  f.st = 'move'; f.m = id; f.t = 0; f.p = p; f.fe = fe ? 1 : 0; f.iasa = m.iasa; f.hitMask = 0; f.hitOk = 0; f.blkOk = 0; f.pend = null; f.paid = 0;
  if (!m.keepFace && Math.abs(o.x - f.x) > 2) f.face = sign(o.x - f.x);
  if (m.cost) {
    if (m.cost.spirit) f.spirit -= m.cost.spirit;
    if (m.cost.breath) f.breath -= m.cost.breath;
  }
  if (m.airCost && !f.ground) f.airOpts -= m.airCost;
  if (typeof m.len === 'function') f.iasa = m.len(s, f); // variable-length moves
  if (m.start) m.start(s, f, o);
  emit(s, 'move', { i: f.i, m: id, cat: m.cat, x: f.x, y: f.y });
  if (m.cat === 'super') emit(s, 'super', { i: f.i, m: id, x: f.x, y: f.y });
  if (s.mods) modMove(s, f, m); // mods
}
/** Apply both players' choices. acts[i] may be null for a player with nothing to choose. */
export function commit(s, acts) {
  const use = [0, 1].map((i) => sanitize(s, i, acts[i]));
  s.turn++; s.ev = [];
  for (const i of [0, 1]) {
    const f = s.f[i], a = use[i];
    f.dix = a.dx; f.diy = a.dy; f.brace = 0; f.q = null;
    if (a.m === 'keep') { f.fe = 0; continue; }
    if (a.m === 'brace') { f.brace = 1; f.dix = f.diy = 0; continue; }
    if (a.m === 'rupture') continue; // below: the blast must meet moves that have already begun, whoever sits in which seat
    if (a.m === 'exhale') { f.breath--; toIdle(f); f.vx *= 0.4; startMove(s, f, 'exhale', {}, 0); continue; }
    if (waitOf(f) > 0) { f.q = { m: a.m, p: { ...a.p }, fe: a.fe, a: s.turn }; continue; }
    if (a.fe) f.breath--;
    startMove(s, f, a.m, { ...a.p }, a.fe); f.paid = a.fe; // a copy: moves may edit f.p, and the returned action is the log
  }
  const burst = [0, 1].filter((i) => use[i].m === 'rupture'); for (const i of burst) s.f[i].inv = 26; for (const i of burst) rupture(s, s.f[i]);
  return use;
}
/** a choice made a little early begins as soon as the body allows; if it is no longer possible, a fresh turn opens instead */
function begin(s, f) {
  const q = f.q; if (!q || waitOf(f) > 0 || f.hp <= 0) return; f.q = null;
  if (why(s, f.i, q.m, 1)) return;
  const fe = q.fe && f.breath > (moveDef(f, q.m).cost?.breath || 0) ? 1 : 0; if (fe) f.breath--;
  startMove(s, f, q.m, q.p, fe); f.paid = fe;
}
function rupture(s, f) {
  const o = foe(s, f); o.q = f.q = null;
  f.rupture = 0; f.combo = 0; f.comboDmg = 0; f.used = {}; f.stun = 0; f.splat = 0;
  startMove(s, f, 'rupture', {}, 0); f.inv = 26; f.vx = 0; f.vy = f.ground ? 0 : -4;
  if (len(o.x - f.x, o.y - f.y) < 170 && !(o.inv > 0)) {
    o.st = 'hit'; o.m = null; o.stun = 24; o.tumble = 1; o.kd = 0; o.ground = 0; o.vx = sign(o.x - f.x) * 9; o.vy = -6; o.t = 0; o.fe = 0;
  }
  for (const q of s.o) if (!q.dead && !isSolid(q) && q.own !== f.i && !OBJECTS[q.k].zone && len(q.x - f.x, q.y - f.y) < 170) kill(s, q, 'burst');
  s.stop = 10; emit(s, 'rupture', { i: f.i, x: f.x, y: f.y - 46 });
}

// ───────────────────────── hits ─────────────────────────
// hit = { dmg, stun, block, kb:[x,y], h:'mid'|'high'|'low'|'grab', el, stop, kd:0|1, launch:0|1, tumble, chip,
//         guard, wall:0|1, status:{name:ticks}, unblock, onHit(s,atk,vic,hit), g (group id) }
export const hurtbox = (f) => {
  const low = f.st === 'down' || (f.m && moveOf(f).low && f.t >= (moveOf(f).low[0] || 0) && f.t <= (moveOf(f).low[1] ?? 99));
  const h = low ? 46 : C.FH; return [f.x, f.y - h / 2, C.FW, h];
};
const inWin = (w, t) => w && t >= w[0] && t <= w[1];
export const hitActive = (h, t) => t >= h.at[0] && t <= h.at[1];
export const moveHits = (s, f, m) => (typeof m.hits === 'function' ? m.hits(s, f, foe(s, f)) : m.hits) || [];
export function hitRect(f, h) { return [f.x + h.box[0] * f.face, f.y + h.box[1], h.box[2], h.box[3]]; }

/** 0 open, 1 blocked, 2 perfect, -1 blocked at the wrong height. Block stun keeps the guard that earned it. */
export function guarding(f, h, srcX) {
  if (h.h === 'grab' || h.unblock) return 0;
  const m = moveOf(f), held = f.st === 'block' ? f.gd : null;
  const g = held || (m && m.guard ? (typeof m.guard === 'function' ? m.guard(f) : m.guard) : null);
  if (!g || (!held && (f.t < g.from || f.t > g.to))) return 0;
  if (!g.around && Math.abs(srcX - f.x) > 4 && sign(srcX - f.x) !== f.face) return 0; // cross-up
  if ((g.level === 'high' && h.h === 'low') || (g.level === 'low' && h.h === 'high')) return -1; // wrong height: a shaky block
  return g.read !== undefined && Math.abs(f.t - g.read) <= 2 ? 2 : 1;
}
/** Land hit h on fighter v. src: {i: attacker index or -1, x: source x, dir: push direction, o: object} */
/** one opening should never decide a match: past C.DEEP of a full bar, a combo keeps only a quarter of its damage */
const taper = (v, dmg) => { const over = v.comboDmg + dmg - C.DEEP * v.maxhp; return over > 0 ? Math.round(dmg - Math.min(dmg, over) * 0.75) : dmg; };
export function strike(s, v, h, src) {
  const a = src.i >= 0 && src.i !== v.i ? s.f[src.i] : null, m = moveOf(v), dir = src.dir || (a ? a.face : 1);
  if (v.hp <= 0 || v.inv > 0 || (m && inWin(m.inv, v.t)) || v.st === 'down') return 'miss';
  if (h.h === 'grab') {
    if ((!v.ground && !h.airgrab) || v.st === 'hit' || v.st === 'block' || v.st === 'held') return 'miss';
  }
  if (m && m.counter && v.st === 'move') { const r = m.counter(s, v, a, h, src); if (r) return r; }
  const hx = v.x - dir * 10, hy = v.y - 52;
  let g = guarding(v, h, src.x);
  // eight moves leave no room for high and low
  if (g < 0 && s.mods && s.mods.q && !s.mods.all) g = 1; // mods
  if (g) {
    const perfect = g === 2, shaky = g === -1;
    if (v.st !== 'block') { const G = typeof m.guard === 'function' ? m.guard(v) : m.guard; v.gd = { level: G.level || '', around: G.around ? 1 : 0 }; }
    v.hitSrc = src.x; v.st = 'block'; v.m = null; v.t = 0; v.fe = 0; v.q = null;
    v.stun = perfect ? 3 : (h.block ?? Math.round((h.stun || 16) * 0.7)) + (shaky ? 5 : 0);
    v.vx = perfect ? 0 : dir * (h.push ?? 4.5); if (v.ground) v.vy = 0;
    if (perfect) { giveBreath(s, v); gain(v, 20); if (a && !src.o) { a.iasa += 8; a.vx = -dir * 3; } }
    else {
      v.hp = Math.max(1, v.hp - (h.chip ?? Math.round((h.dmg || 0) * 0.08)) * (shaky ? 3 : 1));
      v.poise -= (h.guard ?? Math.round(14 + (h.dmg || 0) * 0.2)) * (shaky ? 2 : 1);
      gain(v, 5); if (a) gain(a, 4);
      if (v.poise <= 0) { v.poise = C.POISE; v.gd = null; v.st = 'hit'; v.stun = 40; v.tumble = 0; emit(s, 'crush', { i: v.i, x: hx, y: hy }); }
    }
    if (a && !src.o) { a.blkOk = 1; refund(s, a); }
    s.stop = Math.max(s.stop, perfect ? 9 : 5); touchContact(s);
    if (perfect && s.mods) modParry(s, a, v, h, src); // mods
    emit(s, perfect ? 'perfect' : 'block', { i: v.i, x: hx, y: hy, el: h.el, dir, shaky: shaky ? 1 : 0 });
    return perfect ? 'perfect' : 'block';
  }
  const arm = m && v.st === 'move' && (typeof m.armor === 'function' ? m.armor(v) : m.armor);
  if (arm && h.h !== 'grab' && inWin(arm, v.t) && (h.dmg || 0) <= (arm[2] ?? 999)) {
    const d = Math.round((h.dmg || 0) * 0.6); v.hp = Math.max(1, v.hp - d); s.stop = Math.max(s.stop, 5);
    if (a && !src.o) a.hitOk = 1;
    emit(s, 'armor', { i: v.i, x: hx, y: hy, dmg: d, el: h.el }); return 'armor';
  }
  const ctr = v.st === 'move' && m && m.cat !== 'move' && m.cat !== 'sys' && v.t < m.startup + m.active;
  const fresh = v.st !== 'hit'; if (fresh) { v.combo = 0; v.comboDmg = 0; v.used = {}; v.splat = 0; }
  const n = v.combo, key = src.key || (a && a.m) || 'x', rep = v.used[key] || 0;
  const q = Math.max(0, 1 - n / 10), scale = (0.16 + 0.84 * q * q) * Math.max(0.4, 1 - 0.2 * rep) * (v.brace ? 0.65 : 1);
  let dmg = Math.round((h.dmg || 0) * scale * (ctr ? 1.1 : 1) * (v.stale ? 1.2 : 1) * (a && a.stale ? 0.85 : 1));
  dmg = taper(v, dmg);
  if (h.dmg) dmg = Math.max(1, dmg);
  if (s.mods) dmg = modDmg(s, a, v, h, src, dmg, ctr, fresh); // mods
  v.hp = Math.max(0, v.hp - dmg); v.combo++; v.comboDmg += dmg; v.used[key] = rep + 1;
  const airborne = !v.ground || h.launch;
  v.stun = Math.max(6, Math.round((h.stun ?? 18) * Math.max(0.4, 1 - 0.045 * n - 0.12 * rep)) + (ctr ? 2 : 0) + (v.brace ? 4 : 0));
  v.st = 'hit'; v.m = null; v.t = 0; v.fe = 0; v.q = null; v.air = 0; v.kd = h.kd ? 1 : 0; v.tumble = h.tumble || h.launch ? 1 : 0; v.hitSrc = src.x;
  const kb = h.kb || [4, 0], di = 1.2 + Math.min(4, n * 0.4); // Sway grows with the combo: that is what ends it
  v.brace = 0;
  v.vx = kb[0] * dir + (v.dix / 100) * di; v.vy = airborne ? kb[1] + (v.diy / 100) * di : 0;
  if (airborne) { if (!h.launch && kb[1] === 0) v.vy = -3.2; v.ground = 0; v.on = 0; }
  v.wallOk = h.wall ? 1 : 0;
  if (Math.abs(src.x - v.x) > 2) v.face = sign(src.x - v.x);
  if (h.status) for (const k in h.status) status(s, v, k, h.status[k]);
  gain(v, dmg * 0.22); v.rupture = Math.min(C.RUPTURE, v.rupture + dmg * 0.12);
  if (a) { gain(a, dmg * 0.42 + 2); if (!src.o) { a.hitOk = 1; refund(s, a); } if (fresh) giveBreath(s, a); }
  const big = clamp(Math.round(4 + (h.dmg || 0) / 14) + (ctr ? 3 : 0), 4, 16);
  s.stop = Math.max(s.stop, h.stop ?? big); touchContact(s);
  emit(s, 'hit', { i: v.i, by: src.i, x: hx, y: hy, dmg, dir, el: h.el, ctr: ctr ? 1 : 0, n: v.combo, big });
  if (h.onHit) h.onHit(s, a, v, h);
  if (s.mods) modHit(s, a, v, h, src, dmg, ctr, fresh); // mods
  if (v.hp <= 0) { v.ground = 0; v.vy = Math.min(v.vy, -7); v.stun = 999; v.tumble = 1; s.stop = 22; emit(s, 'ko', { i: v.i, x: v.x, y: v.y - 46, dir }); }
  return 'hit';
}
/** a declared feint is paid back when the move makes contact: engaging is never punished */
function refund(s, a) { if (a.paid) { a.paid = 0; giveBreath(s, a); } }
const touchContact = (s) => { for (const f of s.f) f.retreat = Math.max(0, f.retreat - 90); };

/** A solid between the two fighters stops a melee hit or a grab at its height; breaking it opens the way for later ticks. */
export function walled(s, f, v, h) {
  if (h.pierce) return false;
  const y = f.y + h.box[1];
  return s.o.some((o) => {
    if (o.dead || !isSolid(o) || (o.x - f.x) * (o.x - v.x) >= 0) return false;
    const top = o.y - o.h / 2; return y > top && y < o.y + o.h / 2 && v.y > top + 2 && f.y > top + 2;
  });
}
/** a fighter's hit (or a flying object) meets an object */
export function strikeObj(s, o, f, h) {
  const D = OBJECTS[o.k];
  if (h.verb && D.on && D.on[h.verb]) D.on[h.verb](s, o, h.vpow || 1, { i: f ? f.i : -1, dx: f ? f.face : 0, dy: 0 });
  if (o.dead) return;
  emit(s, 'clack', { x: o.x, y: o.y, k: o.k, el: h.el, mat: matOf(o) });
  if (D.struck && D.struck(s, o, f, h) === true) return;
  if (o.hp > 0) { o.hp -= h.dmg || 0; if (o.hp <= 0) kill(s, o, 'broken'); }
}

// ───────────────────────── one tick ─────────────────────────
export function step(s) {
  s.ev = [];
  if (s.stop > 0) { s.stop--; s.tick++; return s; }
  const [A, B] = s.f;
  for (const f of s.f) advance(s, f);
  for (const o of s.o) if (!o.dead) tickObj(s, o);
  // gather every melee contact first, so a trade is a trade no matter who is player one
  const pend = [];
  for (const f of s.f) {
    if (f.st !== 'move') continue;
    const m = moveOf(f), v = foe(s, f), hs = moveHits(s, f, m);
    for (let k = 0; k < hs.length; k++) {
      const h = hs[k]; if (!hitActive(h, f.t)) continue;
      const bit = 1 << (h.g ?? k), [x, y, w, hh] = hitRect(f, h);
      if (!(f.hitMask & bit)) {
        const [vx, vy, vw, vh] = hurtbox(v);
        if (overlap(x, y, w, hh, vx, vy, vw, vh) && !walled(s, f, v, h)) pend.push({ f, v, h, bit });
      }
      if (h.h !== 'grab') for (const o of s.o) {
        if (o.dead || !OBJECTS[o.k].strikable) continue;
        const c = 'f' + f.i + f.m; if (o.cd[c] > s.tick) continue;
        if (overlap(x, y, w, hh, o.x, o.y, o.w, o.h)) { o.cd[c] = s.tick + 14; strikeObj(s, o, f, h); }
      }
    }
  }
  // strike beats grab; grab against grab is a break
  const gr = pend.filter((p) => p.h.h === 'grab');
  if (gr.length === 2) {
    for (const f of s.f) { f.q = null; f.st = 'block'; f.gd = null; f.m = null; f.t = 0; f.stun = 14; f.vx = -f.face * 6; }
    s.stop = 8; emit(s, 'tech', { x: (A.x + B.x) / 2, y: A.y - 60 }); pend.length = 0;
  }
  const strikes = pend.some((p) => p.h.h !== 'grab');
  for (const p of pend) {
    if (p.h.h === 'grab' && strikes) continue;
    if (p.f.hitMask & p.bit) continue; // two boxes of one group on the same tick are one hit
    p.f.hitMask |= p.bit;
    const r = strike(s, p.v, p.h, { i: p.f.i, x: p.f.x, dir: p.h.dir ? p.h.dir * p.f.face : p.f.face, key: p.f.m });
    if (r === 'miss') p.f.hitMask &= ~p.bit;
    else {
      const m = moveOf(p.f);
      if (m && p.f.st === 'move') {
        if (r === 'hit' && m.onHit !== undefined) p.f.iasa = Math.min(p.f.iasa, Math.max(p.f.t + 1, m.onHit));
        if (r === 'block' && m.onBlock !== undefined) p.f.iasa = Math.min(p.f.iasa, Math.max(p.f.t + 1, m.onBlock));
      }
    }
  }
  // object hits against fighters
  for (const o of s.o) {
    if (o.dead) continue; const D = OBJECTS[o.k]; if (!D.hit) continue;
    for (const v of s.f) {
      if (o.dead) break; if (v.i === o.own && !D.hurtsOwner) continue; if (o.mask & (1 << v.i)) continue;
      const [vx, vy, vw, vh] = hurtbox(v); if (!overlap(o.x, o.y, o.w, o.h, vx, vy, vw, vh)) continue;
      const h = D.hit(s, o, v); if (!h) continue;
      const r = strike(s, v, h, { i: o.own, x: h.from ?? o.x - o.vx * 2, dir: h.dir ?? (o.vx ? sign(o.vx) : sign(v.x - o.x)), o, key: o.k });
      if (r !== 'miss') { o.mask |= 1 << v.i; if (D.landed) D.landed(s, o, v, r); }
    }
  }
  react(s);
  fulfil(s);
  for (const f of s.f) physics(s, f);
  tickFloor(s);
  separate(s);
  if (s.o.some((o) => o.dead)) s.o = s.o.filter((o) => !o.dead);
  if (s.o.length > C.MAXOBJ) kill(s, s.o[0], 'limit');
  for (const f of s.f) upkeep(s, f);
  if (s.mods) modTick(s); // mods
  for (const f of s.f) if (f.q) begin(s, f);
  s.tick++;
  if (!s.over) {
    const dead = s.f.filter((f) => f.hp <= 0);
    if (dead.length) { s.over = 1; s.win = dead.length === 2 ? 2 : 1 - dead[0].i; }
    else if (s.tick >= C.LIMIT) { s.over = 2; const a = A.hp / A.maxhp, b = B.hp / B.maxhp; s.win = a === b ? 2 : a > b ? 0 : 1; }
    if (s.over) emit(s, 'over', { win: s.win });
  }
  return s;
}

function advance(s, f) {
  if (f.inv > 0) f.inv--;
  const o = foe(s, f);
  if (f.st === 'move') {
    if (f.fx.frozen > 0) return;
    const m = moveOf(f); f.t++;
    if (m.vel) for (const v of m.vel) if (v[0] === f.t) { if (v[1] !== null) f.vx = v[1] * f.face; if (v[2] !== null && v[2] !== undefined) { f.vy = v[2]; if (v[2] < 0) { f.ground = 0; f.on = 0; } } }
    if (m.tick) m.tick(s, f, o, f.t);
    if (f.m !== m.id || f.st !== 'move') return;
    if (f.t >= Math.max(m.total, typeof m.len === 'function' ? f.iasa : 0)) { if (m.end) m.end(s, f, o); if (f.m === m.id) toIdle(f); }
  } else if (f.st === 'hit' || f.st === 'block') {
    f.t++; if (f.stun > 0) f.stun--;
    if (f.stun <= 0 && f.hp > 0) {
      // a tumble normally lasts until the floor, but wind can hold someone up: after 40 spent ticks they recover in the air
      if (f.st === 'hit' && !f.ground && (f.tumble || f.kd) && ++f.air < 40) return;
      toIdle(f); f.combo = 0;
    }
  } else if (f.st === 'down') { f.t++; if (f.t >= 16 && f.hp > 0) { toIdle(f); f.inv = Math.max(f.inv, 2); f.combo = 0; } }
  else if (f.st === 'held') { f.t++; if (f.t > 90 || o.st !== 'move' || !o.pend) toIdle(f); }
  else f.t++;
}

function physics(s, f) {
  const m = moveOf(f), frozen = f.fx.frozen > 0;
  const floaty = m && m.grav !== undefined && f.st === 'move' ? m.grav : 1;
  if (!f.ground) f.vy = Math.min(C.MAXFALL, f.vy + C.GRAV * (f.st === 'hit' ? 0.86 : 1) * floaty);
  else if (!(m && m.slide && f.st === 'move')) { const fr = f.on ? 0.82 : friction(floorAt(s, f.x)); f.vx *= f.st === 'hit' || f.st === 'block' ? Math.max(0.88, fr) : fr; if (Math.abs(f.vx) < 0.05) f.vx = 0; }
  if (!f.ground && f.st !== 'hit') f.vx *= 0.99;
  if (f.fx.root > 0 && f.ground && f.st !== 'hit') f.vx = 0;
  if (frozen && f.ground) f.vx = 0;
  const px = f.x, py = f.y;
  f.x += f.vx * (f.fx.slow > 0 ? 0.6 : 1) * (f.ground && !f.on && f.st === 'move' ? traction(floorAt(s, f.x)) : 1); f.y += f.vy;
  if (f.y - C.FH < C.CEIL) { f.y = C.CEIL + C.FH; f.vy = Math.max(0, f.vy); }
  // solids
  let stand = 0; const phase = m && m.phase && f.st === 'move';
  if (!phase) for (const o of s.o) {
    if (o.dead || !isSolid(o)) continue;
    const top = o.y - o.h / 2, bot = o.y + o.h / 2, L = o.x - o.w / 2, R = o.x + o.w / 2, hw = C.FW / 2;
    if (f.x + hw <= L || f.x - hw >= R) continue;
    if (f.vy >= o.vy && py <= top + 10 + Math.max(0, -o.vy) && f.y >= top) { f.y = top; stand = o.id; if (Math.abs(o.vx) > 0) f.x += o.vx; continue; }
    if (f.y > top + 2 && f.y - C.FH < bot) {
      const from = px < o.x ? -1 : 1, sp = f.vx - o.vx; f.x = from < 0 ? L - hw : R + hw;
      if (sp * from < 0) { slam(s, f, sp, o); f.vx = o.vx; }
    }
  }
  if (stand) land(s, f, stand); else if (f.y >= 0) { f.y = 0; land(s, f, 0); } else { if (f.ground && f.y < 0) f.ground = 0; f.on = 0; }
  const lim = C.HALF - C.FW / 2;
  if (Math.abs(f.x) > lim) { const sp = f.vx; f.x = lim * sign(f.x); if (sp * f.x > 0) { slam(s, f, sp, null); f.vx = 0; } }
}
/** thrown into a wall or a solid object: once per combo it hurts and holds */
function slam(s, f, sp, o) {
  if (f.st !== 'hit' || Math.abs(sp) < 6.5 || f.splat || f.hp <= 0) return;
  f.splat = 1; const d = taper(f, Math.round(18 + Math.abs(sp) * 2.4));
  f.hp = Math.max(1, f.hp - d); f.comboDmg += d; f.stun = Math.max(f.stun, 22); f.vy = Math.min(f.vy, -2); s.stop = Math.max(s.stop, 8);
  emit(s, 'slam', { i: f.i, x: f.x + sign(sp) * 16, y: f.y - 46, dmg: d, dir: sign(sp), k: o ? o.k : 'wall' });
  if (o) strikeObj(s, o, null, { dmg: 30, el: 'body' });
}
function land(s, f, on) {
  const fell = !f.ground, vy = f.vy; f.vy = 0; f.on = on; f.ground = 1;
  if (!fell) return;
  f.airOpts = FIGHTERS[f.kind].airOpts || 2;
  emit(s, 'land', { i: f.i, x: f.x, y: f.y, v: vy });
  if (f.hp <= 0) { f.st = 'down'; f.t = 0; f.m = null; f.vx *= 0.5; return; }
  if (f.st === 'hit' && (f.tumble || f.kd)) {
    f.st = 'down'; f.t = 0; f.m = null; f.vx = (f.dix / 100) * 9; // Drift doubles as a ground roll
    f.combo = 0; f.splat = 0; emit(s, 'down', { i: f.i, x: f.x, y: f.y });
  } else if (f.st === 'move') {
    const m = moveOf(f);
    if (m.onLand) m.onLand(s, f, foe(s, f), vy);
    else if (m.id === 'wait') f.iasa = Math.min(f.iasa, f.t + 1);
    else if (m.air === 'a' && m.land !== undefined) { f.iasa = Math.min(f.iasa, f.t + m.land); }
  }
}
function separate(s) {
  const [a, b] = s.f; const gone = (f) => f.st === 'down' || f.st === 'held' || (moveOf(f) && moveOf(f).phase);
  if (gone(a) || gone(b) || Math.abs(a.y - b.y) > C.FH * 0.8) return;
  const d = b.x - a.x, need = C.FW - 2 - Math.abs(d); if (need <= 0) return;
  const dir = d === 0 ? (a.face > 0 ? 1 : -1) : sign(d), lim = C.HALF - C.FW / 2;
  a.x = clamp(a.x - (dir * need) / 2, -lim, lim); b.x = clamp(b.x + (dir * need) / 2, -lim, lim);
}

function tickObj(s, o) {
  const D = OBJECTS[o.k]; o.t++;
  if (o.life > 0 && o.t >= o.life) return kill(s, o, 'time');
  if (D.tick) D.tick(s, o);
  if (o.dead) return;
  if (D.grav) o.vy = Math.min(16, o.vy + D.grav);
  o.x += o.vx; o.y += o.vy;
  if (o.y + o.h / 2 >= 0 && !D.zone) {
    if (D.floor) D.floor(s, o); else if (D.grav || o.vy > 0) { o.y = -o.h / 2; o.vy = 0; if (D.fric) o.vx *= D.fric; }
    if (o.dead) return;
  }
  if (Math.abs(o.x) > C.HALF - o.w / 2 && !D.zone) { o.x = (C.HALF - o.w / 2) * sign(o.x); if (D.wall) D.wall(s, o); else if (!isSolid(o)) kill(s, o, 'wall'); else o.vx = 0; }
  if (o.y < C.CEIL - 200) kill(s, o, 'out');
  if (!o.dead && D.touch) for (const f of s.f) {
    const [x, y, w, h] = hurtbox(f); if (overlap(o.x, o.y, o.w, o.h, x, y, w, D.zone ? h + 8 : h)) D.touch(s, o, f);
  }
}
/** materials meet: each overlapping pair looks up a reaction; a pair rests 10 ticks between reactions */
function react(s) {
  const O = s.o;
  for (let i = 0; i < O.length; i++) for (let j = i + 1; j < O.length; j++) {
    const a = O[i], b = O[j]; if (a.dead || b.dead) continue;
    if (!overlap(a.x, a.y, a.w, a.h, b.x, b.y, b.w + 2, b.h + 2)) continue;
    const r = findReaction(matOf(a), matOf(b)); if (!r) continue;
    const c = 'o' + b.id; if (a.cd[c] > s.tick) continue; a.cd[c] = s.tick + 10;
    if (r[1]) r[0](s, b, a); else r[0](s, a, b);
  }
}
/** chemistry leaves requests here so it never has to import content */
function fulfil(s) {
  const W = s.want; if (!W.length) return; s.want = [];
  for (const w of W) {
    if (w[0] === 'steam' && OBJECTS.steam) spawn(s, 'steam', { x: w[1], y: -60, w: 70 + w[2] * 16, h: 110 });
    if (w[0] === 'shock') for (const v of s.f) if (v.ground && !v.on && v.x > w[1] - 10 && v.x < w[2] + 10)
      strike(s, v, { dmg: 40 + 25 * w[3], stun: 26, kb: [1, 0], el: 'bolt', block: 18, unblock: 1 }, { i: w[4], x: v.x, dir: v.i === w[4] ? -v.face : w[4] >= 0 ? s.f[w[4]].face : 1, o: 1, key: 'shock' });
  }
}
function upkeep(s, f) {
  const under = f.ground && !f.on ? floorAt(s, f.x) : 0;
  if (under === FL.FIRE && f.fx.burn < 30 && !(f.inv > 0)) f.fx.burn = 60;
  if (under === FL.WET && f.fx.wet < 60) f.fx.wet = 60;
  const o = foe(s, f), D = FIGHTERS[f.kind];
  for (const k in f.fx) if (f.fx[k] > 0) f.fx[k]--;
  if (f.fx.burn > 0 && s.tick % 12 === 0 && f.hp > 1) f.hp = Math.max(1, f.hp - 2);
  if (f.fx.burn > 0 && f.fx.wet > 0) { f.fx.burn = 0; f.fx.wet = 0; emit(s, 'steam', { x: f.x, y: f.y - 50 }); }
  if (f.poise < C.POISE && s.tick % 6 === 0 && f.st !== 'block') f.poise++;
  if (f.rupture < C.RUPTURE && s.tick % 14 === 0) f.rupture = Math.min(C.RUPTURE, f.rupture + 1);
  if (f.breath < C.BREATH && !f.stale) { if (++f.breathT >= 260) { f.breathT = 0; giveBreath(s, f); } }
  // Stagnation: giving ground without contact makes you brittle and starves your meters
  const away = (f.x - o.x) * f.vx;
  if (away > 0 && Math.abs(f.vx) > 1 && Math.abs(f.x - o.x) > 180 && f.st === 'move') f.retreat += 2; else if (f.retreat > 0 && s.tick % 2) f.retreat--;
  if (f.retreat > 260 && !f.stale) { f.stale = 1; emit(s, 'stale', { i: f.i }); }
  if (f.stale && f.retreat < 60) f.stale = 0;
  if (D.upkeep) D.upkeep(s, f, o);
}

// ───────────────────────── driving ─────────────────────────
/** Run until the next open turn (or the end). Calls each(s) after every tick. */
export function run(s, max = 600, each) {
  let n = 0;
  do { step(s); n++; if (each) each(s); } while (!isOpen(s) && !s.over && n < max);
  return n;
}
/** commit + run in one call. `each` also sees the state right after the commit, which carries the 'move'/'super'/'rupture' events. */
export function playTurn(s, acts, each, max) { const used = commit(s, acts); if (each && s.ev.length) each(s); run(s, max, each); return used; }
/** ticks until this fighter could act if left alone (display only) */
export function freeIn(f) {
  if (f.st === 'idle') return 0; if (f.st === 'move') return Math.max(0, f.iasa - f.t);
  if (f.st === 'down') return Math.max(0, 16 - f.t); return f.stun;
}

export { verb, FL };
