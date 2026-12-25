// Two rows, you above them, one shared ruler. Phases differ in height and texture as well as in brightness:
// wind-up is a hollow rising wedge, the dangerous part is a full solid block, recovery is a low hatched strip.
import { h, clamp, icon, say, cls } from './dom.js';
import { isExact, ticks } from './words.js';

const NAME = { startup: 'Winding up', active: 'Dangerous', recovery: 'Recovering', guard: 'Guarding', moving: 'Moving', wait: 'Waiting', hit: 'Being hit', block: 'Pushed back', down: 'On the floor', free: 'Free', queue: 'Waiting until the body is ready' };
const MARK = { hit: 'star', slam: 'star', ko: 'star', crush: 'star', rupture: 'star', block: 'shield', perfect: 'shield', armor: 'shield', tech: 'cross' };

export function createTimeline({ onScrub, onGuess, onPlay, onNotch }) {
  const rows = [0, 1].map((k) => { const lane = h('div', { class: 'mv-lane' }); return { lane, el: h('div', { class: 'mv-row r' + k }, lane) }; });
  const who = h('span', { class: 'mv-rwho' }), what = h('span', { class: 'mv-rwhat' }), act = h('span', { class: 'mv-ract' }), guess = h('button', { type: 'button', class: 'mv-rhead', onclick: () => onGuess() }, h('span', { class: 'mv-rtext' }, who, what), act);
  const pre = h('span', { class: 'mv-pre' }), vt = h('span', { class: 'mv-vt' }), verdict = h('p', { class: 'mv-verdict', 'aria-live': 'polite' }, pre, vt), play = h('button', { type: 'button', class: 'mv-play', 'aria-label': 'Pause or play the forecast', 'data-tip': 'Pause or play the ghosts (Space)', onclick: () => onPlay() });
  const head = h('i', { class: 'mv-headline' }), notch = h('button', { type: 'button', class: 'mv-notch', hidden: true }, h('i'), h('span'));
  const over = h('div', { class: 'mv-over' }, head, notch), body = h('div', { class: 'mv-rows', title: 'Time runs from left to right. You are the upper line, they are the lower one.' }, rows[0].el, rows[1].el, over);
  const el = h('section', { class: 'mv-time', 'aria-label': 'Forecast' }, play, guess, verdict, body);
  let span = 40, noteRange = null;
  const tickAt = (e) => { const r = over.getBoundingClientRect(); return clamp(((e.clientX - r.left) / r.width) * span, 0, span); };
  let drag = 0;
  over.addEventListener('pointerdown', (e) => { if (e.button) return; e.preventDefault(); drag = e.target.closest('.mv-notch') ? 2 : 1; over.setPointerCapture(e.pointerId); if (drag === 1) onScrub(tickAt(e)); });
  over.addEventListener('pointermove', (e) => { if (drag === 1) onScrub(tickAt(e)); else if (drag === 2) onNotch(Math.round(tickAt(e))); });
  for (const n of ['pointerup', 'pointercancel']) over.addEventListener(n, () => { drag = 0; });
  notch.addEventListener('keydown', (e) => { const d = { ArrowLeft: -1, ArrowRight: 1 }[e.key]; if (d && noteRange) { onNotch(noteRange.v + d); e.preventDefault(); e.stopPropagation(); } });

  const pct = (t) => (t / span) * 100 + '%';
  function lane(L, phases, upto, tail, freeAt, fog) {
    const out = [];
    if (fog) { out.push(h('i', { class: 'mv-b fog', style: { left: 0, width: '100%' } })); L.replaceChildren(...out); return; }
    const end = Math.min(phases.length - 1, upto);
    for (let a = 1; a <= end;) { // frame n shows the tick that just ran, so block n covers (n-1, n]
      let b = a; while (b + 1 <= end && phases[b + 1] === phases[a] && (b < tail) === (a < tail + 1)) b++;
      const p = phases[a]; if (p !== 'free') {
        const w = b - a + 1;
        out.push(h('i', { class: `mv-b ${p}${a > tail ? ' after' : ''}`, title: NAME[p] + (isExact() ? `: ${ticks(w)}` : ''), style: { left: pct(a - 1), width: pct(w) } }));
      }
      a = b + 1;
    }
    if (freeAt > upto && upto === tail) out.push(h('i', { class: 'mv-b owed', title: 'Not ready yet' + (isExact() ? `: ${ticks(freeAt - tail)}` : ''), style: { left: pct(tail), width: pct(freeAt - tail) } }));
    L.replaceChildren(...out);
  }
  return {
    el, rows, verdict,
    /** the button that names the move we expect from the other side */
    guess(g) { say(who, g.who); say(what, g.what); if (act.dataset.k !== g.act) { act.dataset.k = g.act || ''; act.replaceChildren(...(g.act ? [icon(g.act === 'back' ? 'back' : 'swap', 2), h('span', { text: g.act === 'back' ? 'Back' : 'Change' })] : [])); } cls(guess, 'on', g.on); guess.disabled = !!g.disabled; guess.dataset.side = g.theme; },
    /** which colours the two lines wear */
    tint(a, b) { rows[0].el.dataset.side = a; rows[1].el.dataset.side = b; },
    say(v) { say(pre, v.pre || ''); say(vt, v.text); verdict.title = (v.pre || '') + v.text; verdict.dataset.tone = v.tone || 'even'; },
    playing(on, show = true) { play.hidden = !show; if (play.dataset.on !== String(on)) { play.dataset.on = on; play.replaceChildren(icon(on ? 'pause' : 'play', 2)); } },
    /** order = [row 0 fighter, row 1 fighter]; upto hides everything after that tick (used while the real turn plays) */
    render(fc, order, { upto = null, hidden = false } = {}) {
      if (!fc) { for (const r of rows) r.lane.replaceChildren(); head.hidden = true; return; }
      const late = Math.max(...fc.wait);
      span = Math.max(30, Math.min(90, Math.ceil(Math.max(fc.open + late, fc.open + 6) + 2)));
      over.style.setProperty('--ten', (10 / span) * 100 + '%');
      const lim = upto === null ? fc.open : Math.min(upto, fc.open);
      order.forEach((i, k) => {
        const fog = hidden && k === 1;
        lane(rows[k].lane, fc.rows[i], lim, fc.open, upto === null && !fc.over ? fc.open + fc.wait[i] : 0, fog);
        if (fog) return;
        if (fc.starts[i] > 0) rows[k].lane.append(h('span', { class: 'mv-begin', style: { left: pct(fc.starts[i]) }, title: 'The chosen move begins here' }));
        const seen = new Set();
        for (const m of fc.marks) { // a contact sits on the row of whoever receives it
          if ((m.i !== i && m.e !== 'tech') || m.t > lim + (upto === null ? 24 : 0) || m.t > span || seen.has(m.t)) continue; seen.add(m.t);
          rows[k].lane.append(h('span', { class: `mv-mark ${m.e}${m.late ? ' late' : ''}`, style: { left: m.late && fc.mode[i] === 'free' ? `max(${pct(m.t)}, calc(${pct(fc.open)} + 14px))` : pct(m.t) }, title: ({ hit: `Hit for ${m.dmg}`, block: 'Guarded', perfect: 'Guarded perfectly', tech: 'Both grabs cancel out', slam: 'Slammed', armor: 'Walked through' }[m.e] || 'Contact') + (isExact() ? ` at tick ${m.t}` : '') }, icon(MARK[m.e] || 'star', 2), m.dmg ? h('b', { text: String(m.dmg) }) : null));
        }
        if (upto === null && !fc.over && fc.mode[i] === 'free') rows[k].lane.append(h('span', { class: 'mv-flag', title: 'Chooses again', style: { left: pct(fc.open + fc.wait[i]) } }, 'chooses'));
      });
    },
    playhead(t) { head.hidden = t === null; if (t !== null) head.style.left = pct(clamp(t, 0, span)); },
    /** the timing notch of the move being edited; row 0 or 1 */
    notch(q, v, row, label) {
      notch.hidden = !q; if (!q) { noteRange = null; return; }
      noteRange = { v }; notch.style.left = pct(v); notch.dataset.row = row; say(notch.lastChild, label); notch.setAttribute('aria-label', `${q.name}${isExact() ? `: tick ${v}` : ''}. Drag or use the arrow keys`);
    },
  };
}
