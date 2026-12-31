package com.hoard.engine.gl;

import com.hoard.engine.land.Vox;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.EXTTextureArray;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

/** Every 16 x 16 tile of the land, one on top of another in a single texture. A taller picture is an animation, a tile a step. */
public final class Tiles {
    public static final int KIND = EXTTextureArray.GL_TEXTURE_2D_ARRAY_EXT;
    private final Map<String, Integer> layers = new LinkedHashMap<String, Integer>();
    private final List<int[]> pixels = new ArrayList<int[]>();
    public final int texture;

    public Tiles() {
        for (Vox v : Vox.values()) for (String s : new String[]{v.top, v.side, v.bottom, v.springTop, v.springSide, v.springBottom}) if (s != null) load(s);
        texture = GL11.glGenTextures();
        GL11.glBindTexture(KIND, texture);
        for (int level = 0, size = 16; size > 0; level++, size /= 2) {
            ByteBuffer b = BufferUtils.createByteBuffer(size * size * 4 * pixels.size());
            for (int i = 0; i < pixels.size(); i++) {
                int[] p = pixels.get(i);
                for (int c : p) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
                if (size > 1) pixels.set(i, half(p, size));
            }
            b.flip();
            GL12.glTexImage3D(KIND, level, GL11.GL_RGBA8, size, size, pixels.size(), 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        }
        GL11.glTexParameteri(KIND, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST_MIPMAP_LINEAR);
        GL11.glTexParameteri(KIND, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(KIND, GL12.GL_TEXTURE_MAX_LEVEL, 4);
        GL11.glBindTexture(KIND, 0);
    }

    public int layer(String name) {
        Integer i = layers.get(name);
        return i == null ? 0 : i;
    }

    private void load(String name) {
        if (layers.containsKey(name)) return;
        layers.put(name, pixels.size());
        try (InputStream in = Tiles.class.getResourceAsStream("/assets/hoard/tiles/" + name + ".png")) {
            BufferedImage i = in == null ? null : ImageIO.read(in);
            if (i == null) System.err.println("[hoard] no tile " + name);
            for (int k = 0; k < (i == null ? 1 : i.getHeight() / 16); k++) {
                int[] p = new int[256];
                if (i == null) java.util.Arrays.fill(p, 0xFFFF00FF);
                else i.getRGB(0, k * 16, 16, 16, p, 0, 16);
                pixels.add(p);
            }
        } catch (IOException e) {
            throw new IllegalStateException(name, e);
        }
    }

    /** Half the size. Colours are averaged by how solid they are, and a cut-out tile keeps as much of itself as it had. */
    private static int[] half(int[] p, int size) {
        int n = size / 2;
        int[] out = new int[n * n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                float r = 0, g = 0, b = 0, a = 0;
                for (int k = 0; k < 4; k++) {
                    int c = p[x * 2 + (k & 1) + (y * 2 + (k >> 1)) * size], al = c >>> 24;
                    a += al;
                    r += (c >> 16 & 255) * (c >> 16 & 255) * al;
                    g += (c >> 8 & 255) * (c >> 8 & 255) * al;
                    b += (c & 255) * (c & 255) * al;
                }
                if (a > 0) {
                    r = (float) Math.sqrt(r / a);
                    g = (float) Math.sqrt(g / a);
                    b = (float) Math.sqrt(b / a);
                }
                out[x + y * n] = (int) (a / 4) << 24 | (int) r << 16 | (int) g << 8 | (int) b;
            }
        return out;
    }
}
