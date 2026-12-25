// Damage numbers as pixel art: five sizes, so a big number is a bigger drawing and never a bigger pixel. Chunky stems, notched
// corners, light on top, one dark contour and a pixel of shadow under it. The smallest size is the interface's own digit.
import { INKI, I } from './palette.js';

// width, height, stem, bar, corner notch
const SIZES = [[6, 8, 2, 2, 1], [8, 11, 3, 2, 1], [11, 15, 4, 3, 2], [15, 20, 5, 4, 2], [19, 26, 6, 5, 3]];
const SMALL = ['.####. ##..## ##..## ##..## ##..## ##..## ##..## .####.', '..##.. .###.. ####.. ..##.. ..##.. ..##.. ###### ######', '#####. ###### ....## ..#### .####. ###... ###### ######', '#####. ###### ....## ..#### ..#### ....## ###### #####.', '...### ..#### .##.## ##..## ###### ###### ....## ....##',
  '###### ###### ##.... #####. ###### ....## ###### #####.', '.####. #####. ##.... #####. ###### ##..## ###### .####.', '###### ###### ....## ...### ..###. ..##.. ..##.. ..##..', '.####. ##..## ##..## .####. ###### ##..## ###### .####.', '.####. ###### ##..## ###### .##### ....## .##### .####.'];
// which strokes make a digit: Top, upper Left, upper Right, Middle, lower left, lower right, Bottom; then the corners that are cut
const BARS = [['TLRlrB', 15], null, ['TRMlB', 2], ['TRMrB', 10], ['LRMr', 0], ['TLMrB', 8], ['TLMlrB', 15], null, ['TLRMlrB', 15], ['TLRMrB', 15]];
const made = new Map();
function glyph(d, z) {
  const key = d * 8 + z; let m = made.get(key); if (m) return m; const [w, h, t, th, n] = SIZES[z], g = new Uint8Array(w * h);
  const box = (x, y, a, b, v = 1) => { for (let j = Math.max(0, y); j < Math.min(h, y + b); j++) for (let i = Math.max(0, x); i < Math.min(w, x + a); i++) g[j * w + i] = v; }, cut = (x, y) => { for (let j = 0; j < n; j++) box(x ? w - n + j : 0, y ? h - 1 - j : j, n - j, 1, 0); }, mid = (h - th) >> 1, half = mid + (th >> 1);
  if (!z) SMALL[d].split(' ').forEach((r, j) => [...r].forEach((c, i) => { if (c === '#') g[j * w + i] = 1; }));
  else if (d === 1) { const c = (w - t) >> 1; box(c, 0, t, h); for (let i = 1; i <= t; i++) box(c - i, i, 1, th); box(c - 2, h - th, t + 4, th); }
  else if (d === 7) { box(0, 0, w, th); for (let j = th; j < h; j++) box(Math.round((w - t) * (1 - ((j - th) / (h - th)) * 0.62)), j, t, 1); cut(1, 0); }
  else {
    for (const s of BARS[d][0]) { if (s === 'T') box(0, 0, w, th); else if (s === 'B') box(0, h - th, w, th); else if (s === 'M') box(d === 3 ? 2 : 0, mid, w, th); else if (s === 'L' || s === 'R') box(s === 'L' ? 0 : w - t, 0, t, half + 1); else box(s === 'l' ? 0 : w - t, half, t, h); }
    for (let i = 0; i < 4; i++) if (BARS[d][1] & (1 << i)) cut(i & 1, i >> 1);
  }
  m = { w, h, g }; made.set(key, m); return m;
}
export const SMALLEST = 0, LARGEST = SIZES.length - 1;
/** draw n at size z into sprite s, anchored at the middle of its foot. cols = [top, body, foot]; white: the first frames of a pop */
export function number(s, n, z, cols, white = false) {
  const L = [...String(Math.max(0, Math.round(n)))].map((c) => glyph(+c, z)), gap = z > 1 ? 2 : 1, h = L[0].h, W = L.reduce((a, q) => a + q.w + gap, -gap) + 2, H = h + 3, a = Math.round(h * 0.42), b = h - Math.max(1, Math.round(h * 0.16));
  if (s.d.length < W * H) s.d = new Uint8Array(W * H * 2); s.d.fill(0, 0, W * H); s.w = W; s.h = H; s.ox = W >> 1; s.oy = H - 1;
  for (const pass of [0, 1]) { let x = 1; for (const q of L) { for (let j = 0; j < h; j++) for (let i = 0; i < q.w; i++) if (q.g[j * q.w + i]) { const p = (1 + j) * W + x + i; if (!pass) for (let v = -1; v <= 2; v++) s.d.fill(INKI, p + v * W - 1, p + v * W + 2); else s.d[p] = white || (z > 0 && (!j || !q.g[(j - 1) * q.w + i])) ? I.bone[5] : j < a ? cols[0] : j < b ? cols[1] : cols[2]; } x += q.w + gap; } }
  return s;
}
