# The six workers and what they do

Names, numbers and texts live in `core/PlayerClass` and `core/Ability`. This is the look of each, for whoever draws the effects (`weapons`) and the
icons (`icons`). What a skill does has not changed; the constant is what code, saves and packets call it. A worker's skills are the things they did
all day, done much too hard. Each has one shape, so an icon and an effect can share it.

| Worker | What the city has made of them | Their one shape |
|---|---|---|
| Tram Conductor (VANGUARD) | A tram's trolley pole has rooted down his spine. His ticket machine prints leaves | the signal arm, a red bar with a white stripe |
| Tree Surgeon (BERSERKER) | Lost an arm to an oak and grew one back: a real limb, bark, rings and a twig in leaf | the growth ring, cut end on |
| Window Cleaner (RANGER) | Holds on by himself now: sticky green pads at palm and knee. The sponge on his shoulder is alive | the squeegee's arc, a clean stripe with drops at its edge |
| Medic (SHADE) | The drip feeds her, and she feeds it: a red fruit on a stand, with a vein down to her arm | the drop, dark red |
| Beekeeper (PYROMANCER) | Comb has filled the coat and come out at the shoulder | the comb cell, a hexagon lit from inside |
| Electrician (STORMCALLER) | The crossarm of a pole has grown through her shoulders, with insulators, wires and the sparrows on them | the ridged insulator with an arc off it |

| Constant | Name | Look, in one line |
|---|---|---|
| SHIELD_RUSH | Move Down, Please | The flat front of a tram, one headlamp lit, drawn in light and pushed ahead of you with everything in the car in front of it |
| BULWARK | Doors Closing | Two pairs of folding doors, copper frames and green glass, slap shut round everyone; the light over them turns red |
| JUDGEMENT | End of the Line | You come down with a buffer stop: red beam, white stripe, rails buckling outward from it in a star |
| WHIRLWIND | Crown Thinning | A ring of sawdust and cut twigs at axe height, with leaves dropping out of it for as long as it spins |
| BLOOD_RAGE | Hard Prune | You cut yourself back, one snip of red sap, and shoots spring out of the cut ends and stay up while it lasts |
| CATACLYSM | Root and Branch | Six roots thick as a leg run out under the paving and burst up through it, slabs tipping either side |
| VOLLEY | Clean Sweep | One wipe of the squeegee, left to right: the arrows leave along the arc and a clean, bright stripe hangs in the air behind them |
| VAULT | Wet Floor | A bucket goes over as you spring back: a hard edged puddle with suds in it, and a small folding yellow sign standing in the middle |
| ARROW_STORM | Look Out Below | Panes of glass and arrows falling from a cradle's height; the ground flashes with the shadow of each just before it lands |
| SHADOWSTEP | House Call | You fold into a strip of gauze that is pulled through to the far side, and a clipped cut of red where you come out |
| SMOKE_VEIL | Quiet Ward | A grey green bed curtain is drawn round you on its rail, and when it drops there is nobody in it |
| DEATH_BLOSSOM | Exploratory Surgery | Five straight red cuts across one circle, each closed with stitches a moment later, and violet spores let out of them |
| FIREBALL | Hot Honey | A glass jar of burning honey that breaks: thick amber splashes that stick where they land and burn there |
| FLASH_STEP | Beeline | A ruled line of bees, sparks for tails, between a burst of smoke where you were and one where you are |
| METEOR | Drop the Hive | The whole hive, box and comb, comes down alight; it bursts into slabs of burning comb and very angry sparks |
| CHAIN_LIGHTNING | Daisy Chain | Current jumps from one to the next on a green stem, and a white daisy opens for a moment on everybody it reaches |
| HEALING_TOTEM | Charging Point | A squat green street socket on a root, one steady lamp; soft current runs along the floor to whoever stands by it |
| TEMPEST | Danger of Death | Wires run up from your shoulders to nowhere, sag, spit and strike; a yellow triangle turns slowly underfoot |

Colours: conductor enamel blue `35506E` and signal red `C8402E`; surgeon canvas `8A7446` and orange `D9682B`; window cleaner sky grey `7E9AA0` and
sponge yellow `D8B848`; medic grey green `6E8C80` and dark red `8E2F33`; beekeeper unbleached white `D9CFB4` and honey `E8A030`; electrician rubber
teal `2E6F72` and ceramic white `DDE0D4`.
