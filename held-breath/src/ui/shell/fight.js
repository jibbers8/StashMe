// Hosts a match view and hands the finished fight to the theatre.
import { h } from './dom.js';
import { WHO, ink } from './words.js';
import { postbox } from './online.js';
import { MODS } from '../../sim/index.js';

/** the rules added to this match, small and out of the way: names that open on a click, and a word when a teaching does its work */
function rulesStrip(ctx, setup, view) {
  const ids = setup.notes || []; const list = h('ul'), word = h('p.sh-word-now', { role: 'status', hidden: true }), el = h('aside.sh-ruleset', { 'aria-label': 'Rules of this fight' }, list, word); let timer = 0, open = '';
  const rows = ids.map((id) => { const name = h('span'), more = h('span.sh-ruleset-n', { hidden: true }, MODS[id].text), b = h('button', { type: 'button', title: MODS[id].text, 'data-quiet': '1', onclick: () => { open = open === id ? '' : id; for (const r of rows) { r.more.hidden = r.id !== open; r.b.setAttribute('aria-expanded', r.id === open ? 'true' : 'false'); } b.blur(); } }, name, more); list.append(h('li', null, b)); return { id, b, name, more }; });
  const look = () => { const s = view()?.state?.(); for (const r of rows) { const now = s && MODS[r.id].now?.(s), t = MODS[r.id].name + (now ? ': ' + now : ''); if (r.name.textContent !== t) r.name.textContent = t; } const box = el.parentNode?.getBoundingClientRect(); let y = 0; for (const q of box ? el.parentNode.querySelectorAll('.mv-tools,.mv-tri') : []) { const r = q.getBoundingClientRect(); if (r.height && r.top - box.top < box.height * 0.3) y = Math.max(y, Math.round(r.bottom - box.top)); } // below whatever the match keeps in that corner
    if (y > 0 && el.tall !== y) { el.tall = y; el.style.top = y + 16 + 'px'; } };
  const every = setInterval(look, 250); look();
  return { el, stop() { clearInterval(every); clearTimeout(timer); el.remove(); }, heard(T) { if (T.phase !== 'end') return; const hits = [...new Set(T.events.filter((e) => e.e === 'mod' || e.e === 'phase').map((e) => e.i + (e.id || 'peak_' + setup.match[e.i ? 'b' : 'a'])))].slice(0, 2); if (!hits.length) return; word.hidden = false; word.textContent = hits.map((q) => `${setup.players[q[0]].title || setup.players[q[0]].name || ''}: ${MODS[q.slice(1)].name}`).join('. '); clearTimeout(timer); timer = setTimeout(() => { word.hidden = true; }, 3200); } };
}

export function fightScreen(ctx, arg, setup) {
  if (!setup?.match || !ctx.matchView) return { redirect: 'play' };
  const area = h('div.sh-fight-area'), S = setup.session;
  const el = h('div.sh-fight', null, h('h1.sh-sr', null, `${[0, 1].map((i) => setup.players[i].title || WHO[setup.match[i ? 'b' : 'a']].name).join(' against ')}`), S?.mode === 'code' && ink(postbox(ctx, S), setup.match[S.me ? 'b' : 'a']), area);
  let view = null, done = false, strip = null;
  return {
    el, open: true, owns: true, theme: setup.match.a,
    enter() {
      if (setup.match.mods && setup.notes) { strip = rulesStrip(ctx, setup, () => view); el.append(strip.el); }
      view = mountMatch(ctx, area, setup, {
        ...(strip ? { onTurn: (T) => strip.heard(T) } : {}),
        onEnd(replay, r) { if (done) return; done = true; if (setup.onDone) return setup.onDone(replay, r); ctx.watch(replay, { setup: S ? { ...setup, session: null, online: true } : setup }); },
        onQuit() { if (done) return; done = true; if (setup.onQuit) return setup.onQuit(); ctx.go(setup.from || 'play'); },
      });
    },
    leave() { done = true; strip?.stop(); try { view?.destroy?.(); } catch (err) { console.warn(err); } try { S?.close?.(); } catch (err) { console.warn(err); } },
  };
}

/** The one place that knows createMatchView's shape. */
export function mountMatch(ctx, root, setup, { onEnd, onQuit, ...more } = {}) {
  const m = setup.match; let view = null;
  const toReplay = (r) => ({ v: 1, a: m.a, b: m.b, seed: m.seed, stage: m.stage, ...(m.mods ? { mods: m.mods } : {}), log: (r?.log || view?.log || []).slice(), names: setup.players.map((p) => p.name || ''), custom: !!r?.custom, win: r?.win, reason: r?.reason });
  view = ctx.matchView(root, {
    match: m, players: setup.players, log: setup.log, renderer: ctx.renderer, audio: ctx.audio, settings: ctx.settings.values, options: { keys: ctx.settings.get('keys'), ...setup.options },
    onEnd: (r) => onEnd?.(toReplay(r), r), onQuit, ...more,
  });
  return view;
}
