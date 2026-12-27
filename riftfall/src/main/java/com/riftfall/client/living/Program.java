package com.riftfall.client.living;

import com.riftfall.Riftfall;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.io.IOUtils;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** A pair of shaders and the names inside them. */
final class Program {
    private static final FloatBuffer SIXTEEN = BufferUtils.createFloatBuffer(16);
    final int id;
    private final Map<String, Integer> places = new HashMap<String, Integer>();

    Program(String name, String... attributes) throws IOException {
        this(name, name, true, attributes);
    }

    /** @param world whether it draws things that stand in the room, and not only over the finished picture */
    Program(String points, String colours, boolean world, String... attributes) throws IOException {
        String name = colours;
        id = GL20.glCreateProgram();
        int v = part(GL20.GL_VERTEX_SHADER, "#version 120\n" + (world ? read("breath.glsl") : "") + read(points + ".vsh"), name), f = part(GL20.GL_FRAGMENT_SHADER, "#version 120\n" + (world ? read("common.glsl") : "") + read(name + ".fsh"), name);
        GL20.glAttachShader(id, v);
        GL20.glAttachShader(id, f);
        for (int i = 0; i < attributes.length; i++) GL20.glBindAttribLocation(id, i, attributes[i]);
        GL20.glLinkProgram(id);
        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) throw new IOException(name + " does not link: " + GL20.glGetProgramInfoLog(id, 4000));
        GL20.glDeleteShader(v);
        GL20.glDeleteShader(f);
    }

    private static String read(String file) throws IOException {
        InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(Riftfall.ID, "shaders/" + file)).getInputStream();
        try {
            return IOUtils.toString(in, "UTF-8");
        } finally {
            in.close();
        }
    }

    private static int part(int type, String source, String name) throws IOException {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, source);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) throw new IOException(name + " does not compile: " + GL20.glGetShaderInfoLog(s, 4000));
        return s;
    }

    void use() {
        GL20.glUseProgram(id);
    }

    private int at(String n) {
        Integer i = places.get(n);
        if (i == null) places.put(n, i = GL20.glGetUniformLocation(id, n));
        return i;
    }

    void set(String n, int unit) {
        GL20.glUniform1i(at(n), unit);
    }

    void set(String n, float v) {
        GL20.glUniform1f(at(n), v);
    }

    void set2(String n, double x, double y) {
        GL20.glUniform2f(at(n), (float) x, (float) y);
    }

    void set(String n, double x, double y, double z) {
        GL20.glUniform3f(at(n), (float) x, (float) y, (float) z);
    }

    void set(String n, float[] v) {
        GL20.glUniform3f(at(n), v[0], v[1], v[2]);
    }

    void set(String n, double x, double y, double z, double w) {
        GL20.glUniform4f(at(n), (float) x, (float) y, (float) z, (float) w);
    }

    /** Column by column. */
    void matrix(String n, float[] m) {
        SIXTEEN.clear();
        SIXTEEN.put(m).flip();
        GL20.glUniformMatrix4(at(n), false, SIXTEEN);
    }
}
