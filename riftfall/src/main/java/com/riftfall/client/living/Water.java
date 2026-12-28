package com.riftfall.client.living;

import com.riftfall.core.Prop;
import com.riftfall.core.RoomPlan;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The water of one room: what lies in it, what comes down into it, and the drops. All of it moves in whole pixels. */
final class Water {
    /** How high it stands over the floor it lies on. */
    static final float DEEP = 2.6f / 16;
    /** What a piece of it is. The shader has the same list. */
    private static final int LYING = 0, FALLING = 1, RAIN = 2, DROP = 3;
    private static final int LAMPS = 6;

    private static Program program;

    private final List<int[]> cells = new ArrayList<int[]>();
    private final java.util.Set<Long> wet = new java.util.HashSet<Long>();
    private final List<Prop> falls = new ArrayList<Prop>(), drips = new ArrayList<Prop>();
    /** Where light comes up through it, from the middle of the room. */
    private final List<double[]> lamps = new ArrayList<double[]>();
    private final double x, z;
    /** Its height, and how far it goes: nothing for water too small to light a room. */
    private double level = -99;
    private float reach;
    private Buffer mesh;
    private int age, print;

    private ByteBuffer data;
    private int[] tri;
    private int points, corners;

    /** @return null where it is dry */
    static Water in(RoomPlan p, double x, double z) {
        Water w = new Water(p, x, z);
        return w.cells.isEmpty() && w.falls.isEmpty() ? null : w;
    }

    private Water(RoomPlan p, double x, double z) {
        this.x = x;
        this.z = z;
        for (int a = -RoomPlan.R; a <= RoomPlan.R; a++) for (int b = -RoomPlan.R; b <= RoomPlan.R; b++) for (int y = RoomPlan.LOW; y < 4; y++) {
            if (p.at(a, y, b) != RoomPlan.SHALLOW) continue;
            cells.add(new int[]{a, y, b});
            wet.add(key(a, y, b));
            level = Math.max(level, y + DEEP);
            reach = Math.max(reach, Math.max(Math.abs(a), Math.abs(b)));
        }
        if (cells.size() < 120) reach = 0;
        for (Prop q : p.props) {
            if (q.sort == Prop.Sort.FALL) falls.add(q);
            else if (q.sort == Prop.Sort.DROOP) drips.add(q);
            else if (q.sort == Prop.Sort.GRATE && !q.dead && lamps.size() < LAMPS) lamps.add(new double[]{q.x, q.z, q.size});
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 64) << 20) + ((y + 64) << 10) + z + 64;
    }

    /** What the walls and plants need to know to be lit by it. */
    void light(Program p, double ex, double ey, double ez) {
        p.set("uPool", x - ex, 64 + level - ey, z - ez, reach);
        for (int i = 0; i < LAMPS; i++) {
            double[] l = i < lamps.size() ? lamps.get(i) : null;
            if (l == null) p.set("uDeep[" + i + "]", 0, 0, 0);
            else p.set("uDeep[" + i + "]", l[0], l[1], l[2]);
        }
    }

    static void dark(Program p) {
        p.set("uPool", 0, 0, 0, 0);
    }

    boolean lights() {
        return reach > 0;
    }

    double off(double ex, double ez) {
        return Math.max(Math.abs(x - ex), Math.abs(z - ez));
    }

    // ---- making it

    private void point(double px, double py, double pz, double u, double v, double a, double b, double c, int kind, float block, float sky, double nx, double ny, double nz) {
        if (data.remaining() < Buffer.FLORA) {
            ByteBuffer d = ByteBuffer.allocateDirect(data.capacity() * 2).order(ByteOrder.nativeOrder());
            data.flip();
            d.put(data);
            data = d;
        }
        data.putFloat((float) px).putFloat((float) py).putFloat((float) pz);
        data.put(Geo.sign((float) nx)).put(Geo.sign((float) ny)).put(Geo.sign((float) nz)).put((byte) 0);
        data.putFloat((float) u).putFloat((float) v);
        data.put(Geo.part((float) a)).put(Geo.part((float) b)).put(Geo.part((float) c)).put((byte) (kind * 40 + 20));
        data.put(Geo.part(block)).put(Geo.part(sky)).put((byte) 0).put((byte) 0);
        data.putInt(0);
        points++;
    }

    private void quad() {
        if (corners + 6 > tri.length) tri = java.util.Arrays.copyOf(tri, tri.length * 2);
        int f = points - 4;
        for (int k : new int[]{0, 1, 2, 0, 2, 3}) tri[corners++] = f + k;
    }

    private double shine(double px, double pz) {
        double o = 0;
        for (double[] l : lamps) {
            double a = px - l[0], b = pz - l[1];
            o = Math.max(o, l[2] * Math.exp(-(a * a + b * b) * .075));
        }
        return Math.min(1, o);
    }

    private double stirred(double px, double pz) {
        double o = 0;
        for (Prop f : falls) {
            double d = Math.max(0, Math.hypot(px - f.x, pz - f.z) - f.size * .5);
            o = Math.max(o, (f.dead ? .45 : 1) * Math.exp(-d * d * .45));
        }
        return o;
    }

    private void make(World w) {
        data = ByteBuffer.allocateDirect(1 << 16).order(ByteOrder.nativeOrder());
        tri = new int[1024];
        points = corners = 0;
        int ox = (int) Math.floor(x), oz = (int) Math.floor(z);
        for (int[] c : cells) {
            for (int i = 0; i < 4; i++) {
                int a = i == 0 || i == 3 ? 0 : 1, b = i < 2 ? 0 : 1, n = 0;
                float block = 0, sky = 0;
                boolean shore = false;
                for (int k = 0; k < 4; k++) {
                    int cx = c[0] + a - 1 + (k & 1), cz = c[2] + b - 1 + (k >> 1);
                    if (!wet.contains(key(cx, c[1], cz))) {
                        shore = true;
                        continue;
                    }
                    BlockPos at = new BlockPos(ox + cx, 64 + c[1], oz + cz);
                    block += w.getLightFor(EnumSkyBlock.BLOCK, at);
                    sky += w.getLightFor(EnumSkyBlock.SKY, at);
                    n++;
                }
                double px = c[0] + a - .5, pz = c[2] + b - .5;
                point(px, c[1] + DEEP, pz, a, b, shore ? 1 : 0, shine(px, pz), stirred(px, pz), LYING, block / 15f / Math.max(1, n), sky / 15f / Math.max(1, n), 0, 1, 0);
            }
            quad();
        }
        for (Prop f : falls) fall(w, f, ox, oz);
        for (Prop d : drips) {
            Random q = new Random(d.seed);
            for (int i = 0; i < 2; i++) drop(w, ox, oz, d.x + q.nextDouble() - .5, d.y - .8, d.z + q.nextDouble() - .5, 0, 0, 0, d.y - .8 - floor(d.x, d.z), q.nextDouble());
        }
        data.flip();
        if (mesh != null) mesh.free();
        mesh = corners == 0 ? null : new Buffer(data, tri, corners, Buffer.FLORA);
        data = null;
        tri = null;
    }

    private double floor(double px, double pz) {
        return level > -50 ? level : -3;
    }

    private void fall(World w, Prop f, int ox, int oz) {
        double yaw = Math.toRadians(f.yaw), nx = -Math.sin(yaw), nz = Math.cos(yaw), wide = f.size, high = f.y - f.ty;
        int layers = f.dead ? 5 : 2;
        for (int l = 0; l < layers; l++) {
            double off = f.dead ? (l - 2) * wide * .21 : l * .16, half = wide / 2 - (f.dead ? 0 : l * .1);
            int rows = (int) Math.ceil(high / 2);
            for (int side = 0; side < (f.dead ? 2 : 1); side++) for (int r = 0; r < rows; r++) {
                double y1 = f.y - high * r / rows, y0 = f.y - high * (r + 1) / rows;
                // A sheet of it leaves the edge going forwards, and is straight again soon after.
                double o1 = f.dead ? off : off + .34 * (1 - Math.exp(-(f.y - y1) * .9)), o0 = f.dead ? off : off + .34 * (1 - Math.exp(-(f.y - y0) * .9));
                double ax = side == 0 ? nz : nx, az = side == 0 ? -nx : nz, bx = side == 0 ? nx : nz, bz = side == 0 ? nz : -nx;
                float[] top = lit(w, ox, oz, f.x + bx * o1 + nx * .5, y1 - .2, f.z + bz * o1 + nz * .5), low = lit(w, ox, oz, f.x + bx * o0 + nx * .5, y0 + .2, f.z + bz * o0 + nz * .5);
                int kind = f.dead ? RAIN : FALLING;
                double seed = (f.seed % 200 + l * 31 + side * 77) % 255 / 255.;
                point(f.x - ax * half + bx * o0, y0, f.z - az * half + bz * o0, 0, y0, seed, high > 5 ? 1 : 0, Math.min(1, wide / 8), kind, low[0], low[1], nx, 0, nz);
                point(f.x + ax * half + bx * o0, y0, f.z + az * half + bz * o0, half * 2, y0, seed, high > 5 ? 1 : 0, Math.min(1, wide / 8), kind, low[0], low[1], nx, 0, nz);
                point(f.x + ax * half + bx * o1, y1, f.z + az * half + bz * o1, half * 2, y1, seed, high > 5 ? 1 : 0, Math.min(1, wide / 8), kind, top[0], top[1], nx, 0, nz);
                point(f.x - ax * half + bx * o1, y1, f.z - az * half + bz * o1, 0, y1, seed, high > 5 ? 1 : 0, Math.min(1, wide / 8), kind, top[0], top[1], nx, 0, nz);
                quad();
            }
        }
        // It goes everywhere where it lands.
        Random q = new Random(f.seed);
        int n = f.dead ? 14 : (int) (6 + wide * 7);
        for (int i = 0; i < n; i++) {
            double k = (q.nextDouble() - .5) * wide, o = f.dead ? (q.nextDouble() - .5) * wide : .3, a = q.nextDouble() * 6.283, s = .12 + q.nextDouble() * .25;
            drop(w, ox, oz, f.x + nz * k + nx * o, f.ty + .05, f.z - nx * k + nz * o, Math.cos(a) * s, (.35 + q.nextDouble() * .45) * (f.dead ? .6 : Math.min(1, .55 + high * .06)), Math.sin(a) * s, 0, q.nextDouble());
        }
    }

    /** One drop, over and over. It goes up and comes down again, or if it has no speed it hangs, and falls as far as it is told. */
    private void drop(World w, int ox, int oz, double px, double py, double pz, double vx, double vy, double vz, double far, double phase) {
        float[] l = lit(w, ox, oz, px, py - .3, pz);
        for (int i = 0; i < 4; i++) point(px, py, pz, i == 0 || i == 3 ? -1 : 1, i < 2 ? -1 : 1, phase, Math.min(1, far / 24), 0, DROP, l[0], l[1], vx, vy, vz);
        quad();
    }

    private static float[] lit(World w, int ox, int oz, double px, double py, double pz) {
        BlockPos at = new BlockPos(ox + Math.round(px), 64 + Math.floor(py), oz + Math.round(pz));
        return new float[]{w.getLightFromNeighborsFor(EnumSkyBlock.BLOCK, at) / 15f, w.getLightFromNeighborsFor(EnumSkyBlock.SKY, at) / 15f};
    }

    /** Looks now and then whether the light on it has changed. */
    void tick(World w) {
        if (age++ % 30 != 0) return;
        int h = 1, ox = (int) Math.floor(x), oz = (int) Math.floor(z);
        for (int i = 0; i < cells.size(); i += 3) {
            int[] c = cells.get(i);
            BlockPos at = new BlockPos(ox + c[0], 64 + c[1], oz + c[2]);
            h = h * 31 + w.getLightFor(EnumSkyBlock.BLOCK, at) * 16 + w.getLightFor(EnumSkyBlock.SKY, at);
        }
        for (Prop f : falls) {
            BlockPos at = new BlockPos(ox + Math.round(f.x), 64 + Math.floor((f.y + f.ty) / 2), oz + Math.round(f.z));
            h = h * 31 + w.getLightFromNeighborsFor(EnumSkyBlock.SKY, at) + w.getLightFromNeighborsFor(EnumSkyBlock.BLOCK, at) * 16;
        }
        if (h != print || mesh == null) make(w);
        print = h;
    }

    void free() {
        if (mesh != null) mesh.free();
        mesh = null;
    }

    // ---- drawing

    /** After everything that is solid, so that it can be seen through. */
    static void draw(List<Water> all, Theme t, float time, double ex, double ey, double ez, double mid) throws java.io.IOException {
        if (all.isEmpty()) return;
        if (program == null) program = new Program("water", "aPos", "aNorm", "aUv", "aTint", "aLit", "aWall");
        program.use();
        program.set("uLight", 1);
        program.set("uFog", t.fog);
        program.set("uHaze", t.haze);
        program.set("uTime", time);
        program.set("uYou", 0, mid, 0);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        for (Water w : all) {
            if (w.mesh == null) continue;
            program.set("uOrigin", w.x - ex, 64 - ey, w.z - ez);
            w.mesh.draw();
        }
        GlStateManager.disableBlend();
    }
}
