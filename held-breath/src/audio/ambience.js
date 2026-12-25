// Four places. Each is a couple of endless noise beds shaped by slow random weather, plus rare distant one-shots.
// api: { ctx, loop(name, chan?), out, shot(name, gain, pan, rate), rnd }

const near = (r, a, b) => a + (b - a) * r();

/** noise loop -> filter -> gain. go() glides level and cutoff together, which is what makes wind sound like it moves */
function band(A, loop, type, f, q, g, rate = 1) {
  const src = A.loop(loop, rate), fl = A.ctx.createBiquadFilter(), gn = A.ctx.createGain();
  fl.type = type; fl.frequency.value = f; fl.Q.value = q; gn.gain.value = g; src.connect(fl); fl.connect(gn); gn.connect(A.out);
  return { src, nodes: [fl, gn], go(t, level, cut, tc) { gn.gain.setTargetAtTime(level, t, tc); if (cut) fl.frequency.setTargetAtTime(cut, t, tc); } };
}
const every = (a, b, fn) => ({ next: null, a, b, fn });

const PLACES = [
  // 0 quarry: dry wind across stone, something settling far off
  (A) => {
    const low = band(A, 'pink', 'bandpass', 340, 0.8, 0.14, 0.9), dust = band(A, 'pink', 'highpass', 2600, 0.5, 0.022, 1.13);
    return { bands: [low, dust], jobs: [
      every(2.2, 5.5, (t, r) => { const w = r(); low.go(t, 0.08 + 0.16 * w, 250 + 330 * w, 1.6); dust.go(t + 0.4, 0.008 + 0.04 * w * w, 0, 1.4); }),
      every(6, 16, (t, r) => A.shot('far_stone', near(r, 0.35, 0.9), near(r, -0.9, 0.9), near(r, 0.7, 1.1), t)),
    ] };
  },
  // 1 tidal shelf: waves arrive, break, and drag back; a bell buoy somewhere past them
  (A) => {
    const swellB = band(A, 'brown', 'lowpass', 300, 0.4, 0.025, 1), surf = band(A, 'pink', 'lowpass', 700, 0.3, 0.02, 0.95), foam = band(A, 'pink', 'highpass', 3200, 0.4, 0.004, 1.1);
    return { bands: [swellB, surf, foam], jobs: [
      every(8.5, 12.5, (t, r) => { const w = 0.55 + 0.45 * r(); swellB.go(t, 0.042 * w, 420, 1.5); surf.go(t + 1.1, 0.085 * w, 1900, 0.9); foam.go(t + 2.3, 0.03 * w, 3000, 0.5); swellB.go(t + 3, 0.018, 220, 1.8); surf.go(t + 3.1, 0.022, 600, 1.5); foam.go(t + 3.5, 0.003, 4600, 1.5); }),
      every(9, 24, (t, r) => A.shot('far_bell', near(r, 0.3, 0.7), near(r, 0.35, 0.85), near(r, 0.97, 1), t)),
    ] };
  },
  // 2 kiln yard: a bed of coals, iron cooling
  (A) => {
    const bed = band(A, 'brown', 'lowpass', 190, 0.5, 0.03, 1.1), draw = band(A, 'pink', 'bandpass', 620, 0.6, 0.02, 0.8), snap = band(A, 'crackle', 'highpass', 900, 0.4, 0.1, 0.92);
    return { bands: [bed, draw, snap], jobs: [
      every(0.5, 1.6, (t, r) => { const w = r(); bed.go(t, 0.022 + 0.026 * w, 150 + 130 * w, 0.4); draw.go(t, 0.03 + 0.05 * w * r(), 480 + 420 * w, 0.5); }), every(3, 8, (t, r) => snap.go(t, near(r, 0.05, 0.19), 0, 1.2)),
      every(4, 13, (t, r) => A.shot('far_tick', near(r, 0.35, 1), near(r, -0.85, 0.85), near(r, 0.75, 1.15), t)),
    ] };
  },
  // 3 high terrace: thin fast air in two currents that trade places, and hanging cloth that answers them
  (A) => {
    const a = band(A, 'pink', 'bandpass', 520, 1.6, 0.14, 1), b = band(A, 'pink', 'bandpass', 1250, 2.2, 0.07, 0.87), top = band(A, 'pink', 'highpass', 5200, 0.4, 0.012, 1.06);
    return { bands: [a, b, top], jobs: [
      every(1.6, 4.2, (t, r) => { const w = r(); a.go(t, 0.07 + 0.2 * w, 380 + 420 * w, 1.1); b.go(t + 0.3, 0.03 + 0.11 * (1 - w), 900 + 900 * (1 - w), 1.2); top.go(t, 0.006 + 0.02 * w, 0, 1); if (w > 0.62) A.shot('far_cloth', near(r, 0.4, 0.95) * w, near(r, -0.8, 0.8), near(r, 0.85, 1.15), t + 0.7); }),
    ] };
  },
];

export function createPlace(A, stage, t0) {
  const p = PLACES[((stage | 0) % 4 + 4) % 4](A), r = A.rnd;
  p.jobs.forEach((j, i) => { j.next = t0 + (i ? near(r, 1.5, j.b * 0.7) : 0.05); });
  return {
    pump(now, ahead) { for (const j of p.jobs) if (j.next < now + ahead) { const t = Math.max(now, j.next); j.fn(t, r); j.next = t + near(r, j.a, j.b); } },
    end(t) { for (const b of p.bands) { b.src.stop(t); const all = [b.src, ...b.nodes]; b.src.onended = () => { for (const n of all) n.disconnect(); }; } },
    count: p.bands.length * 3,
  };
}
