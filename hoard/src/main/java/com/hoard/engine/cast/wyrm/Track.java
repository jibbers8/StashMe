package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Act;

import java.util.Arrays;

/** One piece of acting: how far each string of {@link Pull} is pulled at each moment. A string that is given nothing is left alone. */
final class Track {
    private static final int SMOOTH = 0, FAST = 1, SLOW = 2, HOLD = 3;

    final Act act;
    /** If not 0, it goes round and round between this moment and the end. */
    float loopFrom = -1, loopTo;
    private final float[][] time = new float[Pull.MANY][], value = new float[Pull.MANY][];
    private final byte[][] how = new byte[Pull.MANY][];
    private int[] used = new int[0];

    Track(Act act) {
        this.act = act;
    }

    /** At this moment, these: string, value, string, value. Eases in and out. */
    Track key(double at, double... pulls) {
        return key(SMOOTH, at, pulls);
    }

    /** The same, but getting there faster and faster, and stopping dead: a blow. */
    Track slam(double at, double... pulls) {
        return key(FAST, at, pulls);
    }

    /** The same, but starting at once and slowing as it arrives: a flinch, a follow-through. */
    Track ease(double at, double... pulls) {
        return key(SLOW, at, pulls);
    }

    /** All of these back to nothing. */
    Track rest(double at, int... strings) {
        double[] p = new double[strings.length * 2];
        for (int i = 0; i < strings.length; i++) p[i * 2] = strings[i];
        return key(SMOOTH, at, p);
    }

    /** Everything it has touched back to nothing. */
    Track rest(double at) {
        // A foot that has been told where to stand is kept to it until the last thing that happens, and not let go of little by little from the start.
        float last = 0;
        for (int c : used) last = Math.max(last, time[c][time[c].length - 1]);
        for (int c : used) {
            int n = time[c].length;
            if (c >= Pull.FW && c < Pull.LUNG && (c - Pull.FW) % Pull.FOOT == 0 && value[c][n - 1] != 0 && time[c][n - 1] < last) add(c, last, value[c][n - 1], HOLD);
        }
        return rest(at, used.clone());
    }

    /** Everything stays as it was at the key before until now. */
    Track hold(double at) {
        for (int c : used) add(c, at, value[c][value[c].length - 1], HOLD);
        return this;
    }

    // ---- what it does to the world, and when

    float[] cueAt = {}, cueHard = {};
    String[] cueWhat = {}, cueBone = {};

    /** At this moment the world feels this, at the place of this bone. */
    Track cue(double at, String what, String bone, double strength) {
        int n = cueAt.length;
        cueAt = Arrays.copyOf(cueAt, n + 1);
        cueHard = Arrays.copyOf(cueHard, n + 1);
        cueWhat = Arrays.copyOf(cueWhat, n + 1);
        cueBone = Arrays.copyOf(cueBone, n + 1);
        cueAt[n] = (float) at;
        cueHard[n] = (float) strength;
        cueWhat[n] = what;
        cueBone[n] = bone;
        return this;
    }

    /** The same thing with left and right changed over. */
    Track mirror(Track from) {
        for (int c : from.used) {
            int to = c;
            float sign = 1;
            if (c == Pull.BX || c == Pull.YAW || c == Pull.ROLL || c == Pull.BEND || c == Pull.TWIST || c == Pull.HX || c == Pull.HW || c == Pull.HR || c == Pull.TW || c == Pull.TCW) sign = -1;
            else if (c >= Pull.OPEN && c < Pull.OPEN + Pull.WING) to = c + Pull.WING;
            else if (c >= Pull.OPEN + Pull.WING && c < Pull.FW) to = c - Pull.WING;
            else if (c >= Pull.FW && c < Pull.LUNG) {
                int foot = (c - Pull.FW) / Pull.FOOT, part = (c - Pull.FW) % Pull.FOOT;
                to = Pull.FW + (foot ^ 1) * Pull.FOOT + part;
                if (Pull.FW + part == Pull.FX) sign = -1;
            }
            time[to] = from.time[c];
            how[to] = from.how[c];
            value[to] = from.value[c].clone();
            for (int i = 0; i < value[to].length; i++) value[to][i] *= sign;
            used = Arrays.copyOf(used, used.length + 1);
            used[used.length - 1] = to;
        }
        for (int i = 0; i < from.cueAt.length; i++) {
            String b = from.cueBone[i];
            cue(from.cueAt[i], from.cueWhat[i], b.endsWith("L") ? b.substring(0, b.length() - 1) + "R" : b.endsWith("R") ? b.substring(0, b.length() - 1) + "L" : b, from.cueHard[i]);
        }
        loopFrom = from.loopFrom;
        loopTo = from.loopTo;
        return this;
    }

    Track loop(double from, double to) {
        loopFrom = (float) from;
        loopTo = (float) to;
        return this;
    }

    private Track key(int kind, double at, double[] pulls) {
        for (int i = 0; i < pulls.length; i += 2) {
            int c = (int) pulls[i];
            if (c >= 100) {
                add(c - 100, at, pulls[i + 1], kind);
                add(c - 100 + Pull.WING, at, pulls[i + 1], kind);
            } else add(c, at, pulls[i + 1], kind);
        }
        return this;
    }

    private void add(int c, double at, double v, int kind) {
        if (time[c] == null) {
            time[c] = new float[]{0};
            value[c] = new float[]{0};
            how[c] = new byte[]{0};
            used = Arrays.copyOf(used, used.length + 1);
            used[used.length - 1] = c;
        }
        int n = time[c].length;
        if (at == 0) {
            value[c][0] = (float) v;
            return;
        }
        if (at <= time[c][n - 1]) throw new IllegalArgumentException((act == null ? "a track" : act.name) + ": string " + c + " goes back in time at " + at);
        time[c] = Arrays.copyOf(time[c], n + 1);
        value[c] = Arrays.copyOf(value[c], n + 1);
        how[c] = Arrays.copyOf(how[c], n + 1);
        time[c][n] = (float) at;
        value[c][n] = (float) v;
        how[c][n] = (byte) kind;
    }

    private static float slope(float[] t, float[] v, byte[] h, int i) {
        if (i == 0 || i == t.length - 1 || h[i] == FAST || h[i] == HOLD || h[i + 1] == HOLD || h[i + 1] == FAST) return 0;
        float a = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), b = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
        // No overshooting: flat where it turns, and never steeper than three times the gentler side.
        if (a * b <= 0) return 0;
        float s = (a + b) / 2, most = 3 * Math.min(Math.abs(a), Math.abs(b));
        return Math.abs(s) > most ? Math.signum(s) * most : s;
    }

    float at(int c, float when) {
        float[] t = time[c], v = value[c];
        if (t == null) return 0;
        int n = t.length;
        if (when <= 0) return v[0];
        if (when >= t[n - 1]) return v[n - 1];
        int i = 1;
        while (t[i] < when) i++;
        float d = t[i] - t[i - 1], u = (when - t[i - 1]) / d, a = v[i - 1], b = v[i];
        switch (how[c][i]) {
            case FAST: return a + (b - a) * u * u * (.4f + .6f * u);
            case SLOW: return a + (b - a) * (1 - (1 - u) * (1 - u) * (1 - u));
            case HOLD: return b;
            default:
                float p = slope(t, v, how[c], i - 1) * d, q = slope(t, v, how[c], i) * d, uu = u * u, uuu = uu * u;
                return a * (2 * uuu - 3 * uu + 1) + p * (uuu - 2 * uu + u) + b * (3 * uu - 2 * uuu) + q * (uuu - uu);
        }
    }

    /** Adds this much of it to what is there. */
    void add(float when, float much, float[] to) {
        if (much == 0) return;
        if (loopFrom >= 0 && when > loopFrom) when = loopFrom + (when - loopFrom) % (loopTo - loopFrom);
        for (int c : used) to[c] += at(c, when) * much;
    }
}
