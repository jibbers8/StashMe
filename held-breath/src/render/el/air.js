// The look of ILO: a narrow upright spiral, bare feet that cross, one palm always at eye height towards the foe, and cloth
// that tells you how fast he is going before the gauge does.
// Drawn for the pixel grid (docs/PIXEL.md): wind is short curved dashes of one or two art pixels that travel with gaps between
// them and shed torn crumbs behind, plotted on the grid itself so they never blur. Things fade by losing dashes, not by going
// transparent. Cloth is painted in flat mid-tones: the pixel pass adds the folds.
import { ribbon, flame, bolt, blob, dot, hash, TAU } from '../draw.js';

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
const STRIPS = [[-0.95, 7, 7.6, 8.5, -1.25, A1], [-0.45, 7, 7.2, 8.5, -0.9, A2], [0.05, 7, 6.8, 8, -0.55, A1], [0.5, 6, 6.8, 7.5, -0.2, A3]]; // [place on the shoulders, points, length, width, rest direction, colour], back to front
const DARKER = { [A1]: A0, [A2]: A1, [A3]: A2 }, LIGHTER = { [A1]: A2, [A2]: A3, [A3]: A4 };
const leaf = (w) => (u) => w * (u < 0.62 ? 0.72 + u * 0.45 : (1 - u) * 2.63) + 1.25; // broad strip cut to a one-pixel point
/** a point u along a cloth chain, and the direction the cloth runs there */
function along(P, u) { const n = P.length - 1, q = clamp(u, 0, 0.999) * n, i = Math.floor(q), k = q - i, a = P[i], b = P[i + 1], dx = b.x - a.x, dy = b.y - a.y, l = Math.sqrt(dx * dx + dy * dy) || 1; return [a.x + dx * k, a.y + dy * k, dx / l, dy / l]; }
/** running stitch round the hem: single pixels, one step lighter than the cloth */
function stitches(g, P, w, c, side) { const S = []; for (let u = 0.42; u < 0.8; u += 0.12) { const [x, y, a, b] = along(P, u), o = side * (w(u) / 2 - 1.9); S.push([x - b * o, y + a * o]); } specks(g, S, c); }
/** behind the body: strips on their own chains, so they part and snap out straight at speed */
function back(g, J, f, t, L) {
  const s = J.s, F = J.face, k = clamp(speed(f) / 12, 0, 1), nx = J.neck.x, ny = J.neck.y;
  for (let i = 0; i < STRIPS.length; i++) {
    const [o, n, l, w, d, c] = STRIPS[i], W = leaf(w * s), P = L('cape' + i, { at: [nx + F * (o * 6 - 2) * s, ny + (2 + i * 0.4) * s], n, len: l * s, wind: 1.9 - i * 0.25 + k * 0.7, grav: 0.2 - k * 0.13, damp: 0.93, dir: [F * d, 1] });
    ribbon(g, P, (u) => W(u) + 1.5, 0, DARKER[c]); ribbon(g, P, W, 0, c); if (i % 2) stitches(g, P, W, LIGHTER[c], F);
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
/** strokes of wind that appear with speed. From 8 on (double damage) two bright coils circle the bare feet */
function aura(g, J, f, t) {
  const v = speed(f); if (v < 2.5 || f.st === 'hit' || f.st === 'down' || f.st === 'held') return;
  const k = clamp((v - 2) / 9, 0, 1), dx = f.vx / v, dy = (f.vy || 0) / v, C = TINT[''], n = 2 + Math.round(k * 4), T = on(t, 2);
  for (let i = 0; i < n; i++) {
    const cyc = T * (0.05 + k * 0.035) + hash(i * 7.1), u = cyc % 1; if (u > 0.82) continue; // the gap between dashes
    const a = (hash(i * 3.3 + Math.floor(cyc)) - 0.5) * 78, len = 16 + 34 * k, c = (i % 2 ? 1 : -1) * (3 + 5 * hash(i)), x = J.belly.x - dy * a - dx * (18 + u * 44), y = J.belly.y + dx * a - dy * (18 + u * 44), P = [];
    for (let j = 0; j < 5; j++) { const q = j / 4, b = Math.sin(q * 3) * c; P.push([x - dx * len * (1 - q) - dy * b, y - dy * len * (1 - q) + dx * b]); }
    dash(g, P, C, k > 0.55 && i % 2 === 0 ? 2 : 1);
  }
  if (v >= 8 && f.ground) for (let j = 0; j < 2; j++) { const a = T * 0.36 + j * Math.PI; dash(g, arc(J.hip.x, f.y - 6 - j * 6, 24, 6, a, a + 1.9, 7), C, 2); }
}

// ───────────────────────── wind that stays ─────────────────────────
/**
 * Dashes running along (ux, uy) inside an L by W box centred on (x, y). v is their speed in units per tick, w their width in art pixels.
 * `keep` 0..1 is how many are left: a dying stream thins out dash by dash.
 */
function flow(g, x, y, ux, uy, L, W, t, n, v, len, w, C, keep = 1) {
  const T = on(t, 2);
  for (let i = 0; i < n; i++) {
    if (hash(i * 9.7 + 0.3) > keep) continue;
    const span = L + len * 1.4, u = ((T * v * (0.85 + hash(i * 4.1) * 0.3) + hash(i * 7.7) * span) % span) - L / 2, row = ((i + 0.5) / n - 0.5) * W * 0.84, P = [];
    for (let j = 0; j < 6; j++) { const a = u - len * (1 - j / 5); if (a < -L / 2 || a > L / 2) continue; const b = row + Math.sin(a * 0.035 + i * 2.1) * 5; P.push([x + ux * a - uy * b, y + uy * a + ux * b]); }
    if (P.length > 1) (i % 3 === 1 ? dash(g, P, [C[1], C[1], C[2]], Math.max(1, w - 1)) : dash(g, P, C, w));
  }
}
const specks = (g, pts, c, n = 1) => { g.fillStyle = c; g.beginPath(); for (const p of pts) cell(g, p[0], p[1], n); g.fill(); };
const FIRE = ['#c0332b', '#ee672c', '#fdad3a', '#ffea8c'];

const objects = {
  a_lane(g, o, t) {
    const d = o.d, C = tint(d.el), k = life(o, 10, 70), r = d.r, L = d.L * (0.3 + 0.7 * clamp(o.t / 12, 0, 1)), W = d.W, x = o.x, y = o.y, { ux, uy } = d, at = (a, b) => [x + ux * a - uy * b, y + uy * a + ux * b];
    const E = []; for (let i = 0; i <= 14; i++) if (hash(i * 3.1) <= k) for (const b of [-1, 1]) E.push(at((i / 14 - 0.5) * L, b * W * 0.54)); // dotted banks: how far it reaches
    specks(g, E.map((p) => [p[0], p[1] + PX]), C[2]); specks(g, E, C[1]);
    flow(g, x, y, ux, uy, L, W, t, 5 + Math.round(r * 8), 2.4 + r * 5, 22 + 42 * r, r > 0.4 ? 2 : 1, C, k); // stronger wind: more, longer, thicker, faster
    const n = r > 0.66 ? 3 : r > 0.33 ? 2 : 1, slide = (on(t, 4) * (0.5 + r * 0.7)) % 24; // and one to three arrow heads
    if (k > 0.25 || on(t, 5) % 10) for (let i = 0; i < n; i++) { const q = at((i - (n - 1) / 2) * 18 + slide - 8, 0); arrow(g, q[0], q[1], ux, uy, 13, C, 3); }
    if (d.el === 'heat') for (let i = 0; i < 3; i++) { const q = at(((on(t, 3) * 0.02 * (1 + r) + i / 3) % 1 - 0.5) * L, (i - 1) * 18); flame(g, q[0], q[1] + 12, 22, 28, on(t, 4), i, FIRE, ux * 9); }
  },
  a_draft(g, o, t) {
    const k = life(o, 3, 22), C = tint(o.d.el), H = o.h * clamp(o.t / 7, 0.15, 1), y0 = o.y + o.h / 2, T = on(t, 2);
    if (o.d.el === 'heat') flame(g, o.x, y0, 56, H * 0.75, on(t, 4), o.id, FIRE);
    for (let j = 0; j < 6; j++) { if (hash(j * 5.3) > k + 0.1) continue; const v = (T * 0.045 + j / 6) % 1, P = []; for (let i = 0; i < 8; i++) { const q = v - 0.2 * (1 - i / 7); if (q > 0) P.push([o.x + Math.cos(q * 10 + j * 2.1) * (20 + q * 14), y0 - q * H]); } if (P.length > 1) dash(g, P, C, 2); }
    if (o.t < 34) for (let i = 0; i < 2; i++) arrow(g, o.x, y0 - H * (((T * 0.03 + i * 0.5) % 1) * 0.8 + 0.15), 0, -1, 12, C, 3);
    thin(g, arc(o.x, y0 - 3, 34, 5, T * 0.3, T * 0.3 + 3.6), C[1], 2);
  },
  a_crescent(g, o, t) {
    const C = tint(o.d.el), a = Math.atan2(o.vy, o.vx), c = Math.cos(a), s = Math.sin(a), at = (x, y) => [o.x + c * x - s * y, o.y + s * x + c * y], big = on(t, 3) % 6 ? 1 : 1.12;
    const moon = (R, cut, sh, col) => { const P = []; for (let i = 0; i <= 8; i++) { const q = (i / 8 - 0.5) * 2.9; P.push(at(Math.cos(q) * R * 0.86 - 9 + sh, Math.sin(q) * R * big)); } for (let i = 8; i >= 0; i--) { const q = (i / 8 - 0.5) * 2.9; P.push(at(Math.cos(q) * cut - 9 + sh, Math.sin(q) * R * big)); } g.beginPath(); P.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1]))); g.closePath(); g.fillStyle = col; g.fill(); };
    moon(27, 4, -2.5, C[2]); moon(25, 7, 0, C[1]); moon(25, 14, 0.6, C[0]);
    for (const k of [-1, 0, 1]) { const l = 24 + ((on(t, 3) + k * 3 + 9) % 9) * 2; dash(g, [at(-16 - l, k * 15), at(-14, k * 16)], C, 1); }
  },
  a_cushion(g, o, t) {
    const d = o.d, C = tint(d.el), k = life(o, 5, 60), T = on(t, 4), z = d.sq > 0 ? [0, -0.1, 0.14, 0.2, -0.24, -0.3][Math.min(5, Math.ceil(d.sq / 2.8))] : (T / 4) % 8 < 4 ? 0.02 : -0.02;
    const R = (o.w / 2) * clamp(0.4 + o.t / 9, 0, 1), rx = R * (1 + (d.sy ? -z : z)), ry = R * (1 + (d.sy ? z : -z)), a = T * 0.05;
    for (let i = 0; i < 4; i++) if (i / 4 < k) { const b = a + i * 1.571; dash(g, arc(o.x, o.y, rx, ry, b, b + 1.35, 9), C, i % 2 ? 2 : 3); } // a rim of four thick dashes that turns
    const n = clamp(d.uses, 0, 4); for (let i = 0; i < n; i++) { const q = 0.68 - i * 0.18, b = -a * (1.4 + i) + i * 1.9; thin(g, arc(o.x, o.y, rx * q, ry * q, b, b + 2.6, 7), i % 2 ? C[2] : C[1], i ? 1 : 2); } // one inner coil per bounce left
    specks(g, [[o.x - rx * 0.42, o.y - ry * 0.48], [o.x - rx * 0.3, o.y - ry * 0.58]], C[0], 3); specks(g, [[o.x - rx * 0.56, o.y - ry * 0.26]], C[0], 2);
  },
  a_hollow(g, o, t) {
    const k = life(o, 4, 14), T = on(t, 2), C = TINT[''], R = 150;
    for (let i = 0; i < 13; i++) { // everything runs to the middle
      if (hash(i * 6.1) > k + 0.1) continue; const u = 1 - ((T * 0.036 + hash(i * 3.7)) % 1), a = i * 0.83 + (1 - u) * 2.2, P = []; if (u < 0.12) continue;
      for (let j = 0; j < 5; j++) { const q = Math.min(1, u + 0.17 * (1 - j / 4)), b = a - (1 - j / 4) * 0.42; P.push([o.x + Math.cos(b) * R * q, o.y + Math.sin(b) * R * q]); } dash(g, P, i % 3 ? C : [A3, A3, A1], u < 0.6 ? 2 : 1);
    }
    const r = on(t, 6) % 12 ? 14 : 16; dot(g, o.x, o.y, r + 4, A1); dot(g, o.x, o.y, r + 1.6, A3); dot(g, o.x, o.y, r, '#120d20');
  },
  a_carousel(g, o, t) {
    const d = o.d, C = tint(d.el), T = on(t, 2), k = clamp(o.t / 6, 0.3, 1), a = (d.a * Math.PI) / 180, ux = Math.cos(a), uy = -Math.sin(a);
    for (let j = 0; j < 7; j++) { const y = o.y + (j / 6 - 0.5) * 100, w = (60 - Math.abs(j - 3) * 7) * k, b = T * 0.34 + j * 1.35; dash(g, arc(o.x, y, w, 10, b, b + 2.1, 8), C, 2); if (j % 2) thin(g, arc(o.x, y, w, 10, b + 3, b + 4.6, 6), C[1]); }
    const n = 8, left = Math.ceil(n * clamp(1 - o.t / Math.max(1, d.n), 0, 1)); // a row of eight pips empties until it lets go
    for (let i = 0; i < n; i++) { const x = o.x + (i - (n - 1) / 2) * 9.6; g.fillStyle = A0; g.fillRect(snap(x - 4), snap(o.y - 78), PX * 5, PX * 5); g.fillStyle = i < left ? C[0] : A1; g.fillRect(snap(x - 4) + PX, snap(o.y - 78) + PX, PX * 3, PX * 3); }
    for (let i = 0; i < 2; i++) { const q = 88 + i * 15 + (on(t, 6) % 12 ? 4 : 0); arrow(g, o.x + ux * q, o.y + uy * q, ux, uy, 11, i ? [C[1], C[1], C[2]] : C, 3); }
  },
  a_devil(g, o, t) {
    const d = o.d, C = tint(d.el), T = on(t, 3), H = o.h * clamp(o.t / 8, 0.2, 1), y0 = o.y + o.h / 2, s = d.v < 0 ? -1 : 1, k = life(o, 4, 30), N = 9, X = (u) => o.x + Math.sin(u * 5 - T * 0.14) * 8 * u + s * u * u * 14, Wd = (u) => 8 + u * 31;
    if (d.el === 'heat') for (let i = 0; i < 3; i++) flame(g, X(i * 0.28), y0 - i * H * 0.27, 30 + i * 14, H * 0.5, on(t, 4) + i * 11, i + o.id, FIRE, s * 8);
    for (let j = 0; j < N; j++) { // stacked hoops: dark behind, mid in front, one bright stretch running round each
      const u = (j + 0.5) / N; if (hash(j * 4.4) > k + 0.15) continue; const x = X(u), y = y0 - u * H, w = Wd(u), h = w * 0.2, run = (T * 0.16 + j * 0.37) % 1, a0 = s > 0 ? 3 - run * 2.4 : 0.15 + run * 2.4;
      thin(g, arc(x, y, w * 0.92, h, Math.PI * 1.12, Math.PI * 1.88, 6), C[2], 2); thin(g, arc(x, y, w, h, 0.05, Math.PI - 0.05, 8), C[2], 4); thin(g, arc(x, y, w, h, 0.05, Math.PI - 0.05, 8), C[1], u > 0.4 ? 3 : 2); thin(g, arc(x, y, w, h, clamp(a0 - 0.55, 0.05, 3.09), clamp(a0 + 0.55, 0.05, 3.09), 5), C[0], u > 0.4 ? 3 : 2);
    }
    const P = []; for (let i = 0; i < 8; i++) { const u = (T * 0.018 + hash(i * 2.9)) % 1, q = T * 0.3 * s + i * 2.2; P.push([X(u) + Math.cos(q) * (Wd(u) + 7), y0 - u * H + Math.sin(q) * 7]); } specks(g, P, d.el ? C[1] : '#b9a48a', 2); specks(g, P.filter((_, i) => i % 3 === 0), d.el ? C[0] : '#7d6b5a', 2); // what it has picked up
    if (d.el === 'charge') bolt(g, X(0), y0, X(0.9), y0 - H * 0.9, Math.floor(t / 3), 3.2, '#9fb8ff', 1);
  },
  a_echo(g, o, t) {
    const d = o.d, p = d.p, n = p.length / 2, C = TINT[''], T = on(t, 2);
    if (o.t < d.k + 4) { const A = [], B2 = []; for (let i = 0; i < n; i++) ((i + Math.floor(t / 4)) % 3 ? A : B2).push([p[i * 2], p[i * 2 + 1] - 46]); specks(g, A.concat(B2).map((q) => [q[0], q[1] + PX]), A1, 3); specks(g, A, A3, 2); specks(g, B2, A4, 3); } // the line it is going to take, marching
    if (d.u < 0) return;
    const at = (u) => { const q = clamp(u, 0, n - 1.001), j = Math.floor(q), k = q - j; return [p[j * 2] + (p[j * 2 + 2] - p[j * 2]) * k, p[j * 2 + 1] + (p[j * 2 + 3] - p[j * 2 + 1]) * k - 46]; };
    for (let i = 0; i < 7; i++) { const P = [], off = (i - 3) * 13, back2 = 2.6 + hash(i + T) * 1.6; for (let j = 0; j < 7; j++) { const [x, y] = at(d.u - back2 * (1 - j / 6)); P.push([x - d.dy * off, y + d.dx * off * 0.9]); } dash(g, P, i % 2 ? [A3, A3, A1] : C, 2); }
    arrow(g, o.x + d.dx * 30, o.y + d.dy * 30, d.dx, d.dy, 26, C, 3);
  },
  a_season(g, o, t, s) {
    const d = o.d, a = (d.a * Math.PI) / 180, ux = Math.cos(a), uy = -Math.sin(a), C = TINT[''], T = on(t, 2); let cx = 0, cy = -300;
    if (s && s.f) { cx = (s.f[0].x + s.f[1].x) / 2; cy = Math.min(s.f[0].y, s.f[1].y) - 210; }
    flow(g, cx, -190, ux, uy, 1100, 800, t, 26, 11, 100, 2, C, 1);
    // the dial: big arrow = now, small one on the rim = next turn, pips = turns left
    dot(g, cx, cy, 31, A3); dot(g, cx, cy, 28.5, A0); const nx = Math.cos((d.next * Math.PI) / 180), ny = -Math.sin((d.next * Math.PI) / 180);
    thin(g, [[cx - ux * 17, cy - uy * 17], [cx + ux * 14, cy + uy * 14]], A4, 3); arrow(g, cx + ux * 20, cy + uy * 20, ux, uy, 12, [A4, A4, A0], 3); if (T % 20 < 14) arrow(g, cx + nx * 40, cy + ny * 40, nx, ny, 6, [A3, A3, A0], 2);
    for (let i = 0; i < 9; i++) { const x = snap(cx + (i - 4) * 9.6 - 3); g.fillStyle = A0; g.fillRect(x, snap(cy + 52), PX * 4, PX * 4); g.fillStyle = i < (d.left || 0) ? A4 : A1; g.fillRect(x + PX, snap(cy + 52) + PX, PX * 2, PX * 2); }
  },
  a_gale(g, o, t, s) {
    const d = o.d, m = s && s.f ? (s.f[0].x + s.f[1].x) / 2 : 0, k = clamp((o.life - o.t) / 12, 0, 1);
    flow(g, m, -180, d.ux, d.uy, 1150, 860, t, 44, 30, 170, o.t < 14 ? 3 : 2, TINT[''], k);
  },
  a_dome(g, o, t) {
    const T = o.t, R = 180 * clamp(T / 7, 0, 1) * (T > 58 ? clamp(1 - (T - 58) / 9, 0.05, 1) : 1), fy = -o.y; if (T > 68) return;
    g.save(); g.beginPath(); g.rect(o.x - 300, o.y - 300, 600, 300 + fy); g.clip(); const ga = g.globalAlpha; g.globalAlpha = ga * 0.5; dot(g, o.x, o.y, R, '#191430'); g.globalAlpha = ga; // half dark: the pixel pass turns this into an even dither
    thin(g, arc(o.x, o.y, R, R, 0, TAU, 40), A1, 4); thin(g, arc(o.x, o.y, R, R, 0, TAU, 40), A4, 2); // one still line: in here nothing moves but what falls
    const P = []; for (let i = 0; i < 14; i++) { const a = hash(i * 2.3) * TAU, r = Math.sqrt(hash(i * 5.1)) * R * 0.92; P.push([o.x + Math.cos(a) * r, o.y + Math.min(fy - 4, Math.sin(a) * r + on(T, 3) * (0.6 + hash(i)))]); } specks(g, P, A3, 2);
    const q = R * clamp(1 - T / 62, 0, 1); for (let i = 0; i < 8; i++) thin(g, arc(o.x, o.y, q, q, i * 0.785, i * 0.785 + 0.45, 6), A4, 2); g.restore(); // a broken ring closes in: get out before it reaches the middle
  },
};

// ───────────────────────── moments ─────────────────────────
const B = A4, M = A3;
const rad = (a) => (a * Math.PI) / 180;
/** a fan of broken, curving dashes thrown along a world angle (0 right, 90 up). w is a strength; it comes out as two or three art pixels */
function fan(fx, x, y, a, len, w, n, life = 9) {
  const c = Math.cos(rad(a)), q = -Math.sin(rad(a)); w = clamp(w * 0.6, 2.5, 4);
  for (let i = 0; i < n; i++) {
    const k = n > 1 ? (i / (n - 1) - 0.5) * 2 : 0, l = len * (1 - Math.abs(k) * 0.3), hook = (i % 2 ? 1 : -1) * Math.min(6, len * 0.06), gap = 0.3 + hash(i * 3.7 + x * 0.01) * 0.3;
    for (const [u0, u1] of [[0.08, gap], [gap + 0.12, 1]]) {
      const P = []; for (let j = 0; j < 5; j++) { const u = u0 + ((u1 - u0) * j) / 4, o = k * len * 0.24 * (0.5 + u * 0.7) + Math.sin(u * 4) * hook; P.push([x + c * l * u - q * o, y + q * l * u + c * o]); }
      fx.streak(P, { color: i % 2 ? M : B, w: u0 > 0.1 ? w : w * 0.7, life: life + (i % 3) * 2 - (u0 > 0.1 ? 0 : 3) });
    }
  }
}
const arcOf = (x, y, r, a0, a1, sq = 1) => { const P = []; for (let i = 0; i <= 12; i++) { const a = a0 + ((a1 - a0) * i) / 12; P.push([x + Math.cos(a) * r, y + Math.sin(a) * r * sq]); } return P; };
function onEvent(e, s, fx) {
  switch (e.e) {
    case 'a_gust': fan(fx, e.x, e.y, e.a, (e.w || 110) * 0.9, 8 + (e.r || 0.5) * 8, 5); fx.burst('gust', e.x, e.y, { n: 5 + Math.round((e.r || 0.5) * 6), dir: e.a, spread: 34, speed: 7 + (e.r || 0.5) * 7, color: [B, M] }); break;
    case 'a_spin': for (const a of e.r > 0.6 ? [0.2, 3.34] : [0.2]) fx.streak(arcOf(e.x + 10, e.y - 4, 40, a, a + 2.2, 0.34), { color: a > 1 ? M : B, w: 4 + e.r * 4, life: 8 }); break;
    case 'a_burst': fx.ring(e.x, e.y, { r0: 14, r1: e.r, life: 14, color: B, w: 5 }); for (let i = 0; i < 9; i++) { const a = i * 40 + 10; fan(fx, e.x + Math.cos(rad(a)) * 24, e.y - Math.sin(rad(a)) * 24, a, e.r * 0.9, 5, 1, 9); } fx.burst('gust', e.x, e.y, { n: 14, spread: 360, speed: 5 + e.r * 0.05, color: [B, M] }); fx.shake(0.12 + e.r * 0.0016); break;
    case 'a_warn': fx.ring(e.x, 0, { r0: 6, r1: 40, life: 18, color: B, w: 3, flat: 0.78 }); fx.burst('dust', e.x, -4, { n: 5, dir: 90, spread: 60, speed: 1.6, color: ['#d8d0ea', '#b9aed8'], size: 6 }); break;
    case 'a_lift': fx.ring(e.x, 0, { r0: 10, r1: 70, life: 16, color: B, w: 6, flat: 0.75 }); for (let i = 0; i < 4; i++) fan(fx, e.x + (i - 1.5) * 16, -6, 90, 130 + e.r * 70 + (i % 2) * 30, 9, 1, 13); fx.burst('dust', e.x, -4, { n: 9, dir: 90, spread: 40, speed: 6 }); break;
    case 'a_laid': { const c = Math.cos(rad(e.a)), q = -Math.sin(rad(e.a)); for (let i = -1; i <= 1; i++) fan(fx, e.x - c * e.L * 0.5 - q * i * 26, e.y - q * e.L * 0.5 + c * i * 26, e.a, e.L, 6 + e.r * 7, 1, 13); break; }
    case 'a_bounce': fx.ring(e.x, e.y, { r0: 26, r1: 62, life: 13, color: B, w: 6 }); fan(fx, e.x + e.dx * 20, e.y + e.dy * 20, e.dx ? (e.dx > 0 ? 0 : 180) : 90, 80, 11, 3, 10); break;
    case 'a_taint': { const C = tint(e.el); fx.ring(e.x, e.y, { r0: 8, r1: 56, life: 14, color: C[1], w: 6 }); fx.burst(e.el === 'heat' ? 'flame' : e.el === 'wet' ? 'drop' : e.el === 'cold' ? 'frost' : e.el === 'charge' ? 'spark' : 'dust', e.x, e.y, { n: 12, spread: 360, speed: 4 }); break; }
    case 'a_catch': fx.streak(arcOf(e.x, e.y, 24, 0, 5), { color: B, w: 6, life: 10 }); break;
    case 'a_take': fx.streak([[e.x0, e.y0], [(e.x0 + e.x) / 2, Math.min(e.y0, e.y) - 24], [e.x, e.y]], { color: M, w: 6, life: 13 }); fx.ring(e.x, e.y, { r0: 30, r1: 10, life: 10, color: B, w: 4 }); fan(fx, e.x, e.y, e.a, 100, 10, 3); break;
    case 'a_fizzle': fx.burst('gust', e.x, e.y, { n: 3, dir: 90, spread: 90, speed: 2, color: [M] }); break;
    case 'a_sling': fan(fx, e.x - 10, e.y, 90, e.r + 40, 4, 3, 9); break;
    case 'a_borrow': for (let i = 0; i < 4; i++) fx.streak([[e.x, e.y - 14 + i * 9], [(e.x + e.x1) / 2, (e.y + e.y1) / 2 - 30 + i * 20], [e.x1, e.y1 - 12 + i * 8]], { color: i % 2 ? M : B, w: 4.8, life: 12 }); fx.ring(e.x1, e.y1, { r0: 44, r1: 14, life: 10, color: B, w: 3.2 }); break; // motion visibly leaves one body for the other
    case 'a_turn': { const c = Math.cos(rad(e.a)), q = -Math.sin(rad(e.a)), m = s && s.f ? (s.f[0].x + s.f[1].x) / 2 : 0; for (let i = 0; i < 6; i++) { const o = (i - 2.5) * 84, k = 120 + hash(i) * 200; fan(fx, m - c * k - q * o, -170 - q * k * 0.6 + c * o * 0.7, e.a, 190, 4.8, 1, 10); } break; }
    case 'a_fling': fx.burst('gust', e.x ?? 0, e.y ?? -90, { n: 24, dir: e.a, spread: 24, speed: 20, size: 44, life: 20, color: [B, M] }); fan(fx, e.x ?? 0, e.y ?? -90, e.a, 260, 6.4, 7, 11); fx.shake(0.75); fx.kick(Math.cos(rad(e.a)) * 26, -Math.sin(rad(e.a)) * 18); break;
    case 'a_vacuum': for (let i = 0; i < 12; i++) { const a = i * 30; fx.streak([[e.x + Math.cos(rad(a)) * 230, e.y + Math.sin(rad(a)) * 190], [e.x + Math.cos(rad(a + 14)) * 130, e.y + Math.sin(rad(a + 14)) * 110], [e.x + Math.cos(rad(a + 22)) * 44, e.y + Math.sin(rad(a + 22)) * 40]], { color: M, w: 4.8, life: 10 }); } break;
    case 'a_clap': fx.ring(e.x, e.y, { r0: 20, r1: e.r * 1.6, life: 16, color: B, w: 9 }); fx.ring(e.x, e.y, { r0: e.r, r1: 14, life: 8, color: M, w: 5 }); fx.burst('gust', e.x, e.y, { n: 22, spread: 360, speed: 13, size: 40, color: [B, M] }); fx.burst('dust', e.x, -4, { n: 14, dir: 90, spread: 160, speed: 6 }); fx.shake(0.8); break;
    case 'a_gasp': fx.burst('gust', e.x, e.y, { n: 3, dir: 90, spread: 80, speed: 2.6, size: 12, color: [M] }); break;
    case 'a_snuff': fx.burst('smoke', e.x, e.y, { n: 4, dir: 90, speed: 1.4 }); break;
    default: if (e.e === 'gone' && e.k === 'a_cushion' && (e.why === 'broken' || e.why === 'cold')) { fx.ring(e.x, e.y, { r0: 24, r1: 84, life: 12, color: B, w: 7 }); for (let i = 0; i < 8; i++) fan(fx, e.x, e.y, i * 45, 74, 6, 1, 9); if (e.why === 'cold') fx.burst('shard', e.x, e.y, { n: 10 }); } else if (e.e === 'gone' && e.k === 'a_crescent') { fan(fx, e.x, e.y, 60, 44, 6, 1, 8); fan(fx, e.x, e.y, 200, 44, 6, 1, 8); }
  }
}
// last few positions of a hand or foot, per fighter, for smears
const TRAIL = [[], []];
function during(f, s, fx, t, J) {
  const T = TRAIL[f.i] || (TRAIL[f.i] = []), v = speed(f), id = f.m;
  const smear = (p, w, from, to, c = B) => { if (t <= from) T.length = 0; if (t >= from && t <= to) { T.push([p.x, p.y]); if (T.length > 5) T.shift(); if (T.length > 2 && Math.round(t) % 2) fx.streak(T, { color: c, w: Math.min(w * 0.7, 5), life: 4 }); } };
  if (id === 'a_pin') smear(t < 9.5 ? J.ftB : J.ftA, 7 + v * 0.7, 6, 13); else if (id === 'a_brush') smear(J.haB, 7, 4, 9); else if (id === 'a_paring') smear(J.haB, 9, 7, 13); else if (id === 'a_lift') smear(J.haA, 8, 10, 15);
  else if (id === 'a_lane' || id === 'a_hollow') smear(J.haA, 6, 4, 10, M); else if (id === 'a_round' || id === 'roll' || id === 'a_taken') smear(J.chest, 5, 3, 15, M); else if (id === 'a_sling' || id === 'a_glide') smear(J.chest, 6 + v * 0.4, 5, 40, M); else if (id === 'grab' && t > 8 && t < 22) smear(J.haA, 8, 9, 21);
  else if (id === 'a_borrow' && t >= 4 && t <= 17 && Math.round(t) % 4 === 0) fx.streak(arcOf(J.chest.x, J.chest.y, 40, t * 0.5, t * 0.5 + 2.2, 0.9), { color: M, w: 4, life: 8 }); // the tell: a slow ring that says "hit me"
  if (v > 7 && Math.round(t) % 2 === 0) fx.burst('gust', J.belly.x - f.vx * 2, J.belly.y + (hash(t + f.i) - 0.5) * 60, { n: 1, dir: (Math.atan2(-(f.vy || 0), f.vx) * 180) / Math.PI, spread: 6, speed: v * 0.35, size: 20 + v, life: 13, color: [B, M], back: 1 });
}

export default {
  id: 'air', palette: PAL,
  build: { scale: 0.97, limb: 7.9, torso: 12.6, head: 9.3 },
  body: { legs: 'cloth', top: 'cloth2', sleeve: 0.3, sleeveColor: 'cloth', shoes: null, sash: 'dark', loose: 1.1, hair: HAIR },
  poses, garment, back, aura, objects, onEvent, during,
};
