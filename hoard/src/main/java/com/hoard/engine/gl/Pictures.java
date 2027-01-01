package com.hoard.engine.gl;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/** Every little picture in assets/hoard/motes that has been asked for so far, side by side in one texture, so that all effects are one draw. */
final class Pictures {
    static final int SIZE = 1024;
    private final Map<String, float[]> places = new HashMap<String, float[]>();
    private final float[] plain;
    private int texture, x, y, row;

    void close() {
        if (texture != 0) GL11.glDeleteTextures(texture);
        texture = 0;
    }

    Pictures() {
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, BufferUtils.createByteBuffer(SIZE * SIZE * 4));
        int[] white = new int[16];
        java.util.Arrays.fill(white, -1);
        plain = add(white, 4, 4);
    }

    void bind() {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    /** Left, top, right, bottom of it in the texture. Null is plain white. */
    float[] get(String name) {
        if (name == null) return plain;
        float[] p = places.get(name);
        if (p != null) return p;
        try (InputStream in = Pictures.class.getResourceAsStream("/assets/hoard/motes/" + name + ".png")) {
            BufferedImage i = in == null ? null : ImageIO.read(in);
            if (i == null) System.err.println("[hoard] no mote " + name);
            p = i == null ? plain : add(i.getRGB(0, 0, i.getWidth(), i.getHeight(), null, 0, i.getWidth()), i.getWidth(), i.getHeight());
        } catch (IOException e) {
            System.err.println("[hoard] mote " + name + ": " + e);
            p = plain;
        }
        places.put(name, p);
        return p;
    }

    private float[] add(int[] p, int w, int h) {
        if (x + w + 2 > SIZE) {
            x = 0;
            y += row + 2;
            row = 0;
        }
        if (w + 2 > SIZE || y + h + 2 > SIZE) {
            System.err.println("[hoard] no room for another mote");
            return plain;
        }
        // Clear pixels take the colour of a neighbour, or a dark edge shows when the picture is drawn small.
        int[] q = p.clone();
        for (int k = 0; k < q.length; k++) {
            if (p[k] >>> 24 != 0) continue;
            for (int d = 0; d < 4; d++) {
                int i = k % w + (d == 0 ? 1 : d == 1 ? -1 : 0), j = k / w + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (i >= 0 && j >= 0 && i < w && j < h && p[i + j * w] >>> 24 != 0) q[k] = p[i + j * w] & 0xFFFFFF;
            }
        }
        ByteBuffer b = BufferUtils.createByteBuffer(w * h * 4);
        for (int c : q) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
        b.flip();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x + 1, y + 1, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        float[] r = {(x + 1) / (float) SIZE, (y + 1) / (float) SIZE, (x + 1 + w) / (float) SIZE, (y + 1 + h) / (float) SIZE};
        x += w + 2;
        row = Math.max(row, h);
        return r;
    }
}
