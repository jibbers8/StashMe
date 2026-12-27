package com.riftfall.core;

/** Permanent upgrades, each one a graft on the Seedling. Deliberately modest: they smooth early runs, not replace skill. */
public enum MetaUpgrade {
    HARDENED("Thicker Stem", 5, 30, 25, Stat.MAX_HEALTH, 2f, "+2 max health"),
    SHARPENED("First Thorn", 5, 30, 25, Stat.DAMAGE, .04f, "+4% damage"),
    FLEET("Runners", 3, 40, 30, Stat.MOVE_SPEED, .03f, "+3% move speed"),
    GUARDED("Seed Coat", 4, 40, 30, Stat.ARMOR, .02f, "+2% armor"),
    PROSPECTOR("Cash Crop", 3, 35, 25, Stat.GOLD, .1f, "+10% credit"),
    FORTUNATE("Four-Leaf", 4, 60, 45, Stat.LUCK, .1f, "+10% luck: rarer grafts, lost property and weapons"),
    CLOCKWORK("Flower Clock", 3, 60, 50, Stat.COOLDOWN, .05f, "Skills recover 5% faster"),
    MENDER("Aloe", 3, 50, 40, Stat.ROOM_HEAL, .02f, "Clearing a room heals 2% of max health"),
    SECOND_WIND("Spare Bulb", 2, 120, 180, null, 1f, "+1 return from death each shift, at half health"),
    HEAD_START("Seed Money", 3, 70, 60, null, 40f, "Start with 40 more credit"),
    REROLL("Cross-Pollination", 3, 80, 60, null, 1f, "+1 change of grafts offered, each floor"),
    HEIRLOOM("Heirloom Variety", 1, 250, 0, null, 1f, "Choose some lost property before you go down"),
    ARSENAL("Tool Shed", 2, 100, 120, null, 1f, "Your starting weapon is +1 level");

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
