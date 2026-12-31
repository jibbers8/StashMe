#include light.glsl
#include shade.glsl
varying vec3 vAt;
varying vec4 vFlow, vSeen;
uniform vec3 uEye;
uniform float uTime;
uniform sampler2DArray uTiles;
uniform vec2 uLayers; // where still water and falling water begin among the tiles
uniform vec4 uRings[12]; // where one began (from the eye), how old it is, how hard it was
uniform float uRingCount;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float value(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

#ifdef RICH
uniform sampler2D uBehind, uDeep, uMirror, uCountry;
uniform vec4 uMirrored; // height of the mirrored water from the eye, how much of it is there, one over the picture's size
uniform vec2 uClip, uBackRight; // near and far; which way is right, seen from above

// One set of waves: which way the surface leans, and how much of that is too small to be seen from here (z).
vec3 wave(vec2 p, vec2 way, float long1, float high, float fast, float px) {
    float k = 6.2832 / long1, seen = clamp(1.6 - px * 3.6 / long1, 0.0, 1.0), a = high * k;
    return vec3(way * (cos(dot(p, way) * k + uTime * fast * k) * a * seen), a * a * (1.0 - seen * seen));
}

vec3 ripples(vec2 p, float rough, float px) {
    // Big slow shapes push the small ones about, so that no two stretches are alike.
    vec2 q = p + 2.6 * vec2(value(p * .11 + uTime * .03), value(p * .11 + 40.0 - uTime * .025)) + 7.0 * vec2(value(p * .021), value(p * .021 + 9.0));
    // And crests are short: each rises and is gone again within a few lengths of itself, or together they would lie like a weave.
    vec2 r = q + 1.5 * vec2(value(p * .31 - uTime * .06), value(p * .31 + 23.0 + uTime * .05));
    float one = 1.7 * value(q * vec2(.07, .1) + uTime * .11), two = 1.7 * value(q * vec2(.13, .09) + 31.0 - uTime * .13), three = 1.7 * value(q * .24 + 57.0 + uTime * .17);
    vec3 s = wave(q, vec2(.83, .56), 8.3, .035 * one, .9, px) + wave(q, vec2(.43, -.9), 5.1, .022 * two, .8, px) + wave(r, vec2(.98, -.2), 2.9, .013 * three, .7, px)
           + wave(r, vec2(-.25, .97), 1.9, .0085 * one, .6, px) + wave(r, vec2(.7, .71), 1.13, .0052 * two, .55, px) + wave(r, vec2(.88, -.47), .71, .003 * three, .5, px);
    return vec3(s.xy * rough, s.z * rough * rough);
}

float ahead(float z) { return uClip.x * uClip.y / (uClip.y - z * (uClip.y - uClip.x)); }

void main() {
    vec3 dir = normalize(vAt);
    float dist = length(vAt), px = max(length(dFdx(vAt.xz)), length(dFdy(vAt.xz)));
    vec2 on = gl_FragCoord.xy * uMirrored.zw;
    vec3 w = vAt + uEye;

    if (dir.y > 0.0) {
        // From below it is a dim, moving ceiling.
        float move = value(w.xz * 1.3 + uTime * .4) * .5 + value(w.xz * 2.9 - uTime * .5) * .5;
        gl_FragColor = vec4(squeeze(through(vec3(.09, .2, .2) * (uSkyColour * 3.0 + uSunColour * .5) * (.5 + move), vAt)), 1.0);
        return;
    }
    if (vFlow.z > .5) {
        // Falling water: strands of whole pixels, each at its own speed, whiter at the lip and the foot.
        float along = (abs(vFlow.x) > .5 ? w.z : w.x) * 16.0, cell = floor(along + .001), down = w.y * 16.0;
        float a = hash(vec2(cell, 3.0)), b = hash(vec2(floor(cell / 3.0), 7.0));
        float s1 = value(vec2(cell * 1.7, floor(down + uTime * (90.0 + 40.0 * a)) / (9.0 + 9.0 * b))), s2 = value(vec2(floor(cell / 4.0) * 3.1, floor(down + uTime * 70.0) / 26.0));
        float white = smoothstep(.38, .75, s1 * .6 + s2 * .55), far = smoothstep(.06, .3, px);
        white = mix(white, .5, far);
        float sun = shade(vAt + vec3(vFlow.x, 0, vFlow.y) * .1, .6);
        vec3 light = uSunColour * sun * (.25 + .5 * max(0.0, dot(vec3(vFlow.x, 0, vFlow.y), uSun))) + uSkyColour * 1.1 + uGroundColour * .4;
        vec3 c = mix(vec3(.05, .12, .15), vec3(.75, .8, .82), white) * (light + lamps(vAt, vec3(vFlow.x, 0, vFlow.y)));
        vec3 seen = texture2D(uBehind, on).rgb;
        gl_FragColor = vec4(mix(seen, squeeze(through(c, vAt)), .72 + .28 * white), 1.0);
        return;
    }

    // The surface is made of the same pixels as the land, until they are too small to tell.
    float blocky = 1.0 - smoothstep(.02, .06, px);
    vec2 p = mix(w.xz, (floor(w.xz * 8.0 + .001) + .5) / 8.0, blocky);
    float speed = length(vFlow.xy), open = clamp(vFlow.w / 14.0, 0.0, 1.0);
    vec4 land = texture2D(uCountry, w.xz / 1024.0);
    float sea = step(uEye.y + vAt.y, 63.5) * max(smoothstep(330.0, 230.0, w.x), step(1040.0, w.z));
    // Wind comes over it in patches: glass here, ruffled there.
    float breeze = smoothstep(.25, .8, value(w.xz * .017 + uTime * vec2(.035, .02)) * .65 + value(w.xz * .06 - uTime * .05) * .35);
    float rough = mix(.35 + .8 * breeze, 2.6, sea) * (.45 + .55 * open);
    vec3 s;
    if (speed > .05) {
        // Carried along: two copies that take turns, so that neither is ever stretched far.
        float a = fract(uTime * .4), b = fract(uTime * .4 + .5);
        vec2 f = vFlow.xy * 2.5;
        s = mix(ripples((floor((p - f * (a - .5)) * 16.0) + .5) / 16.0, 1.0 + speed * .55, px), ripples((floor((p - f * (b - .5) + 13.7) * 16.0) + .5) / 16.0, 1.0 + speed * .55, px), abs(a * 2.0 - 1.0));
    } else s = ripples(p, rough, px);
    for (int i = 0; i < 12; i++) {
        if (float(i) >= uRingCount) break;
        vec2 d = p - uEye.xz - uRings[i].xy;
        float l = length(d), r = l - uRings[i].z * 1.9;
        s.xy += d / max(l, .05) * sin(r * 9.0) * exp(-r * r * 5.0) * uRings[i].w * .35 / (1.0 + uRings[i].z * 1.5);
    }
    // Near by each pixel leans one of a few ways, so that light moves over it in patches with edges and not as a smear.
    s.xy = mix(s.xy, floor(s.xy / .03 + .5) * .03, blocky);
    vec3 n = normalize(vec3(-s.x, 1.0, -s.y));

    // What is under it: bent a little, and lost in the dark the deeper it lies.
    float here = ahead(gl_FragCoord.z), under = ahead(texture2D(uDeep, on).r) - here;
    vec2 bent = on + s.xy * vec2(.5, .35) * clamp(under, 0.0, 1.5) / max(here, 1.0);
    float bentUnder = ahead(texture2D(uDeep, bent).r) - here;
    if (bentUnder < .02) { bent = on; bentUnder = under; }
    float thick = max(0.0, bentUnder) * dist / max(here, .01);
    vec3 behind = texture2D(uBehind, bent).rgb;
    behind = behind / max(1.0 - max(behind.r, max(behind.g, behind.b)), .004);
    float sun = shade(vec3(p.x - uEye.x, vAt.y, p.y - uEye.z) + vec3(0, .06, 0), land.b);
    float marsh = max(0.0, land.a * 2.0 - 1.0);
    vec3 murk = mix(vec3(.62, .3, .24), vec3(1.1, .85, .95), marsh), body = mix(vec3(.012, .04, .042), vec3(.02, .022, .012), marsh) * (uSkyColour * 2.2 + uSunColour * sun * .16);
    vec3 below = mix(body, behind, exp(-thick * murk));

    // What is in it: the land the other way up where there is a picture of it, the sky everywhere else.
    float cosine = clamp(-dot(dir, n), 0.0, 1.0), glance = .02 + .98 * pow(1.0 - cosine, 5.0);
    float spread = sqrt(s.z);
    glance = mix(glance, .02 + .98 * pow(1.0 - clamp(-dir.y + spread * .5, 0.0, 1.0), 5.0), smoothstep(0.0, .12, spread));
    vec3 up = reflect(dir, n);
    up.y = abs(up.y) + spread * .35;
    up = normalize(up);
    vec3 in1 = heaven(up);
    float open1 = 1.0;
    float same = uMirrored.y * (1.0 - smoothstep(.2, .7, abs(vAt.y - uMirrored.x)));
    if (same > 0.0) {
        vec2 at = on + vec2(s.x * uBackRight.x + s.y * uBackRight.y, -(s.x * dir.x + s.y * dir.z) * 1.6) * .42 * clamp(8.0 / here + .25, 0.0, 1.0);
        float tall = spread * .22 + .001;
        vec4 m = vec4(0.0);
        for (int i = -2; i <= 2; i++) m += texture2D(uMirror, at + vec2(0.0, tall * float(i))) * (i == 0 ? .3 : abs(float(i)) < 1.5 ? .22 : .13);
        vec3 c = m.rgb / max(m.a, .01);
        c /= max(1.0 - max(c.r, max(c.g, c.b)), .004);
        in1 = mix(in1, c, m.a * same);
        open1 = 1.0 - m.a * same;
    }
    // The sun itself, broken up by the waves: each pixel of water that leans the right way holds a piece of it.
    vec3 off = reflect(dir, n) - uSunSeen * dot(reflect(dir, n), uSunSeen);
    float r2 = dot(off.xz, off.xz) * .8 + off.y * off.y * .25, wide = .0065 + s.z * 1.5;
    float path = exp(-r2 / wide) * .0065 / wide * step(0.0, dot(reflect(dir, n), uSunSeen));
    in1 += uSunColour * 5.0 * path * open1 * max(sun, .0);
    vec3 c = mix(below, in1, glance * smoothstep(-.02, .12, thick));
    c += lamps(vAt, vec3(0, 1, 0)) * .02;

    // Foam: where it breaks on the shore, and where it runs hard.
    float cells = mix(hash(floor(w.xz * 8.0)), .5, smoothstep(.06, .16, px)), tall1 = thick * max(-dir.y, .12);
    float lap = sea * smoothstep(.34 + .2 * sin(uTime * .7 + value(w.xz * .3) * 9.0), .04, tall1);
    float churn = smoothstep(2.2, 5.0, speed) * smoothstep(.52, .8, value((floor((w.xz - vFlow.xy * (fract(uTime * .4) - .5) * 2.5) * 8.0) + .5) / 8.0 * 1.3) * .7 + cells * .4);
    float foam = clamp(lap * step(.35, cells + .25 * lap) + churn, 0.0, 1.0);
    c = mix(c, vec3(.72, .74, .74) * (uSunColour * sun * .34 + uSkyColour * 1.1 + uGroundColour * .5), foam * .8);
    gl_FragColor = vec4(squeeze(through(c, vAt)), 1.0);
}
#else
void main() {
    vec3 w = vAt + uEye;
    bool falls = vFlow.z > .5;
    vec2 at = falls ? vec2(abs(vFlow.x) > .5 ? w.z : w.x, -w.y - uTime * 1.6) : w.xz - (length(vFlow.xy) > .05 ? vFlow.xy * uTime * .5 : vec2(0.0));
    vec4 t = texture2DArray(uTiles, vec3(at, falls ? uLayers.y : uLayers.x));
    vec3 dir = normalize(vAt);
    float across = pow(1.0 - max(0.0, -dir.y), 3.0);
    vec3 c = t.rgb * (uSkyColour * .9 + uSunColour * .45);
    if (!falls) c = mix(c, heaven(vec3(dir.x, max(.05, -dir.y), dir.z)), .15 + .45 * across);
    gl_FragColor = vec4(through(c, vAt), falls ? .85 : .72 + .25 * across);
}
#endif
