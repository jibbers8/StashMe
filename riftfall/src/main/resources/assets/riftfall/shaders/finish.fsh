uniform sampler2D uFrom, uSmall, uWide, uContact;
uniform vec3 uBeam;
varying vec2 vUv;

void main() {
    vec3 c = texture2D(uFrom, vUv).rgb;
    vec2 k = texture2D(uContact, vUv).rg;
    c *= 1.0 - min(k.r * 1.05, 0.80) * vec3(1.0, 0.94, 0.86);
    c = c * c;
    c += texture2D(uSmall, vUv).rgb * 0.07 + texture2D(uWide, vUv).rgb * 0.08;
    c += uBeam * k.g * (1.0 - c * 0.6);
    c = sqrt(max(c, 0.0));
    // Shadows lean blue, light leans gold.
    float l = dot(c, vec3(0.30, 0.59, 0.11));
    c = mix(vec3(l), c, 0.88);
    c *= mix(vec3(0.97, 1.00, 1.01), vec3(1.02, 1.00, 0.96), smoothstep(0.05, 0.65, l));
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.10);
    vec2 v = vUv - 0.5;
    c *= 1.0 - smoothstep(0.22, 0.95, dot(v, v) * 2.0) * 0.32;
    c += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
    gl_FragColor = vec4(c, 1.0);
}
