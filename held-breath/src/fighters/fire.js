// VESK, fire. Owns time: a public count of Flame that every attack spends.
// f.res: flame 0-6 | rush 0-3 consecutive attacks | pw rush used by the current move | gut this move ended in Gutter
//        ia last iasa we agreed with | L how far the current flame reaches | volt 0-2, vt, vx held lightning | rest: per move
import {
  defineFighter, defineObject, OBJECTS, commons, mkStep, mkLeap, mkGrab, spawn, kill, emit, strike, strikeObj, verb,
  isSolid, objs, foe, moveOf, hurtbox, aim, matOf, FL, CELLS, cellOf, cellX, paint, clamp, sign, overlap, len, atan2d, C,
} from '../sim/index.js';

export const MAXFLAME = 6, MAXRUSH = 3, GUTTER = 18;
const HIP = 46, HEEL = 44; // flames start at the hip and become visible at the extended heel or fist

// ───────────────────────── geometry ─────────────────────────
/** where a ray enters and leaves a box grown by pad: [in, out] or null */
function rayBox(x0, y0, dx, dy, bx, by, bw, bh, pad) {
  let a = 0, b = 1e9; const hw = bw / 2 + pad, hh = bh / 2 + pad, rx = bx - x0, ry = by - y0;
  if (Math.abs(dx) < 1e-6) { if (Math.abs(rx) >= hw) return null; }
  else { const p = (rx - hw) / dx, q = (rx + hw) / dx; a = Math.max(a, Math.min(p, q)); b = Math.min(b, Math.max(p, q)); }
  if (Math.abs(dy) < 1e-6) { if (Math.abs(ry) >= hh) return null; }
  else { const p = (ry - hh) / dy, q = (ry + hh) / dy; a = Math.max(a, Math.min(p, q)); b = Math.min(b, Math.max(p, q)); }
  return a < b ? [a, b] : null;
}
/** follow a ray until a solid, the floor or the stage edge ends it */
function trace(s, x, y, dx, dy, max, pad, skip) {
  let L = max, hit = null;
  if (dy > 1e-6) L = Math.min(L, Math.max(0, -y) / dy);
  if (Math.abs(dx) > 1e-6) L = Math.min(L, Math.max(0, (C.HALF * sign(dx) - x) / dx));
  for (const o of s.o) {
    if (o.dead || o.id === skip || !isSolid(o)) continue;
    const r = rayBox(x, y, dx, dy, o.x, o.y, o.w, o.h, pad); if (r && r[0] < L) { L = r[0]; hit = o; }
  }
  return { L, hit };
}
/** a hit where a straight flame from the hip first meets the foe, or nothing. pierce: trace() already dealt with walls */
function lineHit(f, o, deg, reach, pad, oy, h) {
  const [dx, dy] = aim(f, deg), [bx, by, bw, bh] = hurtbox(o), r = rayBox(f.x, f.y - oy, dx, dy, bx, by, bw, bh, pad);
  if (!r || r[0] > reach) return null;
  const q = Math.min(r[0] + 3, (r[0] + r[1]) / 2);
  return { ...h, pierce: 1, box: [dx * q * f.face, -oy + dy * q, pad * 2, pad * 2] };
}
/** the same for a cone that widens from w0 to w1 (half widths) over `max` */
function coneHit(f, o, deg, reach, max, w0, w1, oy, h) {
  const [dx, dy] = aim(f, deg), [bx, by, bw, bh] = hurtbox(o);
  for (let d = 16; d <= reach; d += 14) {
    const w = (w0 + ((w1 - w0) * d) / max) * 2, x = f.x + dx * d, y = f.y - oy + dy * d;
    if (overlap(x, y, w, w, bx, by, bw, bh)) return { ...h, pierce: 1, box: [dx * d * f.face, -oy + dy * d, w, w] };
  }
  return null;
}
/** default aim: straight at the foe */
const atFoe = (min, max, oy = HIP) => (s, f, o) => {
  let a = atan2d(-((o.y - 46) - (f.y - oy)), Math.max(1, Math.abs(o.x - f.x))); if (a > 180) a -= 360;
  return clamp(a, min, max);
};

// ───────────────────────── flame, rush, gutter ─────────────────────────
const sunUp = (s) => s.o.some((o) => o.k === 'f_sun' && !o.dead);
const price = (s, m) => Math.max(0, (m.flame || 0) - (sunUp(s) ? 1 : 0));
/** pay Flame. Reaching 0 is Gutter: this move recovers 18 ticks slower and the rush is over. */
function spend(s, f, n) {
  const r = f.res; if (n <= 0) return;
  r.flame = Math.max(0, r.flame - n); emit(s, 'f_spend', { i: f.i, n, v: r.flame, x: f.x, y: f.y - 50 });
  if (r.flame === 0) gutter(s, f);
}
function gutter(s, f) {
  const r = f.res; if (r.gut) return;
  r.gut = 1; r.rush = 0; f.iasa += GUTTER; r.ia = f.iasa; emit(s, 'f_gutter', { i: f.i, x: f.x, y: f.y - 50 });
}
export function refuel(s, f, n) {
  const r = f.res, b = r.flame; r.flame = clamp(r.flame + n, 0, MAXFLAME);
  if (r.flame > b) emit(s, 'f_refuel', { i: f.i, n: r.flame - b, v: r.flame, x: f.x, y: f.y - 50 });
}
const power = (f) => 1 + 0.15 * (f.res.pw || 0);
/** the brand on this fighter goes off on the next tick */
const pop = (s, v) => { for (const o of s.o) if (!o.dead && o.k === 'f_brand' && o.d.v === v.i && o.t > 8) o.d.go = 1; };
/** a fire hit: scaled by rush, burns, heats what it touches, sets off a brand */
const F = (f, dmg, h) => {
  const own = h.onHit;
  return {
    el: 'fire', verb: 'heat', vpow: 1, ...h, dmg: Math.round(dmg * power(f)), status: { burn: 48, ...(h.status || {}) },
    onHit(s, a, v, q) { pop(s, v); if (own) own(s, a, v, q); },
  };
};
/** Wraps a move that spends Flame. atk: raises the rush; hold: leaves it alone; neither: it is lost (see upkeep). */
function burn(d) {
  const { start, tick, can, len: dl } = d;
  const base = d.total ?? d.startup + d.active + d.recovery, mid = d.startup + d.active + Math.ceil(d.recovery * 0.5);
  const atk = d.atk ?? 1;
  return {
    ...d, atk, fuel: 1, len: (s, f) => (dl ? dl(s, f) : base),
    intr: (f) => Math.min(f.iasa, (typeof d.intr === 'function' ? d.intr(f) : d.intr ?? mid) + (f.res.gut ? GUTTER : 0)),
    can(s, f, o) { const n = price(s, this); if (f.res.flame < n) return 'Needs ' + n + ' Flame'; return can ? can.call(this, s, f, o) : true; },
    start(s, f, o) {
      const r = f.res; r.gut = 0; r.pw = 0; r.L = 0;
      if (atk) {
        r.pw = r.rush;
        // a soaked Vesk wastes the head start on drying himself
        if (f.fx.wet > 0) { r.pw = 0; f.fx.wet = 0; emit(s, 'steam', { x: f.x, y: f.y - 50 }); }
        r.rush = Math.min(MAXRUSH, r.rush + 1);
      }
      r.ia = f.iasa; spend(s, f, price(s, this));
      f.t = r.pw; // the head start: nothing in a flame move may happen before tick 4
      if (start) start.call(this, s, f, o);
      r.ia = f.iasa;
    },
    tick(s, f, o, t) {
      // contact lets the engine shorten the move; a guttering body still pays its 18 ticks
      const r = f.res; if (r.gut && f.iasa < r.ia) f.iasa += GUTTER; r.ia = f.iasa;
      if (tick) tick.call(this, s, f, o, t);
    },
  };
}
/** light dry floor cells; wet ones only boil */
function ignite(s, x, w, i) {
  let n = 0; const a = cellOf(x - w / 2 + 1), b = cellOf(x + w / 2 - 1);
  for (let c = a; c <= b; c++) if (s.fl[c] === FL.DRY || s.fl[c] === FL.FIRE) { paint(s, cellX(c), 8, FL.FIRE); n++; }
  verb(s, 'heat', x, -6, w, 12, 1, { i, fighters: false });
  if (n) emit(s, 'f_ignite', { x, w });
}

// ───────────────────────── jets ─────────────────────────
/** keep the one visible flame of this fighter where it belongs; it dies by itself on the first tick nobody calls this */
function flare(s, f, x0, y0, dx, dy, L, R, w0, w1, look, wall = 0) {
  const p = { x: x0 + (dx * L) / 2, y: y0 + (dy * L) / 2, w: Math.abs(dx) * L + 12, h: Math.abs(dy) * L + 12 };
  const j = objs(s, 'f_jet', f.i)[0] || spawn(s, 'f_jet', { own: f.i, ...p, d: { cut: 0 } });
  Object.assign(j, p); Object.assign(j.d, { x0, y0, dx, dy, L, R, w0, w1, look, wall, on: 1, m: f.m });
}
/**
 * One tick of a flame leaving Vesk along an aim angle. Stops at solids (and works on them), heats everything on the way,
 * remembers its length in f.res.L and keeps one f_jet object in step for the look module and for water or wind to answer.
 */
function jet(s, f, deg, q) {
  const { reach, oy = HIP, pad = 9, pow = 1, dmg = 20, w0 = 8, w1 = 14, look = 0, skip, heatFloor = 1 } = q;
  const [dx, dy] = q.dir || aim(f, deg), x = f.x, y = f.y - oy, mine = objs(s, 'f_jet', f.i)[0]; let from = q.from ?? HEEL;
  const max = mine && mine.d.cut > s.tick ? Math.max(from, reach * 0.5) : reach;
  const { L, hit } = trace(s, x, y, dx, dy, max, pad * 0.5, skip);
  f.res.L = L; from = Math.min(from, L);
  for (let d = 24; d < L + 16; d += 40) {
    const w = 2 * (w0 + ((w1 - w0) * d) / reach), e = Math.min(d, L);
    verb(s, 'heat', x + dx * e, y + dy * e, Math.abs(dx) * 40 + w, Math.abs(dy) * 40 + w, pow, { i: f.i, dx: sign(dx), floor: heatFloor ? undefined : false });
  }
  const c = 'f' + f.i + f.m;
  for (const o of s.o) {
    if (o.dead || o === hit || !OBJECTS[o.k].strikable || o.cd[c] > s.tick || o.id === skip) continue;
    const r = rayBox(x, y, dx, dy, o.x, o.y, o.w, o.h, pad); if (!r || r[0] > L) continue;
    o.cd[c] = s.tick + 14; strikeObj(s, o, f, { dmg, el: 'fire', verb: 'heat', vpow: pow });
  }
  if (hit && !(hit.cd[c] > s.tick)) {
    hit.cd[c] = s.tick + (q.every || 14); emit(s, 'f_lick', { x: x + dx * L, y: y + dy * L, dir: sign(dx), pow });
    strikeObj(s, hit, f, { dmg, el: 'fire', verb: 'heat', vpow: pow });
  }
  flare(s, f, x + dx * from, y + dy * from, dx, dy, Math.max(0, L - from), Math.max(1, reach - from), w0, w1, look, hit ? 1 : 0);
  return hit;
}
const douse = (s, o) => { spawn(s, 'steam', { x: o.x, y: Math.min(-50, o.y), w: 70, h: 90, life: 130 }); kill(s, o, 'doused'); };

defineObject('f_jet', { // the visible flame, so that other elements have something to answer
  mat: 'fire', max: 1, zone: 1,
  tick(s, o) { const f = s.f[o.own]; if (!o.d.on || f.m !== o.d.m || f.st !== 'move') kill(s, o, 'out'); o.d.on = 0; },
  on: {
    wet(s, o) { if (o.d.cut <= s.tick) spawn(s, 'steam', { x: o.d.x0 + o.d.dx * o.d.L, y: Math.min(-50, o.y), w: 60, h: 80, life: 120 }); o.d.cut = s.tick + 12; },
    cold(s, o) { o.d.cut = s.tick + 12; },
    force(s, o, pow, q) { if (q.i !== o.own && (q.dx || 0) * o.d.dx < 0) o.d.cut = s.tick + 12; },
  },
});

// ───────────────────────── objects ─────────────────────────
/** nearest point of a body to a circle: explosions are round even though overlap tests are square */
const inRing = (o, v, r) => { const [x, y, w, h] = hurtbox(v), dx = Math.max(0, Math.abs(o.x - x) - w / 2), dy = Math.max(0, Math.abs(o.y - y) - h / 2); return dx * dx + dy * dy <= r * r; };

defineObject('f_blast', {
  mat: 'fire', zone: 1, life: 6, hurtsOwner: 1, // a blast does not care who lit it
  init(s, o) {
    emit(s, 'f_blast', { x: o.x, y: o.y, r: o.w / 2 });
    verb(s, 'heat', o.x, o.y, o.w, o.h, 2, { i: o.own, skip: o.id, fighters: false });
    for (const q of s.o.slice()) if (!q.dead && q !== o && OBJECTS[q.k].strikable && q.k !== 'f_kindle' && overlap(o.x, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) strikeObj(s, q, null, { dmg: 40, el: 'fire', verb: 'heat', vpow: 1 });
    if (o.y > -70) ignite(s, o.x, 60, o.own);
  },
  hit(s, o, v) {
    if (!inRing(o, v, o.w / 2)) return null;
    return { dmg: o.d.dmg, stun: 30, kb: [5, -9], launch: 1, el: 'fire', block: 14, dir: sign(v.x - o.x), from: o.x, status: { burn: 48 }, onHit: (q, a, w) => pop(q, w) };
  },
});
const blast = (s, x, y, own, r, dmg) => spawn(s, 'f_blast', { x, y, own, w: r * 2, h: r * 2, d: { dmg } });
const boom = (s, o) => { if (o.dead) return; kill(s, o, 'boom'); blast(s, o.x, o.y, o.own, 66, o.d.dmg); };

defineObject('f_kindle', { // a slow ember. Whoever shoved it last owns it.
  mat: 'fire', w: 20, h: 20, max: 3, strikable: true,
  tick(s, o) {
    if (o.t < o.d.fly) for (const q of s.o) if (!q.dead && isSolid(q) && overlap(o.x + o.vx, o.y, 16, 16, q.x, q.y, q.w, q.h)) { o.d.fly = o.t; o.vx = 0; }
    if (o.t === o.d.fly) { o.vx = 0; o.vy = 0; }
    if (o.t > o.d.fly) { o.vx *= 0.93; if (Math.abs(o.vx) < 0.05) o.vx = 0; o.vy = 0; o.y += (-26 - o.y) * 0.08; }
    if (o.t >= o.d.fuse) boom(s, o);
  },
  touch(s, o, f) { if (f.i !== o.own && o.t > o.d.arm && f.st !== 'down' && !(f.inv > 0)) boom(s, o); },
  struck(s, o, f, h) {
    if (h.el === 'fire' || h.el === 'bolt') return true; // the heat or charge that came with it has already answered
    if (f) { o.own = f.i; o.vx = f.face * 9; o.d.arm = o.t + 4; o.d.fly = Math.min(o.d.fly, o.t - 1); } return true;
  },
  wall(s, o) { o.vx *= -0.5; }, floor(s, o) { o.y = -o.h / 2; o.vy = 0; },
  on: {
    heat(s, o, pow, q) { if (!q.soft && o.t > 4) boom(s, o); }, charge(s, o) { boom(s, o); },
    wet(s, o) { douse(s, o); }, cold(s, o) { kill(s, o, 'snuffed'); },
    force(s, o, pow, q) { o.vx = clamp(o.vx + (q.dx || 0) * 6 * pow, -14, 14); o.d.fly = Math.min(o.d.fly, o.t - 1); if (q.i >= 0) { o.own = q.i; o.d.arm = Math.max(o.d.arm, o.t + 6); } },
  },
});

defineObject('f_wheel', { // a rolling ring. After it rebounds it is nobody's friend.
  mat: 'fire', w: 40, h: 40, life: 210, max: 2, grav: 0.42, strikable: true, hurtsOwner: 1,
  tick(s, o) {
    for (const q of s.o) if (!q.dead && isSolid(q) && overlap(o.x + o.vx, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) {
      const top = q.y - q.h / 2;
      if (top > -30 || (o.y < top && o.vy > 0)) { o.y = top - o.h / 2; o.vy = -o.d.hop; continue; } // climbs low plates, bounces off tops
      strikeObj(s, q, null, { dmg: 34, el: 'fire', verb: 'heat', vpow: 1 }); this.turn(s, o); break;
    }
    if (o.dead) return;
    if (o.y > -26) ignite(s, o.x, 20, o.own);
    verb(s, 'heat', o.x, o.y, o.w, o.h, 1, { i: o.own, skip: o.id, floor: false, fighters: false });
  },
  turn(s, o) { if (o.d.back) return kill(s, o, 'spent'); o.d.back = 1; o.vx *= -0.8; o.mask = 0; emit(s, 'f_bounce', { x: o.x, y: o.y }); },
  floor(s, o) { o.y = -o.h / 2; if (o.d.hop && o.vy > 1) { o.vy = -o.d.hop; emit(s, 'f_bounce', { x: o.x, y: 0 }); } else o.vy = 0; },
  wall(s, o) { this.turn(s, o); },
  hit(s, o, v) { if (v.i === o.own && !o.d.back) return null; return { dmg: o.d.dmg, stun: 22, block: 13, kb: [4, -4], el: 'fire', status: { burn: 60 }, onHit: (q, a, w) => pop(q, w) }; },
  landed(s, o) { kill(s, o, 'burst'); },
  struck(s, o, f, h) { if (h.el === 'fire') return true; if (f) { o.own = f.i; o.vx = f.face * Math.max(6, Math.abs(o.vx)); o.d.back = 0; o.mask = 0; } else kill(s, o, 'broken'); return true; },
  on: {
    wet(s, o) { douse(s, o); }, cold(s, o) { kill(s, o, 'snuffed'); },
    force(s, o, pow, q) { const v = o.vx; o.vx = clamp(o.vx + (q.dx || 0) * 3.5 * pow, -13, 13); if (v * o.vx < 0) { o.d.back = 1; o.mask = 0; } if (q.dy) o.vy += q.dy * 4 * pow; },
  },
});

defineObject('f_brand', { // an ember pressed into the foe: rides along until the next fire hit, or until it is wet
  mat: 'fire', w: 16, h: 16, life: 420, max: 1,
  tick(s, o) {
    const v = s.f[o.d.v]; o.x = v.x - v.face * 6; o.y = v.y - 62;
    if (v.fx.wet > 0 || v.fx.frozen > 0) return kill(s, o, 'doused');
    if (o.d.go && v.st !== 'block' && v.st !== 'down') {
      kill(s, o, 'boom'); emit(s, 'f_blast', { x: o.x, y: o.y, r: 48 }); const a = s.f[o.own];
      strike(s, v, { dmg: 46, stun: 28, kb: [4, -8], launch: 1, el: 'fire', stop: 8 }, { i: o.own, x: a.x, dir: sign(v.x - a.x), o: 1, key: 'f_brand' });
    }
  },
  wall() {}, floor() {},
  on: { wet(s, o) { douse(s, o); }, cold(s, o) { kill(s, o, 'snuffed'); }, charge(s, o) { o.d.go = 1; } },
});

defineObject('f_sun', { // Noon. Hot for everyone who is not standing in some solid thing's shade.
  mat: 'fire', w: 54, h: 54, life: 420, max: 1, zone: 1, hurtsOwner: 1,
  tick(s, o) {
    o.vx *= 0.9; if (Math.abs(o.x) > C.HALF - 30) { o.x = (C.HALF - 30) * sign(o.x); o.vx = 0; }
    if (o.t % 24 !== 0) return;
    verb(s, 'heat', o.x, -10, 420, 24, 1, { i: o.own, soft: 1, fighters: false });
    for (const q of s.o) if (!q.dead && q !== o && (matOf(q) === 'steam' || matOf(q) === 'mist') && Math.abs(q.x - o.x) < 260 && q.life) q.life = Math.min(q.life, q.t + 24);
    for (const f of s.f) {
      const dx = f.x - o.x, dy = f.y - 50 - o.y, d = Math.max(1, len(dx, dy)); if (f.inv > 0 || trace(s, o.x, o.y, dx / d, dy / d, d, 0).hit) continue;
      f.hp = Math.max(1, f.hp - 3); emit(s, 'f_scorch', { i: f.i, x: f.x, y: f.y - 60 });
    }
  },
  hit(s, o, v) { if (!inRing(o, v, 27)) return null; return { dmg: 70, stun: 26, kb: [6, -6], launch: 1, el: 'fire', dir: sign(v.x - o.x), from: o.x, status: { burn: 90 } }; },
  on: {
    wet(s, o, pow) { o.life = Math.max(1, o.life - 80 * pow); spawn(s, 'steam', { x: o.x, y: o.y, w: 90, h: 70, life: 150 }); },
    cold(s, o, pow) { o.life = Math.max(1, o.life - 80 * pow); },
    force(s, o, pow, q) { o.vx = clamp(o.vx + (q.dx || 0) * 3 * pow, -8, 8); },
  },
});

defineObject('f_pillar', {
  mat: 'fire', w: 34, h: 180, life: 10, zone: 1,
  init(s, o) { verb(s, 'heat', o.x, -90, o.w, 180, 2, { i: o.own, skip: o.id, fighters: false }); emit(s, 'f_erupt', { x: o.x }); },
  hit: (s, o) => ({ dmg: 74, stun: 30, block: 14, kb: [1.5, -9.5], launch: 1, el: 'fire', from: s.f[o.own].x, dir: s.f[o.own].face, status: { burn: 60 }, onHit: (q, a, w) => pop(q, w) }),
});
defineObject('f_chain', { // walks a queue of [x, object id or 0], one eruption every 3 ticks
  mat: 'none', w: 2, h: 2, max: 1, zone: 1,
  tick(s, o) {
    if (o.t % 3) return; const q = o.d.q.shift(); if (!q) return kill(s, o, 'done');
    if (q[1]) { const at = s.o.find((z) => z.id === q[1] && !z.dead); if (at) { kill(s, at, 'boom'); blast(s, at.x, at.y, o.own, 70, 74); } return; }
    const c = cellOf(q[0]); if (s.fl[c] === FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; }
    spawn(s, 'f_pillar', { x: q[0], y: -90, own: o.own });
  },
});

// Shapes only: they touch nothing, but being objects they also show up in the forecast.
defineObject('f_fork', { mat: 'none', w: 4, h: 4, life: 18, zone: 1 });
defineObject('f_sphere', { mat: 'none', w: 4, h: 4, life: 14, zone: 1 });

// ───────────────────────── move helpers ─────────────────────────
/** two straight legs from the heel; a solid grounds the bolt, the floor drinks it */
function lightningPath(s, f) {
  const p = f.p, x0 = f.x, y0 = f.y - HIP, [ax, ay] = aim(f, p.a), one = trace(s, x0, y0, ax, ay, p.d, 3);
  const x1 = x0 + ax * one.L, y1 = y0 + ay * one.L; let x2 = x1, y2 = y1, hit = one.hit;
  if (!hit && one.L >= p.d - 0.01) { const [bx, by] = aim(f, p.b), two = trace(s, x1, y1, bx, by, 540 - p.d, 3); x2 = x1 + bx * two.L; y2 = y1 + by * two.L; hit = two.hit; }
  return { pts: [x0, y0, x1, y1, x2, y2], hit };
}
/** kicks and beams share poses drawn every 15 degrees, -30..75 -> 0..7 */
const kickPose = (a) => clamp(Math.round((a || 0) / 15), -2, 5) + 2;
/** Kickoff poses, every 30 degrees, 0..11 */
const flyPose = (a, ground) => { if (ground && a < 0 && a > -180) a = a > -90 ? 0 : 180; return ((Math.round(a / 30) % 12) + 12) % 12; };
const burnFor = (f) => 5 + Math.round((f.p.ar / 100) * 9);
const baseStep = mkStep(), baseLeap = mkLeap();
const HEIGHTS = [{ y: -78, h: 'high' }, { y: -50, h: 'mid' }, { y: -14, h: 'low' }];
const heelKicks = (f) => 3 + (f.res.n || 0);
const heelHeight = (f, k) => f.p['abc'[Math.min(2, Math.floor((k * 3) / heelKicks(f)))]];

// ───────────────────────── the moves ─────────────────────────
const moves = [
  burn({
    id: 'f_flint', name: 'Flint', cat: 'strike', air: 'b', flame: 1, startup: 5, active: 3, recovery: 9, onHit: 13,
    desc: 'A snap punch that throws a spark. Your quickest attack. Aim at the head to beat a Low guard; a crouching foe slips under that. Loses to anything longer.',
    params: [{ id: 'h', type: 'toggle', name: 'Height', opts: ['Body', 'Head'], def: 0 }],
    tick(s, f, o, t) { if (t >= 5 && t <= 7) jet(s, f, 0, { reach: 76, from: 38, oy: f.p.h ? 78 : 58, pad: 8, w0: 5, w1: 10, dmg: 24, look: 1 }); },
    hits(s, f, o) { const y = f.p.h ? 78 : 58, h = lineHit(f, o, 0, f.res.L, 9, y, F(f, 52, { at: [5, 7], stun: 17, block: 9, kb: [3, 0], h: f.p.h ? 'high' : 'mid' })); return h ? [h] : []; },
    anim: (f) => { const p = f.p.h ? 'f_punchHi' : 'f_punch'; return [[0, 'f_coil'], [3, 'f_coil2'], [5, p], [9, p], [13, 'f_guard'], [17, 'f_guard']]; },
    ai: { role: 'poke', range: [0, 90] },
  }),
  {
    id: 'f_cold', name: 'Cold Heel', cat: 'strike', air: 'b', startup: 6, active: 3, recovery: 10, onHit: 14, hold: 1,
    desc: 'A short unlit kick that costs nothing. Landing it strikes a spark: +1 Flame. Keeps your Rush going. Very short reach.',
    hits(s, f, o) { return [{ at: [6, 8], box: [36, -44, 50, 24], dmg: 36, stun: 17, block: 9, kb: [3.5, 0], el: 'body', onHit: (q, a) => { if (a) refuel(q, a, 1); } }]; },
    anim: [[0, 'f_coil'], [4, 'f_chamber'], [6, 'f_lance2'], [9, 'f_lance2'], [13, 'f_chamber'], [19, 'f_guard']],
    ai: { role: 'poke', range: [0, 74] },
  },
  burn({
    id: 'f_lance', name: 'Lance Heel', cat: 'strike', air: 'b', flame: 1, startup: 9, active: 5, recovery: 14, onHit: 22,
    desc: 'A thrust kick with a long jet off the heel. Strongest at the heel itself. Lights the floor under its tip. Walls stop it; step above or below the line to beat it.',
    params: [{ id: 'a', type: 'aim', name: 'Aim', min: -30, max: 70, def: atFoe(-30, 70) }],
    tick(s, f, o, t) {
      if (t === 9) { if (f.ground) f.vx = -1.5 * f.face; else { const [x, y] = aim(f, f.p.a); f.vx -= x * 4; f.vy -= y * 5; } } // the jet pushes back
      if (t >= 9 && t <= 13) jet(s, f, f.p.a, { reach: 164, pad: 10, w0: 9, w1: 15, dmg: 40 });
      if (t === 11) { const [x, y] = aim(f, f.p.a), L = f.res.L; if (f.y - HIP + y * L > -100) ignite(s, f.x + x * Math.max(20, L - 14), 40, f.i); }
    },
    hits(s, f, o) {
      const near = Math.abs(o.x - f.x) < 78, h = lineHit(f, o, f.p.a, f.res.L, 11, HIP, F(f, near ? 68 : 58, { at: [9, 13], stun: 23, block: 13, kb: near ? [8, 0] : [6, 0], wall: near ? 1 : 0 }));
      return h ? [h] : [];
    },
    anim: (f) => { const k = 'f_lance' + kickPose(f.p.a); return [[0, 'f_coil'], [4, 'f_coil2'], [7, 'f_chamber'], [9, k], [14, k], [20, 'f_chamber'], [28, 'f_guard']]; },
    ai: { role: 'poke', range: [40, 178] },
  }),
  burn({
    id: 'f_scythe', name: 'Scythe', cat: 'strike', flame: 1, startup: 10, active: 4, recovery: 15, onHit: 27, low: [5, 17],
    desc: 'Drop and sweep a low arc of fire. Trips the foe, ducks under high hits and leaves the floor burning, which is fuel for Bellows. Must be blocked low. Hop over it.',
    params: [{ id: 'd', type: 'slider', name: 'Reach', min: 60, max: 140, def: 100, unit: 'px', spot: 1 }],
    len: (s, f) => 28 + Math.round((f.p.d - 60) / 13),
    tick(s, f, o, t) {
      if (t >= 10 && t <= 13) jet(s, f, 0, { reach: f.p.d, oy: 12, pad: 7, w0: 7, w1: 11, dmg: 34, look: 2 });
      if (t === 11) ignite(s, f.x + f.face * Math.max(24, f.res.L - 38), 76, f.i);
    },
    hits(s, f, o) { const h = lineHit(f, o, 0, f.res.L, 8, 12, F(f, 58, { at: [10, 13], stun: 26, block: 11, kb: [2, -5.5], launch: 1, kd: 1, h: 'low' })); return h ? [h] : []; },
    anim: [[0, 'f_coil'], [4, 'f_sweepA'], [8, 'f_sweepB'], [10, 'f_sweepC', 'snap'], [14, 'f_sweepC'], [18, 'f_sweepD'], [24, 'crouch'], [30, 'f_guard']],
    ai: { role: 'poke', range: [30, 150] },
  }),
  burn({
    id: 'f_flue', name: 'Flue', cat: 'strike', flame: 2, startup: 7, active: 7, recovery: 24, onHit: 21,
    desc: 'A rising spin kick inside a column of flame. Launches, and swats people out of the air. If it misses you hang there helpless until you land.',
    params: [{ id: 'd', type: 'slider', name: 'Drift', min: -40, max: 90, def: 30, unit: 'px', spot: 1 }],
    tick(s, f, o, t) {
      if (t === 7) { f.vy = -9.6; f.ground = 0; f.on = 0; f.vx = (f.p.d / 22) * f.face; emit(s, 'jump', { i: f.i, x: f.x, y: f.y }); }
      if (t >= 7 && t <= 13) jet(s, f, 82, { reach: 128, from: 6, oy: 20, pad: 12, w0: 24, w1: 15, pow: 2, dmg: 40, look: 3, heatFloor: 0 });
      if (t === 8) ignite(s, f.x, 36, f.i);
    },
    hits(s, f, o) { return [F(f, 62, { at: [7, 13], box: [16, -70, 66, 150], stun: 36, block: 14, kb: [1.6, -11], launch: 1, vpow: 2 })]; },
    onLand(s, f) { f.iasa = f.t + 8 + (f.res.gut ? GUTTER : 0); f.res.ia = f.iasa; },
    anim: [[0, 'f_coil'], [4, 'f_coil2'], [7, 'f_flueA'], [9, 'f_flueB'], [11, 'f_flueC'], [14, 'f_flueB'], [20, 'rise'], [30, 'fall'], [38, 'crouch']],
    ai: { role: 'launch', range: [0, 62] },
  }),
  burn({
    id: 'f_furnace', name: 'Furnace', cat: 'element', flame: 1, startup: 14, active: 10, recovery: 18, total: 72,
    desc: 'Breathe a sustained cone of fire, 1 Flame for every 10 ticks held. Grinds down a guard, melts ice and sets rock glowing. Any wall stops it: get above, behind or through it while it burns.',
    params: [{ id: 'a', type: 'aim', name: 'Aim', min: -20, max: 60, def: atFoe(-20, 60, 66) }, { id: 'n', type: 'slider', name: 'Hold', min: 10, max: 40, def: 20, unit: 't', timing: 1 }],
    len: (s, f) => 14 + f.p.n + 18, intr: (f) => f.res.end + 10,
    start(s, f) { f.res.end = 14 + f.p.n; },
    tick(s, f, o, t) {
      const r = f.res, a = f.p.a;
      if (t > 14 && t < r.end && (t - 14) % 10 === 0 && !sunUp(s)) {
        if (r.flame > 0) spend(s, f, 1);
        else { r.end = t; f.iasa = t + 18 + (r.gut ? GUTTER : 0); r.ia = f.iasa; emit(s, 'f_sputter', { i: f.i, x: f.x + f.face * 40, y: f.y - 62 }); }
      }
      if (t >= 14 && t < r.end) {
        const grow = Math.min(1, 0.45 + (t - 14) * 0.11);
        jet(s, f, a, { reach: Math.round(178 * grow), from: 32, oy: 66, pad: 14, w0: 7, w1: 40, pow: 2, dmg: 11, every: 6, look: 4 });
        if ((t - 14) % 9 === 6) { const [x, y] = aim(f, a), d = Math.min(r.L, 80 + (t - 14) * 3); if (f.y - 66 + y * d > -90) ignite(s, f.x + x * d, 20, f.i); }
        if (f.ground && t % 6 === 0) f.vx -= 0.5 * f.face;
      }
      if (t === r.end && f.hitOk) { f.iasa = Math.min(f.iasa, t + 9 + (r.gut ? GUTTER : 0)); r.ia = f.iasa; }
    },
    hits(s, f, o) {
      if (f.t < 14 || f.t >= f.res.end) return [];
      const k = Math.floor((f.t - 14) / 8), last = 14 + (k + 1) * 8 >= f.res.end;
      const h = coneHit(f, o, f.p.a, f.res.L, 178, 7, 40, 66, F(f, 30, { at: [14 + k * 8, Math.min(f.res.end - 1, 21 + k * 8)], g: k, stun: last ? 22 : 15, block: 11, kb: last ? [7, 0] : [1.8, 0], push: 2.4, guard: 13, chip: 3, stop: 3, vpow: 2 }));
      return h ? [h] : [];
    },
    anim: (f) => { const k = 'f_furnace' + kickPose(f.p.a), e = f.res.end || 14 + f.p.n; return [[0, 'f_coil'], [6, 'f_inhale'], [11, 'f_inhale2'], [14, k], [e, k], [e + 6, 'f_slump'], [e + 18, 'f_guard']]; },
    ai: { role: 'zone', range: [30, 180] },
  }),
  burn({
    id: 'f_kickoff', name: 'Kickoff', cat: 'move', air: 'b', airCost: 1, flame: 1, atk: 0, hold: 1, startup: 4, active: 10, recovery: 8, slide: 1, grav: 0.4,
    desc: 'Fire a jet and ride it in any direction. The exhaust burns whatever is behind you and lights the floor. Your landing spot is easy to read. Keeps your Rush.',
    params: [{ id: 'a', type: 'aim', name: 'Fly toward', min: -180, max: 180, def: 35, pow: 1, powMin: 10, powDef: 60 }],
    len: (s, f) => 4 + burnFor(f) + 7, intr: (f) => 4 + burnFor(f),
    start(s, f) { f.res.ex = 0; f.res.ey = 0; },
    tick(s, f, o, t) {
      const n = burnFor(f), r = f.res; let [x, y] = aim(f, f.p.a);
      if (t >= 4 && t < 4 + n) {
        if (f.ground && y > -0.12) { y = 0; x = sign(Math.abs(x) < 0.01 ? f.face : x) * Math.max(0.7, Math.abs(x)); } // no digging: slide instead
        if (t === 4) emit(s, 'f_kick', { i: f.i, x: f.x, y: f.y - 20, dx: x, dy: y });
        f.vx = x * 11.5; f.vy = y * 11.5; if (y < 0) { f.ground = 0; f.on = 0; }
        const l = len(x, y); r.ex = -x / l; r.ey = -y / l;
        jet(s, f, 0, { dir: [r.ex, r.ey], reach: 112, from: 42, oy: HIP, pad: 9, w0: 8, w1: 12, dmg: 30, look: 5, every: 20 });
        if ((t - 4) % 3 === 0 && f.y > -70) ignite(s, f.x + r.ex * 26, 20, f.i);
      }
      if (t === 4 + n) { f.vx *= 0.55; f.vy *= 0.5; }
      if (t > 4 + n && f.ground) f.vx *= 0.8;
    },
    hits(s, f, o) {
      const n = burnFor(f), r = f.res; if (f.t < 4 || f.t >= 4 + n) return [];
      const [bx, by, bw, bh] = hurtbox(o), q = rayBox(f.x, f.y - HIP, r.ex, r.ey, bx, by, bw, bh, 9); if (!q || q[0] > r.L) return [];
      const d = Math.min(q[0] + 3, (q[0] + q[1]) / 2), side = Math.abs(r.ex) > 0.2 ? sign(r.ex) : sign(o.x - f.x);
      return [F(f, 44, { at: [4, 3 + n], g: 0, pierce: 1, box: [r.ex * d * f.face, -HIP + r.ey * d, 18, 18], stun: 18, block: 10, kb: [6, -3], dir: side * f.face, launch: 1 })];
    },
    anim: (f) => { const n = burnFor(f), k = 'f_fly' + flyPose(f.p.a, f.ground); return [[0, 'f_coil'], [3, 'f_coil2'], [5, k], [4 + n, k], [8 + n, f.ground ? 'crouch' : 'fall']]; },
    ai: { role: 'move', range: [60, 400] },
  }),
  burn({
    id: 'f_kindle', name: 'Kindle', cat: 'element', air: 'b', flame: 1, startup: 11, active: 1, recovery: 11, atk: 0, hold: 1,
    desc: 'Toss an ember that hangs in the air, then bursts when the fuse ends, when the foe touches it, or when any fire reaches it. The blast hurts you too. Water kills it, and a shove or a kick sends it back.',
    params: [{ id: 'd', type: 'slider', name: 'Place', min: 40, max: 260, def: 130, unit: 'px', spot: 1 }, { id: 'n', type: 'slider', name: 'Fuse', min: 40, max: 180, def: 110, unit: 't', timing: 1 }],
    tick(s, f, o, t) { if (t === 11) spawn(s, 'f_kindle', { own: f.i, x: f.x + f.face * 28, y: f.y - 62, vx: ((f.p.d - 28) / 14) * f.face, vy: Math.min(6, (-26 - (f.y - 62)) / 14), d: { fly: 14, arm: 22, fuse: f.p.n, dmg: 66 } }); },
    anim: [[0, 'f_coil'], [5, 'f_cup'], [9, 'f_cup'], [11, 'f_toss'], [15, 'f_toss'], [23, 'f_guard']],
    ai: { role: 'setup', range: [110, 420] },
  }),
  {
    id: 'f_bellows', name: 'Bellows', cat: 'element', air: 'g', startup: 10, active: 2, recovery: 11, nofeint: 1,
    desc: 'A huge breath in: +2 Flame, and +1 for each flame close by, which you swallow. Swallowing any also keeps your Rush. You are wide open while you inhale, so get hit and you get nothing.',
    params: [{ id: 'b', type: 'toggle', name: 'Feet', opts: ['Planted', 'Hop back'], def: 0 }],
    len: (s, f) => (f.p.b ? 28 : 23), can: (s, f) => (f.res.flame < MAXFLAME ? true : 'Flame is full'),
    start(s, f) { f.res.ate = 0; },
    tick(s, f, o, t) {
      if (f.p.b && t >= 2 && t <= 9) f.vx = -9 * f.face;
      if (t === 2) emit(s, 'f_draw', { i: f.i, x: f.x + f.face * 8, y: f.y - 80 });
      if (t !== 10) return;
      let n = 0; const at = [];
      for (let c = cellOf(f.x - 116); c <= cellOf(f.x + 116); c++) if (s.fl[c] === FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; n++; at.push(cellX(c)); }
      for (const q of s.o) if (!q.dead && (q.k === 'f_kindle' || q.k === 'f_wheel') && len(q.x - f.x, q.y - f.y + 46) < 130) { at.push(q.x); kill(s, q, 'eaten'); n++; }
      if (f.fx.burn) { f.fx.burn = 0; n++; } // on fire himself: that counts too
      f.res.ate = n; emit(s, 'f_inhale', { i: f.i, x: f.x + f.face * 8, y: f.y - 80, at }); refuel(s, f, 2 + Math.min(4, n));
    },
    anim: (f) => [[0, 'f_guard'], [4, f.p.b ? 'f_inhaleBack' : 'f_inhale'], [9, 'f_inhale2'], [12, 'f_inhale2'], [16, 'f_bank'], [f.p.b ? 28 : 23, 'f_guard']],
    ai: { role: 'setup', range: [150, 640] },
  },
  burn({
    id: 'f_white', name: 'White Point', cat: 'element', flame: 3, startup: 22, active: 6, recovery: 26, onHit: 44,
    desc: 'All the heat in one needle: a very long, very thin beam that drills through a wall in half its burn. Slow to gather and easy to see. A small hop or a slight duck is enough.',
    params: [{ id: 'a', type: 'aim', name: 'Aim', min: -20, max: 70, def: atFoe(-20, 70, 66) }, { id: 'w', type: 'slider', name: 'Sweep', min: -14, max: 14, def: 0, unit: '' }],
    start(s, f) { f.res.dr = 0; f.res.dt = 0; f.res.a = f.p.a; },
    tick(s, f, o, t) {
      if (t < 22 || t > 27) return; const r = f.res;
      r.a = f.p.a + Math.round((f.p.w * (t - 22)) / 5);
      if (t === 22) { f.vx = -4 * f.face; emit(s, 'f_needle', { i: f.i, x: f.x + f.face * 34, y: f.y - 66 }); }
      const hit = jet(s, f, r.a, { reach: 600, from: 36, oy: 66, pad: 3, w0: 3, w1: 3, pow: 3, dmg: 80, look: 6, skip: r.dr || undefined });
      if (hit && ++r.dt >= 3) { r.dr = hit.id; emit(s, 'f_bore', { x: hit.x, y: hit.y, k: hit.k }); }
      if (t === 27) { const [x, y] = aim(f, r.a); if (f.y - 66 + y * r.L > -12) ignite(s, f.x + x * r.L, 30, f.i); }
    },
    hits(s, f, o) { const h = lineHit(f, o, f.res.a, f.res.L, 4, 66, F(f, f.res.dr ? 64 : 88, { at: [22, 27], g: 0, stun: 32, block: 17, kb: [9, -4], launch: 1, kd: 1, wall: 1, guard: 34, chip: 12, vpow: 3 })); return h ? [h] : []; },
    anim: (f) => { const k = 'f_point' + kickPose(f.p.a); return [[0, 'f_guard'], [6, 'f_gather'], [14, 'f_gather2'], [19, 'f_gather2'], [22, k], [29, k], [38, 'f_slump'], [54, 'f_guard']]; },
    ai: { role: 'heavy', range: [150, 600] },
  }),
  burn({
    id: 'f_coal', name: 'Coal Walk', cat: 'strike', flame: 1, startup: 13, active: 4, recovery: 13, onHit: 27, armor: [3, 14, 110], slide: 1,
    desc: 'Walk forward through strikes, taking part of the damage, and finish with an elbow or a hook to the ankles. Leaves burning footprints. A throw stops it cold.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: 30, max: 170, def: 110, unit: 'px', spot: 1 }, { id: 'k', type: 'toggle', name: 'Finish', opts: ['Elbow', 'Ankle hook'], def: 0 }],
    tick(s, f, o, t) {
      if (t >= 4 && t <= 12) { const near = Math.abs(o.x - f.x) < 40 && sign(o.x - f.x) === f.face; f.vx = near ? 0 : (f.p.d / 9) * f.face; }
      if (t === 6 || t === 9 || t === 12) ignite(s, f.x - f.face * 6, 20, f.i);
      if (t === 13) { f.vx *= 0.3; verb(s, 'heat', f.x + f.face * 36, f.y - (f.p.k ? 14 : 60), 50, 34, 1, { i: f.i, dx: f.face, floor: false }); }
      if (t > 13) f.vx *= 0.8;
    },
    hits(s, f, o) {
      return [f.p.k ? F(f, 54, { at: [13, 16], g: 0, box: [38, -14, 50, 26], stun: 24, block: 10, kb: [1.5, -5], launch: 1, kd: 1, h: 'low' }) : F(f, 68, { at: [13, 16], g: 0, box: [32, -62, 46, 40], stun: 24, block: 13, kb: [8, 0], wall: 1 })];
    },
    anim: (f) => { const e = f.p.k ? 'f_hook' : 'f_elbow'; return [[0, 'f_coil'], [3, 'f_walkA'], [6, 'f_walkB'], [9, 'f_walkA'], [11, 'f_coil2'], [13, e], [18, e], [30, 'f_guard']]; },
    ai: { role: 'grab', range: [60, 200] },
  }),
  burn({
    id: 'f_comet', name: 'Comet', cat: 'strike', air: 'a', flame: 1, startup: 8, active: 60, recovery: 22, grav: 0,
    desc: 'Dive heel first out of the air. Must be blocked high. On a hit you bounce off them and stay airborne. Lands in a splash of fire. Meet it with something that rises.',
    params: [{ id: 'a', type: 'aim', name: 'Dive', min: -85, max: -25, def: atFoe(-85, -25, 30) }],
    start(s, f) { f.res.ld = 0; f.res.reb = 0; }, intr: (f) => f.iasa,
    tick(s, f, o, t) {
      const [x, y] = aim(f, f.p.a), r = f.res;
      if (t < 8) { f.vx *= 0.7; f.vy *= 0.6; return; }
      if (r.ld || r.reb) { if (r.reb && !f.ground) f.vy += C.GRAV; return; }
      f.vx = x * 14.5; f.vy = y * 14.5;
      verb(s, 'heat', f.x + f.face * 14, f.y - 10, 44, 40, 1, { i: f.i, dx: f.face });
      flare(s, f, f.x + f.face * 34, f.y - 12, -x, -y, Math.min(84, 20 + (t - 8) * 12), 84, 12, 7, 8);
    },
    hits(s, f, o) {
      if (f.res.ld || f.res.reb) return [];
      return [F(f, 72, { at: [8, 90], box: [16, -16, 44, 44], stun: 26, block: 15, kb: [3, -4], h: 'high', onHit(q, a) { if (a && a.m === 'f_comet') { a.res.reb = 1; a.vx *= -0.22; a.vy = -7.5; a.ground = 0; a.iasa = Math.min(a.iasa, a.t + 9); } } })];
    },
    onLand(s, f) {
      const r = f.res; if (r.reb) { if (!r.gut) f.iasa = Math.min(f.iasa, f.t + 3); return; }
      r.ld = f.t; f.vx *= 0.25; f.iasa = f.t + 17 + (r.gut ? GUTTER : 0); r.ia = f.iasa;
      ignite(s, f.x, 60, f.i); emit(s, 'f_splash', { x: f.x + f.face * 10, y: f.y });
    },
    anim: (f) => (f.res.ld ? [[f.res.ld, 'f_cometLand'], [f.res.ld + 6, 'f_cometLand'], [f.res.ld + 17, 'f_guard']] : f.res.reb ? [[0, 'tuck']] : [[0, 'tuck'], [5, 'f_cometA'], [8, 'f_comet'], [90, 'f_comet']]),
    ai: { role: 'heavy', range: [0, 260] },
  }),
  {
    id: 'f_false', name: 'False Flame', cat: 'element', air: 'b', startup: 6, active: 0, recovery: 3, hold: 1, nofeint: 1,
    desc: 'A flash, a shout and nothing else. Looks like the move you pick, ends almost at once, costs nothing and keeps your Rush. Anyone who does not flinch gets to hit you.',
    params: [{ id: 'k', type: 'choice', name: 'Pretend', opts: ['Lance Heel', 'Scythe', 'Flue', 'White Point'], def: 0 }],
    tick(s, f, o, t) { if (t === 5) emit(s, 'f_flash', { i: f.i, x: f.x + f.face * [40, 40, 14, 30][f.p.k], y: f.y - [46, 12, 90, 66][f.p.k] }); },
    anim: (f) => [[0, 'f_coil'], [3, 'f_coil2'], [5, ['f_chamber', 'f_sweepA', 'f_flueA', 'f_gather2'][f.p.k]], [9, 'f_guard']],
    ai: { role: 'wait', range: [60, 260] },
  },
  burn({
    id: 'f_wheel', name: 'Firewheel', cat: 'element', flame: 2, startup: 13, active: 1, recovery: 21,
    desc: 'Send a burning ring rolling or bouncing along the floor, lighting whatever it crosses. It turns around at the first wall, and then it can hit you too. Jump it, shove it back or put it out.',
    params: [{ id: 'v', type: 'slider', name: 'Speed', min: 3, max: 10, def: 6, unit: '' }, { id: 'b', type: 'choice', name: 'Path', opts: ['Roll', 'Skip', 'Bound'], def: 0 }],
    tick(s, f, o, t) { if (t === 13) spawn(s, 'f_wheel', { own: f.i, x: f.x + f.face * 34, y: f.y - 24, vx: f.p.v * f.face, vy: f.p.b ? -3 : 0, d: { hop: [0, 6, 9.5][f.p.b], back: 0, dmg: Math.round(52 * power(f)) } }); },
    anim: [[0, 'f_coil'], [5, 'f_wheelA'], [9, 'f_wheelB'], [13, 'f_wheelC'], [18, 'f_wheelC'], [26, 'f_slump'], [35, 'f_guard']],
    ai: { role: 'zone', range: [150, 520] },
  }),
  {
    id: 'f_storm', name: 'Stormgather', cat: 'element', air: 'g', startup: 18, active: 0, recovery: 6, nofeint: 1,
    desc: 'Plant one foot and draw lightning between a raised heel and the opposite fist. Do it twice to unlock Skyfork. Costs no Flame. Leave the spot and the charge drains; get hit while you hold it and it goes off on you.',
    can: (s, f) => (f.res.volt < 2 ? true : 'Fully charged'),
    tick(s, f, o, t) { f.vx = 0; if (t === 1 || t === 9) emit(s, 'f_crackle', { i: f.i, x: f.x, y: f.y - 60 }); if (t === 18) { const r = f.res; r.volt++; r.vt = 260; r.vx = f.x; emit(s, 'f_volt', { i: f.i, x: f.x, y: f.y - 60, v: r.volt }); } },
    anim: [[0, 'f_guard'], [6, 'f_storm'], [18, 'f_storm2'], [24, 'f_storm']],
    ai: { role: 'setup', range: [230, 640] },
  },
  {
    id: 'f_sky', name: 'Skyfork', cat: 'element', air: 'g', startup: 5, active: 2, recovery: 35, onHit: 36, nofeint: 1,
    desc: 'Release a full charge: lightning, instantly, with one bend where you want it. It runs through every connected puddle, yours included, and a wall grounds it. If it misses you stand there smoking.',
    params: [
      { id: 'a', type: 'aim', name: 'Aim', min: -30, max: 85, def: atFoe(-30, 85) },
      { id: 'd', type: 'slider', name: 'Bend at', min: 40, max: 400, def: 200, unit: 'px', spot: 1 },
      { id: 'b', type: 'aim', name: 'Then', min: -180, max: 180, def: atFoe(-30, 85) },
    ],
    can: (s, f) => (f.res.volt >= 2 ? true : 'Stormgather ' + (2 - f.res.volt) + ' more'),
    start(s, f) { f.res.z = 0; f.res.volt = 0; },
    tick(s, f, o, t) {
      if (t !== 5) return; const { pts, hit } = lightningPath(s, f), [x0, y0, x1, y1, x2, y2] = pts; f.res.z = pts;
      emit(s, 'f_bolt', { i: f.i, pts: pts.slice() }); { const X = [pts[0], pts[2], pts[4]], Y = [pts[1], pts[3], pts[5]], l = Math.min(...X), r = Math.max(...X), u = Math.min(...Y), b = Math.max(...Y); spawn(s, 'f_fork', { own: f.i, x: (l + r) / 2, y: (u + b) / 2, w: r - l + 40, h: b - u + 40, d: { p: pts.slice(), g: hit ? 1 : 0 } }); }
      for (const [ax, ay, bx, by] of [[x0, y0, x1, y1], [x1, y1, x2, y2]]) {
        const d = len(bx - ax, by - ay), n = Math.max(1, Math.ceil(d / 36));
        for (let k = 0; k < n && d > 1; k++) verb(s, 'charge', ax + ((bx - ax) * (k + 0.5)) / n, ay + ((by - ay) * (k + 0.5)) / n, Math.abs(bx - ax) / n + 8, Math.abs(by - ay) / n + 8, 2, { i: f.i, floor: false, skip: hit ? hit.id : undefined });
      }
      if (hit) { strikeObj(s, hit, f, { dmg: 45, el: 'bolt', verb: 'charge', vpow: 3 }); emit(s, 'f_ground', { x: x2, y: y2, k: hit.k }); }
      else if (y2 > -8) { verb(s, 'charge', x2, -4, 30, 12, 2, { i: f.i, fighters: false }); emit(s, 'f_ground', { x: x2, y: 0, k: 'floor' }); }
    },
    hits(s, f, o) {
      const z = f.res.z; if (!z) return []; const [bx, by, bw, bh] = hurtbox(o);
      for (let k = 0; k < 4; k += 2) {
        const dx = z[k + 2] - z[k], dy = z[k + 3] - z[k + 1], d = len(dx, dy); if (d < 1) continue;
        const r = rayBox(z[k], z[k + 1], dx / d, dy / d, bx, by, bw, bh, 9); if (!r || r[0] > d) continue;
        const q = Math.min(r[0] + 3, (r[0] + r[1]) / 2);
        return [{
          at: [5, 6], g: 0, pierce: 1, box: [(z[k] + (dx / d) * q - f.x) * f.face, z[k + 1] + (dy / d) * q - f.y, 18, 18], dir: sign(o.x - f.x) * f.face,
          dmg: 142, stun: 36, block: 20, guard: 44, chip: 20, kb: [9, -7], launch: 1, kd: 1, wall: 1, stop: 15, el: 'bolt', verb: 'charge', vpow: 2,
          onHit(q2, a, v) { pop(q2, v); if (v.y > -6) verb(q2, 'charge', v.x, -4, 24, 12, 1, { i: a ? a.i : -1, fighters: false }); },
        }];
      }
      return [];
    },
    anim: (f) => { const k = 'f_lance' + kickPose(f.p.a); return [[0, 'f_storm2'], [3, 'f_chamber'], [5, k], [16, k], [28, 'f_slump'], [42, 'f_guard']]; },
    ai: { role: 'heavy', range: [40, 520] },
  },
  burn({
    id: 'f_flash', name: 'Flashpoint', cat: 'guard', air: 'b', flame: 1, atk: 0, startup: 3, active: 5, recovery: 30, inv: [1, 7],
    desc: 'Breathe out every Flame you have as a ball of fire around you. Each one makes it wider and harder. Nothing can touch you as it starts, but it always leaves you in Gutter: guard it and you have all day to answer.',
    start(s, f) { const r = f.res; r.n = clamp(r.flame + price(s, this), 1, MAXFLAME); spend(s, f, r.flame); gutter(s, f); r.R = 36 + 20 * r.n; },
    tick(s, f, o, t) {
      if (t < 3 || t > 7) return; const R = f.res.R, y = f.y - 46;
      if (t === 3) { emit(s, 'f_sphere', { i: f.i, x: f.x, y, r: R }); spawn(s, 'f_sphere', { own: f.i, x: f.x, y, w: R * 2, h: R * 2, d: { r: R } }); f.vx = 0; f.vy = Math.min(f.vy, 0); }
      verb(s, 'heat', f.x, y, R * 2, R * 2, 2, { i: f.i, floor: t === 3 ? undefined : false });
      for (const d of [-1, 1]) verb(s, 'force', f.x + (d * R) / 2, y, R - 4, R * 2, 2, { i: f.i, dx: d, dy: -0.4, floor: false });
    },
    hits(s, f, o) {
      const r = f.res, R = r.R || 60; if (!inRing({ x: f.x, y: f.y - 46 }, o, R)) return [];
      return [F(f, 18 + 6 * r.n, { at: [3, 7], g: 0, box: [0, -46, R * 2, R * 2], stun: 30, block: 16, kb: [6 + r.n, -7], dir: sign(o.x - f.x) * f.face, launch: 1, kd: 1, wall: 1, vpow: 2 })];
    },
    anim: [[0, 'f_curl'], [3, 'f_star'], [9, 'f_star'], [16, 'f_slump'], [44, 'f_slump'], [56, 'f_guard']],
    ai: { role: 'reversal', range: [0, 130] },
  }),
  {
    id: 'f_noon', name: 'Noon', cat: 'super', air: 'b', cost: { spirit: 100 }, startup: 14, active: 2, recovery: 18, hold: 1,
    desc: 'Hang a small sun for seven seconds. Your fire costs 1 less Flame, ice and puddles vanish, and everyone in the open is slowly scorched, you too. Stand in the shade of a wall, or soak the sun to shorten it.',
    params: [{ id: 'd', type: 'slider', name: 'Where', min: -160, max: 320, def: 120, unit: 'px', spot: 1 }],
    start(s, f) { f.res.pw = 0; },
    tick(s, f, o, t) { if (!f.ground && t < 16) f.vy = Math.min(f.vy, 0.4); if (t === 14) { refuel(s, f, 2); spawn(s, 'f_sun', { own: f.i, x: clamp(f.x + f.p.d * f.face, -C.HALF + 40, C.HALF - 40), y: -250 }); } },
    hits(s, f, o) { return [F(f, 74, { at: [14, 15], box: [18, -70, 80, 110], stun: 26, block: 14, kb: [7, -5], launch: 1, kd: 1, wall: 1 })]; },
    anim: [[0, 'f_curl'], [8, 'f_inhale2'], [14, 'f_noon'], [24, 'f_noon'], [34, 'f_guard']],
    ai: { role: 'super', range: [0, 420] },
  },
  {
    id: 'f_crown', name: 'Crown Fire', cat: 'super', air: 'g', cost: { spirit: 100 }, startup: 18, active: 2, recovery: 26, hold: 1,
    desc: 'Every flame on the stage erupts one after another: burning floor, embers, wheels. Choose which end goes first. Weak on a clean floor, so light it beforehand. Do not stand where it burns.',
    params: [{ id: 'r', type: 'toggle', name: 'Order', opts: ['Outward', 'Closing in'], def: 0 }],
    start(s, f) { f.res.pw = 0; },
    tick(s, f, o, t) {
      if (t === 14) { emit(s, 'f_stamp', { i: f.i, x: f.x + f.face * 30, y: f.y }); ignite(s, f.x + f.face * 84, 76, f.i); }
      if (t !== 18) return; const q = [];
      for (let c = 0; c < CELLS; c++) if (s.fl[c] === FL.FIRE) q.push([cellX(c), 0]);
      for (const z of s.o) if (!z.dead && (z.k === 'f_kindle' || z.k === 'f_wheel')) q.push([z.x, z.id]);
      const x = f.x, far = f.p.r ? -1 : 1; q.sort((a, b) => far * (Math.abs(a[0] - x) - Math.abs(b[0] - x)) || a[0] - b[0] || a[1] - b[1]);
      spawn(s, 'f_chain', { own: f.i, x, y: -200, d: { q } });
    },
    anim: [[0, 'f_guard'], [6, 'f_storm'], [12, 'f_storm'], [14, 'f_stamp'], [18, 'f_stamp'], [20, 'f_noon'], [34, 'f_noon'], [46, 'f_guard']],
    ai: { role: 'super', range: [30, 260] },
  },
  {
    id: 'f_heels', name: 'Hundred Heels', cat: 'super', air: 'g', cost: { spirit: 200 }, startup: 9, active: 24, recovery: 28, inv: [1, 9], slide: 1,
    desc: 'A storm of kicks: three, plus one for every Flame you hold, and it burns them all. Pick the height of the first, middle and last volleys. A foe who guards the right heights walks away.',
    params: ['First', 'Middle', 'Last'].map((name, k) => ({ id: 'abc'[k], type: 'choice', name, opts: ['High', 'Mid', 'Low'], def: [1, 0, 2][k] })),
    len: (s, f) => 9 + (3 + f.res.flame) * 6 + 28 + (f.res.flame ? GUTTER : 0), intr: (f) => f.iasa,
    start(s, f) { const r = f.res; r.n = r.flame; r.pw = 0; r.rush = 0; if (r.n) { r.flame = 0; emit(s, 'f_gutter', { i: f.i, x: f.x, y: f.y - 50 }); } },
    tick(s, f, o, t) {
      const n = heelKicks(f), k = Math.floor((t - 9) / 6); if (t < 9 || k >= n) { if (t >= 9 + n * 6) f.vx *= 0.7; return; }
      const H = HEIGHTS[heelHeight(f, k)];
      if ((t - 9) % 6 < 3) { jet(s, f, H.h === 'high' ? 14 : H.h === 'low' ? -4 : 0, { reach: 100, oy: H.h === 'low' ? 16 : H.h === 'mid' ? 48 : 60, pad: 9, w0: 8, w1: 14, dmg: 19, look: 7 }); f.vx = Math.abs(o.x - f.x) > 46 ? 7.5 * f.face : 1.5 * f.face; } else f.vx *= 0.6;
    },
    hits(s, f, o) {
      const n = heelKicks(f), k = Math.floor((f.t - 9) / 6); if (f.t < 9 || k >= n) return [];
      const H = HEIGHTS[heelHeight(f, k)], last = k === n - 1;
      return [F(f, 72, { at: [9 + k * 6, 11 + k * 6], g: k, box: [50, H.y, 84, H.h === 'mid' ? 50 : 30], h: H.h, stun: last ? 36 : 24, block: 12, push: 3, guard: 9, chip: 4, kb: last ? [13, -6] : [4.5, 0], launch: last ? 1 : 0, kd: last ? 1 : 0, wall: last ? 1 : 0, stop: last ? 14 : 3 })];
    },
    anim: (f) => {
      const n = heelKicks(f), a = [[0, 'f_curl'], [6, 'f_chamber']], P = ['f_heelHi', 'f_heelMid', 'f_heelLow'];
      for (let k = 0; k < n; k++) a.push([9 + k * 6, P[heelHeight(f, k)], 'snap'], [12 + k * 6, P[heelHeight(f, k)]], [14 + k * 6, k & 1 ? 'f_chamber' : 'f_chamberB']);
      a.push([13 + n * 6, 'f_slump'], [30 + n * 6, 'f_guard']); return a;
    },
    ai: { role: 'super', range: [0, 150] },
  },
];

// ───────────────────────── the fighter ─────────────────────────
/** lightning held in the body goes off when the body is hit */
function backfire(s, f) {
  const r = f.res, n = r.volt, o = foe(s, f); r.volt = 0;
  emit(s, 'f_backfire', { i: f.i, x: f.x, y: f.y - 50, n });
  strike(s, f, { dmg: 55 * n, stun: 30, kb: [4, -8], launch: 1, kd: 1, el: 'bolt', stop: 13 }, { i: o.i, x: f.x + f.face, dir: -f.face, o: 1, key: 'f_backfire' });
  verb(s, 'charge', f.x, -4, 40, 14, n, { i: f.i, fighters: false });
}

defineFighter('fire', {
  name: 'Vesk', epithet: 'Spend it before it spends you', hp: 950, airOpts: 2,
  blurb: 'All attack, on a countdown. Every kick burns Flame, attacks in a row come faster and harder, and the moment Flame hits zero Vesk is left gasping. Light the floor, then breathe it back in.',
  init: () => ({ flame: MAXFLAME, rush: 0, pw: 0, gut: 0, ia: 0, L: 0, volt: 0, vt: 0, vx: 0 }),
  upkeep(s, f) {
    const r = f.res, m = f.st === 'move' ? moveOf(f) : null;
    if (!m || !m.fuel) r.gut = 0;
    // only attacks in a row build the rush: being hit or doing something calm ends it
    if (f.st === 'hit' || f.st === 'down' || f.st === 'held') r.rush = 0;
    else if (m && !m.atk && !m.hold && m.id !== 'exhale' && !(m.id === 'f_bellows' && (f.t < 10 || r.ate > 0))) r.rush = 0;
    if (r.volt > 0) {
      if (f.st === 'hit') backfire(s, f);
      else if (--r.vt <= 0 || Math.abs(f.x - r.vx) > 48 || !f.ground) { r.volt = 0; emit(s, 'f_leak', { i: f.i, x: f.x, y: f.y }); }
    }
  },
  gauges: (s, f) => [
    { id: 'flame', label: 'Flame', kind: 'pips', v: f.res.flame, max: MAXFLAME, color: '#ff8a34', hint: 'Attacks spend it. At 0 your move ends 18 ticks late. Moving restores 1, Bellows much more.' },
    f.res.volt > 0
      ? { id: 'volt', label: 'Charge', kind: 'pips', v: f.res.volt, max: 2, color: '#e9e4ff', hint: 'Lightning held in the body. Full means Skyfork is ready. If Vesk is hit it goes off on him.' }
      : { id: 'rush', label: 'Rush', kind: 'pips', v: f.res.rush, max: MAXRUSH, color: '#fff1c4', hint: 'Attacks in a row: each adds 15% damage and starts 1 tick sooner.' },
  ],
  moves: [
    ...commons({
      step: {
        desc: 'A long, quick step along the ground. Going 60 px or more restores 1 Flame.', len: (s, f) => 6 + Math.round(Math.abs(f.p.d) / 20),
        params: [{ id: 'd', type: 'slider', name: 'Distance', min: -160, max: 230, def: 130, unit: 'px', spot: 1 }],
        tick(s, f, o, t) { baseStep.tick(s, f, o, t); if (t === 5 && Math.abs(f.p.d) >= 60) refuel(s, f, 1); },
      },
      leap: { desc: 'Jump in any upward direction. Leaving the floor restores 1 Flame. In the air it costs an air action.', tick(s, f, o, t) { const g = f.ground; baseLeap.tick.call(this, s, f, o, t); if (g && !f.ground) refuel(s, f, 1); } },
      grab: {
        name: 'Brand', hold: 1, throwDmg: 78, len: () => 29, // a function, so that Gutter can stretch it
        desc: 'Seize a grounded foe, guarding or not, and throw them where you aim. If you have Flame it costs 1 and leaves an ember on them: your next fire hit sets it off. Water puts it out. Loses to strikes and jumps.',
        throwHit: { onHit(s, a, v) { if (!a || a.res.flame <= 0) return; a.res.gut = 0; spend(s, a, sunUp(s) ? 0 : 1); spawn(s, 'f_brand', { own: a.i, x: v.x, y: v.y - 60, d: { v: v.i, go: 0 } }); emit(s, 'f_press', { x: v.x, y: v.y - 60 }); } },
      },
    }),
    ...moves,
  ],
});
