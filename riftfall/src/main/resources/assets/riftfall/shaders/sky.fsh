uniform float uTime;
varying vec3 vWay;
varying vec4 vCol;

float dice(vec2 p) {
    p = fract(p * vec2(0.1031, 0.1130));
    p += dot(p, p.yx + 33.33);
    return fract((p.x + p.y) * p.x * 43.7);
}

float soft(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(dice(i), dice(i + vec2(1.0, 0.0)), f.x), mix(dice(i + vec2(0.0, 1.0)), dice(i + vec2(1.0, 1.0)), f.x), f.y);
}

void main() {
    vec3 w = normalize(vWay), c = mix(vec3(0.42, 0.49, 0.48), vCol.rgb, clamp(w.y * 2.5 + 0.3, 0.0, 1.0));
    if (w.y > 0.06) {
        vec2 p = floor(w.xz / w.y * 24.0 + vec2(uTime * 0.25, 0.0));
        float k = soft(p / 11.0) * 0.6 + soft(p / 4.0) * 0.4;
        c = mix(c, k > 0.62 ? vec3(0.80, 0.84, 0.80) : k > 0.5 ? vec3(0.71, 0.77, 0.74) : c, clamp(w.y * 4.0 - 0.24, 0.0, 1.0));
    }
    gl_FragColor = vec4(c, 1.0);
}
