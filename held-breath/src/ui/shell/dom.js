// Small DOM kit for the shell. No framework: screens are functions that return an element and a few hooks.
export function h(tag, props, ...kids) {
  const [name, ...cls] = tag.split('.');
  const el = document.createElement(name || 'div');
  if (cls.length) el.className = cls.join(' ');
  if (props) for (const k in props) {
    const v = props[k]; if (v === undefined || v === null || v === false) continue;
    if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
    else if (k === 'class') el.className += ' ' + v;
    else if (k === 'style') { for (const s in v) s.startsWith('--') ? el.style.setProperty(s, v[s]) : (el.style[s] = v[s]); }
    else if (k in el && typeof v !== 'string') el[k] = v;
    else el.setAttribute(k, v === true ? '' : v);
  }
  add(el, kids); return el;
}
export function add(el, kids) { for (const k of [kids].flat(9)) if (k !== null && k !== undefined && k !== false) el.append(k.nodeType ? k : String(k)); return el; }
export const put = (el, ...kids) => { el.textContent = ''; return add(el, kids); };
export const button = (label, onclick, cls = '', props = {}) => h('button.sh-btn', { type: 'button', class: cls, onclick, ...props }, label);

const FOCUS = 'button:not([disabled]),a[href],input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex="0"]';
export const focusables = (el) => [...el.querySelectorAll(FOCUS)].filter((e) => e.offsetParent !== null || e.getClientRects().length);

/** Arrow keys move focus to the nearest control in that direction. Fields that use arrows themselves keep them. */
export function arrowNav(root, e) {
  const D = { ArrowUp: [0, -1], ArrowDown: [0, 1], ArrowLeft: [-1, 0], ArrowRight: [1, 0] }[e.key]; if (!D || e.altKey || e.ctrlKey || e.metaKey || e.defaultPrevented) return false;
  const at = document.activeElement;
  if (at && /^(INPUT|TEXTAREA|SELECT)$/.test(at.tagName)) return false;
  const list = focusables(root).filter((x) => x !== at); if (!list.length) return false;
  if (!at || !root.contains(at) || !at.matches(FOCUS)) { list[0].focus(); e.preventDefault(); return true; }
  const a = at.getBoundingClientRect(); let best = null, bd = 1e9;
  for (const x of list) {
    const b = x.getBoundingClientRect();
    // distance past our edge along the arrow, plus a heavier charge for being off to the side
    const along = D[0] ? (D[0] > 0 ? b.left - a.right : a.left - b.right) : D[1] > 0 ? b.top - a.bottom : a.top - b.bottom;
    if (along < -Math.min(D[0] ? a.width : a.height, D[0] ? b.width : b.height) * 0.6) continue;
    const c = D[0] ? (b.left + b.right - a.left - a.right) * D[0] : (b.top + b.bottom - a.top - a.bottom) * D[1]; if (c <= 0) continue;
    const off = D[0] ? Math.max(0, b.top - a.bottom, a.top - b.bottom) + Math.abs(b.top + b.bottom - a.top - a.bottom) * 0.15 : Math.max(0, b.left - a.right, a.left - b.right) + Math.abs(b.left - a.left) * 0.15;
    const d = Math.max(0, along) + off * 2.4; if (d < bd) { bd = d; best = x; }
  }
  if (!best) return false;
  best.focus(); best.scrollIntoView({ block: 'nearest', inline: 'nearest' }); e.preventDefault(); return true;
}
/** Gives a picture canvas one buffer pixel per screen pixel, so whatever is drawn into it is never stretched. True when it changed. */
export function sharp(c) {
  const d = Math.min(2, Math.max(1, Math.round(devicePixelRatio || 1))), w = c.clientWidth * d, h = c.clientHeight * d; if (!w || !h || (c.width === w && c.height === h)) return false;
  c.width = w; c.height = h; return true;
}
export const fmt = (n, d = 1) => (Math.round(n * 10 ** d) / 10 ** d).toString();
/** ticks as reading-friendly seconds */
export const secs = (ticks) => { const s = ticks / 60; return s < 10 ? s.toFixed(1) + ' s' : Math.round(s) + ' s'; };
export const clock = (ticks) => { const s = Math.max(0, ticks / 60); return Math.floor(s / 60) + ':' + (s % 60).toFixed(1).padStart(4, '0'); };

/** Copy text; resolves to false when the page may not touch the clipboard, so callers can show the text instead. */
export async function copyText(text) {
  try { await navigator.clipboard.writeText(text); return true; } catch { /* sandboxed frames refuse this */ }
  try {
    const t = h('textarea', { style: { position: 'fixed', opacity: '0', pointerEvents: 'none' } }); t.value = text; document.body.append(t);
    const was = document.activeElement; t.select(); const ok = document.execCommand('copy'); t.remove(); was?.focus?.(); return ok;
  } catch { return false; }
}
