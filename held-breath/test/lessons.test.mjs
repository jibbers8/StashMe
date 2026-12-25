// Every lesson can still be finished by doing exactly what it says, on the real simulation.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { LESSONS } from '../src/ui/shell/lessons.js';
import { byName } from '../src/ui/shell/words.js';

const rock = (n) => byName('earth', n).id;
/** what a pupil does: one list of attempts per lesson, 'guess' for the step about the forecast */
const PUPIL = {
  time: [['step', { d: 120 }], ['step', { d: 90 }], ['f_flint']], ghost: ['guess', ['grab'], ['f_flint']], triangle: [['guard'], ['grab'], ['f_flint']],
  tempo: [['wait', { n: 10 }], ['f_lance']], hurt: [['keep', {}, { dx: -100, dy: 0 }], ['brace'], ['rupture']],
  earth: [[rock('Rampart')], [rock('Shatterpalm')], [rock('Freight')]], water: [['w_lash'], ['w_snap'], ['w_lash']], breath: [['f_lance', {}, { fe: 1 }], ['grab'], ['exhale']],
};
export function study(L, plan) {
  let at = 0, s = null; const fresh = () => { s = S.createMatch({ a: L.a, b: L.b, seed: 11, stage: L.stage }); for (const f of s.f) f.spirit = 0; L.steps[at].scene(s); }; fresh(); const notes = [];
  for (const a of plan) {
    const q = L.steps[at]; if (!q) return { at, notes }; let ok = false;
    if (a === 'guess') { ok = true; assert.ok(q.peek({ me: 0, acts: [{ m: 'wait' }, { m: 'guard' }] })); }
    else {
      const open = S.modeOf(s, s.f[0]) !== 'busy'; if (!open) { notes.push('no choice at step ' + at); return { at, notes }; } const why = S.why(s, 0, a[0]); if (why) notes.push(a[0] + ': ' + why);
      const act = { m: a[0], p: { ...S.defaults(s, 0, a[0]), ...(a[1] || {}) }, dx: 0, dy: 0, fe: 0, ...(a[2] || {}) }, them = S.modeOf(s, s.f[1]) === 'busy' ? null : q.foe?.(s) || { m: 'wait', p: { n: 30 }, dx: 0, dy: 0, fe: 0 };
      let events = [], state = s; const used = S.playTurn(s, [act, them], (x) => events.push(...x.ev.map((e) => ({ ...e })))); const r = q.done({ state, used, events, phase: 'end', hit: (i) => events.some((e) => e.e === 'hit' && e.i === i), was: (n) => events.some((e) => e.e === n) });
      if (r === true) ok = true; else notes.push(`${at}: ${r || 'not yet'}`);
    }
    if (ok) { at++; if (L.steps[at]?.scene) fresh(); }
  }
  return { at, notes };
}
test('the lesson about tempo forgives a wait that is a little off', () => { for (const n of [6, 8, 12, 15]) { const r = study(LESSONS.find((l) => l.id === 'tempo'), [['wait', { n }], ['f_lance']]); assert.equal(r.at, 2, n + ': ' + r.notes.join(' | ')); } });
for (const L of LESSONS) test(`lesson: ${L.title}`, () => { const r = study(L, PUPIL[L.id]); assert.equal(r.at, L.steps.length, r.notes.join(' | ')); assert.ok(r.notes.every((n) => /not yet$/.test(n)), r.notes.join(' | ')); });
