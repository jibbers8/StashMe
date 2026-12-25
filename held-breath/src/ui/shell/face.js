// "Held", the game's own display face: a chunky pixel letter with two-pixel stems and notched corners. The glyphs below are
// the drawings. They are traced into a TrueType font when the page starts, so nothing is fetched and every machine shows the
// same letters. One em is EM art pixels: at font-size EM x n CSS pixels, one art pixel is exactly n CSS pixels.
export const EM = 12;
const CAP = 8, XH = 6, GAP = 1;

// rows run from the top down and end on the baseline; a "|" row starts what hangs below it
const G = {
  a: '.####. ....## .##### ##..## ###### .#####', b: '##.... ##.... #####. ###### ##..## ##..## ###### #####.', c: '.##### ###### ##.... ##.... ###### .#####',
  d: '....## ....## .##### ###### ##..## ##..## ###### .#####', e: '.####. ##..## ###### ##.... ###### .#####', f: '..### .#### .##.. ##### ##### .##.. .##.. .##..',
  g: '.##### ###### ##..## ##..## ###### .##### | ....## #####.', h: '##.... ##.... #####. ###### ##..## ##..## ##..## ##..##', i: '## ## .. ## ## ## ## ## ##',
  j: '..## ..## .... ..## ..## ..## ..## ..## ..## | #### ###.', k: '##.... ##.... ##..## ##.##. ####.. #####. ##.### ##..##', l: '## ## ## ## ## ## ## ##',
  m: '#########. ########## ##..##..## ##..##..## ##..##..## ##..##..##', n: '#####. ###### ##..## ##..## ##..## ##..##', o: '.####. ###### ##..## ##..## ###### .####.',
  p: '#####. ###### ##..## ##..## ###### #####. | ##.... ##....', q: '.##### ###### ##..## ##..## ###### .##### | ....## ....##', r: '##.## ##### ###.. ##... ##... ##...',
  s: '.##### ###... #####. .##### ...### #####.', t: '.##.. ##### ##### .##.. .##.. .#### ..###', u: '##..## ##..## ##..## ##..## ###### .#####',
  v: '##..## ##..## ##..## ###### .####. ..##..', w: '##..##..## ##..##..## ##..##..## ########## .########. ..##..##..', x: '##..## ###### .####. .####. ###### ##..##',
  y: '##..## ##..## ##..## ##..## ###### .##### | ....## .####.', z: '###### ###### ..###. .###.. ###### ######',
  A: '.####. ###### ##..## ##..## ###### ###### ##..## ##..##', B: '#####. ##..## ##..## #####. ###### ##..## ###### #####.', C: '.##### ###### ##.... ##.... ##.... ##.... ###### .#####',
  D: '#####. ###### ##..## ##..## ##..## ##..## ###### #####.', E: '###### ###### ##.... #####. #####. ##.... ###### ######', F: '###### ###### ##.... #####. #####. ##.... ##.... ##....',
  G: '.##### ###### ##.... ##.### ##.### ##..## ###### .#####', H: '##..## ##..## ##..## ###### ###### ##..## ##..## ##..##', I: '###### ###### ..##.. ..##.. ..##.. ..##.. ###### ######',
  J: '....## ....## ....## ....## ....## ##..## ###### .####.', K: '##..## ##.### #####. ####.. ####.. #####. ##.### ##..##', L: '##.... ##.... ##.... ##.... ##.... ##.... ###### ######',
  M: '##....## ###..### ######## ######## ##.##.## ##....## ##....## ##....##', N: '##...## ###..## ####.## ####### ##.#### ##..### ##...## ##...##', O: '.####. ###### ##..## ##..## ##..## ##..## ###### .####.',
  P: '#####. ###### ##..## ##..## ###### #####. ##.... ##....', Q: '.####. ###### ##..## ##..## ##..## ##.### ###### .###.#', R: '#####. ###### ##..## ###### #####. ###### ##.### ##..##',
  S: '.##### ###### ##.... #####. .##### ....## ###### #####.', T: '###### ###### ..##.. ..##.. ..##.. ..##.. ..##.. ..##..', U: '##..## ##..## ##..## ##..## ##..## ##..## ###### .####.',
  V: '##..## ##..## ##..## ##..## ##..## ###### .####. ..##..', W: '##..##..## ##..##..## ##..##..## ##..##..## ##..##..## ########## .########. ..##..##..', X: '##..## ##..## ###### .####. .####. ###### ##..## ##..##',
  Y: '##..## ##..## ##..## ###### .####. ..##.. ..##.. ..##..', Z: '###### ###### ...### ..###. .###.. ###... ###### ######',
  0: '.####. ##..## ##..## ##..## ##..## ##..## ##..## .####.', 1: '..##.. .###.. ####.. ..##.. ..##.. ..##.. ###### ######', 2: '#####. ###### ....## ..#### .####. ###... ###### ######',
  3: '#####. ###### ....## ..#### ..#### ....## ###### #####.', 4: '...### ..#### .##.## ##..## ###### ###### ....## ....##', 5: '###### ###### ##.... #####. ###### ....## ###### #####.',
  6: '.####. #####. ##.... #####. ###### ##..## ###### .####.', 7: '###### ###### ....## ...### ..###. ..##.. ..##.. ..##..', 8: '.####. ##..## ##..## .####. ###### ##..## ###### .####.',
  9: '.####. ###### ##..## ###### .##### ....## .##### .####.',
  '.': '## ##', ',': '## ## | .# #.', ':': '## ## .. .. ## ##', ';': '## ## .. .. ## ## | .# #.', '!': '## ## ## ## ## .. ## ##', '?': '#####. ###### ....## ..#### ..##.. ...... ..##.. ..##..',
  "'": '## ## .# .. .. .. .. ..', '\u2019': '## ## .# .. .. .. .. ..', '"': '##.## ##.## #..#. ..... ..... ..... ..... .....', '-': '#### #### .... .... ', '\u2013': '###### ###### ...... ......',
  '/': '....## ...### ...##. ..###. .###.. .##... ###... ##....', '(': '.### ###. ##.. ##.. ##.. ##.. ###. .###', ')': '###. .### ..## ..## ..## ..## .### ###.', '+': '..##.. ..##.. ###### ###### ..##.. ..##..',
  '\u00d7': '##..## ###### .####. .####. ###### ##..##', '%': '##...## ##..### ...###. ..###.. .###... ###..## ##...## .......', '&': '.###... ##.##.. ##.##.. .###... ####.## ##.###. ##..##. .###.##', '=': '##### ##### ..... ##### ##### .....', '\u00b0': '.##. #..# .##. .... .... .... .... ....',
};

/** trace the filled cells of a drawing into closed outlines, solids clockwise (y up), so no two pieces ever share a seam */
function trace(art) {
  const [up, down] = art.trim().split('|').map((t) => t.trim().split(/\s+/)), rows = down ? up.concat(down) : up, top = up.length, W = Math.max(...rows.map((r) => r.length));
  const on = (x, y) => { const r = rows[top - 1 - y]; return !!r && r[x] === '#'; }, edges = new Map(), key = (x, y) => x * 64 + y + 32;
  const add = (x0, y0, x1, y1) => { const k = key(x0, y0); if (!edges.has(k)) edges.set(k, []); edges.get(k).push([x0, y0, x1, y1]); };
  for (let y = -(down ? down.length : 0); y < top; y++) for (let x = 0; x < W; x++) if (on(x, y)) {
    if (!on(x, y + 1)) add(x, y + 1, x + 1, y + 1); if (!on(x + 1, y)) add(x + 1, y + 1, x + 1, y); if (!on(x, y - 1)) add(x + 1, y, x, y); if (!on(x - 1, y)) add(x, y, x, y + 1);
  }
  const loops = [];
  for (const list of edges.values()) while (list.length) {
    let e = list.pop(); const pts = [[e[0], e[1]]], end = key(e[0], e[1]);
    while (key(e[2], e[3]) !== end) {
      const next = edges.get(key(e[2], e[3])), dx = e[2] - e[0], dy = e[3] - e[1]; let j = next.length - 1;
      if (next.length > 1) j = next.findIndex((n) => (n[2] - n[0]) * dy - (n[3] - n[1]) * dx > 0); // where corners touch, turn right: keep them apart
      const n = next.splice(j < 0 ? 0 : j, 1)[0]; if (n[2] - n[0] !== dx || n[3] - n[1] !== dy) pts.push([n[0], n[1]]); e = n;
    }
    loops.push(pts);
  }
  return { loops, w: W };
}
class Bytes {
  constructor() { this.a = []; }
  u8(...v) { for (const x of v) this.a.push(x & 255); return this; }
  u16(...v) { for (const x of v) this.a.push((x >> 8) & 255, x & 255); return this; }
  u32(...v) { for (const x of v) this.a.push((x >>> 24) & 255, (x >>> 16) & 255, (x >>> 8) & 255, x & 255); return this; }
}
export function buildFont() {
  const Q = 100, UPM = EM * Q, chars = Object.keys(G).concat(' ').sort((a, b) => a.charCodeAt(0) - b.charCodeAt(0));
  const list = [{ loops: [[[0, 0], [0, 8], [4, 8], [4, 0]]], w: 4 }, ...chars.map((c) => (c === ' ' ? { loops: [], w: 3 } : trace(G[c])))];
  const glyf = [], loca = [0], hmtx = new Bytes(); let maxP = 0, maxC = 0, advMax = 0; const all = [0, 0, 0, 0];
  for (const q of list) {
    const cs = q.loops.map((c) => c.map(([x, y]) => [x * Q, y * Q])), adv = (q.w + GAP) * Q, pts = cs.flat(), xs = pts.map((p) => p[0]), ys = pts.map((p) => p[1]);
    hmtx.u16(adv, cs.length ? Math.min(...xs) : 0); advMax = Math.max(advMax, adv);
    if (cs.length) {
      const b = new Bytes(), bb = [Math.min(...xs), Math.min(...ys), Math.max(...xs), Math.max(...ys)]; maxP = Math.max(maxP, pts.length); maxC = Math.max(maxC, cs.length);
      b.u16(cs.length, ...bb); all[0] = Math.min(all[0], bb[0]); all[1] = Math.min(all[1], bb[1]); all[2] = Math.max(all[2], bb[2]); all[3] = Math.max(all[3], bb[3]);
      let e = -1; for (const c of cs) b.u16((e += c.length)); b.u16(0); for (let i = 0; i < pts.length; i++) b.u8(1);
      let l = 0; for (const p of pts) { b.u16(p[0] - l); l = p[0]; } l = 0; for (const p of pts) { b.u16(p[1] - l); l = p[1]; }
      while (b.a.length % 4) b.u8(0); for (const v of b.a) glyf.push(v);
    }
    loca.push(glyf.length);
  }
  const n = list.length, segs = [], asc = 9 * Q, desc = -3 * Q;
  chars.forEach((ch, i) => { const c = ch.charCodeAt(0), s = segs[segs.length - 1]; if (s && s[1] === c - 1) s[1] = c; else segs.push([c, c, i + 1]); }); segs.push([0xffff, 0xffff, 0]);
  const sc = segs.length, pw = 2 ** Math.floor(Math.log2(sc)), sub = new Bytes();
  sub.u16(4, 16 + sc * 8, 0, sc * 2, pw * 2, Math.log2(pw), sc * 2 - pw * 2); for (const s of segs) sub.u16(s[1]); sub.u16(0); for (const s of segs) sub.u16(s[0]);
  for (const s of segs) sub.u16(s[2] ? s[2] - s[0] : 1); for (const _ of segs) sub.u16(0);
  const cmap = new Bytes().u16(0, 1, 3, 1).u32(12); cmap.a.push(...sub.a);
  const names = [[1, 'Held'], [2, 'Regular'], [3, 'Held 2'], [4, 'Held'], [5, 'Version 2.0'], [6, 'Held-Regular']], nm = new Bytes().u16(0, names.length, 6 + names.length * 12), str = new Bytes();
  for (const [id, t] of names) { nm.u16(3, 1, 0x409, id, t.length * 2, str.a.length); for (const c of t) str.u16(c.charCodeAt(0)); } nm.a.push(...str.a);
  const tables = {
    'OS/2': new Bytes().u16(4, 600, 700, 5, 0, 600, 600, 0, 200, 600, 600, 0, 400, Q, 3 * Q, 0).u8(2, 0, 7, 9, 0, 0, 0, 0, 0, 0).u32(1, 0, 0, 0).u8(72, 69, 76, 68).u16(0x40, 32, 0x2019, asc, desc, 0, asc, -desc).u32(1, 0).u16(XH * Q, CAP * Q, 0, 32, 1),
    cmap, glyf: { a: glyf }, head: new Bytes().u32(0x10000, 0x20000, 0, 0x5f0f3cf5).u16(3, UPM).u32(0, 0, 0, 0).u16(...all, 0, 8, 2, 1, 0),
    hhea: new Bytes().u32(0x10000).u16(asc, desc, 0, advMax, 0, 0, all[2], 1, 0, 0, 0, 0, 0, 0, 0, n), hmtx, loca: new Bytes().u32(...loca),
    maxp: new Bytes().u32(0x10000).u16(n, maxP, maxC, 0, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0), name: nm, post: new Bytes().u32(0x30000, 0).u16(-Q, Q).u32(0, 0, 0, 0, 0),
  };
  const tags = Object.keys(tables).sort(), nt = tags.length, p2 = 2 ** Math.floor(Math.log2(nt)), head = new Bytes().u32(0x10000).u16(nt, p2 * 16, Math.log2(p2), nt * 16 - p2 * 16), body = []; let off = 12 + nt * 16;
  for (const t of tags) {
    const pad = tables[t].a.slice(), len = pad.length; while (pad.length % 4) pad.push(0); let sum = 0; for (let i = 0; i < pad.length; i += 4) sum = (sum + ((pad[i] << 24) | (pad[i + 1] << 16) | (pad[i + 2] << 8) | pad[i + 3])) >>> 0;
    head.u8(...[...t].map((c) => c.charCodeAt(0))).u32(sum, off, len); off += pad.length; for (const v of pad) body.push(v);
  }
  return new Uint8Array(head.a.concat(body)).buffer;
}
/** Registers the face. Never throws: the CSS stack carries on without it. */
export async function loadFace() {
  try { const f = new FontFace('Held', buildFont(), { weight: '400 900' }); document.fonts.add(await f.load()); return true; } catch (err) { console.warn('display face unavailable', err); return false; }
}
