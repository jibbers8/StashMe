// The climb on screen: choose who goes up, meet the next person, learn something from every win, and see what it was all for.
// The rules live in run.js and progress.js; this file only shows them and hands bouts to the match screen.
import { h, put, button, sharp, copyText } from './dom.js';
import { MODS } from '../../sim/index.js';
import { KINDS, WHO, ink, nameOf } from './words.js';
import { back, stepper, backdrop, icon, page } from './parts.js';
import { RIVALS, TEMPER, rival, fightsLike, place } from './rivals.js';
import * as R from './run.js';
import * as P from './progress.js';
import { encodeReplay } from './code.js';
import { saveReplay } from './store.js';

const live = (r) => r && (r.state === 'card' || r.state === 'choose');
const NTH = ['first', 'second', 'third', 'fourth', 'fifth', 'sixth', 'last'];
let warned = false; // said once per visit: nothing here will be remembered

export function climbScreen(ctx, arg, data) {
  const p = P.load();
  if (arg === 'record') return recordScreen(ctx, p);
  if (data?.end) return resultScreen(ctx, p, data);
  if (live(p.run) && arg !== 'new') return p.run.state === 'choose' ? resultScreen(ctx, p, null) : boutScreen(ctx, p);
  return startScreen(ctx, p);
}
/** the word for the title screen: is somebody half way up? */
export const waiting = () => { const r = P.load().run; return live(r) ? `${nameOf(r.kind)} is waiting at the ${NTH[r.at]} bout.` : ''; };

// ───────────── shared pieces ─────────────
/** seven steps up: the ones behind you are filled, landings have a flag */
function stairs(run, at = run.at, lost = false) {
  const m = R.mountain(run);
  return h('ol.sh-stairs', { 'aria-label': `${at} of ${R.BOUTS} bouts won` }, m.map((b, n) => h('li', { class: (n < at ? 'on' : n === at ? (lost ? 'fell' : 'now') : '') + (b.boss ? ' boss' : ''), style: { '--i': n }, title: n <= at ? b.rival.name : b.boss ? (b.boss === 1 ? 'The keeper of the landing' : 'The top') : 'Somebody', 'aria-hidden': 'true' })));
}
function body(run, hp = run.hp, from = hp, label = 'Your health') {
  const max = R.fullHp(run.kind), w = (x) => (100 * x) / max + '%', low = Math.min(hp, from);
  return h('div.sh-body', null, h('p', null, h('span', null, label), h('b', null, `${hp} of ${max}${hp > low ? `, ${hp - low} of it just now` : ''}`)), h('div.sh-bar', { role: 'img', 'aria-label': `${label}: ${hp} of ${max}` }, h('i', { style: { width: w(low) } }), hp > low && h('i.up', { style: { width: w(hp - low) } })));
}
const rule = (id, tag) => h('div.sh-rule', null, h('h3.sh-h3', null, MODS[id].name), h('p', null, MODS[id].text, tag && h('span', null, ' ' + tag)));
const learned = (run) => run.took.length > 0 && h('details.sh-took', null, h('summary', null, `${run.took.length} ${run.took.length === 1 ? 'teaching' : 'teachings'} learned`), h('ul', null, run.took.map((id) => h('li', null, h('b', null, MODS[id].name + '. '), MODS[id].text))));
const said = (text, who) => h('p.sh-says', null, '\u201c' + text + '\u201d', who && h('span.sh-sr', null, ' says ' + who));
const newsList = (news) => news.length > 0 && h('ul.sh-news', { 'aria-label': 'New' }, news.map((q) => h('li', null, icon('check', 2), h('span', null, q.say))));
function forgetful(ctx) {
  if (P.keeps()) return null; warned = true;
  return h('div.sh-forget', { role: 'note' }, h('p', null, 'This browser does not let the page save anything. Your climb and everything you earn last until you close it. A progress code brings them back.'), h('button.sh-mini', { type: 'button', onclick: () => ctx.go('climb', 'record') }, 'Get a progress code'));
}
/** a standing figure on its own colour, drawn while the screen is open */
function figure(ctx, kind, opt) {
  const art = h('canvas.sh-portrait', { 'aria-hidden': 'true' }), o = { kind, look: 0, flip: false, ...opt };
  return { art, o, draw(t) { sharp(art); try { ctx.renderer?.portrait?.(art, o.kind, { t, flip: o.flip, look: o.look }); } catch (err) { console.warn(err); ctx.stage.idle(); } } };
}
const frame = (el, kind, fig, title, more) => ({ el, back: '', theme: kind, title, enter() { this.ctx.stage.run((dt, t) => fig.draw(t)); }, ...more });

// ───────────── who goes up ─────────────
function startScreen(ctx, p) {
  const was = p.run, pick = { kind: was?.kind || ctx.fav(), look: 0, tier: Math.min(was ? was.tier : P.openTier(p), P.openTier(p)) }; if (was && P.hasLook(p, was.kind, was.look)) pick.look = was.look;
  const fig = figure(ctx, pick.kind), name = h('h2.sh-big'), line = h('p.sh-line'), goal = h('p.sh-goal'), looks = h('div.sh-looks'), open = P.openTier(p);
  const tabs = h('div.sh-four', { role: 'radiogroup', 'aria-label': 'Who goes up' }, KINDS.map((k) => h('button.sh-elem', { type: 'button', role: 'radio', 'data-k': k, onclick: () => { pick.kind = k; if (!P.hasLook(p, k, pick.look)) pick.look = 0; show(); } }, WHO[k].element)));
  const tierNote = h('p.sh-tier-n'), tier = open > 0 && stepper('Climb', R.TIERS.slice(0, open + 1).map((t, i) => ({ value: i, label: t.name })), pick.tier, (v) => { pick.tier = v; show(); });
  const go = button('Start climbing', () => { ctx.setFav(pick.kind); const run = R.newRun({ seed: Math.floor(Math.random() * 2 ** 31), ...pick }); P.save({ ...p, run }); ctx.go('climb'); }, 'sh-go', { 'data-first': true });
  const el = h('div.sh-climb', null, backdrop(), fig.art, h('div.sh-climb-in', null, h('header.sh-climb-top', null, back(ctx), h('button.sh-mini', { type: 'button', onclick: () => ctx.go('climb', 'record') }, 'Records and progress code')),
    h('div.sh-panel.sh-climb-panel', null, h('h1.sh-h2', null, 'The climb'), h('p', null, 'Seven bouts, one body. Health comes back only in part, and every win teaches you something new. Lose once and you start again at the bottom.'), tabs, name, line, looks, tier && h('div.sh-tier', null, tier, tierNote), goal, forgetful(ctx), h('div.sh-row.sh-climb-act', null, go))));
  function show() {
    const k = pick.kind; fig.o.kind = k; fig.o.look = pick.look; ink(el, k); ctx.theme(k); name.textContent = nameOf(k); line.textContent = WHO[k].line; goal.textContent = P.nextGoal(p, k);
    for (const t of tabs.children) t.setAttribute('aria-checked', t.dataset.k === k ? 'true' : 'false');
    const list = P.looksOf(p, k), on = list.filter((l) => l.open); put(looks, on.length > 1 && h('div.sh-choice', { role: 'radiogroup', 'aria-label': 'Colours' }, on.map((l) => h('button.sh-pick', { type: 'button', role: 'radio', 'aria-checked': l.n === pick.look ? 'true' : 'false', onclick: () => { pick.look = l.n; show(); looks.querySelector('[aria-checked=true]')?.focus(); } }, l.name))));
    tierNote.textContent = R.TIERS.slice(1, pick.tier + 1).map((t) => t.rule).join(' ');
  }
  show(); return frame(el, pick.kind, fig, 'The climb. Choose who goes up.', { ctx });
}

// ───────────── the card before a bout ─────────────
function boutScreen(ctx, p) {
  const run = p.run, b = R.bout(run), x = b.rival, fig = figure(ctx, x.kit, { look: x.look, flip: true }), quit = h('div.sh-quit');
  const ask = () => { put(quit, h('p', null, 'Give up this climb? What you have earned stays yours.'), h('div.sh-row', null, button('Give it up', () => { const [n] = P.record(p, { ...run, state: 'lost' }, null, false); P.save(n); ctx.go('climb', 'new'); }, 'sh-small'), h('button.sh-mini', { type: 'button', onclick: () => { put(quit, give); give.focus(); } }, 'Keep going'))); quit.querySelector('button').focus(); };
  const give = h('button.sh-mini', { type: 'button', onclick: ask }, 'Give up this climb'); put(quit, give);
  const odd = [...b.w.map((id) => rule(id)), ...b.own.map((id) => rule(id, MODS[id].k === 'teach' ? '(Theirs, not yours.)' : ''))];
  const el = h('div.sh-climb.sh-bout', { 'data-boss': b.boss || undefined }, backdrop(), fig.art, h('div.sh-climb-in', null, h('header.sh-climb-top', null, back(ctx), stairs(run)),
    h('div.sh-panel.sh-climb-panel', null,
      h('p.sh-where', null, `${run.tries ? 'Once more: the ' : 'The '}${NTH[run.at]} bout. ${place(x)}.`), h('h1.sh-big', null, x.name), h('p.sh-like', null, `${fightsLike(x)}. ${TEMPER[x.style]}.`), h('p.sh-how', null, x.how), said(x.hello, x.name),
      odd.length > 0 && h('div.sh-rules', null, odd), ink(h('div.sh-mine', null, body(run, run.hp, run.hp, `${nameOf(run.kind)}\u2019s health`), learned(run)), x.kit), quit,
      h('div.sh-row.sh-climb-act', null, button('Fight', () => fightOn(ctx, p), 'sh-go', { 'data-first': true, 'data-sound': 'start' })))));
  return frame(el, x.kit, fig, `The ${NTH[run.at]} bout. ${x.name}. ${x.how}`, { ctx });
}
function fightOn(ctx, p) {
  const run = p.run, set = R.setupOf(run), foe = R.bout(run).rival;
  ctx.fight({ ...set, notes: [...set.match.mods.w, ...R.bout(run).own], onDone(replay, r) {
    const s = r?.state, end = { win: r?.win === 0 ? 0 : r?.win === 1 ? 1 : -1, hp: s?.f[0].hp ?? 0, turns: replay.log.length, ticks: s?.tick ?? 0 }, next = R.after(run, end), [q, news] = P.record(p, next, foe.id, end.win === 0);
    P.save(q); if (!replay.custom) encodeReplay(replay).then((code) => saveReplay({ code, a: replay.a, b: replay.b, stage: replay.stage, win: end.win, turns: end.turns, ticks: end.ticks, at: Date.now(), foe: foe.name })).catch((err) => console.warn(err));
    ctx.go('climb', '', { end, news, foe: foe.id, replay, setup: set, before: run });
  } });
}

// ───────────── after a bout ─────────────
function resultScreen(ctx, p, data) {
  const run = p.run, m = R.mountain(run), end = data?.end, foe = rival(data?.foe) || m[Math.max(0, run.at - 1)].rival, won = run.state === 'choose' || run.state === 'done', lost = run.state === 'lost', draw = !won && !lost, max = R.fullHp(run.kind);
  const who = lost ? foe.kit : run.kind, fig = figure(ctx, who, lost ? { look: foe.look, flip: true } : { look: run.look }), left = end && won ? Math.max(1, Math.round(end.hp)) : run.hp;
  const take = (id) => { P.save({ ...p, run: R.choose(run, id) }); ctx.sfx('confirm'); ctx.go('climb'); };
  const watch = data?.replay && h('button.sh-mini', { type: 'button', onclick: () => ctx.watch(data.replay, { setup: data.setup }) }, 'Watch it back');
  const title = draw ? 'Nobody wins' : lost ? (run.at ? 'That is as far as it goes' : 'Straight back down') : run.state === 'done' ? 'The top' : `${foe.name} is beaten`;
  const parts = [h('h1.sh-h1', null, title), said(won ? foe.beaten : draw ? foe.hello : foe.wins, foe.name)];
  if (draw) parts.push(h('p', null, `You both went down at once, so it is fought again. You go back in with the ${run.hp} health you came with.`), h('div.sh-row.sh-climb-act', null, button('Again', () => ctx.go('climb'), 'sh-go', { 'data-first': true }), watch));
  if (run.state === 'choose') {
    const list = R.offers(run), rest = Math.min(max, run.hp + Math.round(max * R.REST)) - run.hp;
    parts.push(body(run, run.hp, left), newsList(data?.news || []), h('h2.sh-h2', null, 'Learn one thing'),
      h('div.sh-teach', null, list.map((id) => h('button.sh-lesson-go', { type: 'button', onclick: () => take(id) }, h('span.sh-lesson-t', null, MODS[id].name, MODS[id].el && h('small', null, `Only for ${nameOf(run.kind)}`)), h('span.sh-lesson-d', null, MODS[id].text)))), learned(run),
      h('div.sh-row.sh-climb-act', null, button(rest ? `Rest: ${rest} health` : 'Learn nothing', () => take(null), 'sh-ghost'), watch));
  }
  if (lost || run.state === 'done') {
    const n = run.at, goal = P.nextGoal(p, run.kind);
    parts.push(h('p.sh-line', null, lost ? `${nameOf(run.kind)} won ${n} of ${R.BOUTS} bouts in ${run.turns} turns.` : `${nameOf(run.kind)} beat all seven in ${run.turns} turns.`), newsList(data?.news || []), h('p.sh-goal', null, h('b', null, 'Next: '), goal), learned(run),
      h('div.sh-row.sh-climb-act', null, button(lost ? 'Climb again' : 'Another climb', () => ctx.go('climb', 'new'), 'sh-go', { 'data-first': true }), h('button.sh-mini', { type: 'button', onclick: () => ctx.go('climb', 'record') }, 'Records'), watch), !warned && forgetful(ctx));
  }
  const el = h('div.sh-climb.sh-after', { 'data-end': run.state }, backdrop(), fig.art, h('div.sh-climb-in', null, h('header.sh-climb-top', null, back(ctx), stairs(run, run.at, lost)), h('div.sh-panel.sh-climb-panel', null, parts)));
  return frame(el, who, fig, title, { ctx });
}

// ───────────── records, people, and the code that carries them ─────────────
function recordScreen(ctx, p) {
  const list = h('div.sh-records'), note = h('p.sh-note', { role: 'status' }), area = h('textarea.sh-code', { rows: '3', 'aria-label': 'Paste a progress code', spellcheck: false, autocapitalize: 'off' }), out = h('output.sh-code.sh-code-out', { tabIndex: 0, 'aria-label': 'Your progress code' });
  const fact = (a, b) => h('div', null, h('dt', null, a), h('dd', null, b));
  function draw() {
    out.textContent = P.toCode(p);
    put(list, KINDS.map((k) => { const q = p.by[k], el = h('section.sh-record', { 'aria-label': nameOf(k) }, h('h2.sh-h2', null, nameOf(k)), h('dl.sh-facts', null, fact('Climbs', String(q.tries)), fact('Reached the top', String(q.wins)), fact('Best', q.best ? `${q.best} of ${R.BOUTS} bouts` : 'Not yet'), fact('Hardest finished', q.tier ? R.TIERS[q.tier - 1].name : 'None yet'), q.turns ? fact('Fewest turns', String(q.turns)) : null),
      h('ul.sh-colours', { 'aria-label': 'Colours' }, P.looksOf(p, k).slice(1).map((l) => { const c = h('canvas', { 'aria-hidden': 'true', class: l.open ? '' : 'sh-dark' }); requestAnimationFrame(() => { sharp(c); try { ctx.renderer?.portrait?.(c, k, { t: 0.4, look: l.n }); } catch (err) { console.warn(err); } }); return h('li', null, c, h('span', null, h('b', null, l.name), l.open ? '' : ` ${l.how}.`)); })), h('p.sh-goal', null, h('b', null, 'Next: '), P.nextGoal(p, k))); return ink(el, k); }));
    const met = RIVALS.filter((r) => p.met.includes(r.id)); put(people, h('h2.sh-h2', null, 'People you have beaten'), h('p.sh-note', null, met.length ? `${met.length} of ${RIVALS.length}. You can call any of them to a single match from \u201cPlay\u201d.` : 'Nobody yet. Everybody you beat can be called to a single match from \u201cPlay\u201d.'), met.length > 0 && h('ul', null, met.map((r) => ink(h('li', { title: r.how }, h('b', null, r.name), h('span', null, `${nameOf(r.kit)}. ${TEMPER[r.style]}.`)), r.kit))));
  }
  const people = h('section.sh-people');
  const bring = () => { try { const q = P.merge(p, P.fromCode(area.value)); p = q; P.save(p); area.value = ''; draw(); note.textContent = live(p.run) ? `Welcome back. ${nameOf(p.run.kind)} is waiting at the ${NTH[p.run.at]} bout.` : 'Welcome back. Everything in that code is here now.'; ctx.sfx('confirm'); } catch (err) { note.textContent = err.message; ctx.sfx('deny'); } };
  const el = page(ctx, 'Records', { to: ['climb'], wide: true, lede: P.keeps() ? undefined : 'This browser does not let the page save anything, so all of this lasts until you close it. Copy the progress code below to keep it.' }, list, people,
    h('section.sh-import.sh-carry', null, h('h2.sh-h2', null, 'Progress code'), h('p', null, 'Everything on this page, and the climb you are in, as one line of text. Paste it here or on another device to go on from there.'), out,
      h('div.sh-row', null, button('Copy the code', async () => { if (await copyText(P.toCode(p))) note.textContent = 'Copied.'; else { getSelection()?.selectAllChildren(out); note.textContent = 'This page may not use the clipboard. The code is selected: copy it from here.'; } }, 'sh-small')), area, h('div.sh-row', null, button('Use this code', bring, 'sh-small')), note));
  draw(); return { el, back: ['climb'], title: 'Records.' };
}
