package com.hoard.engine.gl;

import com.hoard.engine.land.Noise;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

/**
 * Every 16 x 16 tile of the land, one on top of another in a single texture. A picture 16 wide and taller is an animation, a tile a
 * step. A wider one is a field: one big drawing over 2 x 2 or 4 x 4 blocks. name_1, name_2 beside name are others to choose from.
 */
public final class Tiles {
    public static final int KIND = EXTTextureArray.GL_TEXTURE_2D_ARRAY_EXT;
    /** The number of steps of an animation, less one, goes above the layer. */
    static final int STEPS = 1 << 12;

    static final class Tile {
        int first, across = 1, down = 1, steps = 1;
        Tile[] others = {};
    }

    private final Map<String, Tile> tiles = new HashMap<String, Tile>();
    private final List<int[]> pixels = new ArrayList<int[]>();
    /** How many names have nothing yet: each of them is kept a place. */
    private int left;
    private final int most = Math.min(STEPS, GL11.glGetInteger(EXTTextureArray.GL_MAX_ARRAY_TEXTURE_LAYERS_EXT));
    /** For each kind: its top, side and bottom, then the same in spring. */
    private final Tile[][] kinds = new Tile[Vox.values().length][6];
    /** What each looks like from far away. */
    private final int[][] average = new int[Vox.values().length][3];
    public final int texture;

    public Tiles() {
        java.util.Set<String> all = new java.util.HashSet<String>();
        for (Vox v : Vox.values()) for (String n : new String[]{v.top, v.side, v.bottom, v.springTop, v.springSide, v.springBottom}) if (n != null) all.add(n);
        left = all.size();
        // One of everything first, so that if the card cannot hold them all it is only variety that is lost.
        for (int round = 0; round < 2; round++)
            for (Vox v : Vox.values()) {
                String[] n = {v.top, v.side, v.bottom, v.springTop, v.springSide, v.springBottom};
                for (int i = 0; i < 6; i++) {
                    if (n[i] == null) continue;
                    if (round == 0) kinds[v.ordinal()][i] = load(n[i]);
                    else more(n[i]);
                }
            }
        for (Vox v : Vox.values()) for (int i = 0; i < 3; i++) if (kinds[v.ordinal()][i] != null) average[v.ordinal()][i] = average(pixels.get(kinds[v.ordinal()][i].first));
        texture = GL11.glGenTextures();
        GL11.glBindTexture(KIND, texture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        float[] solid = new float[pixels.size()];
        for (int i = 0; i < solid.length; i++) solid[i] = solid(pixels.get(i), 1);
        for (int level = 0, size = 16; size > 0; level++, size /= 2) {
            ByteBuffer b = BufferUtils.createByteBuffer(size * size * 4 * pixels.size());
            for (int i = 0; i < pixels.size(); i++) {
                int[] p = pixels.get(i);
                // A cut-out tile keeps as much of itself at every size, or trees would go bald in the distance.
                float k = 1;
                if (level > 0 && solid[i] < 1) {
                    float low = 0, high = 4;
                    for (int t = 0; t < 12; t++) {
                        k = (low + high) / 2;
                        if (solid(p, k) < solid[i]) low = k;
                        else high = k;
                    }
                }
                for (int c : p) b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) Math.min(255, (int) ((c >>> 24) * k)));
                if (size > 1) pixels.set(i, half(p, size));
            }
            b.flip();
            GL12.glTexImage3D(KIND, level, GL11.GL_RGBA8, size, size, pixels.size(), 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        }
        GL11.glTexParameteri(KIND, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST_MIPMAP_LINEAR);
        GL11.glTexParameteri(KIND, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(KIND, GL12.GL_TEXTURE_MAX_LEVEL, 4);
        GL11.glBindTexture(KIND, 0);
        pixels.clear();
    }

    void close() {
        GL11.glDeleteTextures(texture);
    }

    /** Which layer goes here on this side of this kind: face as in the {@link Mesher}, place in blocks. Animated ones carry their steps with them. */
    int layer(int kind, int face, boolean spring, int x, int y, int z) {
        int s = face == 0 ? 0 : face == 1 ? 2 : 1;
        Tile t = kinds[kind][spring ? s + 3 : s];
        if (t == null) return 0;
        if (t.others.length > 0) {
            int h = Noise.hash(x, y, z) >>> 4;
            if ((h & 1) != 0) t = t.others[(h >>> 1) % t.others.length];
        }
        if (t.across > 1 || t.down > 1) {
            int col = face == 2 ? -1 - x : face == 4 ? z : face == 5 ? -1 - z : x, row = face == 0 ? z : face == 1 ? -1 - z : -1 - y;
            return t.first + Math.floorMod(row, t.down) * t.across + Math.floorMod(col, t.across);
        }
        return t.first + (t.steps - 1) * STEPS;
    }

    int average(int kind, int side) {
        return average[kind][side];
    }

    private static int average(int[] p) {
        long r = 0, g = 0, b = 0, n = 0;
        for (int c : p) {
            if (c >>> 24 < 128) continue;
            r += c >> 16 & 255;
            g += c >> 8 & 255;
            b += c & 255;
            n++;
        }
        return n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private Tile load(String name) {
        Tile t = tiles.get(name);
        if (t != null) return t;
        BufferedImage i = read(name);
        if (i == null) System.err.println("[hoard] no tile " + name);
        left--;
        tiles.put(name, t = cut(i));
        return t;
    }

    private void more(String name) {
        Tile t = tiles.get(name);
        if (t.others.length > 0) return;
        List<Tile> l = new ArrayList<Tile>();
        BufferedImage i;
        for (int k = 1; pixels.size() < most - 16 && (i = read(name + "_" + k)) != null; k++) l.add(cut(i));
        t.others = l.toArray(new Tile[0]);
    }

    private static BufferedImage read(String name) {
        try (InputStream in = Tiles.class.getResourceAsStream("/assets/hoard/tiles/" + name + ".png")) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private Tile cut(BufferedImage i) {
        Tile t = new Tile();
        t.first = pixels.size();
        if (i == null || i.getWidth() < 16 || i.getHeight() < 16) {
            int[] p = new int[256];
            java.util.Arrays.fill(p, 0xFFFF00FF);
            pixels.add(p);
            return t;
        }
        t.across = i.getWidth() / 16;
        t.down = i.getHeight() / 16;
        if (pixels.size() + t.across * t.down + left > most) t.across = t.down = 1;
        for (int k = 0; k < t.across * t.down; k++) pixels.add(i.getRGB(k % t.across * 16, k / t.across * 16, 16, 16, null, 0, 16));
        if (t.across == 1) {
            t.steps = Math.min(16, t.down);
            t.down = 1;
        }
        return t;
    }

    /** How much of it would be drawn if it were this much more solid. */
    private static float solid(int[] p, float k) {
        int n = 0;
        for (int c : p) if ((c >>> 24) * k >= 127) n++;
        return n / (float) p.length;
    }

    /** Half the size. Colours are averaged by how solid they are, as light and not as numbers. */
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
