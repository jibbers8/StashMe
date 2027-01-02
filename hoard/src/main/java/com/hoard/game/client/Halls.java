package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Water;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** What two of the great ones do to the halls they sit in: Lord Fenn's water, and the light that Amaranth has held up to him. */
final class Halls {
    private static final class Wave {
        double x, z, wayX, wayZ, at = .8, far, speed;
        boolean line;
    }

    private static final int N = 72;
    private static final float MESH = .5f;
    private static final Stage.Flood FLOOD = new Stage.Flood();
    private static final List<Wave> WAVES = new ArrayList<Wave>();
    /** The middle of his hall and how far it goes, how high the water stands there, and since when nobody has told us. */
    private static double x, y, z, far, level, wants;
    private static int unheard = 99;
    private static float stepped, dusk;
    private static double draws, fromX, fromZ, heap;

    static {
        FLOOD.n = N;
        FLOOD.mesh = MESH;
        FLOOD.high = new float[(N + 1) * (N + 1)];
        FLOOD.white = new float[(N + 1) * (N + 1)];
    }

    private Halls() {
    }

    static void clear() {
        WAVES.clear();
        unheard = 99;
        level = wants = 0;
        dusk = 0;
    }

    /** What is left of our pace in it. */
    static double wades(EntityPlayerSP p) {
        return in(p) ? Water.wades(y + level - p.posY) : 1;
    }

    private static boolean in(net.minecraft.entity.Entity e) {
        return unheard < 5 && level > .06 && e.posY < y + level && e.posY > y - 1 && Math.hypot(e.posX - x, e.posZ - z) < far + 4;
    }

    static boolean hears(Seen s, String what, NBTTagCompound t) {
        if (what.equals("wave")) {
            Wave w = new Wave();
            w.x = t.getDouble("x");
            w.z = t.getDouble("z");
            w.wayX = t.getDouble("wx");
            w.wayZ = t.getDouble("wz");
            w.line = t.getBoolean("line");
            w.speed = t.getFloat("speed");
            w.far = t.getFloat("far");
            WAVES.add(w);
            return true;
        }
        if (what.equals("hauls")) {
            EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
            if (p == null || t.getInteger("who") != p.getEntityId()) return true;
            double dx = s.x - p.posX, dz = s.z - p.posZ, d = Math.max(.1, Math.hypot(dx, dz)), much = Math.max(0, Math.min(5, d - 1.9));
            Fight.I.push(dx / d * much, dz / d * much);
            Feel.rattle(.3f);
            return true;
        }
        if (what.equals("says")) {
            com.hoard.game.client.tale.Folk.says(s.foe, t.getString("words"));
            return true;
        }
        if (what.equals("noon")) {
            noon(s);
            return true;
        }
        if (what.equals("mirror")) {
            double[] m = at(s, "mirror");
            for (int i = 0; i < 46; i++) Dust.chip(m[0] + Dust.off(.5), m[1] + Dust.off(.5), m[2] + Dust.off(.5), Dust.off(4), 1 + Dust.R.nextDouble() * 4, Dust.off(4), .05 + Dust.R.nextDouble() * .1, i % 3 == 0 ? 0xC97C34 : 0xFFE0A0, i % 3 == 0 ? 0 : .7, 2.4);
            Feel.rattle(.25f);
            return true;
        }
        return false;
    }

    static void dress(Seen o, Stage s, float dt) {
        if (o.foe.kind.id.equals("fenn")) fenn(o, s, dt);
        else if (o.foe.kind.id.equals("amaranth")) amaranth(o, s, dt);
        else if (o.foe.kind.id.equals("gilded mirror")) mirror(o, s, dt);
        else if (o.foe.kind.id.equals("sorrel")) Duels.sorrel(o, s);
    }

    private static double[] at(Seen o, String mark) {
        float[] p = o.pose.mark(mark);
        return p == null ? new double[]{o.x, o.y + 1.8, o.z} : o.world(p);
    }

    // ---- water

    private static void fenn(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        if (unheard > 4) {
            Places.Place p = Hoard.places().one("seat fenn");
            boolean there = p != null && Math.hypot(p.x - o.x, p.z - o.z) < 40;
            x = there ? p.x : o.x;
            z = there ? p.z : o.z;
            far = there ? p.size : 13;
            y = Ways.floor(o.foe.worldObj, x, (there ? p.y : o.y) + 1, z, 6);
            level = m.extra;
        }
        unheard = 0;
        wants = m.extra;
        String act = m.act == null ? "" : m.act.name;
        float t = m.actTime;
        // Before his tide all of it goes to him.
        double k = act.equals("tide") ? t < 1.74f ? Math.min(1, Math.max(0, t - .35) / 1.1) : Math.max(0, 1 - (t - 1.74) / .35) : 0;
        draws += (k - draws) * Math.min(1, dt * 12);
        fromX = o.x;
        fromZ = o.z;
        heap = act.equals("call") ? Math.min(1, t) * .25 : act.equals("under") ? -.3 * Math.min(1, t) : act.equals("up") ? .6 * Math.max(0, 1 - t * 2) : 0;
        if (o.y < y - 20) {
            // He is down there, and nobody swims without moving it.
            o.sinceRing += dt;
            heap = .16;
            if (o.sinceRing > .16f) {
                o.sinceRing = 0;
                Flying.water(o.x + Dust.off(.2), o.z + Dust.off(.2), .8f);
                for (int i = 0; i < 3; i++) Dust.mote("bubble", o.x + Dust.off(.7), y + level, o.z + Dust.off(.7), 0, .5, 0, .16, .1, 0xDDF2EA, .9, .3, 0, 0, .5);
            }
            s.marks.add(new Stage.Mark("glow", o.x, y + level + .02, o.z, 3.4f, 0, .45f, .85f, .75f, .5f, .9f));
            return;
        }
        // It is always running off him, and from what he has in his hand.
        if (level > .05 || m.alert > .5f) for (float n = dt * (act.equals("fetch") && t > .85f ? 120 : 7); n > Dust.R.nextFloat(); n--) {
            double[] h = Dust.R.nextBoolean() ? at(o, "hand") : new double[]{o.x + Dust.off(.5), o.y + .6 + Dust.R.nextDouble(), o.z + Dust.off(.5)};
            Dust.mote("drop", h[0] + Dust.off(.2), h[1], h[2] + Dust.off(.2), Dust.off(.5), 0, Dust.off(.5), .07 + Dust.R.nextDouble() * .06, 0, 0xA9D3CC, .9, .2, 14, .1, .9);
        }
        if (level > .05 && Math.hypot(o.motion.forward, o.motion.left) > .4) {
            o.sinceRing += dt;
            if (o.sinceRing > .3f) {
                o.sinceRing = 0;
                Flying.water(o.x, o.z, .5f);
            }
        }
    }

    private static double soft(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    static void set(Stage s, float dt) {
        if (unheard++ > 4) wants = 0;
        level += Math.max(-dt * 1.5, Math.min(dt * 1.1, wants - level));
        // While they are at supper it stands to the ceiling, and then all of that has to go somewhere.
        double top = com.hoard.game.client.tale.Feast.surface(), full = top - y;
        boolean runs = top > 0 && unheard < 9;
        if (runs) level = full;
        if (full > 13) return;
        if (level < .012 && WAVES.isEmpty()) {
            level = Math.max(0, level);
            return;
        }
        for (Iterator<Wave> i = WAVES.iterator(); i.hasNext(); ) {
            Wave w = i.next();
            w.at += w.speed * dt * (w.at < 2 ? 1.5 : 1);
            if (w.at > w.far + 3) i.remove();
            else spray(w, dt);
        }
        int w = N + 1;
        double half = N * MESH / 2, t = s.time;
        FLOOD.x = x - half;
        FLOOD.z = z - half;
        for (int j = 0; j < w; j++) for (int i = 0; i < w; i++) {
            double px = i * MESH - half, pz = j * MESH - half, d = Math.sqrt(px * px + pz * pz), h = level, white = 0;
            double ox = x + px - fromX, oz = z + pz - fromZ, o = Math.sqrt(ox * ox + oz * oz);
            h += Math.min(.05, level * .15) * (Math.sin(px * .9 + t * 1.3) + Math.sin(pz * 1.1 - t * 1.1 + px * .3));
            h += level * draws * (1.1 * Math.exp(-o * o / 7) - .78 * soft(o / 5)) + level * heap * Math.exp(-o * o / 1.6) * 1.4;
            for (Wave v : WAVES) {
                double vx = x + px - v.x, vz = z + pz - v.z, on = v.line ? vx * v.wayX + vz * v.wayZ : Math.sqrt(vx * vx + vz * vz), b = on - v.at, fade = Math.min(1, (v.far + 3 - v.at) / 4);
                // Steep before, and long behind.
                double c = (v.line ? .95 : .42) * fade * (b > 0 ? Math.exp(-b * b * (v.line ? 1.5 : 3)) : Math.exp(-b * b * (v.line ? .12 : .9)));
                if (v.line && on < 0) c *= Math.exp(on);
                h += c * Math.max(.35, Math.min(1, level * 2.2));
                if (b > -1.1 && b < .6) white = Math.max(white, fade * (v.line ? 1 : .6) * (1 - Math.abs(b + .25) / .9));
            }
            // And at the doors it goes down a step.
            if (d > far + 4 && !runs) h -= (d - far - 4) * .6;
            FLOOD.high[j * w + i] = (float) (y + Math.max(h, -.4));
            FLOOD.white[j * w + i] = (float) Math.max(0, Math.min(1, white));
        }
        s.floods.add(FLOOD);
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p == null || !in(p) || !p.onGround) return;
        double v = Math.hypot(p.posX - p.lastTickPosX, p.posZ - p.lastTickPosZ) * 20;
        stepped += v * dt;
        if (stepped < 1.25) return;
        stepped = 0;
        Flying.water(p.posX, p.posZ, (float) Math.min(.8, .2 + v * .08));
        Noises.near("step.water", (float) Math.min(1, .35 + v * .1), .95f + Dust.R.nextFloat() * .1f);
        double l = Math.max(.01, v / 20), ux = (p.posX - p.lastTickPosX) / l, uz = (p.posZ - p.lastTickPosZ) / l;
        for (int i = 0; i < 2 + v * 1.4; i++) Dust.mote("drop", p.posX + ux * .5 + Dust.off(.3), y + level + .05, p.posZ + uz * .5 + Dust.off(.3), ux * v * .5 + Dust.off(1), 1 + Dust.R.nextDouble() * (.6 + v * .25), uz * v * .5 + Dust.off(1), .08, 0, i % 3 == 0 ? 0xFFFFFF : 0xA9D3CC, .9, .2, 16, .1, .7);
    }

    /** What the crest throws off. */
    private static void spray(Wave w, float dt) {
        for (float n = dt * (w.line ? 230 : 130); n > Dust.R.nextFloat(); n--) {
            double a = Dust.R.nextDouble() * 6.283, off = Dust.off(far), px = w.line ? w.x + w.wayX * w.at - w.wayZ * off : w.x + Math.cos(a) * w.at, pz = w.line ? w.z + w.wayZ * w.at + w.wayX * off : w.z + Math.sin(a) * w.at;
            if (Math.hypot(px - x, pz - z) > far + 3 || Ways.solid(Minecraft.getMinecraft().theWorld, px, y + 1, pz)) continue;
            double ux = w.line ? w.wayX : Math.cos(a), uz = w.line ? w.wayZ : Math.sin(a);
            Dust.mote("drop", px, y + level + (w.line ? .9 : .35), pz, ux * w.speed * .8 + Dust.off(1), .8 + Dust.R.nextDouble() * (w.line ? 2.4 : 1.4), uz * w.speed * .8 + Dust.off(1), .08 + Dust.R.nextDouble() * .12, 0, Dust.R.nextInt(3) == 0 ? 0xFFFFFF : 0xBFE2DA, .9, .25, 15, .1, .8);
        }
    }

    // ---- light

    private static void mirror(Seen o, Stage s, float dt) {
        if ((o.motion.lost & 1) != 0) return;
        double[] m = at(o, "mirror");
        // Down to it from the west, where it all comes from.
        double wx = -.86, wy = .42, wz = -.12 * Math.signum(o.z - zOf(o));
        double l = reach(o, m[0], m[1], m[2], wx, wy, wz, 11);
        beam(s, m[0] + wx * l, m[1] + wy * l, m[2] + wz * l, m[0], m[1], m[2], .55f, .3f, .05f, .34f);
        s.motes.add(new Stage.Mote("glow", m[0], m[1], m[2], 2.2f, 0, 1, .78f, .42f, .6f, 1.5f));
        s.lamps.add(new Stage.Lamp(m[0], m[1], m[2], 1.1f, .75f, .32f, 7));
        Seen lord = null;
        for (Seen q : Cast.all()) if (q.foe.kind.id.equals("amaranth") && Math.hypot(q.x - o.x, q.z - o.z) < 45) lord = q;
        if (lord == null || (lord.motion.lost & com.hoard.engine.cast.Amaranth.DUSK) != 0) return;
        double tx = lord.x, ty = lord.y + 1.7, tz = lord.z, dx = tx - m[0], dy = ty - m[1], dz = tz - m[2], d = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double free = reach(o, m[0], m[1], m[2], dx / d, dy / d, dz / d, d);
        boolean on = free > d - .4;
        float much = on ? .26f + .26f * lord.motion.extra * (.85f + .15f * (float) Math.sin(s.time * 5)) : .3f;
        if (on) free = d - .25;
        beam(s, m[0], m[1], m[2], m[0] + dx / d * free, m[1] + dy / d * free, m[2] + dz / d * free, .26f, .13f, much, much * .8f);
        if (on && lord.motion.extra > .7f) for (float n = dt * 26; n > Dust.R.nextFloat(); n--) {
            double k = Dust.R.nextDouble() * free;
            Dust.mote("ember", m[0] + dx / d * k + Dust.off(.12), m[1] + dy / d * k + Dust.off(.12), m[2] + dz / d * k + Dust.off(.12), dx / d * 5, dy / d * 5, dz / d * 5, .09, 0, 0xFFE8B0, 1, 2, 0, 0, .7);
        } else if (!on) s.motes.add(new Stage.Mote("glow", m[0] + dx / d * (free - .1), m[1] + dy / d * (free - .1), m[2] + dz / d * (free - .1), 1.3f, 0, 1, .75f, .4f, .55f, 1.3f));
    }

    private static double zOf(Seen o) {
        Places.Place p = Hoard.places().one("seat amaranth");
        return p == null ? o.z : p.z;
    }

    /** How far light gets that way before there is something in it. */
    private static double reach(Seen o, double ax, double ay, double az, double ux, double uy, double uz, double most) {
        for (double d = .6; d < most; d += .25) if (Ways.solid(o.foe.worldObj, ax + ux * d, ay + uy * d, az + uz * d)) return d;
        return most;
    }

    private static void beam(Stage s, double ax, double ay, double az, double bx, double by, double bz, float wa, float wb, float from, float to) {
        double[] at = new double[18];
        float[] wide = new float[6], much = new float[6];
        for (int i = 0; i < 6; i++) {
            double k = i / 5.0;
            at[i * 3] = ax + (bx - ax) * k;
            at[i * 3 + 1] = ay + (by - ay) * k;
            at[i * 3 + 2] = az + (bz - az) * k;
            wide[i] = (float) (wa + (wb - wa) * k);
            much[i] = (float) (from + (to - from) * k);
        }
        s.ribbons.add(new Stage.Ribbon(at, wide, much, 1, .74f, .36f, 1.1f));
        float[] thin = wide.clone(), more = much.clone();
        for (int i = 0; i < 6; i++) thin[i] *= .35f;
        s.ribbons.add(new Stage.Ribbon(at, thin, more, 1, .93f, .7f, 1.5f));
    }

    private static void noon(Seen o) {
        double g = o.y;
        Feel.flash(1, .9f, .62f, .5f, .5f);
        Feel.rattle(.5f);
        Fx.mark("ring", o.x, g, o.z, 1, 44, 0, 0xFFE8B0, .9, 1.8, .35);
        // Straight out from him, whichever way one looks.
        for (int i = 0; i < 22; i++) {
            double a = (i + Dust.R.nextDouble() * .6) * Math.PI * 2 / 22, up = Dust.off(.35), v = 24 + Dust.R.nextDouble() * 10;
            for (int k = 0; k < 4; k++) Dust.mote("glow", o.x, g + 1.6, o.z, Math.cos(a) * v * (1 - k * .13), up * v, Math.sin(a) * v * (1 - k * .13), .9 - k * .15, 1.2, k == 0 ? 0xFFF6DC : 0xFFD890, .9, 2, 0, .2, .3);
        }
        for (int i = 0; i < 90; i++) {
            double a = Dust.R.nextDouble() * 6.283, v = 8 + Dust.R.nextDouble() * 12;
            Dust.mote(i % 3 == 0 ? "star" : "ember", o.x, g + .5 + Dust.R.nextDouble() * 2, o.z, Math.cos(a) * v, Dust.off(1.5), Math.sin(a) * v, .3, -.2, i % 2 == 0 ? 0xFFF2C8 : 0xFFC868, 1, 2.3, 0, .6, .5);
        }
    }

    private static void amaranth(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        boolean over = (m.lost & com.hoard.engine.cast.Amaranth.DUSK) != 0;
        dusk += Math.max(-dt * .4f, Math.min(dt * .5f, (over ? 1 : 0) - dusk));
        // The evening goes out of the hall, and then there is only what the windows have.
        if (dusk > 0) {
            Places.Place p = Hoard.places().one("seat amaranth");
            boolean there = p != null && Math.hypot(p.x - o.x, p.z - o.z) < 40;
            s.mood.shadow(there ? p.x : o.x, there ? p.z : o.z, 60, dusk * .9f);
        }
        if (over) return;
        String act = m.act == null ? "" : m.act.name;
        float t = m.actTime, pulse = .85f + .15f * (float) Math.sin(m.time * 5);
        double[] sun = at(o, "sun");
        float lit = m.extra;
        s.lamps.add(new Stage.Lamp(sun[0], sun[1], sun[2], .5f + 1.3f * lit, .36f + .9f * lit, .14f + .36f * lit, 6 + 4 * lit));
        if (lit > .05f) s.motes.add(new Stage.Mote("glow", sun[0], sun[1], sun[2], 3.4f, 0, 1, .76f, .38f, .5f * lit * pulse, 1.5f));
        // A wound closes: one sees it go.
        if (lit > .7f) {
            o.actor.flashRed = 1;
            o.actor.flashGreen = .8f;
            o.actor.flashBlue = .42f;
            o.actor.flash = 1;
            o.actor.rim = .35f + .4f * pulse;
            for (float n = dt * 34; n > Dust.R.nextFloat(); n--) Dust.mote("ember", o.x + Dust.off(.7), o.y + .4 + Dust.R.nextDouble() * 2, o.z + Dust.off(.7), (o.x - s.x) * 0, .7 + Dust.R.nextDouble(), 0, .1, 0, 0xFFE2A0, 1, 2, -.3, .2, .8);
        }
        if ((m.lost & com.hoard.engine.cast.Amaranth.LIGHT) != 0 && o.actor.gone < .5f) {
            // It lies in the air as it would across a room with dust in it, past his hand and some way beyond the point.
            double[] a = at(o, "root 3"), b = at(o, "tip 3");
            double lx = b[0] - a[0], ly = b[1] - a[1], lz = b[2] - a[2];
            double[] along = new double[21];
            float[] wide = new float[7], much = new float[7], thin = new float[7], more = new float[7];
            for (int i = 0; i < 7; i++) {
                double k = -1.25 + i * .5;
                along[i * 3] = a[0] + lx * k;
                along[i * 3 + 1] = a[1] + ly * k;
                along[i * 3 + 2] = a[2] + lz * k;
                wide[i] = .17f + .035f * i;
                thin[i] = .09f;
                much[i] = (i == 0 || i == 6 ? 0 : i == 5 ? .22f : .38f) * pulse;
                more[i] = i == 0 || i == 6 ? 0 : .6f;
            }
            s.ribbons.add(new Stage.Ribbon(along, wide, much, 1, .42f, .14f, 1.1f));
            s.ribbons.add(new Stage.Ribbon(along, thin, more, 1, .72f, .36f, 1.4f));
            s.lamps.add(new Stage.Lamp(b[0], b[1], b[2], 1.3f, .92f, .4f, 7));
            for (float n = dt * 12; n > Dust.R.nextFloat(); n--) {
                double k = Dust.R.nextDouble() * 1.6 - .5;
                Dust.mote("dot", a[0] + lx * k + Dust.off(.14), a[1] + ly * k + Dust.off(.14), a[2] + lz * k + Dust.off(.14), Dust.off(.15), .1, Dust.off(.15), .035, 0, 0xFFE8B0, .9, 1.6, 0, .2, 1.1);
            }
        }
        if (act.equals("take") && t > .25f && t < 1.2f) {
            double[] h = at(o, "hand");
            float k = (float) soft((t - .25) / .5);
            beam(s, h[0] - 6, h[1] + 7, h[2], h[0], h[1], h[2], .5f, .14f, 0, .7f * k);
            s.lamps.add(new Stage.Lamp(h[0], h[1], h[2], 1.8f * k, 1.3f * k, .6f * k, 8));
        }
        if (act.equals("gaze")) {
            double a = Math.toRadians(o.yaw), ux = -Math.sin(a), uz = Math.cos(a), hx = o.x + ux * .9, hy = o.y + 1.3, hz = o.z + uz * .9;
            double d = reach(o, hx, hy, hz, ux, 0, uz, 24);
            boolean on = t > 1.35f && t < 3.9f;
            // First a thread, so that one sees where it will begin; then all of it.
            float k = on ? pulse : t > .5f && t < 1.35f ? .12f + .2f * (t - .5f) : 0, wide = on ? .8f : .07f;
            // It opens out of his breast, and is at its full width before it is an arm's length away.
            double near = Math.min(d, on ? 1.8 : .3);
            if (k > 0) {
                beam(s, hx - ux * .2, hy, hz - uz * .2, hx + ux * near, hy, hz + uz * near, .05f, wide, 0, k);
                beam(s, hx + ux * near, hy, hz + uz * near, hx + ux * d, hy, hz + uz * d, wide, wide, k, k);
                if (on) s.motes.add(new Stage.Mote("glow", hx, hy, hz, 1.6f, 0, 1, .86f, .55f, .9f * pulse, 2));
                if (on) s.motes.add(new Stage.Mote("glow", hx + ux * (d - .2), hy, hz + uz * (d - .2), 2.4f, 0, 1, .8f, .45f, .8f * pulse, 1.8f));
            }
            if (on) {
                for (double q = 1; q < d; q += 3) s.lamps.add(new Stage.Lamp(hx + ux * q, hy, hz + uz * q, 1.7f, 1.2f, .5f, 5));
                for (float n = dt * 120; n > Dust.R.nextFloat(); n--) {
                    double q = Dust.R.nextDouble() * d;
                    Dust.mote("ember", hx + ux * q + Dust.off(.4), hy + Dust.off(.4), hz + uz * q + Dust.off(.4), ux * 9, Dust.off(1), uz * 9, .14, 0, 0xFFE8B0, 1, 2.2, 0, .3, .5);
                }
                if (Dust.R.nextFloat() < dt * 14) Dust.stain("scorch", hx + ux * (d - .2), o.y + .05, hz + uz * (d - .2), .8, 0x140E0C, .6, 0, 6);
            }
        }
        if (act.equals("noon") && t < 1.25f) {
            double[] h = at(o, "hand");
            float k = t / 1.25f;
            s.lamps.add(new Stage.Lamp(h[0], h[1], h[2], 4 * k * k, 3 * k * k, 1.4f * k * k, 9 + 6 * k));
            s.motes.add(new Stage.Mote("glow", h[0], h[1], h[2], 1 + 4 * k, 0, 1, .85f, .5f, .8f * k, 2));
        }
    }
}
