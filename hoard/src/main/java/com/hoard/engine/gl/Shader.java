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
    private static final java.util.Set<String> SAID = new java.util.HashSet<String>();
    private final Map<String, Integer> places = new HashMap<String, Integer>();
    private static final FloatBuffer SIXTEEN = BufferUtils.createFloatBuffer(16);
    /** To see what becomes of a card that will not take one of them: every shader with this word among its defines fails. */
    private static final String REFUSED = System.getProperty("hoard.refuse", "");

    /** @param defines words set for both, such as "RICH SHADOW", which they can test with #ifdef */
    public Shader(String name, String defines, String... attributes) {
        StringBuilder d = new StringBuilder();
        for (String w : defines.split(" ")) if (!w.isEmpty()) d.append("#define ").append(w).append('\n');
        defines = d.toString();
        id = GL20.glCreateProgram();
        int v = 0, f;
        try {
            v = part(GL20.GL_VERTEX_SHADER, exists(name + ".vert") ? name + ".vert" : "screen.vert", defines);
            f = part(GL20.GL_FRAGMENT_SHADER, name + ".frag", defines);
        } catch (IllegalStateException e) {
            if (v != 0) GL20.glDeleteShader(v);
            GL20.glDeleteProgram(id);
            throw e;
        }
        GL20.glAttachShader(id, v);
        GL20.glAttachShader(id, f);
        for (int i = 0; i < attributes.length; i++) GL20.glBindAttribLocation(id, i, attributes[i]);
        GL20.glLinkProgram(id);
        // They go when the program does.
        GL20.glDeleteShader(v);
        GL20.glDeleteShader(f);
        String says = GL20.glGetProgramInfoLog(id, 4000);
        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == 0) {
            GL20.glDeleteProgram(id);
            throw new IllegalStateException(name + ": " + says);
        }
        warned(name, says);
    }

    /** What a compiler only grumbles at, the next one may refuse. Some also write when all is well, and that nobody needs to read. */
    private static void warned(String what, String says) {
        if (says == null || !says.toLowerCase(java.util.Locale.ROOT).contains("warn")) return;
        String line = says.trim().split("\n")[0];
        if (SAID.add(what + line)) System.out.println("[hoard] " + what + ": " + line);
    }

    private static int part(int kind, String file, String defines) {
        int s = GL20.glCreateShader(kind);
        GL20.glShaderSource(s, "#version 120\n#extension GL_EXT_texture_array : enable\n" + defines + read(file));
        GL20.glCompileShader(s);
        String says = GL20.glGetShaderInfoLog(s, 4000);
        boolean refused = !REFUSED.isEmpty() && defines.contains(" " + REFUSED + "\n");
        if (refused || GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) {
            GL20.glDeleteShader(s);
            throw new IllegalStateException(file + ": " + (refused ? "told to refuse " + REFUSED : says));
        }
        warned(file, says);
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
        int p = place(name);
        if (p >= 0) GL20.glUniform1f(p, a);
        return this;
    }

    public Shader set(String name, float a, float b) {
        int p = place(name);
        if (p >= 0) GL20.glUniform2f(p, a, b);
        return this;
    }

    public Shader set(String name, float a, float b, float c) {
        int p = place(name);
        if (p >= 0) GL20.glUniform3f(p, a, b, c);
        return this;
    }

    public Shader set(String name, float a, float b, float c, float d) {
        int p = place(name);
        if (p >= 0) GL20.glUniform4f(p, a, b, c, d);
        return this;
    }

    public Shader set(String name, float[] three) {
        return set(name, three[0], three[1], three[2]);
    }

    public Shader sampler(String name, int unit) {
        int p = place(name);
        if (p >= 0) GL20.glUniform1i(p, unit);
        return this;
    }

    public Shader matrix(String name, float[] m) {
        int p = place(name);
        if (p < 0) return this;
        SIXTEEN.clear();
        SIXTEEN.put(m).flip();
        GL20.glUniformMatrix4(p, false, SIXTEEN);
        return this;
    }

    public Shader threes(String name, FloatBuffer threes) {
        int p = place(name);
        if (p >= 0) GL20.glUniform3(p, threes);
        return this;
    }

    public Shader vectors(String name, FloatBuffer fours) {
        int p = place(name);
        if (p >= 0) GL20.glUniform4(p, fours);
        return this;
    }

    /** Each is said once, or it would be a line for every picture. */
    public static void check(String when) {
        for (int e, n = 0; n < 8 && (e = GL11.glGetError()) != 0; n++) if (SAID.add(e + when)) System.err.println("[hoard] GL error 0x" + Integer.toHexString(e) + " " + when);
    }
}
