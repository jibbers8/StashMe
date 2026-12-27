uniform sampler2D uLight;
uniform vec3 uSun, uSunDir, uSky, uFog;
uniform vec3 uHaze;     // how thick, where it lies thickest, how fast it thins upwards
uniform float uEyeY;

vec3 lamp(vec2 l) {
    vec3 c = texture2D(uLight, (l * 15.0 + 0.5) / 16.0).rgb;
    return c * c;
}

/** All the light that reaches a surface. */
vec3 daylight(vec3 n, vec4 lit) {
    vec3 around = lamp(lit.xy) * (0.80 + 0.20 * n.y);
    around += uSky * lit.y * lit.y * (0.55 + 0.45 * n.y);
    return around * (0.22 + 0.78 * lit.z) + uSun * max(dot(n, uSunDir), 0.0) * lit.w;
}

vec3 haze(vec3 c, vec3 rel) {
    float d = length(rel);
    float low = exp(-max(rel.y + uEyeY - uHaze.y, 0.0) * uHaze.z);
    float f = 1.0 - exp(-d * uHaze.x * (0.25 + low));
    float glow = pow(max(dot(rel / max(d, 0.001), uSunDir), 0.0), 6.0);
    return mix(c, uFog + uSun * glow * 0.12, clamp(f, 0.0, 1.0));
}

/** Pictures are painted for the eye and light adds up differently, so colours are opened out first and closed again here. */
vec3 open(vec3 c) {
    return c * c;
}

/** Bright things roll off instead of burning out. */
vec3 film(vec3 c) {
    c = max(c * 0.56, 0.0);
    c = c * (2.51 * c + 0.03) / (c * (2.43 * c + 0.59) + 0.14);
    return sqrt(clamp(c, 0.0, 1.0));
}
