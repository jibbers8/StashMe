// Saved fights, and the box where a friend's code goes.
import { h, put, button, clock, copyText } from './dom.js';
import { page } from './parts.js';
import { listReplays, dropReplay, outgrown } from './store.js';
import { decodeReplay } from './code.js';
import { ink, nameOf, KINDS } from './words.js';

const when = (at) => { const d = Math.max(0, Date.now() - at) / 6e4; return d < 2 ? 'just now' : d < 60 ? Math.round(d) + ' minutes ago' : d < 60 * 36 ? Math.round(d / 60) + ' hours ago' : Math.round(d / 1440) + ' days ago'; };

export function replaysScreen(ctx) {
  const list = h('ul.sh-reels'), note = h('p.sh-note', { role: 'status' }), box = h('textarea.sh-code', { rows: '3', id: 'sh-import', spellcheck: 'false', autocapitalize: 'off', autocomplete: 'off', placeholder: 'HB1d.' });
  async function open(code) { try { const rep = await decodeReplay(code); ctx.watch(rep, { code, from: 'replays' }); } catch (err) { note.textContent = err.message; box.focus(); } }
  function draw() {
    const all = listReplays().sort((x, y) => outgrown(x) - outgrown(y)), old = all.filter(outgrown);
    put(list, all.length ? all.map((r) => {
      if (!KINDS.includes(r.a) || !KINDS.includes(r.b)) return null;
      const them = typeof r.foe === 'string' ? r.foe : nameOf(r.b), say = `${nameOf(r.a)} against ${them}`, won = r.win === 2 ? 'Nobody won' : r.win === 0 ? `${nameOf(r.a)} won` : r.win === 1 ? `${them} won` : 'Unfinished';
      if (outgrown(r)) return h('li.sh-reel.sh-reel-old', null, h('p.sh-reel-info', null, `${say}, ${when(r.at)}. ${won}. The rules have changed since, so it can no longer be shown the way it happened.`), h('div.sh-reel-act', null, h('button.sh-mini', { type: 'button', onclick: () => { dropReplay(r.code); draw(); } }, 'Forget'), r === old[0] && old.length > 1 && h('button.sh-mini', { type: 'button', onclick: () => { for (const q of old) dropReplay(q.code); draw(); } }, `Forget all ${old.length} old ones`)));
      const copy = h('button.sh-mini', { type: 'button', onclick: async () => { const ok = await copyText(r.code); if (ok) { copy.textContent = 'Copied'; setTimeout(() => { copy.textContent = 'Copy code'; }, 1600); } else { box.value = r.code; box.focus(); box.select(); note.textContent = 'This page may not use the clipboard. The code is in the box, ready to copy.'; } } }, 'Copy code');
      return h('li.sh-reel', null, h('button.sh-reel-go', { type: 'button', 'aria-label': `Watch ${say}`, onclick: () => open(r.code) }, ink(h('span.sh-reel-half', null, nameOf(r.a)), r.a), ink(h('span.sh-reel-half', null, nameOf(r.b)), r.b)),
        h('p.sh-reel-info', null, `${won}, ${r.turns} turns, ${clock(r.ticks)}, ${when(r.at)}`), h('div.sh-reel-act', null, copy, h('button.sh-mini', { type: 'button', onclick: () => { dropReplay(r.code); draw(); } }, 'Forget')));
    }) : h('li.sh-empty', null, 'Every fight you finish is kept here, the last twenty of them. Finish one and it will be waiting.'));
  }
  draw();
  const el = page(ctx, 'Replays', { lede: 'A replay code holds a whole fight in one line of text. Paste one here, or watch your own again.' },
    h('form.sh-import', { onsubmit: (e) => { e.preventDefault(); if (box.value.trim()) open(box.value); else { note.textContent = 'Paste a code first.'; box.focus(); } } }, h('label.sh-h2', { for: 'sh-import' }, 'Open a code'), box, h('div.sh-row', null, h('button.sh-btn', { type: 'submit' }, 'Watch it'), note)),
    h('h2.sh-h2', null, 'Your last fights'), list);
  return { el, back: '' };
}
