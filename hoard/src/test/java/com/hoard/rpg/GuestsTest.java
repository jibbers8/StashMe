package com.hoard.rpg;

import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Tale;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class GuestsTest {
    private static Tale dealt(long seed) {
        Tale t = new Tale();
        for (String f : Guests.deal(new Random(seed))) t.raise(f);
        t.raise("sup.set");
        return t;
    }

    @Test
    public void oneOfThemIsAliveAndItShowsInThreeWays() {
        Map<String, Integer> who = new HashMap<String, Integer>();
        for (int i = 0; i < 3000; i++) {
            Tale t = dealt(i);
            String w = Guests.alive(t);
            assertNotNull(w);
            assertTrue(Guests.on(t));
            who.put(w, who.containsKey(w) ? who.get(w) + 1 : 1);
            int n = 0;
            for (Guests.Sign s : Guests.Sign.values()) if (Guests.shows(t, w, s)) {
                n++;
                // What is like that about them every evening proves nothing.
                assertFalse(w + " " + s, s == Guests.like(w));
            }
            assertEquals(3, n);
            // One of them can be seen from the door.
            assertTrue(Guests.shows(t, w, Guests.Sign.BREATH) || Guests.shows(t, w, Guests.Sign.HANGS));
            for (String o : Guests.ALL) if (!o.equals(w)) for (Guests.Sign s : Guests.Sign.values()) assertFalse(Guests.shows(t, o, s));
            assertEquals(t.flag("sup.today"), t.flag("sup.knows." + w));
        }
        assertEquals(7, who.size());
        for (int n : who.values()) assertTrue(n > 250);
    }

    @Test
    public void everybodyIsThereAndCanBeAskedAndNamed() {
        for (String alive : Guests.ALL) {
            Tale t = new Tale();
            t.raise("sup.set");
            t.raise("sup.is." + alive);
            t.raise("sup.asked");
            for (String w : Guests.ALL) {
                People.Person p = People.of("fenn." + w);
                assertNotNull(w, p);
                assertTrue(w, p.stands.get(0).when.holds(t));
                boolean named = false, home = false;
                People.Say s = p.news(t);
                for (People.Node n : s.nodes) if (n.answers != null) for (People.Answer a : n.answers) if (a.when.holds(t) && a.effects != null && a.effects.length > 0) {
                    List<String> e = java.util.Arrays.asList(a.effects);
                    if (e.contains("+sup.named." + w)) {
                        named = true;
                        assertEquals(w, w.equals(alive), e.contains("+sup.right"));
                        assertEquals(w, !w.equals(alive), e.contains("+sup.wrong"));
                        assertTrue(e.contains("+sup.done"));
                    } else {
                        home = true;
                        assertEquals(w, w.equals(alive), e.contains("+sup.friend"));
                    }
                }
                assertTrue(w, named && home);
            }
        }
    }

    @Test
    public void whateverIsSaidHeGetsUpInTheEnd() {
        People.Person fenn = People.of("lord.fenn");
        for (String how : new String[]{"sup.right", "sup.wrong", "sup.nobody"}) {
            Tale t = dealt(5);
            assertEquals(fenn.says.get(1), fenn.news(t));
            t.raise("sup.asked");
            assertEquals(fenn.says.get(2), fenn.news(t));
            t.raise(how);
            t.raise("sup.done");
            People.Say s = fenn.news(t);
            assertEquals(fenn.says.get(3), s);
            People.Node first = s.nodes.get(0);
            for (People.Node n : s.nodes) if (first.answers == null) first = n;
            int open = 0;
            for (People.Answer a : first.answers) if (a.when.holds(t)) open++;
            assertEquals(how, 1, open);
            // Whatever is answered to his last question is the end of supper.
            People.Node last = null;
            for (People.Node n : s.nodes) if (n.answers != null) last = n;
            for (People.Answer a : last.answers) assertTrue(java.util.Arrays.asList(a.effects).contains("+met.fenn"));
            t.raise("met.fenn");
            assertFalse(Guests.on(t));
            assertNull(fenn.news(t));
        }
    }

    @Test
    public void whatCameOfIt() {
        Tale t = dealt(9);
        String w = Guests.alive(t);
        t.raise("sup.friend");
        assertTrue(Guests.friend(t));
        assertTrue(Guests.water(t) < 1);
        assertNull(Guests.beside(t));
        t.raise("felled.fenn");
        assertEquals(w, Guests.beside(t));
        // Promised and then told: he is obliged, and nobody is glad of us.
        t.raise("sup.right");
        assertFalse(Guests.friend(t));
        assertTrue(Guests.obliged(t));
        assertTrue(Guests.against(t).isEmpty());
        // And whoever draws on top of it has lost that as well.
        t.raise("sup.rude");
        assertFalse(Guests.obliged(t));
        assertEquals(2, Guests.against(t).size());
        assertTrue(Guests.water(t) > 1);
        assertFalse(Guests.against(t).contains(w));
    }

    @Test
    public void oldCountriesHaveNoSupper() {
        for (String f : new String[]{"met.fenn", "down.fenn", "felled.fenn", "freed.dirge"}) {
            Tale t = new Tale();
            t.raise(f);
            assertFalse(f, Guests.may(t));
            assertFalse(f, Guests.on(t));
        }
        assertTrue(Guests.may(new Tale()));
        assertFalse(Guests.on(new Tale()));
    }

    /** Two who come in together look for the same one, whoever of them was dealt what before. */
    @Test
    public void twoOfUsSeeTheSame() {
        for (int i = 0; i < 40; i++) {
            Tale a = dealt(i), b = new Tale(), c = dealt(i + 100);
            b.join(a);
            assertEquals(Guests.alive(a), Guests.alive(b));
            for (String w : Guests.ALL) for (Guests.Sign s : Guests.Sign.values()) assertEquals(Guests.shows(a, w, s), Guests.shows(b, w, s));
            a.join(c);
            c.join(a);
            assertEquals(Guests.alive(a), Guests.alive(c));
            b.raise("sup.friend");
            b.raise("felled.fenn");
            a.join(b);
            assertEquals(Guests.beside(a), Guests.alive(a));
        }
    }
}
