#include light.glsl
uniform float uNight;
varying vec3 vDir;
void main() {
    vec3 dir = normalize(vDir);
    vec3 c = heaven(dir);
    // The sun: square cells, in a round (rich) or square (classic) shape.
    vec3 right = normalize(cross(vec3(0, 1, 0), uSunSeen)), up = cross(uSunSeen, right);
    float ahead = dot(dir, uSunSeen);
    vec2 p = vec2(dot(dir, right), dot(dir, up)) / max(ahead, .001) / .13;
    if (ahead > 0.0 && max(abs(p.x), abs(p.y)) < 1.0) {
        vec2 q = (floor(p * 16.0) + .5) / 16.0;
        if (length(q) < 1.0) c = vec3(9.0, 4.6, 1.6);
    }
    gl_FragColor = vec4(squeeze(c), 1.0);
}
