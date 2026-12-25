// The entrance of a super: the stage goes dark, a slab of the element's own colour is thrown across the picture with its edge
// alight, and the fighter stands in it, large and lit. Then a hard cut back. It lasts as long as the engine holds time for it;
// when the engine does not, it takes the first moments of the wind-up and is gone well before anything can touch anybody.
//   All of it runs on real milliseconds. calm: nothing slides and no lines run, the picture simply appears and goes.
import { I, remap, INKI } from './palette.js';
import { hash } from './draw.js';
import { tongue } from './fx.js';
import { heat } from './impact.js';
import { newSprite } from './pixel.js';

const { night, bone } = I, WHITE = bone[5], TILT = 0.13, F = 1000 / 60, ROW = new Int16Array(4096), LIM = new Int16Array(4096);
const DARK = remap((k, l) => (l < 0.34 ? INKI : l < 0.7 ? night[0] : night[1])), LIT = new Map();
/** half the height of the slab in a picture of w x h; the figure in it is painted at half() / 30.5 */
export const half = (w, h) => Math.min(h * 0.25, w * 0.34);
const back = (u) => { const v = 1 - Math.min(1, u); return 1 - v * v * (1 - 1.4 * (1 - v)); }; // runs a little past its mark and comes back

/** what grows along the upper edge of the slab. e(x): row of the edge, dir: the way it was thrown */
const EDGE = {
  fire(r, e, q, n, dir) { for (let x = -6, i = 0; x < r.w + 12; x += 15, i++) tongue(r, x, Math.round(e(x)) + 5, 22, 20 + hash(i * 3) * 30, (n >> 2) + i * 3, i, q, -dir * 12); },
  water(r, e, q, n, dir) { for (let x = -20 + (((n * 2 * dir) % 30) + 30) % 30 - 30, i = 0; x < r.w + 30; x += 30, i++) { const R = 15 + hash(i * 11 + 3) * 13, y = e(x) + 7 - R * 0.45; r.oval(x, y, R + 2, R + 2, q[1]); r.oval(x, y, R, R, q[3]); r.oval(x + dir * 3, y - 2, R * 0.72, R * 0.7, q[4]); r.oval(x + dir * 7, y + 4, R * 0.74, R * 0.72, q[2]); r.rect(Math.round(x - 6), Math.round(y - R), 9, 2, WHITE); if (i % 2) r.rect(Math.round(x + dir * 9), Math.round(y - R - 7 - (n % 9)), 3, 3, q[5]); } },
  earth(r, e, q, n) { for (let x = -8, i = 0; x < r.w + 8; i++) { const w = 13 + Math.round(hash(i * 7) * 12), h = Math.round((8 + hash(i * 3) * 26) * Math.min(1, Math.max(0, (n - 2 - hash(i) * 3) / 3))), y = Math.round(e(x + w / 2)) - h; r.rect(x - 1, y - 1, w + 2, h + 22, INKI); r.rect(x, y, w, h + 20, q[2]); r.rect(x, y, w, 3, q[4]); r.rect(x, y + 3, 2, h + 10, q[3]); r.rect(x + w - 3, y + 3, 3, h + 14, q[1]); x += w; } },
  air(r, e, q, n, dir) { for (let i = 0; i < 26; i++) { const v = 7 + hash(i * 3) * 9, L = 26 + hash(i * 5) * 50, x = ((((hash(i) * 900 + n * v * dir) % 900) + 900) % 900) - 120, y = e(x) - 4 + Math.round((hash(i * 7) - 0.75) * 26); r.rect(Math.round(x) - 1, Math.round(y) - 1, Math.round(L) + 2, i % 3 ? 4 : 5, q[1]); r.rect(Math.round(x), Math.round(y), Math.round(L), i % 3 ? 2 : 3, i % 2 ? q[4] : WHITE); } },
};

export function createStaging() {
  const L = [];
  return {
    get on() { return L.length > 0; }, list: L,
    /** o: { i, el, face, now, held, paint(sprite, second) }: paint draws the large figure, first gathering, then letting go */
    start(o) { if (L.some((q) => q.i === o.i)) return; const s = newSprite(); L.push({ ...o, s, drawn: -1, n: 0 }); },
    /** say after every tick whether time is still held; live: may a free-running one go on? Returns those that were cut just now */
    check(held, live) { const out = []; for (let k = L.length - 1; k >= 0; k--) { const q = L[k]; if (q.held ? !held : !live(q)) { out.push(q); L.splice(k, 1); } } return out; },
    /** the same for the clock */
    late(now) { const out = []; for (let k = L.length - 1; k >= 0; k--) if (now - L[k].now > (L[k].held ? 2000 : 760)) out.push(...L.splice(k, 1)); return out; },
    dark(r) { r.recolor(DARK); },
    draw(r, now, calm) {
      const two = L.length > 1; L.forEach((q) => {
        const n = Math.floor((now - q.now) / F), dir = q.face, C = heat({ earth: 'stone' }[q.el] || q.el), H = Math.round(two ? Math.min(r.h * 0.17, r.w * 0.25) : half(r.w, r.h)), cy = Math.round(r.h * (two ? (dir > 0 ? 0.3 : 0.66) : 0.47)), mid = r.w / 2, tilt = -TILT * dir, row = (x) => cy + tilt * (x - mid), go = calm ? 1 : Math.min(1, n / 5), front = dir > 0 ? -60 + go * (r.w + 220) : r.w + 60 - go * (r.w + 220), late = n >= 22, deep = (x) => ((front - x) * dir) / 0.55, cut = (x) => deep(x) > -H, seen = (x, v) => v < deep(x); // its leading end leans like the light
        
        const e = (x) => (cut(x) ? row(x) - H : 1e4); (EDGE[q.el] || EDGE.air)(r, e, C, n, dir);
        // the slab itself, row by row: dark rim, a bright line, the body, and a slanting shaft of light behind the fighter
        const cx = r.w * (dir > 0 ? 0.34 : 0.66), top = Math.max(0, Math.floor(cy - H - 4 - TILT * mid)), end = Math.min(r.h, Math.ceil(cy + H + 4 + TILT * mid)), glare = late && n < 25;
        for (let x = 0; x < r.w; x++) { ROW[x] = Math.round(row(x)); LIM[x] = Math.min(H + 3, Math.floor(deep(x))); }
        for (let y = top; y < end; y++) for (let x = 0, k = y * r.w, sx = cx - (y - cy) * 0.55 * dir; x < r.w; x++, k++) {
          const v = y - ROW[x], m = LIM[x]; if (v < -H - 3 || v >= m || m <= -H) continue; const b = Math.min(v + H, m - 4 - v); // rows to the nearer edge
          if (v < -H || v >= H || b < 0) { r.d[k] = INKI; continue; } if (b < 3) { r.d[k] = v < 0 && v + H < 3 ? C[5] : C[4]; continue; }
          const q = x - sx, w = q < 0 ? -q : q; r.d[k] = w < (late ? 125 : 105) ? (glare && Math.abs(q - dir * 12) < 35 ? C[5] : Math.abs(q - dir * 8) < (late ? 75 : 48) ? C[4] : C[3]) : v + H < 12 ? C[3] : H - v < 12 ? C[1] : C[2];
        }
        if (!calm) for (let i = 0; i < 30; i++) { const v = 16 + hash(i * 3) * 26, Lg = 40 + hash(i * 5) * 130, X = ((((hash(i) * 1100 - n * v * dir) % 1100) + 1100) % 1100) - 200, o = (hash(i * 7) * 2 - 1) * (H - 12), h = i % 5 ? 1 : 2, c = i % 4 === 0 ? WHITE : i % 2 ? C[4] : C[1]; for (let x = Math.max(0, Math.round(X)); x < Math.min(r.w, X + Lg); x++) if (seen(x, o + 4)) r.rect(x, Math.round(row(x) + o), 1, h, c); }
        // the fighter: twice drawn, first gathering, then letting go; the slab's lower edge cuts it
        const want = late ? 1 : 0; if (q.drawn !== want) { q.drawn = want; q.paint(q.s, want); } const s = q.s; if (!s.w) return; const slide = calm ? 0 : Math.round((1 - back(n / 7)) * -190 * dir + (n - 7) * 0.35 * dir), X = Math.round(cx) + slide - s.ox + (!calm && late && n < 25 ? dir * 7 : 0), Y0 = Math.round(row(cx)) + H + Math.round(s.oy * (two ? 0.4 : 0.3)) - s.oy, Y = Y0 + Math.min(Math.max(0, Math.round(r.h * 0.1) - Y0), Math.round(H * 0.6)); // a face is never cut by the top of the picture, nor hidden by the plates that lie over it
        const rim = C[5], lit = lights(q.el, C); for (let j = Math.max(0, -Y); j < s.h && Y + j < r.h; j++) for (let i = Math.max(0, -X); i < s.w && X + i < r.w; i++) { const k = s.d[j * s.w + i]; const v = Y + j - row(X + i); if (!k || v > H - 1 || !seen(X + i, v)) continue; const edge = k === INKI && (dir > 0 ? !s.d[j * s.w + i - 1] || i < 1 : !s.d[j * s.w + i + 1] || i > s.w - 2); r.d[(Y + j) * r.w + X + i] = edge ? rim : lit[k]; }
      });
    },
    reset() { L.length = 0; },
  };
}
/** the figure keeps its colours but its deepest tones take on the light of the slab */
function lights(el, C) { let m = LIT.get(el); if (!m) LIT.set(el, (m = remap((k, l) => (k === INKI ? INKI : l < 0.26 ? C[0] : k)))); return m; }
