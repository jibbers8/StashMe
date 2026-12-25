// How packets travel. A wire has send(packet), stop(), `reliable` and `max` (bytes of JSON), and reports through
// on.packet(raw, { lab, by }), on.here(lab), on.left(lab), on.fail(code), on.sent(). `lab` is a sender label the platform vouches for.
const DAY = 86400000, FATAL = ['revoked', 'not_granted', 'capability_disabled', 'capability_removed'];
const SEG = /^[A-Za-z0-9_\-~:@+][A-Za-z0-9_.\-~:@+]{0,127}$/;

/** Live: a named room. Presence holds the newest packet (newcomers get it, reconnects repeat it); the topic is a second, quicker copy. */
export async function roomWire({ room, code, timing, on }) {
  const name = 'hb-' + code.toLowerCase(); let r = null, stopped = false, last = null, topic = true, subs = [];
  const drop = () => { for (const f of subs) try { f(); } catch { /* already gone */ } subs = []; };
  const send = (p) => {
    last = p; if (!r || stopped) return;
    Promise.resolve(r.presence({ hb: p })).catch(() => {});
    if (topic) Promise.resolve(r.emit('hb', p)).catch((e) => { if (e && e.code === 'not_permitted') topic = false; }); // this viewer may not send on topics: presence is enough
  };
  const hear = (s, raw) => { if (!stopped && s && !s.sameTab && s.kind !== 'agent' && typeof s.peer === 'string' && raw) on.packet(raw, { lab: s.peer, by: typeof s.by === 'string' ? s.by : null }); };
  const ended = (e) => { if (stopped) return; drop(); r = null; const c = e && e.code; if (c === 'not_permitted' || FATAL.includes(c)) on.fail('lost'); else setTimeout(enter, timing.retry); };
  async function enter() {
    for (let k = 0; !stopped; k++) {
      try { r = room.join ? await room.join(name) : room; break; } catch (e) { const c = e && e.code; if (c === 'not_permitted' || c === 'invalid_argument' || FATAL.includes(c)) { on.fail('unavailable'); return; } }
      await new Promise((ok) => setTimeout(ok, Math.min(timing.retry * (k + 1), 15000)));
    }
    if (stopped) { r?.leave?.(); return; }
    let once = false; const lost = (e) => { if (!once) { once = true; ended(e); } };
    subs = [r.on('hb', (m) => hear(m, m.data), lost), r.onPeers((c) => { for (const p of c.joined) on.here(p.peer); for (const p of c.joined.concat(c.updated)) hear(p, p.presence && p.presence.hb); for (const p of c.left) on.left(p.peer); }, lost)];
    if (last) send(last);
  }
  enter();
  return { reliable: false, max: 3900, send, stop() { stopped = true; drop(); try { Promise.resolve(r?.presence?.({ hb: null })).catch(() => {}); Promise.resolve(r?.leave?.()).catch(() => {}); } catch { /* leaving */ } } };
}

/** Play by turn: a signpost at matches/<code>, and one document per player that only that player writes. */
export async function dbWire({ db, uid, rec, listed, timing, now, on }) {
  const sid = rec.sid, key = rec.hs.slice(0, 16), sign = db.doc('matches/' + rec.code), seat = (who, w) => db.doc('seats/' + who + '/m/' + rec.code + '-' + w), mine = seat(sid, rec.me);
  let stopped = false, next = null, busy = false, stored = false, foe = null; const subs = [];
  const nap = (ms) => new Promise((ok) => setTimeout(ok, ms));
  const refused = (e) => { const c = e && e.code; return c === 'invalid_argument' || c === 'transform_error' ? 'readonly' : c === 'quota_exceeded' ? 'quota' : FATAL.includes(c) ? 'lost' : ''; };
  const keep = async (fn) => { for (let k = 0; !k || !stopped; k++) { try { return await fn(); } catch (e) { if (!e || !e.code) throw e; const c = refused(e); if (c) { on.fail(c); break; } await nap(Math.min(timing.retry * (k + 1), 15000)); } } throw null; }; // null: already reported
  const watch = (ref, fn) => { let off = null; const go = () => { if (!stopped) off = ref.onSnapshot((s) => { if (!stopped && s.exists) fn(s.data()); }, (e) => { const c = refused(e); if (c) on.fail(c === 'readonly' ? 'lost' : c); else setTimeout(go, timing.retry * 2); }); }; go(); subs.push(() => off && off()); };
  const meet = (who) => { if (foe || typeof who !== 'string' || !SEG.test(who)) return; foe = who; watch(seat(who, 1 - rec.me), (d) => on.packet(d.p, { lab: who, by: null })); };
  // a move handed over just before leaving is still written, so this does not look at `stopped`
  const flush = async () => { if (busy) return; busy = true; try { while (next) { const p = next; next = null; await keep(() => mine.set({ v: 1, at: now(), tab: rec.tab, p })); stored = true; } } catch (e) { if (e) throw e; } finally { busy = false; } on.sent(); };

  const had = await keep(() => mine.get()), own = had.exists && had.data().p; // what this player last published, perhaps from another device
  const newer = own && own.n > rec.n ? own : null; if (newer) rec.n = own.n;
  if (!rec.peer || !rec.peer.lab) {
    const post = await keep(() => sign.get()), d = post.exists ? post.data() : null;
    if (rec.me === 0) {
      if (d && d.host !== sid) { on.fail('taken'); throw null; }
      if (!d || d.key !== key) await keep(() => sign.set({ v: 1, key, host: sid, guest: '', open: listed ? 1 : 0, f: rec.f, nm: rec.nm, st: rec.st, ck: rec.ck, at: now() }));
    } else {
      if (!d || typeof d.host !== 'string' || !SEG.test(d.host)) { on.fail('nohost'); throw null; }
      if (d.guest && d.guest !== sid) { on.fail('full'); throw null; }
      if (sign.acquire) { const a = await keep(() => sign.acquire({ holder: sid + '-' + rec.tab, ttlMs: 5000 })); const again = a.acquired ? (await keep(() => sign.get())).data() : null; if (!again || (again.guest && again.guest !== sid)) { on.fail('full'); throw null; } }
      await keep(() => sign.update({ guest: sid, open: 0 })); meet(d.host);
    }
    if (rec.me === 0) watch(sign, (x) => { if (x.guest) meet(x.guest); });
  } else meet(rec.peer.lab);
  watch(mine, (d) => { if (d.tab !== rec.tab && d.p && d.p.n > rec.n) on.fail('moved'); });
  const later = setTimeout(() => tidy(db, sid, uid, now).catch(() => {}), timing.tidy); subs.push(() => clearTimeout(later));
  return { reliable: true, max: 120000, own: newer, get idle() { return stored && !busy && !next; }, send(p) { next = p; flush(); }, stop() { stopped = true; for (const f of subs) f(); } };
}
/** old matches of this player are removed after a month, a few at a time */
async function tidy(db, sid, uid, now) {
  const old = now() - 30 * DAY;
  for (const c of ['seats/' + sid + '/m', ...(uid ? ['data/users/' + uid] : [])]) for (const d of (await db.collection(c).where('at', '<', old).limit(10).get()).docs) await db.doc(c + '/' + d.id).delete();
  for (const d of (await db.collection('matches').where('host', '==', sid).limit(50).get()).docs) if (d.data().at < old) await db.doc('matches/' + d.id).delete();
}
