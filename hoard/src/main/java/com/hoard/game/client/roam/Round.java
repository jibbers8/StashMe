package com.hoard.game.client.roam;

import com.hoard.engine.cast.wyrm.Lodger;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.rpg.Haunts;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the mill is. It only depends on what time it is, so it need not be written down anywhere: whoever comes back after a week finds it
 * where it would have been anyway.
 */
final class Round {
    /** Blocks a second when it has got going, and how long it takes over that. */
    private static final double PACE = 1, EASE = 5;
    private static Round one;
    private static Places from;
    /** A place every half a block along the way: x, y, z; and which way it goes there. */
    private double[] way;
    private float[] faces;
    /** For every place it sleeps at: how far along that is, and the seconds from the beginning until it lies down and until it is up again. */
    private double[] stops, downs, ups;
    private double length, whole;

    private Round() {
    }

    /** Null in a country without one. */
    static Round of() {
        if (from != Hoard.places()) {
            from = Hoard.places();
            Round r = new Round();
            one = r.lay() ? r : null;
        }
        return one;
    }

    private boolean lay() {
        List<double[]> at = new ArrayList<double[]>();
        List<Double> sleeps = new ArrayList<Double>();
        for (int i = 1; ; i++) {
            Places.Place p = from.one("walk lodger " + i);
            if (p == null) break;
            at.add(new double[]{p.x, p.z});
            sleeps.add((double) p.size);
        }
        int n = at.size();
        if (n < 4) return false;
        // Through every mark, and round between them.
        List<double[]> fine = new ArrayList<double[]>();
        List<double[]> rests = new ArrayList<double[]>();
        double run = 0;
        double[] was = at.get(0);
        for (int i = 0; i < n; i++) {
            if (sleeps.get(i) > 0) rests.add(new double[]{run, sleeps.get(i) * 60});
            double[] a = at.get((i + n - 1) % n), b = at.get(i), c = at.get((i + 1) % n), d = at.get((i + 2) % n);
            for (int k = 1; k <= 200; k++) {
                double t = k / 200.0, x = bend(a[0], b[0], c[0], d[0], t), z = bend(a[1], b[1], c[1], d[1], t);
                run += Math.hypot(x - was[0], z - was[1]);
                was = new double[]{x, z};
                fine.add(new double[]{run, x, z});
            }
        }
        length = run;
        int many = (int) (length * 2);
        way = new double[many * 3];
        double[] raw = new double[many];
        int j = 0;
        for (int i = 0; i < many; i++) {
            double s = i * length / many;
            while (fine.get(j)[0] < s) j++;
            way[i * 3] = fine.get(j)[1];
            way[i * 3 + 2] = fine.get(j)[2];
            double y = 0;
            for (int k = 0; k < 9; k++) {
                double a = k * .785, l = k == 8 ? 0 : 5;
                y += Haunts.ground(Hoard.land(), (int) (way[i * 3] + Math.cos(a) * l), (int) (way[i * 3 + 2] + Math.sin(a) * l)) / 9.0;
            }
            raw[i] = y;
        }
        faces = new float[many];
        for (int i = 0; i < many; i++) {
            double y = 0;
            for (int k = -14; k <= 14; k++) y += raw[(i + k + many) % many] / 29;
            way[i * 3 + 1] = y;
            // It looks where it will be in a while, and so goes round corners like something long.
            int a = (i + many - 10) % many, b = (i + 14) % many;
            faces[i] = (float) Math.toDegrees(Math.atan2(-(way[b * 3] - way[a * 3]), way[b * 3 + 2] - way[a * 3 + 2]));
        }
        int k = rests.size();
        stops = new double[k];
        downs = new double[k];
        ups = new double[k];
        double t = 0, s = 0;
        for (int i = 0; i < k; i++) {
            stops[i] = rests.get(i)[0];
            if (stops[i] > s) t += takes(stops[i] - s);
            downs[i] = t;
            t += rests.get(i)[1];
            ups[i] = t;
            s = stops[i];
        }
        whole = t + takes(length - s + (k > 0 ? stops[0] : 0));
        return k > 0;
    }

    private static double bend(double a, double b, double c, double d, double t) {
        return .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private static double takes(double far) {
        return far / PACE + EASE;
    }

    /** How far one has come after so long, setting off and stopping gently. */
    private static double gone(double t, double far) {
        double all = takes(far);
        if (t <= 0) return 0;
        if (t >= all) return far;
        if (t < EASE) return PACE * t * t / (2 * EASE);
        if (t > all - EASE) return far - PACE * (all - t) * (all - t) / (2 * EASE);
        return PACE * (t - EASE / 2);
    }

    /** Where it is, in seconds of the world: x, y, z, which way, how far folded, and how far it has walked in its life. */
    double[] at(double seconds) {
        double rounds = Math.floor(seconds / whole), t = seconds - rounds * whole, s = stops[stops.length - 1], fold = 0;
        for (int i = 0; i < stops.length; i++) {
            if (t < downs[i]) {
                double from = stops[i - 1];
                s = from + gone(t - ups[i - 1], stops[i] - from);
                break;
            }
            if (t < ups[i]) {
                s = stops[i];
                fold = Math.max(0, Math.min(1, Math.min(t - downs[i], ups[i] - t) / Lodger.FOLD));
                break;
            }
            if (i == stops.length - 1) s = stops[i] + gone(t - ups[i], length - stops[i] + stops[0]);
        }
        double w = rounds * length + s, n = faces.length, k = ((s % length + length) % length) / length * n;
        int a = (int) k % faces.length, b = (a + 1) % faces.length;
        double u = k - (int) k;
        return new double[]{way[a * 3] + (way[b * 3] - way[a * 3]) * u, way[a * 3 + 1] + (way[b * 3 + 1] - way[a * 3 + 1]) * u, way[a * 3 + 2] + (way[b * 3 + 2] - way[a * 3 + 2]) * u,
                faces[a] + net.minecraft.util.MathHelper.wrapAngleTo180_float(faces[b] - faces[a]) * u, fold, w};
    }

    /** Seconds until it next lies down or gets up, whichever it is not doing. */
    double[] next(double seconds) {
        double t = seconds % whole;
        for (int i = 0; i < stops.length; i++) {
            if (t < downs[i]) return new double[]{downs[i] - t, 0};
            if (t < ups[i]) return new double[]{ups[i] - t, 1};
        }
        return new double[]{whole - t, 0};
    }
}
