uniform sampler2D uLight;
uniform sampler2DShadow uShadowMap;
uniform float uShadowOn;
uniform vec3 uSun, uSunDir, uSky, uFog;
uniform vec3 uHaze;     // how thick, where it lies thickest, how fast it thins upwards
uniform float uEyeY;
uniform vec4 uLampAt[10];   // from the eye, and how far it reaches
uniform vec3 uLampHue[10];

varying vec3 vShade;    // where this is on the shadow map

vec3 lamp(vec2 l) {
    vec3 c = texture2D(uLight, (l * 15.0 + 0.5) / 16.0).rgb;
    return c * c;
}

/** How much sun gets here. Near the player it is looked up in what the sun can see, further off it was worked out beforehand. */
float sunlit(float baked) {
    if (uShadowOn < 0.5) return baked;
    vec2 e = abs(vShade.xy - 0.5) * 2.0;
    float edge = max(e.x, e.y);
    if (edge >= 1.0) return baked;
    float a = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) * 6.2831853;
    vec2 u = vec2(cos(a), sin(a)) * 0.00125, w = vec2(-u.y, u.x);
    float s = shadow2D(uShadowMap, vShade).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy + u, vShade.z)).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy - u, vShade.z)).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy + w, vShade.z)).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy - w, vShade.z)).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy + (u + w) * 0.4, vShade.z)).r;
    s += shadow2D(uShadowMap, vec3(vShade.xy - (u + w) * 0.4, vShade.z)).r;
    return mix(s / 7.0, baked, smoothstep(0.86, 1.0, edge));
}

/** What the lamps, windows and pools close by throw on a surface. */
vec3 lamps(vec3 n, vec3 rel) {
    vec3 o = vec3(0.0);
    for (int i = 0; i < 10; i++) {
        vec3 d = uLampAt[i].xyz - rel;
        float q = dot(d, d), k = max(1.0 - q / (uLampAt[i].w * uLampAt[i].w), 0.0);
        o += uLampHue[i] * (k * k / (1.0 + q * 0.22) * max(dot(n, d) / sqrt(q + 0.01) * 0.75 + 0.25, 0.0));
    }
    return o;
}

/** All the light that reaches a surface. */
vec3 daylight(vec3 n, vec4 lit, vec3 rel, float sun) {
    vec3 around = lamp(lit.xy) * (0.80 + 0.20 * n.y);
    around += uSky * lit.y * lit.y * (0.55 + 0.45 * n.y);
    // Sun that has already hit the ground once comes back up warmer.
    around += uSun * 0.022 * lit.y * lit.y * max(0.6 - n.y, 0.0);
    return around * (0.12 + 0.88 * lit.z) + lamps(n, rel) * (0.35 + 0.65 * lit.z) + uSun * max(dot(n, uSunDir), 0.0) * sun;
}

vec3 haze(vec3 c, vec3 rel) {
    float d = length(rel);
    float low = exp(-max(rel.y + uEyeY - uHaze.y, 0.0) * uHaze.z);
    float f = 1.0 - exp(-d * uHaze.x * (0.25 + low));
    float glow = pow(max(dot(rel / max(d, 0.001), uSunDir), 0.0), 6.0);
    return mix(c, uFog + uSun * glow * 0.06, clamp(f, 0.0, 1.0));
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
