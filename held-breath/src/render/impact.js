// What contact looks like: the marks of a blow in three weights, the guard's answer to it, the still pictures on the heaviest
// beats, the numbers, and what is left hanging in the air after a knockout. docs/FEEL.md is the brief: in proportion, along the
// line of the blow, held on contact and then let go. The renderer tells it what happened (add, hurt, still, settle) and when
// time holds; everything is drawn on the pixel grid in the ramp of the element that did it. Nothing here touches the simulation.
//   Marks and motes age in effect ticks (advance), still pictures and moments in real milliseconds, so that neither stands
//   still when the fight is shown at a tenth of its speed.
import { I, remap, INKI, step as tone } from './palette.js';
import { hash, TAU } from './draw.js';
import { zap } from './fx.js';
import { number, LARGEST } from './digits.js';

const { bone, stone, fire, sea, frost, clay, volt, night, wind, dusk, signal } = I, WHITE = bone[5], cos = Math.cos, sin = Math.sin;
/** six tones per element, dark to light: [night, shade, body, lit, light, flare] */
const HEAT = { fire, water: sea, ice: [sea[0], night[1], frost[0], frost[1], frost[2], WHITE], stone: clay, bolt: [night[0], night[1], volt[0], night[3], volt[1], WHITE], air: [...wind, WHITE], body: [night[0], ...dusk], gold: [clay[0], clay[1], clay[3], fire[4], fire[5], WHITE], iron: [bone[0], bone[1], bone[2], bone[3], bone[4], WHITE], pale: [night[0], night[1], night[2], night[3], volt[1], WHITE], crush: [wind[0], dusk[0], dusk[1], signal[0], dusk[3], WHITE] };
export const heat = (el) => HEAT[el] || HEAT.body;
/** how heavy a blow reads: 0 caught hold of, 1 light, 2 solid, 3 heavy or a counter. `big` is what the move is worth, `dmg` what was left of it this deep in a combo; life: the full health of whoever is hit, small in a quick duel */
export function tierOf(e, life = 640) { if (!e.dmg) return 0; const d = (e.dmg * 640) / life, p = (e.big || 6) - (d < 18 ? 3 : d < 30 ? 1 : 0); return p >= 11 || (e.ctr && p >= 9) || (p === 10 && d >= 70) ? 3 : p >= 8 ? 2 : 1; }

const maps = new Map();
/** the whole picture in three quiet tones of one element. dark, then light, never pure white: a full jump to white is hard on the eyes */
export function duotone(el, light) { const key = el + light; let m = maps.get(key); if (m) return m; const q = heat(el); m = light ? remap((k, l) => (l < 0.4 ? q[2] : l < 0.66 ? q[3] : tone(q[4], 0))) : remap((k, l) => (l < 0.42 ? INKI : l < 0.72 ? q[0] : q[1])); maps.set(key, m); return m; }

// ───────── shapes: (x, y) art px, a = direction of the blow in radians (y down) ─────────
/** a hard star that leans the way of the blow: the longest point leads, the ones behind are stubs */
export function comet(r, x, y, a, R, n, seed, c) {
  const P = []; for (let i = 0; i < n * 2; i++) { const q = a + ((i + (i % 2 || !i ? 0 : (hash(seed + i * 5) - 0.5) * 0.8)) / (n * 2)) * TAU, w = (1 + cos(q - a)) / 2, L = i % 2 ? R * (0.17 + 0.11 * w) : i ? R * (0.4 + 0.52 * w * w) * (0.72 + hash(seed + i * 7) * 0.5) : R; P.push([x + cos(q) * L, y + sin(q) * L]); } r.poly(P, c);
}
/** pointed at both ends, widest where it starts */
function spear(r, x, y, a, back, fore, w, c) { const C = cos(a), N = sin(a), h = w / 2; r.poly([[x - C * back, y - N * back], [x - N * h, y + C * h], [x + C * fore, y + N * fore], [x + N * h, y - C * h]], c); }
/** a line that opens towards the edge of the picture */
function ray(r, x, y, a, from, to, w, c) { const C = cos(a), N = sin(a), h = w / 2; r.poly([[x + C * from, y + N * from], [x + C * to - N * h, y + N * to + C * h], [x + C * to + N * h, y + N * to - C * h]], c); }
/** several spears as one shape with one dark contour, so that a small mark can be read on any backdrop. fn(put) is run twice */
function inked(r, o, fn) { fn((x, y, a, back, fore, w) => { if (w > 0.5) spear(r, x, y, a, back + 2, fore + 2.5, w + 3, o); }); fn((x, y, a, back, fore, w, c) => { if (w > 0.5) spear(r, x, y, a, back, fore, w, c); }); }
/** one lick of flame that bends as it goes, in nested flat tones */
function lick(r, x, y, a, L, w, bend, q, k = 0) {
  for (const [t, m] of [[2, 1], [3, 0.76], [4, 0.5], [5, 0.26]]) { if (t < 2 + k) continue; const A = [], B = [], l = L * (0.45 + 0.55 * m); for (let i = 0; i <= 5; i++) { const u = i / 5, b = a + bend * u * u, h = w * 0.5 * m * Math.pow(sin(Math.min(1, u * 0.86 + 0.14) * Math.PI), 0.8), X = x + cos(b) * l * u, Y = y + sin(b) * l * u; A.push([X - sin(b) * h, Y + cos(b) * h]); B.unshift([X + sin(b) * h, Y - cos(b) * h]); } r.poly(A.concat(B), q[t]); }
}
/** what each element throws out of the far side. g: size 0..1.3, u: 0 while held, 0..1 once let go, n: how many, f: drawing number */
const DRESS = {
  fire(r, x, y, a, R, g, u, n, f, q, s) { for (let i = 0; i < n; i++) { const o = i - (n - 1) / 2, k = 1 - Math.abs(o) / n, L = R * (0.75 + k * 0.7) * g * (0.86 + hash(s + i + f) * 0.3) * (1 + u * 0.5), b = a + o * 0.36; lick(r, x + cos(b) * R * (0.1 + u * 1.1), y + sin(b) * R * (0.1 + u * 1.1), b, L * (1 - u * 0.55), R * 0.36 * (1 - u * 0.8), (hash(s + i * 3 + f) - 0.5) * 0.9 - 0.25 * Math.sign(cos(a)), q, u > 0.5 ? 1 : 0); } },
  water(r, x, y, a, R, g, u, n, f, q, s) { // jets that arc over and break into drops
    const J = []; for (let i = 0; i < n; i++) { const o = i - (n - 1) / 2, b = a + o * 0.4 - 0.12 * Math.sign(cos(a)), L = R * (1.35 - Math.abs(o) * 0.13) * g * (0.85 + hash(s + i) * 0.3) * (1 + u * 0.35); for (let j = 1; j < 8; j++) { const v = j / 7; if (u > 0 && v < u * 1.15) continue; if (u > 0.25 && (j + i) % 2) continue; J.push([x + cos(b) * L * v, y + sin(b) * L * v + v * v * R * (0.35 + u * 0.7), Math.max(1, R * (0.15 - 0.09 * v + (j === 7 ? 0.05 : 0)) * (1 - u * 0.5))]); } }
    for (const [X, Y, w] of J) r.oval(X, Y, w + 1.4, w + 1.4, q[1]); for (const [X, Y, w] of J) r.oval(X, Y, w, w, q[3]); for (const [X, Y, w] of J) if (w > 1.6) r.oval(X - w * 0.25, Y - w * 0.3, w * 0.55, w * 0.5, q[5]); },
  ice(r, x, y, a, R, g, u, n, f, q, s) { for (let i = 0; i < n; i++) { const o = i - (n - 1) / 2, b = a + o * 0.34 + (hash(s + i) - 0.5) * 0.2, d = R * (0.22 + u * 1.2), L = R * (0.6 + hash(s + i * 3) * 0.62) * g * (1 - u * 0.5), w = R * 0.17 * (1 - u * 0.4), C = cos(b), N = sin(b), X = x + C * d, Y = y + N * d, tip = [X + C * L, Y + N * L], m = 0.34, A = [X + C * L * m - N * w, Y + N * L * m + C * w], B = [X + C * L * m + N * w, Y + N * L * m - C * w]; r.poly([[X - C * 2, Y - N * 2], [A[0] - N, A[1] + C], [tip[0] + C * 2, tip[1] + N * 2], [B[0] + N, B[1] - C]], q[1]); r.poly([[X, Y], A, tip], q[N * 1 > -0.2 ? 3 : 4]); r.poly([[X, Y], B, tip], q[4]); r.line(X, Y, tip[0], tip[1], WHITE); } },
  stone(r, x, y, a, R, g, u, n, f, q, s) { for (let i = 0; i < n; i++) { const o = i - (n - 1) / 2, b = a + o * 0.55 + (hash(s + i) - 0.5) * 0.25, d = R * (0.62 + hash(s + i * 3) * 0.62) * g * (1 + u * 1.5), z = R * (0.14 + hash(s + i * 7) * 0.12) * (1 - u * 0.5), t = hash(s + i * 5) * 6 + u * 4, X = x + cos(b) * d, Y = y + sin(b) * d + u * u * R * 0.7, P = [0, 1.3, 2.7, 4.1, 5.2].map((v, j) => [cos(v + t) * z * (0.85 + hash(s + i + j) * 0.4), sin(v + t) * z * (0.85 + hash(s + i + j) * 0.4)]); ray(r, X, Y, b + Math.PI, 0, R * 0.4 * (1 - u), z * 0.2, q[3]); r.poly(P.map(([v, w]) => [X + v * 1.3, Y + w * 1.3]), INKI); r.poly(P.map(([v, w]) => [X + v, Y + w]), stone[3]); r.poly(P.map(([v, w]) => [X + v * 0.62 - z * 0.2, Y + w * 0.62 - z * 0.25]), stone[5]); } },
  bolt(r, x, y, a, R, g, u, n, f, q, s) { if (u > 0.6 && f & 1) return; for (let i = 0; i < n; i++) { const o = i - (n - 1) / 2, b = a + o * 0.45, L = R * (0.9 + hash(s + i + f) * 0.6) * g; zap(r, x + cos(b) * L * u, y + sin(b) * L * u, x + cos(b) * L, y + sin(b) * L, s + i * 13 + f * 7, u > 0.3 ? 1 : 2, q[2], i % 2 === 0); } },
  air(r, x, y, a, R, g, u, n, f, q, s) { // plates of squeezed air, one behind the other, that run off along the blow
    for (let i = Math.min(3, n) - 1; i >= 0; i--) { const d = R * (0.3 + i * 0.36) * g * (1 + u * 1.3), H = R * (0.72 - i * 0.13) * g * (1 + u * 0.3), w = R * 0.2 * (1 - u) + 1, O = [], N = [], X = x + cos(a) * d, Y = y + sin(a) * d; for (let j = -5; j <= 5; j++) { const v = (j / 5) * 1.15, e = 1 - (j / 5) ** 2, p = [(cos(v) - 1) * H * 0.7, sin(v) * H], z = (k) => [X + cos(a) * (p[0] - k) - sin(a) * p[1], Y + sin(a) * (p[0] - k) + cos(a) * p[1]]; O.push(z(-1)); N.unshift(z(w * e + 1)); } r.poly(O.concat(N), q[1]); r.poly(O.concat(N).map(([v, h]) => [v - cos(a), h - sin(a)]), q[i ? 3 : 4]); } void f; void s; },
  body(r, x, y, a, R, g, u, n, f, q, s) { for (let i = 0; i < n + 2; i++) { const o = i - (n + 1) / 2, b = a + o * 0.42 + (hash(s + i) - 0.5) * 0.2, d = R * (0.5 + u * 0.8), L = R * (0.42 + hash(s + i * 3) * 0.4) * g * (1 - u); spear(r, x + cos(b) * (d + L * 0.4), y + sin(b) * (d + L * 0.4), b, L * 0.4, L, R * 0.09, q[i % 2 ? 3 : 4]); } },
};

// ───────── marks: how long each lives after time lets go, in effect ticks ─────────
const LAST = { catch: 7, light: 7, solid: 11, heavy: 16, guard: 9, perfect: 17, armor: 10, crush: 17, slam: 13, rupture: 18, free: 13, tech: 10, cut: 15 };
const DRAW = {
  catch(r, m, x, y, Q, g, u, f, back) { if (back) return; const R = (25 - 9 * (u || Math.min(1, m.t / 3))) * Q, k = 1 - u * 0.7; inked(r, INKI, (put) => { for (let i = 0; i < 4; i++) { const b = m.a + 0.78 + (i * TAU) / 4; put(x + cos(b) * R, y + sin(b) * R, b + Math.PI, 7 * Q * k, 6 * Q * k, 6 * Q * k, i % 2 ? bone[4] : WHITE); } }); },
  light(r, m, x, y, Q, g, u, f, back) { // a crossed spark, no more
    if (back) return; const k = Q * g * (1 - u), z = f ? 1 : 0.86; inked(r, m.q[0], (put) => { for (const [b, L, w, c] of [[1.45, 15 * z, 6.5, m.q[3]], [0, 27 + u * 14, 8, m.q[4]], [1.45, 9 * z, 4, WHITE], [0, 17, 5, WHITE]]) put(x, y, m.a + b, (b ? L : 13) * k, L * k, w * k, c); }); },
  solid(r, m, x, y, Q, g, u, f, back) {
    const R = 33 * Q, X = x + cos(m.a) * u * 16 * Q, Y = y + sin(m.a) * u * 16 * Q; if (back) { m.dress(r, x, y, m.a, R * 0.92, g, u, 3, f, m.q, m.s); return; }
    if (u >= 0.7) return; const k = g * (1 - u * 1.2); comet(r, X, Y, m.a, R * k, 7, m.s + f, m.q[2]); comet(r, X, Y, m.a, R * 0.84 * k, 7, m.s + f, m.q[4]); comet(r, X, Y, m.a, R * 0.46 * k, 6, m.s + f, WHITE); },
  heavy(r, m, x, y, Q, g, u, f, back) {
    const R = 52 * Q, X = x + cos(m.a) * u * 26 * Q, Y = y + sin(m.a) * u * 26 * Q; if (back) { m.dress(r, x, y, m.a, R, g, u, 5, f, m.q, m.s); if (u > 0) disc(r, x + cos(m.a) * u * 40 * Q, y + sin(m.a) * u * 40 * Q, m.a, (24 + 92 * ease(u)) * Q, Math.max(1, Math.round(7 * Q * (1 - u))), m.q, u); return; }
    if (u >= 0.6) return; const k = g * (1 - u * 1.3); comet(r, X, Y, m.a, R * k, 9, m.s + f, m.q[1]); comet(r, X, Y, m.a, R * 0.88 * k, 9, m.s + f, m.q[3]); comet(r, X, Y, m.a, R * 0.64 * k, 7, m.s + f, m.q[5]); comet(r, X, Y, m.a, R * 0.42 * k, 6, m.s + f, WHITE); },
  guard(r, m, x, y, Q, g, u, f, back) { // a hard plate across the line, and a flat fan thrown back along it
    if (back) return; const d = Math.sign(cos(m.a)) || 1, h = 26 * Q * g * (1 - u * 0.5), X = x - d * 3 * Q, A = m.shaky ? fire[4] : m.q[4], B = m.shaky ? fire[3] : m.q[3];
    inked(r, INKI, (put) => { for (let i = 0; i < 5; i++) { const o = i - 2, L = (31 - Math.abs(o) * 5) * Q * g * (1 - u); put(X + d * (8 + u * 30) * Q, y + o * (6.5 + u * 5) * Q, d > 0 ? o * 0.2 : Math.PI - o * 0.2, 3, L, (o ? 4 : 5.5) * Q * (1 - u * 0.7), i % 2 ? B : A); } if (u < 0.65) put(X, y, Math.PI / 2, h, h, 8 * Q * (1 - u), A); });
    if (u < 0.65) spear(r, X, y, Math.PI / 2, h * 0.8, h * 0.8, 4 * Q * (1 - u), WHITE); },
  perfect(r, m, x, y, Q, g, u, f, back) { // one long clean line and a ring that stays shut until time lets go
    if (back) { const L = 210 * Q * g * (1 - u); spear(r, x, y, 0, L, L, 5 * Q * (1 - u), m.q[3]); spear(r, x, y, 0, L * 0.7, L * 0.7, 2.4 * Q * (1 - u), WHITE); return; }
    const R = (30 + 50 * ease(u)) * Q * Math.min(1, g), w = Math.max(1, Math.round(4 * Q * (1 - u))), dash = u > 0.25 ? 14 : 0; r.ring(x, y, R + 1, R + 1, w + 2, m.q[1], 16, dash, 0.1); r.ring(x, y, R, R, w, u ? m.q[3] : m.q[4], 16, dash, 0.1); if (!u) { r.ring(x, y, R - w * 0.4, R - w * 0.4, 1, WHITE); for (let i = 0; i < 8; i++) { const b = (i / 8) * TAU; ray(r, x, y, b + Math.PI, -(R + 13 * Q), -(R + 4 * Q), 4 * Q, i % 2 ? m.q[4] : WHITE); } }
    if (u < 0.5) { const k = g * (1 - u * 2); for (const [b, L, w1] of [[0, 24, 6], [Math.PI / 2, 24, 6], [Math.PI / 4, 11, 5], [-Math.PI / 4, 11, 5]]) spear(r, x, y, b, L * Q * k, L * Q * k, w1 * Q * k, m.q[4]); for (const b of [0, Math.PI / 2]) spear(r, x, y, b, 15 * Q * k, 15 * Q * k, 4 * Q * k, WHITE); } },
  armor(r, m, x, y, Q, g, u, f, back) { // the blow flattens against something that does not give
    if (back) return; const d = Math.sign(cos(m.a)) || 1, X = x - d * 6 * Q; for (let i = 0; i < 6; i++) { const b = Math.PI / 2 + (i - 2.5) * 0.42, k = d > 0 ? 1 : -1, C = -sin(b) * k * 0.55, N = -cos(b), A = Math.atan2(N, C); spear(r, X + cos(A) * (9 + u * 18) * Q, y + sin(A) * (9 + u * 18) * Q, A, 1, 17 * Q * g * (1 - u), 4 * Q * (1 - u), m.q[i % 2 ? 3 : 4]); } if (u < 0.6) { const h = 15 * Q * g; r.poly([[X - 3 * Q, y - h], [X + 3 * Q, y - h], [X + 5 * Q, y], [X + 3 * Q, y + h], [X - 3 * Q, y + h], [X - 5 * Q, y]], INKI); r.poly([[X - 2 * Q, y - h + 1], [X + 2 * Q, y - h + 1], [X + 4 * Q, y], [X + 2 * Q, y + h - 1], [X - 2 * Q, y + h - 1], [X - 4 * Q, y]], m.q[3]); r.rect(Math.round(X - 1), Math.round(y - h + 2), 2, Math.round(h * 2 - 4), WHITE); } },
  crush(r, m, x, y, Q, g, u, f, back) { // the guard goes to pieces like a pane
    if (back) { if (u > 0) disc(r, x, y, Math.PI / 4, (20 + 86 * ease(u)) * Q, Math.max(1, Math.round(6 * Q * (1 - u))), m.q, u); return; }
    for (let i = 0; i < 12; i++) { const b = (i / 12) * TAU + hash(m.s + i) * 0.4, w = (1 + cos(b - m.a)) / 2, d = (13 + 8 * hash(m.s + i * 3) + (18 + 60 * w) * ease(u)) * Q, z = (6 + hash(m.s + i * 5) * 6) * Q * g * (1 - u * 0.75), X = x + cos(b) * d, Y = y + sin(b) * d + u * u * 26 * Q, t = b + u * 4 * (i % 2 ? 1 : -1), P = [[cos(t) * z * 1.5, sin(t) * z * 1.5], [cos(t + 2.3) * z * 0.8, sin(t + 2.3) * z * 0.8], [cos(t + 4) * z * 0.7, sin(t + 4) * z * 0.7]]; r.poly(P.map(([v, h]) => [X + v * 1.3, Y + h * 1.3]), m.q[0]); r.poly(P.map(([v, h]) => [X + v, Y + h]), m.q[i % 3 ? 3 : 4]); r.line(X + P[0][0], Y + P[0][1], X + P[1][0], Y + P[1][1], WHITE); }
    if (u < 0.4) { comet(r, x, y, m.a, 30 * Q * g * (1 - u * 2), 8, m.s + f, m.q[3]); comet(r, x, y, m.a, 17 * Q * g * (1 - u * 2), 7, m.s + f, WHITE); } },
  slam(r, m, x, y, Q, g, u, f, back) { // flattened on a wall: everything leaves sideways
    if (!back) { if (u < 0.5) for (const [R, c] of [[24, m.q[3]], [14, WHITE]]) comet(r, x, y, m.a + Math.PI, R * Q * g * (1 - u * 2), 7, m.s + f, c); return; } const d = Math.sign(cos(m.a)) || 1; for (let i = 0; i < 9; i++) { const o = (i - 4) / 4, b = d > 0 ? Math.PI + o * 1.35 : -o * 1.35, R = (24 + 26 * Math.abs(o)) * Q; spear(r, x + cos(b) * R * (0.4 + u), y + sin(b) * R * (0.4 + u), b, 3, R * g * (1 - u), 5 * Q * (1 - u), m.q[i % 2 ? 3 : 4]); } r.ring(x - d * u * 14 * Q, y, (5 + u * 16) * Q, (22 + 48 * ease(u)) * Q, Math.max(1, Math.round(5 * Q * (1 - u))), m.q[4], 16, u > 0.4 ? 9 : 0); },
  rupture(r, m, x, y, Q, g, u, f, back) { // pushed out all round at once
    if (back) { for (let i = 0; i < 12; i++) { const b = (i / 12) * TAU + 0.13, R0 = (38 + 84 * ease(u)) * Q; ray(r, x, y, b, R0 + (34 + (i % 3) * 16) * Q * (1 - u), R0, (i % 2 ? 9 : 14) * Q * (1 - u), m.q[i % 2 ? 3 : 4]); } return; }
    const R = (36 + 110 * ease(u)) * Q * Math.min(1, g); r.ring(x, y, R + 1, R * 0.9 + 1, Math.round(8 * Q * (1 - u)) + 2, m.q[0], 16, u > 0.45 ? 16 : 0); r.ring(x, y, R, R * 0.9, Math.max(1, Math.round(8 * Q * (1 - u))), m.q[3], 16, u > 0.45 ? 16 : 0); r.ring(x, y, R * 0.94, R * 0.85, Math.max(1, Math.round(3 * Q * (1 - u))), WHITE, 16, u > 0.35 ? 13 : 0); },
  free(r, m, x, y, Q, g, u, f, back) { // a small clean pop
    if (back) return; const v = ease(u), R = (12 + 22 * v) * Q, w = Math.max(1, Math.round(4 * Q * (1 - u))); r.ring(x, y, R + 1, R + 1, w + 2, INKI, 16, u > 0.5 ? 9 : 0); r.ring(x, y, R, R, w, WHITE, 16, u > 0.5 ? 9 : 0); inked(r, INKI, (put) => { for (let i = 0; i < 6; i++) { const b = (i / 6) * TAU + 0.52; put(x + cos(b) * (R + 9 * Q), y + sin(b) * (R + 9 * Q), b, 4 * Q * (1 - u), 7 * Q * (1 - u), 5 * Q * (1 - u), i % 2 ? m.q[3] : WHITE); } }); },
  tech(r, m, x, y, Q, g, u, f, back) { // two hands struck apart: a mark that opens to both sides
    if (back) return; const k = Q * g * (1 - u); inked(r, INKI, (put) => { put(x, y, Math.PI / 2, 27 * k, 27 * k, 8 * k, m.q[3]); for (const d of [1, -1]) for (const o of [0, 0.42, -0.42]) put(x + d * (4 + u * 26) * Q, y, d > 0 ? o : Math.PI - o, 2, (o ? 22 : 38) * k, (o ? 4 : 7) * k, o ? m.q[3] : m.q[4]); }); spear(r, x, y, Math.PI / 2, 18 * k, 18 * k, 4 * k, WHITE); spear(r, x, y, 0, (25 + u * 40) * k, (25 + u * 40) * k, 3 * k, WHITE); },
  cut(r, m, x, y, Q, g, u, f, back) { if (!back) return; const R = (72 - 50 * ease(u)) * Q; r.ring(x, y, R, R, Math.max(1, Math.round(4 * Q * (1 - u * 0.6))), m.q[4], 16, 10, u * 0.2); for (let i = 0; i < 7; i++) { const X = x + (i - 3) * 11 * Q; r.rect(Math.round(X), Math.round(m.fy - (14 + ((i * 5) % 7) * 6) * Q * (1 + u) * (1 - u * 0.5)), 2, Math.round(16 * Q * (1 - u)), m.q[i % 2 ? 3 : 4]); } },
};
const ease = (u) => 1 - (1 - u) * (1 - u) * (1 - u);
/** a shock front seen half from the side: flat across the line of the blow */
function disc(r, x, y, a, R, w, q, u) { const rx = R * (0.4 + 0.6 * Math.abs(sin(a))), ry = R * (0.4 + 0.6 * Math.abs(cos(a))), d = u > 0.35 ? Math.max(6, Math.round(R / 7)) : 0; r.ring(x, y, rx + 1, ry + 1, w + 2, q[1], 16, d); r.ring(x, y, rx, ry, w, u < 0.3 ? q[5] : q[4], 16, d); }

/** a still picture in a few hard cuts: [ends after ms, light?] */
const STILLS = { heavy: [[52, 0], [120, 1]], brief: [[96, 0]], ko: [[66, 0], [134, 1], [216, 0]] };

export function createImpact() {
  const M = [], NUM = [null, null], motes = [], sum = [0, 0]; let seed = 1, clock = 0, pic = null;
  const imp = {
    numbers: true, rays: true,
    /** put a mark at a point. k: a key of LAST; a: radians, y down */
    add(k, x, y, a, el, o) { if (M.length > 13) M.shift(); M.push({ k, x, y, a, el, q: heat(el), dress: DRESS[el] || DRESS.body, s: (seed = (seed * 37 + 11) % 991), t: 0, r: -1, ...o }); },
    /** a still picture: everything in two tones, the two of them cut out of it. i: who is hit */
    still(kind, el, x, y, a, i, now) { pic = { kind, el, x, y, a, i, at: now, s: (seed = (seed * 37 + 11) % 991) }; },
    /** the still picture to show at this instant, or null */
    picture(now) { if (!pic) return null; const e = now - pic.at, L = STILLS[pic.kind], n = L.findIndex((q) => e < q[0]); if (n < 0 || e < 0) { pic = null; return null; } pic.n = n; pic.light = L[n][1]; return pic; },
    drop() { pic = null; },
    /** add damage to the number of fighter i. fresh: a new combo begins; life: full health, so that a number is as large as it is bad */
    hurt(i, dmg, x, y, dir, el, fresh, tier, life = 640) {
      const o = NUM[i]; sum[i] = fresh ? dmg : sum[i] + dmg; if (!imp.numbers || !dmg) return; const v = sum[i], w = v * Math.sqrt(640 / life), z = Math.min(LARGEST, (w < 34 ? 0 : w < 72 ? 1 : w < 135 ? 2 : 3) + (tier > 3 ? 1 : 0)), q = heat(el), n = o || { s: { w: 0, h: 0, d: new Uint8Array(256), ox: 0, oy: 0 } };
      Object.assign(n, { v, z, x, y, dir, t: 0, vx: dir * (0.7 + z * 0.25), vy: -2.9 - z * 0.25, rest: -1, cols: tier < 2 && z < 1 ? [WHITE, bone[4], bone[3]] : [q[5], q[4], q[3]], key: '' }); NUM[i] = n;
    },
    total: (i) => sum[i],
    /** let the winner's element drift down over the scene for `n` effect ticks */
    settle(el, n, x, wait = 0) { motes.push({ el, n: n + wait, x, a: -wait }); },
    /** d effect ticks and e ticks of number time go by. held: the engine holds time on contact */
    advance(d, held, e = d, fx = null) {
      clock += d; let j = 0; for (const m of M) { m.t += d; if (m.r >= 0) m.r += d * 1.35; else if ((!held && m.t >= 2) || m.t > 110) m.r = 0; if (m.r < LAST[m.k]) M[j++] = m; } M.length = j;
      for (let i = 0; i < 2; i++) { const n = NUM[i]; if (!n) continue; n.t += e; if (n.t < 5) continue; if (n.rest >= 0) { n.rest += e; if (n.rest > 26) NUM[i] = null; continue; } n.x += n.vx * e; n.y += n.vy * e; n.vy += 0.17 * e; if (n.y > 4 && n.vy > 0) { n.y = 4; if (n.vy > 2.2) { n.vy *= -0.32; n.vx *= 0.5; } else n.rest = 0; } }
      j = 0; for (const m of motes) { m.n -= d; m.a += d; if (fx) while (m.a > 0) { m.a -= SETTLE[m.el] ? SETTLE[m.el](fx, m, (hash((seed = (seed * 37 + 11) % 991) + m.n) - 0.5) * 560 + m.x, hash(seed * 3 + m.n)) : 6; } if (m.n > 0) motes[j++] = m; } motes.length = j;
    },
    get busy() { return M.length > 0; },
    draw(r, c, layer) { const back = layer === 'back', f = Math.floor(clock / 3) % 2; for (const m of M) { const u = m.r < 0 ? 0 : Math.min(0.999, m.r / LAST[m.k]), g = m.r > 0 ? 1 : m.t < 1 ? 0.62 : m.t < 3 ? 1.14 : 1; m.fy = c.oy; DRAW[m.k](r, m, m.x * c.K + c.ox, m.y * c.K + c.oy, c.K, g, u, f * 17, back); } },
    /** over everything in the scene. still: comfort asks for calm, so numbers stay where they appear */
    drawNumbers(r, c, calm) {
      for (const n of NUM) { if (!n) continue; const pop = n.t < 2.5 && !calm, z = Math.min(LARGEST, n.z + (pop ? 1 : 0)), key = `${n.v}|${z}|${pop && n.t < 1.6}`; if (key !== n.key) { n.key = key; number(n.s, n.v, z, n.cols, pop && n.t < 1.6); } const s = n.s, life = n.rest >= 0 ? n.rest : 0; let x = Math.round(n.x * c.K + c.ox), y = Math.round((calm ? n.y0 ?? (n.y0 = n.y) : n.y) * c.K + c.oy); const m = (s.w >> 1) + 3; if (x < -30 || x > r.w + 30) continue; x = Math.max(m, Math.min(r.w - m, x)); y = Math.max(s.h + 2, Math.min(r.h - 2, y)); r.blit(s, x - s.ox, y - s.oy, { k: life < 14 ? 16 : Math.max(0, Math.round(16 * (1 - (life - 14) / 12))) }); }
    },
    /** the burst and the lines of a still picture. under: behind the two silhouettes */
    drawPicture(r, c, p, under) {
      const x = p.x * c.K + c.ox, y = p.y * c.K + c.oy, q = heat(p.el), Q = c.K, ko = p.kind !== 'heavy', far = Math.max(r.w * 1.2, r.h * 1.1), hot = p.light ? INKI : WHITE, warm = p.light ? q[1] : q[4];
      if (under) { if (!imp.rays) return; const L = ko ? [[0, 40], [0.2, 16], [-0.17, 20], [Math.PI + 0.1, 24], [Math.PI - 0.16, 12], [0.62, 12], [-0.7, 14]] : [[0.05, 20], [-0.3, 9], [Math.PI + 0.12, 12]]; for (const [o, w] of L) { ray(r, x, y, p.a + o, 18 * Q, far, w * 1.9, warm); ray(r, x, y, p.a + o, 30 * Q, far, w * 0.9, hot); } return; }
      const R = (ko ? 92 : 60) * Q, s = p.s + p.n * 5; if (ko) { spear(r, x, y, p.a, 150 * Q, 330 * Q, 34 * Q, warm); spear(r, x, y, p.a, 128 * Q, 290 * Q, 18 * Q, hot); } comet(r, x, y, p.a, R, 11, s, warm); comet(r, x, y, p.a, R * 0.8, 11, s, hot); comet(r, x, y, p.a, R * 0.36, 7, s, p.light ? WHITE : q[3]);
    },
    reset() { M.length = motes.length = 0; NUM[0] = NUM[1] = null; sum[0] = sum[1] = 0; pic = null; },
  };
  return imp;
}
/** what the winner leaves in the air. Each puts down one mote and says how many effect ticks to wait for the next */
const SETTLE = {
  dust(fx, m, x, h) { fx.burst('fall', x * 0.7, -60 - h * 190, { n: 1 }); return 1.7; },
  fire(fx, m, x, h) { if (h < 0.4) fx.burst('ember', x, -4 - h * 160, { n: 2, dir: 90, spread: 60, speed: 1.3, size: 3 + h * 4, life: 110 }); else fx.burst('ash', x, -40 - h * 230, { n: 2, speed: 0.6, spread: 360, size: 1.8 + h * 1.4 }); return 1.4; },
  water(fx, m, x, h) { fx.burst('drop', x, -70 - h * 230, { n: 1, dir: 268, spread: 5, speed: 2.6 + h, size: 2.6 + h * 1.6, grav: 0.07, life: 120 }); return 0.8; },
  earth(fx, m, x, h) { if (h < 0.45) fx.burst('fall', x, -60 - h * 320, { n: 1, size: 2 }); else fx.burst('chips', x, -120 - h * 160, { n: 1, dir: 270, spread: 20, speed: 0.8, size: 2 + h * 2.6, grav: 0.17, life: 120 }); return 2; },
  air(fx, m, x, h) { fx.burst('leaf', x, -80 - h * 200, { n: 1, dir: 300, spread: 90, speed: 0.9, size: 4.4 + h * 3 }); return 1.3; },
};
