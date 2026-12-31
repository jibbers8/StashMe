// The colour of the sky, and of everything seen through enough air.
uniform vec3 uZenith, uWest, uEast, uSunSeen, uSunGlow;
uniform vec3 uVeil; // what hangs between the trees, lit by the sky alone
uniform vec4 uHaze; // how thick at sea level, one over how fast it thins with height, height of the eye above the sea, how far at most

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

vec3 through(vec3 c, vec3 at) {
    vec3 dir = normalize(at);
    dir.y = max(dir.y, 0.0);
#ifdef RICH
    c += uVeil * (1.0 - exp(-length(at) * .03));
#endif
    return mix(c, heaven(dir), haze(at));
}
