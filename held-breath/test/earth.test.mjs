// Dolmen: every move, every rock state, and the promises made in the move descriptions.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/earth.js';
import '../src/fighters/air.js';
import look from '../src/render/el/earth.js';
import { POSES } from '../src/render/poses.js';
S.C.SOON = 0; S.C.LIFE = 1; // these tests look at single moves, on a plain clock and with full health; test/rules.test.mjs plays by the real rules

if (!S.OBJECTS.t_shot) S.defineObject('t_shot', {
  mat: 'shot', w: 14, h: 14, life: 90, hit: () => ({ dmg: 40, stun: 16, kb: [4, 0], el: 'fire' }), landed: (s, o) => S.kill(s, o, 'hit'),
  tick(s, o) { for (const q of s.o) if (q !== o && S.isSolid(q) && S.overlap(o.x, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) { S.strikeObj(s, q, null, { dmg: 20, el: 'fire' }); S.kill(s, o, 'wall'); return; } },
});
if (!S.OBJECTS.t_ice) S.defineObject('t_ice', { mat: 'ice', w: 30, h: 90, hp: 80, solid: true, strikable: true, max: 2 });

const A = (m, p = {}, x = {}) => ({ m, p, ...x }), W = (n = 30) => A('wait', { n });
const mk = (gap = 200, seed = 7) => { const s = S.createMatch({ a: 'earth', b: 'earth', seed }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; return s; };
const evs = (s, acts, max) => { const ev = []; S.playTurn(s, acts, (q) => ev.push(...q.ev), max); return ev; };
/** keep playing with both sides waiting for n ticks */
const idle = (s, n) => { const ev = []; for (let k = 0; (k < n || !S.isOpen(s)) && !s.over && k < n + 200; k++) { if (S.isOpen(s)) S.commit(s, [W(4), W(4)]); S.step(s); ev.push(...s.ev); } return ev; };
/** play one move for player one while the other waits, then let everything settle */
const act = (s, a, b = W(), n = 60) => [...evs(s, [a, b]), ...idle(s, n)];
const rocks = (s, k) => s.o.filter((o) => !o.dead && (k ? o.k === k : /^e_(slab|pillar|boulder|plate)$/.test(o.k)));
const has = (ev, e, i) => ev.some((q) => q.e === e && (i === undefined || q.i === i));
const raise = (s, d = 62, h = 104, l = 0) => { act(s, A('e_rampart', { d, h, l }), W(), 34); const o = rocks(s, 'e_slab').at(-1); assert.ok(o, 'a slab stands'); return o; };
const finite = (s) => { for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.spirit, f.breath, f.res.foot, f.res.plates]) assert.ok(Number.isFinite(v)); for (const o of s.o) for (const v of [o.x, o.y, o.vx, o.vy, o.w, o.h, o.hp]) assert.ok(Number.isFinite(v), o.k); };

const DEF = S.FIGHTERS.earth;
test('metadata: every move has a description, an ai hint and sane numbers', () => {
  for (const m of DEF.moves) {
    assert.ok(m.desc && m.desc.length > 10, m.id); assert.ok(m.ai, m.id); assert.ok(m.params.length <= 3, m.id); assert.ok(m.anim, m.id);
    if (!m.hidden && m.cat !== 'move') assert.ok(m.ai.range || ['guard', 'roll'].includes(m.id), m.id);
  }
  assert.equal(DEF.hp, 1050); assert.equal(DEF.airOpts, 1);
});

/** a state in which a given move is legal */
function ready(id) {
  const s = mk(120); s.f[0].spirit = 300; s.f[0].res.foot = 3; const m = DEF.byId[id];
  if (id === 'e_shrug') s.f[0].res.plates = 2;
  if (id === 'e_vault' || id === 'e_rollcall') raise(s, 62);
  if (id === 'e_home') { raise(s, 200); s.f[0].x = -200; s.f[1].x = -60; }
  if (m.air === 'a') { s.f[0].y = -160; s.f[0].ground = 0; s.f[0].x = -100; }
  return s;
}
test('every move fires from a legal state, at the ends of every parameter, and the turn reopens', () => {
  for (const m of DEF.moves) {
    if (m.hidden) continue; const sets = [{}];
    for (const q of m.params) for (const end of [0, 1]) { const p = {}; if (q.type === 'aim') { p[q.id] = end ? q.max : q.min; p[q.id + 'r'] = end ? 100 : 0; } else p[q.id] = q.type === 'toggle' ? end : q.type === 'choice' ? (end ? q.opts.length - 1 : 0) : end ? q.max : q.min; sets.push(p); }
    for (const p of sets) {
      const s = ready(m.id); assert.equal(S.why(s, 0, m.id), '', m.id); const used = S.commit(s, [A(m.id, p), W()]); assert.equal(used[0].m, m.id);
      S.run(s); assert.ok(S.isOpen(s) || s.over, m.id); idle(s, 150); finite(s); assert.ok(s.f[0].st !== 'held' && s.f[1].st !== 'held', m.id);
    }
  }
});

test('Rampart raises a slab that stays, blocks the way and can be stood on', () => {
  const s = mk(400), o = raise(s, 80); assert.equal(o.h, 104); assert.ok(S.isSolid(o)); idle(s, 200); assert.ok(!o.dead);
  S.playTurn(s, [A('step', { d: 160 }), W()]); idle(s, 10); assert.ok(s.f[0].x <= o.x - 13 - 17 + 0.01, 'cannot walk through');
  s.f[0].y = -220; s.f[0].x = o.x; s.f[0].ground = 0; idle(s, 60); assert.equal(s.f[0].y, -104); assert.equal(s.f[0].on, o.id);
});
test('Rampart under someone launches them', () => { const s = mk(100); const ev = evs(s, [A('e_rampart', { d: 100 }), W()]); assert.ok(has(ev, 'hit', 1) || has(idle(s, 20), 'hit', 1)); });
test('four rocks per player: the oldest crumbles', () => { const s = mk(700); for (const d of [60, 110, 160, 210]) raise(s, d); s.f[0].x = -500; raise(s, 60); assert.equal(rocks(s).length, 4); });
test('a slab stops a projectile from either side, and Dolmen\'s own stones too', () => {
  for (const dir of [1, -1]) {
    const s = mk(400), o = raise(s, 100); S.spawn(s, 't_shot', { own: dir > 0 ? 0 : 1, x: o.x - dir * 90, y: -50, vx: dir * 9 }); const hp = o.hp; const ev = idle(s, 60); assert.ok(o.hp < hp); assert.ok(!has(ev, 'hit'));
  }
  const s = mk(260), o = raise(s, 130); act(s, A('step', { d: -60 })); act(s, A('e_bowl', { a: 0, ar: 100 })); assert.equal(s.f[1].hp, 1050); assert.ok(o.dead || o.hp < o.d.hp0);
});
test('a slab stops a long strike', () => { const s = mk(70); s.f[0].x = -40; s.f[1].x = 40; S.spawn(s, 'e_slab', { own: 1, x: 0, y: -52, h: 104, hp: 110, d: { s: 'rest', firm: 1, H: 104, hp0: 110, m: 0, hot: 0, heat: 0, wet: 0, frost: 0, zap: 0, dir: 1, lean: 0, r: 0, sunk: 0, b: 0, jolt: 0, src: 0 } }); act(s, A('e_gravel')); assert.equal(s.f[1].hp, 1050); });

test('raise then shatter: the slab becomes shards that reach past it, and rubble stays', () => {
  const s = mk(230), o = raise(s, 62), hp = s.f[1].hp; const ev = act(s, A('e_palm', { a: 0, w: 14 })); assert.ok(o.dead); assert.ok(has(ev, 'e_burst')); assert.ok(s.f[1].hp < hp - 60, 'a cone hurts more than one shard: ' + (hp - s.f[1].hp)); assert.ok(s.o.some((q) => q.k === 'e_rubble'));
  const t = mk(230); act(t, A('e_palm', { a: 0, w: 14 })); assert.equal(t.f[1].hp, 1050, 'without rock the palm is short');
});
test('raise then Freight: the slab carries the opponent into the wall', () => {
  const s = mk(230); s.f[0].x = 330; s.f[1].x = 500; const o = raise(s, 70); const ev = act(s, A('e_freight', { d: 400, k: 0 }), W(), 90);
  assert.ok(has(ev, 'hit', 1)); assert.ok(has(ev, 'slam', 1), 'slammed'); assert.ok(o.x > 520); assert.ok(1050 - s.f[1].hp >= 95); assert.ok(!o.dead);
});
test('Freight carries further on ice and passes the push to a second slab', () => {
  const far = (paint) => { const s = mk(900); s.f[0].x = -400; const o = raise(s, 70); if (paint) S.paint(s, 0, 1200, S.FL.ICE); act(s, A('e_freight', { d: 200, k: 0 }), W(), 120); return o.x; };
  assert.ok(far(1) > far(0) + 80);
  const s = mk(1100); s.f[0].x = -400; const a = raise(s, 70), b = raise(s, 200), x = b.x; act(s, A('e_freight', { d: 460 }), W(), 80); assert.ok(b.x > x + 60); assert.ok(a.x < b.x - 25);
});
test('someone standing on a sliding slab rides it', () => { const s = mk(600); const o = raise(s, 62); s.f[1].x = o.x; s.f[1].y = -104; s.f[1].vy = 0; s.f[1].ground = 1; s.f[1].on = o.id; idle(s, 4); const x = s.f[1].x; act(s, A('e_freight', { d: 200 }), W(), 30); assert.ok(s.f[1].x > x + 80); });
test('raise then Timber: an overhead that beats a low guard, then lies flat as a platform', () => {
  const go = (lv, n = 0) => { const s = mk(170); raise(s, 62); const ev = [...evs(s, [A('e_timber', { n }), A('guard', { lv, r: 2 })])]; for (let k = 0; k < 60; k++) { if (S.isOpen(s)) S.commit(s, [W(), A('guard', { lv, r: 2 })]); S.step(s); ev.push(...s.ev); } return [s, ev]; };
  const [s, ev] = go(0); assert.ok(has(ev, 'block', 1)); assert.ok(rocks(s, 'e_plate').length === 1); assert.equal(rocks(s, 'e_slab').length, 0);
  const [, low] = go(1); assert.ok(low.some((e) => (e.e === 'block' && e.shaky) || e.e === 'hit'), 'low guard is the wrong height');
  const t = mk(170); raise(t, 62); const hp = t.f[1].hp; act(t, A('e_timber')); assert.ok(hp - t.f[1].hp >= 95);
  const p = rocks(t, 'e_plate')[0]; t.f[0].x = p.x - p.w / 2 - 40; t.f[1].x = p.x + 200; act(t, A('e_timber')); assert.equal(rocks(t, 'e_slab').length, 1, 'a plate flips back up');
});
test('Vault perches on top or leaps off with a knee', () => {
  const s = mk(500), o = raise(s, 70); act(s, A('e_vault', { k: 0 }), W(), 12); assert.equal(s.f[0].on, o.id); assert.equal(s.f[0].y, -104);
  const t = mk(280); raise(t, 62); const ev = act(t, A('e_vault', { k: 1, a: 0, ar: 100 }), W(), 40); assert.ok(has(ev, 'hit', 1));
  const u = mk(500); assert.match(S.why(u, 0, 'e_vault'), /No rock/);
});
test('Riser launches at the chosen spot, and lifts Dolmen at distance 0', () => {
  const s = mk(240); const ev = act(s, A('e_riser', { x: 240, h: 96 }), W(), 10); assert.ok(has(ev, 'hit', 1)); assert.ok(s.f[1].y < 0); let top = 0; { const q = mk(240); S.commit(q, [A('e_riser', { x: 240, h: 96 }), W()]); for (let k = 0; k < 60; k++) { if (S.isOpen(q)) S.commit(q, [W(4), W(4)]); S.step(q); top = Math.min(top, q.f[1].y); } } assert.ok(top < -120 && top > -230, 'rides the head of the pillar, then flies: ' + top);
  const m = mk(240); act(m, A('e_riser', { x: 40 })); assert.equal(m.f[1].hp, 1050);
  const u = mk(500); act(u, A('e_riser', { x: 0, h: 96 }), W(), 8); assert.equal(u.f[0].y, -96); assert.equal(u.f[0].hp, 1050);
});
test('Quarry carries a boulder that shields the front; Bowl throws it and it stays as cover', () => {
  const s = mk(70); act(s, A('e_quarry', { z: 0 }), A('step', { d: -10 }), 12); assert.equal(rocks(s, 'e_boulder')[0].d.s, 'held'); s.f[1].x = s.f[0].x + 60; const hp = s.f[0].hp;
  const ev = evs(s, [W(), A('e_palm', { a: 0 })]); assert.ok(has(ev, 'armor', 0) || has(idle(s, 20), 'armor', 0)); assert.equal(s.f[0].hp, hp);
  const t = mk(300); act(t, A('e_quarry', { z: 1 })); assert.equal(t.f[0].res.foot, 0); const e2 = act(t, A('e_bowl', { a: 14, ar: 90, k: 0 }), W(), 150); assert.ok(has(e2, 'hit', 1)); assert.ok(1050 - t.f[1].hp >= 95); const b = rocks(t, 'e_boulder')[0]; assert.equal(b.d.s, 'rest'); assert.ok(S.isSolid(b));
});
test('a boulder can be punched back at its thrower', () => {
  const s = mk(340); act(s, A('e_quarry', { z: 0 })); S.commit(s, [A('e_bowl', { k: 1, ar: 100 }), W(3)]); let b; for (let k = 0; k < 90; k++) { if (S.isOpen(s)) { b = rocks(s, 'e_boulder')[0]; S.commit(s, [W(3), b && b.x > s.f[1].x - 130 ? A('e_gravel') : W(3)]); } S.step(s); if (b && b.own === 1) break; }
  assert.equal(b.own, 1); assert.ok(b.vx < 0); idle(s, 200); assert.ok(s.f[0].hp < 1050);
});
test('Aftershock hits low and makes the rocks it passes jump', () => {
  const s = mk(420); const o = raise(s, 120), x = o.x; act(s, A('e_quake', { r: 420, k: 0 }), W(), 60); assert.ok(o.x > x + 20); assert.ok(s.f[1].hp < 1050);
  const t = mk(200); for (let k = 0; k < 60; k++) { if (S.isOpen(t)) S.commit(t, [k ? W(4) : A('e_quake', { r: 300 }), k ? A('guard', { lv: 1, r: 2 }) : W(8)]); S.step(t); } assert.ok(t.f[1].hp >= 1040, 'a low guard holds');
});
test('Homecoming hits from behind, even through a guard that faces Dolmen', () => {
  const s = mk(120); raise(s, 200); s.f[0].x = -150; s.f[1].x = -40; const hp = s.f[1].hp; S.commit(s, [A('e_home', { w: 0, h: 1 }), A('guard', { lv: 0, r: 2 })]); const ev = []; for (let k = 0; k < 70; k++) { if (S.isOpen(s)) S.commit(s, [W(), A('guard', { lv: 0, r: 2 })]); S.step(s); ev.push(...s.ev); }
  assert.ok(has(ev, 'hit', 1)); assert.ok(s.f[1].hp < hp); const o = rocks(s, 'e_slab')[0]; assert.ok(Math.abs(o.x - s.f[0].x) < 90, 'it comes to hand');
  const u = mk(300); assert.match(S.why(u, 0, 'e_home'), /No rock/);
});
test('Stone Sleeves: each plate soaks one hit, throws ignore them, Shrug spends them', () => {
  const s = mk(60); s.f[0].res.foot = 3; act(s, A('e_sleeves', { n: 2 }), A('step', { d: -5 }), 6); assert.equal(s.f[0].res.plates, 2); assert.equal(s.f[0].res.foot, 1); s.f[1].x = s.f[0].x + 56;
  evs(s, [W(), A('e_gravel')]); idle(s, 10); assert.equal(s.f[0].res.plates, 1); assert.ok(s.f[0].hp >= 1050 - 18);
  s.f[1].x = s.f[0].x + 50; const ev = act(s, W(), A('grab', { a: 40 })); assert.ok(has(ev, 'hit', 0)); assert.equal(s.f[0].res.plates, 1);
  const t = mk(70); t.f[0].res.plates = 3; t.f[0].res.plateT = 500; act(t, A('e_shrug', { k: 0 })); assert.equal(t.f[0].res.plates, 0); assert.ok(1050 - t.f[1].hp >= 95);
});
test('Under Road passes beneath everything, bursts up from below, and wet floor throws Dolmen out', () => {
  const s = mk(200); raise(s, 62); act(s, A('e_road', { d: 280, x: 0 }), W(), 10); assert.ok(s.f[0].x > s.f[1].x + 40); assert.equal(s.f[0].res.under, 0);
  const t = mk(200); const ev = act(t, A('e_road', { d: 200, x: 1 }), W(), 10); assert.ok(has(ev, 'hit', 1));
  const w = mk(400); S.paint(w, 0, 80, S.FL.WET); act(w, A('e_road', { d: 320, x: 1 }), W(), 5); assert.ok(w.f[0].x < 0); assert.equal(w.f[0].res.ej, 1);
  const q = mk(300); S.commit(q, [A('e_road', { d: 300, x: 2 }), A('e_quake', { r: 420 })]); const e = []; for (let k = 0; k < 60; k++) { if (S.isOpen(q)) S.commit(q, [W(), W()]); S.step(q); e.push(...q.ev); } assert.ok(has(e, 'hit', 0), 'a stomp finds a digger');
});
test('Anvil Grip goes through guard and leaves them rooted', () => { const s = mk(56); evs(s, [A('e_anvil', { k: 0 }), A('guard', { lv: 0, r: 24 })]); assert.ok(1050 - s.f[1].hp >= 90); assert.ok(s.f[1].fx.root > 0); const t = mk(56); evs(t, [A('e_anvil', { k: 1 }), W()]); assert.ok(t.f[1].x < t.f[0].x); });
test('Still Ground answers a step in and a strike, but not patience, a throw or a jump', () => {
  for (const k of [0, 1, 2]) { const s = mk(300); const ev = act(s, A('e_still', { k, r: 200 }), A('step', { d: 150 }), 40); assert.ok(has(ev, 'e_answer', 0), 'answer ' + k); assert.ok(s.f[1].hp < 1050, 'answer lands ' + k); }
  const h = mk(60); const e1 = act(h, A('e_still', { k: 0, r: 120 }), A('e_palm')); assert.ok(has(e1, 'e_answer', 0)); assert.ok(h.f[1].hp < 1050); assert.ok(h.f[0].hp > 1050 - 40);
  const p = mk(90); const e2 = act(p, A('e_still', { k: 0, r: 120 }), W(), 45); assert.ok(!has(e2, 'e_answer')); assert.equal(p.f[1].hp, 1050);
  const g = mk(52); const e3 = act(g, A('e_still', { k: 0, r: 120 }), A('grab', { a: 30 })); assert.ok(!has(e3, 'e_answer')); assert.ok(g.f[0].hp < 1050);
  const c = mk(52); evs(c, [A('e_still', { k: 0, r: 120 }), W(3)]); if (S.isOpen(c)) assert.match(S.why(c, 0, 'e_still') || 'Busy', /Busy|settle/);
});
test('Footing: earned by planted acts, lost when launched', () => { const s = mk(400); act(s, A('e_quake')); act(s, A('e_gravel')); assert.equal(s.f[0].res.foot, 3); act(s, A('step', { d: 20 })); assert.equal(s.f[0].res.foot, 3); s.f[1].x = s.f[0].x + 100; act(s, W(), A('e_riser', { x: 100 })); assert.equal(s.f[0].res.foot, 0); });

test('chemistry: heat glows, touch burns, water on hot rock blasts both, cold cracks wet rock, stone grounds a bolt', () => {
  const s = mk(150); const o = raise(s, 75); S.verb(s, 'heat', o.x, -50, 60, 90, 2, { i: 1 }); assert.ok(o.d.hot > 0); s.f[1].x = o.x + 31; idle(s, 10); assert.ok(s.f[1].fx.burn > 0);
  const ev = []; S.commit(s, [W(), W()]); S.verb(s, 'wet', o.x, -50, 60, 90, 1, { i: 1 }); ev.push(...s.ev); S.step(s); ev.push(...s.ev); idle(s, 20); assert.ok(o.dead); assert.ok(has(ev, 'e_blast')); assert.ok(s.f[0].hp < 1050 && s.f[1].hp < 1050); assert.ok(s.o.some((q) => q.k === 'steam')); 
  const c = mk(300), w = raise(c, 75); S.verb(c, 'wet', w.x, -50, 60, 90, 1, { i: 1 }); const hp = w.hp; S.verb(c, 'cold', w.x, -50, 60, 90, 1, { i: 1 }); assert.ok(w.hp < hp);
  const z = mk(300), g = raise(z, 75), h2 = g.hp; S.verb(z, 'charge', g.x, -50, 40, 60, 1, { i: 1 }); assert.ok(g.hp < h2 && g.d.zap > 0);
  const hot = mk(230), r = raise(hot, 62); S.verb(hot, 'heat', r.x, -50, 60, 90, 2, { i: 1 }); act(hot, A('e_palm', { a: -20, w: 20 }), W(), 20); assert.ok(S.countFloor(hot, S.FL.FIRE) > 0, 'hot shards light the floor');
});
test('wind: a boulder curves, a slab moves only for a strong push', () => {
  const s = mk(400); act(s, A('e_quarry')); S.commit(s, [A('e_bowl', { a: 20, ar: 60 }), W()]); for (let k = 0; k < 20; k++) S.step(s); const b = rocks(s, 'e_boulder')[0], vx = b.vx; S.verb(s, 'force', b.x, b.y, 80, 80, 2, { i: 1, dx: -1, dy: 0 }); assert.ok(b.vx < vx - 3); assert.equal(b.own, 1);
  const t = mk(400), o = raise(t, 100), x = o.x; S.verb(t, 'force', o.x, -50, 60, 90, 1, { i: 1, dx: 1 }); idle(t, 20); assert.equal(o.x, x); S.verb(t, 'force', o.x, -50, 60, 90, 3, { i: 1, dx: 1 }); idle(t, 60); assert.ok(o.x > x + 40);
});
test('rock hands work on an ice wall too', () => {
  const s = mk(260); S.spawn(s, 't_ice', { own: 1, x: s.f[0].x + 60, y: -45 }); act(s, A('e_freight', { d: 200 }), W(), 50); const o = rocks(s, 'e_slab')[0]; assert.ok(o && o.d.m === 1 && o.x > -40); assert.ok(s.f[1].hp < 1050);
  const t = mk(200); S.spawn(t, 't_ice', { own: 1, x: t.f[0].x + 60, y: -45 }); act(t, A('e_palm', { w: 10, a: 0 })); assert.ok(t.f[1].hp < 1050); assert.ok(t.f[1].fx.chill > 0 || t.f[1].hp < 1000);
});
test('supers: Landmark launches and tilts, Roll Call grows with rocks, Two Hills spares the gap', () => {
  const s = mk(240); const ev = evs(s, [A('e_landmark', { x: 240, k: 0 }), W()]); assert.ok(has(ev, 'hit', 1)); assert.equal(s.o.filter((o) => o.k === 'e_tread').length, 8); const d = 1050 - s.f[1].hp; assert.ok(d >= 150 && d <= 210, 'one bar: ' + d); idle(s, 340); assert.equal(s.o.filter((o) => o.k === 'e_tread').length, 0);
  const hurt = (n) => { const t = mk(300); for (let k = 0; k < n; k++) raise(t, 60 + k * 45); t.f[0].spirit = 100; act(t, A('e_rollcall', { x: Math.round(t.f[1].x - t.f[0].x), h: 50 }), W(), 90); return 1050 - t.f[1].hp; };
  const a = hurt(1), b = hurt(4); assert.ok(a >= 60 && b > a + 60 && b <= 230, a + ' ' + b);
  const h = mk(200); h.f[0].spirit = 200; act(h, A('e_hills', { x: 0 }), W(), 110); const D = 1050 - h.f[1].hp; assert.ok(D >= 200 && D <= 300, 'two bars: ' + D);
  const g = mk(200); g.f[0].spirit = 200; act(g, A('e_hills', { x: 200 }), W(), 110); assert.equal(g.f[1].hp, 1050, 'the gap is safe'); idle(g, 60); assert.equal(g.o.filter((o) => o.k === 'e_hill').length, 0);
});
test('walking on the tilted ground: feet stay on it and it pulls downhill', () => { const s = mk(300); s.f[1].x = 500; s.f[0].spirit = 100; act(s, A('e_landmark', { x: 200, k: 0 }), W(), 20); const top = s.o.find((o) => o.k === 'e_tread' && o.d.n === 5); s.f[1].x = top.x; s.f[1].y = top.y - top.h / 2; s.f[1].ground = 1; s.f[1].on = top.id; const x = s.f[1].x; let air = 0; for (let k = 0; k < 60; k++) { if (S.isOpen(s)) S.commit(s, [W(), W()]); S.step(s); if (!s.f[1].ground) air++; } assert.ok(s.f[1].x > x + 60); assert.ok(air < 6, 'airborne ' + air); });

function fuzz(seed, turns) {
  const s = S.createMatch({ a: 'earth', b: 'earth', seed }); const log = [], seen = {}; let r = seed * 7919; const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let k = 0; k < turns && !s.over; k++) {
    if (k % 25 === 0) for (const f of s.f) f.spirit = 300;
    const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why), m = L[R(L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = R(700) - 320; p[q.id + 'r'] = R(101); p[q.id + 'x'] = R(201) - 100; p[q.id + 'y'] = R(201) - 100; } seen[m] = 1; return { m, p, dx: R(201) - 100, dy: R(201) - 100, fe: R(4) === 0 ? 1 : 0 }; });
    log.push([k % 25 === 0, S.playTurn(s, acts)]); assert.ok(S.isOpen(s) || s.over, `seed ${seed} turn ${k}: a turn always reopens`); finite(s); assert.ok(s.o.length <= S.C.MAXOBJ); for (const i of [0, 1]) assert.ok(rocks(s).filter((o) => o.own === i && o.d.s !== 'held').length <= 8);
  }
  return { s, log, seen };
}
test('fuzz against a mirror: turns reopen, nothing is NaN, and a JSON round trip replays to the same hash', () => {
  const seen = {};
  for (let seed = 1; seed <= 30; seed++) {
    const { s, log, seen: q } = fuzz(seed, 140); Object.assign(seen, q); let t = S.createMatch({ a: 'earth', b: 'earth', seed });
    for (const [fill, l] of log) { t = JSON.parse(JSON.stringify(t)); if (fill) for (const f of t.f) f.spirit = 300; S.playTurn(t, l); } assert.equal(S.hash(t), S.hash(s), 'seed ' + seed);
  }
  for (const m of DEF.moves) if (!m.hidden) assert.ok(seen[m.id], 'fuzz used ' + m.id);
});
test('no advantage to being player one', () => {
  for (const [a, b] of [['e_gravel', 'e_gravel'], ['e_palm', 'e_gravel'], ['e_rampart', 'e_riser'], ['e_anvil', 'guard'], ['e_still', 'e_palm']]) { const s = mk(70), q = mk(70); act(s, A(a), A(b)); act(q, A(b), A(a)); assert.equal(s.f[0].hp, q.f[1].hp, a + b); assert.equal(s.f[1].hp, q.f[0].hp, a + b); }
});

// ───────── against Ilo: wind on rock ─────────
const vsAir = (gap = 260) => { const s = S.createMatch({ a: 'earth', b: 'air', seed: 5 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; return s; };
/** a rock of player one's, already standing there */
const put = (s, k, x, w, h, d = {}, v = {}) => S.spawn(s, k, { own: 0, x, y: -h / 2, w, h, hp: 100, ...v, d: { s: 'rest', firm: 1, H: h, hp0: 100, m: 0, hot: 0, heat: 0, wet: 0, frost: 0, zap: 0, dir: 1, lean: 0, r: 0, sunk: 0, b: 0, jolt: 0, src: 0, sd: 9, z: 1, g: 0.34, over: 0, ...d } });
const shoveBy = (s, o, pow, dx, dy = 0) => S.verb(s, 'force', o.x, o.y, o.w + 40, o.h + 40, pow, { i: 1, dx, dy, wind: 1, fighters: false });
test('wind: a breeze rolls a boulder, only a gale moves a wall, and flying rock curves', () => {
  const s = vsAir(800), b = put(s, 'e_boulder', 0, 44, 44), w = put(s, 'e_slab', 200, 26, 100); shoveBy(s, b, 1, -1); shoveBy(s, w, 1, -1); idle(s, 40); assert.ok(b.x < -20, 'boulder ' + b.x); assert.equal(b.own, 1); assert.equal(w.x, 200, 'a wall stands in a breeze');
  shoveBy(s, w, 3, -1); idle(s, 40); assert.ok(w.x < 150, 'wall ' + w.x); assert.equal(w.d.s, 'rest'); assert.ok(S.isSolid(w));
  const q = vsAir(800), c = put(q, 'e_boulder', -100, 44, 44, { s: 'fly', firm: 0 }, { vx: 9, vy: -6, y: -120 }); shoveBy(q, c, 1.5, -1); assert.ok(c.vx < 9 && c.vx > 0); assert.equal(c.own, 1);
});
test('a caught rock goes where it is sent, and a hillside does not', () => {
  const turn = (o, s, vx, vy) => { o.vx = vx; o.vy = vy; o.own = 1; o.mask = 0; S.OBJECTS[o.k].turned(s, o); };
  const s = vsAir(300), b = put(s, 'e_boulder', 40, 44, 44, { s: 'fly', firm: 0 }, { vx: 9, vy: 0, y: -60 }); turn(b, s, -12, 0); const hp = s.f[0].hp; idle(s, 50); assert.ok(s.f[0].hp < hp, 'it hits the one who threw it');
  const q = vsAir(900), w = put(q, 'e_slab', 0, 26, 100, { s: 'slide', go: 200 }, { vx: 9 }); turn(w, q, -12, 0); assert.equal(w.d.s, 'slide'); idle(q, 60); assert.ok(w.x < -60 && w.d.s === 'rest' && S.isSolid(w), 'a wall slides back ' + w.x);
  const h = vsAir(200); h.f[0].spirit = 200; S.playTurn(h, [A('e_hills', { x: 0 }), W(30)], null, 24); const k = h.o.find((o) => o.k === 'e_hill'); assert.ok(k); turn(k, h, 15, 0); assert.equal(k.own, 0);
});
test('Ilo stands on every solid, and can pass over a wall', () => {
  for (const [k, w, h] of [['e_slab', 26, 100], ['e_pillar', 40, 110], ['e_boulder', 44, 44], ['e_plate', 100, 26]]) {
    const s = vsAir(500), o = put(s, k, 60, w, h), f = s.f[1]; f.x = 60; f.y = -h - 60; f.ground = 0; f.vx = f.vy = 0; idle(s, 90); assert.ok(f.ground, k); assert.ok(Math.abs(f.y + h) < 1.5, k + ' ' + f.y); assert.equal(f.on, o.id);
  }
  const s = vsAir(300); put(s, 'e_slab', 0, 26, 100); const f = s.f[1]; f.x = 120; f.y = -130; f.ground = 0; f.vx = f.vy = 0; const id = S.FIGHTERS.air.moves.find((m) => m.id === 'a_glide'); assert.ok(id); evs(s, [W(40), A('a_glide', { a: 0 })]); idle(s, 40); assert.ok(f.x < 0, 'over the wall: ' + f.x);
});
test('fuzz against Ilo: turns reopen, stay short, and replay to the same hash', () => {
  for (let seed = 1; seed <= 60; seed++) {
    const kinds = seed % 2 ? { a: 'air', b: 'earth' } : { a: 'earth', b: 'air' }, s = S.createMatch({ ...kinds, seed, stage: seed % 4 }), log = []; let r = seed * 7919; const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
    for (let k = 0; k < 30 && !s.over; k++) {
      if (k % 12 === 0) for (const f of s.f) f.spirit = 300;
      const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why), m = L[R(L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = R(700) - 320; p[q.id + 'r'] = R(101); p[q.id + 'x'] = R(201) - 100; p[q.id + 'y'] = R(201) - 100; } return { m, p, dx: R(3) - 1, dy: R(3) - 1 }; });
      let n = 0; log.push([k % 12 === 0, S.playTurn(s, acts, () => n++)]); assert.ok(S.isOpen(s) || s.over, `seed ${seed} turn ${k}`); assert.ok(n <= 220, `seed ${seed} turn ${k}: ${n} ticks`); for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp]) assert.ok(Number.isFinite(v)); for (const o of s.o) assert.ok(Number.isFinite(o.x + o.y + o.vx + o.vy));
    }
    let t = S.createMatch({ ...kinds, seed, stage: seed % 4 }); for (const [fill, l] of log) { t = JSON.parse(JSON.stringify(t)); if (fill) for (const f of t.f) f.spirit = 300; S.playTurn(t, l); } assert.equal(S.hash(t), S.hash(s), 'seed ' + seed);
  }
});

// ───────── the look ─────────
test('look: every pose the moves name exists, every object has a drawer and every event a handler', async () => {
  const names = new Set(), src = await (await import('node:fs/promises')).readFile(new URL('../src/fighters/earth.js', import.meta.url), 'utf8');
  for (const m of DEF.moves) { const list = typeof m.anim === 'function' ? [] : m.anim; for (const k of list || []) names.add(k[1]); } for (const q of src.matchAll(/\[\d+, '([A-Za-z_]+)'/g)) names.add(q[1]);
  for (const n of names) assert.ok(look.poses[n] || POSES[n], 'pose ' + n);
  for (const k of Object.keys(S.OBJECTS)) if (k.startsWith('e_')) assert.equal(typeof look.objects[k], 'function', k);
  const used = new Set([...src.matchAll(/emit\(s, '(e_[a-z]+)'/g)].map((q) => q[1])); assert.ok(used.size > 20); const calls = []; const fx = new Proxy({}, { get: (o, k) => (...a) => calls.push([k, ...a]) });
  for (const e of used) { const n = calls.length; look.onEvent({ e, x: 10, y: -40, w: 60, h: 100, dir: 1, n: 1, v: 1, r: 60, vx: 3, vy: 1, rock: 1, m: 0, hot: 0, up: 1, z: 1, front: 0, i: 0 }, {}, fx); assert.ok(calls.length > n, 'event ' + e); }
});
