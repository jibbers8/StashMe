# COOP: the same evening, with friends

The player, 31 December: **"oh I want it to be multiplayer! or at least mp compatible"**. So: one to four friends in one country, together. Alone it stays exactly as good as it is; nothing below may cost the lone player anything.

## The rules
1. **One country, one story.** The story, what is freed, camps cleared, doors and chests opened belong to the world. Whoever does a thing does it for everybody there. Somebody who joins late stands where the story stands.
2. **Your own person.** Weapons, spells, skills, charms, candle-ends, flasks, settings and *your own hatchling with your own name for it* belong to each player and are saved with them. Loot is not raced for: each finds their own.
   Who joins late gets a starting weapon and as many skill points and smith's levels as the story has given so far, so that nobody is a passenger.
3. **You see each other.** Friends are drawn by our renderer as people of this country, with the weapon they hold, their blows, guard, dodge, casting, falling, and their dragon. What a blow does (spark, sound, number, the foe's flinch) shows to everybody near.
4. **The server decides.** Never trust a client with more than what its own weapon touched. No blow hurts a friend. Primes are shared: one casts, the other strikes, and it goes off. That is the best reason to play together, so make it loud. What a friend has left on them goes off larger, with a sound of its own, and both get focus (`rpg.Together`).
5. **Time is nobody's.** With two or more, the server never slows and nothing pauses. The short stop at a blow stays, in our own picture only (no longer than .1 s, never moving us out of step). A parry's and a Reckoning's slow time become camera, sound and light.
6. **Foes know there are more of you.** Health up by about .6 of itself for each further friend, poise by .3; more of them dare to attack at once, and never all at one player. A foe goes for whoever is near, hurt it last, or stands alone. Fights are for everybody within reach.
7. **Falling.** With friends about you go down, not out: 20 s on your knees in which a friend can pull you up (hold E, 2.5 s, a third of your health); a blow on the friend breaks it off. Nobody left standing: everybody wakes at the last hearth. Whoever does not want to wait holds E and lets go.
8. **Scenes** (hatching, a dragon freed, the ending) are seen by everybody in the country, together. A talk is one player's; the others near hear the lines. A board (pack, map, shop) stops nobody else.
9. **Dragons.** Everybody near is in the fight and everybody is told it is won. Vesper: each on their own dragon.
10. **Getting in.** In the menus, no commands: "Let friends in" on the pause board, "Join a friend" on the title. A server with the mod must work too: nothing of the client may be loaded there.

## What the code already has, and where it is meant for one
Has: server decides health, loot, deaths (`EntityFoe`, `Fighter`); foes look through all players; `Wire.to` / `toAll`; `Hero`, `Story`, `Kit`, `Fighter` are one per player, by name.
For one: `Story.tale` is per player (rule 1); `Pace.speed` (rule 5); `Wyrm.winner()` and the pages of who is beaten; `Hero.page` holds country facts beside personal ones; nobody draws another player; `Hardness` and settings are one static;
statics such as `Band.nerve`, `Lairs.TOLD`, `Shots.MOVING`, `Combat.SECOND/HELD` to be checked; scenes and boards hold the world still; `Wire.ClientSide` names `Minecraft`.

## Still for one
What stage 1 has left as it was, by whose it is. Nothing here breaks when two play; it is only not yet as the rules want it.

**steel** (fight, hero, arms)
- Rule 7 is done: `rpg.Down` has the rules, `fight.Downs` does it, `Friends` shows it. Foes leave whoever is on his knees alone. When a dragon is beaten, whoever is still down gets up. Over an abyss nobody goes down, only out.
- Rule 5: `Feel` no longer slows with friends about, but a parry and a Reckoning have nothing yet in place of their slow time.
- `Combat.strike(EntityPlayerMP, ..)`: a charm or skill that slows or stops foes does so for everybody near; to be tried with two.

**brain** (foe)
- Rule 6 is in (`rpg.Crowd`), but has not been fought through with two.
- `Camps`, `Lairs`, `Wyrm`: who is dead and which ways are open is the country's own page now (`coop.Country`), saved with the world. `lastGasp` looks at one of us only. Who wins while somebody is away gets him the story's gifts and the growing of his dragon, not the coins.
- `Vesper.us` is one player, and the fight looks for that one's dragon.

**word** (ui, tale, story)
- Rule 1: the country keeps the tale (`coop.Country`, page "story"), and each of us a copy of it (`Tale.join`). Who comes in takes the story from there, and by name, once, what it has handed out meanwhile (`Handed`); what was bought, forged or met by the way stays with its owner. The first to come in with an old save founds it. Two who talk to the same person at once may both be thanked.
- A late joiner's dragon is called Ember until somebody asks him.
- Rule 8: hatching, a dragon freed and the ending are shown to one, and the lines of a talk are heard by one.
- `Books` on the title reads the page of the one whose save it is.
- `Hardness` is the host's; the board still lets a guest choose, and it does nothing there. It ought to say so.

**roam**
- What happens by the road is the same for all who are near (`Passing.together`), but it has not been seen with two. Foes roused by it are put there by each client that asks (`Roads` "rouse"), so there may be twice as many.
- `client/roam`: what hands do in the world (levers, doors, picking up) is seen only by whoever does it.

**light** (Eyes and renderer)
- `Eyes` still draws the hands of one. Friends come in as a `Prop` (`client/Friends`): their spells are simple ones made there, not the ones `Spells` makes for our own hands, and arrows of theirs are not seen flying.
- A friend's dragon has its place, its way and its acts, but not its breath.
- Two with their dragons have been seen, at the lowest quality and on a busy machine; what three or four cost has not been measured.

## Order
1. **Together at all**: two games on this machine, one lets the other in; both see each other move and strike, fight one camp, walk, talk, nobody crashes, the lone game is unchanged, all tests pass.
2. **One story**, saved with the world, old saves carried over. Late joiners. Falling and pulling up.
3. **Feel**: shared detonations, foes that spread, dragons with two, each region with two.

Tests for the rules that need no Minecraft go beside the others (one story from two players' deeds; who gets what; health for 1 to 4).
A picture of two friends in one fight, taken from a third's eyes, is the measure of done.
