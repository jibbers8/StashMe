package com.riftfall.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * A screen laid out once on a fixed canvas and scaled to the window, so nothing can overlap at any GUI scale.
 * Subclasses only ever see canvas coordinates.
 */
abstract class RiftScreen extends GuiScreen {
    /** Clicks this soon after opening were probably meant for an enemy. */
    private static final long GUARD_MS = 250;
    static final int FAINT = 0x6C7068;

    abstract static class Btn {
        final float x, y, w, h;
        final String label;
        final int color;
        boolean enabled = true, selected;
        /** Heading first. */
        List<String> tip;

        Btn(float x, float y, float w, float h, String label, int color) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.color = color;
        }

        abstract void press();

        boolean over(float mx, float my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }

        void draw(boolean hover) {
            boolean lit = enabled && (hover || selected);
            back(lit);
            float k = Draw.fit(label, w - 8, 1f);
            Draw.centered(label, x + w / 2, y + h / 2 - 4 * k, k, enabled ? lit ? Draw.BRASS : Draw.TALLOW : FAINT, 1f);
        }

        /** Bronze goes bright under the hand, and iron stays iron. */
        final void back(boolean lit) {
            if (enabled) Draw.plate(x, y, w, h, lit);
            else Draw.plateOff(x, y, w, h);
        }
    }

    /** A clipped, scrollable region of the canvas. */
    final class Pane {
        final float x, y, w, h;
        float content, scroll;

        Pane(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean over(float mx, float my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }

        void wheel(int dir) {
            scroll += dir * 22;
        }

        /** Returns the y at which content starts. */
        float open() {
            scroll = Draw.clamp(scroll, 0, Math.max(0, content - h));
            int f = factor();
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor((int) Math.floor((ox + x * s) * f), (int) Math.floor(mc.displayHeight - (oy + (y + h) * s) * f),
                    (int) Math.ceil(w * s * f), (int) Math.ceil(h * s * f));
            return y - scroll;
        }

        void close(float endY) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            content = endY - (y - scroll);
            if (content <= h) return;
            float len = Math.max(12, h * h / content);
            Draw.rect(x + w - 2, y, 2, h, 0xFF000000 | Draw.SOOT);
            Draw.rect(x + w - 2, y + (h - len) * scroll / Math.max(1, content - h), 2, len, 0xFF000000 | Draw.BRONZE_LIGHT);
        }
    }

    /** How far a framed screen's casting reaches past the canvas. */
    private static final int CASTING = 12;

    final int vw, vh;
    private final boolean framed;
    float s = 1, ox, oy;
    final List<Btn> btns = new ArrayList<Btn>();
    private final long opened = Minecraft.getSystemTime();
    private long lastDraw = opened;
    /** Ticks since the previous frame, for easing. */
    float step;
    private List<String> tip;
    private int tipColor;

    RiftScreen(int vw, int vh, boolean framed) {
        this.framed = framed;
        this.vw = vw;
        this.vh = vh;
    }

    /** Fill btns. Runs on open, on resize and after {@link #rebuild()}. */
    abstract void layout();

    abstract void paint(float mx, float my);

    /** Anything that must sit above buttons. */
    void paintOver(float mx, float my) {}

    void wheel(int dir, float mx, float my) {}

    void clicked(float mx, float my, int button) {}

    final void rebuild() {
        btns.clear();
        layout();
    }

    final void tip(List<String> lines, int color) {
        tip = lines;
        tipColor = color;
    }

    final float age() {
        return (Minecraft.getSystemTime() - opened) / 50f;
    }

    private int factor() {
        // width is the display width divided by the GUI scale, rounded up.
        return Math.max(1, Math.round((float) mc.displayWidth / width));
    }

    @Override
    public void initGui() {
        int pad = framed ? CASTING : 2, f = factor();
        float fit = Math.min((float) width / (vw + 2 * pad), (float) height / (vh + 2 * pad));
        // Whole screen pixels keep the font crisp. In a small window the frame may run off the edge, the contents never do.
        if (fit >= 1) s = Math.min(3, (int) (fit * f) / (float) f);
        else s = Math.max(.2f, Math.min(1, Math.min((float) width / vw, (float) height / vh)));
        ox = Math.round((width - vw * s) / 2);
        oy = Math.round((height - vh * s) / 2);
        rebuild();
    }

    @Override
    public final void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        step = Math.min(5, (now - lastDraw) / 50f);
        lastDraw = now;
        float mx = (mouseX - ox) / s, my = (mouseY - oy) / s;
        tip = null;
        drawDefaultBackground();
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.translate(ox, oy, 0);
        GlStateManager.scale(s, s, 1f);
        if (framed) Draw.frame(-CASTING, -CASTING, vw + 2 * CASTING, vh + 2 * CASTING);
        paint(mx, my);
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            boolean over = b.over(mx, my);
            b.draw(over);
            if (over && b.tip != null) tip(b.tip, b.color);
        }
        paintOver(mx, my);
        if (tip != null) Draw.tooltip(tip, tipColor, mx, my, -ox / s, -oy / s, (width - ox) / s, (height - oy) / s);
        GlStateManager.popMatrix();
        Draw.end();
    }

    @Override
    public final void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) return;
        float x = (float) Mouse.getEventX() * width / mc.displayWidth, y = height - (float) Mouse.getEventY() * height / mc.displayHeight - 1;
        wheel(d > 0 ? -1 : 1, (x - ox) / s, (y - oy) / s);
    }

    @Override
    protected final void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (guarded()) return;
        float mx = (mouseX - ox) / s, my = (mouseY - oy) / s;
        clicked(mx, my, button);
        if (button != 0) return;
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            if (!b.over(mx, my)) continue;
            Draw.click(b.enabled ? 1f : .5f);
            if (b.enabled) b.press();
            return;
        }
    }

    final boolean guarded() {
        return Minecraft.getSystemTime() - opened < GUARD_MS;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
