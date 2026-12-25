// The replay theatre. The fight you just had, with all the thinking cut out: a title card, two black bars, and no interface at
// all until it is over. Then every tool for looking closer.
import { h, put, button, clock, secs, copyText } from './dom.js';
import { icon, backdrop } from './parts.js';
import { Reel } from './reel.js';
import { encodeReplay } from './code.js';
import { saveReplay } from './store.js';
import { canRecord, recordClip, saver, saveFile } from './clip.js';
import { INKS, ink, nameOf, LEVELS } from './words.js';
import { clone } from '../../sim/index.js';

const SPEEDS = ['film', 0.5, 1, 2], speedName = (v) => (v === 'film' ? 'Cinematic' : v + '\u00d7');

export function theatreScreen(ctx, arg, data) {
  if (!data?.replay) {
    if (!arg) return { redirect: 'replays' };
    // a shared link: #watch/HB1d....
    const el = h('div.sh-page', null, h('div.sh-sheet', null, h('h1.sh-h1', null, 'Opening the fight'), h('p.sh-lede', { role: 'status' }, 'One moment.')));
    import('./code.js').then((m) => m.decodeReplay(arg)).then((rep) => ctx.go('watch', '', { replay: rep, code: arg, from: 'replays' }), (err) => { el.querySelector('h1').textContent = 'That link is not a fight'; el.querySelector('p').textContent = err.message; el.querySelector('.sh-sheet').append(button('Go to replays', () => ctx.go('replays'))); });
    return { el, back: '' };
  }
  const rep = data.replay, reel = new Reel(rep), R = ctx.renderer, setup = data.setup, kinds = [rep.a, rep.b];
  const named = (i) => nameOf(kinds[i]) + (rep.a === rep.b ? (i ? ', right' : ', left') : '');
  // a fight that ended early has its result from the match, not from the film
  const win = reel.over ? reel.end.win : rep.win ?? reel.end.win, winner = win === 0 || win === 1 ? win : -1, tone = winner < 0 ? rep.a : kinds[winner];
  let playing = true, speed = ctx.settings?.get?.('speed') === 'film' ? 'film' : 1, acc = 0, loop = false, cinema = true, code = data.code || '', rec = null, ended = false, holdEnd = 0, bill = 0, stopped = false;

  // ───────── the picture's furniture ─────────
  const half = (i) => ink(h('div.sh-bill-half', null, backdrop(), h('span.sh-bill-name', null, nameOf(kinds[i])), h('span.sh-bill-who', null, setup?.players?.[i]?.name || rep.names?.[i] || '')), kinds[i]);
  const card = h('div.sh-bill', { 'aria-hidden': 'true' }, half(0), half(1));
  const title = winner < 0 ? (reel.over ? 'Nobody wins' : 'Unfinished fight') : `${named(winner).split(',')[0]} wins${rep.reason === 'forfeit' && !reel.over ? ' by forfeit' : ''}`;
  const sum = `${reel.turns.length} ${reel.turns.length === 1 ? 'turn' : 'turns'} of thinking, ${secs(reel.fightTicks)} of fighting.${reel.stats.best > 2 ? ` Longest combo: ${reel.stats.best} hits.` : ''}`;
  const verdict = h('div.sh-verdict', null, h('h1.sh-verdict-t', null, title), h('p.sh-verdict-n', null, sum));
  const skip = h('button.sh-skip', { type: 'button', onclick: reveal }, 'Show controls');

  // ───────── the deck ─────────
  const pct = (t) => (100 * t) / Math.max(1, reel.length);
  const marks = h('div.sh-marks', { 'aria-hidden': 'true' }, reel.turns.map((t) => h('i.sh-mk-turn', { style: { left: pct(t) + '%' } })), reel.hits.map((q) => h('i.sh-mk-hit', { style: { left: pct(q.t) + '%', height: Math.min(100, 34 + q.dmg * 0.55) + '%', background: INKS[kinds[1 - q.i]].field } })));
  const fill = h('div.sh-fill', { 'aria-hidden': 'true' });
  const range = h('input.sh-scrub', { type: 'range', min: '0', max: String(reel.length), step: '1', value: '0', 'aria-label': 'Position in the fight', oninput: () => { playing = false; go(+range.value); }, onkeydown: (e) => { if (e.key.startsWith('Arrow')) { e.preventDefault(); nudge(e); } } });
  const time = h('span.sh-time'), turnLabel = h('span.sh-turnno');
  const bPlay = h('button.sh-tool.sh-tool-play', { type: 'button', onclick: () => toggle() });
  const tool = (ic, label, fn) => h('button.sh-tool', { type: 'button', 'aria-label': label, title: label, onclick: fn }, icon(ic, 3));
  const bLoop = h('button.sh-tool', { type: 'button', 'aria-label': 'Loop', title: 'Loop', 'aria-pressed': 'false', onclick: () => { loop = !loop; bLoop.setAttribute('aria-pressed', loop ? 'true' : 'false'); } }, icon('loop', 3));
  const bSpeed = SPEEDS.map((v) => h('button.sh-speed', { type: 'button', 'aria-pressed': v === speed ? 'true' : 'false', 'aria-label': v === 'film' ? 'Cinematic speed' : `Speed ${v} times`, onclick: () => setSpeed(v) }, speedName(v)));
  const note = h('p.sh-deck-note', { role: 'status' });
  const extra = h('div.sh-deck-extra');
  const bTake = button('Take over from here', takeOver, 'sh-ghost'), bCopy = button('Copy replay code', copy, 'sh-ghost'), bRec = canRecord(ctx.stage.canvas) ? button('Record clip', record, 'sh-ghost') : null;
  const up = data.up || (setup?.from === 'climb' ? { to: ['climb'], label: 'Back to the climb' } : null), again = setup && !up ? button('Rematch', () => ctx.fight({ ...setup, match: { ...setup.match, seed: (Math.random() * 2 ** 31) | 0 } }), '', { 'data-sound': 'start' }) : null;
  const deck = h('div.sh-deck', null,
    h('div.sh-track', null, marks, fill, range),
    h('div.sh-tools', null, h('div.sh-tools-l', null, tool('turnB', 'Previous turn', () => jump(-1)), tool('stepB', 'Back one frame', () => frame(-1)), bPlay, tool('stepF', 'Forward one frame', () => frame(1)), tool('turnF', 'Next turn', () => jump(1)), bLoop),
      h('div.sh-tools-m', null, turnLabel, time), h('div.sh-speeds', { role: 'group', 'aria-label': 'Speed' }, bSpeed)),
    extra, note,
    h('div.sh-deck-act', null, again, button(up ? up.label : setup ? 'Change fighters' : 'Back to replays', () => ctx.go(...(up ? up.to : [setup ? setup.from || 'play' : 'replays'])), again ? 'sh-ghost' : ''), !rep.custom && [bTake, bCopy], bRec, button('Title', () => ctx.go(''), 'sh-ghost')));
  const el = h('div.sh-theatre', { 'data-mode': 'cinema', 'data-bill': '1' }, h('div.sh-lb.sh-lb-t', { 'aria-hidden': 'true' }), h('div.sh-lb.sh-lb-b', { 'aria-hidden': 'true' }), h('div.sh-tap', { onclick: () => (cinema ? reveal() : toggle()), 'aria-hidden': 'true' }), card, verdict, skip, deck);

  // with the tools out, the picture moves up to sit on top of them instead of playing behind them
  const seat = () => { if (stopped) return; const m = el.dataset.mode, bar = m === 'cinema' ? el.firstChild.offsetHeight : 0; ctx.stage.cover(m === 'deck' ? { bottom: Math.min(deck.offsetHeight, ctx.root.clientHeight - 160) } : { top: bar, bottom: bar }); };
  const sizer = typeof ResizeObserver === 'function' ? new ResizeObserver(seat) : null;

  // ───────── time ─────────
  const pulse = (s, committed) => {
    for (const e of s.ev) { try { ctx.audio?.event?.(e, s); } catch (err) { console.warn(err); } }
    try { R?.step?.(s, committed); } catch (err) { console.warn(err); }
  };
  function tick(sound = true) { if (speed === 'film' && reel.s.tick % 4 === 0) ctx.audio?.speed?.(reel.paceSoon); reel.prev = clone(reel.s); return reel.tick(sound ? pulse : (s) => R?.step?.(s)); }
  function go(t) { ended = false; acc = 0; reel.seek(t, (s, how) => { if (how === 'reset') R?.reset?.(s); else R?.step?.(s); }); el.dataset.end = ''; hud(); }
  function frame(d) { playing = false; if (d > 0) { ended = false; tick(); acc = 0; hud(); } else go(reel.s.tick - 1); }
  function jump(d) { const T = reel.turns, n = reel.turn; go(d > 0 ? T[Math.min(T.length - 1, n + 1)] ?? 0 : T[Math.max(0, reel.s.tick - T[n] > 12 ? n : n - 1)] ?? 0); }
  function nudge(e) { const d = e.key === 'ArrowRight' || e.key === 'ArrowUp' ? 1 : -1; e.shiftKey ? jump(d) : frame(d); }
  function toggle(v = !playing) { if (v && reel.s.tick >= reel.length) go(0); playing = v; hud(); }
  function setSpeed(v) { speed = v; ctx.audio?.speed?.(v === 'film' ? reel.paceSoon : v); bSpeed.forEach((b, i) => b.setAttribute('aria-pressed', SPEEDS[i] === v ? 'true' : 'false')); }
  function hud() {
    const t = reel.s.tick; range.value = String(t); fill.style.width = pct(t) + '%';
    range.setAttribute('aria-valuetext', `${clock(t)}, turn ${reel.turn + 1} of ${reel.turns.length}`);
    time.textContent = `${clock(t)} / ${clock(reel.length)}`; turnLabel.textContent = `Turn ${reel.turn + 1} of ${reel.turns.length}`;
    if (bPlay.dataset.on !== String(playing)) { bPlay.dataset.on = String(playing); put(bPlay, icon(playing ? 'pause' : 'play', 3)); bPlay.setAttribute('aria-label', playing ? 'Pause' : 'Play'); }
    bTake.disabled = !!reel.s.over || !!rec;
  }
  function reveal() { if (rec) return; if (bill < BILL) { raise(); } cinema = false; el.dataset.mode = 'deck'; seat(); hud(); bPlay.focus({ preventScroll: true }); }
  function begin() { if (data.turn > 0) { go(reel.turns[Math.min(reel.turns.length - 1, data.turn)] ?? 0); data.turn = 0; } } // straight to the moment somebody asked for
  function raise() { bill = BILL; card.classList.add('sh-gone'); el.dataset.bill = ''; }
  const BILL = ctx.calm() ? 0.9 : 1.5;

  function loopFrame(dt, t) {
    if (stopped) return;
    if (bill < BILL) { bill += dt; if (bill >= BILL) raise(); }
    else if (playing) {
      acc += dt * 60 * (speed === 'film' ? reel.pace : speed) * (R?.timeScale ?? 1); let n = 0; // the renderer stretches time after the last blow
      while (acc >= 1 && n++ < 12) {
        acc--;
        if (!tick()) {
          acc = 0; if (rec) { finishClip(); break; } if (loop) { go(0); playing = true; break; }
          playing = false; ended = true; el.dataset.end = '1'; if (cinema) { holdEnd = 0.01; } break;
        }
      }
      if (n >= 12) acc = 0; if (!cinema) hud();
    }
    // the winner is named while the loser is still settling, then the tools arrive
    if (cinema && reel.over && reel.s.tick >= reel.fightTicks + 34) el.dataset.end = '1';
    if (holdEnd && (holdEnd += dt) > (ctx.calm() ? 0.2 : 0.9)) { holdEnd = 0; reveal(); }
    try { R?.draw?.(reel.s, reel.prev, playing ? Math.min(1, acc) : 1, { t, cinema: true }); } catch (err) { console.error(err); stopped = true; }
  }

  // ───────── what you can do with it ─────────
  function takeOver() {
    playing = false; hud(); const n = reel.turn, prefix = rep.log.slice(0, n);
    const as = (i) => button(named(i), () => ctx.fight({
      match: { a: rep.a, b: rep.b, seed: rep.seed, stage: rep.stage, ...(rep.mods ? { mods: rep.mods } : {}) }, log: prefix, from: 'play', level: setup?.level ?? 1,
      players: [0, 1].map((k) => (k === i ? { type: 'human', name: 'You' } : { type: 'ai', level: setup?.level ?? 1, name: LEVELS[setup?.level ?? 1].name })),
    }), 'sh-ghost');
    put(extra, h('p', null, `Fight on from the start of turn ${n + 1}. Who are you?`), h('div.sh-row', null, as(0), as(1), h('button.sh-mini', { type: 'button', onclick: () => { put(extra); bTake.focus(); } }, 'Never mind')));
    extra.querySelector('button').focus();
  }
  async function getCode() { if (!code) code = await encodeReplay(rep); return code; }
  async function copy() {
    const c = await getCode();
    if (await copyText(c)) { note.textContent = `Copied. The whole fight is ${c.length} characters long.`; return; }
    const box = h('textarea.sh-code', { rows: '3', readonly: true, 'aria-label': 'Replay code' }); box.value = c; put(extra, h('p', null, 'This page may not use the clipboard. Copy the code from here.'), box); box.focus(); box.select();
  }
  function record() {
    put(extra); note.textContent = ''; go(0); ended = false; setSpeed(1); loop = false; el.dataset.mode = 'record'; seat(); // full size first, then film it
    try { R?.draw?.(reel.s, reel.prev, 1, { t: performance.now() / 1000, cinema: true }); rec = recordClip(ctx.stage.canvas, ctx.audio); } catch (err) { rec = null; el.dataset.mode = 'deck'; seat(); note.textContent = 'This browser would not start a recording: ' + err.message; return; }
    playing = true; hud();
    put(skip, 'Stop recording'); skip.onclick = (e) => { e.stopImmediatePropagation(); finishClip(); };
  }
  async function finishClip() {
    if (!rec || rec.done) return; const r = rec; rec.done = true; playing = false; note.textContent = 'Putting the clip together.'; el.dataset.mode = 'deck'; seat();
    let blob = null; try { blob = await r.stop(); } catch (err) { console.warn(err); } rec = null; skip.onclick = null; put(skip, 'Show controls'); hud();
    if (!blob || blob.size < 1000) { note.textContent = 'The recording came out empty. This browser may not allow it here.'; return; }
    let place = null; saver().then((d) => { place = d; });
    note.textContent = ''; const url = URL.createObjectURL(blob), ext = blob.type.includes('mp4') ? 'mp4' : 'webm', file = `held-breath-${nameOf(rep.a)}-${nameOf(rep.b)}.${ext}`.toLowerCase(), msg = h('p', null, `${(blob.size / 1e6).toFixed(1)} MB, ${secs(reel.length)}.`);
    const save = h('a.sh-btn', { href: url, download: file, onclick: async (e) => { if (!place) return; e.preventDefault(); const how = await saveFile(place, blob, file); if (how === 'link') { const a = h('a', { href: url, download: file }); document.body.append(a); a.click(); a.remove(); msg.textContent = 'If no file arrived, downloads are blocked here. Open the menu on the video to save it.'; } else msg.textContent = how === 'saved' ? 'Saved.' : 'Not saved.'; } }, 'Save video');
    put(extra, h('div.sh-clip', null, h('video', { src: url, controls: true, loop: true, playsinline: true }), h('div', null, msg, h('div.sh-row', null, save, h('button.sh-mini', { type: 'button', onclick: () => { put(extra); URL.revokeObjectURL(url); } }, 'Discard')))));
    save.focus({ preventScroll: true });
  }
  if (setup && !data.code && !rep.custom) getCode().then((c) => saveReplay({ code: c, a: rep.a, b: rep.b, stage: rep.stage, win: winner < 0 && !reel.over ? -1 : win, turns: reel.turns.length, ticks: reel.fightTicks, at: Date.now() })).catch((err) => console.warn(err));

  return {
    el, open: true, theme: tone, back: up ? up.to : [setup ? setup.from || 'play' : 'replays'], title: `Replay. ${named(0)} against ${named(1)}.`,
    enter() { R?.reset?.(reel.s); begin(); try { ctx.audio?.ahead?.((n) => reel.due(n, speed)); ctx.audio?.hush?.(false); ctx.audio?.ambience?.(rep.stage); } catch { /* optional */ } hud(); seat(); sizer?.observe(deck); sizer?.observe(ctx.root); ctx.stage.run(loopFrame); },
    leave() { stopped = true; sizer?.disconnect(); ctx.audio?.speed?.(1); ctx.audio?.ahead?.(null); if (rec) { rec.cancel(); rec = null; } },
    key(e) {
      if (/^(TEXTAREA|SELECT)$/.test(document.activeElement?.tagName)) return false;
      if (rec) { if (e.key === 'Escape') { finishClip(); return true; } return false; }
      if (cinema) { if (['Shift', 'Control', 'Alt', 'Meta', 'Tab'].includes(e.key)) return false; reveal(); return true; }
      if (e.key === ' ' || e.key === 'k') { if (document.activeElement?.matches?.('button:not(.sh-tool),a')) return false; toggle(); return true; }
      if (e.key === ',') { frame(-1); return true; } if (e.key === '.') { frame(1); return true; }
      if (e.key === '[') { jump(-1); return true; } if (e.key === ']') { jump(1); return true; }
      if (e.key === 'l') { bLoop.click(); return true; }
      const n = ['1', '2', '3', '4'].indexOf(e.key); if (n >= 0) { setSpeed(SPEEDS[n]); return true; }
      return false;
    },
  };
}
