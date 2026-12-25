// The parts of the match screen that decide something without drawing it: aiming by itself, who beat whom, what gets said out loud.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { keyParam, presets, tune, handParams, highOf, canAim } from '../src/ui/match/auto.js';
import { relation, createLedger } from '../src/ui/match/drama.js';
const KINDS = ['earth', 'water', 'fire', 'air'], act = (s, i, m, p = {}) => ({ m, p: { ...S.defaults(s, i, m), ...p }, dx: 0, dy: 0, fe: 0 });
const mk = (a, b, gap, seed = 5) => { const s = S.createMatch({ a, b, seed, stage: 0 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; return s; };
const run = (g) => { let q, n = 0; do q = g.next(); while (!q.done && n++ < 5000); assert.ok(q.done, 'it comes to an end'); return q.value; };
const worth = (s, a, b) => { const q = S.clone(s), hp = q.f.map((f) => f.hp); S.playTurn(q, [a, b]); for (let n = 0; n < 60 && !q.over; n++) S.step(q); return hp[1] - q.f[1].hp - (hp[0] - q.f[0].hp); };

test('one setting at most stays in view, and every answer to it is legal', () => {
  for (const k of KINDS) for (const gap of [60, 200]) { const s = mk(k, 'earth', gap); for (const m of S.allMoves(s.f[0])) { const q = keyParam(m); if (!q) continue; assert.ok(m.params.includes(q), m.id); if (q.type === 'choice' || q.type === 'toggle') continue; const L = presets(s, 0, m, q) || []; for (const [label, v] of L) { assert.ok(label.length < 14, label); assert.ok(v >= (q.min ?? -180) && v <= (q.max ?? 180), `${m.id} ${label} ${v}`); } } }
});
test('by hand, every direction and every place can be reached: beside the cards or on the stage', () => {
  for (const k of KINDS) { const s = mk(k, 'earth', 160); for (const m of S.allMoves(s.f[0])) {
    const L = handParams(m), up = highOf(m), pulled = (q) => q.type === 'aim' || q.spot || q === up; assert.deepEqual(L, m.params.filter((q) => L.includes(q)), 'in the order of the move'); assert.ok(L.length === Math.min(2, m.params.length) || L.length === m.params.length, m.id);
    for (const q of m.params) if ((q.type === 'choice' || q.type === 'toggle') && !L.includes(q)) assert.fail(`${m.id}: ${q.name} is nowhere to be seen`);
    if (up) assert.ok(m.params.some((q) => q.spot) && up.min < up.max && !pulled({}), m.id);
    if (canAim(m) && !S.why(s, 0, m.id)) run(tune(s, 0, act(s, 0, m.id), act(s, 1, 'wait', { n: 20 })));
  } }
});
test('a move that aims itself is not worse than the settings it started with', () => {
  let better = 0, worse = 0, total = 0;
  for (const k of KINDS) for (const gap of [70, 180, 320]) { const s = mk(k, 'water', gap), foe = act(s, 1, 'wait', { n: 30 }); for (const m of S.allMoves(s.f[0])) { if (m.hidden || S.why(s, 0, m.id)) continue; const a = act(s, 0, m.id), g = tune(s, 0, a, foe); if (!g) continue; const was = JSON.stringify(a), p = run(g); assert.equal(JSON.stringify(a), was, 'the choice itself is left alone'); if (!p) continue; total++; const d = worth(s, { ...a, p: { ...a.p, ...p } }, foe) - worth(s, a, foe); if (d > 0) better++; else if (d < 0) worse++; } }
  assert.ok(better > 5 && worse <= better / 5, `better ${better}, worse ${worse} of ${total}`);
});
test('the reveal only says that one beat the other when that is what happens', () => {
  const see = (gap, a, b) => { const s = mk('fire', 'earth', gap), before = S.clone(s), used = S.commit(s, [act(s, 0, a), act(s, 1, b)]); return relation(before, s, used); };
  assert.deepEqual([see(70, 'f_flint', 'grab').win, see(40, 'grab', 'guard').win, see(70, 'f_lance', 'guard').win], [0, 0, 1]); assert.match(see(70, 'f_lance', 'guard').text, /^Guard beats strike$/);
  assert.equal(see(400, 'f_flint', 'grab').win, -1, 'too far away: nobody beats anybody'); assert.equal(see(70, 'f_flint', 'e_gravel').win, -1); assert.equal(see(70, 'step', 'guard').text, '');
});
test('the ledger praises a guess only when it came true and paid', () => {
  const play = (a, b, guess, gap = 70) => { const s = mk('fire', 'earth', gap), L = createLedger(), used = S.commit(s, [act(s, 0, a), act(s, 1, b)]), said = []; L.begin(used, [guess, null], s); do { S.step(s); for (const e of s.ev) { const w = L.hear(e, s); if (w) said.push(w.text); } } while (!S.isOpen(s) && !s.over); return { said, st: L.stats[0] }; };
  assert.deepEqual(play('f_flint', 'grab', 'grab').said, ['Called it']); assert.equal(play('f_flint', 'grab', 'grab').st.reads, 1); assert.ok(!play('f_flint', 'grab', 'guard').said.includes('Called it')); assert.equal(play('f_flint', 'grab', 'guard').st.reads, 0);
  assert.equal(play('f_flint', 'grab', 'grab', 420).st.reads, 0, 'right, but nothing came of it'); assert.ok(play('f_flint', 'grab', null).st.best > 0);
  const L = createLedger(), v = L.save(); v[0].reads = 4; L.load(v); assert.equal(L.stats[0].reads, 4);
});
