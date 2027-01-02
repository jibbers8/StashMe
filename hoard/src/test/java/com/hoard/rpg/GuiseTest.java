package com.hoard.rpg;

import com.hoard.rpg.story.Evening;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.Heard;
import com.hoard.rpg.story.People;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Going about in somebody else's coat: what gives one away and what does not, and that everybody in the yard has something to ask and an answer to it. */
public class GuiseTest {
    private static Guise.Sight sight(double far) {
        Guise.Sight s = new Guise.Sight();
        s.far = far;
        s.his = s.ours = 1;
        s.sees = true;
        return s;
    }

    /** Seconds until he has had enough, 99 if he never has. */
    private static double until(Guise.Sight s, float much, boolean known) {
        Guise g = new Guise();
        g.known = known;
        for (int i = 1; i < 20 * 99; i++) {
            g.look(s, 1);
            if (g.doubt >= much) return i / 20.0;
        }
        return 99;
    }

    @Test
    public void somebodyWalkingByIsSomebodyWalkingBy() {
        // Right through the gate, past a man on guard, at a walk: 4.3 blocks a second, two to one side of him.
        Guise g = new Guise();
        for (double z = 12; z > -12; z -= 4.3 / 20) {
            Guise.Sight s = sight(Math.hypot(z, 2));
            s.ours = z / s.far;
            s.his = z / s.far;
            g.look(s, 1);
        }
        assertTrue("he wonders " + g.doubt, g.doubt < Guise.COMES * .6);
    }

    @Test
    public void standingBeforeHimIsAnotherMatter() {
        double looks = until(sight(2.5), Guise.LOOKS, false), comes = until(sight(2.5), Guise.COMES, false);
        assertTrue("looks after " + looks, looks > .8 && looks < 3);
        // Long enough between the one and the other to see it in him and go.
        assertTrue("comes " + (comes - looks) + " later", comes - looks > 2 && comes < 8);
        // From where one can hear what they say one can listen for as long as one likes.
        assertEquals(99, until(sight(7), Guise.LOOKS, false), 0);
    }

    @Test
    public void whatNobodyDoesAtHome() {
        double still = until(sight(6), Guise.COMES, false);
        Guise.Sight s = sight(6);
        s.sneaks = true;
        assertTrue("sneaking", until(s, Guise.COMES, false) < still / 2);
        s = sight(6);
        s.runs = true;
        assertTrue("running", until(s, Guise.COMES, false) < still / 2);
        s = sight(6);
        s.armed = true;
        assertTrue("armed", until(s, 1, false) < 2.5);
        s.laden = true;
        assertTrue("armed with a sack", until(s, 1, false) < 5);
    }

    @Test
    public void aSackIsAsGoodAsADoor() {
        Guise.Sight s = sight(3);
        s.laden = true;
        assertEquals("with a sack", 99, until(s, Guise.LOOKS, false), 0);
        assertEquals("whoever knows us", 99, until(sight(3), Guise.COMES, true) < 20 ? 0 : 99, 0);
    }

    @Test
    public void itPasses() {
        Guise g = new Guise();
        g.doubt = Guise.COMES - .01f;
        Guise.Sight s = sight(9);
        for (int i = 0; i < 20 * 14; i++) g.look(s, 1);
        assertTrue("" + g.doubt, g.doubt < Guise.LOOKS);
    }

    /** Whoever gets up and asks has something to ask, one answer to it is right, and it is no secret. */
    @Test
    public void everyQuestionHasAnAnswer() {
        Facts now = new Facts() {
            public int step(String q) {
                return q.equals("coat") ? 4 : 0;
            }

            public boolean flag(String f) {
                return false;
            }

            public int items(String id) {
                return 0;
            }
        };
        for (Garrison.Soul s : Garrison.souls()) {
            People.Person p = People.of(s.who);
            assertNotNull(s.who, p);
            if (s.sharp <= 0 || s.job == com.hoard.engine.cast.Motion.SLEEP) continue;
            People.Say q = p.news(now);
            assertNotNull(s.who + " has nothing to ask", q);
            int good = 0, bad = 0;
            for (People.Node n : q.nodes) if (n.answers != null) for (People.Answer a : n.answers) for (String e : a.effects) {
                if (e.equals("do:hold.good")) good++;
                if (e.equals("do:hold.bad")) bad++;
            }
            assertEquals(s.who, 1, good);
            assertEquals(s.who, 2, bad);
        }
    }

    @Test
    public void whoeverSpeaksIsThere() {
        Set<String> names = new HashSet<String>();
        for (Evening.Scene s : Evening.scenes()) {
            assertTrue(s.name, names.add(s.name) && s.lines.size() > 2);
            for (Heard h : s.lines) {
                assertNotNull(s.name + ": " + h.who, Garrison.of(h.who));
                assertFalse(s.name + ": " + h.words, h.words.isEmpty() || h.words.length() > 84);
            }
        }
        for (Evening.Bark b : Evening.barks()) assertTrue(b.who, b.who.equals("*") || People.of(b.who) != null);
        for (String w : new String[]{"looks", "comes", "again", "out"}) assertFalse(w, Evening.barks(w, "hold.marl").isEmpty());
    }

    @Test
    public void whatIsToBeDoneThereCanBe() {
        for (Garrison.Errand e : Garrison.errands()) {
            assertTrue(e.id, Math.hypot(e.fromX, e.fromZ) < 16 && Math.hypot(e.toX, e.toZ) < 16);
            assertTrue(e.id, e.load.isEmpty() == e.gives.isEmpty());
        }
        for (double[] h : Garrison.HATCHES) assertTrue(Math.hypot(h[0], h[1]) < 10.5);
    }
}
