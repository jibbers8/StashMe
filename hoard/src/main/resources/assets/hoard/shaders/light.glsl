// What everything in the world shares: how light falls on it, and what goes into the picture.
#include air.glsl
uniform vec3 uSun, uSunColour, uSkyColour, uGroundColour, uGlowColour;
// Lights that come and go: place and reach, then colour. As many as uLamps of them are in use.
uniform float uLamps;
uniform vec4 uLampAt[8];
uniform vec3 uLampColour[8];

// Two of the same length may have a hair more than 1 between them, and a power of less than nought is nothing at all on some cards.
float power(float x, float y) { return pow(max(x, 0.0), y); }

#ifdef RICH
// The picture is kept in straight light, squeezed so that sun and shade both fit and edges between them stay smooth. end.frag undoes it.
vec3 paint(vec3 c) { return c * c * (.42 + .58 * c); }
vec3 squeeze(vec3 c) { c = max(vec3(0.0), c); return c / (1.0 + max(c.r, max(c.g, c.b))); }
#else
vec3 paint(vec3 c) { return c; }
vec3 squeeze(vec3 c) { return c; }
#endif

// More of what Stage.Mood does: a cloud's shadow (where, how wide, how dark), a gust (where its front is, which way it goes) and how hard it is.
uniform vec4 uPassing, uGust;
uniform float uGustMuch;

// What the shadow of a cloud leaves of the sun.
float passing(vec3 at) {
    if (uPassing.w <= 0.0) return 1.0;
    vec2 d = at.xz - uPassing.xy;
    float r = length(d) / uPassing.z + .13 * sin(d.x * .061 + 1.0) * sin(d.y * .053) + .06 * sin(d.x * .17 + d.y * .13);
    return 1.0 - uPassing.w * smoothstep(1.0, .7, r);
}

// What falls on a face that looks this way from the shaft of light.
vec3 shaft(vec3 at, vec3 facing) {
    if (uBeams > 0.0) {
        // The one down the smoke hole. The others are the sun, and that is known already.
        vec3 b = at - uBeam[0].xyz;
        b -= uBeamWay[0].xyz * dot(b, uBeamWay[0].xyz);
        return uBeamLight[0] * uBeamWay[0].w * 9.0 * smoothstep(1.15, .5, length(b) / uBeam[0].w) * max(0.0, dot(facing, uBeamWay[0].xyz));
    }
    if (uShaftWay.w <= 0.0) return vec3(0.0);
    vec3 d = at - uShaft.xyz;
    d -= uShaftWay.xyz * dot(d, uShaftWay.xyz);
    return uShaftLight * uShaftWay.w * smoothstep(1.0, .55, length(d) / uShaft.w) * max(0.0, dot(facing, uShaftWay.xyz)) * .8;
}

// How much of the gust is here: a steep front, a long tail, ragged across.
float gusting(vec2 at) {
    if (uGustMuch <= 0.0) return 0.0;
    vec2 d = at - uGust.xy;
    float ahead = dot(d, uGust.zw), across = dot(d, vec2(-uGust.w, uGust.z));
    ahead += 2.4 * sin(across * .23) + 1.1 * sin(across * .71 + 2.0);
    return uGustMuch * smoothstep(3.0, -1.0, ahead) * exp(min(0.0, ahead) * .11) * smoothstep(30.0, 14.0, abs(across));
}

vec3 lamps(vec3 at, vec3 facing) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        if (float(i) >= uLamps) break;
        vec3 d = uLampAt[i].xyz - at;
        float l = length(d), near = clamp(1.0 - l / uLampAt[i].w, 0.0, 1.0);
        if (near > 0.0) sum += uLampColour[i] * near * near * (.35 + .65 * near) * (.35 + .65 * max(0.0, dot(facing, d / max(l, .01))));
    }
    return sum;
}

// sun: how much of it gets here. sky: how open it is above. glow: the lamps that are part of the land.
uniform vec3 uLeast; // so much light there is even in the dark, or nobody would find his way
vec3 lit(vec3 facing, float sun, float sky, vec3 glow) {
    // Shade under trees and eaves is lighter than so little sky would make it.
    sky = sqrt(sky);
    return uSunColour * sun * max(0.0, dot(facing, uSun)) + mix(uGroundColour, uSkyColour, .5 + .5 * facing.y) * sky + glow * uGlowColour + uLeast * (.8 + .2 * facing.y + .12 * facing.x);
}
