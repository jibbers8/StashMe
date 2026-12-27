package com.riftfall.client;

import com.riftfall.core.Casting;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/**
 * Brass rubbings of rooms: wax over black paper, taken from the same plan the room is built from. Walls and edges come up
 * strongly, floors faintly and the higher the clearer, water as ripples, and every bell as the rings it is made of.
 */
final class RoomArt {
    /** Blocks across, which is one cell of the floor. */
    private static final int N = FloorLayout.CELL, H = N / 2;
    private static final int WAX = 0xFFFFFF, WATER = 0x8FD0D8, METAL = 0xFFD9A0, FLAME = 0xFFC46A;
    private static final long KEEP_MS = 60000;
    private static final Map<String, Print> PRINTS = new HashMap<String, Print>();
    private static int serial;
    private static long lastMade;

    private static final class Print {
        ResourceLocation at;
        DynamicTexture tex;
        long used, made;
    }

    /** Draws one cell of the floor, or returns false if its picture is not ready yet. k is pixels to a block. */
    static boolean draw(Room r, int act, int k, double x, double y, double size, int rgb, float alpha) {
        long now = Minecraft.getSystemTime();
        int doors = 0;
        for (int d = 0; d < 4; d++) if (r.doors[d]) doors |= 1 << d;
        String key = r.decorSeed + "/" + r.shape + "/" + doors + "/" + k;
        Print p = PRINTS.get(key);
        if (p == null) {
            // One at a time, so that opening the map on a whole floor is not felt.
            if (now - lastMade < 12) return false;
            sweep(now);
            p = make(r, act, k, "rubbing" + serial++);
            PRINTS.put(key, p);
            p.made = now;
            lastMade = Minecraft.getSystemTime();
        }
        p.used = now;
        Draw.picture(p.at, x, y, size, size, rgb, alpha * Math.min(1, (now - p.made) / 350f));
        return true;
    }

    private static void sweep(long now) {
        for (Iterator<Print> i = PRINTS.values().iterator(); i.hasNext(); ) {
            Print p = i.next();
            if (now - p.used < KEEP_MS) continue;
            Minecraft.getMinecraft().getTextureManager().deleteTexture(p.at);
            i.remove();
        }
    }

    // ---- taking the rubbing

    private final RoomPlan plan;
    private final Room room;
    private final int k, w;
    private final float[] wax;
    private final int[] ink;

    private RoomArt(Room r, int act, int k) {
        room = r;
        plan = new RoomPlan(r, act);
        this.k = k;
        w = N * k;
        wax = new float[w * w];
        ink = new int[w * w];
    }

    private static Print make(Room r, int act, int k, String name) {
        RoomArt a = new RoomArt(r, act, k);
        a.rub();
        DynamicTexture t = new DynamicTexture(a.w, a.w);
        a.print(t.getTextureData());
        t.updateDynamicTexture();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        Print p = new Print();
        p.tex = t;
        p.at = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("riftfall_" + name, t);
        return p;
    }

    /** Height of the floor here with the passages counted in, or OUT, or OPEN. */
    private int floor(int x, int z) {
        int f = plan.floor(x, z);
        if (f != RoomPlan.OUT) return f;
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            int along = x * Room.DX[d] + z * Room.DZ[d], across = Math.abs(x * Room.DZ[d] + z * Room.DX[d]);
            if (across <= 1 && along >= (Room.DX[d] != 0 ? room.halfX : room.halfZ)) return 0;
        }
        return RoomPlan.OUT;
    }

    private void rub() {
        for (int x = -H; x < H; x++)
            for (int z = -H; z < H; z++) {
                int f = floor(x, z);
                if (f == RoomPlan.OUT) wall(x, z);
                else if (f == RoomPlan.OPEN) drop(x, z);
                else ground(x, z, f);
            }
        for (Casting c : plan.castings) casting(c);
    }

    /** Only the stone that faces the room. The rest was never seen by anybody. */
    private void wall(int x, int z) {
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                if (floor(x + a, z + b) != RoomPlan.OUT) {
                    fill(x, z, 0, 0, k, k, .92f, WAX);
                    return;
                }
    }

    private void drop(int x, int z) {
        if ((x * 7 + z * 13 & 31) == 0) fill(x, z, k / 2, k / 2, 1, 1, .4f, WAX);
    }

    private void ground(int x, int z, int f) {
        int here = plan.at(x, f, z), over = plan.at(x, f + 1, z);
        boolean stood = RoomPlan.solid(here) && here < RoomPlan.THINGS && !plan.isWet(x, z);
        if (stood) {
            fill(x, z, 0, 0, k, k, RoomPlan.solid(over) ? .85f : .55f, here == RoomPlan.BRONZE || here == RoomPlan.GREEN ? METAL : WAX);
            return;
        }
        if (plan.isWet(x, z)) {
            for (int i = 0; i < k; i++) {
                int px = (x + H) * k + i, wave = (int) Math.round(Math.sin(px * 2.2 / k) * .45 * k / 2);
                if (Math.floorMod(z, 2) == 0) spot(px, (z + H) * k + k / 2 + wave, .62f, WATER);
            }
            fill(x, z, 0, 0, k, k, .13f, WATER);
        } else fill(x, z, 0, 0, k, k, Math.max(.1f, Math.min(.48f, .27f + f * .035f)), WAX);
        for (int d = 0; d < 4; d++) {
            int n = floor(x + Room.DX[d], z + Room.DZ[d]);
            if (n == RoomPlan.OUT) continue;
            int fall = n == RoomPlan.OPEN ? 9 : f - n;
            if (fall < 1) continue;
            // The edge itself, and under a real drop the short strokes a surveyor would put there.
            edge(x, z, d, fall == 1 ? .46f : .8f);
            if (fall > 1 && n != RoomPlan.OPEN && (x + z & 1) == 0) stroke(x + Room.DX[d], z + Room.DZ[d], d, .5f);
        }
        if (here >= RoomPlan.THINGS && RoomPlan.solid(here)) fill(x, z, k / 4, k / 4, k - k / 2, k - k / 2, .62f, WAX);
        else if (here == RoomPlan.CANDLES) fill(x, z, k / 3, k / 3, Math.max(1, k / 2), Math.max(1, k / 2), .95f, FLAME);
    }

    private void edge(int x, int z, int d, float how) {
        int t = Math.max(1, k / 4);
        fill(x, z, Room.DX[d] > 0 ? k - t : 0, Room.DZ[d] > 0 ? k - t : 0, Room.DX[d] != 0 ? t : k, Room.DZ[d] != 0 ? t : k, how, WAX);
    }

    private void stroke(int x, int z, int d, float how) {
        int t = Math.max(1, k / 4), l = Math.max(1, k * 3 / 4);
        if (Room.DX[d] != 0) fill(x, z, Room.DX[d] > 0 ? 0 : k - l, k / 2, l, t, how, WAX);
        else fill(x, z, k / 2, Room.DZ[d] > 0 ? 0 : k - l, t, l, how, WAX);
    }

    /** Seen from above: the lip, the rings up the side, and if it has fallen over, the whole length of it. */
    private void casting(Casting c) {
        double reach = Math.sin(c.tilt) * c.height, dx = Math.cos(c.lean) * reach, dz = Math.sin(c.lean) * reach;
        int steps = Math.max(6, (int) (Math.abs(reach) * k));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps, r = c.radius * Math.max(.12, Casting.profile(t)) * k;
            boolean ring = i == 0 || i == steps || i % Math.max(2, steps / 5) == 0;
            disc((c.x + .5 + dx * t + H) * k, (c.z + .5 + dz * t + H) * k, r, ring);
        }
    }

    private void disc(double cx, double cz, double r, boolean ring) {
        for (int px = (int) (cx - r - 1); px <= cx + r + 1; px++)
            for (int pz = (int) (cz - r - 1); pz <= cz + r + 1; pz++) {
                double d = Math.hypot(px + .5 - cx, pz + .5 - cz);
                if (d > r || px < 0 || pz < 0 || px >= w || pz >= w) continue;
                // Light from the upper left, as everywhere.
                double lit = -((px - cx) + (pz - cz)) / (r * 2.8);
                put(px, pz, d > r - Math.max(1, k / 3.0) ? ring ? 1f : .75f : (float) (.4 + .25 * lit), METAL);
            }
    }

    // ---- wax

    private void fill(int x, int z, int ox, int oz, int fw, int fh, float how, int c) {
        for (int i = 0; i < fw; i++) for (int j = 0; j < fh; j++) spot((x + H) * k + ox + i, (z + H) * k + oz + j, how, c);
    }

    /** Wax only ever adds. */
    private void spot(int px, int pz, float how, int c) {
        if (px < 0 || pz < 0 || px >= w || pz >= w || wax[pz * w + px] >= how) return;
        put(px, pz, how, c);
    }

    private void put(int px, int pz, float how, int c) {
        wax[pz * w + px] = how;
        ink[pz * w + px] = c;
    }

    /** The grain of the paper, and the slant of the hand that did the rubbing. */
    private void print(int[] out) {
        long seed = room.decorSeed;
        for (int y = 0; y < w; y++)
            for (int x = 0; x < w; x++) {
                float a = wax[y * w + x];
                if (a <= 0) {
                    out[y * w + x] = 0x00FFFFFF;
                    continue;
                }
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                float grain = (seed >>> 40 & 255) / 255f, hand = (float) Math.sin((x + y * .8) * 3.1 / k + Math.sin(y * .23 / k) * 2);
                a *= .88f + .2f * grain + .1f * hand;
                if (grain < .05f) a *= .45f;
                out[y * w + x] = (int) (Math.max(0, Math.min(1, a)) * 255) << 24 | ink[y * w + x];
            }
    }
}
