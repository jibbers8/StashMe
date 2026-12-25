// A quick series on screen: the card between two rounds, and what it all came to. The rules are in series.js.
import { h, put, button } from './dom.js';
import { ink, nameOf } from './words.js';
import { backdrop, figure } from './parts.js';
import { read, write, saveReplay } from './store.js';
import { encodeReplay } from './code.js';
import * as Q from './series.js';

const NAME = 'series', REST = 4.2; // seconds before the next round begins by itself
let films = []; // the rounds of the present series as replays. They last as long as the page; the list of saved fights keeps them too
const load = () => Q.cleanSeries(read(NAME, null));
/** a series somebody was in the middle of when the page went away */
export const waitingRound = () => { const q = load(); return !!q && q.state !== 'done'; };
export function dropSeries() { films = []; if (read(NAME, null)) write(NAME, null); }

/** what the computer gives, remembered between series */
export const mind = () => { const m = read('quick', null); return m && typeof m === 'object' ? m : {}; };
export const easeNow = (level) => { const m = mind(); return m.level === level ? Math.max(0, Math.min(level + 2, m.ease | 0)) : 0; };

/** begins or goes on with a series */
export function play(ctx, q) {
  if (!q.n) films = []; write(NAME, q); const set = Q.setupOf(q);
  // practice ends when they have seen enough, by a knockout or by leaving it. Either way the real rounds come next
  if (q.state === 'practice') { const on = () => { write(NAME, Q.after(q, {})); ctx.go('round'); }; return ctx.fight({ ...set, onDone: on, onQuit: on }); }
  ctx.fight({ ...set, onDone(replay, r) {
    if (r?.reason === 'forfeit' || r?.reason === 'left') return ctx.go(set.from); // walking away is not a result
    const facts = Q.factsOf(replay), next = Q.after(q, { win: r?.win, facts, stats: r?.stats }); films[q.n] = { replay, set }; write(NAME, next);
    if (!replay.custom) encodeReplay(replay).then((code) => saveReplay({ code, a: replay.a, b: replay.b, stage: replay.stage, win: r?.win, turns: replay.log.length, ticks: r?.state?.tick ?? 0, at: Date.now() })).catch((err) => console.warn(err));
    if (next.state === 'done' && q.way === 'solo') write('quick', { ...mind(), ...Q.handicap(mind(), q.level, Q.winner(next) === 0) });
    ctx.go(next.state === 'done' ? 'result' : 'round');
  } });
}

const marks = (q, i) => h('span.sh-marks-won', { role: 'img', 'aria-label': `${q.won[i]} of ${Q.NEED} rounds won` }, Array.from({ length: Q.NEED }, (_, k) => h('i', { class: k < q.won[i] ? 'on' : '' })));
const kindOf = (q, i) => (i ? q.b : q.a);

// ───────────── between two rounds ─────────────
export function roundScreen(ctx) {
  const q = load(); if (!q) return { redirect: '' }; if (q.state === 'done') return { redirect: 'result' }; if (q.state === 'practice') return { redirect: ['friend', 'card'] };
  const w = q.last?.win ?? -1, taught = q.way === 'friend' && !q.n, back = !taught && films.length < Math.max(1, q.n), who = Q.people(q);
  const title = back ? 'Where you left off' : taught ? 'Now in secret' : w < 0 ? 'Nobody wins' : w === 0 && q.way === 'solo' ? 'Your round' : `${Q.called(q, w)}\u2019s round`;
  const say = back ? 'The round you were in starts again.' : taught ? 'One chooses, the other looks away. First to win two rounds.' : q.last?.say || '';
  const figs = [0, 1].map((i) => figure(ctx, kindOf(q, i), { flip: i === 1 }));
  const half = (i) => ink(h('section.sh-half', { 'data-side': i, 'data-won': i === w || undefined, 'aria-label': `${who[i]}, ${nameOf(kindOf(q, i))}` }, backdrop(), figs[i].art, h('div.sh-half-in', null, h('span.sh-who', null, who[i]), h('span.sh-big', null, nameOf(kindOf(q, i))), marks(q, i))), kindOf(q, i));
  const bar = h('i.sh-count', { 'aria-hidden': 'true' }), next = button([taught || back ? (q.n ? 'Go on' : 'Start') : 'Next round', bar], () => play(ctx, q), 'sh-go', { 'data-first': true, 'data-sound': 'start' });
  const el = h('div.sh-round', null, h('div.sh-halves', null, half(0), half(1)),
    h('footer.sh-round-foot', null, h('div.sh-round-say', null, h('h1.sh-h2', null, title), h('p', null, say)), h('div.sh-row', null, h('button.sh-mini', { type: 'button', 'data-sound': 'back', onclick: () => ctx.go(Q.setupOf(q).from) }, 'Leave'), next)));
  // it goes on by itself, unless there is something to hand over or somebody shows that they want to look
  let left = back || taught ? -1 : REST; const hold = () => { left = -1; bar.hidden = true; }; if (left < 0) hold();
  return {
    el, back: [Q.setupOf(q).from], theme: w < 0 ? q.a : kindOf(q, w), title: `${title}. ${say} ${q.won[0]} to ${q.won[1]}.`,
    enter() {
      el.addEventListener('pointerdown', hold); el.addEventListener('wheel', hold, { passive: true });
      ctx.stage.run((dt, t) => { figs.forEach((f, i) => f.draw(t + i * 1.7)); if (left > 0) { left -= dt; bar.style.setProperty('--left', Math.ceil((left / REST) * 12) / 12); if (left <= 0) { left = -1; play(ctx, q); } } });
    },
    key(e) { if (left > 0 && e.key !== 'Enter' && e.key !== 'Escape') hold(); return false; },
  };
}

// ───────────── the end of a series ─────────────
export function resultScreen(ctx) {
  const q = load(); if (!q || q.state !== 'done') return { redirect: q ? 'round' : '' };
  const w = Q.winner(q), solo = q.way === 'solo', who = Q.people(q), won = solo && w === 0, fig = figure(ctx, kindOf(q, w), { flip: w === 1 }), film = q.best && films[q.best.round];
  const title = won ? 'You win' : `${q.a === q.b && !solo ? who[w] : nameOf(kindOf(q, w))} wins`;
  const more = (make) => () => play(ctx, make(q, (Math.random() * 2 ** 31) | 0, solo ? easeNow(q.level) : 0));
  const side = (i) => h('span.sh-score-side', { 'data-win': i === w || undefined }, h('b', null, nameOf(kindOf(q, i))), h('small', null, who[i]));
  const el = h('div.sh-climb.sh-result', { 'data-side': w }, backdrop(), fig.art, h('div.sh-climb-in', null, h('div.sh-panel.sh-climb-panel', null,
    h('h1.sh-big', null, title),
    h('div.sh-score', { role: 'img', 'aria-label': `${nameOf(q.a)} ${q.won[0]}, ${nameOf(q.b)} ${q.won[1]}` }, side(0), h('strong', null, `${q.won[0]} \u2013 ${q.won[1]}`), side(1)),
    h('ul.sh-said', null, Q.lines(q).map((t) => h('li', null, t))),
    h('div.sh-end-act', null, button('Rematch', more(Q.again), 'sh-go', { 'data-first': true, 'data-sound': 'start' }),
      q.few && button('Now with every move', more(Q.opened), 'sh-ghost', { 'data-sound': 'start' }),
      q.a !== q.b && button('Swap fighters', more(Q.swapped), 'sh-ghost', { 'data-sound': 'start' }),
      film && button('Watch the best moment', () => ctx.watch(film.replay, { setup: film.set, turn: Q.leadIn(q.best), up: { to: ['result'], label: 'Back to the result' } }), 'sh-ghost')),
    h('div.sh-row.sh-end-more', null, h('button.sh-mini', { type: 'button', onclick: () => ctx.go(Q.setupOf(q).from) }, 'Change fighter'), h('button.sh-mini', { type: 'button', onclick: () => ctx.home() }, 'Menu')))));
  return { el, back: '', theme: kindOf(q, w), title: `${title}, ${Math.max(...q.won)} to ${Math.min(...q.won)}.`, enter() { ctx.stage.run((dt, t) => fig.draw(t)); } };
}
