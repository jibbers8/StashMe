// What could a fighter do right now? Turns every legal move into a handful of concrete, sensible actions.
// Works from move metadata only, so a new fighter needs no changes here.
import { why, modeOf, waitOf, allMoves, moveDef, moveOf, defaults, canFeint, atan2d, C, floorAt, FL } from '../sim/index.js';
import { lim } from './util.js';

const HALF = C.HALF;
export const roleOf = (m) => m.ai?.role || (m.cat === 'guard' ? 'guard' : m.cat === 'super' ? 'super' : m.cat === 'move' ? 'move' : m.startup >= 14 ? 'heavy' : m.cat === 'element' ? 'zone' : 'poke');
export const isAttack = (r) => r === 'poke' || r === 'zone' || r === 'launch' || r === 'heavy' || r === 'grab' || r === 'super' || r === 'reversal';

/** where a fighter will be in t ticks if it just keeps drifting */
export function drift(f, t) {
  let x = f.x, y = f.y, vx = f.vx, vy = f.vy;
  if (f.ground) { x += vx * Math.min(t, 6) * 0.7; return [lim(x, -HALF, HALF), y]; }
  for (let k = 0; k < t; k++) { vy = Math.min(17, vy + 0.6); x += vx; y += vy; if (y >= 0) { y = 0; break; } }
  return [lim(x, -HALF, HALF), y];
}
/** ticks until an airborne body reaches the floor */
export function fallTime(f) { let y = f.y, vy = f.vy, n = 0; while (y < 0 && n < 120) { vy = Math.min(17, vy + C.GRAV * (f.st === 'hit' ? 0.86 : 1)); y += vy; n++; } return n; }

/** facts about the moment, shared by all candidate builders */
export function context(s, i, hitTimes) {
  const f = s.f[i], o = s.f[1 - i], dir = o.x >= f.x ? 1 : -1, w = waitOf(f);
  return {
    f, o, dir, wait: w < 99 ? w : 0, /* ticks before our next move can begin */ dx: Math.abs(o.x - f.x), dy: o.y - f.y, times: hitTimes && hitTimes.length ? hitTimes : null,
    room: HALF - f.x * -dir, // floor behind us
    ahead: HALF - o.x * dir, // floor behind them
  };
}
const elev = (dx, dy) => { let a = atan2d(-dy, dx); if (a > 180) a -= 360; return a; };

/** candidate values for one parameter, best guess first */
function values(q, m, c, s, i, dflt) {
  const role = roleOf(m), t = (m.startup || 0) + c.wait, d = dflt[q.id], out = [];
  if (q.type === 'aim') {
    const lo = q.min ?? -180, hi = q.max ?? 180, add = (a, r) => { a = Math.round(a); if (a < lo && a + 360 <= hi) a += 360; out.push([lim(a, lo, hi), q.pow ? lim(Math.round(r ?? q.powDef ?? 70), q.powMin ?? 0, 100) : undefined]); };
    if (role === 'grab') { const near = c.ahead < c.room; add(near ? 18 : 162); add(d); add(88); add(near ? 162 : 18); add(45); } else if (m.cat === 'move') {
      const air = !c.f.ground;
      if (c.dx > 150) { add(50, 90); add(75, 60); add(115, 70); } else { add(70, 45); add(125, 80); add(90, 70); add(40, 100); }
      if (air) { add(elev(c.dx, c.dy), 80); add(-60, 80); add(180, 70); }
      add(d);
    } else {
      const lead = drift(c.o, t + Math.min(14, c.dx / 14)), a0 = elev(c.dx, c.o.y - 50 - (c.f.y - 60)), a1 = elev(Math.abs(lead[0] - c.f.x), lead[1] - 50 - (c.f.y - 60));
      add(a1); if (Math.abs(a0 - a1) > 5) add(a0);
      if (Math.abs(d - a1) > 6) add(d);
      if (q.arc || q.pow) { const r = lim((c.dx / 420) * 100, 25, 100); add(45, r); add(30, r + 15); add(a1, 100); add(65, r); add(a1, 40); } else { add(a1 + 18); add(a1 - 14); }
      add(elev(c.dx, c.o.y - 8 - (c.f.y - 60)));
    }
  } else if (q.type === 'pad') {
    const g = c.dir; out.push(q.def || [0, 0], [100 * g, 0], [-100 * g, 0], [0, -100], [70 * g, -70], [0, 100]);
  } else if (q.type === 'toggle') out.push(d ? 1 : 0, d ? 0 : 1);
  else if (q.type === 'choice') { out.push(d); for (let k = 0; k < q.opts.length; k++) if (k !== d) out.push(k); } else {
    const add = (v) => out.push(lim(Math.round(v), q.min, q.max));
    if (q.timing) { if (c.times) for (const v of c.times) add(v); add(d); if (m.cat !== 'guard') { add(q.min); add(q.max); } } else if (q.spot) {
      if (m.cat === 'move') { if (c.dx > 90) { add(c.dx - 52); add(-110); add(c.dx - 100); add(60); } else { add(-100); add(50); add(q.min); } add(q.max); } else if (m.cat === 'guard') { add(c.dx + 48); add(-120); add(60); } else {
        const lead = Math.abs(drift(c.o, t + 4)[0] - c.f.x); add(lead); add(c.dx); add(c.dx - 45); add(d); add(c.dx + 50); add(c.dx * 0.5); add(q.min);
      }
    } else { add(d); add(q.max); add(q.min); add((q.min + q.max) / 2); }
  }
  const seen = {}; return out.filter((v) => { const k = String(v); if (seen[k]) return false; seen[k] = 1; return true; });
}
const put = (p, q, v) => { if (q.type === 'aim') { p[q.id] = v[0]; if (q.pow) p[q.id + 'r'] = v[1]; } else if (q.type === 'pad') { p[q.id + 'x'] = v[0]; p[q.id + 'y'] = v[1]; } else p[q.id] = v; };

/** up to n parameter sets for a move: the best guess, then one change at a time */
export function settings(s, i, m, c, n, rng) {
  const d = defaults(s, i, m.id); if (!m.params.length) return [d];
  const lists = m.params.map((q) => values(q, m, c, s, i, d)), base = { ...d }; m.params.forEach((q, k) => put(base, q, lists[k][0]));
  const out = [base]; let depth = 1, more = true;
  while (out.length < n && more) {
    more = false;
    for (let k = 0; k < lists.length && out.length < n; k++) if (lists[k][depth] !== undefined) { more = true; const p = { ...base }; put(p, m.params[k], lists[k][depth]); out.push(p); }
    depth++;
  }
  if (rng && out.length >= 3 && m.params.length > 1) { // a free mix of the listed values finds pairings the one-at-a-time sweep misses
    const p = { ...base }; m.params.forEach((q, k) => put(p, q, lists[k][Math.floor(rng() * lists[k].length)])); out.push(p);
  }
  return out;
}

/** default Sway while acting: drift away from the foe, unless that is into a wall */
export function sway(c) { const back = c.room > 120 ? -c.dir : c.dir * 0.3; return { dx: Math.round(back * 80), dy: c.f.ground ? 0 : 60 }; }

/**
 * Every action worth a thought for fighter i.
 * lab: the measured reach table; rich: parameter sets per move; keepAll: skip range pruning
 */
export function options(s, i, { lab, rich = 3, rng, times, feints = 0 } = {}) {
  const f = s.f[i], mode = modeOf(s, f), c = context(s, i, times), sw = sway(c), out = [];
  const act = (m, p, x) => ({ m, p, dx: sw.dx, dy: sw.dy, fe: 0, ...x });
  if (mode === 'busy') return [{ a: act('keep', {}), prior: 1, role: 'wait' }];
  if (mode === 'stun') {
    const g = c.dir, dirs = rich > 3 ? [[-100 * g, 0], [100 * g, 0], [0, -100], [0, 100], [-70 * g, -70], [-70 * g, 70]] : [[-100 * g, 0], [100 * g, 0], [0, 100]];
    dirs.forEach((d, k) => out.push({ a: act('keep', {}, { dx: d[0], dy: d[1] }), prior: 1 - k * 0.12, role: 'sway' }));
    if (!why(s, i, 'brace')) out.push({ a: act('brace', {}), prior: 0.85, role: 'brace' });
    if (!why(s, i, 'rupture')) out.push({ a: act('rupture', {}), prior: 0.55 + Math.min(0.8, f.comboDmg / 260), role: 'rupture' });
    return out;
  }
  if (mode === 'late' || mode === 'feint') out.push({ a: act('keep', {}), prior: 1.1, role: 'wait' });
  if (mode === 'late') { if (!why(s, i, 'exhale')) out.push({ a: act('exhale', {}), prior: 0.7, role: 'wait' }); return out; }
  // someone who chooses while still held (`wait` > 0) begins late: they act blind, and can also break out, clench up or drift
  const open = lockOf(s, 1 - i) - c.wait, hot = threatened(s, i, c), held = c.wait > 0 && (f.st === 'hit' || f.st === 'block');
  if (held) {
    if (!why(s, i, 'brace')) out.push({ a: act('brace', {}, { dx: 0, dy: 0 }), prior: 0.45, role: 'brace' });
    if (!why(s, i, 'rupture')) out.push({ a: act('rupture', {}), prior: (f.st === 'hit' ? 0.5 : 0.2) + Math.min(0.8, f.comboDmg / 200), role: 'rupture' });
  }
  for (const m of allMoves(f)) {
    if (m.hidden || why(s, i, m.id)) continue;
    const role = roleOf(m), prior = priorOf(s, i, m, role, c, lab, open, hot);
    const n = role === 'wait' ? Math.min(2, rich) : rich, sets = settings(s, i, m, c, n, rng);
    sets.forEach((p, k) => out.push({ a: act(m.id, p), prior: prior - k * 0.07, role, move: m }));
    if (feints && isAttack(role) && role !== 'super' && f.breath > (m.cost?.breath || 0) && canFeint(m) && rng() < feints) out.push({ a: act(m.id, sets[0], { fe: 1 }), prior: prior - 0.1, role, move: m });
  }
  if (held && f.st === 'hit') { // the same best plans with another Sway: into them, or down to the floor
    const g = c.dir, other = [[100 * g, 0], [0, 100], [-100 * g, 0]].filter((d) => d[0] !== sw.dx).slice(0, rich > 3 ? 3 : 1);
    const top = out.filter((q) => q.move).sort((a, b) => b.prior - a.prior).slice(0, rich > 3 ? 3 : 2); for (const q of top) other.forEach((d, k) => out.push({ ...q, a: { ...q.a, dx: d[0], dy: d[1] }, prior: q.prior - 0.12 - k * 0.05 }));
  }
  return out;
}
/** ticks fighter i stays unable to answer, seen from a turn its opponent opened */
export function lockOf(s, i) {
  const f = s.f[i], w = waitOf(f);
  if (w < 99) return w;
  if (f.st === 'move') { const m = moveOf(f), it = typeof m.intr === 'function' ? m.intr(f) : m.intr ?? (m.cat === 'super' ? f.iasa : Math.min(f.iasa, m.startup + m.active + Math.ceil(m.recovery * 0.5))); return Math.max(0, Math.min(it, f.iasa) - f.t); }
  if (f.st === 'hit') return f.ground || !(f.tumble || f.kd) ? f.stun : fallTime(f);
  if (f.st === 'block') return f.stun; if (f.st === 'down') return Math.max(0, 16 - f.t); return 20;
}
/** 0..1: how likely is it that something is about to hit fighter i */
function threatened(s, i, c) {
  const o = c.o, m = moveOf(o); let v = c.dx < 110 ? 0.45 : c.dx < 200 ? 0.2 : 0;
  if (m && o.st === 'move' && isAttack(roleOf(m)) && o.t < m.startup + m.active) v += 0.5;
  for (const q of s.o) if (!q.dead && q.own !== i && (q.vx || q.vy) && Math.abs(q.x - c.f.x) < 320 && (c.f.x - q.x) * q.vx > 0) v += 0.35;
  if (c.wait > 2 && c.dx < 260) v += Math.min(0.35, c.wait * 0.03); // they move first
  return Math.min(1, v);
}
/** rough worth of a move before any simulation: is it in range, is it quick enough, does the moment call for it */
export function priorOf(s, i, m, role, c, lab, open, hot) {
  const f = c.f, R = m.ai?.range, d = c.dx; let v = 0.4;
  if (isAttack(role)) {
    const row = lab && lab.reach(m.id, d, c.dy);
    if (row) { v = 0.55 + Math.min(0.6, row.dmg / 150) - Math.max(0, row.t + c.wait - 10) * 0.012; if (open > 3) v += row.t <= open ? 0.7 : -0.25; } else v = lab && lab.seen(m.id) ? 0.12 : 0.5; // unseen in the lab: it needs a set-up we now have
    if (R) v += d >= R[0] - 15 && d <= R[1] + 15 ? 0.25 : -Math.min(0.5, (d < R[0] ? R[0] - d : d - R[1]) / 160);
    if (role === 'grab') { if (!c.o.ground || c.o.st === 'hit' || c.o.st === 'block' || d > 110) v -= 0.6; if (moveOf(c.o)?.guard) v += 0.6; }
    if (role === 'super') v += open > 3 ? 0.3 : 0;
    if (role === 'reversal') v += hot * 0.4 - 0.15;
    if (role === 'zone' && d > 220) v += 0.2;
  } else if (role === 'guard') v = 0.15 + hot * 0.85 - (open > 3 ? 0.5 : 0);
  else if (role === 'move') v = (d > 170 ? 0.75 : 0.42) - (open > 3 && d < 120 ? 0.3 : 0);
  else if (role === 'setup') { v = 0.35 + (d > 200 ? 0.35 : 0) + (open > 14 ? 0.3 : 0) - hot * 0.3; if (R) v += d >= R[0] && d <= R[1] ? 0.1 : -0.15; } else if (role === 'wait') v = 0.22;
  if (lab && lab.needs(m.id)) v += 0.35; // legal only because of something already on the stage: a pay-off
  if (f.fx.burn > 40 && role === 'move' && floorAt(s, f.x) === FL.FIRE) v += 0.2;
  return v;
}
export { moveDef };
