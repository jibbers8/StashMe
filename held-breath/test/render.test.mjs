// The renderer's parts that do not need a browser: palette, pixel passes, camera framing, stage plates, effects, poses.
import test from 'node:test';
import assert from 'node:assert/strict';
import { COLORS, R, I, idx, step, lightness } from '../src/render/palette.js';
import { Raster, form, tidy, outline, ARTS } from '../src/render/pixel.js';
import { createCamera, HALF } from '../src/render/camera.js';
import { createStage, STAGES } from '../src/render/stage.js';
import { createFx } from '../src/render/fx.js';
import { runs, drawFloor, drawFlames, shadow } from '../src/render/floor.js';
import { lookOf, poseFor, newPose, newJoints, solve } from '../src/render/rig.js';
import '../src/render/looks.js';
import { createRenderer } from '../src/render/renderer.js';
import { createImpact, tierOf } from '../src/render/impact.js';
import * as S from '../src/sim/index.js';
import '../src/fighters/index.js';

const KINDS = ['earth', 'water', 'fire', 'air'];

const near = (a, b) => [1, 3, 5].every((i) => Math.abs(parseInt(a.substr(i, 2), 16) - parseInt(b.substr(i, 2), 16)) <= 8); // colours are looked up in 5 bits per channel
test('palette: ramps climb in lightness and every colour is found again', () => {
  for (const [n, r] of Object.entries(R)) { if (n !== 'fire') for (let i = 1; i < r.length; i++) assert.ok(lightness(I[n][i]) >= lightness(I[n][i - 1]) - 0.02, `${n} ${i}`); for (let i = 0; i < r.length; i++) assert.ok(near(COLORS[idx(r[i])], r[i]), `${n} ${i}`); }
  assert.equal(step(I.clay[0], -3), I.clay[0]); assert.equal(step(I.clay[2], 1), I.clay[3]);
});
test('raster: drawing outside the buffer is harmless', () => {
  const r = new Raster(40, 30); r.rect(-20, -20, 200, 200, 3); r.oval(-5, -5, 90, 60, 4); r.line(-50, -9, 300, 90, 5, 3); r.poly([[-40, -40], [99, 3], [20, 99]], 6); r.ring(20, 15, 80, 80, 6, 7); r.blit({ w: 50, h: 50, d: new Uint8Array(2500).fill(8) }, -25, -25);
  assert.equal(r.d.length, 1200); assert.ok(r.d.every((c) => c > 0 && c < COLORS.length));
});
test('sprite passes keep the silhouette and add one contour', () => {
  const w = 24, h = 24, d = new Uint8Array(w * h); for (let y = 4; y < 20; y++) for (let x = 6; x < 18; x++) d[y * w + x] = I.clay[3]; const s = { w, h, d }; form(s); tidy(s); assert.ok(new Set(s.d.slice(0, w * h)).size >= 3, 'shaded in several tones'); outline(s); assert.ok(s.d[3 * w + 10] !== 0 && s.d[2 * w + 10] === 0);
});

function frame(cw, ch, insets, x0, x1, y, mode) {
  const c = createCamera(), q = Math.max(1, Math.round(Math.min(cw / 520, ch / 125))); Object.assign(c.insets, insets); c.resize(Math.ceil(cw / q), Math.ceil(ch / q), q);
  const pts = [[x0, 0], [x1, y]].map(([x, Y]) => ({ x, y: Y - 48, w: 46, h: 100, k: 1 })); for (let i = 0; i < 90; i++) { c.aim(pts, mode); c.shake(0, 0, 1); c.update(1 / 60); } return c;
}
test('camera: both fighters stay inside the free area at any distance, size and height', () => {
  for (const [w, h] of [[1000, 570], [1280, 720], [1440, 900], [1920, 1080]]) for (const mode of ['live', 'plan']) {
    const top = Math.round(h * 0.09), bottom = mode === 'plan' ? Math.round(h * 0.38) : 0;
    for (const [x0, x1] of [[-60, 60], [-200, 200], [-620, 620], [-620, -500], [480, 620]]) for (const y of [0, -80, -150]) {
      const c = frame(w, h, { top, bottom }, x0, x1, y, mode), tag = `${w}x${h} ${mode} ${x0}..${x1} y ${y} K ${c.K}`;
      for (const [x, Y] of [[x0, 0], [x1, y]]) { const [a, b] = c.toScreen(x, Y), hd = c.toScreen(x, Y - 96)[1]; assert.ok(a > 8 && a < w - 8, tag + ' side ' + a); assert.ok(b <= h - bottom, tag + ' feet ' + b); assert.ok(hd >= top - 12, tag + ' head ' + hd); }
    }
  }
});
test('camera: size targets at 1000 x 570', () => {
  const live = frame(1000, 570, { top: 48, bottom: 0 }, -110, 110, 0, 'live'), plan = frame(1000, 570, { top: 48, bottom: 216 }, -110, 110, 0, 'plan');
  assert.ok(Math.abs(92 * live.K * live.css - 150) < 15); assert.ok(Math.abs(92 * plan.K * plan.css - 110) < 15); assert.ok(ARTS.includes(live.K) && ARTS.includes(plan.K));
  const f = plan.toScreen(0, 0)[1]; assert.ok(f < 570 - 216 && f > 570 - 216 - 40, 'floor just above the panel');
});
test('camera: toWorld undoes toScreen', () => { const c = frame(1280, 720, {}, -100, 300, 0, 'live'), p = c.toWorld(...c.toScreen(123, -45)); assert.ok(Math.abs(p.x - 123) < 1e-6 && Math.abs(p.y + 45) < 1e-6); });
test('stage: every backdrop fills the frame, is ready piece by piece and does not care about height changes', () => {
  const c = frame(1000, 570, {}, -100, 100, 0, 'live'); for (let i = 0; i < 4; i++) { const st = createStage(), r = new Raster(c.W, c.H); st.set(i); st.resize(c.W, c.H); assert.equal(st.has(c.K), false); let n = 0; while (st.warm([c.K])) n++; assert.ok(n > 3 && st.has(c.K)); st.resize(c.W, c.H - 90); assert.ok(st.has(c.K)); st.draw(r, c, 100); assert.ok(r.d.every((v) => v > 0), STAGES[i].name); }
  assert.ok(HALF === 640);
});
test('effects: everything settles', () => { const fx = createFx(); for (const k of ['dust', 'chips', 'spark', 'flame', 'smoke', 'drop', 'splash', 'shard', 'frost', 'gust', 'steam', 'ember', 'ink']) fx.burst(k, 0, -50, { n: 12 }); fx.ring(0, 0); fx.flash(0, 0, 40); fx.shake(1); const r = new Raster(200, 120), c = { K: 0.8, ox: 100, oy: 90 }; for (let i = 0; i < 400; i++) { fx.step(1); if (i % 40 === 0) { fx.drawDecals(r, c); fx.draw(r, c, 'back', 1); fx.draw(r, c, 'front', 1); } } assert.equal(typeof fx.live === 'function' ? fx.live() : fx.live, 0); assert.ok(fx.trauma < 0.01); });
test('floor: neighbours of one kind become one run, and every kind draws', () => {
  const s = S.createMatch({ a: 'fire', b: 'water', seed: 1, stage: 0 }), got = []; for (let i = 0; i < 12; i++) { s.fl[i * 2] = s.fl[i * 2 + 1] = 1 + (i % 6); s.ft[i * 2] = 90; } runs(s, (k, a, b) => got.push([k, a, b])); assert.equal(got.length, 12); assert.deepEqual(got[0], [1, 0, 2]);
  const r = new Raster(640, 360), c = { K: 0.5, ox: 320, oy: 280 }; for (const t of [0, 7, 31]) { drawFloor(r, c, s, t, [], true); drawFlames(r, c, s, t, false); drawFlames(r, c, s, t, true); } shadow(r, c, 0, 30, 0); assert.ok(r.d.some((v) => v > 0));
});
test('rig: every move of every fighter gives finite joints at every tick, both ways round', () => {
  for (const kind of KINDS) { const look = lookOf(kind), s = S.createMatch({ a: kind, b: 'air', seed: 3, stage: 0 }), f = s.f[0], T = newPose(), J = newJoints(); assert.equal(look.id, kind); for (const m of S.FIGHTERS[kind].moves) for (const face of [1, -1]) for (let t = 0; t < 60; t += 3) { f.st = 'move'; f.m = m.id; f.t = t; f.face = face; f.p = S.defaults(s, 0, m.id); poseFor(f, look, t, t, null, T, s.f[1]); solve(T, look, 0, 0, face, J, 0); for (const n of ['hip', 'head', 'haA', 'haB', 'ftA', 'ftB', 'knA', 'elB']) assert.ok(Number.isFinite(J[n].x) && Number.isFinite(J[n].y), `${m.id} ${t} ${n}`); } }
});

// ───────── impact: the whole renderer against a canvas made of nothing, with a clock that only the test moves ─────────
function pretend() {
  const g = () => new Proxy({ createImageData: (w, h) => ({ width: w, height: h, data: new Uint8ClampedArray(w * h * 4) }), getImageData: (x, y, w, h) => ({ width: w, height: h, data: new Uint8ClampedArray(w * h * 4) }), putImageData(im) { pretend.last = im; } }, { get: (o, k) => (k in o ? o[k] : () => g()), set: () => true });
  globalThis.OffscreenCanvas = class { constructor(w, h) { this.width = w; this.height = h; } getContext() { return g(); } };
  const clock = { now: 5000 }; Object.defineProperty(performance, 'now', { value: () => clock.now, configurable: true, writable: true });
  const R = createRenderer({ width: 0, height: 0, clientWidth: 640, clientHeight: 360, getContext: () => g(), getBoundingClientRect: () => ({ width: 640, height: 360 }) }); R.resize();
  const light = () => { const w = new Uint32Array(pretend.last.data.buffer), n = new Map(); let sum = 0; for (let i = 0; i < w.length; i += 3) { const c = w[i]; n.set(c, (n.get(c) || 0) + 1); } for (const [c, k] of n) { const f = (v) => (v / 255) ** 2.2; sum += k * (0.2126 * f(c & 255) + 0.7152 * f((c >> 8) & 255) + 0.0722 * f((c >> 16) & 255)); } return { l: sum / Math.ceil(w.length / 3), tones: n.size }; };
  return { R, clock, light, frame(s, p = s, a = 1) { clock.now += 1000 / 60; R.draw(s, p, a); return light(); } };
}
const real = performance.now.bind(performance), after = () => Object.defineProperty(performance, 'now', { value: real, configurable: true, writable: true });
const duel = (a = 'earth', b = 'fire', stage = 3) => { const s = S.createMatch({ a, b, seed: 4, stage }); s.f[0].x = -34; s.f[1].x = 34; return s; };
const use = (s, i, m) => ({ m, p: S.defaults(s, i, m), dx: 0, dy: 0, fe: 0 }), idle = { m: 'wait', p: { n: 30 }, dx: 0, dy: 0, fe: 0 };
const blow = (s, e = {}) => { const c = S.clone(s); c.tick++; c.stop = 11; c.ev = [{ e: 'hit', i: 1, by: 0, x: c.f[1].x - 10, y: -52, dmg: 90, dir: 1, el: 'stone', ctr: 0, n: 1, big: 12, ...e }]; return c; };
/** how often the picture as a whole jumps between dark and light within any second: two jumps are one flash */
const jumps = (L) => { const at = []; let top = L[0], way = 0; L.forEach((v, i) => { const d = v - top; if (way ? d * way > 0 : 0) top = v; else if (Math.abs(d) >= 0.1) { at.push(i); way = Math.sign(d); top = v; } }); return Math.max(0, ...at.map((a) => at.filter((b) => b >= a && b < a + 60).length)); };

test('impact: a blow is as heavy as what it does', () => {
  assert.equal(tierOf({ dmg: 0, big: 6 }), 0); assert.equal(tierOf({ dmg: 45, big: 7 }), 1); assert.equal(tierOf({ dmg: 60, big: 8 }), 2); assert.equal(tierOf({ dmg: 100, big: 11 }), 3); assert.equal(tierOf({ dmg: 60, big: 10, ctr: 1 }), 3);
  assert.equal(tierOf({ dmg: 12, big: 9 }), 1, 'deep in a combo the same move is worth less'); assert.equal(tierOf({ dmg: 12, big: 9 }, 134), 2, 'but not when that is a tenth of a short life');
});
test('impact: hits of one combo add up into one number, a new combo starts again', () => {
  const imp = createImpact(), hit = (i, d, n) => imp.hurt(i, d, 0, -90, 1, 'fire', n === 1, 1); hit(1, 40, 1); hit(1, 30, 2); hit(1, 25, 3); assert.equal(imp.total(1), 95); hit(0, 12, 1); assert.equal(imp.total(0), 12); assert.equal(imp.total(1), 95); hit(1, 33, 1); assert.equal(imp.total(1), 33);
  const c = { K: 1, ox: 100, oy: 150 }, ink = (o) => { const r = new Raster(200, 160); o.drawNumbers(r, c, false); return r.d.reduce((n, v) => n + (v > 0), 0); }; assert.ok(ink(imp) > 60); imp.advance(200, false); assert.equal(ink(imp), 0, 'it lands and goes');
  const off = createImpact(); off.numbers = false; off.hurt(1, 40, 0, -90, 1, 'fire', true, 1); assert.equal(ink(off), 0);
});
test('renderer: never writes to the state it is shown', () => {
  const P = pretend(); try {
    for (const [a, b, m, n] of [['earth', 'fire', 'e_landmark', 'f_lance'], ['water', 'air', 'w_snap', 'a_everything']]) {
      let s = duel(a, b, 1), prev = s; s.f[0].spirit = s.f[1].spirit = 200; s.f[1].hp = 60; P.R.reset(s); S.commit(s, [use(s, 0, m), use(s, 1, n)]); const same = (f) => { const x = JSON.stringify(s), y = JSON.stringify(prev); f(); assert.equal(JSON.stringify(s), x); assert.equal(JSON.stringify(prev), y); };
      same(() => P.R.step(s)); for (let k = 0; k < 70 && !s.over; k++) { prev = S.clone(s); S.step(s); same(() => { P.R.step(s); P.R.moment('reveal', { win: k % 3 - 1 }); P.frame(s, prev, 0.5); }); }
    }
  } finally { after(); }
});
test('renderer: moment() takes any name and any data', () => {
  const P = pretend(); try { const s = duel(); P.R.reset(s); for (const n of ['reveal', 'called', 'super', 'nothing', '', undefined, null, 7, 'constructor']) for (const d of [undefined, null, 3, 'x', {}, { i: 0 }, { i: 9 }, { i: -1 }, { win: 0 }, { win: 1, i0: 'strike', i1: 'guard' }, { win: -1 }, { win: 5 }]) { assert.doesNotThrow(() => P.R.moment(n, d)); P.frame(s); } } finally { after(); }
});
test('comfort: without flashes nothing turns the picture over, on the heaviest blow or on a knockout', () => {
  const P = pretend(); try {
    const run = (flashes) => { const s = duel(); P.R.setComfort({ flashes, motion: true, numbers: true }); P.R.reset(s); P.clock.now += 3000; let base; for (let i = 0; i < 20; i++) base = P.frame(s); let worst = 0, tones = 99; for (const ko of [0, 1]) { const c = blow(s); if (ko) { c.f[1].hp = 0; c.f[1].st = 'hit'; c.stop = 22; c.ev.push({ e: 'ko', i: 1, x: c.f[1].x, y: -46, dir: 1 }); } P.R.step(c); for (let i = 0; i < 30; i++) { const q = P.frame(c, c); worst = Math.max(worst, Math.abs(q.l - base.l)); tones = Math.min(tones, q.tones); } P.clock.now += 3000; } return { worst, tones }; };
    const on = run(true), off = run(false); assert.ok(on.worst > 0.2 && on.tones < 16, `with flashes it does: ${JSON.stringify(on)}`); assert.ok(off.worst < 0.1, `moved by ${off.worst}`); assert.ok(off.tones > 24, `only ${off.tones} tones`);
  } finally { after(); }
});
test('comfort: never more than three full-screen flashes in any second, whatever happens', () => {
  const P = pretend(); try {
    const s = duel(), L = []; s.f[0].spirit = 200; P.R.setComfort({ flashes: true, motion: true }); P.R.reset(s); P.clock.now += 3000; for (let i = 0; i < 20; i++) P.frame(s); let c = s;
    for (let k = 0; k < 34; k++) { c = blow(c, { n: k + 1, ctr: k % 2 }); c.f[1].x = 34; if (k % 4 === 1) c.ev.push({ e: 'perfect', i: 1, x: 20, y: -52, dir: 1, el: 'stone' }); if (k % 5 === 2) c.ev = [{ e: 'crush', i: 1, x: 20, y: -52 }]; if (k % 7 === 3) c.ev = [{ e: 'rupture', i: 1, x: 20, y: -52 }]; if (k === 30) { c.f[1].hp = 0; c.f[1].st = 'hit'; c.ev.push({ e: 'ko', i: 1, x: 34, y: -46, dir: 1 }); } P.R.step(c); for (let i = 0; i < 9; i++) L.push(P.frame(c, c).l); }
    const n = jumps(L); assert.equal(jumps([0, 1, 0, 1, 0, 0.95]), 5); assert.ok(n >= 2, 'there are some'); assert.ok(n <= 6, `${n / 2} flashes in a second`);
  } finally { after(); }
});
