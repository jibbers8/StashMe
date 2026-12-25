// Pause menu and the one-page explanation of how a turn works.
import { h, icon } from './dom.js';

const KEYS = (n, g) => [[n('commit'), 'Commit'], [n('swap'), 'Switch between your move and your guess'], [g.join(' '), 'Strikes, Element, Movement, Defence, Supers'], ['1 to 9, arrows', 'Pick a move'], ['J L', 'First setting down, up'], ['K I', 'Second setting down, up'], ['Shift', 'Bigger steps, or no snapping on the stage'], ['A', 'Aim for me, this once'], ['D', 'More: every setting, the timeline, Feint and Sway'], [n('feint'), 'Feint'], ['S', 'Sway'], [n('restart'), 'Restart the forecast'], ['Space', 'Pause the forecast, or hurry playback'], [', .', 'Slower, faster'], ['Z', 'Take back a turn (against the computer)'], [n('clear'), 'Go back, or open the menu'], [n('help'), 'This page']];
export function createMenu(root, a) {
  const box = h('div', { class: 'mv-menu', role: 'dialog', 'aria-modal': 'true', 'aria-label': 'Menu', hidden: true }); root.append(box);
  let page = 'main', from = null;
  const btn = (text, fn, o = {}) => h('button', { type: 'button', class: 'mv-mbtn' + (o.quiet ? ' quiet' : ''), disabled: o.off, onclick: fn }, o.icon ? icon(o.icon, 2) : null, h('span', { text }));
  const seg = (label, opts, cur, fn) => h('div', { class: 'mv-mset' }, h('span', { text: label }), h('div', { class: 'mv-opts', role: 'radiogroup', 'aria-label': label }, opts.map(([t, v]) => h('button', { type: 'button', role: 'radio', 'aria-checked': v === cur ? 'true' : 'false', class: 'mv-opt' + (v === cur ? ' on' : ''), onclick: () => { fn(v); draw(); } }, t))));
  const pages = {
    main: () => [h('h2', { text: a.online ? 'Menu' : 'Paused' }), a.online ? h('p', { text: 'The other player is still there: this does not stop the match.' }) : null,
      btn(a.online ? 'Back to the match' : 'Resume', close, { icon: 'play' }), a.canUndo() ? btn('Take back the last turn', () => { close(); a.undo(); }, { icon: 'back' }) : null, btn('How a turn works', () => go('help'), { icon: 'help' }),
      seg('Playback speed', a.speeds.map((s) => [a.speedName(s), s]), a.prefs.speed, a.setSpeed),
      a.replay ? null : seg('While I am recovering', [['Offer Exhale', true], ['Just wait', false]], a.prefs.askLate !== false, (v) => { a.prefs.askLate = v; a.savePrefs(); }),
      a.replay ? null : seg('Suggested moves', [['Show', true], ['Hide', false]], a.prefs.hints !== false, (v) => a.setOpt('hints', v)),
      a.replay ? null : seg('Aiming', [['By hand', 'hand'], ['Aim for me', 'auto']], a.prefs.aim || 'hand', (v) => a.setOpt('aim', v)),
      seg('Exact numbers and every gauge', [['Off', false], ['On', true]], !!a.prefs.numbers, (v) => a.setOpt('numbers', v)),
      a.replay ? btn('Leave the replay', () => { close(); a.leave(); }, { quiet: 1 }) : a.series ? btn('Leave', () => { close(); a.forfeit(); }, { quiet: 1 }) : btn('Forfeit', () => go('quit'), { quiet: 1 })],
    quit: () => [h('h2', { text: 'Forfeit this fight?' }), h('p', { text: 'It counts as a loss, and you still get the replay up to here.' }), btn('Forfeit', () => { close(); a.forfeit(); }), btn('Keep fighting', () => go('main'), { quiet: 1 })],
    help: () => [h('h2', { text: 'How a turn works' }),
      h('ol', { class: 'mv-how' }, ['Time is stopped. Both of you choose a move in secret, then commit.', 'Time runs until somebody can act again, then stops. Whoever is nearly ready chooses too: that move waits, and begins the moment the body allows, unless a blow lands first.', 'The pale figures show what happens if your guess about the other player is right. Press Change to try another guess.', 'Strikes beat throws. Throws beat guard. Guard beats strikes.', 'Cards with a reason on them are ideas for this very moment. They are safe to try, not always the best.'].map((t) => h('li', { text: t }))),
      h('div', { class: 'mv-legend' }, [['queue', 'Waiting: the chosen move has not begun'], ['startup', 'Winding up: cannot hurt yet'], ['active', 'Dangerous: touching this hurts'], ['recovery', 'Recovering: open to attack'], ['guard', 'Guarding']].map(([k, t]) => h('div', {}, h('i', { class: 'mv-b ' + k }), h('span', { text: t })))),
      h('div', { class: 'mv-keys' }, KEYS(a.keyName, a.groupKeys()).map(([k, t]) => h('div', { class: 'mv-key' }, h('span', {}, k.split(' ').map((c) => (c === 'to' || c.length > 6 ? c + ' ' : h('kbd', { text: c.replace(/,$/, (m) => (c === ',' ? ',' : '')) })))), h('span', { text: t })))), btn('Got it', close)],
  };
  function draw() { box.replaceChildren(h('div', { class: 'mv-mbox ' + page }, pages[page]())); }
  function go(p) { page = p; draw(); box.querySelector('button').focus({ preventScroll: true }); }
  function close() { if (box.hidden) return; box.hidden = true; a.onClose(); if (from && from.isConnected) from.focus({ preventScroll: true }); }
  box.addEventListener('pointerdown', (e) => { if (e.target === box) close(); });
  box.addEventListener('keydown', (e) => { // keep Tab inside the dialog
    if (e.key !== 'Tab') return; const f = [...box.querySelectorAll('button:not(:disabled)')], k = f.indexOf(document.activeElement); e.preventDefault(); e.stopPropagation(); f[(k + (e.shiftKey ? -1 : 1) + f.length) % f.length].focus();
  });
  return { open(p = 'main') { from = document.activeElement; box.hidden = false; a.sfx('ui', 'open'); go(p); }, close, back() { if (page === 'main' || page === 'help') close(); else go('main'); }, get isOpen() { return !box.hidden; } };
}
