// Plain sentences for everything the simulation knows. No frame-data jargon: a player who has never seen a fighting
// game should be able to follow what may happen, and afterwards why it did.
import * as S from '../../sim/index.js';
import { lead } from './forecast.js';

const SOLID = { stone: 'The rock', ice: 'The ice', glass: 'The glass' };
export const ticks = (n) => n + (Math.abs(n) === 1 ? ' tick' : ' ticks');
const cap = (t) => t.charAt(0).toUpperCase() + t.slice(1);
export const moveName = (s, i, id) => { const m = S.moveDef(s.f[i], id); return m ? m.name : id; };

/** who can act and why. me = the player reading this; n = names of both */
export function headline(s, me, n) {
  const f = s.f[me], o = s.f[1 - me], a = S.modeOf(s, f), b = S.modeOf(s, o), them = n[1 - me], left = Math.max(1, Math.round(S.freeIn(o))), mine = Math.max(1, Math.round(S.freeIn(f)));
  const doing = o.m ? moveName(s, 1 - me, o.m) : '';
  if (a === 'free') {
    if (b === 'free') {
      if (!S.ready(f)) return ['You both can act', `You may cut ${moveName(s, me, f.m)} short, because ${them} is ready.`];
      if (!S.ready(o)) return ['You both can act', `${them} may cut ${doing} short, because you are ready.`];
      return ['You both can act', s.turn ? 'Neither of you is committed to anything.' : 'Choose in secret. Time only moves once you both have.'];
    }
    if (o.st === 'hit') return [`${them} is reeling`, `You act first, ${ticks(left)} ahead. Keep hitting.`];
    if (o.st === 'block') return ['You act first, ' + ticks(left) + ' ahead', `${them} is still holding your last blow.`];
    if (o.st === 'down') return [`${them} is on the floor`, `Up again in ${ticks(left)}.`];
    if (b === 'feint') return ['You act first, ' + ticks(left) + ' ahead', `${them} declared a feint, so ${doing} may never come.`];
    return ['You act first, ' + ticks(left) + ' ahead', doing ? `${them} is still busy with ${doing}.` : ''];
  }
  if (a === 'stun') {
    if (f.st === 'hit') return ['You are being hit', 'Choose how to take it.'];
    if (f.st === 'block') return [`${them} acts first, ${ticks(mine)} ahead`, 'You blocked, and the blow is still pushing you.'];
    return [`${them} acts first, ${ticks(mine)} ahead`, 'You are getting up.'];
  }
  if (a === 'feint') return [`${them} can act`, `You feinted, so you may drop ${moveName(s, me, f.m)} for something else.`];
  if (a === 'late') return [`${them} acts first, ${ticks(mine)} ahead`, `You are recovering from ${moveName(s, me, f.m)}. A Breath would end it now.`];
  return [`${them} acts first, ${ticks(mine)} ahead`, f.m ? `You are still busy with ${moveName(s, me, f.m)}.` : ''];
}

/** what the forecast says, for the reader */
export function verdict(fc, s, me, n) {
  const o = 1 - me, theirs = fc.used[o].m, them = n[o];
  if (fc.veiled[o]) return { text: 'Steam hides the forecast.', tone: 'fog' };
  const early = fc.marks.filter((k) => !k.late), f0 = early.find((k) => k.e !== 'slam' && k.e !== 'ko');
  const guess = theirs === 'keep' ? '' : `If ${them} ${theirs === 'wait' ? 'waits' : 'uses ' + moveName(s, o, theirs)}: `;
  const L = lead(fc, me), then = fc.over ? '' : L > 0 ? `You act first by ${L}.` : L < 0 ? `${them} acts first by ${-L}.` : 'You both act next.';
  let what, tone = 'even', after = '';
  if (fc.over && fc.openState.win === me) { what = 'this wins the fight.'; tone = 'good'; }
  else if (fc.over && fc.openState.win === o) { what = 'this loses you the fight.'; tone = 'bad'; }
  else if (!f0) {
    const late = fc.marks.find((k) => k.late && k.e !== 'slam');
    what = late && late.e === 'tech' ? 'nothing connects yet.' : late ? '' : 'nothing connects.';
    if (late && late.e !== 'tech') after = late.i === me ? ` Theirs lands ${ticks(late.t - fc.open)} later.` : ` Yours lands ${ticks(late.t - fc.open)} later.`;
  } else {
    const at = ` at tick ${f0.t}`;
    const both = early.some((k) => k.e === 'hit' && k.i === me) && early.some((k) => k.e === 'hit' && k.i === o);
    if (f0.e === 'tech') what = 'your grabs cancel out.';
    else if (both) { what = `you trade blows: ${fc.lost[o]} to them, ${fc.lost[me]} to you.`; }
    else if (f0.e === 'hit' && f0.i === o) { what = `you hit first${at} for ${fc.lost[o]}.`; tone = 'good'; }
    else if (f0.e === 'hit') { what = `you are hit${at} for ${fc.lost[me]}.`; tone = 'bad'; }
    else if (f0.e === 'perfect') { what = f0.i === me ? `a perfect guard${at}.` : `they guard it perfectly${at}.`; tone = f0.i === me ? 'good' : 'bad'; }
    else if (f0.e === 'block') { what = f0.i === me ? `you block it${at}.` : `they block it${at}.`; }
    else if (f0.e === 'armor') { what = f0.i === me ? `you walk through their hit${at}.` : `they walk through your hit${at}.`; tone = f0.i === me ? 'good' : 'bad'; }
    else what = 'you clash.';
  }
  if (tone === 'even' && L > 2) tone = 'good'; if (tone === 'even' && L < -2) tone = 'bad';
  return { pre: guess, text: ((guess ? what : cap(what)) + (then ? ' ' + then : '') + after).trim(), tone, lead: L };
}

// ───────────────────────── after the fact ─────────────────────────
/** gathers what matters while a turn plays; tell() turns it into one line */
const THING = { stone: 'rock', water: 'water', ice: 'ice', fire: 'fire', bolt: 'lightning', wind: 'wind', air: 'wind', steam: 'steam' };
export function createTrace(s, used) {
  const list = [], pre = (st) => st.f.map((f) => ({ st: f.st, m: f.m, t: f.t, x: f.x, y: f.y, g: f.ground }));
  const start = pre(s);
  return {
    used, start,
    add(e, before, now) { if (/^(hit|block|perfect|armor|slam|tech|crush|rupture|clack|ko|down|stale)$/.test(e.e)) list.push({ ...e, was: pre(before), gap: Math.abs(before.f[0].x - before.f[1].x) }); this.end = now; },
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
      const sw = [me, o].filter((i) => { const m = tr.used[i] && S.moveDef(s.f[i], tr.used[i].m); return m && (m.hits || m.cat === 'strike'); });
      const what = SOLID[clack.mat] || 'Something solid'; return sw.length === 1 ? `${what} took ${sw[0] === me ? 'your' : n[sw[0]] + "'s"} ${nm(sw[0], tr.used[sw[0]].m)}.` : `${what} was in the way.`;
    }
    const swung = [me, o].find((i) => { const m = tr.used[i] && S.moveDef(s.f[i], tr.used[i].m); return m && (m.cat === 'strike' || m.cat === 'super'); });
    if (swung !== undefined) { const g = Math.abs(s.f[0].x - s.f[1].x); return `${my(swung)} ${nm(swung, tr.used[swung].m)} hit nothing${g > 90 ? ': too far away' : ''}.`; }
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
/** a move's facts as short labels for its card */
export function facts(m) {
  const out = [];
  if (m.cat === 'move') out.push(m.id === 'wait' ? 'you choose how long' : m.total ? `${m.total} ticks` : '');
  else if (m.cat === 'guard') out.push(m.startup <= 1 ? 'instant' : `from tick ${m.startup}`);
  else if (m.cat === 'sys') out.push('');
  else out.push(m.ai && m.ai.role === 'setup' && !m.hits ? `ready at ${m.startup}` : `hits at ${m.startup}`);
  return out.filter(Boolean);
}
