package com.hoard.game.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/** What it looks and sounds like when something goes off: what was primed, and what charms and weapons do by themselves. */
final class Offs {
    private Offs() {
    }

    /** Cold comes up out of the ground all round. */
    static void frost(double x, double g, double z, double reach) {
        Fx.lamp(x, g + 1, z, 0x90D8FF, 2.4, 10, .4);
        Fx.mark("ring", x, g, z, 1, 32, 0, 0xD8F4FF, .9, 1.6, .35);
        for (int i = 0; i < 16; i++) {
            double a = i * 2.4, r = reach * Math.sqrt((i + .5) / 16), mx = x + Math.cos(a) * r, mz = z + Math.sin(a) * r, q = Fx.ground(mx, g + 1.4, mz, 4);
            if (Double.isNaN(q)) continue;
            Fx.mark("splat", mx, q, mz, 1.9, 0, Fx.R.nextInt(4) * 90, 0xDCF2FF, .75, .6, 7);
            // Spikes of it, leaning outwards.
            for (int j = 0; j < 3; j++) {
                Fx.Bit c = Fx.chip(j == 0 ? 0xFFFFFF : 0xA8E0FF, .22 - j * .05).at(mx + Math.cos(a) * j * .07, q + .1 + j * .17, mz + Math.sin(a) * j * .07).life(4.5 + Fx.R.nextDouble());
                c.lies = true;
                c.glow = .35f;
            }
            for (int j = 0; j < 3; j++) Fx.mote("flake").at(mx, q + .2, mz).going(Fx.spread(1), 1 + Fx.R.nextDouble() * 3, Fx.spread(1)).size(.2, 0).air(3, 1.4).colour(0xE8FAFF).glow(1.4, 1).turn(Fx.R.nextInt(360), Fx.spread(300)).life(.7);
        }
        Noises.at("spell.rime", x, g, z, 1, .8f);
    }

    static void off(String what, double x, double y, double z, int on) {
        Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(on);
        double g = Fx.ground(x, y, z, 5);
        if (Double.isNaN(g)) g = y - 1;
        if (what.equals("ate") || what.equals("ward")) {
            Spells.warded(what.equals("ward"), x, y, z, on);
            return;
        }
        if (what.equals("together")) {
            // What one of us had left there and another set off: two rings, one after the other, and a light that stands up.
            Fx.lamp(x, y, z, 0xFFF0C8, 3.2, 15, .6);
            Fx.mark("ring", x, g, z, 1.4, 34, 0, 0xFFE6B0, .95, 1.8, .45);
            Fx.mark("ring", x, g, z, .6, 20, 0, 0xFFFFFF, .9, 1.8, .6);
            Fx.mote("ring").at(x, y, z).size(.8, 26).colour(0xFFF2D0).glow(2.2, .9).life(.34);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4, k = 2 + Fx.R.nextDouble() * 5;
                Fx.mote("spark").at(x, y, z).going(Math.cos(a) * k, 5 + Fx.R.nextDouble() * 8, Math.sin(a) * k).size(.2, -.12).air(9, 1.2).colour(i % 2 == 0 ? 0xFFE0A0 : 0xFFFFFF).glow(2.4, 1).life(.6 + Fx.R.nextDouble() * .7);
            }
            Noises.at("together", x, y, z, 1.5f, 1);
            Feel.rattle(.35f);
            return;
        }
        if (what.equals("double")) {
            Fx.lamp(x, y, z, 0xB8E0FF, 3, 10, .35);
            Fx.mote("glow").at(x, y, z).size(1.4, 18).colour(0xC8E8FF).glow(2.6, 1).life(.13);
            Fx.mote("ring").at(x, y, z).size(.5, 20).colour(0xE0F4FF).glow(2, .9).life(.24);
            Fx.mark("ring", x, g, z, 1, 30, 0, 0xC8E8FF, .8, 1.4, .35);
            for (int i = 0; i < 46; i++) Fx.mote(i % 3 == 0 ? "shard" : "spark").at(x + Fx.spread(.4), y + Fx.spread(.9), z + Fx.spread(.4)).going(Fx.spread(9), Fx.spread(6) + 2, Fx.spread(9)).size(.2, -.15).air(6, 1.6).colour(i % 4 == 0 ? 0xFFFFFF : 0xA8D8FF).glow(2, 1).turn(Fx.R.nextInt(360), Fx.spread(500)).life(.4 + Fx.R.nextDouble() * .5);
            Noises.at("spell.double.hit", x, y, z, 1.3f, 1);
            Feel.rattle(.45f);
            return;
        }
        if (what.equals("burning") || what.equals("tallow")) {
            // Right before our eyes the same fire would be nothing but white.
            double off = Minecraft.getMinecraft().thePlayer.getDistance(x, y - 1.2, z);
            float near = (float) Math.max(.28, Math.min(1, off / 6));
            Fx.lamp(x, y, z, 0xFF8A30, 1 + 2.4 * near, 11, .5);
            Fx.mote("glow").at(x, y, z).size(1.4 * near, 14 * near).colour(0xFF9A40).glow(3 * near, near).life(.12);
            Fx.mote("ring").at(x, y, z).size(.6, 16).colour(0xFFC060).glow(2, .9).life(.22);
            for (int i = 0; i < 34; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2, u = Fx.R.nextDouble() * 2 - .5, k = 3 + Fx.R.nextDouble() * 6;
                Fx.mote("flame").at(x, y, z).going(Math.cos(a) * k, u * 4 + 1.5, Math.sin(a) * k).size((.5 + Fx.R.nextDouble() * .5) * (.5 + .5 * near), -.9).air(-3, 4).colour(i % 3 == 0 ? 0xFFD070 : i % 3 == 1 ? 0xFF8A2A : 0xE04818).glow(1 + 1.4 * near, 1).life(.25 + Fx.R.nextDouble() * .4);
            }
            for (int i = 0; i < 12; i++) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(x + Fx.spread(.6), y + Fx.spread(.5), z + Fx.spread(.6)).going(Fx.spread(2), 1.5 + Fx.R.nextDouble() * 2, Fx.spread(2)).size(.7, 1.1).air(-.5, 2).colour(0x3A3030).glow(0, .65).life(.7 + Fx.R.nextDouble() * .7).fade(.8);
            for (int i = 0; i < 22; i++) Fx.mote("ember").at(x, y, z).going(Fx.spread(9), 2 + Fx.R.nextDouble() * 7, Fx.spread(9)).size(.12, -.06).air(12, .8).colour(0xFFA030).glow(2.4, 1).life(.6 + Fx.R.nextDouble() * .8).bounce();
            Fx.mark("scorch", x, g, z, 3.2, 0, Fx.R.nextInt(4) * 90, 0x140C08, .85, 0, 14);
            Noises.at("erupt", x, y, z, 1.4f, 1);
            Feel.rattle(.55f);
            Feel.flash(1, .6f, .25f, .12f, .1f);
        } else if (what.equals("chilled") || what.equals("shatter")) {
            Fx.lamp(x, y, z, 0x90D8FF, 2.2, 8, .3);
            Fx.mote("star").at(x, y, z).size(2, -5).colour(0xE8FAFF).glow(3, 1).life(.1).fade(0);
            for (int i = 0; i < 44; i++) {
                double k = 3 + Fx.R.nextDouble() * 6;
                Fx.Bit b = Fx.chip(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xBFEAFF : 0x7FC4F0, .07 + Fx.R.nextDouble() * .16).at(x + Fx.spread(.35), y + Fx.spread(.6), z + Fx.spread(.35)).going(Fx.spread(1) * k, Fx.R.nextDouble() * k, Fx.spread(1) * k);
                b.glow = .5f;
            }
            for (int i = 0; i < 16; i++) Fx.mote("flake").at(x, y, z).going(Fx.spread(5), Fx.spread(3) + 1, Fx.spread(5)).size(.3, 0).air(1.5, 2.5).colour(0xDDF4FF).glow(1.3, .9).turn(0, Fx.spread(200)).life(.5 + Fx.R.nextDouble() * .6);
            for (int i = 0; i < 9; i++) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(x, y, z).going(Fx.spread(4), Fx.spread(1.5), Fx.spread(4)).size(.7, 1.4).air(0, 4).colour(0xDCEFFA).glow(.4, .5).life(.5).fade(.9);
            Noises.at("shatter", x, y, z, 1.4f, 1);
            Feel.rattle(.4f);
            Feel.flash(.75f, .92f, 1, .18f, .1f);
        } else if (what.equals("charged")) {
            Fx.lamp(x, y, z, 0xB0A0FF, 3, 11, .35);
            Fx.mote("star").at(x, y, z).size(1.8, -4).colour(0xF0ECFF).glow(3, 1).life(.1).fade(0);
            int n = 0;
            for (com.hoard.game.foe.EntityFoe f : Fight.I.foes(e == null ? Minecraft.getMinecraft().thePlayer : e, 8)) {
                if (f == e || n++ >= 5) continue;
                double[] to = {f.posX, f.posY + f.height * .6, f.posZ};
                Fx.arc(new double[]{x, y, z}, to, .2, .7, 0xA898FF, 2.6, .32);
                Fx.lamp(to[0], to[1], to[2], 0xB0A0FF, 1.6, 5, .3);
                for (int i = 0; i < 8; i++) Fx.mote("ember").at(to[0], to[1], to[2]).going(Fx.spread(6), Fx.spread(5) + 1, Fx.spread(6)).size(.1, -.1).air(12, 1).colour(0xD8D0FF).glow(2.6, 1).life(.3);
                f.feel(to[0] - x, to[2] - z, .5f, .12f);
            }
            for (int i = 0; i < 6; i++) Fx.arc(new double[]{x, y, z}, new double[]{x + Fx.spread(2.2), Math.max(g, y + Fx.spread(1.8)), z + Fx.spread(2.2)}, .1, .5, 0xA898FF, 2.4, .22);
            Noises.at("arc", x, y, z, 1.4f, 1);
            Feel.rattle(.35f);
            Feel.flash(.8f, .78f, 1, .2f, .08f);
        } else if (what.equals("bowl") || what.equals("wall") || what.equals("drop")) {
            boolean wall = what.equals("wall"), drop = what.equals("drop");
            String made = e instanceof com.hoard.game.foe.EntityFoe ? ((com.hoard.game.foe.EntityFoe) e).kind.made : "flesh";
            if (!drop) {
                Fx.mote("star").at(x, y, z).size(1.5, -6).turn(Fx.R.nextInt(45), 0).colour(0xFFF0D0).glow(2.2, 1).life(.11).fade(0);
                Fx.mote("ring").at(x, y, z).size(.3, 11).colour(0xFFE8C8).glow(1.3, .7).life(.16);
            }
            Fx.dust(x, g, z, drop ? 1.4 : .9, drop ? 4 : 2.5);
            Fx.crumbs(x, drop ? g : y, z, wall || drop ? 16 : 7, 3.5, 3);
            Noises.at("hit." + made + ".heavy", x, y, z, 1, wall ? .8f : .9f);
            Noises.at(wall || drop ? "land" : "hit.wood", x, y, z, .9f, drop ? .75f : .85f);
            if (Minecraft.getMinecraft().thePlayer.getDistanceSq(x, y, z) < 14 * 14) Feel.rattle(drop ? .3f : .22f);
        } else if (what.equals("ambush")) {
            // Hardly to be seen from any way off, and not to be mistaken by whoever did it.
            Fx.mote("star").at(x, y, z).size(2.4, -8).turn(Fx.R.nextInt(45), 0).colour(0xE8F0FF).glow(2.6, 1).life(.14).fade(0);
            for (int i = -1; i <= 1; i += 2) Fx.mote("slash").at(x, y, z).size(2, -2).turn(45 * i, 0).colour(0xF4F8FF).glow(2, 1).life(.16);
            for (int i = 0; i < 10; i++) Fx.mote("spark").at(x, y, z).going(Fx.spread(5), Fx.spread(4) + 1, Fx.spread(5)).size(.14, -.15).air(6, 2).colour(0xDCE8FF).glow(2, 1).life(.3);
            Noises.at("ambush", x, y, z, 1.2f, 1);
        } else if (what.equals("blast")) {
            off("burning", x, y, z, on);
            // And the lightning runs out of the fire on every side.
            for (int i = 0; i < 9; i++) {
                double a = i * .698 + Fx.R.nextDouble() * .4, r = 2.6 + Fx.R.nextDouble() * 2.2;
                Fx.arc(new double[]{x, y, z}, new double[]{x + Math.cos(a) * r, Math.max(g + .1, y + Fx.spread(1.6)), z + Math.sin(a) * r}, .16, .7, 0xC8B8FF, 3, .26);
            }
            Fx.mote("star").at(x, y, z).size(3.2, -9).colour(0xFFF4E0).glow(3, 1).life(.13).fade(0);
            Fx.mote("ring").at(x, y, z).size(.8, 26).colour(0xD8C8FF).glow(2.2, .9).life(.2);
            Fx.mark("ring", x, g, z, 1, 34, 0, 0xFFD8A0, .9, 1.6, .3);
            Fx.crumbs(x, g, z, 20, 6, 5);
            Noises.at("spell.starfall.hit", x, y, z, 1.1f, 1.25f);
            Noises.at("arc", x, y, z, 1.2f, .75f);
            Feel.rattle(.8f);
        } else if (what.equals("stop")) {
            Fx.lamp(x, y, z, 0xC8D8FF, 2.6, 9, .3);
            Fx.mark("ring", x, g, z, 3.4, -9, 0, 0xE0F0FF, .9, 1.4, .3);
            double w = e == null ? .5 : e.width * .62, h = e == null ? 1.6 : e.height;
            // It closes round it from the ground up, and stands for as long as it does.
            for (int i = 0; i < 44; i++) {
                double a = i * 2.4, k = i / 44.0, up = h * .95 * k * k, big = (.34 - .2 * k) * Math.max(1, w);
                Fx.Bit b = Fx.chip(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xBFE4FF : 0x8FC4F4, big * (.75 + .5 * Fx.R.nextDouble())).at(x + Math.cos(a) * w * (1.15 - .25 * k), g + big * .4 + up, z + Math.sin(a) * w * (1.15 - .25 * k)).life(com.hoard.rpg.Mix.STILL / 20.0 - .05 + .1 * Fx.R.nextDouble());
                b.lies = true;
                b.glow = .5f;
            }
            for (int i = 0; i < 5; i++) {
                double a = i * 1.257, r = w + .25;
                Fx.arc(new double[]{x + Math.cos(a) * r, g + .1, z + Math.sin(a) * r}, new double[]{x + Math.cos(a + 1.3) * r, g + h, z + Math.sin(a + 1.3) * r}, .06, .25, 0xD0C8FF, 2.2, .45);
            }
            for (int i = 0; i < 14; i++) Fx.mote("flake").at(x + Fx.spread(w), y, z + Fx.spread(w)).going(Fx.spread(.5), .3 + Fx.R.nextDouble() * .6, Fx.spread(.5)).size(.22, 0).air(0, 1).colour(0xE8F8FF).glow(1.5, .9).turn(0, Fx.spread(60)).life(1.1);
            Noises.at("arm.floe.freeze", x, y, z, 1.3f, .9f);
            Noises.at("charged", x, y, z, .9f, .6f);
            Feel.rattle(.25f);
        } else if (what.equals("steam")) {
            Fx.mark("ring", x, g, z, 1, 22, 0, 0xFFFFFF, .5, 1, .35);
            for (int i = 0; i < 46; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2, k = 2 + Fx.R.nextDouble() * 7;
                Fx.mote("smoke_" + Fx.R.nextInt(3)).at(x + Fx.spread(.5), g + .3 + Fx.R.nextDouble() * 1.4, z + Fx.spread(.5)).going(Math.cos(a) * k, .4 + Fx.R.nextDouble() * 1.4, Math.sin(a) * k).size(.9, .9).air(-.4, 2.6).colour(i % 2 == 0 ? 0xF4F6F8 : 0xD4DCE2).glow(.25, .6).life(1.2 + Fx.R.nextDouble() * 1.2).fade(.8);
            }
            for (int i = 0; i < 14; i++) Fx.mote("ember").at(x, y, z).going(Fx.spread(5), 2 + Fx.R.nextDouble() * 4, Fx.spread(5)).size(.1, -.06).air(14, .8).colour(0xC8E8F4).glow(.8, .9).life(.5);
            Noises.at("snuff", x, y, z, 1.5f, .7f);
            Noises.at("splash", x, y, z, .7f, 1.6f);
            Feel.rattle(.2f);
        } else {
            // Something that goes out along the ground.
            Fx.mark("ring", x, g, z, 1, 34, 0, 0xFFE0B0, .8, 1.2, .45);
            Fx.mark("crack", x, g, z, 3.4, 0, Fx.R.nextInt(4) * 90, 0x1A120C, .8, 0, 10);
            Fx.dust(x, g, z, 1.6, 5);
            Fx.crumbs(x, g, z, 24, 5, 4);
            Noises.at("land", x, y, z, 1.4f, .7f);
            Feel.rattle(.6f);
        }
    }
}
