package com.hoard.game.client;

import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What a place sounds like when nobody is doing anything: now and then one small thing alive, somewhere round us, and the fire, the brook and the
 * waterfall that are really there. {@link Music} lays the bed under all this. Far off there is one thing at a time, and only when nothing else is to
 * be heard; and each of the places off the road has a sound of its own, before which everything else keeps quiet.
 */
public final class Air {
    private static final Random R = new Random();
    private static final Spot[] SPOTS = {new Spot("fire", 13, .9f), new Spot("river", 15, .8f), new Spot("fall", 34, 1)};
    private static int next = 100, hushed;
    /** Whether the spring has been let go: then there are birds. */
    static boolean spring;

    private Air() {
    }

    // ---- what others say

    /** Nothing alive makes a sound for so long: only wind. */
    public static void still(double seconds) {
        hushed = Math.max(hushed, Client.ticks() + (int) Math.round(seconds * 20));
    }

    /** One gust goes through. Something that turns its leaves at the same moment would do well. */
    public static void gust() {
        Noises.near("gust", 1, .95f + R.nextFloat() * .1f);
        blown = Client.ticks();
    }

    /** The sound of a place off the road, "choir" or "supper", begins or stops. All but the supper and the boat go by themselves until they are told not to. */
    public static void aside(String name, boolean on) {
        Bed b = bed(name);
        if (b != null) b.on = on;
    }

    /** The same, for one that does not stay where it was marked. */
    public static void aside(String name, double x, double y, double z) {
        Bed b = bed(name);
        if (b == null) return;
        b.on = b.moved = true;
        b.x = x;
        b.y = y;
        b.z = z;
    }

    // ---- every tick

    /** region as {@link Music} has it, or null for somewhere that is not ours. music: whether any is to be heard. */
    static void tick(String region, boolean roofed, boolean danger, float loud, boolean music) {
        int now = Client.ticks();
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        if (region == null || e == null) {
            for (Spot s : SPOTS) s.tick(null, loud);
            for (Bed b : BEDS) b.tick(null, loud, false);
            rush(null, false);
            axe = 0;
            return;
        }
        if (now < hushed - 40000) hushed = now;
        // Everything that sings stops when steel is out, and does not begin again at once.
        if (danger) hushed = Math.max(hushed, now + 260);
        near = 0;
        for (Bed b : BEDS) b.tick(e, loud, danger);
        boolean quiet = now >= hushed && near < .2f;
        if (now >= next) {
            // under a tune only every other one
            next = now + gap(region) * (music ? 2 : 1);
            if (quiet) alive(region, e, roofed);
        }
        far(region, e, quiet && !roofed && !music);
        for (Spot s : SPOTS) s.tick(e, loud);
        rush(e, roofed || region.equals("cave") || region.equals("cathedral"));
    }

    /** How much of the bed of the region is to be heard: it leans a little, like all weather, thins out with height, and steps back before anything that has its own. */
    static float bed() {
        double t = Client.ticks() / 20.0;
        float lean = (float) (.88 + .12 * Math.sin(t / 7.3) * Math.sin(t / 17.9 + 1));
        return lean * (1 - .5f * high) * (1 - .55f * Math.min(1, near));
    }

    private static int asked;
    private static float surf = 1;

    /** The same on the coast, where it is the sea one hears: all of it on the beach, half as much far inland. */
    static float coast() {
        Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        int now = Client.ticks();
        if (e != null && (now - asked > 20 || now < asked)) {
            asked = now;
            surf = (float) (.45 + .55 * Math.max(0, 1 - shore(e.posX, e.posZ) / 90));
        }
        // It comes and goes with us over some seconds, as we walk.
        heard += (surf - heard) * .02f;
        return bed() * heard;
    }

    private static float heard = 1;

    /** How far it is from here to the sea, in blocks, as near as eight looks round can tell. 99 if it is further than anybody hears. */
    static double shore(double x, double z) {
        com.hoard.engine.land.Surface s = com.hoard.game.Hoard.land().surface;
        for (int far = 0; far < 96; far += 6)
            for (int k = 0; k < 8; k++) {
                int cx = (int) (x + Math.cos(k * .7854) * far), cz = (int) (z + Math.sin(k * .7854) * far);
                if (cx < 0 || cz < 0 || cx >= com.hoard.engine.land.Land.SIZE || cz >= com.hoard.engine.land.Land.SIZE) continue;
                // A beck may run as low as that, but it is not so wide.
                if (s.water(cx, cz) == com.hoard.engine.land.Land.SEA && (cx < 6 || s.water(cx - 6, cz) == com.hoard.engine.land.Land.SEA)) return far;
            }
        return 99;
    }

    // ---- a long way off

    private static int distant = 900, axe, chop, listened, blown = -10000, felled = -40000;
    private static double axeX, axeY, axeZ, wasX, wasZ;
    private static String said = "";

    /**
     * One thing at a time, and not often. The axe is the one to notice: somebody is cutting wood over there, and whenever we stand still to hear where, he
     * stops too. Who never stops to listen hears the tree come down.
     */
    private static void far(String region, Entity e, boolean quiet) {
        int now = Client.ticks();
        boolean stands = Math.hypot(e.posX - wasX, e.posZ - wasZ) < .03;
        wasX = e.posX;
        wasZ = e.posZ;
        listened = stands ? listened + 1 : 0;
        if (axe > 0) {
            double d = Math.hypot(axeX - e.posX, axeZ - e.posZ);
            if (!quiet || d > 110 || d < 24) {
                axe = 0;
                distant = now + 1600;
            } else if (listened > 14) chop = now + 50;
            else if (now >= chop) {
                chop = now + 27 + R.nextInt(6);
                if (--axe > 0) Noises.far("far.axe", axeX, axeY, axeZ, .95f, 120);
                else {
                    if (now - felled > 24000) Noises.far("far.tree", axeX, axeY, axeZ, 1, 130);
                    felled = now;
                    distant = now + 2400;
                }
            }
            return;
        }
        if (now < distant || distant > now + 40000) {
            if (distant > now + 40000) distant = now + 900;
            return;
        }
        if (!quiet) {
            distant = now + 200;
            return;
        }
        distant = now + 1100 + R.nextInt(1700);
        String[] who = region.equals("vale") ? spring ? new String[]{"geese", "axe"} : new String[]{"owl", "axe", "gust", "geese"} : region.equals("wood") ? spring ? new String[]{"axe", "gust"} : new String[]{"owl", "axe", "fox", "gust"}
                : region.equals("marsh") ? new String[]{"heron", "geese"} : region.equals("mountain") ? new String[]{"gust", "gust", "geese"} : region.equals("coast") ? new String[]{"geese", "gust"} : region.equals("town") ? new String[]{"owl"} : new String[0];
        if (who.length == 0) return;
        String w = who[R.nextInt(who.length)];
        if (w.equals(said) && who.length > 1) return; // that was the last one: then rather nothing
        said = w;
        double way = R.nextDouble() * Math.PI * 2, off = 40 + R.nextDouble() * 14, x = e.posX + Math.cos(way) * off, z = e.posZ + Math.sin(way) * off;
        if (w.equals("gust")) {
            if (now - blown > 1200) gust();
        } else if (w.equals("axe")) {
            axe = 13 + R.nextInt(7);
            chop = now;
            axeX = x;
            axeY = e.posY + 2;
            axeZ = z;
        } else Noises.far("life." + w, x, e.posY + (w.equals("geese") ? 46 : 5), z, 1, 130);
    }

    // ---- the places off the road

    private static final List<Bed> BEDS = new ArrayList<Bed>();
    private static final Map<String, Bed> BY = new HashMap<String, Bed>();
    private static float near;

    static {
        String[] who = {"oak", "door", "choir", "boat", "supper", "duel", "table", "grave"};
        int[] reach = {13, 12, 46, 34, 26, 26, 15, 44};
        for (int i = 0; i < who.length; i++) {
            Bed b = new Bed(who[i], reach[i]);
            b.on = !who[i].equals("supper") && !who[i].equals("boat");
            BEDS.add(b);
            BY.put(who[i], b);
        }
    }

    private static Bed bed(String name) {
        return BY.get(name.startsWith("aside ") ? name.substring(6) : name);
    }

    /** Goes round where it stands, over a reach of its own. */
    private static final class Bed {
        final String name;
        final int reach;
        boolean on, moved, left;
        double x, y, z;
        float v, aim;
        Tone tone;
        int began = -100;

        Bed(String name, int reach) {
            this.name = name;
            this.reach = reach;
        }

        void tick(Entity e, float loud, boolean danger) {
            int now = Client.ticks();
            aim = 0;
            if (e != null) {
                if (!moved && (now % 20 == 0 || !placed)) place(e);
                if (placed || moved) {
                    double d = e.getDistance(x, y, z);
                    // Whoever cuts that stone is not there when we come round to look, nor until we have gone away again.
                    if (name.equals("grave")) {
                        if (!left && d < 12 && v > 0) {
                            left = true;
                            Noises.far("aside.grave.stop", x, y, z, 1, 44);
                        } else if (left && d > 70) left = false;
                    }
                    if (on && !left && d < reach) aim = (float) Math.min(1, 1.15 * (1 - d / reach)) * (danger ? .4f : 1) * (.4f + .6f * loud);
                }
            }
            v += MathHelper.clamp_float(aim - v, left || !on ? -.2f : -.04f, .04f);
            near = Math.max(near, v * 1.6f);
            if (aim > 0 && tone == null && now - began > 20 && Noises.known("aside." + name)) {
                began = now;
                Minecraft.getMinecraft().getSoundHandler().playSound(tone = new Tone(this));
            } else if (tone != null && now - began > 40 && (v <= .003f && aim == 0 || !Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(tone))) {
                Minecraft.getMinecraft().getSoundHandler().stopSound(tone);
                tone = null;
            }
        }

        private boolean placed;

        private void place(Entity e) {
            double best = 1e9;
            placed = false;
            for (Places.Place p : Hoard.places().all) {
                if (!p.name.equals("aside " + name)) continue;
                double d = e.getDistanceSq(p.x, p.y, p.z);
                if (d >= best) continue;
                best = d;
                x = p.x;
                y = p.y + 1;
                z = p.z;
                placed = true;
            }
        }
    }

    private static final class Tone extends MovingSound {
        final Bed bed;

        Tone(Bed b) {
            super(new ResourceLocation(Hoard.ID, "aside." + b.name));
            bed = b;
            repeat = true;
            repeatDelay = 0;
            attenuationType = AttenuationType.NONE;
            volume = .002f;
            put();
        }

        /** Always the same way off, in the right direction: how faint it is we say ourselves. Close by it is all round us, not in one ear. */
        private void put() {
            Entity e = Minecraft.getMinecraft().getRenderViewEntity();
            if (e == null) return;
            double dx = bed.x - e.posX, dy = bed.y - e.posY - e.getEyeHeight(), dz = bed.z - e.posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz), k = 40 / Math.max(.5, d), up = Math.max(0, 3 - d) * 25;
            xPosF = (float) (e.posX + dx * k);
            yPosF = (float) (e.posY + e.getEyeHeight() + dy * k + up);
            zPosF = (float) (e.posZ + dz * k);
        }

        @Override
        public void update() {
            if (bed.tone != this) donePlaying = true;
            volume = Math.max(.001f, bed.v * Music.under());
            put();
        }
    }

    // ---- wind

    private static Rush rush;
    private static double lastX, lastY, lastZ;
    private static float quick, high;

    /** The air going past our own ears, by how fast we go through it: a gallop is a breath of it, a dive is nothing else. And on a height some of it comes past by itself. */
    private static void rush(Entity e, boolean roofed) {
        double v = e == null ? 0 : Math.sqrt(e.getDistanceSq(lastX, lastY, lastZ)) * 20;
        if (e != null) {
            lastX = e.posX;
            lastY = e.posY;
            lastZ = e.posZ;
        }
        if (v > 90) v = 0; // carried there, not gone there
        double t = Client.ticks() / 20.0, up = e == null || roofed ? 0 : MathHelper.clamp_double((e.posY - 92) / 60, 0, 1);
        high += ((float) up - high) * .02f;
        // it comes in long pushes that are never the same twice
        lull = (float) (high * (.13 + .1 * Math.sin(t / 3.1) * Math.sin(t / 7.7 + 2) + .05 * Math.sin(t / 1.3 + Math.sin(t / 5))));
        quick += ((float) Math.max(0, Math.min(1, (v - 11) / 27)) - quick) * .14f;
        if (blow() > .02f && (rush == null || rush.gone()) && Noises.known("near.wind")) Minecraft.getMinecraft().getSoundHandler().playSound(rush = new Rush());
    }

    private static float lull;

    private static float blow() {
        return Math.max(quick, lull);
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
            float q = blow();
            volume = Math.max(.001f, q * (1.25f - .25f * q));
            pitch = .7f + .55f * q;
            still = q < .02f ? still + 1 : 0;
            if (still > 60 || rush != this) donePlaying = true;
        }
    }

    private static int gap(String region) {
        // seldom in the marsh and under the ground, often in a street
        double most = region.equals("marsh") ? 22 : region.equals("cathedral") || region.equals("cave") ? 13 : region.equals("mountain") ? 24 : region.equals("town") ? 9 : 14;
        return (int) (20 * most * (.35 + R.nextDouble()));
    }

    private static void alive(String region, Entity e, boolean roofed) {
        if (region.equals("feast")) return;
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
                hum.aim = found ? loud * (.5f + .5f * air) * Music.under() : 0;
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
