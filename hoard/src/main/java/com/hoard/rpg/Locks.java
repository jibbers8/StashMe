package com.hoard.rpg;

import com.hoard.engine.land.Line;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.When;

/**
 * Three parts of the country are shut until somebody has a right to go there. Brambles round the Sallows part for the eel ring, and the iron that
 * House Marrow has driven into the ground across the mountains sinks for the hammer token; both lay in Captain Sorrel's box. The Westering is shut
 * by light that stands like a wall, until the Gilded have come out of it and been sent home.
 * Lines on the ground, looked at from above. Whoever is inside one already may walk about in it and come out; nobody can go in.
 */
public enum Locks {
    BRAMBLES("felled.sorrel", Line.BRAMBLES), IRON("felled.sorrel", Line.IRON), LIGHT("done:siege", Line.LIGHT);

    /** How near the line one can come. */
    public static final double NEAR = Line.NEAR;
    private final When when;
    private final Line at;

    Locks(String when, Line at) {
        this.when = When.of(when);
        this.at = at;
    }

    /** Whether one can walk through, for a story that stands like this. */
    public boolean open(Facts f) {
        return when.holds(f);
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
