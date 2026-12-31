// Whether the sun gets here. Needs land.vert's or body.vert's vAt.
#ifdef SHADOW
uniform sampler2DShadow uNear, uWide, uMoving;
uniform mat4 uShadeNear, uShadeWide, uShadeMoving;
uniform vec4 uShades; // how far each reaches: near, wide, moving; and how wide one texel of the near one is

float tap(sampler2DShadow m, vec3 p, float t) {
    return (shadow2D(m, p + vec3(-t, -t * .4, 0)).r + shadow2D(m, p + vec3(t * .4, -t, 0)).r + shadow2D(m, p + vec3(t, t * .4, 0)).r + shadow2D(m, p + vec3(-t * .4, t, 0)).r) * .25;
}

// at: the place, already nudged off its surface. baked: what the land itself remembers, for where the pictures end.
float shade(vec3 at, float baked) {
    vec3 n = (uShadeNear * vec4(at, 1.0)).xyz;
    float edge = max(abs(n.x - .5), abs(n.y - .5)) * 2.0, far = smoothstep(.86, .98, edge), s = 0.0;
    if (far < 1.0) s = tap(uNear, vec3(n.xy, n.z - .00012), .9 / 2048.0) * (1.0 - far);
    if (far > 0.0) {
        float w = baked;
        if (uShades.y > 0.0) {
            vec3 q = (uShadeWide * vec4(at, 1.0)).xyz;
            float out1 = smoothstep(.85, .98, max(abs(q.x - .5), abs(q.y - .5)) * 2.0);
            w = out1 < 1.0 ? mix(tap(uWide, vec3(q.xy, q.z - .0005), .9 / 2048.0), baked, out1) : baked;
        }
        s += w * far;
    }
    if (uShades.z > 0.0) {
        vec3 m = (uShadeMoving * vec4(at, 1.0)).xyz;
        if (max(abs(m.x - .5), abs(m.y - .5)) < .49) s = min(s, tap(uMoving, vec3(m.xy, m.z - .00015), .8 / 1024.0));
    }
    return s;
}
#else
float shade(vec3 at, float baked) { return baked; }
#endif
