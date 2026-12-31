# "Execute": the second pass in twenty minutes

For the lead (Claude). The person says **execute** (or "execute the 20 minute plan"); that word is the go for all of this. They want one five-hour window used up in the ~20 minutes before the weekly reset, on work Hoard needs anyway. Do not ask anything back; if they name a time or a number of minutes, use it.

`P=/home/user/StashMe/hoard/docs/pass2  H=/tmp/claude-0/s/378426959018/scratchpad/hoard`

## Before (whenever the base gets better; must be done by the time the word comes)
1. Merge the agents, full tests green (`h/g main test`), write commit and result into `$H/burst/tested`.
2. `h/g main build`, `h/g main start`, `bash $P/bin/film.sh` (all pictures from the frozen commit, 20 to 40 minutes; parts can be named). `index.txt` gives their age.
3. `bash $P/bin/ready.sh [commit]`: freezes the commit in `$H/burst/base`, lays out trees c01 to c15, makes the pictures.

## On the word
1. `bash $P/bin/ready.sh $(cat $H/burst/commit)` only if something is missing (`ls $H/burst`); do not start filming now. If the container was replaced and the scratchpad is empty: `ready.sh` makes base, trees and nothing else; go without pictures, leave out R24 to R33, R37, R40 and start S01 to S10 instead.
2. Stop running games (`h/g <tree> stop`). Agents still at work go on; they count too. No more than 64 at once altogether (55 jobs + the nine who may still be there = 64): the reserve only when some of them have finished.
3. `bash $P/bin/go.sh 20`. It prints clock, jobs and reserve.
4. **Launch all R and C jobs in one message**, one Agent call each: `subagent_type` general-purpose, `run_in_background` true, description = the job's title, no model given, prompt:
   > You are R01 in the second pass of Hoard, a Minecraft 1.8.9 mod. Read /home/user/StashMe/hoard/docs/pass2/RULES.md and /home/user/StashMe/hoard/docs/pass2/jobs/R01.md, then do that job by those rules, at once and without asking anything.

   If the message is too long for one go, two of thirty; no waiting between them.
5. In the background: `sleep 240; python3 $P/bin/pace.py` and again at 8, 12 and 16 minutes.
6. One job is about 0.9 M units (measured twice), 0.75% of a window; 55 jobs alone are only 40%. So whoever finishes asks `next.sh` for more: the reserve, then checking somebody else's findings, then patches of what holds. If "after 20 min" is still under 90% at 4 to 8 minutes and fewer than 64 are at work, start more agents with this prompt: "You are X01 in the second pass of Hoard. Read RULES.md (path as above), run `bash $P/bin/next.sh X01`, do what it says, and ask again until it says STOP." Over 130%: start nothing more. An agent refused at the start: once more, singly.
7. Notices of finished agents: a line at most, no reading of the reports now. The lead's own time goes into reading `out/*.md` marked S1.
8. Limit messages mean it worked. Everything is on disk.

## After (when there is limit again)
1. `python3 $P/bin/pace.py`, `bash $P/bin/collect.sh`.
2. Read `burst/ALL.md`: with the `.check.md` beside each; look at every S1 in the code oneself before mending it. Patches (`out/*.patch`) one by one: `git apply --check`, compile, test. Fifty people in a hurry are sometimes wrong. Throw away what is not so.
3. The c trees one at a time: read the diff, compile, merge, tests; then the game and pictures for everything nobody has seen. Reject what looks worse than before.
4. Hand the S2 list out by area, then film again. Tell the person what came of it, honestly: how much of the window was used, how many findings held.

## What is not certain
- Fifty at once has not been tried here; two have. Whether the service lets all start in the same minute shows at step 6.
- 121.3 M units for a whole window is measured from one window (31 December, 15:46 to 19:55 UTC) with a guessed weighting. The person's page Settings > Usage is right where the two differ.
- If the weekly limit runs out first, it ends earlier.

## Locking in (asked for by the user, 31 Dec 22:36 UTC: "when the current session is at 90 or 95% lock in the execute tasks/update em")

The true percentage cannot be read from here; `pace.py` estimates it (window from 20:40, reset 01:40 UTC). `alarm.sh` rings twice.

1. **At about 80%, the safety lock.** Tell the agents to commit what works. Merge, compile, full tests. If green: `ready.sh <commit>`, write `burst/tested`, push.
2. **At about 90%, the final lock.** Agents commit and stop, no new work. Merge only what is finished; full tests; if they fail, stay on the safety lock. Then bring the jobs up to date in `bin/jobs.py`: take out what is mended, add what is still weak or unchecked (from the agents' last reports), generate `jobs/*.md` anew, `ready.sh <commit>`, `stock.sh`, push. Tell the user which commit is locked and what changed in the jobs.
3. After that nothing changes until the user says "execute". Do not start the pass by yourself.
