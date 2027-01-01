package com.hoard.game.client;

import com.hoard.game.foe.EntityFoe;
import com.hoard.game.hero.Kit;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

/** What the client knows of us: the one place for menus, the HUD and our own hands to ask. The server tells it. */
public final class Mine {
    /** What we carry and know. Read it; ask for changes with {@link #ask}. */
    public static final Kit KIT = new Kit();
    /** 0 to 100, as the server last had them. */
    static float focus, stamina = 100, owed;
    /** Ticks for which the next spell is free. */
    static int free;
    static boolean rabbitGone;
    /** Seconds until each spell may be cast again. */
    static final float[] REST = new float[Spell.values().length];
    /** Whoever we last struck, or have looked at for a moment. */
    static EntityFoe target;

    private Mine() {
    }

    static void listen() {
        com.hoard.game.net.Wire.onClient("kit", t -> KIT.read(t));
        com.hoard.game.net.Wire.onClient("vigour", t -> {
            focus = t.getFloat("f");
            stamina = t.getFloat("s");
            owed = t.getFloat("o");
            free = t.getInteger("free");
            rabbitGone = t.getBoolean("rabbit");
        });
    }

    private static EntityPlayerSP me() {
        return Minecraft.getMinecraft().thePlayer;
    }

    public static float health() {
        return me() == null ? 0 : me().getHealth();
    }

    public static float maxHealth() {
        return me() == null ? 100 : me().getMaxHealth();
    }

    /** Health just lost that can still be won back, for the pale end of the bar. Only with "Hit Back". */
    public static float owed() {
        return KIT.knows(Skill.HITBACK) ? owed : 0;
    }

    /** 0 to 1. */
    public static float focus() {
        return focus / 100;
    }

    public static float stamina() {
        return stamina / 100;
    }

    /** 0 to 1: how rested a spell is. 1 is ready. */
    public static float ready(Spell s) {
        return s == null ? 0 : 1 - REST[s.ordinal()] / s.rest;
    }

    public static boolean canCast(int slot) {
        Spell s = KIT.ready(slot);
        return s != null && REST[s.ordinal()] <= 0 && (focus + .5f >= s.cost || free > 0 || Spells.third(s));
    }

    /** The next spell costs nothing. */
    public static boolean nextFree() {
        return free > 0;
    }

    /** How far a bow is drawn or a heavy blow is held back, 0 to 1. */
    public static float draw() {
        return Fight.I.drawn();
    }

    /** Whoever we are fighting, or null. */
    public static EntityFoe target() {
        return target == null || target.isDead ? null : target;
    }

    /** Seconds we have left on our knees, or -1; how far a friend has pulled us up, 0 to 1, or how far we have pulled up a friend, and who that friend is. */
    public static float kneels() {
        return Fight.I.kneels;
    }

    public static float pulled() {
        return Fight.I.kneels >= 0 ? Fight.I.pulled : Friends.I.pulled();
    }

    public static String puller() {
        return Fight.I.puller;
    }

    /** We have fallen, or there is a friend to be pulled up before anything else. */
    public static boolean busy() {
        return dying() || Friends.I.near();
    }

    public static boolean dying() {
        return Fight.I.dying >= 0;
    }

    /** Seconds since our own weapon last touched anybody. */
    public static float sinceHit() {
        return Feel.now() - Fight.I.hitAt;
    }

    /** Asks the server for a change: see "kit.do" in Fights. */
    public static void ask(String what, String id, int slot, int cost) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("do", what);
        t.setString("id", id);
        t.setInteger("slot", slot);
        t.setInteger("cost", cost);
        com.hoard.game.net.Wire.toServer("kit.do", t);
    }

    static void clear() {
        focus = owed = 0;
        stamina = 100;
        target = null;
        java.util.Arrays.fill(REST, 0);
    }
}
