#!/bin/bash
# film.sh [part...] : every picture the readers need, from the lead's game (h/g main start first; it waits its turn). Parts: tour looks zoo weapons dragons walk
. "$(dirname "$0")/env.sh"; G=$H/h/g; R=$H/run/main; D=$R/drive; parts=${*:-tour looks zoo weapons dragons walk}
for i in $(seq 600); do grep -q "successfully loaded\|Created: .*textures" $R/client.log && break; sleep 3; done; sleep 6
do_() { $G main do 290 2>&1 | grep -v "^ \|^shot\|^filmed" | cut -c1-200; }
take() { mkdir -p $B/shots/$1; for s in ${@:2}; do [ $D/shots/$s.png -nt $R/pid ] && cp $D/shots/$s.png $B/shots/$1/; done; }
look() { echo "place $1
wait 30
nofoes
draw 8
wait 10
draw 4
shot $2"; }
printf 'begin\nwait 60\nrich 1\nfine 0\nstate\n' | do_
for p in $parts; do echo "== $p $(date -u +%T)"; case $p in
tour) (echo "hud 0"; for s in vale lake downs mere falls square village castle keep tower study; do look "sight $s" t_$s; done) | do_
  (for s in sorrow watch sallows nave cold giant forge light sea; do look "sight $s" t_$s; done; look "camp rustwood 1" t_camp1; look "camp rustwood 3" t_mill; look "door orrin" t_orrin; look "crypt 1" t_crypt; look "camp cold 1" t_mine; look "door west" t_west; look "door inn" t_inn; look "door smithy" t_smithy; look "door hall" t_hall; look "door chapel" t_chapel) | do_
  take tour_vale t_vale t_lake t_downs t_mere t_falls; take tour_wood t_sorrow t_watch t_camp1 t_mill; take tour_marsh t_sallows t_nave t_orrin t_crypt t_village; take tour_cold t_cold t_giant t_forge t_mine; take tour_west t_sea t_light t_west; take tour_town t_square t_inn t_smithy; take tour_castle t_castle t_keep t_tower t_study t_hall t_chapel;;
looks) (echo "hud 0"; for r in 0 1; do echo "rich $r"; for s in vale square sorrow nave forge sea; do look "sight $s" r${r}_$s; done; done; echo "rich 1") | do_
  take classic r0_{vale,square,sorrow,nave,forge,sea}; take rich r1_{vale,square,sorrow,nave,forge,sea};;
zoo) a="goblin_cutter goblin_shield goblin_archer goblin_drummer goblin_lobber goblin_miner bones bones_archer drowned candle_wight hollow_armour armour_captain"; b="ogre wolf boar leech_hound will_o_wisps frost_imp stone_troll ice_wolf hedge_mage sun_cultist gilded_knight gilded_archer gilded_champion"
  (echo "hud 0
place start
look 95 8
wait 20"; for k in $a $b; do echo "nofoes
band $k 1 4.5
wait 22
draw 3
shot z_$k"; done; echo nofoes) | do_; take zoo $(printf 'z_%s ' $a); take zoo2 $(printf 'z_%s ' $b);;
weapons) W=(squire candlewright gatekeeper heron fetch woodsplitter miller patience floe longdrop cutpurses wasps briar flintsteel poacher threestring kitestring longwait crook chandelier dowser snuffer)
  for h in 0 11; do (for w in ${W[@]:$h:11}; do echo "place start
look 95 4
nofoes
wield $w
wait 22
band ogre 1 4.6
wait 3
hold attack 1
film c_$w 56 20 4
filmed
hold attack 0
wait 6"; done; echo state) | do_; done
  for h in 0 11; do n=weapons$((h/11+1)); (cd $D/films; for w in ${W[@]:$h:11}; do montage $(ls c_$w/*.jpg | sed -n '2~2p' | head -7) -resize 270x152 -tile 7x1 -geometry +1+1 $B/row_$w.png; done; montage $(printf "$B/row_%s.png " ${W[@]:$h:11}) -tile 1x -geometry +0+0 $B/pics/$n.jpg); done;;
dragons) for d in haw:hawthorn dirge:dirge kiln:kiln vesper:vesper; do n=${d%:*}; l=${d#*:}; echo "hud 1
nofoes
opened lair $l
place lair $l
wait 90
film $n 900 20 10
bot average 45
filmed
bot off
state" | do_; done;;
walk) printf 'nofoes\nhud 1\ntp 715 112 467\nlook 90 0\nwait 40\nfilm walk 1700 20 17\nwalk door gate\n' | do_; printf 'log\nstate\n' | do_;;
esac; done; $G main stop; bash $P/bin/stock.sh
