package com.riftfall.core;

/** interval is the minimum number of ticks between hits on one target, before attack speed. */
public enum WeaponType {
    OATHBLADE("Verger's Blade", Kind.MELEE, 7f, 10, "Balanced and dependable."),
    WORLDSPLITTER("Rood Axe", Kind.MELEE, 10f, 14, "Hits everyone near your target for 50% damage."),
    GALEBOW("Fowling Bow", Kind.BOW, 9f, 6, "Hold to draw. A full draw pierces."),
    TWIN_FANGS("Snuffers", Kind.MELEE, 4.5f, 5, "Very fast. +10% crit chance."),
    CINDER_STAFF("Long Taper", Kind.STAFF, 6f, 9, "Hold use to fire bolts that splash on impact."),
    STORM_MACE("Clapper", Kind.MELEE, 7f, 11, "Arcs hit 40% harder."),
    FROSTBRAND("Cold Iron", Kind.MELEE, 7f, 10, "35% chance to Chill."),
    SOUL_SCYTHE("Churchyard Scythe", Kind.MELEE, 8f, 13, "Wide sweeps. 4% lifesteal."),
    GRAVEHAMMER("Sexton's Maul", Kind.MELEE, 14f, 20, "Slow. Every hit stuns briefly."),
    VOID_REPEATER("Muffled Rod", Kind.STAFF, 3.5f, 4, "Hold use for a stream of bolts that Hex."),
    STARWAND("Vesper Wand", Kind.STAFF, 7f, 12, "Hold use to fire homing stars.");

    public enum Kind { MELEE, BOW, STAFF }

    public final String label;
    public final Kind kind;
    public final float damage;
    public final int interval;
    public final String trait;

    WeaponType(String label, Kind kind, float damage, int interval, String trait) {
        this.label = label;
        this.kind = kind;
        this.damage = damage;
        this.interval = interval;
        this.trait = trait;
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

    public String id() {
        return name().toLowerCase();
    }
}
