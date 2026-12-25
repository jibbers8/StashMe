// Both sides choose blind, so there is no single best move: we want a good mix. The search plays pairs of choices
// forward in copies of the public state, scores what follows, and solves the table of results as a small matrix game.
// It is a generator so the page can hand it a few milliseconds at a time; `out` always holds the best answer so far.
import { commit, run, ready, why, modeOf, waitOf, allMoves, moveDef } from '../sim/index.js';
import { copy, keyOf } from './util.js';
import { buildLab } from './lab.js';
import { options, settings, context, roleOf, isAttack, lockOf, sway } from './options.js';
import { worth } from './worth.js';
import { habit, favourites } from './model.js';

/**
 * sims: simulated turns per decision; rows/cols: size of the table; raw: how many ideas each side screens first;
 * rich: parameter settings per move; noise: misjudgement in health points; deep/wide: how far follow-ups are played out;
 * rounds: how often each side may add its best answer to the other's mix; habit: trust in what the person tends to do;
 * soft: looseness of the final pick; tell: fondness for big, readable moves
 */
export const LEVELS = [
  { sims: 36, rows: 6, cols: 2, raw: [9, 4], rich: 2, noise: 110, deep: 0, wide: 0, rounds: 0, habit: 0, feints: 0, soft: 60, greed: 1, tell: 26, style: 16, ms: 60 },
  { sims: 190, rows: 8, cols: 4, raw: [24, 12], rich: 3, noise: 34, deep: 0, wide: 0, rounds: 0, habit: 0.1, feints: 0.04, soft: 26, greed: 0.5, tell: 6, style: 12, ms: 160 },
  { sims: 900, rows: 11, cols: 6, raw: [48, 26], rich: 5, noise: 10, deep: 1, wide: 1, rounds: 1, habit: 0.3, feints: 0.12, soft: 14, greed: 0.35, tell: 0, style: 9, ms: 350 },
  { sims: 3600, rows: 14, cols: 9, raw: [100, 60], rich: 8, noise: 0, deep: 3, wide: 2, rounds: 3, habit: 0.5, feints: 0.2, soft: 9, greed: 0.3, tell: 0, style: 7, ms: 600 },
];

/** Personalities: small tilts in health points per kind of move, so a character leans without playing badly. fe: liking for feints,
 *  feints: how often they are considered, air: for acting in the air, gap: extra distance they are happy at */
export const STYLES = {
  patient: { guard: 26, wait: 16, zone: 8, heavy: -14, gap: 50 }, reckless: { heavy: 24, launch: 20, poke: 14, guard: -34, wait: -26 },
  grabber: { grab: 95, move: 14, zone: -22, gap: -120 }, zoner: { zone: 26, setup: 18, grab: -16, gap: 140 }, builder: { setup: 34, zone: 10, heavy: 8, gap: 60 },
  bluffer: { fe: 32, feints: 0.4, grab: 14, guard: 6 }, hopper: { air: 28, launch: 10, guard: -10 }, showman: { super: 44, heavy: 18, launch: 12, guard: -14 },
};

const SLIP = 0.12;

/** regret matching: A[r][c] is what we earn, B[r][c] what they earn. Returns both average mixes. */
export function solve(A, B, n, m, iters) {
  const r = new Float64Array(n), c = new Float64Array(m), X = new Float64Array(n), Y = new Float64Array(m), x = new Float64Array(n), y = new Float64Array(m), ux = new Float64Array(n), uy = new Float64Array(m);
  const mix = (v, k, to) => { let s = 0; for (let q = 0; q < k; q++) s += v[q]; for (let q = 0; q < k; q++) to[q] = s > 0 ? v[q] / s : 1 / k; };
  for (let t = 1; t <= iters; t++) {
    mix(r, n, x); mix(c, m, y); ux.fill(0); uy.fill(0); let vx = 0, vy = 0;
    for (let a = 0; a < n; a++) for (let b = 0; b < m; b++) { const k = a * m + b; ux[a] += A[k] * y[b]; uy[b] += B[k] * x[a]; }
    for (let a = 0; a < n; a++) vx += x[a] * ux[a]; for (let b = 0; b < m; b++) vy += y[b] * uy[b];
    for (let a = 0; a < n; a++) { r[a] = Math.max(0, r[a] + ux[a] - vx); X[a] += t * x[a]; }
    for (let b = 0; b < m; b++) { c[b] = Math.max(0, c[b] + uy[b] - vy); Y[b] += t * y[b]; }
  }
  const px = new Float64Array(n), py = new Float64Array(m); mix(X, n, px); mix(Y, m, py); return [px, py];
}

/** best-looking entries, but never too many of one move or one kind: a table of five near-identical jabs teaches nothing */
function diverse(list, n, perMove = 2, perRole = 99) {
  const mv = {}, rl = {}, out = [];
  for (const q of list) { if (out.length >= n) break; const a = q.a.m === 'keep' ? 'k' + out.length : q.a.m; if ((mv[a] || 0) >= perMove || (rl[q.role] || 0) >= perRole) continue; mv[a] = (mv[a] || 0) + 1; rl[q.role] = (rl[q.role] || 0) + 1; out.push(q); }
  for (const q of list) { if (out.length >= n) break; if (!out.includes(q)) out.push(q); }
  return out;
}
/** when will the likely attacks of the other side arrive? Used to time guards. */
function arrivals(s, i, foeRaw, lab) {
  const c = context(s, 1 - i), T = [], add = (t) => { if (t >= 2 && t <= 40 && !T.some((q) => Math.abs(q - t) < 2)) T.push(t); };
  const o = s.f[1 - i], own = Math.min(40, waitOf(s.f[i])), late = Math.min(40, waitOf(o)); // our move, and theirs, may begin late
  if (o.st === 'move' && !ready(o)) { const p = copy(s), hp = p.f[i].hp; try { commit(p, [null, null]); run(p, 40, (q) => { if (q.f[i].hp < hp - 1) { add(q.tick - s.tick - q.stop - own); q.over = q.over || 9; } }); } catch { /* reported by the main table */ } }
  for (const q of foeRaw) { if (T.length >= 3) break; if (q.role !== 'grab' && isAttack(q.role)) { const r = lab.reach(q.a.m, c.dx, c.dy); if (r) add(r.t + late - own); } }
  return T;
}

/** a personality also decides what comes to mind first: only the first ideas are looked at closely */
const lean = (L, mood) => { if (mood) for (const q of L) q.prior += ((mood[q.role] || 0) + (q.a.fe ? mood.fe || 0 : 0)) / 45; return L; };

export function* search(state, i, cfg, rng, mem, out, onError) {
  const s = copy(state); s.rng = (rng() * 2 ** 31) | 0; // not the real future: rolls stay unknown to us
  const j = 1 - i, labs = [null, null]; for (const k of [0, 1]) labs[k] = yield* buildLab(s.f[k].kind);
  let sims = 0; out.sims = 0;
  // ── ideas for both sides
  const sort = (L) => { const seen = {}; L = L.filter((q) => { q.k = keyOf(q.a); if (seen[q.k]) return false; seen[q.k] = 1; q.prior += rng() * 0.05; return true; }); return L.sort((a, b) => b.prior - a.prior); };
  const rough = sort(options(s, j, { lab: labs[j], rich: 1 }));
  const mine = sort(lean(options(s, i, { lab: labs[i], rich: cfg.rich, rng, times: arrivals(s, i, rough, labs[j]), feints: cfg.feints }), cfg.mood));
  const theirs = sort(options(s, j, { lab: labs[j], rich: Math.max(1, Math.ceil(cfg.rich * 0.6)), rng, times: cfg.rich > 2 ? arrivals(s, j, mine, labs[i]) : null }));
  const fav = cfg.habit > 0.2 ? favourites(mem, s, j, 3) : []; for (const q of theirs) if (fav.includes(q.a.m)) q.prior += 0.6; if (fav.length) theirs.sort((a, b) => b.prior - a.prior);
  mine.forEach((q, k) => { q.i = k; q.tilt = cfg.noise * (rng() + rng() - 1) + flair(q, s, i, cfg, mem, labs[i]); }); theirs.forEach((q, k) => { q.i = k; });
  Object.assign(out, { rows: mine.slice(0, 1), x: [1], cols: theirs.slice(0, 1), y: [1], ev: [0] });
  if (mine.length === 1) return out;

  // ── playing a pair of choices forward
  const cells = new Map(), pair = (a, b) => (i === 0 ? [a, b] : [b, a]);
  const play = (st, acts) => { sims++; try { commit(st, acts); run(st, 240); return true; } catch (e) { if (onError) onError(e, state, acts); return false; } };
  const settle = (c, depth, wide) => {
    if (depth <= 0 || c.over) return worth(c, i, labs);
    const me = ready(c.f[i]); if (me === ready(c.f[j])) return worth(c, i, labs);
    const a = me ? i : j, lead = lockOf(c, 1 - a), sg = a === i ? 1 : -1; if (lead < 4 || c.f[1 - a].st === 'down') return worth(c, i, labs);
    let best = worth(c, i, labs, true) * sg; const L = followUps(c, a, lead, wide, labs[a]); if (!L.length) return best * sg;
    const g = context(c, 1 - a), give = { m: modeOf(c, c.f[1 - a]) === 'free' ? 'guard' : 'keep', p: {}, dx: -100 * g.dir, dy: 0 }; // almost free: they will have a guard ready
    for (const act of L) { const d = copy(c); if (!play(d, a === 0 ? [act, give] : [give, act])) continue; const v = settle(d, depth - 1, 1) * sg; if (v > best) best += (v - best) * 0.9; }
    return best * sg;
  };
  const cell = (a, b, deep = cfg.deep) => {
    const k = a.i * 4096 + b.i, old = cells.get(k); if (old && old.deep >= deep) return old.v;
    const c = copy(s); let v = 0; if (play(c, pair(a.a, b.a))) v = settle(c, deep, cfg.wide);
    if (cfg.noise) v += old ? old.n : (rng() - 0.5) * cfg.noise;
    if (old) { old.v = v; old.deep = deep; } else cells.set(k, { v, deep, n: 0, gap: Math.abs(c.f[0].x - c.f[1].x) }); return v;
  };
  // fights should close in: ending a turn far outside our own useful range costs a little, more so when nothing has happened for a while
  const ideal = labs[i].ideal + (cfg.mood?.gap || 0), drag = 0.06 + (mem ? Math.min(10, mem.quiet) * 0.02 : 0), far = (a) => { let v = 0; for (const b of probe) v += Math.max(0, cells.get(a.i * 4096 + b.i).gap - ideal); return (v / probe.length) * drag; };
  const spent = (f = 1) => sims >= cfg.sims * f;

  // ── screening: try every idea against a few typical answers, keep what does well
  const probe = diverse(theirs, Math.min(cfg.cols, cfg.sims < 80 ? 2 : 3), 1, 1), A = mine.slice(0, cfg.raw[0]), D = Math.min(1, cfg.deep);
  for (const a of A) { if (spent(0.4) && a.avg === undefined && a.i > 5) { a.avg = -1e6; continue; } let v = 0; for (const b of probe) { v += cell(a, b, D); yield; } a.tilt -= far(a); a.avg = v / probe.length + a.tilt; }
  const rank = (L, f) => L.slice().sort((a, b) => f(b) - f(a));
  const keepBest = (L, against, f, n, perMove) => { // best answer to each probe first, then best on average
    const got = []; for (const b of against) { const w = rank(L, (a) => f(a, b))[0]; if (w && !got.includes(w)) got.push(w); }
    return diverse(got.concat(rank(L, (a) => a.avg).filter((a) => !got.includes(a))), n, perMove);
  };
  let rows = keepBest(A.filter((a) => a.avg > -1e5), probe, (a, b) => cell(a, b, 0) + a.tilt, cfg.rows, 2);
  let cols = probe;
  if (theirs.length > probe.length && cfg.cols > probe.length) {
    const lead = rows.slice(0, 3), B = theirs.slice(0, cfg.raw[1]);
    for (const b of B) { if (spent(0.65) && b.i > 4) { b.avg = -1e6; continue; } let v = 0; for (const a of lead) { v -= cell(a, b, D); yield; } b.avg = v / lead.length; }
    cols = keepBest(B.filter((b) => b.avg > -1e5), lead, (b, a) => -cell(a, b, 0), cfg.cols, 2);
  }
  // ── the table, then let each side add its best answer to the other's mix and solve again
  let sol;
  const table = function* () {
    const n = rows.length, m = cols.length, P = new Float64Array(n * m), Q = new Float64Array(n * m);
    for (let a = 0; a < n; a++) for (let b = 0; b < m; b++) { const k = rows[a].i * 4096 + cols[b].i, had = cells.get(k); const v = had && (had.deep >= cfg.deep || spent()) ? had.v : spent(1.25) ? rows[a].avg - rows[a].tilt : cell(rows[a], cols[b]); P[a * m + b] = v + rows[a].tilt; Q[a * m + b] = -v; yield; }
    for (let a = 0; a < n; a++) { let v = 0; for (let b = 0; b < m; b++) v += P[a * m + b] / m; for (let b = 0; b < m; b++) P[a * m + b] += (v - P[a * m + b]) * SLIP; } // people slip: prefer the choice that also punishes a wrong answer
    sol = solve(P, Q, n, m, cfg.sims > 500 ? 700 : 250); const [x, y] = sol;
    const h = cfg.habit ? habit(mem, s, j, cols.map((q) => q.a)) : { trust: 0 }, w = cfg.habit * h.trust, z = Array.from(y, (v, k) => v * (1 - w) + (w ? h.p[k] * w : 0));
    const ev = rows.map((_, a) => { let v = 0; for (let b = 0; b < m; b++) v += P[a * m + b] * z[b]; return v; }), top = Math.max(...ev);
    const g = Math.min(1, cfg.greed + w * 0.8), soft = ev.map((v) => Math.exp((v - top) / cfg.soft)), ss = soft.reduce((a, b) => a + b, 0);
    let mix = rows.map((_, a) => x[a] * (1 - g) + (soft[a] / ss) * g); const cut = cfg.soft > 30 ? 0.01 : 0.04, bad = cfg.soft * 9 + 20;
    mix = mix.map((p, a) => (p < cut || ev[a] < top - bad ? 0 : p)); const t = mix.reduce((a, b) => a + b, 0); mix = t > 0 ? mix.map((p) => p / t) : ev.map((v) => (v === top ? 1 : 0));
    Object.assign(out, { rows, cols, x: mix, y: z, ev, P, m, value: top, sims });
  };
  yield* table();
  for (let k = 0; k < cfg.rounds && !spent(); k++) {
    let added = 0; const [x, y] = sol, gain = (L, have, val, base) => { const c = []; for (const q of L) if (!have.includes(q)) c.push(q); return c.sort((a, b) => b.avg - a.avg).slice(0, 26).map((q) => [q, val, base]); };
    const cs = cols.map((q, b) => [q, y[b]]).filter((q) => q[1] > 0.06), rs = rows.map((q, a) => [q, x[a]]).filter((q) => q[1] > 0.06);
    let bv = -1e9, bq = null, now = 0; rows.forEach((a, n) => { let v = a.tilt; for (const [b, p] of cs) v += cell(a, b) * p; now += v * x[n]; });
    for (const [q] of gain(A.filter((a) => a.avg > -1e5), rows)) { if (spent()) break; let v = q.tilt; for (const [b, p] of cs) { v += cell(q, b, D) * p; yield; } if (v > bv) { bv = v; bq = q; } }
    if (bq && bv > now + 4) { rows = rows.concat(bq); added++; }
    let dv = -1e9, dq = null, then = 0; cols.forEach((b, n) => { let v = 0; for (const [a, p] of rs) v -= cell(a, b) * p; then += v * y[n]; });
    for (const [q] of gain(theirs.filter((b) => b.avg > -1e5), cols)) { if (spent()) break; let v = 0; for (const [a, p] of rs) { v -= cell(a, q, D) * p; yield; } if (v > dv) { dv = v; dq = q; } }
    if (dq && dv > then + 4) { cols = cols.concat(dq); added++; }
    if (!added) break; yield* table();
  }
  return out;
}
/** quickest, hardest follow-ups that still fit inside the window, taken from the measured table */
function followUps(s, a, lead, wide, lab) {
  const c = context(s, a), o = c.o, L = [];
  for (const m of allMoves(s.f[a])) {
    const role = roleOf(m); if (m.hidden || !isAttack(role) || (role === 'grab' && (o.st !== 'move' || !o.ground))) continue;
    const r = lab.reach(m.id, c.dx, c.dy); if (!r || r.t > lead + 1 || why(s, a, m.id)) continue;
    L.push([r.dmg - (m.cost?.spirit || 0) * 0.16 - r.t * 0.8 - (o.used[m.id] || 0) * 14 + (role === 'launch' ? 14 : 0), m, r.k]);
  }
  const sw = sway(c); return L.sort((p, q) => q[0] - p[0]).slice(0, wide).map(([, m, k]) => { const P = settings(s, a, m, c, k + 1); return { m: m.id, p: P[Math.min(k, P.length - 1)], dx: sw.dx, dy: sw.dy, fe: 0 }; });
}
/** what makes a fight fun to watch: fresh moves, paid-off set-ups, no standing around */
function flair(q, s, i, cfg, mem, lab) {
  let v = 0; const mv = q.move, past = mem ? mem.mine : [], quiet = mem ? Math.min(12, mem.quiet) : 0;
  if (!mv) return q.a.m === 'exhale' ? -cfg.style * 0.6 : 0;
  if (cfg.mood) v += (cfg.mood[q.role] || 0) + (q.a.fe ? cfg.mood.fe || 0 : 0) + (cfg.mood.air && (mv.id === 'leap' || !s.f[i].ground) ? cfg.mood.air : 0);
  if (q.role === 'move') { let hops = 0; for (let k = Math.max(0, past.length - 3); k < past.length; k++) if (moveDef(s.f[i], past[k])?.cat === 'move') hops++; v -= hops * cfg.style * 0.8; } // bouncing about is not a plan
  let n = 0; for (let k = 0; k < past.length; k++) if (past[k] === q.a.m) n += 0.4 + (0.6 * (k + 1)) / past.length;
  if (q.role !== 'poke' || n > 2) v += cfg.style * ((isAttack(q.role) ? 0.8 : 0.2) - Math.min(2, n) * 0.6);
  if (lab.needs(mv.id)) v += cfg.style * 1.1;
  if (q.role === 'wait') v -= cfg.style * 1.2 + quiet * 3;
  if (q.role === 'guard' || (mv.id === 'step' && q.a.p.d < 0)) v -= quiet * 2;
  if (!isAttack(q.role)) v -= quiet * 1.2;
  if (q.role === 'setup' && n > 1) v -= quiet; // one more wall changes nothing: go and use the ones you have
  if (isAttack(q.role) && quiet > 1) v += quiet * 2.2;
  const d = Math.abs(s.f[0].x - s.f[1].x); // swinging at nothing looks foolish, however safe it is
  if (isAttack(q.role) && q.role !== 'reversal' && lab.seen(mv.id) && !lab.reach(mv.id, d, s.f[1 - i].y - s.f[i].y) && !(mv.ai?.range && d <= mv.ai.range[1] + 40)) v -= 26;
  if (cfg.tell && isAttack(q.role)) { v += Math.min(1, mv.startup / 16) * cfg.tell; if (past.length && past[past.length - 1] === q.a.m) v += cfg.tell * 0.5; }
  return v;
}
