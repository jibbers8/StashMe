package com.riftfall.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Works out what an offer would do for one particular build, so a card can say so. */
public final class Synergy {
    private Synergy() {}

    /** Everything this build already does, from its class, weapon, boons and relics. */
    public static Set<Tag> has(Build b) {
        Set<Tag> t = EnumSet.of(Tag.DASH, Tag.SKILL, Tag.ULTIMATE, Tag.KILL, Tag.HURT, Tag.HITS, Tag.STILL, Tag.LOW, Tag.GOLD);
        t.addAll(innate(b));
        for (String id : b.boons().keySet()) t.addAll(Boons.get(id).gives());
        for (String id : b.relics()) t.addAll(Relics.get(id).gives());
        return t;
    }

    private static Set<Tag> innate(Build b) {
        Set<Tag> t = EnumSet.noneOf(Tag.class);
        switch (b.cls) {
            case PYROMANCER: t.add(Tag.BURN); break;
            case STORMCALLER: Collections.addAll(t, Tag.LIGHTNING, Tag.HEAL); break;
            case SHADE: Collections.addAll(t, Tag.CRIT, Tag.HEX); break;
            case VANGUARD: Collections.addAll(t, Tag.ARMOR, Tag.SHIELD); break;
            case RANGER: Collections.addAll(t, Tag.CRIT, Tag.CHILL); break;
            default: Collections.addAll(t, Tag.HEAL, Tag.LOW);
        }
        if (b.weapon() == null) return t;
        Object[][] by = {{Stat.BURN_CHANCE, Tag.BURN}, {Stat.CHILL_CHANCE, Tag.CHILL}, {Stat.CHAIN_CHANCE, Tag.LIGHTNING}, {Stat.BLEED_CHANCE, Tag.BLEED},
                {Stat.MARK_CHANCE, Tag.HEX}, {Stat.CRIT_CHANCE, Tag.CRIT}, {Stat.LIFESTEAL, Tag.HEAL}, {Stat.ARMOR, Tag.ARMOR}};
        for (Object[] o : by) if (b.weapon().statBonus((Stat) o[0]) > 0) t.add((Tag) o[1]);
        for (Affix a : b.weapon().affixes) if (a.acts()) t.add(a.tag);
        return t;
    }

    /** Names of what the player already holds that this feeds or is fed by, most specific first. */
    public static List<String> partners(Build b, String self, Set<Tag> gives, Set<Tag> wants) {
        List<String> out = new ArrayList<String>();
        for (String id : b.boons().keySet()) {
            Boon x = Boons.get(id);
            if (!id.equals(self) && (meet(x.gives(), wants) || meet(x.wants(), gives))) out.add(x.name);
        }
        for (String id : b.relics()) {
            Relic x = Relics.get(id);
            if (!id.equals(self) && (meet(x.gives(), wants) || meet(x.wants(), gives))) out.add(x.name);
        }
        Set<Tag> own = innate(b);
        own.retainAll(wants);
        if (!own.isEmpty() && b.weapon() != null) out.add("the " + b.cls.label);
        return out;
    }

    /** What this needs that the build cannot do yet, or null if it works from the start. */
    public static Tag missing(Build b, Set<Tag> wants) {
        Set<Tag> has = has(b);
        for (Tag t : wants) if (!has.contains(t)) return t;
        return null;
    }

    /** The hybrid that taking a graft from this system would open up, or null. */
    public static Boon opens(Build b, Boon taking) {
        if (taking.isDuo() || b.owns(taking.id) || b.patronCount(taking.patron) != 1) return null;
        for (Patron p : Patron.values()) {
            if (p == taking.patron || b.patronCount(p) < 2) continue;
            Boon c = Boons.hybrid(p, taking.patron);
            if (c != null && !b.owns(c.id) && b.open(c.id) && Boons.works(c, b, taking)) return c;
        }
        return null;
    }

    private static boolean meet(Set<Tag> a, Set<Tag> b) {
        for (Tag t : a) if (b.contains(t)) return true;
        return false;
    }
}
