package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Pact;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Status;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * The one way to draw a picture of anything in the game. Each is drawn by tools/riftart/icons.py at three sizes, 16, 32
 * and 48 pixels, and the one that lands on whole screen pixels is used. Sizes of 8, 16 and 32 always do; others blur a little.
 *
 * Everything is keyed by a string such as "boon/ember_touch", which is also what the server puts on a choice card.
 * Call between {@link Draw#begin()} and {@link Draw#end()}. x and y are the top left corner.
 */
public final class Icons {
    private static final int COLUMNS = 16;
    private static final int[] SIZES = {16, 32, 48};
    private static final int[] CLEAN = {16, 32, 48, 64, 96, 128, 144, 192, 240, 256};
    private static final ResourceLocation[] SHEETS = {sheet(16), sheet(32), sheet(48)};
    private static final ResourceLocation INDEX = new ResourceLocation(Riftfall.ID, "textures/gui/icons.txt");
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private static final Map<Ability, String> ABILITIES = new EnumMap<Ability, String>(Ability.class);
    private static final Map<Pact, String> PACTS = new EnumMap<Pact, String>(Pact.class);
    private static final Map<Status, String> STATUSES = new EnumMap<Status, String>(Status.class);
    private static final Map<String, String> BOONS = new HashMap<String, String>(), RELICS = new HashMap<String, String>();
    /** The smallest picture of something, to be made into something else, or null if there is none. */
    public static BufferedImage cut(String key) {
        Integer cell = cells().get(key);
        if (cell == null) return null;
        try {
            InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(SHEETS[0]).getInputStream();
            try {
                return ImageIO.read(in).getSubimage(cell % COLUMNS * 18 + 1, cell / COLUMNS * 18 + 1, 16, 16);
            } finally {
                in.close();
            }
        } catch (IOException e) {
            return null;
        }
    }

    /** Cell of each picture, or null until the list has been read. */
    private static Map<String, Integer> cells;
    private static int rows = 1;

    static {
        for (Ability a : Ability.values()) ABILITIES.put(a, "ability/" + low(a));
        for (Pact p : Pact.values()) PACTS.put(p, "pact/" + low(p));
        for (Status s : Status.values()) STATUSES.put(s, "status/" + low(s));
        for (Boon b : Boons.all()) BOONS.put(b.id, "boon/" + b.id);
        for (Relic r : Relics.all()) RELICS.put(r.id, "relic/" + r.id);
    }

    private Icons() {}

    private static ResourceLocation sheet(int n) {
        return new ResourceLocation(Riftfall.ID, "textures/gui/icons_" + n + ".png");
    }

    private static String low(Enum<?> e) {
        return e.name().toLowerCase(Locale.ENGLISH);
    }

    // ---- families

    public static void ability(Ability a, float x, float y, float size) {
        named(ABILITIES.get(a), x, y, size);
    }

    public static void boon(Boon b, float x, float y, float size) {
        named(BOONS.get(b.id), x, y, size);
    }

    public static void relic(Relic r, float x, float y, float size) {
        named(RELICS.get(r.id), x, y, size);
    }

    public static void pact(Pact p, float x, float y, float size) {
        named(PACTS.get(p), x, y, size);
    }

    public static void status(Status s, float x, float y, float size) {
        named(STATUSES.get(s), x, y, size);
    }

    public static String key(Ability a) {
        return ABILITIES.get(a);
    }

    /** Anything on the sheet: the families above, or "hud/..." and "choice/..." ones such as "hud/gold" and "hud/bronze". */
    public static void named(String key, float x, float y, float size) {
        named(key, x, y, size, 0xFFFFFF, 1);
    }

    /** A cut-out in one flat colour, for something not yet found. */
    public static void unknown(String key, float x, float y, float size) {
        named(key, x, y, size, 0x000000, .75f);
    }

    /** The size nearest to the one wanted at which a picture lands on whole pixels, at the player's own GUI scale. */
    public static float snap(float want, float scale) {
        float px = want * scale, best = 16;
        for (int i = 0; i < CLEAN.length; i++) if (Math.abs(CLEAN[i] - px) < Math.abs(best - px)) best = CLEAN[i];
        return best / scale;
    }

    /** The largest size up to a limit at which a picture lands on whole pixels, or the limit itself if none does. */
    static float within(float limit, float scale) {
        float best = 0;
        for (int i = 0; i < CLEAN.length; i++) if (CLEAN[i] <= limit * scale + .1f) best = CLEAN[i] / scale;
        return best == 0 ? limit : best;
    }

    public static boolean exists(String key) {
        return key != null && cells().containsKey(key);
    }

    // ---- drawing

    public static void named(String key, float x, float y, float size, int rgb, float alpha) {
        Integer cell = cells().get(key);
        if (cell == null) return;
        // How many real pixels this will cover, whatever canvas it is being drawn on.
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        float m00 = MATRIX.get(0), m01 = MATRIX.get(1), m30 = MATRIX.get(12), m31 = MATRIX.get(13);
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, MATRIX);
        float k = MATRIX.get(0) * Minecraft.getMinecraft().displayWidth / 2, px = size * m00 * k;
        int pick = pick(px);
        boolean whole = Math.abs(px / SIZES[pick] - Math.round(px / SIZES[pick])) < .02f;
        if (whole && Math.abs(m01) < 1e-4f) {
            // Onto the pixel grid, or half the rows would double up.
            x = (Math.round((m30 + x * m00) * k) / k - m30) / m00;
            y = (Math.round((m31 + y * m00) * k) / k - m31) / m00;
        }

        paint(cell, pick, whole ? GL11.GL_NEAREST : GL11.GL_LINEAR, x, y, size, rgb, alpha);
    }

    /** For something standing in the world, where there is no pixel grid to land on. */
    static void loose(Status s, float x, float y, float size, float alpha) {
        Integer cell = cells().get(STATUSES.get(s));
        if (cell != null) paint(cell, 1, GL11.GL_LINEAR, x, y, size, 0xFFFFFF, alpha);
    }

    /** A relic in somebody's hand, in the middle of wherever this is called. */
    public static void held(Relic r, float size, int rgb) {
        Integer cell = cells().get(RELICS.get(r.id));
        if (cell == null) return;
        paint(cell, 2, GL11.GL_NEAREST, -size / 2, -size / 2, size, rgb, 1);
    }

    private static void paint(int cell, int pick, int filter, float x, float y, float size, int rgb, float alpha) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(SHEETS[pick]);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Draw.clamp(alpha, 0, 1));
        // Cells carry a pixel of empty border on the sheet, so a blurred edge never picks up its neighbour.
        double pitch = SIZES[pick] + 2, w = pitch * COLUMNS, h = pitch * rows;
        double u0 = (cell % COLUMNS * pitch + 1) / w, v0 = (cell / COLUMNS * pitch + 1) / h, u1 = u0 + SIZES[pick] / w, v1 = v0 + SIZES[pick] / h;
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        r.pos(x, y + size, 0).tex(u0, v1).endVertex();
        r.pos(x + size, y + size, 0).tex(u1, v1).endVertex();
        r.pos(x + size, y, 0).tex(u1, v0).endVertex();
        r.pos(x, y, 0).tex(u0, v0).endVertex();
        t.draw();
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static int pick(float px) {
        int[] order = {1, 2, 0};
        for (int i : order) {
            float n = px / SIZES[i];
            if (n > .98f && Math.abs(n - Math.round(n)) < .02f) return i;
        }
        return px <= 16 ? 0 : px <= 32 ? 1 : 2;
    }

    private static Map<String, Integer> cells() {
        if (cells != null) return cells;
        Map<String, Integer> m = new HashMap<String, Integer>();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(INDEX).getInputStream(), "UTF-8"));
            try {
                for (String s; (s = in.readLine()) != null; ) if (!s.isEmpty()) m.put(s, m.size());
            } finally {
                in.close();
            }
        } catch (IOException e) {
            Riftfall.LOG.warn("No list of icons, so none will be drawn", e);
        }
        rows = Math.max(1, (m.size() + COLUMNS - 1) / COLUMNS);
        return cells = m;
    }
}
