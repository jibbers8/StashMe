package com.hoard.rpg;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Roles;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertTrue;

public class AfootTest {
    static final double TICK = .05, GOING = .15, SEES = .25, TURNS = .15, SPRINT = 7.3, ASIDE = 5.6, BACK = 4.6;

    private static final Map<String, float[][][]> BULKS = new HashMap<String, float[][][]>();

    /** The boxes of a dragon at every tick of one of its moves, or null for anybody smaller. */
    private static float[][][] bulks(Foe f, Act act) {
        if (f.way != Foe.Way.DRAGON || !(Roles.of(f.id) instanceof Bulk)) return null;
        String key = f.id + act.name;
        if (BULKS.containsKey(key)) return BULKS.get(key);
        Bulk b = (Bulk) Roles.of(f.id);
        Motion m = new Motion();
        m.alert = 1;
        int n = (int) Math.ceil(act.end / TICK) + 2;
        float[][][] all = new float[n][][];
        for (int i = -40; i < n; i++) {
            m.time += TICK;
            if (i >= 0) {
                m.act = act;
                m.actTime = (float) (i * TICK);
            }
            float[][] now = b.bulk(m, null);
            if (i >= 0) {
                all[i] = new float[now.length][];
                for (int k = 0; k < now.length; k++) all[i][k] = now[k].clone();
            }
        }
        BULKS.put(key, all);
        return all;
    }

    /** As game.foe.Wyrm has it: what strikes is the head or the foot itself, and being right beside that is enough. */
    private static boolean touches(Foe f, String move, float[][] now, double right, double ahead) {
        String piece = move.equals("bite") || move.equals("gore") ? "head" : move.startsWith("claw") ? "forefoot" + move.substring(4) : move.equals("stomp") || move.equals("stamp") || move.equals("hammer") ? "forefoot" : null;
        if (piece == null) return false;
        double near = piece.equals("head") ? .8 : piece.equals("forefoot") ? 1.9 : 1.5;
        String[] names = ((Bulk) Roles.of(f.id)).bulks();
        for (int i = 0; i < names.length; i++) {
            if (!names[i].startsWith(piece)) continue;
            float[] b = now[i];
            double ox = Math.max(0, Math.max(b[0] - right, right - b[3])), oz = Math.max(0, Math.max(b[2] + ahead, -ahead - b[5])), oy = Math.max(0, b[1] - 1.8);
            if (Math.sqrt(ox * ox + oz * oz + oy * oy) < near) return true;
        }
        return false;
    }

    /** Whether he is hit who starts off this way (0: straight away from it) so many seconds in, at so many blocks a second. */
    static boolean hit(Foe f, Foe.Move m, Act act, double far, double runs, double way, double pace) {
        double px = 0, pz = far, x = 0, z = 0, yaw = 0, v = 0, leap = 0, gx = 0, gz = 0;
        float[][][] bulks = bulks(f, act);
        boolean dragon = f.way == Foe.Way.DRAGON;
        for (int i = 1; i * TICK <= act.end + 1e-6; i++) {
            double t = i * TICK, was = t - TICK;
            if (t > runs) v = Math.min(pace, v + pace * TICK / GOING);
            double dx0 = Math.sin(way) * v, dz0 = Math.cos(way) * v;
            px += dx0 * TICK;
            pz += dz0 * TICK;
            gx += (dx0 - gx) * .3;
            gz += (dz0 - gz) * .3;
            double middle = Math.hypot(px - x, pz - z), left = middle - f.wide / 2 - .3, much = act.moved((float) t) - act.moved((float) was);
            if (dragon) {
                // It finds its distance while it draws back, and then it goes in.
                much = m.throwing > 0 && t >= act.strike - .22 ? t <= act.strike + .03 ? m.throwing * 4 * TICK : 0 : t < act.strike && m.keeps > 0 ? Math.max(-7, Math.min(6.5, (middle - m.keeps) * 2.6)) * TICK : 0;
            } else if (act.flies() && Math.abs(much) > 1e-4) {
                if (act.moved((float) was) == 0) leap = Math.max(.45, Math.min(1.4, (left - .5) / Math.max(.5, act.moved(act.end))));
                much = Math.min(much * leap, Math.max(0, left - .5));
            } else if (much > 0) much = Math.min(much, Math.max(0, left - .4));
            x += Math.sin(yaw) * much;
            z += Math.cos(yaw) * much;
            if (t < m.settles(act.strike)) {
                double lead = dragon ? 0 : Math.min(.45, act.strike - t) * .9, to = Math.atan2(px + gx * lead - x, pz + gz * lead - z), d = Math.IEEEremainder(to - yaw, Math.PI * 2), most = Math.toRadians(m.track) * TICK;
                yaw += Math.max(-most, Math.min(most, d * .45));
            }
            if (t >= act.strike - 1e-6 && was < Math.max(act.spent, act.strike + .05)) {
                double dx = px - x, dz = pz - z;
                if (bulks != null && touches(f, m.act, bulks[Math.min(i, bulks.length - 1)], dx * Math.cos(yaw) - dz * Math.sin(yaw), dx * Math.sin(yaw) + dz * Math.cos(yaw))) return true;
                double d = Math.hypot(dx, dz) - .3, a = Math.abs(Math.IEEEremainder(Math.atan2(dx, dz) - yaw - Math.toRadians(m.aside), Math.PI * 2));
                if (d <= act.reach * f.scale && Math.toDegrees(a) <= act.wide / 2 + Math.toDegrees(Math.atan2(.3, Math.max(.3, d + .3)))) return true;
            }
        }
        return false;
    }

    /** Whether there is a way out on foot for somebody who understands so many seconds in. */
    static boolean out(Foe f, Foe.Move m, Act act, double far, double sees) {
        for (int i = 0; i <= 6; i++) for (int side = -1; side <= 1; side += 2) {
            double way = side * i * Math.PI / 10;
            if (!hit(f, m, act, far, sees, way, i < 4 ? BACK : ASIDE) || !hit(f, m, act, far, sees + TURNS, way, SPRINT)) return true;
        }
        return false;
    }

    /** From how near to how far off its middle it may begin this. */
    static double nearest(Foe f, Foe.Move m) {
        return f.way == Foe.Way.DRAGON ? 7 : m.from + f.wide / 2 + .3;
    }

    static double farthest(Foe f, Foe.Move m) {
        return f.way == Foe.Way.DRAGON ? Math.max(8, m.keeps + 3) : Math.max(m.from, m.to) + f.wide / 2 + .3;
    }

    static double latest(Foe f, Foe.Move m, Act act) {
        for (double late = 0; late <= act.strike + 1e-6; late += .05) {
            boolean all = true;
            for (double d = nearest(f, m); d <= farthest(f, m) + 1e-6 && all; d += .25) all = out(f, m, act, d, act.strike - late);
            if (all) return late;
        }
        return -1;
    }

    @Test
    public void table() {
        for (Foe f : Foe.all()) for (Foe.Move m : f.moves) {
            if (m.shot != null || m.act.equals("gore") && f.way == Foe.Way.DRAGON) continue;
            Act a = Roles.act(f.id, m.act, m.lunge);
            double l = latest(f, m, a);
            System.out.printf("%-14s %-8s %s strike %.2f spent %.2f end %.2f reach %.1f wide %3.0f track %3.0f x%.1f | %.2f before, %.2f after start %s%n", f.id, m.act, m.red ? "RED" : "   ", a.strike, a.spent, a.end, a.reach, a.wide, m.track, f.scale, l, a.strike - l, l < 0 ? "NEVER" : a.strike - l < SEES ? "TOO SOON" : "");
        }
    }
}
