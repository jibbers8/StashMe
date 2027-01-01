// Whether the sun gets here. Needs land.vert's or body.vert's vAt.
#ifdef SHADOW
uniform sampler2DShadow uNear, uMiddle, uMoving;
uniform mat4 uShadeNear, uShadeWide, uShadeMoving;
uniform vec4 uShades; // near and wide: how much further each reaches than it is used; 0 if there is none. Then whether there is one of what moves

float tap(sampler2DShadow m, vec3 p, float t) {
    return (shadow2D(m, p + vec3(-t, -t * .4, 0)).r + shadow2D(m, p + vec3(t * .4, -t, 0)).r + shadow2D(m, p + vec3(t, t * .4, 0)).r + shadow2D(m, p + vec3(-t * .4, t, 0)).r) * .25;
}

// at: the place, already nudged off its surface. baked: what the land itself remembers, for where the pictures end.
float shade(vec3 at, float baked) {
    vec3 n = (uShadeNear * vec4(at, 1.0)).xyz;
    // Each gives way to the next at a fixed distance from us, not from its own middle, which jumps when it is made again.
    vec2 o = abs((uShadeNear * vec4(at, 0.0)).xy) * 2.0;
    float edge = max(o.x, o.y) * uShades.x, far = smoothstep(.86, .98, edge), s = 0.0;
    if (far < 1.0) s = tap(uNear, vec3(n.xy, n.z - .00012), .9 / 2048.0) * (1.0 - far);
    if (far > 0.0) {
        float w = baked;
        if (uShades.y > 0.0) {
            vec3 q = (uShadeWide * vec4(at, 1.0)).xyz;
            o = abs((uShadeWide * vec4(at, 0.0)).xy) * 2.0;
            float out1 = smoothstep(.8, .98, max(o.x, o.y) * uShades.y);
            w = out1 < 1.0 ? mix(tap(uMiddle, vec3(q.xy, q.z - .0005), .9 / 2048.0), baked, out1) : baked;
        }
        s += w * far;
    }
    if (uShades.z > 0.0) {
        vec3 m = (uShadeMoving * vec4(at, 1.0)).xyz;
        float rim = max(abs(m.x - .5), abs(m.y - .5));
        if (rim < .49) s = min(s, mix(tap(uMoving, vec3(m.xy, m.z - .00015), .8 / 1024.0), 1.0, smoothstep(.38, .49, rim)));
    }
    return s * passing(at);
}
#else
float shade(vec3 at, float baked) { return baked * passing(at); }
#endif
