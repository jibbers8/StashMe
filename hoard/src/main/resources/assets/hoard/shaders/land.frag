#include light.glsl
uniform sampler2DArray uTiles;
uniform vec3 uSpring, uHaze;
uniform float uFar;
varying vec3 vAt;
varying vec2 vTile, vLayer;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
void main() {
    float layer = length(vAt.xz - uSpring.xy) < uSpring.z ? vLayer.y : vLayer.x;
    vec4 c = texture2DArray(uTiles, vec3(vTile, floor(layer + .5)));
    if (c.a < .4) discard;
    vec3 n = normalize(vFacing);
    vec3 light = lit(n, vLight.x, vLight.y * vLight.z, vGlow * vGlow) + lamps(vAt, n);
    float far = smoothstep(.35, 1.0, length(vAt) / uFar);
    gl_FragColor = vec4(squeeze(mix(paint(c.rgb) * light, uHaze, far)), 1.0);
}
