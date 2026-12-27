// Red: how shut in a place is by what stands in front of it. Green: light coming through the gaps from the sun.
uniform sampler2D uDepth;
uniform vec2 uTexel, uSunAt;
uniform float uNear, uFar, uRays, uTall;
varying vec2 vUv;

float far(vec2 p) {
    float z = texture2D(uDepth, p).r * 2.0 - 1.0;
    return 2.0 * uNear * uFar / (uFar + uNear - z * (uFar - uNear));
}

void main() {
    float d = far(vUv), spin = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float shut = 0.0, all = 0.0;
    if (d < 60.0) {
        float reach = clamp(0.75 / d * uTall, 0.006, 0.16);
        for (int i = 0; i < 10; i++) {
            float a = (float(i) + spin) * 2.399963, r = sqrt((float(i) + 0.5) / 10.0) * reach;
            vec2 o = vec2(cos(a) * uTexel.x / uTexel.y, sin(a)) * r;
            // Pairs on either side, so that a floor seen at a slant does not shut itself in.
            float p = d - far(vUv + o), q = d - far(vUv - o), k = (p + q) * 0.5;
            shut += smoothstep(0.02, 0.28, k) * (1.0 - smoothstep(0.7, 1.8, max(p, q)));
            all += 1.0;
        }
        shut /= all;
    }
    float beam = 0.0;
    if (uRays > 0.01) {
        vec2 step_ = (uSunAt - vUv) / 26.0, p = vUv + step_ * spin;
        float w = 1.0, sum = 0.0;
        for (int i = 0; i < 26; i++) {
            if (texture2D(uDepth, p).r > 0.99999) beam += w;
            sum += w;
            w *= 0.955;
            p += step_;
        }
        vec2 off = (vUv - uSunAt) * vec2(uTexel.y / uTexel.x, 1.0);
        beam *= uRays / sum * exp(-dot(off, off) * 1.1);
    }
    gl_FragColor = vec4(shut, beam, 0.0, 1.0);
}
