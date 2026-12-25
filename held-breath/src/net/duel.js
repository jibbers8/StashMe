// The referee copy of a match: the log, the state it leads to, and the hash after every turn. Both machines keep one, so the
// network layer can tell who has something to choose, notice a desync, and rebuild a match from its log alone.
import { packAct, unpackAct, fnv, hex8 } from './codec.js';

export const hasFighter = (sim, id) => typeof id === 'string' && Object.prototype.hasOwnProperty.call(sim.FIGHTERS, id);

export function createDuel(sim, match, log = []) {
  let s = null, hashes = [], replayed = false; const lines = [];
  // sanitizing may fill in defaults that are not whole numbers, so go round twice: the packed text is then a fixed point
  const clean = (i, act) => packAct(sim.sanitize(s, i, unpackAct(packAct(sim.sanitize(s, i, act)))));
  const run = (pair) => {
    let n = 0; const text = [0, 1].map((i) => clean(i, unpackAct(pair[i])));
    sim.playTurn(s, text.map(unpackAct), () => { n++; }); lines.push(text.join('~')); hashes.push(hex8(sim.hash(s))); return n;
  };
  const start = (from) => { s = sim.createMatch(match); lines.length = 0; hashes = [hex8(sim.hash(s))]; for (const l of from) run(l.split('~')); };
  start(log);
  const D = {
    match, clean,
    get turn() { return lines.length; }, get over() { return !!s.over; }, get win() { return s.win; }, get replayed() { return replayed; },
    /** does player i have anything to choose on the current turn? If not, both sides know the action is a plain keep. */
    need: (i) => !s.over && sim.modeOf(s, s.f[i]) !== 'busy',
    play: run, // takes the two packed actions ('' for a forced one), returns how many ticks went by
    acts: (t) => lines[t].split('~').map(unpackAct),
    lines: () => lines.slice(), hash: (t) => hashes[t],
    /** the state in front of turn t. The referee may be ahead of the picture on screen, so t matters. */
    state: (t = lines.length) => (t >= lines.length ? sim.clone(s) : createDuel(sim, match, lines.slice(0, t)).state()),
    rebuild() { start(lines.slice()); replayed = true; },
  };
  return D;
}

/** Fingerprint of the rules for this pairing: every number in both move lists, plus a short scripted fight. Two builds of the
 *  page that would drift apart get different values before the first turn. Text such as descriptions does not count. */
const cache = new Map();
export function probe(sim, a, b) {
  const key = a + '|' + b; if (cache.get(sim)?.[key]) return cache.get(sim)[key];
  let h = 0x811c9dc5;
  const numbers = (id) => { try { return JSON.stringify(sim.FIGHTERS[id], (k, v) => (typeof v === 'string' && k !== 'id' ? undefined : v)); } catch { return id; } };
  try {
    h = fnv(`rules ${sim.RULES ?? 1} ` + numbers(a) + numbers(b), h);
    const s = sim.createMatch({ a, b, seed: 4242, stage: 0 }); let r = 77;
    for (let t = 0; t < 14 && !s.over; t++) {
      sim.playTurn(s, [0, 1].map((i) => { const L = sim.legal(s, i).filter((q) => !q.why); r = (Math.imul(r, 1103515245) + 12345) & 0x7fffffff; return { m: L.length ? L[(r >> 8) % L.length].id : '' }; }));
      h = fnv(String(sim.hash(s)), h);
    }
  } catch { h = 1; } // a fighter that crashes here crashes on both sides alike
  cache.set(sim, { ...cache.get(sim), [key]: hex8(h) }); return hex8(h);
}
