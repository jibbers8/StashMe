// Replay codes: a whole fight as one line of text. A replay is only the two choices of every turn, so it packs small.
//   HB1d.<base64url of raw deflate>   or   HB1p.<base64url of plain JSON>
// JSON body: [a, b, seed, stage, [move table], [turn, ...], [nameA, nameB], rules, mods] where a table row is "id,param,param" and a choice is
// [row, value, value, ..., dx, dy, feint] with trailing zeros cut. Parameter names travel in the table, so a code can be read
// even by a version whose moves have changed. `rules` is RULES of the sim it was played under (codes from before it existed count as
// 1): under other rules the same choices make a different fight, so such a code is refused rather than shown wrongly. `mods` are the
// rules added to this one match, [[conditions], [[seat 0], [seat 1]], [health], [most health], [colours]], left out when there are none.
import { FIGHTERS, MODS, RULES, cleanMods } from '../../sim/index.js';
const KINDS = ['earth', 'water', 'fire', 'air'];

const b64 = (u8) => { let s = ''; for (let i = 0; i < u8.length; i += 0x8000) s += String.fromCharCode(...u8.subarray(i, i + 0x8000)); return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, ''); };
const unb64 = (t) => { const s = atob(t.replace(/-/g, '+').replace(/_/g, '/')); const u = new Uint8Array(s.length); for (let i = 0; i < s.length; i++) u[i] = s.charCodeAt(i); return u; };
async function pump(u8, stream) {
  const w = stream.writable.getWriter(); w.write(u8).catch(() => {}); w.close().catch(() => {});
  const parts = []; let n = 0; const r = stream.readable.getReader();
  for (;;) { const { done, value } = await r.read(); if (done) break; parts.push(value); n += value.length; if (n > 4e6) throw new Error('too large'); }
  const out = new Uint8Array(n); let at = 0; for (const p of parts) { out.set(p, at); at += p.length; } return out;
}

export const OLD_CODE = 'This fight comes from an earlier version of the game. The rules have changed since, so it can no longer be shown the way it happened.';
export function pack(rep) {
  const table = [], index = {}, m = cleanMods(rep.mods, rep.a, rep.b);
  const act = (x) => {
    if (!x || !x.m) return 0;
    const keys = Object.keys(x.p || {}), row = [x.m, ...keys].join(','); if (index[row] === undefined) index[row] = table.push(row) - 1;
    const v = [index[row], ...keys.map((k) => x.p[k]), x.dx || 0, x.dy || 0, x.fe ? 1 : 0]; while (v.length > 1 && v[v.length - 1] === 0) v.pop();
    return v.length === 1 ? v[0] + 1 : v; // a bare number is a move with nothing else to say
  };
  return [KINDS.indexOf(rep.a), KINDS.indexOf(rep.b), rep.seed | 0, rep.stage | 0, table, rep.log.map((t) => [act(t[0]), act(t[1])]), rep.names || [], rep.rules ?? RULES, ...(m ? [[m.w, m.p, m.hp, m.max, m.look]] : [])];
}
export function unpack(j) {
  const bad = () => { throw new Error('This code does not describe a fight.'); };
  if (!Array.isArray(j) || !KINDS[j[0]] || !KINDS[j[1]] || !Array.isArray(j[4]) || !Array.isArray(j[5]) || j[5].length > 6000) bad();
  const rules = j[7] === undefined ? 1 : j[7] | 0; if (rules !== RULES) throw Object.assign(new Error(rules < RULES ? OLD_CODE : 'This fight was recorded with a newer version of the game. Reload the page and try again.'), { old: rules < RULES });
  const x = j[8]; let mods = null; if (x !== undefined && x !== null) { if (!Array.isArray(x)) bad(); for (const id of [x[0], x[1]].flat(3)) if (typeof id !== 'string' || !MODS[id]) throw new Error('This fight was played with a rule this version does not know. Reload the page and try again.'); mods = cleanMods({ w: x[0], p: x[1], hp: x[2], max: x[3], look: x[4] }, KINDS[j[0]], KINDS[j[1]]); }
  const table = j[4].map((r) => { if (typeof r !== 'string' || r.length > 80) bad(); const [m, ...keys] = r.split(','); if (![m, ...keys].every((k) => /^[a-zA-Z]\w*$/.test(k))) bad(); return { m, keys }; });
  const int = (v) => (Number.isFinite(v) ? Math.round(v) : 0);
  const act = (v) => {
    if (v === 0 || v === null || v === undefined) return null; if (typeof v === 'number') v = [v - 1]; if (!Array.isArray(v)) return null;
    const row = table[v[0]]; if (!row) bad(); const p = {}; row.keys.forEach((k, i) => { p[k] = int(v[i + 1]); });
    const n = row.keys.length + 1; return { m: row.m, p, dx: int(v[n]), dy: int(v[n + 1]), fe: v[n + 2] ? 1 : 0 };
  };
  const names = Array.isArray(j[6]) ? j[6].slice(0, 2).map((x) => String(x).slice(0, 24)) : [];
  return { v: 1, a: KINDS[j[0]], b: KINDS[j[1]], seed: j[2] | 0, stage: Math.min(3, Math.max(0, j[3] | 0)), rules, ...(mods ? { mods } : {}), log: j[5].map((t) => [act(t[0]), act(t[1])]), names };
}
export async function encodeReplay(rep) {
  const raw = new TextEncoder().encode(JSON.stringify(pack(rep)));
  if (typeof CompressionStream === 'function') { try { return 'HB1d.' + b64(await pump(raw, new CompressionStream('deflate-raw'))); } catch { /* older engines lack the raw format */ } }
  return 'HB1p.' + b64(raw);
}
export async function decodeReplay(text) {
  const m = /HB1([dp])\.([\w-]+)/.exec(String(text).replace(/\s+/g, '')); if (!m) throw new Error('A replay code starts with HB1 and is one long line. Check that all of it was copied.');
  let u8, json; try { u8 = unb64(m[2]); } catch { throw new Error('Some of this code is missing. Copy the whole line and try again.'); }
  try {
    if (m[1] === 'd') u8 = typeof DecompressionStream === 'function' ? await pump(u8, new DecompressionStream('deflate-raw')).catch(() => inflate(u8)) : inflate(u8);
    json = JSON.parse(new TextDecoder().decode(u8));
  } catch { throw new Error('Some of this code is missing. Copy the whole line and try again.'); }
  const r = unpack(json);
  for (const k of [r.a, r.b]) if (!FIGHTERS[k]) throw new Error('This fight uses a fighter this version does not have.');
  return r;
}

/** Minimal inflate for browsers without DecompressionStream, so a code made elsewhere still opens. */
export function inflate(src) {
  let pos = 0, bit = 0, buf = 0; const out = [];
  const bits = (n) => { while (bit < n) { if (pos >= src.length) throw new Error('short'); buf |= src[pos++] << bit; bit += 8; } const v = buf & ((1 << n) - 1); buf >>>= n; bit -= n; return v; };
  const tree = (lens) => { const count = new Array(16).fill(0), offs = new Array(16).fill(0), sym = []; for (const l of lens) count[l]++; count[0] = 0; for (let i = 1; i < 16; i++) offs[i] = offs[i - 1] + count[i - 1]; lens.forEach((l, i) => { if (l) sym[offs[l]++] = i; }); return { count, sym }; };
  const read = (t) => { let code = 0, first = 0, idx = 0; for (let l = 1; l < 16; l++) { code |= bits(1); const c = t.count[l]; if (code - c < first) return t.sym[idx + code - first]; idx += c; first = (first + c) << 1; code <<= 1; } throw new Error('bad'); };
  const LB = [3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258], LX = [0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0];
  const DB = [1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577], DX = [0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13];
  for (let last = 0; !last;) {
    last = bits(1); const type = bits(2); let lt, dt;
    if (type === 0) { bit = 0; buf = 0; const n = src[pos] | (src[pos + 1] << 8); pos += 4; for (let i = 0; i < n; i++) out.push(src[pos++]); continue; }
    if (type === 1) { const l = []; for (let i = 0; i < 288; i++) l.push(i < 144 ? 8 : i < 256 ? 9 : i < 280 ? 7 : 8); lt = tree(l); dt = tree(new Array(30).fill(5)); }
    else if (type === 2) {
      const nl = bits(5) + 257, nd = bits(5) + 1, nc = bits(4) + 4, cl = new Array(19).fill(0), O = [16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15]; for (let i = 0; i < nc; i++) cl[O[i]] = bits(3);
      const ct = tree(cl), l = []; while (l.length < nl + nd) { const s = read(ct); if (s < 16) l.push(s); else { const v = s === 16 ? l[l.length - 1] : 0; let n = s === 16 ? 3 + bits(2) : s === 17 ? 3 + bits(3) : 11 + bits(7); while (n--) l.push(v); } }
      lt = tree(l.slice(0, nl)); dt = tree(l.slice(nl));
    } else throw new Error('bad');
    for (;;) { const s = read(lt); if (s < 256) out.push(s); else if (s === 256) break; else { const n = LB[s - 257] + bits(LX[s - 257]), d = read(dt), back = DB[d] + bits(DX[d]); if (back > out.length) throw new Error('bad'); for (let i = 0; i < n; i++) out.push(out[out.length - back]); } if (out.length > 4e6) throw new Error('large'); }
  }
  return new Uint8Array(out);
}
