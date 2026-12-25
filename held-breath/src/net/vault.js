// What a player must not lose: their own sealed actions and nonces, and the log. Kept in localStorage; matches played by turn also get
// a copy in the player's private part of the page's database, so they can be continued on another device.
const PRE = 'hb.net.', DAY = 86400000;
const idOf = (r) => r.mode + '.' + r.code + '.' + r.me;
const usable = (r) => r && typeof r === 'object' && r.v === 1 && typeof r.code === 'string' && Array.isArray(r.log);

export function createVault(storage, now, retry = 1000) {
  let local = false, remote = null; const mem = new Map(), busy = new Map();
  try { storage.setItem(PRE + '?', '1'); storage.removeItem(PRE + '?'); local = true; } catch { /* private mode, sandbox, node */ }
  const read = (id) => { try { const t = local ? storage.getItem(PRE + id) : mem.get(id); const r = t ? JSON.parse(t) : null; return usable(r) ? r : null; } catch { return null; } };
  const ids = () => { if (!local) return [...mem.keys()]; const out = []; try { for (let i = 0; i < storage.length; i++) { const k = storage.key(i); if (k && k.startsWith(PRE)) out.push(k.slice(PRE.length)); } } catch { /* nothing to list */ } return out; };
  const docOf = (r) => remote.db.doc('data/users/' + remote.uid + '/hb-' + r.code + '-' + r.me);
  const ask = async (fn) => { for (let k = 0; ; k++) try { return await fn(); } catch (e) { if (k > 3 || !e || e.code !== 'unavailable') throw e; await new Promise((ok) => setTimeout(ok, retry)); } };
  const mirror = (r, text) => { // one write at a time, the newest text wins
    const id = idOf(r), b = busy.get(id); if (b) { b.next = text; return b.done; }
    const job = { next: text }; busy.set(id, job);
    job.done = (async () => { while (job.next) { const t = job.next; job.next = null; try { await ask(() => docOf(r).set({ v: 1, at: r.at, j: t })); } catch { break; } } busy.delete(id); })();
    return job.done;
  };
  return {
    get local() { return local; },
    connect(db, uid) { remote = db && uid ? { db, uid } : null; },
    /** false when another tab has taken this match over. Resolves once the record is safe. */
    async save(r, take) {
      const id = idOf(r), old = take ? null : read(id); if (old && old.tab !== r.tab) return false;
      r.at = now(); const text = JSON.stringify(r); mem.set(id, text);
      if (local) try { storage.setItem(PRE + id, text); } catch { local = false; }
      if (remote && (r.mode === 'db' || !local) && r.mode !== 'code') { const p = mirror(r, text); if (!local) await p; }
      return true;
    },
    holds(r) { const old = read(idOf(r)); return !old || old.tab === r.tab; },
    async load(e) {
      const r = read(idOf(e)); let far = null;
      if (remote && e.mode !== 'code') try { const s = await ask(() => docOf(e).get()); if (s.exists) far = JSON.parse(s.data().j); } catch { far = null; }
      return usable(far) && far.mode === e.mode && (!r || far.n > r.n) ? far : r;
    },
    async list() {
      const all = new Map(); for (const id of ids()) { const r = read(id); if (r) { if (now() - r.at > 45 * DAY) this.forget(r); else all.set(id, r); } }
      if (remote) try { const q = await ask(() => remote.db.collection('data/users/' + remote.uid).limit(100).get()); for (const d of q.docs) if (d.id.startsWith('hb-')) { const r = JSON.parse(d.data().j); if (usable(r) && !(all.get(idOf(r))?.n >= r.n)) all.set(idOf(r), r); } } catch { /* the local ones will do */ }
      return [...all.values()].sort((a, b) => b.at - a.at);
    },
    forget(e) { mem.delete(idOf(e)); try { storage.removeItem(PRE + idOf(e)); } catch { /* was not there */ } if (remote && e.mode !== 'code') try { docOf(e).delete().catch(() => {}); } catch { /* ditto */ } },
  };
}
