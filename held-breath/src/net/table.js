// The session object and the link the match view plays through. The same for every mode; the mode itself only supplies
// `hooks`: submit(action), locked(), peerReady(), claim(), concede(), stop().
// All work goes through one queue (T.run), because hashing is asynchronous and a packet may arrive in the middle of it.
import { createDuel } from './duel.js';
import { cleanName, hex8, isInteger } from './codec.js';
import { ERR, SAY } from './text.js';

const problem = (code, text) => Object.assign(new Error(text || ERR[code] || code), { code });
const listeners = () => { const set = new Set(); return { add(f) { set.add(f); return () => set.delete(f); }, fire(x) { for (const f of [...set]) try { f(x); } catch (e) { globalThis.console?.error(e); } } }; };

export function createTable(env, rec, hooks) {
  const { sim, vault, now } = env, me = rec.me, them = 1 - me;
  const onStatus = listeners(), onForced = listeners(), onOutbox = listeners(), waiting = new Set();
  let duel = null, dead = null, chain = Promise.resolve(), told = '', readyOk, readyNo;
  const ready = new Promise((a, b) => { readyOk = a; readyNo = b; }); ready.catch(() => {});

  const link = {
    exchange: (turn, action) => new Promise((ok, no) => {
      T.run(async () => {
        if (dead) return no(dead);
        if (!duel || !isInteger(turn, 0, duel.turn)) return no(problem('bad-turn'));
        if (turn < duel.turn) return ok(duel.acts(turn)[them]);
        if (duel.over || rec.result) return no(problem('over'));
        const w = { turn, ok, no }; waiting.add(w);
        await hooks.submit(action);
      });
    }),
    acts: (turn) => duel.acts(turn),
    verify: async (turn, hash) => { await chain; if (!duel || turn >= duel.turn) return { ok: false, state: duel ? duel.state() : null }; const ok = duel.hash(turn + 1) === hex8(hash); return { ok, state: ok ? null : duel.state(turn + 1) }; },
    resume: () => (duel ? duel.lines().map((_, t) => duel.acts(t)) : []),
    state: (turn) => (duel ? duel.state(turn) : null),
    get turn() { return duel ? duel.turn : 0; },
    locked: (turn = link.turn) => (!duel || turn > duel.turn ? null : turn < duel.turn ? duel.acts(turn)[me] : hooks.locked()),
    peerReady: () => !!duel && !duel.over && hooks.peerReady(),
    deadline: () => (duel && rec.ck && !duel.over ? rec.openedAt + rec.ck * 1000 : 0),
    claim: () => !!duel && !dead && hooks.claim(),
    onForced: (cb) => onForced.add(cb),
    close: () => session.close(),
  };
  const session = {
    mode: rec.mode, code: rec.code, me, name: rec.nm, clock: rec.ck, status: 'connecting', text: SAY.connecting, error: null, result: null, match: null, peer: null, link, ready, outbox: '',
    onStatus: (cb) => { const off = onStatus.add(cb); try { cb(session); } catch (e) { globalThis.console?.error(e); } return off; },
    onOutbox: (cb) => { const off = onOutbox.add(cb); if (session.outbox) cb(session.outbox); return off; },
    players: () => { const a = [{ type: 'human', name: rec.nm }, { type: 'remote', link, name: rec.peer ? rec.peer.nm : 'Player' }]; return me ? a.reverse() : a; },
    receive: async () => ({ ok: false, code: 'closed', text: ERR.unavailable }),
    concede: () => T.run(async () => { if (!dead && duel && !duel.over && !rec.result) await hooks.concede(); }),
    close: () => T.die('closed', 'closed'),
  };
  const T = {
    session, get duel() { return duel; }, get dead() { return dead; },
    run(fn) { const p = chain.then(() => fn()); chain = p.catch((e) => { globalThis.console?.error(e); T.die('error', 'internal'); }); return p.catch(() => undefined); },
    say(status, text) { // tells the page only when something it can show has changed
      if (dead) return; session.status = status; session.text = text; T.touch();
    },
    touch() {
      const p = rec.peer; session.clock = rec.ck; session.peer = p ? { name: p.nm, fighter: p.f, online: p.on ?? null } : null;
      const key = JSON.stringify([session.status, session.text, session.peer, session.error, session.result, link.peerReady()]);
      if (key !== told) { told = key; onStatus.fire(session); }
    },
    die(status, code, text) {
      if (dead) return; dead = problem(code, text); session.text = dead.message; session.status = status; if (status === 'error') session.error = { code, text: dead.message };
      for (const w of waiting) w.no(dead); waiting.clear(); readyNo(dead); try { hooks.stop(); } catch { /* going away anyway */ } T.touch();
    },
    fail: (code, text) => T.die('error', code, text),
    begin(match, d) {
      rec.match = match; duel = d || createDuel(sim, match, rec.log); session.match = { ...match }; if (!rec.openedAt) rec.openedAt = now(); readyOk(session.match);
      if (duel.over && !rec.result) rec.result = { win: duel.win, why: 'fight' };
    },
    redo() { duel = rec.match ? createDuel(sim, rec.match, rec.log) : null; }, // back to what the record says
    /** both actions of the current turn are known: `mine` and `theirs` are packed, '' when that side had no choice */
    play(mine, theirs) {
      const ticks = duel.play(me ? [theirs, mine] : [mine, theirs]); rec.log = duel.lines(); rec.openedAt = now() + Math.round((ticks * 1000) / 60);
      if (duel.over) rec.result = { win: duel.win, why: 'fight' };
    },
    /** hand out what has become known. Called after saving, so the player never sees what could be lost. */
    settle() {
      if (dead) return; if (duel) for (const w of waiting) if (w.turn < duel.turn) { waiting.delete(w); w.ok(duel.acts(w.turn)[them]); }
      if (rec.result) { session.result = { ...rec.result }; for (const w of waiting) w.no(problem('over')); waiting.clear(); }
    },
    async save(take) { if (!(await vault.save(rec, take))) { T.die('error', 'moved'); return false; } return true; },
    forced: (action) => onForced.fire({ turn: duel.turn, action }),
    outbox(text) { rec.outbox = text; if (session.outbox !== text) { session.outbox = text; onOutbox.fire(text); } },
  };
  return T;
}

/** the part of a saved record every mode starts from */
export function newRecord(env, mode, code, me, o) {
  return { v: 1, rr: env.rules, mode, code, me, n: 0, at: env.now(), tab: env.hex(8), nm: cleanName(o.name), f: o.fighter, st: o.stage | 0, ck: o.clock | 0, peer: null, share: '', hs: '', gs: '', mid: '', match: null, log: [], openedAt: 0, result: null };
}
export const summary = (r) => ({ mode: r.mode, code: r.code, me: r.me, name: r.nm, fighter: r.f, peerName: r.peer ? r.peer.nm : '', peerFighter: r.peer ? r.peer.f : '', turn: r.log.length, at: r.at });
