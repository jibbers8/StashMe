// Replay codes: they carry the fight, the version of the rules and any added rules, and refuse what they cannot show truthfully.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { pack, unpack, encodeReplay, decodeReplay } from '../src/ui/shell/code.js';
import { Reel } from '../src/ui/shell/reel.js';
import { saveReplay, listReplays, outgrown } from '../src/ui/shell/store.js';
import { decide } from '../src/ai/index.js';

function fight(cfg, turns = 14) { const s = S.createMatch(cfg), log = []; for (let t = 0; t < turns && !s.over; t++) log.push(S.playTurn(s, [0, 1].map((i) => decide(s, i, { level: 0, rng: cfg.seed * 100 + t * 2 + i })))); return { rep: { v: 1, ...cfg, log, names: ['You', 'Computer'] }, hash: S.hash(s) }; }
const end = (rep) => { const s = S.createMatch(rep); for (const t of rep.log) S.playTurn(s, t); return S.hash(s); };
const code = (j) => 'HB1p.' + Buffer.from(JSON.stringify(j)).toString('base64url');

test('an ordinary fight and one with added rules both come back exactly', async () => {
  for (const mods of [undefined, { w: ['flood', 'gale'], p: [['cut', 'f_walk'], ['peak_water']], hp: [500, 0], max: [0, 1100], look: [1, 3] }]) {
    const { rep, hash } = fight({ a: 'fire', b: 'water', seed: 21, stage: 2, ...(mods ? { mods } : {}) }), back = await decodeReplay(await encodeReplay(rep));
    assert.equal(back.rules, S.RULES); assert.deepEqual(back.mods, mods); assert.equal('mods' in back, !!mods); assert.equal(end(back), hash); assert.deepEqual(back.names, rep.names);
    const reel = new Reel(back); reel.seek(reel.length); assert.equal(S.hash(reel.s), S.hash(reel.end)); // the theatre plays them too
  }
});
test('codes from other rules say so', async () => {
  const j = pack(fight({ a: 'air', b: 'earth', seed: 3, stage: 0 }, 5).rep); assert.equal(j[7], S.RULES); assert.ok(unpack(j));
  await assert.rejects(decodeReplay(code(j.slice(0, 7))), (e) => e.old === true && /earlier version/.test(e.message)); // from before codes carried a version
  await assert.rejects(decodeReplay(code([...j.slice(0, 7), S.RULES - 1])), /earlier version/); await assert.rejects(decodeReplay(code([...j.slice(0, 7), S.RULES + 1])), /newer version/);
});
test('added rules from a stranger are checked', async () => {
  const j = pack(fight({ a: 'air', b: 'earth', seed: 3, stage: 0 }, 3).rep), w = (m) => decodeReplay(code([...j, m]));
  await assert.rejects(w([['nonsense'], [[], []]]), /does not know/); await assert.rejects(w([['constructor'], [[], []]]), /does not know/); await assert.rejects(w('x'), /does not describe/);
  const r = await w([['flood'], [['e_pair'], []], [1e9, -5], ['q'], null]); assert.deepEqual(r.mods, { w: ['flood'], p: [[], []], hp: [4000, 0], max: [0, 0], look: [0, 0] }); // an earth teaching on an air fighter is dropped
});
test('saved fights remember their rules', () => {
  saveReplay({ code: 'HB1p.a', a: 'air', b: 'fire', at: 1 }); const l = listReplays(); assert.equal(l[0].rules, S.RULES); assert.equal(outgrown(l[0]), false); assert.equal(outgrown({ code: 'x' }), true);
});
