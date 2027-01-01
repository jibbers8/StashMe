// The last thing done to the picture: back from light to colours, and whatever a blow or a spell does to all of it.
uniform sampler2D uPicture, uGlow;
uniform vec4 uFlash;
uniform vec2 uHurtWay;
uniform vec3 uTintDark, uTintLight;
uniform float uHurt, uGrey, uPunch, uBars, uDark, uWide, uBloom, uOpen;
varying vec2 vAt;

vec3 look(vec2 at) {
    vec3 c = texture2D(uPicture, at).rgb;
#ifdef RICH
    c = c / max(1.0 - max(c.r, max(c.g, c.b)), .004);
#endif
    return c;
}

void main() {
    vec2 out1 = vAt - .5;
    vec3 c;
    if (uPunch > .002) {
        c = vec3(0.0);
        float k = uPunch * .12 * smoothstep(.05, .7, length(out1));
        for (int i = 0; i < 8; i++) c += look(.5 + out1 * (1.0 - k * float(i) / 7.0));
        c /= 8.0;
    } else c = look(vAt);
#ifdef RICH
    c += texture2D(uGlow, vAt).rgb * uBloom * .22;
    c *= uOpen;
    // Bright things roll off to a warm white, dark ones keep their depth. Some of it goes by brightness alone, so that strong colours stay themselves.
    float b = max(c.r, max(c.g, c.b)) + 1e-4;
    vec3 each = c * (2.51 * c + .03) / (c * (2.43 * c + .59) + .14), whole = c / b * (b * (2.51 * b + .03) / (b * (2.43 * b + .59) + .14));
    c = pow(clamp(mix(whole, each, .62), 0.0, 1.0), vec3(1.0 / 2.2));
    float l = dot(c, vec3(.3, .55, .15));
    c *= mix(uTintDark, uTintLight, smoothstep(.05, .7, l));
    c *= 1.0 - .22 * smoothstep(.25, .75, dot(out1, out1) * 1.6);
#endif
    float grey = dot(c, vec3(.3, .55, .15));
    c = mix(c, vec3(grey * .96, grey * .98, grey * 1.04), uGrey);
    float edge = dot(out1, out1) * 2.0;
    // Red, but not darker: this is when one has to see.
    // It leans to the side the blow came from, if there is one.
    float lean = mix(1.0, .35 + 1.3 * smoothstep(-.2, .8, dot(normalize(out1 + 1e-4), uHurtWay)), step(.01, dot(uHurtWay, uHurtWay)));
    float red = clamp(uHurt * lean * smoothstep(.12, .95, edge) * 1.2, 0.0, 1.0);
#ifndef RICH
    // In steps, as everything is painted there.
    red = floor(red * 6.0 + .5) / 6.0;
#endif
    c = mix(c, vec3(min(1.0, grey * 1.15 + .2), c.g * .62, c.b * .58), red);
    c = mix(c, uFlash.rgb, uFlash.a);
    c *= 1.0 - uDark;
    if (abs(out1.y) > .5 - uBars * .11) c = vec3(0.0);
    gl_FragColor = vec4(c, 1.0);
}
