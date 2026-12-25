// Pixel brushes for the stage painters: rock, clouds, plants, timber, brick, water. All of them write palette indexes into a
// Raster once, when a stage plate is made, so they may be slow and detailed. Light comes from the upper left.
import { I, step } from './palette.js';
import { BAYER } from './pixel.js';
import { hash } from './draw.js';

const NT = new Float32Array(65536); for (let i = 0, s = 7; i < 65536; i++) { s = (Math.imul(s, 1664525) + 1013904223) | 0; NT[i] = (s >>> 0) / 4294967296; }
/** fast value noise 0..1, feature size 1 */
export function vn(x, y = 0) { const a = Math.floor(x), b = Math.floor(y); let u = x - a, v = y - b; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); const p = ((b & 255) << 8) | (a & 255), q = ((b & 255) << 8) | ((a + 1) & 255), r = (((b + 1) & 255) << 8) | (a & 255), s = (((b + 1) & 255) << 8) | ((a + 1) & 255); const t = NT[p] + (NT[q] - NT[p]) * u, w = NT[r] + (NT[s] - NT[r]) * u; return t + (w - t) * v; }
export const h2 = (a, b) => NT[(((b * 73) & 255) << 8) | ((a * 31 + b * 7) & 255)];

/** vertical bands of colour with dithered seams. stops = [[row, index], ...] from the top; soft = rows of dither above each seam */
export function sky(r, stops, soft = 18) {
  for (let i = 0; i < stops.length; i++) { const [y, c] = stops[i], e = i + 1 < stops.length ? stops[i + 1][0] : r.h; r.rect(0, y, r.w, e - y, c); }
  for (let i = 1; i < stops.length; i++) { const [y, c] = stops[i], n = Math.min(soft, (y - stops[i - 1][0]) * 0.8); for (let k = 0; k < 4; k++) r.screen(0, Math.round(y - n + (k * n) / 4), r.w, Math.ceil(n / 4), c, 2 + k * 4); }
}
/** a cloud: lobes over a flat base. cols = [shadow, body, light, rim]; w wide, h tall, base at row y */
export function cloud(r, x, y, w, h, seed, cols, streaks = 3) {
  const n = Math.max(4, Math.round(w / 9)), L = []; for (let i = 0; i < n; i++) { const u = (i + 0.5) / n, bell = Math.pow(Math.sin(u * Math.PI), 0.8), R = h * (0.16 + bell * 0.3) * (0.7 + hash(seed + i * 1.7) * 0.6); L.push([x + (u - 0.5) * w + (hash(seed + i * 3) - 0.5) * 5, y - bell * h * 0.42 * (0.6 + hash(seed + i * 7) * 0.7), R * 1.25, R]); }
  for (let k = 0; k < cols.length; k++) { const s = [1, 0.84, 0.6, 0.34][k], dx = -k * 1.1, dy = -k * 1.3; for (const [cx, cy, rx, ry] of L) for (let j = Math.ceil(cy - ry * s + dy); j < Math.min(y - (k ? Math.min(k, 2) : 0), cy + ry * s + dy + (k ? 0 : h)); j++) { const q = j > cy + dy && k === 0 ? 0 : (j + 0.5 - cy - dy) / (ry * s); if (q * q >= 1) continue; const v = Math.sqrt(1 - q * q) * rx * s, a = Math.round(cx + dx - v), m = Math.round(cx + dx + v) - a; if (m > 1) r.rect(a, j, m, 1, cols[k]); } }
  for (let k = 0; k < streaks; k++) { const q = w * (0.55 - k * 0.14); if (q > 4) r.rect(Math.round(x - q / 2 + (hash(seed + k) - 0.5) * w * 0.4), y + 2 + k * 2 + (k > 1 ? 1 : 0), Math.round(q), 1, cols[k ? 0 : 1]); }
}
/**
 * A towering cloud with a flat, shaded underside. A few big lobes, painted tone by tone so that no lobe leaves an arc inside
 * another; one or two front lobes are painted on top to give it depth. cols = [shadow, body, light]
 */
export function cumulus(r, x, y, w, h, seed, cols) {
  const cap = (cx, cy, R, c, b) => { for (let j = Math.ceil(cy - R); j < Math.min(b, cy + R); j++) { const q = (j + 0.5 - cy) / R; if (q * q >= 1) continue; const v = Math.sqrt(1 - q * q) * R * 1.16, a = Math.round(cx - v), n = Math.round(cx + v) - a; if (n > 1) r.rect(a, j, n, 1, c); } };
  const mass = (L, b) => { for (const [a, c, R] of L) cap(a, c, R, cols[0], b); for (const [a, c, R] of L) cap(a - R * 0.1, c - R * 0.13, R * 0.88, cols[1], b - Math.round(h * 0.05)); for (const [a, c, R] of L) cap(a - R * 0.2, c - R * 0.24, R * 0.7, cols[2], b - Math.round(h * 0.14)); };
  const L = []; for (const [u, v, R] of [[0, 0.68, 0.32], [-0.2, 0.44, 0.27], [0.19, 0.46, 0.29], [-0.36, 0.2, 0.2], [0.36, 0.2, 0.21], [0, 0.3, 0.32], [-0.48, 0.07, 0.11], [0.49, 0.07, 0.12]]) L.push([x + (u + (hash(seed + u * 9) - 0.5) * 0.1) * w, y - (v + (hash(seed + v * 7) - 0.5) * 0.1) * h, R * h * (0.86 + hash(seed + u * 5 + v) * 0.3)]); mass(L, y);
  const s = hash(seed) > 0.5 ? 1 : -1; mass([[x + s * w * 0.13, y - h * 0.2, h * 0.21], [x + s * w * 0.27, y - h * 0.12, h * 0.15], [x - s * w * 0.02, y - h * 0.1, h * 0.14]], y);
}
/**
 * A rock face between x0 and x1 from top(x) down to row b: buttresses and ledges lit from the upper left.
 * ramp = tones dark..light; o: { sx, sy: feature size px, cut: strength of strata, seed, lip: draw a lit top edge, haze: index + rows }
 */
export function cliff(r, x0, x1, top, b, ramp, o = {}) {
  const sx = o.sx || 9, sy = o.sy || 22, seed = o.seed || 0, cut = o.cut ?? 1, m = ramp.length - 1, mid = o.mid ?? m / 2, lv = (x, y) => Math.floor((vn(x / sx + seed, y / sy + seed * 3) * 0.72 + vn(x / (sx * 0.38) + seed * 5, y / (sy * 0.3)) * 0.28) * 6);
  for (let x = Math.max(0, x0); x < Math.min(r.w, x1); x++) {
    const t = Math.round(top(x)); for (let y = Math.max(0, t); y < b; y++) {
      const st = Math.floor((y - t + vn(x / 14, seed) * 5) / (o.strata || 13)), ph = (y - t + vn(x / 14, seed) * 5) % (o.strata || 13), k = lv(x, y), a = lv(x - 1, y - 1), c = lv(x + 1, y + 1); let v = o.plain ? mid + (vn(x / sx + (y - t) / (sx * 1.6) + seed * 9, (y - t) / sy) - 0.5) * 3.4 : mid + (k > a ? 1 : 0) - (k < a ? 0.9 : 0) + (c < k ? -0.5 : 0) + (vn(x / (sx * 2.4) + seed * 9, y / (sy * 1.6)) - 0.5) * 1.5;
      if (cut) { if (ph < 1) v += cut; else if (ph < 2.2 && h2(x >> 2, st) > 0.4) v -= cut; } if (o.lip !== 0) { if (y - t < 1) v = m; else if (y - t < 3) v += 0.8; }
      if (o.base) v -= Math.max(0, 1 - (b - y) / o.base) * 1.2; const f = Math.floor(v), d = v - f; r.d[y * r.w + x] = ramp[Math.max(0, Math.min(m, f + (d * 16 > BAYER[((y & 3) << 2) | (x & 3)] * 0.5 + 6 ? 1 : 0)))];
    }
  }
}
/** one dressed block: lit top and left edges, shaded right and bottom, chips, sometimes a drill groove. c = ramp position */
export function block(r, x, y, w, h, R, c, seed) {
  const q = (d) => R[Math.max(0, Math.min(R.length - 1, c + d))]; r.rect(x, y, w, h, q(0)); if (w < 4 || h < 4) return; r.rect(x, y, w, 1, q(2)); r.rect(x, y + 1, w - 1, 1, q(1)); r.rect(x, y + 1, 1, h - 2, q(1)); r.rect(x + w - 1, y + 1, 1, h - 1, q(-1)); r.rect(x + 1, y + h - 1, w - 1, 1, q(-1)); if (h > 9) r.rect(x + w - 2, y + 3, 1, h - 5, hash(seed) > 0.4 ? q(-1) : q(0));
  for (let i = 0; i < (w * h) / 95; i++) { const u = x + 2 + Math.floor(hash(seed + i * 1.7) * (w - 7)), v = y + 3 + Math.floor(hash(seed + i * 2.9) * (h - 6)), l = 2 + Math.floor(hash(seed + i * 4.3) * 4), d = hash(seed + i) > 0.55 ? -1 : 1; r.rect(u, v, l, 1, q(d)); if (hash(seed + i * 6) > 0.6) r.rect(u + 1, v + 1, l - 1, 1, d < 0 ? q(-1) : q(0)); }
  if (hash(seed * 3) > 0.62 && w > 16) for (let k = 0; k < 3; k++) { const u = x + 5 + k * Math.floor((w - 8) / 3); r.rect(u, y + 2, 1, Math.min(h - 4, 7 + Math.floor(hash(seed + k) * 5)), q(-1)); r.rect(u + 1, y + 2, 1, 4, q(1)); }
  if (hash(seed * 5) > 0.7) { const u = x + w - 4 - Math.floor(hash(seed) * 5); r.rect(u, y, x + w - u, 2, q(-1)); r.rect(u, y + 2, x + w - u, 1, q(1)); }
}
/** grass tuft growing from row y */
export function tuft(r, x, y, n, seed, cols = I.leaf, c = 2) { for (let k = 0; k < n; k++) { const u = x + k * 2, l = 2 + Math.floor(hash(seed + k * 3.3) * 5 * Math.sin(((k + 0.7) / n) * Math.PI) + 0.5); r.rect(u, y - l, 1, l, cols[c]); r.px(u + (hash(seed + k) > 0.5 ? 1 : -1), y - l, cols[c + 1]); r.rect(u + 1, y - l + 2, 1, Math.max(1, l - 2), cols[c - 1]); } r.rect(x - 1, y, n * 2 + 1, 1, cols[c - 1]); }
/** moss or ivy hanging over an edge */
export function moss(r, x, y, w, seed, cols = I.leaf, c = 2) { for (let i = 0; i < w; i++) { const l = 1 + Math.floor(vn(i / 3 + seed, seed) * 7 * Math.sin(((i + 0.5) / w) * Math.PI)); r.rect(x + i, y, 1, l, cols[c]); r.px(x + i, y + l - 1, cols[c - 1]); if (h2(i, seed | 0) > 0.6) r.px(x + i, y, cols[c + 1]); } }
/** round bush or tree crown: clumps with lit tops and leaf speckle */
export function bush(r, x, y, w, h, seed, cols = I.leaf, c = 1) {
  const n = Math.max(3, Math.round(w / 7)), L = []; for (let i = 0; i < n; i++) { const u = (i + 0.5) / n, R = h * (0.3 + hash(seed + i) * 0.16); L.push([x + (u - 0.5) * w * 0.8, y - h * 0.3 - Math.sin(u * Math.PI) * h * 0.42 * (0.7 + hash(seed + i * 5) * 0.5), R * 1.2, R]); }
  for (const [d, s, o] of [[0, 1, 0], [1, 0.78, 1.4], [2, 0.45, 2.6]]) for (const [a, b, p, q] of L) r.oval(a - o * 0.7, b - o, p * s, q * s, cols[Math.min(cols.length - 1, c + d)]);
  for (let i = 0; i < (w * h) / 22; i++) { const u = Math.round(x + (hash(seed + i * 1.3) - 0.5) * w), v = Math.round(y - hash(seed + i * 2.7) * h), k = r.at(u, v), z = cols.indexOf(k); if (z > 0) { r.rect(u, v, 2, 1, cols[Math.max(0, Math.min(cols.length - 1, z + (hash(seed + i * 9) > 0.45 ? 1 : -1)))]); } }
}
/** conifer built from ragged skirts */
export function pine(r, x, y, h, seed, cols = I.leaf, c = 1) {
  r.rect(x - 1, y - Math.round(h * 0.2), 2, Math.round(h * 0.2), I.clay[0]); const n = Math.max(3, Math.round(h / 8)); for (let k = 0; k < n; k++) { const v = k / n, b = Math.round(y - h * 0.12 - v * h * 0.84), H = Math.round((h / n) * 1.7), W = (1 - v) * h * 0.26 + 2; for (let j = 0; j < H; j++) { const w = Math.round((W * (H - j)) / H + (h2(j + k * 9, seed) - 0.4) * 3); r.rect(x - w, b - j, w * 2, 1, cols[c]); r.rect(x - w, b - j, Math.max(1, Math.round(w * 0.7)), 1, cols[c + 1]); if (j < 2) r.rect(x - w, b - j, w * 2, 1, cols[Math.max(0, c - 1)]); else if (h2(j, k + seed) > 0.6) r.rect(x - w + 1, b - j, 2, 1, cols[c + 2] ?? cols[c + 1]); } }
}
/** squared timber with grain and bolts; ink = outline index or 0 */
export function beam(r, x, y, w, h, R = I.clay, c = 1, ink = 0) {
  if (ink) r.rect(x - 1, y - 1, w + 2, h + 2, ink); r.rect(x, y, w, h, R[c]); if (w >= h) { r.rect(x, y, w, 1, R[c + 2]); if (h > 3) r.rect(x, y + 1, w, 1, R[c + 1]); r.rect(x, y + h - 1, w, 1, R[Math.max(0, c - 1)]); for (let k = 5; k < w - 4; k += 9 + ((k * 7) % 8)) r.rect(x + k, y + 1 + ((k * 3) % Math.max(1, h - 2)), 4, 1, R[c - 1] || R[0]); }
  else { r.rect(x, y, 1, h, R[c + 2]); if (w > 3) r.rect(x + 1, y, 1, h, R[c + 1]); r.rect(x + w - 1, y, 1, h, R[Math.max(0, c - 1)]); for (let k = 6; k < h - 4; k += 11 + ((k * 7) % 9)) r.rect(x + 1 + ((k * 3) % Math.max(1, w - 2)), y + k, 1, 4, R[c - 1] || R[0]); }
}
export function strut(r, x0, y0, x1, y1, w, R = I.clay, c = 1, ink = 0) { if (ink) r.line(x0, y0, x1, y1, ink, w + 2); r.line(x0, y0, x1, y1, R[c], w); r.line(x0, y0 - (w >> 1), x1, y1 - (w >> 1), R[c + 1], 1); }
/** laid brick over any span: fn(x, y) gives the ramp position of the surface (float) or null for nothing */
export function brick(r, x0, x1, y0, y1, R, fn, bw = 9, bh = 5) {
  for (let y = Math.max(0, y0); y < Math.min(r.h, y1); y++) { const row = Math.floor((y - y0) / bh), v = (y - y0) % bh, sh = row & 1 ? bw >> 1 : 0; for (let x = Math.max(0, x0); x < Math.min(r.w, x1); x++) { let t = fn(x, y); if (t === null) continue; const u = (((x + sh) % bw) + bw) % bw, k = h2(Math.floor((x + sh) / bw), row); if (v === bh - 1 || u === bw - 1) t -= 1; else { t += k > 0.8 ? 0.7 : k < 0.18 ? -0.7 : 0; if (v === 0) t += 0.6; } const f = Math.floor(t), d = t - f; r.d[y * r.w + x] = R[Math.max(0, Math.min(R.length - 1, f + (d * 16 > BAYER[((y & 3) << 2) | (x & 3)] + 0.5 ? 1 : 0)))]; } }
}
/** open water from row y0 to y1: bands that widen towards us, broken by dashes. cols dark..light */
export function water(r, y0, y1, cols, seed = 0, sun = null) {
  const m = cols.length - 1; for (let y = Math.max(0, y0); y < Math.min(r.h, y1); y++) { const v = (y - y0) / (y1 - y0), base = m - 1 - v * (m - 1.6), f = Math.floor(base); r.rect(0, y, r.w, 1, cols[Math.max(0, f)]); r.screen(0, y, r.w, 1, cols[Math.min(m, f + 1)], Math.round((base - f) * 16)); }
  const n = ((y1 - y0) * r.w) / 90; for (let i = 0; i < n; i++) { const v = Math.pow(hash(seed + i * 1.1), 0.8), y = Math.floor(y0 + v * (y1 - y0)), l = 2 + Math.floor((2 + v * 16) * hash(seed + i * 2.3)), x = Math.floor(hash(seed + i * 3.7) * r.w), c = r.at(x, y), z = cols.indexOf(c); if (z >= 0) r.rect(x, y, l, 1, cols[Math.max(0, Math.min(m, z + (hash(seed + i * 5) > 0.42 ? 1 : -1)))]); }
  if (sun) for (let y = y0; y < y1; y++) { const v = (y - y0) / (y1 - y0); for (let k = 0; k < 3; k++) if (h2(y, k) > 0.3) { const l = 1 + Math.floor(h2(y + 9, k) * (4 + v * 9)); r.rect(Math.round(sun.x + (h2(y + 3, k) - 0.5) * (sun.w * (0.6 + v * 1.5))), y, l, 1, sun.c); } }
}
export { step };
