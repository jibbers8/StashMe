#include light.glsl
uniform vec3 uDisc;
uniform float uSunSize, uThere;
varying vec3 vAt, vOwn, vFacing;
varying float vPaint;
float scatter(vec2 p) { return fract(52.9829189 * fract(dot(floor(p), vec2(.06711056, .00583715)))); }
void main() {
    vec3 dir = normalize(vAt);
    if (scatter(gl_FragCoord.xy) >= uThere || dir.y < -.01) discard;
    // What is behind the sun is hidden by it, cell for cell.
    float ahead = dot(dir, uSunSeen);
    vec3 right = normalize(cross(vec3(0, 1, 0), uSunSeen)), up = cross(uSunSeen, right);
    vec2 p = vec2(dot(dir, right), dot(dir, up)) / ahead / uSunSize;
    p = (floor(p * 13.0) + .5) / 13.0;
#ifdef RICH
    float from = length(p);
#else
    // Here the sun is square.
    float from = max(abs(p.x), abs(p.y));
#endif
    if (vOwn.z < 0.0 && from < 1.0) discard;
    vec3 n = normalize(vFacing), in1 = -normalize(vOwn);
    float lit1 = max(0.0, dot(n, in1)), near = 1.0 / (.4 + dot(vOwn, vOwn) * .6);
    vec3 paint1 = vPaint < .5 ? vec3(.035, .02, .035) : vPaint < 1.5 ? vec3(.75, .4, .1) : vPaint < 3.5 ? vec3(8.0, 5.0, 1.0) : vPaint < 4.5 ? vec3(.06, .02, .075) : vPaint < 5.5 ? vec3(.17, .03, .09) : vPaint < 6.5 ? vec3(.44, .07, .08) : vPaint < 7.5 ? vec3(.95, .4, .07) : vec3(1.0, .6, .1);
    bool skin = vPaint > 3.5 && vPaint < 7.5;
#ifdef RICH
    vec3 c = paint1 * (uDisc * .55 * lit1 * near + uSkyColour * (.6 + .4 * n.y)) + (vPaint > 7.5 ? vec3(2.4, 1.1, .15) : vPaint > 2.5 && !skin ? vec3(3.0, 1.6, .2) : vec3(0.0));
    // The sun comes through her wings.
    if (skin) c += uDisc * paint1 * .16 * near;
    // Five thousand blocks of evening lie between us and her.
    c = mix(c, heaven(vec3(dir.x, max(dir.y, 0.0), dir.z)), .05 + (vOwn.z < 0.0 ? .16 : 0.0));
#else
    vec3 c = mix(vec3(.24, .15, .24), vec3(.85, .5, .25), vPaint > .5 && vPaint < 1.5 || vPaint > 6.5 ? .6 : skin ? .12 * (vPaint - 3.0) : .3 * lit1);
#endif
    gl_FragColor = vec4(squeeze(c), 1.0);
}
