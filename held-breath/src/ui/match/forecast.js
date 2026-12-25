// The forecast: run the real simulation on a copy of the state, with your choice and the reply you expect.
import * as S from '../../sim/index.js';

export const MAX = 90, TAIL = 40;

/** what a fighter is doing right now, in the vocabulary of the timeline */
export function phaseOf(s, f) {
  if (f.st === 'idle') return 'free';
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
 * "hits at tick 6" in the move text is tick 6 on the timeline too.
 */
export function forecast(state, acts, { max = MAX, tail = TAIL } = {}) {
  const s = S.clone(state), used = S.commit(s, acts);
  const frames = [S.clone(s)], marks = [], rows = [[phaseOf(s, s.f[0])], [phaseOf(s, s.f[1])]];
  let n = 0, open = -1, openState = null, guard = 0;
  const take = (evs, t, pre) => { for (const e of evs) if (CONTACT[e.e]) marks.push({ t, e: e.e, i: e.i, by: e.by, dmg: e.dmg || 0, shaky: e.shaky, ft: pre ? pre[e.i] + 1 : 0, late: open >= 0 }); };
  take(s.ev, 0);
  while (guard++ < 500 && n < (open < 0 ? max : Math.min(max, open + tail))) {
    const frozen = s.stop > 0, pre = [s.f[0].t, s.f[1].t];
    S.step(s);
    if (!frozen) n++;
    take(s.ev, n, pre);
    if (!frozen) { frames.push(S.clone(s)); for (const i of [0, 1]) rows[i].push(phaseOf(s, s.f[i])); }
    if (open < 0 && (S.isOpen(s) || s.over)) { open = n; openState = S.clone(s); if (s.over) break; }
  }
  if (open < 0) { open = n; openState = S.clone(s); }
  const lost = [0, 1].map((i) => state.f[i].hp - openState.f[i].hp);
  return { used, frames, marks, rows, open, openState, lost, over: openState.over, free: openState.f.map((f) => S.freeIn(f)), mode: openState.f.map((f) => S.modeOf(openState, f)), veiled: [veiled(state, 0), veiled(state, 1)] };
}

/** ticks you act before the opponent (negative: they act first, 0: together) */
export function lead(fc, me) {
  const a = fc.mode[me], b = fc.mode[1 - me], o = 1 - me;
  if (a === 'free' && b === 'free') return 0;
  if (a === 'free') return Math.max(1, Math.round(fc.free[o]));
  if (b === 'free') return -Math.max(1, Math.round(fc.free[me]));
  return 0;
}

/** is this fighter standing in something that hides forecasts? */
export function veiled(s, i) {
  const [x, y, w, hh] = S.hurtbox(s.f[i]);
  return s.o.some((o) => { const D = S.OBJECTS[o.k]; return !o.dead && D && (typeof D.veil === 'function' ? D.veil(o) : D.veil) && S.overlap(x, y, w, hh, o.x, o.y, o.w, o.h); });
}
export const isGuard = (m) => m && m.cat === 'guard' && !!m.guard && m.params.some((q) => q.timing);

/** set a guard's Read (and height) to the moment the guessed move would land; returns null when it never does */
export function matchGuard(state, me, act, foeAct) {
  const m = S.moveDef(state.f[me], act.m), rq = m.params.find((q) => q.timing), hq = m.params.find((q) => q.type === 'toggle' && /height/i.test(q.name || ''));
  const p = { ...act.p };
  const tryIt = () => { const acts = []; acts[me] = { ...act, p }; acts[1 - me] = foeAct; const fc = forecast(state, acts, { tail: 26 }); return fc.marks.find((k) => k.i === me && (k.e === 'block' || k.e === 'perfect' || k.e === 'hit')); };
  p[rq.id] = rq.max; // read late first, so nothing but the raw contact tick decides
  let c = tryIt(); if (!c) { p[rq.id] = rq.min; c = tryIt(); }
  if (!c) return null;
  if (hq && c.shaky) { p[hq.id] = 1 - (p[hq.id] || 0); c = tryIt() || c; }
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
  return out;
}
