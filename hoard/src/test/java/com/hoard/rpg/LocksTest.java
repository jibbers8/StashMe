package com.hoard.rpg;

<<<<<<< HEAD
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Nobody is ever sent into a part of the country that is still shut. */
public class LocksTest {
    private static final String[] DRAGONS = {"hawthorn", "dirge", "kiln"};
    private static final String[] MAIN = {"road", "spring", "dead", "fire", "sun"};
    /** Where things were when this was written, for when the country has not been baked. */
    private static final Object[][] AT = {
            {"hearth 1", 662, 480}, {"hearth 2", 594, 550}, {"hearth 3", 496, 510}, {"hearth 6", 480, 792}, {"hearth 9", 522, 190}, {"door barrow 1", 394, 820}, {"door orrin", 564, 905},
            {"organ", 481, 905}, {"person quill", 583, 901}, {"lair dirge", 516, 905}, {"chest 23", 408, 752}, {"door forge", 565, 160}, {"lair kiln", 565, 126}, {"person tam", 114, 520},
            {"door west", 52, 560}, {"lair vesper", 56, 560}, {"lair hawthorn", 905, 640}, {"person bracken", 852, 560}, {"person tull", 473, 479}, {"person folk 1", 579, 552},
            {"person folk 16", 584, 546}, {"person folk 17", 591, 540}, {"person marrow", 606, 554}, {"person pim", 573, 539}, {"person hob", 593, 524}, {"person wenna", 590, 530}, {"camp rustwood 1", 780, 470}};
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

    /** The story with so many dragons dead, this far on in this quest, and nothing else going on but this. */
    private static Facts facts(final int dead, final String main, final int at, final String side, final int sideAt) {
        return new Facts() {
            @Override
            public int step(String q) {
                if (q.equals(side)) return sideAt;
                if (q.equals(main)) return at;
                for (String m : MAIN) {
                    if (m.equals(main)) return 0;
                    if (m.equals(q)) return -1;
                }
                return 0;
            }

            @Override
            public boolean flag(String f) {
                for (int i = 0; i < dead; i++) if (f.equals("freed." + DRAGONS[i])) return true;
                return false;
            }

            @Override
            public int items(String id) {
                return 1;
            }
        };
    }

    private double[] mark(String where, Facts f) {
        Spot s = where.startsWith("who:") ? People.of(where.substring(4)).where(f) : Spot.of(where);
        if (s == null) return null;
        Places.Place p = places.one(s.mark);
        return p == null ? null : new double[]{p.x + s.dx, p.z + s.dz};
    }

    private void open(String why, int dead, double[] at) {
        if (at == null) return;
        for (int i = dead; i < 3; i++) assertTrue(why + " is behind the " + Locks.values()[i], !Locks.values()[i].in(at[0], at[1]));
    }

    /** How many dragons are dead while this step is the one to do. */
    private static int dead(String main, int step) {
        int n = 0;
        for (int i = 0; i < 3; i++) for (Quests.Step s : Quests.of(MAIN[i + 1]).steps) {
            int a = java.util.Arrays.asList(MAIN).indexOf(main);
            if (s.deed.equals("freed") && (a > i + 1 || a == i + 1 && step > Quests.of(main).steps.indexOf(s) + 1)) n++;
        }
        return n;
    }

    @Test
    public void everyLockHasItsDragon() {
        for (int i = 0; i < 3; i++) assertEquals(DRAGONS[i], Locks.values()[i].dragon);
        // And what opens one is never behind it.
        for (int i = 0; i < 3; i++) open("the lair of " + DRAGONS[i], i, mark("lair " + DRAGONS[i], facts(i, "sun", 1, "", 0)));
        assertNotNull(mark("lair kiln", facts(0, "road", 1, "", 0)));
        assertTrue(Locks.DEAD.in(565, 126) && Locks.BRAMBLES.in(516, 905) && Locks.ICE.in(56, 560));
    }

    @Test
    public void theStoryNeverPointsBehindALock() {
        for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
            int n = dead(m, i);
            open(m + " " + i, n, mark(Quests.of(m).step(i).where, facts(n, m, i, "", 0)));
        }
        assertEquals(0, dead("spring", 4));
        assertEquals(1, dead("spring", 5));
        assertEquals(3, dead("sun", 1));
    }

    @Test
    public void norDoesAnythingAnybodyAsksForByTheWay() {
        int found = 0;
        for (Quests.Quest q : Quests.all()) {
            if (q.main) continue;
            boolean any = q.id.equals("forty");
            for (String m : MAIN) for (int i = 1; i <= Quests.of(m).steps.size(); i++) {
                int n = dead(m, i);
                if (!begins(q.id, facts(n, m, i, "", 0), n)) continue;
                any = true;
                for (int k = 1; k <= q.steps.size(); k++) {
                    Quests.Step s = q.step(k);
                    // What is only there to be met once the dragon is dead is not pointed at before.
                    open(q.id + " " + k + ", begun at " + m + " " + i, n, mark(s.where, facts(n, m, i, q.id, k)));
                    found++;
                }
            }
            assertTrue("nobody ever asks for " + q.id, any);
        }
        assertTrue(found > 40);
    }

    /** Whether somebody one can get to would ask it of us now. */
    private boolean begins(String quest, Facts f, int dead) {
        for (People.Person p : People.all()) {
            double[] at = mark("who:" + p.id, f);
            if (at == null) continue;
            boolean shut = false;
            for (int i = dead; i < 3; i++) shut |= Locks.values()[i].in(at[0], at[1]);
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
            int n = dead(m, i);
            for (People.Person p : People.all()) for (People.Small s : p.small) {
                if (!s.when.holds(facts(n, m, i, "", 0))) continue;
                if (s.when.words.contains("!been.supper")) assertTrue(n > 0);
                if (s.when.words.contains("!been.duel")) assertTrue(n > 1);
=======
import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LocksTest {
    /** What is wanted before anybody is beaten, and what lies behind each. By name in docs/WORLD.md. */
    @Test
    public void whatIsInAndWhatIsOut() {
        double[][] early = {{700, 470}, {500, 500}, {590, 545}, {620, 430}, {760, 560}, {900, 440}, {905, 640}, {800, 430}, {880, 520}, {781, 683}, {850, 380}, {530, 302}, {554, 310}, {500, 621}, {806, 905}, {759, 806}, {343, 370}};
        for (double[] p : early) for (Locks l : Locks.values()) assertFalse(l + " " + p[0] + " " + p[1], l.in(p[0], p[1]));
        for (double[] p : new double[][]{{516, 905}, {480, 792}, {415, 757}, {380, 820}, {640, 790}, {700, 900}, {460, 850}}) assertTrue(p[0] + " " + p[1], Locks.BRAMBLES.in(p[0], p[1]));
        for (double[] p : new double[][]{{565, 126}, {522, 190}, {440, 247}, {420, 300}}) assertTrue(p[0] + " " + p[1], Locks.DEAD.in(p[0], p[1]));
        for (double[] p : new double[][]{{112, 520}, {52, 560}, {150, 502}, {190, 430}}) assertTrue(p[0] + " " + p[1], Locks.ICE.in(p[0], p[1]));
    }

    /** Whichever way somebody comes at it, on foot or faster, they end up outside and not far from where they were. */
    @Test
    public void nobodyGetsIn() {
        Random r = new Random(5);
        for (Locks l : Locks.values()) for (int n = 0; n < 400; n++) {
            double x = r.nextDouble() * 1024, z = r.nextDouble() * 1024;
            if (l.in(x, z)) continue;
            double[] to = l.line(x, z);
            double d = Math.hypot(to[0] - x, to[1] - z), a = Math.atan2(to[1] - z, to[0] - x) + r.nextDouble() - .5, step = .1 + r.nextDouble() * 1.5;
            x = to[0] - Math.cos(a) * Math.min(d, 8);
            z = to[1] - Math.sin(a) * Math.min(d, 8);
            if (l.in(x, z)) continue;
            for (int i = 0; i < 60; i++) {
                double[] h = l.hold(x + Math.cos(a) * step, z + Math.sin(a) * step);
                assertFalse(l + " let somebody in at " + h[0] + " " + h[1], l.in(h[0], h[1]));
                assertTrue(l + " threw somebody at " + x + " " + z, i == 0 || Math.hypot(h[0] - x, h[1] - z) < step + Locks.NEAR * 2);
                x = h[0];
                z = h[1];
>>>>>>> claude/bold-maxwell-1gk7s8
            }
        }
    }
}
