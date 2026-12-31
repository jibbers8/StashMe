// Lays the mist over the picture, taking for each pixel the mist of whichever neighbour is as far away as it is.
#include light.glsl
uniform sampler2D uPicture, uDeep;
uniform vec2 uSize, uClip;
varying vec2 vAt;
float ahead(vec2 at) { return uClip.x * uClip.y / (uClip.y - texture2D(uDeep, at).r * (uClip.y - uClip.x)); }
void main() {
    vec2 p = vAt * uSize - .5, f = fract(p), at = (floor(p) + .5) / uSize, one = 1.0 / uSize;
    float here = ahead(vAt), all = 0.0;
    vec4 sum = vec4(0.0);
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2(i == 1 || i == 3 ? 1.0 : 0.0, i > 1 ? 1.0 : 0.0), q = at + o * one, k = mix(1.0 - f, f, o);
        float w = (k.x * k.y + .001) / (abs(ahead(q) - here) / (here * .05 + .1) + .02);
        sum += texture2D(uPicture, q) * w;
        all += w;
    }
    sum /= all;
    float lost = 1.0 - sum.a;
    gl_FragColor = vec4(squeeze(sum.rgb / max(lost, .001)) * lost, sum.a);
}
