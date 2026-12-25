// Dolmen, earth. Owns solids: rock that is raised stays on the stage, and a few strike verbs act on whatever rock is in
// reach, so few buttons make many outcomes. One set of rules moves every rock (see STATE): it can rise, rest, slide, fall,
// be carried, fly, roll, come home, answer a call or hop. A rock belongs to whoever moved it last.
import {
  defineFighter, defineObject, commons, spawn, kill, emit, aim, strike, strikeObj, verb, force, isSolid, matOf, moveOf, status, paint, floorAt,
  FL, C, OBJECTS, hurtbox, guarding, overlap, clamp, sign, len, sind, cosd,
} from '../sim/index.js';

const HW = C.FW / 2, ROCKS = 4, REACH = 70;
const ROCK = { e_slab: 1, e_pillar: 1, e_boulder: 1, e_plate: 1 };
const isRock = (o) => !o.dead && ROCK[o.k] === 1;
/** solids of another element that rock hands can still grip: ice walls, glass, stone of any make */
const foreign = (o) => !o.dead && !ROCK[o.k] && o.k !== 'e_hill' && o.k !== 'e_tread' && isSolid(o) && OBJECTS[o.k].strikable && (matOf(o) === 'ice' || matOf(o) === 'glass' || matOf(o) === 'stone');
const front = (s, f, dist) => clamp(f.x + f.face * dist, -C.HALF + 20, C.HALF - 20);
const gapTo = (s, f, o) => Math.max(0, Math.abs(o.x - f.x) - o.w / 2 - HW);
const toFoe = (min, max, off = 0) => (s, f, o) => clamp(Math.round(Math.abs(o.x - f.x) + off), min, max);
const aimFoe = (min, max) => (s, f, o) => { // roughly at the chest: close enough without a true arctangent
  const dx = Math.max(20, Math.abs(o.x - f.x)), dy = f.y - o.y - 10; return clamp(Math.round((dy / (dx + Math.abs(dy) * 0.4)) * 57), min, max);
};
const mine = (q, own) => (q && (q.i === 0 || q.i === 1) ? q.i : own);

// ───────────────────────── rock: making it ─────────────────────────
function setS(o, st, extra) { o.d.s = st; o.mask = 0; if (extra) Object.assign(o.d, extra); return o; }
/** every new rock goes through here: four per player, the oldest crumbles */
function place(s, k, own, p, d) {
  const old = s.o.filter((q) => isRock(q) && q.own === own && q.d.s !== 'held'); if (old.length >= ROCKS) kill(s, old[0], 'limit');
  const o = spawn(s, k, { own, y: -p.h / 2, ...p, d: { s: 'rest', firm: 1, H: p.h, hp0: p.hp, m: 0, hot: 0, heat: 0, wet: 0, frost: 0, zap: 0, dir: 1, lean: 0, r: 0, sunk: 0, b: 0, jolt: 0, src: 0, sd: 0, ...d } });
  o.d.sd ||= o.id; if (o.d.s === 'rise') { const F = floorAt(s, o.x); if (F === FL.WET || F === FL.MUD) o.d.wet = 300; if (F === FL.FIRE && !o.d.m) o.d.hot = 300; } // rock remembers the ground it came from
  return o;
}
/** rock comes out of the ground hard: boulders are tossed up, anything else standing there is broken */
function clearSpot(s, x, w, own, dir) {
  for (const q of s.o) {
    if (q.dead || q.d.s === 'held' || !overlap(x, -20, w, 40, q.x, q.y, q.w, q.h)) continue;
    if (q.k === 'e_boulder') { setS(q, 'fly', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); q.own = own; q.vx = dir * 3; q.vy = -10.5; } else if (isRock(q)) kill(s, q, 'broken');
    else if (q.k === 'e_rubble') kill(s, q, 'used'); else if (foreign(q)) strikeObj(s, q, null, { dmg: 90, el: 'stone' });
  }
}
function raiseSlab(s, own, x, h, lean, dir) {
  clearSpot(s, x, 26, own, dir); emit(s, 'e_rise', { x, w: 26, h, k: 'e_slab' });
  return place(s, 'e_slab', own, { x, w: 26, h: 14, hp: 60 + Math.round(h * 0.5) }, { s: 'rise', H: h, up: Math.ceil(h / 4), lean: lean * dir, dir, kx: 1 + lean * 0.24, ky: -8, hit: 100 });
}
function raisePillar(s, own, x, h, dir) {
  clearSpot(s, x, 40, own, dir); emit(s, 'e_rise', { x, w: 40, h, k: 'e_pillar' });
  return place(s, 'e_pillar', own, { x, w: 40, h: 8, hp: 100 }, { s: 'rise', H: h, up: Math.ceil(h / 5), dir, kx: 1.5, ky: -9.4, hit: 103, lift: 1 });
}
const bulk = (z) => (z === 2 ? 62 : 44);
const mkBoulder = (s, own, x, y, z, d) => place(s, 'e_boulder', own, { x, y, w: bulk(z), h: bulk(z), hp: z === 2 ? 125 : 75 }, { z, firm: 0, ...d });
/** make any grippable solid one of ours, so every verb works on it. Ice stays ice. */
function adopt(s, q, own) {
  if (isRock(q)) { q.own = own; return q; }
  const p = { x: q.x, y: q.y, w: Math.round(q.w), h: Math.round(q.h), hp: Math.max(40, Math.round(q.hp || 0)) }, m = matOf(q) === 'stone' ? 0 : 1, flat = q.w > q.h * 1.3;
  kill(s, q, 'taken'); return place(s, flat ? 'e_plate' : 'e_slab', own, p, { m });
}
function rubble(s, own, x, hot) {
  const near = s.o.find((q) => q.k === 'e_rubble' && !q.dead && Math.abs(q.x - x) < 44); if (near) { near.t = 0; near.d.hot = Math.max(near.d.hot, hot); return; }
  spawn(s, 'e_rubble', { own, x: clamp(x, -C.HALF + 24, C.HALF - 24), y: -7, d: { hot, m: 0 } });
}

// ───────────────────────── rock: finding it ─────────────────────────
export const holding = (s, f) => s.o.find((o) => !o.dead && o.k === 'e_boulder' && o.d.s === 'held' && o.d.by === f.i) || null;
/** the rock a strike verb will use: the one carried, else the nearest in front, else the one underfoot */
export function rockFor(s, f, { reach = REACH, small = 0, tread = 0 } = {}) {
  const h = holding(s, f); if (h) return h;
  let best = null, bd = reach;
  for (const q of s.o) {
    if (!(isRock(q) || foreign(q) || (small && q.k === 'e_rubble' && !q.dead) || (tread && q.k === 'e_tread' && !q.dead))) continue;
    if (q.d.s === 'held' || q.d.s === 'call' || q.d.s === 'boom') continue;
    if (q.y - q.h / 2 > f.y + 6 || q.y + q.h / 2 < f.y - 104) continue;
    let g = gapTo(s, f, q); if (f.on === q.id) g = Math.max(g, reach - 1); else if ((q.x - f.x) * f.face < -4) continue;
    if (g < bd) { bd = g; best = q; }
  }
  return best;
}
/** during startup the feet close the last gap, so the hand always meets the stone */
function stepIn(s, f, t, until, opt) {
  if (t < 2 || t >= until) return; const q = rockFor(s, f, opt); if (!q || q.d.s === 'held' || f.on === q.id) return;
  const g = gapTo(s, f, q) - 3; f.vx = g > 0 ? Math.min(g, 8) * f.face : 0;
}

// ───────────────────────── rock: moving it ─────────────────────────
const clear = (s, o) => s.f.every((f) => { const [x, y, w, h] = hurtbox(f); return !overlap(o.x, o.y, o.w, o.h, x, y, w, h); });
/** a plate is low: whoever is in the way ends up standing on it instead of being squeezed out sideways */
function liftOn(s, o) {
  const top = o.y - o.h / 2; o.d.firm = 1;
  for (const f of s.f) if (Math.abs(f.x - o.x) < o.w / 2 + HW && f.y > top && f.y - C.FH < o.y + o.h / 2) { f.y = top; if (f.ground) f.on = o.id; }
}
function settle(s, o) { o.vx = 0; o.vy = 0; setS(o, 'rest', { firm: 0, b: 0 }); if (o.k === 'e_plate') liftOn(s, o); else if (clear(s, o)) o.d.firm = 1; }
const thud = (s, o, v = 1) => emit(s, 'e_thud', { x: o.x, y: Math.min(0, o.y + o.h / 2), w: o.w, v, k: o.k, m: o.d.m });
function shove(s, o, own, dir, v, go, smash) {
  o.own = own; setS(o, 'slide', { go: o.d.sunk ? go * 0.7 : go, smash: smash ? 1 : 0, firm: 1, dir }); o.vx = dir * v; o.vy = 0;
}
/** it tips over its leading bottom edge, bx */
function topple(s, o, own, dir, wait) {
  o.own = own; setS(o, 'fall', { wait, a: Math.round(clamp(o.d.lean * dir, 0, 20)), av: 0, dir, bx: o.x + (dir * o.w) / 2, T: o.w, H: o.h, firm: 1 });
}
/** thrown or rolled by hand; big ones leave slower */
function hurl(s, f, o, ang, pow, roll) {
  const slow = o.d.z === 2 ? 0.86 : 1, [ax, ay] = aim(f, ang); o.own = f.i; o.x = f.x + f.face * (HW + o.w / 2 + 2);
  if (roll) { o.y = Math.min(-o.h / 2, f.y - o.h / 2); setS(o, f.y < -1 ? 'fly' : 'roll', { b: 1, g: 0.34, firm: 0, src: 0, over: 0 }); o.vx = f.face * (6 + pow * 0.08) * slow; o.vy = 0; return; }
  const v = (8.8 + pow * 0.093) * slow; o.y = Math.min(-o.h / 2, f.y - 74); setS(o, 'fly', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); o.vx = ax * v; o.vy = ay * v;
}
function sprayShards(s, own, x, y, face, ang, cone, n, d = {}, life = 15) {
  for (let i = 0; i < n; i++) {
    const k = n > 1 ? (i / (n - 1)) * 2 - 1 : 0, a = ang + Math.round((k * cone) / 2), v = 12.4 + (i % 2) * 1.6;
    spawn(s, 'e_shard', { own, x: x + face * (i % 3) * 5, y: Math.min(-8, y - k * 15), vx: cosd(a) * v * face, vy: -sind(a) * v, life, d: { hot: 0, m: 0, r: i * 50, big: 0, weak: 0, src: 0, ...d } });
  }
}
/** a rock bursts away from the hand: more rock, more shards. Hot stays hot, ice stays ice. */
function shatter(s, own, face, y, q, ang, cone) {
  const m = q.d.m || (foreign(q) && matOf(q) !== 'stone') ? 1 : 0, hot = q.d.hot > 0 ? 1 : 0, small = q.k === 'e_rubble';
  const n = small ? 3 : q.k === 'e_boulder' ? (q.d.z === 2 ? 6 : 4) : q.h >= 108 || q.w >= 108 ? 6 : 5, x = q.x + (face * Math.min(q.w, 40)) / 4, src = q.id; kill(s, q, 'shattered');
  sprayShards(s, own, x, small ? -14 : clamp(y, -110, -24), face, small ? ang + 8 : ang, cone, n, { hot, m, src, weak: small ? 1 : 0 }); emit(s, 'e_burst', { x, y, dir: face, hot, m, n });
}
/** water on glowing stone: it bursts, and so does everyone beside it */
function steamBlast(s, o) {
  const { x, y, w, h } = o; kill(s, o, 'steam'); s.want.push(['steam', x, 5]); emit(s, 'e_blast', { x, y, w, h });
  for (const f of s.f) if (Math.abs(f.x - x) < w / 2 + 100 && f.y > y - h / 2 - 70) strike(s, f, { dmg: 65, stun: 32, kb: [9, -8], launch: 1, kd: 1, el: 'fire', block: 18 }, { i: -1, x, dir: sign(f.x - x), o: 1, key: 'steamblast' });
}
/** the blow a moving rock gives another object: hot rock also heats it */
const blow = (o, dmg) => (o.d.hot > 0 ? { dmg, el: 'stone', verb: 'heat', vpow: 2 } : { dmg, el: 'stone' });
/** flying and rolling rock meets a solid: both are hurt, the rock bounces off or goes through */
function bump(s, o, dmg) {
  for (const q of s.o) {
    if (q === o || q.dead || !isSolid(q) || q.id === o.d.src) continue;
    if (q.k === 'e_tread' && q.h < o.h * 0.6) continue; // rolls over a low step
    if ((q.x - o.x) * o.vx < 0 || !overlap(o.x + o.vx, o.y, o.w, Math.max(6, o.h - 8), q.x, q.y, q.w, q.h)) continue;
    strikeObj(s, q, null, blow(o, dmg)); thud(s, o, 0.7); o.d.src = q.id; o.hp -= 20;
    if (o.hp <= 0) { kill(s, o, 'broken'); return 1; }
    if (q.dead) { o.vx *= 0.7; continue; }
    if (q.k === 'e_boulder' && q.d.s === 'rest') { setS(q, 'roll', { firm: 0, b: 0, src: o.id }); q.own = o.own; q.vx = o.vx * 0.8; }
    o.vx *= -0.3; return 1;
  }
  return 0;
}
/** a moving rock drops chips behind it (drawing only) */
const shed = (s, o, n) => { if ((s.tick + o.id) % n === 0) emit(s, 'e_shed', { x: o.x, y: o.y, vx: o.vx, vy: o.vy, w: o.w, hot: o.d.hot > 0 ? 1 : 0, m: o.d.m }); };
/** nothing left to push someone into: the slab stops against them */
function pinned(s, f, dir, o) {
  if (f.x * dir >= C.HALF - HW - 0.5) return true;
  return s.o.some((q) => { if (q === o || q.dead || !isSolid(q)) return false; const g = (q.x - f.x) * dir - q.w / 2 - HW; return g > -5 && g < 1 && f.y > q.y - q.h / 2 + 2 && f.y - C.FH < q.y + q.h / 2; });
}

/** whoever a rising rock strikes rides its head, then flies: they never land on the thing that is throwing them */
function carryUp(f, o) { if (f.y > -o.h - 1) { f.y = -o.h - 1; f.vy = Math.min(f.vy, o.d.ky); f.ground = 0; f.on = 0; } }

const STATE = {
  rise(s, o, d) { const g = Math.min(d.up, d.H - o.h); if (g <= 0) { settle(s, o); return; } o.h += g; o.vy = -g; o.y = -o.h / 2 + g; if (d.lift) for (const f of s.f) if (f.st === 'hit' && Math.abs(f.x - o.x) < o.w / 2 + HW) carryUp(f, o); },
  rest(s, o, d) {
    if (!d.firm && clear(s, o)) d.firm = 1;
    if (d.H > 40 && !d.sunk && o.k !== 'e_boulder' && o.k !== 'e_plate' && floorAt(s, o.x) === FL.SAND) { d.sunk = 1; d.H = Math.round(d.H * 0.7); emit(s, 'e_sink', { x: o.x, w: o.w }); }
    if (d.sunk && o.h > d.H) { o.h = Math.max(d.H, o.h - 1.5); o.y = -o.h / 2; }
    if (o.y + o.h / 2 < -0.6) o.vy = Math.min(16, o.vy + 0.62);
  },
  slide(s, o, d) {
    const F = floorAt(s, o.x), slip = F === FL.ICE || F === FL.GLASS, dir = sign(o.vx), sp = Math.abs(o.vx);
    d.go -= sp * (slip ? 0.45 : F === FL.MUD ? 2.6 : F === FL.SAND ? 1.7 : 1);
    if (d.go <= 0) { o.vx *= slip ? 0.94 : 0.7; if (Math.abs(o.vx) < 1) { settle(s, o); return; } }
    for (const f of s.f) { // carried someone into something: stop flush against them
      const g = (f.x - o.x) * dir - o.w / 2 - HW; if (f.st === 'down' || g < -5 || g > sp + 1 || f.y <= o.y - o.h / 2 + 2) continue;
      if (pinned(s, f, dir, o)) { o.x = f.x - dir * (o.w / 2 + HW); thud(s, o, 0.8); settle(s, o); return; }
    }
    for (const q of s.o) {
      if (q === o || q.dead || !isSolid(q) || (q.x - o.x) * dir < 0 || !overlap(o.x + o.vx, o.y, o.w, o.h - 6, q.x, q.y, q.w, q.h)) continue;
      if (isRock(q) && q.d.s === 'slide' && q.vx * dir >= sp - 0.5) continue;
      if (isRock(q) && q.k !== 'e_pillar' && q.d.s === 'rest') { // stone passes the push on to stone
        if (q.k === 'e_boulder') { setS(q, 'roll', { firm: 0, b: 0, src: o.id }); q.own = o.own; q.vx = dir * (sp + 1); } else shove(s, q, o.own, dir, Math.max(6, sp * 0.92), Math.max(70, d.go * 0.75), d.smash);
        q.d.jolt = 8;
      } else { strikeObj(s, q, null, blow(o, 60)); if (q.dead) continue; }
      thud(s, o, 1); o.hp -= 12; o.x = q.x - dir * ((q.w + o.w) / 2); if (o.hp <= 0) kill(s, o, 'broken'); else settle(s, o); return;
    }
  },
  fall(s, o, d) {
    if (d.wait > 0) { d.wait--; return; }
    d.firm = 0; d.av += 1.5; d.a = Math.min(90, Math.round(d.a + d.av)); const si = sind(d.a), co = cosd(d.a);
    o.w = d.H * si + d.T * co; o.h = d.H * co + d.T * si; o.x = d.bx + (d.dir * (d.H * si - d.T * co)) / 2; o.y = -o.h / 2; o.vx = 0;
    if (d.a < 90) return;
    const w = d.H, h = d.T, x = clamp(d.bx + (d.dir * w) / 2, -C.HALF + w / 2, C.HALF - w / 2), { own, hp } = o, keep = { m: d.m, hot: d.hot, wet: d.wet, frost: d.frost, hp0: d.hp0, dir: d.dir, sd: d.sd }; kill(s, o, 'felled');
    for (const q of s.o) if (!q.dead && isSolid(q) && overlap(x, -h / 2, w - 8, h, q.x, q.y, q.w, q.h)) strikeObj(s, q, null, blow(o, 80));
    const p = place(s, 'e_plate', own, { x, w, h, hp }, keep); liftOn(s, p); thud(s, p, 1.3);
    if (d.hot > 0) paint(s, x, w + 40, FL.FIRE); else for (let k = -w / 2; k <= w / 2; k += 20) if (floorAt(s, x + k) === FL.FIRE) paint(s, x + k, 20, FL.DRY); // a slab smothers a fire
  },
  held(s, o, d) {
    const f = s.f[d.by]; o.vx = o.vy = 0;
    if (f.st === 'hit' || f.st === 'down' || f.st === 'held' || f.hp <= 0) { setS(o, 'hop', { firm: 0 }); o.vx = -f.face * 2.4; return; }
    d.n = Math.min(1, d.n + 0.12); o.x = f.x + f.vx + f.face * 3; o.y = Math.min(-o.h / 2, f.y + f.vy - 30 - (68 + o.h / 2) * d.n);
  },
  fly(s, o, d) { o.vy = Math.min(16, o.vy + d.g); d.r += o.vx * 1.5; shed(s, o, 3); bump(s, o, d.z === 2 ? 90 : 65); },
  roll(s, o, d) {
    const F = floorAt(s, o.x); o.vx *= F === FL.ICE || F === FL.GLASS ? 0.998 : F === FL.MUD ? 0.9 : F === FL.SAND ? 0.95 : 0.984; d.r += (o.vx * 115) / o.w;
    if (Math.abs(o.vx) < 0.9) settle(s, o); else { shed(s, o, 6); bump(s, o, d.z === 2 ? 80 : 55); }
  },
  home(s, o, d) {
    const f = s.f[d.by], tx = f.x + f.face * (HW + o.w / 2 + 8), dx = tx - o.x, ty = d.hi ? -Math.max(74, o.h / 2 + 12) : -o.h / 2; d.v = Math.min(14, d.v + 1.1);
    if (Math.abs(dx) <= d.v + 3 || ++d.n > 120) { setS(o, 'hop', { firm: 0 }); o.vx = 0; o.vy = -1; return; }
    o.vx = sign(dx) * d.v; o.vy = clamp((ty - o.y) * 0.22, -8, 8); shed(s, o, 3); if (o.k === 'e_boulder') d.r += o.vx * 1.6;
    if (bump(s, o, 65) && !o.dead) { setS(o, 'hop', { firm: 0 }); o.vy = -3; }
  },
  call(s, o, d) {
    if (d.wait > 0) { d.wait--; if (d.wait === 0) emit(s, 'e_uproot', { x: o.x, y: o.y, w: o.w, h: o.h }); return; }
    const dx = d.tx - o.x, dy = d.ty - o.y, l = len(dx, dy); d.v = Math.min(19, d.v + 1.6); d.r += 9;
    if (l <= d.v + 4 || ++d.n > 90) { o.x = d.tx; o.vx = o.vy = 0; o.w = o.h = 96; o.y = Math.min(-48, d.ty); d.s = 'boom'; d.n = 0; emit(s, 'e_burst', { x: o.x, y: d.ty, dir: 0, hot: d.hot > 0 ? 1 : 0, m: d.m, n: 8 }); return; }
    o.vx = (dx / l) * d.v; o.vy = (dy / l) * d.v; shed(s, o, 3);
  },
  boom(s, o, d) { if (++d.n > 2) { o.w = o.h = 44; kill(s, o, 'called'); } },
  hop(s, o) {
    o.vy = Math.min(16, o.vy + 0.62);
    if (o.vx) for (const q of s.o) if (q !== o && !q.dead && isSolid(q) && (q.x - o.x) * o.vx > 0 && overlap(o.x + o.vx, o.y, o.w, o.h - 6, q.x, q.y, q.w, q.h)) o.vx = 0;
  },
};
const LOOSE = { held: 1, fly: 1, roll: 1, home: 1, boom: 1 };

/** glowing stone burns whoever touches it, boils puddles and melts ice beside it */
function glowing(s, o) {
  const d = o.d; d.hot--; if (s.tick % 6 === 0) for (const f of s.f) { const [x, y, w, h] = hurtbox(f); if (!(f.inv > 0) && f.st !== 'down' && overlap(o.x, o.y, o.w + 8, o.h + 8, x, y, w, h)) status(s, f, 'burn', 60); }
  if (d.hot % 40 === 0 && d.s !== 'held') verb(s, 'heat', o.x, o.y, o.w + 14, o.h + 4, 1, { i: o.own, skip: o.id, fighters: false, floor: o.y + o.h / 2 > -4 });
}
const rockDef = {
  mat: 'stone', strikable: true, solid: (o) => (o.d.s === 'call' ? o.d.wait > 0 : !LOOSE[o.d.s] && o.d.firm === 1),
  tick(s, o) { const d = o.d; if (d.hot > 0) glowing(s, o); if (d.wet > 0) d.wet--; if (d.frost > 0) d.frost--; if (d.zap > 0) d.zap--; if (d.jolt > 0) d.jolt--; if (!o.dead) STATE[d.s](s, o, d); },
  floor(s, o) {
    const d = o.d, vy = o.vy; o.y = -o.h / 2; if (d.s === 'rise' || d.s === 'boom') return;
    if (d.s === 'fly') {
      if (d.hot > 0) paint(s, o.x, 50, FL.FIRE); if (vy > 1) thud(s, o, Math.min(1.2, vy / 8));
      if (vy > 4 && !d.b) { d.b = 1; o.vy = -vy * 0.34; o.vx *= 0.8; return; }
      if (o.k === 'e_boulder') { d.s = 'roll'; o.vy = 0; } else settle(s, o); return;
    }
    if (d.s === 'hop') { thud(s, o, 0.8); settle(s, o); return; }
    if (vy > 3 && d.s === 'rest') thud(s, o, 0.6); if (d.s !== 'call') o.vy = 0;
  },
  wall(s, o) {
    const q = o.d.s; if (q === 'slide') { thud(s, o, 0.9); settle(s, o); } else if (q === 'fly' || q === 'roll') { if (Math.abs(o.vx) > 3) thud(s, o, 0.7); o.vx *= -0.35; } else if (q !== 'call' && q !== 'home') o.vx = 0;
  },
  hit(s, o, v) {
    const d = o.d, sp = Math.abs(o.vx), out = { el: d.m ? 'ice' : 'stone' }, heavy = o.k !== 'e_boulder' || d.z === 2;
    if (d.hot > 0) out.status = { burn: 120 }; else if (d.m) out.status = { chill: 90 };
    if (d.s === 'rise') return Object.assign(out, { dmg: d.hit, stun: o.k === 'e_pillar' ? 39 : 35, kb: [d.kx, d.ky], launch: 1, from: v.x, dir: d.dir, block: 13, push: 2, onHit: d.lift ? (q, a, u) => carryUp(u, o) : undefined });
    if (d.s === 'slide') {
      if (sp < 4 || (v.x - o.x) * o.vx < 0) return null;
      return Object.assign(out, d.smash ? { dmg: 88, stun: 34, kb: [13, -5], launch: 1, wall: 1, block: 18, push: 8, stop: 11 } : { dmg: 70, stun: 38, kb: [sp, 0], wall: 1, block: 16, push: sp });
    }
    if (d.s === 'fall') { // contact when the falling face reaches the head; tight against the base is safe
      const hb = hurtbox(v), dist = (v.x - d.bx) * d.dir, si = sind(d.a); if (d.wait > 0 || d.a < 25 || dist < 30 || dist > d.H * si + 14) return null;
      const y = (dist * cosd(d.a)) / si; if (y > hb[3] - v.y || y < -v.y - 14) return null;
      return Object.assign(out, { dmg: 98, stun: 38, kb: [1.5, -5.5], launch: 1, kd: 1, h: 'high', block: 18, push: 5, stop: 13, from: d.bx, dir: d.dir });
    }
    if (d.s === 'fly') return len(o.vx, o.vy) < 3.5 ? null : Object.assign(out, { dmg: heavy ? 116 : 106, stun: heavy ? 34 : 30, kb: [heavy ? 9 : 7, -5], launch: 1, wall: 1, block: heavy ? 20 : 16, h: d.over ? 'high' : 'mid' });
    if (d.s === 'roll') return sp < 2.2 ? null : Object.assign(out, { dmg: heavy ? 96 : 78, stun: 30, kb: [3, -6.5], launch: 1, h: 'low', block: 15 });
    if (d.s === 'home') return Object.assign(out, { dmg: heavy ? 90 : 80, stun: 32, kb: [7, -3], h: d.hi ? 'mid' : 'low', from: o.x - o.vx * 5, block: 15 });
    if ((d.s === 'call' && d.wait === 0) || d.s === 'boom') return Object.assign(out, { dmg: 98, stun: 36, kb: [2, -8], launch: 1, block: 16, guard: 16 }); // on the way or on arrival, once per rock
    if (d.s === 'hop') return Math.abs(o.vy) < 1.2 ? null : Object.assign(out, { dmg: 62, stun: 26, kb: [4, -5.5], launch: 1, block: 12 });
    return null;
  },
  /** somebody caught it and sent it on, whatever it was doing: a boulder flies or rolls, a wall is heavy and slides. Rock still coming up is rooted. */
  turned(s, o) {
    const d = o.d; if (d.s === 'held' || d.s === 'boom') return; if (d.s === 'rise') { o.vx = 0; return; }
    const round = o.k === 'e_boulder', low = o.y + o.h / 2 > -2 && o.vy > -1; if (!round) { o.vx *= 0.6; o.vy *= 0.6; }
    if (!low) setS(o, 'fly', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); else if (Math.abs(o.vx) < 1) settle(s, o); else if (round) setS(o, 'roll', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); else shove(s, o, o.own, sign(o.vx), clamp(Math.abs(o.vx), 5, 9), 110, 0);
  },
  landed(s, o, v, r) {
    const d = o.d; if (r === 'hit') confirm(s, o.own);
    if (d.s === 'slide' && d.smash) { d.go = 0; o.vx *= 0.3; } else if (d.s === 'fly') { o.vx *= -0.2; o.vy = -3.5; d.b = 1; } else if (d.s === 'roll') o.vx *= 0.4;
  },
  struck(s, o, f, h) {
    const d = o.d, dmg = h.dmg || 0; d.jolt = 8;
    o.hp -= f && o.own === f.i && f.kind === 'earth' ? dmg * 0.3 : dmg; // his bare hands know where not to hit
    if (o.hp <= 0) { if (f && dmg >= 80 && d.s !== 'held') shatter(s, f.i, f.face, f.y - 60, o, 4, 34); else kill(s, o, 'broken'); return true; } // a heavy blow through a wall sends it on
    if (!f || d.s === 'held') return true;
    if (o.k === 'e_boulder' && d.s !== 'call' && d.s !== 'boom') {
      const up = !f.ground || h.launch || (h.kb && h.kb[1] < -5); o.own = f.i; o.vx = f.face * Math.min(12, 4 + dmg / 13); o.vy = up ? -6.5 : 0; setS(o, up || o.y + o.h / 2 < -2 ? 'fly' : 'roll', { b: 0, firm: 0, over: 0, src: 0, g: 0.34 });
    } else if ((d.s === 'rest' || d.s === 'slide') && (h.wall || dmg >= 90 || h.push > 8)) shove(s, o, f.i, f.face, 9, 100, 0);
    return true;
  },
  gone(s, o, why) {
    const d = o.d; if (why === 'taken' || why === 'felled') return;
    emit(s, 'e_break', { x: o.x, y: o.y, w: o.w, h: o.h, k: o.k, hot: d.hot > 0 ? 1 : 0, m: d.m, why });
    if (d.m) paint(s, o.x, o.w + 24, FL.WET); else if (why !== 'limit' && why !== 'steam') rubble(s, o.own, o.x, d.hot > 0 ? 200 : 0);
  },
  on: {
    heat(s, o, pow) {
      const d = o.d; if (d.m) { o.hp -= 34 * pow; if (o.hp <= 0) kill(s, o, 'melted'); return; }
      if (d.wet > 0) { d.wet = Math.max(0, d.wet - 160 * pow); emit(s, 'e_dry', { x: o.x, y: o.y, w: o.w, h: o.h }); return; }
      d.frost = 0; d.heat += pow; if (d.heat >= 2) { if (!d.hot) emit(s, 'e_hot', { x: o.x, y: o.y, w: o.w, h: o.h }); d.heat = 0; d.hot = Math.max(d.hot, 420); }
    },
    wet(s, o) { const d = o.d; d.heat = 0; if (d.m) return; if (d.hot > 0) steamBlast(s, o); else d.wet = 300; },
    cold(s, o, pow) {
      const d = o.d; d.heat = 0; if (d.m) { o.hp = Math.min(d.hp0, o.hp + 20 * pow); return; }
      if (d.hot > 0 || d.wet > 0) { d.hot = 0; d.wet = 0; d.jolt = 8; o.hp -= 45 * pow; emit(s, 'e_split', { x: o.x, y: o.y, w: o.w, h: o.h }); if (o.hp <= 0) { kill(s, o, 'broken'); return; } }
      d.frost = 240;
    },
    charge(s, o, pow) { // stone takes the bolt to ground, and pays for it
      const d = o.d; d.zap = 24; d.jolt = 8; o.hp -= (d.m ? 20 : 38) * pow; emit(s, 'e_ground', { x: o.x, y: o.y, w: o.w, h: o.h }); if (o.hp <= 0) kill(s, o, 'broken');
    },
    force(s, o, pow, q = {}) {
      const d = o.d, dx = clamp(q.dx || 0, -1.5, 1.5), dy = clamp(q.dy || 0, -1.5, 1.5), own = mine(q, o.own), z = o.k === 'e_boulder' ? (d.z === 2 ? 0.55 : 1) : 0.4, up = dy < -0.4 && pow >= 1.5;
      if (d.s === 'fly' || d.s === 'roll' || d.s === 'home' || d.s === 'hop') { // anything already moving curves
        o.vx = clamp(o.vx + dx * pow * 2.6 * z, -16, 16); o.vy = clamp(o.vy + dy * pow * 2.2 * z, -14, 16); if (d.s === 'roll' && up) { d.s = 'fly'; d.b = 0; d.g = 0.34; } if (d.s !== 'home' && own !== o.own) { o.own = own; o.mask = 0; }
      } else if (o.k === 'e_boulder' && d.s === 'rest' && pow >= 1) { o.own = own; setS(o, up ? 'fly' : 'roll', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); o.vx = dx * pow * 3 * z; o.vy = up ? dy * pow * 4 * z : 0; } else if (d.s === 'slide') o.vx = clamp(o.vx + dx * pow * 0.7, -14, 14);
      else if (o.k === 'e_slab' && d.s === 'rest' && pow >= 2.5 && Math.abs(dx) > 0.3) shove(s, o, own, sign(dx), 4 + pow, 45 * pow, 0); // only a strong push moves a slab
    },
  },
};
/** landing a rock shortens the recovery of the move that sent it: that is what makes combos */
const CONFIRM = { e_palm: 10, e_riser: 12, e_timber: 14, e_freight: 14, e_rampart: 12, e_bowl: 13, e_home: 12, e_quake: 10, e_answer_rise: 12, e_answer_toss: 14 };
function confirm(s, own) { const a = s.f[own]; if (a && a.st === 'move' && CONFIRM[a.m]) a.iasa = Math.min(a.iasa, a.t + CONFIRM[a.m]); }

defineObject('e_slab', { ...rockDef, w: 26, h: 100 });
defineObject('e_pillar', { ...rockDef, w: 40, h: 110 });
defineObject('e_boulder', { ...rockDef, w: 44, h: 44 });
defineObject('e_plate', { ...rockDef, w: 100, h: 26 });

/** what is left of a rock: not solid, but a kick, a stomp or a gust still finds ammunition in it */
function scatter(s, o, own, dir, ang, n = 3) { const hot = o.d.hot > 0 ? 1 : 0; kill(s, o, 'used'); sprayShards(s, own, o.x, -14, dir, ang, 30, n, { hot, weak: 1 }, 13); }
defineObject('e_rubble', {
  mat: 'rubble', w: 46, h: 14, life: 900, max: 3, strikable: true,
  tick(s, o) { if (o.d.hot > 0) o.d.hot--; },
  struck(s, o, f) { if (f) scatter(s, o, f.i, f.face, 14); return true; },
  on: { force(s, o, pow, q = {}) { if (pow >= 1.5 && q.dx) scatter(s, o, mine(q, o.own), sign(q.dx), 16); }, heat(s, o, pow) { if (pow >= 2) o.d.hot = 300; }, wet(s, o) { o.d.hot = 0; } },
});
/** flying stone: a splinter of something bigger, or (big) a stone thrown by hand. A cone counts as one blow for combo scaling. */
defineObject('e_shard', {
  mat: 'stone', w: 15, h: 15, life: 15,
  init(s, o) { if (o.d.big) o.w = o.h = 21; },
  tick(s, o) {
    const d = o.d; o.vy += d.big ? 0.2 : 0.12; d.r += o.vx * 2;
    for (const q of s.o) if (!q.dead && q.id !== d.src && isSolid(q) && overlap(o.x, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) { strikeObj(s, q, null, d.hot ? { dmg: 16, el: 'stone', verb: 'heat', vpow: 1 } : { dmg: d.big ? 30 : 16, el: d.m ? 'ice' : 'stone' }); kill(s, o, 'hit'); return; }
  },
  floor(s, o) { if (o.d.hot) paint(s, o.x, 40, FL.FIRE); else if (o.d.m && floorAt(s, o.x) === FL.DRY) paint(s, o.x, 20, FL.WET); kill(s, o, 'floor'); },
  hit(s, o, v) {
    const d = o.d, was = v.st === 'hit' ? v.stun : 0, out = d.big ? { dmg: 54, stun: 21, kb: [4, -2], block: 12, stop: 6 } : { dmg: d.weak ? 18 : 33, stun: 23, kb: [5, -2], block: 13, guard: 9, chip: 2, stop: 5 };
    out.el = d.m ? 'ice' : 'stone'; if (d.hot) out.status = { burn: 90 }; else if (d.m) out.status = { chill: 80 };
    out.onHit = (q, a, u) => { u.stun = Math.max(u.stun, was); if (was && u.used.e_shard > 1) u.combo--; }; return out;
  },
  landed(s, o, v, r) { if (r === 'hit') confirm(s, o.own); if (o.d.hot) paint(s, o.x, 30, FL.FIRE); kill(s, o, 'hit'); },
  on: { force(s, o, pow, q = {}) { o.vx = clamp(o.vx + (q.dx || 0) * pow * 2.4, -18, 18); o.vy = clamp(o.vy + (q.dy || 0) * pow * 2.4, -16, 16); if (mine(q, o.own) !== o.own) { o.own = q.i; o.mask = 0; } }, heat(s, o, pow) { if (!o.d.m && pow >= 2) o.d.hot = 1; }, wet(s, o) { o.d.hot = 0; } },
});
/** the stomp travelling through the floor. Everything resting on that floor jumps, and a digger is thrown out. */
defineObject('e_wave', {
  mat: 'tremor', w: 44, h: 26, life: 30,
  tick(s, o) {
    const dir = sign(o.vx), F = floorAt(s, o.x); if (F === FL.WET) paint(s, o.x, 24, FL.MUD); else if (F === FL.FIRE) paint(s, o.x, 24, FL.DRY); else if (F === FL.GLASS) { paint(s, o.x, 24, FL.DRY); emit(s, 'e_glass', { x: o.x }); }
    for (const q of s.o) {
      if (q.dead || o.d.seen.includes(q.id) || Math.abs(q.x - o.x) > q.w / 2 + 12 || q.y + q.h / 2 < -8) continue;
      if (isRock(q) && q.d.s === 'rest') { setS(q, 'hop', {}); q.own = o.own; q.vx = dir * 2.1; q.vy = -6.6; q.d.jolt = 8; } else if (q.k === 'e_rubble') scatter(s, q, o.own, dir, 62, 3); else if (foreign(q)) strikeObj(s, q, null, { dmg: 40, el: 'stone' }); else continue;
      o.d.seen.push(q.id);
    }
    for (const f of s.f) if (f.i !== o.own && f.kind === 'earth' && f.res.under && Math.abs(f.x - o.x) < 30) surface(s, f, 1);
  },
  turned(s, o) { o.vx = sign(o.vx) * clamp(Math.abs(o.vx), 6, 10); o.vy = 0; o.y = -o.h / 2; }, // it cannot leave the floor
  hit: () => ({ dmg: 93, stun: 28, kb: [3.5, 0], h: 'low', el: 'stone', block: 13, push: 5 }),
  landed(s, o, v, r) { if (r === 'hit') confirm(s, o.own); },
});
/** the hump of earth that follows a digger: the honest tell */
defineObject('e_mound', { mat: 'tremor', w: 60, h: 18, life: 90, zone: 1, tick(s, o) { const f = s.f[o.own]; if (!f.res.under) { kill(s, o, 'used'); return; } o.x = f.x; o.y = -7; } });

/** one step of a tilted stretch of stage. Eight of them make a slope that everyone slides down. */
defineObject('e_tread', {
  mat: 'stone', w: 40, h: 40, hp: 70, max: 8, life: 320, solid: true, strikable: true,
  tick(s, o) {
    const d = o.d; if (d.jolt > 0) d.jolt--; if (d.zap > 0) d.zap--;
    if (d.s === 'rise') { const g = Math.min(Math.ceil(d.H / 4), d.H - o.h); if (g <= 0) { d.s = 'rest'; o.vy = 0; } else { o.h += g; o.vy = -g; o.y = -o.h / 2 + g; } return; }
    if (o.t > o.life - 12) { o.h = Math.max(4, o.h - d.H / 12); o.y = -o.h / 2; return; }
    for (const f of s.f) if (f.on === o.id && f.ground) {
      f.x += d.dir * (f.kind === 'earth' && f.res.foot >= 3 ? 0 : f.st === 'hit' ? 2.4 : 1.7); let top = 0, id = 0; // full Footing holds still
      for (const q of s.o) if (!q.dead && q.k === 'e_tread' && Math.abs(f.x + f.vx - q.x) < q.w / 2 + HW && q.y - q.h / 2 < top) { top = q.y - q.h / 2; id = q.id; }
      if (id && top > f.y && top - f.y <= 12) { f.y = top; f.on = id; } // feet stay on the slope going down
    }
  },
  floor(s, o) { o.y = -o.h / 2; },
  hit(s, o, v) { const dx = v.x - o.x; return o.d.s === 'rise' && Math.abs(dx) <= 20 ? { dmg: 124, stun: 32, kb: [7, -10], launch: 1, wall: 1, el: 'stone', from: v.x, dir: o.d.dir, block: 20, push: 8, guard: 34, stop: 14 } : null; },
  landed(s, o, v) { for (const q of s.o) if (q.k === 'e_tread' && q.own === o.own) q.mask |= 1 << v.i; }, // the slope is one blow
  turned(s, o) { const q = s.o.find((p) => p.k === 'e_tread' && p !== o && p.own === o.d.by); o.own = o.d.by; o.mask = q ? q.mask : 3; o.vx = 0; }, // part of the floor: it cannot be sent anywhere
  struck(s, o, f, h) { o.d.jolt = 8; o.hp -= f && f.i === o.own ? 0 : h.dmg || 0; if (o.hp <= 0) kill(s, o, 'broken'); return true; },
  gone(s, o, why) { if (why === 'broken' || why === 'shattered') emit(s, 'e_break', { x: o.x, y: o.y, w: o.w, h: o.h, k: o.k, hot: 0, m: 0, why }); },
  on: { charge(s, o, pow) { o.d.zap = 24; o.hp -= 30 * pow; if (o.hp <= 0) kill(s, o, 'broken'); } },
});
/** a hillside that walks: Two Hills Meet */
defineObject('e_hill', {
  mat: 'stone', w: 64, h: 170, hp: 500, max: 2, life: 220, solid: true, strikable: true,
  tick(s, o) {
    const d = o.d; if (d.jolt > 0) d.jolt--;
    if (d.s === 'rise') { const g = Math.min(29, 170 - o.h); if (g <= 0) { d.s = 'walk'; o.vy = 0; } else { o.h += g; o.vy = -g; o.y = -o.h / 2 + g; } return; }
    if (d.s === 'walk') {
      const left = (d.tx - o.x) * d.dir; if (left <= 0.5) { d.s = 'shut'; o.vx = 0; emit(s, 'e_thud', { x: o.x + d.dir * 30, y: 0, w: 120, v: 1.4, k: o.k, m: 0 }); return; }
      d.v = Math.min(16, d.v + 1.6); o.vx = d.dir * Math.min(d.v, left);
      for (const q of s.o) if (!q.dead && q.k !== 'e_hill' && isSolid(q) && overlap(o.x + o.vx, o.y, o.w, o.h, q.x, q.y, q.w, q.h)) strikeObj(s, q, null, { dmg: 400, el: 'stone' });
      return;
    }
    const p = s.o.find((q) => !q.dead && q.k === 'e_hill' && q.own === o.own && q !== o); if (p && p.d.s !== 'shut') return; // the first to arrive waits for the other
    if (++d.n === 1 && p && !p.d.met) { d.met = 1; clap(s, o, (o.x + p.x) / 2); } if (d.n > 32) kill(s, o, 'time');
  },
  floor(s, o) { o.y = -o.h / 2; if (o.d.s !== 'rise') o.vy = 0; }, wall() {},
  hit(s, o) { const d = o.d, up = d.s === 'rise'; return d.s === 'shut' ? null : { dmg: 108, stun: 46, kb: [up ? 13 : 16, up ? -5 : 0], launch: up ? 1 : 0, wall: 1, el: 'stone', from: o.x - d.dir * 40, dir: d.dir, block: 24, push: 15, guard: 40, stop: 12 }; },
  landed(s, o, v) { o.d.was |= 1 << v.i; }, turned(s, o) { o.own = o.d.by; o.mask = o.d.was; o.vx = 0; }, // a hillside takes orders from nobody else
  struck(s, o, f, h) { o.d.jolt = 8; o.hp -= h.dmg || 0; if (o.hp <= 0) kill(s, o, 'broken'); return true; },
  gone(s, o, why) { emit(s, 'e_break', { x: o.x, y: o.y, w: o.w, h: o.h, k: o.k, hot: 0, m: 0, why }); rubble(s, o.own, o.x, 0); },
});
/** the hills arrive. Whoever they carried here is caught between them; whoever chose the gap is untouched. */
function clap(s, o, x) {
  emit(s, 'e_clap', { x, y: -80 }); const v = s.f[1 - o.own];
  if (v.used.e_hill && v.st === 'hit' && Math.abs(v.x - x) < 95) strike(s, v, { dmg: 112, stun: 46, kb: [0, -13], launch: 1, kd: 1, el: 'stone', unblock: 1, stop: 18 }, { i: o.own, x: v.x, dir: 1, o: 1, key: 'e_clap' });
}

// ───────────────────────── Footing, plates and the carried boulder ─────────────────────────
const SPEND = { e_quarry: 1, e_sleeves: 1 }; // these are paid for with Footing, so they do not also earn it
const pay = (f, n) => { const k = Math.min(n, f.res.foot); f.res.foot -= k; return k; };
/** what stands between a blow and Dolmen: the boulder over his head, then the plates on his arms. Neither stops a throw. */
function shell(s, f, a, h, src) {
  if (h.h === 'grab' || !(h.dmg > 0) || guarding(f, h, src.x) > 0) return '';
  const b = holding(s, f), ahead = Math.abs(src.x - f.x) < 4 || sign(src.x - f.x) === f.face, say = (dmg) => { s.stop = Math.max(s.stop, 6); emit(s, 'armor', { i: f.i, x: f.x + f.face * 14, y: f.y - 58, dmg, el: h.el }); };
  if (b && ahead && h.h !== 'low') { strikeObj(s, b, null, { dmg: h.dmg, el: h.el, verb: h.verb, vpow: h.vpow }); say(0); return 'armor'; }
  if (f.res.plates > 0) { const d = Math.round(h.dmg * 0.25); f.res.plates--; f.hp = Math.max(1, f.hp - d); say(d); emit(s, 'e_plate', { i: f.i, x: f.x, y: f.y - 60, n: f.res.plates }); return 'armor'; }
  return '';
}
const shielded = (m) => { const own = m.counter; m.counter = (s, f, a, h, src) => (own ? own.call(m, s, f, a, h, src) : '') || shell(s, f, a, h, src); return m; };
/** two Footing or more: heavy strikes shrug off a light blow on the way in */
const braced = (from, to) => (f) => (f.res.foot >= 2 ? [from, to, 120] : null);
const noRock = (list) => (s, f) => (f.pend === 'rock' ? [] : list);

// ───────────────────────── Under Road ─────────────────────────
const roadPlan = (s, f) => { const v = floorAt(s, f.x) === FL.SAND ? 17 : 12; return { v, out: 10 + Math.ceil(Math.abs(f.p.d) / v) + (f.p.x === 2 ? 16 : 0) }; };
function surface(s, f, thrown) {
  f.res.under = 0; f.res.out = f.t; f.res.ej = thrown ? 1 : 0; f.iasa = f.t + 4 + (thrown ? 28 : f.p.x ? 22 : 11); f.inv = 0;
  emit(s, 'e_emerge', { i: f.i, x: f.x, up: f.p.x && !thrown ? 1 : 0 }); if (f.p.x && !thrown) clearSpot(s, f.x, 40, f.i, f.face);
}

// ───────────────────────── Still Ground, Vault, Homecoming ─────────────────────────
const ANSWERS = ['e_answer_palm', 'e_answer_rise', 'e_answer_toss'];
function answer(s, f) { const { k, r } = f.p; emit(s, 'e_answer', { i: f.i, x: f.x, y: f.y, k, r }); force(s, f, ANSWERS[k], {}); s.stop = Math.max(s.stop, 6); }
function perchFor(s, f) {
  let best = null, bd = 150;
  for (const q of s.o) {
    if (q.dead || !isSolid(q) || q.k === 'e_hill' || q.id === f.on || q.y - q.h / 2 < f.y - 190 || q.y - q.h / 2 > f.y - 16) continue;
    const g = gapTo(s, f, q) + ((q.x - f.x) * f.face < 0 ? 60 : 0); if (g < bd) { bd = g; best = q; }
  }
  return best;
}
const callable = (s, f) => s.o.filter((q) => ((isRock(q) && (q.d.s === 'rest' || q.d.s === 'roll' || q.d.s === 'slide')) || foreign(q)) && Math.abs(q.x - f.x) > q.w / 2 + 44);
const LEAP = [{ id: 'a', type: 'aim', name: 'Leap', min: -20, max: 160, def: 30, pow: 1, powMin: 40, powDef: 80 }];

const moves = [
  ...commons({
    step: {
      desc: 'A heavy step along the ground. Slower and shorter than most. Sand never slows Dolmen.', params: [{ id: 'd', type: 'slider', name: 'Distance', min: -120, max: 160, def: 95, unit: 'px', spot: 1 }],
      len: (s, f) => 8 + Math.round(Math.abs(f.p.d) / 17),
      tick(s, f, o, t) { const n = f.iasa - 4, k = !f.on && floorAt(s, f.x) === FL.SAND ? 1 / 0.7 : 1; if (t >= 2 && t < 2 + n) f.vx = (f.p.d / n) * f.face * k; if (t >= f.iasa - 2) f.vx *= 0.3; },
    },
    leap: { desc: 'A short, heavy jump. Dolmen is weak in the air and gets only one air action.', power: 12.6 },
    plunge: {
      name: 'Deadfall', cat: 'strike', nofeint: 1, startup: 5, active: 40, recovery: 10, desc: 'Drop feet first like a stone. Landing on a rock bursts it to both sides. Must be blocked high, and leaves Dolmen open if it misses.',
      tick(s, f, o, t) { if (t < 5) { f.vx *= 0.6; f.vy = Math.min(f.vy * 0.5, 0.5); } if (t === 5) f.vy = 16; },
      hits: (s, f) => (f.ground ? [] : [{ at: [5, 45], box: [0, -10, 46, 44], dmg: 94, stun: 28, kb: [4, -5], launch: 1, h: 'high', el: 'stone', block: 14 }]),
      onLand(s, f) {
        f.iasa = f.t + 14; emit(s, 'e_thud', { x: f.x, y: f.y, w: 60, v: 1, k: 'body', m: 0 }); const q = f.on ? s.o.find((r) => r.id === f.on) : null; if (!q || !isRock(q)) return;
        const d = { hot: q.d.hot > 0 ? 1 : 0, m: q.d.m, src: q.id }, { x } = q, y = q.y - q.h / 4; kill(s, q, 'shattered'); for (const k of [f.face, -f.face]) sprayShards(s, f.i, x, y, k, 8, 50, 3, d); emit(s, 'e_burst', { x, y, dir: 0, hot: d.hot, m: d.m, n: 6 });
      },
      anim: [[0, 'tuck'], [4, 'dropCoil', 'out'], [7, 'dropStomp', 'snap'], [60, 'dropStomp']], ai: { role: 'heavy', range: [0, 60] },
    },
    roll: { name: 'Shoulder Slip', params: [{ id: 'd', type: 'slider', name: 'Distance', min: -100, max: 130, def: 105, unit: 'px', spot: 1 }] },
    grab: { desc: 'Seize a grounded opponent, guard or no guard, and throw them where you aim. Throwing them into a slab is best. Loses to strikes and jumps.', throwDmg: 100, throwPow: 12, ai: { role: 'grab', range: [0, 58] } },
  }),

  // ── raising rock
  {
    id: 'e_rampart', name: 'Rampart', cat: 'element', startup: 10, active: 5, recovery: 9, armor: braced(3, 10),
    desc: 'Raise a slab of rock that stays. It stops projectiles, strikes and bodies, and hits whoever stands on that spot. Later you can shatter, shove, topple or climb it, and so can they. Jump it or break it.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: 44, max: 210, def: 62, unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 60, max: 130, def: 104, unit: 'px' }, { id: 'l', type: 'slider', name: 'Lean', min: -25, max: 25, def: 0 }],
    tick(s, f, o, t) { if (t === 5) emit(s, 'e_crack', { x: front(s, f, f.p.d), w: 40 }); if (t === 10) raiseSlab(s, f.i, front(s, f, f.p.d), f.p.h, f.p.l, f.face); },
    anim: [[0, 'stand'], [7, 'digIn', 'out'], [10, 'raiseUp', 'snap'], [16, 'raiseUp'], [26, 'stand']], ai: { role: 'setup', range: [70, 420] },
  },
  {
    id: 'e_riser', name: 'Riser', cat: 'element', startup: 10, active: 5, recovery: 16, armor: braced(3, 10),
    desc: 'A pillar bursts up at the spot you choose and throws whoever is there into the air. Farther away takes longer. Distance 0 lifts you instead. Moving sideways avoids it.',
    params: [{ id: 'x', type: 'slider', name: 'Distance', min: 0, max: 330, def: toFoe(0, 330), unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 50, max: 130, def: 96, unit: 'px' }],
    len: (s, f) => 28 + Math.floor(f.p.x / 60), intr: (f) => f.iasa - 8,
    tick(s, f, o, t) {
      const n = 10 + Math.floor(f.p.x / 60); if (t === 10) f.res.rx = Math.round(f.p.x < 26 ? clamp(f.x, -C.HALF + 20, C.HALF - 20) : front(s, f, f.p.x));
      if (t >= 10 && t < n) emit(s, 'e_run', { x: f.x + (f.res.rx - f.x) * ((t - 9) / Math.max(1, n - 9)) }); if (t === n) raisePillar(s, f.i, f.res.rx, f.p.h, f.face);
    },
    anim: (f) => (f.p.x < 26 ? [[0, 'stand'], [9, 'digIn', 'out'], [11, 'stompLow', 'snap'], [16, 'perch'], [32, 'stand']] : [[0, 'stand'], [7, 'stompHigh', 'out'], [10, 'stompLow', 'snap'], [11 + Math.floor(f.p.x / 60), 'fistUp', 'snap'], [18 + Math.floor(f.p.x / 60), 'fistUp'], [30 + Math.floor(f.p.x / 60), 'stand']]), ai: { role: 'launch', range: [0, 330] },
  },
  {
    id: 'e_quarry', name: 'Quarry', cat: 'element', startup: 16, active: 1, recovery: 8,
    desc: 'Tear a boulder from the floor and carry it overhead. While you carry it, it takes hits from the front for you. Low hits, hits from behind and throws get past it. Big costs 1 Footing, unless there is rubble to use.',
    params: [{ id: 'z', type: 'toggle', name: 'Size', opts: ['Small', 'Big'], def: 0 }], can: (s, f) => (holding(s, f) ? 'Already carrying a boulder' : true),
    tick(s, f, o, t) {
      if (t !== 16) return; let q = rockFor(s, f, { small: 1, reach: 80 }); if (q && q.k !== 'e_boulder' && q.k !== 'e_rubble') q = null;
      if (q && q.k === 'e_boulder') { q.own = f.i; setS(q, 'held', { by: f.i, n: 0.3, firm: 0 }); emit(s, 'e_uproot', { x: q.x, y: q.y, w: q.w, h: q.h }); return; }
      const big = f.p.z && (q || pay(f, 1)) ? 2 : 1, hot = q && q.d.hot > 0 ? 300 : 0; if (q) kill(s, q, 'used');
      mkBoulder(s, f.i, f.x + f.face * 24, -bulk(big) / 2, big, { s: 'held', by: f.i, n: 0.1, hot }); emit(s, 'e_uproot', { x: f.x + f.face * 24, y: 0, w: 50, h: 20 });
    },
    anim: [[0, 'stand'], [9, 'digDeep', 'out'], [16, 'heave', 'snap'], [21, 'hoist', 'out'], [27, 'hoist']], ai: { role: 'setup', range: [140, 600] },
  },

  // ── strike verbs: each does something with rock, and something plainer without
  {
    id: 'e_palm', name: 'Shatterpalm', cat: 'strike', startup: 9, active: 4, recovery: 15, onHit: 22, onBlock: 29, armor: braced(2, 9),
    desc: 'Drive a palm through the nearest rock: it bursts into a cone of shards. A narrow cone hurts most, a wide one catches jumps. With no rock in reach it is a short, solid push. Stay outside the cone.',
    params: [{ id: 'a', type: 'aim', name: 'Aim', min: -30, max: 60, def: aimFoe(-30, 60) }, { id: 'w', type: 'slider', name: 'Cone', min: 10, max: 70, def: 24 }],
    tick(s, f, o, t) {
      stepIn(s, f, t, 9, { small: 1, tread: 1 }); if (t !== 9) return; const q = rockFor(s, f, { small: 1, tread: 1 });
      if (q) { f.pend = 'rock'; shatter(s, f.i, f.face, f.y - 62, q, f.p.a, f.p.w); } else verb(s, 'force', f.x + f.face * 50, f.y - 58, 70, 60, 1, { i: f.i, dx: f.face, dy: 0, floor: false });
      emit(s, 'e_palm', { x: f.x + f.face * 44, y: f.y - 62, dir: f.face, rock: q ? 1 : 0 });
    },
    hits: noRock([{ at: [9, 12], box: [44, -60, 74, 40], dmg: 98, stun: 25, kb: [7, 0], el: 'stone', block: 14, push: 7 }]),
    anim: [[0, 'stand'], [6, 'palmCoil', 'out'], [9, 'palmHit', 'snap'], [15, 'palmHit'], [22, 'palmSettle'], [31, 'stand']], ai: { role: 'poke', range: [0, 100] },
  },
  {
    id: 'e_freight', name: 'Freight', cat: 'strike', startup: 14, active: 4, recovery: 20, onHit: 30, onBlock: 38, armor: braced(3, 14),
    desc: 'Heel-shove the nearest slab so it slides along the floor whole. Carry drags people into walls and other rock. Smash is faster and blasts them away. With no rock it is a heavy kick. Jump over it, or break it mid-slide.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: 60, max: 460, def: 300, unit: 'px', spot: 1 }, { id: 'k', type: 'toggle', name: 'Impact', opts: ['Carry', 'Smash'], def: 0 }],
    tick(s, f, o, t) {
      stepIn(s, f, t, 14, { small: 1 }); if (t !== 14) return; let q = rockFor(s, f, { small: 1 }); emit(s, 'e_palm', { x: f.x + f.face * 48, y: f.y - 44, dir: f.face, rock: q ? 1 : 0 }); if (!q) return; f.pend = 'rock';
      if (q.k === 'e_rubble') { scatter(s, q, f.i, f.face, 10, 4); return; }
      q = adopt(s, q, f.i); if (q.k === 'e_boulder') { hurl(s, f, q, 0, f.p.k ? 100 : 70, 1); return; }
      shove(s, q, f.i, f.face, f.p.k ? 14 : 10, f.p.d, f.p.k); emit(s, 'e_uproot', { x: q.x, y: 0, w: q.w + 10, h: 10 });
    },
    hits: noRock([{ at: [14, 17], box: [42, -48, 70, 32], dmg: 104, stun: 28, kb: [13, -3.5], launch: 1, wall: 1, el: 'stone', block: 14, push: 9 }]),
    anim: [[0, 'stand'], [9, 'kickCoil', 'out'], [14, 'heelShove', 'snap'], [20, 'heelShove'], [27, 'kickPlant'], [38, 'stand']], ai: { role: 'heavy', range: [0, 300] },
  },
  {
    id: 'e_timber', name: 'Timber', cat: 'strike', startup: 18, active: 4, recovery: 18, onHit: 34, onBlock: 40, armor: braced(4, 18),
    desc: 'Bring rock down on their head: a slab topples and lies flat as a platform, a boulder is spiked, a plate is flipped back up. Without rock, a double hammer-fist. Must be blocked high. Safe if you stand tight against the base.',
    params: [{ id: 'n', type: 'slider', name: 'Hold before it falls', min: 0, max: 26, def: 0, unit: 't' }],
    tick(s, f, o, t) {
      stepIn(s, f, t, 18, {}); if (t !== 18) return; let q = rockFor(s, f, {}); if (!q) { emit(s, 'e_thud', { x: f.x + f.face * 52, y: f.y, w: 40, v: 0.8, k: 'body', m: 0 }); return; }
      f.pend = 'rock'; q = adopt(s, q, f.i); emit(s, 'e_palm', { x: f.x + f.face * 44, y: f.y - 70, dir: f.face, rock: 1 });
      if (q.k === 'e_boulder') { const held = q.d.s === 'held'; if (held) { q.x = f.x + f.face * 34; q.y = f.y - 96; } setS(q, 'fly', { b: 1, g: 0.62, over: 1, firm: 0, src: 0 }); q.vx = f.face * 5.4; q.vy = held ? 4 : -7.5; } else if (q.k === 'e_plate') {
        const { x, w, hp } = q, k = { m: q.d.m, hot: q.d.hot, wet: q.d.wet, hp0: q.d.hp0, sd: q.d.sd }; kill(s, q, 'taken'); emit(s, 'e_rise', { x, w: 26, h: w, k: 'e_slab' });
        place(s, 'e_slab', f.i, { x: clamp(x + f.face * (w / 2 - 13), -C.HALF + 13, C.HALF - 13), w: 26, h: 26, hp }, { s: 'rise', H: w, up: Math.ceil(w / 4), dir: f.face, kx: 3, ky: -8, hit: 74, lift: 1, ...k });
      } else topple(s, q, f.i, f.face, f.p.n);
    },
    hits: noRock([{ at: [18, 21], box: [36, -52, 56, 88], dmg: 90, stun: 32, kb: [3, -4], launch: 1, kd: 1, h: 'high', el: 'stone', block: 15 }]),
    anim: [[0, 'stand'], [12, 'fellUp', 'out'], [18, 'fellDown', 'snap'], [26, 'fellDown'], [40, 'stand']], ai: { role: 'heavy', range: [0, 170] },
  },
  {
    id: 'e_bowl', name: 'Bowl', cat: 'element', startup: 11, active: 1, recovery: 11,
    desc: 'Throw or roll the boulder you carry, or the nearest rock. It hits hard and stays where it stops. With nothing near, throws a small stone. A boulder can be punched back, and a wall stops it.',
    params: [{ id: 'a', type: 'aim', name: 'Throw', min: -30, max: 100, def: 14, pow: 1, powMin: 20, powDef: 75, arc: 1 }, { id: 'k', type: 'toggle', name: 'Way', opts: ['Throw', 'Roll'], def: 0 }],
    tick(s, f, o, t) {
      stepIn(s, f, t, 11, {}); if (t !== 11) return; let q = rockFor(s, f, {});
      if (!q) { const [ax, ay] = aim(f, f.p.k ? -6 : f.p.a), v = 8 + f.p.ar * 0.055; spawn(s, 'e_shard', { own: f.i, x: f.x + f.face * 34, y: f.y - (f.p.k ? 22 : 72), vx: ax * v, vy: ay * v, life: 60, d: { hot: 0, m: 0, r: 0, big: 1, weak: 0, src: 0 } }); emit(s, 'e_throw', { x: f.x + f.face * 34, y: f.y - 70, z: 0 }); return; }
      if (q.k !== 'e_boulder') { // tear the slab, pillar or ice wall out and throw the lump
        const z = q.w * q.h > 3200 ? 2 : 1, m = q.d.m || (foreign(q) && matOf(q) !== 'stone') ? 1 : 0, hot = q.d.hot || 0; emit(s, 'e_break', { x: q.x, y: q.y, w: q.w, h: q.h, k: q.k, hot: hot ? 1 : 0, m, why: 'ripped' }); kill(s, q, 'taken'); q = mkBoulder(s, f.i, f.x + f.face * 40, f.y - 74, z, { m, hot });
      }
      hurl(s, f, q, f.p.a, f.p.ar, f.p.k); emit(s, 'e_throw', { x: q.x, y: q.y, z: q.d.z });
    },
    anim: (f) => (f.p.k ? [[0, 'stand'], [7, 'hurlCoil', 'out'], [11, 'bowlLow', 'snap'], [18, 'bowlLow'], [29, 'stand']] : [[0, 'stand'], [7, 'hurlCoil', 'out'], [11, 'hurlOut', 'snap'], [17, 'hurlOut'], [29, 'stand']]), ai: { role: 'zone', range: [110, 520] },
  },
  {
    id: 'e_gravel', name: 'Gravel Kick', cat: 'strike', startup: 5, active: 3, recovery: 9, onHit: 14, onBlock: 17,
    desc: 'Dolmen\'s fastest hit: a scuff of the foot that sprays grit at the shins. Must be blocked low. Kicks loose rubble across the floor, rolls a boulder, and smothers flames.',
    tick(s, f, o, t) { if (t !== 5) return; emit(s, 'e_spray', { x: f.x + f.face * 24, y: f.y - 6, dir: f.face }); if (!f.on) for (let k = 20; k <= 90; k += 20) if (floorAt(s, f.x + f.face * k) === FL.FIRE) paint(s, f.x + f.face * k, 20, FL.DRY); },
    hits: [{ at: [5, 7], box: [50, -17, 88, 36], dmg: 45, stun: 22, kb: [3, 0], h: 'low', el: 'stone', block: 9, push: 4 }],
    anim: [[0, 'stand'], [3, 'scuffBack', 'out'], [5, 'scuff', 'snap'], [9, 'scuff'], [17, 'stand']], ai: { role: 'poke', range: [0, 96] },
  },
  {
    id: 'e_quake', name: 'Aftershock', cat: 'element', startup: 11, active: 1, recovery: 11, armor: braced(3, 11),
    desc: 'Stomp a wave along the floor. It hits low, and every rock it passes hops forward and hits too. It turns puddles to mud and throws diggers out of the ground. Jump it, or block low.',
    params: [{ id: 'r', type: 'slider', name: 'Reach', min: 120, max: 420, def: toFoe(160, 420, 60), unit: 'px', spot: 1 }, { id: 'k', type: 'toggle', name: 'Way', opts: ['Forward', 'Both sides'], def: 0 }],
    tick(s, f, o, t) {
      if (t !== 11) return; emit(s, 'e_stomp', { x: f.x + f.face * 14, y: f.y }); const v = 11.5, r = f.p.k ? f.p.r * 0.6 : f.p.r;
      for (const dir of f.p.k ? [f.face, -f.face] : [f.face]) spawn(s, 'e_wave', { own: f.i, x: f.x + dir * 30, y: -11, vx: dir * v, life: Math.ceil(r / v), d: { seen: f.on ? [f.on] : [] } });
    },
    anim: [[0, 'stand'], [7, 'stompHigh', 'out'], [11, 'stompLow', 'snap'], [18, 'stompLow'], [25, 'stand']], ai: { role: 'zone', range: [40, 400] },
  },
  {
    id: 'e_home', name: 'Homecoming', cat: 'element', startup: 16, active: 1, recovery: 14,
    desc: 'A rock you left behind flies back to your hands and hits whoever stands in between, from behind. Low must be jumped, High can be ducked. Another solid in the way stops it.',
    params: [{ id: 'w', type: 'toggle', name: 'Which', opts: ['Farthest', 'Nearest'], def: 0 }, { id: 'h', type: 'toggle', name: 'Path', opts: ['Low', 'High'], def: 1 }],
    can: (s, f) => (callable(s, f).length ? true : 'No rock out there to call'),
    tick(s, f, o, t) {
      if (t !== 8 && t !== 16) return; const L = callable(s, f); if (!L.length) return; let q = L[0];
      for (const r of L) { const a = Math.abs(r.x - f.x), b = Math.abs(q.x - f.x); if (f.p.w ? a < b : a > b) q = r; }
      if (t === 8) { emit(s, 'e_crack', { x: q.x, w: q.w + 30 }); return; }
      q = adopt(s, q, f.i); emit(s, 'e_uproot', { x: q.x, y: q.y, w: q.w, h: q.h }); setS(q, 'home', { by: f.i, hi: f.p.h, v: 3, n: 0, firm: 0, src: 0 });
    },
    anim: [[0, 'stand'], [8, 'callOut', 'out'], [13, 'callOut'], [16, 'callPull', 'snap'], [24, 'callPull'], [35, 'stand']], ai: { role: 'zone', range: [40, 500] },
  },

  // ── armour
  {
    id: 'e_sleeves', name: 'Stone Sleeves', cat: 'guard', startup: 10, active: 1, recovery: 11, nofeint: 1,
    desc: 'Wrap your arms in plates of rock. Each plate soaks up one hit. Costs 1 Footing per plate; rock or rubble in reach pays for two. They crumble after 9 seconds. Throws ignore plates.',
    params: [{ id: 'n', type: 'slider', name: 'Plates', min: 1, max: 3, def: (s, f) => clamp(f.res.foot, 1, 3) }],
    can: (s, f) => (f.res.plates >= 3 ? 'Plates are full' : f.res.foot > 0 || rockFor(s, f, { small: 1 }) ? true : 'Needs Footing or a rock in reach'),
    tick(s, f, o, t) {
      if (t !== 10) return; const q = rockFor(s, f, { small: 1 }), want = Math.max(1, f.p.n - f.res.plates); let got = 0;
      if (q && q.d.s !== 'held') { got = Math.min(2, want); if (foreign(q)) strikeObj(s, q, null, { dmg: 60, el: 'stone' }); else kill(s, q, q.k === 'e_rubble' ? 'used' : 'broken'); }
      got += pay(f, want - got); f.res.plates = Math.min(3, f.res.plates + got); f.res.plateT = 540; emit(s, 'e_wrap', { i: f.i, x: f.x, y: f.y - 56, n: got });
    },
    anim: [[0, 'stand'], [6, 'wrapIn', 'out'], [10, 'wrapSet', 'snap'], [16, 'wrapSet'], [22, 'stand']], ai: { role: 'setup', range: [120, 600] },
  },
  {
    id: 'e_shrug', name: 'Shrug', cat: 'strike', startup: 7, active: 4, recovery: 22, onHit: 24, onBlock: 32,
    desc: 'Burst your plates outward. More plates, more damage. All round clears both sides, Front throws a cone of shards farther. Bait it out: afterwards the plates are gone.',
    params: [{ id: 'k', type: 'toggle', name: 'Way', opts: ['All round', 'Front'], def: 0 }], can: (s, f) => (f.res.plates > 0 ? true : 'Needs Stone Sleeves'),
    start(s, f) { f.res.shrug = f.res.plates; },
    tick(s, f, o, t) { if (t !== 7) return; const n = f.res.shrug; f.res.plates = 0; emit(s, 'e_shrug', { i: f.i, x: f.x, y: f.y - 56, n, front: f.p.k }); if (f.p.k) sprayShards(s, f.i, f.x + f.face * 26, f.y - 60, f.face, 6, 40, n * 2 + 1, {}, 14); },
    hits: (s, f, o) => { const n = f.res.shrug || 1; return f.p.k ? [{ at: [7, 9], box: [32, -56, 50, 60], dmg: 30 + 8 * n, stun: 26, kb: [8, -3], launch: 1, el: 'stone' }] : [{ at: [7, 10], box: [0, -50, 176, 104], dmg: 46 + 18 * n, stun: 30, kb: [12, -5], launch: 1, wall: 1, el: 'stone', dir: sign(o.x - f.x) * f.face, block: 16, push: 9 }]; },
    anim: [[0, 'wrapSet'], [5, 'hunch', 'out'], [7, 'shrugOut', 'snap'], [14, 'shrugOut'], [33, 'stand']], ai: { role: 'reversal', range: [0, 86] },
  },

  // ── getting around
  {
    id: 'e_vault', name: 'Vault', cat: 'move', startup: 11, active: 0, recovery: 6, phase: 1, grav: 0, slide: 1,
    desc: 'Run up the nearest rock or wall. Perch on top of it, or kick off it knee first in the direction you aim. They can knock the perch out from under you.',
    params: [{ id: 'k', type: 'toggle', name: 'Then', opts: ['Perch', 'Leap'], def: 0 }, ...LEAP], can: (s, f) => (perchFor(s, f) ? true : 'No rock near enough to climb'),
    start(s, f) { const q = perchFor(s, f); f.res.tx = q ? q.id : 0; f.res.x0 = f.x; f.res.y0 = f.y; },
    tick(s, f, o, t) {
      const q = s.o.find((r) => r.id === f.res.tx && !r.dead && isSolid(r)); f.vx = 0; f.vy = 0;
      if (!q) { f.res.tx = 0; f.iasa = Math.min(f.iasa, Math.max(t + 1, 14)); if (f.y < 0) { f.ground = 0; f.vy = 6; } return; }
      const u = Math.min(1, t / 11), top = q.y - q.h / 2; f.x = f.res.x0 + (q.x - f.res.x0) * Math.min(1, u * 1.35); f.y = f.res.y0 + (top - 2 - f.res.y0) * Math.max(0, (u - 0.3) / 0.7); if (f.y < 0) { f.ground = 0; f.on = 0; }
      if (t >= 11) { f.x = q.x; f.y = top - 0.5; const { a, ar } = f.p; if (f.p.k) force(s, f, 'e_spring', { a, ar }); else force(s, f, 'e_perch', {}); }
    },
    anim: [[0, 'crouch'], [3, 'dash'], [6, 'runUp'], [11, 'runTop']], ai: { role: 'move', range: [0, 400] },
  },
  { id: 'e_perch', name: 'Perch', cat: 'move', hidden: 1, air: 'b', startup: 0, active: 0, recovery: 5, desc: 'Settle on top of the rock.', anim: [[0, 'runTop'], [3, 'perch', 'out'], [5, 'stand']], ai: { role: 'move' } },
  {
    id: 'e_spring', name: 'Flying Knee', cat: 'strike', hidden: 1, air: 'b', startup: 2, active: 13, recovery: 10, onHit: 14, onBlock: 22, desc: 'Leap off the rock, knee first.', params: LEAP,
    start(s, f) { const [x, y] = aim(f, f.p.a), v = 7 + f.p.ar * 0.08; f.vx = x * v; f.vy = Math.min(-1, y * v); f.ground = 0; f.on = 0; emit(s, 'jump', { i: f.i, x: f.x, y: f.y }); },
    hits: [{ at: [2, 14], box: [16, -46, 48, 56], dmg: 66, stun: 26, kb: [7, -5], launch: 1, wall: 1, el: 'body' }], onLand(s, f) { f.iasa = Math.min(f.iasa, f.t + 6); },
    anim: [[0, 'runTop'], [2, 'kneeFly', 'snap'], [15, 'kneeFly'], [24, 'fall']], ai: { role: 'heavy' },
  },
  {
    id: 'e_road', name: 'Under Road', cat: 'move', startup: 10, active: 0, recovery: 15, phase: 1, slide: 1, nolate: 1,
    desc: 'Sink into the floor, travel under everything, and come up where you chose. Nothing hits you below, but a hump of earth shows the way. Burst comes up fist first. Wet floor throws you out early.',
    params: [{ id: 'd', type: 'slider', name: 'Distance', min: -260, max: 320, def: toFoe(80, 320, 60), unit: 'px', spot: 1 }, { id: 'x', type: 'choice', name: 'Come up', opts: ['Quietly', 'Burst', 'Late burst'], def: 0 }],
    can: (s, f) => { const F = floorAt(s, f.x); return f.on ? 'Needs open ground' : F === FL.ICE || F === FL.GLASS ? 'The floor is sealed' : F === FL.WET || F === FL.MUD ? 'The floor is too wet' : true; },
    len: (s, f) => roadPlan(s, f).out + 4 + (f.p.x ? 22 : 11), intr: (f) => f.iasa, start(s, f) { const p = roadPlan(s, f); f.res.out = p.out; f.res.rv = p.v; f.res.ej = 0; },
    tick(s, f, o, t) {
      const R = f.res; if (t === 10) { R.under = 1; emit(s, 'e_dive', { i: f.i, x: f.x }); spawn(s, 'e_mound', { own: f.i, x: f.x, y: -7 }); }
      if (!R.under) return; f.vx = 0; f.inv = 2; if (t >= R.out) { surface(s, f, 0); return; }
      const F = floorAt(s, f.x); if (F === FL.WET || F === FL.MUD) { surface(s, f, 1); return; }
      const left = Math.abs(f.p.d) - (t - 10) * R.rv, dir = sign(f.p.d) * f.face; if (left > 0) f.x = clamp(f.x + dir * Math.min(R.rv, left), -C.HALF + HW, C.HALF - HW); if (t % 3 === 0) emit(s, 'e_dig', { x: f.x, dir });
    },
    hits: (s, f, o) => (f.p.x && !f.res.ej && !f.res.under && f.t >= f.res.out ? [{ at: [f.res.out, f.res.out + 3], box: [0, -62, 62, 124], dmg: 74, stun: 36, kb: [2, -11.5], launch: 1, el: 'stone', dir: sign(o.x - f.x) * f.face, block: 13 }] : []),
    end(s, f) { f.res.under = 0; },
    anim: (f) => (f.p.x ? [[0, 'crouch'], [7, 'digDeep', 'out'], [10, 'under', 'in'], [f.res.out - 1, 'under'], [f.res.out, 'surge', 'cut'], [f.res.out + 8, 'surge'], [f.res.out + 26, 'stand']] : [[0, 'crouch'], [7, 'digDeep', 'out'], [10, 'under', 'in'], [f.res.out - 1, 'under'], [f.res.out + 3, 'climbOut', 'out'], [f.res.out + 15, 'stand']]), ai: { role: 'move', range: [90, 420] },
  },
  {
    id: 'e_soft', name: 'Soft Floor', cat: 'element', startup: 12, active: 1, recovery: 12,
    desc: 'Grind a stretch of floor into sand. Dashes on it are slower for everyone but Dolmen, sliding stops short, standing rock sinks and he digs faster through it. Heat turns it to slick glass, water to mud.',
    params: [{ id: 'x', type: 'slider', name: 'Centre', min: -60, max: 330, def: toFoe(-60, 330), unit: 'px', spot: 1 }, { id: 'w', type: 'slider', name: 'Width', min: 60, max: 260, def: 180, unit: 'px' }],
    tick(s, f, o, t) { if (t !== 12) return; const x = clamp(f.x + f.face * f.p.x, -C.HALF, C.HALF); paint(s, x, f.p.w, FL.SAND); emit(s, 'e_sand', { x, w: f.p.w }); if (o.ground && !o.on && Math.abs(o.x - x) < f.p.w / 2 + 10 && !(o.inv > 0)) status(s, o, 'slow', 50); },
    anim: [[0, 'stand'], [7, 'pressUp', 'out'], [12, 'pressDown', 'snap'], [18, 'churn'], [25, 'stand']], ai: { role: 'setup', range: [90, 400] },
  },

  // ── hands on
  {
    id: 'e_anvil', name: 'Anvil Grip', cat: 'strike', startup: 8, active: 3, recovery: 24, onHit: 34,
    desc: 'Grab them and drive them knee-deep into the floor, in front or behind you. Their feet stay stuck for a moment: no steps, no jumps. Goes through guard. Loses to strikes, jumps and backing away.',
    params: [{ id: 'k', type: 'toggle', name: 'Plant them', opts: ['In front', 'Behind'], def: 0 }],
    hits: [{ at: [8, 10], box: [28, -52, 46, 50], h: 'grab', dmg: 0, stun: 60, kb: [0, 0], stop: 6, onHit(s, a, v) { v.st = 'held'; v.t = 0; v.vx = v.vy = 0; a.t = 11; a.pend = 'plant'; a.vx = 0; } }],
    tick(s, f, v, t) {
      if (f.pend !== 'plant') return; const back = f.p.k ? -1 : 1;
      if (t < 21) { const u = (t - 11) / 10; v.st = 'held'; v.t = 0; v.vx = v.vy = 0; v.x = f.x + f.face * 36 * (back > 0 ? 1 : 1 - 2 * u); v.y = f.y - sind(u * 180) * 46; return; }
      f.pend = null; v.st = 'idle'; v.y = f.y; v.x = f.x + f.face * 36 * back; v.ground = 1; v.on = f.on; if (back < 0) f.face = -f.face;
      strike(s, v, { dmg: 96, stun: 22, kb: [0.5, 0], el: 'stone', status: { root: 84 }, stop: 13 }, { i: f.i, x: f.x, dir: f.face, key: 'e_anvil', o: 1 }); emit(s, 'e_plant', { x: v.x, y: v.y });
    },
    anim: (f) => (f.pend === 'plant' || f.hitOk ? [[0, 'grabReach'], [11, 'grabHold'], [16, f.p.k ? 'anvilBack' : 'anvilUp', 'out'], [21, 'anvilDown', 'snap'], [28, 'anvilDown'], [35, 'stand']] : [[0, 'stand'], [5, 'gripCoil', 'out'], [8, 'grabReach', 'snap'], [14, 'grabReach'], [35, 'stand']]), ai: { role: 'grab', range: [0, 56] },
  },

  // ── signature defence
  {
    id: 'e_still', name: 'Still Ground', cat: 'guard', startup: 4, active: 40, recovery: 14, intr: 50, rootOk: 1, nofeint: 1,
    desc: 'Root yourself, choose an answer and wait. The first grounded opponent to step inside your circle, land in it, or strike you from it gets the answer at once, and their hit barely hurts. Beaten by air attacks, throws and patience.',
    params: [{ id: 'k', type: 'choice', name: 'Answer', opts: ['Palm', 'Riser', 'Boulder'], def: 0 }, { id: 'r', type: 'slider', name: 'Circle', min: 60, max: 240, def: 120, unit: 'px', spot: 1 }],
    can: (s, f) => (s.turn < f.res.still ? 'Needs a turn to settle' : true),
    start(s, f) { f.res.still = s.turn + 1; f.res.in = 1; emit(s, 'e_still', { i: f.i, x: f.x, y: f.y }); },
    tick(s, f, o, t) {
      if (t < 4 || t > 44) return; f.vx = 0; const inside = f.res.near; // seen at the end of the last tick, so both seats react equally fast
      if (t === 4) f.res.in = inside ? 1 : 0; else if (!inside) f.res.in = 0; else if (!f.res.in && !(o.inv > 0)) { f.res.in = 1; answer(s, f); }
    },
    counter(s, f, a, h) {
      if (!a || !a.ground || f.t < 2 || f.t > 44 || h.h === 'grab' || Math.abs(a.x - f.x) > f.p.r + 10) return '';
      const d = Math.round((h.dmg || 0) * 0.35); f.hp = Math.max(1, f.hp - d); emit(s, 'armor', { i: f.i, x: f.x + f.face * 12, y: f.y - 56, dmg: d, el: h.el }); answer(s, f); return 'counter';
    },
    anim: [[0, 'stand'], [4, 'stillSet', 'out'], [44, 'stillHold', 'lin'], [58, 'stand']], ai: { role: 'guard', range: [60, 260] },
  },
  {
    id: 'e_answer_palm', name: 'Answer: Palm', cat: 'strike', hidden: 1, startup: 4, active: 3, recovery: 18, onHit: 18, slide: 1, inv: [0, 3], desc: 'Close the distance and hit once, hard.',
    start(s, f) { const o = s.f[1 - f.i]; f.vx = f.face * clamp((Math.abs(o.x - f.x) - 48) / 3.2, 0, 34); },
    tick(s, f, o, t) {
      if (t > 4) f.vx *= 0.7; if (t !== 4) return; f.vx *= 0.15; const q = rockFor(s, f, { reach: 40 });
      if (q && (q.x - f.x) * f.face < (o.x - f.x) * f.face) { f.pend = 'rock'; shatter(s, f.i, f.face, f.y - 62, q, 0, 16); } emit(s, 'e_palm', { x: f.x + f.face * 46, y: f.y - 62, dir: f.face, rock: 1 });
    },
    hits: noRock([{ at: [4, 6], box: [42, -58, 76, 62], dmg: 98, stun: 36, kb: [13, -5], launch: 1, wall: 1, el: 'stone', stop: 14, block: 18 }]), anim: [[0, 'stillHold'], [2, 'palmCoil', 'out'], [4, 'palmHit', 'snap'], [13, 'palmHit'], [25, 'stand']], ai: { role: 'heavy' },
  },
  {
    id: 'e_answer_rise', name: 'Answer: Riser', cat: 'strike', hidden: 1, startup: 5, active: 3, recovery: 20, inv: [0, 4], desc: 'A pillar under their feet.',
    tick(s, f, o, t) { if (t === 2) emit(s, 'e_crack', { x: o.x, w: 40 }); if (t === 5) raisePillar(s, f.i, clamp(o.x + o.vx * 1.5, -C.HALF + 20, C.HALF - 20), 88, f.face); }, anim: [[0, 'stillHold'], [3, 'stompLow', 'snap'], [5, 'fistUp', 'snap'], [15, 'fistUp'], [28, 'stand']], ai: { role: 'launch' },
  },
  {
    id: 'e_answer_toss', name: 'Answer: Boulder', cat: 'strike', hidden: 1, startup: 5, active: 2, recovery: 20, inv: [0, 4], desc: 'A boulder straight at them.',
    tick(s, f, o, t) {
      if (t !== 5) return; const q = holding(s, f) || mkBoulder(s, f.i, f.x + f.face * 40, f.y - 56, 1, {}); q.x = f.x + f.face * 40; q.y = Math.min(-q.h / 2, f.y - 56); setS(q, 'fly', { b: 1, g: 0.2, firm: 0, over: 0, src: 0 });
      const dx = o.x + o.vx * 3 - q.x, dy = o.y - 44 - q.y, l = len(dx, dy) || 1; q.vx = dx * f.face < 12 ? f.face * 13 : (dx / l) * 14; q.vy = clamp((dy / l) * 14 - 1, -10, 10); emit(s, 'e_throw', { x: q.x, y: q.y, z: 1 });
    },
    anim: [[0, 'stillHold'], [3, 'hurlCoil', 'out'], [5, 'hurlOut', 'snap'], [14, 'hurlOut'], [27, 'stand']], ai: { role: 'zone' },
  },

  // ── supers
  {
    id: 'e_landmark', name: 'Landmark', cat: 'super', startup: 14, active: 5, recovery: 25, cost: { spirit: 100 }, armor: [1, 14, 999],
    desc: 'Heave up a tilted stretch of the stage. Whoever stands there is launched, loose rock is thrown downhill, and for five seconds everything on it slides. Be in the air or off the marked stretch.',
    params: [{ id: 'x', type: 'slider', name: 'Centre', min: 90, max: 360, def: toFoe(90, 360), unit: 'px', spot: 1 }, { id: 'k', type: 'toggle', name: 'Downhill', opts: ['Away', 'Toward me'], def: 0 }],
    tick(s, f, o, t) {
      const cx = clamp(f.x + f.face * f.p.x, -C.HALF + 160, C.HALF - 160), down = f.p.k ? -f.face : f.face; if (t === 6) emit(s, 'e_crack', { x: cx, w: 320 }); if (t !== 14) return;
      for (const q of s.o) {
        if (q.dead || q.d.s === 'held' || Math.abs(q.x - cx) > 160 + q.w / 2) continue;
        if (q.k === 'e_boulder') { setS(q, 'fly', { b: 0, g: 0.34, firm: 0, src: 0, over: 0 }); q.own = f.i; q.vx = down * 9; q.vy = -8; } else if (isRock(q)) shatter(s, f.i, down, -50, q, 20, 40); else if (q.k === 'e_rubble') kill(s, q, 'used'); else if (foreign(q)) strikeObj(s, q, null, { dmg: 150, el: 'stone' });
      }
      for (let n = 1; n <= 8; n++) { spawn(s, 'e_tread', { own: f.i, x: cx + down * (180 - n * 40), y: -4, // downhill end first: a sliding body then only ever moves on to a step that has already had its tick
        h: 8, d: { s: 'rise', H: 8 * n, n, dir: down, jolt: 0, zap: 0, by: f.i } }); }
      emit(s, 'e_heave', { x: cx, w: 320, dir: down });
    },
    anim: [[0, 'stand'], [9, 'digDeep', 'out'], [14, 'tiltHeave', 'snap'], [24, 'tiltHeave'], [44, 'stand']], ai: { role: 'super', range: [60, 400] },
  },
  {
    id: 'e_rollcall', name: 'Roll Call', cat: 'super', startup: 10, active: 1, recovery: 32, cost: { spirit: 100 }, armor: [1, 10, 999],
    desc: 'Every rock on the stage, theirs included, tears loose and flies to one point in the order it was made. The more you have built, the harder it lands. Break the rocks early, or be somewhere else.',
    params: [{ id: 'x', type: 'slider', name: 'Distance', min: 0, max: 480, def: toFoe(0, 480), unit: 'px', spot: 1 }, { id: 'h', type: 'slider', name: 'Height', min: 20, max: 240, def: 50, unit: 'px' }], can: (s) => (s.o.some((q) => isRock(q) || foreign(q)) ? true : 'No rock on the stage'),
    tick(s, f, o, t) {
      if (t !== 10) return; const tx = front(s, f, f.p.x), ty = -f.p.h; let k = 0;
      for (let q of s.o.filter((r) => isRock(r) || foreign(r))) { if (q.dead) continue; q = adopt(s, q, f.i); setS(q, 'call', { wait: 2 + k * 6, tx, ty, v: 4, n: 0, firm: 1 }); q.vx = q.vy = 0; k++; }
      emit(s, 'e_rollcall', { x: tx, y: ty, n: k });
    },
    anim: [[0, 'stand'], [7, 'callWide', 'out'], [10, 'callFist', 'snap'], [28, 'callFist'], [43, 'stand']], ai: { role: 'super', range: [0, 480] },
  },
  {
    id: 'e_hills', name: 'Two Hills Meet', cat: 'super', startup: 14, active: 1, recovery: 40, cost: { spirit: 200 }, armor: [1, 14, 999],
    desc: 'Two hillsides rise at the ends of the stage and rush together, leaving one gap only you know. Everyone outside the gap is carried and crushed. Guess the gap, or jump and land on top.',
    params: [{ id: 'x', type: 'slider', name: 'Gap', min: -320, max: 420, def: 0, unit: 'px', spot: 1 }],
    tick(s, f, o, t) {
      const e = C.HALF - 34; if (t === 6) { emit(s, 'e_crack', { x: -e, w: 70 }); emit(s, 'e_crack', { x: e, w: 70 }); } if (t !== 14) return; const g = clamp(f.x + f.face * f.p.x, -C.HALF + 130, C.HALF - 130);
      for (const dir of [f.face, -f.face]) spawn(s, 'e_hill', { own: f.i, x: -dir * e, y: -8, h: 16, d: { s: 'rise', dir, tx: g - dir * 78, v: 2, n: 0, met: 0, jolt: 0, by: f.i, was: 0 } });
      emit(s, 'e_hills', { x: g });
    },
    anim: [[0, 'stand'], [9, 'spread', 'out'], [14, 'spreadLow', 'snap'], [30, 'spreadLow'], [36, 'clapShut', 'snap'], [46, 'clapShut'], [55, 'stand']], ai: { role: 'super', range: [0, 700] },
  },
].map(shielded);

defineFighter('earth', {
  name: 'Dolmen', epithet: 'The ground remembers', hp: 1050, airOpts: 1,
  blurb: 'Heavy, slow and patient. Raises rock that stays on the stage, then punches, shoves, topples or climbs it. Every plan starts one move earlier than you think.',
  init: () => ({ foot: 1, hold: 0, plates: 0, plateT: 0, shrug: 0, under: 0, out: 0, ej: 0, rv: 0, rx: 0, still: 0, near: 0, in: 0, tx: 0, x0: 0, y0: 0 }),
  upkeep(s, f, o) {
    const r = f.res, m = moveOf(f); r.near = f.m === 'e_still' && o.ground && o.st !== 'down' && o.st !== 'held' && Math.abs(o.x - f.x) <= f.p.r && Math.abs(o.y - f.y) < 80 && !(o.kind === 'earth' && o.res.under) ? 1 : 0;
    if (f.st === 'hit' && !f.ground && r.foot) { r.foot = 0; emit(s, 'e_footing', { i: f.i, x: f.x, y: f.y, n: 0 }); }
    if (m && f.t === 1 && f.ground && r.foot < 3 && !m.hidden && m.cat !== 'move' && m.cat !== 'sys' && m.id !== 'roll' && !SPEND[m.id]) { r.foot++; emit(s, 'e_footing', { i: f.i, x: f.x, y: f.y, n: r.foot }); }
    if (r.plates > 0 && --r.plateT <= 0) { r.plates = 0; emit(s, 'e_plate', { i: f.i, x: f.x, y: f.y - 60, n: 0 }); }
    if (r.under && f.m !== 'e_road') r.under = 0; r.hold = holding(s, f) ? 1 : 0;
  },
  moves,
  gauges: (s, f) => [
    { id: 'foot', label: 'Footing', kind: 'pips', v: f.res.foot, max: 3, color: '#d9a441', hint: 'Plus 1 each time you act with both feet planted. Being launched empties it. Pays for big boulders and plates; at 2 or more, heavy strikes ignore one light hit.' },
    { id: 'plates', label: 'Plates', kind: 'pips', v: f.res.plates, max: 3, color: '#8d8378', hint: 'Each plate soaks up one hit. Throws ignore them.' },
  ],
});
