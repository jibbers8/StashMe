package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;

/** The four chains Kiln was put on eleven years ago: where each is made fast, how long it is, and which of them still hold. The last is in what is lost of him, far above anything that can be struck off. */
public final class Bonds {
    public static final int MANY = 4;
    /** In {@link EntityFoe#lost}: the first of the four that have given. */
    private static final int FIRST = 24;
    /** And the whole of it with the ring on his back: cut loose. So he has to be drawn everywhere, afterwards. */
    public static final int LOOSE = 1 << 28;
    /** Blocks it has over, when he stands in the middle. */
    private static final double SLACK = 5.5;
    private static Places of;
    private static double[][] at;

    private Bonds() {
    }

    /** x, y, z of the ring in the wall, and how long the chain is. */
    public static double[] at(int i) {
        Places p = Hoard.places();
        if (p != of) {
            double[][] l = new double[MANY][];
            Places.Place lair = p.one("lair kiln");
            double cx = lair == null ? 0 : lair.x, cy = lair == null ? 64 : lair.y, cz = lair == null ? 0 : lair.z;
            for (int k = 0; k < MANY; k++) {
                Places.Place c = p.one("chain " + (k + 1));
                double a = Math.PI / 4 + k * Math.PI / 2, x = c == null ? cx + Math.cos(a) * 24 : c.x, y = c == null ? cy + 5.5 : c.y, z = c == null ? cz + Math.sin(a) * 24 : c.z;
                l[k] = new double[]{x, y, z, Math.sqrt(Legs.sq(x - cx, z - cz)) + SLACK};
            }
            at = l;
            of = p;
        }
        return at[i];
    }

    public static boolean holds(int lost, int i) {
        return (lost & (LOOSE | 1 << FIRST + i)) == 0;
    }

    public static boolean loose(int lost) {
        return (lost & LOOSE) != 0;
    }

    public static int left(int lost) {
        int n = 0;
        for (int i = 0; i < MANY; i++) if (holds(lost, i)) n++;
        return n;
    }

    static int gives(int lost, int i) {
        return lost | 1 << FIRST + i;
    }

    static int cut(int lost) {
        return lost | LOOSE;
    }
}
