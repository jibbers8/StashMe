// The look of DOLMEN: as wide as he is tall and never in a hurry. Shaved head, bare shoulders, forearms wrapped in pale cloth, a
// heavy ochre work apron stitched along its edge, charcoal under it, and a rope belt as thick as a wrist.
// Rock is drawn as a row of separate stone columns with uneven lit tops that come up one after another. Every shape is flat
// colour with its own light, mid and shadow facets; nothing is thinner than one art pixel (1.3 units).
import { hash, bolt, poly as fill, TAU } from '../draw.js';
import { R } from '../palette.js';

const PAL = { skin: R.skinC[3], cloth: R.char[2], cloth2: R.clay[3], dark: R.char[1], accent: R.bone[4], glow: R.clay[5] };
const APRON = R.clay[3], APRON2 = R.clay[2], THREAD = R.clay[5], ROPE = R.stone[5], ROPE2 = R.stone[3], WRAP = R.bone[4], WRAP2 = R.bone[2], UNDER = R.char[2];
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), sg = (v) => (v < 0 ? -1 : 1), D2R = Math.PI / 180;

// ───────────────────────── poses ─────────────────────────
// The head stays level and the feet stay put: 25 forward, 24 back. The hips drop, turn and stop; the arm arrives last.
const P = (hip, lean, fA, fB, hA, hB, tw, more) => ({ hip, lean, head: 0, fA: typeof fA === 'number' ? [fA, 0] : fA, fB: typeof fB === 'number' ? [fB, 0] : fB, hA, hB, tw, kB: -1, gA: 'fist', gB: 'fist', ...more });
const palms = { gA: 'palm', gB: 'palm' }, claws = { gA: 'claw', gB: 'claw' }, open = { gA: 'open', gB: 'open' };
const poses = {
  stand: P([0, 39], 2, 23, -22, [30, 65], [-1, 47], 0.14, { gA: 'palm' }),
  crouch: P([0, 28], 14, 26, -25, [28, 42], [4, 36], 0.2, { head: -8 }),
  land: P([0, 25], 18, 27, -26, [28, 26], [-22, 34], 0.35, { head: -12 }),
  dash: P([7, 30], 20, 32, -29, [30, 50], [-8, 42], 0.25, { head: -14 }),
  backdash: P([-7, 33], -3, 24, -27, [27, 62], [10, 50], 0.2),
  jump: P([0, 46], 8, [18, 14], [-14, 2], [22, 84], [-16, 58], 0.35, { head: -8 }),
  rise: P([0, 47], 8, [18, 18], [-14, 9], [22, 82], [-18, 60], 0.35, { head: -8 }),
  apex: P([0, 46], 14, [17, 20], [-13, 15], [27, 66], [-20, 64], 0.4, { head: -8 }),
  fall: P([0, 47], 8, [15, 10], [-14, 8], [28, 78], [-26, 76], 0.45, open),
  guardHigh: P([-3, 33], -2, 25, -26, [20, 78], [17, 64], 0.35, { head: 6 }),
  guardLow: P([-3, 26], 10, 27, -26, [27, 27], [22, 45], 0.35, { gA: 'palm' }),
  hurtHigh: P([4, 35], -18, 22, -24, [20, 48], [-26, 54], 0.55, { head: -26, bow: -10, ...claws }),
  hurtGut: P([-9, 32], 36, 20, -27, [26, 34], [18, 30], 0.35, { head: 20, bow: 20, ...claws }),
  hurtLow: P([-5, 27], 24, 20, -24, [22, 40], [-18, 36], 0.4, { head: 12, bow: 8, gA: 'open' }),
  win: P([0, 47], 0, 14, -13, [16, 62], [12, 57], 0.35, { head: 4 }),
  lose: P([-4, 25], 26, 17, -24, [22, 22], [0, 24], 0.35, { head: 30, bow: 12, gA: 'open' }),
  // raising
  digIn: P([-2, 27], 24, 26, -25, [28, 18], [16, 14], 0.4, { head: -16, ...claws }),
  raiseUp: P([2, 38], -7, 26, -25, [31, 84], [20, 76], 0.4, { head: -4 }),
  digDeep: P([1, 23], 42, 27, -25, [27, 5], [14, 3], 0.45, { head: -30, ...claws }),
  heave: P([-5, 29], 10, 26, -25, [22, 34], [14, 28], 0.45, { head: -8, ...claws }),
  hoist: P([0, 35], -3, 25, -25, [14, 92], [-11, 92], 0.5, { head: 2, ...palms }),
  stompHigh: P([-4, 40], -6, [21, 27], -14, [24, 74], [-10, 50], 0.25, { aA: 14 }),
  stompLow: P([4, 27], 7, 29, -26, [27, 36], [-18, 40], 0.4, { head: -6 }),
  fistUp: P([2, 32], -5, 28, -26, [23, 88], [-2, 42], 0.1, { head: -8 }),
  perch: P([0, 30], 8, 15, -15, [22, 44], [-4, 38], 0.25, { head: -4 }),
  // hands
  palmCoil: P([-8, 32], -5, 24, -26, [27, 60], [-18, 48], 0.02, { head: 4, gA: 'palm', gB: 'open' }),
  palmHit: P([10, 30], 9, 30, -30, [2, 45], [50, 58], 0.96, { head: -7, gB: 'palm' }),
  palmSettle: P([5, 32], 5, 28, -27, [14, 48], [35, 54], 0.6, { gB: 'open' }),
  kickCoil: P([-4, 42], -10, [20, 30], -13, [20, 66], [-14, 50], 0.35, { aA: 30 }),
  heelShove: P([4, 40], -24, [51, 41], -14, [8, 64], [-28, 54], 0.6, { head: 18, aA: 86 }),
  kickPlant: P([6, 32], 10, [31, 3], -22, [26, 56], [-8, 44], 0.4),
  fellUp: P([-6, 38], -16, 23, -25, [2, 95], [-12, 93], 0.5, { head: 4 }),
  fellDown: P([8, 24], 36, 29, -28, [38, 25], [32, 20], 0.5, { head: -24 }),
  hurlCoil: P([-9, 33], -15, 24, -26, [2, 88], [-26, 76], 0.6, { head: 8, ...open }),
  hurlOut: P([11, 31], 22, 31, -30, [45, 56], [42, 46], 0.5, { head: -16, ...palms }),
  bowlLow: P([9, 23], 38, 31, -29, [8, 30], [44, 17], 0.92, { head: -26, ...open }),
  scuffBack: P([-3, 37], 1, [6, 4], -22, [26, 60], [0, 44], 0.2),
  scuff: P([-6, 35], -9, [44, 5], -20, [20, 56], [-8, 42], 0.25, { aA: 34 }),
  gripCoil: P([-6, 32], 3, 24, -25, [16, 58], [4, 48], 0.3, claws),
  grabReach: P([11, 29], 15, 31, -29, [46, 58], [43, 48], 0.5, { head: -10, ...claws }),
  grabHold: P([2, 31], 2, 26, -25, [33, 58], [30, 47], 0.4),
  throwOut: P([10, 28], 28, 31, -29, [40, 48], [36, 38], 0.75, { head: -14, ...open }),
  throwOver: P([-5, 34], -24, 22, -24, [-6, 88], [-22, 78], 0.6, { head: 8, ...open }),
  anvilUp: P([-1, 38], -8, 25, -25, [27, 84], [20, 78], 0.4),
  anvilBack: P([-4, 36], -22, 23, -25, [-6, 88], [-18, 82], 0.5, { head: 10 }),
  anvilDown: P([7, 23], 38, 29, -27, [37, 17], [32, 11], 0.5, { head: -26 }),
  // calling
  callOut: P([6, 31], 10, 29, -27, [48, 62], [-6, 44], 0.05, { head: -6, gA: 'claw' }),
  callPull: P([-9, 29], -9, 23, -27, [8, 54], [-18, 46], 0.4, { head: 6 }),
  callWide: P([0, 30], -4, 27, -27, [32, 62], [-31, 60], 0.5, claws),
  callFist: P([1, 31], 4, 27, -27, [28, 64], [24, 54], 0.45),
  // armour
  wrapIn: P([-1, 30], 9, 25, -25, [15, 64], [22, 54], 0.45, { head: 8 }),
  wrapSet: P([0, 33], 0, 26, -25, [27, 68], [22, 50], 0.3),
  hunch: P([-1, 27], 22, 25, -25, [14, 46], [8, 42], 0.45, { head: 10, bow: 16 }),
  shrugOut: P([0, 37], -9, 27, -27, [32, 74], [-31, 72], 0.5, { head: -8 }),
  // getting around
  runUp: P([4, 48], 12, [22, 34], [-10, 8], [8, 58], [6, 88], 0.6, { head: -8 }),
  runTop: P([0, 40], 26, [14, 17], [-8, 9], [26, 58], [-22, 58], 0.4, { head: -16 }),
  kneeFly: P([5, 49], -8, [18, 30], [-16, 16], [20, 82], [-14, 58], 0.6),
  under: P([0, -70], 10, [6, -112], [-6, -112], [6, -44], [-6, -44], 0.4),
  surge: P([1, 48], -6, [9, 10], [-9, 2], [2, 54], [20, 96], 0.85, { head: -14 }),
  climbOut: P([0, 27], 28, 24, -22, [27, 14], [-16, 22], 0.4, { head: -18, ...open }),
  dropCoil: P([0, 46], 5, [16, 27], [-7, 20], [18, 86], [-16, 84], 0.5),
  dropStomp: P([0, 45], 2, [8, 4], [-9, 4], [24, 74], [-23, 74], 0.5),
  // floor
  pressUp: P([0, 38], -4, 25, -24, [24, 78], [12, 74], 0.45, palms),
  pressDown: P([2, 23], 30, 28, -26, [29, 9], [17, 6], 0.45, { head: -20, ...palms }),
  churn: P([-2, 24], 28, 27, -26, [14, 6], [30, 11], 0.7, { head: -18, ...palms }),
  // stillness: both legs square, one palm out, one fist waiting
  stillSet: P([0, 27], 0, 28, -28, [29, 54], [-1, 36], 0.12, { gA: 'palm' }),
  stillHold: P([0, 26], 0, 28, -28, [30, 52], [-2, 35], 0.12, { gA: 'palm' }),
  // the big three
  tiltHeave: P([3, 39], -13, 28, -26, [32, 82], [19, 80], 0.45, { head: -2, ...palms }),
  spread: P([0, 35], -5, 27, -27, [32, 74], [-32, 72], 0.5, palms),
  spreadLow: P([0, 24], 2, 29, -29, [33, 44], [-33, 43], 0.5, palms),
  clapShut: P([3, 29], 6, 28, -28, [31, 62], [30, 54], 0.5, palms),
};

// ───────────────────────── small shapes ─────────────────────────
const quad = (g, a, b, c, d, col) => fill(g, [a, b, c, d], col);
function line(g, pts, col, w = 1.4) { g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.strokeStyle = col; g.lineWidth = w; g.lineCap = 'butt'; g.lineJoin = 'miter'; g.stroke(); }
const mid = (a, b, u) => [a.x + (b.x - a.x) * u, a.y + (b.y - a.y) * u];
/** a chip of stone: lit top, dark underside */
function chip(g, x, y, r, m) { g.fillStyle = m.m2; g.fillRect(x - r, y - r, r * 2, r * 2); g.fillStyle = m.lit; g.fillRect(x - r, y - r, r * 2, Math.max(1.4, r * 0.7)); }

// ───────────────────────── stone ─────────────────────────
// lit top, light face, face, shade face, seam; band = the seam of clay that runs through his rock; crack = lines
const MAT = {
  stone: { lit: R.stone[5], li: R.bone[3], m: R.stone[4], m2: R.stone[3], sh: R.stone[2], seam: R.stone[1], band: R.clay[2], band2: R.clay[1], crack: R.stone[0] },
  wet: { lit: R.stone[4], li: R.stone[4], m: R.stone[3], m2: R.stone[2], sh: R.stone[1], seam: R.stone[0], band: R.clay[1], band2: R.clay[0], crack: R.ink[0] },
  hot: { lit: R.fire[4], li: R.fire[3], m: R.fire[2], m2: R.fire[1], sh: R.fire[0], seam: R.fire[4], band: R.fire[3], band2: R.fire[2], crack: R.fire[5] },
  ice: { lit: R.bone[5], li: R.frost[2], m: R.frost[1], m2: R.frost[0], sh: R.night[2], seam: R.night[2], band: R.sky[2], band2: R.frost[0], crack: R.bone[5] },
};
const matOf = (d) => (d.m ? MAT.ice : d.hot > 0 && (d.hot > 60 || ((d.hot / 5) | 0) % 2) ? MAT.hot : d.wet > 40 ? MAT.wet : MAT.stone);
const hurtOf = (o) => (o.d.hp0 ? clamp(1 - o.hp / o.d.hp0, 0, 1) : 0);

/**
 * A row of stone columns standing on (0, 0), W wide and H tall. grow 0..1: how far up they are; they rise one after another.
 * side: 1 | -1 when the row has fallen that way, so the light falls along its length instead of on the tops.
 */
function columns(g, W, H, sd, m, { grow = 1, hurt = 0, side = 0, frost = 0, wide = 8 } = {}) {
  const n = Math.max(2, Math.round(W / wide)), hx = W / 2 + 1, tall = Math.floor(hash(sd + 3) * n), e = [-hx]; for (let i = 1; i < n; i++) e.push(-hx + (i + (hash(sd + i * 7) - 0.5) * 0.44) * ((hx * 2) / n)); e.push(hx);
  for (let i = 0; i < n; i++) {
    const a = e[i], b = e[i + 1], w = b - a, late = ((i + (sd % 3)) % n) / n, up = grow >= 1 ? 1 : clamp(grow * 1.55 - late * 0.55, 0.05, 1), drop = i === tall ? 0 : 3 + hash(sd + i * 11) * Math.min(13, H * 0.13), h = Math.max(4, H * up - drop * up), t = -h, sl = (hash(sd + i * 5) - 0.5) * 5, back = (i + (sd & 1)) % 2;
    const lost = hurt > 0.55 && hash(sd + i * 13) < hurt - 0.2 ? 7 + hash(sd + i) * 9 : 0, T = t + lost, body = back ? m.m2 : m.m; // a corner is gone
    fill(g, [[a, 1], [a, T + 2], [a + w * 0.34, T - sl * 0.3], [b - 0.6, T + 2.4 + Math.max(0, sl)], [b, 1]], body);
    quad(g, [b - w * 0.3, 1], [b - w * 0.3, T + 5], [b, T + 3 + Math.max(0, sl)], [b, 1], back ? m.sh : m.m2); // face turned from the light
    if (side) { if (i === (side > 0 ? 0 : n - 1)) { const q = side > 0 ? a : b; quad(g, [q, 0], [q, T + 1], [q + side * 3.4, T + 4], [q + side * 3.4, 0], m.lit); } } else quad(g, [a, T + 4.6 + hash(sd + i) * 2], [a, T + 1.6], [a + w * 0.34, T - sl * 0.3 - 0.4], [b - 0.8, T + 2.6 + Math.max(0, sl)], m.lit);
    if (h > 34) { // one thin bed of clay runs through the whole row, a step up or down at every joint
      const y = -H * 0.62 * up + (hash(sd + i * 17) - 0.5) * 5 + sl * 0.4, k = 3.6 + hash(sd + i * 19) * 1.6; quad(g, [a, y], [a, y - k], [b, y - k + 1.6], [b, y + 1.6], m.band); quad(g, [b - w * 0.3, y + 1], [b - w * 0.3, y - k + 1], [b, y - k + 1.6], [b, y + 1.6], m.band2);
    }
    for (let q = 0; q < (h > 60 ? 2 : h > 22 ? 1 : 0); q++) { // every column is two or three blocks high: a dark joint, a lit edge under it, a chip out of one corner
      const y = -h * (q ? 0.76 + hash(sd + i * 37) * 0.1 : 0.14 + hash(sd + i * 23) * 0.3), k = sl * 0.5; quad(g, [a, y + 3], [a, y], [b, y + k], [b, y + k + 3], back ? m.m : m.li); line(g, [[a, y], [b, y + k]], m.seam, 1.5); if (hash(sd + i * 43 + q) < 0.6) fill(g, [[b, y + k - 5], [b, y + k + 1], [b - w * 0.45, y + k * 0.6]], m.sh);
    }
    if (i) line(g, [[a, 1], [a, Math.max(T, t) + 3]], m.seam, 1.5);
    if (frost) { fill(g, [[a, T + 9], [a, T + 1], [a + w * 0.34, T - 1.4], [b, T + 2], [b, T + 6], [a + w * 0.7, T + 5], [a + w * 0.5, T + 11], [a + w * 0.3, T + 6]], R.frost[2]); quad(g, [a, T + 2], [a + w * 0.34, T - 1.4], [b, T + 2], [a + w * 0.4, T + 2], R.bone[5]); }
  }
  if (grow >= 1) { // the worse it is hurt, the more it is split
    const c = hurt > 0.8 ? 4 : hurt > 0.55 ? 3 : hurt > 0.3 ? 2 : hurt > 0.08 ? 1 : 0;
    for (let i = 0; i < c; i++) { let x = -W * 0.4 + hash(sd + i * 31) * W * 0.8, y = -H * (0.84 - i * 0.2); const p = [[x, y]]; for (let k = 0; k < 4; k++) { x = clamp(x + (hash(sd + i * 9 + k) - 0.5) * W * 0.7, -W * 0.46, W * 0.46); y += H * 0.07; p.push([x, y]); } line(g, p, m.crack, 1.6); quad(g, [p[1][0], p[1][1]], [p[2][0] + 3, p[2][1]], [p[2][0], p[2][1] + 3], [p[1][0] - 1, p[1][1] + 3], m.crack); }
  }
}
/** cobbles pushed up where rock meets ground */
function skirt(g, x, w, sd, m, n = 6) {
  for (let i = 0; i < n; i++) { const u = (i + 0.5) / n, k = x - w / 2 - 6 + u * (w + 12) + (hash(sd + i * 3) - 0.5) * 4, r = 2.4 + hash(sd + i * 29) * 2.4; if (hash(sd + i * 41) < 0.86) lump(g, k, -r * 0.7, r * 1.35, r, sd + i, 0, m); }
}
/** a hewn lump: the outline turns with rot, the light does not */
function lump(g, x, y, rx, ry, sd, rot, m, hurt = 0) {
  const big = rx > 14, n = big ? 10 : 7, a0 = (Math.round(rot / 15) * 15 * Math.PI) / 180, p = []; for (let i = 0; i < n; i++) { const a = a0 + ((i + (hash(sd + i * 3.7) - 0.5) * 0.7) / n) * TAU, k = 0.84 + hash(sd + i * 9.1) * 0.2; p.push([x + Math.cos(a) * rx * k, y + Math.sin(a) * ry * k]); }
  fill(g, p, m.m); const ax = x - rx * 0.2, ay = y - ry * 0.24, q = p.map((v, i) => { const k = 0.44 + hash(sd + i * 5.3) * 0.3; return [ax + (v[0] - ax) * k, ay + (v[1] - ay) * k]; });
  for (let i = 0; i < n; i++) { const v = p[i], w = p[(i + 1) % n], cx = (v[0] + w[0]) / 2 - x, cy = (v[1] + w[1]) / 2 - y, l = (-cx * 0.6) / rx - cy / ry, c = l > 0.72 ? m.lit : l > 0.2 ? m.li : l < -0.75 ? m.sh : l < -0.15 ? m.m2 : m.m; quad(g, v, w, q[(i + 1) % n], q[i], c); }
  if (!big) return; // the clay seam, slipped where the rock once split, and the split itself turn with the stone
  const c = Math.cos(a0), s = Math.sin(a0), at = (u, v) => [x + (u * c - v * s) * rx, y + (u * s + v * c) * ry]; quad(g, at(-0.8, 0.12), at(-0.82, -0.06), at(-0.1, -0.02), at(-0.08, 0.2), m.band); quad(g, at(-0.02, 0.34), at(0, 0.12), at(0.62, 0.16), at(0.58, 0.34), m.band2);
  line(g, [at(-0.34, -0.78), at(-0.1, -0.46), at(-0.2, -0.2), at(-0.02, 0.14), at(-0.1, 0.5)], m.sh, 1.5); if (hurt > 0.3) line(g, [at(0.5, -0.7), at(0.3, -0.3), at(0.5, 0), at(0.26, 0.5)], m.crack, 1.7); if (hurt > 0.6) line(g, [at(-0.8, 0.4), at(-0.3, 0.5), at(-0.1, 0.85)], m.crack, 1.7);
}
/** sparks leaving hot stone, one hand-made frame every four ticks */
function embers(g, x, y, w, h, t, sd) { const k = (t / 4) | 0; for (let i = 0; i < 4; i++) { const c = (k + i * 3) % 12, u = hash(sd + i * 7 + (((k + i * 3) / 12) | 0)); if (c > 8) continue; g.fillStyle = c < 3 ? R.fire[5] : c < 6 ? R.fire[4] : R.fire[3]; const r = c < 5 ? 2.6 : 1.8; g.fillRect(x + (u - 0.5) * w * 1.1 + (c % 2) * 2, y - h * u * 0.6 - c * 5, r, r); } }
/** a bolt running down into the ground through stone */
function grounded(g, o, t) { const k = (t / 2) | 0, x = o.x, w = o.w / 2 + 6; if (o.d.zap > 14) bolt(g, x + (hash(k) - 0.5) * o.w, o.y - o.h / 2, x + (hash(k + 5) - 0.5) * o.w, 0, k, 2, R.volt[0], 1); for (const s of [-1, 1]) bolt(g, x + s * w * 0.6, -2, x + s * (w + 14 + hash(k + s) * 16), -2 - hash(k * 3 + s) * 7, k + s, 1.5, R.volt[0], 0); }
const shake = (o, t) => (o.d.jolt > 0 ? (((t / 2) | 0) % 2 ? 1.6 : -1.6) : 0);
/** everything a standing rock shares: colour of its state, tremble, crumbs, sparks */
function standing(g, o, t, W, H) {
  const d = o.d, m = matOf(d), top = d.H || H, grow = d.s === 'rise' ? clamp(o.h / top, 0, 1) : 1, foot = o.y + o.h / 2, lean = Math.tan(clamp(d.lean || 0, -25, 25) * 0.4 * D2R); // the hit box is upright, so the tilt stays a hint
  g.save(); g.translate(o.x + shake(o, t), foot); g.transform(1, 0, -lean, 1, 0, 0); columns(g, W, d.s === 'rise' ? top : o.h, d.sd || o.id, m, { grow, hurt: hurtOf(o), frost: d.frost > 0 && !d.m }); g.restore();
  if (foot > -2) skirt(g, o.x, W, d.sd || o.id, d.m ? m : d.hot > 0 ? MAT.hot : MAT.stone, W > 34 ? 8 : 6); if (d.hot > 0) embers(g, o.x, o.y, o.w, o.h, t, o.id); if (d.zap > 0) grounded(g, o, t);
  if (d.wet > 40 && !d.m) for (let i = 0; i < 3; i++) { const u = (((t / 6) | 0) + i * 5) % 14; g.fillStyle = i ? R.sea[3] : R.sea[4]; g.fillRect(o.x - W * 0.36 + i * W * 0.34, foot - o.h * 0.8 + (u / 14) * o.h * 0.75, 1.6, 5); }
}

// ───────────────────────── objects ─────────────────────────
const objects = {
  e_slab(g, o, t) {
    const d = o.d; if (d.s !== 'fall') { if (d.s === 'home' || d.s === 'call') return flying(g, o, t); return standing(g, o, t, o.w, o.h); }
    g.save(); g.translate(d.bx + (d.wait > 0 && ((t / 3) | 0) % 2 ? d.dir : 0), 0); g.rotate((d.dir * Math.round(d.a / 3) * 3 * Math.PI) / 180); g.translate((-d.dir * d.T) / 2, 0); columns(g, d.T, d.H, d.sd || o.id, matOf(d), { hurt: hurtOf(o), side: d.a > 50 ? d.dir : 0 }); g.restore();
    if (d.hot > 0) embers(g, o.x, o.y, o.w, o.h, t, o.id);
  },
  e_pillar(g, o, t) { if (o.d.s === 'home' || o.d.s === 'call') return flying(g, o, t); return standing(g, o, t, o.w, o.h); },
  e_plate(g, o, t) {
    const d = o.d, m = matOf(d), dir = d.dir || 1; if (d.s === 'home' || d.s === 'call') return flying(g, o, t); const x = o.x + shake(o, t), b = o.y + o.h / 2;
    g.save(); g.translate(x - (dir * o.w) / 2, b); g.rotate((dir * Math.PI) / 2); g.translate((-dir * o.h) / 2, 0); columns(g, o.h, o.w, d.sd || o.id, m, { hurt: hurtOf(o), side: dir }); g.restore();
    if (d.frost > 0 && !d.m) { g.fillStyle = R.frost[2]; g.fillRect(x - o.w / 2 + 3, b - o.h - 1, o.w - 10, 4); g.fillStyle = R.bone[5]; g.fillRect(x - o.w / 2 + 5, b - o.h - 1, o.w - 20, 1.6); }
    if (b > -2) skirt(g, x, o.w, o.id, d.m ? m : MAT.stone, 9); if (d.hot > 0) embers(g, x, o.y, o.w, 40, t, o.id); if (d.zap > 0) grounded(g, o, t);
  },
  e_boulder(g, o, t) {
    const d = o.d; if (d.s === 'boom') return pile(g, o); const m = matOf(d), r = (d.z === 2 ? 62 : 44) / 2 + 1; if ((d.s === 'rest' || d.s === 'roll') && o.y + r > -3) skirt(g, o.x, r * 1.5, o.id, d.m ? m : MAT.stone, 5);
    lump(g, o.x + shake(o, t), o.y, r, r * 0.97, d.sd || o.id, d.r || 0, m, hurtOf(o)); if (d.frost > 0 && !d.m) fill(g, [[o.x - r * 0.7, o.y - r * 0.6], [o.x - r * 0.2, o.y - r * 0.98], [o.x + r * 0.5, o.y - r * 0.8], [o.x + r * 0.2, o.y - r * 0.55], [o.x - r * 0.3, o.y - r * 0.3]], R.frost[2]);
    if (d.hot > 0) embers(g, o.x, o.y - r * 0.4, r * 2, r * 2, t, o.id); if (d.zap > 0) grounded(g, o, t);
  },
  // a heap at first, then crumbs scattered along the floor
  e_rubble(g, o) {
    const m = o.d.hot > 0 ? MAT.hot : MAT.stone, late = o.t > 420, sd = o.id, n = late ? 5 : 8;
    for (let i = 0; i < n; i++) { const u = (i + 0.5) / n - 0.5, spread = late ? 62 : 44, r = (late ? 2 : 3.2) + hash(sd + i * 3) * (late ? 2 : 3.4), low = late ? 0 : (0.5 - Math.abs(u)) * 9 * (i % 2); lump(g, o.x + u * spread, -r - low, r * 1.25, r, sd + i, i * 40, i % 3 === 1 && !o.d.hot ? { ...m, m: m.band, m2: m.band2 } : m); }
    if (o.d.hot > 0) embers(g, o.x, -6, 40, 20, o.t, sd);
  },
  e_shard(g, o) {
    const d = o.d, m = d.m ? MAT.ice : d.hot ? MAT.hot : MAT.stone, r = d.big ? 11 : d.weak ? 6 : 9.5; trail(g, o, m); if (d.big) { lump(g, o.x, o.y, r, r, o.id, d.r, m); return; }
    const l = Math.sqrt(o.vx * o.vx + o.vy * o.vy) || 1, c = o.vx / l, s = o.vy / l, k = c < 0 ? -1 : 1, at = (u, v) => [o.x + (u * c - v * k * s) * r, o.y + (u * s + v * k * c) * r]; // v points down on the page
    fill(g, [at(1.3, 0), at(0.1, -0.62), at(-0.95, -0.3), at(-0.7, 0.5), at(0.2, 0.55)], m.m); fill(g, [at(1.3, 0), at(0.1, -0.62), at(-0.95, -0.3), at(-0.1, -0.05)], m.lit); fill(g, [at(0.9, 0.12), at(-0.1, 0.12), at(-0.7, 0.5), at(0.2, 0.55)], m.m2);
  },
  // the floor itself stands up for a moment, column by column
  e_wave(g, o, t) {
    const dir = sg(o.vx), k = (t / 2) | 0; for (let i = 4; i >= 0; i--) { const x = o.x - dir * (i * 12 - 10), h = [17, 25, 16, 9, 4][i] + hash(k + i) * 4, w = 6; fill(g, [[x - w, 1], [x - w + 1, -h + 3], [x + dir * 3, -h - 2], [x + w, -h + 4], [x + w, 1]], i % 2 ? R.stone[3] : R.stone[2]); quad(g, [x - w + 1, -h + 6], [x - w + 1, -h + 3], [x + dir * 3, -h - 2], [x + w, -h + 4], i < 3 ? R.stone[5] : R.stone[4]); quad(g, [x + w - 3, 1], [x + w - 3, -h + 6], [x + w, -h + 5], [x + w, 1], R.stone[1]); }
    for (let i = 0; i < 4; i++) chip(g, o.x - dir * (hash(k + i * 5) * 46 - 16), -18 - hash(k * 3 + i) * 20, 1.8, MAT.stone);
  },
  e_mound(g, o, t) {
    const k = (t / 3) | 0, x = o.x; fill(g, [[x - 38, 1], [x - 26, -6], [x - 14, -14 - hash(k) * 3], [x + 4, -18 - hash(k + 1) * 3], [x + 18, -12], [x + 30, -5], [x + 40, 1]], R.clay[2]); fill(g, [[x - 26, -6], [x - 14, -14 - hash(k) * 3], [x + 4, -18 - hash(k + 1) * 3], [x + 8, -13], [x - 8, -10], [x - 18, -4]], R.clay[4]); fill(g, [[x + 6, 1], [x + 12, -10], [x + 18, -12], [x + 30, -5], [x + 40, 1]], R.clay[1]);
    line(g, [[x - 6, -16], [x - 2, -10], [x - 8, -5], [x - 3, 0]], R.clay[0], 1.8); line(g, [[x + 10, -14], [x + 14, -7], [x + 10, -2]], R.clay[0], 1.8); for (let i = 0; i < 4; i++) chip(g, x - 28 + i * 18 + hash(k + i) * 6, -14 - hash(k + i * 3) * 14, 2, MAT.stone);
  },
  e_tread(g, o, t) {
    const d = o.d, m = MAT.stone, x = o.x + shake(o, t), h = o.h; for (let i = 0; i < 4; i++) { const a = x - 20 + i * 10, y = -h + (hash(o.id * 3 + i) - 0.3) * 3.4, c = (i + d.n) % 2; quad(g, [a, 1], [a, y], [a + 10.4, y + 0.8], [a + 10.4, 1], c ? m.m2 : m.m); quad(g, [a + 7, 1], [a + 7, y + 4], [a + 10.4, y + 2], [a + 10.4, 1], c ? m.sh : m.m2); if (h > 26) quad(g, [a, y + 20], [a, y + 14 - c * 3], [a + 10.4, y + 15 - c * 3], [a + 10.4, y + 21], m.band); quad(g, [a, y + 4.4], [a, y], [a + 10.4, y + 0.8], [a + 10.4, y + 4], m.lit); line(g, [[a, 1], [a, y + 4]], m.seam, 1.4); }
    if (hash(o.id) < 0.6) { g.fillStyle = R.leaf[3]; g.fillRect(x - 12, -h - 3, 1.6, 4); g.fillRect(x - 9, -h - 5, 1.6, 6); g.fillStyle = R.leaf[2]; g.fillRect(x - 6, -h - 3, 1.6, 4); } if (d.zap > 0) grounded(g, o, t); if (o.hp < 40) line(g, [[x - 6, -h + 6], [x + 2, -h * 0.6], [x - 4, -h * 0.3]], m.crack, 1.7);
  },
  e_hill(g, o, t) {
    const d = o.d, W = o.w + 22; g.save(); g.translate(o.x + shake(o, t) - d.dir * 11, 0); columns(g, W, 176, o.id * 7 + 1, MAT.stone, { wide: 17, grow: d.s === 'rise' ? clamp(o.h / 170, 0, 1) : 1 });
    if (o.h > 150) { const y = -168; for (let i = 0; i < 9; i++) { const x = -W / 2 + 4 + i * (W / 9), k = hash(o.id + i * 3) * 8; fill(g, [[x - 6, y + 12 + k], [x - 7, y + 2], [x, y - 5 - k * 0.6], [x + 7, y + 1], [x + 6, y + 10 + k]], i % 2 ? R.leaf[2] : R.leaf[1]); g.fillStyle = R.leaf[3]; g.fillRect(x - 4, y - 1 - k * 0.4, 6, 2); } }
    g.restore(); skirt(g, o.x, W, o.id, MAT.stone, 10);
  },
};
/** rock torn loose and on its way: it turns, and drops crumbs */
function flying(g, o, t) {
  const d = o.d, m = matOf(d); if (d.s === 'call' && d.wait > 0) return standing(g, { ...o, d: { ...d, jolt: 8, s: 'rest' } }, t, o.w, o.h);
  trail(g, o, m); g.save(); g.translate(o.x, o.y); g.rotate(d.s === 'call' ? (Math.round((d.r || 0) / 20) * 20 * Math.PI) / 180 : clamp(o.vy * 0.05, -0.5, 0.5));
  if (o.w > o.h) { g.rotate(Math.PI / 2); g.translate(0, o.w / 2); columns(g, o.h, o.w, d.sd || o.id, m, { hurt: hurtOf(o), side: 1 }); } else { g.translate(0, o.h / 2); columns(g, o.w, o.h, d.sd || o.id, m, { hurt: hurtOf(o) }); } g.restore();
}
/** square chips left behind by something moving fast */
function trail(g, o, m) { const f = (o.t / 2) | 0; for (let i = 1; i < 5; i++) { const a = i * 1.7 + (f % 2) * 0.8, r = (o.w > 30 ? 3.4 : 2.2) * (1 - i * 0.16); chip(g, o.x - o.vx * a + (hash(o.id + i * 3 + f) - 0.5) * o.w * 0.5, Math.min(-r, o.y - o.vy * a + a * a * 0.35 + (hash(o.id + i * 7 + f) - 0.5) * o.h * 0.4), r, m); } }
/** Roll Call lands: many lumps in one place, bursting */
function pile(g, o) { const m = matOf(o.d), k = o.d.n; for (let i = 0; i < 8; i++) { const a = (i / 8) * TAU, r = 14 + k * 13 + hash(o.id + i) * 10; lump(g, o.x + Math.cos(a) * r, o.y + Math.sin(a) * r, 15 - k * 2, 14 - k * 2, o.id + i, i * 50 + k * 30, m); } lump(g, o.x, o.y, 24 - k * 4, 23 - k * 4, o.id, k * 20, m); }

// ───────────────────────── Dolmen himself ─────────────────────────
/** a point on the trunk: u 0 at the hip, 1 at the neck; w forward of the spine in px */
function trunkAt(J) {
  const { hip: H, belly: M, neck: N, face: F } = J, U = 0.42; let ax = M.x - H.x, ay = M.y - H.y, bx = N.x - M.x, by = N.y - M.y; const la = Math.sqrt(ax * ax + ay * ay) || 1, lb = Math.sqrt(bx * bx + by * by) || 1; ax /= la; ay /= la; bx /= lb; by /= lb;
  return (u, w) => { const k = clamp((u - 0.15) / 0.5, 0, 1), dx = ax + (bx - ax) * k, dy = ay + (by - ay) * k, v = u / U, x = u < U ? H.x + (M.x - H.x) * v : M.x + (N.x - M.x) * ((u - U) / (1 - U)), y = u < U ? H.y + (M.y - H.y) * v : M.y + (N.y - M.y) * ((u - U) / (1 - U)); return [x - dy * w * F, y + dx * w * F]; };
}
/** cloth wound round a forearm: three turns, their edges slanting; plate = a slab of rock strapped over it */
function wraps(g, el, ha, lw, col, edge, plate) {
  const dx = ha.x - el.x, dy = ha.y - el.y, l = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / l, uy = dy / l, r = lw * 0.53, at = (u, v) => [el.x + dx * u - uy * v * r, el.y + dy * u + ux * v * r];
  fill(g, [at(-0.02, -0.98), at(0.45, -1.1), at(0.97, -0.72), at(1, 0.72), at(0.45, 1.1), at(-0.02, 0.98)], col); for (const u of [0.2, 0.47, 0.74]) line(g, [at(u - 0.07, -1.02), at(u + 0.09, 1)], edge, 1.4);
  if (plate) { fill(g, [at(-0.12, -1.35), at(0.4, -1.75), at(0.9, -1.3), at(0.94, 0.5), at(0.42, 0.9), at(-0.12, 0.6)], R.stone[3]); fill(g, [at(-0.12, -1.35), at(0.4, -1.75), at(0.9, -1.3), at(0.86, -0.7), at(0.4, -1), at(-0.08, -0.7)], R.stone[5]); line(g, [at(0.42, -1.7), at(0.46, 0.9)], R.stone[1], 1.5); line(g, [at(0.1, 0), at(0.24, 0.5)], R.stone[1], 1.4); }
}
function arms(J, y0) { // both hands under the boulder he carries, which rides 98 above his feet however low he sinks
  const s = J.s, F = J.face; for (const [sh, el, ha, k] of [[J.shA, J.elA, J.haA, 1], [J.shB, J.elB, J.haB, -1]]) { const top = clamp(y0 - 92, sh.y - 42 * s, sh.y - 22 * s), x = sh.x + F * k * 8 * s, y = sh.y + (top - sh.y) * 0.44; el[0] = el.x = x; el[1] = el.y = y; ha[0] = ha.x = sh.x + F * k * 6 * s; ha[1] = ha.y = top; } J.gA = J.gB = 'palm';
}
const OWNARMS = { e_bowl: 1, e_timber: 1, e_quarry: 1, e_freight: 1, e_palm: 1, e_answer_toss: 1, e_road: 1, e_rollcall: 1 };
const PLATED = (f, n) => !!(f && f.res && (f.res.plates >= n || (f.m === 'e_shrug' && f.t < 7 && f.res.shrug >= n)));

/** runs before the body is painted: hides what is under the floor, and puts his arms up while he carries */
function back(g, J, f, t, L) {
  if (f && f.m === 'e_road' && f.st === 'move' && f.res && f.t > 4 && (f.res.under || f.t < (f.res.out || 0) + 10)) { g.restore(); g.beginPath(); g.rect(J.hip.x - 300, (f.y || 0) - 420, 600, J.hip.y > (f.y || 0) + 30 ? 0.01 : 419.4); g.clip(); g.save(); } // the clip has to outlive this call, so it goes into the outer state
  if (f && f.res && f.res.hold && !(f.st === 'move' && OWNARMS[f.m]) && f.st !== 'hit' && f.st !== 'down') arms(J, f.y || 0);
  const a = trunkAt(J)(0.1, -J.w.torso * 0.5), p = L('string', { at: a, n: 4, len: 6 * J.s, wind: 0.5, grav: 0.4, dir: [-J.face * 0.6, 0.8] }); line(g, p, APRON2, 2.6); // the apron string behind him
}
/** shaved to the skin: a big ear, a heavy brow, light on the crown, and a short dark beard along the jaw */
function skull(g, at) {
  fill(g, [at(-0.2, -0.16), at(0.02, -0.2), at(0.06, 0.12), at(-0.06, 0.4), at(-0.24, 0.3)], R.skinC[2]);
  fill(g, [at(-0.12, 0.42), at(0.2, 0.52), at(0.44, 0.74), at(0.86, 0.66), at(0.9, 0.96), at(0.5, 1.16), at(-0.02, 0.92), at(-0.26, 0.6)], R.char[1]);
}
/** everything worn on the trunk goes on right after the head, so that the near arm still passes in front of it */
function trunk(g, J, f, t, L) {
  const s = J.s, T = J.w.torso, at = trunkAt(J), F = J.face, lw = J.w.limb, broad = clamp(Math.hypot(J.shA.x - J.shB.x, J.shA.y - J.shB.y) / (12.8 * s), 0, 1), wide = T * (0.44 + 0.16 * broad);
  wraps(g, J.elA, J.haA, lw, R.bone[3], R.bone[1], PLATED(f, 2));
  // charcoal undershirt, cut wide at the arms
  fill(g, [at(1.04, T * 0.2), at(0.93, wide * 0.8), at(0.7, wide), at(0.4, T * 0.49), at(0, T * 0.5), at(0, -T * 0.52), at(0.4, -T * 0.46), at(0.7, -wide * 0.98), at(0.93, -wide * 0.86), at(1.04, -T * 0.2)], UNDER);
  // apron bib: a broad ochre plane over the front, a strap over the shoulder, a line of pale stitches inside the edge
  const e = 0.16 + 0.1 * broad; fill(g, [at(0.9, wide * 0.74), at(0.9, -T * e * 0.6), at(0.62, -T * e), at(0.02, -T * (e + 0.08)), at(0.02, T * 0.52), at(0.4, T * 0.51), at(0.68, wide * 1.02)], APRON);
  quad(g, at(0.9, -T * e * 0.6), at(0.9, -T * e * 0.6 + 4.5 * s), at(1.05, -T * 0.16), at(1.03, -T * 0.34), APRON2); line(g, [at(0.86, -T * e * 0.6), at(0.62, -T * e), at(0.1, -T * (e + 0.08))], R.clay[1], 1.5);
  for (let i = 0; i < 4; i++) { const u = 0.28 + i * 0.16; line(g, [at(u, -T * e + 3.6 * s), at(u + 0.07, -T * e + 3.6 * s)], THREAD, 1.4); } for (let i = 0; i < 3; i++) line(g, [at(0.82, i * 4.4 * s), at(0.82, (i * 4.4 + 2.4) * s)], THREAD, 1.4);
  if (PLATED(f, 3)) { fill(g, [at(0.95, wide * 0.9), at(0.95, -T * 0.16), at(0.6, -T * 0.24), at(0.34, 0), at(0.36, T * 0.52), at(0.7, wide * 1.12)], R.stone[3]); fill(g, [at(0.95, wide * 0.9), at(0.95, -T * 0.16), at(0.84, -T * 0.14), at(0.82, wide)], R.stone[5]); line(g, [at(0.9, T * 0.12), at(0.62, T * 0.2), at(0.4, T * 0.1)], R.stone[1], 1.5); }
  // skirt of the apron: one heavy sheet from the belt to the knee, a darker side panel, a turned hem with stitches above it
  const hipF = at(0.03, T * 0.52), hipB = at(0.03, -T * 0.53), drop = (n, q, k) => L(n, { at: q, n: 4, len: 7.4 * s, wind: 0.3, grav: 0.55, damp: 0.78, stiff: 0.35, dir: [F * k, 1] })[3], a = drop('apF', hipF, 0.3), z = drop('apB', hipB, -0.3), kf = mid(J.hip, J.knA, 0.5), kb = mid(J.hip, J.knB, 0.4);
  const fr = [a.x * 0.5 + (kf[0] + F * 4 * s) * 0.5, a.y * 0.8 + (kf[1] + 14 * s) * 0.2], bk = [z.x * 0.6 + kb[0] * 0.4, z.y * 0.8 + (kb[1] + 14 * s) * 0.2], on = (p, q, u, up = 0) => [p[0] + (q[0] - p[0]) * u, p[1] + (q[1] - p[1]) * u - up * s], split = at(0.02, -T * 0.2), cut = on(bk, fr, 0.3), sag = on(bk, fr, 0.68, -2);
  fill(g, [split, hipB, bk, cut], APRON2); fill(g, [hipF, split, cut, sag, fr], APRON); fill(g, [cut, sag, fr, on(bk, fr, 0.985, 4), on(bk, fr, 0.68, 2.4), on(bk, fr, 0.3, 4)], APRON2); line(g, [split, cut], R.clay[1], 1.6);
  for (let i = 0; i < 4; i++) line(g, [on(bk, fr, 0.38 + i * 0.16, 6), on(bk, fr, 0.45 + i * 0.16, 6)], THREAD, 1.4);
  // rope belt: thick, twisted, knotted at the front, one frayed end hanging
  const y1 = 0.2; fill(g, [at(y1, T * 0.55), at(y1 + 0.015, 0), at(y1, -T * 0.55), at(0.1, -T * 0.62), at(0, -T * 0.55), at(-0.015, 0), at(0, T * 0.55), at(0.1, T * 0.62)], ROPE); for (let i = 0; i < 6; i++) { const w = -T * 0.5 + (i * T) / 5.2; line(g, [at(0.01, w - 1.4 * s), at(y1 - 0.01, w + 2.2 * s)], ROPE2, 1.5); }
  const k = at(0.06, T * 0.28), p = L('rope', { at: k, n: 4, len: 4.8 * s, wind: 0.5, grav: 0.5, dir: [F * 0.2, 1] }), y = p[3]; line(g, p, ROPE2, 3.6); line(g, p, ROPE, 1.8); g.fillStyle = ROPE; g.fillRect(y.x - 1.9 * s, y.y - 1, 3.8 * s, 3.4 * s); g.fillRect(k[0] - 3.6 * s, k[1] - 3.4 * s, 7.2 * s, 6.8 * s); line(g, [[k[0] - 2.6 * s, k[1] + 1.8 * s], [k[0] + 2.6 * s, k[1] - 2.2 * s]], ROPE2, 1.5);
}
/** over the near arm: the other wrapping, its loose end, and plates of rock */
function garment(g, J, f, t, L) {
  const lw = J.w.limb, s = J.s, on = PLATED(f, 1); wraps(g, J.elB, J.haB, lw, WRAP, WRAP2, on);
  if (on) { const a = J.shB, r = lw * 0.8; fill(g, [[a.x - r, a.y + r * 0.6], [a.x - r * 0.9, a.y - r * 0.6], [a.x, a.y - r * 1.15], [a.x + r, a.y - r * 0.4], [a.x + r * 0.9, a.y + r * 0.7]], R.stone[3]); fill(g, [[a.x - r * 0.9, a.y - r * 0.6], [a.x, a.y - r * 1.15], [a.x + r, a.y - r * 0.4], [a.x, a.y - r * 0.3]], R.stone[5]); }
  const p = L('wrapB', { at: mid(J.elB, J.haB, 0.12), n: 4, len: 4.4 * s, wind: 0.9, grav: 0.3 }); line(g, p, WRAP2, 3.2); line(g, p.slice(0, 3), WRAP, 1.6);
}

// ───────────────────────── events ─────────────────────────
const DUST = [R.stone[4], R.stone[5], R.bone[3]], CH = [R.stone[3], R.stone[4], R.stone[5], R.stone[4], R.stone[2], R.clay[2]], CHH = [R.fire[2], R.fire[3], R.fire[4]], CHI = [R.frost[1], R.frost[2], R.bone[5]], SOIL = [R.clay[2], R.clay[1], R.stone[2]];
const dust = (fx, x, y, n, dir = 90, speed = 2, spread = 120, size = 8) => fx.burst('dust', x, y, { n, dir, speed, spread, size, color: DUST, life: 26 });
const chips = (fx, x, y, n, o = {}) => fx.burst('chips', x, y, { n, dir: 90, spread: 120, speed: 5, size: 4, color: o.m ? CHI : o.hot ? CHH : CH, grav: 0.42, life: 46, ...o });
/** the crumbs that stay lying about */
const crumbs = (fx, x, n, o = {}) => fx.crumbs(x, 56 + n * 5, n * 2, o.color || (o.m ? CHI : CH), 3);
const across = (fx, x, w, fn, n = 4) => { for (let i = 0; i < n; i++) fn(x - w / 2 + (w * (i + 0.5)) / n, i); };
const EV = {
  e_crack(e, fx) { fx.decal(e.x, 'crack', { w: e.w + 14, life: 200 }); across(fx, e.x, e.w, (x) => fx.burst('dust', x, -1, { n: 1, dir: 90, speed: 1.6, spread: 40, size: 5, color: DUST, life: 18 }), Math.max(2, Math.round(e.w / 36))); },
  e_run(e, fx) { fx.burst('chips', e.x, -2, { n: 3, dir: 90, spread: 70, speed: 4, size: 3.4, color: CH }); dust(fx, e.x, -2, 2, 90, 2.2, 60, 7); },
  e_rise(e, fx) { fx.decal(e.x, 'crack', { w: e.w + 40, life: 420 }); for (const d of [0, 180]) dust(fx, e.x + (d ? -1 : 1) * e.w * 0.5, -3, 5, d ? 160 : 20, 4, 44, 9); chips(fx, e.x, -8, 9, { spread: 90, speed: 7.5, size: 4.4 }); crumbs(fx, e.x, 5); fx.shake(e.h > 90 ? 0.26 : 0.18); fx.kick(0, -5); },
  e_uproot(e, fx) { fx.decal(e.x, 'dent', { w: e.w + 26, life: 360 }); dust(fx, e.x, Math.min(-2, e.y + e.h / 2), 7, 90, 3, 150, 8); chips(fx, e.x, Math.min(-4, e.y + e.h / 2 - 4), 6, { speed: 5.4, color: SOIL }); fx.shake(0.12); },
  e_shed(e, fx) { chips(fx, e.x - sg(e.vx) * e.w * 0.3, e.y, e.w > 50 ? 2 : 1, { dir: 90, spread: 200, speed: 1.8, size: 3.2, vx: e.vx * 0.35, vy: e.vy * 0.2 - 0.6, life: 150, hot: e.hot, m: e.m, back: 1 }); if (e.y > -36) dust(fx, e.x - sg(e.vx) * e.w * 0.4, -3, 1, 90, 1.2, 80, 6); },
  e_break(e, fx) {
    const big = e.w * e.h > 3000, n = big ? 12 : 8; for (let i = 0; i < 3; i++) chips(fx, e.x + (hash(i + e.x) - 0.5) * e.w * 0.6, e.y + (i - 1) * e.h * 0.3, Math.round(n / 3) + 1, { spread: 200, speed: 5.2, size: big ? 6 : 4.6, hot: e.hot, m: e.m });
    dust(fx, e.x, e.y + e.h * 0.3, 3, 90, 2.4, 260, big ? 10 : 8); dust(fx, e.x, -4, 4, 90, 3, 170, 8); if (e.m) fx.burst('splash', e.x, e.y, { n: 8, spread: 200, speed: 4 }); fx.shake(big ? 0.24 : 0.15);
  },
  e_burst(e, fx) {
    const hot = e.hot, m = e.m, R1 = R.bone[5]; fx.burst('spark', e.x, e.y, { n: 8, dir: e.dir > 0 ? 0 : e.dir < 0 ? 180 : 90, spread: e.dir ? 80 : 360, speed: 11, size: 2.6, color: [R1, R.clay[5]] }); chips(fx, e.x, e.y, 10 + e.n, { dir: e.dir > 0 ? 8 : e.dir < 0 ? 172 : 90, spread: e.dir ? 70 : 360, speed: 9.5, size: 4.8, hot, m }); fx.ring(e.x, e.y, { r0: 10, r1: 62, life: 9, color: R1, w: 5 });
    dust(fx, e.x + (e.dir || 0) * 16, e.y + 10, 4, e.dir > 0 ? 20 : 160, 3, 120, 8); fx.shake(0.32); fx.kick(-(e.dir || 0) * 7, 0);
  },
  e_blast(e, fx) { fx.burst('steam', e.x, e.y, { n: 16, spread: 360, speed: 6, size: 15, color: [R.bone[5], R.bone[4], R.sky[3]], life: 44 }); chips(fx, e.x, e.y, 16, { spread: 360, speed: 10, size: 5, hot: 1 }); fx.ring(e.x, e.y, { r0: 20, r1: 130, life: 13, color: R.bone[5], w: 7 }); fx.ring(e.x, 0, { r0: 20, r1: 150, life: 16, color: R.sky[3], w: 5, flat: 0.8 }); fx.flash(e.x, e.y, 90, R.fire[5], 4); fx.shake(0.55); },
  e_thud(e, fx) { const v = e.v; for (const d of [0, 180]) dust(fx, e.x + (d ? -1 : 1) * e.w * 0.45, e.y - 3, Math.round(2 + v * 4), d ? 168 : 12, 2 + v * 2.6, 36, 6 + v * 4); if (v > 0.65) { crumbs(fx, e.x, Math.round(v * 4), { m: e.m }); if (e.y > -4) fx.decal(e.x, 'dent', { w: e.w + 20 * v, life: 300 }); } fx.shake(0.1 + v * 0.2); fx.kick(0, v * 6); },
  e_palm(e, fx) { fx.ring(e.x, e.y, { r0: 6, r1: e.rock ? 40 : 26, life: 8, color: e.rock ? R.clay[5] : R.bone[5], w: 4.5 }); fx.burst('spark', e.x, e.y, { n: e.rock ? 8 : 4, dir: e.dir > 0 ? 0 : 180, spread: 90, speed: 7, size: 2.4, color: [R.bone[5], R.clay[5]] }); dust(fx, e.x - e.dir * 70, -2, 3, e.dir > 0 ? 170 : 10, 2.6, 40, 7); fx.kick(e.dir * 4, 0); },
  e_throw(e, fx) { dust(fx, e.x, e.y, e.z ? 5 : 2, 90, 2, 300, e.z ? 9 : 6); chips(fx, e.x, e.y, e.z ? 6 : 2, { spread: 300, speed: 3 }); if (e.z) fx.shake(0.12); },
  e_spray(e, fx) { fx.burst('chips', e.x, -4, { n: 12, dir: e.dir > 0 ? 14 : 166, spread: 34, speed: 9, size: 2.8, color: [...SOIL, R.stone[4]], life: 26 }); dust(fx, e.x, -4, 5, e.dir > 0 ? 12 : 168, 6, 34, 7); },
  e_stomp(e, fx) { fx.ring(e.x, e.y, { r0: 8, r1: 74, life: 12, color: R.bone[4], w: 5, flat: 0.78 }); for (const d of [0, 180]) dust(fx, e.x, e.y - 3, 5, d ? 165 : 15, 4.4, 40, 9); chips(fx, e.x, e.y - 4, 8, { speed: 5.6 }); if (e.y > -4) fx.decal(e.x, 'crack', { w: 74, life: 480 }); fx.shake(0.34); fx.kick(0, 9); },
  e_glass(e, fx) { fx.burst('shard', e.x, -3, { n: 5, dir: 90, spread: 90, speed: 6, size: 5 }); },
  e_wrap(e, fx) { chips(fx, e.x, -6, 5 + e.n * 3, { dir: 90, spread: 70, speed: 8, size: 3.6, grav: 0.2, life: 18 }); fx.ring(e.x, e.y, { r0: 50, r1: 16, life: 9, color: R.stone[5], w: 4 }); dust(fx, e.x, -3, 4, 90, 2, 170, 8); fx.shake(0.1); },
  e_shrug(e, fx) { const f = e.front; chips(fx, e.x, e.y, 14 + e.n * 4, { dir: 90, spread: f ? 80 : 360, speed: 11, size: 5 }); fx.ring(e.x, e.y, { r0: 14, r1: f ? 70 : 104, life: 11, color: R.bone[5], w: 7 }); dust(fx, e.x, -4, 6, 90, 4, 170, 11); crumbs(fx, e.x, 6); fx.shake(0.3 + e.n * 0.07); },
  e_plate(e, fx) { chips(fx, e.x, e.y, 7, { spread: 300, speed: 5, size: 4 }); crumbs(fx, e.x, 2); },
  e_dive(e, fx) { fx.decal(e.x, 'dent', { w: 74, life: 400 }); chips(fx, e.x, -4, 12, { spread: 110, speed: 6, color: SOIL }); dust(fx, e.x, -4, 8, 90, 3, 170, 10); fx.shake(0.18); },
  e_dig(e, fx) { fx.burst('chips', e.x - e.dir * 20, -6, { n: 2, dir: e.dir > 0 ? 130 : 50, spread: 50, speed: 3.6, size: 3.2, color: SOIL, life: 60 }); fx.decal(e.x, 'crack', { w: 30, life: 120 }); },
  e_emerge(e, fx) { fx.decal(e.x, 'crack', { w: 80, life: 420 }); chips(fx, e.x, -6, e.up ? 16 : 8, { spread: 80, speed: e.up ? 10 : 5, color: SOIL, size: 4.6 }); dust(fx, e.x, -4, 7, 90, e.up ? 5 : 2.6, 120, 10); crumbs(fx, e.x, 5, { color: SOIL }); fx.shake(e.up ? 0.3 : 0.12); },
  e_sand(e, fx) { across(fx, e.x, e.w, (x) => { dust(fx, x, -3, 3, 90, 1.8, 140, 9); fx.burst('chips', x, -3, { n: 3, dir: 90, spread: 100, speed: 3, size: 2, color: [R.clay[4], R.clay[5]], life: 26 }); }, Math.max(3, Math.round(e.w / 40))); fx.shake(0.12); },
  e_sink(e, fx) { dust(fx, e.x, -2, 6, 90, 1.4, 170, 7); },
  e_plant(e, fx) { fx.decal(e.x, 'crack', { w: 96, life: 520 }); for (const d of [0, 180]) dust(fx, e.x, e.y - 4, 6, d ? 160 : 20, 5, 44, 11); chips(fx, e.x, e.y - 6, 12, { speed: 7, color: SOIL, size: 4.4 }); crumbs(fx, e.x, 5); fx.shake(0.45); fx.kick(0, 12); },
  e_still(e, fx) { fx.ring(e.x, e.y, { r0: 90, r1: 24, life: 16, color: R.clay[4], w: 4, flat: 0.8 }); dust(fx, e.x, -2, 3, 90, 1, 170, 6); },
  e_answer(e, fx) { fx.ring(e.x, e.y, { r0: 14, r1: Math.min(150, e.r), life: 10, color: R.clay[5], w: 6, flat: 0.8 }); fx.flash(e.x, e.y - 60, 40, R.clay[5], 3); dust(fx, e.x, -3, 6, 90, 3, 170, 9); fx.shake(0.22); },
  e_heave(e, fx) { across(fx, e.x, e.w, (x, i) => { chips(fx, x, -8, 4, { speed: 8, spread: 70, size: 5 }); dust(fx, x, -4, 3, 90, 3.4, 120, 12); if (i % 2) crumbs(fx, x, 2); }, 8); for (const k of [-150, 150]) fx.decal(e.x + k, 'crack', { w: 90, life: 600 }); fx.shake(0.75); fx.kick(e.dir * -4, -12); },
  e_rollcall(e, fx) { fx.ring(e.x, e.y, { r0: 130, r1: 20, life: 20, color: R.clay[4], w: 4 }); fx.decal(e.x, 'crack', { w: 90, life: 200 }); fx.shake(0.3); },
  e_hills(e, fx) { fx.shake(0.7); for (const k of [-1, 1]) { chips(fx, k * 590, -20, 14, { speed: 9, size: 6 }); dust(fx, k * 590, -6, 8, 90, 4, 150, 14); } },
  e_clap(e, fx) { fx.ring(e.x, e.y, { r0: 10, r1: 170, life: 16, color: R.bone[5], w: 8 }); chips(fx, e.x, e.y, 24, { spread: 360, speed: 11, size: 6 }); dust(fx, e.x, -10, 12, 90, 5, 170, 15); fx.flash(e.x, e.y, 80, R.clay[5], 4); fx.shake(1); },
  e_footing(e, fx) { if (e.n > 0) fx.ring(e.x, e.y, { r0: 14, r1: 26 + e.n * 8, life: 10, color: R.clay[4], w: 3, flat: 0.8, back: 1 }); else chips(fx, e.x, e.y - 4, 4, { speed: 3, size: 3 }); },
  e_hot(e, fx) { fx.burst('ember', e.x, e.y, { n: 12, spread: 360, speed: 3, size: 3, color: [R.fire[4], R.fire[5], R.fire[3]] }); fx.flash(e.x, e.y, 46, R.fire[4], 4); },
  e_dry(e, fx) { fx.burst('steam', e.x, e.y - e.h * 0.3, { n: 5, dir: 90, spread: 90, speed: 1.6, size: 9, color: [R.bone[5], R.bone[4]] }); },
  e_split(e, fx) { fx.burst('frost', e.x, e.y, { n: 8, spread: 360, speed: 2.4, size: 4, color: [R.frost[2], R.bone[5]] }); chips(fx, e.x, e.y, 9, { spread: 300, speed: 5.4, size: 4 }); fx.shake(0.16); },
  e_ground(e, fx) { fx.burst('spark', e.x, -4, { n: 10, dir: 90, spread: 160, speed: 7, size: 2.4, color: [R.volt[1], R.bone[5]] }); chips(fx, e.x, e.y, 6, { spread: 300, speed: 4 }); fx.decal(e.x, 'scorch', { w: e.w + 40, life: 300 }); fx.shake(0.15); },
};
function onEvent(e, s, fx) { const h = EV[e.e]; if (h) h(e, fx); }

// ───────────────────────── while a move runs ─────────────────────────
/** grit under dragging feet, sand on his hands, the ring he listens to (the renderer draws the smear of a striking limb) */
function during(f, s, fx, t, J) {
  if (f.ground && Math.abs(f.vx) > 3 && t % 4 === 0) dust(fx, J.ftB.x, f.y - 2, 1, f.vx > 0 ? 160 : 20, 1.8, 40, 6);
  if (f.m === 'e_soft' && t > 12 && t < 22 && t % 3 === 0) dust(fx, J.haA.x, -3, 2, 90, 2, 160, 7);
  if (f.m === 'e_still' && t % 14 === 6) fx.ring(f.x, f.y, { r0: f.p.r * 0.86, r1: f.p.r, life: 13, color: R.clay[3], w: 2, flat: 0.86, back: 1 });
}

export default {
  id: 'earth', palette: PAL, build: { scale: 1.04, limb: 11.8, torso: 22, head: 9.6, neck: 2.5 },
  body: { legs: 'cloth', top: 'cloth', sleeve: 0, shoes: 'dark', sash: null, loose: 0.94, wraps: R.char[3] },
  poses, back, garment, objects, onEvent, during, front: { e_shard: 1, e_mound: 1, e_wave: 1 },
  hair(g, at, J, f, t, L) { skull(g, at); trunk(g, J, f, t, L); }, // the one hook between the head and the near arm
};
