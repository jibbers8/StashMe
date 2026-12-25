// Everything the shell says and the colours it says it in. Copy lives here so it can be read in one sitting.
import { FIGHTERS, OBJECTS } from '../../sim/index.js';
import { isExact } from '../match/words.js';
import { valueText } from '../match/params.js';
export const KINDS = ['earth', 'water', 'fire', 'air'];

/** One flat ink per element, as if each poster were pulled with a single plate. on: text on the field, deep: the darkest tone. */
export const INKS = {
  earth: { field: '#cf8d34', shade: '#b97a25', lit: '#dba14c', low: '#8a5617', hi: '#5d3d17', lo: '#0b0704', on: '#1a130c', soft: '#4b3413', deep: '#1f1710', paper: '#f7ead2' },
  water: { field: '#0f6670', shade: '#0b545d', lit: '#1b7c86', low: '#083f47', hi: '#ffffff', lo: '#9fd4d2', on: '#eff6f1', soft: '#c4dedb', deep: '#062a2f', paper: '#e9f3ee' },
  fire: { field: '#c93a1c', shade: '#ab2d13', lit: '#dc5630', low: '#741a08', hi: '#ffffff', lo: '#ffc061', on: '#fff3dc', soft: '#ffdcc0', deep: '#2b0b05', paper: '#fff0d6' },
  air: { field: '#c4c1d8', shade: '#aeaac8', lit: '#dddaec', low: '#807a9f', hi: '#57507c', lo: '#0d0b18', on: '#211e33', soft: '#454060', deep: '#211e33', paper: '#f5f3fb' },
};
export function ink(el, kind) { const k = INKS[kind] || INKS.water; for (const n in k) el.style.setProperty('--' + n, k[n]); el.dataset.el = kind; for (const c of el.querySelectorAll('canvas.sh-field')) c.redraw?.(); return el; }

export const WHO = {
  earth: { name: 'Dolmen', element: 'Earth', owns: 'solids', line: 'Raise a wall, then decide what it is for.', about: 'Rock stays where he leaves it. Break it, shove it, topple it or call it home, and every piece on the stage is one more threat.', play: 'Slow and patient', hard: 'Easy to pick up', sig: ['Rampart', 'Shatterpalm', 'Still Ground'] },
  water: { name: 'Ondra', element: 'Water', owns: 'quantity', line: 'Twelve measures of water, always somewhere.', about: 'Every attack leaves water behind. Soak the floor, freeze what is standing on it, then pull it all back through them.', play: 'Flowing and tricky', hard: 'Takes some planning', sig: ['Snap Freeze', 'Ebb', 'Waterwheel'] },
  fire: { name: 'Vesk', element: 'Fire', owns: 'time', line: 'Burn bright now, pay for it later.', about: 'Attack again and again and each blow comes sooner and harder. Run out of flame and there is a long, cold moment to survive.', play: 'Fast and reckless', hard: 'Easy to pick up', sig: ['Lance Heel', 'Kindle', 'Flashpoint'] },
  air: { name: 'Ilo', element: 'Air', owns: 'vectors', line: 'Never where the blow was sent.', about: 'Speed carries from one move into the next and becomes damage. Bend every path on the stage, including theirs.', play: 'Restless and fragile', hard: 'Hard to hold on to', sig: ['Slingshot', 'Second Opinion', 'Borrow'] },
};
export const nameOf = (k) => FIGHTERS[k]?.name || WHO[k].name;
export const LEVELS = [
  { name: 'Gentle', about: 'Picks simple moves and leaves gaps. Good for a first fight.' },
  { name: 'Steady', about: 'Blocks what it can see and punishes big mistakes.' },
  { name: 'Sharp', about: 'Weighs your best answers before it commits.' },
  { name: 'Merciless', about: 'Looks further ahead than you will want it to.' },
];

// ───────────── quick duels: the least that has to be said ─────────────
/** a fighter in three words */
export const SHORT = { earth: 'Slow and strong', water: 'Calm and cold', fire: 'Fast and hot', air: 'Light and restless' };
export const EASE = ['Easy', 'Normal', 'Hard'], KIT = ['All', 'Just eight'], HEAD = ['None', 'A little', 'A lot'];
/** everything a new person is told, in this order */
export const TEACH = ['We both choose in secret, then it plays out.', 'Strike beats throw, throw beats guard, guard beats strike.', 'The ghost shows what happens if you guessed them right.'];

export const STAGES = [
  { name: 'Quarry floor', kind: 'earth' }, { name: 'Tide steps', kind: 'water' }, { name: 'Kiln yard', kind: 'fire' }, { name: 'High pass', kind: 'air' },
];
export const GROUPS = [
  ['strike', 'Strikes'], ['element', 'Element'], ['guard', 'Defence'], ['move', 'Movement'], ['super', 'Supers'],
];
export const PARAM = { aim: 'aim it', slider: 'set', toggle: 'choose', choice: 'choose', pad: 'steer it' };
/** what a setting of a move offers. Times and distances are words, and numbers only for people who asked for them in the settings */
export function paramWords(q) {
  const n = q.name || q.id, span = (a, b) => (a === b ? a : `${a} to ${b}`);
  if (q.type === 'aim') return isExact() ? `${n}: aim from ${q.min}\u00b0 to ${q.max}\u00b0${q.pow ? ', and how hard' : ''}` : `${n}: aim it${q.pow ? ', and choose how hard' : ''}`;
  if (q.type === 'slider') return isExact() ? `${n}: ${q.min} to ${q.max}${{ px: ' px', t: ' ticks' }[q.unit] || ''}` : q.unit === 'px' && q.min < 0 ? `${n}: ${q.max > 0 ? 'back or forward' : 'how far back'}` : `${n}: ${span(valueText(q, q.min), valueText(q, q.max))}`;
  if (q.type === 'toggle' || q.type === 'choice') return `${n}: ${q.opts.join(' or ')}`;
  return `${n}: any direction`;
}
export function costWords(m) {
  const o = []; if (m.cost?.spirit) o.push(`${m.cost.spirit} Spirit`); if (m.cost?.breath) o.push(`${m.cost.breath} Breath`);
  if (m.airCost) o.push(m.airCost === 1 ? 'an air action when airborne' : `${m.airCost} air actions when airborne`);
  return o.join(', ');
}
export const WHERE = { g: 'On the ground', a: 'In the air', b: 'Anywhere' };

// ───────────── chemistry ─────────────
export const VERBS = [
  { id: 'heat', name: 'Heat' }, { id: 'cold', name: 'Cold' }, { id: 'wet', name: 'Water' }, { id: 'force', name: 'Force' }, { id: 'charge', name: 'Lightning' },
];
// Mirrors floorVerb in src/sim/chem.js. A blank means nothing happens.
export const FLOORS = [
  { name: 'Bare floor', is: 'Nothing to see yet.', wet: 'Leaves it wet' },
  { name: 'Wet', is: 'Soaks whoever stands in it.', heat: 'Boils off as steam', cold: 'Freezes to ice', charge: 'Carries the shock to everyone standing in it, you included' },
  { name: 'Ice', is: 'Feet keep sliding.', heat: 'Melts back to wet' },
  { name: 'Fire', is: 'Burns whoever stands in it.', cold: 'Goes out', wet: 'Goes out in a cloud of steam', force: 'Leans and spreads downwind, dies upwind' },
  { name: 'Mud', is: 'Halves your ground speed.', heat: 'Bakes dry', cold: 'Freezes to ice', wet: 'Thins to plain water' },
  { name: 'Sand', is: 'Drags at every step.', heat: 'Strong heat fuses it to glass', wet: 'Turns to mud' },
  { name: 'Glass', is: 'As slick as ice, and it does not melt.', wet: 'Leaves it wet' },
];

export const RULES = [
  ['Both choose, then time moves', 'You and your opponent pick one move each, in secret. When both are locked in, the fight runs in real time until somebody is able to act again. Then it stops and you choose once more.'],
  ['Nearly free counts as free', 'Whoever recovers within the next few moments chooses in the same turn as the other player. Their move is locked in now and begins by itself the instant they recover, so the quicker one still gets their head start.'],
  ['Quick moves let you see', 'If you recover well before they do, the turn is yours alone: you look at what they are in the middle of and answer it. Big moves hit harder, but they leave you watching while the other side picks.'],
  ['Strike, guard, throw', 'Guard stops strikes. Throws go straight through guard. A strike or a jump beats a throw. Everything else is timing and distance.'],
  ['The ghost is a guess', 'Before you lock in, a pale preview shows what happens if your opponent does what you think they will. Change your guess about them as often as you like. They can always do something else.'],
  ['Being hit is still a choice', 'Sway pushes you in a direction and grows stronger as the combo goes on. Brace softens the next hit but holds you there longer. Rupture throws them off completely, once its meter is full.'],
  ['Breath and Spirit', 'Spend a Breath to feint, which lets you drop a move if a turn opens during its wind-up, or to exhale and cut a missed move short. Spirit fills as you give and take hits, and pays for supers.'],
  ['The floor remembers', 'Water, ice, fire, mud, sand, stone and wind stay where they fall, and they belong to nobody. Anything you leave out can be used against you.'],
  ['Do not run', 'Backing away without ever making contact makes you Stagnant: you gain no meter, hit softer and take more. Blocking is always fine.'],
  ['How it ends', 'The fight is over when somebody has no health left, or after ninety seconds of fight time, when the healthier fighter wins. Then the whole thing plays back at full speed with the thinking cut out.'],
];
/** Finds a move by its display name, because ids belong to the element builders. */
export const byName = (kind, name) => FIGHTERS[kind]?.moves.find((m) => m.name.toLowerCase() === name.toLowerCase());
export const objectKinds = () => Object.keys(OBJECTS).sort();
