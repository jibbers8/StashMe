// Decides who is drawing on the one shared canvas, and where on the page that canvas sits.
export function createStage(renderer, root, settings) {
  const canvas = renderer?.canvas || document.getElementById('stage') || root.parentElement?.querySelector('canvas') || null;
  let raf = 0, job = null, last = 0, place = '';
  const loop = (now) => {
    raf = requestAnimationFrame(loop);
    const dt = Math.min(0.1, (now - last) / 1000 || 0); last = now;
    if (document.hidden) return;
    try { job?.(dt, now / 1000); } catch (err) { console.error(err); job = null; }
  };
  const api = {
    canvas, renderer,
    /** run fn(dt seconds, clock seconds) every frame until somebody else takes over */
    run(fn) { job = fn; last = performance.now(); if (!raf) raf = requestAnimationFrame(loop); },
    idle() { job = null; if (raf) cancelAnimationFrame(raf); raf = 0; api.cover(null); },
    /** place the canvas: CSS insets, or null for the whole window */
    frame(css) {
      if (!canvas) return; const key = JSON.stringify(css); if (key === place) return; place = key;
      for (const k of ['left', 'top', 'right', 'bottom', 'width', 'height']) canvas.style[k] = '';
      if (css) Object.assign(canvas.style, css);
      renderer?.resize?.();
    },
    /** how much of the window the interface hides, in CSS pixels per side: the fight is framed in what is left.
        css: place the canvas somewhere other than the whole window as well */
    cover(q, css = null) {
      if (renderer?.setInsets) { api.frame(css); renderer.setInsets(q || {}); return; }
      if (!q) { api.frame(null); return; } const { left = 0, right = 0, top = 0, bottom = 0 } = q; // a renderer that cannot reframe gets a smaller canvas
      api.frame({ left: left + 'px', top: top + 'px', width: `calc(100% - ${left + right}px)`, height: `calc(100% - ${top + bottom}px)` });
    },
    comfort: () => ({ flashes: settings.get('flashes'), motion: settings.get('motion') }),
    destroy() { api.idle(); },
  };
  return api;
}
