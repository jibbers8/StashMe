uniform sampler2DArray uTiles;
uniform vec3 uSun, uSpring;
uniform float uFar;
varying vec3 vAt;
varying vec2 vTile, vLayer;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
void main() {
    float layer = length(vAt.xz - uSpring.xy) < uSpring.z ? vLayer.y : vLayer.x;
    vec4 c = texture2DArray(uTiles, vec3(vTile, floor(layer + .5)));
    if (c.a < .4) discard;
    float facing = max(0.0, dot(normalize(vFacing), uSun));
    vec3 light = vec3(1.5, .95, .55) * vLight.x * (.25 + .9 * facing) + vec3(.42, .42, .62) * vLight.y * vLight.z * (.8 + .2 * vFacing.y) + vGlow * vec3(1.3, 1.1, .9) + .03;
    float far = smoothstep(.35, 1.0, length(vAt) / uFar);
    gl_FragColor = vec4(mix(c.rgb * light, vec3(.93, .58, .36), far), 1.0);
}
