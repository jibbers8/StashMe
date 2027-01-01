#include light.glsl
uniform vec3 uOrigin, uCell;
varying vec3 vAt, vFacing, vOwn;
varying vec4 vLight;
uniform float uSunThere; // 0 while the sun is not in the sky
float scatter(vec2 p) { return fract(52.9829189 * fract(dot(floor(p), vec2(.06711056, .00583715)))); }
void main() {
    // Right in front of the sun there are none: a hole with a ragged edge, further out and never further in, and nothing blinks as we walk.
    vec3 cell = floor(vOwn - vFacing * .5 + .001) + .5;
    vec3 middle = vec3(cell.x * uCell.x + uOrigin.x, uOrigin.y, cell.z * uCell.z + uOrigin.z);
    float rag = fract(sin(dot(floor(cell.xz / 4.0), vec2(12.9898, 78.233))) * 43758.5453);
    float gone = smoothstep(-.007, .007, dot(normalize(middle), uSunSeen) - .962 + .02 * rag) * uSunThere;
    if (scatter(gl_FragCoord.xy) < gone) discard;
    vec3 dir = normalize(vAt);
    float d = length(vAt.xz), west = .5 + .5 * dot(normalize(vAt.xz), normalize(uSunSeen.xz));
    float facing = max(0.0, dot(vFacing, uSun));
#ifdef RICH
    // Shade the colour of the sky behind them, sun on the sides that face it, and a red light from under the edge of the world on their bellies.
    vec3 c = (uSkyColour * .75 + uGroundColour * .55) * vLight.y * (.8 + .25 * vFacing.y);
    c += uSunColour * vLight.x * (.05 + .42 * facing);
    // By a moon or a morning sun, which are not red, there is little of that.
    float red = clamp((uSunColour.r / max(uSunColour.b, .001) - 2.5) * .9, 0.0, 1.0);
    c += uSunColour * mix(vec3(.12, .13, .16), vec3(.4, .16, .14), red) * max(0.0, -vFacing.y) * (.35 + .8 * west) * mix(1.15, .3, vLight.z);
    // Those between us and the sun are burning at the edges.
    c += uSunColour * vLight.x * .55 * pow(max(0.0, dot(dir, uSunSeen)), 10.0);
#else
    vec3 c = mix(vec3(.62, .54, .66), vec3(1.0, .86, .74), clamp(.35 + .6 * vLight.x * (.3 + facing) - .25 * vFacing.y * .5 - .35 * vLight.z * step(vFacing.y, -.5), 0.0, 1.0)) * min(vec3(1.0), uSkyColour * .8 + uSunColour * .7);
#endif
    float lost = max(1.0 - exp(-d * .00021), smoothstep(1900.0, 3000.0, d));
    gl_FragColor = vec4(squeeze(mood(mix(c, heaven(vec3(dir.x, max(dir.y, 0.0), dir.z)), lost), vAt)), 1.0);
}
