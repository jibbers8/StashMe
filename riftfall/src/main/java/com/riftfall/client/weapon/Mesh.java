package com.riftfall.client.weapon;

import com.riftfall.Riftfall;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/**
 * A weapon made of named parts that can each be moved, read from models/weapon. tools/riftart/weapons.py writes these files. Units are sixteenths of a
 * block, y is down with the hand at 24, and the edge faces -z.
 */
final class Mesh {
    private static final float DEG = 180 / (float) Math.PI;
    private static final Map<String, Mesh> ALL = new HashMap<String, Mesh>();

    static final class Part {
        final String name;
        /** The digits a name ends in, or 0. */
        final int number;
        private final List<Part> kids = new ArrayList<Part>();
        private final float[] at, turn;
        private float[] faces, lit;
        private int list = -1, glow = -1;
        private boolean glows;
        float x, y, z, rx, ry, rz, sx, sy, sz;
        /** How much of its own light it gives, 0 to 1. */
        float light;

        private Part(String name, float[] at, float[] turn, float[] faces, float[] lit) {
            this.name = name;
            this.at = at;
            this.turn = turn;
            this.faces = faces;
            this.lit = lit;
            int i = name.length();
            while (i > 0 && Character.isDigit(name.charAt(i - 1))) i--;
            number = i == name.length() ? 0 : Integer.parseInt(name.substring(i));
            glows = lit.length > 0;
            reset();
        }

        private void reset() {
            x = y = z = rx = ry = rz = 0;
            sx = sy = sz = light = 1;
        }

        void size(float s) {
            sx = sy = sz = s;
        }

        private void draw(boolean glowing) {
            if (glowing && !glows || sx == 0) return;
            GlStateManager.pushMatrix();
            GlStateManager.translate(at[0] + x, at[1] + y, at[2] + z);
            if (turn[2] + rz != 0) GlStateManager.rotate(turn[2] + rz * DEG, 0, 0, 1);
            if (turn[1] + ry != 0) GlStateManager.rotate(turn[1] + ry * DEG, 0, 1, 0);
            if (turn[0] + rx != 0) GlStateManager.rotate(turn[0] + rx * DEG, 1, 0, 0);
            if (sx != 1 || sy != 1 || sz != 1) GlStateManager.scale(sx, sy, sz);
            if (list < 0) {
                list = list(faces);
                glow = list(lit);
                faces = lit = null;
            }
            if (!glowing && list > 0) GlStateManager.callList(list);
            if (glowing && glow > 0 && light > .02f) {
                GlStateManager.color(light, light, light, 1);
                GlStateManager.callList(glow);
            }
            for (int i = 0; i < kids.size(); i++) kids.get(i).draw(glowing);
            GlStateManager.popMatrix();
        }

        private static int list(float[] f) {
            if (f.length == 0) return 0;
            int l = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(l, GL11.GL_COMPILE);
            Tessellator t = Tessellator.getInstance();
            WorldRenderer w = t.getWorldRenderer();
            w.begin(GL11.GL_QUADS, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);
            for (int i = 0; i + 22 < f.length; i += 23)
                for (int k = 0; k < 4; k++) {
                    int j = i + 3 + k * 5;
                    w.pos(f[j], f[j + 1], f[j + 2]).tex(f[j + 3], f[j + 4]).normal(f[i], f[i + 1], f[i + 2]).endVertex();
                }
            t.draw();
            GL11.glEndList();
            return l;
        }
    }

    private final ResourceLocation texture, glow;
    private final List<Part> roots = new ArrayList<Part>();
    final List<Part> parts = new ArrayList<Part>();

    private Mesh(String name) {
        texture = new ResourceLocation(Riftfall.ID, "textures/entity/weapon/" + name + ".png");
        glow = new ResourceLocation(Riftfall.ID, "textures/entity/weapon/" + name + "_glow.png");
        // An empty hand is bad; a game that will not go on is worse.
        try {
            read(new ResourceLocation(Riftfall.ID, "models/weapon/" + name + ".json"));
        } catch (Exception e) {
            Riftfall.LOG.error("Could not read the weapon model " + name, e);
        }
    }

    static Mesh of(String name) {
        Mesh m = ALL.get(name);
        if (m == null) ALL.put(name, m = new Mesh(name));
        return m;
    }

    /** Called when resources are reloaded. */
    static void forget() {
        for (Mesh m : ALL.values())
            for (Part p : m.parts) {
                if (p.list > 0) GLAllocation.deleteDisplayLists(p.list);
                if (p.glow > 0) GLAllocation.deleteDisplayLists(p.glow);
            }
        ALL.clear();
    }

    private void read(ResourceLocation at) throws Exception {
        InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(at).getInputStream();
        JsonObject o;
        try {
            o = new JsonParser().parse(new InputStreamReader(in, "UTF-8")).getAsJsonObject();
        } finally {
            in.close();
        }
        float w = o.get("w").getAsFloat(), h = o.get("h").getAsFloat();
        List<Part> parents = new ArrayList<Part>();
        for (JsonElement e : o.getAsJsonArray("parts")) {
            JsonObject p = e.getAsJsonObject();
            Part part = new Part(p.get("n").getAsString(), floats(p.getAsJsonArray("a")), floats(p.getAsJsonArray("r")), faces(p.getAsJsonArray("q"), w, h), faces(p.getAsJsonArray("g"), w, h));
            int up = p.get("p").getAsInt();
            Part parent = up < 0 ? null : parts.get(up);
            (parent == null ? roots : parent.kids).add(part);
            parents.add(parent);
            parts.add(part);
        }
        // Children are always written after their parents.
        for (int i = parts.size() - 1; i >= 0; i--) if (parts.get(i).glows && parents.get(i) != null) parents.get(i).glows = true;
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    /** Texture places are written in texels. */
    private static float[] faces(JsonArray a, float w, float h) {
        float[] f = floats(a);
        for (int i = 0; i + 22 < f.length; i += 23)
            for (int k = 0; k < 4; k++) {
                f[i + 6 + k * 5] /= w;
                f[i + 7 + k * 5] /= h;
            }
        return f;
    }

    /** While only the outline of things is wanted, and none of what they give off. */
    static boolean shape;

    void reset() {
        for (int i = 0; i < parts.size(); i++) parts.get(i).reset();
    }

    /** With the grip, so many units up the haft, at the origin and the haft along +y. The caller has set up light. */
    void draw(float grip, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.scale(-scale / 16, -scale / 16, scale / 16);
        GlStateManager.translate(0, grip - 24, 0);
        // Parts are stretched one way at a time, which rescaling alone does not allow for.
        boolean evened = GL11.glIsEnabled(GL11.GL_NORMALIZE);
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, .5f);
        GlStateManager.disableCull();
        GlStateManager.color(1, 1, 1, 1);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        for (int i = 0; i < roots.size(); i++) roots.get(i).draw(false);
        if (!shape) {
            com.riftfall.client.Draw.fullLight();
            GlStateManager.disableLighting();
            Minecraft.getMinecraft().getTextureManager().bindTexture(glow);
            for (int i = 0; i < roots.size(); i++) roots.get(i).draw(true);
            GlStateManager.enableLighting();
            com.riftfall.client.Draw.restoreLight();
        }
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.alphaFunc(GL11.GL_GREATER, .1f);
        GlStateManager.enableCull();
        if (!evened) GL11.glDisable(GL11.GL_NORMALIZE);
        GlStateManager.popMatrix();
    }
}
