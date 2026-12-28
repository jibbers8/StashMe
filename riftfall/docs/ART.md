# Riftfall: art direction

**One sentence.** A perfect green city, designed to grow itself and look after everyone in it. Nobody ever told it to stop.

Plants and machines have fused: pipes run into roots, wood has grown over the window frames, there is red flesh under the copper.
The city is one living body and you are inside it. It is still trying to be helpful. You are the last maintenance shift, going down
nine floors to the Core to switch it off.

The bells are gone. Nothing seen, heard or named may still be about a bell, a church, a parish, a funeral or a tower.

## Rules
1. **Fused, never decorated.** Ivy on a machine is not enough. One thing becomes the other: a hose turns into a vein, a hinge is a
   knuckle, a gauge has an iris. For everything you make, know where the join is and make it the best part.
2. **It is alive, so it moves.** It breathes, blinks, turns to look, flinches. A pulse of sap runs through the city about every five seconds.
3. **It was built for people.** Every horror began as a public service: a bench, a kiosk, a tram, a lamp. You can still tell which.
4. **Dark, with light that has a source.** Sap, lamps, eyes, daylight through a torn roof. Never evenly bright, never open air.
5. **Hard pixels.** Blocky, sixteen pixels to a block, like the Sun Terraces. No smooth or glossy surfaces.
6. **Colour means something.** Saturated colour is a system (below), a danger, or something alive looking at you.
7. **The city's voice.** Public notices from something kind, tireless and wrong. Short, plain, polite, funny, and worse the deeper you go:
   it welcomes you, then calls you a pest, then uses your name. Effects of boons and relics stay exact and easy to read; the joke is in the name.

## Floors do not match each other
The player: "i dont want floors to have a super coherent aesthetic! they can each be pretty hugely different". Each floor has its own palette,
materials, architecture and light. The Sun Terraces is **not** a template. What appears on every floor (weapons, interface, icons, the
player's own model) therefore has to stand on its own against any of them.

| | Floor | Lean |
|---|---|---|
| 1 | The Sun Terraces | mixed: public square, solar trees with eyes, a red flower over a sap pool. Built |
| 2 | The Residences | tech: flats, tenants grown into the furniture |
| 3 | The Food Hall | plant: rooted flytraps at the counters. Boss: the Head Chef |
| 4 | The Line | tech: living trams |
| 5 | The Park | full plant: lamps bear fruit, the grass hunts |
| 6 | The Hive | a data centre run by bees. Boss: the Queen |
| 7 | The Nursery | full tech: labs growing replacement citizens |
| 8 | The Works | pumps, roots, dark, rivers of sap |
| 9 | The Core | fully fused, streets that rearrange. Boss: the Caretaker |

## Six systems (`Patron`)
What keeps the city alive, and what you graft into yourself. A boon is a **graft**. One from two systems is a **hybrid**.
| Patron | System | Colour | Does |
|---|---|---|---|
| EMBER | Solar | `F0A030` | Burn |
| FROST | Coolant | `8FD0E0` | Chill, Freeze |
| STORM | Current | `E9E05B` | lightning |
| BLOOD | Sap | `D03A3A` | Bleed, healing |
| VOID | Spore | `9A7BC8` | crits, Hex |
| STONE | Bark | `A98A5C` | armor, shields |

Each has a voice, like a city department that has been left alone too long.

## Six workers (`PlayerClass`) and what they carry
| Class | Worker | Weapon | Now |
|---|---|---|---|
| VANGUARD | Tram Conductor | OATHBLADE | Signal Arm: the blade of a tram signal |
| BERSERKER | Tree Surgeon | WORLDSPLITTER | Felling Axe |
| RANGER | Window Cleaner | GALEBOW | a bow made of cradle, rope and squeegee |
| SHADE | Medic | TWIN_FANGS | a pair of surgical shears |
| PYROMANCER | Beekeeper | CINDER_STAFF | Bee Smoker, burning hot |
| STORMCALLER | Electrician | STORM_MACE | an insulator on a pole, live |
| any | | FROSTBRAND | a burst coolant main, as a lance |
| any | | SOUL_SCYTHE | a verge cutter |
| any | | GRAVEHAMMER | a fire hydrant with the pipe still on |
| any | | VOID_REPEATER | a spore sprayer |
| any | | STARWAND | a lamplighter's pole with fireflies |

## Words
| Was | Is |
|---|---|
| boon | graft |
| relic | lost property |
| gold | credit |
| bronze, shards (kept between runs) | seeds |
| the altar, the bell (what is kept between runs) | the Seedling: a plant you grow, with a case on it for everything that can be added to the city |
| weights, pacts (opt-in difficulty) | Complaints: things you have formally asked the city to stop holding back |
| a run | a shift |
| descend | go down |

## Interface
- **Signs, not scrolls.** Panels are the city's own signage: dark enamel plates with a thin copper edge, chipped, with something growing
  out of one corner. Quiet in the middle, so that words are easy to read at any size.
- **What you hover wakes up.** It opens, turns to you or lights with sap. That is the only highlight language.
- **Health** is sap in a glass vessel. **The map** is a transit map of the real rooms. **Choosing a graft**: three living cuttings are held out, and the one
  under the cursor leans in. **What you carry** has grown on a figure of you.
- **Announcements.** A title with no heading and a sentence in it is the city talking: a strip of enamel with an eye on it, typed out.
- **Lids and petals.** A skill that is recovering has its lids shut over it. The ultimate is a bud that fills with sap and opens.
- One idea per screen, the main path brightest. See `FLOW.md`; the flow of screens has not changed.

## Originality
"Remember dont copy!!!" is the player's own rule. Delve and Ravengard set the bar for finish and nothing else. Nor should this look like the usual: no neon cyberpunk, no
glowing purple fungus caves, no vines as wallpaper, no elves, no steampunk goggles and cogs, no zombies with leaves on. If it could sit unchanged in another game, it is wrong.

## Asset contract
All under `assets/riftfall/textures/`. PNG with alpha, hard pixels, light from top left.

`gui/`: made by `tools/riftart/gui.py`, `glyphs.py` and `cuttings.py`; drawn by `client/Draw`
| File | Size | Notes |
|---|---|---|
| `frame.png` | 48x48 | nine-slice, 16px corners: dark enamel in a copper edge |
| `growth.png` | 48x48 | what grows out of a frame's top right corner, which is at (28,20) |
| `plate.png`, `plate_lit.png`, `plate_off.png`, `plate_rim.png` | 24x24 | nine-slice, 8px corners, for buttons, slots and small signs: asleep, full of sap, switched off, and the edge alone |
| `key.png` | 12x12 | nine-slice, a key cap |
| `vessel.png`, `vessel_shine.png`, `vessel_cracked.png` | 24x12, 64x12 | a glass tube with copper ends, what lies over its contents, and its cracks, which tile |
| `eye.png` | 112x16 | four frames of lids, ball, iris, angry iris; the iris is moved over the ball |
| `lid.png` | 64x40 | the toothed edge of the curtain, tiles across |
| `conduit.png` | 64x16 | the pipe that grafts hang from, tiles across |
| `rule.png` | 128x8 | a stem with a bud in the middle, fades out at the ends |
| `pips.png` | 21x8 | 7px cells for levels: a scar, a leaf, a leaf that is on its way |
| `blooms.png` | 384x192 | the six systems' cuttings in 64px cells, shut, half open and open down the sheet, each with an empty seat 21px across for an icon |
| `corolla.png` | 192x64 | the same three stages of the petals round a full ultimate |
| `crests.png` | 96x16 | the six systems' signs, white with grey shading so they can be tinted, in the table's order |
| `rooms.png` | 132x12 | eleven 12px room marks in `RoomType` order, white, tintable |
| `title.png`, `title_sap.png` | 256x64, 256x128 | the city's lettering, 16px cells, 16 per row: `A`-`Z`, `0`-`9`, then `' - : ! . , ? &`. The first is painted cream and tintable. The second is the same letters filled, amber above and white for tinting below. Glyphs start at the cell's left edge; width is read from the pixels |
| `pods.png` | 264x136 | what hangs on the Seedling, 44x34 cells: across, a case for each kind of thing in the order of `CASES` in `tools/riftart/pods.py` and `client/Draw`; down, a husk, alive, ripe, open |

The plant itself is not a picture: `client/Seedling` grows it up a lamp post and out along wires, as far as something has been grown.

`blocks/`: `bronze`, `bronze_green`, `bronze_band`, `candles`, `rope`, `bell`, `coffin_side`, `coffin_top`, `mould`,
plus new faces for the eight `rift_block` types.

Blocks (code side is `BlockBronze`, `BlockProp`):
- `riftfall:rift_bronze`, property `type` = `plain`, `green`, `band`; full cubes.
- `riftfall:rift_prop`, property `type` = `candles` (cluster of three, low), `rope` (thin vertical, full height), `bell`
  (hangs from the block above, about 14px wide), `great_bell` (one model reaching the 1.8 limit of -16..32 on each axis,
  hanging, mouth at the bottom), `coffin` (upright, leaning, full block tall), `mould` (squat clay bell mould, 14px wide, 16px tall),
  `crack` (fractured floor overlay), `handbells` (three, dropped), `shards` (big curved pieces of broken bell).

`entity/`: `<id>.png`, `<id>_glow.png` (drawn at full light) and the mesh `models/entity/<id>.json`, one set for each
`MobKind` and each `EliteTrait`. All three come from `tools/riftart/mobs.py` and `bosses.py`, where bodies are built from
boxes, turned shapes and ropes and painted by material: ordinary enemies at one pixel to the unit, sixteen to the block, from `grown.py`,
and bosses from `stuff.py`. The game moves parts by name,
in `client/render/Act1Mobs` to `Act3Mobs` and `Bosses`, so a part renamed in one has to be renamed in the other.

`sounds/mob/`: made by `tools/make_voices.py`.

`entity/fx.png` (particles) and `entity/crack.png` (broken floor) belong to weapons and skills. Each weapon in `tools/riftart/weapons.py` has four
finishes, one for each rarity: how far the living thing has grown through the tool, from asleep in it (common) to wearing it (legendary). Each finish is
its own mesh, `models/weapon/<id>_<0-3>.json`, with its own texture, `_glow` texture and icon. The game moves parts by name in `client/weapon/Habits`, so a part
renamed in one has to be renamed in the other. There is no enchantment glint. How a weapon is held and swung is in `poses.txt`, which F3+T reads
again. In first person the arm wears the class's own sleeve, `client/stage/Sleeve`, painted from the costume's materials.

`sounds/`: made by `tools/make_sounds.py`. The interface has `chime` (struck wood with breath in it, C5, pitch-shifted for each system), `heart` (two knocks),
`stem` (fibre stretching), `split` (wood, then glass), `blink`, `press`, `grow` and `lid`. The ids `bell`, `toll`, `crack` and `rope` still play the first four.
