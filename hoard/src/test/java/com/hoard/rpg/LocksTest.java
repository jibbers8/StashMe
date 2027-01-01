package com.hoard.rpg;

import com.hoard.engine.land.Places;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;

import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Nobody is ever sent into a part of the country that is still shut. */
public class LocksTest {
    private static final String[] MAIN = {"road", "coat", "fire", "dead", "siege", "sun"};
    /** Where things were when this was written, for when the country has not been baked. */
    private static final Object[][] AT = {
            {"hearth 1", 662, 480}, {"hearth 2", 594, 550}, {"hearth 3", 496, 510}, {"hearth 6", 480, 792}, {"hearth 9", 522, 190}, {"door barrow 1", 394, 820}, {"door orrin", 564, 905},
            {"organ", 481, 905}, {"person quill", 583, 901}, {"lair dirge", 516, 905}, {"chest 23", 408, 752}, {"door forge", 565, 160}, {"lair kiln", 565, 126}, {"person tam", 114, 520},
            {"door west", 52, 560}, {"lair vesper", 56, 560}, {"lair hawthorn", 905, 640}, {"person bracken", 852, 560}, {"person tull", 473, 479}, {"person folk 1", 579, 552},
            {"person folk 16", 584, 546}, {"person folk 17", 591, 540}, {"person marrow", 606, 554}, {"person pim", 573, 539}, {"person hob", 593, 524}, {"person wenna", 590, 530}, {"camp rustwood 1", 780, 470},
            {"seat sorrel", 880, 520}, {"person picket", 858, 523}, {"seat hald", 565, 126}, {"person runa", 562, 161}, {"person mab", 569, 151}, {"seat fenn", 415, 757}, {"seat orla", 496, 516}, {"council 5", 496, 519}, {"throne", 496, 525},
            {"door keep", 493, 489}, {"seat amaranth", 84, 560}, {"door evenhall", 98, 560}, {"siege way 1", 566, 500}, {"siege way 2", 534, 500}, {"siege way 3", 506, 512}};
    private Places places;

    @Before
    public void set() throws Exception {
        InputStream in = LocksTest.class.getResourceAsStream("/assets/hoard/land/places.txt");
        if (in != null) places = Places.read(in);
        else {
            places = new Places();
            for (Object[] o : AT) places.mark((String) o[0], (Integer) o[1], 80, (Integer) o[2], 0, 0);
        }
    }

    /** The story this far on in this great quest, with all that comes before it done and nothing else going on but that other one. Of the two in the middle either may be first. */
    private static Facts facts(final String main, final int at, final String side, final int sideAt, final boolean south) {
        final List<String> order = south ? java.util.Arrays.asList("road", "coat", "dead", "fire", "siege", "sun") : java.util.Arrays.asList(MAIN);
        return new Facts() {
            @Override
            public int step(String q) {
                if (q.equals(side)) return sideAt;
                if (q.equals(main)) return at;
                int i = order.indexOf(q);
                // Both begin at once.
                if (i == 2 || i == 3) return i < order.indexOf(main) ? -1 : order.indexOf(main) > 1 ? 1 : 0;
                return i < 0 ? 0 : i < order.indexOf(main) ? -1 : 0;
            }

            @Override
            public boolean flag(String f) {
                for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
                    Quests.Step s = Quests.of(m).step(i);
                    if (s.great() && f.equals(s.deed + "." + s.to)) return step(m) < 0 || step(m) > i;
                }
                return f.equals("freed.hawthorn") && order.indexOf(main) > 1;
            }

            @Override
            public int items(String id) {
                return 1;
            }
        };
    }

    private double[] mark(String where, Facts f) {
        Spot s = where.startsWith("who:") ? People.of(where.substring(4).split(",")[0]).where(f) : Spot.of(where);
        if (s == null) return null;
        Places.Place p = places.one(s.mark);
        return p == null ? null : new double[]{p.x + s.dx, p.z + s.dz};
    }

    private void open(String why, Facts f, double[] at) {
        if (at == null) return;
        for (Locks l : Locks.values()) assertTrue(why + " is behind the " + l, l.open(f) || !l.in(at[0], at[1]));
    }

    @Test
    public void whatOpensALockIsNeverBehindIt() {
        Facts first = facts("coat", 4, "", 0, false), last = facts("siege", 5, "", 0, false);
        for (Locks l : Locks.values()) assertTrue(l + " is open too soon", !l.open(first));
        open("Sorrel", first, mark("seat sorrel", first));
        open("Orla", last, mark("seat orla", last));
        assertTrue(Locks.IRON.open(last) && Locks.BRAMBLES.open(last) && !Locks.LIGHT.open(last));
        assertNotNull(mark("lair kiln", first));
        assertTrue(Locks.IRON.in(565, 126) && Locks.BRAMBLES.in(516, 905) && Locks.LIGHT.in(56, 560));
    }

    @Test
    public void theStoryNeverPointsBehindALock() {
        for (int south = 0; south < 2; south++) for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
            Facts f = facts(m, i, "", 0, south == 1);
            open(m + " " + i, f, mark(Quests.of(m).step(i).where, f));
        }
    }

    @Test
    public void norDoesAnythingAnybodyAsksForByTheWay() {
        int found = 0;
        for (Quests.Quest q : Quests.all()) {
            if (q.main) continue;
            boolean any = q.id.equals("forty");
            for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
                if (!begins(q.id, facts(m, i, "", 0, false))) continue;
                any = true;
                for (int k = 1; k <= q.steps.size(); k++) {
                    Facts f = facts(m, i, q.id, k, false);
                    open(q.id + " " + k + ", begun at " + m + " " + i, f, mark(q.step(k).where, f));
                    found++;
                }
            }
            assertTrue("nobody ever asks for " + q.id, any);
        }
        assertTrue(found > 40);
    }

    /** Whether somebody one can get to would ask it of us now. */
    private boolean begins(String quest, Facts f) {
        for (People.Person p : People.all()) {
            double[] at = mark("who:" + p.id, f);
            if (at == null) continue;
            boolean shut = false;
            for (Locks l : Locks.values()) shut |= !l.open(f) && l.in(at[0], at[1]);
            if (shut) continue;
            for (People.Say s : p.says) {
                if (!s.when.holds(f)) continue;
                for (People.Node n : s.nodes) {
                    List<String> e = new ArrayList<String>();
                    if (n.effects != null) e.addAll(java.util.Arrays.asList(n.effects));
                    if (n.answers != null) for (People.Answer a : n.answers) if (a.effects != null) e.addAll(java.util.Arrays.asList(a.effects));
                    if (e.contains("begin:" + quest)) return true;
                }
            }
        }
        return false;
    }

    /** Small things in a shut part are not gossiped about before one can go and look. */
    @Test
    public void nobodyGossipsAboutWhatIsShut() {
        for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
            Facts f = facts(m, i, "", 0, false);
            for (People.Person p : People.all()) for (People.Small s : p.small) {
                if (!s.when.holds(f)) continue;
                if (s.when.words.contains("!been.supper")) assertTrue(Locks.BRAMBLES.open(f));
                if (s.when.words.contains("!been.duel")) assertTrue(Locks.IRON.open(f));
            }
        }
    }
}
