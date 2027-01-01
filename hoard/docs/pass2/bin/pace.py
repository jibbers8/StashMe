"""How much of a window has been used since the start: units (input + 5 output + .1 cache read + 2 cache write), 126 M is a whole window by the 74% the user read off at 00:00 UTC on 1 January."""
import collections
import glob
import json
import os
import sys
import time

B = '/tmp/claude-0/s/378426959018/scratchpad/hoard/burst'
FULL = 126e6
start = float(sys.argv[1]) if len(sys.argv) > 1 else float(open(B + '/start').read())
iso = time.strftime('%Y-%m-%dT%H:%M:%S', time.gmtime(start))
seen, who, last = set(), collections.Counter(), {}
for f in glob.glob('/root/.claude/projects/-home-user-StashMe/**/*.jsonl', recursive=True):
    if os.path.getmtime(f) < start:
        continue
    for l in open(f, errors='ignore'):
        if '"usage"' not in l:
            continue
        try:
            j = json.loads(l)
        except ValueError:
            continue
        m = j.get('message') or {}
        u = m.get('usage') if isinstance(m, dict) else None
        t = j.get('timestamp', '')
        if not u or t < iso or m.get('id') in seen:
            continue
        seen.add(m.get('id'))
        a = os.path.basename(f)[:14]
        who[a] += u.get('input_tokens', 0) + 5 * u.get('output_tokens', 0) + .1 * u.get('cache_read_input_tokens', 0) + 2 * u.get('cache_creation_input_tokens', 0)
        last[a] = max(last.get(a, ''), t)
used, mins = sum(who.values()), max((time.time() - start) / 60, .1)
now = time.strftime('%Y-%m-%dT%H:%M:%S', time.gmtime(time.time() - 120))
print('%.1f min: %.1f M units, about %d%% of a window; %.2f M a minute; %d of %d agents active in the last two minutes; at this rate %d%% after 20 min'
      % (mins, used / 1e6, 100 * used / FULL, used / mins / 1e6, sum(t > now for t in last.values()), len(who), 100 * used / mins * 20 / FULL))
