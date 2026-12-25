// Two-fighter framing on the pixel grid. The camera moves smoothly inside but only ever shows whole art pixels, and it zooms by
// redrawing the world at one of a few fixed sizes (ARTS), with hysteresis so that it does not flicker between two of them.
// Buffer numbers are art pixels; the outside world (insets, toScreen, toWorld) speaks CSS pixels relative to the canvas.
import { noise } from './draw.js';
import { ARTS } from './pixel.js';
export const HALF = 640, PAD = 60;
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
const pt = (x, y) => { const p = [x, y]; p.x = x; p.y = y; return p; };

export function createCamera() {
  const c = {
    x: 0, y: 0, K: ARTS[0], W: 640, H: 360, css: 2, arts: ARTS, tx: 0, ty: 0, ox: 320, oy: 282, sx: 0, sy: 0, kx: 0, ky: 0, wait: 0, lock: 0, snapped: false, insets: { top: 0, right: 0, bottom: 0, left: 0 },
    /** free area in art px: { l, r, t, b } */
    free() { const i = c.insets, k = 1 / c.css; return { l: i.left * k, r: Math.max(i.left * k + 80, c.W - i.right * k), t: i.top * k, b: Math.max(i.top * k + 80, c.H - i.bottom * k) }; },
    /** row of the floor line when the camera is at rest */
    floor() { const a = c.free(); return Math.round(a.b - Math.max(26, (a.b - a.t) * (c.insets.bottom > 60 * c.css ? 0.1 : 0.215))); },
    /** pts: [{ x, y, w, h, k }] world boxes to keep in view (k 0..1: how much it matters). mode 'live' | 'plan' */
    aim(pts, mode, focus) {
      const a = c.free(), aw = a.r - a.l, fl = c.floor() - a.t; let l = 1e9, r = -1e9, t = 1e9;
      for (const p of pts) if (p.k >= 1) { l = Math.min(l, p.x - p.w / 2); r = Math.max(r, p.x + p.w / 2); t = Math.min(t, p.y - p.h / 2); }
      const L0 = l, R0 = r; for (const p of pts) if (p.k < 1) { l = Math.min(l, L0 + (p.x - p.w / 2 - L0) * p.k); r = Math.max(r, R0 + (p.x + p.w / 2 - R0) * p.k); t = Math.min(t, Math.max(t + (p.y - p.h / 2 - t) * p.k, -480)); }
      l = Math.max(l, -HALF - 20); r = Math.min(r, HALF + 20); const need = r - l + 130, up = -t + 24, fits = (K, m) => need * K <= aw * m && up * K <= fl * 1.12 * m;
      let i = c.arts.indexOf(c.K); if (i < 0) i = 0; const want = c.arts.findIndex((K) => fits(K, 1)), w = want < 0 ? c.arts.length - 1 : want;
      if (!c.snapped) i = w; else if (w > i) { i = w; c.wait = 0; } else if (i > 0 && fits(c.arts[i - 1], 0.86)) { if (++c.wait > (mode === 'plan' ? 20 : 45)) { i--; c.wait = 0; } } else c.wait = 0; // out at once, in only after it has clearly fitted for a while
      if (focus && focus.z) i = 0; const K = c.arts[i]; if (K !== c.K) { c.K = K; c.snap = 1; }
      let x = focus && focus.x !== undefined ? focus.x : (l + r) / 2; const rise = Math.max(0, up - fl / K);
      if (mode === 'plan' && c.snapped && !c.snap && !focus) { const v = c.view(); if (l - 34 > v.l && r + 34 < v.r && Math.abs(rise - c.ty) < 40) return; } // steady while people think
      c.tx = x; c.ty = rise;
    },
    update(dt) {
      const k = c.snapped && !c.snap ? 1 - Math.exp(-dt * 6.5) : 1; c.snapped = true; c.snap = 0; c.x += (c.tx - c.x) * k; c.y += (c.ty - c.y) * k; c.kx *= Math.exp(-dt * 16); c.ky *= Math.exp(-dt * 16);
      const a = c.free(), mx = (a.l + a.r) / 2, lo = -HALF - PAD + mx / c.K, hi = HALF + PAD - (c.W - mx) / c.K; c.x = lo > hi ? (lo + hi) / 2 : clamp(c.x, lo, hi);
      c.ox = Math.round(mx - c.x * c.K) + c.sx; c.oy = c.floor() + Math.round(c.y * c.K) + c.sy;
    },
    /** trauma model: what you see is the square of trauma, in whole art pixels */
    shake(trauma, T, amount) { const k = trauma * trauma * amount; c.sx = Math.round(8 * k * noise(T * 0.4, 1) + c.kx * amount * c.K); c.sy = Math.round(6 * k * noise(T * 0.4, 50) + c.ky * amount * c.K); },
    view() { return { l: -c.ox / c.K, r: (c.W - c.ox) / c.K, t: -c.oy / c.K, b: (c.H - c.oy) / c.K }; },
    toScreen(x, y) { return pt((x * c.K + c.ox) * c.css, (y * c.K + c.oy) * c.css); },
    toWorld(px, py) { return pt((px / c.css - c.ox) / c.K, (py / c.css - c.oy) / c.K); },
    /** W, H: buffer size in art px; css: CSS px per art px */
    resize(W, H, css) { const same = c.W === W && c.css === css; c.W = W; c.H = H; c.css = css; const last = ARTS[ARTS.length - 1]; c.arts = W / last < 1240 ? [...ARTS, Math.round((W / 1340) * 100) / 100] : ARTS; /* a narrow window needs one step more to show the whole stage */ if (!c.arts.includes(c.K)) c.K = c.arts[0]; c.snapped = c.snapped && same; },
    reset() { c.snapped = false; c.kx = c.ky = c.sx = c.sy = 0; c.wait = 0; },
  };
  return c;
}
