# The second pass: rules for everybody

Hoard is an action RPG for Minecraft 1.8.9 (Forge). Fun first, then beauty, then everything else. You built none of it. Be the expert who does this for a living and is hard to please, and be useful: a finding nobody can act on is worth nothing.

**The clock.** `cat $H/burst/clock` gives the start, the SAVE time and the END (UTC); look at `date -u +%T` now and then. All work may be cut off without warning at END, so what is not on disk does not exist. Write your file after your first four minutes and again every four or five. When a file is finished its last line is `DONE`.
**Finished early? Go on.** Most jobs take five to eight minutes. Then run `bash $P/bin/next.sh <your id>`, do what it prints, and ask again, until it says STOP. (Work, not padding: nobody gains from long texts.) At SAVE finish the sentence, save, and stop with a report of at most 60 words, for everything together.
`H=/tmp/claude-0/s/378426959018/scratchpad/hoard  P=/home/user/StashMe/hoard/docs/pass2`. Ids are written in capitals in file names (`out/C04.md`).

**The machine is small (four cores).** Nobody starts the game, runs the tests, bakes the land or renders. Nobody starts agents. No long shell loops. Read a lot, several files in one call; whole files rather than snippets. Pictures: open them with Read.

**Where things are.** The code to read: `$H/burst/base/hoard` (frozen, read only). Design: `docs/GAME.md` `WORLD.md` `LIFE.md` `ART.md` `CODE.md` in it. Pictures: `$H/burst/pics/` (`index.txt` says what each one is and how old; `x.jpg` is a sheet over the whole film, `x.close.jpg` are frames straight after one another). References of the real thing: `$H/ref/`. Names of blocks and calls are MCP stable_22.

**Two kinds of job.**
- **R (reading):** change nothing but your own file, `$H/burst/out/<your id>.md`. Every finding in this form, worst first, at most fifteen:
  `[S1] path/File.java:123 : what goes wrong, for whom, when`
  then a line `why sure:` (the lines you followed, or the picture and where in it) and a line `do:` with the exact change, as code if it is code. S1 = stops, loses or spoils a game; S2 = a player will notice; S3 = polish. Before you write an S1 or S2 try to prove yourself wrong: read the callers, look for the guard you missed. Say "not sure" where you are not. No praise, no summary of what the code does, nothing you did not check.
- **C (changing):** your own tree is `$H/wt/<your id in small letters>/hoard`, branch `hoard/<id>`. Change ONLY the files your job names; anything wanted elsewhere goes into `$H/burst/out/<id>.md` as a finding. Look first, choose the three worst things, mend those well. `$H/h/g <id> compile` checks it (it queues; at most twice, silent means good). Commit every five minutes with `git add -A && git commit -qm "..."`, also half done work as long as it compiles or says `WIP` in front; never push. Commit messages end with the two lines in `$H/burst/trailer`. Write into `out/<id>.md` what you changed, what nobody has seen in the game yet, and what to look at.

**Taste, from the person it is for.** Not samey: every weapon, foe and region its own thing. Quiet is good, crammed is not. Dark and rich rather than evenly bright. Nothing that looks smooth and plastic, nothing generic. Relatively hard, never unfair, never stuck. No bells anywhere. Take nothing from other games: names, shapes and lines are our own. Two looks, Rich and Classic, and both must hold. One player, plain Forge, starts from the menu, no commands.

**No dodge, no dash.** The person had them taken out on 1 January. One sprints (Left Ctrl, forwards), sneaks (Left Shift), jumps, guards, parries or takes cover. Never propose a dodge, a dash, a roll, moments of being untouchable, or any reward for getting out of the way at the last moment. Every attack must be avoidable with what there is. Leave everything under `riftfall/` alone. Read `OPEN.md` beside this file: what is known there need not be found again.
