package com.riftfall.core;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** One player's character within a run: class, boons, relics, skills and weapon, reduced to stats. */
public final class Build {
    /** What everybody has before anything else, now that nobody can buy more. */
    public static final float BASE_HEALTH = 30;
    public final PlayerClass cls;
    private final Map<String, Integer> boons = new LinkedHashMap<String, Integer>();
    private final Set<String> relics = new LinkedHashSet<String>();
    /** What this player has unlocked, or null for everything. */
    private final Set<String> known;
    private final Ability[] skills;
    private Weapon weapon;
    /** Permanent bonuses picked up during the run from rooms and events. */
    private final Map<Stat, Float> extra = new EnumMap<Stat, Float>(Stat.class);

    public Build(PlayerClass cls, Set<String> known) {
        this.cls = cls;
        this.known = known == null ? null : new LinkedHashSet<String>(known);
        skills = cls.abilities.clone();
    }

    /** Level held, not counting the Borrowed Mitre. Zero means not owned. */
    public int level(String boon) {
        Integer l = boons.get(boon);
        return l == null ? 0 : l;
    }

    public float value(String boon) {
        int l = level(boon);
        if (l == 0) return 0f;
        return Boons.get(boon).value(l + (relics.contains("rift_crown") ? 1 : 0));
    }

    /** The boon's second number, where it has one. */
    public float second(String boon) {
        int l = level(boon);
        return l == 0 ? 0f : Boons.get(boon).second(l + (relics.contains("rift_crown") ? 1 : 0));
    }

    public boolean owns(String boon) {
        return boons.containsKey(boon);
    }

    public boolean has(String relic) {
        return relics.contains(relic);
    }

    public void addBoon(String id) {
        Boon b = Boons.get(id);
        if (b == null) throw new IllegalArgumentException("Unknown boon " + id);
        boons.put(id, Math.min(b.maxLevel, level(id) + 1));
    }

    public void setBoon(String id, int level) {
        if (level <= 0) boons.remove(id);
        else if (Boons.get(id) != null) boons.put(id, Math.min(Boons.get(id).maxLevel, level));
    }

    public void addRelic(String id) {
        if (Relics.get(id) == null) throw new IllegalArgumentException("Unknown relic " + id);
        relics.add(id);
    }

    public void removeRelic(String id) {
        relics.remove(id);
    }

    public void addExtra(Stat s, float v) {
        extra.put(s, extra(s) + v);
    }

    public float extra(Stat s) {
        Float f = extra.get(s);
        return f == null ? 0f : f;
    }

    public Map<String, Integer> boons() {
        return Collections.unmodifiableMap(boons);
    }

    public Set<String> relics() {
        return Collections.unmodifiableSet(relics);
    }

    public Weapon weapon() {
        return weapon;
    }

    public void setWeapon(Weapon w) {
        weapon = w;
    }

    public Set<String> known() {
        return known;
    }

    /** Whether this player's city has that graft, relic or weapon in it. */
    public boolean open(String what) {
        return Unlocks.open(known, what);
    }

    public boolean habit(String unlock) {
        return known != null && known.contains(unlock);
    }

    /** In slot order: two skills and the ultimate. */
    public Ability skill(int slot) {
        return skills[slot];
    }

    public void setSkill(Ability a) {
        skills[a.slot] = a;
    }

    public int patronCount(Patron p) {
        int n = 0;
        for (String id : boons.keySet()) {
            Boon b = Boons.get(id);
            if (b.patron == p || b.patron2 == p) n++;
        }
        return n;
    }

    /** How many systems have taken. */
    public int followed() {
        int n = 0;
        for (Patron p : Patron.values()) if (patronCount(p) > 0) n++;
        return n;
    }

    public float stat(Stat s) {
        float v = cls.statBonus(s) + extra(s);
        int crown = relics.contains("rift_crown") ? 1 : 0;
        for (Map.Entry<String, Integer> e : boons.entrySet()) v += Boons.get(e.getKey()).statBonus(s, e.getValue() + crown);
        for (String r : relics) v += Relics.get(r).statBonus(s);
        if (weapon != null) v += weapon.statBonus(s);
        if (s == Stat.DAMAGE && has("hoarders_ring")) v += .03f * relics.size();
        return cap(s, v);
    }

    private static float cap(Stat s, float v) {
        switch (s) {
            case ARMOR: return Math.min(v, .70f);
            case DODGE: return Math.min(v, .45f);
            case EXECUTE: return Math.min(v, .25f);
            case LIFESTEAL: return Math.min(v, .25f);
            case MOVE_SPEED: return Math.min(v, .60f);
            default: return v;
        }
    }

    public float maxHealth() {
        float h = BASE_HEALTH + stat(Stat.MAX_HEALTH);
        if (has("glass_heart")) h /= 2f;
        return Math.max(4f, h);
    }

    /** Cooldown recovery divides rather than subtracts, so stacking it can never reach zero. */
    public int cooldown(Ability a) {
        return Math.round(a.cooldown / (1f + Math.max(0f, stat(Stat.COOLDOWN))));
    }
}
