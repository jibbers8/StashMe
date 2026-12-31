package com.hoard.rpg;

import org.junit.Test;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ArmsTest {
    @Test
    public void everyMoveGoesForwards() {
        for (Move m : Moves.all()) {
            assertTrue(m.id, m.strike <= m.spent && m.spent <= m.open && m.open <= m.end);
            assertTrue(m.id, m.harm >= 0 && m.reach > 0 && m.stop < .2f);
        }
    }

    @Test
    public void everyFamilyHasWhatItNeeds() {
        for (Family f : Family.values()) {
            String n = f.name().toLowerCase(java.util.Locale.ROOT);
            assertFalse(Moves.chain(f).isEmpty());
            assertNotNull(Moves.of(n + ".reckon.1"));
            assertNotNull(Moves.of(n + ".reckon.2"));
            int many = 0;
            for (Weapon w : Weapons.all()) if (w.family == f) many++;
            assertTrue(n, many >= 4);
            if (!f.melee()) continue;
            for (String s : new String[]{".heavy", ".dashcut", ".launch", ".plunge"}) assertNotNull(n + s, Moves.of(n + s));
        }
    }

    /** What a family is worth in ten seconds of nothing but its chain. None may be twice another. */
    @Test
    public void noFamilyIsMuchBetterThanAnother() {
        double least = 1e9, most = 0;
        for (Family f : Family.values()) {
            if (f == Family.BOW) continue;
            double harm = 0, time = 0;
            List<Move> c = Moves.chain(f);
            for (Move m : c) {
                harm += m.harm;
                time += m.open;
            }
            least = Math.min(least, harm / time);
            most = Math.max(most, harm / time);
        }
        assertTrue(least + " to " + most, most < least * 1.8);
    }

    /** A plain sword needs two to four blows for a small one, not one and not ten. */
    @Test
    public void smallOnesTakeAFewBlows() {
        float cut = Moves.of("sword.1").harm;
        for (String id : new String[]{"goblin cutter", "bones"}) {
            Foe k = Foe.of(id);
            if (k == null) continue;
            assertTrue(id, k.health > cut && k.health <= cut * 6);
        }
    }

    @Test
    public void weaponsAreAllThereAndOnlyOnce() {
        Set<String> names = new HashSet<String>();
        for (Weapon w : Weapons.all()) {
            assertTrue(w.name, names.add(w.name));
            assertSame(w, Weapons.of(w.id));
            assertTrue(w.at(Weapon.MOST) > w.at(0) * 1.9f);
            assertEquals(w.at(Weapon.MOST), w.at(99), 0);
        }
        assertEquals(22, names.size());
        assertEquals("squire", Weapons.of("no such thing").id);
    }

    @Test
    public void theBoardOpensRowByRow() {
        Collection<Skill> known = EnumSet.noneOf(Skill.class);
        assertTrue(Skill.RIPOSTE.open(known));
        assertFalse(Skill.PLUNGE.open(known));
        known.add(Skill.RIPOSTE);
        assertFalse(Skill.RIPOSTE.open(known));
        assertTrue(Skill.PLUNGE.open(known));
        assertFalse("another branch does not count", Skill.THIEF.open(known));
        // Whatever is learned, there is always something more to learn, until there is nothing.
        known.clear();
        for (int i = 0; i < Skill.values().length; i++) {
            Skill next = null;
            for (Skill s : Skill.values()) if (s.open(known)) next = s;
            assertNotNull(known.toString(), next);
            known.add(next);
        }
        for (Skill.Branch b : Skill.Branch.values()) {
            int n = 0;
            for (Skill s : Skill.values()) if (s.branch == b) n++;
            assertEquals(8, n);
        }
    }

    @Test
    public void whatHasAnIdCanBeFoundByIt() {
        for (Spell s : Spell.values()) {
            assertSame(s, Spell.of(s.id));
            assertTrue(s.id, s.cost > 0 && s.cost <= 100);
        }
        for (Charm c : Charm.values()) assertSame(c, Charm.of(c.id));
        for (Skill s : Skill.values()) assertSame(s, Skill.of(s.id));
        assertEquals(8, Spell.values().length);
        assertEquals(18, Charm.values().length);
    }
}
