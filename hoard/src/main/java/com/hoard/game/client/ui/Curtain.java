package com.hoard.game.client.ui;

import com.hoard.engine.glass.Inks;

import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;

/** What Minecraft shows while it is busy, which is now the dark and one candle. The dark lifts by itself once there is something to see. */
public final class Curtain extends LoadingScreenRenderer {
    private final Minecraft mc;
    private static float dark;
    private static long fell;
    /** Whether the game knows that we can see. */
    private static boolean told;
    private static long shown;
    private static boolean lit;
    public static String words = "";

    public Curtain(Minecraft mc) {
        super(mc);
        this.mc = mc;
    }

    /** Whose cloth hangs behind the candle this time, and where it stands. They take turns, so that one has seen them all before one has met anybody. */
    private static int whose = -1;

    private static com.hoard.rpg.House house() {
        if (whose < 0) whose = (int) (System.currentTimeMillis() / 1000 % 5);
        return com.hoard.rpg.House.values()[whose % 5];
    }

    /** Down at once. */
    public static void drop() {
        if (dark <= 0) whose = house().ordinal() + 1;
        dark = 1.35f;
        fell = System.nanoTime();
        lit = false;
        told = false;
    }

    /** Up at once, for whoever has a dark of their own. */
    public static void lift() {
        dark = 0;
        up();
    }

    private static void up() {
        if (!told) com.hoard.game.net.Wire.toServer("up", new net.minecraft.nbt.NBTTagCompound());
        told = true;
    }

    /** Whether nothing can be seen for it. */
    public static boolean covers() {
        return dark > .5f;
    }

    public static boolean down() {
        return dark > 0;
    }

    /** Over the world, lifting. */
    static void over(Window w, float step) {
        if (dark <= 0) return;
        // Not before the country is there to be seen; but nor for ever.
        if (dark > 1 && (!com.hoard.game.client.Eyes.shut && !com.hoard.game.client.Eyes.built() || com.hoard.game.client.tale.Ours.TALE.step("road") == 0) && System.nanoTime() - fell < 45e9) {
            // Whoever has to wait longer than a moment sees that something still goes on.
            lit = System.nanoTime() - fell > 2500000000L;
            if (lit) paint(w);
            else w.fill(0, 0, w.wide, w.high, Inks.NIGHT);
            return;
        }
        // A frame that took a second to come does not take a second of the dark away.
        dark -= Math.min(step, .06f) * .8f;
        if (dark <= .35f) up();
        if (lit && dark > 1) {
            // The candle burns down first, and then there is light.
            paint(w);
            w.fill(0, 0, w.wide, w.high, Inks.alpha(Inks.NIGHT, (1.35f - dark) / .35f));
            return;
        }
        w.fill(0, 0, w.wide, w.high, Inks.alpha(Inks.NIGHT, Math.min(1, dark)));
    }

    static void paint(Window w) {
        draw(w, house(), (System.nanoTime() / 1000000L % 1000000L) / 1000f, words);
    }

    /** One candle on the floor of a dark hall, and as much as it shows of what hangs there. */
    static void draw(com.hoard.engine.glass.Canvas w, com.hoard.rpg.House h, float t, String words) {
        com.hoard.rpg.glass.Cloth.waiting(w, h, t, words);
    }

    private void show() {
        long now = System.currentTimeMillis();
        if (now - shown < 60) return;
        shown = now;
        if (OpenGlHelper.isFramebufferEnabled()) mc.getFramebuffer().bindFramebuffer(true);
        GlStateManager.clear(256);
        mc.entityRenderer.setupOverlayRendering();
        Window w = Window.GLASS.begin();
        paint(w);
        w.end();
        if (OpenGlHelper.isFramebufferEnabled()) {
            mc.getFramebuffer().unbindFramebuffer();
            mc.getFramebuffer().framebufferRender(mc.displayWidth, mc.displayHeight);
        }
        mc.updateDisplay();
        drop();
    }

    @Override
    public void resetProgressAndMessage(String s) {
        show();
    }

    @Override
    public void displaySavingString(String s) {
        show();
    }

    @Override
    public void displayLoadingString(String s) {
        show();
    }

    @Override
    public void setLoadingProgress(int n) {
        show();
    }

    @Override
    public void setDoneWorking() {
    }
}
