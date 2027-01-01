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
