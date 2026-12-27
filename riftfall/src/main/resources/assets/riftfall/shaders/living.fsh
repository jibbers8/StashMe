uniform sampler2D uPlate, uGrowth, uGround, uSoft, uMetal, uSkin, uVein;
uniform vec3 uVeinGlow, uTrace, uDeep;
uniform float uTime, uBeat, uAlarm;
uniform vec3 uYou;

varying vec3 vWorld, vRel, vNorm;
varying vec4 vSkinA, vSkinB, vLit;
varying float vBreath;

uniform vec4 uHit[4];

vec4 wrap(sampler2D t, vec3 w, vec2 a, vec2 b, vec2 c) {
    vec4 o = vec4(0.0);
    if (w.x > 0.01) o += texture2D(t, a) * w.x;
    if (w.y > 0.01) o += texture2D(t, b) * w.y;
    if (w.z > 0.01) o += texture2D(t, c) * w.z;
    return o;
}

void main() {
    vec3 n = normalize(vNorm);
    vec3 w = pow(abs(n), vec3(7.0));
    w /= w.x + w.y + w.z;
    vec3 p = vWorld * 0.125;
    vec2 a = vec2(p.z, -p.y), b = p.xz, c = vec2(p.x, -p.y);

    // The skin that stands out furthest wins, so they meet along their own edges and not in a blur.
    vec4 col = vec4(0.0);
    vec3 sum = vec3(0.0);
    float top = 0.0, all = 0.0, skin = 0.0;
    vec4 s[6];
    float h[6];
    float k[6];
    k[0] = vSkinA.x; k[1] = vSkinA.y; k[2] = vSkinA.z; k[3] = vSkinA.w; k[4] = vSkinB.x; k[5] = vSkinB.y;
    s[0] = k[0] > 0.02 ? wrap(uPlate, w, a, b, c) : vec4(0.0);
    s[1] = k[1] > 0.02 ? wrap(uGrowth, w, a, b, c) : vec4(0.0);
    s[2] = k[2] > 0.02 ? wrap(uGround, w, a, b, c) : vec4(0.0);
    s[3] = k[3] > 0.02 ? wrap(uSoft, w, a, b, c) : vec4(0.0);
    s[4] = k[4] > 0.02 ? wrap(uMetal, w, a, b, c) : vec4(0.0);
    s[5] = k[5] > 0.02 ? wrap(uSkin, w, a, b, c) : vec4(0.0);
    for (int i = 0; i < 6; i++) {
        h[i] = k[i] > 0.02 ? k[i] * 1.5 + s[i].a * 0.75 : 0.0;
        top = max(top, h[i]);
    }
    for (int i = 0; i < 6; i++) {
        float m = max(h[i] - top + 0.14, 0.0);
        h[i] = m;
        all += m;
        sum += s[i].rgb * m;
    }
    vec3 base = open(sum / all);
    float plate = (h[0] + h[4]) / all, grown = h[1] / all;
    skin = h[5] / all;

    // Years of it: soot in clouds, damp up from the floor, and long runs down from anything that sticks out.
    float dirt = blot(vWorld * 0.45) * 0.6 + blot(vWorld * 1.7) * 0.4, side = 1.0 - abs(n.y);
    float runs = smoothstep(0.42, 0.85, blot(vec3(vWorld.x * 3.1, vWorld.y * 0.22, vWorld.z * 3.1))) * side;
    float damp = side * exp(-max(vWorld.y - 64.0, 0.0) * 0.55);
    float foul = clamp(smoothstep(0.40, 0.78, dirt) * 0.75 + runs * 0.55 + damp * 0.45, 0.0, 0.92);
    base = mix(base, base * vec3(0.44, 0.39, 0.31) + vec3(0.006, 0.006, 0.003), foul);
    base = mix(base, vec3(0.13, 0.12, 0.10) * (0.7 + 0.6 * dirt), max(n.y, 0.0) * smoothstep(0.50, 0.30, dirt) * 0.45);

    vec3 v = wrap(uVein, w, a, b, c).rgb;
    float d2 = dot(vRel - uYou, vRel - uYou);
    float near = exp(-d2 * 0.030);
    float run = sin((vWorld.x + vWorld.z) * 0.2209 + vWorld.y * 0.0982 - uTime * 2.1);
    float pulse = pow(max(run, 0.0), 7.0);
    float awake = 0.05 + 0.30 * pulse + 0.45 * near + 0.20 * uBeat + uAlarm * 0.5;

    // Veins are raised, so they shade the skin beside them.
    float body = (1.0 - plate * 0.75) * vSkinB.z;
    base *= 1.0 - v.r * body * 0.35;

    // The joints between the plates part as it breathes in, and there is somebody in there.
    float joint = (1.0 - smoothstep(0.36, 0.40 + 0.30 * vBreath, s[0].a)) * step(0.02, k[0]) * h[0] / all * smoothstep(0.05, 0.6, vBreath);
    base = mix(base, uDeep * 0.30, joint * 0.85);
    // Struck, a plate breaks open in a ragged hole, and the hole grows shut again from the edge.
    float torn = 0.0, lip = 0.0;
    for (int i = 0; i < 4; i++) {
        float t = uHit[i].w;
        if (t > 9.0) continue;
        float d = length(vRel - uHit[i].xyz) - (v.r + v.g) * 0.34 + s[0].a * 0.22;
        float wide = 1.35 * min(t * 9.0, 1.0) * (1.0 - smoothstep(1.5, 9.0, t));
        torn = max(torn, 1.0 - smoothstep(wide - 0.06, wide, d));
        lip = max(lip, exp(-pow((d - wide) * 9.0, 2.0)) * step(0.06, wide));
    }
    vec3 raw = uDeep * (0.55 + 1.3 * v.g + 0.9 * v.r);
    base = mix(base, raw, torn);

    vec3 eye = normalize(-vRel);
    // The picture knows how far each part of it stands out, and that turns the light as if it really did.
    float high = 0.0;
    for (int i = 0; i < 6; i++) high += s[i].a * h[i];
    high = high / all - torn * 0.55;
    vec3 sx = dFdx(vRel), sy = dFdy(vRel), r1 = cross(sy, n), r2 = cross(n, sx);
    float det = dot(sx, r1), size = 0.22 / (1.0 + d2 * 0.002);
    vec3 slope = sign(det) * (dFdx(high) * r1 + dFdy(high) * r2) * size;
    n = normalize(abs(det) * n - slope);
    float sun = sunlit(vLit.w);
    vec3 light = daylight(n, vec4(vLit.xy, vLit.z * smoothstep(0.05, 0.75, high), vLit.w), vRel, sun);
    // Sun behind something thin comes through it.
    float through = max(dot(-n, uSunDir), 0.0) * 0.6 + 0.25;
    vec3 lit = base * light;
    lit += base * base * uSun * sun * through * (grown * 0.30 + skin * 0.9);

    float rim = pow(1.0 - max(dot(n, eye), 0.0), 4.0);
    lit += uSky * rim * vLit.z * vLit.y * (0.10 + 0.35 * vSkinB.w);
    vec3 mid = normalize(uSunDir + eye);
    float shine = pow(max(dot(n, mid), 0.0), 38.0) * vSkinB.w;
    lit += uSun * shine * sun * (0.10 + 0.25 * dot(base, vec3(0.33)));

    vec3 glow = uVeinGlow * v.r * body * awake * 1.8;
    glow += uVeinGlow * v.g * body * near * 0.3;
    glow += uTrace * v.b * vSkinB.z * (0.25 + plate) * (0.05 + 0.5 * pulse + 0.45 * near) * 0.9;
    glow += base * skin * (0.30 + 0.35 * awake) * 0.95;
    glow += (uDeep * 3.0 + uVeinGlow * 0.12) * joint * (0.02 + 0.30 * near + 0.22 * pulse);
    glow += uVeinGlow * (torn * (v.r * 1.6 + v.g * 0.5) + lip * 1.3);
    lit += glow;

    gl_FragColor = vec4(film(haze(lit, vRel)), 1.0);
}
