// Finds steps along edges in the finished picture and smooths them, for when there are no samples to do it with.
uniform sampler2D uPicture;
uniform vec2 uStep;
varying vec2 vAt;
float lum(vec2 o) { return dot(texture2D(uPicture, vAt + o * uStep).rgb, vec3(.3, .55, .15)); }
void main() {
    vec3 here = texture2D(uPicture, vAt).rgb;
    float m = dot(here, vec3(.3, .55, .15)), a = lum(vec2(-1, -1)), b = lum(vec2(1, -1)), c = lum(vec2(-1, 1)), d = lum(vec2(1, 1));
    float low = min(m, min(min(a, b), min(c, d))), high = max(m, max(max(a, b), max(c, d)));
    if (high - low < max(.05, high * .14)) { gl_FragColor = vec4(here, 1.0); return; }
    vec2 way = vec2(-((a + b) - (c + d)), (a + c) - (b + d));
    way = clamp(way / (min(abs(way.x), abs(way.y)) + max((a + b + c + d) * .03125, .0078)), -6.0, 6.0) * uStep;
    vec3 p = .5 * (texture2D(uPicture, vAt - way * .1667).rgb + texture2D(uPicture, vAt + way * .1667).rgb);
    vec3 q = p * .5 + .25 * (texture2D(uPicture, vAt - way * .5).rgb + texture2D(uPicture, vAt + way * .5).rgb);
    float l = dot(q, vec3(.3, .55, .15));
    gl_FragColor = vec4(l < low || l > high ? p : q, 1.0);
}
