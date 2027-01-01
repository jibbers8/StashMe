package com.hoard.rpg;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LinesTest {
    /** What is wanted before anybody is beaten, and what lies behind each. By name in docs/WORLD.md. */
    @Test
    public void whatIsInAndWhatIsOut() {
        double[][] early = {{700, 470}, {500, 500}, {590, 545}, {620, 430}, {760, 560}, {900, 440}, {905, 640}, {800, 430}, {880, 520}, {781, 683}, {850, 380}, {530, 302}, {554, 310}, {500, 621}, {806, 905}, {759, 806}, {343, 370}};
        for (double[] p : early) for (Locks l : Locks.values()) assertFalse(l + " " + p[0] + " " + p[1], l.in(p[0], p[1]));
        for (double[] p : new double[][]{{516, 905}, {480, 792}, {415, 757}, {380, 820}, {640, 790}, {700, 900}, {460, 850}}) assertTrue(p[0] + " " + p[1], Locks.BRAMBLES.in(p[0], p[1]));
        for (double[] p : new double[][]{{565, 126}, {522, 190}, {440, 247}, {420, 300}}) assertTrue(p[0] + " " + p[1], Locks.IRON.in(p[0], p[1]));
        for (double[] p : new double[][]{{112, 520}, {52, 560}, {150, 502}, {190, 430}}) assertTrue(p[0] + " " + p[1], Locks.LIGHT.in(p[0], p[1]));
    }

    /** Whichever way somebody comes at it, on foot or faster, they end up outside and not far from where they were. */
    @Test
    public void nobodyGetsIn() {
        Random r = new Random(5);
        for (Locks l : Locks.values()) for (int n = 0; n < 400; n++) {
            double x = r.nextDouble() * 1024, z = r.nextDouble() * 1024;
            if (l.in(x, z)) continue;
            double[] to = l.line(x, z);
            double d = Math.hypot(to[0] - x, to[1] - z), a = Math.atan2(to[1] - z, to[0] - x) + r.nextDouble() - .5, step = .1 + r.nextDouble() * 1.5;
            x = to[0] - Math.cos(a) * Math.min(d, 8);
            z = to[1] - Math.sin(a) * Math.min(d, 8);
            if (l.in(x, z)) continue;
            for (int i = 0; i < 60; i++) {
                double[] h = l.hold(x + Math.cos(a) * step, z + Math.sin(a) * step);
                assertFalse(l + " let somebody in at " + h[0] + " " + h[1], l.in(h[0], h[1]));
                assertTrue(l + " threw somebody at " + x + " " + z, i == 0 || Math.hypot(h[0] - x, h[1] - z) < step + Locks.NEAR * 2);
                x = h[0];
                z = h[1];
            }
        }
    }
}
