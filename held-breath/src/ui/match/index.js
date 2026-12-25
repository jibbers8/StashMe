// The match: time stops, both sides choose in secret, time runs until somebody can act again. This file is the loop and
// the wiring; the instruments live next door (dock, params, handles, timeline, hud) and the sentences in words.js.
import { planPace, lookAt, soon, until, CINE, TOLD } from './pace.js';
import * as S from '../../sim/index.js';
import { h, say, cls, clamp, icon, tooltips } from './dom.js';
import { theme, applyTheme } from './theme.js';
import { forecast, guesses, matchGuard, isGuard, suggest } from './forecast.js';
import { headline, verdict, createTrace, tell, moveName, setExact, isExact } from './words.js';
import { coach } from './coach.js';
import { createHud } from './hud.js';
import { createDock, GROUPS } from './dock.js';
import { createTimeline } from './timeline.js';
import { createHandles } from './handles.js';
import { createMenu } from './menu.js';
import { tune, keyParam, handParams, highOf, canAim } from './auto.js';
import { createDrama, createLedger, relation } from './drama.js';

/** 'film' is the cinematic pace from pace.js; the others are plain factors */
export const SPEEDS = ['film', 0.25, 0.4, 0.6, 1, 1.5, 2];
const STORE = 'held-breath/1/match';
const loadPrefs = () => { try { return JSON.parse(localStorage.getItem(STORE)) || {}; } catch { return {}; } };
const side = (i) => (i ? 'b' : 'a');
const GONE = Symbol('gone'), UNDO = Symbol('undo'), FORCED = Symbol('forced');

export function createMatchView(root, cfg) {
  const { match, audio, onEnd = () => {}, onQuit = null, replay = null, options = {} } = cfg;
  const shell = cfg.settings || {}; // the shell's live settings object: {speed, flashes, motion, forecast, keys}
  const players = [0, 1].map((i) => ({ type: 'human', ...(cfg.players || [])[i] }));
  const prefs = { speed: 'film', askLate: true, numbers: false, hints: true, detail: false, aim: 'hand', fights: 0, seen: {}, ...loadPrefs() };
  if (shell.speed && shell.speed !== (prefs.shell ?? 1)) { prefs.speed = shell.speed === 'film' ? 'film' : SPEEDS.slice(1).reduce((a, b) => (Math.abs(b - shell.speed) < Math.abs(a - shell.speed) ? b : a)); prefs.shell = shell.speed; } // newest choice wins
  for (const [k, d] of [['numbers', false], ['hints', true]]) if ((shell[k] ?? d) !== (prefs['shell_' + k] ?? d)) prefs[k] = prefs['shell_' + k] = shell[k] ?? d; // again: the newest choice wins
  setExact(prefs.numbers);
  const savePrefs = () => { try { localStorage.setItem(STORE, JSON.stringify(prefs)); } catch { /* private mode: lasts for this match */ } };
  const calm = () => shell.motion === false || options.motion === false || document.documentElement.dataset.motion === 'calm' || matchMedia('(prefers-reduced-motion: reduce)').matches;
  const UI = { pick: 'select', tab: 'toggle', no: 'deny', back: 'back', commit: 'commit', open: 'open', tick: 'tick' };
  const sfx = (fn, ...a) => { if (fn === 'ui') a[0] = UI[a[0]] || a[0]; try { audio?.[fn]?.(...a); } catch (err) { console.warn(err); } };
  const source = replay || match, setup = { a: source.a, b: source.b, seed: source.seed ?? 1, stage: source.stage ?? 0, ...(source.mods ? { mods: source.mods } : {}) }, kinds = [setup.a, setup.b], mirror = setup.a === setup.b;

  let live = S.createMatch(setup), prev = live, dead = false, ended = false;
  const log = [], snaps = [], hist = [{ count: {}, last: null }, { count: {}, last: null }], kept = [null, null]; // kept: how each side takes the present combo, asked once: {act, rup}
  const humans = replay ? [] : [0, 1].filter((i) => players[i].type === 'human'), hotseat = humans.length === 2;
  const me0 = humans.length === 1 ? humans[0] : 0, vsAI = humans.length === 1 && players[1 - me0].type === 'ai';
  const base = kinds.map((k, i) => players[i].title || S.FIGHTERS[k].name); // a character may have a name of their own
  const names = base.map((n, i) => (base[0] === base[1] ? (humans.length === 1 && i !== me0 ? `the other ${n}` : players[i].name && players[i].name !== n ? players[i].name : `${n} ${i ? 'two' : 'one'}`) : n));
  const Cap = (t) => t.charAt(0).toUpperCase() + t.slice(1);
  const LEVEL = ['Gentle', 'Steady', 'Sharp', 'Ruthless'];
  const tags = [0, 1].map((i) => { const p = players[i]; if (replay) return p.name && p.name !== base[i] ? p.name : ''; if (p.type === 'ai') return p.name && p.name !== base[i] ? p.name : `Computer${p.level !== undefined ? ', ' + (LEVEL[p.level] || '').toLowerCase() : ''}`; if (p.name && p.name !== base[i]) return p.name; return humans.length === 1 && i === me0 ? 'You' : p.type === 'remote' ? 'Online' : `Player ${i + 1}`; });

  // ───────────────────────── page ─────────────────────────
  const el = h('div', { class: 'mv', 'data-dock': 'play' }), slot = h('div', { class: 'mv-slot' }), stage = h('div', { class: 'mv-stage' }, slot); // the fight fills the window; everything else lies on top of it
  let canvas = (cfg.renderer && cfg.renderer.canvas) || options.canvas || null, home = null;
  if (typeof cfg.renderer === 'function') canvas = h('canvas');
  else if (!canvas) canvas = document.getElementById('stage');
  // the canvas belongs to the whole app: borrow it, and put it back exactly as it was
  if (canvas && canvas.parentNode) home = { parent: canvas.parentNode, next: canvas.nextSibling, css: canvas.style.cssText, cls: canvas.className };
  if (canvas) { canvas.style.cssText = ''; canvas.className = 'mv-canvas'; slot.append(canvas); }
  const R = typeof cfg.renderer === 'function' ? cfg.renderer(canvas) : cfg.renderer;

  const quick = !!live.mods?.q, few = quick && !live.mods.all, auto = () => (options.aim ?? prefs.aim) === 'auto'; // few: eight moves and no more. auto: moves aim themselves
  const detail = () => (options.detail ?? prefs.detail) && !(quick && !prefs.detail); // detail: every setting, the timeline, Feint and Sway
  const hud = createHud(base, tags, { quick, few, all: () => !!prefs.numbers }), turnBig = h('strong'), turnSub = h('span'), turnLast = h('p', { class: 'mv-last' }), advice = h('p', { class: 'mv-coach', hidden: true });
  const turnBox = h('div', { class: 'mv-turnbox' }, turnBig, turnSub), turn = h('div', { class: 'mv-turn', 'aria-live': 'polite' }, turnBox, advice, turnLast);
  const inks = [0, 1].map((i) => theme(kinds[i], mirror && i === 1)); inks.forEach((t, i) => applyTheme(el, t, side(i)));
  const handles = createHandles(stage, R, inks, { hint: () => !prefs.seen.drag && !options.teach, used: () => { prefs.seen = { ...prefs.seen, drag: 1 }; savePrefs(); } });
  const tl = createTimeline({
    onScrub: (t) => { if (plan) { plan.run = false; plan.frame = clamp(t, 0, plan.fc.frames.length - 1); tl.playing(false); } },
    onGuess: () => { if (plan) editSide(1 - plan.edit); }, onPlay: () => toggleRun(),
    onNotch: (t) => { if (!plan) return; const q = timingParam(); if (q) setParam(q.id, clamp(t, q.min, q.max), q); },
  });
  const cb = { group: (g) => setGroup(g), pick: (id) => pick(id), quick: (q) => { sfx('ui', 'pick'); setAct(plan.edit, clone(q.act)); renderDock(); }, param: (id, v, q) => setParam(id, v, q), commit: () => commit(), feint: () => toggleFeint(), adjust: () => toggleDetail(), aim: () => aimForMe(), swayOpen: () => dock.toggleSway(), sway: (x, y) => setSway(x, y), about: (k, text) => hud.need(k, text) };
  const dock = createDock(R, cb, (id) => keyName(id));
  const speedBtn = h('button', { type: 'button', class: 'mv-tool mv-speed', 'data-tip': 'Playback speed. Cinematic slows down for every blow. Keys: comma and full stop. Hold Space, or press and hold the fight, to hurry a turn along.', onclick: () => { setSpeed(SPEEDS[(SPEEDS.indexOf(prefs.speed) + 1) % SPEEDS.length]); } });
  const undoBtn = h('button', { type: 'button', class: 'mv-tool', 'data-tip': 'Take back the last turn (Z)', 'aria-label': 'Take back the last turn', onclick: () => undo() }, icon('back', 2));
  const menuBtn = h('button', { type: 'button', class: 'mv-tool', 'aria-label': 'Menu', onclick: () => openMenu() }, icon('menu', 2), h('span', { text: 'Menu' }));
  const tools = h('div', { class: 'mv-tools' }, (vsAI || options.open) && options.undo !== false ? undoBtn : null, speedBtn, menuBtn);
  const curtain = h('div', { class: 'mv-curtain', hidden: true, role: 'dialog', 'aria-modal': 'true' }), banner = h('div', { class: 'mv-banner', hidden: true });
  const plates = [0, 1].map((i) => h('div', { class: 'mv-plate', hidden: true, 'data-side': side(i) }, h('span'), h('strong')));
  const deck = h('div', { class: 'mv-deck' }, tl.el, dock.el); // one panel over the bottom of the picture; it leaves while time runs
  stage.append(turn, tools);
  el.append(stage, hud.el, h('div', { class: 'mv-plates', 'aria-hidden': 'true' }, plates), deck, curtain, banner); root.append(el);
  const tips = tooltips(el), drama = createDrama(el, R || {}, { side, sfx, calm }), ledger = createLedger(), rounds = options.rounds || null; cls(el, 'quick', few); cls(el, 'hand', !auto()); if (options.teach) el.dataset.teach = 'hit'; if (rounds) hud.rounds(rounds.won || [0, 0], rounds.need);

  let cell = 2, hudH = 0, deckH = 0, away = 1, framed = ''; // cell: screen pixels per cell of the instruments drawn on the stage; away: 0 deck in place, 1 gone
  const layout = () => {
    const u = (parseFloat(getComputedStyle(document.documentElement).fontSize) || 16) / 16, w = el.clientWidth / u, hh = el.clientHeight / u; // the text size setting counts as a smaller window
    cls(el, 'slim', w < 600); cls(el, 'narrow', w >= 600 && w < 960); cls(el, 'low', hh < 480 && w >= 600); cls(el, 'big', w >= 1180 && hh >= 680); cell = w >= 980 && hh >= 700 ? 3 : 2;
    hudH = hud.el.offsetHeight; deckH = deck.offsetHeight; el.style.setProperty('--hud', hudH + 'px'); el.style.setProperty('--deck', deckH + 'px'); el.style.setProperty('--full', el.clientHeight + 'px');
  };
  const ro = new ResizeObserver(layout), rw = new ResizeObserver(() => R.resize?.()); layout(); ro.observe(el); ro.observe(hud.el); ro.observe(deck); rw.observe(slot);
  /** slide the deck out while time runs and back when there is something to choose, and tell the camera what is left to see */
  function slide(dt) {
    const want = el.dataset.dock === 'play' ? 1 : 0; if (away !== want) away = calm() ? want : clamp(away + Math.sign(want - away) * (dt / 170), 0, 1);
    const off = away === 1 ? deckH : Math.round((deckH * away) / 6) * 6, bottom = Math.max(deckH - off, banner.hidden ? 0 : banner.offsetHeight), top = hudH + (want ? 0 : advice.hidden ? 34 : 61), key = [off, bottom, top, deckH].join();
    if (key === framed) return; framed = key; deck.style.transform = off ? `translateY(${off}px)` : ''; deck.inert = !!want; const q = { top, bottom, left: 0, right: 0 };
    if (R.setInsets) R.setInsets(q); else if (R.camera && R.camera.insets) Object.assign(R.camera.insets, q);
  }

  // The six keys the shell lets people rebind; everything else is fixed. A rebound key wins over a fixed one.
  const KEYS = { commit: 'Enter', clear: 'Escape', swap: 'Tab', feint: 'f', restart: 'v', help: 'h' }, bound = () => options.keys || shell.keys || {};
  const keyOf = (id) => bound()[id] || KEYS[id], is = (id, k) => keyOf(id).toLowerCase() === k.toLowerCase();
  /** the letters of the five groups; one that the player has bound to something else moves to a spare letter */
  const groupKeys = () => { const taken = new Set(Object.keys(KEYS).map((id) => keyOf(id).toUpperCase())); return GROUPS.map(([, , k]) => { const u = taken.has(k) ? [...'GBXCNYD'].find((c) => !taken.has(c)) || k : k; taken.add(u); return u; }); };
  const keyName = (id) => { const k = keyOf(id); return { ' ': 'Space', Escape: 'Esc', ArrowLeft: 'Left', ArrowRight: 'Right', ArrowUp: 'Up', ArrowDown: 'Down' }[k] || (k.length === 1 ? k.toUpperCase() : k); };
  const film = () => prefs.speed === 'film', pace = () => (film() ? 0.6 : prefs.speed), speedName = (v) => (v === 'film' ? 'Cinematic' : v + 'x');
  const setSpeed = (v) => { prefs.speed = SPEEDS.includes(v) ? v : 'film'; savePrefs(); say(speedBtn, speedName(prefs.speed)); speedBtn.setAttribute('aria-label', `Playback speed: ${speedName(prefs.speed)}`); sfx('speed', pace()); };
  setSpeed(replay && !options.speed ? 1 : SPEEDS.includes(options.speed) ? options.speed : prefs.speed);
  /** a choice made here wins until the settings screen says something newer */
  const setOpt = (k, v) => { prefs[k] = v; if (k === 'aim') { delete options.aim; cls(el, 'hand', !auto()); if (plan) plan.aimed = ''; } if (k in shell) shell[k] = v; savePrefs(); setExact(prefs.numbers); if (plan) { if (k === 'hints') { plan.hints = []; plan.job = v && canHint(plan.me) ? suggest(live, plan.me, plan.G) : null; plan.moved = false; } renderDock(); } };
  const menu = createMenu(el, { prefs, savePrefs, setOpt, speeds: SPEEDS, speedName, setSpeed: (v) => setSpeed(v), canUndo: () => canUndo(), undo: () => undo(), forfeit: () => forfeit(), series: !!(rounds || options.open || options.teach), online: players.some((p) => p.type === 'remote'), replay: !!replay, leave: () => finish(-1, 'left'), onClose: () => { paused = false; }, sfx, keyName, groupKeys });
  let paused = false; const openMenu = (page) => { tips.hide(); paused = true; menu.open(page); };

  // ───────────────────────── one frame ─────────────────────────
  let plan = null, play = null, raf = 0, last = performance.now(), clockT = 0, outro = null;
  function frame(now) {
    if (dead) return; raf = requestAnimationFrame(frame);
    const dt = Math.min(60, now - last); last = now; if (document.hidden) return;
    try {
      slide(dt);
      if (outro) stepOutro(dt); else if (play) stepPlay(dt); else if (plan) stepPlan(dt); else draw(live, live, 1, {});
      hud.update(live, dt, !play && !outro);
    } catch (err) { console.error(err); }
  }
  const draw = (s, p, a, o) => { R.draw(s, p, a, { t: clockT, shake: calm() ? 0 : 1, ...o }); };
  const runEvents = (s) => { for (const e of s.ev) sfx('event', e, s); };

  const rateAt = (p) => p.film.rates[Math.min(p.k, p.film.rates.length - 1)] || 0.6;
  const paceOf = (p, r) => (film() ? (p.fast ? Math.max(2.4, r * 4) : r) : prefs.speed * (p.fast ? 4 : 1));
  /** seconds until a move that begins now is n ticks old: sounds that build up use it to peak exactly when the blow comes */
  const due = (p, n) => Math.max(0, p.lead) / 1000 + until(p.film.rates, p.film.still, p.k, n, (r) => paceOf(p, r));
  const rush = (on) => { if (!play || !!play.fast === on) return; const was = due(play, 12); play.fast = on; sfx('bend', due(play, 12) / was); };
  function stepPlay(dt) {
    if (play.lead > 0) { play.lead -= dt * (play.fast ? 5 : 1); if (play.lead <= 0) { drama.clearReveal(); play.wake?.(); play.wake = null; } }
    else if (!paused) {
      const rate = paceOf(play, rateAt(play));
      play.acc += (dt / 1000) * 60 * rate;
      while (play.acc >= 1 && !play.done) { play.acc -= 1; tick(); }
      clockT += dt / 1000 * rate;
    }
    const look = film() && !calm() && !play.fast ? lookAt(play.film, play.k) : null;
    draw(live, prev, play.done || play.lead > 0 ? 1 : clamp(play.acc, 0, 1), { playing: 1, ...(look ? { focus: look } : {}) });
    if (play.done) { const p = play; play = null; tellTurn('end', p.used, p.events); p.resolve(); }
  }
  function tick() {
    const frozen = live.stop > 0; if (film() && play.k % 4 === 0) sfx('speed', play.fast ? 2.4 : soon(play.film, play.k)); play.k++; prev = S.clone(live); S.step(live);
    R.step?.(live); runEvents(live);
    for (const e of live.ev) { play.trace.add(e, prev, live); play.events.push(e); proud(e); }
    if (!frozen) play.n++;
    if (S.isOpen(live) || live.over) play.done = true;
  }
  /** the word for the moment that decided it. In a replay nobody guessed anything, so there it stays quiet */
  function proud(e) {
    if (lesson && !options.stamps) return; const w = ledger.hear(e, live); if (!w || replay) return;
    if (drama.stamp(w.text, w.i, { sub: w.sub, weight: w.weight, sound: w.sound }) && w.read) R.moment?.('called', { i: w.i });
  }
  /** time runs: commit both choices and play until the next open turn */
  function playTurn(acts) {
    const before = S.clone(live), used = S.commit(live, acts), both = !replay && options.reveal !== false && [0, 1].every((i) => used[i].m !== 'keep' && S.moveDef(before.f[i], used[i].m).cat !== 'sys' && /free|feint/.test(S.modeOf(before, before.f[i]))) && !(used[0].m === 'wait' && used[1].m === 'wait'), plot = planPace(live, both ? TOLD : CINE); prev = S.clone(live); sfx('speed', film() ? soon(plot, 0) : prefs.speed);
    remember(before, used); log.push(used); const trace = createTrace(before, used); trace.before = before; for (const e of live.ev) trace.add(e, before, live);
    for (const i of [0, 1]) if (used[i].m !== 'keep' && S.moveDef(live.f[i], used[i].m).cat !== 'sys') { hist[i].last = used[i].m; hist[i].count[used[i].m] = (hist[i].count[used[i].m] || 0) + 1; }
    cls(turn, 'gone', true); handles.clear(); hud.preview(live, null); for (const k of [0, 1]) { hud.lock(k, ''); hud.need(k, ''); hud.look(k, ''); }
    plates.forEach((p, i) => { say(p.firstChild, Cap(whoLabel(i))); say(p.lastChild, usedName(used[i], i) + (used[i].fe ? ' (feint)' : '')); p.hidden = false; }); el.dataset.dock = 'play';
    const next = { acc: 0, n: 0, k: 0, lead: away < 1 && !calm() ? (film() ? 350 : 150) : 0, /* the deck leaves first */ film: plot, trace, used, events: null, done: false, resolve: null };
    sfx('ahead', (n) => due(play || next, n)); sfx('hush', false); tellTurn('start', used, []); const events = (next.events = live.ev.slice());
    ledger.begin(used, replay ? [null, null] : expect.splice(0, 2, null, null), live); for (const e of events) ledger.hear(e, live);
    if (both) { const rel = relation(before, live, used), ms = calm() ? 650 : film() ? (rel.text ? 1000 : 720) : rel.text ? 620 : 460; next.lead = ms; drama.reveal(live, used, rel, ms); }
    if (events.length) { if (next.lead > 400) next.wake = () => { R.step?.(live); runEvents(live); }; else { R.step?.(live); runEvents(live); } } // commit() announces moves and supers itself, and the first step wipes that list
    return new Promise((resolve) => { next.resolve = resolve; play = next; lastTrace = trace; });
  }
  let lastTrace = null; const expect = [null, null]; // expect[i]: what i thought the other one would do this turn
  const tellTurn = (phase, used, events) => { if (cfg.onTurn) { try { cfg.onTurn({ state: live, used, events, phase }); } catch (err) { console.error('onTurn', err); } } };
  const whoLabel = (i) => (humans.length === 1 ? (i === me0 ? 'you' : names[i]) : names[i]);
  const usedName = (a, i) => { const f = live.f[i]; if (a.m !== 'keep') return moveName(live, i, a.m); return f.st === 'hit' ? (a.dx || a.dy ? 'Sways' : 'Takes it') : f.st === 'block' ? 'Holds the guard' : f.st === 'down' ? 'Getting up' : f.m ? 'Still in ' + moveName(live, i, f.m) : 'Carries on'; };

  // ───────────────────────── planning ─────────────────────────
  const clone = S.clone, modeOf = (i) => S.modeOf(live, live.f[i]);
  const faceOf = (i, m) => { const f = live.f[i], o = live.f[1 - i]; return m && !m.keepFace && Math.abs(o.x - f.x) > 2 ? S.sign(o.x - f.x) : f.face; };
  /** only ask when the answer can matter */
  function wantsChoice(i) {
    const f = live.f[i], m = modeOf(i), rup = !S.why(live, i, 'rupture');
    if (m === 'free' || m === 'feint') return true; if (quick) return false; // a quick duel asks nothing while you are being hit
    if (m === 'late') return prefs.askLate !== false;
    if (m === 'stun') return (f.st === 'hit' || (f.st === 'block' && rup)) && (lesson || !kept[i] || (rup && !kept[i].rup)); // once a combo, and again when there is a way out
    return false;
  }
  /** the answer given earlier in this combo, as far as it is still possible */
  const again = (i) => { const k = kept[i]; return !k || modeOf(i) !== 'stun' ? null : S.why(live, i, k.act.m) ? { ...k.act, m: 'keep', p: {} } : k.act; };
  const lesson = !!(cfg.setup && cfg.think); // a lesson brings its own words and its own opponent: no ideas and no tips from us
  const canHint = (i) => !!prefs.hints && !lesson && options.hints !== false && /free|feint/.test(modeOf(i));
  const mkAct = (i, id, p) => ({ m: id, p: p || { ...S.defaults(live, i, id), ...(plan && plan.me === i && plan.T?.acts?.[id]) }, dx: 0, dy: 0, fe: 0 });
  function ask(i, shown = null, T = null) { // shown: the other side's choice when it lies open on the table. T: a turn with words of its own
    if (T) shown = T.foe || shown;
    return new Promise((resolve) => {
      const o = 1 - i, mode = modeOf(i), first = T ? T.lead.find((q) => !S.why(live, i, q)) || (T.only ? T.only[0] : 'guard') : mode === 'feint' || mode === 'stun' || mode === 'late' ? 'keep' : (() => { const l = hist[i].last; const g = guesses(live, i, {}); return l && !S.why(live, i, l) && live.f[o].st === 'hit' ? l : g[0] ? g[0].act.m : 'wait'; })();
      const G = shown ? [{ act: clone(shown), why: 'their choice' }] : T?.guess ? T.guess.map((act, k) => ({ act: clone(act), why: k ? 'also possible' : 'what most people would do' })) : guessList(o), acts = []; acts[i] = mkAct(i, first, T?.acts?.[first]); acts[o] = clone(G[0].act);
      const cat = (k, a) => { const c = S.moveDef(live.f[k], a.m).cat; return GROUPS.some((g) => g[0] === c) ? c : 'strike'; };
      plan = { T, me: i, edit: i, shown: !!shown, tune: null, aimed: '', acts, mem: [{}, {}], G, group: [], touched: {}, own: {}, run: true, frame: 0, hold: 260, dirty: true, told: live.turn < 1 ? 7000 : 3000, resolve, matchP: null, fc: null, hints: [], job: canHint(i) ? suggest(live, i, G) : null, moved: false, habit: modeOf(i) !== 'free' || first === hist[i].last };
      plan.group[i] = cat(i, acts[i]); plan.group[o] = cat(o, acts[o]);
      plan.home = plan.group[i]; const [big, sub, order] = headline(live, i, names.map((n, k) => (k === i ? n : Cap(n)))); say(turnBig, options.open ? `${Cap(names[i])} chooses` : big); say(turnSub, options.open ? (shown ? `In the open: ${names[o]} is about to use ${moveName(live, o, shown.m)}.` : 'In the open. The other one answers it.') : sub); cls(turnBox, 'lead', order || options.open);
      if (T) { say(turnBig, T.title); say(turnSub, T.line); cls(turnBox, 'lead', false); hang(T.sign, 1 - i); el.dataset.teach = T.stage || 'on'; }
      let told = ''; try { told = lastTrace ? tell(lastTrace, live, i, names.map(Cap)) : ''; } catch (err) { console.error('caption', err); } /* a caption must never stop a match */
      say(turnLast, told || ''); turnLast.hidden = !turnLast.textContent || !detail() && quick;
      cls(turn, 'gone', false); sfx('hush', true); tl.tint(side(i), side(o));
      advise(1); renderDock(); el.dataset.dock = 'plan'; tl.playing(true); undoBtn.disabled = !canUndo();
    });
  }
  // ── one line of advice a turn. It never waits for an answer and leaves with the turn message ──
  let counted = false; const novice = () => !lesson && options.tips !== false && prefs.fights <= 2;
  function advise(fresh) {
    if (fresh) { advice.hidden = true; if (!counted && !lesson) { counted = true; prefs.fights = (prefs.fights || 0) + 1; savePrefs(); } } else if (!advice.hidden) return;
    const i = plan.me, f = live.f[i], o = live.f[1 - i]; let text = '', id = '', gauge = '';
    if (modeOf(i) === 'free' && (f.st === 'hit' || f.st === 'block')) text = 'Your next move only comes out if nothing hits you first.'; // not a tip: true every time
    else {
      const w = [f, o].map((q) => { const x = S.waitOf(q); return Number.isFinite(x) ? x : S.freeIn(q); }), l = log.length ? log[log.length - 1][1 - i] : null;
      const c = lesson ? null : coach({ s: live, f, o, gap: Math.abs(f.x - o.x), lead: w[1] - w[0], them: Cap(names[1 - i]), last: l && l.m !== 'keep' ? S.moveDef(o, l.m) : null, move: S.moveDef(f, plan.acts[i].m), hand: !auto() }, prefs.seen, novice());
      if (c) { ({ text, id, gauge = '' } = c); prefs.seen = { ...prefs.seen, [id]: 1 }; savePrefs(); }
    }
    advice.hidden = !text; if (text && !detail()) turnLast.hidden = true; if (text) { say(advice, text); advice.dataset.side = side(i); advice.dataset.id = id; } hud.look(i, gauge);
  }
  const themSide = () => 1 - plan.me;
  function renderDock() {
    const e = plan.edit, mine = e === plan.me, f = live.f[e], mode = modeOf(e), act = plan.acts[e], nm = Cap(names[e]);
    el.dataset.edit = side(e); dock.el.dataset.side = side(e);
    const why = (id) => { const w = S.why(live, e, id); return quick && /Spirit$/.test(w || '') ? (few ? 'Fills as you fight' : /200/.test(w) ? 'Needs two full bars' : 'Needs one full bar') : w; }, m = S.moveDef(f, act.m); // a quick duel calls it the super and nothing else
    const p = { state: live, side: e, mine, act, face: faceOf(e, m), why, title: mine ? '' : `${nm}'s move?`, group: plan.group[e], keep: mode === 'feint', detail: detail(), hand: !auto(), few, canAim: mine && mode === 'free' && !auto() && canAim(m), flat: (mine && plan.T?.only) || (few ? S.QUICK[f.kind] : null), lead: mine ? plan.T?.lead || options.lead?.(live, e) : null, canAdjust: m.params.length > (auto() ? (keyParam(m) ? 1 : 0) : few && isGuard(m) ? 0 : handParams(m).length), quick: plan.G, hints: mine && plan.group[e] === plan.home ? plan.hints : [], extra: mode === 'free' ? ['rupture', 'brace'].filter((id) => !why(id)) : [], free: mode === 'free', keys: groupKeys(), canFeint: mode === 'free' && S.canFeint(m) && f.breath > (m.cost?.breath || 0), noteFor, away: S.sign(f.x - live.f[1 - e].x) };
    if (mode === 'free' || mode === 'feint') dock.plan(p);
    else {
      const list = [], cur = f.m ? moveName(live, e, f.m) : '';
      if (mode === 'late') list.push({ id: 'keep', title: 'Keep going', desc: `Finish recovering from ${cur}${isExact() ? `: ${Math.round(S.freeIn(f))} ticks left` : ''}.` }, { id: 'exhale', title: 'Exhale', desc: `Spend one Breath to be free ${isExact() ? 'in 4 ticks' : 'in a moment'}.` });
      else if (mode === 'stun' && f.st === 'hit') list.push({ id: 'keep', title: 'Sway', desc: 'Choose where the next hit sends you. Grows stronger as the combo goes on.', pad: 1 }, { id: 'brace', title: 'Brace', desc: 'Take 35% less from the next hit, but stay stunned a little longer.', off: why('brace') }, { id: 'rupture', title: 'Rupture', desc: 'Burst free now. Empties the Rupture bar.', off: why('rupture') });
      else if (mode === 'stun' && f.st === 'block') list.push({ id: 'keep', title: 'Hold the guard', desc: 'Ride out the push and act when it ends.' }, { id: 'rupture', title: 'Rupture', desc: 'Burst free now. Empties the Rupture bar.', off: why('rupture') });
      else list.push({ id: 'keep', title: f.st === 'down' ? 'Getting up' : 'Carries on', desc: cur ? `Still busy with ${cur}.` : 'Nothing to choose this turn.' });
      dock.big({ ...p, list, kept: mine && mode === 'stun' ? 'You are asked once per combo.' : '', goText: mine ? 'Commit' : 'Use this guess' });
    }
    cls(el, 'plain', !detail()); showHandles(); changed(); rowHeads();
  }
  function rowHeads() {
    const o = themSide(), can = modeOf(o) === 'free' || modeOf(o) === 'feint' || plan.G.length > 1;
    const what = (i) => { const a = plan.acts[i]; return a.m === 'keep' ? usedName(a, i) : moveName(live, i, a.m) + (a.fe ? ' (feint)' : ''); };
    tl.guess({ who: plan.acts[o].m === 'keep' ? `${Cap(names[o])}:` : plan.shown ? `${Cap(names[o])} uses` : `If ${names[o]} uses`, what: what(o), act: plan.edit === o ? 'back' : can && !plan.shown ? 'swap' : '', on: plan.edit === o, theme: side(o), disabled: !can && plan.edit !== o });
  }
  // ── a sign over the other one's head: what they are about to do, or that nobody knows ──
  const sign = h('div', { class: 'mv-sign', hidden: true, 'aria-hidden': 'true' }); el.append(sign);
  function hang(t, i) { sign.hidden = !t; if (!t) return; sign.dataset.side = side(i); sign.dataset.kind = t.kind || ''; sign.dataset.i = i; sign.replaceChildren(...[t.kind && { strike: 'fist', throw: 'hand', guard: 'ward' }[t.kind] ? icon({ strike: 'fist', throw: 'hand', guard: 'ward' }[t.kind], 3) : null, h('b', { text: t.text })].filter(Boolean)); sign.classList.remove('go'); void sign.offsetWidth; sign.classList.add('go'); placeSign(); }
  function placeSign() { if (sign.hidden || !R.worldToScreen) return; const f = live.f[+sign.dataset.i], q = R.worldToScreen(f.x, f.y - 112), r = R.canvas?.getBoundingClientRect?.(), o = el.getBoundingClientRect(); if (!q) return; const tb = turnBox.getBoundingClientRect(), low = tb.bottom - o.top + sign.offsetHeight + 3, w = sign.offsetWidth / 2, k = r && R.canvas.width && q.px === undefined ? 1 : 1; sign.style.transform = `translate(-50%, -100%) translate(${Math.round(Math.max(w + 6, Math.min(o.width - w - 6, q.x * k + (r ? r.left - o.left : 0))))}px, ${Math.round(Math.max(low, q.y * k + (r ? r.top - o.top : 0)))}px)`; }
  let cur0 = null;
  function showHandles() {
    const e = plan.edit, f = live.f[e], m = S.moveDef(f, plan.acts[e].m), mode = modeOf(e);
    if (mode !== 'free' && mode !== 'feint') { handles.show(null); return; }
    const base = { f, o: live.f[1 - e], face: faceOf(e, m), side: side(e), get: (id) => plan.acts[e].p[id] ?? 0, set: (id, v) => setParam(id, v, m.params.find((q) => q.id === id || q.id + 'r' === id)) };
    if (!auto() || detail()) { handles.show({ ...base, move: m, up: highOf(m) }); return; } // everything that has a place or a direction can be pulled where it should go
    const one = keyParam(m), shown = { ...m, params: one ? [one] : [] }; if (cur0 && cur0.id === m.id) shown.params = cur0.params; cur0 = shown;
    handles.show({ ...base, move: shown, up: null });
  }
  function toggleDetail() { if (!plan) return; prefs.detail = !prefs.detail; delete options.detail; savePrefs(); cls(el, 'plain', !detail()); sfx('ui', 'tab'); dock.toggleSway(false); renderDock(); layout(); }
  const changed = () => { plan.dirty = true; if (!plan.run) { plan.run = true; plan.frame = 0; tl.playing(true); } };
  function setAct(i, act) {
    const old = plan.acts[i]; plan.mem[i][old.m] = old.p; act.dx = act.dx || old.dx; act.dy = act.dy || old.dy; plan.acts[i] = act;
    const c = S.moveDef(live.f[i], act.m).cat; if (GROUPS.some((g) => g[0] === c)) plan.group[i] = c;
  }
  function pick(id) {
    if (!plan) return; const e = plan.edit; if (S.why(live, e, id)) { dock.peek?.(id); dock.refuse?.(id); sfx('ui', 'no'); return; }
    if (plan.acts[e].m === id) return; sfx('ui', 'pick'); plan.moved = true;
    setAct(e, mkAct(e, id, plan.mem[e][id])); plan.frame = 0; renderDock(); dock.reveal(1); if (e === plan.me && novice() && live.turn > 2) advise(0);
  }
  function setGroup(g) { if (!plan || plan.group[plan.edit] === g) return; plan.moved = true; plan.group[plan.edit] = g; sfx('ui', 'tab'); renderDock(); }
  function setParam(id, v, q) {
    if (!plan) return; const a = plan.acts[plan.edit]; if (a.p[id] === v) return; a.p[id] = v;
    if (plan.edit === plan.me && q && (isGuard(S.moveDef(live.f[plan.me], a.m)) || keyParam(S.moveDef(live.f[plan.me], a.m))?.id !== q.id)) plan.touched[a.m] = true; // the player has taken over from the automatic aim
    changed(); dock.sync();
  }
  function setSway(x, y) { const a = plan.acts[plan.edit]; a.dx = x; a.dy = y; changed(); dock.sync(); }
  function toggleFeint() {
    if (!plan || plan.edit !== plan.me) return; const a = plan.acts[plan.me], f = live.f[plan.me], m = S.moveDef(f, a.m);
    if (modeOf(plan.me) !== 'free' || !S.canFeint(m) || f.breath <= (m.cost?.breath || 0)) return;
    a.fe = a.fe ? 0 : 1; sfx('ui', 'pick'); changed(); dock.sync(); rowHeads();
  }
  function editSide(i) {
    if (!plan || plan.edit === i) return; const o = themSide(); if (i === o && plan.G.length < 2 && modeOf(o) !== 'free') return;
    dock.toggleSway(false); plan.edit = i; sfx('ui', 'tab'); renderDock();
  }
  const toggleRun = () => { if (!plan) return; plan.run = !plan.run; if (plan.run && plan.fc && plan.frame >= plan.fc.open) plan.frame = 0; tl.playing(plan.run); };
  const timingParam = () => { const m = S.moveDef(live.f[plan.edit], plan.acts[plan.edit].m); return m.params.find((q) => q.type === 'slider' && q.timing); };
  function noteFor(q) {
    if (!plan || plan.edit !== plan.me || !q.timing || !isGuard(S.moveDef(live.f[plan.me], plan.acts[plan.me].m))) return null;
    const a = plan.acts[plan.me], g = plan.matchP, m = plan.fc && plan.fc.marks.find((k) => k.i === plan.me && /hit|block|crush/.test(k.e));
    if (!g) return { text: m ? `Their blow lands ${isExact() ? `at tick ${m.t}, ` : ''}after the guard ends.` : 'Their move never reaches you.' };
    if (a.p[q.id] === g[q.id]) return { icon: 'eye', text: 'Timed to your guess' };
    return { text: isExact() ? `Their blow lands at tick ${g[q.id]}.` : `Their blow lands ${g[q.id] < a.p[q.id] ? 'earlier' : 'later'}.`, fixText: 'Match it', fix: () => { delete plan.touched[a.m]; Object.assign(a.p, g); changed(); dock.sync(); } };
  }
  function recompute() {
    plan.dirty = false; const i = plan.me, a = plan.acts[i], m = S.moveDef(live.f[i], a.m);
    // with automatic aim: aim at what we expect of them, again whenever either choice changes
    const want = JSON.stringify([a.m, keyParam(m) ? a.p[keyParam(m).id] : 0, plan.acts[1 - i].m, plan.acts[1 - i].p]); if (plan.aimed !== want) { plan.aimed = want; plan.asked = false; plan.tune = !auto() || plan.touched[a.m] || S.modeOf(live, live.f[i]) !== 'free' ? null : tune(live, i, clone(a), clone(plan.acts[1 - i])); }
    plan.matchP = null; if (isGuard(m) && S.modeOf(live, live.f[i]) === 'free') { const g = matchGuard(live, i, a, plan.acts[1 - i]); plan.matchP = g; if (g && !plan.touched[a.m]) Object.assign(a.p, g); }
    const fc = plan.fc = forecast(live, plan.acts), o = 1 - i, off = shell.forecast === false, fog = off || fc.veiled[o];
    tl.render(fc, [i, o], { hidden: fog }); tl.say(off ? { text: 'The forecast is switched off in the settings.', tone: 'fog' } : verdict(fc, live, i, names)); hud.preview(live, fog ? null : fc.lost); handles.paths(off ? null : fc, fog ? o : -1);
    const q = timingParam(); tl.notch(q || null, q ? plan.acts[plan.edit].p[q.id] : 0, plan.edit === i ? 0 : 1, q ? q.name : ''); dock.sync();
  }
  /** a few milliseconds of looking for suggestions; they join the row only if nothing has been touched yet */
  function think() {
    const t0 = performance.now(); let q; do q = plan.job.next(); while (!q.done && performance.now() - t0 < 3); if (!q.done) return;
    plan.job = null; if (plan.moved || !q.value.length || plan.edit !== plan.me) return; plan.hints = q.value;
    if (!plan.habit) { setAct(plan.me, mkAct(plan.me, q.value.find((k) => !/^(rupture|brace)$/.test(k.id))?.id || plan.acts[plan.me].m)); plan.home = plan.group[plan.me]; plan.frame = 0; plan.dirty = true; } // start from the first idea, unless a combo is being repeated
    renderDock();
  }
  /** by hand the player aims; this is the button for when they would rather not, for this one move */
  function aimForMe() {
    if (!plan || plan.edit !== plan.me || modeOf(plan.me) !== 'free') return; const i = plan.me, a = plan.acts[i]; if (!canAim(S.moveDef(live.f[i], a.m))) return;
    if (plan.dirty) recompute(); sfx('ui', 'pick'); plan.asked = true; plan.tune = tune(live, i, clone(a), clone(plan.acts[1 - i]));
  }
  /** a few milliseconds of working out the settings nobody wants to think about */
  function aimIt() {
    const t0 = performance.now(); let q; do q = plan.tune.next(); while (!q.done && performance.now() - t0 < 4); if (!q.done) return; plan.tune = null; const a = plan.acts[plan.me], asked = plan.asked; plan.asked = false;
    if (!q.value || (plan.touched[a.m] && !asked)) return; let moved = false; if (asked) plan.touched[a.m] = true; for (const k in q.value) if (a.p[k] !== q.value[k]) { a.p[k] = q.value[k]; moved = true; } if (moved) { plan.dirty = true; dock.sync(); } if (asked) dock.aimed(moved);
  }
  function stepPlan(dt) {
    if (plan.dirty) recompute(); else if (plan.tune) aimIt(); else if (plan.job) think(); if (plan.told > 0 && !paused && (plan.told -= dt) <= 0) turnLast.hidden = true; // said long enough
    const L = players.find((p) => p.type === 'remote')?.link, end0 = L && L.deadline ? L.deadline() : 0;
    if (end0) { const left = Math.ceil((end0 - Date.now()) / 1000); if (plan.left !== left) { plan.left = left; hud.lock(plan.me, left > 0 ? `${left} s to choose` : 'Time is up'); } if (left <= 0) { plan.edit = plan.me; commit(); return; } }
    if (!plan) return; if (!sign.hidden) placeSign(); const fc = plan.fc, end = fc.open; let k = plan.frame;
    if (plan.run && !paused) {
      if (plan.hold > 0) plan.hold -= dt;
      else { k += (dt / 1000) * 60 * Math.min(1, Math.max(0.4, pace())); if (k >= end) { if (plan.frame >= end) { k = 0; plan.hold = 260; } else { k = end; plan.hold = 700; } } plan.frame = k; }
    }
    const g = fc.frames[clamp(Math.floor(k), 0, fc.frames.length - 1)], fog = fc.veiled[themSide()], ghosts = [];
    if (shell.forecast !== false) for (const i of [0, 1]) if (!(fog && i === themSide())) ghosts.push({ state: g, i, alpha: i === plan.me ? 0.62 : 0.5, tint: inks[i].accent });
    draw(live, live, 1, { ghosts, held: 1 }); tl.playhead(Math.min(k, 90)); handles.sync(cell);
  }
  function commit() {
    if (!plan) return; if (plan.edit !== plan.me) { sfx('ui', 'back'); plan.edit = plan.me; renderDock(); return; }
    if (S.why(live, plan.me, plan.acts[plan.me].m)) return;
    const p = plan, i = p.me; if (p.tune) { let q, n = 0; do q = p.tune.next(); while (!q.done && n++ < 40); if (q.done && q.value && (p.asked || !p.touched[p.acts[i].m])) Object.assign(p.acts[i].p, q.value); } // whoever is quick gets the same help
    expect[i] = /free|feint/.test(modeOf(1 - i)) && !p.shown ? p.acts[1 - i].m : null; dock.toggleSway(false); sfx('ui', 'commit'); kept[i] = modeOf(i) === 'stun' ? { act: clone(p.acts[i]), rup: !S.why(live, i, 'rupture') } : null;
    plan = null; handles.clear(); if (hotseat) { dock.message('Locked in', ''); tl.render(null); tl.guess({ who: '', what: '', act: '', theme: side(i), disabled: true }); tl.say({ text: '' }); hud.preview(live, null); } // nothing of a secret choice stays on the page
    p.resolve(S.sanitize(live, i, p.acts[i]));
  }

  // ───────────────────────── who decides ─────────────────────────
  // `brain` is the AI module. Its memory of each side only ever sees choices that are already face up, so the guess we
  // offer the player is a guess, never a leak.
  let brain = null, warm = false; const seen = [null, null];
  const loadBrain = async () => {
    if (brain) return brain; brain = await import('../../ai/index.js'); for (const i of [0, 1]) seen[i] = brain.newMemory ? brain.newMemory() : null;
    if (brain.warm) brain.warm([...new Set(kinds)]).then(() => { warm = true; }, (err) => console.warn('AI warm-up', err)); else warm = true;
    return brain;
  };
  async function aiAct(i) {
    if (modeOf(i) === 'busy' || (modeOf(i) === 'stun' && live.f[i].st === 'down')) return null;
    try {
      const think = options.think || cfg.think || (await loadBrain()).think;
      const own = options.teach && cfg.think && await cfg.think(clone(live), i); if (own) return own;
      return await (options.teach ? (await loadBrain()).think : think)(clone(live), i, { level: players[i].level ?? 1, style: players[i].style, budgetMs: players[i].budgetMs ?? options.aiBudget, memory: seen[1 - i] || undefined });
    } catch (err) { console.error('AI fell back to a simple guess', err); return guesses(live, i, {})[0].act; }
  }
  const remember = (before, used) => { if (brain && brain.observe) for (const i of [0, 1]) if (seen[i]) { try { brain.observe(seen[i], before, used, i); } catch (err) { console.warn(err); } } };
  /** the opening guess: the AI module's quick read of the player's habits when it is ready, a rule of thumb until then */
  function guessList(o) {
    const L = guesses(live, o, hist[o]); if (!warm || !brain || !brain.likelyMove || L.length < 2 || modeOf(o) !== 'free') return L;
    try { const a = brain.likelyMove(live, o, seen[o]); if (a && a.m && !S.why(live, o, a.m)) { const w = L.find((q) => q.act.m === a.m); return [{ act: a, why: w ? w.why : 'most likely from here' }, ...L.filter((q) => q !== w).map((q) => (q.why === 'most likely from here' ? { ...q, why: 'also likely' } : q))].slice(0, 5); } } catch (err) { console.warn(err); }
    return L;
  }
  function link(i) {
    const L = players[i].link; if (L.exchange) return async (t, a) => { const r = await L.exchange(t, a); return L.acts ? L.acts(t) : r; }; // the sealed pair is the truth
    if (!L.box) { L.box = []; L.wait = []; L.onAction((a) => { const w = L.wait.shift(); if (w) w(a); else L.box.push(a); }); }
    return (t, a) => { L.send(a); return L.box.length ? Promise.resolve(L.box.shift()) : new Promise((r) => L.wait.push(r)); };
  }
  /** the connection ended: say so, keep the fight, let the player leave when ready */
  function lost(err) {
    plan = null; handles.clear(); cls(turn, 'gone', true); el.dataset.dock = 'play';
    banner.dataset.side = 'both'; banner.replaceChildren(h('strong', { text: 'Connection ended' }), h('span', { text: `${err && err.message ? err.message : 'The connection was lost.'} The fight so far is kept.` }), h('button', { type: 'button', class: 'mv-go', onclick: () => finish(-1, 'disconnect') }, h('span', { text: 'Leave' }), h('kbd', { text: keyName('commit') }))); banner.hidden = false; bannerGo = () => finish(-1, 'disconnect');
  }
  let epoch = 0, seat = -1, bannerGo = null, forced = false;
  for (const p of players) p.link?.onForced?.(() => { if (!plan) return; const q = plan; plan = null; forced = true; dock.toggleSway(false); handles.clear(); q.resolve(FORCED); });
  async function decide() {
    const mine = ++epoch, acts = [null, null], jobs = [], T = options.teach && /free|feint/.test(modeOf(humans[0])) ? options.teach(live) : null; // may put the stage in order, so before anything is decided
    const far = [0, 1].find((i) => players[i].type === 'remote'), wire = far === undefined ? null : players[far].link;
    const sealed = wire && wire.locked ? wire.locked(live.turn) : null; // decided before a reload, or by the clock
    for (const i of [0, 1]) if (!/hit|block/.test(live.f[i].st)) kept[i] = null;
    const asked = sealed || T?.pass ? [] : humans.filter((i) => wantsChoice(i));
    for (const i of [0, 1]) if (players[i].type === 'ai') { const show = asked.length > 0; if (show) hud.lock(i, 'Thinking'); jobs.push(aiAct(i).then((a) => { acts[i] = a; if (mine === epoch && show && !play) hud.lock(i, 'Has chosen'); })); }
    for (const i of humans) if (!asked.includes(i)) acts[i] = T?.pass || again(i);
    if (asked.length) snaps.push({ state: clone(live), n: log.length, hist: clone(hist), kept: clone(kept), trace: lastTrace, stats: ledger.save() });
    const table = hotseat && options.open; if (table && asked.length === 2 && live.turn % 2) asked.reverse(); // the open table: no curtain, and they take turns at going first
    for (const i of asked) {
      if (hotseat && !table && seat !== i) { await pass(i, asked.length === 2 && i === asked[1]); seat = i; }
      const r = await ask(i, table && acts[1 - i], T); if (dead || ended) return GONE; if (r === UNDO) return UNDO; acts[i] = r === FORCED ? null : r;
      if (hotseat) hud.lock(i, 'Has chosen');
    }
    if (far !== undefined) {
      if (!acts[1 - far] && !sealed && !forced && modeOf(1 - far) !== 'busy') acts[1 - far] = { m: 'keep', p: {}, dx: 0, dy: 0, fe: 0 }; forced = false;
      if (asked.length) { dock.message('Locked in', `Waiting for ${players[far].name || Cap(names[far])}.`); cls(turn, 'gone', true); hud.lock(1 - far, 'Has chosen'); }
      try {
        const got = await link(far)(live.turn, acts[1 - far]); if (Array.isArray(got)) return dead || ended ? GONE : got;
        acts[far] = got;
      } catch (err) { console.warn('link lost', err); if (!dead && !ended) lost(err); return GONE; }
    } else if (jobs.length) {
      if (asked.length) dock.enable(false);
      await Promise.all(jobs); dock.enable(true);
    }
    if (hotseat && !table && asked.length === 2) await everyone();
    return dead || ended ? GONE : acts;
  }

  // ───────────────────────── hot seat ─────────────────────────
  function drop(content, sideKey) { curtain.dataset.side = sideKey; curtain.replaceChildren(content); curtain.hidden = false; requestAnimationFrame(() => curtain.classList.add('down')); }
  const lift = () => { curtain.classList.remove('down'); curtain.hidden = true; curtain.replaceChildren(); };
  function pass(i, second) {
    return new Promise((ok) => {
      const go = h('button', { type: 'button', class: 'mv-go', onclick: () => { lift(); ok(); } }, h('span', { text: `I am ${Cap(names[i])}` }), h('kbd', { text: keyName('commit') }));
      cls(turn, 'gone', true); drop(h('div', { class: 'mv-pass' }, h('strong', { text: `Pass to ${names[i]}` }), h('p', { text: second ? 'The first choice is locked in. No peeking back.' : 'This choice is secret. Everyone else, look away.' }), go), side(i)); go.focus({ preventScroll: true }); curtainGo = go;
    });
  }
  function everyone() {
    seat = -1;
    return new Promise((ok) => {
      const go = h('button', { type: 'button', class: 'mv-go', onclick: () => { lift(); ok(); } }, h('span', { text: 'Let time run' }), h('kbd', { text: keyName('commit') }));
      drop(h('div', { class: 'mv-pass' }, h('strong', { text: 'Both choices are in' }), h('p', { text: 'Now both of you watch.' }), go), 'both'); go.focus({ preventScroll: true }); curtainGo = go;
    });
  }
  let curtainGo = null;

  // ───────────────────────── undo, end ─────────────────────────
  const canUndo = () => (vsAI || options.open) && options.undo !== false && !!plan && snaps.length > 1;
  function undo() {
    if (!canUndo()) return; const p = plan; plan = null; epoch++; snaps.pop(); const q = snaps.pop(); // the present turn, then the one before it
    live = q.state; prev = live; log.length = q.n; hist.splice(0, 2, ...q.hist); lastTrace = q.trace; kept.splice(0, 2, ...q.kept); ledger.load(q.stats); drama.clear(); outro = null;
    R.reset?.(live); hud.reset(live); handles.clear(); sfx('ui', 'back'); p.resolve(UNDO);
  }
  function forfeit() { if (rounds || options.open || options.teach) return finish(-1, 'left'); const i = plan ? plan.me : me0; finish(1 - i, 'forfeit'); }
  let final = null, announce = null;
  function finish(win, reason) {
    if (ended || dead) return; ended = true; final = { win, log, state: clone(live), reason, replay: { v: 1, ...setup, log }, stats: ledger.save(), ...(cfg.setup ? { custom: true } : {}) };
    const p = plan; plan = null; play = null; handles.clear(); tl.playhead(null); el.dataset.dock = 'play'; sfx('hush', false); menu.close(); if (!curtain.hidden) lift(); if (p) p.resolve(GONE);
    if (win < 0) { if (onQuit) onQuit(final); else onEnd(final); return; }
    outro = { t: 0, left: calm() ? 900 : 2600, acc: 0, body: clone(live) };
    const secs = Math.round(live.tick / 60), how = { ko: 'by knockout', time: 'time ran out with more health left', forfeit: 'by forfeit' }[reason] || '';
    const title = win === 2 ? (reason === 'time' ? 'A draw' : 'Both fall') : humans.length === 1 ? (win === me0 ? 'You win' : `${Cap(names[win])} wins`) : `${Cap(names[win])} wins`;
    banner.dataset.side = win === 2 ? 'both' : side(win); banner.replaceChildren(h('strong', { text: title }), h('span', { text: `${win === 2 ? 'Nobody is left standing' : Cap(how)}. ${log.length} ${log.length === 1 ? 'turn' : 'turns'}, ${secs} ${secs === 1 ? 'second' : 'seconds'} of fighting.` }), h('button', { type: 'button', class: 'mv-go', onclick: () => leave() }, h('span', { text: 'Continue' }), h('kbd', { text: keyName('commit') })));
    if (rounds && win < 2) { const w = [...(rounds.won || [0, 0])]; w[win]++; setTimeout(() => { if (!dead) hud.rounds(w, rounds.need, win); }, 700); }
    if (reason === 'ko') drama.stamp(win === 2 ? 'Both out of breath' : 'Out of breath', win === 2 ? 2 : 1 - win, { weight: 3, sound: 'none', ms: calm() ? 900 : 1500 });
    cls(turn, 'gone', true); announce = setTimeout(() => { banner.hidden = false; sfx('ui', humans.length === 1 && win !== me0 ? 'lose' : 'win'); banner.querySelector('button').focus({ preventScroll: true }); announce = null; if (rounds || options.teach || options.open) announce = setTimeout(leave, 2100); }, reason === 'ko' && !calm() ? 1500 : 250);
  }
  let left = false;
  const leave = () => { if (left) return; left = true; clearTimeout(announce); sfx('ui', 'commit'); onEnd(final); };
  /** the knockout keeps falling, slowly, on a copy: the recorded final state is not touched */
  function stepOutro(dt) {
    const o = outro; if (o.left > 0) { o.left -= dt; o.acc += (dt / 1000) * 60 * 0.3; while (o.acc >= 1) { o.acc--; prev = clone(o.body); S.step(o.body); if (o.body.stop > 0 && o.t++ > 6) o.body.stop = 0; R.step?.(o.body); runEvents(o.body); } clockT += dt / 3000; }
    draw(o.body, prev, clamp(o.acc, 0, 1), { playing: 1 });
  }

  // ───────────────────────── keys ─────────────────────────
  function onKey(e) {
    if (dead || e.ctrlKey || e.metaKey || e.altKey || !el.isConnected) return; const k = e.key;
    if (e.target.closest && e.target.closest('input,textarea,select') && e.target.type !== 'checkbox') return;
    const eat = () => { e.preventDefault(); e.stopPropagation(); };
    if (menu.isOpen) { if (k === 'Escape' || is('clear', k)) { menu.back(); eat(); } return; }
    const yes = k === 'Enter' || is('commit', k);
    if (!banner.hidden) { if (yes) { (bannerGo || leave)(); eat(); } return; }
    if (drama.skip()) return eat();
    if (!curtain.hidden) { if (yes && curtainGo) { curtainGo.click(); eat(); } return; }
    if (is('clear', k) || k === 'p' || k === 'P') { if (plan && dock.swayOpen) dock.toggleSway(false); else if (plan && plan.edit !== plan.me) editSide(plan.me); else openMenu(); return eat(); }
    if (is('help', k) || k === '?') { openMenu('help'); return eat(); }
    if (k === ',' || k === '<' || k === '.' || k === '>') { const n = SPEEDS.indexOf(prefs.speed) + (k === ',' || k === '<' ? -1 : 1); setSpeed(SPEEDS[clamp(n, 0, SPEEDS.length - 1)]); return eat(); }
    if (play) { if (k === ' ') { rush(true); eat(); } return; }
    if (!plan) return;
    if (is('commit', k)) { if (k === 'Enter' && e.target.closest && e.target.closest('.mv-quick,.mv-tools,.mv-rhead,.mv-link')) return; if (!e.repeat) commit(); return eat(); }
    if (is('swap', k)) { editSide(plan.edit === plan.me ? themSide() : plan.me); return eat(); }
    if (k === ' ') { if (e.target.closest && e.target.closest('button') && !e.target.closest('.mv-card')) return; toggleRun(); return eat(); }
    if (is('restart', k)) { plan.frame = 0; plan.run = true; plan.hold = 200; tl.playing(true); return eat(); }
    const u = k.length === 1 ? k.toUpperCase() : k, big = dock.el.dataset.mode === 'big';
    if (!big && is('feint', k)) { toggleFeint(); return eat(); }
    if (u === 'Z') { undo(); return eat(); }
    if (big) {
      const n = '123'.indexOf(k), ids = [...dock.el.querySelectorAll('.mv-bcard')].map((c) => c.dataset.id); if (n >= 0 && ids[n]) { pick(ids[n]); return eat(); }
      const d = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[k]; // arrows lean straight into Sway
      if (d && live.f[plan.edit].st === 'hit') { if (plan.acts[plan.edit].m !== 'keep') pick('keep'); const a = plan.acts[plan.edit], q = e.shiftKey ? 5 : 25; setSway(clamp(a.dx + d[0] * q, -100, 100), clamp(a.dy + d[1] * q, -100, 100)); return eat(); }
      return;
    }
    const g = few ? null : GROUPS[groupKeys().indexOf(u)]; if (g) { if (![...dock.el.querySelectorAll('.mv-tab')].find((t) => t.dataset.g === g[0]).hidden) setGroup(g[0]); return eat(); }
    if (u === 'S') { if (plan.edit === plan.me && detail()) dock.toggleSway(); return eat(); }
    if (u === 'D' || (u === 'A' && auto())) { toggleDetail(); return eat(); }
    if (u === 'A') { aimForMe(); return eat(); }
    const ids = dock.ids();
    if (/^[0-9]$/.test(k)) { const id = ids[k === '0' ? 9 : +k - 1]; if (id) pick(id); return eat(); }
    if (k === 'ArrowLeft' || k === 'ArrowRight') { const d = k === 'ArrowLeft' ? -1 : 1, at = ids.indexOf(plan.acts[plan.edit].m); for (let n = 1; n <= ids.length; n++) { const id = ids[(at + d * n + ids.length * 2) % ids.length]; if (!S.why(live, plan.edit, id)) { pick(id); break; } } return eat(); }
    if (few && (k === 'ArrowUp' || k === 'ArrowDown')) { editSide(plan.edit === plan.me ? themSide() : plan.me); return eat(); }
    if (k === 'ArrowUp' || k === 'ArrowDown') { const list = GROUPS.map((q) => q[0]).filter((q) => S.allMoves(live.f[plan.edit]).some((m) => m.cat === q && !m.hidden)), at = list.indexOf(plan.group[plan.edit]); setGroup(list[(at + (k === 'ArrowUp' ? -1 : 1) + list.length) % list.length]); return eat(); }
    const nudge = { J: [0, -1], L: [0, 1], K: [1, -1], I: [1, 1], U: [2, -1], O: [2, 1] }[u];
    if (nudge) { nudgeParam(nudge[0], nudge[1], e.shiftKey ? 5 : 1); return eat(); }
  }
  /** the numbers of a move in order: direction, its power, then the rest */
  function nudgeParam(n, d, k) {
    const e = plan.edit, m = S.moveDef(live.f[e], plan.acts[e].m), a = plan.acts[e], slots = [];
    for (const q of m.params) {
      if (q.type === 'aim') { slots.push([q, q.id, q.min ?? -180, q.max ?? 180, 1]); if (q.pow) slots.push([q, q.id + 'r', q.powMin ?? 0, 100, 5]); }
      else if (q.type === 'pad') slots.push([q, q.id + 'x', -100, 100, 5], [q, q.id + 'y', -100, 100, 5]);
      else slots.push([q, q.id, q.type === 'slider' ? q.min : 0, q.type === 'slider' ? q.max : q.type === 'toggle' ? 1 : q.opts.length - 1, q.unit === 'px' ? 5 : 1]);
    }
    const s = slots[n]; if (s) setParam(s[1], clamp((a.p[s[1]] ?? 0) + d * s[4] * k, s[2], s[3]), s[0]);
  }
  const onKeyUp = (e) => { if (e.key === ' ') rush(false); };
  // the same by hand: press and hold the stage while time runs
  const hurry = (e) => { if (play && !e.button && !(e.target.closest && e.target.closest('button,a,input'))) rush(true); }, calmDown = () => rush(false);
  stage.addEventListener('pointerdown', hurry); const skipCard = () => drama.skip(); el.addEventListener('pointerdown', skipCard); for (const n of ['pointerup', 'pointercancel']) addEventListener(n, calmDown);
  addEventListener('keydown', onKey, true); addEventListener('keyup', onKeyUp, true);

  // ───────────────────────── the loop ─────────────────────────
  async function main() {
    if (cfg.setup) cfg.setup(live); // a lesson arranges the stage; such a fight cannot be rebuilt from its log
    for (const acts of (!replay && cfg.log) || []) { if (live.over) break; log.push(S.playTurn(live, acts)); } // carry on from an unfinished fight
    prev = live; hud.reset(live); R.reset?.(live); sfx('ambience', setup.stage); sfx('speed', pace()); raf = requestAnimationFrame(frame);
    if (options.think || cfg.think) { /* the caller brings its own opponent */ } else if (!replay) loadBrain().catch((err) => console.warn('no AI module', err));
    if (replay) {
      for (const acts of replay.log) { if (dead || ended || live.over) break; await playTurn(acts); }
    } else {
      if (!lesson && !cfg.log?.length && options.intro !== false) { const n = rounds?.n, last = rounds && rounds.won[0] === rounds.need - 1 && rounds.won[1] === rounds.need - 1; el.dataset.dock = 'play'; await drama.card(options.introText ? options.introTitle || 'Practice round' : n ? (last ? 'Last round' : `Round ${n}`) : names.map(Cap).join(' and '), options.introText ? 'Breathe' : last ? 'One breath left' : 'Hold your breath', options.introText || '', options.introText ? 2600 : 1250); }
      while (!dead && !ended && !live.over) {
      const acts = await decide(); if (dead || ended) return; if (acts === UNDO) continue; if (acts === GONE) return;
      const t = live.turn; await playTurn(acts); await agree(t);
      }
    }
    if (!dead && !ended) finish(live.over ? live.win : -1, live.over === 2 ? 'time' : live.over ? 'ko' : 'end');
  }
  /** online only: compare with the referee copy that the net module keeps, and adopt it if we ever differ */
  async function agree(t) {
    const p = players.find((q) => q.type === 'remote'); if (dead || !p || !p.link || !p.link.verify) return;
    try { const r = await p.link.verify(t, S.hash(live)); if (r && !r.ok && r.state && !dead) { console.warn('state replaced by referee copy at turn', t); live = r.state; prev = live; R.reset?.(live); } } catch (err) { console.warn(err); }
  }
  main().catch((err) => console.error('match loop', err));

  return {
    el, log, state: () => live,
    /** for tests and for tutorials: what is on the table right now */
    peek: () => (plan ? { me: plan.me, editing: plan.edit, acts: plan.acts, forecast: plan.fc } : null),
    choose(act) { if (plan) { setAct(plan.me, { ...mkAct(plan.me, act.m), ...clone(act), p: { ...S.defaults(live, plan.me, act.m), ...(act.p || {}) } }); plan.edit = plan.me; renderDock(); } },
    commit,
    destroy() {
      if (dead) return; dead = true; handles.destroy(); cancelAnimationFrame(raf); clearTimeout(announce); ro.disconnect(); rw.disconnect(); R.setInsets?.({}); removeEventListener('keydown', onKey, true); for (const n of ['pointerup', 'pointercancel']) removeEventListener(n, calmDown); removeEventListener('keyup', onKeyUp, true);
      dock.destroy(); drama.destroy(); sign.remove(); sfx('ahead', null); sfx('hush', false); if (plan) { const p = plan; plan = null; p.resolve(GONE); } if (play) { const p = play; play = null; p.resolve(); }
      if (canvas && home) { canvas.style.cssText = home.css; canvas.className = home.cls; home.parent.insertBefore(canvas, home.next && home.next.parentNode === home.parent ? home.next : null); R.resize?.(); }
      el.remove();
    },
  };
}
