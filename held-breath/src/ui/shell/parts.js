// Controls shared by several screens.
import { h, button, sharp } from './dom.js';

import { icon, backdrop } from './pix.js';

export const back = (ctx, to = '', label = 'Back') => h('button.sh-back', { type: 'button', 'data-sound': 'back', onclick: () => ctx.out(to) }, icon('back', 2), label);

/** page frame: a full colour field, a big heading, a way back */
export function page(ctx, title, { to = '', lede, wide } = {}, ...kids) {
  return h('div.sh-page', null, backdrop(), h('div.sh-scroll', null, h('div.sh-sheet', { class: wide ? 'sh-wide' : '' },
    h('header.sh-top', null, back(ctx, to), h('h1.sh-h1', null, title), lede && h('p.sh-lede', null, lede)), ...kids)));
}

/** ‹ value › : steps through a short list. Left and right arrows change it while it has focus. */
export function stepper(label, list, value, onpick) {
  let i = Math.max(0, list.findIndex((o) => o.value === value));
  const out = h('span.sh-step-v', { 'aria-hidden': 'true' }), note = h('span.sh-step-n');
  const turn = (d) => { i = (i + d + list.length) % list.length; show(); onpick(list[i].value, i); };
  const spin = h('div.sh-step-mid', { tabIndex: 0, role: 'spinbutton', 'aria-label': label, onkeydown: (e) => { if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') { turn(e.key === 'ArrowLeft' ? -1 : 1); e.preventDefault(); e.stopPropagation(); } }, onclick: () => turn(1) }, h('span.sh-step-l', { 'aria-hidden': 'true' }, label), out);
  const el = h('div.sh-step', null, h('button.sh-step-b', { type: 'button', tabIndex: -1, 'aria-label': 'Previous ' + label.toLowerCase(), onclick: () => turn(-1) }, icon('back', 2)), spin, h('button.sh-step-b', { type: 'button', tabIndex: -1, 'aria-label': 'Next ' + label.toLowerCase(), onclick: () => turn(1) }, icon('next', 2)));
  const show = () => { out.textContent = list[i].label; spin.setAttribute('aria-valuetext', list[i].label + (list[i].note ? '. ' + list[i].note : '')); spin.setAttribute('aria-valuenow', i); note.textContent = list[i].note || ''; };
  show(); el.note = note; el.set = (v) => { i = Math.max(0, list.findIndex((o) => o.value === v)); show(); }; return el;
}
/** a row of choices where one is on */
export function choice(label, list, value, onpick) {
  const el = h('div.sh-choice', { role: 'radiogroup', 'aria-label': label });
  const bs = list.map((o) => h('button.sh-pick', { type: 'button', role: 'radio', onclick: () => { set(o.value); onpick(o.value); } }, o.label));
  const set = (v) => bs.forEach((b, i) => b.setAttribute('aria-checked', list[i].value === v ? 'true' : 'false'));
  el.append(...bs); set(value); el.set = set; return el;
}
export function toggle(label, on, onpick, note) {
  const b = h('button.sh-toggle', { type: 'button', role: 'switch', 'aria-checked': on ? 'true' : 'false', onclick: () => { on = !on; b.setAttribute('aria-checked', on ? 'true' : 'false'); onpick(on); } },
    h('span.sh-toggle-t', null, h('span.sh-toggle-l', null, label), note && h('span.sh-toggle-n', null, note)), h('span.sh-knob', { 'aria-hidden': 'true' }));
  return b;
}
/** a standing figure on its own colour, drawn while the screen is open */
export function figure(ctx, kind, opt) {
  const art = h('canvas.sh-portrait', { 'aria-hidden': 'true' }), o = { kind, look: 0, flip: false, ...opt };
  return { art, o, draw(t) { sharp(art); try { ctx.renderer?.portrait?.(art, o.kind, { t, flip: o.flip, look: o.look }); } catch (err) { console.warn(err); ctx.stage.idle(); } } };
}
export { button, icon, backdrop };
