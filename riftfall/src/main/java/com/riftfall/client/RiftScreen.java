package com.riftfall.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * A screen laid out once on a fixed canvas and scaled to the window, so nothing can overlap at any GUI scale.
 * Subclasses only ever see canvas coordinates.
 *
 * Whatever the hand is on wakes up: sap comes round its edge and an eye opens in the corner and looks at the hand. Nothing else ever does
 * that, so it can be trusted to say what a click would press.
 */
abstract class RiftScreen extends GuiScreen {
    /** Clicks this soon after opening were probably meant for an enemy. */
    private static final long GUARD_MS = 250;
    /** How long a page takes to come up out of the dark, in ticks. */
    private static final float ENTRANCE = 4;
    static final int FAINT = 0x74827A;

    abstract static class Btn {
        final float x, y, w, h;
        final String label;
        final int color;
        boolean enabled = true, selected;
        /** Heading first. */
        List<String> tip;
        /** 0 asleep, 1 wide awake, and where the hand is from here. */
        float wake;
        private float lookX, lookY;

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
            back();
            float k = Draw.fit(label, w - 8, 1f);
            Draw.centered(label, x + w / 2, y + h / 2 - 4 * k, k, enabled ? Draw.mix(Draw.TALLOW, Draw.BRASS, wake) : FAINT, 1f);
            if (w >= 30) eye(x + w - 7, y + 1);
        }

        /** Copper fills with sap under the hand, and iron stays iron. */
        final void back() {
            if (!enabled) {
                Draw.plateOff(x, y, w, h);
                return;
            }
            Draw.plate(x, y, w, h, wake);
            if (wake > .1f && !selected) Draw.runner(x + 1, y + 1, w - 2, h - 2, age(this) * .012, 9, Draw.argb(0xFFF6D2, wake));
        }

        /** Opens over a corner. Asleep there is nothing to see. */
        final void eye(float cx, float cy) {
            if (!enabled || selected || wake < .15f) return;
            float px = Draw.px(), size = 16 * Math.max(1, (int) (px * 10 / 16 + .5f)) / px;
            Draw.eye(cx, cy, size, Draw.blinks((int) (x + y)) ? .2f : wake, lookX - cx, lookY - cy, false, 1);
        }

        private static float age(Btn b) {
            return Minecraft.getSystemTime() % 1000000 / 50f + b.x * .3f;
        }

        private void stir(boolean hover, float step, float mx, float my) {
            float to = enabled && (hover || selected) ? 1 : 0;
            wake += (to - wake) * Math.min(1, step * (to > wake ? .45f : .22f));
            if (Math.abs(to - wake) < .02f) wake = to;
            lookX = mx;
            lookY = my;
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
            Draw.rect(x + w - 2, y, 2, h, 0xFF000000 | Draw.STONE);
            Draw.rect(x + w - 2, y + (h - len) * scroll / Math.max(1, content - h), 2, len, 0xFF000000 | Draw.BRASS);
        }
    }

    /** How far a framed screen's edge reaches past the canvas. */
    private static final int EDGE = 12;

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
    private float tipX, tipY;
    private boolean tipPlaced;
    /** Button the keyboard is on, or -1. It is only shown once a key has been used, and until the mouse moves. */
    int focus = -1;
    private boolean keys;
    private int hovered = -1, lastX, lastY;
    /** Pages reached from another menu need no guard, and fade in. */
    private final boolean page;

    RiftScreen(int vw, int vh, boolean framed) {
        this(vw, vh, framed, false);
    }

    RiftScreen(int vw, int vh, boolean framed, boolean page) {
        this.page = page;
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

    /** Whatever is behind the canvas, in window coordinates. */
    void backdrop(int mouseX, int mouseY) {
        drawDefaultBackground();
    }

    /** Enter, when the keyboard is not on a button. */
    void enter() {}

    /** Escape. */
    void back() {
        mc.displayGuiScreen(null);
    }

    final void rebuild() {
        List<Btn> old = new ArrayList<Btn>(btns);
        btns.clear();
        layout();
        // Whatever was awake still is, if there is still something there.
        for (Btn b : btns) for (int i = 0; i < old.size(); i++) if (old.get(i).x == b.x && old.get(i).y == b.y) b.wake = old.get(i).wake;
    }

    final void tip(List<String> lines, int color) {
        tip = lines;
        tipColor = color;
    }

    /** The same, but beside a place rather than the mouse. */
    final void tip(List<String> lines, int color, float x, float y) {
        tip(lines, color);
        tipX = x;
        tipY = y;
        tipPlaced = true;
    }

    /** Real pixels to one unit of the canvas. */
    final float scale() {
        return s * factor();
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
        int pad = framed ? EDGE : 2, f = factor();
        float fit = Math.min((float) width / (vw + 2 * pad), (float) height / (vh + 2 * pad));
        // Whole screen pixels keep the font crisp. In a small window the frame may run off the edge, the contents never do.
        if (fit >= 1) s = Math.min(framed ? 3 : 99, (int) (fit * f) / (float) f);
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
        tipPlaced = false;
        if (mouseX != lastX || mouseY != lastY) keys = false;
        lastX = mouseX;
        lastY = mouseY;
        backdrop(mouseX, mouseY);
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.translate(ox, oy, 0);
        GlStateManager.scale(s, s, 1f);
        if (framed) Draw.frame(-EDGE, -EDGE, vw + 2 * EDGE, vh + 2 * EDGE);
        paint(mx, my);
        int on = -1;
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            boolean over = keys ? i == focus : b.over(mx, my);
            // Under the keys there is no hand to look at, so it looks straight out.
            b.stir(over, step, keys ? b.x + b.w - 7 : mx, keys ? b.y + 1 : my);
            b.draw(over);
            if (!over) continue;
            if (b.enabled) on = i;
            if (b.tip == null) continue;
            if (keys) tip(b.tip, b.color, b.x + b.w / 2, b.y);
            else tip(b.tip, b.color);
        }
        if (on != hovered && on >= 0) play("riftfall:blink", .3f, 1f);
        hovered = on;
        paintOver(mx, my);
        if (tip != null) Draw.tooltip(tip, tipColor, tipPlaced ? tipX : mx, tipPlaced ? tipY : my, -ox / s, -oy / s, (width - ox) / s, (height - oy) / s);
        GlStateManager.popMatrix();
        if (page && age() < ENTRANCE) Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, 1 - age() / ENTRANCE));
        Draw.end();
    }

    /** A sound that needs no world to be heard in. */
    static void play(String name, float volume, float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(name), volume, pitch, 0, 0, 0) {
            @Override
            public ISound.AttenuationType getAttenuationType() {
                return ISound.AttenuationType.NONE;
            }
        });
    }

    // ---- keyboard

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        switch (code) {
            case Keyboard.KEY_ESCAPE:
                Draw.click(.8f);
                back();
                break;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER:
            case Keyboard.KEY_SPACE:
                if (guarded()) return;
                if (keys && focus >= 0 && focus < btns.size()) press(btns.get(focus));
                else if (code != Keyboard.KEY_SPACE) enter();
                break;
            case Keyboard.KEY_TAB: step(shift ? -1 : 1); break;
            case Keyboard.KEY_UP: move(0, -1); break;
            case Keyboard.KEY_DOWN: move(0, 1); break;
            case Keyboard.KEY_LEFT: move(-1, 0); break;
            case Keyboard.KEY_RIGHT: move(1, 0); break;
            default:
        }
    }

    private void step(int by) {
        int n = btns.size();
        for (int i = 1; i <= n; i++) {
            int k = ((focus < 0 ? by > 0 ? -1 : 0 : focus) + by * i + 2 * n) % n;
            if (!btns.get(k).enabled) continue;
            focus(k);
            return;
        }
    }

    final void focus(int i) {
        focus = i;
        keys = i >= 0;
    }

    /** Whether a key, rather than the mouse, is what is pointing. */
    final boolean keyed() {
        return keys && focus >= 0;
    }

    /** To the nearest button that way, counting sideways distance double. */
    void move(int dx, int dy) {
        if (focus < 0 || focus >= btns.size() || !keys) {
            if (focus >= 0 && focus < btns.size() && btns.get(focus).enabled) keys = true;
            else step(1);
            return;
        }
        Btn from = btns.get(focus);
        float fx = from.x + from.w / 2, fy = from.y + from.h / 2, near = Float.MAX_VALUE;
        int best = -1;
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            if (i == focus || !b.enabled) continue;
            float x = b.x + b.w / 2 - fx, y = b.y + b.h / 2 - fy, along = x * dx + y * dy;
            if (along < 2) continue;
            // Overlapping rows count as straight ahead, however long the buttons are.
            float gap = dx != 0 ? Math.max(0, Math.max(b.y - (from.y + from.h), from.y - (b.y + b.h))) : Math.max(0, Math.max(b.x - (from.x + from.w), from.x - (b.x + b.w)));
            float d = along + gap * 4 + (dx != 0 ? Math.abs(y) : Math.abs(x)) * .2f;
            if (d < near) {
                near = d;
                best = i;
            }
        }
        if (best >= 0) focus(best);
    }

    private static void press(Btn b) {
        Draw.click(b.enabled ? 1f : .5f);
        if (b.enabled) b.press();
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
            focus = i;
            press(b);
            return;
        }
    }

    final boolean guarded() {
        return !page && Minecraft.getSystemTime() - opened < GUARD_MS;
    }

    /** Whether stopping to read would get somebody killed. With friends the game goes on regardless. */
    static boolean fighting() {
        return ClientState.state != null && ClientState.state.fight;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
