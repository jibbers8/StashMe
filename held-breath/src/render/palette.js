// The one palette of the game. Every pixel on the stage is one of these colours; the pixel pass snaps whatever is drawn.
// Ramps run dark -> light. Shadows drift cool, lights drift warm. Use R.fire[3] and friends, or shade(c, +1 / -1).
export const R = {
  ink:    ['#120d1a'],                                                                         // outer contours only
  night:  ['#1b1a33', '#28355a', '#3f5c86', '#6b8fb4'],
  bone:   ['#38323f', '#665b68', '#978a8a', '#c2b5a5', '#e4d9c0', '#fdf6e3'],                  // cloth, cloud, paper, steam
  char:   ['#1e1722', '#33262f', '#4c3841', '#6b5052', '#8e6f68'],                             // dark cloth, iron, soot: keeps black clothes readable
  stone:  ['#2b2533', '#4b4149', '#70605f', '#988375', '#bfa98c', '#e2d0a8'],                  // rock and masonry
  clay:   ['#3b1e27', '#6e382b', '#a35a2c', '#d18b38', '#efbd5b', '#fde59a'],                  // earth
  sea:    ['#0e2340', '#154468', '#1f7391', '#38a7b0', '#7bd8c8', '#c4f4de'],                  // water
  frost:  ['#4b7fc0', '#8cc0e6', '#d3f0fa'],                                                   // ice sits beside the sea ramp
  fire:   ['#3d1020', '#7c1c28', '#c0332b', '#ee672c', '#fdad3a', '#ffea8c'],                  // fire
  wind:   ['#2e2850', '#54488a', '#8475c0', '#b6a7e4', '#e2dbfa'],                             // air
  leaf:   ['#18332f', '#2a5c42', '#4f8c46', '#8dba50', '#cfe07a'],
  dusk:   ['#5d2a4e', '#a8455f', '#ec7d6e', '#ffb58f', '#ffdfb4'],                             // skies and coral light
  sky:    ['#2f6f9e', '#5aa7cc', '#9ad6e2', '#d6f1ea'],
  skinA:  ['#5b2a36', '#9a5248', '#d08a68', '#f0b98d', '#ffe0b4'],
  skinB:  ['#4a2430', '#83443a', '#b9744b', '#e0a269', '#f7cf97'],
  skinC:  ['#311a2a', '#5a2f34', '#8c4f3e', '#b97650', '#de9f6c'],
  volt:   ['#5b7cff', '#cfe3ff'],
  signal: ['#ff3f7f'],
};
/** 0 is transparent; colours start at 1 */
export const COLORS = ['#000000'];
export const RAMP_OF = [null], POS = [0];
/** palette index by ramp name and step: I.fire[3] */
export const I = {};
for (const k in R) I[k] = R[k].map((c, p) => { COLORS.push(c); RAMP_OF.push(k); POS.push(p); return COLORS.length - 1; });
export const N_COL = COLORS.length, INKI = I.ink[0];
const RGBS = COLORS.map((c) => [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16)));
/** little-endian RGBA words, for writing straight into ImageData */
export const WORD = new Uint32Array(256); RGBS.forEach(([r, g, b], i) => { WORD[i] = i ? ((255 << 24) | (b << 16) | (g << 8) | r) >>> 0 : 0; });

// Nearest colour, judged in OKLab so that a dark teal does not become a brown. 5 bits per channel.
const lin = (v) => { v /= 255; return v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4; };
function lab(r, g, b) { const x = lin(r), y = lin(g), z = lin(b), l = Math.cbrt(0.4122 * x + 0.5363 * y + 0.0515 * z), m = Math.cbrt(0.2119 * x + 0.6807 * y + 0.1074 * z), s = Math.cbrt(0.0883 * x + 0.2817 * y + 0.63 * z); return [0.2105 * l + 0.7936 * m - 0.0041 * s, 1.978 * l - 2.4286 * m + 0.4506 * s, 0.0259 * l + 0.7828 * m - 0.8087 * s]; }
const LABS = RGBS.map((c) => lab(...c));
export const LUT = new Uint8Array(32768);
for (let i = 0; i < 32768; i++) { const q = lab(((i >> 10) & 31) * 8 + 4, ((i >> 5) & 31) * 8 + 4, (i & 31) * 8 + 4); let best = 1, bd = 1e9; for (let k = 1; k < N_COL; k++) { const p = LABS[k], d = (q[0] - p[0]) ** 2 * 1.1 + (q[1] - p[1]) ** 2 * 2.2 + (q[2] - p[2]) ** 2 * 2.2; if (d < bd) { bd = d; best = k; } } LUT[i] = best; }
for (let k = 1; k < N_COL; k++) { const [r, g, b] = RGBS[k]; LUT[((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3)] = k; } // a palette colour always maps to itself
const HEX = new Map();
/** palette index of any '#rrggbb' (numbers pass through) */
export function idx(c) {
  if (typeof c === 'number') return c; let v = HEX.get(c); if (v !== undefined) return v; const m = /^#([0-9a-f]{3,8})$/i.exec(c || ''); let h = m ? m[1] : 'ffffff'; if (h.length < 6) h = [...h].map((q) => q + q).join('');
  const n = parseInt(h.slice(0, 6), 16); v = LUT[((n >> 19) << 10) | (((n >> 11) & 31) << 5) | ((n >> 3) & 31)]; if (HEX.size > 4000) HEX.clear(); HEX.set(c, v); return v;
}
const STEP = new Uint8Array(256 * 11); for (let k = 1; k < N_COL; k++) { const r = I[RAMP_OF[k]], p = POS[k]; for (let d = -5; d <= 5; d++) STEP[k * 11 + d + 5] = r[Math.max(0, Math.min(r.length - 1, p + d))]; }
/** move along the ramp: +1 lighter, -1 darker, clamped to its ends. Works on indexes */
export const step = (i, d) => STEP[i * 11 + d + 5];
/** the same for hex colours: shade('#ee672c', -1) */
export const shade = (c, d) => COLORS[step(idx(c), d)];
/** a remap table for a whole layer: fn(index, lightness 0..1) -> index */
export function remap(fn) { const t = new Uint8Array(256); for (let k = 1; k < N_COL; k++) t[k] = fn(k, LABS[k][0]); return t; }
export const lightness = (i) => LABS[i][0];
/** the ramp each element is built on */
export const ELEMENT = { earth: R.clay, water: R.sea, fire: R.fire, air: R.wind };
