// The renderer: owns the low-resolution buffer, the camera, the stage, both figures, the objects and the effects, and puts one
// finished pixel frame on the canvas. It only ever reads the simulation state.
//   step(state)                      once per simulated tick (events, cloth, particles). Also right after commit(), if you can
//   draw(state, prev, alpha, opts)   any time. opts: { ghosts, path, mark, shake 0..1, focus, t, hideFighters, held, now }
//   setInsets({ top, right, bottom, left })   CSS px covered by interface: the fight is framed in what is left
//   setQuality(0..2), setComfort({ flashes, motion, numbers }), timeScale (slows after a knockout: multiply your clock with it)
//   moment(name, data)               things the simulation does not know: 'reveal' { i0, i1, win }, 'called' { i }
// Two clocks. T counts ticks: poses, cloth and the stage follow it. Everything a blow sets off lives in effect ticks, which keep
// up with the ticks but never fall far behind real time, so that a spark is still a spark at a tenth of the speed (pour()).
import { Raster, Scratch, newSprite, form, tidy, outline, present } from './pixel.js';
import { I, idx, step as tone, INKI } from './palette.js';
import { hash, clamp01, TAU } from './draw.js';
import { lookOf, poseFor, crossfade, copyPose, newPose, newJoints, solve, animAt, createCloth, stillCloth } from './rig.js';
import { paintFigure, MAP, ghostMap } from './figure.js';
import { createFx, NOFX, tongue, zap } from './fx.js';
import { createImpact, duotone, heat, tierOf } from './impact.js';
import { createStaging, half } from './staging.js';
import { createMoments } from './moments.js';
import { createCamera, HALF } from './camera.js';
import { createStage } from './stage.js';
import { drawFloor, drawFlames, shadow } from './floor.js';
import { looksReady } from './looks.js';
import { wear } from './coats.js';
import { createMatch, moveDef, defaults, OBJECTS, FIGHTERS, commit, step as simStep } from '../sim/index.js';

const { bone, stone, fire, frost, sea, volt, char } = I, WHITE = bone[5], HARD = { stone: 1, rock: 1, ice: 1, wood: 1, mud: 1, glass: 1, metal: 1, sand: 1 };
const fnOr = (v, o) => { try { return typeof v === 'function' ? v(o) : v; } catch { return undefined; } }, matOf = (o) => fnOr((OBJECTS[o.k] || {}).mat, o);
const isHard = (o) => { const D = OBJECTS[o.k] || {}; return !!(fnOr(D.solid, o) || HARD[matOf(o)]); };
const lerp = (a, b, t) => a + (b - a) * t;
/** the drawn clock: poses hold for three ticks, except around contact where every tick is its own drawing */
function heldTick(f, m) { const t = Math.floor(f.t), c = m ? m.startup : 0; if (!m) return f.st === 'hit' || f.st === 'block' ? (t < 4 ? t : 4 + Math.floor((t - 4) / 3) * 3) : Math.floor(t / 2) * 2; if (t >= c - 1 && t <= c + 3) return t; return t < c ? Math.min(c - 1, Math.floor(t / 3) * 3) : c + 3 + Math.floor((t - c - 3) / 3) * 3; }
const OWN = { earth: 'stone', water: 'water', fire: 'fire', air: 'air' }, DEG = 180 / Math.PI;

export function createRenderer(canvas) {
  const g = canvas ? canvas.getContext('2d', { alpha: false }) : null, main = new Raster(640, 360), scratch = new Scratch(), cam = createCamera(), stage = createStage(), sprites = new Map(), fx = createFx(), shown = {}, reach = {}, imp = createImpact(), staging = createStaging(), moments = createMoments(), spent = [], coming = [];
  let N = 2, quality = 2, flashes = true, motion = true, T = 0, last = 0, lastStep = -1e9, ambient = 0, seenEv = null, seenN = 0, koT = -1, warned = {}, ms = 0, warmed = 0, lastArgs = null;
  let veil = null, pinned = null, G0 = null, pend = 0, held = false, heldAt = 0, shade = 0, hush = 0, kinds = ['body', 'body']; // shade: the stage steps back while contact is held; hush: the same after a knockout, fading
  const mk = () => ({ v: newPose(), from: newPose(), J: newJoints(), JT: newJoints(), s: newSprite(), key: '', act: '', age: 0, mem: { hurt: 0, low: 0 }, cloth: createCloth(), x: 0, y: 0, trail: [], smear: null, fly: 0, fly0: 1, flyEl: 'body', lit: 0, white: 0, rim: 0, rimC: 0, back: 0, backDir: 0 });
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
/** every living object where it is at this instant, on a copy: the state itself is never touched */
  function each(s, prev, a, fn) { for (const o of s.o) { if (o.dead) continue; const p = prev && prev !== s && a < 1 ? prev.o.find((q) => q.id === o.id) : null, x = o.x, y = o.y; if (p && (p.x !== x || p.y !== y) && Math.abs(p.x - x) < 90 && Math.abs(p.y - y) < 90) { const q = Object.assign({}, o); q.x = lerp(p.x, x, a); q.y = lerp(p.y, y, a); fn(q); } else fn(o); } }

  // ───────── one simulated tick ─────────
  const clockNow = () => (pinned !== null ? pinned : typeof performance !== 'undefined' ? performance.now() : 0);
  /** full-screen changes of light are counted, there and back: never more than three in any second. Ask before each */
  function may(n) { const now = clockNow(); while (spent.length && (now - spent[0] > 1240 || now < spent[0])) spent.shift(); if (!flashes || spent.length + n > 3) return false; for (let i = 0; i < n; i++) spent.push(now); return true; }
  /** let d effect ticks go by for sparks, dust and marks. e: the same for the numbers */
  function pour(d, e = d, marks = d) { for (; d > 1; d--) fx.step(1); if (d > 0.004) fx.step(d); imp.advance(marks, held, e, fx); }
  function step(s) {
    if (!s) return; lastStep = clockNow(); if (s.stage !== stage.index) stage.set(s.stage); const slow = s.stop > 0; T++; if (G0 === null) G0 = s.tick - 1; if (slow && !held) heldAt = lastStep; held = slow; kinds[0] = s.f[0].kind; kinds[1] = s.f[1].kind;
    if (++pend > 4) { pour(slow ? 0.3 : 1); G0 = Math.min(s.tick, G0 + 1); } // many ticks without a picture: hurried playback, or a replay being wound on
    if (s.ev !== seenEv || s.ev.length !== seenN) { seenEv = s.ev; seenN = s.ev.length; const last = s.ev.some((e) => e.e === 'ko'); for (const e of s.ev) event(e, s, last); }
    for (let k = coming.length - 1; k >= 0; k--) if (s.tick !== coming[k][1]) { const f = s.f[coming[k][0]]; coming.splice(k, 1); if (f.st === 'move') superStart(f, lookOf(f.kind), s); }
    for (const q of staging.check(slow, (q) => { const f = s.f[q.i]; return f.st === 'move' && f.m === q.m && f.t < q.until; })) cutBack(q, s);
    for (const i of [0, 1]) {
      const f = s.f[i], q = V[i], look = lookOf(f.kind), m = f.st === 'move' ? moveDef(f, f.m) : null; q.age += 1; if (q.mem.squash > 0) q.mem.squash--;
      if (m && (f.m !== q.mv || f.t < q.mt)) { if (m.cat === 'super' && q.told !== s.turn + f.m && !coming.length) superStart(f, look, s); } q.mv = m ? f.m : null; q.mt = f.t;
      if (f.st === 'hit' || f.hp <= 0) { if (!slow && q.wait && Math.abs(f.vx) + Math.abs(f.vy) > 6) q.fly = q.fly0 = f.hp <= 0 ? 46 : 11; if (!slow) q.wait = 0; } else q.wait = q.fly = 0; if (q.fly > 0 && !slow) { q.fly--; if (f.hp <= 0 && q.fly > 0 && T % 2) { const u = hash(T * 3) - 0.5; fx.burst('dust', f.x - f.vx * 1.5, f.y - 46 + u * 40, { n: 1, dir: 90, spread: 360, speed: 0.6, size: 8, back: 1, color: stage.info.dust }); fx.burst(q.flyEl === 'fire' ? 'ember' : q.flyEl === 'water' ? 'drop' : q.flyEl === 'stone' ? 'chips' : 'leaf', f.x - f.vx, f.y - 46 - u * 50, { n: 1, spread: 360, speed: 1.6, size: 3, vx: f.vx * 0.25, life: 60 }); } }
      const w = stage.info.wind || 0.3; q.cloth.step(f.x - (q.sx ?? f.x), f.y - (q.sy ?? f.y), -f.vx * 0.11 + (i ? 0.1 : -0.1) * w + w * 0.16, -f.vy * 0.06, -0.5); q.sx = f.x; q.sy = f.y;
      if (m && look.during && !slow) { animAt(look, f, f.t, tmp); solve(tmp, look, f.x, f.y, f.face, q.JT); try { look.during(f, s, fx, f.t, q.JT); } catch (err) { oops('during ' + f.kind, err); } }
      if (!slow && motion && s.tick % 3 === 0 && q.s.w && m && (m.cat === 'move' || m.cat === 'super') && Math.abs(f.vx) + Math.abs(f.vy) > 7.5) { const o = q.trail.length > 3 ? q.trail.shift() : newSprite(), n = q.s.w * q.s.h; if (o.d.length < n) o.d = new Uint8Array(n * 2); o.d.set(q.s.d.subarray(0, n)); o.w = q.s.w; o.h = q.s.h; o.ox = q.s.ox; o.oy = q.s.oy; o.K = q.s.K; o.x = f.x; o.y = f.y; o.t = 0; q.trail.push(o); }
      for (const o of q.trail) o.t++; while (q.trail.length && q.trail[0].t > 11) q.trail.shift();
      if (f.fx.burn > 0 && T % 5 === 0) fx.burst('ember', f.x + (hash(T) - 0.5) * 30, f.y - 30 - hash(T * 3) * 50, { n: 1 });
    }
    if (!slow) { shade = 0; cam.close(null); } if (hush > 0 && koT > 8 && (s.f[0].st === 'down' || s.f[1].st === 'down')) hush = Math.max(0, hush - 1);
    if (koT >= 0 && ++koT > 65) koT = -1; renderer.timeScale = koT < 0 ? 1 : koT < 45 ? 0.22 : 0.22 + ((koT - 45) / 20) * 0.78;
  }
  /** the entrance. While the engine holds time it lasts as long as that; otherwise it ends before the wind-up does */
  function superStart(f, look, s) {
    const m = moveDef(f, f.m), i = f.i; if (!m || m.cat !== 'super' || staging.list.some((q) => q.i === i)) return; V[i].told = s.turn + f.m; may(1); const c = { ...f, x: 0, y: 0, vx: 0, vy: 0, fx: {}, st: 'move', ground: 1 }, q = mk();
    staging.start({ i, m: f.m, el: look.id, face: f.face, now: clockNow(), held: s.stop > 0, until: Math.max(3, Math.min(m.startup - 3, 12)), paint(sp, late) { c.t = late ? m.startup + 1 : Math.max(1, Math.round(m.startup * 0.6)); try { poseFor(c, look, c.t, 0, null, q.v, null); solve(q.v, look, 0, 0, f.face, q.J); paintFigure(sp, q.J, look, { x: 0, y: 0, K: half(main.w, main.h) / 30.5, f: c, t: c.t * 5, L: stillCloth(c.t * 5, f.face * 5, 0, f.face), big: true }); if (f.look) wear(sp, f.kind, f.look); } catch (err) { oops('staging ' + f.kind, err); sp.w = 0; } } });
  }
  /** back on the stage: the eye must find the fighter at once */
  function cutBack(q, s) { const f = s.f[q.i], el = OWN[f.kind] || 'body', D = stage.info.dust; imp.add('cut', f.x, f.y - 46, 0, el); light(q.i, el, 340); if (f.ground) for (const d of [170, 10]) fx.burst('dust', f.x, -3, { n: 5, dir: d, spread: 34, speed: 4.4, size: 8, color: D }); fx.shake(0.34, 0, 1); fx.kick(0, 4); }
  const light = (i, el, ms) => { V[i].rim = clockNow() + ms; V[i].rimC = heat(el)[5]; };
  /** where the blow meets the body: the attacker's leading hand or foot, if it was a blow with one */
  function contact(e, v, by) {
    const out = [e.x, e.y]; if (!by || by.st !== 'move' || Math.abs(by.x - v.x) > 150) return out; const look = lookOf(by.kind), J = V[by.i].JT; animAt(look, by, by.t, tmp); solve(tmp, look, by.x, by.y, by.face, J); let best = 46; const d = e.dir || by.face, X = v.x - d * 9, lo = v.y - 86, hi = v.y - (v.st === 'down' ? 6 : 10);
    for (const n of ['haA', 'haB', 'ftA', 'ftB']) { const p = J[n]; if ((p.x - by.x) * d < 14 || p.y > hi + 6 && n[0] === 'f' && p.y > by.y - 8) continue; const g = Math.abs(p.x - X) * 0.6 + Math.max(0, lo - p.y, p.y - hi); if (g < best) { best = g; out[0] = Math.max(v.x - 17, Math.min(v.x + 17, (p.x + X) / 2)); out[1] = Math.max(lo, Math.min(hi, p.y)); } } return out;
  }
  function event(e, s, last) {
    const f = e.i !== undefined ? s.f[e.i] : null, q = e.i !== undefined ? V[e.i] : null, D = stage.info.dust, dir = e.dir || (f ? -f.face : 1), side = dir > 0 ? 0 : 180, now = clockNow(), low = f && f.y > -70, skid = (n, v, z) => { if (low) fx.burst('dust', f.x + dir * 14, -3, { n, dir: dir > 0 ? 14 : 166, spread: 30, speed: v, size: z, color: D }); };
    if (staging.on && /^(hit|block|perfect|armor|crush|rupture|tech|ko)$/.test(e.e)) for (const k of staging.list.splice(0)) cutBack(k, s); // nothing may land behind a curtain
    switch (e.e) {
      case 'super': coming.push([e.i, s.tick]); break; // announced while the choices are still being shown: the entrance waits until time runs
      case 'jump': fx.burst('dust', e.x, -2, { n: 5, color: D, spread: 170, speed: 1.8, size: 6 }); break;
      case 'land':
        if (f && f.hp <= 0) { fx.burst('dust', e.x - 14, -3, { n: 12, dir: 166, spread: 44, color: D, speed: 6, size: 11 }); fx.burst('dust', e.x + 14, -3, { n: 12, dir: 14, spread: 44, color: D, speed: 6, size: 11 }); fx.burst('chips', e.x, -4, { n: 12, dir: 90, spread: 120, speed: 6 }); fx.crumbs(e.x, 90, 9, ['#70605f', '#988375', '#bfa98c'], 3); fx.decal(e.x, 'crack', { w: 120, life: 1500 }); fx.ring(e.x, -1, { r0: 18, r1: 130, life: 18, color: D[1], w: 6, flat: 0.8, back: 1 }); fx.shake(0.5, 0, 1); fx.kick(0, 8); imp.settle('dust', 150, e.x); }
        else if (e.v > 5) { fx.burst('dust', e.x - 12, -2, { n: 3, dir: 165, spread: 30, color: D, speed: 2.4, size: 6 }); fx.burst('dust', e.x + 12, -2, { n: 3, dir: 15, spread: 30, color: D, speed: 2.4, size: 6 }); q.mem.squash = 4; q.key = ''; } break;
      case 'down': fx.burst('dust', e.x, -3, { n: 9, color: D, spread: 175, speed: 3, size: 8 }); fx.shake(0.16, 0, 1); fx.kick(0, 3); break;
      case 'hit': {
        let pictured = false; const by = e.by >= 0 && e.by !== e.i ? s.f[e.by] : null, tier = tierOf(e, f.maxhp), [x, y] = contact(e, f, by), el = e.el || 'body', C = heat(el), up = !f.ground && f.vy < -3.4, a = Math.atan2(up ? f.vy : -1, up ? f.vx || dir * 0.5 : dir * 9), way = -a * DEG; q.mem.hurt = f.y - y > 66 ? 0 : f.y - y < 27 ? 2 : 1; q.key = ''; q.wait = 1; q.flyEl = el; q.shiver = tier; q.sa = a;
        if (!tier) { imp.add('catch', x, y, a, 'pale'); fx.kick(dir * 1.5, 0); break; }
        imp.hurt(e.i, e.dmg, x + dir * 20, Math.min(y - 34, f.y - (f.st === 'down' ? 40 : 88)), dir, el, e.n === 1, last ? 4 : tier, f.maxhp); if (last) break; // the knockout says the rest
        imp.add(tier > 2 ? 'heavy' : tier > 1 ? 'solid' : 'light', x, y, a, el); fx.burst('spark', x, y, { n: [0, 4, 8, 13][tier], dir: way, spread: [0, 46, 66, 84][tier], speed: [0, 6.5, 10, 14][tier], size: 1.6 + tier * 0.4, color: [C[5], WHITE, C[4]] }); fx.shake([0, 0.1, 0.27, 0.46][tier], Math.cos(a), Math.sin(a)); fx.kick(Math.cos(a) * [0, 1.8, 4.6, 8.5][tier], Math.sin(a) * [0, 1, 3, 6][tier]);
        q.lit = now + [0, 34, 50, 60][tier]; q.white = tier > 1; light(e.i, el, tier > 1 ? 420 : 90);
        if (tier > 1) { skid(tier > 2 ? 9 : 5, tier > 2 ? 6 : 4.2, tier > 2 ? 10 : 8); if (el === 'stone' || el === 'body' || tier > 2) fx.burst(el === 'ice' ? 'shard' : el === 'water' ? 'splash' : 'chips', x, y, { n: tier > 2 ? 9 : 3, dir: way, spread: 70, speed: tier > 2 ? 8 : 5, size: tier > 2 ? 4.6 : 3.4 }); }
        if (tier > 2) { if (low) { fx.crumbs(f.x + dir * 50, 90, 5, el === 'ice' ? ['#8cc0e6', '#d3f0fa'] : ['#70605f', '#988375', '#bfa98c'], 3); if (e.big > 12) fx.decal(f.x, 'crack', { w: 70, life: 500 }); } if (quality > 0 && may(2)) { imp.still('heavy', el, x, y, a, e.i, now); pictured = true; } if (e.big >= 12) cam.close(x); }
        if (tier > 1 && e.big >= 8 && s.stop > 4) shade = shade || pictured || may(1) ? 1 : 0; break; // after a still picture the stage only stays back, which is no new change of light
      }
      case 'block': {
        if (s.ev.some((o) => o.e === 'crush' && o.i === e.i)) break; const [, y] = contact(e, f, s.f[1 - e.i]), x = f.x - dir * 19; q.mem.low = f.y - y < 34 ? 1 : 0; imp.add('guard', x, y, dir > 0 ? 0 : Math.PI, 'pale', { shaky: e.shaky }); fx.burst('spark', x, y, { n: 4, dir: side, spread: 24, speed: 8, color: e.shaky ? ['#ee672c', '#fdf6e3'] : ['#cfe3ff', '#fdf6e3'] }); if (e.shaky) fx.burst('chips', x, y, { n: 4, dir: side, spread: 110, speed: 3.6, size: 3, color: ['#6b8fb4', '#cfe3ff'] }); skid(3, 3.2, 6); q.lit = now + 34; q.white = false; q.shiver = 1; q.sa = 0; fx.shake(0.12, 1, 0); fx.kick(dir * 2.6, 0); break;
      }
      case 'perfect': {
        const o = V[1 - e.i], x = f.x - dir * 18, y = f.y - 56; imp.add('perfect', x, y, dir > 0 ? 0 : Math.PI, 'gold'); fx.burst('spark', x, y, { n: 9, dir: 180 - side, spread: 80, speed: 9, color: ['#ffea8c', '#fdf6e3', '#fdad3a'] }); light(e.i, 'gold', 520); q.lit = now + 50; q.white = false; o.back = now; o.backDir = -dir; if (may(1)) shade = 1; fx.shake(0.16, 1, 0); fx.kick(-dir * 4, 0); break;
      }
      case 'armor': imp.add('armor', e.x, e.y, dir > 0 ? 0 : Math.PI, 'gold'); if (e.dmg) imp.hurt(e.i, e.dmg, e.x, Math.min(e.y - 40, f.y - 96), dir, 'iron', true, 1, f.maxhp); light(e.i, 'gold', 260); fx.burst('chips', e.x, e.y, { n: 6, dir: 180 - side, spread: 100, speed: 5, size: 3.4 }); fx.burst('spark', e.x, e.y, { n: 5, dir: 180 - side, spread: 120, speed: 7 }); q.lit = now + 34; q.white = false; fx.shake(0.18, 1, 0); fx.kick(dir * 2.4, 0); break;
      case 'crush': { const d = -f.face; q.wait = 1; q.shiver = 3; q.sa = 0; imp.add('crush', e.x, e.y, d > 0 ? 0 : Math.PI, 'crush'); fx.burst('spark', e.x, e.y, { n: 12, dir: d > 0 ? 0 : 180, spread: 150, speed: 11, color: ['#ff3f7f', '#fdf6e3', '#ffb58f'] }); q.lit = now + 60; q.white = true; light(e.i, 'crush', 500); if (may(1)) shade = 1; fx.shake(0.5, 1, 0.3); fx.kick(d * 7, 0); break; }
      case 'slam': imp.add('slam', e.x, e.y, dir > 0 ? 0 : Math.PI, 'body'); imp.hurt(e.i, e.dmg, e.x - dir * 26, e.y - 18, -dir, 'body', false, 2, f.maxhp); for (const d of [70, -70]) fx.burst('dust', e.x, e.y - d * 0.4, { n: 6, dir: side + 180 - (dir > 0 ? d : -d), spread: 40, color: D, speed: 5, size: 9 }); fx.burst('chips', e.x, e.y, { n: 12, dir: dir > 0 ? 160 : 20, spread: 110, speed: 6 }); fx.crumbs(e.x - dir * 20, 60, 5, ['#70605f', '#988375', '#bfa98c'], 3); q.lit = now + 50; q.white = true; q.shiver = 2; q.sa = 1.57; q.wait = 0; q.fly = 0; fx.shake(0.45, 1, 0.2); fx.kick(dir * 8, 0); break;
      case 'mod': fx.ring(e.x, e.y, { r0: 6, r1: 46, life: 14, color: '#fdf6e3', w: 3 }); fx.burst('spark', e.x, e.y, { n: 6, speed: 5, color: ['#fdf6e3', '#ffea8c'] }); break; // a teaching did its work
      case 'free': imp.add('free', e.x, e.y, 0, 'pale'); light(e.i, 'pale', 160); fx.burst('spark', e.x, e.y, { n: 5, spread: 360, speed: 5, size: 1.6, color: ['#cfe3ff', '#fdf6e3'] }); break;
      case 'rupture': imp.add('rupture', e.x, e.y, 0, 'crush'); fx.burst('spark', e.x, e.y, { n: 18, spread: 360, speed: 12, color: ['#ff3f7f', '#fdf6e3', '#ffb58f'] }); if (e.y > -90) { for (const d of [170, 10]) fx.burst('dust', e.x, -3, { n: 8, dir: d, spread: 26, speed: 7, size: 10, color: D }); fx.ring(e.x, -1, { r0: 20, r1: 170, life: 18, color: D[1], w: 6, flat: 0.82, back: 1 }); } q.lit = now + 60; q.white = true; light(e.i, 'crush', 500); if (may(1)) shade = 1; fx.shake(0.5); fx.kick(0, -5); break;
      case 'ko': knockout(e, s, f, q, now); break;
      case 'clack': fx.burst('spark', e.x, e.y, { n: 6, speed: 6 }); break;
      case 'steam': fx.burst('steam', e.x, e.y, { n: 7, speed: 1.6 }); break;
      case 'freeze': fx.burst('frost', e.x, -8, { n: 6, spread: 170 }); break;
      case 'tech': if (e.i === undefined) { imp.add('tech', e.x, e.y, 0, 'gold'); fx.burst('spark', e.x, e.y, { n: 8, dir: 90, spread: 80, speed: 6 }); fx.shake(0.14, 1, 0); } break; // the seat is only given when the rules set somebody free, and that has its own sign
      case 'breath': if (f) fx.ring(f.x, f.y - 50, { r0: 26, r1: 10, life: 12, color: '#cfe3ff', w: 2 }); break;
      case 'gone': if (e.why !== 'limit' && HARD[matOf({ ...e, d: {}, hp: 1 })]) { const c = e.k[0] === 'w' ? 'shard' : 'chips'; fx.burst(c, e.x, e.y, { n: Math.min(18, 4 + (e.w * e.h) / 260), speed: 4 }); if (e.y > -90) fx.crumbs(e.x, e.w + 30, Math.min(12, 3 + (e.w * e.h) / 500), c === 'shard' ? ['#8cc0e6', '#d3f0fa'] : ['#70605f', '#988375', '#bfa98c'], 4); } break;
    }
    for (const id of kinds[0] === kinds[1] ? [kinds[0]] : kinds) { const l = lookOf(id); if (l.onEvent) try { l.onEvent(e, s, fx); } catch (err) { oops('event ' + id, err); } }
  }
  /** all of it, once */
  function knockout(e, s, f, q, now) {
    if (koT >= 0) return; const w = s.f[1 - e.i], el = OWN[w.kind] || 'body', C = heat(el), dir = e.dir || 1, a = Math.atan2(Math.min(-1.5, f.vy * 0.45), f.vx || dir * 4), way = -a * DEG, D = stage.info.dust, [x, y] = contact(e, f, w), hard = el === 'stone' || el === 'air' ? 'chips' : el === 'fire' ? 'ember' : 'splash'; koT = 0; q.wait = 1; q.flyEl = el; q.shiver = 4; q.sa = a; q.key = ''; hush = 26;
    if (may(2)) imp.still('ko', el, x, y, a, e.i, now); else if (may(1)) imp.still('brief', el, x, y, a, e.i, now); else imp.drop(); imp.add('heavy', x, y, a, el); cam.close(x); light(e.i, el, 700); q.lit = now + 80; q.white = true;
    fx.ring(x, y, { r0: 24, r1: 290, life: 30, color: C[4], w: 11, edge: C[1] }); fx.ring(x, y, { r0: 10, r1: 190, life: 24, color: '#fdf6e3', w: 5 }); fx.ring(f.x, -1, { r0: 24, r1: 250, life: 30, color: D[1], w: 9, flat: 0.84, back: 1 });
    fx.burst('spark', x, y, { n: 26, dir: way, spread: 110, speed: 18, size: 2.8, life: 22, color: [C[5], WHITE, C[4]] }); fx.burst('chips', x, y, { n: 18, dir: way, spread: 120, speed: 11, size: 5.4, life: 70 }); fx.burst(hard, x, y, { n: 16, dir: way, spread: 100, speed: 9, size: 4, life: 60, ...(hard === 'chips' ? {} : { grav: 0.1 }) });
    for (const d of [170, 10]) fx.burst('dust', f.x, -3, { n: 10, dir: d, spread: 36, speed: 7.5, size: 12, life: 44, color: D }); fx.crumbs(f.x + dir * 70, 180, 14, ['#70605f', '#988375', '#bfa98c'], 3.4); fx.decal(f.x, 'crack', { w: 130, life: 1500 }); fx.shake(0.8, Math.cos(a), Math.sin(a)); fx.kick(Math.cos(a) * 14, Math.sin(a) * 9); imp.settle('dust', 230, f.x, 16); imp.settle(w.kind, 300, f.x - dir * 40, 24);
  }

  // ───────── one frame ─────────
  function draw(s, prev, alpha = 1, opts = {}) {
    if (!s || !g) return; const w0 = performance.now(); lastArgs = [s, prev, alpha, opts]; pinned = opts.now ?? null; const now = clockNow(), dt = Math.min(0.06, Math.max(0, (now - last) / 1000)), real = dt * 60; last = now; if (s.stage !== stage.index) stage.set(s.stage);
    // how much of the fight went by since the last picture, in ticks, and how far the effects move on for it
    const p = prev || s, a = clamp01(alpha), at_ = s.tick - 1 + a, gone = G0 === null || at_ < G0 || at_ - G0 > 12 ? 0 : at_ - G0; G0 = at_; pend = 0; const live = gone > 0.001 || now - lastStep < 120;
    if (!live) { ambient += real; let n = 0; while (ambient >= 1 && n++ < 4) { ambient--; T++; const w = stage.info.wind || 0.3; for (const i of [0, 1]) V[i].cloth.step(0, 0, w * (0.16 + 0.1 * Math.sin(T * 0.02 + i)), 0, -0.5); } if (n > 4) ambient = 0; } else ambient = 0;
    // on contact everything leaps out, then hangs with the two of them; once let go it runs at least at half of real time
    pour(!live ? real * (s.over ? 0.6 : 0.3) : held && now - heldAt > 90 ? Math.max(gone * 0.25, real * 0.12) : Math.max(gone, real * (held ? 1 : 0.55)), Math.max(gone, real * 0.9), !live ? real * 0.8 : undefined);
    for (const q of staging.late(now)) cutBack(q, s); if (hush > 0 && !live) hush = Math.max(0, hush - real * 0.4);
    const at = s.f.map((f, i) => { const q = p.f[i]; return Math.abs(q.x - f.x) + Math.abs(q.y - f.y) > 160 ? [f.x, f.y] : [lerp(q.x, f.x, a), lerp(q.y, f.y, a)]; }), t = s.tick + a, amp = motion ? opts.shake ?? 1 : 0, still = amp <= 0;
    // camera
    const pts = at.map(([x, y], i) => ({ x, y: y - 48, w: s.f[i].st === 'down' ? 90 : 46, h: 100, k: 1 })); for (const o of s.o) if (!o.dead && (o.w > 54 || o.h > 80 || Math.abs(o.vx) > 6)) { const m = matOf(o); if (m && m !== 'none') pts.push({ x: o.x, y: o.y, w: Math.min(o.w, 160), h: Math.min(o.h, 170), k: 0.45 }); }
    for (const q of opts.ghosts || []) { const f = q.state.f[q.i]; pts.push({ x: f.x, y: f.y - 48, w: 46, h: 100, k: 0.8 }); }
    let focus = opts.focus; if (typeof focus === 'number') focus = { x: at[focus][0], y: at[focus][1] - 50, z: 1 }; if (!focus && koT >= 0) { const v = s.f[0].hp <= 0 ? 0 : 1; focus = { x: at[v][0] * 0.7 + at[1 - v][0] * 0.3 }; }
    if (still || !live) cam.close(null); cam.aim(pts, opts.held || (opts.ghosts && opts.ghosts.length) ? 'plan' : 'live', focus); cam.shake(fx.trauma, now * 0.06, amp, fx.ax, fx.ay); cam.kick(fx.kx, fx.ky); fx.kx = fx.ky = 0; cam.update(dt); const c = { K: cam.K, ox: cam.ox, oy: cam.oy }, K = c.K, X = (x) => x * K + c.ox, Y = (y) => y * K + c.oy;
    // sprites first: puddles need them
    const show = !opts.hideFighters, spr = []; if (show) for (const i of [0, 1]) { const f = s.f[i], q = figure(V[i], f, s.f[1 - i], at[i][0], at[i][1], K, live ? s.tick : T, false), [dx, dy] = still ? NONE : jolt(q, f, s, now); spr.push({ s: q.s, x: Math.round(X(at[i][0]) + dx), y: Math.round(Y(at[i][1]) + dy), q, f }); }
    const pic = flashes && quality > 0 && show ? imp.picture(now) : null, curtain = staging.on; imp.rays = !still;
    if (curtain && veil && veil.length === main.d.length) { main.d.set(veil); staging.draw(main, now, still); present(main, g, N, 0, 0, shown); ms = ms * 0.95 + (performance.now() - w0) * 0.05; return; } // nobody sees the stage move behind it
    stage.draw(main, cam, T); drawFloor(main, c, s, T, spr, quality > 0); fx.drawDecals(main, c);
    if (shade && held && !pic && !curtain) main.recolor(MAP.dim); else if (hush > 0 && !pic && !curtain && flashes) main.tone(0, 0, main.w, main.h, MAP.dim, Math.min(16, Math.ceil(hush)));
    // shadows
    each(s, p, a, (o) => { const D = OBJECTS[o.k] || {}, m = matOf(o); if (HARD[m] || (Math.abs(o.vx) > 3 && m && m !== 'none' && m !== 'air' && !D.veil)) shadow(main, c, o.x, Math.min(110, o.w * 0.62), Math.max(0, -o.y - o.h / 2)); });
    if (show) spr.forEach(({ f }, i) => shadow(main, c, at[i][0], f.st === 'down' ? 46 : 31, -at[i][1]));
    const things = (front) => each(s, p, a, (o) => { if (inFront(o, lookOf(s.f[o.own] ? s.f[o.own].kind : 'air')) === front) object(main, c, o, t, s); });
    drawFlames(main, c, s, T, false); things(false); fx.draw(main, c, 'back', 1);
    if (pic) { // a still picture: everything but the two of them and the blow itself is pressed flat behind
      things(true); drawFlames(main, c, s, T, true); fx.draw(main, c, 'front', 1); main.recolor(duotone(pic.el, pic.light)); imp.drawPicture(main, c, pic, true); const q = heat(pic.el);
      for (const i of [1 - pic.i, pic.i]) { const e = spr[i], hit = i === pic.i; edge(e, pic.light ? q[5] : hit ? q[4] : q[3]); main.blit(e.s, e.x - e.s.ox, e.y - e.s.oy, { flat: pic.light ? INKI : hit ? WHITE : q[2] }); } imp.drawPicture(main, c, pic, false);
    } else {
      const F = c.oy; if (show) moments.draw(main, K, spr, now, true, F); if (!curtain) imp.draw(main, c, 'back');
      // whoever is acting stands in front
      const order = spr.length ? (s.f[0].st === 'move' && s.f[1].st !== 'move' ? [1, 0] : [0, 1]) : [];
      for (const i of order) { person(spr[i], c, i, now, still); aura(main, V[i], s.f[i], spr[i].x, spr[i].y, K, live ? s.tick : T); }
      things(true); drawFlames(main, c, s, T, true); fx.draw(main, c, 'front', 1); if (!curtain) imp.draw(main, c, 'front'); if (show) moments.draw(main, K, spr, now, false, F);
    }
    if (opts.path) dots(opts.path, X, Y); (opts.ghosts || []).forEach((q, n) => ghost(q, G[n % 4], c, n)); if (opts.mark) mark(opts.mark, X, Y);
    if (curtain) { staging.dark(main); veil = main.d.slice(); staging.draw(main, now, still); } else { veil = null; imp.drawNumbers(main, c, still); }
    present(main, g, N, 0, 0, shown); if (wanted) { stage.warm([wanted]); wanted = 0; } else if (!live && now - warmed > 50) { warmed = now; stage.warm(cam.tight && quality > 0 ? [cam.K, ...cam.arts, cam.tight] : [cam.K, ...cam.arts]); } ms = ms * 0.95 + (performance.now() - w0) * 0.05;
  }
  const NONE = [0, 0], J2 = [0, 0];
  /** where a body is drawn away from where it stands, in whole art px: it trembles along the blow while time is held, and a parried attacker rocks back */
  function jolt(q, f, s, now) {
    J2[0] = J2[1] = 0; if (s.stop > 0 && q.shiver && (f.st === 'hit' || f.st === 'block' || f.hp <= 0)) { const k = (Math.floor(now / 33) & 1 ? 1 : -1) * Math.min(q.shiver, 1 + s.stop / 4); J2[0] = Math.cos(q.sa) * k; J2[1] = Math.min(0, Math.sin(q.sa) * k * 0.7); }
    const b = (now - q.back) / 380; if (q.back && b >= 0 && b < 1) { J2[0] += q.backDir * cam.K * 11 * (b < 0.12 ? b / 0.12 : b < 0.45 ? 1 : 1 - (b - 0.45) / 0.55); if (b < 0.45) J2[0] += Math.floor(now / 33) & 1; } return J2;
  }
  /** one art pixel of light round a figure */
  function edge({ s, x, y }, c) { for (const [i, j] of RIM) main.blit(s, x - s.ox + i, y - s.oy + j, { flat: c }); }
  const RIM = [[-1, 0], [1, 0], [0, -1], [0, 1]];
  /** let go: the body is drawn out along the way it flies, in flat tones, and frays into strands of different length */
  function stretch({ s, x, y, q, f }, K) {
    const v = Math.sqrt(f.vx * f.vx + f.vy * f.vy); if (v < 4) return; const ko = f.hp <= 0, C = heat(q.flyEl), ux = f.vx / v, uy = f.vy / v, left = Math.min(1, q.fly / (q.fly0 * 0.6)), L = Math.min(ko ? 104 : 58, v * (ko ? 7 : 4.4)) * K * left, X0 = x - s.ox, Y0 = y - s.oy, d0 = main.d, W = main.w, H = main.h, seed = T >> 1;
    for (let k = 0; k < 64; k++) STRAND[k] = L * (0.22 + 0.78 * hash(k * 7 + seed) * hash(k * 3 + 5)) * (k % 9 ? 1 : 1.5); // one length for every two rows across the way it flies
    for (let d = Math.ceil(L * 1.4), by = Math.max(2, Math.round(3 * K)); d > 0; d -= by) {
      const ox = Math.round(X0 - ux * d), oy = Math.round(Y0 - uy * d), t = d / L; for (let b = 0; b < s.h; b++) { const Y = oy + b; if (Y < 0 || Y >= H) continue; for (let a = 0, i = b * s.w; a < s.w; a++, i++) { if (!s.d[i]) continue; const n = STRAND[(((a - ux * d) * uy - (b - uy * d) * ux) >> 1) & 63]; if (d > n) continue; const X = ox + a; if (X >= 0 && X < W) d0[Y * W + X] = d > n * 0.72 ? C[2] : t < 0.16 ? WHITE : t < 0.42 ? C[4] : C[3]; } }
    }
  }
  const STRAND = new Float32Array(64);
  function person(e, c, i, now, still) {
    const { s, q, f, x, y } = e, J = q.J, K = c.K, fxs = f.fx, look = q.look, n = Math.floor(T / 4), P = (p, dx = 0, dy = 0) => [Math.round((p.x - q.px) * K) + x + dx, Math.round((p.y - q.py) * K) + y + dy], lit = q.lit > now;
    const tr = idx(look.palette.accent); for (const o of q.trail) if (o.t > 1 && o.K === K) main.blit(o, Math.round(o.x * K + c.ox) - o.ox, Math.round(o.y * K + c.oy) - o.oy, { flat: o.t < 5 ? tone(tr, 1) : tr, k: o.t < 4 ? 9 : o.t < 8 ? 6 : 3 });
    if (q.fly > 0 && !still && s.w) stretch(e, K);
    for (const [gx, gy, R, col, a] of s.glows || []) main.oval(x + gx, y + gy, R, R, col, Math.max(2, Math.round(a * 7)));
    if (fxs.burn > 0) for (const [k, p] of [J.neck, J.shB, J.head, J.knA].entries()) { const [u, v] = P(p); tongue(main, u, v + 6, 17 * K, (30 + k * 5) * K, n + k * 7, k + i * 9); }
    if (fxs.frozen > 0) iceBlock(J, P, K, false, i);
    const rim = moments.rim(i, now) || (q.rim > now && (held || q.rim - now > 60) ? q.rimC : 0); if (rim) edge(e, rim);
    if (q.smear) blade(q.smear, x, y, f.face);
    main.blit(s, x - s.ox, y - s.oy, lit ? { map: q.white && flashes ? MAP.white : MAP.lift } : fxs.frozen > 0 ? { map: MAP.frozen } : undefined);
    if (!lit && !(fxs.frozen > 0)) { if (fxs.chill > 0) { const h = s.oy - Math.round(34 * K); main.blit(s, x - s.ox, y - s.oy, { map: MAP.frozen, y0: Math.max(0, h) }); main.blit(s, x - s.ox, y - s.oy, { map: MAP.frozen, k: 8, y0: Math.max(0, h - 5), y1: Math.max(0, h) }); } else if (fxs.wet > 0) main.blit(s, x - s.ox, y - s.oy, { map: MAP.wet }); }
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
    prepare(i) { if (i !== undefined) stage.set(i); while (stage.warm(cam.arts)); if (cam.tight) while (stage.warm([cam.tight])); },
    reset(s) { for (const q of [...V, ...G]) { q.key = q.act = ''; if (q.aura) q.aura.key = ''; q.trail.length = 0; q.cloth.reset(); q.mem.hurt = q.mem.low = q.mem.squash = 0; q.sx = q.sy = undefined; q.mv = null; q.fly = q.lit = q.rim = q.back = q.shiver = 0; q.wait = 0; q.told = ''; } sprites.clear(); fx.reset(); cam.reset(); imp.reset(); staging.reset(); coming.length = 0; moments.reset(); shade = hush = 0; held = false; G0 = null; pend = 0; koT = -1; seenEv = null; renderer.timeScale = 1; if (s) stage.set(s.stage); },
    worldToScreen: (x, y) => cam.toScreen(x, y), screenToWorld: (x, y) => cam.toWorld(x, y),
    setInsets(o = {}) { Object.assign(cam.insets, { top: 0, right: 0, bottom: 0, left: 0 }, o); },
    setQuality(n) { quality = n; fx.setDensity([0.4, 0.75, 1][n] ?? 1); },
    /** flashes: false = no inverted picture, no white bodies, no darkened stage on contact. motion: false = no shake, zoom, slide, speed lines. numbers: false = no damage numbers */
    setComfort(o = {}) { if (o.flashes !== undefined) flashes = !!o.flashes; if (o.motion !== undefined) motion = !!o.motion; if (o.numbers !== undefined) imp.numbers = !!o.numbers; },
    /** something the simulation does not know has happened. Unknown names do nothing */
    moment(name, data) { moments.call(name, data, clockNow(), (i) => OWN[kinds[i]] || 'body'); },
  };
  void NOFX; void HALF; void char;
  looksReady.then(() => { thumbs.clear(); for (const q of [...V, ...G]) q.key = ''; }); resize(); return renderer;
}
