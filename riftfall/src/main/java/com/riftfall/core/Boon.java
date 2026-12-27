package com.riftfall.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * A run-long upgrade. Its magnitude is a single number, {@link #value(int)}, which feeds both the stats it
 * grants and any bespoke behaviour keyed on {@link #id} in the combat code, so text and effect cannot drift.
 */
public final class Boon {
    public final String id;
    public final String name;
    public final Patron patron;
    /** Second patron for duo boons, otherwise null. */
    public final Patron patron2;
    public final Rarity rarity;
    public final int maxLevel;
    public final float base;
    public final float step;
    private final String text;
    private final Map<Stat, Float> stats = new EnumMap<Stat, Float>(Stat.class);

    Boon(String id, String name, Patron patron, Patron patron2, Rarity rarity, int maxLevel, float base, float step, String text) {
        this.id = id;
        this.name = name;
        this.patron = patron;
        this.patron2 = patron2;
        this.rarity = rarity;
        this.maxLevel = maxLevel;
        this.base = base;
        this.step = step;
        this.text = text;
    }

    Boon stat(Stat s, float factor) {
        stats.put(s, factor);
        return this;
    }

    public float value(int level) {
        return level <= 0 ? 0f : base + step * (level - 1);
    }

    public float statBonus(Stat s, int level) {
        Float f = stats.get(s);
        return f == null || level <= 0 ? 0f : f * value(level);
    }

    public boolean isDuo() {
        return patron2 != null;
    }

    /** {p} is the value as a percentage, {v} the raw value. */
    public String describe(int level) {
        float v = value(level);
        return text.replace("{p}", Stat.trim(v * 100f) + "%").replace("{v}", Stat.trim(v));
    }

    /** Text for an upgrade offer, showing old and new numbers side by side. */
    public String describeUpgrade(int from) {
        if (from <= 0) return describe(1);
        float a = value(from), b = value(from + 1);
        return text.replace("{p}", Stat.trim(a * 100f) + "% > " + Stat.trim(b * 100f) + "%")
                .replace("{v}", Stat.trim(a) + " > " + Stat.trim(b));
    }
}
