// The chemistry table for things rather than floors: what each force does to everything a fighter can leave on the stage.
// The words are ours; the rows come from the registry, so a new object shows up here (plainly) before anybody writes about it.
import { OBJECTS } from '../../sim/index.js';

const ROCK = { heat: 'Dries it; keep heating and it glows, and burns whoever it hits', cold: 'Cracks it if it was wet or glowing, otherwise frosts it', wet: 'Soaks it. A glowing one bursts in a cloud of steam', charge: 'Takes the bolt to ground and chips away' };
const PICKS = { heat: 'Carries the heat, and sets people alight', cold: 'Carries the cold, and chills people', wet: 'Carries the water, and soaks people' };
const DUD = 'Goes out with a puff of steam', OUT = 'Goes out';
const W = {
  steam: { name: 'Steam', is: 'Hides what is inside it.', cold: 'Falls to the floor as frost', force: 'Drifts where it is pushed', charge: 'Slows everyone inside' },
  e_slab: { name: 'Wall', is: 'From Rampart. Solid.', ...ROCK, force: 'Only a very strong push slides it' },
  e_pillar: { name: 'Pillar', is: 'From Riser. Solid.', ...ROCK, force: 'Stands firm, but bends its path once it is flying' },
  e_boulder: { name: 'Boulder', is: 'From Quarry. Solid.', ...ROCK, force: 'Rolls. A strong push upward throws it' },
  e_plate: { name: 'Fallen slab', is: 'What Timber leaves lying down.', ...ROCK, force: 'Stands firm, but bends its path once it is flying' },
  e_rubble: { name: 'Rubble', is: 'What a broken rock leaves.', heat: 'Strong heat makes it glow', wet: 'Cools it', force: 'A good push scatters it as shards' },
  e_shard: { name: 'Stone shard', is: 'In flight for a moment.', heat: 'Strong heat makes it glow', wet: 'Cools it', force: 'Bends its path, and now it is yours' },
  e_tread: { name: 'Stair', is: 'A step of Landmark.', charge: 'Chips away at it' },
  w_jet: { name: 'Jet', is: 'Water in flight.', heat: 'Boils to steam', cold: 'Freezes into a shard in mid-air', force: 'Bends its path', charge: 'Turns live. It can run back up a Ribbon to the one holding it' },
  w_wave: { name: 'Wave', is: 'From Breaker.', heat: 'Boils some of it off', cold: 'Freezes where it stands, as a wall', force: 'Carries it further, or cuts it short', charge: 'Turns live' },
  w_ebb: { name: 'Returning water', is: 'From Ebb.', heat: 'Boils some of it off', cold: 'Freezes on the way back', force: 'Shoves it along', charge: 'Turns live' },
  w_col: { name: 'Column', is: 'From Upwell.', heat: 'Boils to steam', cold: 'Freezes into a pillar', force: 'Shoves it along', charge: 'Turns live' },
  w_ice: { name: 'Ice', is: 'Solid, and it slides.', heat: 'Melts away, and leaves the floor wet', cold: 'Grows back', wet: 'Mends a little', force: 'Slides if the floor is wet or icy, and now it is yours', charge: 'Cracks, and may shatter' },
  w_shard: { name: 'Ice shard', is: 'In flight.', heat: 'Melts back into a jet', force: 'Bends its path' },
  w_needle: { name: 'Needle', is: 'Hangs in the air until its moment.', heat: 'Boils to steam', force: 'Sends it early, or bends its path' },
  w_mist: { name: 'Mist', is: 'From Hush. Hides what is inside it.', heat: 'Boils away', cold: 'Falls as hail', force: 'Drifts where it is pushed', charge: 'Slows everyone inside' },
  w_gift: { name: 'Given-back water', is: 'From Give Back.', heat: 'Boils, and hits half as hard', cold: 'Freezes into a lump', force: 'Bends its path' },
  f_jet: { name: 'Stream of flame', is: 'From Furnace.', cold: 'Cut short for a moment', wet: 'Cut short, with a cloud of steam', force: 'An opposing wind cuts it short' },
  f_kindle: { name: 'Kindle', is: 'A slow ember on a fuse.', heat: 'Goes off at once', cold: OUT, wet: DUD, force: 'Blows along, and now it is yours', charge: 'Goes off at once' },
  f_wheel: { name: 'Firewheel', is: 'After it bounces it burns anybody.', cold: OUT, wet: DUD, force: 'Speeds it up, or turns it around' },
  f_brand: { name: 'Brand', is: 'An ember stuck to somebody.', cold: OUT, wet: DUD, charge: 'Goes off' },
  f_sun: { name: 'Noon', is: 'Scorches anyone not in shade, Vesk included.', cold: 'Burns out sooner', wet: 'Burns out sooner, in clouds of steam', force: 'Drifts where it is pushed' },
  a_lane: { name: 'Slipstream', is: 'A band of wind that pushes everything in it.', ...PICKS, force: 'A strong wind against it blows it out' },
  a_draft: { name: 'Updraft', is: 'From Lift.', ...PICKS },
  a_crescent: { name: 'Crescent', is: 'From Paring Wind.', ...PICKS, force: 'Bends its path' },
  a_cushion: { name: 'Cushion', is: 'Bounces whoever lands on it.', heat: PICKS.heat, wet: PICKS.wet, cold: 'Falls apart', force: 'Drifts where it is pushed' },
  a_carousel: { name: 'Carousel', is: 'Holds what it catches, then lets go.', ...PICKS },
  a_devil: { name: 'Dust devil', is: 'Throws the opponent. Burning or live, it throws Ilo too.', heat: 'Becomes a whirl of fire', wet: 'Becomes a waterspout, or puts out a burning one', cold: 'Freezes and drops, leaving ice', force: 'Changes where it wanders', charge: 'Turns live, and shocks whoever it meets' },
};
const VERB = ['heat', 'cold', 'wet', 'force', 'charge'], OWNER = { e: 'earth', w: 'water', f: 'fire', a: 'air' };

/** [[owner or 'shared', [row, ...]], ...] in the order the codex shows them */
export function chemistryOf() {
  const by = { shared: [], earth: [], water: [], fire: [], air: [] }, order = Object.keys(W);
  for (const k of Object.keys(OBJECTS).sort((a, b) => (order.indexOf(a) + 1 || 99) - (order.indexOf(b) + 1 || 99))) {
    const on = OBJECTS[k].on; if (!on || !VERB.some((v) => on[v])) continue;
    const w = W[k] || {}, row = { name: w.name || k.slice(2), is: w.is || '' };
    for (const v of VERB) if (on[v]) row[v] = w[v] || 'Changes it'; // never claim a reaction the game does not have
    (by[OWNER[k[1] === '_' ? k[0] : '']] || by.shared).push(row);
  }
  return Object.entries(by).filter(([, l]) => l.length);
}
