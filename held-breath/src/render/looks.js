// Registers the element looks. Loaded one by one while they are being written, so that a missing file only means a stand-in.
import { registerLook } from './rig.js';
export const looksReady = Promise.all(['earth', 'water', 'fire', 'air'].map((k) => import(`./el/${k}.js`).then((m) => registerLook(m.default), (e) => console.warn('look', k, e.message))));
