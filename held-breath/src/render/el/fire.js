// The look of VESK: long diagonals, a heel or a fist at the far end of every line, the other arm thrown back to balance it.
// Pixel art (docs/PIXEL.md): flat tones, chunky tongues, square embers, shapes that hold for 2-3 ticks and then jump.
// The hotter the flame the paler it is: oxblood, vermilion, orange, straw, white-gold.
import { limb, ribbon, hash, INK, TAU } from '../draw.js';

const PAL = { skin: '#b9744b', cloth: '#4b4149', cloth2: '#e2d0a8', dark: '#2b2533', accent: '#ee672c', glow: '#fdad3a' };
const HAIR = '#311a2a', SOOT = '#2b2533', LIT = '#70605f', RUST = '#7c1c28', WHITE = '#fdf6e3', EMBER = '#ee672c';
/** outer to core */
const FIRE = ['#c0332b', '#ee672c', '#fdad3a', '#ffea8c'], DULL = ['#7c1c28', '#c0332b', '#ee672c', '#fdad3a'];
const VOLT = ['#5b7cff', '#ffffff', '#cfe3ff'];
const PX = 1.25; // one art pixel in world units
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), snap = (v) => Math.round(v / PX) * PX;
const D2 = Math.PI / 180, cos = (d) => Math.cos(d * D2), sin = (d) => Math.sin(d * D2);
/** held steps: an effect frame lasts n ticks */
const hold = (t, n = 3) => Math.floor(t / n);

// ───────────────────────── poses ─────────────────────────
// The rear leg (B, nearest the camera) kicks. A kick is one straight line from the thrown-back hand to the heel.
const kick = (a, o = {}) => {
  const hip = o.hip || [2, 48], lean = o.lean ?? -22 - Math.max(0, a) * 0.3 + Math.min(0, a) * 0.2, sx = hip[0] + 28 * sin(lean), sy = hip[1] + 28 * cos(lean);
  return { hip, lean, head: -lean * 0.55, fA: [0, 0], fB: [hip[0] - 2 + 49.6 * cos(a), hip[1] + 49.6 * sin(a)], hA: [sx + 16, sy + 1], hB: [sx - 30 * cos(a * 0.4 - 4), sy - 30 * sin(a * 0.4 - 4)], tw: 0.78, gA: 'fist', gB: 'spear', ...o.over };
};
const point = (a) => { const hip = [3, 39], lean = 2 - a * 0.1, sx = hip[0] + 28 * sin(lean) + 5, sy = hip[1] + 28 * cos(lean); return { hip, lean, head: -a * 0.3, fA: [29, 0], fB: [-28, 0], hB: [sx + 31.5 * cos(a), sy + 31.5 * sin(a)], hA: [sx + 15 * cos(a) + 1, sy + 15 * sin(a) - 6], tw: 0.92, gA: 'palm', gB: 'fist' }; };
/** the cone leaves the mouth, so the whole body leans into the breath and both arms fly back like a coat in the wind */
const breathe = (a) => { const lean = 26 - a * 0.55; return { hip: [7, 35 + a * 0.04], lean, head: -lean * 0.5 - a * 0.25, fA: [32, 0], fB: [-35, 0], hA: [-16 + a * 0.1, 78 - a * 0.25], hB: [-22 + a * 0.1, 62 - a * 0.3], tw: 0.5, gA: 'spear', gB: 'spear', bow: -8 }; };
/** riding the jet: head first, feet at the exhaust */
const fly = (a) => { let r = 90 - a; if (r > 180) r -= 360; if (r <= -180) r += 360; return { hip: [0, 47], lean: 6, head: -clamp(r, -40, 40) * 0.7, fA: [7, 9], fB: [-3, 0], hA: [17, 104], hB: [-24, 56], tw: 0.35, rot: r, gA: 'fist', gB: 'spear', aA: -50, aB: -55 }; };
const poses = {
  // guard: weight on the back leg, lead hand far forward and high, rear fist cocked behind the hip. A long slanted star.
  stand: { hip: [-4, 43], lean: -5, head: 4, fA: [23, 0], fB: [-20, 0], hA: [26, 82], hB: [-21, 50], tw: 0.24, gA: 'spear', gB: 'fist' },
  f_guard: { hip: [-4, 43], lean: -5, head: 4, fA: [23, 0], fB: [-20, 0], hA: [26, 82], hB: [-21, 50], tw: 0.24, gA: 'spear', gB: 'fist' },
  // the breath before the blow: fold, then the chest opens
  f_coil: { hip: [-4, 38], lean: 16, head: 2, fA: [20, 0], fB: [-20, 0], hA: [12, 56], hB: [-8, 52], tw: 0.6, bow: 14, gA: 'fist', gB: 'fist' },
  f_coil2: { hip: [-9, 38], lean: -14, head: -4, fA: [19, 0], fB: [-23, 0], hA: [8, 72], hB: [-32, 58], tw: 0.75, bow: -16, gA: 'fist', gB: 'fist' },
  // fists
  f_punch: { hip: [10, 35], lean: 7, head: -4, fA: [31, 0], fB: [-36, 0], hA: [-24, 66], hB: [51, 59], tw: 0.97, gA: 'fist', gB: 'fist' },
  f_punchHi: { hip: [9, 38], lean: 0, head: -8, fA: [29, 0], fB: [-34, 0], hA: [-26, 58], hB: [47, 80], tw: 0.97, gA: 'fist', gB: 'fist' },
  f_elbow: { hip: [13, 34], lean: 16, head: -12, fA: [33, 0], fB: [-36, 0], hA: [-19, 74], hB: [19, 74], tw: 1, eB: -1, gA: 'spear', gB: 'fist' },
  f_toss: { hip: [7, 41], lean: 8, head: -8, fA: [26, 0], fB: [-28, 0], hA: [-24, 58], hB: [39, 88], tw: 0.9, gA: 'fist', gB: 'open' },
  f_cup: { hip: [-6, 38], lean: 8, head: 14, fA: [20, 0], fB: [-20, 0], hA: [4, 50], hB: [-9, 44], tw: 0.7, gA: 'open', gB: 'open' },
  // legs
  f_chamber: { hip: [0, 48], lean: -14, head: 8, fA: [0, 0], fB: [15, 35], hA: [10, 78], hB: [-28, 64], tw: 0.7, gA: 'fist', gB: 'fist' },
  f_chamberB: { hip: [1, 47], lean: -6, head: 4, fA: [22, 34], fB: [-3, 0], hA: [-20, 62], hB: [22, 76], tw: 0.25, gA: 'fist', gB: 'fist' },
  f_heelHi: kick(42, { hip: [5, 49] }), f_heelMid: kick(6, { hip: [6, 47], lean: -26 }),
  f_heelLow: kick(-32, { hip: [4, 38], lean: -12, over: { fA: [-6, 0] } }),
  f_hook: { hip: [2, 36], lean: -20, head: 14, fA: [-6, 0], fB: [45, 7], hA: [12, 62], hB: [-38, 56], tw: 0.8, gA: 'fist', gB: 'spear', aB: 30 },
  f_sweepA: { hip: [-3, 29], lean: 26, head: -8, fA: [17, 0], fB: [-24, 0], hA: [20, 38], hB: [-26, 58], tw: 0.4, kB: -1 },
  f_sweepB: { hip: [-3, 23], lean: 34, head: -14, fA: [6, 0], fB: [-44, 3], hA: [14, 6], hB: [30, 52], tw: 0.35 },
  f_sweepC: { hip: [-7, 20], lean: 20, head: -14, fA: [-4, 0], fB: [41, 3], hA: [-20, 4], hB: [-34, 60], tw: 0.8, gB: 'spear', aB: 40 },
  f_sweepD: { hip: [-4, 24], lean: 30, head: -14, fA: [-14, 0], fB: [27, 1], hA: [14, 8], hB: [-32, 52], tw: 0.6 },
  f_flueA: kick(24, { hip: [3, 51] }),
  f_flueB: { hip: [0, 52], lean: -34, head: 16, fA: [-3, 8], fB: [14, 100], hA: [4, 84], hB: [-46, 72], tw: 0.75, gA: 'spear', gB: 'spear', aB: 110 },
  f_flueC: { hip: [1, 53], lean: -18, head: 8, fA: [26, 92], fB: [-7, 9], hA: [-38, 84], hB: [22, 82], tw: 0.2, gA: 'spear', gB: 'fist', aA: 110 },
  f_cometA: { hip: [0, 50], lean: -14, head: 10, fA: [8, 28], fB: [25, 92], hA: [20, 74], hB: [-34, 74], tw: 0.7, aB: 120, gB: 'spear' },
  f_comet: { hip: [0, 49], lean: -26, head: 24, fA: [13, 37], fB: [36, 12], hA: [-2, 106], hB: [-42, 84], tw: 0.7, gA: 'spear', gB: 'spear', aB: -8 },
  f_cometLand: { hip: [4, 25], lean: 26, head: -22, fA: [-22, 0], fB: [38, 0], hA: [-18, 62], hB: [30, 8], tw: 0.8, kA: -1 },
  f_wheelA: { hip: [-6, 36], lean: 20, head: -10, fA: [18, 0], fB: [-22, 0], hA: [16, 40], hB: [-30, 44], tw: 0.75 },
  f_wheelB: { hip: [-2, 42], lean: 14, head: -8, fA: [4, 0], fB: [-44, 20], hA: [30, 60], hB: [-20, 78], tw: 0.5 },
  f_wheelC: { hip: [2, 42], lean: -24, head: 16, fA: [-3, 0], fB: [46, 12], hA: [4, 98], hB: [-40, 62], tw: 0.75, gA: 'spear', gB: 'spear', aB: 30 },
  f_walkA: { hip: [6, 37], lean: 28, head: -20, fA: [29, 0], fB: [-27, 2], hA: [31, 66], hB: [24, 52], tw: 0.35, gA: 'fist', gB: 'fist' },
  f_walkB: { hip: [6, 38], lean: 30, head: -22, fA: [-24, 2], fB: [27, 0], hA: [24, 54], hB: [32, 68], tw: 0.7, gA: 'fist', gB: 'fist' },
  // breath
  f_inhale: { hip: [-3, 42], lean: -6, head: 2, fA: [23, 0], fB: [-24, 0], hA: [27, 48], hB: [-31, 46], tw: 0.5, gA: 'open', gB: 'open' },
  f_inhale2: { hip: [-4, 46], lean: -20, head: -22, fA: [22, 0], fB: [-23, 0], hA: [17, 98], hB: [-42, 86], tw: 0.5, bow: -20, gA: 'open', gB: 'open' },
  f_inhaleBack: { hip: [-10, 40], lean: -12, head: 0, fA: [24, 3], fB: [-24, 0], hA: [22, 50], hB: [-38, 50], tw: 0.5, gA: 'open', gB: 'open' },
  f_bank: { hip: [0, 37], lean: 4, head: 8, fA: [22, 0], fB: [-23, 0], hA: [15, 48], hB: [-13, 46], tw: 0.5, gA: 'fist', gB: 'fist' },
  f_slump: { hip: [-3, 36], lean: 42, head: 20, fA: [16, 0], fB: [-19, 0], hA: [18, 32], hB: [9, 29], tw: 0.4, bow: 18, gA: 'open', gB: 'open' },
  f_curl: { hip: [-1, 31], lean: 40, head: 24, fA: [15, 0], fB: [-15, 0], hA: [16, 40], hB: [6, 36], tw: 0.5, bow: 26, gA: 'fist', gB: 'fist' },
  f_star: { hip: [0, 47], lean: -8, head: -20, fA: [30, 5], fB: [-30, 5], hA: [27, 96], hB: [-36, 92], tw: 0.5, bow: -12, gA: 'claw', gB: 'claw' },
  // heat drawn to one spot, then a single straight arm braced at the elbow
  f_gather: { hip: [-4, 40], lean: 4, head: 8, fA: [22, 0], fB: [-20, 0], hA: [19, 60], hB: [6, 54], tw: 0.5, gA: 'claw', gB: 'fist' },
  f_gather2: { hip: [-10, 37], lean: -8, head: 2, fA: [20, 0], fB: [-24, 0], hA: [22, 74], hB: [-32, 68], tw: 0.8, eB: -1, gA: 'palm', gB: 'fist' },
  // lightning: one leg planted, the raised heel and the opposite fist are the two poles
  f_storm: { hip: [0, 47], lean: -16, head: 6, fA: [0, 0], fB: [33, 78], hA: [-9, 105], hB: [-40, 66], tw: 0.55, gA: 'fist', gB: 'spear', aB: 100 },
  f_storm2: { hip: [0, 48], lean: -12, head: 4, fA: [0, 0], fB: [23, 88], hA: [6, 107], hB: [-38, 72], tw: 0.55, gA: 'fist', gB: 'spear', aB: 110 },
  f_stamp: { hip: [5, 29], lean: 14, head: -6, fA: [-24, 0], fB: [33, 0], hA: [-20, 50], hB: [36, 40], tw: 0.7, kA: -1, gA: 'fist', gB: 'fist' },
  f_noon: { hip: [2, 50], lean: -10, head: -30, fA: [17, 0], fB: [-19, 0], hA: [-34, 64], hB: [8, 108], tw: 0.7, gA: 'spear', gB: 'palm' },
  win: { hip: [0, 48], lean: -8, head: -8, fA: [12, 0], fB: [-13, 0], hA: [-20, 58], hB: [13, 104], tw: 0.7, gA: 'fist', gB: 'fist' },
  lose: { hip: [-4, 24], lean: 34, head: 30, fA: [18, 0], fB: [-20, 0], hA: [22, 6], hB: [6, 24], tw: 0.4, bow: 14 },
};
for (let i = 0; i < 8; i++) { const a = (i - 2) * 15; poses['f_lance' + i] = kick(a); poses['f_furnace' + i] = breathe(a); poses['f_point' + i] = point(a); }
for (let i = 0; i < 12; i++) poses['f_fly' + i] = fly(i * 30);

// ───────────────────────── clothes ─────────────────────────
const shape = (g, pts, c) => { g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.fillStyle = c; g.fill(); };
const inked = (g, pts, c, w = 1.6) => { g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.strokeStyle = INK; g.lineWidth = w * 2; g.lineJoin = 'round'; g.stroke(); g.fillStyle = c; g.fill(); };
const flameOf = (f) => (f && f.res && f.res.flame !== undefined ? f.res.flame : 6);
/** how much Flame is left shows where the coat smoulders: straw, orange, dull red, ash */
const hem = (f) => { const n = flameOf(f); return n >= 5 ? FIRE[2] : n >= 3 ? FIRE[1] : n >= 1 ? FIRE[0] : LIT; };
/**
 * one long coat tail on a cloth chain, singed and notched at the end. side 0 is the outside: soot cloth with a dark fold and a
 * worn light edge, and the ember lining turns up along its rear edge as it swings. side 1 is the far tail: we look at its lining.
 */
function tail(g, L, name, at, F, s, f, side, len, w, out) {
  const v = Math.abs(f.vx || 0), p = L(name, { at, n: 7, len: len * s, wind: 1 + out * 0.8, grav: 0.34 - out * 0.14 - Math.min(0.14, v * 0.014), damp: 0.92, dir: [-F * (0.2 + out), 0.94 - out * 0.4], stiff: 0.04 + out * 0.1 });
  const W = (u) => (w + 5 * u) * s, e = p[6], q = p[5], dx = e.x - q.x, dy = e.y - q.y, l = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / l, uy = dy / l, H = W(1) / 2, at2 = (a, b) => [e.x + ux * a * s - uy * b * H * F, e.y + uy * a * s + ux * b * H * F];
  // a line running down the cloth, k: -1 front edge .. 1 rear edge
  const run = (k, c, wd, from = 1) => { g.beginPath(); for (let i = from; i < 7; i++) { const m = p[i], a = m.x - p[i - 1].x, b = m.y - p[i - 1].y, z = Math.sqrt(a * a + b * b) || 1, r = (W(i / 6) / 2) * k * F, x = m.x - (b / z) * r, y = m.y + (a / z) * r; i > from ? g.lineTo(x, y) : g.moveTo(x, y); } g.lineWidth = wd * s; g.lineCap = 'butt'; g.strokeStyle = c; g.stroke(); };
  ribbon(g, p, W, 0, side ? EMBER : PAL.cloth, INK, 1.3);
  if (side) { run(-0.3, FIRE[0], 2.6); run(0.88, SOOT, 1.6); }
  else { const swing = Math.min(1, Math.abs(e.x - p[0].x) / (len * 4 * s)); run(0.1, SOOT, 1.6); run(-0.72, LIT, 1.5, 2); if (swing > 0.18) run(0.92 - swing * 0.2, EMBER, 1.3 + swing * 3.4, 2); }
  shape(g, [at2(-3.4, -1), at2(-5.2, -0.5), at2(-3.8, 0), at2(-5.4, 0.4), at2(-3.6, 1), at2(0, 1), at2(0, -1)], hem(f));
  shape(g, [at2(0.2, -1), at2(-2, -0.72), at2(-0.4, -0.3), at2(-2.6, 0.1), at2(-0.6, 0.46), at2(-1.8, 0.8), at2(0.2, 1)], SOOT);
}
/** wound cloth on a shin: three slanted bands and a loose end */
function bands(g, k, a, s, c) {
  const dx = a.x - k.x, dy = a.y - k.y, l = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / l, uy = dy / l; g.strokeStyle = c; g.lineWidth = 1.3 * s; g.lineCap = 'butt';
  for (const u of [0.56, 0.72, 0.88]) { const x = k.x + dx * u, y = k.y + dy * u, w = (4.4 - 1.2 * u) * s; g.beginPath(); g.moveTo(x - uy * w - ux * 1.2, y + ux * w - uy * 1.2); g.lineTo(x + uy * w + ux * 1.2, y - ux * w + uy * 1.2); g.stroke(); }
}
/** is the middle of this far shin clear of the near leg? */
function away(a, b, J, r) {
  const x = a.x + (b.x - a.x) * 0.7, y = a.y + (b.y - a.y) * 0.7;
  for (const [p, q] of [[J.hpB, J.knB], [J.knB, J.ftB]]) { const dx = q.x - p.x, dy = q.y - p.y, u = clamp(((x - p.x) * dx + (y - p.y) * dy) / (dx * dx + dy * dy || 1), 0, 1), ex = p.x + dx * u - x, ey = p.y + dy * u - y; if (ex * ex + ey * ey < r * r) return 0; }
  return 1;
}
/** keep the coat's trim behind the near arm: cut two capsules out of what may be painted */
function armHole(g, J) {
  const r = 5.2 * J.s; for (const [a, b] of [[J.shB, J.elB], [J.elB, J.haB]]) {
    const dx = b.x - a.x, dy = b.y - a.y, l = Math.sqrt(dx * dx + dy * dy) || 1, x = (dx / l) * r, y = (dy / l) * r; g.beginPath(); g.rect(J.hip.x - 400, J.hip.y - 400, 800, 800);
    [[a.x - x * 0.6 - y, a.y - y * 0.6 + x], [a.x - x, a.y - y], [a.x - x * 0.6 + y, a.y - y * 0.6 - x], [b.x + x * 0.6 + y, b.y + y * 0.6 - x], [b.x + x * 1.5, b.y + y * 1.5], [b.x + x * 0.6 - y, b.y + y * 0.6 + x]].forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.clip('evenodd');
  }
}
function back(g, J, f, t, L) {
  const s = J.s, F = J.face;
  if (f && f.m === 'f_coal' && f.st === 'move' && f.t > 2 && f.t < 16) { // walking through it: the coat itself burns
    const k = hold(f.t); for (let i = 0; i < 3; i++) tongue(g, J.chest.x - F * (8 + i * 6), J.chest.y + 12 - i * 9, -F * 0.75, -0.66, 26 + 8 * hash(k + i), 9, k + i * 7, FIRE);
  }
  tail(g, L, 'coatA', [J.hip.x - F * 1 * s, J.hip.y - 5 * s], F, s, f || {}, 1, 6.6, 6, 0.6);
}
/** the rear arm wears the coat's one sleeve, cuff turned back over the lining; the leading arm is bare to the shoulder */
function sleeve(g, J, s) {
  const a = J.shB, b = J.elB, h = J.haB, u = 0.8, c = { x: b.x + (h.x - b.x) * u, y: b.y + (h.y - b.y) * u }, k = { x: b.x + (h.x - b.x) * 0.58, y: b.y + (h.y - b.y) * 0.58 };
  for (const ink of [1, 0]) { const e = ink ? 2.6 : 0, q = ink ? INK : PAL.cloth; limb(g, a.x, a.y, b.x, b.y, 10.6 * s + e, 9 * s + e, q); limb(g, b.x, b.y, k.x, k.y, 9 * s + e, 8.6 * s + e, q); ribbon(g, [k, c], 9 * s + e, 9.6 * s + e, ink ? INK : EMBER); }
  const dx = b.x - a.x, dy = b.y - a.y, l = Math.sqrt(dx * dx + dy * dy) || 1, r = 2.6 * s, sg = dx >= 0 ? 1 : -1; // a crease under the arm and light on top of it
  g.lineWidth = 1.5 * s; g.lineCap = 'butt'; g.strokeStyle = LIT; g.beginPath(); g.moveTo(a.x + (dy / l) * r * sg, a.y - (dx / l) * r * sg); g.lineTo(a.x + dx * 0.8 + (dy / l) * r * sg, a.y + dy * 0.8 - (dx / l) * r * sg); g.stroke();
  g.strokeStyle = SOOT; g.beginPath(); g.moveTo(b.x - dx * 0.35 - (dy / l) * r * sg, b.y - dy * 0.35 + (dx / l) * r * sg); g.lineTo(b.x, b.y); g.stroke();
}
function garment(g, J, f, t, L) {
  const s = J.s, F = J.face, C = J.neck, H = J.hip; f = f || {};
  bands(g, J.knB, J.ftB, s, '#988375'); if (away(J.knA, J.ftA, J, 9 * s)) bands(g, J.knA, J.ftA, s, '#70605f');
  g.save(); armHole(g, J);
  tail(g, L, 'coatB', [H.x - F * 4 * s, H.y - 5 * s], F, s, f, 0, 7, 6.8, 0);
  // up along the spine, and across it towards the foe
  let ux = C.x - H.x, uy = C.y - H.y; const l = Math.sqrt(ux * ux + uy * uy) || 1; ux /= l; uy /= l; const ax = -uy * F, ay = ux * F, at = (p, a, u) => [p.x + ax * a * s + ux * u * s, p.y + ay * a * s + uy * u * s];
  const mid = (a, u) => { const p = at(C, 4.2, -3), q = at(H, -2, 5); return [p[0] + (q[0] - p[0]) * u + ax * a * s, p[1] + (q[1] - p[1]) * u + ay * a * s]; };
  // the coat closes on a slant: its turned edge shows the lining at the top and thins out, three horn buttons, one fold over the ribs
  shape(g, [mid(-0.4, 0), mid(2.6, 0), mid(1.2, 0.55), mid(0.7, 1), mid(-0.7, 1)], EMBER);
  for (const u of [0.24, 0.5, 0.76]) shape(g, [mid(-3.6, u - 0.055), mid(-1.4, u - 0.055), mid(-1.4, u + 0.055), mid(-3.6, u + 0.055)], '#bfa98c');
  shape(g, [at(C, -5.2, -10), at(C, -3.6, -9), at(H, -4.4, 6), at(H, -6, 6)], SOOT);
  // a straw belt wound twice
  shape(g, [at(H, -7.6, 5), at(H, 7.2, 5), at(H, 7.2, 0), at(H, -7.6, 0)], PAL.cloth2); shape(g, [at(H, -7.6, 2.6), at(H, 7.2, 3.6), at(H, 7.2, 2.2), at(H, -7.6, 1.2)], '#988375');
  // the breath is visible before every blow: a coal that swells behind the ribs and is gone when the blow leaves
  if (f.st === 'move' && f.t > 1 && f.t < (LIMB[f.m] ? LIMB[f.m][1] + 1 : /^f_(furnace|kickoff|flash)$/.test(f.m) ? 12 : 0) && f.m !== 'f_cold') { const z = Math.min(5, 2 + hold(f.t, 2) * 0.8) * s, p = at(C, 0.6, -9.5); for (const [q, c] of [[z + 1.3, FIRE[1]], [z * 0.62, FIRE[3]]]) shape(g, [[p[0] - q, p[1]], [p[0], p[1] - q], [p[0] + q, p[1]], [p[0], p[1] + q]], c); }
  g.restore();
  sleeve(g, J, s);
  // the collar stands up, higher at the back; the lining is its inside
  inked(g, [at(C, -5.8, 8.4), at(C, -2, 5), at(C, 4.6, 3.6), at(C, 6, -1.6), at(C, 0, -4), at(C, -6.6, -2)], PAL.cloth, 1.2);
  shape(g, [at(C, -5.8, 8.4), at(C, -2, 5), at(C, 4.6, 3.6), at(C, 4.9, 1.4), at(C, -1.6, 2.6), at(C, -4.2, 4.6)], EMBER);
  shape(g, [at(C, 2.2, 0.6), at(C, 4.8, 0), at(C, 5.2, -1.4), at(C, 1.4, -1)], LIT);
}
/** short, uneven, blown back by his own fire: spikes of different lengths, the longer ones singed to embers */
function hair(g, at) {
  const h = (list) => list.map((p) => at(p[0], p[1]));
  inked(g, h([[0.96, -0.42], [1.24, -0.94], [0.78, -0.98], [0.42, -1.56], [0.1, -1.14], [-0.74, -1.92], [-0.62, -1.12], [-1.72, -1.34], [-1.04, -0.66], [-1.6, -0.36], [-1.02, -0.12], [-1.04, 0.26], [-0.5, 0.2], [-0.24, -0.26], [-0.02, 0], [0.2, -0.5], [0.6, -0.62]]), HAIR, 0.8);
  shape(g, h([[0.6, -0.84], [0.2, -0.94], [-0.42, -1.4], [-0.44, -0.92], [-1.1, -1.02], [-0.66, -0.58], [0, -0.68]]), '#5a2f34');
  for (const [a, b, c] of [[[-0.84, -2], [-0.3, -1.52], [-0.66, -1.34]], [[-1.82, -1.4], [-1.22, -1.24], [-1.4, -0.94]], [[0.4, -1.6], [0.56, -1.24], [0.2, -1.26]]]) shape(g, h([a, b, c]), EMBER);
}
const joint = (J, i) => [J.haA, J.elB, J.knB, J.hip, J.haB, J.neck, J.knA, J.elA][((i % 8) + 8) % 8];
/** on the stage, outside the outline: held lightning, and smoke from a man who has nothing left */
function aura(g, J, f, t) {
  if (!f || !f.res) return; const r = f.res, k = hold(t, 3);
  const storm = f.st === 'move' && f.m === 'f_storm' && f.t > 5;
  if (storm) { const n = r.volt + 1; for (let i = 0; i < n; i++) fork(g, J.heB.x, J.heB.y, J.haA.x, J.haA.y, k * 3 + i, 7 + i * 3); spark(g, J.heB.x, J.heB.y, k); spark(g, J.haA.x, J.haA.y, k + 1); }
  else if (r.volt > 0 && f.st !== 'hit') for (let i = 0; i < r.volt; i++) { const a = joint(J, Math.floor(hash(k + i * 5) * 8)), b = joint(J, Math.floor(hash(k + i * 5) * 8) + 1 + i); if (hash(k * 1.7 + i) > 0.3) fork(g, a.x, a.y, b.x, b.y, k + i, 5); }
  if (f.st === 'move' && f.m === 'f_white' && f.t > 3 && f.t < 22) { // all the heat in reach runs to one fist
    const q = hold(f.t, 2), x = snap(J.haB.x), y = snap(J.haB.y); for (let i = 0; i < 9; i++) { const u = 1 - ((q * 0.19 + i / 9) % 1), a = i * 2.4 + q * 0.12, z = PX * (u > 0.6 ? 1 : u > 0.3 ? 2 : 3); g.fillStyle = FIRE[u > 0.66 ? 1 : u > 0.33 ? 2 : 3]; g.fillRect(snap(x + Math.cos(a) * (6 + 40 * u)), snap(y + Math.sin(a) * (6 + 40 * u) * 0.8), z, z); }
    const z = 2.5 + hold(f.t, 4) * 1.3; spikes(g, x, y, 4, z * 0.8, z * 1.9, q, FIRE[2], q * 0.4); spikes(g, x, y, 4, z * 0.5, z * 1.1, q, WHITE, q * 0.4);
  }
  if (r.gut && f.st === 'move' && f.t > 10) for (let i = 0; i < 3; i++) { const u = ((t * 0.03 + i / 3) % 1), z = snap(7 - 5 * u); g.fillStyle = u < 0.4 ? '#978a8a' : '#665b68'; g.fillRect(snap(J.head.x + J.face * 9 + Math.sin(u * 5 + i) * 4) - z / 2, snap(J.head.y - 4 - u * 34) - z / 2, z, z); }
}

// ───────────────────────── flames ─────────────────────────
const LK = [1, 0.7, 0.44, 0.22], WK = [1, 0.68, 0.42, 0.22];
/** one tone (i: 0 outer .. 3 core) of a licking tongue from (x, y) along (dx, dy): a hooked wedge */
function lick(g, x, y, dx, dy, len, w, seed, i, c, bend = 1) {
  const W = w * WK[i], L = len * LK[i], b = (hash(seed) > 0.5 ? 1 : -1) * bend, P = (u, v) => [x + dx * L * u - dy * W * v, y + dy * L * u + dx * W * v]; if (W < 0.7) return;
  shape(g, [P(-0.08, -0.5), P(0.22, -1), P(0.55, -0.62 + b * 0.2), P(1, b * 0.55), P(0.66, 0.5 + b * 0.25), P(0.26, 1), P(-0.08, 0.5)], c);
}
const tongue = (g, x, y, dx, dy, len, w, seed, cols, bend) => { for (let i = 0; i < cols.length; i++) lick(g, x, y, dx, dy, len, w, seed, i, cols[i], bend); };
/** a run of fire along an axis: root, belly, then three ragged points and one lick that rises off the back */
function plume(g, x, y, dx, dy, L, w, k, cols, wall) {
  if (L < 3) return; const nx = -dy, ny = dx, up = dx >= 0 ? -1 : 1, j = (n) => hash(k * 3.1 + n) - 0.5;
  for (let i = 0; i < cols.length; i++) {
    const q = [1, 0.84, 0.62, 0.4][i], W = w * [1, 0.66, 0.38, 0.18][i], D = L * q, P = (u, v) => [x + dx * D * u + nx * W * v * up, y + dy * D * u + ny * W * v * up];
    // +v is the side that faces the sky
    const pts = [P(0, 0.42), P(0.2, 0.8 + j(1) * 0.3), P(0.42, 1.05), P(0.4 + j(2) * 0.1, 1.75 + j(3) * 0.5), P(0.66, 1 + j(4) * 0.3), P(0.92 + j(5) * 0.1, 0.95 + j(6) * 0.5), P(0.82, 0.36), P(1, 0.05 + j(7) * 0.4), P(0.8, -0.28), P(0.9 + j(8) * 0.12, -0.95 + j(9) * 0.4), P(0.6, -0.9), P(0.3, -0.85), P(0, -0.42)];
    shape(g, i > 1 ? pts.filter((_, n) => n !== 3) : pts, cols[i]);
  }
  if (wall) for (const v of [-1, 1]) for (let i = 0; i < 2; i++) tongue(g, x + dx * L, y + dy * L, nx * v * 0.92 - dx * 0.4, ny * v * 0.92 - dy * 0.4, w * (1.9 - i * 0.7) * (0.8 + hash(k + v + i) * 0.5), w * 0.5, k + v * 3 + i, cols.slice(i, i + 3));
  if (!wall) embers(g, x + dx * L, y + dy * L, dx, dy, w, 4, k, cols);
}
/** squares that broke off the end */
function embers(g, x, y, dx, dy, w, n, k, cols) {
  for (let i = 0; i < n; i++) { const u = 4 + hash(k + i * 3.3) * 20, v = (hash(k + i * 5.7) - 0.5) * w * 2.4, z = PX * (1 + Math.floor(hash(k + i) * 3.4)); g.fillStyle = cols[1 + (i % (cols.length - 1))]; g.fillRect(snap(x + dx * u - dy * v), snap(y + dy * u + dx * v - hash(k + i * 9) * 8), z, z); }
}
/** the furnace is a fan of separate licks with gaps between them, so whoever stands in it can still be seen */
function stream(g, d, t, cols) {
  const N = 15, k = hold(t, 2), list = [];
  for (let i = 0; i < N; i++) {
    const u = (i / N + k * 0.09) % 1, a = 6 + u * d.R * 0.82; if (a > d.L - 6) continue;
    const v = ((i * 4) % 9) / 4 - 1, w = d.w0 + ((d.w1 - d.w0) * a) / d.R, q = v * 0.3 * u, dx = d.dx - d.dy * q, dy = d.dy + d.dx * q;
    list.push([d.x0 + d.dx * a - d.dy * v * w * 0.62, d.y0 + d.dy * a + d.dx * v * w * 0.62, dx, dy - 0.12 * u, Math.min(26 + 44 * u, d.L - a + 8), 5 + w * 0.23, i * 3 + (k % 2), u]);
  }
  list.sort((a, b) => b[7] - a[7]);
  for (let c = 0; c < cols.length; c++) for (const [x, y, dx, dy, l, w, q, u] of list) if (c < 3 || u < 0.6) lick(g, x, y, dx, dy, l, w, q, c, cols[c], 0.8);
  plume(g, d.x0, d.y0, d.dx, d.dy, Math.min(d.L, 40), 8, k, cols.slice(1)); if (!d.wall) embers(g, d.x0 + d.dx * d.L, d.y0 + d.dy * d.L, d.dx, d.dy, d.w1 * 0.7, 7, k, cols);
  if (d.wall) for (const v of [-1, 1]) for (let i = 0; i < 3; i++) tongue(g, d.x0 + d.dx * d.L, d.y0 + d.dy * d.L + v * i * 6, -d.dx * 0.35, v, 16 + hash(k + i + v) * 22, 8, k + i * 3 + v, cols.slice(i ? 0 : 1, 4));
}
/** licks standing on a floor line, leaning away from the blow */
function grass(g, x0, x1, y, h, k, lean, cols) {
  const w = Math.abs(x1 - x0), n = Math.max(2, Math.round(w / 13)), d = x1 > x0 ? 1 : -1;
  for (let c = 0; c < cols.length; c++) for (let i = 0; i < n; i++) {
    const u = (i + 0.5) / n, x = x0 + d * w * u, H = h * (0.45 + 0.55 * u) * (0.7 + 0.55 * hash(k + i * 4.1)) * [1, 0.7, 0.42, 0.2][c], W = (w / n) * 0.72 * [1, 0.72, 0.46, 0.3][c];
    shape(g, [[x - W, y], [x - W * 0.7, y - H * 0.4], [x + lean * H * 0.5, y - H], [x + W * 0.6, y - H * 0.45], [x + W, y]], cols[c]);
  }
}
const spikes = (g, x, y, n, r0, r1, k, c, turn = 0) => { const P = []; for (let i = 0; i < n * 2; i++) { const a = (i / (n * 2)) * TAU + turn, r = i % 2 ? r0 : r1 * (0.78 + 0.4 * hash(k + i)); P.push([x + Math.cos(a) * r, y + Math.sin(a) * r]); } shape(g, P, c); };

/** a jagged ring, open in the middle: the fighters inside a blast stay visible while the hit holds the frame */
function burstRing(g, x, y, n, hole, r0, r1, k, c) {
  g.beginPath(); for (let i = 0; i < n * 2; i++) { const a = (i / (n * 2)) * TAU, r = i % 2 ? r0 : r1 * (0.78 + 0.4 * hash(k + i)); i ? g.lineTo(x + Math.cos(a) * r, y + Math.sin(a) * r) : g.moveTo(x + r, y); } g.closePath();
  for (let i = 0; i < n; i++) { const a = -((i + 0.5) / n) * TAU, r = hole * (i % 2 ? 0.86 : 1.08); i ? g.lineTo(x + Math.cos(a) * r, y + Math.sin(a) * r) : g.moveTo(x + Math.cos(a) * r, y + Math.sin(a) * r); } g.closePath(); g.fillStyle = c; g.fill('evenodd');
}
/** a hard-angled bolt: 1 px coloured edge, 2 px white core */
function zig(x0, y0, x1, y1, seed, amp) {
  const d = Math.sqrt((x1 - x0) ** 2 + (y1 - y0) ** 2) || 1, n = Math.max(2, Math.round(d / 22)), nx = -(y1 - y0) / d, ny = (x1 - x0) / d, P = [[x0, y0]];
  for (let i = 1; i < n; i++) { const u = (i + (hash(seed + i * 2.9) - 0.5) * 0.5) / n, o = (i % 2 ? 1 : -1) * amp * (0.4 + 0.9 * hash(seed + i * 7.7)); P.push([x0 + (x1 - x0) * u + nx * o, y0 + (y1 - y0) * u + ny * o]); }
  P.push([x1, y1]); return P;
}
function stroke(g, P, w, c) { g.beginPath(); P.forEach((p, i) => (i ? g.lineTo(snap(p[0]), snap(p[1])) : g.moveTo(snap(p[0]), snap(p[1])))); g.lineWidth = w; g.lineJoin = 'miter'; g.lineCap = 'butt'; g.strokeStyle = c; g.stroke(); }
function fork(g, x0, y0, x1, y1, seed, amp, core = 1) { const P = zig(x0, y0, x1, y1, seed, amp); stroke(g, P, PX * 3.6, VOLT[0]); if (core) stroke(g, P, PX * 1.8, VOLT[1]); return P; }
function spark(g, x, y, k) { x = snap(x); y = snap(y); const z = PX * (k % 2 ? 4 : 6); g.fillStyle = VOLT[0]; g.fillRect(x - z / 2, y - PX, z, PX * 2); g.fillRect(x - PX, y - z / 2, PX * 2, z); g.fillStyle = VOLT[1]; g.fillRect(x - PX, y - PX, PX * 2, PX * 2); }

// ───────────────────────── objects ─────────────────────────
const objects = {
  f_jet(g, o) {
    const d = o.d; if (d.L === undefined) return; const k = hold(o.t, 2), { x0, y0, dx, dy, L } = d, s = dx < 0 ? -1 : 1;
    switch (d.look) {
      case 1: plume(g, x0, y0, dx, dy, L + 4, 8, k, FIRE.slice(1), d.wall); break;
      case 2: grass(g, x0 - s * 20, x0 + dx * (L + 6), y0 + 12, 34, k, -s, FIRE); embers(g, x0 + dx * L, y0, dx, -0.3, 8, 4, k, FIRE); break;
      case 3: { // a chimney: two climbing walls of fire, open in the middle where he stands
        const x = x0 + dx * L * 0.3, m = k % 2 ? 1 : -1;
        for (let c = 0; c < 4; c++) for (const v of [-1, 1]) {
          lick(g, x + v * 29, y0 + 14, -v * 0.1, -1, L * (0.86 + 0.2 * (v === m)), 13, v * m > 0 ? 1 : 4, c, FIRE[c], 0.9);
          for (let i = 0; i < 2; i++) { const u = (i / 2 + k * 0.17) % 1; lick(g, x + v * (30 - 7 * u), y0 - u * L * 0.7, v * 0.34, -0.94, 30 + 12 * hash(k + i), 7, k + i, c, FIRE[c]); }
        }
        embers(g, x, y0 - L, 0, -1, 24, 8, k, FIRE); break;
      }
      case 4: stream(g, d, o.t, FIRE); break;
      case 5: { // a pressed jet: straight sides and two bright diamonds
        plume(g, x0, y0, dx, dy, L + 6, 11, k, FIRE.slice(0, 3), d.wall);
        for (let i = 0; i < 2; i++) { const a = 9 + i * 17 + (k % 2) * 3, z = 6 - i * 1.6; if (a < L) shape(g, [[x0 + dx * (a - z * 1.5), y0 + dy * (a - z * 1.5)], [x0 + dx * a - dy * z, y0 + dy * a + dx * z], [x0 + dx * (a + z * 1.5), y0 + dy * (a + z * 1.5)], [x0 + dx * a + dy * z, y0 + dy * a - dx * z]], FIRE[3]); } break;
      }
      case 6: { // needle: the only fire that is mostly white
        const w = k % 2 ? 5 : 3, bar = (a, h, c) => shape(g, [[x0 + dx * a - dy * h, y0 + dy * a + dx * h], [x0 + dx * L - dy * h, y0 + dy * L + dx * h], [x0 + dx * L + dy * h, y0 + dy * L - dx * h], [x0 + dx * a + dy * h, y0 + dy * a - dx * h]], c);
        bar(4, w, FIRE[1]); bar(2, w - 1.4, FIRE[2]); bar(0, 1.7, '#ffffff');
        for (let i = 0; i < 5; i++) { const a = L * (0.12 + 0.86 * hash(k + i * 3.9)), z = PX * 2, v = (hash(i + k) - 0.5) * 22; g.fillStyle = FIRE[1 + (i % 2)]; g.fillRect(snap(x0 + dx * a - dy * v), snap(y0 + dy * a + dx * v), z * 2, PX); }
        spikes(g, x0, y0, 5, 4, 14, k, FIRE[2], k); spikes(g, x0, y0, 4, 2.6, 8, k + 3, '#ffffff', k * 0.7);
        if (d.wall) { spikes(g, x0 + dx * L, y0 + dy * L, 6, 6, 19, k + 5, FIRE[1], k); spikes(g, x0 + dx * L, y0 + dy * L, 5, 3, 9, k + 7, FIRE[3], k); } break;
      }
      case 8: { // the comet's tail streams away from the heel, brightest at the front
        plume(g, x0, y0, dx, dy, L, 15, k, FIRE, 0); spikes(g, x0, y0, 5, 6, 14, k, FIRE[2], k); spikes(g, x0, y0, 4, 3, 8, k, FIRE[3], k * 0.5); break;
      }
      default: plume(g, x0, y0, dx, dy, L + 6, d.look === 7 ? 12 : 13, k, FIRE, d.wall);
    }
  },
  f_blast(g, o) { // two ticks white, two ticks burst, then it is a broken ring
    const r = o.w / 2, k = hold(o.t, 2) + o.id, x = o.x, y = o.y;
    if (o.t < 4) { const q = o.t < 2 ? 0.86 : 1; burstRing(g, x, y, 10, r * 0.4 * q, r * 0.72 * q, r * 1.15 * q, k, FIRE[0]); burstRing(g, x, y, 9, r * 0.36 * q, r * 0.6 * q, r * 0.92 * q, k + 1, FIRE[1]); burstRing(g, x, y, 9, r * 0.36 * q, r * 0.5 * q, r * 0.7 * q, k + 2, FIRE[o.t < 2 ? 3 : 2]); return; }
    for (let i = 0; i < 9; i++) { const a = (i / 9) * TAU + hash(k + i) * 0.4; tongue(g, x + Math.cos(a) * r * 0.62, y + Math.sin(a) * r * 0.62, Math.cos(a), Math.sin(a), r * (0.36 + 0.3 * hash(k + i * 3)), r * 0.13, k + i, FIRE.slice(0, 2)); }
  },
  f_kindle(g, o) {
    const left = o.d.fuse - o.t, k = hold(o.t, 3), on = left < 24 ? o.t % 4 < 2 : left < 60 ? o.t % 10 < 5 : 0, x = snap(o.x), y = snap(o.y), armed = o.t > o.d.arm;
    tongue(g, x, y + 4, -clamp(o.vx * 0.1, -0.8, 0.8), -1, 21 + 9 * hash(k), 7, k, FIRE.slice(0, 3));
    g.fillStyle = INK; g.fillRect(x - 8, y - 4.8, 16, 11.2); g.fillRect(x - 4.8, y - 8, 9.6, 17.6);
    g.fillStyle = on ? '#ffffff' : armed ? FIRE[1] : RUST; g.fillRect(x - 6.4, y - 3.2, 12.8, 8); g.fillRect(x - 3.2, y - 6.4, 6.4, 14.4);
    g.fillStyle = on ? '#ffffff' : armed ? FIRE[3] : FIRE[1]; g.fillRect(x - 3.2, y - 1.6, 6.4, 4.8);
    if (armed) for (let i = 0; i < 4; i++) { const a = (i / 4) * TAU + hold(o.t, 6) * 0.4, r = 15 + (k % 2) * 1.6; g.fillStyle = on ? FIRE[3] : FIRE[1]; g.fillRect(snap(x + Math.cos(a) * r), snap(y + Math.sin(a) * r), PX * 2, PX * 2); }
  },
  f_wheel(g, o) { // dull once it has turned back: nobody's now
    const c = o.d.back ? DULL : FIRE, k = hold(o.t, 2), a = k * 0.42 * (o.vx < 0 ? -1 : 1), r = 20, x = o.x, y = o.y, n = 9, dir = o.vx < 0 ? -1 : 1;
    for (let i = 0; i < 4; i++) tongue(g, x - dir * (8 + i * 5), y - 13 + i * 9, -dir, -0.25, 15 + 16 * hash(k + i), 5, k + i, c.slice(0, 2));
    const ring = (R, q, col) => { g.beginPath(); for (let i = 0; i < n * 2; i++) { const an = (i / (n * 2)) * TAU + a, e = R * (i % 2 ? 0.9 : 1.16); const X = x + Math.cos(an) * e, Y = y + Math.sin(an) * e; i ? g.lineTo(X, Y) : g.moveTo(X, Y); } g.closePath(); g.arc(x, y, q, 0, TAU, true); g.fillStyle = col; g.fill('evenodd'); };
    ring(r + 1.5, 8.5, INK); ring(r, 10, c[0]); ring(r * 0.84, 11.5, c[1]); ring(r * 0.74, 12.8, c[3]);
    for (let i = 0; i < 3; i++) { const an = a + (i / 3) * TAU; stroke(g, [[x + Math.cos(an) * 4, y + Math.sin(an) * 4], [x + Math.cos(an) * 12, y + Math.sin(an) * 12]], 3.2, c[1]); }
  },
  f_brand(g, o) {
    const k = hold(o.t, 4), x = snap(o.x), y = snap(o.y); if (o.life - o.t < 60 && o.t % 6 < 3) return;
    tongue(g, x, y, 0, -1, 13 + 6 * hash(k), 5, k, FIRE.slice(0, 2)); g.fillStyle = INK; g.fillRect(x - 6.4, y - 6.4, 12.8, 12.8); g.fillStyle = FIRE[k % 2 ? 1 : 0]; g.fillRect(x - 4.8, y - 4.8, 9.6, 9.6); g.fillStyle = k % 2 ? '#ffffff' : FIRE[2]; g.fillRect(x - 1.6, y - 3.2, 3.2, 6.4); g.fillRect(x - 3.2, y - 1.6, 6.4, 3.2);
  },
  f_sun(g, o) { // a ball of packed fire, not a drawing of the sun: a heavy lit body with a ragged burning rim that turns in steps
    const grow = clamp(o.t / 10, 0.2, 1) * clamp((o.life - o.t) / 30, 0.2, 1), r = 25 * grow, k = hold(o.t, 6), x = snap(o.x), y = snap(o.y), n = 11, disc = (cx, cy, q, c) => { g.fillStyle = c; g.beginPath(); g.arc(cx, cy, q, 0, TAU); g.fill(); };
    for (let c = 0; c < 2; c++) for (let i = 0; i < n; i++) { const a = (i / n) * TAU + k * 0.17, l = r * (0.5 + 0.55 * hash(i * 3 + (k % 3))); lick(g, x + Math.cos(a) * r * 0.86, y + Math.sin(a) * r * 0.86, Math.cos(a + 0.5), Math.sin(a + 0.5), l, r * 0.27, i, c, FIRE[c], 1); }
    disc(x, y, r + 2.6, FIRE[0]); disc(x, y, r, FIRE[1]); disc(x - r * 0.1, y - r * 0.1, r * 0.86, FIRE[2]); disc(x - r * 0.24, y - r * 0.24, r * 0.6, FIRE[3]); disc(x - r * 0.32, y - r * 0.32, r * 0.32, WHITE);
    embers(g, x, y + r, 0, 1, r, 4, k, FIRE);
  },
  f_pillar(g, o) {
    const x = o.x, k = hold(o.t, 2) + o.id, f = Math.floor(x) % 2 ? 1 : -1; if (o.t < 2) { for (let c = 0; c < 4; c++) { const w = [15, 11, 7, 3.4][c], H = [142, 126, 104, 78][c]; shape(g, [[x - w * 1.5, 0], [x - w * 0.6, -H * 0.16], [x - w * 0.42, -H * 0.62], [x + f * w * 0.2, -H], [x + w * 0.42, -H * 0.56], [x + w * 0.6, -H * 0.13], [x + w * 1.5, 0]], FIRE[c]); } return; }
    if (o.t < 7) { const h = [0, 150, 186, 176][hold(o.t, 2)] || 170; for (let c = 0; c < 4; c++) { const w = [18, 13, 8, 3.6][c], H = h * [1, 0.88, 0.7, 0.5][c], j = (n) => (hash(k + n) - 0.5) * 8; shape(g, [[x - w * 1.15, 0], [x - w * 0.7, -H * 0.22], [x - w * 1.05 + j(1), -H * 0.45], [x - w * 0.6, -H * 0.66], [x - w * 0.8 + j(2), -H * 0.86], [x + f * w * 0.4 + j(3), -H], [x + w * 0.6, -H * 0.78], [x + w * 1.05 + j(4), -H * 0.6], [x + w * 0.65, -H * 0.38], [x + w * 0.95, -H * 0.18], [x + w * 1.15, 0]], FIRE[c]); } return; }
    for (let i = 0; i < 5; i++) { const y = -30 - i * 34 - o.t * 3, w = 13 - i * 1.5; tongue(g, x + (hash(k + i) - 0.5) * 16, y, 0, -1, 26, w * 0.7, k + i, FIRE.slice(0, i % 2 ? 2 : 3)); }
  },
  f_sphere(g, o) { // the whole breath at once: a bright jagged ring, then a hollow star of tongues that opens and breaks
    const R = o.d.r, k = hold(o.t, 2), x = o.x, y = o.y;
    if (o.t < 2) { const n = Math.max(9, Math.round(R / 9)); burstRing(g, x, y, n, R * 0.5, R * 0.72, R * 0.98, k, FIRE[0]); burstRing(g, x, y, n, R * 0.48, R * 0.66, R * 0.86, k + 1, FIRE[1]); burstRing(g, x, y, n, R * 0.47, R * 0.58, R * 0.74, k + 2, FIRE[3]); return; }
    const u = clamp((o.t - 2) / 12, 0, 1), n = Math.max(9, Math.round(R / 8)), cols = o.t < 8 ? FIRE : FIRE.slice(0, 2);
    for (let i = 0; i < n; i++) { if (o.t > 9 && hash(i + k) > 0.6) continue; const a = (i / n) * TAU + (k % 2) * 0.12, r0 = R * (0.55 + 0.4 * u); let px = x + Math.cos(a) * r0, py = Math.min(-2, y + Math.sin(a) * r0); tongue(g, px, py, Math.cos(a), Math.sin(a) - 0.25, R * (0.46 - 0.3 * u) * (0.75 + 0.5 * hash(k + i)), 6 + R * 0.045, k + i, cols); }
    if (o.t < 6) embers(g, x, y, 0, -1, R * 0.7, 12, k, FIRE);
  },
  f_fork(g, o) { // two shapes, alternating every two ticks; then only the scar in the air
    const p = o.d.p, k = hold(o.t, 2); if (o.t > 13 && o.t % 4 > 1) return; const live = o.t < 9;
    for (const i of [0, 2]) {
      const x0 = p[i], y0 = p[i + 1], x1 = p[i + 2], y1 = p[i + 3], d = Math.sqrt((x1 - x0) ** 2 + (y1 - y0) ** 2); if (d < 2) continue;
      const c = i ? 0 : Math.min(42, d * 0.4) / d; // it leaves the heel, not the hip
      const P = zig(x0 + (x1 - x0) * c, y0 + (y1 - y0) * c, x1, y1, o.id + (k % 2) * 31 + i, live ? 11 : 9);
      if (live) for (let b = 1; b < P.length - 1; b += 2) { const a = Math.atan2(y1 - y0, x1 - x0) + (hash(b + k + i) - 0.5) * 2.4, l = 14 + hash(b * 3 + k) * 26; stroke(g, zig(P[b][0], P[b][1], P[b][0] + Math.cos(a) * l, P[b][1] + Math.sin(a) * l, b + k, 5), PX * 1.4, VOLT[0]); }
      if (o.t < 4) stroke(g, P, PX * 6, VOLT[0]); stroke(g, P, live ? PX * 4 : PX * 1.4, VOLT[0]); if (live) stroke(g, P, PX * (o.t < 4 ? 3 : 2), VOLT[1]);
    }
    if (live) { spark(g, p[2], p[3], k); spikes(g, p[4], p[5], 6, 5, 17, k, VOLT[0], k); spikes(g, p[4], p[5], 5, 3, 10, k + 2, VOLT[1], k); }
  },
  f_chain() {},
};

// ───────────────────────── events ─────────────────────────
const SM = ['#665b68', '#38323f'];
function onEvent(e, s, fx) {
  switch (e.e) {
    case 'f_gutter': fx.burst('smoke', e.x, e.y - 22, { n: 7, dir: 90, spread: 90, speed: 1.6, size: 9, color: SM }); fx.burst('ember', e.x, e.y, { n: 6, dir: 270, spread: 140, speed: 2, size: 3, color: [FIRE[0], RUST] }); break;
    case 'f_refuel': fx.burst('ember', e.x, e.y, { n: 3 + e.n * 2, spread: 360, speed: 1.6, size: 3, grav: -0.05, color: [FIRE[2], FIRE[3]] }); break;
    case 'f_ignite': fx.burst('flame', e.x, -4, { n: Math.round(e.w / 12), dir: 90, spread: 60, speed: 2.2, size: 7, vx: 0 }); break;
    case 'f_lick': fx.burst('spark', e.x, e.y, { n: 5, dir: e.dir > 0 ? 180 : 0, spread: 130, speed: 6 }); break;
    case 'f_blast': fx.flash(e.x, e.y, e.r * 0.8, FIRE[3], 3); fx.ring(e.x, e.y, { r0: e.r * 0.5, r1: e.r * 1.5, life: 12, color: FIRE[2], w: 4 }); fx.burst('ember', e.x, e.y, { n: 16, spread: 360, speed: 7, size: 4, life: 34, grav: 0.12, color: FIRE.slice(1) }); fx.burst('smoke', e.x, e.y, { n: 6, spread: 360, speed: 2, size: 13, color: SM }); fx.shake(0.3); if (e.y > -80) fx.decal(e.x, 'scorch', { w: e.r * 1.3 }); break;
    case 'f_bounce': fx.burst('ember', e.x, Math.min(-3, e.y), { n: 7, dir: 90, spread: 150, speed: 4, size: 3, color: FIRE.slice(1) }); fx.shake(0.06); break;
    case 'f_erupt': fx.burst('ember', e.x, -20, { n: 5, dir: 90, spread: 50, speed: 9, size: 4, grav: 0.14, color: FIRE.slice(1) }); fx.burst('dust', e.x, -2, { n: 2, dir: 90, spread: 160, speed: 2 }); fx.shake(0.1); fx.decal(e.x, 'scorch', { w: 40 }); break;
    case 'f_kick': fx.ring(e.x - e.dx * 18, e.y - e.dy * 18, { r0: 5, r1: 34, life: 10, color: FIRE[2], w: 4 }); fx.burst('dust', e.x, -2, { n: e.y > -60 ? 7 : 0, dir: e.dx > 0 ? 180 : 0, spread: 70, speed: 4 }); fx.kick(-e.dx * 3, -e.dy * 3); break;
    case 'f_draw': for (let i = 0; i < 5; i++) { const a = -0.3 + i * 0.85, r = 60 + (i % 2) * 22; fx.streak([[e.x + Math.cos(a) * r, e.y - Math.sin(a) * r * 0.7], [e.x + Math.cos(a + 0.3) * r * 0.55, e.y - Math.sin(a + 0.3) * r * 0.4], [e.x, e.y]], { color: '#e4d9c0', w: 4, life: 9 }); } break;
    case 'f_inhale': // the floor's fire comes loose in strips and goes in at the mouth
      for (const x of e.at) { const h = -36 - Math.abs(x - e.x) * 0.3, p = [[x, -4], [x + (e.x - x) * 0.3, h], [x + (e.x - x) * 0.72, e.y - 6], [e.x, e.y]]; fx.streak(p, { color: FIRE[0], w: 17, life: 12 }); fx.streak(p, { color: FIRE[2], w: 9, life: 10 }); fx.burst('ember', x, -8, { n: 4, dir: x < e.x ? 50 : 130, spread: 40, speed: 5, size: 4, life: 16, color: FIRE.slice(1) }); }
      if (e.at.length) fx.flash(e.x, e.y, 24, FIRE[2], 3); break;
    case 'f_needle': fx.flash(e.x, e.y, 30, FIRE[3], 3); fx.ring(e.x, e.y, { r0: 4, r1: 34, life: 11, color: FIRE[3], w: 4 }); fx.shake(0.3); break;
    case 'f_bore': fx.burst('spark', e.x, e.y, { n: 16, spread: 360, speed: 9 }); fx.burst('chips', e.x, e.y, { n: 8, spread: 360, speed: 5 }); fx.shake(0.15); break;
    case 'f_splash': fx.burst('flame', e.x, -6, { n: 10, dir: 90, spread: 160, speed: 5, size: 9 }); fx.ring(e.x, -2, { r0: 8, r1: 62, life: 12, color: FIRE[2], w: 5, flat: 0.75 }); fx.burst('dust', e.x, -2, { n: 6, dir: 90, spread: 170, speed: 3 }); fx.decal(e.x, 'scorch', { w: 60 }); fx.shake(0.22); break;
    case 'f_flash': fx.flash(e.x, e.y, 30, FIRE[2], 3); fx.burst('spark', e.x, e.y, { n: 8, spread: 360, speed: 5 }); break;
    case 'f_crackle': fx.burst('spark', e.x, e.y, { n: 4, spread: 360, speed: 4, color: VOLT }); break;
    case 'f_volt': fx.flash(e.x, e.y - 30, 26 + 12 * e.v, VOLT[2], 3); fx.burst('spark', e.x, e.y - 30, { n: 8 + 6 * e.v, spread: 360, speed: 6, color: VOLT }); fx.ring(e.x, -2, { r0: 40, r1: 6, life: 10, color: VOLT[0], w: 3, flat: 0.7 }); break;
    case 'f_bolt': fx.flash(e.pts[2], e.pts[3], 34, VOLT[2], 3); fx.flash(e.pts[4], e.pts[5], 42, VOLT[2], 3); fx.shake(0.55); break;
    case 'f_ground': fx.burst('spark', e.x, e.y, { n: 18, spread: 360, speed: 8, color: VOLT }); fx.ring(e.x, e.y, { r0: 6, r1: 54, life: 10, color: VOLT[2], w: 4, flat: e.k === 'floor' ? 0.75 : 0 }); if (e.k === 'floor') fx.decal(e.x, 'scorch', { w: 54 }); break;
    case 'f_leak': fx.burst('spark', e.x, -8, { n: 10, dir: 90, spread: 180, speed: 4, color: VOLT }); break;
    case 'f_backfire': fx.flash(e.x, e.y, 40 + 16 * e.n, VOLT[2], 3); fx.ring(e.x, e.y, { r0: 10, r1: 60 + 30 * e.n, life: 13, color: VOLT[0], w: 6 }); for (let i = 0; i < 3 + e.n * 2; i++) { const a = (i / (3 + e.n * 2)) * TAU + 0.4; fx.bolt(e.x, e.y, e.x + Math.cos(a) * 76, Math.min(-2, e.y + Math.sin(a) * 64), { color: VOLT[0], w: 3, life: 10 }); } fx.shake(0.35 + 0.15 * e.n); break;
    case 'f_sphere': fx.ring(e.x, e.y, { r0: e.r * 0.4, r1: e.r * 1.15, life: 12, color: FIRE[3], w: 5 }); fx.burst('ember', e.x, e.y, { n: 10 + Math.round(e.r / 8), spread: 360, speed: 5 + e.r / 30, size: 4, life: 36, color: FIRE.slice(1) }); fx.shake(0.2 + e.r / 500); fx.decal(e.x, 'scorch', { w: e.r }); break;
    case 'f_press': fx.burst('spark', e.x, e.y, { n: 10, spread: 360, speed: 5 }); fx.flash(e.x, e.y, 22, FIRE[2], 3); break;
    case 'f_sputter': fx.burst('smoke', e.x, e.y, { n: 6, dir: 90, spread: 70, speed: 2, size: 9, color: SM }); fx.burst('spark', e.x, e.y, { n: 6, spread: 200, dir: 90, speed: 3 }); break;
    case 'f_stamp': fx.ring(e.x, -2, { r0: 8, r1: 90, life: 14, color: FIRE[2], w: 6, flat: 0.78 }); fx.burst('dust', e.x, -2, { n: 10, dir: 90, spread: 170, speed: 4 }); fx.decal(e.x, 'crack', { w: 70 }); fx.shake(0.35); break;
    case 'f_scorch': fx.burst('ember', e.x, e.y, { n: 2, dir: 90, spread: 80, speed: 1.6, size: 3, color: FIRE.slice(1) }); break;
  }
}
/** which limb carries the fire, tick by tick, and from when */
const LIMB = { f_flint: ['haB', 4, 8], f_lance: ['heB', 7, 14], f_scythe: ['heB', 7, 15], f_flue: ['heB', 6, 16], f_cold: ['heB', 5, 9], f_coal: ['haB', 12, 17], f_wheel: ['heB', 9, 15], f_kindle: ['haB', 8, 13], f_heels: ['heB', 8, 70], f_white: ['haB', 18, 28], f_crown: ['heB', 12, 16], f_noon: ['haB', 11, 18] };
const TRAIL = [{ m: '', p: [] }, { m: '', p: [] }]; // cosmetic memory only: where the burning limb was a moment ago
function during(f, s, fx, t, J) {
  const l = LIMB[f.m], T = TRAIL[f.i] || TRAIL[0]; if (T.m !== f.m || f.t < 2) { T.m = f.m; T.p = []; }
  if (f.res && f.res.gut && f.t % 9 === 0) fx.burst('smoke', J.head.x + J.face * 8, J.head.y - 6, { n: 1, dir: 90, spread: 40, speed: 1.4, size: 6, color: SM });
  if (!l || t < l[1] || t > l[2]) { T.p.length = 0; return; }
  const q = J[l[0]], cold = f.m === 'f_cold'; T.p.push([q.x, q.y]); if (T.p.length > 5) T.p.shift();
  const n = T.p.length; if (n > 2) { const a = T.p[0], d = Math.abs(a[0] - q.x) + Math.abs(a[1] - q.y); if (d > 16) { fx.streak(T.p, { color: cold ? '#e4d9c0' : FIRE[0], w: 15, life: 7, back: 1 }); if (!cold) fx.streak(T.p.slice(1), { color: FIRE[2], w: 7, life: 5, back: l[0] === 'haB' ? 1 : 0 }); } }
  if (!cold && hold(t, 2) * 2 === t) fx.burst('ember', q.x, q.y, { n: 2, spread: 360, speed: 1.8, size: 3.2, life: 22, grav: -0.04, vx: -J.face, color: FIRE.slice(1) });
}

export default {
  id: 'fire', palette: PAL, build: { scale: 1, limb: 8.6, torso: 14, head: 9.6 }, poses,
  body: { legs: RUST, top: 'cloth', sleeve: 0, shoes: 'dark', wraps: 'cloth2', hair: null, sash: null, loose: 1.05 },
  hair, back, garment, aura, objects, onEvent, during,
};
