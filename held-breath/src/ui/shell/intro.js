// The first fight anybody plays. It is a real one, on the real rules, against somebody who shows their choice, and then stops showing it.
// Five things are said, each at the moment it is needed, each with only the cards that matter on the table:
//   hit them · guard stops a strike · a throw goes through a guard · a strike beats a throw · now they hide it, so guess
// and then every card is there and the fight is finished for real.
// No page here: this file is what happens and why, src/ui/shell/first.js puts it on the screen, test/intro.test.mjs plays it.
import * as S from '../../sim/index.js';
import { toIdle } from '../../sim/engine.js';

export const MATCH = { a: 'fire', b: 'earth', seed: 3, stage: 2, mods: { w: ['quick'] } };
export const STAGES = ['hit', 'guard', 'throw', 'strike', 'guess', 'end'];
const LIFE = 520, act = (s, i, m, p = {}) => ({ m, p: { ...S.defaults(s, i, m), ...p }, dx: 0, dy: 0, fe: 0 });
const gapOf = (s) => Math.abs(s.f[0].x - s.f[1].x), them = 'Dolmen';

/** where the fight begins: close enough that the very first press lands */
export function scene(s) { s.f[0].x = -72; s.f[1].x = 72; s.f[1].hp = s.f[1].maxhp = LIFE; for (const f of s.f) f.spirit = 0; s.mods.x.calm = 1; }

/** what a card would do right now if they do what we think: how hard it hits, and whether it hurts us */
function tryOut(s, mine, theirs) { const q = S.clone(s), hp = s.f.map((f) => f.hp); S.playTurn(q, [mine, theirs]); for (let n = 0; n < 40 && !q.over && q.f[1].st === 'held'; n++) S.step(q); return { dealt: hp[1] - q.f[1].hp, taken: hp[0] - q.f[0].hp }; }

export function createIntro() {
  let k = 0, missed = '', turn = -1, card = null, tries = 0, combo = false, more = 1, foe = null, last = 0; const seen = [];
  const reach = (s, ids, theirs) => ids.filter((id) => !S.why(s, 0, id)).map((id) => ({ id, ...tryOut(s, act(s, 0, id), theirs) })).sort((a, b) => b.dealt - a.dealt);
  /** everything about this turn: the words, the cards, what they do */
  function plan(s) {
    if (s.turn === turn && card) return card;
    turn = s.turn; combo = false; const f = s.f[0], o = s.f[1], gap = gapOf(s), step = STAGES[k];
    if (step !== 'end') { if (f.hp < f.maxhp * 0.45) f.hp = f.maxhp; f.res.flame = Math.max(f.res.flame ?? 0, 4); if (o.hp < 90) o.hp = 90; } // nobody loses the lesson, and nobody wins it early
    const reeling = (o.st === 'hit' || o.st === 'down' || o.st === 'held') && o.hp > 0; if (step !== 'end' && !reeling && !/free|feint/.test(S.modeOf(s, o))) { toIdle(o); o.stun = 0; o.q = null; } // the lesson waits for both to be ready
    const keep = { m: 'keep', p: {}, dx: 0, dy: 0, fe: 0 }, out = (q) => (card = { stage: step, foe, ...q, line: missed || q.line, missed: !!missed });
    /** nothing to choose: time runs on, and they do this meanwhile */
    const pass = (theirs, n) => { foe = theirs; combo = true; return out({ pass: act(s, 0, 'wait', { n }), title: '', line: '' }); };
    // they are still reeling: once, that is worth a turn of its own, because it is the best feeling in the game
    if (reeling && step !== 'hit' && (step === 'end' || !more)) { if (step !== 'end') return pass(keep, 20); }
    if (reeling && step !== 'hit' && (more || step === 'end')) {
      const L = reach(s, ['f_lance', 'f_scythe', 'f_flint', ...(step === 'end' ? ['f_crown'] : [])], keep).filter((q) => q.dealt > 12);
      if (L.length) { combo = true; more = 0; foe = keep; missed = ''; return out({ title: 'They cannot answer yet', line: 'Hit them again while they are off their feet.', only: L.slice(0, 3).map((q) => q.id), lead: [L[0].id], sign: { text: 'Off balance' } }); }
      if (step !== 'end') return pass(keep, 20);
    }
    const near = gap <= 60, walk = { step: { d: Math.max(20, Math.min(190, Math.round(gap - 44))) } }, closer = (to) => pass(act(s, 1, 'step', { d: Math.max(20, Math.min(150, Math.round(gap - to))) }), 16);
    if (step === 'hit') { foe = act(s, 1, 'wait', { n: 30 }); const ok = reach(s, ['f_lance'], foe)[0]?.dealt > 0; return out({ title: ok ? 'You go first' : 'Step in', line: ok ? 'Time is stopped until you choose. Press Commit.' : 'Get close, then kick.', only: ok ? ['f_lance'] : ['f_lance', 'step'], lead: [ok ? 'f_lance' : 'step'], sign: { text: 'Not ready' } }); }
    if (step === 'guard') { if (gap > 92) return closer(74); foe = act(s, 1, 'e_gravel'); return out({ title: `${them} is about to strike`, line: 'You can see it coming. Guard stops any strike.', only: ['f_lance', 'guard'], lead: ['guard'], sign: { kind: 'strike', text: 'Strike' } }); }
    if (step === 'throw') { if (gap > 150) return closer(110); foe = act(s, 1, 'guard'); return near ? out({ title: `Now ${them} is guarding`, line: 'A throw goes straight through a guard.', only: ['f_lance', 'guard', 'grab'], lead: ['grab'], sign: { kind: 'guard', text: 'Guard' } }) : out({ title: `Now ${them} is guarding`, line: 'Strikes will not do. Step up to them first.', only: ['f_lance', 'guard', 'step'], acts: walk, lead: ['step'], sign: { kind: 'guard', text: 'Guard' } }); }
    if (step === 'strike') { if (gap > 88) return closer(74); foe = act(s, 1, 'grab'); const L = reach(s, ['f_flint', 'f_lance'], foe).filter((q) => q.dealt > 0 && !q.taken); return out({ title: 'They want to throw you back', line: 'A quick strike beats a throw.', only: [(L[0] || { id: 'f_flint' }).id, 'guard', 'grab'], lead: [(L[0] || { id: 'f_flint' }).id], sign: { kind: 'throw', text: 'Throw' } }); }
    if (step === 'guess') {
      if (gap > 92) return closer(70); foe = act(s, 1, 'e_gravel');
      return { ...out({ title: 'Now they hide it', line: tries ? 'They are losing and in a hurry. What would you do?' : 'They have just been hit, and they want to hit back. What do you do?', only: ['f_flint', 'guard', 'grab'], lead: tries > 1 ? ['guard'] : [], sign: { text: '?' } }), foe: null, guess: [foe, act(s, 1, 'guard'), act(s, 1, 'grab')] };
    }
    const sup = !S.why(s, 0, 'f_crown');
    if (!last++) { // the first moment of the end is theirs to enjoy: a full super against somebody who has nothing left
      f.hp = f.maxhp; f.spirit = Math.max(f.spirit, 200); if (!/free|feint/.test(S.modeOf(s, o))) { toIdle(o); o.stun = 0; }
      if (gap > 140) { last = 0; return closer(110); }
      foe = act(s, 1, 'wait', { n: 30 }); return out({ title: 'You read them. Now finish it', line: 'Every card you have is here, and your super is ready.', only: null, lead: ['f_crown'], sign: { text: 'Out of breath' } });
    }
    foe = null; return out({ title: 'Finish it', line: 'From here on nobody helps either of you. Guess, choose, commit.', only: null, lead: sup ? ['f_crown'] : [], sign: { text: '?' } });
  }
  /** after a turn: what was learned. Returns the stage that was just finished, or '' */
  function heard({ used, events }) {
    if (combo) { combo = false; card = null; return ''; }
    const is = (n, i) => events.some((e) => e.e === n && e.i === i), hit = is('hit', 1), hurt = is('hit', 0), stopped = is('block', 0) || is('perfect', 0), mine = used[0]?.m, step = STAGES[k]; let ok = false; missed = ''; card = null;
    if (step === 'hit') ok = hit;
    else if (step === 'guard') { ok = stopped; if (!ok) missed = hurt ? 'Their strike came first. Try Guard this time.' : ''; }
    else if (step === 'throw') { ok = mine === 'grab' && hit; if (!ok && is('perfect', 1)) missed = 'Their guard stopped it. A throw goes through.'; }
    else if (step === 'strike') { ok = hit && !hurt; if (!ok && hurt) missed = 'They got hold of you. Strike first this time.'; }
    else if (step === 'guess') { ok = stopped || (hit && !hurt); tries++; if (!ok) missed = hurt ? 'They struck. Guard would have stopped it. Again: what now?' : ''; }
    if (ok) { more = step === 'hit' || step === 'throw' ? 1 : 0; seen.push(step); k = Math.min(k + 1, STAGES.length - 1); missed = ''; return step; } return '';
  }
  return { plan, heard, /** their choice for this turn; null: let the computer think for itself */
    foe(s) { if (!/free|feint/.test(S.modeOf(s, s.f[0])) && STAGES[k] !== 'end') return act(s, 1, 'wait', { n: 30 }); plan(s); return foe; }, // nobody hits somebody who has nothing to say about it
    get stage() { return STAGES[k]; }, get seen() { return seen; } };
}
