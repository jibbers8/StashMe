package com.hoard.engine.cast.wyrm;

import com.hoard.engine.model.Paint;

/** Ways of painting scales, scutes, horn and skin, a pixel at a time. A ramp is a row of colours from the darkest to the lightest. */
final class Hide {
    private Hide() {
    }

    static int[] ramp(int... rgb) {
        int[] r = new int[rgb.length];
        for (int i = 0; i < r.length; i++) r[i] = rgb[i] >>> 24 == 0 ? 0xFF000000 | rgb[i] : rgb[i];
        return r;
    }

    static int of(int[] ramp, int i) {
        return ramp[i < 0 ? 0 : i >= ramp.length ? ramp.length - 1 : i];
    }

    /** The same colour, shining by itself this much (1 to 254). */
    static int glow(int rgb, int much) {
        return rgb & 0xFFFFFF | much << 24;
    }

    /** Along the body and up it, whichever side it is: where a pixel is on the skin. */
    static int along(int face, int x, int z) {
        return face == Paint.NORTH || face == Paint.SOUTH ? x : z;
    }

    static int over(int face, int x, int y, int z) {
        return face == Paint.UP || face == Paint.DOWN ? x : y;
    }

    static int wrap(int a, int n) {
        a %= n;
        return a < 0 ? a + n : a;
    }

    /** Overlapping scales, wide by high, each row half a scale along from the last: 1 on the lit upper edge, -1 in the shadow under it, 0 on the face of it. */
    static int scale(int a, int b, int wide, int high) {
        int row = Math.floorDiv(b, high), v = high - 1 - wrap(b, high), u = wrap(a + (row & 1) * (wide / 2), wide);
        // Round at its lower corners, where the one below shows through.
        boolean corner = v == high - 1 && (u == 0 || u == wide - 1);
        if (corner) return -2;
        if (v == high - 1) return -1;
        if (v == 0 && u > 0 && u < wide - 1) return 1;
        return u == wide - 1 && v > 0 ? -1 : 0;
    }

    /** One of a few numbers, always the same for the same place: for choosing which scales are a shade lighter. */
    static int pick(int a, int b, int seed) {
        int h = a * 374761393 + b * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    /** Horn: rings round it, lighter towards the end it is pointing to (the axis: 0 x, 1 y, 2 z; toward: 1 if the point is at the greater end). */
    static Paint horn(int[] ramp, int axis, int from, int length, boolean toGreater) {
        return (f, x, y, z, u, v, w, h) -> {
            int a = (axis == 0 ? x : axis == 1 ? y : z) - from;
            if (!toGreater) a = length - 1 - a;
            int i = 1 + a * (ramp.length - 2) / Math.max(1, length - 1);
            if (wrap(a, 3) == 0) i--;
            if (f == Paint.DOWN) i--;
            return of(ramp, i);
        };
    }

    static Paint plain(int rgb) {
        int c = rgb >>> 24 == 0 ? 0xFF000000 | rgb : rgb;
        return (f, x, y, z, u, v, w, h) -> c;
    }

    /**
     * A picture drawn by hand for one side of a box, over whatever paint is under it. Rows from the top, a letter a pixel; a letter that
     * is not in the key is left to the paint underneath. For the west side the front of the creature is on the left of the picture; the
     * east side is turned round to match, so that one drawing does for both.
     */
    static Paint drawn(Paint under, String key, int[] colours, int face, String... rows) {
        return (f, x, y, z, u, v, w, h) -> {
            boolean turned = face == Paint.WEST && f == Paint.EAST;
            if ((f == face || turned) && v < rows.length) {
                int i = turned ? w - 1 - u : u;
                if (i < rows[v].length()) {
                    int c = key.indexOf(rows[v].charAt(i));
                    if (c >= 0) return colours[c];
                }
            }
            return under.at(f, x, y, z, u, v, w, h);
        };
    }

    /** A straight piece from one place in a direction (which need not be one long), so long and so thick, square to it. Returns where it ends. */
    static double[] stick(com.hoard.engine.model.Model.Bone b, double[] from, double[] way, double length, int thick, Paint paint) {
        double l = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]), dx = way[0] / l, dy = way[1] / l, dz = way[2] / l;
        int long_ = Math.max(1, (int) Math.round(length));
        double mx = from[0] + dx * length / 2, my = from[1] + dy * length / 2, mz = from[2] + dz * length / 2;
        b.box(mx - thick / 2.0, my - long_ / 2.0, mz - thick / 2.0, thick, long_, thick, Math.toDegrees(Math.acos(dy)), Math.toDegrees(Math.atan2(dx, dz)), 0, paint);
        return new double[]{from[0] + dx * length, from[1] + dy * length, from[2] + dz * length};
    }

    static double[] v(double x, double y, double z) {
        return new double[]{x, y, z};
    }
}
