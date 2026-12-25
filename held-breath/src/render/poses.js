// Common pose library + the pose format. Look modules add their own names in `poses` (theirs win over these).
//
// POSE  (rig units, figure height 100, forward and up positive, origin on the floor between the feet)
//   hip:[x,y]        standing hip is about 46, deep stance 28-32, legs are straight at 54
//   lean:deg         torso from upright, positive = forward.   head:deg  head tilt on top of the torso, positive = nod down
//   fA fB:[x,y]      lead / rear foot sole. y 0 = planted.      hA hB:[x,y]  lead / rear hand. Reach from the shoulder is 32
//   rot:deg          whole body round the hip, positive = tips forward. Between two keys it is interpolated literally, so
//                    0 -> 360 is one front flip; a key at 360 is treated as 0 when leaving it, so nothing unwinds.
//   turns:n          while LEAVING this key the body makes n whole forward turns (negative = backward)
//   tw:0..1          shoulder twist. 0 = lead shoulder forward, .5 = square to the foe, 1 = rear shoulder forward (cross punch)
//   kA kB eA eB      bend signs. Knees: 1 = knee forward (default), -1 = knee backward. Elbows: 1 = hangs down (default), -1 = lifted
//   gA gB            hand shape: 'fist' 'palm' (pushing, fingers up) 'open' (default) 'spear' 'claw'
//   aA aB:deg        foot pitch override: 0 = flat, 90 = toes up, -60 = pointed down (only needed for odd kicks)
//   sq:0..1          squash (0 none). bow:deg extra spine curve, positive = rounded back
// Anything you leave out comes from `stand`. Lead limbs (A) are the FAR side and drawn first, rear limbs (B) are nearest the camera.
//
// ANIM on a move: [[tick, 'pose', ease?], ...] = "be IN this pose AT this tick". Eases: 'snap' (hold, tiny pull back, then arrive in
// the last 2-3 ticks with a bit of overshoot: strikes), 'out' (arrive early and settle), 'in', 'io', 'lin', 'cut' (jump).
// Default: 'snap' into the first key at or after startup when the gap is long, 'io' into recovery keys, 'out' otherwise.
// After the last key the pose is held. Body parts lag by themselves (hips lead, hands arrive exactly on the key).
//
// JOINTS passed to garment() and during(): world space, every point is an array [x, y] that also has .x and .y:
//   hip neck head shA shB elA elB haA haB knA knB ftA ftB   plus numbers: face (1 | -1), s (world px per rig unit),
//   lean, headA (head tilt, world radians, 0 = upright), rot (radians, world), air (0|1), vx, vy, w:{limb,torso,head} in px,
//   chest and heA heB toA toB (heel and toe), crown (top of the head).
export const POSES = {
  // ── neutral and movement
  stand: { hip: [0, 47], lean: 5, head: 0, fA: [18, 0], fB: [-19, 0], hA: [27, 68], hB: [14, 58], rot: 0, tw: 0.16, gA: 'open', gB: 'open' },
  ready: { hip: [0, 47], lean: 5, fA: [18, 0], fB: [-19, 0], hA: [27, 68], hB: [14, 58], tw: 0.16 },
  crouch: { hip: [-1, 33], lean: 24, head: -14, fA: [21, 0], fB: [-20, 0], hA: [25, 42], hB: [0, 34], tw: 0.2, kB: -1 },
  land: { hip: [0, 29], lean: 28, head: -18, fA: [23, 0], fB: [-22, 0], hA: [27, 30], hB: [-20, 46], tw: 0.25, kB: -1 },
  dash: { hip: [7, 36], lean: 38, head: -26, fA: [31, 3], fB: [-29, 2], hA: [6, 40], hB: [-20, 52], tw: 0.55, gA: 'fist', gB: 'spear' },
  backdash: { hip: [-7, 45], lean: -10, head: 6, fA: [20, 5], fB: [-21, 0], hA: [18, 68], hB: [8, 58], tw: 0.1 },
  jump: { hip: [2, 54], lean: 8, head: -10, fA: [14, 22], fB: [-9, 1], hA: [20, 98], hB: [-14, 54], tw: 0.3 },
  rise: { hip: [1, 53], lean: 8, head: -8, fA: [13, 25], fB: [-13, 7], hA: [19, 96], hB: [-20, 60], tw: 0.3 },
  apex: { hip: [0, 50], lean: 20, head: -12, fA: [15, 25], fB: [-7, 18], hA: [27, 74], hB: [-20, 72], tw: 0.35 },
  fall: { hip: [0, 50], lean: 13, head: -4, fA: [14, 13], fB: [-13, 9], hA: [27, 88], hB: [-26, 84], tw: 0.4 },
  tuck: { hip: [0, 44], lean: 48, head: 22, fA: [15, 24], fB: [6, 19], hA: [24, 34], hB: [16, 30], tw: 0.4, bow: 24 },
  roll: { hip: [2, 26], lean: 52, head: 26, fA: [17, 11], fB: [5, 6], hA: [27, 16], hB: [19, 12], tw: 0.45, bow: 26, turns: 1 },
  slipUnder: { hip: [2, 27], lean: 44, head: -30, fA: [28, 0], fB: [-26, 0], hA: [26, 28], hB: [-20, 50], tw: 0.8 },
  glide: { hip: [2, 40], lean: 12, head: -8, fA: [22, 1], fB: [-25, 2], hA: [30, 72], hB: [-24, 62], tw: 0.4 },
  float: { hip: [0, 48], lean: 0, head: -4, fA: [9, 18], fB: [-6, 10], hA: [30, 72], hB: [-30, 74], tw: 0.5, gA: 'open', gB: 'open' },
  dive: { hip: [0, 46], lean: 62, head: -44, fA: [-30, 40], fB: [-38, 32], hA: [40, 40], hB: [34, 34], tw: 0.3, gA: 'spear', gB: 'spear' },
  spin: { hip: [0, 45], lean: 4, fA: [7, 0], fB: [-6, 0], hA: [14, 62], hB: [-10, 66], tw: 0.7, eB: -1 },

  // ── defence and being hit
  guardHigh: { hip: [-3, 44], lean: 0, head: 10, fA: [18, 0], fB: [-22, 0], hA: [21, 86], hB: [15, 74], tw: 0.3, gA: 'fist', gB: 'fist' },
  guardLow: { hip: [-3, 30], lean: 14, head: -6, fA: [24, 0], fB: [-22, 0], hA: [27, 29], hB: [19, 47], tw: 0.3, kB: -1, gA: 'palm', gB: 'fist' },
  parry: { hip: [-2, 44], lean: -4, fA: [19, 0], fB: [-20, 0], hA: [28, 78], hB: [6, 60], tw: 0.1, gA: 'palm' },
  hurtHigh: { hip: [4, 45], lean: -20, head: -34, fA: [15, 0], fB: [-19, 0], hA: [18, 52], hB: [-26, 62], tw: 0.55, bow: -12, gA: 'claw', gB: 'claw' },
  hurtGut: { hip: [-9, 43], lean: 42, head: 26, fA: [12, 0], fB: [-24, 0], hA: [28, 42], hB: [22, 38], tw: 0.35, bow: 24, gA: 'claw', gB: 'claw' },
  hurtLow: { hip: [-4, 34], lean: 26, head: 14, fA: [9, 0], fB: [-20, 0], hA: [20, 46], hB: [-18, 44], tw: 0.4, bow: 10 },
  hurtAir: { hip: [0, 42], lean: 18, head: -26, fA: [27, 54], fB: [20, 36], hA: [30, 78], hB: [14, 80], tw: 0.5, bow: 26, rot: -48, gA: 'claw', gB: 'claw' },
  tumble: { hip: [0, 40], lean: 6, head: -24, fA: [17, 14], fB: [-14, 6], hA: [25, 76], hB: [-28, 66], tw: 0.5, rot: -78, gA: 'claw', gB: 'claw' },
  splat: { hip: [-6, 44], lean: -10, head: -22, fA: [10, 4], fB: [-10, 0], hA: [-26, 74], hB: [-28, 52], tw: 0.5, bow: -10, gA: 'open', gB: 'open' },
  lying: { hip: [0, 9], lean: -84, head: 4, fA: [44, 2], fB: [36, 0], hA: [-20, 4], hB: [-10, 3], tw: 0.45, kA: 1, kB: 1, aA: 62, aB: 74 },
  getup: { hip: [-6, 22], lean: 46, head: -16, fA: [16, 0], fB: [-25, 0], hA: [21, 4], hB: [2, 26], tw: 0.3, gA: 'open' },
  held: { hip: [-3, 48], lean: -14, head: -22, fA: [5, 6], fB: [-12, 2], hA: [16, 64], hB: [10, 68], tw: 0.5, gA: 'claw', gB: 'claw' },
  kneel: { hip: [-4, 26], lean: 24, head: 34, fA: [17, 0], fB: [-21, 0], hA: [20, 27], hB: [-3, 25], tw: 0.35, bow: 12 },
  burst: { hip: [0, 45], lean: -10, head: -24, fA: [21, 0], fB: [-21, 0], hA: [31, 84], hB: [-31, 80], tw: 0.5, eA: 1, eB: 1, gA: 'palm', gB: 'palm' },
  win: { hip: [0, 51], lean: 0, head: 6, fA: [9, 0], fB: [-10, 0], hA: [11, 60], hB: [8, 57], tw: 0.3, gA: 'fist', gB: 'palm' },

  // ── grabs
  grabReach: { hip: [9, 40], lean: 16, head: -8, fA: [25, 0], fB: [-22, 0], hA: [42, 69], hB: [40, 59], tw: 0.5, gA: 'claw', gB: 'claw' },
  grabHold: { hip: [2, 41], lean: -2, head: 4, fA: [18, 0], fB: [-18, 0], hA: [31, 68], hB: [28, 56], tw: 0.4, gA: 'fist', gB: 'fist' },
  throwOut: { hip: [8, 36], lean: 34, head: -14, fA: [29, 0], fB: [-27, 0], hA: [39, 58], hB: [36, 48], tw: 0.75, gA: 'open', gB: 'open' },
  throwOver: { hip: [-5, 37], lean: -28, head: -20, fA: [17, 0], fB: [-20, 0], hA: [-8, 94], hB: [-22, 82], tw: 0.6, gA: 'open', gB: 'open' },

  // ── hands
  chamber: { hip: [-4, 43], lean: -6, fA: [20, 0], fB: [-22, 0], hA: [22, 70], hB: [-10, 54], tw: 0, gA: 'palm', gB: 'fist' },
  jab: { hip: [5, 45], lean: 8, fA: [23, 0], fB: [-22, 0], hA: [43, 73], hB: [8, 62], tw: 0.02, gA: 'fist', gB: 'fist' },
  cross: { hip: [10, 38], lean: 16, head: -8, fA: [26, 0], fB: [-31, 0], hA: [2, 56], hB: [50, 66], tw: 0.95, gA: 'fist', gB: 'fist' },
  lunge: { hip: [10, 33], lean: 9, head: -4, fA: [31, 0], fB: [-33, 0], hA: [48, 64], hB: [-24, 56], tw: 0, gA: 'fist', gB: 'fist' },
  hook: { hip: [7, 40], lean: 10, fA: [22, 0], fB: [-22, 0], hA: [4, 58], hB: [34, 80], tw: 1, eB: -1, gA: 'fist', gB: 'fist' },
  uppercutLow: { hip: [0, 31], lean: 30, head: -14, fA: [23, 0], fB: [-21, 0], hA: [22, 56], hB: [2, 24], tw: 0.5, kB: -1, gB: 'fist' },
  uppercut: { hip: [7, 49], lean: -5, head: -16, fA: [13, 0], fB: [-15, 0], hA: [6, 52], hB: [26, 101], tw: 0.9, gA: 'fist', gB: 'fist' },
  palm: { hip: [8, 38], lean: 12, head: -6, fA: [26, 0], fB: [-28, 0], hA: [43, 68], hB: [16, 56], tw: 0.1, gA: 'palm', gB: 'palm' },
  palmRear: { hip: [9, 38], lean: 13, head: -6, fA: [25, 0], fB: [-30, 0], hA: [10, 54], hB: [46, 68], tw: 0.9, gA: 'open', gB: 'palm' },
  doublePalm: { hip: [9, 37], lean: 12, head: -6, fA: [26, 0], fB: [-30, 0], hA: [44, 70], hB: [42, 58], tw: 0.5, gA: 'palm', gB: 'palm' },
  elbow: { hip: [9, 37], lean: 10, fA: [25, 0], fB: [-25, 0], hA: [18, 78], hB: [2, 54], tw: 0, eA: -1, gA: 'fist', gB: 'palm' },
  backfist: { hip: [4, 40], lean: -3, fA: [22, 0], fB: [-20, 0], hA: [38, 84], hB: [-14, 54], tw: 0, gA: 'fist', gB: 'fist' },
  coil: { hip: [-6, 40], lean: 6, head: 4, fA: [20, 0], fB: [-23, 0], hA: [2, 60], hB: [-16, 52], tw: 0.85, gA: 'fist', gB: 'fist' },

  // ── legs (rear leg kicks unless the name says Lead)
  chamberKick: { hip: [0, 47], lean: -8, fA: [2, 0], fB: [21, 34], hA: [19, 74], hB: [-14, 62], tw: 0.55 },
  frontKick: { hip: [3, 48], lean: -24, head: 14, fA: [0, 0], fB: [51, 58], hA: [14, 80], hB: [-28, 64], tw: 0.6, gA: 'fist', gB: 'spear' },
  sideKick: { hip: [4, 47], lean: -42, head: 30, fA: [0, 0], fB: [53, 54], hA: [4, 78], hB: [-42, 62], tw: 0.8, gA: 'fist', gB: 'spear', aB: 84 },
  highKick: { hip: [2, 49], lean: -30, head: 20, fA: [-2, 0], fB: [40, 84], hA: [12, 74], hB: [-36, 66], tw: 0.7, gB: 'spear', aB: 100 },
  kneeUp: { hip: [5, 49], lean: -5, fA: [0, 0], fB: [21, 38], hA: [21, 70], hB: [-12, 54], tw: 0.7, gA: 'claw', gB: 'fist' },
  lowSweep: { hip: [-6, 21], lean: 30, head: -20, fA: [-2, 0], fB: [43, 3], hA: [-14, 5], hB: [-24, 58], tw: 0.7, kA: 1, gA: 'open', gB: 'spear' },
  sweepBack: { hip: [-3, 24], lean: 34, head: -10, fA: [8, 0], fB: [-46, 3], hA: [22, 8], hB: [26, 44], tw: 0.4 },
  axeUp: { hip: [0, 50], lean: -14, fA: [-3, 0], fB: [26, 92], hA: [22, 62], hB: [-24, 60], tw: 0.6, aB: 120 },
  axeDown: { hip: [6, 42], lean: 14, head: -10, fA: [-10, 0], fB: [39, 24], hA: [18, 64], hB: [-26, 78], tw: 0.7, aB: 20 },
  stompUp: { hip: [-3, 47], lean: -10, fA: [21, 34], fB: [-5, 0], hA: [25, 74], hB: [-26, 70], tw: 0.3, gA: 'fist', gB: 'fist' },
  stomp: { hip: [3, 32], lean: 10, head: -6, fA: [27, 0], fB: [-25, 0], hA: [29, 42], hB: [-24, 42], tw: 0.3, kB: -1, gA: 'palm', gB: 'palm' },
  airKick: { hip: [0, 48], lean: -18, head: 10, fA: [10, 24], fB: [47, 40], hA: [18, 78], hB: [-32, 72], tw: 0.7, gB: 'spear' },
  diveKick: { hip: [0, 50], lean: -14, head: 12, fA: [12, 34], fB: [38, 10], hA: [20, 80], hB: [-30, 82], tw: 0.7, gB: 'spear', aB: -10 },
  flipKick: { hip: [0, 50], lean: -22, fA: [16, 26], fB: [34, 86], hA: [16, 66], hB: [-28, 64], tw: 0.6, turns: -1 },

  // ── stances and casting shapes
  horse: { hip: [0, 31], lean: 0, head: 0, fA: [25, 0], fB: [-25, 0], hA: [21, 50], hB: [-4, 48], tw: 0.2, kB: -1, gA: 'fist', gB: 'fist' },
  bow: { hip: [7, 39], lean: 5, fA: [30, 0], fB: [-32, 0], hA: [32, 68], hB: [17, 58], tw: 0.2 },
  cat: { hip: [-8, 37], lean: 2, fA: [14, 2], fB: [-13, 0], hA: [24, 70], hB: [6, 56], tw: 0.1, aA: -30 },
  windup: { hip: [-7, 41], lean: -8, head: 4, fA: [20, 0], fB: [-23, 0], hA: [-2, 74], hB: [-26, 68], tw: 0.75 },
  gather: { hip: [-6, 40], lean: -6, head: 6, fA: [22, 0], fB: [-20, 0], hA: [18, 58], hB: [6, 46], tw: 0.25, gA: 'open', gB: 'open' },
  castForward: { hip: [7, 38], lean: 10, head: -4, fA: [25, 0], fB: [-28, 0], hA: [44, 70], hB: [-20, 62], tw: 0.05, gA: 'open' },
  castUp: { hip: [2, 48], lean: -6, head: -22, fA: [19, 0], fB: [-21, 0], hA: [24, 102], hB: [12, 98], tw: 0.4, gA: 'palm', gB: 'palm' },
  castDown: { hip: [2, 32], lean: 26, head: -14, fA: [25, 0], fB: [-23, 0], hA: [31, 31], hB: [21, 25], tw: 0.4, kB: -1, gA: 'palm', gB: 'palm' },
  castWide: { hip: [0, 41], lean: -4, head: -6, fA: [25, 0], fB: [-25, 0], hA: [34, 72], hB: [-32, 74], tw: 0.5, gA: 'palm', gB: 'palm' },
  overhead: { hip: [0, 47], lean: -10, head: -14, fA: [19, 0], fB: [-21, 0], hA: [15, 102], hB: [-6, 101], tw: 0.5, gA: 'palm', gB: 'palm' },
  slamDown: { hip: [5, 30], lean: 38, head: -20, fA: [27, 0], fB: [-24, 0], hA: [36, 24], hB: [29, 20], tw: 0.5, kB: -1, gA: 'fist', gB: 'fist' },
  lift: { hip: [0, 33], lean: 14, head: -20, fA: [23, 0], fB: [-23, 0], hA: [28, 44], hB: [18, 38], tw: 0.5, kB: -1, gA: 'palm', gB: 'palm' },
  charge: { hip: [0, 33], lean: 2, head: 8, fA: [23, 0], fB: [-23, 0], hA: [17, 55], hB: [-8, 53], tw: 0.5, kB: -1, gA: 'claw', gB: 'claw' },
  inhale: { hip: [-3, 46], lean: -14, head: -16, fA: [19, 0], fB: [-20, 0], hA: [-4, 64], hB: [-22, 60], tw: 0.5, bow: -10, gA: 'fist', gB: 'fist' },
  exhale: { hip: [6, 38], lean: 22, head: -18, fA: [23, 0], fB: [-24, 0], hA: [14, 50], hB: [6, 46], tw: 0.4, gA: 'fist', gB: 'fist' },
  still: { hip: [0, 50], lean: 0, head: 6, fA: [10, 0], fB: [-11, 0], hA: [14, 60], hB: [12, 58], tw: 0.4, gA: 'palm', gB: 'palm' },
};
/** look up a pose: the look's own first, then the common ones, then its stand */
export const poseOf = (look, name) => (look && look.poses && look.poses[name]) || POSES[name] || (look && look.poses && look.poses.stand) || POSES.stand;
