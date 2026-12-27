package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.core.Patron;
import com.riftfall.core.RoomType;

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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.lwjgl.opengl.GL11;

/** Flat drawing shared by the HUD and the screens. Everything assumes {@link #begin()} has been called. */
public final class Draw {
    public static final ResourceLocation GLOW = new ResourceLocation(Riftfall.ID, "textures/entity/glow.png");
    // Palette, see docs/ART.md. Saturated colour is reserved for the six bells and for danger.
    public static final int SOOT = 0x0E1110, SLATE = 0x1A1F1D, STONE = 0x2B322F,
            VERDIGRIS_DARK = 0x2F5A50, VERDIGRIS = 0x4E8C7B, VERDIGRIS_LIGHT = 0x8FC2AE,
            BRONZE_DARK = 0x4A3320, BRONZE = 0x8A6236, BRONZE_LIGHT = 0xC4935A,
            BRASS = 0xF0CF8A, TALLOW = 0xE9E1CC, ASH = 0x9A9C8E, DANGER = 0xD8432F;

    private static final ResourceLocation FRAME = gui("frame"), PLATE = gui("plate"), PLATE_LIT = gui("plate_lit"), PLATE_OFF = gui("plate_off"),
            TROUGH = gui("trough"), BEAM = gui("beam"), RULE = gui("rule"), SHEET = gui("sheet"), RIM = gui("sheet_rim"), NAIL = gui("nail"), BELL = gui("bell"), CLAPPER = gui("clapper"),
            CRESTS = gui("crests"), ROOMS = gui("rooms"), TITLE = gui("title");
    private static final ResourceLocation[] GREAT = {gui("great_bell_0"), gui("great_bell_1"), gui("great_bell_2"), gui("great_bell_3"), gui("great_bell_4")};
    private static final String CAST = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'-:!.,?&";
    /** Pixel widths of the cast letters, or null until they have been measured. */
    private static int[] castWidths;

    private static float savedLightX, savedLightY;
    private static List<String> tipFor, tipHead;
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

    // ---- cast bronze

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
    private static void nine(ResourceLocation tex, int tw, int th, int corner, double x, double y, double w, double h) {
        if (w <= 0 || h <= 0) return;
        double cx = Math.min(corner, w / 2), cy = Math.min(corner, h / 2);
        int midU = tw - 2 * corner, midV = th - 2 * corner;
        bind(tex, 0xFFFFFF, 1);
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

    /** The big moulded border over slate, for whole screens. */
    public static void frame(double x, double y, double w, double h) {
        nine(FRAME, 48, 48, 16, x, y, w, h);
    }

    /** Small plate for buttons, slots and inscriptions. Rubbed bright when touched, owned or finished. */
    public static void plate(double x, double y, double w, double h, boolean lit) {
        nine(lit ? PLATE_LIT : PLATE, 24, 24, 8, x, y, w, h);
    }

    public static void plateOff(double x, double y, double w, double h) {
        nine(PLATE_OFF, 24, 24, 8, x, y, w, h);
    }

    /** Black paper with a torn edge. */
    public static void sheet(double x, double y, double w, double h) {
        nine(SHEET, 64, 64, 16, x, y, w, h);
    }

    /** The edge of that paper again, over what was drawn on it, and a nail in each upper corner. */
    public static void sheetRim(double x, double y, double w, double h, double nail) {
        nine(RIM, 64, 64, 16, x, y, w, h);
        sprite(NAIL, 9, 9, 0, 0, 9, 9, x + 2, y + 2, nail, nail, 0xFFFFFF, 1);
        sprite(NAIL, 9, 9, 0, 0, 9, 9, x + w - 2 - nail, y + 2, nail, nail, 0xFFFFFF, 1);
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

    /** A disc with softly uneven edges, as sealing wax makes. */
    static void seal(double x, double y, double r, int rgb, float alpha) {
        flatOn();
        GlStateManager.disableCull();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        for (int k = 0; k < 2; k++) {
            w.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
            int c = argb(k == 0 ? mix(rgb, SOOT, .55f) : rgb, alpha), edge = argb(k == 0 ? mix(rgb, SOOT, .55f) : mix(rgb, SOOT, .22f), alpha);
            vertex(w, x - k * r * .2, y - k * r * .2, c);
            for (int i = 0; i <= 24; i++) {
                double a = -i * Math.PI / 12, q = (k == 0 ? r : r * .82) * (1 + .05 * Math.sin(a * 3 + 1) + .03 * Math.sin(a * 7));
                vertex(w, x + Math.cos(a) * q, y + Math.sin(a) * q, edge);
            }
            t.draw();
        }
        GlStateManager.enableCull();
        flatOff();
    }

    /** Plain dark backing where a frame would be too heavy. */
    public static void slab(double x, double y, double w, double h, float alpha) {
        rect(x, y, w, h, argb(SOOT, alpha));
        rect(x, y, w, 1, argb(BRONZE_DARK, alpha));
        rect(x, y + h - 1, w, 1, argb(BRONZE_DARK, alpha));
    }

    /** A filled trough. x, y, w and h are the outside of the casting. */
    public static void bar(double x, double y, double w, double h, float frac, int rgb) {
        double lip = h >= 8 ? 2 : 1;
        if (h >= 8) nine(TROUGH, 24, 12, 4, x, y, w, h);
        else {
            rect(x, y, w, h, 0xFF000000 | BRONZE_DARK);
            rect(x + 1, y + 1, w - 2, h - 2, 0xFF000000 | SOOT);
        }
        fill(x + lip, y + lip, (w - 2 * lip) * clamp(frac, 0, 1), h - 2 * lip, rgb);
    }

    /** Contents of a bar, lit from above. */
    public static void fill(double x, double y, double w, double h, int rgb) {
        if (w <= 0) return;
        double edge = Math.min(1, h / 3);
        rect(x, y, w, h, 0xFF000000 | rgb);
        rect(x, y, w, edge, 0xFF000000 | mix(rgb, TALLOW, .45f));
        rect(x, y + h - edge, w, edge, 0xFF000000 | mix(rgb, SOOT, .4f));
    }

    /** Oak headstock, 16 pixels tall at full scale. */
    public static void beam(double x, double y, double w, float scale) {
        bind(BEAM, 0xFFFFFF, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (double i = 0; i < w; i += 64 * scale) {
            double n = Math.min(64 * scale, w - i);
            quad(r, x + i, y, n, 16 * scale, 0, 0, n / scale, 16, 64, 16);
        }
        t.draw();
        unbind();
    }

    /** Bell rope used as a divider. */
    public static void rule(double cx, double y, double w, float alpha) {
        double h = clamp((float) w / 16, 4, 8);
        sprite(RULE, 128, 8, 0, 0, 128, 8, cx - w / 2, y, w, h, 0xFFFFFF, alpha);
    }

    /** A hanging rope, two strands wide. */
    public static void rope(double x, double y, double h) {
        rect(x - 1, y, 1, h, 0xFFB79C6E);
        rect(x, y, 1, h, 0xFF6E5836);
        for (double i = 0; i < h; i += 3) rect(x - 1, y + i, 1, Math.min(1, h - i), 0xFF6E5836);
    }

    /** A bell hung by its crown at (x, y), angles in radians. A second patron makes it a chord and shares the field. */
    public static void bell(double x, double y, float scale, float angle, float clapper, Patron a, Patron b, boolean lit) {
        int tint = lit ? 0xFFFFFF : 0xB4B8B0;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1f);
        GlStateManager.pushMatrix();
        GlStateManager.rotate((float) Math.toDegrees(clapper), 0f, 0f, 1f);
        sprite(CLAPPER, 64, 64, 0, 0, 64, 64, -32, -3, 64, 64, tint, 1);
        GlStateManager.popMatrix();
        GlStateManager.rotate((float) Math.toDegrees(angle), 0f, 0f, 1f);
        sprite(BELL, 64, 64, 0, 0, 64, 64, -32, -3, 64, 64, tint, 1);
        if (b != null) {
            castCrest(a, -11, 25, 11, lit);
            castCrest(b, 0, 25, 11, lit);
        } else if (a != null) castCrest(a, -8, 23, 16, lit);
        GlStateManager.popMatrix();
    }

    private static void castCrest(Patron p, double x, double y, double size, boolean lit) {
        crest(p, x + 1, y + 1, size, BRONZE_DARK, .8f);
        crest(p, x, y, size, lit ? p.color : mix(p.color, BRONZE_DARK, .2f), 1);
    }

    public static void crest(Patron p, double x, double y, double size, int rgb, float alpha) {
        sprite(CRESTS, 96, 16, p.ordinal() * 16, 0, 16, 16, x, y, size, size, rgb, alpha);
    }

    public static void roomMark(RoomType t, double x, double y, double size, int rgb) {
        sprite(ROOMS, 132, 12, t.ordinal() * 12, 0, 12, 12, x, y, size, size, rgb, 1);
    }

    /** The altar bell, 0 broken to 4 whole, hung at (x, y). */
    public static void greatBell(int stage, double x, double y, float scale, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate((float) Math.toDegrees(angle), 0f, 0f, 1f);
        GlStateManager.scale(scale, scale, 1f);
        sprite(GREAT[Math.max(0, Math.min(4, stage))], 96, 96, 0, 0, 96, 96, -48, -3, 96, 96, 0xFFFFFF, 1);
        GlStateManager.popMatrix();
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

    // ---- cast letters

    private static int[] castWidths() {
        if (castWidths != null) return castWidths;
        int[] w = new int[CAST.length()];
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
            Riftfall.LOG.warn("No cast letters, using the normal font for titles");
        } catch (RuntimeException e) {
            Riftfall.LOG.warn("Unreadable cast letters, using the normal font for titles", e);
            Arrays.fill(w, 0);
        }
        return castWidths = w;
    }

    private static float castWidth(char c, int[] widths) {
        if (c == ' ') return 6;
        int i = CAST.indexOf(c);
        return i >= 0 && widths[i] > 0 ? widths[i] + 1 : font().getCharWidth(c) * 1.6f + 1;
    }

    public static float titleWidth(String s, float scale) {
        int[] widths = castWidths();
        String up = s.toUpperCase(Locale.ENGLISH);
        float w = 0;
        for (int i = 0; i < up.length(); i++) w += castWidth(up.charAt(i), widths);
        return Math.max(0, w - 1) * scale;
    }

    /** Raised bell capitals, 16 pixels tall at scale 1. Anything not on the sheet uses the normal font. */
    public static void title(String s, float cx, float y, float scale, int rgb, float alpha) {
        if (alpha < .03f || s.isEmpty()) return;
        int[] widths = castWidths();
        String up = s.toUpperCase(Locale.ENGLISH);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx - titleWidth(s, scale) / 2, y, 0);
        GlStateManager.scale(scale, scale, 1f);
        castRow(up, widths, 1, SOOT, alpha * .8f);
        castRow(up, widths, 0, rgb, alpha);
        float x = 0;
        for (int i = 0; i < up.length(); i++) {
            char c = up.charAt(i);
            int g = CAST.indexOf(c);
            if (c != ' ' && (g < 0 || widths[g] == 0)) text(String.valueOf(c), x, 2, 1.6f, rgb, alpha);
            x += castWidth(c, widths);
        }
        GlStateManager.popMatrix();
    }

    private static void castRow(String up, int[] widths, float offset, int rgb, float alpha) {
        bind(TITLE, rgb, alpha);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        float x = offset;
        for (int i = 0; i < up.length(); i++) {
            char c = up.charAt(i);
            int g = CAST.indexOf(c);
            if (g >= 0 && widths[g] > 0) quad(r, x, offset, widths[g], 16, g % 16 * 16, g / 16 * 16, widths[g], 16, 256, 64);
            x += castWidth(c, widths);
        }
        t.draw();
        unbind();
    }

    /** Cast title shrunk to fit. */
    public static void titleFit(String s, float cx, float y, float maxWidth, float wanted, int rgb, float alpha) {
        float w = titleWidth(s, wanted), k = w > maxWidth ? wanted * maxWidth / w : wanted;
        title(s, cx, y + (wanted - k) * 8, k, rgb, alpha);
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
            tipBody = new Rich(raw.subList(1, raw.size()), 170, 1f);
            tipWidth = 0;
            for (String s : tipHead) tipWidth = Math.max(tipWidth, font().getStringWidth(s));
            for (int i = 1; i < raw.size(); i++) tipWidth = Math.max(tipWidth, Math.min(170, font().getStringWidth(raw.get(i))));
        }
        float w = tipWidth, h = tipHead.size() * 10 + tipBody.height(1f) + 9, x = mx + 10, y = my - 6;
        if (x + w + 10 > right) x = mx - w - 18;
        x = Math.max(left + 2, x);
        y = Math.max(top + 2, Math.min(y, bottom - h - 2));
        rect(x - 1, y - 1, w + 12, h + 2, 0xFF000000 | BRONZE);
        rect(x, y, w + 10, h, 0xFF000000 | SLATE);
        rect(x, y, w + 10, tipHead.size() * 10 + 4, 0xFF000000 | SOOT);
        for (int i = 0; i < tipHead.size(); i++) text(tipHead.get(i), x + 5, y + 3 + i * 10, titleColor);
        tipBody.draw(x + 5, y + tipHead.size() * 10 + 7, 1f, TALLOW, false, 99);
    }

    /** How far up its levels something is: cast studs for those held, one still hot if it is on offer. */
    public static void levels(float x, float y, int held, int offered, int max) {
        for (int i = 0; i < max; i++, x += 7) {
            boolean hot = i >= held && i < offered;
            rect(x, y, 6, 4, 0xFF000000 | SOOT);
            rect(x + 1, y + 1, 4, 2, 0xFF000000 | (i < held ? BRONZE_LIGHT : hot ? mix(BRONZE_LIGHT, 0xFFF3C4, pulse(30)) : STONE));
        }
    }

    /** A price: the coin, then the number. Centred on cx. Anything that is not a price is written as it stands. */
    public static void cost(String s, float cx, float y, float scale, int rgb) {
        if (!s.endsWith(" gold")) {
            centered(s, cx, y, scale, rgb, 1f);
            return;
        }
        String n = s.substring(0, s.length() - 5);
        float size = 10 * scale, x = cx - (width(n, scale) + size + 2) / 2;
        Icons.named("hud/gold", x, y - scale, size);
        text(n, x + size + 2, y, scale, rgb, 1f);
    }

    // ---- items and sound

    public static void item(ItemStack s, float x, float y, float scale) {
        if (s == null) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        RenderHelper.enableGUIStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(s, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        begin();
    }

    public static void click(float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), pitch));
    }

    /** One of the mod's own sounds, heard at the player. */
    public static void ring(String name, float volume, float pitch) {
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
