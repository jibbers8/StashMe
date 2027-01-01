package com.hoard.game.fight;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * How fast time goes. In slow time the client's clock is slowed and the server is made to wait between ticks, so that everything slows
 * together and nobody has to know about it.
 */
public final class Pace {
    /** 1 as usual, less is slower. Set by the client each frame. */
    public static volatile float speed = 1;
    /** While filming the server already waits for the client. */
    public static volatile boolean led;

    private Pace() {
    }

    static void keep(MinecraftServer s) {
        float now = speed;
        if (s == null || !s.isSinglePlayer() || s.getCurrentPlayerCount() > 1 || led || now > .97f) return;
        // What is left of this tick, in the game's own time. The stop of a blow is often over long before a whole tick at its pace would be.
        double left = 50;
        long began = System.nanoTime(), last = began;
        try {
            while (last - began < 250000000L && (now = speed) <= .97f && left > 50 * now) {
                Thread.sleep(3);
                long t = System.nanoTime();
                left -= (t - last) / 1e6 * now;
                last = t;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        long wait = (last - began) / 1000000;
        // Or it would think it had fallen behind, and hurry to catch up the moment time runs on.
        try {
            Long t = ReflectionHelper.getPrivateValue(MinecraftServer.class, s, "currentTime", "field_175591_ab");
            ReflectionHelper.setPrivateValue(MinecraftServer.class, s, t + wait, "currentTime", "field_175591_ab");
        } catch (RuntimeException e) {
            speed = 1;
        }
    }
}
