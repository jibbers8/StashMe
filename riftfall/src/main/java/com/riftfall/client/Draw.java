package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.core.Patron;
import com.riftfall.core.RoomType;
import com.riftfall.core.Unlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Flat drawing shared by the HUD and the screens. Everything assumes {@link #begin()} has been called. */
public final class Draw {
    public static final ResourceLocation GLOW = new ResourceLocation(Riftfall.ID, "textures/entity/glow.png");
    // Palette, see docs/ART.md: enamel, copper, cream paint, and sap where something is awake. Saturated colour is kept for the six systems and for danger.
    public static final int SOOT = 0x070C0B, SLATE = 0x111B19, STONE = 0x2F4A44, VERDIGRIS_LIGHT = 0xA6CF6B,
            BRONZE_DARK = 0x5F3522, BRONZE = 0xB06C40, BRONZE_LIGHT = 0xD9A066,
            BRASS = 0xFFCB6B, TALLOW = 0xEFE7CF, ASH = 0x9DAA9F, DANGER = 0xE2463A;

    private static final ResourceLocation FRAME = gui("frame"), PLATE = gui("plate"), PLATE_LIT = gui("plate_lit"), PLATE_OFF = gui("plate_off"), RIM = gui("plate_rim"), GROWTH = gui("growth"),
            VESSEL = gui("vessel"), SHINE = gui("vessel_shine"), CRACKS = gui("vessel_cracked"), KEY = gui("key"), EYE = gui("eye"), RULE = gui("rule"), CONDUIT = gui("conduit"), LID = gui("lid"),
            PIPS = gui("pips"), BLOOMS = gui("blooms"), COROLLA = gui("corolla"), PODS = gui("pods"), CRESTS = gui("crests"), ROOMS = gui("rooms"), TITLE = gui("title"), TITLE_SAP = gui("title_sap");
    /** What is on that sheet, across. Matches CASES in tools/riftart/pods.py. */
    private static final String[] CASES = {"HELP", "TOOL", "SKILLS", "GRAFTS", "PROPERTY", "PLACES"};
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'-:!.,?&";
    /** Pixel widths of the drawn letters, or null until they have been measured. */
    private static int[] letterWidths;
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16), SHADE = BufferUtils.createFloatBuffer(4);

    private static float savedLightX, savedLightY;
    private static List<String> tipFor, tipHead;
    private static final List<String> tipTale = new ArrayList<String>();
    private static Rich tipBody;
    private static float tipWidth;

    private Draw() {}

    private static ResourceLocation gui(String name) {
        return new ResourceLocation(Riftfall.ID, "textures/gui/" + name + ".png");
    }

    public static FontRenderer font() {
        return Minecraft.getMinecraft().fontRendererObj;
    }

    // ---- state

    public static void begin() {
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static void end() {
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** Ignore world light until {@link #restoreLight()}. Not nestable. */
    public static void fullLight() {
        savedLightX = OpenGlHelper.lastBrightnessX;
        savedLightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
    }

    public static void restoreLight() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, savedLightX, savedLightY);
    }

    // ---- colour

    public static int argb(int rgb, float alpha) {
        int a = alpha <= 0 ? 0 : alpha >= 1 ? 255 : (int) (alpha * 255);
        return a << 24 | rgb & 0xFFFFFF;
    }

    public static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    public static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    /** 0..1..0 over the given period in ticks. */
    public static float pulse(float period) {
        return .5f + .5f * (float) Math.sin((ClientState.tick + ClientState.partial) * Math.PI * 2 / period);
    }

    /** 0..1, once for every beat of whatever pumps the sap. The same five seconds as in the walls. */
    static float beat() {
        return Minecraft.getSystemTime() % 5000 / 5000f;
    }

    /** Whether it has blinked just now, for something that does so every few seconds. */
    static boolean blinks(int seed) {
        long t = Minecraft.getSystemTime() + seed * 1777L;
        return t % 4300 < 110 || t % 11900 < 90;
    }

    /** Real pixels to one unit of whatever is being drawn on. */
    static float px() {
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        float m = MATRIX.get(0);
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, MATRIX);
        return Math.max(.01f, Math.abs(m * MATRIX.get(0)) * Minecraft.getMinecraft().displayWidth / 2);
    }

    // ---- shapes

    private static void flatOn() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void flatOff() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void vertex(WorldRenderer w, double x, double y, int c) {
        w.pos(x, y, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
    }

    public static void rect(double x, double y, double w, double h, int argb) {
        gradient(x, y, w, h, argb, argb, argb, argb);
    }

    public static void gradient(double x, double y, double w, double h, int topLeft, int topRight, int bottomRight, int bottomLeft) {
        if (w <= 0 || h <= 0) return;
        flatOn();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(r, x, y + h, bottomLeft);
        vertex(r, x + w, y + h, bottomRight);
        vertex(r, x + w, y, topRight);
        vertex(r, x, y, topLeft);
        t.draw();
        flatOff();
    }

    public static void outline(double x, double y, double w, double h, double thick, int argb) {
        rect(x, y, w, thick, argb);
        rect(x, y + h - thick, w, thick, argb);
        rect(x, y + thick, thick, h - 2 * thick, argb);
        rect(x + w - thick, y + thick, thick, h - 2 * thick, argb);
    }

    // ---- signs

    private static void bind(ResourceLocation tex, int rgb, float alpha) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, clamp(alpha, 0, 1));
    }

    private static void unbind() {
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** Part of a texture, measured in its own pixels. */
    private static void quad(WorldRenderer r, double x, double y, double w, double h, double u, double v, double uw, double vh, double tw, double th) {
        r.pos(x, y + h, 0).tex(u / tw, (v + vh) / th).endVertex();
        r.pos(x + w, y + h, 0).tex((u + uw) / tw, (v + vh) / th).endVertex();
        r.pos(x + w, y, 0).tex((u + uw) / tw, v / th).endVertex();
        r.pos(x, y, 0).tex(u / tw, v / th).endVertex();
    }

    private static void sprite(ResourceLocation tex, double tw, double th, double u, double v, double uw, double vh, double x, double y, double w, double h, int rgb, float alpha) {
        bind(tex, rgb, alpha);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        quad(r, x, y, w, h, u, v, uw, vh, tw, th);
        t.draw();
        unbind();
    }

    /** Nine-slice with tiled edges and centre. Corners are cropped, never squashed, when the box is small. */
    private static void nine(ResourceLocation tex, int tw, int th, int corner, double x, double y, double w, double h, float alpha) {
        if (w <= 0 || h <= 0) return;
        double cx = Math.min(corner, w / 2), cy = Math.min(corner, h / 2);
        int midU = tw - 2 * corner, midV = th - 2 * corner;
        bind(tex, 0xFFFFFF, alpha);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        quad(r, x, y, cx, cy, 0, 0, cx, cy, tw, th);
        quad(r, x + w - cx, y, cx, cy, tw - cx, 0, cx, cy, tw, th);
        quad(r, x, y + h - cy, cx, cy, 0, th - cy, cx, cy, tw, th);
        quad(r, x + w - cx, y + h - cy, cx, cy, tw - cx, th - cy, cx, cy, tw, th);
        double iw = w - 2 * cx, ih = h - 2 * cy;
        for (double i = 0; i < iw; i += midU) {
            double n = Math.min(midU, iw - i);
            quad(r, x + cx + i, y, n, cy, corner, 0, n, cy, tw, th);
            quad(r, x + cx + i, y + h - cy, n, cy, corner, th - cy, n, cy, tw, th);
            for (double j = 0; j < ih; j += midV) {
                double m = Math.min(midV, ih - j);
                quad(r, x + cx + i, y + cy + j, n, m, corner, corner, n, m, tw, th);
            }
        }
        for (double j = 0; j < ih; j += midV) {
            double m = Math.min(midV, ih - j);
            quad(r, x, y + cy + j, cx, m, 0, corner, cx, m, tw, th);
            quad(r, x + w - cx, y + cy + j, cx, m, tw - cx, corner, cx, m, tw, th);
        }
        t.draw();
        unbind();
    }

    /** A whole sign: enamel in a copper edge. Where there is room, the edge has taken root at the top right and is leaving. */
    public static void frame(double x, double y, double w, double h) {
        frame(x, y, w, h, true);
    }

    static void frame(double x, double y, double w, double h, boolean growth) {
        nine(FRAME, 48, 48, 16, x, y, w, h, 1);
        if (w < 90 || h < 60) return;
        if (growth) sprite(GROWTH, 48, 48, 0, 0, 48, 48, x + w - 28, y - 20, 48, 48, 0xFFFFFF, 1);
        // One bead of sap goes along the edge and into the root with every beat.
        double at = x + 16 + (w - 44) * Math.min(1, beat() * 2.2);
        if (beat() < .455f) rect(at, y + 1, 4, 1, 0xFFFFE08A);
    }

    /** Small sign for buttons, slots and inscriptions. Its edge fills with sap when it is touched, owned or finished. */
    public static void plate(double x, double y, double w, double h, boolean lit) {
        nine(lit ? PLATE_LIT : PLATE, 24, 24, 8, x, y, w, h, 1);
    }

    /** The same, part of the way awake. */
    static void plate(double x, double y, double w, double h, float wake) {
        if (wake < .97f) nine(PLATE, 24, 24, 8, x, y, w, h, 1);
        if (wake > .03f) nine(PLATE_LIT, 24, 24, 8, x, y, w, h, wake);
    }

    public static void plateOff(double x, double y, double w, double h) {
        nine(PLATE_OFF, 24, 24, 8, x, y, w, h, 1);
    }

    /** Only the edge of a small sign, over whatever runs up to it. */
    static void rim(double x, double y, double w, double h) {
        nine(RIM, 24, 24, 8, x, y, w, h, 1);
    }

    /** Sap on its way round the edge of a sign: `at` is how far, 0 to 1 from the top left, clockwise. */
    static void runner(double x, double y, double w, double h, double at, double len, int argb) {
        double all = 2 * (w + h);
        for (double from = (at % 1 + 1) % 1 * all, left = len; left > .01; ) {
            double n;
            if (from >= all) from -= all;
            if (from < w) rect(x + from, y, n = Math.min(left, w - from), 1, argb);
            else if (from < w + h) rect(x + w - 1, y + from - w, 1, n = Math.min(left, w + h - from), argb);
            else if (from < 2 * w + h) {
                n = Math.min(left, 2 * w + h - from);
                rect(x + w - (from - w - h) - n, y + h - 1, n, 1, argb);
            } else {
                n = Math.min(left, all - from);
                rect(x, y + h - (from - 2 * w - h) - n, 1, n, argb);
            }
            from += n;
            left -= n;
        }
    }

    /** An eye between two leaves, centred on (cx, cy). open runs from 0 to 1; dx and dy are where it is looking, from the middle of it. */
    static void eye(double cx, double cy, double size, float open, double dx, double dy, boolean angry, float alpha) {
        int f = open < .12f ? 0 : open < .45f ? 1 : open < .8f ? 2 : 3;
        double x = cx - size / 2, y = cy - size / 2, u = size / 16, d = Math.sqrt(dx * dx + dy * dy);
        if (f > 0) {
            sprite(EYE, 112, 16, 64, 0, 16, 16, x, y, size, size, 0xFFFFFF, alpha);
            // Whole pixels of its own, so that it glances instead of sliding.
            double k = d < 6 ? d / 6 : 1, lx = d < .1 ? 0 : Math.round(dx / d * k * 2.4), ly = d < .1 ? 0 : Math.round(dy / d * k * 1.3);
            sprite(EYE, 112, 16, angry ? 96 : 80, 0, 16, 16, x + lx * u, y + ly * u, size, size, 0xFFFFFF, alpha);
        }
        sprite(EYE, 112, 16, f * 16, 0, 16, 16, x, y, size, size, 0xFFFFFF, alpha);
    }

    /** Dark letters on a white tile. As wide as it has to be, 13 tall. Returns its width. */
    static float key(String name, float x, float y) {
        float w = Math.max(13, Math.round(width(name, 1)) + 8);
        nine(KEY, 12, 12, 4, x, y, w, 13, 1);
        font().drawString(name, (int) (x + (w - width(name, 1)) / 2 + .5f), (int) y + 2, 0xFF101A18);
        GlStateManager.color(1f, 1f, 1f, 1f);
        return w;
    }

    static float keyWidth(String name) {
        return Math.max(13, Math.round(width(name, 1)) + 8);
    }

    /** Nothing outside this box is drawn until {@link #unclip()}. Window coordinates, and factor is the GUI scale. */
    static void clip(double x, double y, double w, double h, int factor) {
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) Math.round(x * factor), (int) Math.round(Minecraft.getMinecraft().displayHeight - (y + h) * factor), (int) Math.round(w * factor), (int) Math.round(h * factor));
    }

    static void unclip() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** A picture made while the game runs. */
    static void picture(ResourceLocation tex, double x, double y, double w, double h, int rgb, float alpha) {
        sprite(tex, 1, 1, 0, 0, 1, 1, x, y, w, h, rgb, alpha);
    }

    /** A round sign, as round as anything made of blocks gets. */
    static void roundel(double cx, double cy, double r, int rim, int fill) {
        disc(cx, cy, r, rim);
        disc(cx, cy, r - Math.max(1, r * .16), fill);
    }

    static void disc(double cx, double cy, double r, int argb) {
        rect(cx - r, cy - r * .42, 2 * r, r * .84, argb);
        double a = r * .8;
        rect(cx - a, cy - a, 2 * a, a - r * .42, argb);
        rect(cx - a, cy + r * .42, 2 * a, a - r * .42, argb);
        rect(cx - r * .42, cy - r, r * .84, r - a, argb);
        rect(cx - r * .42, cy + a, r * .84, r - a, argb);
    }

    /** Plain dark backing where a frame would be too heavy. */
    public static void slab(double x, double y, double w, double h, float alpha) {
        rect(x, y, w, h, argb(SOOT, alpha));
        rect(x, y, w, 1, argb(BRONZE_DARK, alpha));
        rect(x, y + h - 1, w, 1, argb(STONE, alpha));
    }

    /** A tube with something in it. x, y, w and h are the outside of the glass. */
    public static void bar(double x, double y, double w, double h, float frac, int rgb) {
        double lip = h >= 8 ? 2 : 1;
        glass(x, y, w, h);
        fill(x + lip, y + lip, (w - 2 * lip) * clamp(frac, 0, 1), h - 2 * lip, rgb);
        if (h >= 8) shine(x, y, w, h);
        else {
            rect(x, y + 1, 1, h - 2, 0xFF000000 | BRONZE);
            rect(x + w - 1, y + 1, 1, h - 2, 0xFF000000 | BRONZE);
        }
    }

    /** An empty tube, held at both ends. */
    static void glass(double x, double y, double w, double h) {
        if (h >= 8) nine(VESSEL, 24, 12, 4, x, y, w, h, 1);
        else {
            rect(x, y, w, h, 0xFF000000 | STONE);
            rect(x + 1, y + 1, w - 2, h - 2, 0xFF000000 | SOOT);
        }
    }

    /** What the light does on the outside of it. */
    static void shine(double x, double y, double w, double h) {
        nine(SHINE, 24, 12, 4, x, y, w, h, 1);
    }

    /** Broken in three places. */
    static void cracks(double x, double y, double w, double h, float alpha) {
        for (int i = 0; i < 3; i++) sprite(CRACKS, 64, 12, i * 21, 0, 21, 12, x + w * (.12 + .33 * i), y, h * 21 / 12, h, 0xFFFFFF, alpha);
    }

    /** Contents of a bar, lit from above. */
    public static void fill(double x, double y, double w, double h, int rgb) {
        if (w <= 0) return;
        double edge = Math.min(1, h / 3);
        rect(x, y, w, h, 0xFF000000 | rgb);
        rect(x, y, w, edge, 0xFF000000 | mix(rgb, TALLOW, .45f));
        rect(x, y + h - edge, w, edge, 0xFF000000 | mix(rgb, SOOT, .4f));
    }

    /** The pipe that things are offered from, 16 pixels tall at full scale. */
    static void conduit(double x, double y, double w, float scale) {
        tiled(CONDUIT, 64, 16, x, y, w, scale);
    }

    /** A strip that repeats sideways. */
    private static void tiled(ResourceLocation tex, int tw, int th, double x, double y, double w, float scale) {
        bind(tex, 0xFFFFFF, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (double i = 0; i < w; i += tw * scale) {
            double n = Math.min(tw * scale, w - i);
            quad(r, x + i, y, n, th * scale, 0, 0, n / scale, th, tw, th);
        }
        t.draw();
        unbind();
    }

    /** The edge of an eyelid the width of the window, with its teeth at y. The one from below is the same upside down. */
    static void lid(double w, double y, float scale, boolean below) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, y, 0);
        if (below) {
            GlStateManager.scale(1, -1, 1);
            GlStateManager.disableCull();
        }
        tiled(LID, 64, 40, below ? -24 * scale : 0, -40 * scale, w + 24 * scale, scale);
        if (below) GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    /**
     * Something growing from one point to another, thicker where it starts. bend is how far its middle is pushed to the right of the straight
     * line; sap is a colour for what is moving along it, or 0 for nothing. Made of square blocks a whole number of pixels wide.
     */
    static void stem(double x0, double y0, double x1, double y1, double bend, double thick, double thin, int sap, float alpha) {
        double u = 1 / px();
        u *= Math.max(1, Math.round(.5 / u));
        double dx = x1 - x0, dy = y1 - y0, len = Math.sqrt(dx * dx + dy * dy);
        if (len < .5) return;
        double mx = (x0 + x1) / 2 - dy / len * bend * 2, my = (y0 + y1) / 2 + dx / len * bend * 2;
        int n = Math.min(160, (int) Math.ceil((len + Math.abs(bend)) / u / 1.5));
        boolean flat = Math.abs(dx) > Math.abs(dy);
        flatOn();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double run = Minecraft.getSystemTime() % 1600 / 1600.0;
        for (int pass = 0; pass < 4; pass++)
            for (int i = 0; i <= n; i++) {
                double k = (double) i / n, q = 1 - k;
                double x = Math.round((q * q * x0 + 2 * q * k * mx + k * k * x1) / u) * u, y = Math.round((q * q * y0 + 2 * q * k * my + k * k * y1) / u) * u;
                double w = Math.max(u, Math.round((thick + (thin - thick) * k) / u) * u);
                if (pass == 0) block(r, x - w / 2 - u, y - w / 2 - u, w + 2 * u, argb(SOOT, alpha));
                else if (pass == 1) block(r, x - w / 2, y - w / 2, w, argb(i % 7 < 2 ? 0x594634 : 0x735C45, alpha));
                else if (pass == 2) block(r, x - w / 2, y - w / 2, Math.max(u, Math.round(w / 3 / u) * u), argb(0xAD9474, alpha));
                else if (sap != 0 && ((k * len / 26 - run) % 1 + 1) % 1 < .22) block(r, flat ? x : x + w / 2 - 2 * u, flat ? y + w / 2 - 2 * u : y, u, argb(sap, alpha));
            }
        t.draw();
        flatOff();
    }

    private static void block(WorldRenderer r, double x, double y, double w, int c) {
        vertex(r, x, y + w, c);
        vertex(r, x + w, y + w, c);
        vertex(r, x + w, y, c);
        vertex(r, x, y, c);
    }

    /** A live wire used as a divider. */
    public static void rule(double cx, double y, double w, float alpha) {
        double h = clamp((float) w / 16, 4, 8);
        sprite(RULE, 128, 8, 0, 0, 128, 8, cx - w / 2, y, w, h, 0xFFFFFF, alpha);
    }

    /**
     * What a system puts out when it has something to offer, centred on (cx, cy): 0 shut, 1 half open, 2 wide. The seat in the middle is a third
     * of it across and left empty. Two systems make a hybrid, half of each.
     */
    static void bloom(Patron a, Patron b, int open, double cx, double cy, double size, int rgb, float alpha) {
        double x = cx - size / 2, y = cy - size / 2;
        int f = Math.max(0, Math.min(2, open)) * 64;
        if (b == null) sprite(BLOOMS, 384, 192, a.ordinal() * 64, f, 64, 64, x, y, size, size, rgb, alpha);
        else {
            sprite(BLOOMS, 384, 192, a.ordinal() * 64, f, 32, 64, x, y, size / 2, size, rgb, alpha);
            sprite(BLOOMS, 384, 192, b.ordinal() * 64 + 32, f, 32, 64, cx, y, size / 2, size, rgb, alpha);
        }
    }

    /** Red petals for round the outside of something square that is ready: 0 to 2 is how far open. */
    static void corolla(int open, double cx, double cy, double size, float alpha) {
        sprite(COROLLA, 192, 64, open * 64, 0, 64, 64, cx - size / 2, cy - size / 2, size, size, 0xFFFFFF, alpha);
    }

    /** The case something hangs in on the Seedling, centred on (cx, cy) and 44 by 34 at full size. how is 0 for a husk, 1 alive, 2 ripe, 3 open. */
    static void pod(Unlock.Kind kind, int how, double cx, double cy, double scale, int rgb, float alpha) {
        // By name, so that a kind can be added anywhere, and one that has no case of its own gets a plain one.
        int i = Math.max(0, Arrays.asList(CASES).indexOf(kind.name()));
        sprite(PODS, 44 * CASES.length, 136, i * 44, how * 34, 44, 34, cx - 22 * scale, cy - 17 * scale, 44 * scale, 34 * scale, rgb, alpha);
    }

    public static void crest(Patron p, double x, double y, double size, int rgb, float alpha) {
        sprite(CRESTS, 96, 16, p.ordinal() * 16, 0, 16, 16, x, y, size, size, rgb, alpha);
    }

    /** The marks of both, half of each, for a hybrid. b may be null. */
    static void crest(Patron a, Patron b, double x, double y, double size, float alpha) {
        if (b == null) {
            crest(a, x, y, size, a.color, alpha);
            return;
        }
        sprite(CRESTS, 96, 16, a.ordinal() * 16, 0, 8, 16, x, y, size / 2, size, a.color, alpha);
        sprite(CRESTS, 96, 16, b.ordinal() * 16 + 8, 0, 8, 16, x + size / 2, y, size / 2, size, b.color, alpha);
    }

    public static void roomMark(RoomType t, double x, double y, double size, int rgb) {
        sprite(ROOMS, 132, 12, t.ordinal() * 12, 0, 12, 12, x, y, size, size, rgb, 1);
    }

    /** Darkens the part of a square that has not recovered yet, sweeping clockwise from the top. */
    public static void sweep(double x, double y, double size, float remaining, int argb) {
        if (remaining <= 0) return;
        double half = size / 2, cx = x + half, cy = y + half;
        double from = (1 - Math.min(1, remaining)) * 360;
        flatOn();
        GlStateManager.disableCull();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(r, cx, cy, argb);
        squarePoint(r, cx, cy, half, from, argb);
        for (int a = ((int) (from / 15) + 1) * 15; a <= 360; a += 15) squarePoint(r, cx, cy, half, a, argb);
        t.draw();
        GlStateManager.enableCull();
        flatOff();
    }

    private static void squarePoint(WorldRenderer r, double cx, double cy, double half, double deg, int argb) {
        double a = Math.toRadians(deg), dx = Math.sin(a), dy = -Math.cos(a);
        double k = half / Math.max(Math.abs(dx), Math.abs(dy));
        vertex(r, cx + dx * k, cy + dy * k, argb);
    }

    // ---- the city's lettering

    private static int[] letterWidths() {
        if (letterWidths != null) return letterWidths;
        int[] w = new int[LETTERS.length()];
        try {
            InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(TITLE).getInputStream();
            try {
                BufferedImage img = ImageIO.read(in);
                for (int i = 0; i < w.length; i++)
                    for (int x = 0; x < 16; x++)
                        for (int y = 0; y < 16; y++)
                            if (img.getRGB(i % 16 * 16 + x, i / 16 * 16 + y) >>> 24 > 8) w[i] = x + 1;
            } finally {
                in.close();
            }
        } catch (IOException e) {
            Riftfall.LOG.warn("No sheet of letters, using the normal font for titles");
        } catch (RuntimeException e) {
            Riftfall.LOG.warn("Unreadable sheet of letters, using the normal font for titles", e);
            Arrays.fill(w, 0);
        }
        return letterWidths = w;
    }

    private static float letterWidth(char c, int[] widths) {
        if (c == ' ') return 6;
        int i = LETTERS.indexOf(c);
        // Drawn with a dark edge of its own, which neighbours share.
        return i >= 0 && widths[i] > 0 ? widths[i] : font().getCharWidth(c) * 1.6f + 1;
    }

    public static float titleWidth(String s, float scale) {
        int[] widths = letterWidths();
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += letterWidth(Character.toUpperCase(s.charAt(i)), widths);
        return w * scale;
    }

    /** The letters of the city's own signs, 16 pixels tall at scale 1. Anything not on the sheet uses the normal font. */
    public static void title(String s, float cx, float y, float scale, int rgb, float alpha) {
        title(s, cx, y, scale, rgb, alpha, 0);
    }

    /**
     * sap is how much of it has come up through the letters, 0 to 1 from the left. It is only sap in the plain colours; asked for any other,
     * the letters keep their cream paint and what fills them is that colour.
     */
    static void title(String s, float cx, float y, float scale, int rgb, float alpha, float sap) {
        if (alpha < .03f || s.isEmpty()) return;
        int[] widths = letterWidths();
        String up = s.toUpperCase(Locale.ENGLISH);
        float wide = titleWidth(s, 1);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx - wide * scale / 2, y, 0);
        GlStateManager.scale(scale, scale, 1f);
        boolean plain = rgb == TALLOW || rgb == BRASS;
        letters(TITLE, 64, 0, up, widths, sap > 0 && !plain ? TALLOW : rgb, alpha, 9999);
        if (sap > 0) letters(TITLE_SAP, 128, plain ? 0 : 64, up, widths, plain ? 0xFFFFFF : rgb, alpha, (int) (wide * Math.min(1, sap) + .99f));
        float x = 0;
        for (int i = 0; i < up.length(); i++) {
            char c = up.charAt(i);
            int g = LETTERS.indexOf(c);
            if (c != ' ' && (g < 0 || widths[g] == 0)) text(String.valueOf(c), x, 2, 1.6f, rgb, alpha);
            x += letterWidth(c, widths);
        }
        GlStateManager.popMatrix();
    }

    private static void letters(ResourceLocation tex, int tall, int top, String up, int[] widths, int rgb, float alpha, float upTo) {
        bind(tex, rgb, alpha);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        float x = 0;
        for (int i = 0; i < up.length() && x < upTo; i++) {
            char c = up.charAt(i);
            int g = LETTERS.indexOf(c);
            if (g >= 0 && widths[g] > 0) {
                float n = Math.min(widths[g], upTo - x);
                quad(r, x, 0, n, 16, g % 16 * 16, top + g / 16 * 16, n, 16, 256, tall);
            }
            x += letterWidth(c, widths);
        }
        t.draw();
        unbind();
    }

    /** Close to the size wanted, no wider than it may be, and with every pixel of the letters the same size on the screen. Returns the scale it used. */
    public static float titleFit(String s, float cx, float y, float maxWidth, float wanted, int rgb, float alpha) {
        return titleFit(s, cx, y, maxWidth, wanted, rgb, alpha, 0);
    }

    static float titleFit(String s, float cx, float y, float maxWidth, float wanted, int rgb, float alpha, float sap) {
        float px = px(), k = titleScale(s, maxWidth, wanted);
        title(s, Math.round(cx * px - titleWidth(s, k) * px / 2) / px + titleWidth(s, k) / 2, Math.round((y + (wanted - k) * 8) * px) / px, k, rgb, alpha, sap);
        return k;
    }

    /** The scale {@link #titleFit} would use. */
    static float titleScale(String s, float maxWidth, float wanted) {
        float px = px();
        int n = Math.max(1, Math.round(wanted * px));
        while (n > 1 && titleWidth(s, n / px) > maxWidth) n--;
        float k = n / px;
        return titleWidth(s, k) > maxWidth ? maxWidth / titleWidth(s, 1) : k;
    }

    // ---- text

    public static void text(String s, float x, float y, int rgb) {
        text(s, x, y, 1f, rgb, 1f);
    }

    public static void text(String s, float x, float y, float scale, int rgb, float alpha) {
        // FontRenderer treats a nearly transparent colour as opaque.
        if (alpha < .03f || s.isEmpty()) return;
        int c = argb(rgb, alpha);
        GlStateManager.enableBlend();
        if (scale == 1f) font().drawStringWithShadow(s, x, y, c);
        else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1f);
            font().drawStringWithShadow(s, 0, 0, c);
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static float width(String s, float scale) {
        return font().getStringWidth(s) * scale;
    }

    public static void centered(String s, float cx, float y, float scale, int rgb, float alpha) {
        text(s, cx - width(s, scale) / 2, y, scale, rgb, alpha);
    }

    public static void right(String s, float x, float y, float scale, int rgb) {
        text(s, x - width(s, scale), y, scale, rgb, 1f);
    }

    /** Largest scale up to the wanted one at which the text fits, but never below 60% of it. */
    public static float fit(String s, float maxWidth, float wanted) {
        float w = width(s, wanted);
        return w <= maxWidth ? wanted : Math.max(wanted * .6f, wanted * maxWidth / w);
    }

    /** Shrinks and, if that is not enough, trims. */
    public static void fitted(String s, float x, float y, float maxWidth, float wanted, int rgb) {
        float k = fit(s, maxWidth, wanted);
        text(font().trimStringToWidth(s, (int) Math.ceil(maxWidth / k)), x, y + (wanted - k) * 4, k, rgb, 1f);
    }

    public static void fittedCentered(String s, float cx, float y, float maxWidth, float wanted, int rgb) {
        float k = fit(s, maxWidth, wanted);
        String t = font().trimStringToWidth(s, (int) Math.ceil(maxWidth / k));
        centered(t, cx, y + (wanted - k) * 4, k, rgb, 1f);
    }

    public static List<String> wrap(String s, float width, float scale) {
        return font().listFormattedStringToWidth(s, Math.max(24, (int) (width / scale)));
    }

    /** Returns the y below the last line. */
    public static float paragraph(String s, float x, float y, float width, float scale, int rgb) {
        List<String> lines = wrap(s, width, scale);
        for (int i = 0; i < lines.size(); i++) {
            text(lines.get(i), x, y, scale, rgb, 1f);
            y += 9.5f * scale;
        }
        return y;
    }

    /** First line is the heading. Kept inside the given bounds. */
    public static void tooltip(List<String> raw, int titleColor, float mx, float my, float left, float top, float right, float bottom) {
        if (raw == null || raw.isEmpty()) return;
        // The same text comes back every frame for as long as the mouse stays put.
        if (!raw.equals(tipFor)) {
            tipFor = raw;
            tipHead = wrap(raw.get(0), 170, 1f);
            // What starts in grey is a story and not a rule: it goes last, smaller and dimmer.
            int rules = raw.size();
            while (rules > 1 && raw.get(rules - 1).startsWith("\u00a77")) rules--;
            tipBody = new Rich(raw.subList(1, rules), 170, 1f);
            tipTale.clear();
            for (String s : raw.subList(rules, raw.size())) tipTale.addAll(wrap(s.substring(2), 170, .8f));
            tipWidth = 0;
            for (String s : tipHead) tipWidth = Math.max(tipWidth, font().getStringWidth(s));
            for (int i = 1; i < rules; i++) tipWidth = Math.max(tipWidth, Math.min(170, font().getStringWidth(raw.get(i))));
            for (String s : tipTale) tipWidth = Math.max(tipWidth, width(s, .8f));
        }
        float w = tipWidth, told = tipTale.isEmpty() ? 0 : tipTale.size() * 8 + 3, h = tipHead.size() * 10 + tipBody.height(1f) + 9 + told, x = mx + 10, y = my - 6;
        if (x + w + 10 > right) x = mx - w - 18;
        x = Math.max(left + 2, x);
        y = Math.max(top + 2, Math.min(y, bottom - h - 2));
        rect(x - 2, y - 2, w + 14, h + 4, 0xFF000000 | SOOT);
        rect(x - 1, y - 1, w + 12, h + 2, 0xFF000000 | BRONZE);
        rect(x, y, w + 10, h, 0xFF000000 | SLATE);
        rect(x, y, w + 10, tipHead.size() * 10 + 4, 0xFF000000 | mix(SLATE, SOOT, .7f));
        rect(x, y, 2, tipHead.size() * 10 + 4, 0xFF000000 | titleColor);
        for (int i = 0; i < tipHead.size(); i++) text(tipHead.get(i), x + 5, y + 3 + i * 10, titleColor);
        float below = tipBody.draw(x + 5, y + tipHead.size() * 10 + 7, 1f, TALLOW, false, 99) + 2;
        for (int i = 0; i < tipTale.size(); i++) text(tipTale.get(i), x + 5, below + i * 8, .8f, ASH, 1);
    }

    /** How far up its levels something is, in leaves: those it has, one still full of sap if that is on offer, and scars where the rest will be. */
    public static void levels(float x, float y, int held, int offered, int max) {
        for (int i = 0; i < max; i++, x += 7) {
            boolean hot = i >= held && i < offered;
            sprite(PIPS, 21, 8, i < held ? 7 : 0, 0, 7, 8, x, y - 2, 7, 8, 0xFFFFFF, 1);
            if (hot) sprite(PIPS, 21, 8, 14, 0, 7, 8, x, y - 2, 7, 8, 0xFFFFFF, .55f + .45f * pulse(30));
        }
    }

    /** The number in a price, or null if that is not what it is. The server writes the word out, and it has been called more than one thing. */
    private static String price(String s) {
        int cut = s.indexOf(' ');
        if (cut <= 0) return null;
        for (int i = 0; i < cut; i++) if (!Character.isDigit(s.charAt(i))) return null;
        String of = s.substring(cut + 1);
        return of.equals("gold") || of.equals("credit") || of.equals("credits") ? s.substring(0, cut) : null;
    }

    static boolean isPrice(String s) {
        return price(s) != null;
    }

    /** A price: what it is paid in, then the number. Centred on cx. Anything that is not a price is written as it stands. */
    public static void cost(String s, float cx, float y, float scale, int rgb) {
        String n = price(s);
        if (n == null) {
            centered(s, cx, y, scale, rgb, 1f);
            return;
        }
        float size = 10 * scale, x = cx - (width(n, scale) + size + 2) / 2;
        Icons.named("hud/gold", x, y - scale, size);
        text(n, x + size + 2, y, scale, rgb, 1f);
    }

    // ---- items and sound

    public static void item(ItemStack s, float x, float y, float scale) {
        item(s, x, y, scale, 1);
    }

    /** light is how much of the usual light falls on it, for something that is not there yet. */
    static void item(ItemStack s, float x, float y, float scale, float light) {
        if (s == null) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        RenderHelper.enableGUIStandardItemLighting();
        if (light < 1) {
            GL11.glLight(GL11.GL_LIGHT0, GL11.GL_DIFFUSE, shade(.6f * light));
            GL11.glLight(GL11.GL_LIGHT1, GL11.GL_DIFFUSE, shade(.6f * light));
            GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, shade(.4f * light));
        }
        Minecraft.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(s, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        begin();
    }

    private static FloatBuffer shade(float v) {
        SHADE.clear();
        SHADE.put(v).put(v).put(v).put(1).flip();
        return SHADE;
    }

    public static void click(float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), pitch));
    }

    /** One of the mod's own sounds, heard at the player. */
    public static void sound(String name, float volume, float pitch) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p != null) p.playSound(Riftfall.ID + ":" + name, volume, pitch);
    }

    // ---- wording

    public static String time(int ticks) {
        int s = Math.max(0, ticks) / 20;
        return s / 60 + (s % 60 < 10 ? ":0" : ":") + s % 60;
    }

    public static String roman(int n) {
        switch (n) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            default: return Integer.toString(n);
        }
    }
}
