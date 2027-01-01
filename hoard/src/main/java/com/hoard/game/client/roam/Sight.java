package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Haunts;

import net.minecraft.util.MathHelper;

/** What can be seen from where, leaves and all, and what kind of ground is over there. */
public final class Sight {
    private Sight() {
    }

    private static int cell(double x, double y, double z) {
        return Hoard.land().cell(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    /** Whether there is a window here with nobody at home. */
    static boolean dark(double x, double y, double z) {
        return Vox.of(cell(x, y, z)) == Vox.PANE_DARK;
    }

    /** Whether nothing is in between. Two leaves, one behind the other, are as good as a wall. */
    static boolean clear(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = (int) (l * 2), leaves = 0;
        for (int i = 1; i < n; i++) {
            double k = i / (double) n;
            int c = cell(ax + dx * k, ay + dy * k, az + dz * k);
            Vox v = Vox.of(c);
            if (v.look == Vox.Look.SOLID && c >> 8 == 0) return false;
            if ((v.look == Vox.Look.LEAF || v.look == Vox.Look.SOLID) && ++leaves > 3) return false;
        }
        return true;
    }

    /** How far to the side of the middle of the picture, in degrees, more than 0 to the right. */
    static double aside(Stage s, double x, double z) {
        return MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-(x - s.x), z - s.z)) - s.yaw);
    }

    /** Whether it is in the picture, with nothing in front of it. */
    public static boolean seen(Stage s, double x, double y, double z) {
        double wide = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(s.fov / 2)) * s.width / Math.max(1, s.height)));
        if (Math.abs(aside(s, x, z)) > wide + 2) return false;
        double up = -Math.toDegrees(Math.atan2(y - s.y, Math.hypot(x - s.x, z - s.z)));
        return Math.abs(up - s.pitch) < s.fov / 2 + 4 && clear(s.x, s.y, s.z, x, y, z);
    }

    /** The ground out of doors in this column, or not a number where nobody could stand: water, a tree, a house. */
    static double ground(double x, double z, int high) {
        int cx = MathHelper.floor_double(x), cz = MathHelper.floor_double(z);
        if (cx < 4 || cz < 4 || cx > Land.SIZE - 5 || cz > Land.SIZE - 5) return Double.NaN;
        double g = Haunts.ground(Hoard.land(), cx, cz);
        int s = Ways.stand(Body.world(), cx, cz, (int) Math.round(g * 8), 1, 3, 0, high);
        if (s == Ways.NO || Ways.water(cx, s + 7 >> 3, cz) || Ways.water(cx, (s + 7 >> 3) - 1, cz)) return Double.NaN;
        return s / 8.0;
    }

    /** The top of open water in this column, near this height, or not a number. */
    static double water(double x, double y, double z) {
        int cx = MathHelper.floor_double(x), cz = MathHelper.floor_double(z);
        for (int cy = MathHelper.floor_double(y) + 4; cy > y - 26; cy--) {
            if (Ways.water(cx, cy, cz)) return Vox.of(Hoard.land().cell(cx, cy + 1, cz)) == Vox.AIR && Ways.water(cx, cy - 1, cz) ? cy + .86 : Double.NaN;
            if (Vox.of(Hoard.land().cell(cx, cy, cz)).solid) return Double.NaN;
        }
        return Double.NaN;
    }

    private static final boolean[] ROAD = new boolean[Vox.values().length], GREEN = new boolean[ROAD.length];

    static {
        for (Vox v : Vox.values()) {
            String n = v.name();
            ROAD[v.ordinal()] = n.contains("PATH") || n.contains("ROAD") || n.contains("COBBLE") || n.contains("PLANK") || n.contains("FLAG");
            GREEN[v.ordinal()] = n.contains("GRASS") || n.contains("LITTER") || n.contains("MOSS") || n.contains("HEATH") || n.contains("TURF") || n.contains("SNOW") || n.contains("DIRT") || n.contains("MEADOW");
        }
    }

    static boolean road(double x, double y, double z) {
        return ROAD[cell(x, y - .1, z) & 255];
    }

    static boolean green(double x, double y, double z) {
        return GREEN[cell(x, y - .1, z) & 255];
    }

    /** The highest leaf over this place, or not a number. */
    static double crown(double x, double y, double z) {
        double top = Double.NaN;
        for (int i = 2; i < 34; i++) if (Vox.of(cell(x, y + i, z)).name().endsWith("_LEAF")) top = Math.floor(y + i) + 1;
        return top;
    }

    /** The lowest leaf over this place that is well out of reach, or not a number. */
    public static double bough(double x, double y, double z) {
        for (int i = 3; i < 20; i++) {
            Vox v = Vox.of(cell(x, y + i, z));
            if (v.name().endsWith("_LEAF")) return Math.floor(y + i);
            if (v.solid) return Double.NaN;
        }
        return Double.NaN;
    }
}
