// What is bright enough to spill over its own edges.
uniform sampler2D uFrom;
uniform vec2 uTexel;
varying vec2 vUv;

void main() {
    vec3 c = texture2D(uFrom, vUv + uTexel * vec2(-1.0, -1.0)).rgb + texture2D(uFrom, vUv + uTexel * vec2(1.0, -1.0)).rgb
           + texture2D(uFrom, vUv + uTexel * vec2(-1.0, 1.0)).rgb + texture2D(uFrom, vUv + uTexel).rgb;
    c *= 0.25;
    float m = max(c.r, max(c.g, c.b));
    gl_FragColor = vec4(c * c * smoothstep(0.62, 0.98, m), 1.0);
}
