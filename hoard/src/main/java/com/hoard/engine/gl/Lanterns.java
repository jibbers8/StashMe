package com.hoard.engine.gl;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.Surface;
import com.hoard.engine.land.Terrain;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.FloatBuffer;
import java.util.Random;

/** What the ghosts of the country become when Dirge dies: thousands of lights that rise from wherever they stood, and stay up as stars. */
final class Lanterns {
    static final String[] ATTRIBUTES = {"aAt", "aStar", "aCorner"};
    private static final int MANY = 5000, STRIDE = 40;
    private final int buffer;

    Lanterns(Surface s) {
        Random r = new Random(77);
        FloatBuffer f = BufferUtils.createFloatBuffer(MANY * 4 * 10);
        for (int i = 0; i < MANY; i++) {
            int x, z;
            do {
                x = r.nextInt(Land.SIZE);
                z = r.nextInt(Land.SIZE);
            } while (s.kind(x, z) != Terrain.SALLOWS && r.nextFloat() < .6f);
            float y = Math.max(s.ground(x, z), s.water(x, z)) + 1.5f;
            // Where it will stand in the sky: spread evenly over the half above us, but none quite at the edge.
            double up = .04 + .96 * r.nextDouble(), a = r.nextDouble() * Math.PI * 2, flat = Math.sqrt(1 - up * up);
            // The ones over the drowned church let go first.
            float late = (float) Math.min(.45, Math.hypot(x - 520, z - 880) / 1700 + r.nextDouble() * .12), big = (float) Math.pow(r.nextDouble(), 3);
            for (int k = 0; k < 4; k++)
                f.put(x).put(y).put(z).put((float) (Math.cos(a) * flat)).put((float) up).put((float) (Math.sin(a) * flat)).put(k == 0 || k == 3 ? -1 : 1).put(k < 2 ? -1 : 1).put(late).put(big);
        }
        f.flip();
        buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, f, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    void close() {
        GL15.glDeleteBuffers(buffer);
    }

    void draw() {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        for (int i = 0; i < 3; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, STRIDE, 12);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, STRIDE, 24);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, MANY * 4);
        for (int i = 0; i < 3; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
