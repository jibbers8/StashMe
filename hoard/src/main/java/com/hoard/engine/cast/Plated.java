package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Somebody in full plate with something long in both hands, and how they use it. */
abstract class Plated extends Human {
    protected Plated(String name) {
        super(name);
        hunch = 2;
        readyHunch = 9;
        runHunch = 20;
        readyKnees = 1.8f;
        walkSpeed = 1.4f;
        runSpeed = 4.4f;
        walkStride = 1.45f;
        runStride = 2.7f;
        bob = 1;
        runBob = 1.5f;
    }

    /** Held low across the body, ready across the front with its end up, and over the shoulder to run. half: how far down the shaft the left hand is. */
    protected void stance(double k, double half) {
        arms(hand(7 * k, -1 * k, -3 * k, 8, -34, 0), hand(1.2 * k, 5 * k, -8.6 * k, -32, 50, 0), hand(6 * k, 4 * k, -4 * k, 20, 70, 0), hand(-6.5 * k, -1.5 * k, -2 * k, 0, 0, 0), hand(-5 * k, 3 * k, -7 * k, 0, 20, 0), hand(-6 * k, 2 * k, -4 * k, 0, 0, 0));
        readyTurn = -22;
        limbs.get(footL).readyFront = (float) (3.5 * k);
        limbs.get(footR).readyFront = (float) (-3 * k);
        limbs.get(footR).readyOut = (float) (1.6 * k);
        limbs.get(footL).readyOut = (float) (.8 * k);
        twoHands("bladeR", 0, 0, half, 1);
    }

    /** Over the head and down. at: when it lands; k: how big the body is; low: how far down it points when it stops, in degrees. */
    protected void chop(double at, double end, double reach, double k, double low, double step) {
        double a = at, f = -16 * step;
        act(new Act("chop", a, a + .13, end, reach, 36).going(a - .14, a + .04, step)).big(k)
                .key(a * .32, "chest 4 -14 0 | hip+ 0 -1.6 2 | head -4 12 0 | handR@ 6 12 -6 0 88 0")
                .key(a * .66, "chest 15 -10 0 | hip 5 -4 0 | hip+ 0 .4 3 | head -13 12 0 | handR@ 4.5 16 -2 0 128 0 | footL@ 0 .6 -1")
                .key(a * .87, "chest 19 -10 0 | hip 7 -4 0 | hip+ 0 1.2 3.4 | head -16 12 0 | handR@ 4.5 17 -.5 0 146 0 | footL@ 0 2.4 -3 0 12 | jaw -14 0 0")
                .key(a + .02, 'i', "chest -14 3 0 | hip -8 0 0 | hip+ 0 -2.6 -3.4 | head 16 -2 0 | handR@ 1.5 3.5 -10.4 2 " + (4 - low) + " 0 | footL@ 0 0 " + f + " 0 0 | footR@ 0 0 0 | jaw -30 0 0")
                .key(a + .07, 'l', "chest -18 3 0 | hip+ 0 -4.2 -3.8 | handR@ 1.5 2.6 -10.4 2 " + -low + " 0")
                .key(a + .16, 'o', "chest -15 3 0 | hip+ 0 -3.2 -3.6 | handR@ 1.5 3.6 -10.4 2 " + (6 - low) + " 0")
                .key(a + .5, 's', "chest -16 3 0 | hip -8 0 0 | hip+ 0 -3.4 -3.4 | head 12 0 0 | handR@ 1.5 3 -10.4 2 " + (2 - low) + " 0 | footR@ 0 0 " + f * .2 + " 0 -16 | jaw -8 0 0")
                .key(a + (end - a) * .72, "chest -6 -6 0 | hip -2 0 0 | hip+ 0 -1.6 -1 | head 4 4 0 | handR@ 4 4 -8 10 20 0 | footR@ 0 0 " + f * .9 + " 0 0");
    }

    /** All the way across, from its right. */
    protected void sweep(double at, double end, double reach, double k, double step) {
        double a = at, f = -16 * step;
        act(new Act("sweep", a, a + .2, end, reach, 160).going(a - .14, a + .1, step)).big(k)
                .key(a * .4, "chest 2 -34 -3 | hip 0 -14 0 | hip+ .8 -1.4 2 | head 0 34 0 | handR@ 7 7 -1 -50 12 50")
                .key(a * .82, "chest 6 -58 -6 | hip 0 -26 0 | hip+ 1.4 -2.4 3 | head 0 58 0 | handR@ 6.5 7.5 2 -84 6 80 | footL@ 0 1 -2 | jaw -12 0 0")
                .key(a + .02, 'i', "chest -4 -6 2 | hip -4 2 0 | hip+ 0 -2 -2.4 | head 6 6 0 | handR@ 4 5 -9 -14 -2 90 | footL@ 0 0 " + f + " | footR@ 0 0 0 | jaw -28 0 0")
                .key(a + .12, 'l', "chest -6 40 5 | hip -4 20 0 | hip+ -1 -2.4 -3 | head 6 -30 0 | handR@ 0 5 -10 34 -2 92 | footR@ 0 0 " + f * .25 + " 0 -20")
                .key(a + .25, 'o', "chest -4 62 8 | hip -2 32 0 | hip+ -1.6 -2 -3 | head 4 -50 0 | handR@ -4 6 -8.4 80 4 94 | footR@ 0 0 " + f * .4 + " 0 -20")
                .key(a + .55, 's', "chest -3 54 7 | hip -2 28 0 | hip+ -1.4 -1.8 -2 | head 3 -44 0 | handR@ -4 5 -8 74 -6 84 | footR@ 0 0 " + f + " 0 0 | jaw -8 0 0");
    }

    /** From beside the hip, behind the point, a long step. */
    protected void thrust(double at, double end, double reach, double k, double step) {
        double a = at, f = -16 * step;
        act(new Act("thrust", a, a + .16, end, reach, 22).going(a - .16, a + .07, step)).big(k)
                .key(a * .4, "chest 2 -40 0 | hip 0 -18 0 | hip+ .5 -2 2.4 | head -2 38 0 | handR@ 6.5 5 1 34 3 60")
                .key(a * .8, "chest 2 -54 0 | hip 0 -24 0 | hip+ .8 -3 4 | head -2 52 0 | handR@ 6.5 5 5 52 3 80 | footL@ 0 1 -2 | jaw -12 0 0")
                .key(a + .02, 'i', "chest -12 16 0 | hip -7 10 0 | hip+ 0 -3.4 -4.6 | head 13 -16 0 | handR@ 1.5 7 -10.4 -22 2 90 | footL@ 0 0 " + f + " | footR@ 0 0 " + f * .1 + " 0 -28 | jaw -28 0 0")
                .key(a + .14, 'o', "chest -14 20 0 | hip -8 12 0 | hip+ 0 -3.9 -5.4 | head 15 -20 0 | handR@ 1 7 -10.8 -28 1 90 | footR@ 0 0 " + f * .4 + " 0 -28")
                .key(a + .46, 's', "chest -9 10 0 | hip -5 6 0 | hip+ 0 -3 -3 | head 9 -10 0 | handR@ 3 4.6 -8 -10 -8 50 | footR@ 0 0 " + f * .85 + " 0 0 | jaw -8 0 0");
    }

    /** Up, and down on top of it with the point first, this many degrees below level: a long shaft cannot stand up under him. */
    protected void plunge(double at, double end, double reach, double k, double far, double high, double low) {
        double a = at;
        act(new Act("plunge", a, a + .14, end, reach, 360).leaping(a * .52, a, far, high)).big(k)
                .key(a * .24, "chest -16 -8 0 | hip -8 0 0 | hip+ 0 -4.4 1 | head 16 6 0 | handR@ 6 2 -6 10 10 0")
                .key(a * .46, 's', "chest -22 -8 0 | hip -10 0 0 | hip+ 0 -5.6 1.4 | head 24 6 0 | handR@ 6 1 -6 10 0 0 | jaw -10 0 0")
                .key(a * .62, 'o', "chest 14 -4 0 | hip 8 0 0 | hip+ 0 1.5 0 | head -6 4 0 | handR@ 3.5 15 -5 6 30 0 | footR@ 0 1 4 0 -40 | footL@ 0 4 -3 0 -20 | jaw -24 0 0")
                .key(a * .84, "chest 20 0 0 | hip 10 0 0 | head -20 0 0 | handR@ 1.5 17 -5 0 " + (18 - low) + " 0 | footR@ 0 5 6 0 -50 | footL@ 0 7 -2 0 -30")
                .key(a + .015, 'i', "chest -22 0 0 | hip -12 0 0 | hip+ 0 -5.4 1 | head 22 0 0 | handR@ .5 7 -9 0 " + (2 - low) + " 0 | footR@ 0 0 5 0 -20 | footL@ 0 0 -4 0 0 | jaw -36 0 0")
                .key(a + .07, 'l', "chest -27 0 0 | hip+ 0 -7 1 | handR@ .5 6 -9 0 " + -low + " 0")
                .key(a + .2, 'o', "chest -23 0 0 | hip+ 0 -5.8 1")
                .key(a + .62, 's', "chest -22 0 0 | hip -10 0 0 | hip+ 0 -5.6 1 | head 16 0 0 | handR@ .5 6.6 -9 0 " + (2 - low) + " 0 | jaw -10 0 0")
                .key(a + .85, 'o', "chest -4 0 0 | hip -2 0 0 | hip+ 0 -2 .6 | head 4 0 0 | handR@ 2 9 -8 0 -30 0 | footR@ 0 0 3 0 0 | footL@ 0 0 -3");
    }

    /** Weapon planted, head back. */
    protected void roar(double k) {
        act(new Act("roar", 9, 9, 1.8, 0, 0)).holds(.2, .4).big(k)
                .key(.36, "chest -12 0 0 | hip+ 0 -2.6 1 | head -8 0 0 | handR@ 4 8 -8 0 70 0 | jaw -4 0 0")
                .key(.62, 'o', "chest 16 0 0 | hip 4 0 0 | hip+ 0 .4 -.6 | head 16 0 0 | handR@ 10 10 0 -40 70 0 | handL@ -11 9 1 0 50 0 | #grip -1 | jaw -40 0 0")
                .key(.85, "chest 18 0 3 | head 18 8 -5 | jaw -42 0 0")
                .key(1.1, "chest 18 0 -3 | head 18 -8 5 | jaw -40 0 0")
                .key(1.35, "chest 14 0 0 | head 14 0 0 | handR@ 10 9 0 -40 64 0 | handL@ -11 8 0 0 40 0 | jaw -34 0 0");
    }

    /** A sword for two hands, the blade this long and this deep. */
    protected void greatsword(int blade, int deep, Coat steel, Coat brass, Coat grip) {
        Model.Bone s = model.get("handR").bone("blade", 0, 0, 0);
        s.box(-.5, -.5, -2, 1, 1, 10, grip.band(2, 1, brass).band(6, 1, brass)).box(-1.5, -1.5, 8, 3, 3, 2, brass).box(-1, -5, -4, 2, 10, 2, brass).box(-1.5, -1.5, -4.5, 3, 3, 3, brass.shade(1));
        s.box(-1, -6, -5, 2, 2, 2, brass.shade(1)).box(-1, 4, -5, 2, 2, 2, brass.shade(1));
        String[] rows = new String[deep];
        for (int r = 0; r < deep; r++) {
            int in = Math.abs(2 * r - deep + 1) / 2;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < blade; i++) b.append(i < in ? ' ' : r == 0 || r == deep - 1 || i == in ? 'e' : r == deep / 2 && i > 4 && i < blade - 2 ? '1' : '4');
            rows[r] = b.toString();
        }
        s.cut(-.5, -deep / 2.0, -4 - blade, 1, steel.ink("e", steel.tones[5]), rows);
        s.box(-1, -1, -9, 2, 2, 5, steel);
        model.mark("tip", s, 0, 0, -3 - blade).mark("root", s, 0, 0, -6);
    }

    /** While we are in it, it comes undone at the neck: the helm goes up on the light that was all there ever was inside, and claps shut on the blow. */
    protected final void opened(Pose p, Motion m, double k) {
        float t = ending(m);
        if (t < 0) return;
        float up = Ease.over(t, .5f, 1.25f) * (1 - Ease.over(t, 1.36f, 1.46f)) + .35f * Ease.over(t, 1.46f, 1.6f) * (1 - Ease.over(t, 2.3f, 2.7f));
        move(p, head, wave(t * 5) * .4 * up * k, 7 * up * k, 1.5 * up * k);
        turn(p, head, 10 * up, wave(t * 1.3) * 26 * up, wave(t * 1.9) * 9 * up);
    }
}
