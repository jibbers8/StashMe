package com.hoard.game.client.ui;

import com.hoard.engine.gl.Quality;
import com.hoard.game.client.Eyes;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.Timer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * Keeps the game answering on a machine that cannot keep up. All of it goes by frames and not by ticks, because ticks are what such a
 * machine runs out of first. {@link Choices#judge} looks after frames that are a little slow; this looks after those that are hopeless.
 */
public final class Spare {
    /** Three of these running are enough to act on, and one of two seconds counts double; while the country is being built or a curtain is down frames may take longer. */
    private static final float SLOW = .25f, BUILDING = .6f, HOPELESS = .5f;
    /** 0 as it was chosen, 1 the least there is, 2 a picture that stands still, behind the title only. */
    private static int level;
    private static long last;
    private static int run, rest = 1;
    private static float good, wait = 6;
    private static boolean drew;
    /** To see all this at work: how many thousandths each picture is held up, and whether the net is there at all. */
    private static final int HELD_UP = Integer.getInteger("hoard.slow", 0);
    private static final boolean TRIED = System.getProperty("hoard.net") != null;
    private static int texture;
    private static boolean kept, halves;

    private Spare() {
    }

    static void ready() {
        ReflectionHelper.setPrivateValue(Minecraft.class, Minecraft.getMinecraft(), new Clock(), "timer", "field_71428_T");
        MinecraftForge.EVENT_BUS.register(new Spare());
    }

    /**
     * Minecraft's own clock forgets every frame that took more than a second. Where all of them do, no time passes at all: no click is
     * answered and no key, for good. This one makes half a second of them.
     */
    private static final class Clock extends Timer {
        private long then = System.nanoTime();

        Clock() {
            super(20);
        }

        @Override
        public void updateTimer() {
            long now = System.nanoTime();
            float passed = Math.max(0, Math.min(.5f, (now - then) / 1e9f));
            then = now;
            elapsedPartialTicks += passed * timerSpeed * 20;
            elapsedTicks = (int) elapsedPartialTicks;
            elapsedPartialTicks -= elapsedTicks;
            if (elapsedTicks > 10) elapsedTicks = 10;
            renderPartialTicks = elapsedPartialTicks;
        }
    }

    /** Whether slow frames are to be acted on. Not when the game is played by a script, unless that is what it is there to try. */
    static boolean on() {
        return TRIED || System.getProperty("drive.dir") == null && !Boolean.getBoolean("hoard.steady");
    }

    static boolean calm() {
        return level == 0;
    }

    /** Somebody has set something about the picture: that is tried before anything is taken away again. */
    static void again() {
        level = 0;
        kept = false;
        run = 0;
        rest = 3;
        wait = 6;
    }

    /** Has the last word about how much work a picture is. */
    static void dress(Quality q) {
        if (level > 0) q.bare();
    }

    /** The country is about to be drawn. */
    public static void drawing() {
        drew = true;
        if (HELD_UP > 0) try {
            Thread.sleep(HELD_UP);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @SubscribeEvent
    public void frame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        long now = System.nanoTime();
        float took = (now - last) / 1e9f;
        last = now;
        boolean counts = drew && on() && (Display.isActive() || TRIED);
        drew = false;
        Minecraft mc = Minecraft.getMinecraft();
        if (level == 2 && HoardWorld.is(mc.theWorld)) level = 1;
        if (!counts) {
            run = 0;
            return;
        }
        if (rest > 0) {
            // The first after a change is spent on getting ready for it.
            rest--;
            return;
        }
        if (level == 0) Choices.climb(took);
        run = took > (Eyes.built() && !Curtain.down() ? SLOW : BUILDING) ? run + (took > 2 ? 2 : 1) : 0;
        if (run >= 3) {
            run = 0;
            rest = 2;
            good = 0;
            if (level == 0 && !Choices.lower()) level = 1;
            else if (level == 1 && took > HOPELESS && mc.currentScreen instanceof Title) level = 2;
            else if (level > 0) return;
            com.hoard.game.Hoard.LOG.info("a frame takes " + took + " s: sparing " + level + ", drawn at " + Choices.work);
            Glass.small("Drawing more simply, to keep it smooth. Settings can change it back.");
        } else if (level == 1) {
            // It may only have been a bad moment. Each time that turns out wrong we wait twice as long.
            good = took < .045f ? good + took : Math.max(0, good - took * 2);
            if (good < wait) return;
            good = 0;
            wait *= 2;
            level = 0;
            rest = 3;
        }
    }

    // ---- the picture that stands still

    /** Lays down the picture that was kept, if things have come to that, and says whether it did. The two looks side by side are only for the page that asks. */
    static boolean still(boolean both) {
        if (level < 2 || !kept || halves != both) return false;
        Minecraft mc = Minecraft.getMinecraft();
        Halves.lay(texture, 0, mc.displayWidth, mc.displayHeight);
        return true;
    }

    /** What has just been drawn is what will be seen from now on. */
    static void keep(boolean both) {
        if (level < 2) return;
        halves = both;
        Minecraft mc = Minecraft.getMinecraft();
        if (texture == 0) texture = GL11.glGenTextures();
        GlStateManager.bindTexture(texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, 0, 0, mc.displayWidth, mc.displayHeight, 0);
        kept = true;
    }
}
