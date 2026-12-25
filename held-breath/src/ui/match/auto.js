// Moves that aim themselves. Picking a move is a complete choice: its settings are worked out from where both stand and
// from what the player thinks is coming. At most one setting per move is a decision (left or right, press or draw) and
// stays in view; the rest waits behind Adjust.
import * as S from '../../sim/index.js';
import { forecast, isGuard } from './forecast.js';

const grabs = (m) => !!(m.ai && m.ai.role === 'grab');
/** the one setting of a move that says what the move is for, or null */
export function keyParam(m) {
  if (!m || !m.params.length) return null;
  if (m.cat === 'move' || m.id === 'roll') { const q = m.params.find((k) => k.type === 'choice' || k.type === 'toggle') || m.params.find((k) => k.type === 'aim' || k.spot) || m.params[0]; return q; }
  if (m.cat === 'super') return m.params.find((q) => q.type === 'choice') || null; // a super is loud enough as it comes
  return m.params.find((q) => (q.type === 'choice' || q.type === 'toggle') && !/height/i.test(q.name || '')) || null;
}
const clampTo = (q, v) => Math.round(S.clamp(v, q.min ?? -180, q.max ?? 180));
/** a movement setting as two or three plain answers: [[label, value]] */
export function presets(s, i, m, q) {
  const f = s.f[i], o = s.f[1 - i], gap = Math.abs(o.x - f.x);
  if (q.type === 'slider' && (m.id === 'step' || m.id === 'roll') && q.min < 0) {
    const near = m.id === 'roll' ? q.max : clampTo(q, Math.max(40, gap - 46));
    return [[m.id === 'roll' ? 'Past them' : 'Closer', near], ['Back off', clampTo(q, m.id === 'roll' ? q.min : -Math.min(120, q.max))]];
  }
  if (m.id === 'leap' && q.type === 'aim') return [['Over them', clampTo(q, gap < 120 ? 72 : 58)], ['Straight up', 90], ['Away', clampTo(q, 122)]].filter(([, v]) => v >= (q.min ?? -180) && v <= (q.max ?? 180));
  if (m.cat === 'move' && q.type === 'aim') return [['Forward', clampTo(q, 12)], ['Up and over', clampTo(q, 55)], ['Back', clampTo(q, 160)]].filter(([, v], k, l) => l.findIndex((e) => e[1] === v) === k);
  if (m.id === 'wait') return [['A moment', clampTo(q, 8)], ['Longer', clampTo(q, 20)]];
  return null;
}

/**
 * Works out the settings that are not the player's decision. A generator, one simulation per step, so that the caller can
 * spread it over frames. Returns the settings to use, or null when there is nothing to improve on.
 */
export function* tune(state, me, act, foeAct) {
  const m = S.moveDef(state.f[me], act.m), o = 1 - me, key = keyParam(m), first = S.defaults(state, me, act.m);
  if (!m.params.length || isGuard(m) || m.cat === 'sys' || m.cat === 'move' || grabs(m) && !m.params.some((q) => q.spot)) return null;
  const own = key ? { [key.id]: act.p[key.id] } : {}, base = { ...first, ...own }, acts = []; acts[1 - me] = foeAct;
  const score = (p) => {
    acts[me] = { ...act, p }; const fc = forecast(state, acts, { tail: 40, keep: false }); let v = 0;
    for (const k of fc.marks) { const w = k.late ? 0.8 : 1, side = k.i === o ? 1 : -0.9; if (k.e === 'hit' || k.e === 'slam') v += side * w * Math.max(8, k.dmg); else if (k.e === 'block') v += side * 4; else if (k.e === 'crush') v += side * 40; }
    const a = state.f[o].fx, b = fc.openState.f[o].fx; for (const [n, g] of [['wet', 9], ['frozen', 30], ['root', 22], ['burn', 10]]) if (b[n] > 0 && !(a[n] > 0)) v += g;
    return v;
  };
  // where they will be, if they do what we think: one quiet run
  const path = [], q0 = S.clone(state); acts[me] = { ...act, p: base }; S.commit(q0, acts); for (let n = 0; n < 60; n++) { path.push([q0.f[me].x, q0.f[me].y, q0.f[o].x, q0.f[o].y]); if (q0.over) break; S.step(q0); }
  yield;
  const at = (n) => path[Math.min(n, path.length - 1)], times = [m.startup, m.startup + 5, m.startup + 14, m.startup + 26];
  let best = base, top = score(base); yield;
  for (const q of m.params) {
    if (q === key) continue; const tries = new Set();
    if (q.type === 'aim' && !grabs(m)) for (const n of times) { const [x, y, ox, oy] = at(n), face = S.sign(ox - x) || state.f[me].face; for (const lift of n === times[0] ? [50, 18, 78] : [50]) tries.add(clampTo(q, (Math.atan2(-(oy - lift - (y - 50)), (ox - x) * face) * 180) / Math.PI)); }
    else if (q.type === 'slider' && q.spot) for (const n of times) { const [x, , ox] = at(n); tries.add(clampTo(q, Math.abs(ox - at(0)[0]) || Math.abs(ox - x))); }
    else if ((q.type === 'toggle' || q.type === 'choice') && /height/i.test(q.name || '')) for (let n = 0; n < (q.opts || [0, 1]).length; n++) tries.add(n);
    for (const v of tries) { if (v === best[q.id]) continue; const p = { ...best, [q.id]: v }, k = score(p); if (k > top + 5) { top = k; best = p; } yield; }
  }
  return best;
}
