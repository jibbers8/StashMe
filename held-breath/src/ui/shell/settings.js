// Settings: each change applies at once and is remembered.
import { h, put, button } from './dom.js';
import { page, choice, toggle } from './parts.js';

export const KEYS = [
  ['commit', 'Lock in your move', ['Enter']], ['clear', 'Undo or go back', ['Escape']], ['swap', 'Set what the opponent might do', ['Tab']],
  ['feint', 'Feint', ['f']], ['restart', 'Restart the forecast', ['v']], ['help', 'Explain this screen', ['h']],
];
export const keyName = (k) => ({ ' ': 'Space', Escape: 'Esc', ArrowLeft: 'Left', ArrowRight: 'Right', ArrowUp: 'Up', ArrowDown: 'Down' }[k] || (k.length === 1 ? k.toUpperCase() : k));

export function settingsScreen(ctx) {
  const S = ctx.settings, box = h('div.sh-settings');
  const slider = (k, label) => {
    const out = h('output', null, S.get(k)), id = 'sh-' + k;
    return h('div.sh-field-row', null, h('label', { for: id }, label), h('input.sh-range', { id, type: 'range', min: '0', max: '100', step: '5', value: String(S.get(k)), oninput: (e) => { const v = +e.target.value; e.target.style.setProperty('--v', v + '%'); out.textContent = v; S.set(k, v); }, onchange: () => ctx.sfx('press'), style: { '--v': S.get(k) + '%' } }), out);
  };
  const row = (label, ctl) => h('div.sh-field-row', null, h('span', null, label), ctl);
  function draw() {
    put(box,
      h('section', null, h('h2.sh-h2', null, 'Sound'), slider('master', 'Everything'), slider('sfx', 'Fight'), slider('music', 'Ambience')),
      h('section', null, h('h2.sh-h2', null, 'Fight'),
        row('Playback speed', choice('Playback speed', ['film', 0.4, 0.6, 1, 1.5, 2].map((v) => ({ value: v, label: v === 'film' ? 'Cinematic' : v + '\u00d7' })), S.get('speed'), (v) => S.set('speed', v))),
        toggle('Show the forecast', S.get('forecast'), (v) => S.set('forecast', v), 'The pale preview of what may happen. Off is harder.'),
        toggle('Suggest moves', S.get('hints') !== false, (v) => S.set('hints', v), 'Up to three ideas at the front of the row, each with a reason.'),
        toggle('Show exact numbers', !!S.get('numbers'), (v) => S.set('numbers', v), 'Times counted in ticks, 60 to a second, instead of words.')),
      h('section', null, h('h2.sh-h2', null, 'Comfort'),
        row('Text size', choice('Text size', [[100, 'Normal'], [115, 'Large'], [130, 'Largest']].map(([v, l]) => ({ value: v, label: l })), S.get('text'), (v) => S.set('text', v))),
        toggle('Softer flashes', !S.get('flashes'), (v) => S.set('flashes', !v), 'Bright bursts are dimmed and the screen never blinks.'),
        toggle('Less motion', !S.get('motion'), (v) => S.set('motion', !v), 'No camera shake, and screens change without sweeping.')),
      h('section', null, h('h2.sh-h2', null, 'Keys'), KEYS.map(keyRow), h('p.sh-note', null, 'Arrow keys move between controls everywhere. Choose a key to change it, then press the new one.')),
      h('div.sh-row', null, button('Play the introduction again', () => ctx.go('first'), 'sh-ghost'), button('Put everything back', () => { S.reset(); draw(); ctx.say('Settings are back to how they started.'); }, 'sh-ghost')));
  }
  let grab = null;
  function keyRow([id, label, dflt]) {
    const cur = () => S.get('keys')[id] || dflt[0], b = h('button.sh-key', { type: 'button', 'aria-label': `${label}: ${keyName(cur())}. Change`, onclick: () => { grab?.stop(); b.textContent = 'Press a key'; grab = { b, stop() { b.textContent = keyName(cur()); grab = null; }, take(k) { S.set('keys', { ...S.get('keys'), [id]: k }); this.stop(); } }; }, onblur: () => grab?.b === b && grab.stop() }, keyName(cur()));
    return h('div.sh-field-row', null, h('span', null, label), b);
  }
  draw();
  const el = page(ctx, 'Settings', {}, box);
  return { el, back: '', key(e) { if (!grab) return false; if (['Shift', 'Control', 'Alt', 'Meta'].includes(e.key)) return true; if (e.key === 'Escape') grab.stop(); else grab.take(e.key); return true; } };
}
