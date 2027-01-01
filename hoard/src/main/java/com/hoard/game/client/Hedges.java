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
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What stands along the lines of {@link Locks}, and will not let us by. When somebody has a right to go through it goes, each in its own way. */
public final class Hedges {
    static final Hedges I = new Hedges();
    private static final int KINDS = 7;
    private static final double FAR = 120, GONE = 6;
    private static final String[] SAYS = {
            "Brambles, right across. They moved when I did. Somebody doesn't want people walking in.",
            "Iron, as thick as my leg, right along the mountain. Somebody knocked that in with one hammer.",
            "It's light. It's just light, and I can't put my hand through it."};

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

    /** How the story stands. What has been open since before we looked is open; what opens now is waited with, until we are shown how it goes. */
    private void know() {
        if (com.hoard.game.client.tale.Ours.TALE.step("road") == 0) return;
        for (Locks l : Locks.values()) {
            int i = l.ordinal();
            if (!l.open(com.hoard.game.client.tale.Ours.TALE)) since[i] = -1;
            else if (since[i] < 0) {
                since[i] = 0;
                waits = 60;
                alone = 0;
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
                Noises.near(i == 0 ? "arm.briar.hit" : i == 1 ? "arm.gatekeeper.hit" : "arm.snuffer.breath", .5f, .8f);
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
        know();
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
            // Where two lines run on top of each other only the light is seen, until it has gone.
            if (o.lock != Locks.LIGHT && o.x < 262 && (Math.abs(o.z - 318) < 2 || Math.abs(o.z - 735) < 2)) {
                float lit = since[Locks.LIGHT.ordinal()];
                far = Math.max(far, 1 - Math.max(0, Math.min(1, lit / (float) GONE)));
                if (far >= 1) continue;
            }
            if (left < 1) {
                o.shut.gone = Math.max(far, left);
                if (o.lock == Locks.IRON) {
                    // Drawn down by somebody who is a good deal stronger than we are, one jerk at a time.
                    float k = left * 7, step = (float) Math.floor(k), go = Math.min(1, (k - step) * 2.6f);
                    o.shut.gone = far;
                    o.shut.y = o.y - Math.min(1, (step + go * go) / 7) * 5.4;
                } else if (o.lock == Locks.LIGHT) {
                    // It is only light: one can see through it, and it is never quite still.
                    o.shut.gone = Math.max(o.shut.gone, .42f + .1f * (float) Math.sin(s.time * .8 + o.beat * 17) + .5f * left);
                    o.shut.y = o.y + left * 3;
                }
                s.actors.add(o.shut);
                if (left > 0 && Dust.R.nextFloat() < dt * 10)
                    Dust.mote(o.lock == Locks.BRAMBLES ? "petal" : "spark", o.x + Dust.off(2), o.y + 1 + Dust.R.nextDouble() * 2.5, o.z + Dust.off(2), Dust.off(1), 1, Dust.off(1), .2, 0, o.lock == Locks.LIGHT ? 0xFFDF90 : o.lock == Locks.IRON ? 0xFFA050 : 0xF6C3CE, 1, .4, .3, .3, 3);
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
            for (Locks l : Locks.values()) shut[l.ordinal()][i] = new Pose(l == Locks.BRAMBLES ? brambles(i, false) : l == Locks.IRON ? iron(i) : light(i)).clear().settle();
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
                    float size = l == Locks.IRON ? .94f + r.nextFloat() * .2f : next;
                    if (l != Locks.IRON) next = .68f + r.nextFloat() * r.nextFloat() * .95f;
                    step = l == Locks.IRON ? 2.9 : 1.45 * (size + next);
                    double off = l == Locks.IRON ? r.nextDouble() * .5 - .25 : r.nextDouble() * 1.2 - .6, x = ax + dx / d * k - dz / d * off, z = az + dz / d * k + dx / d * off;
                    int kind = r.nextInt(KINDS);
                    float beat = r.nextFloat(), yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) + r.nextFloat() * 24 - 12 - (l == Locks.IRON ? 9 : 0) + (l == Locks.BRAMBLES && r.nextBoolean() ? 180 : 0);
                    if (x < 2 || z < 2 || x > Land.SIZE - 3 || z > Land.SIZE - 3) continue;
                    int y = ground(land, (int) x, (int) z);
                    // Out at sea there is nothing for it to grow out of.
                    if (y <= Land.SEA && Vox.of(land.cell((int) x, y - 1, (int) z)).look == Vox.Look.WATER && l != Locks.LIGHT && (x < 240 || z > 990)) continue;
                    // It is longer than a block: on a step it grows out of the lower side, and in a river out of the bed.
                    double stands = y;
                    if (l != null) {
                        for (int q = -1; q <= 1; q += 2) {
                            int bx = (int) Math.max(2, Math.min(Land.SIZE - 3, x + dx / d * 1.3 * size * q)), bz = (int) Math.max(2, Math.min(Land.SIZE - 3, z + dz / d * 1.3 * size * q));
                            stands = Math.max(y - 2, Math.min(stands, ground(land, bx, bz)));
                        }
                        if (l == Locks.BRAMBLES && Vox.of(land.cell((int) x, y - 1, (int) z)).look == Vox.Look.WATER) stands -= .7;
                    }
                    Stage.Actor a = new Stage.Actor(shut[l.ordinal()][kind]), b = l == Locks.BRAMBLES && r.nextInt(3) > 0 ? new Stage.Actor(open[kind]) : null;
                    a.scale = size;
                    if (l == Locks.IRON) a.pitch = r.nextFloat() * 8 - 4;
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

    /** Three stakes of black iron as thick as a leg, knocked into the mountain with one hammer, and a chain as long as it needs to be. */
    private static Model iron(int kind) {
        Model m = new Model("stakes" + kind, 16);
        Model.Bone b = m.root("root", 0, 0, 0);
        Random r = new Random(300 + kind);
        Coat black = Coat.plate(Coat.ramp(0x3A3740)), worn = Coat.plate(Coat.ramp(0x55505A)), rust = Coat.plate(Coat.ramp(0x6E3A26)), snow = Coat.fur(Coat.ramp(0xD6E0E6)), bone = Coat.wood(Coat.ramp(0xCDC4B0)), red = Coat.cloth(Coat.ramp(0xB8432A));
        for (int i = -1; i <= 1; i++) {
            double x = i * 15 + r.nextInt(5) - 2, lean = r.nextInt(13) - 6, tip = r.nextInt(9) - 4, s = Math.sin(Math.toRadians(lean));
            int high = 46 + r.nextInt(20);
            b.box(x - 2.5, -8, -2.5, 5, high, 5, tip, 0, lean, i == kind % 3 - 1 ? rust : black);
            // Drawn out to a point by hand, and mushroomed over below it where it was struck.
            b.box(x - s * (high - 8) * 1.0 - 3.5, high - 11, -3.5, 7, 3, 7, tip, 0, lean, worn);
            b.box(x - s * (high - 4) - 1.5, high - 8, -1.5, 3, 9, 3, tip, 0, lean, worn);
            b.box(x - 4 + r.nextInt(3), -2, -4, 8, 3 + r.nextInt(3), 8, 0, r.nextInt(40), 0, snow);
        }
        // The chain sags from one to the next, every other link on its edge.
        for (int c = 0; c < 2; c++) for (int i = 0; i < 13; i++) {
            double x = -24 + i * 4, k = (x / 15 + 9) % 1, y = 32 - c * 13 - Math.sin(k * Math.PI) * 5;
            if (i % 2 == 0) b.box(x, y, -3.6 - c, 5, 3, 1, black);
            else b.box(x, y + 1, -4.6 - c, 5, 1, 3, worn);
        }
        if (kind % 3 == 0) {
            // His hammer, so that nobody need ask whose it is.
            b.box(-7, 33, -5.4, 14, 15, 1, 0, 0, kind - 3, black).box(-4.5, 42, -6.2, 9, 4, 1, 0, 0, kind - 3, bone).box(-1, 35, -6.2, 2, 8, 1, 0, 0, kind - 3, bone).box(-7, 29, -5.2, 14, 4, 1, 0, 0, kind - 3, red);
        }
        return m.done();
    }

    /** Evening that has been poured out and has stood there until it set: shafts of it, as high as a house and no thicker than a door. */
    private static Model light(int kind) {
        Model m = new Model("shafts" + kind, 16);
        Model.Bone b = m.root("root", 0, 0, 0);
        Random r = new Random(900 + kind);
        for (int i = 0; i < 9; i++) {
            double x = r.nextDouble() * 50 - 25, z = r.nextDouble() * 12 - 6;
            final int high = 40 + r.nextInt(70) + (i < 2 ? 40 : 0), wide = 2 + r.nextInt(i < 3 ? 9 : 4), from = i % 3 == 0 ? 0xFFF0B8 : i % 3 == 1 ? 0xFFC860 : 0xF2A83C;
            // Brightest where it stands, and nothing at all at the top.
            Paint p = (f, px, py, pz, u, v, w, h) -> {
                double up = h < 8 ? 1 : v / (double) h;
                return from | (int) (40 + 190 * up * up) << 24;
            };
            b.box(x - wide / 2.0, -4, z, wide, high, 1, 0, r.nextInt(30) - 15, 4, p);
        }
        return m.done();
    }
}
