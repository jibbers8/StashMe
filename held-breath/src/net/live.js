// The protocol for `room` and `db`. Each side only ever publishes its absolute state: who I am, my seal for the current turn, my openings,
// the hash I arrived at, and a number that grows with every change. pump() looks at the newest packet of the other side and does whatever
// can be done; running it twice, or late, or with a packet skipped, makes no difference.
import { createTable } from './table.js';
import { checkPacket, unpackAct, isInteger, RELOADS } from './codec.js';
import { hasFighter, probe } from './duel.js';
import { tag } from './sha256.js';
import { roomWire, dbWire } from './wires.js';
import { SAY } from './text.js';

const chain = async (k, times) => { for (let i = 0; i < times; i++) k = await tag('key', k); return k; };
// what I know about the current turn: my action, nonce, seal, whether I have opened, and the other side's seal
const blank = () => ({ act: '', nonce: '', h: '', open: 0, ph: '', again: 0 });

export function openLive(env, rec, { listed = false } = {}) {
  const { sim, now, hex, timing } = env, me = rec.me, them = 1 - me;
  let wire = null, last = null, lastN = 0, body = '', acked = 0, first = 0, soon = 0, beats = 0, beat = 0, slow = 0, claim = -1, ownSeal = -1, gone = '', key = '';
  rec.cur ||= blank(); rec.mine ||= []; rec.reloads ??= -1; rec.sid ||= '';
  const T = createTable(env, rec, {
    submit: async (action) => { await lockIn(action); await turnover(); },
    locked: () => (rec.cur.act ? unpackAct(rec.cur.act) : null),
    peerReady: () => !!rec.cur.ph,
    claim() { const D = T.duel; if (!rec.ck || D.over || !D.need(them) || rec.cur.ph || now() < T.session.link.deadline() + timing.grace) return false; claim = D.turn; T.run(turnover); return true; },
    concede: async () => { rec.end = 'me'; rec.result = { win: them, why: 'concede' }; await turnover(); },
    stop() { clearInterval(beat); clearTimeout(soon); clearTimeout(slow); if (wire) wire.stop(); },
  });
  const who = () => (rec.peer ? rec.peer.nm : 'your opponent');

  // ───────── what I publish ─────────
  function packet() {
    const hi = me === 0 ? { f: rec.f, nm: rec.nm, st: rec.st, ck: rec.ck, hs: rec.hs, gs: rec.gs, ss: rec.gs ? rec.share : '', no: rec.no || '' } : { f: rec.f, nm: rec.nm, hs: rec.hs, gs: rec.gs, rv: rec.rv || '' };
    const p = { v: 1, c: rec.code, w: me, n: rec.n, hi, e: rec.end === 'me' ? 'concede' : '' }, D = T.duel; if (!D) return p;
    p.t = D.turn; p.h = rec.cur.h; p.s = p.t + ':' + D.hash(p.t) + ':' + (D.replayed ? 1 : 0); if (claim === p.t) p.cl = claim; if (rec.cur.open && rec.cur.ph) p.g = rec.cur.ph;
    // a live packet has little room: normally the last few openings, further back if the other side says it is further back
    p.b = wire.reliable ? 0 : Math.max(0, Math.min(p.t - 2, last && last.t >= 0 ? last.t : p.t)); p.o = rec.mine.slice(p.b);
    while (p.o.length > 1 && JSON.stringify(p).length > wire.max - 700) p.o.pop();
    return p;
  }
  /** saves first, then sends: whatever leaves this machine can be explained after a reload */
  async function publish(again) {
    if (T.dead) return false; if (!wire) { await T.save(); return false; }
    const p = packet(); delete p.n; const text = JSON.stringify(p), changed = text !== body;
    if (!changed && !again) return false;
    if (changed) { body = text; rec.n = Math.max(rec.n + 1, now()); first ||= rec.n; beats = 0; if (!(await T.save())) return true; }
    p.n = rec.n; if (!wire.reliable) { p.y = lastN; p.q = acked < rec.n ? 1 : 0; p.lk = key; p.j = rec.reloads; }
    wire.send(p); return changed;
  }
  async function turnover() { await pump(); await publish(); T.settle(); mood(); }

  // ───────── my move ─────────
  async function lockIn(action) {
    const D = T.duel, t = D.turn, cur = rec.cur; if (cur.act || !D.need(me)) return;
    cur.again = ownSeal === t ? 1 : 0; // sealed on another device and lost: this one replaces it, if the other side has not opened yet
    cur.act = D.clean(me, action); if (D.need(them)) { cur.nonce = hex(16); cur.h = await tag('act', rec.mid, me, t, cur.act, cur.nonce); }
  }

  // ───────── the other side ─────────
  async function pump() {
    if (T.dead) return; let p = last;
    if (!rec.match && !(p && (await hello(p)))) return;
    const D = T.duel; if (p && (p.hi.hs !== rec.hs || p.hi.gs !== rec.gs)) p = null; // same code, other match
    if (p && p.e && !D.over && !rec.result) { rec.end = 'peer'; rec.result = { win: me, why: 'concede' }; await T.save(); }
    while (!D.over && !rec.result && !(p && p.s && !agree(p.s))) {
      const t = D.turn, mine = D.need(me), theirs = D.need(them), cur = rec.cur;
      if (!cur.act && rec.mine[t]) { [cur.act, cur.nonce] = rec.mine[t].split('|'); cur.open = 1; } // played on another device, already public
      if (p && p.cl === t && mine && !cur.act && rec.ck && now() >= T.session.link.deadline()) { await lockIn(null); T.forced(unpackAct(cur.act)); }
      // Their seal. Once mine is open, the seal I hold is final.
      if (mine && theirs && p && p.t === t && p.h && !cur.open) cur.ph = p.h;
      if (cur.again && theirs) { // a replaced seal: they must have answered the new one, otherwise I could be choosing with their move in sight
        if (!p || p.t !== t || !p.g) break; if (p.g !== cur.h) return forfeit(); cur.again = 0;
      }
      if (mine && cur.act && !cur.open && (!theirs || cur.ph)) { cur.open = 1; rec.mine[t] = cur.act + '|' + cur.nonce; }
      if (mine && !cur.open) break;
      let act = '';
      if (theirs) {
        const got = p && p.t >= 0 ? p.o[t - p.b] : ''; if (!got) break;
        const [a, nonce = ''] = got.split('|'); act = a;
        if (!unpackAct(a) || (mine && cur.ph && (await tag('act', rec.mid, them, t, a, nonce)) !== cur.ph) || (mine && !cur.ph && !wire.reliable)) return T.fail('cheat');
      }
      if (!rec.mine[t]) rec.mine[t] = '';
      T.play(cur.act, act); rec.cur = blank(); claim = -1;
    }
  }
  /** I cannot open what I sealed. Whoever cannot open loses, or losing the key would be a free way out. */
  async function forfeit() { rec.end = 'me'; rec.result = { win: them, why: 'concede' }; await publish(); T.fail('lost-seal'); }
  /** compares hashes. A mismatch first makes both sides replay their log; only then is it final. */
  function agree(s) {
    const D = T.duel; if (s.k > D.turn || D.hash(s.k) === s.h) return true;
    if (!D.replayed) { D.rebuild(); if (D.hash(s.k) === s.h) return true; }
    if (s.r) T.fail('desync'); return false;
  }
  async function hello(p) {
    const hi = p.hi; if (!hasFighter(sim, hi.f)) { if (me) T.fail('version'); return false; }
    const rules = (a, b, st, ck) => tag('rules', probe(sim, a, b), a, b, st, ck).then((x) => x.slice(0, 16));
    const settle = async (a, b, share) => {
      rec.mid = (await tag('mid', rec.code, rec.hs, rec.gs, a, b, rec.st, rec.ck)).slice(0, 32);
      T.begin({ a, b, seed: (parseInt((await tag('roll', share, rec.gs, rec.code)).slice(0, 8), 16) & 0x7fffffff) || 1, stage: rec.st }); return true;
    };
    if (me === 0) {
      if (hi.hs !== rec.hs || !hi.gs) return false;
      if (hi.rv !== (await rules(rec.f, hi.f, rec.st, rec.ck))) { rec.no = hi.gs; return false; }
      rec.gs = hi.gs; rec.peer = seat(p); return settle(rec.f, hi.f, rec.share);
    }
    if (rec.hs !== hi.hs) { rec.hs = hi.hs; rec.st = hi.st; rec.ck = hi.ck; rec.gs = hex(16); rec.rv = await rules(hi.f, rec.f, hi.st, hi.ck); rec.peer = null; }
    if (rec.peer && hi.f !== rec.peer.f) { T.fail('cheat'); return false; } rec.peer = seat(p); // until the match begins the host may still reload and get a new label
    if (hi.no === rec.gs) { T.fail('version'); return false; }
    if (!hi.gs) return false; if (hi.gs !== rec.gs) { T.fail('full'); return false; }
    if (hi.st !== rec.st || hi.ck !== rec.ck || (await tag('seed', rec.code, hi.ss)) !== rec.hs) { T.fail('cheat'); return false; }
    return settle(hi.f, rec.f, hi.ss);
  }
  const seat = (p) => ({ nm: p.hi.nm, f: p.hi.f, lab: p.from.lab, by: p.from.by, lk: p.lk, j: p.j, on: wire.reliable ? null : true });
  /** Is this sender the one who holds the other seat? A reloaded page has a new label, so it shows a key: hashing it once for every reload since
   *  the last one I know of has to give the key I know. Works however many reloads I missed, and an old key is worth nothing. */
  async function seated(p, from) {
    const s = rec.peer; if (!s || !rec.match || from.lab === s.lab) return true;
    if (wire.reliable || p.n <= lastN) return false;
    let ok = !!from.by && from.by === s.by; if (!ok && p.j > s.j) ok = (await chain(p.lk, p.j - s.j)) === s.lk;
    if (ok) { s.lab = from.lab; s.by = from.by; s.lk = p.lk; s.j = p.j; } return ok;
  }
  const hear = (raw, from) => T.run(async () => {
    if (T.dead || !wire) return; const p = checkPacket(raw, wire.max * 2); if (!p || p.c !== rec.code || p.w !== them) return;
    if (p.v !== 1) { if (me && !rec.peer) T.fail('version'); return; }
    if (!(await seated(p, from))) return; p.from = from;
    if (rec.peer && !wire.reliable && from.lab !== gone) rec.peer.on = true; // a late packet does not bring back somebody who left
    if (p.y >= first && p.y <= rec.n && p.y > acked) acked = p.y;
    const fresh = p.n > lastN; if (fresh) { lastN = p.n; last = p; await pump(); }
    if (!(await publish()) && !wire.reliable && (fresh || p.q) && !soon) soon = setTimeout(() => { soon = 0; T.run(() => publish(true)); }, timing.soon);
    T.settle(); mood();
  });

  /** the sentence on screen */
  function mood() {
    const D = T.duel, n = who(); if (T.dead) return;
    if (!D) return T.say(wire ? 'waiting' : 'connecting', !wire ? SAY.connecting : wire.reliable && !wire.idle ? SAY.saving : me ? (rec.peer && wire.reliable ? SAY.joined(n) : !rec.peer && beats > 5 ? SAY.nobody : SAY.guest(rec.code)) : rec.no ? SAY.stranger : wire.reliable ? SAY.hostSlow(rec.code) : SAY.host(rec.code));
    if (rec.result) return T.say('over', rec.end === 'peer' ? SAY.conceded(n) : rec.end === 'me' ? SAY.concede : SAY.over);
    if (!wire || !last) return T.say('playing', SAY.reconnecting);
    if (rec.peer.on === false) return T.say('playing', SAY.away(n));
    if (D.need(me) && !rec.cur.act) return T.say('playing', rec.cur.ph ? SAY.ready(n) : SAY.move);
    if (wire.reliable) return T.say('playing', wire.idle ? SAY.saved(n) : SAY.saving);
    if (rec.ck && now() > T.session.link.deadline() + timing.grace) return T.say('playing', SAY.late(n));
    T.say('playing', D.need(me) ? SAY.sealed(n) : SAY.theirs(n));
  }

  // ───────── start ─────────
  const tick = () => T.run(async () => {
    if (T.dead) return; if (!env.vault.holds(rec)) return T.fail('moved'); if (!wire) return;
    if (last && T.duel && last.cl === T.duel.turn && !rec.cur.act) await turnover(); else mood();
    beats++; if (!wire.reliable && acked < rec.n && (beats < 40 || beats % 4 === 0)) await publish(true);
  });
  T.run(async () => {
    if (rec.peer) rec.peer.on = null; if (rec.match) T.begin(rec.match);
    rec.root ||= hex(32); if (++rec.reloads > RELOADS) return T.fail('lost'); key = await chain(rec.root, RELOADS - rec.reloads);
    if (me === 0 && !rec.hs) { rec.share = hex(16); rec.hs = await tag('seed', rec.code, rec.share); }
    await T.save(true); T.settle(); mood(); slow = setTimeout(() => { if (!wire && !T.duel) T.say('connecting', SAY.still); }, timing.probe);
    connect().catch((e) => { if (e) { globalThis.console?.error(e); T.fail('internal'); } });
  });
  async function connect() {
    const ns = await env.caps.get(rec.mode); if (T.dead) return; if (!ns) return T.fail(env.caps.why(rec.mode) === 'viewer' ? 'readonly' : 'unavailable');
    let open; const wired = new Promise((ok) => { open = ok; }); // a snapshot may come before the wire is in place, and it comes only once
    const on = { packet: (raw, from) => wired.then(() => hear(raw, from)), fail: (c) => T.fail(c), sent: () => T.run(mood), here: (lab) => T.run(() => { if (lab !== gone) return; gone = ''; if (rec.peer && rec.peer.lab === lab) { rec.peer.on = true; mood(); } }),
      left: (lab) => T.run(() => { gone = lab; if (rec.peer && rec.peer.lab === lab && rec.peer.on) { rec.peer.on = false; mood(); } }) };
    if (rec.mode === 'room') wire = await roomWire({ room: ns, code: rec.code, timing, on });
    else { rec.sid ||= env.caps.uid() || 'x' + hex(12); const w = await dbWire({ db: ns, uid: env.caps.uid(), rec, listed, timing, now, on }); await adopt(w.own); wire = w; }
    if (T.dead) return wire.stop();
    open(); beat = setInterval(tick, timing.beat); T.run(turnover);
  }
  /** play by turn on a second device: what this player published elsewhere counts as played */
  async function adopt(raw) {
    const p = raw && checkPacket({ ...raw }, 240000); if (!p || p.w !== me || !rec.match || p.hi.hs !== rec.hs || p.hi.gs !== rec.gs || p.t < 0) return;
    for (let i = rec.mine.length; i < p.o.length; i++) rec.mine[i] = p.o[i];
    if (p.h && isInteger(p.t, 0, 1e6)) ownSeal = p.t;
  }
  return T.session;
}
