package com.riftfall.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * A run-long upgrade. Its magnitude is one number, {@link #value(int)}, and sometimes a second, {@link #second(int)}.
 * Those feed both the stats it grants and any behaviour keyed on {@link #id} in the combat code, so text and effect
 * cannot drift.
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
    private float base2, step2;
    private final String text;
    private final Map<Stat, Float> stats = new EnumMap<Stat, Float>(Stat.class);
    private final Set<Tag> gives = EnumSet.noneOf(Tag.class), wants = EnumSet.noneOf(Tag.class);
    private String[] parts = {};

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

    Boon also(double base, double step) {
        base2 = (float) base;
        step2 = (float) step;
        return this;
    }

    Boon gives(Tag... t) {
        Collections.addAll(gives, t);
        return this;
    }

    /** Does little or nothing without one of these. */
    Boon wants(Tag... t) {
        Collections.addAll(wants, t);
        return this;
    }

    /** For a hybrid that only changes other grafts: one of these has to be there already. */
    Boon parts(String... ids) {
        parts = ids;
        return this;
    }

    public String[] parts() {
        return parts;
    }

    public Set<Tag> gives() {
        return gives;
    }

    public Set<Tag> wants() {
        return wants;
    }

    public float value(int level) {
        return level <= 0 ? 0f : base + step * (level - 1);
    }

    public float second(int level) {
        return level <= 0 ? 0f : base2 + step2 * (level - 1);
    }

    public float statBonus(Stat s, int level) {
        Float f = stats.get(s);
        return f == null || level <= 0 ? 0f : f * value(level);
    }

    public boolean isDuo() {
        return patron2 != null;
    }

    /** {p} is the value as a percentage and {v} the raw value; {q} and {u} are the same for the second one. */
    public String describe(int level) {
        return text.replace("{p}", percent(value(level))).replace("{v}", Stat.trim(value(level)))
                .replace("{q}", percent(second(level))).replace("{u}", Stat.trim(second(level)));
    }

    /** Text for an upgrade offer, showing old and new numbers side by side. */
    public String describeUpgrade(int from) {
        if (from <= 0) return describe(1);
        return text.replace("{p}", change(percent(value(from)), percent(value(from + 1)))).replace("{v}", change(Stat.trim(value(from)), Stat.trim(value(from + 1))))
                .replace("{q}", change(percent(second(from)), percent(second(from + 1)))).replace("{u}", change(Stat.trim(second(from)), Stat.trim(second(from + 1))));
    }

    private static String percent(float v) {
        return Stat.trim(v * 100f) + "%";
    }

    /** No spaces, so a line never breaks between the old number and the new one. */
    private static String change(String a, String b) {
        return a.equals(b) ? a : a + ">" + b;
    }
}
