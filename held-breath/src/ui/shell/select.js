// The fight card: two corners meeting in the middle. The corner you are choosing for opens up; the other waits, folded.
import { h, put, button, sharp } from './dom.js';
import { read, write } from './store.js';
import { KINDS, WHO, LEVELS, STAGES, ink, nameOf, byName } from './words.js';
import { back, stepper, backdrop } from './parts.js';
import { load, looksOf, hasLook } from './progress.js';
import { rival, TEMPER, fightsLike } from './rivals.js';

export function selectScreen(ctx, arg, data, route) {
  const two = route === 'two';
  const was = read('card', {}), pick = { a: KINDS.includes(was.a) ? was.a : ctx.fav(), b: KINDS.includes(was.b) ? was.b : 'fire', level: was.level ?? 1, stage: was.stage ?? 0 };
  if (data) Object.assign(pick, data);
  // what the climb has earned: people to call and colours to wear
  const earned = load(), known = two ? [] : earned.met.map(rival), foe = () => known.find((r) => r.id === pick.foe) || null;
  pick.foe = was.foe; if (!foe()) pick.foe = ''; else pick.b = foe().kit;
  pick.la = hasLook(earned, pick.a, was.la) ? was.la : 0; pick.lb = hasLook(earned, pick.b, was.lb) ? was.lb : 0;
  const lookAt = (i) => (i ? (foe() ? foe().look : pick.lb) : pick.la);
  let side = 0;
  const who = two ? ['Player one', 'Player two'] : ['You', 'Computer'];
  const corners = [0, 1].map(corner);
  function corner(i) {
    const key = i ? 'b' : 'a', name = h('h2.sh-big'), body = h('div.sh-tale'), looks = h('div.sh-looks'), art = h('canvas.sh-portrait', { 'aria-hidden': 'true' });
    const tabs = h('div.sh-four', { role: 'radiogroup', 'aria-label': who[i] + ': element' }, KINDS.map((k) => h('button.sh-elem', { type: 'button', role: 'radio', 'data-k': k, 'data-first': !i && k === pick.a ? true : undefined, onclick: () => { pick[key] = k; pick[i ? 'lb' : 'la'] = 0; if (i && foe() && foe().kit !== k) { pick.foe = ''; caller.set(''); } open(i); show(); } }, WHO[k].element)));
    const el = h('section.sh-corner', { 'data-side': i, 'aria-label': who[i], onpointerdown: () => open(i), onfocusin: () => open(i) }, backdrop(), art,
      h('div.sh-corner-in', null, h('p.sh-who', null, who[i]), name, tabs, looks, body));
    // small screens stand the figure on top of the panel, so the panel's height has to be known
    const fit = () => { const t = body.offsetHeight; if (t !== el.tall) { el.tall = t; el.style.setProperty('--tale', t + 'px'); } sharp(art); };
    return { el, art, fit, show() {
      const k = pick[key], w = WHO[k], x = i ? foe() : null; ink(el, k); name.textContent = x ? x.name : nameOf(k); name.classList.toggle('sh-long', !!x);
      const mine = x ? [] : looksOf(earned, k).filter((l) => l.open);
      put(looks, mine.length > 1 && h('div.sh-choice', { role: 'radiogroup', 'aria-label': `${who[i]}: colours` }, mine.map((l) => h('button.sh-pick', { type: 'button', role: 'radio', 'aria-checked': l.n === lookAt(i) ? 'true' : 'false', onclick: () => { pick[i ? 'lb' : 'la'] = l.n; show(); looks.querySelector('[aria-checked=true]')?.focus(); } }, l.name))));
      for (const t of tabs.children) { const on = t.dataset.k === k; t.setAttribute('aria-checked', on ? 'true' : 'false'); }
      put(body, h('p.sh-line', null, x ? `${fightsLike(x)}. ${TEMPER[x.style]}.` : w.line), h('div.sh-extra', null, h('p.sh-about', null, x ? x.how : w.about),
        h('dl.sh-facts', null, h('div', null, h('dt', null, 'Owns'), h('dd', null, w.owns)), h('div', null, h('dt', null, 'Plays'), h('dd', null, w.play.toLowerCase())), h('div', null, h('dt', null, 'Learning'), h('dd', null, w.hard.toLowerCase()))),
        h('ul.sh-sigs', null, w.sig.map((n) => { const m = byName(k, n), c = h('canvas.sh-sig-art', { width: 96, height: 72, 'aria-hidden': 'true' }); if (m) requestAnimationFrame(() => { sharp(c); try { ctx.renderer?.thumb?.(c, k, m.id); } catch (err) { console.warn(err); } }); return h('li', { title: m?.desc || '' }, c, h('span', null, n)); }))));
    } };
  }
  const caller = known.length > 0 && stepper('Opponent', [{ value: '', label: 'Computer' }, ...known.map((r) => ({ value: r.id, label: r.name }))], pick.foe, (v) => { pick.foe = v; if (foe()) pick.b = foe().kit; open(1); show(); });
  const level = stepper(known.length ? 'Strength' : 'Opponent', LEVELS.map((l, i) => ({ value: i, label: l.name, note: l.about })), pick.level, (v) => { pick.level = v; keep(); });
  const stage = stepper('Stage', STAGES.map((s, i) => ({ value: i, label: s.name })), pick.stage, (v) => { pick.stage = v; keep(); });
  const el = h('div.sh-card', { 'data-side': 0 }, h('h1.sh-sr', null, two ? 'Two players: choose fighters' : 'Choose fighters'),
    h('div.sh-corners', null, corners.map((c) => c.el)),
    h('footer.sh-foot', null, back(ctx), h('div.sh-foot-mid', null, caller, !two && level, stage), button('Fight', start, 'sh-go', { 'data-sound': 'start' })));
  const keep = () => write('card', pick);
  function open(i) { if (side === i) return; side = i; el.dataset.side = i; }
  function show() { for (const c of corners) c.show(); keep(); ctx.setFav(pick.a); }
  function start() {
    keep(); const x = foe(), look = [lookAt(0), lookAt(1)];
    ctx.fight({
      match: { a: pick.a, b: pick.b, seed: (Math.random() * 2 ** 31) | 0, stage: pick.stage, ...(look[0] || look[1] ? { mods: { look } } : {}) },
      players: [{ type: 'human', name: two ? 'Player one' : 'You' }, two ? { type: 'human', name: 'Player two' } : { type: 'ai', level: pick.level, name: x ? x.name : LEVELS[pick.level].name, ...(x ? { title: x.name, style: x.style } : {}) }],
      from: route, level: pick.level,
    });
  }
  show();
  return {
    el, back: ['full'], theme: pick.a, title: two ? 'Two players. Choose fighters.' : 'Choose fighters.',
    enter() { ctx.stage.run((dt, t) => { corners.forEach((c, i) => { c.fit(); try { ctx.renderer?.portrait?.(c.art, i ? pick.b : pick.a, { t: t + i * 1.7, flip: !!i, look: lookAt(i) }); } catch (err) { console.warn(err); ctx.stage.idle(); } }); }); },
  };
}
