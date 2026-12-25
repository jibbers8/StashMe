// The codex: every move read straight from the registry, so it can never disagree with the game.
import { h, put, sharp } from './dom.js';
import { back, backdrop } from './parts.js';
import { FIGHTERS, COMMON, intrOf } from '../../sim/index.js';
import { KINDS, WHO, GROUPS, WHERE, VERBS, FLOORS, RULES, nameOf, paramWords, costWords, ink } from './words.js';
import { plain, setExact, isExact, speedWord } from '../match/words.js';
import { chemistryOf } from './objects.js';

const SECTIONS = [...KINDS.map((k) => [k, WHO[k].element]), ['chemistry', 'Chemistry'], ['rules', 'Rules']];
const SHARED = new Set(['step', 'leap', 'plunge', 'wait', 'guard', 'roll', 'grab']);
const intrTick = (m) => { try { return typeof m.intr === 'function' ? null : intrOf.length && m.intr !== undefined ? m.intr : m.cat === 'super' ? m.iasa : Math.min(m.iasa, m.startup + m.active + Math.ceil(m.recovery * 0.5)); } catch { return null; } };

export function codexScreen(ctx, arg) {
  setExact(ctx.settings.get('numbers'));
  let cur = SECTIONS.some(([k]) => k === arg) ? arg : ctx.fav();
  const main = h('div.sh-codex-main', { tabIndex: -1 }), scroll = h('div.sh-codex-scroll', null, main);
  const tabs = h('nav.sh-codex-nav', { 'aria-label': 'Codex' }, SECTIONS.map(([k, label]) => h('button.sh-word', { type: 'button', 'data-k': k, onclick: () => { cur = k; draw(); } }, label)));
  const el = h('div.sh-codex', null, backdrop(), h('aside.sh-codex-side', null, back(ctx), h('h1.sh-h1', null, 'Codex'), tabs), scroll);
  // thumbs are painted when they come near the screen, a few per frame
  const queue = []; let raf = 0;
  const paint = () => { raf = 0; for (let n = 0; n < 3 && queue.length; n++) { const [c, k, id] = queue.shift(); sharp(c); try { ctx.renderer?.thumb?.(c, k, id); } catch (err) { console.warn('thumb', id, err); } } if (queue.length) raf = requestAnimationFrame(paint); };
  const eye = typeof IntersectionObserver === 'function' ? new IntersectionObserver((list) => { for (const q of list) if (q.isIntersecting) { eye.unobserve(q.target); queue.push([q.target, q.target.dataset.kind, q.target.dataset.move]); } if (!raf) raf = requestAnimationFrame(paint); }, { root: scroll, rootMargin: '300px' }) : null;

  function draw() {
    queue.length = 0; eye?.disconnect();
    for (const b of tabs.children) b.setAttribute('aria-current', b.dataset.k === cur ? 'page' : 'false');
    const kind = KINDS.includes(cur) ? cur : ctx.fav(); ink(el, kind); ctx.theme?.(kind); ctx.mark('codex', cur);
    put(main, cur === 'chemistry' ? chemistry() : cur === 'rules' ? rules() : fighter(cur)); scroll.scrollTop = 0;
    main.querySelectorAll('canvas[data-move]').forEach((c) => (eye ? eye.observe(c) : queue.push([c, c.dataset.kind, c.dataset.move]))); if (!eye && !raf) raf = requestAnimationFrame(paint);
  }
  function fighter(k) {
    const D = FIGHTERS[k], w = WHO[k]; if (!D) return h('p.sh-lede', null, 'This fighter is not here yet.');
    const own = D.moves.filter((m) => !m.hidden || m.desc);
    return [
      h('header.sh-codex-head', null, h('h2.sh-big', null, nameOf(k)), h('p.sh-line', null, w.line), h('p', null, D.blurb || w.about),
        h('dl.sh-facts', null, fact('Health', D.hp || 1000), fact('Owns', w.owns), fact('Air actions', D.airOpts || 2), fact('Plays', w.play.toLowerCase()))),
      legend(),
      GROUPS.map(([cat, label]) => { const l = own.filter((m) => m.cat === cat).sort((a, b) => SHARED.has(a.id) - SHARED.has(b.id)); return l.length ? h('section.sh-group', null, h('h3.sh-h2', null, label), h('div.sh-moves', null, l.map((m) => move(k, m)))) : null; }),
      h('section.sh-group', null, h('h3.sh-h2', null, 'While you are being hit'), h('div.sh-moves', null, sys('Sway', 'Lean the way you want to be thrown. It gets stronger the longer the combo lasts, and that is what ends combos.'), [COMMON.brace, COMMON.rupture, COMMON.exhale].filter(Boolean).map((m) => sys(m.name, m.desc)))),
    ];
  }
  const fact = (t, d) => h('div', null, h('dt', null, t), h('dd', null, String(d)));
  const sys = (n, d) => h('article.sh-move.sh-plain', null, h('div', null, h('h4', null, n), h('p', null, d)));
  const legend = () => h('p.sh-legend', null, h('span', null, h('i.sh-t-s', { 'aria-hidden': 'true' }), 'winding up'), h('span', null, h('i.sh-t-a', { 'aria-hidden': 'true' }), 'can hit'), h('span', null, h('i.sh-t-r', { 'aria-hidden': 'true' }), 'recovering'), h('span', null, h('i.sh-t-n', { 'aria-hidden': 'true' }), 'can be cut short if the other side opens the turn'));
  function move(k, m) {
    const cost = costWords(m), attack = m.cat !== 'move' && m.active > 0, free = m.iasa, strip = h('div.sh-strip', { role: 'img', 'aria-label': timing(m) });
    const px = (t) => (100 * t) / 72; const seg = (cls, a, b) => b > a && strip.append(h('i.' + cls, { style: { left: px(a) + '%', width: Math.min(100 - px(a), px(b - a)) + '%' } }));
    seg('sh-t-s', 0, m.startup); seg('sh-t-a', m.startup, m.startup + m.active); seg('sh-t-r', m.startup + m.active, Math.max(m.total, m.startup + m.active));
    const cut = intrTick(m); if (cut && cut < free && typeof m.len !== 'function') strip.append(h('i.sh-t-n', { style: { left: px(cut) + '%' } }));
    return h('article.sh-move', null, h('canvas.sh-thumb', { width: 144, height: 108, 'data-kind': k, 'data-move': m.id, 'aria-hidden': 'true' }),
      h('div', null, h('h4', null, m.name, cost && h('span.sh-cost', null, cost)), h('p', null, plain(m.desc || '')), (m.total > 1 || attack) && strip, h('p.sh-when', null, timing(m)),
        h('ul.sh-params', null, m.params.map((q) => h('li', null, paramWords(q))), m.air !== 'b' && h('li', null, WHERE[m.air]))));
  }
  function timing(m) {
    if (typeof m.len === 'function') return m.id === 'wait' ? 'Lasts as long as you ask.' : 'Longer or shorter depending on how you set it.';
    if (!isExact()) { // the same words as in a fight
      const say = speedWord(m), rest = m.iasa - m.startup - (m.active || 0), tail = rest <= 12 ? 'short' : rest <= 22 ? 'medium' : 'long', head = m.cat === 'guard' ? `Up ${say === 'very fast' ? 'at once' : say}` : say[0].toUpperCase() + say.slice(1);
      return m.active && m.cat !== 'move' ? `${head}, with a ${tail} recovery${typeof m.onHit === 'number' && m.onHit < m.iasa ? ' that gets shorter if it hits' : ''}.` : head + '.';
    }
    const p = []; if (m.cat === 'guard') p.push(`Up from tick ${Math.max(1, m.startup)}`); else if (m.active && m.cat !== 'move') p.push(`Lands at tick ${m.startup}`);
    p.push(`${p.length ? 'f' : 'F'}ree again at ${m.iasa}`); if (typeof m.onHit === 'number' && m.onHit < m.iasa) p.push(`or ${m.onHit} if it hits`); return p.join(', ') + '.';
  }
  function chemistry() {
    const table = (rows, first) => h('table.sh-chem', null, h('thead', null, h('tr', null, h('th', { scope: 'col' }, first), VERBS.map((v) => h('th', { scope: 'col' }, v.name)))),
      h('tbody', null, rows.map((r) => h('tr', null, h('th', { scope: 'row' }, h('strong', null, r.name), r.is && h('span', null, r.is)), VERBS.map((v) => h('td', { 'data-l': v.name, class: r[v.id] ? '' : 'sh-nil' }, r[v.id] || 'Nothing'))))));
    const obj = chemistryOf();
    return [h('header.sh-codex-head', null, h('h2.sh-big', null, 'Chemistry'), h('p.sh-line', null, 'Five forces, and what they do to whatever they touch.'), h('p', null, 'Moves never cancel each other by name. A hot kick is heat, a frozen spike is cold, and the floor and everything standing on it answer by the same rules no matter who is asking.')),
      h('section.sh-group', null, h('h3.sh-h2', null, 'The floor'), table(FLOORS, 'What is there')),
      obj.map(([k, rows]) => h('section.sh-group', null, h('h3.sh-h2', null, k === 'shared' ? 'Things nobody owns' : `What ${nameOf(k)} leaves behind`), table(rows, 'What is there')))];
  }
  const rules = () => [h('header.sh-codex-head', null, h('h2.sh-big', null, 'Rules'), h('p.sh-line', null, 'All of it, on one page.')), h('div.sh-rules', null, RULES.map(([t, d]) => h('section', null, h('h3.sh-h3', null, t), h('p', null, d))))];
  return { el, back: '', theme: KINDS.includes(cur) ? cur : ctx.fav(), title: 'Codex', enter: draw, leave() { eye?.disconnect(); cancelAnimationFrame(raf); queue.length = 0; } };
}
