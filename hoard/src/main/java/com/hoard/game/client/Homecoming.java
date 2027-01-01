package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.Lairs;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

/** What a dragon kept goes back to where it came from. How the country looks for it is in tale.Sky; this is what comes flying past while it happens. */
final class Homecoming {
    /** How long there is still blossom on the wind, in seconds. */
    private static float left;
    private static boolean passed = true;
    /** How the country stands, which is told once, and the world it was told for. */
    private static NBTTagCompound told;
    private static net.minecraft.world.World of;

    private Homecoming() {
    }

    static void register() {
        net.minecraftforge.fml.common.FMLCommonHandler.instance().bus().register(Hedges.I);
        Wire.onClient("country", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                if (t.getString("now").equals(Lairs.ALL[0])) {
                    left = 150;
                    passed = false;
                }
                told = t;
                of = Minecraft.getMinecraft().theWorld;
                know(t);
            }
        });
    }

    private static void know(NBTTagCompound t) {
        Hedges.I.know(t);
        Sunward.I.open(t.getBoolean("west"));
        Music.spring(t.getBoolean(Lairs.ALL[0]));
    }

    /** The first picture of a world wipes what was left of the last one. The news of this one may have come before it. */
    static void again(net.minecraft.world.World w) {
        if (told != null && of == w) know(told);
        else told = null;
    }

    static void clear() {
        Hedges.I.clear();
        left = 0;
        passed = true;
    }

    /** Where the edge of the spring is just now, everything lets go of its flowers at once. */
    static void set(Stage s, float dt) {
        Hedges.set(s, dt);
        if (left <= 0) return;
        left -= dt;
        double dx = s.x - s.springX, dz = s.z - s.springZ, d = Math.sqrt(dx * dx + dz * dz), far = s.springFar;
        if (!passed && far > d) {
            passed = true;
            Noises.near("spring", 1, 1.1f);
        }
        if (far > 0 && Math.abs(far - d) < 40) for (float n = dt * 120; n > Dust.R.nextFloat(); n--) {
            double a = Math.atan2(dz, dx) + Dust.off(26 / Math.max(26, d)), r = far + Dust.off(2), x = s.springX + Math.cos(a) * r, z = s.springZ + Math.sin(a) * r;
            double y = Ways.floor(Minecraft.getMinecraft().theWorld, x, s.y + 3, z, 12);
            Dust.mote(Dust.R.nextInt(3) == 0 ? "leaf" : "petal", x, y + .2 + Dust.R.nextDouble() * 2, z, Math.cos(a) * 5, 1.5 + Dust.R.nextDouble() * 3.5, Math.sin(a) * 5, .22, 0, Dust.R.nextInt(3) == 0 ? 0x9BD94E : Dust.R.nextBoolean() ? 0xF6C3CE : 0xFFFFFF, 1, .7, .9, .5, 3);
        }
        // Then blossom on the wind for a while, wherever we are.
        else if (Dust.R.nextFloat() < dt * 14) Dust.mote("petal", s.x + Dust.off(12), s.y + 2 + Dust.R.nextDouble() * 5, s.z + Dust.off(12), 1.2, -.5, .6, .18, 0, Dust.R.nextBoolean() ? 0xF6C3CE : 0xFFFFFF, 1, .2, .3, 0, 5);
    }
}
