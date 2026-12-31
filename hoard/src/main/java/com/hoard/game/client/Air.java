package com.hoard.game.client;

import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.util.Random;

/**
 * What a place sounds like when nobody is doing anything: now and then one small thing alive, somewhere round us, and the fire, the brook and the
 * waterfall that are really there. {@link Music} lays the bed under all this.
 */
final class Air {
    private static final Random R = new Random();
    private static final Spot[] SPOTS = {new Spot("fire", 13, .9f), new Spot("river", 15, .8f), new Spot("fall", 34, 1)};
    private static int next = 100, hushed;
    /** Whether the spring has been let go: then there are birds. */
    static boolean spring;

    private Air() {
    }

    /** region as {@link Music} has it, or null for somewhere that is not ours. */
    static void tick(String region, boolean roofed, boolean danger, float loud) {
        int now = Client.ticks();
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        // Everything that sings stops when steel is out, and does not begin again at once.
        if (danger) hushed = now + 260;
        if (region != null && e != null && now >= next) {
            next = now + gap(region);
            if (now >= hushed) alive(region, e, roofed);
        }
        for (Spot s : SPOTS) s.tick(region == null ? null : e, loud);
        rush(region == null ? null : e);
    }

    private static Rush rush;
    private static double lastX, lastY, lastZ;
    private static float quick;

    /** The air going past our own ears, by how fast we go through it: a gallop is a breath of it, a dive is nothing else. */
    private static void rush(Entity e) {
        double v = e == null ? 0 : Math.sqrt(e.getDistanceSq(lastX, lastY, lastZ)) * 20;
        if (e != null) {
            lastX = e.posX;
            lastY = e.posY;
            lastZ = e.posZ;
        }
        if (v > 90) v = 0; // carried there, not gone there
        quick += ((float) Math.max(0, Math.min(1, (v - 11) / 27)) - quick) * .14f;
        if (quick > .02f && (rush == null || rush.gone()) && Noises.known("near.wind")) Minecraft.getMinecraft().getSoundHandler().playSound(rush = new Rush());
    }

    private static final class Rush extends MovingSound {
        private final int began = Client.ticks();
        private int still;

        Rush() {
            super(new ResourceLocation(Hoard.ID, "near.wind"));
            repeat = true;
            repeatDelay = 0;
            attenuationType = AttenuationType.NONE;
            volume = .002f;
        }

        boolean gone() {
            return donePlaying || Client.ticks() - began > 40 && !Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(this);
        }

        @Override
        public void update() {
            volume = Math.max(.001f, quick * (1.25f - .25f * quick));
            pitch = .7f + .55f * quick;
            still = quick < .02f ? still + 1 : 0;
            if (still > 60 || rush != this) donePlaying = true;
        }
    }

    private static int gap(String region) {
        // seldom in the marsh and under the ground, often in a street
        double most = region.equals("marsh") ? 22 : region.equals("cathedral") || region.equals("cave") ? 13 : region.equals("mountain") ? 24 : region.equals("town") ? 9 : 14;
        return (int) (20 * most * (.35 + R.nextDouble()));
    }

    private static void alive(String region, Entity e, boolean roofed) {
        String name = "life." + (spring && (region.equals("vale") || region.equals("wood")) ? "spring" : region);
        boolean deep = region.equals("cave") || region.equals("cathedral");
        double way = R.nextDouble() * Math.PI * 2, far = 5 + R.nextDouble() * 5;
        // How far off it is was put into the sound when it was made; here it is only given a side to come from.
        Noises.at(name, e.posX + Math.cos(way) * far, e.posY + 2 + R.nextDouble() * 4, e.posZ + Math.sin(way) * far, (roofed && !deep ? .3f : .75f) * (.6f + .4f * R.nextFloat()), .95f + R.nextFloat() * .1f);
    }

    /** The nearest of something that goes on sounding. Looked for a few cells at a time, so that it costs nothing. */
    private static final class Spot {
        final String name;
        final int reach;
        final float loud;
        boolean found;
        double x, y, z, near;
        Hum hum;
        int began;

        Spot(String name, int reach, float loud) {
            this.name = name;
            this.reach = reach;
            this.loud = loud;
        }

        void tick(Entity e, float air) {
            if (e == null) {
                found = false;
                if (hum != null && hum.v <= .01f) hum = null;
                return;
            }
            if (found) {
                near = e.getDistance(x, y, z);
                if (near > reach * 1.15 || !is((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) found = false;
            }
            int ex = MathHelper.floor_double(e.posX), ey = MathHelper.floor_double(e.posY), ez = MathHelper.floor_double(e.posZ);
            for (int i = 0; i < 70; i++) {
                // thicker near us than far off
                double q = R.nextDouble(), a = R.nextDouble() * Math.PI * 2;
                int cx = ex + (int) Math.round(Math.cos(a) * q * reach), cz = ez + (int) Math.round(Math.sin(a) * q * reach), cy = ey - 6 + R.nextInt(name.equals("fall") ? 22 : 12);
                double d = e.getDistance(cx + .5, cy + .5, cz + .5);
                if (d < reach && (!found || d < near - .7) && is(cx, cy, cz)) {
                    found = true;
                    x = cx + .5;
                    y = cy + .5;
                    z = cz + .5;
                    near = d;
                }
            }
            if (found && hum == null && Client.ticks() - began > 20 && Noises.known(name)) {
                hum = new Hum(this);
                began = Client.ticks();
                Minecraft.getMinecraft().getSoundHandler().playSound(hum);
            }
            if (hum != null) {
                hum.aim = found ? loud * (.5f + .5f * air) : 0;
                if (hum.v <= .004f && hum.aim == 0 && Client.ticks() - began > 60 || Client.ticks() - began > 60 && !Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(hum)) {
                    Minecraft.getMinecraft().getSoundHandler().stopSound(hum);
                    hum = null;
                }
            }
        }

        boolean is(int cx, int cy, int cz) {
            if (cy < 1 || cy > 254) return false;
            Vox v = at(cx, cy, cz);
            if (name.equals("fire")) return v == Vox.EMBERS;
            if (name.equals("fall")) return v == Vox.WATERFALL;
            // Running water is water between banks, above the sea and the marshes: they and the lake lie still.
            if (v != Vox.WATER || cy < 64 || at(cx, cy + 1, cz) != Vox.AIR) return false;
            return bank(cx, cy, cz, 1, 0) + bank(cx, cy, cz, -1, 0) < 11 || bank(cx, cy, cz, 0, 1) + bank(cx, cy, cz, 0, -1) < 11;
        }

        private static int bank(int cx, int cy, int cz, int dx, int dz) {
            for (int i = 1; i < 11; i++) if (at(cx + dx * i, cy, cz + dz * i).solid) return i;
            return 20;
        }

        private static Vox at(int cx, int cy, int cz) {
            return Vox.of(Hoard.land().cell(cx, cy, cz));
        }
    }

    private static final class Hum extends MovingSound {
        final Spot spot;
        double px, py, pz;
        float v = .002f, aim;

        Hum(Spot s) {
            super(new ResourceLocation(Hoard.ID, s.name));
            spot = s;
            repeat = true;
            repeatDelay = 0;
            attenuationType = AttenuationType.LINEAR;
            px = s.x;
            py = s.y;
            pz = s.z;
            place();
        }

        private void place() {
            // The game lets everything die away over sixteen steps whatever it is, so a waterfall is brought nearer along the line to it.
            Entity e = Minecraft.getMinecraft().getRenderViewEntity();
            double k = e == null ? 1 : 14.0 / Math.max(14, spot.reach);
            xPosF = (float) (e == null ? px : e.posX + (px - e.posX) * k);
            yPosF = (float) (e == null ? py : e.posY + (py - e.posY) * k);
            zPosF = (float) (e == null ? pz : e.posZ + (pz - e.posZ) * k);
            volume = v;
        }

        @Override
        public void update() {
            if (spot.hum != this) donePlaying = true;
            v += MathHelper.clamp_float(aim - v, -.03f, .03f);
            if (spot.found) {
                px += (spot.x - px) * .08;
                py += (spot.y - py) * .08;
                pz += (spot.z - pz) * .08;
            }
            place();
        }
    }
}
