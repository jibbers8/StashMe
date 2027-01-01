package com.hoard.engine.land;

import java.util.BitSet;

/** A line drawn round a piece of the country, looked at from above. Who shuts it, and until when, is no business of the land's: see rpg.Locks. */
public final class Line {
    public static final Line BRAMBLES = new Line(-200, 735, 200, 735, 455, 735, 480, 784, 520, 786, 600, 755, 700, 762, 735, 870, 760, 960, 790, 1023, 790, 1300, -200, 1300);
    public static final Line IRON = new Line(-200, 318, 480, 318, 500, 290, 533, 290, 537, 301, 575, 301, 600, 318, 1300, 318, 1300, -300, -200, -300);
    public static final Line LIGHT = new Line(-200, 318, 265, 318, 265, 560, 255, 735, -200, 735);
    /** In the order in which they are opened. */
    static final Line[] ALL = {BRAMBLES, IRON, LIGHT};
    /** How near the line one can come. */
    public static final double NEAR = 2.8;

    private final double[] at;

    private Line(double... at) {
        this.at = at;
    }

    public int corners() {
        return at.length / 2;
    }

    public double x(int corner) {
        return at[corner % corners() * 2];
    }

    public double z(int corner) {
        return at[corner % corners() * 2 + 1];
    }

    public boolean in(double x, double z) {
        boolean in = false;
        for (int i = 0, n = corners(); i < n; i++) {
            double ax = x(i), az = z(i), bx = x(i + 1), bz = z(i + 1);
            if (az > z != bz > z && x < ax + (z - az) / (bz - az) * (bx - ax)) in = !in;
        }
        return in;
    }

    /** The nearest place on the line. */
    public double[] line(double x, double z) {
        double[] best = null;
        double least = 1e18;
        for (int i = 0, n = corners(); i < n; i++) {
            double ax = x(i), az = z(i), dx = x(i + 1) - ax, dz = z(i + 1) - az, k = Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)));
            double px = ax + dx * k, pz = az + dz * k, d = (px - x) * (px - x) + (pz - z) * (pz - z);
            if (d < least) {
                least = d;
                best = new double[]{px, pz};
            }
        }
        return best;
    }

    /**
     * The blocks where nobody on foot can be while only the first so many lines are open, at z * 1024 + x: beyond one of them, or past
     * the edge of the country. Where the line holds us off half a block counts as shut.
     */
    public static BitSet shut(int open) {
        BitSet b = new BitSet(Land.SIZE * Land.SIZE);
        for (int z = 0; z < Land.SIZE; z++) for (int x = 0; x < Land.SIZE; x++) {
            boolean in = Math.min(x, z) < Land.EDGE || Math.max(x, z) >= Land.SIZE - Land.EDGE;
            for (int i = open; i < ALL.length && !in; i++) {
                double[] l = ALL[i].line(x + .5, z + .5);
                in = ALL[i].in(x + .5, z + .5) || Noise.far(l[0] - x - .5, l[1] - z - .5) < NEAR;
            }
            if (in) b.set(z * Land.SIZE + x);
        }
        return b;
    }
}
