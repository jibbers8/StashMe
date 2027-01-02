package com.hoard.game.client;

import com.hoard.engine.cast.Sorrel;
import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.Ways;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

/** What two who are no bigger than we are do to a floor: the dust Captain Sorrel kicks up, and the roof over Dame Orla. */
final class Duels {
    private Duels() {
    }

    static boolean hears(Seen s, String what, NBTTagCompound t) {
        if (what.equals("sand")) {
            sand(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getDouble("wx"), t.getDouble("wz"), t.getBoolean("wet"));
            return true;
        }
        if (what.equals("lid")) {
            com.hoard.game.client.tale.Yard.lid(t.getInteger("which"), t.getBoolean("open"), t.getFloat("for"));
            return true;
        }
        if (what.equals("trickle")) {
            for (int i = 0; i < 3; i++) trickle(t.getDouble("x" + i), t.getDouble("y" + i), t.getDouble("z" + i));
            return true;
        }
        if (what.equals("jumps")) {
            jumps(s, t.getFloat("far"), t.getFloat("for"));
            return true;
        }
        if (what.equals("crash")) {
            crash(s);
            return true;
        }
        return false;
    }

    /** The good lantern lights him, and us, and where he puts his feet. */
    static void sorrel(Seen o, Stage s) {
        float[] p = o.pose.mark("light");
        if (p == null || (o.motion.lost & Sorrel.DARK_NOW) != 0 || o.motion.dead >= 0) return;
        double[] at = o.world(p);
        float f = .92f + .08f * (float) Math.sin(s.time * 13) * (float) Math.sin(s.time * 7.3);
        s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], 1.7f * f, .95f * f, .4f * f, 10));
        s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], .9f * f, 0, 1, .72f, .36f, .5f, 1.4f));
    }

    /** Out of the floor in a fan: the heavy of it drops short, and the light of it hangs there. */
    private static void sand(double x, double y, double z, double wx, double wz, boolean wet) {
        int c = Dust.ground(x, y + .1, z);
        if (wet) {
            // All of it in one piece, and not very far.
            Noises.at("step.water", x, y + .2, z, 1.2f, .7f);
            for (int i = 0; i < 26; i++) Dust.chip(x + Dust.off(.15), y + .1, z + Dust.off(.15), wx * (2 + Dust.R.nextDouble() * 1.4), 1.5 + Dust.R.nextDouble(), wz * (2 + Dust.R.nextDouble() * 1.4), .07 + Dust.R.nextDouble() * .09, i % 2 == 0 ? 0x5E4A30 : 0x6E5838, 0, 1.6);
            return;
        }
        Noises.at("sand", x, y + .3, z, 1.4f, 1);
        for (int i = 0; i < 130; i++) {
            double a = Dust.off(.42), ca = Math.cos(a), sa = Math.sin(a), ux = wx * ca - wz * sa, uz = wz * ca + wx * sa, v = 5 + Dust.R.nextDouble() * 8, up = 2 + Dust.R.nextDouble() * 4.6;
            if (i % 2 == 0) Dust.chip(x, y + .1, z, ux * v, up, uz * v, .025 + Dust.R.nextDouble() * .05, i % 3 == 0 ? 0xB89A6C : i % 3 == 1 ? 0x8A6E4A : c, 0, .9);
            else Dust.mote("smoke", x + ux * .3, y + .2, z + uz * .3, ux * v, up * .55, uz * v, .22 + Dust.R.nextDouble() * .3, 1.5, i % 3 == 0 ? 0xC4A677 : 0x9A7E58, .55, .25, .6, .97, .7 + Dust.R.nextDouble() * .6);
        }
    }

    /** Something very heavy has been set down: what lies on the floor as far out as that is in the air for a moment, and the floor itself has begun to give. */
    private static void jumps(Seen s, float far, float seconds) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p != null) Feel.rattle((float) Math.max(0, .5 - .04 * p.getDistance(s.x, s.y, s.z)));
        int c = Dust.ground(s.x, s.y + .1, s.z);
        double turn = Dust.R.nextDouble() * 6.283;
        for (int i = 0; i < 9; i++) for (int k = 0; k < 4; k++) {
            double a = turn + i * .698 + Dust.off(.22), d = far * (.28 + k * .23);
            Dust.stain("crack", s.x + Math.cos(a) * d, s.y + .05 + k * .004, s.z + Math.sin(a) * d, .75 + .2 * k, 0x1E1614, .8 - k * .12, 0, 3.4);
        }
        for (int i = 0; i < 150; i++) {
            double a = Dust.R.nextDouble() * 6.283, d = far * Math.sqrt(Dust.R.nextDouble()) * 1.04, x = s.x + Math.cos(a) * d, z = s.z + Math.sin(a) * d;
            if (i % 5 < 2) Dust.chip(x, s.y + .05, z, Dust.off(.5), 3.4 + Dust.R.nextDouble() * 3.2, Dust.off(.5), .03 + Dust.R.nextDouble() * .07, i % 3 == 0 ? 0x5E5654 : c, 0, seconds + .5);
            else if (i % 5 == 2) Dust.mote("ember", x, s.y + .1, z, Dust.off(.4), 1.6 + Dust.R.nextDouble() * 2.4, Dust.off(.4), .08 + Dust.R.nextDouble() * .07, 0, 0xFF9038, 1, 2, .6, .5, seconds + .6);
            else Dust.mote("smoke", x, s.y + .1, z, Dust.off(.5), .7 + Dust.R.nextDouble() * 1.1, Dust.off(.5), .25 + Dust.R.nextDouble() * .25, .8, c, .34, .15, .3, .8, seconds + .2);
        }
    }

    /** Two seconds of it, in a thread as wide as what is going to follow: anybody who looks up, or down, knows where not to be. */
    private static void trickle(double x, double y, double z) {
        Noises.at("sand", x, y - 2, z, 2, .7f);
        for (int i = 0; i < 70; i++) {
            double px = x + Dust.off(.7), pz = z + Dust.off(.7), v = 2 + Dust.R.nextDouble() * 5;
            if (i % 2 == 0) Dust.chip(px, y, pz, Dust.off(.2), -v, Dust.off(.2), .03 + Dust.R.nextDouble() * .06, i % 4 == 0 ? 0x7E7876 : 0xA29C98, 0, 2.4);
            else Dust.mote("smoke", px, y - Dust.R.nextDouble() * 2, pz, 0, -v * .8, 0, .25 + Dust.R.nextDouble() * .3, .6, 0xC2B49C, .5, .3, 0, .6, 1.2 + Dust.R.nextDouble() * 1.2);
        }
    }

    private static void crash(Seen s) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        Feel.rattle(.9f);
        Music.duck(2.5, .3);
        if (p == null) return;
        // It has been up there for three hundred years, and now all of it comes down.
        for (int i = 0; i < 90; i++) {
            double a = Dust.R.nextDouble() * 6.283, d = Dust.R.nextDouble() * 12, x = s.x + Math.cos(a) * d, z = s.z + Math.sin(a) * d, y = s.y + 3;
            while (y < s.y + 12 && !Ways.solid(p.worldObj, x, y + 1, z)) y++;
            Dust.mote("smoke", x, y, z, Dust.off(.5), -1.5 - Dust.R.nextDouble() * 2.5, Dust.off(.5), .5 + Dust.R.nextDouble() * .6, .5, 0xB8A890, .4, .35, 0, .25, 2 + Dust.R.nextDouble() * 1.4);
            if (i % 2 == 0) Dust.chip(x, y, z, Dust.off(.6), -1, Dust.off(.6), .04 + Dust.R.nextDouble() * .08, i % 4 == 0 ? 0x7E7876 : 0xA29C98, 0, 2.6);
        }
    }
}
