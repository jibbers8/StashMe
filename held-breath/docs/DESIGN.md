# Held Breath: design

Two martial artists, one commitment each, made in secret. Then time moves. When somebody can act again, it stops.
At the end the whole fight plays once at full speed, with the thinking cut out.

**Genre debt.** The turn format (simultaneous secret commits, deterministic playback, a forecast ghost, a full-speed
replay) comes from *Your Only Move Is HUSTLE*. Everything else is our own: name, fighters, moves, numbers, art, stages, UI, code.
**Originality rules for contributors.** No names, places, creatures, titles, symbols, costumes, scenes or catchphrases from any
existing show or game. Do not write "bend/bending/bender". Do not use forehead markings, a ridden ball of air, or a
two-finger lightning gesture. Do not copy text or code from wikis or other games. Elements and real kung fu are the shared well.

**Art direction: pixel art. See docs/PIXEL.md, which overrides any earlier visual note.**

## Pillars
1. **Tempo is information.** A fast move ends sooner, so you see what the other player committed to and answer it.
2. **The stage remembers.** Moves leave solids, floor and wind behind. Later moves, by either player, use them.
3. **Everyone can touch everything.** Hazards are neutral. Any strike can break, shove or light an object.
4. **You always have a choice,** even while being hit: Sway (steer), Brace (soften) or Rupture (escape).

## Shared systems (engine)
- 60 ticks/s, Around 640 HP (each fighter's own value times `C.LIFE`), one round, 90 s of fight time at most. A match should take 28 to 38
turns against a good opponent. Shared turns: whoever is within `C.SOON` ticks of being free chooses on the same turn, and the move
begins on the tick they recover. Past `C.DEEP` of a full bar, one combo keeps only a quarter of its damage. Stage 1280 wide.
- **Two clocks per move:** `iasa` ends it and opens a turn; `intr` lets it be interrupted on a turn the opponent opened.
- **Guard** beats strikes, **grab** beats guard, **strike/jump** beats grab. Guard has a Read timer: right tick +-2 = perfect.
- **Breath (0-3)**: spend 1 to declare a **Feint** (you may drop the move if a turn opens during its startup; refunded on contact)
  or to **Exhale** (cut a whiff short). Returns slowly, and on fresh hits and perfect guards.
- **Spirit (0-300)**: supers. **Rupture (0-100)**: combo escape. **Poise (0-100)**: guard durability; empty = crushed.
- **Stagnation**: retreating with no contact starves your meters and makes you brittle. Blocking never causes it.
- **Chemistry**: moves emit HEAT, COLD, WET, FORCE, CHARGE; the floor and objects answer.

## The four fighters: each owns a different thing
### DOLMEN, earth: owns *solids*. "The ground remembers."
Heavy, slow, patient. Square silhouette, head never bobs. Hung-Ga-like horse stance and bridge arms. Broad, shaved head, thick rope
belt, bare forearms wrapped in cloth, short heavy apron; ochre and charcoal.
Raises rock that persists (max 4 per player) and has *strike verbs* that act on any rock in reach, so few buttons make many outcomes.
Second resource **Footing 0-3**: +1 per turn acting with feet planted, 0 when launched; pays for size and armour. Weak in the air.
Moves: Rampart (raise slab: distance, height, lean), Shatterpalm (slab becomes a cone of shards; short palm without rock), Freight (heel-shove
slides a slab whole, carrying people into walls), Timber (topple a slab as an overhead; it lies flat as a plate/platform), Vault (run up rock: perch or leap),
Riser (pillar erupts at a chosen x under self or foe), Quarry (lift a boulder overhead; shields the front), Bowl (throw or roll it),
Gravel Kick (fast low spray), Aftershock (stomp wave, low; every rock it passes hops), Homecoming (farthest rock flies back to you: hits from behind),
Stone Sleeves (1-3 armour plates), Shrug (blast plates outward), Under Road (burrow and re-emerge), Soft Floor (floor to sand), Anvil Grip (throw; plants the foe: rooted).
Signature defence **Still Ground**: root, pick an answer and a trigger radius; the first grounded foe to step in or strike is met with armour and the answer. Loses to air, throws, patience.
Supers: Landmark (tilt a stretch of stage), Roll Call (every rock flies to one point), Two Hills Meet (slabs close from both sides around a secret gap).

### ONDRA, water: owns *quantity and phase*. "Nothing is spent, only moved."
Round, unhurried silhouette, weight always shifting; Taijiquan-like. Tall, long braid, wide loose trousers, one long sleeve and one bare arm, a water skin on the back; indigo and pearl.
**The Pool: 12 units**, always somewhere: carried, floor, ice, mist, or sky (boiled off; returns 1 per turn). Attacks leave water where they land. Most moves have a Flow/Freeze toggle.
Moves: Lash (whip, best at the tip), Ribbon (sustained stream that pushes and soaks), Ebb (water rushes home, dragging soaked foes: hits from behind),
Snap Freeze (all liquid in a circle freezes, even mid-air), Winter Gate (ice wall from wet floor), Thaw (ice collapses into a directed surge), Breaker (rolling wave carries foes and rocks),
Skim (low glide on water), Needles (icicles hover, fire later at a chosen tick), Hush (mist bank hides the forecast), Undertow (puddle yanks feet: low), Upwell (column from any wet cell; freeze it into a pillar),
Long Reach (water arm grab at range, swing), Rolling Hands (close deflection), Cradle (heal recent damage, interruptible).
Signature defence **Waterwheel**: a turning ring catches one blow or projectile and stores its vector; release it next turn at any angle.
Supers: High Tide (whole floor wet), The River Repeats (your last three water paths flow again), Absolute Quiet (everything liquid freezes, holds, shatters).

### VESK, fire: owns *time*. "Spend it before it spends you."
Long diagonals and star shapes; Northern-Shaolin-like full extension and kicks. Lean, cropped asymmetrical hair, sleeveless high-collared coat split into two tails, wrapped shins; vermilion and white-gold.
**Flame 0-6**, public. Attacks spend it. Each consecutive attacking turn gives +15% power and 1 tick less startup (max 3 stacks). Empty = **Gutter**: +18 recovery, stacks lost.
Burning floor is stored flame: Bellows swallows it to refuel.
Moves: Flint (snap punch), Lance Heel (long jet kick), Scythe (spinning low, lights the floor), Flue (rising spin kick, launcher), Furnace (sustained cone; heats rock), Kickoff (jet yourself any way; exhaust burns behind),
Kindle (ember mine, fuse), Bellows (inhale), White Point (needle beam, drills solids), Coal Walk (advance through hits), Comet (diving axe kick), False Flame (free feint that keeps stacks), Firewheel (rolling, bouncing ring),
Brand (throw that leaves an ember on the foe; the next fire hit detonates it), Stormgather (rooted two-turn charge; a hit makes it blow up on Vesk), Skyfork (instant lightning with a bend point).
Signature defence **Flashpoint**: exhale all Flame as a sphere, radius per point; always Gutters after.
Supers: Noon (a small sun for a while), Crown Fire (every flame erupts in sequence), Hundred Heels (kick barrage with chosen heights).

### ILO, air: owns *vectors*. "Never where the blow was sent."
Narrow vertical spiral; Baguazhang-like circle steps, legs crossing, palms leading. Slight, shoulder-length loose hair tied high, layered short cape of overlapping cloth strips that show the wind, bare feet; lilac and silver.
**Tailwind**: velocity is not reset between Ilo's moves, moves *add* to it, and damage is low x (1 + speed/8). Standing still is being poor. 850 HP, takes 1.25x knockback, 4 air actions.
**Lanes** (max 3): persistent wind streams that push everything, both fighters, rocks, flame, steam.
Moves: Brush (palm gust: shoves), Slipstream (lay a lane), Round Step (curl past the foe, swap sides), Pinwheel (spin kick, scales with speed), Featherfall (near weightless), Slingshot (orbit any solid or the foe, exit faster),
Hollow (vacuum point), Cushion (springy pocket: anything rebounds), Lift (updraft launcher), Paring Wind (thin curving crescent), Carousel (whirlwind catches projectiles and releases them at a chosen angle and tick),
Second Opinion (edit the vector of one moving object; it becomes yours), Still Eye (dump all speed as a burst), Dust Devil (twister that picks up the floor it crosses), Long Glide, Late Arrival (last turn's movement repeats as a shoving gust).
Signature defence **Borrow**: slip aside on contact, take the attacker's velocity, leave them with none.
Supers: Turning Season (stage wind that rotates each turn, publicly), Everything Leaves (all loose things flung one way), Nothing At All (vacuum dome: flames die, projectiles drop, sound cuts out).

## Interactions to deliver (neutral, visible, simple)
flame+water=steam | flame melts ice wall to wet floor | heat glows rock (hot rock burns on touch; its shards light the floor) | water on hot rock = steam blast, slab destroyed |
lightning runs through wet floor, caster included | lightning grounded by a slab | lightning caught in the first ticks of Waterwheel is returned | wind leans flame downwind | wind pushes steam/mist |
wind curves boulders | cushion bounces boulders and people | wet + sand = mud | cold freezes wet floor and mud | heat on sand = glass (slick) | slab parts a wave | cold + soaked foe = frozen feet (root) | tornado carries fire/sand/water |
vacuum drains Flame and snuffs fire.

## Balance targets
Match 35-70 turns. 3-5 openings to a KO. Poke 45-60, medium 70-90, launcher 60-80, heavy 95-120, throw 90-100, one-bar super 160-200, two-bar 220-280 total. Best poke startup 5-7.
Any safe + repeatable + long-range tool is a bug. Setup must cost tempo.
