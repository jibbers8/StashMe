# Module contract (read src/sim/engine.js, chem.js, common.js, registry.js first: they are short and are the truth)

ES modules, no dependencies, no build step for development, runs in browsers and (sim, ai) in node 22. 2-space indent, no semicolon-free style, small comments that say *why*.
**Own only your files.** If the engine is missing something, work around it and list it in your report; do not edit files you do not own. (Real engine bug: message `main` with a minimal repro.)

## Ownership
| Files | Owner |
|---|---|
| `src/sim/**`, `src/main.js`, `index.html`, `tools/bundle.mjs`, docs | main |
| `src/fighters/<el>.js` (sim), `src/render/el/<el>.js` (look), `test/<el>.test.mjs` | that element's builder |
| `src/render/{renderer,rig,poses,draw,fx,stage,camera}.js` | render core |
| `src/ui/match/*`, `css/match.css` | match UI |
| `src/ui/shell/*`, `css/shell.css` | shell (title, select, tutorial, codex, replay theatre) |
| `src/ai/*`, `tools/balance.mjs`, `test/ai.test.mjs` | AI |
| `src/audio/*` | audio |
| `src/net/*`, `test/net.test.mjs` | online |

Element ids are `earth`, `water`, `fire`, `air`. Fighter display names: Dolmen, Ondra, Vesk, Ilo.

**Visuals are pixel art: read docs/PIXEL.md. Signatures below are unchanged; what you draw with them is not.**

## Coordinates
Sim and world drawing share one space: x right, **y down, floor y = 0**, so up is negative. Fighter (x,y) is the point between the feet. Body 34 x 92. Stage x in [-640, 640].
Aim angles are **facing-relative degrees, 0 = forward, 90 = up, negative = down**. `aim(f, deg)` returns a world unit vector.

## Sim rules
Deterministic: only + - * / sqrt abs floor round min max and `sind cosd atan2d rnd`. Never Math.sin/cos/pow/random/hypot, Date, Map/Set in state, closures in state. State is plain JSON; everything you store in `f.res` or `o.d` must survive `JSON.parse(JSON.stringify())`. No NaN/undefined/Infinity.

### Fighter module (`src/fighters/earth.js`)
```js
import { defineFighter, defineObject, commons, spawn, ... } from '../sim/index.js';
defineFighter('earth', { name:'Dolmen', epithet, blurb, hp:1050, airOpts:1, speed notes..., init:()=>({footing:0,...}), upkeep(s,f,o){}, moves:[...commons({step:{..overrides}}), ...], gauges:(s,f)=>[...] });
```
`gauges(s,f)` returns what the HUD shows for the unique resource: `[{id,label,kind:'pips'|'bar'|'split'|'text', v, max, parts?:[{v,color}], color, hint}]`. Keep to 1-2 entries.
Move fields: `id` (globally unique, prefix `e_ w_ f_ a_`; commons keep their ids), `name`, `cat` ('strike' | 'element' | 'guard' | 'move' | 'super'), `desc` (one or two plain sentences: what it does, what beats it), `air` 'g'|'a'|'b',
`startup, active, recovery` (ticks; active hits run t = startup .. startup+active-1), `intr` (number or fn(f); default startup+active+half recovery), `onHit`, `onBlock` (tick at which you may act again on contact: this is what creates combos and frame advantage),
`cost:{spirit,breath}`, `airCost`, `can(s,f,o)` → true or a short reason string, `params`, `hits` (array or fn(s,f,o)), `vel:[[tick,vxForward,vy]]`, `start/tick/end(s,f,o,t)`, `onLand(s,f,o,vy)`, `inv:[a,b]`, `armor:[a,b,maxDmg]`, `counter(s,f,attacker|null,hit,src)` → truthy result string to swallow the hit,
`guard`, `grav`, `slide:1` (no ground friction), `phase:1`, `low:[a,b]` (crouched hurtbox), `len(s,f)` (dynamic iasa), `nolate`, `nofeint`, `hidden`, `anim`, `ai:{role:'poke|zone|launch|heavy|grab|move|guard|setup|reversal|super|wait', range:[min,max]}` (range in px to foe where it is useful; the AI relies on it).
Params (max 3 per move, prefer 1-2): `{id,type:'aim',name,min,max,def,pow?:1,powMin,powDef,arc?:1}` → `p[id]`, power in `p[id+'r']`; `{type:'slider',min,max,def,unit:'px'|'t'|''}` with `spot:1` when it is a distance in front of the fighter (the UI lets you drag it on the stage) or `timing:1` when it is a tick; `{type:'toggle',opts:[a,b],def}`; `{type:'choice',opts:[...],def}`; `{type:'pad',def:[x,y]}` → `p.idx,p.idy`. `def` may be fn(s,f,o). All ints.
`params[].icon` is not needed. `this` inside move functions is the move.
Hit fields: `at:[t0,t1], box:[forward, y, w, h]` (centre relative to feet, y negative = up), `dmg, stun, block, kb:[forward, vy], launch, kd, tumble, h:'mid'|'high'|'low'|'grab', el:'stone'|'water'|'ice'|'fire'|'bolt'|'air'|'body', wall, push, chip, guard, unblock, stop, status:{wet,burn,chill,root,slow,frozen}, onHit(s,atk,vic,hit), g, verb, vpow` (chemistry verb given to objects the hit touches). Typical kb: poke [3,0], medium [6,0], launcher [2,-11], blast [12,-5]. Gravity 0.62.
Combos: attacker acts again at `onHit`; victim is free after `stun`. Advantage = stun - (onHit - tick of contact). Sensible: pokes +6..+10 on hit, -2..-6 on block; launchers +16..+24; heavies block at -8..-14.
Objects: `defineObject(kind, {mat, w,h, life, hp, max, grav, fric, solid, strikable, zone, veil, hurtsOwner, init, tick(s,o), hit(s,o,v)→hit|null, landed(s,o,v,result), struck(s,o,f,h)→true if handled, floor(s,o), wall(s,o), touch(s,o,f), gone(s,o,why), on:{heat,cold,wet,force,charge}(s,o,pow,opt)})`. `max` is per owner. Kinds are prefixed too (`e_slab`). Every solid must be `strikable` with hp. Projectiles and solids: check overlap yourself in `tick` with `s.o` + `isSolid`, and call `strikeObj(s, solid, null, {dmg, el, verb})`.
`verb(s, name, x, y, w, h, pow, {i, dx, dy, skip, floor, fighters})` emits chemistry. `paint(s,x,w,FL.X)` paints floor. `emit(s,'fx_name',{...})` sends a cosmetic event to your own look module.
Your objects must answer foreign verbs sensibly (DESIGN "Interactions"). You never need to import another element.
Tests: every move fires from a legal state, turns reopen, no NaN, params at extremes, 30 seeds of fuzz vs a mirror, determinism via JSON round trip, plus your signature interactions.

## Look module (`src/render/el/earth.js`): `export default { id, palette, build, poses, garment, objects, onEvent, during, thumb? }`
- `palette: {skin, cloth, cloth2, dark, accent, glow}`; `build: {scale:1.0, limb:9, torso:15, head:9.5}` (px widths).
- `poses: { name: pose }`, used by `anim: [[tick, 'pose', ease?]]` on moves (or `anim(f)`). Common pose names exist in `poses.js`; define any extra ones you name. Unknown names fall back to `stand`.
- Pose (author in rig units, height 100, **forward / up positive**, origin between the feet): `{hip:[x,y], lean:deg, head:deg, fA:[x,y] lead foot, fB rear foot, hA lead hand, hB rear hand, rot:deg whole body, tw:0..1 shoulder twist, kA,kB,eA,eB: bend sign overrides}`. Bones: thigh 25, shin 25, torso 28, upper arm 16, forearm 16, head r 7. See research table: horse hip 30 feet +24/-24.
- `garment(g, J, f, t, L)` draws clothing over/under the limbs with world-space joints `J={hip,neck,head,shA,shB,elA,elB,haA,haB,knA,knB,ftA,ftB,face}`; `L(name)` returns a persistent cloth chain (verlet) helper for tails/sleeves/braids: `L('braid',{at:[x,y],n:7,len:8,wind})` → array of points.
- `objects: { kind(g, o, t, s) }` draws one object in world space (g is the transformed 2D context). Must cope with every variant (hot, cracked, thawing). No allocation-heavy work, no shadowBlur.
- `onEvent(e, s, fx)` cosmetic response to events; `during(f, s, fx, t, J)` runs once per simulated tick while a move is active, for trails.
- Drawing kit `draw.js`: `hash(n)`→0..1, `noise(x,y,t)`→-1..1, `ribbon(g, pts, w0, w1, color)`, `blob(g, pts, color)`, `facet(g, x,y,w,h, seed, [light,mid,dark])`, `flame(g,x,y,w,h,t,seed,[c1,c2,c3])`, `glow(g,x,y,r,color,alpha)` (cached sprite, additive), `bolt(g,x0,y0,x1,y1,seed,w,color)`, `swirl(g,x,y,r,t,color)`.
- `fx` (`fx.js`): `fx.burst(kind,x,y,{n,dir,spread,speed,size,color,life,grav,vx,vy})` with kinds `dust chips spark flame smoke drop splash shard frost gust steam ember ink`; `fx.ring(x,y,{r0,r1,life,color,w})`; `fx.bolt(x0,y0,x1,y1,{color,w,life,bend})`; `fx.flash(x,y,r,color,life)`; `fx.streak(pts,{color,w,life})`; `fx.shake(amount 0..1)`; `fx.decal(x,kind)`.

## Renderer API (render core)
`createRenderer(canvas)` → `{ draw(state, prev, alpha, opts), step(state) /* once per sim tick: events, particles, cloth */, reset(state), resize(), thumb(canvas, kind, moveId), portrait(canvas, kind, {t}), worldToScreen(x,y), screenToWorld(px,py), camera, setQuality(0..2) }`.
`opts: { ghosts: [{state, i, alpha, tint}], path: [...], shake, focus, t, hideFighters }`. Ghosts are translucent fighters (and their objects) from forecast states. Fixed look: pixel art per docs/PIXEL.md. Four stages, one per element, indexes 0..3 in order earth, water, fire, air.

`setComfort({ flashes, motion, numbers })` (all true at first; `numbers` hides the damage numbers of the picture and has nothing to do with the setting *Exact numbers* of the match screen) and `moment(name, data)` (see `docs/FEEL.md`).

## Match UI API
`createMatchView(root, { match:{a,b,seed,stage,mods?}, players:[{type:'human'|'ai'|'remote', level?, style?, link?, name, title?}], renderer, audio, onEnd(result), replay? })` → `{ destroy(), state(), log }`. Log entry = the two sanitized actions; `{v:1,a,b,seed,stage,log}` is a replay.
Forecast: clone the state, commit your action + the guessed opponent action, step until the next open turn or 90 ticks, keep every state, loop it as ghosts.


`createMatch({ a, b, seed, stage, mods? })`: `mods` adds rules to one match, as plain data: `{ w: [conditions], p: [[seat 0], [seat 1]], hp: [n, n], max: [n, n], look: [n, n] }`,
ids from `MODS` in `src/sim/mods.js`. Without it a match is exactly what it always was (`test/mods.test.mjs`). `RULES` is the version of the rules: replay codes, saved
fights and online matches carry it and refuse other versions. Raise it whenever the same choices would lead to a different fight.

Options for short fights and teaching (`rounds`, `open`, `introText`, `introTitle`, `teach`) and `result.stats` are described in `docs/FEEL.md`.

## AI API
`think(state, i, { level:0..3, style?, budgetMs, rng })` → `Promise<action>`; synchronous core `decide(state,i,opts)`. Runs in the page (yielding every ~8 ms) and in node.
## Audio API
`createAudio()` → `{ unlock(), event(e, s), ui(name), ambience(stage), setVolume({master,sfx,music}), hush(on) /* the held breath while planning */ }`.
## Net API
See task brief.
