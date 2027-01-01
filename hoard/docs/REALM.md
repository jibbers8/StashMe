# The realm

The player, 1 January 2027: dragons as the core are "very meh", "I like them but just as one part of a fantasy world"; "don't throw away the shit you built, just integrate it somewhere else. I want it to just feel like an expensive fantasy world, kind of game of thrones style but more fantasy." On this plan: **"Build it."**
Take the feeling (powers who want things, loyalty, betrayal, old magic, choices that cost) and no name, house, place, phrase, emblem or plot of that work or any other.

## What is true, and who knows it
Eleven years ago Prince Alder, the Queen's only child, rode west and said he would be **home before dark**. He was late. Queen Maud asked Ambrose Tull, who had once made an afternoon last ten minutes longer for her birthday, to hold the light until her son was home. Ambrose sang to Vesper, and Vesper, who is old and simple and loves the sun, wound herself round it and has not let go.
The Queen told the country that a monster had done it, and sent forty knights to kill the monster. They were really sent to fetch her son. He would not come: out there, in light that does not end, nobody ages and nobody is lost. He calls himself **Amaranth** now, and the people round him the Gilded. None of them would live through a dawn.
Everybody else has grown used to the evening and made a living of it. That is why nobody has ended it.
Who knows: Maud and Ambrose, all of it. Dame Orla, that the prince is alive. Chancellor Pell, that the accounts do not add up. The player finds it out piece by piece, and the last piece from Maud herself on the night of the siege.

An old law: **whoever a dragon wakes for may sit in the high seat.** Nobody has needed it in three hundred years. Sir Osric was bringing an egg home from the Downs. Somebody at the Queen's table told somebody else which road.

## The powers
Names, colours and words are in `rpg/House.java`; use them from there.

| | Arms | Holds | Leans on | Its face |
|---|---|---|---|---|
| **The Crown**, Highwick | a gold candle on deep blue | the throne and four thousand candles | our dragon, in secret | Queen Maud; Chancellor Pell; Ambrose; **Dame Orla** |
| **House Marrow**, Kilnhall | a white hammer on black and ember red | the last fire and the best steel. Whoever kneels is warm | **Kiln**, chained under the hall for a furnace | **Lord Hald Marrow**, a giant's son. His half-sister is our smith, whom he put out in the snow for asking about the chains: *Marrow is not a first name. It is a house.* His daughter **Runa** keeps the door |
| **House Fenn**, the Sallows | a silver eel on reed green | every one of the country's dead | **Dirge**: he gave her the drowned, and she gives him back whoever he asks for | **Lord Edric Fenn**, drowned nine years and still holding court |
| **The Gilded**, the Westering | a half sun without rays, gold on bone white | the light. They do not age while it lasts | **Vesper**, whom they pray to | **Amaranth**, who was Prince Alder |
| **The Leavings**, Rustwood | a rust-red coat turned inside out | the roads | goblin clans, by the week | **Captain Wat Sorrel**, who walked off the wall with sixty soldiers the third winter nobody paid them |

**Hawthorn** belongs to nobody. She is older than all of them, and the wood is hers. She is the great hunt: never asked for, and the country is green for it.

## How it plays: five acts
Quest ids are in code letters. `road` stays as it is known.
1. **`road` The Evening Road.** As now: the wagon, the goblins, the egg, the vale, the castle, the hatching. New: among the goblins' arrows one good bolt with blue feathers (`item.bolt`): castle work. Sir Osric was killed by somebody who knew him. The Queen hears it at the table with her council sitting there: Pell, Ambrose, Orla. Orla, who taught Osric, takes one's side at once, and teaches one to fight.
2. **`coat` A Coat Turned Inside Out.** Into the Rustwood after whoever shot the bolt. The caravan, the old soldiers who let one through or do not, Sorrel's hold (`seat sorrel`). **Sorrel** fights dirty. Beaten, he tells: he was paid in new candles, by somebody in the castle, and never saw a face. He had safe-conducts from both lords in his box: an eel ring and a hammer token. **Choice: the Queen's rope or the Queen's pay** (`sorrel.hanged` / `sorrel.spared`). Both roads, north and south, are open from here, in either order.
3. **`fire` The Price of Fire** (north). The smith's name. The Giants' Stair; Garrick, who got out. Runa at the doors: her father's hall is warm, three hundred people live by it, and she cannot sleep for the sound under the floor. One may kneel, or not. **Lord Hald** in his hall (`seat hald`). When he falls the furnace doors stand open, and **Kiln** comes up on his chains, mad with eleven years of it. **Choice, when he is down: the last blow or the chains** (`kiln.slain` / `kiln.loose`). Either way the fire goes home and the beacons light.
   **`dead` The Lord Under the Water** (south). Osk, the queue, Sir Osric in it, who saw the bolt's feathers too and is too polite to guess. The sexton. **Lord Fenn's** court under the drowned village (`seat fenn`): every courtier dead, everybody very civil. He offers one anybody one has lost. He has the organ pipe. Then Saint Orrin's, the organ, **Dirge**. The forty stand there. **Choice: let them go, or ask them to stand one more night for the Queen** (`dead.freed` / `dead.sworn`). The rest of the dead go in any case.
   The first of the two that one does is a little easier than the second, whichever it is.
4. **`siege` Home Before Dark.** Two powers have fallen, and the third comes. The Queen's table: where does one put whom? She tells what she did. Then the Gilded, on the causeway, with everybody one has won beside one on the wall: Sorrel's bows, Runa's hammers, forty dead knights, Kiln overhead. Causeway, gate, court. The gate does not break. **Somebody opens it.** In the great hall, before the empty throne, **Dame Orla**: she trained the boy; he is the heir; she was the one left behind, and he has promised her nobody is ever lost again. She limps, she will not be pitied, and she is the best sword in the country. Pell, whom everybody took for the traitor, held the inner door with a fire iron. If the forty are there they will not draw on her, and she cannot look at them.
5. **`sun` As Far West As There Is.** Hob at the light. The Evenhall on the cliffs (`seat amaranth`), the beach, **Amaranth**, who is not cruel and is very tired of being right. He asks whether his mother is well. Then on one's own dragon to the sun, and **Vesper**. The dark, the stars, the morning.
   Home: **tell Maud the truth of how he died, or a kindness** (`prince.truth` / `prince.kind`), and then the seat. The dragon woke for one. **Take it, leave it to her, or leave it empty** (`crown.mine` / `crown.maud` / `crown.none`). One sits, or stands, and it is light.

**`hunt` What Sleeps Under Old Sorrow** (side, open from act two): Hawthorn.

Our dragon grows when Sorrel is beaten (wolfhound), and with each of Kiln and Dirge (to ride, to fly). Killing Hawthorn gives her reward and the spring, not an age.

Every choice is seen afterwards: who stands on the wall, what flies over the mountains, who talks to one in the inn, which banners hang, what the last page says. Nothing anybody chooses shuts a fight, a weapon or the ending off.

## The names things have in the code
- Foes (`rpg/Foe.java`): `sorrel`, `hald`, `fenn`, `orla`, `amaranth`. `Beaten.LORDS`. When one is down: `Deeds.FELLED`, which; the tale raises `felled.<who>`, and a quest step may wait for `felled <who>`.
- Marks (`engine/land/build/Realm.java` puts stand-ins down; whoever builds the place moves them): `seat <who>` the middle of the floor they fight on, size its radius, yaw the way they look; `door <sorrel|fenn|evenhall|court>`; `throne`; `council 1..5` the chairs at the Queen's table; `siege way 1..3` where the enemy comes from on the causeway, in the court, in the hall; `siege post 1..12` where our side stands.
- Choices: the flags above.
- Roads: the brambles round the Sallows part for the eel ring, and what stands across the mountain road lets the hammer token by: both from `felled.sorrel`. The Westering is shut by light until `done:siege`.

## How it should feel
- **Weight.** People here have been cold and hungry for eleven years and want things. Say less. Somebody is always lying a little. Wit stays, because frightened people are funny, but a joke never lets the air out of a scene: at a deathbed, a judgement or a betrayal nobody is droll. The small folk may stay as odd as they are.
- **Everybody is right, from where they stand.** Hald keeps three hundred people warm. Fenn gives widows their husbands back on Thursdays. Sorrel fed sixty men. Orla was lonely. Amaranth has abolished death. Give each their best argument, in their own mouth, before the fight and not after it.
- **Expensive.** Halls with height, cloth, smoke and hundreds of lights; lords who stand up from a throne; armies seen from a wall. The camera knows where the face is. Silence before the music.
- **More fantasy, not less**: giants' bones in the roof beams, a court that breathes water, soldiers who cannot get old, a dragon under the floor.
- **A lord is not a big soldier.** Each of the five fights asks something of its own and looks like nobody else, and is fair: read from the body, never from a circle on the floor. Three acts, and something in the room changes. Hard.
- 70 % of it down to earth. No dodge, dash or roll; no bells; nothing copied.

## The siege

`rpg/Siege.java` says who and how many, `game/foe/Siege.java` does it on the server (one for all of us), `game/client/Onslaught.java` shows what is not anybody: dusk, the line of lamps, the crowd, the bars. Nothing of it is saved: it goes by the quest. Whoever comes near the gate (75 blocks) at one of these steps finds that stage, from its beginning; whoever goes off (130) finds it waiting.

| step of `siege` | stage | what happens | ends with |
|---|---|---|---|
| 2 | `NIGHT`, then `WALL` | Our people stand on the wall. Nothing happens until one of us is up there (or 100 s are over). Lamps are lit one behind another along the lake, and they come. Horn. Then ladders, two at a time: strike a ladder and it falls, with whoever is on it | `Deeds.HELD "causeway"` |
| 3 | `GATE` | Something heavy against the bars, and the last ladders, whose people run down to the court. The bars hold. It is quiet. The bars go up, from inside | `HELD "gate"` |
| 4 | `COURT` | Three waves through the open gate, the last with a champion | `HELD "court"`, and the flag `orla.waits` |
| 5 | `HALL` | Three on the threshold. Then whoever sits at `seat orla` | `felled.orla` |

- **Flags it reads**: `sorrel.spared` (two bows and a billhook), `felled.hald` (a hammer and a shield of Marrow's), `dead.sworn` (drowned knights), `kiln.loose`. `plan.wall` or `plan.causeway` puts all of them on the wall and half in the court, `plan.court` the other way round.
- **Kiln**, if `kiln.loose`, sleeps on the roof over the gate until the horn goes, and then leans out now and then and breathes on the causeway (`client/Furnace.java`): a ladder fewer, and no good place for their bowmen.
- **The bars**: who opens them is shown by the scene `siege.bars`; one sees that she limps, and no face.
- **Outside**: whoever is before the gate when it is shut is hauled up after two and a half seconds. In `NIGHT` it stands open.
- **Losing**: when nobody of us is on his feet the stage begins again, and everybody gets up where it began.
- **Ours**: `EntityFoe.ally()` makes anybody in `Foe` stand beside us: we cannot hurt him nor he us, he is nobody's danger in music, hints or the dragon's eyes. `field` more than 0 puts anybody into a battle: he looks for enemies round his `home`, and not only round us.
- **Soldiers**, all of them in `Foe` and useful in any camp: `crown guard`, `crown bowman`; `leaving billman`, `leaving bowman`; `marrow shieldman`, `marrow hammerman`; `fenn spear`, `fenn knight`; `gilded pike`, `gilded lamp`, besides the Gilded there were. They stand on roads, too, until it is settled with their lord (`Haunts.post`).

## Whose cloth hangs where
Banners are no blocks. A place has marks, `banner <seat> hang|pole|fly|shield` (`Home.banner`, `standard`, `shield`, or `Colours` for those out of doors), and `rpg.Holds` says by the flags of the story whose they are: `game/client/Banners.java` hangs them there, in the wind, and changes them while one looks elsewhere. Seats: highwick, throne, wall (everybody we have won, by turns), kilnhall, sallows, rustwood, westering. Nobody left: a bare pole and a rag. Few and large, so that one reads them from fifty blocks off.
`rpg.House` has the arms, twice: nine by nine for a shield, a page, a chest; and a large one, cut to an outline of its own for each house, for whatever hangs. Nothing else draws an emblem for itself.

## A judgement
A question in people.txt is one when every answer to it begins with a flag of `sorrel. kiln. dead. prince. crown.`; nobody has to say so. It gets dark round whoever it is about, music holds its breath, the answers stand side by side in large letters with none chosen beforehand, nothing can be answered for 1.3 seconds and then only by holding mouse or key for 1.5. Letting go takes it back. Two answers, three at most, each short enough to be read twice.

## A lord is announced
The first time, by his scene (`words/scenes/<name>.rise`), which his mind plays when he has been talked to or come near; after that, and when somebody has simply hit him, by his cloth and name at the side of the picture while one fights (`client/tale/Greeting.java`).
