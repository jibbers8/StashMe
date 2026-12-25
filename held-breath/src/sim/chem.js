// The chemistry layer. Moves never special-case each other: they emit one of five verbs over a rectangle and the
// world answers. Verbs: 'heat' 'cold' 'wet' 'force' 'charge'. Objects answer through OBJECTS[k].on[verb].
import { OBJECTS } from './registry.js';
import { overlap, clamp, sign } from './math.js';

export const CELL = 20, CELLS = 64, X0 = -640;
export const FL = { DRY: 0, WET: 1, ICE: 2, FIRE: 3, MUD: 4, SAND: 5, GLASS: 6 };
export const FLNAME = ['dry', 'wet', 'ice', 'fire', 'mud', 'sand', 'glass'];
const LIFE = [0, 900, 720, 260, 600, 900, 900];

export const cellOf = (x) => clamp(Math.floor((x - X0) / CELL), 0, CELLS - 1);
export const cellX = (c) => X0 + c * CELL + CELL / 2;
export const floorAt = (s, x) => s.fl[cellOf(x)];
/** paint cells whose centres lie in [x-w/2, x+w/2]; returns how many changed */
export function paint(s, x, w, type, life) {
  let n = 0; const a = cellOf(x - w / 2 + 1.01), b = cellOf(x + w / 2 - 1.01);
  for (let c = a; c <= b; c++) { if (s.fl[c] !== type) n++; s.fl[c] = type; s.ft[c] = type ? life ?? LIFE[type] : 0; }
  return n;
}
/** contiguous run of one floor type through x: [first cell, last cell] or null */
export function runOf(s, x, type) {
  const c = cellOf(x); if (s.fl[c] !== type) return null;
  let a = c, b = c; while (a > 0 && s.fl[a - 1] === type) a--; while (b < CELLS - 1 && s.fl[b + 1] === type) b++;
  return [a, b];
}
export const countFloor = (s, type, x0 = -1e9, x1 = 1e9) => { let n = 0; for (let c = 0; c < CELLS; c++) if (s.fl[c] === type && cellX(c) >= x0 && cellX(c) <= x1) n++; return n; };
const say = (s, type, d) => s.ev.push(Object.assign({ e: type }, d));

/**
 * Emit a verb over a rectangle (centre + size). pow is roughly 1 (weak) .. 3 (strong). opt: {i: owner, dx, dy: push
 * direction for force, skip: object id to ignore, floor: false to leave the floor alone, fighters: false to skip them}
 */
export function verb(s, name, x, y, w, h, pow = 1, opt = {}) {
  if (opt.floor !== false && y + h / 2 >= -14) floorVerb(s, name, x, w, pow, opt);
  for (const o of s.o) {
    if (o.dead || o.id === opt.skip) continue; const on = OBJECTS[o.k].on;
    if (!on || !on[name] || !overlap(x, y, w, h, o.x, o.y, o.w, o.h)) continue;
    const c = 'v' + name + (opt.i ?? 9); if (o.cd[c] > s.tick) continue; o.cd[c] = s.tick + 8;
    on[name](s, o, pow, opt);
  }
  if (opt.fighters !== false) for (const f of s.f) {
    if (!overlap(x, y, w, h, f.x, f.y - 46, 34, 92)) continue;
    if (name === 'wet') { if (f.fx.burn) { f.fx.burn = 0; say(s, 'steam', { x: f.x, y: f.y - 50 }); } if (f.fx.wet < 240) f.fx.wet = 240; }
    if (name === 'heat') { f.fx.chill = 0; f.fx.wet = Math.max(0, f.fx.wet - 90 * pow); if (f.fx.frozen) f.fx.frozen = 0; if (f.fx.root) f.fx.root = 0; }
  }
}
function floorVerb(s, name, x, w, pow, opt) {
  const a = cellOf(x - w / 2 + 1.01), b = cellOf(x + w / 2 - 1.01); let steam = 0, ice = 0;
  for (let c = a; c <= b; c++) {
    const t = s.fl[c]; let n = t;
    if (name === 'heat') n = t === FL.WET ? (steam++, FL.DRY) : t === FL.ICE ? FL.WET : t === FL.MUD ? FL.DRY : t === FL.SAND && pow >= 2 ? FL.GLASS : t;
    else if (name === 'cold') n = t === FL.WET || t === FL.MUD ? (ice++, FL.ICE) : t === FL.FIRE ? FL.DRY : t;
    else if (name === 'wet') n = t === FL.FIRE ? (steam++, FL.DRY) : t === FL.SAND ? FL.MUD : t === FL.ICE ? FL.ICE : FL.WET;
    if (n !== t) { s.fl[c] = n; s.ft[c] = LIFE[n]; }
  }
  if (steam >= 2) s.want.push(['steam', cellX((a + b) >> 1), Math.min(6, steam)]);
  if (ice) say(s, 'freeze', { x: cellX((a + b) >> 1), w: (b - a + 1) * CELL });
  if (name === 'force' && opt.dx) { // wind leans burning cells: fire runs downwind and dies upwind
    const d = sign(opt.dx), src = s.fl.slice();
    for (let c = a; c <= b; c++) if (src[c] === FL.FIRE) {
      const t = c + d; if (t >= 0 && t < CELLS && (src[t] === FL.DRY || src[t] === FL.SAND)) { s.fl[t] = FL.FIRE; s.ft[t] = Math.max(80, s.ft[c]); }
      if (src[c - d] !== FL.FIRE) { s.fl[c] = FL.DRY; s.ft[c] = 0; }
    }
  }
  if (name === 'charge') conduct(s, (a + b) / 2, a, b, pow, opt);
}
/** lightning reaching the floor runs along every connected wet cell and strikes whoever stands on it, owner included */
function conduct(s, mid, a, b, pow, opt) {
  for (let c = a; c <= b; c++) {
    const r = runOf(s, cellX(c), FL.WET); if (!r) continue;
    s.want.push(['shock', cellX(r[0]) - CELL / 2, cellX(r[1]) + CELL / 2, pow, opt.i ?? -1]);
    say(s, 'conduct', { x0: cellX(r[0]), x1: cellX(r[1]) }); return;
  }
}
/** floor upkeep, once per tick: timers, and fire crawling is left to verbs so it stays predictable */
export function tickFloor(s) {
  for (let c = 0; c < CELLS; c++) if (s.ft[c] > 0 && --s.ft[c] === 0) s.fl[c] = FL.DRY;
}
/** ground friction multiplier for a standing fighter */
export const friction = (type) => (type === FL.ICE || type === FL.GLASS ? 0.975 : type === FL.MUD ? 0.6 : type === FL.SAND ? 0.7 : 0.82);
export const traction = (type) => (type === FL.MUD ? 0.55 : type === FL.SAND ? 0.7 : 1);
