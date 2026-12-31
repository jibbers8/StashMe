// What everything in the world shares: how light falls on it, and what goes into the picture.
#include air.glsl
uniform vec3 uSun, uSunColour, uSkyColour, uGroundColour, uGlowColour;
// Lights that come and go: place and reach, then colour. As many as uLamps of them are in use.
uniform float uLamps;
uniform vec4 uLampAt[8];
uniform vec3 uLampColour[8];

#ifdef RICH
// The picture is kept in straight light, squeezed so that sun and shade both fit and edges between them stay smooth. end.frag undoes it.
vec3 paint(vec3 c) { return c * c * (.42 + .58 * c); }
vec3 squeeze(vec3 c) { return c / (1.0 + max(c.r, max(c.g, c.b))); }
#else
vec3 paint(vec3 c) { return c; }
vec3 squeeze(vec3 c) { return c; }
#endif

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
vec3 lit(vec3 facing, float sun, float sky, vec3 glow) {
    return uSunColour * sun * max(0.0, dot(facing, uSun)) + mix(uGroundColour, uSkyColour, .5 + .5 * facing.y) * sky + glow * uGlowColour + .012;
}
