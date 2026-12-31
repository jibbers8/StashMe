uniform sampler2D uPicture;
uniform vec3 uSun, uGlow;
uniform vec2 uLight;
uniform vec4 uFlash;
uniform float uGone;
varying vec2 vPicture;
varying vec3 vFacing, vAt, vOwn;
void main() {
    vec4 c = texture2D(uPicture, vPicture);
    if (c.a < .003) discard;
    vec3 q = floor(vOwn + .01);
    if (fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453) < uGone) discard;
    // Cloth and skin have no facing of their own.
    vec3 n = dot(vFacing, vFacing) < 1e-9 ? normalize(cross(dFdx(vAt), dFdy(vAt))) : normalize(vFacing);
    vec3 light = vec3(1.5, .95, .55) * uLight.x * (.2 + .95 * max(0.0, dot(n, uSun))) + vec3(.42, .42, .62) * uLight.y * (.8 + .2 * n.y) + uGlow * vec3(1.3, 1.1, .9) + .03;
    vec3 col = c.a < .999 ? c.rgb * mix(light, vec3(2.0), c.a) : c.rgb * light;
    gl_FragColor = vec4(mix(col, uFlash.rgb, uFlash.a), 1.0);
}
