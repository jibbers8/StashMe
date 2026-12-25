// Quick series: the score, the seeds, a new place every round, the handicap, and sentences that are true.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import * as Q from '../src/ui/shell/series.js';
import { fullHp } from '../src/ui/shell/run.js';
import { encodeReplay, decodeReplay } from '../src/ui/shell/code.js';
const K = Q.KINDS, fresh = (o) => Q.newSeries({ way: 'solo', a: 'fire', b: 'earth', level: 1, seed: 77, ...o }), win = (q, ...w) => w.reduce((x, i) => Q.after(x, { win: i }), q);

/** a round between two people who press anything that is allowed */
function brawl(q, dice = 5) {
  const set = Q.setupOf(q), s = S.createMatch(set.match), log = []; let r = dice; const roll = (n) => { r = (r * 48271) % 0x7fffffff; return r % n; };
  while (!s.over && log.length < 400) log.push(S.playTurn(s, [0, 1].map((i) => { if (S.modeOf(s, s.f[i]) === 'busy') return null; const l = S.legal(s, i).filter((m) => !m.why); if (!l.length) return null; const m = l[roll(l.length)].id; return { m, p: S.defaults(s, i, m), dx: 0, dy: 0, fe: 0 }; })));
  return { s, rep: { ...set.match, log } };
}
test('first to win two, and a round nobody won counts for nobody', () => {
  let q = fresh(); assert.deepEqual([q.state, q.won, q.n], ['round', [0, 0], 0]); q = win(q, 0); assert.deepEqual([q.state, q.won, q.n, q.last.win], ['round', [1, 0], 1, 0]);
  q = win(q, 2); assert.deepEqual([q.state, q.won, q.n, q.last.win], ['round', [1, 0], 2, -1]); q = win(q, 1); assert.deepEqual([q.state, q.won], ['round', [1, 1]]); assert.equal(Q.winner(q), -1);
  q = win(q, 1); assert.deepEqual([q.state, q.won, q.n], ['done', [1, 2], 4]); assert.equal(Q.winner(q), 1); assert.equal(Q.after(q, { win: 0 }), q, 'nothing comes after the end'); assert.equal(win(fresh(), 0, 0).state, 'done');
});
test('every round has its own seed, follows from the one before, and moves on to the next place', () => {
  for (const seed of [0, 1, -5, 77, 2 ** 31 - 2, 2 ** 31, 4e9]) { const seen = new Set(); let x = Q.nextSeed(seed); for (let n = 0; n < 300; n++) { assert.ok(Number.isInteger(x) && x > 0 && x < 2 ** 31, `${seed} ${x}`); seen.add(x); x = Q.nextSeed(x); } assert.equal(seen.size, 300); }
  let q = fresh(); const a = Q.setupOf(q).match, b = Q.setupOf(win(q, 0)).match; assert.notEqual(a.seed, b.seed); assert.deepEqual(Q.setupOf(win(fresh(), 1)).match.seed, b.seed); assert.equal(a.stage, 0); assert.equal(b.stage, 1); q = fresh({ stage: 3 }); assert.equal(Q.setupOf(win(q, 0)).match.stage, 3); assert.equal(Q.placeOf({ ...fresh({ b: 'air' }), n: 2 }), 1);
});
test('the match gets the quick rule, the score so far, and the right people', () => {
  const q = win(fresh(), 1), set = Q.setupOf(q); assert.deepEqual(set.match.mods, { w: ['quick', 'all'] }); assert.deepEqual(Q.setupOf(fresh({ few: true })).match.mods, { w: ['quick'] }); assert.deepEqual(set.options.rounds, { need: 2, won: [0, 1], n: 2 }); assert.deepEqual(set.players.map((p) => p.type), ['human', 'ai']); assert.equal(set.players[1].level, 1); assert.ok(S.isQuick(S.createMatch(set.match)));
  const two = Q.setupOf(fresh({ way: 'two' })); assert.deepEqual(two.players.map((p) => p.type), ['human', 'human']); assert.equal(two.options.open, undefined);
});
test('teaching starts in the open, does not count, and then goes on in secret', () => {
  let q = fresh({ way: 'friend' }); const set = Q.setupOf(q); assert.equal(q.state, 'practice'); assert.equal(set.options.open, true); assert.equal(set.options.rounds, undefined); assert.match(set.options.introText, /see each other/);
  const next = Q.after(q, { win: 1 }); assert.deepEqual([next.state, next.won, next.n], ['round', [0, 0], 0]); assert.notEqual(next.seed, q.seed); assert.deepEqual(Q.setupOf(next).options.rounds.won, [0, 0]); const re = Q.again(win(next, 0, 0), 9); assert.deepEqual([re.way, re.state], ['two', 'round']);
});
test('everybody has every move, except somebody being taught, who can have the rest whenever they like', () => {
  const t = fresh({ way: 'friend' }), done = win(Q.after(t, {}), 0, 0); assert.deepEqual([fresh().few, fresh({ way: 'two' }).few, t.few, done.few], [false, false, true, true]);
  assert.equal(Q.again(done, 3).few, true); assert.equal(Q.opened(done, 3).few, false); assert.equal(Q.opened(done, 3).way, 'two'); assert.equal(Q.again(fresh(), 3).few, false);
  const old = JSON.parse(JSON.stringify(fresh())); delete old.few; assert.equal(Q.cleanSeries(old).few, true, 'one that was saved when there were only eight goes on with eight'); assert.equal(Q.cleanSeries(JSON.parse(JSON.stringify(fresh()))).few, false);
});
test('a rematch keeps the pair, a swap turns it round, and both begin at nothing', () => {
  const q = win(fresh({ lead: [1, 0], stage: 2 }), 0, 1, 0), r = Q.again(q, 5, 1), s = Q.swapped(q, 5); assert.deepEqual([r.a, r.b, r.won, r.n, r.state, r.lead, r.stage, r.ease], ['fire', 'earth', [0, 0], 0, 'round', [1, 0], 2, 1]); assert.deepEqual([s.a, s.b, s.won], ['earth', 'fire', [0, 0]]); assert.equal(r.best, null);
});
test('two lost series in a row and the computer gives a little; a win takes a step back', () => {
  let m = { ease: 0, lost: 0 }; const go = (level, l) => l.map((w) => (m = Q.handicap(m, level, !!w)).ease);
  assert.deepEqual(go(2, [0, 0]), [0, 1]); assert.deepEqual(go(2, [0, 1]), [1, 0], 'a win in between'); assert.deepEqual(go(2, [0, 1, 0, 1, 0, 1]), [0, 0, 0, 0, 0, 0], 'never two in a row'); assert.deepEqual(go(1, [0, 0, 0, 0, 0, 0, 0, 0]), [0, 1, 1, 2, 2, 3, 3, 3], 'it stops somewhere'); assert.deepEqual(go(1, [1, 1, 1, 1]), [2, 1, 0, 0]);
  assert.deepEqual(Q.opponent(2, 1), { level: 1, lead: 0 }); assert.deepEqual(Q.opponent(1, 2), { level: 0, lead: 1 }); assert.deepEqual(Q.opponent(0, 2), { level: 0, lead: 2 }); assert.deepEqual(Q.opponent(1, 0), { level: 1, lead: 0 }); assert.equal(Q.easeLine(1, 0), ''); assert.ok(Q.easeLine(1, 1) && Q.easeLine(0, 1) !== Q.easeLine(1, 1));
  assert.equal(Q.setupOf(fresh({ level: 1, ease: 1 })).players[1].level, 0); assert.deepEqual(Q.handicap(undefined, 0, false), { ease: 0, lost: 1 });
});
test('a head start is more health for one seat, and only for that one', () => {
  const life = (q) => S.createMatch(Q.setupOf(q).match).f.map((f) => [f.hp, f.maxhp]), plain = life(fresh());
  for (const n of [1, 2]) for (const seat of [0, 1]) { const lead = [0, 0]; lead[seat] = n; const l = life(fresh({ way: 'two', lead })); assert.ok(Math.abs(l[seat][0] / plain[seat][0] - Q.LEAD[n]) < 0.02, `${l} ${plain}`); assert.equal(l[seat][0], l[seat][1]); assert.deepEqual(l[1 - seat], plain[1 - seat]); }
  for (const k of K) assert.ok(fullHp(k) * Q.LEAD[2] < 4000, 'within what a match accepts'); assert.deepEqual(life(fresh({ level: 0, ease: 1 }))[0], life(fresh({ lead: [1, 0] }))[0], 'help below the easiest level');
});
test('somebody new to fight each time, and never yourself', () => { for (const me of K) for (const last of [undefined, ...K]) for (const r of [0, 0.4, 0.99, 1]) { const f = Q.foeFor(me, last, r); assert.ok(K.includes(f) && f !== me && f !== last); } });
test('what is said about a round is what happened in it', async () => {
  const said = new Set(); let dealt = 0;
  for (let g = 0; g < 48; g++) {
    const q = Q.newSeries({ way: g % 2 ? 'solo' : 'two', a: K[g % 4], b: K[(g + 1 + (g >> 2) % 3) % 4], seed: 900 + g }), { s, rep } = brawl(q, 31 + g * 7), f = Q.factsOf(rep); assert.ok(s.over); assert.equal(f.win, s.win); assert.deepEqual(f.left, s.f.map((x) => Math.round(x.hp)));
    assert.deepEqual(Q.factsOf(await decodeReplay(await encodeReplay(rep))), f, 'the same from a replay code');
    const line = Q.decided(q, f); said.add(line.replace(/\d+/g, '#')); assert.ok(line.length > 8 && line.length < 90 && !/!|undefined|NaN/.test(line), line);
    if (/never touched/.test(line)) assert.equal(f.left[s.win], f.max[s.win]); if (/health left\.$/.test(line) && /won it/.test(line)) assert.ok(line.includes(` ${f.left[s.win]} `)); if (f.best) { dealt++; assert.ok(f.best.turn >= 0 && f.best.turn < rep.log.length); assert.equal(f.best.dmg, Math.max(f.sides[0].best, f.sides[1].best)); assert.equal(f.sides[f.best.by].best, f.best.dmg); }
    const next = Q.after(q, { win: s.win, facts: f, stats: [{ reads: 3, perfect: 1, best: 50, supers: 0 }, { reads: 1, perfect: 0, best: 60, supers: 1 }] }); assert.equal(next.sum[0].reads, 3); if (f.best) assert.deepEqual(next.best, { ...f.best, round: 0 }); assert.deepEqual(Q.cleanSeries(JSON.parse(JSON.stringify(next))), next);
  }
  assert.ok(said.size > 8 && dealt > 40, [...said].join('\n'));
  assert.equal(Q.decided(fresh(), { win: 2 }), 'Both went down at once, so nobody scores.');
});
test('the end is told in a few true sentences', () => {
  const st = (reads, perfect, best, supers) => ({ reads, perfect, best, supers }); let q = fresh(); q = Q.after(q, { win: 0, stats: [st(3, 1, 90, 1), st(1, 0, 40, 0)] }); q = Q.after(q, { win: 0, stats: [st(2, 0, 143, 0), st(0, 0, 70, 0)] });
  assert.deepEqual(Q.lines(q), ['You called it 5 times.', 'Your best opening: 143.', 'Perfect guards: 1.']); const two = { ...q, way: 'two' }; assert.deepEqual(Q.lines(two), ['Vesk called it 5 times, Dolmen once.', 'Best opening: 143, by Vesk.', 'Most perfect guards: Vesk, 1.']);
  assert.deepEqual(Q.lines({ ...two, b: 'fire' }).slice(0, 1), ['Player one called it 5 times, Player two once.']); assert.ok(Q.lines(win(fresh(), 0, 0)).length === 0); assert.equal(Q.leadIn({ turn: 6 }), 4); assert.equal(Q.leadIn({ turn: 1 }), 0); assert.equal(Q.leadIn(null), 0);
});
test('a saved series comes back whole, and nonsense does not', () => {
  for (const q of [fresh(), win(fresh({ way: 'friend' }), 0), win(fresh({ way: 'two', lead: [0, 2] }), 0, 1), win(fresh(), 1, 1)]) assert.deepEqual(Q.cleanSeries(JSON.parse(JSON.stringify(q))), q);
  const q = fresh(); for (const bad of [null, 5, {}, { ...q, a: 'metal' }, { ...q, way: 'toString' }, { ...q, state: 'done' }, { ...q, won: [2, 0] }, { ...q, won: [2, 2], state: 'done' }, { ...q, state: 'x' }]) assert.equal(Q.cleanSeries(bad), null);
  const odd = Q.cleanSeries({ ...q, seed: 'x', stage: 99, level: -4, lead: 'no', won: [1.2, NaN], sum: 3, best: {}, n: -1 }); assert.deepEqual([odd.seed, odd.stage, odd.level, odd.lead, odd.won, odd.best, odd.n], [1, 3, 0, [0, 0], [1, 0], null, 1]); assert.ok(S.createMatch(Q.setupOf(odd).match));
});
