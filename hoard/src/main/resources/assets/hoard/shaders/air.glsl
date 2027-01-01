// The colour of the sky, and of everything seen through enough air.
uniform vec3 uZenith, uWest, uEast, uSunSeen, uSunGlow;
uniform vec3 uVeil; // what hangs between the trees, lit by the sky alone
uniform vec4 uHaze; // how thick at sea level, one over how fast it thins with height, height of the eye above the sea, how far at most

// What smoothstep does, but from 1 down to 0. With its bigger edge first that one may do whatever it likes, and on some cards it does.
float fall(float from, float to, float x) { return 1.0 - smoothstep(to, from, x); }

vec3 heaven(vec3 dir) {
    float up = max(dir.y, 0.0), flat1 = length(dir.xz) + 1e-4, west = .5 + .5 * dot(dir.xz, uSunSeen.xz) / (flat1 * length(uSunSeen.xz) + 1e-4);
    west *= west;
    vec3 low = mix(uEast, uWest, west * (.35 + .65 * west));
    vec3 c = mix(low, uZenith, 1.0 - exp(-up * (3.2 + 2.6 * west)));
#ifdef RICH
    float near = max(dot(dir, uSunSeen), 0.0);
    c += uSunGlow * (.16 * pow(near, 6.0) + .34 * pow(near, 40.0));
#endif
    return c;
}

// How much of a thing is lost in the air between it and us.
float haze(vec3 at) {
    float d = length(at), rise = at.y * uHaze.y, thick = uHaze.x * exp(-uHaze.z * uHaze.y);
    if (abs(rise) > .01) thick *= (1.0 - exp(-rise)) / rise;
    return max(1.0 - exp(-d * thick), smoothstep(.8, 1.0, d / uHaze.w));
}

// What has been done to the air of one place for a while: see Stage.Mood. Places are from the eye.
uniform vec4 uShaft, uShaftWay; // where a shaft of light comes down and its radius; the way up it, how bright
uniform vec3 uShaftLight, uPale; // its colour; that of mist under this sky
uniform float uBeams; // whether we are in the giants' forge, where three more come in: see Renderer.hall
uniform vec4 uBeam[3], uBeamWay[3];
uniform vec3 uBeamLight[3];
uniform vec4 uBank; // the middle of a bank of mist, its radius
uniform vec2 uBankHigh; // how high it is, how thick
uniform float uAirTime;

// How much of something that is thickest along the middle and gone at its edge lies on the way from o, so many times v, with its edge at 1.
float crossing(vec3 o, vec3 v, float from, float to) {
    float a = dot(v, v) + 1e-6, b = dot(o, v), c = dot(o, o) - 1.0, k = b * b - a * c;
    if (k <= 0.0) return 0.0;
    k = sqrt(k);
    float t0 = max(from, (-b - k) / a), t1 = min(to, (k - b) / a);
    // Measured from its middle, where the numbers are small.
    float m = -b / a, e = k * k / a;
    t0 -= m;
    t1 -= m;
    return t1 <= t0 ? 0.0 : max(0.0, (e * t1 - a * t1 * t1 * t1 / 3.0) - (e * t0 - a * t0 * t0 * t0 / 3.0));
}

// How much light one sees across a shaft on the way to at.
float ray(vec3 at, vec4 foot, vec4 way, float top) {
    vec3 a = way.xyz, o = -foot.xyz, side = cross(a, at);
    // It ends in what it comes from and fades towards there.
    float h = dot(o, a), v = dot(at, a), t0 = 0.0, t1 = 1.0;
    if (abs(v) > 1e-3) {
        float p = (-3.0 - h) / v, q = (top - h) / v;
        t0 = max(t0, min(p, q));
        t1 = min(t1, max(p, q));
    } else if (h > top || h < -3.0) t1 = 0.0;
    float in1 = crossing((o - a * h) / foot.w, (at - a * v) / foot.w, t0, t1) * length(at) / foot.w;
    // Some threads of it are brighter than others, and they wander.
    float u = dot(o, side) / max(length(side), 1e-3) / foot.w * 5.0 + 9.0;
    float thread = .66 + .22 * sin(u * 2.3 + uAirTime * .21) + .16 * sin(u * 5.1 - uAirTime * .33 + 1.7);
    float up = clamp((h + v * .5 * (t0 + t1)) / top, 0.0, 1.0);
    return in1 * thread * (1.0 - up * up) * way.w;
}

vec3 mood(vec3 c, vec3 at) {
    if (uBankHigh.y > 0.0) {
        // Three heaps of it, one into the other and never quite at rest, so that it has no outline one could draw.
        float r = uBank.w, slow = uAirTime * .07, x = 0.0;
        for (int i = 0; i < 3; i++) {
            vec4 k = i == 0 ? vec4(0.0, 0.0, 1.0, .62) : i == 1 ? vec4(.42, -.3, .62, 1.0) : vec4(-.46, .24, .7, .78);
            vec3 s = 1.0 / vec3(r * k.z, uBankHigh.x * k.w, r * k.z);
            float in1 = crossing(-(uBank.xyz + r * vec3(k.x + .06 * sin(slow + 2.0 * float(i)), 0.0, k.y + .06 * cos(slow * .8 + float(i)))) * s, at * s, 0.0, 1.0) * length(at) * uBankHigh.y;
            x += in1 * in1;
        }
        float lost = 1.0 - exp(-.6 * x / (1.0 + .5 * sqrt(x)));
#ifndef RICH
        lost = floor(lost * 10.0 + .5) / 10.0;
#endif
        c = mix(c, mix(heaven(normalize(vec3(at.x, 0.0, at.z) + 1e-4)), uPale, .6), lost * .92);
    }
    if (uShaftWay.w > 0.0) {
        float much = ray(at, uShaft, uShaftWay, 150.0);
#ifdef RICH
        c += uShaftLight * much * .11;
#else
        c += vec3(1.0, .82, .5) * floor(much * 7.0 + .5) / 7.0 * .26;
#endif
    }
    if (uBeams > 0.0) for (int i = 0; i < 3; i++) {
        float much = ray(at, uBeam[i], uBeamWay[i], 90.0);
#ifndef RICH
        much = floor(much * 11.0 + .5) / 7.0;
#endif
        c += uBeamLight[i] * much;
    }
    return c;
}

vec3 through(vec3 c, vec3 at) {
    vec3 dir = normalize(at);
    dir.y = max(dir.y, 0.0);
#ifdef RICH
    c += uVeil * (1.0 - exp(-length(at) * .03));
#endif
    return mood(mix(c, heaven(dir), haze(at)), at);
}
