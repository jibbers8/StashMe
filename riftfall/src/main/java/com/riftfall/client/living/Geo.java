package com.riftfall.client.living;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Builds models out of boxes and stepped leaves, sixteen pixels to a block, so that whatever grows in a room is drawn by the same
 * hand as its walls. Shapes are asked for as if they were round and come out as near to that as whole pixels allow. Lengths are
 * blocks, and +y is up.
 */
final class Geo {
    /** Order of the swatches in textures/living/flora.png, which tools/riftart/city.py draws. */
    static final int LEAF = 0, BLADE = 1, SOLAR = 2, PETAL = 3, BARK = 4, STEM = 5, FLESH = 6, CERAMIC = 7, COPPER = 8, GLASS = 9, GLOW = 10, MOSS = 11, TOOTH = 12,
            CABLE = 13, EYE = 14, CIRCUIT = 15, WOOD = 16, CLOTH = 17, FERN = 18, GRASS = 19, IVY = 20, GULLET = 21, FLOWER = 22, POD = 23, CHITIN = 24, WING = 25, FUR = 26,
            HIVE = 27, HONEY = 28, SKIN = 29, RUST = 30, DARK = 31, PANE = 32, PANE_DARK = 33, SIGN = 34, LITTER = 35, VERDIGRIS = 36, SLATE = 37, ROOT = 38, EYELET = 39, SAP = 40, SHELF = 41, FROND = 42,
            MOWN = 43, MOWN_AWAY = 44, CUT = 45, ROLLED = 46, TICKET = 48, LOCKER = 49, CELLS = 50, IRIS = 51, GLAZE = 52, LOCKERS = 53;
    /** And from the end of the sheet. */
    static final int COB = 58, LOAM = 59, GRIME = 60, PEGS = 61, TALLY = 62, PATCHWORK = 63;
    /** Pixels to a side of a swatch, and swatches to a side of the sheet. */
    private static final int CELL = 32, ROW = 8;
    private static final int WIDE = 16;
    private float[] v = new float[WIDE * 256];
    private int[] tri = new int[1024];
    int points, corners;

    private Place at = new Place();
    private final Deque<Place> kept = new ArrayDeque<Place>();
    private int swatch;
    private float r = 1, g = 1, b = 1, glow, root, tip, sway, wallX, wallZ, flex, chestX, chestZ, chest;

    // ---- where and how

    Place at() {
        return at;
    }

    Geo push() {
        kept.push(new Place().set(at));
        return this;
    }

    Geo pop() {
        at = kept.pop();
        return this;
    }

    /** Swatches that are only light and dark, and take the colour they are given. The rest have their own. */
    private static final long GREY = 1L << LEAF | 1L << BLADE | 1L << PETAL | 1L << STEM | 1L << CLOTH | 1L << FERN | 1L << GRASS | 1L << IVY | 1L << FLOWER | 1L << POD | 1L << WING | 1L << SKIN | 1L << LITTER | 1L << FROND | 1L << GLAZE;

    Geo skin(int swatch, int rgb) {
        if (swatch == BARK) swatch = ROOT;
        this.swatch = swatch;
        if ((GREY >> swatch & 1) == 0) rgb = 0xFFFFFF;
        r = (rgb >> 16 & 255) / 255f;
        g = (rgb >> 8 & 255) / 255f;
        b = (rgb & 255) / 255f;
        glow = 0;
        return this;
    }

    Geo glow(double v) {
        glow = (float) v;
        return this;
    }

    /** How freely it bends at its near end and its far one. */
    /** What follows hangs on a wall that faces the way this now faces, and goes where it goes. */
    /** What follows is part of a trunk that stands here, and goes out and in from the middle of it. */
    Geo chest(double x, double z, double flex) {
        chestX = (float) x;
        chestZ = (float) z;
        chest = (float) flex;
        return this;
    }

    Geo hang(double flex) {
        wallX = at.nx(0, 0, 1);
        wallZ = at.nz(0, 0, 1);
        this.flex = (float) flex;
        return this;
    }

    Geo bend(double root, double tip) {
        this.root = (float) root;
        this.tip = (float) tip;
        sway = 0;
        return this;
    }

    /** Bends more the further it is above where the model stands, or with a negative number, below. */
    Geo sway(double perBlock) {
        sway = (float) perBlock;
        return this;
    }

    // ---- points

    int point(double x, double y, double z, double nx, double ny, double nz, double u, double w, double along) {
        if ((points + 1) * WIDE > v.length) v = Arrays.copyOf(v, v.length * 2);
        int i = points * WIDE;
        float fx = (float) x, fy = (float) y, fz = (float) z, ax = (float) nx, ay = (float) ny, az = (float) nz;
        v[i] = at.px(fx, fy, fz);
        float high = v[i + 1] = at.py(fx, fy, fz);
        v[i + 2] = at.pz(fx, fy, fz);
        float px = at.nx(ax, ay, az), py = at.ny(ax, ay, az), pz = at.nz(ax, ay, az), l = (float) Math.sqrt(px * px + py * py + pz * pz) + 1e-6f;
        v[i + 3] = px / l;
        v[i + 4] = py / l;
        v[i + 5] = pz / l;
        v[i + 6] = sway != 0 ? Math.max(0, high * sway) : root + (tip - root) * (float) along;
        v[i + 7] = (swatch % ROW + (float) Math.max(.002, Math.min(.998, u))) / ROW;
        v[i + 8] = (swatch / ROW + (float) Math.max(.002, Math.min(.998, w))) / ROW;
        v[i + 9] = r;
        v[i + 10] = g;
        v[i + 11] = b;
        v[i + 12] = glow;
        float ox = v[i] - chestX, oz = v[i + 2] - chestZ, far = (float) Math.sqrt(ox * ox + oz * oz) + .01f;
        v[i + 13] = chest > 0 ? ox / far : wallX;
        v[i + 14] = chest > 0 ? oz / far : wallZ;
        v[i + 15] = chest > 0 ? chest * Math.min(1, rise(v[i + 1])) : flex;
        return points++;
    }

    /** Nothing moves where it meets the floor. */
    private float rise(float y) {
        return Math.max(0, (y - 64) * .8f);
    }

    void face(int a, int b, int c) {
        if (corners + 3 > tri.length) tri = Arrays.copyOf(tri, tri.length * 2);
        tri[corners++] = a;
        tri[corners++] = b;
        tri[corners++] = c;
    }

    void quad(int a, int b, int c, int d) {
        face(a, b, c);
        face(a, c, d);
    }

    // ---- shapes

    /** Counts boxes, so that no two next to each other show the same piece of a swatch. */
    private int turn;

    /** Pixels to a unit, as things are now scaled. */
    private double dense() {
        float[] m = at.m;
        return 16 * Math.cbrt(Math.abs(m[0] * (m[5] * m[10] - m[6] * m[9]) - m[4] * (m[1] * m[10] - m[2] * m[9]) + m[8] * (m[1] * m[6] - m[2] * m[5])));
    }

    /** To the nearest pixel, and never to nothing. */
    private static double snap(double v, double k) {
        return Math.max(1, Math.round(v * k)) / k;
    }

    /**
     * A box with its own axes: x and y across, z the way its grain runs.
     *
     * @param t0 how far along the whole the near end is, for bending
     * @param mid pixel its middle falls on, for things with a line up the middle, or a negative number
     * @param run pixel its far end falls on, or a negative number
     */
    private void brick(double[] o, double[] x, double[] y, double[] z, double x0, double x1, double y0, double y1, double z0, double z1, double t0, double t1, double mid, double run) {
        double k = dense();
        double[][] ax = {x, y, z}, lim = {{x0, x1}, {y0, y1}, {z0, z1}};
        turn++;
        for (int n = 0; n < 3; n++) {
            int a = n == 0 ? 1 : 0, b = n == 2 ? 1 : 2;
            double wide = (lim[a][1] - lim[a][0]) * k, high = (lim[b][1] - lim[b][0]) * k;
            if (wide < .05 || high < .05) continue;
            double u0 = mid >= 0 && a == 0 ? mid + lim[0][0] * k : Math.floor(((turn * 7 + n * 5) % 13) / 13. * Math.max(0, CELL - wide + .99));
            double v0 = run >= 0 && b == 2 ? run : Math.floor(((turn * 11 + n * 3) % 17) / 17. * Math.max(0, CELL - high + .99));
            if (v0 + high > CELL) v0 = Math.max(0, CELL - high);
            boolean flat = lim[n][1] - lim[n][0] < 1e-4;
            for (int s = flat ? 1 : 0; s < 2; s++) {
                int f = points;
                for (int i = 0; i < 4; i++) {
                    double[] c = new double[3];
                    int ia = i == 0 || i == 3 ? 0 : 1, ib = i < 2 ? 0 : 1;
                    c[n] = lim[n][s];
                    c[a] = lim[a][ia];
                    c[b] = lim[b][ib];
                    double sg = s == 0 ? -1 : 1;
                    point(o[0] + x[0] * c[0] + y[0] * c[1] + z[0] * c[2], o[1] + x[1] * c[0] + y[1] * c[1] + z[1] * c[2], o[2] + x[2] * c[0] + y[2] * c[1] + z[2] * c[2],
                            ax[n][0] * sg, ax[n][1] * sg, ax[n][2] * sg, (u0 + ia * wide) / CELL, (v0 + (1 - ib) * high) / CELL, n == 2 ? s == 0 ? t0 : t1 : ib == 0 ? t0 : t1);
                }
                quad(f, f + 1, f + 2, f + 3);
            }
        }
    }

    private static final double[] O = {0, 0, 0}, X = {1, 0, 0}, Y = {0, 1, 0}, Z = {0, 0, 1};

    /** From corner to corner, with its grain upright. Cut up if it is longer than its picture. */
    Geo block(double x0, double y0, double z0, double x1, double y1, double z1) {
        double most = CELL / dense() + 1e-6;
        int a = (int) Math.ceil((x1 - x0) / most - 1e-6), b = (int) Math.ceil((y1 - y0) / most - 1e-6), c = (int) Math.ceil((z1 - z0) / most - 1e-6);
        for (int i = 0; i < Math.max(1, a); i++) for (int j = 0; j < Math.max(1, b); j++) for (int k = 0; k < Math.max(1, c); k++)
            brick(O, X, Z, Y, x0 + i * most, Math.min(x1, x0 + (i + 1) * most), z0 + k * most, Math.min(z1, z0 + (k + 1) * most), y0 + j * most, Math.min(y1, y0 + (j + 1) * most), 0, 1, -1, -1);
        return this;
    }

    /** The same in whole pixels, as a modeller would write it. */
    Geo px(double x0, double y0, double z0, double x1, double y1, double z1) {
        return block(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }

    /** Centred. */
    Geo box(double w, double h, double d) {
        double k = dense();
        w = snap(w, k) / 2;
        h = snap(h, k) / 2;
        d = snap(d, k) / 2;
        return block(-w, -h, -d, w, h, d);
    }

    /** A picture on a flat surface facing +z, with x and y its lower left corner. All of its swatch, or a part given in pixels. */
    Geo sheet(double x, double y, double z, double w, double h, double u0, double v0, double u1, double v1) {
        int f = point(x, y, z, 0, 0, 1, u0 / CELL, v1 / CELL, 0);
        point(x + w, y, z, 0, 0, 1, u1 / CELL, v1 / CELL, 0);
        point(x + w, y + h, z, 0, 0, 1, u1 / CELL, v0 / CELL, 1);
        point(x, y + h, z, 0, 0, 1, u0 / CELL, v0 / CELL, 1);
        quad(f, f + 1, f + 2, f + 3);
        return this;
    }

    private void beam(double[] a, double[] b, double wide, double t0, double t1) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-6) return;
        double[] z = {dx / l, dy / l, dz / l}, x;
        if (Math.abs(z[1]) > .97) x = X;
        else {
            double h = Math.hypot(z[0], z[2]);
            x = new double[]{z[2] / h, 0, -z[0] / h};
        }
        double[] y = {z[1] * x[2] - z[2] * x[1], z[2] * x[0] - z[0] * x[2], z[0] * x[1] - z[1] * x[0]};
        double yl = Math.sqrt(y[0] * y[0] + y[1] * y[1] + y[2] * y[2]);
        for (int i = 0; i < 3; i++) y[i] /= yl;
        x = new double[]{y[1] * z[2] - y[2] * z[1], y[2] * z[0] - y[0] * z[2], y[0] * z[1] - y[1] * z[0]};
        double most = CELL / dense();
        for (double d = 0; d < l - 1e-6; d += most) {
            double e = Math.min(l, d + most);
            // A little way into the next, so that no bend shows a gap.
            double from = d == 0 ? -wide * .2 : d, to = e == l ? e + wide * .2 : e, ta = t0 + (t1 - t0) * d / l, tb = t0 + (t1 - t0) * e / l, k = dense();
            if (wide * k < 5.5) brick(a, x, y, z, -wide / 2, wide / 2, -wide / 2, wide / 2, from, to, ta, tb, -1, -1);
            else {
                // Anything thick has its corners off, as nearly round as pixels get.
                double in = wide / 2 - Math.max(1, Math.round(wide * k * .17)) / k;
                brick(a, x, y, z, -wide / 2, wide / 2, -in, in, from, to, ta, tb, -1, -1);
                brick(a, x, y, z, -in, in, -wide / 2, wide / 2, from, to, ta, tb, -1, -1);
            }
        }
    }

    /** Along a path given as x, y, z and half its thickness for each point, in as few straight pieces as will do. */
    Geo tube(double[][] path, int sides) {
        int n = path.length;
        double k = dense();
        for (int i = 0; i < n - 1; ) {
            int j = i + 1;
            while (j + 1 < n && straight(path, i, j + 1, 1.5 / k)) j++;
            beam(path[i], path[j], snap(path[i][3] + path[j][3], k), i / (n - 1.), j / (n - 1.));
            i = j;
        }
        return this;
    }

    private static boolean straight(double[][] p, int i, int j, double give) {
        double[] a = p[i], b = p[j];
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = dx * dx + dy * dy + dz * dz + 1e-9;
        if (Math.abs(a[3] - b[3]) > .22 * a[3] + .015) return false;
        for (int k = i + 1; k < j; k++) {
            double[] c = p[k];
            double t = ((c[0] - a[0]) * dx + (c[1] - a[1]) * dy + (c[2] - a[2]) * dz) / l, ex = c[0] - a[0] - dx * t, ey = c[1] - a[1] - dy * t, ez = c[2] - a[2] - dz * t;
            if (ex * ex + ey * ey + ez * ez > give * give) return false;
        }
        return true;
    }

    /** How wide a turned shape is at a height. */
    private interface Turned {
        double at(double y);
    }

    /** Layers, each as nearly round as three boxes can be. */
    private void stack(double y0, double y1, double rx, double rz, Turned f) {
        double k = dense();
        long lo = Math.round(y0 * k), hi = Math.max(lo + 1, Math.round(y1 * k));
        long step = Math.max(1, (hi - lo + 9) / 10);
        for (long a = lo; a < hi; ) {
            double r = 0;
            long b = a, was = -1;
            while (b < hi) {
                double q = 0;
                for (long i = b; i < Math.min(hi, b + step); i++) q = Math.max(q, f.at((i + .5) / k));
                long w = Math.max(1, Math.round(q * Math.max(rx, rz) * k));
                if (was >= 0 && w != was) break;
                was = w;
                r = q;
                b = Math.min(hi, b + step);
            }
            double w = Math.max(.5, Math.round(r * rx * k)) / k, d = Math.max(.5, Math.round(r * rz * k)) / k, in = Math.min(w, d) * k < 3.5 ? 0 : Math.max(1, Math.round(Math.min(w, d) * k * .29)) / k;
            block(-w, a / k, -d + in, w, b / k, d - in);
            if (in > 0) {
                block(-w + in, a / k, -d, w - in, b / k, -d + in);
                block(-w + in, a / k, d - in, w - in, b / k, d);
            }
            a = b;
        }
    }

    /** A profile of radius and height, turned about the upright axis. */
    Geo lathe(final double[][] p, int sides) {
        double lo = 1e9, hi = -1e9;
        for (double[] q : p) {
            lo = Math.min(lo, q[1]);
            hi = Math.max(hi, q[1]);
        }
        stack(lo, hi, 1, 1, new Turned() {
            @Override
            public double at(double y) {
                double best = 0, near = 1e9;
                for (int i = 0; i < p.length - 1; i++) {
                    double a = Math.min(p[i][1], p[i + 1][1]), b = Math.max(p[i][1], p[i + 1][1]);
                    if (y >= a && y <= b) best = Math.max(best, b - a < 1e-6 ? Math.max(p[i][0], p[i + 1][0]) : p[i][0] + (p[i + 1][0] - p[i][0]) * (y - p[i][1]) / (p[i + 1][1] - p[i][1]));
                    near = Math.min(near, p[i][0]);
                }
                return best > 0 ? best : near;
            }
        });
        return this;
    }

    Geo ball(double rx, final double ry, double rz, int sides) {
        stack(-ry, ry, rx, rz, new Turned() {
            @Override
            public double at(double y) {
                return Math.sqrt(Math.max(.02, 1 - y * y / (ry * ry)));
            }
        });
        return this;
    }

    /** How wide a leaf is along its length. */
    static final int OVAL = 0, LANCE = 1, ROUND = 2, STRAP = 3, HEART = 4;

    private static double width(int shape, double t) {
        switch (shape) {
            case LANCE: return Math.pow(Math.sin(Math.PI * Math.pow(t, .62)), 1.1) * .98 + .02 * (1 - t);
            case ROUND: return Math.sqrt(Math.max(0, 1 - Math.pow(t * 2 - 1.02, 2))) * .98 + .02 * (1 - t);
            case STRAP: return Math.min(1, t * 6 + .3) * Math.min(1, Math.pow((1 - t) * 3.2, .6));
            case HEART: return Math.pow(Math.sin(Math.PI * Math.pow(Math.min(1, t * .93 + .07), .5)), .8);
            default: return Math.pow(Math.sin(Math.PI * Math.pow(t, .8)), .75) * .97 + .03 * (1 - t);
        }
    }

    /**
     * A leaf growing out along +z with its face up. Small ones are a pixel's thickness of nothing, big ones two slabs that meet at a rib.
     *
     * @param droop how far it curls over by its tip, in radians
     * @param cup   how far its edges are raised, as a share of its half width
     */
    Geo leaf(double length, double wide, int shape, int rows, double droop, double cup) {
        double k = dense();
        int n = (int) Math.max(2, Math.min(10, Math.round(length * k / 5)));
        boolean cut = swatch == FERN, big = wide * k > 9 && !cut;
        double y = 0, z = 0, step = length / n;
        for (int i = 0; i < n; i++) {
            double t = (i + .5) / n, a = droop * t * (.35 + .65 * t), w = cut ? CELL / k / 2 : snap(width(shape, t) * wide, k * (big ? .5 : 1)) / 2;
            double[] o = {0, y, z}, up = {0, Math.cos(a), Math.sin(a)}, on = {0, -Math.sin(a), Math.cos(a)};
            double run = Math.min(CELL - step * k, (n - 1 - i) * step * k % CELL);
            if (big) for (int s = -1; s <= 1; s += 2) {
                double c = Math.atan(cup) * s;
                double[] x = {Math.cos(c), up[1] * Math.sin(c), up[2] * Math.sin(c)}, v = {-Math.sin(c), up[1] * Math.cos(c), up[2] * Math.cos(c)};
                double h = Math.max(.7, 1) / k;
                brick(o, x, v, on, s < 0 ? -w : 0, s < 0 ? 0 : w, -h / 2, h / 2, 0, step * 1.04, (double) i / n, (i + 1.) / n, 16, run);
            } else brick(o, X, up, on, -w, w, 0, 0, 0, step * 1.02, (double) i / n, (i + 1.) / n, 16, run);
            y -= Math.sin(a) * step;
            z += Math.cos(a) * step;
        }
        return this;
    }

    /** One of the four cut-outs on a swatch, a block square, standing on its near edge and facing +z. */
    Geo card(int which) {
        double w = 8 / dense();
        int u = (which & 1) * 16, v = (which >> 1 & 1) * 16, f = points;
        point(-w, 0, 0, 0, 1, 0, u / 32., (v + 16) / 32., 0);
        point(w, 0, 0, 0, 1, 0, (u + 16) / 32., (v + 16) / 32., 0);
        point(w, w * 2, 0, 0, 1, 0, (u + 16) / 32., v / 32., 1);
        point(-w, w * 2, 0, 0, 1, 0, u / 32., v / 32., 1);
        quad(f, f + 1, f + 2, f + 3);
        return this;
    }

    /** Two of them crossed, as the game grows its own grass. */
    Geo tuft(int which) {
        for (int i = 0; i < 2; i++) {
            push();
            at.y(Math.PI / 4 + i * Math.PI / 2);
            card(which + i);
            pop();
        }
        return this;
    }

    /** A curve through a few points, as many steps as asked for, thickness included. */
    static double[][] curve(int steps, double[]... k) {
        double[][] out = new double[steps + 1][];
        int n = k.length - 1;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps * n;
            int j = Math.min(n - 1, (int) t);
            t -= j;
            double[] p0 = k[Math.max(0, j - 1)], p1 = k[j], p2 = k[j + 1], p3 = k[Math.min(n, j + 2)], o = new double[p1.length];
            for (int c = 0; c < o.length; c++)
                o[c] = .5 * (2 * p1[c] + (p2[c] - p0[c]) * t + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * t * t + (3 * p1[c] - p0[c] - 3 * p2[c] + p3[c]) * t * t * t);
            out[i] = o;
        }
        return out;
    }

    // ---- to the graphics card

    /** What light falls on a point of the finished model: block, sky, openness and sun, each up to 1. */
    interface Light {
        void at(float x, float y, float z, float nx, float ny, float nz, float[] out);
    }

    ByteBuffer pack(Light l) {
        ByteBuffer o = ByteBuffer.allocateDirect(points * Buffer.FLORA).order(ByteOrder.nativeOrder());
        float[] lit = {0, 0, 1, 0};
        for (int i = 0, k = 0; i < points; i++, k += WIDE) {
            o.putFloat(v[k]).putFloat(v[k + 1]).putFloat(v[k + 2]);
            o.put(sign(v[k + 3])).put(sign(v[k + 4])).put(sign(v[k + 5])).put(part(v[k + 6]));
            o.putFloat(v[k + 7]).putFloat(v[k + 8]);
            o.put(part(v[k + 9])).put(part(v[k + 10])).put(part(v[k + 11])).put(part(v[k + 12]));
            if (l != null) l.at(v[k], v[k + 1], v[k + 2], v[k + 3], v[k + 4], v[k + 5], lit);
            o.put(part(lit[0])).put(part(lit[1])).put(part(lit[2])).put(part(lit[3]));
            o.put(sign(v[k + 13])).put(sign(v[k + 14])).put(part(v[k + 15])).put((byte) 0);
        }
        o.flip();
        return o;
    }

    Buffer upload() {
        return new Buffer(pack(null), tri, corners, Buffer.FLORA);
    }

    int[] index() {
        return tri;
    }

    static byte sign(float f) {
        return (byte) (int) (Math.max(-1, Math.min(1, f)) * 127 + 128);
    }

    static byte part(float f) {
        return (byte) (int) (Math.max(0, Math.min(1, f)) * 255 + .5f);
    }
}
