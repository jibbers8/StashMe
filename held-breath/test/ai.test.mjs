import test from 'node:test';
import assert from 'node:assert/strict';
import { existsSync } from 'node:fs';
import * as S from '../src/sim/index.js';
import { decide, think, likelyMove, explain, observe, newMemory } from '../src/ai/index.js';
import { makeRng, copy } from '../src/ai/util.js';
import { solve } from '../src/ai/search.js';

S.defineObject('t_wall', { mat: 'stone', w: 30, h: 110, hp: 100, solid: true, strikable: true, max: 2 });
S.defineObject('t_shot', { mat: 'stone', w: 14, h: 14, life: 90, hit: () => ({ dmg: 40, stun: 16, kb: [4, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit') });
S.defineFighter('dummy', { name: 'Dummy', moves: [...S.commons(),
  { id: 'jab', name: 'Jab', cat: 'strike', startup: 5, active: 3, recovery: 10, onHit: 9, onBlock: 14, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg: 50, stun: 20, kb: [3, 0] }] },
  { id: 'lift', name: 'Lift', cat: 'strike', startup: 8, active: 4, recovery: 20, onHit: 16, hits: [{ at: [8, 11], box: [28, -80, 50, 90], dmg: 70, stun: 34, kb: [2, -11], launch: 1 }] },
  { id: 'shove', name: 'Shove', cat: 'strike', startup: 8, active: 4, recovery: 20, hits: [{ at: [8, 11], box: [28, -60, 60, 60], dmg: 30, stun: 40, kb: [16, -3], launch: 1, wall: 1 }] },
  { id: 'wall', name: 'Wall', cat: 'element', startup: 10, active: 1, recovery: 14, params: [{ id: 'd', type: 'slider', min: 40, max: 200, def: 80, spot: 1 }], tick(s, f, o, t) { if (t === 10) S.spawn(s, 't_wall', { own: f.i, x: f.x + f.face * f.p.d, y: -55 }); }, ai: { role: 'setup' } },
  { id: 'shot', name: 'Shot', cat: 'element', startup: 12, active: 1, recovery: 16, params: [{ id: 'a', type: 'aim', min: -20, max: 60, def: 0 }], tick(s, f, o, t) { if (t === 12) { const [x, y] = S.aim(f, f.p.a); S.spawn(s, 't_shot', { own: f.i, x: f.x + f.face * 30, y: f.y - 60, vx: x * 9, vy: y * 9 }); } } },
] });
const match = (seed = 1, gap = 0) => { const s = S.createMatch({ a: 'dummy', b: 'dummy', seed }); if (gap) { s.f[0].x = -gap / 2; s.f[1].x = gap / 2; } return s; };
const wild = (s, i, r) => { const L = S.legal(s, i).filter((q) => !q.why), m = L[Math.floor(r() * L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = Math.floor(r() * 361) - 180; p[q.id + 'r'] = Math.floor(r() * 101); } return { m, p, dx: Math.floor(r() * 201) - 100, dy: Math.floor(r() * 201) - 100 }; };
/** plays one game; brain = level, or -1 for a random player */
function game(seed, brains, { sims, check, a = 'dummy', b = 'dummy' } = {}) {
  const s = S.createMatch({ a, b, seed }), r = [makeRng(seed * 31), makeRng(seed * 31 + 7)], mem = [newMemory(), newMemory()], log = [];
  while (!s.over && log.length < 900) {
    const before = check ? JSON.stringify(s) : '';
    const acts = [0, 1].map((i) => (brains[i] < 0 ? wild(s, i, r[i]) : decide(s, i, { level: brains[i], rng: r[i], memory: mem[i], maxSims: sims, onError: (e) => { throw e; } })));
    if (check) { assert.equal(JSON.stringify(s), before, 'the given state is untouched'); for (const i of [0, 1]) check(s, i, acts[i]); }
    const old = S.clone(s), used = S.commit(s, acts); log.push(used); S.run(s); observe(mem[0], old, used, 1); observe(mem[1], old, used, 0);
  }
  return { s, log };
}
const wins = (n, x, y, opt) => { let w = 0; for (let k = 1; k <= n; k++) { const flip = k % 2, { s } = game(k, flip ? [y, x] : [x, y], opt); if (s.win === flip) w++; } return w; };

test('every choice is legal, already in range, and never changes the state it was given', () => {
  for (const level of [0, 1, 2, 3]) {
    const { s } = game(level + 5, [level, level], { sims: 120, check(s, i, a) {
      assert.equal(S.why(s, i, a.m), '', a.m + ' is legal'); const u = S.sanitize(s, i, a); assert.equal(u.m, a.m); assert.deepEqual(u.p, a.p, 'parameters need no fixing');
    } });
    assert.ok(s.over, 'the game ends');
  }
});
test('same rng, same choice', () => {
  const s = match(3, 120); for (const level of [0, 1, 2, 3]) assert.deepEqual(decide(s, 0, { level, rng: 42, maxSims: 200 }), decide(s, 0, { level, rng: 42, maxSims: 200 }));
  assert.equal(S.hash(game(9, [1, 2], { sims: 80 }).s), S.hash(game(9, [1, 2], { sims: 80 }).s));
});
test('it cannot peek at the sim\'s future dice', () => { const s = match(3, 120), q = S.clone(s); q.rng = 999; assert.deepEqual(decide(s, 0, { level: 2, rng: 1 }), decide(q, 0, { level: 2, rng: 1 })); });
test('it varies: one position does not always get one answer', () => { const seen = new Set(); for (let k = 0; k < 24; k++) seen.add(decide(match(1, 70), 0, { level: 2, rng: k, maxSims: 200 }).m); assert.ok(seen.size >= 2, [...seen].join()); });
test('level 1 clearly beats a random player', () => { const w = wins(10, 1, -1, { sims: 120 }); assert.ok(w >= 9, w + ' of 10'); });
test('level 3 clearly beats level 0', () => { const w = wins(8, 3, 0, { sims: 500 }); assert.ok(w >= 7, w + ' of 8'); });
test('a stunned foe gets punished: free damage is taken', () => {
  for (const rng of [5, 6, 7]) {
    const s = match(1, 44); S.playTurn(s, [{ m: 'jab', p: {} }, { m: 'wait', p: { n: 30 } }]); assert.equal(S.modeOf(s, s.f[1]), 'stun'); const hp = s.f[1].hp;
    for (let k = 0; k < 4 && S.ready(s.f[0]) && s.f[1].st === 'hit'; k++) S.playTurn(s, [decide(s, 0, { level: 3, rng }), { m: 'keep' }]);
    assert.ok(hp - s.f[1].hp >= 45, 'took ' + (hp - s.f[1].hp));
  }
});
test('it learns habits: a foe who always guards up close gets grabbed more', () => {
  const share = (memory) => { let p = 0; for (let k = 0; k < 6; k++) { const out = {}; decide(match(1, 56), 0, { level: 3, rng: k, maxSims: 500, memory, out }); out.rows.forEach((q, n) => { if (q.a.m === 'grab') p += out.x[n]; }); } return p / 6; };
  const mem = newMemory(), s = match(1, 56); for (let k = 0; k < 25; k++) observe(mem, s, [null, { m: 'guard', p: { lv: 0, r: 10 }, dx: 0, dy: 0 }], 1);
  const cold = share(newMemory()), warm = share(mem); assert.ok(warm > cold + 0.1, `grab share ${cold.toFixed(2)} then ${warm.toFixed(2)}`);
  assert.equal(likelyMove(s, 1, mem).m, 'guard');
});
test('think keeps to its budget and lets the page breathe', async () => {
  const s = match(4, 100); let last = performance.now(), gap = 0, on = true; (function beat() { const t = performance.now(); gap = Math.max(gap, t - last); last = t; if (on) setImmediate(beat); })();
  const t = performance.now(), a = await think(s, 0, { level: 3, budgetMs: 80, rng: 1 }); const took = performance.now() - t; on = false;
  assert.equal(S.why(s, 0, a.m), ''); assert.ok(took < 160, took + ' ms'); assert.ok(gap < 45, gap + ' ms between beats');
});
test('likelyMove and explain work in every mode', () => {
  const { log } = game(12, [1, 1], { sims: 60 }), s = match(12); let n = 0;
  for (const acts of log) {
    if (n++ % 6 === 0) for (const i of [0, 1]) { const g = likelyMove(s, i); assert.equal(S.why(s, i, g.m), '', g.m); const L = explain(s, i, { maxSims: 120 }); assert.ok(L.length >= 1 && L.length <= 3); for (const q of L) { assert.equal(S.why(s, i, q.id), ''); assert.ok(q.name && q.reason.length > 8 && q.reason.length < 90, q.reason); } }
    S.playTurn(s, acts);
  }
});
test('the matrix solver finds the known mix of a skewed rock-paper-scissors', () => {
  const A = [0, -1, 2, 1, 0, -1, -2, 1, 0], [x, y] = solve(A, A.map((v) => -v), 3, 3, 4000); [0.25, 0.5, 0.25].forEach((v, k) => { assert.ok(Math.abs(x[k] - v) < 0.03, x.join()); assert.ok(Math.abs(y[k] - v) < 0.03, y.join()); });
});
test('copy matches the sim\'s own clone', () => { const { s } = game(2, [0, 0]); s.ev = []; assert.deepEqual(copy(s), S.clone(s)); });

const kinds = []; for (const k of ['earth', 'water', 'fire', 'air']) if (existsSync(new URL('../src/fighters/' + k + '.js', import.meta.url))) { await import('../src/fighters/' + k + '.js'); kinds.push(k); }
test('the real fighters: a full quick game for every pair', { skip: !kinds.length }, () => {
  for (const a of kinds) for (const b of kinds) { const { s } = game(3, [0, 1], { sims: 50, a, b, check(s, i, q) { assert.equal(S.why(s, i, q.m), '', q.m); } }); assert.ok(s.over, a + ' v ' + b); }
});
