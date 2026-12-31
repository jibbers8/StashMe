package com.hoard.engine.gl;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/** A pair of GLSL 1.20 programs from assets/hoard/shaders: name.vert (or screen.vert if there is none) and name.frag. "#include file" on a line of its own works. */
public final class Shader {
    private final int id;
    private final Map<String, Integer> places = new HashMap<String, Integer>();
    private static final FloatBuffer SIXTEEN = BufferUtils.createFloatBuffer(16);

    /** @param defines words set for both, such as "RICH SHADOW", which they can test with #ifdef */
    public Shader(String name, String defines, String... attributes) {
        StringBuilder d = new StringBuilder();
        for (String w : defines.split(" ")) if (!w.isEmpty()) d.append("#define ").append(w).append('\n');
        defines = d.toString();
        id = GL20.glCreateProgram();
        GL20.glAttachShader(id, part(GL20.GL_VERTEX_SHADER, exists(name + ".vert") ? name + ".vert" : "screen.vert", defines));
        GL20.glAttachShader(id, part(GL20.GL_FRAGMENT_SHADER, name + ".frag", defines));
        for (int i = 0; i < attributes.length; i++) GL20.glBindAttribLocation(id, i, attributes[i]);
        GL20.glLinkProgram(id);
        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(name + ": " + GL20.glGetProgramInfoLog(id, 4000));
    }

    private static int part(int kind, String file, String defines) {
        int s = GL20.glCreateShader(kind);
        GL20.glShaderSource(s, "#version 120\n#extension GL_EXT_texture_array : enable\n" + defines + read(file));
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(file + ": " + GL20.glGetShaderInfoLog(s, 4000));
        return s;
    }

    /** Those that work on the whole picture have no .vert of their own. */
    private static boolean exists(String file) {
        return Shader.class.getResource("/assets/hoard/shaders/" + file) != null;
    }

    private static String read(String file) {
        try (InputStream in = Shader.class.getResourceAsStream("/assets/hoard/shaders/" + file)) {
            if (in == null) throw new IllegalStateException("no shader " + file);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder b = new StringBuilder();
            for (String l; (l = r.readLine()) != null; ) b.append(l.startsWith("#include ") ? read(l.substring(9).trim()) : l).append('\n');
            return b.toString();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public Shader use() {
        GL20.glUseProgram(id);
        return this;
    }

    void close() {
        GL20.glDeleteProgram(id);
    }

    public static void none() {
        GL20.glUseProgram(0);
    }

    public int place(String name) {
        Integer p = places.get(name);
        if (p == null) places.put(name, p = GL20.glGetUniformLocation(id, name));
        return p;
    }

    public Shader set(String name, float a) {
        GL20.glUniform1f(place(name), a);
        return this;
    }

    public Shader set(String name, float a, float b) {
        GL20.glUniform2f(place(name), a, b);
        return this;
    }

    public Shader set(String name, float a, float b, float c) {
        GL20.glUniform3f(place(name), a, b, c);
        return this;
    }

    public Shader set(String name, float a, float b, float c, float d) {
        GL20.glUniform4f(place(name), a, b, c, d);
        return this;
    }

    public Shader set(String name, float[] three) {
        return set(name, three[0], three[1], three[2]);
    }

    public Shader sampler(String name, int unit) {
        GL20.glUniform1i(place(name), unit);
        return this;
    }

    public Shader matrix(String name, float[] m) {
        SIXTEEN.clear();
        SIXTEEN.put(m).flip();
        GL20.glUniformMatrix4(place(name), false, SIXTEEN);
        return this;
    }

    public Shader threes(String name, FloatBuffer threes) {
        GL20.glUniform3(place(name), threes);
        return this;
    }

    public Shader vectors(String name, FloatBuffer fours) {
        GL20.glUniform4(place(name), fours);
        return this;
    }

    public static void check(String when) {
        int e = GL11.glGetError();
        if (e != 0) System.err.println("[hoard] GL error 0x" + Integer.toHexString(e) + " " + when);
    }
}
