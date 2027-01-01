package com.hoard.engine.gl;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.Surface;
import com.hoard.engine.land.Terrain;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.ByteBuffer;

/** The country as a picture from above, for what happens in the air over it: how much mist gathers in each place, how high the ground is, where the sun falls, and where the water is marsh. */
final class Lowlands {
    /** Red mist, green height, blue sun, alpha from 0 in the cold north, where nothing burns, through a half to 1 in the marsh. A texel is two blocks. */
    final int texture;
    private static final int N = Land.SIZE / 2;

    Lowlands(Surface s) {
        float[] high = new float[N * N], mist = new float[N * N], marsh = new float[N * N];
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int i = z * N + x, k = s.kind(x * 2, z * 2), w = s.water(x * 2, z * 2);
                high[i] = Math.max(s.ground(x * 2, z * 2), w);
                marsh[i] = k == Terrain.SALLOWS ? 1 : k == Terrain.COLD && !Terrain.kept(x * 2, z * 2) ? 0 : .5f;
                mist[i] = (k == Terrain.SALLOWS ? 1 : k == Terrain.RUSTWOOD ? .5f : k == Terrain.WESTERING ? .42f : k == Terrain.VALE ? .34f : k == Terrain.DOWNS ? .34f : .16f) + (w > 0 ? .16f : 0);
            }
        float[] near = soft(high, 3), wide = soft(high, 26);
        mist = soft(mist, 14);
        marsh = soft(marsh, 6);
        ByteBuffer b = BufferUtils.createByteBuffer(N * N * 4);
        for (int i = 0; i < N * N; i++) {
            // It lies where the ground is lower than what is round it.
            float low = Math.max(0, Math.min(1, .45f + (wide[i] - near[i]) / 14));
            int x = i % N * 2, z = i / N * 2;
            float sun = (sun(s, x, z) + sun(s, x + 1, z) + sun(s, x, z + 1) + sun(s, x + 1, z + 1)) / 60f;
            b.put(to(mist[i] * (.25f + 1.1f * low))).put(to(near[i] / 255)).put(to(sun)).put(to(marsh[i]));
        }
        b.flip();
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, N, N, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    /** What is known of the sun is where it falls on the highest thing there is. Water with a roof over it has none of that. */
    private static int sun(Surface s, int x, int z) {
        int w = s.water(x, z);
        return w > 0 && s.ground(x, z) > w + 2 ? 0 : s.sun(x, z);
    }

    void close() {
        GL11.glDeleteTextures(texture);
    }

    private static byte to(float f) {
        return (byte) Math.round(Math.max(0, Math.min(1, f)) * 255);
    }

    /** Averaged over a square, twice, which is as good as round. */
    private static float[] soft(float[] a, int r) {
        for (int pass = 0; pass < 4; pass++) {
            float[] o = new float[N * N];
            int step = (pass & 1) == 0 ? 1 : N, line = (pass & 1) == 0 ? N : 1;
            for (int l = 0; l < N; l++) {
                float sum = 0;
                for (int i = -r; i <= r; i++) sum += a[l * line + Math.max(0, i) * step];
                for (int i = 0; i < N; i++) {
                    o[l * line + i * step] = sum / (2 * r + 1);
                    sum += a[l * line + Math.min(N - 1, i + r + 1) * step] - a[l * line + Math.max(0, i - r) * step];
                }
            }
            a = o;
        }
        return a;
    }
}
