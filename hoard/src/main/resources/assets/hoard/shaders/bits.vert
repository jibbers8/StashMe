#include light.glsl
attribute vec3 aAt;
attribute vec2 aPicture;
attribute vec4 aColour, aLight, aGlow, aFacing;
uniform mat4 uSee;
varying vec2 vPicture;
varying vec4 vColour;
varying vec3 vLight;
varying vec3 vAt;
varying float vGlow;
void main() {
    vPicture = aPicture;
    vColour = aColour;
    vGlow = aLight.x * 8.0;
    vec3 facing = aFacing.w > .5 ? aFacing.xyz : vec3(0.0, .3, 0.0) + uSun * .5;
#ifdef RICH
    vec3 glow = aGlow.rgb * aGlow.rgb;
#else
    vec3 glow = aGlow.rgb;
#endif
    vLight = lit(facing, aLight.y, aLight.z, glow) + lamps(aAt, facing);
    vAt = aAt;
    // What is right in our face thins out rather than filling the picture.
    if (aFacing.w < .5) vColour.a *= clamp((length(aAt) - .25) * 2.0, 0.0, 1.0);
    gl_Position = uSee * vec4(aAt, 1.0);
}
