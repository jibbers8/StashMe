uniform sampler2D uLight;
uniform vec3 uFog;
uniform float uHaze;    // how far off everything has gone half way into it

/** The game's own light for a place: flames one way, daylight the other. */
vec3 lamp(vec2 l) {
    return texture2D(uLight, (l * 15.0 + 0.5) / 16.0).rgb;
}

/** The way the game shades the sides of a block, for things that are not square to the world. */
float side(vec3 n) {
    vec3 q = n * n;
    return q.x * 0.6 + q.z * 0.8 + q.y * (n.y > 0.0 ? 1.0 : 0.5);
}

vec3 haze(vec3 c, vec3 rel) {
    float d = length(rel) / uHaze;
    return mix(c, uFog, 1.0 - exp2(-d * d));
}

float dice(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

/** How bright the sap is: a hard front, and a tail behind it. In steps, like everything else here. */
float sap(float at, float pulse) {
    float d = pulse - at;
    return d < 0.0 ? 0.0 : floor(exp(-d * 0.30) * 5.0 + 0.6) / 5.0;
}
