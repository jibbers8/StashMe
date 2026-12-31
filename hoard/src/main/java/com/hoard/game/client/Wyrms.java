package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.Ways;

/** What a dragon's body does to the air and the ground around it: breath, dust, noise, and the shaking of everything we stand on. */
final class Wyrms {
    private Wyrms() {
    }

    private static final int[] PETALS = {0xF6C3CE, 0xFFE9E8, 0xE08FA6, 0xFFFFFF};

    /** One thing its body says it has just done, at that place in the world. True if that was all there is to say about it. */
    static boolean felt(Seen o, Stage s, Motion.Felt f, double[] at) {
        double dx = at[0] - s.x, dz = at[2] - s.z, d = Math.sqrt(dx * dx + dz * dz), near = Math.max(0, 1 - d / 38);
        double g = Ways.floor(o.foe.worldObj, at[0], at[1] + 1, at[2], 6);
        String voice = o.foe.kind.id;
        float p = .95f + Dust.R.nextFloat() * .1f;
        int soil = Dust.ground(at[0], g, at[2]);
        if (f.what.equals("step")) {
            Noises.at(voice + ".step", at[0], g, at[2], Math.min(1.5f, .6f + .4f * f.strength), p);
            Dust.puff(at[0], g, at[2], .5 + f.strength * .5, soil);
            Feel.rattle((float) (.1 * f.strength * near * near));
        } else if (f.what.equals("slam") || f.what.equals("land")) {
            Noises.at(voice + ".land", at[0], g, at[2], 1.6f, p);
            Dust.puff(at[0], g, at[2], 1 + f.strength * .7, soil);
            Flying.burst(at[0], g, at[2], (int) (8 * f.strength), 3 + f.strength, 3 + f.strength, .08, .16, soil, 0x4C3A2B);
            Dust.stain("crack", at[0], g + .05, at[2], 1.6 + f.strength * .7, 0x241A18, .85, 0, 9);
            Feel.rattle((float) (.2 * f.strength * near));
        } else if (f.what.equals("skid")) {
            for (int i = 0; i < 5; i++) Dust.puff(at[0] + Dust.off(1), g, at[2] + Dust.off(1), 1.6, soil);
            Flying.burst(at[0], g, at[2], 20, 6, 4, .07, .12, soil);
            Noises.at(voice + ".land", at[0], g, at[2], 1, 1.3f);
            Feel.rattle((float) (.3 * near));
        } else if (f.what.equals("snap")) {
            Noises.at("jaws", at[0], at[1], at[2], 1.4f, p);
            Feel.rattle((float) (.3 * near * near));
        } else if (f.what.equals("swipe") || f.what.equals("sweep") || f.what.equals("toss")) {
            Noises.at("swing.heavy", at[0], at[1], at[2], 1.8f, .55f);
            if (at[1] - g < 2) for (int i = 0; i < 4; i++) Dust.puff(at[0] + Dust.off(1.5), g, at[2] + Dust.off(1.5), 1.2, soil);
        } else if (f.what.equals("crunch") || f.what.equals("uproot") || f.what.equals("throw")) {
            Noises.at(f.what.equals("throw") ? "swing.heavy" : f.what.equals("crunch") ? "tree.creak" : "tree.fall", at[0], at[1], at[2], 1.5f, f.what.equals("throw") ? .6f : p);
            if (!f.what.equals("throw")) {
                Flying.burst(at[0], g, at[2], 26, 3, 6, .08, .2, soil, 0x4C3A2B, 0x67503A);
                Dust.puff(at[0], g, at[2], 2, soil);
            }
        } else if (f.what.equals("crack")) Noises.at("tree.fall", at[0], at[1], at[2], 1.5f, 1.15f);
        else if (f.what.equals("inhale") || f.what.equals("breath")) Noises.at(voice + "." + f.what, at[0], at[1], at[2], 3, p);
        else if (f.what.equals("roar")) {
            Noises.at(voice + ".roar", at[0], at[1], at[2], 4, p);
            Feel.rattle((float) (.55 * near));
            for (int i = 0; i < 40; i++) {
                double a = Dust.R.nextDouble() * 6.283, v = 6 + Dust.R.nextDouble() * 9, b = 1 + Dust.R.nextDouble() * 3;
                Dust.mote("leaf", o.x + Math.cos(a) * b, g + .3 + Dust.R.nextDouble() * 2, o.z + Math.sin(a) * b, Math.cos(a) * v, 1 + Dust.R.nextDouble() * 3, Math.sin(a) * v, .28, 0, i % 3 == 0 ? 0x9A5A24 : 0xC8662A, 1, 0, 2, .6, 1.8);
            }
        } else if (f.what.equals("spring")) {
            Noises.at("spring", at[0], at[1], at[2], 2, 1);
            for (int i = 0; i < 160; i++) {
                double a = Dust.R.nextDouble() * 6.283, v = 2 + Dust.R.nextDouble() * 9, y = Dust.R.nextDouble();
                Dust.mote("petal", o.x + Dust.off(3), o.y + .5 + y * 2, o.z + Dust.off(3), Math.cos(a) * v, 2 + Dust.R.nextDouble() * 7, Math.sin(a) * v, .24, 0, PETALS[i % 4], 1, .5, 1.1, .6, 5);
            }
        }
        return true;
    }

    static void dress(Seen o, Stage s, float dt) {
        if (o.foe.kind.id.equals("hawthorn")) hawthorn(o, s, dt);
    }

    private static void hawthorn(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        String act = m.act == null || m.dead >= 0 ? "" : m.act.name;
        float t = m.actTime;
        if (act.equals("breath") && t > .55f && t < 2.75f) {
            double[] j = o.bone("mouth");
            if (j == null) return;
            if (t < 1.05f) {
                // In first: everything loose goes towards her.
                for (float n = dt * 70; n > Dust.R.nextFloat(); n--) {
                    double a = Dust.R.nextDouble() * 6.283, d = 2 + Dust.R.nextDouble() * 3, x = j[0] + j[3] * 2 + Math.cos(a) * d, y = j[1] + Dust.off(2), z = j[2] + j[5] * 2 + Math.sin(a) * d;
                    Dust.mote("petal", x, y, z, (j[0] - x) * 2.4, (j[1] - y) * 2.4, (j[2] - z) * 2.4, .2, -.2, 0xD4F589, 1, 1.1, 0, 0, .42);
                }
                return;
            }
            for (float n = dt * 260; n > Dust.R.nextFloat(); n--) {
                double v = 9 + Dust.R.nextDouble() * 7, w = 2.6, fx = j[3] * v, fy = Math.min(-.5, j[4] * v) + 1.2, fz = j[5] * v;
                int c = Dust.R.nextInt(10);
                if (c < 5) Dust.mote("smoke", j[0], j[1], j[2], fx + Dust.off(w), fy + Dust.off(1), fz + Dust.off(w), .45, 1.9, c < 2 ? 0xC6D868 : c < 4 ? 0x9AB53F : 0xE8D870, .5, .35, .4, .55, .95);
                else if (c < 8) Dust.mote("leaf", j[0], j[1], j[2], fx * 1.1 + Dust.off(w), fy + Dust.off(1.4), fz * 1.1 + Dust.off(w), .24, 0, c == 5 ? 0xD4F589 : 0x6CB534, 1, .6, 1.5, .5, 1.1);
                else Dust.mote("ember", j[0], j[1], j[2], fx * 1.2 + Dust.off(w), fy + Dust.off(1.2), fz * 1.2 + Dust.off(w), .16, 0, 0xF0FF9A, 1, 2, 0, .5, .9);
            }
            s.lamps.add(new Stage.Lamp(j[0] + j[3] * 3, j[1], j[2] + j[5] * 3, .7f, .9f, .25f, 9));
        } else if (act.equals("uproot") && t > .56f && t < 1.63f) {
            // What she has between her teeth, a second before it is on its way to us.
            double[] j = o.bone("mouth");
            if (j == null) return;
            if (o.held == null) o.held = Flying.actor("tree");
            float up = t < .9f ? .12f : Math.min(1, .12f + (t - .9f) / .24f);
            o.held.at(j[0], j[1] - 2.2 * (1 - up), j[2], (float) Math.toDegrees(Math.atan2(-j[3], j[5])));
            s.actors.add(o.held);
            if (up < 1) Dust.chip(j[0] + Dust.off(1), j[1] - 1, j[2] + Dust.off(1), Dust.off(2), 1, Dust.off(2), .15, 0x4C3A2B, 0, 1);
        } else if (act.equals("roots") && t > .78f && t < 2.8f && Dust.R.nextFloat() < dt * 30) {
            double a = Dust.R.nextDouble() * 6.283;
            Dust.mote("leaf", o.x + Math.cos(a) * 3, o.y + .2, o.z + Math.sin(a) * 3, Dust.off(1), 2, Dust.off(1), .2, 0, 0x9BD94E, 1, 1.2, 1, .3, .8);
        }
        // Blossom comes off her as she goes, and there is always more.
        if (m.dead < 0 && Dust.R.nextFloat() < dt * (2 + (float) Math.abs(m.forward) * 1.3f)) {
            double[] b = o.bone(Dust.R.nextBoolean() ? "body" : "waist");
            if (b != null) Dust.mote("petal", b[0] + Dust.off(1.3), b[1] + 1.2, b[2] + Dust.off(1.3), Dust.off(.8), .4, Dust.off(.8), .17, 0, PETALS[Dust.R.nextInt(4)], 1, .15, .8, .2, 3);
        }
        if (now(o) && m.dead > 6.8f && m.dead < 8.8f) {
            float k = Math.min(1, (m.dead - 6.8f) / .6f) * Math.min(1, (8.8f - m.dead) / .8f);
            s.lamps.add(new Stage.Lamp(o.x, o.y + 2, o.z, 1.2f * k, 1.5f * k, .6f * k, 18));
        }
    }

    private static boolean now(Seen o) {
        return o.motion.dead >= 0;
    }
}
