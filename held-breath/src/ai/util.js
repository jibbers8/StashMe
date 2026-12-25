// Small tools for the opponent: its own random numbers (never the sim's) and a quick state copy.
import { clone } from '../sim/index.js';

/** seeded generator, returns a function giving [0,1) */
export function makeRng(seed) {
  let a = seed | 0;
  return () => {
    a = (a + 0x6d2b79f5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
/** accepts a function, a number, or nothing */
export const asRng = (r) => (typeof r === 'function' ? r : makeRng(r === undefined ? (Math.random() * 2 ** 31) | 0 : r));

const flat = (o) => { const r = {}; for (const k in o) { const v = o[k]; r[k] = v !== null && typeof v === 'object' ? clone(v) : v; } return r; };
/** same result as the sim's clone but drops the event list and copies the flat number arrays in one go */
export function copy(s) {
  const r = {};
  for (const k in s) {
    const v = s[k];
    if (v === null || typeof v !== 'object') r[k] = v;
    else if (k === 'fl' || k === 'ft') r[k] = v.slice();
    else if (k === 'ev') r[k] = [];
    else if (k === 'f' || k === 'o') { const n = v.length, a = new Array(n); for (let i = 0; i < n; i++) a[i] = flat(v[i]); r[k] = a; } else r[k] = clone(v);
  }
  return r;
}
export const lim = (v, a, b) => (v < a ? a : v > b ? b : v);
export const now = () => (typeof performance !== 'undefined' ? performance.now() : Date.now());
/** key of an action, so equal choices share one simulation */
export function keyOf(a) { let k = a.m; for (const n in a.p) k += ',' + a.p[n]; return k + '|' + (a.fe ? 1 : 0) + (a.m === 'keep' ? ',' + a.dx + ',' + a.dy : ''); }
