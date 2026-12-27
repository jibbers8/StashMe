# Riftfall network contract

One NBT message each way (`net/Net.java`). Keys are exact. Colours are 0xRRGGBB ints.
Enum values travel as ordinals of the enums in `com.riftfall.core`.

## Server to client

| Type | Contents |
|---|---|
| STATE (every 5 ticks in a run) | `floor` int (zero-based), `act` int, `title` string, `objective` string, `progress` float 0..1 or -1, `fight` bool, `room` int (index into MAP rooms, -1 if none), `gold` int, `ult` float 0..1, `cd` int[2] ticks left, `cdMax` int[2], `dash` int, `dashMax` int, `dashCd` int, `dashCdMax` int, `cls` string (PlayerClass name), `pending` int, `downed` bool, `downTicks` int (bleed-out left), `revive` float 0..1, `party` list of {`name`, `hp` float, `max` float, `shield` float, `downed` bool}, optional `boss` {`name`, `hp`, `max`, `phase` int}, `kills` int, `time` int ticks, `heat` int |
| MAP | `ox`,`oz` int (floor origin; room centre = origin + cell*38 + 19), `rooms` list of {`x`,`z` grid ints, `type` RoomType, `doors` bitmask N1 E2 S4 W8, `reward` RewardType, `color` int, `cleared` bool, `seen` 0 unknown / 1 adjacent / 2 visited} |
| BUILD | `cls` string, `boons` list of {`id`, `lvl` int}, `relics` string list, `stats` string list (already formatted), `weapon` compound (see `ItemRiftWeapon.read`) |
| CHOICE | `id` int, `title`, `sub` strings, `color` int, `closable` bool, `cards` list and `footer` list of {`icon` ItemStack compound (may be absent), `title`, `tag` (small caption such as "Rare"), `color` int, `lines` string list (wrap them), `cost` string, `on` bool} |
| CLOSE | empty: close the choice screen |
| MENU | open or refresh the altar screen: `shards` int, `upgrades` int[] (MetaUpgrade), `cls` string, `unlocked` bitmask (PlayerClass ordinals), `pacts` int[] (Pact), `maxHeat` int, `runs`,`wins`,`kills`,`bestFloor` ints, `members` list of {`name`, `cls`, `ready`, `leader`, `you`, `below` (in a run)}, `leader` bool, `inRun` bool, `hub` bool (the world Play keeps), `saved` {`cls`, `floor`, `time`, `worth`} only if a run is waiting there, `push` bool (refresh an open menu, do not open one), `note` string (why something was refused), `daily` string, `codexBoons` string list, `codexRelics` string list |
| TELEGRAPH | `t` Shape.Type, `x`,`y`,`z` double (y = floor surface), `a`,`b`,`yaw` float, `ticks` int, `color` int |
| NUMBER | `x`,`y`,`z` float, `v` float, `c` int: 0 normal, 1 crit, 2 burn, 3 lightning, 4 bleed, 5 heal, 6 player hurt, 7 execute, 8 dodge, 9 gold, 10 blocked |
| TITLE | `a`, `b` strings, `color` int |
| SUMMARY | `outcome` Scaling.Outcome, `floor`, `rooms`, `kills`, `time`, `shards`, `heat` ints, `damage` float, `seed` string, plus the BUILD keys |
| END | empty: the run is over, drop all HUD state |
| BEAM | lightning arc: `ax`,`ay`,`az`,`bx`,`by`,`bz` float, `c` int |

## Client to server

| Type | Contents |
|---|---|
| PICK | `id` int, `i` int (cards first, then footer continues the numbering) |
| DISMISS | `id` int (only sent when closable) |
| SKILL | `slot` int 0..2 |
| DASH | `dir` float: degrees to add to the player's yaw (0 forward, 90 right, 180 back, -90 left) |
| PENDING | empty: open the next unclaimed reward |
| ACTION | `a` string, `i` int, `v` int, `s` string. `class` (s = PlayerClass name; buys it if locked), `buy` (i = MetaUpgrade), `pact` (i = Pact, v = rank), `start` (s = seed or empty), `daily`, `resume` (the hub only: pick the saved run up), `ready` (i = 1 or 0), `abandon`, `refresh` |
