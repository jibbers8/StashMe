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
 * Drawn over everything while the game is between places, so that nobody ever watches a world being made. The city shuts its eye on you,
 * lets the slow thing happen behind it, and opens it again by itself once there is something to look at.
 */
final class Curtain {
    private static final String[] LINES = {
            "This lift is resting. Please admire the walls.",
            "You are going down. The city approves of down.",
            "Every resident is where they are supposed to be. Very few of them chose it.",
            "Please keep your hands to yourself. The walls will do the same.",
            "Your journey is important to us. So are you. Especially your feet.",
            "Lost something? It is being looked after.",
            "Nobody has complained about the food since they were planted.",
            "Stand clear of the doors. They are shy.",
            "If you see something growing, say something encouraging.",
            "The next stop has been moved slightly closer, for your comfort.",
            "Thank you for your patience. It has been collected.",
            "There is no need to run. There has never been any need to run."};
    private static final long FADE = 220, LEAST = 700;
    /** Give up waiting after this long in a world, in case a message never comes. */
    private static final long MOST = 12000;

    private static boolean down;
    private static float shown;
    private static long dropped, arrived, last;
    private static String line = "";
    private static int previous = -1;
    /** Whether it is a run that is being waited for, and whether that was asked for rather than guessed. */
    private static boolean toRun, asked;
    private static GuiScreen from;
    private static Runnable then;
    private static float depth;

    private Curtain() {}

    static boolean isDown() {
        return down;
    }

    /** Whether it is a run that is being waited for. */
    static boolean toRun() {
        return toRun;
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
        if (what != null) {
            then = what;
            asked = run;
        } else if (!down) asked = false;
        if (down) return;
        down = true;
        from = Minecraft.getMinecraft().currentScreen;
        dropped = Minecraft.getSystemTime();
        if (shown <= 0) {
            last = dropped;
            int i;
            do i = new Random().nextInt(LINES.length); while (i == previous);
            line = LINES[previous = i];
            RiftScreen.play("riftfall:lid", .7f, .9f);
        }
    }

    static void lift() {
        if (down && shown > 0) RiftScreen.play("riftfall:lid", .5f, 1.25f);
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
        boolean there = ClientState.state != null && now - arrived > 900 || (!toRun || !asked) && ClientState.inHub() && ClientState.state == null && Menu.now != null && (Staff.dressed(mc) || now - arrived > 6000) || !toRun && !Menu.inHub() && (g != null && g != from || now - arrived > 1500);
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
            if (in < 1) Draw.rect(0, 0, w, h, Draw.argb(0x0F2017, 1 - in));
            float f = r.getScaleFactor(), s = Math.max(1, Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f))) / f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(w / 2, h, 0);
            GlStateManager.scale(s, s, 1);
            Draw.gradient(-w / s, -60, 2 * w / s, 60, Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, .9f), Draw.argb(Draw.SOOT, .9f));
            List<String> l = Draw.wrap(line, 360, 1);
            for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), 0, -26 + i * 10 - (l.size() - 1) * 5, 1, Draw.TALLOW, in);
            GlStateManager.popMatrix();
        } else {
            // Slow to start and quick to finish, the way a blink is. The two rows of teeth pass between each other.
            float px = Math.max(1, Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f) * 1.5f)), s = px / r.getScaleFactor(), k = shown * shown * (3 - 2 * shown), reach = k * (h / 2 + 21 * s);
            Draw.rect(0, 0, w, h, Draw.argb(Draw.SOOT, k * .5f));
            Draw.rect(0, 0, w, Math.max(0, reach - 40 * s), 0xFF0F2017);
            Draw.rect(0, h - Math.max(0, reach - 40 * s), w, Math.max(0, reach - 40 * s), 0xFF0F2017);
            Draw.lid(w, reach, s, false);
            Draw.lid(w, h - reach, s, true);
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
