// The pixel machine. The whole picture is one small buffer of palette indexes and everything ends up in it:
//  * Raster: hard-edged drawing straight into the buffer (particles, floor, shadows, stages, finished sprites)
//  * Scratch: a small canvas for look modules that draw with paths. grab() reads back only what was drawn, cuts alpha hard
//    (flat translucent areas become ordered 4x4 dither), snaps to the palette, and returns a cropped sprite
//  * form() shades a sprite's flat regions as volumes, tidy() removes stray pixels, outline() adds the one-pixel contour.
import { LUT, WORD, INKI, POS, step, idx, N_COL } from './palette.js';
import { makeCanvas } from './draw.js';

/** art pixels per world unit. Zooming out redraws the world at a smaller size; pixels on the screen never change size */
export const ART = 0.8, ARTS = [1.2, 1, 0.8, 0.65, 0.5]; // art px per world unit: the zoom steps. The camera picks from them by window size

export const BAYER = new Uint8Array([0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]);
/** contour colour where light falls on the edge (upper left): the darkest tone of the same material. Elsewhere ink. */
const LIT_LINE = new Uint8Array(256); for (let k = 1; k < N_COL; k++) LIT_LINE[k] = POS[k] >= 2 ? step(k, -5) : INKI;

export class Raster {
  constructor(w, h) { this.resize(w, h); }
  resize(w, h) { this.w = Math.max(1, w | 0); this.h = Math.max(1, h | 0); this.d = new Uint8Array(this.w * this.h); return this; }
  fill(c) { this.d.fill(c); }
  px(x, y, c) { if (x >= 0 && y >= 0 && x < this.w && y < this.h) this.d[y * this.w + x] = c; }
  at(x, y) { return x >= 0 && y >= 0 && x < this.w && y < this.h ? this.d[y * this.w + x] : 0; }
  rect(x, y, w, h, c) { const x0 = x < 0 ? 0 : x, x1 = x + w > this.w ? this.w : x + w; if (x1 <= x0) return; for (let j = y < 0 ? 0 : y, e = Math.min(this.h, y + h); j < e; j++) this.d.fill(c, j * this.w + x0, j * this.w + x1); }
  /** dithered rectangle: k of 16 pixels take colour c */
  screen(x, y, w, h, c, k) { if (k >= 16) return this.rect(x, y, w, h, c); const x0 = Math.max(0, x), x1 = Math.min(this.w, x + w); for (let j = Math.max(0, y), e = Math.min(this.h, y + h); j < e; j++) { const r = (j & 3) << 2, o = j * this.w; for (let i = x0; i < x1; i++) if (BAYER[r | (i & 3)] < k) this.d[o + i] = c; } }
  /** recolour a rectangle through a table */
  tone(x, y, w, h, map, k = 16) { const x0 = Math.max(0, x), x1 = Math.min(this.w, x + w); for (let j = Math.max(0, y), e = Math.min(this.h, y + h); j < e; j++) { const r = (j & 3) << 2, o = j * this.w; for (let i = x0; i < x1; i++) if (k >= 16 || BAYER[r | (i & 3)] < k) this.d[o + i] = map[this.d[o + i]]; } }
  /** filled ellipse with no lone pixel at its poles; k < 16 dithers, map recolours what is there instead of painting */
  oval(cx, cy, rx, ry, c, k = 16, map = null) {
    if (rx < 0.75) { if (k > 7) this.px(Math.floor(cx), Math.floor(cy), c); return; } const y0 = Math.ceil(cy - ry - 0.5), y1 = Math.floor(cy + ry - 0.5), least = rx > 2.4 ? 3 : 1;
    for (let y = y0; y <= y1; y++) { const q = (y + 0.5 - cy) / (ry || 1), w = Math.sqrt(Math.max(0, 1 - q * q)) * rx, a = Math.round(cx - w), n = Math.round(cx + w) - a; if (n < least) continue; if (map) this.tone(a, y, n, 1, map, k); else this.screen(a, y, n, 1, c, k); }
  }
  /** ring t px thick; dash = number of dashes round it (0 = closed), turn rotates them */
  ring(cx, cy, rx, ry, t, c, k = 16, dash = 0, turn = 0) {
    if (rx <= 0.5) return; const y0 = Math.max(0, Math.floor(cy - ry)), y1 = Math.min(this.h - 1, Math.ceil(cy + ry)), ix = Math.max(0, rx - t), iy = Math.max(0, ry - Math.max(1, (t * ry) / rx));
    for (let y = y0; y <= y1; y++) { const q = (y + 0.5 - cy) / (ry || 1); if (q * q >= 1) continue; const w = Math.sqrt(1 - q * q) * rx, p = (y + 0.5 - cy) / (iy || 1), v = iy > 0 && p * p < 1 ? Math.sqrt(1 - p * p) * ix : 0; for (const s of [-1, 1]) { const a = Math.round(s < 0 ? cx - w : cx + v), b = Math.max(a + 1, Math.round(s < 0 ? cx - v : cx + w)); for (let x = a; x < b; x++) { if (k < 16 && BAYER[((y & 3) << 2) | (x & 3)] >= k) continue; if (dash) { const an = Math.atan2((y - cy) / (ry || 1), (x - cx) / rx) / 6.2832 + 1 + turn; if ((an * dash) % 1 > 0.62) continue; } this.px(x, y, c); } } }
  }
  /** hard line, w px thick; on/off makes dashes */
  line(x0, y0, x1, y1, c, w = 1, on = 0, off = 0) { x0 = Math.round(x0); y0 = Math.round(y0); x1 = Math.round(x1); y1 = Math.round(y1); const dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1; let e = dx + dy, n = 0; const o = (w - 1) >> 1; for (;;) { if (!on || n % (on + off) < on) { if (w <= 1) this.px(x0, y0, c); else this.rect(x0 - o, y0 - o, w, w, c); } if ((x0 === x1 && y0 === y1) || ++n > 4000) break; const q = 2 * e; if (q >= dy) { e += dy; x0 += sx; } if (q <= dx) { e += dx; y0 += sy; } } }
  /** solid polygon by scanline, pts = [[x, y], ...]; k < 16 dithers it */
  poly(pts, c, k = 16) {
    let t = 1e9, b = -1e9; for (const p of pts) { if (p[1] < t) t = p[1]; if (p[1] > b) b = p[1]; } const n = pts.length, X = [];
    for (let y = Math.max(0, Math.floor(t)); y <= Math.min(this.h - 1, Math.ceil(b)); y++) { X.length = 0; const s = y + 0.5; for (let i = 0; i < n; i++) { const p = pts[i], q = pts[(i + 1) % n]; if ((p[1] <= s) !== (q[1] <= s)) X.push(p[0] + ((s - p[1]) * (q[0] - p[0])) / (q[1] - p[1])); } X.sort((u, v) => u - v); for (let i = 0; i + 1 < X.length; i += 2) { const a = Math.round(X[i]), w = Math.round(X[i + 1]) - a; if (w > 0) this.screen(a, y, w, 1, c, k); } }
  }
  /** copy a sprite {w, h, d}. map: remap table; flat: one colour; k: dither share; x0, x1: columns; flip: upside down */
  blit(s, x, y, o = NONE) {
    x = Math.round(x); y = Math.round(y); const { map, flat, k = 16, flip } = o, W = this.w, d = this.d, sd = s.d, a = Math.max(o.x0 || 0, -x, o.clip ? o.clip[0] - x : 0), b = Math.min(o.x1 ?? s.w, W - x, o.clip ? o.clip[1] - x : 1e9), e = Math.min(s.h, this.h - y, o.y1 ?? 1e9);
    for (let j = Math.max(0, -y, o.y0 || 0); j < e; j++) { let p = (y + j) * W + x + a, q = (flip ? s.h - 1 - j : j) * s.w + a; const r = ((y + j) & 3) << 2; for (let i = a; i < b; i++, p++, q++) { const c = sd[q]; if (c && (k >= 16 || BAYER[r | ((x + i) & 3)] < k)) d[p] = flat || (map ? map[c] : c); } }
  }
  /** a wide stage plate. Rows known to be solid are copied whole, empty ones skipped */
  plate(s, x, y) {
    x |= 0; y |= 0; const W = this.w, d = this.d, a = Math.max(0, -x), b = Math.min(s.w, W - x); if (b <= a) return;
    for (let j = Math.max(0, -y), e = Math.min(s.h, this.h - y); j < e; j++) { const p = (y + j) * W + x, q = j * s.w, f = s.rows ? s.rows[j] : 1; if (f === 0) continue; if (f === 2) { d.set(s.d.subarray(q + a, q + b), p + a); continue; } for (let i = a; i < b; i++) { const c = s.d[q + i]; if (c) d[p + i] = c; } }
  }
  /** note which rows are empty (0), mixed (1) or solid (2) */
  index() { this.rows = new Uint8Array(this.h); for (let j = 0; j < this.h; j++) { let n = 0; for (let i = 0, o = j * this.w; i < this.w; i++) if (this.d[o + i]) n++; this.rows[j] = n === 0 ? 0 : n === this.w ? 2 : 1; } return this; }
  recolor(map) { const d = this.d; for (let i = 0; i < d.length; i++) d[i] = map[d[i]]; }
  toWords(u32) { const d = this.d; for (let i = 0; i < d.length; i++) u32[i] = WORD[d[i]]; }
}
const NONE = {};

// ───────── sprite passes: s = { w, h, d }, d may be longer than w * h ─────────
let A1 = new Uint8Array(1), A2 = new Uint8Array(1), F1 = new Float32Array(1), F2 = new Float32Array(1), OUT = new Uint8Array(1);
const grow = (n) => { if (A1.length < n) { A1 = new Uint8Array(n * 2); A2 = new Uint8Array(n * 2); F1 = new Float32Array(n * 2); F2 = new Float32Array(n * 2); OUT = new Uint8Array(n * 2); } };
const DIR = [[1, 1, 1], [1, 0, 0.8], [0, 1, 0.8]];
/**
 * Form shading. Every flat region of one colour becomes a volume lit from the upper left: count how far the region runs
 * towards the light and away from it, and pick one of five ramp tones from the ratio. Colours already at the bottom of their
 * ramp are lifted by one so that black cloth still shows its folds. keep: predicate table of indexes that stay as drawn.
 */
export function form(s, { cap = 12, keep = null } = {}) {
  const { w, h, d } = s, n = w * h; grow(n); F1.fill(0, 0, n); F2.fill(0, 0, n);
  for (const [dx, dy, wt] of DIR) {
    A1.fill(0, 0, n); A2.fill(0, 0, n); const o = dy * w + dx;
    for (let y = dy; y < h; y++) for (let x = dx, p = y * w + dx; x < w; x++, p++) { const c = d[p]; if (c && d[p - o] === c) { const v = A1[p - o]; A1[p] = v < cap ? v + 1 : cap; F1[p] += A1[p] * wt; } }
    for (let y = h - 1 - dy; y >= 0; y--) for (let x = w - 1 - dx, p = y * w + x; x >= 0; x--, p--) { const c = d[p]; if (c && d[p + o] === c) { const v = A2[p + o]; A2[p] = v < cap ? v + 1 : cap; F2[p] += A2[p] * wt; } }
  }
  for (let p = 0; p < n; p++) {
    const c = d[p]; if (!c || c === INKI || (keep && keep[c])) continue; const a = F1[p], m = a + F2[p]; let k = 0;
    if (m >= 4) { const t = (a + 0.7) / (m + 1.4); k = t < 0.17 ? (m > 13 ? 2 : 1) : t < 0.38 ? 1 : t < 0.7 ? 0 : t < 0.88 ? -1 : m > 13 ? -2 : -1; }
    if (POS[c] < 1) k = Math.max(0, k + 1); else if (POS[c] + k < 1) k = 1 - POS[c]; if (k) d[p] = step(c, k);
  }
  return s;
}
/** remove lone pixels and pinholes, so shapes read as clean clusters */
export function tidy(s) {
  const { w, h, d } = s; for (let y = 1; y < h - 1; y++) for (let x = 1, p = y * w + 1; x < w - 1; x++, p++) {
    const c = d[p], l = d[p - 1], q = d[p + 1], t = d[p - w], b = d[p + w]; if (!c) { if (l && q && t && b) d[p] = b; continue; } if (!l && !q && !t && !b) { d[p] = 0; continue; }
    if (c !== l && c !== q && c !== t && c !== b && d[p - w - 1] !== c && d[p - w + 1] !== c && d[p + w - 1] !== c && d[p + w + 1] !== c) { const m = l && (l === q || l === t || l === b) ? l : q && (q === t || q === b) ? q : t && t === b ? t : 0; if (m) d[p] = m; }
  }
  return s;
}
/** one-pixel contour round everything opaque: a dark tone of the material where light falls, ink in the shade */
export function outline(s, ink = 0) { const { w, h, d } = s, n = w * h; grow(n); OUT.set(d.subarray(0, n)); for (let y = 0, p = 0; y < h; y++) for (let x = 0; x < w; x++, p++) { if (d[p]) continue; const r = x < w - 1 ? d[p + 1] : 0, b = y < h - 1 ? d[p + w] : 0, l = x ? d[p - 1] : 0, t = y ? d[p - w] : 0; if (l || t) OUT[p] = ink || INKI; else if (r || b) OUT[p] = ink || LIT_LINE[b || r]; } d.set(OUT.subarray(0, n)); return s; }

export const newSprite = () => ({ w: 0, h: 0, d: new Uint8Array(1024), ox: 0, oy: 0 });
let TMP = new Uint8Array(1);
/** canvas for path drawing at buffer resolution */
export class Scratch {
  constructor() { this.c = null; }
  resize(w, h) { if (this.c && this.w >= w && this.h >= h) return; this.w = Math.max(w, this.w || 0); this.h = Math.max(h, this.h || 0); this.c = makeCanvas(this.w, this.h); this.g = this.c ? this.c.getContext('2d', { willReadFrequently: true }) : null; }
  /** clear a region (art px) and set the transform: k art px per world unit, world origin at (ox, oy) */
  begin(x0, y0, x1, y1, k, ox, oy) { const g = this.g; this.x0 = Math.max(0, Math.floor(x0)); this.y0 = Math.max(0, Math.floor(y0)); this.x1 = Math.min(this.w, Math.ceil(x1)); this.y1 = Math.min(this.h, Math.ceil(y1)); const w = this.x1 - this.x0, h = this.y1 - this.y0; if (w <= 0 || h <= 0) return null; g.setTransform(1, 0, 0, 1, 0, 0); g.globalAlpha = 1; g.globalCompositeOperation = 'source-over'; g.clearRect(this.x0 - 1, this.y0 - 1, w + 2, h + 2); g.setTransform(k, 0, 0, k, ox, oy); g.lineJoin = 'round'; g.lineCap = 'round'; return g; }
  /** read back, cut, snap, crop into sprite s (its ox, oy is where its corner sits in the scratch). s.touch: drawn up to the region's edge */
  grab(s) {
    const { x0, y0 } = this, w = this.x1 - x0, h = this.y1 - y0, n = w * h, im = this.g.getImageData(x0, y0, w, h), a = im.data, u = new Uint32Array(a.buffer); if (TMP.length < n) TMP = new Uint8Array(n * 2); const T = TMP; let l = w, r = -1, t = h, b = -1;
    for (let y = 0, p = 0; y < h; y++) for (let x = 0; x < w; x++, p++) { if (u[p] === 0) { T[p] = 0; continue; } const q = p << 2, v = a[q + 3]; if (v < 14 || (v < 250 && !cut(a, q, v, x, y, w, h, x + x0, y + y0))) { T[p] = 0; continue; } T[p] = LUT[((a[q] >> 3) << 10) | ((a[q + 1] >> 3) << 5) | (a[q + 2] >> 3)]; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; b = y; }
    if (r < 0) { s.w = s.h = 0; s.touch = false; return s; }
    // a blended pixel between two flat colours belongs to one of them, not to a third
    for (let y = Math.max(1, t); y <= Math.min(h - 2, b); y++) for (let x = Math.max(1, l), p = y * w + x; x <= Math.min(w - 2, r); x++, p++) { const c = T[p]; if (!c) continue; let e = T[p - 1], f = T[p + 1], o = 1; if (e === c || f === c || !e || !f || e === f) { e = T[p - w]; f = T[p + w]; o = w; if (e === c || f === c || !e || !f || e === f) continue; } if (between(a, p, o)) T[p] = nearer(a, p, o) ? e : f; }
    s.touch = (l === 0 && x0 > 0) || (t === 0 && y0 > 0) || (r === w - 1 && this.x1 < this.w) || (b === h - 1 && this.y1 < this.h);
    const W = r - l + 3, H = b - t + 3; if (s.d.length < W * H) s.d = new Uint8Array(W * H * 2); s.d.fill(0, 0, W * H); for (let y = 0; y < H - 2; y++) s.d.set(T.subarray((t + y) * w + l, (t + y) * w + r + 1), (y + 1) * W + 1); s.w = W; s.h = H; s.ox = x0 + l - 1; s.oy = y0 + t - 1; return s; // one empty pixel all round for the contour
  }
}
/** is this half-covered pixel on? Edges of solids cut at half; thin strokes survive; flat translucent areas dither */
function cut(s, q, a, x, y, w, h, X, Y) {
  const l = x ? s[q - 1] : 0, r = x < w - 1 ? s[q + 7] : 0, k = w * 4, t = y ? s[q - k + 3] : 0, b = y < h - 1 ? s[q + k + 3] : 0, mx = Math.max(l, r, t, b), mn = Math.min(l, r, t, b);
  if (mx - a > 24) return a >= 128; if (a - mn > 24 && a >= 100) return true; return a * 16 > (BAYER[((Y & 3) << 2) | (X & 3)] + 0.5) * 255;
}
const dist = (s, a, b) => Math.abs(s[a] - s[b]) + Math.abs(s[a + 1] - s[b + 1]) + Math.abs(s[a + 2] - s[b + 2]);
const between = (s, p, o) => { const c = p << 2, a = (p - o) << 2, b = (p + o) << 2; return dist(s, a, c) + dist(s, c, b) <= dist(s, a, b) + 26; };
const nearer = (s, p, o) => dist(s, (p - o) << 2, p << 2) <= dist(s, p << 2, (p + o) << 2);

/** show a raster on a canvas context, each art pixel N device pixels wide, hard edges. cache: any object kept by the caller */
export function present(r, g, N, x = 0, y = 0, cache = {}) {
  if (!cache.c || cache.w !== r.w || cache.h !== r.h) { cache.w = r.w; cache.h = r.h; cache.c = makeCanvas(r.w, r.h); cache.g = cache.c.getContext('2d'); cache.im = cache.g.createImageData(r.w, r.h); cache.u = new Uint32Array(cache.im.data.buffer); }
  r.toWords(cache.u); cache.g.putImageData(cache.im, 0, 0); g.setTransform(1, 0, 0, 1, 0, 0); g.globalAlpha = 1; g.globalCompositeOperation = 'source-over'; g.imageSmoothingEnabled = false; g.drawImage(cache.c, 0, 0, r.w, r.h, x, y, r.w * N, r.h * N); return cache;
}
export { idx };
