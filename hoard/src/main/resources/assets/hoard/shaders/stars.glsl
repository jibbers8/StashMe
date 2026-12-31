uniform float uTime;

float starHash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }

// The stars over what is there already (more than all of them, up to 2, makes them bigger and brighter, for the small picture that water shows): one square each, in a few of the cells of a grid laid on the six sides of a cube round us.
vec3 stars(vec3 c, vec3 dir, float many) {
    vec3 a = abs(dir);
    vec2 on = a.y > max(a.x, a.z) ? dir.xz / a.y : a.x > a.z ? dir.zy / a.x : dir.xy / a.z;
    float side = a.y > max(a.x, a.z) ? 0.0 : a.x > a.z ? 2.0 + sign(dir.x) : 5.0 + sign(dir.z);
    vec2 g = on * 58.0, cell = floor(g);
    float h = starHash(cell + side * 71.0), clear = smoothstep(.02, .3, dir.y);
    float px = length(vec2(length(dFdx(dir)), length(dFdy(dir)))) * 41.0;
    if (h >= min(many, 1.0) * .3) return c;
    float big = pow(fract(h * 913.7), 7.0), more = max(0.0, many - 1.0), size = (.05 + .07 * big) * (1.0 + .9 * more);
    vec2 at = vec2(.2) + .6 * vec2(fract(h * 311.3), fract(h * 717.1)), d = abs(g - cell - at);
    float in1 = clamp((size - max(d.x, d.y)) / px + .5, 0.0, 1.0) * min(1.0, size / px * 1.5);
    float dark = 1.0 - smoothstep(.02, .5, max(c.r, max(c.g, c.b)));
    return c + (1.0 + 5.0 * more) * in1 * clear * dark * (.35 + 2.4 * big) * mix(vec3(.75, .85, 1.25), vec3(1.25, 1.0, .75), fract(h * 57.0)) * (.8 + .2 * sin(uTime * (1.0 + 2.0 * fract(h * 97.0)) + h * 900.0));
}
