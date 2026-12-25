// ILO, air. Owns vectors: speed is kept between moves, moves add to it, and damage grows with it.
// Wind never knows what it is blowing on: it asks each object's own `force` answer, so boulders curve and steam drifts
// without this file mentioning any other element.
import {
  defineFighter, defineObject, commons, spawn, kill, emit, strike, strikeObj, verb, paint, force, isSolid, matOf, objs, status, gain,
  aim, moveOf, floorAt, friction, cellOf, cellX, FL, C, OBJECTS, FIGHTERS, sind, cosd, atan2d, len, clamp, sign, overlap,
} from '../sim/index.js';

export const TOP = 18; // speed clamp, px per tick

// ───────────────────────── tailwind ─────────────────────────
/** speed that counts for damage: running on the ground; in the air, falling counts a little over half */
export const speedOf = (f) => (f.ground ? Math.abs(f.vx) : len(f.vx, f.vy * 0.6));
export const tail = (f) => Math.min(1.9, 1 + speedOf(f) / 8);
const cap = (f) => { const v = len(f.vx, f.vy); if (v > TOP) { f.vx *= TOP / v; f.vy *= TOP / v; } };
/** wind stops lifting near the ceiling, and lets go of a tumbling fighter whose stun is spent, so nobody is held up for ever */
const aloft = (f) => f.y - C.FH < C.CEIL + 60 || (f.st === 'hit' && f.stun <= 0 && !f.ground);
/** add a vector to a fighter. Upward pushes only lift someone who is already off the ground, unless `lift` */
const push = (f, x, y, lift) => {
  if (y < 0 && aloft(f)) y = 0;
  f.vx += x;
  if (!f.ground) f.vy += y; else if (lift && y < 0) { f.vy = y; f.ground = 0; f.on = 0; }
  cap(f);
};
const byId = (s, id) => s.o.find((q) => q.id === id && !q.dead);
const gap = (f, o) => Math.round(Math.abs(o.x - f.x));
const near = (lo, hi, add = 0) => (s, f, o) => clamp(gap(f, o) + add, lo, hi);

// ───────────────────────── wind ─────────────────────────
/** how strongly wind moves somebody: light fighters and tumbling ones fly, planted feet and heavy bodies do not */
export function heft(f) {
  if (f.fx.root > 0 || f.fx.frozen > 0 || f.st === 'held') return 0;
  const D = FIGHTERS[f.kind], q = 1000 / f.maxhp, m = moveOf(f);
  let k = D.wind ?? clamp(q * q * q, 0.5, 1.5);
  if (f.st === 'down') k *= 0.4; else if (f.st === 'hit') k *= 1.3;
  else if (m && f.ground && (m.guard || m.cat === 'super')) k *= 0.45; // a set stance leans into it
  else if (f.m === 'a_feather') k *= 1.6;
  return k;
}
/** steady wind: accelerates towards `top` along (ux,uy), never past it, and leaves a faster fighter alone */
export function windOn(f, ux, uy, a, top) {
  const k = heft(f) * a; if (!k) return;
  if (uy < 0 && aloft(f)) { uy = 0; if (!ux) return; }
  const along = f.vx * ux + (f.ground ? 0 : f.vy * uy); if (along >= top) return;
  const d = Math.min(k, top - along);
  f.vx += ux * d; if (!f.ground) f.vy += uy * d;
}
/** wind on one object: its own `force` answer if it has one, otherwise a plain shove */
function blow(s, src, q, pow, dx, dy) {
  const D = OBJECTS[q.k], c = 'vforce' + src.own; if (q.dead || q.cd[c] > s.tick) return;
  q.cd[c] = s.tick + 8;
  if (D.on && D.on.force) D.on.force(s, q, pow, { i: src.own, dx, dy, wind: 1 });
  else if (!D.zone && !isSolid(q)) { q.vx += dx * pow * 2.5; q.vy += dy * pow * 2.5; }
}
/** objects with no `force` answer still get carried by a stream they are inside */
const mute = (q) => { const D = OBJECTS[q.k]; return !D.zone && !(D.on && D.on.force) && !isSolid(q); };
const loose = (q) => !q.dead && !OBJECTS[q.k].zone && Math.abs(q.vx) + Math.abs(q.vy) > 1;
const flameLike = (q) => { const m = matOf(q); return m === 'flame' || m === 'fire' || m === 'ember'; };
/** take over a moving object: new vector, new owner, and it may hit anybody again */
export function take(s, q, own, vx, vy) {
  q.vx = vx; q.vy = vy; q.own = own; q.mask = 0;
  if (q.life > 0) q.life = Math.max(q.life, q.t + 50);
  if (OBJECTS[q.k].turned) OBJECTS[q.k].turned(s, q);
}
/** wind picks up what blows through it. `el` is '', 'heat', 'cold' or 'wet' and wears off */
const taint = (ticks) => {
  const on = (name) => (s, o, pow, q) => { if (q.wind) return; if (o.d.el !== name) emit(s, 'a_taint', { x: o.x, y: o.y, el: name }); o.d.el = name; o.d.elt = ticks; };
  return { heat: on('heat'), cold: on('cold'), wet: on('wet') };
};
const wear = (o) => { if (o.d.elt > 0 && --o.d.elt === 0) o.d.el = ''; };
const carry = { heat: { burn: 60 }, cold: { chill: 90 }, wet: { wet: 200 } };

/** distance along and across a lane, from its centre */
const laneAt = (d, o, x, y) => { const rx = x - o.x, ry = y - o.y; return [rx * d.ux + ry * d.uy, ry * d.ux - rx * d.uy]; };
const inLane = (o, x, y, pad) => { const [u, v] = laneAt(o.d, o, x, y); return Math.abs(u) < o.d.L / 2 + pad * 0.5 && Math.abs(v) < o.d.W / 2 + pad; };
function aimLane(o, a) {
  const d = o.d; d.a = ((Math.round(a) % 360) + 360) % 360; d.ux = cosd(d.a); d.uy = -sind(d.a);
  o.w = Math.abs(d.ux) * d.L + Math.abs(d.uy) * d.W; o.h = Math.abs(d.uy) * d.L + Math.abs(d.ux) * d.W;
}
const worldAngle = (f, a) => (f.face > 0 ? a : 180 - a);

/** A stream of wind. Pushes both fighters, everything loose, and the flames on the floor. */
defineObject('a_lane', {
  mat: 'air', zone: 1, life: 270, max: 3,
  tick(s, o) {
    const d = o.d; wear(o);
    for (const f of s.f) if (inLane(o, f.x, f.y - 46, 26)) windOn(f, d.ux, d.uy, 0.55 + 0.65 * d.r, 5 + 6 * d.r);
    for (const q of s.o) if (mute(q) && inLane(o, q.x, q.y, 8)) { q.vx += d.ux * (0.15 + 0.25 * d.r); q.vy += d.uy * (0.15 + 0.25 * d.r); }
    if (o.t % 9 === 0) for (const k of [-1, 0, 1]) { // three short boxes follow the slant better than one big one
      const x = o.x + d.ux * d.L * k * 0.33, y = o.y + d.uy * d.L * k * 0.33, w = Math.abs(d.ux) * d.L * 0.34 + Math.abs(d.uy) * d.W, h = Math.abs(d.uy) * d.L * 0.34 + Math.abs(d.ux) * d.W;
      verb(s, 'force', x, y, w, h, 0.4 + 0.5 * d.r, { i: o.own, dx: d.ux, dy: d.uy, skip: o.id, wind: 1, floor: Math.abs(d.ux) > 0.5, fighters: false });
      if (d.el && o.t % 18 === 0) verb(s, d.el, x, y, w, h, 1, { i: o.own, skip: o.id, wind: 1 });
    }
  },
  on: { ...taint(70), force(s, o, pow, q) { if (!q.wind && pow >= 2 && (q.dx || 0) * o.d.ux + (q.dy || 0) * o.d.uy < -0.6) o.life = Math.min(o.life, o.t + 20); } }, // a strong headwind breaks it up
});

/** The column Lift leaves behind: launches once, then holds people up. */
defineObject('a_draft', {
  mat: 'air', zone: 1, w: 66, h: 230, life: 50, max: 1,
  tick(s, o) {
    wear(o);
    for (const f of s.f) if (Math.abs(f.x - o.x) < 46 && f.y > o.y - o.h / 2) { windOn(f, 0, -1, 0.85, 8); if (o.d.el === 'heat' && o.t % 10 === 0) status(s, f, 'burn', 40); }
    if (o.t % 9 === 0) verb(s, 'force', o.x, o.y, o.w, o.h, 1, { i: o.own, dx: 0, dy: -1, skip: o.id, wind: 1, floor: false, fighters: false });
  },
  hit: (s, o, v) => (o.t > 10 ? null : { dmg: o.d.dmg, stun: 34, block: 13, kb: [0.6, -o.d.r], launch: 1, el: 'air', dir: sign(v.x - s.f[o.own].x), from: s.f[o.own].x, status: carry[o.d.el] }),
  landed(s, o, v, r) { const f = s.f[o.own]; if (r === 'hit' && f.st === 'move' && f.m === 'a_lift') f.iasa = Math.min(f.iasa, Math.max(f.t + 1, 26)); },
  on: taint(60),
});

/** Paring Wind's crescent: flies on a bend, cuts loose things, stops on anything solid. */
defineObject('a_crescent', {
  mat: 'air', w: 34, h: 34, life: 66, max: 2,
  tick(s, o) {
    const d = o.d; wear(o); d.a += d.c; const v = d.v, a = Math.round(d.a); o.vx = cosd(a) * v; o.vy = -sind(a) * v;
    for (const q of s.o) {
      if (q === o || q.dead || !overlap(o.x, o.y, 26, 26, q.x, q.y, q.w, q.h)) continue;
      const D = OBJECTS[q.k], solid = isSolid(q); if (!solid && (!D.strikable || o.cd['c' + q.id])) continue;
      o.cd['c' + q.id] = 1; blow(s, o, q, 0.5, o.vx / v, o.vy / v);
      strikeObj(s, q, null, { dmg: 18, el: 'air', sharp: 1, verb: d.el || undefined, vpow: 1 });
      if (solid) return kill(s, o, 'cut');
    }
  },
  hit: (s, o) => ({ dmg: o.d.dmg, stun: 18, block: 9, kb: [4, -4], el: 'air', status: carry[o.d.el] }),
  landed: (s, o) => kill(s, o, 'cut'), floor: (s, o) => kill(s, o, 'cut'),
  turned(s, o) { o.d.a = atan2d(-o.vy, o.vx); o.d.v = clamp(len(o.vx, o.vy), 6, 15); o.d.c = 0; },
  on: { ...taint(90), force(s, o, pow, q) { const d = o.d, x = o.vx + (q.dx || 0) * pow * 3, y = o.vy + (q.dy || 0) * pow * 3; if (x || y) { d.a = atan2d(-y, x); d.v = clamp(len(x, y), 6, 15); } } },
});

/** A springy pocket of air. Whoever or whatever runs into it comes back faster. Any sharp hit pops it. */
defineObject('a_cushion', {
  mat: 'air', zone: 1, w: 66, h: 66, life: 330, max: 2, strikable: true, hp: 10,
  init(s, o) { o.d = { n: [0, 0], v: [0, 0], c: [0, 0], uses: 4, sq: 0, sx: 1, sy: 0, el: '', elt: 0, ...o.d }; },
  tick(s, o) {
    const d = o.d; wear(o); if (d.sq > 0) d.sq--;
    o.vx = Math.abs(o.vx) < 0.1 ? 0 : o.vx * 0.9; o.vy = Math.abs(o.vy) < 0.1 ? 0 : o.vy * 0.9; o.y = clamp(o.y, C.CEIL, -o.h / 2);
    if (d.uses <= 0) return d.sq > 0 ? undefined : kill(s, o, 'spent');
    for (const f of s.f) {
      const i = f.i; if (d.c[i] > 0) d.c[i]--;
      if (d.n[i] > 0) { d.n[i]--; if (f.st === 'move' || f.st === 'idle') f.vx = d.v[i]; continue; } // holds against a step that keeps walking into it
      if (d.c[i] > 0 || f.st === 'held' || f.st === 'down' || f.fx.root > 0 || !overlap(o.x, o.y, o.w, o.h, f.x + f.vx, f.y - 46 + f.vy, C.FW, C.FH)) continue;
      const down = !f.ground && f.vy > 2.5 && f.y < o.y + 14, into = Math.abs(f.vx) > 3 && f.vx * (o.x - f.x) > 0;
      if (!down && !into) continue;
      if (down) { f.vy = -clamp(f.vy * 1.1 + 2, 9.5, 16); f.vx *= 1.08; } else { f.vx = -sign(f.vx) * clamp(Math.abs(f.vx) * 1.12 + 1.5, 6, TOP); d.v[i] = f.vx; d.n[i] = f.st === 'hit' ? 0 : 5; if (f.st === 'hit') { f.vy = Math.min(f.vy, -4.5); f.ground = 0; f.on = 0; f.stun = Math.max(f.stun, 16); } }
      d.c[i] = 16; this.spring(s, o, down ? 0 : sign(f.vx), down ? -1 : 0);
      if (d.el === 'heat') status(s, f, 'burn', 60); if (d.el === 'wet') status(s, f, 'wet', 200);
    }
    for (const q of s.o) {
      const c = 'b' + q.id; if (!loose(q) || o.cd[c] > s.tick || !overlap(o.x, o.y, o.w, o.h, q.x + q.vx, q.y + q.vy, q.w, q.h)) continue;
      const top = q.vy > 1 && q.y < o.y - o.h * 0.2, into = q.vx * (o.x - q.x) > 0; if (!top && !into) continue;
      o.cd[c] = s.tick + 14; const vx = top ? q.vx : -q.vx * 1.1, vy = top ? -Math.abs(q.vy) * 1.05 - 1 : q.vy;
      take(s, q, o.own, vx, vy); this.spring(s, o, top ? 0 : sign(vx), top ? -1 : 0);
    }
  },
  spring(s, o, x, y) { const d = o.d; d.uses--; d.sq = 14; d.sx = x; d.sy = y; emit(s, 'a_bounce', { x: o.x, y: o.y, dx: x, dy: y }); },
  struck: (s, o, f, h) => h.el === 'air' && !h.sharp, // soft air only nudges it; everything else is sharp enough
  gone(s, o, why) {
    if (why !== 'broken') return;
    for (const f of s.f) if (len(f.x - o.x, f.y - 46 - o.y) < 100) push(f, sign(f.x - o.x) * 6, -3); // it pops outward, at everyone
    verb(s, 'force', o.x, o.y, 160, 120, 1.2, { i: o.own, dx: 0, dy: -1, skip: o.id, floor: false });
  },
  on: { ...taint(200), cold: (s, o) => kill(s, o, 'cold'), force(s, o, pow, q) { o.vx = clamp(o.vx + (q.dx || 0) * pow * 2.2, -9, 9); o.vy = clamp(o.vy + (q.dy || 0) * pow * 2.2, -9, 9); } },
});

/** A knot of emptiness. Drags everything towards its centre, both fighters included. */
defineObject('a_hollow', {
  mat: 'void', zone: 1, w: 320, h: 320, life: 46, max: 1,
  tick(s, o) {
    const p = o.d.r;
    for (const f of s.f) {
      const x = o.x - f.x, y = o.y - (f.y - 46), l = len(x, y); if (l > 175 || l < 10) continue;
      windOn(f, x / l, y / l, (0.8 + 1.1 * p) * (1.1 - l / 220), 9); if (l < 60) starve(s, f);
    }
    for (const q of s.o) {
      if (q === o || q.dead) continue; const x = o.x - q.x, y = o.y - q.y, l = len(x, y); if (l > 175) continue;
      if (flameLike(q) && l < 80) { kill(s, q, 'snuffed'); continue; }
      if (l > 14) blow(s, o, q, 0.5 + 0.7 * p, x / l, y / l);
    }
    snuffFloor(s, o.x, o.y + 110 > 0 ? 200 : 0);
  },
});
function snuffFloor(s, x, w) { if (w) for (let c = cellOf(x - w / 2); c <= cellOf(x + w / 2); c++) if (s.fl[c] === FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; } }
/** no air: burning stops, breath does not come back, and a fighter who runs on flame loses some */
function starve(s, f) { f.fx.burn = 0; f.breathT = 0; if (f.res.flame > 0 && s.tick % 16 === 0) { f.res.flame = Math.max(0, f.res.flame - 1); emit(s, 'a_snuff', { i: f.i, x: f.x, y: f.y - 60 }); } }

/** Carousel: catches what flies in, spins it, and lets go all at once. */
defineObject('a_carousel', {
  mat: 'air', zone: 1, w: 130, h: 120, max: 1,
  init(s, o) { o.d = { c: [], n: 30, a: 0, el: '', elt: 0, ...o.d }; },
  tick(s, o) {
    const d = o.d; wear(o);
    for (const q of s.o) if (q !== o && loose(q) && (!isSolid(q) || q.w * q.h <= 4900) && d.c.length < 5 && !d.c.some((e) => e[0] === q.id) && overlap(o.x, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) {
      d.c.push([q.id, atan2d(q.y - o.y, q.x - o.x)]); emit(s, 'a_catch', { x: q.x, y: q.y });
    }
    d.c = d.c.filter((e) => {
      const q = byId(s, e[0]); if (!q) return false;
      e[1] = (e[1] + 23) % 360; q.x = o.x + cosd(e[1]) * 46; q.y = Math.min(-q.h / 2 - 2, o.y + sind(e[1]) * 34); q.vx = 0; q.vy = 0; q.mask = 3; q.own = o.own; if (q.t > 1) q.t--;
      return true;
    });
    if (o.t >= d.n) this.release(s, o);
  },
  release(s, o) {
    const d = o.d, x = cosd(d.a), y = -sind(d.a);
    for (const e of d.c) { const q = byId(s, e[0]); if (q) { q.x = o.x + x * 30; take(s, q, o.own, x * 12, y * 12); if (d.el && OBJECTS[q.k].on && OBJECTS[q.k].on[d.el]) OBJECTS[q.k].on[d.el](s, q, 1, { i: o.own }); } }
    d.got = d.c.length; d.c = [];
    emit(s, 'a_gust', { x: o.x + x * 40, y: o.y + y * 40, a: d.a, r: 1, w: 150 });
    verb(s, 'force', o.x + x * 90, o.y + y * 90, 150, 120, 1, { i: o.own, dx: x, dy: y, skip: o.id });
    for (const f of s.f) if (len(f.x - o.x, f.y - 46 - o.y) < 110) push(f, x * 7, y * 7); // an empty release is still a shove, for both
    kill(s, o, 'release');
  },
  gone(s, o, why) { if (why !== 'release') for (const e of o.d.c) { const q = byId(s, e[0]); if (q) take(s, q, o.own, 0, 2); } },
  on: taint(90),
});

/** Dust Devil: a walking twister. It becomes whatever it walks over. */
const twist = { heat: { burn: 100 }, wet: { wet: 240 }, sand: { slow: 70 }, charge: { slow: 50 } };
/** what a foreign verb does to the twister. Water on a burning one puts it out in a puff of steam */
const become = (el) => (s, o, pow, q) => {
  if (q.wind) return;
  if (el === 'wet' && o.d.el === 'heat') { o.d.el = ''; o.d.elt = 0; s.want.push(['steam', o.x, 4]); return; }
  o.d.el = el; o.d.elt = 130; emit(s, 'a_taint', { x: o.x, y: o.y, el });
};
defineObject('a_devil', {
  mat: 'air', zone: 1, w: 50, h: 150, life: 230, max: 1, hurtsOwner: true,
  init(s, o) { o.d = { el: '', elt: 0, v: 3, again: 0, ...o.d }; },
  tick(s, o) {
    const d = o.d, floor = floorAt(s, o.x); o.y = -o.h / 2; o.vy = 0; o.vx = d.v; wear(o);
    const pick = floor === FL.FIRE ? 'heat' : floor === FL.WET ? 'wet' : floor === FL.SAND ? 'sand' : '';
    if (pick && pick !== d.el) { d.el = pick; emit(s, 'a_taint', { x: o.x, y: o.y, el: pick }); } if (pick) d.elt = 110;
    if (floor === FL.ICE && d.el === 'wet') return kill(s, o, 'cold');
    if (Math.abs(o.x) > C.HALF - 30) { o.x = sign(o.x) * (C.HALF - 30); d.v = -d.v; }
    for (const q of s.o) {
      if (q === o || q.dead) continue;
      if (isSolid(q)) { if (q.y + q.h / 2 > -40 && overlap(o.x + d.v * 3, o.y, 40, o.h, q.x, q.y, q.w, q.h) && d.v * (q.x - o.x) > 0) { blow(s, o, q, 1, sign(d.v), 0); if (d.el && d.el !== 'sand' && OBJECTS[q.k].on && OBJECTS[q.k].on[d.el]) OBJECTS[q.k].on[d.el](s, q, 1, { i: o.own }); d.v = -d.v; } } // rock turns it round
      else if (overlap(o.x, o.y, o.w + 30, o.h, q.x, q.y, q.w, q.h)) blow(s, o, q, 0.8, (o.x - q.x) / 60, -0.8);
    }
    if ((d.el === 'heat' || d.el === 'wet' || d.el === 'charge') && o.t % 12 === 0) verb(s, d.el, o.x, o.y, 44, o.h, 1, { i: o.own, skip: o.id, wind: 1, fighters: d.el !== 'charge' });
    if (d.again > 0 && --d.again === 0) o.mask = 0;
    for (const f of s.f) if (Math.abs(f.x - o.x) < 44 && f.y > -170) windOn(f, sign(o.x - f.x) * 0.5, -0.85, 0.8, 7);
  },
  hit: (s, o, v) => (o.t < 8 || (v.i === o.own && o.d.el !== 'heat' && o.d.el !== 'charge') ? null
    : { dmg: o.d.dmg + (o.d.el === 'heat' || o.d.el === 'charge' ? 16 : 0), stun: 26, block: 10, kb: [2, -8], launch: 1, el: o.d.el === 'heat' ? 'fire' : o.d.el === 'charge' ? 'bolt' : o.d.el === 'wet' ? 'water' : 'air', status: twist[o.d.el], dir: sign(o.d.v) }),
  landed(s, o) { o.d.again = 55; o.d.dmg = Math.max(12, o.d.dmg - 8); },
  gone(s, o, why) { if (why === 'cold') { paint(s, o.x, 80, FL.ICE); emit(s, 'freeze', { x: o.x, w: 80 }); } },
  on: {
    heat: become('heat'), wet: become('wet'), charge: become('charge'),
    cold: (s, o) => kill(s, o, 'cold'),
    force(s, o, pow, q) { o.d.v = clamp(o.d.v + (q.dx || 0) * pow * 1.6, -7, 7); },
  },
});

/** Late Arrival's gust: runs along the path Ilo has just taken. */
defineObject('a_echo', {
  mat: 'air', zone: 1, w: 56, h: 88, max: 1,
  init(s, o) { o.d = { p: [], k: 0, dx: 1, dy: 0, u: 0, ...o.d }; o.life = o.d.k + Math.ceil(o.d.p.length / 2) * 2 + 6; },
  tick(s, o) {
    const d = o.d, u = (o.t - d.k) / 2, n = d.p.length / 2 - 1; d.u = u; if (u < 0) return; if (u >= n) return kill(s, o, 'time'); // plays back faster than it happened
    const j = Math.floor(u), k = u - j, x = d.p[j * 2] + (d.p[j * 2 + 2] - d.p[j * 2]) * k, y = d.p[j * 2 + 1] + (d.p[j * 2 + 3] - d.p[j * 2 + 1]) * k;
    const l = len(x - o.x, y - 46 - o.y); if (l > 1) { d.dx = (x - o.x) / l; d.dy = (y - 46 - o.y) / l; } o.x = x; o.y = y - 46;
    if (o.t % 5 === 0) verb(s, 'force', o.x, o.y, 90, 90, 1, { i: o.own, dx: d.dx, dy: d.dy, skip: o.id, wind: 1, fighters: false });
  },
  hit: (s, o) => (o.d.u < 0 ? null : { dmg: o.d.dmg, stun: 24, block: 12, kb: [Math.max(5, Math.abs(o.d.dx) * 13), Math.min(-3.5, o.d.dy * 11)], launch: 1, el: 'air', push: 8, dir: Math.abs(o.d.dx) > 0.15 ? sign(o.d.dx) : undefined, from: o.x - o.d.dx * 40 }),
});

/** Turning Season: wind over the whole stage. Its direction is a function of the turn number, so everybody can read ahead. */
export const seasonAngle = (d, turn) => (((d.a0 + d.rot * 90 * (turn - d.t0)) % 360) + 360) % 360;
defineObject('a_season', {
  mat: 'sky', zone: 1, w: 1280, h: 620, life: 640, max: 1,
  tick(s, o) {
    const d = o.d, k = s.turn - d.t0; if (k >= d.n) return kill(s, o, 'time');
    const a = seasonAngle(d, s.turn); if (a !== d.a) emit(s, 'a_turn', { a }); d.a = a; d.next = seasonAngle(d, s.turn + 1); d.left = d.n - k;
    const x = cosd(a), y = -sind(a);
    for (const f of s.f) { windOn(f, x, y, 0.95, 9); if (y > 0.5 && f.ground && f.st !== 'hit') f.vx *= 0.94; } // a wind from above presses feet into the floor
    for (const q of s.o) if (q !== o && !q.dead) { if (mute(q)) { q.vx += x * 0.25; q.vy += y * 0.25; } else if (o.t % 9 === 0 && q.k !== 'a_lane') blow(s, o, q, 0.5, x, y); }
    if (o.t % 20 === 0 && Math.abs(x) > 0.5) verb(s, 'force', 0, -5, 1280, 10, 1, { i: 7, dx: x, dy: 0, wind: 1, skip: o.id, fighters: false });
  },
});

/** The blast of Everything Leaves: for a third of a second the whole stage blows one way. */
defineObject('a_gale', {
  mat: 'sky', zone: 1, w: 1280, h: 620, life: 28, max: 1,
  tick(s, o) { const { ux, uy } = o.d; for (const f of s.f) windOn(f, ux, uy, 0.45, 13); for (const q of s.o) if (mute(q)) { q.vx += ux * 0.4; q.vy += uy * 0.4; } },
});

/** Nothing At All: a dome with no air in it. Then the air comes back. */
defineObject('a_dome', {
  mat: 'void', zone: 1, w: 360, h: 330, life: 72, max: 1,
  tick(s, o) {
    const R = 180, t = o.t;
    for (const q of s.o) {
      if (q === o || q.dead || len(q.x - o.x, q.y - o.y) > R) continue; const D = OBJECTS[q.k];
      if (flameLike(q) || (matOf(q) === 'air' && D.zone)) { kill(s, q, 'snuffed'); continue; } // Ilo's own wind dies in here too
      if (!D.zone && !isSolid(q)) { q.vx *= 0.7; q.vy = q.vy * 0.75 + 1.6; if (q.y + q.h / 2 > -6) kill(s, q, 'dropped'); }
    }
    snuffFloor(s, o.x, R * 2);
    for (const f of s.f) {
      const l = len(f.x - o.x, f.y - 46 - o.y); if (l > R) continue; starve(s, f);
      if (f.i !== o.own && t % 14 === 0 && t < 60 && f.inv <= 0) { f.hp = Math.max(1, f.hp - 7); emit(s, 'a_gasp', { i: f.i, x: f.x, y: f.y - 70 }); }
    }
    if (t === 62) emit(s, 'a_clap', { x: o.x, y: o.y, r: R });
  },
  hit(s, o, v) {
    if (o.t < 62 || o.t > 65 || len(v.x - o.x, v.y - 46 - o.y) > 195) return null;
    return { dmg: o.d.dmg, stun: 40, block: 18, kb: [Math.min(10, Math.abs(v.x - o.x) / 14), -9], launch: 1, kd: 1, el: 'air', dir: sign(o.x - v.x), from: o.x };
  },
});

// ───────────────────────── moves ─────────────────────────
const slide = 1;
/** solids still stop a move that slips through people */
function bump(s, f) {
  for (const q of s.o) {
    if (!isSolid(q)) continue; const L = q.x - q.w / 2 - 17, R = q.x + q.w / 2 + 17, nx = f.x + f.vx;
    if (nx <= L || nx >= R || f.y <= q.y - q.h / 2 + 6 || f.y - C.FH >= q.y + q.h / 2) continue;
    const from = f.x < q.x ? -1 : 1; f.x = from < 0 ? L : R; if (f.vx * from < 0) f.vx = 0;
  }
}
const anchorOf = (s, f, o) => {
  let best = null, bd = 250;
  if (f.p.k === 0) for (const q of s.o) if (isSolid(q)) { const d = len(q.x - f.x, q.y - f.y + 46); if (d < bd) { bd = d; best = q; } }
  if (best) return { id: best.id, x: best.x, y: best.y, w: best.w, h: best.h };
  return len(o.x - f.x, o.y - f.y) < 230 ? { id: 0, x: o.x, y: o.y - 46, w: C.FW, h: C.FH } : null;
};
const anchorPos = (s, f, o, id) => { if (!id) return [o.x, o.y - 46]; const q = byId(s, id); return q ? [q.x, q.y] : null; };

const common = commons({
  step: {
    name: 'Circle Step', keepFace: 0, desc: 'A quick curling step. About half of its speed stays with you afterwards, so steps stack up. Stepping against your own motion is how you brake.',
    len: (s, f) => 7 + Math.round(Math.abs(f.p.d) / 17),
    tick(s, f, o, t) { const v = (f.p.d / (f.iasa - 4)) * f.face; if (t === 2) push(f, v, 0); if (t === f.iasa - 2) f.vx -= v * 0.4; },
    anim: (f) => (f.p.d >= 0 ? [[0, 'a_walkA'], [3, 'a_curl'], [Math.round(f.iasa * 0.6), 'a_walkB'], [f.iasa, 'a_walkA']] : [[0, 'a_walkB'], [3, 'a_curlBack'], [f.iasa, 'a_walkA']]),
    ai: { role: 'move', range: [90, 600] },
  },
  leap: {
    desc: 'Spring any way you like and keep the speed you already had. Ilo has four air actions, but each jump in the air is weaker than the last.',
    params: [{ id: 'a', type: 'aim', name: 'Direction', min: 0, max: 180, def: 60, pow: 1, powMin: 20, powDef: 75, arc: 1 }], slide,
    tick(s, f, o, t) {
      if (f.pend || t < (f.ground ? 4 : 2)) return; f.pend = 'up';
      const [x, y] = aim(f, f.p.a), v = 16 * (0.45 + (f.p.ar / 100) * 0.55) * (f.ground ? 1 : 0.62 + 0.09 * f.airOpts);
      f.vy = f.vy > 0 ? 0 : f.vy * 0.35; f.ground = 0; f.on = 0; push(f, x * v * 0.7, y * v); emit(s, 'jump', { i: f.i, x: f.x, y: f.y });
    },
    anim: [[0, 'crouch'], [4, 'a_spiralUp'], [9, 'rise']], ai: { role: 'move', range: [120, 500] },
  },
  plunge: {
    slide, desc: 'Drop straight to the floor. Part of the fall turns into running speed when you land.',
    tick(s, f, o, t) { if (t === 2) { f.vx *= 0.75; f.vy = Math.max(f.vy, 15); } },
    onLand(s, f) { f.iasa = f.t + 4; push(f, (Math.abs(f.vx) > 1 ? sign(f.vx) : f.face) * 4, 0); },
    anim: [[0, 'tuck'], [3, 'a_drop']],
  },
  wait: {
    name: 'Drift', slide, desc: 'Ride the speed you have and watch. In the air you glide: the faster you are going, the slower you sink.',
    tick(s, f) { if (!f.ground) f.vy = Math.min(f.vy, Math.max(1.6, 5.5 - Math.abs(f.vx) * 0.4) - 0.62); },
    anim: (f) => (!f.ground ? [[0, 'a_glide']] : Math.abs(f.vx) > 2 ? [[0, 'a_walkA'], [7, 'a_walkB'], [14, 'a_walkA'], [21, 'a_walkB'], [28, 'a_walkA']] : [[0, 'a_ready']]),
  },
  guard: { desc: 'Plant your feet and block in front of you. This throws away your speed. The wrong height still blocks, but costs triple chip and double Poise. Grabs go through. Set Read to the tick you expect the hit: within 2 ticks is a perfect guard.' },
  roll: {
    desc: 'Slip through strikes and even through the opponent. You come out with most of the speed you went in with. Grabs and late strikes catch the end.',
    start(s, f) { f.res.sv = f.vx; },
    tick(s, f, o, t) { if (t >= 3 && t <= 17) f.vx = (f.p.d / 15) * f.face; if (t === 18) f.vx = f.res.sv * 0.7 + sign(f.p.d) * f.face; bump(s, f); },
    anim: [[0, 'a_walkA'], [4, 'a_slip'], [10, 'a_curl'], [16, 'a_walkB'], [27, 'a_ready']],
  },
  grab: {
    name: 'Turnabout', slide, startup: 6, throwDmg: 78, desc: 'Take hold, whirl them right round you and let go at the angle you choose. The faster you arrived, the farther they fly. Goes through guard; loses to strikes and jumps.',
    hits: [{ at: [6, 8], box: [30, -52, 46, 50], h: 'grab', dmg: 0, stun: 60, kb: [0, 0], stop: 6, onHit(s, a, v) { a.res.sv = Math.abs(a.vx); v.st = 'held'; v.t = 0; v.vx = 0; v.vy = 0; a.t = 9; a.pend = 'throw'; a.vx = 0; } }],
    tick(s, f, v, t) {
      if (f.pend !== 'throw') return;
      if (t < 20) { v.st = 'held'; v.t = 0; v.x = f.x + f.face * cosd((t - 9) * 36) * 38; v.y = f.y; v.vx = 0; v.vy = 0; if (t === 10) f.iasa = 27; }
      if (t === 20) {
        f.pend = null; v.st = 'idle'; const [x, y] = aim(f, f.p.a), p = Math.min(17, 12 + f.res.sv * 0.4); v.x = f.x + (x < 0 ? -30 : 30);
        strike(s, v, { dmg: this.throwDmg + Math.round(Math.min(14, f.res.sv)), stun: 25, kb: [Math.abs(x) * p, Math.min(-3.5, y * p)], launch: 1, kd: 1, wall: 1, el: 'air' }, { i: f.i, x: f.x, dir: x < 0 ? -1 : 1, key: 'grab', o: 1 });
        emit(s, 'a_gust', { x: f.x + x * 30, y: f.y - 56 + y * 30, a: worldAngle(f, f.p.a), r: 0.9, w: 130 });
      }
    },
    onHit: 27, anim: [[0, 'a_ready'], [5, 'grabReach'], [9, 'a_holdA'], [13, 'a_holdB'], [18, 'a_holdA'], [21, 'a_release'], [28, 'a_walkA']],
    ai: { role: 'grab', range: [0, 66] },
  },
});

const moves = [
  ...common,
  // ── strikes ──
  {
    id: 'a_brush', name: 'Brush', cat: 'strike', air: 'b', startup: 6, active: 4, recovery: 10, slide, onHit: 15, onBlock: 18,
    desc: 'A quick palm that shoves more than it hurts. More power pushes them farther and pushes you back too. Shove them into a wall or a rock and the wall does the damage. Weak against anyone rooted or armoured.',
    params: [{ id: 'a', type: 'aim', name: 'Push', min: -40, max: 80, def: 0, pow: 1, powMin: 20, powDef: 55 }],
    hits(s, f) { const a = f.p.a, r = f.p.ar / 100; return [{ at: [6, 9], box: [36 + cosd(a) * 12, -58 - sind(a) * 36, 76, 46], dmg: Math.round(39 * tail(f)), stun: 17, block: 9, kb: [3.6 + r * 8.6 * cosd(a), a > 25 ? -4 - r * 6 * sind(a) : -4], el: 'air', push: 4.5 + r * 4, verb: 'force', vpow: 0.6 + r }]; },
    tick(s, f, o, t) {
      if (t !== 6) return; const [x, y] = aim(f, f.p.a), r = f.p.ar / 100;
      verb(s, 'force', f.x + x * 90, f.y - 56 + y * 70, 180, 80, 0.6 + r, { i: f.i, dx: x, dy: y }); push(f, -x * r * 3, -y * r * 4);
      emit(s, 'a_gust', { i: f.i, x: f.x + x * 40, y: f.y - 58 + y * 40, a: worldAngle(f, f.p.a), r, w: 90 + r * 90 });
    },
    anim: [[0, 'a_ready'], [3, 'a_coil'], [6, 'a_palm'], [10, 'a_palmOut'], [15, 'a_walkB'], [20, 'a_ready']], ai: { role: 'poke', range: [0, 82] },
  },
  {
    id: 'a_pin', name: 'Pinwheel', cat: 'strike', air: 'b', startup: 7, active: 6, recovery: 13, slide, grav: 0.6, onHit: 21, onBlock: 25,
    desc: 'A whirling kick that hits as hard as you are fast. Aim down on the ground for a low sweep; from the air it is an overhead. At full tilt it knocks them down. Standing still it is feeble, so stop Ilo first.',
    params: [{ id: 'a', type: 'aim', name: 'Direction', min: -60, max: 60, def: 0 }],
    hits(s, f) {
      const a = f.p.a, low = f.ground && a <= -25, k = speedOf(f), fast = k >= 11;
      return [{ at: [7, 12], box: low ? [34, -14, 86, 30] : a > 25 ? [24, -80, 74, 74] : [28, f.ground ? -56 : -44, 82, 58], dmg: Math.round(45 * tail(f)), stun: 22, block: 13, h: low ? 'low' : f.ground ? 'mid' : 'high', kb: [5 + Math.min(6, k * 0.35), a > 25 ? -8 : -5], launch: fast || a > 25, kd: fast, el: 'air', verb: 'force', vpow: 0.8 + k / 12 }];
    },
    tick(s, f, o, t) { if (t === 4) { const [x, y] = aim(f, f.p.a), low = f.ground && f.p.a <= 25; push(f, x * 3, y * 5, !low); emit(s, 'a_spin', { i: f.i, x: f.x, y: f.y - 46, r: tail(f) - 1 }); } },
    anim: (f) => (f.ground && f.p.a <= -25 ? [[0, 'a_coil'], [4, 'a_sweepIn'], [7, 'a_sweep'], [11, 'a_sweepOut'], [18, 'crouch'], [26, 'a_ready']]
      : [[0, 'a_coil'], [4, 'a_pinTuck'], [7, 'a_pinOpen'], [10, 'a_pinTurn'], [13, 'a_pinOpen2'], [18, 'a_pinTuck'], [26, 'a_walkA']]),
    ai: { role: 'heavy', range: [0, 110] },
  },
  {
    id: 'a_lift', name: 'Lift', cat: 'element', air: 'g', startup: 12, active: 1, recovery: 24, slide,
    desc: 'The air under a chosen spot rushes upward and throws whoever stands there. The column stays for a moment and holds up anyone in the air. They can see it stir: one step to the side beats it.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: 30, max: 230, def: near(30, 230), unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 0, max: 100, def: 60, unit: '' }],
    tick(s, f, o, t) {
      if (t === 2) { f.res.sv = clamp(f.x + f.p.d * f.face, -610, 610); emit(s, 'a_warn', { x: f.res.sv, y: 0 }); }
      if (t === 12) { spawn(s, 'a_draft', { own: f.i, x: f.res.sv, y: -115, d: { r: 8 + f.p.h * 0.05, dmg: Math.round(42 * tail(f)), el: '', elt: 0 } }); emit(s, 'a_lift', { x: f.res.sv, r: f.p.h / 100 }); }
    },
    anim: [[0, 'a_walkA'], [5, 'a_scoop'], [11, 'a_scoop'], [14, 'a_raise'], [24, 'a_raise'], [36, 'a_ready']], ai: { role: 'launch', range: [30, 230] },
  },
  {
    id: 'a_paring', name: 'Paring Wind', cat: 'element', air: 'b', startup: 11, active: 1, recovery: 17, slide,
    desc: 'A thin crescent of wind that flies on a curve you choose. Quick and light. Anything solid stops it, and only two can be out at once.',
    params: [{ id: 'a', type: 'aim', name: 'Angle', min: -45, max: 80, def: 0 }, { id: 'c', type: 'slider', name: 'Curve', min: -100, max: 100, def: 0, unit: '' }],
    tick(s, f, o, t) {
      if (t !== 11) return; const [x, y] = aim(f, f.p.a), v = 8 + Math.min(4, speedOf(f) * 0.3);
      spawn(s, 'a_crescent', { own: f.i, x: f.x + x * 30, y: Math.min(-20, f.y - 58 + y * 30), vx: x * v, vy: y * v, d: { a: worldAngle(f, f.p.a), c: (f.p.c / 100) * 2.4 * f.face, v, dmg: Math.round(34 * tail(f)), el: '', elt: 0 } });
    },
    anim: [[0, 'a_coil'], [6, 'a_reap'], [11, 'a_reapOut'], [17, 'a_reapOut'], [29, 'a_ready']], ai: { role: 'zone', range: [140, 480] },
  },
  {
    id: 'a_still', name: 'Still Eye', cat: 'strike', air: 'b', startup: 6, active: 4, recovery: 22, slide, grav: 0.2, onBlock: 28,
    desc: 'Stop dead and let all your speed out at once in every direction. The faster you were, the wider and harder the burst. Afterwards you have nothing left. If they block it or wait it out, you are theirs.',
    hits(s, f, o) { const k = f.res.eye || 0, w = 110 + k * 13; return [{ at: [6, 9], box: [0, -48, w, Math.min(250, w)], dmg: Math.round(Math.min(90, 31 + k * 4.8)), stun: 26, block: 15, kb: [6 + k * 0.55, -6], launch: k > 5 ? 1 : 0, kd: k > 11 ? 1 : 0, el: 'air', sharp: 1, dir: sign(o.x - f.x) * f.face, verb: 'force', vpow: 1 + k / 9 }]; },
    tick(s, f, o, t) {
      if (t !== 6) return; f.res.eye = Math.round(speedOf(f) * 10) / 10; const k = f.res.eye; f.vx = 0; f.vy = Math.min(f.vy, 0) * 0.2;
      for (const x of [-1, 1]) verb(s, 'force', f.x + x * (40 + k * 5), f.y - 48, 80 + k * 10, 110, 1 + k / 9, { i: f.i, dx: x, dy: -0.3 });
      emit(s, 'a_burst', { i: f.i, x: f.x, y: f.y - 48, r: 55 + k * 6.5 });
    },
    anim: [[0, 'a_walkA'], [3, 'a_gather'], [6, 'a_open'], [12, 'a_open'], [22, 'a_spent'], [32, 'a_ready']], ai: { role: 'reversal', range: [0, 130] },
  },
  // ── wind that stays ──
  {
    id: 'a_lane', name: 'Slipstream', cat: 'element', air: 'b', startup: 8, active: 1, recovery: 12, slide, intr: 14,
    desc: 'Lay a stream of wind. It pushes everything along it: you, them, rocks, fire, shots. It is not only yours, so they can ride it as well. Up to three at once.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: -220, max: 340, def: near(-220, 340, -40), unit: 'px', spot: 1 }, { id: 'a', type: 'aim', name: 'Wind', min: -180, max: 180, def: 0, pow: 1, powMin: 20, powDef: 80 }],
    tick(s, f, o, t) {
      if (t !== 8) return; const a = worldAngle(f, f.p.a), up = Math.abs(sind(a));
      const l = spawn(s, 'a_lane', { own: f.i, x: clamp(f.x + f.p.d * f.face, -600, 600), y: Math.min(-50 - up * 90, f.y - 46), d: { L: 290, W: 82, r: f.p.ar / 100, a: 0, ux: 1, uy: 0, el: '', elt: 0 } });
      aimLane(l, a); emit(s, 'a_laid', { x: l.x, y: l.y, a: l.d.a, L: l.d.L, r: l.d.r });
    },
    anim: [[0, 'a_walkA'], [4, 'a_drawIn'], [8, 'a_drawOut'], [14, 'a_drawOut'], [21, 'a_ready']], ai: { role: 'setup', range: [120, 600] },
  },
  {
    id: 'a_cushion', name: 'Cushion', cat: 'element', air: 'b', startup: 9, active: 1, recovery: 12, slide, intr: 16,
    desc: 'Leave a springy pocket of air. Anything that runs or falls into it bounces back faster: you, them, boulders, shots. Four bounces, and any sharp hit pops it.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: -180, max: 300, def: near(-180, 300, 90), unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 0, max: 240, def: 0, unit: 'px' }],
    tick(s, f, o, t) { if (t === 9) spawn(s, 'a_cushion', { own: f.i, x: clamp(f.x + f.p.d * f.face, -600, 600), y: -33 - f.p.h }); },
    anim: [[0, 'a_walkA'], [5, 'a_gather'], [9, 'a_press'], [15, 'a_press'], [22, 'a_ready']], ai: { role: 'setup', range: [100, 500] },
  },
  {
    id: 'a_hollow', name: 'Hollow', cat: 'element', air: 'b', startup: 13, active: 1, recovery: 14, slide,
    desc: 'Pull the air out of one point. Everything nearby is dragged in for a moment, you as well, and flames there go out. Rooted or guarding feet resist it.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: 20, max: 330, def: near(20, 330, -50), unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 0, max: 220, def: 50, unit: 'px' }],
    tick(s, f, o, t) { if (t === 13) spawn(s, 'a_hollow', { own: f.i, x: clamp(f.x + f.p.d * f.face, -620, 620), y: -f.p.h, d: { r: 0.7 } }); },
    anim: [[0, 'a_walkB'], [6, 'a_drawOut'], [13, 'a_pull'], [20, 'a_pull'], [28, 'a_ready']], ai: { role: 'setup', range: [70, 380] },
  },
  {
    id: 'a_devil', name: 'Dust Devil', cat: 'element', air: 'g', startup: 14, active: 1, recovery: 17, slide,
    desc: 'Send a small twister walking. It turns into whatever it walks over: flames, water or sand. A burning one hurts Ilo too. Rock turns it around and cold drops it.',
    params: [{ id: 'v', type: 'slider', name: 'Speed', min: -100, max: 100, def: 45, unit: '' }],
    tick(s, f, o, t) { if (t === 14) { const g = f.p.v < 0 ? -1 : 1; spawn(s, 'a_devil', { own: f.i, x: clamp(f.x + f.face * g * 60, -600, 600), y: -75, d: { v: f.face * g * (1.2 + Math.abs(f.p.v) * 0.045), dmg: Math.round(26 * tail(f)) } }); } },
    anim: [[0, 'a_walkA'], [6, 'a_coil'], [10, 'a_twirl'], [14, 'a_raise'], [22, 'a_raise'], [32, 'a_ready']], ai: { role: 'zone', range: [120, 480] },
  },
  {
    id: 'a_carousel', name: 'Carousel', cat: 'element', air: 'b', startup: 9, active: 1, recovery: 16, slide, intr: 18,
    desc: 'A whirl of air that catches anything thrown into it, spins it, and flings it where and when you choose. Caught shots become yours. Against someone who throws nothing it is only a shove.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: -60, max: 170, def: 50, unit: 'px', spot: 1 }, { id: 'a', type: 'aim', name: 'Release', min: -180, max: 180, def: 0 }, { id: 'n', type: 'slider', name: 'Hold', min: 8, max: 60, def: 30, unit: 't', timing: 1 }],
    tick(s, f, o, t) { if (t === 9) spawn(s, 'a_carousel', { own: f.i, x: clamp(f.x + f.p.d * f.face, -580, 580), y: Math.min(-62, f.y - 52), d: { a: worldAngle(f, f.p.a), n: f.p.n } }); },
    anim: [[0, 'a_walkB'], [4, 'a_coil'], [9, 'a_twirl'], [15, 'a_drawOut'], [26, 'a_ready']], ai: { role: 'guard', range: [150, 700] },
  },
  {
    id: 'a_second', name: 'Second Opinion', cat: 'element', air: 'b', startup: 5, active: 6, recovery: 14, slide,
    desc: 'Pick out one moving thing and give it a new direction. It is yours now and it can hit its thrower. If nothing is moving when you look, you have wasted the turn.',
    params: [{ id: 'k', type: 'toggle', name: 'Which', opts: ['Nearest you', 'Nearest them'], def: 0 }, { id: 'a', type: 'aim', name: 'New way', min: -180, max: 180, def: 0, pow: 1, powMin: 30, powDef: 80 }],
    tick(s, f, o, t) {
      if (f.pend || t < 5 || t > 10) return; const c = f.p.k ? o : f; let best = null, bd = 460;
      for (const q of s.o) if (loose(q)) { const d = len(q.x - c.x, q.y - c.y + 46); if (d < bd) { bd = d; best = q; } }
      if (!best) { if (t === 10) emit(s, 'a_fizzle', { x: f.x + f.face * 34, y: f.y - 70 }); return; }
      const [x, y] = aim(f, f.p.a), v = Math.max(8, len(best.vx, best.vy)) * (0.5 + (f.p.ar / 100) * 0.75); f.pend = 'done'; f.iasa = Math.min(f.iasa, t + 9);
      take(s, best, f.i, x * v, y * v); emit(s, 'a_take', { i: f.i, x: best.x, y: best.y, x0: f.x + f.face * 34, y0: f.y - 72, a: worldAngle(f, f.p.a) });
    },
    anim: [[0, 'a_ready'], [4, 'a_point'], [9, 'a_flick'], [16, 'a_flick'], [25, 'a_ready']], ai: { role: 'guard', range: [120, 700] },
  },
  {
    id: 'a_late', name: 'Late Arrival', cat: 'element', air: 'b', startup: 9, active: 1, recovery: 13, slide, nofeint: 1,
    desc: 'The path you have just travelled happens again as a gust that sweeps people along it. Move first, then use this. They saw where you went, so they know where it will blow.',
    params: [{ id: 'n', type: 'slider', name: 'Delay', min: 0, max: 45, def: 4, unit: 't', timing: 1 }],
    can(s, f) { const p = f.res.path; let l = 0; for (let k = 2; k < p.length; k += 2) l += len(p[k] - p[k - 2], p[k + 1] - p[k - 1]); return l > 80 ? true : 'You have hardly moved'; },
    start(s, f) { f.res.sp = f.res.path.slice(); },
    tick(s, f, o, t) { if (t !== 9 || !f.res.sp) return; const p = f.res.sp; f.res.sp = 0; spawn(s, 'a_echo', { own: f.i, x: p[0], y: p[1] - 46, d: { p, k: f.p.n, dmg: Math.round(26 * tail(f)) } }); },
    anim: [[0, 'a_walkA'], [4, 'a_drawIn'], [9, 'a_beckon'], [15, 'a_beckon'], [23, 'a_ready']], ai: { role: 'setup', range: [0, 420] },
  },
  // ── getting about ──
  {
    id: 'a_round', name: 'Round Step', cat: 'move', air: 'g', startup: 3, active: 12, recovery: 9, slide, phase: 1, inv: [4, 10], keepFace: 0,
    intr: (f) => f.iasa, desc: 'Curl around them and come out behind, still moving. Only works close by. Strikes miss you in the middle of it, but a late or wide hit, or a grab as you arrive, does not.',
    params: [{ id: 'd', type: 'slider', name: 'Come out', min: 40, max: 150, def: 60, unit: 'px' }],
    can: (s, f, o) => (gap(f, o) <= 190 ? true : 'Too far away'),
    start(s, f, o) { f.res.sv = Math.abs(f.vx); f.res.dir = sign(o.x - f.x); },
    tick(s, f, o, t) {
      const g = f.res.dir;
      if (t >= 3 && t <= 14) { const to = clamp(o.x + g * f.p.d, -620, 620); f.vx = clamp((to - f.x) / (15 - t), -24, 24); }
      if (t === 15) f.vx = g * Math.max(3, Math.min(TOP, f.res.sv * 0.9 + 2)); bump(s, f);
    },
    anim: [[0, 'a_walkA'], [3, 'a_curl'], [7, 'a_slip'], [11, 'a_pinTurn'], [15, 'a_walkB'], [24, 'a_ready']], ai: { role: 'guard', range: [0, 150] },
  },
  {
    id: 'a_sling', name: 'Slingshot', cat: 'move', air: 'b', airCost: 1, startup: 6, active: 0, recovery: 8, total: 1, slide, phase: 1, grav: 0,
    intr: (f) => f.iasa, len: () => 34, desc: 'Swing round the nearest rock, wall of ice or anything solid, even one of theirs, and leave faster in the direction you choose. With nothing solid near you swing round the opponent. You are easy to hit on the way out.',
    params: [{ id: 'k', type: 'toggle', name: 'Around', opts: ['Nearest solid', 'Opponent'], def: 0 }, { id: 'a', type: 'aim', name: 'Leave', min: -20, max: 200, def: 20 }],
    can(s, f, o) { return s.o.some((q) => isSolid(q) && len(q.x - f.x, q.y - f.y + 46) < 250) || len(o.x - f.x, o.y - f.y) < 230 ? true : 'Nothing to swing around'; },
    tick(s, f, o, t) {
      if (t < 6) return bump(s, f); let L = f.res.sl;
      if (t === 6) {
        const A = anchorOf(s, f, o); if (!A) { f.iasa = 14; f.pend = 'out'; return; }
        // the way out decides where on the loop to let go; a path that would end under the floor ends beside the anchor instead
        const [ex, ey] = aim(f, f.p.a), dir = f.x <= A.x ? 1 : -1, th = atan2d(f.y - 46 - A.y, f.x - A.x);
        let to = dir > 0 ? atan2d(-ex, ey) : atan2d(ex, -ey); if (sind(to) > 0.2) to = ex < 0 ? 180 : 0;
        let sw = (((to - th) * dir) % 360 + 360) % 360; if (sw < 45) sw += 360; const n = Math.max(5, Math.round(sw / 24));
        L = f.res.sl = { id: A.id, rx: Math.max(62, A.w / 2 + 28), ry: A.h / 2 + 50, th, dir, sw, n, v: Math.min(TOP, Math.max(6, len(f.vx, f.vy)) * 1.4 + 1.5), ex, ey };
        f.iasa = 6 + n + 8; emit(s, 'a_sling', { i: f.i, x: A.x, y: A.y, r: L.rx });
      }
      if (f.pend === 'out' || !L) return bump(s, f);
      const k = t - 5, P = anchorPos(s, f, o, L.id);
      if (P && k <= L.n) {
        const a = Math.round(L.th + (L.dir * L.sw * k) / L.n), x = clamp(P[0] + cosd(a) * L.rx, -620, 620), y = Math.min(0, P[1] + sind(a) * L.ry + 46);
        f.vx = clamp(x - f.x, -34, 34) / 0.99; f.vy = clamp(y - f.y, -34, 34); if (f.vy < -0.5 && f.ground) { f.ground = 0; f.on = 0; } return;
      }
      if (!P) f.iasa = Math.min(f.iasa, t + 9); // the anchor broke: thrown off early with whatever you had
      f.pend = 'out'; f.res.sl = 0; f.vx = L.ex * L.v; f.vy = L.ey * L.v; if (f.vy < 0) { f.ground = 0; f.on = 0; } cap(f); bump(s, f); emit(s, 'a_gust', { x: f.x, y: f.y - 46, a: worldAngle(f, f.p.a), r: 0.8, w: 120 });
    },
    anim: (f) => { const n = f.iasa - 14; return [[0, 'a_walkA'], [6, 'a_orbitA'], [6 + Math.round(n * 0.5), 'a_orbitB'], [6 + n, 'a_fly'], [f.iasa, 'a_fly']]; }, ai: { role: 'move', range: [60, 400] },
  },
  {
    id: 'a_feather', name: 'Featherfall', cat: 'move', air: 'b', airCost: 1, startup: 3, active: 0, recovery: 0, total: 1, slide, grav: 0.07,
    intr: () => 10, len: (s, f) => f.p.n, desc: 'Weigh almost nothing for a while and lean whichever way you like. Wind carries you much farther like this. You cannot dodge while you float, so anything aimed up at you will land.',
    params: [{ id: 'n', type: 'slider', name: 'Time', min: 12, max: 44, def: 24, unit: 't' }, { id: 'l', type: 'slider', name: 'Lean', min: -100, max: 100, def: 40, unit: '' }],
    tick(s, f, o, t) { if (t === 3) { if (f.ground) { f.vy = -5.5; f.ground = 0; f.on = 0; } else f.vy *= f.vy > 0 ? 0.25 : 0.6; } if (t > 3 && Math.abs(f.vx) < 9) f.vx += (f.p.l / 100) * 0.26 * f.face; },
    onLand(s, f) { if (f.t > 6) f.iasa = Math.min(f.iasa, f.t + 3); },
    anim: (f) => [[0, 'a_walkA'], [4, 'a_floatA'], [Math.round(f.iasa * 0.55), 'a_floatB'], [f.iasa, 'a_floatA']], ai: { role: 'move', range: [100, 600] },
  },
  {
    id: 'a_glide', name: 'Long Glide', cat: 'move', air: 'b', airCost: 1, startup: 4, active: 0, recovery: 0, total: 34, slide, grav: 0, intr: 18,
    desc: 'Draw a curve through the air: the way you set off and the way you finish. Diving gains speed, climbing spends it. The line is easy to read, so they may be waiting at the end of it.',
    params: [{ id: 'a', type: 'aim', name: 'Set off', min: -80, max: 180, def: (s, f) => (f.ground ? 50 : -30) }, { id: 'b', type: 'aim', name: 'Finish', min: -80, max: 180, def: 10 }],
    tick(s, f, o, t) {
      if (f.pend === 'down' || t < 4) return; if (t === 4) f.res.sv = clamp(len(f.vx, f.vy), 7, TOP - 2);
      const a = f.p.a + ((f.p.b - f.p.a) * Math.min(1, (t - 4) / 22)), [x, y] = aim(f, a); f.res.sv = clamp(f.res.sv + y * 0.24, 4, TOP);
      f.vx = x * f.res.sv; f.vy = y * f.res.sv; if (f.vy < 0 && f.ground) { f.ground = 0; f.on = 0; }
    },
    onLand(s, f) { if (f.t < 6) return; f.pend = 'down'; f.vx = sign(f.vx || f.face) * f.res.sv * 0.85; f.iasa = Math.min(f.iasa, f.t + 7); },
    anim: [[0, 'a_walkA'], [4, 'a_spiralUp'], [9, 'a_fly'], [22, 'a_glide'], [34, 'a_glide']], ai: { role: 'move', range: [160, 640] },
  },
  // ── signature defence ──
  {
    id: 'a_borrow', name: 'Borrow', cat: 'guard', air: 'b', startup: 4, active: 14, recovery: 14, slide, intr: (f) => f.iasa,
    desc: 'Wait for a strike, slip aside, and take the motion out of it: their speed becomes yours and they are left standing. A fast attack makes you rich, a slow one gives almost nothing. Loses to grabs, lightning and patience.',
    params: [{ id: 'k', type: 'toggle', name: 'Leave', opts: ['Past them', 'Away'], def: 0 }],
    counter(s, f, a, h, src) {
      if (f.t < 4 || f.t > 17 || h.h === 'grab' || h.el === 'bolt') return null;
      const q = src.o && typeof src.o === 'object' ? src.o : null, from = q || a; if (!from) return null;
      const got = Math.min(16, len(from.vx, from.vy) + Math.abs((h.kb && h.kb[0]) || 0) * 0.35), side = sign(from.x - f.x) * (f.p.k ? -1 : 1);
      if (!q || !OBJECTS[q.k].zone) { from.vx = 0; from.vy = 0; }
      const vx = f.vx * 0.5 + side * got; gain(f, 6 + got);
      force(s, f, 'a_taken', { g: Math.round(got) }); f.vx = clamp(vx, -TOP, TOP); f.inv = Math.max(f.inv, 9); s.stop = Math.max(s.stop, 8);
      emit(s, 'a_borrow', { i: f.i, x: from.x, y: q ? q.y : from.y - 56, x1: f.x, y1: f.y - 56, r: got }); return 'borrow';
    },
    anim: [[0, 'a_ready'], [4, 'a_waitPalm'], [10, 'a_waitPalm2'], [17, 'a_waitPalm'], [24, 'a_walkA'], [32, 'a_ready']], ai: { role: 'guard', range: [0, 260] },
  },
  {
    id: 'a_taken', name: 'Borrowed', cat: 'move', hidden: 1, air: 'b', startup: 0, active: 0, recovery: 8, total: 1, slide, phase: 1, len: (s, f) => (f.p.g >= 5 ? 7 : 11), desc: 'The motion you took.',
    tick: (s, f) => bump(s, f), anim: [[0, 'a_waitPalm2'], [3, 'a_slip'], [8, 'a_curl'], [12, 'a_walkA']], ai: { role: 'guard' },
  },
  // ── supers ──
  {
    id: 'a_season', name: 'Turning Season', cat: 'super', air: 'b', startup: 9, active: 1, recovery: 16, slide, cost: { spirit: 100 },
    desc: 'The whole stage gets a wind. Every turn it swings a quarter of the way round, and both players can see where it will blow next. Whoever plans for it wins with it.',
    params: [{ id: 'k', type: 'choice', name: 'Starts', opts: ['Forward', 'Up', 'Back', 'Down'], def: 0 }, { id: 'r', type: 'toggle', name: 'Turns', opts: ['Over the top', 'Under'], def: 0 }],
    can: (s) => (objs(s, 'a_season').length ? 'The wind is already turning' : true),
    tick(s, f, o, t) { if (t === 9) { const a = worldAngle(f, f.p.k * 90) % 360; spawn(s, 'a_season', { own: f.i, x: 0, y: -310, d: { a0: a, a, next: a, rot: (f.p.r ? -1 : 1) * f.face, t0: s.turn, n: 9, left: 9 } }); emit(s, 'a_turn', { a }); } },
    anim: [[0, 'a_gather'], [5, 'a_twirl'], [9, 'a_heaven'], [19, 'a_heaven'], [26, 'a_ready']], ai: { role: 'setup', range: [150, 700] },
  },
  {
    id: 'a_everything', name: 'Everything Leaves', cat: 'super', air: 'b', startup: 15, active: 3, recovery: 22, slide, grav: 0.2, cost: { spirit: 200 }, onHit: 32,
    desc: 'One breath across the whole stage. They fly, and so does every loose rock, flame, shot and cloud, all the same way. Bring a wall, or a lot of rubble. It can be blocked.',
    params: [{ id: 'a', type: 'aim', name: 'Out', min: -180, max: 180, def: 10 }],
    tick(s, f, o, t) {
      if (t !== 15) return; const [x, y] = aim(f, f.p.a), W = worldAngle(f, f.p.a);
      const r = strike(s, o, { dmg: 134 + Math.round(6 * tail(f)), stun: 34, block: 22, chip: 18, kb: [Math.abs(x) * 17, Math.min(-5, y * 15)], launch: 1, kd: 1, push: 12, el: 'air', stop: 14 }, { i: f.i, x: o.x - x * 60, dir: x < 0 ? -1 : 1, key: this.id });
      if (r === 'hit') f.iasa = Math.min(f.iasa, this.onHit);
      for (const q of s.o) {
        if (q.dead) continue; if (q.k === 'a_lane') { aimLane(q, W); continue; } // the streams all swing round to join it
        if (OBJECTS[q.k].zone || isSolid(q)) { q.cd['vforce' + f.i] = 0; blow(s, { own: f.i }, q, 3, x, y); } else take(s, q, f.i, x * 15, y * 15);
      }
      for (let k = 0; k < 3; k++) verb(s, 'force', 0, -5, 1280, 10, 3, { i: 8, dx: x, dy: 0, fighters: false });
      push(f, x * 6, y * 6); spawn(s, 'a_gale', { own: f.i, x: 0, y: -310, d: { ux: x, uy: y } }); emit(s, 'a_fling', { i: f.i, x: f.x + x * 30, y: f.y - 60 + y * 30, a: W });
    },
    anim: [[0, 'a_gather'], [6, 'a_spiralDown'], [11, 'a_spiralDown'], [15, 'a_heave'], [26, 'a_heave'], [40, 'a_spent']], ai: { role: 'super', range: [0, 900] },
  },
  {
    id: 'a_nothing', name: 'Nothing At All', cat: 'super', air: 'b', startup: 10, active: 1, recovery: 17, slide, cost: { spirit: 100 },
    desc: 'All the air leaves a wide dome around you. Flames die, shots drop, nobody gets their breath back, and there is no sound. A second later the air slams back in and crushes whoever is still inside. Get out before it does.',
    params: [], tick(s, f, o, t) { if (t === 10) { spawn(s, 'a_dome', { own: f.i, x: f.x, y: Math.min(-90, f.y - 60), d: { dmg: 138 } }); emit(s, 'a_vacuum', { i: f.i, x: f.x, y: f.y - 60 }); } },
    anim: [[0, 'a_open'], [6, 'a_gather'], [10, 'a_hush'], [20, 'a_hush'], [28, 'a_ready']], ai: { role: 'super', range: [0, 150] },
  },
];

defineFighter('air', {
  name: 'Ilo', epithet: 'Never where the blow was sent',
  blurb: 'Speed is everything. It carries from one turn to the next, every move adds to it, and it is what makes your hits hurt. Shove people into walls, lay down wind, bounce off it, and send their own attacks back. Standing still, you are nobody.',
  hp: 850, airOpts: 4, difficulty: 4,
  init: () => ({ path: [], cb: 0, on: 0, sv: 0, eye: 0, dir: 1, sl: 0, sp: 0 }),
  upkeep(s, f, o) {
    const r = f.res, m = moveOf(f), acting = f.st === 'move' || f.st === 'idle';
    // light body: every knockback lands a quarter harder. t is 0 on the tick of a hit; combo changes catch throws, which land earlier in the tick
    if (f.st === 'hit' && (f.t === 0 || f.combo !== r.cb)) { f.vx *= 1.25; if (f.vy < 0) f.vy *= 1.25; }
    r.cb = f.st === 'hit' ? f.combo : 0;
    // `phase` lets a move through people, and the engine lets it through floors made of rock as well: stay on what we stood on
    if (m && m.phase && f.st === 'move' && r.on && !f.ground && f.vy >= 0) {
      const q = byId(s, r.on), top = q ? q.y - q.h / 2 : 0;
      if (q && isSolid(q) && Math.abs(f.x - q.x) < q.w / 2 + 17 && Math.abs(f.y - top) < 14) { f.y = top; f.vy = 0; f.ground = 1; f.on = q.id; }
    }
    r.on = f.on;
    // tailwind: physics has already slowed an idle or flying body, so give that back and take a much smaller toll
    if (acting && !(f.fx.root > 0) && !(f.fx.frozen > 0)) {
      if (f.ground) {
        const fr = f.on ? 0.82 : friction(floorAt(s, f.x - f.vx)), sl = m && m.slide && f.st === 'move';
        if (f.st === 'idle') f.vx /= fr;
        if (sl || f.st === 'idle') f.vx *= 1 - (1 - fr) * 0.1;
        if (Math.abs(f.vx) < 0.15) f.vx = 0;
        if (!(m && (m.phase || m.cat === 'strike')) && o.ground && Math.abs(o.x - f.x) < 38 && f.vx * (o.x - f.x) > 0) f.vx *= 0.82; // running into somebody spends it
      } else f.vx *= 1.0075;
      cap(f);
    }
    if (s.tick % 3 === 0) { r.path.push(Math.round(f.x), Math.round(f.y)); if (r.path.length > 28) r.path.splice(0, 2); }
  },
  gauges(s, f) {
    const v = Math.round(speedOf(f) * 10) / 10, n = objs(s, 'a_lane', f.i).length;
    return [
      { id: 'tail', label: 'Tailwind', kind: 'bar', v, max: TOP, color: '#cbb8ff', hint: 'Damage x' + (Math.round(tail(f) * 10) / 10) + '. Speed carries into your next move; the most you can get is x1.9.' },
      { id: 'lanes', label: 'Lanes', kind: 'pips', v: n, max: 3, color: '#dfe6f2', hint: 'Wind streams you have laid. A fourth replaces the oldest.' },
    ];
  },
  moves,
});
