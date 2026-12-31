#include light.glsl
varying vec3 vColour;
varying vec2 vPlace;
void main() {
#ifdef RICH
    gl_FragColor = vec4(squeeze(vColour), 1.0);
#else
    gl_FragColor = vec4(min(vColour, 1.0), 1.0);
#endif
}
