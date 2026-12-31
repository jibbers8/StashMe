#include light.glsl
uniform float uStars, uTime, uSunSize;
uniform vec3 uDisc;
varying vec3 vDir;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float value(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

void main() {
    vec3 dir = normalize(vDir);
    vec3 c = heaven(dir);

    // Stars: one square each, in a few of the cells of a grid laid on the six sides of a cube round us.
    vec3 a = abs(dir);
    vec2 on = a.y > max(a.x, a.z) ? dir.xz / a.y : a.x > a.z ? dir.zy / a.x : dir.xy / a.z;
    float side = a.y > max(a.x, a.z) ? 0.0 : a.x > a.z ? 2.0 + sign(dir.x) : 5.0 + sign(dir.z);
    vec2 g = on * 58.0, cell = floor(g);
    float h = hash(cell + side * 71.0), clear = smoothstep(.02, .3, dir.y);
    if (h < uStars * .3) {
        float big = pow(fract(h * 913.7), 7.0), size = .05 + .07 * big;
        vec2 at = vec2(.2) + .6 * vec2(fract(h * 311.3), fract(h * 717.1)), d = abs(g - cell - at);
        float px = length(vec2(length(dFdx(dir)), length(dFdy(dir)))) * 41.0;
        float in1 = clamp((size - max(d.x, d.y)) / px + .5, 0.0, 1.0) * min(1.0, size / px * 1.5);
        float dark = 1.0 - smoothstep(.02, .5, max(c.r, max(c.g, c.b)));
        c += in1 * clear * dark * (.35 + 2.4 * big) * mix(vec3(.75, .85, 1.25), vec3(1.25, 1.0, .75), fract(h * 57.0)) * (.8 + .2 * sin(uTime * (1.0 + 2.0 * fract(h * 97.0)) + h * 900.0));
    }

#ifdef RICH
    // High thin cloud, a painted ceiling far above the heaps: long streaks of whole pixels, brightest towards the sun.
    if (dir.y > .015 && uHaze.x < .05) {
        vec2 p = dir.xz / (dir.y + .06) * 34.0 + uTime * vec2(.035, .012);
        p = vec2(p.x * .82 + p.y * .57, p.y * .82 - p.x * .57);
        vec2 q = floor(p) + .5;
        q += 26.0 * vec2(value(q * .018), value(q * .018 + 50.0));
        float n = value(q * vec2(.012, .035)) * .6 + value(q * vec2(.045, .12) + 30.0) * .28 + value(q * vec2(.17, .4) + 70.0) * .12;
        float cover = floor(smoothstep(.5, .78, n) * 4.0 + .5) / 4.0;
        float west = .5 + .5 * dot(normalize(dir.xz), normalize(uSunSeen.xz)), near = pow(west, 3.0);
        vec3 lit1 = mix(uEast * 1.5 + uZenith * .6, uWest * 1.25 + vec3(.0), near) + uSunColour * .12;
        c = mix(c, lit1, cover * .5 * smoothstep(.015, .14, dir.y) * (1.0 - .5 * smoothstep(.5, 1.0, dir.y)));
    }
#endif

    // The sun: made of square cells, round in the rich look, square in the plain one.
    vec3 right = normalize(cross(vec3(0, 1, 0), uSunSeen)), up = cross(uSunSeen, right);
    float ahead = dot(dir, uSunSeen);
    vec2 p = vec2(dot(dir, right), dot(dir, up)) / max(ahead, .001) / uSunSize;
    if (ahead > 0.0 && dir.y > -.02 && uHaze.x < .05) {
#ifdef RICH
        vec2 q = (floor(p * 13.0) + .5) / 13.0;
        float r = length(q);
        // Cooler and redder down its lower side, where there is more air.
        if (r < 1.0) c = uDisc * mix(vec3(.62, .42, .3), vec3(1.0, 1.05, 1.15), smoothstep(-1.0, .8, q.y + .25 * (1.0 - r)));
        else c += uDisc * .035 * step(r, 1.24) + uDisc * .02 * step(r, 1.5);
#else
        float r = max(abs(p.x), abs(p.y));
        if (r < .82) c = uDisc;
        else if (r < 1.0) c = mix(c, uDisc, .55);
#endif
    }
    gl_FragColor = vec4(squeeze(mood(c, dir * 3000.0)), 1.0);
}
