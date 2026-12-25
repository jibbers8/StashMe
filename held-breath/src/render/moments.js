// Small lights for things the simulation knows nothing about: who won an exchange, whose guess came true. Real milliseconds,
// because they are shown while time is held. Local and brief, so they stay on when full-screen flashes are switched off.
import { I } from './palette.js';
import { hash } from './draw.js';
import { heat } from './impact.js';

const WHITE = I.bone[5], F = 1000 / 60, LIFE = { reveal: 26, called: 30 }, seat = (i) => i === 0 || i === 1;
const SIZE = [4, 10, 19, 24, 20, 14, 16, 12, 9, 11, 8, 5, 4, 2];
const cross = (r, x, y, R, c, t = 1) => { r.poly([[x - R, y], [x, y - t - 1], [x + R, y], [x, y + t + 1]], c); r.poly([[x, y - R], [x + t + 1, y], [x, y + R], [x - t - 1, y]], c); };

export function createMoments() {
  const L = [], put = (k, i, now, el, weak) => { if (L.length > 7) L.shift(); L.push({ k, i, now, el, weak }); };
  return {
    /** elOf(i): the element of the fighter in seat i. Names it does not know do nothing */
    call(name, data, now, elOf) {
      const d = data && typeof data === 'object' ? data : {};
      if (name === 'reveal') { if (seat(d.win)) put('reveal', d.win, now, elOf(d.win), 0); else if (d.win === -1) for (const i of [0, 1]) put('reveal', i, now, 'pale', 1); }
      else if (name === 'called' && seat(d.i)) put('called', d.i, now, elOf(d.i), 0);
    },
    /** colour of light on the edge of fighter i, or 0 */
    rim(i, now) { for (const m of L) if (m.i === i) { const n = (now - m.now) / F; if (m.k === 'reveal' ? n < (m.weak ? 4 : 9) : n > 2 && n < 9) return heat(m.el)[m.weak ? 4 : 5]; } return 0; },
    /** under: on the floor behind the fighters. P: [{ x, y, s, f }] in art px */
    draw(r, K, P, now, under, floor) {
      for (let j = L.length - 1; j >= 0; j--) {
        const m = L[j], n = Math.floor((now - m.now) / F), p = P[m.i], q = heat(m.el); if (n >= LIFE[m.k] || n < 0 || !p) { if (n >= LIFE[m.k] || n < -5) L.splice(j, 1); continue; }
        if (m.k === 'reveal') {
          const k = m.weak ? Math.max(0, 7 - n * 0.6) : n < 3 ? 16 : n < 7 ? 13 : Math.max(0, 11 - (n - 7) * 0.6), R = (m.weak ? 24 : n < 2 ? 24 : 42 + n * 0.4) * K; if (under) { r.oval(p.x, floor + 5, R, 6 * K, q[m.weak ? 3 : 4], k); if (!m.weak) r.oval(p.x, floor + 5, R * 0.66, 3.6 * K, q[5], Math.min(16, k * 1.4)); continue; }
          if (m.weak) continue; const u = n / 20; if (u < 1) for (let i = 0; i < 8; i++) { const X = p.x + (i - 3.5) * 11 * K, h = (5 + hash(i * 3) * 9) * (1 - u); r.rect(Math.round(X), Math.round(floor + 3 - (4 + hash(i) * 26 * K) * u - h), 2, Math.max(1, Math.round(h)), i % 2 ? q[5] : q[4]); }
        } else if (!under) { // a crisp glint by the brow, and a line of light that runs once over the figure
          const f = p.f, x = Math.round(p.x + f.face * 11 * K), y = Math.round(p.y - (f.st === 'down' ? 24 : 92) * K), R = (SIZE[n] || 0) * K, s = p.s, X0 = Math.round(p.x - s.ox), Y0 = Math.round(p.y - s.oy), w = 7 * K, at = -20 + n * (s.w + s.h * 0.5 + 40) / 13; if (n < 14) for (let v = 0; v < s.h; v++) for (let u = Math.max(0, Math.floor(at - v * 0.5)), e = Math.min(s.w, Math.floor(at - v * 0.5 + w)); u < e; u++) if (s.d[v * s.w + u] > 1) r.px(X0 + u, Y0 + v, u - (at - v * 0.5) < w * 0.45 ? WHITE : q[5]);
          if (R > 1) { cross(r, x, y, R + 4, q[0], 4); cross(r, x, y, R + 1, q[4], 2); cross(r, x, y, R * 0.7, WHITE, 1); } if (n > 3 && n < 16) for (let i = 0; i < 4; i++) { const a = 0.785 + i * 1.571, d = (12 + n * 1.3) * K; r.rect(Math.round(x + Math.cos(a) * d), Math.round(y + Math.sin(a) * d), n < 10 ? 2 : 1, n < 10 ? 2 : 1, i % 2 ? q[5] : WHITE); }
        }
      }
    },
    reset() { L.length = 0; },
  };
}
