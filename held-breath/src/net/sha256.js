// SHA-256 and randomness. The platform's own digest is used when there is one; the small version below covers
// plain http pages and old browsers, and gives the same answer (test/net.test.mjs checks both).
const K = [], H0 = [];
{ // the constants are the first 32 bits of the fractions of cube and square roots of the first primes
  const frac = (n, root) => { // integer root search with BigInt, so no floating point doubt
    const target = BigInt(n) << BigInt(32 * root); let lo = 0n, hi = 1n << 40n;
    while (hi - lo > 1n) { const m = (lo + hi) >> 1n; if ((root === 2 ? m * m : m * m * m) <= target) lo = m; else hi = m; }
    return Number(lo & 0xffffffffn) | 0;
  };
  for (let n = 2; K.length < 64; n++) { let p = true; for (let d = 2; d * d <= n; d++) if (n % d === 0) p = false; if (p) { if (H0.length < 8) H0.push(frac(n, 2)); K.push(frac(n, 3)); } }
}
const enc = new TextEncoder();
const hex = (bytes) => { let s = ''; for (const b of bytes) s += (b < 16 ? '0' : '') + b.toString(16); return s; };

export function sha256Plain(text) {
  const src = enc.encode(text), len = src.length, m = new Uint8Array(((len + 72) >> 6) << 6), v = new DataView(m.buffer);
  m.set(src); m[len] = 0x80; v.setUint32(m.length - 8, Math.floor(len / 0x20000000)); v.setUint32(m.length - 4, (len << 3) >>> 0);
  const h = H0.slice(), w = new Int32Array(64), r = (x, n) => (x >>> n) | (x << (32 - n));
  for (let o = 0; o < m.length; o += 64) {
    for (let i = 0; i < 16; i++) w[i] = v.getInt32(o + i * 4);
    for (let i = 16; i < 64; i++) { const a = w[i - 15], b = w[i - 2]; w[i] = (w[i - 16] + (r(a, 7) ^ r(a, 18) ^ (a >>> 3)) + w[i - 7] + (r(b, 17) ^ r(b, 19) ^ (b >>> 10))) | 0; }
    let [a, b, c, d, e, f, g, q] = h;
    for (let i = 0; i < 64; i++) {
      const t = (q + (r(e, 6) ^ r(e, 11) ^ r(e, 25)) + ((e & f) ^ (~e & g)) + K[i] + w[i]) | 0;
      const u = ((r(a, 2) ^ r(a, 13) ^ r(a, 22)) + ((a & b) ^ (a & c) ^ (b & c))) | 0;
      q = g; g = f; f = e; e = (d + t) | 0; d = c; c = b; b = a; a = (t + u) | 0;
    }
    [a, b, c, d, e, f, g, q].forEach((x, i) => { h[i] = (h[i] + x) | 0; });
  }
  const out = new Uint8Array(32), z = new DataView(out.buffer); h.forEach((x, i) => z.setInt32(i * 4, x));
  return hex(out);
}
export async function sha256(text) {
  try { const s = globalThis.crypto?.subtle; if (s) return hex(new Uint8Array(await s.digest('SHA-256', enc.encode(text)))); } catch { /* fall through */ }
  return sha256Plain(text);
}
/** joins its parts with a separator none of them may contain, so ('a','bc') and ('ab','c') differ */
export const tag = (...parts) => sha256(['hb1', ...parts].join('\n'));
export function randomHex(bytes) { const b = new Uint8Array(bytes); globalThis.crypto.getRandomValues(b); return hex(b); }
