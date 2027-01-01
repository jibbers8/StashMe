#include light.glsl
#include shade.glsl
varying vec3 vAt;
varying vec4 vFlow, vSeen;
uniform vec3 uEye;
#include stars.glsl
uniform float uOther; // how much it is night in it: see Renderer.other
uniform float uSunThere; // 0 while the sun is not in the sky
uniform sampler2DArray uTiles;
uniform vec2 uLayers; // where still water begins among the tiles
uniform vec4 uRings[12]; // where one began (from the eye), how old it is, how hard it was
uniform float uRingCount;

// The sky in it, or the one that is not there yet.
vec3 other(vec3 c, vec3 up) {
    if (uOther <= 0.0) return c;
    return mix(c, stars(mix(vec3(.035, .05, .11), vec3(.006, .011, .036), smoothstep(0.0, .6, up.y)), up, uOther), uOther);
}

// Small numbers only: after some hours the time is so long that a sine of it has a handful of values left.
float hash(vec2 p) { p = mod(p, 289.0); return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float value(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

// What of a falling sheet is there, at this pixel of it: how white it is, or less than 0 where it has torn. It goes by the time each bit has been
// falling, so that it streams faster and is drawn out longer the further down it is.
float strand(float along, float down, float sheet, float high, float px) {
    // Its pixels are those of the land, and bigger once those are too small to be seen.
    float grain = 16.0 / exp2(floor(max(0.0, log2(px * 18.0 + .001)) + .5));
    float cell = floor(along * grain + .001) * 16.0 / grain, row = max(0.0, (floor(down * grain) + .5) / grain), seed = sheet * 37.0;
    // Strands wander a little on their way.
    float col = cell + floor(3.0 * value(vec2(floor(cell / 6.0) * 1.7 + seed, row * .45)) + .5);
    float gush = value(vec2(col / 9.0 + seed, row * .06 + uTime * .13)), thread = value(vec2(col / 2.3 + seed * 1.3, row * .1 - uTime * .4));
    float pace = hash(vec2(floor(col / 4.0), seed)), quick = pace < .34 ? .8 : pace < .67 ? 1.0 : 1.3;
    float fell = uTime * quick - sqrt(row + .06) * .45;
    float streak = value(vec2(col * .73 + seed, fell * 7.0)) * .62 + value(vec2(floor(col / 3.0) * 1.9 + seed, fell * 3.1)) * .38;
    float torn = row / max(high, 3.0), there = gush * .6 + thread * .4 + (streak - .5) * (.25 + .5 * torn);
    // The hindmost sheet holds together best; those in front are only what flies off.
    float need = (sheet < .5 ? .17 : .33 + .07 * sheet) + .24 * torn;
    float lip = 1.0 - smoothstep(0.0, .35, row);
    if (there + lip * (sheet < .5 ? .6 : .1) < need) return -1.0;
    float foot = fall(1.3, .1, high - row);
    return clamp((1.0 - lip * .85) * (smoothstep(.3, .72, streak) * .75 + .25 * thread + .16 * sheet) + foot * (.4 + .6 * streak), 0.0, 1.0);
}

#ifdef RICH
uniform float uOutside; // how much of the sky there is over us
uniform sampler2D uBehind, uDeep, uMirror, uCountry;
uniform float uSwell; // 1 where the surface itself goes up and down, and not only what is painted on it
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

// What broken water, which is white, takes from a blue sky: not all of its blue.
vec3 pale() { return mix(vec3(dot(uSkyColour, vec3(.3, .5, .2))), uSkyColour, .55); }

// How much sky a fall gets: less and less the deeper it hangs under the land round about.
float well(vec3 w) { return mix(1.0, .5, smoothstep(-2.0, 7.0, texture2D(uCountry, w.xz / 1024.0).g * 255.0 - w.y)); }

// Dark water shows through it, and only where it is thickest is it white.
vec3 falling(float white) { return mix(mix(vec3(.03, .085, .1), vec3(.24, .33, .36), smoothstep(.1, .6, white)), vec3(.74, .79, .8), smoothstep(.55, 1.0, white)); }

float ahead(float z) { return uClip.x * uClip.y / (uClip.y - z * (uClip.y - uClip.x)); }

// Where there is no mirror: what stands over the water is mostly in the picture already, so the ray is followed through that. Alpha is how much was found.
uniform mat4 uSee;
vec4 seen(vec3 from, vec3 way) {
    vec4 a = uSee * vec4(from, 1.0), b = uSee * vec4(way, 0.0), p;
    float t = .12, was = 0.0, hit = 0.0, sure = 1.0;
    vec2 at = vec2(.5);
    for (int i = 0; i < 20; i++) {
        p = a + b * t;
        if (p.w < .05) return vec4(0.0);
        at = p.xy / p.w * .5 + .5;
        if (max(abs(p.x), abs(p.y)) > p.w) { hit = -1.0; break; }
        float over = p.w - ahead(texture2D(uDeep, at).r);
        if (over > .03 && over < (t - was) * 1.3 + .4) { hit = 1.0; break; }
        was = t;
        t = t * 1.44 + .05;
    }
    if (hit > 0.0) {
        float lo = was, hi = t;
        for (int i = 0; i < 5; i++) {
            float m = (lo + hi) * .5;
            p = a + b * m;
            at = p.xy / p.w * .5 + .5;
            if (p.w > ahead(texture2D(uDeep, at).r) + .02) hi = m; else lo = m;
        }
    } else if (hit < 0.0) {
        // Out of the picture. What stands at its left and right border goes on beyond it, as far as anybody can tell.
        vec4 q = a + b * was;
        vec2 in1 = q.xy / q.w * .5 + .5, d = at - in1, k = (step(vec2(0.0), d) - in1) / (d + sign(d) * 1e-5 + step(abs(d), vec2(0.0)) * 1e-5);
        at = clamp(in1 + d * clamp(min(k.x > 0.0 ? k.x : 1.0, k.y > 0.0 ? k.y : 1.0), 0.0, 1.0), .003, .997);
        sure = .85 * (1.0 - smoothstep(.1, .3, -normalize(from).y));
    } else {
        // Nothing in the way: the sky with its clouds, or what is too far off to be met.
        if (b.w <= .01) return vec4(0.0);
        at = b.xy / b.w * .5 + .5;
        if (min(at.x, at.y) < 0.0 || max(at.x, at.y) > 1.0) { at = clamp(at, .003, .997); sure = .85 * (1.0 - smoothstep(.1, .3, -normalize(from).y)); }
    }
    vec3 c = texture2D(uBehind, at).rgb;
    c /= max(1.0 - max(c.r, max(c.g, c.b)), .004);
    // Towards the sides, and the steeper one looks down, the plain colour of the sky comes in, so that nothing is ever cut off.
    float side = min(at.x, 1.0 - at.x), down = -normalize(from).y;
    sure *= 1.0 - smoothstep(.8, .985, at.y);
    return vec4(min(c, vec3(6.0)), sure * mix(.2, 1.0, smoothstep(0.0, .18, side)) * (1.0 - .8 * smoothstep(.35, .8, down)));
}

#ifdef MIRROR
uniform float uUnder;
void main() {
    float px = length(dFdy(vAt));
    if (vAt.y < uUnder) discard;
    vec3 w = vAt + uEye;
    float sheet = floor(vFlow.z + .001) - 1.0, white = strand(abs(vFlow.x) > .5 ? w.z : w.x, vFlow.w, sheet, fract(vFlow.z + .001) * 256.0, px);
    if (white < 0.0) discard;
    vec3 c = falling(white) * ((pale() * .95 + uGroundColour * .4) * well(w) + uSunColour * .06);
    gl_FragColor = vec4(squeeze(through(c, vAt)), 1.0);
}
#else
void main() {
    vec3 dir = normalize(vAt), atX = dFdx(vAt), atY = dFdy(vAt);
    // How things change from pixel to pixel can only be asked while all pixels still go the same way.
    vec2 ax = atX.xz, ay = atY.xz;
    float troubled = clamp(vFlow.z * 2.5, 0.0, 1.0), tx = dFdx(troubled), ty = dFdy(troubled);
    float dist = length(vAt), px = max(length(ax), length(ay));
    vec2 on = gl_FragCoord.xy * uMirrored.zw;
    vec3 w = vAt + uEye;

    if (vFlow.z > .5) {
        // Falling water.
        vec3 out1 = vec3(vFlow.x, 0.0, vFlow.y);
        float sheet = floor(vFlow.z + .001) - 1.0, high = fract(vFlow.z + .001) * 256.0;
        float white = strand(abs(vFlow.x) > .5 ? w.z : w.x, vFlow.w, sheet, high, max(px, length(atY)));
        if (white < 0.0) discard;
        float sun = shade(vAt + out1 * .1, .6), through1 = max(0.0, dot(dir, uSun));
        vec3 light = uSunColour * sun * (.2 + .6 * max(0.0, dot(out1, uSun)) + .6 * through1 * through1) + (pale() * .95 + uGroundColour * .4) * well(w);
        vec3 c = falling(white) * (light + lamps(vAt, out1));
        vec3 seen = texture2D(uBehind, on).rgb;
        gl_FragColor = vec4(mix(seen, squeeze(through(c, vAt)), .6 + .4 * white), 1.0);
        return;
    }

    if (dir.y > 0.0) {
        // From below it is a dim, moving ceiling.
        float move = value(w.xz * 1.3 + uTime * .4) * .5 + value(w.xz * 2.9 - uTime * .5) * .5;
        gl_FragColor = vec4(squeeze(through(vec3(.09, .2, .2) * (uSkyColour * 3.0 + uSunColour * .5) * (.5 + move), vAt)), 1.0);
        return;
    }
    // The surface is made of the same pixels as the land, until they are too small to tell.
    float blocky = 1.0 - smoothstep(.04, .11, px);
    vec2 p = mix(w.xz, (floor(w.xz * 8.0 + .001) + .5) / 8.0, blocky);
    float speed = length(vFlow.xy), open = clamp(vFlow.w / 14.0, 0.0, 1.0);
    vec4 land = texture2D(uCountry, w.xz / 1024.0);
    float sea = step(uEye.y + vAt.y, 63.5) * max(fall(330.0, 230.0, w.x), step(1040.0, w.z));
    // Wind comes over it in patches: glass here, ruffled there.
    float breeze = smoothstep(.25, .8, value(w.xz * .017 + uTime * vec2(.035, .02)) * .65 + value(w.xz * .06 - uTime * .05) * .35);
    float rough = mix(.35 + .8 * breeze, 2.6, sea) * (.45 + .55 * open) + 2.2 * troubled;
    vec3 s;
    if (speed > .05) {
        // Carried along: two copies that take turns, so that neither is ever stretched far.
        float a = fract(uTime * .4), b = fract(uTime * .4 + .5);
        vec2 f = vFlow.xy * 2.5;
        s = mix(ripples((floor((p - f * (a - .5)) * 16.0) + .5) / 16.0, 1.0 + speed * .55, px), ripples((floor((p - f * (b - .5) + 13.7) * 16.0) + .5) / 16.0, 1.0 + speed * .55, px), abs(a * 2.0 - 1.0));
    } else s = ripples(p, rough, px);
    float crest = 0.0;
    if (sea > 0.0) {
        // Out there it is a few big shapes, coming in from the west, that carry many short ones, and here and there one of them breaks.
        float calm = mix(1.0, .5, sea);
        s *= vec3(calm, calm, calm * calm);
        vec2 q = p + 11.0 * vec2(value(p * .013 + uTime * .02), value(p * .013 + 5.0));
        vec3 swell = wave(q, vec2(-.94, -.34), 37.0, .55, 3.0, px) + wave(q, vec2(-.80, .60), 21.0, .24, 2.4, px);
        // Chop: lumps and not lines, wider than they are deep.
        vec2 k = vec2(.42, 1.1), m = p * k - vec2(uTime * .55, uTime * .12);
        float a = value(m) + .5 * value(m * 2.3 + 7.0), e = .2, near1 = clamp(1.5 - px * 1.6, 0.0, 1.0);
        vec2 chop = vec2(value(m + vec2(e, 0.0)) + .5 * value((m + vec2(e, 0.0)) * 2.3 + 7.0) - a, value(m + vec2(0.0, e)) + .5 * value((m + vec2(0.0, e)) * 2.3 + 7.0) - a) / e;
        s += sea * vec3(swell.xy + chop * k * .13 * near1, swell.z + .004 * (1.0 - near1));
        crest = sea * (1.0 - uOther) * smoothstep(1.08, 1.32, a + 2.2 * dot(swell.xy, vec2(-.94, -.34))) * smoothstep(.45, .7, value(p * .035 + uTime * .03));
    }
    if (troubled > .01) {
        // Rings go out from where a fall comes down: how near that is rises towards it, so the slope of that is the way there.
        float det = ax.x * ay.y - ax.y * ay.x;
        vec2 rise = abs(det) < 1e-9 ? vec2(0.0) : vec2(tx * ay.y - ty * ax.y, ty * ax.x - tx * ay.x) / det;
        s.xy += rise / max(length(rise), .05) * sin(troubled * 26.0 + uTime * 9.0) * .22 * troubled * clamp(1.4 - px * 6.0, 0.0, 1.0);
    }
    for (int i = 0; i < 12; i++) {
        if (float(i) >= uRingCount) break;
        vec2 d = p - uEye.xz - uRings[i].xy;
        float l = length(d), r = l - uRings[i].z * 1.9;
        s.xy += d / max(l, .05) * sin(r * 9.0) * exp(-r * r * 5.0) * uRings[i].w * .35 / (1.0 + uRings[i].z * 1.5);
    }
    // Near by each pixel leans one of a few ways, so that light moves over it in patches with edges and not as a smear.
    s.xy = mix(s.xy, floor(s.xy / .03 + .5) * .03, blocky);
    if (uSwell > .5) {
        vec3 lie = cross(atX, atY);
        s.xy -= clamp(lie.xz / (abs(lie.y) < 1e-6 ? 1e-6 : lie.y), vec2(-1.6), vec2(1.6));
    }
    // While it shows the other evening it lies still.
    s *= 1.0 - .93 * uOther;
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
    vec3 murk = mix(vec3(.62, .3, .24), vec3(3.4, 2.7, 3.1), marsh), body = mix(vec3(.012, .04, .042), vec3(.02, .022, .012), marsh) * (uSkyColour * 2.2 + uSunColour * sun * .16);
    vec3 below = mix(body, behind, exp(-thick * murk));

    // What is in it: the land the other way up where there is a picture of it, the sky everywhere else.
    float cosine = clamp(-dot(dir, n), 0.0, 1.0), glance = .02 + .98 * pow(1.0 - cosine, 5.0);
    float spread = sqrt(s.z);
    glance = mix(glance, .02 + .98 * pow(1.0 - clamp(-dir.y + spread * .5, 0.0, 1.0), 5.0), smoothstep(0.0, .12, spread));
    vec3 up = reflect(dir, n);
    up.y = abs(up.y) + spread * .35;
    up = normalize(up);
    // Under a roof there is no sky to be seen in it, where there is no picture of the roof either.
    vec3 in1 = other(heaven(up), up) * (.12 + .88 * uOutside);
    float open1 = 1.0;
    if (uMirrored.y <= 0.0 && uOther <= 0.0) {
        vec4 m = seen(vAt + vec3(0.0, .02, 0.0), up);
        // Round the marsh stand banks, trees and houses: what comes in low from beyond the picture is them and not the bright sky, which made dry sand of the water there.
        in1 = mix(in1 * mix(1.0, .3, marsh * fall(.75, .3, up.y)), m.rgb, m.a);
        open1 = 1.0 - m.a;
    }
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
    in1 += uSunColour * 5.0 * path * open1 * max(sun, .0) * (1.0 - uOther) * uSunThere * (.2 + .8 * uOutside);
    glance = mix(glance, max(glance, .88), uOther);
    vec3 c = mix(below, in1, glance * smoothstep(-.02, .12, thick));
    c += lamps(vAt, vec3(0, 1, 0)) * .02;
    // Water climbs a little up whatever stands in it, and that lip holds the light: a line round every post.
    float lip = fall(.085, .05, thick * max(-dir.y, .2) / .35) * smoothstep(-.02, .015, thick) * fall(40.0, 14.0, dist);
    c = mix(c, heaven(vec3(0.0, 1.0, 0.0)) * .55 + in1 * .35 + c * .4, lip * (.3 + .35 * marsh));

    // Foam: where it breaks on the shore, and where it runs hard.
    float cells = mix(hash(floor(w.xz * 8.0)), .5, smoothstep(.06, .16, px)), tall1 = thick * max(-dir.y, .12);
    float lap = sea * fall(.34 + .2 * sin(uTime * .7 + value(w.xz * .3) * 9.0), .04, tall1);
    // White water lies some way out from the land, and comes in to it in sets.
    float in2 = clamp(-vFlow.z, 0.0, 1.0) * sea;
    if (in2 > 0.0) {
        float set1 = sin(in2 * 8.0 - uTime * .9 + value(w.xz * .12) * 6.0), froth = value((floor(w.xz * 8.0) + .5) / 8.0 * 1.4 + uTime * .12) * .7 + cells * .3;
        lap = max(lap, in2 * in2 * smoothstep(.1, .9, set1) * step(.62 - .35 * in2, froth) * (1.0 - uOther));
    }
    // Round a rock in the sea it is a broken belt and not a thread.
    lap = max(lap, sea * .8 * fall(1.6, .2, tall1) * step(.55, cells * .5 + .5 * value(w.xz * .9 - vec2(uTime * .3, 0.0))));
    // Two copies that take turns, as the ripples do, or all of it would jump back at once.
    vec2 f1 = vFlow.xy * 2.5;
    float a1 = fract(uTime * .4), b1 = fract(uTime * .4 + .5);
    float run = mix(value((floor((w.xz - f1 * (a1 - .5)) * 8.0) + .5) / 8.0 * 1.3), value((floor((w.xz - f1 * (b1 - .5)) * 8.0) + .5) / 8.0 * 1.3 + 19.0), abs(a1 * 2.0 - 1.0));
    float churn = smoothstep(2.2, 5.0, speed) * smoothstep(.5, .74, run * .7 + cells * .4);
    // And behind every stone in it, however slowly it runs.
    churn = max(churn, smoothstep(.7, 1.6, speed) * (1.0 - sea) * fall(.25, .05, tall1) * step(.45, cells * .6 + .4 * run));
    // Below a fall it boils: thick right under it, in flecks that come and go further out.
    float boil = value((floor(w.xz * 8.0) + .5) / 8.0 * 1.6 + vec2(uTime * .9, -uTime * .7)) * .6 + value((floor(w.xz * 8.0) + .5) / 8.0 * 3.7 - uTime * 1.3) * .4;
    churn = max(churn, fall(.62, .34, boil + .5 * (1.0 - troubled) - .08 * troubled * troubled) * step(.02, troubled));
    float foam = clamp(lap * step(.35, cells + .25 * lap) + churn, 0.0, 1.0);
    foam = max(foam, crest * step(.4, cells));
    c = mix(c, vec3(.72, .74, .74) * (uSunColour * sun * .34 + pale() * 1.3 + uGroundColour * .5), foam * .9);
    // Where the land is no longer there the sea ends too. It is lost in the air long before, or one would see that edge, and that it is round.
    c = mix(c, heaven(normalize(vec3(dir.x, 0.0, dir.z))), sea * smoothstep(.45, .95, dist / uHaze.w));
    gl_FragColor = vec4(squeeze(through(c, vAt)), 1.0);
}
#endif
#else
uniform sampler2D uCountry;
uniform float uOutside; // how much of the sky there is over us
void main() {
    vec3 w = vAt + uEye;
    // In the shade, and under a roof, it is no brighter than the land beside it.
    float sunny = texture2D(uCountry, w.xz / 1024.0).b;
    vec3 day = (uSkyColour * mix(.5, .9, sunny) + uSunColour * .45 * sunny) * (.25 + .75 * uOutside);
    vec3 dir = normalize(vAt);
    float across = power(1.0 - max(0.0, -dir.y), 3.0), px = max(length(dFdx(vAt)), length(dFdy(vAt)));
    vec3 still = texture2DArray(uTiles, vec3(w.xz, uLayers.x)).rgb;
    if (vFlow.z > .5) {
        float sheet = floor(vFlow.z + .001) - 1.0, high = fract(vFlow.z + .001) * 256.0, white = strand(abs(vFlow.x) > .5 ? w.z : w.x, vFlow.w, sheet, high, px);
        if (white < 0.0) discard;
        // Four shades and no more, as if it were painted.
        white = floor(white * 3.0 + .5) / 3.0;
        vec3 c = mix(still, vec3(.86, .92, 1.0), .2 + .7 * white) * day;
        gl_FragColor = vec4(through(c, vAt), .8 + .2 * white);
        return;
    }
    // Carried along: two copies that take turns, pixel by pixel, so that neither is ever stretched far however long the game has been going.
    vec2 go = vFlow.xy * 1.25;
    float a1 = fract(uTime * .4), b1 = fract(uTime * .4 + .5), turn = abs(a1 * 2.0 - 1.0);
    turn = mix(step(hash(floor(w.xz * 16.0)), turn), turn, smoothstep(.04, .1, px)) * step(.05, length(vFlow.xy));
    vec3 c = mix(texture2DArray(uTiles, vec3(w.xz - go * (a1 - .5), uLayers.x)).rgb, texture2DArray(uTiles, vec3(w.xz - go * (b1 - .5) + .4375, uLayers.x)).rgb, turn);
    // What stands still is not quite still: two pictures of it wander through each other in patches of whole pixels.
    vec3 two = texture2DArray(uTiles, vec3(w.zx + .5, uLayers.x)).rgb;
    vec2 whole = floor(w.xz * 16.0) / 16.0;
    float lies = step(length(vFlow.xy), .05) * (1.0 - uOther) * fall(.16, .06, px), swell = value(whole * .55 + vec2(uTime * .16, -uTime * .11));
    c = mix(c, two, step(.5, swell) * lies);
    c *= day;
    c = mix(c, heaven(vec3(dir.x, max(.05, -dir.y), dir.z)), (.15 + .45 * across) * mix(.45, 1.0, sunny) * (.12 + .88 * uOutside));
    // And short crests go over it that hold a little light: under a roof more, or it would be a floor.
    c += mix(vec3(.05, .075, .085), day * .2, uOutside) * lies * step(abs(value(whole * vec2(.9, 2.3) + vec2(uTime * .21, uTime * .13)) + .3 * swell - .68), .03) * step(.56, value(whole * vec2(.7, 1.1) - vec2(uTime * .17, 31.0)));
    c = mix(c, other(c, vec3(dir.x, -dir.y, dir.z)), .85);
    // The path of the sun: whole pixels, there or not there.
    vec2 spot = floor(w.xz * 2.0) / 2.0;
    float line = max(0.0, dot(normalize(dir.xz + 1e-5), normalize(uSunSeen.xz + 1e-5)));
    float glint = step(1.0 - .30 * power(line, 24.0) * across, hash(spot + floor(uTime * 1.5 + hash(spot) * 7.0)));
    c = mix(c, uSunColour * .9 + vec3(.25, .18, .1), glint * .8 * sunny * uOutside * (1.0 - uOther) * uSunThere * fall(.5, .15, px));
    // And lamps lie in it in the same way.
    c += lamps(vAt, vec3(0.0, 1.0, 0.0)) * .5 * step(.55, value(floor(w.xz * 16.0) * .4 + uTime * .5));
    // Under a fall there is foam on it.
    float troubled = clamp(vFlow.z * 2.5, 0.0, 1.0), boil = value((floor(w.xz * 16.0) + .5) / 16.0 * 2.2 + vec2(uTime * .9, -uTime * .7));
    if (troubled > .02 && boil < troubled * 1.1 - .15) c = vec3(.93, .97, 1.0) * day;
    // Whatever moves in it leaves a ring, in whole pixels.
    vec2 cell1 = (floor(w.xz * 8.0) + .5) / 8.0 - uEye.xz;
    for (int i = 0; i < 12; i++) {
        if (float(i) >= uRingCount) break;
        float off = length(cell1 - uRings[i].xy) - uRings[i].z * 1.9;
        c = mix(c, vec3(.8, .88, .95) * day, step(abs(off), .13) * clamp(uRings[i].w, 0.0, 1.0) * clamp(1.0 - uRings[i].z / 4.0, 0.0, 1.0) * .7 * (1.0 - uOther));
    }
    // The bottom is not drawn where it lies deep, so there nothing may show through.
    float hidden = smoothstep(2.0, 7.0, vFlow.w);
    c *= 1.0 - .22 * hidden;
    // The sea is lost in the air before it ends, or one would see that its edge is round.
    float sea = step(w.y, 63.5) * max(fall(330.0, 230.0, w.x), step(1040.0, w.z));
    c = mix(c, heaven(normalize(vec3(dir.x, 0.0, dir.z))), sea * smoothstep(.45, .95, length(vAt) / uHaze.w));
    gl_FragColor = vec4(through(c, vAt), mix(.7 + .25 * across, 1.0, hidden));
}
#endif
