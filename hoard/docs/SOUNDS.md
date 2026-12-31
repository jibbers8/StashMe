# Sounds

Names are `hoard:<name>`. Whoever needs a sound uses a name from here, or adds a line and uses it; VOICE makes every one that is listed or used in the code. Variants are chosen at random by the game.
Volume 1 is already as loud as the thing should be beside its fellows (a footstep is 20 dB under a blow), so **pass 1** unless there is less of it, and a pitch of .94 to 1.06 for anything that repeats. Volume over 1 only carries further.

**Blows** `swing.light|heavy|knife|staff` (or `Noises.swing(kind, side, volume, pitch)`, which goes from ear to ear with the arc), `hit.flesh|bone|armour|stone|wood` (plus `.heavy`), `hit.critical` (laid over the hit), `parry`, `parry.perfect`, `guard`,
`break` (poise gone), `reckoning.start` (.62 s of breath in, cut dead: strike after it) `|end`, `kill` (over the last hit), `dodge`, `hurt`, `heartbeat`, `die`
**Bow** `bow.draw` (.9 s) `|ready|loose|perfect`, `arrow.hit`, `arrow.whoosh` (past the ear) **Staff** `staff.bolt|hit`
**Ourselves** `focus.full`, `drink`, `level`, `land`, `splash`, `step.grass|leaf|stone|wood|sand|snow|water|gravel` (`Noises.step(entity, volume, pitch)` finds the ground; our own steps, landings and splashes are made already)
**Primed** `burning|chilled|charged` **set off** `erupt|shatter|arc`
**Spells** `spell.lance|rime|chain|upthrust|hook|ward|starfall|double`, `.hit` for lance, hook, ward (something stopped by it), starfall (each star), double (he pops), and `spell.ward.burst`
**Foes** `.alert|attack|hurt|die|idle|step` for `goblin ogre wolf boar bones drowned wight imp armour troll gilded`, and `goblin.laugh|flee`, `wolf.howl`, `wight.wail`, `foe.glint` (cannot be parried), `foe.call`, `drum.beat|stop`, `pot.throw|break`
**Dragons** `.inhale|roar|breath|wing|step|hurt|die|land` for `hawthorn dirge kiln vesper`; `inhale` (.6 to .9 s, ends with the mouth opening) goes before a roar or a breath, those two begin at once, breath is about 2.5 s; `die` is one sound cut to the whole death
**Hawthorn's hollow** `jaws` (a dragon's teeth meeting on nothing), `tree.creak` (.6 s, wood about to go), `tree.fall` (a bough or a trunk comes down or is torn out), `thorn.stir` (.7 s, something under the earth), `thorn.rise`, `spring` (3 s: everything opening at once, birds at the end of it)
**Ours** `pup.chirp|purr|spark|growl|roar|fetch|sleep`
**Menus** `ui.hover|click|open|close|coin|take|equip|page|quest|quest.done|deny|buy`, `coin.spill` **World** `door`, `chest`, `hearth`, `stones`, `beacon`

`Noises.near` is for our own hands and menus (two channels, no place), `Noises.at` for everything out there.

**Music and air** look after themselves by where we are (`region ...` in Places). What the game has to say: `Music.fight(0..1)` while something is after us, `Music.boss("hawthorn")` and `null` after, `Music.only("freed"|"dawn"|"dead")`,
`Music.duck(seconds, how low)` for a held breath, `Music.region(name)` only to overrule the map.
Loops `air.vale|town|wood|marsh|mountain|coast|cave|cathedral`, `fire`, `river`, `fall`; music `music.title|vale|town|wood|marsh|mountain|coast|fight|dragon.hawthorn|dragon.dirge|dragon.kiln|dragon.vesper|freed|dawn|dead`.
How each is made, and how to make it again: `tools/sound`.
