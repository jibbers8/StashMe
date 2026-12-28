package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.TramBrain;
import com.riftfall.entity.TramLine;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/**
 * The line the 8:15 runs on: rails that come up through the floor ahead of it and go down again after it, the holes at either end, and what
 * falls off the luggage rack. It is all worked out from the marks, which say by their sizes what they are, and the body asks here where it is.
 */
final class TramProps {
    private static final double GAP = 1.62;

    /** Rails with something coming along them. */
    static final class Track {
        TramLine line;
        /** When it was marked. */
        float laid;
        /** Goes over the top, and has no rails, only holes. Or is still being laid. */
        boolean leaps, grows;
        /** When it is given up on, which is as soon as there is somewhere else to be. */
        float cut = Float.MAX_VALUE;
        final List<Hole> holes = new ArrayList<Hole>();
    }

    static final class Hole {
        double x, y, z;
        float from, till;
        /** Somewhere it stands, so with a proper edge to it. */
        boolean stop;
        /** Smaller when it is only one car that goes down it. */
        float wide = 1;
    }

    /** Where it stands up. */
    static final class Stand {
        double x, y, z;
        float at, left = Float.MAX_VALUE;
    }

    private static final class Case {
        double x, y, z;
        float at;
        int ticks, look;
    }

    /** What one tram is doing, as far as this client has been told. */
    static final class Service {
        final List<Track> tracks = new ArrayList<Track>();
        final List<Hole> holes = new ArrayList<Hole>();
        private final List<Case> cases = new ArrayList<Case>();
        Stand stand, next;
        /** When the bite lands, and the headlamp. */
        float bite = -999, beam = -999;
        /** Where the headlamp is, and what it is pointed at. */
        final double[] lamp = new double[3], lit = new double[6];
        /** The entrance has been laid on. */
        boolean arrived;
        /** Where each car was drawn last, by what, and what it is still on its way over from. */
        final double[][] was = new double[TramLine.CARS][5], from = new double[TramLine.CARS][5];
        final Object[] by = new Object[TramLine.CARS];
        final float[] moved = {-99, -99, -99};
        /** How far along each has rolled, for the wheels. */
        final double[] rolled = new double[TramLine.CARS];
        /** How much each is on its way somewhere, 0 to 1. */
        final float[] speed = new float[TramLine.CARS];
        int ticked;

        void leave(float now) {
            if (stand != null && stand.left > now) {
                stand.left = now;
                for (Hole h : holes) if (h.stop && h.till > now + 20) h.till = now + 20;
            }
        }

        /** What this car is on just now, or nothing when it is standing, or under the floor. */
        Track on(int car, float now, double[] out) {
            for (int i = tracks.size() - 1; i >= 0; i--) {
                Track t = tracks.get(i);
                if (now < t.cut && t.line.size() > 0 && t.line.has(car) && now < t.line.gone() + 6 && t.line.middle(car, now) > -9 && t.line.car(car, now, out)) return t;
            }
            return null;
        }
    }

    private static final Map<Integer, Service> ALL = new HashMap<Integer, Service>();
    private static MobMesh mesh;

    private TramProps() {}

    static void clear() {
        ALL.clear();
    }

    private static MobMesh mesh() {
        return mesh != null ? mesh : (mesh = new MobMesh("tram_props"));
    }

    static Service of(EntityRiftMob e) {
        Service s = ALL.get(e.getEntityId());
        if (s == null) ALL.put(e.getEntityId(), s = new Service());
        return s;
    }

    private static boolean is(float a, float b) {
        return Math.abs(a - b) < .004f;
    }

    static Hole hole(World w, double x, double y, double z, float from, float till, boolean stop) {
        Hole h = new Hole();
        h.x = x;
        h.y = BossProps.floor(w, x, y, z);
        h.z = z;
        h.from = from;
        h.till = till;
        h.stop = stop;
        return h;
    }

    /** Laid here as well as there, by the same sum. */
    static Track straight(World w, float now, float at, double x, double y, double z, float yaw, float length, double speed, int first, int count) {
        Track t = new Track();
        t.laid = now;
        t.line = TramLine.straight(at, x, y, z, yaw, length, speed, first, count);
        double r = Math.toRadians(yaw);
        float gone = (float) t.line.gone();
        t.holes.add(hole(w, x, y, z, now, at + (float) ((count * TramLine.PITCH + 3) / speed), false));
        t.holes.add(hole(w, x - Math.sin(r) * length, y, z + Math.cos(r) * length, count == 1 ? at - 4 : now + 5, gone, false));
        if (count == 1) for (Hole h : t.holes) h.wide = .8f;
        return t;
    }

    static void mark(World w, EntityRiftBoss by, NBTTagCompound tag) {
        Shape.Type[] types = Shape.Type.values();
        int type = tag.getInteger("t"), ticks = Math.max(1, tag.getInteger("ticks"));
        if (type < 0 || type >= types.length) return;
        Service s = of(by);
        float now = ClientState.tick, a = tag.getFloat("a"), b = tag.getFloat("b"), yaw = tag.getFloat("yaw"), at = now + ticks;
        double x = tag.getDouble("x"), y = tag.getDouble("y"), z = tag.getDouble("z");
        Track last = s.tracks.isEmpty() ? null : s.tracks.get(s.tracks.size() - 1);
        switch (types[type]) {
            case CONE: s.bite = at; return;
            case LINE: {
                if (is(b, TramBrain.LAMP_WIDE)) {
                    s.beam = at;
                    s.lit[0] = x - Math.sin(Math.toRadians(yaw)) * a;
                    s.lit[1] = y;
                    s.lit[2] = z + Math.cos(Math.toRadians(yaw)) * a;
                    s.lit[3] = x;
                    s.lit[4] = y;
                    s.lit[5] = z;
                    return;
                }
                s.leave(now);
                boolean whole = is(b, TramBrain.RAILS);
                int car = whole ? 0 : Math.max(0, Math.min(TramLine.CARS - 1, Math.round((b - TramBrain.SINGLE) * 100)));
                s.tracks.add(straight(w, now, at, x, y, z, yaw, a, whole ? TramBrain.EXPRESS : TramBrain.ALONE, car, whole ? TramLine.CARS : 1));
                return;
            }
            case RING: {
                s.leave(now);
                Track t = new Track();
                int way = yaw < 0 ? -1 : 1;
                double r = (a + b) / 2, turn = Math.toRadians(Math.abs(yaw) - 1), end = turn + way * TramBrain.LAPS * 2 * Math.PI;
                t.laid = now;
                t.line = TramLine.circle(at, x, y, z, r, turn, way, TramBrain.LAPS, TramBrain.ROUND);
                // It comes up along the way it is about to go, and goes down the same.
                t.holes.add(hole(w, x + Math.cos(turn) * r + Math.sin(turn) * way * TramLine.HOLE, y, z + Math.sin(turn) * r - Math.cos(turn) * way * TramLine.HOLE, now, at + 24, false));
                t.holes.add(hole(w, x + Math.cos(end) * r - Math.sin(end) * way * TramLine.HOLE, y, z + Math.sin(end) * r + Math.cos(end) * way * TramLine.HOLE, (float) t.line.ends() - 20, (float) t.line.gone(), false));
                s.tracks.add(t);
                return;
            }
            case CIRCLE: break;
            default: return;
        }
        if (is(a, TramBrain.LUGGAGE)) {
            Case c = new Case();
            c.x = x;
            c.y = y;
            c.z = z;
            c.at = at;
            c.ticks = ticks;
            c.look = Math.floorMod((int) (x * 7 + z * 13), 3);
            s.cases.add(c);
        } else if (is(a, TramBrain.STOP)) {
            Stand n = new Stand();
            n.x = x;
            n.y = y;
            n.z = z;
            n.at = at;
            s.next = n;
            for (int i = s.tracks.size() - 1; i >= 0; i--) {
                Track t = s.tracks.get(i);
                if (t.line.size() == 0 || t.line.begins() > now + 2) s.tracks.remove(i);
                else if (t.line.gone() > at + 6) {
                    t.cut = at - 2;
                    for (Hole h : t.holes) h.till = Math.min(h.till, at + 8);
                }
            }
            s.holes.add(hole(w, x, y, z, now, Float.MAX_VALUE, true));
        } else if (is(a, TramBrain.LANDING)) {
            double fx = s.stand == null ? by.posX : s.stand.x, fy = s.stand == null ? by.posY : s.stand.y, fz = s.stand == null ? by.posZ : s.stand.z;
            s.leave(now);
            if (last == null || !last.leaps || now > last.line.ends() + 12) {
                last = new Track();
                last.leaps = true;
                last.laid = now;
                last.line = new TramLine(0, TramLine.CARS);
                last.holes.add(hole(w, fx, fy, fz, now, at + 8, false));
                s.tracks.add(last);
            } else {
                Hole h = last.holes.get(last.holes.size() - 1);
                fx = h.x;
                fy = h.y;
                fz = h.z;
                h.till = at + 8;
            }
            last.line.leap(at, TramBrain.FLIGHT, fx, fy, fz, x, y, z);
            last.holes.add(hole(w, x, y, z, now + 4, at + 24, false));
        } else if (is(a, TramBrain.NODE)) {
            s.leave(now);
            if (last == null || !last.grows || now > last.line.ends()) {
                last = new Track();
                last.grows = true;
                last.laid = now;
                last.line = new TramLine(0, TramLine.CARS);
                last.holes.add(hole(w, x, y, z, now, at + 40, false));
                last.holes.add(hole(w, x, y, z, Float.MAX_VALUE, at, false));
                s.tracks.add(last);
            }
            last.line.add(at, x, y, z);
            // The far end is wherever it has got to, and only opens when the last of it has been laid.
            Hole h = last.holes.get(1);
            double dx = x - h.x, dz = z - h.z, d = Math.max(.1, Math.hypot(dx, dz));
            h.x = x;
            h.y = BossProps.floor(w, x, y, z);
            h.z = z;
            h.from = now + 8;
            h.till = (float) (at + TramLine.LENGTH / 1.15 + 6);
        }
    }

    /** Once a tick: whatever is over is forgotten, and there are sparks. */
    private static void tick(World w, Service s, float now) {
        if (s.ticked == ClientState.tick) return;
        s.ticked = ClientState.tick;
        for (int i = s.tracks.size() - 1; i >= 0; i--) if (s.tracks.get(i).line.size() > 0 && now > s.tracks.get(i).line.gone() + 24) s.tracks.remove(i);
        for (int i = s.holes.size() - 1; i >= 0; i--) if (now > s.holes.get(i).till + 12) s.holes.remove(i);
        for (int i = s.cases.size() - 1; i >= 0; i--) if (now > s.cases.get(i).at + 26) s.cases.remove(i);
        double[] c = new double[5];
        Random r = w.rand;
        for (int i = 0; i < TramLine.CARS; i++) {
            Track t = s.on(i, now, c);
            if (t == null || t.leaps || c[1] < BossProps.floor(w, c[0], c[1] + 2, c[2]) - .6) continue;
            for (int k = 0; k < 2; k++) {
                double side = r.nextBoolean() ? 1.05 : -1.05, along = (r.nextInt(3) - 1) * 1.5, fx = -Math.sin(c[3]), fz = Math.cos(c[3]);
                w.spawnParticle(r.nextInt(5) == 0 ? EnumParticleTypes.LAVA : EnumParticleTypes.FIREWORKS_SPARK, c[0] + fx * along + fz * side, c[1] + .3, c[2] + fz * along - fx * side, -fx * .15 + (r.nextDouble() - .5) * .1, .06 + r.nextDouble() * .08, -fz * .15 + (r.nextDouble() - .5) * .1);
            }
        }
    }

    // ---- drawing

    static void draw(EntityRiftMob e, Anim a, double x, double y, double z, float partial) {
        Service s = of(e);
        float now = ClientState.now();
        if (e.getHealth() <= 0) {
            s.cases.clear();
            for (Track t : s.tracks) for (Hole h : t.holes) h.till = Math.min(h.till, now + 10);
        } else tick(e.worldObj, s, now);
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 170), sky);
        GlStateManager.color(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.disableCull();
        BossProps.bind(mesh(), false);
        for (Track t : s.tracks) {
            if (!t.leaps) rails(e.worldObj, t, now, ox, oy, oz);
            for (Hole h : t.holes) hole(h, now, ox, oy, oz, false);
        }
        for (Hole h : s.holes) {
            // The last one goes when it does.
            if (h.stop && a.dead > .78f) h.till = Math.min(h.till, now);
            hole(h, now, ox, oy, oz, false);
        }
        for (Case c : s.cases) fall(c, now, ox, oy, oz);
        BossProps.bind(mesh(), true);
        GlStateManager.disableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        for (Track t : s.tracks) for (Hole h : t.holes) hole(h, now, ox, oy, oz, true);
        for (Hole h : s.holes) hole(h, now, ox, oy, oz, true);
        if (a.dead <= 0) beam(s, now - s.beam, ox, oy, oz);
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GL11.glDisable(GL11.GL_NORMALIZE);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    /** They come up out of the floor one after another from the near end, a little too far, and lie down behind it. */
    private static void rails(World w, Track t, float now, double ox, double oy, double oz) {
        TramLine l = t.line;
        double[] c = new double[5];
        double back = now > t.cut ? (now - t.cut) * 3 + l.front(t.cut) : l.front(now) - TramLine.CAR - (l.count - 1) * TramLine.PITCH - 2;
        int n = l.size() < 2 ? 0 : (int) (l.length() / GAP) + 1;
        for (int i = 0; i < n; i++) {
            double at = i * GAP;
            // A line that is still being laid has each length put down as it gets there.
            float up = t.grows ? (float) ((l.length() - at) / 1.9 * 4) : now - t.laid - i * .7f, rise = up <= 0 ? 0 : MobModel.spring(up / 6), sink = back > at ? 1 - Anim.ease((float) (back - at) / 6) : 1;
            float high = rise * sink;
            if (high <= .02f) continue;
            l.place(at, .6, c);
            float shake = (float) Math.max(0, 1 - Math.abs(l.front(now) - at) / 7) * .05f * MathHelper.sin(now * 2.3f + i * 2);
            GlStateManager.pushMatrix();
            GlStateManager.translate(c[0] + ox, BossProps.floor(w, c[0], c[1] + .5, c[2]) + oy - .3 + .3 * high + shake, c[2] + oz);
            GlStateManager.rotate(180 - (float) Math.toDegrees(c[3]), 0, 1, 0);
            GlStateManager.rotate(shake * 40 + (1 - rise) * 30, 0, 0, 1);
            GlStateManager.scale(1, Math.max(.05f, high), 1);
            ResidentsProps.stand(mesh(), "rail", 1, false);
            GlStateManager.popMatrix();
        }
    }

    private static void hole(Hole h, float now, double ox, double oy, double oz, boolean glowing) {
        float open = h.wide * MobModel.spring((now - h.from) / 9) * (1 - Anim.ease(MobModel.clamp((now - h.till) / 9, 0, 1)));
        if (now < h.from || open <= .02f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(h.x + ox, h.y + oy + .035, h.z + oz);
        GlStateManager.pushMatrix();
        GlStateManager.scale(open, 1, open);
        ResidentsProps.stand(mesh(), "hole", h.stop ? 1.04f : .98f, glowing);
        GlStateManager.popMatrix();
        if (!glowing) {
            for (int i = 0; i < 16; i++) {
                float own = Math.floorMod(i * 7, 16) / 16f, lift = MobModel.spring((now - h.from - own * 4) / 7) * open;
                GlStateManager.pushMatrix();
                GlStateManager.rotate(i * 22.5f, 0, 1, 0);
                GlStateManager.translate(0, -.2 + .16 * lift, -3.25 * open);
                GlStateManager.rotate((h.stop ? 6 : 14 + own * 16) * lift, 1, 0, 0);
                ResidentsProps.stand(mesh(), "edge", 1.02f, false);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.popMatrix();
    }

    /** The headlamp: first a thread of it to say where, and then everything it has, down over the whole of what was marked. Square, like all light here. */
    private static void beam(Service s, float t, double ox, double oy, double oz) {
        if (t < -TramBrain.BEAM_AT + 8 || t > 9) return;
        boolean full = t >= 0;
        float k = full ? 1 - Anim.ease(MobModel.clamp((t - 3) / 6, 0, 1)) : .5f + .5f * MathHelper.sin(t * 2.4f);
        double x = s.lamp[0], y = s.lamp[1], z = s.lamp[2], dx = s.lit[0] - s.lit[3], dz = s.lit[2] - s.lit[5], d = Math.max(1, Math.hypot(dx, dz)), sx = -dz / d, sz = dx / d;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 1);
        GlStateManager.depthMask(false);
        GlStateManager.disableAlpha();
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer w = tess.getWorldRenderer();
        w.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < (full ? 3 : 1); i++) {
            double near = full ? (.34 + .16 * i) * k : .05, wide = full ? TramBrain.LAMP_WIDE * (.5 + .25 * i) * (.3 + .7 * k) : .07, from = full ? .10 + .04 * (2 - i) : .5, to = full ? 1 - .03 * (2 - i) : .51;
            int alpha = (int) ((full ? 50 - 11 * i : 80) * k), green = 244 - i * 24, blue = 200 - i * 70;
            double[][] c = new double[8][];
            for (int j = 0; j < 4; j++) {
                double across = j == 0 || j == 3 ? -1 : 1, up = j < 2 ? -1 : 1;
                c[j] = new double[]{x + sx * across * near + ox, y + up * near + oy, z + sz * across * near + oz};
                double u = up < 0 ? from : to;
                c[j + 4] = new double[]{s.lit[3] + dx * u + sx * across * wide + ox, s.lit[4] + .06 + oy, s.lit[5] + dz * u + sz * across * wide + oz};
            }
            for (int j = 0; j < 4; j++) {
                int n = (j + 1) % 4;
                for (double[] v : new double[][]{c[j], c[n], c[n + 4], c[j + 4]}) w.pos(v[0], v[1], v[2]).color(255, green, blue, alpha).endVertex();
            }
        }
        tess.draw();
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(770, 771);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }

    /** Down from the rack, end over end, and it does not bounce much. */
    private static void fall(Case c, float now, double ox, double oy, double oz) {
        float left = c.at - now, after = -left, k = MobModel.clamp(1 - left / 15, 0, 1);
        if (left > 15) return;
        float hop = after > 0 && after < 7 ? .5f * MathHelper.sin(after / 7 * MobModel.PI) : 0, go = 1 - Anim.ease(MobModel.clamp((after - 15) / 9, 0, 1));
        if (go <= .02f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(c.x + ox, c.y + oy + 15 * (1 - k * k) + hop - (1 - go) * 1.2, c.z + oz);
        GlStateManager.rotate(c.look * 70 + (float) (c.x * 40), 0, 1, 0);
        GlStateManager.rotate(200 * (1 - k) + (after > 0 ? 9 * MathHelper.sin(after) * Math.max(0, 1 - after / 9) : 0), 1, 0, .3f);
        ResidentsProps.stand(mesh(), "case" + c.look, 1.05f, false);
        GlStateManager.popMatrix();
    }
}
