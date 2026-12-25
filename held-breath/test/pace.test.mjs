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

test('sounds that build up are told the exact moment their move strikes, even through held contact', async () => {
  const { until } = await import('../src/ui/match/pace.js'); const K = ['earth', 'water', 'fire', 'air']; let r = 5, seen = 0, stops = 0; const Q = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let g = 0; g < 24; g++) {
    const s = S.createMatch({ a: K[g % 4], b: K[(g >> 2) % 4], seed: g });
    for (let t = 0; t < 25 && !s.over; t++) {
      S.commit(s, [0, 1].map((i) => { const L = S.legal(s, i).filter((z) => !z.why), m = L[Q(L.length)].id; return { m, p: S.defaults(s, i, m), dx: 0, dy: 0, fe: 0 }; }));
      const plan = planPace(s), want = s.f.map((f) => { const n = f.st === 'move' && f.t === 0 ? S.moveDef(f, f.m).startup : 0; return n > 0 && n < plan.rates.length ? { m: f.m, n, at: until(plan.rates, plan.still, 0, n) } : null; });
      let sec = 0, k = 0; do { const f0 = s.stop > 0; S.step(s); sec += 1 / 60 / plan.rates[k]; if (f0) stops++; k++; for (const w of want) { const f = s.f[want.indexOf(w)]; if (w && !f0 && f.st === 'move' && f.m === w.m && f.t === w.n && !f.fx.frozen) { assert.ok(Math.abs(sec - w.at) < 1e-6, `${w.m}: ${sec.toFixed(3)} against ${w.at.toFixed(3)}`); w.n = -1; seen++; } } } while (!S.isOpen(s) && !s.over && k < 900);
    }
  }
  assert.ok(seen > 200 && stops > 100, `${seen} wind-ups, ${stops} held ticks`);
});
