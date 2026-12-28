package com.riftfall.core;

/**
 * Plain words for what things do, for somebody who has never seen them. The names are jokes and stay on the cards; anywhere that has to be understood
 * in the middle of a fight uses these instead. Each finishes the sentence that a key begins: "R", "to charge and stun them".
 */
public final class Words {
    private Words() {}

    public static String verb(Ability a) {
        switch (a) {
            case SHIELD_RUSH: return "to charge and stun them";
            case BULWARK: return "to put up a shield";
            case JUDGEMENT: return "to leap and land on them";
            case WHIRLWIND: return "to spin and hit all round";
            case BLOOD_RAGE: return "to pay health for damage";
            case CATACLYSM: return "to split the ground open";
            case VOLLEY: return "to loose a fan of arrows";
            case VAULT: return "to spring back";
            case ARROW_STORM: return "to rain arrows on them";
            case SHADOWSTEP: return "to appear behind one";
            case SMOKE_VEIL: return "to go unseen";
            case DEATH_BLOSSOM: return "to cut everything near you";
            case FIREBALL: return "to throw fire";
            case FLASH_STEP: return "to blink ahead";
            case METEOR: return "to drop fire on them";
            case CHAIN_LIGHTNING: return "to throw lightning";
            case HEALING_TOTEM: return "to set down a healing post";
            case TEMPEST: return "to call down a storm";
            default: return a.label;
        }
    }

    // ---- weapons

    /** Whether the button that does the damage is the right one. */
    public static boolean rightHanded(WeaponType t) {
        return t == WeaponType.GALEBOW;
    }

    /** What the button that does the damage does. */
    public static String attack(WeaponType t) {
        switch (t) {
            case OATHBLADE: return "to cut";
            case WORLDSPLITTER: return "to chop";
            case GALEBOW: return "held, to draw. Let go as it fills";
            case TWIN_FANGS: return "to snip";
            case CINDER_STAFF: return "to puff fire";
            case STORM_MACE: return "to hit, and charge them up";
            case FROSTBRAND: return "to thrust";
            case SOUL_SCYTHE: return "to mow";
            case GRAVEHAMMER: return "to slam";
            case VOID_REPEATER: return "held, to spray";
            case STARWAND: return "held, to call fireflies. Let go to loose them";
            default: return "to hit";
        }
    }

    /** And what the other one is for. */
    public static String other(WeaponType t) {
        switch (t) {
            case OATHBLADE: return "held, to block";
            case WORLDSPLITTER: return "to throw it";
            case GALEBOW: return "to beat them back";
            case TWIN_FANGS: return "to dart through one";
            case CINDER_STAFF: return "to let all the heat out at once";
            case STORM_MACE: return "to set off every charge";
            case FROSTBRAND: return "to break ice out ahead of you";
            case SOUL_SCYTHE: return "to rake them in";
            case GRAVEHAMMER: return "held, then let go, to slam harder";
            case VOID_REPEATER: return "for a cloud that eats shots";
            case STARWAND: return "to fling fireflies all round";
            default: return "for something else";
        }
    }

    /** Whether pressing again as each blow lands is worth anything with this. The rest have no blows to time. */
    public static boolean timed(WeaponType t) {
        return t.kind == WeaponType.Kind.MELEE;
    }

    /** Roughly what holding the button on one enemy does to it, so that a quick weapon can be set against a slow one. */
    public static float perSecond(Weapon w) {
        float a = w.damage();
        switch (w.type) {
            // A clean shot with every draw, all but the first few of a full spray, and five fireflies at a time.
            case GALEBOW: return a * 1.8f * 20 / 21;
            case VOID_REPEATER: return a * 1.15f * 20 / 4;
            case STARWAND: return a * 1.3f * 5 * 20 / 55;
            case CINDER_STAFF: return a * 1.3f * 10 * 20 / 145;
            default:
        }
        float sum = 0;
        for (Blow b : w.type.chain) sum += b.power;
        return a * sum * 20 / w.type.chainTicks();
    }

    // ---- what is behind a door

    /** The second line under a graft's system: what sort it is, by what it does. */
    public static String graft(Patron p) {
        switch (p) {
            case EMBER: return "burn graft";
            case FROST: return "freeze graft";
            case STORM: return "shock graft";
            case BLOOD: return "bleed graft";
            case VOID: return "crit graft";
            default: return "armor graft";
        }
    }

    // ---- what a room pays

    public static final int CREDIT = 45, CREDIT_EACH = 8, VITAMINS = 3;

    /** What winning a room puts in every pocket. */
    public static int credit(int floor) {
        return CREDIT + CREDIT_EACH * floor;
    }

    /** Somebody to blame, with the article it needs. Most of them are things, and some of them are signs, which have none. */
    public static String who(String name) {
        for (String none : new String[]{"The ", "Your ", "Please ", "Matron", "a ", "the ", "your "}) if (name.startsWith(none)) return name;
        return ("AEIOU".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name;
    }

    /** What a person did not survive, for the last screen: "Killed by an Overgrown Out of Order, for 9." */
    public static String killed(String name, float amount) {
        return "Killed by " + who(name) + (amount >= .5f ? ", for " + Math.max(1, Math.round(amount)) : "") + ".";
    }
}
