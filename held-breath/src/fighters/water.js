// Ondra, water. "Nothing is spent, only moved."
//
// The Pool. She has 12 units for the whole fight and every unit is always in exactly one place:
//   res.c    carried (in the skin on her back)
//   res.fl   on the floor. One unit is spread over up to K cells that she owns (bitmask o0/o1). Wet, ice and mud all count
//   res.rg   circling her hands (Waterwheel, Cradle)
//   o.d.u    inside a flying, standing or drifting object; o.d.wo says whose water it is, whoever owns the object now
//   res.sky  boiled or dried off; one unit falls back to her about once a turn
// Verbs change the floor without asking her, so upkeep() compares what she wrote down with the cells that are left and
// sends the difference to the sky. The sum is therefore 12 at every instant, not only on average.
import {
  defineFighter, defineObject, commons, spawn, kill, emit, aim, status, strike, strikeObj, isSolid, matOf, hurtbox, moveOf,
  verb, paint, floorAt, cellOf, cellX, FL, CELL, CELLS, C, clamp, sign, len, overlap, atan2d, sind, cosd,
} from '../sim/index.js';

export const POOL = 12, K = 3; // K cells (60 px) of puddle per unit
const WETLIFE = 900, ICELIFE = 720, DRIP = 46, PULL = 440;

// ───────────────────────── the Pool ─────────────────────────
const has = (r, c) => ((c < 32 ? r.o0 : r.o1) >>> (c & 31)) & 1;
const own = (r, c) => { if (c < 32) r.o0 |= 1 << c; else r.o1 |= 1 << (c & 31); };
const drop = (r, c) => { if (c < 32) r.o0 &= ~(1 << c); else r.o1 &= ~(1 << (c & 31)); };
const holds = (t) => t === FL.WET || t === FL.ICE || t === FL.MUD;
const liquid = (t) => t === FL.WET || t === FL.MUD;
const ICY = { w_ice: 1, w_shard: 1, w_needle: 1 };

/** how the 12 units are split right now; `sum` must always be 12 */
export function pool(s, f) {
  const r = f.res; let ice = 0, air = r.rg, frozen = 0;
  for (const o of s.o) if (!o.dead && o.d.wo === f.i && o.d.u > 0) { if (ICY[o.k]) ice += o.d.u; else air += o.d.u; }
  for (let c = 0; c < CELLS; c++) if (has(r, c) && s.fl[c] === FL.ICE) frozen++;
  const fi = Math.min(r.fl, Math.round(frozen / K));
  return { carried: r.c, floor: r.fl - fi, ice: ice + fi, air, sky: r.sky, sum: r.c + r.fl + ice + air + r.sky };
}
/** number of floor cells she owns: must always be able to hold res.fl units */
export const cellsOf = (f) => { let n = 0; for (let c = 0; c < CELLS; c++) n += has(f.res, c); return n; };
/** take up to n carried units; returns how many there really were */
function take(f, n) { const u = Math.min(f.res.c, Math.max(0, n)); f.res.c -= u; return u; }
/** units go to the sky as steam */
function boil(s, i, x, y, u) { if (u <= 0) return; s.f[i].res.sky += u; s.want.push(['steam', Math.round(x), Math.min(6, 1 + u)]); emit(s, 'w_boil', { x, y, n: u }); }
/** pour u units on the floor around x: the puddle grows outwards over cells she does not already own */
function lay(s, i, x, u, type = FL.WET) {
  if (u <= 0) return; const r = s.f[i].res, c0 = cellOf(x), side = s.f[i].face; let n = u * K, steam = 0; r.fl += u; // forward side first, so both seats pour mirrored puddles
  for (let d = 0; d < CELLS && n > 0; d++) for (const c of d ? [c0 + d * side, c0 - d * side] : [c0]) {
    if (n <= 0 || c < 0 || c >= CELLS || has(r, c)) continue;
    const t = s.fl[c]; n--;
    if (t === FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; steam++; continue; } // that share boils; upkeep() moves it to the sky
    own(r, c);
    const to = type === FL.ICE || t === FL.ICE ? FL.ICE : t === FL.SAND || t === FL.MUD ? FL.MUD : FL.WET;
    s.fl[c] = to; s.ft[c] = to === FL.ICE ? ICELIFE : WETLIFE;
  }
  if (steam >= 2) s.want.push(['steam', Math.round(x), Math.min(6, steam)]);
  emit(s, 'w_pour', { x, n: u, ice: type === FL.ICE ? 1 : 0 });
}
/**
 * Lift her water off cells a..b (only floor types `pred` accepts) and return the units it held.
 * max > 0: at most that many units, taken from the middle outwards. max = 0: dry the whole span and take exactly what the
 * remaining cells can no longer hold, so water is never stranded or invented however slowly a wave drinks a puddle.
 */
function lift(s, i, a, b, pred, max = 0) {
  const r = s.f[i].res, other = s.f[1 - i].res; let n = 0, m = 0;
  for (let c = 0; c < CELLS; c++) if (has(r, c)) { n++; if (c >= a && c <= b && pred(s.fl[c])) m++; }
  if (!m) return 0;
  let u = max ? Math.min(r.fl, max, Math.ceil(m / K)) : 0, left = max ? u * K : CELLS; const side = s.f[i].face, mid = (a + b + (side > 0 ? 0 : 1)) >> 1;
  for (let d = 0; d <= b - a + 1 && left > 0; d++) for (const c of d ? [mid + d * side, mid - d * side] : [mid]) {
    if (left <= 0 || c < a || c > b || c < 0 || c >= CELLS || !has(r, c) || !pred(s.fl[c])) continue;
    drop(r, c); n--; left--;
    if (!(other.o0 !== undefined && has(other, c))) { s.fl[c] = FL.DRY; s.ft[c] = 0; } // a rival's water stays where it is
  }
  u = Math.max(u, r.fl - Math.ceil(n / K)); r.fl -= u; return u;
}
const need = (u) => (s, f) => f.res.c >= u || 'Needs ' + u + ' water';
const anyFloor = (s, type) => s.fl.includes(type);
/** nearest wet cell to x, or -1. Of two equally near, the one on `side` */
function wetNear(s, x, side) { let best = -1, bd = 1e9; for (let c = 0; c < CELLS; c++) if (s.fl[c] === FL.WET) { const d = Math.abs(cellX(c) - x); if (d < bd || (d === bd && side > 0)) { bd = d; best = c; } } return best; }
/** farthest own liquid cell on one side of x, or -1 */
function farthest(s, r, x, side) { let best = -1; for (let c = 0; c < CELLS; c++) if (has(r, c) && liquid(s.fl[c])) { const d = cellX(c) - x; if (side < 0 ? d <= 0 : d >= 0) if (best < 0 || side > 0) best = c; } return best; }
/** everything Thaw can use: standing ice, and runs of her frozen floor */
function thawable(s, f) {
  const L = []; for (const o of s.o) if (!o.dead && o.k === 'w_ice' && o.d.wo === f.i) L.push({ id: o.id, x: o.x });
  for (let c = 0; c < CELLS; c++) if (has(f.res, c) && s.fl[c] === FL.ICE) { let b = c; while (b + 1 < CELLS && has(f.res, b + 1) && s.fl[b + 1] === FL.ICE) b++; if (b > c) L.push({ id: 0, a: c, b, x: (cellX(c) + cellX(b)) / 2 }); c = b; }
  return L;
}
/** water circling her hands falls to the floor */
function spill(s, f) { const u = f.res.rg; f.res.rg = 0; f.res.w = 0; f.res.wt = 0; if (u > 0) lay(s, f.i, f.x, u); }

/** keep a private note on the current move. Copies first: commit() hands the same object to the replay log */
const note = (f, k, v) => { f.p = { ...f.p, [k]: v }; };
const gap = (f, o) => Math.round(Math.abs(o.x - f.x));
const def = (fn, a, b) => (s, f, o) => clamp(Math.round(fn(s, f, o)), a, b);
/** facing-relative angle (0 forward, 90 up) from (x, y) to the middle of the foe, clamped to a..b */
const angleTo = (o, x, y, a, b) => { let d = atan2d(y - (o.y - 48), Math.abs(o.x - x)); if (d > 180) d -= 360; return clamp(d, a, b); };
const rival = (s, o) => s.f[o.own === 1 ? 0 : 1]; // whoever this object is meant for

/** an object carrying u units of her water */
const pour = (s, f, k, u, props) => spawn(s, k, { own: f.i, ...props, d: { u, wo: f.i, ...(props.d || {}) } });
/** change one watery object into another kind, moving its units across */
function become(s, o, k, props) { const u = o.d.u; o.d.u = 0; kill(s, o, 'change'); return spawn(s, k, { own: o.own, x: o.x, y: o.y, ...props, d: { u, wo: o.d.wo, ...(props.d || {}) } }); }
/** whatever is still inside a dying object lands on the floor */
function settle(s, o) { const u = o.d.u; o.d.u = 0; if (u > 0) lay(s, o.d.wo, o.x, u); }
/** what the cold does to a fighter, guard or no guard: soaked feet freeze to the floor, dry ones only go numb */
function bite(s, v, root = 64) {
  const m = moveOf(v); if (v.inv > 0 || (m && m.inv && v.t >= m.inv[0] && v.t <= m.inv[1])) return;
  if (v.fx.wet > 0) { if (v.ground) { status(s, v, 'root', root); emit(s, 'w_pin', { i: v.i, x: v.x, y: v.y }); } } else status(s, v, 'slow', 45);
  status(s, v, 'chill', 90);
}
/** remember a path for The River Repeats: the last three, oldest first. k: 0 whip, 1 stream, 2 along the floor, 3 column */
function remember(f, p) { const L = f.res.path; L.push(p); if (L.length > 3) L.shift(); }
const touching = (s, o, w = o.w, h = o.h, dx = 0) => s.o.find((q) => q !== o && isSolid(q) && overlap(o.x + dx, o.y, w, h, q.x, q.y, q.w, q.h));
const quietly = (o, more) => ({ i: o.own, skip: o.id, floor: false, fighters: false, ...more }); // verb options for objects: they touch other objects only

// ───────────────────────── objects ─────────────────────────
/** pieces of a stream. Pieces of one stream share d.g so the look can thread them into one ribbon */
defineObject('w_jet', {
  mat: 'water', w: 28, h: 24, grav: 0.075, life: 66, max: 12,
  tick(s, o) {
    if (o.t % 3 === 0) { const q = quietly(o, { dx: sign(o.vx), dy: 0 }); verb(s, 'wet', o.x, o.y, o.w, o.h, 1, q); verb(s, 'force', o.x, o.y, o.w, o.h, 0.4, q); }
    const q = touching(s, o); if (q) { strikeObj(s, q, null, { dmg: 12, el: 'water', verb: 'wet' }); kill(s, o, 'splash'); }
  },
  hit: (s, o) => ({ dmg: (o.d.e ? 36 : 24) + (o.d.z ? 12 : 0), stun: 18, block: 12, kb: [5.4, 0], push: 5.5, el: o.d.z ? 'bolt' : 'water', stop: 3, guard: 9, status: o.d.z ? { wet: 260, slow: 40 } : { wet: 260 } }),
  landed(s, o) { kill(s, o, 'splash'); }, floor(s, o) { kill(s, o, 'splash'); }, wall(s, o) { kill(s, o, 'splash'); },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_splash', { x: o.x, y: o.y, vx: o.vx, n: 1 }); settle(s, o); },
  on: {
    heat(s, o) { const u = o.d.u; o.d.u = 0; if (u) boil(s, o.d.wo, o.x, o.y, u); kill(s, o, 'boil'); },
    cold(s, o) { emit(s, 'w_frost', { x: o.x, y: o.y, w: 40 }); become(s, o, 'w_shard', { vx: o.vx * 1.15, vy: o.vy, w: 26, h: 14, d: { big: 1, e: o.d.e || 0 } }); },
    force(s, o, pow, q) { o.vx = clamp(o.vx + (q.dx || 0) * 2.4 * pow, -15, 15); o.vy += (q.dy || 0) * 2 * pow; },
    // a stream is a wire: while she is still pouring it, the shock runs back into her hands
    charge(s, o, pow, q) {
      o.d.z = 1; const f = s.f[o.d.wo];
      if (f.st === 'move' && f.m === 'w_ribbon' && q.i !== f.i && f.t < f.iasa - 8) strike(s, f, { dmg: 40, stun: 24, kb: [2, 0], el: 'bolt', unblock: 1 }, { i: q.i ?? -1, x: o.x, dir: -f.face, o: 1, key: 'shock' });
    },
  },
});

/** a rolling wave: Breaker (d.big, carries you) and the surge Thaw makes. d.dist px left to travel, d.fz freeze at the end */
defineObject('w_wave', {
  mat: 'water', w: 70, h: 64, life: 200, max: 3,
  init(s, o) { o.y = -o.h / 2; o.d.lay = 0; o.d.c = 0; o.d.k = 0; },
  tick(s, o) {
    o.y = -o.h / 2; const dir = sign(o.vx), v = rival(s, o); o.d.dist -= Math.abs(o.vx); o.d.lay += Math.abs(o.vx);
    if (o.d.lay >= CELL * K && o.d.u > 1 && !o.d.fz) { o.d.lay = 0; o.d.u--; lay(s, o.d.wo, o.x - dir * 20, 1); }
    if (o.t % 5 === 0) { const q = quietly(o, { dx: dir, dy: 0 }); verb(s, 'wet', o.x, o.y, o.w, o.h, 1, q); verb(s, 'force', o.x, o.y, o.w, o.h, 1, q); }
    for (let c = cellOf(o.x - 20); c <= cellOf(o.x + 20); c++) if (s.fl[c] === FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; }
    for (const q of s.o) if (q !== o && isSolid(q) && overlap(o.x + o.vx, o.y, o.w * 0.5, o.h, q.x, q.y, q.w, q.h)) {
      if (q.k === 'w_ice') { if (Math.abs(q.vx) < 3) q.mask = 0; q.vx = o.vx; q.own = o.own; continue; } // ice floats along
      strikeObj(s, q, null, { dmg: 35, el: 'water', verb: 'wet' }); emit(s, 'w_part', { x: o.x, y: o.y, dir }); return kill(s, o, 'parted'); // stone splits it
    }
    // whoever it caught rides along until it breaks
    if (o.d.c && (v.st === 'hit' || v.st === 'block') && o.d.k++ < 60 && Math.abs(v.x - o.x) < o.w * 0.8 && v.y > -o.h) { v.vx = o.vx * (v.st === 'hit' ? 1 : 0.8); if (v.st === 'hit') v.stun = Math.max(v.stun, 5); }
    if (o.d.dist <= 0) crest(s, o, v, dir);
  },
  hit: (s, o) => ({ dmg: o.d.big ? 66 : 58, stun: o.d.big ? 30 : 26, block: 17, kb: o.d.big ? [7, 0] : [8, -4], launch: o.d.big ? 0 : 1, kd: o.d.big ? 0 : 1, push: 7, guard: o.d.big ? 30 : 22, wall: 1, el: o.d.z ? 'bolt' : 'water', from: o.x - sign(o.vx) * 30, dir: sign(o.vx), status: { wet: 280 } }),
  landed(s, o, v, r) { if (o.d.big && (r === 'hit' || r === 'block')) o.d.c = 1; emit(s, 'w_splash', { x: v.x, y: v.y - 40, vx: o.vx, n: 3 }); },
  floor() {}, wall(s, o) { crest(s, o, rival(s, o), sign(o.vx || o.x)); },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_splash', { x: o.x, y: o.y, vx: o.vx, n: 4 }); settle(s, o); },
  on: {
    heat(s, o, pow) { const n = Math.min(o.d.u, Math.max(1, Math.round(pow))); o.d.u -= n; boil(s, o.d.wo, o.x, o.y, n); o.d.dist -= 60 * pow; if (o.d.u <= 0) kill(s, o, 'boil'); },
    cold(s, o) { iceFrom(s, o, 'wave'); }, charge(s, o) { o.d.z = 1; },
    force(s, o, pow, q) { if (q.dx) o.d.dist = clamp(o.d.dist + (sign(o.vx) === sign(q.dx) ? 40 : -70) * pow, 0, 900); },
  },
});
function crest(s, o, v, dir) {
  if (o.dead) return;
  if (o.d.c && v.st === 'hit' && Math.abs(v.x - o.x) < o.w) strike(s, v, { dmg: 36, stun: 28, kb: [5, -8.5], launch: 1, kd: 1, wall: 1, el: 'water', status: { wet: 280 } }, { i: o.own, x: o.x - dir * 30, dir, o, key: 'w_crest' });
  if (o.d.fz) iceFrom(s, o, 'wave'); else kill(s, o, 'break');
}

/** water on its way home. It drinks every puddle of hers it passes and hits whoever stands in between, usually in the back */
defineObject('w_ebb', {
  mat: 'water', w: 46, h: 30, life: 130, max: 6,
  init(s, o) { o.y = o.d.hi ? -76 : -o.h / 2; },
  tick(s, o) {
    const f = s.f[o.d.wo], d = f.x - o.x, dir = sign(d), drink = (a, b) => { o.d.u += lift(s, o.d.wo, cellOf(Math.min(a, b) - 13.99), cellOf(Math.max(a, b) + 13.99), liquid); };
    if (Math.abs(d) < 22) { drink(f.x - 30, f.x + 30); f.res.c += o.d.u; emit(s, 'w_home', { i: f.i, x: f.x, y: o.y, u: o.d.u }); o.d.u = 0; return kill(s, o, 'home'); }
    o.y = o.d.hi ? -76 - 26 * sind(clamp(Math.abs(d) * 0.5, 0, 180)) : -o.h / 2;
    o.vx = dir * Math.min(Math.abs(d), 5 + o.t * 0.8, 13.5); drink(o.x, o.x + o.vx);
    if (o.t % 4 === 0) verb(s, 'wet', o.x, o.y, o.w, o.h, 1, quietly(o));
    const q = s.o.find((k) => isSolid(k) && matOf(k) !== 'ice' && overlap(o.x + o.vx, o.y, 20, o.h, k.x, k.y, k.w, k.h)); // it slips past ice, but stone dams it
    if (q) { strikeObj(s, q, null, { dmg: 15, el: 'water', verb: 'wet' }); emit(s, 'w_part', { x: o.x, y: o.y, dir }); kill(s, o, 'dam'); }
  },
  hit(s, o, v) {
    const soaked = v.fx.wet > 0, dir = sign(o.vx);
    return { dmg: 40 + Math.min(4, o.d.u) * 4, stun: 25, block: 14, h: o.d.hi ? 'mid' : 'low', kb: o.d.hi ? [soaked ? 7 : 4, -5] : [soaked ? 9.5 : 5.5, 0], launch: o.d.hi ? 1 : 0, el: o.d.z ? 'bolt' : 'water', from: o.x - dir * 40, dir, status: { wet: 200 } };
  },
  landed(s, o, v) { emit(s, 'w_splash', { x: v.x, y: o.y, vx: o.vx, n: 2 }); },
  floor() {}, wall() {},
  gone(s, o, w) { if (w !== 'change' && w !== 'home') emit(s, 'w_splash', { x: o.x, y: o.y, vx: o.vx, n: 2 }); settle(s, o); },
  on: {
    heat(s, o, pow) { const n = Math.min(o.d.u, 1 + Math.round(pow)); o.d.u -= n; boil(s, o.d.wo, o.x, o.y, n); if (o.d.u <= 0) kill(s, o, 'boil'); },
    cold(s, o) { iceFrom(s, o, o.d.hi ? 'lump' : 'wave'); }, charge(s, o) { o.d.z = 1; }, force(s, o, pow, q) { o.x += (q.dx || 0) * 14 * pow; },
  },
});

/** a column of water standing up out of a puddle. Throws a foe upwards, and gives Ondra herself a lift */
defineObject('w_col', {
  mat: 'water', w: 48, h: 196, life: 20, max: 4,
  init(s, o) { o.y = -o.h / 2; verb(s, 'wet', o.x, o.y, o.w, o.h, 2, quietly(o)); verb(s, 'force', o.x, o.y, o.w, o.h, 2, quietly(o, { dx: 0, dy: -1 })); },
  hit(s, o, v) { if (o.t > 12) return null; const a = s.f[o.own], dir = a ? sign(v.x - a.x) : 1; return { dmg: o.d.e ? 78 : 66, stun: 38, block: 18, kb: [1.4, -12], launch: 1, el: o.d.z ? 'bolt' : 'water', from: a ? a.x : o.x, dir, status: { wet: 260 } }; },
  touch(s, o, f) { if (f.i !== o.own || o.t > 12 || o.mask & (1 << f.i) || (f.st !== 'idle' && f.st !== 'move')) return; o.mask |= 1 << f.i; f.vy = -11.5; f.ground = 0; f.on = 0; emit(s, 'jump', { i: f.i, x: f.x, y: f.y }); },
  floor() {}, wall() {},
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_splash', { x: o.x, y: -20, vx: 0, n: 3 }); settle(s, o); },
  on: {
    heat(s, o) { const u = o.d.u; o.d.u = 0; boil(s, o.d.wo, o.x, -70, u); kill(s, o, 'boil'); },
    cold(s, o) { iceFrom(s, o, 'pillar'); }, charge(s, o) { o.d.z = 1; }, force(s, o, pow, q) { o.x += (q.dx || 0) * 10 * pow; },
  },
});

/** standing ice: Winter Gate, frozen waves, pillars, lumps. Solid for everyone; slides, shatters, thaws */
const ICE = { gate: [30, 116], step: [64, 44], pillar: [40, 132], wave: [58, 60], lump: [38, 34] };
const iceHp = (u) => 30 + u * 24;
/** ice that grows out of the floor */
function raise(s, i, v, x, u, H = ICE[v][1]) { return spawn(s, 'w_ice', { own: i, x, y: -1, w: ICE[v][0], h: 2, hp: iceHp(u), d: { u, wo: i, v, H, hp: iceHp(u), gr: 1, dir: s.f[i].face, m: 0 } }); }
/** a moving body of water stops where it is and turns to ice, already full size */
function iceFrom(s, o, v) {
  const [w, h0] = ICE[v], h = Math.round(v === 'wave' ? h0 * clamp(o.h / 60, 0.75, 1.15) : h0), hp = iceHp(o.d.u);
  emit(s, 'w_frost', { x: o.x, y: o.y, w: 90 }); return become(s, o, 'w_ice', { y: v === 'lump' ? Math.min(-h / 2, o.y) : -h / 2, w, h, hp, d: { v, H: h, hp, gr: 0, dir: sign(o.vx), m: 0 } });
}
defineObject('w_ice', {
  mat: 'ice', solid: true, strikable: true, max: 3, life: 1100,
  tick(s, o) {
    if (o.d.m > 0) o.d.m--;
    if (o.d.gr) { // rises fast and lifts whoever stands on it (the engine lets you ride a solid whose vy points up)
      if (o.h >= o.d.H) { o.d.gr = 0; o.vy = 0; } else { const g = Math.min(30, o.d.H - o.h); o.h += g; o.vy = -g; o.y = -o.h / 2 + g; return; }
    }
    const down = o.y + o.h / 2 > -1; if (!down) o.vy = Math.min(14, o.vy + 0.6);
    if (!o.vx) return;
    if (down) { const t = floorAt(s, o.x); o.vx *= t === FL.ICE || t === FL.GLASS ? 0.992 : t === FL.WET ? 0.98 : t === FL.SAND || t === FL.MUD ? 0.82 : 0.945; }
    if (Math.abs(o.vx) < 0.6) { o.vx = 0; return; }
    const v = o.vx, q = s.o.find((k) => k !== o && isSolid(k) && (k.x - o.x) * v > 0 && overlap(o.x + v, o.y, o.w, o.h - 4, k.x, k.y, k.w, k.h)); if (!q) return;
    o.vx = 0; if (q.k === 'w_ice') { q.vx = v * 0.8; q.mask = 0; q.own = o.own; }
    if (Math.abs(v) > 3) { strikeObj(s, q, null, { dmg: 45, el: 'ice', verb: 'force' }); strikeObj(s, o, null, { dmg: 30, el: 'ice' }); }
  },
  hit: (s, o) => (Math.abs(o.vx) < 3 ? null : { dmg: 62, stun: 24, block: 16, kb: [8, -4], launch: 1, kd: 1, wall: 1, push: 7, el: 'ice', status: { chill: 90 }, dir: sign(o.vx), from: o.x - sign(o.vx) * 30 }),
  floor(s, o) { if (o.d.gr) return; o.y = -o.h / 2; o.vy = 0; },
  wall(s, o) { if (Math.abs(o.vx) > 5) strikeObj(s, o, null, { dmg: 40, el: 'body' }); o.vx = 0; },
  /** her palm slides it, her whip bursts it at once, her cold leaves it alone, everything else wears it down */
  struck(s, o, f, h) {
    const mine = f && f.i === o.d.wo;
    if (mine && h.calm) return true;
    if (f && h.slide) { o.vx = f.face * h.slide; o.mask = 0; o.own = f.i; emit(s, 'w_slide', { x: o.x, y: o.y, dir: sign(o.vx) }); return true; }
    o.hp -= h.dmg || 0; if ((mine && h.burst) || o.hp <= 0) shatter(s, o, f ? f.i : -1, f ? f.face : 0);
    return true;
  },
  gone(s, o, w) { if (w === 'change') return; emit(s, w === 'shatter' ? 'w_shatter' : 'w_melt', { x: o.x, y: o.y, w: o.w, h: o.h, v: o.d.v }); settle(s, o); },
  on: {
    heat(s, o, pow) { o.hp -= 34 * pow; o.d.m = 24; if (o.hp <= 0) kill(s, o, 'melt'); }, // slumps into a wet floor
    cold(s, o, pow) { o.hp = Math.min(o.d.hp, o.hp + 20 * pow); }, wet(s, o, pow) { o.hp = Math.min(o.d.hp, o.hp + 8 * pow); },
    force(s, o, pow, q) { const t = floorAt(s, o.x); if (q.dx && (t === FL.ICE || t === FL.WET)) { if (Math.abs(o.vx) < 3) o.mask = 0; o.vx = clamp(o.vx + sign(q.dx) * 2 * pow, -9, 9); if (q.i >= 0) o.own = q.i; } },
    charge(s, o) { o.hp -= 20; if (o.hp <= 0) shatter(s, o, -1, 0); },
  },
});
/** burst into shards that belong to whoever broke it. dir 0 = both ways */
function shatter(s, o, by, dir) {
  if (o.dead) return; const n = clamp(o.d.u + 1, 3, 5), top = o.y - o.h * 0.4; let u = o.d.u; o.d.u = 0; kill(s, o, 'shatter');
  for (let k = 0; k < n; k++) {
    const d = dir || (k % 2 ? 1 : -1) * (o.d.dir || 1), a = [2, 16, -8, 32, 48][k], g = k === n - 1 ? u : Math.min(u, 1); u -= g;
    spawn(s, 'w_shard', { own: by, x: o.x + d * 8, y: Math.min(-14, top + (o.h * 0.75 * k) / n), vx: cosd(a) * d * 10.5, vy: -sind(a) * 10.5, d: { u: g, wo: o.d.wo, sd: k } });
  }
}
/** a flying piece of ice */
defineObject('w_shard', {
  mat: 'ice', w: 18, h: 12, grav: 0.16, life: 90, max: 18,
  tick(s, o) { const q = o.t > 1 && touching(s, o); if (q) { strikeObj(s, q, null, { dmg: o.d.big ? 24 : 16, el: 'ice' }); kill(s, o, 'break'); } },
  hit: (s, o, v) => ({ dmg: (o.d.big ? 34 : 26) + (o.d.e ? 12 : 0), stun: 18, block: 12, kb: [3.4, 0], el: 'ice', stop: 4, guard: 10, status: v.fx.wet > 0 ? { chill: 90, slow: 40 } : { chill: 90 } }),
  landed(s, o) { kill(s, o, 'break'); }, floor(s, o) { kill(s, o, 'break'); }, wall(s, o) { kill(s, o, 'break'); },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_chip', { x: o.x, y: o.y, vx: o.vx }); settle(s, o); },
  on: {
    heat(s, o) { become(s, o, 'w_jet', { vx: o.vx * 0.6, vy: o.vy, d: { g: 0, k: 0 } }); }, // melts in the air, still flying, now only water
    force(s, o, pow, q) { o.vx = clamp(o.vx + (q.dx || 0) * 3 * pow, -16, 16); o.vy += (q.dy || 0) * 3 * pow; },
  },
});
/** an icicle that hangs in the air until d.w ticks have passed, then flies along the world vector (d.ax, d.ay) */
defineObject('w_needle', {
  mat: 'ice', w: 16, h: 16, life: 260, max: 6, strikable: true, hp: 1,
  tick(s, o) {
    if (!o.d.go && o.t >= o.d.w) { o.d.go = 1; o.vx = o.d.ax * 15; o.vy = o.d.ay * 15; emit(s, 'w_loose', { x: o.x, y: o.y, vx: o.vx, vy: o.vy }); }
    const q = o.d.go && touching(s, o); if (q) { strikeObj(s, q, null, { dmg: 20, el: 'ice' }); kill(s, o, 'break'); }
  },
  hit: (s, o, v) => (o.d.go ? { dmg: 30, stun: 19, block: 13, kb: [3.2, 0], el: 'ice', stop: 4, guard: 11, status: v.fx.wet > 0 ? { chill: 90, slow: 50 } : { chill: 90 }, from: o.x - o.vx * 3 } : null),
  /** her own blows set a hanging icicle off early, straight ahead; anyone else's knock it out of the air */
  struck(s, o, f, h) { if (f && f.i === o.d.wo) { if (!o.d.go && !h.calm) { o.d.go = 1; o.vx = f.face * 15; o.vy = 0.8; emit(s, 'w_loose', { x: o.x, y: o.y, vx: o.vx, vy: 0 }); } return true; } kill(s, o, 'break'); return true; },
  landed(s, o) { kill(s, o, 'break'); }, floor(s, o) { kill(s, o, 'break'); }, wall(s, o) { kill(s, o, 'break'); },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_chip', { x: o.x, y: o.y, vx: o.vx }); settle(s, o); },
  on: {
    heat(s, o) { const u = o.d.u; o.d.u = 0; boil(s, o.d.wo, o.x, o.y, u); kill(s, o, 'boil'); },
    force(s, o, pow, q) { if (o.d.go) { o.vx = clamp(o.vx + (q.dx || 0) * 3 * pow, -16, 16); o.vy += (q.dy || 0) * 2 * pow; } else if (pow >= 0.8) { o.d.go = 1; o.vx = (q.dx || 0) * 5 * pow; o.vy = 4; } }, // wind knocks it down early
  },
});
/** mist: hides the forecast inside it and makes clothes wet. Cold turns it into falling ice, heat lifts it to the sky */
defineObject('w_mist', {
  mat: 'mist', w: 210, h: 170, life: 460, max: 2, zone: 1, veil: 1,
  tick(s, o) { if (o.d.vx) { o.x = clamp(o.x + o.d.vx, -C.HALF, C.HALF); o.d.vx *= 0.95; if (Math.abs(o.d.vx) < 0.1) o.d.vx = 0; } },
  touch(s, o, f) { if (f.fx.wet < 40) f.fx.wet = 40; if (f.fx.burn) f.fx.burn = 0; },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_dew', { x: o.x, y: o.y, w: o.w }); settle(s, o); },
  on: {
    force(s, o, pow, q) { o.d.vx = clamp((o.d.vx || 0) + (q.dx || 0) * 5 * pow, -12, 12); },
    heat(s, o) { const u = o.d.u; o.d.u = 0; boil(s, o.d.wo, o.x, o.y, u); kill(s, o, 'boil'); },
    cold(s, o) { // hail
      let u = o.d.u; o.d.u = 0; const n = 5, side = s.f[o.d.wo].face; emit(s, 'w_frost', { x: o.x, y: o.y, w: o.w }); kill(s, o, 'change');
      for (let k = 0; k < n; k++) { const g = k === n - 1 ? u : Math.min(u, 1); u -= g; spawn(s, 'w_shard', { own: o.own, x: o.x + (k - 2) * 40 * side, y: o.y - 50 - (k % 2) * 26, vx: 0, vy: 2, w: 14, h: 22, d: { u: g, wo: o.d.wo, sd: k, hail: 1 } }); }
    },
    charge(s, o) { for (const f of s.f) if (Math.abs(f.x - o.x) < o.w / 2 + 14 && f.y > o.y - o.h / 2) status(s, f, 'slow', 60); emit(s, 'w_flicker', { x: o.x, y: o.y }); },
  },
});
/** the blow Waterwheel caught, on its way back */
defineObject('w_gift', {
  mat: 'water', w: 46, h: 46, life: 44, max: 2,
  tick(s, o) {
    if (o.t % 3 === 0) verb(s, o.d.z ? 'charge' : 'wet', o.x, o.y, o.w, o.h, 1, quietly(o));
    const q = touching(s, o, o.w * 0.6, o.h * 0.6); if (q) { strikeObj(s, q, null, { dmg: o.d.dmg, el: o.d.z ? 'bolt' : 'water', verb: o.d.z ? 'charge' : 'force' }); kill(s, o, 'splash'); }
  },
  hit(s, o) { const big = o.d.dmg >= 80 ? 1 : 0; return { dmg: o.d.dmg, stun: big ? 30 : 23, block: 15, kb: big ? [9, -6] : [6, 0], launch: big, kd: big, wall: 1, el: o.d.z ? 'bolt' : 'water', status: { wet: 200 } }; },
  landed(s, o) { kill(s, o, 'splash'); }, floor(s, o) { kill(s, o, 'splash'); }, wall(s, o) { kill(s, o, 'splash'); },
  gone(s, o, w) { if (w !== 'change') emit(s, 'w_splash', { x: o.x, y: o.y, vx: o.vx, n: 3 }); settle(s, o); },
  on: { heat(s, o) { const u = o.d.u; o.d.u = 0; boil(s, o.d.wo, o.x, o.y, u); o.d.dmg = Math.max(1, Math.round(o.d.dmg / 2)); }, cold(s, o) { iceFrom(s, o, 'lump'); }, force(s, o, pow, q) { o.vx += (q.dx || 0) * 2 * pow; } },
});

// ───────────────────────── moves ─────────────────────────
const HOLD = { w_wheel: 1, w_cradle: 1 }; // moves during which water circles the hands
const slick = (s, f) => { const t = floorAt(s, f.x); return f.ground && !f.on && (t === FL.WET || t === FL.ICE); };
/** where the head of the whip is: it uncoils along the aimed line over three ticks, and only the last one is the tip */
export const lashTip = (f, t) => { const u = [0.4, 0.74, 1][clamp(t - 8, 0, 2)], [x, y] = aim(f, f.p.a); return [f.x + x * f.p.r * u, f.y - 60 + y * f.p.r * u, u === 1]; };
const COLD = 156, coldAt = (f) => [f.x + f.face * f.p.x, -f.p.y - 26]; // side of the square Snap Freeze fills, and its centre
const spanOf = (s, f) => Math.ceil(Math.abs(f.p.d) / (slick(s, f) ? 15 : 12)); // ticks a Skim glides

const MOVES = [
  ...commons({
    step: {
      name: 'Flowing Step', desc: 'A gliding step along the ground. It carries farther if you start on wet floor or ice.', params: [{ id: 'd', type: 'slider', name: 'Distance', min: -150, max: 200, def: 115, unit: 'px', spot: 1 }],
      start(s, f) { if (f.p.d > 0 && slick(s, f)) note(f, 'd', Math.round(f.p.d * 1.25)); },
    },
    grab: { name: 'Turned Shoulder', throwDmg: 90, throwHit: { status: { wet: 200 } }, desc: 'Take hold of a grounded opponent, guard or no guard, and throw them where you aim. Loses to strikes and jumps.' },
  }),
  {
    id: 'w_palm', name: 'Soft Palm', cat: 'strike', air: 'g', startup: 6, active: 3, recovery: 11, onHit: 15, onBlock: 20,
    desc: 'A quick, free push with both hands. Press shoves them off, Draw pulls them in close. Used on a block of ice it sends the whole block sliding. Beaten by Guard.',
    params: [{ id: 'z', type: 'toggle', name: 'Way', opts: ['Press', 'Draw'], def: 0 }],
    hits: (s, f) => [f.p.z ? { at: [6, 8], box: [36, -58, 68, 36], dmg: 44, stun: 20, block: 13, kb: [-6.5, 0], push: -2, el: 'water', slide: -8 } : { at: [6, 8], box: [36, -60, 66, 36], dmg: 52, stun: 18, block: 12, kb: [6, 0], push: 5, el: 'water', slide: 10 }],
    vel: [[3, 4.5, null], [7, 2, null]],
    anim: (f) => (f.p.z ? [[0, 'w_gather'], [3, 'w_open'], [6, 'w_push'], [9, 'w_draw'], [15, 'w_draw'], [20, 'stand']] : [[0, 'w_gather'], [3, 'w_coil'], [6, 'w_push'], [10, 'w_push2'], [16, 'w_open'], [20, 'stand']]),
    ai: { role: 'poke', range: [0, 82] },
  },
  {
    id: 'w_lash', name: 'Lash', cat: 'element', air: 'b', startup: 8, active: 3, recovery: 14, onHit: 20, can: need(2),
    desc: 'Crack a whip of water. The tip hits hardest, so set the reach to their distance. Aimed low it hits the feet; from the air it hits from above. Flow soaks them, Freeze hits harder but recovers slower and leaves ice. Costs 2 water. Step inside the tip to beat it.',
    params: [
      { id: 'a', type: 'aim', name: 'Angle', min: -45, max: 120, def: (s, f, o) => angleTo(o, f.x, f.y - 60, f.ground ? -14 : -45, 120) },
      { id: 'r', type: 'slider', name: 'Reach', min: 70, max: 190, def: def((s, f, o) => len(o.x - f.x, o.y - f.y), 70, 190), unit: 'px', spot: 1 },
      { id: 'z', type: 'toggle', name: 'Phase', opts: ['Flow', 'Freeze'], def: 0 },
    ],
    len: (s, f) => (f.p.z ? 30 : 25),
    hits(s, f, o) {
      const t = f.t; if (t < 8 || t > 10) return []; const [x, y, end] = lashTip(f, t), [tx, ty] = lashTip(f, 10), [hx, hy, hw, hh] = hurtbox(o), z = f.p.z;
      const tip = overlap(tx, ty, 26, 56, hx, hy, hw, hh); // the sweet spot is where they stand, not which tick touches them first
      return [{ at: [8, 10], g: 0, box: [(x - f.x) * f.face, y - f.y, end ? 58 : 62, end ? 44 : 40], dmg: (tip ? 64 : 38) + (z ? 12 : 0), stun: tip ? 20 : 16, block: 13, kb: z ? [2.5, 0] : [tip ? 4.5 : 3, 0], h: f.ground ? (f.p.a <= -15 ? 'low' : 'mid') : 'high', el: z ? 'ice' : 'water', status: z ? { chill: 90 } : { wet: 260 }, burst: 1, verb: z ? 'cold' : 'wet' }];
    },
    tick(s, f, o, t) {
      if (t < 8 || t > 10) return; const [x, y] = lashTip(f, t);
      verb(s, f.p.z ? 'cold' : 'wet', x, y, 56, 44, 1, { i: f.i, floor: false, fighters: false });
      if (t !== 10) return; lay(s, f.i, x, take(f, 2), f.p.z ? FL.ICE : FL.WET); emit(s, f.p.z ? 'w_frost' : 'w_splash', { x, y, vx: f.face * 5, n: 2, w: 50 });
      const [ax, ay] = aim(f, f.p.a); remember(f, { k: 0, x: Math.round(f.x), y: Math.round(f.y - 60), ax, ay, n: 3 });
    },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [4, 'w_coilback'], [7, 'w_lash1'], [9, f.p.a > 40 ? 'w_lashup' : f.p.a < -14 ? 'w_lashlow' : 'w_lash2'], [16, 'w_open'], [f.p.z ? 30 : 25, 'stand']] : [[0, 'w_aircoil'], [8, 'w_airlash'], [16, 'w_airopen'], [25, 'fall']]),
    ai: { role: 'poke', range: [80, 205] },
  },
  {
    id: 'w_ribbon', name: 'Ribbon', cat: 'element', air: 'b', startup: 12, active: 15, recovery: 14, can: need(2),
    desc: 'Pour a steady stream that pushes them back and soaks them. Each piece leaves a puddle where it lands. Costs 1 water per length. Jump it, crawl under it, or put something solid in the way.',
    params: [{ id: 'a', type: 'aim', name: 'Angle', min: -25, max: 80, def: (s, f, o) => clamp(angleTo(o, f.x, f.y - 60, -25, 80) + Math.round(Math.min(8, Math.abs(o.x - f.x) / 50)), -25, 80) }, { id: 'n', type: 'slider', name: 'Length', min: 2, max: 5, def: 3, unit: '' }],
    len: (s, f) => 25 + 5 * Math.min(f.p.n, Math.max(2, f.res.c)), intr: (f) => f.iasa - 7,
    tick(s, f, o, t) {
      const k = (t - 12) / 5; if (k < 0 || k !== Math.floor(k) || k >= f.p.n || f.res.c < 1) return;
      const [x, y] = aim(f, f.p.a); if (k === 0) { note(f, 'g', s.nid); remember(f, { k: 1, x: Math.round(f.x), y: Math.round(f.y - 60), ax: x, ay: y, n: f.p.n }); }
      pour(s, f, 'w_jet', take(f, 1), { x: f.x + x * 34, y: f.y - 60 + y * 34, vx: x * 11.5, vy: y * 11.5, d: { g: f.p.g, k } });
      f.vx -= x * (f.ground ? 0.6 : 1.4); if (!f.ground) f.vy -= y * 1.2;
    },
    anim: (f) => { const e = f.iasa, q = e - 13; return f.ground ? [[0, 'w_gather'], [6, 'w_coil'], [11, 'w_stream'], [(11 + q) >> 1, 'w_stream2'], [q, 'w_stream'], [e - 6, 'w_open'], [e, 'stand']] : [[0, 'w_aircoil'], [11, 'w_airpush'], [e - 8, 'w_airopen'], [e, 'fall']]; },
    ai: { role: 'zone', range: [110, 420] },
  },
  {
    id: 'w_ebb', name: 'Ebb', cat: 'element', air: 'b', startup: 10, active: 1, recovery: 14,
    desc: 'Call your water home. Puddles rush back to refill you and hit anyone in between, often from behind, where Guard does not reach. Soaked opponents are dragged along. They beat it by jumping, or by never standing between you and your water.',
    params: [{ id: 'h', type: 'toggle', name: 'Path', opts: ['Low', 'High'], def: 0 }],
    can(s, f) { if (f.res.c >= POOL) return 'All your water is with you'; const p = pool(s, f); return p.floor > 0 || p.sky > 0 || s.o.some((o) => !o.dead && o.k === 'w_mist' && o.d.wo === f.i) || 'Nothing to call back'; },
    tick(s, f, o, t) {
      if (t !== 10) return; const r = f.res; let sent = 0;
      for (const side of [f.face, -f.face]) {
        const c = farthest(s, r, f.x, side); if (c < 0) continue; const x = cellX(c);
        pour(s, f, 'w_ebb', 0, { x, d: { hi: f.p.h, k: side } }); sent = 1; if (Math.abs(x - f.x) > 60) remember(f, { k: 2, x, dir: -side, d: Math.round(Math.abs(x - f.x)) });
      }
      for (const q of s.o) if (!q.dead && q.k === 'w_mist' && q.d.wo === f.i) { become(s, q, 'w_ebb', { d: { hi: 1, k: sign(q.x - f.x) } }); sent = 1; }
      if (!sent) { const u = Math.min(2, r.sky); r.sky -= u; r.c += u; emit(s, 'w_drip', { i: f.i, x: f.x, y: f.y - 110, n: u }); } // wring the air itself
      emit(s, 'w_call', { i: f.i, x: f.x, y: f.y - 60 });
    },
    anim: (f) => (f.ground ? [[0, 'w_open'], [5, 'w_reachout'], [10, 'w_draw'], [16, 'w_gather'], [25, 'stand']] : [[0, 'w_airopen'], [10, 'w_aircoil'], [25, 'fall']]),
    ai: { role: 'zone', range: [0, 600] },
  },
  {
    id: 'w_snap', name: 'Snap Freeze', cat: 'element', air: 'b', startup: 9, active: 2, recovery: 20, onHit: 24,
    desc: 'Everything liquid in a square of cold freezes: puddles, streams, waves, mist, even in mid-air. If they are soaked it hurts, and their feet freeze to the floor, guard or not. A dry opponent is only slowed. Free. Beat it by staying dry or stepping out.',
    params: [
      { id: 'x', type: 'slider', name: 'Where', min: -280, max: 360, def: def((s, f, o) => gap(f, o), -280, 360), unit: 'px', spot: 1 },
      { id: 'y', type: 'slider', name: 'Height', min: 0, max: 260, def: def((s, f, o) => (o.y < -20 ? -o.y : 0), 0, 260), unit: 'px' },
    ],
    hits(s, f, o) { if (o.fx.wet <= 0 || f.t < 9 || f.t > 10) return []; const [x, y] = coldAt(f); return [{ at: [9, 10], box: [(x - f.x) * f.face, y - f.y, COLD, COLD], dmg: 44, stun: 25, block: 13, kb: o.ground ? [0.5, 0] : [1, 7], kd: o.ground ? 0 : 1, el: 'ice', status: { chill: 120 }, pierce: 1, calm: 1 }]; },
    tick(s, f, o, t) {
      if (t !== 9) return; const [x, y] = coldAt(f), [hx, hy, hw, hh] = hurtbox(o);
      verb(s, 'cold', x, y, COLD, COLD, 2, { i: f.i, fighters: false }); emit(s, 'w_snap', { x, y, w: COLD }); if (overlap(x, y, COLD, COLD, hx, hy, hw, hh)) bite(s, o);
    },
    anim: (f) => (f.ground ? [[0, 'w_open'], [5, 'w_lift'], [9, 'w_clench'], [17, 'w_clench'], [24, 'w_gather'], [31, 'stand']] : [[0, 'w_airopen'], [9, 'w_airclench'], [24, 'w_airopen'], [31, 'fall']]),
    ai: { role: 'setup', range: [0, 360] },
  },
  {
    id: 'w_gate', name: 'Winter Gate', cat: 'element', air: 'g', startup: 12, active: 3, recovery: 15,
    desc: 'Raise ice out of the floor: a tall wall to hide behind, or a low block to stand on. Uses the puddle there first, then carried water (4 or 2). It hits as it rises. Strikes break it into shards, heat melts it, and it can be jumped.',
    params: [{ id: 'x', type: 'slider', name: 'Where', min: -160, max: 280, def: 90, unit: 'px', spot: 1 }, { id: 'b', type: 'toggle', name: 'Shape', opts: ['Wall', 'Block'], def: 0 }],
    can(s, f) { const p = pool(s, f); return p.carried + p.floor >= 2 || 'Needs 2 water'; },
    hits: (s, f) => [{ at: [12, 14], box: [f.p.x, -34, f.p.b ? 76 : 48, 74], dmg: 48, stun: 24, block: 14, kb: [5, -7], launch: 1, el: 'ice', status: { chill: 90 }, pierce: 1, calm: 1 }],
    tick(s, f, o, t) {
      if (t === 1 && Math.abs(f.p.x) < 48) note(f, 'x', f.p.x < 0 ? -48 : 48);
      if (t === 6) emit(s, 'w_bubble', { x: f.x + f.face * f.p.x });
      if (t !== 12) return; const x = clamp(f.x + f.face * f.p.x, -C.HALF + 34, C.HALF - 34), c = cellOf(x), n = f.p.b ? 2 : 4;
      let u = lift(s, f.i, c - 3, c + 3, holds, n); u += take(f, n - u); if (!u) return;
      const h = f.p.b ? 44 : 32 + u * 21; raise(s, f.i, f.p.b ? 'step' : 'gate', x, u, h); emit(s, 'w_rise', { x, h }); paint(s, x, 44, FL.ICE, 240);
    },
    anim: [[0, 'w_gather'], [6, 'w_scoop'], [12, 'w_raise'], [20, 'w_raise'], [30, 'stand']], ai: { role: 'setup', range: [60, 320] },
  },
  {
    id: 'w_thaw', name: 'Thaw', cat: 'element', air: 'b', startup: 6, active: 1, recovery: 17,
    desc: 'Your ice gives way all at once and becomes a surge of water: out at them, home to you (which also refills you), or straight up. Very quick, but the ice has to be there first, and they can see it.',
    params: [{ id: 'd', type: 'choice', name: 'Way', opts: ['Out', 'Home', 'Up'], def: 0 }, { id: 'w', type: 'toggle', name: 'Which', opts: ['Nearest', 'Farthest'], def: 0 }],
    can: (s, f) => thawable(s, f).length > 0 || 'No ice of yours',
    tick(s, f, o, t) {
      if (t !== 6) return; const L = thawable(s, f); if (!L.length) return;
      L.sort((a, b) => Math.abs(a.x - f.x) - Math.abs(b.x - f.x) || (b.x - a.x) * f.face); const q = f.p.w ? L[L.length - 1] : L[0]; let u = 0;
      if (q.id) { const b = s.o.find((k) => k.id === q.id); u = b.d.u; b.d.u = 0; emit(s, 'w_melt', { x: b.x, y: b.y, w: b.w, h: b.h, v: b.d.v }); kill(s, b, 'change'); } else u = lift(s, f.i, q.a, q.b, (c) => c === FL.ICE);
      const dir = sign(o.x - q.x);
      if (f.p.d === 0) { pour(s, f, 'w_wave', u, { x: q.x, w: 56, h: 46, vx: dir * 9.5, d: { dist: 120 + 70 * u } }); remember(f, { k: 2, x: Math.round(q.x), dir, d: 260 }); }
      else if (f.p.d === 1) pour(s, f, 'w_ebb', u, { x: q.x, d: { hi: 0, k: sign(q.x - f.x) } });
      else { pour(s, f, 'w_col', u, { x: q.x, h: 150 + 12 * Math.min(4, u) }); remember(f, { k: 3, x: Math.round(q.x) }); }
    },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [3, 'w_clench'], [6, 'w_push'], [12, 'w_open'], [24, 'stand']] : [[0, 'w_aircoil'], [6, 'w_airpush'], [16, 'w_airopen'], [24, 'fall']]),
    ai: { role: 'zone', range: [0, 420] },
  },
  {
    id: 'w_breaker', name: 'Breaker', cat: 'element', air: 'g', startup: 20, active: 1, recovery: 24, can: need(3),
    desc: 'Send a big rolling wave along the floor. It picks people up and carries them, into a wall if there is one, then crashes. Set to Freeze, it stops as a block of ice instead. Costs up to 5 water. Slow: jump over it, or put stone in its way to split it.',
    params: [{ id: 'd', type: 'slider', name: 'Travel', min: 160, max: 620, def: def((s, f, o) => gap(f, o) + 170, 160, 620), unit: 'px', spot: 1 }, { id: 'z', type: 'toggle', name: 'Ending', opts: ['Crash', 'Freeze'], def: 0 }],
    tick(s, f, o, t) {
      if (t === 8) emit(s, 'w_bubble', { x: f.x + f.face * 20 }); if (t !== 20) return;
      const u = take(f, 5), x = f.x + f.face * 44; pour(s, f, 'w_wave', u, { x, w: 72, h: 40 + u * 6, vx: f.face * 7.4, d: { big: 1, dist: f.p.d, fz: f.p.z } });
      remember(f, { k: 2, x: Math.round(x), dir: f.face, d: f.p.d, big: 1 }); emit(s, 'w_roar', { x: f.x, y: -30, dir: f.face });
    },
    anim: [[0, 'w_open'], [7, 'w_scoop'], [15, 'w_heave'], [20, 'w_crash'], [30, 'w_push2'], [38, 'w_open'], [45, 'stand']], ai: { role: 'heavy', range: [70, 480] },
  },
  {
    id: 'w_skim', name: 'Skim', cat: 'move', air: 'g', startup: 4, active: 0, recovery: 5, slide: 1, low: [4, 99],
    desc: 'Slide low along the floor on your own water, under high attacks. Faster and free if you start on wet floor or ice, otherwise 1 water. Freeze turns the puddles you cross to ice. Anything solid stops you, and low attacks catch you.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: -220, max: 340, def: def((s, f, o) => Math.min(240, gap(f, o) - 50), 120, 340), unit: 'px', spot: 1 }, { id: 'z', type: 'toggle', name: 'Trail', opts: ['Flow', 'Freeze'], def: 0 }],
    can: (s, f) => f.res.c >= 1 || slick(s, f) || 'Needs 1 water, or wet floor',
    start(s, f) { note(f, 'q', slick(s, f) ? 1 : 0); }, len: (s, f) => 9 + spanOf(s, f), intr: (f) => (f.p.d < 0 ? f.iasa : 9),
    tick(s, f, o, t) {
      const n = Math.max(1, f.iasa - 9), v = (f.p.d / n) * f.face;
      if (t === 4) { if (Math.abs(f.p.d) > 60) remember(f, { k: 2, x: Math.round(f.x), dir: sign(v), d: Math.abs(f.p.d) }); if (!f.p.q) lay(s, f.i, f.x + v * 3, take(f, 1), f.p.z ? FL.ICE : FL.WET); }
      if (t >= 4 && t < 4 + n) { f.vx = v; const c = cellOf(f.x); if (f.p.z && liquid(s.fl[c])) { s.fl[c] = FL.ICE; s.ft[c] = ICELIFE; } if (t % 4 === 0) emit(s, 'w_skim', { x: f.x, dir: sign(v), z: f.p.z }); }
      else if (t >= 4 + n) f.vx *= 0.7;
    },
    anim: (f) => [[0, 'crouch'], [4, f.p.d >= 0 ? 'w_skim' : 'w_skimback'], [Math.max(5, f.iasa - 5), f.p.d >= 0 ? 'w_skim2' : 'w_skimback'], [f.iasa, 'stand']], ai: { role: 'move' },
  },
  {
    id: 'w_needles', name: 'Needles', cat: 'element', air: 'b', startup: 14, active: 1, recovery: 12, can: need(1),
    desc: 'Hang icicles in the air. After the time you set they all fly where you aimed, so you can attack alongside them. Costs 1 water each. Hits, wind or heat clear them before they go. Your own strikes set them off early.',
    params: [
      { id: 'a', type: 'aim', name: 'Aim', min: -80, max: 90, def: (s, f, o) => angleTo(o, f.x - f.face * 10, f.y - 128, -80, 90) },
      { id: 'w', type: 'slider', name: 'Fire after', min: 8, max: 90, def: 30, unit: 't', timing: 1 }, { id: 'n', type: 'slider', name: 'Count', min: 1, max: 3, def: 3, unit: '' },
    ],
    tick(s, f, o, t) {
      if (t !== 14) return; const n = Math.min(f.p.n, f.res.c), [x, y] = aim(f, f.p.a);
      for (let k = 0; k < n; k++) pour(s, f, 'w_needle', take(f, 1), { x: f.x + f.face * (14 - 26 * k), y: Math.min(-20, f.y - 122 - (k === 1 ? 16 : 0)), d: { w: f.p.w + k * 4, ax: x, ay: y, n: k, go: 0 } });
      emit(s, 'w_frost', { x: f.x, y: f.y - 124, w: 80 });
    },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [7, 'w_lift'], [14, 'w_halo'], [20, 'w_halo'], [27, 'stand']] : [[0, 'w_aircoil'], [14, 'w_airhalo'], [27, 'fall']]), ai: { role: 'setup', range: [100, 480] },
  },
  {
    id: 'w_hush', name: 'Hush', cat: 'element', air: 'b', startup: 10, active: 1, recovery: 13, can: need(3),
    desc: 'Breathe out a bank of mist. Whatever is inside is hidden from both forecasts, and anybody in it gets wet. Snap Freeze makes it fall as ice; Ebb drinks it back. Costs 3 water. Wind pushes it away, heat lifts it.',
    params: [{ id: 'x', type: 'slider', name: 'Where', min: -200, max: 340, def: def((s, f, o) => gap(f, o) * 0.6, 0, 340), unit: 'px', spot: 1 }],
    tick(s, f, o, t) { if (t === 10) { pour(s, f, 'w_mist', take(f, 3), { x: clamp(f.x + f.face * f.p.x, -C.HALF, C.HALF), y: -78 }); emit(s, 'w_breathe', { x: f.x, y: f.y - 70, dir: f.face }); } },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [5, 'w_halo'], [10, 'w_open'], [17, 'w_open'], [24, 'stand']] : [[0, 'w_aircoil'], [10, 'w_airopen'], [24, 'fall']]), ai: { role: 'setup', range: [60, 460] },
  },
  {
    id: 'w_undertow', name: 'Undertow', cat: 'element', air: 'g', startup: 11, active: 3, recovery: 18, onHit: 26,
    desc: 'The puddle they are standing in yanks their feet away. It hits low and from far off, but only on wet floor. Free. Guard low, jump, or stand on dry ground.',
    params: [{ id: 'z', type: 'toggle', name: 'Pull', opts: ['In', 'Away'], def: 0 }],
    can: (s) => anyFloor(s, FL.WET) || 'No wet floor',
    hits(s, f, o) { if (f.t < 11 || !o.ground || o.on || gap(f, o) > PULL || floorAt(s, o.x) !== FL.WET) return []; return [{ at: [11, 13], box: [(o.x - f.x) * f.face, o.y - f.y - 16, 40, 34], dmg: 54, stun: 26, block: 14, h: 'low', kb: [f.p.z ? 7 : -7, -5], launch: 1, kd: 1, el: 'water', status: { wet: 260 }, pierce: 1 }]; },
    tick(s, f, o, t) { if (t === 4) emit(s, 'w_bubble', { x: o.x }); if (t === 11 && gap(f, o) <= PULL && floorAt(s, o.x) === FL.WET) emit(s, 'w_swirl', { x: o.x, dir: f.p.z ? f.face : -f.face }); },
    anim: (f) => [[0, 'w_open'], [5, 'w_reachlow'], [11, f.p.z ? 'w_crash' : 'w_scoop'], [19, f.p.z ? 'w_push2' : 'w_gather'], [32, 'stand']], ai: { role: 'poke', range: [60, PULL] },
  },
  {
    id: 'w_upwell', name: 'Upwell', cat: 'element', air: 'g', startup: 13, active: 1, recovery: 24,
    desc: 'A column of water bursts out of any wet spot on the stage and throws them into the air. Under your own feet it lifts you unharmed. Freeze makes it a tall pillar of ice that stays. Free. They can see every puddle: stay off them, or move when one bubbles.',
    params: [{ id: 'x', type: 'slider', name: 'Which spot', min: -420, max: 520, def: def((s, f, o) => { const c = wetNear(s, o.x, sign(o.x - f.x)); return c < 0 ? 100 : (cellX(c) - f.x) * sign(o.x - f.x); }, -420, 520), unit: 'px', spot: 1 }, { id: 'z', type: 'toggle', name: 'Phase', opts: ['Flow', 'Freeze'], def: 0 }],
    can: (s) => anyFloor(s, FL.WET) || 'No wet floor',
    start(s, f) { note(f, 'c', wetNear(s, f.x + f.face * f.p.x, f.face)); },
    tick(s, f, o, t) {
      const c = f.p.c; if (c < 0) return; if (t % 4 === 1 && t < 12) emit(s, 'w_bubble', { x: cellX(c) });
      if (t !== 13 || s.fl[c] !== FL.WET) return; const x = clamp(cellX(c), -C.HALF + 24, C.HALF - 24), u = lift(s, f.i, c - 3, c + 3, (q) => q === FL.WET, 2);
      remember(f, { k: 3, x: Math.round(x) });
      if (!f.p.z) { pour(s, f, 'w_col', u, { x }); return; }
      raise(s, f.i, 'pillar', x, u); emit(s, 'w_rise', { x, h: 132 });
      if (Math.abs(o.x - x) < 40 && o.y > -40) note(f, 'b', 1);
    },
    hits: (s, f, o) => (f.p.b ? [{ at: [13, 13], box: [(o.x - f.x) * f.face, o.y - f.y - 46, 20, 40], dmg: 54, stun: 30, block: 16, kb: [2.5, -10], launch: 1, el: 'ice', status: { chill: 90 }, pierce: 1, calm: 1 }] : []),
    anim: [[0, 'w_open'], [6, 'w_scoop'], [13, 'w_raise'], [22, 'w_raise'], [30, 'w_open'], [38, 'stand']], ai: { role: 'launch', range: [0, 500] },
  },
  {
    id: 'w_reach', name: 'Long Reach', cat: 'strike', air: 'g', startup: 16, active: 4, recovery: 22, onHit: 42, can: need(2),
    desc: 'An arm of water takes hold of them from far away, swings them overhead and throws them where you aim. Guard does not stop it. Costs 2 water. Any hit on you cuts the arm; jumping or something solid in between avoids it.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: 80, max: 230, def: def((s, f, o) => gap(f, o), 80, 230), unit: 'px', spot: 1 }, { id: 'a', type: 'aim', name: 'Throw', min: 0, max: 180, def: 35 }],
    hits: (s, f) => [{ at: [16, 19], box: [f.p.d, -50, 58, 56], h: 'grab', dmg: 0, stun: 60, kb: [0, 0], stop: 6, onHit(q, a, v) { v.st = 'held'; v.t = 0; v.vx = v.vy = 0; a.t = 20; a.pend = 'reach'; a.vx = 0; note(a, 'sx', Math.round(Math.abs(v.x - a.x))); } }],
    tick(s, f, v, t) {
      if (t === 15) lay(s, f.i, f.x + f.face * f.p.d, take(f, 2)); // the arm wets the floor where it grasps
      if (f.pend !== 'reach') return;
      if (v.st !== 'held') { f.pend = null; return; }
      if (t < 34) { // up and over in an arc towards the side she aimed at
        const u = (t - 20) / 14, a = f.p.a > 90 ? 14 + 150 * u : 10 + 70 * sind(u * 180), r = f.p.sx + (92 - f.p.sx) * u;
        v.t = 0; v.x = clamp(f.x + f.face * cosd(a) * r, -C.HALF + 17, C.HALF - 17); v.y = Math.min(0, f.y - sind(a) * r * 1.05 + 10); v.vx = v.vy = 0; if (v.y < 0) { v.ground = 0; v.on = 0; }
      }
      if (t === 34) { f.pend = null; const [x, y] = aim(f, f.p.a); v.st = 'idle'; strike(s, v, { dmg: 92, stun: 28, kb: [Math.abs(x) * 12, Math.min(-3.5, y * 11)], launch: 1, kd: 1, wall: 1, el: 'water', status: { wet: 280 } }, { i: f.i, x: f.x, dir: sign(x), key: 'w_reach', o: 1 }); }
    },
    anim: (f) => [[0, 'w_gather'], [8, 'w_coilback'], [15, 'w_reachout'], ...(f.p.sx === undefined ? [[26, 'w_draw']] : [[20, 'w_grasp'], [27, 'w_overhead'], [34, f.p.a > 90 ? 'w_flingback' : 'w_crash']]), [42, 'stand']], ai: { role: 'grab', range: [62, 255] },
  },
  {
    id: 'w_hands', name: 'Rolling Hands', cat: 'guard', air: 'g', startup: 3, active: 12, recovery: 11, rootOk: 1, nolate: 1, intr: (f) => (f.iasa < 26 ? 0 : 21),
    desc: 'Circling palms turn one strike or projectile aside and soak whoever swung it. You act at once while they are still off balance. Pick the right height. Free. Does nothing against grabs, and a miss leaves you open.',
    params: [{ id: 'h', type: 'toggle', name: 'Height', opts: ['High', 'Low'], def: 0 }],
    counter(s, f, a, h, src) {
      if (h.h === 'grab' || h.unblock || f.t < 3 || f.t > 14 || (Math.abs(src.x - f.x) > 4 && sign(src.x - f.x) !== f.face) || (h.h || 'mid') === (f.p.h ? 'high' : 'low')) return 0;
      f.iasa = Math.min(f.iasa, f.t + 2); f.vx = 0; s.stop = Math.max(s.stop, 9);
      if (a && !src.o) { a.iasa += 6; a.vx = -a.face * 1.5; a.fx.wet = Math.max(a.fx.wet, 200); }
      emit(s, 'w_turn', { i: f.i, x: f.x + f.face * 26, y: f.y - (f.p.h ? 34 : 64), el: h.el || 'body', dir: f.face }); return 'turned';
    },
    anim: (f) => (f.p.h ? [[0, 'w_gather'], [3, 'w_rolllow'], [9, 'w_rolllow2'], [15, 'w_rolllow'], [26, 'stand']] : [[0, 'w_gather'], [3, 'w_roll1'], [7, 'w_roll2'], [11, 'w_roll3'], [15, 'w_roll1'], [26, 'stand']]), ai: { role: 'guard', range: [0, 110] },
  },
  {
    id: 'w_cradle', name: 'Cradle', cat: 'guard', air: 'g', startup: 18, active: 20, recovery: 8, rootOk: 1, nolate: 1,
    desc: 'Water closes over fresh wounds and heals part of the damage you just took. Older wounds do not heal. Costs 3 water, which then lies around your feet. Any hit stops it.',
    params: [{ id: 'n', type: 'slider', name: 'Hold', min: 10, max: 30, def: 20, unit: 't' }], len: (s, f) => 26 + f.p.n, intr: (f) => f.iasa,
    can: (s, f) => (f.res.hurt < 12 ? 'No fresh wounds' : f.res.c >= 3 || 'Needs 3 water'),
    tick(s, f, o, t) {
      if (t === 4) f.res.rg += take(f, 3);
      if (t >= 18 && t < 18 + f.p.n && f.res.hurt > 0) { const h = Math.min(3, f.res.hurt, f.maxhp - f.hp); f.hp += h; f.res.lh = f.hp; f.res.hurt -= Math.max(1, h); if (t % 5 === 0) emit(s, 'w_heal', { i: f.i, x: f.x, y: f.y - 50, n: h }); }
      if (t === 18 + f.p.n) spill(s, f);
    },
    anim: (f) => [[0, 'w_gather'], [9, 'w_cradle'], [18 + (f.p.n >> 1), 'w_cradle2'], [18 + f.p.n, 'w_cradle'], [26 + f.p.n, 'stand']], ai: { role: 'setup', range: [260, 1200] },
  },
  {
    id: 'w_wheel', name: 'Waterwheel', cat: 'guard', air: 'b', startup: 4, active: 16, recovery: 16, rootOk: 1, nolate: 1, intr: (f) => (f.res.w ? 0 : 28), can: (s, f) => (f.res.w ? 'Already holding a blow' : need(2)(s, f)),
    desc: 'Spin a ring of water that catches one blow or projectile from any side and keeps its force. You then get Give Back: send it out again at any angle, free. Lightning is only caught in the first moments of the spin. Grabs, a second hit, and fire (it boils the ring) beat it.',
    tick(s, f, o, t) { if (t === 3) f.res.rg += take(f, 2); if (t === 22 && !f.res.w) { f.res.c += f.res.rg; f.res.rg = 0; } },
    counter(s, f, a, h, src) {
      const r = f.res; if (h.h === 'grab' || f.t < 4 || f.t > 20 || r.w || !r.rg || (h.el === 'bolt' && f.t > 9)) return 0;
      s.stop = Math.max(s.stop, 11);
      if (h.el === 'fire') { boil(s, f.i, f.x, f.y - 60, r.rg); r.rg = 0; f.vx = (src.dir || 1) * 5; return 'boiled'; } // stopped, but the ring is gone
      r.w = Math.max(1, Math.round(h.dmg || 0)); r.we = h.el === 'bolt' ? 1 : 0; r.wt = 260; f.iasa = Math.min(f.iasa, f.t + 2); if (a && !src.o) a.vx = -a.face * 2;
      emit(s, 'w_catch', { i: f.i, x: f.x, y: f.y - 56, el: h.el || 'body', dmg: r.w }); return 'caught';
    },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [4, 'w_wheel1'], [9, 'w_wheel2'], [14, 'w_wheel3'], [20, 'w_wheel1'], [36, 'stand']] : [[0, 'w_aircoil'], [4, 'w_airhalo'], [20, 'w_airopen'], [36, 'fall']]), ai: { role: 'guard', range: [0, 420] },
  },
  {
    id: 'w_give', name: 'Give Back', cat: 'element', air: 'b', startup: 6, active: 1, recovery: 14, nofeint: 1, can: (s, f) => f.res.w > 0 || 'Nothing caught',
    desc: 'Release the blow you caught with Waterwheel, at any angle. The harder the blow, the harder it returns. It fades if you wait too long or get hit.',
    params: [{ id: 'a', type: 'aim', name: 'Angle', min: -90, max: 269, def: (s, f, o) => angleTo(o, f.x, f.y - 56, -90, 90) }],
    tick(s, f, o, t) {
      if (t !== 6 || !f.res.w) return; const r = f.res, [x, y] = aim(f, f.p.a), v = r.we ? 24 : 14, u = r.rg; r.rg = 0;
      pour(s, f, 'w_gift', u, { x: f.x + x * 30, y: Math.min(-24, f.y - 56 + y * 30), vx: x * v, vy: y * v, d: { dmg: clamp(Math.round(r.w * 0.95) + 12, 48, 130), z: r.we } }); r.w = 0; r.wt = 0; emit(s, 'w_loose', { x: f.x, y: f.y - 56, vx: x * v, vy: y * v });
    },
    anim: (f) => (f.ground ? [[0, 'w_wheel3'], [3, 'w_coilback'], [6, 'w_push'], [13, 'w_open'], [21, 'stand']] : [[0, 'w_airhalo'], [6, 'w_airpush'], [21, 'fall']]), ai: { role: 'poke', range: [0, 460] },
  },
  {
    id: 'w_tide', name: 'High Tide', cat: 'super', air: 'g', startup: 14, active: 1, recovery: 20, cost: { spirit: 100 },
    desc: 'Your scattered water comes home, then the whole floor floods for about two turns. The first swell knocks standing opponents off their feet: guard low or be in the air. While it is flooded, every water move can start anywhere.',
    tick(s, f, o, t) {
      if (t === 6) emit(s, 'w_tide', { i: f.i, x: f.x }); if (t !== 14) return; const r = f.res;
      r.c += r.fl + r.sky; r.fl = 0; r.sky = 0; r.o0 = 0; r.o1 = 0;
      verb(s, 'wet', 0, -4, 1290, 30, 2, { i: f.i, fighters: false }); paint(s, 0, 1280, FL.WET, 520); // borrowed water: nobody owns it, so it never enters the count
    },
    hits: (s, f, o) => (f.t === 14 && o.ground && !o.on ? [{ at: [14, 14], box: [(o.x - f.x) * f.face, o.y - f.y - 20, 30, 30], dir: sign(o.x - f.x) * f.face, dmg: 80, stun: 30, block: 18, h: 'low', kb: [3, -7.5], launch: 1, kd: 1, el: 'water', status: { wet: 300 }, pierce: 1, calm: 1 }] : []),
    anim: [[0, 'w_reachlow'], [8, 'w_scoop'], [14, 'w_raise'], [25, 'w_open'], [35, 'stand']], ai: { role: 'super', range: [0, 1280] },
  },
  {
    id: 'w_river', name: 'The River Repeats', cat: 'super', air: 'b', startup: 12, active: 21, recovery: 17, cost: { spirit: 200 },
    desc: 'Your last three water paths flow again, one after another, exactly where they first went. Costs no water. They can remember the paths too, and stand somewhere else.',
    can: (s, f) => f.res.path.length > 0 || 'No water paths yet',
    tick(s, f, o, t) {
      const k = (t - 12) / 10; if (k < 0 || k > 2 || k !== Math.floor(k)) return; const p = f.res.path[k]; if (!p) return;
      emit(s, 'w_echo', { x: p.x, y: p.y ?? -20, k: p.k });
      if (p.k < 2) for (let n = 0; n < p.n; n++) pour(s, f, 'w_jet', 0, { x: p.x + p.ax * (34 + n * 30), y: Math.min(-14, p.y + p.ay * (34 + n * 30)), vx: p.ax * 13, vy: p.ay * 13, d: { g: -s.nid + n, k: 9 - n, e: 1 } });
      else if (p.k === 2) pour(s, f, 'w_wave', 0, { x: p.x, w: 64, h: 56, vx: p.dir * 10, d: { dist: Math.max(260, p.d), e: 1, big: p.big || 0 } });
      else pour(s, f, 'w_col', 0, { x: p.x, d: { e: 1 } });
    },
    anim: (f) => (f.ground ? [[0, 'w_gather'], [8, 'w_open'], [12, 'w_wheel1'], [18, 'w_wheel2'], [24, 'w_wheel3'], [30, 'w_wheel1'], [36, 'w_push2'], [50, 'stand']] : [[0, 'w_aircoil'], [12, 'w_airhalo'], [34, 'w_airopen'], [50, 'fall']]), ai: { role: 'super', range: [0, 700] },
  },
  {
    id: 'w_quiet', name: 'Absolute Quiet', cat: 'super', air: 'g', startup: 12, active: 26, recovery: 20, cost: { spirit: 200 },
    desc: 'Every liquid on the stage freezes at once, holds for a breath, then shatters. Soaked opponents and anyone standing on wet floor or ice are caught, guard or not. A dry opponent on dry floor, or in the air, is safe.',
    tick(s, f, o, t) {
      const under = o.ground && !o.on ? floorAt(s, o.x) : 0;
      if (t === 12) {
        const caught = o.fx.wet > 0 || under === FL.WET || under === FL.ICE; note(f, 'c', caught ? 1 : 0);
        verb(s, 'cold', 0, -300, 1300, 660, 3, { i: f.i, fighters: false }); emit(s, 'w_quiet', { i: f.i, x: f.x });
        if (caught) bite(s, o, 30);
      }
      if (t === 36) {
        emit(s, 'w_quiet2', { x: f.x }); const L = s.o.filter((q) => !q.dead && q.k === 'w_ice' && q.d.wo === f.i); for (const q of L) shatter(s, q, f.i, sign(o.x - q.x));
        if (under === FL.ICE || (f.p.hit && o.st === 'hit')) note(f, 'c', 2);
        for (let c = 0; c < CELLS; c++) if (s.fl[c] === FL.ICE) { s.fl[c] = FL.WET; s.ft[c] = WETLIFE; if (c % 2) emit(s, 'w_chip', { x: cellX(c), y: -6, vx: 0 }); }
      }
    },
    hits(s, f, o) {
      const at = [(o.x - f.x) * f.face, o.y - f.y - 20, 30, 30];
      if (f.t === 12 && f.p.c) return [{ at: [12, 12], g: 0, box: at, dmg: 60, stun: 38, kb: [0, 0], launch: o.ground ? 0 : 1, el: 'ice', unblock: 1, stop: 14, status: { frozen: 28, chill: 160 }, pierce: 1, calm: 1, onHit(q, a) { note(a, 'hit', 1); } }];
      if (f.t === 36 && f.p.c === 2) return [{ at: [36, 36], g: 1, box: at, dir: sign(o.x - f.x) * f.face, dmg: 170, stun: 34, block: 20, h: 'low', kb: [4, -10], launch: 1, kd: 1, el: 'ice', pierce: 1, calm: 1 }];
      return [];
    },
    anim: [[0, 'w_halo'], [8, 'w_lift'], [12, 'w_clench'], [33, 'w_clench'], [36, 'w_burst'], [46, 'w_open'], [58, 'stand']], ai: { role: 'super', range: [0, 1280] },
  },
];

defineFighter('water', {
  name: 'Ondra', epithet: 'the Unhurried', hp: 1000, airOpts: 2,
  blurb: 'Twelve measures of water, never more and never less. Leave it where they will stand, then freeze it, raise it, or call it home through their back.',
  init: () => ({ c: POOL, fl: 0, o0: 0, o1: 0, sky: 0, dt: 0, rg: 0, w: 0, we: 0, wt: 0, hurt: 0, lh: 1000, path: [] }),
  upkeep(s, f) {
    const r = f.res; let n = 0;
    if (r.o0 || r.o1) for (let c = 0; c < CELLS; c++) if (has(r, c)) {
      const t = s.fl[c]; if (!holds(t)) { drop(r, c); continue; }
      if (t === FL.ICE && s.ft[c] <= 1) { s.fl[c] = FL.WET; s.ft[c] = WETLIFE; } // old ice melts rather than vanishing
      n++;
    }
    const sup = Math.ceil(n / K); if (r.fl > sup) { r.sky += r.fl - sup; r.fl = sup; }
    if (!r.fl && n) { r.o0 = 0; r.o1 = 0; }
    if (r.sky > 0) { if (++r.dt >= DRIP) { r.dt = 0; r.sky--; r.c++; emit(s, 'w_drip', { i: f.i, x: f.x, y: f.y - 110, n: 1 }); } } else r.dt = 0;
    // a caught blow is kept for a while; a ring with nobody turning it falls
    if (r.w && (--r.wt <= 0 || f.st === 'hit' || f.st === 'down' || f.st === 'held')) spill(s, f);
    if (r.rg && !r.w && !(f.st === 'move' && HOLD[f.m])) spill(s, f);
    // only fresh wounds can be healed by Cradle
    if (f.hp < r.lh) r.hurt = Math.min(200, r.hurt + Math.round((r.lh - f.hp) * 0.6)); else if (r.hurt > 0 && s.tick % 7 === 0 && f.st !== 'hit') r.hurt--;
    r.lh = f.hp;
  },
  gauges(s, f) {
    const p = pool(s, f), G = [{
      id: 'pool', label: 'Pool', kind: 'split', v: p.carried, max: POOL, color: '#4db4e6', hint: 'All 12 measures of water: carried, on the floor, frozen, in the air, or boiled off (one drips back about every turn).',
      parts: [{ v: p.carried, color: '#4db4e6', name: 'carried' }, { v: p.floor, color: '#2a6fb0', name: 'floor' }, { v: p.ice, color: '#d9f4ff', name: 'ice' }, { v: p.air, color: '#9fb8d8', name: 'air' }, { v: p.sky, color: '#4a4f6e', name: 'sky' }],
    }];
    if (f.res.w) G.push({ id: 'caught', label: 'Caught', kind: 'text', v: f.res.we ? 'Lightning' : 'Blow ' + f.res.w, max: 1, color: '#eaf7ff', hint: 'Use Give Back before it fades.' });
    return G;
  },
  moves: MOVES,
});
