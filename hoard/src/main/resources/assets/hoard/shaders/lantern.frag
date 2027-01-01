#include light.glsl
varying vec3 vColour;
varying vec2 vPlace;
void main() {
    // A paper lantern: brightest at its foot, where the flame is.
    vec3 c = vColour * (1.15 - .55 * step(.34, vPlace.y) + .35 * step(vPlace.y, -.3));
#ifdef RICH
    gl_FragColor = vec4(squeeze(c), 1.0);
#else
    // Brighter than the picture can be: its own colour is kept, pale at the flame and darker above.
    vec3 k = vColour / max(1.0, max(vColour.r, max(vColour.g, vColour.b)));
    gl_FragColor = vec4(vPlace.y < -.3 ? mix(k, vec3(1.0, .95, .7), .7) : vPlace.y > .34 ? k * .6 : k, 1.0);
#endif
}
