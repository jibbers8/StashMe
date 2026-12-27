package com.riftfall.client.living;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

/** Points and triangles on the graphics card. */
final class Buffer {
    /** Skin: position, normal, two sets of skins, light. Flora: position, normal, place on the sheet, tint, light, wall. */
    static final int SKIN = 28, FLORA = 36;
    private final int points, corners, stride;
    final int count;

    /** Must be called by the thread that draws. */
    Buffer(ByteBuffer data, int[] index, int indices, int stride) {
        this.stride = stride;
        count = indices;
        points = GL15.glGenBuffers();
        corners = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, points);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        IntBuffer b = BufferUtils.createIntBuffer(indices);
        b.put(index, 0, indices).flip();
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, corners);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, b, GL15.GL_STATIC_DRAW);
        rest();
    }

    void draw() {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, points);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, corners);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride, 0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_UNSIGNED_BYTE, true, stride, 12);
        if (stride == SKIN) GL20.glVertexAttribPointer(2, 4, GL11.GL_UNSIGNED_BYTE, true, stride, 16);
        else GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, stride, 16);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_UNSIGNED_BYTE, true, stride, stride == SKIN ? 20 : 24);
        GL20.glVertexAttribPointer(4, 4, GL11.GL_UNSIGNED_BYTE, true, stride, stride == SKIN ? 24 : 28);
        if (stride == SKIN) GL20.glDisableVertexAttribArray(5);
        else {
            GL20.glEnableVertexAttribArray(5);
            GL20.glVertexAttribPointer(5, 4, GL11.GL_UNSIGNED_BYTE, true, stride, 32);
        }
        GL11.glDrawElements(GL11.GL_TRIANGLES, count, GL11.GL_UNSIGNED_INT, 0);
    }

    static void begin() {
        for (int i = 0; i < 5; i++) GL20.glEnableVertexAttribArray(i);
    }

    static void end() {
        for (int i = 0; i < 6; i++) GL20.glDisableVertexAttribArray(i);
        rest();
    }

    private static void rest() {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    void free() {
        GL15.glDeleteBuffers(points);
        GL15.glDeleteBuffers(corners);
    }
}
