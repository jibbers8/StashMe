package com.riftfall.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Every enemy, as data. Behaviour lives in {@link MobBrain}, bodies in tools/riftart/mobs.py and movement in the client renderer. */
public enum MobKind {
    // Act 1
    HUSK("Expired Meter", .7f, 1.7f, 24, 4, .25, 1f, 0, 34, Behavior.MELEE),
    BONE_ARCHER("Last Collection", .85f, 2.1f, 18, 5, .23, 1.5f, 0, 30, Behavior.SHOOTER),
    BLASTLING("Free Balloon", .95f, 1.7f, 12, 8, .27, 1.5f, 0, 30, Behavior.BOMBER),
    WEAVER("Table for One", .98f, 1.1f, 18, 3, .31, 1f, 0, 28, Behavior.LEAPER),
    GRAVEKNIGHT("Out of Order", .95f, 2.4f, 36, 6, .20, 2.6f, 0, 36, Behavior.CHARGER),
    CULTIST("Please Wait", .85f, 2.3f, 20, 5, .22, 2.4f, 0, 34, Behavior.CASTER),
    // Act 2
    EMBERLING("Same-Day Courier", .8f, .8f, 12, 3, .34, .6f, 1, 24, Behavior.MELEE),
    ASHEN_GUARD("Overdue Bicycle", .98f, 2f, 30, 5, .24, 2f, 1, 32, Behavior.CHARGER),
    CINDERMAGE("Please Feed Me", .9f, 1.5f, 18, 4, .24, 2f, 1, 30, Behavior.SHOOTER),
    SLAGBOMB("Swollen Battery", .98f, 1.2f, 16, 9, .24, 1.6f, 1, 32, Behavior.BOMBER),
    FORGE_GOLEM("Jungle Gym", 1.25f, 2.6f, 62, 6, .21, 4f, 1, 40, Behavior.SLAMMER),
    FLAMECALLER("Help Desk", .98f, 2f, 26, 5, .21, 3f, 1, 34, Behavior.SUMMONER),
    // Act 3
    VOIDLING("Loose Cover", .85f, .7f, 14, 3, .36, .6f, 2, 24, Behavior.MELEE),
    STALKER("Inspection Hose", .85f, 2f, 24, 5, .28, 2f, 2, 30, Behavior.BLINKER),
    NULL_SEER("Your Replacement", .85f, 2.3f, 18, 4, .24, 2f, 2, 32, Behavior.SHOOTER),
    HERALD("Night Light", .9f, 2.7f, 26, 5, .22, 3f, 2, 34, Behavior.WARDER),
    SENTINEL("Hot and Cold", 1.25f, 1.9f, 66, 6, .22, 4f, 2, 30, Behavior.SLAMMER),
    DREADNOUGHT("Hanging Basket", .98f, 2.2f, 46, 5, .24, 3.2f, 2, 34, Behavior.CHARGER),
    // Specials
    ANCHOR("Loudspeaker", 1.2f, 2f, 50, 4, 0, 0f, -1, 0, Behavior.ANCHOR),
    // Bosses
    GRAVEWARDEN("The Head Chef, still taking orders", 1.4f, 4f, 1450, 3.8f, .24, 0f, -1, 92, Behavior.BOSS),
    FORGEMASTER("The Queen, up and running since the beginning", 1.9f, 4.2f, 1750, 3.2f, .22, 0f, -1, 100, Behavior.BOSS),
    SOVEREIGN("The Caretaker, who has kept your room as you left it", 1.4f, 4.4f, 2300, 3.8f, .26, 0f, -1, 116, Behavior.BOSS),
    GROUNDSKEEPER("The Groundskeeper, who keeps everything short", 1.6f, 4f, 900, 3.4f, .24, 0f, -1, 92, Behavior.BOSS),
    RESIDENTS("The Residents' Association, all in favour", 1.8f, 4f, 1600, 3.6f, .20, 0f, -1, 96, Behavior.BOSS),
    TRAM("The 8:15, running late", 1.8f, 3.6f, 1250, 4f, .26, 0f, -1, 90, Behavior.BOSS),
    SWAN("The Swan, no more than two to a boat", 1.6f, 4.4f, 1750, 3.6f, .24, 0f, -1, 96, Behavior.BOSS),
    MATRON("Matron, who has your measurements", 1.5f, 4.4f, 2050, 4.1f, .24, 0f, -1, 100, Behavior.BOSS),
    PUMP("The Pump, in time with your heart", 2f, 4.6f, 2000, 4.3f, .20, 0f, -1, 104, Behavior.BOSS),
    /** The only one that is meant to be hit, and the only one that has never minded. */
    DUMMY("Line Manager", .8f, 2.1f, 5000, 0, 0, 0f, -1, 0, Behavior.DUMMY);

    /** A family of tactics. What each enemy does with it is in {@link MobBrain}. */
    public enum Behavior { MELEE, SHOOTER, BOMBER, LEAPER, CHARGER, CASTER, SLAMMER, SUMMONER, BLINKER, WARDER, ANCHOR, BOSS, DUMMY }

    public final String label;
    public final float width;
    public final float height;
    public final float health;
    public final float damage;
    public final double speed;
    /** Share of a wave's budget. */
    public final float cost;
    /** Act the enemy belongs to, or -1 when it is only placed by hand. */
    public final int act;
    /** Ticks it takes to grow, drop or climb into the room. It can be hurt from the start and does nothing until the end. */
    public final int arrive;
    public final Behavior behavior;

    MobKind(String label, float width, float height, float health, float damage, double speed, float cost, int act, int arrive, Behavior behavior) {
        this.label = label;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.cost = cost;
        this.act = act;
        this.arrive = arrive;
        this.behavior = behavior;
    }

    /** Name of its model and texture files. */
    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Hangs from a tube or a chain that goes up out of sight. */
    public boolean hangs() {
        return this == NULL_SEER || this == DREADNOUGHT;
    }

    /** Light enough to be batted about. */
    public boolean floats() {
        return this == BLASTLING;
    }

    public boolean boss() {
        return behavior == Behavior.BOSS;
    }

    /** One for each floor. Whoever has not been built yet has somebody standing in. */
    private static final MobKind[] BOSSES = {GROUNDSKEEPER, RESIDENTS, GRAVEWARDEN, TRAM, SWAN, FORGEMASTER, MATRON, PUMP, SOVEREIGN};

    public static MobKind bossOf(int floor) {
        return BOSSES[floor % BOSSES.length];
    }

    static {
        // Fail at startup, not mid-run, if a wave asks for somebody who is not there.
        for (com.riftfall.core.Waves.Recipe r : com.riftfall.core.Waves.all()) {
            float cost = 0;
            for (String k : r.kinds) {
                if (valueOf(k).act != r.act) throw new IllegalStateException(k + " is in the wrong act for " + r.name);
                cost += valueOf(k).cost;
            }
            if (Math.abs(cost - r.cost) > .01f) throw new IllegalStateException(r.name + " costs " + cost);
        }
    }

    /** Can hurt somebody who keeps away from it. */
    public boolean reaches() {
        return behavior == Behavior.SHOOTER || behavior == Behavior.CASTER || behavior == Behavior.CHARGER && this != GRAVEKNIGHT || behavior == Behavior.BLINKER;
    }

    /** easy leaves out everything that takes more than one trick to beat, for the first two rooms anybody sees. */
    public static MobKind pick(Random r, int act, float budget, boolean easy) {
        List<MobKind> pool = new ArrayList<MobKind>();
        for (MobKind k : values()) if (k.act == act && k.cost <= budget && (!easy || k.cost < 2)) pool.add(k);
        if (pool.isEmpty()) return act == 0 ? HUSK : act == 1 ? EMBERLING : VOIDLING;
        return pool.get(r.nextInt(pool.size()));
    }
}
