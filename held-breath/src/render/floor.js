// What lies on the ground: the 64 floor cells drawn as merged runs with ragged ends, contact shadows, reflections in puddles.
// Everything stays inside the calm strip people stand on, so feet and floor always meet on the same pixel row.
import { I, remap, step } from './palette.js';
import { hash } from './draw.js';
import { h2 } from './brush.js';
import { tongue } from './fx.js';
import { MAP } from './figure.js';

const { stone, clay, sea, frost, fire, bone, char, sky } = I, CELL = 20, X0 = -640;
const D1 = remap((k) => step(k, -1)), D2 = remap((k) => step(k, -2));
// kind: [depth in rows, body, dark rim]
const LOOK = { 1: [9, sea[3], sea[1]], 2: [10, frost[1], frost[0]], 4: [9, clay[1], clay[0]], 5: [9, stone[5], clay[3]], 6: [8, sky[2], sea[2]] };

/** call fn(kind, first cell, last cell + 1, ticks left) for each run of equal cells */
export function runs(s, fn) { for (let i = 0; i < 64;) { const k = s.fl[i]; if (!k) { i++; continue; } let j = i + 1, m = s.ft[i] || 0; while (j < 64 && s.fl[j] === k) { m = Math.max(m, s.ft[j] || 0); j++; } fn(k, i, j, m); i = j; } }

/** r: raster, c: view, sprites: [{ s, x, y }] to mirror in water and ice */
export function drawFloor(r, c, s, t, sprites, reflect) {
  const n = Math.floor(t / 5), W = (i) => Math.round((X0 + i * CELL) * c.K + c.ox);
  runs(s, (k, a, b, left) => {
    if (k === 3) { // burning ground: a charred strip with embers in it; the flames are drawn by drawFlames
      const x0 = W(a), x1 = W(b); r.tone(x0 - 2, c.oy + 1, x1 - x0 + 4, 6, D2, 11); r.rect(x0, c.oy + 1, x1 - x0, 3, char[1]); r.screen(x0 - 2, c.oy + 4, x1 - x0 + 4, 2, char[1], 9); for (let x = x0; x < x1; x += 3) { const q = h2(x, n % 7); r.rect(x, c.oy + 1 + ((q * 3) | 0), 2, 1, q > 0.6 ? fire[4] : q > 0.3 ? fire[3] : fire[2]); } return;
    }
    const L = LOOK[k]; if (!L) return; const [dep, body, dark] = L, x0 = W(a) - 3, x1 = W(b) + 3, w = x1 - x0, dying = left > 0 && left < 60 ? Math.max(3, Math.round((left / 60) * 16)) : 16;
    for (let j = 0; j <= dep; j++) { // each row pulls in by a different ragged amount: a pool seen at a shallow angle
      const v = j / dep, pull = Math.round((v - 0.45) * (v - 0.45) * 26 + hash(a * 7 + j) * 3), e = Math.round((v - 0.45) * (v - 0.45) * 26 + hash(b * 5 + j) * 3), p = x0 + pull, m = w - pull - e, y = c.oy + 1 + j; if (m <= 0) continue; const edge = j === dep || j === 0;
      r.screen(p, y, m, 1, edge && k !== 5 ? dark : body, dying); if (!edge) { r.px(p, y, dark); r.px(p + m - 1, y, dark); }
    }
    const y = c.oy;
    if (k === 1) { if (reflect) mirror(r, c, sprites, x0 + 3, x1 - 3, dep, MAP.sea, 11); for (let x = x0 + 6; x < x1 - 8; x += 11) { const q = h2(x >> 2, 3), f = (n + ((q * 9) | 0)) % 9; if (f < 6) r.rect(x + (f >> 1), y + 2 + ((q * 7) | 0), 3 + (f < 3 ? f : 5 - f) * 2, 1, q > 0.62 ? bone[5] : sea[4]); } }
    else if (k === 2) { r.rect(x0 + 3, y, w - 6, 1, bone[5]); r.rect(x0 + 5, y + 1, w - 10, 1, frost[2]); if (reflect) mirror(r, c, sprites, x0 + 3, x1 - 3, dep, MAP.ice, 8); for (let i = a; i < b; i++) { const x = W(i) + 4 + ((h2(i, 1) * 9) | 0); r.line(x, y + 2, x + 5, y + 7, frost[2]); if (h2(i, 2) > 0.5) r.line(x + 6, y + 3, x + 9, y + 6, bone[5]); if (h2(i, 4) > 0.6) r.rect(x - 3, y - 1, 2, 1, bone[5]); } }
    else if (k === 4) for (let i = a; i < b; i++) { const x = W(i); r.rect(x + 2 + ((h2(i, 1) * 8) | 0), y + 3, 5, 2, clay[2]); r.rect(x + 3 + ((h2(i, 1) * 8) | 0), y + 3, 2, 1, clay[3]); r.rect(x + 8, y + 7, 4, 1, clay[0]); if ((n + i * 3) % 14 < 3) r.rect(x + 6, y + 5, 2, 1, clay[4]); }
    else if (k === 5) { r.screen(x0 + 4, y + 1, w - 8, dep - 2, clay[4], 4); for (let i = a; i < b; i++) for (let q = 0; q < 2; q++) { const x = W(i) + q * 8 + ((h2(i, q) * 4) | 0); r.rect(x, y + 3 + q * 3, 5, 1, clay[5]); r.rect(x + 1, y + 4 + q * 3, 5, 1, clay[3]); if (h2(i, q + 5) > 0.6) r.rect(x + 1, y, 6, 1, clay[4]); } }
    else if (k === 6) { r.rect(x0 + 3, y, w - 6, 1, bone[5]); for (let i = a; i < b; i++) { const x = W(i); r.line(x + 3, y + 7, x + 8, y + 2, bone[5]); r.line(x + 5, y + 7, x + 10, y + 2, sky[3]); if ((n + i) % 11 === 0) { r.rect(x + 6, y + 1, 1, 3, bone[5]); r.rect(x + 5, y + 2, 3, 1, bone[5]); } } }
  });
}
/** flames on burning cells; front = the low licks in front of people's feet */
export function drawFlames(r, c, s, t, front) { const n = Math.floor(t / 4); runs(s, (k, a, b, left) => { if (k !== 3) return; const g = left > 0 ? Math.min(1, 0.4 + left / 70) : 1; for (let i = a * 2; i < b * 2; i++) { const q = h2(i, front ? 5 : 2), x = Math.round((X0 + (i * 0.5 + 0.25 + (q - 0.5) * 0.3) * CELL) * c.K + c.ox); if (front) { if (i % 2 === 0) tongue(r, x, c.oy + 5, 6 * c.K + 2, (6 + q * 6) * g * c.K, n + i * 5, i); } else tongue(r, x, c.oy + 2, 13 * c.K, (14 + q * 17) * g * c.K, n + i * 3, i); } }); }
function mirror(r, c, sprites, x0, x1, dep, map, k) { for (const q of sprites) { const s = q.s, X = q.x - s.ox, foot = s.oy + (c.oy - q.y); for (let j = 1; j < dep; j++) { const sy = Math.round(foot - 1 - j * 2); if (sy < 0 || sy >= s.h) continue; r.blit({ w: s.w, h: 1, d: s.d.subarray(sy * s.w, sy * s.w + s.w) }, X + (j & 1), c.oy + 1 + j, { map, k, clip: [x0, x1] }); } } }

/** hard two-tone contact shadow, squashed and thinner with height. half: world half width, up: world height above the floor */
export function shadow(r, c, x, half, up) { const q = Math.max(0.3, 1 - up / 330), X = x * c.K + c.ox, w = half * c.K * q; r.oval(X, c.oy + 5, w, 4.2 * q, 0, up > 190 ? 9 : 16, D1); if (up < 120) r.oval(X, c.oy + 5, w * 0.66, 2.5 * q, 0, 16, D1); }
