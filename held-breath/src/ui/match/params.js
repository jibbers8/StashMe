// The small instruments beside the dock. Each one also has a twin on the stage (handles.js); both edit the same numbers.
import { h, clamp, say } from './dom.js';
import { fit, line, sprite, arcDots, dither } from './pix.js';
import { isExact } from './words.js';

const RAD = Math.PI / 180;
/** press and hold to repeat, for + and - buttons */
export function holdable(btn, fn) {
  let t = 0; const stop = () => { clearTimeout(t); t = 0; };
  btn.addEventListener('pointerdown', (e) => { if (e.button) return; e.preventDefault(); fn(); const again = (ms) => { t = setTimeout(() => { fn(); again(45); }, ms); }; again(340); });
  for (const n of ['pointerup', 'pointerleave', 'pointercancel']) btn.addEventListener(n, stop);
  btn.addEventListener('click', (e) => { if (e.detail === 0) fn(); }); // keyboard activation only
  return btn;
}
export function dragOn(el, fn, done) {
  let on = 0;
  el.addEventListener('pointerdown', (e) => { if (e.button || e.target.closest('button')) return; e.preventDefault(); on = 1; try { el.setPointerCapture(e.pointerId); } catch { /* synthetic pointers */ } el.focus({ preventScroll: true }); fn(e, 1); });
  el.addEventListener('pointermove', (e) => { if (on) fn(e, 0); });
  const up = () => { if (on) { on = 0; if (done) done(); } };
  el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up);
}
const wheel = (el, fn) => el.addEventListener('wheel', (e) => { e.preventDefault(); fn((e.deltaY || e.deltaX) < 0 ? 1 : -1, e.shiftKey ? 5 : 1); }, { passive: false });
const stepper = (label, less, more) => {
  const val = h('span', { class: 'mv-val' });
  return { val, el: h('div', { class: 'mv-step' }, holdable(h('button', { type: 'button', class: 'mv-pm', 'aria-label': 'Less ' + label, text: '\u2212', tabindex: -1 }), less), val, holdable(h('button', { type: 'button', class: 'mv-pm', 'aria-label': 'More ' + label, text: '+', tabindex: -1 }), more)) };
};

const three = (q, v, ...w) => w[Math.min(2, Math.floor(((v - (q.min ?? 0)) / ((q.max ?? 100) - (q.min ?? 0) || 1)) * 3))];
const HEAD = [[8, 'straight'], [30, 'slightly'], [62, 'forward and'], [118, ''], [165, 'back and'], [181, 'back']];
/** a direction in words, seen from the fighter: "slightly up", "back and down" */
function heading(a) {
  const k = HEAD.findIndex((q) => Math.abs(a) <= q[0]); if (k === 0 || k === 5) return HEAD[k][1]; return (HEAD[k][1] + (a > 0 ? ' up' : ' down')).trim();
}
export const powerText = (q, v) => (isExact() ? v + '%' : three({ min: q.powMin ?? 0, max: 100 }, v, 'weak', 'medium', 'strong'));
/** a setting's value in words; the numbers only when the player asked for them */
export function valueText(q, v) {
  const n = q.name || '';
  if (isExact()) return q.type === 'aim' ? v + '\u00b0' : q.timing ? 'tick ' + v : q.unit === 't' ? v + ' ticks' : q.unit === 'px' && q.min < 0 ? (v === 0 ? 'on the spot' : `${Math.abs(v)} ${v < 0 ? 'back' : 'forward'}`) : String(v) + (q.unit && q.unit !== 'px' ? ' ' + q.unit : '');
  if (q.type === 'aim') return heading(v);
  if (q.timing || q.unit === 't') return /read|tick|moment/i.test(n) ? three(q, v, 'early', 'midway', 'late') : three(q, v, 'short', 'medium', 'long');
  if (q.unit === 'px') {
    if (/height/i.test(n)) return three(q, v, 'low', 'medium', 'high'); if (/width|gap|circle|out/i.test(n) && !(q.min < 0)) return three(q, v, 'small', 'medium', 'wide');
    const a = Math.abs(v); return a < 20 ? 'on the spot' : (a < 100 ? 'close' : a < 220 ? 'further' : 'far') + (q.min < 0 && v < 0 ? ', behind' : '');
  }
  return String(v) + (q.unit ? ' ' + q.unit : '');
}
export const stepOf = (q) => (q.unit === 'px' ? 5 : 1);
/** nearest angle inside the move's arc for a pointer offset (screen axes) */
export function angleFrom(q, dx, dy, face) {
  const a = Math.atan2(-dy, dx * face) / RAD, min = q.min ?? -180, max = q.max ?? 180; let best = min, bd = 1e9;
  for (const c of [a, a + 360, a - 360]) { const v = clamp(c, min, max), d = Math.abs(v - c); if (d < bd) { bd = d; best = v; } }
  return Math.round(best);
}

/** ctx: {get(id), set(id, value), face} */
export function widget(q, ctx) {
  if (q.type === 'aim') return aimWidget(q, ctx);
  if (q.type === 'slider') return sliderWidget(q, ctx);
  if (q.type === 'pad') return padWidget({ label: q.name, get: () => [ctx.get(q.id + 'x'), ctx.get(q.id + 'y')], set: (x, y) => { ctx.set(q.id + 'x', x); ctx.set(q.id + 'y', y); } });
  return choiceWidget(q, ctx);
}

const DIAL = 41, MID = 20; // cells; shown at two screen pixels each
const inksOf = (el) => { const c = getComputedStyle(el); return [c.getPropertyValue('--on').trim() || '#fff', c.getPropertyValue('--shade').trim() || '#000']; };
function aimWidget(q, ctx) {
  const pid = q.id + 'r', min = q.min ?? -180, max = q.max ?? 180, lo = q.powMin ?? 0, R = 18;
  const dial = h('canvas', { width: DIAL, height: DIAL, class: 'mv-dial', tabindex: 0, role: 'slider', 'aria-label': `${q.name || 'Direction'}${q.pow ? ' and power' : ''}`, 'aria-valuemin': min, 'aria-valuemax': max });
  const nudge = (d, k = 1) => ctx.set(q.id, clamp(ctx.get(q.id) + d * k, min, max)), push = (d, k = 5) => q.pow && ctx.set(pid, clamp(ctx.get(pid) + d * k, lo, 100));
  dragOn(dial, (e) => {
    const r = dial.getBoundingClientRect(), k = DIAL / r.width, dx = (e.clientX - r.left - r.width / 2) * k, dy = (e.clientY - r.top - r.height / 2) * k;
    ctx.set(q.id, angleFrom(q, dx, dy, ctx.face)); if (q.pow) ctx.set(pid, Math.round(clamp(((Math.hypot(dx, dy) - 5) / (R - 6)) * 100, lo, 100)));
  });
  wheel(dial, (d, k) => nudge(d, k));
  dial.addEventListener('keydown', (e) => {
    const k = e.shiftKey ? 10 : 1, turn = { ArrowLeft: ctx.face, ArrowRight: -ctx.face }[e.key], p = { ArrowUp: 1, ArrowDown: -1 }[e.key];
    if (turn) nudge(turn, k); else if (p) (q.pow ? push(p) : nudge(p, k)); else return;
    e.preventDefault(); e.stopPropagation();
  });
  const A = stepper('angle', () => nudge(-1), () => nudge(1)), W = q.pow ? stepper('power', () => push(-1), () => push(1)) : null;
  const el = h('div', { class: 'mv-param mv-aim' }, dial, h('div', { class: 'mv-prow' }, h('span', { class: 'mv-plabel', text: q.name || 'Direction' }), A.el), W && h('div', { class: 'mv-prow' }, h('span', { class: 'mv-plabel', text: 'Power' }), W.el));
  return { el, sync() {
    const a = ctx.get(q.id), r = q.pow ? 5 + (ctx.get(pid) / 100) * (R - 6) : R - 4, t = a * RAD, [on, off] = inksOf(dial), g = fit(dial, DIAL, DIAL);
    arcDots(g, MID, MID, R, min, max, ctx.face, on, 9); line(g, MID, MID, MID + Math.cos(t) * r * ctx.face, MID - Math.sin(t) * r, on, 2);
    g.fillStyle = on; g.fillRect(MID - 2, MID - 2, 4, 4); sprite(g, 'gem', MID + Math.cos(t) * r * ctx.face, MID - Math.sin(t) * r, on, off);
    dial.setAttribute('aria-valuenow', a); say(A.val, valueText(q, a)); if (W) say(W.val, powerText(q, ctx.get(pid)));
  } };
}

function sliderWidget(q, ctx) {
  const inc = stepOf(q), fill = h('i'), knob = h('b'), zero = q.min < 0 && q.max > 0 ? h('u', { style: { left: (-q.min / (q.max - q.min)) * 100 + '%' } }) : null;
  const track = h('div', { class: 'mv-track', tabindex: 0, role: 'slider', 'aria-label': q.name, 'aria-valuemin': q.min, 'aria-valuemax': q.max }, h('span', { class: 'mv-rail' }, fill, zero, knob));
  const put = (v) => ctx.set(q.id, clamp(Math.round(v), q.min, q.max)), nudge = (d, k = 1) => put(ctx.get(q.id) + d * k);
  dragOn(track, (e) => { const r = track.firstChild.getBoundingClientRect(); put(q.min + ((e.clientX - r.left) / r.width) * (q.max - q.min)); });
  wheel(track, (d, k) => nudge(d, inc * k));
  track.addEventListener('keydown', (e) => {
    const d = { ArrowLeft: -1, ArrowDown: -1, ArrowRight: 1, ArrowUp: 1 }[e.key]; if (!d) return;
    nudge(d, e.shiftKey ? inc * 5 : inc === 5 ? 5 : 1); e.preventDefault(); e.stopPropagation();
  });
  const S = stepper(q.name, () => nudge(-1), () => nudge(1)), note = h('div', { class: 'mv-note', hidden: true });
  const el = h('div', { class: 'mv-param mv-prow mv-slide' + (q.timing ? ' timing' : '') }, h('span', { class: 'mv-plabel', text: q.name }), track, S.el, note);
  return { el, note, sync() {
    const v = ctx.get(q.id), k = ((v - q.min) / (q.max - q.min || 1)) * 100, z = zero ? (-q.min / (q.max - q.min)) * 100 : 0;
    knob.style.left = k + '%'; fill.style.left = Math.min(k, z) + '%'; fill.style.width = Math.abs(k - z) + '%';
    say(S.val, valueText(q, v)); track.setAttribute('aria-valuenow', v); track.setAttribute('aria-valuetext', valueText(q, v));
  } };
}

function choiceWidget(q, ctx) {
  const opts = q.opts || ['Off', 'On'];
  const btns = opts.map((t, k) => h('button', { type: 'button', class: 'mv-opt', role: 'radio', onclick: () => ctx.set(q.id, k) }, String(t)));
  const el = h('div', { class: 'mv-param mv-prow mv-choice' + (opts.length > 2 ? ' many' : ''), role: 'radiogroup', 'aria-label': q.name }, h('span', { class: 'mv-plabel', text: q.name }), h('div', { class: 'mv-opts' }, btns));
  return { el, sync() { btns.forEach((b, k) => { b.classList.toggle('on', ctx.get(q.id) === k); b.setAttribute('aria-checked', ctx.get(q.id) === k); }); } };
}

/** the Sway pad, and any `pad` parameter: a square you push a stone around in. World axes, not facing-relative */
export function padWidget({ label, get, set, hint, big }) {
  const pad = h('canvas', { width: DIAL, height: DIAL, class: 'mv-pad', tabindex: 0, role: 'application', 'aria-label': `${label || 'Sway'}: arrow keys move, Home centres` });
  const put = (x, y) => set(clamp(Math.round(x), -100, 100), clamp(Math.round(y), -100, 100));
  dragOn(pad, (e) => { const r = pad.getBoundingClientRect(), k = DIAL / r.width; let x = (((e.clientX - r.left - r.width / 2) * k) / 15) * 100, y = (((e.clientY - r.top - r.height / 2) * k) / 15) * 100; if (Math.abs(x) < 9 && Math.abs(y) < 9) x = y = 0; put(x, y); });
  pad.addEventListener('keydown', (e) => {
    const d = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key], k = e.shiftKey ? 5 : 25, [x, y] = get();
    if (d) put(x + d[0] * k, y + d[1] * k); else if (e.key === 'Home') put(0, 0); else return;
    e.preventDefault(); e.stopPropagation();
  });
  const el = h('div', { class: 'mv-param mv-padwrap' + (big ? ' big' : '') }, label && !big ? h('span', { class: 'mv-plabel', text: label }) : null, pad, hint ? h('p', { class: 'mv-hint', text: hint }) : null);
  return { el, sync() {
    const [x, y] = get().map((v) => MID + v * 0.15), [on, off] = inksOf(pad), g = fit(pad, DIAL, DIAL), E = DIAL - 2;
    dither(g, 3, 3, DIAL - 6, DIAL - 6, off); g.fillStyle = on; g.fillRect(3, 1, E - 4, 1); g.fillRect(3, E, E - 4, 1); g.fillRect(1, 3, 1, E - 4); g.fillRect(E, 3, 1, E - 4); g.fillRect(2, 2, 1, 1); g.fillRect(E - 1, 2, 1, 1); g.fillRect(2, E - 1, 1, 1); g.fillRect(E - 1, E - 1, 1, 1);
    line(g, 5, MID, E - 4, MID, on, 1, 1); line(g, MID, 5, MID, E - 4, on, 1, 1); line(g, MID, MID, x, y, on, 2); sprite(g, 'knob', x, y, on, off);
  } };
}
