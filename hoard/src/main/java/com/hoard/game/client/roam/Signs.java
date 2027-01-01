package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** What there is to see from the road of the two places nobody mentions. Nobody mentions it either. */
final class Signs {
    private Signs() {
    }

    /** There is a light on behind the water, and now and then somebody seems to walk in front of it. Nobody has, for years. */
    static final class Fall extends Aside {
        private double next;

        Fall() {
            super("fall");
            mark = "secret.fall";
            finds = 6;
        }

        @Override
        void set() {
            next = 0;
        }

        @Override
        void play(float dt, EntityPlayerSP p) {
            if ((next -= dt) > 0) return;
            next = .16;
            double round = t % 13, by = round > 9 && round < 10.4 ? .25 : 1, lit = (.8 + .2 * Math.sin(t * 2.3) * Math.sin(t * 1.1)) * by;
            // In front of the sheet, or the water would hide it from us.
            Passing.mote("glow", 451 + Passing.off(.5), 69.2 + Passing.off(.3), 636.3, 0, -.9, 0, 3.4, .5, 0xFFB45A, .34 * lit, 1, 0, .1, .7);
            if (Math.random() < .5) Passing.mote("glow", 452 + Passing.off(2.4), 69 + Math.random() * 5, 636.3, 0, -2.4, 0, .5, 0, 0xFFD89A, .7 * lit, 1, 0, 0, .5);
            Passing.lamp(451, 69, 637.5, 0xFFA850, 1.1 * lit, 11, .3);
        }
    }

    /** The hill breathes, and the birds have noticed. Once she is let to nobody they come down. */
    static final class Ribs extends Aside {
        private static final int MANY = 5;
        private final double[] low = new double[MANY];
        private double breath, caw;
        private boolean calm;

        Ribs() {
            super("ribs");
            mark = "secret.ribs";
            finds = 8;
        }

        @Override
        void set() {
            calm = Passing.flag("cleared.secret.1");
            breath = caw = 0;
            for (int i = 0; i < MANY; i++) {
                Body b = new Body("crow", 732.5, 128, 415.5, i * 70);
                cast.add(b);
                low[i] = calm ? 1 : 0;
            }
        }

        /** The spine that one of them would like to sit on. */
        private static double spine(int i) {
            return 732.5 + (i - 2) * 3;
        }

        @Override
        void play(float dt, EntityPlayerSP p) {
            // Nobody sits down with us standing there, either.
            calm = Passing.flag("cleared.secret.1");
            boolean sits = calm && Math.hypot(p.posX - 732.5, p.posZ - 415.5) > 9;
            for (int i = 0; i < cast.size(); i++) {
                Body b = cast.get(i);
                double a = t * .5 + i * 1.256, wide = 8 + 2 * Math.sin(t * .21 + i);
                // One after the other they come down to have a look, and think better of it.
                double turn = (t * .22 + i * .2) % 1, dip = turn < .2 ? Math.sin(turn / .2 * Math.PI) * .9 : 0;
                low[i] = sits ? Math.min(1, low[i] + dt * .4) : Math.max(dip, low[i] - dt * .7);
                double k = low[i] * low[i] * (3 - 2 * low[i]), top = Math.abs(i - 2) == 2 ? 122 : 123;
                double x = 732.5 + Math.cos(a) * wide, z = 415.5 + Math.sin(a) * wide, y = 129 + 1.6 * Math.sin(t * .6 + i * 2);
                if (sits && low[i] >= 1) {
                    b.x = spine(i);
                    b.y = top;
                    b.z = 415.5;
                    b.flies = false;
                    b.held = true;
                    b.m.grounded = true;
                    b.speed = b.m.forward = b.m.up = 0;
                } else Note.drive(b, x + (spine(i) - x) * k, y + (top + (sits ? 0 : .7) - y) * k, z + (415.5 - z) * k, dt);
            }
            if (calm) return;
            if ((caw -= dt) < 0) {
                caw = 7 + Math.random() * 11;
                Passing.far("life.caw", 732.5, 127, 415.5, .8f, 90);
            }
            // Out through the hole in her side: somebody very large is asleep in there, next to a fire.
            if ((breath += dt) > 3.6) breath = 0;
            if (breath < 1.3 && Math.random() < dt * 7) Passing.mote("smoke", 735.5 + Passing.off(.3), 120.4, 413.5 + Passing.off(.3), .15 + Passing.off(.1), 1.9, Passing.off(.1), .9, .55, 0x8A8690, .42, 0, 0, .22, 7);
        }
    }
}
