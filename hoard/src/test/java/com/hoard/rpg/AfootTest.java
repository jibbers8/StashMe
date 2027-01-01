package com.hoard.rpg;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Roles;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * There is no getting through a blow any more, so there has to be a way round each that no guard holds against. Here somebody stands in the worst place, takes
 * a quarter of a second to understand, and then walks back or aside at once, or turns round and sprints. How blows turn, go forward and reach is as
 * game.foe.EntityFoe and Wyrm have it. Rings along the ground are for jumping and are not reckoned here.
 */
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

    /** Dirge is fought with water to the knees. */
    static double ground(Foe f) {
        return f.id.equals("dirge") ? Rise.WADES : 1;
    }

    /** Whether there is a way out on foot for somebody who understands so many seconds in. */
    static boolean out(Foe f, Foe.Move m, Act act, double far, double sees) {
        for (int i = 0; i <= 6; i++) for (int side = -1; side <= 1; side += 2) {
            double way = side * i * Math.PI / 10;
            if (!hit(f, m, act, far, sees, way, (i < 4 ? BACK : ASIDE) * ground(f)) || !hit(f, m, act, far, sees + TURNS, way, SPRINT * ground(f))) return true;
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

    /** When somebody has seen what is coming: a good moment after it has begun, and for a blow with a side to it not before it has stopped turning with him. */
    private static double seen(Foe.Move m, Act act) {
        return act.wide >= 300 ? SEES + .15 : m.settles(act.strike) + SEES;
    }

    /** No guard holds against the red ones. So whoever has understood can always walk, or turn round and run. */
    @Test
    public void everyRedOneHasAWayOut() {
        StringBuilder none = new StringBuilder();
        for (Foe f : Foe.all()) for (Foe.Move m : f.moves) {
            if (!m.red || m.shot != null || m.act.equals("gore") && f.way == Foe.Way.DRAGON) continue;
            Act act = Roles.act(f.id, m.act, m.lunge);
            for (double d = nearest(f, m); d <= farthest(f, m) + 1e-6; d += .25) {
                // And no harm in having been quicker than that.
                for (double s : new double[]{seen(m, act), SEES}) if (!out(f, m, act, d, s)) none.append(String.format("%n%s, %s: from %.2f away, %.2f after it began", f.id, m.act, d, s));
            }
        }
        assertEquals("No way out on foot:" + none, 0, none.length());
    }

    /** A dragon's teeth and claws a guard does hold, for them that have the breath for it. But they too can be walked out of. */
    @Test
    public void aDragonCanBeWalkedAwayFrom() {
        for (Foe f : Foe.all()) for (Foe.Move m : f.moves) {
            if (f.way != Foe.Way.DRAGON || m.red || m.shot != null) continue;
            Act act = Roles.act(f.id, m.act, m.lunge);
            for (double d = nearest(f, m); d <= farthest(f, m) + 1e-6; d += .5) assertTrue(f.id + ", " + m.act + ": no way out on foot from " + d, out(f, m, act, d, SEES));
        }
    }

    /** From the very middle of whatever comes up out of the ground. */
    @Test
    public void risesCanBeWalkedOutOf() {
        for (Rise r : Rise.values()) {
            double far = Math.max(BACK * (r.wait - SEES - GOING / 2), SPRINT * (r.wait - SEES - TURNS - GOING / 2));
            if (r.kind.equals("spout")) far *= Rise.WADES;
            assertTrue(r + ": only " + far, far > r.wide + .2);
        }
    }

    /** Whether a dragon that comes at him with all of itself gets him, as game.foe.Hawthorn and Kiln have it. */
    static boolean run(Foe f, Rush r, double far, double sees, double way, double pace) {
        double px = 0, pz = far, x = 0, z = 0, yaw = 0, v = 0, going = 0, gores = -1, closest = 99;
        Act act = r == Rush.CHARGE ? Roles.act(f.id, "gore") : null;
        for (int i = 1; i < 80; i++) {
            double t = i * TICK;
            if (t > sees) v = Math.min(pace, v + pace * TICK / GOING);
            px += Math.sin(way) * v * TICK;
            pz += Math.cos(way) * v * TICK;
            double to = Math.IEEEremainder(Math.atan2(px - x, pz - z) - yaw, Math.PI * 2), d = Math.hypot(px - x, pz - z), most = Math.toRadians(gores >= 0 ? 0 : r.turn(t)) * TICK;
            yaw += Math.max(-most, Math.min(most, to));
            double wants = gores >= .5 ? 0 : gores >= 0 ? 11 : r.pace(t);
            going = r == Rush.ROLL ? wants : Math.min(wants, going + .9);
            x += Math.sin(yaw) * going * TICK;
            z += Math.cos(yaw) * going * TICK;
            if (t < r.sets) continue;
            if (r == Rush.CHARGE) {
                closest = Math.min(closest, d);
                if (gores < 0) {
                    if (d < 11.4 && Math.toDegrees(Math.abs(to)) < 20) gores = 0;
                    if (d > closest + 3.5) return false;
                    continue;
                }
                gores += TICK;
                if (gores < act.strike || gores > act.spent) continue;
                d = Math.hypot(px - x, pz - z) - .3;
                to = Math.toDegrees(Math.abs(Math.IEEEremainder(Math.atan2(px - x, pz - z) - yaw, Math.PI * 2)));
                if (d <= act.reach && to <= act.wide / 2 + Math.toDegrees(Math.atan2(.3, Math.max(.3, d + .3)))) return true;
                float[][] now = bulks(f, act)[(int) Math.round(gores / TICK)];
                double dx = px - x, dz = pz - z;
                if (touches(f, "gore", now, dx * Math.cos(yaw) - dz * Math.sin(yaw), dx * Math.sin(yaw) + dz * Math.cos(yaw))) return true;
            } else {
                if (t > r.sets + (r == Rush.ROLL ? 2.2 : 1.4)) return false;
                double ahead = r == Rush.ROLL ? .6 : 2.4, wide = r == Rush.ROLL ? 2.9 : 2.8;
                if (Math.hypot(px - x - Math.sin(yaw) * ahead, pz - z - Math.cos(yaw) * ahead) <= wide) return true;
            }
        }
        return false;
    }

    static boolean aside(Foe f, Rush r, double far, double sees) {
        for (int i = 2; i <= 6; i++) for (int side = -1; side <= 1; side += 2) {
            double way = side * i * Math.PI / 10;
            if (!run(f, r, far, sees, way, i < 4 ? BACK : ASIDE) || !run(f, r, far, sees + TURNS, way, SPRINT)) return true;
        }
        return false;
    }

    /** Gored, rolled over or slid into: not if he waits until it has made up its mind, and not if he runs at once. */
    @Test
    public void rushesCanBeSteppedOutOf() {
        for (Rush r : new Rush[]{Rush.CHARGE, Rush.ROLL, Rush.SLIDE}) for (double far = r.from - (r == Rush.CHARGE ? 3 : 0); far < r.from + 9; far++) {
            Foe f = Foe.of(r == Rush.CHARGE ? "hawthorn" : "kiln");
            for (double s = SEES; s <= r.sets - r.sure + SEES + 1e-6; s += .05) assertTrue((r == Rush.CHARGE ? "the charge" : r == Rush.ROLL ? "the roll" : "the slide") + " from " + far + ", run from it after " + s, aside(f, r, far, s));
        }
    }

    /** Whether a breath drawn across the floor ever burns him. He goes straight (0: away), or keeps circling it at the same distance. */
    static boolean burnt(Sweep s, double far, double sees, double way, double pace, boolean circles) {
        double px = 0, pz = far, yaw = 0, v = 0;
        for (int i = 1; i * TICK < s.until; i++) {
            double t = i * TICK, now = Math.atan2(px, pz);
            if (t > sees) v = Math.min(pace, v + pace * TICK / GOING);
            double a = circles ? now + Math.signum(way) * Math.PI / 2 : way;
            px += Math.sin(a) * v * TICK;
            pz += Math.cos(a) * v * TICK;
            double to = Math.toDegrees(Math.IEEEremainder(Math.atan2(px, pz) - Math.toRadians(yaw), Math.PI * 2)), most = s.turn(t) * TICK;
            yaw += Math.max(-most, Math.min(most, to));
            to = Math.toDegrees(Math.IEEEremainder(Math.atan2(px, pz) - Math.toRadians(yaw), Math.PI * 2));
            if (s.burns(t) && Math.hypot(px, pz) <= s.far && Math.abs(to - s.at(t)) <= s.half) return true;
        }
        return false;
    }

    static boolean unburnt(Sweep s, double far, double sees) {
        double on = s == Sweep.DIRGE ? Rise.WADES : 1;
        for (int i = 0; i <= 10; i++) for (int side = -1; side <= 1; side += 2) {
            double way = side * (i + .01) * Math.PI / 10;
            if (!burnt(s, far, sees + TURNS, way, SPRINT * on, false) || i < 4 && !burnt(s, far, sees, way, BACK * on, false) || i == 5 && (!burnt(s, far, sees, way, ASIDE * on, true) || !burnt(s, far, sees + TURNS, way, SPRINT * on, true))) return true;
        }
        return false;
    }

    @Test
    public void breathsCanBeRunRound() {
        Sweep[] all = {Sweep.HAWTHORN, Sweep.DIRGE, Sweep.KILN};
        for (int k = 0; k < 3; k++) for (double far = k == 2 ? 6 : 7; far < all[k].far + 1; far++) assertTrue("breath " + k + " from " + far, unburnt(all[k], far, SEES + .15));
    }
}
