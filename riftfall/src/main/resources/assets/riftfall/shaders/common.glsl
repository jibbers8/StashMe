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

// Light that comes up through water, wherever there is enough of it.
uniform vec4 uPool;     // from the eye to the middle of it, and how far it reaches, or nothing
uniform vec3 uDeep[6];  // where it comes up, from that middle, and how strongly
uniform float uPoolTime;

/** Bright lines that never lie still. */
float web(vec2 p, float t) {
    p = p * 2.5 + 0.8 * vec2(sin(p.y * 1.7 + t * 0.7), cos(p.x * 1.5 - t * 0.6));
    float a = abs(sin(p.x + 1.2 * sin(p.y * 0.8 + t * 0.5))), b = abs(sin(p.y * 0.9 + 1.2 * sin(p.x * 0.7 - t * 0.4)));
    return 1.0 - min(a, b);
}

/** @param below how much of a surface looks down or sideways rather than up */
vec3 pool(vec3 rel, float below) {
    if (uPool.w < 0.5) return vec3(0.0);
    vec3 q = rel - uPool.xyz;
    if (max(abs(q.x), abs(q.z)) > uPool.w + 1.6 || q.y < -0.6) return vec3(0.0);
    float k = 0.2;
    for (int i = 0; i < 6; i++) {
        vec2 d = q.xz - uDeep[i].xy;
        k += uDeep[i].z * exp(-dot(d, d) * 0.022);
    }
    k = min(k, 0.8);
    float up = max(q.y, 0.0), t = floor(uPoolTime * 10.0) / 10.0;
    q = (floor(q * 16.0) + 0.5) / 16.0;
    float net = step(0.72, web(q.xz + q.y * vec2(0.55, 0.45), t));
    return vec3(0.34, 0.80, 0.64) * k * exp(-up * 0.24) * (0.30 + 0.75 * net) * (q.y < 0.12 ? 1.0 : below);
}
