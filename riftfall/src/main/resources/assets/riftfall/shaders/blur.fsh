uniform sampler2D uFrom;
uniform vec2 uTexel;
varying vec2 vUv;

void main() {
    vec4 c = texture2D(uFrom, vUv) * 0.2270;
    c += (texture2D(uFrom, vUv + uTexel * 1.3846) + texture2D(uFrom, vUv - uTexel * 1.3846)) * 0.3162;
    c += (texture2D(uFrom, vUv + uTexel * 3.2308) + texture2D(uFrom, vUv - uTexel * 3.2308)) * 0.0703;
    gl_FragColor = c;
}
