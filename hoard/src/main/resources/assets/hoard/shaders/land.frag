#include light.glsl
#include shade.glsl
uniform sampler2DArray uTiles;
uniform vec3 uSpring, uEye;
uniform float uThere, uTime;
uniform vec2 uThin; // plants and leaf cards are gone at this distance, and begin to go at that
varying vec3 vAt, vStill;
varying vec2 vTile;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
varying vec3 vLayer;
varying float vKind;

// An even scatter of thresholds over the picture, for dissolving one thing into another.
float scatter(vec2 p) { return fract(52.9829189 * fract(dot(floor(p), vec2(.06711056, .00583715)))); }

void main() {
#ifdef FADE
    float s = scatter(gl_FragCoord.xy);
    if (uThere > 0.0 ? s >= uThere : s < 1.0 + uThere) discard;
#endif
    float layer = length(vStill.xz - uSpring.xy) < uSpring.z ? vLayer.y : vLayer.x;
    if (vLayer.z > .5) layer += floor(mod(uTime * 6.0, floor(vLayer.z + .5) + 1.0));
    vec4 c = texture2DArray(uTiles, vec3(vTile, floor(layer + .5)));
    float alpha = 1.0;
#ifdef CUT
    float d = length(vAt);
    if (vKind > .5 && vKind < 2.5) {
        // Small things sink into what they stand on, or shrink into their crown, before the piece they are in gives way to a coarser one.
        float left = clamp((uThin.x - d) / (uThin.x - uThin.y), 0.0, 1.0);
        vec2 q = floor(vTile * 16.0) + .5 - 8.0;
        if (vKind > 1.5 ? dot(q, q) > 78.0 * left - 6.0 * fract(q.x * .37 + q.y * .71 + layer * .3) : vTile.y < 1.0 - left) discard;
    }
#if defined(SAMPLES) && !defined(DEPTH)
    // How much of the pixel it covers, so that its edges are smoothed like any other.
    alpha = clamp((c.a - .5) / max(fwidth(c.a), .001) + .5, 0.0, 1.0);
    if (alpha < .02) discard;
#else
    if (c.a < .5) discard;
#endif
#endif
#ifndef DEPTH
    vec3 tint = paint(c.rgb), n = vFacing, light;
    bool loose = dot(n, n) < .1;
    // Plants have no side of their own: they are lit from above and from where the sun is.
    n = loose ? normalize(vec3(0.0, .7, 0.0) + uSun) : normalize(n);
#ifdef RICH
    // Light falls on whole pixels of the tile while they are big enough to be seen, so shadows and lamplight are drawn on the same grid as everything else.
    vec3 g = vStill + uEye, spot = (floor(g * 16.0 + .001) + .5) / 16.0 - uEye;
    float fine1 = max(length(dFdx(vStill)), length(dFdy(vStill))) * 16.0;
    spot = mix(loose ? spot : mix(spot, vStill, abs(n)), vStill, smoothstep(.55, 1.3, fine1));
    float sun = shade(spot + n * .06 + uSun * .05, vLight.x), sky = vLight.y * vLight.z;
    sky = sky * (.35 + .65 * sky);
    float facing = dot(n, uSun);
    light = mix(uGroundColour, uSkyColour, .5 + .5 * n.y) * sky + vGlow * uGlowColour * (.45 + .55 * vLight.z) + lamps(spot, n) + .008;
    if (vKind > 1.5) {
        // Leaves let the light through, and glow when the sun is behind them.
        sun = mix(sun, vLight.x, .35);
        vec3 dir = normalize(vAt);
        float behind = max(0.0, dot(dir, uSun));
        light += uSunColour * sun * (loose ? .5 : .16 + .66 * max(facing, 0.0));
        light += uSunColour * sun * tint * (.7 * max(0.0, -facing) + 1.5 * behind * behind * behind);
    } else if (vKind > .5) {
        float behind = max(0.0, dot(normalize(vAt), uSun));
        light += uSunColour * sun * (.42 + tint * 1.2 * behind * behind * behind);
    } else light += uSunColour * sun * max(facing, 0.0);
#else
    light = lit(n, vLight.x, vLight.y * vLight.z, vGlow) + lamps(vAt, n);
#endif
    vec3 col = tint * light;
    if (vLight.w > 0.0) {
        // What gives light shines by itself where its tile is bright.
        float own = smoothstep(.3, .8, max(c.r, max(c.g, c.b))) * min(1.0, vLight.w * 1.4);
        col = mix(col, tint * (1.5 + 3.0 * vLight.w), own);
    }
    gl_FragColor = vec4(squeeze(through(col, vAt)), alpha);
#endif
}
