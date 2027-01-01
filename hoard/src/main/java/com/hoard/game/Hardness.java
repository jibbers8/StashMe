package com.hoard.game;

import net.minecraft.nbt.NBTTagCompound;

/** How hard it is meant to be, on the server: the menus say, whenever it is changed and whenever we come in. */
public final class Hardness {
    public static final int SQUIRE = 0, KNIGHT = 1, DRAGON = 2;
    private static volatile int now = KNIGHT;
    /** What each of those who are here would have it. */
    private static final java.util.Map<String, Integer> SAID = new java.util.HashMap<String, Integer>();

    private Hardness() {
    }

    public static int now() {
        return now;
    }

    public static void register() {
        com.hoard.game.net.Wire.onServer("hard", (p, t) -> {
            SAID.put(p.getName(), Math.max(SQUIRE, Math.min(DRAGON, t.getInteger("n"))));
            // With friends in, it is as hard as it is for whoever let them in.
            if (com.hoard.game.coop.Near.host(p)) next(p);
        });
    }

    /** Whoever let the others in has left, and now it goes by this one. */
    public static void next(net.minecraft.entity.player.EntityPlayerMP p) {
        Integer n = SAID.get(p.getName());
        if (n != null) now = n;
    }

    /** From the client. */
    public static void say(int n) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("n", n);
        com.hoard.game.net.Wire.toServer("hard", t);
    }
}
