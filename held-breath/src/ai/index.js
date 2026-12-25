// The computer opponent. It sees exactly what a person sees: the public state, and past turns through `memory`.
// It never receives the other side's current choice, and its random numbers are its own.
//
//   const memory = newMemory();                          // one per opponent, keep it across rounds
//   const act = await think(state, i, { level, memory }); // or decide(state, i, {...}) without waiting
//   observe(memory, stateBefore, acts, 1 - i);           // after both choices are revealed
import { modeOf, ready, moveDef, why } from '../sim/index.js';
import { asRng, now, copy, lim } from './util.js';
import { search, LEVELS, STYLES } from './search.js';
import { buildLab, labFor, labIfReady } from './lab.js';
import { options, roleOf, isAttack, lockOf } from './options.js';
import { newMemory, observe, glance, favourites, habit } from './model.js';

export { newMemory, observe, LEVELS, STYLES };

const config = (level, maxSims, style) => { const c = { ...LEVELS[lim(Math.round(level ?? 1), 0, 3)] }; if (maxSims) { c.sims = maxSims; } if (typeof style === 'string' && Object.hasOwn(STYLES, style)) { c.mood = STYLES[style]; c.feints += c.mood.feints || 0; } return c; };
const pick = (out, rng) => { let r = rng(); for (let k = 0; k < out.rows.length; k++) if ((r -= out.x[k]) < 0) return out.rows[k].a; return out.rows[out.x.indexOf(Math.max(...out.x))].a; };
const plain = (a) => ({ m: a.m, p: { ...a.p }, dx: a.dx, dy: a.dy, fe: a.fe ? 1 : 0 });
function finish(out, rng, memory, state) {
  const a = pick(out, rng); if (memory && a.m !== 'keep') { memory.mine.push(a.m); if (memory.mine.length > 6) memory.mine.shift(); }
  return plain(a);
}

/** choose now, blocking. opts: {level 0..3, style: a name from STYLES, rng: function or seed, memory, maxSims, onError(err, state, acts), out} */
export function decide(state, i, opts = {}) {
  const rng = asRng(opts.rng), mem = opts.memory ? glance(opts.memory, state, i) : null, out = opts.out || {};
  const g = search(state, i, config(opts.level, opts.maxSims, opts.style), rng, mem, out, opts.onError); while (!g.next().done);
  return finish(out, rng, mem, state);
}

// hand the page back between slices: setImmediate in node, a message or timer in browsers
const rest = typeof setImmediate === 'function' ? () => new Promise((r) => setImmediate(r)) : () => new Promise((r) => setTimeout(r, 0));

/** choose within budgetMs of real time, working in slices of about 7 ms so animation keeps running. opts.cancelled() may stop it early. */
export async function think(state, i, opts = {}) {
  const cfg = config(opts.level, opts.maxSims, opts.style), t0 = now(), budget = opts.budgetMs ?? cfg.ms, rng = asRng(opts.rng), mem = opts.memory ? glance(opts.memory, state, i) : null, out = {};
  const g = search(copy(state), i, cfg, rng, mem, out, opts.onError);
  let t = now(), n = 0;
  while (!g.next().done) {
    if (++n % 4) continue; const q = now();
    if (q - t0 > budget && out.rows) break;
    if (q - t > 7) { await rest(); t = now(); if (opts.cancelled && opts.cancelled()) break; }
  }
  if (!out.rows) { const L = options(state, i, { rich: 1 }).sort((a, b) => b.prior - a.prior); out.rows = L.slice(0, 1); out.x = [1]; }
  return finish(out, rng, mem, state);
}
/** measure fighters ahead of time (for example on the select screen) so the first decision is not slowed down */
export async function warm(kinds) { for (const k of kinds) { const g = buildLab(k); let t = now(); while (!g.next().done) if (now() - t > 7) { await rest(); t = now(); } } }

/** cheap guess at what player i will do next, for the forecast's default. memory holds player i's habits, if known. Runs no simulation; sharper once warm() or a first decision has measured the fighter. */
export function likelyMove(state, i, memory) {
  const L = options(state, i, { lab: labIfReady(state.f[i].kind), rich: 1 }), acts = L.map((q) => q.a);
  const h = memory && memory.n ? habit(memory, state, i, acts) : { trust: 0 };
  let best = L[0], bv = -1e9; L.forEach((q, k) => { const v = q.prior + (h.trust ? h.p[k] * 2.2 * h.trust : 0); if (v > bv) { bv = v; best = q; } });
  return plain(best.a);
}

/** top three suggestions with a short reason each: [{action, id, name, reason, share}] */
export function explain(state, i, opts = {}) {
  const out = {}, rng = asRng(opts.rng ?? 7), cfg = { ...LEVELS[2], sims: opts.maxSims || 700, noise: 0, style: 0, feints: 0, rows: 12 };
  const g = search(state, i, cfg, rng, opts.memory ? glance({ ...opts.memory }, state, i) : null, out); while (!g.next().done);
  const order = out.rows.map((q, k) => ({ q, k, share: out.x[k], ev: out.ev[k] })).sort((a, b) => b.share - a.share || b.ev - a.ev), seen = {}, list = [];
  for (const r of order) { const id = r.q.a.m === 'keep' ? 'keep' : r.q.a.m; if (seen[id]) continue; seen[id] = 1; list.push(r); if (list.length === 3) break; }
  return list.map((r) => ({ action: plain(r.q.a), id: r.q.a.m, name: label(state, i, r.q.a), reason: reason(state, i, r, out), share: Math.round(r.share * 100) / 100 }));
}
function label(s, i, a) { const f = s.f[i]; if (a.m === 'keep' && modeOf(s, f) === 'stun') return a.dx || a.dy ? 'Sway' : 'Hold'; return moveDef(f, a.m).name; }
function reason(s, i, r, out) {
  const f = s.f[i], o = s.f[1 - i], a = r.q.a, m = r.q.move, mode = modeOf(s, f), dir = o.x >= f.x ? 1 : -1, d = Math.abs(o.x - f.x);
  const beats = () => { // the answer of theirs this does best against
    if (!out.P || out.cols.length < 2) return ''; let b = 0, v = -1e9; out.cols.forEach((q, c) => { if (out.y[c] < 0.08) return; let t = 0; for (let k = 0; k < out.rows.length; k++) t += out.P[k * out.m + c]; const e = out.P[r.k * out.m + c] - t / out.rows.length; if (e > v) { v = e; b = c; } });
    const q = out.cols[b]; return v > 15 && q.a.m !== 'keep' && q.a.m !== 'wait' ? moveDef(o, q.a.m).name : '';
  };
  if (a.m === 'rupture') return 'Break out now. This combo is getting expensive.';
  if (a.m === 'brace') return 'The next hit will hurt less.';
  if (a.m === 'exhale') return 'Spend a Breath to recover before they reach you.';
  if (a.m === 'keep') { if (mode !== 'stun') return mode === 'busy' ? 'You are still busy.' : 'Your current move is still the best one here.'; return a.dx * dir < -40 ? 'Drift away so the next hit falls short.' : a.dx * dir > 40 ? 'Drift into them to spoil their spacing.' : a.dy > 40 ? 'Drop to the floor sooner.' : 'Drift up and out of reach.'; }
  const lock = ready(o) ? 0 : lockOf(s, 1 - i), lab = labFor(f.kind), row = lab.reach(m.id, d, o.y - f.y), role = r.q.role, foe = beats();
  if (isAttack(role) && lock > 3 && row && row.t <= lock) return 'It lands before they can recover.';
  if (lab.needs(m.id)) return 'Use what is already on the stage.';
  if (role === 'grab') return 'It goes straight through Guard.';
  if (role === 'guard') return foe ? `They may use ${foe}. This stops it.` : 'They are close enough to strike.';
  if (role === 'setup') return d > 200 ? 'You have room to prepare something for later.' : 'It changes the ground in your favour.';
  if (role === 'move') { const back = m.params[0] && m.params[0].type === 'slider' && a.p[m.params[0].id] < 0; return back ? 'Step out of range and let them miss.' : d > 170 ? 'Get into range.' : foe ? `It avoids ${foe}.` : 'A better angle for your next move.'; }
  if (role === 'wait') return 'Let them commit first, then answer.';
  if (foe) return `It beats ${foe}, which they are likely to use.`;
  if (role === 'super') return 'You have the Spirit, and it reaches.';
  if (row && row.t <= 8) return 'Quick, and it reaches from here.';
  return row ? 'It reaches from here.' : 'It keeps them guessing.';
}
export { favourites, why };
