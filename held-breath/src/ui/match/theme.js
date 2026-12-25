// Each side is printed with one flat ink, the same plates the shell's posters use, so the interface always matches the fighter.
import { INKS } from '../shell/words.js';

const PAGE = [20, 33, 31]; // the dark page behind everything (#14211f)
const rgb = (hex) => { let v = String(hex).replace('#', ''); if (v.length === 3) v = v.replace(/./g, '$&$&'); return [0, 2, 4].map((k) => parseInt(v.slice(k, k + 2), 16) || 0); };
const hex = (c) => '#' + c.map((v) => Math.round(Math.max(0, Math.min(255, v))).toString(16).padStart(2, '0')).join('');
const mix = (a, b, k) => hex(rgb(a).map((v, n) => v + (rgb(b)[n] - v) * k));
const lum = (c) => { const [r, g, b] = c.map((v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4; }); return 0.2126 * r + 0.7152 * g + 0.0722 * b; };
const contrast = (a, b) => { const x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); };
/** the side's ink, lightened just enough to be read on the dark page */
function bright(c, need = 5) { let v = rgb(c); for (let k = 0; k < 30 && contrast(v, PAGE) < need; k++) v = v.map((q) => q + (255 - q) * 0.06); return hex(v); }

/** alt: the second player of a mirror match is printed in reverse, dark ink on paper, so the two never look alike */
export function theme(kind, alt) {
  const k = INKS[kind] || INKS.water;
  if (!alt) return { ...k, accent: bright(k.field), onaccent: '#14110e', line: mix(k.shade, k.on, 0.22) };
  return { field: mix(k.paper, k.deep, 0.06), shade: mix(k.paper, k.deep, 0.17), on: k.deep, soft: mix(k.deep, k.paper, 0.22), deep: k.deep, paper: k.paper, accent: k.paper, onaccent: '#14110e', line: mix(k.paper, k.deep, 0.4) };
}
export const applyTheme = (el, t, prefix) => { for (const k in t) el.style.setProperty(`--${prefix}-${k}`, t[k]); };
