// Moves every fighter shares. Element modules may reuse these builders with their own numbers.
import { emit, foe, strike, C, aim, giveBreath } from './engine.js';
import { sign } from './math.js';

const aim2 = (def, min, max, name = 'Direction') => ({ id: 'a', type: 'aim', name, min, max, def, pow: 1, powMin: 20, powDef: 75 });

/** Ground dash. dist in px along the floor; negative = backwards. */
export const step = (o = {}) => ({
  id: 'step', name: 'Step', cat: 'move', air: 'g', startup: 2, active: 0, recovery: 12, slide: 1, keepFace: 0,
  desc: 'A quick step along the ground. Longer steps take longer.',
  params: [{ id: 'd', type: 'slider', name: 'Distance', min: -150, max: 190, def: 110, unit: 'px', spot: 1 }],
  len: (s, f) => 7 + Math.round(Math.abs(f.p.d) / 17), intr: (f) => (f.p.d < 0 ? f.iasa : 5), // giving ground cannot be interrupted: retreat is a commitment
  tick(s, f, foe_, t) { const n = f.iasa - 4; if (t >= 2 && t < 2 + n) f.vx = (f.p.d / n) * f.face; if (t >= f.iasa - 2) f.vx *= 0.3; },
  anim: (f) => (f.p.d >= 0 ? [[0, 'crouch'], [3, 'dash'], [f.iasa, 'stand']] : [[0, 'crouch'], [3, 'backdash'], [f.iasa, 'stand']]),
  ai: { role: 'move' }, ...o,
});
export const leap = (o = {}) => ({
  id: 'leap', name: 'Leap', cat: 'move', air: 'b', airCost: 1, startup: 4, active: 0, recovery: 5,
  desc: 'Jump in any upward direction. In the air it costs an air action.',
  params: [{ ...aim2(65, 10, 170), arc: 1 }], power: 15,
  tick(s, f, o_, t) {
    if (t === (f.ground ? 4 : 2)) { const [x, y] = aim(f, f.p.a), v = this.power * (0.45 + (f.p.ar / 100) * 0.55); f.vx = x * v * 0.8; f.vy = y * v; f.ground = 0; f.on = 0; emit(s, 'jump', { i: f.i, x: f.x, y: f.y }); }
  },
  anim: [[0, 'crouch'], [4, 'jump'], [9, 'rise']], ai: { role: 'move' }, ...o,
});
export const plunge = (o = {}) => ({
  id: 'plunge', name: 'Plunge', cat: 'move', air: 'a', startup: 2, active: 0, recovery: 26, desc: 'Drop straight to the floor.', params: [],
  tick(s, f, o_, t) { if (t === 2) { f.vx *= 0.3; f.vy = 15; } }, onLand(s, f) { f.iasa = f.t + 3; }, anim: [[0, 'tuck'], [3, 'fall']], ai: { role: 'move' }, ...o,
});
export const wait = (o = {}) => ({
  id: 'wait', name: 'Wait', cat: 'move', air: 'b', startup: 0, active: 0, recovery: 0, total: 1, rootOk: 1, desc: 'Hold still and watch. You act again when the time is up, or sooner if you land.',
  params: [{ id: 'n', type: 'slider', name: 'Time', min: 3, max: 30, def: 10, unit: 't' }], len: (s, f) => f.p.n, anim: (f) => (f.ground ? [[0, 'stand']] : [[0, 'fall']]), ai: { role: 'wait' }, ...o,
});
export const guard = (o = {}) => ({
  id: 'guard', name: 'Guard', cat: 'guard', air: 'b', startup: 1, active: 24, recovery: 4, rootOk: 1,
  desc: 'Block strikes in front of you. The wrong height still blocks, but costs triple chip and double Poise. Grabs go straight through. Set Read to the tick you expect to be hit: within 2 ticks it is a perfect guard, which refunds a Breath and leaves them open.',
  params: [{ id: 'lv', type: 'toggle', name: 'Height', opts: ['High', 'Low'], def: 0 }, { id: 'r', type: 'slider', name: 'Read', min: 2, max: 24, def: 10, unit: 't', timing: 1 }],
  guard: (f) => ({ from: 1, to: 25, level: f.p.lv ? 'low' : 'high', read: f.p.r }),
  anim: (f) => (f.p.lv ? [[0, 'crouch'], [2, 'guardLow'], [25, 'guardLow'], [29, 'stand']] : [[0, 'stand'], [2, 'guardHigh'], [25, 'guardHigh'], [29, 'stand']]),
  ai: { role: 'guard' }, ...o,
});
export const roll = (o = {}) => ({
  id: 'roll', name: 'Slip', cat: 'guard', air: 'g', startup: 3, active: 14, recovery: 10, phase: 1, inv: [4, 14], slide: 1,
  desc: 'Slip past strikes, even through the opponent. Grabs and late strikes catch the end of it.',
  params: [{ id: 'd', type: 'slider', name: 'Distance', min: -130, max: 170, def: 120, unit: 'px', spot: 1 }],
  tick(s, f, o_, t) { if (t >= 3 && t <= 17) f.vx = (f.p.d / 15) * f.face; if (t > 17) f.vx *= 0.4; },
  anim: [[0, 'crouch'], [4, 'roll'], [16, 'crouch'], [27, 'stand']], ai: { role: 'guard' }, ...o,
});
/** Command throw skeleton: grab, hold, release along an aim angle. */
export const grab = (o = {}) => ({
  id: 'grab', name: 'Throw', cat: 'strike', air: 'g', startup: 6, active: 3, recovery: 20,
  desc: 'Seize a grounded opponent, guard or no guard, and throw them where you aim. Loses to strikes and jumps.',
  params: [{ id: 'a', type: 'aim', name: 'Throw', min: 0, max: 180, def: 40 }],
  hits: [{ at: [6, 8], box: [30, -52, 44, 50], h: 'grab', dmg: 0, stun: 60, kb: [0, 0], stop: 6, onHit(s, a, v) { v.st = 'held'; v.t = 0; v.vx = 0; v.vy = 0; a.t = 9; a.pend = 'throw'; a.vx = 0; } }],
  throwDmg: 95, throwPow: 11,
  tick(s, f, v, t) {
    if (f.pend !== 'throw') return;
    if (t < 20) { v.st = 'held'; v.t = 0; v.x = f.x + f.face * 34; v.y = f.y; v.vx = v.vy = 0; if (t === 10) { f.iasa = 26; } }
    if (t === 20) {
      f.pend = null; const [x, y] = aim(f, f.p.a); v.st = 'idle';
      strike(s, v, { dmg: this.throwDmg, stun: 26, kb: [Math.abs(x) * this.throwPow, Math.min(-3.5, y * this.throwPow)], launch: 1, kd: 1, wall: 1, el: 'body', ...(this.throwHit || {}) }, { i: f.i, x: f.x, dir: x < 0 ? -1 : 1, key: 'grab', o: 1 });
    }
  },
  onHit: 26, anim: [[0, 'stand'], [5, 'grabReach'], [9, 'grabHold'], [18, 'grabHold'], [21, 'throwOut'], [28, 'stand']],
  ai: { role: 'grab', range: [0, 62] }, ...o,
});

/** engine-level actions, available to all */
export const COMMON = {
  brace: { id: 'brace', name: 'Brace', cat: 'sys', params: [], startup: 0, active: 0, recovery: 0, total: 0, iasa: 0, air: 'b', desc: 'Clench up: the next hit does 35% less, but you stay stunned a little longer and cannot Sway.' },
  keep: { id: 'keep', name: 'Keep going', cat: 'sys', params: [], startup: 0, active: 0, recovery: 0, total: 0, iasa: 0, air: 'b' },
  rupture: { id: 'rupture', name: 'Rupture', cat: 'sys', params: [], startup: 4, active: 2, recovery: 16, total: 22, iasa: 22, air: 'b', nolate: 1, desc: 'Break out of a combo in a blast of raw breath.', anim: [[0, 'burst'], [14, 'burst'], [22, 'stand']] },
  exhale: { id: 'exhale', name: 'Exhale', cat: 'sys', params: [], startup: 0, active: 0, recovery: 4, total: 4, iasa: 4, air: 'b', nolate: 1, desc: 'Spend a Breath to cut your recovery short.', anim: [[0, 'stand']] },
};
export const commons = (over = {}) => [step(over.step), leap(over.leap), plunge(over.plunge), wait(over.wait), guard(over.guard), roll(over.roll), grab(over.grab)];
export { emit, foe, sign, C, giveBreath };
