package com.riftfall.run;

import com.riftfall.Riftfall;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What the bigger things that happen sound like, all in one place, so that nothing in the city is ever heard in somebody else's voice. */
public enum Cue {
    DOOR_OPEN(.05f, "lid", 1.3f, .72f, "stem", 1.1f, .7f),
    DOOR_SHUT(.05f, "lid", 1.2f, .5f, "split", .5f, .6f),
    /** Something goes up. */
    BLAST(.06f, "slam", .75f, 1.15f, "gout", .8f, 1),
    /** The ground is hit, and says so. */
    SHOCK(.05f, "slam", .9f, .72f, "stem", .5f, .6f),
    /** Fire that has all come out at once. */
    FLARE(.08f, "gout", .7f, 1.5f),
    FROZE(.08f, "edge_ice", .8f, .8f, "split", .45f, 1.55f),
    SHATTER(.06f, "split", .9f, 1.35f, "edge_ice", .8f, .7f),
    /** A shield giving out. */
    SHELL(.06f, "split", .75f, 1.15f),
    CHAIN(.1f, "zap", .5f, 1.4f),
    THUNDER(.06f, "discharge", .75f, 1.25f),
    THUNK(.15f, "thunk", .5f, 1),
    SPLASH(.06f, "mob.splash", .6f, 1.3f),
    DRINK(.06f, "stem", .4f, 1.5f, "chime", .18f, 1.5f),
    MIRROR(.03f, "clink", .8f, 1.3f),
    BOUGHT(.02f, "coin", .5f, .75f, "grow", .45f, 1.1f),
    FORGED(.04f, "clank", .7f, .7f, "nail", .5f, .9f),
    /** The last of a boss's strength going out of it. */
    FELLED(0, "slam", 1.5f, .7f, "cut", 1.4f, .7f, "boss.rumble", 1.4f, 1.1f),
    /** Half way through one, and it has had enough. */
    CHANGED(0, "slam", 1.4f, .6f, "boss.rumble", 1.6f, 1);

    private final float spread;
    private final Object[] of;

    /** spread is how far the pitch may stray either way, and then name, volume and pitch for everything that is heard at once. */
    Cue(float spread, Object... of) {
        this.spread = spread;
        this.of = of;
    }

    public void at(World w, double x, double y, double z) {
        float k = 1 + (w.rand.nextFloat() * 2 - 1) * spread;
        for (int i = 0; i < of.length; i += 3) w.playSoundEffect(x, y, z, Riftfall.ID + ":" + of[i], ((Number) of[i + 1]).floatValue(), ((Number) of[i + 2]).floatValue() * k);
    }

    public void on(Entity e) {
        at(e.worldObj, e.posX, e.posY + e.height / 2, e.posZ);
    }

    public void at(World w, Vec3 v) {
        at(w, v.xCoord, v.yCoord, v.zCoord);
    }
}
