// How the walls breathe. Whatever hangs on a wall has to ask the same question and get the same answer.
uniform float uTime;
const float K = 0.0245436926;  // a full turn in 256 blocks

/** 0 empty, 1 full. In, a rest, and out again, a little later the further along you look. */
float lung(vec3 w) {
    float a = sin(uTime * 0.95 + K * (3.0 * w.x + 2.0 * w.z + 2.0 * w.y)) * 0.5 + 0.5;
    return a * a * (3.0 - 2.0 * a);
}

float swell(vec3 w) {
    return mix(-0.27, 0.13, lung(w));
}

uniform mat4 uShadow;   // from the eye to the shadow map
varying vec3 vShade;

void shade(vec3 rel) {
    vShade = (uShadow * vec4(rel, 1.0)).xyz;
}
