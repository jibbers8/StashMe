// Everything that crosses the wire is described here. Whatever comes from the other player is hostile until it has been
// through one of these functions: they look only at own fields, copy into fresh objects, and cap every length.
export const LETTERS = '23456789ABCDEFGHJKMNPQRSTUVWXYZ'; // no 0 O 1 I L
export const MAXTURNS = 2000, MAXACT = 220, RELOADS = 400;
const MOVE = /^[A-Za-z][A-Za-z0-9_]{0,31}$/, KEY = /^[A-Za-z][A-Za-z0-9_]{0,15}$/, INT = /^(0|-?[1-9]\d{0,4})$/;
export const HEX = (n) => new RegExp('^[0-9a-f]{' + n + '}$');
const H64 = HEX(64), H32 = HEX(32), H16 = HEX(16);
const plain = (id) => !(id in {}); // 'constructor' and friends would find something in any lookup table

// ───────── actions: move[:key=int,...][/dx,dy,feint] ─────────
export function packAct(a) {
  const int = (v) => { v = Math.round(Number(v)); return Number.isFinite(v) ? Math.max(-99999, Math.min(99999, v)) + 0 || 0 : 0; };
  if (!MOVE.test(a.m) || !plain(a.m)) throw new Error('move id cannot be sent: ' + a.m);
  const keys = Object.keys(a.p || {}).sort();
  for (const k of keys) if (!KEY.test(k) || !plain(k)) throw new Error('parameter cannot be sent: ' + k);
  const dx = int(a.dx), dy = int(a.dy), fe = a.fe ? 1 : 0;
  const s = a.m + (keys.length ? ':' + keys.map((k) => k + '=' + int(a.p[k])).join(',') : '') + (dx || dy || fe ? '/' + dx + ',' + dy + ',' + fe : '');
  if (s.length > MAXACT) throw new Error('action too long');
  return s;
}
/** null unless the text is exactly what packAct would have written */
export function unpackAct(s) {
  if (typeof s !== 'string' || !s || s.length > MAXACT) return null;
  const [head, tail, more] = s.split('/'); if (more !== undefined) return null;
  const c = head.indexOf(':'), a = { m: c < 0 ? head : head.slice(0, c), p: {}, dx: 0, dy: 0, fe: 0 };
  if (!MOVE.test(a.m) || !plain(a.m)) return null;
  if (c >= 0) for (const kv of head.slice(c + 1).split(',')) { const [k, v, x] = kv.split('='); if (x !== undefined || !KEY.test(k) || !plain(k) || !INT.test(v || '')) return null; a.p[k] = Number(v); }
  if (tail !== undefined) { const t = tail.split(','); if (t.length !== 3 || !t.every((v) => INT.test(v))) return null; [a.dx, a.dy, a.fe] = t.map(Number); }
  try { return packAct(a) === s ? a : null; } catch { return null; }
}

// ───────── small things ─────────
export const cleanName = (v) => { const t = typeof v === 'string' ? Array.from(v.slice(0, 200).replace(/\p{C}/gu, '').trim()).slice(0, 20).join('').trim() : ''; return t || 'Player'; };
export function cleanCode(v) { const t = typeof v === 'string' ? v.slice(0, 40).toUpperCase().replace(/[^0-9A-Z]/g, '') : ''; return t.length === 6 && [...t].every((c) => LETTERS.includes(c)) ? t : ''; }
export function newCode(randomHex) { let s = ''; while (s.length < 6) { const n = parseInt(randomHex(1), 16); if (n < 248) s += LETTERS[n % 31]; } return s; } // 248 = 8 * 31: no bias
export function fnv(str, h = 0x811c9dc5) { for (let i = 0; i < str.length; i++) { h ^= str.charCodeAt(i); h = Math.imul(h, 0x01000193); } return h >>> 0; }
export const hex8 = (n) => (n >>> 0).toString(16).padStart(8, '0');
const isInt = (v, a, b) => Number.isSafeInteger(v) && v >= a && v <= b;
export const isInteger = isInt;

// ───────── packets of room and db ─────────
/** fresh, fully checked copy of a packet, or null */
export function checkPacket(raw, max) {
  try {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
    const text = JSON.stringify(raw); if (typeof text !== 'string' || text.length > max) return null;
    const p = JSON.parse(text), hi = p.hi, str = (v, re) => typeof v === 'string' && re.test(v), opt = (v, re) => v === '' || str(v, re);
    if (!isInt(p.v, 1, 1e6) || !cleanCode(p.c) || !isInt(p.w, 0, 1) || !isInt(p.n, 1, Number.MAX_SAFE_INTEGER)) return null;
    if (p.v !== 1) return { v: p.v, c: p.c, w: p.w };
    if (!hi || typeof hi !== 'object' || !str(hi.f, MOVE) || !plain(hi.f) || typeof hi.nm !== 'string' || !opt(hi.hs, H64) || !opt(hi.gs, H32)) return null;
    if (p.w === 0 ? !(H64.test(hi.hs) && opt(hi.ss, H32) && opt(hi.no, H32) && isInt(hi.st, 0, 3) && isInt(hi.ck, 0, 604800)) : !opt(hi.rv, H16)) return null;
    const q = { v: 1, c: p.c, w: p.w, n: p.n, y: isInt(p.y, 0, Number.MAX_SAFE_INTEGER) ? p.y : 0, q: p.q ? 1 : 0, lk: str(p.lk, H64) ? p.lk : '', j: isInt(p.j, 0, RELOADS) ? p.j : 0,
      hi: { f: hi.f, nm: cleanName(hi.nm), hs: hi.hs, gs: hi.gs, ss: hi.ss || '', no: hi.no || '', st: hi.st | 0, ck: hi.ck | 0, rv: hi.rv || '' },
      t: -1, h: '', g: '', b: 0, o: [], s: null, cl: isInt(p.cl, 0, MAXTURNS) ? p.cl : -1, e: p.e === 'concede' ? p.e : '' };
    if (p.t === undefined) return q;
    if (!isInt(p.t, 0, MAXTURNS) || !opt(p.h, H64) || !isInt(p.b, 0, MAXTURNS) || !Array.isArray(p.o) || p.o.length > MAXTURNS || !p.o.every((x) => typeof x === 'string' && x.length <= MAXACT + 33)) return null;
    const s = typeof p.s === 'string' && /^(\d{1,4}):([0-9a-f]{8}):([01])$/.exec(p.s); if (!s) return null;
    return Object.assign(q, { t: p.t, h: p.h, g: str(p.g, H64) ? p.g : '', b: p.b, o: p.o, s: { k: Number(s[1]), h: s[2], r: s[3] === '1' } });
  } catch { return null; }
}

// ───────── bytes and base 62, for code mode ─────────
const DIGITS = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz';
export function writer() {
  const b = []; const w = {
    u8: (v) => { b.push(v & 255); return w; }, u32: (v) => w.u8(v >>> 24).u8(v >>> 16).u8(v >>> 8).u8(v),
    num: (v) => { while (v > 127) { b.push((v & 127) | 128); v >>>= 7; } b.push(v); return w; },
    str: (v) => { const e = new TextEncoder().encode(v); w.num(e.length); b.push(...e); return w; },
    hex: (v) => { for (let i = 0; i < v.length; i += 2) b.push(parseInt(v.slice(i, i + 2), 16)); return w; }, bytes: b,
  }; return w;
}
export function reader(b) {
  let i = 0; const need = (n) => { if (i + n > b.length) throw new Error('short'); }; const r = {
    u8: () => { need(1); return b[i++]; }, u32: () => ((r.u8() << 24) | (r.u8() << 16) | (r.u8() << 8) | r.u8()) >>> 0,
    num: () => { let v = 0, s = 0, c; do { c = r.u8(); v |= (c & 127) << s; s += 7; } while (c & 128 && s < 21); if (c & 128) throw new Error('number'); return v; },
    str: (max) => { const n = r.num(); if (n > max) throw new Error('long'); need(n); const t = new TextDecoder('utf-8', { fatal: true }).decode(Uint8Array.from(b.slice(i, i + n))); i += n; return t; },
    hex: (n) => { need(n); let t = ''; for (let k = 0; k < n; k++) t += b[i++].toString(16).padStart(2, '0'); return t; }, end: () => { if (i !== b.length) throw new Error('trailing'); },
  }; return r;
}
const sum = (b) => { let h = 0x811c9dc5; for (const x of b) { h ^= x; h = Math.imul(h, 0x01000193); } return h >>> 0; };
export const MAXTEXT = 8000, MAXTOKEN = 2400;
export function toText(bytes) {
  let n = 1n; const c = sum(bytes); for (const x of [...bytes, c >>> 24, (c >>> 16) & 255, (c >>> 8) & 255]) n = (n << 8n) | BigInt(x); // the leading 1 keeps leading zero bytes
  let s = ''; while (n > 0n) { s = DIGITS[Number(n % 62n)] + s; n /= 62n; } return 'HB1' + s;
}
function decode(body) {
  let n = 0n; for (const c of body) n = n * 62n + BigInt(DIGITS.indexOf(c));
  const b = []; while (n > 1n) { b.push(Number(n & 255n)); n >>= 8n; } if (n !== 1n || b.length < 4) return null;
  const tail = b.reverse().splice(-3), c = sum(b); return tail[0] === c >>> 24 && tail[1] === ((c >>> 16) & 255) && tail[2] === ((c >>> 8) & 255) ? b : null;
}
/** finds a code inside pasted text, with other words around it and even with line breaks in it. → { bytes } or { code: why not } */
export function fromText(text) {
  if (typeof text !== 'string' || !text.trim()) return { code: 'empty' };
  if (text.length > MAXTEXT) return { code: 'big' };
  let why = 'empty', tries = 0;
  for (const at of text.matchAll(/HB(\d)(?=[0-9A-Za-z])/g)) {
    if (at[1] !== '1') { why = 'version'; continue; }
    let body = ''; // a chat may have broken the line inside the code: add one piece at a time until the checksum agrees
    for (const [piece] of text.slice(at.index + 3).matchAll(/\S+/g)) {
      const good = /^[0-9A-Za-z]*/.exec(piece)[0]; body += good; if (body.length > MAXTOKEN) { why = 'big'; break; } if (++tries > 60) break;
      const b = decode(body); if (b) return { bytes: b }; why = 'damaged'; if (good !== piece) break;
    }
  }
  return { code: why };
}
