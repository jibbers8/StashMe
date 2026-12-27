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
| the altar, the bell (permanent upgrades) | the Seedling: a plant you grow, one graft of it for each upgrade |
| weights, pacts (opt-in difficulty) | Complaints: things you have formally asked the city to stop holding back |
| a run | a shift |
| descend | go down |

## Interface
- **Signs, not scrolls.** Panels are the city's own signage: dark enamel plates with a thin copper edge, chipped, with something growing
  out of one corner. Quiet in the middle, so that words are easy to read at any size.
- **What you hover wakes up.** It opens, turns to you or lights with sap. That is the only highlight language.
- **Health** is sap in a glass vessel. **The map** is a transit map of the real rooms. **Choosing a graft**: three living cuttings are held out, and the one
  under the cursor leans in. **What you carry** has grown on a figure of you.
- One idea per screen, the main path brightest. See `FLOW.md`; the flow of screens has not changed.

## Originality
"Remember dont copy!!!" is the player's own rule. Delve and Ravengard set the bar for finish and nothing else. Nor should this look like the usual: no neon cyberpunk, no
glowing purple fungus caves, no vines as wallpaper, no elves, no steampunk goggles and cogs, no zombies with leaves on. If it could sit unchanged in another game, it is wrong.

## Asset contract
All under `assets/riftfall/textures/`. PNG with alpha, hard pixels, light from top left.

`gui/`
| File | Size | Notes |
|---|---|---|
| `frame.png`, `frame_lit.png` | 48x48 | nine-slice, 16px corners, centre is slate. `_lit` is the same frame rubbed bright |
| `plate.png`, `plate_lit.png`, `plate_off.png` | 24x24 | nine-slice, 8px corners, for buttons, slots, inscription plates |
| `trough.png` | 24x12 | nine-slice, 4px corners, empty bar with a dark hollow centre |
| `beam.png` | 64x16 | oak headstock with iron straps, tiles horizontally |
| `rule.png` | 128x8 | bell rope with a striped sally in the middle, fades out at the ends |
| `bell.png` | 64x64 | front view hanging bell with its crown; pivot (32,3); flat field for a crest at (24..40, 26..42) |
| `clapper.png` | 64x64 | clapper only, showing below the lip, same pivot |
| `great_bell_0.png` .. `great_bell_4.png` | 96x96 | the altar bell, from a broken shoulder (0) to whole (4) |
| `crests.png` | 96x16 | six 16px crests, white with grey shading so they can be tinted, in the table's order |
| `rooms.png` | 132x12 | eleven 12px room marks in `RoomType` order, white, tintable |
| `title.png` | 256x64 | 16px cells, 16 per row: `A`-`Z`, `0`-`9`, then `' - : ! . , ? &`. White to grey relief, tintable. Glyphs start at the cell's left edge; width is read from the pixels |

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
finishes, one for each rarity from common to legendary: plain, then polished, then inlaid, then edged with light. There is no enchantment glint.
How a weapon is held and swung is in `poses.txt`, which F3+T reads again.

`sounds/`: `bell` (one strike, C5, pitch-shifted for the others), `toll` (the great bell), `crack` (a bell breaking), `rope`.
