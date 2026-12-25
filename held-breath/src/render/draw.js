// Drawing kit shared by every look module. All helpers draw in the CURRENT transform (world space), y down.
//  * points may be [x, y] arrays or {x, y} objects
//  * `t` is time in ticks (60 per second, fractions are fine)
//  * colours are '#rrggbb' unless noted; use g.globalAlpha for translucency (helpers respect and restore it)
//  * nothing here allocates per call beyond small temporaries and nothing uses shadowBlur
export const INK = '#120d1a';          // palette ink: the outer contour colour of the whole game
export const TAU = Math.PI * 2;

// ───────── numbers ─────────
/** 0..1 from any number; same input, same output */
export function hash(n) { const x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); }
const sm = (t) => t * t * (3 - 2 * t);
/** smooth value noise, -1..1. Feature size is 1 unit: scale the inputs yourself. */
export function noise(x, y = 0, t = 0) {
  const xi = Math.floor(x), yi = Math.floor(y), ti = Math.floor(t), u = sm(x - xi), v = sm(y - yi), w = t - ti;
  const c = (a, b, k) => hash(a * 1.13 + b * 57.31 + k * 113.17);
  const plane = (k) => { const a = c(xi, yi, k), b = c(xi + 1, yi, k), d = c(xi, yi + 1, k), e = c(xi + 1, yi + 1, k); return a + (b - a) * u + (d - a + (a - b - d + e) * u) * v; };
  const p = plane(ti); return (w ? p + (plane(ti + 1) - p) * sm(w) : p) * 2 - 1;
}
export const lerp = (a, b, t) => a + (b - a) * t;
export const clamp01 = (v) => (v < 0 ? 0 : v > 1 ? 1 : v);

// ───────── colour ─────────
const RGB = new Map();
export function rgb(c) {
  let v = RGB.get(c); if (v) return v;
  let m = /^#([0-9a-f]{3,8})$/i.exec(c);
  if (m) { let h = m[1]; if (h.length < 6) h = [...h].map((k) => k + k).join(''); v = [0, 2, 4].map((i) => parseInt(h.slice(i, i + 2), 16)); }
  else { m = /rgba?\(([^)]+)\)/.exec(c); v = m ? m[1].split(/[ ,/]+/).slice(0, 3).map(Number) : [255, 255, 255]; }
  if (RGB.size > 2000) RGB.clear();
  RGB.set(c, v); return v;
}
const MIX = new Map();
/** blend two colours; t = 0 gives a, 1 gives b. Cached, so quantise t if it changes every frame (done here to 1/32) */
export function mix(a, b, t) {
  const q = Math.round(clamp01(t) * 32), k = a + b + q; let v = MIX.get(k); if (v) return v;
  const A = rgb(a), B = rgb(b), f = (i) => Math.round(A[i] + (B[i] - A[i]) * (q / 32)).toString(16).padStart(2, '0');
  v = '#' + f(0) + f(1) + f(2); if (MIX.size > 4000) MIX.clear(); MIX.set(k, v); return v;
}
/** same colour with an alpha, as rgba() */
export function rgba(c, a) { const [r, g, b] = rgb(c); return `rgba(${r},${g},${b},${a})`; }

// ───────── shapes ─────────
const X = (p) => (p.x !== undefined ? p.x : p[0]), Y = (p) => (p.y !== undefined ? p.y : p[1]);
/** closed straight-edged shape */
export function poly(g, pts, color, ink, iw = 2) {
  g.beginPath(); for (let i = 0; i < pts.length; i++) i ? g.lineTo(X(pts[i]), Y(pts[i])) : g.moveTo(X(pts[i]), Y(pts[i])); g.closePath(); paint(g, color, ink, iw);
}
function paint(g, color, ink, iw) {
  if (ink) { g.strokeStyle = ink; g.lineWidth = Math.min(iw * 2, 2.6); g.lineJoin = 'round'; g.stroke(); } // one art pixel; the pixel pass adds the outer contour
  if (color) { g.fillStyle = color; g.fill(); }
}
/** closed smooth shape through (near) the points. Optional ink contour of iw px */
export function blob(g, pts, color, ink, iw = 2) {
  const n = pts.length; if (n < 3) return;
  g.beginPath();
  let px = X(pts[n - 1]), py = Y(pts[n - 1]), qx = X(pts[0]), qy = Y(pts[0]);
  g.moveTo((px + qx) / 2, (py + qy) / 2);
  for (let i = 0; i < n; i++) { px = X(pts[i]); py = Y(pts[i]); const q = pts[(i + 1) % n]; g.quadraticCurveTo(px, py, (px + X(q)) / 2, (py + Y(q)) / 2); }
  g.closePath(); paint(g, color, ink, iw);
}
const LX = new Float32Array(256), LY = new Float32Array(256), RX = new Float32Array(256), RY = new Float32Array(256);
/**
 * Tapered smooth ribbon along pts: whip of water, sash, slash, smear. w0/w1 are full widths at the start and end; w0 may be
 * a function (u 0..1) -> width instead. color may be null to leave the path for your own fill. ink adds a contour.
 */
export function ribbon(g, pts, w0, w1, color, ink, iw = 1.6) {
  const n = Math.min(256, pts.length); if (n < 2) return;
  const fn = typeof w0 === 'function';
  for (let i = 0; i < n; i++) {
    const a = pts[i ? i - 1 : 0], b = pts[i < n - 1 ? i + 1 : i], x = X(pts[i]), y = Y(pts[i]);
    let dx = X(b) - X(a), dy = Y(b) - Y(a); const l = Math.sqrt(dx * dx + dy * dy) || 1, u = i / (n - 1);
    const w = (fn ? w0(u) : w0 + (w1 - w0) * u) / 2; dx = (dx / l) * w; dy = (dy / l) * w;
    LX[i] = x + dy; LY[i] = y - dx; RX[i] = x - dy; RY[i] = y + dx;
  }
  g.beginPath(); g.moveTo(LX[0], LY[0]);
  for (let i = 1; i < n - 1; i++) g.quadraticCurveTo(LX[i], LY[i], (LX[i] + LX[i + 1]) / 2, (LY[i] + LY[i + 1]) / 2);
  g.lineTo(LX[n - 1], LY[n - 1]); g.lineTo(RX[n - 1], RY[n - 1]);
  for (let i = n - 2; i > 0; i--) g.quadraticCurveTo(RX[i], RY[i], (RX[i] + RX[i - 1]) / 2, (RY[i] + RY[i - 1]) / 2);
  g.lineTo(RX[0], RY[0]); g.closePath(); paint(g, color, ink, iw);
}
/** straight tapered capsule from (x0,y0) to (x1,y1), full widths w0 and w1 */
export function limb(g, x0, y0, x1, y1, w0, w1, color, ink, iw = 1.6) {
  const a = Math.atan2(y1 - y0, x1 - x0), h = Math.PI / 2;
  g.beginPath(); g.arc(x0, y0, w0 / 2, a + h, a - h); g.arc(x1, y1, w1 / 2, a - h, a + h); g.closePath(); paint(g, color, ink, iw);
}
/** filled circle */
export function dot(g, x, y, r, color, ink, iw = 2) { g.beginPath(); g.arc(x, y, Math.max(0, r), 0, TAU); paint(g, color, ink, iw); }
/** teardrop pointing along (dx, dy) */
export function drop(g, x, y, r, dx, dy, color) {
  const l = Math.sqrt(dx * dx + dy * dy) || 1, k = Math.min(3.4, 1 + l * 0.22) * r; dx /= l; dy /= l;
  g.beginPath(); g.moveTo(x - dx * k, y - dy * k); g.quadraticCurveTo(x - dy * r, y + dx * r, x + dx * r, y + dy * r); g.quadraticCurveTo(x + dy * r, y - dx * r, x - dx * k, y - dy * k);
  g.fillStyle = color; g.fill();
}
/**
 * Chiselled stone filling the box centred on (x, y): jittered outline, flat facets lit from the upper left, ink contour.
 * Tall or wide boxes keep square shoulders, small ones read as pebbles. shades = [light, mid, dark]
 */
export function facet(g, x, y, w, h, seed, shades, ink = INK, iw = 2.2) {
  const [L, M, D] = shades, big = Math.max(w, h), slab = big / Math.min(w, h) > 1.35, n = slab ? 10 : big < 14 ? 6 : 9, P = [];
  for (let i = 0; i < n; i++) {
    const a = ((i + 0.5 + (hash(seed + i * 3.7) - 0.5) * 0.5) / n) * TAU, c = Math.cos(a), s = Math.sin(a), e = slab ? 0.32 : 0.72; // superellipse: small e = boxier
    const j = 1 - hash(seed + i * 9.1) * (slab ? 0.07 : 0.16);
    P.push([x + Math.sign(c) * Math.pow(Math.abs(c), e) * (w / 2) * j, y + Math.sign(s) * Math.pow(Math.abs(s), e) * (h / 2) * j]);
  }
  const ax = x + w * (hash(seed + 5) * 0.16 - 0.14), ay = y + h * (hash(seed + 6) * 0.14 - 0.16);
  if (ink) poly(g, P, M, ink, iw); else poly(g, P, M);
  for (let i = 0; i < n; i++) {
    const p = P[i], q = P[(i + 1) % n], nx = q[1] - p[1], ny = -(q[0] - p[0]), l = Math.sqrt(nx * nx + ny * ny) || 1, li = (-nx * 0.5 - ny * 0.86) / l + (hash(seed + i * 1.9) - 0.5) * 0.5;
    const c = li > 0.45 ? L : li < -0.25 ? D : null; if (!c) continue;
    g.beginPath(); g.moveTo(ax, ay); g.lineTo(p[0], p[1]); g.lineTo(q[0], q[1]); g.closePath(); g.fillStyle = c; g.fill();
  }
}
/** jagged crack starting at (x, y), roughly len long, heading dirDeg (0 = right, 90 = down) */
export function crack(g, x, y, len, dirDeg, seed, color = INK, w = 1.6) {
  let a = (dirDeg * Math.PI) / 180; const n = 6; g.strokeStyle = color; g.lineWidth = w; g.lineJoin = 'miter'; g.beginPath(); g.moveTo(x, y);
  for (let i = 0; i < n; i++) { const b = a + (hash(seed + i) - 0.5) * 1.7; x += (Math.cos(b) * len) / n; y += (Math.sin(b) * len) / n; g.lineTo(x, y); }
  g.stroke();
}

// ───────── element shapes ─────────
/** fire with its base centred on (x, y), w wide, h tall. cols = [outer, middle, core]. lean pushes the tips sideways (px) */
export function flame(g, x, y, w, h, t, seed, cols, lean = 0) {
  const n = Math.max(2, Math.min(9, Math.round(w / 13) + 1)); t = Math.floor(t / 3) * 3; // hand-made frames, held for three ticks
  for (let k = 0; k < cols.length; k++) {
    const sc = [1, 0.7, 0.4, 0.22][k] ?? 0.2, hw = (w / 2) * (k ? 1 - k * 0.13 : 1);
    g.beginPath(); g.moveTo(x - hw, y);
    for (let i = 0; i < n; i++) {
      const u = (i + 0.5) / n, cx = x - hw + u * hw * 2, half = hw / n, side = 1 - Math.abs(u - 0.5) * 1.1, ph = seed * 7.3 + i * 2.1;
      const th = h * sc * side * (0.72 + 0.28 * Math.sin(t * 0.21 + ph) + 0.16 * Math.sin(t * 0.37 + ph * 1.7));
      const sway = (Math.sin(t * 0.13 + ph) * 0.16 + Math.sin(t * 0.29 + ph) * 0.07) * h * sc + lean * sc;
      const base = y - h * sc * 0.12;
      g.quadraticCurveTo(cx - half * 1.05, y - th * 0.45, cx + sway, y - th);
      g.quadraticCurveTo(cx + half * 0.95 + sway * 0.3, y - th * 0.5, cx + half, i === n - 1 ? y : base);
    }
    g.quadraticCurveTo(x, y + h * 0.05 * sc, x - hw, y); g.closePath(); g.fillStyle = cols[k]; g.fill();
  }
}
const GLOW = new Map();
/** cached soft disc for additive light, also useful for fx */
export function glowSprite(color, px = 64) {
  const k = color + px; let c = GLOW.get(k); if (c) return c;
  c = makeCanvas(px, px); const q = c.getContext('2d'), r = px / 2, gr = q.createRadialGradient(r, r, 0, r, r, r);
  gr.addColorStop(0, rgba(mix(color, '#ffffff', 0.45), 1)); gr.addColorStop(0.22, rgba(color, 0.62)); gr.addColorStop(0.55, rgba(color, 0.2)); gr.addColorStop(1, rgba(color, 0));
  q.fillStyle = gr; q.fillRect(0, 0, px, px); if (GLOW.size > 160) GLOW.clear(); GLOW.set(k, c); return c;
}
/** light on the grid: a small flat disc that the pixel pass turns into a dithered halo. Inside garment() it is moved behind the figure */
export function glow(g, x, y, r, color, alpha = 1) {
  if (alpha <= 0.05 || r <= 0) return; const R = Math.min(r * 0.5, 22), a = g.globalAlpha;
  if (g._glows) { const q = g.getTransform(); g._glows.push([q.a * x + q.c * y + q.e, q.b * x + q.d * y + q.f, R * q.a, color, alpha * a]); return; }
  g.globalAlpha = Math.min(0.42, a * alpha * 0.55); g.fillStyle = color; g.beginPath(); g.arc(x, y, R, 0, TAU); g.fill(); g.globalAlpha = a;
}
/** lightning between two points. Change seed every 2-3 ticks. w is the core width */
export function bolt(g, x0, y0, x1, y1, seed, w = 2, color = '#9fd8ff', branches = 3) {
  const P = [[x0, y0], [x1, y1]]; let amp = Math.min(60, Math.sqrt((x1 - x0) ** 2 + (y1 - y0) ** 2) * 0.16), k = seed * 13.7;
  while (amp > 2.5 && P.length < 130) {
    for (let i = P.length - 1; i > 0; i--) {
      const a = P[i - 1], b = P[i], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1, o = (hash(k++) * 2 - 1) * amp;
      P.splice(i, 0, [(a[0] + b[0]) / 2 - (dy / l) * o, (a[1] + b[1]) / 2 + (dx / l) * o]);
    }
    amp *= 0.52;
  }
  const path = () => {
    g.beginPath(); P.forEach((p, i) => (i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1])));
    for (let b = 0; b < branches; b++) {
      const i = Math.floor(P.length * (0.15 + hash(seed + b * 5.1) * 0.7)), p = P[i]; let x = p[0], y = p[1]; g.moveTo(x, y);
      const dir = Math.atan2(y1 - y0, x1 - x0) + (hash(seed + b * 2.3) - 0.5) * 2.2, L = 14 + hash(seed + b) * 34;
      for (let q = 0; q < 4; q++) { const d = dir + (hash(seed + b * 7 + q) - 0.5) * 1.6; x += (Math.cos(d) * L) / 4; y += (Math.sin(d) * L) / 4; g.lineTo(x, y); }
    }
  };
  g.lineCap = 'butt'; g.lineJoin = 'miter'; path(); g.strokeStyle = color; g.lineWidth = Math.max(w, 1.5) + 2.6; g.stroke(); g.strokeStyle = '#fdf6e3'; g.lineWidth = Math.max(w, 1.5); g.stroke(); // white core, one coloured pixel each side
}
/** spinning tapered curl of wind, radius r */
export function swirl(g, x, y, r, t, color, turns = 1.5, dir = 1) {
  const n = 22, P = new Array(n);
  for (let i = 0; i < n; i++) { const u = i / (n - 1), a = dir * (u * turns * TAU + t * 0.16), k = r * (1 - u * 0.84); P[i] = [x + Math.cos(a) * k, y + Math.sin(a) * k * 0.94]; }
  ribbon(g, P, (u) => Math.max(1.4, Math.sin(Math.min(1, u * 1.15) * Math.PI) * r * 0.2), 0, color);
}

/** offscreen canvas in the browser; null in node, so modules can still be imported by tests */
export function makeCanvas(w, h) {
  w = Math.max(1, Math.ceil(w)); h = Math.max(1, Math.ceil(h));
  if (typeof document !== 'undefined') { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; }
  if (typeof OffscreenCanvas !== 'undefined') return new OffscreenCanvas(w, h);
  return null;
}
