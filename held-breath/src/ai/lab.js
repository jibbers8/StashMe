// Practice room. Before its first fight the AI tries every move of a fighter on a still target at a few distances and
// heights and writes down when it connects and for how much. That measured table replaces per-fighter knowledge.
import { createMatch, commit, step, why, allMoves, isOpen } from '../sim/index.js';
import { copy, makeRng } from './util.js';
import { context, settings, roleOf, isAttack } from './options.js';

const DIST = [45, 80, 125, 180, 260, 370, 500], HIGH = [0, 80, 170], SPAN = 80;
const near = (list, v) => { let b = 0; for (let k = 1; k < list.length; k++) if (Math.abs(list[k] - v) < Math.abs(list[b] - v)) b = k; return b; };
const LABS = {};

function scene(kind, d, h) {
  const s = createMatch({ a: kind, b: kind, seed: 5 }), [f, o] = s.f;
  f.x = -d / 2; o.x = d / 2; f.spirit = 300; f.breath = 3;
  if (h) { o.y = -h; o.vy = -3; o.ground = 0; o.st = 'hit'; o.stun = 70; o.tumble = 1; }
  return s;
}
/** a generator so the page can spread the work; returns the finished table */
export function* buildLab(kind) {
  if (LABS[kind]) return LABS[kind];
  const rows = {}, met = {}, lone = {}, makes = {}, rng = makeRng(11);
  for (let hi = 0; hi < HIGH.length; hi++) for (let di = 0; di < DIST.length; di++) {
    const base = scene(kind, DIST[di], HIGH[hi]);
    for (const m of allMoves(base.f[0])) {
      if (m.hidden || m.id === 'wait') continue;
      if (why(base, 0, m.id)) { if (!hi && !di) lone[m.id] = why(base, 0, m.id); continue; }
      const role = roleOf(m); if (!isAttack(role) && (hi || di % 3)) continue;
      const c = context(base, 0), sets = settings(base, 0, m, c, hi ? 2 : 3, rng); let best = null;
      for (let k = 0; k < sets.length; k++) {
        let r = null; try { r = trial(base, m.id, sets[k]); } catch { r = null; }
        yield; if (!r) continue;
        for (const q of r.kinds) makes[q] = 1; for (const q of r.floor) makes['floor' + q] = 1;
        if (r.t && (!best || r.dmg - r.t * 1.5 > best.dmg - best.t * 1.5)) best = { t: r.t, dmg: r.dmg, k, end: r.end };
      }
      if (best) { met[m.id] = 1; (rows[m.id] ??= {})[hi * 10 + di] = best; }
    }
  }
  const strength = DIST.map((d, di) => { // how good is standing at this distance: the best cheap threat from here, quick ones first
    let v = 0; const base = scene(kind, d, 0);
    for (const m of allMoves(base.f[0])) { const r = rows[m.id]?.[di]; if (r && !m.cost?.spirit) v = Math.max(v, Math.min(r.dmg, 130) * Math.max(0.12, 1.25 - r.t / 26)); } return v;
  });
  const top = Math.max(...strength); let ideal = DIST[0]; DIST.forEach((d, k) => { if (strength[k] >= top * 0.6) ideal = d; });
  return (LABS[kind] = {
    kind, makes, ideal: Math.min(300, Math.max(110, ideal)),
    reach: (id, d, dy) => rows[id]?.[near(HIGH, -dy) * 10 + near(DIST, d)] || null,
    seen: (id) => !!met[id],
    needs: (id) => { const w = lone[id]; return !!w && !/ground|air|spirit|breath|busy/i.test(w); },
    strength(d) { let k = 0; while (k < DIST.length - 2 && d > DIST[k + 1]) k++; const q = Math.max(0, Math.min(1, (d - DIST[k]) / (DIST[k + 1] - DIST[k]))); return strength[k] * (1 - q) + strength[k + 1] * q; },
    /** best damage obtainable inside a window of ticks at this distance and height */
    punish(ids, d, dy, win) { const c = near(HIGH, -dy) * 10 + near(DIST, d); let v = 0; for (const id of ids) { const r = rows[id]?.[c]; if (r && r.t <= win && r.dmg > v) v = r.dmg; } return v; },
    rows,
  });
}
function trial(base, id, p) {
  const s = copy(base), o = s.f[1], hp = o.hp; commit(s, [{ m: id, p }, { m: 'wait', p: { n: 30 } }]);
  let t = 0, n = 0, hold = 0; const kinds = {}, floor = {};
  while (n < SPAN) {
    step(s); n++; if (s.stop > 0) hold++;
    for (const q of s.o) if (q.own === 0) kinds[q.k] = 1;
    if (!t && o.hp < hp - 1) t = n - hold + (s.stop > 0 ? 1 : 0);
    if (t && isOpen(s)) break; if (!t && s.f[0].st !== 'move' && !s.o.length) break;
  }
  for (let c = 0; c < s.fl.length; c += 2) if (s.fl[c]) floor[s.fl[c]] = 1;
  return { t, dmg: hp - o.hp, end: n, kinds: Object.keys(kinds), floor: Object.keys(floor) };
}
export function labFor(kind) { if (LABS[kind]) return LABS[kind]; const g = buildLab(kind); let r = g.next(); while (!r.done) r = g.next(); return r.value; }
export const labIfReady = (kind) => LABS[kind] || null;
export const dropLabs = () => { for (const k in LABS) delete LABS[k]; };
