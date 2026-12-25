// Direct manipulation: the same numbers as the dock, but grabbed on the stage around the fighter who will use them.
// Drawn into its own low-resolution layer, so the instruments sit in the picture like everything else.
import { h, clamp, say } from './dom.js';
import { fit, line, sprite, arcDots } from './pix.js';
import { angleFrom, valueText, powerText } from './params.js';

const RAD = Math.PI / 180, INK = '#14110e', PAPER = '#f4efe2';
/** hint(): the hand has never been used on the stage, so its label says what it is for. used(): now it has */
export function createHandles(stage, renderer, inks, { hint = () => false, used = () => {} } = {}) {
  const art = h('canvas', { class: 'mv-hart', 'aria-hidden': 'true' }), labels = h('div', { class: 'mv-hlabels', 'aria-hidden': 'true' }), layer = h('div', { class: 'mv-handles' }, art, labels);
  let cur = null, list = [], drag = null, dots = [], W = 0, H = 0, R0 = 42, R1 = 114;
  const ro = new ResizeObserver(() => { W = layer.clientWidth; H = layer.clientHeight; const z = clamp(H / 330, 0.6, 1); R0 = 42 * z; R1 = 114 * z; }); // a smaller stage gets a smaller dial
  const local = (e) => { const r = layer.getBoundingClientRect(); return [e.clientX - r.left, e.clientY - r.top]; };
  const pt = (p) => (Array.isArray(p) ? p : [p.x, p.y]), scr = (x, y) => pt(renderer.worldToScreen(x, y)), wld = (x, y) => pt(renderer.screenToWorld(x, y));
  const centre = () => scr(cur.f.x, cur.f.y - 50);

  function aimTool(q) {
    const min = q.min ?? -180, max = q.max ?? 180, face = cur.face, pid = q.id + 'r', lo = q.powMin ?? 0, txt = h('span', { class: 'mv-hlabel' }); labels.append(txt);
    const rad = () => (q.pow ? R0 + (cur.get(pid) / 100) * (R1 - R0) : R1 - 22), foe = () => Math.atan2(-(cur.o.y - cur.f.y), (cur.o.x - cur.f.x) * face) / RAD;
    const knob = () => { const [cx, cy] = centre(), a = cur.get(q.id) * RAD, r = rad(); return [cx + Math.cos(a) * r * face, cy - Math.sin(a) * r]; };
    return { kind: 'aim', q, knob,
      move(px, py, free) {
        const [cx, cy] = centre(), t = foe(); let a = angleFrom(q, px - cx, py - cy, face);
        if (!free) for (const s of [t, 0, 45, 90, 135, 180]) if (Math.abs(a - s) <= 3 && s >= min && s <= max) { a = Math.round(s); break; }
        cur.set(q.id, a); if (q.pow) cur.set(pid, Math.round(clamp(((Math.hypot(px - cx, py - cy) - R0) / (R1 - R0)) * 100, lo, 100)));
      },
      draw(g, k, col) {
        const [cx, cy] = centre().map((v) => v / k), [x, y] = knob().map((v) => v / k), a = cur.get(q.id) * RAD, sx = cx + (Math.cos(a) * 20 * face) / k, sy = cy - (Math.sin(a) * 20) / k;
        arcDots(g, cx, cy + 1, R1 / k, min, max, face, INK, 5); arcDots(g, cx, cy, R1 / k, min, max, face, col, 5);
        line(g, sx, sy, x, y, INK, 4); line(g, sx, sy, x, y, PAPER, 2);
        const t = foe(); if (t >= min && t <= max) sprite(g, 'gem', cx + (Math.cos(t * RAD) * R1 * face) / k, cy - (Math.sin(t * RAD) * R1) / k, col, INK);
        sprite(g, 'knob', x, y, PAPER, INK);
        const [tx, ty] = knob(), left = tx < centre()[0] - 6; return { txt, text: hint() && lead(q) ? 'Drag to aim' : valueText(q, cur.get(q.id)) + (q.pow ? `, ${powerText(q, cur.get(pid))}` : ''), x: tx + (left ? -20 : 20), y: ty - 26, al: left ? -1 : 0 };
      } };
  }
  /** a place on the floor. up: the setting for its height, if it has one; then the grip hangs at that height and both follow the hand */
  function spotTool(q, up) {
    const face = cur.face, txt = h('span', { class: 'mv-hlabel' }); labels.append(txt); const y0 = () => (cur.f.ground ? cur.f.y : 0), at = (v, high = 0) => scr(cur.f.x + v * face, y0() - high);
    const knob = () => { const v = cur.get(q.id); if (up) return at(v, cur.get(up.id)); const [x, y] = at(v); return [x, Math.min(y + 20, H - 18)]; };
    return { kind: 'spot', q, knob,
      move(px, py) {
        const w = wld(px, py), v = (w[0] - cur.f.x) * face; cur.set(q.id, clamp(q.max - q.min > 60 ? Math.round(v / 5) * 5 : Math.round(v), q.min, q.max));
        if (up) cur.set(up.id, clamp(Math.round((y0() - w[1]) / 2) * 2, up.min, up.max));
      },
      draw(g, k, col) {
        const [ax, ay] = at(q.min).map((v) => v / k), bx = at(q.max)[0] / k, [x, y] = at(cur.get(q.id)).map((v) => v / k), [kx, ky] = knob().map((v) => v / k), a = Math.min(ax, bx), b = Math.max(ax, bx), Y = Math.round(ay) + 1;
        g.fillStyle = INK; g.fillRect(Math.round(a), Y, Math.round(b - a), 3); g.fillStyle = col; for (let n = Math.round(a) + 1; n < b - 1; n += 4) g.fillRect(n, Y + 1, 2, 1);
        for (const e of [a, b]) { g.fillStyle = INK; g.fillRect(Math.round(e) - 1, Y - 3, 3, 7); g.fillStyle = col; g.fillRect(Math.round(e), Y - 2, 1, 5); }
        if (up) {
          const [lo, hi] = [at(cur.get(q.id), up.min), at(cur.get(q.id), up.max)].map((v) => v[1] / k); for (let n = Math.round(hi); n < lo; n += 5) { g.fillStyle = INK; g.fillRect(Math.round(x) - 1, n - 1, 3, 4); g.fillStyle = col; g.fillRect(Math.round(x), n, 1, 2); }
          line(g, x, ky, x, y + 1, INK, 4); line(g, x, ky, x, y + 1, PAPER, 2); sprite(g, 'knob', kx, ky, PAPER, INK);
          const [tx, ty] = knob(); return { txt, text: hint() && lead(q) ? 'Drag to place' : `${valueText(q, cur.get(q.id))}, ${valueText(up, cur.get(up.id))}`, x: tx + 18, y: ty - 30, al: 0 };
        }
        line(g, x, y - 12, x, y + 1, INK, 3); line(g, x, y - 11, x, y + 1, PAPER, 1); sprite(g, 'pinhead', x, y - 14, PAPER, INK); sprite(g, 'grip', kx, ky, PAPER, INK);
        const [tx, ty] = at(cur.get(q.id)); return { txt, text: hint() && lead(q) ? 'Drag to place' : valueText(q, cur.get(q.id)), x: tx, y: ty - 17 * k - 24, al: -0.5 };
      } };
  }
  const lead = (q) => primary()?.q === q;
  const primary = () => list.find((t) => t.kind === 'aim') || list[0];
  // Pressing anywhere on the stage grabs the main instrument; a second one is grabbed near its own knob.
  layer.addEventListener('pointerdown', (e) => {
    if (e.button || !list.length) return; e.preventDefault(); const [px, py] = local(e);
    drag = list.map((t) => { const [x, y] = t.knob(); return [Math.hypot(px - x, py - y), t]; }).filter((q) => q[0] < 30).sort((a, b) => a[0] - b[0]).map((q) => q[1])[0] || primary();
    layer.setPointerCapture(e.pointerId); layer.classList.add('dragging'); drag.move(px, py, e.shiftKey); drag.went = 0;
  });
  layer.addEventListener('pointermove', (e) => { if (drag) { const [px, py] = local(e); drag.move(px, py, e.shiftKey); if (++drag.went > 6 && hint()) used(); } });
  for (const n of ['pointerup', 'pointercancel']) layer.addEventListener(n, () => { drag = null; layer.classList.remove('dragging'); });
  layer.addEventListener('wheel', (e) => { const t = primary(); if (!t) return; e.preventDefault(); const q = t.q, d = ((e.deltaY || e.deltaX) < 0 ? 1 : -1) * (e.shiftKey ? 5 : 1) * (t.kind === 'spot' ? 5 : 1); cur.set(q.id, clamp(cur.get(q.id) + d, q.min ?? -180, q.max ?? 180)); }, { passive: false });
  stage.append(layer); ro.observe(layer);

  return {
    el: layer,
    /** c: {f, o, face, move, up (the setting for the height of its place, or null), get, set, side} or null to put everything away */
    show(c) {
      const same = drag && cur && c && cur.f.i === c.f.i && cur.move === c.move; cur = c; if (same) return; // a redraw of the dock must not drop the hand
      labels.replaceChildren(); list = []; drag = null; layer.classList.remove('live', 'dragging'); if (!c) return;
      for (const q of c.move.params) { const t = q.type === 'aim' ? aimTool(q) : q.type === 'slider' && q.spot ? spotTool(q, c.up) : null; if (t) list.push(t); }
      layer.classList.toggle('live', list.length > 0);
    },
    /** dots where each body will travel, one every few steps */
    paths(fc, hide) {
      dots = []; if (!fc) return;
      for (const i of [0, 1]) {
        if (hide === i) continue; let far = 1e9, last = null; const mine = [];
        for (let n = 0; n <= fc.open; n++) { const f = fc.frames[n] && fc.frames[n].f[i]; if (!f) continue; const p = [f.x, f.y - 50]; far = last ? Math.abs(p[0] - last[0]) + Math.abs(p[1] - last[1]) : 1e9; if (far >= 13) { mine.push([p[0], p[1], i]); last = p; } }
        if (mine.length > 2) dots.push(...mine);
      }
    },
    /** call every frame: the camera may still be settling. k = screen pixels per cell */
    sync(k) {
      if (!W || !H) { W = layer.clientWidth; H = layer.clientHeight; } const g = fit(art, Math.ceil(W / k), Math.ceil(H / k)); art.style.width = art.width * k + 'px'; art.style.height = art.height * k + 'px';
      for (const [x, y, i] of dots) { const p = scr(x, y), X = Math.round(p[0] / k), Y = Math.round(p[1] / k); g.fillStyle = INK; g.fillRect(X - 1, Y - 1, 3, 3); g.fillStyle = inks[i].accent; g.fillRect(X - 1, Y - 1, 2, 2); }
      const put = []; if (cur) for (const t of list) put.push(t.draw(g, k, inks[cur.f.i].accent));
      put.forEach((q, n) => { // labels never sit on each other: the later one steps down
        const w = q.text.length * 8 + 14; q.x = Math.round(clamp(q.x + q.al * w, 4, W - w - 4)); q.y = Math.round(clamp(q.y, 4, H - 28)); q.w = w;
        for (const o of put.slice(0, n)) if (Math.abs(q.y - o.y) < 25 && q.x < o.x + o.w + 3 && o.x < q.x + w + 3) q.y = o.y + 26;
        q.txt.style.transform = `translate(${q.x}px, ${q.y}px)`; say(q.txt, q.text);
      });
    },
    clear() { this.show(null); dots = []; fit(art, art.width || 1, art.height || 1); },
    destroy() { ro.disconnect(); },
  };
}
