package com.hoard.rpg;

/**
 * Three parts of the country are shut until what shuts them has been put right: brambles round the Sallows until somebody has the spring back
 * from Hawthorn, the dead standing across the mountains until Dirge lets them go, and ice round the Westering until Kiln gives up the fire.
 * Lines on the ground, looked at from above. Whoever is inside one already may walk about in it and come out; nobody can go in.
 */
public enum Locks {
    BRAMBLES("hawthorn", -200, 735, 200, 735, 455, 735, 480, 784, 520, 786, 600, 755, 700, 762, 735, 870, 760, 960, 790, 1023, 790, 1300, -200, 1300),
    DEAD("dirge", -200, 318, 480, 318, 500, 290, 533, 290, 537, 301, 575, 301, 600, 318, 1300, 318, 1300, -300, -200, -300),
    ICE("kiln", -200, 318, 265, 318, 265, 560, 255, 735, -200, 735);

    /** How near the line one can come. */
    public static final double NEAR = 2.8;
    /** Whose going opens it. */
    public final String dragon;
    private final double[] at;

    Locks(String dragon, double... at) {
        this.dragon = dragon;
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

    /** Where somebody from outside is who tried to stand here: here, or pushed back as far as the line lets them come. */
    public double[] hold(double x, double z) {
        for (int i = 0; i < 4; i++) {
            double[] l = line(x, z);
            double dx = x - l[0], dz = z - l[1], d = Math.sqrt(dx * dx + dz * dz);
            boolean in = in(x, z);
            if (!in && d >= NEAR - 1e-6) break;
            if (d < 1e-6) {
                // Right on it: whichever way is out.
                for (int a = 0; a < 16; a++) if (!in(l[0] + Math.cos(a * .3927) * .01, l[1] + Math.sin(a * .3927) * .01)) {
                    dx = Math.cos(a * .3927);
                    dz = Math.sin(a * .3927);
                    break;
                }
                d = 1;
            } else if (in) d = -d;
            x = l[0] + dx / d * NEAR;
            z = l[1] + dz / d * NEAR;
        }
        return new double[]{x, z};
    }
}
