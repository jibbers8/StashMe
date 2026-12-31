#!/bin/bash
# Pictures for the readers: a sheet over each film and a strip of frames straight after one another. Three at a time, about a minute.
. "$(dirname "$0")/env.sh"; mkdir -p $B/pics; cd $B/pics
one() { # name dir
  n=$1; d=$2; [ $B/pics/$n.jpg -nt $d ] && [ -s $B/pics/$n.jpg ] && return
  f=($(ls $d/*.jpg 2>/dev/null | sort)); c=${#f[@]}; [ $c -lt 4 ] && return; k=$(( (c+19)/20 )); s=(); for ((i=0;i<c;i+=k)); do s+=(${f[i]}); done
  nice montage "${s[@]}" -resize 480x270 -tile 5x -geometry +2+2 -quality 85 $n.jpg; m=$((c/2)); [ $c -gt 12 ] && nice montage "${f[@]:$((m-4)):9}" -resize 640x360 -tile 3x -geometry +2+2 -quality 88 $n.close.jpg; }
export -f one; export B
# the newest film of a name wins, whoever made it
for d in $(ls -trd $H/run/*/drive/films/*/ 2>/dev/null); do n=$(basename $d); case $d in */main/*|*/burst/*) pre=;; */light/*) pre=light_;; */word/*) pre=word_;; */brain/*) pre=brain_;; */wyrm/*) pre=wyrm_;; */flesh/*) pre=flesh_;; *) continue;; esac; echo "$pre$n ${d%/}"; done | awk '{a[$1]=$2} END{for(k in a) print k,a[k]}' | xargs -P3 -L1 bash -c 'one $0 $1'
# stills: whatever lies in burst/shots/<sheet name>/
for d in $B/shots/*/; do [ -d $d ] || continue; n=$(basename $d); [ $n.jpg -nt $d ] || nice montage $(ls $d*.{png,jpg} 2>/dev/null) -resize 640x360 -tile 4x -geometry +2+2 -quality 88 $n.jpg; done
{ echo "name : minutes old : where the single frames are"; for f in *.jpg; do n=${f%.jpg}; n0=${n%.close}; src=$(ls -td $H/run/main/drive/films/$n0 $B/shots/$n0 $H/run/${n0%%_*}/drive/films/${n0#*_} 2>/dev/null | head -1); echo "$f : $(( ($(date +%s)-$(stat -c %Y ${src:-$f}))/60 )) : ${src:-single picture}"; done; } > index.txt
echo "$(ls *.jpg | wc -l) pictures"; need=$(cat $P/jobs/*.md | grep '^\*\*Pictures' | sed 's/.*there): //' | tr ' ' '\n' | grep -E '^[a-z][a-z0-9_]+$' | sort -u | grep -vE '^(every|sheet|in|the|index)$'); for n in $need; do [ -s $n.jpg ] || echo -n "$n "; done | sed 's/^/STILL MISSING: /'; echo
