package com.riftfall.core;

import com.riftfall.core.Blow.Form;

/**
 * Every weapon as numbers. damage is what one plain blow deals; power is what skills and burns are worked out from, kept
 * closer together than damage so a slow weapon does not make a better spellbook. Blows read: form, lands, length, power,
 * reach, width, knock, lift, step, weight.
 */
public enum WeaponType {
    OATHBLADE("Verger's Blade", Kind.MELEE, 7f, 7f, 14, "Two cuts and a thrust. Turns blows aside.",
            "Cut, cut, thrust", "Hold to guard. Catch a blow as you raise it to stagger the attacker.",
            blow(Form.ARC, 4, 10, 1, 3.2, 50, .25, 0, .12, .35), blow(Form.ARC, 4, 10, 1, 3.2, 50, .25, 0, .12, .35),
            blow(Form.LINE, 6, 15, 1.7, 4.1, .55, .5, 0, .4, .6)),
    WORLDSPLITTER("Rood Axe", Kind.MELEE, 12.4f, 9.5f, 18, "Wide, heavy sweeps. Can be thrown, and comes back.",
            "Sweep, sweep, full turn", "Throw it. It cuts on the way out and the way back.",
            blow(Form.ARC, 7, 16, 1, 3.6, 75, .4, 0, .1, .6), blow(Form.ARC, 7, 16, 1, 3.6, 75, .4, 0, .1, .6),
            blow(Form.SPIN, 9, 22, 1.3, 3.8, 0, .7, .1, 0, .75)),
    GALEBOW("Fowling Bow", Kind.BOW, 8.3f, 10f, 12, "Draw and loose. The moment it is full is the moment to let go.",
            "Beat back whatever is in front", "Hold to draw. Loose just as it fills for a clean, piercing shot.",
            blow(Form.ARC, 5, 16, .5, 2.8, 60, 1.1, .15, 0, .4)),
    TWIN_FANGS("Snuffers", Kind.MELEE, 4.2f, 6f, 9, "A pair, very short and very fast. +10% crit chance.",
            "Four quick jabs and a double", "Dart through an enemy, cutting. A kill readies it again.",
            blow(Form.LINE, 2, 5, 1, 2.5, .4, .06, 0, .1, .15), blow(Form.LINE, 2, 5, 1, 2.5, .4, .06, 0, .1, .15),
            blow(Form.LINE, 2, 5, 1, 2.5, .4, .06, 0, .1, .15), blow(Form.LINE, 2, 5, 1, 2.5, .4, .06, 0, .1, .15),
            blow(Form.LINE, 3, 10, 2.2, 2.8, .6, .3, 0, .22, .4)),
    CINDER_STAFF("Long Taper", Kind.STAFF, 6.5f, 7f, 10, "Every shot burns hotter, until the flame gutters.",
            "Throw fire. Each bolt is hotter than the last; overdo it and the candle goes out", "Trim the wick: spend the heat as a gout of flame.",
            blow(Form.SHOT, 3, 9, 1, 0, 0, 0, 0, 0, .2)),
    STORM_MACE("Clapper", Kind.MELEE, 8f, 7f, 14, "Leaves its victims humming. Then ring them. Arcs hit 40% harder.",
            "Swing, swing, upstroke. Each hit leaves a hum", "Ring the ground: everything humming goes off.",
            blow(Form.ARC, 6, 12, 1, 3, 60, .3, 0, .1, .5), blow(Form.ARC, 6, 12, 1, 3, 60, .3, 0, .1, .5),
            blow(Form.ARC, 8, 17, 1.4, 3.2, 40, .15, .55, .15, .7)),
    FROSTBRAND("Cold Iron", Kind.MELEE, 7.5f, 7f, 14, "Long thrusts through everything in line. 35% chance to Chill.",
            "Thrust, thrust, lunge. Goes through a whole line", "Drive the nail: ice breaks the floor ahead of you.",
            blow(Form.LINE, 5, 11, 1, 4.4, .45, .15, 0, .1, .35), blow(Form.LINE, 5, 11, 1, 4.4, .45, .15, 0, .1, .35),
            blow(Form.LINE, 8, 18, 1.6, 5.2, .5, .4, 0, .75, .6)),
    SOUL_SCYTHE("Churchyard Scythe", Kind.MELEE, 10f, 7.5f, 22, "Mows whole rooms. Sharpest at the far edge. 4% lifesteal.",
            "Two great sweeps, then all the way round. The outer edge cuts deeper", "Gather: hook everything ahead and drag it to you.",
            blow(Form.ARC, 9, 18, 1, 4.2, 95, .12, 0, 0, .45), blow(Form.ARC, 9, 18, 1, 4.2, 95, .12, 0, 0, .45),
            blow(Form.SPIN, 12, 26, 1.3, 4.6, 0, .3, 0, 0, .6)),
    GRAVEHAMMER("Sexton's Maul", Kind.MELEE, 20f, 9.5f, 26, "Slow. Breaks the floor ahead and stuns what stood on it.",
            "Slam, upswing, great slam. Stuns", "Hold to lift it high; let go to bring the whole weight down.",
            blow(Form.SLAM, 14, 28, 1, 2.4, 1.9, .3, .2, .1, .9), blow(Form.ARC, 10, 24, .8, 3.2, 55, .5, .6, .1, .75),
            blow(Form.SLAM, 18, 38, 1.7, 2.6, 2.8, .6, .35, .2, 1)),
    VOID_REPEATER("Muffled Rod", Kind.STAFF, 2.4f, 6f, 10, "A low hum that grinds harder the longer it holds. 15% chance to Hex.",
            "Hold a hum on one enemy. It builds while it stays there", "Muffle: a hush that eats enemy shots and Hexes whoever stands in it.",
            blow(Form.BEAT, 1, 4, 1, 14, 0, 0, 0, 0, .05)),
    STARWAND("Vesper Wand", Kind.STAFF, 6f, 7f, 10, "Light up to five stars, then let them all go.",
            "Hold to light stars, let go to loose them. Five fly hardest", "Fling your stars outward and clear a space.",
            blow(Form.STAR, 6, 7, 1, 0, 0, 0, 0, 0, .1));

    public enum Kind { MELEE, BOW, STAFF }

    public final String label;
    public final Kind kind;
    public final float damage;
    public final float power;
    /** Ticks a chain waits for its next blow before starting over. */
    public final int grace;
    public final String trait;
    /** What each mouse button does, in a few words. */
    public final String primary, secondary;
    public final Blow[] chain;

    WeaponType(String label, Kind kind, float damage, float power, int grace, String trait, String primary, String secondary, Blow... chain) {
        this.label = label;
        this.kind = kind;
        this.damage = damage;
        this.power = power;
        this.grace = grace;
        this.trait = trait;
        this.primary = primary;
        this.secondary = secondary;
        this.chain = chain;
    }

    private static Blow blow(Form form, int hit, int length, double power, double reach, double width, double knock, double lift, double step, double weight) {
        return new Blow(form, hit, length, power, reach, width, knock, lift, step, weight);
    }

    public float statBonus(Stat s) {
        switch (this) {
            case TWIN_FANGS: return s == Stat.CRIT_CHANCE ? .10f : 0f;
            case FROSTBRAND: return s == Stat.CHILL_CHANCE ? .35f : 0f;
            case SOUL_SCYTHE: return s == Stat.LIFESTEAL ? .04f : 0f;
            case VOID_REPEATER: return s == Stat.MARK_CHANCE ? .15f : 0f;
            case STORM_MACE: return s == Stat.CHAIN_DAMAGE ? .40f : 0f;
            default: return 0f;
        }
    }

    // ---- the second action

    /** True for the ones that act when the button is let go: guard, draw and the lifted maul. */
    public boolean secondHolds() {
        return this == OATHBLADE || this == GALEBOW || this == GRAVEHAMMER;
    }

    /** Ticks until the second action takes effect, counted from the press, or from letting go if it holds. */
    public int secondHit() {
        switch (this) {
            case WORLDSPLITTER: return 5;
            case GALEBOW:
            case OATHBLADE:
            case TWIN_FANGS: return 1;
            case CINDER_STAFF: return 3;
            case FROSTBRAND: return 9;
            case VOID_REPEATER: return 5;
            case STARWAND: return 4;
            case GRAVEHAMMER: return 5;
            default: return 8;
        }
    }

    public int secondLength() {
        switch (this) {
            case WORLDSPLITTER: return 9;
            case OATHBLADE: return 3;
            case GALEBOW: return 5;
            case TWIN_FANGS: return 9;
            case CINDER_STAFF: return 13;
            case VOID_REPEATER:
            case STARWAND: return 12;
            default: return 19;
        }
    }

    /** Ticks before it can be used again. */
    public int secondCooldown() {
        switch (this) {
            case OATHBLADE: return 9;
            case WORLDSPLITTER: return 30;
            case GALEBOW: return 0;
            case TWIN_FANGS: return 50;
            case CINDER_STAFF: return 16;
            case STORM_MACE: return 60;
            case FROSTBRAND: return 90;
            case SOUL_SCYTHE: return 80;
            case GRAVEHAMMER: return 30;
            case VOID_REPEATER: return 180;
            default: return 24;
        }
    }

    /** Ticks to a full draw, or to the maul at its highest. */
    public int fullAt() {
        return this == GRAVEHAMMER ? 34 : 16;
    }

    /** Ticks for the whole chain, start to start. */
    public int chainTicks() {
        int t = 0;
        for (Blow b : chain) t += b.length;
        return t;
    }

    /**
     * How much of an on-hit chance each hit carries, so that a slow weapon sets fires as often as a quick one. 1 is a hit
     * every ten ticks.
     */
    public float proc() {
        return Math.max(.45f, Math.min(1.8f, chainTicks() / (10f * chain.length)));
    }

    /** Said on the tooltip, from how long a blow takes. */
    public String tempo() {
        if (this == GALEBOW) return "Measured";
        float t = chainTicks() / (float) chain.length;
        return t < 5 ? "Constant" : t < 8 ? "Very quick" : t < 11 ? "Quick" : t < 15 ? "Steady" : t < 20 ? "Heavy" : t < 26 ? "Slow" : "Very slow";
    }

    public String id() {
        return name().toLowerCase();
    }
}
