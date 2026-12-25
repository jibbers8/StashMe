// The renderer: owns the low-resolution buffer, the camera, the stage, both figures, the objects and the effects, and puts one
// finished pixel frame on the canvas. It only ever reads the simulation state.
//   step(state)                      once per simulated tick (events, cloth, particles). Also right after commit(), if you can
//   draw(state, prev, alpha, opts)   any time. opts: { ghosts, path, mark, shake 0..1, focus, t, hideFighters, held, now }
//   setInsets({ top, right, bottom, left })   CSS px covered by interface: the fight is framed in what is left
//   setQuality(0..2), setComfort({ flashes, motion }), timeScale (slows after a knockout: multiply your clock with it)
import { Raster, Scratch, newSprite, form, tidy, outline, present } from './pixel.js';
import { I, idx, step as tone, remap, INKI, R as RAMPS } from './palette.js';
import { hash, clamp01, TAU } from './draw.js';
import { lookOf, poseFor, crossfade, copyPose, newPose, newJoints, solve, animAt, createCloth, stillCloth } from './rig.js';
import { paintFigure, MAP, ghostMap } from './figure.js';
import { createFx, NOFX, star, tongue, zap } from './fx.js';
import { createCamera, HALF } from './camera.js';
import { createStage } from './stage.js';
import { drawFloor, drawFlames, shadow } from './floor.js';
import { looksReady } from './looks.js';
import { wear } from './coats.js';
import { createMatch, moveDef, defaults, OBJECTS, FIGHTERS, commit, step as simStep } from '../sim/index.js';

const { bone, stone, fire, frost, sea, volt, char, clay } = I, HARD = { stone: 1, rock: 1, ice: 1, wood: 1, mud: 1, glass: 1, metal: 1, sand: 1 };
const fnOr = (v, o) => { try { return typeof v === 'function' ? v(o) : v; } catch { return undefined; } }, matOf = (o) => fnOr((OBJECTS[o.k] || {}).mat, o);
const isHard = (o) => { const D = OBJECTS[o.k] || {}; return !!(fnOr(D.solid, o) || HARD[matOf(o)]); };
const lerp = (a, b, t) => a + (b - a) * t;
/** the drawn clock: poses hold for three ticks, except around contact where every tick is its own drawing */
function heldTick(f, m) { const t = Math.floor(f.t), c = m ? m.startup : 0; if (!m) return f.st === 'hit' || f.st === 'block' ? (t < 4 ? t : 4 + Math.floor((t - 4) / 3) * 3) : Math.floor(t / 2) * 2; if (t >= c - 1 && t <= c + 3) return t; return t < c ? Math.min(c - 1, Math.floor(t / 3) * 3) : c + 3 + Math.floor((t - c - 3) / 3) * 3; }
const EL = { fire, water: sea, ice: frost, stone: clay, bolt: [I.night[0], I.night[1], I.night[2], volt[0], I.night[3], volt[1]], air: I.wind, body: I.dusk };
const elRamp = (el) => EL[el] || I.dusk, hexOf = { fire: RAMPS.fire, water: RAMPS.sea, ice: RAMPS.frost, stone: RAMPS.clay, bolt: ['#5b7cff', '#5b7cff', '#5b7cff', '#cfe3ff', '#cfe3ff'], air: RAMPS.wind };
/** two quiet tones behind an impact, so that only the two bodies and the burst are read */
const impactMap = (el, flip) => { const q = elRamp(el), n = q.length, a = q[flip ? Math.max(0, n - 3) : Math.min(1, n - 1)], b = q[flip ? Math.max(0, n - 2) : Math.min(2, n - 1)]; // never pure white: a full-screen jump to white is hard on the eyes
  return remap((k, l) => (l < 0.5 ? a : b)); };

export function createRenderer(canvas) {
  const g = canvas ? canvas.getContext('2d', { alpha: false }) : null, main = new Raster(640, 360), scratch = new Scratch(), cam = createCamera(), stage = createStage(), sprites = new Map(), fx = createFx(), shown = {}, reach = {};
  let N = 2, quality = 2, flashes = true, motion = true, T = 0, last = 0, lastStep = -1e9, ambient = 0, seenEv = null, impact = null, dim = 0, dimEl = 'body', koT = -1, lines = null, warned = {}, ms = 0, warmed = 0, lastArgs = null;
  const mk = () => ({ v: newPose(), from: newPose(), J: newJoints(), JT: newJoints(), s: newSprite(), key: '', act: '', age: 0, mem: { hurt: 0, low: 0 }, cloth: createCloth(), x: 0, y: 0, trail: [], smear: null, flash: 0 });
  const V = [mk(), mk()], G = [mk(), mk(), mk(), mk()], tmp = newPose();
  let wanted = 0; cam.ready = (K) => { if (stage.has(K)) return true; wanted = K; return false; };
  const oops = (where, err) => { if (!warned[where]) { warned[where] = 1; console.warn('render', where, err); } };

  // ───────── figures ─────────
  /** put view `q` in the pose of fighter f at (x, y) and rebuild its sprite if the drawing changed */
  function figure(q, f, foe, x, y, K, clock, ghost) {
    const look = lookOf(f.kind), m = f.st === 'move' ? moveDef(f, f.m) : null, act = f.st + (f.m || '') + (f.kd || ''), restart = act !== q.act || f.t < q.t; if (restart) { if (q.act && !ghost) { copyPose(q.from, q.v); q.age = 0; } else q.age = 9; q.act = act; } q.t = f.t;
    const t = heldTick(f, m), young = !ghost && q.age < 2 && f.st !== 'hit' && t < 3 && (!m || m.startup > 4), calm = f.st === 'idle' && f.ground, beat = Math.floor(clock / (calm ? 9 : 3)), air = f.ground ? 0 : 1 + Math.round(f.vy / 3);
    const key = `${f.kind}${f.look || ''}:${K}|${f.face}|${act}|${t}|${young}|${air}|${ghost ? 0 : beat}|${f.hp > 0}|${f.fx.frozen > 0}`; q.look = look; if (key === q.key) return q; q.key = key;
    poseFor(f, look, t, calm || f.st === 'held' ? beat * 9 : clock, ghost ? null : q.mem, q.v, foe); if (young) crossfade(q.v, q.from, 0.5); solve(q.v, look, x, y, f.face, q.J, q.mem.squash > 0 ? 0.55 : 0);
    const L = ghost ? stillCloth(clock, f.vx, f.vy, f.face, y > -40 ? 0 : 1e9) : q.cloth.L; try { paintFigure(q.s, q.J, look, { x, y, K, f, t: clock, L }); if (f.look) wear(q.s, f.kind, f.look); } catch (err) { oops('figure ' + f.kind, err); }
    q.px = x; q.py = y; q.smear = null; if (m && !ghost && t >= m.startup - 1 && t <= m.startup + 1 && (m.cat === 'strike' || m.cat === 'super')) q.smear = smearOf(q, f, look, x, y, t); return q;
  }
  /** the path of the fastest limb over the last three ticks, if it is fast enough to blur */
  function smearOf(q, f, look, x, y, t) { const P = { haA: [], haB: [], ftA: [], ftB: [] }; for (let i = 5; i >= 0; i--) { animAt(look, f, Math.max(0, t - i * 0.6), tmp); solve(tmp, look, x, y, f.face, q.JT); for (const k in P) P[k].push([q.JT[k].x - x, q.JT[k].y - y]); } let best = null, bl = 30; for (const k in P) { const a = P[k]; let l = 0; for (let i = 1; i < a.length; i++) l += Math.sqrt((a[i][0] - a[i - 1][0]) ** 2 + (a[i][1] - a[i - 1][1]) ** 2); if (l > bl) { bl = l; best = { p: a, w: q.J.w.limb * (k[0] === 'f' ? 1.7 : 1.35) }; } } if (best) best.c = idx(look.palette.glow); return best; }
  function blade(b, x, y, face) { const A = [], B = [], n = b.p.length, K = cam.K; for (let i = 0; i < n; i++) { const p = b.p[i], a = b.p[Math.max(0, i - 1)], e = b.p[Math.min(n - 1, i + 1)], dx = e[0] - a[0], dy = e[1] - a[1], l = Math.sqrt(dx * dx + dy * dy) || 1, w = (i / (n - 1)) * b.w * 0.55 * K + 0.3, X = x + p[0] * K, Y = y + p[1] * K; A.push([X - (dy / l) * w, Y + (dx / l) * w]); B.unshift([X + (dy / l) * w, Y - (dx / l) * w]); } main.poly(A.concat(B), tone(b.c, -1)); main.poly(A.map((p, i) => [lerp(p[0], B[n - 1 - i][0], 0.3), lerp(p[1], B[n - 1 - i][1], 0.3)]).concat(B.map((p, i) => [lerp(p[0], A[n - 1 - i][0], 0.3), lerp(p[1], A[n - 1 - i][1], 0.3)])), b.c); void face; }

  /** what a look draws around its fighter: held lightning, a water whip, wind at the heels. (x, y): where the feet are drawn */
  function aura(r, q, f, x, y, K, clock, map) {
    const look = q.look; if (!look.aura || f.fx.frozen > 0 || f.hp <= 0) return; const move = f.st === 'move', kind = 'aura' + f.kind + (move ? f.m : ''), t = move ? f.t : clock, A = q.aura || (q.aura = { s: newSprite(), key: '' }), key = `${K}|${kind}|${f.st}|${move ? t >> 1 : Math.floor(t) >> 2}|${f.face}`, S1 = A.s;
    if (A.key !== key) {
      A.key = key; const h = q.J.hip, W = r.w + 160, H = r.h + 160, hx = Math.round((h.x - q.px) * K), hy = Math.round((h.y - q.py) * K), sx = Math.max(0, Math.min(r.w, x)) + 80, sy = Math.max(0, Math.min(r.h, y)) + 80, ox = sx - q.px * K, oy = sy - q.py * K; scratch.resize(W, H);
      for (let n = 0; n < 5; n++) {
        const m = (reach[kind] || 84) * K, X = sx + hx, Y = sy + hy, g = scratch.begin(X - m, Y - m, X + m, Y + m, K, ox, oy); if (!g) return; g.save(); try { look.aura(g, q.J, f, t); } catch (err) { oops(kind, err); g.restore(); S1.w = 0; return; } g.restore();
        scratch.grab(S1); if (!S1.touch || (reach[kind] || 84) > 900) break; reach[kind] = (reach[kind] || 84) * 1.7;
      }
      S1.ox -= sx; S1.oy -= sy; if (S1.w) { tidy(S1); if (look.id === 'water') outline(S1, sea[0]); }
    }
    if (!S1.w) return; if (map) ghostBlit(r, S1, x + S1.ox, y + S1.oy, map, 6); else r.blit(S1, x + S1.ox, y + S1.oy);
  }

  // ───────── objects ─────────
  /** draw one object through its look module on the scratch canvas and set it on raster r */
  function object(r, c, o, t, s, map, k) {
    const own = lookOf((s.f[o.own] || {}).kind), kind = o.k, lk = own.objects && own.objects[kind] ? own : lookOf({ e: 'earth', w: 'water', f: 'fire', a: 'air' }[kind[0]] || 'air'), draw = lk.objects && lk.objects[kind], K = c.K, x = o.x * K + c.ox, y = o.y * K + c.oy, hard = isHard(o);
    if (kind === 'steam' && !draw) { steam(r, c, o, t, map, k); return; } if (!draw) { stand(r, c, o, t, map, k); return; }
    // drawn again every second tick (standing rock every fourth), moved by whole pixels in between
    const tick = Math.floor(t), still = hard && o.t > 24 && Math.abs(o.vx) + Math.abs(o.vy) < 0.4, id = r === main ? (map ? 'g' : 'o') + o.id : '', key = `${K}|${kind}|${o.t < 3 ? tick : tick >> (still ? 2 : 1)}|${Math.round(o.w)}|${Math.round(o.h)}|${o.hp > 0 ? o.hp >> 4 : 0}|${o.vx > 0 ? 1 : o.vx < 0 ? -1 : 0}`; let e = id ? sprites.get(id) : null; if (!e) { e = { s: newSprite(), key: '' }; if (id) { if (sprites.size > 48) sprites.clear(); sprites.set(id, e); } }
    const S1 = e.s; if (e.key !== key) {
      e.key = key; scratch.resize(r.w + 160, r.h + 160); const sx = Math.max(0, Math.min(r.w, Math.round(x))) + 80 - Math.round(x), sy = Math.max(0, Math.min(r.h, Math.round(y))) + 80 - Math.round(y); // things half outside the view are drawn whole, so that they can slide in
      for (let n = 0; n < 4; n++) {
        const m = (reach[kind] || 26) * K, hw = (o.w / 2) * K + m, hh = (o.h / 2) * K + m, q = scratch.begin(x + sx - hw, y + sy - hh, x + sx + hw, y + sy + hh, K, c.ox + sx, c.oy + sy); if (!q) return; q.save(); try { draw(q, o, t, s); } catch (err) { oops('object ' + kind, err); q.restore(); e.key = ''; stand(r, c, o, t, map, k); return; } q.restore();
        scratch.grab(S1); if (!S1.touch || (reach[kind] || 26) > 900) break; reach[kind] = (reach[kind] || 26) * 2;
      }
      S1.ox -= Math.round(x) + sx; S1.oy -= Math.round(y) + sy; if (S1.w) { const mode = (lk.layers && lk.layers[kind]) || (hard ? 'solid' : 'flat'); if (mode !== 'flat') form(S1); tidy(S1); if (mode === 'solid') outline(S1); else if (matOf(o) === 'water') outline(S1, sea[0]); }
    }
    if (!S1.w) return; const X = Math.round(x) + S1.ox, Y = Math.round(y) + S1.oy; if (map) ghostBlit(r, S1, X, Y, map, k); else r.blit(S1, X, Y);
  }
  /** steam belongs to nobody: a bank of puffs that hides what stands in it, breaks up from the edges and thins out at the end */
  function steam(r, c, o, t, map, k) {
    const left = o.life !== undefined && o.t !== undefined ? clamp01((o.life - o.t) / 50) : 1, grow = Math.min(1, 0.45 + (o.t || 0) / 26), n = Math.floor(t / 6), X = o.x * c.K + c.ox, Y = (o.y + o.h / 2) * c.K + c.oy, W = o.w * c.K * 0.5, H = o.h * c.K, K = map ? 6 : Math.max(2, Math.round(16 * Math.min(1, left * 1.3))), P = [];
    for (let i = 0; i < 11; i++) { const u = (i + 0.5) / 11 * 2 - 1, q = hash(o.id * 7 + i), up = (0.16 + q * 0.62) * (1 - u * u * 0.55), R1 = (0.15 + hash(i * 3 + o.id) * 0.12) * H * grow * (0.7 + left * 0.3); P.push([X + u * W * 0.9 * grow + Math.sin(n * 0.32 + i * 1.9) * 2, Y - up * H * grow - Math.cos(n * 0.25 + i) * 1.5, R1]); }
    const at = (dx, dy, q, col, kk) => { for (const [x, y, R1] of P) r.oval(x + dx * R1, y + dy * R1, R1 * q, R1 * q * 0.86, map ? map[col] : col, kk); };
    at(0, 0, 1.22, bone[4], Math.min(5, K)); at(0, 0.06, 1, I.sky[2], K); at(-0.05, -0.1, 0.88, I.sky[3], K); at(-0.18, -0.26, 0.66, bone[5], Math.min(8, K)); at(-0.22, -0.32, 0.46, bone[5], K)
  }
  /** a plain stand-in for objects nobody has drawn yet */
  function stand(r, c, o, t, map, k) { const w = Math.max(3, Math.round(o.w * c.K)), h = Math.max(3, Math.round(o.h * c.K)), x = Math.round(o.x * c.K + c.ox - w / 2), y = Math.round(o.y * c.K + c.oy - h / 2), m = matOf(o); if (m === 'none' || !m) return; if (map) { r.screen(x, y, w, h, map[stone[4]], k); return; } if (HARD[m]) { const q = m === 'ice' ? [frost[0], frost[0], frost[1], frost[1], frost[2], bone[5]] : stone; r.rect(x - 1, y - 1, w + 2, h + 2, INKI); const n = Math.max(1, Math.round(w / 11)); for (let i = 0; i < n; i++) { const a = x + Math.round((i * w) / n), b = x + Math.round(((i + 1) * w) / n), d = Math.round(hash(o.id + i) * Math.min(7, h * 0.2)); r.rect(a, y, b - a, d, INKI); r.rect(a, y + d, b - a, h - d, q[3]); r.rect(a, y + d, b - a, 2, q[5]); r.rect(a, y + d + 2, 1, h - d - 2, q[4]); r.rect(b - 2, y + d + 2, 2, h - d - 2, q[1]); r.rect(a + 2, y + d + Math.round(h * 0.4), b - a - 4, 1, q[2]); } } else if (m === 'fire') { const n = Math.max(1, Math.round(w / 9)); for (let i = 0; i < n; i++) tongue(r, x + ((i + 0.5) * w) / n, y + h, 11, h * (0.8 + hash(i) * 0.4), Math.floor(t / 3) + i, o.id + i); } else { const q = m === 'water' ? sea : I.wind; r.oval(x + w / 2, y + h / 2, w / 2, h / 2, q[3]); r.oval(x + w / 2 - 1, y + h / 2 - 2, w * 0.36, h * 0.3, q[4]); } }
  const inFront = (o, lk) => { const p = lk && lk.front && lk.front[o.k]; return p !== undefined ? !!p : !isHard(o); };
  function each(s, prev, a, fn) { for (const o of s.o) { if (o.dead) continue; const p = prev && prev !== s ? prev.o.find((q) => q.id === o.id) : null, x = o.x, y = o.y; if (p && Math.abs(p.x - x) < 90 && Math.abs(p.y - y) < 90) { o.x = lerp(p.x, x, a); o.y = lerp(p.y, y, a); } try { fn(o); } finally { o.x = x; o.y = y; } } }

  // ───────── one simulated tick ─────────
  function step(s) {
    if (!s) return; lastStep = clockNow(); if (s.stage !== stage.index) stage.set(s.stage); const slow = s.stop > 0, rate = slow ? 0.25 : 1; T++;
    if (s.ev !== seenEv || s.ev.length !== seenEv.n) { seenEv = s.ev; seenEv && Object.defineProperty(seenEv, 'n', { value: seenEv.length, configurable: true, enumerable: false, writable: true }); for (const e of s.ev) event(e, s); }
    for (const i of [0, 1]) {
      const f = s.f[i], q = V[i], look = lookOf(f.kind), m = f.st === 'move' ? moveDef(f, f.m) : null; q.age += 1; if (q.flash > 0) q.flash--; if (q.mem.squash > 0) q.mem.squash--;
      if (m && (f.m !== q.mv || f.t < q.mt)) { if (m.cat === 'super' && q.told !== s.turn + f.m) superStart(f, look); } q.mv = m ? f.m : null; q.mt = f.t;
      const w = stage.info.wind || 0.3; q.cloth.step(f.x - (q.sx ?? f.x), f.y - (q.sy ?? f.y), -f.vx * 0.11 + (i ? 0.1 : -0.1) * w + w * 0.16, -f.vy * 0.06, -0.5); q.sx = f.x; q.sy = f.y;
      if (m && look.during && !slow) { animAt(look, f, f.t, tmp); solve(tmp, look, f.x, f.y, f.face, q.JT); try { look.during(f, s, fx, f.t, q.JT); } catch (err) { oops('during ' + f.kind, err); } }
      if (!slow && motion && s.tick % 3 === 0 && q.s.w && ((m && (m.cat === 'move' || m.cat === 'super') && Math.abs(f.vx) + Math.abs(f.vy) > 7.5) || Math.abs(f.vx) > 13)) { const o = q.trail.length > 3 ? q.trail.shift() : newSprite(), n = q.s.w * q.s.h; if (o.d.length < n) o.d = new Uint8Array(n * 2); o.d.set(q.s.d.subarray(0, n)); o.w = q.s.w; o.h = q.s.h; o.ox = q.s.ox; o.oy = q.s.oy; o.K = q.s.K; o.x = f.x; o.y = f.y; o.t = 0; q.trail.push(o); }
      for (const o of q.trail) o.t++; while (q.trail.length && q.trail[0].t > 11) q.trail.shift();
      if (f.fx.burn > 0 && T % 5 === 0) fx.burst('ember', f.x + (hash(T) - 0.5) * 30, f.y - 30 - hash(T * 3) * 50, { n: 1 });
    }
    fx.step(rate); if (dim > 0) dim--; if (koT >= 0 && ++koT > 65) koT = -1; if (lines && --lines.n <= 0) lines = null;
    renderer.timeScale = koT < 0 ? 1 : koT < 45 ? 0.22 : 0.22 + ((koT - 45) / 20) * 0.78;
  }
  function superStart(f, look) { dim = 44; dimEl = look.id; lines = { n: 18, c: idx(look.palette.glow), x: f.x, y: f.y - 50 }; fx.shake(0.3); }
  function event(e, s) {
    const f = e.i !== undefined ? s.f[e.i] : null, q = e.i !== undefined ? V[e.i] : null, D = stage.info.dust, cols = hexOf[e.el] || RAMPS.bone;
    switch (e.e) {
      case 'super': { V[e.i].told = s.turn + e.m; superStart(f, lookOf(f.kind)); break; }
      case 'jump': fx.burst('dust', e.x, -2, { n: 5, color: D, spread: 170, speed: 1.8, size: 6 }); break;
      case 'land': if (e.v > 5) { fx.burst('dust', e.x - 12, -2, { n: 3, dir: 165, spread: 30, color: D, speed: 2.4, size: 6 }); fx.burst('dust', e.x + 12, -2, { n: 3, dir: 15, spread: 30, color: D, speed: 2.4, size: 6 }); q.mem.squash = 4; q.key = ''; } break;
      case 'down': fx.burst('dust', e.x, -3, { n: 9, color: D, spread: 175, speed: 3, size: 8 }); fx.shake(0.16); break;
      case 'hit': {
        const big = e.big || e.ctr, n = big ? 12 : 7; q.mem.hurt = f.y - e.y > 62 ? 0 : f.y - e.y < 26 ? 2 : 1; q.flash = 3; q.key = ''; fx.flash(e.x, e.y, big ? 78 : 46, cols[Math.min(cols.length - 1, 4)], big ? 9 : 7); fx.burst('spark', e.x, e.y, { n, dir: e.dir > 0 ? 0 : 180, spread: 120, speed: big ? 11 : 7, color: [cols[Math.min(cols.length - 1, 4)], '#fdf6e3', cols[Math.min(cols.length - 1, 3)]] }); fx.shake(big ? 0.5 : e.dmg > 60 ? 0.32 : 0.18); fx.kick(e.dir * (big ? 7 : 3), 0); if (big) { fx.ring(e.x, e.y, { r0: 10, r1: 92, life: 15, color: cols[Math.min(cols.length - 1, 4)], w: 5 }); if (flashes && quality > 0) impact = { t: T, el: e.el, x: e.x, y: e.y, i: e.i }; } break;
      }
      case 'block': q.mem.low = f.y - e.y < 34 ? 1 : 0; fx.burst('spark', e.x, e.y, { n: 5, dir: f.face > 0 ? 180 : 0, spread: 100, speed: 5, color: ['#cfe3ff', '#fdf6e3'] }); fx.ring(e.x, e.y, { r0: 5, r1: 30, life: 9, color: '#cfe3ff', w: 3 }); fx.shake(0.1); break;
      case 'perfect': fx.flash(e.x ?? f.x, e.y ?? f.y - 56, 62, '#ffea8c', 9); fx.ring(e.x ?? f.x, e.y ?? f.y - 56, { r0: 8, r1: 74, life: 18, color: '#ffea8c', w: 4 }); fx.shake(0.2); break;
      case 'armor': fx.burst('chips', e.x, e.y, { n: 5, speed: 4 }); fx.flash(e.x, e.y, 34, '#efbd5b', 6); break;
      case 'crush': fx.flash(e.x, e.y, 90, '#ff3f7f', 10); fx.ring(e.x, e.y, { r0: 10, r1: 100, life: 18, color: '#ff3f7f', w: 5 }); fx.shake(0.45); break;
      case 'slam': fx.burst('dust', e.x, e.y, { n: 10, dir: e.dir > 0 ? 180 : 0, spread: 120, color: D, speed: 4, size: 9 }); fx.burst('chips', e.x, e.y, { n: 9, dir: e.dir > 0 ? 160 : 20, spread: 100 }); fx.shake(0.45); break;
      case 'mod': fx.ring(e.x, e.y, { r0: 6, r1: 46, life: 14, color: '#fdf6e3', w: 3 }); fx.burst('spark', e.x, e.y, { n: 6, speed: 5, color: ['#fdf6e3', '#ffea8c'] }); break; // a teaching did its work
      case 'rupture': fx.ring(e.x, e.y, { r0: 14, r1: 150, life: 20, color: '#ff3f7f', w: 7 }); fx.ring(e.x, e.y, { r0: 6, r1: 96, life: 16, color: '#fdf6e3', w: 4 }); fx.burst('spark', e.x, e.y, { n: 16, speed: 10, color: ['#ff3f7f', '#fdf6e3'] }); fx.shake(0.4); break;
      case 'ko': koT = 0; fx.flash(e.x, e.y, 110, '#fdf6e3', 14); fx.ring(e.x, e.y, { r0: 20, r1: 260, life: 34, color: '#fdf6e3', w: 9 }); fx.shake(0.7); fx.kick(e.dir * 10, 0); if (flashes) impact = { t: T, el: 'fire', x: e.x, y: e.y, i: e.i }; break;
      case 'clack': fx.burst('spark', e.x, e.y, { n: 6, speed: 6 }); break;
      case 'steam': fx.burst('steam', e.x, e.y, { n: 7, speed: 1.6 }); break;
      case 'freeze': fx.burst('frost', e.x, -8, { n: 6, spread: 170 }); break;
      case 'tech': fx.flash(e.x, e.y, 40, '#fdf6e3', 7); break;
      case 'breath': if (f) fx.ring(f.x, f.y - 50, { r0: 26, r1: 10, life: 12, color: '#cfe3ff', w: 2 }); break;
      case 'gone': if (e.why !== 'limit' && HARD[matOf({ ...e, d: {}, hp: 1 })]) { const c = e.k[0] === 'w' ? 'shard' : 'chips'; fx.burst(c, e.x, e.y, { n: Math.min(18, 4 + (e.w * e.h) / 260), speed: 4 }); if (e.y > -90) fx.crumbs(e.x, e.w + 30, Math.min(12, 3 + (e.w * e.h) / 500), c === 'shard' ? ['#8cc0e6', '#d3f0fa'] : ['#70605f', '#988375', '#bfa98c'], 4); } break;
    }
    const ids = new Set([s.f[0].kind, s.f[1].kind]); for (const id of ids) { const l = lookOf(id); if (l.onEvent) try { l.onEvent(e, s, fx); } catch (err) { oops('event ' + id, err); } }
  }

  // ───────── one frame ─────────
  let fixed = null; const clockNow = () => (fixed !== null ? fixed : typeof performance !== 'undefined' ? performance.now() : 0);
  function draw(s, prev, alpha = 1, opts = {}) {
    if (!s || !g) return; const w0 = performance.now(); lastArgs = [s, prev, alpha, opts]; fixed = opts.now ?? null; const now = clockNow(), dt = Math.min(0.06, Math.max(0, (now - last) / 1000)); last = now; if (s.stage !== stage.index) stage.set(s.stage);
    const live = now - lastStep < 120; if (!live) { ambient += dt * 60; let n = 0; while (ambient >= 1 && n++ < 4) { ambient--; T++; fx.step(0.3); const w = stage.info.wind || 0.3; for (const i of [0, 1]) V[i].cloth.step(0, 0, w * (0.16 + 0.1 * Math.sin(T * 0.02 + i)), 0, -0.5); } if (n > 4) ambient = 0; } else ambient = 0;
    const p = prev || s, a = clamp01(alpha), at = s.f.map((f, i) => { const q = p.f[i]; return Math.abs(q.x - f.x) + Math.abs(q.y - f.y) > 160 ? [f.x, f.y] : [lerp(q.x, f.x, a), lerp(q.y, f.y, a)]; }), t = s.tick + a, amp = (opts.shake ?? 1) * (motion ? 1 : 0.25);
    // camera
    const pts = at.map(([x, y], i) => ({ x, y: y - 48, w: s.f[i].st === 'down' ? 90 : 46, h: 100, k: 1 })); for (const o of s.o) if (!o.dead && (o.w > 54 || o.h > 80 || Math.abs(o.vx) > 6)) { const m = matOf(o); if (m && m !== 'none') pts.push({ x: o.x, y: o.y, w: Math.min(o.w, 160), h: Math.min(o.h, 170), k: 0.45 }); }
    for (const q of opts.ghosts || []) { const f = q.state.f[q.i]; pts.push({ x: f.x, y: f.y - 48, w: 46, h: 100, k: 0.8 }); }
    let focus = opts.focus; if (typeof focus === 'number') focus = { x: at[focus][0], y: at[focus][1] - 50, z: 1 }; if (!focus && koT >= 0) { const v = s.f[0].hp <= 0 ? 0 : 1; focus = { x: at[v][0] * 0.7 + at[1 - v][0] * 0.3 }; }
    cam.aim(pts, opts.held || (opts.ghosts && opts.ghosts.length) ? 'plan' : 'live', focus); cam.shake(fx.trauma, T, amp); cam.kx += fx.kx; cam.ky += fx.ky; fx.kx = fx.ky = 0; cam.update(dt); const c = { K: cam.K, ox: cam.ox, oy: cam.oy }, K = c.K, X = (x) => x * K + c.ox, Y = (y) => y * K + c.oy;
    // sprites first: puddles need them
    const show = !opts.hideFighters, spr = []; if (show) for (const i of [0, 1]) { const f = s.f[i], q = figure(V[i], f, s.f[1 - i], at[i][0], at[i][1], K, live ? s.tick : T, false); let jx = 0; if (s.stop > 0 && f.st === 'hit' && live) jx = (T & 1 ? 1 : -1) * (s.stop > 6 ? 2 : 1); spr.push({ s: q.s, x: Math.round(X(at[i][0])) + jx, y: Math.round(Y(at[i][1])), q, f }); }
    const imp = impact ? T - impact.t : 99, freeze = imp < 4 && flashes && amp > 0; if (imp >= 4) impact = null;
    stage.draw(main, cam, T); drawFloor(main, c, s, T, spr, quality > 0); fx.drawDecals(main, c);
    if (dim > 0 && flashes) main.recolor(MAP.dim); if (lines && motion) speedLines(lines, X(lines.x), Y(lines.y));
    // shadows
    each(s, p, a, (o) => { const D = OBJECTS[o.k] || {}, m = matOf(o); if (HARD[m] || (Math.abs(o.vx) > 3 && m && m !== 'none' && m !== 'air' && !D.veil)) shadow(main, c, o.x, Math.min(110, o.w * 0.62), Math.max(0, -o.y - o.h / 2)); });
    if (show) spr.forEach(({ f }, i) => shadow(main, c, at[i][0], f.st === 'down' ? 46 : 31, -at[i][1]));
    drawFlames(main, c, s, T, false);
    if (freeze) main.recolor(impactMap(impact.el, imp > 1));
    each(s, p, a, (o) => { if (!inFront(o, lookOf(s.f[o.own] ? s.f[o.own].kind : 'air'))) object(main, c, o, t, s); });
    fx.draw(main, c, 'back', live ? a : 1);
    // whoever is acting stands in front
    const order = spr.length ? (s.f[0].st === 'move' && s.f[1].st !== 'move' ? [1, 0] : [0, 1]) : [];
    for (const i of order) { person(spr[i], c, at[i], freeze, i); aura(main, V[i], s.f[i], spr[i].x, spr[i].y, K, live ? s.tick : T); }
    each(s, p, a, (o) => { if (inFront(o, lookOf(s.f[o.own] ? s.f[o.own].kind : 'air'))) object(main, c, o, t, s); });
    drawFlames(main, c, s, T, true); fx.draw(main, c, 'front', live ? a : 1); if (opts.path) dots(opts.path, X, Y); (opts.ghosts || []).forEach((q, n) => ghost(q, G[n % 4], c, n)); if (opts.mark) mark(opts.mark, X, Y);
    if (freeze) { star(main, X(impact.x), Y(impact.y), 62 * K, 7, impact.t % 6, imp > 1 ? INKI : bone[5]); star(main, X(impact.x), Y(impact.y), 30 * K, 7, impact.t % 6, imp > 1 ? bone[5] : elRamp(impact.el)[3] || bone[5]); }
    present(main, g, N, 0, 0, shown); fixed = null; if (wanted) { stage.warm([wanted]); wanted = 0; } else if (!live && now - warmed > 50) { warmed = now; stage.warm([cam.K, ...cam.arts]); } ms = ms * 0.95 + (performance.now() - w0) * 0.05;
  }
  function person(e, c, at, freeze, i) {
    const { s, q, f, x, y } = e, J = q.J, K = c.K, fxs = f.fx, look = q.look, n = Math.floor(T / 4), P = (p, dx = 0, dy = 0) => [Math.round((p.x - q.px) * K) + x + dx, Math.round((p.y - q.py) * K) + y + dy];
    if (freeze) { main.blit(s, x - s.ox, y - s.oy, { flat: impact.i === i && T - impact.t < 2 ? bone[5] : INKI }); return; }
    const tr = idx(look.palette.accent); for (const o of q.trail) if (o.t > 1 && o.K === K) main.blit(o, Math.round(o.x * K + c.ox) - o.ox, Math.round(o.y * K + c.oy) - o.oy, { flat: o.t < 5 ? tone(tr, 1) : tr, k: o.t < 4 ? 9 : o.t < 8 ? 6 : 3 });
    for (const [gx, gy, R, col, a] of s.glows || []) main.oval(x + gx, y + gy, R, R, col, Math.max(2, Math.round(a * 7)));
    if (fxs.burn > 0) for (const [k, p] of [J.neck, J.shB, J.head, J.knA].entries()) { const [u, v] = P(p); tongue(main, u, v + 6, 17 * K, (30 + k * 5) * K, n + k * 7, k + i * 9); }
    if (fxs.frozen > 0) iceBlock(J, P, K, false, i);
    if (q.smear) blade(q.smear, x, y, f.face);
    main.blit(s, x - s.ox, y - s.oy, q.flash > 1 ? { map: MAP.white } : fxs.frozen > 0 ? { map: MAP.frozen } : undefined);
    if (q.flash <= 1 && !(fxs.frozen > 0)) { if (fxs.chill > 0) { const h = s.oy - Math.round(34 * K); main.blit(s, x - s.ox, y - s.oy, { map: MAP.frozen, y0: Math.max(0, h) }); main.blit(s, x - s.ox, y - s.oy, { map: MAP.frozen, k: 8, y0: Math.max(0, h - 5), y1: Math.max(0, h) }); } else if (fxs.wet > 0) main.blit(s, x - s.ox, y - s.oy, { map: MAP.wet }); }
    if (fxs.frozen > 0) iceBlock(J, P, K, true, i);
    if (fxs.burn > 0) for (const [k, p] of [J.elB, J.hip, J.knB].entries()) { const [u, v] = P(p); tongue(main, u, v + 4, 10 * K, (17 + k * 4) * K, n + k * 5 + 2, k + i * 9 + 40); }
    if (fxs.root > 0) for (const p of [J.ftA, J.ftB]) { const [u] = P(p), cold = fxs.chill > 0, r = cold ? [frost[0], frost[1], bone[5]] : [stone[1], stone[3], stone[5]]; for (const [dx, w, h, tip] of [[-11, 9, 9, 0.3], [2, 10, 11, 0.75], [-5, 9, 17, 0.42]]) { const l = u + dx * K, W = w * K, H = h * K, A = [[l, y + 1], [l + W * 0.12, y - H * 0.55], [l + W * tip, y - H], [l + W * 0.95, y - H * 0.4], [l + W, y + 1]]; main.poly(A.map(([X, Y], n) => [X + (n < 2 ? -1.2 : n > 2 ? 1.2 : 0), Y - (n === 2 ? 1.6 : 0.6)]), INKI); main.poly(A, r[1]); main.poly([A[0], A[1], A[2], [l + W * tip, y + 1]], r[2]); main.poly([[l + W * 0.7, y + 1], [l + W * 0.7, y - H * 0.5], A[3], A[4]], r[0]); } }
    if (fxs.wet > 0) for (let k = 0; k < 7; k++) { const u = (T * 0.028 + hash(k * 7 + i)) % 1, [a, b] = P([J.elA, J.elB, J.hip, J.head, J.haA, J.haB, J.knB][k], Math.round((hash(k) - 0.5) * 10)); const Y = Math.min(y, b + 3 + Math.round(u * u * 30)); main.rect(a, Y - 1, 1, 1, sea[4]); main.rect(a, Y, 2, 2, bone[5]); main.px(a + 1, Y + 1, sea[3]); }
    if (fxs.slow > 0 && (T >> 2) % 3) { const [a, b] = P(J.chest); zap(main, a - 12, b - 14 + hash(n) * 20, a + 12, b + hash(n + 3) * 22, n * 7 + i, 1, volt[0], false); }
  }
  function iceBlock(J, P, K, front, i) { const xs = [J.ftA, J.ftB, J.head, J.haA, J.haB].map((p) => P(p)), l = Math.min(...xs.map((p) => p[0])) - 7, r = Math.max(...xs.map((p) => p[0])) + 7, t = Math.min(...xs.map((p) => p[1])) - 13, b = Math.max(xs[0][1], xs[1][1]) + 5, w = r - l, O = [[l + w * 0.2, t + 3], [l + w * 0.55, t], [r - 4, t + 9], [r, t + (b - t) * 0.5], [r - 2, b], [l + 1, b], [l, t + (b - t) * 0.4]]; if (!front) { main.poly(O.map(([x, y], n) => [x + (x > (l + r) / 2 ? 1 : -1), y + (n < 3 ? -1 : 0)]), I.night[1]); main.poly(O, frost[1]); main.poly([O[0], O[1], [l + w * 0.4, b - 8], O[6]], frost[2]); } else { main.poly(O, frost[2], 3); main.line(O[0][0] + 3, O[0][1] + 5, O[6][0] + 4, O[6][1], bone[5], 2); main.line(r - 9, t + 16, r - 14, t + 30, bone[5]); main.rect(l + 2, b - 4, w - 5, 1, bone[5]); } void K; void i; }
  /** forecast figures: a bright contour with an ink rim, and only a third of the pixels inside, so the real fighters stay in sight. k: 9 people, 6 the things they make */
  function ghostBlit(r, s, x, y, map, k) {
    const W = s.w, H = s.h, d = s.d, on = (i, j) => i >= 0 && j >= 0 && i < W && j < H && d[j * W + i] !== 0, solid = k > 7;
    for (let j = Math.max(-1, -y), e = Math.min(H + 1, r.h - y); j < e; j++) for (let i = Math.max(-1, -x), b = Math.min(W + 1, r.w - x); i < b; i++) {
      const p = (y + j) * r.w + x + i; if (!on(i, j)) { if (solid && (on(i - 1, j) || on(i + 1, j) || on(i, j - 1) || on(i, j + 1))) r.d[p] = INKI; continue; }
      const c0 = d[j * W + i]; if (!(on(i - 1, j) && on(i + 1, j) && on(i, j - 1) && on(i, j + 1))) { r.d[p] = map[INKI]; continue; } if ((x + i + 2 * (y + j)) % 3 === 0) r.d[p] = c0 === INKI ? map[I.stone[1]] : map[c0];
    }
  }
  function ghost(o, q, c, n) { const s = o.state, f = s.f[o.i], map = ghostMap(o.tint || lookOf(f.kind).palette.accent), k = 9; if (o.path) dots([{ pts: o.path, color: o.tint }], (x) => x * c.K + c.ox, (y) => y * c.K + c.oy); if (Math.abs(f.x - V[o.i].px) + Math.abs(f.y - V[o.i].py) > 3 || f.st !== 'idle' || V[o.i].act !== 'idle') { figure(q, f, s.f[1 - o.i], f.x, f.y, c.K, s.tick, true); ghostBlit(main, q.s, Math.round(f.x * c.K + c.ox) - q.s.ox, Math.round(f.y * c.K + c.oy) - q.s.oy, map, k); aura(main, q, f, Math.round(f.x * c.K + c.ox), Math.round(f.y * c.K + c.oy), c.K, s.tick, map); } for (const b of s.o) if (!b.dead && b.own === o.i && matOf(b) !== 'none') object(main, c, b, s.tick, s, map, 6); void n; }
  function dots(path, X, Y) { const L = Array.isArray(path[0]) || path[0]?.x !== undefined ? [{ pts: path }] : path; for (const l of L) { const col = idx(l.color || l.tint || '#fdf6e3'); (l.pts || []).forEach((p, i) => { if (i % 4) return; const x = Math.round(X(p.x ?? p[0])), y = Math.round(Y(p.y ?? p[1])); main.rect(x - 1, y - 1, 4, 4, INKI); main.rect(x, y, 2, 2, col); }); } }
  function mark(m, X, Y) { const x = X(m.x), y = Y(m.y), col = idx(m.color || '#ff3f7f'), r = 9 + ((T >> 3) & 1) * 2; main.ring(x, y, r + 1, r + 1, 3, INKI); main.ring(x, y, r, r, 1, col); for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) main.rect(Math.round(x + dx * (r + 2)) - (dx < 0 ? 3 : 0), Math.round(y + dy * (r + 2)) - (dy < 0 ? 3 : 0), dx ? 4 : 2, dy ? 4 : 2, col); }
  function speedLines(l, x, y) { const R = main.w; for (let i = 0; i < 34; i++) { const a = (i / 34) * TAU + hash(i + (T >> 1)) * 0.14, r0 = 88 + hash(i * 3 + (T >> 1)) * 90, w = 0.008 + hash(i * 7) * 0.02; main.poly([[x + Math.cos(a) * r0, y + Math.sin(a) * r0 * 0.7], [x + Math.cos(a - w) * R, y + Math.sin(a - w) * R], [x + Math.cos(a + w) * R, y + Math.sin(a + w) * R]], i % 3 ? l.c : bone[5]); } }

  // ───────── pictures for the interface ─────────
  const thumbs = new Map(), pshown = new Map(), tr = new Raster(8, 8);
  /** a move at its first active tick, with what it makes, cropped around the action. The canvas keeps its size and transparency */
  function thumb(cv, kind, id) {
    const n = Math.max(1, Math.round(cv.width / 76)), w = Math.ceil(cv.width / n), h = Math.ceil(cv.height / n), key = `${kind}|${id}|${w}|${h}|${lookOf(kind).stub ? 0 : 1}`; let r = thumbs.get(key);
    if (!r) {
      const [s, f, seen] = pose(kind, id), look = lookOf(kind), up0 = !f.ground, q = mk(), foe = s.f[1], acc = idx(look.palette.accent), line = h - 5; r = new Raster(w, h); let K = Math.min(0.62, h / 98);
      figure(q, f, foe, f.x, f.y, K, 0, true); const tall = seen.reduce((a, o) => (Math.abs(o.x - f.x) < 130 && !up0 ? Math.max(a, Math.min(150, o.h / 2 - o.y + 6)) : a), 0), over = Math.max(q.s.h, tall * K) / (h - 7); if (over > 1) { K = Math.max(0.36, K / over); q.key = ''; figure(q, f, foe, f.x, f.y, K, 0, true); } // the whole body always fits, raised arms included
      const up = up0, L = seen.filter((o) => !o.dead && matOf(o) !== 'none').map((o) => ({ ...o, x: Math.abs(o.x - f.x) > 105 + o.w / 2 ? f.x + Math.sign(o.x - f.x) * (46 + o.w / 2) : o.x })), oy = up ? Math.round(Math.min(line - 3, (h - 4 - q.s.h) / 2 + q.s.oy)) - Math.round(f.y * K) : line; // far-off things are brought near: this is a picture, not a map
      let lo = -30, hi = 30; for (const o of L) { lo = Math.min(lo, o.x - f.x - o.w / 2); hi = Math.max(hi, o.x - f.x + o.w / 2); } const half = w / K / 2, mid = f.x + Math.max(-half * 0.36, Math.min(half * 0.36, (Math.max(lo, -half * 1.4) + Math.min(hi, half * 1.4)) / 2)), c = { K, ox: Math.round(w / 2 - mid * K), oy };
      r.rect(3, line, w - 6, 1, acc); r.rect(6, line + 2, w - 12, 1, tone(acc, -1)); for (const o of L) if (isHard(o)) object(r, c, o, s.tick, s); r.blit(q.s, Math.round(f.x * K + c.ox) - q.s.ox, Math.round(f.y * K + c.oy) - q.s.oy); aura(r, q, f, Math.round(f.x * K + c.ox), Math.round(f.y * K + c.oy), K, 0); for (const o of L) if (!isHard(o)) object(r, c, o, s.tick, s); if (thumbs.size > 400) thumbs.clear(); thumbs.set(key, r);
    }
    const q = cv.getContext('2d'); q.setTransform(1, 0, 0, 1, 0, 0); q.clearRect(0, 0, cv.width, cv.height); present(r, q, n, 0, 0, {});
  }
  const poses = new Map();
  /** [state, fighter at the first active tick, the things the move makes within the next half second] */
  function pose(kind, id) {
    const key = kind + id; let v = poses.get(key); if (v) return v; const s = createMatch({ a: kind, b: kind, seed: 7, stage: 0 }), f = s.f[0], m = moveDef(f, id); s.f[0].x = -60; s.f[1].x = 190; if (m && m.air === 'a') { f.y = -90; f.ground = 0; } let at = null, seen = null;
    try {
      if (f.res) for (const k in f.res) if (typeof f.res[k] === 'number' && ['flame', 'pool', 'footing', 'tail'].includes(k)) f.res[k] = Math.max(f.res[k], 3); f.spirit = 300; f.breath = 3;
      if (m && m.cat !== 'sys') { commit(s, [{ m: id, p: defaults(s, 0, id), dx: 0, dy: 0 }, { m: 'wait', p: { n: 60 }, dx: 0, dy: 0 }]); const n = Math.max(1, Math.min(60, m.startup + 2)), mine = () => s.o.filter((o) => o.own === 0 && !o.dead && matOf(o) !== 'none'), room = (l) => l.reduce((a, o) => a + o.w * o.h, 0); let best = -1; for (let i = 0; i < n + 26; i++) { if (f.st === 'move' && f.m === id && f.t >= n && !at) at = JSON.parse(JSON.stringify(f)); if (i >= n - 2) { const l = mine(), q = room(l); if ((q > best * 1.15 && (l.length || best < 0) && !(best > 0 && i > n + 12)) || (l.length && q >= best && i <= n + 7)) { best = q; seen = JSON.parse(JSON.stringify(l)); } } simStep(s); } }
    } catch (err) { oops('thumb ' + id, err); }
    if (!at) { at = JSON.parse(JSON.stringify(f)); if (m && (at.st !== 'move' || at.m !== id)) { at.st = 'move'; at.m = id; at.t = m.startup + 1; at.p = at.p || {}; } } at.fx = {}; at.hp = Math.max(1, at.hp); v = [s, at, seen || []]; if (poses.size > 200) poses.clear(); poses.set(key, v); return v;
  }
  /** waist-up picture that breathes. t in seconds */
  function portrait(cv, kind, { t = 0, flip = false, look: set = 0 } = {}) {
    let v = pshown.get(cv); if (!v) pshown.set(cv, (v = { q: mk(), c: {}, key: '' })); const n = Math.max(1, Math.round(cv.height / 150)), w = Math.ceil(cv.width / n), h = Math.ceil(cv.height / n), look = lookOf(kind), beat = Math.floor(t * 7), key = `${kind}${set}:${beat}${flip}${w}${h}`; if (key === v.key) return; v.key = key;
    const q = v.q, K = h / 74, face = flip ? -1 : 1, f = { i: 0, kind, x: 0, y: 0, vx: 0, vy: 0, face, st: 'idle', m: null, t: 0, hp: 1, p: {}, ground: 1, fx: {}, res: FIGHTERS[kind] && FIGHTERS[kind].init ? FIGHTERS[kind].init() : {}, combo: 0 }; poseFor(f, look, 0, beat * 8.6, null, q.v, null); solve(q.v, look, 0, 0, face, q.J); paintFigure(q.s, q.J, look, { x: 0, y: 0, K, f, t: beat * 8.6, L: stillCloth(beat * 8.6, face * 1.5, 0, face), big: true }); if (set) wear(q.s, kind, set);
    if (tr.w !== w || tr.h !== h) tr.resize(w, h); else tr.fill(0); const hx = q.J.head.x, top = q.J.crown.y - 11; tr.blit(q.s, Math.round(w / 2 - (hx * 0.7 + q.J.hip.x * 0.3) * K) - q.s.ox, Math.round(-top * K) - q.s.oy); const g2 = cv.getContext('2d'); g2.setTransform(1, 0, 0, 1, 0, 0); g2.clearRect(0, 0, cv.width, cv.height); present(tr, g2, n, 0, 0, v.c);
  }

  function resize() {
    if (!canvas) return; const dpr = Math.min(2, (typeof devicePixelRatio === 'number' && devicePixelRatio) || 1), b = canvas.getBoundingClientRect ? canvas.getBoundingClientRect() : { width: 1280, height: 720 }, cw = Math.max(200, canvas.clientWidth || b.width || 1280), ch = Math.max(150, canvas.clientHeight || b.height || 720), w = Math.round(cw * dpr), h = Math.round(ch * dpr);
    const was = canvas.width !== w || canvas.height !== h; if (was) { canvas.width = w; canvas.height = h; } // about 500 art pixels across in CSS terms, the same picture on every pixel density
    N = Math.max(1, Math.round(Math.max(1, Math.round(Math.min(cw / 520, ch / 125))) * dpr)); const W = Math.ceil(w / N), H = Math.ceil(h / N); if (main.w !== W || main.h !== H) main.resize(W, H); cam.resize(W, H, N / dpr); stage.resize(W, H); if (was && lastArgs) draw(...lastArgs); // a resized canvas is blank: fill it before the browser shows it
  }
  const renderer = {
    canvas, camera: cam, timeScale: 1, fx, ready: looksReady, get frameTime() { return ms; },
    draw, step, thumb, portrait, resize,
    /** paint everything a stage needs now, for a loading screen (about half a second) */
    prepare(i) { if (i !== undefined) stage.set(i); while (stage.warm(cam.arts)); },
    reset(s) { for (const q of [...V, ...G]) { q.key = q.act = ''; if (q.aura) q.aura.key = ''; q.trail.length = 0; q.cloth.reset(); q.mem.hurt = q.mem.low = q.mem.squash = 0; q.sx = q.sy = undefined; q.mv = null; q.flash = 0; } sprites.clear(); fx.reset(); cam.reset(); impact = lines = null; dim = 0; koT = -1; seenEv = null; renderer.timeScale = 1; if (s) stage.set(s.stage); },
    worldToScreen: (x, y) => cam.toScreen(x, y), screenToWorld: (x, y) => cam.toWorld(x, y),
    setInsets(o = {}) { Object.assign(cam.insets, { top: 0, right: 0, bottom: 0, left: 0 }, o); },
    setQuality(n) { quality = n; fx.setDensity([0.4, 0.75, 1][n] ?? 1); }, setComfort(o = {}) { if (o.flashes !== undefined) flashes = !!o.flashes; if (o.motion !== undefined) motion = !!o.motion; },
  };
  void NOFX; void HALF; void char;
  looksReady.then(() => { thumbs.clear(); for (const q of [...V, ...G]) q.key = ''; }); resize(); return renderer;
}
