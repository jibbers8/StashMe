#!/bin/bash
# After the burst: one list of all findings, worst first, and what the fifteen trees hold.
. "$(dirname "$0")/env.sh"; cd $B/out; { for s in S1 S2 S3; do echo "# $s"; for f in $(ls | grep -iE '^[rcs][0-9]+\.md$'); do awk -v s="[$s]" -v f=${f%.md} '/^`?- *`?\[S[123]\]|^`?\[S[123]\]|^#+ *\[S[123]\]/{on=index($0,s)>0; if(on) print "\n" f ": " $0; next} on' $f; done; done; } > ../ALL.md
echo "files $(ls | wc -l); S1 $(grep -c '^[RCSc][0-9]*:.*\[S1\]' ../ALL.md) S2 $(grep -c '^[RCSc][0-9]*:.*\[S2\]' ../ALL.md) S3 $(grep -c '^[RCSc][0-9]*:.*\[S3\]' ../ALL.md)  -> $B/ALL.md"
for j in $P/jobs/[RC]*.md; do i=$(basename $j .md); [ -s $i.md ] || [ -s ${i,,}.md ] || echo -n "$i wrote nothing; "; done; echo
echo "checked: $(cat *.check.md 2>/dev/null | grep -c TRUE) true, $(cat *.check.md 2>/dev/null | grep -c FALSE) false, $(cat *.check.md 2>/dev/null | grep -c UNSURE) unsure; patches: $(ls *.patch 2>/dev/null | wc -l)"
for i in $(seq -w 15); do w=$H/wt/c$i; [ -d $w ] && echo "c$i: $(git -C $w rev-list --count $(cat $B/commit)..HEAD) commits, $(git -C $w status --porcelain | wc -l) files uncommitted, $(git -C $w diff --shortstat $(cat $B/commit))"; done
