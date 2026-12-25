// Balance harness: the computer plays every matchup against itself and we count what happened.
//   node tools/balance.mjs [--games 24] [--level 1] [--levelb 1 (-1 = random)] [--a earth,fire] [--b air] [--sims 90] [--seed 1] [--workers 4] [--moves 1] [--mirrors 0] [--replay file.json]
//   --append 1 adds to tools/out/games.json with fresh seeds, so a long measurement can be split into short runs
//   --quick 1 plays quick duels: every move, short rounds. --quick 8: the same with eight moves each
//   node tools/balance.mjs --fair 60    checks that neither seat has an edge
// Prints a report and writes tools/out/balance.json. Every engine error comes with a seed and an input log that replays it.
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads';
import { mkdirSync, writeFileSync, readFileSync, existsSync } from 'node:fs';
import { cpus } from 'node:os';
import { fileURLToPath } from 'node:url';
import * as S from '../src/sim/index.js';
import * as AI from '../src/ai/index.js';
import { makeRng } from '../src/ai/util.js';

const ALL = ['earth', 'water', 'fire', 'air'], here = (p) => fileURLToPath(new URL(p, import.meta.url));
async function load() { const ok = [], bad = {}; for (const k of ALL) { if (!existsSync(here('../src/fighters/' + k + '.js'))) { bad[k] = 'missing'; continue; } try { await import('../src/fighters/' + k + '.js'); if (S.FIGHTERS[k]) ok.push(k); } catch (e) { bad[k] = String(e.message); } } return { ok, bad }; }

// ───────────── one game ─────────────
/** marks each object hit with the object behind it, so damage can be credited to the move that made it. Cosmetic data only. */
function tagHits() {
  for (const k in S.OBJECTS) { const D = S.OBJECTS[k]; if (!D.hit || D.tagged) continue; D.tagged = 1; const was = D.landed;
    D.landed = function (s, o, v, r) { for (let n = s.ev.length - 1; n >= 0; n--) if (s.ev[n].e === r && s.ev[n].i === v.i) { s.ev[n].oid = o.id; break; } if (was) was.call(D, s, o, v, r); }; }
}
export function playGame({ a, b, seed, levels, sims, quick }) {
  const cfg = { a, b, seed, ...(quick ? { mods: { w: quick === 8 ? ['quick'] : ['quick', 'all'] } } : {}) }, s = S.createMatch(cfg), log = [], mem = [AI.newMemory(), AI.newMemory()], rng = [makeRng(seed * 7919 + 1), makeRng(seed * 7919 + 2)];
  const g = { a, b, seed, win: -1, over: 0, turns: 0, tick: 0, dec: [0, 0], ms: 0, sims: 0, use: [{}, {}], combos: [], dmg: [0, 0], errors: [], hp: [0, 0] };
  const cur = [null, null], made = {}, chain = [0, 0], sum = [0, 0], with_ = [[], []], close = (v) => { if (chain[v]) g.combos.push([chain[v], sum[v], 1 - v, sum[v] / s.f[v].maxhp, with_[v].join(' > ')]); chain[v] = 0; sum[v] = 0; with_[v] = []; }; let where = 'commit';
  const rec = (i, m) => (g.use[i][m] ??= { n: 0, hit: 0, block: 0, dmg: 0, land: 0 });
  const read = (q) => { for (const e of q.ev) {
    if (e.e === 'spawn' && e.own >= 0) made[e.id] = cur[e.own];
    if (e.e === 'hit' || e.e === 'block' || e.e === 'perfect') { const i = e.e !== 'hit' || e.by !== e.i ? 1 - e.i : -1, u = (e.oid && made[e.oid]) || (e.by === i || e.e !== 'hit' ? cur[i] : null); if (u && i >= 0 && u.i === i) { if (e.e === 'hit') { if (!u.hit) rec(i, u.m).hit++; u.hit = 1; rec(i, u.m).dmg += e.dmg; rec(i, u.m).land++; } else if (!u.blk) { u.blk = 1; rec(i, u.m).block++; } } }
    if (e.e === 'hit') { if (e.n <= 1) close(e.i); chain[e.i] = e.n; sum[e.i] += e.dmg; const m = ((e.oid && made[e.oid]) || cur[1 - e.i])?.m; if (m && with_[e.i].at(-1) !== m) with_[e.i].push(m); }
    if (e.e === 'slam' && cur[1 - e.i]) { rec(1 - e.i, cur[1 - e.i].m).dmg += e.dmg; sum[e.i] += e.dmg; }
  } };
  try {
    while (!s.over && g.turns < 1200) {
      const acts = [null, null]; where = 'ai';
      for (const i of [0, 1]) { if (levels[i] < 0) { acts[i] = anything(s, i, rng[i]); continue; } const out = {}, t = performance.now(); acts[i] = AI.decide(s, i, { level: levels[i], maxSims: sims, rng: rng[i], memory: mem[i], out, onError: (e, _, A) => { if (g.errors.length < 3) g.errors.push({ where: 'rollout', msg: String(e.message), at: String(e.stack).split('\n')[1]?.trim(), seed, a, b, log: log.concat([A]) }); } }); g.ms += performance.now() - t; g.sims += out.sims || 0; g.dec[i]++; }
      const before = S.clone(s); where = 'commit'; const used = [0, 1].map((i) => S.sanitize(s, i, acts[i])); log.push(used); S.commit(s, used.map((u) => ({ ...u, p: { ...u.p } })));
      for (const i of [0, 1]) { const m = used[i].m; if (m !== 'keep') { cur[i] = { m, i, hit: 0, blk: 0 }; rec(i, m).n++; } else if (!cur[i]) cur[i] = { m: 'keep', i, hit: 0, blk: 0 }; if (acts[i] && acts[i].m !== m) g.errors.push({ where: 'illegal', msg: acts[i].m + ' became ' + m, seed, a, b, log: log.slice() }); }
      read(s); where = 'step'; const n = S.run(s, 600, read);
      if (n >= 600 && !s.over && !S.isOpen(s)) throw new Error('turn never reopened: ' + s.f.map((f) => f.st + ' ' + f.m + ' t' + f.t).join(' / '));
      for (const f of s.f) for (const k of ['x', 'y', 'vx', 'vy', 'hp', 'spirit', 'breath', 'poise', 'rupture', 'stun']) if (!Number.isFinite(f[k])) throw new Error('not a number: ' + f.kind + '.' + k);
      AI.observe(mem[0], before, used, 1); AI.observe(mem[1], before, used, 0); g.turns++;
    }
    if (!s.over) g.errors.push({ where: 'length', msg: 'no end after 1200 turns', seed, a, b, log });
    if (seed % 8 === 1) { let q = S.createMatch(cfg); for (const l of log) { q = JSON.parse(JSON.stringify(q)); S.playTurn(q, l); } if (S.hash(q) !== S.hash(s)) g.errors.push({ where: 'determinism', msg: 'replaying the log through JSON gives another result', seed, a, b, log }); }
  } catch (e) { g.errors.push({ where, msg: String(e.message), at: String(e.stack).split('\n')[1]?.trim(), seed, a, b, log }); }
  for (const i of [0, 1]) close(i);
  g.win = s.win; g.over = s.over; g.tick = s.tick; g.hp = s.f.map((f) => f.hp / f.maxhp); g.log = undefined; return g;
}

/** level -1: any legal move, any parameters. The floor every real level must beat. */
function anything(s, i, r) { const L = S.legal(s, i).filter((q) => !q.why), m = L[Math.floor(r() * L.length)].id, p = {}; for (const q of S.moveDef(s.f[i], m).params) for (const k of ['', 'r', 'x', 'y']) p[q.id + k] = Math.floor(r() * 361) - 180; return S.sanitize(s, i, { m, p, dx: Math.floor(r() * 201) - 100, dy: Math.floor(r() * 201) - 100 }); }

// ───────────── worker ─────────────
if (!isMainThread) {
  await load(); tagHits(); for (const k of new Set(workerData.kinds)) await AI.warm([k]);
  parentPort.on('message', (job) => { if (!job) return process.exit(0); parentPort.postMessage(playGame(job)); });
  parentPort.postMessage('ready');
} else await main();

async function main() {
  const arg = (n, d) => { const k = process.argv.indexOf('--' + n); return k < 0 ? d : process.argv[k + 1]; };
  const { ok, bad } = await load();
  if (arg('replay')) return replay(JSON.parse(readFileSync(arg('replay'), 'utf8')));
  if (arg('fair')) return fair(arg('a') ? arg('a').split(',') : ok, +arg('fair'));
  for (const k in bad) console.log('! ' + k + ' did not load: ' + bad[k]);
  const A = (arg('a') ? arg('a').split(',') : ok).filter((k) => ok.includes(k)), B = (arg('b') ? arg('b').split(',') : ok).filter((k) => ok.includes(k));
  const games = +arg('games', 24), level = +arg('level', 1), levelb = +arg('levelb', level), sims = arg('sims') ? +arg('sims') : undefined, seed0 = +arg('seed', 1);
  const keep = arg('append') && existsSync(here('out/games.json')) ? JSON.parse(readFileSync(here('out/games.json'), 'utf8')) : [], from = keep.reduce((p, g) => Math.max(p, g.seed + 1), seed0);
  const jobs = []; for (let n = 0; n < games; n++) for (const a of A) for (const b of B) if (a !== b || arg('mirrors') !== '0') jobs.push({ a, b, seed: from + n, levels: [level, levelb], sims, quick: +(arg('quick') || 0) });
  const total = jobs.length, res = [], t0 = Date.now(), W = Math.min(+arg('workers', cpus().length), total) || 1; if (!total) return console.log('Nothing to play.');
  await new Promise((done) => { let live = W; for (let w = 0; w < W; w++) { const k = new Worker(fileURLToPath(import.meta.url), { workerData: { kinds: [...A, ...B] } });
    const next = () => { const j = jobs.shift(); if (j) k.postMessage(j); else { k.terminate(); if (!--live) done(); } };
    k.on('message', (m) => { if (m !== 'ready') { res.push(m); if (process.stderr.isTTY) process.stderr.write('\r' + res.length + '/' + total + ' '); } next(); });
    k.on('error', (e) => { console.log('worker failed: ' + e.message); if (!--live) done(); }); } });
  if (arg('append')) { mkdirSync(here('out'), { recursive: true }); res.push(...keep); writeFileSync(here('out/games.json'), JSON.stringify(res)); }
  report(res, { A, B, games, level, levelb, sims, secs: (Date.now() - t0) / 1000 }, +arg('moves', 1));
}
function replay(r) { // {a,b,seed,log}: runs a repro and lets the error surface
  const s = S.createMatch(r); for (const l of r.log) { S.playTurn(s, l); if (!S.isOpen(s) && !s.over) throw new Error('turn never reopened at tick ' + s.tick); } console.log('replayed', r.log.length, 'turns, tick', s.tick, 'hp', s.f.map((f) => f.hp));
}

/** plays mirrors twice with the seats swapped: the results must be mirror images. Lists moves involved when they are not. */
function fair(kinds, N) {
  for (const k of kinds) {
    const pairs = {}, one = {}; let broke = 0, turns = 0;
    for (let g = 1; g <= N; g++) {
      const s = S.createMatch({ a: k, b: k, seed: g }), q = S.createMatch({ a: k, b: k, seed: g }), r = makeRng(g * 13);
      for (let n = 0; n < 120 && !s.over; n++) {
        const u = [0, 1].map((i) => anything(s, i, r)), was = s.f.map((f) => f.m), flip = (a) => { const p = { ...a.p }; for (const d of S.moveDef(s.f[0], a.m).params) if (d.type === 'pad') p[d.id + 'x'] *= -1; return { ...a, p, dx: -a.dx }; };
        const w = [flip(u[1]), flip(u[0])]; S.playTurn(s, u.map((a) => ({ ...a, p: { ...a.p } }))); S.playTurn(q, w); turns++;
        const d = new Set(); for (const i of [0, 1]) { const f = s.f[i], h = q.f[1 - i]; if (Math.abs(f.hp - h.hp) > 0.01) d.add('hp'); if (Math.abs(f.x + h.x) > 0.01) d.add('x'); if (Math.abs(f.y - h.y) > 0.01) d.add('y'); if (f.st !== h.st) d.add('state'); }
        if (d.size) { broke++; const ms = u.map((a, i) => (a.m === 'keep' ? (was[i] || 'stunned') + ' (going on)' : a.m)); (pairs[ms.slice().sort().join(' + ')] ??= []).push(`seed ${g} turn ${n}: ${[...d].join(', ')}`); for (const m of new Set(u.map((a, i) => (a.m === 'keep' ? was[i] : a.m)))) if (m) one[m] = (one[m] || 0) + 1; break; }
      }
    }
    console.log(`${k}: ${broke} of ${N} games stop being mirror images (${turns} turns)`); const top = (o, f) => Object.entries(o).sort((a, b) => f(b[1]) - f(a[1]));
    if (broke) { console.log('  moves involved: ' + top(one, (v) => v).slice(0, 8).map((q) => q.join(' ')).join(', ')); for (const [m, v] of top(pairs, (v) => v.length).slice(0, 5)) console.log('  ' + m + '  [' + v[0] + ']'); }
  }
}

// ───────────── report ─────────────
function report(res, o, showMoves) {
  const pct = (v) => (v * 100).toFixed(0).padStart(4) + '%', avg = (L, f) => (L.length ? L.reduce((p, q) => p + f(q), 0) / L.length : 0), pad = (v, n) => String(v).padEnd(n), num = (v, n, d = 0) => v.toFixed(d).padStart(n);
  const score = (g) => (g.win === 2 || g.win < 0 ? 0.5 : g.win === 0 ? 1 : 0), cell = (a, b) => res.filter((g) => g.a === a && g.b === b), json = { options: o, matrix: {}, fighters: {}, moves: {}, errors: [] };
  console.log(`\n${res.length} games, level ${o.level}${o.levelb !== o.level ? ' (first) against ' + o.levelb : ''}${o.sims ? ', ' + o.sims + ' sims' : ''}, ${o.secs.toFixed(0)} s, ${(res.reduce((p, g) => p + g.ms, 0) / res.reduce((p, g) => p + g.dec[0] + g.dec[1], 0)).toFixed(1)} ms per decision`);
  console.log('\nWin rate of the row (first seat) against the column\n' + pad('', 8) + o.B.map((b) => pad(b, 8)).join('') + 'all');
  for (const a of o.A) { json.matrix[a] = {}; console.log(pad(a, 8) + o.B.map((b) => { const v = avg(cell(a, b), score); json.matrix[a][b] = v; return pad(pct(v), 8); }).join('') + pct(avg(res.filter((g) => g.a === a), score))); }
  json.first = avg(res, score); console.log(`First seat overall ${pct(json.first).trim()} (+-${(100 / Math.sqrt(res.length || 1)).toFixed(0)})`);
  const kinds = [...new Set([...o.A, ...o.B])];
  if (kinds.length > 1) { console.log('\nBoth seats together, mirrors left out'); for (const k of kinds) { const L = res.filter((g) => (g.a === k) !== (g.b === k)), v = avg(L, (g) => (g.a === k ? score(g) : 1 - score(g))); json.fighters[k] = { win: v, games: L.length }; console.log('  ' + pad(k, 8) + pct(v) + '  of ' + L.length + (L.length ? '  (+-' + (100 / Math.sqrt(L.length)).toFixed(0) + ')' : '')); } }
  if (kinds.length > 1) { console.log('\nPairs, both seats: wins of the first name, and its average health lead'); json.pairs = {}; kinds.forEach((a, n) => kinds.slice(n + 1).forEach((b) => { const L = res.filter((g) => (g.a === a && g.b === b) || (g.a === b && g.b === a)); if (!L.length) return; const w = avg(L, (g) => (g.a === a ? score(g) : 1 - score(g))), h = avg(L, (g) => (g.a === a ? 1 : -1) * (g.hp[0] - g.hp[1])); json.pairs[a + '-' + b] = { win: w, lead: h, games: L.length }; console.log('  ' + pad(a + ' v ' + b, 16) + pct(w) + '  ' + (h >= 0 ? '+' : '') + (h * 100).toFixed(0).padStart(2) + '%  of ' + L.length + (w < 0.42 || w > 0.58 ? '  <- outside 42 to 58' : '')); })); }
  const C = res.flatMap((g) => g.combos), over = avg(res, (g) => (g.over === 2 ? 1 : 0));
  Object.assign(json, { turns: avg(res, (g) => g.turns), ticks: avg(res, (g) => g.tick), timeouts: over, draws: avg(res, (g) => (g.win === 2 ? 1 : 0)), openings: avg(res, (g) => g.combos.length), comboHits: avg(C, (c) => c[0]), comboDmg: avg(C, (c) => c[1]), longest: Math.max(0, ...C.map((c) => c[0])), biggest: Math.max(0, ...C.map((c) => c[1])) });
  console.log(`\nTurns ${json.turns.toFixed(0)}, ticks ${json.ticks.toFixed(0)} (${(json.ticks / 60).toFixed(0)} s), time limit ${pct(over).trim()}, draws ${pct(json.draws).trim()}\nOpenings per game ${json.openings.toFixed(1)}, combo ${json.comboHits.toFixed(2)} hits and ${json.comboDmg.toFixed(0)} damage on average, longest ${json.longest} hits, biggest ${json.biggest}`);
  const turns = res.map((g) => g.turns).sort((a, b) => a - b); console.log(`Median ${turns[turns.length >> 1]} turns; under 12 turns: ${turns.filter((t) => t < 12).length} of ${turns.length}`);
  console.log('Largest openings, share of a full bar'); for (const k of new Set([...o.A, ...o.B])) { const L = res.flatMap((g) => g.combos.filter((c) => (c[2] ? g.b : g.a) === k)).sort((a, b) => b[3] - a[3]); console.log(`  ${k}: ${L.filter((c) => c[3] > 0.45).length} of ${L.length} above 45%; ` + L.slice(0, 3).map((c) => `${(c[3] * 100).toFixed(0)}% ${c[4]}`).join(' | ')); }
  if (o.A.length * o.B.length > 1) { console.log('\nPer matchup: turns / seconds / share ending on time'); for (const a of o.A) console.log('  ' + pad(a, 8) + o.B.map((b) => { const L = cell(a, b); return pad(`${avg(L, (g) => g.turns).toFixed(0)} / ${(avg(L, (g) => g.tick) / 60).toFixed(0)} / ${pct(avg(L, (g) => (g.over === 2 ? 1 : 0))).trim()}`, 18); }).join('')); }
  for (const k of kinds) {
    const T = {}; for (const g of res) for (const i of [0, 1]) if ((i ? g.b : g.a) === k) for (const m in g.use[i]) { const t = (T[m] ??= { n: 0, hit: 0, block: 0, dmg: 0, land: 0 }), u = g.use[i][m]; for (const q in t) t[q] += u[q]; }
    const all = Object.values(T).reduce((p, t) => p + t.n, 0) || 1, dmg = Object.values(T).reduce((p, t) => p + t.dmg, 0) || 1, byId = S.FIGHTERS[k].byId, rows = Object.keys(T).sort((a, b) => T[b].n - T[a].n);
    const never = S.FIGHTERS[k].moves.filter((m) => !m.hidden && !T[m.id]).map((m) => m.id), rare = rows.filter((m) => byId[m] && T[m].n / all < 0.004), heavy = rows.filter((m) => byId[m] && byId[m].cat !== 'move' && (T[m].n / all > 0.2 || T[m].dmg / dmg > 0.3));
    json.moves[k] = Object.fromEntries(rows.map((m) => [m, { ...T[m], use: T[m].n / all, hitRate: T[m].hit / (T[m].n || 1), dmgPerUse: T[m].dmg / (T[m].n || 1), dmgShare: T[m].dmg / dmg }])); json.fighters[k] = { ...json.fighters[k], never, rare, heavy };
    if (showMoves) { console.log(`\n${k}: move            use   hit block dmg/use dmg/hit  of all damage`); for (const m of rows) console.log('  ' + pad(m, 18) + num((T[m].n / all) * 100, 5, 1) + '%' + (T[m].hit || T[m].block ? pct(T[m].hit / T[m].n) + ' ' + pct(T[m].block / T[m].n) + num(T[m].dmg / T[m].n, 8, 0) + num(T[m].land ? T[m].dmg / T[m].land : 0, 8, 0) + num((T[m].dmg / dmg) * 100, 8, 0) + '%' : '')); }
    console.log(`${k}: never used: ${never.join(', ') || 'none'} | under 0.4%: ${rare.join(', ') || 'none'} | over 20% of uses or 30% of damage: ${heavy.join(', ') || 'none'}`);
  }
  const errs = {}; for (const g of res) for (const e of g.errors) (errs[e.where + ': ' + e.msg + ' ' + (e.at || '')] ??= []).push(e);
  const keys = Object.keys(errs); console.log(keys.length ? '\nERRORS' : '\nNo engine errors.'); mkdirSync(here('out'), { recursive: true });
  keys.forEach((k, n) => { const e = errs[k].sort((a, b) => a.log.length - b.log.length)[0], file = here('out/repro' + n + '.json'); writeFileSync(file, JSON.stringify({ a: e.a, b: e.b, seed: e.seed, stage: 0, log: e.log })); console.log(`  x${errs[k].length} ${k}\n    ${e.a} v ${e.b}, seed ${e.seed}, ${e.log.length} turns: node tools/balance.mjs --replay ${file}`); json.errors.push({ key: k, count: errs[k].length, a: e.a, b: e.b, seed: e.seed, log: e.log }); });
  writeFileSync(here('out/balance.json'), JSON.stringify(json)); console.log('\nWrote ' + here('out/balance.json'));
}
