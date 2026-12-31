// Takes the scatter out of the mist without letting it run over edges.
uniform sampler2D uPicture, uDeep;
uniform vec2 uStep, uClip;
varying vec2 vAt;
float ahead(vec2 at) { return uClip.x * uClip.y / (uClip.y - texture2D(uDeep, at).r * (uClip.y - uClip.x)); }
void main() {
    float here = ahead(vAt), all = 0.0;
    vec4 sum = vec4(0.0);
    for (int i = -3; i <= 3; i++) {
        vec2 at = vAt + uStep * float(i);
        float w = (1.0 - abs(float(i)) * .22) * exp(-abs(ahead(at) - here) / (here * .08 + .3));
        sum += texture2D(uPicture, at) * w;
        all += w;
    }
    gl_FragColor = sum / all;
}
