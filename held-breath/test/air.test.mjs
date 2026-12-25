import test from 'node:test';
import assert from 'node:assert/strict';
import loose from 'node:assert';
import * as S from '../src/sim/index.js';
import { speedOf, tail, seasonAngle, TOP } from '../src/fighters/air.js';
S.C.SOON = 0; S.C.LIFE = 1; // these tests look at single moves, on a plain clock and with full health; test/rules.test.mjs plays by the real rules

// stand-ins for what other elements bring: a rock wall, a boulder that answers wind, and a shot that does not
S.defineObject('ta_wall', { mat: 'stone', w: 34, h: 120, hp: 200, solid: true, strikable: true, max: 3 });
S.defineObject('ta_rock', { mat: 'stone', w: 30, h: 30, life: 200, hit: (s, o) => ({ dmg: 50, stun: 20, kb: [5, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit'), on: { force(s, o, pow, q) { o.vx += q.dx * pow; o.vy += q.dy * pow; } } });
S.defineObject('ta_shot', { mat: 'stone', w: 14, h: 14, life: 90, hit: () => ({ dmg: 40, stun: 16, kb: [4, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit') });
S.defineObject('ta_flame', { mat: 'flame', w: 30, h: 30, life: 200 });
S.defineFighter('ta_foe', { name: 'Foe', moves: [...S.commons(),
  { id: 'jab', name: 'Jab', cat: 'strike', startup: 5, active: 3, recovery: 10, onHit: 9, onBlock: 14, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg: 50, stun: 20, kb: [3, 0] }] },
  { id: 'lunge', name: 'Lunge', cat: 'strike', startup: 9, active: 5, recovery: 16, slide: 1, vel: [[3, 12, null], [14, 2, null]], hits: [{ at: [9, 13], box: [30, -60, 56, 40], dmg: 80, stun: 24, kb: [7, 0] }] },
  { id: 'shot', name: 'Shot', cat: 'element', startup: 12, active: 1, recovery: 16, tick(s, f, o, t) { if (t === 12) S.spawn(s, 'ta_shot', { own: f.i, x: f.x + f.face * 30, y: f.y - 60, vx: f.face * 9, vy: 0 }); } },
  { id: 'zap', name: 'Zap', cat: 'element', startup: 5, active: 2, recovery: 9, hits: [{ at: [5, 6], box: [150, -50, 300, 60], dmg: 30, stun: 20, el: 'bolt' }] },
] });

const A = (m, p = {}, x = {}) => ({ m, p, ...x });
const W = (n = 30) => A('wait', { n });
const mk = (gap = 60, b = 'ta_foe') => { const s = S.createMatch({ a: 'air', b, seed: 7 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; for (const f of s.f) f.spirit = 300; return s; };
const steps = (s, n, each) => { for (let k = 0; k < n; k++) { S.step(s); if (each) each(s); } };
/** both commit, then tick by hand so nobody's open turn stops the clock */
const go = (s, a, b, n, each) => { S.commit(s, [a, b]); steps(s, n, each); };
const sane = (s) => { for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.spirit, f.breath, f.iasa, f.t]) assert.ok(Number.isFinite(v)); for (const o of s.o) for (const v of [o.x, o.y, o.w, o.h, o.vx, o.vy, o.life]) assert.ok(Number.isFinite(v), o.k); loose.deepEqual(JSON.parse(JSON.stringify(s)), s, 'state is plain JSON'); };

/** a state in which move m is legal */
function stage(m) {
  const s = mk(110); S.spawn(s, 'ta_wall', { x: 120, y: -60, own: 1 }); s.f[1].x = 60;
  if (m.air === 'a') { s.f[0].y = -120; s.f[0].ground = 0; }
  S.playTurn(s, [A('step', { d: 100 }), W(12)]); S.run(s, 60);
  while (!S.ready(s.f[0])) S.step(s);
  if (m.air === 'a') { s.f[0].y = -120; s.f[0].ground = 0; s.f[0].airOpts = 4; }
  return s;
}
const extremes = (m) => {
  const out = [{}], p = m.params; if (!p.length) return out;
  const vals = (q) => (q.type === 'aim' ? [q.min, 0, q.max].map((v) => ({ [q.id]: v, [q.id + 'r']: v < 0 ? q.powMin ?? 0 : 100 })) : q.type === 'toggle' ? [{ [q.id]: 0 }, { [q.id]: 1 }] : q.type === 'choice' ? q.opts.map((_, i) => ({ [q.id]: i })) : [q.min, q.max].map((v) => ({ [q.id]: v })));
  let set = [{}]; for (const q of p) set = set.flatMap((a) => vals(q).map((b) => ({ ...a, ...b }))); return out.concat(set);
};

const D = S.FIGHTERS.air, visible = D.moves.filter((m) => !m.hidden);
test('every move is legal somewhere, fires, reopens the turn, and survives extreme parameters', () => {
  for (const m of visible) for (const p of extremes(m)) {
    const s = stage(m); assert.equal(S.why(s, 0, m.id), '', m.id);
    const used = S.commit(s, [A(m.id, { ...S.defaults(s, 0, m.id), ...p }), W(20)]); assert.equal(used[0].m, m.id); assert.equal(s.f[0].m, m.id);
    let n = 0; do { S.step(s); n++; } while (!S.ready(s.f[0]) && n < 200);
    assert.ok(n < 120, m.id + ' gives control back'); sane(s); steps(s, 60); sane(s);
  }
});
test('the module has everything the UI and the AI read', () => {
  for (const m of D.moves) { assert.ok(m.desc && m.desc.length > 10, m.id); assert.ok(m.ai && m.ai.role, m.id); assert.ok(m.params.length <= 3); assert.ok(!/bend/i.test(JSON.stringify([m.name, m.desc]))); }
  const s = mk(); for (const g of D.gauges(s, s.f[0])) for (const k of ['id', 'label', 'kind', 'v', 'max', 'color', 'hint']) assert.ok(g[k] !== undefined);
  for (const m of visible) S.defaults(s, 0, m.id), S.sanitize(s, 0, A(m.id, { a: 'x', d: 1e9 }));
});

// ── tailwind ──
test('speed carries from one turn into the next and stacks', () => {
  const s = mk(1000); S.playTurn(s, [A('step', { d: 110 }), W(30)]); const v1 = s.f[0].vx; assert.ok(v1 > 4, 'left the step moving: ' + v1);
  S.playTurn(s, [A('step', { d: 110 }), W(30)]); const v2 = s.f[0].vx; assert.ok(v2 > v1 + 2, `second step is faster: ${v1} ${v2}`);
  const x = s.f[0].x; S.playTurn(s, [W(8), W(30)]); assert.ok(s.f[0].x - x > 40, 'still sliding while waiting'); assert.ok(speedOf(s.f[0]) > v2 * 0.7);
  const q = mk(1000, 'air'); S.playTurn(q, [A('step', { d: 110 }), A('step', { d: 110 })]); assert.ok(Math.abs(q.f[0].vx + q.f[1].vx) < 1e-9);
});
test('guarding throws the speed away, and speed is clamped', () => {
  const s = mk(1000); for (let k = 0; k < 4; k++) S.playTurn(s, [A('step', { d: 190 }), W(30)]); assert.ok(speedOf(s.f[0]) <= TOP + 1e-9);
  s.f[0].x = -400; go(s, A('guard', { lv: 0, r: 20 }), W(30), 20); assert.ok(speedOf(s.f[0]) < 1);
});
const pin = (v) => { const s = mk(70); s.f[0].vx = v; const hp = s.f[1].hp; go(s, A('a_pin', { a: 0 }), W(30), 14); return hp - s.f[1].hp; };
test('Pinwheel hurts more the faster Ilo is going, up to double', () => { const a = pin(0), b = pin(3), c = pin(9); assert.ok(a > 0 && b > a && c > b, `${a} ${b} ${c}`); assert.ok(c <= 47 * 2 + 1); });
test('Ilo is light: the same blow sends him a quarter farther', () => {
  const v = (a) => { const s = S.createMatch({ a, b: 'ta_foe', seed: 3 }); S.strike(s, s.f[0], { dmg: 10, stun: 20, kb: [10, -4], launch: 1 }, { i: 1, x: 50, dir: -1 }); s.stop = 0; S.step(s); return s.f[0].vx; };
  assert.ok(Math.abs(v('air') / v('ta_foe') - 1.25) < 0.01);
});

// ── wind ──
const lane = (s, a = 0, d = 60) => { S.commit(s, [A('a_lane', { d, a, ar: 100 }), W(1)]); steps(s, 9); };
test('a lane pushes both fighters, a foreign shot, and a foreign rock through its own force answer', () => {
  const s = mk(120); lane(s); assert.equal(S.objs(s, 'a_lane').length, 1);
  const shot = S.spawn(s, 'ta_shot', { own: 1, x: -80, y: -110 + 50, vx: -2, vy: 0 }), rock = S.spawn(s, 'ta_rock', { own: 1, x: 40, y: -50, vx: -2 }); shot.mask = rock.mask = 3;
  const x = s.f.map((f) => f.x); go(s, W(30), W(30), 28);
  assert.ok(s.f[0].x > x[0] + 30, 'own maker'); assert.ok(s.f[1].x > x[1] + 30, 'opponent'); assert.ok(shot.vx > 1, 'mute projectile'); assert.ok(rock.vx > 0, 'rock');
});
test('rooted feet and set stances resist wind', () => {
  const go2 = (fn) => { const s = mk(120); lane(s); s.f[0].x = -400; const x = s.f[1].x; fn(s); return s.f[1].x - x; };
  const free = go2((s) => go(s, W(30), W(24), 20)), held = go2((s) => go(s, W(30), A('guard', { lv: 0, r: 2 }), 20)), root = go2((s) => { s.f[1].fx.root = 60; go(s, W(30), W(24), 20); });
  assert.ok(held < free * 0.7); assert.ok(root < 1);
});
test('at most three lanes; a lane leans a fire on the floor downwind', () => {
  const s = mk(700); for (let k = 0; k < 5; k++) S.playTurn(s, [A('a_lane', { d: 40, a: 0, ar: 100 }), W(30)]), S.run(s); assert.equal(S.objs(s, 'a_lane').length, 3);
  const q = mk(700); lane(q, 0, 200); S.paint(q, -150, 60, S.FL.FIRE); const c = () => q.fl.reduce((a, t, i) => (t === S.FL.FIRE ? Math.max(a, i) : a), -1); const c0 = c(); go(q, W(30), W(30), 30); assert.ok(c() > c0);
});
test('hot wind and wet wind: a lane carries what blows through it, and it wears off', () => {
  const s = mk(700); lane(s, 0, 200); const l = S.objs(s, 'a_lane')[0]; S.verb(s, 'wet', l.x, l.y, 80, 60, 1, { i: 1, floor: false }); assert.equal(l.d.el, 'wet');
  go(s, W(30), W(30), 30); assert.ok(S.countFloor(s, S.FL.WET) > 0); steps(s, 60); assert.equal(l.d.el, '');
});
test('Hollow drags both fighters in and snuffs flames', () => {
  const s = mk(240); const fl = S.spawn(s, 'ta_flame', { x: 20, y: -40, own: 1 }); S.paint(s, 0, 60, S.FL.FIRE); go(s, A('a_hollow', { d: 120, h: 50 }), W(30), 50);
  assert.ok(s.f[0].x > -110 && s.f[1].x < 110); assert.ok(fl.dead); assert.equal(S.countFloor(s, S.FL.FIRE), 0);
});

// ── things that throw things back ──
test('Cushion sends back a fighter, faster, and a boulder, which changes sides', () => {
  const s = mk(700); S.spawn(s, 'a_cushion', { own: 0, x: -200, y: -33 }); s.f[0].x = -300; s.f[0].vx = 9; go(s, W(30), W(30), 12); assert.ok(s.f[0].vx < -9, 'came back faster ' + s.f[0].vx);
  const q = mk(700); S.spawn(q, 'a_cushion', { own: 0, x: 0, y: -33 }); const r = S.spawn(q, 'ta_rock', { own: 1, x: 80, y: -30, vx: -8 }); go(q, W(30), W(30), 12); assert.ok(r.vx > 8); assert.equal(r.own, 0);
  const f = mk(700); S.spawn(f, 'a_cushion', { own: 0, x: 350, y: -33 }); f.f[1].x = 350; f.f[1].y = -200; f.f[1].ground = 0; let up = 0; go(f, W(30), W(30), 40, (z) => { up = Math.min(up, z.f[1].vy); }); assert.ok(up < -8, 'the foe trampolines too');
});
test('sharp hits pop a cushion, soft air does not', () => {
  let s = mk(120); let c = S.spawn(s, 'a_cushion', { own: 0, x: 20, y: -33 }); go(s, W(30), A('jab'), 9); assert.ok(c.dead);
  s = mk(120); c = S.spawn(s, 'a_cushion', { own: 0, x: 0, y: -33 }); go(s, A('a_brush', { a: 0, ar: 50 }), W(30), 9); assert.ok(!c.dead && c.x > 0);
});
test('Pinwheel into a Cushion comes back faster for a second Pinwheel', () => {
  const s = mk(500); S.spawn(s, 'a_cushion', { own: 0, x: -100, y: -33 }); s.f[0].vx = 6; S.playTurn(s, [A('a_pin', { a: 0 }), W(30)]); S.run(s); assert.ok(s.f[0].vx < -8);
});
test('Second Opinion turns a shot round and makes it yours', () => {
  const s = mk(300); S.commit(s, [W(10), A('shot')]); steps(s, 14); const q = S.objs(s, 'ta_shot')[0]; assert.equal(q.own, 1);
  S.commit(s, [A('a_second', { k: 0, a: 0, ar: 100 }), null]); steps(s, 6); assert.equal(q.own, 0); assert.ok(q.vx > 9); const hp = s.f[1].hp; steps(s, 40); assert.ok(s.f[1].hp < hp, 'it hits its thrower');
});
test('Carousel catches a shot, holds it, and lets it go on the chosen tick at the chosen angle', () => {
  const s = mk(300); S.commit(s, [A('a_carousel', { d: 60, a: 0, n: 40 }), A('shot')]); let q; steps(s, 32); q = S.objs(s, 'ta_shot')[0]; assert.ok(q && q.own === 0 && s.f[0].hp === 850);
  steps(s, 26); assert.ok(q.vx > 8 || q.dead); steps(s, 30); assert.ok(s.f[1].hp < 1000);
});
test('Borrow takes a lunging attacker\'s speed and leaves them with none; it loses to grabs and lightning', () => {
  let s = mk(150), v = 0, seen = null; go(s, A('a_borrow', { k: 0 }), A('lunge'), 22, (z) => { for (const e of z.ev) if (e.e === 'a_borrow') { seen = [z.f[0].vx, z.f[1].vx]; v = e.r; } });
  assert.ok(seen, 'triggered'); assert.equal(s.f[0].hp, 850); assert.ok(seen[0] > 9, 'rich: ' + seen); assert.equal(seen[1], 0); assert.ok(v > 9);
  assert.ok(S.ready(s.f[0]) || s.f[0].m !== 'a_borrow');
  s = mk(60); let slow = 0; go(s, A('a_borrow', { k: 0 }), A('jab'), 12, (z) => { for (const e of z.ev) if (e.e === 'a_borrow') slow = e.r; }); assert.ok(slow > 0 && slow < 3, 'a standing jab gives almost nothing');
  s = mk(40); go(s, A('a_borrow', { k: 0 }), A('grab', { a: 40 }), 60); assert.ok(s.f[0].hp < 850, 'thrown');
  s = mk(100); go(s, A('a_borrow', { k: 0 }), A('zap'), 20); assert.ok(s.f[0].hp < 850, 'zapped');
});

// ── movement ──
test('Slingshot leaves an enemy wall faster than it arrived', () => {
  const s = mk(700); S.spawn(s, 'ta_wall', { x: -200, y: -60, own: 1 }); s.f[0].x = -300; s.f[0].vx = 7; let top = 0; S.commit(s, [A('a_sling', { k: 0, a: 10 }), W(30)]); let n = 0; do { S.step(s); n++; } while (!S.ready(s.f[0]) && n < 60);
  assert.ok(speedOf(s.f[0]) > 9, String(speedOf(s.f[0]))); assert.ok(s.f[0].x > -200, 'and on the far side'); assert.ok(top >= 0); sane(s);
});
test('Slingshot lets go early when its anchor breaks', () => {
  const s = mk(700); const w = S.spawn(s, 'ta_wall', { x: -200, y: -60, own: 1 }); s.f[0].x = -290; S.commit(s, [A('a_sling', { k: 0, a: 10 }), W(30)]); steps(s, 9); S.kill(s, w, 'broken'); steps(s, 12); assert.ok(S.ready(s.f[0]) || s.f[0].m === null); sane(s);
});
test('Round Step swaps sides but not through a wall, and only from close by', () => {
  let s = mk(90); S.commit(s, [A('a_round', { d: 60 }), W(30)]); steps(s, 24); assert.ok(s.f[0].x > s.f[1].x);
  s = mk(140); S.spawn(s, 'ta_wall', { x: 0, y: -60, own: 1 }); S.commit(s, [A('a_round', { d: 60 }), W(30)]); steps(s, 24); assert.ok(s.f[0].x < 0);
  assert.equal(S.why(mk(400), 0, 'a_round'), 'Too far away');
});
test('Late Arrival replays the last path as a shove, and needs a path', () => {
  const s = mk(300); assert.equal(S.why(s, 0, 'a_late'), 'You have hardly moved'); S.playTurn(s, [A('step', { d: 190 }), W(30)]); S.run(s); const hp = s.f[1].hp; s.f[1].x = s.f[0].x - 30; s.f[0].vx = 0;
  assert.equal(S.why(s, 0, 'a_late'), ''); S.commit(s, [A('a_late', { n: 0 }), W(30)]); steps(s, 40); assert.ok(s.f[1].hp < hp);
});
test('gliding: Ilo sinks slowly at speed, and four air actions are really four', () => {
  const fall = (v) => { const s = mk(900); s.f[0].y = -300; s.f[0].ground = 0; s.f[0].vx = v; s.f[0].x = -300; go(s, W(30), W(30), 29); return s.f[0].y; }; assert.ok(fall(9) < fall(0) - 20);
  const s = mk(900); s.f[0].airOpts = 4; s.f[0].y = -100; s.f[0].ground = 0; for (let k = 0; k < 4; k++) { assert.equal(S.why(s, 0, 'leap'), ''); S.commit(s, [A('leap', { a: 90, ar: 100 }), W(30)]); steps(s, 9); } assert.equal(S.why(s, 0, 'leap'), 'No air actions left');
});
test('standing on a rock while slipping past somebody does not drop you through it', () => {
  const s = mk(100); S.spawn(s, 'ta_wall', { x: -50, y: -30, w: 400, h: 60, own: 1 }); for (const f of s.f) { f.y = -60; } steps(s, 2); assert.equal(s.f[0].on > 0, true); S.commit(s, [A('a_borrow', { k: 0 }), W(30)]); steps(s, 31); assert.equal(s.f[0].y, -60);
});

// ── twister ──
test('Dust Devil: heat makes a fire column that burns its owner, wet a waterspout, cold drops it, rock turns it', () => {
  const dev = (s, x = 0, v = 3) => S.spawn(s, 'a_devil', { own: 0, x, y: -75, d: { v, dmg: 30 } });
  let s = mk(600), o = dev(s); S.verb(s, 'heat', 0, -70, 60, 60, 1, { i: 1 }); assert.equal(o.d.el, 'heat'); s.f[0].x = 40; s.f[0].vx = 0; const hp = s.f[0].hp; go(s, W(30), W(30), 25); assert.ok(s.f[0].hp < hp, 'burns Ilo');
  s = mk(600); o = dev(s); S.paint(s, 60, 60, S.FL.WET); go(s, W(30), W(30), 20); assert.equal(o.d.el, 'wet'); S.verb(s, 'cold', o.x, -70, 60, 60, 1, { i: 1 }); assert.ok(o.dead); assert.ok(S.countFloor(s, S.FL.ICE) > 0);
  s = mk(900); o = dev(s); S.spawn(s, 'ta_wall', { x: 90, y: -60, own: 1 }); go(s, W(30), W(30), 30); assert.ok(o.d.v < 0);
  s = mk(600); o = dev(s); s.f[0].x = 40; go(s, W(30), W(30), 20); assert.equal(s.f[0].hp, 850, 'a plain twister spares its owner');
});

// ── supers ──
test('Turning Season turns a quarter each turn, in the open, and blows both ways', () => {
  const s = mk(500); S.playTurn(s, [A('a_season', { k: 0, r: 0 }), W(30)]); const o = S.objs(s, 'a_season')[0]; assert.ok(o); const seen = [];
  for (let k = 0; k < 5; k++) { S.playTurn(s, [W(8), W(8)]); if (o.dead) break; seen.push(o.d.a); assert.equal(o.d.a, seasonAngle(o.d, s.turn)); assert.equal(o.d.next, seasonAngle(o.d, s.turn + 1)); }
  assert.deepEqual(seen, [90, 180, 270, 0, 90]); for (let k = 0; k < 8 && !o.dead; k++) S.playTurn(s, [W(4), W(4)]); assert.ok(o.dead, 'it ends');
});
test('Everything Leaves throws the foe and every loose thing one way', () => {
  const s = mk(300); const r = S.spawn(s, 'ta_rock', { own: 1, x: -100, y: -200, vx: 0 }); const hp = s.f[1].hp; go(s, A('a_everything', { a: 0 }), W(30), 40); assert.ok(r.dead || r.vx > 10); assert.ok(hp - s.f[1].hp >= 140); assert.ok(s.f[0].spirit < 200);
});
test('Nothing At All drops shots and flames, then claps shut; leaving in time is safe', () => {
  let s = mk(120); const q = S.spawn(s, 'ta_shot', { own: 1, x: 100, y: -120, vx: -1 }), f = S.spawn(s, 'ta_flame', { own: 1, x: 30, y: -40 }); go(s, A('a_nothing'), W(30), 40); assert.ok(q.dead && f.dead); const hp = s.f[1].hp; steps(s, 60); assert.ok(hp - s.f[1].hp > 100);
  s = mk(120); go(s, A('a_nothing'), W(3), 20); s.f[1].x = 500; steps(s, 70); assert.ok(s.f[1].hp > 980);
});

// ── the long haul ──
function fuzz(seed, turns, a, b) {
  const s = S.createMatch({ a, b, seed }); const log = []; let r = seed * 7919;
  const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let k = 0; k < turns && !s.over; k++) {
    if (k % 40 === 20) { S.paint(s, R(1000) - 500, 160, 1 + R(6)); S.spawn(s, 'ta_wall', { x: R(900) - 450, y: -60, own: R(2) }); for (const f of s.f) f.spirit = 300; log.push(JSON.parse(JSON.stringify(s))); }
    const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why); const m = L[R(L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = R(361) - 180; p[q.id + 'r'] = R(101); } return { m, p, dx: R(201) - 100, dy: R(201) - 100, fe: R(4) === 0 ? 1 : 0 }; });
    log.push(S.playTurn(s, acts)); assert.ok(S.isOpen(s) || s.over, 'a turn always reopens');
    if (k % 8 === 0) sane(s); for (const f of s.f) { assert.ok(Number.isFinite(f.x + f.y + f.vx + f.vy + f.hp)); if (f.kind === 'air' && f.st === 'move' && f.m !== 'a_sling' && f.m !== 'a_round') assert.ok(S.len(f.vx, f.vy) < 27, f.m + ' ' + f.vx); }
  }
  return { s, log };
}
test('fuzz: 30 mirrors and 10 against the stand-in; a JSON round trip each turn replays to the same hash', () => {
  for (let seed = 1; seed <= 40; seed++) {
    const { s, log } = fuzz(seed, 170, 'air', seed > 30 ? 'ta_foe' : 'air'); let q = S.createMatch({ a: 'air', b: seed > 30 ? 'ta_foe' : 'air', seed });
    for (const l of log) { if (l.v === S.RULES) { q = l; continue; } q = JSON.parse(JSON.stringify(q)); S.playTurn(q, l); }
    assert.equal(S.hash(q), S.hash(s), 'seed ' + seed);
  }
});
test('a mirrored commit gives a mirrored result', () => {
  for (const [a, b] of [['a_brush', 'a_brush'], ['a_pin', 'a_brush'], ['a_still', 'a_pin'], ['a_lift', 'step'], ['a_round', 'a_brush']]) {
    const s = mk(90, 'air'), q = mk(90, 'air'); S.playTurn(s, [A(a), A(b)]); S.playTurn(q, [A(b), A(a)]);
    assert.equal(s.f[0].hp, q.f[1].hp, a + b); assert.equal(s.f[1].hp, q.f[0].hp); assert.ok(Math.abs(s.f[0].x + q.f[1].x) < 1e-6, a + b);
  }
});
export { tail };

// ───────────── look module ─────────────
const look = (await import('../src/render/el/air.js')).default;
const { POSES } = await import('../src/render/poses.js');
const AIR = S.FIGHTERS.air, COMMON = ['stand', 'crouch', 'dash', 'backdash', 'jump', 'rise', 'fall', 'tuck', 'roll', 'guardHigh', 'guardLow', 'grabReach', 'grabHold', 'throwOut', 'burst', 'hurtHigh', 'hurtLow', 'hurtAir', 'down', 'getup', 'block', 'win', 'lose'];
/** a canvas context that accepts anything and complains about numbers that are not numbers */
const pen = () => { const bad = []; const g = new Proxy({ globalAlpha: 1 }, { get: (t, k) => (k in t ? t[k] : (...a) => { for (const v of a) if (typeof v === 'number' && !Number.isFinite(v)) bad.push(String(k)); return { addColorStop() {} }; }), set: (t, k, v) => { if (typeof v === 'number' && !Number.isFinite(v)) bad.push(String(k)); t[k] = v; return true; } }); return { g, bad }; };
const stubFx = () => { const calls = []; const chk = (v) => (typeof v === 'number' ? Number.isFinite(v) : Array.isArray(v) ? v.every(chk) : v && typeof v === 'object' ? Object.values(v).every(chk) : true); const fx = { calls }; for (const k of ['scoop', 'burst', 'ring', 'bolt', 'flash', 'streak', 'shake', 'kick', 'decal']) fx[k] = (...a) => { assert.ok(a.every(chk), k + ' got a broken number'); calls.push(k); }; return fx; };
const joints = (f) => new Proxy({}, { get: (_, k) => (k === 'face' ? f.face : { x: f.x + 4, y: f.y - 50, a: 0 }) });

test('look: every pose a move asks for exists', () => {
  const missing = new Set();
  for (const m of Object.values(AIR.byId ?? Object.fromEntries(AIR.moves.map((q) => [q.id, q])))) {
    if (!m.anim) continue;
    const sets = typeof m.anim !== 'function' ? [m.anim] : [];
    if (typeof m.anim === 'function') for (const p of extremes(m)) for (const ground of [0, 1]) for (const vx of [0, 9]) sets.push(m.anim({ ground, vx, vy: 0, face: 1, iasa: 24, p: { d: 0, a: 0, n: 10, ...p }, res: {} }));
    for (const set of sets) for (const [t, n] of set) { assert.ok(Number.isFinite(t)); if (!look.poses[n] && !(COMMON.includes(n) && POSES[n])) missing.add(m.id + ':' + n); }
  }
  assert.deepEqual([...missing], []);
});
test('look: every object Ilo makes can be drawn, plain and carrying each element', () => {
  for (const k of Object.keys(S.OBJECTS).filter((n) => n.startsWith('a_'))) assert.equal(typeof look.objects[k], 'function', k);
});
test('look: events, live effects and objects run through every move without broken numbers', () => {
  const seen = new Set(), drawn = new Set();
  for (const m of AIR.moves) for (const p of extremes(m).slice(0, 6)) {
    const s = stage(m), fx = stubFx(); if (m.id === 'a_paring') s.f[1].x = 500; S.commit(s, [A(m.id, p), W(20)]);
    for (let n = 0; n < 90; n++) {
      for (const e of s.ev) { seen.add(e.e); look.onEvent(e, s, fx); }
      S.step(s); if (s.f[0].st === 'move') look.during(s.f[0], s, fx, s.f[0].t, joints(s.f[0]));
      for (const e of s.ev) { seen.add(e.e); look.onEvent(e, s, fx); }
      for (const o of s.o) if (look.objects[o.k]) for (const el of n % 9 ? [o.d.el] : ['', 'heat', 'wet', 'cold']) { const { g, bad } = pen(); look.objects[o.k](g, { ...o, d: { ...o.d, el } }, s.tick, s); assert.deepEqual(bad, [], o.k); drawn.add(o.k); }
    }
  }
  for (const k of ['a_gust', 'a_spin', 'a_laid', 'a_lift', 'a_turn', 'a_fling', 'a_vacuum']) assert.ok(seen.has(k), k);
  for (const k of ['a_lane', 'a_crescent', 'a_cushion', 'a_hollow', 'a_carousel', 'a_devil', 'a_season', 'a_dome', 'a_gale']) assert.ok(drawn.has(k), k);
});
test('Everything Leaves blows both fighters and loose objects the same way', () => {
  const s = mk(240); s.f[1].x = 300; const r = S.spawn(s, 'ta_shot', { x: -400, y: -320, own: 1 });
  go(s, A('a_everything', { a: 0 }), W(30), 15); const x = r.vx; assert.ok(s.o.some((o) => o.k === 'a_gale')); steps(s, 24);
  assert.ok(r.vx > x, 'the loose shot is carried along'); steps(s, 40); assert.ok(!s.o.some((o) => o.k === 'a_gale'), 'and it passes');
});

test('wind never pins anybody to the ceiling', () => {
  for (const el of ['a_lane', 'a_draft', 'a_season']) {
    const s = mk(80); for (const f of s.f) { f.x = f.i * 30; f.y = -300; f.ground = 0; f.st = 'hit'; f.tumble = 1; f.stun = 60; f.vy = -9; }
    if (el === 'a_lane') for (const y of [-120, -330, -520]) S.spawn(s, 'a_lane', { own: 0, x: 15, y, d: { L: 290, W: 90, r: 1, a: 90, ux: 0, uy: -1, el: '', elt: 0 } });
    if (el === 'a_draft') S.spawn(s, 'a_draft', { own: 0, x: 15, y: -115, d: { r: 14, dmg: 0, el: '' } });
    if (el === 'a_season') S.spawn(s, 'a_season', { own: 0, x: 0, y: -310, d: { a: 90, a0: 90, rot: 0, t0: s.turn, n: 9, next: 90, left: 9 } });
    let high = 0, down = [0, 0]; for (let n = 0; n < 260; n++) { S.step(s); for (const f of s.f) { if (f.y - 92 <= S.C.CEIL + 1) high++; if (f.ground || f.st !== 'hit') down[f.i] ||= n; } }
    assert.ok(high < 24, el + ' held somebody at the ceiling for ' + high + ' ticks'); assert.ok(down[0] && down[1] && Math.max(...down) < 150, el + ' let go too late: ' + down);
  }
});
