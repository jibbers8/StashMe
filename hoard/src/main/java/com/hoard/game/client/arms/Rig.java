package com.hoard.game.client.arms;

import com.hoard.engine.M4;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import java.util.List;

/** Turns two {@link Hand}s into arms, and what they hold into something to draw. */
public final class Rig {
    /** Models are a pixel to a sixteenth of a block; in front of our own nose that is a little big. */
    public static final float SIZE = .72f;
    private final Pose[] poses = new Pose[12];
    private final float[] turn = new float[16], one = new float[16];
    /** Where the elbows are, near enough. */
    public final float[][] elbow = {{-.62f, -1.0f, .22f}, {.62f, -1.0f, .22f}};

    public void elbows(double lx, double ly, double lz, double rx, double ry, double rz) {
        elbow[0][0] = (float) lx;
        elbow[0][1] = (float) ly;
        elbow[0][2] = (float) lz;
        elbow[1][0] = (float) rx;
        elbow[1][1] = (float) ry;
        elbow[1][2] = (float) rz;
    }

    private Pose pose(int slot, Model m) {
        Pose p = poses[slot];
        if (p == null || p.model != m) poses[slot] = p = new Pose(m);
        return p;
    }

    /** What is in a hand. slot is any number under 12, but for 6 and 7, the arms, that is used for one thing only in a frame. */
    public Stage.Actor held(List<Stage.Actor> out, int slot, Model m, Hand h, float size) {
        Pose p = pose(slot, m).clear().settle();
        float[] y = h.along(), x = h.edge();
        return put(out, p, h.x, h.y, h.z, x, y, size);
    }

    /** The same, when something about the model itself has been set: a bow that bends. */
    public Pose posed(int slot, Model m) {
        return pose(slot, m).clear();
    }

    public Stage.Actor held(List<Stage.Actor> out, Pose p, Hand h, float size) {
        return put(out, p.settle(), h.x, h.y, h.z, h.edge(), h.along(), size);
    }

    /** Whether an arm held high is turned out to its side. Not for one that draws a bow, which has an elbow of its own. */
    boolean raised = true;

    /** The arm that holds it. side 1 is the right. */
    public Stage.Actor arm(List<Stage.Actor> out, Model m, Hand h, int side) {
        Pose p = pose(side > 0 ? 6 : 7, m).clear();
        String e = side > 0 ? "R" : "L";
        p.grow((h.open < .5f ? "flat" : "fist") + e, 0, 0, 0);
        p.settle();
        float[] y = h.along(), s = elbow[side > 0 ? 1 : 0], z = {s[0] - h.x, s[1] - h.y, s[2] - h.z};
        // A raised arm would hide what it swings, so it is held out to its own side and further off than anybody's could be.
        float high = Math.max(0, Math.min(1, (h.y + .40f) / .34f));
        if (high > 0 && raised) {
            high = high * high * (3 - 2 * high);
            float[] aside = {side > 0 ? .95f : -.42f, side > 0 ? -.62f : -.95f, .10f};
            for (int i = 0; i < 3; i++) z[i] += (aside[i] - z[i]) * high;
        }
        unit(z);
        // A wrist only bends so far, so the elbow comes round to help.
        float k = dot(z, y) * .6f;
        for (int i = 0; i < 3; i++) z[i] -= k * y[i];
        unit(z);
        k = dot(z, y);
        float[] up = {y[0] - k * z[0], y[1] - k * z[1], y[2] - k * z[2]};
        unit(up);
        float[] x = cross(up, z);
        return put(out, p, h.x, h.y, h.z, x, up, SIZE);
    }

    private Stage.Actor put(List<Stage.Actor> out, Pose p, float px, float py, float pz, float[] x, float[] y, float size) {
        float[] z = cross(x, y);
        M4.identity(turn);
        for (int i = 0; i < 3; i++) {
            turn[i] = x[i];
            turn[4 + i] = y[i];
            turn[8 + i] = z[i];
        }
        for (float[] b : p.at) {
            M4.times(turn, b, one);
            System.arraycopy(one, 0, b, 0, 16);
        }
        Stage.Actor a = new Stage.Actor(p).at(px, py, pz, 180);
        a.scale = size;
        out.add(a);
        return a;
    }

    static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static void unit(float[] a) {
        float l = (float) Math.sqrt(dot(a, a));
        if (l < 1e-5f) {
            a[2] = 1;
            return;
        }
        for (int i = 0; i < 3; i++) a[i] /= l;
    }
}
