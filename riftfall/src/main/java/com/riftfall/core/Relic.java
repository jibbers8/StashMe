package com.riftfall.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** A unique passive item: a piece of lost property. They do not level; many trade a cost for their power. */
public final class Relic {
    public final String id;
    public final String name;
    public final Rarity rarity;
    public final String text;
    /** What is known about whoever left it behind. Never says what it does. */
    public final String story;
    private final Map<Stat, Float> stats = new EnumMap<Stat, Float>(Stat.class);
    private final Set<Tag> gives = EnumSet.noneOf(Tag.class), wants = EnumSet.noneOf(Tag.class);

    Relic(String id, String name, Rarity rarity, String text, String story) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.text = text;
        this.story = story;
    }

    Relic stat(Stat s, double v) {
        stats.put(s, (float) v);
        return this;
    }

    Relic gives(Tag... t) {
        Collections.addAll(gives, t);
        return this;
    }

    Relic wants(Tag... t) {
        Collections.addAll(wants, t);
        return this;
    }

    public Set<Tag> gives() {
        return gives;
    }

    public Set<Tag> wants() {
        return wants;
    }

    public float statBonus(Stat s) {
        Float f = stats.get(s);
        return f == null ? 0f : f;
    }
}
