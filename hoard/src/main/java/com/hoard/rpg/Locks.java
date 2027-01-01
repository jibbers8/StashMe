package com.hoard.rpg;

import com.hoard.engine.land.Line;

/**
 * Three parts of the country are shut until what shuts them has been put right: brambles round the Sallows until somebody has the spring back
 * from Hawthorn, the dead standing across the mountains until Dirge lets them go, and ice round the Westering until Kiln gives up the fire.
 * Lines on the ground, looked at from above. Whoever is inside one already may walk about in it and come out; nobody can go in.
 */
public enum Locks {
    BRAMBLES("hawthorn", Line.BRAMBLES), DEAD("dirge", Line.DEAD), ICE("kiln", Line.ICE);

    /** How near the line one can come. */
    public static final double NEAR = Line.NEAR;
    /** Whose going opens it. */
    public final String dragon;
    private final Line at;

    Locks(String dragon, Line at) {
        this.dragon = dragon;
        this.at = at;
    }

    public int corners() {
        return at.corners();
    }

    public double x(int corner) {
        return at.x(corner);
    }

    public double z(int corner) {
        return at.z(corner);
    }

    public boolean in(double x, double z) {
        return at.in(x, z);
    }

    /** The nearest place on the line. */
    public double[] line(double x, double z) {
        return at.line(x, z);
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
