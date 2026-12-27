# Riftfall: art direction

**One sentence.** The great bell of a drowned parish fell through the world; you climb down the hole it left and bring it
back up in pieces.

Every surface answers to that sentence. If something could sit unchanged in another fantasy game, it is wrong.

## Rules
1. **Bronze, not purple.** The world is soot, wet stone and tallow. The only metal is bell bronze. No violet panels,
   no swirling portals, no question marks, no neon gradients.
2. **Touch polishes.** Bronze nobody handles goes green. Whatever the player hovers, owns or has finished is rubbed
   bright. That is the only highlight language in the interface: no outer glows, no rainbow borders.
3. **Colour belongs to the six bells.** Saturated colour means a patron or a danger. Everything else stays muted.
4. **Light is scarce and has a source.** Candles, coals, a shaft from above. Rooms are dark at the edges, with one lit
   thing worth walking towards.
5. **Everything is audible.** Each patron is a note. Choosing, clearing, and dying are rung, not beeped.
6. **Dry voice.** Inscriptions and parish notices. Short, plain, a little grim, sometimes funny. Never "ancient evil".

## Palette
| Use | Hex |
|---|---|
| Soot (deepest ground) | `0E1110` |
| Slate (panel ground) | `1A1F1D` |
| Wet stone (secondary ground) | `2B322F` |
| Verdigris, dark / mid / light | `2F5A50` / `4E8C7B` / `8FC2AE` |
| Bronze, dark / mid / light | `4A3320` / `8A6236` / `C4935A` |
| Rubbed brass (highlight only) | `F0CF8A` |
| Tallow (body text) | `E9E1CC` |
| Ash (muted text) | `9A9C8E` |
| Danger (unblockable, death) | `D8432F` |

## The six bells
Bells are named and carry an inscription. Old bells had jobs, and these are all real ones.
| Patron | Bell | Colour | Note | Crest |
|---|---|---|---|---|
| EMBER | Kate, the Curfew Bell | `E8743B` | C | a domed fire-cover with a flame under it |
| FROST | Old Wen, the Passing Bell | `9CCBD9` | D | nine short strokes in a row, the ninth longer |
| STORM | Fulgar, the Storm Bell | `E9CF5B` | E | a bolt broken in half |
| BLOOD | Tocsin, the Alarm Bell | `C23B3B` | G | a bell seen from below, mouth open, dripping |
| VOID | Dumb Mary, the Muffled Bell | `8A7BB0` | A | a clapper wrapped in cloth |
| STONE | Harrow, the Tenor | `B39B74` | C, an octave down | a squat, wide bell |

The notes are pentatonic, so any build is in tune. A boon from two patrons is a **chord** and sounds both.

## Places
| Act | Name | Look |
|---|---|---|
| 1 | The Undercroft | flooded burial vault: mossy stone, standing water, coffin niches, tallow candles. Verdigris accent. |
| 2 | The Casting Floor | the pit where the bell was poured: brick, soot, coals, moulds, half-made bells. Ember accent. |
| 3 | The Belfry, Inverted | the tower hanging upside down over nothing: pale stone, great bells on beams, ropes going up into dark. Cold sky accent. |

Bosses, none of which has a face:
- **The Sexton** dug the graves and rang the hours, and still does both. Tall, stooped, coat of cut turf, a handbell for a
  head with its clapper hanging like a jaw.
- **The Founder** poured the bell, and himself after it. A clay mould walking on three iron legs, with a ladle on a crane.
- **The Tongue** is the bell's own clapper, a long time alone. It hangs from a rope and moves by swinging.

Enemies are things the tower had lying about, up and doing what they were for: a sentry box, a tomb lid, a wheelbarrow, a
barrel, a mould, a counterweight. Each has its own outline, its own way of getting about and its own way of ending, and has to
be told apart by outline and movement alone at fifteen blocks. Light on a body marks where it is dangerous. Elite traits are
worn: something growing on it, and something wrong with its surface.

### Building a room

- A room is somewhere the parish worked, prayed or poured, on the day the bell came through. Say what it was with one big thing, then furniture that belongs together, then something small to find.
- Each act has one block of sixteen surfaces (`stone.py`), drawn 64 pixels across so that nothing repeats inside four blocks. Furniture is in `furniture.py`, creatures and light in `ambient.py`.
- Words in the wall are whole lines, five blocks long, once or twice in a room (`BlockMotto`). Never as a running border.
- Sky light is the cold colour and flame the warm one. Every room has a lit thing to walk to and dark edges.
- Bells, ropes, chains and candle hoops are drawn by `Scenery`, which swings them; their block models are empty on purpose.

## Interface
- **Frames** are cast bronze: a heavy moulded border, gone green in the recesses, over slate. Corners carry a cast rivet, not
  a flourish.
- **Titles** are in bell capitals: chunky Lombardic letters like those cast onto medieval bells, in raised relief.
- **Choosing a boon**: the offers are bells hanging from an oak headstock. The one under the cursor swings and sounds its
  note. Picking it strikes it. The inscription (name, effect) is on a cast plate underneath.
- **The altar** is the bell frame. The great bell hangs there broken; every permanent upgrade casts a piece back on, so
  progress is something you can look at.
- **Health** is a bronze trough. **The map** is a brass rubbing: pale wax on black paper, taken from the real plan of each room once somebody has been in it. A room only glimpsed is a pencilled box. **What you carry** hangs from six bells on one beam.

## Originality
Delve and Ravengard set the bar for finish, nothing else. We do not take their content, and that includes the parts that
look like common fantasy: no parchment, no ravens, winged frames, rose windows or diamond slots, no hooded lantern-bearers, plate-armoured
knights or molten knights, no gold heaps, skulls or glowing growth. The test for anything new: would it still make sense if
the story were not about a bell? If yes, find something that would not.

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
boxes, turned shapes and ropes at two pixels to the unit and painted by material (`stuff.py`). The game moves parts by name,
in `client/render/Act1Mobs` to `Act3Mobs` and `Bosses`, so a part renamed in one has to be renamed in the other.

`sounds/mob/`: made by `tools/make_voices.py`.

`entity/fx.png` (particles) and `entity/crack.png` (broken floor) belong to weapons and skills. Each weapon in `tools/riftart/weapons.py` has four
finishes, one for each rarity from common to legendary: plain, then polished, then inlaid, then edged with light. There is no enchantment glint.
How a weapon is held and swung is in `poses.txt`, which F3+T reads again.

`sounds/`: `bell` (one strike, C5, pitch-shifted for the others), `toll` (the great bell), `crack` (a bell breaking), `rope`.
