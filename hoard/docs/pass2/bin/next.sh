#!/bin/bash
# next.sh <your id> : the next thing to do for whoever has finished. First the reserve, then checking what somebody else found,
# then making patches of what was checked. Each is given out once.
. "$(dirname "$0")/env.sh"; me=$1; [ -n "$me" ] || { echo "next.sh <your id>"; exit 1; }; mkdir -p $B/claims $B/out; exec 6>>$B/claims.lock; flock 6
now=$(date +%s); s=$(cat $B/start); save=$(cat $B/save 2>/dev/null || echo $((s+960))); [ $now -ge $((save-90)) ] && { echo "STOP: too late for something new. Save and report."; exit; }
claim() { [ -e $B/claims/$1 ] && return 1; echo "$me $(date -u +%T)" > $B/claims/$1; }
for j in $P/jobs/S*.md; do i=$(basename $j .md); claim $i && { echo "Do $j next, by the same rules. Your file for it: $B/out/$i.md"; exit; }; done
# not one's own work, and only what is finished: DONE stands in the last line of a file that is
for f in $(ls -tr $B/out/*.md 2>/dev/null); do i=$(basename $f .md); case $i in *.check|*.fix) continue;; esac; [ $i = $me ] && continue; tail -3 $f | grep -q '^DONE' || continue
  grep -q "^$me " $B/claims/$i 2>/dev/null && continue; claim check.$i && { cat <<X
Check $f, written by somebody else. For every S1 and S2 in it (then S3 while there is time): open the code or the picture yourself and try to PROVE IT WRONG: read the callers, the guard they may have missed, whether it can happen at all in a game played normally. Write $B/out/$i.check.md: one line for each, \`[S1] short name : TRUE | FALSE | UNSURE\` and one line why, with file and line. Correct a "do:" that would break something else. Then add what they missed right beside it. Last line: DONE.
X
exit; }; done
for f in $(ls -tr $B/out/*.check.md 2>/dev/null); do i=$(basename $f .check.md); tail -3 $f | grep -q '^DONE' || continue; grep -q 'TRUE' $f || continue; grep -q "^$me " $B/claims/check.$i && continue; claim fix.$i && { cat <<X
Make patches of what was found TRUE in $f (findings: $B/out/$i.md). One file for each, $B/out/$i.<n>.patch, as \`git diff\` would write it against $B/base (paths from the top of the repository, a/hoard/...), the smallest change that mends it. Copy the file to a directory of your own under $B/work/$me, edit there, diff, and prove it with \`git -C $B/base apply --check\`. Do not touch $B/base itself. Nothing is compiled here: read twice. Then $B/out/$i.fix.md: a line for each patch, what it mends, what to look at in the game. Last line: DONE.
X
exit; }; done
# nothing finished yet to go on with
n=$(ls $B/claims | grep -c '^again' ); [ $n -lt 40 ] && claim again.$me && { echo "Nothing to hand out this minute. Go through your own area a second time with the opposite eye (what is MISSING, not what is wrong), add to your own file, keep DONE as its last line, then ask again."; exit; }
echo "STOP: nothing left. Report."
