package com.riftfall.core;

import java.util.EnumMap;
import java.util.Map;

/** A unique passive item. Relics do not level; many trade a cost for their power. */
public final class Relic {
    public final String id;
    public final String name;
    public final Rarity rarity;
    public final String text;
    /** Registry name of the vanilla item used as its picture. */
    public final String icon;
    private final Map<Stat, Float> stats = new EnumMap<Stat, Float>(Stat.class);

    Relic(String id, String name, Rarity rarity, String icon, String text) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.icon = icon;
        this.text = text;
    }

    Relic stat(Stat s, double v) {
        stats.put(s, (float) v);
        return this;
    }

    public float statBonus(Stat s) {
        Float f = stats.get(s);
        return f == null ? 0f : f;
    }
}
