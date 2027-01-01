package com.hoard.game.fight;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

/** One blow, from anybody to anybody. Filled in by whoever strikes, on the server. */
public final class Blow {
    /** What a spell leaves on whoever it hits, for the next blow of a weapon to set off. */
    public enum Prime {
        NONE, BURNING, CHILLED, CHARGED
    }

    public enum Outcome {
        /** Nothing was there to hit, or it could not be hurt just then. */
        MISSED,
        DODGED, PARRIED, GUARDED, HURT, KILLED
    }

    public final Entity from;
    /** Health it takes, poise it takes, and how hard it shoves, in blocks a second. */
    public float harm, poise, shove;
    /** Where it lands, and which way it is going. */
    public Vec3 at, way;
    public Prime prime = Prime.NONE;
    /** What was already on them and went off when this landed. */
    public Prime had = Prime.NONE;
    /** From a weapon in somebody's hand, which sets off what is primed. A blade, an arrow or a bolt, but not a spell or a burn. */
    public boolean melee;
    /** Which mark the one who struck has already seen go off, by its number. */
    public int shown;
    public boolean heavy, critical, reckoning;
    /** Cannot be parried or guarded: one has to be somewhere else. It is shown by a red glint as it starts. */
    public boolean unstoppable;
    /** Which part of the body it touched, by the name of its bone, or "". */
    public String part = "";
    /** What did it, for the sound and for whoever counts: "longsword", "cinder lance", "bite". */
    public String by = "";

    public Blow(Entity from, float harm, float poise, float shove) {
        this.from = from;
        this.harm = harm;
        this.poise = poise;
        this.shove = shove;
    }
}
