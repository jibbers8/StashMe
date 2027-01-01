package com.hoard.engine.gl;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.FloatBuffer;

/**
 * The dragon round the sun, as she is seen from everywhere in the country: so far away that she is nothing but her shape, and so big
 * that at first she is taken for cloud. She goes round about once in twenty minutes. Measured in radii of the sun, whose middle is 0:
 * x is to the right as we see it, y up, z towards us.
 */
final class Vesper {
    static final String[] ATTRIBUTES = {"aAt", "aFacing", "aPaint"};
    private static final int BONES = 84, STRIDE = 28;
    private final FloatBuffer f = BufferUtils.createFloatBuffer(900 * 24 * 7);
    private final int buffer = GL15.glGenBuffers();
    private final float[][] at = new float[BONES][3];
    private float time;

    void close() {
        GL15.glDeleteBuffers(buffer);
    }

    /** Where her back runs, k from 0 at the nose to 1 at the tip of the tail. */
    private void spine(float k, float[] o) {
        // Nearly two turns, tipped towards us, wider at the tail than at the neck; then the neck lifts away and the head hangs over us.
        double turn = time * Math.PI * 2 / 1200, a = turn + k * Math.PI * 2 * 1.86, r = 1.22 + .5 * k + .05 * Math.sin(k * 19 - time * .16);
        double x = Math.cos(a) * r, z = Math.sin(a) * r, y = 1.02 - 1.9 * k + .05 * Math.sin(k * 26 - time * .21);
        double lift = Math.max(0, 1 - k / .11);
        r = 1 + lift * lift * .34;
        x *= r;
        z *= r;
        y += lift * lift * .16 + .03 * Math.sin(time * .13) * lift;
        // The end of the tail hangs loose.
        double loose = Math.max(0, (k - .8) / .2);
        y -= loose * loose * .5;
        double tip = .42, roll = -.34, y2 = y * Math.cos(tip) - z * Math.sin(tip), z2 = y * Math.sin(tip) + z * Math.cos(tip);
        o[0] = (float) (x * Math.cos(roll) - y2 * Math.sin(roll));
        o[1] = (float) (x * Math.sin(roll) + y2 * Math.cos(roll));
        o[2] = (float) z2;
    }

    private static float thick(float k) {
        return k < .18f ? .08f + k * .72f : k < .3f ? .21f : .21f * (1 - (k - .3f) / .7f) + .012f;
    }

    /** A box with its middle at p, half as big as a, b and c, each a direction with its length. Paint: 0 black hide, 1 gold, 3 eye, 4 to 7 skin from the arm to the hem, 8 the shining line down her side. */
    private void box(float[] p, float[] a, float[] b, float[] c, float paint) {
        for (int i = 0; i < 6; i++) {
            float s = (i & 1) == 0 ? 1 : -1;
            float[] n = i < 2 ? a : i < 4 ? b : c, u = i < 2 ? b : i < 4 ? c : a, v = i < 2 ? c : i < 4 ? a : b;
            float l = s / (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            for (int k = 0; k < 4; k++) {
                float g = k == 0 || k == 3 ? 1 : -1, h = k < 2 ? s : -s;
                for (int j = 0; j < 3; j++) f.put(p[j] + n[j] * s + u[j] * g + v[j] * h);
                for (int j = 0; j < 3; j++) f.put(n[j] * l);
                f.put(paint);
            }
        }
    }

    private static float[] by(float[] a, float k) {
        return new float[]{a[0] * k, a[1] * k, a[2] * k};
    }

    private static float[] plus(float[] a, float[] b, float k) {
        return new float[]{a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k};
    }

    private static float[] cross(float[] a, float[] b) {
        return unit(new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]});
    }

    private static float[] unit(float[] a) {
        float l = (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return by(a, 1 / Math.max(l, 1e-6f));
    }

    private void build() {
        f.clear();
        for (int i = 0; i < BONES; i++) spine(i / (BONES - 1f), at[i]);
        for (int i = 0; i < BONES - 1; i++) {
            float k = i / (BONES - 1f), t = thick(k);
            float[] p = plus(by(at[i], .5f), at[i + 1], .5f), d = plus(at[i], at[i + 1], -1);
            float half = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]) / 2;
            float[] ahead = unit(d), out = unit(p), side = cross(ahead, out);
            out = cross(side, ahead);
            if (i < 3) continue;
            // Plates along her: every third one gold at the edges, and the belly, which lies against the sun, gold all along.
            box(p, by(ahead, half * (i % 3 == 0 ? 1.02f : .94f)), by(out, t * (i % 3 == 0 ? 1.08f : .96f)), by(side, t * (i % 3 == 0 ? 1.1f : 1)), 0);
            box(plus(p, out, -t * .82f), by(ahead, half * .9f), by(out, t * .3f), by(side, t * .72f), 1);
            for (int g = -1; g <= 1; g += 2) box(plus(p, side, g * t), by(ahead, half), by(out, Math.max(.008f, t * .09f)), by(side, .006f), 8);
            if (i % 2 == 0 && k < .8f) box(plus(plus(p, out, t * 1.35f), ahead, -t * .25f), by(unit(plus(ahead, out, -.6f)), t * .55f), by(unit(plus(out, ahead, .6f)), t * .16f), by(side, t * .14f), i % 4 == 0 ? 1 : 0);
        }
        // A fin like a leaf at the end of the tail.
        for (int i = BONES - 17; i < BONES - 1; i++) {
            float k = (i - BONES + 17) / 16f, high = .36f * (float) Math.pow(Math.sin(Math.PI * Math.pow(k, .8)), .8) + .01f;
            float[] p = plus(by(at[i], .5f), at[i + 1], .5f), d = plus(at[i], at[i + 1], -1), ahead = unit(d), out = cross(cross(ahead, unit(p)), ahead), side = cross(ahead, out);
            float half = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]) / 2;
            for (int g = -1; g <= 1; g += 2)
                for (int j = 0; j < 4; j++) box(plus(p, out, g * high * (j + .5f) / 4), by(ahead, half * 1.02f), by(out, high / 8), by(side, .008f), 4 + j);
        }
        // Her head is nearly twice as big as it would be, or nobody could tell from down here what she is.
        int was = f.position();
        head();
        for (int i = was; i < f.position(); i += 7) for (int j = 0; j < 3; j++) f.put(i + j, at[2][j] + (f.get(i + j) - at[2][j]) * 1.8f);
        for (int w = 0; w < 3; w++) {
            int i = 16 + w * 9;
            for (int s = -1; s <= 1; s += 2) wing(i, s, 1.9f - w * .36f, w);
        }
    }

    private void head() {
        float[] ahead = unit(plus(at[0], at[4], -1)), up = unit(new float[]{0, 1, .15f}), side = cross(ahead, up);
        up = cross(side, ahead);
        float[] p = plus(at[2], ahead, .02f);
        box(p, by(ahead, .13f), by(up, .07f), by(side, .085f), 0);
        box(plus(plus(p, ahead, .2f), up, -.005f), by(ahead, .11f), by(up, .04f), by(side, .05f), 0);
        // Nine rays of gold behind the head, like a sun of her own.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (i - 4) / 5.2;
            float[] d = unit(plus(plus(by(up, (float) Math.cos(a)), side, (float) Math.sin(a)), ahead, -.45f));
            float l = i % 2 == 0 ? .2f : .13f;
            box(plus(plus(p, ahead, -.12f), d, .06f + l), by(d, l), by(cross(d, ahead), .02f), by(cross(cross(d, ahead), d), .012f), 1);
        }
        float open = .035f + .02f * (float) Math.max(0, Math.sin(time * .11));
        box(plus(plus(p, ahead, .16f), up, -.05f - open), by(unit(plus(ahead, up, -open * 5)), .13f), by(up, .016f), by(side, .045f), 1);
        for (int s = -1; s <= 1; s += 2) {
            // Horns that sweep back in three lengths, and an eye.
            float[] h = plus(plus(plus(p, side, s * .06f), up, .06f), ahead, -.1f);
            for (int i = 0; i < 3; i++) {
                float[] d = unit(plus(plus(by(ahead, -1), up, .75f - i * .45f), side, s * (.3f - i * .1f)));
                float l = .085f - i * .012f, t = .024f - i * .006f;
                h = plus(h, d, l * .9f);
                box(h, by(d, l), by(cross(d, side), t), by(cross(d, up), t), i == 2 ? 1 : 0);
                h = plus(h, d, l * .9f);
            }
            box(plus(plus(plus(p, ahead, .09f), up, .03f), side, s * .082f), by(ahead, .022f), by(up, .012f), by(side, .006f), 3);
        }
    }

    /** Her wings are swept back and never wholly open: spread they would be as long as she is. Violet at the arm, gold at the hem. */
    private void wing(int bone, int s, float size, int which) {
        float[] ahead = unit(plus(at[bone - 1], at[bone + 1], -1)), out = unit(at[bone]), side = cross(ahead, out);
        out = cross(side, ahead);
        double turn = time * Math.PI * 2 * .09 - which * .13 * Math.PI * 2;
        float t = thick(bone / (BONES - 1f)), beat = (float) Math.sin(turn), late = (float) Math.sin(turn - .9);
        float[] p = plus(plus(at[bone], out, t * .7f), side, s * t * .7f);
        for (int i = 0; i < 10; i++) {
            float k = i / 9f, lean = .75f + .35f * beat - k * (.6f - .4f * late);
            float[] d = unit(plus(plus(by(side, s), out, lean), ahead, .1f - k * 1.5f));
            float l = size * (.062f - .012f * k);
            float[] back = unit(plus(by(ahead, -1), d, .2f)), flat = cross(d, back);
            back = cross(flat, d);
            p = plus(p, d, l);
            box(p, by(d, l * 1.04f), by(back, .034f * (1.2f - k)), by(flat, .03f * (1.2f - k)), 0);
            float deep = size * (.2f + .12f * (float) Math.sin(k * 2.4 + .3)) * (1.06f - k * .95f) * (i % 3 == 2 ? 1.22f : i % 3 == 1 ? 1 : .9f);
            for (int j = 0; j < 4; j++) box(plus(p, back, deep * (j + .5f) / 4), by(d, l * .995f), by(back, deep / 8), by(flat, .008f), 4 + j);
            p = plus(p, d, l);
        }
    }

    /** The shader is in use and knows where the sun is. */
    void draw(float time) {
        this.time = time;
        build();
        f.flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, f, GL15.GL_STREAM_DRAW);
        for (int i = 0; i < 3; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, STRIDE, 12);
        GL20.glVertexAttribPointer(2, 1, GL11.GL_FLOAT, false, STRIDE, 24);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, f.limit() / 7);
        for (int i = 0; i < 3; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
