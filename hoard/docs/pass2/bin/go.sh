#!/bin/bash
# go.sh [minutes, 20] : starts the clock and prints what to launch. Launching itself is the lead's (Agent tool).
. "$(dirname "$0")/env.sh"; m=${1:-20}; [ -f $B/commit ] || { echo "not ready: run ready.sh"; exit 1; }; mkdir -p $B/out
t=$(date +%s); f() { date -u -d @$1 +%T; }; echo $t > $B/start; echo $((t+(m-4)*60)) > $B/save; mkdir -p $B/old; [ -d $B/claims ] && mv $B/claims $B/old/claims.$t; mkdir -p $B/claims $B/work; [ -n "$(ls -A $B/out)" ] && mv $B/out $B/old/out.$t; mkdir -p $B/out; echo "start $(f $t)  SAVE $(f $((t+(m-4)*60)))  END $(f $((t+m*60)))  UTC" | tee $B/clock
for g in $H/run/*/pid; do p=$(cat $g 2>/dev/null); kill -0 $p 2>/dev/null && echo "a game is still running: $(basename $(dirname $g)) (stop it with h/g <tree> stop)"; done
echo "launch $(ls $P/jobs/[RC]*.md | wc -l) now: $(ls $P/jobs/[RC]*.md | xargs -n1 basename | sed 's/.md//' | paste -sd' ')"; echo "given out by next.sh to whoever is finished: $(ls $P/jobs/S*.md | xargs -n1 basename | sed 's/.md//' | paste -sd' ')"
