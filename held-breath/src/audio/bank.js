// The recipes. Each entry: { n: number of variants, db: loudness, make(r, variant) -> samples }.
// Sizes 0 light, 1 medium, 2 heavy. Variants differ in every grain, so repeated hits never machine-gun.
import { SR, prng, buf, tone, hiss, modal, bubble, spark, scatter, jit, span, drive, pluck, swell, flicker, finish, peakTime, seam } from './dsp.js';

const R = {};
const def = (name, n, db, make) => { R[name] = { n, db, make }; };
const sized = (name, n, dbs, make) => dbs.forEach((db, z) => def(name + z, n, db, (r, v) => make(r, z, v)));

// ───────────────────────── small materials, reused below ─────────────────────────
const pebble = (x, r, t, g, lo = 700, hi = 3400) => { const f = span(r, lo, hi); modal(x, { t, g, tc: 0.0001, modes: [[f, 0.009 + r() * 0.02, 1], [f * (1.4 + r() * 0.4), 0.012, 0.8], [f * (2.1 + r() * 0.6), 0.008, 0.5]] }); hiss(x, r, { t, len: 0.012, f: f * 1.4, q: 0.7, env: pluck(0, 0.008), g: g * 0.35 }); };
const shard = (x, r, t, g, lo = 2600, hi = 8600) => { const f = span(r, lo, hi); modal(x, { t, g, tc: 0.00004, modes: [[f, 0.05 + r() * 0.12, 1], [f * (2.3 + r() * 0.7), 0.04, 0.35]] }); };
const gravel = (x, r, n, t0, t1, g) => { scatter(r, n, t0, t1, 1.7, (t, u) => pebble(x, r, t, g * (1.05 - u) * (0.35 + r()), 650, 2900)); hiss(x, r, { t: t0, len: t1 - t0 + 0.15, f: [1500, 800], q: 0.6, env: pluck(0.03, (t1 - t0) * 1.3), g: g * 0.16, am: flicker(r, 60, 0.8) }); };
const cloth = (x, r, t, g, len = 0.12) => hiss(x, r, { t, len: len * 1.6, f: [1500, 700], q: 0.55, env: pluck(0.006, len), g, am: flicker(r, 42, 0.75) });
const wood = (x, r, t, g, k = 1) => { modal(x, { t, g, tc: 0.00025, modes: [[405 * k, 0.09, 0.7], [842 * k * jit(r, 0.02), 0.075, 1], [1388 * k * jit(r, 0.03), 0.055, 0.7], [2230 * k, 0.034, 0.45], [3170 * k, 0.022, 0.25]] }); hiss(x, r, { t, len: 0.03, f: 2700, q: 0.8, env: pluck(0, 0.014), g: g * 0.35 }); };
const slab = (x, r, t, g, k, ring = 1) => modal(x, { t, g, tc: 0.0007, modes: [[128, 0.2, 1], [211, 0.17, 0.85], [322, 0.14, 0.7], [457, 0.11, 0.5], [618, 0.09, 0.4], [880, 0.065, 0.3], [1260, 0.045, 0.22], [1750, 0.03, 0.15]].map(([f, d, a]) => [f * k * jit(r, 0.05), d * ring, a]) });
const glass = (x, r, t, g, k = 1, ring = 1) => modal(x, { t, g, tc: 0.00005, modes: [[1870, 0.24, 0.8], [2690, 0.2, 1], [3940, 0.15, 0.75], [5310, 0.11, 0.55], [7020, 0.08, 0.35], [8800, 0.05, 0.2]].map(([f, d, a]) => [f * k * jit(r, 0.06), d * ring, a]) });
const cracks = (x, r, n, t0, t1, g, lo = 2200, hi = 6500) => scatter(r, n, t0, t1, 1, (t) => { hiss(x, r, { t, len: 0.02, type: 'hp', f: span(r, lo, hi), env: pluck(0, 0.005 + r() * 0.008), g: g * (0.4 + r() * 0.8) }); });

// ───────────────────────── impacts ─────────────────────────
sized('thud', 3, [-18, -14.5, -11.5], (r, z) => {
  const x = buf([0.3, 0.42, 0.75][z]), j = jit(r, 0.06);
  tone(x, { f0: [185, 160, 138][z] * j, f1: [66, 54, 45][z] * j, sw: 0.085, d: [0.2, 0.3, 0.46][z], g: 0.9 });
  hiss(x, r, { len: 0.2, type: 'lp', f: [1600, 320], env: pluck(0.0005, [0.05, 0.08, 0.13][z]), g: 0.34 });
  hiss(x, r, { len: 0.06, f: [1100, 700], q: 0.8, env: pluck(0, 0.03), g: 0.3 });
  modal(x, { g: 0.5, tc: 0.0016, modes: [[238 * j, 0.085, 1], [392 * j, 0.055, 0.8], [640 * j, 0.03, 0.4]] }); // knuckle and rib: what small speakers hear
  if (z) cloth(x, r, 0.012, 0.05, 0.1);
  if (z === 2) tone(x, { t: 0.004, f0: 78, f1: 34, sw: 0.2, a: 0.006, d: 0.7, g: 0.55 });
  return drive(x, 1.3 + z * 0.4);
});
// the extra snap of catching someone mid-move
def('counter', 3, -15, (r) => { const x = buf(0.32); cracks(x, r, 3, 0, 0.022, 0.6, 1600, 3000); wood(x, r, 0.003, 0.35, 1.35); hiss(x, r, { len: 0.25, f: [3600, 900], q: 0.7, env: pluck(0, 0.14), g: 0.2 }); return x; });

sized('stone', 3, [-18.5, -15, -12], (r, z) => {
  const x = buf([0.42, 0.7, 1.15][z]), k = [1.25, 1, 0.78][z];
  slab(x, r, 0, 0.8, k, 0.8 + z * 0.25); slab(x, r, 0.011 + r() * 0.01, 0.35, k * 1.33);
  tone(x, { f0: 118 * k, f1: 46 * k, sw: 0.09, d: 0.2 + z * 0.14, g: 0.7 });
  hiss(x, r, { len: 0.1, f: [2700, 1300], q: 1.1, env: pluck(0, 0.05), g: 0.24 });
  gravel(x, r, [9, 18, 36][z], 0.05, [0.24, 0.45, 0.85][z], 0.34);
  return drive(x, 1.5);
});
sized('water', 3, [-19, -16, -13], (r, z) => {
  const x = buf([0.55, 0.8, 1.2][z]);
  tone(x, { f0: 230, f1: 88 - z * 12, sw: 0.07, d: 0.11 + z * 0.06, g: 0.5 });
  hiss(x, r, { len: 0.16, f: [1700, 520], q: 0.6, env: pluck(0.001, 0.1 + z * 0.03), g: 0.5 });
  hiss(x, r, { t: 0.012, len: [0.4, 0.55, 0.8][z], f: [3900, 1500], q: 0.55, env: pluck(0.014, [0.3, 0.42, 0.65][z]), g: 0.2, am: flicker(r, 70, 0.7) });
  scatter(r, [16, 28, 50][z], 0.05, [0.42, 0.62, 0.95][z], 1.35, (t, u) => bubble(x, t, span(r, 380, 2100), 0.17 * (1.1 - u) * (0.4 + r()), 0.4 + r()));
  return x;
});
sized('ice', 3, [-19.5, -16.5, -13.5], (r, z) => {
  const x = buf([0.5, 0.8, 1.35][z]);
  cracks(x, r, 3 + z * 2, 0, 0.018 + z * 0.014, 0.5, 2600, 5200); glass(x, r, 0, 0.42, 1.1 - z * 0.12, 1 + z * 0.3); glass(x, r, 0.017 + r() * 0.012, 0.25, 0.83);
  modal(x, { g: 0.55, modes: [[298 * jit(r, 0.05), 0.09, 1], [471, 0.07, 0.8]] }); hiss(x, r, { len: 0.12, f: [2100, 900], q: 0.8, env: pluck(0, 0.06), g: 0.22 });
  scatter(r, [7, 15, 30][z], 0.06, [0.32, 0.55, 1.0][z], 1.5, (t, u) => shard(x, r, t, 0.17 * (1.05 - u) * (0.3 + r())));
  return x;
});
sized('fire', 3, [-19, -16, -13], (r, z) => {
  const x = buf([0.5, 0.75, 1.1][z]), L = [0.42, 0.62, 0.95][z];
  tone(x, { f0: 140, f1: 48, sw: 0.1, d: 0.2 + z * 0.08, g: 0.45 }); hiss(x, r, { len: 0.1, type: 'lp', f: [2600, 350], env: pluck(0, 0.06), g: 0.42 });
  hiss(x, r, { len: L, f: [420, 1250, 480], q: 0.75, env: pluck(0.03, L * 0.95), g: 0.36, am: flicker(r, 19, 0.45) });
  hiss(x, r, { len: L, type: 'lp', f: [180, 430, 110], env: pluck(0.014, L), g: 0.42, am: flicker(r, 13, 0.4) });
  scatter(r, [9, 18, 34][z], 0.04, L * 0.95, 1.2, (t, u) => spark(x, r, t, span(r, 1500, 5200), 0.26 * (1.1 - u) * (0.2 + r())));
  return x;
});
const roll = (x, r, t, len, g) => hiss(x, r, { t, len, type: 'lp', f: [620, 260, 95], env: pluck(0.03, len * 0.95), g, am: flicker(r, 9, 0.85) });
const arc = (x, r, t, len, g, f = [5200, 1900]) => { const hz = 92 + r() * 40, w = flicker(r, 28, 0.6); hiss(x, r, { t, len, f, q: 0.6, env: pluck(0, len * 0.9), g, am: (u) => ((u * hz) % 1 < 0.34 ? 1.7 : 0.12) * w(u) }); };
sized('bolt', 3, [-16, -12.5, -9.5], (r, z) => {
  const x = buf([0.7, 1.3, 2.2][z]);
  hiss(x, r, { len: 0.03, type: 'hp', f: 900, env: pluck(0, 0.012), g: 0.95 }); hiss(x, r, { t: 0.017 + r() * 0.006, len: 0.03, type: 'hp', f: 1400, env: pluck(0, 0.01), g: 0.6 });
  if (z) hiss(x, r, { t: 0.041, len: 0.03, type: 'hp', f: 1100, env: pluck(0, 0.014), g: 0.5 });
  arc(x, r, 0.002, 0.13 + z * 0.05, 0.4); hiss(x, r, { len: 0.12, type: 'lp', f: [3000, 260], env: pluck(0, 0.09), g: 0.55 });
  tone(x, { f0: 96, f1: 36, sw: 0.2, d: 0.35 + z * 0.35, g: 0.6 }); roll(x, r, 0.05, [0.55, 1.15, 2.05][z], 0.5);
  return drive(x, 1.4);
});
sized('air', 3, [-20, -17, -14], (r, z) => {
  const x = buf([0.36, 0.48, 0.72][z]), L = [0.3, 0.4, 0.6][z];
  tone(x, { f0: 150, f1: 62, sw: 0.07, d: 0.14 + z * 0.06, g: 0.5 }); hiss(x, r, { len: 0.12, type: 'lp', f: [800, 260], env: pluck(0.001, 0.08), g: 0.4 });
  // two narrow bands a little apart: reads as a hollow pipe of moving air without having a pitch
  hiss(x, r, { len: L, f: [300, 640, 260], q: 2.2, steep: 1, env: swell(L, 0.22), g: 0.42 }); hiss(x, r, { len: L, f: [760, 1650, 700], q: 2.6, steep: 1, env: swell(L, 0.26), g: 0.2 });
  hiss(x, r, { t: 0.02, len: L, type: 'hp', f: 4200, env: swell(L, 0.3), g: 0.03 });
  return x;
});

// ───────────────────────── defence ─────────────────────────
def('block', 4, -16.5, (r) => { const x = buf(0.24); wood(x, r, 0, 0.8, jit(r, 0.05)); wood(x, r, 0.011 + r() * 0.005, 0.5, 1.13); tone(x, { f0: 205, f1: 108, sw: 0.05, d: 0.11, g: 0.5 }); return x; });
def('shaky', 3, -17.5, (r) => { const x = buf(0.42); wood(x, r, 0, 0.8, 0.78); for (let i = 0; i < 4; i++) wood(x, r, 0.04 + i * 0.037 + r() * 0.012, 0.34 - i * 0.06, 0.9 + r() * 0.35); tone(x, { f0: 160, f1: 82, d: 0.16, g: 0.55 }); return x; });
def('perfect', 2, -15, (r, v) => {
  const x = buf(1.7), k = v ? 1.035 : 1;
  modal(x, { g: 0.6, tc: 0.00012, modes: [[1262 * k, 1.6, 1], [1269.5 * k, 1.5, 0.75], [2085 * k, 1.0, 0.28], [3466 * k, 0.85, 0.5], [3479 * k, 0.8, 0.3], [6610 * k, 0.4, 0.2]] });
  wood(x, r, 0, 0.5, 1.5); tone(x, { f0: 170, f1: 90, d: 0.12, g: 0.35 }); hiss(x, r, { t: 0.01, len: 0.45, f: [2400, 6200], q: 1.2, env: swell(0.45, 0.3), g: 0.035 });
  return x;
});
def('armor', 3, -15.5, (r) => { const x = buf(0.5); slab(x, r, 0, 0.8, 1.45, 0.7); modal(x, { g: 0.35, modes: [[233, 0.16, 1], [547, 0.12, 0.7], [1130, 0.1, 0.45], [2310, 0.07, 0.25]] }); tone(x, { f0: 130, f1: 62, d: 0.18, g: 0.6 }); gravel(x, r, 7, 0.04, 0.22, 0.2); return drive(x, 1.5); });
def('crush', 2, -11, (r) => {
  const x = buf(1.3); tone(x, { f0: 112, f1: 33, sw: 0.22, d: 0.95, g: 1 }); hiss(x, r, { len: 0.8, type: 'lp', f: [1600, 110], env: pluck(0, 0.6), g: 0.6 });
  for (let i = 0; i < 5; i++) wood(x, r, i * 0.013 + r() * 0.006, 0.5 - i * 0.06, 0.55 + r() * 0.35); cracks(x, r, 7, 0, 0.09, 0.32, 1200, 2800);
  scatter(r, 16, 0.08, 0.6, 1.5, (t, u) => modal(x, { t, g: 0.2 * (1 - u), modes: [[span(r, 500, 1900), 0.04, 1], [span(r, 1500, 3200), 0.02, 0.5]] }));
  return drive(x, 2.2);
});
def('tech', 2, -17, (r) => { const x = buf(0.4); for (const t of [0, 0.024]) { hiss(x, r, { t, len: 0.07, f: [2100, 1000], q: 0.7, env: pluck(0, 0.04), g: 0.55 }); wood(x, r, t, 0.3, 0.85); } tone(x, { f0: 180, f1: 80, d: 0.14, g: 0.5 }); cloth(x, r, 0.05, 0.14, 0.2); return x; });

// ───────────────────────── big moments ─────────────────────────
def('slam', 2, -10.5, (r) => {
  const x = buf(2.1); tone(x, { f0: 98, f1: 31, sw: 0.25, d: 1.3, g: 1 }); slab(x, r, 0, 0.9, 0.62, 2.2); hiss(x, r, { len: 0.09, f: [2300, 900], q: 0.7, env: pluck(0, 0.05), g: 0.45 });
  hiss(x, r, { len: 1.9, type: 'lp', f: [900, 210, 70], env: pluck(0.002, 1.7), g: 0.42, am: flicker(r, 11, 0.35) }); gravel(x, r, 34, 0.09, 1.2, 0.2);
  return drive(x, 1.9);
});
def('ko', 1, -9, (r) => {
  const x = buf(3.6), T = 0.46; // a blow, a hole in the air, then the ground answers
  tone(x, { f0: 150, f1: 38, sw: 0.12, d: 0.34, g: 1 }); hiss(x, r, { len: 0.2, type: 'lp', f: [6500, 300], env: pluck(0, 0.11), g: 0.7 }); cracks(x, r, 5, 0, 0.04, 0.4, 1500, 3500); slab(x, r, 0, 0.6, 0.9);
  hiss(x, r, { t: 0.14, len: T - 0.14, f: [240, 1500], q: 1.1, env: (u) => (u < T - 0.142 ? (u / (T - 0.14)) ** 3 : 0), g: 0.16 });
  tone(x, { t: T, f0: 70, f1: 29, sw: 0.5, a: 0.004, d: 2.4, g: 1.15 }); hiss(x, r, { t: T, len: 3.1, type: 'lp', f: [700, 160, 60], env: pluck(0.006, 2.7), g: 0.5, am: flicker(r, 7, 0.4) });
  modal(x, { t: T, g: 0.6, tc: 0.002, modes: [[61, 1.8, 1], [97, 1.3, 0.8], [143, 0.9, 0.5], [212, 0.6, 0.35]] }); gravel(x, r, 20, T + 0.1, T + 1.3, 0.1);
  return drive(x, 1.8);
});
def('rupture', 2, -12, (r) => {
  const x = buf(1.2), T = 0.07; hiss(x, r, { len: T, f: [500, 2600], q: 0.8, env: (u) => (u / T) ** 2, g: 0.4 });
  tone(x, { t: T, f0: 165, f1: 36, sw: 0.24, d: 0.75, g: 1 }); hiss(x, r, { t: T, len: 0.9, f: [2600, 420], q: 0.5, env: pluck(0.002, 0.6), g: 0.5 }); hiss(x, r, { t: T + 0.02, len: 0.8, f: [900, 340], q: 3, env: pluck(0.02, 0.6), g: 0.25 });
  return drive(x, 1.6);
});

// ───────────────────────── movement ─────────────────────────
// whooshes: asymmetric swells, their peak is lined up with the first dangerous tick
const pass = (x, r, L, f, q, g, p = 0.62, k = 2.6) => hiss(x, r, { len: L, f, q, steep: 1, env: swell(L, p, k), g });
sized('swing', 3, [-28, -25.5, -22.5], (r, z) => { const L = [0.17, 0.25, 0.38][z], x = buf(L + 0.02), m = [1.25, 1, 0.68][z] * jit(r, 0.08); pass(x, r, L, [420 * m, 1500 * m, 1700 * m, 600 * m], 1.5, 0.6); pass(x, r, L, [1400 * m, 3600 * m, 1500 * m], 1.1, 0.12); if (z === 2) pass(x, r, L, [110, 260, 120], 0.9, 0.4); return x; });
sized('castE', 2, [-25, -22, -19], (r, z) => { const L = [0.28, 0.42, 0.62][z], x = buf(L + 0.25); pass(x, r, L, [90, 230, 150], 0.8, 0.6, 0.75); hiss(x, r, { len: L, f: [420, 900], q: 0.8, env: swell(L, 0.8, 3), g: 0.26, am: flicker(r, 34, 0.95) }); scatter(r, 6 + z * 6, L * 0.3, L * 1.05, 0.8, (t, u) => pebble(x, r, t, 0.2 * (0.3 + u) * r(), 300, 1500)); return x; });
sized('castW', 2, [-25.5, -22.5, -19.5], (r, z) => { const L = [0.28, 0.42, 0.62][z], x = buf(L + 0.2); pass(x, r, L, [360, 1100, 620], 1, 0.5, 0.65); hiss(x, r, { len: L, f: [2400, 4200, 2000], q: 0.7, env: swell(L, 0.7), g: 0.12, am: flicker(r, 55, 0.7) }); scatter(r, 9 + z * 9, L * 0.15, L * 1.1, 0.9, (t) => bubble(x, t, span(r, 420, 1700), 0.14 * (0.3 + r()), 0.8)); return x; });
sized('castF', 2, [-25, -22, -19], (r, z) => { const L = [0.28, 0.42, 0.62][z], x = buf(L + 0.2); pass(x, r, L, [260, 950, 420], 0.8, 0.55, 0.55); hiss(x, r, { len: L, type: 'lp', f: [140, 420, 160], env: swell(L, 0.5), g: 0.4, am: flicker(r, 21, 0.5) }); scatter(r, 5 + z * 7, L * 0.2, L * 1.1, 1, (t) => spark(x, r, t, span(r, 1700, 5000), 0.2 * r())); return x; });
sized('castA', 2, [-26, -23, -20], (r, z) => { const L = [0.3, 0.44, 0.66][z], x = buf(L + 0.02); pass(x, r, L, [340, 980, 520], 3, 0.5, 0.6, 2); pass(x, r, L, [900, 2300, 1200], 3.6, 0.22, 0.66, 2); pass(x, r, L, [5000, 7000, 5000], 0.7, 0.03, 0.6); return x; });
def('cloth', 4, -33, (r) => { const x = buf(0.22); cloth(x, r, 0, 0.4, 0.09); cloth(x, r, 0.035 + r() * 0.02, 0.2, 0.08); return x; });
def('set', 2, -29, (r) => { const x = buf(0.26); cloth(x, r, 0, 0.3, 0.07); tone(x, { t: 0.03, f0: 125, f1: 75, d: 0.09, g: 0.4 }); hiss(x, r, { t: 0.028, len: 0.05, f: 900, q: 0.7, env: pluck(0, 0.03), g: 0.2 }); return x; });
def('jump', 3, -27, (r) => { const x = buf(0.34); tone(x, { f0: 130, f1: 82, d: 0.08, g: 0.35 }); cloth(x, r, 0.005, 0.32, 0.1); pass(x, r, 0.3, [380, 1100, 700], 1.2, 0.2, 0.4); return x; });
def('drop', 2, -27, (r) => { const x = buf(0.34); pass(x, r, 0.32, [1500, 700, 380], 1.3, 0.5, 0.7); cloth(x, r, 0.05, 0.2, 0.15); return x; });
const sole = (x, r, g) => { tone(x, { f0: 150 * jit(r, 0.1), f1: 72, sw: 0.04, d: 0.08, g: g * 0.7 }); hiss(x, r, { len: 0.06, f: [1000, 500], q: 0.6, env: pluck(0.001, 0.035), g: g * 0.5 }); };
const FLOOR = {
  dry: (x, r) => { hiss(x, r, { t: 0.006, len: 0.1, f: [2300, 1500], q: 0.7, env: pluck(0.004, 0.06), g: 0.1, am: flicker(r, 90, 0.9) }); pebble(x, r, 0.03 + r() * 0.03, 0.06); },
  wet: (x, r) => { hiss(x, r, { len: 0.2, f: [2800, 1300], q: 0.6, env: pluck(0.004, 0.13), g: 0.3, am: flicker(r, 60, 0.6) }); scatter(r, 6, 0.02, 0.2, 1.3, (t) => bubble(x, t, span(r, 600, 2200), 0.13 * r())); },
  ice: (x, r) => { shard(x, r, 0.002, 0.14, 2200, 4600); hiss(x, r, { t: 0.01, len: 0.16, f: [3200, 4400], q: 1.6, env: pluck(0.02, 0.12), g: 0.1 }); },
  fire: (x, r) => { hiss(x, r, { len: 0.2, f: [500, 1100], q: 0.8, env: pluck(0.02, 0.16), g: 0.25, am: flicker(r, 24, 0.5) }); for (let i = 0; i < 4; i++) spark(x, r, 0.02 + r() * 0.15, span(r, 1800, 4500), 0.12); },
  mud: (x, r) => { hiss(x, r, { len: 0.2, f: [420, 900], q: 1.4, env: pluck(0.03, 0.13), g: 0.4, am: flicker(r, 38, 0.8) }); bubble(x, 0.07, 360, 0.1, 1.5); bubble(x, 0.11, 520, 0.08, 1.2); },
  sand: (x, r) => { hiss(x, r, { len: 0.22, f: [3600, 2300], q: 0.6, env: pluck(0.012, 0.15), g: 0.28, am: flicker(r, 110, 0.6) }); },
  glass: (x, r) => { shard(x, r, 0.001, 0.16, 3000, 5200); shard(x, r, 0.03, 0.08); },
};
export const FLOORS = ['dry', 'wet', 'ice', 'fire', 'mud', 'sand', 'glass']; // same order as FL in the simulation
for (const k of FLOORS) def('foot_' + k, 3, -29, (r) => { const x = buf(0.32); sole(x, r, 0.55); FLOOR[k](x, r); return x; });
def('fall', 3, -19, (r) => { const x = buf(0.6); modal(x, { g: 0.35, tc: 0.002, modes: [[214, 0.09, 1], [356, 0.05, 0.7]] }); tone(x, { f0: 118, f1: 50, d: 0.2, g: 0.8 }); tone(x, { t: 0.075 + r() * 0.02, f0: 96, f1: 46, d: 0.2, g: 0.5 }); for (const t of [0, 0.08]) { hiss(x, r, { t, len: 0.12, type: 'lp', f: [900, 260], env: pluck(0.002, 0.08), g: 0.3 }); cloth(x, r, t, 0.12, 0.13); } hiss(x, r, { t: 0.1, len: 0.35, f: [1700, 900], q: 0.6, env: pluck(0.04, 0.25), g: 0.06, am: flicker(r, 50, 0.7) }); return x; });

// ───────────────────────── objects: arriving ─────────────────────────
def('rise_stone', 3, -18, (r) => {
  const x = buf(0.95), T = 0.3; hiss(x, r, { len: 0.42, type: 'lp', f: [120, 420, 260], env: swell(0.42, 0.75, 1.4), g: 0.6, am: flicker(r, 31, 0.9) }); hiss(x, r, { len: 0.42, f: [700, 1300], q: 0.7, env: swell(0.42, 0.75), g: 0.16, am: flicker(r, 48, 0.95) });
  slab(x, r, T, 0.8, 0.85, 1.2); tone(x, { t: T, f0: 96, f1: 44, d: 0.32, g: 0.7 }); gravel(x, r, 16, T + 0.02, T + 0.45, 0.2); return drive(x, 1.3);
});
def('small_stone', 3, -23, (r) => { const x = buf(0.4); slab(x, r, 0.05, 0.5, 1.7, 0.7); hiss(x, r, { len: 0.12, f: [500, 1000], q: 0.7, env: swell(0.12, 0.5), g: 0.3, am: flicker(r, 50, 0.9) }); gravel(x, r, 7, 0.04, 0.24, 0.25); return x; });
def('rise_ice', 2, -19, (r) => { const x = buf(1.0), T = 0.36; scatter(r, 26, 0, T, 0.7, (t, u) => { shard(x, r, t, 0.05 + 0.13 * u * r(), 1800 + 1500 * u, 5200 + 3000 * u); cracks(x, r, 1, t, t + 0.004, 0.1 + 0.12 * u, 3000, 6500); }); hiss(x, r, { len: T, f: [900, 2600], q: 0.9, env: swell(T, 0.85), g: 0.16, am: flicker(r, 60, 0.8) }); glass(x, r, T, 0.36, 0.72, 1.4); slab(x, r, T, 0.45, 1.5, 0.8); tone(x, { t: T, f0: 120, f1: 60, d: 0.2, g: 0.45 }); return x; });
def('small_ice', 3, -24, (r) => { const x = buf(0.5); scatter(r, 9, 0, 0.3, 0.9, (t) => shard(x, r, t, 0.1 + 0.15 * r(), 2400, 7000)); hiss(x, r, { len: 0.25, f: [1800, 3600], q: 1, env: swell(0.25, 0.6), g: 0.1, am: flicker(r, 70, 0.8) }); return x; });
def('pour', 3, -21, (r) => { const x = buf(0.75); hiss(x, r, { len: 0.55, f: [600, 1500, 900], q: 0.8, env: swell(0.55, 0.35, 1.6), g: 0.4, am: flicker(r, 33, 0.5) }); hiss(x, r, { len: 0.5, f: [2800, 3800], q: 0.6, env: swell(0.5, 0.4), g: 0.12, am: flicker(r, 60, 0.7) }); scatter(r, 26, 0.04, 0.62, 1, (t) => bubble(x, t, span(r, 380, 1700), 0.16 * (0.3 + r()), 0.8)); return x; });
def('ignite', 3, -20, (r) => { const x = buf(0.75); hiss(x, r, { len: 0.06, type: 'lp', f: [2200, 500], env: pluck(0, 0.04), g: 0.45 }); hiss(x, r, { len: 0.6, f: [320, 1200, 520], q: 0.8, env: pluck(0.05, 0.5), g: 0.42, am: flicker(r, 20, 0.45) }); tone(x, { f0: 120, f1: 62, d: 0.18, g: 0.35 }); hiss(x, r, { len: 0.6, type: 'lp', f: [180, 360, 120], env: pluck(0.03, 0.5), g: 0.35, am: flicker(r, 14, 0.4) }); scatter(r, 13, 0.05, 0.6, 1.1, (t) => spark(x, r, t, span(r, 1700, 5200), 0.2 * r())); return x; });
def('whirl', 3, -23, (r) => { const x = buf(0.7); const am = (u) => 0.72 + 0.28 * Math.sin(6.283 * (5 * u + 5 * u * u)); hiss(x, r, { len: 0.68, f: [420, 1150, 640], q: 2.2, steep: 1, env: swell(0.68, 0.4), g: 0.5, am }); hiss(x, r, { len: 0.68, f: [1200, 2500, 1500], q: 2.4, steep: 1, env: swell(0.68, 0.45), g: 0.16, am }); return x; });
// ───────────────────────── objects: leaving ─────────────────────────
def('break_stone', 3, -14.5, (r) => { const x = buf(1.25); slab(x, r, 0, 0.7, 1.05, 0.9); slab(x, r, 0.022, 0.55, 1.42, 0.7); slab(x, r, 0.05 + r() * 0.02, 0.4, 0.82); cracks(x, r, 4, 0, 0.03, 0.3, 1200, 2600); tone(x, { f0: 105, f1: 43, d: 0.35, g: 0.6 }); gravel(x, r, 44, 0.03, 0.95, 0.42); return drive(x, 1.5); });
def('crumble', 2, -24, (r) => { const x = buf(1.0); gravel(x, r, 30, 0, 0.8, 0.4); hiss(x, r, { len: 0.7, type: 'lp', f: [420, 160], env: pluck(0.08, 0.6), g: 0.22, am: flicker(r, 30, 0.8) }); return x; });
def('shatter', 3, -15.5, (r) => { const x = buf(1.45); cracks(x, r, 8, 0, 0.06, 0.45, 2200, 5600); for (const [t, k] of [[0, 1], [0.014, 0.74], [0.037, 1.22]]) glass(x, r, t, 0.34, k * jit(r, 0.05), 1.3); modal(x, { g: 0.45, modes: [[262, 0.1, 1], [430, 0.08, 0.8]] }); scatter(r, 46, 0.04, 1.15, 1.6, (t, u) => shard(x, r, t, 0.2 * (1.05 - u) * (0.25 + r()), 2300, 8800)); return x; });
def('splash', 3, -19, (r) => { const x = buf(0.95); hiss(x, r, { len: 0.6, f: [1900, 900], q: 0.55, env: pluck(0.008, 0.36), g: 0.42, am: flicker(r, 45, 0.5) }); hiss(x, r, { t: 0.02, len: 0.75, f: [4200, 2200], q: 0.6, env: pluck(0.03, 0.55), g: 0.14, am: flicker(r, 75, 0.8) }); scatter(r, 34, 0.04, 0.8, 1.3, (t, u) => bubble(x, t, span(r, 420, 2400), 0.17 * (1.1 - u) * (0.3 + r()), 0.7)); return x; });
def('douse', 2, -22, (r) => { const x = buf(0.7); hiss(x, r, { len: 0.6, f: [1300, 320], q: 0.7, env: pluck(0.008, 0.36), g: 0.4, am: flicker(r, 18, 0.4) }); hiss(x, r, { len: 0.6, f: [5600, 3300], q: 0.7, env: pluck(0.02, 0.5), g: 0.1 }); scatter(r, 6, 0.05, 0.5, 1.2, (t) => spark(x, r, t, span(r, 1800, 4000), 0.1)); return x; });
def('puff', 3, -25, (r) => { const x = buf(0.5); hiss(x, r, { len: 0.46, f: [950, 420, 280], q: 1.6, steep: 1, env: swell(0.46, 0.18), g: 0.5 }); hiss(x, r, { len: 0.4, f: [2300, 1200], q: 1.4, env: swell(0.4, 0.2), g: 0.1 }); return x; });
def('steam', 3, -22, (r) => { const x = buf(1.3); hiss(x, r, { len: 1.2, f: [7000, 5200, 3400], q: 0.7, env: pluck(0.03, 1.05), g: 0.3, am: flicker(r, 26, 0.25) }); hiss(x, r, { len: 1.0, f: [1900, 900], q: 0.7, env: pluck(0.02, 0.7), g: 0.2 }); hiss(x, r, { len: 0.4, type: 'lp', f: [400, 160], env: pluck(0.02, 0.25), g: 0.09 }); return x; });

// ───────────────────────── chemistry and states ─────────────────────────
def('freeze', 3, -21, (r) => { const x = buf(0.95); scatter(r, 34, 0, 0.55, 0.75, (t, u) => { cracks(x, r, 1, t, t + 0.003, 0.12 + r() * 0.2, 3200, 7000); if (r() < 0.6) shard(x, r, t, 0.05 + 0.12 * r(), 2400 + 1200 * u, 5000 + 3500 * u); }); hiss(x, r, { len: 0.6, f: [1500, 4200], q: 1, env: swell(0.6, 0.7), g: 0.1, am: flicker(r, 80, 0.8) }); glass(x, r, 0.56, 0.12, 1.2, 1.6); return x; });
def('conduct', 2, -14.5, (r) => { const x = buf(0.65); hiss(x, r, { len: 0.02, type: 'hp', f: 1500, env: pluck(0, 0.01), g: 0.6 }); arc(x, r, 0, 0.5, 0.5, [3600, 5200, 2100]); for (const [k, g] of [[1, 0.07], [2, 0.08], [3, 0.06], [5, 0.04]]) tone(x, { f0: 108 * k, f1: 100 * k, a: 0.004, d: 0.42, g }); scatter(r, 12, 0.02, 0.45, 1.1, (t) => spark(x, r, t, span(r, 2200, 6000), 0.35 * r())); return drive(x, 1.5); });
def('st_wet', 3, -29, (r) => { const x = buf(0.5); scatter(r, 6, 0, 0.36, 1.1, (t) => bubble(x, t, span(r, 700, 1900), 0.4 * (0.4 + r()), 1)); return x; });
def('st_burn', 2, -23, (r) => { const x = buf(0.6); hiss(x, r, { len: 0.5, f: [500, 1500, 800], q: 0.8, env: pluck(0.03, 0.4), g: 0.4, am: flicker(r, 23, 0.5) }); scatter(r, 16, 0, 0.5, 1, (t) => spark(x, r, t, span(r, 1900, 5600), 0.3 * r())); return x; });
def('st_chill', 2, -28, (r) => { const x = buf(0.6); scatter(r, 10, 0, 0.4, 1, (t) => shard(x, r, t, 0.2 * (0.3 + r()), 3000, 7800)); return x; });
def('st_root', 2, -22, (r) => { const x = buf(0.55); slab(x, r, 0, 0.6, 1.2, 0.6); slab(x, r, 0.06, 0.45, 0.95, 0.6); hiss(x, r, { len: 0.25, f: [600, 1100], q: 0.9, env: swell(0.25, 0.4), g: 0.3, am: flicker(r, 44, 0.95) }); gravel(x, r, 9, 0.05, 0.35, 0.25); return x; });
def('st_slow', 2, -26, (r) => { const x = buf(0.75); tone(x, { f0: 210, f1: 92, sw: 0.7, a: 0.05, d: 0.7, g: 0.4 }); hiss(x, r, { len: 0.7, f: [800, 260], q: 2, env: swell(0.7, 0.2), g: 0.4 }); return x; });
def('stale', 1, -24, (r) => { const x = buf(1.2); modal(x, { g: 0.6, tc: 0.004, modes: [[97, 0.8, 1], [151, 0.6, 0.7], [233, 0.4, 0.4]] }); hiss(x, r, { t: 0.02, len: 1.0, f: [620, 250], q: 1.6, env: pluck(0.08, 0.8), g: 0.3 }); return drive(x, 1.4); });
def('breathUp', 2, -33, (r) => { const x = buf(0.55); hiss(x, r, { len: 0.38, f: [700, 1300], q: 1.8, env: swell(0.38, 0.8), g: 0.4 }); modal(x, { t: 0.3, g: 0.12, tc: 0.0006, modes: [[1480, 0.25, 1], [3100, 0.14, 0.3]] }); return x; });

// ───────────────────────── supers: about 0.8 s of gathering that stops dead, so the blow lands in a gap ─────────────────────────
const CHARGE = 0.84;
const climb = (u) => (u >= CHARGE ? 0 : (u / CHARGE) ** 1.8 * (u > CHARGE - 0.02 ? (CHARGE - u) / 0.02 : 1));
const charge = (id, make) => def('charge' + id, 1, -15.5, (r) => { const x = buf(1.1); tone(x, { f0: 92, f1: 46, d: 0.3, g: 0.35 }); make(x, r); return x; });
charge('E', (x, r) => { hiss(x, r, { len: CHARGE, type: 'lp', f: [90, 180, 420], env: climb, g: 0.6, am: flicker(r, 27, 0.8) }); scatter(r, 30, 0.05, CHARGE - 0.02, 0.62, (t, u) => pebble(x, r, t, 0.08 + 0.32 * u * r(), 260, 1800)); for (let i = 0; i < 5; i++) slab(x, r, CHARGE * (1 - 0.72 ** (i + 0.4)), 0.12 + i * 0.07, 0.9 + i * 0.07, 0.6); });
charge('W', (x, r) => { hiss(x, r, { len: CHARGE, f: [260, 700, 1900], q: 0.8, env: climb, g: 0.5, am: flicker(r, 20, 0.35) }); hiss(x, r, { len: CHARGE, type: 'lp', f: [110, 260], env: climb, g: 0.35 }); scatter(r, 60, 0.02, CHARGE - 0.02, 0.6, (t, u) => bubble(x, t, span(r, 260 + 500 * u, 900 + 1700 * u), 0.05 + 0.13 * u, 1)); });
charge('F', (x, r) => { hiss(x, r, { len: CHARGE, f: [180, 480, 1800], q: 0.8, env: climb, g: 0.5, am: flicker(r, 22, 0.4) }); hiss(x, r, { len: CHARGE, type: 'lp', f: [120, 300], env: climb, g: 0.45, am: flicker(r, 14, 0.4) }); scatter(r, 48, 0.04, CHARGE - 0.02, 0.55, (t, u) => spark(x, r, t, span(r, 1500, 5600), 0.05 + 0.3 * u * r())); });
charge('A', (x, r) => { const am = (u) => 0.66 + 0.34 * Math.sin(6.283 * (3 * u + 9 * u * u)); hiss(x, r, { len: CHARGE, f: [280, 720, 2100], q: 3, steep: 1, env: climb, g: 0.5, am }); hiss(x, r, { len: CHARGE, f: [1500, 900, 620], q: 3, steep: 1, env: climb, g: 0.28, am }); hiss(x, r, { len: CHARGE, type: 'hp', f: 5200, env: climb, g: 0.04, am }); });
def('release', 2, -13, (r) => { const x = buf(1.5); tone(x, { f0: 128, f1: 34, sw: 0.3, d: 1.1, g: 1 }); hiss(x, r, { len: 1.2, type: 'lp', f: [2600, 300, 90], env: pluck(0.001, 0.95), g: 0.45 }); hiss(x, r, { len: 0.5, f: [2400, 700], q: 0.6, env: pluck(0.002, 0.3), g: 0.25 }); return drive(x, 1.7); });

// ───────────────────────── the held breath ─────────────────────────
// Noise through the mouth's own resonances. In: bright, rising, ends as the throat closes. Out: darker, falling, unhurried.
const mouth = (x, r, L, env, bend, open) => { const am = flicker(r, 7, 0.16); for (const [f, q, g] of [[470, 2.2, 0.5 * (1.4 - open)], [980, 2.4, 0.4], [1650, 3, 0.3 * open], [2850, 3.2, 0.2 * open], [5200, 1.2, 0.05 * open]]) hiss(x, r, { len: L, f: [f, f * bend], q: q * 0.8, steep: 1, env, g, am }); };
def('inhale', 4, -31, (r) => { const L = 0.95 + r() * 0.25, x = buf(L + 0.02), p = 0.7 + r() * 0.08; mouth(x, r, L, (u) => { const v = u / L; return v >= 1 ? 0 : v < p ? (v / p) ** 1.5 : (0.5 + 0.5 * Math.cos((Math.PI * (v - p)) / (1 - p))); }, 1.2 + r() * 0.1, 1); return x; });
def('exhale', 4, -29, (r) => { const L = 1.15 + r() * 0.35, x = buf(L + 0.02); mouth(x, r, L, (u) => { const v = u / L; return v >= 1 ? 0 : Math.min(1, u / 0.045) * (1 - v) ** 1.7; }, 0.72, 0.72); hiss(x, r, { len: L * 0.7, type: 'lp', f: [330, 170], env: swell(L * 0.7, 0.12), g: 0.25 }); return x; });
def('pulse', 1, -34, () => { const x = buf(0.7); tone(x, { f0: 88, f1: 58, sw: 0.12, a: 0.014, d: 0.5, g: 0.8 }); return drive(x, 1.6); });

// ───────────────────────── interface ─────────────────────────
const tap = (x, r, t, g, k = 1) => modal(x, { t, g, tc: 0.0002, modes: [[1180 * k, 0.03, 0.6], [1930 * k, 0.022, 1], [3320 * k, 0.012, 0.4]] });
def('ui_hover', 3, -38, (r) => { const x = buf(0.05); tap(x, r, 0, 0.4, jit(r, 0.05)); return x; });
def('ui_tick', 3, -37, (r) => { const x = buf(0.04); tap(x, r, 0, 0.4, 1.3 * jit(r, 0.04)); return x; });
def('ui_select', 2, -28, (r) => { const x = buf(0.16); wood(x, r, 0, 0.5, 1.12); tap(x, r, 0.028, 0.14, 0.9); tone(x, { f0: 230, f1: 165, d: 0.06, g: 0.25 }); return x; });
def('ui_back', 1, -30, (r) => { const x = buf(0.16); wood(x, r, 0, 0.5, 0.82); return x; });
def('ui_commit', 2, -19.5, (r) => { // a carved seal pressed through paper onto wood
  const x = buf(0.75); hiss(x, r, { len: 0.06, f: [2600, 1500], q: 0.6, env: swell(0.06, 0.7), g: 0.1 }); const t = 0.045;
  modal(x, { t, g: 0.9, tc: 0.0011, modes: [[148, 0.24, 1], [263, 0.17, 0.8], [471, 0.1, 0.6], [902, 0.05, 0.4], [1610, 0.03, 0.2]] }); tone(x, { t, f0: 118, f1: 66, d: 0.2, g: 0.6 });
  hiss(x, r, { t, len: 0.07, f: [1500, 800], q: 0.6, env: pluck(0, 0.04), g: 0.22 }); modal(x, { t: t + 0.004, g: 0.05, modes: [[1735, 0.6, 1], [1741, 0.55, 0.7], [4460, 0.3, 0.4]] }); hiss(x, r, { t: t + 0.05, len: 0.16, f: [2300, 3300], q: 0.7, env: pluck(0.03, 0.1), g: 0.025, am: flicker(r, 50, 0.8) }); return x;
});
def('ui_turn', 2, -28, (r) => { const x = buf(0.9); modal(x, { g: 0.5, tc: 0.0012, modes: [[655, 0.75, 1], [658.5, 0.7, 0.8], [1790, 0.35, 0.4], [3480, 0.16, 0.15]] }); tap(x, r, 0, 0.12); return x; });
// the reveal: two boards rush in, meet, and the weaker one gives
def('ui_whoosh', 2, -25, (r) => { const x = buf(0.3); hiss(x, r, { len: 0.17, f: [500, 2600], q: 0.8, env: (u) => (u < 0.13 ? (u / 0.13) ** 2 : Math.max(0, 1 - (u - 0.13) / 0.04)), g: 0.5 }); return x; });
def('ui_clash', 3, -13, (r) => { const x = buf(0.85); tone(x, { f0: 150, f1: 48, sw: 0.09, d: 0.34, g: 0.9 }); wood(x, r, 0, 0.7, 0.72); wood(x, r, 0.012, 0.45, 0.95); modal(x, { g: 0.12, tc: 0.0004, modes: [[1210 * jit(r, 0.02), 0.42, 1], [1874, 0.3, 0.7], [3120, 0.18, 0.4]] }); hiss(x, r, { len: 0.09, f: [2400, 900], q: 0.6, env: pluck(0, 0.05), g: 0.3 }); return drive(x, 1.6); });
def('ui_crack', 2, -15, (r) => { const x = buf(0.6); cracks(x, r, 7, 0, 0.11, 0.6, 1500, 4800); wood(x, r, 0, 0.6, 0.6); tone(x, { f0: 96, f1: 52, d: 0.2, g: 0.5 }); scatter(r, 12, 0.05, 0.36, 1.4, (t, u) => pebble(x, r, t, 0.2 * (1.05 - u), 500, 2200)); return drive(x, 1.4); });
def('ui_stamp', 3, -16.5, (r) => { const x = buf(0.5); tone(x, { f0: 172, f1: 74, sw: 0.05, d: 0.2, g: 0.85 }); wood(x, r, 0, 0.5, 0.86); hiss(x, r, { len: 0.05, f: [1700, 900], q: 0.6, env: pluck(0, 0.03), g: 0.3 }); return drive(x, 1.4); });
// you read them right: the stamp, and two clear notes above it
def('ui_called', 2, -13.5, (r, v) => { const x = buf(1.3); tone(x, { f0: 172, f1: 74, sw: 0.05, d: 0.2, g: 0.6 }); wood(x, r, 0, 0.3, 0.9); for (const [t, f, g] of [[0.015, 784, 0.5], [0.085, 1174.7 * (v ? 1.1225 : 1), 0.62]]) modal(x, { t, g, tc: 0.0006, modes: [[f, 0.5, 1], [f * 2.01, 0.3, 0.35], [f * 3.02, 0.16, 0.2], [f * 5.4, 0.06, 0.12]] }); return x; });
def('ui_round', 2, -17, (r) => { const x = buf(1.5); skinned(x, r); modal(x, { t: 0.004, g: 0.12, tc: 0.0007, modes: [[392, 0.9, 1], [588, 0.7, 0.7], [1180, 0.4, 0.4]] }); return drive(x, 1.3); });
function skinned(x, r) { tone(x, { f0: 116, f1: 58, sw: 0.06, a: 0.0015, d: 0.8, g: 0.9 }); modal(x, { g: 0.5, tc: 0.0013, modes: [[95, 0.42, 1], [128, 0.3, 0.8], [211, 0.2, 0.4]] }); hiss(x, r, { len: 0.05, type: 'lp', f: [1100, 300], env: pluck(0.0008, 0.03), g: 0.3 }); }
def('ui_error', 1, -25, (r) => { const x = buf(0.32); for (const t of [0, 0.095]) { modal(x, { t, g: 0.7, tc: 0.0014, modes: [[176, 0.1, 1], [251, 0.08, 0.8], [612, 0.03, 0.3]] }); hiss(x, r, { t, len: 0.03, type: 'lp', f: 700, env: pluck(0, 0.02), g: 0.2 }); } return x; });

// ───────────────────────── percussion for the music ─────────────────────────
const skin = (x, r, t, g, f, d, hard) => { tone(x, { t, f0: f * (1.35 + hard * 0.25), f1: f, sw: 0.05, a: 0.0015, d, g }); modal(x, { t, g: g * 0.75, tc: 0.0017 - hard * 0.0011, modes: [[f * 1.594, d * 0.55, 1], [f * 2.136, d * 0.4, 0.8], [f * 2.653, d * 0.3, 0.5], [f * 3.6, d * 0.2, 0.35], [f * 5.1, d * 0.12, 0.22]] }); hiss(x, r, { t, len: 0.05, type: 'lp', f: [500 + hard * 1600, 300], env: pluck(0.0008, 0.03), g: g * (0.12 + hard * 0.18) }); };
def('m_drum', 3, -21, (r, v) => { const x = buf(1.2); skin(x, r, 0, 0.8, 63 * jit(r, 0.015), 0.95, 0.3 + v * 0.3); return drive(x, 1.4); });
def('m_mute', 2, -24, (r) => { const x = buf(0.4); skin(x, r, 0, 0.8, 84 * jit(r, 0.02), 0.24, 0.35); return drive(x, 1.3); });
def('m_rim', 3, -27, (r) => { const x = buf(0.2); modal(x, { g: 0.7, tc: 0.0002, modes: [[523 * jit(r, 0.02), 0.075, 0.8], [1148, 0.055, 1], [1764, 0.04, 0.7], [2890, 0.02, 0.4]] }); tone(x, { f0: 200, f1: 150, d: 0.05, g: 0.2 }); return x; });
def('m_woodA', 2, -28, (r) => { const x = buf(0.22); modal(x, { g: 0.7, tc: 0.0005, modes: [[683 * jit(r, 0.008), 0.11, 1], [1835, 0.045, 0.35], [3105, 0.02, 0.15]] }); return x; });
def('m_woodB', 2, -28.5, (r) => { const x = buf(0.22); modal(x, { g: 0.7, tc: 0.0005, modes: [[497 * jit(r, 0.008), 0.13, 1], [1377, 0.05, 0.4], [2560, 0.02, 0.15]] }); return x; });
def('m_metal', 2, -29, (r, v) => { const x = buf(2.4); const m = []; for (let i = 0; i < 18; i++) { const f = span(r, 340, 5200); m.push([f, clampD(1.9 * (500 / f) ** 0.45), 0.4 + r() * 0.6]); } modal(x, { g: 0.2, tc: v ? 0.0009 : 0.0005, modes: m }); return x; });
def('m_tap', 4, -34, (r) => { const x = buf(0.12); modal(x, { g: 0.6, tc: 0.0008, modes: [[212 * jit(r, 0.05), 0.06, 1], [388, 0.045, 0.8], [905, 0.02, 0.4]] }); hiss(x, r, { len: 0.03, f: 1500, q: 0.8, env: pluck(0.0005, 0.016), g: 0.16 }); return x; });
def('m_seed', 3, -37, (r) => { const x = buf(0.13); scatter(r, 12, 0, 0.055, 0.8, (t) => hiss(x, r, { t, len: 0.02, f: span(r, 4200, 7600), q: 2, env: pluck(0.0005, 0.012), g: 0.3 * r() })); return x; });
function clampD(d) { return Math.min(2.2, Math.max(0.25, d)); }
def('win', 1, -14, (r) => { const x = buf(3.0); [0, 0.26, 0.46, 0.6, 0.7].forEach((t, i) => skin(x, r, t, 0.35 + i * 0.07, 70, 0.4, 0.5)); skin(x, r, 0.92, 1, 60, 1.4, 0.8); skin(x, r, 0.93, 0.5, 91, 0.8, 0.8); const m = []; for (let i = 0; i < 16; i++) { const f = span(r, 420, 4600); m.push([f, clampD(2 * (600 / f) ** 0.4), 0.5 + r() * 0.5]); } modal(x, { t: 0.92, g: 0.055, tc: 0.0004, modes: m }); return drive(x, 1.4); });
def('lose', 1, -19, (r) => { const x = buf(3.0); skin(x, r, 0, 0.8, 56, 1.1, 0.15); skin(x, r, 0.95, 0.5, 52, 1.4, 0.05); hiss(x, r, { t: 1.1, len: 1.7, f: [620, 260], q: 1.6, env: swell(1.7, 0.16), g: 0.09 }); return drive(x, 1.3); });

// ───────────────────────── distant voices of the stages (played far, mostly through the reverb) ─────────────────────────
def('far_stone', 3, -30, (r) => { const x = buf(1.6); const n = 1 + Math.floor(r() * 3); for (let i = 0; i < n; i++) slab(x, r, i * (0.16 + r() * 0.12), 0.7 - i * 0.2, 1.1 + i * 0.16, 1.1); scatter(r, 14, 0.15, 1.3, 1.4, (t, u) => pebble(x, r, t, 0.12 * (1 - u), 500, 1500)); return x; });
def('far_bell', 3, -31, (r, v) => { const x = buf(3.4); [0, 0.55 + r() * 0.5, 1.5 + r() * 0.4].slice(0, 1 + v).forEach((t, i) => modal(x, { t, g: 0.6 / (1 + i * 0.7), tc: 0.0007, modes: [[262, 2.6, 0.5], [541, 2.1, 0.9], [547, 2.0, 0.6], [823, 1.4, 0.5], [1310, 0.9, 0.35], [1955, 0.6, 0.18]] })); return x; });
def('far_tick', 4, -33, (r) => { const x = buf(0.9); let t = 0; for (let i = 0; i < 2 + r() * 4; i++) { const f = span(r, 1500, 3700); modal(x, { t, g: 0.6 * (0.4 + r() * 0.6), tc: 0.00015, modes: [[f, 0.13, 1], [f * 1.483, 0.1, 0.6], [f * 2.71, 0.05, 0.3]] }); t += 0.05 + r() * 0.22; } return x; });
def('far_cloth', 3, -32, (r) => { const x = buf(1.5), hz = 9 + r() * 4, L = 1.2 + r() * 0.25; hiss(x, r, { len: L, f: [500, 1000, 620], q: 0.8, env: swell(L, 0.35), g: 0.5, am: (u) => { const p = (u * hz * (1 + 0.2 * u)) % 1; return p < 0.3 ? 1.5 * (1 - p / 0.3) + 0.15 : 0.15; } }); return x; });

// ───────────────────────── endless beds (stereo, seamless) ─────────────────────────
const LOOPS = {
  pink: (r) => { const x = buf(6.4); let a = 0, b = 0, c = 0; for (let i = 0; i < x.length; i++) { const w = r() * 2 - 1; a = 0.99765 * a + w * 0.099046; b = 0.963 * b + w * 0.2965164; c = 0.57 * c + w * 1.0526913; x[i] = (a + b + c + w * 0.1848) * 0.12; } return x; },
  brown: (r) => { const x = buf(7.7); let a = 0; for (let i = 0; i < x.length; i++) { a = a * 0.9975 + (r() * 2 - 1) * 0.05; x[i] = a; } return x; },
  crackle: (r) => { const x = buf(6.9); scatter(r, 70, 0, 6.6, 1, (t) => spark(x, r, t, span(r, 1100, 5200), 0.7 * r() ** 2.2)); return x; },
  drops: (r) => { const x = buf(5.3); scatter(r, 120, 0, 5, 1, (t) => bubble(x, t, span(r, 360, 1900), 0.4 * r() ** 1.6, 0.8)); return x; },
};
export const loopNames = Object.keys(LOOPS);
/** two decorrelated channels */
export function bakeLoop(name) { const k = loopNames.indexOf(name) + 1; return [0, 1].map((c) => seam(LOOPS[name](prng(k * 7717 + c * 131)), 0.25)); }

/** stereo noise tail for the shared reverb: early reflections, then a decay that darkens with time */
export function bakeRoom(sec = 1.7) {
  return [0, 1].map((c) => {
    const r = prng(9001 + c * 77), x = buf(sec), pre = Math.floor(0.011 * SR); let l = 0;
    for (let i = pre; i < x.length; i++) { const u = (i - pre) / (x.length - pre), a = 0.62 * Math.exp(-3.2 * u) + 0.06; l += a * ((r() * 2 - 1) - l); x[i] = l * Math.exp(-6.2 * u) * Math.min(1, (i - pre) / 900); }
    for (let k = 0; k < 7; k++) x[Math.floor((0.007 + 0.052 * r() ** 1.3) * SR)] += (r() < 0.5 ? -1 : 1) * (0.5 - k * 0.05);
    let e = 0; for (const v of x) e += v * v; e = 1 / Math.sqrt(e); for (let i = 0; i < x.length; i++) x[i] *= e; return x;
  });
}

export const NAMES = Object.keys(R);
export const variants = (name) => (R[name] ? R[name].n : 0);
/** -> { data, peak } where peak is the time of the loudest moment in seconds */
export function bake(name, v) {
  const d = R[name]; let h = 2166136261; for (let i = 0; i < name.length; i++) h = Math.imul(h ^ name.charCodeAt(i), 16777619);
  const data = finish(d.make(prng(h + v * 1013), v), d.db); return { data, peak: peakTime(data) };
}
