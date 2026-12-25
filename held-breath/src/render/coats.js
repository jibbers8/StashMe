// Colour sets: the same drawing with some of its ramps exchanged. A set never touches skin, and only the finished figure is
// recoloured, so flames, water and wind keep the colours that tell people what they are.
//   coat(kind, n) -> a map from palette index to palette index, or null for the colours a fighter was born with
import { I, remap, RAMP_OF, POS } from './palette.js';
export const COATS = {
  earth: [{ clay: 'sea', char: 'night' }, { clay: 'leaf', char: 'stone' }, { clay: 'dusk', char: 'wind' }],
  water: [{ night: 'leaf', dusk: 'clay', clay: 'char' }, { bone: 'wind', night: 'char', dusk: 'sea' }, { night: 'dusk', dusk: 'fire', bone: 'clay' }],
  fire: [{ fire: 'sea', stone: 'night', clay: 'sky' }, { fire: 'clay', stone: 'char', bone: 'stone' }, { fire: 'wind', stone: 'dusk' }],
  air: [{ wind: 'leaf', clay: 'dusk' }, { wind: 'fire', bone: 'clay' }, { wind: 'night', bone: 'frost' }],
};
const made = new Map();
export function coat(kind, n) {
  const set = n > 0 && COATS[kind] && COATS[kind][n - 1]; if (!set) return null; const key = kind + n; let m = made.get(key); if (m) return m;
  m = remap((k) => { const from = RAMP_OF[k], to = set[from]; if (!to) return k; const a = I[from].length, r = I[to]; return r[Math.round((POS[k] / Math.max(1, a - 1)) * (r.length - 1))]; }); made.set(key, m); return m;
}
export function wear(sprite, kind, n) { const m = coat(kind, n); if (m) { const d = sprite.d; for (let i = 0; i < d.length; i++) if (d[i]) d[i] = m[d[i]]; } }
