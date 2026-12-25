// Remembering a person: which moves they reach for in which kind of moment. Only past, already revealed turns go in.
import { modeOf, ready } from '../sim/index.js';

export const newMemory = () => ({ n: 0, seen: {}, last: [], mine: [], quiet: 0, hp: 0, turn: -1, fed: 0 });
const fill = (m) => { const d = newMemory(); for (const k in d) if (m[k] === undefined) m[k] = d[k]; return m; };

/** a coarse name for the situation player `who` is in */
export function momentOf(s, who) {
  const f = s.f[who], o = s.f[1 - who], d = Math.abs(f.x - o.x), mode = modeOf(s, f);
  if (mode !== 'free' && mode !== 'feint') return mode;
  return (d < 95 ? 'near' : d < 230 ? 'mid' : 'far') + (o.st === 'hit' || o.st === 'block' ? '+' : '') + (ready(f) ? '' : '-') + (f.ground ? '' : '^');
}
/** record what `who` just did. Call after both choices are revealed, with the state they were made in. */
export function observe(memory, before, acts, who) {
  const m = fill(memory), a = acts[who]; m.fed = 1; if (!a || !a.m) return; note(m, momentOf(before, who), a);
}
function note(m, where, a) {
  if (a.m === 'keep' && where === 'busy') return;
  const id = a.m === 'keep' && where === 'stun' ? 'keep:' + (a.dx > 40 ? 'r' : a.dx < -40 ? 'l' : '') + (a.dy > 40 ? 'd' : a.dy < -40 ? 'u' : '') : a.m;
  for (const w of [where, 'any']) { const t = (m.seen[w] ??= {}); for (const k in t) t[k] *= 0.96; t[id] = (t[id] || 0) + 1; }
  m.n++; m.last.push(id); if (m.last.length > 8) m.last.shift();
}
/** if nobody feeds us turns, learn from what is visible: the move the foe is still in the middle of */
export function glance(memory, s, i) {
  const m = fill(memory), hp = s.f[0].hp + s.f[1].hp; if (s.turn < m.turn) { m.turn = -1; m.quiet = 0; }
  if (s.turn !== m.turn) { m.quiet = Math.abs(hp - m.hp) > 3 ? 0 : m.quiet + 1; m.hp = hp; const o = s.f[1 - i]; if (!m.fed && o.st === 'move' && o.m && o.t < 40 && m.turn >= 0) note(m, momentOf({ ...s, f: s.f }, 1 - i) === 'busy' ? 'any' : 'any', { m: o.m, dx: 0, dy: 0 }); m.turn = s.turn; }
  return m;
}
/** chance of each listed action given their habits, plus how far to trust it (0..1) */
export function habit(memory, s, who, acts) {
  const w = acts.map(() => 0); if (!memory || !memory.n) return { p: w, trust: 0 };
  const here = memory.seen[momentOf(s, who)] || {}, any = memory.seen.any || {}; let nh = 0, na = 0; for (const k in here) nh += here[k]; for (const k in any) na += any[k];
  const same = {}; for (const a of acts) { const k = idOf(a); same[k] = (same[k] || 0) + 1; }
  let sum = 0, hit = 0;
  acts.forEach((a, k) => { const id = idOf(a), v = ((here[id] || 0) * 2 + ((any[id] || 0) * 3) / (na + 1)) / same[id]; w[k] = v; sum += v; if (here[id]) hit += here[id] / same[id]; });
  if (sum <= 0) return { p: w, trust: 0 };
  return { p: w.map((v) => v / sum), trust: Math.min(1, nh / (nh + 6)) * (nh ? Math.min(1, hit / nh + 0.2) : 0) };
}
const idOf = (a) => (a.m === 'keep' ? 'keep:' + (a.dx > 40 ? 'r' : a.dx < -40 ? 'l' : '') + (a.dy > 40 ? 'd' : a.dy < -40 ? 'u' : '') : a.m);
/** their favourite moves in this moment, most used first */
export function favourites(memory, s, who, n = 3) {
  const t = memory && memory.seen && memory.seen[momentOf(s, who)]; if (!t) return [];
  return Object.keys(t).filter((k) => t[k] > 0.8).sort((a, b) => t[b] - t[a]).slice(0, n);
}
