package com.riftfall.client.render;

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
 * A body made of named parts, read from models/entity. tools/riftart/mobs.py writes these files next to their textures.
 * Units are sixteenths of a block, y is down with the floor at 24, and the front faces -z.
 */
final class MobMesh {
    private static final float DEG = 180 / (float) Math.PI;

    /** One rigid piece. Offsets and turns are set afresh each frame on top of how it was built. */
    static final class Part {
        final String name;
        private final List<Part> kids = new ArrayList<Part>();
        private final float ax, ay, az, bx, by, bz;
        private float[] faces, lit;
        private int list = -1, glow = -1;
        /** Whether this or anything below it glows. */
        private boolean glows;
        float x, y, z, rx, ry, rz, sx, sy, sz;
        boolean show;

        private Part(String name, float ax, float ay, float az, float bx, float by, float bz, float[] faces, float[] lit) {
            this.name = name;
            this.ax = ax;
            this.ay = ay;
            this.az = az;
            this.bx = bx;
            this.by = by;
            this.bz = bz;
            this.faces = faces;
            this.lit = lit;
            glows = lit.length > 0;
            reset();
        }

        private void reset() {
            x = y = z = rx = ry = rz = 0;
            sx = sy = sz = 1;
            show = true;
        }

        Part turn(float x, float y, float z) {
            rx += x;
            ry += y;
            rz += z;
            return this;
        }

        Part move(float x, float y, float z) {
            this.x += x;
            this.y += y;
            this.z += z;
            return this;
        }

        Part size(float x, float y, float z) {
            sx *= x;
            sy *= y;
            sz *= z;
            return this;
        }

        Part size(float s) {
            return size(s, s, s);
        }

        /** Turned exactly this far about x, whatever it was built with. */
        Part aim(float x) {
            rx = x - bx;
            return this;
        }

        float builtX() {
            return bx;
        }

        float builtY() {
            return by;
        }

        float atX() {
            return ax;
        }

        float atY() {
            return ay;
        }

        float atZ() {
            return az;
        }

        /** Moves the drawing to where this piece is, without its scale. */
        void place() {
            GlStateManager.translate(ax + x, ay + y, az + z);
            if (bz + rz != 0) GlStateManager.rotate((bz + rz) * DEG, 0, 0, 1);
            if (by + ry != 0) GlStateManager.rotate((by + ry) * DEG, 0, 1, 0);
            if (bx + rx != 0) GlStateManager.rotate((bx + rx) * DEG, 1, 0, 0);
        }

        private void draw(boolean glowing) {
            if (!show || glowing && !glows) return;
            GlStateManager.pushMatrix();
            place();
            if (sx != 1 || sy != 1 || sz != 1) GlStateManager.scale(sx, sy, sz);
            if (list < 0) compile();
            int l = glowing ? glow : list;
            if (l > 0) GlStateManager.callList(l);
            for (int i = 0; i < kids.size(); i++) kids.get(i).draw(glowing);
            GlStateManager.popMatrix();
        }

        private void compile() {
            list = list(faces);
            glow = list(lit);
            faces = lit = null;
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

    /** A place for an elite's mark. */
    static final class Anchor {
        final String kind;
        private final List<Part> path = new ArrayList<Part>();
        private final float x, y, z;
        final float size;

        private Anchor(String kind, float x, float y, float z, float size) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
        }

        boolean visible() {
            for (int i = 0; i < path.size(); i++) if (!path.get(i).show) return false;
            return true;
        }

        void place() {
            for (int i = 0; i < path.size(); i++) {
                Part p = path.get(i);
                p.place();
                GlStateManager.scale(p.sx, p.sy, p.sz);
            }
            GlStateManager.translate(x, y, z);
        }
    }

    final String name;
    final ResourceLocation texture, glow;
    private final Map<String, Part> parts = new HashMap<String, Part>();
    private final List<Part> all = new ArrayList<Part>();
    final List<Part> roots = new ArrayList<Part>();
    final List<Anchor> anchors = new ArrayList<Anchor>();
    boolean glows;
    float wide = 256, high = 256;

    MobMesh(String name) {
        this.name = name;
        texture = new ResourceLocation(Riftfall.ID, "textures/entity/" + name + ".png");
        glow = new ResourceLocation(Riftfall.ID, "textures/entity/" + name + "_glow.png");
        // An enemy nobody can see is bad; a game that will not start is worse.
        try {
            read();
        } catch (Exception e) {
            Riftfall.LOG.error("Could not read the model of " + name, e);
        }
    }

    private void read() throws Exception {
        InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(Riftfall.ID, "models/entity/" + name + ".json")).getInputStream();
        JsonObject o;
        try {
            o = new JsonParser().parse(new InputStreamReader(in, "UTF-8")).getAsJsonObject();
        } finally {
            in.close();
        }
        wide = o.get("w").getAsFloat();
        high = o.get("h").getAsFloat();
        glows = o.get("glow").getAsBoolean();
        List<Part> parents = new ArrayList<Part>();
        for (JsonElement e : o.getAsJsonArray("parts")) {
            JsonObject p = e.getAsJsonObject();
            float[] a = floats(p.getAsJsonArray("a")), r = floats(p.getAsJsonArray("r"));
            Part part = new Part(p.get("n").getAsString(), a[0], a[1], a[2], r[0], r[1], r[2], faces(p.getAsJsonArray("q")), faces(p.getAsJsonArray("g")));
            int up = p.get("p").getAsInt();
            Part parent = up < 0 ? null : all.get(up);
            if (parent == null) roots.add(part);
            else parent.kids.add(part);
            parents.add(parent);
            all.add(part);
            parts.put(part.name, part);
        }
        // Children are always written after their parents.
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).glows && parents.get(i) != null) parents.get(i).glows = true;
        for (JsonElement e : o.getAsJsonArray("anchors")) {
            JsonObject p = e.getAsJsonObject();
            float[] a = floats(p.getAsJsonArray("a"));
            Anchor n = new Anchor(p.get("k").getAsString(), a[0], a[1], a[2], p.get("s").getAsFloat());
            for (Part at = all.get(p.get("p").getAsInt()); at != null; at = parents.get(all.indexOf(at))) n.path.add(0, at);
            anchors.add(n);
        }
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    /** Texture places are written in texels. */
    private float[] faces(JsonArray a) {
        float[] f = floats(a);
        for (int i = 0; i + 22 < f.length; i += 23)
            for (int k = 0; k < 4; k++) {
                f[i + 6 + k * 5] /= wide;
                f[i + 7 + k * 5] /= high;
            }
        return f;
    }

    /** Never null: a part that is not in the file is one that does not show. */
    Part part(String name) {
        Part p = parts.get(name);
        if (p == null) {
            Riftfall.LOG.warn("The model of " + this.name + " has no part called " + name);
            parts.put(name, p = new Part(name, 0, 0, 0, 0, 0, 0, new float[0], new float[0]));
        }
        return p;
    }

    boolean has(String name) {
        return parts.containsKey(name);
    }

    void reset() {
        for (int i = 0; i < all.size(); i++) all.get(i).reset();
    }

    void draw(boolean glowing) {
        for (int i = 0; i < roots.size(); i++) roots.get(i).draw(glowing);
    }

    /** One piece from the middle of a body, drawn at the origin and not where it hangs. */
    void piece(String name, boolean glowing) {
        Part p = parts.get(name);
        if (p == null) return;
        p.move(-p.ax, -p.ay, -p.az);
        p.draw(glowing);
        p.move(p.ax, p.ay, p.az);
    }

    void draw(String part, boolean glowing) {
        Part p = parts.get(part);
        if (p != null) p.draw(glowing);
    }
}
