// The climb: seven bouts, one body. Pure rules without any screen, so tests and simulations can play it.
// A run is a small plain object; everything else (who waits where, the weather, what you are offered) follows from its seed and
// from what you chose on the way, so a saved run or a progress code brings back exactly the same mountain.
//   { v, seed, kind, look, tier, at: bouts won, hp, max: the full health hp was measured against, took: [teachings], turns, ticks, tries, state: 'card' | 'choose' | 'lost' | 'done' }
import { FIGHTERS, MODS, C, createMatch, teachings, worlds } from '../../sim/index.js';
import { RIVALS, rival } from './rivals.js';

export const BOUTS = 7, GATE = 3, TOP = 6;
/** harder climbs. Every tier keeps the rules of the ones before it */
export const TIERS = [
  { name: 'The climb', rule: 'Seven bouts, one body.' },
  { name: 'Short rests', rule: 'You recover much less health between bouts.' },
  { name: 'They had teachers too', rule: 'Everybody you meet brings a teaching of their own.' },
  { name: 'Worse weather', rule: 'There is a condition from the first bout on, and two of them higher up.' },
  { name: 'Sharper eyes', rule: 'Everybody thinks one step further ahead.' },
  { name: 'The hill is awake', rule: 'Everybody has more health, and the keeper of the fourth landing has a second half as well.' },
];
const LEVEL = [0, 0, 1, 1, 1, 2, 2], BODY = [0.55, 0.65, 0.75, 1, 0.8, 0.85, 1.2];
export const REST = 0.3; // what resting instead of learning gives back, as a share of full health
/** share of full health that comes back by itself after bout n */
export const mends = (tier, n) => (tier >= 1 ? 0.15 : 0.28) + (n === GATE ? 0.2 : 0);
/** teachings that work without knowing about them, so the computer can carry them */
const CARRY = ['bounce', 'firstword', 'answer', 'takeback', 'getup', 'onemore', 'e_spite', 'e_heavy', 'w_grip', 'w_drink', 'f_spark', 'f_walk', 'a_pass', 'a_stay'];

/** repeatable dice for one question about one run */
function dice(seed, about) {
  let h = 0x811c9dc5; for (const c of `${seed}/${about}`) h = Math.imul(h ^ c.charCodeAt(0), 0x01000193) >>> 0;
  return () => { h = (h + 0x6d2b79f5) | 0; let t = Math.imul(h ^ (h >>> 15), 1 | h); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
const mix = (list, r) => { const l = list.slice(); for (let i = l.length - 1; i > 0; i--) { const j = Math.floor(r() * (i + 1)); [l[i], l[j]] = [l[j], l[i]]; } return l; };
const FULL = {};
/** a fighter's ordinary full health */
export const fullHp = (kind) => (FULL[kind] ??= createMatch({ a: kind, b: kind }).f[0].maxhp);

export const newRun = ({ seed, kind, look = 0, tier = 0 }) => ({ v: 1, seed: (seed >>> 0) % 0x7fffffff || 1, kind, look, tier, at: 0, hp: fullHp(kind), max: fullHp(kind), took: [], turns: 0, ticks: 0, tries: 0, state: 'card' });

/** the seven bouts of this run, always the same for the same seed */
export function mountain(run) {
  const r = dice(run.seed, 'who'), keepers = mix(RIVALS.filter((x) => x.role === 2), r), tops = mix(RIVALS.filter((x) => x.role === 3 && x.kit !== keepers[0].kit), r), rest = mix(RIVALS.filter((x) => x.role === 1), r), line = [];
  for (let n = 0; n < BOUTS; n++) {
    if (n === GATE) { line.push(keepers[0]); continue; } if (n === TOP) { line.push(tops[0]); continue; }
    const last = line[n - 1], next = n === GATE - 1 ? keepers[0] : n === TOP - 1 ? tops[0] : null, seen = line.map((x) => x.kit);
    const price = (x) => (last && x.kit === last.kit ? 4 : 0) + (next && x.kit === next.kit ? 3 : 0) + (n === 0 && x.kit === run.kind ? 5 : 0) + seen.filter((k) => k === x.kit).length + (last && x.style === last.style ? 2 : 0);
    line.push(rest.splice(rest.indexOf(rest.reduce((a, b) => (price(b) < price(a) ? b : a))), 1)[0]);
  }
  const sky = mix(worlds(), dice(run.seed, 'sky')), d = dice(run.seed, 'brings');
  return line.map((x, n) => {
    const boss = n === GATE ? 1 : n === TOP ? 2 : 0, many = boss ? 0 : run.tier >= 3 ? (n > GATE ? 2 : 1) : n ? 1 : 0, own = [];
    const can = CARRY.filter((id) => !MODS[id].el || MODS[id].el === x.kit), gift = can[Math.floor(d() * can.length)];
    if (boss) own.push((boss === 1 ? 'gate_' : 'peak_') + x.kit); if (boss === 1 && run.tier >= 5) own.push('peak_' + x.kit); if (run.tier >= 2) own.push(gift);
    return { n, boss, rival: x, w: sky.splice(0, many), own, level: Math.min(3, LEVEL[n] + (run.tier >= 4 ? 1 : 0)), max: Math.round(fullHp(x.kit) * BODY[n] * (run.tier >= 5 ? 1.2 : 1)) };
  });
}
export const bout = (run) => mountain(run)[Math.min(run.at, TOP)];

/** what the match screen needs for the bout ahead */
export function setupOf(run) {
  const b = bout(run), x = b.rival, r = dice(run.seed, `bout ${run.at} ${run.tries}`), max = fullHp(run.kind);
  return {
    match: { a: run.kind, b: x.kit, seed: Math.floor(r() * 0x7ffffffe) + 1, stage: x.stage, mods: { w: b.w, p: [run.took.slice(), b.own], hp: [Math.max(1, Math.min(max, run.hp)), 0], max: [0, b.max], look: [run.look, x.look] } },
    players: [{ type: 'human', name: 'You' }, { type: 'ai', level: b.level, style: x.style, name: x.name, title: x.name }],
    options: { undo: false }, from: 'climb', level: b.level,
  };
}
/** what comes after a bout. end: { win: 0 you, 1 them, -1 nobody; hp, turns, ticks }. Returns the next state of the run and changes nothing */
export function after(run, end) {
  const q = { ...run, took: run.took.slice(), turns: run.turns + (end.turns | 0), ticks: run.ticks + (end.ticks | 0) };
  if (end.win === -1) return { ...q, tries: run.tries + 1, state: 'card' }; // nobody won: once more, from the health you came with
  if (end.win !== 0) return { ...q, hp: 0, state: 'lost' };
  const max = fullHp(run.kind), hp = Math.max(1, Math.round(end.hp)); q.at++; q.tries = 0; q.left = hp;
  if (q.at >= BOUTS) return { ...q, hp, state: 'done' };
  return { ...q, hp: Math.min(max, hp + Math.round(max * mends(run.tier, run.at))), state: 'choose' };
}
/** the three teachings on offer after the last win: one or two of the fighter's own, the rest shared, never one you already have */
export function offers(run) {
  const r = dice(run.seed, `offer ${run.at} ${run.took.length}`), have = new Set(run.took), own = mix(teachings(run.kind).filter((id) => MODS[id].el && !have.has(id)), r), all = mix(teachings(run.kind).filter((id) => !MODS[id].el && !have.has(id)), r);
  const want = r() < 0.35 ? 2 : 1, out = own.splice(0, want); while (out.length < 3 && (all.length || own.length)) out.push((all.length ? all : own).shift()); return out;
}
/** take one of the offers, or null to rest instead */
export function choose(run, id) {
  if (run.state !== 'choose' || (id && !offers(run).includes(id))) return run; const max = fullHp(run.kind);
  return { ...run, state: 'card', took: id ? [...run.took, id] : run.took.slice(), hp: id ? run.hp : Math.min(max, run.hp + Math.round(max * REST)) };
}
/** a run from storage or a code, or null when it makes no sense */
export function cleanRun(q) {
  if (!q || typeof q !== 'object' || !Object.hasOwn(FIGHTERS, q.kind) || !['card', 'choose', 'lost', 'done'].includes(q.state)) return null;
  const n = (x, a, b, d = a) => (Number.isFinite(x) ? Math.max(a, Math.min(b, Math.round(x))) : d), pool = teachings(q.kind), took = [...new Set(Array.isArray(q.took) ? q.took : [])].filter((id) => pool.includes(id));
  const at = n(q.at, 0, BOUTS); if ((at === BOUTS) !== (q.state === 'done') || took.length > at || (q.state === 'choose' && !at)) return null;
  const full = fullHp(q.kind), part = Number.isFinite(q.max) && q.max > 0 && q.max !== full ? full / q.max : 1;
  return { v: 1, seed: n(q.seed, 1, 0x7fffffff, 1), kind: q.kind, look: n(q.look, 0, 3), tier: n(q.tier, 0, TIERS.length - 1), at, hp: n(q.hp * part, q.state === 'lost' ? 0 : 1, full), max: full, took, turns: n(q.turns, 0, 99999), ticks: n(q.ticks, 0, 1e7), tries: n(q.tries, 0, 999), state: q.state };
}
export { rival, C };
