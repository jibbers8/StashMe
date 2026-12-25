import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';

// Every pairing under the real turn rules, with random legal choices: a turn always opens again, nothing runs away, and a match
// fed only the returned choices, through JSON, arrives at exactly the same state. Replays and online play rest on this.
const K = ['earth', 'water', 'fire', 'air'];
for (let part = 0; part < 4; part++) test('all pairings replay exactly, part ' + (part + 1), () => {
  let r = 11 + part; const Q = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; }; let shared = 0, turns = 0;
  for (let g = 0; g < 16; g++) {
    const set = { a: K[g % 4], b: K[g >> 2], seed: g + part * 100, stage: g % 4 }, s = S.createMatch(set); let q = S.createMatch(set);
    for (let t = 0; t < 70 && !s.over; t++) {
      if (S.modeOf(s, s.f[0]) === 'free' && S.modeOf(s, s.f[1]) === 'free') shared++;
      const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((z) => !z.why); assert.ok(L.length, 'there is always something to do'); if (Q(14) === 0) return null; const m = L[Q(L.length)].id; return { m, p: S.defaults(s, i, m), dx: Q(3) * 50 - 50, dy: 0, fe: Q(4) === 0 ? 1 : 0 }; });
      const used = S.playTurn(s, acts); turns++; q = JSON.parse(JSON.stringify(q)); S.playTurn(q, JSON.parse(JSON.stringify(used)));
      assert.equal(S.hash(s), S.hash(q), `${set.a} v ${set.b}, seed ${set.seed}, turn ${t}`); assert.ok(S.isOpen(s) || s.over, 'the next turn opens');
      for (const f of s.f) assert.ok(Number.isFinite(f.x + f.y + f.hp) && f.breath >= 0 && f.breath <= S.C.BREATH);
    }
  }
  assert.ok(shared / turns > 0.4, 'most choices are made together: ' + (shared / turns).toFixed(2));
});
