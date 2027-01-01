package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Vox;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Locks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What stands along the lines of {@link Locks}, and will not let us by. When the dragon that keeps it there is gone it goes as well, and leaves something behind. */
public final class Hedges {
    static final Hedges I = new Hedges();
    private static final int KINDS = 7;
    private static final double FAR = 120, GONE = 6;
    private static final String[] SAYS = {
            "Brambles, right across. They look like they're waiting for something. Spring, probably.",
            "They're all standing there. I said excuse me. I don't think they can.",
            "Ice. All the way along. It'd want more of a fire than I've got."};

    /** One of them, standing on the line. */
    private static final class One {
        final Stage.Actor shut, open;
        final Locks lock;
        final double x, y, z;
        final float yaw, beat;

        One(Locks lock, double x, double y, double z, float yaw, Stage.Actor shut, Stage.Actor open, float beat) {
            this.lock = lock;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.shut = shut.at(x, y, z, yaw);
            this.open = open == null ? null : open.at(x, y, z, yaw);
            this.beat = beat;
        }
    }

    private List<One> all;
    /** Seconds since it opened; below 0 while it is shut. Nobody has told us yet: open. */
    private final float[] since = {99, 99, 99};
    private final boolean[] in = new boolean[3];
    private double lastX, lastZ;
    private boolean fresh = true;
    /** How long it may still stand there, open already, until we are shown how it goes. */
    private float waits, alone;
    private int quiet;

    private Hedges() {
    }

    void clear() {
        for (int i = 0; i < 3; i++) since[i] = 99;
        fresh = true;
        quiet = 0;
        waits = 0;
    }

    /** What the country has back. */
    void know(NBTTagCompound t) {
        for (Locks l : Locks.values()) {
            int i = l.ordinal();
            if (!t.getBoolean(l.dragon)) since[i] = -1;
            else if (since[i] < 0) {
                boolean now = t.getString("now").equals(l.dragon);
                since[i] = now ? 0 : 99;
                if (now) {
                    waits = 60;
                    alone = 0;
                }
            }
        }
    }

    public static boolean shut(Locks l) {
        return I.since[l.ordinal()] < 0;
    }

    /** It goes now: whoever wants to show it to us has his eye on it only from here on. */
    public static void goes(Locks l) {
        if (I.since[l.ordinal()] >= 0) I.since[l.ordinal()] = 0;
        I.waits = 0;
    }

    /** The top of the ground or the water there, as it was made. */
    public static int top(double x, double z) {
        return ground(Hoard.land(), (int) x, (int) z);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void walk(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        if (quiet > 0) quiet--;
        // Set down somewhere else altogether: whatever is there, we are in it or not.
        boolean moved = fresh || Math.abs(p.posX - lastX) + Math.abs(p.posZ - lastZ) > 12;
        fresh = false;
        for (Locks l : Locks.values()) {
            int i = l.ordinal();
            if (moved || in[i] || !shut(l)) {
                in[i] = l.in(p.posX, p.posZ);
                continue;
            }
            double[] to = l.hold(p.posX, p.posZ);
            double dx = to[0] - p.posX, dz = to[1] - p.posZ;
            if (dx * dx + dz * dz < 1e-8) continue;
            // Sideways only: Minecraft would think we had left the ground.
            boolean stood = p.onGround;
            p.moveEntity(dx, 0, dz);
            p.onGround = stood;
            if (l.in(p.posX, p.posZ)) p.setPosition(lastX, p.posY, lastZ);
            // What goes along it we keep.
            double d = Math.sqrt(dx * dx + dz * dz), into = (p.motionX * dx + p.motionZ * dz) / d;
            if (into < 0) {
                p.motionX -= into * dx / d;
                p.motionZ -= into * dz / d;
            }
            if (quiet == 0 && (p.movementInput.moveForward != 0 || p.movementInput.moveStrafe != 0)) {
                quiet = 900;
                Glass.say(SAYS[i]);
                Noises.near(i == 0 ? "arm.briar.hit" : i == 1 ? "arm.snuffer.breath" : "arm.floe.freeze", .5f, .8f);
            }
        }
        // The country ends where the map does, and there is nothing to stand on behind it. Only out at the sun there is: she lives beyond the edge.
        boolean inside = !Sunward.there() && p.posX > -20;
        double wx = Math.max(EDGE, Math.min(Land.SIZE - EDGE, p.posX)), wz = Math.max(EDGE, Math.min(Land.SIZE - EDGE, p.posZ));
        if (inside && (wx != p.posX || wz != p.posZ)) {
            boolean stood = p.onGround;
            p.moveEntity(wx - p.posX, 0, wz - p.posZ);
            p.onGround = stood;
            if (p.posX < 3 || p.posZ < 3 || p.posX > Land.SIZE - 3 || p.posZ > Land.SIZE - 3) p.setPosition(lastX, p.posY, lastZ);
            if (wx != p.posX) p.motionX = 0;
            if (wz != p.posZ) p.motionZ = 0;
            edge();
        }
        lastX = p.posX;
        lastZ = p.posZ;
    }

    private static final double EDGE = Land.EDGE;

    /** Somebody would like to go on over the end of the country. Once in a while it is said why not. */
    static void edge() {
        if (I.quiet > 0) return;
        I.quiet = 900;
        Glass.say("It goes on and on out there. I told Ma I'd stay where there's a road.");
    }

    static void set(Stage s, float dt) {
        I.show(s, dt);
    }

    private void show(Stage s, float dt) {
        boolean any = false;
        // Nobody looking: then it goes by itself.
        alone = com.hoard.game.client.ui.Hold.on() ? 0 : alone + dt;
        waits = alone > 2 ? 0 : waits - dt;
        for (int i = 0; i < 3; i++) {
            if (since[i] > 0 || since[i] == 0 && waits <= 0) since[i] = Math.min(99, since[i] + dt);
            any |= since[i] < 99 || i == 0;
        }
        if (!any) return;
        if (all == null) all = make();
        for (One o : all) {
            double dx = o.x - s.x, dz = o.z - s.z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > FAR) continue;
            // They come out of the distance a few pixels at a time.
            float far = (float) Math.max(0, (d - FAR + 25) / 25), t = since[o.lock.ordinal()], left = t < 0 ? 0 : (float) Math.max(0, Math.min(1, (t - o.beat * 2) / (GONE - 2)));
            // Where two lines run on top of each other only the ice is seen, until it has gone.
            if (o.lock != Locks.ICE && o.x < 262 && (Math.abs(o.z - 318) < 2 || Math.abs(o.z - 735) < 2)) {
                float ice = since[Locks.ICE.ordinal()];
                far = Math.max(far, 1 - Math.max(0, Math.min(1, ice / (float) GONE)));
                if (far >= 1) continue;
            }
            if (left < 1) {
                o.shut.gone = Math.max(far, left);
                if (o.lock == Locks.DEAD) {
                    // They look up when somebody comes, and round at them; and they are only just there.
                    float near = (float) Math.max(0, Math.min(1, (14 - d) / 7)), look = (float) Math.toDegrees(Math.atan2(-(s.x - o.x), s.z - o.z));
                    float sway = (float) Math.sin(s.time * .7 + o.beat * 20) * 2;
                    o.shut.yaw = o.yaw + sway + turned(look - o.yaw) * near;
                    o.shut.y = o.y + Math.sin(s.time * .9 + o.beat * 31) * .04 + left * 9;
                    o.shut.gone = Math.max(o.shut.gone, .34f - .12f * near);
                    o.shut.rim = .25f;
                    o.shut.flashRed = .55f;
                    o.shut.flashGreen = .8f;
                    o.shut.flashBlue = 1;
                    o.shut.flash = .12f;
                }
                s.actors.add(o.shut);
                if (left > 0 && Dust.R.nextFloat() < dt * 10)
                    Dust.mote(o.lock == Locks.BRAMBLES ? "petal" : "spark", o.x + Dust.off(2), o.y + 1 + Dust.R.nextDouble() * 2.5, o.z + Dust.off(2), Dust.off(1), o.lock == Locks.DEAD ? 3 : 1, Dust.off(1), .2, 0, o.lock == Locks.ICE ? 0xBFE6F5 : o.lock == Locks.DEAD ? 0xD8EEFF : 0xF6C3CE, 1, .4, .3, .3, 3);
            }
            if (o.open != null && left > 0) {
                o.open.gone = Math.max(far, 1 - left);
                s.actors.add(o.open);
            }
        }
    }

    private static float turned(float a) {
        a %= 360;
        return a > 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    // ---- where

    private static List<One> make() {
        List<One> all = new ArrayList<One>();
        LandFile land = Hoard.land();
        Pose[][] shut = new Pose[3][KINDS];
        Pose[] open = new Pose[KINDS];
        for (int i = 0; i < KINDS; i++) {
            for (Locks l : Locks.values()) shut[l.ordinal()][i] = new Pose(l == Locks.BRAMBLES ? brambles(i, false) : l == Locks.DEAD ? dead(i) : ice(i)).clear().settle();
            open[i] = new Pose(brambles(i, true)).clear().settle();
        }
        for (Locks l : Locks.values()) {
            Random r = new Random(77 + l.ordinal());
            double over = 0;
            for (int i = 0, n = l.corners(); i < n; i++) {
                double ax = l.x(i), az = l.z(i), dx = l.x(i + 1) - ax, dz = l.z(i + 1) - az, d = Math.sqrt(dx * dx + dz * dz);
                // Each thing touches the next, however big the two are.
                float next = .68f + r.nextFloat() * r.nextFloat() * .95f;
                for (double k = over, step; k < d; k += step) {
                    float size = l == Locks.DEAD ? .92f + r.nextFloat() * .18f : next;
                    if (l != Locks.DEAD) next = .68f + r.nextFloat() * r.nextFloat() * .95f;
                    step = l == Locks.DEAD ? 1.5 : 1.45 * (size + next);
                    double off = l == Locks.DEAD ? r.nextDouble() * 2.4 - 1.2 : r.nextDouble() * 1.2 - .6, x = ax + dx / d * k - dz / d * off, z = az + dz / d * k + dx / d * off;
                    int kind = r.nextInt(KINDS);
                    float beat = r.nextFloat(), yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) + r.nextFloat() * 24 - 12 + (l == Locks.BRAMBLES && r.nextBoolean() ? 180 : 0);
                    if (x < 2 || z < 2 || x > Land.SIZE - 3 || z > Land.SIZE - 3) continue;
                    int y = ground(land, (int) x, (int) z);
                    // Out at sea there is nothing for it to grow out of.
                    if (y <= Land.SEA && Vox.of(land.cell((int) x, y - 1, (int) z)).look == Vox.Look.WATER && l != Locks.ICE && (x < 240 || z > 990)) continue;
                    // It is longer than a block: on a step it grows out of the lower side, and in a river out of the bed.
                    double stands = y;
                    if (l != Locks.DEAD) {
                        for (int q = -1; q <= 1; q += 2) {
                            int bx = (int) Math.max(2, Math.min(Land.SIZE - 3, x + dx / d * 1.3 * size * q)), bz = (int) Math.max(2, Math.min(Land.SIZE - 3, z + dz / d * 1.3 * size * q));
                            stands = Math.max(y - 2, Math.min(stands, ground(land, bx, bz)));
                        }
                        if (l == Locks.BRAMBLES && Vox.of(land.cell((int) x, y - 1, (int) z)).look == Vox.Look.WATER) stands -= .7;
                    }
                    Stage.Actor a = new Stage.Actor(shut[l.ordinal()][kind]), b = l == Locks.BRAMBLES && r.nextInt(3) > 0 ? new Stage.Actor(open[kind]) : null;
                    a.scale = size;
                    if (l == Locks.ICE) a.pitch = r.nextFloat() * 16 - 8;
                    a.near = 1.1f;
                    if (b != null) b.scale = size;
                    all.add(new One(l, x, stands, z, yaw, a, b, beat));
                }
                over = 0;
            }
        }
        return all;
    }

    /** The top of the ground or the water, under whatever grows on it. */
    private static int ground(LandFile land, int x, int z) {
        for (int y = Land.HEIGHT - 2; y > 1; y--) {
            Vox v = Vox.of(land.cell(x, y, z));
            if (v.look == Vox.Look.WATER) return y + 1;
            String n = v.name();
            if (v.solid && v.look == Vox.Look.SOLID && !n.endsWith("BARK") && !n.contains("WOOD") && !n.startsWith("FALLEN") && !n.startsWith("OAK_")) return y + 1;
        }
        return Land.SEA;
    }

    // ---- what they look like, sixteen pixels to a block

    /** Canes as thick as an arm that come up, go over and come down again a yard further on, through one another. */
    private static Model brambles(int kind, boolean open) {
        Model m = new Model((open ? "blossom" : "brambles") + kind, 16);
        Model.Bone b = m.root("root", 0, 0, 0);
        Random r = new Random(500 + kind);
        Coat[] cane = open ? new Coat[]{Coat.shaft(Coat.ramp(0x5E7A3A)), Coat.shaft(Coat.ramp(0x6B6A3C))} : new Coat[]{Coat.shaft(Coat.ramp(0x4A3040)), Coat.shaft(Coat.ramp(0x5B3A34)), Coat.shaft(Coat.ramp(0x3A2C38))};
        Coat thorn = Coat.flat(Coat.ramp(0xA8886A)), old = Coat.fur(Coat.ramp(0x7A3324)), dry = Coat.fur(Coat.ramp(0x96512A)), leaf = Coat.fur(Coat.ramp(0x5E9440)), rose = Coat.flat(Coat.ramp(0xF0B4C4, 1.05)), white = Coat.flat(Coat.ramp(0xF6ECDC)), hip = Coat.flat(Coat.ramp(0xB0322E));
        if (!open) {
            // What has grown up through the canes and died there: a low dark heap with holes in it, higher in one place than another.
            double top = r.nextDouble() * 40 - 20;
            for (int i = 0; i < 46; i++) {
                double x = r.nextDouble() * 54 - 27, z = r.nextDouble() * 22 - 11, hump = Math.max(0, 1 - Math.abs(x - top) / 26);
                int k = 2 + r.nextInt(5);
                b.box(x - k / 2.0, r.nextDouble() * (7 + 20 * hump) - 2, z - k / 2.0, k, 1 + r.nextInt(3), 2 + r.nextInt(5), r.nextInt(50) - 25, r.nextInt(90), r.nextInt(50) - 25, r.nextInt(4) == 0 ? dry : r.nextInt(3) == 0 ? old : old.shade(-1));
            }
        }
        int canes = open ? 5 : 15;
        for (int c = 0; c < canes; c++) {
            double x = r.nextDouble() * 56 - 28, z = r.nextDouble() * 26 - 13, a = (r.nextBoolean() ? 0 : Math.PI) + (r.nextDouble() - .5) * 1.5, y = -3;
            double wide = open ? 18 + r.nextDouble() * 14 : 12 + r.nextDouble() * r.nextDouble() * 70, high = open ? 8 + r.nextDouble() * 9 : 16 + r.nextDouble() * r.nextDouble() * 62;
            // Few of them come all the way down again; the rest are still looking for something to hold.
            double ends = r.nextInt(3) == 0 ? 1 : .45 + r.nextDouble() * .4, lop = .55 + r.nextDouble() * .8, wave = r.nextDouble() * 6, twist = (r.nextDouble() - .5) * 1.8;
            int thick = open ? 2 : c < 4 ? 4 : c < 9 ? 3 : 2, steps = open ? 5 : 9;
            Coat coat = cane[c % cane.length];
            double px = x, py = y, pz = z;
            for (int i = 1; i <= steps; i++) {
                double t = i / (double) steps * ends, b0 = a + twist * t, nx = x + Math.cos(b0) * wide * t + Math.sin(t * 9 + wave) * 2, nz = z + Math.sin(b0) * wide * t + Math.sin(t * 7 + c) * 2.4, ny = y + Math.sin(Math.pow(Math.min(1, t * 1.05), lop) * Math.PI) * high + Math.sin(t * 13 + wave) * 1.5;
                double dx = nx - px, dy = ny - py, dz = nz - pz, long_ = Math.sqrt(dx * dx + dy * dy + dz * dz);
                int len = (int) Math.ceil(long_) + 1;
                double flat = Math.sqrt(dx * dx + dz * dz), mx = (px + nx) / 2, my = (py + ny) / 2, mz = (pz + nz) / 2, yaw = Math.toDegrees(Math.atan2(dx, dz)), pitch = -Math.toDegrees(Math.atan2(dy, flat));
                int w = Math.max(1, t > .7 ? thick - 1 : thick);
                b.box(mx - w / 2.0, my - w / 2.0, mz - len / 2.0, w, w, len, pitch, yaw, 0, coat);
                if (!open && i % 2 == c % 2) b.box(mx - .5, my + w / 2.0 - 1, mz - .5, 1, 4, 1, r.nextInt(50) - 25, 0, r.nextInt(50) - 25, thorn).box(mx - .5 + w / 2.0, my - 1, mz - .5, 3, 1, 1, 0, r.nextInt(60), 20, thorn);
                // Leaves in handfuls, turned whichever way they like; none of them as big as a hat.
                for (int q = open ? 1 : r.nextInt(3); q > 0; q--) {
                    int k = open ? 4 + r.nextInt(3) : 2 + r.nextInt(3);
                    b.box(mx - k / 2.0 + r.nextInt(5) - 2, my - 1 + r.nextInt(3), mz - k / 2.0 + r.nextInt(5) - 2, k, open ? 2 : 1, k - r.nextInt(2), r.nextInt(70) - 35, r.nextInt(90), r.nextInt(70) - 35, open ? leaf : r.nextInt(3) == 0 ? dry : old);
                }
                if (open && r.nextInt(3) > 0) b.box(mx - 1.5, my + 2, mz - 1.5, 3, 2, 3, r.nextInt(30), r.nextInt(90), 0, r.nextInt(3) == 0 ? white : rose);
                else if (!open && r.nextInt(6) == 0) b.box(mx - 1, my - 3, mz - 1, 2, 2, 2, hip);
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        return m.done();
    }

    /** Somebody who cannot go on: a long hood, a long coat with nothing under it, and sometimes what they had with them. */
    private static Model dead(int kind) {
        Model m = new Model("waiting" + kind, 16);
        Model.Bone b = m.root("root", 0, 0, 0);
        int[] tones = {0x7D93AE, 0x8EA3B6, 0x6F86A6, 0x93A0B8};
        Coat cloth = Coat.cloth(Coat.ramp(tones[kind % 4])), dark = Coat.flat(Coat.ramp(0x1A2233)), edge = Coat.cloth(Coat.ramp(0xB9CBDA)), wood = Coat.wood(Coat.ramp(0x6A7486));
        Paint eye = Coat.glow(0xCFEFFF, 220);
        int tall = new int[]{0, 2, -6, 1, 3, -1, 0}[kind];
        // The hem does not reach the ground, and is not all the same length.
        for (int i = 0; i < 5; i++) b.box(-5 + i * 2, 3 + (i * 7 + kind * 3) % 4, -3, 2, 6, 6, cloth.shade(-1));
        b.box(-5, 7, -3, 10, 9 + tall, 6, cloth).box(-4.5, 15 + tall, -2.5, 9, 6, 5, cloth).box(-5.5, 19 + tall, -3, 11, 3, 6, edge);
        b.box(-6.5, 9 + tall, -2.5, 2, 12, 4, 0, 0, -5, cloth).box(4.5, 9 + tall, -2.5, 2, 12, 4, 0, 0, 5, cloth);
        b.box(-4, 22 + tall, -4, 8, 8, 8, cloth).box(-3, 30 + tall, -2, 6, 2, 6, cloth).box(-2, 29 + tall, 3, 4, 3, 3, cloth).box(-3, 23 + tall, -4.3, 6, 6, 1, dark);
        b.box(-2, 26 + tall, -4.5, 1, 1, 1, eye).box(1, 26 + tall, -4.5, 1, 1, 1, eye);
        if (kind == 1) b.box(-8, 2, -4, 1, 34, 1, 0, 0, 4, wood).box(-9.5, 33, -4.5, 4, 2, 2, wood);
        if (kind == 2) b.box(-3, 9, -5, 6, 4, 3, wood);
        if (kind == 3) b.box(-9, 6, -3, 4, 6, 4, wood).box(-7.5, 12, -1.5, 1, 4, 1, wood);
        return m.done();
    }

    /** Frost that has come up out of the ground in spears, all of them leaning away from the west. */
    private static Model ice(int kind) {
        Model m = new Model("spears" + kind, 16);
        Model.Bone b = m.root("root", 0, 0, 0);
        Random r = new Random(900 + kind);
        int[] deep = Coat.ramp(0x7FB2CC), pale = Coat.ramp(0xBFE0EA);
        // Clear at the heart, white where it has split, and lighter towards the point.
        for (int i = 0; i < 12; i++) {
            double x = r.nextDouble() * 54 - 27, z = r.nextDouble() * 20 - 10, lean = (r.nextDouble() - .5) * 24, tip = 14 + r.nextDouble() * 26;
            int tall = 1 + kind % 4, high = (i < tall ? 30 + r.nextInt(44) : 12 + r.nextInt(20)), wide = (i < tall ? 7 + r.nextInt(6) : 3 + r.nextInt(4)), split = r.nextInt(7);
            Paint p = (f, px, py, pz, u, v, w, h) -> {
                int k = Coat.pick(px + split + (py >> 2), py >> 3, pz, 9) == 0 ? 6 : 2 + (py * 3 / Math.max(1, high)) + (Coat.pick(px >> 1, py >> 2, pz >> 1, 4) == 0 ? 1 : 0) + (f == Coat.UP ? 1 : 0);
                return 0xFF000000 | (k > 3 ? pale : deep)[Math.max(0, Math.min(6, k))] & 0xFFFFFF;
            };
            double turn = r.nextInt(90), s = Math.sin(Math.toRadians(lean)), q = Math.sin(Math.toRadians(tip));
            b.box(x - wide / 2.0, -4, z - wide / 2.0, wide, high * 2 / 3, wide, tip, turn * 0, lean, p);
            double half = high / 3.0, up = high * 2 / 3.0;
            b.box(x - s * up * .78 - wide * .35, half + up * .42, z + q * up * .78 - wide * .35, Math.max(1, wide * 7 / 10), high / 3, Math.max(1, wide * 7 / 10), tip, 0, lean, p);
            b.box(x - s * up * 1.18 - wide * .18, half + up * .8, z + q * up * 1.18 - wide * .18, Math.max(1, wide * 4 / 10), high / 4, Math.max(1, wide * 4 / 10), tip, 0, lean, p);
        }
        Coat rime = Coat.fur(Coat.ramp(0xD6E6EA));
        for (int i = 0; i < 9; i++) b.box(r.nextInt(54) - 29, -1, r.nextInt(26) - 15, 5 + r.nextInt(7), 2 + r.nextInt(2), 4 + r.nextInt(6), rime);
        return m.done();
    }
}
