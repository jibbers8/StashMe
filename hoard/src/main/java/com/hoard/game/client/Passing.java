package com.hoard.game.client;

import com.hoard.game.client.tale.Ours;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;

import com.hoard.rpg.Shops;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

/** The door between what goes on by itself in the country ({@link com.hoard.game.client.roam.Hand}) and the rest of the client. */
public final class Passing {
    /** Whoever can be met by a swing of ours and is not a foe. */
    public interface Struck {
        /** From a to b, this thick, at this moment of the swing. */
        void swung(double[] a, double[] b, double thick);
    }

    public static Struck struck;

    private Passing() {
    }

    // ---- made of dust

    /** Somebody has put a foot into it. */
    public static void ring(double x, double z, float hard) {
        Flying.water(x, z, hard);
    }

    public static void mote(String picture, double x, double y, double z, double vx, double vy, double vz, double size, double grow, int colour, double alpha, double glow, double drop, double drag, double life) {
        Dust.mote(picture, x, y, z, vx, vy, vz, size, grow, colour, alpha, glow, drop, drag, life);
    }

    public static void chip(double x, double y, double z, double vx, double vy, double vz, double size, int colour, double life) {
        Dust.chip(x, y, z, vx, vy, vz, size, colour, 0, life);
    }

    public static void puff(double x, double y, double z, double much) {
        Dust.puff(x, y, z, much, Dust.ground(x, y, z));
    }

    public static void ring(double x, double y, double z, double size, double grow, double life) {
        Fx.mark("ring", x, y, z, size, grow, 0, 0xCFE0E6, .4, .3, life);
    }

    /** Light on whatever is near it, for so long. */
    public static void lamp(double x, double y, double z, int colour, double bright, double reach, double life) {
        Fx.lamp(x, y, z, colour, bright, reach, life);
    }

    public static double off(double much) {
        return Dust.off(much);
    }

    public static void rattle(double much) {
        Feel.rattle((float) much);
    }

    /** The wind and the birds hold their breath for so long. */
    public static void still(double seconds) {
        Air.still((float) seconds);
    }

    /** The sound that belongs to one of the places off the way. */
    public static void aside(String name, boolean on) {
        Air.aside(name, on);
    }

    public static void aside(String name, double x, double y, double z) {
        Air.aside(name, x, y, z);
    }

    /** Whether we have put our weapon away. */
    public static boolean sheathed() {
        return Fight.sheathed();
    }

    /** Whether we have begun to do something to somebody: a blow, a bow, a spell. */
    public static boolean strikes() {
        return Fight.I.move != null || Mine.draw() > 0 || Spells.busy();
    }

    /** Ours into our hands, or away: if nothing is being done with them just now. */
    public static void arms(boolean out) {
        Fight.I.arms(out);
    }

    /** Whatever lives here lies down flat, for so long. */
    public static void hide(double seconds) {
        Life.hide((float) seconds);
    }

    public static void gust() {
        Air.gust();
    }

    /** A few notes, if it is a moment for them. */
    public static boolean cue(String name) {
        return Music.cue(name);
    }

    /** From far off: its own direction, and fainter evenly over so many blocks. */
    public static void far(String name, double x, double y, double z, float volume, double reach) {
        Noises.far(name, x, y, z, volume, (float) reach);
    }

    public static float dt() {
        return Feel.dt;
    }

    // ---- how things stand

    /** Whether our weapon is moving. */
    public static boolean swinging() {
        return Fight.I.move != null;
    }

    /** We have fallen, or there is a friend to be pulled up before anything else. */
    public static boolean busy() {
        return Mine.busy();
    }

    public static boolean fallen() {
        return Fight.I.fallen();
    }

    /** Whether somebody awake who means us harm is this near. */
    public static boolean beset(double within) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            if (!e.isDead && e.knowsUs() && e.health01() > 0 && e.getDistanceToEntity(p) < within) return true;
        }
        return false;
    }

    // ---- our dragon

    /** Something is worth a look over there: it shows us, in its own way. True if it did. */
    public static boolean nose(double x, double z) {
        return Pup.I.nose(x, z);
    }

    /** Lets whoever is asking be ignored for a while. */
    public static void ask(String what, String id) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("do", what);
        t.setString("id", id);
        Wire.toServer("roam", t);
    }

    /** Foes in the place of what we have been looking at: kind, x y z and which way it faces, one after another. */
    public static void rouse(String kind, double x, double y, double z, float yaw, String once) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("do", "rouse");
        // With friends about, several of us may be saying so.
        if (once != null) t.setString("once", once);
        t.setString("id", kind);
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setFloat("yaw", yaw);
        Wire.toServer("roam", t);
    }

    /** Something is about to happen there, or has just begun: whoever walks with us is to see the same. */
    public static void together(String id, double x, double y, double z, float yaw, boolean begun) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("do", "play");
        t.setString("id", id);
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setFloat("yaw", yaw);
        t.setBoolean("begun", begun);
        Wire.toServer("roam", t);
    }

    public static int flasks() {
        return Mine.KIT.flasks;
    }

    public static int ends() {
        return Mine.KIT.ends;
    }

    /** Whether this has been ours since it was on the shelf, or before. */
    public static boolean has(Shops.Ware w) {
        return Shops.had(w, Mine.KIT.weapons.keySet(), Mine.KIT.charms, Mine.KIT.armours) || flag("bought." + w.shop + "." + w.id);
    }

    public static void buy(Shops.Ware w) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("shop", w.shop);
        t.setString("id", w.id);
        Wire.toServer("shop", t);
    }

    /** Whether anybody alive who would hurt us is within so many blocks of there, whether he has seen us or not. */
    public static boolean any(double x, double z, double within) {
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) if (o instanceof EntityFoe && !((EntityFoe) o).isDead && ((EntityFoe) o).health01() > 0 && Math.hypot(((EntityFoe) o).posX - x, ((EntityFoe) o).posZ - z) < within) return true;
        return false;
    }

    public static boolean flag(String name) {
        return Ours.TALE.flag(name);
    }

    /** How far a quest has got. */
    public static int step(String quest) {
        return com.hoard.game.client.tale.Ours.TALE.step(quest);
    }

    static float turned(float a) {
        return MathHelper.wrapAngleTo180_float(a);
    }
}
