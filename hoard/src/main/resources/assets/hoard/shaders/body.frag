#include light.glsl
#include shade.glsl
uniform sampler2D uPicture;
uniform vec3 uGlow;
uniform vec2 uLight;
uniform vec4 uFlash;
uniform float uGone, uShine, uUnder, uSeam, uPlain, uRim;
varying vec2 vPicture;
varying vec3 vFacing, vAt, vOwn;
void main() {
    vec4 c = texture2D(uPicture, vPicture);
    if (c.a < .003) discard;
    vec3 q = floor(vOwn + .01);
    if (fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453) < uGone) discard;
#ifndef DEPTH
    // Cloth and skin have no facing of their own: they are lit on whichever side we see, and the sun comes through a little.
    bool skin = dot(vFacing, vFacing) < 1e-9;
    vec3 n = skin ? normalize(cross(dFdx(vAt), dFdy(vAt))) : normalize(vFacing);
    if (skin && dot(n, vAt) > 0.0) n = -n;
    vec3 tint = paint(c.rgb), dir = normalize(vAt);
#ifdef RICH
    float sun = shade(vAt + n * .07 + uSun * .04, uLight.x), sky = uLight.y * (.35 + .65 * uLight.y), facing = dot(n, uSun);
    vec3 shadow = mix(uGroundColour, uSkyColour, .5 + .5 * n.y) * sky + vec3(.024, .026, .038);
    // In the shade of a wood somebody dark would be gone: the sides that turn away from us catch the sky, and all of them a little.
    shadow += uSkyColour * (.25 + .75 * uLight.y) * (1.0 - sun) * (.28 + 1.3 * pow(1.0 - max(0.0, -dot(n, dir)), 2.0));
    // The land's shade is blue. On steel and white cloth that much of it would look like paint, so here it is mostly grey.
    shadow = mix(vec3(dot(shadow, vec3(.3, .5, .2))), shadow, .33);
    vec3 light = uSunColour * sun * max(facing, 0.0) + shadow + uGlow * uGlow * uGlowColour * (.7 + .3 * n.y) + lamps(vAt, n);
    // A thin line of light on whatever stands between us and the sun, which is what tells it from the shade behind it.
    light += uSunColour * sun * .5 * pow(1.0 - max(0.0, -dot(n, dir)), 4.0) * max(0.0, dot(dir, uSun) + .3);
    if (skin) light += uSunColour * sun * tint * 1.3 * max(0.0, -facing);
#else
    vec3 light = lit(n, uLight.x * passing(vAt), uLight.y, uGlow) + lamps(vAt, n);
    if (skin) light += uSunColour * uLight.x * .5 * max(0.0, -dot(n, uSun));
#endif
    light += shaft(vAt, n);
    // What we carry is seen from so near that a blue sky would make plastic of steel: some of its colour is left out.
    light = mix(light, vec3(dot(light, vec3(.3, .55, .15))), uPlain);
#ifdef RICH
    float own = 2.5;
#else
    float own = 1.35;
#endif
    // Paint that is not quite solid shines by itself, more the more solid it is.
    vec3 col = tint * (c.a < .999 ? light * (1.0 - c.a) + vec3(own) * c.a * uShine : light);
    // The cracks in something that is broken.
    if (c.a < .006) col = mix(col, vec3(1.9, .82, .13), uSeam);
    float edge = 1.0 - abs(dot(n, dir));
    // Somebody open to a finisher: a band of light runs up him, a few pixels high, and a little of it stays on his edges. uRim says where it is.
    float band = step(fract(uRim - floor(vOwn.y + .01) / 30.0), .1);
    col = mix(col, paint(uFlash.rgb) * 1.5, uFlash.a * (uRim > 0.0 ? max(band, .5 * pow(edge, 5.0)) : 1.0));
#ifdef MIRROR
    if (vAt.y < uUnder) discard;
#endif
    gl_FragColor = vec4(squeeze(through(col, vAt)), 1.0);
#endif
}
