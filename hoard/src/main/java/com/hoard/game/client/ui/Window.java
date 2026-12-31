package com.hoard.game.client.ui;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Pic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.lang.ref.WeakReference;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The glass itself. Small pictures share one texture, so a whole screen of letters and icons goes to the card in one or two pieces; big
 * ones have their own. Call {@link #begin()} before drawing and {@link #end()} after.
 */
public final class Window extends Canvas {
    private static final int SIZE = 1024;

    /** Where a picture is on the card. */
    private static final class Place {
        int texture, x, y, turn, across, down;
    }

    private static final class Own {
        final WeakReference<Pic> pic;
        final int texture;

        Own(Pic p, int texture) {
            pic = new WeakReference<Pic>(p);
            this.texture = texture;
        }
    }

    public static final Window GLASS = new Window();
    private final List<Own> own = new ArrayList<Own>();
    private final List<float[]> cuts = new ArrayList<float[]>();
    private int shared, atX, atY, row, bound = -1;
    private float grain = 1;
    private boolean drawing;

    private Window() {
    }

    @Override
    public float grain() {
        return grain;
    }

    /** Sets up to draw over whatever is there, in the pixels of the present size of things. */
    public Window begin() {
        ScaledResolution s = new ScaledResolution(Minecraft.getMinecraft());
        wide = s.getScaledWidth();
        high = s.getScaledHeight();
        grain = s.getScaleFactor();
        // Said twice, because Minecraft only passes on what it believes to be a change, and it is not always right about that.
        GlStateManager.enableLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.enableDepth();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableCull();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableTexture2D();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 771);
        GlStateManager.color(1, 1, 1, 1);
        bound = -1;
        return this;
    }

    public void end() {
        flush();
        while (!cuts.isEmpty()) unclip();
        GlStateManager.bindTexture(0);
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
        for (Iterator<Own> i = own.iterator(); i.hasNext(); ) {
            Own o = i.next();
            if (o.pic.get() != null) continue;
            GlStateManager.deleteTexture(o.texture);
            i.remove();
        }
    }

    private void flush() {
        if (drawing) Tessellator.getInstance().draw();
        drawing = false;
    }

    @Override
    protected void put(Pic p, float x, float y, float w, float h, int u, int v, int uw, int vh, int colour) {
        Place t = place(p);
        if (t.texture != bound) {
            flush();
            GlStateManager.bindTexture(t.texture);
            bound = t.texture;
        }
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        if (!drawing) r.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        drawing = true;
        // A hair inside the edge, or the pixel next door shows through where a real pixel falls on the line between two.
        double e = .002, u0 = (t.x + u + e) / t.across, u1 = (t.x + u + uw - e) / t.across, v0 = (t.y + v + e) / t.down, v1 = (t.y + v + vh - e) / t.down;
        int a = colour >>> 24, red = colour >> 16 & 255, green = colour >> 8 & 255, blue = colour & 255;
        r.pos(x, y + h, 0).tex(u0, v1).color(red, green, blue, a).endVertex();
        r.pos(x + w, y + h, 0).tex(u1, v1).color(red, green, blue, a).endVertex();
        r.pos(x + w, y, 0).tex(u1, v0).color(red, green, blue, a).endVertex();
        r.pos(x, y, 0).tex(u0, v0).color(red, green, blue, a).endVertex();
    }

    private Place place(Pic p) {
        Place t = (Place) p.kept;
        if (t != null && t.turn == p.turn) return t;
        flush();
        if (t == null) {
            t = new Place();
            if (p.w > 128 || p.h > 128) {
                t.texture = texture(p.w, p.h);
                t.across = p.w;
                t.down = p.h;
                own.add(new Own(p, t.texture));
            } else {
                if (atX + p.w > SIZE) {
                    atX = 0;
                    atY += row + 1;
                    row = 0;
                }
                if (shared == 0 || atY + p.h > SIZE) {
                    shared = texture(SIZE, SIZE);
                    atX = atY = row = 0;
                }
                t.texture = shared;
                t.x = atX;
                t.y = atY;
                t.across = t.down = SIZE;
                atX += p.w + 1;
                row = Math.max(row, p.h);
            }
            p.kept = t;
        }
        t.turn = p.turn;
        IntBuffer b = BufferUtils.createIntBuffer(p.px.length);
        b.put(p.px).flip();
        GlStateManager.bindTexture(t.texture);
        bound = t.texture;
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, t.x, t.y, p.w, p.h, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, b);
        return t;
    }

    private static int texture(int w, int h) {
        int t = GL11.glGenTextures();
        GlStateManager.bindTexture(t);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer) null);
        return t;
    }

    @Override
    protected void cut(float x, float y, float w, float h) {
        flush();
        float[] c = {x, y, x + w, y + h};
        if (!cuts.isEmpty()) {
            float[] o = cuts.get(cuts.size() - 1);
            c = new float[]{Math.max(c[0], o[0]), Math.max(c[1], o[1]), Math.min(c[2], o[2]), Math.min(c[3], o[3])};
        }
        cuts.add(c);
        scissor();
    }

    @Override
    public void unclip() {
        flush();
        cuts.remove(cuts.size() - 1);
        scissor();
    }

    private void scissor() {
        if (cuts.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        float[] c = cuts.get(cuts.size() - 1);
        int x = Math.round(c[0] * grain), y = Math.round(c[1] * grain), w = Math.max(0, Math.round(c[2] * grain) - x), h = Math.max(0, Math.round(c[3] * grain) - y);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x, Minecraft.getMinecraft().displayHeight - y - h, w, h);
    }
}
