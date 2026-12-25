// The first minute of the game. No title, no menu, no page to read: a fight that explains itself while it is being won.
// What happens in it is in intro.js. This puts it on the screen, says the last word, and opens the door to the rest.
import { h, put, button } from './dom.js';
import { icon } from '../match/dom.js';
import { write, read } from './store.js';
import { mountMatch } from './fight.js';
import { createIntro, scene, MATCH } from './intro.js';

export function firstScreen(ctx) {
  if (!ctx.matchView) return { redirect: '' };
  const area = h('div.sh-first-area'), end = h('div.sh-first-end', { hidden: true, role: 'dialog', 'aria-modal': 'true', 'aria-label': 'The end of your first fight' });
  const skip = h('button.sh-mini.sh-first-skip', { type: 'button', 'data-sound': 'back', onclick: () => leave('') }, 'Skip');
  const el = h('div.sh-first', null, area, skip, end);
  let view = null, dead = false, intro = null;
  const leave = (to, arg) => { write('met', 1); ctx.go(to, arg); };
  function begin() {
    end.hidden = true; skip.hidden = false; view?.destroy?.(); area.textContent = ''; intro = createIntro();
    view = mountMatch(ctx, area, { match: { ...MATCH, mods: { w: ['quick'] } }, players: [{ type: 'human', name: 'You' }, { type: 'ai', level: 0, name: 'Dolmen' }], options: { teach: (s) => intro.plan(s), stamps: true, undo: false, detail: false, aim: 'auto', introTitle: 'Your first fight', introText: 'You are Vesk. That is Dolmen. Hit them.' } }, {
      setup: scene, think: async (s) => intro.foe(s), // null: Dolmen thinks for themselves
      onTurn: (T) => { if (T.phase === 'end') intro.heard(T); },
      onEnd: (r) => { if (!dead) over(r?.win === 0); }, onQuit: () => { if (!dead) leave(''); },
    });
  }
  function over(won) {
    write('met', 1); view?.destroy?.(); view = null; skip.hidden = true; const row = (a, verb, b, ia, ib) => h('li', null, icon(ia, 3), h('b.sh-big', null, a), h('span', null, verb), icon(ib, 3), h('b.sh-big', null, b));
    put(end, h('div.sh-first-in', null,
      h('h1.sh-big', { tabindex: '-1' }, won ? 'You can play this' : 'So close'),
      h('p.sh-line', null, won ? 'That was the whole game. Choose in secret, breathe, find out who guessed right.' : 'That was the whole game, and it was not on your side this time.'),
      h('ul.sh-first-rules', null, row('Strike', 'beats', 'Throw', 'fist', 'hand'), row('Throw', 'beats', 'Guard', 'hand', 'ward'), row('Guard', 'beats', 'Strike', 'ward', 'fist')),
      h('div.sh-row', null, won ? null : button('Try that again', begin, 'sh-go'), button('Play a quick duel', () => leave('quick'), won ? 'sh-go' : 'sh-ghost', { 'data-first': true }), button('Play a friend here', () => leave('duo'), 'sh-ghost'), button('Main menu', () => leave(''), 'sh-ghost'))));
    end.hidden = false; end.querySelector('.sh-go').focus({ preventScroll: true }); ctx.sfx(won ? 'confirm' : 'press');
  }
  return { el, open: true, owns: true, theme: 'fire', title: 'Your first fight', enter: begin, leave() { dead = true; try { view?.destroy?.(); } catch (err) { console.warn(err); } }, debug: { view: () => view, intro: () => intro, again: begin, met: () => read('met', 0) } };
}
