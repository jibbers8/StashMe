package com.riftfall.core;

/** Permanent upgrades bought in the Sanctum. Deliberately modest: they smooth early runs, not replace skill. */
public enum MetaUpgrade {
    HARDENED("Hardened", 5, 30, 25, Stat.MAX_HEALTH, 2f, "+2 max health", "golden_apple"),
    SHARPENED("Sharpened", 5, 30, 25, Stat.DAMAGE, .04f, "+4% damage", "iron_sword"),
    FLEET("Fleet-Footed", 3, 40, 30, Stat.MOVE_SPEED, .03f, "+3% move speed", "feather"),
    GUARDED("Guarded", 4, 40, 30, Stat.ARMOR, .02f, "+2% armor", "iron_chestplate"),
    PROSPECTOR("Prospector", 3, 35, 25, Stat.GOLD, .1f, "+10% gold", "gold_nugget"),
    FORTUNATE("Fortunate", 4, 60, 45, Stat.LUCK, .1f, "+10% luck", "emerald"),
    CLOCKWORK("Clockwork", 3, 60, 50, Stat.COOLDOWN, .05f, "+5% cooldown recovery", "clock"),
    MENDER("Mender", 3, 50, 40, Stat.ROOM_HEAL, .02f, "Heal 2% more on room clear", "ghast_tear"),
    SECOND_WIND("Second Wind", 2, 120, 180, null, 1f, "+1 revive each run", "ender_eye"),
    HEAD_START("Head Start", 3, 70, 60, null, 40f, "Start with 40 more gold", "gold_ingot"),
    REROLL("Loaded Dice", 3, 80, 60, null, 1f, "+1 boon reroll per floor", "bone"),
    HEIRLOOM("Heirloom", 1, 250, 0, null, 1f, "Choose a starting relic", "chest"),
    ARSENAL("Arsenal", 2, 100, 120, null, 1f, "Your starting weapon is +1 level", "anvil");

    public final String label;
    public final int maxLevel;
    public final int baseCost;
    public final int costStep;
    public final Stat stat;
    public final float amount;
    public final String text;
    public final String icon;

    MetaUpgrade(String label, int maxLevel, int baseCost, int costStep, Stat stat, float amount, String text, String icon) {
        this.label = label;
        this.maxLevel = maxLevel;
        this.baseCost = baseCost;
        this.costStep = costStep;
        this.stat = stat;
        this.amount = amount;
        this.text = text;
        this.icon = icon;
    }

    public int cost(int currentLevel) {
        return currentLevel >= maxLevel ? -1 : baseCost + costStep * currentLevel;
    }
}
