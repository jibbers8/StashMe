// Percussion written by a seed. One sixteenth is exactly 10 simulation ticks (90 bpm), and the transport only runs while
// the fight runs: planning holds it like a breath. So the finished replay, with the thinking cut out, is one unbroken piece.
import { prng } from './dsp.js';

export const STEP = 10 / 60, BAR = 16;
// sixteen sixteenths cut into uneven groups; the group heads are where weight falls
const CUTS = [[3, 3, 4, 3, 3], [3, 5, 3, 5], [5, 3, 5, 3], [3, 3, 2, 3, 5], [6, 4, 6], [4, 3, 3, 2, 4], [5, 5, 3, 3], [3, 4, 3, 6]];
const pick = (r, a) => a[Math.floor(r() * a.length)];
/** k hits spread as evenly as 16 steps allow, turned by rot */
const spread = (k, rot) => Array.from({ length: BAR }, (_, i) => ((i + rot) * k) % BAR < k);

/**
 * A four-bar phrase: bars[b][step] = [[voice, velocity, layer], ...]. layer is the intensity (0..1) from which the note
 * is allowed to sound, so raising the intensity uncovers more of the same idea instead of switching to another one.
 */
export function phrase(seed) {
  const r = prng(seed), cut = pick(r, CUTS), alt = pick(r, CUTS);
  const heads = (c) => { const h = []; let s = 0; for (const n of c) { h.push(s); s += n; } return h; };
  const wood = spread(pick(r, [5, 7, 9]), Math.floor(r() * BAR)), high = spread(pick(r, [3, 5]), Math.floor(r() * BAR)), rimShift = pick(r, [-1, 1, 2]);
  const second = 1 + Math.floor(r() * (cut.length - 1)), rest = r() < 0.6;
  return [0, 1, 2, 3].map((b) => {
    const h = heads(b === 2 ? alt : cut), out = Array.from({ length: BAR }, () => []);
    h.forEach((s, i) => {
      if (i === 0) { if (b !== 3 || !rest) out[s].push(['m_drum', b % 2 ? 0.8 : 1, 0]); }
      else if (i === second && b % 2) out[s].push(['m_drum', 0.62, 0.12]);
      else out[s].push(['m_mute', 0.55 + r() * 0.25, 0.42 + r() * 0.2]);
      if (i) { const q = (s + rimShift + BAR) % BAR; out[q].push(['m_rim', 0.6 + r() * 0.4, 0.38 + 0.12 * (i % 2)]); }
    });
    for (let s = 0; s < BAR; s++) {
      if (wood[s] && !(b === 3 && s > 11)) out[s].push([high[s] ? 'm_woodA' : 'm_woodB', h.includes(s) ? 0.95 : 0.55 + r() * 0.2, 0.2 + (s % 4 === 3 ? 0.12 : 0)]);
      if (!h.includes(s) && r() < 0.55) out[s].push(['m_tap', 0.35 + r() * 0.5, 0.58 + r() * 0.15]);
      if (s % 2 === 0) out[s].push(['m_seed', s % 8 === 4 ? 1 : 0.45 + r() * 0.2, 0.5 + (s % 4 ? 0.2 : 0)]);
    }
    if (b === 0) out[0].push(['m_metal', 0.8, 0.05]); if (b === 2) out[h[h.length - 1]].push(['m_metal', 0.5, 0.3]);
    if (b === 3) for (const s of [13, 14, 15]) out[s].push([s === 15 ? 'm_mute' : 'm_tap', 0.6 + (s - 13) * 0.2, 0.72]); // a run back to the top
    return out;
  });
}

/** note(name, velocity, time, pan) is supplied by the runtime */
export function createMusic(note, seed) {
  let ph = null, n = 0, pos = 0, next = 0, on = false, held = false, want = 0.15, lvl = 0.15, accent = 0; const r = prng(seed ^ 0x3c6e);
  const PAN = { m_drum: 0, m_mute: -0.12, m_rim: 0.28, m_woodA: -0.34, m_woodB: 0.38, m_metal: 0.1, m_tap: -0.2, m_seed: 0.3 };
  return {
    start(t) { if (!on) { on = true; pos = 0; next = t + 0.35; ph = phrase(seed + n * 977); } },
    stop() { on = false; }, get playing() { return on; },
    want(v) { want = v; },
    hold() { held = true; accent = 0; },
    /** time moves again: carry on from the next eighth, starting now. strong marks the moment with the large drum. */
    release(t, strong) { if (!held) return; held = false; pos += pos & 1; next = t + 0.015; if (on && strong) accent = Math.max(accent, 0.75); },
    /** a heavy blow is answered by the drums, on the grid rather than on top of the blow */
    answer(v) { if (lvl > 0.25) accent = Math.max(accent, v); },
    pump(now, ahead) {
      if (!on || held) return;
      if (next < now - 0.1) next = now + 0.02; // the page slept: pick up from here instead of rushing to catch up
      while (next < now + ahead) {
        if (pos % 8 === 0) lvl += (want - lvl) * (want > lvl ? 0.85 : 0.5); // layers only come and go on the half bar
        const bar = Math.floor(pos / BAR) % 4, s = pos % BAR, loose = () => (r() - 0.5) * 0.007;
        if (accent && pos % 2 === 0) { note('m_drum', accent, next, 0); if (accent > 0.9) note('m_metal', 0.6, next, 0.1); accent = 0; }
        for (const [v, g, layer] of ph[bar][s]) if (lvl >= layer) note(v, g * (0.72 + 0.28 * Math.min(1, (lvl - layer) * 3 + 0.3)) * (0.9 + r() * 0.2), next + 0.004 + loose(), PAN[v]);
        next += STEP; if (++pos % (BAR * 8) === 0) ph = phrase(seed + ++n * 977); // same clock, a new thought every eight bars
      }
    },
  };
}
