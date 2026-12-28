uniform float uTime;
uniform vec3 uYou;

varying vec3 vPos, vRel, vTint;
varying vec2 vUv, vLit;
varying float vKind;

const vec3 DEEP = vec3(0.045, 0.100, 0.098), MID = vec3(0.085, 0.185, 0.170), PALE = vec3(0.235, 0.400, 0.350), FOAM = vec3(0.62, 0.74, 0.66), BELOW = vec3(0.30, 0.68, 0.55);

/** One ring from a drop in every square, each in its own time. */
float ring(vec2 p, float often, float size) {
    vec2 c = floor(p / size);
    float h = dice(vec3(c, 3.0)), beat = uTime * 0.8 + h * 9.0, n = floor(beat), t = fract(beat);
    if (dice(vec3(c, n)) > often) return 0.0;
    vec2 at = (c + 0.3 + 0.4 * vec2(dice(vec3(c, n + 5.0)), dice(vec3(c, n + 9.0)))) * size;
    float d = length(p - at) - t * size * 0.42;
    return step(abs(d), 0.045) * (1.0 - t);
}

void main() {
    vec3 light = lamp(vLit);
    if (vKind < 0.5) {
        vec2 p = (floor(vPos.xz * 16.0) + 0.5) / 16.0;
        float t = floor(uTime * 10.0) / 10.0, far = length(vRel), flat_ = 1.0 - abs(vRel.y) / max(far, 0.01);
        float net = web(p, t), slow = web(p * 0.37 + 7.0, t * 0.35);
        // In four tones, like everything else.
        float v = 0.20 + slow * 0.42 + net * 0.30 * (1.0 - vTint.r * 0.5);
        vec3 c = v > 0.74 ? PALE : v > 0.50 ? MID : v > 0.30 ? mix(DEEP, MID, 0.45) : DEEP;
        float shore = vTint.r + (dice(vec3(floor(p * 16.0 / 3.0), 1.0)) - 0.5) * 0.16 + sin(t * 1.3 + p.x * 1.7 + p.y * 1.3) * 0.05;
        float foam = step(0.93, shore) * step(vTint.r, 0.995) * 0.45;
        foam = max(foam, max(ring(p, vTint.b, 0.75), ring(p + 3.3, 0.10 + vTint.b, 1.7)));
        // Churned where something comes down.
        foam = max(foam, step(1.35 - vTint.b * 0.72, dice(vec3(floor(p * 8.0), floor(uTime * 9.0)))) * step(0.35, vTint.b));
        // The wake of whoever is wading.
        float near = length(vRel.xz - uYou.xz);
        if (abs(vRel.y - uYou.y) < 1.5) foam = max(foam, step(abs(fract(near * 1.6 - uTime * 1.1) - 0.5), 0.05) * step(near, 1.9) * 0.6 * (1.0 - near / 1.9));
        c = mix(c, FOAM, foam);
        // Looked along rather than into, it is only what is above it.
        vec3 lit = c * light * 1.15 + light * vec3(0.10, 0.135, 0.13) * pow(flat_, 3.0) * step(0.35, slow);
        float up = vTint.g;
        lit += BELOW * (up * up * (0.26 + 0.38 * step(0.70, net)) + up * 0.05);
        gl_FragColor = vec4(haze(lit, vRel), mix(0.62, 0.90, max(flat_, foam)));
        return;
    }
    if (vKind > 2.5) {
        gl_FragColor = vec4(haze(FOAM * (light + 0.10), vRel), 0.95);
        return;
    }
    float u = floor(vUv.x * 16.0), y = floor(vUv.y * 16.0);
    if (vKind > 1.5) {
        // Rain: a streak here and there.
        float lane = dice(vec3(u, vTint.r * 255.0, 2.0)), run = y / 16.0 + uTime * (9.0 + lane * 5.0), drop = fract(run / 7.0 + lane * 13.0);
        if (lane > 0.16 || drop > 0.06) discard;
        gl_FragColor = vec4(haze(vec3(0.60, 0.70, 0.68) * (light + 0.05), vRel), 0.55);
        return;
    }
    float wide = vTint.b * 8.0 * 16.0, edge = min(u, wide - u), lane = dice(vec3(floor(u / 2.0), vTint.r * 255.0, 4.0));
    float run = y / 16.0 + mod(uTime, 90.0) * (5.5 + lane * 2.5), n = dice(vec3(floor(u / 2.0), floor(run * 1.6), vTint.r * 255.0)), m = dice(vec3(floor(u / 2.0), floor(run * 1.3 + lane * 7.0), 8.0));
    // Ragged at the sides, and open where it is thin.
    if (n < 0.24 || edge < 2.0 && n < 0.62 || lane < 0.12) discard;
    vec3 c = m > 0.80 ? FOAM : n > 0.70 ? vec3(0.36, 0.50, 0.46) : n > 0.45 ? PALE : MID;
    gl_FragColor = vec4(haze(c * (light * 1.1 + 0.06), vRel), n > 0.45 ? 0.86 : 0.62);
}
