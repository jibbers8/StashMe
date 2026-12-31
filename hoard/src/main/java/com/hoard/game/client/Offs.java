package com.hoard.game.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/** What it looks and sounds like when something goes off: what was primed, and what charms and weapons do by themselves. */
final class Offs {
    private Offs() {
    }

    static void off(String what, double x, double y, double z, int on) {
        Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(on);
        double g = Fx.ground(x, y, z, 5);
        if (Double.isNaN(g)) g = y - 1;
        if (what.equals("burning") || what.equals("tallow")) {
            Fx.lamp(x, y, z, 0xFF8A30, 3.4, 11, .5);
            Fx.mote("glow").at(x, y, z).size(1.4, 14).colour(0xFFB050).glow(3, 1).life(.14);
            Fx.mote("ring").at(x, y, z).size(.6, 16).colour(0xFFC060).glow(2, .9).life(.22);
            for (int i = 0; i < 34; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2, u = Fx.R.nextDouble() * 2 - .5, k = 3 + Fx.R.nextDouble() * 6;
                Fx.mote("flame").at(x, y, z).going(Math.cos(a) * k, u * 4 + 1.5, Math.sin(a) * k).size(.5 + Fx.R.nextDouble() * .5, -.9).air(-3, 4).colour(i % 3 == 0 ? 0xFFE080 : i % 3 == 1 ? 0xFF8A2A : 0xE04818).glow(2.4, 1).life(.25 + Fx.R.nextDouble() * .4);
            }
            for (int i = 0; i < 12; i++) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(x + Fx.spread(.6), y + Fx.spread(.5), z + Fx.spread(.6)).going(Fx.spread(2), 1.5 + Fx.R.nextDouble() * 2, Fx.spread(2)).size(.7, 1.1).air(-.5, 2).colour(0x3A3030).glow(0, .65).life(.7 + Fx.R.nextDouble() * .7).fade(.8);
            for (int i = 0; i < 22; i++) Fx.mote("ember").at(x, y, z).going(Fx.spread(9), 2 + Fx.R.nextDouble() * 7, Fx.spread(9)).size(.12, -.06).air(12, .8).colour(0xFFA030).glow(2.4, 1).life(.6 + Fx.R.nextDouble() * .8).bounce();
            Fx.mark("scorch", x, g, z, 3.2, 0, Fx.R.nextInt(4) * 90, 0x140C08, .85, 0, 14);
            Noises.at("erupt", x, y, z, 1.4f, 1);
            Feel.rattle(.55f);
            Feel.flash(1, .6f, .25f, .22f, .12f);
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
