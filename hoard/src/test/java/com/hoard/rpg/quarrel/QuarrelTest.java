package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;
import com.hoard.rpg.story.Facts;

import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

public class QuarrelTest {
    /** How a story stands: {@code road=-1 felled.sorrel}. */
    static final class So implements Facts {
        final Map<String, Integer> steps = new HashMap<String, Integer>();
        final Set<String> flags = new HashSet<String>();

        So(String s) {
            for (String w : s.split(" ")) if (w.contains("=")) steps.put(w.split("=")[0], Integer.parseInt(w.split("=")[1]));
            else if (!w.isEmpty()) flags.add(w);
        }

        @Override
        public int step(String quest) {
            return steps.containsKey(quest) ? steps.get(quest) : 0;
        }

        @Override
        public boolean flag(String name) {
            return flags.contains(name);
        }

        @Override
        public int items(String id) {
            return 0;
        }
    }

    static final Quarrel.Watch NOBODY = (x, z) -> 1e9;
    static final String[] STORIES = {"road=-1 coat=1", "road=-1 coat=-1 felled.sorrel", "road=-1 coat=-1 felled.sorrel sorrel.spared", "road=-1 coat=-1 felled.sorrel felled.hald fire=-1", "road=-1 coat=-1 felled.sorrel felled.fenn felled.hald dead=-1",
            "road=-1 coat=-1 felled.sorrel felled.fenn felled.hald siege=-1", "road=-1 coat=-1 felled.sorrel sorrel.spared felled.fenn felled.hald siege=-1 felled.amaranth freed.vesper dawn"};

    @Test
    public void theSameBeginningComesToTheSameEnd() {
        So f = new So(STORIES[1]);
        Quarrel a = new Quarrel(7), b = new Quarrel(7), c = new Quarrel(8);
        for (int i = 0; i < 9000; i++) {
            a.tick(f, NOBODY);
            b.tick(f, NOBODY);
            c.tick(f, NOBODY);
            assertEquals(a.write(), b.write());
        }
        assertNotEquals(a.write(), c.write());
    }

    @Test
    public void whoeverLeavesAndComesBackFindsItAsItWas() {
        for (String s : STORIES) {
            So f = new So(s);
            Quarrel a = new Quarrel(s.hashCode()), b = new Quarrel(0);
            b.read(a.write());
            for (int i = 0; i < 6000; i++) {
                a.tick(f, NOBODY);
                b.tick(f, NOBODY);
                // Out and in again, in the middle of whatever it is.
                if (i % 7 == 0) {
                    String w = b.write();
                    b = new Quarrel(99);
                    b.read(w);
                    assertEquals(w, b.write());
                }
            }
            assertEquals(a.write().replaceAll("(?m)^p;.*$", ""), b.write().replaceAll("(?m)^p;.*$", ""));
            assertEquals(a.parties.size(), b.parties.size());
        }
    }

    @Test
    public void anOldCountryOrAStrangeOneIsNoTrouble() {
        for (String s : new String[]{"", "1;2", "p;1;CROWN;TITHE;bridge;nowhere;0;5;3;toll;WALK;NONE;-1;0;0;0", "h;nothing;CROWN;3;0\nh;bridge;NOBODY;3;0", "n;x\n\n;;;\nr;OURS;2", "2;from;another;version"}) {
            Quarrel q = new Quarrel(3);
            q.read(s);
            for (int i = 0; i < 3000; i++) q.tick(new So(STORIES[1]), NOBODY);
            for (Hold h : Hold.values()) assertNotNull(q.has(h));
        }
    }

    @Test
    public void thereIsAWayFromEveryHallToEveryHolding() {
        for (House h : new House[]{House.CROWN, House.MARROW, House.FENN, House.LEAVINGS, House.GILDED}) for (Hold o : Hold.values()) {
            Track t = Track.between(Quarrel.hall(h), o.id), b = Track.between(o.id, Quarrel.hall(h));
            assertNotNull(h + " to " + o, t);
            assertEquals(t.far, b.far, .01);
            assertTrue(h + " to " + o + " " + t.far, t.far < 1100);
            double[] a = new double[4], l = new double[4];
            t.at(0, l);
            for (double d = 0; d < t.far; d += .5) {
                t.at(d, a);
                assertTrue(Math.hypot(a[0] - l[0], a[2] - l[2]) < .51);
                System.arraycopy(a, 0, l, 0, 4);
            }
            t.at(t.far, a);
            assertTrue(h + " ends by the pole of " + o + ": " + Math.hypot(a[0] - o.x(), a[2] - o.z()), Math.hypot(a[0] - o.x(), a[2] - o.z()) < 24);
        }
    }

    /** Before the road is done, on the night of the siege and while it is dark the country belongs to the story. */
    @Test
    public void nobodySetsOutWhileTheStoryHasTheRoad() {
        for (String s : new String[]{"road=3", "road=-1 siege=2 felled.sorrel", "road=-1 siege=-1 freed.vesper"}) {
            Quarrel q = new Quarrel(1);
            // Somebody is about already when it begins.
            for (int i = 0; i < 400 && q.parties.isEmpty(); i++) q.tick(new So("road=-1 felled.sorrel"), NOBODY);
            for (int i = 0; i < 2; i++) q.tick(new So(s), NOBODY);
            for (int i = 0; i < 4000; i++) {
                q.tick(new So(s), NOBODY);
                assertTrue(s, q.parties.isEmpty());
            }
        }
    }

    @Test
    public void aHouseWithNobodyAtItsHeadLosesWhatItHas() {
        int lost = 0;
        for (int k = 0; k < 20; k++) {
            Quarrel q = new Quarrel(k);
            for (int i = 0; i < 3600; i++) q.tick(new So("road=-1 felled.sorrel felled.fenn"), NOBODY);
            for (Party p : q.parties) assertTrue(p.house != House.FENN && p.house != House.LEAVINGS);
            if (q.has(Hold.FALLS) != House.FENN) lost++;
            if (q.has(Hold.TIMBER) != House.LEAVINGS) lost++;
        }
        assertTrue("" + lost, lost > 30);
    }

    /** What goes on in an hour and a half when nobody interferes: everything there is, none of it all the time, and nobody in possession of it all. */
    @Test
    public void itGoesOnByItself() {
        for (String s : STORIES) {
            Map<Party.Errand, Integer> out = new EnumMap<Party.Errand, Integer>(Party.Errand.class);
            Map<Party.Way, Integer> ways = new EnumMap<Party.Way, Integer>(Party.Way.class);
            Map<News.Kind, Integer> news = new EnumMap<News.Kind, Integer>(News.Kind.class);
            int runs = 24, all = 0, same = 0, road = 0;
            for (int k = 0; k < runs; k++) {
                Quarrel q = new Quarrel(k * 31L);
                So f = new So(s);
                Set<Integer> seen = new HashSet<Integer>();
                Map<Integer, Party.State> was = new HashMap<Integer, Party.State>();
                News last = null;
                String before = "";
                for (int i = 0; i < 5400; i++) {
                    q.tick(f, NOBODY);
                    road += q.parties.size();
                    int walking = 0;
                    for (Party p : q.parties) {
                        if (p.errand != Party.Errand.HOME) walking++;
                        assertTrue(p.men >= 0 && p.men <= 4);
                        assertTrue(p.state == Party.State.WALK || p.since < 120);
                        if (seen.add(p.id)) {
                            add(out, p.errand);
                            all++;
                            if (before.equals(p.house + " " + p.errand) && p.errand != Party.Errand.HOME) same++;
                            before = p.house + " " + p.errand;
                        }
                        if (p.state != was.get(p.id) && (p.state == Party.State.MEET || p.state == Party.State.CLAIM)) add(ways, p.way);
                        was.put(p.id, p.state);
                    }
                    assertTrue(walking <= Quarrel.MOST);
                    if (!q.news.isEmpty() && q.news.get(q.news.size() - 1) != last) add(news, (last = q.news.get(q.news.size() - 1)).kind);
                }
                for (House h : House.values()) {
                    int n = 0;
                    for (Hold o : Hold.values()) if (q.has(o) == h) n++;
                    if (h != House.CROWN) assertTrue(s + " " + h + " has " + n, n < 6);
                }
            }
            System.out.println(s + "\n  " + all / runs + " in 90 minutes, " + road / 5400. / runs + " at a time, " + out + "\n  " + ways + "\n  " + news);
            assertEquals(s, 0, same);
            if (!s.contains("dawn")) assertTrue(s, out.size() >= 4 && news.size() >= 4);
        }
    }

    static <T> void add(Map<T, Integer> m, T k) {
        m.put(k, m.containsKey(k) ? m.get(k) + 1 : 1);
    }

    /** Somebody who goes up and down the roads for hours: most of his walks meet none or one, and he is not let down for ever either. */
    @Test
    public void theCountryIsQuiet() {
        String[] ends = {"gate", "kiln", "hollow", "fen", "bridge", "cross", "salt", "falls", "landing", "timber"};
        for (String s : new String[]{STORIES[0], STORIES[1], STORIES[5]}) {
            int[] met = new int[12];
            int walks = 0;
            double mins = 0, sum = 0, dry = 0, longest = 0;
            for (int k = 0; k < 30; k++) {
                Quarrel q = new Quarrel(k);
                So f = new So(s);
                Random r = new Random(k);
                String from = "gate";
                double[] me = new double[4];
                for (int n = 0; n < 14; n++) {
                    String to = ends[r.nextInt(ends.length)];
                    if (to.equals(from)) continue;
                    Track t = Track.between(from, to);
                    Set<Integer> near = new HashSet<Integer>();
                    double d = 0;
                    while (d < t.far) {
                        // Walks a while, and looks about for a while.
                        d += r.nextInt(3) == 0 ? 0 : 4.3;
                        t.at(d, me);
                        q.tick(f, (x, z) -> Math.hypot(x - me[0], z - me[2]));
                        dry++;
                        mins += 1 / 60.;
                        double[] a = new double[4];
                        for (Party p : q.parties) {
                            p.track.at(p.at, a);
                            if (Math.hypot(a[0] - me[0], a[2] - me[2]) < 40) {
                                near.add(p.id);
                                longest = Math.max(longest, dry);
                                dry = 0;
                            }
                        }
                    }
                    met[Math.min(11, near.size())]++;
                    sum += near.size();
                    walks++;
                    from = to;
                }
            }
            System.out.println(s + ": of " + walks + " walks of " + mins / walks + " minutes met " + java.util.Arrays.toString(met) + ", one in " + mins / sum + " minutes, longest without " + longest / 60);
            assertTrue((met[0] + met[1]) > walks * .8);
            assertTrue(mins / sum > 3 && mins / sum < 16);
        }
    }

    /** Whatever we do to them, and whenever: they go on, or go home, and nobody stands about for good. */
    @Test
    public void nothingWeDoLeavesAnybodyStanding() {
        for (int k = 0; k < 60; k++) {
            Random r = new Random(k);
            Quarrel q = new Quarrel(k);
            So f = new So(STORIES[k % STORIES.length]);
            double[] me = {600, 500};
            Map<Integer, Integer> age = new HashMap<Integer, Integer>();
            for (int i = 0; i < 9000; i++) {
                if (i % 40 == 0) {
                    List<Party> l = new ArrayList<Party>(q.parties);
                    if (!l.isEmpty() && r.nextInt(3) > 0) {
                        double[] a = new double[4];
                        Party p = l.get(r.nextInt(l.size()));
                        p.track.at(p.at, a);
                        me[0] = a[0] + r.nextInt(30);
                        me[1] = a[2];
                        switch (r.nextInt(6)) {
                            case 0: q.struck(p); break;
                            case 1: p.men = Math.max(0, p.men - 1 - r.nextInt(3)); break;
                            case 2: q.robbed(p, r.nextBoolean(), r.nextInt(4) == 0 ? House.LEAVINGS : null); break;
                            case 3: p.held = 6; break;
                            case 4: q.helped(p); break;
                            default:
                                Party o = q.party(p.with);
                                if (o != null) q.settle(p, o);
                        }
                    } else me[0] = -4000;
                    if (r.nextInt(9) == 0) q.left(Hold.values()[r.nextInt(6)], r.nextInt(3));
                }
                q.tick(f, (x, z) -> Math.hypot(x - me[0], z - me[1]));
                Set<Integer> here = new HashSet<Integer>();
                for (Party p : q.parties) {
                    here.add(p.id);
                    Integer was = age.get(p.id);
                    age.put(p.id, was == null ? 1 : was + 1);
                    assertTrue(p.house + " " + p.errand + " " + p.state + " " + p.way + " is still there", age.get(p.id) < 2400);
                }
                age.keySet().retainAll(here);
                for (House h : House.values()) assertTrue(Math.abs(q.regard(h)) <= 3);
            }
        }
    }

    /** Nothing that is sold is ever out of reach because of it, nor for nothing. */
    @Test
    public void pricesGoUpAndDownALittle() {
        int low = 1000, high = 0;
        for (int k = 0; k < 40; k++) {
            Quarrel q = new Quarrel(k);
            So f = new So(STORIES[k % STORIES.length]);
            for (int i = 0; i < 4000; i++) {
                q.tick(f, NOBODY);
                if (i % 50 != 0) continue;
                for (String s : new String[]{"smith", "chandler", "inn"}) {
                    int p = q.price(s, 200, f);
                    low = Math.min(low, p);
                    high = Math.max(high, p);
                    assertTrue(q.price(s, 4, f) >= 1 && q.price(s, 4, f) <= 5);
                }
                assertEquals(90, q.price("handcart", 90, f));
            }
        }
        assertTrue(low + " to " + high, low >= 175 && low < 200 && high <= 250 && high > 210);
    }

    /** A hand in a cart is one grudge, however it goes on; nobody hears of it if nobody was there; and what somebody in another coat does is the other coat's doing. */
    @Test
    public void whoIsBlamedForAnEmptyCart() {
        Facts f = new So("road=-1 coat=1");
        Quarrel q = new Quarrel(3);
        int seen = 0;
        for (int t = 0; t < 40000 && seen < 12; t++) {
            q.tick(f, (x, z) -> 1e6);
            for (Party p : new ArrayList<Party>(q.parties)) {
                if (p.load.isEmpty() || p.is(Party.ROBBED)) continue;
                int was = q.regard(p.house);
                if (was <= -3) continue;
                String load = p.load;
                int how = seen++ % 3;
                assertEquals(load, q.robbed(p, how == 0, how == 2 ? House.LEAVINGS : null));
                q.struck(how == 0 ? p : new Party(99, House.GILDED, Party.Errand.TITHE, p.from, p.to, 0));
                assertEquals(how == 0 ? was - 1 : was, q.regard(p.house));
                News n = q.news.get(q.news.size() - 1);
                assertEquals(how == 2 ? News.Kind.ROBBED : News.Kind.OURS, n.kind);
                assertEquals(how == 2 ? House.LEAVINGS : p.house, n.by);
                assertEquals("", q.robbed(p, true, null));
            }
        }
        assertTrue(seen + "", seen >= 12);
    }
}
