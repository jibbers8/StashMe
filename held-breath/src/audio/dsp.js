// Small offline synthesis kit. Every sound in the game is written into a Float32Array by these functions while the
// game runs (nothing is loaded), then played back as an AudioBuffer. Baking once and replaying keeps the live graph tiny:
// a hit with forty pebbles in its tail costs the same two nodes as a click. Pure JS, so it also runs in node for tests.
export const SR = 44100;
const TAU = Math.PI * 2, BLOCK = 32; // filters and envelopes are updated every BLOCK samples

/** seeded random in [0,1) */
export function prng(seed) {
  let a = seed | 0;
  return () => { a = (a + 0x6d2b79f5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
export const buf = (sec) => new Float32Array(Math.ceil(sec * SR));
export const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);
const clampF = (f) => clamp(f, 15, SR * 0.45);

/** Decaying sine that glides from f0 to f1. d = seconds to -60 dB. */
export function tone(out, { t = 0, f0, f1 = f0, sw = 0.1, a = 0.001, d = 0.3, g = 1 }) {
  const i0 = Math.round(t * SR), n = Math.min(out.length - i0, Math.ceil((a + d * 1.1) * SR));
  const kf = Math.exp(-3 / (sw * SR)), ke = Math.exp(-6.9 / (d * SR)), an = Math.max(1, a * SR);
  let df = f0 - f1, e = g, ph = 0;
  for (let i = 0; i < n; i++) {
    out[i0 + i] += Math.sin(ph) * e * (i < an ? i / an : 1);
    ph += (TAU * (f1 + df)) / SR; df *= kf; if (i >= an) e *= ke;
  }
}

/** Envelope shapes for hiss(): u is time in seconds. */
export const pluck = (a, d, hold = 0) => (u) => (u < a ? u / a : u < a + hold ? 1 : Math.exp((-6.9 * (u - a - hold)) / d));
/** a swell that peaks at fraction p of its length L: the shape of something passing by */
export const swell = (L, p = 0.55, k = 2) => (u) => { const x = u / L; if (x <= 0 || x >= 1) return 0; const y = x < p ? x / p : (1 - x) / (1 - p); return (0.5 - 0.5 * Math.cos(Math.PI * y)) ** (k / 2); };
/** random flicker around 1, rate in Hz: turns steady noise into fire, water or cloth */
export function flicker(r, rate, depth) {
  const pts = Array.from({ length: 256 }, () => 1 - depth + r() * depth * 2);
  return (u) => { const x = u * rate, i = Math.floor(x), f = x - i, s = f * f * (3 - 2 * f); return pts[i & 255] * (1 - s) + pts[(i + 1) & 255] * s; };
}

/**
 * Filtered noise. f: list of cutoff frequencies, visited evenly over len on a log scale. g is close to the RMS level at the
 * envelope's peak whatever the filter does, because the gain follows the bandwidth. steep doubles the filter for a cleaner,
 * more hollow band.
 */
export function hiss(out, r, { t = 0, len = 0.3, type = 'bp', f, q = 0.7, env, g = 1, am, steep = 0 }) {
  const i0 = Math.round(t * SR), n = Math.min(out.length - i0, Math.ceil(len * SR)); if (n <= 0) return;
  const F = Array.isArray(f) ? f : [f], seg = F.length - 1;
  let z1 = 0, z2 = 0, z3 = 0, z4 = 0, amp = env(0) * (am ? am(0) : 1), a1, a2, a3, k = 1 / q, comp = 1;
  for (let i = 0; i < n; i += BLOCK) {
    const u = i / SR, x = seg ? (i / n) * seg : 0, j = Math.min(seg, Math.floor(x));
    const fc = clampF(j < seg ? F[j] * (F[j + 1] / F[j]) ** (x - j) : F[j]);
    const w = Math.tan((Math.PI * fc) / SR); a1 = 1 / (1 + w * (w + k)); a2 = w * a1; a3 = w * a2;
    const bw = type === 'bp' ? (fc / q) * 1.57 : type === 'lp' ? fc * 1.2 : SR / 2 - fc;
    comp = g * 1.73 * Math.sqrt(SR / 2 / clamp(steep ? bw * 0.5 : bw, 30, SR / 2));
    const next = env(u + BLOCK / SR) * (am ? am(u + BLOCK / SR) : 1), m = Math.min(BLOCK, n - i), da = (next - amp) / BLOCK;
    for (let b = 0; b < m; b++) {
      const v0 = r() * 2 - 1, v3 = v0 - z2, v1 = a1 * z1 + a2 * v3, v2 = z2 + a2 * z1 + a3 * v3;
      z1 = 2 * v1 - z1; z2 = 2 * v2 - z2;
      let y = type === 'bp' ? k * v1 : type === 'lp' ? v2 : v0 - k * v1 - v2;
      if (steep) { const w3 = y - z4, w1 = a1 * z3 + a2 * w3, w2 = z4 + a2 * z3 + a3 * w3; z3 = 2 * w1 - z3; z4 = 2 * w2 - z4; y = type === 'bp' ? k * w1 : type === 'lp' ? w2 : y - k * w1 - w2; }
      out[i0 + i + b] += y * comp * amp; amp += da;
    }
    amp = next;
  }
}

/**
 * A struck solid: a sum of ringing modes [freq, seconds to -60 dB, gain]. tc is the contact time of the striker; a longer
 * contact (palm, cloth, padded beater) swallows the high modes just as it does in life.
 */
export function modal(out, { t = 0, g = 1, tc = 0.0006, modes }) {
  const i0 = Math.round(t * SR);
  for (const [f, d, mg] of modes) {
    if (f > SR * 0.45) continue;
    const x = 2 * f * tc, soft = Math.abs(x - 1) < 0.02 ? 0.785 : Math.abs(Math.cos((Math.PI * x) / 2) / (1 - x * x));
    const w = (TAU * f) / SR, R = Math.exp(-6.9 / (d * SR)), c = 2 * R * Math.cos(w), rr = R * R;
    const n = Math.min(out.length - i0, Math.ceil(d * 1.15 * SR));
    let y1 = 0, y2 = -Math.sin(w) * g * mg * Math.max(soft, 0.02) / R; // starts at zero crossing: no click
    for (let i = 0; i < n; i++) { const y = c * y1 - rr * y2; out[i0 + i] += y; y2 = y1; y1 = y; }
  }
}
/** air bubble in water: a short sine that rises as it nears the surface; small ones are high and die fast */
export function bubble(out, t, f, g, rise = 0.6) {
  const rad = 3 / f, dec = 0.13 / rad + 0.0072 * rad ** -1.5, i0 = Math.round(t * SR), n = Math.min(out.length - i0, Math.ceil((5 / dec) * SR));
  let ph = 0, e = g; const ke = Math.exp(-dec / SR), df = (TAU * f) / SR, up = (rise * 0.3 * dec) / SR;
  for (let i = 0; i < n; i++) { out[i0 + i] += Math.sin(ph) * e * (i < 40 ? i / 40 : 1); ph += df * (1 + up * i); e *= ke; }
}
/** one dry spark or snap */
export const spark = (out, r, t, f, g) => modal(out, { t, g, tc: 0.00005, modes: [[f, 0.012 + r() * 0.02, 1], [f * (1.5 + r() * 0.6), 0.008, 0.6]] });

/** n moments between t0 and t1; bias > 1 crowds them toward the start, < 1 toward the end */
export function scatter(r, n, t0, t1, bias, fn) { for (let i = 0; i < n; i++) { const u = ((i + r()) / n) ** bias; fn(t0 + (t1 - t0) * u, u, i); } }
export const jit = (r, amt) => 1 + (r() * 2 - 1) * amt;
export const span = (r, a, b) => a * (b / a) ** r(); // log-uniform

/** soft saturation: gives low thumps harmonics that small speakers can reproduce */
export function drive(out, k) { let p = 0; for (const v of out) p = Math.max(p, Math.abs(v)); if (!p) return out; const n = 1 / Math.tanh(k); for (let i = 0; i < out.length; i++) out[i] = Math.tanh((out[i] / p) * k) * n * p; return out; }

/** ear-weighted loudness of the loudest 40 ms, in dB. The weighting is a cheap cousin of K-weighting. */
export function loud(x, from = 0) {
  let l = 0, h = 0, hp = 0, best = 0, acc = 0; const W = Math.floor(SR * 0.02), a = 1 - Math.exp((-TAU * 95) / SR), b = 1 - Math.exp((-TAU * 1600) / SR); let prev = 0, c = 0;
  for (let i = from; i < x.length; i++) {
    l += a * (x[i] - l); hp = x[i] - l; h += b * (hp - h); const y = hp + 0.55 * (hp - h); acc += y * y;
    if (++c === W) { best = Math.max(best, prev + acc); prev = acc; acc = 0; c = 0; }
  }
  return 10 * Math.log10(Math.max(best, prev + acc) / (2 * W) + 1e-12);
}
/** remove DC, trim and fade the tail, then set loudness to db (never letting a peak pass 0.98) */
export function finish(x, db) {
  let l = 0; const a = 1 - Math.exp((-TAU * 22) / SR); for (let i = 0; i < x.length; i++) { l += a * (x[i] - l); x[i] -= l; }
  let peak = 0, end = x.length; for (const v of x) peak = Math.max(peak, Math.abs(v));
  while (end > 512 && Math.abs(x[end - 1]) < peak * 0.0006) end--;
  x = x.slice(0, end); const F = Math.min(end >> 2, Math.floor(SR * 0.03)); for (let i = 0; i < F; i++) x[end - 1 - i] *= i / F;
  let k = 10 ** ((db - loud(x)) / 20); if (peak * k > 0.98) k = 0.98 / peak; for (let i = 0; i < end; i++) x[i] *= k;
  return x;
}
/** time of the loudest moment, so a whoosh can be placed to peak exactly when a move becomes dangerous */
export function peakTime(x) {
  const W = Math.floor(SR * 0.02); let best = 0, at = 0;
  for (let i = 0; i + W < x.length; i += W >> 1) { let e = 0; for (let j = i; j < i + W; j += 2) e += x[j] * x[j]; if (e > best) { best = e; at = i + W / 2; } }
  return at / SR;
}
/** make the end flow into the beginning */
export function seam(x, sec) {
  const n = Math.floor(sec * SR), L = x.length - n, y = x.slice(0, L);
  for (let i = 0; i < n; i++) { const u = i / n; y[i] = x[i] * Math.sqrt(u) + x[L + i] * Math.sqrt(1 - u); }
  return y;
}
