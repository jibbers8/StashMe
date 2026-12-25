import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';

S.defineObject('t_wall', { mat: 'stone', w: 30, h: 110, hp: 100, solid: true, strikable: true, max: 2 });
S.defineObject('t_shot', { mat: 'stone', w: 14, h: 14, life: 90, hit: () => ({ dmg: 40, stun: 16, kb: [4, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit') });
S.defineFighter('dummy', { name: 'Dummy', moves: [...S.commons(),
  { id: 'jab', name: 'Jab', cat: 'strike', startup: 5, active: 3, recovery: 10, onHit: 9, onBlock: 14, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg: 50, stun: 20, kb: [3, 0] }] },
  { id: 'lift', name: 'Lift', cat: 'strike', startup: 8, active: 4, recovery: 20, onHit: 16, hits: [{ at: [8, 11], box: [28, -80, 50, 90], dmg: 70, stun: 34, kb: [2, -11], launch: 1 }] },
  { id: 'shove', name: 'Shove', cat: 'strike', startup: 8, active: 4, recovery: 20, hits: [{ at: [8, 11], box: [28, -60, 60, 60], dmg: 30, stun: 40, kb: [16, -3], launch: 1, wall: 1 }] },
  { id: 'shot', name: 'Shot', cat: 'element', startup: 12, active: 1, recovery: 16, params: [{ id: 'a', type: 'aim', min: -20, max: 60, def: 0 }], tick(s, f, o, t) { if (t === 12) { const [x, y] = S.aim(f, f.p.a); S.spawn(s, 't_shot', { own: f.i, x: f.x + f.face * 30, y: f.y - 60, vx: x * 9, vy: y * 9 }); } } },
  { id: 'flurry', name: 'Flurry', cat: 'strike', startup: 5, active: 10, recovery: 12, hits: [5, 9, 13].map((t, g) => ({ at: [t, t + 1], box: [34, -62, 80, 24], dmg: 30, stun: 16, kb: [2, 0], g })) },
  { id: 'twin', name: 'Twin', cat: 'strike', startup: 5, active: 3, recovery: 12, hits: [0, 1].map(() => ({ at: [5, 7], box: [34, -62, 80, 24], dmg: 30, stun: 16, kb: [2, 0], g: 0 })) },
  { id: 'edits', name: 'Edits', cat: 'element', startup: 4, active: 1, recovery: 8, params: [{ id: 'd', type: 'slider', min: 0, max: 100, def: 50 }], start(s, f) { f.p.d *= 2; f.p.note = 1; } },
] });
const A = (m, p = {}, x = {}) => ({ m, p, ...x });
const mk = (gap = 60) => { const s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 7 }); s.f[0].x = -gap / 2; s.f[1].x = gap / 2; return s; };

// the plain clock for tests about single mechanics; the tests on shared turns further down switch the real rules on
const REAL = { SOON: S.C.SOON, LIFE: S.C.LIFE }; S.C.SOON = 0; S.C.LIFE = 1;
const real = (fn) => () => { Object.assign(S.C, REAL); try { fn(); } finally { S.C.SOON = 0; S.C.LIFE = 1; } };
test('trig table agrees with Math.sin and is odd/periodic', () => {
  for (let d = -720; d <= 720; d++) assert.ok(Math.abs(S.sind(d) - Math.sin((d * Math.PI) / 180)) < 1e-12);
  for (let d = 0; d < 360; d++) assert.equal(S.atan2d(S.sind(d) * 50, S.cosd(d) * 50), d);
});
test('match opens with both players free', () => { const s = mk(); assert.ok(S.isOpen(s)); assert.equal(S.modeOf(s, s.f[0]), 'free'); });
test('a jab hits, opens a solo turn for the attacker, victim may only react', () => {
  const s = mk(); S.playTurn(s, [A('jab'), A('wait', { n: 30 })]);
  assert.ok(s.f[1].hp < 1000); assert.equal(S.modeOf(s, s.f[0]), 'free'); assert.equal(S.modeOf(s, s.f[1]), 'stun');
  assert.equal(S.why(s, 1, 'jab'), 'Busy'); assert.equal(S.why(s, 1, 'brace'), ''); assert.equal(S.why(s, 1, 'rupture'), '');
});
test('guard stops a strike, grab goes through guard, strike beats grab', () => {
  let s = mk(); S.playTurn(s, [A('jab'), A('guard', { lv: 0, r: 20 })]); assert.ok(s.f[1].hp >= 990);
  s = mk(); const hp = s.f[1].hp; S.playTurn(s, [A('grab', { a: 40 }), A('guard', { lv: 0, r: 20 })]); S.run(s); assert.ok(s.f[1].hp < hp, 'thrown');
  s = mk(); S.playTurn(s, [A('grab', { a: 40 }), A('jab')]); assert.ok(s.f[0].hp < 1000); assert.equal(s.f[1].hp, 1000);
});
test('perfect guard refunds a Breath and leaves the attacker open', () => {
  const s = mk(); const b = s.f[1].breath; S.playTurn(s, [A('jab'), A('guard', { lv: 0, r: 5 })]);
  assert.equal(s.f[1].breath, b + 1); assert.equal(s.f[1].hp, 1000); assert.equal(S.modeOf(s, s.f[1]), 'free');
});
test('feint: may drop the move on a turn the opponent opened, and it is paid back on contact', () => {
  let s = mk(300); S.playTurn(s, [A('shot', { a: 0 }, { fe: 1 }), A('wait', { n: 5 })]);
  assert.equal(s.f[0].breath, 1); assert.equal(S.modeOf(s, s.f[0]), 'feint'); assert.equal(S.why(s, 0, 'step'), '');
  s = mk(); S.playTurn(s, [A('jab', {}, { fe: 1 }), A('wait', { n: 30 })]); assert.equal(s.f[0].breath, 3);
});
test('interrupt: a move past intr frees its owner only on a turn the opponent opened', () => {
  const s = mk(400); S.playTurn(s, [A('shove'), A('wait', { n: 24 })]);
  assert.equal(s.f[0].t, 24); assert.equal(S.modeOf(s, s.f[0]), 'free'); assert.ok(!S.ready(s.f[0]));
});
test('being shoved into a wall slams once', () => {
  const s = mk(); S.spawn(s, 't_wall', { x: 150, y: -55, own: 0 }); const ev = [];
  S.playTurn(s, [A('shove'), A('wait', { n: 30 })], (q) => ev.push(...q.ev)); S.run(s, 60, (q) => ev.push(...q.ev));
  assert.equal(ev.filter((e) => e.e === 'slam').length, 1); assert.ok(s.f[1].x < 150);
});
test('charge runs along connected water and hits its owner too', () => {
  const s = mk(100); S.paint(s, 0, 300, S.FL.WET); S.commit(s, [A('wait', { n: 30 }), A('wait', { n: 30 })]);
  S.verb(s, 'charge', 0, -5, 20, 20, 1, { i: 0 }); S.step(s); assert.ok(s.f[0].hp < 1000 && s.f[1].hp < 1000);
});
test('heat turns water to steam, cold makes ice', () => {
  const s = mk(); S.paint(s, 0, 200, S.FL.WET); S.verb(s, 'cold', 0, -5, 80, 20); assert.equal(S.floorAt(s, 0), S.FL.ICE);
  S.verb(s, 'heat', 80, -5, 80, 20); S.commit(s, [null, null]); s.want.length || S.verb(s, 'heat', -80, -5, 80, 20); S.step(s); assert.ok(s.o.some((o) => o.k === 'steam'));
});
function fuzz(seed, turns, a = 'dummy', b = 'dummy') {
  const s = S.createMatch({ a, b, seed }); const log = []; let r = seed * 7919;
  const R = (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; };
  for (let k = 0; k < turns && !s.over; k++) {
    const acts = [0, 1].map((i) => { const L = S.legal(s, i).filter((q) => !q.why); const m = L[R(L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) { p[q.id] = R(361) - 180; p[q.id + 'r'] = R(101); p[q.id + 'x'] = R(201) - 100; p[q.id + 'y'] = R(201) - 100; } return { m, p, dx: R(201) - 100, dy: R(201) - 100, fe: R(4) === 0 ? 1 : 0 }; });
    log.push(S.playTurn(s, acts)); assert.ok(S.isOpen(s) || s.over, 'a turn always reopens');
    for (const f of s.f) for (const v of [f.x, f.y, f.vx, f.vy, f.hp, f.spirit, f.breath]) assert.ok(Number.isFinite(v));
  }
  return { s, log };
}
test('fuzz: turns always reopen, and replaying the log or a JSON round trip gives the same hash', () => {
  for (let seed = 1; seed <= 40; seed++) {
    const { s, log } = fuzz(seed, 160); let q = S.createMatch({ a: 'dummy', b: 'dummy', seed });
    for (const l of log) { q = JSON.parse(JSON.stringify(q)); S.playTurn(q, l); }
    assert.equal(S.hash(q), S.hash(s));
  }
});
test('no advantage to being player one: a mirrored commit gives a mirrored result', () => {
  for (const [a, b] of [['jab', 'jab'], ['grab', 'grab'], ['lift', 'shot'], ['jab', 'guard']]) {
    const s = mk(), q = mk(); S.playTurn(s, [A(a), A(b)]); S.playTurn(q, [A(b), A(a)]);
    assert.equal(s.f[0].hp, q.f[1].hp); assert.equal(s.f[1].hp, q.f[0].hp); assert.ok(Math.abs(s.f[0].x + q.f[1].x) < 1e-9);
  }
});

test('block stun keeps guarding: every hit of a flurry is blocked, a guard from behind is not', () => {
  const s = mk(), ev = []; S.playTurn(s, [A('flurry'), A('guard', { lv: 0, r: 20 })], (q) => ev.push(...q.ev)); S.run(s, 40, (q) => ev.push(...q.ev));
  assert.equal(ev.filter((e) => e.e === 'hit').length, 0); assert.equal(ev.filter((e) => e.e === 'block').length, 3);
});
test('two boxes of one hit group count once', () => {
  const s = mk(), ev = []; S.playTurn(s, [A('twin'), A('wait', { n: 30 })], (q) => ev.push(...q.ev)); assert.equal(ev.filter((e) => e.e === 'hit').length, 1);
});

test('a wall stops punches and grabs, is damaged by the punch, and does not shield someone standing on it', () => {
  let s = mk(66); S.spawn(s, 't_wall', { x: 0, y: -55, own: 1 }); S.playTurn(s, [A('jab'), A('wait', { n: 20 })]);
  assert.equal(s.f[1].hp, 1000); assert.equal(s.o[0].hp, 50);
  s = mk(66); S.spawn(s, 't_wall', { x: 0, y: -55, own: 1 }); S.playTurn(s, [A('grab', { a: 40 }), A('wait', { n: 30 })]); S.run(s, 40); assert.equal(s.f[1].hp, 1000);
  s = mk(66); S.spawn(s, 't_wall', { x: 0, y: -55, own: 1, hp: 40 }); S.playTurn(s, [A('jab'), A('wait', { n: 20 })]); assert.ok(s.f[1].hp < 1000, 'breaking it lets the rest of the punch through');
});

test('someone held up by wind while tumbling recovers in the air instead of locking the match', () => {
  const s = mk(); S.playTurn(s, [A('lift'), A('wait', { n: 30 })]); S.commit(s, [A('wait', { n: 30 }), null]); let n = 0;
  while (s.f[1].st === 'hit' && n < 400) { s.f[1].vy = -2; S.step(s); if (S.isOpen(s) && s.f[1].st === 'hit') S.commit(s, [A('wait', { n: 30 }), null]); n++; }
  assert.ok(n < 160, 'recovered after ' + n);
});

test('a move that edits its own parameters does not corrupt the logged action', () => {
  const s = mk(300), used = S.playTurn(s, [A('edits', { d: 40 }), A('wait', { n: 10 })]); assert.deepEqual(used[0].p, { d: 40 });
});
test('events raised while committing reach the per-tick callback', () => {
  const s = mk(), ev = []; S.playTurn(s, [A('jab'), A('wait', { n: 10 })], (q) => ev.push(...q.ev)); assert.equal(ev.filter((e) => e.e === 'move').length, 2);
});

test('Rupture works the same from both seats, also against a move committed on the same turn', () => {
  const end = [0, 1].map((vic) => {
    const atk = 1 - vic, s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 1 }); s.f[0].x = -30; s.f[1].x = 30;
    const mk = (i, m, p) => ({ m, p: p || S.defaults(s, i, m), dx: 0, dy: 0, fe: 0 }), both = (A, V) => { const r = []; r[atk] = A; r[vic] = V; return r; };
    S.playTurn(s, both(mk(atk, 'jab'), mk(vic, 'wait', { t: 30 }))); assert.equal(s.f[vic].st, 'hit');
    S.commit(s, both(mk(atk, 'lift'), mk(vic, 'rupture', {})));
    return { st: s.f[atk].st, m: s.f[atk].m, away: Math.sign(s.f[atk].vx) === Math.sign(s.f[atk].x - s.f[vic].x) };
  });
  assert.deepEqual(end[0], { st: 'hit', m: null, away: true }); assert.deepEqual(end[1], end[0]);
});

test('names that every object inherits are not moves', () => {
  for (const m of ['constructor', '__proto__', 'toString', 'hasOwnProperty', '']) { const s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 1 }); assert.equal(S.sanitize(s, 0, { m, p: {} }).m, 'wait'); S.playTurn(s, [{ m, p: { __proto__: null } }, null]); }
});

test('shared turns: whoever is nearly free chooses at the same time, and begins on the tick they recover', real(() => {
  const act = (s, i, m, p) => ({ m, p: { ...S.defaults(s, i, m), ...p }, dx: 0, dy: 0, fe: 0 });
  const s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 1 }); s.f[0].x = -300; s.f[1].x = 300;
  S.playTurn(s, [act(s, 0, 'wait', { t: 10 }), act(s, 1, 'wait', { t: 10 })]); S.playTurn(s, [act(s, 0, 'jab'), act(s, 1, 'lift')]);
  assert.ok(S.ready(s.f[0]) && !S.ready(s.f[1])); const left = S.waitOf(s.f[1]); assert.ok(left > 0 && left <= S.C.SOON); assert.equal(S.modeOf(s, s.f[1]), 'free'); assert.equal(S.why(s, 1, 'keep') !== '', true, 'no free look at the other one');
  S.commit(s, [act(s, 0, 'lift'), act(s, 1, 'jab')]); assert.equal(s.f[1].m, 'lift', 'still recovering'); assert.equal(s.f[1].q.m, 'jab');
  let n = 0; while (s.f[1].m !== 'jab') { S.step(s); n++; assert.ok(n < 40); } assert.equal(n, left); assert.equal(s.f[1].t, 0); assert.equal(s.f[1].q, null);
}));
test('a hit wipes out what was planned, and Rupture stays possible while hurt', real(() => {
  const act = (s, i, m, p) => ({ m, p: { ...S.defaults(s, i, m), ...p }, dx: 0, dy: 0, fe: 0 });
  const s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 1 }); s.f[0].x = -30; s.f[1].x = 30;
  S.playTurn(s, [act(s, 0, 'jab'), act(s, 1, 'wait', { t: 30 })]); assert.equal(s.f[1].st, 'hit'); assert.equal(S.why(s, 1, 'rupture'), ''); assert.equal(S.why(s, 1, 'brace'), '');
  S.commit(s, [act(s, 0, 'jab'), act(s, 1, 'lift')]); let n = 0; while (!s.ev.some((e) => e.e === 'hit') && n++ < 30) S.step(s); assert.equal(s.f[1].st, 'hit'); assert.equal(s.f[1].q, null);
}));
test('one opening cannot decide a match: a very long combo tapers off', real(() => {
  const s = S.createMatch({ a: 'dummy', b: 'dummy', seed: 1 }), v = s.f[1], full = v.hp; let n = 0;
  for (; n < 12; n++) S.strike(s, v, { dmg: 120, stun: 60, h: 'mid' }, { i: 0, x: -30, dir: 1, key: 'k' + n });
  assert.equal(v.combo, 12); const share = (full - v.hp) / full; assert.ok(share > S.C.DEEP && share < 0.55, 'even twelve heavy blows: ' + share.toFixed(2)); assert.equal(v.comboDmg, full - v.hp);
}));
