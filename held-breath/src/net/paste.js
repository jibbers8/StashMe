// `code` mode: the players are the network. Each text carries everything its sender can say before the other must speak:
// the opening they owe, their moves on turns nobody else could act on, and then either an answer in the clear to the other's seal
// or a new seal. Texts are numbered 0, 1, 2...: even ones come from the host. A text is checked completely before any of it counts.
import { createTable } from './table.js';
import { writer, reader, toText, fromText, unpackAct, cleanName, cleanCode, hex8, MAXACT } from './codec.js';
import { hasFighter, probe } from './duel.js';
import { tag } from './sha256.js';
import { RECEIVE, SAY } from './text.js';

const SHARE = 1, OPEN = 2, SEAL = 4, END = 8, CUT = 40; // hashes are cut to 160 bits here: 40 hex digits
const refuse = (code) => { throw Object.assign(new Error(code), { refuse: code }); };

/** → { kind:'invite'|'join'|'move', code, seq, ... } or { bad: reason } */
export function readText(text) {
  const got = fromText(text); if (got.code) return { bad: got.code };
  try {
    const r = reader(got.bytes), kind = r.u8(), code = cleanCode(r.str(6)); if (!code) return { bad: 'broken' };
    let m;
    if (kind === 1) m = { kind: 'invite', code, seq: 0, fighter: r.str(32), stage: r.u8(), name: cleanName(r.str(80)), hs: r.hex(CUT / 2) };
    else if (kind === 2) m = { kind: 'join', code, seq: 1, fighter: r.str(32), name: cleanName(r.str(80)), gs: r.hex(16), rv: r.hex(8) };
    else if (kind === 3) {
      const seq = r.num(), f = r.u8(); m = { kind: 'move', code, seq, share: f & SHARE ? r.hex(16) : '', open: f & OPEN ? [r.str(MAXACT), r.hex(16)] : null, acts: [], seal: '', end: !!(f & END) };
      const n = r.num(); if (n > 200) return { bad: 'broken' }; for (let i = 0; i < n; i++) m.acts.push(r.str(MAXACT));
      if (f & SEAL) m.seal = r.hex(CUT / 2); m.at = r.num(); m.hash = hex8(r.u32());
    } else return { bad: 'version' };
    r.end(); if (kind === 1 && m.stage > 3) return { bad: 'broken' }; return m;
  } catch { return { bad: 'broken' }; }
}
const mark = (text) => { const g = fromText(text); return g.bytes ? toText(g.bytes) : ''; };

export function openPaste(env, rec, { invite = null } = {}) {
  const { sim, hex } = env, me = rec.me, them = 1 - me;
  rec.speak ||= 0; rec.draft ||= { share: '', open: null, acts: [], seal: '' }; rec.sealed ||= null; rec.answer ||= ''; rec.ph ||= ''; rec.outbox ||= ''; rec.used ||= '';
  const T = createTable(env, rec, {
    submit,
    locked: () => unpackAct(rec.answer || (rec.sealed ? rec.sealed.act : '')),
    peerReady: () => !!rec.ph && !!rec.speak,
    claim: () => false,
    concede: async () => { rec.result = { win: them, why: 'concede' }; if (rec.speak) await flush(END); await finish(); },
    stop() {},
  });
  const who = () => (rec.peer ? rec.peer.nm : 'your opponent');
  const seedOf = (share) => tag('seed', rec.code, share).then((x) => x.slice(0, CUT));
  const sealOf = (i, t, act, nonce) => tag('act', rec.mid, i, t, act, nonce).then((x) => x.slice(0, CUT));

  // ───────── writing ─────────
  function flush(extra = 0) {
    const D = T.duel, d = rec.draft, w = writer().u8(3).str(rec.code).num(++rec.n);
    w.u8((d.share ? SHARE : 0) | (d.open ? OPEN : 0) | (d.seal ? SEAL : 0) | extra); if (d.share) w.hex(d.share); if (d.open) w.str(d.open[0]).hex(d.open[1]);
    w.num(d.acts.length); for (const a of d.acts) w.str(a); if (d.seal) w.hex(d.seal);
    w.num(D.turn).u32(parseInt(D.hash(D.turn), 16));
    rec.speak = 0; rec.draft = { share: '', open: null, acts: [], seal: '' }; T.outbox(toText(w.bytes));
  }
  /** my part of this text is complete as soon as the next choice is not mine */
  function maybe() { const D = T.duel; if (!rec.speak) return; if (D.over) { if (rec.draft.open || rec.draft.acts.length) flush(); else rec.speak = 0; } else if (!D.need(me)) flush(); }
  async function submit(action) {
    if (!rec.speak) return; const D = T.duel, t = D.turn, act = D.clean(me, action);
    if (!D.need(them)) { T.play(act, ''); rec.draft.acts.push(act); maybe(); }
    else if (rec.ph) { rec.draft.acts.push(act); rec.answer = act; flush(); }
    else { rec.sealed = { act, nonce: hex(16) }; rec.draft.seal = await sealOf(me, t, act, rec.sealed.nonce); flush(); }
    await finish();
  }
  async function finish(take) { if (await T.save(take)) { T.settle(); mood(); } }

  // ───────── reading ─────────
  const bad = (code) => ({ ok: false, code, text: RECEIVE[code] || RECEIVE.broken });
  async function receive(text) {
    if (T.dead) return { ...bad('closed'), text: T.dead.message };
    const m = readText(text); if (m.bad) return bad(m.bad);
    if (m.code !== rec.code) return bad('other-match'); if (m.seq % 2 === me) return bad('own');
    if (m.seq <= rec.n) return bad(mark(text) === rec.used ? 'duplicate' : 'old'); if (m.seq !== rec.n + 1) return bad('ahead');
    if (rec.result) return { ...bad('old'), text: SAY.over };
    const before = JSON.stringify(rec);
    try {
      if (m.kind === 'join') await joined(m); else if (m.kind === 'move') await moved(m); else refuse('broken');
    } catch (e) {
      for (const k of Object.keys(rec)) delete rec[k]; Object.assign(rec, JSON.parse(before)); T.redo(); // nothing happened
      if (!e.refuse) throw e; if (e.refuse === 'desync') T.fail('desync'); return bad(e.refuse);
    }
    rec.used = mark(text); rec.n = m.seq; T.outbox(''); if (rec.match && !T.session.match) T.begin(rec.match, T.duel);
    if (m.end) rec.result ||= { win: me, why: 'concede' }; else { rec.speak = 1; maybe(); }
    await finish(); return { ok: true, code: 'ok', text: T.session.text };
  }
  async function agreed(a, b, share) {
    rec.mid = (await tag('mid', rec.code, rec.hs, rec.gs, a, b, rec.st, 0)).slice(0, 32);
    rec.match = { a, b, seed: (parseInt((await tag('roll', share, rec.gs, rec.code)).slice(0, 8), 16) & 0x7fffffff) || 1, stage: rec.st }; T.redo();
  }
  const rules = (a, b) => tag('rules', probe(sim, a, b), a, b, rec.st, 0).then((x) => x.slice(0, 16));
  async function joined(m) {
    if (!hasFighter(sim, m.fighter) || m.rv !== (await rules(rec.f, m.fighter))) refuse('version');
    rec.gs = m.gs; rec.peer = { nm: m.name, f: m.fighter }; await agreed(rec.f, m.fighter, rec.share); rec.draft.share = rec.share;
  }
  async function moved(m) {
    if (m.share) { if (!me || rec.match) refuse('broken'); if ((await seedOf(m.share)) !== rec.hs) refuse('cheat'); await agreed(rec.peer.f, rec.f, m.share); }
    const D = T.duel; if (!D) refuse('broken'); let answered = false;
    if (!!m.open !== !!rec.answer) refuse('broken');
    if (m.open) {
      const [act, nonce] = m.open; if (!unpackAct(act) || (await sealOf(them, D.turn, act, nonce)) !== rec.ph) refuse('cheat');
      T.play(rec.answer, act); rec.answer = ''; rec.ph = '';
    }
    for (const a of m.acts) {
      if (answered || D.over || !D.need(them) || !unpackAct(a)) refuse('broken');
      if (!D.need(me)) T.play('', a);
      else { // the answer to my seal: now I owe the opening
        if (!rec.sealed) refuse('broken'); const s = rec.sealed; rec.sealed = null; rec.draft.open = [s.act, s.nonce]; T.play(s.act, a); answered = true;
      }
    }
    if (m.seal) { if (answered || rec.sealed || D.over || !D.need(me) || !D.need(them)) refuse('broken'); rec.ph = m.seal; }
    else if (!m.end && !answered && !D.over && (rec.sealed || D.need(them))) refuse('broken'); // they could have moved and did not
    if (m.at > D.turn) refuse('broken');
    if (D.hash(m.at) !== m.hash) { D.rebuild(); if (D.hash(m.at) !== m.hash) refuse('desync'); }
  }

  function mood() {
    const D = T.duel, n = who(); if (T.dead) return;
    if (!D) return T.say('waiting', me ? SAY.reply(n) : SAY.invite);
    if (rec.result) return T.say('over', rec.outbox ? SAY.last(n) : rec.result.why === 'concede' ? (rec.result.win === me ? SAY.conceded(n) : SAY.concede) : SAY.over);
    T.say('playing', rec.speak ? (rec.ph ? SAY.ready(n) : SAY.move) : SAY.reply(n));
  }

  T.session.receive = (text) => T.run(() => receive(text)).then((r) => r || bad('closed'));
  T.run(async () => {
    if (rec.match) T.begin(rec.match);
    else if (me === 0 && !rec.hs) {
      rec.share = hex(16); rec.hs = await seedOf(rec.share);
      T.outbox(toText(writer().u8(1).str(rec.code).str(rec.f).u8(rec.st).str(rec.nm).hex(rec.hs).bytes));
    } else if (me === 1 && invite) {
      rec.hs = invite.hs; rec.st = invite.stage; rec.peer = { nm: invite.name, f: invite.fighter }; rec.gs = hex(16); rec.n = 1; rec.used = '';
      T.outbox(toText(writer().u8(2).str(rec.code).str(rec.f).str(rec.nm).hex(rec.gs).hex(await rules(invite.fighter, rec.f)).bytes));
    }
    T.outbox(rec.outbox); await finish(true);
  });
  return T.session;
}
