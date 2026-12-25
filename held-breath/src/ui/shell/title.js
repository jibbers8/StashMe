// Title. The disc of colour is a lung: it swells while the fighters behind it hold still, and sinks when time moves.
import { h } from './dom.js';
import { createScene } from './scene.js';
import { lung, logo, upright } from './pix.js';
import { waiting } from './climb.js';

const MENU = [['duo', 'Two players'], ['online', 'Online'], ['climb', 'Climb'], ['full', 'Full game'], ['replays', 'Replays'], ['settings', 'Settings']];

export function titleScreen(ctx) {
  const link = ([to, label]) => h('li', null, h('button.sh-word', { type: 'button', onclick: () => ctx.go(to) }, label));
  const disc = lung(), name = logo(); let phase = 'in', air = 0, seen = 0;
  const el = h('div.sh-title', { 'data-breath': 'in' },
    disc.el,
    h('div.sh-poster', null,
      h('h1', null, h('span.sh-sr', null, 'Held Breath'), name),
      h('p.sh-tag', null, waiting() || 'Two fighters choose in secret. Then time moves.'),
      h('nav.sh-menu', { 'aria-label': 'Main menu' },
        h('div.sh-start', null, h('button.sh-btn.sh-play', { type: 'button', 'data-first': true, onclick: () => ctx.go('quick') }, 'Play'),
          h('button.sh-btn.sh-ghost', { type: 'button', onclick: () => ctx.go('friend') }, 'Teach a friend')),
        h('ul', null, MENU.map(link)))),
    // drawn by claude.ai when the game is hosted there, nothing anywhere else. The match keeps the whole window to itself
    h('div.sh-platform', null, h('claude-share'), h('claude-comment')));
  let scene = null;
  const layout = () => {
    const w = ctx.root.clientWidth, H = ctx.root.clientHeight, tall = upright(w, H);
    name.fit(tall ? w - (w < 520 ? 34 : 90) : w * 0.45, tall ? H * (w < 520 ? 0.25 : 0.29) : H * (H < 480 ? 0.38 : 0.46)); disc.draw();
    // on a tall screen the fighters stand above the name, wherever it ended up. Beside the lung the canvas hangs off the right
    // edge, so that its middle, where the camera looks, is the middle of what shows
    if (tall) ctx.stage.cover({ bottom: H - (name.getBoundingClientRect().top - ctx.root.getBoundingClientRect().top) });
    else ctx.stage.cover({ left: w * 0.24, right: w * 0.22 }, { left: H < 480 ? '42%' : '34%', top: '0', width: H < 480 ? '80%' : '88%', height: '100%' });
  };
  // the lung fills while time is held and empties when it runs, a step at a time; it also turns its own page now and then
  const breathe = (dt, t) => {
    air = phase === 'in' ? Math.min(1, air + dt / 1.5) : Math.max(0, air - dt / 0.6); const n = Math.floor(t * 7); if (n !== seen) { seen = n; disc.frame(); } disc.breathe(air * air * (3 - 2 * air));
  };
  return {
    el, open: true, title: 'Held Breath',
    enter() {
      disc.set(ctx.fav()); name.set(ctx.fav()); layout(); addEventListener('resize', layout);
      if (!ctx.renderer) return;
      scene = createScene(ctx, { onPhase: (p) => { phase = el.dataset.breath = p; ctx.audio?.hush?.(p === 'in'); }, onPair: (a) => { ctx.theme(a); disc.set(a); name.set(a); } });
      ctx.stage.run((dt, t) => { breathe(dt, t); scene.frame(dt, t); });
      try { ctx.audio?.ambience?.('title'); } catch { /* optional */ }
    },
    leave() { removeEventListener('resize', layout); scene?.stop(); ctx.audio?.hush?.(false); },
  };
}
