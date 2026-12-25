// Cosmetic effects: one fixed pool of particles plus short lists of rings, bolts, flashes, streaks and floor decals, all drawn
// straight onto the pixel grid in palette colours. World space (y down, floor y = 0) and ticks. Never touches the simulation.
//
//  burst(kind, x, y, { n, dir, spread, speed, size, color, life, grav, vx, vy, back })
//     dir     degrees in the WORLD: 0 = right, 90 = up, 180 = left (dir: 1 / -1 is read as right / left)
//     spread  full cone in degrees (360 = all round); speed px per tick; vx, vy are added to every particle
//     size    world px; life ticks; grav px per tick^2 (negative rises); back: 1 draws behind the fighters
//     kinds   dust chips spark flame smoke drop splash shard frost gust steam ember ink, and three that sink slowly: ash leaf fall
//     Things do not fade: puffs shrink and break up, chips and shards settle and stay as crumbs for a few turns.
//  ring(x, y, { r0, r1, life, color, w, flat })   flat 0..1 squashes it onto the floor
//  bolt(x0, y0, x1, y1, { color, w, life, bend: [x, y] | px })   lightning; bend is a way-point or a sideways offset
//  flash(x, y, r, color, life)      a hard star of light, white core
//  streak(pts, { color, w, life, edge })  tapered slash that thins out; pts are copied. edge: colour of a dark contour (rings take it too)
//  scoop(x, y, { dir, len, w, life, go, side, cols, back })  a thick rolled gust that travels `go` px along dir. cols = [light, mid, shade, edge]
//  shake(0..1, dx, dy)              adds camera trauma, along a direction if one is given;  kick(dx, dy) shoves the camera once
//  decal(x, kind, { w, color, life })   floor marks: crack scorch wet frost dent
import { hash, TAU } from './draw.js';
import { idx, step as tone, I, INKI } from './palette.js';
import { BAYER } from './pixel.js';

// n, speed, spread, dir, size, life, grav, drag, colours (one is picked per particle)
const { bone, stone, clay, sea, frost: ice, fire, wind, char, leaf } = I;
const K = {
  dust: [8, 2.2, 120, 90, 8, 26, -0.02, 0.9, [stone[4], stone[5]]], chips: [8, 5, 130, 90, 4.4, 46, 0.42, 0.99, [stone[2], stone[3], stone[4]]],
  spark: [10, 8, 360, 0, 2.2, 14, 0.12, 0.9, [fire[5], fire[4], bone[5]]], flame: [8, 2.4, 60, 90, 9, 20, -0.09, 0.94, [fire[4]]],
  smoke: [6, 1.2, 80, 90, 10, 44, -0.03, 0.96, [char[2], char[3]]], drop: [10, 5, 110, 90, 2.6, 40, 0.34, 0.995, [sea[3], sea[4], sea[5]]],
  splash: [16, 6, 120, 90, 3.6, 34, 0.36, 0.985, [sea[4], sea[5], sea[3]]], shard: [9, 5.5, 360, 0, 6, 40, 0.36, 0.99, [ice[2], ice[1], bone[5]]],
  frost: [10, 1.1, 360, 0, 3, 40, -0.004, 0.95, [ice[2], bone[5]]], gust: [7, 7, 24, 0, 26, 18, 0, 0.95, [wind[4], wind[3], bone[5]]],
  steam: [6, 1, 90, 90, 12, 60, -0.022, 0.965, [bone[5], bone[4]]], ember: [8, 1.8, 100, 90, 2, 60, -0.03, 0.97, [fire[5], fire[3], fire[4]]],
  ink: [9, 6, 160, 0, 3, 24, 0.3, 0.96, [INKI]], ash: [6, 0.6, 360, 0, 2, 240, 0.02, 0.975, [fire[4], fire[3], fire[5], char[4]]],
  leaf: [5, 0.8, 360, 0, 3.4, 260, 0.03, 0.97, [leaf[2], leaf[3], leaf[4], wind[3], leaf[3]]], fall: [6, 0.5, 360, 0, 2, 200, 0.026, 0.97, [stone[4], stone[5], bone[4]]],
};
const BACKISH = { dust: 1, smoke: 1, steam: 1 }, BOUNCE = { chips: 0.34, shard: 0.3 }, WET = { drop: 1, splash: 1 }, FLAME = [fire[5], fire[5], fire[4], fire[3], fire[3], fire[2], fire[1]];
const N = 600, CRUMBS = 190;
const ink = (c) => (Array.isArray(c) ? c.map(idx) : [idx(c)]);

export function createFx() {
  const P = Array.from({ length: N }, () => ({ on: 0, k: 'dust', x: 0, y: 0, px: 0, py: 0, vx: 0, vy: 0, t: 0, L: 1, s: 1, c: 1, g: 0, d: 1, a: 0, w: 0, b: 0, h: 0 }));
  const C = Array.from({ length: CRUMBS }, () => ({ L: 0, x: 0, d: 0, s: 1, c: 1 }));
  let head = 0, live = 0, seed = 1, rate = 1, dens = 1, crumb = 0;
  const R = () => { seed = (Math.imul(seed, 1664525) + 1013904223) | 0; return (seed >>> 0) / 4294967296; };
  const scoops = [], rings = [], bolts = [], flashes = [], streaks = [], decals = [];
  const put = (list, o, max) => { if (list.length >= max) list.shift(); o.t = 0; o.s = (R() * 999) | 0; list.push(o); };
  const settle = (x, s, c, L = 1500) => { const q = C[crumb]; crumb = (crumb + 1) % CRUMBS; q.x = x; q.d = 1 + R() * 9; q.s = s; q.c = c; q.L = L * (0.6 + R() * 0.8); };

  const fx = {
    trauma: 0, kx: 0, ky: 0, ax: 1, ay: 0.75,
    burst(kind, x, y, o = {}) {
      const d = K[kind] || K.dust, k = K[kind] ? kind : 'dust';
      let n = Math.round((o.n ?? d[0]) * dens); if ((o.n ?? d[0]) > 0 && n < 1) n = R() < dens ? 1 : 0; n = Math.min(80, n);
      let dir = o.dir ?? d[3]; if (dir === 1) dir = 0; else if (dir === -1) dir = 180;
      const sp = o.speed ?? d[1], cone = o.spread ?? (o.dir === undefined ? d[2] : Math.min(d[2], 70)), size = o.size ?? d[4], life = o.life ?? d[5], cols = o.color ? ink(o.color) : d[8];
      for (let i = 0; i < n; i++) {
        const p = P[head]; head = (head + 1) % N;
        const a = ((dir + (R() - 0.5) * cone) * Math.PI) / 180, v = sp * (0.45 + R() * 0.75);
        p.on = 1; p.k = k; p.x = p.px = x + (R() - 0.5) * size * 0.6; p.y = p.py = y + (R() - 0.5) * size * 0.6; p.vx = Math.cos(a) * v + (o.vx || 0); p.vy = -Math.sin(a) * v + (o.vy || 0);
        p.t = 0; p.L = Math.max(2, life * (0.65 + R() * 0.6)); p.s = size * (0.6 + R() * 0.7); p.c = cols[(R() * cols.length) | 0]; p.own = o.color ? 1 : 0; p.g = o.grav ?? d[6]; p.d = d[7];
        p.a = R() * TAU; p.w = (R() - 0.5) * 0.5; p.b = o.back ?? (BACKISH[k] ? (R() < 0.6 ? 1 : 0) : 0); p.h = (R() * 100) | 0;
      }
    },
    ring(x, y, o = {}) { put(rings, { x, y, r0: o.r0 ?? 8, r1: o.r1 ?? 70, L: o.life ?? 16, c: idx(o.color ?? '#fdf6e3'), w: o.w ?? 5, f: o.flat ?? 0, b: o.back ?? 0, e: o.edge ? idx(o.edge) : 0 }, 28); },
    bolt(x0, y0, x1, y1, o = {}) { put(bolts, { x0, y0, x1, y1, c: idx(o.color ?? '#5b7cff'), w: o.w ?? 2.4, L: o.life ?? 10, bend: o.bend }, 14); },
    flash(x, y, r = 60, color = '#ffea8c', life = 8) { put(flashes, { x, y, r, c: idx(color), L: Math.max(3, life) }, 20); },
    streak(pts, o = {}) { if (pts && pts.length > 1) put(streaks, { p: pts.map((q) => [q.x ?? q[0], q.y ?? q[1]]), c: idx(o.color ?? '#fdf6e3'), w: o.w ?? 9, L: o.life ?? 9, b: o.back ?? 0, e: o.edge ? idx(o.edge) : 0 }, 30); },
    scoop(x, y, o = {}) { const a = (-(o.dir ?? 0) * Math.PI) / 180; put(scoops, { x, y, a, l: o.len ?? 50, w: o.w ?? 10, go: o.go ?? 40, d: o.side ?? 1, L: o.life ?? 14, c: (o.cols || ['#fdf6e3', '#b6a7e4', '#8475c0', '#2e2850']).map(idx), b: o.back ?? 0 }, 18); },
    shake(a = 0.3, dx, dy) { fx.trauma = Math.min(1, fx.trauma + a); const l = dx || dy ? Math.sqrt(dx * dx + dy * dy) : 0; fx.ax = l ? 0.3 + (0.85 * Math.abs(dx)) / l : 1; fx.ay = l ? 0.3 + (0.85 * Math.abs(dy)) / l : 0.75; },
    kick(dx = 0, dy = 0) { fx.kx += dx; fx.ky += dy; },
    decal(x, kind = 'crack', o = {}) { put(decals, { x, k: kind, L: o.life ?? 900, w: o.w ?? 60, c: o.color ? idx(o.color) : 0 }, 26); },
    /** leave rubble lying on the floor */
    crumbs(x, w, n, color, size = 3) { const c = ink(color); for (let i = 0; i < n; i++) settle(x + (R() - 0.5) * w, size * (0.5 + R()), c[(R() * c.length) | 0]); },

    /** advance one tick. r < 1 slows particles (hitstop, planning) */
    step(r = 1) {
      rate = r; live = 0;
      for (const p of P) {
        if (!p.on) continue; live++;
        p.px = p.x; p.py = p.y; p.t += r; if (p.t >= p.L) { p.on = 0; if (BOUNCE[p.k] && p.y > -3 && p.h < 62) settle(p.x, p.s, p.c, p.k === 'shard' ? 700 : 1500); continue; }
        const dr = r === 1 ? p.d : 1 - (1 - p.d) * r; p.vx *= dr; p.vy = p.vy * dr + p.g * r; p.x += p.vx * r; p.y += p.vy * r; p.a += p.w * r;
        if (p.y > 0 && p.vy > 0) {
          if (BOUNCE[p.k]) { p.y = 0; p.vy *= -BOUNCE[p.k]; p.vx *= 0.6; p.w *= 0.5; if (Math.abs(p.vy) < 0.7) { p.vy = 0; p.g = 0; p.w = 0; p.vx = 0; } }
          else if (WET[p.k]) { p.on = 0; if (p.h < 34) put(rings, { x: p.x, y: 2 + (p.h % 6), r0: 1, r1: 5 + p.s * 2, L: 12, c: p.c, w: 1.4, f: 0.72, b: 1 }, 28); }
          else if (p.g > 0) { p.y = 0; p.vy = 0; if (p.g < 0.04) p.vx = 0; } else p.y = 0;
        }
      }
      for (const L of [scoops, rings, bolts, flashes, streaks, decals]) { let j = 0; for (const q of L) { q.t += L === decals ? 1 : r; if (q.t < q.L) L[j++] = q; } L.length = j; }
      for (const q of C) if (q.L > 0) q.L--;
      fx.trauma = Math.max(0, fx.trauma - 0.026 * r);
    },
    setDensity(d) { dens = d; },
    get live() { return live; },
    reset() { for (const p of P) p.on = 0; for (const q of C) q.L = 0; scoops.length = rings.length = bolts.length = flashes.length = streaks.length = decals.length = 0; fx.trauma = 0; fx.kx = fx.ky = 0; live = 0; seed = 1; },

    /** floor marks. r: raster, c: view { K, ox, oy } mapping world to art px */
    drawDecals(r, c) {
      for (const d of decals) {
        const x = Math.round(d.x * c.K + c.ox), y = c.oy + 4, k = Math.min(16, ((d.L - d.t) / 90) * 16), w = d.w * 0.5 * c.K * Math.min(1, 0.4 + d.t / 5);
        if (d.k === 'crack' || d.k === 'dent') {
          const col = d.c || stone[1]; if (d.k === 'dent') { r.oval(x, y + 1, w * 0.8, 3.2, stone[2], k); r.oval(x, y + 2, w * 0.55, 2, stone[1], k); }
          for (let i = 0; i < 7; i++) { let a = x, b = y; const dir = i < 4 ? (i % 2 ? 1 : -1) : hash(d.s + i) - 0.5, L = w * (0.45 + hash(d.s + i * 3) * 0.6), up = i % 3 === 0 ? -0.05 : 0.16 + hash(d.s + i * 7) * 0.3; for (let q = 0; q < 4; q++) { const nx = a + (dir * L) / 4, ny = Math.max(c.oy + 1, b + up * (L / 4) + (hash(d.s + i * 11 + q) - 0.5) * 2.4); r.line(a, b, nx, ny, col); if (q < 2) r.line(a, b + 1, nx, ny + 1, stone[5]); a = nx; b = ny; } }
        } else if (d.k === 'scorch') { const q = d.c || char[2]; r.oval(x, y + 1, w, 4, q, k * 0.55); r.oval(x, y + 1, w * 0.7, 2.8, tone(q, -1), k * 0.8); r.oval(x, y + 1, w * 0.35, 1.6, char[1], k); for (let i = 0; i < 6; i++) if (d.t < 260 * hash(d.s + i)) r.px(x + Math.round((hash(d.s + i * 3) - 0.5) * w * 1.4), y + Math.round((hash(d.s + i * 5) - 0.3) * 4), (d.t >> 3) + i & 1 ? fire[4] : fire[3]); }
        else { const q = d.c || (d.k === 'frost' ? ice[2] : sea[3]); r.oval(x, y + 1, w, 3.6, q, k * 0.62); r.oval(x - 1, y, w * 0.6, 1.6, tone(q, 1), k); }
      }
      for (const q of C) if (q.L > 0) { const x = Math.round(q.x * c.K + c.ox), y = c.oy + Math.round(q.d * c.K), n = Math.max(1, Math.round(q.s * c.K * 0.8 * Math.min(1, q.L / 60))); if (n > 1) { r.rect(x, y - n + 1, n, n, q.c); r.rect(x, y - n + 1, n, 1, tone(q.c, 1)); r.rect(x, y + 1, n + 1, 1, stone[2]); } else r.px(x, y, q.c); }
    },
    /** layer 'back' goes under the fighters, 'front' over them. a = interpolation 0..1 */
    draw(r, c, layer, a = 1) {
      const back = layer === 'back' ? 1 : 0, Q = c.K, X = (x) => x * Q + c.ox, Y = (y) => y * Q + c.oy;
      for (const s of scoops) if (s.b === back) roll(r, s, c, Math.floor((s.t + a * rate) / 2) * 2 / s.L);
      for (const s of streaks) if (s.b === back) slash(r, s, X, Y, Q, (s.t + a * rate) / s.L);
      for (const p of P) if (p.on && p.b === back) one(r, p, X(p.px + (p.x - p.px) * a), Y(p.py + (p.y - p.py) * a), Q);
      for (const q of rings) if (q.b === back) {
        const u = Math.min(1, (q.t + a * rate) / q.L), e = 1 - (1 - u) * (1 - u) * (1 - u), rr = (q.r0 + (q.r1 - q.r0) * e) * Q, w = Math.max(1, Math.round(q.w * Q * (1 - u) * 0.8)); // breaks into dashes as it dies
        if (q.e && u < 0.7) r.ring(X(q.x), Y(q.y), rr + 1, (rr + 1) * (1 - q.f), w + 2, q.e, 16, u > 0.3 ? Math.max(5, Math.round(rr / 6)) : 0, hash(q.s));
        r.ring(X(q.x), Y(q.y), rr, rr * (1 - q.f), w, u < 0.35 ? tone(q.c, 1) : q.c, 16, u > 0.3 ? Math.max(5, Math.round(rr / 6)) : 0, hash(q.s));
      }
      if (back) return;
      for (const f of flashes) { const u = f.t / f.L, n = 6 + (f.s % 3), rr = Math.min(f.r * 0.62, 58) * Q * (u < 0.35 ? 1 : 1.12 - u * 0.75); star(r, X(f.x), Y(f.y), rr, n, hash(f.s) * 3 + (f.t >> 2), f.c); if (u < 0.62) star(r, X(f.x), Y(f.y), rr * 0.58, n, hash(f.s) * 3 + (f.t >> 2), bone[5]); }
      for (const b of bolts) {
        const u = b.t / b.L, sd = b.s + Math.floor(b.t / 3) * 7; let m = b.bend; if (u > 0.7 && (b.t >> 1) & 1) continue;
        if (typeof m === 'number') { const dx = b.x1 - b.x0, dy = b.y1 - b.y0, l = Math.sqrt(dx * dx + dy * dy) || 1; m = [(b.x0 + b.x1) / 2 + (dy / l) * m, (b.y0 + b.y1) / 2 - (dx / l) * m]; }
        const pts = m ? [[b.x0, b.y0], [m.x ?? m[0], m.y ?? m[1]], [b.x1, b.y1]] : [[b.x0, b.y0], [b.x1, b.y1]]; for (let i = 1; i < pts.length; i++) zap(r, X(pts[i - 1][0]), Y(pts[i - 1][1]), X(pts[i][0]), Y(pts[i][1]), sd + i * 31, u < 0.5 ? 2 : 1, b.c, u < 0.6);
      }
    },
  };
  return fx;
}
/** hard star: n long points, short valleys */
export function star(r, x, y, R, n, turn, c) { const P = []; for (let i = 0; i < n * 2; i++) { const a = turn + ((i + (i % 2 ? 0 : (hash(i * 5 + n) - 0.5) * 0.7)) / (n * 2)) * TAU, q = i % 2 ? R * (0.2 + hash(i * 11 + n) * 0.1) : R * (i % 4 ? 0.4 + hash(i * 3 + n) * 0.22 : 0.86 + hash(i * 7 + n) * 0.34); P.push([x + Math.cos(a) * q, y + Math.sin(a) * q * 0.82]); } r.poly(P, c); }
function slash(r, s, X, Y, Q, u) {
  if (u >= 1) return; const n = s.p.length, A = [], B = []; for (let i = 0; i < n; i++) { const p = s.p[i], a = s.p[Math.max(0, i - 1)], b = s.p[Math.min(n - 1, i + 1)], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1, v = i / (n - 1), w = Math.sin(Math.min(1, v * 1.05) * Math.PI * 0.62) * s.w * 0.5 * (1 - u) * Q + 0.5; if (v < u * 0.7) continue; A.push([X(p[0]) - (dy / l) * w, Y(p[1]) + (dx / l) * w]); B.unshift([X(p[0]) + (dy / l) * w, Y(p[1]) - (dx / l) * w]); }
  if (A.length > 1) { const P = A.concat(B); if (s.e && u < 0.75) for (const [a, b] of [[-1, 0], [1, 0], [0, -1], [0, 1]]) r.poly(P.map(([x, y]) => [x + a, y + b]), s.e); r.poly(P, s.c); if (s.w * Q * (1 - u) > 5) { const m = P.map(([x, y], i) => { const o = P[P.length - 1 - i]; return [x + (o[0] - x) * 0.32, y + (o[1] - y) * 0.32]; }); r.poly(m, tone(s.c, 1) === s.c ? bone[5] : tone(s.c, 1)); } }
}
/**
 * Centre line of a rolled gust, [[x, y, width], ...] from its torn tail to its front, which rolls over like a wave. (x, y) is where the
 * roll begins, a the direction in radians (y down), side 1 or -1 says which way it rolls, turn how far, ph shifts the bend of the tail.
 */
export function curl(x, y, a, len, w, side = 1, turn = 4.6, ph = 0) {
  const P = [], c = Math.cos(a), n = Math.sin(a), R = w * 1.05, put = (u, v, k) => P.push([x + c * u - n * v, y + n * u + c * v, w * k]);
  for (let i = 0; i <= 8; i++) { const u = i / 8; put(-len * (1 - u), side * Math.sin((1 - u) * 3.4 + ph) * w * 0.55 * (1 - u), 0.1 + 0.9 * u * (2 - u)); }
  for (let j = 1; j <= 10; j++) { const v = j / 10, r = R * (1 - 0.52 * v), q = v * turn; put(Math.sin(q) * r, -side * (R - Math.cos(q) * r), 1 - 0.6 * v); }
  return P;
}
/** the same gust thrown by an event: it runs out along its line, rolls up further and gets thinner. Round stamps keep it solid */
function roll(r, s, c, u) {
  if (u >= 1) return; const Q = c.K, e = 1 - (1 - u) * (1 - u), g = s.w * (u < 0.15 ? 0.7 : u < 0.5 ? 1 : 1 - (u - 0.5) * 1.5), go = s.go * e, P = curl((s.x + Math.cos(s.a) * go) * Q + c.ox, (s.y + Math.sin(s.a) * go) * Q + c.oy, s.a, s.l * Q * (0.45 + 0.55 * Math.sin(Math.min(1, u * 1.6 + 0.2) * Math.PI * 0.75)), g * Q, s.d, 2.6 + u * 3, u * 2);
  const lay = (k, off, add, col) => { for (let i = 1; i < P.length; i++) { const a = P[i - 1], b = P[i], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1, n = Math.max(1, Math.ceil(l / Math.max(1.5, a[2] * 0.22))); for (let j = 0; j < n; j++) { const v = j / n, w = a[2] + (b[2] - a[2]) * v, R = (w * k) / 2 + add, o = off * s.d * w; if (R > 0.4) r.oval(a[0] + dx * v - (dy / l) * o, a[1] + dy * v + (dx / l) * o, R, R, col); } } };
  lay(1, 0, 1.2, s.c[3]); lay(1, 0, 0, s.c[1]); lay(0.34, -0.3, 0, s.c[2]); lay(0.42, 0.22, 0, s.c[0]);
}
/** jagged lightning: white core, one coloured pixel each side */
export function zap(r, x0, y0, x1, y1, seed, w, c, forks = true) {
  const n = Math.max(3, Math.round(Math.sqrt((x1 - x0) ** 2 + (y1 - y0) ** 2) / 11)), dx = x1 - x0, dy = y1 - y0, l = Math.sqrt(dx * dx + dy * dy) || 1, P = []; for (let i = 0; i <= n; i++) { const u = i / n, o = i && i < n ? (hash(seed + i * 3.7) - 0.5) * 15 : 0; P.push([x0 + dx * u - (dy / l) * o, y0 + dy * u + (dx / l) * o]); }
  const F = []; if (forks) for (let i = 1; i < n; i += 2) if (hash(seed + i * 9) > 0.45) { let [x, y] = P[i]; const a = Math.atan2(dy, dx) + (hash(seed + i) - 0.5) * 2.4, q = [[x, y]]; for (let k = 0; k < 3; k++) { x += Math.cos(a + (hash(seed + i + k) - 0.5)) * 7; y += Math.sin(a + (hash(seed + i + k * 5) - 0.5)) * 7; q.push([x, y]); } F.push(q); }
  for (const q of F) for (let i = 1; i < q.length; i++) r.line(q[i - 1][0], q[i - 1][1], q[i][0], q[i][1], c, 1);
  for (let i = 1; i < P.length; i++) r.line(P[i - 1][0], P[i - 1][1], P[i][0], P[i][1], c, w + 2); for (let i = 1; i < P.length; i++) r.line(P[i - 1][0], P[i - 1][1], P[i][0], P[i][1], bone[5], w);
}
/** a round clump of dust, smoke or steam: three lobes, lit top left, that erode instead of fading */
export function puff(r, x, y, R, c, u, h) {
  const k = u < 0.5 ? 16 : u < 0.72 ? 11 : 6, a = h * 0.7; if (R < 1) { r.px(Math.round(x), Math.round(y), c); return; }
  if (R > 2.2) { r.oval(x + Math.cos(a) * R * 0.75, y + Math.sin(a) * R * 0.4 + R * 0.2, R * 0.62, R * 0.58, tone(c, -1), k); r.oval(x - Math.cos(a) * R * 0.7, y + R * 0.25, R * 0.55, R * 0.5, c, k); } r.oval(x, y, R, R * 0.9, c, k); if (R > 2.2) r.oval(x - R * 0.28, y - R * 0.3, R * 0.55, R * 0.45, tone(c, 1), k);
}
function one(r, p, x, y, Q) {
  const u = p.t / p.L, s = p.s * Q; const xi = Math.round(x), yi = Math.round(y);
  switch (p.k) {
    case 'dust': case 'smoke': case 'steam': puff(r, x, y, s * (u < 0.25 ? 0.55 + u * 1.8 : 1 - (u - 0.25) * 0.85), p.c, u, p.h); break;
    case 'flame': { // white heat to red as it ages: a lick two or three pixels wide that points along its motion
      const c = p.own ? (u < 0.4 ? tone(p.c, 1) : u < 0.75 ? p.c : tone(p.c, -1)) : FLAME[Math.min(6, (u * 7) | 0)], R = s * (1 - u * 0.75) * 0.8, l = Math.sqrt(p.vx * p.vx + p.vy * p.vy) || 1, dx = p.vx / l, dy = p.vy / l; if (R < 1.2) { r.rect(xi, yi, 1, 1, c); break; }
      r.poly([[x + dx * R * 1.9, y + dy * R * 1.9], [x - dy * R, y + dx * R], [x - dx * R * 0.9, y - dy * R * 0.9], [x + dy * R, y - dx * R]], c); if (R > 2.6 && u < 0.6) r.oval(x - dx * R * 0.2, y - dy * R * 0.2, R * 0.45, R * 0.45, tone(c, 1)); break;
    }
case 'chips': { // a broken stone: chipped corners, lit from above, dark below. Three outlines so that no two neighbours match
      const n = Math.max(1, Math.round(s * (u > 0.85 ? 0.7 : 1))), v = Math.floor(p.s * 97) % 3; if (n < 3) { r.rect(xi, yi - n + 1, n, n, p.c); break; } const w = n + (v === 1 ? 2 : 0), h = n - (v === 1 ? 1 : 0), y = yi - h + 1;
      r.rect(xi + 1, y - 1, w - 2 + (v === 2 ? 1 : 0), 1, INKI); r.rect(xi, y, w, h, INKI); r.rect(xi - 1, y + 1, 1, h - 1, INKI); r.rect(xi + w, y + (v ? 1 : 0), 1, h - 1, INKI); r.rect(xi, y + h, w, 1, INKI); r.rect(xi + 1, y, w - 2, 1, tone(p.c, 1)); r.rect(xi, y + 1, w, h - 1, p.c); r.px(xi, y + 1, tone(p.c, 1)); r.rect(xi + 1, y + h - 1, w - 1, 1, tone(p.c, -1)); r.px(xi + w - 1, y + 1, tone(p.c, -1)); break; }
    case 'shard': { const n = s * 0.8, a = p.a; if (n < 1.6) { r.px(xi, yi, p.c); break; } const P = [[x + Math.cos(a) * n * 1.3, y + Math.sin(a) * n * 1.3], [x + Math.cos(a + 2.2) * n * 0.6, y + Math.sin(a + 2.2) * n * 0.6], [x + Math.cos(a + 4.1) * n * 0.6, y + Math.sin(a + 4.1) * n * 0.6]]; r.poly(P, p.c); r.line(P[0][0], P[0][1], P[1][0], P[1][1], bone[5]); break; }
    case 'drop': case 'splash': { const n = Math.max(1, Math.round(s * (p.k === 'splash' ? 1 - u * 0.4 : 0.9))), l = Math.sqrt(p.vx * p.vx + p.vy * p.vy) || 1; r.rect(xi, yi, n, n, p.c); if (n > 1) r.px(xi, yi, tone(p.c, 1)); if (l > 2.4) r.rect(Math.round(x - (p.vx / l) * n), Math.round(y - (p.vy / l) * n), Math.max(1, n - 1), Math.max(1, n - 1), tone(p.c, -1)); break; }
    case 'frost': { const R = Math.max(0, Math.round(s * Math.sin(Math.min(1, u * 1.1 + 0.1) * Math.PI) * 0.8)); r.px(xi, yi, bone[5]); if (R > 0) { r.rect(xi - R, yi, R * 2 + 1, 1, p.c); r.rect(xi, yi - R, 1, R * 2 + 1, p.c); if (R > 1) r.px(xi, yi, bone[5]); } break; }
    case 'gust': { // a curved dash with gaps that slides along its own path
      const l = Math.sqrt(p.vx * p.vx + p.vy * p.vy) || 1, dx = p.vx / l, dy = p.vy / l, L = s * (0.4 + Math.sin(u * Math.PI) * 0.8), bow = (p.w > 0 ? 1 : -1) * L * 0.16, n = Math.max(3, Math.round(L)); for (let i = 0; i < n; i++) { const v = i / (n - 1), q = Math.sin(v * Math.PI) * bow, w = v > 0.45 && v < 0.9 && s > 12 ? 2 : 1; if ((i + (p.t | 0)) % 9 > 6 || (u > 0.6 && i % 3 === 0)) continue; r.rect(Math.round(x + dx * L * (v - 0.7) - dy * q), Math.round(y + dy * L * (v - 0.7) + dx * q), w, w > 1 ? 2 : 1, v > 0.6 ? tone(p.c, 1) : p.c); } break;
    }
    case 'spark': { const l = u < 0.5 ? 1.7 : 0.9, w = s > 2 && u < 0.4 ? 2 : 1; r.line(x, y, x - p.vx * l * Q, y - p.vy * l * Q, p.c, w); if (u < 0.5) r.px(xi, yi, bone[5]); break; }
    case 'ember': { const n = s * (1 - u * 0.6) > 1.7 ? 2 : 1, wob = Math.round(Math.sin(p.h + p.t * 0.12) * 1.6); if (((p.t >> 2) + p.h) % 5 === 0 && u > 0.4) break; r.rect(xi + wob, yi, n, n, u > 0.7 ? tone(p.c, -1) : p.c); break; }
    case 'ash': case 'fall': { const n = s > 1.7 && u < 0.6 ? 2 : 1, w = Math.round(Math.sin(p.h + p.t * 0.05) * 4 * Q); if (u > 0.85 && (p.t >> 2) & 1) break; r.rect(xi + w, yi - n, n, n, p.k === 'ash' && u > 0.5 ? tone(p.c, -1) : p.c); break; }
    case 'leaf': { // turns over as it falls: a sliver, a blade, on edge, a blade the other way
      if (u > 0.9 && (p.t >> 2) & 1) break; const lies = p.y >= 0, f = lies ? 0 : ((p.t >> 3) + p.h) & 3, n = Math.max(3, Math.round(s)), x0 = xi + (lies ? 0 : Math.round(Math.sin(p.h + p.t * 0.055) * 9 * Q)), y0 = yi - 1, lo = tone(p.c, -1), hi = tone(p.c, 1);
      if (f === 0) { r.rect(x0, y0, n, 1, p.c); r.rect(x0 + 1, y0 + 1, n - 2, 1, lo); } else if (f === 2) { r.rect(x0 + (n >> 1), y0 - 2, 1, n - 1, p.c); r.px(x0 + (n >> 1) + 1, y0 - 1, lo); }
      else for (let i = 0; i < 3; i++) r.rect(x0 + (f === 1 ? 2 - i : i), y0 - 2 + i, n - 2, 1, [hi, p.c, lo][i]); break; }
    default: { const n = Math.max(1, Math.round(s * (1 - u))); r.rect(xi, yi, n, n, p.c); }
  }
}
/** one tongue of fire standing on row y (exclusive), w wide and h tall, in nested flat tones. frame changes the drawing */
export function tongue(r, x, y, w, h, frame, seed, cols = fire, lean = 0) {
  const T = [[2, 1], [3, 0.78], [4, 0.52], [5, 0.28]]; h = Math.max(2, h * (0.78 + hash(seed * 3.1 + frame * 1.7) * 0.44)); const sway = (hash(seed + frame * 2.3) - 0.5) * w * 0.5 + lean, nip = 0.3 + hash(seed + frame) * 0.3;
  for (const [t, k] of T) { const H = Math.round(h * k), half = (w / 2) * (0.45 + k * 0.55); if (H < 1 || (h < 6 && t === 5)) continue; const c = cols[t] ?? cols[cols.length - 1]; for (let j = 0; j < H; j++) { const v = j / H, q = half * Math.pow(1 - v, 0.8) * (1 - Math.max(0, 0.32 - Math.abs(v - nip)) * 0.7), cx = x + sway * v * v; const a = Math.round(cx - q), n = Math.max(1, Math.round(cx + q) - a); r.rect(a, y - 1 - j, n, 1, c); } }
  if (h > 9 && hash(seed * 5 + frame) > 0.5) r.rect(Math.round(x + sway * 1.5), Math.round(y - h - 3 - hash(seed + frame) * 3), 2, 2, cols[3]);
}
export { BAYER };
/** a sink with the same surface, for ghosts and thumbnails that must not spawn anything */
export const NOFX = { trauma: 0, scoop() {}, burst() {}, ring() {}, bolt() {}, flash() {}, streak() {}, shake() {}, kick() {}, decal() {}, crumbs() {}, step() {}, reset() {}, draw() {}, drawDecals() {} };
