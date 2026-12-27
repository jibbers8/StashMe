package com.riftfall.client.living;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** Grows models out of tubes, turned shapes and leaves. Lengths are blocks, and +y is up. */
final class Geo {
    /** Order of the swatches in textures/living/flora.png, which tools/riftart/city.py cuts. */
    static final int LEAF = 0, BLADE = 1, SOLAR = 2, PETAL = 3, BARK = 4, STEM = 5, FLESH = 6, CERAMIC = 7, COPPER = 8, GLASS = 9, GLOW = 10, MOSS = 11, TOOTH = 12,
            CABLE = 13, EYE = 14, CIRCUIT = 15, WOOD = 16, CLOTH = 17, FERN = 18, GRASS = 19, IVY = 20, GULLET = 21, PAPER = 22, POD = 23, CHITIN = 24, WING = 25, FUR = 26,
            WAX = 27, HONEY = 28, SKIN = 29, RUST = 30, DARK = 31;
    private static final int WIDE = 16;
    private float[] v = new float[WIDE * 256];
    private int[] tri = new int[1024];
    int points, corners;

    private Place at = new Place();
    private final Deque<Place> kept = new ArrayDeque<Place>();
    private int swatch;
    private float r = 1, g = 1, b = 1, glow, root, tip, sway, wallX, wallZ, flex;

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

    Geo skin(int swatch, int rgb) {
        this.swatch = swatch;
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
        // Half a pixel in from the edge of the swatch, so that its neighbours never show.
        v[i + 7] = (swatch % 8 + .012f + .976f * (float) Math.max(0, Math.min(1, u))) / 8;
        v[i + 8] = (swatch / 8 + .012f + .976f * (float) Math.max(0, Math.min(1, w))) / 8;
        v[i + 9] = r;
        v[i + 10] = g;
        v[i + 11] = b;
        v[i + 12] = glow;
        v[i + 13] = wallX;
        v[i + 14] = wallZ;
        v[i + 15] = flex;
        return points++;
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

    /** There and back again, so that a pattern can run on without a seam. */
    private static double fold(double t) {
        t = Math.abs(t) % 2;
        return t > 1 ? 2 - t : t;
    }

    // ---- shapes

    /** Along a path given as x, y, z and thickness for each point. */
    Geo tube(double[][] path, int sides) {
        int n = path.length, first = points;
        double ux = 0, uy = 0, uz = 0, run = 0;
        for (int i = 0; i < n; i++) {
            double[] p = path[Math.max(0, i - 1)], q = path[Math.min(n - 1, i + 1)], c = path[i];
            double dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9;
            dx /= l;
            dy /= l;
            dz /= l;
            if (i == 0) {
                // Any direction square to the first stretch, then carried along without twisting.
                if (Math.abs(dy) < .9) uy = 1;
                else ux = 1;
            } else {
                double[] o = path[i - 1];
                run += Math.sqrt((c[0] - o[0]) * (c[0] - o[0]) + (c[1] - o[1]) * (c[1] - o[1]) + (c[2] - o[2]) * (c[2] - o[2]));
            }
            double k = ux * dx + uy * dy + uz * dz;
            ux -= dx * k;
            uy -= dy * k;
            uz -= dz * k;
            l = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1e-9;
            ux /= l;
            uy /= l;
            uz /= l;
            double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
            for (int s = 0; s <= sides; s++) {
                double a = Math.PI * 2 * s / sides, ca = Math.cos(a), sa = Math.sin(a), nx = ux * ca + wx * sa, ny = uy * ca + wy * sa, nz = uz * ca + wz * sa;
                point(c[0] + nx * c[3], c[1] + ny * c[3], c[2] + nz * c[3], nx, ny, nz, fold(2. * s / sides), fold(run), i / (n - 1.));
            }
        }
        for (int i = 0; i < n - 1; i++)
            for (int s = 0; s < sides; s++) {
                int a = first + i * (sides + 1) + s, b = a + sides + 1;
                quad(a, a + 1, b + 1, b);
            }
        return this;
    }

    /** A profile of radius and height, turned about the upright axis. */
    Geo lathe(double[][] profile, int sides) {
        int n = profile.length, first = points;
        double run = 0;
        for (int i = 0; i < n; i++) {
            double[] p = profile[Math.max(0, i - 1)], q = profile[Math.min(n - 1, i + 1)], c = profile[i];
            double dr = q[0] - p[0], dy = q[1] - p[1], l = Math.sqrt(dr * dr + dy * dy) + 1e-9;
            if (i > 0) run += Math.hypot(c[0] - profile[i - 1][0], c[1] - profile[i - 1][1]);
            for (int s = 0; s <= sides; s++) {
                double a = Math.PI * 2 * s / sides, ca = Math.cos(a), sa = Math.sin(a);
                point(c[0] * ca, c[1], c[0] * sa, dy / l * ca, -dr / l, dy / l * sa, fold(4. * s / sides), fold(run), i / (n - 1.));
            }
        }
        for (int i = 0; i < n - 1; i++)
            for (int s = 0; s < sides; s++) {
                int a = first + i * (sides + 1) + s, b = a + sides + 1;
                quad(a, b, b + 1, a + 1);
            }
        return this;
    }

    Geo ball(double rx, double ry, double rz, int sides) {
        int rows = Math.max(3, sides / 2), first = points;
        for (int i = 0; i <= rows; i++) {
            double t = Math.PI * i / rows, y = -Math.cos(t), k = Math.sin(t);
            for (int s = 0; s <= sides; s++) {
                double a = Math.PI * 2 * s / sides, x = Math.cos(a) * k, z = Math.sin(a) * k;
                point(x * rx, y * ry, z * rz, x / rx, y / ry, z / rz, fold(2. * s / sides), 1. * i / rows, (y + 1) / 2);
            }
        }
        for (int i = 0; i < rows; i++)
            for (int s = 0; s < sides; s++) {
                int a = first + i * (sides + 1) + s, b = a + sides + 1;
                quad(a, b, b + 1, a + 1);
            }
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
     * A leaf growing out along +z with its face up.
     *
     * @param droop how far it curls over by its tip, in radians
     * @param cup   how far its edges are raised, as a share of its half width
     */
    Geo leaf(double length, double wide, int shape, int rows, double droop, double cup) {
        int first = points;
        double y = 0, z = 0, step = length / rows;
        for (int i = 0; i <= rows; i++) {
            double t = (double) i / rows, a = droop * t * (.35 + .65 * t), w = width(shape, t) * wide / 2;
            double ny = Math.cos(a), nz = Math.sin(a);
            for (int s = -1; s <= 1; s++) {
                double up = s == 0 ? 0 : cup * w;
                point(s * w, y + ny * up, z + nz * up, -s * cup, ny, nz, (s + 1) / 2., 1 - t, t);
            }
            y -= Math.sin(a) * step;
            z += Math.cos(a) * step;
        }
        for (int i = 0; i < rows; i++)
            for (int s = 0; s < 2; s++) {
                int a = first + i * 3 + s, b = a + 3;
                quad(a, b, b + 1, a + 1);
            }
        return this;
    }

    /** Two flat cut-outs crossed on a root. */
    Geo tuft(double wide, double high, int cards) {
        for (int i = 0; i < cards; i++) {
            double a = Math.PI * i / cards, x = Math.cos(a) * wide / 2, z = Math.sin(a) * wide / 2;
            int f = point(-x, 0, -z, 0, 1, 0, 0, 1, 0);
            point(x, 0, z, 0, 1, 0, 1, 1, 0);
            point(x, high, z, 0, 1, 0, 1, 0, 1);
            point(-x, high, -z, 0, 1, 0, 0, 0, 1);
            quad(f, f + 1, f + 2, f + 3);
        }
        return this;
    }

    /** One flat cut-out standing on its near edge and facing +z. */
    Geo card(double wide, double high) {
        int f = point(-wide / 2, 0, 0, 0, .3, 1, 0, 1, 0);
        point(wide / 2, 0, 0, 0, .3, 1, 1, 1, 0);
        point(wide / 2, high, 0, 0, .3, 1, 1, 0, 1);
        point(-wide / 2, high, 0, 0, .3, 1, 0, 0, 1);
        quad(f, f + 1, f + 2, f + 3);
        return this;
    }

    /** Centred, with its edges taken off. */
    Geo box(double w, double h, double d, double bevel) {
        double[] e = {w / 2, h / 2, d / 2};
        for (int axis = 0; axis < 3; axis++)
            for (int s = -1; s <= 1; s += 2) {
                int a = (axis + 1) % 3, b = (axis + 2) % 3, f = points;
                for (int i = 0; i < 4; i++) {
                    double[] p = new double[3], n = new double[3];
                    int sa = i == 0 || i == 3 ? -1 : 1, sb = i < 2 ? -1 : 1;
                    p[axis] = s * e[axis];
                    p[a] = sa * (e[a] - bevel);
                    p[b] = sb * (e[b] - bevel);
                    n[axis] = s;
                    point(p[0], p[1], p[2], n[0], n[1], n[2], axis == 1 ? (sa + 1) / 2. : (sb + 1) / 2., axis == 1 ? (sb + 1) / 2. : (1 - sa) / 2., .5);
                }
                quad(f, f + 1, f + 2, f + 3);
                if (bevel <= 0) continue;
                // The sloped strip between this face and each of its neighbours round one axis.
                for (int t = -1; t <= 1; t += 2) {
                    int g = points;
                    for (int i = 0; i < 4; i++) {
                        double[] p = new double[3], n = new double[3];
                        boolean near = i < 2;
                        int sb = i == 0 || i == 3 ? -1 : 1;
                        p[axis] = s * (e[axis] - (near ? 0 : bevel));
                        p[a] = t * (e[a] - (near ? bevel : 0));
                        p[b] = sb * (e[b] - bevel);
                        n[axis] = s;
                        n[a] = t;
                        point(p[0], p[1], p[2], n[0], n[1], n[2], (sb + 1) / 2., near ? .02 : .10, .5);
                    }
                    quad(g, g + 1, g + 2, g + 3);
                }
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
