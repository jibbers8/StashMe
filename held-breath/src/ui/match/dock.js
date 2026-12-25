// The dock: pick a move, tune it, commit. The same dock is used to guess the other player's move, tinted in their colour.
import * as S from '../../sim/index.js';
import { h, say, cls, icon } from './dom.js';
import { widget, padWidget } from './params.js';
import { facts, ticks } from './words.js';

export const GROUPS = [['strike', 'Strikes', 'Q'], ['element', 'Element', 'W'], ['move', 'Movement', 'E'], ['guard', 'Defence', 'R'], ['super', 'Supers', 'T']];
const kbd = (t) => h('kbd', { text: t });

export function createDock(renderer, cb, keyName) {
  const title = h('h2', { class: 'mv-dtitle' });
  const tabs = GROUPS.map(([id, name, key]) => h('button', { type: 'button', class: 'mv-tab', role: 'tab', 'data-g': id, onclick: () => cb.group(id) }, h('span', { text: name }), kbd(key)));
  const quick = h('div', { class: 'mv-quick', hidden: true }), cards = h('div', { class: 'mv-cards', role: 'listbox', 'aria-label': 'Moves' });
  const pname = h('h3', { class: 'mv-pname' }), pcost = h('span', { class: 'mv-pcost' }), pdesc = h('p', { class: 'mv-pdesc' }), strip = h('div', { class: 'mv-strip' });
  const params = h('div', { class: 'mv-params' }), note = h('p', { class: 'mv-feintnote', hidden: true });
  const feint = h('button', { type: 'button', class: 'mv-x', 'aria-pressed': 'false', onclick: () => cb.feint(), 'data-tip': 'Spend one Breath now. If a turn opens while you are still winding up, you may drop this move and do something else. You get the Breath back if it connects.' }, h('i', { class: 'mv-box' }), h('span', { text: 'Feint' }), h('i', { class: 'mv-pip on small' }), kbd(''));
  const swayBtn = h('button', { type: 'button', class: 'mv-x', 'aria-expanded': 'false', onclick: () => cb.swayOpen(), 'data-tip': 'If you get hit this turn, Sway pushes you this way. It matters more the longer a combo goes on.' }, h('i', { class: 'mv-dotpad' }, h('b')), h('span', { text: 'Sway' }), kbd('S'));
  const swayPop = h('div', { class: 'mv-swaypop', hidden: true });
  const go = h('button', { type: 'button', class: 'mv-go', onclick: () => cb.commit() }, h('span'), kbd(''));
  const info = h('button', { type: 'button', class: 'mv-info', 'aria-pressed': 'false', 'aria-label': 'What this move does', onclick: () => { told = !told; info.setAttribute('aria-pressed', told); cls(panel, 'info', told); } }, h('span', { text: '?' }));
  const panel = h('div', { class: 'mv-panel' }, h('div', { class: 'mv-phead' }, pname, pcost, strip, info), params, note, pdesc); let told = false; // the text takes the place of the numbers: on hover, on focus or on demand
  const foot = h('div', { class: 'mv-foot' }, h('div', { class: 'mv-extras' }, feint, swayBtn, swayPop), go);
  const pick = h('div', { class: 'mv-pick' }, h('div', { class: 'mv-bar' }, title, h('div', { class: 'mv-tabs', role: 'tablist' }, tabs)), h('div', { class: 'mv-list' }, quick, cards));
  const right = h('div', { class: 'mv-right' }, foot, panel), planView = h('div', { class: 'mv-plan' }, pick, right);
  const big = h('div', { class: 'mv-big', hidden: true }), show = h('div', { class: 'mv-reveal', hidden: true });
  const el = h('section', { class: 'mv-dock', 'aria-label': 'Choose a move' }, planView, big, show);

  const cache = new Map(), jobs = []; let widgets = [], swayW = null, P = null, hover = null, bigPad = null, raf = 0;
  const paintThumbs = () => { raf = 0; const t0 = performance.now(); while (jobs.length && performance.now() - t0 < 7) { const [c, k, id] = jobs.shift(); try { renderer.thumb(c, k, id); } catch (err) { console.warn('thumb', id, err); } } if (jobs.length) raf = requestAnimationFrame(paintThumbs); };
  const thumb = (k, id, w = 80, hh = 44) => { const c = h('canvas', { class: 'mv-thumb', width: w, height: hh, 'aria-hidden': 'true', style: { '--w': w + 'px', '--h': hh + 'px' } }); // in art pixels; CSS multiplies by --z
    jobs.push([c, k, id]); if (!raf) raf = requestAnimationFrame(paintThumbs); return c; };
  const costIcons = (m) => [m.cost && m.cost.spirit ? h('span', { class: 'mv-c', title: `Costs ${m.cost.spirit} Spirit` }, Array.from({ length: Math.max(1, Math.round(m.cost.spirit / 100)) }, () => h('i', { class: 'mv-spr' }))) : null, m.cost && m.cost.breath ? h('span', { class: 'mv-c', title: `Costs ${m.cost.breath} Breath` }, Array.from({ length: m.cost.breath }, () => h('i', { class: 'mv-pip on small' }))) : null];

  function card(kind, m) {
    const key = kind + '|' + m.id; let c = cache.get(key); if (c) return c;
    c = { sub: h('span', { class: 'mv-csub' }), num: h('kbd'), fact: facts(m).join(' ') };
    c.el = h('button', { type: 'button', class: 'mv-card', role: 'option', 'data-id': m.id, onclick: () => cb.pick(m.id), ondblclick: () => cb.commit(m.id), onpointerenter: (e) => { if (e.pointerType !== 'touch') { hover = m.id; describe(); } }, onpointerleave: () => { hover = null; describe(); }, onfocus: (e) => { if (e.target.matches(':focus-visible')) { hover = m.id; describe(); } }, onblur: () => { hover = null; describe(); } },
      h('span', { class: 'mv-art' }, thumb(kind, m.id), h('span', { class: 'mv-cost' }, costIcons(m)), c.num), h('span', { class: 'mv-cname', text: m.name }), c.sub);
    cache.set(key, c); return c;
  }
  function describe() {
    if (!P) return; const f = P.state.f[P.side], id = hover && hover !== P.act.m ? hover : P.act.m, m = S.moveDef(f, id); if (!m) return;
    const off = P.why(id), peek = id !== P.act.m; cls(panel, 'peek', peek);
    say(pname, m.name); pcost.replaceChildren(...costIcons(m).filter(Boolean)); say(pdesc, (off && id !== 'keep' ? off + '. ' : '') + (id === 'keep' ? `Carry on with ${f.m ? S.moveDef(f, f.m).name : 'what you are doing'}.` : m.desc || '')); cls(pdesc, 'off', off && id !== 'keep');
    let tot = m.total || 0; if (!peek && typeof m.len === 'function') { try { const g = S.clone(f); g.p = P.act.p; tot = m.len(P.state, g); } catch { /* keep the nominal length */ } }
    const a = Math.min(m.startup, tot), b = Math.min(m.active, Math.max(0, tot - a)), c = Math.max(0, tot - a - b), moving = m.cat === 'move';
    if (!tot || id === 'keep') { strip.replaceChildren(); return; }
    const seg = (k, n, t) => (n > 0 ? h('span', { class: 'mv-sg ' + k, style: { 'flex-grow': n } }, h('i'), h('em', { text: t })) : null);
    strip.replaceChildren(...(moving ? [seg('moving', tot, `${ticks(tot)} until you act again`)] : [seg('startup', a, `${a} wind-up`), seg(m.cat === 'guard' ? 'guard' : 'active', b, m.cat === 'guard' ? `${b} covered` : `${b} dangerous`), seg('recovery', c, `${c} recovery`)]).filter(Boolean));
  }
  const ctx = (q) => ({ get: (id) => P.act.p[id] ?? 0, set: (id, v) => cb.param(id, v, q), face: P.face });
  function buildParams() {
    const m = S.moveDef(P.state.f[P.side], P.act.m); widgets = m.params.slice(0, 3).map((q) => ({ q, w: widget(q, ctx(q)) }));
    params.replaceChildren(...widgets.map((x) => x.w.el)); params.dataset.n = widgets.length; cls(panel, 'bare', !widgets.length); told = false; cls(panel, 'info', false); info.setAttribute('aria-pressed', 'false');
    params.classList.toggle('dial', widgets.some((x) => x.q.type === 'aim'));
  }

  cards.addEventListener('wheel', (e) => { if (!e.deltaX && cards.scrollWidth > cards.clientWidth) { cards.scrollLeft += e.deltaY; e.preventDefault(); } }, { passive: false }); // one row: a plain wheel turns it
  const api = {
    el,
    /** full redraw for a new side, group or turn. p: {state, side, mine, name, act, face, group, keep, why(id), quick:[..], canFeint, sway, go, feintHint} */
    plan(p) {
      P = p; hover = null; planView.hidden = false; big.hidden = true; show.hidden = true; el.dataset.mode = 'plan'; bigPad = null;
      const f = p.state.f[p.side]; say(title, p.title); cls(el, 'guessing', !p.mine);
      const all = S.allMoves(f).filter((m) => !m.hidden);
      tabs.forEach((t, k) => { if (p.keys) say(t.lastChild, p.keys[k]); const id = GROUPS[k][0], ms = all.filter((m) => m.cat === id), ok = ms.filter((m) => !p.why(m.id)).length; t.hidden = !ms.length; t.setAttribute('aria-selected', p.group === id); cls(t, 'on', p.group === id); cls(t, 'none', !ok); cls(t, 'has', S.moveDef(f, p.act.m).cat === id); });
      const list = all.filter((m) => m.cat === p.group).map((m) => card(f.kind, m)); let n = 0;
      if (p.keep) { const c = card(f.kind, S.COMMON.keep); say(c.el.querySelector('.mv-cname'), 'Keep going'); list.unshift(c); }
      for (const c of list) {
        const id = c.el.dataset.id, off = p.why(id); n++; cls(c.el, 'off', off); c.el.setAttribute('aria-disabled', off ? 'true' : 'false'); say(c.sub, off || (id === 'keep' && f.m ? S.moveDef(f, f.m).name : c.fact)); say(c.num, n < 10 ? String(n) : n === 10 ? '0' : '');
      }
      cards.replaceChildren(...list.map((c) => c.el)); cards.dataset.n = list.length; cls(cards, 'many', list.length > 8);
      quick.hidden = p.mine; if (!p.mine) quick.replaceChildren(h('span', { class: 'mv-ql', text: 'Quick guess' }), ...p.quick.map((q) => h('button', { type: 'button', class: 'mv-q', 'data-id': q.act.m, onclick: () => cb.quick(q) }, h('b', { text: S.moveDef(f, q.act.m).name }), h('span', { text: q.why }))));
      buildParams(); api.sync();
    },
    /** cheap refresh after a number changed */
    sync() {
      if (!P || planView.hidden) { if (bigPad) bigPad.sync(); return; }
      for (const c of cards.children) { const on = c.dataset.id === P.act.m; cls(c, 'on', on); c.setAttribute('aria-selected', on); }
      for (const c of quick.querySelectorAll('.mv-q')) cls(c, 'on', c.dataset.id === P.act.m);
      for (const x of widgets) { x.w.sync(); if (x.w.note) { const t = P.noteFor(x.q); x.w.note.hidden = !t; if (t && x.w.note.dataset.t !== t.text) { x.w.note.dataset.t = t.text; x.w.note.replaceChildren(t.icon ? icon(t.icon, 2) : '', h('span', { text: t.text }), t.fix ? h('button', { type: 'button', class: 'mv-link', onclick: t.fix, text: t.fixText }) : ''); } } }
      feint.hidden = !P.mine || !P.canFeint; feint.setAttribute('aria-pressed', P.act.fe ? 'true' : 'false'); note.hidden = !(P.mine && P.act.fe); if (!note.hidden) say(note, 'Feint: costs 1 Breath. You may drop this move if a turn opens during its wind-up.');
      swayBtn.hidden = !P.mine; const s = P.act.dx || P.act.dy; cls(swayBtn, 'set', s); swayBtn.querySelector('b').style.transform = `translate(${P.act.dx * 0.06}px, ${P.act.dy * 0.06}px)`; if (swayW) swayW.sync();
      say(go.firstChild, P.mine ? (P.act.fe ? 'Commit as a feint' : 'Commit') : 'Use this guess'); say(go.lastChild, keyName('commit')); say(feint.lastChild, keyName('feint')); cls(go, 'back', !P.mine); go.disabled = !!P.why(P.act.m); describe();
    },
    reveal(card_) { const on = cards.querySelector('.on'); if (!on) return; const a = on.getBoundingClientRect(), b = cards.getBoundingClientRect(), d = a.left < b.left ? a.left - b.left - 8 : a.right > b.right ? a.right - b.right + 8 : 0; if (d) cards.scrollBy({ left: d, behavior: card_ ? 'smooth' : 'auto' }); /* never scrollIntoView: it also scrolls the whole game while the deck is off screen */ },
    toggleSway(on) {
      const open = on ?? swayPop.hidden; swayPop.hidden = !open; swayBtn.setAttribute('aria-expanded', open); if (!open) return;
      swayW = padWidget({ label: '', get: () => [P.act.dx, P.act.dy], set: cb.sway, hint: 'If you are hit, drift this way.' }); swayPop.replaceChildren(swayW.el); swayW.sync();
    },
    get swayOpen() { return !swayPop.hidden; },
    /**
     * two or three big answers, used whenever the normal list would be noise: being hit, or committed recovery.
     * list: [{id, title, desc, off, pad, key}]
     */
    big(p) {
      P = p; planView.hidden = true; show.hidden = true; big.hidden = false; el.dataset.mode = 'big'; cls(el, 'guessing', false); api.toggleSway(false); bigPad = null;
      const kids = p.list.map((c, k) => {
        const on = p.act.m === c.id; let extra = null;
        if (c.pad) {
          bigPad = padWidget({ label: 'Sway', big: 1, get: () => [P.act.dx, P.act.dy], set: (x, y) => { if (P.act.m !== c.id) cb.pick(c.id); cb.sway(x, y); } });
          const pre = [['Up and away', p.away * 100, -100], ['Down and away', p.away * 100, 100], ['Toward them', -p.away * 100, 0]].map(([t, x, y]) => h('button', { type: 'button', class: 'mv-opt', onclick: (e) => { e.stopPropagation(); if (P.act.m !== c.id) cb.pick(c.id); cb.sway(x, y); }, text: t }));
          extra = h('div', { class: 'mv-swaybig' }, bigPad.el, h('div', { class: 'mv-presets' }, pre));
        }
        return h('div', { class: 'mv-bcard' + (on ? ' on' : '') + (c.off ? ' off' : ''), 'data-id': c.id },
          h('button', { type: 'button', class: 'mv-bpick', 'aria-pressed': on, 'aria-disabled': c.off ? 'true' : 'false', onclick: () => cb.pick(c.id), ondblclick: () => cb.commit(c.id) }, h('strong', { text: c.title }), kbd(String(k + 1)), h('span', { text: c.off || c.desc })), extra);
      });
      const again = p.repeat ? h('label', { class: 'mv-again' }, h('input', { type: 'checkbox', onchange: (e) => cb.repeat(e.target.checked), ...(p.repeating ? { checked: true } : {}) }), h('span', { text: 'Repeat until I can act' })) : null;
      big.replaceChildren(h('div', { class: 'mv-bcards', 'data-n': kids.length }, kids), h('div', { class: 'mv-bfoot' }, h('button', { type: 'button', class: 'mv-go', onclick: () => cb.commit() }, h('span', { text: p.goText || 'Commit' }), kbd(keyName('commit'))), again));
      if (bigPad) bigPad.sync();
    },
    message(t, sub) { planView.hidden = true; big.hidden = true; show.hidden = false; el.dataset.mode = 'wait'; P = null; show.replaceChildren(h('div', { class: 'mv-msg' }, h('strong', { text: t }), sub ? h('span', { text: sub }) : null)); },
    /** read about a move that cannot be picked right now (touch has no hover) */
    peek(id) { hover = id; describe(); },
    ids: () => [...cards.children].map((c) => c.dataset.id),
    enable(on) { cls(el, 'asleep', !on); },
    destroy() { cancelAnimationFrame(raf); jobs.length = 0; cache.clear(); },
  };
  return api;
}
