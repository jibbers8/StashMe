// The living poster behind the title: two fighters who hold their breath, then let a few turns go, then hold again.
import { createMatch, clone, commit, step, isOpen, legal, defaults, modeOf, moveDef, rnd } from '../../sim/index.js';
import { KINDS } from './words.js';

let mind = null, asked = false;
function wake() { if (!asked) { asked = true; import('../../ai/index.js').then((m) => { mind = m; }, () => {}); } }

/** A stand-in opponent good enough to look alive when the real one is missing or slow. */
export function quickPick(s, i, r) {
  const f = s.f[i], o = s.f[1 - i], mode = modeOf(s, f), gap = Math.abs(f.x - o.x);
  if (mode === 'busy') return null;
  if (mode === 'stun') return { m: 'keep', p: {}, dx: rnd(r) < 0.5 ? 100 : -100, dy: 0 };
  const list = legal(s, i).filter((q) => !q.why && !['keep', 'brace', 'rupture', 'exhale'].includes(q.id)).map((q) => moveDef(f, q.id));
  const score = (m) => {
    const a = m.ai || {}, [lo, hi] = a.range || [0, 999], fit = gap >= lo - 20 && gap <= hi + 20 ? 1 : 0.05;
    const w = { poke: 3, heavy: 2, launch: 2.4, zone: 1.6, setup: 1.3, grab: 1.2, super: 1.2, move: gap > 170 ? 3 : 0.6, guard: 0.7, reversal: 0.5, wait: 0.1 }[a.role] ?? 0.8; return w * fit;
  };
  let sum = 0; const w = list.map((m) => { const v = score(m); sum += v; return v; }); let k = rnd(r) * sum, m = list[0]; for (let j = 0; j < list.length; j++) { k -= w[j]; if (k <= 0) { m = list[j]; break; } }
  return m ? { m: m.id, p: defaults(s, i, m.id), dx: 0, dy: 0 } : null;
}
async function choose(s, i, r, budgetMs) {
  if (mind?.think) { try { return await mind.think(clone(s), i, { level: 2, budgetMs, rng: () => rnd(r) }); } catch { /* fall back below */ } }
  return quickPick(s, i, r);
}

export function createScene(ctx, { onPhase, onPair, hold = 1.7, turns = 4 } = {}) {
  wake();
  const R = ctx.renderer, r = { rng: (Math.random() * 1e9) | 0 };
  let s, prev, plan = [], planning = 0, phase = 'in', t = 0, acc = 0, need = false, tail = 0, dead = false, count = 0, wait = 0;
  function fresh() {
    const a = KINDS[Math.floor(rnd(r) * 4)]; let b = KINDS[Math.floor(rnd(r) * 4)]; if (b === a) b = KINDS[(KINDS.indexOf(a) + 1 + Math.floor(rnd(r) * 3)) % 4];
    s = createMatch({ a, b, seed: (rnd(r) * 1e9) | 0, stage: KINDS.indexOf(rnd(r) < 0.5 ? a : b) }); prev = s; plan = []; planning++; tail = 0; phase = 'in'; t = 0; need = true;
    try { R.reset?.(s); } catch (err) { console.warn(err); } onPair?.(a, b, s.stage); onPhase?.('in'); think();
  }
  async function think() {
    const me = planning, c = clone(s);
    for (let n = 0; n < turns && !c.over; n++) {
      const acts = [await choose(c, 0, r, 60), await choose(c, 1, r, 60)]; if (dead || me !== planning) return;
      plan.push(acts); commit(c, acts); let k = 0; do { step(c); } while (!isOpen(c) && !c.over && ++k < 600);
      await new Promise((ok) => setTimeout(ok, 16)); if (dead || me !== planning) return;
    }
    plan.done = true;
  }
  function tick() {
    if (s.over) tail++;
    else if (need) { const a = plan.shift(); if (!a) return false; commit(s, a); R.step?.(s); need = false; wait = 0; count++; }
    prev = clone(s); step(s); R.step?.(s); need = !s.over && (isOpen(s) || ++wait >= 600); return true;
  }
  fresh();
  return {
    frame(dt, clock) {
      if (dead) return; t += dt;
      if (phase === 'in') { if (t > hold && plan.length && plan.done) { phase = 'out'; t = 0; acc = 0; onPhase?.('out'); } }
      else {
        acc += dt * 60 * 0.9 * (R.timeScale ?? 1);
        while (acc >= 1) { acc--; if (!tick()) { phase = 'in'; t = 0; plan = []; planning++; onPhase?.('in'); think(); break; } if (tail > 130) { fresh(); break; } }
      }
      R.draw?.(s, prev, phase === 'out' ? Math.min(1, acc) : 1, { t: clock, held: phase === 'in' });
    },
    stop() { dead = true; planning++; },
  };
}
