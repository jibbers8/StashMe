package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The mill that walks: its feet hold, and asleep there is nothing of it to be seen. */
public class LodgerTest {
    private static final float DT = 1 / 20f;
    private final Lodger lodger = new Lodger();

    @Test
    public void feetHold() {
        Pose p = new Pose(lodger.model());
        Motion m = new Motion();
        m.forward = 1.1f;
        m.turning = 9;
        double x = 0, z = 0, yaw = 0, worst = 0;
        double[][] last = new double[6][];
        int held = 0;
        for (int i = 0; i < 600; i++) {
            lodger.pose(p, m);
            for (int f = 0; f < 6; f++) {
                float[] a = p.point("tip" + f % 3 + (f < 3 ? "L" : "R"), 0, -13, 0);
                double c = Math.cos(yaw), s = Math.sin(yaw), ahead = -a[2], wx = x - s * ahead - c * a[0], wz = z + c * ahead - s * a[0];
                assertTrue("a foot at " + a[1], a[1] > -.2 && a[1] < 3.2);
                if (a[1] < .06 && last[f] != null) {
                    worst = Math.max(worst, Math.hypot(wx - last[f][0], wz - last[f][1]));
                    held++;
                }
                last[f] = a[1] < .06 ? new double[]{wx, wz} : null;
            }
            m.time += DT;
            m.walked += m.forward * DT;
            x += -Math.sin(yaw) * m.forward * DT;
            z += Math.cos(yaw) * m.forward * DT;
            yaw += Math.toRadians(m.turning) * DT;
        }
        assertTrue("held only " + held, held > 1500);
        assertTrue("slid " + worst + " blocks in a tick", worst < .05);
    }

    @Test
    public void asleepItIsAMill() {
        Pose p = new Pose(lodger.model());
        Motion m = new Motion();
        for (float s = 0; s < 1; s += DT / Lodger.FOLD) step(p, m, s);
        for (int i = 0; i < 100; i++) step(p, m, 1);
        for (Model.Bone b : lodger.model().bones) {
            if (!b.name.startsWith("thigh") && !b.name.startsWith("shin") && !b.name.startsWith("tip")) continue;
            float[] box = lodger.model().bounds(b.index);
            for (int i = 0; i < 8; i++) {
                float[] a = p.point(b.name, box[(i & 1) * 3], box[1 + (i >> 1 & 1) * 3], box[2 + (i >> 2) * 3]);
                assertTrue(b.name + " sticks out at " + a[1], a[1] < .35);
            }
        }
        // And it stands still enough to be one, whatever the wind does.
        float[] at = p.at[lodger.model().get(Lodger.BACK).index].clone();
        for (int i = 0; i < 60; i++) {
            step(p, m, 1);
            for (int j = 0; j < 16; j++) assertEquals(at[j], p.at[lodger.model().get(Lodger.BACK).index][j], .05);
        }
        assertEquals(0, at[13], .6);
    }

    private void step(Pose p, Motion m, float s) {
        m.extra = s;
        m.time += DT;
        lodger.pose(p, m);
        m.felt.clear();
    }

    /** One can get from the ground to the deck, half a block at a time. */
    @Test
    public void theStairsGoUp() {
        float[] f = Lodger.FLOORS;
        float at = 0;
        boolean[] been = new boolean[f.length / 5];
        for (boolean more = true; more; ) {
            more = false;
            for (int i = 0; i < been.length; i++) {
                if (been[i] || f[i * 5 + 4] > at + .55f) continue;
                been[i] = more = true;
                at = Math.max(at, f[i * 5 + 4]);
            }
        }
        assertTrue("only up to " + at, at > 4.8);
    }
}
