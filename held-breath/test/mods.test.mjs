// Rules added to a single match (src/sim/mods.js): conditions, teachings, bosses.
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, writeFileSync, mkdtempSync, cpSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { makeRng } from '../src/ai/util.js';
const KINDS = ['earth', 'water', 'fire', 'air'], SRC = fileURLToPath(new URL('../src/', import.meta.url));

/** any legal move with random settings: ugly fights that go everywhere */
function wild(sim, s, i, rng) {
  const L = sim.legal(s, i).filter((q) => !q.why), id = L[Math.floor(rng() * L.length)].id, m = sim.moveDef(s.f[i], id), p = {}, r = (a, b) => Math.round(a + rng() * (b - a));
  for (const q of m.params) { if (q.type === 'aim') { p[q.id] = r(q.min ?? -180, q.max ?? 180); if (q.pow) p[q.id + 'r'] = r(20, 100); } else if (q.type === 'pad') { p[q.id + 'x'] = r(-100, 100); p[q.id + 'y'] = r(-100, 100); } else if (q.type === 'toggle') p[q.id] = r(0, 1); else if (q.type === 'choice') p[q.id] = r(0, q.opts.length - 1); else p[q.id] = r(q.min, q.max); }
  return { m: id, p, dx: r(-100, 100), dy: r(-100, 100), fe: rng() < 0.15 ? 1 : 0 };
}
function brawl(sim, cfg, turns = 60, each) {
  const s = sim.createMatch(cfg), rng = makeRng(cfg.seed * 31 + 7), log = [], hashes = [sim.hash(s)];
  while (!s.over && log.length < turns) { log.push(sim.playTurn(s, [wild(sim, s, 0, rng), wild(sim, s, 1, rng)], each)); hashes.push(sim.hash(s)); }
  return { s, log, hashes };
}
const sound = (s) => { assert.ok(!/null/.test(JSON.stringify(s.mods.v)), 'a notebook holds only real numbers'); for (const f of s.f) { for (const k of ['x', 'y', 'vx', 'vy', 'hp', 'spirit', 'breath', 'stun', 'iasa']) assert.ok(Number.isFinite(f[k]), f.kind + '.' + k); assert.ok(f.hp >= 0 && f.hp <= f.maxhp, 'hp ' + f.hp); assert.ok(f.breath >= 0 && f.breath <= 3 && f.spirit >= 0 && f.spirit <= 300); } };

test('a match without mods is bit for bit what it is with every hook taken out of the engine', async () => {
  const dir = mkdtempSync(join(tmpdir(), 'hb-')); cpSync(join(SRC, 'sim'), join(dir, 'sim'), { recursive: true }); cpSync(join(SRC, 'fighters'), join(dir, 'fighters'), { recursive: true }); writeFileSync(join(dir, 'package.json'), '{"type":"module"}');
  const file = join(dir, 'sim', 'engine.js'), lines = readFileSync(file, 'utf8').split('\n'), kept = lines.filter((l) => !/\/\/ mods\s*$/.test(l));
  assert.equal(lines.length - kept.length, 9, 'one import and eight hooks'); assert.ok(!/\bmod[A-Z]\w+\(|s\.mods/.test(kept.join('\n')), 'no hook is hidden in an unmarked line'); writeFileSync(file, kept.join('\n'));
  const idx = join(dir, 'sim', 'index.js'); writeFileSync(idx, readFileSync(idx, 'utf8').replace(/^export \{[^}]*\} from '\.\/mods\.js';$/m, ''));
  try {
    const bare = await import(pathToFileURL(idx)); await import(pathToFileURL(join(dir, 'fighters', 'index.js'))); let n = 0;
    for (const a of KINDS) for (const b of KINDS) { const cfg = { a, b, seed: KINDS.indexOf(a) * 10 + KINDS.indexOf(b) + 3, stage: 1 }, p = brawl(S, cfg), q = brawl(bare, cfg); assert.deepEqual(p.hashes, q.hashes, a + b); assert.equal('mods' in p.s, false); n += p.hashes.length; }
    assert.ok(n > 300, 'enough turns compared: ' + n);
  } finally { rmSync(dir, { recursive: true, force: true }); }
});
test('empty or senseless mods leave an ordinary match', () => {
  const base = S.hash(S.createMatch({ a: 'fire', b: 'air', seed: 9 }));
  for (const mods of [undefined, null, {}, 7, { w: [], p: [[], []] }, { w: ['nope', 'constructor', '__proto__', 4], p: [['e_pair', 'flood'], 'x'], hp: ['a', -4] }]) assert.equal(S.hash(S.createMatch({ a: 'fire', b: 'air', seed: 9, mods })), base, JSON.stringify(mods));
});
test('every rule runs, keeps the numbers sane, replays exactly and survives JSON', () => {
  for (const id in S.MODS) {
    const M = S.MODS[id], kinds = M.el && M.k !== 'world' ? [M.el] : KINDS, both = M.k === 'world' || M.k === 'rule'; assert.ok(M.name && M.text.length > 20 && M.text.length < 150, id);
    for (const a of kinds) { const b = KINDS[(KINDS.indexOf(a) + id.length) % 4], mods = both ? { w: [id] } : { p: [[id], []] }, cfg = { a, b, seed: 77 + id.length, stage: 0, mods };
      const r = brawl(S, cfg, kinds.length > 1 ? 40 : 90, () => {}); sound(r.s); assert.ok(r.s.mods, id);
      let q = S.createMatch(cfg); r.log.forEach((t, n) => { q = JSON.parse(JSON.stringify(q)); S.playTurn(q, t); assert.equal(S.hash(q), r.hashes[n + 1], id + ' turn ' + n); }); }
  }
});
test('everything at once', () => { for (const a of KINDS) { const b = KINDS[(KINDS.indexOf(a) + 1) % 4], own = (k) => S.teachings(k).concat('gate_' + k); for (const seed of [1, 2, 3]) { const r = brawl(S, { a, b, seed, stage: 0, mods: { w: S.worlds(), p: [own(a), ['peak_' + b]], hp: [300, 0], max: [0, 1400] } }, 80); sound(r.s); } } });

// ───────────── what they say is what they do ─────────────
const mk = (a, b, mods, dx = 60) => { const s = S.createMatch({ a, b, seed: 5, stage: 0, mods }); s.f[0].x = -dx / 2; s.f[1].x = dx / 2; return s; };
const hit = (s, i, h = {}) => S.strike(s, s.f[1 - i], { dmg: 50, stun: 18, kb: [3, 0], ...h }, { i, x: s.f[i].x, dir: s.f[i].face, key: h.key || 'grab' });
const spin = (s, n) => { for (let k = 0; k < n; k++) S.step(s); return s; };
test('health carried in, more health, colours', () => {
  const s = S.createMatch({ a: 'water', b: 'fire', seed: 1, mods: { hp: [321, 0], max: [0, 1300], look: [2, 0] } });
  assert.deepEqual([s.f[0].hp, s.f[1].hp, s.f[1].maxhp, s.f[0].look, s.f[1].look], [321, 1300, 1300, 2, undefined]); assert.equal(spin(s, 5).f[0].res.hurt, 0);
});
test('conditions hold', () => {
  let s = mk('earth', 'air', { w: ['flood'] }); assert.equal(s.fl.every((c) => c === S.FL.WET), true); s.fl.fill(0); s.ft.fill(0); spin(s, 60); assert.equal(s.fl.every((c) => c === S.FL.WET), true);
  s = mk('earth', 'air', { w: ['embers'] }); spin(s, 900); assert.ok(s.fl.filter((c) => c === S.FL.FIRE).length >= 10);
  s = mk('earth', 'air', { w: ['thin'] }); spin(s, 900); assert.ok(s.f.every((f) => f.breath <= 2));
  const drop = (mods) => { const q = mk('air', 'earth', mods); Object.assign(q.f[0], { y: -300, ground: 0 }); let n = 0; while (!q.f[0].ground && n++ < 200) S.step(q); return n; }; assert.ok(drop({ w: ['heavy'] }) < drop() - 1);
});
test('teachings do what they promise', () => {
  let s = mk('fire', 'air', { p: [['firstword'], []] }), h0 = s.f[1].hp; hit(s, 0); assert.equal(h0 - s.f[1].hp, 125); s = mk('fire', 'air', { p: [['firstword'], []] }); hit(s, 0); h0 = s.f[1].hp; hit(s, 0, { key: 'z' }); assert.ok(h0 - s.f[1].hp < 50);
  s = mk('fire', 'air', { p: [['onemore'], []] }); s.f[0].hp = 20; hit(s, 1, { dmg: 400 }); assert.equal(s.f[0].hp, 1); assert.equal(s.f[0].rupture, 100); hit(s, 1, { dmg: 400, key: 'z' }); assert.equal(s.f[0].hp, 0);
  s = mk('fire', 'air', { p: [['takeback'], []] }); s.f[0].hp = 300; hit(s, 0, { key: 'grab' }); assert.equal(s.f[0].hp, 350);
  s = mk('fire', 'air', { p: [['lungs'], []] }); s.f[0].breath = 3; h0 = s.f[1].hp; hit(s, 0); assert.equal(h0 - s.f[1].hp, 85);
  s = mk('fire', 'air', { p: [['emptyhand'], []] }); s.f[0].breath = 2; S.commit(s, [{ m: 'f_flint', p: {}, fe: 1 }, null]); assert.equal(s.f[0].breath, 2);
  s = mk('earth', 'air', { p: [['e_pair'], []] }, 200); S.playTurn(s, [{ m: 'e_rampart', p: S.defaults(s, 0, 'e_rampart') }, { m: 'wait', p: { n: 30 } }]); spin(s, 20); assert.equal(s.o.filter((o) => o.k === 'e_slab').length, 2);
  s = mk('air', 'water', { p: [[], ['w_grip']] }); s.fl.fill(S.FL.ICE); s.ft.fill(720); spin(s, 40); assert.ok(s.f[0].fx.root > 0);
  s = mk('fire', 'air', { p: [['f_walk'], []] }); s.f[0].hp = 400; s.f[0].res.flame = 1; s.fl.fill(S.FL.FIRE); s.ft.fill(260); spin(s, 100); assert.ok(s.f[0].hp > 410 && s.f[0].res.flame > 1 && s.f[1].hp < s.f[1].maxhp);
});
test('a boss changes at half health, once, and cannot be skipped past it', () => {
  for (const k of KINDS) { const s = mk('air', k, { p: [[], ['peak_' + k]], max: [0, 1200] }); hit(s, 0, { dmg: 5000 }); assert.equal(s.f[1].hp, 1); let n = 0; const seen = () => { n += s.ev.filter((e) => e.e === 'phase').length; }; for (let t = 0; t < 80; t++) { S.step(s); seen(); } assert.equal(n, 1, k); assert.equal(s.mods.v[1].ph, 1); s.f[1].inv = 0; if (s.f[1].st !== 'down') hit(s, 0, { dmg: 5000, key: 'q' }); assert.equal(s.f[1].hp, 0, k); }
});

// ───────────── quick duels ─────────────
test('short rounds with every move: nothing is missing, and guards are high or low again', () => {
  const every = (a, b, seed = 4) => S.createMatch({ a, b, seed, stage: 0, mods: { w: ['quick', 'all'] } });
  for (const k of KINDS) {
    const s = every(k, 'earth'), full = S.createMatch({ a: k, b: 'earth', seed: 4, stage: 0 }); s.f.forEach((f, i) => { full.f[i].x = f.x; }); assert.ok(S.isQuick(s)); assert.deepEqual(s.f.map((f) => f.hp), [200, 200]);
    const cards = S.allMoves(s.f[0]).filter((m) => !m.hidden && m.cat !== 'sys'); assert.ok(cards.length >= 25, k + ' has ' + cards.length); for (const m of cards) assert.ok(S.inPlay(s, s.f[0], m.id), m.id);
    for (const g of ['move', 'guard']) assert.ok(cards.filter((m) => m.cat === g).length >= 3, k + ' ' + g);
    for (const m of cards) if (!m.cost?.spirit) assert.equal(!!S.why(s, 0, m.id), !!S.why(full, 0, m.id), m.id + ' is open when it would be in a long fight');
    for (const id of ['brace', 'rupture', 'exhale']) assert.ok(!S.inPlay(s, s.f[0], id), id + ' is for long fights');
  }
  const soak = (make, lv, h) => { const s = make('fire', 'air'); S.commit(s, [{ m: 'wait', p: { n: 20 } }, { m: 'guard', p: { ...S.defaults(s, 1, 'guard'), lv } }]); spin(s, 6); const hp = s.f[1].hp; hit(s, 0, { h, dmg: 60 }); return hp - s.f[1].hp; };
  assert.ok(soak(every, 1, 'high') > soak(every, 0, 'high') && soak(every, 0, 'low') > soak(every, 1, 'low'), 'the wrong height costs more'); for (const h of ['high', 'low']) assert.equal(soak(quick, 1, h), soak(quick, 0, h), 'with eight moves it makes no difference');
  assert.equal(S.createMatch({ a: 'fire', b: 'air', seed: 1, mods: { w: ['all'] } }).mods.q, undefined, 'on its own it changes nothing');
});
const Q = { w: ['quick'] }, quick = (a, b, seed = 4) => S.createMatch({ a, b, seed, stage: 0, mods: Q });
test('a quick duel: eight moves each, and only those', () => {
  for (const k of KINDS) {
    assert.equal(S.QUICK[k].length, 8, k); assert.deepEqual(S.QUICK[k].slice(1, 4), ['guard', 'grab', 'step'], k); assert.equal(new Set(S.QUICK[k]).size, 8);
    const s = quick(k, 'earth'), open = S.legal(s, 0).filter((q) => !q.why).map((q) => q.id); for (const id of open) assert.ok(S.inPlay(s, s.f[0], id), k + ' may not use ' + id); for (const id of S.QUICK[k]) assert.notEqual(S.why(s, 0, id), 'Not part of a quick duel', id);
    assert.ok(S.QUICK[k].filter((id) => S.moveDef(s.f[0], id).cat === 'super').length === 1, k); for (const id of S.QUICK_TRICK[k].moves) assert.ok(S.QUICK[k].includes(id), id);
    assert.ok(S.QUICK[k].filter((id) => !S.why(s, 0, id)).length >= 6, k + ' has something to do on the first turn');
  }
});
test('a quick duel lets nobody be hit more than three times in a row, and any guard stops any strike', () => {
  let freed = 0, most = 0;
  for (const a of KINDS) for (const seed of [1, 2, 3]) {
    const n = [0, 0], at = [-1, -1], b = KINDS[(KINDS.indexOf(a) + seed) % 4]; let turn = 0;
    brawl(S, { a, b, seed, stage: 0, mods: Q }, 60, (s) => { turn = s.turn; for (const e of s.ev) { if (e.e === 'free') { freed++; n[e.i] = 0; } if (e.e !== 'hit') continue; if (e.n === 1) { n[e.i] = 1; at[e.i] = turn; } else if (at[e.i] !== turn) { n[e.i]++; at[e.i] = turn; } most = Math.max(most, n[e.i]); } });
  }
  assert.ok(most <= 3, 'turns in a row: ' + most);
  for (const h of ['high', 'low', 'mid']) { const q = quick('fire', 'air'); q.f[1].st = 'block'; const r = quick('fire', 'air'); S.commit(r, [{ m: 'wait', p: { n: 20 } }, { m: 'guard', p: S.defaults(r, 1, 'guard') }]); spin(r, 6); const hp = r.f[1].hp; hit(r, 0, { h, dmg: 20 }); assert.ok(hp - r.f[1].hp < 10, 'height ' + h); }
});
