// The look of ONDRA: tall and round-shouldered, never quite still. Silver braid to the knees, one long indigo sleeve, one bare
// arm, wide trousers, and a leather water skin on her back that swells and sags with what she still carries.
// Water is drawn like cut paper: a dark rim, one mid tone, a bright crest on the upper side, a few white glints, and round
// blobs that let go of the end. Shapes hold for three ticks and then change, because everything lands on a coarse pixel grid.
import { ribbon, blob, poly, dot, hash, bolt, TAU } from '../draw.js';
import { R } from '../palette.js';

const PAL = { skin: R.skinB[2], cloth: R.night[2], cloth2: R.bone[4], dark: R.night[1], accent: R.dusk[2], glow: R.sea[4] };
const HAIR = R.bone[5], HAIR2 = R.bone[3], LEATHER = R.clay[2], LEATHER2 = R.clay[1];
const LINE = { cloth: R.night[0], hair: R.bone[1], hide: R.clay[0], sash: R.dusk[0], top: R.bone[2] };          // inner lines: a darker step of the same ramp
const W = { rim: R.sea[1], deep: R.sea[2], mid: R.sea[3], light: R.sea[4], foam: R.bone[5] };                    // water, dark to bright
const E = { rim: R.night[2], deep: R.frost[0], mid: R.sky[1], light: R.sky[2], foam: R.bone[5] };                // water that flows a second time
const I = { rim: R.night[2], deep: R.frost[0], mid: R.frost[1], light: R.frost[2], foam: R.bone[5] };            // ice
const M = [R.night[3], R.sky[2], R.sky[3]];                                                                      // mist
const BOLT = R.volt[1];
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), sg = (v) => (v < 0 ? -1 : 1), r2 = (a, b) => Math.sqrt(a * a + b * b);
const cel = (t, n = 3) => Math.floor(t / n); // which hand-made frame we are on
const rad = (a) => (a * Math.PI) / 180;

// ───────────────────────── poses ─────────────────────────
// Weight moves from leg to leg, hips lead, hands travel in circles. Elbows stay under the wrists. B is the near, sleeved arm.
const P = (hip, lean, fA, fB, hA, hB, tw, more) => ({ hip, lean, head: 0, fA: [fA, 0], fB: [fB, 0], hA, hB, tw, gA: 'open', gB: 'open', ...more });
const palms = { gA: 'palm', gB: 'palm' }, fists = { gA: 'fist', gB: 'fist' }, claws = { gA: 'claw', gB: 'claw' };
const poses = {
  stand: P([-3, 43], 2, 21, -15, [27, 71], [19, 48], 0.3, { head: 2, gA: 'palm' }),
  w_gather: P([-8, 37], -5, 22, -18, [21, 62], [8, 43], 0.35, { head: 5, aA: 14 }),
  w_open: P([2, 40], -2, 25, -24, [34, 72], [-30, 76], 0.5, { gA: 'palm', bow: 7 }),
  w_coil: P([-9, 36], -5, 23, -19, [11, 68], [-11, 51], 0.65, { head: 4 }),
  w_push: P([10, 37], 9, 29, -31, [44, 69], [40, 57], 0.5, palms),
  w_push2: P([12, 36], 12, 30, -31, [42, 58], [35, 47], 0.45, palms),
  w_draw: P([-10, 34], -8, 25, -17, [22, 47], [-6, 37], 0.3, { head: 6, aA: 16 }),
  // whip: the sleeved arm goes round from behind the head to full stretch while the bare arm swings back
  w_coilback: P([-10, 37], -10, 24, -20, [25, 66], [-27, 82], 0.2, { head: 6, aA: 12 }),
  w_lash1: P([2, 38], 4, 27, -26, [16, 60], [8, 98], 0.65),
  w_lash2: P([12, 36], 14, 30, -31, [-20, 58], [50, 67], 0.97, { gB: 'spear' }),
  w_lashup: P([7, 46], -5, 22, -22, [-19, 55], [29, 102], 0.9, { head: -16, gB: 'spear' }),
  w_lashlow: P([7, 29], 28, 29, -27, [-18, 64], [46, 31], 0.92, { head: -18, kB: -1, gB: 'spear' }),
  // stream: the two hands keep trading places so the push never stops
  w_stream: P([9, 37], 8, 28, -30, [45, 70], [21, 60], 0.12, palms),
  w_stream2: P([6, 38], 6, 28, -28, [24, 58], [44, 73], 0.82, palms),
  w_reachout: P([11, 35], 19, 31, -32, [47, 67], [-19, 66], 0.03, { head: -10 }),
  w_reachlow: P([8, 27], 37, 30, -28, [43, 27], [-12, 50], 0.12, { head: -22, kB: -1 }),
  w_grasp: P([-2, 37], -2, 25, -23, [34, 69], [27, 57], 0.35, claws),
  w_overhead: P([-3, 46], -14, 20, -19, [10, 105], [-6, 98], 0.5, { head: -20, ...claws }),
  w_flingback: P([-9, 35], -27, 19, -28, [-26, 82], [-38, 62], 0.75, { head: -6 }),
  // cold: everything round goes suddenly square and still
  w_lift: P([0, 47], -5, 17, -17, [27, 88], [13, 84], 0.4, { head: -8, ...palms }),
  w_clench: P([-1, 29], 5, 26, -26, [30, 53], [23, 43], 0.4, { head: 6, kB: -1, ...fists }),
  w_scoop: P([-3, 29], 31, 26, -21, [30, 24], [15, 17], 0.5, { head: -18, kB: -1 }),
  w_raise: P([4, 49], -6, 16, -17, [25, 103], [11, 92], 0.4, { head: -18, ...palms }),
  w_heave: P([-10, 40], -20, 23, -22, [-7, 90], [-28, 72], 0.6, { head: 4, aA: 16 }),
  w_crash: P([13, 32], 27, 33, -33, [45, 46], [40, 36], 0.5, { head: -14, ...palms }),
  w_halo: P([0, 45], -8, 17, -17, [21, 102], [-17, 98], 0.5, { head: -18, ...palms }),
  w_burst: P([0, 48], -5, 21, -21, [34, 78], [-34, 78], 0.5, { head: -12, ...palms }),
  // skim: one leg folded, one leg far ahead, the front hand almost in the water
  w_skim: P([-10, 19], 27, 37, -7, [35, 21], [-31, 56], 0.5, { head: -18, aA: 12 }),
  w_skim2: P([-4, 28], 18, 29, -14, [37, 40], [-25, 60], 0.4, { head: -10 }),
  w_skimback: P([5, 26], -6, 28, -25, [29, 57], [4, 43], 0.3, { head: 6, aA: 14 }),
  // circles
  w_roll1: P([-5, 39], 0, 22, -18, [31, 79], [17, 52], 0.25),
  w_roll2: P([-1, 37], 3, 23, -20, [21, 55], [33, 75], 0.65),
  w_roll3: P([3, 38], 5, 24, -22, [34, 64], [11, 82], 0.3),
  w_rolllow: P([-5, 28], 14, 25, -21, [32, 35], [18, 53], 0.25, { head: -8, kB: -1 }),
  w_rolllow2: P([-1, 27], 17, 25, -22, [19, 51], [34, 29], 0.65, { head: -8, kB: -1 }),
  w_wheel1: P([-2, 40], 0, 24, -21, [27, 82], [-18, 44], 0.45),
  w_wheel2: P([2, 38], 2, 24, -22, [32, 50], [-24, 74], 0.55),
  w_wheel3: P([4, 38], 4, 24, -23, [10, 34], [-2, 92], 0.6),
  w_cradle: P([0, 40], 5, 14, -14, [17, 60], [9, 48], 0.45, { head: 16 }),
  w_cradle2: P([0, 43], 2, 14, -14, [22, 70], [12, 42], 0.4, { head: 8 }),
  // in the air
  w_aircoil: P([0, 50], 10, 0, 0, [12, 67], [-15, 58], 0.6, { fA: [15, 25], fB: [-4, 15] }),
  w_airlash: P([2, 50], 20, 0, 0, [-21, 66], [48, 58], 0.95, { fA: [10, 29], fB: [-25, 23], gB: 'spear' }),
  w_airopen: P([0, 50], 0, 0, 0, [33, 78], [-31, 82], 0.5, { fA: [13, 19], fB: [-12, 11] }),
  w_airpush: P([2, 50], 9, 0, 0, [45, 73], [40, 62], 0.5, { fA: [15, 27], fB: [-21, 18], ...palms }),
  w_airclench: P([0, 46], 8, 0, 0, [27, 58], [20, 48], 0.4, { fA: [13, 22], fB: [2, 15], ...fists }),
  w_airhalo: P([0, 50], -6, 0, 0, [19, 104], [-15, 100], 0.5, { fA: [9, 15], fB: [-7, 25], head: -14, ...palms }),
  crouch: P([-2, 31], 16, 23, -20, [26, 50], [12, 34], 0.3, { head: -8, kB: -1 }),
  dash: P([4, 37], 16, 33, -26, [36, 58], [-22, 60], 0.45, { head: -10, aA: 12 }),
  backdash: P([-6, 38], -8, 26, -20, [30, 72], [12, 56], 0.25, { head: 4, aA: 14 }),
  win: P([0, 47], 0, 11, -10, [19, 82], [15, 46], 0.35, { head: 10 }),
  lose: P([-5, 25], 20, 18, -21, [18, 24], [-5, 23], 0.35, { head: 32, bow: 12 }),
};

// ───────────────────────── water, ice and mist shapes ─────────────────────────
/** smooth line through a handful of points, n steps per span */
function curve(pts, n = 4) {
  if (pts.length < 3) return pts; const out = [];
  for (let i = 0; i < pts.length - 1; i++) {
    const a = pts[i ? i - 1 : 0], b = pts[i], c = pts[i + 1], d = pts[i + 2] || c;
    for (let k = 0; k < n; k++) { const u = k / n, v = u * u, w = v * u, f = (q) => 0.5 * (2 * b[q] + (c[q] - a[q]) * u + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * v + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * w); out.push([f(0), f(1)]); }
  }
  out.push(pts[pts.length - 1]); return out;
}
const lump = (T, i, k = 0.3) => 1 + (hash(T * 3.1 + i * 7.7) - 0.5) * k; // a hand-made wobble that changes once per frame
/** a living ribbon of water. pts from the source to the head, w its full width */
function water(g, pts, w, t, C = W, headed = 1) {
  const L = curve(pts), n = L.length; if (n < 2) return; const T = cel(t), wide = (u) => w * (0.22 + 0.78 * Math.min(1, u * 3)) * lump(T, Math.round(u * 9), 0.42) * (headed ? 0.8 + 0.2 * u : u > 0.7 ? (1 - u) * 3 + 0.1 : 1); // thin where it leaves the hand, swelling and pinching along the way
  g.globalAlpha = 1; ribbon(g, L, (u) => wide(u) + 3, 0, C.rim); ribbon(g, L, wide, 0, C.mid);
  const off = (k, a, b) => { const Q = []; for (let i = Math.floor(n * a); i < n * b; i++) { const p = L[Math.max(0, i - 1)], q = L[Math.min(n - 1, i + 1)]; let nx = q[1] - p[1], ny = p[0] - q[0]; const l = r2(nx, ny) || 1; if (ny > 0 || (Math.abs(ny) < 0.2 * l && nx > 0)) { nx = -nx; ny = -ny; } Q.push([L[i][0] + (nx / l) * w * k, L[i][1] + (ny / l) * w * k]); } return Q; }; // offset towards the light
  if (w > 8) ribbon(g, off(-0.24, 0.08, 0.96), w * 0.26, w * 0.2, C.deep); // the current underneath
  ribbon(g, off(0.32, 0.05, 1), 1.7, Math.max(2, w * 0.2), C.light);
  if (w > 11) for (let i = 0; i < 3; i++) { const a = ((T * 0.09 + i * 0.34) % 1) * 0.8; ribbon(g, off(0.02, a, a + 0.16), 1.5, 1.4, C.light); } // short threads running with it
  g.fillStyle = C.foam; for (let i = 0; i < Math.min(5, n / 4); i++) { const j = Math.floor((((T * 0.11 + i * 0.27) % 1) * (n - 2))), p = L[j]; g.fillRect(p[0] - 2, p[1] - w * 0.32 - 0.7, 4, 1.4); }
}
/** round pieces that have let go: a ring of dots around (x, y), thrown along (dx, dy) */
function loose(g, x, y, r, dx, dy, n, t, C = W, seed = 0) {
  const T = cel(t); for (let i = 0; i < n; i++) { const h = hash(seed + i * 3.3), q = ((T * 0.21 + h) % 1), a = hash(seed + i * 9.1) - 0.5, X = x + dx * q * r * 2.4 - dy * a * r * 2.2, Y = y + dy * q * r * 2.4 + dx * a * r * 2.2 - Math.sin(q * 3.1) * r * 0.5, z = (1 - q) * r * 0.42 + 1.2; dot(g, X, Y, z, i % 3 ? C.mid : C.light, C.rim, 1); }
}
/** a mass of water with a bright crown: used for heads and orbs */
function orb(g, x, y, r, t, C = W, seed = 1) {
  const T = cel(t), pts = []; for (let i = 0; i < 9; i++) { const a = (i / 9) * TAU + 0.3, k = r * lump(T + seed, i, 0.28); pts.push([x + Math.cos(a) * k, y + Math.sin(a) * k]); }
  blob(g, pts, C.mid, C.rim, 1.8); if (r < 5) { g.fillStyle = C.foam; g.fillRect(x - r * 0.5, y - r * 0.6, 2, 2); return; }
  g.fillStyle = C.deep; g.beginPath(); g.ellipse(x + r * 0.12, y + r * 0.42, r * 0.62, r * 0.32, 0, 0, TAU); g.fill();
  g.fillStyle = C.light; g.beginPath(); g.ellipse(x - r * 0.14, y - r * 0.5, r * 0.56, r * 0.24, -0.25, 0, TAU); g.fill(); g.fillStyle = C.foam; g.fillRect(x - r * 0.55, y - r * 0.5, Math.max(2, r * 0.36), 2);
}
/** one crystal: base centre (x, y), pointing along the unit vector (ux, uy) */
function crystal(g, x, y, ux, uy, l, w, C = I) {
  const px = -uy, py = ux, s = px * -0.7 + py * -0.7 > 0 ? 1 : -1, at = (a, b) => [x + ux * l * a + px * s * w * b, y + uy * l * a + py * s * w * b]; // +b is the lit side
  poly(g, [at(0, 0.42), at(0.62, 0.5), at(1, 0.06), at(0.7, -0.5), at(0, -0.42)], C.deep, C.rim, 1.7);
  poly(g, [at(0, 0.42), at(0.62, 0.5), at(1, 0.06), at(0.1, 0.02)], C.light); poly(g, [at(0, 0.02), at(0.66, -0.02), at(1, 0.06), at(0.12, -0.24)], C.mid);
  ribbon(g, [at(0.1, 0.4), at(0.62, 0.46), at(0.97, 0.07)], 1.7, 1.4, C.foam);
}
/** a long tooth of ice, fat near the root and needle sharp */
function icicle(g, x, y, ux, uy, l, w, C = I) {
  const px = -uy, py = ux, s = px * -0.7 + py * -0.7 > 0 ? 1 : -1, at = (a, b) => [x + ux * l * a + px * s * w * b, y + uy * l * a + py * s * w * b];
  poly(g, [at(0, 0.1), at(0.14, 0.5), at(0.42, 0.34), at(1, 0), at(0.42, -0.34), at(0.14, -0.5), at(0, -0.14)], C.deep, C.rim, 1.5);
  poly(g, [at(0, 0.1), at(0.14, 0.5), at(0.42, 0.34), at(1, 0), at(0.16, 0.02)], C.light); poly(g, [at(0.14, 0.04), at(0.9, 0), at(0.4, -0.16)], C.mid); ribbon(g, [at(0.1, 0.36), at(0.42, 0.26), at(0.8, 0.06)], 1.5, 1.3, C.foam);
}
/** one bank of cloud: overlapping round lumps on a flat foot, filled as a single shape */
function bank(g, x, y, w, h, seed, color, n = 6) {
  g.fillStyle = color; g.beginPath(); for (let i = 0; i < n; i++) { const u = n > 1 ? i / (n - 1) : 0.5, r = h * (0.34 + 0.66 * Math.sin((u * 0.8 + 0.1) * Math.PI)) * (0.8 + hash(seed + i) * 0.35), X = x + (u - 0.5) * w; if (r < 1.5) continue; g.moveTo(X + r, y - r * 0.6); g.arc(X, y - r * 0.6, r, 0, TAU); } g.fill();
}
const crackAt = (g, x, y, h, seed) => { g.strokeStyle = I.rim; g.lineWidth = 1.7; g.beginPath(); g.moveTo(x, y); for (let i = 1; i < 5; i++) g.lineTo(x + (hash(seed + i) - 0.5) * 16, y + (h * i) / 4); g.stroke(); };
/** broken water along the floor: uneven lumps, never a row of beads */
function froth(g, x, w, T, C, n) { for (let i = 0; i < n; i++) { const r = 1.6 + hash(i * 3.1 + T) * 3.6, X = x + (hash(i * 7.3 + (T >> 1)) - 0.5) * w; g.fillStyle = i % 3 ? C.foam : C.light; g.beginPath(); g.ellipse(X, -r * 0.6, r * 1.5, r, 0, 0, TAU); g.fill(); } }
/** the shape of a breaking wave, 0..1 across (back to front) and 0..1 up, drawn into a w by h box standing on the floor */
const SURF = [[-0.62, 0], [-0.5, 0.2], [-0.34, 0.5], [-0.14, 0.82], [0.08, 1], [0.32, 0.98], [0.5, 0.82], [0.56, 0.6], [0.44, 0.52], [0.34, 0.66], [0.18, 0.7], [0.1, 0.52], [0.14, 0.28], [0.3, 0.1], [0.58, 0]];
function surf(g, x, w, h, d, t, C, frozen) {
  const T = frozen ? 0 : cel(t), k = frozen ? 0 : [0, 0.05, 0.02][T % 3], q = (a, b) => [x + d * a * w, -b * h], pts = SURF.map(([a, b], i) => q(a + (i > 4 && i < 9 ? k : 0), b * (frozen ? 1 : lump(T, i, 0.05))));
  if (frozen) poly(g, pts, C.mid, C.rim, 1.8); else blob(g, pts, C.mid, C.rim, 1.8);
  const inner = [[-0.5, 0], [-0.36, 0.26], [-0.18, 0.56], [0, 0.72], [0.02, 0.5], [0.06, 0.24], [0.2, 0.06], [0.3, 0]].map(([a, b]) => q(a, b)); (frozen ? poly : blob)(g, inner, C.deep);
  ribbon(g, [[-0.42, 0.34], [-0.28, 0.6], [-0.1, 0.84], [0.1, 0.95], [0.3, 0.93], [0.46, 0.8]].map(([a, b]) => q(a, b)), (u) => 2.2 + u * 3.6, 0, frozen ? C.foam : C.light); // lit back
  if (frozen) { ribbon(g, [q(-0.24, 0.1), q(-0.05, 0.6)], 1.8, 1.6, C.light); return; }
  for (let i = 0; i < 5; i++) { const u = (i / 4 + T * 0.07) % 1; ribbon(g, [q(-0.44 + u * 0.4, 0.06 + u * 0.5), q(-0.36 + u * 0.4, 0.16 + u * 0.52)], 2, 1.8, i % 2 ? C.light : C.mid); } // streaks climbing the back
  for (let i = 0; i < 9; i++) { const u = i / 8, a = q(0.06 + u * 0.5 + (hash(T + i) - 0.5) * 0.04, 1.0 - u * u * 0.44 + (hash(T * 2 + i) - 0.5) * 0.07), z = (1.8 + hash(i * 3 + T) * 2.8 + u * 1.4) * (h / 66); dot(g, a[0] + d, a[1] + z * 0.7, z, C.light); dot(g, a[0], a[1], z, C.foam); } // torn foam all along the lip
  loose(g, x + d * w * 0.42, -h * 0.86, 9, d * 0.9, 0.35, 4, t, C, 5); froth(g, x + d * w * 0.42, w * 0.46, T, C, 6);
}

// ───────────────────────── objects ─────────────────────────
const tone = (o) => (o.d.e ? E : W);
const zap = (g, o, r) => { if (o.d.z) { const T = cel(o.t, 2); bolt(g, o.x - r, o.y - r * 0.3, o.x + r, o.y + r * 0.3, T + o.id, 2, BOLT, 1); } };
const objects = {
  w_jet(g, o, t, s) {
    const C = tone(o), all = s ? s.o.filter((q) => q.k === 'w_jet' && !q.dead && q.d.g === o.d.g && q.d.g) : [], v = r2(o.vx, o.vy) || 1, dx = o.vx / v, dy = o.vy / v;
    if (all.length < 2 || !o.d.g) { const f = s && o.d.g && s.f[o.d.wo], hand = f && f.st === 'move' && f.m === 'w_ribbon' && f.p.g === o.d.g; water(g, hand ? [[f.x + f.face * 38, f.y - 66], [o.x - dx * 14, o.y - dy * 14], [o.x, o.y]] : [[o.x - dx * 34, o.y - dy * 34 - 2], [o.x - dx * 14, o.y - dy * 14], [o.x, o.y]], 15, t, C); orb(g, o.x, o.y, 11, t, C, o.id); loose(g, o.x, o.y, 9, dx, dy, 3, t, C, o.id); zap(g, o, 22); return; }
    all.sort((a, b) => b.d.k - a.d.k); // the last one poured is nearest to her hands
    if (all[0].id === o.id) { // one piece draws the whole ribbon
      const f = s.f[o.d.wo], pts = all.map((q) => [q.x, q.y]), a = pts[0], b = pts[1]; if (f && f.st === 'move' && f.m === 'w_ribbon' && f.p.g === o.d.g && f.t < f.iasa - 9) pts.unshift([f.x + f.face * 40, f.y - 68]); else pts.unshift([a[0] - (b[0] - a[0]) * 0.55, a[1] - (b[1] - a[1]) * 0.55 - 1]);
      const T = cel(t); water(g, pts.map((p, i) => (i && i < pts.length - 1 ? [p[0], p[1] + Math.sin(T * 0.9 + i * 2.1) * 7] : p)), 17, t, C);
    }
    if (all[all.length - 1].id === o.id) { orb(g, o.x, o.y, 12.5, t, C, o.id); loose(g, o.x + dx * 6, o.y + dy * 6, 11, dx, dy, 4, t, C, o.id); }
    zap(g, o, 24);
  },
  w_wave(g, o, t) { surf(g, o.x, o.w * 1.35, o.h * 1.12, sg(o.vx), t, tone(o)); zap(g, o, 34); },
  w_ebb(g, o, t) {
    const d = sg(o.vx || -o.d.k), T = cel(t), n = clamp(2 + o.d.u, 2, 6);
    if (o.d.hi) { const y = (k) => o.y + Math.sin(k * 0.9 - T) * 5 + k * 3; water(g, [4, 3, 2, 1, 0].map((k) => [o.x - d * k * (12 + n * 3), y(k)]), 13 + n * 1.5, t); orb(g, o.x, o.y, 9 + n, t, W, o.id); loose(g, o.x - d * 30, o.y + 8, 10, -d, 0.4, 4, t, W, o.id); zap(g, o, 26); return; }
    const L = 58 + n * 9, h = 15 + n * 3.2, q = (a, b) => [o.x + d * (22 - a * L), -b * h]; // a low running tongue, foam at the front, streaks behind
    blob(g, [q(-0.08, 0), q(-0.06, 0.55), q(0.08, 1.02), q(0.24, 1.05 * lump(T, 1, 0.16)), q(0.42, 0.72), q(0.58, 0.78 * lump(T, 2, 0.2)), q(0.8, 0.4), q(1.05, 0.2), q(1.25, 0)], W.mid, W.rim, 1.8);
    blob(g, [q(0.1, 0), q(0.18, 0.5), q(0.4, 0.36), q(0.7, 0.24), q(1, 0)], W.deep); ribbon(g, [q(0.04, 0.88), q(0.2, 0.96), q(0.4, 0.66), q(0.62, 0.62), q(0.84, 0.32)], 3.4, 1.8, W.light);
    for (let i = 0; i < 4; i++) dot(g, q(-0.02 + i * 0.05, 0)[0], -h * (0.25 + i * 0.22), 2.4 + hash(T + i) * 2, W.foam); for (let i = 0; i < 3; i++) { const u = (T * 0.19 + i * 0.33) % 1, a = q(0.9 + u * 0.7, 0); g.fillStyle = i ? W.light : W.foam; g.fillRect(a[0] - 5, -3.4 - i * 2, 10, 1.9); } zap(g, o, 26);
  },
  w_col(g, o, t) {
    const C = tone(o), T = cel(o.t, 2), k = o.t < 5 ? 0.45 + o.t * 0.11 : o.t > 14 ? 1 - (o.t - 14) * 0.13 : 1, h = o.h * k, w = o.w * (o.t > 14 ? 0.72 : 0.95), x = o.x, e = (u, side) => [x + side * w * (0.36 + 0.32 * (1 - u) ** 3 + (u > 0.86 ? 0.16 : 0)) * lump(T, Math.round(u * 6) + (side > 0 ? 20 : 0), 0.26), -h * u];
    const Lf = [0, 0.12, 0.3, 0.5, 0.7, 0.88].map((u) => e(u, -1)), Rt = [0.88, 0.7, 0.5, 0.3, 0.12, 0].map((u) => e(u, 1)); blob(g, [...Lf, [x - w * 0.2, -h * 1.03], [x + w * 0.18, -h], ...Rt], C.mid, C.rim, 1.9);
    const edge = (side, u0, u1, k, wd, c) => { const Q = []; for (let i = 0; i <= 6; i++) { const u = u0 + ((u1 - u0) * i) / 6; Q.push([x + side * w * k * (1 + 0.7 * (1 - u) ** 3) + Math.sin(u * 9 - T * 0.9) * 2.4, -h * u]); } ribbon(g, Q, (u) => wd * (0.6 + 0.8 * Math.sin(u * Math.PI)), 0, c); };
    edge(1, 0.02, 0.97, 0.2, w * 0.26, C.deep); edge(-1, 0.04, 0.96, 0.27, 3.6, C.light); // shaded side, lit side
    for (let i = 0; i < 6; i++) { const u = (hash(i * 2.3) + T * 0.17) % 0.84, k = (hash(i * 5.9 + 1) - 0.5) * 0.44; edge(1, u, u + 0.13, k, 2.2, i % 3 ? C.light : C.foam); } // threads racing upward
    for (let i = 0; i < 6; i++) dot(g, x + (i - 2.5) * w * 0.17, -h * (0.95 + hash(T + i) * 0.09), 4 + hash(i + T * 2) * 3.4, i % 3 ? C.foam : C.light); froth(g, x, w * 1.5, T, C, 9);
    for (let i = 0; i < 5; i++) { const q = ((o.t * 0.06 + i * 0.2) % 1), a = i % 2 ? 1 : -1; dot(g, x + a * (w * 0.3 + q * 30), -h - 6 + q * q * 60 - q * 22, 4.4 * (1 - q) + 1.2, C.mid, C.rim, 1); } zap(g, o, 40);
  },
  w_ice(g, o, t) {
    const v = o.d.v, x = o.x, d = o.d.dir || 1, top = o.y - o.h / 2, bot = o.y + o.h / 2, h = o.h, w = o.w, sd = o.id * 3.7, low = o.hp < o.d.hp * 0.62, wet = o.d.m > 0;
    if (v === 'wave') { surf(g, x, w * 1.4, h * 1.08, d, 0, I, 1); if (h > 44) crystal(g, x - d * w * 0.34, 0, -d * 0.42, -0.9, h * 0.5, 13); }
    else if (v === 'lump') { const P0 = [[-0.5, 0.1], [-0.36, -0.42], [0.06, -0.52], [0.46, -0.26], [0.52, 0.24], [0.2, 0.5], [-0.32, 0.48]].map(([a, b]) => [x + a * w, o.y + b * h]); poly(g, P0, I.mid, I.rim, 1.8); poly(g, [P0[0], P0[1], P0[2], [x - 2, o.y]], I.light); poly(g, [P0[4], P0[5], P0[6], [x - 2, o.y]], I.deep); ribbon(g, [P0[0], P0[1], P0[2]], 2, 1.8, I.foam); }
    else if (v === 'step') { // a slab of river ice: flat bright top, hanging teeth
      poly(g, [[x - w * 0.52, bot], [x - w * 0.55, top + 5], [x - w * 0.44, top], [x + w * 0.46, top], [x + w * 0.56, top + 6], [x + w * 0.5, bot]], I.deep, I.rim, 1.8); poly(g, [[x - w * 0.55, top + 5], [x - w * 0.44, top], [x + w * 0.46, top], [x + w * 0.56, top + 6], [x + w * 0.1, top + 11]], I.light);
      poly(g, [[x - w * 0.52, bot], [x - w * 0.54, top + 8], [x - w * 0.1, top + 12], [x - w * 0.22, bot]], I.mid); poly(g, [[x + w * 0.08, bot], [x + w * 0.02, top + 14], [x + w * 0.24, top + 12], [x + w * 0.22, bot]], I.mid); ribbon(g, [[x - w * 0.5, top + 2], [x + w * 0.48, top + 1.6]], 2.2, 2, I.foam);
      ribbon(g, [[x - w * 0.36, top + 16], [x - w * 0.42, bot - 7]], 1.6, 1.3, I.foam); ribbon(g, [[x + w * 0.4, top + 12], [x + w * 0.33, top + h * 0.5], [x + w * 0.4, bot - 5]], 1.4, 1.3, I.rim); for (let i = 0; i < 4; i++) dot(g, x + (hash(sd + i) - 0.5) * w * 0.7, top + h * (0.4 + hash(sd * 2 + i) * 0.45), 1.6, I.light); // trapped air
    } else { // gate and pillar: a sheaf of crystals, the tallest in the middle, all rooted in the floor
      const n = v === 'pillar' ? 3 : 5, S = v === 'pillar' ? [[-0.32, 0.95, -0.03], [0.34, 0.92, 0.04], [0.02, 1, 0]] : [[-0.62, 0.42, -0.26], [0.64, 0.5, 0.24], [-0.28, 0.86, -0.07], [0.32, 0.78, 0.1], [0.02, 1.03, 0.01]];
      for (let i = 0; i < n; i++) { const [a, b, q] = S[i], l = (h + 4) * b * (1 + (hash(sd + i) - 0.5) * 0.08), c = Math.sqrt(1 - q * q); crystal(g, x + a * w, bot, q * d, -c, l, (v === 'pillar' ? 25 : 17) * (0.85 + hash(sd + i * 2) * 0.3)); }
      if (v === 'pillar') { poly(g, [[x - w * 0.56, top + 7], [x - w * 0.46, top], [x + w * 0.46, top], [x + w * 0.56, top + 8], [x, top + 15]], I.light, I.rim, 1.5); ribbon(g, [[x - w * 0.46, top + 1.5], [x + w * 0.44, top + 1.5]], 2.2, 2, I.foam); }
    }
    if (low) { crackAt(g, x - w * 0.1, top + h * 0.12, h * 0.5, sd); crackAt(g, x + w * 0.2, top + h * 0.4, h * 0.45, sd + 9); }
    const T = cel(t); if (wet) for (let i = 0; i < 4; i++) { const q = (T * 0.17 + i * 0.27) % 1; dot(g, x + (hash(i + sd) - 0.5) * w * 0.9, top + h * (0.2 + q * 0.75), 2.6, W.mid, W.rim, 0.9); }
    if (hash(T * 0.5 + o.id) > 0.72) { const a = x + (hash(T + sd) - 0.5) * w * 0.7, b = top + h * (0.15 + hash(T * 2 + sd) * 0.5); g.fillStyle = I.foam; g.fillRect(a - 4, b - 0.8, 8, 1.7); g.fillRect(a - 0.8, b - 4, 1.7, 8); } // glint
    if (Math.abs(o.vx) > 2) for (let i = 0; i < 3; i++) dot(g, x - sg(o.vx) * (w * 0.6 + i * 8), -3 - hash(T + i) * 4, 3.4 - i * 0.7, i ? I.light : I.foam);
  },
  w_shard(g, o, t) { const v = r2(o.vx, o.vy) || 1, ux = o.vx / v, uy = o.vy / v, l = o.d.big ? 36 : o.d.hail ? 25 : 27, w = o.d.big ? 12 : 10; crystal(g, o.x - ux * l * 0.5, o.y - uy * l * 0.5, ux, uy, l, w, o.d.e ? { ...I, mid: '#bfe4f4' } : I); if (cel(t) % 2) { g.fillStyle = I.foam; g.fillRect(o.x - ux * l * 0.9 - 1.5, o.y - uy * l * 0.9 - 1.5, 3, 3); } },
  w_needle(g, o, t) {
    const T = cel(t), left = o.d.w - o.t, go = o.d.go, ux = go ? o.vx / (r2(o.vx, o.vy) || 1) : o.d.ax, uy = go ? o.vy / (r2(o.vx, o.vy) || 1) : o.d.ay, y = o.y + (go ? 0 : [0, 1.6, 0, -1.6][(T >> 1) % 4]), sh = !go && left < 12 ? (T % 2 ? 1.6 : -1.6) : 0, l = Math.min(1, 0.3 + o.t * 0.12) * 36;
    if (go) { g.fillStyle = I.light; for (let i = 1; i < 4; i++) g.fillRect(o.x - ux * (12 + i * 11) - 2, y - uy * (12 + i * 11) - 1, 4, 2); } else { g.fillStyle = left < 12 ? I.foam : I.deep; for (let i = 0; i < 3; i++) g.fillRect(o.x + ux * (24 + i * 9 + (T % 3) * 3) - 1, y + uy * (24 + i * 9 + (T % 3) * 3) - 1, 2.2, 2.2); } // dots show where it will go
    icicle(g, o.x - ux * l * 0.5 + sh, y - uy * l * 0.5, ux, uy, l, 11); if (!go && left < 12 && T % 2) { g.fillStyle = I.foam; g.fillRect(o.x - 5 + sh, y - 1, 10, 2); g.fillRect(o.x - 1 + sh, y - 5, 2, 10); }
  },
  w_mist(g, o, t) { // banks of cloud that drift past each other; at the end each one splits into smaller and smaller lumps
    const T = cel(t, 6), left = o.life - o.t, k = clamp(o.t / 14, 0.2, 1) * clamp(left / 80, 0, 1), a0 = g.globalAlpha, n = left < 60 ? 4 : 5; if (k <= 0) return;
    for (let i = 0; i < 6; i++) {
      const h = hash(i * 5.3 + o.id), row = i / 5, dir = i % 2 ? 1 : -1, x = o.x + dir * (((T * 2.2 + h * 90) % 90) - 45) * 0.7 + (hash(i * 2.9 + o.id) - 0.5) * o.w * 0.5, y = o.y + o.h / 2 - 4 - row * o.h * 0.8 - (i ? (hash(i * 8.7 + o.id) - 0.5) * 24 : 0), w = o.w * (0.4 - Math.abs(row - 0.3) * 0.2 + h * 0.2) * (0.5 + k * 0.5), r = (22 + h * 9 - row * 7) * k, sd = i * 17 + o.id + (left < 60 ? T : 0);
      g.globalAlpha = a0 * 0.36; bank(g, x, y, w, r, sd, M[0], n); g.globalAlpha = a0 * 0.52; bank(g, x - 2, y - 3, w * 0.9, r * 0.86, sd, M[1], n); g.globalAlpha = a0 * 0.92; bank(g, x - 5, y - r * 0.5, w * 0.6, r * 0.5, sd, M[2], n);
    }
    g.globalAlpha = a0;
  },
  w_gift(g, o, t) { // a wheel with a gap that shows which way it turns
    const T = cel(t, 2), r = o.w * 0.5, v = sg(o.vx || 1), P0 = [], P1 = []; for (let i = 0; i <= 12; i++) { const a = v * (T * 0.8 + (i / 12) * 4.9); P0.push([o.x + Math.cos(a) * r, o.y + Math.sin(a) * r * 0.94]); P1.push([o.x + Math.cos(a + 2) * r * 0.52, o.y + Math.sin(a + 2) * r * 0.5]); }
    water(g, P0, 12, t, W); ribbon(g, P1, 2, 5, W.light); dot(g, o.x, o.y, 4, W.foam); loose(g, o.x - v * r, o.y, 9, -v, 0.1, 4, t, W, o.id); if (o.d.z) { bolt(g, o.x - r, o.y - r * 0.5, o.x + r, o.y + r * 0.6, T, 2.4, BOLT, 2); bolt(g, o.x - r * 0.4, o.y + r, o.x + r * 0.5, o.y - r, T + 5, 2, BOLT, 1); }
  },
};

// ───────────────────────── clothing ─────────────────────────
/** behind the body: the water skin, and the braid */
function back(g, J, f, t, L) {
  const s = J.s, F = J.face, c = f.res && f.res.c !== undefined ? f.res.c / 12 : 1, dx = J.neck.x - J.hip.x, dy = J.neck.y - J.hip.y, l = r2(dx, dy) || 1, ux = dx / l, uy = dy / l, bx = uy * F, by = -ux * F; // b points out of her back
  const fat = (6.4 + c * 5) * s, at = (up, out) => [J.hip.x + ux * up * s + bx * out, J.hip.y + uy * up * s + by * out], o = 4.4 * s + fat * 0.62; // sags when empty
  blob(g, [at(25, o - fat * 0.35), at(22, o + fat * 0.5), at(13, o + fat), at(3, o + fat * 0.86), at(-1 - (1 - c) * 3, o + fat * 0.1), at(3, o - fat * 0.8), at(16, o - fat * 0.8)], LEATHER, LINE.hide, 1.4);
  ribbon(g, [at(18, o - fat * 0.7), at(17, o + fat * 0.1), at(18, o + fat * 0.74)], 1.6, 1.6, LEATHER2); ribbon(g, [at(6, o - fat * 0.7), at(4, o + fat * 0.1), at(6, o + fat * 0.86)], 1.6, 1.6, LEATHER2); // two bands round the hide
  ribbon(g, [at(25, o), at(30, o + 1)], 5 * s, 4 * s, R.bone[3], LINE.hide, 1.2); // bone stopper
  braid(g, J, L);
}
function braid(g, J, L) {
  const s = J.s, F = J.face, c = Math.cos(J.headA), q = Math.sin(J.headA), hx = J.head.x - F * c * 6 * s - q * 1, hy = J.head.y - F * q * 6 * s + 1 * s;
  const p = L ? L('braid', { at: [hx, hy], n: 10, len: 7 * s, wind: 0.8, grav: 0.34, damp: 0.92, dir: [-F * 0.55, 0.8] }) : [[hx, hy], [hx - F * 14, hy + 30], [hx - F * 16, hy + 60]];
  const n = p.length, w = (u) => (u < 0.88 ? (6.6 - u * 2) * (0.78 + 0.34 * Math.abs(Math.sin(u * 13.5))) : 3) * s; ribbon(g, p, w, 0, HAIR, LINE.hair, 1.4);
  for (let i = 1; i < n - 2; i++) { const a = p[i], b = p[i + 1], ax = a.x ?? a[0], ay = a.y ?? a[1], ex = b.x ?? b[0], ey = b.y ?? b[1], k = i % 2 ? 1 : -1, d = r2(ex - ax, ey - ay) || 1, nx = (-(ey - ay) / d) * k * 2.6 * s, ny = ((ex - ax) / d) * k * 2.6 * s; g.strokeStyle = HAIR2; g.lineWidth = 1.5 * s; g.beginPath(); g.moveTo(ax + nx, ay + ny); g.lineTo(ex - nx, ey - ny); g.stroke(); } // plaits
  const e = p[n - 2], z = p[n - 1], ex = e.x ?? e[0], ey = e.y ?? e[1], zx = z.x ?? z[0], zy = z.y ?? z[1]; ribbon(g, [[zx, zy], [ex + (zx - ex) * 2.1, ey + (zy - ey) * 2.1]], 4.6 * s, 1.2, HAIR, LINE.hair, 1.2); dot(g, zx, zy, 2.7 * s, PAL.accent, LINE.sash, 1.2); // coral tie, loose tuft
}
/** in front: wide trouser legs, wrap and sash, the strap of the skin, and the long sleeve on the near arm */
function garment(g, J, f, t, L) {
  const s = J.s, F = J.face; leg(g, J.knB, J.ftB, s); // the near leg only: the far one stays slimmer and darker, which gives depth
  let dx = J.belly.x - J.hip.x, dy = J.belly.y - J.hip.y; const l = r2(dx, dy) || 1, ux = dx / l, uy = dy / l, nx = -uy * F, ny = ux * F, w = J.w.torso, at = (up, out) => [J.hip.x + ux * up * s + nx * out * w, J.hip.y + uy * up * s + ny * out * w]; // out: + is her front
  // crossed collar and the strap of the skin, shoulder to hip
  ribbon(g, [[J.neck.x + F * 3.4 * s, J.neck.y + 1.5 * s], at(17, 0.16), at(11, -0.3)], 1.6, 1.6, LINE.top);
  ribbon(g, [[(J.neck.x + J.shB.x) / 2, (J.neck.y + J.shB.y) / 2 + 1], at(17, 0.2), at(8, 0.46)], 3 * s, 2.8 * s, LEATHER, LINE.hide, 0.9);
  // waist wrap: a broad band with two folds, knotted at the front, two loose ends
  poly(g, [at(8.5, 0.5), at(9, -0.5), at(-1.5, -0.6), at(-2, 0.56)], PAL.accent, LINE.sash, 1.2); ribbon(g, [at(5.6, 0.5), at(5.2, -0.5)], 1.4, 1.4, R.dusk[1]); ribbon(g, [at(2, 0.54), at(1.6, -0.56)], 1.4, 1.4, R.dusk[1]);
  const k = at(1.5, 0.42); for (let i = 0; i < 2; i++) ribbon(g, L('sash' + i, { at: [k[0] - F * i * 2.4 * s, k[1]], n: 7, len: (3.8 + i * 1.1) * s, wind: 0.8 + i * 0.25, grav: 0.55, damp: 0.84, dir: [F * 0.08, 1] }), (u) => (3.2 + u * 1.8) * s, 0, i ? PAL.accent : R.dusk[1], LINE.sash, 1);
  dot(g, k[0], k[1], 2.7 * s, PAL.accent, LINE.sash, 1);
  // long sleeve: covers the arm to the wrist, then falls away as a deep open cuff
  const S = J.shB, el = J.elB, h = J.haB, wr = [el.x + (h.x - el.x) * 0.8, el.y + (h.y - el.y) * 0.8], mid = [el.x + (h.x - el.x) * 0.36, el.y + (h.y - el.y) * 0.36];
  const c = L('cuff', { at: wr, n: 6, len: 4.6 * s, wind: 0.7, grav: 0.7, damp: 0.8, dir: [-F * 0.25, 1] }), Q = (p) => [p.x ?? p[0], p.y ?? p[1]], c3 = Q(c[3]), c5 = Q(c[5]);
  blob(g, [mid, wr, [(wr[0] + c3[0]) / 2 + F * 2.6 * s, (wr[1] + c3[1]) / 2], [c5[0] + F * 2.4 * s, c5[1]], c5, [c3[0] - F * 5.4 * s, c3[1] - 1], [(mid[0] + c3[0]) / 2 - F * 4 * s, (mid[1] + c3[1]) / 2 - 2]], PAL.cloth, LINE.cloth, 1.3);
  ribbon(g, [[wr[0] + F * 1.4 * s, wr[1] + 1], [(wr[0] + c3[0]) / 2 + F * 1.6 * s, (wr[1] + c3[1]) / 2], [c5[0] + F * 1.4 * s, c5[1] - 1]], 2.4 * s, 2.4 * s, PAL.accent); // coral hem along the mouth
  ribbon(g, [[(mid[0] + wr[0]) / 2, (mid[1] + wr[1]) / 2 + 2 * s], [c3[0] - F * 2.4 * s, c3[1]]], 1.5, 1.4, LINE.cloth); // hanging fold
  ribbon(g, [[S.x, S.y - 1], el, wr], (u) => (6 + Math.min(1, u * 5) * 4 + u * 1.6) * s, 0, PAL.cloth, LINE.cloth, 1.3);
  for (const u of [0.34, 0.62]) { const p = [S.x + (el.x - S.x) * u, S.y + (el.y - S.y) * u], d = r2(el.x - S.x, el.y - S.y) || 1, mx = -(el.y - S.y) / d, my = (el.x - S.x) / d; ribbon(g, [[p[0] + mx * 4 * s, p[1] + my * 4 * s], [p[0] - mx * 1 * s + (el.x - S.x) * 0.12, p[1] - my * 1 * s + (el.y - S.y) * 0.12]], 1.4, 1.3, PAL.dark); } // creases
}
/** a trouser leg that balloons over the shin and closes at the ankle */
function leg(g, kn, ft, s) {
  const dx = ft.x - kn.x, dy = ft.y - kn.y, l = r2(dx, dy) || 1, nx = (-dy / l) * s, ny = (dx / l) * s, at = (u, w) => [kn.x + dx * u + nx * w, kn.y + dy * u + ny * w];
  blob(g, [at(-0.2, 4.6), at(0.3, 7.6), at(0.66, 9), at(0.93, 4.4), at(0.93, -4.4), at(0.66, -9), at(0.3, -7.6), at(-0.2, -4.6)], PAL.cloth, LINE.cloth, 1.3);
  ribbon(g, [at(0.12, -2.4), at(0.44, -4), at(0.74, -3.6)], 1.5, 1.3, PAL.dark); ribbon(g, [at(0.24, 2.6), at(0.6, 3)], 1.4, 1.3, PAL.dark); ribbon(g, [at(0.92, 4.2), at(0.92, -4.2)], 2.4 * s, 2.4 * s, PAL.accent);
}

// ───────────────────────── water that follows her hands ─────────────────────────
/** where the end of the Long Reach arm is; mirrors the arc in the simulation */
function reachAt(f, t) {
  const F = f.face; if (t < 20 || f.p.sx === undefined) { const u = clamp((t - 11) / 5, 0, 1); return [f.x + F * (30 + (f.p.d - 30) * u), f.y - 66 + 16 * u]; }
  const u = clamp((t - 20) / 14, 0, 1), a = f.p.a > 90 ? 14 + 150 * u : 10 + 70 * Math.sin(u * Math.PI), r = f.p.sx + (92 - f.p.sx) * u; return [f.x + F * Math.cos(rad(a)) * r, Math.min(0, f.y - Math.sin(rad(a)) * r * 1.05 + 10) - 46];
}
const ringPts = (x, y, rx, ry, a0, span, n = 14) => { const Q = []; for (let i = 0; i <= n; i++) { const a = a0 + (span * i) / n; Q.push([x + Math.cos(a) * rx, y + Math.sin(a) * ry]); } return Q; };
/** drawn on the stage, outside her own contour */
function aura(g, J, f, t) {
  const m = f.st === 'move' ? f.m : '', F = J.face, T = cel(t, 2), hA = [J.haA.x, J.haA.y], hB = [J.haB.x, J.haB.y], cx = J.chest.x, cy = J.chest.y; g.globalAlpha = 1;
  if (m === 'w_lash') {
    const z = f.p.z, C = z && t >= 9 ? I : W, a = rad(f.p.a), ux = Math.cos(a) * F, uy = -Math.sin(a), px = -uy, py = ux, sx = J.shB.x, sy = J.shB.y;
    if (t < 8) { const u = clamp(t / 7, 0.15, 1); water(g, [hB, [hB[0] - F * 22 * u, hB[1] - 16 * u], [hB[0] - F * 46 * u, hB[1] + 8 * u], [hB[0] - F * 38 * u, hB[1] + 34 * u], [hB[0] - F * 14 * u, hB[1] + 40 * u]], 9, t, W, 0); return; }
    if (t > 14) { if (t < 22) for (let i = 1; i < 8; i++) { const v = t - 13, q = i / 8, x = hB[0] + (f.x + ux * f.p.r - hB[0]) * q, y = Math.min(-2, f.y - 68 + hash(i * 3.3) * 16 + uy * f.p.r * q + v * v * (0.35 + hash(i) * 0.8)); if (y < -3) { if (z) crystal(g, x, y - 5, 0.3, 0.95, 10, 5); else dot(g, x + hash(i * 5) * 12 - 6, y, 3 + hash(i * 9) * 4 - v * 0.35, i % 2 ? W.mid : W.light, W.rim, 1); } } return; } // then it lets go and falls as drops or splinters
    const u = t < 9 ? 0.5 : 1, R = f.p.r * u, k = t < 9 ? 34 : t < 10 ? 11 : 5 - (t - 10) * 1.2, // the first touch already shows full reach: impact freezes that picture
      end = [f.x + ux * R, f.y - 60 + uy * R + Math.max(0, t - 12) * Math.max(0, t - 12) * 1.8], Q = [hB]; // one S that straightens as the crack runs out
    for (let i = 1; i < 5; i++) { const q = i / 5, w = Math.sin(q * Math.PI * 1.35) * k * (i % 2 ? 1 : 0.8) - (t > 11 ? Math.sin(q * 3.1) * (11 - t) * 2 : 0); Q.push([hB[0] + (end[0] - hB[0]) * q + px * w * -F, hB[1] + (end[1] - hB[1]) * q + py * w * -F]); } Q.push(end);
    water(g, Q, t < 13 ? 12 : 8, t, C, 0);
    if (t >= 9 && t < 14) { if (z) { crystal(g, end[0] - ux * 14, end[1] - uy * 14, ux, uy, 46, 17); crystal(g, end[0] - ux * 12, end[1] - uy * 12, ux * 0.8 + px * 0.6, uy * 0.8 + py * 0.6, 28, 10); crystal(g, end[0] - ux * 12, end[1] - uy * 12, ux * 0.8 - px * 0.6, uy * 0.8 - py * 0.6, 28, 10); } else { orb(g, end[0], end[1], 15 - (t - 10) * 2, t, W); loose(g, end[0], end[1], 16, ux, uy, 6, t, W, 3); } }
    return;
  }
  if (m === 'w_ribbon') { if (t < 12) { const r = 5 + t * 0.75, x = (hA[0] + hB[0]) / 2 + F * 4, y = (hA[1] + hB[1]) / 2; orb(g, x, y, r, t); water(g, ringPts(x, y, r + 7, r + 6, T * 0.7 * F, 3.6), 5, t, W, 0); } return; }
  if (m === 'w_reach' && t >= 9 && t < 40) {
    const e = t > 34 ? [f.x + F * Math.cos(rad(f.p.a)) * (90 + (t - 34) * 14), f.y - 60 - Math.sin(rad(f.p.a)) * (60 + (t - 34) * 9)] : reachAt(f, t), h = [(hA[0] + hB[0]) / 2, (hA[1] + hB[1]) / 2], d = r2(e[0] - h[0], e[1] - h[1]), nx = -(e[1] - h[1]) / (d || 1), ny = (e[0] - h[0]) / (d || 1), S = Math.sin(T * 0.8) * 9;
    if (t > 19 && f.p.sx === undefined) { for (let i = 0; i < 7; i++) { const v = (t - 19) * 0.9, u = (i + 1) / 8; dot(g, h[0] + (e[0] - h[0]) * u + hash(i * 5) * 20 - 10, Math.min(-2, h[1] - 8 + hash(i * 3.3) * 18 + (e[1] - h[1]) * u + v * v * (0.3 + hash(i) * 0.8)), 3 + hash(i * 9) * 4 - v * 0.25, i % 2 ? W.mid : W.light, W.rim, 1); } return; } // missed: the arm falls apart
    water(g, [h, [h[0] + (e[0] - h[0]) * 0.33 + nx * S, h[1] + (e[1] - h[1]) * 0.33 + ny * S], [h[0] + (e[0] - h[0]) * 0.68 - nx * S, h[1] + (e[1] - h[1]) * 0.68 - ny * S], e], 15, t);
    if (t >= 20 && t < 34) water(g, ringPts(e[0], e[1] + 4, 24, 13, T * 0.6, 5.2), 9, t); else { orb(g, e[0], e[1], 13, t); for (const q of [-0.95, -0.2, 0.55]) { const c = Math.cos(q) * F, v = Math.sin(q), k = 1 + Math.sin(T + q * 4) * 0.12; ribbon(g, [[e[0] + c * 9, e[1] + v * 9], [e[0] + c * 21 * k, e[1] + v * 20], [e[0] + c * 27 * k, e[1] + v * 18 + 9]], (u) => 8 - u * 5.4, 0, W.mid, W.rim, 1.4); ribbon(g, [[e[0] + c * 11, e[1] + v * 9 - 2], [e[0] + c * 21 * k, e[1] + v * 20 - 2]], 1.6, 1.4, W.light); } } return; // curling fingers of water
  }
  if (m === 'w_wheel' && t >= 2 && t < 24) { const k = clamp((t - 1) / 3, 0.3, 1), R = 45 * k, x = cx + F * 4, y = cy + 8; water(g, ringPts(x, y, R, R, T * 0.55 * F, 4.9 * F, 18), 13, t, W, 0); ribbon(g, ringPts(x, y, R * 0.76, R * 0.76, T * 0.55 * F + 3, 2.2 * F, 8), 1.8, 4, W.light); loose(g, x + Math.cos(T * 0.55 * F) * R, y + Math.sin(T * 0.55 * F) * R, 8, 0, -1, 3, t, W, 2); return; }
  if (m === 'w_hands' && t >= 2 && t < 17) { const x = (hA[0] + hB[0]) / 2 + F * 4, y = (hA[1] + hB[1]) / 2; for (const q of [0, Math.PI]) water(g, ringPts(x, y, 23, 21, (T * 0.75 + q) * F, 2.5 * F, 8), 8.5, t, W, 0); return; }
  if (m === 'w_cradle' && t > 3) { const u = (T % 12) / 12; for (const q of [0, 0.5]) { const v = (u + q) % 1, y = J.ftA.y - 12 - v * 84, r = 30 - Math.abs(v - 0.5) * 18; water(g, ringPts(J.hip.x, y, r, 8, 0, 3.1, 8).map((p, i) => [p[0] * 1, p[1] + 9 - i * 2.4]), 6.5, t, W, 0); } orb(g, (hA[0] + hB[0]) / 2, (hA[1] + hB[1]) / 2, 7, t); return; }
  if ((m === 'w_breaker' || m === 'w_upwell' || m === 'w_gate') && t > 3 && t < 19) { const u = clamp(t / 16, 0, 1), x = (hA[0] + hB[0]) / 2, y = (hA[1] + hB[1]) / 2 + 8; water(g, [[J.hip.x + F * 34, -3], [x + F * 18, (y - 3) / 2], [x, y]], 6 + u * 8, t, m === 'w_gate' && t > 11 ? I : W, 0); return; }
  if (m === 'w_tide' && t > 5) { // the whole floor stands up at once, tallest on the tick it strikes, running away from her on both sides
    const e = t < 14 ? clamp((t - 5) / 9, 0, 1) : clamp((27 - t) / 13, 0, 1); if (e > 0.08) for (let i = 0; i < 12; i++) { const d = i % 2 ? 1 : -1, n = i >> 1, x = f.x + d * (92 + n * 122 + t * 3), h = 62 * e * (0.72 + hash(i * 3.7) * 0.5); if (Math.abs(x) < 740) surf(g, x, 132, h, d, t + i, W); } return;
  }
  if (m === 'w_river' && t > 7 && t < 40) { water(g, ringPts(cx, cy + 6, 62, 24, T * 0.4 * F, 4.4 * F, 18), 9, t, E); return; }
  if (f.res && f.res.w > 0) { // still holding a caught blow
    const x = hA[0] + F * 6, y = hA[1] - 2; water(g, ringPts(x, y, 15, 14, T * 0.6 * F, 4.7 * F, 12), 6.5, t); if (f.res.we) bolt(g, x - 10, y - 5, x + 10, y + 6, T, 2, BOLT, 1); else dot(g, x, y, 3.6, W.foam, W.rim, 1); }
}

// ───────────────────────── events ─────────────────────────
const DROPS = [W.mid, W.light, W.foam], CHIPS = [I.mid, I.light, I.foam];
const spray = (fx, x, y, n, dir, spread, speed, size = 4, more) => fx.burst('splash', x, y, { n, dir, spread, speed, size, color: DROPS, ...more });
function onEvent(e, s, fx) {
  switch (e.e) {
    case 'w_splash': { const n = e.n || 1, low = Math.max(-140, Math.min(-4, e.y)), d = e.vx ? (e.vx > 0 ? 65 : 115) : 90; spray(fx, e.x, low, 5 + n * 5, d, 120, 3.6 + n * 1.1, 4 + n * 0.5); fx.ring(e.x, 0, { r0: 6, r1: 24 + n * 12, life: 12 + n * 2, color: W.light, w: 3, flat: 0.8 }); break; }
    case 'w_part': for (const d of [130, 50]) spray(fx, e.x + e.dir * 14, e.y, 12, d, 40, 7, 5); spray(fx, e.x + e.dir * 18, -60, 8, 90, 60, 8, 5); fx.shake(0.2); break;
    case 'w_pour': fx.ring(e.x, 0, { r0: 4, r1: 22 + e.n * 10, life: 12, color: e.ice ? I.light : W.light, w: 3, flat: 0.82 }); break;
    case 'w_home': spray(fx, e.x, e.y - 10, 5 + e.u * 2, 90, 200, 3, 4); fx.ring(e.x, e.y - 14, { r0: 44, r1: 14, life: 12, color: W.light, w: 4 }); break;
    case 'w_call': fx.ring(e.x, -1, { r0: 78, r1: 18, life: 14, color: W.light, w: 3, flat: 0.8 }); break;
    case 'w_drip': for (let i = 0; i < (e.n || 1); i++) fx.burst('drop', e.x + i * 8 - 4, e.y, { n: 1, dir: 270, spread: 4, speed: 2.4, size: 5, color: [W.light], life: 24 }); break;
    case 'w_boil': fx.burst('steam', e.x, Math.min(-10, e.y), { n: 6 + e.n * 3, dir: 90, spread: 80, speed: 2.4, size: 13, color: [M[2], R.bone[5]] }); fx.burst('drop', e.x, Math.min(-8, e.y), { n: 6, spread: 200, speed: 5 }); break;
    case 'w_bubble': spray(fx, e.x, -3, 3, 90, 60, 3.2, 3, { life: 18 }); fx.ring(e.x, 0, { r0: 3, r1: 20, life: 12, color: W.foam, w: 2.4, flat: 0.8 }); break;
    case 'w_swirl': for (let i = 0; i < 3; i++) fx.ring(e.x, -1, { r0: 46 - i * 13, r1: 10, life: 12 + i * 3, color: [W.foam, W.light, W.mid][i], w: 4, flat: 0.74 }); spray(fx, e.x, -6, 14, e.dir > 0 ? 30 : 150, 40, 7, 5); break;
    case 'w_frost': case 'w_snap': { const w = e.w || 60, y = Math.min(-8, e.y); fx.burst('frost', e.x, y, { n: 8 + w / 12, speed: w / 40, size: 5, color: CHIPS }); fx.burst('shard', e.x, y, { n: 4 + w / 40, speed: 3, size: 5, color: CHIPS }); const m = e.e === 'w_snap' ? 8 : 5; // rays of ice that shoot in and stop
      { for (let i = 0; i < m; i++) { const a = (i / m) * TAU + 0.2, c = Math.cos(a), q = Math.sin(a); fx.streak([[e.x + c * w * 0.62, Math.min(0, e.y + q * w * 0.62)], [e.x + c * w * 0.4, Math.min(0, e.y + q * w * 0.4)], [e.x + c * w * 0.16, Math.min(0, e.y + q * w * 0.16)]], { color: i % 2 ? I.light : I.foam, w: m, life: 9 }); } if (m > 5) fx.shake(0.15); } break; }
    case 'w_pin': fx.burst('shard', e.x, -6, { n: 10, dir: 90, spread: 150, speed: 4, size: 6, color: CHIPS }); fx.ring(e.x, 0, { r0: 30, r1: 12, life: 10, color: I.foam, w: 4, flat: 0.75 }); break;
    case 'w_rise': fx.burst('shard', e.x, -8, { n: 12, dir: 90, spread: 110, speed: 6.5, size: 7, color: CHIPS }); fx.burst('frost', e.x, -e.h, { n: 8, speed: 2, size: 5, color: CHIPS }); fx.ring(e.x, 0, { r0: 14, r1: 60, life: 13, color: I.light, w: 4, flat: 0.8 }); fx.shake(0.22); break;
    case 'w_melt': spray(fx, e.x, -8, 16, 90, 170, 4.5, 5); fx.burst('drop', e.x, e.y, { n: 12, dir: 270, spread: 60, speed: 2.4, size: 5, color: DROPS }); break;
    case 'w_shatter': for (let i = 0; i < 4; i++) fx.burst('shard', e.x, e.y - e.h * 0.4 + (e.h * i) / 4, { n: 6, spread: 360, speed: 6, size: 10, color: CHIPS }); fx.ring(e.x, e.y, { r0: 10, r1: 74, life: 11, color: I.foam, w: 5 }); fx.shake(0.32); break;
    case 'w_chip': fx.burst('shard', e.x, Math.min(-4, e.y), { n: 5, dir: e.vx > 0 ? 140 : e.vx < 0 ? 40 : 90, spread: 130, speed: 4, size: 6, color: CHIPS }); break;
    case 'w_slide': fx.burst('shard', e.x - e.dir * 24, -6, { n: 8, dir: e.dir > 0 ? 160 : 20, spread: 40, speed: 5, size: 6, color: CHIPS }); break;
    case 'w_skim': if (e.z) fx.burst('shard', e.x, -4, { n: 3, dir: e.dir > 0 ? 150 : 30, spread: 40, speed: 4, size: 5, color: CHIPS }); else spray(fx, e.x, -4, 5, e.dir > 0 ? 145 : 35, 36, 5.4, 4.4); break;
    case 'w_loose': { const l = r2(e.vx, e.vy) || 1; fx.streak([[e.x - (e.vx / l) * 26, e.y - (e.vy / l) * 26], [e.x, e.y], [e.x + (e.vx / l) * 34, e.y + (e.vy / l) * 34]], { color: I.foam, w: 7, life: 8 }); fx.burst('drop', e.x, e.y, { n: 4, spread: 200, speed: 3 }); break; }
    case 'w_dew': for (let i = 0; i < 9; i++) fx.burst('drop', e.x + (i - 4) * e.w * 0.11, e.y - 20 + (i % 3) * 24, { n: 1, dir: 270, spread: 8, speed: 3, size: 5, color: DROPS }); break;
    case 'w_breathe': fx.burst('steam', e.x + e.dir * 24, e.y, { n: 10, dir: e.dir > 0 ? 0 : 180, spread: 50, speed: 7, size: 13, color: M, life: 30 }); break;
    case 'w_flicker': for (let i = 0; i < 3; i++) fx.bolt(e.x - 80 + i * 60, e.y - 40 + i * 20, e.x - 20 + i * 50, e.y + 30 - i * 24, { color: BOLT, w: 2, life: 9 }); break;
    case 'w_roar': spray(fx, e.x + e.dir * 50, -40, 16, e.dir > 0 ? 40 : 140, 60, 7, 6); fx.shake(0.35); break;
    case 'w_turn': fx.ring(e.x, e.y, { r0: 10, r1: 46, life: 11, color: W.foam, w: 5 }); fx.streak(ringPts(e.x, e.y, 32, 30, -1.6, 4.4 * (e.dir || 1), 10), { color: W.light, w: 9, life: 11 }); spray(fx, e.x, e.y, 12, e.dir > 0 ? 40 : 140, 90, 6); break;
    case 'w_catch': fx.ring(e.x, e.y, { r0: 64, r1: 18, life: 13, color: e.el === 'bolt' ? BOLT : W.foam, w: 3 }); for (let i = 0; i < 2; i++) fx.streak(ringPts(e.x, e.y, 46 - i * 12, 46 - i * 12, i * 3, 4.2, 12), { color: i ? W.mid : W.light, w: 10, life: 13 }); if (e.el === 'bolt') for (let i = 0; i < 3; i++) fx.bolt(e.x - 40, e.y - 30 + i * 30, e.x + 40, e.y + 20 - i * 24, { color: BOLT, w: 2.4, life: 12 }); spray(fx, e.x, e.y, 12, 90, 360, 5); fx.shake(0.2); break;
    case 'w_heal': fx.burst('drop', e.x, e.y + 30, { n: 3, dir: 90, spread: 50, speed: 2.6, size: 3.4, grav: -0.04, color: [W.foam, W.light] }); break;
    case 'w_echo': fx.ring(e.x, Math.min(-6, e.y), { r0: 50, r1: 8, life: 11, color: E.foam, w: 5 }); break;
    case 'w_tide': for (let i = 0; i < 14; i++) spray(fx, e.x + (i - 6.5) * 44, -4, 4, 90, 70, 6, 5); fx.shake(0.5); break;
    case 'w_quiet': for (let i = 0; i < 18; i++) fx.burst('frost', (i - 8.5) * 72, -14 - hash(i) * 120, { n: 3, speed: 0.7, size: 7, life: 34, color: CHIPS }); fx.ring(e.x, -50, { r0: 30, r1: 520, life: 15, color: I.foam, w: 4 }); fx.shake(0.25); break;
    case 'w_quiet2': fx.ring(e.x, -40, { r0: 30, r1: 640, life: 15, color: I.foam, w: 5 }); for (let i = 0; i < 14; i++) fx.burst('shard', (i - 6.5) * 92, -8, { n: 4, dir: 90, spread: 90, speed: 8.5, size: 10, color: CHIPS }); fx.shake(0.7); break;
    case 'hit': case 'block': if (e.el === 'water') spray(fx, e.x, e.y, e.e === 'hit' ? 14 : 7, e.dir > 0 ? 30 : 150, 100, 6.5, 5); else if (e.el === 'ice') fx.burst('shard', e.x, e.y, { n: e.e === 'hit' ? 11 : 6, dir: e.dir > 0 ? 30 : 150, spread: 110, speed: 6.5, size: 8, color: CHIPS }); break;
    default:
  }
}
/** small drops thrown off by moving hands: never more than a few, always falling */
function during(f, s, fx, t, J) {
  const m = f.m, k = Math.round(t); if (!m || m[0] !== 'w' || m[1] !== '_') return;
  if ((m === 'w_lash' && k > 3 && k < 9) || (m === 'w_wheel' && k > 3 && k < 21 && k % 2) || (m === 'w_breaker' && k > 12 && k < 20) || (m === 'w_reach' && k > 14 && k < 34 && k % 2)) fx.burst('drop', J.haB.x, J.haB.y, { n: 1, dir: hash(k) * 360, spread: 40, speed: 2.6, size: 3.6, color: DROPS });
  if (m === 'w_palm' && k === 7) spray(fx, (J.haA.x + J.haB.x) / 2 + J.face * 8, (J.haA.y + J.haB.y) / 2, 7, J.face > 0 ? 0 : 180, 60, 5, 4);
  if ((m === 'w_snap' || m === 'w_quiet') && k > 3 && k < 12 && k % 2) fx.burst('frost', J.haA.x, J.haA.y, { n: 1, speed: 1, size: 4, color: CHIPS });
  if ((m === 'w_needles' || m === 'w_hush') && k > 4 && k < 14 && k % 2) fx.burst(m === 'w_hush' ? 'steam' : 'frost', J.haA.x, J.haA.y - 6, { n: 1, dir: 90, speed: 1.4, size: m === 'w_hush' ? 7 : 4, color: m === 'w_hush' ? M : CHIPS, life: 22 });
}

export default {
  id: 'water', palette: PAL,
  build: { scale: 1.05, limb: 8.6, torso: 14.4, head: 9, neck: 6.4 },
  body: { legs: 'cloth', top: 'cloth2', sleeve: 0, shoes: 'dark', sash: null, loose: 1.42, hair: HAIR, style: 'parted' },
  poses, back, garment, aura, objects, onEvent, during,
};
