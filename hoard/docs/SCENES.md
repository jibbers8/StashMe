# Scenes

A scene is a few lines of text: who stands where, what the eye sees, light, silence, music, words. `rpg/story/Scene.java` reads it, `client/tale/Acted.java` plays it, `game/Scenes.java` shows it from the server.

## To show one
- **On the server**: `Scenes.play(player, "hald.rise", () -> lord.wake());` Everybody within sixty blocks of that player sees it, nobody is hurt while it lasts (and 1.5 s after), and the Runnable runs on the server when the last of them has his own eyes back. Without a third argument it just plays.
- **On the client** (package `game.client.tale`): `Acted.play("hald.rise")`. Seen by us alone, changes nothing.
- What is between the quotes is a file, `words/scenes/hald.rise.txt`; or, if there is more than one word, the scene itself: `Scenes.play(p, "shot face hald for 2; say hald \"Sit down.\"; title hald")`. Lines or semicolons, it is all the same.
- In the driver: `scene hald.rise` (or the words), and `film` before it. Space held hurries any scene, so nothing that matters may happen in one: put that into the Runnable.
- `after.guest fenn.aunt` is the file `after.guest` with `fenn.aunt` wherever it says `somebody`: one scene for several people.
- One file to a scene, so that two people never edit the same one. `SceneTest` reads them all.

Each line happens when the one before it is done. `for 2` at its end is how long the next one waits; without it a line takes no time (`say` takes as long as it takes to read, `title` and `word` 4.5 s, unless `for` says otherwise: `title hald for 0` goes on at once and stands there meanwhile). `within 3` in its place takes the three seconds as well, but nobody waits for it: two who walk side by side.

## Places
A place is `[who] [ahead] [right] [up]`, in blocks. `who` is a person's id from people.txt, the kind of a foe (`hald`, `goblin_cutter`), somebody the scene has put there, `me`, or nobody: then it counts from the mark the scene is `at`. Ahead is the way that one faces (the way the mark looks). Without an up, whoever is cast stands on whatever there is to stand on. Up is from his feet, `~.2` from his eyes. `-> hald` alone looks at his eyes.

## What there is
| | |
|---|---|
| `at seat hald` `at throne 2 0 0` | everything after this counts from that mark. Without it, from where we stand |
| `shot face hald` | close, from a little to one side, whichever has room; creeps nearer. Add `left` or `right` to choose, `fov 36` for closer |
| `shot low hald` `shot full hald` `shot wide hald` | from below; head to foot; the man and the room |
| `shot over me hald` `shot two me hald` | past one's shoulder at the other; both from the side. `me` is then drawn, in what one wears and holds |
| `cam 9 2 .6 -> hald fov 40` | a cut to there, looking there |
| `go 4 0 1.5 -> hald for 3` | from wherever the eye is, gliding. `go` works after any shot |
| `own` | our own eyes again, before the end |
| `cast pell at 2 1 facing me` `cast guard1 as townsman_3 at 1 -3` | somebody is put there. Without `at`, where the real one is |
| `walk pell to 4 0 for 3` `turn pell to me` `look pell to hald` | without `for` at a walk. `look` is only the head, and holds |
| `act pell nod` `mood pell sit` | any act of that body (`nod shrug point laugh sigh wave`, or a lord's own); stand sit sleep eat talk dance cower flat sing lead haul carry table |
| `hide hald` `gone pell` | the real one is not to be seen; the one we put there goes |
| `say hald "You let the cold in."` | his voice, his mouth, the words below. A second pair of quotes is another name for him |
| `title hald` | announces a lord: his cloth, his name, his seat, his house's words (`rpg/Lord.java`) |
| `word "Spring" "It had been under a dragon"` | large words in the middle |
| `silence 5` | music and air hold their breath: say it first, before the face |
| `music lord.hald` `music dead` `music none` | a lord's goes on into the fight; others end with the scene |
| `now` | the country does its part of it at this moment: whatever was given to `Scenes.play` for that |
| `sound clang at hald vol 1 pitch .9` | without `at`, in our ears |
| `dark 1 for 1` `dark 0 for 2` `grey .6` | the light goes, and comes back |
| `flames .2 for 1.5` | every flame in the land lies low: 1 is as always |
| `lamp at hald 2 1 2.5 colour ffaa55 much 1.6 reach 9 as fire` `unlit fire` | a light for as long as the scene lasts |
| `shake .4` `wait 1.5` | |
| `leave to hald` | when we have our eyes back they look there. Last line of anything before a fight |

Whoever does something in a scene is an actor in place of the real one, who is not seen for so long and has not moved. If he is to be somewhere else afterwards, move the real one in the Runnable.

## How to cut one
Silence first, then the room, then the man, then his face, and the name only when one has seen him. Two to three seconds a shot, and under twelve before a fight: one sees it again every time one has lost (show it the first time, and after that only `title`). No more than one thing that moves the eye.
