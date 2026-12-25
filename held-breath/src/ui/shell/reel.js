// A Reel is a finished fight that can be played, paused and searched. It runs the whole log once when it is made, keeping a
// full state every KEY ticks, so jumping anywhere costs at most KEY quick steps.
import { createMatch, clone, commit, step, isOpen } from '../../sim/index.js';
import { planPace, FLOW, soon } from '../match/pace.js';
const KEY = 120, TAIL = 110, CAP = 600; // CAP mirrors run(): a turn is never longer than this

export class Reel {
  constructor(rep) {
    this.rep = rep; this.turns = []; this.hits = []; this.keys = []; this.film = []; this.ko = -1;
    this.load({ s: createMatch(rep), i: 0, wait: 0, need: true, tail: 0 });
    const stats = { best: 0, dealt: [0, 0], perfect: [0, 0] };
    for (;;) {
      if (this.s.tick % KEY === 0 && !this.keys[this.s.tick / KEY]) this.keys[this.s.tick / KEY] = this.save();
      const turn = this.need && !this.s.over && this.i < rep.log.length; if (turn) this.turns.push(this.s.tick);
      if (!this.tick((s) => {
        for (const e of s.ev) {
          if (e.e === 'hit' || e.e === 'slam') { this.hits.push({ t: s.tick, i: e.i, dmg: e.dmg || 0, big: e.big || 6 }); if (e.dmg) stats.dealt[1 - e.i] += e.dmg; if (e.n > stats.best) stats.best = e.n; }
          else if (e.e === 'perfect') stats.perfect[e.i]++;
          else if (e.e === 'ko' && this.ko < 0) this.ko = s.tick;
        }
      })) break;
    }
    this.length = this.s.tick; this.end = clone(this.s); this.stats = stats; this.over = !!this.s.over;
    this.fightTicks = this.over ? this.length - this.tail : this.length;
    this.seek(0);
  }
  save() { return { s: clone(this.s), i: this.i, wait: this.wait, need: this.need, tail: this.tail }; }
  load(k) { this.s = clone(k.s); this.i = k.i; this.wait = k.wait; this.need = k.need; this.tail = k.tail; this.prev = this.s; }
  get tickNow() { return this.s.tick; }
  /** which turn the playhead is in, counted from 0 */
  get turn() { let n = 0; while (n < this.turns.length && this.turns[n] <= this.s.tick) n++; return Math.max(0, n - 1); }
  /** Advance one tick. each(s) runs once per batch of events. Returns false at the end. */
  tick(each) {
    const s = this.s;
    if (s.over) { if (this.tail >= TAIL) return false; this.tail++; }
    else if (this.need) {
      if (this.i >= this.rep.log.length) return false;
      commit(s, this.rep.log[this.i++]); this.need = false; this.wait = 0; if (this.film[s.tick] === undefined) planPace(s, FLOW).rates.forEach((r, k) => { this.film[s.tick + k] = r; }); if (each && s.ev.length) each(s, true);
    }
    step(s); this.wait++; if (each) each(s, false);
    this.need = !s.over && (isOpen(s) || this.wait >= CAP);
    return true;
  }
  /** the cinematic pace at the playhead, and its average over the next few ticks for the sound */
  get pace() { return this.film[this.s.tick] ?? 1; }
  get paceSoon() { return this.film.length ? soon({ rates: this.film }, this.s.tick) : 1; }
  /** Go to an absolute tick. onStep sees the last `warm` ticks so particles and cloth can settle in. */
  seek(t, onStep, warm = 36) {
    t = Math.max(0, Math.min(this.length ?? 0, Math.round(t)));
    const from = Math.max(0, t - warm); let k = Math.floor(from / KEY); while (k > 0 && !this.keys[k]) k--;
    this.load(this.keys[k]); let warmed = false;
    while (this.s.tick < t) {
      if (!warmed && this.s.tick >= from) { warmed = true; onStep?.(this.s, 'reset'); }
      if (!this.tick(warmed && onStep ? (s, c) => { if (!c) onStep(s, 'step'); } : null)) break;
    }
    if (!warmed) onStep?.(this.s, 'reset');
    this.prev = this.s; return this.s;
  }
}
