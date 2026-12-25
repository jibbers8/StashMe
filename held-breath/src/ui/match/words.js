// Plain sentences for everything the simulation knows. No frame-data jargon: a player who has never seen a fighting
// game should be able to follow what may happen, and afterwards why it did.
import * as S from '../../sim/index.js';
import { lead } from './forecast.js';

const SOLID = { stone: 'The rock', ice: 'The ice', glass: 'The glass' };
const cap = (t) => t.charAt(0).toUpperCase() + t.slice(1);
export const moveName = (s, i, id) => { const m = S.moveDef(s.f[i], id); return m ? m.name : id; };

// ───────────────────────── time in words ─────────────────────────
let exact = false;
/** the setting "Show exact numbers". Off, nothing on the screen is counted in ticks */
export const setExact = (on) => { exact = !!on; };
export const isExact = () => exact;
export const ticks = (n) => n + (Math.abs(n) === 1 ? ' tick' : ' ticks');
const SPEED = ['very slow', 'slow', 'medium', 'fast', 'very fast'];
/** how soon a move does its work: 1 very slow to 5 very fast. For a movement it is how soon you may choose again */
export function speedOf(m) {
  const own = m.cat === 'move' && m.total > 2, n = own ? m.total : m.startup;
  return 5 - (own ? [10, 16, 24, 32] : [6, 9, 13, 17]).filter((x) => n > x).length;
}
export const speedWord = (m) => SPEED[speedOf(m) - 1];
const count = (n) => (exact ? ` (${ticks(n)})` : '');
/** "a moment before you", "well before you", "far ahead of you" */
export const ahead = (n, who) => (n <= 4 ? `a moment before ${who}` : n <= 12 ? `well before ${who}` : `far ahead of ${who}`) + count(n);
const lead3 = (n) => (n <= 4 ? 'a moment ahead' : n <= 12 ? 'well ahead' : 'far ahead') + count(n);

/** who chooses, who starts first and why: [what is going on, who starts first]. me = the player reading this; n = names of both */
export function headline(s, me, n) {
  const f = s.f[me], o = s.f[1 - me], a = S.modeOf(s, f), b = S.modeOf(s, o), them = n[1 - me], doing = o.m ? moveName(s, 1 - me, o.m) : '', left = Math.max(1, Math.round(S.freeIn(o)));
  if (a === 'free' && b === 'free') {
    if (!s.turn) return ['You both choose', 'In secret. Time only moves once you both have.'];
    const d = S.waitOf(f) - S.waitOf(o), who = d > 0 ? `${them} starts ${ahead(d, 'you')}.` : d < 0 ? `You start ${ahead(-d, them)}.` : 'You start at the same moment.';
    const is = (q, x) => ({ hit: q === f ? 'You are being hit' : `${them} is being hit`, block: q === f ? 'You are still blocking' : `${them} is still blocking`, down: q === f ? 'You are getting up' : `${them} is getting up` }[x]);
    return [is(f, f.st) || is(o, o.st) || 'You both choose', who, 1];
  }
  if (a === 'free') {
    if (o.st === 'hit') return [`${them} is being hit`, 'You act first. They cannot answer yet, so keep hitting.'];
    if (o.st === 'block') return [`${them} is still blocking`, `You start ${ahead(left, 'them')}.`];
    if (o.st === 'down') return [`${them} is on the floor`, `You start ${ahead(left, 'them')}.`];
    if (b === 'feint') return ['You act first', `${them} feinted, so ${doing} may never come.`];
    return ['You act first', doing ? `${them} is still busy with ${doing}.` : ''];
  }
  if (a === 'stun') return f.st === 'hit' ? ['You are being hit', 'Choose how to take it.'] : f.st === 'block' ? ['You are blocking', `${them} acts first, and may strike again.`] : [`${them} acts first`, 'You are getting up.'];
  if (a === 'feint') return [`${them} can act`, `You feinted, so you may drop ${moveName(s, me, f.m)} for something else.`];
  if (a === 'late') return [`${them} acts first`, `You are still recovering from ${moveName(s, me, f.m)}. A Breath would end it now.`];
  return [`${them} acts first`, f.m ? `You are still busy with ${moveName(s, me, f.m)}.` : ''];
}

const attacks = (m) => m && (m.cat === 'strike' || m.cat === 'super' || m.cat === 'element' || !!m.hits);
/** what the forecast says, for the reader: the outcome first, then who starts first afterwards */
export function verdict(fc, s, me, n) {
  const o = 1 - me, them = n[o];
  if (fc.veiled[o]) return { text: 'Steam hides the forecast.', tone: 'fog' };
  const early = fc.marks.filter((k) => !k.late), f0 = early.find((k) => k.e !== 'slam' && k.e !== 'ko'), theirs = fc.used[o].m;
  const L = lead(fc, me), then = fc.over ? '' : L > 0 ? ` Then you start ${lead3(L)}.` : L < 0 ? ` Then they start ${lead3(-L)}.` : ' Then you start together.';
  const def = (i) => S.moveDef(s.f[i], fc.used[i].m), unready = (i) => attacks(def(i)) && (fc.starts[i] === null || f0.t <= fc.starts[i] + def(i).startup);
  let what, tone = 'even';
  if (fc.over && fc.openState.win === me) { what = 'This wins the fight'; tone = 'good'; }
  else if (fc.over && fc.openState.win === o) { what = 'This loses you the fight'; tone = 'bad'; }
  else if (!f0) {
    const late = fc.marks.find((k) => k.late && k.e !== 'slam' && k.e !== 'tech');
    what = late ? `${late.i === me ? 'Theirs' : 'Yours'} is still on its way` : 'Nobody gets hit';
  } else {
    const mine = f0.i === me, dmg = fc.lost[f0.i], both = early.some((k) => k.e === 'hit' && k.i === me) && early.some((k) => k.e === 'hit' && k.i === o);
    if (f0.e === 'tech') what = 'Your grabs cancel out';
    else if (f0.e === 'rupture') { what = mine ? 'You throw them off you' : 'They throw you off'; tone = mine ? 'good' : 'bad'; }
    else if (both) what = `You trade blows: you deal ${fc.lost[o]} and take ${fc.lost[me]}`;
    else if (f0.e === 'hit' || f0.e === 'crush') {
      const g = def(f0.i), was = s.f[f0.i].st === 'hit'; tone = mine ? 'bad' : 'good';
      if (mine) what = f0.by === me ? `You hurt yourself for ${dmg}` : was ? `They hit you again for ${dmg}` : g && g.guard ? `They get past your guard for ${dmg}` : unready(me) ? `They reach you before you are ready, for ${dmg}` : attacks(g) && f0.t > (fc.starts[me] || 0) + g.startup + g.active ? `You miss, and they hit you for ${dmg}` : `They hit you for ${dmg}`;
      else what = f0.by === o ? `They hurt themselves for ${dmg}` : was ? `You keep the combo going for ${dmg}` : g && g.guard ? `You get past their guard for ${dmg}` : unready(o) ? `You hit first for ${dmg}` : `You hit them for ${dmg}`;
    }
    else if (f0.e === 'perfect') { what = mine ? 'You guard it perfectly' : 'They guard it perfectly'; tone = mine ? 'good' : 'bad'; }
    else if (f0.e === 'block') what = mine ? 'You guard it' : 'They guard it';
    else if (f0.e === 'armor') { what = mine ? 'You walk through their hit' : 'They walk through your hit'; tone = mine ? 'good' : 'bad'; }
    else what = 'You clash';
    if (exact) what += ` (tick ${f0.t})`;
  }
  if (tone === 'even' && L > 2) tone = 'good'; if (tone === 'even' && L < -2) tone = 'bad';
  return { pre: theirs === 'keep' ? '' : `If ${them} ${theirs === 'wait' ? 'waits' : 'uses ' + moveName(s, o, theirs)}: `, text: what + '.' + then, tone, lead: L };
}

// ───────────────────────── after the fact ─────────────────────────
/** gathers what matters while a turn plays; tell() turns it into one line */
const THING = { stone: 'rock', water: 'water', ice: 'ice', fire: 'fire', bolt: 'lightning', wind: 'wind', air: 'wind', steam: 'steam' };
export function createTrace(s, used) {
  const list = [], pre = (st) => st.f.map((f) => ({ st: f.st, m: f.m, t: f.t, x: f.x, y: f.y, g: f.ground }));
  const start = pre(s);
  const began = [null, null];
  return {
    used, start, began,
    add(e, before, now) { if (e.e === 'move') began[e.i] = e.m; if (/^(hit|block|perfect|armor|slam|tech|crush|rupture|clack|ko|down|stale)$/.test(e.e)) list.push({ ...e, was: pre(before), gap: Math.abs(before.f[0].x - before.f[1].x) }); this.end = now; },
    list,
  };
}
export function tell(tr, s, me, n) {
  if (!tr) return '';
  const o = 1 - me, my = (i) => (i === me ? 'Your' : `${n[i]}'s`), nm = (i, id) => moveName(s, i, id), who = (i) => (i === me ? 'You' : n[i]), obj = (i) => (i === me ? 'you' : n[i]);
  const acted = (i, q) => q.was[i].m || (tr.used[i] && tr.used[i].m) || null;
  const seen = (q) => q.i === 0 || q.i === 1;
  const big = /^(hit|perfect|crush|tech|rupture|armor|block)$/, reel = [me, o].find((i) => s.f[i].st === 'hit');
  // whoever is reeling now is the story; otherwise the first contact of the turn is
  const main = (reel !== undefined && tr.list.find((q) => q.i === reel && (q.e === 'hit' || q.e === 'crush'))) || tr.list.find((q) => big.test(q.e) && seen(q));
  if (!main) {
    const clack = tr.list.find((q) => q.e === 'clack' && q.by !== undefined) || tr.list.find((q) => q.e === 'clack');
    if (clack) { // a solid between the two takes a melee blow; say whose blow it was when only one side swung
      const sw = [me, o].filter((i) => { const m = tr.began[i] && S.moveDef(s.f[i], tr.began[i]); return m && (m.hits || m.cat === 'strike'); });
      const what = SOLID[clack.mat] || 'Something solid'; return sw.length === 1 ? `${what} took ${sw[0] === me ? 'your' : n[sw[0]] + "'s"} ${nm(sw[0], tr.began[sw[0]])}.` : `${what} was in the way.`;
    }
    const swung = [me, o].find((i) => { const m = tr.began[i] && S.moveDef(s.f[i], tr.began[i]); return m && (m.cat === 'strike' || m.cat === 'super'); });
    if (swung !== undefined) { const g = Math.abs(s.f[0].x - s.f[1].x); return `${my(swung)} ${nm(swung, tr.began[swung])} hit nothing${g > 90 ? ': too far away' : ''}.`; }
    return '';
  }
  const v = main.i, a = main.by === 0 || main.by === 1 ? main.by : 1 - v, /* leftover fire or steam may belong to nobody */ was = main.was && main.was[v], vm = was && was.m && S.moveDef(s.f[v], was.m), am = acted(a, main), ad = am && S.moveDef(s.f[a], am);
  // a hit that the attacker's present move cannot have made came from something set going earlier
  const old = !ad || ad.cat === 'sys' || ad.cat === 'move' && !ad.hits || ad.cat === 'guard' && !ad.hits || (main.was && main.was[a].m === am && main.was[a].t < ad.startup - 1) || (ad.cat === 'strike' && main.gap > 190);
  const atk = old ? `${THING[main.el] || 'attack'} from before` : nm(a, am);
  const hits = tr.list.filter((q) => q.e === 'hit' && q.i === v), total = hits.reduce((d, q) => d + q.dmg, 0) + tr.list.filter((q) => q.e === 'slam' && q.i === v).reduce((d, q) => d + q.dmg, 0);
  const slam = tr.list.some((q) => q.e === 'slam' && q.i === v) ? ` and slammed ${obj(v)} into ${tr.list.find((q) => q.e === 'slam').k === 'wall' ? 'the wall' : 'something solid'}` : '';
  if (main.e === 'tech') return 'You grabbed each other and broke apart.';
  if (main.e === 'rupture') return `${who(v)} burst free with Rupture.`;
  if (main.e === 'perfect') return `Perfect guard: ${who(v)} read the exact moment of ${my(a).toLowerCase() === 'your' ? 'your' : my(a)} ${atk}.`;
  if (main.e === 'crush') return `${who(v)} blocked once too often and ${v === me ? 'your' : 'their'} guard was crushed.`;
  if (main.e === 'armor') return `${who(v)} walked straight through ${my(a) === 'Your' ? 'your' : my(a)} ${atk}.`;
  if (main.e === 'block') return main.shaky ? `${who(v)} blocked ${my(a) === 'Your' ? 'your' : my(a)} ${atk} at the wrong height, which hurts more.` : `${who(v)} blocked ${my(a) === 'Your' ? 'your' : my(a)} ${atk}.`;
  if (main.by === v) return `${who(v)} got caught in ${v === me ? 'your' : 'their'} own element: ${total}.`;
  if (main.el === 'bolt' && main.n === 1 && (!am || am === 'wait')) return `Lightning found ${obj(v)}: ${total}.`;
  const theirs = (i) => (i === me ? 'your' : i === v && a === me ? 'their' : `${n[i]}'s`);
  const grab = am && S.moveDef(s.f[a], am).ai && S.moveDef(s.f[a], am).ai.role === 'grab';
  let line;
  if (was && was.st === 'hit') line = `${my(a)} ${atk} kept the combo going`;
  else if (vm && vm.guard && grab) line = `Guard beaten by a throw: ${my(a) === 'Your' ? 'your' : my(a)} ${atk} went straight through`;
  else if (vm && vm.guard) line = `${my(a)} ${atk} got around ${theirs(v)} guard`;
  else if (vm && vm.cat !== 'move' && was.t < vm.startup) line = `${my(a)} ${atk} landed before ${theirs(v)} ${vm.name} was ready`;
  else if (vm && vm.cat !== 'move' && was.t >= vm.startup + vm.active) line = `${my(a)} ${atk} caught ${theirs(v)} ${vm.name} on the way back`;
  else if (vm && vm.cat !== 'move') line = `${my(a)} ${atk} beat ${theirs(v)} ${vm.name} outright`;
  else if (vm && vm.cat === 'move' && vm.id !== 'wait') line = `${my(a)} ${atk} caught ${obj(v)} moving`;
  else line = `${my(a)} ${atk} landed clean`;
  return `${line}${slam}: ${total} damage${hits.length > 1 ? ` over ${hits.length} hits` : ''}.`;
}
/** the second line of a card: {speed 1..5 or 0, text} */
export function facts(m) {
  if (m.id === 'wait') return { speed: 0, text: 'you choose' };
  if (m.cat === 'sys') return { speed: 0, text: { brace: 'take less', rupture: 'break free' }[m.id] || '' };
  const speed = speedOf(m); if (!exact) return { speed, text: SPEED[speed - 1] };
  return { speed, text: m.cat === 'move' ? ticks(m.total) : m.cat === 'guard' ? `from tick ${m.startup}` : m.ai && m.ai.role === 'setup' && !m.hits ? `ready at ${m.startup}` : `hits at ${m.startup}` };
}
/** strike beats throw, throw beats guard, guard beats strike: which of the three a move is, or '' */
export const kindOf = (m) => (!m ? '' : m.ai && m.ai.role === 'grab' ? 'throw' : m.guard ? 'guard' : m.cat === 'strike' || m.cat === 'super' || (m.cat === 'element' && (m.hits || (m.ai && /poke|heavy|zone|launch/.test(m.ai.role)))) ? 'strike' : '');
/** what a move is, in one word */
export const KIND = (m) => ({ strike: 'Strike', throw: 'Throw', guard: 'Guard' }[m.cat === 'super' ? '' : kindOf(m)] || { super: 'Super', move: 'Move', element: 'Setup' }[m.cat] || '');
/** the moves of a quick duel, one breath each: what it does and when to want it */
const QUICK_SAY = {
  guard: 'Stops any strike. Throws go straight through it.', grab: 'Grabs them, even through a guard. A strike beats it.', step: 'Move without attacking. Get close, or get away.',
  plunge: 'Drop straight down.', wait: 'Hang in the air a moment longer.',
  e_gravel: 'Your fastest hit. Only works up close.', e_rampart: 'Raise a wall of rock. It stays until something breaks it.', e_palm: 'Punch the nearest wall and it flies at them in pieces.', e_riser: 'A pillar shoots up under their feet, from any distance.', e_landmark: 'The ground itself heaves up and throws them.',
  w_palm: 'Your fastest hit. A push from up close.', w_lash: 'A long whip of water. It leaves them soaked.', w_snap: 'Freezes whatever is wet. Soaked feet stick to the floor.', w_breaker: 'A slow, heavy wave that carries them away.', w_tide: 'All your water comes home and floods the floor.',
  f_flint: 'Your fastest hit. A snap punch from up close.', f_lance: 'A long burning kick. Reaches far and lights the floor.', f_wheel: 'A ring of fire rolls at them and lights the floor.', f_kickoff: 'Ride a jet of fire in any direction. The exhaust burns.', f_crown: 'Every fire on the stage erupts at once.',
  a_brush: 'Your fastest hit. Shoves them away.', a_pin: 'A whirling kick. The faster you are, the harder it lands.', a_still: 'Stops dead and lets all your speed out in one burst.', a_lift: 'The air under them rushes up and takes them along.', a_everything: 'One breath that blows everything off the stage.',
};
/** what to say about a move: the short version unless every setting is on the table */
export const about = (m, quick, full) => (quick && QUICK_SAY[m.id]) || (full ? plain(m.desc || '') : gist(plain(m.desc || ''), 80));
/** what beats what, in words: 'Strike beats throw' */
export const BEATS = { strike: 'throw', throw: 'guard', guard: 'strike' };
/** rule texts written with numbers of ticks, in plain words */
export const plain = (t) => (exact ? t : t.replace(/\bthe tick\b/g, 'the moment').replace(/\bevery \d+ ticks?\b/g, 'every moment').replace(/\b(\d+) ticks? (late|sooner|earlier|later|longer|faster)\b/g, (_, n, x) => (n < 3 ? 'a little ' : '') + x).replace(/\b(for|within|after|in|lasts) (\d+) ticks?\b/g, (_, a, n) => `${a} ${n < 20 ? 'a moment' : n < 80 ? 'about a second' : 'a few seconds'}`).replace(/\b(\d+) ticks?\b/g, (_, n) => (n < 20 ? 'a moment' : n < 80 ? 'about a second' : 'a few seconds')));
/** the first sentence or two of a gauge's own hint, short enough for one line */
export const gist = (t, max = 92) => { let out = ''; for (const q of t.split(/(?<=[.;])\s+/)) { if (out && (out + q).length > max) break; out += (out ? ' ' : '') + q; } return out.replace(/;$/, '.'); };
