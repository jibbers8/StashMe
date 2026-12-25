// The forecast: run the real simulation on a copy of the state, with your choice and the reply you expect.
import * as S from '../../sim/index.js';

export const MAX = 90, TAIL = 40;

/** what a fighter is doing right now, in the vocabulary of the timeline */
export function phaseOf(s, f) {
  if (f.st === 'idle') return 'free';
  if (f.q && f.st === 'move' && S.waitOf(f) > 0) return 'queue'; // the next choice is made and waits for the body
  if (f.st === 'hit') return 'hit';
  if (f.st === 'block') return 'block';
  if (f.st === 'down' || f.st === 'held') return 'down';
  const m = S.moveOf(f); if (!m) return 'free';
  if (S.ready(f)) return 'free';
  if (m.id === 'wait') return 'wait';
  if (m.cat === 'move') return 'moving';
  if (m.cat === 'sys') return 'recovery';
  if (f.t < m.startup) return 'startup';
  if (f.t < m.startup + m.active) return m.cat === 'guard' ? 'guard' : 'active';
  return 'recovery';
}
const CONTACT = { hit: 1, block: 1, perfect: 1, armor: 1, slam: 1, tech: 1, crush: 1, rupture: 1, ko: 1 };

/**
 * frames[n] is the world after n moving ticks. Hit-stop is dropped: it is drama, not time anyone can use, and without it
 * a move's own numbers can be read off the timeline. `keep: false` leaves the pictures out, which is much cheaper.
 * starts[i] is the tick at which fighter i's choice begins, or null if something stops it first.
 */
export function forecast(state, acts, { max = MAX, tail = TAIL, keep = true } = {}) {
  const s = S.clone(state), used = S.commit(s, acts);
  const frames = keep ? [S.clone(s)] : [], marks = [], rows = [[phaseOf(s, s.f[0])], [phaseOf(s, s.f[1])]], starts = [null, null];
  let n = 0, open = -1, openState = null, guard = 0;
  const take = (evs, t, pre) => { for (const e of evs) { if (e.e === 'move' && open < 0 && starts[e.i] === null && e.m === used[e.i].m) starts[e.i] = t; if (CONTACT[e.e]) marks.push({ t, e: e.e, i: e.i, by: e.by, dmg: e.dmg || 0, shaky: e.shaky, ft: pre ? pre[e.i] + 1 : 0, late: open >= 0 }); } };
  take(s.ev, 0);
  while (guard++ < 500 && n < (open < 0 ? max : Math.min(max, open + tail))) {
    const frozen = s.stop > 0, pre = [s.f[0].t, s.f[1].t];
    S.step(s);
    if (!frozen) n++;
    take(s.ev, n, pre);
    if (keep && !frozen) { frames.push(S.clone(s)); for (const i of [0, 1]) rows[i].push(phaseOf(s, s.f[i])); }
    if (open < 0 && (S.isOpen(s) || s.over)) { open = n; openState = S.clone(s); if (s.over) break; }
  }
  if (open < 0) { open = n; openState = S.clone(s); }
  const lost = [0, 1].map((i) => state.f[i].hp - openState.f[i].hp);
  return { used, frames, marks, rows, starts, open, openState, lost, over: openState.over, wait: openState.f.map(waits), mode: openState.f.map((f) => S.modeOf(openState, f)), veiled: [veiled(state, 0), veiled(state, 1)] };
}
/** ticks until a fighter can begin something new, as far as can be known */
const waits = (f) => { const w = S.waitOf(f); return Math.max(0, Math.round(Number.isFinite(w) ? w : S.freeIn(f))); };

/** ticks you can start before the opponent (negative: they start first, 0: together) */
export const lead = (fc, me) => fc.wait[1 - me] - fc.wait[me];

/** is this fighter standing in something that hides forecasts? */
export function veiled(s, i) {
  const [x, y, w, hh] = S.hurtbox(s.f[i]);
  return s.o.some((o) => { const D = S.OBJECTS[o.k]; return !o.dead && D && (typeof D.veil === 'function' ? D.veil(o) : D.veil) && S.overlap(x, y, w, hh, o.x, o.y, o.w, o.h); });
}
export const isGuard = (m) => m && m.cat === 'guard' && !!m.guard && m.params.some((q) => q.timing);

/** set a guard's Read (and height) to the moment the guessed move would land; returns null when it never does */
export function matchGuard(state, me, act, foeAct) { const g = seek(state, me, act, foeAct); let q; do q = g.next(); while (!q.done); return q.value; }
/** the same, one simulation at a time */
function* seek(state, me, act, foeAct) {
  const m = S.moveDef(state.f[me], act.m), rq = m.params.find((q) => q.timing), hq = m.params.find((q) => q.type === 'toggle' && /height/i.test(q.name || ''));
  const p = { ...act.p };
  const tryIt = () => { const acts = []; acts[me] = { ...act, p }; acts[1 - me] = foeAct; const fc = forecast(state, acts, { tail: 26, keep: false }); return fc.marks.find((k) => k.i === me && (k.e === 'block' || k.e === 'perfect' || k.e === 'hit')); };
  p[rq.id] = rq.max; // read late first, so nothing but the raw contact tick decides
  let c = tryIt(); if (!c) { yield; p[rq.id] = rq.min; c = tryIt(); }
  if (!c) return null;
  if (hq && c.shaky) { yield; p[hq.id] = 1 - (p[hq.id] || 0); c = tryIt() || c; }
  if (c.ft < rq.min || c.ft > rq.max) return null;
  p[rq.id] = c.ft;
  return p;
}

// ───────────────────────── guessing the other player ─────────────────────────
const inRange = (m, gap) => { const r = m.ai && m.ai.range; return r ? gap >= r[0] - 10 && gap <= r[1] + 25 : null; };
/** plausible choices for player `o`, best guess first: [{act, why}] */
export function guesses(state, o, hist = {}) {
  const f = state.f[o], v = state.f[1 - o], mode = S.modeOf(state, f);
  const mk = (id, why) => ({ act: { m: id, p: S.defaults(state, o, id), dx: 0, dy: 0, fe: 0 }, why });
  if (mode !== 'free') {
    const out = [mk('keep', mode === 'stun' ? 'takes it' : 'carries on')];
    for (const id of ['brace', 'rupture', 'exhale']) if (!S.why(state, o, id)) out.push(mk(id, 'can afford it'));
    return out;
  }
  const gap = Math.abs(f.x - v.x), can = S.allMoves(f).filter((m) => !m.hidden && !S.why(state, o, m.id));
  const score = (m) => {
    const role = (m.ai && m.ai.role) || (m.cat === 'strike' ? 'poke' : 'setup'), r = inRange(m, gap);
    let k = { poke: 6, launch: 4, grab: 4, heavy: 3, zone: 4.5, setup: 1.5, super: 0.5 }[role] ?? 0;
    if (role === 'grab' && gap > 70) k = 0;
    k *= r === null ? (gap < 90 || m.cat !== 'strike' ? 0.7 : 0.1) : r ? 1 : 0.1;
    if (role === 'move') k = gap > 200 && m.id !== 'wait' ? 3 : 0.3;
    if (role === 'guard') k = gap < 120 ? 1.2 : 0.2;
    if (S.modeOf(state, v) === 'stun' && (role === 'poke' || role === 'launch')) k += 2; // they are mid-combo
    return k - m.startup * 0.04 + Math.min(4, (hist.count && hist.count[m.id]) || 0) * 0.8;
  };
  const ranked = can.map((m) => [score(m), m]).sort((a, b) => b[0] - a[0]);
  const out = [], add = (id, why) => { if (id && !out.some((q) => q.act.m === id) && can.some((m) => m.id === id)) out.push(mk(id, why)); };
  if (ranked[0]) add(ranked[0][1].id, 'most likely from here');
  add(hist.last, 'what they did last');
  if (ranked[1]) add(ranked[1][1].id, 'also likely');
  add('wait', 'does nothing'); add('guard', 'expects a strike');
  for (const id of ['rupture', 'brace']) if (!S.why(state, o, id)) out.splice(Math.min(2, out.length), 0, mk(id, 'can afford it')); // free, but still being hit
  return out;
}

// ───────────────────────── suggestions ─────────────────────────
/**
 * Up to three moves for somebody who does not know where to start: [{id, why}]. Every reason is something the simulation
 * just showed against the reply we expect. A generator, so that the caller can spread the work over frames.
 * It is a hand on the shoulder, not a solution: which of the good attacks it names changes from turn to turn.
 */
export function* suggest(state, me, replies) {
  const o = 1 - me, f = state.f[me], v = state.f[o], gap = Math.abs(f.x - v.x), act = (i, id) => ({ m: id, p: S.defaults(state, i, id), dx: 0, dy: 0, fe: 0 });
  const run = (a, b) => { const acts = []; acts[me] = a; acts[o] = b; return forecast(state, acts, { tail: 16, keep: false }); };
  const first = replies[0].act, idle = run(act(me, 'wait'), first), hurts = (r) => r.marks.some((k) => k.i === me && (k.e === 'hit' || k.e === 'crush')), blow = (r) => r.marks.find((k) => k.i === o && (k.e === 'hit' || k.e === 'crush')); yield;
  const danger = hurts(idle), had = blow(idle), rows = []; // `had`: something already on its way hits them whatever we do
  for (const m of S.allMoves(f)) {
    if (m.hidden || m.cat === 'super' || m.cat === 'sys' || m.id === 'wait' || S.why(state, me, m.id)) continue;
    const a = act(me, m.id); if (isGuard(m) && danger) { const p = yield* seek(state, me, a, first); if (p) Object.assign(a.p, p); yield; }
    const r = run(a, first), b = blow(r), hit = b && m.cat !== 'guard' && m.cat !== 'move' && (!had || b.t !== had.t || b.dmg !== had.dmg) ? b : null; yield;
    rows.push({ id: m.id, m, a, r, hurt: hurts(r), hit, dmg: hit ? Math.max(hit.dmg, r.lost[o]) : 0, gap: Math.abs(r.openState.f[0].x - r.openState.f[1].x) });
  }
  const out = [], add = (q, why) => { if (q && !out.some((k) => k.id === q.id)) out.push({ id: q.id, why }); };
  // attacks that land and cost nothing; one of the best three, but not always the best one
  const good = rows.filter((q) => q.hit && !q.hurt).sort((a, b) => b.dmg - b.m.startup * 2 - (a.dmg - a.m.startup * 2)), best = good.length ? good[(state.turn * 5 + me) % Math.min(3, good.length)] : null;
  const early = (q) => (S.modeOf(state, v) !== 'free' || S.waitOf(v) - S.waitOf(f) >= 5) && (q.r.starts[o] === null || q.hit.t <= q.r.starts[o]);
  let safe = null;
  for (const q of rows.filter((k) => k.m.guard && !k.hurt)) { if (safe) break; let ok = true; for (const r of replies.slice(1, 4)) { if (hurts(run(q.a, r.act))) ok = false; yield; } if (ok) safe = q; }
  const flee = danger ? rows.filter((q) => q.m.cat === 'move' && !q.hurt).sort((a, b) => b.gap - a.gap)[0] : null;
  if (!S.why(state, me, 'rupture')) { const r = run(act(me, 'rupture'), first); yield; if (!hurts(r)) add({ id: 'rupture' }, 'Escapes'); }
  if (danger) { add(safe, 'Safe'); add(flee, 'Escapes'); }
  if (best) add(best, early(best) ? 'Punishes' : 'Reaches');
  if (out.length < 3 && gap < 150 && S.modeOf(state, v) === 'free' && !S.why(state, o, 'guard')) {
    for (const q of rows.filter((k) => k.m.ai && k.m.ai.role === 'grab' && !k.hurt)) { const r = run(q.a, act(o, 'guard')); yield; if (r.lost[o] > 0) { add(q, 'Beats guard'); break; } }
  }
  if (gap > (good.length ? 200 : 120)) add(rows.filter((q) => q.m.cat === 'move' && !q.hurt && q.gap < gap - 30).sort((a, b) => a.m.total - b.m.total)[0], 'Gets closer');
  if (out.length < 3 && gap < 260) add(safe, 'Safe');
  if (out.length < 3) add(good.find((q) => q !== best && q.m.cat !== (best && best.m.cat)) || good.find((q) => q !== best), 'Reaches');
  return out.slice(0, 3);
}
