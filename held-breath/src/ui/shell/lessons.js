// The eight lessons. Each step is one instruction, a scene to try it in, what the other fighter does, and how we know it worked.
//   scene(state)   sets the stage; a step without one carries on from the step before
//   foe(state)     the other fighter's choice this turn (default: stands still)
//   done(T)        T = {state, used, events, hit(i), was(name)}: true when learned, a sentence when it went wrong, else nothing yet
//   peek(P)        for steps about the forecast: looks at what is on the table before anything is committed
import { playTurn, defaults, modeOf } from '../../sim/index.js';
import { byName } from './words.js';

const act = (m, p = {}, more = {}) => ({ m, p, dx: 0, dy: 0, fe: 0, ...more });
const use = (i, m, p = {}) => (s) => ({ ...act(m), p: { ...defaults(s, i, m), ...p } });
const stand = (x0, x1) => (s) => { s.f[0].x = x0; s.f[1].x = x1; };
const rock = (n) => byName('earth', n)?.id;
const still = () => act('wait', { n: 30 });
/** thrown off your feet by a long, slow move, with more on the way */
function mid(s) { stand(-50, 50)(s); playTurn(s, [act('wait', { n: 30 }), use(1, 'w_reach')(s)]); }
const chase = (s) => use(1, 'w_lash', { d: 170 })(s);
const slab = (T) => T.state.o.some((o) => o.own === 0 && !o.dead);

export const LESSONS = [
  {
    id: 'time', title: 'Time waits for you', blurb: 'Lock in a move and watch time run.', gist: 'Time runs until one of you can act, then it stops and you choose. If the other one is nearly free, they choose in the same turn, and their move begins the instant they recover.', a: 'fire', b: 'water', stage: 2,
    steps: [
      { say: 'Time is stopped. Pick Step, choose Closer, then commit.', more: 'Step is under Movement.', hint: ['step'], scene: stand(-170, 120), done: (T) => T.used[0].m === 'step' || 'That works, but find Step under Movement first.', well: 'Time ran, and stopped when you could act again.' },
      { say: 'Get close enough and land a Flint.', more: 'It is your quickest strike. Step closer again if you need to: nobody is counting.', hint: ['f_flint'], done: (T) => T.hit(1) || (T.used[0].m === 'f_flint' ? 'Too far away. Step closer, then try again.' : false), well: 'Clean hit.' },
    ],
  },
  {
    id: 'ghost', title: 'The ghost is a guess', blurb: 'See the next moment before it happens, if you are right.', gist: 'The forecast is exactly right about your move and only as good as your guess about theirs. Try a few guesses before you commit.', a: 'fire', b: 'water', stage: 1,
    steps: [
      { say: 'The pale figures act out what you think comes next. Open their side and guess that they will Guard.', more: 'Press Tab, or the button that shows your guess about them, then choose Guard.', hintGuess: true, hint: ['guard'], scene: stand(-30, 30), foe: use(1, 'guard'), peek: (P) => P.acts[1 - P.me].m === 'guard', done: () => 'Not yet: before you commit, set your guess about them.', well: 'Now the ghosts show your strike being stopped.' },
      { say: 'If they guard, a strike will not do. Go back to your side and pick Brand, your throw.', hint: ['grab'], foe: use(1, 'guard'), done: (T) => (T.used[0].m === 'grab' && T.hit(1)) || 'They guarded, just as you guessed. A throw goes straight through a guard.', well: 'Good read.' },
      { say: 'Guess again, commit, and see what they really do.', more: 'This time they have something else in mind. That is why it is only a guess.', scene: stand(-60, 60), foe: use(1, 'step', { d: -110 }), done: () => true, well: 'You saw your guess first, and then the truth.' },
    ],
  },
  {
    id: 'triangle', title: 'Strike, guard, throw', blurb: 'Each beats one and loses to another.', gist: 'Guard stops strikes, throws beat guard, and a strike or a jump beats a throw.', a: 'fire', b: 'water', stage: 2,
    steps: [
      { say: 'They are about to strike you. Guard it.', more: 'Guard is under Defence.', hint: ['guard'], scene: stand(-28, 28), foe: use(1, 'w_palm'), done: (T) => T.was('block') || T.was('perfect') || (T.hit(0) ? 'That one got through. Guard stops it.' : 'You got away from it, but try Guard this time.'), well: 'Blocked. You keep your health and they are close.' },
      { say: 'Now they are the one guarding. Throw them.', more: 'Your throw is called Brand. It is with the strikes.', hint: ['grab'], scene: stand(-28, 28), foe: use(1, 'guard'), done: (T) => (T.used[0].m === 'grab' && T.hit(1)) || 'Their guard held. Throws ignore guards.', well: 'Straight through.' },
      { say: 'Now they want to throw you. Hit them first.', more: 'Any quick strike will do. Jumping away works too.', hint: ['f_flint'], scene: stand(-28, 28), foe: use(1, 'grab'), done: (T) => T.hit(1) || (T.used[0].m === 'leap' && !T.hit(0)) || 'They got hold of you. Strike or jump when you expect a throw.', well: 'A strike beats a throw every time.' },
    ],
  },
  {
    id: 'tempo', title: 'Quick moves see more', blurb: 'Let them miss, then make them pay.', gist: 'If your move ends well before theirs, the turn is yours alone and you see what they are stuck in. If you both end close together, you both choose blind.', a: 'fire', b: 'water', stage: 1,
    steps: [
      { say: 'They are about to swing something big from too far away. Wait a moment.', more: 'Wait is under Movement. Set it to short: a short wait is the cheapest way to look.', hint: ['wait'], scene: stand(-85, 85), foe: use(1, 'w_reach', { d: 80 }), done: (T) => (modeOf(T.state, T.state.f[0]) === 'free' && modeOf(T.state, T.state.f[1]) === 'busy' && T.state.f[1].t <= 15) || 'By now they are nearly finished. Try a shorter wait.', well: 'You can act and they cannot.' },
      { say: 'They are stuck in the middle of Long Reach, and this turn is yours alone. Hit them before it ends.', more: 'You need something that covers the distance. Lance Heel carries you there.', hint: ['f_lance'], foe: use(1, 'guard'), done: (T) => T.hit(1) || (T.hit(0) ? 'You walked into it. Let it miss first.' : modeOf(T.state, T.state.f[1]) === 'free' ? 'They recovered in time. Try again with something that gets there sooner.' : false), well: 'Punished.' },
    ],
  },
  {
    id: 'hurt', title: 'When you are being hit', blurb: 'Three things to do while somebody is hitting you.', gist: 'After a light hit you choose your next move as usual. When a hit lifts you, sway to end up somewhere better, brace to hurt less, or rupture to get out. The Rupture meter fills slowly, so choose the moment.', a: 'fire', b: 'water', stage: 2,
    steps: [
      { say: 'You are in the air and cannot act, but you still get a choice. Sway: lean away from them.', more: 'Drag the pad, or use the arrow keys, then commit. After a light hit you simply choose a new move.', hint: ['keep'], scene: mid, foe: chase, done: (T) => (T.used[0].m === 'keep' && T.used[0].dx < -20) || 'Pick Sway and pull it to the left, away from them.', well: 'The next hit carries you that way. It gets stronger as a combo goes on.' },
      { say: 'Here it comes again. This time Brace.', more: 'The next hit does about a third less.', hint: ['brace'], scene: mid, foe: chase, done: (T) => T.used[0].m === 'brace' || 'Pick Brace this time.', well: 'You are held a little longer, but you keep more of your health.' },
      { say: 'Your Rupture meter is full. Burst out.', more: 'It throws them off and empties the meter.', hint: ['rupture'], scene: mid, foe: chase, done: (T) => T.used[0].m === 'rupture' || 'Pick Rupture. The meter is full.', well: 'Free again, and they are the one in the air.' },
    ],
  },
  {
    id: 'earth', title: 'Earth: one wall, two uses', blurb: 'Raise it, shatter it, or send it whole.', gist: 'Rock stays until somebody breaks it. Shatterpalm turns a wall into shards, Freight sends it whole, and there are more ways than that.', a: 'earth', b: 'fire', stage: 0,
    steps: [
      { say: 'You are Dolmen. Raise a wall between you with Rampart.', more: 'It comes up between the two of you by itself. Adjust shows every setting, if you want a different spot.', get hint() { return [rock('Rampart')]; }, scene: stand(-110, 150), done: (T) => slab(T) || 'Pick Rampart and leave a little room in front of you.', well: 'It will stay there until something breaks it.' },
      { say: 'Punch through it with Shatterpalm.', more: 'Without a rock it is only a short palm. With one, the whole wall flies at them in pieces.', get hint() { return [rock('Shatterpalm')]; }, done: (T) => (T.used[0].m === rock('Shatterpalm') && T.events.some((e) => e.e === 'gone')) || (T.used[0].m === rock('Shatterpalm') ? 'The wall is out of reach. Try again and raise it closer.' : false), well: 'One wall, and now it is a volley.' },
      { say: 'Here is another wall. This time shove it into them whole, with Freight.', more: 'The slab slides along the floor and takes people with it.', get hint() { return [rock('Freight')]; }, scene: (s) => { stand(-110, 150)(s); let n = 0; playTurn(s, [use(0, rock('Rampart'))(s), still()]); while (modeOf(s, s.f[0]) !== 'free' && n++ < 9) playTurn(s, [null, still()]); }, done: (T) => T.used[0].m === rock('Freight') || 'Pick Freight. It needs the wall in front of you.', well: 'Same wall, different answer.' },
    ],
  },
  {
    id: 'water', title: 'Water: soak, then freeze', blurb: 'Two moves that are worth more together.', gist: 'Water does little until it changes. Soaked people freeze to the floor, puddles turn to ice, and all of it can be called back.', a: 'water', b: 'fire', stage: 1,
    steps: [
      { say: 'You are Ondra. Soak them with Lash.', more: 'It hits hardest at the tip, and it reaches for them by itself.', hint: ['w_lash'], scene: stand(-75, 75), done: (T) => T.state.f[1].fx.wet > 0 || 'They are still dry. Aim Lash at them, with Flow switched on.', well: 'They are dripping, and so is the floor.' },
      { say: 'Quick, before they dry: Snap Freeze.', more: 'It freezes everything wet inside the square, people included.', hint: ['w_snap'], done: (T) => T.state.f[1].fx.root > 0 || T.state.f[1].fx.frozen > 0 || (T.used[0].m === 'w_snap' ? 'It missed them. Put the square right on top of them.' : false), well: 'Their feet are frozen to the floor.' },
      { say: 'They cannot step away. Hit them with anything that reaches.', hint: ['w_lash'], done: (T) => T.hit(1) || 'That fell short. Lash reaches them from here.', well: 'That is the rhythm: wet, cold, hit.' },
    ],
  },
  {
    id: 'breath', title: 'Feint and Breath', blurb: 'Start a move and change your mind.', gist: 'A Breath buys the right to stop: early with a feint, late with an exhale. A feint that connects gives the Breath back.', a: 'fire', b: 'water', stage: 3, detail: true,
    steps: [
      { say: 'Pick Lance Heel, switch on Feint, and commit.', more: 'Feint only shows while Adjust is on, as it is here. It costs one Breath. You may drop the kick if a turn opens before it lands.', hint: ['f_lance'], hintFeint: true, scene: stand(-34, 34), foe: use(1, 'wait', { n: 5 }), done: (T) => T.used[0].fe === 1 || 'Switch on Feint before you commit.', well: 'They moved first, so time stopped in the middle of your kick.' },
      { say: 'They saw the kick and now they will guard. Drop it and throw them instead.', more: 'Choosing something new cancels the kick. Your throw is Brand.', hint: ['grab'], foe: use(1, 'guard'), done: (T) => T.used[0].m === 'grab' || 'Do not finish the kick. Pick Brand.', well: 'They guarded a kick that never came.' },
      { say: 'Here you set off Flashpoint and nobody was there. Spend a Breath: Exhale.', more: 'A big miss leaves you open for a long time. Exhaling cuts it short, so you are ready before they reach you.', hint: ['exhale'], scene: (s) => { stand(-130, 130)(s); playTurn(s, [use(0, 'f_flash')(s), act('wait', { n: 9 })]); }, foe: use(1, 'step', { d: 120 }), done: (T) => T.used[0].m === 'exhale' || 'Pick Exhale.', well: 'Four ticks later you can act again.' },
    ],
  },
];
