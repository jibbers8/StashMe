#include light.glsl
#include shade.glsl
uniform sampler2D uPicture;
uniform vec3 uGlow;
uniform vec2 uLight;
uniform vec4 uFlash, uStruck;
uniform float uGone, uShine, uUnder, uSeam, uPlain, uRim, uReads, uCloseBy;
varying vec2 vPicture;
varying vec3 vFacing, vAt, vOwn;
#ifndef DEPTH
// Sixteen steps from nothing to everything, spread as evenly as they can be over four pixels by four.
float evenly(vec2 p) { p = floor(p); return fract(p.x / 2.0 + p.y * p.y * .75); }
float net(vec2 p) { return evenly(p * .5) * .25 + evenly(p) + .03; }
float grit(vec3 p) { return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453); }
// Which of two lands of a soft random map this pixel of it is in.
float side(vec3 p) {
    p = (p + .5) / vec3(8.1, 6.3, 8.1);
    vec3 i = floor(p), f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(grit(i), grit(i + vec3(1, 0, 0)), f.x), mix(grit(i + vec3(0, 1, 0)), grit(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(grit(i + vec3(0, 0, 1)), grit(i + vec3(1, 0, 1)), f.x), mix(grit(i + vec3(0, 1, 1)), grit(i + vec3(1, 1, 1)), f.x), f.y);
    return step(.5, mix(a, b, f.z));
}
// Where the two meet: a line one pixel wide that wanders over a body as a crack does, with gaps in it.
// Only along the face we see: where the two lie one under the other all of it would be crack.
vec3 own1 = vec3(0.0); // how its own place changes from pixel to pixel: to be asked before anything is thrown away
float crack(vec3 q) {
    vec3 face = abs(own1), on = vec3(1.0) - step(max(face.x, max(face.y, face.z)) * .999, face);
    float s = side(q), t = on.x * abs(s - side(q + vec3(1, 0, 0))) + on.y * abs(s - side(q + vec3(0, 1, 0))) + on.z * abs(s - side(q + vec3(0, 0, 1)));
    return min(t, 1.0) * step(grit(floor(q / 4.0) + 7.0), .68);
}
#endif
void main() {
#ifndef DEPTH
    own1 = cross(dFdx(vOwn), dFdy(vOwn));
    vec3 flat1 = cross(dFdx(vAt), dFdy(vAt));
#endif
    vec4 c = texture2D(uPicture, vPicture);
    if (c.a < .003) discard;
    vec3 q = floor(vOwn + .01);
    if (fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453) < uGone) discard;
#ifndef DEPTH
    // What is right in front of our eyes is seen through, as through a fine net, rather than be all there is to see.
    if (uCloseBy > 0.0 && net(gl_FragCoord.xy) > smoothstep(.3, 1.0, length(vAt) / uCloseBy)) discard;
    // Cloth and skin have no facing of their own: they are lit on whichever side we see, and the sun comes through a little.
    bool skin = dot(vFacing, vFacing) < 1e-9;
    vec3 n = skin ? normalize(flat1) : normalize(vFacing);
    if (skin && dot(n, vAt) > 0.0) n = -n;
    vec3 tint = paint(c.rgb), dir = normalize(vAt);
#ifdef RICH
    float sun = shade(vAt + n * .07 + uSun * .04, uLight.x), sky = uLight.y * (.35 + .65 * uLight.y), facing = dot(n, uSun);
    vec3 shadow = mix(uGroundColour, uSkyColour, .5 + .5 * n.y) * sky + vec3(.024, .026, .038);
    // In the shade of a wood somebody dark would be gone: the sides that turn away from us catch the sky, and all of them a little.
    shadow += uSkyColour * (.25 + .75 * uLight.y) * (1.0 - sun) * (.28 + 1.3 * power(1.0 - max(0.0, -dot(n, dir)), 2.0));
    // The land's shade is blue. On steel and white cloth that much of it would look like paint, so here it is mostly grey.
    shadow = mix(vec3(dot(shadow, vec3(.3, .5, .2))), shadow, .33);
    vec3 light = uSunColour * sun * max(facing, 0.0) + shadow + uGlow * uGlow * uGlowColour * (.7 + .3 * n.y) + lamps(vAt, n);
    // A thin line of light on whatever stands between us and the sun, which is what tells it from the shade behind it.
    light += uSunColour * sun * .5 * power(1.0 - max(0.0, -dot(n, dir)), 4.0) * max(0.0, dot(dir, uSun) + .3);
    if (skin) light += uSunColour * sun * tint * 1.3 * max(0.0, -facing);
#else
    vec3 light = lit(n, uLight.x * passing(vAt), uLight.y, uGlow) + lamps(vAt, n);
    if (skin) light += uSunColour * uLight.x * .5 * max(0.0, -dot(n, uSun));
#endif
    light += shaft(vAt, n);
    // Dark places stay dark, but whoever is in them must be read: who he is and where his arm is. So nobody is ever darker than this, a little cool,
    // least of all near by, and the sides that turn away from us catch some of what sky there is. What is raised over us we see from below.
    float close1 = mix(1.0, .65, smoothstep(18.0, 44.0, length(vAt))), turned = power(1.0 - abs(dot(n, dir)), 3.0), least = uReads * close1 * (.92 + .10 * n.y + .08 * n.x), dim = max(0.0, 1.0 - dot(light, vec3(.3, .55, .15)) / least);
    light += vec3(.86, 1.0, 1.25) * least * (dim + .9 * turned * smoothstep(0.0, .5, dim));
    // What we carry is seen from so near that a blue sky would make plastic of steel: some of its colour is left out.
    light = mix(light, vec3(dot(light, vec3(.3, .55, .15))), uPlain);
#ifdef RICH
    float own = 2.5;
#else
    float own = 1.35;
#endif
    // Paint that is not quite solid shines by itself, more the more solid it is.
    vec3 col = tint * (c.a < .999 ? light * (1.0 - c.a) + vec3(own) * c.a * uShine : light);
#ifdef RICH
    // Even black cloth has a little shine on it, and only the dark shows that.
    col += vec3(.86, 1.0, 1.25) * least * dim * .010 * (1.0 + turned) * (1.0 - uPlain);
#endif
    // The cracks in something that is broken.
    if (c.a < .006) col = mix(col, vec3(1.9, .82, .13), uSeam);
    float edge = 1.0 - abs(dot(n, dir));
    if (uFlash.a > 0.0) {
        float much = 1.0;
        // Somebody open to a finisher is cracked all over, a pixel wide, and it glows out of him.
        if (uRim > 0.0) much = max(crack(q) * uRim, .35 * power(edge, 5.0));
        // A blow lights up what is round it, with a ragged edge, and a thin line along the outside of the rest.
        else if (uStruck.w > 0.0) much = max(step(length(vAt - uStruck.xyz) + grit(q) * uStruck.w * .5, uStruck.w), .8 * power(edge, 4.0));
        col = mix(col, paint(uFlash.rgb) * 1.5, uFlash.a * much);
    }
#ifdef MIRROR
    if (vAt.y < uUnder) discard;
#endif
    gl_FragColor = vec4(squeeze(through(col, vAt)), 1.0);
#endif
}
