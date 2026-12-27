package com.riftfall.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Every enemy, as data. Behaviour lives in {@link MobBrain}, looks in the client renderer. */
public enum MobKind {
    // Act 1
    HUSK("Drowned Parishioner", Look.ZOMBIE, "zombie/zombie", 0xB8C8A0, .6f, 1.95f, 1f, 18, 4, .25, 1f, 0, Behavior.MELEE),
    BONE_ARCHER("Churchyard Watch", Look.SKELETON, "skeleton/skeleton", 0xFFFFFF, .6f, 1.95f, 1f, 13, 4, .24, 1.5f, 0, Behavior.SHOOTER),
    BLASTLING("Bloat", Look.CREEPER, "creeper/creeper", 0xA8FFA0, .6f, 1.7f, .8f, 12, 9, .29, 1.5f, 0, Behavior.BOMBER),
    WEAVER("Vault Spider", Look.SPIDER, "spider/spider", 0x9FB0C8, 1.2f, .9f, .85f, 13, 3, .31, 1f, 0, Behavior.LEAPER),
    GRAVEKNIGHT("Walking Effigy", Look.ZOMBIE, "zombie/zombie", 0x8894B0, .6f, 1.95f, 1.25f, 34, 7, .23, 2.6f, 0, Behavior.CHARGER),
    CULTIST("Chorister", Look.WITCH, "witch", 0xB090E0, .6f, 1.95f, 1f, 20, 6, .22, 2.4f, 0, Behavior.CASTER),
    // Act 2
    EMBERLING("Clinker", Look.SILVERFISH, "silverfish", 0xFF8A3C, .6f, .5f, 1.8f, 8, 3, .36, .6f, 1, Behavior.MELEE),
    ASHEN_GUARD("Stoker", Look.ZOMBIE, "zombie_pigman", 0xFFB090, .6f, 1.95f, 1.15f, 28, 6, .25, 2f, 1, Behavior.CHARGER),
    CINDERMAGE("Bellows-Wight", Look.BLAZE, "blaze", 0xFFFFFF, .6f, 1.8f, 1f, 18, 4, .24, 2f, 1, Behavior.SHOOTER),
    SLAGBOMB("Bad Pour", Look.CREEPER, "creeper/creeper", 0xFF7040, .6f, 1.7f, .95f, 16, 11, .30, 1.6f, 1, Behavior.BOMBER),
    FORGE_GOLEM("Mould-Man", Look.GOLEM, "iron_golem", 0xFF9A70, 1.3f, 2.7f, .9f, 62, 10, .21, 4f, 1, Behavior.SLAMMER),
    FLAMECALLER("Tapster", Look.WITCH, "witch", 0xFF9060, .6f, 1.95f, 1.05f, 24, 5, .22, 3f, 1, Behavior.SUMMONER),
    // Act 3
    VOIDLING("Deathwatch Beetle", Look.ENDERMITE, "endermite", 0xC080FF, .5f, .4f, 2f, 9, 3, .37, .6f, 2, Behavior.MELEE),
    STALKER("Steeplejack", Look.ENDERMAN, "enderman/enderman", 0xC8A0FF, .6f, 2.8f, .85f, 24, 6, .30, 2f, 2, Behavior.BLINKER),
    NULL_SEER("Dead Ringer", Look.SKELETON, "skeleton/wither_skeleton", 0xB080FF, .6f, 1.95f, 1f, 18, 4, .24, 2f, 2, Behavior.SHOOTER),
    HERALD("Deacon", Look.WITCH, "witch", 0x70E0E0, .6f, 1.95f, 1.15f, 26, 4, .24, 3f, 2, Behavior.WARDER),
    SENTINEL("Gargoyle", Look.GOLEM, "iron_golem", 0x9A80E0, 1.3f, 2.7f, 1f, 66, 11, .22, 4f, 2, Behavior.SLAMMER),
    DREADNOUGHT("Counterweight", Look.SKELETON, "skeleton/wither_skeleton", 0xE0A0C0, .6f, 1.95f, 1.45f, 44, 9, .25, 3.2f, 2, Behavior.CHARGER),
    // Specials
    ANCHOR("Cracked Bell", Look.ANCHOR, null, 0xFFFFFF, 1.2f, 2f, 1f, 38, 0, 0, 0f, -1, Behavior.ANCHOR),
    // Bosses
    GRAVEWARDEN("The Sexton, still keeping the hours", Look.GRAVEWARDEN, null, 0xFFFFFF, 1.4f, 4f, 1f, 420, 8, .24, 0f, -1, Behavior.BOSS),
    FORGEMASTER("The Founder, who poured himself in after it", Look.FORGEMASTER, null, 0xFFFFFF, 1.9f, 4.2f, 1f, 560, 9, .22, 0f, -1, Behavior.BOSS),
    SOVEREIGN("The Tongue, a long time alone", Look.SOVEREIGN, null, 0xFFFFFF, 1.4f, 4.4f, 1f, 720, 9, .26, 0f, -1, Behavior.BOSS);

    public enum Look { ZOMBIE, SKELETON, CREEPER, SPIDER, BLAZE, WITCH, GOLEM, ENDERMAN, ENDERMITE, SILVERFISH, ANCHOR, GRAVEWARDEN, FORGEMASTER, SOVEREIGN }

    public enum Behavior { MELEE, SHOOTER, BOMBER, LEAPER, CHARGER, CASTER, SLAMMER, SUMMONER, BLINKER, WARDER, ANCHOR, BOSS }

    public final String label;
    public final Look look;
    public final String texture;
    public final int tint;
    public final float width;
    public final float height;
    public final float scale;
    public final float health;
    public final float damage;
    public final double speed;
    /** Share of a wave's budget. */
    public final float cost;
    /** Act the enemy belongs to, or -1 when it is only placed by hand. */
    public final int act;
    public final Behavior behavior;

    MobKind(String label, Look look, String texture, int tint, float width, float height, float scale, float health, float damage,
            double speed, float cost, int act, Behavior behavior) {
        this.label = label;
        this.look = look;
        this.texture = texture;
        this.tint = tint;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.cost = cost;
        this.act = act;
        this.behavior = behavior;
    }

    public boolean boss() {
        return behavior == Behavior.BOSS;
    }

    public static MobKind bossOf(int act) {
        return act == 0 ? GRAVEWARDEN : act == 1 ? FORGEMASTER : SOVEREIGN;
    }

    /** The first floor of an act holds back its two most expensive enemies. */
    public static MobKind pick(Random r, int act, float budget, boolean easy) {
        List<MobKind> pool = new ArrayList<MobKind>();
        for (MobKind k : values()) if (k.act == act && k.cost <= budget && (!easy || k.cost < 2.5f)) pool.add(k);
        if (pool.isEmpty()) return act == 0 ? HUSK : act == 1 ? EMBERLING : VOIDLING;
        return pool.get(r.nextInt(pool.size()));
    }
}
