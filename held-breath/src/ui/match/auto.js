// Which settings of a move are in view, and how a move can aim itself. By hand, the player aims on the stage and the two
// settings that matter most stand beside the cards. With automatic aim (the first fight, or when somebody asks for it) the
// settings are worked out from where both stand and from what the player thinks is coming, and one decision stays in view.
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
/** the height that belongs to a place, so that both are one pull on the stage */
export const highOf = (m) => (m && m.params.some((q) => q.spot) && m.params.find((q) => q.type === 'slider' && !q.spot && /height/i.test(q.name || ''))) || null;
const onStage = (m, q) => q.type === 'aim' || !!q.spot || q === highOf(m);
/** aiming by hand: the settings that stand beside the cards, two at most, in the order of the move. What cannot be pulled on the stage comes first */
export function handParams(m) {
  const rank = (q) => (q.type === 'choice' || q.type === 'toggle' ? 0 : q.type === 'aim' ? 1 : q.spot ? 2 : onStage(m, q) ? 3 : 4);
  if (m.params.every((q) => rank(q) === 0)) return m.params; // three answers to give are the move itself
  const best = m.params.slice().sort((a, b) => rank(a) - rank(b)).slice(0, 2); return m.params.filter((q) => best.includes(q));
}
/** can the computer work out this move's aim when it is asked to? */
export const canAim = (m) => !!m && m.params.length > 0 && !isGuard(m) && m.cat !== 'sys' && m.cat !== 'move' && (!grabs(m) || m.params.some((q) => q.spot)) && m.params.some((q) => q !== keyParam(m) && (onStage(m, q) || /height/i.test(q.name || '')));
const clampTo = (q, v) => Math.round(S.clamp(v, q.min ?? -180, q.max ?? 180));
/** a movement setting as two or three plain answers: [[label, value]] */
export function presets(s, i, m, q) {
  const f = s.f[i], o = s.f[1 - i], gap = Math.abs(o.x - f.x);
  if (q.type === 'slider' && (m.id === 'step' || m.id === 'roll') && q.min < 0) {
    const near = m.id === 'roll' ? q.max : clampTo(q, Math.max(40, gap - 46));
    return [[m.id === 'roll' ? 'Past them' : 'Closer', near], ['Back off', clampTo(q, m.id === 'roll' ? q.min : -Math.min(120, q.max))]];
  }
  if (m.id === 'leap' && q.type === 'aim') return [['Over them', clampTo(q, gap < 120 ? 72 : 58)], ['Straight up', 90], ['Away', clampTo(q, 122)]].filter(([, v]) => v >= (q.min ?? -180) && v <= (q.max ?? 180));
  if (m.cat === 'move' && q.type === 'aim') return [['Forward', clampTo(q, 12)], ['Over', clampTo(q, 55)], ['Back', clampTo(q, 160)]].filter(([, v], k, l) => l.findIndex((e) => e[1] === v) === k);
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
