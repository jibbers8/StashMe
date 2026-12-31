# COOP: the same evening, with friends

The player, 31 December: **"oh I want it to be multiplayer! or at least mp compatible"**. So: one to four friends in one country, together. Alone it stays exactly as good as it is; nothing below may cost the lone player anything.

## The rules
1. **One country, one story.** The story, what is freed, camps cleared, doors and chests opened belong to the world. Whoever does a thing does it for everybody there. Somebody who joins late stands where the story stands.
2. **Your own person.** Weapons, spells, skills, charms, candle-ends, flasks, settings and *your own hatchling with your own name for it* belong to each player and are saved with them. Loot is not raced for: each finds their own.
   Who joins late gets a starting weapon and as many skill points and smith's levels as the story has given so far, so that nobody is a passenger.
3. **You see each other.** Friends are drawn by our renderer as people of this country, with the weapon they hold, their blows, guard, dodge, casting, falling, and their dragon. What a blow does (spark, sound, number, the foe's flinch) shows to everybody near.
4. **The server decides.** Never trust a client with more than what its own weapon touched. No blow hurts a friend. Primes are shared: one casts, the other strikes, and it goes off. That is the best reason to play together, so make it loud.
5. **Time is nobody's.** With two or more, the server never slows and nothing pauses. The short stop at a blow stays, in our own picture only (no longer than .1 s, never moving us out of step). A parry's and a Reckoning's slow time become camera, sound and light.
6. **Foes know there are more of you.** Health up by about .6 of itself for each further friend, poise by .3; more of them dare to attack at once, and never all at one player. A foe goes for whoever is near, hurt it last, or stands alone. Fights are for everybody within reach.
7. **Falling.** With friends about you go down, not out: 20 s in which a friend can pull you up (hold E, 2 s, hearth-light, a third of your health). Nobody left standing: everybody wakes at the last hearth.
8. **Scenes** (hatching, a dragon freed, the ending) are seen by everybody in the country, together. A talk is one player's; the others near hear the lines. A board (pack, map, shop) stops nobody else.
9. **Dragons.** Everybody near is in the fight and everybody is told it is won. Vesper: each on their own dragon.
10. **Getting in.** In the menus, no commands: "Let friends in" on the pause board, "Join a friend" on the title. A server with the mod must work too: nothing of the client may be loaded there.

## What the code already has, and where it is meant for one
Has: server decides health, loot, deaths (`EntityFoe`, `Fighter`); foes look through all players; `Wire.to` / `toAll`; `Hero`, `Story`, `Kit`, `Fighter` are one per player, by name.
For one: `Story.tale` is per player (rule 1); `Pace.speed` (rule 5); `Wyrm.winner()` and the pages of who is beaten; `Hero.page` holds country facts beside personal ones; nobody draws another player; `Hardness` and settings are one static;
statics such as `Band.nerve`, `Lairs.TOLD`, `Shots.MOVING`, `Combat.SECOND/HELD` to be checked; scenes and boards hold the world still; `Wire.ClientSide` names `Minecraft`.

## Order
1. **Together at all**: two games on this machine, one lets the other in; both see each other move and strike, fight one camp, walk, talk, nobody crashes, the lone game is unchanged, all tests pass.
2. **One story**, saved with the world, old saves carried over. Late joiners. Falling and pulling up.
3. **Feel**: shared detonations, foes that spread, dragons with two, each region with two.

Tests for the rules that need no Minecraft go beside the others (one story from two players' deeds; who gets what; health for 1 to 4).
A picture of two friends in one fight, taken from a third's eyes, is the measure of done.
