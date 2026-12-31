package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

/** What a dragon kept goes back to where it came from, once, while we watch; and from then on the country is like that. */
final class Homecoming {
    /** Seconds since each of the four let go of what it had: hawthorn, dirge, kiln, vesper. Less than 0, it has not. */
    private static final float[] SINCE = {-1, -1, -1, -1};
    private static final float LONG_AGO = 100000;
    private static double cx = 905, cz = 640;
    private static boolean passed = true;

    private Homecoming() {
    }

    static void register() {
        Wire.onClient("country", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                String now = t.getString("now");
                for (int i = 0; i < 4; i++) {
                    String d = com.hoard.game.foe.Lairs.ALL[i];
                    if (d.equals(now)) {
                        SINCE[i] = 0;
                        if (i == 0) passed = false;
                        Music.only(i == 3 ? "dawn" : "freed");
                    } else if (!t.getBoolean(d)) SINCE[i] = -1;
                    else if (SINCE[i] < 0) SINCE[i] = LONG_AGO;
                }
                Places.Place p = Hoard.places().one("lair hawthorn");
                if (p != null) {
                    cx = p.x;
                    cz = p.z;
                }
                Music.spring(SINCE[0] >= 0);
            }
        });
    }

    static void clear() {
        java.util.Arrays.fill(SINCE, -1);
        passed = true;
    }

    private static float part(float since, float after, float takes) {
        float u = Math.max(0, Math.min(1, (since - after) / takes));
        return since < 0 ? 0 : u * u * (3 - 2 * u);
    }

    static void set(Stage s, float dt) {
        for (int i = 0; i < 4; i++) if (SINCE[i] >= 0) SINCE[i] += dt;
        float h = SINCE[0], d = SINCE[1], k = SINCE[2], v = SINCE[3];
        // At a walk to begin with, so that one can see it go by; then as fast as it can.
        s.springX = (float) cx;
        s.springZ = (float) cz;
        s.springFar = h < 0 ? 0 : h >= LONG_AGO ? 4000 : Math.min(4000, 4 + 7 * h + .55f * h * h);
        s.lanterns = part(d, 1, 40);
        s.fires = part(k, 0, 14);
        s.night = part(v, 0, 50);
        s.dawn = part(v, 56, 70);
        s.stars = Math.max(.18f + .42f * s.lanterns, .18f + .82f * s.night);
        if (h >= 0 && h < 150) wave(s, dt);
    }

    /** Where the edge of it is just now, everything lets go of its flowers at once. */
    private static void wave(Stage s, float dt) {
        double dx = s.x - cx, dz = s.z - cz, d = Math.sqrt(dx * dx + dz * dz), far = s.springFar;
        if (!passed && far > d) {
            passed = true;
            Noises.near("spring", 1, 1.1f);
        }
        if (Math.abs(far - d) < 40) for (float n = dt * 120; n > Dust.R.nextFloat(); n--) {
            double a = Math.atan2(dz, dx) + Dust.off(26 / Math.max(26, d)), r = far + Dust.off(2), x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
            double y = Ways.floor(Minecraft.getMinecraft().theWorld, x, s.y + 3, z, 12);
            Dust.mote(Dust.R.nextInt(3) == 0 ? "leaf" : "petal", x, y + .2 + Dust.R.nextDouble() * 2, z, Math.cos(a) * 5, 1.5 + Dust.R.nextDouble() * 3.5, Math.sin(a) * 5, .22, 0, Dust.R.nextInt(3) == 0 ? 0x9BD94E : Dust.R.nextBoolean() ? 0xF6C3CE : 0xFFFFFF, 1, .7, .9, .5, 3);
        }
        // Then blossom on the wind for a while, wherever we are.
        else if (far > d && Dust.R.nextFloat() < dt * 14) Dust.mote("petal", s.x + Dust.off(12), s.y + 2 + Dust.R.nextDouble() * 5, s.z + Dust.off(12), 1.2, -.5, .6, .18, 0, Dust.R.nextBoolean() ? 0xF6C3CE : 0xFFFFFF, 1, .2, .3, 0, 5);
    }
}
