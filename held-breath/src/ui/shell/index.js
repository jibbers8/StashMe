// The shell: everything around a match. One screen at a time, addressed by the page's #name, over one shared canvas.
import { h, put, arrowNav, focusables } from './dom.js';
import { createSettings, read, write, untouched } from './store.js';
import { loadFace } from './face.js';
import { INKS, ink, KINDS } from './words.js';
import { createStage } from './stage.js';
import { wipe } from './pix.js';
import { titleScreen } from './title.js';
import { selectScreen } from './select.js';
import { fightScreen } from './fight.js';
import { learnScreen } from './learn.js';
import { codexScreen } from './codex.js';
import { theatreScreen } from './theatre.js';
import { replaysScreen } from './replays.js';
import { onlineScreen } from './online.js';
import { settingsScreen } from './settings.js';
import { climbScreen } from './climb.js';
import { fullScreen } from './full.js';
import { quickScreen } from './quick.js';
import { roundScreen, resultScreen, waitingRound, dropSeries } from './rounds.js';
import { firstScreen } from './first.js';

const SCREENS = {
  '': titleScreen, play: selectScreen, two: selectScreen, fight: fightScreen, learn: learnScreen, codex: codexScreen,
  watch: theatreScreen, replays: replaysScreen, online: onlineScreen, settings: settingsScreen, climb: climbScreen,
  full: fullScreen, quick: quickScreen, duo: quickScreen, friend: quickScreen, round: roundScreen, result: resultScreen, first: firstScreen,
};
/** screens that stand one step behind the title: their way back leads to the full game */
const BEHIND = new Set(['play', 'two', 'learn', 'codex']);
/** a series is one step in the browser's history, however many rounds it has: Back leaves it instead of walking through it */
const SERIES = new Set(['fight', 'round', 'result']);

export function startShell(root, { renderer, audio, matchView, net } = {}) {
  root.classList.add('sh'); root.textContent = '';
  const settings = createSettings({ audio, renderer });
  const live = h('div.sh-sr', { role: 'status', 'aria-live': 'polite' }), host = h('div.sh-host'); root.append(host, live);
  document.documentElement.style.setProperty('--sh-face', "Held,'Avenir Next Condensed','Roboto Condensed','Arial Narrow',Impact,system-ui,sans-serif");
  loadFace();

  let cur = null, path = null, at = '', origin = [0.5, 0.5], leaving = [], destroyed = false;
  const ctx = {
    root, renderer, audio, matchView, net, settings, stage: createStage(renderer, root, settings),
    fav: () => { const k = read('fighter', 'water'); return KINDS.includes(k) ? k : 'water'; },
    setFav: (k) => write('fighter', k),
    sfx(name) { try { audio?.ui?.(name); } catch (err) { console.warn(err); } },
    say(t) { live.textContent = ''; setTimeout(() => { live.textContent = t; }, 30); },
    theme(kind) { if (cur) ink(cur.el, kind); ink(root, kind); const m = document.querySelector('meta[name=theme-color]'); if (m) m.content = INKS[kind].field; },
    go, home: () => go(''),
    /** the way back from the present screen */
    out(to = '') { go(...(to === '' && BEHIND.has(at) ? ['full'] : [].concat(to))); },
    /** replaces the #name without rebuilding the screen, for tabs inside one */
    mark(name, arg = '') { path = join(name, arg); setHash(path); },
    /** a new match from the select screen's choices */
    fight(setup) { go('fight', '', setup); },
    watch(replay, opts) { go('watch', '', { replay, ...opts }); },
    calm: () => !settings.get('motion'),
  };
  const join = (n, a) => (a ? n + '/' + a : n);
  function setHash(p, swap) {
    try {
      if (location.hash.slice(1) === p) return; const bare = location.pathname + location.search;
      if (!p) history.replaceState(null, '', bare); else if (swap) history.replaceState(null, '', bare + '#' + p); else location.hash = p;
    } catch { /* sandboxed page: the shell still knows where it is */ }
  }
  function parse() { let p = ''; try { p = decodeURIComponent(location.hash.slice(1)); } catch { /* malformed */ } const i = p.indexOf('/'); return i < 0 ? [p, ''] : [p.slice(0, i), p.slice(i + 1)]; }

  function go(name, arg = '', data = null, swap = false) {
    if (destroyed) return;
    if (!SCREENS[name]) name = '';
    if (!SERIES.has(name) && name !== 'watch') dropSeries();
    const old = cur, was = at; path = join(name, arg); setHash(path, swap || (SERIES.has(name) && SERIES.has(was)));
    let next; at = name;
    try { next = SCREENS[name](ctx, arg, data, name); } catch (err) { console.error(err); next = failed(err); }
    if (next.redirect !== undefined) { const [to, more = ''] = [].concat(next.redirect); at = was; return go(to, more, null, true); }
    old?.leave?.(); ctx.stage.idle();
    cur = next; const el = next.el; el.classList.add('sh-view'); ink(el, next.theme || ctx.fav()); ink(root, next.theme || ctx.fav());
    root.classList.toggle('sh-open', !!next.open); // open screens let the canvas show through
    for (const x of leaving) x.remove(); leaving = [];
    host.append(el);
    if (old) {
      const o = old.el; o.inert = true;
      if (ctx.calm()) o.remove();
      else { // the old screen stays on top while its cells fill with the next colour; then they empty again
        const k = INKS[next.theme || ctx.fav()], from = origin.slice(), c = next.open ? k.deep : k.field; host.append(o); const w = wipe(root, c, from, true); leaving.push(o, w.el);
        w.done.then(() => { if (!w.el.isConnected) return; o.remove(); w.el.remove(); const v = wipe(root, c, from, false); leaving.push(v.el); v.done.then(() => v.el.remove()); });
      }
    }
    next.enter?.();
    const f = el.querySelector('[data-first]') || el.querySelector('h1'); if (f && old) { if (!f.matches('button,a,input')) f.tabIndex = -1; f.focus({ preventScroll: true }); }
    ctx.say(next.title || el.querySelector('h1')?.textContent || 'Held Breath');
  }
  const failed = (err) => ({ el: h('div.sh-page', null, h('div.sh-sheet', null, h('h1.sh-h1', null, 'Something broke'), h('p.sh-lede', null, 'This screen could not open: ' + err.message), h('p', null, h('button.sh-btn', { type: 'button', onclick: () => go('') }, 'Back to the title')))) });

  const onPointer = (e) => { const r = root.getBoundingClientRect(); origin = [(e.clientX - r.left) / (r.width || 1), (e.clientY - r.top) / (r.height || 1)]; };
  const onKey = (e) => {
    if (destroyed || !cur) return;
    if (cur.key?.(e)) { e.preventDefault(); return; }
    if (cur.owns) return; // a match view handles its own keys
    if (e.key === 'Escape' && cur.back !== undefined) { e.preventDefault(); ctx.sfx('back'); ctx.out(cur.back); return; }
    if (e.key === 'Enter' && !e.repeat && !cur.el.contains(document.activeElement)) { const f = cur.el.querySelector('[data-first]'); if (f?.matches('button')) { e.preventDefault(); f.click(); return; } } // nothing is focused yet: Enter means the main thing
    if (arrowNav(cur.el, e)) ctx.sfx('move');
    if (e.key === 'Enter' && document.activeElement) { const r = root.getBoundingClientRect(), b = document.activeElement.getBoundingClientRect(); origin = [(b.left + b.width / 2 - r.left) / (r.width || 1), (b.top + b.height / 2 - r.top) / (r.height || 1)]; }
  };
  const onHash = () => { const [n, a] = parse(); if (join(n, a) !== path) go(n, a); };
  const onClick = (e) => { const b = e.target.closest?.('button,a'); if (b && !b.dataset.quiet && !cur?.owns) ctx.sfx(b.dataset.sound || 'press'); };
  root.addEventListener('pointerdown', onPointer, true); addEventListener('keydown', onKey); addEventListener('hashchange', onHash); root.addEventListener('click', onClick);

  // a page that was closed or reloaded in the middle of a series goes on with it. Somebody who has never been here meets the game first
  const [n, a] = parse(), wait = waitingRound(), fresh = !n && (untouched() || new URLSearchParams(location.search).get('new') === '1');
  if (fresh) go('first', '', null, true); else if (n === 'fight') go(wait ? 'round' : '', '', null, true); else go(n, a);
  return {
    go, ctx, screen: () => path, debug: () => cur?.debug,
    destroy() { destroyed = true; cur?.leave?.(); ctx.stage.destroy(); removeEventListener('keydown', onKey); removeEventListener('hashchange', onHash); root.textContent = ''; },
  };
}
export { focusables, put };
