#include light.glsl
varying vec3 vAt, vFacing, vOwn, vHeap;
varying vec4 vLight;
uniform vec3 uOrigin, uCell;
uniform float uSunThere; // 0 while the sun is not in the sky
void main() {
    // Right in front of the sun they melt, a great one from the side that is nearest to it and a small one all at once: nothing is left
    // of any of them that is not still a cloud, and nothing blinks as we walk.
    vec3 middle = vec3(vHeap.x, max(vAt.y, 1.0), vHeap.y);
    float whole = dot(normalize(middle), uSunSeen) * fall(9.0, 4.0, vHeap.z);
#ifdef RICH
    float there = 1.0 - smoothstep(.905, .974, max(dot(normalize(vAt), uSunSeen), whole)) * uSunThere;
#else
    // Where the sky behind them is another colour a round hole would be seen for one: they open a block at a time, and raggedly.
    vec2 cell = floor(vOwn.xz - vFacing.xz * .5) + .5, rag = floor(cell / 3.0);
    vec3 mine = vec3(cell.x * uCell.x + uOrigin.x, max(uOrigin.y, 1.0), cell.y * uCell.z + uOrigin.z);
    float ragged = (fract(sin(dot(rag, vec2(12.99, 78.23))) * 43758.5) - .5) * .05;
    float there = 1.0 - smoothstep(.945, .955, max(dot(normalize(mine), uSunSeen) + ragged, whole)) * uSunThere;
#endif
    if (there < .02) discard;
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
    gl_FragColor = vec4(squeeze(mood(mix(c, heaven(vec3(dir.x, max(dir.y, 0.0), dir.z)), lost), vAt)), there);
}
