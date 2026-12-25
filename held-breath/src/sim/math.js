// Deterministic maths. The simulation may only use + - * / Math.sqrt, Math.abs,
// Math.floor/round/min/max and the helpers here. Math.sin/cos/pow/atan2/hypot are
// allowed to differ between browsers, which would desync online matches.
const PI = 3.141592653589793;
const SIN = new Float64Array(91);
for (let d = 0; d <= 90; d++) {
  const x = (d * PI) / 180, x2 = x * x;
  let term = x, sum = x;
  for (let n = 1; n < 12; n++) { term = (-term * x2) / (2 * n * (2 * n + 1)); sum += term; }
  SIN[d] = sum;
}
SIN[0] = 0; SIN[90] = 1; SIN[30] = 0.5;

/** sine of a whole number of degrees */
export function sind(d) {
  d = Math.round(d) % 360; if (d < 0) d += 360;
  if (d <= 90) return SIN[d];
  if (d <= 180) return SIN[180 - d];
  if (d <= 270) return -SIN[d - 180];
  return -SIN[360 - d];
}
export const cosd = (d) => sind(Math.round(d) + 90);

/** angle of (x,y) in whole degrees, 0..359; y grows DOWN on screen, so this is a plain atan2(y,x) */
export function atan2d(y, x) {
  if (x === 0 && y === 0) return 0;
  const ax = Math.abs(x), ay = Math.abs(y);
  let lo = 0, hi = 90;
  while (hi - lo > 1) { const m = (lo + hi) >> 1; if (ay * SIN[90 - m] >= ax * SIN[m]) lo = m; else hi = m; }
  const eLo = Math.abs(ay * SIN[90 - lo] - ax * SIN[lo]), eHi = Math.abs(ay * SIN[90 - hi] - ax * SIN[hi]);
  let a = eLo <= eHi ? lo : hi;
  if (x < 0) a = 180 - a;
  if (y < 0) a = 360 - a;
  return a % 360;
}
export const len = (x, y) => Math.sqrt(x * x + y * y);
export const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
export const lerp = (a, b, t) => a + (b - a) * t;
export const approach = (v, to, by) => (v < to ? Math.min(to, v + by) : Math.max(to, v - by));
export const sign = (v) => (v < 0 ? -1 : 1);

/** AABB overlap, both given as centre + full size */
export const overlap = (ax, ay, aw, ah, bx, by, bw, bh) =>
  Math.abs(ax - bx) * 2 < aw + bw && Math.abs(ay - by) * 2 < ah + bh;

/** seeded random in [0,1); advances s.rng */
export function rnd(s) {
  s.rng = (s.rng + 0x6d2b79f5) | 0;
  let t = Math.imul(s.rng ^ (s.rng >>> 15), 1 | s.rng);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}
