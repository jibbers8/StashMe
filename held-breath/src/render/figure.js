// Joints -> finished pixel sprite. The look module paints flat shapes on a scratch canvas; here they are snapped to the grid,
// shaded by form, given a hand-placed face and one contour. Also: remap tables for ghosts, statuses, reflections and flashes.
import { Scratch, form, tidy, outline, newSprite } from './pixel.js';
import { I, idx, step, remap, RAMP_OF, INKI, POS } from './palette.js';
import { drawBody } from './rig.js';

const S = new Scratch(), SPAN = 440, REACH = {}; // world units the scratch covers; how far each look draws beyond its joints
const PTS = ['head', 'haA', 'haB', 'ftA', 'ftB', 'knA', 'knB', 'elA', 'elB', 'hip', 'crown'];
/**
 * o: { x, y: anchor in world units (between the feet), K: art px per unit, f, t, L, bare, big: portrait size, noInk }.
 * s.ox, s.oy: the anchor inside the sprite, so sprites land with blit(s, X - s.ox, Y - s.oy) and planted feet never swim.
 */
export function paintFigure(s, J, look, o) {
  const K = o.K, W = Math.round(SPAN * K), cx = W >> 1, cy = Math.round(W * 0.66), ox = cx - o.x * K, oy = cy - o.y * K, big = o.big || J.w.head * K > 13; S.resize(W, W);
  let l = 1e9, r = -1e9, t = 1e9, b = -1e9; for (const n of PTS) { const p = J[n], x = p.x * K + ox, y = p.y * K + oy; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y; }
  const glows = []; for (let tries = 0; tries < 3; tries++) {
    const m = (REACH[look.id] || 34) * K, g = S.begin(l - m, t - m, r + m, b + m * 0.7, K, ox, oy); if (!g) { s.w = s.h = 0; return s; } glows.length = 0; g._glows = glows; g.save();
    try { drawBody(g, J, look, { f: o.f, t: o.t, L: o.L, bare: o.bare, iw: 1.3 * Math.max(1, 0.8 / K), pix: !big }); } finally { g.restore(); g._glows = null; }
    S.grab(s); if (!s.touch || (REACH[look.id] || 34) > 130) break; REACH[look.id] = (REACH[look.id] || 34) * 1.5;
  }
  if (!s.w) return s; form(s); if (!big) face(s, J, look, o.f || {}, (J.head.x * K + ox) - s.ox, (J.head.y * K + oy) - s.oy, K); tidy(s); if (!o.noInk) outline(s);
  s.glows = glows.map(([x, y, R, c, a]) => [x - cx, y - cy, R, idx(c), a]); s.ox = cx - s.ox; s.oy = cy - s.oy; s.K = K; return s;
}
const isSkin = new Uint8Array(256); for (const k in I) if (k.startsWith('skin')) for (const i of I[k]) isSkin[i] = 1;
/** two eyes, a brow, a nose light and a mouth, placed on the grid. Hair that falls over them stays in front */
function face(s, J, look, f, hx, hy, K) {
  const r = J.w.head * 0.8 * K, F = J.face, c = Math.cos(J.headA), n = Math.sin(J.headA), flat = Math.abs(J.headA) < 0.5, skin = idx(look.palette.skin), d1 = step(skin, -1), d2 = step(skin, -2), hi = step(skin, 1), white = I.bone[5], k = r / 7, hurt = f.st === 'hit' || f.st === 'held' || f.hp <= 0;
  const put = (x, y, col, any) => { x *= k; y *= k; const u = flat ? x * F : x * F * c - y * n, v = flat ? y + x * F * n * 0.5 : x * F * n + y * c, i = Math.floor(hx + u), j = Math.floor(hy + v), p = j * s.w + i; if (i > 0 && j > 0 && i < s.w && j < s.h && (any || isSkin[s.d[p]])) s.d[p] = col; };
  if (hurt) { put(1.2, -1.2, INKI); put(2.2, -0.2, INKI); put(1.2, 0.8, INKI); put(5, -0.4, INKI); put(5, 0.6, INKI); put(3, 3.6, INKI); put(4, 3.6, INKI); put(3.5, 4.6, d2); return; }
  const small = r < 5, brow = d2; if (!small) { put(0.9, -2.6, brow); put(1.9, -2.6, brow); put(2.9, -2.2, brow); put(5.2, -2.4, brow); put(1.2, -0.2, white); put(1.2, 0.8, white); put(3.4, -0.2, hi); put(3.4, 0.9, hi); put(4.2, 2, d1); }
  put(2.3, -0.2, INKI); put(2.3, 0.8, INKI); put(5.2, -0.2, INKI); put(5.2, 0.8, INKI); put(3, 3.8, d2); put(4, 3.8, d2); if (!small) { put(2.2, 3.8, d1); put(-1.8, 0.4, d2); put(-1.8, 1.4, d1); }
}

// ───────── remap tables ─────────
const ramp = (r, a = 0.2, b = 0.95) => (l) => r[Math.max(0, Math.min(r.length - 1, Math.floor(((l - a) / (b - a)) * r.length)))];
const cool = ramp([I.night[1], ...I.frost, I.bone[5]], 0.15, 0.9), wetR = (k) => step(k, -1);
export const MAP = {
  frozen: remap((k, l) => (k === INKI ? I.night[1] : cool(l))), wet: remap((k) => (k === INKI ? k : wetR(k))), white: remap((k) => (k === INKI ? I.fire[4] : I.bone[5])), dim: remap((k) => step(k, -1)), lift: remap((k) => step(k, 1)), past: remap((k, l) => (k === INKI ? k : l > 0.62 ? I.night[2] : l > 0.36 ? I.night[1] : I.night[0])),
  sea: remap((k, l) => ramp(I.sea.slice(1, 5), 0.2, 0.9)(l)), ice: remap((k, l) => ramp([I.frost[0], I.frost[1], I.frost[2], I.bone[5]], 0.2, 0.95)(l)),
};
const GH = new Map();
/** forecast ghosts: the figure in three tones of one colour, its contour in the brightest */
export function ghostMap(color) { let m = GH.get(color); if (m) return m; const c = idx(color), lo = step(c, -1), hi = step(c, 1); m = remap((k, l) => (k === INKI ? hi : l > 0.72 ? c : l > 0.4 ? lo : step(c, -2))); if (GH.size > 40) GH.clear(); GH.set(color, m); return m; }
export const rampOf = (i) => I[RAMP_OF[i]] || I.bone;
export { newSprite };
