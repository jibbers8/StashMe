package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Gale;
import com.hoard.rpg.Haunts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Arrays;

/**
 * What one sees of the wind on the way up to Kilnhall before one feels it: snow that lifts off the ledges further up and comes down the stair in
 * a white wall, and rags on poles that stand out one after another. All of it is reckoned from the hour and the place, like the wind itself.
 */
final class Blown implements Eyes.Prop {
    private static final Minecraft mc = Minecraft.getMinecraft();
    /** The corner of the country this is about, and how high the ground is there. */
    private static final int X0 = 490, Z0 = 140, W = 150, D = 190;
    private final short[] floor = new short[W * D];
    private Object of;
    private double heard = -99;

    static void register() {
        Eyes.PROPS.add(new Blown());
    }

    private double floor(double x, double z) {
        if (of != Hoard.land()) {
            of = Hoard.land();
            Arrays.fill(floor, (short) 0);
        }
        int i = (int) Math.floor(x) - X0, k = (int) Math.floor(z) - Z0;
        if (i < 0 || k < 0 || i >= W || k >= D) return Double.NaN;
        short f = floor[k * W + i];
        if (f == 0) floor[k * W + i] = f = (short) Haunts.ground(Hoard.land(), X0 + i, Z0 + k);
        return f;
    }

    private static double hash(double a, int b, int c) {
        long h = (long) a * 374761393L + b * 668265263L + c * 1274126177L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535.0;
    }

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.theWorld == null || Hoard.land() == null || !HoardWorld.is(mc.theWorld)) return;
        if (s.x < X0 + 4 || s.z < Z0 + 4 || s.x > X0 + W - 4 || s.z > Z0 + D - 4) return;
        double t = Candle.seconds(mc.theWorld) + partial / 20.0;
        double[] here = Gale.way(p.posX, p.posZ);
        if (here != null) {
            // The sound is at its loudest two seconds in: that is when it should be here.
            double in = Gale.ahead(t, p.posX, p.posZ);
            if (in > .2 && in < 1.9 && t - heard > 5) {
                heard = t;
                Noises.near("gust", .85f, .92f + (float) Math.random() * .12f);
            }
            double now = Gale.at(t, p.posX, p.posZ);
            if (now > .5) Feel.nudge((float) (now * .004 * Math.sin(t * 29)), (float) (now * .003 * Math.sin(t * 23)), 0);
        }
        breath(s, p, t);
        sheets(s, t);
        fronts(s, t);
        flakes(s, t);
        for (Places.Place r : Hoard.places().like("long rag ")) rag(s, r, t);
    }

    /** How cold it is: one sees oneself breathe, and sooner again after a run. */
    private void breath(Stage s, EntityPlayerSP p, double t) {
        if (p.posZ > 312 || p.posZ < 166 || mc.gameSettings.thirdPersonView != 0) return;
        double q = t / 3.7, k = (q - Math.floor(q)) * 3.7, a = Math.toRadians(s.yaw), b = Math.toRadians(s.pitch), fx = -Math.sin(a) * Math.cos(b), fy = -Math.sin(b), fz = Math.cos(a) * Math.cos(b);
        if (k > 1.5) return;
        double[] w = Gale.way(p.posX, p.posZ);
        double wind = w == null ? 0 : Gale.at(t, p.posX, p.posZ);
        for (int i = 0; i < 5; i++) {
            double in = k - i * .07;
            if (in <= 0 || in > 1.3) continue;
            double out = .42 + .55 * in / (1 + in), x = s.x + fx * out + Math.cos(a) * (hash(Math.floor(q), i, 9) - .5) * .12, z = s.z + fz * out + Math.sin(a) * (hash(Math.floor(q), i, 9) - .5) * .12;
            if (w != null) {
                x += w[0] * wind * in * 3;
                z += w[2] * wind * in * 3;
            }
            s.motes.add(new Stage.Mote(i % 2 == 0 ? "smoke_1" : "smoke_2", x, s.y + fy * out - .2 + .1 * in + .02 * i, z, (float) (.07 + .24 * in), 90 * i, 1, 1.02f, 1.08f, (float) (.15 * Math.sin(Math.PI * Math.min(1, in / 1.3))), .05f));
        }
    }

    /** The white wall: wide thin puffs close to the ground, as far up as one can see. */
    private void sheets(Stage s, double t) {
        for (int i = 0; i < 150; i++) {
            double life = 1.1 + .7 * hash(1, i, 1), q = t / life + hash(1, i, 2), n = Math.floor(q), k = q - n;
            double x = s.x + (hash(n, i, 3) - .5) * 66, z = s.z + (hash(n, i, 4) - .5) * 88;
            double[] w = Gale.way(x, z);
            if (w == null) continue;
            double much = Gale.at(t, x, z);
            if (much < .05) continue;
            double go = (k - .5) * life * 9, px = x + w[0] * go, pz = z + w[2] * go, g = floor(px, pz);
            if (Double.isNaN(g)) continue;
            double far = Math.hypot(px - s.x, pz - s.z), up = .3 + 1.7 * hash(n, i, 5) * (.5 + k);
            if (far < 1.6) continue;
            float size = (float) (1.0 + 1.9 * k + .9 * hash(n, i, 6)), a = (float) (much * .36 * Math.sin(Math.PI * k) * Math.min(1, (far - 1.6) / 5));
            s.motes.add(new Stage.Mote(i % 3 == 0 ? "smoke" : i % 3 == 1 ? "smoke_1" : "smoke_2", px, g + up, pz, size, (float) (90 * (i & 3)), 1.15f, 1.2f, 1.32f, a, .06f));
        }
    }

    /** Where a gust begins there is a wall of it, rolling, from one side of the way to the other: that is what one sees coming. */
    private void fronts(Stage s, double t) {
        double[] w = Gale.way(s.x, s.z);
        if (w == null) return;
        double h = Math.hypot(w[0], w[2]), ux = w[0] / h, uz = w[2] / h, mine = s.x * ux + s.z * uz, over = -s.x * uz + s.z * ux, last = Gale.last(t, s.x, s.z);
        for (int g = 0; g < 2; g++) {
            double n = last + g, at = Gale.front(t, n, s.z);
            if (Math.abs(at - mine) > 62) continue;
            for (int i = 0; i < 130; i++) {
                double roll = t * (1.1 + .5 * hash(n, i, 1)) + 7 * hash(n, i, 2), k = roll - Math.floor(roll), back = 7.5 * hash(n, i, 3) * hash(n, i, 4) + 2.2 * k, side = over + (hash(n, i, 5) - .5) * 74;
                double a = at - back, px = a * ux - side * uz, pz = a * uz + side * ux;
                if (Gale.way(px, pz) != w) continue;
                double y = floor(px, pz);
                if (Double.isNaN(y)) continue;
                double far = Math.hypot(px - s.x, pz - s.z);
                // Thin where it begins and where it is going to end, and out of our eyes when it is on us.
                float there = (float) (Math.min(1, 1.4 * Gale.at(t + .45, px, pz)) * Math.sin(Math.PI * k) * Math.max(0, Math.min(1, (far - 3) / 7)));
                if (there < .03f) continue;
                s.motes.add(new Stage.Mote(i % 2 == 0 ? "smoke_1" : "smoke_2", px, y + .5 + 2.6 * hash(n, i, 6) * (.35 + .65 * k), pz, (float) (1.5 + 1.9 * k + hash(n, i, 7)), (float) (90 * (i & 3)), 1.2f, 1.27f, 1.4f, .42f * there, .05f));
            }
        }
    }

    /** Single grains, fast and near enough to be told apart. */
    private void flakes(Stage s, double t) {
        for (int i = 0; i < 260; i++) {
            double life = .5 + .5 * hash(2, i, 1), q = t / life + hash(2, i, 2), n = Math.floor(q), k = q - n;
            double x = s.x + (hash(n, i, 3) - .5) * 34, z = s.z + (hash(n, i, 4) - .5) * 42;
            double[] w = Gale.way(x, z);
            if (w == null) continue;
            double much = Gale.at(t, x, z);
            if (much < .08 && i > 16) continue;
            double go = (k - .5) * life * (4 + 10 * much), px = x + w[0] * go, pz = z + w[2] * go, g = floor(px, pz);
            if (Double.isNaN(g)) continue;
            double up = .1 + 3.4 * hash(n, i, 5) * hash(n, i, 6) + .3 * Math.sin(t * 7 + i);
            float a = (float) (Math.max(much, i < 16 ? .35 : 0) * Math.min(1, 5 * Math.min(k, 1 - k)));
            s.motes.add(new Stage.Mote("flake", px, g + Math.max(.05, up), pz, (float) (.06 + .07 * hash(n, i, 7)), (float) (t * 300 + i * 40), 1.1f, 1.15f, 1.25f, a, .15f));
        }
    }

    /** A strip of red cloth, torn at the end. It hangs, and then it does not. */
    private void rag(Stage s, Places.Place r, double t) {
        double far = Math.hypot(r.x - s.x, r.z - s.z);
        if (far > 130) return;
        double[] w = Gale.way(r.x, r.z);
        if (w == null) w = Gale.way(r.x - 3, r.z);
        double much = w == null ? 0 : Gale.at(t, Math.min(r.x, 558), r.z);
        if (r.z < Gale.OUT + 2) much = Gale.at(t, r.x, r.z);
        double h = w == null ? 1 : Math.hypot(w[0], w[2]), dx = w == null ? 1 : w[0] / h, dz = w == null ? 0 : w[2] / h, seed = r.x * 3 + r.z;
        // How far it has been lifted: hanging it still breathes a little.
        double lift = .12 + .05 * Math.sin(t * 1.3 + seed) + 1.25 * much;
        for (int k = 0; k < 2; k++) {
            int n = 9;
            double[] at = new double[n * 3];
            float[] wide = new float[n], there = new float[n];
            double x = r.x, y = r.y - .15 - k * .5, z = r.z, step = (k == 0 ? 2.1 : 1.5) / (n - 1);
            for (int i = 0; i < n; i++) {
                at[i * 3] = x;
                at[i * 3 + 1] = y;
                at[i * 3 + 2] = z;
                double q = i / (n - 1.0);
                wide[i] = (float) (.30 - .10 * q);
                there[i] = 1;
                double a = lift + much * q * .5 * Math.sin(t * 17 - i * 1.1 + seed + k * 2) + .08 * Math.sin(t * 2.1 - i * .5 + seed), side = much * q * .55 * Math.sin(t * 13 - i * .9 + seed + k);
                x += (dx * Math.sin(a) - dz * side) * step;
                z += (dz * Math.sin(a) + dx * side) * step;
                y -= Math.cos(a) * step;
            }
            Stage.Ribbon b = new Stage.Ribbon(at, wide, there, k == 0 ? .62f : .50f, k == 0 ? .13f : .10f, .10f, 0);
            s.ribbons.add(b);
        }
    }
}
