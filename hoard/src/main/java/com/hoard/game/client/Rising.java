package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.List;

/** What a dragon makes come up out of the ground, or down out of a tree. The ground says so first: that is the time to be somewhere else. */
final class Rising {
    private static final class One {
        String kind;
        double x, y, z;
        float wait, wide, age, turn;
        boolean struck;
        Stage.Actor actor;
        double told;
    }

    private static final List<One> ALL = new ArrayList<One>();
    private static Model thorn, bough;

    private Rising() {
    }

    static void clear() {
        ALL.clear();
    }

    static void come(String kind, double x, double y, double z, float wait, float wide) {
        One o = new One();
        o.kind = kind;
        o.x = x;
        o.y = y;
        o.z = z;
        o.wait = wait;
        o.wide = wide;
        o.turn = Dust.R.nextInt(360);
        if (kind.equals("thorn")) o.actor = new Stage.Actor(new Pose(thorns()).settle());
        else if (kind.equals("bough")) {
            o.actor = new Stage.Actor(new Pose(bough()).settle());
            Noises.at("tree.creak", x, y + 6, z, 1, .95f + Dust.R.nextFloat() * .1f);
        }
        if (o.actor != null) o.actor.scale = kind.equals("thorn") ? wide / 1.35f * (.92f + Dust.R.nextFloat() * .16f) : 1;
        ALL.add(o);
        if (kind.equals("thorn")) Noises.at("thorn.stir", x, y, z, .8f, .95f + Dust.R.nextFloat() * .1f);
        else if (kind.equals("mound")) Noises.at("thorn.stir", x, y, z, 1.2f, .6f);
        else if (kind.equals("vent")) Noises.at("burning", x, y, z, 1.2f, .7f);
        else if (kind.equals("spout")) Noises.at("splash", x, y, z, 1, .5f);
        // It is under our own feet, where nobody looks: the knees know first.
        net.minecraft.entity.player.EntityPlayer p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (p != null && Math.hypot(x - p.posX, z - p.posZ) < wide + .5) Feel.rattle(.18f);
    }

    // ---- what they look like

    private static int shade(int[] of, int i) {
        return 0xFF000000 | of[Math.max(0, Math.min(of.length - 1, i))];
    }

    /** One thorn, made of shorter and shorter pieces, each a little further over than the last. */
    private static void spike(Model.Bone in, String name, double x, double z, double lean, double turn, int thick, int tall) {
        final int[] c = {0x2A1A1C, 0x4B2A2A, 0x7A4438, 0xB57A54, 0xE6BE8C};
        Model.Bone b = in.bone(name, x, -2, z);
        double y = 0, ox = 0, oz = 0;
        final int steps = thick;
        for (int i = 0; i < steps; i++) {
            final int w = thick - i, h = Math.max(2, tall / steps + (i == steps - 1 ? 2 : 0)), at = i;
            Paint p = (f, px, py, pz, u, v, pw, ph) -> {
                int light = f == Paint.UP ? 1 : f == Paint.WEST || f == Paint.NORTH ? 0 : -1;
                return shade(c, 1 + at * 3 / Math.max(1, steps - 1) + light + (Math.floorMod(px * 5 + py * 3 + pz * 7, 6) == 0 ? -1 : 0));
            };
            b.box(ox - w / 2.0, y, oz - w / 2.0, w, h, w, p);
            y += h;
            ox += Math.sin(turn) * lean * (.4 + i * .5);
            oz += Math.cos(turn) * lean * (.4 + i * .5);
        }
    }

    private static Model thorns() {
        if (thorn != null) return thorn;
        Model m = new Model("thorns", 8);
        Model.Bone r = m.root("all", 0, 0, 0);
        spike(r, "a", 0, 0, .5, 1, 6, 24);
        spike(r, "b", -6, 2, 1.0, -1.4, 4, 15);
        spike(r, "c", 5, 4, 1.1, .8, 4, 17);
        spike(r, "d", 2, -7, 1.0, 3.0, 4, 13);
        spike(r, "e", -4, -5, 1.2, -2.4, 3, 10);
        spike(r, "f", 7, -3, 1.2, 1.9, 3, 9);
        return thorn = m.done();
    }

    private static Model bough() {
        if (bough != null) return bough;
        final int[] bark = {0x33271F, 0x4C3A2B, 0x67503A, 0x846B4C}, leaf = {0x8A3A18, 0xA84C20, 0xC8662A, 0xE08A38};
        Paint wood = (f, x, y, z, u, v, w, h) -> shade(bark, (f == Paint.UP ? 2 : 1) + (Math.floorMod(z / 2 + x * 3 + y, 4) == 0 ? -1 : 0) + (Math.floorMod(x * 7 + z, 9) == 0 ? 1 : 0));
        Paint green = (f, x, y, z, u, v, w, h) -> Math.floorMod(x * 7 + y * 5 + z * 3 + x * z, 4) == 0 ? 0 : shade(leaf, (f == Paint.UP ? 2 : 1) + (Math.floorMod(x * 3 + y * 5 + z, 5) == 0 ? 1 : 0));
        Model m = new Model("bough", 8);
        Model.Bone r = m.root("all", 0, 0, 0);
        r.box(-3, 0, -18, 6, 6, 34, wood).box(-2, 2, 10, 4, 4, 16, wood);
        Model.Bone a = r.bone("a", 2, 3, -4), b = r.bone("b", -2, 3, 4);
        a.box(0, -2, -2, 14, 4, 4, wood).box(10, -5, -7, 10, 9, 12, green);
        b.box(-12, -2, -2, 12, 4, 4, wood).box(-18, -5, -6, 10, 9, 13, green);
        r.box(-8, -1, 18, 16, 11, 13, green).box(-7, 3, -6, 13, 8, 12, green);
        return bough = m.done();
    }

    // ---- every frame

    static void set(Stage s, float dt) {
        for (int i = ALL.size() - 1; i >= 0; i--) if (!one(s, ALL.get(i), dt)) ALL.remove(i);
    }

    private static boolean one(Stage s, One o, float dt) {
        o.age += dt;
        float left = o.wait - o.age, k = Math.min(1, o.age / o.wait);
        boolean green = o.kind.equals("thorn"), falls = o.kind.equals("bough");
        if (left > 0) {
            // The mark on the ground: its size is exactly where not to be, and it fills as the time runs out.
            boolean spout = o.kind.equals("spout"), hot = o.kind.equals("vent");
            float r = green ? .75f : falls ? .9f : spout ? .45f : 1, g = green ? 1 : falls ? .3f : spout ? .9f : .45f, b = green ? .25f : falls ? .1f : spout ? 1 : .12f;
            double top = spout ? o.y + 1.02 : o.y + .06;
            // The dark first, or it would lie on top of the ring that says where it ends.
            s.warnings.add(new Stage.Mark("glow", o.x, top - .01, o.z, o.wide * 2.6f * (.3f + .7f * k), 0, falls ? .05f : hot ? 1 : spout ? .3f : .1f, falls ? .03f : hot ? .35f : spout ? .8f : .06f, spout ? 1 : hot ? .06f : .03f, falls ? .75f * k : spout || hot ? .8f * k : .5f, spout || hot ? 1.2f * k : 0));
            s.warnings.add(new Stage.Mark("ring", o.x, top, o.z, o.wide * 2.25f, o.turn, r, g, b, .35f + .55f * k, falls ? .7f : .9f));
            if (spout || hot) {
                s.lamps.add(new Stage.Lamp(o.x, o.y + .8, o.z, (hot ? 1.5f : .3f) * k, (hot ? .6f : 1) * k, (hot ? .15f : 1.3f) * k, o.wide + 4));
                o.told += dt * (14 + 60 * k);
                while (o.told > 1) {
                    o.told--;
                    double a = Dust.R.nextDouble() * 6.283, d = Math.sqrt(Dust.R.nextDouble()) * o.wide * .9, x = o.x + Math.cos(a) * d, z = o.z + Math.sin(a) * d;
                    if (hot) Dust.mote("ember", x, o.y + .1, z, Dust.off(.4), 1.5 + 2 * k, Dust.off(.4), .13, 0, 0xFFB050, 1, 2, -1, .3, .6);
                    else Dust.mote("bubble", x, o.y + 1.05, z, Dust.off(.4), .5 + k, Dust.off(.4), .16, .1, 0xBFF4FF, .9, .6, 0, .3, .45);
                }
                return true;
            }
            o.told += dt * (10 + 40 * k);
            while (o.told > 1) {
                o.told--;
                double a = Dust.R.nextDouble() * 6.283, d = Math.sqrt(Dust.R.nextDouble()) * o.wide, x = o.x + Math.cos(a) * d, z = o.z + Math.sin(a) * d;
                if (falls) Dust.mote("leaf", x, o.y + 5 + Dust.R.nextDouble() * 6, z, Dust.off(.6), -2.5, Dust.off(.6), .3, 0, Dust.R.nextBoolean() ? 0xD88838 : 0xB8521F, 1, 0, 3, .1, 1.3);
                else if (green && Dust.R.nextInt(3) == 0) Dust.mote("leaf", x, o.y + .1, z, Dust.off(.5), 1.5 + k, Dust.off(.5), .16, 0, 0x9BD94E, .9, .9, 2, .3, .5);
                else Dust.chip(x, o.y + .05, z, Dust.off(1), 1 + 2.4 * k * Dust.R.nextDouble(), Dust.off(1), .05 + Dust.R.nextDouble() * .07, Dust.ground(x, o.y, z), 0, .5);
            }
            if (falls && left < .55f) {
                // Down it comes, faster and faster.
                double u = left / .55;
                o.actor.at(o.x, o.y + 15 * u * (.35 + .65 * u), o.z, o.turn);
                o.actor.pitch = (float) u * 40;
                o.actor.roll = (float) u * -30;
                s.actors.add(o.actor);
            }
            return true;
        }
        float t = -left;
        if (!o.struck) {
            o.struck = true;
            double near = Math.sqrt((o.x - s.x) * (o.x - s.x) + (o.z - s.z) * (o.z - s.z));
            if (near < 14) Feel.rattle((float) ((falls ? .5 : .28) * (1 - near / 14)));
            if (green) {
                Noises.at("thorn.rise", o.x, o.y, o.z, 1, .94f + Dust.R.nextFloat() * .12f);
                Flying.burst(o.x, o.y, o.z, 14, 3, 6, .07, .12, Dust.ground(o.x, o.y, o.z), 0x7A4438);
            } else if (falls) {
                Noises.at("tree.fall", o.x, o.y, o.z, 1.3f, .95f + Dust.R.nextFloat() * .1f);
                Dust.puff(o.x, o.y, o.z, 2.2, Dust.ground(o.x, o.y, o.z));
                for (int i = 0; i < 26; i++) Dust.mote("leaf", o.x + Dust.off(1.5), o.y + .4, o.z + Dust.off(1.5), Dust.off(5), 2 + Dust.R.nextDouble() * 4, Dust.off(5), .3, 0, i % 2 == 0 ? 0xD88838 : 0xB8521F, 1, 0, 5, .75, 1.6);
                Flying.burst(o.x, o.y, o.z, 18, 4, 4, .07, .14, 0x67503A, 0xA84C20, 0x846B4C);
            }
            if (o.kind.equals("spout")) {
                Noises.at("splash", o.x, o.y + 1, o.z, 2, .6f);
                Feel.rattle((float) (.5 * Math.max(0, 1 - near / 20)));
                Flying.water(o.x, o.z, 1);
                for (int i = 0; i < 150; i++) {
                    double a = Dust.R.nextDouble() * 6.283, d = Math.sqrt(Dust.R.nextDouble()) * o.wide * .75, v = 7 + Dust.R.nextDouble() * 9 * (1 - d / o.wide);
                    Dust.mote("drop", o.x + Math.cos(a) * d, o.y + 1, o.z + Math.sin(a) * d, Math.cos(a) * 2.6, v, Math.sin(a) * 2.6, .3 + Dust.R.nextDouble() * .3, 0, i % 3 == 0 ? 0xFFFFFF : 0x9FDCEB, .9, .25, 19, .1, 1.5);
                    if (i % 5 == 0) Dust.mote("smoke", o.x + Math.cos(a) * d, o.y + 1.3, o.z + Math.sin(a) * d, Math.cos(a) * 3, v * .4, Math.sin(a) * 3, .9, 1.6, 0xBFE4EE, .5, .1, 2, .6, 1.1);
                }
            } else if (o.kind.equals("vent")) {
                Noises.at("erupt", o.x, o.y + 1, o.z, 1.3f, .8f + Dust.R.nextFloat() * .1f);
                Feel.rattle((float) (.4 * Math.max(0, 1 - near / 16)));
                Flying.burst(o.x, o.y, o.z, 16, 4, 8, .07, .14, 0x3A2620, 0xFF8A2A, 0xFFC050);
                Dust.stain("scorch", o.x, o.y + .05, o.z, o.wide * 2.2, 0x140E0C, .85, 0, 9);
            } else if (o.kind.equals("mound")) {
                Noises.at("hit.stone.heavy", o.x, o.y, o.z, .9f, 1.2f);
                Flying.burst(o.x, o.y, o.z, 30, 3.4, 6, .07, .16, Dust.ground(o.x, o.y, o.z), 0x6A5040, 0x4A3830);
                Dust.puff(o.x, o.y, o.z, 1.4, Dust.ground(o.x, o.y, o.z));
                Dust.stain("crack", o.x, o.y + .05, o.z, 2.6, 0x241A18, .8, 0, 8);
            } else Dust.stain("crack", o.x, o.y + .05, o.z, o.wide * 2, 0x241A18, .8, 0, 6);
        }
        if (o.kind.equals("vent") && t < .55f) {
            // A pillar of it, for half a second.
            for (float n = dt * 420; n > Dust.R.nextFloat(); n--) {
                double a = Dust.R.nextDouble() * 6.283, d = Math.sqrt(Dust.R.nextDouble()) * o.wide * .7;
                Dust.mote("flame", o.x + Math.cos(a) * d, o.y + .2, o.z + Math.sin(a) * d, Math.cos(a), 8 + Dust.R.nextDouble() * 6, Math.sin(a), .7, -.5, Dust.R.nextInt(3) == 0 ? 0xFFE08A : 0xFF7A1E, 1, 2, 0, .5, .55);
            }
            s.lamps.add(new Stage.Lamp(o.x, o.y + 2, o.z, 3 * (1 - t), 1.3f * (1 - t), .3f, 14));
            return true;
        }
        float stays = falls ? 5 : .95f, goes = falls ? .8f : .3f;
        if (o.actor == null || t > stays + goes) return false;
        if (green) {
            // Out in a tenth of a second, a little too far, and back down the way they came.
            float up = t < .1f ? t / .1f : t < stays ? 1 + .1f * Math.max(0, 1 - (t - .1f) / .1f) : 1 - (t - stays) / goes;
            o.actor.at(o.x, o.y - 3.4 * o.actor.scale * (1 - up), o.z, o.turn);
        } else {
            o.actor.at(o.x, o.y, o.z, o.turn);
            o.actor.pitch = o.actor.roll = 0;
            o.actor.gone = Math.max(0, (t - stays) / goes);
        }
        s.actors.add(o.actor);
        return true;
    }
}
