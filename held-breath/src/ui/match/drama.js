// The loud half of a turn: both choices meeting in the middle, the word stamped on the moment that decided it, the card
// that opens a round. Everything here is decoration on top of the page: it never takes a click and never holds up the fight
// for longer than it says it will.
import * as S from '../../sim/index.js';
import { h, say, cls, icon } from './dom.js';
import { kindOf, BEATS, KIND } from './words.js';

const GLYPH = { strike: 'fist', throw: 'hand', guard: 'ward' };
const restart = (el, name) => { el.classList.remove(name); void el.offsetWidth; el.classList.add(name); };

/**
 * Did one choice beat the other the way the triangle says? Only true when it really happens in this turn: a strike that
 * misses a throw beats nothing. Returns { win: 0 | 1 | -1, text }
 */
export function relation(before, after, used) {
  const none = { win: -1, text: '' }, m = used.map((u, i) => (u.m === 'keep' ? null : S.moveDef(before.f[i], u.m))), k = m.map(kindOf);
  const w = BEATS[k[0]] === k[1] ? 0 : BEATS[k[1]] === k[0] ? 1 : -1; if (w < 0 || !k[0] || !k[1]) return { ...none, kinds: m.map((q, i) => k[i] || (q ? q.cat : '')) };
  const s = S.clone(after); let first = null, n = 0;
  do { S.step(s); for (const e of s.ev) if (!first && /^(hit|block|perfect|tech)$/.test(e.e)) first = e; n++; } while (!first && !S.isOpen(s) && !s.over && n < 240);
  const real = first && (k[w] === 'guard' ? (first.e === 'block' || first.e === 'perfect') && first.i === w : first.e === 'hit' && first.i === 1 - w);
  return { win: real ? w : -1, kinds: k, text: real ? `${{ strike: 'Strike', throw: 'Throw', guard: 'Guard' }[k[w]]} beats ${k[1 - w]}` : '' };
}

export function createDrama(root, renderer, { side, sfx, calm }) {
  const slabs = [0, 1].map((i) => { const c = h('canvas', { width: 228, height: 132 }), kind = h('span', { class: 'mv-ck' }), name = h('strong'); return { c, kind, name, el: h('div', { class: 'mv-slab s' + i, 'data-side': side(i) }, h('div', { class: 'mv-sart' }, c), h('div', { class: 'mv-stext' }, kind, name)) }; });
  const rule = h('div', { class: 'mv-rule' }), clash = h('div', { class: 'mv-clash', hidden: true, 'aria-hidden': 'true' }, slabs.map((q) => q.el), h('i', { class: 'mv-spark' }), rule);
  const stamp = h('div', { class: 'mv-stamp', hidden: true, role: 'status' }, h('strong'), h('span')), card = h('div', { class: 'mv-card0', hidden: true, role: 'status' }, h('span'), h('strong'), h('p'));
  root.append(clash, stamp, card); const timers = new Set(); let stampAt = 0, cardDone = null, shown = 0;
  const later = (ms, fn) => { const t = setTimeout(() => { timers.delete(t); fn(); }, ms); timers.add(t); return t; };
  const api = {
    /** both choices, face to face. ms: how long the fight waits for it */
    reveal(live, used, rel, ms) {
      const w = root.classList.contains('big') ? 304 : 228; for (const q of slabs) if (q.c.width !== w) { q.c.width = w; q.c.height = (w / 76) * 44; }
      clash.hidden = false; clash.style.setProperty('--ms', ms + 'ms'); delete clash.dataset.win;
      for (const i of [0, 1]) { const q = slabs[i], f = live.f[i], m = S.moveDef(f, used[i].m), k = kindOf(m); try { renderer.thumb(q.c, f.kind, m.id); } catch { /* a picture is a bonus */ } say(q.name, m.name); q.kind.replaceChildren(...[GLYPH[k] ? icon(GLYPH[k], 2) : null, h('b', { text: KIND(m) })].filter(Boolean)); }
      say(rule, rel.text); rule.hidden = !rel.text; restart(clash, 'go'); sfx('ui', 'whoosh');
      later(Math.min(150, ms * 0.25), () => sfx('ui', 'clash')); if (rel.win >= 0) later(ms * 0.42, () => { clash.dataset.win = rel.win; sfx('ui', 'crack'); renderer.moment?.('reveal', { i0: rel.kinds[0], i1: rel.kinds[1], win: rel.win }); });
      const mine = ++shown; later(ms + 60, () => { if (mine === shown) api.clearReveal(); });
    },
    clearReveal() { clash.hidden = true; clash.classList.remove('go'); },
    /** a word on the moment that decided the exchange. weight 1 or 2: a heavier word replaces a lighter one, never the other way */
    stamp(text, i, { sub = '', weight = 1, sound = 'stamp', ms = 1050 } = {}) {
      const t = performance.now(); if (!stamp.hidden && t < stampAt && +stamp.dataset.w >= weight) return false;
      stampAt = t + ms * 0.7; stamp.hidden = false; stamp.dataset.side = i === 2 ? 'both' : side(i); stamp.dataset.at = i; stamp.dataset.w = weight; stamp.style.setProperty('--ms', ms + 'ms'); say(stamp.firstChild, text); say(stamp.lastChild, sub); restart(stamp, 'go'); sfx('ui', sound);
      const mine = stampAt; later(ms, () => { if (stampAt === mine) stamp.hidden = true; }); return true;
    },
    /** the card that opens a round; resolves when it is over or somebody presses something */
    card(small, big, line = '', ms = 1250) {
      say(card.children[0], small); say(card.children[1], big); say(card.children[2], line); card.children[2].hidden = !line; card.hidden = false; card.style.setProperty('--ms', ms + 'ms'); restart(card, 'go'); sfx('ui', 'round');
      return new Promise((ok) => { cardDone = () => { cardDone = null; card.hidden = true; ok(); }; later(calm() ? Math.min(ms, 900) : ms, () => cardDone?.()); });
    },
    skip() { if (cardDone) { cardDone(); return true; } return false; },
    clear() { clash.hidden = stamp.hidden = true; },
    destroy() { for (const t of timers) clearTimeout(t); timers.clear(); cardDone = null; clash.remove(); stamp.remove(); card.remove(); },
  };
  return api;
}

/** counts what a person can be proud of, and says it out loud when it happens */
export function createLedger() {
  const fresh = () => ({ reads: 0, perfect: 0, best: 0, supers: 0 });
  let S0 = [fresh(), fresh()], turn = null;
  return {
    get stats() { return S0; }, save: () => JSON.parse(JSON.stringify(S0)), load(v) { if (v) S0 = JSON.parse(JSON.stringify(v)); },
    /** guess[i]: the move that i expected from the other one this turn, or null */
    begin(used, guess, live) { turn = { used, guess, live, said: [0, 0], hit: [0, 0] }; },
    /** returns a word for the stamp, or null: { text, sub, i, weight, sound, read } */
    hear(e, s) {
      if (!turn) return null; const o = e.i === 0 || e.i === 1 ? 1 - e.i : -1;
      if (e.e === 'super') { S0[e.i].supers++; return null; }
      if (e.e === 'late') return { text: 'Short of breath', sub: 'Every blow is heavier now', i: 2, weight: 2 };
      if (e.e === 'free') return { text: 'Breaks free', i: e.i, weight: 1 };
      const right = (i) => { const u = turn.used[1 - i]; if (turn.said[i] || !turn.guess[i] || u.m !== turn.guess[i] || u.m === 'keep' || u.m === 'wait') return false; turn.said[i] = 1; S0[i].reads++; return true; };
      if (e.e === 'perfect') { S0[e.i].perfect++; right(e.i); return { text: 'Perfect guard', i: e.i, weight: 2, sound: 'called', read: 1 }; }
      if (e.e === 'block' && right(e.i)) return { text: 'Called it', i: e.i, weight: 1, sound: 'called', read: 1 };
      if (e.e !== 'hit' || o < 0) return null;
      const v = s.f[e.i]; S0[o].best = Math.max(S0[o].best, v.comboDmg || e.dmg || 0); const first = !turn.hit[e.i]; turn.hit[e.i] = 1;
      if (first && turn.hit[o]) return { text: 'Traded', i: 2, weight: 1 };
      if (first && right(o)) return { text: 'Called it', i: o, weight: 2, sound: 'called', read: 1 };
      if (e.ctr && first) return { text: 'Caught out', i: o, weight: 1 };
      if (e.n >= 3) return { text: `${e.n} in a row`, sub: `${v.comboDmg} damage`, i: o, weight: 1 };
      return null;
    },
  };
}
