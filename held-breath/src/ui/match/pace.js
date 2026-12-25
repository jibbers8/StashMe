// Cinematic playback. Both choices are locked before time runs and the simulation is deterministic, so the whole turn is known in
// advance. That lets playback breathe like a film: a beat to read both moves, a calm pace, a stretch of time just before a blow
// lands, a held moment on contact, then back up to speed. It only changes how fast ticks are shown, never what happens in them.
import * as S from '../../sim/index.js';

export const CINE = { calm: 0.42, idle: 0.62, near: 0.13, big: 0.08, held: 0.34, soft: 1, cap: 7.5 };
/** replays run turn into turn without a pause, so they move a little quicker between blows and do not start gently */
export const FLOW = { ...CINE, calm: 0.6, idle: 0.9, near: 0.18, big: 0.09, held: 0.45, soft: 0 };
/** after the reveal both moves have been read already, so time gets to the point; the blow itself is as slow as ever */
export const TOLD = { ...CINE, calm: 0.54, idle: 0.85, soft: 0 };
const BIG = 58, ease = (u) => u * u * (3 - 2 * u);

/**
 * @param after the state right after commit(); it is not touched
 * @returns { rates: ticks per tick-length for every tick, still: 1 where the engine holds time on contact, hits: [{ n, w, x, y, gap }], seconds }
 */
export function planPace(after, o = CINE) {
  const s = S.clone(after), at = [], still = [], hits = []; let n = 0;
  do {
    still.push(s.stop > 0 ? 1 : 0); S.step(s); at.push(s.stop > 0 ? 1 : 0);
    for (const e of s.ev) if (/^(hit|perfect|crush|rupture|block|tech|slam|armor)$/.test(e.e)) {
      const w = e.e === 'hit' ? (s.over || (e.dmg || 0) >= BIG || e.ctr || e.big ? 1 : 0.62) : e.e === 'perfect' || e.e === 'rupture' || e.e === 'crush' ? 1 : e.e === 'slam' ? 0.5 : 0.32;
      const last = hits[hits.length - 1]; if (last && n - last.n < 3) { last.w = Math.max(last.w, w); continue; }
      hits.push({ n, w, x: (s.f[0].x + s.f[1].x) / 2, gap: Math.abs(s.f[0].x - s.f[1].x), big: w >= 1 });
    }
    n++;
  } while (!S.isOpen(s) && !s.over && n < 900);
  // later blows of a string are quicker, so a five-hit combo does not become five slow motions
  let run = 0; hits.forEach((q, i) => { run = i && q.n - hits[i - 1].n < 34 ? run + 1 : 0; q.w *= q.big && i === hits.length - 1 ? 1 : 1 / (1 + run * 0.9); });
  const rates = new Array(n).fill(0);
  for (let t = 0; t < n; t++) {
    let far = 1e9; for (const q of hits) far = Math.min(far, Math.abs(q.n - t));
    let r = far > 46 ? o.idle : o.calm;
    for (const q of hits) { const lead = q.big ? 15 : 10, tail = q.big ? 12 : 7, d = q.n - t; if (d > lead || d < -tail) continue; const u = d >= 0 ? 1 - d / lead : 1 + d / tail, low = q.big ? o.big : o.near, v = r + (low - r) * ease(Math.max(0, Math.min(1, u))) * q.w; r = Math.min(r, v); }
    if (at[t]) r = Math.max(r, o.held); // the engine already stops time on contact; do not hold that twice
    if (o.soft && t < 6) r = Math.min(r, 0.2 + t * 0.05); // time starts to move, it does not jump
    rates[t] = r;
  }
  let sec = 0; for (const r of rates) sec += 1 / 60 / r; const k = sec > o.cap ? sec / o.cap : 1; if (k > 1) for (let t = 0; t < n; t++) rates[t] = Math.min(1.2, rates[t] * k);
  return { rates, still, hits, seconds: Math.min(sec, o.cap) };
}
/** where to look at tick n: close on the two of them around a blow, when they are near enough to share a tight frame */
export function lookAt(plan, n) { for (const q of plan.hits) if (q.w > 0.55 && q.gap < 190 && n >= q.n - (q.big ? 13 : 8) && n <= q.n + (q.big ? 16 : 9)) return { z: 1 }; return null; }
/** the pace of the next few ticks, for sounds that must finish exactly on a blow */
export function soon(plan, k, n = 14) { let sec = 0, c = 0; for (let t = k; t < Math.min(k + n, plan.rates.length); t++) { sec += 1 / plan.rates[t]; c++; } return c ? c / sec : 0.6; }

/** seconds from tick k until a move has aged n more ticks. rates and still come from planPace; pace(r) bends a rate, e.g. while hurrying */
export function until(rates, still, k, n, pace = (r) => r) { let sec = 0; for (let t = k; n > 0 && t < k + 900; t++) { sec += 1 / 60 / pace(rates[t] || 0.6); if (!still || !still[t]) n--; } return sec; }
