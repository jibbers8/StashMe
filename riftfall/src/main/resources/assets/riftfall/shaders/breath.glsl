// How the walls breathe. Whatever hangs on a wall has to ask the same question and get the same answer.
uniform float uTime;
uniform vec3 uHeart;    // from the eye to the middle of the room, at the height of its doors
uniform float uCalm;    // how much of any of it is done here
uniform float uPulse;   // how far the last beat has got

/** How far the sap has come by the time it reaches a place: out along the floor, up, and in again under the roof. */
float stream(vec3 rel) {
    vec3 q = rel - uHeart;
    float r = length(q.xz);
    return q.y < 11.5 ? min(r, 10.5) + max(q.y, 0.0) : 22.0 + max(10.5 - r, 0.0);
}
const float K = 0.0245436926;  // a full turn in 256 blocks

/** 0 empty, 1 full. In, a rest, and out again, a little later the further along you look. */
float lung(vec3 w) {
    float a = sin(uTime * 1.55 + K * (13.0 * w.x + 11.0 * w.z + 9.0 * w.y)) * 0.5 + 0.5;
    return a * a * (3.0 - 2.0 * a);
}

float swell(vec3 w) {
    return mix(-0.30, 0.20, lung(w)) * uCalm;
}

/** The lump that goes along with the beat. */
float lump(vec3 rel) {
    float d = stream(rel) - uPulse + 1.0;
    return 0.34 * exp(-d * d * 0.22) * uCalm;
}
