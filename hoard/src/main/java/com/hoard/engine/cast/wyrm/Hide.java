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
        return new Paint() {
            private int letter(int f, int u, int v, int w) {
                boolean turned = face == Paint.WEST && f == Paint.EAST;
                if (f != face && !turned || v >= rows.length) return -1;
                int i = turned ? w - 1 - u : u;
                return i < rows[v].length() ? key.indexOf(rows[v].charAt(i)) : -1;
            }

            @Override
            public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
                int c = letter(f, u, v, w);
                return c >= 0 ? colours[c] : under.at(f, x, y, z, u, v, w, h);
            }

            @Override
            public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
                int c = letter(f, u / q, v / q, w / q);
                return c >= 0 ? colours[c] : under.close(q, f, x, y, z, u, v, w, h);
            }
        };
    }

    /**
     * What there is to see from two blocks away. A place on the skin along it and over it, in the small pixels, and which shade of its ramp is there;
     * returns how many half shades lighter it is than from far off, or {@link #CRACK}.
     */
    interface Grain {
        int at(int face, int a, int b, int shade, int v, int h);
    }

    static final int CRACK = 99;

    /** The colour half a shade or more away from one in a ramp. */
    static int half(int[] ramp, int i, int halves) {
        int k = Math.max(0, Math.min(ramp.length * 2 - 2, i * 2 + halves)), p = ramp[k / 2], q = ramp[(k + 1) / 2];
        return p == q ? p : (p >>> 1 & 0x7F7F7F) + (q >>> 1 & 0x7F7F7F) + (p & q & 0x010101) | 0xFF000000;
    }

    /** Dark skin that the light comes through when it is broken open. */
    static int crack(int rgb) {
        return rgb & 0xFFFFFF | Paint.SEAM << 24;
    }

    /**
     * A paint made for eight pixels to a block, for somebody standing next to it: the corners of its shapes are cut twice as fine, still hard, and
     * grain is laid on whatever is in one of these ramps.
     */
    static Paint near(Paint p, Grain grain, int[]... ramps) {
        return new Paint() {
            @Override
            public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
                return p.at(f, x, y, z, u, v, w, h);
            }

            /** The big pixel so many across and down the face from this one, or this one again if the face ends there. */
            private int beside(int f, int x, int y, int z, int u, int v, int w, int h, int right, int down) {
                if (u + right < 0 || u + right >= w) right = 0;
                if (v + down < 0 || v + down >= h) down = 0;
                boolean flat = f == UP || f == DOWN;
                int dx = flat || f == NORTH ? -right : f == SOUTH ? right : 0, dy = flat ? 0 : -down, dz = f == WEST ? right : f == EAST ? -right : f == UP ? -down : f == DOWN ? down : 0;
                return p.at(f, x + dx, y + dy, z + dz, u + right, v + down, w, h);
            }

            @Override
            public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
                int X = Math.floorDiv(x, q), Y = Math.floorDiv(y, q), Z = Math.floorDiv(z, q), U = u / q, V = v / q, W = w / q, H = h / q;
                int c = p.at(f, X, Y, Z, U, V, W, H);
                if (q == 2) {
                    // Where two shapes meet at a corner, the small pixel in the corner belongs to the neighbours if they agree.
                    int right = (u & 1) == 0 ? -1 : 1, down = (v & 1) == 0 ? -1 : 1;
                    int side = beside(f, X, Y, Z, U, V, W, H, right, 0), end = beside(f, X, Y, Z, U, V, W, H, 0, down);
                    if (side == end && side != c && beside(f, X, Y, Z, U, V, W, H, -right, 0) != side && beside(f, X, Y, Z, U, V, W, H, 0, -down) != end) c = side;
                }
                if (c >>> 24 != 255) return c;
                for (int[] r : ramps)
                    for (int i = 0; i < r.length; i++) {
                        if (r[i] != c) continue;
                        int much = grain.at(f, along(f, x, z), over(f, x, y, z), i, v, h);
                        return much == CRACK ? crack(r[0]) : much == 0 ? c : half(r, i, much);
                    }
                return c;
            }
        };
    }

    /** Which cracks open: about one patch in so many, and all of the cracks in that patch, so that they run on into each other. */
    static boolean open(int a, int b, int seed, int among) {
        return pick(Math.floorDiv(a + b / 3, 26), Math.floorDiv(b, 19), seed) % among == 0;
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
