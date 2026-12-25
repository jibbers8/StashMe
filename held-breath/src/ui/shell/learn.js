// Learn: eight short lessons on the real simulation, in the real match screen. A strip above the fight says one thing at a time.
import { h, put, button } from './dom.js';
import { page, icon, backdrop } from './parts.js';
import { read, write } from './store.js';
import { FIGHTERS, moveDef } from '../../sim/index.js';
import { mountMatch } from './fight.js';
import { LESSONS } from './lessons.js';
import { nameOf } from './words.js';

const doneSet = () => { const l = read('lessons', []); return new Set(Array.isArray(l) ? l : []); };
const markDone = (id) => { const d = doneSet(); d.add(id); write('lessons', [...d]); };

export function learnScreen(ctx, arg) {
  const lesson = LESSONS.find((l) => l.id === arg);
  if (lesson && ctx.matchView && FIGHTERS[lesson.a] && FIGHTERS[lesson.b]) return playLesson(ctx, lesson);
  const have = doneSet(), next = LESSONS.find((l) => !have.has(l.id)) || LESSONS[0];
  const list = h('ul.sh-lessons', null, LESSONS.map((l) => h('li', null, h('button.sh-lesson-go', { type: 'button', 'data-first': l === next ? true : undefined, onclick: () => ctx.go('learn', l.id) },
    h('span.sh-lesson-t', null, l.title), h('span.sh-lesson-d', null, l.blurb), h('span.sh-lesson-s', null, have.has(l.id) ? [icon('check', 2), 'Done'] : l === next ? 'Start here' : '')))));
  return { el: page(ctx, 'Learn', { lede: 'Eight short lessons, a minute each. Nothing is timed, and you can leave whenever you like.' }, list), back: '' };
}

function playLesson(ctx, L) {
  const area = h('div.sh-lesson-area'), say = h('p.sh-coach-t', { role: 'status' }), note = h('p.sh-coach-n', { 'aria-live': 'polite' }), dots = h('div.sh-dots', { 'aria-hidden': 'true' }, L.steps.map(() => h('i')));
  const again = h('button.sh-mini', { type: 'button', onclick: () => begin(sceneOf(at)) }, 'Try again'), skip = h('button.sh-mini', { type: 'button', onclick: () => pass(true) }, 'Skip this');
  const done = h('div.sh-done', { hidden: true });
  const coach = h('div.sh-coach', null, h('button.sh-back', { type: 'button', 'data-sound': 'back', 'aria-label': 'Leave the lesson', onclick: () => ctx.go('learn') }, icon('back', 2), 'Lessons'), h('div.sh-coach-m', null, h('h1.sh-sr', null, L.title), say, note), h('div.sh-coach-r', null, dots, again, skip));
  const el = h('div.sh-lesson', null, coach, area, done);
  let view = null, at = 0, dead = false, timer = 0, moving = false, tries = 0;
  const step = () => L.steps[at];
  /** a step without its own scene carries on in the scene of the step before it */
  const sceneOf = (i) => { while (i > 0 && !L.steps[i].scene) i--; return i; };
  function show(text, tone = '') { note.textContent = text || ''; note.dataset.tone = tone; }
  function talk() { const q = step(); say.textContent = q.say; show(q.more); [...dots.children].forEach((d, i) => { d.className = i < at ? 'on' : i === at ? 'now' : ''; }); again.classList.remove('sh-nudge'); }
  function begin(i) {
    clearTimeout(timer); moving = false; at = i; talk(); view?.destroy?.(); area.textContent = '';
    const q = step();
    view = mountMatch(ctx, area, { match: { a: L.a, b: L.b, seed: 11, stage: L.stage }, players: [{ type: 'human', name: 'You' }, { type: 'ai', level: 0, name: nameOf(L.b) }] }, {
      setup: (s) => { for (const f of s.f) f.spirit = 0; q.scene(s); }, think: async (s) => step().foe?.(s) || { m: 'wait', p: { n: 30 }, dx: 0, dy: 0, fe: 0 },
      onTurn: heard, onEnd: () => { if (!dead && !moving) begin(sceneOf(at)); }, onQuit: () => { if (!dead) ctx.go('learn'); },
    });
  }
  function heard(T) {
    if (dead || moving || T.phase !== 'end') return;
    const q = step(), hit = (i) => T.events.some((e) => e.e === 'hit' && e.i === i), r = q.done?.({ ...T, hit, was: (n) => T.events.some((e) => e.e === n) });
    if (r === true) pass(); else if (typeof r === 'string') { tries++; show(r, 'no'); again.classList.add('sh-nudge'); ctx.sfx('deny'); if (T.state.over) return; }
  }
  function pass(skipped) {
    if (moving && !skipped) return; clearTimeout(timer); moving = true;
    if (!skipped) { show(step().well || 'That is it.', 'yes'); ctx.sfx('confirm'); }
    timer = setTimeout(() => {
      if (dead) return; if (at === L.steps.length - 1) return finish(skipped);
      const n = at + 1; if (L.steps[n].scene || skipped) begin(L.steps[n].scene ? n : jumpTo(n)); else { at = n; moving = false; talk(); }
    }, skipped ? 0 : L.steps[at + 1]?.scene || at === L.steps.length - 1 ? 1500 : 500);
  }
  // skipping into the middle of a scene: play it from the top, there is no way to fake what you did not do
  const jumpTo = (n) => { let k = n; while (k < L.steps.length && !L.steps[k].scene) k++; return k < L.steps.length ? k : sceneOf(n); };
  function finish(skipped) {
    if (!skipped) markDone(L.id); view?.destroy?.(); view = null; area.textContent = '';
    const n = LESSONS[LESSONS.indexOf(L) + 1]; coach.hidden = true;
    put(done, backdrop(), h('div', null, h('h2.sh-big', null, skipped ? 'Skipped' : 'Learned'), h('p.sh-line', null, L.gist), h('div.sh-row', null, n ? button(`Next: ${n.title}`, () => ctx.go('learn', n.id)) : button('Play a fight', () => ctx.go('play')), button('Do it again', () => { done.hidden = true; coach.hidden = false; begin(0); }, 'sh-ghost'), button('All lessons', () => ctx.go('learn'), 'sh-ghost')))); done.hidden = false; done.querySelector('button').focus({ preventScroll: true });
  }
  // point at the control being talked about; the match screen redraws often, so look again a few times a second
  const pointer = setInterval(() => {
    if (dead || !view) return; const q = step(), P = view.peek?.();
    if (q.peek && P && !moving && q.peek(P)) pass();
    const there = !P || (P.editing !== P.me) === !!q.hintGuess, want = there ? q.hint || [] : [], el2 = [...area.querySelectorAll('[data-id]')]; let found = false;
    for (const c of el2) { const on = want.includes(c.dataset.id) && !moving; found ||= on; c.classList.toggle('sh-hint', on); }
    const cat = want[0] && FIGHTERS[L.a] && !found && P ? moveDef({ kind: q.hintGuess ? L.b : L.a }, want[0])?.cat : null;
    for (const t of area.querySelectorAll('[data-g]')) t.classList.toggle('sh-hint', !!cat && t.dataset.g === cat && !moving);
    for (const [sel, flag] of [['.mv-extras > .mv-x:first-child', q.hintFeint], ['.mv-rhead', q.hintGuess && !there]]) for (const t of area.querySelectorAll(sel)) t.classList.toggle('sh-hint', !!flag && !moving && (sel !== '.mv-rhead' || t === [...area.querySelectorAll(sel)][1]));
  }, 220);
  return {
    el, open: true, owns: true, theme: L.a, title: L.title,
    enter() { begin(0); }, leave() { dead = true; clearTimeout(timer); clearInterval(pointer); try { view?.destroy?.(); } catch (err) { console.warn(err); } },
    debug: { at: () => at, view: () => view, moving: () => moving },
  };
}
