// Who fights: four people side by side. For one person, for two on one device, and for somebody who has never played.
// Nothing here has to be chosen: the last choice is still on and Fight has the focus.
import { h, put, button, sharp } from './dom.js';
import { KINDS, SHORT, EASE, KIT, HEAD, TEACH, STAGES, ink, nameOf } from './words.js';
import { back, stepper, choice, backdrop, figure } from './parts.js';
import { read, write } from './store.js';
import { QUICK_TRICK } from '../../sim/index.js';
import { newSeries, foeFor, easeLine } from './series.js';
import { play, easeNow, mind } from './rounds.js';

const roll = () => (Math.random() * 2 ** 31) | 0, is = (k, d) => (KINDS.includes(k) ? k : d);
const within = (x, a, b, d) => (Number.isInteger(x) && x >= a && x <= b ? x : d);
/** the two moves of a fighter's trick, as small pictures */
function trick(ctx, k) {
  const pics = QUICK_TRICK[k].moves.map((id) => { const c = h('canvas.sh-trick-art', { 'aria-hidden': 'true' }); requestAnimationFrame(() => { sharp(c); try { ctx.renderer?.thumb?.(c, k, id); } catch (err) { console.warn(err); } }); return c; });
  return h('span.sh-trick', null, h('span.sh-trick-pics', { 'aria-hidden': 'true' }, pics), h('span', null, QUICK_TRICK[k].say));
}

export function quickScreen(ctx, arg, data, route) {
  if (route === 'friend' && arg === 'card') return teachCard(ctx);
  const two = route !== 'quick', teach = route === 'friend', was = two ? read('duo', null) || {} : mind(), old = read('card', null);
  const pick = teach ? { a: 'earth', b: 'fire' } : two ? { a: is(was.a, 'earth'), b: is(was.b, 'fire') } : { a: is(was.a, ctx.fav()), level: within(was.level, 0, 2, old ? within(old.level, 0, 2, 1) : 0) };
  Object.assign(pick, { stage: within(was.stage, -1, 3, -1), lead: within(was.lead, 0, 2, 0), who: within(was.who, 0, 1, 0), few: teach ? was.easy !== false : was.few === true }); // somebody being taught begins with eight moves, everybody else has them all
  let here = false, side = 0; // whose turn it is to choose, when there are two
  const figs = {}, cells = KINDS.map((k) => {
    figs[k] = figure(ctx, k); const tags = h('span.sh-tags');
    const el = ink(h('button.sh-one', { type: 'button', 'data-k': k, 'data-sound': 'select', role: two ? undefined : 'radio', onclick: (e) => take(k, !e.detail), onfocus: () => { if (!two && pick.a !== k) take(k); } }, backdrop(), figs[k].art,
      h('span.sh-one-in', null, h('span.sh-big', null, nameOf(k)), h('span.sh-one-l', null, SHORT[k]), tags), trick(ctx, k)), k);
    return { k, el, tags };
  });
  const row = h('div.sh-ones', { role: two ? 'group' : 'radiogroup', 'aria-label': two ? 'Fighters' : 'Your fighter' }, cells.map((c) => c.el));
  const line = h('p.sh-ease', { role: 'status' });
  const strength = !two && h('div.sh-strength', null, h('span', null, 'Opponent'), choice('Opponent', EASE.map((label, value) => ({ value, label })), pick.level, (v) => { pick.level = v; write('quick', { ...mind(), level: v, ease: 0, lost: 0 }); show(); }));
  const turns = two && h('div.sh-strength', null, h('span', null, 'Choosing'), choice('Who is choosing', [{ value: 0, label: 'Player one' }, { value: 1, label: 'Player two' }], 0, (i) => { side = i; show(); }));
  const forWho = two && choice('Head start for', [{ value: 0, label: 'Player one' }, { value: 1, label: 'Player two' }], pick.who, (v) => { pick.who = v; });
  const kit = h('div.sh-strength', null, h('span', null, 'Moves'), choice('Moves', KIT.map((label, value) => ({ value, label })), pick.few ? 1 : 0, (v) => { pick.few = !!v; }));
  const more = h('div.sh-more', { hidden: true, id: 'sh-more' }, kit, stepper('Stage', [{ value: -1, label: 'A new one each round' }, ...STAGES.map((s, i) => ({ value: i, label: s.name }))], pick.stage, (v) => { pick.stage = v; }),
    h('div.sh-strength', null, h('span', null, two ? 'Head start' : 'Your head start'), choice('Head start', HEAD.map((label, value) => ({ value, label })), pick.lead, (v) => { pick.lead = v; show(); }), forWho));
  const open = h('button.sh-mini', { type: 'button', 'aria-expanded': 'false', 'aria-controls': 'sh-more', onclick: () => unfold(more.hidden) }, 'More');
  const go = button(teach ? 'Next' : 'Fight', start, 'sh-go', { 'data-first': true, 'data-sound': teach ? 'press' : 'start' });
  const title = teach ? 'Teach a friend' : two ? 'Two players' : 'Choose a fighter';
  const el = h('div.sh-quick', { 'data-two': two || undefined }, h('h1.sh-sr', null, title), row, h('footer.sh-foot', null, more, line, back(ctx), h('div.sh-foot-mid', null, strength || turns), open, go));

  function unfold(on) { more.hidden = !on; open.setAttribute('aria-expanded', on ? 'true' : 'false'); }
  function take(k, keyed) {
    pick[two && side ? 'b' : 'a'] = k; if (two) { if (side && keyed) go.focus(); side = 1; } show();
  }
  function show() {
    for (const c of cells) {
      const mine = pick.a === c.k, theirs = two && pick.b === c.k; c.el.dataset.on = mine || theirs ? '1' : ''; c.el.setAttribute(two ? 'aria-pressed' : 'aria-checked', mine || theirs ? 'true' : 'false');
      if (!two) c.el.tabIndex = mine ? 0 : -1; figs[c.k].o.flip = theirs && !mine;
      put(c.tags, two && [mine && h('b', { class: side ? '' : 'now' }, 'Player one'), theirs && h('b', { class: side ? 'now' : '' }, 'Player two')]);
    }
    if (two) { turns.lastChild.set(side); row.dataset.side = side; }
    else { line.textContent = easeLine(pick.level, easeNow(pick.level)); if (here) ctx.theme(pick.a); }
    line.hidden = !line.textContent; if (forWho) forWho.hidden = !pick.lead;
  }
  function keep() {
    if (two) write('duo', { ...was, a: pick.a, b: pick.b, stage: pick.stage, lead: pick.lead, who: pick.who, [teach ? 'easy' : 'few']: pick.few });
    else { ctx.setFav(pick.a); write('quick', { ...mind(), a: pick.a, level: pick.level, stage: pick.stage, lead: pick.lead, few: pick.few }); }
  }
  function start() {
    keep(); if (teach) return ctx.go('friend', 'card'); if (two) return play(ctx, pair('two', pick));
    const foe = foeFor(pick.a, was.foe); write('quick', { ...mind(), foe });
    play(ctx, newSeries({ way: 'solo', a: pick.a, b: foe, level: pick.level, ease: easeNow(pick.level), lead: [pick.lead, 0], few: pick.few, stage: pick.stage, seed: roll() }));
  }
  show(); here = true; let odd = 0;
  return {
    el, back: '', theme: pick.a, title: two ? `${title}. Player one chooses.` : `${title}. ${nameOf(pick.a)}.`,
    enter() { ctx.stage.run((dt, t) => { odd ^= 1; cells.forEach((c, i) => { if (c.el.dataset.on || (i & 1) === odd) figs[c.k].draw(t + i * 1.3); }); }); }, // the ones nobody has chosen move at half the rate
    key(e) {
      if (e.key === 'Escape' && !more.hidden) { unfold(false); open.focus(); return true; }
      if (e.key === 'Enter' && !e.repeat && !two && document.activeElement === cells.find((c) => c.k === pick.a).el) { ctx.sfx('start'); start(); return true; } // the arrows have chosen already, so Enter means yes
      if (e.key === 'ArrowUp' && more.hidden && document.activeElement?.closest('.sh-foot')) { (cells.find((c) => c.k === (two && side ? pick.b : pick.a)) || cells[0]).el.focus(); return true; } // up from the buttons goes to your fighter, not to whoever stands above
      return false;
    },
  };
}
const pair = (way, p) => newSeries({ way, a: p.a, b: p.b, lead: p.who ? [0, p.lead] : [p.lead, 0], few: p.few, stage: p.stage, seed: roll() });

// ───────────── all there is to read ─────────────
function teachCard(ctx) {
  const was = read('duo', null) || {}, p = { a: is(was.a, 'earth'), b: is(was.b, 'fire'), stage: within(was.stage, -1, 3, -1), lead: within(was.lead, 0, 2, 0), who: within(was.who, 0, 1, 0), few: was.easy !== false }, both = p.a === p.b;
  const own = (k, i) => ink(h('section.sh-own', null, backdrop(), h('h2.sh-h2', null, nameOf(k)), !both && h('span.sh-who', null, i ? 'Player two' : 'Player one'), trick(ctx, k)), k);
  const el = h('div.sh-teachcard', null, backdrop(), h('div.sh-teachcard-in', null, h('header', null, back(ctx, ['friend']), h('h1.sh-sr', null, 'How it works')),
    h('ol.sh-three', null, TEACH.map((t) => h('li', null, h('span', null, t)))), h('div.sh-owns', null, own(p.a, 0), !both && own(p.b, 1)),
    button('Practice round', () => play(ctx, pair('friend', p)), 'sh-go', { 'data-first': true, 'data-sound': 'start' })));
  return { el, back: ['friend'], theme: p.a, title: TEACH.join(' ') };
}
