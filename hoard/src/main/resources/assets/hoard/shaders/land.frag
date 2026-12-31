#include light.glsl
uniform sampler2DArray uTiles;
uniform vec3 uSpring;
uniform float uThere, uTime;
varying vec3 vAt;
varying vec2 vTile;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
varying vec3 vLayer;
varying float vKind;

// An even scatter of thresholds over the picture, for dissolving one thing into another.
float scatter(vec2 p) { return fract(52.9829189 * fract(dot(floor(p), vec2(.06711056, .00583715)))); }

void main() {
#ifdef FADE
    float s = scatter(gl_FragCoord.xy);
    if (uThere > 0.0 ? s >= uThere : s < 1.0 + uThere) discard;
#endif
    float layer = length(vAt.xz - uSpring.xy) < uSpring.z ? vLayer.y : vLayer.x;
    if (vLayer.z > .5) layer += floor(mod(uTime * 6.0, floor(vLayer.z + .5) + 1.0));
    vec4 c = texture2DArray(uTiles, vec3(vTile, floor(layer + .5)));
#ifdef CUT
    if (c.a < .5) discard;
#endif
    // Plants have no side of their own: they are lit from above and from where the sun is.
    vec3 n = dot(vFacing, vFacing) < .1 ? normalize(vec3(0.0, .6, 0.0) + uSun) : normalize(vFacing);
    vec3 light = lit(n, vLight.x, vLight.y * vLight.z, vGlow) + lamps(vAt, n);
    vec3 col = paint(c.rgb) * light;
    if (vLight.w > 0.0) {
        float own = smoothstep(.35, .85, max(c.r, max(c.g, c.b))) * vLight.w;
        col = mix(col, paint(c.rgb) * 2.6, own);
    }
    gl_FragColor = vec4(squeeze(through(col, vAt)), 1.0);
}
