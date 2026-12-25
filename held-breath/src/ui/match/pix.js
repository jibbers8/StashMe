// Pixel kit for the interface. Everything is drawn cell by cell into small canvases or as rows of squares, then scaled by
// a whole number, so there is never a soft edge. Bitmaps are our own, written as text so they can be read and edited here.
export const BITS = {
  play: ['#......', '##.....', '####...', '#####..', '#######', '#####..', '####...', '##.....', '#......'],
  pause: ['##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##'],
  menu: ['#########', '#########', '.........', '#########', '#########', '.........', '#########', '#########'],
  lock: ['..###..', '.#...#.', '.#...#.', '#######', '###.###', '###.###', '#######'],
  star: ['....#....', '.#..#..#.', '..#####..', '..#####..', '#########', '..#####..', '..#####..', '.#..#..#.', '....#....'],
  shield: ['###.###', '#######', '#######', '#######', '#######', '.#####.', '.#####.', '..###..', '...#...'],
  cross: ['##...##', '###.###', '.#####.', '..###..', '.#####.', '###.###', '##...##'],
  wall: ['###.#####', '###.#####', '.........', '#####.###', '#####.###', '.........', '###.#####', '###.#####'],
  swap: ['......#..', '......##.', '#########', '......##.', '..#...#..', '.##......', '#########', '.##......', '..#......'],
  back: ['..#......', '.##......', '#######..', '.##....#.', '..#....#.', '.......#.', '.......#.', '..#####..'],
  help: ['.####.', '##..##', '....##', '..###.', '..##..', '......', '..##..', '..##..'],
  eye: ['..#####..', '.#.....#.', '#..###..#', '#..###..#', '#..###..#', '.#.....#.', '..#####..'],
  spark: ['...#...', '..###..', '.#####.', '#######', '.#####.', '..###..', '...#...'],
  fist: ['.##.##.##', '.##.##.##', '.##.##.##', '.........', '######.##', '#########', '.########', '..######.', '..######.'],
  ward: ['#########', '#####...#', '#####...#', '#####...#', '#####...#', '.####..#.', '.####..#.', '..###.#..', '....#....'],
  hand: ['..#.#.#..', '..#.#.#.#', '#.#.#.#.#', '#.#######', '#########', '.########', '.#######.', '..#####..', '..#####..'],
  // stage instruments: '#' body, 'o' outline
  knob: ['..ooooo..', '.o#####o.', 'o#######o', 'o###o###o', 'o##ooo##o', 'o###o###o', 'o#######o', '.o#####o.', '..ooooo..'],
  gem: ['...o...', '..o#o..', '.o###o.', 'o#####o', '.o###o.', '..o#o..', '...o...'],
  grip: ['.....o.....', '....o#o....', '...o###o...', '..o#####o..', '.o#######o.', 'o#########o', 'o##o#o#o##o', 'o##o#o#o##o', 'o#########o', '.ooooooooo.'],
  pinhead: ['ooooooo', 'o#####o', '.o###o.', '..o#o..', '...o...'],
};
export function sprite(g, name, cx, cy, body, edge) { // centred on a cell
  const B = BITS[name], x0 = Math.round(cx) - (B[0].length >> 1), y0 = Math.round(cy) - (B.length >> 1);
  for (let y = 0; y < B.length; y++) for (let x = 0; x < B[y].length; x++) { const c = B[y][x]; if (c === '.') continue; g.fillStyle = c === 'o' ? edge : body; g.fillRect(x0 + x, y0 + y, 1, 1); }
}
/** a hard line, w cells thick; every `gap` cells it skips `gap` if gap is given */
export function line(g, x0, y0, x1, y1, color, w = 1, gap = 0) {
  x0 = Math.round(x0); y0 = Math.round(y0); x1 = Math.round(x1); y1 = Math.round(y1); g.fillStyle = color;
  const n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0), 1), o = w >> 1;
  for (let k = 0; k <= n; k++) if (!gap || k % (gap * 2) < gap) g.fillRect(Math.round(x0 + ((x1 - x0) * k) / n) - o, Math.round(y0 + ((y1 - y0) * k) / n) - o, w, w);
}
/** dots along an arc, angles in degrees with y pointing down the screen; big ones every 45 */
export function arcDots(g, cx, cy, r, a0, a1, face, color, step = 6) {
  g.fillStyle = color;
  for (let a = Math.ceil(a0 / step) * step; a <= a1; a += step) { const t = (a * Math.PI) / 180, b = a % 45 === 0 ? 2 : 1; g.fillRect(Math.round(cx + Math.cos(t) * r * face) - (b >> 1), Math.round(cy - Math.sin(t) * r) - (b >> 1), b, b); }
  for (const a of [a0, a1]) if (a1 - a0 < 359) { const t = (a * Math.PI) / 180; line(g, cx + Math.cos(t) * r * 0.8 * face, cy - Math.sin(t) * r * 0.8, cx + Math.cos(t) * r * face, cy - Math.sin(t) * r, color); }
}
/** 4x4-free two-tone dither fill of a rectangle */
export function dither(g, x, y, w, h, color) { g.fillStyle = color; for (let j = 0; j < h; j++) for (let i = (j + x + y) & 1; i < w; i += 2) g.fillRect(x + i, y + j, 1, 1); }
export function fit(c, w, h) { if (c.width !== w || c.height !== h) { c.width = w; c.height = h; } const g = c.getContext('2d'); g.clearRect(0, 0, w, h); return g; }
