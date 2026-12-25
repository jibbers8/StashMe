// Tiny DOM helpers. Everything on screen is built with these two functions.
import { BITS } from './pix.js';
const SVGNS = 'http://www.w3.org/2000/svg';
function fill(el, props, kids) {
  for (const k in props) {
    const v = props[k]; if (v === undefined || v === null || v === false) continue;
    if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
    else if (k === 'text') el.textContent = v;
    else if (k === 'style' && typeof v === 'object') for (const s in v) el.style.setProperty(s, v[s]);
    else el.setAttribute(k, v === true ? '' : v);
  }
  for (const c of kids.flat(3)) if (c !== null && c !== undefined && c !== false) el.append(c);
  return el;
}
export const h = (tag, props = {}, ...kids) => fill(document.createElement(tag), props, kids);
export const svg = (tag, props = {}, ...kids) => fill(document.createElementNS(SVGNS, tag), props, kids);
/** set text only when it changed, so screen readers and layout are left alone */
export const say = (el, t) => { if (el.textContent !== t) el.textContent = t; };
export const cls = (el, name, on) => el.classList.toggle(name, !!on);
export const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);

/** a bitmap from pix.js as squares. k = screen pixels per cell, always whole */
export function icon(name, k = 2) {
  const B = BITS[name], w = B[0].length; let d = '';
  B.forEach((row, y) => { for (let x = 0; x < w;) { if (row[x] !== '#') { x++; continue; } let n = x; while (row[n] === '#') n++; d += `M${x} ${y}h${n - x}v1h${x - n}z`; x = n; } });
  return svg('svg', { viewBox: `0 0 ${w} ${B.length}`, width: w * k, height: B.length * k, 'shape-rendering': 'crispEdges', 'aria-hidden': 'true', class: 'mv-ico' }, svg('path', { d, fill: 'currentColor' }));
}

/** one tooltip bubble for the whole view; works with hover, focus and tap */
export function tooltips(root) {
  const tip = h('div', { class: 'mv-tip', role: 'tooltip', hidden: true }); root.append(tip); let cur = null;
  const show = (el) => {
    cur = el; tip.textContent = el.getAttribute('data-tip'); tip.hidden = false;
    const r = el.getBoundingClientRect(), R = root.getBoundingClientRect(), w = tip.offsetWidth, hh = tip.offsetHeight;
    const below = r.bottom - R.top + hh + 10 < R.height && r.top - R.top < R.height * 0.5;
    tip.style.left = clamp(r.left - R.left + r.width / 2 - w / 2, 6, Math.max(6, R.width - w - 6)) + 'px';
    tip.style.top = (below ? r.bottom - R.top + 8 : r.top - R.top - hh - 8) + 'px';
  };
  const hide = () => { cur = null; tip.hidden = true; };
  const find = (e) => (e.target.closest ? e.target.closest('[data-tip]') : null);
  root.addEventListener('pointerover', (e) => { if (e.pointerType === 'touch') return; const t = find(e); if (t && t.getAttribute('data-tip')) { if (t !== cur) show(t); } else if (cur) hide(); });
  root.addEventListener('pointerleave', hide);
  root.addEventListener('pointerdown', (e) => { const t = find(e); if (e.pointerType === 'touch' && t && t.getAttribute('data-tip') && t !== cur && !t.closest('button')) show(t); else hide(); });
  root.addEventListener('focusin', (e) => { const t = find(e); if (t && t.matches(':focus-visible') && t.getAttribute('data-tip')) show(t); });
  root.addEventListener('focusout', hide);
  return { hide };
}
