package com.hoard.game.client.ui;

import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.LWJGLException;
import org.lwjgl.LWJGLUtil;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/**
 * The window we are in: one with a frame, or one without that is as large as the screen. That one looks like the whole screen but is
 * not Minecraft's full screen, so going to another program and back takes no time. On a Mac none of this is touched, nor in any run with
 * -Dhoard.fixed=true.
 */
final class Pane {
    /** LWJGL asks for this whenever it makes a window. */
    private static final String BARE = "org.lwjgl.opengl.Window.undecorated";
    private static final boolean WINDOWS = LWJGLUtil.getPlatform() == LWJGLUtil.PLATFORM_WINDOWS;
    static final boolean OURS = !Boolean.getBoolean("hoard.fixed") && LWJGLUtil.getPlatform() != LWJGLUtil.PLATFORM_MACOSX;
    /** What was asked for, and what there is. */
    private static boolean want = true, bare;
    private static int wide = 854, high = 480, ticks = -1;
    private static KeyBinding key;

    private Pane() {
    }

    /** Minecraft's own key for the full screen goes on being that key, in its options and everywhere; only what it does is ours. */
    static void ready() {
        if (!OURS) return;
        want = !"0".equals(Choices.kept("window"));
        // It never came back the last time it tried: then not again until somebody asks for it.
        if (Choices.kept("window.trying") != null) {
            Hoard.LOG.warn("The game went down while the window was being changed. It stays an ordinary window until the settings say otherwise.");
            want = false;
            Choices.keep("window", "0");
            Choices.keep("window.trying", null);
        }
        Minecraft mc = Minecraft.getMinecraft();
        // Whoever has chosen Minecraft's full screen before ever seeing us keeps it.
        if ((mc.isFullScreen() || mc.gameSettings.fullScreen) && Choices.kept("window") == null) want = false;
        key = mc.gameSettings.keyBindFullscreen;
        mc.gameSettings.keyBindFullscreen = new KeyBinding(key.getKeyDescription(), 0, key.getKeyCategory());
        // However one leaves, by the cross of the window too: if Minecraft was asked to stop, it did not go down.
        Runtime.getRuntime().addShutdownHook(new Thread("Hoard leaves") {
            @Override
            public void run() {
                try {
                    if (!net.minecraftforge.fml.relauncher.ReflectionHelper.<Boolean, Minecraft>getPrivateValue(Minecraft.class, Minecraft.getMinecraft(), "running", "field_71425_J")) done();
                } catch (RuntimeException e) {
                    // Then it is as it was before: careful.
                }
            }
        });
    }

    static boolean asked() {
        return want;
    }

    /** The key that changes it, if it is this one. */
    static boolean key(int code) {
        if (key == null || code == 0 || code != key.getKeyCode()) return false;
        ask(!want);
        return true;
    }

    /** What is written on that key. */
    static String name() {
        String s = key == null || key.getKeyCode() == 0 ? null : net.minecraft.client.settings.GameSettings.getKeyDisplayString(key.getKeyCode());
        return s == null ? "" : s + " does it too.";
    }

    static void ask(boolean borderless) {
        want = borderless;
        Choices.keep("window", want ? "1" : "0");
    }

    /** Once a tick, between two pictures. */
    static void tick() {
        if (!OURS || key == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        // Not under Forge's loading screen, which draws from another thread.
        if (mc.currentScreen == null && mc.theWorld == null) return;
        if (ticks >= 0 && ++ticks == 40) settled();
        if (want == bare || mc.isFullScreen() && !want && ticks < 0 && !bare) return;
        try {
            if (mc.isFullScreen()) mc.toggleFullscreen();
            if (want) open(mc);
            else shut(mc);
        } catch (Throwable e) {
            Hoard.LOG.warn("The window would not be changed. Going back to an ordinary one.", e);
            rescue(mc);
        }
    }

    private static void open(Minecraft mc) throws LWJGLException {
        Rectangle r = screen();
        if (r.width < 640 || r.height < 400) throw new LWJGLException("a screen of " + r.width + " by " + r.height + "?");
        wide = Display.getWidth();
        high = Display.getHeight();
        Choices.keep("window.trying", "yes");
        bare = true;
        ticks = 0;
        // Exactly as large as the screen, some drivers for Windows take it for a full screen after all and hold on to it. One line more, and they do not.
        int h = r.height + (WINDOWS ? 1 : 0);
        System.setProperty(BARE, "true");
        Display.setResizable(false);
        Display.setDisplayMode(new DisplayMode(r.width, h));
        Display.setLocation(r.x, r.y);
        made(mc, r.width, h);
        Hoard.LOG.info("Borderless window, " + r.width + " by " + h + " at " + r.x + " " + r.y);
    }

    private static void shut(Minecraft mc) throws LWJGLException {
        bare = false;
        ticks = 0;
        System.clearProperty(BARE);
        // One that fits, whatever it was before: nobody can take hold of a frame that is off the screen.
        DisplayMode d = Display.getDesktopDisplayMode();
        int w = Math.min(wide, Math.max(640, d.getWidth() - 80)), h = Math.min(high, Math.max(480, d.getHeight() - 120));
        Display.setDisplayMode(new DisplayMode(w, h));
        Display.setResizable(true);
        Display.setLocation(-1, -1);
        made(mc, w, h);
        Hoard.LOG.info("Ordinary window, " + w + " by " + h);
    }

    /** There is a new window: Minecraft has to know how large it is, and it has none of the old one's ways yet. */
    private static void made(Minecraft mc, int w, int h) {
        mc.resize(w, h);
        Display.setVSyncEnabled(mc.gameSettings.enableVsync);
        KeyBinding.unPressAllKeys();
        if (mc.inGameHasFocus) mc.mouseHelper.grabMouseCursor();
        Choices.settle(4);
    }

    /** Leaving in good order within those two seconds is not going down. */
    static void done() {
        if (ticks >= 0 && ticks < 40) Choices.keep("window.trying", null);
    }

    /** Two seconds later: is it there, and as large as it should be? */
    private static void settled() {
        Minecraft mc = Minecraft.getMinecraft();
        if (bare && (!Display.isCreated() || Display.getWidth() < 640 || Display.getHeight() < 400)) {
            Hoard.LOG.warn("The borderless window came out as " + Display.getWidth() + " by " + Display.getHeight());
            rescue(mc);
        }
        Choices.keep("window.trying", null);
    }

    private static void rescue(Minecraft mc) {
        want = bare = false;
        ticks = 0;
        Choices.keep("window", "0");
        System.clearProperty(BARE);
        try {
            Display.setDisplayMode(new DisplayMode(854, 480));
            Display.setResizable(true);
            Display.setLocation(-1, -1);
            made(mc, 854, 480);
        } catch (Throwable e) {
            Hoard.LOG.error("There is no window to go back to", e);
        }
    }

    /** The screen the middle of the window is on. */
    private static Rectangle screen() {
        DisplayMode d = Display.getDesktopDisplayMode();
        Rectangle first = new Rectangle(0, 0, d.getWidth(), d.getHeight());
        if (WINDOWS) try {
            // What Windows says it is to us, should it be enlarging everything on it.
            int w = com.sun.jna.platform.win32.User32.INSTANCE.GetSystemMetrics(0), h = com.sun.jna.platform.win32.User32.INSTANCE.GetSystemMetrics(1);
            if (w > 0 && h > 0) first.setSize(w, h);
        } catch (Throwable e) {
            Hoard.LOG.info("Windows was not asked how large its screen is: " + e);
        }
        int x = Display.getX() + Display.getWidth() / 2, y = Display.getY() + Display.getHeight() / 2;
        if (first.contains(x, y)) return first;
        try {
            for (GraphicsDevice g : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
                Rectangle r = g.getDefaultConfiguration().getBounds();
                if (r.contains(x, y)) return r;
            }
        } catch (Throwable e) {
            Hoard.LOG.info("Only the first screen is known: " + e);
        }
        return first;
    }
}
