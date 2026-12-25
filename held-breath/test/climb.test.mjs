// The climb: who waits where, what carries over, what is earned, and the code that brings it all back.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { decide, STYLES } from '../src/ai/index.js';
import { makeRng } from '../src/ai/util.js';
import { RIVALS, TEMPER, LOOKS } from '../src/ui/shell/rivals.js';
import * as R from '../src/ui/shell/run.js';
import * as P from '../src/ui/shell/progress.js';
import { encodeReplay, decodeReplay } from '../src/ui/shell/code.js';
const KINDS = ['earth', 'water', 'fire', 'air'];

function play(set, turns = 120) { // both sides think as little as possible
  const s = S.createMatch(set.match), rng = makeRng(set.match.seed), log = []; while (!s.over && log.length < turns) log.push(S.playTurn(s, [0, 1].map((i) => (S.modeOf(s, s.f[i]) === 'busy' ? null : decide(s, i, { level: 0, maxSims: 12, style: set.players[i].style, rng })))));
  return { s, log };
}
test('everybody on the mountain is complete and nobody shares a name', () => {
  assert.equal(new Set(RIVALS.map((r) => r.name)).size, RIVALS.length); for (const k of KINDS) { assert.equal(RIVALS.filter((r) => r.kit === k && r.role === 1).length, 3); for (const role of [2, 3]) assert.equal(RIVALS.filter((r) => r.kit === k && r.role === role).length, 1); assert.equal(LOOKS[k].length, 4); }
  for (const r of RIVALS) { assert.ok(STYLES[r.style] && TEMPER[r.style], r.id); for (const f of ['how', 'hello', 'beaten', 'wins']) assert.ok(r[f].length > 4 && r[f].length < 120, `${r.id}.${f} ${r[f].length}`); assert.ok(r.look >= 1 && r.look <= 3 && r.stage >= 0 && r.stage <= 3); }
});
test('personalities show in what they choose', () => {
  const count = (style) => { const c = { n: 0, grab: 0, guard: 0, fe: 0 }; for (let g = 0; g < 5; g++) { const s = S.createMatch({ a: KINDS[g % 4], b: KINDS[(g + 1) % 4], seed: 50 + g }), rng = makeRng(g + 1); for (let t = 0; t < 16 && !s.over; t++) { const acts = [0, 1].map((i) => (S.modeOf(s, s.f[i]) === 'busy' ? null : decide(s, i, { level: 1, maxSims: 30, style: i ? style : undefined, rng }))), a = acts[1]; if (a && S.modeOf(s, s.f[1]) === 'free') { c.n++; c.grab += a.m === 'grab'; c.guard += S.moveDef(s.f[1], a.m).cat === 'guard'; c.fe += !!a.fe; } S.playTurn(s, acts); } } return c; };
  const [patient, reckless, grabber, bluffer] = ['patient', 'reckless', 'grabber', 'bluffer'].map(count), part = (c, k) => c[k] / c.n; assert.ok(part(patient, 'guard') > part(reckless, 'guard') + 0.05, JSON.stringify({ patient, reckless })); assert.ok(part(grabber, 'grab') > part(patient, 'grab') + 0.05, JSON.stringify({ grabber, patient })); assert.ok(part(bluffer, 'fe') > part(patient, 'fe') + 0.05, JSON.stringify({ bluffer, patient }));
});
test('a mountain follows from its seed, differs between seeds, and keeps its shape', () => {
  const seen = new Set(); for (let seed = 1; seed < 160; seed++) for (const kind of KINDS) {
    const run = R.newRun({ seed, kind, tier: seed % 6 }), m = R.mountain(run); assert.deepEqual(m, R.mountain(run)); seen.add(m.map((b) => b.rival.id).join()); assert.equal(new Set(m.map((b) => b.rival.id)).size, 7);
    assert.deepEqual(m.map((b) => b.boss), [0, 0, 0, 1, 0, 0, 2]); assert.notEqual(m[0].rival.kit, kind); assert.notEqual(m[3].rival.kit, m[6].rival.kit); for (let n = 1; n < 7; n++) assert.notEqual(m[n].rival.kit, m[n - 1].rival.kit, `seed ${seed} bout ${n}`);
    const w = m.flatMap((b) => b.w); assert.equal(new Set(w).size, w.length); assert.deepEqual(m.map((b) => b.w.length), run.tier >= 3 ? [1, 1, 1, 0, 2, 2, 0] : [0, 1, 1, 0, 1, 1, 0]); assert.equal(m[6].own[0].startsWith('peak_'), true); assert.equal(m[0].own.length, run.tier >= 2 ? 1 : 0);
  } assert.ok(seen.size > 300, 'different climbs: ' + seen.size);
});
test('offers are three different teachings you can use and do not have', () => {
  for (const kind of KINDS) for (let seed = 1; seed < 60; seed++) { let run = R.newRun({ seed, kind }); while (run.state !== 'done') { run = R.after(run, { win: 0, hp: 300, turns: 20, ticks: 900 }); if (run.state === 'done') break; const o = R.offers(run); assert.equal(new Set(o).size, 3); assert.ok(o.some((id) => S.MODS[id].el === kind) || run.took.filter((id) => S.MODS[id].el).length === 4, 'one of your own'); for (const id of o) assert.ok(S.MODS[id].k === 'teach' && !run.took.includes(id)); assert.equal(R.choose(run, 'flood'), run); run = R.choose(run, o[seed % 3]); } assert.equal(run.took.length, 6); }
});
test('health carries over, rest heals, a draw is fought again, a defeat ends it', () => {
  const run = { ...R.newRun({ seed: 5, kind: 'water' }), hp: 500 }, max = R.fullHp('water'); let q = R.after(run, { win: 0, hp: 200, turns: 30, ticks: 1000 }); assert.equal(q.hp, 200 + Math.round(max * R.mends(0, 0))); assert.equal(q.at, 1); assert.equal(q.state, 'choose'); assert.equal(R.setupOf(R.choose(q, R.offers(q)[0])).match.mods.hp[0], q.hp);
  assert.equal(R.choose(q, null).hp, q.hp + Math.round(max * R.REST)); assert.equal(R.choose(q, null).took.length, 0); assert.ok(R.after({ ...run, tier: 1 }, { win: 0, hp: 200 }).hp < q.hp);
  const d = R.after(run, { win: -1, hp: 0, turns: 9 }); assert.deepEqual([d.at, d.hp, d.state, d.tries], [0, 500, 'card', 1]); assert.notEqual(R.setupOf(d).match.seed, R.setupOf(run).match.seed); q = R.after(run, { win: 1, hp: 0 }); assert.equal(q.state, 'lost');
});
test('a complete climb: seven real fights, every one of them replays from its code', async () => {
  let p = P.cleanProgress(null), run = R.newRun({ seed: 77, kind: 'fire', look: 0, tier: 2 }), news = [], n = 0;
  while (run.state === 'card') {
    const set = R.setupOf(run), foe = R.bout(run).rival, { s, log } = play(set); assert.equal(s.f[1].maxhp, R.bout(run).max); assert.equal(s.f[0].hp <= s.f[0].maxhp, true); assert.equal(set.options.undo, false);
    if (n++ % 3 === 0) { const rep = await decodeReplay(await encodeReplay({ v: 1, ...set.match, log, names: ['You', foe.name] })), q = S.createMatch(rep); for (const t of rep.log) S.playTurn(q, t); assert.equal(S.hash(q), S.hash(s)); }
    run = R.after(run, { win: 0, hp: Math.max(1, s.f[0].hp), turns: log.length, ticks: s.tick }); let x; [p, x] = P.record(p, run, foe.id, true); news.push(...x); assert.deepEqual(P.cleanProgress(JSON.parse(JSON.stringify(p))), { ...p, run: R.cleanRun(run) }); if (run.state === 'choose') run = R.choose(run, R.offers(run)[1]);
  }
  assert.equal(run.state, 'done'); assert.equal(run.at, 7); assert.equal(p.met.length, 7); assert.deepEqual(news.filter((x) => x.t !== 'rival').map((x) => x.t + x.n), ['look1', 'look2', 'tier3']); assert.deepEqual([p.by.fire.tries, p.by.fire.wins, p.by.fire.best, p.by.fire.tier], [1, 1, 7, 3]); assert.equal(P.openTier(p), 3);
});
test('unlocks and the next goal', () => {
  let p = P.cleanProgress(null); assert.equal(P.openTier(p), 0); assert.deepEqual(P.looksOf(p, 'air').map((l) => l.open), [true, false, false, false]); const said = new Set();
  for (let t = 0; t < 6; t++) { said.add(P.nextGoal(p, 'air')); const run = { ...R.newRun({ seed: 3, kind: 'air', tier: t }), at: 7, state: 'done', turns: 200 - t }; [p] = P.record(p, run, 'vane', true); } said.add(P.nextGoal(p, 'air')); assert.ok(said.size >= 5, [...said].join('\n')); assert.ok(P.looksOf(p, 'air').every((l) => l.open)); assert.equal(P.looksOf(p, 'earth')[1].open, false); assert.equal(p.by.air.turns, 195);
  const all = P.cleanProgress({ by: Object.fromEntries(KINDS.map((k) => [k, { tries: 9, wins: 9, best: 7, tier: 6, turns: 90 }])), met: RIVALS.map((r) => r.id) }); assert.match(P.nextGoal(all, 'earth'), /fewer/);
});
test('the progress code brings everything back, is short, and refuses damage', () => {
  assert.deepEqual([...P.TAUGHT].sort(), Object.keys(S.MODS).filter((id) => S.MODS[id].k === 'teach').sort(), 'a new teaching goes at the end of TAUGHT');
  let run = R.newRun({ seed: 123456789, kind: 'earth', look: 2, tier: 4 }); for (let k = 0; k < 5; k++) { run = R.after(run, { win: 0, hp: 411, turns: 33, ticks: 2100 }); run = R.choose(run, R.offers(run)[k % 3]); } const at = R.after(run, { win: 0, hp: 222, turns: 30, ticks: 2000 });
  for (const r of [null, run, at]) { const p = P.cleanProgress({ by: { earth: { tries: 31, wins: 4, best: 7, tier: 3, turns: 211 }, air: { tries: 2, best: 3 } }, met: ['quoin', 'vane', 'pell'], run: r }), code = P.toCode(p); assert.ok(code.length < 100, String(code.length)); assert.deepEqual(P.fromCode(`my progress:\n ${code.slice(0, 20)}\n${code.slice(20)} `), p);
    for (let i = 6; i < code.length; i += 5) assert.throws(() => P.fromCode(code.slice(0, i) + (code[i] === 'A' ? 'B' : 'A') + code.slice(i + 1)), /damaged/); assert.throws(() => P.fromCode(code.slice(0, -4)), /damaged|does not look/); }
  assert.throws(() => P.fromCode('hello'), /does not look/); assert.throws(() => P.fromCode('HBC2-AAAAAAAAAAAAAAAA'), /newer/);
});
test('a climb saved when everybody had more health keeps its share of it', () => { const full = R.fullHp('earth'), q = R.cleanRun({ ...R.newRun({ seed: 3, kind: 'earth' }), hp: full, max: full * 2 }); assert.equal(q.hp, full / 2); assert.equal(q.max, full); });
test('merging keeps the better of both and the climb under way here', () => {
  const a = P.cleanProgress({ by: { earth: { tries: 3, best: 5, turns: 0 } }, met: ['pell'], run: R.newRun({ seed: 9, kind: 'air' }) }), b = P.cleanProgress({ by: { earth: { tries: 1, wins: 1, best: 7, tier: 1, turns: 180 } }, met: ['oske'], run: R.newRun({ seed: 4, kind: 'fire' }) }), m = P.merge(a, b);
  assert.deepEqual(m.by.earth, { tries: 3, wins: 1, best: 7, tier: 1, turns: 180 }); assert.deepEqual(m.met, ['oske', 'pell']); assert.equal(m.run.seed, 9); assert.equal(P.merge({ ...a, run: null }, b).run.seed, 4);
});
test('saving: a refused store says so and still lasts until the page is closed', () => {
  assert.equal(P.save(P.cleanProgress(null)), false, 'there is no storage here at all'); assert.equal(P.keeps(), false); const p = P.cleanProgress({ met: ['wick'] }); P.save(p); assert.deepEqual(P.load(), p);
  const m = new Map(); globalThis.localStorage = { getItem: (k) => (m.has(k) ? m.get(k) : null), setItem: (k, v) => m.set(k, String(v)), removeItem: (k) => m.delete(k) }; assert.equal(P.save(p), true); assert.equal(P.keeps(), true); assert.deepEqual(P.load(), p); assert.equal(m.size, 1);
  m.set('held-breath/1/climb', '{"by":{"fire":{"best":99,"tier":"x"}},"met":["nobody",4],"run":{"kind":"constructor"}}'); assert.deepEqual([P.load().by.fire.best, P.load().met.length, P.load().run], [7, 0, null]); delete globalThis.localStorage;
});
