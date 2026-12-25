// The first fight: whoever plays it, however badly, is taught the five things and gets to the end.
import test from 'node:test';
import assert from 'node:assert/strict';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';
import { think } from '../src/ai/index.js';
import { makeRng } from '../src/ai/util.js';
import { createIntro, scene, MATCH, STAGES } from '../src/ui/shell/intro.js';

async function play(pick, seed, max = 90) {
  const s = S.createMatch(MATCH), I = createIntro(), rng = makeRng(seed), said = []; scene(s); let n = 0, presses = 0;
  while (!s.over && n++ < max) {
    const free = (i) => /free|feint/.test(S.modeOf(s, s.f[i])), T = free(0) ? I.plan(s) : null; let a = null;
    if (T?.pass) a = T.pass; else if (T) {
      const ids = (T.only || S.QUICK.fire).filter((id) => !S.why(s, 0, id)); assert.ok(ids.length, 'something to press: ' + T.title); for (const id of T.lead) assert.ok((T.only || S.QUICK.fire).includes(id), 'the card pointed at is on the table'); if (T.lead.length && T.stage !== 'end') assert.ok(ids.includes(T.lead[0]), T.title + ': ' + T.lead[0] + ' can be used');
      const id = pick(T, ids, rng); presses++; said.push(T); a = { m: id, p: { ...S.defaults(s, 0, id), ...T.acts?.[id] }, dx: 0, dy: 0, fe: 0 };
    }
    const b = free(1) ? I.foe(s) || await think(S.clone(s), 1, { level: 0 }) : null, events = []; const used = S.playTurn(s, [a, b], (q) => { for (const e of q.ev) events.push({ ...e }); });
    if (T) I.heard({ used: [a, b], events, state: s, u: used });
  }
  return { s, I, said, presses };
}
const good = (T, ids) => T.lead.find((id) => ids.includes(id)) || (ids.includes('guard') ? 'guard' : ids[0]);

test('somebody who does what they are told learns all five things and wins with a super', async () => {
  const { s, I, said, presses } = await play(good, 1); assert.deepEqual(I.seen, STAGES.slice(0, -1)); assert.equal(s.win, 0); assert.ok(presses <= 11, presses + ' choices'); assert.equal(said.at(-1).lead[0], 'f_crown');
  assert.ok(said[0].only.length === 1, 'the first choice is a single card'); for (const T of said) { assert.ok(T.title.length <= 32 && T.line.length <= 76, T.title + ' / ' + T.line); assert.ok(!T.only || T.only.length <= 3); }
});
test('somebody who presses anything still gets through it, and is never beaten before the end', async () => {
  let through = 0; for (let seed = 1; seed <= 8; seed++) { const { s, I, said } = await play((T, ids, rng) => ids[Math.floor(rng() * ids.length)], seed); if (s.over && s.win === 1) assert.equal(I.stage, 'end', 'lost before the end'); through += I.seen.length === 5; assert.ok(said.length > 5); }
  assert.ok(through >= 6, `${through} of 8 saw everything`);
});
test('a wrong answer is answered with a reason, not with the same words again', async () => {
  const { said } = await play((T, ids) => (/about to strike/.test(T.title) && said0++ < 1 ? 'f_lance' : good(T, ids)), 2), again = said.filter((T) => T.stage === 'guard'); assert.ok(again.some((T) => T.missed && /Guard/.test(T.line)), again.map((T) => T.line).join(' | '));
});
let said0 = 0;
