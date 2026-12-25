// The figure: pose -> joints -> flat-cloth martial artist with one ink contour.
//
// A look module may also set (all optional, on top of the contract):
//   body: { legs:'cloth', top:'cloth2', sleeve:0..1, sleeveColor, shoes:'dark'|null, sash:colour|null, loose:1.0, wraps:colour|null, hair:colour|null, style }
//         tells the base body what to paint; colours are palette keys or '#hex'. legs/top may be 'skin' for bare.
//         style: 'crop' (default) 'shaved' 'swept' 'parted' 'tied', or your own closed outline [[x, y], ...] in head units
//         (origin at the head centre, 1 = head radius, x forward, y down). No hair colour = no hair: draw it in garment().
//   build.neck  neck length in rig units (default 5); build.head is the head radius in px at scale 1.
//   hair(g, at, J, f, t, L)   draw your own hair in head units: at(x, y) -> world [x, y]. Runs right after the head.
//   back(g, J, f, t, L)   clothing BEHIND the body (capes, a water skin, far coat tail).  garment() is drawn over it.
//   aura(g, J, f, t, L)   drawn straight on the stage after the figure, outside the ink contour.
// Paint clothes in flat mid-tones: figure.js snaps the finished figure to the pixel grid, shades every flat region by its form,
// stamps the face and adds one contour round everything. glow() inside garment/back is moved behind the figure automatically.
import { TAU, clamp01, noise, hash } from './draw.js';
import { shade, idx, POS } from './palette.js';
import { POSES, poseOf } from './poses.js';
import { moveDef } from '../sim/engine.js';

const D2R = Math.PI / 180;
const THIGH = 25, SHIN = 25, SPINE = 28, UARM = 16, FARM = 16, NECK = 5;

// ───────── looks ─────────
const LOOKS = {};
export function registerLook(mod) { const m = mod && mod.default ? mod.default : mod; if (m && m.id) { LOOKS[m.id] = m; m._compiled = undefined; } }
const FALL = { earth: ['#e9c08f', '#a8652b', '#6b4522', '#2b2723', '#e0a63a', '#ffb347'], water: ['#e8c3a4', '#2f5f9e', '#e9eef0', '#1c2c4c', '#7fd0e0', '#8fe6ff'], fire: ['#f0c39d', '#cf3a22', '#f1e2c0', '#3a1a1c', '#ffb12e', '#ff8a2a'], air: ['#ecd0b8', '#9c8fc4', '#dfe3e6', '#43405e', '#f3f0ff', '#d9e8ff'] };
const plain = (id) => { const c = FALL[id] || FALL.earth; return { id, palette: { skin: c[0], cloth: c[1], cloth2: c[2], dark: c[3], accent: c[4], glow: c[5] }, build: { earth: { scale: 1.04, limb: 10.6, torso: 19, head: 9.4, neck: 4 }, water: { scale: 1.03, limb: 9, torso: 15, head: 9, neck: 6.5 }, fire: { scale: 1.01, limb: 8.4, torso: 14, head: 9, neck: 6 }, air: { scale: 0.98, limb: 7.8, torso: 12.5, head: 9.2, neck: 6.5 } }[id] || { scale: 1, limb: 9, torso: 15, head: 9.5 }, poses: {}, body: { hair: 'dark', sash: 'accent', style: { earth: 'shaved', water: 'parted', fire: 'swept', air: 'tied' }[id] }, objects: {}, _plain: 1 }; };
export function lookOf(kind) { return LOOKS[kind] || (LOOKS[kind] = plain(kind)); }

// ───────── numeric poses ─────────
// index: 0 hx 1 hy 2 lean 3 head 4 rot 5 tw 6 bow 7 sq 8 fAx 9 fAy 10 fBx 11 fBy 12 kA 13 kB 14 pitchA 15 wA 16 pitchB 17 wB 18 uA 19 lA 20 uB 21 lB
const N = 22, ANG = [18, 19, 20, 21];
const P2 = (x, y) => { const p = [x, y]; p.x = x; p.y = y; return p; };
const set = (p, x, y) => { p[0] = p.x = x; p[1] = p.y = y; };
/** two-bone IK in y-up space. bend +1 puts the middle joint clockwise of the line (down / behind for arms). Returns [upper, lower] angles */
export function ik(ax, ay, tx, ty, l1, l2, bend) {
  let dx = tx - ax, dy = ty - ay, d = Math.sqrt(dx * dx + dy * dy) || 1e-6; const m = (l1 + l2) * 0.998, mn = Math.abs(l1 - l2) + 3;
  if (d > m) { dx *= m / d; dy *= m / d; d = m; } else if (d < mn) d = mn;
  const c = (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), base = Math.atan2(dy, dx), a = base - bend * Math.acos(c < -1 ? -1 : c > 1 ? 1 : c);
  const ex = Math.cos(a) * l1, ey = Math.sin(a) * l1, r = Math.sqrt(dx * dx + dy * dy) || 1; return [a, Math.atan2((dy / r) * d - ey, (dx / r) * d - ex)];
}
const shoulderBase = (hx, hy, lean, bow) => { const a = (lean - bow * 0.5) * D2R, b = (lean + bow * 0.5) * D2R, h = SPINE / 2; return [hx + Math.sin(a) * h + Math.sin(b) * h, hy + Math.cos(a) * h + Math.cos(b) * h, b]; };
function shoulders(hx, hy, lean, bow, tw, w) { // lead and rear shoulder in rig units, drop = shoulders hang a little below the neck root
  const [cx, cy, b] = shoulderBase(hx, hy, lean, bow), o = Math.cos(tw * Math.PI) * w, nx = Math.cos(b), ny = -Math.sin(b); return [cx + nx * o, cy + ny * o - 1.5, cx - nx * o, cy - ny * o - 1.5, cx, cy, b];
}
const SHW = 6.4;
function compile(look, name) {
  const cache = look._compiled || (Object.defineProperty(look, '_compiled', { value: {}, writable: true, configurable: true }), look._compiled); if (cache[name]) return cache[name];
  const s = { ...POSES.stand, ...((look.poses && look.poses.stand) || {}), rot: 0, turns: 0, bow: 0, sq: 0 }, q = poseOf(look, name), p = { ...s, eA: undefined, eB: undefined, kA: undefined, kB: undefined, aA: undefined, aB: undefined, ...q };
  const v = new Float64Array(N); v.name = name; v.turns = q.turns || 0; v.gA = p.gA || 'open'; v.gB = p.gB || 'open';
  v[0] = p.hip[0]; v[1] = p.hip[1]; v[2] = p.lean || 0; v[3] = p.head || 0; v[4] = p.rot || 0; v[5] = p.tw || 0; v[6] = p.bow || 0; v[7] = p.sq || 0; v[8] = p.fA[0]; v[9] = p.fA[1]; v[10] = p.fB[0]; v[11] = p.fB[1];
  v[12] = p.kA ?? 1; v[13] = p.kB ?? 1; v[14] = p.aA ?? 0; v[15] = p.aA === undefined ? 0 : 1; v[16] = p.aB ?? 0; v[17] = p.aB === undefined ? 0 : 1;
  const S = shoulders(v[0], v[1], v[2], v[6], v[5], SHW), a = ik(S[0], S[1], p.hA[0], p.hA[1], UARM, FARM, p.eA ?? 1), b = ik(S[2], S[3], p.hB[0], p.hB[1], UARM, FARM, p.eB ?? 1);
  v[18] = a[0]; v[19] = a[1]; v[20] = b[0]; v[21] = b[1]; return (cache[name] = v);
}
const wrapPi = (a) => { while (a > Math.PI) a -= TAU; while (a < -Math.PI) a += TAU; return a; };
const wrap180 = (a) => { a %= 360; return a > 180 ? a - 360 : a < -180 ? a + 360 : a; };
/** out = a + (b - a) * k, per body part: feet never pull back or overshoot, and lift a little when they travel */
function blend(out, a, b, kHip, kTorso, kArm, kFoot) {
  out[0] = a[0] + (b[0] - a[0]) * kHip; out[1] = a[1] + (b[1] - a[1]) * kHip;
  for (const i of [2, 3, 5, 6, 7]) out[i] = a[i] + (b[i] - a[i]) * kTorso;
  const ra = wrap180(a[4]); out[4] = ra + (b[4] - ra) * kTorso;
  const kf = clamp01(kFoot);
  for (let i = 8; i < 18; i++) out[i] = a[i] + (b[i] - a[i]) * kf;
  if (a[9] < 1 && b[9] < 1) out[9] += Math.sin(kf * Math.PI) * Math.min(5, Math.abs(b[8] - a[8]) * 0.22);
  if (a[11] < 1 && b[11] < 1) out[11] += Math.sin(kf * Math.PI) * Math.min(5, Math.abs(b[10] - a[10]) * 0.22);
  if (a[15] !== b[15]) { out[14] = a[15] ? a[14] : b[14]; out[16 - 0] = out[16]; } if (a[17] !== b[17]) out[16] = a[17] ? a[16] : b[16];
  for (const i of ANG) out[i] = a[i] + wrapPi(b[i] - a[i]) * kArm;
  const g = kArm > 0.5 ? b : a; out.gA = g.gA; out.gB = g.gB; return out;
}
const fresh = () => { const v = new Float64Array(N); v.gA = v.gB = 'open'; return v; };
const T1 = fresh(), T2 = fresh();

const io = (u) => (u < 0.5 ? 4 * u * u * u : 1 - Math.pow(-2 * u + 2, 3) / 2), outE = (u) => 1 - (1 - u) * (1 - u) * (1 - u);
function ease(name, u, gap) {
  if (u >= 1) return 1; if (u <= 0) return 0;
  switch (name) {
    case 'cut': return 0; case 'lin': return u; case 'in': return u * u; case 'out': return outE(u); case 'io': return io(u); case 'over': { const q = u - 1; return 1 + q * q * (2.4 * q + 1.4); }
    default: { const n = Math.min(3, gap * 0.6), h = 1 - n / gap; if (u < h) return -0.09 * outE(u / h); const w = (u - h) / (1 - h); return -0.09 + 1.09 * w * w * (1.6 - 0.6 * w); } // snap
  }
}
function pickEase(keys, i, m) {
  const k = keys[i + 1], e = k[2]; if (typeof e === 'string') return e;
  const gap = k[0] - keys[i][0], st = m.startup || 0, strike = m.cat === 'strike' || m.cat === 'element' || m.cat === 'super';
  if (strike && k[0] >= st - 1 && k[0] <= st + 2) return gap > 3 ? 'snap' : 'in'; if (i === keys.length - 2 && k[0] > st) return 'io'; return gap <= 3 ? 'lin' : 'out';
}
const autoAnim = (m) => m._auto || (m._auto = m.cat === 'move' ? [[0, 'crouch'], [Math.max(2, m.startup), 'dash'], [m.total, 'stand']]
  : m.cat === 'guard' ? [[0, 'stand'], [Math.max(2, m.startup), 'guardHigh'], [m.total, 'stand']]
  : m.cat === 'super' ? [[0, 'gather'], [m.startup * 0.6, 'charge'], [m.startup, 'castWide'], [m.startup + m.active + 4, 'castWide'], [m.total, 'stand']]
  : m.cat === 'element' ? [[0, 'gather'], [m.startup * 0.6, 'windup'], [m.startup, 'castForward'], [m.startup + m.active + 4, 'castForward'], [m.total, 'stand']]
  : [[0, 'chamber'], [m.startup, 'cross'], [m.startup + m.active + 2, 'cross'], [m.total, 'stand']]);
/** numeric pose of a move at (fractional) tick t */
export function animAt(look, f, t, out) {
  const m = moveDef(f, f.m); if (!m) return copy(out, compile(look, 'stand'));
  let keys; try { keys = typeof m.anim === 'function' ? m.anim(f) : m.anim; } catch { keys = null; }
  if (!keys || !keys.length) keys = autoAnim(m);
  const n = keys.length; let i = 0; while (i < n - 1 && keys[i + 1][0] <= t) i++;
  const A = compile(look, keys[i][1]);
  if (i === n - 1) copy(out, A);
  else {
    const B = compile(look, keys[i + 1][1]), t0 = keys[i][0], gap = keys[i + 1][0] - t0 || 1, e = pickEase(keys, i, m), at = (d) => ease(e, (t + d - t0) / gap, gap);
    blend(out, A, B, at(1.2), at(0.5), at(0), at(0.3));
    if (A.turns && B) out[4] += 360 * A.turns * clamp01((t - t0) / gap);
  }
  if (i > 0 && t - keys[i][0] < 3.5) { // settle just past the pose after a snap
    const e = pickEase(keys, i - 1, m); if (e === 'snap' || e === 'in' || e === 'over') { const Z = compile(look, keys[i - 1][1]), k = 0.075 * Math.sin(((t - keys[i][0]) / 3.5) * Math.PI); for (const j of [0, 1, 2]) out[j] += (A[j] - Z[j]) * k; for (const j of ANG) out[j] += wrapPi(A[j] - Z[j]) * k; }
  }
  return out;
}
function copy(out, a) { for (let i = 0; i < N; i++) out[i] = a[i]; out.gA = a.gA; out.gB = a.gB; return out; }
const between = (out, look, a, b, k) => blend(out, compile(look, a), compile(look, b), k, k, k, k);

/**
 * The pose for any fighter state. Pure apart from `mem` (may be null): remembers guard height and landings for the live view.
 * t is the state clock with the fraction added; T is the idle clock in ticks.
 */
export function poseFor(f, look, t, T, mem, out, foe) {
  const dead = f.hp <= 0;
  if (f.fx && f.fx.frozen > 0 && f.st !== 'move' && f.st !== 'hit') T = 0;
  switch (f.st) {
    case 'move': animAt(look, f, t, out); break;
    case 'hit': {
      if (!f.ground) {
        const k = clamp01(t / 5); if (f.tumble || f.kd || dead) { between(out, look, 'hurtAir', 'tumble', clamp01((f.vy + 6) / 12)); if (Math.abs(f.vx) > 8 || dead) out[4] -= t * (dead ? 9 : 7); } else between(out, look, 'hurtHigh', 'hurtAir', k * 0.55);
      } else {
        const low = mem ? mem.hurt : f.combo % 2; const nm = low === 1 ? 'hurtGut' : low === 2 ? 'hurtLow' : 'hurtHigh', len = t + f.stun, u = clamp01((t - 4) / Math.max(6, len - 4));
        if (u <= 0) { copy(out, compile(look, nm)); const j = Math.max(0, 1 - t / 4) * 0.25, S = compile(look, 'stand'); for (const i of [0, 2, 3]) out[i] += (out[i] - S[i]) * j; } else between(out, look, nm, 'stand', io(u) * 0.85);
      } break;
    }
    case 'block': { const nm = mem && mem.low ? 'guardLow' : 'guardHigh'; copy(out, compile(look, nm)); const j = Math.exp(-t * 0.35); out[0] -= 5 * j; out[2] -= 9 * j; break; }
    case 'down': dead || t < 7 ? (t < 3 ? between(out, look, 'tumble', 'lying', clamp01(t / 3)) : copy(out, compile(look, 'lying'))) : t < 12 ? between(out, look, 'lying', 'getup', io((t - 7) / 5)) : between(out, look, 'getup', 'stand', io(clamp01((t - 12) / 6))); if (t < 3 && !dead) out[4] *= 1 - t / 3; break;
    case 'held': copy(out, compile(look, 'held')); out[2] += Math.sin(T * 0.8) * 2; break;
    default: {
      if (!f.ground) { const v = f.vy; if (v < -2) between(out, look, 'rise', 'apex', clamp01((v + 7) / 5)); else between(out, look, 'apex', 'fall', clamp01((v + 2) / 5)); } else copy(out, compile(look, 'stand'));
    }
  }
  const calm = f.st === 'idle' && f.ground ? 1 : f.st === 'move' ? 0.35 : 0;
  if (calm) { const b = Math.sin((T * TAU) / 112 + (f.i || 0) * 1.7) * calm; out[1] += b * 0.75; out[2] += b * 0.9; out[18] += b * 0.035; out[19] += b * 0.02; out[20] -= b * 0.03; out[21] += Math.sin((T * TAU) / 112 - 0.7) * calm * 0.03; if (foe && calm === 1) out[3] += Math.max(-16, Math.min(16, Math.atan2(foe.y - f.y, Math.abs(foe.x - f.x) + 60) * 40)); }
  return out;
}
/** ease from the last shown pose when the state changes under us, so nothing teleports */
export function crossfade(out, from, k) { if (k >= 1) return out; const keep = out[4]; copy(T1, out); blend(out, from, T1, k, k, k, k); out[4] = Math.abs(wrap180(from[4]) - keep) > 100 ? keep : out[4]; return out; }
export const newPose = fresh;
export const copyPose = copy;

// ───────── joints ─────────
const NAMES = ['hip', 'neck', 'head', 'shA', 'shB', 'elA', 'elB', 'haA', 'haB', 'knA', 'knB', 'ftA', 'ftB', 'chest', 'hpA', 'hpB', 'heA', 'heB', 'toA', 'toB', 'crown', 'belly'];
export function newJoints() { const J = {}; for (const n of NAMES) J[n] = P2(0, 0); J.w = { limb: 9, torso: 15, head: 9.5 }; return J; }
/** numeric pose -> world joints */
export function solve(v, look, x, y, face, J, squash = 0) {
  const B = look.build || {}, s = B.scale || 1, sq = 1 - 0.2 * Math.min(1, v[7] + squash); J.s = s; J.face = face; J.w.limb = (B.limb || 9) * s; J.w.torso = (B.torso || 15) * s; J.w.head = (B.head || 9.5) * s; J.gA = v.gA; J.gB = v.gB;
  const hx = v[0], hy = v[1], rot = v[4] * D2R, cr = Math.cos(rot), sr = Math.sin(rot), air = v[9] > 3 && v[11] > 3;
  const put = (p, ux, uy) => { const dx = ux - hx, dy = uy - hy, rx = dx * cr + dy * sr, ry = -dx * sr + dy * cr; set(p, x + face * (hx + rx) * s * (2 - sq) ** 0.5, y - (hy + ry) * s * sq); };
  const S = shoulders(hx, hy, v[2], v[6], v[5], SHW), hl = Math.cos(v[2] * D2R * 0.5) * 2.6; put(J.hip, hx, hy); put(J.neck, S[4], S[5]); put(J.shA, S[0], S[1]); put(J.shB, S[2], S[3]); put(J.hpA, hx + hl, hy); put(J.hpB, hx - hl, hy);
  const la = (v[2] - v[6] * 0.5) * D2R; put(J.belly, hx + Math.sin(la) * SPINE * 0.42, hy + Math.cos(la) * SPINE * 0.42); put(J.chest, hx + (S[4] - hx) * 0.72, hy + (S[5] - hy) * 0.72);
  const ha = S[6] * 0.75 + v[3] * D2R, hr = (B.head || 9.5) * 0.8, nk = B.neck ?? NECK, nx = S[4] + Math.sin(S[6]) * nk + Math.sin(ha) * hr, ny = S[5] + Math.cos(S[6]) * nk + Math.cos(ha) * hr; put(J.head, nx + 1.2, ny); put(J.crown, nx + Math.sin(ha) * hr, ny + Math.cos(ha) * hr); J.headA = (ha + rot) * face; J.lean = (v[2] * D2R + rot) * face; J.rot = rot * face;
  arm(S[0], S[1], v[18], v[19], J.elA, J.haA); arm(S[2], S[3], v[20], v[21], J.elB, J.haB);
  leg(hx + hl, v[8], v[9], v[12], v[14], v[15], J.knA, J.ftA, J.heA, J.toA); leg(hx - hl, v[10], v[11], v[13], v[16], v[17], J.knB, J.ftB, J.heB, J.toB); J.air = air ? 1 : 0;
  return J;
  function arm(ax, ay, u, l, E, H) { const ex = ax + Math.cos(u) * UARM, ey = ay + Math.sin(u) * UARM; put(E, ex, ey); put(H, ex + Math.cos(l) * FARM, ey + Math.sin(l) * FARM); }
  function leg(ax, fx, fy, bend, pitch, w, K, F, He, To) {
    const up = clamp01((fy - 5) / 9), ty = fy + 4.4 * (1 - up), [a, b] = ik(ax, hy, fx, ty, THIGH, SHIN, -bend), kx = ax + Math.cos(a) * THIGH, ky = hy + Math.sin(a) * THIGH, ex = kx + Math.cos(b) * SHIN, ey = ky + Math.sin(b) * SHIN;
    put(K, kx, ky); put(F, ex, ey);
    const low = fy < 0.4 ? 0 : fx < hx ? -Math.min(50, fy * 13) : Math.min(26, fy * 5), auto = low * (1 - up) + (wrap180((b / D2R) + 66)) * up, q = (auto * (1 - w) + pitch * w) * D2R, c = Math.cos(q), n = Math.sin(q), dy = -4.4; // sole sits 4.4 under the ankle
    put(To, ex + c * 9.4 - n * dy, Math.max(ey + n * 9.4 + c * dy, fy < 6 ? 0.2 : -99)); put(He, ex - c * 3.6 - n * dy, Math.max(ey - n * 3.6 + c * dy, fy < 6 ? 0.2 : -99));
  }
}

// ───────── cloth ─────────
/** verlet chain; opts: { at:[x,y], n, len, wind (multiplier, default 1), grav, damp, stiff 0..1, dir:[x,y] rest direction, to:[x,y] pins the far end } */
class Chain {
  constructor(o) { const n = this.n = Math.max(2, o.n || 7), l = o.len || 8, d = o.dir || [0, 1]; this.l = l; this.p = []; this.q = []; this.r = []; for (let i = 0; i < n; i++) { const x = o.at[0] + d[0] * l * i, y = o.at[1] + d[1] * l * i; this.p.push(P2(x, y)); this.q.push([x, y]); this.r.push(P2(x, y)); } this.ax = o.at[0]; this.ay = o.at[1]; this.seen = 0; }
  step(o, wx, wy, floor, tick) {
    const { p, q, n } = this, L = o.len || this.l, G = o.grav ?? 0.3, D = o.damp ?? 0.9, W = o.wind ?? 1, st = o.stiff || 0, rd = o.dir; this.l = L;
    if ((p[0].x - this.ax) ** 2 + (p[0].y - this.ay) ** 2 > 14000) { const dx = this.ax - p[0].x, dy = this.ay - p[0].y; for (let i = 0; i < n; i++) { set(p[i], p[i].x + dx, p[i].y + dy); q[i][0] += dx; q[i][1] += dy; } }
    set(p[0], this.ax, this.ay); q[0][0] = this.ax; q[0][1] = this.ay;
    for (let i = 1; i < n; i++) {
      const a = p[i], b = q[i], fl = noise(i * 0.35 - tick * 0.07, this.ay * 0.01, 0) * 0.9 + 0.45; let vx = (a.x - b[0]) * D, vy = (a.y - b[1]) * D; const sp = vx * vx + vy * vy; if (sp > 400) { const k = 20 / Math.sqrt(sp); vx *= k; vy *= k; }
      b[0] = a.x; b[1] = a.y; set(a, a.x + vx + wx * W * fl, a.y + vy + G + wy * W * (fl - 0.45) + (Math.abs(wx) * W * (hash(i + (tick >> 3)) - 0.5)) * 0.4);
      if (st && rd) set(a, a.x + (p[i - 1].x + rd[0] * L - a.x) * st, a.y + (p[i - 1].y + rd[1] * L - a.y) * st);
      if (a.y > floor) { set(a, a.x - (a.x - b[0]) * 0.6, floor); }
    }
    for (let k = 0; k < 4; k++) {
      if (o.to) set(p[n - 1], o.to[0], o.to[1]);
      for (let i = 1; i < n; i++) { const a = p[i - 1], b = p[i]; let dx = b.x - a.x, dy = b.y - a.y; const d = Math.sqrt(dx * dx + dy * dy) || 1e-4, e = (d - L) / d; dx *= e; dy *= e; if (i === 1) set(b, b.x - dx, b.y - dy); else { set(a, a.x + dx / 2, a.y + dy / 2); set(b, b.x - dx / 2, b.y - dy / 2); } if (b.y > floor) set(b, b.x, floor); }
    }
  }
  /** drawn points: the simulated chain slid onto the anchor of this very frame */
  view(at) { const dx = at[0] - this.p[0].x, dy = at[1] - this.p[0].y; for (let i = 0; i < this.n; i++) { const k = 1 - (i / (this.n - 1)) * 0.55; set(this.r[i], this.p[i].x + dx * k, this.p[i].y + dy * k); } return this.r; }
}
export function createCloth() {
  const C = {}; let tick = 0;
  const L = (name, o = {}) => { const at = o.at ? [o.at.x ?? o.at[0], o.at.y ?? o.at[1]] : [0, 0]; o.at = at; let c = C[name]; if (!c || c.n !== Math.max(2, o.n || 7)) c = C[name] = new Chain(o); c.o = o; c.ax = at[0]; c.ay = at[1]; c.seen = tick; return c.view(at); };
  return { L, step(dx, dy, wx, wy, floor) { tick++; for (const k in C) { const c = C[k]; if (tick - c.seen > 240) { delete C[k]; continue; } c.ax += dx; c.ay += dy; c.step(c.o, wx, wy, floor, tick); } }, reset() { for (const k in C) delete C[k]; } };
}
/** cloth for ghosts, thumbnails and portraits: no memory, just a believable hang with sway */
export function stillCloth(T, vx, vy, face, floor = 1e9) {
  return (name, o = {}) => {
    const n = Math.max(2, o.n || 7), l = o.len || 8, W = o.wind ?? 1, at = o.at || [0, 0], out = []; let x = at.x ?? at[0], y = at.y ?? at[1], d = o.dir || [0, 1]; const h = name.length * 1.7; out.push(P2(x, y));
    for (let i = 1; i < n; i++) { const u = i / (n - 1), pull = o.stiff ? o.stiff : 0; let dx = -vx * 0.09 - face * 0.24 * W + Math.sin(T * 0.045 + h - u * 2.6) * 0.2 * W + d[0] * (1 - u * 0.6) + d[0] * pull, dy = 1 - vy * 0.07 + d[1] * 0.2; const q = Math.sqrt(dx * dx + dy * dy) || 1; x += (dx / q) * l; y += (dy / q) * l; if (y > floor) y = floor; out.push(P2(x, y)); }
    if (o.to) { const ex = (o.to.x ?? o.to[0]) - x, ey = (o.to.y ?? o.to[1]) - y; for (let i = 1; i < n; i++) { const u = i / (n - 1); set(out[i], out[i].x + ex * u, out[i].y + ey * u); } }
    return out;
  };
}

// ───────── drawing the body ─────────
/** one muscle: adds a closed subpath from a to b with half widths r0 -> rm (at u) -> r1 */
function seg(g, a, b, r0, rm, r1, u = 0.4, round0 = true) {
  let dx = b.x - a.x, dy = b.y - a.y; const l = Math.sqrt(dx * dx + dy * dy) || 1; dx /= l; dy /= l; const nx = -dy, ny = dx, mx = a.x + dx * l * u, my = a.y + dy * l * u, an = Math.atan2(dy, dx), k = rm * 2 - (r0 * (1 - u) + r1 * u);
  g.moveTo(a.x + nx * r0, a.y + ny * r0); g.quadraticCurveTo(mx + nx * k, my + ny * k, b.x + nx * r1, b.y + ny * r1); g.arc(b.x, b.y, r1, an + Math.PI / 2, an - Math.PI / 2, true);
  g.quadraticCurveTo(mx - nx * k, my - ny * k, a.x - nx * r0, a.y - ny * r0); if (round0) g.arc(a.x, a.y, r0, an - Math.PI / 2, an - Math.PI * 1.5, true); g.closePath();
}
/** the line between two parts of a figure is a dark tone of the part itself; only the outer contour is ink */
const LINES = new Map(), lineOf = (c) => { let v = LINES.get(c); if (!v) { v = POS[idx(c)] > 1 ? shade(c, -2) : '#120d1a'; if (LINES.size > 400) LINES.clear(); LINES.set(c, v); } return v; };
const inkFill = (g, c, iw) => { g.strokeStyle = lineOf(c); g.lineWidth = iw; g.lineJoin = 'round'; g.stroke(); g.fillStyle = c; g.fill(); };
const lerpP = (a, b, u, o) => { set(o, a.x + (b.x - a.x) * u, a.y + (b.y - a.y) * u); return o; };
const Q1 = P2(0, 0), Q2 = P2(0, 0), Q3 = P2(0, 0);

function hand(g, el, ha, shape, r, face, col, iw) {
  const a = Math.atan2(ha.y - el.y, ha.x - el.x), c0 = Math.cos(a), s0 = Math.sin(a), up = c0 * face >= -0.2 ? 1 : -1; // `up` flips the thumb side
  let c = c0, s = s0; if (shape === 'palm') { const b = a - face * up * 1.12; c = Math.cos(b); s = Math.sin(b); }
  const o = -face * up, pt = (x, y) => [ha.x + c * x * r - s * y * r * o, ha.y + s * x * r + c * y * r * o]; let P;
  if (shape === 'fist') P = [[-0.5, 0.75], [0.6, 1.05], [1.45, 0.8], [1.6, -0.1], [1.35, -0.85], [0.3, -0.95], [-0.5, -0.7]];
  else if (shape === 'palm') P = [[-0.9, 0.35], [-0.2, 0.95], [1.3, 0.75], [2.6, 0.5], [2.7, 0.05], [1.2, -0.35], [0.5, -1.15], [0.05, -1.0], [-0.7, -0.75]];
  else if (shape === 'spear') P = [[-0.5, 0.7], [0.8, 0.75], [3.0, 0.1], [3.0, -0.15], [0.9, -0.6], [-0.5, -0.65]];
  else if (shape === 'claw') P = [[-0.5, 0.7], [0.9, 1.05], [2.1, 1.0], [2.2, 0.45], [1.45, 0.35], [2.2, -0.15], [2.0, -0.6], [1.0, -0.5], [0.7, -1.15], [0.2, -1.0], [-0.5, -0.7]];
  else P = [[-0.5, 0.7], [0.7, 0.95], [2.3, 0.45], [2.45, 0.02], [1.3, -0.3], [0.95, -1.0], [0.5, -1.05], [-0.4, -0.7]];
  g.beginPath(); P.forEach((q, i) => { const w = pt(q[0], q[1]); i ? g.lineTo(w[0], w[1]) : g.moveTo(w[0], w[1]); }); g.closePath(); inkFill(g, col, iw);
  if (shape === 'fist') { const p1 = pt(1.5, 0.15), p2 = pt(0.35, 0.2); g.strokeStyle = shade(col, -1); g.lineWidth = iw * 0.9; g.beginPath(); g.moveTo(p1[0], p1[1]); g.lineTo(p2[0], p2[1]); g.stroke(); }
}
function foot(g, kn, ft, he, to, r, col, iw) {
  let nx = ft.x - (he.x * 0.62 + to.x * 0.38), ny = ft.y - (he.y * 0.62 + to.y * 0.38); const l = Math.sqrt(nx * nx + ny * ny) || 1; nx /= l; ny /= l; const dx = to.x - he.x, dy = to.y - he.y;
  g.beginPath(); g.moveTo(he.x, he.y); g.lineTo(to.x, to.y); g.quadraticCurveTo(to.x + nx * r * 1.0 + dx * 0.05, to.y + ny * r * 1.0 + dy * 0.05, to.x - dx * 0.22 + nx * r * 1.25, to.y - dy * 0.22 + ny * r * 1.25); g.lineTo(ft.x + dx * 0.12 + nx * r * 0.7, ft.y + dy * 0.12 + ny * r * 0.7); g.lineTo(ft.x - dx * 0.24 + nx * r * 0.6, ft.y - dy * 0.24 + ny * r * 0.6); g.quadraticCurveTo(he.x - dx * 0.1 + nx * r * 0.5, he.y - dy * 0.1 + ny * r * 0.5, he.x, he.y); g.closePath(); inkFill(g, col, iw);
}
const HEAD = [[0.9, -0.42], [0.86, -0.12], [1.1, 0.16], [0.92, 0.28], [0.95, 0.5], [0.84, 0.9], [0.46, 1.06], [-0.12, 0.8], [-0.5, 0.52], [-0.92, 0.18], [-1.0, -0.38], [-0.62, -0.92], [0.04, -1.1], [0.62, -0.92]];
/** head in profile three-quarter view: brow, nose and jaw read at game size, one stroke for the eye */
function head(g, J, look, skin, iw, o) {
  const r = J.w.head * 0.8, c = Math.cos(J.headA), s = Math.sin(J.headA), F = J.face, px = (x, y) => J.head.x + x * F * r * c - y * r * s, py = (x, y) => J.head.y + x * F * r * s + y * r * c, n = HEAD.length;
  g.beginPath(); for (let i = 0; i < n; i++) { const a = HEAD[i], b = HEAD[(i + 1) % n], mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2; if (!i) { const z = HEAD[n - 1]; g.moveTo(px((z[0] + a[0]) / 2, (z[1] + a[1]) / 2), py((z[0] + a[0]) / 2, (z[1] + a[1]) / 2)); } g.quadraticCurveTo(px(a[0], a[1]), py(a[0], a[1]), px(mx, my), py(mx, my)); } g.closePath(); inkFill(g, skin, iw);
  const L = (w, ...p) => { g.lineWidth = w; g.beginPath(); p.forEach((q, i) => (i ? g.lineTo(px(q[0], q[1]), py(q[0], q[1])) : g.moveTo(px(q[0], q[1]), py(q[0], q[1])))); g.stroke(); };
  g.strokeStyle = '#120d1a'; g.lineCap = 'round';
  // ear and jaw shadow
  g.fillStyle = shade(skin, -1); g.beginPath(); g.moveTo(px(-0.5, 0.45), py(-0.5, 0.45)); g.quadraticCurveTo(px(0.1, 0.7), py(0.1, 0.7), px(0.62, 1.0), py(0.62, 1.0)); g.quadraticCurveTo(px(0.2, 1.06), py(0.2, 1.06), px(-0.2, 0.8), py(-0.2, 0.8)); g.closePath(); g.fill();
  const hurt = o && o.hurt; if (o.pix) { /* figure.js stamps the face on the grid */ } else if (hurt) { L(r * 0.13, [0.28, -0.12], [0.58, 0.04], [0.3, 0.12]); L(r * 0.12, [0.62, 0.5], [0.86, 0.46]); } else { L(r * 0.15, [0.24, -0.22], [0.66, -0.12]); L(r * 0.2, [0.42, 0.04], [0.6, 0.06]); L(r * 0.1, [0.6, 0.55], [0.86, 0.52]); }
  if (!o.pix) { g.strokeStyle = shade(skin, -2); L(r * 0.1, [-0.2, -0.02], [-0.02, 0.1], [-0.14, 0.3]); }
  if (o.hair) hairShape(g, o.style || 'crop', o.hair, skin, px, py, r, L);
  if (look.hair && o.L) { g.save(); look.hair(g, (x, y) => P2(px(x, y), py(x, y)), J, o.f, o.t, o.L); g.restore(); }
}
// Hair outlines in head units. The front edge is a real hairline: temple, sideburn, open ear, nape.
const HAIR = {
  crop: [[0.7, -0.78], [0.5, -0.6], [0.34, -0.62], [0.14, -0.34], [0.06, 0.02], [-0.06, 0.06], [-0.12, -0.2], [-0.34, -0.12], [-0.42, 0.22], [-0.62, 0.42], [-0.96, 0.24], [-1.1, -0.36], [-0.78, -0.98], [-0.1, -1.24], [0.46, -1.12]],
  swept: [[0.98, -0.5], [0.62, -0.62], [0.3, -0.5], [0.12, -0.2], [-0.06, 0.1], [-0.14, -0.2], [-0.36, -0.1], [-0.5, 0.26], [-0.84, 0.2], [-1.34, 0.12], [-1.04, -0.28], [-1.5, -0.52], [-0.98, -0.78], [-1.12, -1.28], [-0.5, -1.18], [-0.24, -1.62], [0.16, -1.24], [0.74, -1.46], [0.72, -1.06], [1.24, -0.94]],
  parted: [[0.72, -0.66], [0.56, -0.44], [0.34, -0.5], [0.18, -0.2], [0.08, 0.3], [-0.06, 0.34], [-0.12, -0.1], [-0.36, -0.02], [-0.5, 0.36], [-0.7, 0.62], [-1.1, 0.5], [-1.22, -0.1], [-0.96, -0.82], [-0.36, -1.2], [0.24, -1.16], [0.62, -0.96]],
  tied: [[0.66, -0.78], [0.42, -0.62], [0.2, -0.46], [0.08, -0.04], [0.04, 0.5], [-0.08, 0.44], [-0.14, -0.14], [-0.38, -0.08], [-0.54, 0.3], [-0.86, 0.12], [-1.04, -0.4], [-0.84, -0.94], [-0.62, -1.16], [-0.86, -1.56], [-0.48, -1.86], [-0.1, -1.6], [-0.2, -1.22], [0.3, -1.12]],
};
function hairShape(g, style, color, skin, px, py, r, L) {
  if (style === 'shaved') { // no outline of its own: a shadow of stubble over the skull
    g.fillStyle = shade(skin, -1); smooth(g, HAIR.crop, px, py); g.fill(); return;
  }
  const P = Array.isArray(style) ? style : HAIR[style] || HAIR.crop; g.fillStyle = color; smooth(g, P, px, py, style === 'swept' ? 0.22 : 0.5); g.fill();
}
/** closed path in head units. k .5 is fully rounded, less keeps the tips sharp */
function smooth(g, P, px, py, k = 0.5) {
  const n = P.length; g.beginPath();
  for (let i = 0; i < n; i++) { const z = P[(i + n - 1) % n], a = P[i], b = P[(i + 1) % n], x0 = a[0] + (z[0] - a[0]) * k, y0 = a[1] + (z[1] - a[1]) * k, x1 = a[0] + (b[0] - a[0]) * k, y1 = a[1] + (b[1] - a[1]) * k; i ? g.lineTo(px(x0, y0), py(x0, y0)) : g.moveTo(px(x0, y0), py(x0, y0)); g.quadraticCurveTo(px(a[0], a[1]), py(a[0], a[1]), px(x1, y1), py(x1, y1)); }
  g.closePath();
}
/**
 * Paint the base figure into g (world transform already set). opt: { f, t, L, flat: colour (silhouette only, no clothes), iw }
 */
export function drawBody(g, J, look, opt = {}) {
  const pal = look.palette, b = look.body || {}, W = J.w, lw = W.limb, iw = opt.iw || 1.3, col = (k, d) => { const v = k === undefined ? d : k; return v === null ? null : pal[v] || v; };
  const skin = pal.skin, legs = col(b.legs, pal.cloth), top = col(b.top, pal.cloth2), shoe = b.shoes === null ? skin : col(b.shoes, pal.dark), sleeve = b.sleeve || 0, sc = col(b.sleeveColor, top), wraps = col(b.wraps, null), loose = b.loose || 1, far = (c) => shade(c, -1), f = opt.f, t = opt.t || 0;
  g.lineJoin = 'round'; g.lineCap = 'round';
  if (look.back && !opt.bare) { g.save(); look.back(g, J, f, t, opt.L); g.restore(); }
  arm(J.shA, J.elA, J.haA, J.gA, 1); leg(J.hpA, J.knA, J.ftA, J.heA, J.toA, 1); leg(J.hpB, J.knB, J.ftB, J.heB, J.toB, 0); torso(); arm(J.shB, J.elB, J.haB, J.gB, 0);
  if (look.garment && !opt.bare) { g.save(); look.garment(g, J, f, t, opt.L); g.restore(); }

  function leg(h, k, a, he, to, isFar) {
    const c = isFar ? far(legs) : legs, sk = legs === skin; foot(g, k, a, he, to, lw * 0.42, isFar ? far(shoe) : shoe, iw);
    if (wraps) { g.beginPath(); seg(g, k, a, lw * 0.46, lw * 0.52, lw * 0.36, 0.3); inkFill(g, isFar ? far(wraps) : wraps, iw); lerpP(k, a, 0.42, Q1); g.beginPath(); seg(g, h, k, lw * 0.76, lw * 0.74 * loose, lw * 0.56 * loose, 0.4); seg(g, k, Q1, lw * 0.56 * loose, lw * 0.6 * loose, lw * 0.5 * loose, 0.5); inkFill(g, c, iw); }
    else { g.beginPath(); seg(g, h, k, lw * 0.76, lw * 0.76 * (sk ? 1 : loose), lw * 0.54 * (sk ? 1 : loose), 0.36); seg(g, k, a, lw * 0.52 * (sk ? 1 : loose), lw * 0.6 * (sk ? 1 : loose), lw * (sk ? 0.34 : 0.42), 0.34); inkFill(g, c, iw); }
  }
  function arm(s, e, h, shape, isFar) {
    const c = isFar ? far(skin) : skin, z = isFar ? far(sc) : sc; g.beginPath(); seg(g, s, e, lw * 0.52, lw * 0.52, lw * 0.4, 0.35); seg(g, e, h, lw * 0.4, lw * 0.45, lw * 0.28, 0.3); inkFill(g, c, iw); hand(g, e, h, shape, lw * 0.44, J.face, c, iw);
    if (sleeve > 0) { g.beginPath(); if (sleeve <= 0.5) seg(g, s, lerpP(s, e, sleeve * 2, Q1), lw * 0.62, lw * 0.64, lw * 0.6, 0.5); else { seg(g, s, e, lw * 0.6, lw * 0.6, lw * 0.52, 0.4); seg(g, e, lerpP(e, h, sleeve * 2 - 1, Q2), lw * 0.52, lw * 0.56, lw * 0.5, 0.5); } inkFill(g, z, iw); }
  }
  function torso() {
    const T = W.torso, C = J.neck, H = J.hip, M = J.belly; let ax = C.x - M.x, ay = C.y - M.y, l = Math.sqrt(ax * ax + ay * ay) || 1; ax /= l; ay /= l; let bx = M.x - H.x, by = M.y - H.y; l = Math.sqrt(bx * bx + by * by) || 1; bx /= l; by /= l; const F = J.face, open = Math.min(1, Math.sqrt((J.shA.x - J.shB.x) ** 2 + (J.shA.y - J.shB.y) ** 2) / (12.8 * J.s)), broad = T * (0.42 + 0.2 * open);
    const U = (k, w) => [C.x - ax * k - ay * w * F, C.y - ay * k + ax * w * F], D = (k, w) => [H.x + bx * k - by * w * F, H.y + by * k + bx * w * F], m = (w) => [M.x - (ay + by) * 0.5 * w * F, M.y + (ax + bx) * 0.5 * w * F]; // +w = forward side
    const pts = [U(-0.5 * J.s, T * 0.2), U(1.6 * J.s, broad * 0.94), U(8 * J.s, broad * 1.02), m(T * 0.42), D(1 * J.s, T * 0.46), D(-5 * J.s, T * 0.36), D(-5 * J.s, -T * 0.4), D(1 * J.s, -T * 0.5), m(-T * 0.4), U(8 * J.s, -broad * 0.98), U(1.6 * J.s, -broad * 0.94), U(-0.5 * J.s, -T * 0.2)];
    // neck first so the collar sits over it
    g.beginPath(); lerpP(C, J.head, 0.75, Q3); seg(g, C, Q3, lw * 0.52, lw * 0.38, lw * 0.36, 0.5); inkFill(g, shade(skin, -1), iw);
    g.beginPath(); const n = pts.length; for (let i = 0; i < n; i++) { const a = pts[i], q = pts[(i + 1) % n]; if (!i) { const z = pts[n - 1]; g.moveTo((z[0] + a[0]) / 2, (z[1] + a[1]) / 2); } g.quadraticCurveTo(a[0], a[1], (a[0] + q[0]) / 2, (a[1] + q[1]) / 2); } g.closePath(); inkFill(g, top, iw);
    const sash = b.sash === undefined ? null : col(b.sash, null); if (sash) { const a1 = D(4 * J.s, T * 0.5), a2 = D(4 * J.s, -T * 0.52), a3 = D(-1.5 * J.s, -T * 0.55), a4 = D(-1.5 * J.s, T * 0.52); g.beginPath(); g.moveTo(a1[0], a1[1]); g.lineTo(a2[0], a2[1]); g.lineTo(a3[0], a3[1]); g.lineTo(a4[0], a4[1]); g.closePath(); inkFill(g, sash, iw * 0.8); }
    head(g, J, look, skin, iw, { hair: b.hair ? col(b.hair, null) : null, style: b.style, pix: opt.pix, f, t, L: opt.bare ? null : opt.L, hurt: f && (f.st === 'hit' || f.st === 'held' || f.hp <= 0) });
  }
}
