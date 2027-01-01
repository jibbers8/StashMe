package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Haunts;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Looks for the right note and the right place for it: somewhere on our way, with something to come out from behind of. A little every frame, so that nobody notices. */
final class Finder {
    private static final Random R = new Random();
    private static final int TRIES = 130;
    private final List<Note> list = new ArrayList<Note>();
    private int tried;
    private String lately = "";

    void again() {
        list.clear();
        tried = 0;
    }

    /** The part of the country we are in, or "". */
    static String region(double x, double z) {
        Places.Place best = null;
        for (Places.Place p : Hoard.places().like("region ")) if ((p.x - x) * (p.x - x) + (p.z - z) * (p.z - z) < p.size * p.size && (best == null || p.size < best.size)) best = p;
        return best == null ? "" : best.name.substring(7);
    }

    private static boolean town(double x, double z) {
        for (Places.Place h : Hoard.places().like("hearth")) if (Math.hypot(h.x - x, h.z - z) < 24) return true;
        return false;
    }

    /** Those that would do here, the longest unseen first, more or less. */
    private void gather(double clock, String region, float heading, String only) {
        final java.util.Map<Note, Double> worth = new java.util.HashMap<Note, Double>();
        for (Note n : Notes.ALL) {
            n.heading = heading;
            if (only != null ? !n.id.equals(only) : !n.where.isEmpty() && !(" " + n.where + " ").contains(" " + region + " ")) continue;
            if (!n.may() || only == null && clock - n.last < 600) continue;
            // Two of a kind one after the other look like a habit.
            worth.put(n, R.nextDouble() + (n.last < 0 ? 0 : .5) + (n.family().equals(lately) ? 2 : 0));
        }
        list.addAll(worth.keySet());
        java.util.Collections.sort(list, (a, b) -> Double.compare(worth.get(a), worth.get(b)));
    }

    /** One that is ready to begin, or null for not yet. */
    Note look(Stage s, EntityPlayerSP p, double clock, float heading, boolean far, String only) {
        if (list.isEmpty()) gather(clock, region(p.posX, p.posZ), heading, only);
        if (list.isEmpty()) return null;
        Note n = list.get(0);
        for (int i = 0; i < 6; i++) if (place(n, s, p, heading, far, tried++ < TRIES * .6)) {
            lately = n.family();
            again();
            return n;
        }
        if (tried > TRIES) {
            list.remove(0);
            tried = 0;
        }
        return null;
    }

    private boolean place(Note n, Stage s, EntityPlayerSP p, float heading, boolean far, boolean choosy) {
        if (n.how == Note.AIR) {
            n.x = p.posX;
            n.y = p.posY;
            n.z = p.posZ;
            n.yaw = heading + 180;
            // We may have turned since it was put on the list.
            n.heading = heading;
            return n.may() && n.fits();
        }
        // In the left and the middle of the picture: our weapon is in front of the rest.
        double side = Math.max(-42, Math.min(choosy ? 9 : 42, R.nextGaussian() * 20 - 8)), least = far ? Math.max(n.least, n.most * .6) : n.least, most = n.most;
        // Between houses it is dusk already, and nobody makes out a hen at thirty blocks.
        if (n.how != Note.AIR && n.most < 60 && region(p.posX, p.posZ).contains("wick")) {
            most = Math.min(most, 16);
            least = Math.min(least, 8);
        }
        double a = Math.toRadians(heading + side), d = least + (most - least) * R.nextDouble();
        double on = n.how == Note.WAITS ? 6 + R.nextDouble() * 10 : 0, h = Math.toRadians(heading);
        // Where our eyes are now, and where they will be in a moment if we go on as we do.
        double ex = p.posX - Math.sin(h) * on, ez = p.posZ + Math.cos(h) * on, ey = s.y;
        if (on > 0) {
            double g = Sight.ground(ex, ez, 2);
            if (Double.isNaN(g) || Math.abs(g - p.posY) > 6) return false;
            ey = g + 1.62;
        }
        double x = Math.floor(ex - Math.sin(a) * d) + .5, z = Math.floor(ez + Math.cos(a) * d) + .5, y;
        if (n.how == Note.WATER) {
            y = Sight.water(x, p.posY, z);
            if (Double.isNaN(y) || Double.isNaN(Sight.water(x + 2, y, z)) || Double.isNaN(Sight.water(x - 2, y, z)) || Double.isNaN(Sight.water(x, y, z + 2)) || Double.isNaN(Sight.water(x, y, z - 2))) return false;
        } else {
            y = Sight.ground(x, z, n.high);
            if (Double.isNaN(y)) return false;
        }
        if (Math.abs(y - p.posY) > 8 + d * .3) return false;
        if (n.road && !Sight.road(x, y, z) || n.green && !Sight.green(x, y, z)) return false;
        boolean smoke = n.how == Note.WAITS && n.least >= 40;
        double see = smoke ? 13 : .9;
        if (!Sight.clear(ex, ey, ez, x, y + see, z)) return false;
        if (n.how == Note.WAITS && Sight.seen(s, x, y + (smoke ? 1 : see), z)) return false;
        // Dark on dark is nothing at all: it stands against the sky, or the sun is on it.
        if (choosy && !smoke && n.how != Note.WATER && !against(x, y, z, a, (y + 1 - ey) / d) && (n.sky || !sunny(x, y, z))) return false;
        // Not where the goblins live, and not among houses unless that is where it belongs.
        for (Haunts.Camp c : Haunts.all()) if (c.x > 1 && !c.name.startsWith("wild") && Math.hypot(c.x - x, c.z - z) < 20) return false;
        if (town(x, z) && !n.where.contains("wick")) return false;
        n.x = x;
        n.y = y;
        n.z = z;
        n.yaw = (float) Math.toDegrees(Math.atan2(-(ex - x), ez - z));
        if (!n.fits()) return false;
        if (n.how == Note.COMES) return cover(n, s);
        double r = Math.toRadians(n.yaw);
        n.inX = x + Math.cos(r) * 10;
        n.inZ = z + Math.sin(r) * 10;
        n.outX = x - Math.cos(r) * 10;
        n.outZ = z - Math.sin(r) * 10;
        return true;
    }

    /** Behind it there is nothing but air. */
    private static boolean against(double x, double y, double z, double a, double up) {
        for (int k = 6; k < 70; k += 8) {
            double bx = x - Math.sin(a) * k, bz = z + Math.cos(a) * k;
            if (bx < 4 || bz < 4 || bx > 1019 || bz > 1019) return true;
            if (Haunts.ground(Hoard.land(), (int) bx, (int) bz) > y + 1 + up * k) return false;
        }
        return true;
    }

    /** From here one can see the sun, or as much of the way there as matters. */
    private static boolean sunny(double x, double y, double z) {
        double r = Math.toRadians(Notes.SUN);
        return Sight.clear(x, y + 1, z, x - Math.sin(r) * 42, y + 1 + 42 * .345, z + Math.cos(r) * 42);
    }

    /** Something to come out from behind of, on one side, and somewhere to go on the other. */
    private boolean cover(Note n, Stage s) {
        boolean in = false;
        double ia = 0;
        for (int i = 0; i < 26; i++) {
            double a = R.nextDouble() * Math.PI * 2, l = 7 + R.nextDouble() * 9;
            if (in && Math.cos(a - ia) > -.3) a += Math.PI;
            double x = Math.floor(n.x + Math.cos(a) * l) + .5, z = Math.floor(n.z + Math.sin(a) * l) + .5, y = Sight.ground(x, z, n.high);
            if (Double.isNaN(y) || Math.abs(y - n.y) > 5 || Math.hypot(x - s.x, z - s.z) < 9) continue;
            boolean hidden = !Sight.seen(s, x, y + 1.3, z) && !Sight.seen(s, x, y + .3, z);
            if (!hidden && (!in || i < 20)) continue;
            if (!in && n.tail > 0) {
                // And hidden for the last of them too.
                boolean open = false;
                for (double k = n.tail; k > 0; k -= 3) {
                    double tx = x + Math.cos(a) * k, tz = z + Math.sin(a) * k, ty = Sight.ground(tx, tz, n.high);
                    open |= Double.isNaN(ty) || Sight.seen(s, tx, ty + 1, tz);
                }
                if (open) continue;
            }
            if (!Ways.straight(Body.world(), in ? n.x : x, in ? n.y : y, in ? n.z : z, in ? x : n.x, in ? z : n.z, 0, n.high, false)) continue;
            if (in) {
                n.outX = x;
                n.outZ = z;
                return true;
            }
            in = true;
            ia = a;
            n.inX = x;
            n.inZ = z;
        }
        return false;
    }
}
