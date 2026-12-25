import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { planPace, lookAt, soon, CINE, FLOW } from '../src/ui/match/pace.js';

const act = (s, i, m, p) => ({ m, p: { ...S.defaults(s, i, m), ...p }, dx: 0, dy: 0, fe: 0 });
const near = (x = 30) => { const s = S.createMatch({ a: 'fire', b: 'fire', seed: 3 }); s.f[0].x = -x; s.f[1].x = x; return s; };

test('time slows before a blow, never touches the fight, and covers the whole turn', () => {
  const s = near(); S.commit(s, [act(s, 0, 'f_flint'), act(s, 1, 'wait', { t: 30 })]);
  const h = S.hash(s), p = planPace(s); assert.equal(S.hash(s), h, 'the state is untouched');
  const c = S.clone(s); let n = 0, first = -1; do { S.step(c); if (first < 0 && c.ev.some((e) => e.e === 'hit')) first = n; n++; } while (!S.isOpen(c) && !c.over);
  assert.equal(p.rates.length, n); assert.equal(p.hits[0].n, first); assert.ok(p.rates[first] < CINE.calm, 'slow at the moment of contact');
  assert.ok(p.rates.every((r) => r > 0.03 && r <= 1.2)); assert.ok(p.seconds < CINE.cap + 0.01); assert.ok(lookAt(p, first)); assert.equal(lookAt(p, first + 60), null); assert.ok(soon(p, 0) > 0);
});
test('a turn in which nothing happens stays short, and replays run quicker than play', () => {
  const s = near(400); S.commit(s, [act(s, 0, 'wait', { t: 20 }), act(s, 1, 'wait', { t: 20 })]);
  assert.ok(planPace(s).seconds < 1.2); assert.ok(planPace(s, FLOW).seconds < planPace(s).seconds);
});
