// Sound must start on every machine. The context below refuses what browsers refuse: a reverb recorded at another rate than its own.
import test from 'node:test';
import assert from 'node:assert/strict';
import '../src/fighters/index.js';
import { createAudio } from '../src/audio/index.js';

const param = () => ({ value: 0, setValueAtTime() {}, setTargetAtTime() {}, linearRampToValueAtTime() {}, exponentialRampToValueAtTime() {}, cancelScheduledValues() {} });
function fakeContext(sampleRate, { reverb = true } = {}) {
  const c = { sampleRate, currentTime: 0, state: 'suspended', started: 0, room: null, resume() { c.state = 'running'; return Promise.resolve(); }, suspend() { c.state = 'suspended'; return Promise.resolve(); } };
  const node = (more = {}) => ({ connect: (to) => to, disconnect() {}, gain: param(), frequency: param(), Q: param(), pan: param(), playbackRate: param(), threshold: param(), ratio: param(), knee: param(), attack: param(), release: param(), ...more });
  c.destination = node(); c.createBuffer = (n, length, rate) => { const d = Array.from({ length: n }, () => new Float32Array(length)); return { numberOfChannels: n, length, sampleRate: rate, duration: length / rate, getChannelData: (i) => d[i], copyToChannel: (x, i) => d[i].set(x) }; };
  for (const k of ['Gain', 'BiquadFilter', 'DynamicsCompressor', 'WaveShaper', 'StereoPanner', 'Oscillator']) c['create' + k] = () => node();
  c.createBufferSource = () => node({ start() { c.started++; }, stop() {} });
  c.createConvolver = () => { const n = node(); let b = null; Object.defineProperty(n, 'buffer', { get: () => b, set(v) { if (!reverb) throw new Error('no reverb here'); if (v.sampleRate !== c.sampleRate) throw new DOMException(`buffer rate ${v.sampleRate}, context rate ${c.sampleRate}`, 'NotSupportedError'); b = v; c.room = v; } }); return n; };
  return c;
}
const energy = (b) => b.getChannelData(0).reduce((p, v) => p + v * v, 0) / (b.sampleRate / 44100);

test('sound starts at every rate a machine may run at', () => {
  let base = 0;
  for (const rate of [44100, 48000, 96000, 22050, 16000]) {
    const ctx = fakeContext(rate), a = createAudio({ context: ctx, manual: true, seed: 1 }); a.unlock(); a.ambience(0); a.ui('commit');
    assert.equal(a.debug.faults, 0, rate + ' Hz'); assert.ok(a.debug.output && ctx.started > 0, rate + ' Hz plays'); assert.ok(Math.abs(ctx.room.duration - 1.7) < 0.01, rate + ' Hz: the room keeps its length');
    const e = energy(ctx.room) * (rate / 44100) ** 2; base ||= e; assert.ok(Math.abs(10 * Math.log10(e / base)) < 5, rate + ' Hz: the room keeps its level');
  }
});
test('a browser without a working reverb still plays', () => {
  const warn = console.warn; console.warn = () => {};
  try { const ctx = fakeContext(48000, { reverb: false }), a = createAudio({ context: ctx, manual: true, seed: 1 }); a.unlock(); a.ui('commit'); assert.equal(a.debug.faults, 0); assert.ok(ctx.started > 0); } finally { console.warn = warn; }
});
test('a click wakes the sound even if the page last said it was hidden', () => {
  const every = globalThis.setInterval; globalThis.setInterval = (...q) => every(...q).unref(); // its clock must not keep the test alive
  const ctx = fakeContext(48000), a = createAudio({ context: ctx, seed: 1 }); a.suspend(); a.unlock(); a.ui('commit'); assert.equal(ctx.state, 'running'); assert.ok(ctx.started > 0);
});
