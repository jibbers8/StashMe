#include light.glsl
attribute vec3 aAt, aStar;
attribute vec4 aCorner; // which corner; how late it lets go; how big it is
uniform mat4 uSee, uBack;
uniform vec3 uOrigin;
uniform float uRise, uTime, uPixel, uDay;
varying vec3 vColour;
varying vec2 vPlace;
void main() {
    float k = clamp((uRise - aCorner.z) / .55, 0.0, 1.0), up = k * k * (3.0 - 2.0 * k);
    vec3 p = aAt + uOrigin;
    p.y += k * 45.0 + k * k * 420.0;
    p.x += sin(uTime * .4 + aAt.z) * 1.6 * min(1.0, k * 8.0);
    p.z += cos(uTime * .33 + aAt.x) * 1.6 * min(1.0, k * 8.0);
    float far = smoothstep(.42, 1.0, k), d;
    // On its way it leaves the place where it began for a place in the sky.
    vec3 dir = normalize(mix(normalize(p), aStar, far * far * (3.0 - 2.0 * far)));
    d = mix(length(p), 5500.0, far);
    p = dir * d;
    float size = max(mix(.34, 0.0, far) + .2 * aCorner.w * (1.0 - far), d * uPixel * (.7 + 1.1 * aCorner.w) * (1.0 + 1.5 * (1.0 - far)));
    // By day only the largest are still to be found, small and pale.
    size *= smoothstep(0.0, .03, k) * (1.0 - .8 * uDay * far);
    p += (uBack[0].xyz * aCorner.x + uBack[1].xyz * aCorner.y) * size;
    float flicker = .85 + .15 * sin(uTime * (2.0 + 3.0 * aCorner.w) + aAt.x * 3.0);
    vColour = mix(vec3(5.0, 2.3, .75), vec3(1.7, 1.6, 1.9) * (.4 + 1.6 * aCorner.w), far) * flicker;
    vColour = mix(vColour, heaven(dir), .93 * uDay * far);
    vPlace = aCorner.xy;
    gl_Position = uSee * vec4(p, 1.0);
    if (dir.y < 0.0 && far > .5) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
}
