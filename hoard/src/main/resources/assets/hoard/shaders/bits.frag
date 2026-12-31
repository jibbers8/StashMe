#include light.glsl
uniform sampler2D uPicture;
varying vec2 vPicture;
varying vec4 vColour;
varying vec3 vLight;
varying vec3 vAt;
varying float vGlow;
void main() {
    vec4 c = texture2D(uPicture, vPicture) * vColour;
    if (c.a < .004) discard;
    float own = min(vGlow, 1.0);
    vec3 col = squeeze(through(paint(c.rgb) * mix(vLight, vec3(max(1.0, vGlow) * 1.4), own), vAt));
    // What shines adds to what is behind it, what does not covers it.
    gl_FragColor = vec4(col * c.a, c.a * (1.0 - .75 * own));
}
