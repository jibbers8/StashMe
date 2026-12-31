#include light.glsl
varying vec3 vAt;
varying vec4 vFlow;
void main() {
    vec3 dir = normalize(vAt);
    vec3 up = reflect(dir, vec3(0, 1, 0));
    float glance = .03 + .97 * pow(1.0 - max(0.0, -dir.y), 5.0);
    vec3 c = mix(vec3(.02, .05, .06), heaven(up), glance);
    gl_FragColor = vec4(squeeze(through(c, vAt)), 1.0);
}
