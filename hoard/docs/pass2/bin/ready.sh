#!/bin/bash
# Before the burst (any time, again whenever the base is better): freeze a tested commit, lay out the 15 trees, make the pictures, say what is missing.
. "$(dirname "$0")/env.sh"; c=${1:-$(git -C $REPO rev-parse HEAD)}; c=$(git -C $REPO rev-parse $c); python3 $P/bin/jobs.py
if [ -d $B/base ]; then git -C $B/base checkout -q --detach $c; else git -C $REPO worktree add -q --detach $B/base $c; fi
for i in $(seq -w 15); do t=c$i; w=$H/wt/$t
  if [ ! -d $w ]; then git -C $REPO worktree add -q -B hoard/$t $w $c
  elif [ -z "$(git -C $w status --porcelain)" ] && git -C $w merge-base --is-ancestor HEAD $c; then git -C $w merge -q --ff-only $c
  else echo "$t holds work of its own: left alone"; fi; done
echo $c > $B/commit; bash $P/bin/stock.sh; echo "frozen: $(git -C $REPO log -1 --format='%h %s' $c)"; echo "tests of it: $(cat $B/tested 2>/dev/null)"
