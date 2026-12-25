// Pixel work for the interface: every shape here is painted cell by cell into a small canvas and enlarged by a whole number.
import { h } from './dom.js';
import { INKS } from './words.js';

const B4 = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5];
/** ordered dither: is cell (x,y) on when a tone is `v` strong (0..1)? */
export const dith = (x, y, v) => v * 16 > B4[(y & 3) * 4 + (x & 3)] + 0.5;
const hash = (n) => { const x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); };
const px = (c) => { const v = parseInt(c.slice(1), 16); return (255 << 24) | ((v & 255) << 16) | (v & 0xff00) | (v >> 16); }; // to little-endian RGBA
const calm = () => document.documentElement.dataset.motion === 'calm';

/** Each element has one field pattern. at(x,y) → 0 field, 1 shade, 2 light: only two tones away from the flat ink, so text stays easy to read over it. */
const FIELD = {
  // strata: broad slabs stacked unevenly, a lit lip on each, a few loose stones
  earth(w, H, f) {
    const L = [0.5, 0.66, 0.82].map((b, i) => { const a = []; let x = 0, n = i * 40 + 3; while (x < w) { const run = 14 + Math.floor(hash(n) * 26), y = Math.floor(H * b + (hash(n + 0.5) - 0.5) * H * 0.13 / 1); const q = y - (y % 4); for (let k = 0; k < run; k++) a[x + k] = q; x += run; n++; } return a; });
    const loose = (f % 40) >> 1;
    return (x, y) => {
      for (let i = 2; i >= 0; i--) { const t = L[i][x]; if (y < t) continue; if (y === t || y === t + 1) return 2; const d = y - t; if (i === 1) return d < 4 ? 0 : dith(x, y, 0.5) && d < 12 ? 1 : 0; return d > 26 && dith(x, y, 0.5) && i === 0 ? 0 : (x !== 0 && L[i][x - 1] !== t && d < 40) ? 0 : 1; }
      const t = L[0][x]; return hash(x >> 2) > 0.965 && y >= t - 4 - ((loose + (x >> 2)) % 20 === 0 ? 1 : 0) && y < t && (x & 3) < 3 ? 1 : 0;
    };
  },
  // swell: rows of the same wave sliding past each other
  water(w, H, f) {
    const S = [0, 0, 0, 1, 1, 2, 3, 4, 5, 5, 6, 6, 6, 5, 5, 4, 3, 2, 1, 1, 0, 0, 0, 0], N = S.length;
    const top = [0.46, 0.62, 0.78, 0.94].map((b, i) => { const a = [], v = i % 2 ? f : -f, o = Math.floor(v * (i + 2) / 3) + i * 9; for (let x = 0; x < w; x++) a[x] = Math.floor(H * b) - S[(((x + o) % N) + N) % N]; return a; });
    return (x, y) => { for (let i = 3; i >= 0; i--) { const t = top[i][x], d = y - t; if (d < 0) continue; if (d === 0) return hash(((x + i * 31) >> 3) + i) > 0.3 ? 2 : 1; const even = i % 2 === 0; return d < 5 ? (even ? 1 : 0) : dith(x, y, d < 10 ? 0.5 : 0.25) ? (even ? 0 : 1) : even ? 1 : 0; } return 0; };
  },
  // tongues: flames held for a few frames at a time, square embers above
  fire(w, H, f) {
    const k = f >> 1, near = [], far = [];
    // each tongue is a pointed column, two cells wide per step, leaning one way and then the other; the bed between them stays level
    const lick = (a, base, amp, wide, seed) => {
      for (let x = 0; x < w; x++) a[x] = base;
      for (let c = -1; c * wide < w + wide; c++) {
        const m = c * wide + Math.floor(hash(c + seed) * wide * 0.7), beat = (k + Math.floor(hash(c + seed + 9) * 6)) % 6, tall = amp * (0.35 + 0.65 * hash(c * 3.7 + seed)) * [0.8, 1, 0.9, 1.08, 0.86, 0.96][beat], half = wide * (0.42 + 0.3 * hash(c + seed + 3)), lean = [0, 1, 2, 1, 0, -1][beat];
        for (let x = Math.max(0, Math.floor(m - half) & ~1); x < Math.min(w, m + half); x++) { const d = Math.abs((x & ~1) - m) / half; if (d >= 1) continue; const up = tall * (1 - d) ** 1.25, at = x + Math.round((lean * up) / amp * 1.5); if (at >= 0 && at < w) a[at] = Math.max(a[at], Math.floor((base + up) / 2) * 2); }
      }
    };
    lick(far, Math.floor(H * 0.2), H * 0.44, 30, 5); lick(near, Math.floor(H * 0.09), H * 0.3, 21, 71);
    const em = []; for (let i = 0; i < 16; i++) { const p = (hash(i * 9.1) + f * (0.006 + hash(i) * 0.006)) % 1; em.push([Math.floor(hash(i * 5.3) * w + Math.sin(p * 9 + i) * 5), Math.floor(H * (0.78 - p * 0.8)), p < 0.5 ? 2 : 1]); }
    return (x, y) => { const u = H - y; if (u < near[x]) return u > near[x] - 3 ? 2 : 1; if (u < far[x]) return u > far[x] - 3 ? 1 : dith(x, y, 0.5) ? 1 : 0; for (const q of em) if (x >= q[0] && x < q[0] + q[2] && y >= q[1] && y < q[1] + q[2]) return 2; return 0; };
  },
  // currents: long broken strokes that climb and drop a step at a time
  air(w, H, f) {
    const rows = []; for (let i = 0; i < 9; i++) rows.push({ y: Math.floor(H * (0.12 + i * 0.105)), s: 1 + (i % 3), o: Math.floor(hash(i + 2) * 400), len: 34 + Math.floor(hash(i + 8) * 60), gap: 40 + Math.floor(hash(i + 4) * 70), tone: i % 3 === 0 ? 2 : 1 });
    const cloud = (x) => { const c = (x + (f >> 1)) >> 2; return Math.floor(H * 0.86 - (hash(c >> 3) * 5 + hash((c >> 2) + 50) * 3) * 2) & ~1; };
    return (x, y) => { if (y >= cloud(x)) return y < cloud(x) + 2 ? 2 : dith(x, y, y - cloud(x) > 14 ? 0.75 : 0.5) ? 1 : 0; for (const r of rows) { const u = (x + r.o + f * r.s) % (r.len + r.gap); if (u >= r.len) continue; const bend = [0, 0, 1, 2, 3, 3, 2, 1][(((x + r.o) >> 4) % 8 + 8) % 8]; if (y === r.y - bend || (y === r.y - bend + 1 && u > 6 && u < r.len - 10)) return r.tone; } return 0; };
  },
};
export const tones = (kind) => [INKS[kind].field, INKS[kind].shade, INKS[kind].lit];

/** fills a small canvas with an element's pattern; mask(x,y) → false leaves a cell empty */
export function paintField(c, kind, f, mask) {
  const w = c.width, H = c.height; if (!w || !H) return; const g = c.getContext('2d'), im = g.createImageData(w, H), d = new Uint32Array(im.data.buffer), at = FIELD[kind](w, H, f), col = tones(kind).map(px);
  for (let y = 0, i = 0; y < H; y++) for (let x = 0; x < w; x++, i++) if (!mask || mask(x, y)) d[i] = col[at(x, y)];
  g.putImageData(im, 0, 0);
}
/** A living field that covers its parent. It redraws a handful of times a second, like hand-made frames, and rests when unseen or in calm mode. */
export function backdrop({ size = 4 } = {}) {
  const c = h('canvas.sh-field', { 'aria-hidden': 'true' }); let f = Math.floor(Math.random() * 60), seen = '', lost = 0;
  const draw = (force) => {
    if (!c.isConnected) return; const cur = c.closest('[data-el]')?.dataset.el || 'water', w = Math.ceil(c.parentElement.clientWidth / size), H = Math.ceil(c.parentElement.clientHeight / size), key = [w, H, cur, f].join(); if (!w || (!force && key === seen)) return; seen = key;
    if (c.width !== w || c.height !== H) { c.width = w; c.height = H; c.style.width = w * size + 'px'; c.style.height = H * size + 'px'; } paintField(c, cur, f);
  };
  const tick = () => { if (c.isConnected) lost = 0; else if (++lost > 20) { clearInterval(id); ro?.disconnect(); return; } if (!document.hidden && !calm()) f++; draw(); };
  const id = setInterval(tick, 150), ro = typeof ResizeObserver === 'function' ? new ResizeObserver(() => draw()) : null; requestAnimationFrame(() => { draw(); if (c.parentElement) ro?.observe(c.parentElement); });
  c.redraw = () => draw(); return c;
}

// ───────────── the lung ─────────────
/** is the title stacked instead of side by side? A phone on its side has the shape for two halves, however small it is. shell.css asks the same */
export const upright = (w, h) => w / h < 1.15 || (w < 860 && h > 480);
/** the title's disc: an element's field cut to a stepped circle with a dithered rim. breathe(0..1) sets how full it is. */
export function lung() {
  const c = h('canvas.sh-lung', { 'aria-hidden': 'true' }), SIZE = 4; let kind = 'water', full = 0, f = 0, seen = '';
  const draw = () => {
    if (!c.isConnected) return; const W = c.parentElement.clientWidth, HH = c.parentElement.clientHeight, w = Math.ceil(W / SIZE), H = Math.ceil(HH / SIZE); if (!w) return;
    const tall = upright(W, HH), step = Math.round(full * 12), key = [w, H, kind, step, f].join(); if (key === seen) return; seen = key;
    if (c.width !== w || c.height !== H) { c.width = w; c.height = H; c.style.width = w * SIZE + 'px'; c.style.height = H * SIZE + 'px'; }
    const R = tall ? Math.max(w * (W < 520 ? 1.02 : 0.66), H * 0.44) : w * (HH < 480 ? 0.52 : 0.45), r = Math.round(R * (0.95 + step * 0.009)), top = H * (HH < 760 && tall ? 0.36 : 0.44), cx = Math.round(tall ? w * 0.46 : w * 0.15), cy = Math.round(tall ? top + R : H * 0.52), r2 = r * r, inner = (r - 9) * (r - 9);
    paintField(c, kind, f, (x, y) => { const dx = x - cx, dy = y - cy, d = dx * dx + dy * dy; return d < inner || (d < r2 && dith(x, y, (r - Math.sqrt(d)) / 9)); });
  };
  return { el: c, draw, set(k) { kind = k; draw(); }, breathe(v) { full = v; draw(); }, frame() { if (!calm()) f++; draw(); } };
}

// ───────────── the name ─────────────
const LOGO = { H: 22, X: 6, S: 5 };
const TONE = { // top edge, body, foot, drop
  earth: ['#5d3d17', '#1a130c', '#36220f', '#e7b362'], water: ['#ffffff', '#eff6f1', '#9fd4d2', '#07383f'], fire: ['#ffffff', '#fff3dc', '#ffc061', '#7a1b09'], air: ['#6f6893', '#211e33', '#3d3860', '#e9e7f4'],
};
function letters(word) {
  // each glyph: [width, [x0,y0,x1,y1,corners,cut?] ...]; corners list how far each row is nicked at that corner, in rows from the edge
  const S = LOGO.S, X = LOGO.X, H = LOGO.H, big = [4, 2, 1, 1], sm = [1];
  const g = {
    H: [15, [0, 0, S, H], [15 - S, 0, 15, H], [S, 9, 15 - S, 13]], l: [5, [0, 0, S, H]],
    e: [15, [0, X, 15, H, [big, big, big, big]], [S, 10, 10, 13, [sm, sm, 0, 0], 1], [S, 16, 15, 18, 0, 1], [S, 15, 10, 19, 0, 1]],
    d: [15, [0, X, 15, H, [big, 0, 0, big]], [10, 0, 15, H], [S, 10, 10, 18, [sm, 0, 0, sm], 1]],
    B: [16, [0, 0, 15, 12, [0, big, [1], 0]], [0, 10, 16, H, [0, [2, 1], big, 0]], [S, 4, 10, 8, [0, sm, sm, 0], 1], [S, 13, 11, 18, [0, sm, sm, 0], 1]],
    r: [11, [0, X, S, H], [S - 1, X, 11, 11, [0, 0, 0, 0]], [S, 11, 6, 12]], a: [15, [0, X, 15, H, [big, big, 0, big]], [0, 11, S, 12, 0, 1], [0, 12, 1, 13, 0, 1], [S, 10, 10, 12, [sm, sm, 0, 0], 1], [S, 15, 10, 19, [sm, 0, 0, sm], 1]],
    t: [10, [2, 1, 7, H, [0, 0, 0, [3, 1, 1]]], [0, X, 10, 10], [6, 18, 10, H], [7, 17, 8, 18]], h: [15, [0, 0, S, H], [S - 1, X, 15, H, [0, big, 0, 0]], [S, 10, 10, H, [sm, sm, 0, 0], 1]],
  };
  let w = 0; for (const ch of word) w += g[ch][0] + 1; w--; const m = Array.from({ length: H }, () => new Uint8Array(w)); let at = 0;
  for (const ch of word) {
    const cell = Array.from({ length: H }, () => new Uint8Array(g[ch][0]));
    for (const [x0, y0, x1, y1, co, cut] of g[ch].slice(1)) for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) { const [tl, tr, br, bl] = (co || [0, 0, 0, 0]).map((q) => q || []), a = y - y0, b = y1 - 1 - y; if (x - x0 < (tl[a] || 0) || x1 - 1 - x < (tr[a] || 0) || x1 - 1 - x < (br[b] || 0) || x - x0 < (bl[b] || 0)) continue; cell[y][x] = cut ? 0 : 1; }
    for (let y = 0; y < H; y++) m[y].set(cell[y], at); at += g[ch][0] + 1;
  }
  return m;
}
/** "Held Breath" as a two-line picture with lit edges, a dithered foot and a hard drop edge. size: CSS pixels per art pixel. */
export function logo() {
  const c = h('canvas.sh-logo', { 'aria-hidden': 'true' }), A = letters('Held'), B = letters('Breath'), H = LOGO.H, lead = H + 5, w = B[0].length + 1, hh = lead + H + 2; c.width = w; c.height = hh;
  c.set = (kind) => {
    const g = c.getContext('2d'), im = g.createImageData(w, hh), d = new Uint32Array(im.data.buffer), [hi, mid, lo, drop] = TONE[kind].map(px);
    for (const [m, oy] of [[A, 0], [B, lead]]) { const on = (x, y) => y >= 0 && y < H && x >= 0 && x < m[0].length && m[y][x]; for (let y = 0; y < H + 2; y++) for (let x = 0; x <= m[0].length; x++) { const i = (y + oy) * w + x; if (x < w && on(x, y)) d[i] = !on(x, y - 1) ? hi : dith(x, y, (y - 12) / 12) ? lo : mid; else if (x < w && (on(x, y - 1) || on(x, y - 2) || on(x - 1, y - 1))) d[i] = drop; } }
    g.putImageData(im, 0, 0);
  };
  c.fit = (maxW, maxH) => { const n = Math.max(2, Math.floor(Math.min(maxW / w, maxH / hh))); c.style.width = w * n + 'px'; c.style.height = hh * n + 'px'; return n; };
  return c;
}

// ───────────── changing screens ─────────────
/** Covers (or uncovers) the page with a colour, cell by cell in dither order, spreading from where you pressed. Resolves when finished. */
export function wipe(root, color, [ox, oy], cover) {
  const CELL = 12, W = root.clientWidth, H = root.clientHeight, w = Math.ceil(W / CELL), hh = Math.ceil(H / CELL), c = h('canvas.sh-wipe', { 'aria-hidden': 'true' }); c.width = w; c.height = hh; c.style.width = w * CELL + 'px'; c.style.height = hh * CELL + 'px';
  const g = c.getContext('2d'), far = Math.hypot(Math.max(ox, 1 - ox) * w, Math.max(oy, 1 - oy) * hh), N = 9; let k = 0; g.fillStyle = color; if (!cover) g.fillRect(0, 0, w, hh); root.append(c);
  return { el: c, done: new Promise((ok) => {
    const next = () => {
      if (++k > N || !c.isConnected) { clearInterval(id); ok(c); return; }
      for (let y = 0; y < hh; y++) for (let x = 0; x < w; x++) { const near = Math.hypot(x - ox * w, y - oy * hh) / far, v = (k / N) * 1.7 - near * 0.7; if (dith(x, y, v)) cover ? g.fillRect(x, y, 1, 1) : g.clearRect(x, y, 1, 1); }
    };
    const id = setInterval(next, 26); next();
  }) };
}

// ───────────── icons ─────────────
const ICON = {
  back: '....##.. ...###.. ..###... .###.... .###.... ..###... ...###.. ....##..', next: '..##.... ..###... ...###.. ....###. ....###. ...###.. ..###... ..##....', check: '........ ......## .....### ##..###. #######. .#####.. ..###... ...#....',
  play: '.##..... .####... .######. .####### .####### .######. .####... .##.....', pause: '.##..##. .##..##. .##..##. .##..##. .##..##. .##..##. .##..##. .##..##.', stepF: '#....##. ###..##. ####.##. #######. #######. ####.##. ###..##. #....##.', stepB: '.##....# .##..### .##.#### .####### .####### .##.#### .##..### .##....#',
  turnF: '#..#..## ##.##.## ######## ######## ######## ######## ##.##.## #..#..##', turnB: '##..#..# ##.##.## ######## ######## ######## ######## ##.##.## ##..#..#', loop: '.....#.. .######. #######. #....#.. ..#....# .####### .######. ..#.....', close: '##....## ###..### .######. ..####.. ..####.. .######. ###..### ##....##',
};
/** an 8 by 8 pixel icon in the current text colour, n CSS pixels per art pixel */
export function icon(name, n = 2) {
  const NS = 'http://www.w3.org/2000/svg', s = document.createElementNS(NS, 'svg'), p = document.createElementNS(NS, 'path'); let d = '';
  ICON[name].split(' ').forEach((r, y) => { for (const m of r.matchAll(/#+/g)) d += `M${m.index} ${y}h${m[0].length}v1h-${m[0].length}z`; });
  for (const [k, v] of Object.entries({ viewBox: '0 0 8 8', width: 8 * n, height: 8 * n, 'aria-hidden': 'true', class: 'sh-icon', 'shape-rendering': 'crispEdges' })) s.setAttribute(k, v); p.setAttribute('d', d); p.setAttribute('fill', 'currentColor'); s.append(p); return s;
}
