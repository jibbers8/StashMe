// One step behind the title: the game with every move in it, and the places that explain it.
import { h } from './dom.js';
import { page } from './parts.js';

const DOORS = [
  ['play', 'Against the computer', 'Any two fighters, four strengths, and everybody you have beaten on the climb.'],
  ['two', 'Two players', 'On one device, with every move.'],
  ['learn', 'Learn', 'Eight short lessons, a minute each.'],
  ['codex', 'Codex', 'Every move and every rule, to look things up.'],
];
export function fullScreen(ctx) {
  const list = h('ul.sh-lessons.sh-doors', null, DOORS.map(([to, name, what], i) => h('li', null, h('button.sh-lesson-go', { type: 'button', 'data-first': !i || undefined, onclick: () => ctx.go(to) }, h('span.sh-lesson-t', null, name), h('span.sh-lesson-d', null, what)))));
  return { el: page(ctx, 'Full game', { lede: 'The same fighters with all of their moves, and one long fight instead of short rounds.' }, list), back: '', title: 'The full game.' };
}
