// How good is a position? Measured in points of health (1000 = a full bar), positive when fighter i is better off.
import { C, FIGHTERS, OBJECTS, allMoves, why, ready, isSolid } from '../sim/index.js';
import { lockOf, roleOf, isAttack } from './options.js';

/** exchange rates, in health points. Tuned by self-play; see tools/balance.mjs */
export const W = { spirit: 0.16, bar: 6, breath: 14, rupture: 1, poise: 0.25, wall: 0.16, gauge: 34, solid: 11, zone: 8, floor: 0.7, first: 1.1, follow: 0.75, range: 0.22, retreat: 22, stale: 45, eager: 0.18 };
const quick = (s, i) => { const out = []; for (const m of allMoves(s.f[i])) if (isAttack(roleOf(m)) && !m.hidden && !why(s, i, m.id)) out.push(m.id); return out; };

/** the parts of the score that belong to one fighter alone */
function side(s, i, lab) {
  const f = s.f[i], o = s.f[1 - i], fx = f.fx;
  let v = (f.hp / f.maxhp) * 1000;
  v += f.spirit * W.spirit + Math.min(1, Math.floor(f.spirit / 100)) * W.bar + f.breath * W.breath + f.rupture * W.rupture - (C.POISE - f.poise) * W.poise;
  v -= fx.burn * 0.16 + fx.root * 0.3 + Math.min(40, fx.frozen * 0.9) + fx.slow * 0.15 + (fx.chill > 0 ? 5 : 0) + (fx.wet > 60 ? 3 : 0);
  v -= f.stale ? W.stale : (Math.min(f.retreat, 260) / 260) * W.retreat;
  const wall = C.HALF - f.x * (o.x >= f.x ? -1 : 1); if (wall < 190) v -= (190 - wall) * W.wall; // cornered
  if (!f.ground && f.airOpts <= 0 && f.st !== 'hit') v -= 9;
  const G = FIGHTERS[f.kind].gauges;
  if (G) { let g; try { g = G(s, f); } catch { g = null; } if (g) for (let k = 0; k < g.length && k < 2; k++) if (g[k] && g[k].max > 0 && Number.isFinite(g[k].v)) v += Math.min(1, g[k].v / g[k].max) * (k ? 0.35 : 1) * W.gauge; }
  let own = 0; for (const q of s.o) if (!q.dead && q.own === i) own += OBJECTS[q.k].solid && isSolid(q) ? W.solid : OBJECTS[q.k].zone ? W.zone : 5;
  v += own > 30 ? 30 + (own - 30) * 0.2 : own;
  if (lab) { let n = 0; for (let c = 0; c < s.fl.length; c++) if (s.fl[c] && lab.makes['floor' + s.fl[c]]) n++; v += Math.min(14, n * W.floor); }
  return v;
}
/** value of the moment for fighter i; labs = [table of fighter 0, table of fighter 1]; flat: leave out guessed follow-ups */
export function worth(s, i, labs, flat) {
  if (s.over) { if (s.win === 2) return -40; const k = s.win === i ? 1 : -1; return k * (s.over === 1 ? 3200 : 2200) + (s.f[i].hp - s.f[1 - i].hp); }
  let v = side(s, i, labs[i]) - side(s, 1 - i, labs[1 - i]);
  const a = s.f[i], b = s.f[1 - i], d = Math.abs(a.x - b.x), la = ready(a) ? 0 : lockOf(s, i), lb = ready(b) ? 0 : lockOf(s, 1 - i);
  v += (1 - b.hp / b.maxhp) * 1000 * W.eager; // hurting them counts a little more than staying whole: trades happen and fights end
  v += tempo(s, i, d, lb - la, labs[i], flat) - tempo(s, 1 - i, d, la - lb, labs[1 - i], flat);
  v += (labs[i].strength(d) - labs[1 - i].strength(d)) * W.range;
  if (s.tick > C.LIMIT - 900) { const lead = a.hp / a.maxhp - b.hp / b.maxhp; v += lead * 600 * ((s.tick - C.LIMIT + 900) / 900); }
  return v;
}
/** what acting first by `lead` ticks is worth: a guaranteed follow-up if one fits, otherwise just initiative */
function tempo(s, i, d, lead, lab, flat) {
  if (lead <= 0) return 0;
  const o = s.f[1 - i]; let v = Math.min(24, lead) * W.first * (d < 260 ? 1 : 0.5);
  if (!flat && lead >= 4 && o.st !== 'down' && !(o.inv > 0)) {
    const best = lab.punish(quick(s, i), d, o.y - s.f[i].y, lead), n = Math.min(9, o.st === 'hit' ? o.combo : 0), q = 1 - n / 10;
    v += ((best * 1000) / o.maxhp) * (0.16 + 0.84 * q * q) * W.follow;
  }
  return v;
}
