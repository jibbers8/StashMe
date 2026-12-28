package com.riftfall.client;

import com.riftfall.core.Shape;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A telegraph laid over uneven ground. The shape is cut into half-block cells once, when it arrives, and every
 * piece sits at the height of the ground under it. Edges are cut exactly, so what is drawn is what
 * {@link Shape#contains} hits.
 */
final class GroundMesh {
    private static final double CELL = .5, LIFT = .025, LINE = .09;
    /** Nothing further out than this is worth the lookups. */
    private static final double REACH = 28;
    private static final int UP = 7, DOWN = 9;
    /** On a tall drop only the top of the face is marked. */
    private static final float MAX_SKIRT = 1.25f;

    /** Limits a shape is cut by. Points where the value is negative are outside. */
    private interface Limit {
        double at(double x, double z);
    }

    /** Four numbers a vertex: x, y and z from the centre, then how far through the shape it is, 0 to 1. Always quads. */
    float[] fill = new float[1024], edge = new float[1024];
    int fillSize, edgeSize;
    /** Depth of the shape along its sweep, in blocks. */
    final float depth;

    private final Shape.Type type;
    private final double a, b, fx, fz, turned;
    // Working space: polygons of x, z pairs.
    private double[] poly = new double[64], next = new double[64];
    private int points;

    GroundMesh(World w, Shape.Type type, double cx, double cy, double cz, float a, float b, float yaw) {
        this.type = type;
        this.a = a;
        this.b = b;
        turned = yaw;
        double r = Math.toRadians(yaw);
        fx = -Math.sin(r);
        fz = Math.cos(r);
        depth = Math.max(.1f, type == Shape.Type.RING ? b - a : type == Shape.Type.ARC ? Math.abs(a) * 1.05f : a);

        Limit[] body = body();
        Limit[][] lines = lines();
        double reach = Math.min(REACH, type == Shape.Type.RING || lanes() ? b : type == Shape.Type.LINE ? Math.sqrt(a * a + b * b) : type == Shape.Type.ARC ? Math.abs(a) + b : a);
        int x0 = MathHelper.floor_double(cx - reach), z0 = MathHelper.floor_double(cz - reach);
        int blocks = Math.max(MathHelper.floor_double(cx + reach) - x0, MathHelper.floor_double(cz + reach) - z0) + 1, n = blocks * 2;
        float[] ground = survey(w, x0, z0, blocks, cx, cy, cz, body);

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                float h = ground[i * n + j];
                if (Float.isNaN(h)) continue;
                double x = x0 + i * CELL - cx, z = z0 + j * CELL - cz, y = h - cy + LIFT;
                piece(false, body, x, z, y);
                for (int k = 0; k < lines.length; k++) piece(true, lines[k], x, z, y);
                if (i + 1 < n) skirt(body, lines, x + CELL, z, x + CELL, z + CELL, h, ground[(i + 1) * n + j], cy, 1, 0);
                if (j + 1 < n) skirt(body, lines, x, z + CELL, x + CELL, z + CELL, h, ground[i * n + j + 1], cy, 0, 1);
            }
        }
        poly = next = null;
    }

    // ---- shapes

    private static Limit inside(final double r) {
        return new Limit() {
            @Override
            public double at(double x, double z) {
                return r - Math.sqrt(x * x + z * z);
            }
        };
    }

    private static Limit outside(final double r) {
        return new Limit() {
            @Override
            public double at(double x, double z) {
                return Math.sqrt(x * x + z * z) - r;
            }
        };
    }

    /** Points at least d along the direction. */
    private static Limit beyond(final double nx, final double nz, final double d) {
        return new Limit() {
            @Override
            public double at(double x, double z) {
                return x * nx + z * nz - d;
            }
        };
    }

    /** Between the two straight sides of a cone, at least d in from both. */
    private Limit wedge(final double d) {
        double turn = type == Shape.Type.ARC ? Shape.BEND : b, half = Math.toRadians(Math.min(180, turn)), s = Math.sin(half), c = Math.cos(half);
        final boolean wide = turn > 90;
        // Inward normals of the sides: the facing direction turned a quarter past each side.
        final double lx = fx * s - fz * c, lz = fz * s + fx * c, rx = fx * s + fz * c, rz = fz * s - fx * c;
        return new Limit() {
            @Override
            public double at(double x, double z) {
                double l = x * lx + z * lz, r = x * rx + z * rz;
                return (wide ? Math.max(l, r) : Math.min(l, r)) - d;
            }
        };
    }

    private boolean lanes() {
        return type == Shape.Type.STRIPES || type == Shape.Type.CHECKS || type == Shape.Type.GAUGE;
    }

    /** Inside the marked lanes or squares, or within d of the edge of them. */
    private Limit lanes(final double d) {
        return new Limit() {
            @Override
            public double at(double x, double z) {
                double in = type == Shape.Type.GAUGE ? Shape.gauge(x, z, a, turned) : Shape.lane(x * fz - z * fx, a);
                if (type == Shape.Type.CHECKS) in = Shape.square(in, Shape.lane(x * fx + z * fz, a));
                return d > 0 ? d - in : in;
            }
        };
    }

    private Limit[] body() {
        if (lanes()) return new Limit[]{lanes(0)};
        switch (type) {
            case CIRCLE: return new Limit[]{inside(a)};
            case RING: return new Limit[]{inside(b), outside(a)};
            case ARC: return new Limit[]{inside(Math.abs(a) + b), outside(Math.abs(a) - b), wedge(0)};
            case LINE: return new Limit[]{beyond(fx, fz, 0), beyond(-fx, -fz, -a), beyond(fz, -fx, -b), beyond(-fz, fx, -b)};
            default: return b >= 180 ? new Limit[]{inside(a)} : new Limit[]{inside(a), wedge(0)};
        }
    }

    /** The outline, as regions of their own. */
    private Limit[][] lines() {
        if (lanes()) return new Limit[][]{{lanes(0), lanes(LINE)}};
        switch (type) {
            case CIRCLE: return new Limit[][]{{inside(a), outside(a - LINE)}};
            case RING: return new Limit[][]{{inside(b), outside(b - LINE)}, {outside(a), inside(a + LINE)}};
            // Only its two banks, so that a row of them reads as one road.
            case ARC: return new Limit[][]{{inside(Math.abs(a) + b), outside(Math.abs(a) + b - LINE), wedge(0)}, {outside(Math.abs(a) - b), inside(Math.abs(a) - b + LINE), wedge(0)}};
            case LINE: {
                Limit[] in = body();
                return new Limit[][]{
                        {in[0], in[2], in[3], beyond(-fx, -fz, -LINE)}, {in[1], in[2], in[3], beyond(fx, fz, a - LINE)},
                        {in[0], in[1], in[2], beyond(-fz, fx, b - LINE)}, {in[0], in[1], in[3], beyond(fz, -fx, b - LINE)}};
            }
            default: {
                if (b >= 180) return new Limit[][]{{inside(a), outside(a - LINE)}};
                final Limit in = wedge(LINE);
                Limit side = new Limit() {
                    @Override
                    public double at(double x, double z) {
                        return -in.at(x, z);
                    }
                };
                return new Limit[][]{{inside(a), wedge(0), outside(a - LINE)}, {inside(a), wedge(0), side}};
            }
        }
    }

    private float progress(double x, double z) {
        if (type == Shape.Type.ARC) {
            // Along it, the way it is travelled.
            double turn = Math.toDegrees(Math.atan2(x * -fz + z * fx, x * fx + z * fz)) * Math.signum(a);
            return Draw.clamp((float) (.5 + turn / (2 * Shape.BEND)), 0, 1);
        }
        if (lanes()) {
            double p = (type == Shape.Type.GAUGE ? Math.sqrt(x * x + z * z) - a / 4 : x * fz - z * fx) / a;
            return (float) (p - Math.floor(p));
        }
        double d = type == Shape.Type.LINE ? x * fx + z * fz : Math.sqrt(x * x + z * z);
        return Draw.clamp((float) (type == Shape.Type.RING ? (d - a) / (b - a) : d / a), 0, 1);
    }

    // ---- cutting

    private void piece(boolean line, Limit[] limits, double x, double z, double y) {
        poly[0] = x;
        poly[1] = z;
        poly[2] = x + CELL;
        poly[3] = z;
        poly[4] = x + CELL;
        poly[5] = z + CELL;
        poly[6] = x;
        poly[7] = z + CELL;
        points = 4;
        for (int i = 0; i < limits.length; i++) if (!cut(limits[i])) return;
        // Fan of quads. An odd corner out repeats its last point.
        for (int i = 1; i + 1 < points; i += 2) {
            vertex(line, poly[0], y, poly[1]);
            vertex(line, poly[i * 2], y, poly[i * 2 + 1]);
            vertex(line, poly[i * 2 + 2], y, poly[i * 2 + 3]);
            int last = Math.min(points - 1, i + 2);
            vertex(line, poly[last * 2], y, poly[last * 2 + 1]);
        }
    }

    /** Keeps the part of the polygon within one limit. Returns false when nothing is left. */
    private boolean cut(Limit l) {
        int n = 0;
        double px = poly[points * 2 - 2], pz = poly[points * 2 - 1], pv = l.at(px, pz);
        for (int i = 0; i < points && n < 28; i++) {
            double qx = poly[i * 2], qz = poly[i * 2 + 1], qv = l.at(qx, qz);
            if (pv >= 0 != qv >= 0) {
                double f = pv / (pv - qv);
                next[n * 2] = px + (qx - px) * f;
                next[n++ * 2 + 1] = pz + (qz - pz) * f;
            }
            if (qv >= 0) {
                next[n * 2] = qx;
                next[n++ * 2 + 1] = qz;
            }
            px = qx;
            pz = qz;
            pv = qv;
        }
        double[] swap = poly;
        poly = next;
        next = swap;
        points = n;
        return n >= 3;
    }

    /** Marks the face of a step between two cells, so the shape still reads from below. */
    private void skirt(Limit[] body, Limit[][] lines, double x0, double z0, double x1, double z1, float here, float there, double cy, int nx, int nz) {
        if (Float.isNaN(there) || Math.abs(here - there) < .02f) return;
        double top = Math.max(here, there), low = Math.max(Math.min(here, there), top - MAX_SKIRT), out = here > there ? .012 : -.012;
        side(false, body, x0, z0, x1, z1, low - cy + LIFT, top - cy + LIFT, nx * out, nz * out);
        for (int k = 0; k < lines.length; k++) side(true, lines[k], x0, z0, x1, z1, low - cy + LIFT, top - cy + LIFT, nx * out, nz * out);
    }

    private void side(boolean line, Limit[] limits, double x0, double z0, double x1, double z1, double low, double top, double ox, double oz) {
        double t0 = 0, t1 = 1;
        for (int i = 0; i < limits.length; i++) {
            double v0 = limits[i].at(x0, z0), v1 = limits[i].at(x1, z1);
            if (v0 < 0 && v1 < 0) return;
            if (v0 < 0) t0 = Math.max(t0, v0 / (v0 - v1));
            else if (v1 < 0) t1 = Math.min(t1, v0 / (v0 - v1));
        }
        if (t1 - t0 < 1e-3) return;
        double ax = x0 + (x1 - x0) * t0 + ox, az = z0 + (z1 - z0) * t0 + oz, bx = x0 + (x1 - x0) * t1 + ox, bz = z0 + (z1 - z0) * t1 + oz;
        vertex(line, ax, low, az);
        vertex(line, bx, low, bz);
        vertex(line, bx, top, bz);
        vertex(line, ax, top, az);
    }

    private void vertex(boolean line, double x, double y, double z) {
        float[] to = line ? edge : fill;
        int n = line ? edgeSize : fillSize;
        if (n + 4 > to.length) {
            to = Arrays.copyOf(to, to.length * 2);
            if (line) edge = to;
            else fill = to;
        }
        to[n] = (float) x;
        to[n + 1] = (float) y;
        to[n + 2] = (float) z;
        to[n + 3] = progress(x, z);
        if (line) edgeSize += 4;
        else fillSize += 4;
    }

    // ---- ground

    /** Height of the ground in every cell the shape may touch, NaN where there is none. */
    private static float[] survey(World w, int x0, int z0, int blocks, double cx, double cy, double cz, Limit[] body) {
        int n = blocks * 2;
        float[] out = new float[n * n], tops = new float[4];
        Arrays.fill(out, Float.NaN);
        List<AxisAlignedBB> boxes = new ArrayList<AxisAlignedBB>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int bx = 0; bx < blocks; bx++) {
            for (int bz = 0; bz < blocks; bz++) {
                if (!near(body, x0 + bx + .5 - cx, z0 + bz + .5 - cz)) continue;
                column(w, x0 + bx, z0 + bz, MathHelper.floor_double(cy + .01), pos, boxes, tops);
                for (int q = 0; q < 4; q++) {
                    out[(bx * 2 + (q >> 1)) * n + bz * 2 + (q & 1)] = tops[q];
                    any |= !Float.isNaN(tops[q]);
                }
            }
        }
        // The chunk may not have arrived yet. A flat marker is better than none.
        if (!any) Arrays.fill(out, (float) cy);
        return out;
    }

    /** Whether a block centred here could overlap the shape. */
    private static boolean near(Limit[] body, double x, double z) {
        for (int i = 0; i < body.length; i++) if (body[i].at(x, z) < -.75) return false;
        return true;
    }

    /** First surface with open space above it, looking down, for each quarter of one block column. */
    private static void column(World w, int x, int z, int floor, BlockPos.MutableBlockPos pos, List<AxisAlignedBB> boxes, float[] tops) {
        Arrays.fill(tops, Float.NaN);
        int covered = 15, left = 15;
        for (int y = floor + UP + 1; y >= floor - DOWN && left != 0; y--) {
            pos.set(x, y, z);
            IBlockState s = w.getBlockState(pos);
            if (s.getBlock().getMaterial().isLiquid()) {
                // Water hides anything drawn under it, so markings float.
                float top = y + 1 - BlockLiquid.getLiquidHeightPercent(s.getBlock().getMetaFromState(s));
                for (int q = 0; q < 4; q++) if ((left & 1 << q) != 0 && (covered & 1 << q) == 0) tops[q] = top;
                left &= covered;
                covered = 15;
                continue;
            }
            if (s.getBlock().getMaterial() == Material.air) {
                covered = 0;
                continue;
            }
            for (int q = 0; q < 4; q++) {
                int bit = 1 << q;
                if ((left & bit) == 0) continue;
                double qx = x + .25 + (q >> 1) * .5, qz = z + .25 + (q & 1) * .5;
                boxes.clear();
                s.getBlock().addCollisionBoxesToList(w, pos, s, AxisAlignedBB.fromBounds(qx - .1, y, qz - .1, qx + .1, y + 1.5, qz + .1), boxes, null);
                if (boxes.isEmpty()) {
                    covered &= ~bit;
                    continue;
                }
                if ((covered & bit) == 0 && y <= floor + UP) {
                    double top = y;
                    for (int i = 0; i < boxes.size(); i++) top = Math.max(top, boxes.get(i).maxY);
                    tops[q] = (float) top;
                    left &= ~bit;
                }
                covered |= bit;
            }
        }
    }
}
