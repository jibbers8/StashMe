// Rules that a single match can add on top of the normal ones: conditions of the place, teachings a fighter has picked up,
// and what makes a boss a boss. All of it is plain data on the match, so replays, take-overs and the computer's look-ahead
// need to know nothing about it:
//   createMatch({ a, b, seed, stage, mods: { w: ['flood'], p: [['cut'], ['peak_fire']], hp: [640, 0], max: [0, 1300], look: [1, 0] } })
//   w: conditions of the place; p: rules per seat; hp, max: health to start with and at most (0 = as usual); look: colour set
// The running state keeps them as s.mods = { w, p, v }, where v is one small notebook per seat. Without mods there is no
// s.mods, and every hook in the engine is one line marked "// mods" that is then never entered.
import { OBJECTS, FIGHTERS } from './registry.js';
import { C, spawn, strike, status, emit, foe, giveBreath, gain, moveDef, modeOf, toIdle, isSolid } from './engine.js';
import { FL, CELLS, floorAt, paint, cellX, countFloor } from './chem.js';
import { clamp, sign, rnd } from './math.js';

// ───────────── quick duels ─────────────
// Everybody has the same health, so that nobody reads a difference as unfair; how hard each of them hits is what balances them.
export const QUICK_LIFE = 200, QUICK_HIT = { earth: 0.47, water: 0.56, fire: 1.55, air: 1.42 }, QUICK_GAP = 80, QUICK_LATE = 8;
/** the eight moves of a quick duel, in the order they are shown: four that everybody has, three of one's own, one super */
export const QUICK = {
  earth: ['e_gravel', 'guard', 'grab', 'step', 'e_rampart', 'e_palm', 'e_riser', 'e_landmark'],
  water: ['w_palm', 'guard', 'grab', 'step', 'w_lash', 'w_snap', 'w_breaker', 'w_tide'],
  fire: ['f_flint', 'guard', 'grab', 'step', 'f_lance', 'f_kickoff', 'f_wheel', 'f_crown'],
  air: ['a_brush', 'guard', 'grab', 'step', 'a_pin', 'a_still', 'a_lift', 'a_everything'],
};
/** the one thing to know about each of them */
export const QUICK_TRICK = {
  earth: { say: 'Raise a wall, then punch it at them.', moves: ['e_rampart', 'e_palm'] },
  water: { say: 'Soak them, then freeze them to the floor.', moves: ['w_lash', 'w_snap'] },
  fire: { say: 'Set the floor alight, then make it all erupt.', moves: ['f_wheel', 'f_crown'] },
  air: { say: 'Step to gather speed, then let it all out at once.', moves: ['step', 'a_still'] },
};
/** one opening takes a third of a life and then less and less: a round is three good ideas, never a single one */
const QUICK_CAP = { earth: 0.32, water: 0.3, fire: 0.47, air: 0.46 };
/** the same two dials when every move is allowed */
export const EVERY_HIT = { earth: 0.92, water: 0.74, fire: 0.43, air: 0.94 }; const EVERY_CAP = { earth: 0.44, water: 0.42, fire: 0.33, air: 0.44 };
const quickDmg = (s, a, v, base) => { const late = s.mods.x.late, all = s.mods.all, cap = (a ? (all ? EVERY_CAP : QUICK_CAP)[a.kind] : 0.32) * (late ? 1.25 : 1), dmg = Math.round(base * (a ? (all ? EVERY_HIT : QUICK_HIT)[a.kind] : 1) * (late ? 1.5 : 1)), left = Math.max(0, v.maxhp * cap - v.comboDmg); return dmg <= left ? dmg : Math.round(left + (dmg - left) * 0.3); };
export const isQuick = (s) => !!(s.mods && s.mods.q);
/** short rounds ask nothing of somebody who is being hit or recovering, so nobody has an answer there, the computer included */
const LONG = ['brace', 'rupture', 'exhale'];
/** may this move be used in this match at all? In the air there is also a way down */
export const inPlay = (s, f, id) => !isQuick(s) || (s.mods.all && !LONG.includes(id)) || QUICK[f.kind].includes(id) || id === 'keep' || (!f.ground && (id === 'plunge' || id === 'wait'));

const every = (s, n) => s.tick % n === 0;
const dist = (a, b) => Math.abs(a.x - b.x);
const heal = (f, n) => { if (f.hp > 0) f.hp = Math.min(f.maxhp, f.hp + n); };
const beaten = (f) => f.st === 'hit' || f.st === 'down' || f.st === 'held';
/** a blow dealt by a rule rather than by a move. Its key starts with m_, and such blows never set off further rules */
const blow = (s, f, v, key, h) => strike(s, v, { stun: 20, kb: [4, -4], launch: 1, el: 'body', ...h }, { i: f.i, x: f.x, dir: sign(v.x - f.x || f.face), o: 1, key: 'm_' + key });
/** change floor cells: only those of a type in `from`, optionally only where test(x) holds */
function relay(s, from, to, life, test) { for (let c = 0; c < CELLS; c++) if (from.includes(s.fl[c]) && (!test || test(cellX(c)))) { s.fl[c] = to; s.ft[c] = life; } }
const note = (s, f, id) => emit(s, 'mod', { i: f.i, id, x: f.x, y: f.y - 60 });
/** which way the wind of `gale` blows: it turns every six seconds and rests for the first of them */
export const windOf = (s) => (s.tick % 360 < 60 ? 0 : (Math.floor(s.tick / 360) + s.mods.flip) % 2 ? -1 : 1);

function slab(s, own, x, h) {
  if (!OBJECTS.e_slab || Math.abs(x) > 610) return;
  const hp = 60 + Math.round(h * 0.5), o = spawn(s, 'e_slab', { own, x, y: -h / 2, w: 26, h, hp, d: { s: 'rest', firm: 1, H: h, hp0: hp, m: 0, hot: 0, heat: 0, wet: 0, frost: 0, zap: 0, dir: s.f[own].face, lean: 0, r: 0, sunk: 0, b: 0, jolt: 0, src: 0, sd: 0 } });
  o.d.sd = o.id;
}
function lane(s, own, x, y, dir) { if (OBJECTS.a_lane) spawn(s, 'a_lane', { own, x: clamp(x, -600, 600), y, d: { L: 290, W: 82, r: 0.8, a: dir > 0 ? 0 : 180, ux: dir, uy: 0, el: '', elt: 0 } }); }

/** what each element's ground looks like when its keeper has had time to prepare it, and the rule that keeps it so */
const FIELD = {
  earth: { set(s, f) { for (const d of [-90, 110, 230]) slab(s, f.i, clamp(f.x + f.face * d, -600, 600), d === 110 ? 84 : 118); f.res.foot = 3; }, tick(s, f) { if (!beaten(f) && every(s, 60)) f.res.foot = Math.min(3, f.res.foot + 1); } },
  water: { set(s, f) { relay(s, [FL.DRY, FL.SAND, FL.FIRE], FL.WET, 900, (x) => (x - f.x) * f.face > -200 && Math.abs(x - f.x) < 460); relay(s, [FL.WET], FL.ICE, 720, (x) => Math.abs(x - f.x - f.face * 230) < 90); }, tick(s, f) { if (every(s, 45)) relay(s, [FL.DRY], FL.WET, 900, (x) => Math.abs(x) < 330); } },
  fire: { set(s, f) { for (const x of [-360, 0, 360]) paint(s, x, x ? 160 : 80, FL.FIRE, 260); f.res.flame = Math.max(f.res.flame, 6); }, tick(s, f) { f.fx.burn = 0; if (every(s, 50)) f.res.flame = Math.min(6, f.res.flame + 1); if (every(s, 40) && countFloor(s, FL.FIRE) < 26) relay(s, [FL.FIRE], FL.FIRE, 260); } },
  air: { set(s, f) { lane(s, f.i, f.x + f.face * 170, -60, f.face); lane(s, f.i, 0, -230, -f.face); }, tick(s, f) { for (const o of s.o) if (o.k === 'a_lane' && o.own === f.i && o.t > 200) o.t = 200; } },
};
const gate = (el, name, text) => ({ k: 'boss', el, name, text, start: FIELD[el].set, tick: FIELD[el].tick });
/** a second phase: at half health they shake everything off, and the ground turns into their own */
const peak = (el, name, text) => ({
  k: 'boss', el, name, text,
  dmgIn: (s, f, a, h, src, dmg, v) => (v.ph ? dmg : Math.min(dmg, f.hp - 1)),
  tick(s, f, o, v) {
    if (v.ph) return FIELD[el].tick(s, f, o, v);
    if (f.hp > f.maxhp / 2 || f.st === 'held') return;
    v.ph = 1; toIdle(f); f.q = null; f.combo = 0; f.comboDmg = 0; f.used = {}; f.stun = 0; f.splat = 0; f.vx = 0; f.vy = f.ground ? 0 : -3; f.inv = 40; f.fx.root = f.fx.frozen = f.fx.burn = 0;
    f.spirit = C.SPIRIT; f.breath = C.BREATH; f.rupture = C.RUPTURE; f.poise = C.POISE; if (o.st !== 'down') blow(s, f, o, 'phase', { dmg: 0, stun: 26, kb: [dist(f, o) < 260 ? 10 : 4, -6], unblock: 1 });
    FIELD[el].set(s, f); s.stop = Math.max(s.stop, 24); emit(s, 'rupture', { i: f.i, x: f.x, y: f.y - 46 }); emit(s, 'phase', { i: f.i, x: f.x, y: f.y - 46 });
  },
});

/**
 * Hooks, all optional. f is the fighter who has the rule, o the other one, v the notebook:
 *   start(s, f, o, v)  tick(s, f, o, v)  move(s, f, m, v): f begins a move
 *   dmgOut / dmgIn(s, f, other, h, src, dmg, v, ctr, fresh) -> dmg     hit(s, f, o, h, src, dmg, v, ctr, fresh): f landed a blow
 *   parry(s, f, a, h, src, v): f guarded perfectly
 * Conditions (k 'world') have start(s, x) and tick(s, x), and now(s): a word on what they are doing at the moment.
 */
export const MODS = {
  // ───────────── conditions of the place ─────────────
  flood: { k: 'world', el: 'water', name: 'Flooded floor', text: 'The whole floor is under water and fills up again wherever it dries.', start(s) { relay(s, [FL.DRY], FL.WET, 900); }, tick(s) { if (every(s, 40)) relay(s, [FL.DRY], FL.WET, 900); } },
  frost: { k: 'world', el: 'water', name: 'Hard frost', text: 'The middle of the floor is ice, and any water spilled anywhere freezes.', start(s) { relay(s, [FL.DRY], FL.ICE, 720, (x) => Math.abs(x) < 280); }, tick(s) { if (every(s, 50)) { relay(s, [FL.WET], FL.ICE, 720); relay(s, [FL.DRY], FL.ICE, 720, (x) => Math.abs(x) < 280); } } },
  embers: { k: 'world', el: 'fire', name: 'Fires that stay lit', text: 'Two fires are burning, and no fire on the floor goes out by itself. Water and cold still work.', start(s) { for (const x of [-330, 330]) paint(s, x, 120, FL.FIRE, 260); }, tick(s) { if (every(s, 40) && countFloor(s, FL.FIRE) <= 26) relay(s, [FL.FIRE], FL.FIRE, 260); } },
  temper: { k: 'world', el: 'fire', name: 'Hot tempers', text: 'Everyone starts with full Spirit and it keeps climbing. Expect supers.', start(s) { for (const f of s.f) f.spirit = C.SPIRIT; }, tick(s) { if (every(s, 6)) for (const f of s.f) gain(f, 1); } },
  mire: { k: 'world', el: 'earth', name: 'Soft ground', text: 'Deep mud at both ends of the floor. Backing away is slow going.', start(s) { relay(s, [FL.DRY], FL.MUD, 600, (x) => Math.abs(x) > 210); }, tick(s) { if (every(s, 50)) relay(s, [FL.DRY, FL.WET], FL.MUD, 600, (x) => Math.abs(x) > 210); } },
  walls: { k: 'world', el: 'earth', name: 'Sharp walls', text: 'Being thrown into a wall or a rock hurts far more than usual.', tick(s, x) { for (const f of s.f) { if (f.splat && !x['s' + f.i] && f.hp > 1) { f.hp = Math.max(1, f.hp - 45); f.comboDmg += 45; emit(s, 'slam', { i: f.i, x: f.x + sign(f.x) * 16, y: f.y - 46, dmg: 45, dir: sign(f.x), k: 'wall' }); } x['s' + f.i] = f.splat; } } },
  thin: { k: 'world', el: 'air', name: 'Thin air', text: 'Nobody can hold more than two Breath, and it comes back at half the speed.', tick(s) { for (const f of s.f) { if (f.breath > 2) f.breath = 2; if (s.tick % 2 && f.breathT > 0) f.breathT--; } } },
  gale: {
    k: 'world', el: 'air', name: 'Strong wind', text: 'A wind that turns every six seconds. It carries anyone in the air and anything thrown.', now: (s) => ['blowing left', 'calm, about to turn', 'blowing right'][windOf(s) + 1],
    tick(s) { const d = windOf(s); if (!d) return; for (const f of s.f) if (!f.ground && f.st !== 'held') f.vx += d * 0.17; for (const o of s.o) if (!o.dead && (o.vx || o.vy) && !OBJECTS[o.k].zone && !isSolid(o)) o.vx += d * 0.13; },
  },
  heavy: { k: 'world', el: 'air', name: 'Heavy air', text: 'Everybody falls faster. Jumps are short, and so are combos in the air.', tick(s) { for (const f of s.f) if (!f.ground && f.st !== 'held') f.vy = Math.min(C.MAXFALL, f.vy + 0.27); } },
  // ───────────── a smaller game: eight moves each, short rounds, nothing to look up (docs/FEEL.md) ─────────────
  quick: {
    k: 'rule', name: 'Quick duel', text: 'Eight moves each, short rounds, and nobody is hit more than three times in a row.',
    start(s, x) { for (const f of s.f) { const k = f.hp / f.maxhp; f.x = f.i ? QUICK_GAP : -QUICK_GAP; f.maxhp = Math.round((f.maxhp / (Math.round(((FIGHTERS[f.kind].hp || C.HP) * C.LIFE) / 10) * 10)) * QUICK_LIFE); f.hp = Math.max(1, Math.round(f.maxhp * k)); f.rupture = 0; if (f.res && f.res.lh !== undefined) f.res.lh = f.hp; f.spirit = Math.max(f.spirit, 40); } x.c = [0, 0]; x.t = [-1, -1]; x.s = [s.f[0].spirit, s.f[1].spirit]; },
    tick(s, x) {
      if (s.turn > QUICK_LATE && !x.late && !x.calm) { x.late = 1; emit(s, 'late', {}); } // nobody can hold their breath for ever: from here on everything hits harder
      for (const e of s.ev) if (e.e === 'hit') { if (e.n === 1) { x.c[e.i] = 1; x.t[e.i] = s.turn; } else if (x.t[e.i] !== s.turn) { x.c[e.i]++; x.t[e.i] = s.turn; } }
      for (const f of s.f) {
        const i = f.i, o = s.f[1 - i]; f.poise = C.POISE; f.rupture = 0; f.stale = 0; // three gauges that a short round has no use for
        if (f.spirit > x.s[i]) f.spirit = Math.min(C.SPIRIT, f.spirit + (f.spirit - x.s[i])); x.s[i] = f.spirit; // and one that has to fill in time
        if (x.c[i] >= 3 && f.st === 'hit' && f.hp > 0 && modeOf(s, o) === 'free') { toIdle(f); f.combo = 0; f.comboDmg = 0; f.used = {}; f.stun = 0; f.splat = 0; f.inv = 16; f.vx = sign(f.x - o.x || -f.face) * 5; f.fx.root = f.fx.frozen = 0; x.c[i] = 0; emit(s, 'tech', { i, x: f.x, y: f.y - 50 }); emit(s, 'free', { i, x: f.x, y: f.y - 50 }); }
      }
    },
  },
  // together with `quick`: the short round with nothing left out, and a guard that has to be high or low
  all: { k: 'rule', name: 'Every move', text: 'Short rounds with every move a fighter has.' },
  steam: { k: 'world', el: 'water', name: 'Low steam', text: 'Clouds rise from the floor. Inside them your forecast is hidden.', tick(s) { if (s.tick % 170 === 20 && OBJECTS.steam) spawn(s, 'steam', { x: Math.round((rnd(s) - 0.5) * 760), y: -62, w: 150, h: 120, d: { vx: 0, vy: 0 } }); } },

  // ───────────── teachings anybody can learn ─────────────
  cut: { k: 'teach', name: 'Cut the thread', text: 'Catch them while they are winding up and you get a Breath back, and they stay stunned much longer.', hit(s, f, o, h, src, dmg, v, ctr) { if (ctr) { giveBreath(s, f); o.stun += 9; note(s, f, 'cut'); } } },
  bounce: { k: 'teach', name: 'Walls give back', text: 'Anyone you throw into a wall or a rock is thrown back towards you, ready for one more hit.', tick(s, f, o, v) { if (o.splat && !v.sp && o.hp > 0 && o.st === 'hit') { o.vx = sign(f.x - o.x) * 6; o.vy = -7; o.ground = 0; o.on = 0; o.tumble = 1; o.stun = Math.max(o.stun, 30); note(s, f, 'bounce'); } v.sp = o.splat; } },
  onemore: { k: 'teach', name: 'One more breath', text: 'Once in every bout, the blow that should finish you leaves you standing, with Rupture ready.', dmgIn(s, f, a, h, src, dmg, v) { if (v.om || dmg < f.hp) return dmg; v.om = 1; f.rupture = C.RUPTURE; f.breath = C.BREATH; note(s, f, 'onemore'); return f.hp - 1; } },
  firstword: { k: 'teach', name: 'The first word', text: 'Your first clean hit of every bout does two and a half times the damage.', dmgOut(s, f, o, h, src, dmg, v) { if (v.fw || !h.dmg) return dmg; v.fw = 1; note(s, f, 'firstword'); return Math.round(dmg * 2.5); } },
  answer: { k: 'teach', name: 'The guard answers', text: 'A perfect guard hits back by itself and knocks them off their feet.', parry(s, f, a, h, src) { if (a && !src.o && dist(f, a) < 160) { note(s, f, 'answer'); blow(s, f, a, 'answer', { dmg: 70, stun: 30, kb: [5, -7], kd: 1 }); } } },
  emptyhand: { k: 'teach', name: 'Empty threats', text: 'A feint gives its Breath straight back. Lie as often as you like.', move(s, f) { if (f.fe) giveBreath(s, f); } },
  takeback: { k: 'teach', name: 'Take it back', text: 'Your throws return their damage to you as health.', hit(s, f, o, h, src, dmg) { const m = moveDef(f, src.key); if (h.dmg && m && (m.id === 'grab' || m.ai?.role === 'grab')) { heal(f, dmg); note(s, f, 'takeback'); } } },
  longfall: { k: 'teach', name: 'From above', text: 'Hits you land in mid-air do 40% more, and each gives you back an air action.', dmgOut: (s, f, o, h, src, dmg) => (f.ground || src.o ? dmg : Math.round(dmg * 1.4)), hit(s, f, o, h, src) { if (!f.ground && !src.o) f.airOpts = Math.min(6, f.airOpts + 1); } },
  lungs: { k: 'teach', name: 'Full lungs', text: 'With all three Breath full, your next hit spends two of them and does 70% more.', dmgOut(s, f, o, h, src, dmg) { if (src.o || !h.dmg || f.breath < 3) return dmg; f.breath -= 2; note(s, f, 'lungs'); return Math.round(dmg * 1.7); } },
  getup: { k: 'teach', name: 'Never down for long', text: 'When you are knocked down you are up at once, and nothing touches you while you rise.', tick(s, f) { if (f.st === 'down' && f.t >= 4 && f.hp > 0) { toIdle(f); f.combo = 0; f.inv = 14; } } },

  // ───────────── earth ─────────────
  e_pair: {
    k: 'teach', el: 'earth', name: 'Raised in pairs', text: 'Every wall you raise brings up a second one behind them. There is no way out of the middle.',
    tick(s, f, o) { for (const q of s.o) if (q.k === 'e_slab' && q.own === f.i && q.t === 1 && q.d.s === 'rise' && !q.d.tw) { q.d.tw = 1; const x = o.x + sign(o.x - f.x) * 62; if (Math.abs(x) < 610 && s.o.filter((r) => r.k === 'e_slab' && !r.dead).length < 7) { const r = spawn(s, 'e_slab', { own: f.i, x, y: q.y, w: q.w, h: q.h, hp: q.hp, d: { ...q.d, lean: 0 } }); r.d.sd = r.id; } break; } },
  },
  e_roots: { k: 'teach', el: 'earth', name: 'Deep roots', text: 'You start with full Footing, and being launched no longer takes it from you.', start(s, f, o, v) { f.res.foot = v.fo = 3; }, tick(s, f, o, v) { if (beaten(f)) f.res.foot = Math.max(f.res.foot, v.fo); else v.fo = f.res.foot; } },
  e_spite: { k: 'teach', el: 'earth', name: 'Spiteful stone', text: 'You start in three plates. Each one that breaks throws its pieces at whoever broke it.', start(s, f, o, v) { f.res.plates = v.pl = 3; f.res.plateT = 3600; }, tick(s, f, o, v) { const n = f.res.plates; if (n < v.pl && f.res.plateT > 0 && dist(f, o) < 170 && Math.abs(f.y - o.y) < 130) blow(s, f, o, 'spite', { dmg: 55, stun: 22, el: 'stone' }); v.pl = n; } },
  e_heavy: { k: 'teach', el: 'earth', name: 'Heavy landing', text: 'Come down from a jump and the ground jumps too: anyone standing close is thrown up.', tick(s, f, o, v) { if (!f.ground) { v.up = beaten(f) ? 0 : (v.up || 0) + 1; return; } if (v.up > 9 && !beaten(f)) { emit(s, 'land', { i: f.i, x: f.x, y: f.y, v: 17 }); note(s, f, 'e_heavy'); if (o.ground && !o.on && dist(f, o) < 170) blow(s, f, o, 'heavy', { dmg: 50, stun: 24, kb: [2, -8], h: 'low', el: 'stone' }); } v.up = 0; } },

  // ───────────── water ─────────────
  w_grip: { k: 'teach', el: 'water', name: 'Cold grip', text: 'Anyone who stands on ice for more than half a second is held there by the feet.', tick(s, f, o, v) { v.ic = o.ground && !o.on && !beaten(o) && floorAt(s, o.x) === FL.ICE ? (v.ic || 0) + 1 : 0; if (v.ic > 34) { v.ic = -60; status(s, o, 'root', 46); note(s, o, 'w_grip'); } } },
  w_home: { k: 'teach', el: 'water', name: 'Nothing is lost', text: 'Water that boils away comes straight back to you, and every measure of it heals you a little.', tick(s, f) { const n = f.res.sky; if (n > 0) { f.res.sky = 0; f.res.c += n; heal(f, n * 7); emit(s, 'w_drip', { i: f.i, x: f.x, y: f.y - 110, n }); } } },
  w_current: { k: 'teach', el: 'water', name: 'With the current', text: 'On wet or frozen floor every step, slide and dash carries you half as far again.', tick(s, f) { const t = floorAt(s, f.x); if (f.ground && !f.on && f.st === 'move' && !f.fx.root && !f.fx.frozen && (t === FL.WET || t === FL.ICE)) f.x = clamp(f.x + f.vx * 0.5, -C.HALF + C.FW / 2, C.HALF - C.FW / 2); } },
  w_drink: { k: 'teach', el: 'water', name: 'Drink deep', text: 'Every hit on somebody who is wet drinks 30 of their Spirit.', hit(s, f, o, h, src, dmg) { if (o.fx.wet > 0 && dmg) { const n = Math.min(30, o.spirit); o.spirit -= n; f.spirit = Math.min(C.SPIRIT, f.spirit + n + 6); note(s, f, 'w_drink'); } } },

  // ───────────── fire ─────────────
  f_spark: { k: 'teach', el: 'fire', name: 'The last spark', text: 'Run out of Flame and it goes off around you: they are blown away, and you keep two sparks to go on with.', tick(s, f, o, v) { const g = f.res.gut; if (g && !v.gu) { f.res.flame = Math.max(2, f.res.flame); paint(s, f.x, 110, FL.FIRE, 200); note(s, f, 'f_spark'); if (dist(f, o) < 165 && Math.abs(f.y - o.y) < 140) blow(s, f, o, 'spark', { dmg: 65, stun: 26, kb: [8, -6], el: 'fire', status: { burn: 60 } }); } v.gu = g; } },
  f_walk: { k: 'teach', el: 'fire', name: 'At home in it', text: 'Standing in fire no longer burns you. It heals you and feeds your Flame.', tick(s, f, o, v) { if (f.fx.burn > 0 && every(s, 12)) heal(f, 2); f.fx.burn = 0; if (f.ground && !f.on && floorAt(s, f.x) === FL.FIRE) { if (every(s, 12)) heal(f, 3); v.wk = (v.wk || 0) + 1; if (v.wk >= 45) { v.wk = 0; f.res.flame = Math.min(6, f.res.flame + 1); } } } },
  f_roll: { k: 'teach', el: 'fire', name: 'Rolling fire', text: 'Moving and guarding no longer end your Rush. Only being hit or running dry does.', tick(s, f, o, v) { const r = f.res; if (beaten(f) || r.gut) v.ru = 0; else if (r.rush < v.ru) r.rush = v.ru; v.ru = Math.max(r.rush, 0); } },
  f_scorch: { k: 'teach', el: 'fire', name: 'Scorched steps', text: 'Whatever you hit them with, the floor under them catches fire.', hit(s, f, o, h, src, dmg) { if (dmg && o.y > -160 && floorAt(s, o.x) === FL.DRY) paint(s, o.x, 80, FL.FIRE, 220); } },

  // ───────────── air ─────────────
  a_keep: { k: 'teach', el: 'air', name: 'Thank you for the push', text: 'When you recover from a hit, the speed it gave you becomes your own, pointed at them.', tick(s, f, o, v) { if (f.st === 'hit' || f.st === 'down') v.sp2 = Math.max(v.sp2 || 0, Math.min(14, Math.abs(f.vx))); else if (v.sp2) { if (f.st === 'idle' && f.hp > 0) { f.vx = sign(o.x - f.x) * Math.min(10, 3 + v.sp2 * 0.8); note(s, f, 'a_keep'); } v.sp2 = 0; } } },
  a_pass: { k: 'teach', el: 'air', name: 'Cutting pass', text: 'Go past them fast, over or through, and the wind behind you cuts.', tick(s, f, o, v) { const d = sign(o.x - f.x); if (v.cd > 0) v.cd--; if (v.sd && d !== v.sd && !(v.cd > 0) && !beaten(f) && Math.abs(f.vx) >= 5 && Math.abs(f.y - o.y) < 150) { v.cd = 40; note(s, f, 'a_pass'); blow(s, f, o, 'pass', { dmg: 48, stun: 24, kb: [-2, -6], el: 'air' }); } v.sd = d; } },
  a_loft: { k: 'teach', el: 'air', name: 'Nothing underfoot', text: 'Six air actions instead of four. You may forget what the floor looks like.', tick(s, f) { if (f.ground) f.airOpts = 6; } },
  a_stay: { k: 'teach', el: 'air', name: 'Standing winds', text: 'Your Slipstreams blow until the bout is over.', tick: FIELD.air.tick },

  // ───────────── bosses ─────────────
  gate_earth: gate('earth', 'A yard full of stone', 'Three walls are already standing, and Footing comes back by itself.'),
  gate_water: gate('water', 'The tide came early', 'The floor is already wet and partly frozen, and it does not dry.'),
  gate_fire: gate('fire', 'The kilns are lit', 'Three fires are already burning. They do not go out and they do not burn their owner.'),
  gate_air: gate('air', 'The wind was here first', 'Two streams of wind are already blowing, and they do not stop.'),
  peak_earth: peak('earth', 'The hill gets up', 'At half health everything is shaken off and walls rise on every side.'),
  peak_water: peak('water', 'The dam gives way', 'At half health everything is washed off and the floor goes under.'),
  peak_fire: peak('fire', 'The second burning', 'At half health everything is blown off and the floor catches fire.'),
  peak_air: peak('air', 'The eye closes', 'At half health everything is blown off and the wind takes sides.'),
};
Object.setPrototypeOf(MODS, null);
for (const id in MODS) MODS[id].id = id;

/** what a stranger sent, cut down to what this version knows. Null when nothing is left, so the match is an ordinary one */
export function cleanMods(m, a, b) {
  if (!m || typeof m !== 'object') return null; const kinds = [a, b], arr = (x) => (Array.isArray(x) ? x : []);
  const ids = (l, ok) => [...new Set(arr(l))].filter((id) => typeof id === 'string' && MODS[id] && ok(MODS[id])).slice(0, 12);
  const num = (x, lo, hi) => { x = Math.round(Number(x)); return Number.isFinite(x) && x > 0 ? clamp(x, lo, hi) : 0; };
  const out = {
    w: ids(m.w, (q) => q.k === 'world' || q.k === 'rule'), p: [0, 1].map((i) => ids(arr(m.p)[i], (q) => q.k !== 'world' && q.k !== 'rule' && (!q.el || q.el === kinds[i]))),
    hp: [0, 1].map((i) => num(arr(m.hp)[i], 1, 4000)), max: [0, 1].map((i) => num(arr(m.max)[i], 100, 4000)), look: [0, 1].map((i) => num(arr(m.look)[i], 1, 9)),
  };
  return out.w.length || [out.p[0], out.p[1]].some((l) => l.length) || [...out.hp, ...out.max, ...out.look].some(Boolean) ? out : null;
}
export function setMods(s, mods) {
  const m = cleanMods(mods, s.f[0].kind, s.f[1].kind); if (!m) return;
  s.mods = { w: m.w, p: m.p, v: [{}, {}], x: {}, flip: s.rng & 1 };
  if (m.w.includes('quick')) { s.mods.q = 1; if (m.w.includes('all')) s.mods.all = 1; }
  for (const f of s.f) {
    if (m.max[f.i]) f.maxhp = f.hp = m.max[f.i];
    if (m.hp[f.i]) f.hp = Math.min(f.maxhp, m.hp[f.i]);
    if (m.look[f.i]) f.look = m.look[f.i]; // for the picture only
    if (f.res && f.res.lh !== undefined) f.res.lh = f.hp; // arriving tired is not a fresh wound
  }
  for (const id of m.w) if (MODS[id].start) MODS[id].start(s, s.mods.x);
  for (const f of s.f) for (const id of m.p[f.i]) if (MODS[id].start) MODS[id].start(s, f, foe(s, f), s.mods.v[f.i]);
  s.ev = [];
}

// ───────────── called by the engine, only when s.mods exists ─────────────
const ruled = (src) => typeof src.key === 'string' && src.key.startsWith('m_');
export function modTick(s) {
  const M = s.mods; for (const id of M.w) if (MODS[id].tick) MODS[id].tick(s, M.x);
  for (const f of s.f) for (const id of M.p[f.i]) if (MODS[id].tick) MODS[id].tick(s, f, s.f[1 - f.i], M.v[f.i]);
}
export function modMove(s, f, m) { for (const id of s.mods.p[f.i]) if (MODS[id].move) MODS[id].move(s, f, m, s.mods.v[f.i]); }
export function modDmg(s, a, v, h, src, dmg, ctr, fresh) {
  const M = s.mods; if (M.q) dmg = quickDmg(s, a, v, dmg); if (a && !ruled(src)) for (const id of M.p[a.i]) if (MODS[id].dmgOut) dmg = MODS[id].dmgOut(s, a, v, h, src, dmg, M.v[a.i], ctr, fresh);
  for (const id of M.p[v.i]) if (MODS[id].dmgIn) dmg = MODS[id].dmgIn(s, v, a, h, src, dmg, M.v[v.i], ctr, fresh);
  return dmg;
}
export function modHit(s, a, v, h, src, dmg, ctr, fresh) { if (a && !ruled(src)) for (const id of s.mods.p[a.i]) if (MODS[id].hit) MODS[id].hit(s, a, v, h, src, dmg, s.mods.v[a.i], ctr, fresh); }
export function modParry(s, a, v, h, src) { for (const id of s.mods.p[v.i]) if (MODS[id].parry) MODS[id].parry(s, v, a, h, src, s.mods.v[v.i]); }

export const teachings = (kind) => Object.keys(MODS).filter((id) => MODS[id].k === 'teach' && (!MODS[id].el || MODS[id].el === kind));
export const worlds = () => Object.keys(MODS).filter((id) => MODS[id].k === 'world');
