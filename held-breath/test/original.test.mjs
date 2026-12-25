// The game must stand on its own names and wording. This scans everything a player or reader could see in the source.
import test from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';
const root = fileURLToPath(new URL('..', import.meta.url));
const walk = (d) => (existsSync(d) ? readdirSync(d, { withFileTypes: true }).flatMap((e) => (e.isDirectory() ? walk(join(d, e.name)) : [join(d, e.name)])) : []);
const BANNED = [
  /\b(water|earth|fire|air|metal|lava|blood|sand|lightning)[ -]?bend/i, /\bbender(s)?\b/i, /\bavatar\b/i, /\bairbender\b/i,
  /\b(aang|katara|sokka|toph|zuko|azula|iroh|korra|appa|momo)\b/i, /\b(fire nation|earth kingdom|water tribe|air nomad)/i, /\bneutral jing\b/i,
  /\byomi\b/i, /\bhustle\b/i,
];
test('no borrowed names or terms in the shipped source', () => {
  const files = [join(root, 'index.html'), ...walk(join(root, 'src')), ...walk(join(root, 'css'))].filter((f) => /\.(js|css|html|md)$/.test(f));
  assert.ok(files.length > 5); const bad = [];
  for (const f of files) readFileSync(f, 'utf8').split('\n').forEach((l, i) => { for (const r of BANNED) if (r.test(l)) bad.push(`${f.slice(root.length)}:${i + 1} ${l.trim().slice(0, 90)}`); });
  assert.deepEqual(bad, []);
});
