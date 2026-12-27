uniform sampler2D uSheet;
varying vec2 vUv;

void main() {
    if (texture2D(uSheet, vUv).a < 0.5) discard;
    gl_FragColor = vec4(1.0);
}
