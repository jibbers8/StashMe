// What lasts between climbs: records per fighter, people you have beaten, colours and harder climbs earned, and the run under way.
//   { v, by: { kind: { tries, wins, best, tier, turns } }, met: [ids beaten], run }
//   best: most bouts won in one climb; tier: hardest climb finished + 1; turns: fewest turns for a whole climb
import { read, write } from './store.js';
import { KINDS, nameOf } from './words.js';
import { RIVALS, LOOKS, rival } from './rivals.js';
import { BOUTS, GATE, TIERS, cleanRun } from './run.js';

const NAME = 'climb', whole = (x, max) => (Number.isFinite(x) && x > 0 ? Math.min(max, Math.floor(x)) : 0);
const page = (q) => ({ tries: whole(q?.tries, 1e6), wins: whole(q?.wins, 1e6), best: whole(q?.best, BOUTS), tier: whole(q?.tier, TIERS.length), turns: whole(q?.turns, 1e5) });
export function cleanProgress(q) {
  const by = {}; for (const k of KINDS) by[k] = page(q && typeof q === 'object' && q.by ? q.by[k] : null);
  return { v: 1, by, met: RIVALS.filter((r) => Array.isArray(q?.met) && q.met.includes(r.id)).map((r) => r.id), run: cleanRun(q?.run) };
}
export const load = () => cleanProgress(read(NAME, null));
/** false when the browser keeps nothing: then it lasts until the page is closed */
export const save = (p) => write(NAME, p);
export const keeps = () => { const k = 'probe'; if (!write(k, 1)) return false; try { localStorage.removeItem('held-breath/1/' + k); } catch { /* it just accepted a write */ } return true; };

// ───────────── what has been earned ─────────────
/** the hardest climb open to you; finishing one with anybody opens the next for everybody */
export const openTier = (p) => Math.min(TIERS.length - 1, Math.max(...KINDS.map((k) => p.by[k].tier)));
export const LOOK_FOR = ['', 'Win four bouts in one climb', 'Finish a climb', `Finish \u201c${TIERS[3].name}\u201d or harder`];
export const hasLook = (p, k, n) => n === 0 || (n === 1 && p.by[k].best > GATE) || (n === 2 && p.by[k].wins > 0) || (n === 3 && p.by[k].tier > 3);
export const looksOf = (p, k) => LOOKS[k].map((name, n) => ({ n, name, open: hasLook(p, k, n), how: LOOK_FOR[n] }));
/** the next thing this fighter can earn, in words, so that there is always one */
export function nextGoal(p, k) {
  const q = p.by[k], me = nameOf(k);
  if (!hasLook(p, k, 1)) return `Win four bouts in one climb with ${me} to earn the ${LOOKS[k][1]} colours.${q.best ? ` Your best so far is ${q.best}.` : ''}`;
  if (!hasLook(p, k, 2)) return `Reach the top with ${me} to earn the ${LOOKS[k][2]} colours${openTier(p) ? '' : ' and open the first harder climb'}.`;
  const open = openTier(p); if (Math.max(...KINDS.map((x) => p.by[x].tier)) <= open) return `Finish \u201c${TIERS[open].name}\u201d with anybody to ${open < TIERS.length - 1 ? `open \u201c${TIERS[open + 1].name}\u201d` : 'complete the hardest climb there is'}${!hasLook(p, k, 3) && open >= 3 ? `. With ${me} it also earns the ${LOOKS[k][3]} colours` : ''}.`;
  if (!hasLook(p, k, 3)) return `Finish \u201c${TIERS[3].name}\u201d or harder with ${me} to earn the ${LOOKS[k][3]} colours.`;
  if (q.tier < TIERS.length) return `Take ${me} up \u201c${TIERS[q.tier].name}\u201d. Hardest so far: \u201c${TIERS[q.tier - 1].name}\u201d.`;
  if (p.met.length < RIVALS.length) return `${RIVALS.length - p.met.length} people on the mountain have yet to lose to you.`;
  return `Fewest turns to the top with ${me}: ${q.turns}. Do it in fewer.`;
}
/** writes the result of a bout into the records. run: the run after it, foe: who it was against. Returns [new progress, what is new] */
export function record(p, run, foe, won) {
  const q = cleanProgress(p), was = q.by[run.kind], news = [], next = { ...q, by: { ...q.by, [run.kind]: { ...was } }, run }, m = next.by[run.kind];
  if (won && foe && !q.met.includes(foe)) { next.met = RIVALS.filter((r) => r.id === foe || q.met.includes(r.id)).map((r) => r.id); news.push({ t: 'rival', id: foe, say: `${rival(foe).name} will now fight you in a single match.` }); }
  m.best = Math.max(m.best, run.at); if (run.state === 'lost' || run.state === 'done') m.tries++;
  if (run.state === 'done') { m.wins++; m.tier = Math.max(m.tier, run.tier + 1); m.turns = m.turns ? Math.min(m.turns, run.turns) : run.turns; }
  for (const n of [1, 2, 3]) if (hasLook(next, run.kind, n) && !hasLook(q, run.kind, n)) news.push({ t: 'look', n, say: `${nameOf(run.kind)} can wear ${LOOKS[run.kind][n]}.` });
  if (openTier(next) > openTier(q)) news.push({ t: 'tier', n: openTier(next), say: `A harder climb is open: \u201c${TIERS[openTier(next)].name}\u201d. ${TIERS[openTier(next)].rule}` });
  return [next, news];
}

// ───────────── the progress code: HBC1- and about sixty characters ─────────────
// Numbers as 7-bit groups, then two bytes of checksum, all in base64url. Teachings and people go by their place in a list, so both
// lists may only grow at the end.
export const TAUGHT = ['cut', 'bounce', 'onemore', 'firstword', 'answer', 'emptyhand', 'takeback', 'longfall', 'lungs', 'getup', 'e_pair', 'e_roots', 'e_spite', 'e_heavy', 'w_grip', 'w_home', 'w_current', 'w_drink', 'f_spark', 'f_walk', 'f_roll', 'f_scorch', 'a_keep', 'a_pass', 'a_loft', 'a_stay'];
const STATES = ['card', 'choose', 'lost', 'done'], HEAD = 'HBC1-';
const sum = (b) => { let h = 0x811c9dc5; for (const x of b) h = Math.imul(h ^ x, 0x01000193) >>> 0; return (h ^ (h >>> 16)) & 0xffff; };
export function toCode(p) {
  const b = [], put = (n) => { n = Math.max(0, Math.floor(n)); while (n > 127) { b.push((n % 128) | 128); n = Math.floor(n / 128); } b.push(n); };
  for (const k of KINDS) for (const f of ['tries', 'wins', 'best', 'tier', 'turns']) put(p.by[k][f]);
  put(RIVALS.reduce((n, r, i) => n + (p.met.includes(r.id) ? 2 ** i : 0), 0)); const r = p.run; put(r && r.state !== 'lost' && r.state !== 'done' ? 1 : 0);
  if (b[b.length - 1]) { put(r.seed); put(KINDS.indexOf(r.kind)); for (const f of ['look', 'tier', 'at', 'hp', 'max', 'turns', 'ticks', 'tries']) put(r[f]); put(STATES.indexOf(r.state)); put(r.took.length); for (const id of r.took) put(TAUGHT.indexOf(id)); }
  const c = sum(b); b.push(c >> 8, c & 255); return HEAD + btoa(String.fromCharCode(...b)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
/** reads a code, whatever a messenger wrapped around it. Throws a sentence a person can act on */
export function fromCode(text) {
  const t = String(text ?? '').replace(/\s+/g, ''), m = /HBC(\d+)-([\w-]{12,400})/.exec(t);
  if (!m) throw new Error('That does not look like a progress code. It starts with HBC1- and is copied from this page.'); if (m[1] !== '1') throw new Error('This code comes from a newer version of the game. Reload the page and try again.');
  let b; try { b = [...atob(m[2].replace(/-/g, '+').replace(/_/g, '/'))].map((c) => c.charCodeAt(0)); } catch { b = [0, 0, 0]; }
  const tail = b.splice(-2); if (((tail[0] << 8) | tail[1]) !== sum(b)) throw new Error('This code is damaged: some of it is missing or changed. Copy the whole line again.');
  let i = 0; const get = () => { let n = 0, f = 1, x; do { x = b[i++] ?? 0; n += (x & 127) * f; f *= 128; } while (x & 128 && f < 2 ** 50); return n; };
  const q = { by: {}, met: [], run: null }; for (const k of KINDS) { q.by[k] = {}; for (const f of ['tries', 'wins', 'best', 'tier', 'turns']) q.by[k][f] = get(); }
  const mask = get(); q.met = RIVALS.filter((r, n) => Math.floor(mask / 2 ** n) % 2 === 1).map((r) => r.id);
  if (get()) { const r = { seed: get(), kind: KINDS[get()] }; for (const f of ['look', 'tier', 'at', 'hp', 'max', 'turns', 'ticks', 'tries']) r[f] = get(); r.state = STATES[get()]; r.took = Array.from({ length: Math.min(20, get()) }, () => TAUGHT[get()]); q.run = r; }
  return cleanProgress(q);
}
/** two records become one and nothing is lost. A climb under way here stays; otherwise the one from the code goes on */
export function merge(here, there) {
  const by = {}; for (const k of KINDS) { const a = here.by[k], b = there.by[k]; by[k] = { tries: Math.max(a.tries, b.tries), wins: Math.max(a.wins, b.wins), best: Math.max(a.best, b.best), tier: Math.max(a.tier, b.tier), turns: Math.min(a.turns || Infinity, b.turns || Infinity) }; if (by[k].turns === Infinity) by[k].turns = 0; }
  const live = (r) => r && r.state !== 'lost' && r.state !== 'done'; return cleanProgress({ by, met: [...here.met, ...there.met], run: live(here.run) ? here.run : live(there.run) ? there.run : null });
}
export { rival };
