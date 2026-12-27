package com.riftfall.client;

import com.riftfall.core.MetaUpgrade;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import java.util.Arrays;

import org.lwjgl.opengl.GL11;

/**
 * The plant that every upgrade goes into. It is drawn from what has been bought and nothing else: the trunk is as thick and as tall as all of
 * it together, each upgrade is a branch reaching for its own sign, each level a pair of leaves on that branch, and a finished one flowers.
 */
final class Seedling {
    static final int W = 132, H = 186;
    private static final int MID = W / 2, GROUND = 168, UPGRADES = MetaUpgrade.values().length, LEFT = (UPGRADES + 1) / 2, STEPS = 48;
    private static final int[] BARK = {0x17120E, 0x2A2119, 0x403225, 0x594634, 0x735C45, 0x8F765A, 0xAD9474}, COPPER = {0x3A2016, 0x5F3522, 0x8A4D2F, 0xB06C40, 0xD29058, 0xF2BD86},
            LEAF = {0x0F2017, 0x1C3A26, 0x2C5832, 0x43793A, 0x68A045, 0x9CC75A, 0xCFE88C}, PETAL = {0x7C2222, 0xAD342C, 0xD65540, 0xF08A68, 0xFFC9A8}, TILE = {0x1D2725, 0x33413D, 0x4C5C56, 0x6B7B72, 0x8D9A8C};
    private static final int INK = 0x0B0C0B, SAP = 0xFFFBB03A;

    private final int[] levels = new int[UPGRADES];
    /** The same, on its way there. */
    private final float[] grown = new float[UPGRADES];
    private final float[] targetY = new float[UPGRADES];
    /** Where every branch runs, as far as it could ever go. */
    private final float[][] bx = new float[UPGRADES][STEPS + 1], by = new float[UPGRADES][STEPS + 1];
    private final int[] px = new int[W * H];
    private DynamicTexture tex;
    private ResourceLocation at;
    private float crownX, crownY, time;
    private boolean stale = true;

    /** top is the middle of the first sign on either side, and row how far apart they are, from the top of the picture. */
    Seedling(int[] levels, float top, float row) {
        for (int i = 0; i < UPGRADES; i++) {
            grown[i] = this.levels[i] = levels[i];
            targetY[i] = top + (i < LEFT ? i : i - LEFT) * row;
        }
    }

    /** Which list an upgrade is in, and so which way its branch goes. */
    static boolean left(int i) {
        return i < LEFT;
    }

    static int row(int i) {
        return i < LEFT ? i : i - LEFT;
    }

    void grow(int[] to) {
        System.arraycopy(to, 0, levels, 0, UPGRADES);
    }

    void close() {
        if (at != null) Minecraft.getMinecraft().getTextureManager().deleteTexture(at);
        at = null;
        tex = null;
        stale = true;
    }

    // ---- drawing

    /** x and y are the top left corner; one pixel of the plant is one unit. hovered is an upgrade or -1, and the plant looks at (mx, my). */
    void draw(float x, float y, float dt, int hovered, float mx, float my) {
        time += dt;
        for (int i = 0; i < UPGRADES; i++) {
            if (grown[i] == levels[i]) continue;
            float d = levels[i] - grown[i];
            grown[i] = Math.abs(d) < .02f ? levels[i] : grown[i] + d * Math.min(1, dt * .16f);
            stale = true;
        }
        if (stale) bake();
        if (at == null) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(at);
        net.minecraft.client.renderer.GlStateManager.color(1, 1, 1, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        // In strips, each blown a little further than the one below it.
        for (int v = 0; v < H; v += 3) {
            int n = Math.min(3, H - v);
            float o = x + lean(v + 1);
            r.pos(o, y + v + n, 0).tex(0, (v + n) / (float) H).endVertex();
            r.pos(o + W, y + v + n, 0).tex(1, (v + n) / (float) H).endVertex();
            r.pos(o + W, y + v, 0).tex(1, v / (float) H).endVertex();
            r.pos(o, y + v, 0).tex(0, v / (float) H).endVertex();
        }
        t.draw();
        for (int i = 0; i < UPGRADES; i++) {
            boolean on = i == hovered;
            float far = reach(i);
            if (on)
                // Where the next leaves would go is dotted in.
                for (int k = 0; k <= STEPS; k++) if (k <= far * STEPS || k % 3 == 0) spot(x, y, bx[i][k], by[i][k], 1, k <= far * STEPS ? SAP : 0xB0FFCB6B);
            if (far <= 0) continue;
            float run = (time * (on ? .035f : .011f) + i * .37f) % 1;
            int k = Math.round(run * far * STEPS);
            spot(x, y, bx[i][k], by[i][k], on ? 3 : 2, 0xFFFFE08A);
        }
        float up = Draw.beat() * (GROUND - crownY);
        spot(x, y, trunkX(GROUND - up), GROUND - up, 2, 0xFFFFE08A);
        int all = Menu.ranks(levels), of = Menu.allRanks();
        if (all * 3 < of) return;
        // Once it is big enough to have opinions it has somewhere to keep them.
        float ex = x + crownX + lean(crownY), ey = y + crownY;
        Draw.eye(ex, ey, 16, Draw.blinks(7) ? 0 : hovered >= 0 || all * 2 >= of ? 1 : .6f, mx - ex, my - ey, false, 1);
    }

    private float lean(float v) {
        float h = Math.max(0, GROUND - v) / GROUND;
        return h * h * ((float) Math.sin(time * .045f + v * .012f) * 1.6f + (float) Math.sin(time * .021f) * .8f);
    }

    private void spot(float x, float y, float px, float py, float size, int argb) {
        Draw.rect(x + px + lean(py) - size / 2, y + py - size / 2, size, size, argb);
    }

    /** How far along its branch an upgrade has come. The first level is worth a proper shoot. */
    private float reach(int i) {
        if (grown[i] <= 0) return 0;
        float f = grown[i] / MetaUpgrade.values()[i].maxLevel;
        return Math.min(1, grown[i] < 1 ? f * (.24f + .76f * f) : .24f + .76f * f);
    }

    // ---- growing it

    private float total() {
        float n = 0;
        for (float g : grown) n += g;
        return n / Menu.allRanks();
    }

    private float trunkX(float y) {
        float h = GROUND - y;
        return MID + (float) Math.sin(h * .045f) * 3.2f * Math.min(1, h / 40);
    }

    private void bake() {
        stale = false;
        if (tex == null) {
            tex = new DynamicTexture(W, H);
            at = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("riftfall_seedling", tex);
        }
        Arrays.fill(px, 0);
        float all = total(), tall = 24 + 118 * (float) Math.pow(all, .62), base = 2.2f + 7.5f * all;
        crownY = GROUND - tall;
        crownX = trunkX(crownY);
        paving(all);
        for (int i = 0; i < UPGRADES; i++) route(i, crownY);
        // Leaves at the back of the crown first, then wood, then everything that is out on a branch.
        crown(all, true);
        for (int i = 0; i < UPGRADES; i++) branch(i, all);
        for (float y = GROUND + 3; y >= crownY; y -= .5f) {
            float k = (GROUND - y) / tall, w = base * (1 - .72f * Math.max(0, k)) + (y > GROUND - 5 ? (y - GROUND + 5) * .5f : 0);
            slice(trunkX(y), y, w, k);
        }
        crown(all, false);
        for (int i = 0; i < UPGRADES; i++) leaves(i);
        outline();
        System.arraycopy(px, 0, tex.getTextureData(), 0, px.length);
        tex.updateDynamicTexture();
    }

    private void route(int i, float crown) {
        boolean l = left(i);
        float ty = targetY[i], y0 = Math.max(crown + 3, Math.min(GROUND - 14, ty + 16)), x0 = trunkX(y0), x2 = l ? 6 : W - 6, cx = x0 + (x2 - x0) * .45f, cy = y0 + (ty - y0) * .25f - 4;
        for (int k = 0; k <= STEPS; k++) {
            float t = k / (float) STEPS, q = 1 - t;
            bx[i][k] = q * q * x0 + 2 * q * t * cx + t * t * x2;
            by[i][k] = q * q * y0 + 2 * q * t * cy + t * t * ty;
        }
    }

    private void branch(int i, float all) {
        float far = reach(i) * STEPS;
        for (float k = 0; k <= far; k += .5f) {
            int a = (int) k, b = Math.min(STEPS, a + 1);
            float x = bx[i][a] + (bx[i][b] - bx[i][a]) * (k - a), y = by[i][a] + (by[i][b] - by[i][a]) * (k - a), w = (1.1f + 1.6f * all) * (1 - .55f * k / STEPS) + .5f;
            blob(x, y, w, k < 5 ? COPPER : BARK, 1);
        }
    }

    private void leaves(int i) {
        float far = reach(i);
        if (far <= 0) return;
        int max = MetaUpgrade.values()[i].maxLevel, side = left(i) ? -1 : 1;
        for (int n = 1; n <= max; n++) {
            float open = Math.min(1, grown[i] - n + 1);
            if (open <= 0) break;
            int k = Math.round(Math.min(far, .24f + .76f * n / max) * STEPS);
            if (n == max) {
                flower(bx[i][k], by[i][k], 6.5f * open, i);
                continue;
            }
            float size = (8.5f + (i * 7 + n * 5) % 4) * open;
            leaf(bx[i][k], by[i][k], -62 * side + (side < 0 ? 180 : 0), size);
            leaf(bx[i][k], by[i][k], 48 * side + (side < 0 ? 180 : 0), size * .85f);
        }
        if (grown[i] < max) {
            int k = Math.round(far * STEPS);
            blob(bx[i][k], by[i][k], 1.8f, new int[] {0xA9500F, 0xEA8A1F, 0xFBB03A, 0xFFE08A}, 1);
        }
    }

    private void crown(float all, boolean back) {
        int n = 2 + Math.round(all * 11);
        for (int i = back ? 1 : 0; i < n; i += 2) {
            float deg = -90 + (i - (n - 1) / 2f) * Math.min(38, 200f / n);
            leaf(crownX, crownY + 1, deg, (back ? 15 : 11) * (.55f + .6f * all) + i % 3);
        }
    }

    // ---- brushes

    private void set(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < W && y < H) px[y * W + x] = 0xFF000000 | rgb;
    }

    private static int shade(int[] ramp, float v) {
        return ramp[Math.max(0, Math.min(ramp.length - 1, (int) (v * ramp.length)))];
    }

    /** One row of the trunk, lit from the left, with copper let into it near the ground where it was a lamp post. */
    private void slice(float cx, float y, float w, float k) {
        int row = Math.round(y);
        // The metal gives out unevenly, a tongue at a time.
        for (int x = Math.round(cx - w); x <= Math.round(cx + w); x++) {
            float u = (x - cx) / Math.max(.5f, w), edge = .30f + .08f * (float) Math.sin(x * 1.9f) + .05f * (float) Math.sin(x * .7f + 1);
            boolean copper = k < edge && k > .02f;
            float v = .62f - u * .45f;
            if (copper) {
                boolean band = row % 13 < 2;
                set(x, row, shade(COPPER, v + (band ? .22f : 0) - (row % 13 == 2 ? .25f : 0)));
            } else set(x, row, shade(BARK, v + ((x * 5 + row * 3) % 11 < 2 ? -.2f : 0) + ((x * 3 + row) % 9 == 0 ? .14f : 0)));
        }
        // And the crack the sap shows through.
        if (w > 2.4f && k > .06f && (row * 7 + (int) (Math.sin(row * .4) * 3)) % 23 < 15) set(Math.round(cx + (float) Math.sin(row * .21f) * w * .35f), row, 0xEA8A1F);
    }

    private void blob(float cx, float cy, float r, int[] ramp, float bright) {
        for (int y = (int) Math.floor(cy - r); y <= cy + r; y++)
            for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
                float dx = x - cx, dy = y - cy;
                if (dx * dx + dy * dy <= r * r) set(x, y, shade(ramp, (.62f - (dx + dy) / (3.4f * r)) * bright));
            }
    }

    private void leaf(float x, float y, float deg, float len) {
        double a = Math.toRadians(deg), ux = Math.cos(a), uy = Math.sin(a);
        for (int yy = (int) (y - len - 1); yy <= y + len + 1; yy++)
            for (int xx = (int) (x - len - 1); xx <= x + len + 1; xx++) {
                double u = (xx - x) * ux + (yy - y) * uy, v = -(xx - x) * uy + (yy - y) * ux;
                if (u < 0 || u > len) continue;
                double w = len * .33 * Math.sin(Math.PI * Math.pow(u / len, .8)) + .4;
                if (Math.abs(v) > w) continue;
                boolean upper = v * (ux >= 0 ? 1 : -1) < 0;
                int c = Math.abs(v) < .5 && u < len * .85 ? LEAF[2] : Math.abs(v) > w - 1 && w > 2 ? LEAF[upper ? 4 : 1] : upper ? u > len * .4 ? LEAF[5] : LEAF[4] : LEAF[3];
                set(xx, yy, c);
            }
    }

    /** What a finished branch puts out: five petals round a lamp. */
    private void flower(float cx, float cy, float r, int seed) {
        for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++)
            for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
                double dx = x - cx, dy = y - cy, d = Math.sqrt(dx * dx + dy * dy), a = Math.atan2(dy, dx) + seed;
                double edge = r * (.72 + .28 * Math.cos(a * 5));
                if (d < r * .34) set(x, y, d < r * .2 ? 0xFFF6D2 : 0xFBB03A);
                else if (d <= edge) set(x, y, d > edge - 1 ? PETAL[1] : shade(PETAL, (float) (.72 - (dx + dy) / (3.4 * r))));
            }
    }

    /** The street it came up through. The more of it there is, the less street. */
    private void paving(float all) {
        for (int x = 0; x < W; x++) {
            float off = Math.abs(x - MID), heave = Math.max(0, 1 - off / (16 + 34 * all)) * (2 + 7 * all);
            int slab = Math.floorDiv(x - MID + 6, 12);
            float tilt = ((x - MID + 6) - slab * 12 - 6) * (slab < 0 ? .12f : -.12f) * heave * .22f;
            int top = Math.round(GROUND + 2 - heave + tilt + off * off * .0011f);
            boolean joint = Math.floorMod(x - MID + 6, 12) == 0;
            float fade = Math.max(0, 1 - off / MID);
            for (int y = top; y < H; y++) {
                int d = y - top;
                if (d > 4 + 12 * fade) break;
                boolean soil = d > 5;
                int c = joint && d < 6 ? 0x6A3A10 : d == 0 ? TILE[4] : d < 5 ? TILE[2 + ((slab * 7 + 21) % 3 == 0 ? 1 : 0)] : d == 5 ? TILE[0] : (x * 13 + y * 7) % 17 == 0 ? BARK[3] : BARK[1];
                if (joint && d < 6 && off < 60 * all + 8) c = 0xFBB03A;
                set(x, y, soil ? c : Draw.mix(TILE[0], c, .35f + .65f * fade));
            }
        }
        int roots = 2 + Math.round(all * 8);
        for (int i = 0; i < roots; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float len = (10 + i * 5.5f) * (.6f + .6f * all);
            for (float t = 0; t <= 1; t += .02f) blob(MID + side * (2 + len * t), GROUND + 1 - 4 * all + t * (5 + i % 3 * 3) + (float) Math.sin(t * 7 + i) * 1.2f, (1 + 2.2f * all) * (1 - t * .75f) + .4f, BARK, 1);
        }
    }

    private void outline() {
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                if (px[y * W + x] != 0) continue;
                boolean near = x > 0 && solid(x - 1, y) || x < W - 1 && solid(x + 1, y) || y > 0 && solid(x, y - 1) || y < H - 1 && solid(x, y + 1);
                if (near) px[y * W + x] = 0xFE000000 | INK;
            }
    }

    /** Ink is a shade less opaque than anything else, so that it does not count as something to go round. */
    private boolean solid(int x, int y) {
        return px[y * W + x] >>> 24 == 255;
    }
}
