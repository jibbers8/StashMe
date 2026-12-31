package com.hoard.engine.cast;

import java.util.ArrayList;
import java.util.List;

/**
 * A movement written down as a few poses and when each is reached. Everything in it is on top of what the body is doing anyway, so it
 * starts and ends at nothing. A pose is written in words, with bars between:
 * <pre>
 * chest -10 35 0        turns a bone, in degrees: + is back (or up, for a head or an arm hanging down), + is to its left, + leans left
 * hip+ 0 -3 2           moves it, in pixels
 * head* 1.1 1.1 1.1     grows it
 * handR@ 6 20 -8 ...    where a hand goes, in the chest's space, and then its yaw, pitch and roll, and last how far the elbow swings round
 * handR~ 0 1 0          the same, but on top of wherever it is held ready
 * footR@ 0 0 -6 ...     where a foot goes from its own place, over the ground as it was when this began: its yaw and pitch may follow
 * #grip -1              a dial of the body's own
 * </pre>
 * What a pose does not mention stays as it was in the one before. After the last one everything goes home.
 */
final class Clip {
    /** Numbers from here on are not bones: eight for each limb, and then the dials. */
    static final int LIMBS = 100000, DIALS = 200000;

    private static final float TURN = (float) (Math.PI * 2);

    private static final class Key {
        float time;
        char ease;
        String pose;
    }

    private final Body body;
    private final List<Key> keys = new ArrayList<Key>();
    private float[] times;
    private char[] eases;
    private int[] tracks;
    /** For each track, for each key: its value, and how fast it is changing there. */
    private float[][] value, slope;
    /** Seconds each track runs behind: what hangs from something follows it. */
    private float[] late;
    /** How quickly it takes hold of the body and lets go. */
    float in = .1f, out = .22f;
    /** Its legs go on walking while it does this. */
    boolean walking;
    final float end;

    private final float gone;

    Clip(Body body, Act act) {
        this.body = body;
        end = act.end;
        gone = act.flies() ? 0 : act.moved(end) * body.grain;
        key(0, ' ', "");
    }

    Clip walking() {
        walking = true;
        return this;
    }

    private float size = 1;

    /** Hands and bones are moved this many times as far as written: the same act for a bigger body. Feet are over the ground, and stay as written. */
    Clip big(double k) {
        size = (float) k;
        return this;
    }

    Clip holds(double in, double out) {
        this.in = (float) in;
        this.out = (float) out;
        return this;
    }

    /**
     * ease is how it gets here from the one before: ' ' flows through without stopping; 's' slow, quick, slow; 'o' off at once and
     * settling; 'i' gathering speed, stopping dead; 'b' goes past and comes back; 'l' even.
     */
    Clip key(double time, char ease, String pose) {
        Key k = new Key();
        k.time = (float) time;
        k.ease = ease;
        k.pose = pose;
        keys.add(k);
        times = null;
        return this;
    }

    Clip key(double time, String pose) {
        return key(time, ' ', pose);
    }

    private synchronized void read() {
        if (times != null) return;
        List<Key> all = new ArrayList<Key>(keys);
        if (all.get(all.size() - 1).time < end - .001f) {
            Key k = new Key();
            k.time = end;
            k.ease = 's';
            k.pose = null;
            all.add(k);
        }
        int n = all.size();
        java.util.TreeMap<Integer, float[]> found = new java.util.TreeMap<Integer, float[]>();
        for (int i = 0; i < n; i++) {
            for (float[] v : found.values()) v[i] = i == 0 || all.get(i).pose == null ? 0 : v[i - 1];
            if (all.get(i).pose == null) continue;
            for (String part : all.get(i).pose.split("\\|")) {
                String[] w = part.trim().split("\\s+");
                // One act may be shared by faces that have a jaw and helms that have not.
                if (w[0].isEmpty() || w[0].equals("jaw") && !body.model.has("jaw")) continue;
                String name = w[0];
                float[] num = new float[w.length - 1];
                for (int j = 0; j < num.length; j++) num[j] = Float.parseFloat(w[j + 1]);
                char last = name.charAt(name.length() - 1);
                String of = name.substring(0, name.length() - 1);
                if (name.charAt(0) == '#') {
                    set(found, DIALS + body.dial(name.substring(1)), n, i, num[0]);
                } else if (last == '@' || last == '~') {
                    int limb = body.limb(of);
                    float[] ready = last == '@' && !body.limbs.get(limb).foot ? body.ready(limb) : null;
                    for (int j = 0; j < num.length; j++) {
                        // A foot's two are yaw and pitch, a hand's three yaw, pitch and roll, then the elbow.
                        float v = num[j] * (j < 3 && !body.limbs.get(limb).foot ? size : 1) - (ready == null ? 0 : ready[j]);
                        set(found, LIMBS + limb * 8 + j, n, i, j > 2 ? (float) Math.toRadians(v) : v);
                    }
                } else if (last == '+') {
                    for (int j = 0; j < 3; j++) set(found, body.model.get(of).index * 9 + 3 + j, n, i, num[j] * size);
                } else if (last == '*') {
                    for (int j = 0; j < 3; j++) set(found, body.model.get(of).index * 9 + 6 + j, n, i, num[j] - 1);
                } else {
                    for (int j = 0; j < 3; j++) set(found, body.model.get(name).index * 9 + j, n, i, (float) Math.toRadians(num[j]));
                }
            }
        }
        // If the body has gone somewhere, home is there.
        if (gone != 0) for (int l = 0; l < body.limbs.size(); l++) if (body.limbs.get(l).foot) set(found, LIMBS + l * 8 + 2, n, n - 1, -gone);
        int many = found.size(), t = 0;
        tracks = new int[many];
        value = new float[many][];
        slope = new float[many][];
        late = new float[many];
        float[] at = new float[n];
        eases = new char[n];
        for (int i = 0; i < n; i++) {
            at[i] = all.get(i).time;
            eases[i] = all.get(i).ease;
        }
        for (java.util.Map.Entry<Integer, float[]> e : found.entrySet()) {
            tracks[t] = e.getKey();
            value[t] = e.getValue();
            slope[t] = slopes(at, e.getValue());
            late[t] = body.late(e.getKey());
            t++;
        }
        times = at;
    }

    private static void set(java.util.Map<Integer, float[]> m, int track, int n, int i, float v) {
        float[] a = m.get(track);
        if (a == null) m.put(track, a = new float[n]);
        a[i] = v;
    }

    /** So that it flows through its poses without ever going past one. */
    private static float[] slopes(float[] t, float[] v) {
        int n = v.length;
        float[] s = new float[n];
        for (int i = 1; i < n - 1; i++) {
            float a = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), b = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
            if (a * b <= 0) continue;
            float wa = 2 * (t[i + 1] - t[i]) + (t[i] - t[i - 1]), wb = (t[i + 1] - t[i]) + 2 * (t[i] - t[i - 1]);
            s[i] = (wa + wb) / (wa / a + wb / b);
        }
        return s;
    }

    /** 0 to 1: how much of the body it has hold of. */
    float hold(float time) {
        return Math.min(Ease.soft(time / in), Ease.soft((end - time) / out));
    }

    /** Adds itself, as it is so many seconds in, to the pose and to what the limbs and dials are to do. */
    void add(Body.State s, float[] pose, float time, float much) {
        if (times == null) read();
        int n = times.length;
        for (int k = 0; k < tracks.length; k++) {
            float t = Math.max(0, Math.min(end, time)) - late[k] * Math.min(1, (end - time) * 5);
            if (t <= 0) continue;
            int i = 1;
            while (i < n - 1 && times[i] <= t) i++;
            float a = value[k][i - 1], b = value[k][i], v, span = times[i] - times[i - 1], u = Ease.clamp((t - times[i - 1]) / span);
            if (a == b && slope[k][i] == 0 && slope[k][i - 1] == 0) v = a;
            else switch (eases[i]) {
                case 's': v = a + (b - a) * Ease.soft(u); break;
                case 'o': v = a + (b - a) * Ease.out(u); break;
                case 'i': v = a + (b - a) * Ease.in(u); break;
                case 'b': v = a + (b - a) * Ease.past(u); break;
                case 'l': v = a + (b - a) * u; break;
                default:
                    float u2 = u * u, u3 = u2 * u, ma = i > 1 && eases[i - 1] != ' ' ? 0 : slope[k][i - 1], mb = i < n - 1 && eases[i + 1] != ' ' ? 0 : slope[k][i];
                    v = (2 * u3 - 3 * u2 + 1) * a + (u3 - 2 * u2 + u) * span * ma + (-2 * u3 + 3 * u2) * b + (u3 - u2) * span * mb;
            }
            int track = tracks[k];
            // Somebody who has gone right round and is letting go of it does not unwind.
            if (much < 1 && (track < LIMBS ? track % 9 < 3 : track < DIALS && (track - LIMBS & 7) == 3)) v -= TURN * Math.round(v / TURN);
            v *= much;
            if (track >= DIALS) s.dial[track - DIALS] += v;
            else if (track >= LIMBS) {
                int j = track - LIMBS;
                s.aim[j] += v;
                // A foot that is on its way somewhere else is picked up to get there.
                if (body.limbs.get(j >> 3).foot && (j & 7) != 1 && (j & 7) < 3 && a != b) s.lift[j >> 3] = Math.max(s.lift[j >> 3], (float) Math.sin(u * Math.PI) * Math.min(3.5f, Math.abs(b - a) * .4f) * much);
            } else pose[track] += v;
        }
    }
}
