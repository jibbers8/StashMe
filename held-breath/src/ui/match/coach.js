// One short line at the right moment, never more than one a turn: what a gauge is for the first time it matters (once per
// browser), and a handful of tips in somebody's first two fights. It only reads the state; saying it is up to index.js.
import * as S from '../../sim/index.js';
import { gist, plain } from './words.js';

// c: {s, f, o, gap, lead (how much sooner you start), them, last (their last move), move (the one selected now)}
const TIPS = [
  ['commit', (c) => c.s.turn === 0, () => 'Pick a move below, then press Commit. They cannot see your choice.'],
  ['ghosts', (c) => c.s.turn > 0, () => 'The pale figures show what happens if they use the move named below. Press Change to try another.'],
  ['ring', (c) => c.s.turn > 1, () => 'Strikes beat throws, throws beat guard, guard beats strikes. The triangle shows yours.'],
  ['guards', (c) => c.o.st === 'block' || (c.last && c.last.guard), (c) => `${c.them} likes to guard. A throw goes straight through it.`],
  ['behind', (c) => c.lead <= -5 && c.gap < 170 && c.f.st !== 'hit', (c) => `${c.them} starts first. A guard or a very fast move is safer than a slow one.`],
  ['ahead', (c) => c.lead >= 8, (c) => `You start long before ${c.them}. Now a slower, stronger move has time to land.`],
  ['aim', (c) => c.move && c.move.params.some((q) => q.type === 'aim' || q.spot), (c) => (c.hand ? 'Drag anywhere on the stage to aim. The dots show where everybody ends up.' : 'Moves aim themselves. Aiming by hand is in the menu, if you would rather.')],
  ['far', (c) => c.gap > 260, () => 'Too far away for most strikes. Step closer first.'],
];
// what each fighter's own gauges are for; one that is not listed here is explained by the start of its own hint
const GAUGE = {
  foot: 'Footing grows when you act with both feet planted. Boulders and plates cost it.', plates: 'Each plate soaks up one hit. Throws ignore them.',
  flame: 'Flame pays for attacks. Moving brings a little back, Bellows much more.', rush: 'Rush: attack after attack, each one harder and faster.', volt: 'Charge is lightning held in the body. When it is full, Skyfork is ready.',
  pool: 'Pool is your water. What you throw lies about until you draw it back in.', tail: 'Tailwind: the faster you move, the harder your next move hits.', lanes: 'Lanes are streams of wind you have laid, three at most.',
};
/** the next thing worth saying, or null: {id, text, gauge}. seen: ids already said. tips: is this one of the first fights? */
export function coach(c, seen, tips) {
  const f = c.f, G = (S.FIGHTERS[f.kind].gauges ? S.FIGHTERS[f.kind].gauges(c.s, f) : []) || [], t = tips && TIPS.find(([id, when]) => !seen[id] && when(c));
  if (t && c.s.turn < 3) return { id: t[0], text: t[2](c) }; // the first three turns belong to the controls
  const notes = [['g:rupture', f.rupture >= S.C.RUPTURE, 'Rupture is ready: once, while you are being hit, it throws them off you.', 'rupture'],
    ['g:spirit', f.spirit >= 100, c.s.mods?.q ? (c.s.mods.all ? 'A super is ready. They are behind the last tab.' : 'Your super is ready. It is the last card.') : 'A block of Spirit is full. It pays for a move from Supers.', 'spirit'],
    ['g:breath', f.breath < 2 && !c.s.mods?.q, 'Breath pays for feints and for cutting a recovery short. It comes back slowly.', 'breath'],
    ...G.map((g, k) => ['g:' + f.kind + g.id, k ? g.kind === 'text' || g.v > 0 : c.s.turn > 3, GAUGE[g.id] || `${g.label}: ${gist(plain(g.hint || ''))}`, g.id])];
  const g = notes.find((q) => q[1] && !seen[q[0]]); if (g) return { id: g[0], text: g[2], gauge: g[3] };
  return t ? { id: t[0], text: t[2](c) } : null;
}
