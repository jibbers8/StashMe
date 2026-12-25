// Hosts a match view and hands the finished fight to the theatre.
import { h } from './dom.js';
import { WHO, ink } from './words.js';
import { postbox } from './online.js';

export function fightScreen(ctx, arg, setup) {
  if (!setup?.match || !ctx.matchView) return { redirect: 'play' };
  const area = h('div.sh-fight-area'), S = setup.session;
  const el = h('div.sh-fight', null, h('h1.sh-sr', null, `${WHO[setup.match.a].name} against ${WHO[setup.match.b].name}`), S?.mode === 'code' && ink(postbox(ctx, S), setup.match[S.me ? 'b' : 'a']), area);
  let view = null, done = false;
  return {
    el, open: true, owns: true, theme: setup.match.a,
    enter() {
      view = mountMatch(ctx, area, setup, {
        onEnd(replay) { if (done) return; done = true; ctx.watch(replay, { setup: S ? { ...setup, session: null, online: true } : setup }); },
        onQuit() { if (done) return; done = true; ctx.go(setup.from || 'play'); },
      });
    },
    leave() { done = true; try { view?.destroy?.(); } catch (err) { console.warn(err); } try { S?.close?.(); } catch (err) { console.warn(err); } },
  };
}

/** The one place that knows createMatchView's shape. */
export function mountMatch(ctx, root, setup, { onEnd, onQuit, ...more } = {}) {
  const m = setup.match; let view = null;
  const toReplay = (r) => ({ v: 1, a: m.a, b: m.b, seed: m.seed, stage: m.stage, log: (r?.log || view?.log || []).slice(), names: setup.players.map((p) => p.name || ''), custom: !!r?.custom, win: r?.win, reason: r?.reason });
  view = ctx.matchView(root, {
    match: m, players: setup.players, log: setup.log, renderer: ctx.renderer, audio: ctx.audio, settings: ctx.settings.values, options: { keys: ctx.settings.get('keys') },
    onEnd: (r) => onEnd?.(toReplay(r), r), onQuit, ...more,
  });
  return view;
}
