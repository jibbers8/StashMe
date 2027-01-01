package com.hoard.engine.gl;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/** Draws models. Each is sent to the card once; after that only where its bones are. */
public final class Bodies {
    static final String[] ATTRIBUTES = {"aAt", "aPicture", "aFacing", "aBone"};
    private static final int STRIDE = 9 * 4;

    private static final class Sent {
        int buffer, corners, texture;
        java.util.List<Parts.Part> parts;
        /** How far from its own middle each bone has anything, in pixels. */
        float[] far;
        float wide;
    }

    private final Map<Model, Sent> sent = new HashMap<Model, Sent>();
    /** Three rows of four for each bone. */
    private final FloatBuffer bones = BufferUtils.createFloatBuffer(Parts.MOST * 12);

    void close() {
        for (Sent s : sent.values()) {
            GL15.glDeleteBuffers(s.buffer);
            GL11.glDeleteTextures(s.texture);
        }
        sent.clear();
    }

    private Sent send(Model m) {
        Sent s = sent.get(m);
        if (s != null) return s;
        m.done();
        s = new Sent();
        Parts p = new Parts(m.corners);
        s.parts = p.all;
        FloatBuffer f = BufferUtils.createFloatBuffer(p.corners.length);
        f.put(p.corners).flip();
        s.corners = m.corners.length / 9;
        s.far = new float[m.bones.size()];
        for (int i = 0; i < m.corners.length; i += 9) {
            int b = (int) (m.corners[i + 8] + .5f);
            s.far[b] = Math.max(s.far[b], (float) Math.sqrt(m.corners[i] * m.corners[i] + m.corners[i + 1] * m.corners[i + 1] + m.corners[i + 2] * m.corners[i + 2]));
        }
        s.buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, s.buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, f, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        ByteBuffer b = BufferUtils.createByteBuffer(m.picture.length * 4);
        for (int c : m.picture) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
        b.flip();
        s.texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, s.texture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, m.pictureWidth, m.pictureHeight, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        if (m.fine > 1) {
            // Something painted twice as fine has a coarser picture for far away, or it would crawl.
            b.clear();
            for (int c : m.half()) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
            b.flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 1, GL11.GL_RGBA8, m.pictureWidth / 2, m.pictureHeight / 2, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 1);
        }
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, m.fine > 1 ? GL11.GL_NEAREST_MIPMAP_NEAREST : GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        sent.put(m, s);
        return s;
    }

    /** Where the whole of it stands, seen from the eye. In pixels before, blocks after. */
    public static float[] place(Stage.Actor a, double ex, double ey, double ez, float[] m) {
        M4.identity(m);
        M4.move(m, (float) (a.x - ex), (float) (a.y - ey), (float) (a.z - ez));
        // Models face north, and a yaw of 0 is south.
        M4.turn(m, 1, (float) Math.toRadians(180 - a.yaw));
        M4.turn(m, 0, (float) Math.toRadians(-a.pitch));
        M4.turn(m, 2, (float) Math.toRadians(a.roll));
        float k = a.scale / a.pose.model.grain;
        return M4.scale(m, k, k, k);
    }

    /** How far from where it stands anything of it is just now, in blocks, with its bones as they are in this frame. */
    float reach(Stage.Actor a) {
        float[] far = send(a.pose.model).far;
        float most = 0;
        for (int i = 0; i < a.pose.at.length; i++) {
            float[] m = a.pose.at[i];
            float big = Math.max(m[0] * m[0] + m[1] * m[1] + m[2] * m[2], Math.max(m[4] * m[4] + m[5] * m[5] + m[6] * m[6], m[8] * m[8] + m[9] * m[9] + m[10] * m[10]));
            most = Math.max(most, (float) (Math.sqrt(m[12] * m[12] + m[13] * m[13] + m[14] * m[14]) + Math.sqrt(big) * far[i]));
        }
        return most * a.scale / a.pose.model.grain * 1.1f + 1;
    }

    private final float[] whole = new float[16], one = new float[16], own = new float[16];

    /** The shader is in use and knows about light. uBones is a vec4 array, three to a bone: see {@link Parts}. */
    public void draw(Shader s, Stage.Actor a, double ex, double ey, double ez) {
        place(a, ex, ey, ez, whole);
        s.set("uStruck", (float) (a.struckX - ex), (float) (a.struckY - ey), (float) (a.struckZ - ez), a.struckWide);
        s.set("uPlain", 0);
        put(s, a);
    }

    /** The same for what is in our hands: placed in the space of the eye, which is turned like this. */
    public void hold(Shader s, Stage.Actor a, float[] eye) {
        place(a, 0, 0, 0, own);
        M4.times(eye, own, whole);
        s.set("uPlain", .55f).set("uStruck", 0, 0, 0, 0);
        put(s, a);
    }

    /** How many blocks wide it is, as it stood when we first asked. Wings and what is held do not count: the outer tenth on either side is left out. */
    float wide(com.hoard.engine.model.Pose p) {
        Sent t = send(p.model);
        if (t.wide > 0 || t.corners == 0) return t.wide;
        float[] c = p.model.corners, x = new float[t.corners];
        for (int i = 0; i < x.length; i++) {
            float[] b = p.at[(int) (c[i * 9 + 8] + .5f)];
            x[i] = b[0] * c[i * 9] + b[4] * c[i * 9 + 1] + b[8] * c[i * 9 + 2] + b[12];
        }
        java.util.Arrays.sort(x);
        return t.wide = (x[x.length * 9 / 10] - x[x.length / 10]) / p.model.grain;
    }

    private void put(Shader s, Stage.Actor a) {
        Sent t = send(a.pose.model);
        s.set("uFlash", a.flashRed, a.flashGreen, a.flashBlue, a.flash).set("uRim", a.rim).set("uGone", a.gone).set("uCloseBy", a.near).set("uShine", a.pose.shine).set("uSeam", a.pose.seam);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, t.texture);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, t.buffer);
        for (int i = 0; i < 4; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, STRIDE, 12);
        GL20.glVertexAttribPointer(2, 3, GL11.GL_FLOAT, false, STRIDE, 20);
        GL20.glVertexAttribPointer(3, 1, GL11.GL_FLOAT, false, STRIDE, 32);
        for (Parts.Part p : t.parts) {
            bones.clear();
            for (int b : p.bones) {
                M4.times(whole, a.pose.at[b], one);
                for (int r = 0; r < 3; r++) bones.put(one[r]).put(one[4 + r]).put(one[8 + r]).put(one[12 + r]);
            }
            bones.flip();
            s.vectors("uBones", bones);
            GL11.glDrawArrays(GL11.GL_QUADS, p.first, p.many);
        }
        for (int i = 0; i < 4; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
