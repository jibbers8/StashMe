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
        if (f.what.equals("beat")) {
            Noises.at(o.foe.kind.id + ".wing", at[0], at[1], at[2], 1 + .8f * f.strength, .95f + Dust.R.nextFloat() * .1f);
            return true;
        }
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
        } else if (f.what.equals("snap") || f.what.equals("clang")) {
            Noises.at(f.what.equals("clang") ? "hit.stone.heavy" : "jaws", at[0], at[1], at[2], 1.4f, p);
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
        } else if (f.what.equals("splash")) {
            Noises.at("splash", at[0], g + 1, at[2], 1.6f, .7f * p);
            Flying.water(at[0], at[2], Math.min(1, f.strength / 3));
            for (int i = 0; i < 26 * f.strength; i++) {
                double a = Dust.R.nextDouble() * 6.283, v = 1 + Dust.R.nextDouble() * (2 + f.strength);
                Dust.mote("drop", at[0] + Math.cos(a) * .6, g + 1, at[2] + Math.sin(a) * .6, Math.cos(a) * v, 2 + Dust.R.nextDouble() * 2.6 * f.strength, Math.sin(a) * v, .16 + Dust.R.nextDouble() * .2, 0, i % 3 == 0 ? 0xFFFFFF : 0x9FDCEB, .9, .2, 17, .1, 1.2);
            }
            Feel.rattle((float) (.1 * f.strength * near));
        } else if (f.what.equals("slide") || f.what.equals("rattle")) {
            Dust.puff(at[0], g, at[2], 1.8, soil);
            for (int i = 0; i < 14; i++) Dust.mote("spark", at[0] + Dust.off(1.5), g + .3, at[2] + Dust.off(1.5), Dust.off(6), 1 + Dust.R.nextDouble() * 4, Dust.off(6), .2, 0, 0xFFC060, 1, 2, 12, .2, .6);
            Noises.at("hit.stone", at[0], g, at[2], 1.2f, .6f);
            Feel.rattle((float) (.22 * near));
        } else if (f.what.equals("vent") || f.what.equals("erupt")) {
            Noises.at("erupt", at[0], at[1], at[2], 2.5f, .7f);
            Feel.rattle((float) (.16 * f.strength * near));
            Feel.flash(1, .6f, .2f, (float) (.3 * near), .3f);
            for (int i = 0; i < 40 * f.strength; i++) {
                double a = Dust.R.nextDouble() * 6.283, v = 3 + Dust.R.nextDouble() * 12, up = Dust.R.nextDouble();
                Dust.mote("flame", at[0], at[1], at[2], Math.cos(a) * v, up * 9, Math.sin(a) * v, .9, .6, i % 3 == 0 ? 0xFFE08A : 0xFF7A1E, 1, 1.9, 0, .85, .8);
            }
            s.lamps.add(new Stage.Lamp(at[0], at[1] + 1, at[2], 4, 1.8f, .4f, 24));
        } else if (f.what.equals("souls")) {
            Noises.at("spring", at[0], at[1], at[2], 2, .75f);
            for (int i = 0; i < 90; i++) Dust.mote("flame", o.x + Dust.off(5), at[1] + Dust.off(1.5), o.z + Dust.off(5), Dust.off(1), 1 + Dust.R.nextDouble() * 3, Dust.off(1), .4, 0, i % 3 == 0 ? 0xFFF2B8 : 0x8FE6FF, 1, 2, -.8, .2, 5);
        } else if (f.what.equals("crack")) Noises.at("tree.fall", at[0], at[1], at[2], 1.5f, 1.15f);
        else if (f.what.equals("inhale") || f.what.equals("breath") || f.what.equals("pant")) Noises.at(voice + "." + f.what, at[0], at[1], at[2], 3, p);
        else if (f.what.equals("breathe") || f.what.equals("bellows")) Noises.at(voice + ".inhale", at[0], at[1], at[2], 1.4f + f.strength * .5f, p);
        else if (f.what.equals("gust")) Noises.at(voice + ".wing", at[0], at[1], at[2], 3, .85f * p);
        else if (f.what.equals("rise")) {
            Noises.at("tree.creak", at[0], at[1], at[2], 2.5f, .7f * p);
            Feel.rattle((float) (.12 * near));
        } else if (f.what.equals("spit")) Noises.at("erupt", at[0], at[1], at[2], 1.6f, 1.5f * p);
        else if (f.what.equals("wail")) Noises.at("dirge.wail", at[0], at[1], at[2], 4, p);
        else if (f.what.equals("shed") || f.what.equals("light")) {
            // Its last cry has these in it already.
            if (o.motion.dead < 0) Noises.at("vesper.shed", at[0], at[1], at[2], 2, f.what.equals("light") ? .5f : p);
        } else if (f.what.equals("roar")) {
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
        String id = o.foe.kind.id;
        if (id.equals("hawthorn")) hawthorn(o, s, dt);
        else if (id.equals("dirge")) dirge(o, s, dt);
        else if (id.equals("kiln")) kiln(o, s, dt);
        else if (id.equals("vesper")) vesper(o, s, dt);
    }

    private static void dirge(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        float t = m.actTime;
        String act = m.act == null || m.dead >= 0 ? "" : m.act.name;
        double water = Ways.floor(o.foe.worldObj, o.x, 64.5, o.z, 6) + 1;
        if (o.y < water - 5) {
            // Under the water there is only the light in his ribs, and what it does to the top of it.
            float k = .8f + .2f * (float) Math.sin(m.time * 7);
            s.marks.add(new Stage.Mark("glow", o.x, water + .02, o.z, 7, 0, .35f, .85f, 1, .9f * k, 1.4f));
            s.lamps.add(new Stage.Lamp(o.x, water + .3, o.z, .5f * k, 1.4f * k, 1.8f * k, 9));
            o.sinceRing += dt;
            if (o.sinceRing > .22f) {
                o.sinceRing = 0;
                Flying.water(o.x, o.z, .7f);
                Dust.mote("bubble", o.x + Dust.off(.8), water, o.z + Dust.off(.8), 0, .6, 0, .3, .2, 0xBFF4FF, .9, .8, 0, 0, .6);
            }
            return;
        }
        float left = m.dead < 3 ? 1 : Math.max(0, 1 - (m.dead - 3) / 2);
        lamp(o, s, "core", 0, .5f, .9f, 1.2f, 12, left);
        if ((m.lost & 1) == 0) lamp(o, s, "candles", 0, 1.2f, .8f, .35f, 7, left * (.92f + .08f * (float) Math.sin(m.time * 9)));
        if (act.equals("breath") && t > 1.12f && t < 3.6f) {
            double[] j = o.bone("mouth");
            if (j == null) return;
            for (float n = dt * 260; n > Dust.R.nextFloat(); n--) {
                double v = 11 + Dust.R.nextDouble() * 8, w = 2.4, fx = j[3] * v, fy = Math.min(-.5, j[4] * v) + .6, fz = j[5] * v;
                int k = Dust.R.nextInt(10);
                if (k < 6) Dust.mote("smoke", j[0], j[1], j[2], fx + Dust.off(w), fy + Dust.off(1), fz + Dust.off(w), .5, 2.2, k < 3 ? 0xBFE8F4 : 0x6FA8BC, .5, .5, .5, .5, 1);
                else if (k < 9) Dust.mote("flake", j[0], j[1], j[2], fx * 1.1 + Dust.off(w), fy + Dust.off(1.2), fz * 1.1 + Dust.off(w), .2, 0, 0xE6FCFF, 1, 1.2, 1, .5, 1.1);
                else Dust.mote("rune_" + (1 + Dust.R.nextInt(3)), j[0], j[1], j[2], fx + Dust.off(w), fy + Dust.off(1), fz + Dust.off(w), .4, 0, 0x8FE6FF, .9, 1.4, 0, .5, 1);
            }
            s.lamps.add(new Stage.Lamp(j[0] + j[3] * 4, j[1], j[2] + j[5] * 4, .4f, 1.1f, 1.5f, 10));
        }
    }

    private static void vesper(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        float t = m.actTime, up = m.dead < 0 ? 1 : m.dead < 6.5f ? 1 + m.dead * .4f : Math.max(0, 3.6f - (m.dead - 6.5f) * 6);
        String act = m.act == null || m.dead >= 0 ? "" : m.act.name;
        boolean breathes = act.equals("breath") && t > 1.45f && t < 4.4f;
        lamp(o, s, "head", 0, 1.4f, 1, .45f, 16, up * (breathes ? 2 : 1));
        if (m.dead >= 0 && m.dead < 6.6f) for (float n = dt * 90; n > Dust.R.nextFloat(); n--) {
            // She goes to light from the end of her tail forwards.
            int i = Math.max(1, (int) Math.round(22 * (1 - Math.max(0, m.dead - 1.6) / 5)) - Dust.R.nextInt(2));
            double[] b = o.bone("link" + i);
            if (b != null) Dust.mote(Dust.R.nextBoolean() ? "star" : "ember", b[0] + Dust.off(1.8), b[1] + Dust.off(1.8), b[2] + Dust.off(1.8), Dust.off(2), 1 + Dust.R.nextDouble() * 3, Dust.off(2), .4, 0, Dust.R.nextBoolean() ? 0xFFF3C0 : 0xFFC648, 1, 2.4, -.6, .2, 3);
        }
        if (!breathes) return;
        double[] j = o.bone("mouth");
        if (j == null) return;
        // The last of the daylight, all at once and in one direction.
        for (int i = 0; i < 30; i++) {
            double d = i * 2 + (s.time * 40 % 2), w = .7 + d * .035;
            s.motes.add(new Stage.Mote("glow", j[0] + j[3] * d, j[1] + j[4] * d, j[2] + j[5] * d, (float) (w * 3.4), 0, 1, .7f, .25f, .55f, 1.8f));
            s.motes.add(new Stage.Mote("star", j[0] + j[3] * d + Dust.off(w * .3), j[1] + j[4] * d + Dust.off(w * .3), j[2] + j[5] * d + Dust.off(w * .3), (float) w * 1.5f, i * 37 + s.time * 300, 1, .95f, .75f, 1, 2.6f));
        }
        for (float n = dt * 200; n > Dust.R.nextFloat(); n--) {
            double d = Dust.R.nextDouble() * 55;
            Dust.mote("ember", j[0] + j[3] * d + Dust.off(1), j[1] + j[4] * d + Dust.off(1), j[2] + j[5] * d + Dust.off(1), j[3] * 12 + Dust.off(4), j[4] * 12 + Dust.off(4), j[5] * 12 + Dust.off(4), .25, 0, 0xFFD873, 1, 2.2, -1, .5, .8);
        }
        s.lamps.add(new Stage.Lamp(j[0] + j[3] * 12, j[1] + j[4] * 12, j[2] + j[5] * 12, 3, 2.1f, .8f, 26));
    }

    /** A light at one of its bones, or so many blocks ahead of it. */
    private static void lamp(Seen o, Stage s, String bone, double ahead, float r, float g, float b, float reach, float much) {
        double[] at = o.bone(bone);
        if (at == null || much <= 0) return;
        double y = Math.toRadians(o.yaw);
        s.lamps.add(new Stage.Lamp(at[0] - Math.sin(y) * ahead, at[1], at[2] + Math.cos(y) * ahead, r * much, g * much, b * much, reach));
    }

    private static void kiln(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        float t = m.actTime, heat = m.extra;
        String act = m.act == null || m.dead >= 0 ? "" : m.act.name;
        if (m.dead < 0) o.bound().draw(o, s, dt);
        else o.bound().drops(o, s, dt);
        double[] b = o.bone("body"), j = o.bone("mouth");
        if (b != null && m.dead < 6.2f + 1.5f) {
            // There is no other light in there to see him by.
            float hard = act.equals("breath") || act.equals("vent") || act.equals("roll") ? 1.6f : 1, k = (.5f + heat) * hard * (.94f + .06f * (float) Math.sin(m.time * 11)) * (m.dead < 6.2f ? 1 : Math.max(0, 1 - (m.dead - 6.2f) / 1.5f));
            lamp(o, s, "core", 0, 2.2f, 1, .33f, 18, k);
            // What the floor before him throws back, so that he is not only an outline from where one stands.
            lamp(o, s, "core", 6, 3.4f, 1.6f, .5f, 15, k);
            double y = Math.toRadians(o.yaw), gx = b[0] - Math.sin(y) * 4.5, gz = b[2] + Math.cos(y) * 4.5;
            if (m.dead < 0) s.marks.add(new Stage.Mark("glow", gx, Ways.floor(o.foe.worldObj, gx, b[1] + 1, gz, 6) + .03, gz, 9, 0, 1, .45f, .12f, .45f * k, 1.6f));
            for (float n = dt * heat * 26; n > Dust.R.nextFloat(); n--) Dust.mote(Dust.R.nextInt(3) == 0 ? "smoke" : "ember", b[0] + Dust.off(2), b[1] + 1.4, b[2] + Dust.off(2), Dust.off(.6), 1.5 + Dust.R.nextDouble() * 2, Dust.off(.6), .2, .5, 0xFF9A40, .8, 1.6, -1, .3, 1);
        }
        if (act.equals("breath") && t > 1.38f && t < 3.85f && j != null) {
            for (float n = dt * 330; n > Dust.R.nextFloat(); n--) {
                double v = 11 + Dust.R.nextDouble() * 8, w = 2.2, fx = j[3] * v, fy = Math.min(-.5, j[4] * v) + .8, fz = j[5] * v;
                int k = Dust.R.nextInt(10);
                if (k < 8) Dust.mote("flame", j[0], j[1], j[2], fx + Dust.off(w), fy + Dust.off(1), fz + Dust.off(w), .45, 1.5, k < 2 ? 0xFFF0A8 : k < 5 ? 0xFFA030 : 0xFF6A18, 1, 1.9, -1.5, .5, .75);
                else Dust.mote("smoke", j[0], j[1], j[2], fx * .8 + Dust.off(w), fy + 1, fz * .8 + Dust.off(w), .5, 2, 0x3A302E, .6, 0, -2, .5, 1.3);
            }
            s.lamps.add(new Stage.Lamp(j[0] + j[3] * 4, j[1] + .5, j[2] + j[5] * 4, 2.6f, 1.1f, .3f, 13));
        }
        // The metal in the floor runs brighter the hotter he is.
        if (o.channels == null) {
            o.channels = new java.util.ArrayList<com.hoard.engine.land.Places.Place>();
            for (int i = 1; i <= 28; i++) {
                com.hoard.engine.land.Places.Place p = com.hoard.game.Hoard.places().one("channel " + i);
                if (p != null) o.channels.add(p);
            }
        }
        float warm = m.dead >= 0 ? Math.max(0, 1 - m.dead / 8) : m.alert * (.15f + .85f * heat);
        if (warm > .05f) for (int i = 0; i < o.channels.size(); i++) {
            com.hoard.engine.land.Places.Place p = o.channels.get(i);
            float k = warm * (.85f + .15f * (float) Math.sin(m.time * 2.3 + i * 1.7));
            if (i % 3 == 0) s.lamps.add(new Stage.Lamp(p.x, p.y + .6, p.z, 1.5f * k, .55f * k, .12f * k, 7));
            if (Dust.R.nextFloat() < dt * 1.4f * warm) Dust.mote("ember", p.x + Dust.off(1), p.y + .5, p.z + Dust.off(1), Dust.off(.3), 1.2, Dust.off(.3), .12, 0, 0xFFA848, 1, 2, -.6, .2, 1.6);
        }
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
        // What she keeps gives a little light, and so do the small lost pieces of it that drift about her hollow.
        lamp(o, s, "bloom3", 0, 1.1f, .72f, .62f, 13, m.dead < 0 ? .9f + .1f * (float) Math.sin(m.time * 1.3) : Math.max(0, 1 - m.dead / 7));
        com.hoard.engine.land.Places.Place home = com.hoard.game.Hoard.places().one("lair hawthorn");
        if (home != null) for (int i = 0; i < 5 && m.dead < 7; i++) {
            double a = i * 1.2566 + s.time * .045, r = 9 + 5 * Math.sin(i * 2.1 + s.time * .11), wx = home.x + Math.cos(a) * r, wz = home.z + Math.sin(a) * r, wy = home.y + 3.2 + Math.sin(s.time * .5 + i) * .7;
            float k = .8f + .2f * (float) Math.sin(s.time * 2 + i * 1.9);
            s.lamps.add(new Stage.Lamp(wx, wy, wz, .85f * k, 1.05f * k, .5f * k, 13));
            s.motes.add(new Stage.Mote("glow", wx, wy, wz, .9f * k, 0, .8f, 1, .45f, .8f, 1.5f));
            s.motes.add(new Stage.Mote("star", wx, wy, wz, .34f * k, s.time * 20, 1, 1, .8f, 1, 2.4f));
            if (Dust.R.nextFloat() < dt * 5) Dust.mote("petal", wx, wy, wz, Dust.off(.5), -.2, Dust.off(.5), .12, 0, Dust.R.nextBoolean() ? 0xF6C3CE : 0xD9F29A, 1, .8, .15, .5, 3);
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
