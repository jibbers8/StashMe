// Registers the four element looks.
import { registerLook } from './rig.js';
import earth from './el/earth.js';
import water from './el/water.js';
import fire from './el/fire.js';
import air from './el/air.js';
for (const look of [earth, water, fire, air]) registerLook(look);
export const looksReady = Promise.resolve();
