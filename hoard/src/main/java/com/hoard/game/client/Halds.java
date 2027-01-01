package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Flail;

/** What Lord Hald's hammer does to the air and the floor: what comes off it when it is hot, what it ploughs up, and what one hears of a chain. */
final class Halds {
    private Halds() {
    }

    private static final int[] HOT = {0xFFF0A8, 0xFFB040, 0xFF7A20};

    /** Whether his act has gone past that moment in this frame. */
    private static boolean at(float t, float dt, double when) {
        return t >= when && t - dt < when;
    }

    static void dress(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        if (m.dead >= 0 || dt <= 0) return;
        if (m.act != null && m.act.name.equals("yield") || m.mood == Motion.YIELD && !dragged(m)) {
            if (lies == null || lies.pose.model != o.pose.model) ((com.hoard.engine.cast.Hald) o.role).left((lies = new Stage.Actor(new com.hoard.engine.model.Pose(o.pose.model))).pose);
            lies.at(o.x, o.y, o.z, o.yaw);
            lying = false;
        } else if (dragged(m)) lying = lies != null;
        if (m.act != null && m.act.name.equals("yield")) yields(o, m.actTime, dt);
        if (dragged(m)) {
            drags(o, s, m.actTime, dt);
            return;
        }
        boolean chained = m.extra >= com.hoard.engine.cast.Hald.CHAINED;
        float t = m.actTime, heat = chained ? .25f : m.extra;
        String act = m.act == null ? "" : m.act.name;
        double[] h = head(o, act, t, chained ? m.extra - com.hoard.engine.cast.Hald.CHAINED : 0);
        double floor = Ways.floor(o.foe.worldObj, h[0], h[1] + .6, h[2], 6);
        if (heat > .05f) {
            float k = heat * (.92f + .08f * (float) Math.sin(m.time * 17));
            s.lamps.add(new Stage.Lamp(h[0], h[1], h[2], 2.6f * k, 1.15f * k, .32f * k, 5 + 7 * heat));
            for (float n = dt * heat * 22; n > Dust.R.nextFloat(); n--)
                Dust.mote(Dust.R.nextInt(4) == 0 ? "smoke" : "ember", h[0] + Dust.off(.5), h[1] + Dust.off(.5), h[2] + Dust.off(.5), Dust.off(.5), .8 + Dust.R.nextDouble(), Dust.off(.5), .13, .2, HOT[Dust.R.nextInt(3)], .9, 1.8, -.6, .3, .9);
        }
        // Dragged along the floor it throws up what it drags along.
        boolean ploughs = act.equals("wade") && t > .35f && t < 1.35f;
        if (ploughs && h[1] - floor < 1.5) for (float n = dt * (60 + 90 * heat); n > Dust.R.nextFloat(); n--) {
            double a = Math.toRadians(o.yaw), v = 2 + Dust.R.nextDouble() * 3;
            Dust.mote("spark", h[0], floor + .1, h[2], Math.sin(a) * v + Dust.off(1.6), 1 + Dust.R.nextDouble() * 2.6, -Math.cos(a) * v + Dust.off(1.6), .1, -.05, HOT[Dust.R.nextInt(3)], 1, 2, 9, .2, .5);
            if (Dust.R.nextInt(5) == 0) Dust.puff(h[0], floor, h[2], .5, Dust.ground(h[0], floor, h[2]));
        }
        if (act.equals("wade") && at(t, dt, .4)) Noises.at("hit.stone", h[0], h[1], h[2], 1.4f, .5f);
        if (act.equals("drop") && at(t, dt, 1.43) || act.equals("wake") && at(t, dt, 1.8) || act.equals("stoke") && at(t, dt, 1.12) || act.equals("butt") && at(t, dt, .64)) lands(o, h, floor, act.equals("butt") ? .5 : act.equals("wake") ? .8 : 1.3, heat);
        if (act.equals("stoke") && t > 1.1f && t < 3.3f) {
            // Out of the hole there comes what there is down there.
            for (float n = dt * 130; n > Dust.R.nextFloat(); n--) {
                double a = Dust.R.nextDouble() * 6.283, v = 1 + Dust.R.nextDouble() * 1.6;
                Dust.mote(Dust.R.nextInt(6) == 0 ? "smoke" : "flame", h[0] + Math.cos(a) * .7, floor + .1, h[2] + Math.sin(a) * .7, Math.cos(a) * v, 3 + Dust.R.nextDouble() * 4, Math.sin(a) * v, .4, .5, HOT[Dust.R.nextInt(3)], .95, 1.9, -1, .4, .6);
            }
            s.lamps.add(new Stage.Lamp(h[0], floor + 1, h[2], 3.2f, 1.4f, .4f, 13));
            s.marks.add(new Stage.Mark("glow", h[0], floor + .04, h[2], 3.4f, 0, 1, .45f, .12f, .8f, 1.8f));
            Feel.rattle(.02f);
        }
        if (act.equals("stoke") && at(t, dt, 3.2)) Flying.burst(h[0], floor + .3, h[2], 46, 5, 8, .09, .1, HOT);
        chain(o, s, dt, act, t, h, floor, chained);
    }

    private static boolean dragged(Motion m) {
        return m.act != null && m.act.name.equals("dragged");
    }

    /** His hammer where it fell, when he himself is no longer there. */
    private static Stage.Actor lies;
    private static boolean lying;

    static void forget() {
        lies = null;
        lying = false;
    }

    static void left(Stage s) {
        net.minecraft.entity.Entity p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (!lying || p == null) return;
        if (p.getDistanceSq(lies.x, lies.y, lies.z) > 110 * 110) forget();
        else s.actors.add(lies);
    }

    private static void yields(Seen o, float t, float dt) {
        if (at(t, dt, 1.06)) {
            double[] h = o.world(new float[]{com.hoard.engine.cast.Hald.LIES_X / 16, 0, com.hoard.engine.cast.Hald.LIES_Z / 16});
            lands(o, h, Ways.floor(o.foe.worldObj, h[0], h[1] + .6, h[2], 6), .8, 0);
        }
        if (at(t, dt, 1.5)) {
            Dust.puff(o.x, o.y, o.z, 1.8, Dust.ground(o.x, o.y, o.z));
            Noises.at("hit.stone.heavy", o.x, o.y, o.z, 1.6f, .7f);
            Feel.rattle(.3f);
        }
    }

    /** Over the stones, face down, with everything he has on. */
    private static void drags(Seen o, Stage s, float t, float dt) {
        if (at(t, dt, .22)) {
            Noises.at("chain.taut", o.x, o.y + 2, o.z, 3, .8f);
            Feel.rattle(.35f);
        }
        if (at(t, dt, .03) || at(t, dt, .8)) Noises.at("chain.rattle", o.x, o.y + 1, o.z, 2, .8f);
        if (at(t, dt, 1.78)) {
            lands(o, new double[]{o.x, o.y, o.z}, o.y, .9, 0);
            Noises.at("chain.taut", o.x, o.y + 1, o.z, 3, .7f);
        }
        if (t < 1.8) return;
        double pull = (t - 1.5) * 1.15 % 1, was = (t - dt - 1.5) * 1.15 % 1;
        if (pull < was) {
            Noises.at("chain.taut", o.x, o.y + 1, o.z, 2.4f, .8f + .1f * Dust.R.nextFloat());
            Noises.at("chain.drag", o.x, o.y, o.z, 2, .9f);
        }
        if (pull > .55) return;
        int soil = Dust.ground(o.x, o.y, o.z);
        for (float n = dt * 60; n > Dust.R.nextFloat(); n--) {
            Dust.puff(o.x + Dust.off(1.2), o.y, o.z + Dust.off(1.2), .8, soil);
            if (Dust.R.nextInt(2) == 0) Dust.mote("spark", o.x + Dust.off(1.2), o.y + .15, o.z + Dust.off(1.2), Dust.off(3), 1 + Dust.R.nextDouble() * 2, Dust.off(3), .08, -.04, HOT[Dust.R.nextInt(3)], 1, 2, 9, .2, .5);
        }
    }

    /** All of its weight on one place. */
    private static void lands(Seen o, double[] h, double floor, double much, float heat) {
        int soil = Dust.ground(h[0], floor, h[2]);
        for (int i = 0; i < 1 + much * 3; i++) Dust.puff(h[0] + Dust.off(much), floor, h[2] + Dust.off(much), 1.2 * much, soil);
        Flying.burst(h[0], floor, h[2], (int) (18 * much), 3.5 * much, 4.5 * much, .07, .14, soil, 0x3A3230);
        if (heat > .1f) Flying.burst(h[0], floor, h[2], (int) (40 * heat), 6, 5, .07, .1, HOT);
        Dust.stain("crack", h[0], floor + .05, h[2], 1.2 + 1.4 * much, 0x201816, .9, 0, 14);
        Noises.at("hit.stone.heavy", h[0], floor, h[2], (float) (1 + much), .62f);
        Noises.at("anvil", h[0], floor, h[2], (float) (.5 + .5 * much), .5f);
        Feel.rattle((float) (.28 * much * near(h)));
    }

    private static double near(double[] h) {
        net.minecraft.entity.Entity p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        return p == null ? 0 : Math.max(0, 1 - p.getDistance(h[0], h[1], h[2]) / 26);
    }

    private static void chain(Seen o, Stage s, float dt, String act, float t, double[] h, double floor, boolean chained) {
        if (act.equals("turn3")) {
            for (double k : new double[]{1.2, 2.1}) if (at(t, dt, k)) {
                Noises.at("chain.taut", o.x, o.y + 1, o.z, 2, .8f);
                Dust.puff(o.x, o.y, o.z, 1.6, Dust.ground(o.x, o.y, o.z));
                Feel.rattle(.35f);
            }
            if (at(t, dt, .8) || at(t, dt, 1.7)) Noises.at("chain.rattle", o.x, o.y + 1, o.z, 1.6f, .8f);
            if (at(t, dt, 3.1)) Noises.at("chain.taut", o.x, o.y + 2, o.z, 1.6f, 1.3f);
        }
        if (!chained) return;
        if (act.equals("cast")) {
            double reach = o.motion.extra - com.hoard.engine.cast.Hald.CHAINED, there = Flail.LOOSED + reach / Flail.SPEED;
            if (at(t, dt, Flail.LOOSED - .05)) {
                Noises.at("chain.rattle", o.x, o.y + 3, o.z, 1.8f, 1);
                Noises.at("swing.heavy", o.x, o.y + 3, o.z, 1.8f, .55f);
            }
            if (at(t, dt, there)) lands(o, h, floor, 1.1, .25f);
            if (at(t, dt, Flail.HAULS + .1)) {
                Noises.at("chain.taut", h[0], h[1], h[2], 1.8f, 1);
                Flying.burst(h[0], floor, h[2], 24, 4, 4, .07, .14, Dust.ground(h[0], floor, h[2]), 0x3A3230);
            }
            if (t > Flail.HAULS + .1 && t < Flail.HOME - .2) for (float n = dt * 50; n > Dust.R.nextFloat(); n--) Dust.puff(h[0], floor, h[2], .7, Dust.ground(h[0], floor, h[2]));
        } else if (act.equals("whirl") && t > Flail.RISES && t < Flail.TAKEN) {
            // It is heard going by, once for every time round, where it goes by.
            double k = Math.floor(Flail.round(t) / 180), was = Math.floor(Flail.round(t - dt) / 180);
            if (k != was) {
                Noises.at("chain.round", h[0], h[1], h[2], 2.2f, .95f + .1f * Dust.R.nextFloat());
                Noises.at("chain.rattle", o.x, o.y + 4, o.z, 1.1f, 1.15f);
            }
            if (h[1] - floor < 2) for (float n = dt * 34; n > Dust.R.nextFloat(); n--) Dust.puff(h[0] + Dust.off(.6), floor, h[2] + Dust.off(.6), .8, Dust.ground(h[0], floor, h[2]));
        } else if (act.equals("caught")) {
            if (at(t, dt, .05)) Noises.at("chain.rattle", h[0], h[1], h[2], 2, 1.2f);
            for (double k : new double[]{.4, 1.1, 1.85, 2.8}) if (at(t, dt, k)) {
                Noises.at("chain.taut", h[0], h[1], h[2], 2.2f, .9f + .1f * Dust.R.nextFloat());
                Flying.burst(h[0], h[1], h[2], 16, 3, 2, .06, .1, 0xFFC060, 0x6A6058, 0x3A3230);
                Feel.rattle((float) (.25 * near(h)));
            }
            if (at(t, dt, Flail.TEARS)) Noises.at("chain.rattle", h[0], h[1], h[2], 2, .9f);
        }
    }

    /** Where the middle of the hammer's head is, in the world. */
    private static double[] head(Seen o, String act, float t, double reach) {
        double[] l = new double[3];
        boolean out = act.equals("cast") ? Flail.cast(t, Math.max(3, reach), l) : act.equals("whirl") ? Flail.whirl(t, l) : act.equals("caught") && Flail.caught(t, reach, l);
        if (out) return o.world(new float[]{(float) l[0], (float) l[1], (float) -l[2]});
        float[] p = o.pose.point("hammerR", 0, 0, -34);
        return o.world(p);
    }
}
