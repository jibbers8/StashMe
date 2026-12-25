# Feel, Quick duels and the first ten minutes

Goal in one line: *a friend who has never seen the game is grinning after one minute, and beating you by luck after fifteen.*

## The shape of a turn
Every turn is a small story in four beats. Each one has a look and a sound, and none of them ever makes you wait twice.
1. **Hold** (planning): the world is held. Quiet, low, still.
2. **Reveal** (0.75 s): both choices slam in from the sides and meet in the middle. If one beats the other the loser cracks: *Strike beats Throw*.
3. **Strike** (time runs): anticipation slows down, contact freezes, release is fast.
4. **Verdict**: who won the exchange, said in two words (*Called it*, *Perfect guard*, *Traded*), then hold again.

## Rules of impact
- Everything is in proportion: a light tap has a spark, a heavy blow has freeze, silhouette, zoom, debris and a number; a knockout has all of it once.
- Direction: sparks, dust, shake and the camera kick go the way the blow goes.
- Contact holds, then lets go: the victim trembles while time is held, and flies stretched along the way when it is let go.
- After the biggest moments there is a beat of stillness. Loud needs quiet.
- Settings are obeyed everywhere: *flashes off* means no full-screen inversion, *calm motion* means no shake, zoom or slide. No more than three full flashes in a second, ever.
- The simulation never changes for the sake of a picture. All of this is presentation.

## Quick duel (`mods.w` contains `quick`)
Short rounds, best of three, about half a minute each for somebody who chooses quickly. This is what *Play* opens, and it has two sizes:
- **Every move** (`w: ['quick', 'all']`), the normal one. Nothing is missing from a fighter: all five tabs, all movement, all guards, high and low. What is left out is what surrounds the moves: nobody is asked anything while being hit or recovering, so there is no Brace, Rupture or Exhale (`LONG`), for the computer either, and no gauges for them. Damage per fighter is `EVERY_HIT`, the share of a life one opening can take `EVERY_CAP`.
- **Just eight** (`w: ['quick']`), for the first fight and for teaching a friend: Step, Guard, Throw, a fast strike, three signature moves, one super (`S.QUICK[kind]`). Any guard stops any strike.

The first version had only the eight. The person playing it missed guarding, moving and aiming at once: cutting moves is not the same as cutting clutter, and only the second was asked for.
- The third blow in a row sets the victim free.
- With eight moves one opening takes at most a third of a life (almost half from Vesk and Ilo, who land fewer), and every point past that counts for less than a third of itself (`QUICK_CAP`). A round is several good ideas, never a single one.
- After turn eight both are short of breath: every blow does half as much again (`QUICK_LATE`, event `late`). Nobody waits a round out.
- They start 160 apart, inside the reach of a long kick, so the first choice already matters.
- Everybody has 200 health (`QUICK_LIFE`), so nobody reads a difference as unfair. How hard each of them hits is the one dial for balance: `node tools/balance.mjs --quick 1`, or `--quick 8` for eight moves.

What a person must be told, all of it:
1. We both choose in secret, then it plays out.
2. Strike beats throw, throw beats guard, guard beats strike.
3. The ghost shows what happens if you guessed them right.
4. Your fighter's one trick.
Anything that needs a fifth sentence is hidden or automatic.

## Interfaces added for this
- `createMatch({ ..., mods: { w: ['quick'], hp } })`. `S.isQuick(s)`, `S.QUICK[kind]` → ids, `S.QUICK_TRICK[kind]` → `{ say, moves: [id, id] }`.
- Match view `options.open: true`: both people see each other's choice while they make it, no curtain, and undo works. For teaching.
- Match view `options.rounds: { need: 2, won: [1, 0], n: 2 }`: round marks under the names. `options.introText`: a line shown as the round begins.
- `onEnd(result)` carries `result.stats = [seat 0, seat 1]`, each `{ reads, perfect, best, supers }`: guesses that came true and paid, perfect guards, most damage in one opening, supers used.
- Match view `options.teach(state)`: a turn with words of its own. It returns `{ title, line, only: [ids] | null, lead: [ids], foe, sign: { kind, text }, acts, guess, pass }`. `foe` lies open on the table, `sign` hangs over their head, `pass` lets time run without a choice. `src/ui/shell/intro.js` is the one user of it.
- Renderer: `R.moment(name, data)` for things the simulation does not know: `'reveal' { i0, i1, win }` and `'called' { i }`. Unknown names do nothing. The entrance of a super starts by itself from the event of the simulation.

## Simpler everywhere: about a fifth less to look at, no move removed
What the person playing asked for: having many moves is fun, the settings and gauges around them are what overwhelms.
- **Aiming is done by hand, on the stage.** Every direction and every place can be dragged where it should go, and so can the height of a wall, a pillar or a trap (`highOf`). Beside the cards stand at most two settings, the ones that cannot be dragged first (`handParams`).
- **Aim for me** (A) works out the settings of one move from where both stand and from your guess about them. Somebody who always wants that chooses it in the menu; the first fight does it by itself (`options.aim: 'auto'`).
- **More** (D) opens every setting, the timeline, Feint and Sway. It remembers whether you like it open.
- **A long list of moves stands in two rows**, so that nearly all of it is in view.
- **Three gauges are always there**: health, Spirit (the super) and the fighter's own element. Breath, Poise and Rupture come into view only when they matter: Breath when a feint or an exhale is possible or it is empty, Poise when a guard is close to breaking, Rupture when it is ready.
- A quick duel shows health, super and the element. Nothing else.

## The first fight (`src/ui/shell/intro.js`)
Somebody who opens the game for the first time sees no title and no menu. They are in a fight, one card is on the table, and pressing it lands a burning kick.
Every beat gives the answer a face before it gives it a name: a sign over Dolmen's head shows what is coming, and only the two or three cards that matter are there.
1. *You go first.* One card. The first press always lands.
2. *They cannot answer yet.* Hitting somebody who is still reeling.
3. *Dolmen is about to strike.* Guard stops a strike.
4. *Now Dolmen is guarding.* Step up, then throw.
5. *They want to throw you back.* A strike beats a throw.
6. *Now they hide it.* The sign shows a question mark. This is the game.
7. *You read them. Now finish it.* Every card is there, the super is full, and Dolmen is out of breath.
A wrong answer costs a little health and gets a reason. Nobody can lose before the last beat, and nobody can win early. `test/intro.test.mjs` plays it well and plays it at random.
