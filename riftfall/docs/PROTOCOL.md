# Riftfall network contract

One NBT message each way (`net/Net.java`). Keys are exact. Colours are 0xRRGGBB ints.
Enum values travel as ordinals of the enums in `com.riftfall.core`.

## Server to client

| Type | Contents |
|---|---|
| STATE (every 5 ticks in a run) | `floor` int (zero-based), `act` int, `title` string, `objective` string, `progress` float 0..1 or -1, `fight` bool, `room` int (the `i` of a MAP room, -1 if none), `gold` int, `ult` float 0..1, `cd` int[2] ticks left, `cdMax` int[2], `dash` int, `dashMax` int, `dashCd` int, `dashCdMax` int, `cls` string (PlayerClass name), `skills` int[3] (Ability ordinals), `pending` int, `downed` bool, `downTicks` int (bleed-out left), `revive` float 0..1, `party` list of {`name`, `hp` float, `max` float, `shield` float, `downed` bool, `cls` string, `down` int (bleed-out ticks left, only while downed)}, `fx` int[] (four for each thing on the player: Status ordinal, ticks left, ticks it started with or 0 if it has no clock, count or 0), optional `boss` {`name`, `hp`, `max`, `phase` int}, `kills` int, `time` int ticks, `heat` int |
| MAP | `ox`,`oz` int (floor origin; room centre = origin + cell*44 + 22), `steps` int (from the landing to the boss, both counted), `been` list of {`type`, `reward`, `color`} (one for each step taken), `rooms` list of the rooms standing now, which is this one and those behind its doors: {`i` int (which room it is), `x`,`z` grid ints, `type` RoomType, `doors` bitmask N1 E2 S4 W8, `reward` RewardType, `color` int, `cleared` bool, `seen` 0 unknown / 1 adjacent / 2 visited} |
| BUILD | `cls` string, `skills` int[3] (Ability ordinals, which need not be those of `cls`), `boons` list of {`id`, `lvl` int}, `relics` string list, `stats` string list (already formatted), `weapon` compound (see `ItemRiftWeapon.read`; its `affixes` are Affix names, and the ones from REFRIGERATED on act instead of adding to a stat) |
| CHOICE | `id` int, `title`, `sub` strings, `color` int, `closable` bool, `cards` list and `footer` list of {`icon` ItemStack compound (may be absent), `title`, `tag` (small caption such as "Rare"), `color` int, `lines` string list (wrap them), `cost` string ("70 gold" is drawn as an icon and the number: the ending marks a price and is never shown), `on` bool, `patron`, `patron2` (Patron names, absent unless a system makes the offer), `ico` (key on the icon sheet, such as "boon/hex"; used instead of `icon`), `lvl`,`max` int (level this would reach, only for things with levels), `with` string list (what the player has that it goes with), `missing` string (what it has no use without, a Tag label), `opens` (id of the hybrid it would open), `story` (who lost it: not rules, absent for most cards)}. In `lines`, "7>10" is an old and a new value, and "10<7" one that got worse |
| CLOSE | empty: close the choice screen |
| MENU | open or refresh the class screen: `shards` int, `grown` string list (Unlock ids; one a client does not know is ignored; a pack of kind PLACES holds names of places), `fresh` string list (the ones grown since the last shift), `felled` bitmask (bosses put an end to, by floor), `kits` {PlayerClass name: {`tool` WeaponType name, `first`, `second` Ability names}}, `refund` int (seeds given back for the old upgrades, only until `noted`), `cls` string, `unlocked` bitmask (PlayerClass ordinals), `pacts` int[] (Pact), `maxHeat` int, `runs`,`wins`,`kills`,`bestFloor` ints, `members` list of {`name`, `cls`, `ready`, `leader`, `you`, `below` (in a run)}, `leader` bool, `inRun` bool, `hub` bool (the world Play keeps), `saved` {`cls`, `floor`, `time`, `worth`} only if a run is waiting there, `push` bool (refresh an open menu, do not open one), `note` string (why something was refused), `daily` string, `codexBoons` string list, `codexRelics` string list |
| TELEGRAPH | `t` Shape.Type, `x`,`y`,`z` double (y = floor surface), `a`,`b`,`yaw` float, `ticks` int, `color` int, `own` bool (thrown by the party, so drawn faintly in `color`; everything else is drawn in the danger colour), `id` int: whose it is, if anyone's. The mark goes when they die or are stopped |
| NUMBER | `x`,`y`,`z` float, `v` float, `c` int: 0 normal, 1 crit, 2 burn, 3 lightning, 4 bleed, 5 heal, 6 player hurt, 7 execute, 8 dodge, 9 gold, 10 blocked, 11 mostly held off by a boss that has taken as much as it can at once |
| TITLE | `a`, `b` strings, `color` int. With `a` empty and more than 28 characters in `b`, it is drawn as an announcement by the city. `low` bool: small and low down, for names that would cover the thing they name. With `grow` (an Unlock id) nothing else is read: that has just become possible to grow, and a small sign says so |
| SUMMARY | `outcome` Scaling.Outcome, `floor`, `rooms`, `kills`, `time`, `shards`, `heat` ints, `damage` float, `seed` string, `opened` string list (Unlock ids that this shift made it possible to grow), plus the BUILD keys |
| END | empty: the run is over, drop all HUD state |
| BEAM | lightning arc: `ax`,`ay`,`az`,`bx`,`by`,`bz` float, `c` int |
| SWING (20) | somebody starts a move: `e` entity id, `w` WeaponType, `m` byte (place in the chain; 100 second action, 101 letting go of one, 102 hands idle), `l`,`h` short (length and hit tick, attack speed included), `r` bool (rang true). With `s` byte (Ability) it is a skill instead, and only `e` and `s` count |
| ARMS (21) | the rest of somebody's weapon, whenever it changes: `e` entity id, `heat` float, `out` short (ticks the candle stays out), `stars` byte, `away` bool (axe in the air), `riposte` bool, `cd`,`cdMax` short, and while a hum is held `on` entity id, `bx`,`by`,`bz`, `ramp` float |
| FX (22) | draw something: `k` ordinal of core.Fx (only ever add at the end), `x`,`y`,`z` float, `t` short ticks, and what that kind asks for: `a`,`b`,`yaw`,`pitch`,`bx`,`by`,`bz` float, `c` int color, `e` entity id to follow. An IMPACT's `b` is what struck (WeaponType, or 32 + Ability, or -1 for a wall) plus 64 times the flags in core.Fx: 1 crit, 2 kill, 4 rang true, 8 from far off. At most a few are sent for any one tick, see run.Contact |
| TRAP (23) | a flytrap in the room is about to bite: `x`,`z` double (which one), `bx`,`bz` double (where), `ticks` int until it does, `chew` int before it can again. The mark on the floor is an ordinary TELEGRAPH |
| HURT (24) | somebody has just been hurt by an enemy: `x`,`z` double, where that enemy stands. The edge of the screen lights up on that side |

## Client to server

| Type | Contents |
|---|---|
| PICK | `id` int, `i` int (cards first, then footer continues the numbering) |
| DISMISS | `id` int (only sent when closable) |
| SKILL | `slot` int 0..2 |
| DASH | `dir` float: degrees to add to the player's yaw (0 forward, 90 right, 180 back, -90 left) |
| PENDING | empty: open the next unclaimed reward |
| ACTION | `a` string, `i` int, `v` int, `s` string. `class` (s = PlayerClass name; buys it if locked), `buy` (s = Unlock id), `tool` (s = WeaponType name), `skill` (s = Ability name; it knows its own slot), both for the trade on shift and refused if not unlocked, `noted` (the refund has been read), `pact` (i = Pact, v = rank), `start` (s = seed or empty), `daily`, `resume` (the hub only: pick the saved run up), `ready` (i = 1 or 0), `abandon`, `refresh` |
| HANDS (20) | `b` int (0 attack, 1 use), `on` bool: the button went down or came up. The server runs the same `core.Cadence` as the client and decides what was hit |
