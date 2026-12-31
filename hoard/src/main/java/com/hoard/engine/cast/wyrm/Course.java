package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Motion;

/**
 * The way something long has come through the world, for {@link Vesper} to lie along. Tell it where her front is each tick with
 * {@link #went}, and before posing her say where she is being drawn with {@link #stand}. Fly the front round a ball and the rest of her
 * winds round it; {@link #round} turns her back outwards there. Blocks; yaw in degrees as Minecraft has it (0 is south, 90 west).
 */
public final class Course implements Motion.Way {
    private static final double GAP = .5;
    private final int many;
    private final double[] been;
    private int newest;
    private double x, y, z, sin, cos = 1;
    private double cx, cy, cz;
    private float much;

    /** Remembers this many blocks of it. */
    public Course(double blocks) {
        many = (int) Math.ceil(blocks / GAP) + 2;
        been = new double[many * 3];
    }

    /** Begins, with all of her straight out behind. */
    public Course start(double x, double y, double z, float yaw) {
        double a = Math.toRadians(yaw), dx = Math.sin(a) * GAP, dz = -Math.cos(a) * GAP;
        newest = 0;
        for (int i = 0; i < many; i++) {
            been[i * 3] = x + dx * i;
            been[i * 3 + 1] = y;
            been[i * 3 + 2] = z + dz * i;
        }
        stand(x, y, z, yaw);
        return this;
    }

    /** Her front has got to here. */
    public void went(double x, double y, double z) {
        while (true) {
            int n = newest * 3;
            double dx = x - been[n], dy = y - been[n + 1], dz = z - been[n + 2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < GAP) return;
            if (d > many * GAP) {
                // Put somewhere else altogether.
                start(x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)));
                return;
            }
            newest = (newest + many - 1) % many;
            int j = newest * 3;
            been[j] = been[n] + dx / d * GAP;
            been[j + 1] = been[n + 1] + dy / d * GAP;
            been[j + 2] = been[n + 2] + dz / d * GAP;
        }
    }

    /** Where she is being drawn, or thought about: everything is told from here. */
    public void stand(double x, double y, double z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        sin = Math.sin(Math.toRadians(yaw));
        cos = Math.cos(Math.toRadians(yaw));
    }

    /** What she is winding herself round, and how much (0 to 1) that is what her back is turned away from. */
    public void round(double x, double y, double z, float much) {
        cx = x;
        cy = y;
        cz = z;
        this.much = much;
    }

    @Override
    public void at(float back, float[] out) {
        int n = newest * 3;
        double dx = x - been[n], dy = y - been[n + 1], dz = z - been[n + 2], lead = Math.sqrt(dx * dx + dy * dy + dz * dz), px, py, pz;
        if (back <= lead) {
            double u = lead < 1e-6 ? 0 : back / lead;
            px = x - dx * u;
            py = y - dy * u;
            pz = z - dz * u;
        } else {
            double s = Math.min(many - 1.001, (back - lead) / GAP);
            int i = (int) s, a = (newest + i) % many * 3, b = (newest + i + 1) % many * 3;
            s -= i;
            px = been[a] + (been[b] - been[a]) * s;
            py = been[a + 1] + (been[b + 1] - been[a + 1]) * s;
            pz = been[a + 2] + (been[b + 2] - been[a + 2]) * s;
        }
        double wx = px - x, wz = pz - z;
        out[0] = (float) (-wx * cos - wz * sin);
        out[1] = (float) (py - y);
        out[2] = (float) (-wx * sin + wz * cos);
        out[3] = out[4] = out[5] = 0;
        if (much <= 0) return;
        double ux = px - cx, uy = py - cy, uz = pz - cz, l = Math.max(.01, Math.sqrt(ux * ux + uy * uy + uz * uz)) / much;
        out[3] = (float) ((-ux * cos - uz * sin) / l);
        out[4] = (float) (uy / l) + 1 - much;
        out[5] = (float) ((-ux * sin + uz * cos) / l);
    }
}
