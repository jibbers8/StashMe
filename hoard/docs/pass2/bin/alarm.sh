#!/bin/bash
# alarm.sh <percent> <latest HH:MM UTC today or tomorrow, as "YYYY-MM-DD HH:MM"> <window start epoch>
# Ends when our own estimate of the window's use reaches <percent>, or at the latest time.
D=$(cd "$(dirname "$0")"; pwd); end=$(date -u -d "$2" +%s); bad=0
while :; do
  o=$(python3 "$D/pace.py" "$3" 2>&1); p=$(grep -oP 'about \K[0-9]+(?=% of a window)' <<<"$o" | head -1)
  if [ -z "$p" ]; then bad=$((bad+1)); [ $bad -ge 5 ] && { echo "ALARM: pace.py gives no number: $o"; exit 1; }; else bad=0; [ "$p" -ge "$1" ] && { echo "ALARM $1%: $o"; exit 0; }; fi
  [ "$(date -u +%s)" -ge "$end" ] && { echo "ALARM by the clock ($2 UTC): $o"; exit 0; }
  sleep 60
done
