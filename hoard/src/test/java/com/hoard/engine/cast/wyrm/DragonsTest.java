package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Pose;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Everything every dragon can do, sixty times a second, looking for what an eye would call a glitch. */
public class DragonsTest {
    private static final float DT = 1 / 60f;
    /** Faster than this, in its own lengths a second, and it was not a movement but a jump. */
    private static final float SUDDEN = 15;

    private static Beast[] all() {
        return new Beast[]{new Hatchling(), new Hound(), new Mount(), new Skyborn(), new Hawthorn(), new Dirge(), new Kiln(), new Vesper()};
    }

    /** One of them living through some time; keeps the fastest any bone went, in its own lengths a second. */
    private static final class Watch {
        final Beast b;
        final Pose p;
        final Motion m = new Motion();
        final float[][] was;
        final float size;
        float worst;
        String where = "";

        Watch(Beast b) {
            this.b = b;
            p = new Pose(b.model());
            was = new float[p.at.length][3];
            m.moodIn = 1;
            b.pose(p, m);
            float lo = 0, hi = 0;
            for (float[] a : p.at) {
                lo = Math.min(lo, a[14]);
                hi = Math.max(hi, a[14]);
            }
            size = hi - lo;
            keep();
        }

        void keep() {
            for (int i = 0; i < was.length; i++) System.arraycopy(p.at[i], 12, was[i], 0, 3);
        }

        void step(String doing) {
            m.time += DT;
            m.walked += m.forward * DT;
            b.pose(p, m);
            for (int i = 0; i < was.length; i++) {
                float[] a = p.at[i];
                for (float v : a) assertTrue(b.model().name + " " + doing + ": a bone is nowhere", !Float.isNaN(v) && !Float.isInfinite(v));
                float d = (float) Math.sqrt(sq(a[12] - was[i][0]) + sq(a[13] - was[i][1]) + sq(a[14] - was[i][2])) / size / DT;
                if (d > worst) {
                    worst = d;
                    where = doing + " at " + (m.dead >= 0 ? m.dead : m.act != null ? m.actTime : m.time) + ", bone " + b.model().bones.get(i).name;
                }
            }
            keep();
        }

        static float sq(float v) {
            return v * v;
        }
    }

    @Test
    public void nothingJumps() {
        StringBuilder bad = new StringBuilder();
        for (Beast b : all()) {
            for (Act a : b.acts()) {
                Watch w = new Watch(b);
                boolean rolls = a.name.equals("roll");
                for (int i = 0; i < 20; i++) w.step("standing");
                w.m.act = a;
                for (float t = 0; t < Math.min(a.end, 8); t += DT) {
                    w.m.actTime = t;
                    w.m.forward = rolls && t > a.strike && t < a.spent ? 12 : 0;
                    w.step(a.name);
                }
                w.m.act = null;
                w.m.actTime = 0;
                for (int i = 0; i < 40; i++) w.step("after " + a.name);
                if (w.worst > (a.name.equals("startle") ? 18 : SUDDEN)) bad.append(b.model().name).append(' ').append(w.where).append(": ").append(w.worst).append('\n');
            }
            Watch w = new Watch(b);
            w.m.dead = 0;
            for (float t = 0; t < 9; t += DT) {
                w.m.dead = t;
                w.step("dying");
            }
            if (w.worst > SUDDEN) bad.append(b.model().name).append(' ').append(w.where).append(": ").append(w.worst).append('\n');
            w = new Watch(b);
            for (float t = 0; t < 12; t += DT) {
                w.m.forward = t < 6 ? t * 2 : 12 - (t - 6) * 2;
                w.m.turning = (float) Math.sin(t) * 60;
                w.m.grounded = t < 4 || t > 9;
                w.m.up = (float) Math.sin(t * 2) * 5;
                w.step(w.m.grounded ? "going" : "flying");
            }
            if (w.worst > SUDDEN) bad.append(b.model().name).append(' ').append(w.where).append(": ").append(w.worst).append('\n');
        }
        assertTrue(bad.toString(), bad.length() == 0);
    }

    @Test
    public void whatBreaksLeavesAPiece() {
        for (Beast b : all()) {
            boolean over = false;
            for (Part q : b.parts()) {
                assertNotNull(b.model().get(q.bone));
                if (q.breaks > 0) {
                    assertNotNull(q.name, q.piece);
                    assertTrue(q.name + " comes after something that does not break", !over);
                } else over = true;
            }
        }
    }

    /** A foot that is standing stays where it is while the ground goes by under it: all through one step it drifts by less than half a pixel. */
    @Test
    public void feetHold() {
        StringBuilder bad = new StringBuilder();
        for (Beast b : all()) {
            if (b instanceof Vesper) continue;
            Pose p = new Pose(b.model());
            Motion m = new Motion();
            m.moodIn = 1;
            float v = b instanceof Hatchling ? .5f : 1.6f, worst = 0;
            float[] was = new float[4], last = new float[4];
            boolean[] down = new boolean[4];
            String[] names = {"footFL", "footFR", "footBL", "footBR"};
            for (int n = 0; n < 600; n++) {
                m.time += DT;
                m.forward = v;
                m.walked += v * DT;
                b.pose(p, m);
                for (int i = 0; i < 4; i++) {
                    if (!has(b, names[i])) continue;
                    float[] a = p.at[b.model().get(names[i]).index];
                    Kept k = (Kept) m.kept;
                    // Not while the heel is coming up to leave.
                    boolean on = k.step[i] < 0 && a[13] < .02f * b.model().grain;
                    was[i] = on && down[i] ? was[i] + a[14] - last[i] - v * DT * b.model().grain : 0;
                    last[i] = a[14];
                    if (n > 60) worst = Math.max(worst, Math.abs(was[i]) / b.model().grain);
                    down[i] = on;
                }
            }
            if (worst > .06f) bad.append(b.model().name).append(" slides by ").append(worst).append('\n');
        }
        assertTrue(bad.toString(), bad.length() == 0);
    }

    /** What the fights stand on: the solid of each great dragon is where its body is, whatever it does, and is worked out into the same arrays. */
    @Test
    public void solidIsWhereTheBodyIs() {
        String[] all = {"head", "chest", "belly", "haunches"};
        for (Beast b : new Beast[]{new Hawthorn(), new Dirge(), new Kiln(), new Vesper()}) {
            java.util.List<String> names = java.util.Arrays.asList(b.bulks());
            // Vesper is one long back from her chest to the end of her.
            for (String n : b instanceof Vesper ? new String[]{"head", "chest", "back1"} : all) assertTrue(b.model().name + " has no " + n + ": " + names, names.contains(n));
            assertTrue(b.model().name + " has no neck or tail: " + names, names.contains("neck1") && (names.contains("tail1") || b instanceof Vesper));
            for (Act a : b.acts()) {
                Motion m = new Motion();
                m.moodIn = 1;
                m.act = a;
                float[][] out = null;
                for (float t = 0; t < Math.min(a.end, 6); t += .1f) {
                    m.time += .1f;
                    m.actTime = t;
                    float[][] was = out;
                    out = b.bulk(m, out);
                    assertTrue(was == null || was == out);
                    for (int i = 0; i < out.length; i++) {
                        float[] o = out[i];
                        for (int k = 0; k < 3; k++) {
                            float wide = o[k + 3] - o[k];
                            assertTrue(b.model().name + " " + a.name + " at " + t + ": " + names.get(i) + " is " + wide, wide > 0 && wide < 14);
                        }
                    }
                }
            }
        }
    }

    /** After it has struck, the head of a dragon on the ground is where a sword reaches it, and it stays there for a while. */
    @Test
    public void theHeadComesDown() {
        StringBuilder bad = new StringBuilder();
        for (Beast b : new Beast[]{new Hawthorn(), new Dirge(), new Kiln()}) {
            int head = java.util.Arrays.asList(b.bulks()).indexOf("head");
            for (Act a : b.acts()) {
                if (!java.util.Arrays.asList("bite", "clawL", "clawR", "stomp", "breath", "pant", "wingL", "wingR", "hammer", "stamp").contains(a.name)) continue;
                Motion m = new Motion();
                m.moodIn = 1;
                m.act = a;
                float[][] out = null;
                float low = 0;
                for (float t = 0; t < a.end; t += DT) {
                    m.time += DT;
                    m.actTime = t;
                    out = b.bulk(m, out);
                    if (t >= a.strike && out[head][1] < 1.6f) low += DT;
                }
                if (low < .8f) bad.append(b.model().name).append(' ').append(a.name).append(": low for ").append(low).append('\n');
            }
        }
        assertTrue(bad.toString(), bad.length() == 0);
    }

    /** Gold eyes and drops of it are only there when it is broken, and then they are. */
    @Test
    public void goldIsForWhenItIsBroken() {
        for (Beast b : new Beast[]{new Hawthorn(), new Dirge(), new Kiln(), new Vesper()}) {
            boolean dripped = false;
            for (int broken = 0; broken < 2; broken++) {
                Pose p = new Pose(b.model());
                Motion m = new Motion();
                m.moodIn = 1;
                m.broken = broken;
                for (int i = 0; i < 90; i++) {
                    m.time += DT;
                    b.pose(p, m);
                    for (com.hoard.engine.model.Model.Bone q : b.model().bones) {
                        boolean sap = q.name.startsWith("sap");
                        if (!sap && !q.name.equals("gilt")) continue;
                        float[] a = p.at[q.index];
                        float size = (float) Math.sqrt(a[4] * a[4] + a[5] * a[5] + a[6] * a[6]);
                        if (broken == 0) assertTrue(b.model().name + " shows " + q.name, size < .01f);
                        else if (sap) dripped |= size > .5f;
                        else assertTrue(b.model().name + " has no gold in its eyes", size > .5f);
                    }
                }
            }
            assertTrue(b.model().name + " does not drip", dripped);
        }
    }

    private static boolean has(Beast b, String bone) {
        for (com.hoard.engine.model.Model.Bone q : b.model().bones) if (q.name.equals(bone)) return true;
        return false;
    }
}
