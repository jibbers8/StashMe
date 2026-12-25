// Health, meters and status. One block per side, one clock. Reads the state every frame but touches the page only on change.
import * as S from '../../sim/index.js';
import { h, say, cls, clamp, icon } from './dom.js';
import { plain, isExact } from './words.js';

const STATUS = {
  wet: ['Wet', 'Soaked: cold can freeze you to the floor, and lightning runs through you.'], burn: ['Burning', 'Loses a little health until it goes out. Water puts it out.'],
  chill: ['Chilled', 'Cold to the bone.'], frozen: ['Frozen', 'Cannot move until it wears off. Heat frees you.'],
  root: ['Rooted', 'Feet are stuck: no movement moves.'], slow: ['Slowed', 'Travels at 60% speed.'],
};
const TIPS = {
  hp: 'Health. The hatched part is what the forecast says will be lost.', spirit: 'Spirit pays for supers. You earn it by hitting, and a little by being hit.',
  breath: 'Breath: spend one to feint, or to cut a recovery short. It comes back slowly, and on clean hits and perfect guards.',
  rupture: 'Rupture: when full, you can burst out of a combo once.', poise: 'Poise: how much more your guard can take before it is crushed.',
  clock: 'Seconds of fight left. It only runs while the fight moves.',
};
function side(i, name, tag, quick) {
  const q = {}; const seg = () => { const f = h('i'); return h('span', { class: 'mv-seg' }, f); };
  q.name = h('strong', { class: 'mv-name', text: name }); q.tag = h('span', { class: 'mv-tag', text: tag }); q.hpnum = h('span', { class: 'mv-hpnum' });
  q.fill = h('i', { class: 'fill' }); q.lag = h('i', { class: 'lag' }); q.pred = h('i', { class: 'pred' });
  q.hp = h('div', { class: 'mv-hp', 'data-tip': TIPS.hp, role: 'meter', 'aria-label': name + ' health' }, q.lag, q.fill, q.pred);
  q.poiseFill = h('i'); q.poise = h('div', { class: 'mv-poise', 'data-tip': TIPS.poise, hidden: true }, h('span', { text: 'Poise' }), h('b', {}, q.poiseFill));
  q.segs = [seg(), seg(), seg()]; q.pips = [0, 1, 2].map(() => h('i', { class: 'mv-pip' }));
  q.rfill = h('i'); q.rtext = h('span', { text: 'Rupture' }); q.rup = h('div', { class: 'mv-rup', 'data-tip': TIPS.rupture, 'data-k': 'rupture', hidden: true }, q.rfill, icon('spark', 2), q.rtext);
  q.gauges = h('div', { class: 'mv-gauges' }); q.chips = h('div', { class: 'mv-chips' });
  q.combo = h('div', { class: 'mv-combo', hidden: true }, h('b'), h('span'));
  q.lock = h('span', { class: 'mv-lock', hidden: true }, icon('lock', 2), h('span'));
  q.breath = h('div', { class: 'mv-meter', 'data-tip': TIPS.breath, 'data-k': 'breath' }, h('span', { class: 'mv-ml', text: 'Breath' }), q.pips); q.won = h('span', { class: 'mv-won', hidden: true });
  q.el = h('section', { class: `mv-side s${i}`, 'aria-label': name },
    h('div', { class: 'mv-top' }, q.name, q.won, q.hp, q.hpnum),
    h('div', { class: 'mv-meters' }, h('div', { class: 'mv-meter', 'data-tip': quick ? 'Your super. It fills when you hit, and a little when you are hit.' : TIPS.spirit, 'data-k': 'spirit' }, h('span', { class: 'mv-ml', text: quick ? 'Super' : 'Spirit' }), q.segs), q.gauges, q.breath, q.rup, h('span', { class: 'mv-who' }, q.lock, q.tag)),
    h('div', { class: 'mv-row3' }, q.chips, q.poise), q.combo);
  return q;
}
/** quick: a quick duel, which has neither Rupture nor Poise. few: with eight moves, and no Breath either. all(): the player wants every gauge, all the time */
export function createHud(names, tags, { quick = false, few = quick, all = () => false } = {}) {
  const A = [side(0, names[0], tags[0], quick), side(1, names[1], tags[1], quick)];
  const num = h('b', { class: 'mv-sec' }), held = h('span', { class: 'mv-heldtxt' });
  const clock = h('div', { class: 'mv-clock', 'data-tip': TIPS.clock }, num, held);
  const mark0 = h('span', { class: 'mv-run', 'aria-hidden': 'true' }, icon('pause', 3), icon('play', 3)); if (quick) { num.hidden = true; clock.append(mark0); clock.removeAttribute('data-tip'); } // a round of a quick duel is over long before the clock is
  const el = h('header', { class: 'mv-hud' }, A[0].el, clock, A[1].el);
  const m = [{ lag: 1, wait: 0, hp: 1 }, { lag: 1, wait: 0, hp: 1 }]; const last = [{}, {}];
  const set = (i, key, v, fn) => { if (last[i][key] !== v) { last[i][key] = v; fn(v); } };
  function gauge(g) {
    const label = h('span', { class: 'mv-ml', text: g.label }); let body;
    const col = g.color ? { '--gc': g.color } : {};
    if (g.kind === 'pips') body = Array.from({ length: clamp(Math.round(g.max || 0), 0, 14) }, (_, k) => h('i', { class: 'mv-gpip' + (k < g.v ? ' on' : '') }));
    else if (g.kind === 'text') body = h('b', { class: 'mv-gtext', text: String(g.v) });
    else if (g.kind === 'split') { let used = 0; body = h('span', { class: 'mv-gbar' }, (g.parts || []).map((p) => { used += p.v; return h('i', { style: { width: (p.v / (g.max || 1)) * 100 + '%', background: p.color || 'currentColor' }, title: p.label }); })); }
    else body = [h('span', { class: 'mv-gbar' }, h('i', { class: 'one', style: { width: clamp((g.v / (g.max || 1)) * 100, 0, 100) + '%' } }))];
    return h('div', { class: 'mv-meter mv-g', style: col, 'data-k': g.id, 'data-tip': `${g.label}. ${plain(g.hint || '')}` }, label, body, (g.kind === 'bar' && isExact()) || g.kind === 'split' ? h('b', { class: 'mv-gtext', text: String(Math.round(g.v * 10) / 10) }) : null);
  }
  const need = ['', ''], eye = ['', '']; // the text of the move being chosen, and the gauge that is being explained
  const mark = (i) => { for (const e of A[i].el.querySelectorAll('[data-k]')) cls(e, 'look', eye[i] && e.dataset.k === eye[i]); };
  function update(s, dt, planning) {
    for (const i of [0, 1]) {
      const f = s.f[i], q = A[i], r = m[i], hp = f.hp / f.maxhp;
      r.fell = hp < r.hp - 1e-6 && !planning ? r.hp - hp : 0; if (hp < r.hp - 1e-6) r.wait = 420; if (hp > r.lag) r.lag = hp; r.hp = hp;
      if (r.wait > 0) r.wait -= dt; else if (r.lag > hp) r.lag = Math.max(hp, r.lag - dt * 0.0007);
      set(i, 'hp', Math.ceil(f.hp), (v) => { q.fill.style.width = hp * 100 + '%'; if (last[i].seen && r.fell) { q.el.classList.remove('hurt', 'hard'); void q.el.offsetWidth; q.el.classList.add('hurt'); cls(q.el, 'hard', r.fell > 0.09); } last[i].seen = 1; say(q.hpnum, String(v)); q.hp.setAttribute('aria-valuenow', v); cls(q.el, 'low', hp < 0.25); });
      set(i, 'lag', Math.round(r.lag * 1000), (v) => { q.lag.style.width = v / 10 + '%'; });
      for (let k = 0; k < 3; k++) set(i, 's' + k, Math.round(clamp(f.spirit - k * 100, 0, 100)), (v) => { q.segs[k].firstChild.style.width = v + '%'; cls(q.segs[k], 'full', v >= 100); });
      // Breath is on the page while it can be spent or has run low, not before
      const wants = quick ? !few && (f.breath < 1 || /Feint/.test(need[i] || '') || S.modeOf(s, f) === 'feint') : (all() || f.breath < 1 || /\bBreath\b|Feint/.test(need[i] || '') || eye[i] === 'breath' || S.modeOf(s, f) === 'late' || S.modeOf(s, f) === 'feint');
      set(i, 'bv', wants ? 1 : 0, (v) => { q.breath.hidden = !v; });
      for (let k = 0; k < 3; k++) set(i, 'b' + k, f.breath > k ? 1 : 0, (v) => cls(q.pips[k], 'on', v));
      set(i, 'r', Math.floor(f.rupture) + (f.rupture >= 100 && /hit|block/.test(f.st) ? 100 : 0), (v) => { q.rfill.style.width = v + '%'; q.rup.hidden = !v || quick || (!all() && v < 200); v = v % 200; q.rfill.style.width = Math.min(100, v || 100) + '%'; cls(q.rup, 'full', v === 0 || v >= 100); });
      set(i, 'p', Math.round(f.poise), (v) => { q.poise.hidden = quick || v >= (all() ? 100 : 62); q.poiseFill.style.width = v + '%'; cls(q.poise, 'low', v < 35); });
      // one gauge is always there; the second only while there is something in it or the chosen move speaks of it
      const D = S.FIGHTERS[f.kind], gs = (D.gauges ? D.gauges(s, f) || [] : []).filter((g, k) => !k || g.kind === 'text' || g.v > 0 || (all() && need[i] && new RegExp(g.label.replace(/s$/, ''), 'i').test(need[i]))).slice(0, few ? 1 : 2);
      set(i, 'g', JSON.stringify(gs) + isExact(), () => { q.gauges.replaceChildren(...gs.map(gauge)); mark(i); });
      set(i, 'crowd', gs.length > 1 && f.rupture >= 100 ? 1 : 0, (v) => cls(q.el, 'crowd', v));
      const chips = Object.keys(STATUS).filter((k) => f.fx[k] > 0).map((k) => [STATUS[k][0], STATUS[k][1], k]);
      if (f.stale) chips.push(['Stagnant', 'Kept running away: earns no meter, takes 20% more and deals 15% less. Go and touch somebody.', 'stale']);
      else if (f.retreat > 150) chips.push(['Backing off', 'Keep retreating and you will turn Stagnant.', 'warn']);
      set(i, 'c', chips.map((c) => c[0]).join(), () => q.chips.replaceChildren(...chips.map((c) => h('span', { class: 'mv-chip ' + c[2], 'data-tip': c[1], text: c[0] }))));
      const o = s.f[1 - i], on = o.combo > 1 && o.st === 'hit'; // the counter belongs to whoever is doing the hitting
      set(i, 'k', on ? o.combo + '|' + o.comboDmg : '', () => { q.combo.hidden = !on; if (on) { say(q.combo.firstChild, o.combo + ' hits'); say(q.combo.lastChild, String(o.comboDmg)); q.combo.classList.remove('bump'); void q.combo.offsetWidth; q.combo.classList.add('bump'); } });
    }
    const left = Math.max(0, Math.ceil((S.C.LIMIT - s.tick) / S.C.TPS)); set(0, 'clock', left, (v) => { say(num, String(v)); cls(clock, 'last', v <= 10); });
    set(0, 'held', planning ? 1 : 0, (v) => { say(held, v ? 'Time is held' : 'seconds'); cls(clock, 'held', v); });
  }
  return {
    el, update,
    /** hatched damage preview; lost = [hp, hp] or null */
    preview(s, lost) { for (const i of [0, 1]) { const f = s.f[i], d = lost ? clamp(lost[i], 0, f.hp) : 0; A[i].pred.style.width = (d / f.maxhp) * 100 + '%'; A[i].pred.style.setProperty('--at', ((f.hp - d) / f.maxhp) * 100 + '%'); } },
    lock(i, text) { A[i].lock.hidden = !text; if (text) say(A[i].lock.lastChild, text); },
    need(i, text) { need[i] = text || ''; },
    /** ring the gauge that the line below is talking about; '' stops */
    look(i, id) { eye[i] = id || ''; mark(i); },
    tag(i, text) { say(A[i].tag, text); },
    /** rounds won, as marks beside the name; the newest one is stamped in */
    rounds(won, need, fresh = -1) { for (const i of [0, 1]) { A[i].won.hidden = !need; A[i].won.replaceChildren(...Array.from({ length: need || 0 }, (_, k) => h('i', { class: (k < won[i] ? 'on' : '') + (fresh === i && k === won[i] - 1 ? ' fresh' : '') }))); A[i].won.setAttribute('aria-label', `${won[i]} of ${need} rounds`); } },
    /** jump the bars to a state without the slow drain */
    reset(s) { m.forEach((r, i) => { r.lag = r.hp = s.f[i].hp / s.f[i].maxhp; r.wait = 0; }); },
  };
}
