uniform vec3 uSunDir;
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
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(dice(i), dice(i + vec2(1.0, 0.0)), f.x), mix(dice(i + vec2(0.0, 1.0)), dice(i + vec2(1.0, 1.0)), f.x), f.y);
}

float cloud(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) {
        s += soft(p) * a;
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 17.3;
        a *= 0.5;
    }
    return s;
}

void main() {
    vec3 w = normalize(vWay);
    vec3 c = vCol.rgb;
    if (w.y > 0.015) {
        // Long streaks, blown out along one wind.
        vec2 p = w.xz / (w.y + 0.22);
        p = vec2(p.x * 0.8 + p.y * 0.6, (p.y * 0.8 - p.x * 0.6) * 2.6) + vec2(uTime * 0.012, 0.0);
        p += (cloud(p * 0.7 + 4.0) - 0.5) * 1.3;
        float d = cloud(p * 1.1), e = cloud(p * 1.1 + vec2(uSunDir.x, uSunDir.z) * 0.35);
        float k = smoothstep(0.47, 0.78, d) * smoothstep(0.0, 0.16, w.y);
        float near = max(dot(w, uSunDir), 0.0);
        // Lit on the side the sun is, and grey underneath.
        float lit = clamp(0.5 + (d - e) * 3.2, 0.0, 1.0);
        vec3 hue = mix(vec3(0.33, 0.33, 0.42), vec3(1.0, 0.70, 0.46), lit * (0.55 + 0.45 * near));
        c = mix(c, hue + vec3(0.35, 0.22, 0.08) * pow(near, 8.0), k * 0.85);
    }
    // It is a flat, white sort of day.
    c = mix(c, vec3(0.60, 0.61, 0.58), 0.62);
    // Enough noise that the evening does not come out in stripes.
    c += (dice(gl_FragCoord.xy) - 0.5) / 160.0;
    gl_FragColor = vec4(c, 1.0);
}
