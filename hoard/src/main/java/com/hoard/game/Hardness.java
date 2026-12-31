package com.hoard.game;

import net.minecraft.nbt.NBTTagCompound;

/** How hard it is meant to be, on the server: the menus say, whenever it is changed and whenever we come in. */
public final class Hardness {
    public static final int SQUIRE = 0, KNIGHT = 1, DRAGON = 2;
    private static volatile int now = KNIGHT;

    private Hardness() {
    }

    public static int now() {
        return now;
    }

    public static void register() {
        com.hoard.game.net.Wire.onServer("hard", (p, t) -> {
            // With friends in, it is as hard as it is for whoever let them in.
            if (com.hoard.game.coop.Near.host(p)) now = Math.max(SQUIRE, Math.min(DRAGON, t.getInteger("n")));
        });
    }

    /** From the client. */
    public static void say(int n) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("n", n);
        com.hoard.game.net.Wire.toServer("hard", t);
    }
}
