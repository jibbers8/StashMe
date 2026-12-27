package com.riftfall.core;

/** Every number a build can change. Values are additive; percentages are stored as fractions. */
public enum Stat {
    DAMAGE("Damage", true),
    ABILITY_DAMAGE("Ability Damage", true),
    CRIT_CHANCE("Crit Chance", true),
    CRIT_DAMAGE("Crit Damage", true),
    ATTACK_SPEED("Attack Speed", true),
    MOVE_SPEED("Move Speed", true),
    MAX_HEALTH("Max Health", false),
    ARMOR("Armor", true),
    DODGE("Dodge", true),
    LIFESTEAL("Lifesteal", true),
    HEALING("Healing Received", true),
    COOLDOWN("Cooldown Recovery", true),
    ULT_CHARGE("Ultimate Charge", true),
    AREA("Area Size", true),
    THORNS("Thorns", false),
    BURN_CHANCE("Burn Chance", true),
    BURN_DAMAGE("Burn Damage", true),
    CHILL_CHANCE("Chill Chance", true),
    FREEZE_TIME("Freeze Duration", true),
    CHAIN_CHANCE("Chain Chance", true),
    CHAIN_DAMAGE("Chain Damage", true),
    CHAIN_JUMPS("Chain Jumps", false),
    BLEED_CHANCE("Bleed Chance", true),
    BLEED_DAMAGE("Bleed Damage", true),
    MARK_CHANCE("Hex Chance", true),
    EXECUTE("Execute Threshold", true),
    ELITE_DAMAGE("Elite & Boss Damage", true),
    ROOM_HEAL("Heal on Room Clear", true),
    DASH_CHARGES("Dash Charges", false),
    GOLD("Credit Found", true),
    LUCK("Luck", true);

    public final String label;
    public final boolean percent;

    Stat(String label, boolean percent) {
        this.label = label;
        this.percent = percent;
    }

    public String format(float v) {
        String sign = v >= 0 ? "+" : "-";
        float a = Math.abs(v);
        return percent ? sign + trim(a * 100f) + "% " + label : sign + trim(a) + " " + label;
    }

    public static String trim(float v) {
        float r = Math.round(v * 10f) / 10f;
        return r == Math.floor(r) ? Integer.toString((int) r) : Float.toString(r);
    }
}
