// Online: three ways to reach another person, whichever of them this page can use. All sentences about state come from the
// net module, and everything that arrived from somebody else is shown as plain text.
import { h, put, button, copyText } from './dom.js';
import { page, stepper } from './parts.js';
import { read, write } from './store.js';
import { KINDS, WHO, STAGES, nameOf } from './words.js';

const WAYS = [
  ['room', 'Live', 'You both have the page open right now.'],
  ['db', 'Turn by turn', 'Take a turn, close the page, come back tomorrow.'],
  ['code', 'By message', 'Send short texts to each other in any chat you like.'],
];

export function onlineScreen(ctx) {
  const net = ctx.net, me = { name: '', kind: ctx.fav(), stage: 0, ...read('online', {}) }; if (!KINDS.includes(me.kind)) me.kind = 'water';
  const body = h('div.sh-online'), note = h('p.sh-note', { role: 'status' }); let off = null, session = null, unwatch = [], handed = false;
  const el = page(ctx, 'Online', { lede: 'Play somebody on another machine. Neither of you sees the other\u2019s choice until both are locked in.' }, body);
  if (!net?.capabilities) {
    put(body, h('p.sh-line', null, 'Online play is not part of this copy.'), h('p.sh-gone-note', null, 'You can still fight somebody next to you on one screen, or send each other finished fights as replay codes.'), h('div.sh-row', null, button('Two players', () => ctx.go('duo')), button('Replays', () => ctx.go('replays'), 'sh-ghost')));
    return { el, back: '' };
  }
  const keep = () => write('online', me);
  function lobby() {
    const name = h('input.sh-input', { id: 'sh-name', type: 'text', maxlength: '20', autocomplete: 'nickname', placeholder: 'Your name', value: me.name, oninput: () => { me.name = name.value.trim().slice(0, 20); keep(); } });
    const who = h('strong.sh-h2', null, nameOf(me.kind)), resume = h('div.sh-resume');
    const picks = h('div.sh-four', { role: 'radiogroup', 'aria-label': 'Your fighter' }, KINDS.map((k) => h('button.sh-elem', { type: 'button', role: 'radio', 'aria-checked': k === me.kind ? 'true' : 'false', onclick: (e) => { me.kind = k; keep(); for (const b of picks.children) b.setAttribute('aria-checked', b === e.currentTarget ? 'true' : 'false'); who.textContent = nameOf(k); ctx.setFav(k); ctx.theme(k); } }, WHO[k].element)));
    const ways = WAYS.map(([mode, title, what]) => {
      const state = h('p.sh-way-state'), join = mode === 'code' ? h('textarea.sh-code', { rows: '2', 'aria-label': 'Invite text', placeholder: 'Paste an invite', spellcheck: 'false' }) : h('input.sh-input.sh-input-code', { type: 'text', maxlength: '12', 'aria-label': 'Match code', placeholder: 'Code', autocapitalize: 'characters', autocomplete: 'off', spellcheck: 'false' });
      const host = button(mode === 'code' ? 'Write an invite' : 'Host a match', () => begin(() => net.host({ mode, fighter: me.kind, stage: me.stage, name: me.name || nameOf(me.kind), clock: 0 })));
      const go = h('button.sh-btn.sh-ghost', { type: 'submit' }, 'Join');
      const form = h('form.sh-join', { onsubmit: (e) => { e.preventDefault(); const code = join.value.trim(); if (!code) { join.focus(); return; } begin(() => net.join({ mode, code: mode === 'code' ? code : code.toUpperCase(), fighter: me.kind, name: me.name || nameOf(me.kind) })); } }, join, go);
      const box = h('section.sh-way', null, h('h2.sh-h2', null, title), h('p', null, what), host, form, state);
      box.show = (c) => { const q = c?.[mode] || { state: 'off', text: '' }, on = q.state === 'ready'; box.dataset.state = q.state; host.disabled = go.disabled = join.disabled = !on; state.textContent = on && mode !== 'code' ? '' : q.text || ''; };
      return box;
    });
    put(body, h('div.sh-me', null, h('div.sh-me-name', null, h('label', { for: 'sh-name' }, 'You are'), name), h('div.sh-me-pick', null, who, picks), stepper('Stage, if you host', STAGES.map((s, i) => ({ value: i, label: s.name })), me.stage, (v) => { me.stage = v; keep(); })), resume, h('div.sh-ways', null, ways), note);
    off?.(); off = net.onChange((c) => ways.forEach((w) => w.show(c)));
    Promise.resolve(net.saved?.()).then((list) => {
      if (!list?.length || session) return;
      const line = (q) => `${KINDS.includes(q.fighter) ? nameOf(q.fighter) : 'You'} against ${q.peerName || 'somebody'}${KINDS.includes(q.peerFighter) ? `, ${nameOf(q.peerFighter)}` : ''}. Turn ${(q.turn | 0) + 1}.`;
      put(resume, h('h2.sh-h2', null, 'Unfinished'), h('ul', null, list.slice(0, 5).map((q) => h('li.sh-row', null, h('span', null, line(q), q.old && ' The rules have changed since, so it cannot be finished.'), !q.old && button('Continue', () => begin(() => net.resume(q)), 'sh-small'), h('button.sh-mini', { type: 'button', onclick: async (e) => { const li = e.target.closest('li'); await net.forget(q); li.remove(); } }, 'Forget')))));
    }, () => {});
  }
  function begin(make) {
    note.textContent = ''; try { session = make(); } catch (err) { note.textContent = err.message; return; }
    off?.(); off = null; const text = h('p.sh-line', { role: 'status' }), code = h('div.sh-bigcode'), mail = session.mode === 'code' ? postbox(ctx, session) : null;
    const copy = button('Copy the code', async () => { const ok = await copyText(session.code); copy.textContent = ok ? 'Copied' : 'Read it out to them'; }, 'sh-ghost'); copy.hidden = true;
    put(body, h('div.sh-wait', null, text, code, mail, h('div.sh-row', null, copy, button('Stop', stop, 'sh-ghost'))));
    unwatch.push(session.onStatus((s) => {
      if (s !== session && session) return;
      text.textContent = s.text || ''; const show = s.status === 'waiting' && s.code && s.mode !== 'code'; code.textContent = show ? s.code : ''; copy.hidden = !show;
      if (s.status === 'playing' && !handed) { handed = true; let log = []; try { log = s.link.resume?.() || []; } catch { /* a fresh match */ } ctx.fight({ match: { ...s.match }, players: s.players(), session: s, log, from: 'online' }); }
      if (s.status === 'error') put(body, h('div.sh-wait', null, h('p.sh-line', { role: 'alert' }, s.error?.text || s.text), h('div.sh-row', null, button('Back to Online', () => { session = null; lobby(); }))));
    }));
  }
  function stop() { const s = session; session = null; try { s?.close(); } catch { /* already gone */ } lobby(); }
  lobby();
  return { el, back: '', theme: me.kind, leave() { off?.(); for (const f of unwatch) f?.(); if (session && !handed) try { session.close(); } catch { /* already gone */ } } };
}

/** "Send this, then paste their answer": the strip that carries a match played by message. */
export function postbox(ctx, session) {
  const out = h('div.sh-post-out'), say = h('p.sh-post-say', { role: 'status' }), box = h('textarea.sh-code', { rows: '1', 'aria-label': 'Paste their text', placeholder: 'Paste their text here', spellcheck: 'false' });
  const send = async (e) => { e?.preventDefault(); const t = box.value; if (!t.trim()) return; const r = await session.receive(t); if (r?.ok) box.value = ''; say.textContent = r?.text || (r?.ok ? '' : 'That text did not work. Try copying it again.'); };
  box.addEventListener('paste', () => setTimeout(send, 0));
  const draw = (text) => {
    if (!text) { put(out, h('p', null, 'Nothing to send right now.')); return; }
    const field = h('textarea.sh-code', { rows: '1', readonly: true, 'aria-label': 'Text to send', onfocus: () => field.select() }); field.value = text;
    const b = button('Copy', async () => { if (await copyText(text)) { b.textContent = 'Copied'; setTimeout(() => { b.textContent = 'Copy'; }, 1500); } else { field.focus(); say.textContent = 'Copy the text from the box.'; } }, 'sh-small'); put(out, field, b);
  };
  draw(session.outbox); session.onOutbox?.(draw);
  return h('div.sh-post', null, h('div', null, h('strong', null, 'Send this'), out), h('form', { onsubmit: send }, h('strong', null, 'Then paste their answer'), h('div.sh-post-out', null, box, h('button.sh-btn.sh-small', { type: 'submit' }, 'Read it'))), say);
}
