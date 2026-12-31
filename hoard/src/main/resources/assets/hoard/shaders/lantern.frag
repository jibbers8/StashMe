#include light.glsl
varying vec3 vColour;
varying vec2 vPlace;
void main() {
    // A paper lantern: brightest at its foot, where the flame is.
    vec3 c = vColour * (1.15 - .55 * step(.34, vPlace.y) + .35 * step(vPlace.y, -.3));
#ifdef RICH
    gl_FragColor = vec4(squeeze(c), 1.0);
#else
    gl_FragColor = vec4(min(c, 1.0), 1.0);
#endif
}
