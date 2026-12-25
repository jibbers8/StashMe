// Things no single element owns.
import { defineObject } from './registry.js';
import { spawn, status } from './engine.js';
import { clamp } from './math.js';

// Steam: hides the forecast inside it (objects with `veil` cover the ghost, never the real playback). Scalds nobody.
defineObject('steam', {
  mat: 'steam', w: 110, h: 110, life: 300, max: 6, zone: 1, veil: 1,
  tick(s, o) { o.x += o.d.vx || 0; o.y += o.d.vy || 0; if (o.d.vx) o.d.vx *= 0.96; if (o.d.vy) o.d.vy *= 0.96; },
  on: {
    force(s, o, pow, q) { o.d.vx = clamp((o.d.vx || 0) + (q.dx || 0) * 5 * pow, -12, 12); o.d.vy = (o.d.vy || 0) + (q.dy || 0) * 3 * pow; },
    cold(s, o) { o.life = Math.min(o.life, o.t + 1); s.ev.push({ e: 'freeze', x: o.x, w: o.w }); },
    charge(s, o) { for (const f of s.f) if (Math.abs(f.x - o.x) < o.w / 2 + 14 && Math.abs(f.y - 46 - o.y) < o.h / 2 + 40) status(s, f, 'slow', 60); },
  },
});
export { spawn };
