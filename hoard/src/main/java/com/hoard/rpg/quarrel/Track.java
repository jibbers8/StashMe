package com.hoard.rpg.quarrel;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A way for people with a cart, from one named place to another, and where one is on it after so many blocks. */
public final class Track {
    /** From one place to the next: x y z after x y z. */
    private static final class Leg {
        String from, to;
        double[] at;
        double far;
    }

    private static final List<Leg> LEGS = new ArrayList<Leg>();
    private static final Map<String, double[]> POLES = new HashMap<String, double[]>();
    private static final Map<String, Track> KNOWN = new HashMap<String, Track>();

    static {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Track.class.getResourceAsStream("/assets/hoard/tracks.txt"), Charset.forName("UTF-8")))) {
            for (String s; (s = r.readLine()) != null; ) {
                String[] w = s.trim().split(" ");
                if (w[0].equals("leg")) {
                    Leg l = new Leg();
                    l.from = w[1];
                    l.to = w[2];
                    l.at = new double[(w.length - 3) * 3];
                    for (int i = 3; i < w.length; i++) spot(w[i], l.at, (i - 3) * 3);
                    for (int i = 3; i < l.at.length; i += 3) l.far += Math.hypot(l.at[i] - l.at[i - 3], l.at[i + 2] - l.at[i - 1]);
                    LEGS.add(l);
                } else if (w[0].equals("yard")) {
                    double[] at = new double[4];
                    spot(w[2], at, 0);
                    at[3] = Double.parseDouble(w[3]);
                    POLES.put(w[1], at);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void spot(String s, double[] to, int i) {
        String[] n = s.split(",");
        for (int k = 0; k < 3; k++) to[i + k] = Double.parseDouble(n[k]);
    }

    /** x y z, and the way it faces: where the cloth of a holding stands, a few steps off the road. */
    public static double[] pole(String hold) {
        return POLES.get(hold);
    }

    private final double[] at, sum;
    public final double far;

    private Track(double[] at) {
        this.at = at;
        sum = new double[at.length / 3];
        for (int i = 1; i < sum.length; i++) sum[i] = sum[i - 1] + Math.hypot(at[i * 3] - at[i * 3 - 3], at[i * 3 + 2] - at[i * 3 - 1]);
        far = sum[sum.length - 1];
    }

    /** The shortest way, or null if there is none. */
    public static synchronized Track between(String from, String to) {
        String key = from + ">" + to;
        if (KNOWN.containsKey(key)) return KNOWN.get(key);
        Map<String, Double> far = new HashMap<String, Double>();
        Map<String, Leg> by = new HashMap<String, Leg>();
        far.put(from, 0.);
        for (boolean more = true; more; ) {
            more = false;
            for (Leg l : LEGS) for (int way = 0; way < 2; way++) {
                String a = way == 0 ? l.from : l.to, b = way == 0 ? l.to : l.from;
                if (!far.containsKey(a) || far.containsKey(b) && far.get(b) <= far.get(a) + l.far) continue;
                far.put(b, far.get(a) + l.far);
                by.put(b, l);
                more = true;
            }
        }
        Track t = null;
        if (far.containsKey(to) && !from.equals(to)) {
            List<Leg> all = new ArrayList<Leg>();
            List<Boolean> back = new ArrayList<Boolean>();
            for (String b = to; !b.equals(from); ) {
                Leg l = by.get(b);
                all.add(l);
                back.add(!l.to.equals(b));
                b = l.to.equals(b) ? l.from : l.to;
            }
            Collections.reverse(all);
            Collections.reverse(back);
            List<Double> at = new ArrayList<Double>();
            for (int k = 0; k < all.size(); k++) {
                double[] p = all.get(k).at;
                int n = p.length / 3;
                for (int i = 0; i < n; i++) {
                    int o = (back.get(k) ? n - 1 - i : i) * 3, had = at.size();
                    // Where two meet it is the same spot twice.
                    if (i == 0 && k > 0 && Math.hypot(p[o] - at.get(had - 3), p[o + 2] - at.get(had - 1)) < .05) continue;
                    for (int c = 0; c < 3; c++) at.add(p[o + c]);
                }
            }
            double[] d = new double[at.size()];
            for (int i = 0; i < d.length; i++) d[i] = at.get(i);
            t = new Track(d);
        }
        KNOWN.put(key, t);
        return t;
    }

    /** So many blocks along it: x, about how high, z and the way one faces, into the first four of these. Before its beginning and past its end it is the beginning and the end. */
    public void at(double d, double[] out) {
        d = Math.max(0, Math.min(far, d));
        int lo = 0, hi = sum.length - 2;
        while (lo < hi) {
            int m = (lo + hi + 1) / 2;
            if (sum[m] <= d) lo = m;
            else hi = m - 1;
        }
        int a = lo * 3;
        double k = Math.max(0, Math.min(1, (d - sum[lo]) / Math.max(1e-9, sum[lo + 1] - sum[lo])));
        for (int c = 0; c < 3; c++) out[c] = at[a + c] + (at[a + 3 + c] - at[a + c]) * k;
        out[3] = Math.toDegrees(Math.atan2(-(at[a + 3] - at[a]), at[a + 5] - at[a + 2]));
    }

    /** As {@link #at}, with the corners walked round and not turned on: where one is between a little before and a little after. */
    public void round(double d, double[] out) {
        double[] a = new double[4], b = new double[4];
        at(d, out);
        at(d - 1.2, a);
        at(d + 1.2, b);
        out[0] = (a[0] + b[0] + out[0] * 2) / 4;
        out[2] = (a[2] + b[2] + out[2] * 2) / 4;
        if (Math.hypot(b[0] - a[0], b[2] - a[2]) > .1) out[3] = Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[2] - a[2]));
    }

    /** How far along it one is nearest to there. */
    public double near(double x, double z) {
        double best = 0, least = 1e18;
        for (int i = 0; i + 1 < sum.length; i++) {
            double ax = at[i * 3], az = at[i * 3 + 2], dx = at[i * 3 + 3] - ax, dz = at[i * 3 + 5] - az, l = dx * dx + dz * dz;
            double k = l == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / l)), ex = ax + dx * k - x, ez = az + dz * k - z;
            if (ex * ex + ez * ez < least) {
                least = ex * ex + ez * ez;
                best = sum[i] + Math.sqrt(l) * k;
            }
        }
        return best;
    }
}
