// Online play for Held Breath. README.md describes everything the rest of the game needs to know.
import * as SIM from '../sim/index.js';
import { openLive } from './live.js';
import { openPaste, readText } from './paste.js';
import { newRecord, summary } from './table.js';
import { createVault } from './vault.js';
import { hasFighter } from './duel.js';
import { randomHex } from './sha256.js';
import { cleanCode, cleanName, newCode, isInteger } from './codec.js';
import { CAPS, ERR } from './text.js';

const TIMING = { probe: 10000, beat: 1500, soon: 40, retry: 1000, grace: 5000, tidy: 20000 };

/** Looks for the platform's capabilities. `use()` may take a minute or never answer, so nothing here is awaited by the page. */
function createCaps(claude, timing, vault) {
  const state = { room: ['checking', 'checking'], db: ['checking', 'checking'], code: ['ready', 'code'] }, subs = new Set(), found = {};
  let uid = null;
  const snap = () => Object.fromEntries(Object.entries(state).map(([k, [s, why]]) => [k, { state: s, why, text: CAPS[why] }]));
  const set = (k, s, why) => { if (state[k][0] === s && state[k][1] === why) return; state[k] = [s, why]; const c = snap(); for (const f of [...subs]) try { f(c); } catch (e) { globalThis.console?.error(e); } };
  const use = async (api, name) => { try { return (await api.use(name)) || null; } catch { return null; } };
  const api = (async () => { for (let k = 0; k < 8; k++) { const c = claude(); if (c && typeof c.use === 'function') return c; await new Promise((ok) => setTimeout(ok, timing.probe / 40)); } return null; })();
  const look = (k, more) => { found[k] = api.then(async (a) => {
    if (!a) { set(k, 'off', 'nohost'); return null; }
    const t = setTimeout(() => { if (state[k][0] === 'checking') set(k, 'off', 'slow'); }, timing.probe), ns = await use(a, k); clearTimeout(t);
    const why = !ns ? 'unavailable' : more ? await more(a, ns) : ''; set(k, why ? 'off' : 'ready', why || k); return why ? null : ns;
  }); };
  look('room', async (a, ns) => { ns.onConnection?.(() => {}, () => set('room', 'off', 'unavailable')); return ''; });
  look('db', async (a, ns) => {
    const user = await Promise.race([use(a, 'user'), new Promise((ok) => setTimeout(ok, timing.probe, null))]);
    try { if (user && (await user.can?.('data.write')) === false) return 'viewer'; } catch { /* then a refused write will tell */ }
    try { uid = (user && (await user.id?.())) || null; } catch { uid = null; }
    if (typeof uid !== 'string' || !/^[A-Za-z0-9_\-~:@+][A-Za-z0-9_.\-~:@+]{0,127}$/.test(uid)) uid = null;
    vault.connect(ns, uid); return '';
  });
  return { snap, get: (k) => found[k], why: (k) => state[k][1], uid: () => uid, onChange(cb) { subs.add(cb); cb(snap()); return () => subs.delete(cb); } };
}

/** options are for tests: { sim, storage, claude, now, timing } */
export function createNet(options = {}) {
  let storage = options.storage; if (storage === undefined) try { storage = globalThis.localStorage; } catch { storage = null; }
  const timing = { ...TIMING, ...options.timing }, now = options.now || (() => Date.now()), sim = options.sim || SIM, vault = createVault(storage, now, timing.retry);
  const caps = createCaps(() => (options.claude === undefined ? globalThis.claude : options.claude), timing, vault), env = { sim, rules: sim.RULES ?? 1, vault, now, timing, caps, hex: randomHex };

  /** begun under other rules: the same moves would now lead somewhere else, so it cannot go on */
  const stale = (r) => !!r.match && (r.rr ?? 1) !== env.rules;
  /** a session that could not even start, in the shape of a real one */
  const failed = (mode, me, code, text) => {
    const error = { code, text: text || ERR[code] }, err = Object.assign(new Error(error.text), { code }), ready = Promise.reject(err); ready.catch(() => {});
    const s = { mode, me, code: '', name: '', clock: 0, status: 'error', text: error.text, error, result: null, match: null, peer: null, link: null, ready, outbox: '', onStatus: (cb) => { cb(s); return () => {}; }, onOutbox: () => () => {}, players: () => [], receive: async () => ({ ok: false, ...error }), concede: async () => {}, close() {} };
    return s;
  };
  const start = (mode, me, code, o, extra) => {
    if (!['room', 'db', 'code'].includes(mode) || !hasFighter(sim, o.fighter)) return failed(mode, me, 'bad-setup');
    const rec = newRecord(env, mode, code, me, { ...o, stage: isInteger(o.stage, 0, 3) ? o.stage : 0, clock: mode !== 'code' && isInteger(o.clock, 0, 604800) ? o.clock : 0 });
    return mode === 'code' ? openPaste(env, rec, extra) : openLive(env, rec, extra);
  };
  const invite = (text) => { const m = readText(text); return m.bad ? { bad: m.bad } : m.kind !== 'invite' ? { bad: 'bad-invite' } : hasFighter(sim, m.fighter) ? m : { bad: 'version' }; };

  return {
    capabilities: caps.snap, onChange: caps.onChange,
    host: (o = {}) => start(o.mode, 0, cleanCode(o.code) || newCode(randomHex), o, { listed: !!o.listed }),
    join(o = {}) {
      if (o.mode === 'code') { const m = invite(o.code); return m.bad ? failed('code', 1, 'bad-invite', m.bad === 'version' ? ERR.version : ERR['bad-invite']) : start('code', 1, m.code, o, { invite: m }); }
      const code = cleanCode(o.code); return code ? start(o.mode, 1, code, o) : failed(o.mode, 1, 'nohost');
    },
    peek(text) { const m = invite(text); return m.bad ? null : { name: m.name, fighter: m.fighter, stage: m.stage }; },
    async saved() {
      const open = async () => (await vault.list()).filter((r) => !r.result || r.outbox).map((r) => ({ ...summary(r), old: stale(r) })), list = await open(); if (list.length) return list;
      await Promise.race([caps.get('db'), new Promise((ok) => setTimeout(ok, timing.probe))]); return open(); // nothing here: maybe on another device
    },
    resume(e) {
      const rec = e && vault.load(e); if (!rec || !hasFighter(sim, rec.f)) return failed(e?.mode, e?.me | 0, 'bad-setup');
      if (stale(rec)) return failed(rec.mode, rec.me, 'version', ERR.outgrown); rec.rr = env.rules;
      rec.tab = randomHex(8); return rec.mode === 'code' ? openPaste(env, rec) : openLive(env, rec);
    },
    forget: (e) => vault.forget(e),
    async openMatches() {
      const db = caps.snap().db.state === 'ready' && (await caps.get('db')); if (!db) return [];
      try {
        const q = await db.collection('matches').where('open', '==', 1).limit(100).get();
        return q.docs.map((d) => { const x = d.data(); return { code: cleanCode(d.id), name: cleanName(x.nm), fighter: hasFighter(sim, x.f) ? x.f : '', stage: isInteger(x.st, 0, 3) ? x.st : 0, at: Number.isFinite(x.at) ? x.at : 0 }; })
          .filter((m) => m.code && m.fighter && now() - m.at < 7 * 86400000).sort((a, b) => b.at - a.at).slice(0, 20);
      } catch { return []; }
    },
  };
}
