// Two-fighter framing on the pixel grid. The camera moves smoothly inside but only ever shows whole art pixels, and it zooms by
// redrawing the world at one of a few fixed sizes (ARTS), with hysteresis so that it does not flicker between two of them.
// A blow shoves it: kick() moves it along the blow, a stiff spring brings it back a little too far and settles. On the heaviest
// beats close() asks for one size nearer; it is given only while both fighters fit and the backdrop for that size is painted.
// Buffer numbers are art pixels; the outside world (insets, toScreen, toWorld) speaks CSS pixels relative to the canvas.
import { noise } from './draw.js';
import { ARTS } from './pixel.js';
export const HALF = 640, PAD = 60;
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
const AX = [['kx', 'vx'], ['ky', 'vy']];
const pt = (x, y) => { const p = [x, y]; p.x = x; p.y = y; return p; };

export function createCamera() {
  const c = {
    x: 0, y: 0, K: ARTS[0], W: 640, H: 360, css: 2, arts: ARTS, tx: 0, ty: 0, ox: 320, oy: 282, sx: 0, sy: 0, kx: 0, ky: 0, vx: 0, vy: 0, base: ARTS[0], tight: 0, near: null, was: null, wait: 0, calm: 0, mode: 'live', snapped: false,
    /** set by the renderer: is the backdrop for this zoom step painted? If not, stay a few frames longer */
    ready() { return true; },
    insets: { top: 0, right: 0, bottom: 0, left: 0 },
    /** free area in art px: { l, r, t, b }. Where there is hardly any height left, the floor stays in view and the messages at the top lie over the sky */
    free() { const i = c.insets, k = 1 / c.css, b = Math.max(80, c.H - i.bottom * k); return { l: i.left * k, r: Math.max(i.left * k + 80, c.W - i.right * k), t: Math.max(0, Math.min(i.top * k, b - 80)), b }; },
    /** row of the floor line when the camera is at rest: just above whatever covers the bottom. Moves smoothly with the inset */
    floor() { const a = c.free(); return Math.round(Math.min(c.H * 0.79, a.b - 13)); },
    /** pts: [{ x, y, w, h, k }] world boxes to keep in view (k 0..1: how much it matters). mode 'live' | 'plan' */
    aim(pts, mode, focus) {
      const a = c.free(), aw = a.r - a.l, fl = c.floor() - a.t; let l = 1e9, r = -1e9, t = 1e9;
      for (const p of pts) if (p.k >= 1) { l = Math.min(l, p.x - p.w / 2); r = Math.max(r, p.x + p.w / 2); t = Math.min(t, p.y - p.h / 2); }
      const L0 = l, R0 = r; for (const p of pts) if (p.k < 1) { l = Math.min(l, L0 + (p.x - p.w / 2 - L0) * p.k); r = Math.max(r, R0 + (p.x + p.w / 2 - R0) * p.k); t = Math.min(t, Math.max(t + (p.y - p.h / 2 - t) * p.k, -480)); }
      l = Math.max(l, -HALF - 20); r = Math.min(r, HALF + 20); const need = r - l + 100, up = -t + 24, fits = (K, m) => need * K <= aw * m && up * K <= fl * 1.12 * m;
      let i = c.arts.indexOf(c.base); if (i < 0) i = 0; const min = mode === 'plan' ? c.calm : 0, want = c.arts.findIndex((K, n) => n >= min && fits(K, 1)), w = want < 0 ? c.arts.length - 1 : want, turn = mode !== c.mode; c.mode = mode;
      if (!c.snapped || turn) i = w; else if (w > i) { i = w; c.wait = 0; } else if (i > min && fits(c.arts[i - 1], 0.86)) { if (++c.wait > (mode === 'plan' ? 170 : 40)) { i--; c.wait = 0; } } else c.wait = 0; // out at once, in only after it has clearly fitted for a while
      if (focus && focus.z) i = 0; const K = c.arts[i]; if (K !== c.base && (!c.snapped || c.ready(K))) { c.base = K; c.snap = 1; if (!c.was) c.K = K; }
      const q = c.near && !c.near.spent && c.snapped && mode !== 'plan' ? (i > 0 ? c.arts[i - 1] : c.tight) : 0; if (c.was && c.was.K === q) return; // held quite still for as long as it lasts
      if (c.was) { c.x = c.was.x; c.y = c.was.y; c.was = null; c.K = c.base; if (c.near) c.near.spent = 1; }
      else if (q > c.base && (R0 - L0 + 44) * q <= aw && (up - 10) * q <= fl * 1.12 && c.ready(q)) { c.was = { x: c.x, y: c.y, K: q }; c.tx = c.x = clamp(c.near.x - ((c.near.x - c.x) * c.base) / q, R0 + 14 - aw / 2 / q, L0 - 14 + aw / 2 / q); c.ty = c.y; c.K = q; return; } // the blow stays where it is on the screen
      let x = focus && focus.x !== undefined ? focus.x : (l + r) / 2; const rise = Math.max(0, up - fl / K);
      if (mode === 'plan' && c.snapped && !c.snap && !focus) { const v = c.view(); if (l - 34 > v.l && r + 34 < v.r && Math.abs(rise - c.ty) < 40) return; } // steady while people think: a forecast loops, so the frame may only widen for it
      c.tx = x; c.ty = rise;
    },
    update(dt) {
      const k = c.snapped && !c.snap ? 1 - Math.exp(-dt * 6.5) : 1; c.snapped = true; c.snap = 0; c.x += (c.tx - c.x) * k; c.y += (c.ty - c.y) * k; spring(dt); { const { tr, T, amt, ax, ay } = c.rattle, q = tr * tr * amt; c.sx = Math.round(8 * q * ax * noise(T * 0.4, 1) + c.kx * amt * c.K); c.sy = Math.round(8 * q * ay * noise(T * 0.4, 50) + c.ky * amt * c.K); }
      const a = c.free(), mx = (a.l + a.r) / 2, lo = -HALF - PAD + mx / c.K, hi = HALF + PAD - (c.W - mx) / c.K; c.x = lo > hi ? (lo + hi) / 2 : clamp(c.x, lo, hi);
      c.ox = Math.round(mx - c.x * c.K) + c.sx; c.oy = c.floor() + Math.round(c.y * c.K) + c.sy;
    },
    rattle: { tr: 0, T: 0, amt: 1, ax: 1, ay: 0.75 },
    /** trauma model: what you see is the square of trauma, in whole art pixels, mostly along (ax, ay). Shown by the next update() */
    shake(trauma, T, amount, ax = 1, ay = 0.75) { const q = c.rattle; q.tr = trauma; q.T = T; q.amt = amount; q.ax = ax; q.ay = ay; },
    /** shove the picture by (dx, dy) world units, at most 16 at a time */
    kick(dx, dy) { c.kx = clamp(c.kx + dx, -16, 16); c.ky = clamp(c.ky + dy, -16, 16); },
    /** one step nearer, held on world column x until close(null) */
    close(x) { c.near = x === null ? null : c.near || { x }; },
    view() { return { l: -c.ox / c.K, r: (c.W - c.ox) / c.K, t: -c.oy / c.K, b: (c.H - c.oy) / c.K }; },
    toScreen(x, y) { return pt((x * c.K + c.ox) * c.css, (y * c.K + c.oy) * c.css); },
    toWorld(px, py) { return pt((px / c.css - c.ox) / c.K, (py / c.css - c.oy) / c.K); },
    /** W, H: buffer size in art px; css: CSS px per art px */
    resize(W, H, css) {
      const same = c.W === W && c.css === css; c.W = W; c.H = H; c.css = css; c.snapped = c.snapped && same;
      // a fighter stands about 26 % of the window high in play, and about three quarters of that while planning, when the panel takes room
      const lim = Math.min(0.26 * H, 0.15 * W) / 92, near = (q) => ARTS.reduce((b, K, i) => (Math.abs(Math.log(K / q)) < Math.abs(Math.log(ARTS[b] / q)) ? i : b), 0), a = near(lim), far = Math.round((W / 1340) * 100) / 100;
      c.arts = far < 0.47 ? [...ARTS.slice(a), far] : ARTS.slice(a); c.calm = near(lim * 0.74) - a; c.tight = a > 0 ? ARTS[a - 1] : 0; c.was = null; if (!c.arts.includes(c.base) || c.K !== c.base) { c.K = c.base = c.arts.includes(c.base) ? c.base : c.arts[0]; c.snapped = false; } // a narrow window needs one step more to show the whole stage
    },
    reset() { c.snapped = false; c.kx = c.ky = c.vx = c.vy = c.sx = c.sy = 0; c.wait = 0; c.near = c.was = null; c.K = c.base; },
  };
  /** stiff and a little underdamped: gone in a quarter of a second, with one small swing the other way */
  function spring(dt) { for (let n = Math.ceil(Math.min(dt, 0.1) / 0.004), h = n ? Math.min(dt, 0.1) / n : 0; n > 0; n--) for (const [p, v] of AX) { c[v] += (-1150 * c[p] - 29 * c[v]) * h; c[p] += c[v] * h; } }
  return c;
}
