#include light.glsl
#include shade.glsl
uniform sampler2DArray uTiles;
uniform vec3 uSpring, uEye;
uniform sampler2D uCountry;
uniform float uTurned, uFires, uHush, uEmbers;
uniform float uThere, uTime;
uniform float uUnder;
uniform vec4 uWindow, uPanes; // one window that somebody has lit: its middle, from the eye, and how bright; half its size and the tile of lit glass
uniform vec2 uThin; // plants and leaf cards are gone at this distance, and begin to go at that
varying vec3 vAt, vStill;
varying vec2 vTile;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
varying vec3 vLayer;
varying float vKind;

// An even scatter of thresholds over the picture, for dissolving one thing into another.
float scatter(vec2 p) { return fract(52.9829189 * fract(dot(floor(p), vec2(.06711056, .00583715)))); }

// Soft lumps, 0 to 1.
float lump(vec2 p) {
    vec2 i = floor(p), f = p - i;
    f *= f * (3.0 - 2.0 * f);
    vec4 h = fract(sin(vec4(0.0, 1.0, 57.0, 58.0) + dot(i, vec2(1.0, 57.0))) * 43758.5453);
    return mix(mix(h.x, h.y, f.x), mix(h.z, h.w, f.x), f.y);
}

void main() {
#ifndef DEPTH
    // To be asked before anything is thrown away.
    vec3 stillX = dFdx(vStill), stillY = dFdy(vStill);
#endif
#if defined(RICH) && !defined(DEPTH)
    vec2 dx = dFdx(vTile), dy = dFdy(vTile);
#endif
    vec3 ground = vStill + uEye;
    vec2 patch1 = floor((ground.xz - vFacing.xz * .5) / 2.0);
    // Spring comes on as a ragged front: whole pixels of it run ahead, and behind it things grow up out of the ground.
    float turn = -9.0;
    if (uSpring.z > 0.0) {
        vec3 px = floor(ground * 8.0 - vFacing * .1);
        turn = uSpring.z - length(vStill.xz - uSpring.xy) + 2.4 * sin(ground.x * .31 + ground.z * .17) * sin(ground.z * .23 - ground.x * .11 + ground.y * .3) + 1.8 * fract(sin(dot(px, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
    }
    bool spring = turn > 0.0 || uTurned > .001 && fract(sin(dot(patch1, vec2(12.9898, 78.233))) * 43758.5453) < uTurned * 1.01;
    float layer = spring ? vLayer.y : vLayer.x;
    if (vLayer.z > .5) layer += floor(mod(uTime * 6.0, floor(vLayer.z + .5) + 1.0));
    vec4 c = texture2DArray(uTiles, vec3(vTile, floor(layer + .5)));
    float alpha = 1.0;
#if defined(CUT) && defined(SAMPLES) && !defined(DEPTH)
    float soft1 = fwidth(c.a);
#endif
#ifdef FADE
    float s = scatter(gl_FragCoord.xy);
    if (uThere > 0.0 ? s >= uThere : s < 1.0 + uThere) discard;
#endif
#ifdef CUT
    float d = length(vAt);
    if (vKind > .5 && vKind < 2.5) {
        // Small things sink into what they stand on, or shrink into their crown, before the piece they are in gives way to a coarser one.
        float left = clamp((uThin.x - d) / (uThin.x - uThin.y), 0.0, 1.0);
        if (vKind > 1.5) {
            // Two pixels in five of the outer skin are there, in twos and threes rather than singly.
            vec2 q = floor(vTile * 16.0) + dot(floor(ground - vFacing * .3), vec3(3.0, 7.0, 13.0));
            float h = fract(sin(dot(floor(q / 2.0), vec2(12.9898, 78.233))) * 43758.5453) * .7 + fract(sin(dot(q, vec2(39.346, 11.135))) * 43758.5453) * .3;
            if (h > .42 * left) discard;
        } else {
            if (turn > 0.0) left = min(left, clamp(turn * .14, 0.0, 1.0));
            if (vTile.y < 1.0 - left) discard;
        }
    }
#if defined(SAMPLES) && !defined(DEPTH)
    // How much of the pixel it covers, so that its edges are smoothed like any other.
    alpha = clamp((c.a - .5) / max(soft1, .001) + .5, 0.0, 1.0);
    if (alpha < .02) discard;
#else
    if (c.a < .5) discard;
#endif
#endif
#ifndef DEPTH
    // Nothing burns in the cold north until it may.
    float burn = mix(uFires, 1.0, smoothstep(.1, .4, texture2D(uCountry, ground.xz / 1024.0).a));
    // A hearth anywhere else is light enough with its candles, but there is nothing in it but ash.
    bool ash = abs(vLayer.x - uEmbers) < .5 && length(ground.xz - vec2(565.0, 112.0)) > 78.0;
    // Where a face only just touches a pixel these run past their ends.
    vec4 share = clamp(vLight, 0.0, 1.0);
    vec3 lampLight = max(vGlow, 0.0) * burn, tint = paint(c.rgb), n = vFacing, light;
    bool loose = dot(n, n) < .1;
    if (ash) tint = mix(vec3(dot(tint, vec3(.2, .4, .1))) * vec3(.95, .9, .88) + .012, tint, uFires);
    // Plants have no side of their own: they are lit from above and from where the sun is.
    n = loose ? normalize(vec3(0.0, .7, 0.0) + uSun) : normalize(n);
    if (vKind < 1.5 && (loose || n.y > .5)) {
        // Open ground changes from place to place, in patches that run over several blocks and end on whole pixels.
        vec2 w = floor(ground.xz * 8.0) / 8.0;
        float broad = floor((lump(w / 11.0) * .62 + lump(w / 3.9 + 31.0) * .38) * 6.0) / 5.0;
        tint *= mix(vec3(1.0), mix(vec3(.74, .81, .9), vec3(1.2, 1.13, .98), broad), share.y);
    }
    if (!loose && abs(n.y) < .5 && ground.x < 330.0 && ground.y < 66.0) {
        // Where the sea has been up the rock it is dark and wet.
        float tide = 64.2 + 1.3 * lump(floor(vec2(ground.x + ground.z, ground.x - ground.z) * 2.0) / 7.0);
        tint *= mix(1.0, mix(.45, 1.0, smoothstep(-.2, .5, floor((ground.y - tide) * 16.0) / 16.0)), share.y);
    }
#ifdef RICH
    // Light falls on whole pixels of the tile while they are big enough to be seen, so shadows and lamplight are drawn on the same grid as everything else.
    vec3 g = vStill + uEye, spot = (floor(g * 16.0 + .001) + .5) / 16.0 - uEye;
    float fine1 = max(length(stillX), length(stillY)) * 16.0;
    if (loose) {
        // A slanting leaf cuts across the grid, so it goes by the pixels painted on it: how far the place moves for a step along the tile.
        vec2 off = (floor(vTile * 16.0) + .5) / 16.0 - vTile;
        float det = dx.x * dy.y - dx.y * dy.x;
        spot = abs(det) < 1e-12 ? vStill : vStill + ((stillX * dy.y - stillY * dx.y) * off.x + (stillY * dx.x - stillX * dy.x) * off.y) / det;
    } else spot = mix(spot, vStill, abs(n));
    spot = mix(spot, vStill, smoothstep(.55, 1.3, fine1));
    float sun = shade(spot + n * .06 + uSun * .05, share.x), sky = share.y * share.z;
    sky = sky * (.35 + .65 * sky);
    // A low sun straight on to snow would leave nothing of it but paper: what is nearly white takes less of it, and keeps its ridges.
    sun *= 1.0 - .56 * smoothstep(.58, .74, min(c.r, min(c.g, c.b)));
    float facing = dot(n, uSun);
    light = mix(uGroundColour, uSkyColour, .5 + .5 * n.y) * sky + lampLight * uGlowColour * (.45 + .55 * share.z) + lamps(spot, n) + vec3(.045, .046, .058);
    // What the sunlit ground before it throws at an upright side that the sun does not reach, whichever way that looks.
    if (!loose) light += uSunColour * (.055 * sky * (1.0 - clamp(facing * 3.0, 0.0, 1.0) * sun) * (1.0 - abs(n.y)));
    if (vKind > 1.5) {
        // Leaves let the light through, and glow when the sun is behind them.
        sun = mix(sun, share.x, .35);
        vec3 dir = normalize(vAt);
        float behind = max(0.0, dot(dir, uSun));
        light += uSunColour * sun * (loose ? .3 : .1 + .7 * max(facing, 0.0));
        light += uSunColour * sun * tint * ((loose ? .55 : .8 * max(0.0, -facing) + .25) + .8 * behind * behind * behind);
    } else if (vKind > .5) {
        float behind = max(0.0, dot(normalize(vAt), uSun));
        light += uSunColour * sun * (.42 + tint * 1.2 * behind * behind * behind);
    } else light += uSunColour * sun * max(facing, 0.0);
#else
    // Lamplight falls on whole pixels of the tile here too, as long as they are big enough to be seen.
    vec3 spot = loose ? vAt : vAt + mix(mix((floor((vStill + uEye) * 16.0 + .001) + .5) / 16.0 - uEye - vStill, vec3(0.0), abs(n)), vec3(0.0), smoothstep(.55, 1.3, max(length(stillX), length(stillY)) * 16.0));
    light = lit(n, share.x * passing(spot), share.y * share.z, lampLight) + lamps(spot, n);
#endif
    light += shaft(vAt, n);
    vec3 col = tint * light;
    if (uGustMuch > 0.0 && (vKind > .5 || n.y > .5 && abs(vLayer.x - vLayer.y) > .5)) {
        // Whatever grows shows its paler side as the wind goes over it, in streaks along the way it blows.
        float hard = gusting(vStill.xz), streak = fract(sin(dot(floor(vec2(dot(ground.xz, vec2(-uGust.w, uGust.z)) * 2.0, dot(ground.xz, uGust.zw) * .6 - mod(uTime * 7.0, 1000.0))), vec2(12.9898, 78.233))) * 43758.5453);
        col *= 1.0 + hard * (vKind > .5 ? .8 : 1.1 * step(.45, streak));
    }
    if (uWindow.w > 0.0) {
        vec4 glass = texture2DArray(uTiles, vec3(vTile, uPanes.w));
        vec3 off = abs(vStill - n * .02 - uWindow.xyz) - uPanes.xyz;
        if (max(off.x, max(off.y, off.z)) < 0.0) {
            // It comes up behind the glass: the panes in the middle first.
            vec3 far1 = (vStill - uWindow.xyz) / uPanes.xyz;
            float come = clamp(uWindow.w * 1.8 - .8 * min(1.0, length(floor(far1 * 4.0) + .5) * .2), 0.0, 1.0), own = smoothstep(.3, .8, max(glass.r, max(glass.g, glass.b)));
#ifdef RICH
            col = mix(col, mix(tint * light, paint(glass.rgb) * 3.1, own), come);
#else
            col = mix(col, mix(tint * light, paint(glass.rgb) * 1.12, own), come);
#endif
        }
    }
    if (share.w * burn > 0.01) {
        // What gives light shines by itself where its tile is bright.
        float own = smoothstep(.3, .8, max(c.r, max(c.g, c.b))) * min(1.0, share.w * 1.4) * (ash ? uFires : burn);
        tint *= mix(vec3(1.0), vec3(.035, .075, .28), uHush);
#ifdef RICH
        col = mix(col, tint * (1.5 + 3.0 * share.w), own);
#else
        col = mix(col, tint * 1.12, own);
#endif
    }
    if (turn > 0.0 && turn < 14.0) {
        // The front itself shines, gold where it breaks and green behind.
        float edge = exp(-turn * .5);
        col += tint * mix(vec3(.45, .7, .2), vec3(3.4, 2.4, .7), edge) * (edge * 3.2 + .08 * exp(-turn * .22));
    }
#ifdef MIRROR
    if (vAt.y < uUnder) discard;
#endif
    gl_FragColor = vec4(squeeze(through(col, vAt)), alpha);
#endif
}
