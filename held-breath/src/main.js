// Wiring only: build the long-lived services once and hand them to the shell.
import './fighters/index.js';
import { createRenderer } from './render/renderer.js';
import { createMatchView } from './ui/match/index.js';
import { startShell } from './ui/shell/index.js';
import { createAudio } from './audio/index.js';
import { createNet } from './net/index.js';

const boot = document.getElementById('boot');
try {
  const renderer = createRenderer(document.getElementById('stage'));
  const audio = createAudio();
  const unlock = () => audio.unlock();
  // a finger only counts as permission for sound once it lifts; a mouse button and a key count at once
  for (const t of ['pointerdown', 'pointerup', 'touchend', 'click', 'keydown']) addEventListener(t, unlock, { passive: true, capture: true });
  addEventListener('resize', () => renderer.resize());
  document.addEventListener('visibilitychange', () => (document.hidden ? audio.suspend?.() : audio.resume?.()));
  startShell(document.getElementById('ui'), { renderer, audio, matchView: createMatchView, net: createNet() });
  boot.remove();
} catch (err) {
  console.error(err);
  boot.textContent = 'Held Breath could not start: ' + err.message;
}
