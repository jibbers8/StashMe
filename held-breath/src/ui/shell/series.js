// A quick series: the same two fighters, short rounds, first to win two. Pure rules without any screen, so tests can play it.
// A series is a small plain object that survives a reload; rounds.js shows it and hands its rounds to the match screen.
//   { v, way: 'solo' | 'two' | 'friend', a, b, level: as chosen, ease: how much the computer gives, lead: [0..2, 0..2],
//     few: eight moves each instead of all of them, stage: 0..3 or -1 for a new place every round, seed: of the round ahead, n: rounds fought, won: [n, n],
//     sum: [seat 0, seat 1] added up over the rounds, best: the biggest opening so far, state: 'practice' | 'round' | 'done', last }
import { FIGHTERS, createMatch, commit, step, isOpen, moveDef } from '../../sim/index.js';
import { fullHp } from './run.js';

export const NEED = 2, KINDS = ['earth', 'water', 'fire', 'air'];
/** a head start: how much more health that is. A round is three or four openings, so it takes a good deal to matter: between equals
    these win about 59 and 71 rounds in a hundred */
export const LEAD = [1, 1.5, 2.25];
const PLACE = { solo: 'quick', two: 'duo', friend: 'duo' }, M = 0x7fffffff;
const int = (x, a, b, d = a) => (Number.isFinite(x) ? Math.max(a, Math.min(b, Math.round(x))) : d);
const none = () => ({ reads: 0, perfect: 0, best: 0, supers: 0 });

/** every round has a roll of its own, and it follows from the one before */
export const nextSeed = (seed) => ((((seed | 0) >>> 0) % (M - 1)) + 1) * 48271 % M || 1;
export function newSeries({ way = 'solo', a, b, level = 0, ease = 0, lead = [0, 0], few = way === 'friend', stage = -1, seed = 1, practice = way === 'friend' }) {
  return { v: 1, way, a, b, level, ease, lead: lead.slice(), few: !!few, stage, seed: nextSeed(seed), n: 0, won: [0, 0], sum: [none(), none()], best: null, state: practice ? 'practice' : 'round', last: null };
}
/** where the next round is fought. Without a stage of its own a series starts at the other fighter's home and moves on every round */
export const placeOf = (q) => (q.stage >= 0 ? q.stage : (KINDS.indexOf(q.b) + q.n) % 4);
/** the people in it, as the match screen and the cards call them */
export const people = (q) => (q.way === 'solo' ? ['You', 'Computer'] : ['Player one', 'Player two']);
/** a fighter by name, or by seat when both chose the same one */
export const called = (q, i) => (q.a === q.b ? people(q)[i] : FIGHTERS[i ? q.b : q.a].name);

/** what the match screen needs for the round ahead */
export function setupOf(q) {
  const solo = q.way === 'solo', open = q.state === 'practice', give = solo ? opponent(q.level, q.ease) : null, who = people(q);
  const lead = [Math.max(q.lead[0], give ? give.lead : 0), q.lead[1]], max = lead.map((n, i) => (n ? Math.round(fullHp(i ? q.b : q.a) * LEAD[n]) : 0));
  return {
    match: { a: q.a, b: q.b, seed: q.seed, stage: placeOf(q), mods: { w: q.few ? ['quick'] : ['quick', 'all'], ...(max[0] || max[1] ? { max } : {}) } },
    players: [{ type: 'human', name: who[0] }, solo ? { type: 'ai', level: give.level, name: who[1] } : { type: 'human', name: who[1] }],
    options: open ? { open: true, introText: 'Practice round. You can see each other\u2019s choices.' } : { rounds: { need: NEED, won: q.won.slice(), n: q.n + 1 } },
    from: PLACE[q.way], ...(solo ? { level: give.level } : {}),
  };
}

/** what comes after a round. end: { win: 0, 1, or anything else for nobody; facts, stats }. Returns the next state and changes nothing */
export function after(q, { win, facts = null, stats = null }) {
  if (q.state === 'practice') return { ...q, state: 'round', seed: nextSeed(q.seed), last: null };
  if (q.state === 'done') return q;
  const seat = win === 0 || win === 1 ? win : -1, won = q.won.map((x, i) => x + (i === seat ? 1 : 0));
  const sum = q.sum.map((x, i) => { const s = stats?.[i] || {}, f = facts?.sides[i] || {}, one = (k) => int(s[k] ?? f[k], 0, 1e6); return { reads: x.reads + one('reads'), perfect: x.perfect + one('perfect'), best: Math.max(x.best, one('best')), supers: x.supers + one('supers') }; });
  const top = facts?.best, best = top && top.dmg > (q.best?.dmg || 0) ? { ...top, round: q.n } : q.best;
  return { ...q, n: q.n + 1, won, sum, best, seed: nextSeed(q.seed), state: won.some((x) => x >= NEED) ? 'done' : 'round', last: { win: seat, say: facts ? decided(q, facts) : '' } };
}
export const winner = (q) => (q.won[0] >= NEED ? 0 : q.won[1] >= NEED ? 1 : -1);
/** the same two again, or each in the other's place. Nobody has to be taught twice */
export const again = (q, seed, ease = q.ease) => newSeries({ way: q.way === 'friend' ? 'two' : q.way, a: q.a, b: q.b, level: q.level, ease, lead: q.lead, few: q.few, stage: q.stage, seed });
/** the same two again, now with everything they have */
export const opened = (q, seed, ease = q.ease) => ({ ...again(q, seed, ease), few: false });
export const swapped = (q, seed, ease = q.ease) => ({ ...again(q, seed, ease), a: q.b, b: q.a });

// ───────────── the computer gives a little ─────────────
/** the chosen strength and how much it gives, as what really sits down opposite. Below the easiest there is only more health for you */
export const opponent = (level, ease) => ({ level: Math.max(0, level - ease), lead: int(ease - level, 0, 2) });
/** two lost series in a row and it gives one step more; every win takes a step back. mem: { ease, lost } */
export function handicap(mem, level, won) {
  const ease = int(mem?.ease, 0, 4), lost = int(mem?.lost, 0, 1);
  if (won) return { ease: Math.max(0, ease - 1), lost: 0 };
  return lost ? { ease: Math.min(level + 2, ease + 1), lost: 0 } : { ease, lost: 1 };
}
/** the one line about it on the setup screen */
export const easeLine = (level, ease) => (!ease ? '' : opponent(level, ease).lead ? 'You start with more health until you win.' : 'It goes easier on you until you win.');
/** somebody to fight: not yourself, and not who it was last time */
export function foeFor(me, last, roll = Math.random()) { const l = KINDS.filter((k) => k !== me && k !== last); return l[Math.min(l.length - 1, Math.floor(roll * l.length))]; }

// ───────────── what happened in a round ─────────────
/** plays the log through once and writes down what is worth a sentence. An opening is everything done to somebody between two moments of being free */
export function factsOf(rep) {
  const s = createMatch(rep), sides = [0, 1].map(() => ({ perfect: 0, best: 0, supers: 0, dealt: 0 })), run = [null, null], f = { sides, best: null, end: null, over: 0, win: -1, turns: rep.log.length, left: [0, 0], max: [0, 0] };
  const note = (e, turn) => {
    if (e.e === 'perfect') sides[e.i].perfect++; else if (e.e === 'super') sides[e.i].supers++;
    if ((e.e !== 'hit' && e.e !== 'slam') || !e.dmg) return; const by = 1 - e.i;
    if (e.e === 'hit' && e.n === 1) run[e.i] = { by, turn, dmg: 0, n: 0 }; const r = run[e.i]; if (!r) return;
    r.dmg += e.dmg; if (e.e === 'hit') r.n++; sides[by].dealt += e.dmg; if (r.dmg > sides[by].best) sides[by].best = r.dmg; if (!f.best || r.dmg > f.best.dmg) f.best = { by, turn: r.turn, dmg: r.dmg };
  };
  const look = (turn) => {
    for (const e of s.ev) {
      note(e, turn); if (e.e !== 'ko') continue;
      const a = s.f[1 - e.i], m = a.st === 'move' && moveDef(a, a.m); // the blow may have come from something thrown earlier: name a move only while it is being done
      f.end = { by: 1 - e.i, move: m && ['strike', 'element', 'super'].includes(m.cat) ? m.name : '', dmg: run[e.i]?.dmg || 0 };
    }
  };
  for (let t = 0; t < rep.log.length && !s.over; t++) { commit(s, rep.log[t]); look(t); let k = 0; do { step(s); look(t); } while (!isOpen(s) && !s.over && ++k < 600); }
  f.over = s.over; f.win = s.win; f.left = s.f.map((x) => Math.max(0, Math.round(x.hp))); f.max = s.f.map((x) => x.maxhp); return f;
}
/** the one line on what decided it. The rarest true thing first */
export function decided(q, f) {
  const w = f.win; if (w !== 0 && w !== 1) return 'Both went down at once, so nobody scores.';
  const you = q.way === 'solo' && w === 0, them = q.way === 'solo' && w === 1, me = you ? 'You' : called(q, w), it = f.end && f.end.by === w ? f.end : null;
  if (f.over === 2) return `Time ran out, and ${you ? 'you' : me} had more health left.`;
  if (!f.sides[1 - w].dealt && f.left[w] === f.max[w]) return you ? 'You were never touched.' : `${me} was never touched.`;
  if (f.left[w] / f.max[w] <= 0.12) return `${me} won it with ${f.left[w]} health left.`;
  if (it && it.dmg >= f.max[1 - w] * 0.45) return `One opening did it: ${it.dmg} damage${it.move ? `, and ${it.move} at the end` : ''}.`;
  if (it?.move) return `${it.move} finished it${them ? ' for ' + me : ''}.`;
  return `${me} ended it in ${f.turns} turns.`;
}
const times = (n) => (n === 1 ? 'once' : n === 2 ? 'twice' : `${n} times`);
/** two or three things worth knowing about a finished series, as sentences */
export function lines(q) {
  const out = [], [a, b] = q.sum, solo = q.way === 'solo', top = a.best >= b.best ? 0 : 1, big = Math.max(a.best, b.best);
  if (solo) { if (a.reads) out.push(`You called it ${times(a.reads)}.`); if (a.best) out.push(`Your best opening: ${a.best}.`); if (a.perfect) out.push(`Perfect guards: ${a.perfect}.`); }
  else {
    const w = a.reads >= b.reads ? 0 : 1, more = q.sum[w].reads, less = q.sum[1 - w].reads;
    if (more) out.push(more === less ? `You both called it ${times(more)}.` : `${called(q, w)} called it ${times(more)}${less ? `, ${called(q, 1 - w)} ${times(less)}` : ''}.`);
    if (big) out.push(`Best opening: ${big}, by ${called(q, top)}.`); const g = a.perfect >= b.perfect ? 0 : 1; if (q.sum[g].perfect) out.push(`Most perfect guards: ${called(q, g)}, ${q.sum[g].perfect}.`);
  }
  if (out.length < 2 && a.supers + b.supers) out.push(solo ? (a.supers ? `You used your super ${times(a.supers)}.` : `It used its super ${times(b.supers)}.`) : `Supers used: ${a.supers + b.supers}.`);
  return out.slice(0, 3);
}
/** the turn a replay starts from so that the biggest opening is about to happen */
export const leadIn = (best) => Math.max(0, (best?.turn | 0) - 2);

/** a series from storage, or null when it makes no sense */
export function cleanSeries(q) {
  if (!q || typeof q !== 'object' || !KINDS.includes(q.a) || !KINDS.includes(q.b) || !Object.hasOwn(PLACE, q.way) || !['practice', 'round', 'done'].includes(q.state)) return null;
  const pair = (l, f) => [0, 1].map((i) => f(Array.isArray(l) ? l[i] : undefined)), won = pair(q.won, (x) => int(x, 0, NEED)), done = won.some((x) => x >= NEED);
  if (done !== (q.state === 'done') || (won[0] >= NEED && won[1] >= NEED)) return null;
  const b = q.best, l = q.last;
  return {
    v: 1, way: q.way, a: q.a, b: q.b, level: int(q.level, 0, 3), ease: int(q.ease, 0, 5), lead: pair(q.lead, (x) => int(x, 0, 2)), few: q.few !== false /* one saved before there was a choice had eight moves */, stage: int(q.stage, -1, 3), seed: int(q.seed, 1, M, 1), n: int(q.n, won[0] + won[1], 999), won,
    sum: pair(q.sum, (x) => ({ reads: int(x?.reads, 0, 1e4), perfect: int(x?.perfect, 0, 1e4), best: int(x?.best, 0, 1e5), supers: int(x?.supers, 0, 1e4) })),
    best: b && Number.isFinite(b.dmg) ? { by: int(b.by, 0, 1), turn: int(b.turn, 0, 6000), dmg: int(b.dmg, 0, 1e5), round: int(b.round, 0, 999) } : null, state: q.state,
    last: l ? { win: int(l.win, -1, 1), say: String(l.say || '').slice(0, 160) } : null,
  };
}
