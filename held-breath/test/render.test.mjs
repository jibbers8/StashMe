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
