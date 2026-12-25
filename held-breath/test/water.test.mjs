import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import { pool, cellsOf, K } from '../src/fighters/water.js';
S.C.SOON = 0; S.C.LIFE = 1; // these tests look at single moves, on a plain clock and with full health; test/rules.test.mjs plays by the real rules

const FL = S.FL, A = (m, p = {}, x = {}) => ({ m, p, ...x });
S.defineObject('wt_slab', { mat: 'stone', w: 30, h: 110, hp: 200, solid: true, strikable: true, max: 3, on: { heat() {}, wet() {} } });
S.defineObject('wt_shot', { mat: 'stone', w: 14, h: 14, life: 90, hit: () => ({ dmg: 60, stun: 16, kb: [4, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit') });
const heavy = (id, h, more = {}) => ({ id, name: id, cat: 'strike', startup: 5, active: 3, recovery: 16, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg: 90, stun: 20, kb: [3, 0], ...h }], ...more });
S.defineFighter('wdummy', { name: 'D', moves: [...S.commons(), heavy('d_jab', { dmg: 50 }), heavy('d_big', {}), heavy('d_low', { h: 'low' }), heavy('d_fire', { el: 'fire' }), heavy('d_bolt', { el: 'bolt' }), heavy('d_twice', {}, { hits: [0, 1].map((k) => ({ at: [5 + k * 4, 6 + k * 4], box: [34, -62, 60, 24], dmg: 40, stun: 20, kb: [1, 0] })) }),
  { id: 'd_shot', name: 'shot', cat: 'element', startup: 6, active: 1, recovery: 10, tick(s, f, o, t) { if (t === 6) S.spawn(s, 'wt_shot', { own: f.i, x: f.x + f.face * 30, y: -60, vx: f.face * 9 }); } },
  ...['heat', 'cold', 'wet', 'force', 'charge'].map((v) => ({ id: 'd_' + v, name: v, cat: 'element', startup: 6, active: 1, recovery: 8, params: [{ id: 'x', type: 'slider', min: -500, max: 500, def: 100 }, { id: 'w', type: 'slider', min: 40, max: 900, def: 200 }], tick(s, f, o, t) { if (t === 6) S.verb(s, v, f.x + f.p.x, -40, f.p.w, 160, 1 + (f.p.w % 3), { i: f.i, dx: f.face, dy: 0 }); } })),
] });

const mk = (gap = 120, b = 'wdummy') => { const s = S.createMatch({ a: 'water', b, seed: 5 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; s.f[0].spirit = 300; return s; };
const W = (n = 30) => A('wait', { n });
const inv = (s, note = '') => { for (const f of s.f) if (f.kind === 'water') { const p = pool(s, f); assert.equal(p.sum, 12, note + ' pool ' + JSON.stringify(p)); for (const k in p) assert.ok(p[k] >= 0 && Number.isInteger(p[k]), k + ' ' + p[k]); assert.ok(f.res.fl <= Math.ceil(cellsOf(f) / K), note + ' floor units have cells under them'); } };
const go = (s, a, b, n = 0, seen) => { S.commit(s, [a, b]); let k = 0; do { S.step(s); inv(s, a && a.m); if (seen) seen(s); k++; } while (n ? k < n && !s.over : !S.isOpen(s) && !s.over && k < 600); return s; };
const run = (s, n, seen) => { for (let k = 0; k < n && !s.over; k++) { S.step(s); inv(s); if (seen) seen(s); } return s; };
const kinds = (s) => s.o.filter((o) => !o.dead).map((o) => o.k);
const reset = (s, x0, x1) => { s.f[0].x = x0; s.f[1].x = x1; for (const q of s.f) { S.toIdle(q); q.vx = q.vy = 0; q.y = 0; q.ground = 1; q.on = 0; q.hp = 1000; q.stun = 0; for (const k in q.fx) q.fx[k] = 0; } s.f[0].spirit = 300; };
const flood = (s, x, u) => { const f = s.f[0]; f.res.c -= u; f.res.fl += u; for (let c = S.cellOf(x), n = 0; n < u * K; c++, n++) { if (c < 32) f.res.o0 |= 1 << c; else f.res.o1 |= 1 << (c & 31); s.fl[c] = FL.WET; s.ft[c] = 900; } inv(s, 'flood'); };
const rich = (gap = 120, b) => { // a state in which every move is legal
  const s = mk(gap, b), f = s.f[0]; go(s, A('w_gate', { x: -120 }), W(30), 31); reset(s, -gap / 2, gap / 2); go(s, A('w_lash', { a: 0, r: 90 }), W(30), 26); reset(s, -gap / 2, gap / 2); f.res.hurt = 90; f.breath = 3; return s;
};
const OWN = S.FIGHTERS.water.moves.filter((m) => m.id.startsWith('w_'));

test('every move fires from a legal state, turns reopen, and survives params at both extremes', () => {
  for (const m of OWN) for (const how of ['def', 'min', 'max']) for (const gap of [70, 260, 900]) for (const airborne of m.air === 'g' ? [0] : [0, 1]) {
    const s = rich(gap), f = s.f[0]; if (m.id === 'w_give') { f.res.w = 90; f.res.wt = 200; }
    if (airborne) { f.y = -140; f.ground = 0; f.vy = -4; }
    assert.equal(S.why(s, 0, m.id), '', m.id); const p = S.defaults(s, 0, m.id);
    for (const q of m.params) { assert.ok(Number.isInteger(p[q.id]), m.id + '.' + q.id + ' default ' + p[q.id]); assert.ok(p[q.id] >= (q.min ?? 0) && p[q.id] <= (q.max ?? (q.opts ? q.opts.length - 1 : 1)), m.id + ' default in range ' + p[q.id]); if (how !== 'def') p[q.id] = how === 'min' ? -9999 : 9999; }
    go(s, A(m.id, p), W(30)); assert.ok(S.isOpen(s) || s.over); let n = 0; while (!S.ready(f) && !s.over && n++ < 200) run(s, 1); assert.ok(S.ready(f) || s.over, m.id + ' ends'); run(s, 120);
    for (const q of s.f) for (const v of [q.x, q.y, q.vx, q.vy, q.hp]) assert.ok(Number.isFinite(v), m.id);
  }
});
test('every move is described and tagged for the AI', () => {
  for (const m of S.FIGHTERS.water.moves) { assert.ok(m.desc && m.desc.length > 20, m.id); assert.ok(m.ai && m.ai.role, m.id); assert.ok(m.params.length <= 3, m.id); assert.ok(!/bend/i.test(m.name + m.desc), m.id); }
});
test('an empty skin never leaves her helpless: at least 4 useful free moves', () => {
  const s = mk(), f = s.f[0]; for (let k = 0; k < 6; k++) { go(s, A('w_lash', { a: 0, r: 100 }), W(30), 26); reset(s, -60, 60); }
  assert.ok(f.res.c < 2); const free = OWN.filter((m) => !S.why(s, 0, m.id) && !m.cost).map((m) => m.id);
  for (const id of ['w_palm', 'w_ebb', 'w_snap', 'w_undertow', 'w_upwell', 'w_hands']) assert.ok(free.includes(id), id); assert.equal(S.why(s, 0, 'w_ribbon'), 'Needs 2 water');
});

test('Lash: the tip hits harder than the middle, spends 2 and leaves a puddle', () => {
  const near = mk(70), far = mk(170); go(near, A('w_lash', { a: -5, r: 170, z: 0 }), W(30)); go(far, A('w_lash', { a: -5, r: 170, z: 0 }), W(30));
  assert.ok(1000 - far.f[1].hp > 1000 - near.f[1].hp + 15); assert.ok(far.f[1].fx.wet > 0); assert.equal(pool(far, far.f[0]).carried, 10); assert.equal(pool(far, far.f[0]).floor, 2); assert.equal(S.countFloor(far, FL.WET), 6);
});
test('Ribbon soaks them, then Snap Freeze pins their feet, even through Guard', () => {
  const s = mk(200); go(s, A('w_ribbon', { a: 0, n: 3 }), W(3), 45); assert.ok(s.f[1].fx.wet > 0, 'soaked'); run(s, 30);
  while (!S.isOpen(s)) run(s, 1); const x = Math.round(s.f[1].x - s.f[0].x); go(s, A('w_snap', { x, y: 0 }), A('guard', { lv: 0, r: 24 }), 16);
  assert.ok(s.f[1].fx.root > 0, 'feet frozen'); assert.ok(s.f[1].hp > 900); while (S.modeOf(s, s.f[1]) !== 'free') run(s, 1); assert.equal(S.why(s, 1, 'step'), 'Feet are stuck');
});
test('Snap Freeze does no harm to a dry opponent on dry ground, only slows', () => {
  const s = mk(160); go(s, A('w_snap', { x: 160, y: 0 }), W(30), 14); assert.equal(s.f[1].hp, 1000); assert.equal(s.f[1].fx.root, 0); assert.ok(s.f[1].fx.slow > 0);
});
test('Snap Freeze catches her own stream in mid-air: pieces become ice and still fly', () => {
  const s = mk(700); go(s, A('w_ribbon', { a: 20, n: 5 }), W(30), 45); const o = s.o.find((q) => q.k === 'w_jet' && q.y < -60); assert.ok(o);
  S.verb(s, 'cold', o.x, o.y, 100, 100, 1, { i: 0 }); inv(s); const q = s.o.find((k) => k.k === 'w_shard' && !k.dead); assert.ok(q && q.vx > 5 && q.d.u === 1);
});
test('Ebb comes home from behind: it beats a guard, drags a soaked foe closer, and refills', () => {
  const s = mk(120), f = s.f[0], v = s.f[1]; flood(s, 260, 6); v.fx.wet = 200; const x = v.x; let hit = 0;
  go(s, A('w_ebb', { h: 0 }), A('guard', { lv: 1, r: 2 }), 40, (q) => { if (q.ev.some((e) => e.e === 'hit' && e.i === 1)) hit = 1; }); if (!hit) go(s, null, A('guard', { lv: 1, r: 2 }), 50, (q) => { if (q.ev.some((e) => e.e === 'hit' && e.i === 1)) hit = 1; });
  assert.ok(hit, 'hit in the back through a low guard'); assert.ok(v.x < x - 20, 'dragged'); run(s, 60); assert.equal(pool(s, f).carried, 12); assert.equal(S.countFloor(s, FL.WET), 0);
});
test('Ebb can be jumped, and a slab dams it', () => {
  let s = mk(120); flood(s, 260, 6); S.spawn(s, 'wt_slab', { x: 150, y: -55, own: 1 }); go(s, A('w_ebb', { h: 0 }), W(30), 120); assert.equal(s.f[1].hp, 1000); assert.ok(pool(s, s.f[0]).carried < 12);
  s = mk(120); flood(s, 260, 6); go(s, A('w_ebb', { h: 0 }), W(16), 16); go(s, null, A('leap', { a: 90, ar: 100 }), 60); assert.equal(s.f[1].hp, 1000);
});
test('Upwell only rises from a wet cell, launches, and frozen it is a pillar you can stand on', () => {
  let s = mk(160); assert.equal(S.why(s, 0, 'w_upwell'), 'No wet floor'); S.paint(s, 80, 80, FL.WET); const p = S.defaults(s, 0, 'w_upwell');
  let up = 0; go(s, A('w_upwell', p), W(30), 50, (q) => { up = Math.min(up, q.f[1].y); }); assert.ok(up < -40, 'thrown up'); assert.ok(s.f[1].hp < 1000);
  s = mk(400); S.paint(s, 0, 60, FL.WET); go(s, A('w_upwell', { x: 200, z: 1 }), W(30), 30); const o = s.o.find((q) => q.k === 'w_ice'); assert.ok(o && o.h === 132 && S.isSolid(o)); assert.equal(s.f[1].hp, 1000);
  s = mk(400); S.paint(s, -200, 60, FL.WET); go(s, A('w_upwell', { x: 0, z: 1 }), W(30), 34); assert.ok(s.f[0].y < -120 && s.f[0].on, 'she rides her own pillar ' + s.f[0].y);
  s = mk(400); S.paint(s, -200, 60, FL.WET); go(s, A('w_upwell', { x: 0, z: 0 }), W(30), 26); assert.ok(s.f[0].y < -60 && s.f[0].hp === 1000, 'her own column lifts her unharmed');
});
test('Undertow needs water under their feet and hits low', () => {
  let s = mk(200); S.paint(s, 100, 80, FL.WET); go(s, A('w_undertow', { z: 0 }), W(30), 40); assert.ok(s.f[1].x < 90, 'pulled in'); assert.ok(s.f[1].hp < 960);
  s = mk(200); S.paint(s, 0, 40, FL.WET); go(s, A('w_undertow', { z: 0 }), W(30), 20); assert.equal(s.f[1].hp, 1000);
  s = mk(200); S.paint(s, 100, 80, FL.WET); go(s, A('w_undertow', { z: 0 }), A('guard', { lv: 1, r: 2 }), 20); assert.ok(s.f[1].hp >= 990, 'a low guard stops it');
});
test('Winter Gate is a real wall: it breaks into shards that belong to whoever broke it', () => {
  const s = mk(320); go(s, A('w_gate', { x: 90, b: 0 }), W(30), 31); const o = s.o.find((q) => q.k === 'w_ice'); assert.ok(o.h > 100 && S.isSolid(o)); assert.equal(o.d.u, 4);
  S.strikeObj(s, o, s.f[1], { dmg: 500, el: 'body' }); inv(s); assert.ok(s.o.filter((q) => q.k === 'w_shard' && q.own === 1 && q.vx < 0).length >= 3); run(s, 90); assert.ok(s.f[0].hp < 1000, 'and hurt her');
});
test('her own whip bursts her own ice at them, her palm slides it into them', () => {
  let s = mk(300); go(s, A('w_gate', { x: 70, b: 0 }), W(30), 30); const hp = s.f[1].hp; go(s, A('w_lash', { a: 0, r: 90 }), W(30), 60); assert.ok(!kinds(s).includes('w_ice')); assert.ok(s.f[1].hp < hp, 'shards land');
  s = mk(260); go(s, A('w_gate', { x: 50, b: 1 }), W(30), 30); S.paint(s, 0, 400, FL.ICE); const o = s.o.find((q) => q.k === 'w_ice'), x = o.x; go(s, A('w_palm', { z: 0 }), W(30), 50); assert.ok(o.x > x + 60 || o.dead); assert.ok(s.f[1].hp < 1000, 'hit by the block');
});
test('Thaw turns ice into a surge, a homecoming or a column', () => {
  for (const d of [0, 1, 2]) { const s = mk(200); go(s, A('w_gate', { x: d === 2 ? 190 : d ? 280 : 90, b: 0 }), W(30), 30); if (d === 2) s.o.find((q) => q.k === 'w_ice').solid = 0; reset(s, -100, d === 2 ? 60 : 100); go(s, A('w_thaw', { d, w: 0 }), W(30), 7); if (d === 2) s.f[1].x = 90; run(s, 50); assert.ok(s.f[1].hp < 1000, 'way ' + d); assert.ok(!kinds(s).includes('w_ice')); }
});
test('Breaker carries a foe a long way, stone parts it, cold stops it as ice, Freeze ends as ice', () => {
  let s = mk(200); const x = s.f[1].x; go(s, A('w_breaker', { d: 500, z: 0 }), W(30), 100); assert.ok(s.f[1].x > x + 140, 'carried'); assert.ok(1000 - s.f[1].hp >= 85, 'dmg ' + s.f[1].hp);
  s = mk(400); S.spawn(s, 'wt_slab', { x: 40, y: -55, own: 1 }); go(s, A('w_breaker', { d: 600, z: 0 }), W(30), 90); assert.equal(s.f[1].hp, 1000);
  s = mk(900); go(s, A('w_breaker', { d: 600, z: 0 }), W(30), 40); S.verb(s, 'cold', 0, -40, 1200, 80, 1, { i: 1 }); inv(s); assert.ok(kinds(s).includes('w_ice'));
  s = mk(1100); go(s, A('w_breaker', { d: 200, z: 1 }), W(30), 80); assert.equal(s.o.find((q) => q.k === 'w_ice').d.u, 5);
});
test('Needles wait, then fly; Hush hides, wets, and falls as hail in the cold', () => {
  const s = mk(260), p = { ...S.defaults(s, 0, 'w_needles'), w: 40 }; go(s, A('w_needles', p), W(30), 40); assert.equal(s.f[1].hp, 1000); assert.equal(s.o.filter((q) => q.k === 'w_needle' && !q.d.go).length, 3); run(s, 60); assert.ok(s.f[1].hp < 1000);
  const m = mk(160); go(m, A('w_hush', { x: 160 }), W(30), 24); assert.ok(S.OBJECTS.w_mist.veil); assert.ok(m.f[1].fx.wet > 0); go(m, A('w_snap', { x: 160, y: 60 }), W(30), 60); assert.ok(m.f[1].hp < 1000); assert.ok(!kinds(m).includes('w_mist'));
});
test('Long Reach takes them through Guard, swings them behind her, and fails against a jump or a wall', () => {
  let s = mk(200); go(s, A('w_reach', { d: 200, a: 150 }), A('guard', { lv: 0, r: 2 }), 80); assert.ok(1000 - s.f[1].hp >= 78); assert.ok(s.f[1].x < s.f[0].x, 'thrown behind');
  s = mk(200); go(s, A('w_reach', { d: 200, a: 40 }), A('leap', { a: 90, ar: 100 }), 40); assert.equal(s.f[1].hp, 1000);
  s = mk(200); S.spawn(s, 'wt_slab', { x: 0, y: -55, own: 1 }); go(s, A('w_reach', { d: 200, a: 40 }), W(30), 40); assert.equal(s.f[1].hp, 1000);
});
test('Rolling Hands turns a strike and acts first; the wrong height does not', () => {
  let s = mk(60); go(s, A('w_hands', { h: 0 }), A('d_jab')); assert.equal(s.f[0].hp, 1000); assert.equal(S.modeOf(s, s.f[0]), 'free'); assert.equal(S.ready(s.f[1]), false); assert.ok(s.f[1].fx.wet > 0);
  s = mk(60); go(s, A('w_hands', { h: 0 }), A('d_low')); assert.ok(s.f[0].hp < 1000); s = mk(60); go(s, A('w_hands', { h: 1 }), A('d_low')); assert.equal(s.f[0].hp, 1000);
  s = mk(60); go(s, A('w_hands', { h: 0 }), A('grab', { a: 40 }), 40); assert.ok(s.f[0].hp < 1000);
});
test('Waterwheel catches a blow or a projectile and Give Back returns it', () => {
  for (const [m, gap] of [['d_big', 60], ['d_shot', 160]]) {
    const s = mk(gap); assert.equal(S.why(s, 0, 'w_give'), 'Nothing caught'); go(s, A('w_wheel'), A(m)); assert.equal(s.f[0].hp, 1000, m); assert.ok(s.f[0].res.w > 0, m); assert.equal(S.why(s, 0, 'w_give'), '');
    go(s, A('w_give', { a: 0 }), W(30), 60); assert.ok(s.f[1].hp < 1000 - 40, m); assert.equal(s.f[0].res.w, 0);
  }
});
test('Waterwheel loses to grabs and second hits, fire boils it, lightning is only caught early', () => {
  let s = mk(60); go(s, A('w_wheel'), A('grab', { a: 40 }), 40); assert.ok(s.f[0].hp < 1000); s = mk(60); go(s, A('w_wheel'), A('d_twice'), 30); assert.ok(s.f[0].hp < 1000 && s.f[0].res.w === 0, 'the second hit lands and spills it');
  s = mk(60); go(s, A('w_wheel'), A('d_fire'), 12); assert.equal(s.f[0].hp, 1000); assert.equal(s.f[0].res.w, 0); assert.equal(pool(s, s.f[0]).sky, 2);
  s = mk(60); go(s, A('w_wheel'), A('d_bolt')); assert.equal(s.f[0].res.we, 1); go(s, A('w_give', { a: 0 }), W(30), 30); assert.ok(s.f[1].hp < 1000);
  s = mk(60); go(s, A('w_wheel'), W(6), 6); go(s, null, A('d_bolt'), 12); assert.ok(s.f[0].hp < 1000, 'too late for lightning');
});
test('Skim is free on wet floor; Cradle heals only fresh wounds', () => {
  const s = mk(500); s.f[0].res.c = 0; s.f[0].res.sky = 12; assert.equal(S.why(s, 0, 'w_skim'), 'Needs 1 water, or wet floor'); S.paint(s, -250, 60, FL.ICE); assert.equal(S.why(s, 0, 'w_skim'), ''); const x = s.f[0].x; go(s, A('w_skim', { d: 300, z: 0 }), W(30), 34); assert.ok(s.f[0].x > x + 250, 'moved ' + (s.f[0].x - x));
  const c = mk(60); go(c, W(30), A('d_big'), 60); while (!S.ready(c.f[0])) run(c, 1); c.f[1].x = 500; const hp = c.f[0].hp; assert.equal(S.why(c, 0, 'w_cradle'), ''); go(c, A('w_cradle', { n: 30 }), W(30), 58); assert.ok(c.f[0].hp > hp + 25 && c.f[0].hp < 1000); assert.equal(S.why(mk(), 0, 'w_cradle'), 'No fresh wounds');
});
test('supers: the tide floods everything and refills, the river repeats, the quiet shatters', () => {
  let s = mk(300); go(s, A('w_lash', { a: 0, r: 100 }), W(30), 30); go(s, A('w_tide'), W(30), 20); assert.equal(S.countFloor(s, FL.WET), S.CELLS); assert.equal(pool(s, s.f[0]).carried, 12); assert.ok(s.f[1].hp < 930);
  s = mk(200); go(s, A('w_ribbon', { a: 0, n: 3 }), W(30), 60); reset(s, -100, 100); go(s, A('w_breaker', { d: 300 }), W(30), 100); reset(s, -100, 60); go(s, A('w_river'), W(30), 90); assert.ok(s.f[1].hp < 900, 'river ' + s.f[1].hp);
  s = mk(300); s.f[1].fx.wet = 100; go(s, A('w_quiet'), A('guard', { lv: 1, r: 2 }), 90); assert.ok(1000 - s.f[1].hp >= 125, 'quiet ' + s.f[1].hp); s = mk(300); go(s, A('w_quiet'), W(30), 70); assert.equal(s.f[1].hp, 1000);
});
test('heat and cold: an ice wall slumps into wet floor, boiled water goes to the sky and drips back', () => {
  const s = mk(700); go(s, A('w_gate', { x: 90 }), W(30), 30); for (let k = 0; k < 6; k++) { S.verb(s, 'heat', s.f[0].x + 90, -50, 60, 60, 1, { i: 1, floor: false }); run(s, 10); } assert.ok(!kinds(s).includes('w_ice')); assert.equal(pool(s, s.f[0]).floor + pool(s, s.f[0]).ice, 4);
  for (let k = 0; k < 2; k++) { S.verb(s, 'heat', 0, -4, 1280, 30, 2, { i: 1 }); run(s, 2); } const p = pool(s, s.f[0]); assert.ok(p.sky >= 3 && p.carried === 8, JSON.stringify(p)); assert.ok(kinds(s).includes('steam')); run(s, 260); assert.equal(pool(s, s.f[0]).carried, 12);
});

function fuzz(seed, turns, b) {
  const s = S.createMatch({ a: 'water', b, seed }), log = []; let r = seed * 7919; const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let k = 0; k < turns && !s.over; k++) {
    if (k % 6 === 0) for (const f of s.f) f.spirit = 300;
    const acts = [0, 1].map((i) => {
      const L = S.legal(s, i).filter((q) => !q.why), m = L[R(L.length)].id, p = R(2) ? S.defaults(s, i, m) : {};
      if (!Object.keys(p).length) for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = R(1201) - 600; p[q.id + 'r'] = R(101); if (q.opts) p[q.id] = R(q.opts.length); }
      return { m, p, dx: R(201) - 100, dy: R(201) - 100, fe: R(4) === 0 ? 1 : 0 };
    });
    const spirit = s.f.map((f) => f.spirit); log.push([spirit, S.commit(s, acts)]); S.run(s, 600, (q) => inv(q, 'seed ' + seed)); assert.ok(S.isOpen(s) || s.over, 'a turn always reopens');
    for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.spirit, f.breath]) assert.ok(Number.isFinite(v)); assert.ok(s.o.length <= 48, 'objects ' + s.o.length);
  }
  return { s, log };
}
const replay = (seed, b, log) => { let q = S.createMatch({ a: 'water', b, seed }); for (const [sp, l] of log) { q = JSON.parse(JSON.stringify(q)); q.f.forEach((f, i) => { f.spirit = sp[i]; }); S.playTurn(q, l); } return q; };
test('fuzz, 30 seeds in the mirror: 12 units on every tick, and the JSON round trip replays to the same hash', () => { for (let seed = 1; seed <= 30; seed++) { const { s, log } = fuzz(seed, 120, 'water'); assert.equal(S.hash(replay(seed, 'water', log)), S.hash(s)); } });
test('fuzz against someone who heats, freezes, soaks, blows and shocks everything', () => { for (let seed = 1; seed <= 40; seed++) { const { s, log } = fuzz(seed * 31, 140, 'wdummy'); assert.equal(S.hash(replay(seed * 31, 'wdummy', log)), S.hash(s)); } });
test('mirror fairness: swapped commits give a swapped result', () => {
  for (const [a, b] of [['w_palm', 'w_palm'], ['w_lash', 'w_ribbon'], ['w_breaker', 'w_wheel'], ['w_reach', 'w_lash'], ['w_gate', 'w_snap']]) {
    const s = mk(140, 'water'), q = mk(140, 'water'); for (const k of [s, q]) k.f[1].spirit = 300; go(s, A(a, S.defaults(s, 0, a)), A(b, S.defaults(s, 1, b))); go(q, A(b, S.defaults(q, 0, b)), A(a, S.defaults(q, 1, a))); assert.equal(s.f[0].hp, q.f[1].hp, a + b); assert.equal(s.f[1].hp, q.f[0].hp); assert.ok(Math.abs(s.f[0].x + q.f[1].x) < 1e-6, a + b);
  }
});

// ───────── the look module ─────────
const look = (await import('../src/render/el/water.js')).default, { POSES } = await import('../src/render/poses.js'), rig = await import('../src/render/rig.js'), { NOFX } = await import('../src/render/fx.js');
/** a 2D context that accepts everything and refuses numbers that are not numbers */
const pen = () => { const log = { calls: 0 }, g = new Proxy({ globalAlpha: 1 }, { get: (o, k) => (k in o ? o[k] : (...a) => { log.calls++; for (const v of a) if (typeof v === 'number') assert.ok(Number.isFinite(v), String(k) + ' got ' + v); return { addColorStop() {} }; }), set(o, k, v) { if (typeof v === 'number') assert.ok(Number.isFinite(v), String(k) + ' = ' + v); o[k] = v; return true; } }); return { g, log }; };

test('look module: every pose that a move asks for exists', () => {
  const miss = new Set(); for (const m of S.FIGHTERS.water.moves) for (const z of [0, 1]) for (const a of [-40, 0, 60, 150]) for (const ground of [0, 1]) for (const sx of [undefined, 80]) {
    const f = { p: { z, a, h: z, d: z ? 100 : -100, n: 12, b: z, x: 90, sx }, ground, iasa: 40, res: {}, t: 5, face: 1 }, keys = typeof m.anim === 'function' ? m.anim(f) : m.anim; for (const [t, name] of keys || []) { assert.ok(Number.isFinite(t)); if (!look.poses[name] && !POSES[name]) miss.add(m.id + ':' + name); }
  }
  assert.deepEqual([...miss], []);
});
test('look module: every water object has a drawer, and a whole match draws without a bad number', () => {
  for (const k of Object.keys(S.OBJECTS)) if (k.startsWith('w_')) assert.equal(typeof look.objects[k], 'function', k);
  rig.registerLook(look); const J = rig.newJoints(), v = rig.newPose(), seen = new Set(), evs = new Set(), fx = { ...NOFX, burst(k, x, y, o = {}) { for (const q of [x, y, o.dir ?? 0, o.speed ?? 0, o.size ?? 0]) assert.ok(Number.isFinite(q), 'burst ' + k); }, streak(p) { for (const [x, y] of p) assert.ok(Number.isFinite(x) && Number.isFinite(y)); }, ring(x, y) { assert.ok(Number.isFinite(x) && Number.isFinite(y)); } };
  let r = 77; const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let seed = 1; seed <= 6; seed++) {
    const s = S.createMatch({ a: 'water', b: 'water', seed }); s.f[0].spirit = s.f[1].spirit = 300;
    for (let k = 0; k < 40 && !s.over; k++) {
      S.commit(s, [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why), m = L[R(L.length)].id; return { m, p: S.defaults(s, i, m) }; })); let n = 0;
      do { S.step(s); const hashBefore = S.hash(s), { g, log } = pen();
        for (const f of s.f) { rig.poseFor(f, look, f.t, s.tick, null, v, s.f[1 - f.i]); rig.solve(v, look, f.x, f.y, f.face, J); rig.drawBody(g, J, look, { f, t: s.tick, L: rig.stillCloth(s.tick, f.vx, f.vy, f.face, 0) }); look.aura(g, J, f, f.t); if (f.st === 'move') look.during(f, s, fx, f.t, J); }
        for (const o of s.o) if (look.objects[o.k]) { const was = log.calls; look.objects[o.k](g, o, s.tick, s); if (o.k !== 'w_jet' && o.k !== 'w_mist') assert.ok(log.calls > was, o.k + ' drew nothing'); seen.add(o.k); }
        for (const e of s.ev) { look.onEvent(e, s, fx); evs.add(e.e); }
        assert.equal(S.hash(s), hashBefore, 'drawing must not touch the match');
      } while (!S.isOpen(s) && !s.over && ++n < 400);
    }
  }
  for (const k of ['w_jet', 'w_wave', 'w_ice']) assert.ok(seen.has(k), k + ' never appeared'); assert.ok(evs.size > 12);
});
test('look module: keeps its own words and marks', async () => {
  const { readFile } = await import('node:fs/promises'); for (const p of ['../src/render/el/water.js', '../src/fighters/water.js']) assert.ok(!/\bbend(er|ing)?s?\b/i.test(await readFile(new URL(p, import.meta.url), 'utf8')), p);
});
