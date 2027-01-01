// One step of the light that spills from bright things: halves the picture, or lays a small one over the next bigger.
uniform sampler2D uPicture;
uniform vec2 uStep;
uniform float uFirst, uMuch;
varying vec2 vAt;
void main() {
    vec3 c = vec3(0.0);
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) c += texture2D(uPicture, vAt + vec2(x, y) * uStep).rgb * (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
    c /= 16.0;
    // The nought first: what is no number comes out as nought then, and does not spread.
    c = max(vec3(0.0), c);
    if (uFirst > .5) {
        c = min(c, vec3(1.0));
        // Only what is brighter than sunlit ground. Averaged while still squeezed, so that one bright pixel cannot flash.
        c = c / max(1.0 - max(c.r, max(c.g, c.b)), .02);
        float b = max(c.r, max(c.g, c.b));
        c *= smoothstep(1.5, 4.0, b) * min(1.0, 5.0 / b);
    }
    gl_FragColor = vec4(c * uMuch, 1.0);
}
