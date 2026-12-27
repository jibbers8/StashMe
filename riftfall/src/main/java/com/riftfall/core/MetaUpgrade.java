package com.riftfall.core;

/** Permanent upgrades cast back onto the great bell. Deliberately modest: they smooth early runs, not replace skill. */
public enum MetaUpgrade {
    HARDENED("Sound Bow", 5, 30, 25, Stat.MAX_HEALTH, 2f, "+2 max health"),
    SHARPENED("Heavier Clapper", 5, 30, 25, Stat.DAMAGE, .04f, "+4% damage"),
    FLEET("Greased Gudgeons", 3, 40, 30, Stat.MOVE_SPEED, .03f, "+3% move speed"),
    GUARDED("Ash Stay", 4, 40, 30, Stat.ARMOR, .02f, "+2% armor"),
    PROSPECTOR("Church Rate", 3, 35, 25, Stat.GOLD, .1f, "+10% gold"),
    FORTUNATE("True Pitch", 4, 60, 45, Stat.LUCK, .1f, "+10% luck: rarer boons, relics and weapons"),
    CLOCKWORK("Spliced Rope", 3, 60, 50, Stat.COOLDOWN, .05f, "Skills recover 5% faster"),
    MENDER("Vivos Voco", 3, 50, 40, Stat.ROOM_HEAL, .02f, "Clearing a room heals 2% of max health"),
    SECOND_WIND("Second Casting", 2, 120, 180, null, 1f, "+1 return from death each run, at half health"),
    HEAD_START("Burial Club", 3, 70, 60, null, 40f, "Start with 40 more gold"),
    REROLL("Call a Bob", 3, 80, 60, null, 1f, "+1 change of boons offered, each floor"),
    HEIRLOOM("Left in a Will", 1, 250, 0, null, 1f, "Choose a relic before you go down"),
    ARSENAL("Vestry Cupboard", 2, 100, 120, null, 1f, "Your starting weapon is +1 level");

    public final String label;
    public final int maxLevel;
    public final int baseCost;
    public final int costStep;
    public final Stat stat;
    public final float amount;
    public final String text;

    MetaUpgrade(String label, int maxLevel, int baseCost, int costStep, Stat stat, float amount, String text) {
        this.label = label;
        this.maxLevel = maxLevel;
        this.baseCost = baseCost;
        this.costStep = costStep;
        this.stat = stat;
        this.amount = amount;
        this.text = text;
    }

    public int cost(int currentLevel) {
        return currentLevel >= maxLevel ? -1 : baseCost + costStep * currentLevel;
    }
}
