import test, { after } from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import * as S from '../src/sim/index.js';
import { createNet } from '../src/net/index.js';
import { sha256, sha256Plain, tag } from '../src/net/sha256.js';
import { packAct, unpackAct, checkPacket, toText, fromText, writer, reader, cleanName, cleanCode } from '../src/net/codec.js';
import { createDuel, probe } from '../src/net/duel.js';

// ───────── the dummy fighter of test/engine.test.mjs ─────────
S.defineObject('t_shot', { mat: 'stone', w: 14, h: 14, life: 90, hit: () => ({ dmg: 40, stun: 16, kb: [4, 0], el: 'stone' }), landed: (s, o) => S.kill(s, o, 'hit') });
const dummy = (dmg = 50) => ({ name: 'Dummy', moves: [...S.commons(),
  { id: 'jab', name: 'Jab', cat: 'strike', startup: 5, active: 3, recovery: 10, onHit: 9, onBlock: 14, hits: [{ at: [5, 7], box: [34, -62, 60, 24], dmg, stun: 20, kb: [3, 0] }] },
  { id: 'lift', name: 'Lift', cat: 'strike', startup: 8, active: 4, recovery: 20, onHit: 16, hits: [{ at: [8, 11], box: [28, -80, 50, 90], dmg: 70, stun: 34, kb: [2, -11], launch: 1 }] },
  { id: 'shove', name: 'Shove', cat: 'strike', startup: 8, active: 4, recovery: 20, hits: [{ at: [8, 11], box: [28, -60, 60, 60], dmg: 30, stun: 40, kb: [16, -3], launch: 1, wall: 1 }] },
  { id: 'shot', name: 'Shot', cat: 'element', startup: 12, active: 1, recovery: 16, params: [{ id: 'a', type: 'aim', min: -20, max: 60, def: 0 }], tick(s, f, o, t) { if (t === 12) { const [x, y] = S.aim(f, f.p.a); S.spawn(s, 't_shot', { own: f.i, x: f.x + f.face * 30, y: f.y - 60, vx: x * 9, vy: y * 9 }); } } },
  { id: 'odd', name: 'Odd', cat: 'element', startup: 3, active: 1, recovery: 9, params: [{ id: 'x', type: 'slider', min: -100, max: 900, def: (s, f, o) => Math.abs(o.x - f.x) / 3 }], tick(s, f, o, t) { if (t === 3) f.vx = f.p.x / 100; } },
] });
S.defineFighter('dummy', dummy());

// ───────── a clock of our own ─────────
// Every timer in this file and in src/net runs on simulated time: the next one fires as soon as nothing is left to do now. So waiting
// costs nothing, a busy machine changes nothing, and randomness is seeded, so a failure happens again in the same way.
const real = { setTimeout, setImmediate, digest: crypto.subtle.digest.bind(crypto.subtle) };
real.setTimeout(() => { console.error('net tests: gave up after 100 real seconds'); process.exit(1); }, 100000).unref(); // never hold up the rest of the suite
const clock = { t: 1.8e12, q: [], id: 0, hashing: 0, going: false, stop: false };
const idle = async () => { for (let quiet = 0; quiet < 2;) { await new Promise((ok) => real.setImmediate(ok)); quiet = clock.hashing ? 0 : quiet + 1; } };
const drive = async () => {
  if (clock.going) return; clock.going = true;
  for (;;) {
    await idle(); if (clock.stop || !clock.q.length) break;
    let k = 0; clock.q.forEach((e, i) => { const f = clock.q[k]; if (e.at < f.at || (e.at === f.at && e.id < f.id)) k = i; });
    const [e] = clock.q.splice(k, 1); clock.t = e.at; if (e.every) clock.q.push({ ...e, at: e.at + e.every }); e.f(...e.a);
  }
  clock.going = false;
};
const arm = (f, ms, a, every) => { const e = { id: ++clock.id, at: clock.t + Math.max(1, ms || 0), f, a, every: every && Math.max(1, ms) }; clock.q.push(e); drive(); return e.id; };
globalThis.setTimeout = (f, ms, ...a) => arm(f, ms, a, false); globalThis.setInterval = (f, ms, ...a) => arm(f, ms, a, true);
globalThis.clearTimeout = globalThis.clearInterval = (id) => { clock.q = clock.q.filter((e) => e.id !== id); };
Date.now = () => clock.t;
Object.defineProperty(crypto.subtle, 'digest', { value: async (...a) => { clock.hashing++; try { return await real.digest(...a); } finally { clock.hashing--; } } });
const SEED = Number(process.env.NET_SEED || 0); // another number, another set of accidents
let noise = 1 + SEED; Object.defineProperty(crypto, 'getRandomValues', { value: (b) => { for (let i = 0; i < b.length; i++) { noise = (Math.imul(noise, 1103515245) + 12345) & 0x7fffffff; b[i] = noise >> 16; } return b; } });
after(() => { clock.stop = true; });

// ───────── helpers ─────────
const T = { probe: 400, beat: 12, soon: 2, retry: 5, grace: 30, tidy: 1e6 };
const sleep = (ms) => new Promise((ok) => setTimeout(ok, ms));
const lcg = (seed) => { let r = ((seed + SEED * 101) * 7919 + 17) & 0x7fffffff; return (n) => { r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return (r >> 8) % n; }; };
const within = (p, ms, what) => { let t; return Promise.race([p, new Promise((_, no) => { t = setTimeout(() => no(new Error('timeout: ' + what)), ms); })]).finally(() => clearTimeout(t)); };
const until = async (fn, what, ms = 6000) => { const end = Date.now() + ms; for (;;) { const v = await fn(); if (v) return v; if (Date.now() > end) throw new Error('timeout: ' + what); await sleep(2); } };
class Store { constructor() { this.m = new Map(); } get length() { return this.m.size; } key(i) { return [...this.m.keys()][i] ?? null; } getItem(k) { return this.m.has(k) ? this.m.get(k) : null; } setItem(k, v) { this.m.set(k, String(v)); } removeItem(k) { this.m.delete(k); } }
const pick = (s, i, R) => { // like the engine's fuzz, but with parameters that still need sanitizing
  const L = S.legal(s, i).filter((q) => !q.why), m = L[R(L.length)].id, p = {};
  for (const q of S.moveDef(s.f[i], m).params) if (R(6)) { p[q.id] = (R(4001) - 2000) / 7; p[q.id + 'r'] = R(140); p[q.id + 'x'] = R(301) - 150; p[q.id + 'y'] = R(301) - 150; }
  return { m, p, dx: R(260) - 130, dy: R(201) - 100, fe: R(4) === 0 };
};
/** what the match view does: exchange, commit the agreed pair, step to the next open turn, verify */
async function view(session, R, { from = 0, turns = 1e9, hashes = [], slow = 0 } = {}) {
  const { link } = session; let s = S.createMatch(session.match), t = 0;
  for (const pair of link.resume().slice(0, from || 1e9)) { S.playTurn(s, pair); hashes[t++] = S.hash(s); }
  for (; !s.over && t < turns; t++) {
    const mine = S.modeOf(s, s.f[session.me]) === 'busy' || link.locked(t) ? null : pick(s, session.me, R);
    if (slow && R(3) === 0) await sleep(R(slow));
    const theirs = await within(link.exchange(t, mine), 9000, `turn ${t} of ${session.mode} for ${session.me}: ${session.text}`);
    const acts = link.acts(t); assert.deepEqual(theirs, acts[1 - session.me]);
    S.commit(s, acts); let n = 0; do { S.step(s); n++; } while (!S.isOpen(s) && !s.over && n < 600);
    assert.equal(s.turn, t + 1); hashes[t] = S.hash(s); assert.equal((await link.verify(t, hashes[t])).ok, true);
  }
  return { s, hashes, t };
}

// ───────── a room that drops, repeats, delays and reorders ─────────
class Hub {
  constructor(seed, { drop = 0.2, dup = 0.15, delay = 6, topic = true, named = true } = {}) { Object.assign(this, { R: lcg(seed), drop, dup, delay, topic, named, rooms: new Map(), seen: [], n: 0 }); }
  later(to, fn) { const once = () => setTimeout(() => { if (to.alive) fn(); }, this.R(this.delay + 1)); if (this.R(1000) < this.drop * 1000) return; once(); if (this.R(1000) < this.dup * 1000) once(); }
  enter(name, id) {
    const hub = this, room = this.rooms.get(name) || this.rooms.set(name, new Set()).get(name);
    const m = { ...id, alive: true, state: {}, on: [], peers: [] }; room.add(m);
    const face = (to) => ({ peer: m.peer, by: m.by, isMe: to === m, sameTab: to === m, kind: 'viewer', guest: false });
    const tell = (to, kind) => { const p = Object.freeze({ ...face(to), presence: JSON.parse(JSON.stringify(m.state)), updatedAt: Date.now() }); for (const f of to.peers) f({ peers: [], joined: [], left: [], updated: [], [kind]: [p] }); };
    m.tell = tell; const small = (d) => { const t = JSON.stringify(d); if (Buffer.byteLength(t) > 4096) throw Object.assign(new Error('too big'), { code: 'invalid_argument' }); return JSON.parse(t); };
    return {
      name,
      async emit(topic, data) { if (!hub.topic) throw Object.assign(new Error('no'), { code: 'not_permitted' }); const d = small(data); hub.seen.push({ from: m.peer, d }); for (const to of room) hub.later(to, () => { for (const [k, f] of to.on) if (k === topic) f({ ...face(to), topic, data: JSON.parse(JSON.stringify(d)) }); }); },
      on(topic, f) { const e = [topic, f]; m.on.push(e); return () => { m.on = m.on.filter((x) => x !== e); }; },
      async presence(patch) { const s = { ...m.state, ...patch }; for (const k in s) if (s[k] === null) delete s[k]; m.state = small(s); if (s.hb) hub.seen.push({ from: m.peer, d: JSON.parse(JSON.stringify(s.hb)) }); for (const to of room) if (to !== m) hub.later(to, () => tell(to, 'updated')); },
      peers: () => [], connected: () => true, onConnection: () => () => {},
      onPeers(f) { m.peers.push(f); setTimeout(() => { for (const o of room) if (m.alive) o.tell(m, 'joined'); }, 1); return () => { m.peers = m.peers.filter((x) => x !== f); }; },
      async leave() { if (!m.alive) return; m.alive = false; room.delete(m); for (const to of room) tell(to, 'left'); },
    };
  }
  /** one page of one person */
  page(by = null) { const id = { peer: 'p' + ++this.n, by }, lobby = this.enter('', id), inside = []; const ns = Object.assign(lobby, { join: async (name) => { assert.match(name, /^[a-z0-9][a-z0-9_.-]{0,47}$/); const r = this.enter(name, id); inside.push(r); await sleep(1); return r; } }); if (!this.named) delete ns.join; return { ns, crash: () => { for (const r of [...inside, lobby]) r.leave(); } }; }
}
// ───────── a document store that fails, answers late and shows old snapshots, with the access rules from the README ─────────
class Docs {
  constructor(seed, { fail = 0.15, delay = 5 } = {}) { Object.assign(this, { R: lcg(seed), fail, delay, m: new Map(), subs: new Set(), writes: [] }); }
  err(code) { return Object.assign(new Error(code), { code }); }
  may(path, uid, level) { const p = path.split('/'); if (level === 'view') return false; if (p[0] === 'seats') return p[1] === uid; if (p[0] === 'data' && p[1] === 'users') return p[2] === uid; return true; }
  sees(path, uid) { const p = path.split('/'); return !(p[0] === 'data' && p[1] === 'users') || p[2] === uid; }
  api(uid, level = 'interact') {
    const db = this, seg = (path, even) => { const p = path.split('/'); if ((p.length % 2 === 0) !== even || !p.every((x) => /^[A-Za-z0-9_\-.~:@+]{1,200}$/.test(x) && x !== '.' && x !== '..')) throw new TypeError('path ' + path); return p; };
    const snap = (path) => { const v = db.sees(path, uid) ? db.m.get(path) : undefined; return Object.freeze({ id: path.split('/').pop(), exists: v !== undefined, data: () => (v === undefined ? undefined : JSON.parse(v)), metadata: { fromCache: false } }); };
    const write = async (path, fn) => {
      await sleep(db.R(db.delay)); if (!db.may(path, uid, level)) throw db.err('invalid_argument'); if (db.frozen && path.startsWith(db.frozen)) return;
      const bad = db.R(1000) < db.fail * 1000; if (bad && db.R(2)) throw db.err('unavailable');
      const v = fn(db.m.get(path)); if (v === undefined) db.m.delete(path); else { const t = JSON.stringify(v); assert.ok(t.length < 262144); db.m.set(path, t); db.writes.push([path, t]); }
      for (const s of db.subs) if (s.path === path) s.poke(); if (bad) throw db.err('unavailable'); // it was written, and yet the answer got lost
    };
    const doc = (path) => { seg(path, true); return { id: path.split('/').pop(), path,
      async get() { await sleep(db.R(db.delay)); if (db.R(1000) < db.fail * 1000) throw db.err('unavailable'); return snap(path); },
      set: (d) => { const c = JSON.parse(JSON.stringify(d)); return write(path, () => c); }, delete: () => write(path, () => undefined),
      update: (d) => write(path, (old) => { if (!old) throw db.err('invalid_argument'); return { ...JSON.parse(old), ...d }; }),
      acquire: async () => { await sleep(1); return { acquired: true }; },
      onSnapshot(f) { const s = { path, live: true, poke() { const now = snap(path); if (db.R(3)) setTimeout(() => s.live && f(now), db.R(db.delay * 2)); clearTimeout(s.t); s.t = setTimeout(() => s.live && f(snap(path)), db.delay * 2 + 1); } }; db.subs.add(s); s.poke(); return () => { s.live = false; clearTimeout(s.t); db.subs.delete(s); }; },
    }; };
    const query = (path, tests = [], max = 1000) => ({ path, doc: (id) => doc(path + '/' + id), where: (k, op, v) => query(path, [...tests, (d) => (op === '==' ? d[k] === v : d[k] < v)], max), orderBy: () => query(path, tests, max), limit: (n) => query(path, tests, n),
      async get() { await sleep(1); const docs = [...db.m.keys()].filter((p) => p.startsWith(path + '/') && p.slice(path.length + 1).split('/').length === 1).map(snap).filter((d) => d.exists && tests.every((t) => t(d.data()))).slice(0, max); return { docs, size: docs.length, empty: !docs.length }; } });
    return { doc, collection: (path) => { seg(path, false); return query(path); } };
  }
}
const claudeOf = ({ room = null, db = null, uid = null, write = null }) => ({ use: async (name) => (name === 'room' ? room : name === 'db' ? db : name === 'user' ? { id: async () => uid, can: async () => write } : null) });
const netOf = (caps, storage = new Store(), timing = {}, extra = {}) => createNet({ claude: caps ? claudeOf(caps) : null, storage, timing: { ...T, ...timing }, ...extra });
const closeAll = async (...s) => { for (const x of s) x.close(); await sleep(30); };
/** both listen to the same chat */
const relay = (a, b) => { const errs = []; const wire = (x, y) => x.onOutbox((t) => { if (t) setTimeout(async () => { const r = await y.receive('here you go:\n' + t.slice(0, 40) + '\n' + t.slice(40) + '\nthanks!'); if (!r.ok) errs.push(r); }, 0); }); wire(a, b); wire(b, a); return errs; };

// ───────── building blocks ─────────
test('SHA-256: known vectors, and the fallback agrees with the platform at every length', async () => {
  const known = { '': 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855', abc: 'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad', abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq: '248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1' };
  for (const k in known) { assert.equal(sha256Plain(k), known[k]); assert.equal(await sha256(k), known[k]); }
  assert.equal(sha256Plain('a'.repeat(1e6)), 'cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0');
  for (let n = 0; n < 200; n++) { const t = 'é水x'.repeat(n).slice(0, n); assert.equal(sha256Plain(t), createHash('sha256').update(t).digest('hex')); }
});
test('actions have exactly one spelling, and nothing else gets through', () => {
  const a = { m: 'shot', p: { b: -3, a: 12.4 }, dx: -0.2, dy: 40, fe: true }; assert.equal(packAct(a), 'shot:a=12,b=-3/0,40,1');
  assert.deepEqual(unpackAct('shot:a=12,b=-3/0,40,1'), { m: 'shot', p: { a: 12, b: -3 }, dx: 0, dy: 40, fe: 1 }); assert.equal(packAct({ m: 'jab', p: {} }), 'jab');
  for (const s of ['', 'shot:b=-3,a=12', 'jab:', 'jab/0,0,0', 'jab/1,1,2', 'shot:a=012', 'shot:a=-0', 'shot:a=1,a=1', 'shot:a=1e3', 'constructor', 'toString', '__proto__', 'jab:constructor=1', 'jab:__proto__=1', '<b>', 'jab\n', 'a'.repeat(300), null, 7, {}, ['jab']]) assert.equal(unpackAct(s), null, String(s));
});
test('names, codes and pasted text', () => {
  assert.equal(cleanName('  \u202eevil\u0000 \u200b'), 'evil'); assert.equal(cleanName({}), 'Player'); assert.equal(Array.from(cleanName('🔥'.repeat(90))).length, 20); assert.equal(cleanCode(' k7q-x2m '), 'K7QX2M'); assert.equal(cleanCode('O0I1LL'), '');
  const b = writer().u8(0).u8(0).num(300).str('é').hex('00ff').u32(4e9).bytes, t = toText(b); assert.match(t, /^HB1[0-9A-Za-z]+$/); assert.deepEqual(fromText('x ' + t + '!').bytes, b);
  const r = reader(b); r.u8(); r.u8(); assert.equal(r.num(), 300); assert.equal(r.str(5), 'é'); assert.equal(r.hex(2), '00ff'); assert.equal(r.u32(), 4e9); r.end(); assert.throws(() => r.u8());
  let caught = 0; for (let i = 3; i < t.length; i++) if (fromText(t.slice(0, i) + (t[i] === 'a' ? 'b' : 'a') + t.slice(i + 1)).code) caught++; assert.equal(caught, t.length - 3, 'every single typo is noticed');
  assert.equal(fromText('hello').code, 'empty'); assert.equal(fromText('HB2' + t.slice(3)).code, 'version'); assert.equal(fromText('HB1' + 'z'.repeat(5000)).code, 'big'); assert.equal(fromText('x'.repeat(9000)).code, 'big');
});
test('hostile packets are dropped whole', () => {
  const ok = { v: 1, c: 'K7QX2M', w: 1, n: 5, hi: { f: 'dummy', nm: 'x', hs: '', gs: '', rv: '' }, t: 0, h: '', b: 0, o: ['jab|'], s: '0:00000000:0' }; assert.ok(checkPacket(ok, 4000));
  const deep = JSON.parse('{"a":'.repeat(500) + '1' + '}'.repeat(500));
  for (const bad of [null, 7, 'x', [], {}, { ...ok, n: 1.5 }, { ...ok, n: Infinity }, { ...ok, w: 2 }, { ...ok, c: '../../x' }, { ...ok, hi: null }, { ...ok, hi: { ...ok.hi, f: 'constructor' } }, { ...ok, hi: { ...ok.hi, nm: {} } }, { ...ok, h: 'zz' }, { ...ok, o: {} }, { ...ok, o: [1] }, { ...ok, o: ['x'.repeat(300)] }, { ...ok, o: new Array(3000).fill('') }, { ...ok, s: 'x' }, { ...ok, t: -4 }, { ...ok, junk: 'x'.repeat(5000) }, { ...ok, hi: deep }]) assert.equal(checkPacket(bad, 4000), null);
  const loop = { ...ok }; loop.self = loop; assert.equal(checkPacket(loop, 4000), null);
  assert.equal(checkPacket({ ...ok, extra: { x: 1 } }, 4000).extra, undefined);
});
test('the referee: a log rebuilds to the same hash, also with defaults that are not whole numbers', () => {
  const R = lcg(5), D = createDuel(S, { a: 'dummy', b: 'dummy', seed: 9, stage: 0 });
  while (!D.over && D.turn < 60) { const s = D.state(); D.play([0, 1].map((i) => (D.need(i) ? (R(5) ? D.clean(i, pick(s, i, R)) : 'odd') : ''))); }
  const h = D.hash(D.turn), mid = D.hash(20); D.rebuild(); assert.equal(D.hash(D.turn), h); assert.equal(D.hash(20), mid); assert.equal(S.hash(D.state(20)).toString(16).padStart(8, '0'), mid);
  assert.equal(probe(S, 'dummy', 'dummy'), probe(S, 'dummy', 'dummy'));
});

// ───────── whole matches ─────────
async function many(open, total, label, least = 1) {
  let turns = 0, games = 0;
  for (let g = 1; turns < total || g <= least; g++) {
    const [a, b, extra] = await open(g), go = async (s, seed) => { await within(s.ready, 9000, label + ' handshake'); return view(s, lcg(seed), { slow: 6 }); };
    const [x, y] = await Promise.all([go(a, g * 2), go(b, g * 2 + 1)]); assert.deepEqual(a.match, b.match); assert.ok(a.match.seed > 0);
    assert.deepEqual(x.hashes, y.hashes); assert.equal(x.hashes.length, x.t); assert.deepEqual(a.link.resume(), b.link.resume());
    await until(() => a.status === 'over' && b.status === 'over', label + ' over'); assert.deepEqual(a.result, b.result); assert.equal(a.result.win, x.s.win); if (extra) extra();
    turns += x.t; games++; await closeAll(a, b);
  }
  return { turns, games };
}
test('room: 200 random turns over a line that drops 25%, repeats 15% and reorders', async (t) => {
  const r = await many(async (g) => { const hub = new Hub(g, { drop: 0.25, topic: g % 2 === 1, named: g !== 2 }), a = netOf({ room: hub.page().ns }).host({ mode: 'room', fighter: 'dummy', stage: 2, name: 'Ana' }), b = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code.toLowerCase(), fighter: 'dummy', name: 'Bo' }); return [a, b, () => { assert.equal(a.peer.name, 'Bo'); assert.equal(b.peer.name, 'Ana'); assert.equal(b.match.stage, 2); }]; }, 200, 'room', 3);
  t.diagnostic(JSON.stringify(r));
});
test('db: 200 random turns over a store that fails, answers late and shows old snapshots', async (t) => {
  const r = await many(async (g) => { const d = new Docs(g), a = netOf({ db: d.api('u_a'), uid: 'u_a' }).host({ mode: 'db', fighter: 'dummy', name: 'Ana', listed: true }); await until(() => d.m.size, 'signpost'); const n = netOf({ db: d.api('u_b'), uid: 'u_b' }); await until(async () => (await n.openMatches()).some((m) => m.code === a.code && m.name === 'Ana'), 'listed'); return [a, n.join({ mode: 'db', code: a.code, fighter: 'dummy', name: 'Bo' })]; }, 200, 'db');
  t.diagnostic(JSON.stringify(r));
});
test('code: 200 random turns by copy and paste, one text per side and turn, all of them short', async (t) => {
  let texts = 0, longest = 0, sum = 0, errs = [];
  const r = await many(async () => { const a = netOf(null).host({ mode: 'code', fighter: 'dummy', stage: 1, name: 'Ana' }); await until(() => a.outbox, 'invite'); const n = netOf(null); assert.deepEqual(n.peek(a.outbox), { name: 'Ana', fighter: 'dummy', stage: 1 }); const b = n.join({ mode: 'code', code: a.outbox, fighter: 'dummy', name: 'Bo' }); for (const s of [a, b]) s.onOutbox((x) => { if (x) { texts++; sum += x.length; longest = Math.max(longest, x.length); } }); errs = relay(a, b); return [a, b, () => assert.deepEqual(errs.filter((e) => !['own'].includes(e.code)).slice(1), [])]; }, 200, 'code');
  assert.ok(texts <= 2 * r.turns + 2 * r.games); assert.ok(longest < 420); t.diagnostic(JSON.stringify({ ...r, texts, longest, mean: Math.round(sum / texts) }));
});

// ───────── cheating ─────────
/** a room match whose guest runs an honest client behind a line that rewrites what it sends */
async function crooked(tamper, { seed = 3, storage = new Store() } = {}) {
  const hub = new Hub(seed, { drop: 0, dup: 0.1 }), host = hub.page(), guest = hub.page(), ns = guest.ns, join = ns.join;
  const bend = (p) => tamper(JSON.parse(JSON.stringify(p)), { hub, rec: () => JSON.parse(storage.getItem([...storage.m.keys()].find((k) => k.includes('.room.')))) });
  ns.join = async (n) => { const r = await join(n), { emit, presence } = r; return Object.assign(r, { emit: async (t, d) => { const q = await bend(d); if (q) return emit(t, q); }, presence: async (d) => { if (!d.hb) return presence(d); const q = await bend(d.hb); if (q) return presence({ hb: q }); } }); };
  const a = netOf({ room: host.ns }).host({ mode: 'room', fighter: 'dummy', name: 'Ana' }), b = netOf({ room: ns }, storage).join({ mode: 'room', code: a.code, fighter: 'dummy', name: 'Bo' });
  await within(Promise.all([a.ready, b.ready]), 5000, 'handshake'); return { hub, a, b, hostPeer: 'p1', guestPeer: 'p2' };
}
const opened = (hub, peer) => hub.seen.filter((x) => x.from === peer && x.d.o && x.d.o.some((o) => o));
const act = (m, p = {}) => ({ m, p, dx: 0, dy: 0, fe: 0 });

test('nobody can look before they have sealed: no opening ever leaves before the other seal has arrived', async () => {
  const { hub, a, b } = await crooked((p) => p), R = lcg(4), [x, y] = await Promise.all([view(a, R, { slow: 8 }), view(b, lcg(9), { slow: 8 })]); assert.deepEqual(x.hashes, y.hashes);
  const s = S.createMatch(a.match); let checked = 0; const firstSeal = {}, firstOpen = {};
  hub.seen.forEach(({ d }, i) => { if (d.t === undefined) return; if (d.h) firstSeal[d.w + ':' + d.t] ??= i; d.o.forEach((o, k) => { if (o) firstOpen[d.w + ':' + (d.b + k)] ??= i; }); });
  a.link.resume().forEach((pair, t) => { const both = [0, 1].every((i) => S.modeOf(s, s.f[i]) !== 'busy'); if (both) for (const w of [0, 1]) { assert.ok(firstOpen[w + ':' + t] > firstSeal[1 - w + ':' + t], `turn ${t}`); checked++; } S.playTurn(s, pair); });
  assert.ok(checked > 40); await closeAll(a, b);
});
test('a guest who asks to see the move but never seals gets nothing', async () => {
  const { hub, a, b } = await crooked((p) => { p.h = ''; p.q = 1; return p; }); a.link.exchange(0, act('jab')).catch(() => {}); b.link.exchange(0, act('jab')).catch(() => {});
  await sleep(150); assert.equal(opened(hub, 'p1').length, 0); assert.ok(hub.seen.some((x) => x.from === 'p1' && x.d.h)); assert.ok(!JSON.stringify(hub.seen.filter((x) => x.from === 'p1').map((x) => x.d.o)).includes('jab')); assert.equal(a.link.turn, 0); await closeAll(a, b);
});
test('changing the move after sealing it, echoing my seal, or sealing again after seeing my move all end the match', async () => {
  const tricks = {
    changed: (p) => { if (p.o?.[0]) p.o[0] = 'shove|' + p.o[0].split('|')[1]; return p; },
    echo: (p, { hub }) => { const h = hub.seen.filter((x) => x.from === 'p1'); if (p.t === 0 && p.h) { p.h = h.map((x) => x.d.h).find(Boolean) || ''; const o = opened(hub, 'p1')[0]; p.o = o ? o.d.o.slice(0, 1) : []; p.t = 0; } return p; },
    again: async (p, { hub, rec }) => { const o = opened(hub, 'p1')[0]; if (o && p.t !== undefined) { const n = 'ab'.repeat(16); p.t = 0; p.b = 0; p.h = await tag('act', rec().mid, 1, 0, 'shove', n); p.o = ['shove|' + n]; } else if (p.o) p.o = ['']; return p; },
  };
  for (const name in tricks) {
    const { a, b } = await crooked(tricks[name]), first = a.link.exchange(0, act('jab')); b.link.exchange(0, act('wait', { n: 9 })).catch(() => {});
    await within(assert.rejects(first, (e) => e.code === 'cheat'), 3000, name); assert.equal(a.status, 'error'); assert.equal(a.error.code, 'cheat'); assert.equal(a.link.turn, 0); await closeAll(a, b);
  }
});
test('strangers who know the code cannot take part, replay old packets, or crash anything', async () => {
  const hub = new Hub(8, { drop: 0.1 }), a = netOf({ room: hub.page().ns }).host({ mode: 'room', fighter: 'dummy', name: 'Ana' }), b = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code, fighter: 'dummy', name: 'Bo' });
  await within(Promise.all([a.ready, b.ready]), 5000, 'handshake');
  const evil = await hub.page().ns.join('hb-' + a.code.toLowerCase()); let k = 0;
  const pest = setInterval(() => { const old = hub.seen.filter((x) => x.from !== 'p3'), p = { ...old[(k * 7) % old.length].d }; k++; if (k % 3) { p.n = 9e15 + k; p.lk = '00'.repeat(32); p.j = 1 + (k % 9); p.e = 'concede'; } evil.emit('hb', k % 5 ? p : [['x'], null, 'y'.repeat(3000), { v: 1 }][k % 4]); evil.presence({ hb: p }); }, 4);
  const c = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code, fighter: 'dummy', name: 'Cy' });
  const [x, y] = await Promise.all([view(a, lcg(1), { slow: 8 }), view(b, lcg(2), { slow: 8 })]); clearInterval(pest); assert.ok(k > 20); assert.deepEqual(x.hashes, y.hashes); await until(() => c.status === 'error', 'third player'); assert.equal(c.error.code, 'full'); await closeAll(a, b, c);
});
test('the version of the rules is part of the handshake, and a saved match from other rules cannot go on', async () => {
  const next = { ...S, RULES: S.RULES + 1 }, hub = new Hub(4, { drop: 0 }), store = new Store(), p = hub.page(), a = netOf({ room: p.ns }, store).host({ mode: 'room', fighter: 'dummy' });
  const odd = netOf({ room: hub.page().ns }, new Store(), {}, { sim: next }).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await until(() => odd.status === 'error', 'refused'); assert.equal(odd.error.code, 'version');
  const b = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await a.ready; await b.ready; await Promise.all([a.link.exchange(0, act('wait', { n: 8 })), b.link.exchange(0, act('wait', { n: 8 }))]); p.crash(); a.close();
  const same = await netOf({}, store).saved(); assert.equal(same.length, 1); assert.equal(same[0].old, false);
  const later = netOf({ room: hub.page().ns }, store, {}, { sim: next }), list = await later.saved(); assert.equal(list[0].old, true); const c = later.resume(list[0]); assert.equal(c.status, 'error'); assert.equal(c.error.code, 'version'); assert.match(c.error.text, /earlier version of the rules/); await closeAll(b, c, odd);
});
test('an illegal but correctly sealed move becomes a wait on both machines', async () => {
  const s = new Store(), { a, b } = await crooked(async (p, { rec }) => { if (p.t !== undefined && p.b === 0) { const n = 'cd'.repeat(16), m = 'rupture:a=99999'; if (p.t === 0 && p.h) p.h = await tag('act', rec().mid, 1, 0, m, n); if (p.o[0]) p.o[0] = m + '|' + n; } return p; }, { storage: s });
  b.link.exchange(0, act('jab')).catch(() => {}); const got = await within(a.link.exchange(0, act('jab')), 3000, 'illegal'); assert.equal(got.m, 'wait'); await closeAll(a, b);
});
test('different rules refuse each other, a lying hash ends as desync, and a damaged view is repaired', async () => {
  const hub = new Hub(2, { drop: 0 }), a = netOf({ room: hub.page().ns }).host({ mode: 'room', fighter: 'dummy' }), other = { ...S, FIGHTERS: { dummy: { ...S.FIGHTERS.dummy, moves: dummy(51).moves } } };
  const b = netOf({ room: hub.page().ns }, new Store(), {}, { sim: other }).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await until(() => b.status === 'error', 'version'); assert.equal(b.error.code, 'version'); assert.equal(a.status, 'waiting');
  const late = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await within(Promise.all([a.ready, late.ready]), 3000, 'the right guest still gets in'); await closeAll(a, b, late);
  const q = await crooked((p) => { if (p.t > 0) p.s = p.t + ':deadbeef:1'; return p; }); q.b.link.exchange(0, act('wait', { n: 5 })).catch(() => {}); q.a.link.exchange(0, act('wait', { n: 5 })).catch(() => {}); await until(() => q.a.status === 'error', 'desync'); assert.equal(q.a.error.code, 'desync'); await closeAll(q.a, q.b);
  const w = await crooked((p) => p); w.b.link.exchange(0, act('jab')).catch(() => {}); await w.a.link.exchange(0, act('jab')); const v = await w.a.link.verify(0, 12345), s = S.createMatch(w.a.match); S.playTurn(s, w.a.link.acts(0)); assert.equal(v.ok, false); assert.equal(S.hash(v.state), S.hash(s)); await closeAll(w.a, w.b);
});

// ───────── leaving and coming back ─────────
/** plays a match while the pages of both players are closed and reopened again and again */
async function shaky(opener, reopen, label) {
  const R = lcg(77), end = []; let reloads = 0, sealedBefore = 0; const first = await opener();
  await Promise.all([0, 1].map(async (i) => {
    let s = first[i]; const rnd = lcg(i + 50);
    for (;;) {
      const stop = setTimeout(() => s.close(), 40 + R(120)); let err = null; const hashes = [];
      try { await within(s.ready, 6000, label + ' ready ' + i + ' ' + s.text); const v = await view(s, rnd, { hashes, slow: 12 }); clearTimeout(stop); end[i] = { hashes, t: v.t }; await sleep(120); return; } catch (e) { err = e; clearTimeout(stop); }
      if (err.code !== 'closed') throw err; if (++reloads > 400) throw new Error('never ends'); const was = s.link.locked(); s = await reopen(i); if (was && s.link.locked(s.link.turn) && s.link.turn === s.link.resume().length) { sealedBefore++; }
    }
  })); return { end, reloads, sealedBefore };
}
test('room: both pages reload again and again, also with a sealed move, and the match still ends the same for both', async (t) => {
  const hub = new Hub(5, { drop: 0.15 }), stores = [new Store(), new Store()]; let pages = [hub.page(), hub.page()], code = '';
  const r = await shaky(async () => { const a = netOf({ room: pages[0].ns }, stores[0]).host({ mode: 'room', fighter: 'dummy' }); code = a.code; return [a, netOf({ room: pages[1].ns }, stores[1]).join({ mode: 'room', code, fighter: 'dummy' })]; },
    async (i) => { pages[i].crash(); pages[i] = hub.page(); const net = netOf({ room: pages[i].ns }, stores[i]), list = await net.saved(); assert.equal(list.length, 1); assert.equal(list[0].code, code); const s = await net.resume(list[0]); assert.notEqual(s.status, 'error', s.text); return s; }, 'room reload');
  assert.deepEqual(r.end[0].hashes, r.end[1].hashes); assert.ok(r.reloads > 5 && r.sealedBefore > 0); t.diagnostic(JSON.stringify({ reloads: r.reloads, sealed: r.sealedBefore, turns: r.end[0].t }));
});
test('one player reloads many times while the other is away, then the other reloads too: they still know each other', async () => {
  const hub = new Hub(9, { drop: 0 }), stores = [new Store(), new Store()], pages = [hub.page(), hub.page()], back = async (i) => { pages[i].crash(); pages[i] = hub.page(); const n = netOf({ room: pages[i].ns }, stores[i]); return n.resume((await n.saved())[0]); };
  let a = netOf({ room: pages[0].ns }, stores[0]).host({ mode: 'room', fighter: 'dummy' }), b = netOf({ room: pages[1].ns }, stores[1]).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await a.ready; await b.ready; const w = act('wait', { n: 8 });
  a.close(); a = await back(0); await until(() => b.peer.online, 'seen again'); await sleep(50); b.close(); // b knows the new page of a, but had no reason to save since
  for (let k = 0; k < 9; k++) { a.close(); a = await back(0); await sleep(20); } b = await back(1); await within(Promise.all([a.link.exchange(0, w), b.link.exchange(0, w)]), 3000, 'they still know each other'); assert.equal(b.link.turn, 1); await closeAll(a, b);
});
test('a sealed move survives the reload and cannot be swapped for another', async () => {
  const hub = new Hub(6, { drop: 0 }), store = new Store(), p = hub.page(), a = netOf({ room: p.ns }, store).host({ mode: 'room', fighter: 'dummy' }), b = netOf({ room: hub.page().ns }).join({ mode: 'room', code: a.code, fighter: 'dummy' }); await a.ready; await b.ready;
  a.link.exchange(0, act('jab')).catch(() => {}); await until(() => b.link.peerReady(), 'seal seen'); p.crash(); a.close(); await until(() => b.peer.online === false, 'gone');
  const net = netOf({ room: hub.page().ns }, store), c = await net.resume((await net.saved())[0]); await c.ready; assert.equal(c.link.locked().m, 'jab');
  const mine = c.link.exchange(0, act('shove')); await b.link.exchange(0, act('wait', { n: 9 })); await mine; assert.equal(c.link.acts(0)[0].m, 'jab'); assert.deepEqual(c.link.acts(0), b.link.acts(0)); assert.equal(b.peer.online, true);
  const twin = netOf({ room: hub.page().ns }, store).resume((await net.saved())[0]); await until(() => c.status === 'error', 'second tab'); assert.equal(c.error.code, 'moved'); await closeAll(b, c, twin);
});
test('db: the two are never there at the same time, and one of them has no local storage and a new device each visit', async (t) => {
  const d = new Docs(11, { fail: 0.1, delay: 3 }), store = new Store(), R = [lcg(1), lcg(2)], all = [[], []]; let code = '', visits = 0;
  for (let i = 0; Math.min(all[0].length, all[1].length) < 45; i = 1 - i) {
    if (++visits > 200) throw new Error('never ends'); const uid = 'u_' + 'ab'[i], net = netOf({ db: d.api(uid), uid }, i ? null : store); let s, over = false;
    if (visits === 1) { s = net.host({ mode: 'db', fighter: 'dummy' }); code = s.code; } else if (visits === 2) s = net.join({ mode: 'db', code, fighter: 'dummy' });
    else { await until(() => net.capabilities().db.state === 'ready', 'db'); const list = await net.saved(); assert.equal(list.length, 1); assert.equal(list[0].me, i); s = await net.resume(list[0]); }
    s.ready.then(() => view(s, R[i], { hashes: (all[i] = []) })).then(() => { over = true; }, () => {});
    await until(() => s.status === 'error' || over || /ou can close/.test(s.text) && (visits < 3 || s.match), 'a visit ends'); assert.notEqual(s.status, 'error', `visit ${visits}: ${s.text}`); s.close(); await sleep(12);
  }
  const n = Math.min(all[0].length, all[1].length); assert.deepEqual(all[0].slice(0, n), all[1].slice(0, n)); assert.ok(visits <= n * 2 + 6); t.diagnostic(JSON.stringify({ turns: n, visits }));
});
test('db: a second device whose private copy is behind catches up from the public seats, and a lost seal is only replaced while that is fair', async () => {
  for (const answered of ['no', 'meanwhile', 'yes']) {
    const d = new Docs(12, { fail: 0 }), a = netOf({ db: d.api('u_a'), uid: 'u_a' }).host({ mode: 'db', fighter: 'dummy' }); await until(() => a.status === 'waiting', 'signpost'); const b = netOf({ db: d.api('u_b'), uid: 'u_b' }).join({ mode: 'db', code: a.code, fighter: 'dummy' }); await a.ready; await b.ready;
    const w = act('wait', { n: 8 }), both = (t) => Promise.all([a.link.exchange(t, w), b.link.exchange(t, w)]); await both(0); await both(1); await sleep(30); d.frozen = 'data/users/u_a'; await both(2); await both(3);
    a.link.exchange(4, act('jab')).catch(() => {}); await until(() => b.link.peerReady(), 'sealed'); a.close(); let theirs = null; const reply = () => { theirs = b.link.exchange(4, w); theirs.catch(() => {}); }; if (answered === 'yes') reply(); await sleep(30);
    const two = netOf({ db: d.api('u_a'), uid: 'u_a' }); await until(() => two.capabilities().db.state === 'ready', 'db'); const c = await two.resume((await two.saved())[0]); assert.ok(c.link.turn < 4, 'the copy is old'); await until(() => c.link.turn === 4, 'caught up');
    const mine = c.link.exchange(4, act('shove')); mine.catch(() => {}); if (answered === 'no') await sleep(40); if (!theirs) reply();
    if (answered === 'no') { await theirs; await mine; assert.equal(b.link.acts(4)[0].m, 'shove'); assert.deepEqual(b.link.resume(), c.link.resume()); }
    else { await until(() => c.status === 'error' && b.status === 'over', 'forfeit'); assert.equal(c.error.code, 'lost-seal'); assert.deepEqual(b.result, { win: 1, why: 'concede' }); assert.equal(b.link.turn, 4); }
    await closeAll(a, b, c);
  }
});
test('code: reloads in the middle, and every wrong text is refused with its own reason and without harm', async () => {
  const stores = [new Store(), new Store()], net = (i) => netOf(null, stores[i]), R = [lcg(3), lcg(4)]; let a = net(0).host({ mode: 'code', fighter: 'dummy', stage: 3 }); await until(() => a.outbox, 'invite');
  let b = net(1).join({ mode: 'code', code: a.outbox, fighter: 'dummy' }); await until(() => b.outbox, 'reply'); const invite = a.outbox, why = async (s, t) => (await s.receive(t)).code;
  assert.equal(net(1).join({ mode: 'code', code: b.outbox, fighter: 'dummy' }).error.code, 'bad-invite'); assert.equal(await why(a, invite), 'own'); assert.equal(await why(a, 'gg wp'), 'empty'); assert.equal(await why(a, b.outbox.slice(0, -4)), 'damaged'); assert.equal(await why(a, 'z'.repeat(9999)), 'big'); assert.equal(await why(a, {}), 'empty');
  assert.equal((await a.receive('Bo says: ' + b.outbox)).ok, true); assert.equal(a.outbox, '');
  const step = async (s, i) => { const st = s.link.state(); const mine = S.modeOf(st, st.f[i]) === 'busy' ? null : pick(st, i, R[i]); s.link.exchange(st.turn, mine).catch(() => {}); await sleep(1); };
  const talk = async (s, i) => { for (let k = 0; k < 90 && !s.outbox && s.status === 'playing'; k++) await step(s, i); return s.outbox; };
  let old = [], swaps = 0;
  for (let k = 0; k < 160; k++) {
    let [s, o, i] = k % 2 ? [b, a, 1] : [a, b, 0]; const text = await talk(s, i); if (!text) break;
    if (k % 9 === 4) { // the sender reloads: the text is still there; the reader reloads: still knows what it sealed
      s.close(); s = await net(i).resume((await net(i).saved())[0]); await until(() => s.outbox === text, 'outbox after reload'); o.close(); o = await net(1 - i).resume((await net(1 - i).saved())[0]); [a, b] = i ? [o, s] : [s, o]; swaps++; await sleep(2);
    }
    const before = o.link.turn; if (old.length > 3) { assert.equal(await why(o, old.at(-2)), 'duplicate'); assert.equal(await why(o, old.at(-4)), 'old'); assert.equal(await why(o, old.at(-1)), 'own'); }
    // a forged text: the same bytes with another move inside, and a correct checksum
    const raw = fromText(text).bytes, r = reader(raw); r.u8(); r.str(6); r.num(); if (r.u8() & 2 && k > 3) { const at = raw.findIndex((v, j) => j > 8 && raw.slice(j, j + 2).every((c) => c > 96 && c < 123)); const forged = raw.slice(); forged[at] = forged[at] === 120 ? 121 : forged[at] + 1; assert.ok(['cheat', 'broken'].includes(await why(o, toText(forged)))); }
    assert.equal(o.link.turn, before); assert.notEqual(o.status, 'error'); const got = await o.receive(text); assert.ok(got.ok, got.text); old.push(text);
    const k0 = Math.min(a.link.turn, b.link.turn); assert.equal(S.hash(a.link.state(k0)), S.hash(b.link.state(k0))); if (a.status === 'over' && b.status === 'over') break;
  }
  assert.ok(swaps > 3 && a.link.turn > 40); const far = netOf(null).host({ mode: 'code', fighter: 'dummy' }); await until(() => far.outbox, 'invite'); assert.equal(await why(b, far.outbox), 'other-match'); await closeAll(a, b, far);
});

// ───────── what the page can and cannot do ─────────
test('capabilities: nothing blocks, a late answer switches the mode on, and viewers are told plainly', async () => {
  const none = netOf(null); assert.equal(none.capabilities().room.state, 'checking'); assert.equal(none.capabilities().code.state, 'ready'); await until(() => none.capabilities().room.state === 'off' && none.capabilities().db.state === 'off', 'off'); assert.match(none.capabilities().room.text, /claude\.ai/);
  const hub = new Hub(1), slow = createNet({ claude: { use: (n) => (n === 'room' ? new Promise((ok) => setTimeout(() => ok(hub.page().ns), 120)) : new Promise(() => {})) }, storage: null, timing: { ...T, probe: 40 } }), seen = []; slow.onChange((c) => seen.push(c.room.state + ':' + c.room.why));
  const early = slow.host({ mode: 'room', fighter: 'dummy' }); assert.equal(early.status, 'connecting'); await until(() => slow.capabilities().room.state === 'ready', 'late'); assert.deepEqual([...new Set(seen)], ['checking:checking', 'off:slow', 'ready:room']); await until(() => early.status === 'waiting', 'early host'); assert.ok(early.text.includes(early.code));
  const d = new Docs(1), v = netOf({ db: d.api('u_v', 'view'), uid: 'u_v', write: false }); await until(() => v.capabilities().db.state === 'off', 'viewer'); assert.match(v.capabilities().db.text, /Contributor.*play by code/); const s = v.host({ mode: 'db', fighter: 'dummy' }); await until(() => s.status === 'error', 'readonly'); assert.equal(s.error.code, 'readonly');
  const u = netOf({ db: d.api('u_v', 'view'), uid: null, write: null }), z = u.host({ mode: 'db', fighter: 'dummy' }); await until(() => z.status === 'error', 'refused write'); assert.equal(z.error.code, 'readonly');
  assert.equal(none.host({ mode: 'room', fighter: 'constructor' }).error.code, 'bad-setup'); assert.equal(none.join({ mode: 'room', code: '??', fighter: 'dummy' }).error.code, 'nohost'); const w = netOf({ db: d.api('u_a'), uid: 'u_a' }).join({ mode: 'db', code: 'ABCDEF', fighter: 'dummy' }); await until(() => w.status === 'error', 'no such match'); assert.equal(w.error.code, 'nohost'); await closeAll(early);
});
test('db: a month-old match of mine is cleared away, everything else stays', async () => {
  const d = new Docs(3, { fail: 0 }), old = Date.now() - 40 * 86400000, put = (k, v) => d.m.set(k, JSON.stringify(v)); put('seats/u_a/m/OLD-0', { at: old }); put('seats/u_b/m/OLD-1', { at: old }); put('matches/AAAAAA', { host: 'u_a', at: old }); put('matches/BBBBBB', { host: 'u_b', at: old }); put('data/users/u_a/hb-OLD-0', { at: old });
  const a = netOf({ db: d.api('u_a'), uid: 'u_a' }, new Store(), { tidy: 50 }).host({ mode: 'db', fighter: 'dummy' }); await sleep(400); assert.deepEqual([...d.m.keys()].sort(), ['data/users/u_a/hb-' + a.code + '-0', 'matches/BBBBBB', 'matches/' + a.code, 'seats/u_a/m/' + a.code + '-0', 'seats/u_b/m/OLD-1'].sort()); await closeAll(a);
});
test('clock: a claim moves only a player whose own clock agrees, and only to a plain wait', async () => {
  let ahead = 0; const now = () => Date.now() + ahead, hub = new Hub(4, { drop: 0.1 }), x = { now }; const a = netOf({ room: hub.page().ns }, new Store(), {}, x).host({ mode: 'room', fighter: 'dummy', clock: 20 }), b = netOf({ room: hub.page().ns }, new Store(), {}, x).join({ mode: 'room', code: a.code, fighter: 'dummy' });
  await a.ready; await b.ready; assert.equal(b.clock, 20); const forced = []; b.link.onForced((f) => forced.push(f)); const mine = a.link.exchange(0, act('jab')); await until(() => b.link.peerReady(), 'sealed'); assert.equal(a.link.claim(), false); assert.ok(a.link.deadline() > now()); ahead = 21000; assert.equal(a.link.claim(), true);
  assert.equal((await within(mine, 3000, 'claim')).m, 'wait'); assert.equal(forced[0].action.m, 'wait'); assert.equal((await b.link.exchange(0, act('shove'))).m, 'jab'); assert.equal(b.link.acts(0)[1].m, 'wait');
  await a.concede(); await until(() => b.status === 'over', 'concede'); assert.deepEqual(b.result, { win: 1, why: 'concede' }); assert.deepEqual(a.result, b.result); await assert.rejects(b.link.exchange(1, null), (e) => e.code === 'over'); await closeAll(a, b);
});
