// Held Breath: sound. Everything is synthesised while the game runs (see bank.js); this file is the desk it plays through.
//
//   voices ─ near ┬─ sfx filter ─┐                       (the filters and gains marked * close while time is held)
//            wet  ┴─ room ───────┤
//   ambience ─ filter* ─ gain* ──┼─ world (KO duck) ─┐
//   drums ─ filter* ─ gain* ─ hit duck ─ volume ─────┤
//   breath, interface ───────────────────────────────┴─ glue ─ limiter─ ceiling ─ master
//   KO, win, lose ── straight to the limiter, so nothing squeezes them ──┘
//
// Safe to call in any order, before unlock(), without WebAudio, and many times per tick.
import { FIGHTERS, OBJECTS } from '../sim/registry.js';
import { clamp, prng } from './dsp.js';
import { bake, bakeLoop, bakeRoom, variants, NAMES, FLOORS } from './bank.js';
import { createMusic } from './music.js';
import { createPlace } from './ambience.js';

const MAX_VOICES = 24, CHARGE = 0.84, OPEN = 19000, CEILING = 0.93;
const LETTER = { earth: 'E', water: 'W', fire: 'F', air: 'A' };
const HITS = { stone: 'stone', water: 'water', ice: 'ice', fire: 'fire', bolt: 'bolt', air: 'air' };
const UI = { hover: 'ui_hover', move: 'ui_hover', focus: 'ui_hover', tick: 'ui_tick', slide: 'ui_tick', drag: 'ui_tick', select: 'ui_select', press: 'ui_select', click: 'ui_select', open: 'ui_select', toggle: 'ui_select',
  back: 'ui_back', close: 'ui_back', cancel: 'ui_back', commit: 'ui_commit', lock: 'ui_commit', confirm: 'ui_commit', turn: 'ui_turn', 'turn-open': 'ui_turn', open_turn: 'ui_turn', ready: 'ui_turn', error: 'ui_error', deny: 'ui_error', no: 'ui_error', pick: 'ui_select', tab: 'ui_hover', win: 'win', lose: 'lose', whoosh: 'ui_whoosh', clash: 'ui_clash', crack: 'ui_crack', stamp: 'ui_stamp', called: 'ui_called', round: 'ui_round', none: '' };
const FIRST = ['ui_hover', 'ui_tick', 'ui_select', 'ui_back', 'ui_commit', 'ui_turn', 'ui_whoosh', 'ui_clash', 'ui_crack', 'ui_stamp', 'ui_called', 'inhale', 'exhale', 'pulse', 'm_drum', 'm_mute', 'cloth', 'set', 'thud0', 'thud1', 'thud2', 'swing0', 'swing1', 'swing2', 'block'];

/** what a thing is made of, from its material, its kind name, or failing both the element that owns its prefix */
function stuff(k = '', mat = '') {
  for (const q of [typeof mat === 'string' ? mat : '', k]) {
    if (/steam|mist|fog|smoke/.test(q)) return 'steam'; if (/ice|icicle|frost|frozen|glass|needle/.test(q)) return 'ice'; if (/bolt|lightning|charge/.test(q)) return 'bolt';
    if (/fire|flame|ember|sun|lava/.test(q)) return 'fire'; if (/sand|dust|mud/.test(q)) return 'sand'; if (/stone|rock|slab|boulder|pillar|shard|earth/.test(q)) return 'stone';
    if (/water|wave|pool|stream/.test(q)) return 'water'; if (/air|wind|lane|gust|twister|vacuum/.test(q)) return 'air';
  }
  return { e: 'stone', w: 'water', f: 'fire', a: 'air' }[k[1] === '_' ? k[0] : ''] || 'body';
}

const silent = new Set(['none']); // bookkeeping objects with nothing to hear
export function createAudio(opts = {}) {
  const Ctx = globalThis.AudioContext || globalThis.webkitAudioContext, have = !!(opts.context || Ctx), rnd = prng(opts.seed ?? (Math.random() * 2 ** 31) | 0);
  let ctx = null, G = null, clock = null, timer = 0, broken = false; // clock: tests drive time by hand
  let place = null, stage = null, music = null, heat = 0.15, ended = false, told = false, action = 0, pumped = 0, hushed = false, applied = false, hushAt = 0, lastIn = -9, pulseAt = 0, pulses = 0, lastState = null, lastTick = -1, speed = 1, asleep = false;
  const vol = { master: 0.8, sfx: 0.9, music: 0.6 }, cache = new Map(), raw = new Map(), last = {}, seen = {}, pending = [null, null], paused = [null, null], beds = {}; let voices = [];
  const stats = { voices: 0, nodes: 0, peakVoices: 0, peakNodes: 0, played: 0, dropped: 0, stolen: 0, baked: 0, bakeMs: 0 };
  const now = () => clock ?? ctx.currentTime;
  /** seconds until `ticks` from now, at whatever pace the playback has planned */
  let ahead = null; const real = (ticks) => { const v = ahead ? ahead(ticks) : 0; return v > 0 && Number.isFinite(v) ? v : ticks / 60 / speed; };
  const live = () => !!G && (clock !== null || (ctx.state === 'running' && !asleep));

  // ───────────── sounds, baked on idle time or on first use ─────────────
  function sound(name, v) {
    const key = name + v; let s = cache.get(key); if (s) return s;
    let b = raw.get(key); if (!b) { const t0 = performance.now(); b = bake(name, v); stats.baked++; stats.bakeMs += performance.now() - t0; }
    raw.delete(key); s = { buf: toBuffer([b.data]), peak: b.peak }; cache.set(key, s); return s;
  }
  const toBuffer = (chans) => { const b = ctx.createBuffer(chans.length, chans[0].length, 44100); chans.forEach((c, i) => (b.copyToChannel ? b.copyToChannel(c, i) : b.getChannelData(i).set(c))); return b; };
  /** the room, at the rate this machine really plays at: browsers refuse a reverb recorded at any other, and most computers run at 48000, not 44100 */
  const roomBuffer = () => {
    const step = 44100 / ctx.sampleRate, chans = bakeRoom().map((c) => { if (step === 1) return c; const o = new Float32Array(Math.floor(c.length / step)); for (let i = 0; i < o.length; i++) { const x = i * step, k = Math.floor(x), f = x - k; o[i] = (c[k] * (1 - f) + (c[k + 1] ?? 0) * f) * step; } return o; });
    const b = ctx.createBuffer(chans.length, chans[0].length, ctx.sampleRate); chans.forEach((c, i) => b.getChannelData(i).set(c)); return b;
  };
  const pickVar = (name) => { const n = variants(name); if (n < 2) return 0; let v = Math.floor(rnd() * n); if (v === last[name]) v = (v + 1) % n; last[name] = v; return v; };
  function warm() { // a few milliseconds at a time, so the title screen never stutters
    const todo = [...FIRST, ...NAMES.filter((n) => !FIRST.includes(n))].flatMap((n) => Array.from({ length: variants(n) }, (_, v) => [n, v]));
    const later = globalThis.requestIdleCallback ? (f) => requestIdleCallback(f, { timeout: 500 }) : (f) => setTimeout(f, 24);
    const slice = () => { const t0 = performance.now(); while (todo.length && performance.now() - t0 < 5) { const [n, v] = todo.shift(), key = n + v; if (!cache.has(key) && !raw.has(key)) { raw.set(key, bake(n, v)); stats.baked++; } } stats.bakeMs += performance.now() - t0; if (todo.length) later(slice); };
    setTimeout(() => later(slice), 400);
  }

  // ───────────── the desk ─────────────
  function build() {
    const gain = (v, to) => { const g = ctx.createGain(); g.gain.value = v; if (to) g.connect(to); return g; };
    const low = (f, to) => { const b = ctx.createBiquadFilter(); b.type = 'lowpass'; b.frequency.value = f; b.Q.value = -1.5; b.connect(to); return b; };
    const comp = (thr, ratio, knee, a, r, to) => { const c = ctx.createDynamicsCompressor(); c.threshold.value = thr; c.ratio.value = ratio; c.knee.value = knee; c.attack.value = a; c.release.value = r; c.connect(to); return c; };
    const master = gain(1, ctx.destination), roof = ctx.createWaveShaper(), n = 2049, curve = new Float32Array(n);
    // straight up to 0.6, then bends; no input at all can leave above CEILING
    for (let i = 0; i < n; i++) { const x = (i / (n - 1)) * 2 - 1, a = Math.abs(x), k = 0.6; curve[i] = Math.sign(x) * (a < k ? a : k + (CEILING - k) * Math.tanh((a - k) / (CEILING - k))); }
    roof.curve = curve; roof.connect(master);
    // browsers add make-up gain to compressors: ((full-range gain)^-0.6). Undo it, so quiet sounds pass at their own level.
    const undo = (thr, ratio) => 10 ** ((0.6 * (thr - thr / ratio)) / 20);
    const limIn = gain(3.3), lim = comp(-4, 14, 3, 0.002, 0.09, gain(undo(-4, 14) * 1.25, roof)); limIn.connect(lim);
    const glue = comp(-13, 1.7, 10, 0.02, 0.2, gain(undo(-13, 1.7), limIn));
    const sfxOut = gain(1, glue), big = gain(1, limIn), world = gain(1, sfxOut), musVol = gain(1), musWorld = gain(1, glue); musVol.connect(musWorld);
    const sfxGate = gain(1, world), sfxLow = low(OPEN, sfxGate), dry = gain(1, sfxLow);
    const room = ctx.createConvolver(); room.normalize = false; room.connect(gain(0.5, sfxOut)); // the room keeps ringing while time is held
    try { room.buffer = roomBuffer(); } catch (err) { console.warn('audio: no reverb,', err); } // without it the game is dry, not silent
    const send = (v) => gain(v, room), near = gain(1, dry), wet = gain(1, dry), far = gain(0.45); near.connect(send(0.09)); wet.connect(send(0.3));
    const ambGate = gain(1, world), ambLow = low(OPEN, ambGate), amb = gain(1.8, ambLow); far.connect(ambLow); far.connect(send(0.75));
    const duck = gain(1, musVol), musGate = gain(1, duck), musLow = low(OPEN, musGate), mus = gain(1.7, musLow); mus.connect(send(0.05));
    const lung = gain(1, sfxOut); lung.connect(send(0.12)); const ui = gain(1, sfxOut); ui.connect(send(0.04)); const boom = gain(1, big); boom.connect(send(0.22));
    G = { master, sfxOut, big, world, musVol, musWorld, sfxGate, sfxLow, dry, near, wet, far, ambGate, ambLow, amb, duck, musGate, musLow, mus, lung, ui, boom, fixed: 46 };
    applyVolume(0);
  }
  const curveOf = (v) => clamp(v, 0, 1) ** 1.5;
  function applyVolume(tc = 0.03) {
    if (!G) return; const t = now(), set = (p, v) => (tc ? p.setTargetAtTime(v, t, tc) : p.setValueAtTime(v, t));
    set(G.master.gain, curveOf(vol.master)); set(G.sfxOut.gain, 1.17 * curveOf(vol.sfx)); set(G.big.gain, 0.95 * curveOf(vol.sfx)); set(G.musVol.gain, 2.15 * curveOf(vol.music));
  }
  const glide = (p, v, t, tc) => { p.cancelScheduledValues(t); p.setTargetAtTime(v, t, tc); };

  // ───────────── voices ─────────────
  const panner = (x, to) => { if (ctx.createStereoPanner) { const p = ctx.createStereoPanner(); p.pan.value = clamp(x, -1, 1); p.connect(to); return p; } const g = ctx.createGain(); g.connect(to); return g; };
  /** layers: [[name, gain, rate, delay, offset], ...] -> one voice that is panned, stolen and cancelled as a unit */
  function play(layers, { prio = 3, gain = 1, pan = 0, bus = 'near', at = 0, key, gap = 0.045, free = false } = {}) {
    if (!live()) return null; const t0 = now(), t = t0 + at;
    if (key) { // the same sound again within a moment is dropped; soon after, it returns quieter
      const s = seen[key] || (seen[key] = { t: -9, n: 0 }), d = t0 - s.t; if (d >= 0 && d < gap) { stats.dropped++; return null; }
      s.n = d < 0.3 ? s.n + 1 : 0; s.t = t0; gain *= 0.82 ** Math.min(s.n, 6);
    }
    voices = voices.filter((v) => v.end > t0);
    if (!free) {
      const mine = voices.filter((v) => !v.free);
      if (mine.length >= MAX_VOICES) { let w = mine[0]; for (const v of mine) if (v.prio < w.prio || (v.prio === w.prio && v.start < w.start)) w = v; if (w.prio > prio) { stats.dropped++; return null; } stop(w, 0.012); stats.stolen++; }
    }
    const out = ctx.createGain(), p = panner(pan, out), srcs = []; out.gain.value = gain; out.connect(G[bus]); let end = t;
    for (const [name, g = 1, rate = 1, delay = 0, offset = 0] of layers) {
      const s = sound(name, pickVar(name)), src = ctx.createBufferSource(), lg = ctx.createGain(); src.buffer = s.buf; src.playbackRate.value = rate; if (offset > 0) { lg.gain.setValueAtTime(0, t); lg.gain.linearRampToValueAtTime(g, Math.max(t, t0) + delay + 0.012); } else lg.gain.value = g; src.connect(lg); lg.connect(p);
      src.start(t + delay, offset); src.onended = () => { src.disconnect(); lg.disconnect(); if (--v.left === 0) { p.disconnect(); out.disconnect(); } }; srcs.push(src); end = Math.max(end, t + delay + (s.buf.duration - offset) / rate);
    }
    const v = { prio, start: t, end, out, srcs, left: srcs.length, nodes: 2 + srcs.length * 2, free }; voices.push(v); stats.played++;
    let mine = 0, nodes = G.fixed; for (const q of voices) if (q.end > t0) { nodes += q.nodes; if (!q.free) mine++; } stats.voices = mine; stats.nodes = nodes; stats.peakVoices = Math.max(stats.peakVoices, mine); stats.peakNodes = Math.max(stats.peakNodes, stats.nodes);
    return v;
  }
  function stop(v, tc = 0.03) { const t = now(); if (!v || v.end <= t) return; v.out.gain.setTargetAtTime(0, t, tc); for (const s of v.srcs) { try { s.stop(t + tc * 6); } catch { /* already over */ } } v.end = t; }
  const wob = (amt) => 1 + (rnd() * 2 - 1) * amt;
  /** drums step aside for a blow, so it stays the clearest thing in the room */
  function dip(to, hold, back) { const t = now(), p = G.duck.gain; p.cancelScheduledValues(t); p.setTargetAtTime(to, t, 0.006); p.setTargetAtTime(1, t + hold, back); }

  // ───────────── endless things ─────────────
  function loop(name, rate = 1) { const key = 'loop' + name; let b = cache.get(key); if (!b) { b = { buf: toBuffer(bakeLoop(name)) }; cache.set(key, b); } const s = ctx.createBufferSource(); s.buffer = b.buf; s.loop = true; s.playbackRate.value = rate; s.start(now(), rnd() * b.buf.duration); return s; }
  /** wind lanes, open fire and running water hum for as long as they are on the stage; one bed each, whatever their number */
  function bed(name, make, level) {
    let b = beds[name]; if (!b) { if (level <= 0) return; const g = ctx.createGain(); g.gain.value = 0; g.connect(G.near); b = beds[name] = { g, level: 0, srcs: make(g) }; }
    if (Math.abs(b.level - level) > 0.02) { b.level = level; b.g.gain.setTargetAtTime(level, now(), level ? 0.25 : 0.12); }
    if (level) b.off = 0; else if (!b.off) b.off = now() + 1.5;
  }
  function sweep(t) { for (const name in beds) { const b = beds[name]; if (b.off && t > b.off) { for (const s of b.srcs) s.stop(); b.g.disconnect(); delete beds[name]; } } }
  const through = (src, type, f, q, g, to) => { const b = ctx.createBiquadFilter(), v = ctx.createGain(); b.type = type; b.frequency.value = f; b.Q.value = q; v.gain.value = g; src.connect(b); b.connect(v); v.connect(to); return src; };
  /** inside a vacuum there is nothing to carry sound: only your own lungs are left */
  let vac = false, clapped = false;
  function airless(on) { if (on === vac) return; vac = on; const t = now(); for (const p of [G.world.gain, G.musWorld.gain]) glide(p, on ? 0.07 : 1, t, on ? 0.09 : 0.02); }
  function presence(s) {
    if (!s || !s.o) return; let lane = 0, fire = 0, water = 0, dome = false;
    for (const o of s.o) { if (o.dead) continue; if (o.k === 'a_dome') dome = true; const m = stuff(o.k, OBJECTS[o.k]?.mat), z = OBJECTS[o.k]?.zone; if (m === 'air' && z) lane++; else if (m === 'fire') fire += 1; else if (m === 'water') water++; }
    if (!dome) clapped = false; airless(dome && !clapped);
    if (s.fl) { let n = 0; for (const c of s.fl) if (c === 3) n++; fire += n / 6; }
    const lv = (n, a) => (n > 0 ? a * Math.min(1, 0.45 + n * 0.2) : 0);
    bed('lane', (g) => [through(loop('pink', 0.8), 'bandpass', 262, 7, 0.55, g), through(loop('pink', 1.07), 'bandpass', 540, 9, 0.35, g), through(loop('pink', 0.95), 'highpass', 3800, 0.5, 0.025, g)], lv(lane, 0.32));
    bed('fire', (g) => [through(loop('crackle', 1.05), 'highpass', 700, 0.5, 0.9, g), through(loop('brown', 1.2), 'lowpass', 240, 0.5, 0.2, g), through(loop('pink', 0.9), 'bandpass', 700, 0.7, 0.07, g)], lv(fire, 0.55));
    bed('water', (g) => [through(loop('drops', 1), 'highpass', 300, 0.5, 0.45, g), through(loop('pink', 1.1), 'bandpass', 1300, 0.7, 0.05, g)], lv(water, 0.5));
  }

  // ───────────── events of the simulation ─────────────
  const panOf = (x, s) => { if (x === undefined) return 0; const mid = s?.f?.[1] ? ((s.f[0].x + s.f[1].x) / 2) * 0.6 : 0; return clamp((x - mid) / 620, -1, 1) * 0.7; }; // the camera leans toward the middle of the fight
  const floorOf = (x, s, i) => (s && s.fl && !(i !== undefined && s.f?.[i]?.on) ? FLOORS[s.fl[clamp(Math.floor((x + 640) / 20), 0, s.fl.length - 1)]] || 'dry' : 'dry');
  const kindOf = (i, s) => (s && s.f && s.f[i] ? s.f[i].kind : '');
  // A wind-up is scheduled ahead so that it crests on the tick the move becomes dangerous. If a turn opens first, time
  // stops and so must the wind-up: it is put away with the time it still had, and taken up again on release.
  const drop = (i, tc = 0.02) => { if (pending[i]) stop(pending[i].v, tc); pending[i] = paused[i] = null; };
  const arm = (i, T, layers, o, n = 0) => { drop(i); pending[i] = { v: play(layers(T), o), due: now() + T, layers, o, n }; };
  function pauseWindups(t) { for (const i of [0, 1]) { const q = pending[i]; if (q && q.due > t + 0.02) { stop(q.v, 0.05); paused[i] = { ...q, left: q.due - t }; pending[i] = null; } } }
  function resumeWindups() { for (const i of [0, 1]) { const q = paused[i]; if (!q) continue; const f = lastState?.f?.[i];
    if (f && q.n && ahead) { if (f.st === 'move' && f.t < q.n) arm(i, real(q.n - f.t), q.layers, q.o, q.n); else paused[i] = null; } // the new turn has its own pace
    else arm(i, q.left, q.layers, q.o, q.n); } }

  function onMove(e, s, pan) {
    if (ended) { ended = false; music?.want(heat); }
    const kind = kindOf(e.i, s), el = LETTER[kind] || 'A', def = FIGHTERS[kind]?.byId?.[e.m], own = /^[ewfa]_/.test(e.m || '');
    const n0 = clamp(def?.startup ?? 8, 0, 60), T = real(n0), z = n0 <= 7.5 ? 0 : n0 <= 15 ? 1 : 2, base = { pan, prio: 3 };
    drop(e.i); const foot = 'foot_' + floorOf(e.x, s, e.i), air = s?.f?.[e.i]?.ground === 0, cast = 'cast' + el;
    if (e.cat === 'super') return; // its own event follows
    if (e.m === 'wait' || e.m === 'keep' || e.m === 'brace' || e.m === 'rupture' || e.m === 'leap') return;
    if (e.m === 'exhale') return void play([['exhale', 1.2, 1.5]], { ...base, bus: 'lung' });
    if (e.m === 'step') return void play([['cloth', 0.7, wob(0.1)], [foot, 0.85, wob(0.08), 0.02], [foot, 0.65, 1.08, 0.15 / speed]], base);
    if (e.m === 'roll') return void play([['cloth', 1, 0.85], ['cloth', 0.8, 1, 0.12 / speed], [foot, 0.7, 0.95, 0.26 / speed]], base);
    if (e.m === 'plunge') return void play([['drop', 1.1, wob(0.06)]], base);
    if (e.cat === 'guard') return void play(own ? [['set', 1, 1], [cast + 0, 0.7, 1, 0.02]] : [['set', 1, wob(0.06)]], base);
    // the commitment: cloth and a planted foot at once, then the element gathering so that it crests on the first dangerous tick
    const parts = [['cloth', 0.9, wob(0.1)]]; if (!air && z) parts.push([foot, 0.55, 0.9, 0.01]);
    play(parts, { ...base, prio: 2 });
    const size = e.cat === 'move' ? Math.max(0, z - 1) : z, rate = wob(0.05), rate2 = wob(0.05);
    const crest = (left, name, g, rt) => { const pk = sound(name, 0).peak / rt; return [name, g, rt, Math.max(0, left - pk), Math.max(0, (pk - left) * rt)]; };
    arm(e.i, T, (left) => [crest(left, 'swing' + size, own ? 0.75 : 1, rate), ...(own ? [crest(left, cast + size, e.cat === 'element' ? 1.15 : 0.85, rate2)] : [])], { ...base, prio: 4, bus: own ? 'wet' : 'near' }, n0);
  }
  function onSuper(e, s, pan) {
    const kind = kindOf(e.i, s), T = real(clamp(FIGHTERS[kind]?.byId?.[e.m]?.startup ?? 40, 4, 110)), rate = clamp(CHARGE / T, 0.72, 1.3);
    arm(e.i, T, (left) => [['charge' + (LETTER[kind] || 'A'), 1, rate, Math.max(0, left - CHARGE / rate), Math.max(0, CHARGE - left * rate)], ['release', 0.9, 1, left + 0.01]], { pan: pan * 0.6, prio: 8, bus: 'wet' }, clamp(FIGHTERS[kind]?.byId?.[e.m]?.startup ?? 40, 4, 110));
    dip(0.35, T + 0.1, 0.35); music?.answer(1);
  }
  function onHit(e, s, pan) {
    const d = e.dmg || 0, z = d < 48 ? 0 : d < 86 ? 1 : 2, el = HITS[e.el], up = Math.min(0.12, (e.n || 1) * 0.013), rate = wob(0.035) * (1.06 - Math.min(0.14, d / 1100)) + up, L = [];
    L.push(['thud' + z, el === 'bolt' || el === 'ice' ? 0.7 : 1, rate]); if (el) L.push([el + z, 0.95, rate * wob(0.03), 0.002]);
    if (e.ctr) L.push(['counter', 1, wob(0.04)]);
    drop(e.i); play(L, { pan, prio: 5 + z, key: 'hit' + (e.el || '') + e.i, gap: 0.03, bus: z > 1 ? 'wet' : 'near', gain: 0.92 + Math.min(0.2, d / 700) });
    action = Math.min(1.4, action + 0.08 + d / 260); dip([0.75, 0.55, 0.38][z], [0.05, 0.09, 0.16][z], [0.12, 0.18, 0.3][z]); if (z > 1 || e.ctr) music?.answer(0.8);
  }
  function onThing(e, s, pan, arriving) {
    const o = s && s.o ? s.o.find((q) => (e.id !== undefined ? q.id === e.id : q.k === e.k && q.x === e.x && q.y === e.y)) : null, D = OBJECTS[e.k]; let mat = D?.mat;
    if (typeof mat === 'function') { try { mat = o ? mat(o) : ''; } catch { mat = ''; } }
    if (silent.has(mat)) return; const m = stuff(e.k, mat), area = (o?.w ?? e.w ?? D?.w ?? 20) * (o?.h ?? e.h ?? D?.h ?? 20), big = area > 1500, g = clamp(0.45 + area / 4200, 0.5, 1.1), why = e.why || '';
    const say = (L, prio, gain = g) => play(L, { pan, prio, gain, key: (arriving ? 'in' : 'out') + m, gap: 0.07, bus: 'wet' }), r = wob(0.06) * (big ? 1 : 1.12);
    if (arriving) {
      if (m === 'stone') say([[big ? 'rise_stone' : 'small_stone', 1, r]], 4); else if (m === 'ice') say([[big ? 'rise_ice' : 'small_ice', 1, r]], 4);
      else if (m === 'water') say([[big ? 'pour' : 'castW0', 1, r]], 3); else if (m === 'fire') say([[big ? 'ignite' : 'castF0', 1, r]], 3);
      else if (m === 'air') say([[big ? 'whirl' : 'castA0', 1, r]], 3); else if (m === 'steam') say([['steam', 0.8, r]], 3); else if (m === 'sand') say([['crumble', 1, r * 1.2]], 3); else if (m === 'bolt') say([['conduct', 0.6, 1.2]], 4);
      return;
    }
    if (/^(out|change|swap|release|home|eaten|dropped|boom)$/.test(why)) return; // moved or merged, or its own event speaks for it
    if (/melt|steam|boil/.test(why)) return void say([['steam', 0.9, r]], 4);
    if (/^(time|limit|gone|fade|done|spent|cut)$/.test(why)) { const q = { stone: 'crumble', sand: 'crumble', ice: 'st_chill', water: 'st_wet', fire: 'douse', air: 'puff' }[m]; if (q) say([[q, 0.8, r]], 2); return; }
    const q = { stone: big ? 'break_stone' : 'stone0', ice: big ? 'shatter' : 'ice0', water: 'splash', fire: 'douse', air: 'puff', sand: 'crumble', steam: 'puff', bolt: 'conduct' }[m]; if (q) say([[q, 1, r]], big ? 5 : 3);
  }
  // Events a fighter's own module invents (names in src/fighters/*.js). sound, gain, rate; several entries are layered.
  // Functions get the event. Anything not listed falls through to GUESS, which reads the name.
  const n = (e, a, b) => clamp((e.n ?? e.r ?? 1) * a, 0.5, b);
  const CUSTOM = {
    a_taint: ['puff', 0.45], a_bounce: ['air0', 0.7, 1.2], a_snuff: ['douse', 0.9], a_catch: ['castA0', 1], a_gust: (e) => [['castA1', 0.6 + 0.5 * (e.r || 0)]], a_turn: ['whirl', 0.9, 0.8], a_gasp: ['inhale', 1.7, 1.7], a_clap: [['air2', 1.1, 0.9], ['release', 0.8]], a_spin: ['castA1', 1.1],
    a_warn: ['castA0', 0.6, 0.8], a_lift: ['whirl', 1.2, 1.15], a_burst: (e) => [[e.r > 80 ? 'air2' : 'air1', 1]], a_laid: ['castA1', 0.8, 0.85], a_fizzle: ['puff', 0.6], a_take: ['castA1', 1, 1.2], a_sling: ['castA2', 1], a_borrow: [['castA1', 1, 0.9], ['cloth', 1]], a_fling: [['castA2', 1.2], ['release', 0.5]], a_vacuum: ['inhale', 2.2, 0.85],
    f_spend: 0, f_gutter: [['douse', 1], ['stale', 0.6]], f_refuel: ['ignite', 0.55, 1.2], f_ignite: (e) => [['ignite', clamp(0.4 + (e.w || 0) / 260, 0.4, 0.9), 1.05]], f_lick: ['castF0', 0.6], f_blast: (e) => [[e.r > 60 ? 'fire2' : 'fire1', 0.95]], f_bounce: ['fire0', 0.55, 1.1], f_scorch: ['st_burn', 0.8], f_erupt: ['fire1', 0.9], f_sputter: ['douse', 0.7, 1.3], f_kick: ['castF1', 1.15],
    f_draw: ['castF0', 0.8], f_inhale: [['inhale', 1.8, 1.35], ['castF1', 0.6, 0.8]], f_needle: [['steam', 0.7, 1.45], ['castF0', 0.8, 1.4]], f_bore: ['stone0', 0.5, 1.3], f_splash: ['splash', 0.7], f_flash: ['ignite', 0.7, 1.2], f_crackle: ['conduct', 0.35, 1.3], f_volt: [['conduct', 0.6], ['castF1', 0.5]], f_bolt: ['bolt1', 0.9], f_ground: ['bolt0', 0.6, 0.9],
    f_sphere: [['fire2', 1.05, 0.9], ['release', 0.5]], f_stamp: [['thud0', 0.7], ['ignite', 0.7]], f_backfire: [['fire2', 1], ['bolt1', 0.6]], f_leak: ['douse', 0.5], f_press: ['st_burn', 1.1],
    w_boil: (e) => [['steam', n(e, 0.25, 1.1)]], w_pour: (e) => [[e.ice ? 'small_ice' : 'pour', n(e, 0.22, 0.9)]], w_pin: ['water0', 0.6, 0.85], w_splash: (e) => [[e.n >= 3 ? 'splash' : 'st_wet', n(e, 0.27, 1)]], w_frost: (e) => [[e.w > 70 ? 'freeze' : 'small_ice', 0.8]], w_part: ['splash', 0.9], w_home: ['pour', 0.7, 1.1], w_slide: ['foot_ice', 1.6], w_chip: ['small_ice', 0.9], w_loose: ['castW0', 1, 1.15],
    w_dew: ['st_wet', 0.7], w_flicker: ['conduct', 0.35], w_drip: ['st_wet', 0.7], w_call: ['castW1', 0.9], w_snap: ['freeze', 1.15, 1.1], w_bubble: ['pour', 0.6, 0.8], w_rise: [['splash', 1, 0.8], ['castW1', 0.8]], w_melt: [['splash', 1, 0.9], ['steam', 0.4]], w_roar: [['castW2', 1.2, 0.85], ['pour', 1, 0.7]], w_skim: ['pour', 0.55, 1.25], w_breathe: ['steam', 0.4, 0.8], w_swirl: ['castW1', 0.9],
    w_turn: ['water0', 0.8], w_heal: [['pour', 0.4, 0.9], ['breathUp', 1.6]], w_catch: [['water1', 0.6], ['castW1', 1]], w_tide: [['castW2', 1.3, 0.8], ['release', 0.5]], w_echo: ['splash', 0.7, 0.9], w_quiet: [['freeze', 1.3, 0.8], ['release', 0.4, 0.8]], w_quiet2: [['shatter', 1.1, 0.9], ['release', 0.7]], w_shatter: ['shatter', 0.9],
  };
  const GUESS = [[/steam|hiss|boil/, () => 'steam'], [/freez|frost|chill/, () => 'freeze'], [/bolt|zap|shock|lightning|spark|arc/, () => 'conduct'], [/shatter|break|crack|burst|blast|erupt|explode|detonat|boom|split/, (m) => ({ stone: 'break_stone', ice: 'shatter', water: 'water1', fire: 'fire1', air: 'air1' }[m])],
    [/stomp|quake|slam|thud|impact|land|plant|pound|hop/, (m) => (m === 'stone' ? 'stone0' : 'fall')], [/crumb|sand|grit|gravel|dust|slide|scrape|drag/, () => 'crumble'], [/rise|raise|grow|erect|lift/, (m) => (m === 'stone' ? 'rise_stone' : 'whirl')], [/splash|wave|drip|pour/, () => 'splash'], [/gust|wind|whoosh|swirl|curl|ride/, () => 'whirl'], [/ignite|flame|flare|light|burn/, () => 'ignite'],
    [/throw|toss|hurl|launch|cast|shove|kick|swing/, (m) => 'cast' + ({ stone: 'E', water: 'W', ice: 'W', fire: 'F' }[m] || 'A') + 1], [/charge|gather|inhale|draw|swallow/, () => 'inhale'], [/armou?r|sleeve|plate|root/, () => 'armor']];
  function onOwn(e, s, pan) {
    const name = String(e.e || ''); let L = CUSTOM[name]; if (L === 0) return; if (typeof L === 'function') L = L(e); else if (L && typeof L[0] === 'string') L = [L];
    if (!L) { const m = stuff(name), g = GUESS.find(([re]) => re.test(name)), q = g && g[1](m); if (!q) return; L = [[q, 0.7]]; }
    if (e.x === undefined && e.i !== undefined) pan = panOf(s?.f?.[e.i]?.x, s);
    play(L.map(([q, g = 1, r = 1]) => [q, g, r * wob(0.05)]), { pan, prio: 3, bus: L[0][0] === 'inhale' ? 'lung' : 'wet', key: name, gap: name === 'f_scorch' || name === 'f_ignite' ? 0.24 : 0.09 });
  }

  const ON = {
    move: onMove, super: onSuper, hit: onHit,
    block(e, s, pan) { drop(e.i); play([[e.shaky ? 'shaky' : 'block', 1, wob(0.05)], ...(HITS[e.el] ? [[HITS[e.el] + 0, 0.4, 1.05]] : [])], { pan, prio: 5, key: 'block' + e.i, gap: 0.03 }); action = Math.min(1.4, action + 0.12); dip(0.75, 0.05, 0.12); },
    perfect(e, s, pan) { drop(e.i); play([['perfect', 1, wob(0.012)], ...(HITS[e.el] ? [[HITS[e.el] + 0, 0.35, 1.1]] : [])], { pan: pan * 0.7, prio: 8, bus: 'wet' }); dip(0.3, 0.25, 0.4); music?.answer(1); },
    armor(e, s, pan) { play([['armor', 1, wob(0.05)], ...(HITS[e.el] ? [[HITS[e.el] + 0, 0.45]] : [])], { pan, prio: 6, key: 'armor' + e.i, gap: 0.04 }); },
    crush(e, s, pan) { play([['crush', 1, wob(0.03)]], { pan, prio: 8, bus: 'wet' }); dip(0.25, 0.3, 0.5); },
    slam(e, s, pan) { play([['slam', 1, wob(0.04)], ...(e.k && e.k !== 'wall' ? [[{ ice: 'ice1', water: 'water1', air: 'air1' }[stuff(e.k, OBJECTS[e.k]?.mat)] || 'stone1', 0.7]] : [])], { pan: pan * 1.2, prio: 8, bus: 'wet', key: 'slam', gap: 0.05 }); dip(0.25, 0.3, 0.5); music?.answer(0.9); },
    ko(e, s, pan) {
      drop(0); drop(1); const t = now(); play([['ko', 1]], { pan: pan * 0.4, prio: 10, bus: 'boom', key: 'ko', gap: 0.4 });
      for (const p of [G.world.gain, G.musWorld.gain]) { p.cancelScheduledValues(t); p.setTargetAtTime(0.03, t + 0.05, 0.03); p.setTargetAtTime(1, t + 1.15, 0.8); } // everything else holds still, then comes back
      music?.want(0.05); ended = true;
    },
    jump(e, s, pan) { play([['jump', 1, wob(0.08)], ['foot_' + floorOf(e.x, s), 0.6]], { pan, prio: 2 }); },
    land(e, s, pan) { const v = Math.abs(e.v || 4); play([['foot_' + floorOf(e.x, s, e.i), 0.7 + Math.min(1.1, v / 13), wob(0.06)], ['cloth', 0.6], ...(v > 11 ? [['thud0', 0.3, 0.85]] : [])], { pan, prio: 2, key: 'land' + e.i, gap: 0.08 }); },
    down(e, s, pan) { play([['fall', 1, wob(0.05)], ['foot_' + floorOf(e.x, s, e.i), 0.9, 0.8, 0.03]], { pan, prio: 4, key: 'down' + e.i, gap: 0.1 }); },
    rupture(e, s, pan) { drop(0); drop(1); play([['rupture', 1, wob(0.03)]], { pan: pan * 0.7, prio: 9, bus: 'wet' }); dip(0.3, 0.25, 0.5); },
    tech(e, s, pan) { drop(0); drop(1); play([['tech', 1, wob(0.04)]], { pan, prio: 6 }); },
    clack(e, s, pan) { const m = stuff(e.k, e.mat), q = { stone: ['stone0', 0.8], ice: ['ice0', 0.8], water: ['water0', 0.7], fire: ['castF0', 1], air: ['puff', 0.9], sand: ['foot_sand', 1.6], steam: ['puff', 0.5], bolt: ['conduct', 0.5] }[m] || ['block', 0.8]; play([[q[0], q[1], wob(0.08)], ...(m === 'stone' || m === 'ice' ? [['block', 0.35, 0.8]] : [])], { pan, prio: 3, key: 'clack' + m, gap: 0.05 }); },
    spawn: (e, s, pan) => onThing(e, s, pan, true), gone: (e, s, pan) => onThing(e, s, pan, false),
    breath(e, s, pan) { play([['breathUp', 1, wob(0.05)]], { pan: panOf(s?.f?.[e.i]?.x, s), prio: 1, bus: 'lung', key: 'breath', gap: 0.5 }); },
    status(e, s, pan) { const q = { wet: ['st_wet', 1], burn: ['st_burn', 1], chill: ['st_chill', 1], frozen: ['freeze', 1.15], root: kindOf(1 - e.i, s) === 'water' ? ['small_ice', 1.5] : ['st_root', 1], slow: ['st_slow', 1] }[e.n]; if (q) play([[q[0], q[1], wob(0.05)]], { pan, prio: 3, bus: 'wet', key: 'st' + e.n, gap: 0.2 }); },
    steam(e, s, pan) { play([['steam', 1, wob(0.08)]], { pan, prio: 4, bus: 'wet', key: 'insteam', gap: 0.12 }); },
    freeze(e, s, pan) { play([['freeze', clamp(0.55 + (e.w || 60) / 500, 0.6, 1.1), wob(0.06)]], { pan, prio: 4, bus: 'wet', key: 'freeze', gap: 0.15 }); },
    conduct(e, s) { play([['conduct', 1, wob(0.05)]], { pan: panOf(((e.x0 || 0) + (e.x1 || 0)) / 2, s), prio: 6, bus: 'wet', key: 'conduct', gap: 0.12 }); },
    stale(e, s) { play([['stale', 1]], { pan: panOf(s?.f?.[e.i]?.x, s), prio: 5, bus: 'wet', key: 'stale', gap: 1 }); },
    over(e, s) { ended = true; music?.want(0.05); if (s && s.over === 2) play([['m_drum', 1.6], ['m_metal', 1.4, 0.8]], { prio: 9, bus: 'boom' }); },
  };

  // ───────────── the held breath ─────────────
  function hold(on, t) {
    applied = on;
    const strength = clamp((t - lastIn) / 2.4, 0.3, 1); // quick exchanges breathe shallowly
    if (on) {
      hushAt = t; lastIn = t; pulseAt = t + 1.5; pulses = 0; music?.hold(); pauseWindups(t);
      // muffled, but still well inside what a laptop's small speakers can play: most of a match is spent here
      glide(G.musLow.frequency, 1100, t, 0.13); glide(G.musGate.gain, 0.62, t, 0.2); glide(G.ambLow.frequency, 2200, t, 0.16); glide(G.ambGate.gain, 0.85, t, 0.25); glide(G.sfxLow.frequency, 1800, t, 0.14); glide(G.sfxGate.gain, 0.7, t, 0.3);
      play([['inhale', 0.85 * strength, wob(0.05) * (1.32 - 0.32 * strength)]], { prio: 9, bus: 'lung', at: 0.04, free: true, pan: (rnd() - 0.5) * 0.16 });
    } else {
      const held = t - hushAt, depth = clamp(held / 3, 0.28, 1); drop2(); music?.release(t, held > 0.9);
      glide(G.musLow.frequency, OPEN, t, 0.09); glide(G.musGate.gain, 1, t, 0.06); glide(G.ambLow.frequency, OPEN, t, 0.12); glide(G.ambGate.gain, 1, t, 0.14); glide(G.sfxLow.frequency, OPEN, t, 0.03); glide(G.sfxGate.gain, 1, t, 0.03); resumeWindups();
      breathOut = play([['exhale', depth, (1.3 - 0.36 * depth) * wob(0.04)]], { prio: 9, bus: 'lung', free: true, pan: (rnd() - 0.5) * 0.16 }); // longer held, slower and deeper let go
    }
  }
  let breathOut = null; const drop2 = () => { stop(breathOut, 0.05); };

  // ───────────── a small clock for drums, weather and the pulse ─────────────
  /** if nobody calls intensity(), listen to the fight itself: how hurt they are, and how much has just happened */
  function feel(t) {
    const dt = clamp(t - pumped, 0, 0.5); pumped = t; if (told || ended || !music) return; if (!hushed) action *= Math.exp(-dt / 5);
    let low = 1; if (lastState?.f) for (const f of lastState.f) low = Math.min(low, f.hp / (f.maxhp || 1000)); else return; music.want(clamp(0.14 + 0.42 * (1 - low) + 0.5 * Math.min(1, action), 0, 1));
  }
  function pump(t, ahead = 0.14) {
    if (!live()) return; feel(t);
    if (hushed !== applied) hold(hushed, t); // asked for while the browser still kept us silent
    music?.pump(t, ahead); place?.pump(t, ahead); if (lastState) presence(lastState); sweep(t);
    if (hushed && t > pulseAt - ahead) { play([['pulse', Math.max(0.28, 0.93 ** pulses)]], { prio: 9, bus: 'lung', at: Math.max(0, pulseAt - t), free: true }); pulses++; pulseAt += 2.67; } // slower than a resting heart, and it fades as you think
  }
  function setStage(v) {
    const t = now(); if (place) { place.gain.gain.setTargetAtTime(0, t, 0.5); place.end(t + 3); setTimeoutSafe(place.gain, 4); place = null; }
    if (v === null || v === undefined) { music?.stop(); return; }
    const title = typeof v !== 'number', idx = title ? 3 : v, g = ctx.createGain(); g.gain.value = 0; g.gain.setTargetAtTime(title ? 0.75 : 1, t, 0.7); g.connect(G.amb);
    place = createPlace({ ctx, loop, out: g, rnd, shot: (n, gn, pan, rate, at) => play([[n, gn, rate]], { bus: 'far', prio: 1, pan, at: Math.max(0, at - now()), free: true }) }, idx, t); place.gain = g;
    music?.stop(); music = createMusic((n, vel, at, pan) => play([[n, vel, [0.95, 1, 1.02, 1.07][idx & 3]]], { bus: 'mus', at: Math.max(0, at - now()), pan, prio: 9, free: true }), (opts.seed ?? Math.floor(rnd() * 1e9)) + idx * 7919); music.want(heat); music.start(t); if (hushed) music.hold();
  }
  const setTimeoutSafe = (g, sec) => { if (clock === null) setTimeout(() => g.disconnect(), sec * 1000); };

  function boot() { // needs a context; everything asked for before now is applied here
    build(); if (stage !== undefined && stage !== null) setStage(stage);
    if (clock === null) timer = setInterval(() => { try { pump(now()); } catch (err) { fail(err); } }, 45);
  }
  // sound is never worth a crash: say it once, carry on, and go quiet for good only if it keeps happening
  let faults = 0; function fail(err) { if (!faults++) console.warn('audio:', err); if (faults > 40) { broken = true; clearInterval(timer); } }
  const safe = (f) => (...a) => { if (broken) return undefined; try { return f(...a); } catch (err) { fail(err); return undefined; } };

  const api = {
    /** call from a click or key press; harmless to repeat */
    unlock: safe(() => {
      if (!have) return; asleep = false; /* whoever clicks is looking at the game, whatever the page said last */ if (!ctx) { ctx = opts.context || new Ctx({ latencyHint: 'interactive' }); if (opts.context && opts.manual) clock = 0; boot(); }
      if (clock === null && !asleep && ctx.state !== 'running' && ctx.state !== 'closed') ctx.resume()?.catch?.(() => {});
    }),
    event: safe((e, s) => {
      if (!e || !live()) return; if (s) { lastState = s; if (s.tick !== lastTick) { lastTick = s.tick; presence(s); } }
      if (e.e === 'a_clap') { clapped = true; airless(false); } const pan = panOf(e.x, s), f = ON[e.e]; if (f) return void f(e, s, pan);
      onOwn(e, s, pan);
    }),
    ui: safe((name) => { if (!live()) return; const q = UI[name] ?? 'ui_tick'; if (!q) return; const end = q === 'win' || q === 'lose'; play([[q, 1, end ? 1 : wob(0.03)]], { bus: end ? 'boom' : 'ui', prio: 9, free: true, key: q, gap: q === 'ui_tick' ? 0.035 : 0.02 }); if (end) dip(0.2, 1.6, 0.8); }),
    /** 0..3 for a stage, 'title' for the menus, null for silence. The drums start and stop with it. */
    ambience: safe((v) => { if (v === undefined) v = null; ended = false; told = false; action = 0; if (v === stage) { music?.want(heat); return; } stage = v; lastState = null; drop(0); drop(1); if (G) { for (const k in beds) bed(k, null, 0); setStage(v); } }),
    /** how hot the fight is; new percussion layers enter on the next half bar. Optional: without it the fight is judged from
     *  its own events. ambience() hands control back. */
    intensity: safe((v) => { heat = clamp(Number(v) || 0, 0, 1); told = true; if (!ended) music?.want(heat); }),
    /** true while the players plan: the world inhales and waits. false: time moves, and it lets go. */
    hush: safe((on) => { on = !!on; if (on === hushed) return; hushed = on; if (live()) hold(on, now()); }),
    setVolume: safe((v = {}) => { for (const k of ['master', 'sfx', 'music']) if (Number.isFinite(v[k])) vol[k] = clamp(v[k], 0, 1); applyVolume(); }),
    /** playback speed (1 = normal), so wind-ups still crest on the right tick in slow or fast replays */
    speed: safe((v) => { speed = clamp(Number(v) || 1, 0.1, 4); }),
    /** f(ticks) -> seconds from now until that tick is shown. Cinematic playback keeps changing pace, so one number cannot say it. null: use speed */
    ahead: safe((f) => { ahead = typeof f === 'function' ? f : null; }),
    /** the pace changed in the middle of a wind-up: what is left of it now takes k times as long */
    bend: safe((k) => { if (!live() || !(k > 0)) return; const t = now(); for (const i of [0, 1]) { const q = pending[i], left = q ? q.due - t : 0; if (left > 0.04) arm(i, left * k, q.layers, q.o, q.n); } }),
    suspend: safe(() => { asleep = true; if (ctx && clock === null && ctx.state === 'running') ctx.suspend()?.catch?.(() => {}); }),
    resume: safe(() => { asleep = false; if (ctx && clock === null && ctx.state !== 'closed') ctx.resume()?.catch?.(() => {}); }),
    /** for tools/audio-dev.html and tests */
    debug: { stats, names: NAMES, play: safe((name, o) => play([[name, 1]], { prio: 9, ...o })), at: (t) => { clock = t; pump(t); }, get output() { return G && G.master; }, get context() { return ctx; }, get broken() { return broken; }, get faults() { return faults; } },
  };
  if (Ctx && !opts.context && typeof document !== 'undefined') warm();
  return api;
}
