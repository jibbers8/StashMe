package com.riftfall.client;

import com.riftfall.client.stage.Shaft;

import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.server.integrated.IntegratedServer;

import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/**
 * Drawn over everything while the game is between places, so that nobody ever watches a world being made. It comes down,
 * lets the slow thing happen behind it, and goes up by itself once there is something to look at.
 */
final class Curtain {
    private static final String[] LINES = {
            "Mind the third step. It is not there.",
            "The bell fell for eleven days. You will be quicker.",
            "Nobody has complained about the food. Nobody has come back up.",
            "The rope is inspected every hundred years.",
            "If something rings, it has seen you.",
            "Keep your candle on the side you would rather see.",
            "The sexton has asked for the stairs to be swept.",
            "Bronze is heavy. Bring it anyway.",
            "The damp is original.",
            "Four hundred years late for evensong.",
            "Please do not lean on the saints.",
            "What is down there was here first. It says so often."};
    private static final long FADE = 220, LEAST = 700;
    /** Give up waiting after this long in a world, in case a message never comes. */
    private static final long MOST = 12000;

    private static boolean down;
    private static float shown;
    private static long dropped, arrived, last;
    private static String line = "";
    private static int previous = -1;
    private static boolean toRun;
    private static GuiScreen from;
    private static Runnable then;
    private static float depth;

    private Curtain() {}

    static boolean isDown() {
        return down;
    }

    /** Whether nothing behind can be seen. */
    static boolean covers() {
        return shown >= 1;
    }

    /**
     * Comes down, and runs the given thing once nothing can be seen. toRun waits for the run itself to arrive rather than
     * for any screen.
     */
    static void drop(boolean run, Runnable what) {
        toRun = run;
        arrived = 0;
        if (what != null) then = what;
        if (down) return;
        down = true;
        from = Minecraft.getMinecraft().currentScreen;
        dropped = Minecraft.getSystemTime();
        if (shown <= 0) {
            last = dropped;
            int i;
            do i = new Random().nextInt(LINES.length); while (i == previous);
            line = LINES[previous = i];
            RiftScreen.play("riftfall:rope", .5f, .8f);
        }
    }

    static void lift() {
        down = false;
        from = null;
        then = null;
    }

    /** Once a client tick. */
    static void tick(Minecraft mc) {
        if (!down) return;
        if (then != null) {
            if (!covers()) return;
            Runnable r = then;
            then = null;
            from = mc.currentScreen;
            r.run();
            return;
        }
        long now = Minecraft.getSystemTime();
        GuiScreen g = mc.currentScreen;
        if (mc.theWorld == null || mc.thePlayer == null) {
            // Still connecting, unless something else has put itself on the screen: an error, most likely.
            if (g != null && g != from && !Flow.connecting(g) && !mc.isIntegratedServerRunning()) lift();
            return;
        }
        if (arrived == 0) arrived = now;
        if (now - dropped < LEAST) return;
        boolean loading = g instanceof GuiDownloadTerrain || Flow.connecting(g);
        // A friend who is taken down by the party's leader never asked for the curtain, so a run is always an answer.
        boolean there = ClientState.state != null && now - arrived > 900 || !toRun && (g != null && g != from || !Menu.inHub() && now - arrived > 1500);
        if (!loading && there || now - arrived > MOST) lift();
    }

    /** A respawn on the way to another dimension starts the wait again. */
    static void moving() {
        arrived = 0;
    }

    // ---- drawing

    static void frame(Minecraft mc) {
        long now = Minecraft.getSystemTime();
        float dt = Math.min(100, now - last);
        last = now;
        shown = Draw.clamp(shown + (down ? dt : -dt * .7f) / FADE, 0, 1);
        if (shown > 0) paint(mc, dt);
    }

    private static void paint(Minecraft mc, float dt) {
        depth += dt * .0016f;
        mc.entityRenderer.setupOverlayRendering();
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        net.minecraft.client.gui.ScaledResolution r = new net.minecraft.client.gui.ScaledResolution(mc);
        float w = r.getScaledWidth(), h = r.getScaledHeight();
        Draw.begin();
        if (shown >= 1) {
            Draw.rect(0, 0, w, h, 0xFF000000 | Draw.SOOT);
            Shaft.draw((float) mc.displayWidth / mc.displayHeight, depth, depth * 32);
            // Out of the dark, and only once it is fully there: fading a whole scene over another costs a second pass.
            float in = Draw.clamp((Minecraft.getSystemTime() - dropped - FADE) / 350f, 0, 1);
            if (in < 1) Draw.rect(0, 0, w, h, Draw.argb(Draw.SOOT, 1 - in));
            float f = r.getScaleFactor(), s = Math.max(1, Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f))) / f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(w / 2, h, 0);
            GlStateManager.scale(s, s, 1);
            Draw.gradient(-w / s, -60, 2 * w / s, 60, Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, .9f), Draw.argb(Draw.SOOT, .9f));
            List<String> l = Draw.wrap(line, 360, 1);
            for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), 0, -26 + i * 10 - (l.size() - 1) * 5, 1, Draw.TALLOW, in);
            GlStateManager.popMatrix();
        } else {
            Draw.rect(0, 0, w, h, Draw.argb(Draw.SOOT, shown));
        }
        Draw.end();
    }

    /** Stands in for Minecraft's dirt screen, which is what shows while the main loop is blocked by a world starting or stopping. */
    static final class Loader extends LoadingScreenRenderer {
        private final Minecraft mc;

        Loader(Minecraft mc) {
            super(mc);
            this.mc = mc;
        }

        @Override
        public void displaySavingString(String s) {
            if (down) once();
            else super.displaySavingString(s);
        }

        @Override
        public void resetProgressAndMessage(String s) {
            if (down) once();
            else super.resetProgressAndMessage(s);
        }

        /** Called about five times a second while a server starts, so it stays and draws until there is a reason not to. */
        @Override
        public void displayLoadingString(String s) {
            if (!down) {
                super.displayLoadingString(s);
                return;
            }
            IntegratedServer server = mc.getIntegratedServer();
            long until = Minecraft.getSystemTime() + 900;
            do {
                once();
                try {
                    Thread.sleep(12);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            } while (server != null && !server.serverIsInRunLoop() && !server.isServerStopped() && Minecraft.getSystemTime() < until);
        }

        @Override
        public void setLoadingProgress(int n) {
            if (down) once();
            else super.setLoadingProgress(n);
        }

        private void once() {
            shown = 1;
            // Between frames nothing says which buffer is bound or how big it is.
            mc.getFramebuffer().unbindFramebuffer();
            GlStateManager.viewport(0, 0, mc.displayWidth, mc.displayHeight);
            GlStateManager.clearColor(0, 0, 0, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            frame(mc);
            mc.updateDisplay();
        }
    }
}
