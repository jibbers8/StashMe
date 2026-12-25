import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import { MAXFLAME, GUTTER } from '../src/fighters/fire.js';
S.C.SOON = 0; S.C.LIFE = 1; // these tests look at single moves, on a plain clock and with full health; test/rules.test.mjs plays by the real rules

S.defineFighter('f_dummy', { name: 'Dummy', moves: [...S.commons(),
  { id: 'fd_jab', name: 'Jab', cat: 'strike', startup: 5, active: 3, recovery: 10, onHit: 9, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg: 50, stun: 20, kb: [3, 0], el: 'body' }] },
] });
S.defineObject('ft_wall', { mat: 'stone', w: 30, h: 110, hp: 400, solid: true, strikable: true, on: { heat(s, o, p) { o.d.heat = (o.d.heat || 0) + p; }, charge(s, o, p) { o.d.volts = (o.d.volts || 0) + p; } } });

const A = (m, p, x = {}) => ({ m, p, ...x });
const mk = (gap = 60, b = 'f_dummy') => { const s = S.createMatch({ a: 'fire', b, seed: 7 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; return s; };
/** commit a move for Vesk with its default parameters, `over` on top; the foe waits unless told otherwise */
const go = (s, id, over = {}, foe = A('wait', { n: 30 }), each) => { const used = S.playTurn(s, [A(id, { ...S.defaults(s, 0, id), ...over }), foe], each); assert.equal(used[0].m, id, id + ' should be legal, not ' + used[0].m + ' (' + S.why(s, 0, id) + ')'); return used; };
/** run until Vesk himself is free, letting the foe wait whenever they are asked */
const settle = (s, each, max = 400) => { while (max-- > 0 && !S.ready(s.f[0]) && !s.over) { if (S.isOpen(s)) S.commit(s, [A('keep'), A('wait', { n: 30 })]); S.step(s); if (each) each(s); } while (s.stop > 0) S.step(s); };
const R = (s) => s.f[0].res;
const D = S.FIGHTERS.fire, own = D.moves.map((m) => m.id);
/** whatever a move needs in order to be allowed */
const prime = (s, m) => { const f = s.f[0]; f.spirit = 300; if (m.air === 'a') { f.y = -170; f.ground = 0; } if (m.id === 'f_sky') { f.res.volt = 2; f.res.vt = 200; f.res.vx = f.x; } if (m.id === 'f_bellows') f.res.flame = 2; };
const extremes = (q) => (q.type === 'aim' ? [q.min, q.max, 0] : q.type === 'slider' ? [q.min, q.max] : q.type === 'toggle' ? [0, 1] : q.type === 'pad' ? [-100, 100] : q.opts.map((_, i) => i));

test('every move is legal from its proper state and the turn reopens, at every parameter extreme', () => {
  assert.equal(new Set(own).size, own.length);
  for (const m of D.moves) {
    assert.ok(m.desc && m.desc.length > 20, m.id + ' has a description'); assert.ok(m.ai && m.ai.role, m.id + ' has an ai hint'); assert.ok(m.params.length <= 3);
    let sets = [{}]; for (const q of m.params) sets = sets.flatMap((p) => extremes(q).map((v) => ({ ...p, [q.id]: v })));
    for (const p of sets) for (const pw of m.params.some((q) => q.pow) ? [0, 100] : [0]) for (const gap of [34, 200]) {
      const s = mk(gap); prime(s, m); const q = { ...p }; for (const z of m.params) if (z.pow) q[z.id + 'r'] = pw;
      go(s, m.id, q); settle(s);
      assert.ok(S.ready(s.f[0]), m.id + ' ends'); assert.ok(R(s).flame >= 0 && R(s).flame <= MAXFLAME);
      for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.iasa]) assert.ok(Number.isFinite(v), m.id);
    }
  }
});
test('at 0 Flame there are still plenty of things to do, and no Flame move is one of them', () => {
  const s = mk(200); R(s).flame = 0; const ok = S.legal(s, 0).filter((q) => !q.why).map((q) => q.id);
  for (const id of ['f_cold', 'f_bellows', 'f_false', 'f_storm', 'step', 'leap', 'guard', 'roll', 'grab', 'wait']) assert.ok(ok.includes(id), id);
  for (const id of ['f_flint', 'f_lance', 'f_scythe', 'f_flue', 'f_furnace', 'f_kickoff', 'f_kindle', 'f_white', 'f_wheel', 'f_flash']) assert.match(S.why(s, 0, id), /Flame/, id);
});
test('attacks in a row start sooner and hit harder, up to three; anything calm ends the rush', () => {
  const at = [], dmg = [];
  const s = mk(500);
  for (let n = 0; n < 5; n++) {
    s.f[0].x = -30; s.f[0].vx = 0; s.f[1].x = 30; s.f[1].vx = 0; s.f[1].hp = 1000; s.f[1].fx.burn = 0; R(s).flame = 6; let t = 0; const hp = s.f[1].hp;
    go(s, 'f_lance', { a: 0 }, A('wait', { n: 30 }), (q) => { t++; const e = q.ev.find((z) => z.e === 'hit'); if (e && e.n === 1 && at.length === n) { at.push(t); dmg.push(e.dmg); } });
    settle(s); while (!S.ready(s.f[1])) S.step(s); assert.ok(s.f[1].hp < hp);
  }
  assert.deepEqual(at.map((t) => at[0] - t), [0, 1, 2, 3, 3]); assert.ok(dmg[1] > dmg[0] && dmg[2] > dmg[1] && dmg[3] > dmg[2] && dmg[4] === dmg[3]);
  assert.equal(R(s).rush, 3); go(s, 'f_false'); settle(s); assert.equal(R(s).rush, 3, 'False Flame keeps it'); go(s, 'step', { d: -60 }); settle(s); assert.equal(R(s).rush, 0);
  assert.equal(D.byId.f_lance.startup, 9, 'shared definition untouched');
});
test('spending the last Flame is Gutter: 18 more ticks and no rush, on a whiff and on contact', () => {
  for (const gap of [600, 60]) {
    const len = (flame) => { const s = mk(gap); R(s).flame = flame; R(s).rush = 2; const t0 = s.tick; let st = 0; go(s, 'f_flint', {}, A('wait', { n: 3 }), (q) => { st += q.stop > 0; }); settle(s, (q) => { st += q.stop > 0; }); return [s.tick - t0 - st, R(s).rush]; };
    const full = len(6), last = len(1); assert.equal(last[0] - full[0], GUTTER, 'gap ' + gap); assert.equal(full[1], 3); assert.equal(last[1], 0);
  }
});
test('moving restores a Flame, standing about does not', () => {
  const s = mk(400); R(s).flame = 2; go(s, 'step', { d: 100 }); settle(s); assert.equal(R(s).flame, 3); go(s, 'step', { d: 20 }); settle(s); assert.equal(R(s).flame, 3, 'a shuffle is not movement');
  go(s, 'leap'); settle(s); assert.equal(R(s).flame, 4); go(s, 'wait', { n: 30 }); settle(s); assert.equal(R(s).flame, 4);
});
test('Bellows eats floor fire and embers, and loses everything if it is hit', () => {
  let s = mk(400); R(s).flame = 0; go(s, 'f_bellows'); settle(s); assert.equal(R(s).flame, 2);
  s = mk(400); R(s).flame = 0; R(s).rush = 2; S.paint(s, s.f[0].x + 50, 60, S.FL.FIRE); assert.equal(S.countFloor(s, S.FL.FIRE), 3);
  go(s, 'f_bellows'); settle(s); assert.equal(R(s).flame, 5); assert.equal(S.countFloor(s, S.FL.FIRE), 0); assert.equal(R(s).rush, 2, 'a fed breath keeps the rush');
  s = mk(400); R(s).flame = 1; S.spawn(s, 'f_kindle', { own: 1, x: s.f[0].x + 70, y: -26, d: { fly: 0, arm: 0, fuse: 200, dmg: 60 } }); go(s, 'f_bellows'); settle(s); assert.equal(R(s).flame, 4); assert.equal(S.objs(s, 'f_kindle').length, 0);
  s = mk(60); R(s).flame = 1; go(s, 'f_bellows', {}, A('fd_jab')); assert.equal(s.f[0].st, 'hit'); assert.equal(R(s).flame, 1);
});
test('Scythe lights four cells, so the next Bellows is a full one', () => {
  const s = mk(500); go(s, 'f_scythe', { d: 100 }); settle(s); assert.ok(S.countFloor(s, S.FL.FIRE) >= 4); R(s).flame = 0; go(s, 'f_bellows'); settle(s); assert.equal(R(s).flame, 6);
});
test('jets stop at a solid, work on it, and spare whoever stands behind it', () => {
  for (const [id, p] of [['f_furnace', { a: 0, n: 40 }], ['f_lance', { a: 0 }], ['f_scythe', { d: 140 }], ['f_flint', {}], ['f_coal', { d: 30 }]]) {
    const s = mk(130); const w = S.spawn(s, 'ft_wall', { x: -10, y: -55, own: 1 }); let L = -1e9, seen = 0;
    if (id === 'f_flint' || id === 'f_coal') w.x = -25;
    go(s, id, p, A('wait', { n: 30 }), (q) => { const j = S.objs(q, 'f_jet', 0)[0]; if (j) { seen = 1; L = Math.max(L, j.x + j.w / 2); } }); settle(s);
    assert.equal(s.f[1].hp, 1000, id + ' does not reach through the wall'); if (id !== 'f_coal') { assert.ok(seen); assert.ok(L < w.x + 14, id + ' visible flame ends at the wall: ' + L); assert.ok(w.d.heat > 0 && w.hp < 400, id + ' works on the wall'); }
  }
});
test('Furnace burns 1 Flame per 10 ticks and sputters out when there is none left', () => {
  let s = mk(500); go(s, 'f_furnace', { n: 40 }); settle(s); assert.equal(R(s).flame, 2);
  s = mk(500); R(s).flame = 2; let on = 0, ev = 0; go(s, 'f_furnace', { n: 40 }, A('wait', { n: 30 }), (q) => { on += S.objs(q, 'f_jet', 0).length; ev += q.ev.filter((e) => e.e === 'f_sputter').length; }); settle(s, (q) => { on += S.objs(q, 'f_jet', 0).length; ev += q.ev.filter((e) => e.e === 'f_sputter').length; });
  assert.equal(R(s).flame, 0); assert.equal(ev, 1); assert.ok(on >= 19 && on <= 22, 'two Flame, twenty ticks: ' + on);
});
test('a guarded Furnace never lands clean but drains Poise', () => {
  const s = mk(100); const seen = []; go(s, 'f_furnace', { n: 20 }, A('guard', { lv: 0, r: 2 }), (q) => seen.push(...q.ev.filter((e) => e.i === 1).map((e) => e.e)));
  while (!S.ready(s.f[0])) { if (S.isOpen(s)) S.commit(s, [A('keep'), A('guard', { lv: 0, r: 2 })]); S.step(s); seen.push(...s.ev.filter((e) => e.i === 1).map((e) => e.e)); }
  assert.ok(seen.includes('block')); assert.ok(!seen.includes('hit')); assert.ok(s.f[1].poise < 100);
});
test('White Point drills through a wall halfway through its burn', () => {
  const s = mk(300); S.spawn(s, 'ft_wall', { x: 0, y: -55, own: 1 }); let bored = 0; go(s, 'f_white', { a: 0, w: 0 }, A('wait', { n: 30 }), (q) => { bored += q.ev.filter((e) => e.e === 'f_bore').length; }); settle(s);
  assert.equal(bored, 1); assert.ok(s.f[1].hp < 1000 && s.f[1].hp > 900, 'reduced but real: ' + s.f[1].hp);
});
test('lightning runs through wet floor and hits its owner too; a wall grounds it', () => {
  let s = mk(260); S.paint(s, 0, 400, S.FL.WET); R(s).volt = 2; R(s).vt = 99; R(s).vx = s.f[0].x; const hp = s.f[0].hp; let n = 0;
  go(s, 'f_sky', {}, A('wait', { n: 30 }), (q) => { n += q.ev.filter((e) => e.e === 'conduct').length; }); assert.ok(n >= 1); assert.ok(s.f[1].hp < 860); assert.ok(s.f[0].hp < hp, 'the caster stands in the same water');
  s = mk(260); const w = S.spawn(s, 'ft_wall', { x: 0, y: -55, own: 1 }); R(s).volt = 2; R(s).vt = 99; R(s).vx = s.f[0].x; go(s, 'f_sky', { a: 0, b: 0 }); settle(s); assert.equal(s.f[1].hp, 1000); assert.ok(w.d.volts > 0); assert.equal(R(s).volt, 0);
  // the bend goes over the wall and comes down behind it
  s = mk(260); S.spawn(s, 'ft_wall', { x: 0, y: -55, own: 1 }); R(s).volt = 2; R(s).vt = 99; R(s).vx = s.f[0].x; go(s, 'f_sky', { a: 50, d: 190, b: -45 }); settle(s); assert.ok(s.f[1].hp < 1000);
});
test('Skyfork needs two gathers on the spot; moving drains them', () => {
  const s = mk(500); assert.match(S.why(s, 0, 'f_sky'), /Stormgather/); go(s, 'f_storm'); settle(s); assert.equal(R(s).volt, 1); go(s, 'f_storm'); settle(s); assert.equal(R(s).volt, 2); assert.equal(S.why(s, 0, 'f_sky'), '');
  go(s, 'step', { d: 100 }); settle(s); assert.equal(R(s).volt, 0); assert.match(S.why(s, 0, 'f_sky'), /Stormgather/);
});
test('being hit while charged blows up on Vesk', () => {
  const hurt = (volt) => { const s = mk(60); R(s).volt = volt; R(s).vt = 200; R(s).vx = s.f[0].x; const hp = s.f[0].hp; let b = 0; S.playTurn(s, [A('wait', { n: 30 }), A('fd_jab')], (q) => { b += q.ev.filter((e) => e.e === 'f_backfire').length; }); S.run(s, 60, (q) => { b += q.ev.filter((e) => e.e === 'f_backfire').length; }); return [hp - s.f[0].hp, b, R(s).volt]; };
  const a = hurt(0), b = hurt(1), c = hurt(2); assert.equal(a[1], 0); assert.equal(b[1], 1); assert.equal(c[1], 1); assert.equal(c[2], 0); assert.ok(a[0] < b[0] && b[0] < c[0]); assert.ok(c[0] - a[0] > 60);
});
test('Flashpoint grows with Flame, spends all of it and always gutters', () => {
  const r = {}; for (const n of [1, 3, 6]) { const s = mk(500); R(s).flame = n; go(s, 'f_flash', {}, A('wait', { n: 3 }), (q) => { const e = q.ev.find((z) => z.e === 'f_sphere'); if (e) r[n] = e.r; }); assert.equal(R(s).flame, 0); assert.equal(s.f[0].iasa, 38 + GUTTER); }
  assert.ok(r[1] < r[3] && r[3] < r[6]);
});
test('Brand leaves an ember that the next fire hit sets off, unless it gets wet', () => {
  const throwIt = () => { const s = mk(40); go(s, 'grab', { a: 60 }); settle(s); for (let k = 0; k < 90 && s.f[1].st !== 'idle'; k++) S.step(s); return s; };
  let s = throwIt(); assert.equal(S.objs(s, 'f_brand').length, 1); assert.equal(R(s).flame, 5); s.f[0].x = -30; s.f[1].x = 30; s.f[0].y = s.f[1].y = 0; let booms = 0; go(s, 'f_flint', {}, A('wait', { n: 30 }), (q) => { booms += q.ev.filter((e) => e.e === 'f_blast').length; }); settle(s, (q) => { booms += q.ev.filter((e) => e.e === 'f_blast').length; }); assert.equal(booms, 1); assert.equal(S.objs(s, 'f_brand').length, 0);
  s = throwIt(); S.verb(s, 'wet', s.f[1].x, -46, 60, 90, 1, { i: 1 }); S.commit(s, [A('wait', { n: 5 }), A('wait', { n: 5 })]); S.run(s); assert.equal(S.objs(s, 'f_brand').length, 0);
  s = mk(40); R(s).flame = 0; go(s, 'grab', { a: 60 }); settle(s); assert.ok(s.f[1].hp < 1000); assert.equal(S.objs(s, 'f_brand').length, 0, 'a plain throw when empty');
});
test('embers and wheels answer the elements', () => {
  const put = (k, d) => { const s = mk(600); const o = S.spawn(s, k, { own: 0, x: 0, y: k === 'f_wheel' ? -20 : -26, d }); S.commit(s, [A('wait', { n: 30 }), A('wait', { n: 30 })]); for (let i = 0; i < 6; i++) S.step(s); return [s, o]; };
  const E = { fly: 0, arm: 0, fuse: 200, dmg: 60 }, W = { hop: 0, back: 0, dmg: 50 };
  for (const [k, d] of [['f_kindle', E], ['f_wheel', W]]) {
    let [s, o] = put(k, { ...d }); S.verb(s, 'wet', o.x, o.y, 40, 40, 1, { i: 1 }); assert.ok(o.dead); assert.ok(s.o.some((q) => q.k === 'steam'));
    [s, o] = put(k, { ...d }); S.verb(s, 'cold', o.x, o.y, 40, 40, 1, { i: 1 }); assert.ok(o.dead);
    [s, o] = put(k, { ...d }); const x = o.x; S.verb(s, 'force', o.x, o.y, 40, 40, 1.5, { i: 1, dx: -1 }); for (let i = 0; i < 8; i++) S.step(s); assert.ok(o.x < x - 10, k + ' is pushed');
  }
  for (const v of ['charge', 'heat']) { const [s, o] = put('f_kindle', { ...E }); S.verb(s, v, o.x, o.y, 40, 40, 1, { i: 1 }); assert.ok(o.dead); assert.ok(s.o.some((q) => q.k === 'f_blast')); }
  const [s, o] = put('f_kindle', { ...E }); S.commit(s, [A('wait', { n: 30 }), A('wait', { n: 30 })]); s.f[1].x = 30; s.f[1].face = -1; S.strikeObj(s, o, s.f[1], { dmg: 10, el: 'body' }); assert.equal(o.own, 1); assert.ok(o.vx < 0, 'kicked back');
});
test('a stream of water cuts the jet it meets', () => {
  const reach = (wet) => { const s = mk(600); let L = 0; go(s, 'f_furnace', { a: 0, n: 40 }, A('wait', { n: 30 }), (q) => { const j = S.objs(q, 'f_jet', 0)[0]; if (j) { if (wet) S.verb(q, 'wet', j.x, j.y, 60, 60, 1, { i: 1 }); L = Math.max(L, q.f[0].t > 24 ? j.d.L : 0); } }); settle(s); return L; };
  assert.ok(reach(1) < reach(0) * 0.7);
});
test('Firewheel lights the floor, turns at the wall and then threatens its owner', () => {
  const s = mk(500); s.f[1].x = 600; s.f[1].y = -300; go(s, 'f_wheel', { v: 10, b: 0 }, A('wait', { n: 30 })); let hitOwn = 0;
  for (let k = 0; k < 210 && !hitOwn; k++) { if (S.isOpen(s)) S.commit(s, [A('wait', { n: 30 }), A('wait', { n: 30 })]); s.f[1].y = -300; s.f[1].vy = 0; S.step(s); hitOwn = s.ev.filter((e) => e.e === 'hit' && e.i === 0).length; if (k === 40) assert.ok(S.countFloor(s, S.FL.FIRE) > 8); }
  assert.ok(hitOwn);
});
test('Noon makes fire cheaper, scorches the open and spares the shade', () => {
  const s = mk(300); s.f[0].spirit = 100; go(s, 'f_noon', { d: 100 }); settle(s); R(s).flame = 3; go(s, 'f_flint'); settle(s); assert.equal(R(s).flame, 3);
  const q = mk(300); S.spawn(q, 'f_sun', { own: 0, x: 0, y: -250 }); S.spawn(q, 'ft_wall', { x: 110, y: -55, own: 1 }); for (let k = 0; k < 100; k++) { if (S.isOpen(q)) S.commit(q, [A('wait', { n: 30 }), A('wait', { n: 30 })]); S.step(q); } assert.ok(q.f[0].hp < 950); assert.equal(q.f[1].hp, 1000);
});
test('Crown Fire erupts every burning cell in order', () => {
  const s = mk(700); S.paint(s, 0, 200, S.FL.FIRE); s.f[0].spirit = 100; const xs = []; go(s, 'f_crown', { r: 0 }, A('wait', { n: 30 }), (q) => xs.push(...q.ev.filter((e) => e.e === 'f_erupt').map((e) => e.x))); settle(s, (q) => xs.push(...q.ev.filter((e) => e.e === 'f_erupt').map((e) => e.x)));
  for (let k = 0; k < 60; k++) { if (S.isOpen(s)) S.commit(s, [A('wait', { n: 30 }), A('wait', { n: 30 })]); S.step(s); xs.push(...s.ev.filter((e) => e.e === 'f_erupt').map((e) => e.x)); }
  assert.ok(xs.length >= 13); assert.deepEqual(xs, xs.slice().sort((a, b) => a - b)); assert.equal(S.countFloor(s, S.FL.FIRE), 0);
});
test('Hundred Heels: more Flame, more kicks; the right guard survives them', () => {
  const kicks = (flame, act) => { const s = mk(60); s.f[0].spirit = 200; R(s).flame = flame; let h = 0, b = 0; const each = (q) => { h += q.ev.filter((e) => e.e === 'hit' && e.i === 1).length; b += q.ev.filter((e) => (e.e === 'block' || e.e === 'perfect') && e.i === 1).length; }; go(s, 'f_heels', { a: 1, b: 1, c: 1 }, act, each); settle(s, each); return [h, b, 1000 - s.f[1].hp]; };
  const few = kicks(0, A('wait', { n: 30 })), many = kicks(6, A('wait', { n: 30 })); assert.equal(few[0], 3); assert.equal(many[0], 9); assert.ok(many[2] > few[2] && many[2] <= 290, many[2]); assert.equal(kicks(6, A('guard', { lv: 0, r: 24 }))[0], 0);
});
test('Comet must be blocked high and bounces off a hit', () => {
  const air = (act) => { const s = mk(120); s.f[0].y = -120; s.f[0].ground = 0; const ev = []; go(s, 'f_comet', {}, act, (q) => ev.push(...q.ev)); settle(s, (q) => ev.push(...q.ev)); return [s, ev]; };
  let [s, ev] = air(A('wait', { n: 30 })); assert.ok(ev.some((e) => e.e === 'hit')); assert.ok(!s.f[0].ground, 'still in the air');
  [s, ev] = air(A('guard', { lv: 1, r: 2 })); assert.ok(ev.some((e) => e.e === 'block' && e.shaky)); assert.ok(s.f[0].ground);
});

function fuzz(seed, turns, b) {
  const s = S.createMatch({ a: 'fire', b, seed }), log = []; let r = seed * 7919; s.f[0].spirit = 300;
  const Q = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let k = 0; k < turns && !s.over; k++) {
    const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why), m = L[Q(L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = Q(361) - 180; p[q.id + 'r'] = Q(101); } return { m, p, dx: Q(201) - 100, dy: Q(201) - 100, fe: Q(4) === 0 ? 1 : 0 }; });
    log.push(S.playTurn(s, acts, (q) => {
      for (const f of q.f) { for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.iasa]) assert.ok(Number.isFinite(v)); if (f.kind === 'fire') { const z = f.res; assert.ok(Number.isInteger(z.flame) && z.flame >= 0 && z.flame <= MAXFLAME, 'flame ' + z.flame); assert.ok(z.rush >= 0 && z.rush <= 3 && z.volt >= 0 && z.volt <= 2); for (const g of D.gauges(q, f)) assert.ok(Number.isFinite(g.v)); } }
      for (const o of q.o) assert.ok(Number.isFinite(o.x) && Number.isFinite(o.y), o.k); assert.ok(q.o.length <= S.C.MAXOBJ);
    })); assert.ok(S.isOpen(s) || s.over, 'a turn always reopens');
  }
  return { s, log };
}
test('fuzz: 30 mirrors, flame always 0..6, and a JSON round trip replays to the same hash', () => {
  for (let seed = 1; seed <= 30; seed++) {
    const { s, log } = fuzz(seed, 160, 'fire'); let q = S.createMatch({ a: 'fire', b: 'fire', seed }); q.f[0].spirit = 300;
    for (const l of log) { q = JSON.parse(JSON.stringify(q)); S.playTurn(q, l); } assert.equal(S.hash(q), S.hash(s), 'seed ' + seed);
  }
});

// ── the look ──
/** a canvas context that draws nothing and refuses to be handed a number that is not a number */
function paper() {
  const n = { calls: 0 }, check = (k, a) => { n.calls++; for (const v of a) if (typeof v === 'number') assert.ok(Number.isFinite(v), k + ' got ' + v); };
  const grad = { addColorStop() {} }; return [new Proxy({}, { get: (t, k) => (k in t ? t[k] : k === 'createLinearGradient' || k === 'createRadialGradient' ? () => grad : (...a) => check(String(k), a)), set: (t, k, v) => { if (typeof v === 'number') assert.ok(Number.isFinite(v), String(k)); if (/Style$/.test(String(k))) assert.ok(v, 'a colour for ' + String(k)); t[k] = v; return true; } }), n];
}
test('look: every pose an animation names exists, and every fire object has a painter', async () => {
  const look = (await import('../src/render/el/fire.js')).default, { POSES } = await import('../src/render/poses.js'), f = structuredClone(mk().f[0]), miss = new Set();
  assert.equal(look.id, 'fire'); for (const k of ['skin', 'cloth', 'cloth2', 'dark', 'accent', 'glow']) assert.match(look.palette[k], /^#[0-9a-f]{6}$/i);
  for (const m of D.moves) {
    let sets = [{}]; for (const q of m.params) { const v = q.type === 'aim' ? Array.from({ length: 25 }, (_, i) => -180 + i * 15) : extremes(q); sets = sets.flatMap((p) => v.map((x) => ({ ...p, [q.id]: x, [q.id + 'r']: 50 }))); }
    for (const p of sets) for (const ground of [0, 1]) for (const ld of [0, 20]) { f.m = m.id; f.p = p; f.ground = ground; f.res.ld = ld; for (const k of typeof m.anim === 'function' ? m.anim(f) : m.anim || []) if (!look.poses[k[1]] && !POSES[k[1]]) miss.add(m.id + ':' + k[1]); }
  }
  assert.deepEqual([...miss], []); for (const k in S.OBJECTS) if (/^f_/.test(k)) assert.equal(typeof look.objects[k], 'function', k);
});
test('look: 12 fuzzed mirrors draw without a bad number and without touching the state', async () => {
  const look = (await import('../src/render/el/fire.js')).default, rig = await import('../src/render/rig.js'), { NOFX } = await import('../src/render/fx.js'); rig.registerLook(look);
  const [g, n] = paper(), fx = {}, seen = new Set(); for (const k in NOFX) fx[k] = typeof NOFX[k] !== 'function' ? NOFX[k] : (...a) => { for (const v of a.flat(2)) { if (typeof v === 'number') assert.ok(Number.isFinite(v), k); else if (v && typeof v === 'object') for (const j in v) if (typeof v[j] === 'number') assert.ok(Number.isFinite(v[j]), k + '.' + j); } };
  for (let seed = 1; seed <= 12; seed++) {
    const { log } = fuzz(seed, 60, 'fire'), s = S.createMatch({ a: 'fire', b: 'fire', seed }); s.f[0].spirit = 300;
    for (const l of log) S.playTurn(s, l, (q) => {
      const h = S.hash(q); for (const e of q.ev) { if (/^f_/.test(e.e)) seen.add(e.e); look.onEvent(e, q, fx); }
      for (const o of q.o) if (look.objects[o.k]) look.objects[o.k](g, o, q.tick, q);
      for (const f of q.f) { const v = rig.newPose(), J = rig.newJoints(), L = rig.stillCloth(q.tick, f.vx, f.vy, f.face, 0); rig.poseFor(f, look, f.t, q.tick, null, v, q.f[1 - f.i]); rig.solve(v, look, f.x, f.y, f.face, J); rig.drawBody(g, J, look, { f, t: q.tick, L, iw: 1.3 }); look.aura(g, J, f, q.tick, L); look.during(f, q, fx, f.t, J); }
      assert.equal(S.hash(q), h, 'drawing is read only');
    });
  }
  assert.ok(n.calls > 1e5); assert.ok(seen.size >= 15, [...seen].join());
});
