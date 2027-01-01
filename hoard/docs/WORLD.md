# The country: where things are

x runs east, z runs south, 0 to 1023 each. The sun is in the west (-x), low, a little north. The open sea is at y 62. **LAND** shapes the ground so that every site below sits level and well placed at the
height given and can be walked to; **MASON** builds on it. Both can shift a site by up to 12 blocks in agreement with this table (edit the table). Everything the game needs is marked by name
(`places.mark`), never by number.

| Site | x, z | y | Size | What |
|---|---|---|---|---|
| start | 700, 470 | 108 | crest | A road over the shoulder of a hill at the wood's edge. **First sight of the game**: looking west, the whole vale, the lake, the castle black against the sun. An upset wagon |
| Highwick | 500, 500 | 112 | r 46 | Castle on a rock, sheer to the west and north, to the east a gatehouse and a causeway on arches over a cut in the rock. Keep, wizard's crooked tower, walls to walk. **The throne hall** lies east and west on the south side: the seat at 479, 515 under the west window, the door at 511, 515, the council's table with the country on it in a room to the north of it (491, 498), the chapel beside the door |
| Sorrel's hold | 918, 525 | 99 | 34 x 32 | A yard under a bank in the Rustwood with sixty front doors in the bank; the gate is to the west. One door opens, at 935, 530 |
| Lord Fenn's court | 412, 765 | 40 | 33 x 21 | Under the drowned village's pond. In by the top of his gate tower at 434, 752, off the planks, and down the stair |
| Wickwater (in the code: mirrormere) | 450, 540 | 76 | r 90 | Lake round the rock's west and south. Boats. Drains south as a river, over a fall, to the Sallows |
| Underwick | 590, 545 | 80 | 90 x 80 | Town on the lake's east shore: square, inn (the Second Candle), smithy, chandler's, 14 or so houses, jetties, market, allotments |
| Rustwood | 700-1010, 340-820 | 84-110 | | Old oak and beech, streams, hollows, sunken paths |
| goblin camps | 800,430 / 880,520 / 780,690 | | r 16 | Each different: a wrecked caravan, a palisade in a ring of roots, a mill they have ruined |
| Watchtower | 850, 380 | 122 | r 10 | Broken tower with a view. Something lives in it |
| Old Sorrow | 905, 640 | 74 | r 40 | The greatest oak in the world, 70 high, over a hollow like a bowl. **Hawthorn's lair** |
| The Sallows | 280-780, 740-1010 | 63-66 | | Black water, reeds, dead willow, causeways of old planks, barrow mounds |
| Barrows | 380,820 / 640,790 / 700,900 | 72 | r 14 | Tombs one can go into: two rooms and a stair |
| Saint Orrin's | 520, 905 | 64 | 100 x 44 | Cathedral, drowned to the sills, roof half gone, long east to west with the great window west to the sun. **Dirge's lair** is the nave |
| Drowned village | 420, 760 | 64 | r 26 | Roofs above the water, one lamp lit |
| Cold Hearths | 260-820, 20-330 | 100-235 | | Mountains, snow, pine, frozen falls |
| Giants' Stair | 540, 330 to 560, 170 | 90-165 | | The way up: steps cut for somebody four times our size, a frozen giant sitting beside them |
| Miners' camp | 440, 250 | 140 | r 18 | Cold, abandoned, not empty |
| Kilnhall | 565, 105 | 169, 175 | 80 x 135 | The seat of House Marrow, in the mountain: a hammer forty high in the cliff with the gate in its handle; the lower hall with its bunks and kitchens (y 169, z 120-151); the high hall in the ribs of a giant (y 175, z 62-112); his skull over the furnace, and behind his teeth the pit where **Kiln** lies (y 163, z 30-58). The last fire in the north: here it burns before he is free (`Terrain.kept`) |
| The Evenhall | 118, 588 | 93 | 75 x 45 | The Gilded's, on the edge of the western cliffs: a court with two pools, a vault open to the sun, a terrace, and a stair down to the last beach. Every shadow is let into the floor in grey stone, for the sun has not moved |
| Beacons | 505,470 / 560,260 / 640,90 / 330,200 / 850,380 / 110,520 | | | Iron baskets on high places. Dark until Kiln dies |
| The Westering | 60-240, 330-700 | 64-110 | | Black cliffs, wind-bent pine, heather, the sea |
| Lighthouse | 105, 520 | 96 | r 9 | Its keeper still goes up every evening. It is always evening |
| Last beach | 70, 560 | 63 | | Where one leaves for the sun |
| Standing stones | 620,430 / 760,560 / 900,440 / 460,850 / 600,960 / 420,300 / 190,430 | | r 6 | A ring of leaning stones each: a spell is learned here |
| Hearths | start road 660,480 / Underwick / Highwick / 790,520 / 890,600 / 480,790 / 560,940 / 530,300 / 520,190 / 150,500 | | r 3 | A stone hearth and a bench. One rests here |

Roads join: start - Underwick - Highwick; Underwick - Rustwood (three ways) - Old Sorrow; Underwick - south causeway - Saint Orrin's; Highwick/Underwick - Giants' Stair - Kilnhall; Highwick - west road - Lighthouse and the Evenhall.
At a run (5.6 blocks a second) no walk between two things worth seeing is over 40 seconds.

Names to mark: `start`, `hearth <n>`, `stones <n>`, `beacon <n>`, `camp <region> <n>` (size = radius), `lair hawthorn|dirge|kiln|vesper`, `person <who>` (where they stand, facing), `chest <n>`, `sight <name>` (a fine view, for the
title and for reviewing), `door <name>`, `region <name>`.

## The marks people's buildings carry

A mark stands where a person's feet would, and faces the way they would look. `size` is a radius where there is one.

| Mark | Where |
|---|---|
| `person tull` `person orla` `person groom` `person guard 1..4` | Highwick: the crooked tower's workroom, the chapel, the stables, gate and walls |
| `person hob` `person wenna` `person marrow` `person pim` `person osric` | Underwick: behind the bar, between the tables, his anvil, her counter, the jetty |
| `person quill` `person bracken` `person tam` | Saint Orrin's edge, the hermit's hut (855, 562), the lighthouse door |
| `person folk 1..15` | On the doorstep of each house of the town. `16..19` stand about the square and the quay |
| `kit sword` `kit staff` `kit bow` `kit knight` | At the start, beside the wagon: three weapons laid out, and whoever carried them |
| `chest 1..3` | Highwick: two in the keep, one at the top of the crooked tower |
| `chest 4` | The inn, top floor |
| `chest 10..14` | Caravan, palisade lookout, mill's upper floor, watchtower, hermit |
| `chest 20..23` | Barrows 1, 2, 3 (lower room); the drowned village, by the lit lamp |
| `chest 30..32` `chest 40` | Miners' huts; top of the lighthouse |
| `throne` `throne dragon` | The seat in the throne hall, and the place for a dragon to lie beside it |
| `council 1..5` `council table` | The chairs round the country on its table, and where one stands to look at it |
| `seat orla` `seat sorrel` `seat fenn` `door hall` `door court` `door sorrel` `door fenn` | The middle of the floors they are fought on, size how far those reach; and the ways in |
| `sorrel box` `sorrel bow 1..4` | His strongbox in the dugout; where his archers stand, two by the gate and two on the bank |
| `fenn chair` `fenn court 1..8` `fenn wait 1..3` | His seat, the places at the tables, and the bench outside |
| `siege gate` `siege way 1..3` `siege post 1..12` | The middle of the gateway; where the enemy comes from on the causeway, in the court and in the hall; where our side stands, 1 to 6 on the wall and the rest behind the gate |
| `camp rustwood 4` | The top of the watchtower: whatever lives there |
| `camp sallows 1..3` `crypt 1..3` | Upper and lower rooms of the barrows. `camp sallows 4` is the drowned village |
| `camp cold 1` | The miners' yard |
| `camp rustwood 3` | The mill (780, 676), north of the road |
| `giants stair` | The foot of the small stair people cut beside the giants' (554, 310), up to about (550, 250) |
| `door gate|keep|hall|chapel|tower` `door inn|smithy|chandler|ferry` `door barrow 1..3` `door orrin` `door forge` `door light` `door west` | Ways in. `door west` is where one leaves the last beach |
| `squire's bed` | The stables |
| `lair dirge` `lair kiln` `lair vesper` | Middle of each floor; the size covers the whole arena |
| `organ` | In Saint Orrin's, under the west window: where the player stands, in water to the shin, facing the keys |
| `organ pipe` | The foot of the gap in the organ's south half, facing out. The missing pipe is 20 high and `Form.THICK` (three quarters of a block) across |
| `aside <name>` | The twelve of LIFE.md, where one comes to each: `oak scarecrow door choir notches boat supper grave lanterns duel chalk table` |
| `aside.oak.bed` `aside.door.out` | Beside the bed at the top of the tree; the other side of the door, inside Highwick by the south-west tower |
| `aside.scarecrow.1..5` `.prize` | Where he may stand, in the wheat; the bare patch he ends by pointing at |
| `aside.choir.1..4` `.log` `.drum` | Each on his stump, by size; the one who beats time; the drum |
| `aside.notches.wall` | On the wall, where the row of notches stops |
| `aside.boat.middle` | On the water over the bones of a dragon nobody remembers, who lies round an egg that is still alight |
| `aside.supper.1..7` `.yours` | Seats, at the height of the seat; the free one has been pulled out |
| `aside.grave.stone` | Middle of the headstone's bare face |
| `aside.lanterns.1..12` `.end` | Under each hook, in the order one walks away; the island |
| `aside.duel.knight` `.wolf` `.den` | The two in the ice; the den she stood in front of |
| `aside.chalk.eye` | The flame in the giant's eye |
| `aside.table.sun` | The seat of the chair the sun is about to sit down in |
| `secret.fall` `chest 50` | The cave behind the fall at the south end of the mere, 452 634: a lamp on the wrong side of the water, and a boat wider than the door |
| `secret.ribs` `camp secret 1` `chest 51` | Inside the dragon the hill has grown over, 732 415, north-east of the start: the way in is between two ribs on the south side |
| `furnace` `channel 1..28` `pit kiln` `den kiln` `chain 1..4` | Kilnhall: the furnace's mouth; places along the iron channels to light and to burn from; where Kiln comes up into the hall, and where he lies before; the bollards his chains are made fast to |
| `seat hald` `chair hald` `door high` `bed runa` `kiln folk 1..16` | Kilnhall: the fighting floor; the giant's palm he sits in; the arch between the halls; the doorkeeper's bed; who lives there (words/people.txt) |
| `seat amaranth` `chair amaranth` `door evenhall` `post evenhall` `glass evenhall` `dial evenhall` `shade evenhall` `shoes evenhall` `mirror 1..3` | The Evenhall: the fighting floor; his chair; the way in from the road; a child's measuring post with every notch at one height; an hourglass on its side; a dial with one hour; two shadows in the floor with nobody to them; what they all came in, in rows inside the gate; where the mirrors are held up to him |
| `fire <n>` `smoke <n>` | Every flame big enough to crackle, and every chimney that smokes |
| `shrine 1..n` | Wayside shrines |
| `sight castle|keep|lake|study|square|village|nave|forge|watch|light|giant` | Fine views |
