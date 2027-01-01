# Sounds

Names are `hoard:<name>`. Whoever needs a sound uses a name from here, or adds a line and uses it; VOICE makes every one that is listed or used in the code. Variants are chosen at random by the game.
Volume 1 is already as loud as the thing should be beside its fellows (a footstep is 20 dB under a blow), so **pass 1** unless there is less of it, and a pitch of .94 to 1.06 for anything that repeats. Volume over 1 only carries further.

**Blows** `swing.light|heavy|knife|staff` (or `Noises.swing(kind, side, volume, pitch)`, which goes from ear to ear with the arc), `hit.flesh|bone|armour|stone|wood` (plus `.heavy`), `hit.critical` (laid over the hit), `parry`, `parry.perfect`, `guard`,
`break` (poise gone), `reckoning.start` (.62 s of breath in, cut dead: strike after it) `|end`, `kill` (over the last hit), `dodge`, `hurt`, `heartbeat`, `die`
**Weapons** each of the twenty-two has `arm.<id>.swing|heavy|hit|hit.heavy|draw|idle` (bows and staves: `loose` or `bolt` for swing), asked for with `Noises.arm(id, what, side, volume, pitch)`; the hit goes on top of `hit.<what is struck>`, `draw` is the weapon coming to the hand, `idle` plays by itself. Besides these:
candlewright `out|flare`, gatekeeper `slam`, heron `tip`, fetch `bounce|back`, woodsplitter `split`, patience `raise` (.9 s) `|toll`, floe `freeze|slide`, longdrop `up|fall` (goes on until `Noises.hush("longdrop")`) `|slam`, cutpurses `purse`, wasps `throw|back`, briar `nine`, flintsteel `one|two|tick|spark|miss`, poacher `loose|perfect`, threestring `loose`, kitestring `loose|sew`, longwait `wind` (2.35 s) `|ready|loose`, crook `bolt|fetch`, chandelier `light` (side is the candle, 0 to 6) `|all`, dowser `beam` (goes on while it is asked for), snuffer `breath` (.3 s) `|clap`
**Bow** `bow.draw` (.9 s) `|ready|loose|perfect`, `arrow.hit`, `arrow.whoosh` (past the ear) **Staff** `staff.bolt|hit`
**Ourselves** `focus.full`, `drink`, `level`, `land`, `splash`, `step.grass|leaf|stone|wood|sand|snow|water|gravel` (`Noises.step(entity, volume, pitch)` finds the ground; our own steps, landings and splashes are made already)
**Primed** `burning|chilled|charged` **set off** `erupt|shatter|arc`
**Spells** `spell.lance|rime|chain|upthrust|hook|ward|starfall|double`, `.hit` for lance, hook, ward (something stopped by it), starfall (each star), double (he pops), and `spell.ward.burst`
**Foes** `.alert|attack|hurt|die|idle|step` for `goblin ogre wolf boar bones drowned wight imp armour troll gilded human`, and `goblin.laugh|flee`, `wolf.howl`, `wight.wail`, `foe.glint` (cannot be parried), `foe.call`, `drum.beat|stop`, `pot.throw|break`
**Dragons** `.inhale|roar|breath|wing|step|hurt|die|land` for `hawthorn dirge kiln vesper`, `.pant` for the first three, `dirge.wail`, `vesper.shed`; `inhale` (.6 to .9 s, ends with the mouth opening) goes before a roar or a breath, those two begin at once, breath is about 2.5 s; `die` is one sound cut to the whole death
**Hawthorn's hollow** `jaws` (a dragon's teeth meeting on nothing), `tree.creak` (.6 s, wood about to go), `tree.fall` (a bough or a trunk comes down or is torn out), `thorn.stir` (.7 s, something under the earth), `thorn.rise`, `spring` (3 s: everything opening at once, birds at the end of it)
**Chains** `chain.rattle` (a length of it shaken, or a pin struck out), `taut` (all of it drawn tight at once, .8), `snap` (a link gives, the rest comes down), `drag` (over stone; asked for again every few blocks), `round` (one full turn of it through the air)
**Ours** `pup.chirp|purr|spark|growl|roar|fetch|sleep` (`hawthorn.wing` for its wings)
**Menus** `ui.hover|click|open|close|coin|take|equip|page|quest|quest.done|deny|buy`, `coin.spill` **World** `door`, `chest`, `hearth`, `stones`, `beacon`, `anvil`, `bird` (the first morning)
**Talk** `talk.low|high|ghost|goblin`, one syllable under every third letter

`Noises.near` is for our own hands and menus (two channels, no place), `Noises.at` for everything out there.

**Riding** `cloth` up and down, `jump` off the ground; the wind of going fast (`near.wind`) is heard by itself, by our own speed, riding or falling
**Dragons and their doings** `jaws`, `clang`, `tree.creak|fall`, `thorn.stir|rise`, `spring`
What room we are in is put behind everything by `Echo`; nobody has to ask for it.

**Music and air** look after themselves by where we are (`region ...` in Places) and by who is after us (foes that know we are there). What the game has to say: `Music.boss("hawthorn")` and `null` after, `Music.only("freed"|"dawn"|"dead"|"title")` (the first three
end by themselves, `null` cuts them short), `Music.spring(true)` once Hawthorn is free, `Music.fight(0..1)` when there is danger that is not a foe, `Music.duck(seconds, how low)` for a held breath (parries, breaks and reckonings do it themselves), `Music.region(name)` only to overrule the map.
Loops `air.vale|town|wood|marsh|mountain|coast|cave|cathedral` with `life.<region>|spring` now and then over them, `fire` (wherever there are embers), `river` (wherever water runs between banks), `fall`; music `music.title|vale|town|wood|marsh|mountain|coast|fight|fight.high|dragon.hawthorn|dragon.dirge|dragon.kiln|dragon.vesper|freed|dawn|dead`.
How each is made, and how to make it again: `tools/sound` (`python3 make.py [names]`, `python3 pieces.py [names]`, `python3 tuning.py` if the soundfont changes).

**Lords, houses and the siege** music `music.lord.sorrel|hald|fenn|orla|amaranth`, which `Music.boss("hald")` finds by itself; `music.siege` from `Music.siege(true)` until `false`, in place of any other fight; and ten seconds for a house when somebody of it is announced,
`music.herald.crown|marrow|fenn|gilded|leavings` (a scene plays it with `title <lord>`). `siege.horn` (4.6 s, for `Noises.far`), `siege.ram`, `siege.ladder`, `siege.bars` (2.8 s up or down). `ui.verdict.hold` (1.5 s under an answer that is held) and `ui.verdict` when it is given.

**The organ** `organ.note` (6 s with its echo; the key is up at 3.9) and `organ.answer`. **Animals** `life.bleat|caw|cluck|mew|splash`. There are no bells in this game, in the music either.

**Silence** A place has its piece once, the first time one comes; after that there is only its air until something happens. `Music.cue("view"|"home"|"rest"|"wonder"|"odd"|"shadow"|"hush")` asks for a few bars and says whether it was the
moment (not in a fight, not on top of another, not within three minutes of the last; `shadow` and `hush` only mind the fight). `hush` lets whatever plays go, and for two minutes there is wind. After a hard fight one bar and then the same two
minutes come by themselves. `Air.still(seconds)` stops everything alive, `Air.gust()` sends one gust through (4.4 s, strongest at 2 s). Wind on a height is there by itself.
**Far off** `Noises.far(name, x, y, z, volume, reach)`: from the side it is on, fainter evenly over `reach` blocks. By itself, in silence, one at a time and a minute or two apart: `life.owl|geese|fox|heron`, a gust, and `far.axe`, who stops when we stand still
to listen; `far.tree` is for who never does.
**Off the road** loops `aside.oak|door|choir|duel|table|grave` begin by themselves at the marks `aside <name>`; `aside.supper|boat` wait for `Air.aside(name, true)`, and `Air.aside(name, x, y, z)` is for one that moves. The mason at the grave stops
by himself inside twelve blocks (`aside.grave.stop`). Single: `aside.scarecrow`, `aside.door.key|open`, `aside.choir.oops|clap`, `aside.notches`, `aside.supper.sit|up`, `aside.lanterns`, `aside.chalk.light|turn`.
**The Lodger** `lodger.step|creak|sails|settle|wake`, all made to be heard with `far`. **More animals** `life.hare|fox|heron|owl|frog|swallow|duck|ducklings|bat|bee|dragonfly|deer|geese`, and `ogre.snore`.
**Which slider** `player` is what our hands and feet do and what doors and trees do, `hostile` is everybody with a voice (foes, people, our own dragon), `ambient` is air, fire and water. Nothing is `block` or `neutral`: those two have no slider on our page.
