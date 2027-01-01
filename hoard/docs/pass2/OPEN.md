# Open points, for the jobs at the final lock

Gathered from the agents' last reports. At the lock each goes into the job that fits it (`bin/jobs.py`), or is struck out when mended.

## Land (LAND, a306e66)
- Marks: walk 1: 9, walk 2: 8, walk 3: 7, walk 4: 6, Lodger's round 6 (measured, never looked at).
- Weakest: the gorge below the giant, dark for about 100 blocks.
- The Lodger only circles south of the town, because the river cuts the vale.
- The wagon's lantern does not show as a point of light from the landing on the climb (far lights).
- Not done: puddles.
- Never seen in the game: everything LAND made last (sea stacks, the climb, calmer ground), the lamp before the giant (505 319), the frozen fall, the chalk giant, Hawthorn's hollow in play. Classic beyond walk 1 not looked at.
- Small hidden things not confirmed in any picture: footprints from the lone fir (507 232), toadstool ring (670 550), spring-green oak (757 604).

## Asides (MASON, 598158e)
- Chalk 5 (bare until the giant is drawn); boat, grave, duel 7; the rest 8 to 9. Stills only.
- The dragon under the mere does not read as one animal; the duel's frozen wave is a stepped slab; the middle of the oak's climb is dark and tight, its fungus steps never jumped by hand.

## Light (LIGHT)
- Land after a jump, and the curtain with the HUD hidden: mended, not seen in the game. Water in Saint Orrin's nave: seen in the viewer only. Kiln's new lamps not seen in the game.

## Story (WORD)
- Proved in the game: leaving during the hatching and during the ending, then loading. (Vesper's fall itself was a command.)
- Hawthorn at road 7, four valid bouts (BRAIN): average won in 134 s and died after 118 s; good won in 123 s and died after 52 s. Right as she is. In or against her 27 to 33% of the time (aim under 20%); her stomp does over half of all the harm. Dirge, Kiln and Vesper: no real win yet.

## Co-op (asked for 31 Dec 22:45 UTC; docs/COOP.md)
At the final lock the reading and changing jobs must take it in: one reader per package looks for every place that assumes one player (statics, first player found, pages that belong to the world, time, pauses, scenes, client classes a server would load), with patches; the changing jobs make their own files hold for four. Whatever the PAIR branch has working is merged first, and only if the lone game's tests stay green.

## Foes (BRAIN, e45bec4)
- Bow and staff, average: ogre 3.3 blows begun a bout, 0 deaths of 3, with either; first camp with the staff 8 begun, 1 death of 5; first camp with the bow about 1 begun, nothing lost: still wrong (one perfect arrow took the whole camp; STEEL has changed it, not measured).
- First camp, novice, sword: 54 lost, 16 s, 0 deaths of 10: tame. Leaps and the archer mended since, not measured. The bot never misses and never loses its bearings, so people will find it harder than these numbers.

## Seen by the lead, tour of ffcd202 (Rich, quality 0)
- Drowned village: the water reads as dry sand (LIGHT at it). The great forge is a black sheet (LIGHT at it).
- The giant's gorge (t_giant): murky and cluttered; thin plates of snow seem to hang in the air; the frozen fall reads as a block figure, not as ice.
- The crypt: the stair fills the picture as a dark wall, only the candles at its foot read.

## Asides in the game (ROAM, 07314eb): chalk 8, table 9, supper 8, door 8, oak 9 at the bed, field 8
- Oak: a bough blocked the climb at y 121 to 124, mended, not climbed since. Door: the way back mended, not seen. Table: gift card not seen. Lanterns: lights hardly seen. Duel: the knight's side not seen. The giant turning over not seen.

## What the user said while playing the first preview (31 Dec 23:10 to 23:40 UTC): goes before everything else here
1. Sword could be spam-clicked and never did its three hits. Mended (01d9509, steel ac5b16e, 3a26928): three click speeds with real mouse clicks give 1-2-3. No bot of ours clicks like a person: every new thing one can press must be mashed, tapped and held in a test.
2. "A lot of stuff seems to float." Plants dug from under (test whatGrowsStandsOnSomething), bodies, feet on slabs, folk on steps (BRAIN 9add6ea). Look for more with one's own eyes, everywhere.
3. Menus did not fade. WORD 0882004.
4. Deer glitch, stick, stutter. ROAM 0052ff7. Look at every beast on slopes.
5. Borderless full screen by default. WORD 0882004. Not checkable here on Windows.
6. The fisherman held "a giant stick". Mended. Look at what every other person holds: would one know it at a glance?
7. "Semi-linear but semi-open world rpg": to be settled with them by a few questions.
8. The first fire spell "visually super underwhelming". Cinder Lance rebuilt (241ba61). Hold all other spells against it.
9. "Low hp wolves going all golden, what is this": the cue was not understood. No normal foe has a finisher now (Foe.grand()); finishers only for strong foes, mini-bosses and bosses, and "super high quality" (FLESH at it).
10. "Fighting the dragon/walking around it is very glitchy." WYRM at it (measuring first).
11. "with the finishing blows you seem to be able to stack them to permastun an enemy": nobody may be broken again until it has had its turn, bosses included.
12. "Idk how I feel about the quirkyness of the weapon designs so far", meaning "how they look"; "like 70% grounded, save the weird/strange for rarer things". STEEL 61a8632, 03f03aa. Names and moves stay.
13. "dont touch riftfall": no job may change anything under riftfall/.
14. Every spell had a tenth of its strength and hardly any of its picture until 70c87dc (a field hid the real one). Everything ever measured or judged about spells before that is void: look at all eight again.
15. An outside review they sent (of 2354eb6): spells without a cast behind them, a friend's belongings copied on joining, one record of the country (PAIR at all three); finishers checked on the server (done). "Make the opening hour consistently excellent before expanding further."

## A second outside audit the player sent on 1 January (79 parts marked, 6.9 over all; not played, read and rendered)
Strong: story 8, dragon models 9, weapons' variety 9, terrain 9. Weak: server checks 3, belongings of each player 3, reviving 3, shared story, fights and scenes 4, finisher guidance 5, bows and staves 6, the Sallows 6, the Cold Hearths 6, Vesper 6, balance 6, replaying 6.
Its order: 1. belongings apart from the country's record. 2. Finisher cues, and the server as judge of fights. 3. All four dragons won honestly, start to end. 4. Dark interiors, water, floating things. 5. Bows and staves early on. 6. The jar in the repository is old: bring hoard/download/ up to date.

## 1 January, 00:50 UTC: what is open after the two lists of ideas and the third audit

Taken from the lists: spells that react with each other, thrown foes that hit others, walls and the ground, creeping and the first blow, our dragon finishing what we start, friends who go down and are helped up, louder sets-off between two, skills taken back, a handful of secrets. Left out for good: **any reward for a dodge at the last moment** (the player does not want it; the old one is gone too).

- Dreams (fighting a beaten dragon again) are written and off (`-Dhoard.dreams=true`): never run; the save must live through win, death, leaving and a killed game.
- Our dragon stepping between us and the boss is out: it filled the picture. Local branch only.
- Never seen in a game: two players going down and up; steam, standstill; thrown foes against walls; creeping; the wounded knight; the sleeping ogre in the ribs and both new chests; walking through the fall; the opening of a shut region when its dragon dies; Dirge coming down, Vesper's shake, the roll under Kiln; the dragon's new habits.
- Seen: fire and lightning together on an ogre, the handcart and its goblins, brambles, ice and the dead, Chain, Rime, Starfall, Upthrust, Cinder Lance.
- Sneaking (Left Shift) is taught by one line only.
- A dragon's finishers are old and short next to the new ones; the Wight's candles; the Gatekeeper's arm.
- Hawthorn is milder since 81dabe7, not measured. Nobody has beaten Dirge, Kiln or Vesper by honest play.
- The step at the castle gate (558 108 499) is one and a half high; coffin bearers walk through us; a deer gets stuck at 858 82 632.
- The Three-String Bow may only get one string (`More.bow`); `beacon 6` stands in the lighthouse's wall; `uBones[300]` is too much for some old cards.
- Candlewright burns from the start and is also in the cave behind the fall.

- **No dodge any more (1 January, 00:57: "remove dashing, implement sprinting", "ctrl is a sprint like normal mc").** Left Ctrl or double W sprints, Left Shift sneaks. Never bring back a dash, a dodge roll or moments of being untouchable on foot. Every attack must be avoidable by feet, jump, guard or cover.

## 1 January, 01:28 UTC: what is open at the second lock (preview 4 went out at 01:21 as 215174b; this is newer)

- **The wounded knight has not been seen at his new place** (808.5 534.5 off the wood road). At first somebody with a helmet and a candle sat in the crown of a tree there: `Play.floor` climbed up through boughs. Mended, and after that nobody was there at all. Walk the wood road from 745 524, no teleporting near him. Look at other roadside scenes under trees too.
- Seen with two: down and up both ways, letting go, both down, spells set off together, one chest for both. Mended and never seen with two: roadside foes came twice (`rpg/Woken`). Never with two: handcart, shut regions, sprint and sneak.
- Every red blow can be got out of on foot (`AfootTest`; rings and Vesper are not in it). Bots: camp with a sword 5 of 5, with a bow 4 of 4 and too easy, ogre 6 of 6, Hawthorn 1 of 4. Hawthorn may heal in the middle of a fight: 1769 dealt to her 1300.
- Bow and staff can only guard with the short stave; some fast plain cuts cannot be outrun.
- Our dragon still sits down nine blocks from a fire. Its wing flying home round our view, the dead and the ice giving way, and Kiln with the new numbers: never seen.
- Signs at the two secret places (a light behind the fall, crows over the ribs), the handcart's stall: never seen.
- Our hatchling's head can fill the picture while we are on our knees.

## After "execute" (1 January 2027, preview 5)

All fifteen groups and the four catch-all ones are merged. Looked at in the game: the start, the square, both looks at the mere, the square and the sea, the last beach, the falls,
the Cold Hearths, Saint Orrin's, thirteen kinds of foe, about half a minute each of Hawthorn, Dirge, Kiln and Vesper, the combo under spam clicking, the menu, an old save, a new game.

Not looked at yet:
- Any dragon fight from beginning to end, and the ending.
- Two players in one country after this pass.
- All sounds (there is no sound here).
- The winding stairs, the spells that were remade, the other weapons' blows, the scenes by the road, Six Fires, "Sit until evening".
- Dirge hardly touches somebody who stays behind the pillars. To be tried by hand.
- On the lowest quality the castle is missing from the view at the start.
- With shadows but no smooth shadow samplers the order of the fallbacks is wrong (V4).
