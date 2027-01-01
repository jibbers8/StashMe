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
    vec3 col = paint(c.rgb) * mix(vLight, vec3(max(1.0, vGlow) * 1.4), own);
    float adds = .75;
#ifndef RICH
    // Red is a warning. Cut off at the brightest there is it would be orange, and white over snow: so it stays red, and covers what is behind it.
    float red = own * clamp((c.r - max(c.g, c.b) * 1.6) / max(c.r, .01), 0.0, 1.0), over = max(1.0, max(col.r, max(col.g, col.b)));
    col = mix(col, mix(col / over, vec3(1.0), min(.3, (over - 1.0) * .05)), red);
    adds = mix(.75, .1, red);
#endif
    col = squeeze(through(col, vAt));
    // What shines adds to what is behind it, what does not covers it.
    gl_FragColor = vec4(col * c.a, c.a * (1.0 - adds * own));
}
