#include light.glsl
uniform sampler2D uPicture;
uniform vec3 uGlow, uHaze;
uniform vec2 uLight;
uniform vec4 uFlash;
uniform float uGone, uFar;
varying vec2 vPicture;
varying vec3 vFacing, vAt, vOwn;
void main() {
    vec4 c = texture2D(uPicture, vPicture);
    if (c.a < .003) discard;
    vec3 q = floor(vOwn + .01);
    if (fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453) < uGone) discard;
    // Cloth and skin have no facing of their own.
    vec3 n = dot(vFacing, vFacing) < 1e-9 ? normalize(cross(dFdx(vAt), dFdy(vAt))) : normalize(vFacing);
    vec3 light = lit(n, uLight.x, uLight.y, uGlow * uGlow) + lamps(vAt, n);
    // Paint that is not quite solid shines by itself, more the more solid it is.
    vec3 col = paint(c.rgb) * (c.a < .999 ? mix(light, vec3(2.5), c.a) : light);
    col = mix(col, paint(uFlash.rgb) * 1.5, uFlash.a);
    float far = smoothstep(.35, 1.0, length(vAt) / uFar);
    gl_FragColor = vec4(squeeze(mix(col, uHaze, far)), 1.0);
}
