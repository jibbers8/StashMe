// The look of ILO: a narrow upright spiral, bare feet that cross, one palm always at eye height towards the foe, and cloth
// that tells you how fast he is going before the gauge does.
// Drawn for the pixel grid (docs/PIXEL.md): wind is short curved dashes of one or two art pixels that travel with gaps between
// them and shed torn crumbs behind, plotted on the grid itself so they never blur. Things fade by losing dashes, not by going
// transparent. Cloth is painted in flat mid-tones: the pixel pass adds the folds.
import { ribbon, flame, bolt, dot, hash, TAU } from '../draw.js';
import { curl } from '../fx.js';

// the air ramp, shadow to light, and the few extras Ilo uses
const A0 = '#2e2850', A1 = '#54488a', A2 = '#8475c0', A3 = '#b6a7e4', A4 = '#e2dbfa';
const LINEN = '#e4d9c0', CORD = '#efbd5b', CORD2 = '#a35a2c', LIT = '#fdf6e3'; // undyed tunic, and one warm thread that ties hair, waist and ankles together
const PAL = { skin: '#f0b98d', cloth: A2, cloth2: LINEN, dark: A0, accent: CORD, glow: A4 };
const HAIR = '#38323f';
/** [light, mid, shadow] for wind, by what it carries */
const TINT = { '': [LIT, A3, A1], heat: ['#ffea8c', '#ee672c', '#7c1c28'], cold: ['#d3f0fa', '#8cc0e6', '#4b7fc0'], wet: ['#c4f4de', '#38a7b0', '#154468'], sand: ['#fde59a', '#d18b38', '#6e382b'], charge: ['#fdf6e3', '#cfe3ff', '#5b7cff'] };
const tint = (el) => TINT[el] || TINT[''];
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
const speed = (f) => Math.sqrt((f.vx || 0) ** 2 + (f.vy || 0) ** 2);
const on = (t, n = 3) => Math.floor(t / n) * n; // hold a drawing for n ticks, like hand-made frames
/** how much of an object is left, 0..1: birth over `inn` ticks, death over `out` */
const life = (o, inn = 6, out = 40) => Math.min(clamp(o.t / inn, 0, 1), o.life ? clamp((o.life - o.t) / out, 0, 1) : 1);

// ───────────────────────── grid pens ─────────────────────────
const PX = 1.25, snap = (v) => Math.round(v / PX) * PX;
/** adds one square of n art pixels to the current path */
const cell = (g, x, y, n) => { const s = n * PX, o = (n >> 1) * PX; g.rect(snap(x) - o, snap(y) - o, s, s); };
/** walks a polyline and stamps squares of size(u) art pixels along it: a hard pixel stroke */
function plot(g, pts, size, c, dy = 0) {
  let L = 0; for (let i = 1; i < pts.length; i++) L += Math.sqrt((pts[i][0] - pts[i - 1][0]) ** 2 + (pts[i][1] - pts[i - 1][1]) ** 2); if (L < PX) return;
  g.fillStyle = c; g.beginPath(); let run = 0;
  for (let i = 1; i < pts.length; i++) {
    const [x0, y0] = pts[i - 1], [x1, y1] = pts[i], l = Math.sqrt((x1 - x0) ** 2 + (y1 - y0) ** 2), n = Math.max(1, Math.ceil(l / PX));
    for (let k = 0; k < n; k++) { const u = k / n, z = size((run + l * u) / L); if (z > 0) cell(g, x0 + (x1 - x0) * u, y0 + (y1 - y0) * u + dy, z); } run += l;
  }
  g.fill();
}
/** a dash of wind: torn crumbs, a thin tail, a two-pixel front, and one shadow pixel under it so it reads on pale stages too */
const dash = (g, pts, C, w = 2) => { const n = (u) => (u < 0.05 ? 1 : u < 0.13 ? 0 : u < 0.2 ? 1 : u < 0.27 ? 0 : u > 0.55 ? w : Math.max(1, w - 1)); plot(g, pts, n, C[2], PX); plot(g, pts, n, C[0]); };
const thin = (g, pts, c, w = 1) => plot(g, pts, () => w, c);
const arc = (x, y, rx, ry, a0, a1, n = 9) => { const P = []; for (let i = 0; i <= n; i++) { const a = a0 + ((a1 - a0) * i) / n; P.push([x + Math.cos(a) * rx, y + Math.sin(a) * ry]); } return P; };
/** a chunky arrow head pointing along (ux, uy): the mark that says "this way" from across the room */
function arrow(g, x, y, ux, uy, s, C, w = 2) {
  const p = (a, b) => [x + ux * a - uy * b, y + uy * a + ux * b], P = [p(-s * 0.8, -s), p(0, 0), p(-s * 0.8, s)];
  for (const [a, b] of [[-PX, 0], [PX, 0], [0, -PX], [0, PX]]) plot(g, P.map((q) => [q[0] + a, q[1] + b]), () => w, C[2]); plot(g, P, () => w, C[0]); // a full contour: it has to read on any stage
}

// ───────────────────────── poses ─────────────────────────
// Hips stay near 48 whatever the feet do. tw: which shoulder leads. The chest looks at the foe while the feet go elsewhere.
const poses = {
  stand: { hip: [0, 49], lean: 2, head: 0, fA: [12, 0], fB: [-10, 0], hA: [31, 86], hB: [13, 60], tw: 0.3, gA: 'open', gB: 'open' },
  a_ready: { hip: [0, 49], lean: 2, head: 0, fA: [12, 0], fB: [-10, 0], hA: [31, 86], hB: [13, 60], tw: 0.3 },
  a_walkA: { hip: [2, 48], lean: 3, fA: [-5, 0], fB: [13, 0], hA: [32, 85], hB: [6, 60], tw: 0.55 },
  a_walkB: { hip: [2, 48], lean: 3, fA: [17, 0], fB: [-6, 0], hA: [32, 88], hB: [16, 54], tw: 0.2 },
  a_curl: { hip: [5, 45], lean: 15, head: -8, fA: [-9, 0], fB: [23, 0], hA: [33, 76], hB: [-20, 66], tw: 0.95, eB: -1 },
  a_curlBack: { hip: [-5, 46], lean: -7, head: 4, fA: [13, 0], fB: [-19, 0], hA: [27, 80], hB: [18, 64], tw: 0.05 },
  a_slip: { hip: [3, 39], lean: 26, head: -22, fA: [-14, 0], fB: [24, 0], hA: [27, 50], hB: [-22, 72], tw: 1, eB: -1 },
  a_spiralUp: { hip: [1, 53], lean: 2, head: -14, fA: [7, 25], fB: [-5, 4], hA: [10, 106], hB: [-10, 60], tw: 0.8, aB: -50 },
  a_drop: { hip: [0, 52], lean: 0, head: 12, fA: [4, 5], fB: [-3, 18], hA: [10, 108], hB: [-12, 104], tw: 0.5, aA: -55 },
  a_glide: { hip: [0, 47], lean: 50, head: -38, fA: [-34, 34], fB: [-40, 45], hA: [44, 72], hB: [-10, 88], tw: 0.55, eB: -1, aA: -60, aB: -60 },
  a_fly: { hip: [0, 47], lean: 68, head: -50, fA: [-42, 36], fB: [-36, 28], hA: [52, 58], hB: [-6, 40], tw: 0.2, gA: 'spear', aA: -65, aB: -60 },
  a_floatA: { hip: [0, 50], lean: -6, head: 8, fA: [9, 14], fB: [-3, 25], hA: [31, 84], hB: [-30, 82], tw: 0.5, gA: 'open', aA: -45 },
  a_floatB: { hip: [0, 52], lean: 3, head: -4, fA: [4, 24], fB: [-6, 12], hA: [30, 72], hB: [-31, 74], tw: 0.5, aB: -45 },

  // palms
  a_coil: { hip: [-4, 46], lean: -3, head: 2, fA: [14, 0], fB: [-8, 0], hA: [5, 74], hB: [-16, 63], tw: 0.9, eB: -1 },
  a_palm: { hip: [7, 45], lean: 11, head: -4, fA: [21, 0], fB: [-14, 0], hA: [10, 58], hB: [50, 77], tw: 0.98, gA: 'open', gB: 'palm' },
  a_palmOut: { hip: [8, 45], lean: 8, head: -2, fA: [21, 0], fB: [-12, 0], hA: [20, 62], hB: [48, 83], tw: 0.85, gB: 'palm' },
  a_point: { hip: [-1, 49], lean: -3, fA: [11, 0], fB: [-12, 0], hA: [38, 88], hB: [-8, 72], tw: 0, gA: 'spear', eB: -1 },
  a_flick: { hip: [4, 47], lean: 5, head: -2, fA: [-6, 0], fB: [14, 0], hA: [-12, 88], hB: [44, 86], tw: 0.95, gA: 'open', gB: 'spear' },
  a_waitPalm: { hip: [-4, 48], lean: -5, head: 2, fA: [9, 0], fB: [-11, 0], hA: [31, 84], hB: [18, 60], tw: 0.1, gA: 'palm', gB: 'open' },
  a_waitPalm2: { hip: [-6, 47], lean: -9, head: 6, fA: [-4, 0], fB: [10, 0], hA: [20, 88], hB: [24, 58], tw: 0.75, gA: 'palm', gB: 'palm' },

  // whirling kicks: the far leg cuts through, the body turns under it, the near leg follows
  a_pinTuck: { hip: [2, 50], lean: 14, head: -8, fA: [12, 14], fB: [4, 22], hA: [17, 66], hB: [6, 62], tw: 0.8, eB: -1 },
  a_pinOpen: { hip: [2, 52], lean: -26, head: 18, fA: [-7, 9], fB: [50, 58], hA: [-20, 98], hB: [-40, 62], tw: 1, gA: 'open', gB: 'spear', aA: -50, aB: 70 },
  a_pinTurn: { hip: [3, 54], lean: 2, head: 0, fA: [17, 24], fB: [-38, 44], hA: [28, 90], hB: [-29, 88], tw: 0.5, aA: -30, aB: -50 },
  a_pinOpen2: { hip: [4, 50], lean: -22, head: 16, fA: [52, 50], fB: [-7, 10], hA: [6, 98], hB: [-38, 70], tw: 0.05, gB: 'spear', aA: 74, aB: -50 },
  a_sweepIn: { hip: [-3, 27], lean: 30, head: -18, fA: [16, 0], fB: [-22, 0], hA: [28, 34], hB: [-24, 56], tw: 0.7, kB: -1 },
  a_sweep: { hip: [-5, 22], lean: 24, head: -18, fA: [-6, 0], fB: [43, 3], hA: [-18, 8], hB: [-26, 62], tw: 1, gB: 'spear' },
  a_sweepOut: { hip: [-2, 24], lean: 26, head: -14, fA: [9, 0], fB: [-44, 4], hA: [30, 40], hB: [14, 8], tw: 0.3 },

  // shaping
  a_gather: { hip: [0, 45], lean: 4, head: 14, fA: [-5, 0], fB: [10, 0], hA: [12, 64], hB: [-8, 58], tw: 0.5, eA: 1, eB: -1, bow: 8 },
  a_open: { hip: [0, 50], lean: -8, head: -16, fA: [8, 0], fB: [-8, 0], hA: [34, 90], hB: [-35, 88], tw: 0.5, gA: 'palm', gB: 'palm' },
  a_spent: { hip: [-1, 39], lean: 26, head: 22, fA: [11, 0], fB: [-12, 0], hA: [18, 40], hB: [4, 38], tw: 0.4, bow: 12 },
  a_drawIn: { hip: [-5, 46], lean: -4, head: -2, fA: [17, 0], fB: [-6, 0], hA: [18, 66], hB: [-28, 74], tw: 0.75, gB: 'open' },
  a_drawOut: { hip: [5, 45], lean: 9, head: -4, fA: [20, 0], fB: [-14, 0], hA: [46, 84], hB: [-24, 60], tw: 0.05, gA: 'open' },
  a_pull: { hip: [-7, 43], lean: -14, head: 4, fA: [18, 0], fB: [-14, 0], hA: [17, 68], hB: [9, 56], tw: 0.4, gA: 'claw', gB: 'claw' },
  a_beckon: { hip: [-2, 48], lean: -5, head: -4, fA: [-6, 0], fB: [11, 0], hA: [23, 97], hB: [-28, 62], tw: 0.2, gA: 'open' },
  a_press: { hip: [2, 36], lean: 16, head: -8, fA: [19, 0], fB: [-14, 0], hA: [30, 44], hB: [23, 40], tw: 0.45, gA: 'palm', gB: 'palm' },
  a_twirl: { hip: [0, 50], lean: 0, head: -8, fA: [-6, 0], fB: [8, 0], hA: [17, 101], hB: [-16, 98], tw: 0.9, gA: 'open', gB: 'open' },
  a_scoop: { hip: [-2, 33], lean: 22, head: -18, fA: [19, 0], fB: [-15, 0], hA: [28, 26], hB: [16, 28], tw: 0.55, kB: -1, gA: 'open', gB: 'open' },
  a_raise: { hip: [2, 50], lean: -4, head: -16, fA: [10, 0], fB: [-9, 0], hA: [25, 104], hB: [15, 99], tw: 0.35, gA: 'palm', gB: 'palm' },
  a_reap: { hip: [-3, 47], lean: -5, fA: [-6, 0], fB: [13, 0], hA: [16, 60], hB: [-24, 92], tw: 0.9, eB: -1, gB: 'spear' },
  a_reapOut: { hip: [6, 45], lean: 15, head: -10, fA: [21, 0], fB: [-13, 0], hA: [-20, 64], hB: [52, 60], tw: 1, gB: 'spear' },
  a_heaven: { hip: [0, 51], lean: 0, head: -18, fA: [4, 0], fB: [-4, 0], hA: [14, 107], hB: [-9, 58], tw: 0.3, gA: 'spear', gB: 'palm' },
  a_spiralDown: { hip: [-6, 32], lean: 20, head: -8, fA: [-8, 0], fB: [16, 0], hA: [-20, 50], hB: [-26, 36], tw: 1, eA: -1 },
  a_heave: { hip: [9, 42], lean: 20, head: -14, fA: [26, 0], fB: [-20, 0], hA: [50, 78], hB: [48, 66], tw: 0.5, gA: 'palm', gB: 'palm' },
  a_hush: { hip: [0, 51], lean: 0, head: 10, fA: [6, 0], fB: [-6, 0], hA: [13, 80], hB: [9, 56], tw: 0.4, gA: 'spear', gB: 'palm' },

  // holding on
  a_holdA: { hip: [2, 45], lean: -8, head: 2, fA: [15, 0], fB: [-11, 0], hA: [31, 72], hB: [27, 60], tw: 0.3, gA: 'claw', gB: 'claw' },
  a_holdB: { hip: [-2, 45], lean: 8, head: 0, fA: [-9, 0], fB: [13, 0], hA: [-26, 70], hB: [-29, 60], tw: 0.75, gA: 'claw', gB: 'claw' },
  a_release: { hip: [7, 45], lean: 18, head: -10, fA: [23, 0], fB: [-16, 0], hA: [46, 84], hB: [34, 60], tw: 0.7, gA: 'open', gB: 'open' },
  a_orbitA: { hip: [0, 47], lean: 24, head: -16, fA: [-18, 20], fB: [-26, 32], hA: [34, 88], hB: [28, 96], tw: 0.4, gA: 'claw', gB: 'claw' },
  a_orbitB: { hip: [0, 47], lean: 30, head: -20, fA: [-26, 26], fB: [-20, 38], hA: [36, 82], hB: [32, 92], tw: 0.7, gA: 'claw', gB: 'claw', turns: 0 },
  win: { hip: [0, 47], lean: -2, head: -8, fA: [5, 0], fB: [-6, 0], hA: [24, 88], hB: [-26, 78], tw: 0.5, gA: 'open', gB: 'open' },
  lose: { hip: [-4, 26], lean: 22, head: 30, fA: [17, 0], fB: [-20, 0], hA: [18, 26], hB: [-4, 24], tw: 0.35, bow: 12 },
};

// ───────────────────────── clothing ─────────────────────────
// four separate strips for the cape, each with a stitched hem; a mantle of pointed tabs; one warm cord at hair, waist and ankles
const STRIPS = [[-1.1, 8, 8.4, 10, 64, A1], [-0.6, 8, 8.2, 10, 47, A3], [-0.1, 8, 7.8, 9.5, 31, A2], [0.35, 7, 7.6, 9, 15, A4]]; // [place on the shoulders, points, length, width, rest angle back from straight down, colour], back to front
const LIGHTER = { [A1]: A2, [A2]: A3, [A3]: LIT, [A4]: LIT };
const leaf = (w) => (u) => w * (u < 0.62 ? 0.72 + u * 0.45 : (1 - u) * 2.63) + 1.25; // broad strip cut to a one-pixel point
/** a point u along a cloth chain, and the direction the cloth runs there */
function along(P, u) { const n = P.length - 1, q = clamp(u, 0, 0.999) * n, i = Math.floor(q), k = q - i, a = P[i], b = P[i + 1], dx = b.x - a.x, dy = b.y - a.y, l = Math.sqrt(dx * dx + dy * dy) || 1; return [a.x + dx * k, a.y + dy * k, dx / l, dy / l]; }
/** running stitch round the hem: single pixels, one step lighter than the cloth */
function stitches(g, P, w, c, side) { const S = []; for (let u = 0.42; u < 0.8; u += 0.12) { const [x, y, a, b] = along(P, u), o = side * (w(u) / 2 - 1.9); S.push([x - b * o, y + a * o]); } specks(g, S, c); }
/** behind the body: strips on their own chains, so they part and snap out straight at speed */
function back(g, J, f, t, L) {
  const s = J.s, F = J.face, k = clamp(speed(f) / 12, 0, 1), nx = J.neck.x, ny = J.neck.y;
  const v = speed(f), bx = v > 0.5 ? -f.vx / v : 0, by = v > 0.5 ? -(f.vy || 0) / v : 0, fast = v >= 8, T = on(t, 3), m = clamp(v / 9, 0, 1);
  for (let i = 0; i < STRIPS.length; i++) { // at rest they fan out behind him; with speed they swing round to stream straight away from where he is going, and stretch
    const [o, n, l, w, d, c] = STRIPS[i], q = (d * Math.PI) / 180, fl = Math.sin(T * (0.1 + m * 0.3) + i * 1.7) * (0.1 + m * 0.14), rx = -F * Math.sin(q) * (1 - m) + (bx + fl * by) * m, ry = Math.cos(q) * (1 - m) + (by + fl + (i - 1.5) * 0.17 + 0.12) * m, W = leaf(w * s);
    const P = L('cape' + i, { at: [nx + F * (o * 5 - 3) * s, ny + (1 + i * 0.7) * s], n, len: l * s * (1 + m * 0.3), wind: 1.1, grav: 0.12 - k * 0.08, damp: 0.9, stiff: 0.2 + m * 0.24, dir: [rx, ry] });
    ribbon(g, P, (u) => W(u) + 2.6, 0, A0); ribbon(g, P, W, 0, c); if (fast) ribbon(g, P.slice(-3), (u) => W(0.71 + u * 0.29), 0, i % 2 ? CORD : '#fde59a'); stitches(g, P, W, LIGHTER[c], F); // gold tips: he is going fast enough to hit twice as hard
  }
  const hx = J.crown.x - F * Math.cos(J.headA) * 5 * s, hy = J.crown.y + 2.6 * s; // tied high on the back of the head
  ribbon(g, L('hair1', { at: [hx, hy], n: 6, len: 5 * s, wind: 2.1, grav: 0.15 - k * 0.1, damp: 0.92, dir: [-F, 0.2] }), (u) => 3 * s * (1 - u * 0.55), 0, '#665b68');
  const H = L('hair0', { at: [hx, hy], n: 7, len: 5.4 * s, wind: 1.5, grav: 0.22 - k * 0.12, damp: 0.92, dir: [-F * 0.7, 0.5] });
  ribbon(g, H, (u) => 7.6 * s * Math.sin((0.22 + u * 0.72) * Math.PI) + 1.25, 0, HAIR); ribbon(g, H.slice(1, 5), (u) => 1.3 + Math.sin(u * 3.1) * 0.5, 0, '#665b68'); // one sheen line down the tail
  for (const e of [0, 1]) ribbon(g, L('knot' + e, { at: [hx, hy], n: 4, len: (3.4 + e) * s, wind: 2.4, grav: 0.16, damp: 0.9, dir: [-F, 0.6 - e] }), 1.5, 1.25, CORD); // loose ends of the hair cord
  g.fillStyle = CORD2; g.fillRect(hx - 2.5 * s, hy - 1.9 * s, 5 * s, 5 * s); g.fillStyle = CORD; g.fillRect(hx - 2.5 * s, hy - 2.5 * s, 5 * s, 2.5 * s);
}
/** in front: the mantle, which lifts from its back edge as he moves; the knotted waist cord; ankle bands; a chest fold */
function garment(g, J, f, t, L) {
  const s = J.s, F = J.face, k = clamp(speed(f) / 12, 0, 1), T = on(t, 4);
  for (const [kn, ft, far] of [[J.knA, J.ftA, 1], [J.knB, J.ftB, 0]]) { // two turns of cord above each bare foot
    const dx = kn.x - ft.x, dy = kn.y - ft.y, l = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / l, uy = dy / l, w = 3.6 * s;
    ribbon(g, [[ft.x + ux * 0.5, ft.y + uy * 0.5], [ft.x - ux * 3.4 * s, ft.y - uy * 3.4 * s]], 6 * s, 5 * s, far ? '#b97650' : PAL.skin); // bare ankle under the hem
    for (const [d, c, h] of [[0.2, far ? CORD2 : CORD, 1.5], [2.3, far ? '#6e382b' : CORD2, 1.25]]) { const x = ft.x + ux * d * s, y = ft.y + uy * d * s; ribbon(g, [[x - uy * w, y + ux * w], [x + uy * w, y - ux * w]], h * 1.3, h * 1.3, c); }
  }
  const hx = J.hip.x, hy = J.hip.y, lx = J.belly.x - hx, ly = J.belly.y - hy, ll = Math.sqrt(lx * lx + ly * ly) || 1, vx = lx / ll, vy = ly / ll, at = (a, u) => [hx + F * -vy * a * s + vx * u * s, hy + F * vx * a * s + vy * u * s];
  const tail1 = L('tie', { at: at(2.5, 1), n: 6, len: 5.2 * s, wind: 1.3, grav: 0.26 - k * 0.14, damp: 0.92, dir: [-F * 0.2, 1] }), tw = leaf(4.4 * s);
  ribbon(g, tail1, (u) => tw(u) + 1.3, 0, A2); ribbon(g, tail1, tw, 0, A3); stitches(g, tail1, tw, A2, -F); // the panel that hangs from the belt
  ribbon(g, [at(-6, 2.6), at(0, 1.4), at(6, 2.4)], 1.6, 1.6, CORD); // a cord over the dark belt, knotted in front
  for (const e of [0, 1]) ribbon(g, L('cord' + e, { at: at(4, 1.6), n: 5, len: (3 + e * 1.1) * s, wind: 1.7, grav: 0.24 - k * 0.12, damp: 0.9, dir: [-F * 0.1, 1] }), 1.4, 1.4, e ? CORD2 : CORD);
  const kq = at(4, 1.6); g.fillStyle = LIT; g.fillRect(kq[0] - 1.4, kq[1] - 1.4, 2.8, 2.8);
  const C = J.neck, w = Math.abs(J.shA.x - J.shB.x) * 0.5 + 4 * s, dx = C.x - J.belly.x, dy = C.y - J.belly.y, l = Math.sqrt(dx * dx + dy * dy) || 1, ux = dx / l, uy = dy / l; // (ux, uy) is up along the spine
  const P = (a, d) => [C.x + F * -uy * a - ux * d, C.y + F * ux * a - uy * d], up = k * 7 * s + Math.sin(T * 0.12) * s * (0.6 + k * 2); // a = towards the foe, d = down the chest
  const shape = (c, ...q) => { g.beginPath(); q.forEach((z, i) => { const e = P(z[0], z[1]); i ? g.lineTo(e[0], e[1]) : g.moveTo(e[0], e[1]); }); g.closePath(); g.fillStyle = c; g.fill(); };
  ribbon(g, [P(w * 0.5, 5 * s), P(w * 0.12, 12 * s), P(-w * 0.2, 19 * s)], 1.3, 1.3, '#978a8a'); // the tunic folds over itself
  shape(A1, [-w, 0], [w * 0.2, -2 * s], [w * 0.1, 9 * s], [-w * 0.35, 6 * s], [-w * 1.15 - up * 1.3, 14 * s - up * 1.2]);
  shape(A2, [-w * 0.35, -2 * s], [w * 1.02, 0], [w * 1.05, 11 * s - up * 0.2], [w * 0.55, 6 * s], [w * 0.1 - up * 0.4, 14.5 * s - up * 0.4], [-w * 0.25, 6 * s]);
  specks(g, [[w * 0.86, 7 * s], [w * 0.62, 4.4 * s], [w * 0.34, 7 * s - up * 0.2], [w * 0.1 - up * 0.2, 10.4 * s - up * 0.3], [-w * 0.1, 6.6 * s]].map((q) => P(q[0], q[1])), A4); // hem stitches follow the points
  shape(A3, [-w * 0.7, -2.6 * s], [w * 0.75, -2.2 * s], [w * 0.6, 1.8 * s], [-w * 0.6, 1.6 * s]); // rolled collar
}
/** his wake: thick rolls that peel off behind him. One at a walk, two at a run, three and a heel wave at double damage */
function aura(g, J, f, t) {
  const v = speed(f); if (v < 3 || f.st === 'hit' || f.st === 'down' || f.st === 'held') return;
  const k = clamp((v - 2) / 9, 0, 1), dx = f.vx / v, dy = (f.vy || 0) / v, C = BODY[''], T = on(t, 3), rows = [[26, 1], [-42, -1], [40, 1]].slice(0, v >= 8 ? 3 : v > 5.5 ? 2 : 1);
  rows.forEach(([b, q], i) => {
    if (f.ground && b > 30) { gust(g, J.hip.x - dx * 20, f.y - 7, dx, 0, 24 + 26 * k, 7, dx > 0 ? 1 : -1, C, 3.6, T); return; }
    const l = 22 + 40 * k, z = (T * 1.7 + i * 7) % 12, w = 4 + 4.5 * k, P = []; for (let j = 0; j <= 7; j++) { const u = j / 7, a = -22 - z - l * (1 - u), c = b * Math.abs(dx) + Math.sin(u * 4 + T * 0.3 + i) * 4; P.push([J.belly.x + dx * a - dy * c, J.belly.y + dy * a + Math.abs(dx) * c + dy * 0, w * Math.sin((0.08 + u * 0.8) * Math.PI)]); } solid(g, P, C, q);
  });
}

// ───────────────────────── the body of wind ─────────────────────────
// Compressed air is a thick rolled ribbon: dark edge, violet body, one bright face, and a front that curls over like a wave.
// The curl always leads, so a still frame shows the way it blows; thickness and number of rolls show how hard.
const BODY = { '': [LIT, A3, A2, A0], heat: ['#ffea8c', '#fdad3a', '#ee672c', '#7c1c28'], cold: ['#fdf6e3', '#d3f0fa', '#8cc0e6', '#154468'], wet: ['#c4f4de', '#7bd8c8', '#38a7b0', '#0e2340'], sand: ['#fde59a', '#efbd5b', '#d18b38', '#6e382b'], charge: ['#fdf6e3', '#cfe3ff', '#5b7cff', '#2e2850'] };
const bodyOf = (el) => BODY[el] || BODY[''];
const wide = (P, k, add) => (u) => Math.max(0, P[Math.round(u * (P.length - 1))][2] * k + add);
/** a path moved sideways by k of its own width */
const side = (P, k) => P.map((p, i) => { const a = P[Math.max(0, i - 1)], b = P[Math.min(P.length - 1, i + 1)], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1; return [p[0] - (dy / l) * p[2] * k, p[1] + (dx / l) * p[2] * k, p[2]]; });
/** paint a gust along P = [[x, y, width], ...]. s: which side is lit */
function solid(g, P, C, s = 1) { ribbon(g, P, wide(P, 1, 3.2), 0, C[3]); ribbon(g, P, wide(P, 1, 0), 0, C[1]); ribbon(g, side(P, -0.3 * s), wide(P, 0.32, 0), 0, C[2]); ribbon(g, side(P, 0.23 * s), wide(P, 0.42, 0.3), 0, C[0]); }
/** one rolled gust along (ux, uy), the roll starting at (x, y), with a torn scrap behind it */
function gust(g, x, y, ux, uy, len, w, s, C, turn = 4.6, ph = 0) {
  const a = Math.atan2(uy, ux), P = curl(x, y, a, len, w, s, turn, ph), b = (q, v, k) => [x + ux * q - uy * v, y + uy * q + ux * v, w * k];
  if (len > 30) solid(g, [b(-len * 1.32, s * w * 0.5, 0.1), b(-len * 1.2, s * w * 0.55, 0.34), b(-len * 1.06, s * w * 0.4, 0.1)], C, s);
  solid(g, P, C, s);
}
/** background tint: one-pixel strokes along the flow, clipped to a shape. What is behind shows between them, and they run with the wind */
function hatch(g, pts, ux, uy, c, t, o = {}) {
  let cx = 0, cy = 0, R = 0; for (const p of pts) { cx += p[0] / pts.length; cy += p[1] / pts.length; } for (const p of pts) R = Math.max(R, Math.sqrt((p[0] - cx) ** 2 + (p[1] - cy) ** 2)); const gap = (o.gap ?? 3) * PX, seg = o.seg ?? 30, T = on(t, 2) * (o.v ?? 3), fill = o.fill ?? 0.72;
  g.save(); g.beginPath(); pts.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.clip(); g.beginPath();
  for (let b = -R, i = 0; b < R; b += gap, i++) for (let a = -R - seg + ((T * (0.8 + hash(i) * 0.4) + hash(i * 3.3) * seg) % seg); a < R; a += seg) { const x = cx + ux * a - uy * b, y = cy + uy * a + ux * b, l = seg * fill * (0.7 + hash(i * 5 + 1) * 0.3); g.moveTo(x, y); g.lineTo(x + ux * l, y + uy * l); }
  g.strokeStyle = c; g.lineWidth = (o.w ?? 1) * PX; g.lineCap = 'butt'; g.stroke(); g.restore();
}
/** the same for round things: broken strokes running round a centre */
function whorl(g, x, y, rx, ry, r0, c, t, o = {}) { const gap = (o.gap ?? 4) * PX, T = on(t, 2) * (o.v ?? 0.05); for (let r = r0; r < rx - 2; r += gap) { const n = Math.max(2, Math.round(r / 16)), q = r / rx; for (let i = 0; i < n; i++) { const a = (i / n) * TAU + T * (1.3 - q * 0.6) + hash(r) * 6; ribbon(g, arc(x, y, r, ry * q, a, a + ((o.fill ?? 0.62) * TAU) / n, Math.max(3, Math.round(r / 9))), PX * (o.w ?? 1), PX * (o.w ?? 1), c); } } }
// what the wind finds on the ground: per stage, and per floor cell when something has been spilled there
const LITTER = [['#e2d0a8', '#bfa98c', '#70605f'], ['#c4f4de', '#fdf6e3', '#1f7391'], ['#fdad3a', '#988375', '#38323f'], ['#8dba50', '#cfe07a', '#2a5c42']], SPILL = { 1: ['#c4f4de', '#7bd8c8', '#154468'], 2: ['#fdf6e3', '#d3f0fa', '#4b7fc0'], 3: ['#ffea8c', '#ee672c', '#7c1c28'], 5: ['#fde59a', '#efbd5b', '#a35a2c'] };
const cellAt = (s, x) => (s && s.fl ? s.fl[clamp(Math.floor((x + 640) / 20), 0, 63)] : 0);
const litter = (s, x) => SPILL[cellAt(s, x)] || LITTER[((s && s.stage) || 0) % 4];
/** one carried scrap: grit and drops are squares with a dark foot, leaves on the Terrace are slips that flutter */
function scrap(g, x, y, C, n, i, t, leaf) { x = snap(x); y = snap(y); const w = n * PX, h = leaf ? ((t >> 2) + i) % 3 ? PX : w : w, W = leaf ? w * 1.7 : w; g.fillStyle = C[2]; g.fillRect(x, y + h, W, PX); g.fillStyle = C[i % 2]; g.fillRect(x, y, W, h); }
/** scraps flying along (ux, uy) through an L by W box */
function carried(g, s, x, y, ux, uy, L, W, t, n, v, k = 1) { const T = on(t, 2), leaf = s && s.stage === 3; for (let i = 0; i < n; i++) { if (hash(i * 8.3) > k) continue; const u = ((T * v * (0.8 + hash(i * 2.7) * 0.5)) / L + hash(i * 5.9)) % 1, b = (hash(i * 3.1) - 0.5) * W * 0.9 + Math.sin(u * 9 + i) * 5, a = (u - 0.5) * L, px = x + ux * a - uy * b, py = y + uy * a + ux * b; if (py < -2) scrap(g, px, py, litter(s, px), 2 + (i % 3 === 0), i, T, leaf); } }
/** what stands in the wind: air piles up behind people and loose things, rocks drag a trail of dust, flames lie over */
function shoved(g, s, inside, ux, uy, r, C, t) {
  if (!s || !s.f) return; const T = on(t, 3);
  const pile = (x, y, h) => { const P = []; for (let i = 0; i <= 6; i++) { const q = (i / 6 - 0.5) * 2, b = q * h * 0.62, a = -h * 0.42 - (1 - q * q) * h * 0.2; P.push([x + ux * a - uy * b, y + uy * a + ux * b, (1 - q * q) * (3.5 + 5 * r) + 1]); } solid(g, P, C, 1); };
  for (const f of s.f) if (f.st !== 'down' && inside(f.x, f.y - 46)) pile(f.x, f.y - 48, 52);
  for (const q of s.o) { const m = String(q.k); if (q.dead || m.startsWith('a_') || !inside(q.x, q.y)) continue; const v = q.vx * ux + q.vy * uy; if (v < 0.6) continue; const h = Math.min(q.h, q.w, 60); pile(q.x, q.y, h + 8); if (q.y + q.h / 2 > -24) for (let i = 0; i < 4; i++) { const D = litter(s, q.x), z = 7 - i * 1.3; dot(g, q.x - ux * (h * 0.5 + 8 + i * 11), -z * 0.8 - ((T / 3 + i) % 2) * 2, z, D[1]); dot(g, q.x - ux * (h * 0.5 + 10 + i * 11), -z - 1, z * 0.6, D[0]); } }
  if (s.fl) for (let c = 0; c < 64; c++) if (s.fl[c] === 3) { const x = c * 20 - 630; if (inside(x, -14)) { const l = (22 + 22 * r) * ux, h = 13 + hash(c + T) * 9; g.fillStyle = FIRE[1]; g.beginPath(); g.moveTo(x - 7, 0); g.lineTo(x + 8, 0); g.lineTo(x + l, -h); g.closePath(); g.fill(); g.fillStyle = FIRE[2]; g.beginPath(); g.moveTo(x - 3, 0); g.lineTo(x + 5, 0); g.lineTo(x + l * 0.62, -h * 0.66); g.closePath(); g.fill(); } }
}
/** wind goes round solid things: leave them uncovered, so a rock being dragged stays in plain sight */
function around(g, s, inside, draw) {
  g.save(); if (s && s.o) for (const q of s.o) if (!q.dead && !String(q.k).startsWith('a_') && q.hp > 0 && inside(q.x, q.y)) { const w = q.w / 2 + 3, h = q.h / 2 + 3; g.beginPath(); g.rect(q.x - 3000, q.y - 3000, 6000, 6000); if (Math.abs(q.w - q.h) < 12) arc(q.x, q.y, w, h, 0, TAU, 14).forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); else g.rect(q.x - w, q.y - h, w * 2, h * 2); g.closePath(); g.clip('evenodd'); }
  draw(); g.restore();
}
/** a stream: open and torn where it starts, both banks running into one thick rounded front where it ends. Rolls travel inside */
function stream(g, x, y, ux, uy, L, W, r, grow, k, C, t) {
  const T = on(t, 3), H = L / 2, end = -H + L * grow, h = W / 2, at = (a, b, w) => [x + ux * a - uy * b, y + uy * a + ux * b, w], nose = Math.min(h * 0.8, (end + H) * 0.5), th = (3 + 5.5 * r) * (0.4 + 0.6 * k), wav = (a, q) => Math.sin(a * 0.045 - T * 0.24 + q) * 2.2;
  const lane = [at(-H, -h * 0.3), at(-H + L * 0.1, -h * 0.55), at(-H + L * 0.05, -h), at(end - nose, -h), at(end - nose * 0.3, -h * 0.7), at(end, 0), at(end - nose * 0.3, h * 0.7), at(end - nose, h), at(-H + L * 0.12, h), at(-H + L * 0.16, h * 0.4)]; if (k > 0.25) { hatch(g, lane, ux, uy, C[2], t, { v: 2.4 + 5 * r, seg: 26 + 26 * r, gap: r > 0.5 ? 3 : 4 }); hatch(g, lane, ux, uy, C[1], t + 7, { v: 3 + 6 * r, seg: 60, gap: 7, fill: 0.5, w: 2 }); }
  const n = 1 + Math.round(1.4 * r + 0.3), sp = (2.2 + r * 5) / L; for (let i = 0; i < n + 1; i++) { const u = (T * sp + i / (n + 1)) % 1, z = Math.sin(clamp(u * 1.1, 0.04, 1) * Math.PI * 0.94), w = (5 + 6 * r) * (0.35 + 0.65 * z) * (0.5 + 0.5 * k), a = -H + 26 + (L - nose - 34) * u; if (a > end - 14 || k < 0.2) continue; const q = i % 2 ? 1 : -1, p = at(a, q * h * 0.24); gust(g, p[0], p[1], ux, uy, (26 + 40 * r) * Math.min(1, u * 3 + 0.25), w, q, C, 4.4, i); }
  const B = []; for (let i = 0; i <= 9; i++) { const v = i / 9, a = -H + L * 0.04 + (end - nose + H - L * 0.04) * v; B.push(at(a, -h + wav(a, 0), th * (0.12 + 0.6 * v))); } for (let i = 1; i <= 7; i++) { const q = (i / 8 - 0.5) * Math.PI; B.push(at(end - nose + Math.cos(q) * nose, Math.sin(q) * h, th * (0.72 + 0.75 * Math.cos(q)))); } for (let i = 9; i >= 0; i--) { const v = i / 9, a = -H + L * 0.1 + (end - nose + H - L * 0.1) * v; B.push(at(a, h + wav(a, 2), th * (0.12 + 0.6 * v))); }
  solid(g, B, C, 1);
}
const specks = (g, pts, c, n = 1) => { g.fillStyle = c; g.beginPath(); for (const p of pts) cell(g, p[0], p[1], n); g.fill(); };
const FIRE = ['#c0332b', '#ee672c', '#fdad3a', '#ffea8c'];
const above = (g, x, r) => { g.beginPath(); g.rect(x - r, -900, r * 2, 902); g.clip(); }; // nothing round is drawn under the floor

const objects = {
  a_lane(g, o, t, s) {
    const d = o.d, C = bodyOf(d.el), k = life(o, 3, 50), r = d.r, { ux, uy } = d, inside = (x, y) => { const a = (x - o.x) * ux + (y - o.y) * uy, b = (y - o.y) * ux - (x - o.x) * uy; return Math.abs(a) < d.L / 2 && Math.abs(b) < d.W / 2 + 26; };
    around(g, s, inside, () => stream(g, o.x, o.y, ux, uy, d.L, d.W, r, clamp(o.t / 9, 0.2, 1), k, C, t)); shoved(g, s, inside, ux, uy, r, C, t);
    carried(g, s, o.x, o.y, ux, uy, d.L, d.W, t, 6 + Math.round(8 * r), 2.6 + 5 * r, k); if (uy > -0.6) carried(g, s, o.x, -7, ux || 1, 0, Math.max(40, Math.abs(ux) * d.L), 12, t, 7, 2 + 5 * r, k); // grit racing along the floor
  },
  a_draft(g, o, t, s) {
    const k = life(o, 2, 20), C = bodyOf(o.d.el), T = on(t, 3), y0 = o.y + o.h / 2; if (o.d.el === 'heat') flame(g, o.x, y0, 56, o.h * 0.7, on(t, 4), o.id, FIRE);
    around(g, s, (x, y) => Math.abs(x - o.x) < o.w / 2 + 20 && Math.abs(y - o.y) < o.h / 2 + 20, () => stream(g, o.x, o.y, 0, -1, o.h, o.w + 8, 0.9, clamp(o.t / 6, 0.25, 1), k, C, t)); carried(g, s, o.x, o.y, 0, -1, o.h, o.w + 16, t, 12, 7, k);
    for (const q of [-1, 1]) gust(g, o.x + q * (24 - (T % 9)), -7, -q, 0, 34, 7 * k + 1, q, C, 3.4); // the floor breathes in towards it
  },
  a_crescent(g, o, t) { // a cutting edge: long thin horns, a hard bright rim, and a wake that has been sliced to ribbons
    const C = bodyOf(o.d.el), a = Math.atan2(o.vy, o.vx), c = Math.cos(a), n = Math.sin(a), at = (x, y, w) => [o.x + c * x - n * y, o.y + n * x + c * y, w], T = on(t, 3), R = 27 + (T % 6 ? 0 : 1.5);
    hatch(g, [at(2, -R * 0.86), at(-34, -R * 0.5), at(-74, 0), at(-34, R * 0.5), at(2, R * 0.86)], c, n, C[3], t, { v: -4, seg: 24, gap: 4 }); hatch(g, [at(2, -R * 0.7), at(-60, 0), at(2, R * 0.7)], c, n, C[0], t + 5, { v: -5, seg: 34, gap: 5, w: 2 }); // the cut it leaves in the air
    for (const [x, y, l] of [[-34, -11, 20], [-46, 9, 26]]) { const z = (T * 3 + y * 5) % 9; solid(g, [at(x - l - z, y * 0.8, 0.6), at(x - l * 0.4 - z, y, 5), at(x - z, y * 1.1, 0.8)], C, 1); }
    const moon = (r1, cut, x, col) => { const P = []; for (let i = 0; i <= 10; i++) { const q = (i / 10 - 0.5) * 3.7; P.push(at(Math.cos(q) * r1 - r1 * 0.35 + x, Math.sin(q) * r1)); } for (let i = 10; i >= 0; i--) { const q = (i / 10 - 0.5) * 3.7; P.push(at(Math.cos(q) * r1 * cut - r1 * 0.35 + x - r1 * (1 - cut) * 0.52, Math.sin(q) * r1 * (0.5 + cut * 0.5))); } g.beginPath(); P.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.fillStyle = col; g.fill(); };
    moon(R + 2.8, 0.36, 0, C[3]); moon(R, 0.44, 0.4, C[2]); moon(R, 0.62, 0.8, C[1]); moon(R, 0.82, 1.2, C[0]);
  },
  a_cushion(g, o, t) { // a fat pillow of air, held in by a rolled rim. The coil inside has one turn per bounce left
    const d = o.d, C = bodyOf(d.el), k = life(o, 5, 50), T = on(t, 4), z = d.sq > 0 ? [0, -0.1, 0.14, 0.2, -0.24, -0.32][Math.min(5, Math.ceil(d.sq / 2.8))] : (T / 4) % 8 < 4 ? 0.025 : -0.025, R = (o.w / 2) * clamp(0.4 + o.t / 9, 0, 1), rx = R * (1 + (d.sy ? -z : z)), ry = R * (1 + (d.sy ? z : -z));
    const rim = (q, a0, a1, w, m) => { const P = []; for (let i = 0; i <= m; i++) { const a = a0 + ((a1 - a0) * i) / m, b = q * (1 + 0.05 * Math.cos(a * 4 + T * 0.05)); P.push([o.x + Math.cos(a) * rx * b, o.y + Math.sin(a) * ry * b, w(i / m)]); } return P; };
    const all = rim(1, 0, TAU, () => 5.5, 28); if (k > 0.2) whorl(g, o.x, o.y, rx * 0.95, ry * 0.95, rx * 0.72, C[1], t, { gap: 3, v: -0.03, w: 2 }); ribbon(g, all, 8.4, 8.4, C[3]); ribbon(g, all, 5, 5, C[2]); ribbon(g, rim(1, 2.5, 5.6, (u) => Math.sin(u * 3.1) * 5 + 0.8, 14), (u) => Math.sin(u * 3.1) * 5.4 + 0.8, 0, C[0]); ribbon(g, rim(1, 0.2, 1.9, () => 2, 10), 2.4, 2.4, C[1]);
    const n = clamp(d.uses, 0, 4), P = [], m = 6 + n * 7; for (let i = 0; i <= m; i++) { const u = i / m, a = -T * 0.06 + u * n * 3.3, q = 0.1 + u * 0.135 * (n + 0.5); P.push([o.x + Math.cos(a) * rx * q, o.y + Math.sin(a) * ry * q, 3 + 3.4 * u]); } if (n) solid(g, P, C, -1);
  },
  a_hollow(g, o, t, s) { // a hole: six hooks of air pour inwards and thin out as they fall in. The dark disc is the reach
    const k = life(o, 4, 12), T = on(t, 2), C = BODY[''], R = 172 * clamp(o.t / 5, 0.3, 1); above(g, o.x, 240);
    if (k > 0.2) { whorl(g, o.x, o.y, R, R, 30, A0, t, { gap: 5, v: 0.06, fill: 0.55 }); whorl(g, o.x, o.y, R * 0.6, R * 0.6, 26, A0, t, { gap: 3, v: 0.09, fill: 0.8, w: 1.6 }); }
    for (let i = 0; i < 14; i++) { const a = i * 0.4488 + T * 0.006, P = arc(o.x, o.y, R - 3, R - 3, a, a + 0.3, 5); ribbon(g, P, 6.4, 6.4, A0); ribbon(g, P, 3, 3, A3); }
    for (let i = 0; i < 9; i++) { if (hash(i * 6.1) > k + 0.15) continue; const u = 1 - ((T * 0.03 + i / 9) % 1), a0 = i * 2.4, P = []; for (let j = 0; j <= 9; j++) { const v = j / 9, q = clamp(u + 0.36 * (1 - v), 0.13, 1.02), b = a0 + (1 - q) * 3.4; P.push([o.x + Math.cos(b) * R * q, o.y + Math.sin(b) * R * q, Math.sin(Math.min(1, v * 1.25 + 0.06) * Math.PI * 0.72) * (5 + 9 * u) + 0.8]); } solid(g, P, C, -1); }
    const L = s && s.stage === 3; for (let i = 0; i < 16; i++) { const u = 1 - ((T * 0.026 + hash(i * 3.3)) % 1), a = hash(i * 7.7) * TAU + (1 - u) * 2.6, x = o.x + Math.cos(a) * R * (0.12 + u * 0.86), y = o.y + Math.sin(a) * R * (0.12 + u * 0.86); if (y < -3) scrap(g, x, y, litter(s, x), 2 + (i % 3 === 0), i, T, L); }
    const r = on(t, 6) % 12 ? 17 : 19; dot(g, o.x, o.y, r + 7, A0); dot(g, o.x, o.y, r + 4.4, A2); dot(g, o.x - 1.4, o.y - 1.6, r + 2.6, LIT); dot(g, o.x, o.y, r, '#120d1a');
  },
  a_carousel(g, o, t, s) { // a gust that has been caught: two fat rolls chase each other round a drum, wound tighter until it lets go
    const d = o.d, C = bodyOf(d.el), T = on(t, 2), k = clamp(o.t / 6, 0.3, 1), a = (d.a * Math.PI) / 180, ux = Math.cos(a), uy = -Math.sin(a), left = clamp(1 - o.t / Math.max(1, d.n), 0, 1), W = 60 * k;
    hatch(g, arc(o.x, o.y, W, 52, 0, TAU, 24), 1, 0, C[2], t, { v: 7, seg: 34, gap: 3 });
    const turns = 2.5, m = 45, f0 = T * 0.22, Q = []; for (let i = 0; i <= m; i++) { const u = i / m, q = u * turns * TAU + f0, w = W * (0.62 + 0.42 * Math.sin((0.12 + u * 0.8) * Math.PI)); Q.push([o.x + Math.cos(q) * w, o.y + 42 - u * 84 + Math.sin(q) * 13, 5 + 6 * Math.sin((0.06 + u * 0.88) * Math.PI), Math.sin(q)]); }
    const runs = (front) => { let P = []; const out = () => { if (P.length > 2) { if (front) solid(g, P, C, -1); else { ribbon(g, P, wide(P, 0.6, 2.6), 0, C[3]); ribbon(g, P, wide(P, 0.6, 0), 0, C[2]); } } P = []; }; for (const p of Q) { if (p[3] >= -0.12 === front) P.push(p); else out(); } out(); }; runs(false); runs(true); // one ribbon wound two and a half times, dark where it passes behind
    carried(g, s, o.x, o.y, 1, 0, W * 2, 84, t, 7, 5);
    const n = 8, on1 = Math.ceil(n * left); for (let i = 0; i < n; i++) { const x = o.x + (i - (n - 1) / 2) * 9.6; g.fillStyle = A0; g.fillRect(snap(x - 4), snap(o.y - 78), PX * 6, PX * 6); g.fillStyle = i < on1 ? C[0] : A1; g.fillRect(snap(x - 4) + PX, snap(o.y - 78) + PX, PX * 4, PX * 4); } // eight pips empty until it lets go
    gust(g, o.x + ux * (72 + 14 * (1 - left)), o.y + uy * (72 + 14 * (1 - left)), ux, uy, 30, 8 + 6 * (1 - left), uy > 0 ? -1 : 1, C); // where it will go: this one swells
  },
  a_devil(g, o, t, s) { // one twisting column: a solid funnel with sashes of wind wound up it like thread on a spindle
    const d = o.d, C = bodyOf(d.el), T = on(t, 3), H = o.h * clamp(o.t / 8, 0.25, 1), y0 = o.y + o.h / 2, v = d.v < 0 ? -1 : 1, k = life(o, 4, 26), X = (u) => o.x + Math.sin(u * 4.4 - T * 0.12) * 9 * u + v * u * u * 16, Wd = (u) => (7 + 30 * Math.pow(u, 1.25)) * (0.4 + 0.6 * k), E = (q, grow = 0) => { const P = []; for (let i = 0; i <= 10; i++) { const u = i / 10; P.push([X(u) + q * (Wd(u) + grow), y0 - u * H]); } return P; };
    if (d.el === 'heat') for (let i = 0; i < 3; i++) flame(g, X(i * 0.3), y0 - i * H * 0.27, 40 + i * 20, H * 0.52, on(t, 4) + i * 11, i + o.id, FIRE, v * 8);
    const fill = (P, c) => { g.beginPath(); P.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.fillStyle = c; g.fill(); }; const top = (r) => arc(X(1), y0 - H, Wd(1) + r, 8 + r * 0.6, 0, -Math.PI, 8);
    for (const c of [-1, 1]) ribbon(g, E(c), 5.6, 5.6, C[3]); { const B = E(-1).concat(top(0).reverse(), E(1).reverse()), q = 0.32; hatch(g, B, v * Math.cos(q), -Math.sin(q), C[3], t, { v: 5, seg: 40, gap: 3, fill: 0.9 }); hatch(g, B, v * Math.cos(q), -Math.sin(q), C[2], t + 9, { v: 5, seg: 40, gap: 3, fill: 0.95, w: 2 }); } fill(arc(X(1), y0 - H, Wd(1) + 2, 9, 0, TAU, 16), C[3]); fill(arc(X(1), y0 - H + 1, Wd(1) - 3, 6, 0, TAU, 16), C[2]);
    const N = 5, rise = (T * 0.022) % (1 / N); for (let j = -1; j < N; j++) { const P = []; for (let i = 0; i <= 10; i++) { const q = i / 10, u = j / N + rise + q * 0.3, c = clamp(u, 0, 1); P.push([X(c) - v * Math.cos(q * Math.PI) * Wd(c), y0 - c * H + Math.sin(q * Math.PI) * Wd(c) * 0.24, u < -0.01 || u > 1.02 ? 0 : Math.sin(q * Math.PI * 0.86 + 0.24) * (5 + 8 * c)]); } solid(g, P, C, v); }
    ribbon(g, arc(X(1), y0 - H, Wd(1) + 1, 8, 0.1, Math.PI - 0.1, 10), 4, 4, C[0]); gust(g, X(1) + v * Wd(1), y0 - H - 2, v, -0.25, 34, 8 * k, -1, C, 4.2); // the lip throws one roll the way it walks
    const D = litter(s, o.x); for (let i = 0; i < 7; i++) { const z = 9 - Math.abs(i - 3) * 1.6 + hash(i + T) * 3; dot(g, o.x + (i - 3) * 9 - v * 4, y0 - z * 0.6, z, D[1]); dot(g, o.x + (i - 3) * 9 - v * 4 - 2, y0 - z * 0.9, z * 0.55, D[0]); } // skirt of whatever the floor is made of
    const lf = s && s.stage === 3; for (let i = 0; i < 12; i++) { const u = (T * 0.016 + hash(i * 2.9)) % 1, q = T * 0.26 * v + i * 2.2; if (Math.sin(q) < -0.2) continue; scrap(g, X(u) + Math.cos(q) * (Wd(u) + 9), y0 - u * H + Math.sin(q) * 7, d.el === 'heat' ? SPILL[3] : D, 3, i, T, lf); }
    if (d.el === 'charge') bolt(g, X(0), y0, X(0.9), y0 - H * 0.9, Math.floor(t / 3), 3.2, '#9fb8ff', 1);
  },
  a_echo(g, o, t, s) { // the way he ran, then all of that air arriving at once as one breaking wave
    const d = o.d, p = d.p, n = p.length / 2, C = BODY[''], T = on(t, 2);
    if (o.t < d.k + 4) for (let i = 0; i < n; i += 1) { const x = p[i * 2], y = p[i * 2 + 1] - 46, q = (i + Math.floor(t / 4)) % 3 ? 3 : 4.6; dot(g, x, y, q + 1.8, A0); dot(g, x, y, q, q > 4 ? LIT : A3); } // marching beads along the path
    if (d.u < 0) return; const at = (a, b, w) => [o.x + d.dx * a - d.dy * b, o.y + d.dy * a + d.dx * b, w];
    hatch(g, [at(-110, -6), at(-40, -42), at(24, -38), at(40, 0), at(24, 38), at(-40, 42), at(-96, 14)], d.dx, d.dy, A3, t, { v: 8, seg: 40 });
    for (let i = 0; i < 3; i++) { const q = at(8 - i * 6 + ((T + i * 3) % 5), (i - 1) * 27); gust(g, q[0], q[1], d.dx, d.dy, 84 - i * 9, 12 - Math.abs(i - 1) * 2, i < 2 ? 1 : -1, C); }
    const F = []; for (let i = 0; i <= 10; i++) { const q = (i / 10 - 0.5) * 2.5; F.push(at(4 + Math.cos(q) * 36, Math.sin(q) * 46, 3 + 8 * Math.cos(q * 0.9))); } solid(g, F, C, 1); carried(g, s, o.x - d.dx * 40, o.y, d.dx, d.dy, 130, 80, t, 12, 7);
  },
  a_season(g, o, t, s) { // drawn behind everybody: long slow rolls across the whole sky, all going one way
    const d = o.d, a = (d.a * Math.PI) / 180, ux = Math.cos(a), uy = -Math.sin(a), C = BODY[''], T = on(t, 3); let cx = 0, cy = -300; if (s && s.f) { cx = (s.f[0].x + s.f[1].x) / 2; cy = Math.min(s.f[0].y, s.f[1].y) - 210; }
    for (let i = 0; i < 12; i++) { const L = 1150, u = ((T * (7 + hash(i * 4.1) * 3) + hash(i * 7.7) * L) % L) - L / 2, b = ((i + 0.5) / 12 - 0.5) * (Math.abs(ux) > 0.5 ? 620 : 1000), x = cx + ux * u - uy * b, y = -230 + uy * u + ux * b; if (y < 4) gust(g, x, y, ux, uy, 90 + hash(i) * 50, 9 + hash(i * 3) * 5, i % 2 ? 1 : -1, C, 4.6, i); }
    carried(g, s, cx, -210, ux, uy, 1000, 420, t, 26, 9); shoved(g, s, () => true, ux, uy, 0.7, C, t);
    // the dial: big arrow = now, small one on the rim = next turn, pips = turns left
    dot(g, cx, cy, 32, A0); dot(g, cx, cy, 30, A3); dot(g, cx, cy, 26.5, A0); const nx = Math.cos((d.next * Math.PI) / 180), ny = -Math.sin((d.next * Math.PI) / 180);
    thin(g, [[cx - ux * 17, cy - uy * 17], [cx + ux * 14, cy + uy * 14]], LIT, 4); arrow(g, cx + ux * 20, cy + uy * 20, ux, uy, 12, [LIT, LIT, A0], 4); if (T % 20 < 14) arrow(g, cx + nx * 42, cy + ny * 42, nx, ny, 7, [A3, A3, A0], 3);
    for (let i = 0; i < 9; i++) { const x = snap(cx + (i - 4) * 9.6 - 3); g.fillStyle = A0; g.fillRect(x, snap(cy + 54), PX * 5, PX * 5); g.fillStyle = i < (d.left || 0) ? LIT : A1; g.fillRect(x + PX, snap(cy + 54) + PX, PX * 3, PX * 3); }
  },
  a_gale(g, o, t, s) { // a third of a second in which the whole stage leaves
    const d = o.d, C = BODY[''], T = on(t, 2), m = s && s.f ? (s.f[0].x + s.f[1].x) / 2 : 0, k = clamp((o.life - o.t) / 10, 0, 1), L = 1200;
    for (let i = 0; i < 13; i++) { if (hash(i * 9.7) > k + 0.05) continue; const u = ((T * 24 + hash(i * 7.7) * L) % L) - L / 2, b = ((i + 0.5) / 13 - 0.5) * 620, gy = -240 + d.uy * u + d.ux * b; if (gy < -14) gust(g, m + d.ux * u - d.uy * b, gy, d.ux, d.uy, 190, 13 + hash(i * 3) * 9, i % 2 ? 1 : -1, C, 4, i); }
    carried(g, s, m, -200, d.ux, d.uy, 1000, 400, t, 40, 22, k); shoved(g, s, () => true, d.ux, d.uy, 1, C, t);
  },
  a_dome(g, o, t) { // no air: a dark room with a hard wall. A broken ring closes on the middle; when it gets there, so does the air
    const T = o.t, R = 180 * clamp(T / 7, 0, 1) * (T > 58 ? clamp(1 - (T - 58) / 9, 0.05, 1) : 1); if (T > 68) return; above(g, o.x, 320);
    hatch(g, arc(o.x, o.y, R, R, 0, TAU, 40), 1, 0, '#1b1a33', 0, { v: 0, seg: 400, gap: 2, fill: 2 }); ribbon(g, arc(o.x, o.y, R, R, 0, TAU, 48), 9, 9, A0); ribbon(g, arc(o.x, o.y, R, R, 0, TAU, 48), 5, 5, A3); ribbon(g, arc(o.x, o.y, R + 0.6, R + 0.6, 2.6, 5.4, 24), 2.8, 2.8, LIT);
    const q = R * clamp(1 - T / 62, 0, 1); if (q > 8) for (let i = 0; i < 6; i++) { const P = arc(o.x, o.y, q, q, i * 1.047, i * 1.047 + 0.62, 7).map((p, j) => [p[0], p[1], 2 + 5 * Math.sin((j / 7) * 3)]); solid(g, P, BODY[''], 1); }
    const P = []; for (let i = 0; i < 14; i++) { const a = hash(i * 2.3) * TAU, r = Math.sqrt(hash(i * 5.1)) * R * 0.92; P.push([o.x + Math.cos(a) * r, Math.min(-4, o.y + Math.sin(a) * r + on(T, 3) * (0.6 + hash(i)))]); } specks(g, P, A3, 3);
  },
};

// ───────────────────────── moments ─────────────────────────
const rad = (a) => (a * Math.PI) / 180;
/** throw n rolled gusts out along a world angle (0 right, 90 up), fanned over `spread` degrees */
function throwGust(fx, x, y, a, o = {}) { const n = o.n ?? 3, w = o.w ?? 11; for (let i = 0; i < n; i++) { const k = n > 1 ? (i / (n - 1)) * 2 - 1 : 0, b = a + k * (o.spread ?? 24), side = k === 0 ? (Math.cos(rad(a)) < 0 ? -1 : 1) : k > 0 ? 1 : -1, off = k * (o.off ?? 14), c = Math.cos(rad(a)), q = -Math.sin(rad(a)); if (fx.scoop) fx.scoop(x + q * off, y - c * off, { dir: b, len: (o.len ?? 56) * (1 - Math.abs(k) * 0.25), w: w * (1 - Math.abs(k) * 0.3), go: o.go ?? 60, life: (o.life ?? 15) - Math.abs(k) * 2, side, cols: bodyOf(o.el), back: o.back }); } }
/** wind disturbs the ground: spray over water, embers over fire, leaves on the Terrace, dust and grit elsewhere */
function stir(s, fx, x, y, dir, n = 8, v = 6) {
  const c = cellAt(s, x), st = ((s && s.stage) || 0) % 4, o = { n, dir, spread: 46, speed: v };
  if (c === 1 || (st === 1 && !c)) fx.burst('drop', x, Math.min(-4, y), { ...o, dir: dir + (Math.cos(rad(dir)) > 0 ? 18 : -18), size: 3.4 }); if (c === 3 || (st === 2 && !c)) fx.burst('ember', x, Math.min(-6, y), { ...o, speed: v * 0.9, size: 3 });
  if (st === 3 && !c) fx.burst('ember', x, Math.min(-6, y), { ...o, size: 4, color: ['#8dba50', '#cfe07a', '#4f8c46'], life: 44 }); if (c !== 1) fx.burst('dust', x, Math.min(-4, y), { ...o, n: Math.ceil(n * 0.7), speed: v * 0.8, size: 9, color: LITTER[st === 1 ? 0 : st === 3 ? 0 : st].slice(0, 2) });
}
const ringed = (fx, x, y, r0, r1, w, life, flat = 0) => fx.ring(x, y, { r0, r1, life, color: LIT, w, flat, edge: A0 });
const arcOf = (x, y, r, a0, a1, sq = 1) => { const P = []; for (let i = 0; i <= 12; i++) { const a = a0 + ((a1 - a0) * i) / 12; P.push([x + Math.cos(a) * r, y + Math.sin(a) * r * sq]); } return P; };
function onEvent(e, s, fx) {
  switch (e.e) {
    case 'hit': if (e.el === 'air' || ((!e.el || e.el === 'body') && s && s.f && s.f[e.by] && s.f[e.by].kind === 'air')) { const b = Math.min(1.5, 0.7 + (e.dmg || 0) / 130), a = e.dir < 0 ? 180 : 0; ringed(fx, e.x, e.y, 10, 44 + 26 * b, 6 * b, 12); throwGust(fx, e.x + e.dir * 12, e.y, a + e.dir * 6, { n: 3, w: 13 * b, len: 40 * b, go: 74 * b, spread: 30, off: 18, life: 16 }); stir(s, fx, e.x + e.dir * 14, 0, a + e.dir * 16, Math.round(8 * b), 7 * b); fx.kick(e.dir * 5 * b, 0); } break; // squeezed flat, then let go: ring, three rolls out of the far side, and the floor swept the way they went
    case 'a_gust': { const r = e.r || 0.5; throwGust(fx, e.x, e.y, e.a, { n: 3, w: 9 + r * 8, len: (e.w || 110) * 0.5, go: (e.w || 110) * 0.45, spread: 20 }); if (e.y > -120) stir(s, fx, e.x, 0, e.a, 5 + Math.round(r * 5), 5 + r * 4); break; }
    case 'a_spin': for (const a of e.r > 0.6 ? [0.2, 3.34] : [0.2]) fx.streak(arcOf(e.x + 10, e.y - 4, 44, a, a + 2.4, 0.36), { color: a > 1 ? A3 : LIT, w: 11 + e.r * 7, life: 9, edge: A0 }); break;
    case 'a_burst': ringed(fx, e.x, e.y, 14, e.r, 9, 15); for (let i = 0; i < 6; i++) throwGust(fx, e.x + Math.cos(rad(i * 60 + 15)) * 20, e.y - Math.sin(rad(i * 60 + 15)) * 20, i * 60 + 15, { n: 1, w: 9 + e.r * 0.05, len: e.r * 0.34, go: e.r * 0.5 }); for (const d of [0, 180]) stir(s, fx, e.x + (d ? -20 : 20), 0, d, 8, 8); fx.shake(0.12 + e.r * 0.0016); break;
    case 'a_warn': ringed(fx, e.x, 0, 40, 8, 5, 18, 0.78); stir(s, fx, e.x, 0, 90, 5, 2); for (const d of [0, 180]) throwGust(fx, e.x + (d ? 46 : -46), -7, d, { n: 1, w: 7, len: 26, go: 26, life: 18 }); break;
    case 'a_lift': ringed(fx, e.x, 0, 10, 80, 9, 16, 0.75); for (const k of [-1, 1]) throwGust(fx, e.x + k * 18, -10, 90, { n: 1, w: 14, len: 70, go: 120 + e.r * 60, life: 18 }); stir(s, fx, e.x, 0, 90, 12, 8); break;
    case 'a_laid': { const c = Math.cos(rad(e.a)), q = -Math.sin(rad(e.a)); throwGust(fx, e.x - c * e.L * 0.4, e.y - q * e.L * 0.4, e.a, { n: 2, w: 10 + e.r * 7, len: 70, go: e.L * 0.7, spread: 0, off: 20, life: 15 }); break; }
    case 'a_bounce': ringed(fx, e.x, e.y, 26, 68, 8, 13); throwGust(fx, e.x + e.dx * 26, e.y + e.dy * 26, e.dx ? (e.dx > 0 ? 0 : 180) : 90, { n: 3, w: 12, len: 34, go: 64 }); break;
    case 'a_taint': { const C = bodyOf(e.el); fx.ring(e.x, e.y, { r0: 8, r1: 58, life: 14, color: C[1], w: 8, edge: C[3] }); fx.burst(e.el === 'heat' ? 'flame' : e.el === 'wet' ? 'drop' : e.el === 'cold' ? 'frost' : e.el === 'charge' ? 'spark' : 'dust', e.x, e.y, { n: 12, spread: 360, speed: 4 }); break; }
    case 'a_catch': fx.streak(arcOf(e.x, e.y, 24, 0, 5), { color: LIT, w: 9, life: 11, edge: A0 }); break;
    case 'a_take': fx.streak([[e.x0, e.y0], [(e.x0 + e.x) / 2, Math.min(e.y0, e.y) - 24], [e.x, e.y]], { color: A3, w: 10, life: 14, edge: A0 }); ringed(fx, e.x, e.y, 40, 14, 6, 10); throwGust(fx, e.x, e.y, e.a, { n: 3, w: 13, len: 50, go: 70 }); break;
    case 'a_fizzle': throwGust(fx, e.x, e.y, 90, { n: 1, w: 6, len: 16, go: 16, life: 18 }); break;
    case 'a_sling': throwGust(fx, e.x - 10, e.y, 90, { n: 2, w: 10, len: e.r * 0.6, go: 50 }); break;
    case 'a_borrow': for (let i = 0; i < 3; i++) fx.streak([[e.x, e.y - 16 + i * 14], [(e.x + e.x1) / 2, (e.y + e.y1) / 2 - 34 + i * 30], [e.x1, e.y1 - 12 + i * 11]], { color: i === 1 ? LIT : A3, w: 11, life: 14, edge: A0 }); ringed(fx, e.x1, e.y1, 50, 14, 6, 12); break; // motion visibly leaves one body for the other
    case 'a_turn': { const c = Math.cos(rad(e.a)), q = -Math.sin(rad(e.a)), m = s && s.f ? (s.f[0].x + s.f[1].x) / 2 : 0; for (let i = 0; i < 3; i++) { const o = (i - 1) * 130; throwGust(fx, m - c * 160 - q * o, -150 - q * 100 + c * o * 0.7, e.a, { n: 1, w: 18, len: 110, go: 200, life: 18, back: 1 }); } if (Math.abs(c) > 0.5) for (const k of [-1, 0, 1]) stir(s, fx, m + k * 150, 0, e.a, 6, 7); break; }
    case 'a_fling': throwGust(fx, e.x ?? 0, e.y ?? -90, e.a, { n: 3, w: 25, len: 130, go: 250, spread: 20, off: 58, life: 20 }); ringed(fx, e.x ?? 0, e.y ?? -90, 20, 110, 12, 12); for (const k of [-1, 0, 1]) stir(s, fx, (e.x ?? 0) + k * 60, 0, e.a, 12, 12); fx.shake(0.75); fx.kick(Math.cos(rad(e.a)) * 26, -Math.sin(rad(e.a)) * 18); break;
    case 'a_vacuum': for (let i = 0; i < 8; i++) { const a = i * 45; throwGust(fx, e.x + Math.cos(rad(a)) * 190, Math.min(-8, e.y - Math.sin(rad(a)) * 160), a + 180, { n: 1, w: 13, len: 60, go: 110, life: 13 }); } break;
    case 'a_clap': ringed(fx, e.x, e.y, 20, e.r * 1.6, 14, 17); fx.ring(e.x, e.y, { r0: e.r, r1: 14, life: 8, color: A3, w: 9, edge: A0 }); for (let i = 0; i < 8; i++) throwGust(fx, e.x, e.y, i * 45 + 20, { n: 1, w: 15, len: 60, go: 150, life: 17 }); for (const d of [0, 180]) stir(s, fx, e.x, 0, d, 14, 10); fx.shake(0.8); break;
    case 'a_gasp': throwGust(fx, e.x, e.y, 80, { n: 1, w: 6, len: 14, go: 26, life: 16 }); break;
    case 'a_snuff': fx.burst('smoke', e.x, e.y, { n: 4, dir: 90, speed: 1.4 }); break;
    default: if (e.e === 'gone' && e.k === 'a_cushion' && (e.why === 'broken' || e.why === 'cold')) { ringed(fx, e.x, e.y, 24, 92, 10, 13); for (let i = 0; i < 6; i++) throwGust(fx, e.x, e.y, i * 60, { n: 1, w: 10, len: 30, go: 70 }); if (e.why === 'cold') fx.burst('shard', e.x, e.y, { n: 10 }); } else if (e.e === 'gone' && e.k === 'a_crescent') { for (const a of [50, 190, 300]) throwGust(fx, e.x, e.y, a, { n: 1, w: 8, len: 22, go: 40, life: 12 }); }
  }
}
// last few positions of a hand or foot, per fighter, for smears
const TRAIL = [[], []];
function during(f, s, fx, t, J) {
  const T = TRAIL[f.i] || (TRAIL[f.i] = []), v = speed(f), id = f.m;
  const smear = (p, w, from, to, c = LIT) => { if (t <= from) T.length = 0; if (t >= from && t <= to) { T.push([p.x, p.y]); if (T.length > 6) T.shift(); if (T.length > 2 && Math.round(t) % 3 === 0) fx.streak(T, { color: c, w, life: 7, edge: A0 }); } };
  if (id === 'a_pin') { if (Math.round(t) === 10) T.length = 0; smear(t < 9.5 ? J.ftB : J.ftA, 9 + v * 0.35, 6, 13); } else if (id === 'a_brush') smear(J.haB, 11, 4, 9); else if (id === 'a_paring') smear(J.haB, 14, 7, 13); else if (id === 'a_lift') smear(J.haA, 13, 10, 15);
  else if (id === 'a_lane' || id === 'a_hollow') smear(J.haA, 10, 4, 10, A3); else if (id === 'a_sling' || id === 'a_glide') smear(J.hip, 9 + v * 0.4, 5, 40, A3); else if (id === 'grab' && t > 8 && t < 22) smear(J.haA, 12, 9, 21);
  else if (id === 'a_borrow' && t >= 4 && t <= 17 && Math.round(t) % 4 === 0) fx.streak(arcOf(J.chest.x, J.chest.y, 42, t * 0.5, t * 0.5 + 2.4, 0.9), { color: A3, w: 9, life: 9, edge: A0 }); // the tell: a slow ring that says "hit me"
  if (v > 6 && f.ground && Math.round(t) % 4 === 0) stir(s, fx, f.x - Math.sign(f.vx) * 16, 0, f.vx > 0 ? 160 : 20, 2, 2 + v * 0.18);
}

export default {
  id: 'air', palette: PAL,
  build: { scale: 0.97, limb: 7.9, torso: 12.6, head: 9.3 },
  body: { legs: 'cloth', top: 'cloth2', sleeve: 0.3, sleeveColor: 'cloth', shoes: null, sash: 'dark', loose: 1.1, hair: HAIR },
  poses, garment, back, aura, objects, onEvent, during,
  front: { a_lane: 0, a_draft: 0, a_hollow: 0, a_season: 0, a_gale: 0, a_dome: 0 }, // big wind blows behind the people in it
};
