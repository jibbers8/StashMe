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
            assertTrue(m.id, m.strike <= m.spent && m.spent <= m.open + 1e-6 && m.open <= m.end);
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

    /** Harm in a second of nothing but clicking. One that is much better at that had better be worse at something else, and by not too much. */
    @Test
    public void noWeaponIsMuchBetterThanAnother() {
        for (Weapon w : Weapons.all()) {
            double harm = 0, time = 0;
            for (Move m : Moves.chain(w)) {
                harm += m.harm * (w.is("threestring") ? 5 : 1);
                time += m.takes;
            }
            assertTrue(w.name + " " + harm / time, harm / time > 14 && harm / time < 66);
        }
    }

    private static double[] shape(Weapon w) {
        double time = 0, reach = 0, harm = 0, step = 0;
        List<Move> c = Moves.chain(w);
        for (Move m : c) {
            time += m.takes / c.size();
            harm += m.harm / c.size();
            step += m.step / c.size();
            reach = Math.max(reach, m.reach);
        }
        return new double[]{time, reach, harm, c.size(), step};
    }

    /** With the name hidden, a few seconds of clicking must say which it is. */
    @Test
    public void noTwoOfAFamilyFeelTheSame() {
        for (Weapon a : Weapons.all())
            for (Weapon b : Weapons.all()) {
                if (a.family != b.family || a.id.compareTo(b.id) >= 0) continue;
                double[] x = shape(a), y = shape(b);
                int same = 0;
                for (int i = 0; i < 5; i++) if (Math.abs(x[i] - y[i]) <= .15 * Math.max(Math.abs(x[i]), Math.abs(y[i]))) same++;
                assertTrue(a.name + " and " + b.name + " are alike in " + same, same <= 2);
            }
    }

    @Test
    public void nothingIsJustANumber() {
        for (Weapon w : Weapons.all()) {
            assertTrue(w.how, w.how.split(" ").length <= 7);
            for (Move m : Moves.chain(w)) assertNotNull(m.id + " looks like " + m.like, Moves.of(m.like));
        }
    }

    /** A plain sword needs two to four blows for a small one, not one and not ten. */
    @Test
    public void smallOnesTakeAFewBlows() {
        float cut = Moves.of("sword.1").harm;
        // The bones lie two regions further on, and by then the sword has been to the smith.
        float later = Weapons.of("squire").at(2) / Weapons.of("squire").at(0);
        for (String id : new String[]{"goblin cutter", "bones"}) {
            Foe k = Foe.of(id);
            if (k == null) continue;
            assertTrue(id, k.health > cut && k.health <= cut * 6 * (id.equals("bones") ? later : 1));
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
        assertEquals(20, Charm.values().length);
    }
}
