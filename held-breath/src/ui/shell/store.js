// Settings and saved fights. Everything survives a browser that refuses localStorage: then it simply lasts until the tab closes.
import { RULES } from '../../sim/index.js';
const KEY = 'held-breath/1/';
const mem = {};
export function read(name, dflt) {
  try { const v = localStorage.getItem(KEY + name); if (v !== null) return JSON.parse(v); } catch { /* fall through */ }
  return name in mem ? mem[name] : dflt;
}
export function write(name, v) {
  mem[name] = v;
  try { localStorage.setItem(KEY + name, JSON.stringify(v)); return true; } catch { return false; }
}
/** true when nothing of this game has ever been kept here. The match screen writes its own page as soon as it opens, also in a first
    fight that somebody walked out of, so that one does not count. Where nothing can be kept, every visit is the first */
export function untouched() {
  try { for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (k.startsWith('held-breath') && k !== KEY + 'match') return false; } } catch { /* a page that may not look */ }
  return !Object.keys(mem).length;
}

export const DEFAULTS = {
  master: 80, sfx: 90, music: 60, speed: 'film', flashes: true, motion: true, text: 100, forecast: true, keys: {}, rev: 2,
};
const prefersCalm = () => { try { return matchMedia('(prefers-reduced-motion: reduce)').matches; } catch { return false; } };

export function createSettings({ audio, renderer }) {
  const saved = read('settings', null); if (saved && !saved.rev) { if (saved.speed === 1) delete saved.speed; saved.rev = 2; } // before revision 2 there was no cinematic pace, and 1 was the default
  const v = { ...DEFAULTS, ...(prefersCalm() ? { motion: false, flashes: false } : {}), ...(saved && typeof saved === 'object' ? saved : {}) };
  v.keys = { ...(v.keys || {}) };
  const subs = new Set();
  // `values` is one live object: the match view may keep a reference and always read the current choice
  const api = {
    values: v,
    get: (k) => v[k],
    set(k, x) { v[k] = x; write('settings', v); apply(); for (const f of subs) f(v, k); },
    reset() { const keep = Object.keys(v); for (const k of keep) delete v[k]; Object.assign(v, DEFAULTS, { keys: {} }); write('settings', v); apply(); for (const f of subs) f(v, ''); },
    watch(f) { subs.add(f); return () => subs.delete(f); },
    apply,
  };
  function apply() {
    const e = document.documentElement;
    e.style.fontSize = (16 * v.text) / 100 + 'px';
    e.dataset.text = String(v.text); e.dataset.motion = v.motion ? 'full' : 'calm'; e.dataset.flashes = v.flashes ? 'full' : 'calm';
    try { audio?.setVolume?.({ master: v.master / 100, sfx: v.sfx / 100, music: v.music / 100 }); } catch (err) { console.warn(err); }
    try { renderer?.setComfort?.({ flashes: v.flashes, motion: v.motion }); } catch (err) { console.warn(err); }
    e.dispatchEvent(new CustomEvent('held-breath:settings', { detail: v }));
  }
  apply();
  return api;
}

// ───────────── saved fights: {code, rules, a, b, stage, win, turns, ticks, at, names} ─────────────
const MAX = 20;
export const listReplays = () => { const l = read('replays', []); return Array.isArray(l) ? l.filter((r) => r && typeof r.code === 'string') : []; };
/** recorded under other rules: kept in the list, but it can no longer be shown as it happened */
export const outgrown = (r) => (r.rules ?? 1) !== RULES;
export function saveReplay(entry) {
  entry = { ...entry, rules: RULES };
  const l = listReplays().filter((r) => r.code !== entry.code); l.unshift(entry);
  // a long fight can meet the storage quota: drop the oldest until it fits
  let n = Math.min(l.length, MAX); while (n > 0 && !write('replays', l.slice(0, n))) { if (mem.replays) break; n--; }
}
export const dropReplay = (code) => write('replays', listReplays().filter((r) => r.code !== code));
