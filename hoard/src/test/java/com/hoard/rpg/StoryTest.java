package com.hoard.rpg;

import com.hoard.engine.glass.Letters;
import com.hoard.engine.land.Places;
import com.hoard.rpg.story.Handed;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Tale;
import com.hoard.rpg.story.Things;
import com.hoard.rpg.story.When;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The whole story, played through without a game round it. */
public class StoryTest {
    /** The narrowest a talk ever is, in the glass's own pixels, and the most lines there is room for. */
    private static final int WIDE = 262, LINES = 3;
    private final Places places = new Places();
    private final Map<String, Integer> bag = new HashMap<String, Integer>();
    private Tale tale;

    @Before
    public void set() {
        for (int i = 1; i <= 10; i++) places.mark("hearth " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 7; i++) places.mark("stones " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 11; i++) places.mark("shrine " + i, 0, 0, 0, 0, 0);
        tale = tale();
    }

    private Tale tale() {
        final Tale t = new Tale();
        bag.clear();
        t.hands = new Tale.Hands() {
            @Override
            public void give(String id, int n) {
                String[] w = id.split("\\.");
                if (w[0].equals("item")) bag.put(w[1], items(w[1]) + n);
                else if (w[0].equals("weapon")) assertTrue(id, Weapons.has(w[1]));
                else if (w[0].equals("charm")) assertNotNull(id, Charm.of(w[1]));
                else if (w[0].equals("spell")) assertNotNull(id, Spell.of(w[1]));
                else if (w[0].equals("armour")) assertEquals(id, Armour.of(w[1]).id, w[1]);
                else assertTrue(id, w[0].equals("ends") || w[0].equals("point") || w[0].equals("flask"));
                bag.put("got " + id, 1);
            }

            @Override
            public void take(String id) {
                String w = id.substring(id.indexOf('.') + 1);
                assertTrue("nothing to take: " + id, items(w) > 0);
                bag.put(w, items(w) - 1);
            }

            @Override
            public void act(String what, String which) {
                assertTrue(what + ":" + which, what.equals("do") || what.equals("spawn"));
                if (which.equals("learn")) t.heard("learned", "x");
                if (which.equals("organ")) t.heard("opened", "lair dirge");
                if (which.equals("forge")) t.heard("opened", "lair kiln");
                if (which.equals("west")) t.heard("opened", "lair vesper");
            }

            @Override
            public void moved(Quests.Quest q, int step) {
            }

            @Override
            public int items(String id) {
                Integer n = bag.get(id);
                return n == null ? 0 : n;
            }
        };
        return t;
    }

    private void say(People.Say s, int choice) {
        for (int i = 0; i < s.nodes.size(); i++) {
            People.Node n = s.nodes.get(i);
            if (n.effects != null) tale.said(s, i, -1);
            if (n.answers == null) continue;
            List<People.Answer> open = new ArrayList<People.Answer>();
            for (People.Answer a : n.answers) if (a.when.holds(tale)) open.add(a);
            assertFalse("nothing to answer in " + s.id, open.isEmpty());
            tale.said(s, i, n.answers.indexOf(open.get(Math.min(choice, open.size() - 1))));
        }
        assertTrue(tale.said(s, s.nodes.size(), -1));
    }

    /** Somebody who talks to everyone, touches everything and wins every fight, and always gives the same answer. */
    private void play(int choice, boolean late) {
        tale.begin("road");
        for (int round = 0; round < 150; round++) {
            for (People.Person p : People.all())
                for (int i = 0; i < 6 && p.where(tale) != null; i++) {
                    People.Say s = p.news(tale);
                    if (s == null) break;
                    say(s, (choice + round / 4) % 2);
                }
            for (Things.Thing t : Things.all(places)) if (t.when.holds(tale) && t.open.holds(tale)) {
                tale.run(t.effects);
                if (t.id.startsWith("hearth")) tale.heard("opened", t.spot.mark);
                if (t.id.equals("hearth.3") && tale.step("road") == 7) tale.heard("hatched", "Ember");
                if (t.id.startsWith("hearth")) tale.heard("reached", t.spot.mark);
            }
            if (late && tale.step("tuesday") == 2) tale.run(new String[]{"take:item.ledger", "+burnt", "step:tuesday=3"});
            for (int i = 0; i < 3; i++) tale.heard("killed", "goblin cutter/road");
            if (round > 3 || !late) for (int i = 1; i <= 4; i++) tale.heard("cleared", "camp rustwood " + i);
            for (int i = 1; i <= 4; i++) tale.heard("cleared", "camp sallows " + i);
            tale.heard("cleared", "camp cold 1");
            tale.heard("fires", "");
            tale.heard("cleared", "camp westering 1");
            for (Quests.Quest q : tale.going()) {
                Quests.Step s = q.step(tale.step(q.id));
                if (!s.great() && !s.deed.equals("held") && !(s.deed.equals("reached") && s.to.startsWith("door")) || round % 7 != 6 && late) continue;
                if (s.great() && Lords.ALL.contains(s.to)) judged(s.to, choice);
                tale.heard(s.deed, s.to);
            }
            if (tale.step("sun") < 0) tale.raise("dawn");
        }
        // What is only asked while there are dead to ask it is not asked in a game where they had gone before.
        for (Quests.Quest q : Quests.all()) if (!(tale.step(q.id) == 0 && tale.flag("old.dirge") && (q.id.equals("laces") || q.id.equals("stove"))))
            assertEquals(q.id + " is stuck at " + tale.step(q.id), -1, tale.step(q.id));
    }

    /** All that is said to one of them, before and after. */
    private void judged(String who, int choice) {
        People.Person p = People.of("lord." + who);
        People.Say s = p.news(tale);
        assertEquals(who + " says something first", !Lords.dragon(who), s != null);
        // Lord Fenn is not to be hurried: he dines first.
        for (int i = 0; i < 6 && s != null; i++, s = p.news(tale)) say(s, (choice + i) % 2);
        assertTrue(who, Lords.dragon(who) || tale.flag("met." + who));
        assertEquals(who + " has said it", null, p.news(tale));
        tale.raise("down." + who);
        assertNotNull(who + " has nothing to say when he is beaten", p.news(tale));
        say(p.news(tale), choice);
    }

    @Test
    public void everyQuestCanBeFinishedWhateverOneAnswers() {
        for (int choice = 0; choice < 2; choice++)
            for (int late = 0; late < 2; late++) {
                tale = tale();
                play(choice, late == 1);
            }
    }

    @Test
    public void everythingThereIsCanBeHad() {
        play(0, true);
        java.util.Set<String> shops = new java.util.HashSet<String>();
        for (Shops.Ware w : Shops.all()) {
            if (!w.id.equals("rest")) tale.hands.give(w.id, 1);
            shops.add(w.id);
            assertEquals(w.says, 1, Letters.PLAIN.wrap(w.says, 330).size());
            letters(w.says);
        }
        for (Weapon w : Weapons.all()) assertTrue(w.id, bag.containsKey("got weapon." + w.id) || shops.contains("weapon." + w.id));
        // And from the knight against the tree.
        for (String g : com.hoard.rpg.story.Gifts.of("knight")) bag.put("got " + g.substring(g.indexOf(':') + 1), 1);
        for (Charm c : Charm.values()) assertTrue(c.id, bag.containsKey("got charm." + c.id) || shops.contains("charm." + c.id));
        for (Spell s : Spell.values()) assertTrue(s.id, bag.containsKey("got spell." + s.id));
        for (Armour a : Armour.values()) assertTrue(a.id, a == Armour.QUILT || bag.containsKey("got armour." + a.id));
    }

    @Test
    public void aDragonKilledEarlyIsStillKilled() {
        tale.begin("road");
        tale.heard("freed", "hawthorn");
        tale.begin("hunt");
        tale.already();
        assertEquals(2, tale.step("hunt"));
        assertTrue(bag.containsKey("got charm.slipper"));
    }

    /** Whoever walks past everybody and beats the lord first is past all that led up to him, but never past somebody who still sits there. */
    @Test
    public void aLordBeatenEarlyIsStillBeaten() {
        tale.begin("road");
        tale.heard("felled", "sorrel");
        assertEquals(5, tale.step("coat"));
        assertTrue(tale.flag("sorrel.spared"));
        assertEquals(Integer.valueOf(1), bag.get("eel"));
        // Nobody has been to see him, and already the thing under his floor is dead.
        tale.heard("freed", "kiln");
        assertEquals(0, tale.step("fire"));
        tale.heard("felled", "hald");
        assertEquals(6, tale.step("fire"));
    }

    /** With a light or without one there is a way in to Lord Hald, out of whatever state somebody left the story in; and only who brought one is greeted for it. */
    @Test
    public void theLongCandleLitAndUnlit() {
        for (int lit = 0; lit < 2; lit++) {
            tale = tale();
            tale.read("s road -1\ns fire 3\nf felled.sorrel\nf freed.hawthorn");
            bag.put("longcandle", 1);
            if (lit == 1) tale.raise("light.here");
            People.Say s = People.of("runa").news(tale);
            assertNotNull(s);
            say(s, 0);
            assertEquals(4, tale.step("fire"));
            assertEquals(lit == 1, tale.flag("light.brought"));
            assertEquals(Integer.valueOf(0), bag.get("longcandle"));
            String first = People.of("lord.hald").news(tale).nodes.get(0).line;
            s = People.of("lord.hald").news(tale);
            say(s, 0);
            assertTrue(first, tale.flag("met.hald"));
            tale.heard("felled", "hald");
            assertTrue(tale.step("fire") > 4);
        }
        // Somebody who saved after the door and before there was a light to bring.
        tale = tale();
        tale.read("s road -1\ns fire 4\nf felled.sorrel");
        assertNotNull(People.of("runa").news(tale));
        assertFalse(tale.flag("light.brought"));
    }

    /** What is decided about somebody is decided once, and the last of two to say so is not asked. */
    @Test
    public void whatIsDecidedStands() {
        tale.begin("road");
        tale.raise("sorrel.hanged");
        tale.heard("judged", "sorrel");
        assertEquals(java.util.Collections.singletonList("felled.sorrel"), tale.waiting());
        tale.heard("felled", "sorrel");
        assertFalse(tale.flag("sorrel.spared"));
        assertTrue(tale.waiting().isEmpty());
    }

    /** Whoever leaves before anybody has told the Queen's people that it goes on finds that it has gone on. */
    @Test
    public void oneActFollowsAnother() {
        tale.read("s road -1\ns coat -1\ns fire -1\ns dead -1\nf felled.sorrel\nf felled.hald\nf felled.fenn\nf freed.kiln\nf freed.dirge");
        tale.already();
        assertEquals(1, tale.step("siege"));
        tale.raise("held.causeway");
        tale.raise("held.gate");
        tale.go("siege", 2);
        tale.already();
        assertEquals(4, tale.step("siege"));
    }

    /** Games from before the realm, at every step there was: each can be played to the end, and whoever had seen the morning has it still. */
    @Test
    public void gamesFromBeforeGoOn() {
        String[] was = {"road", "spring", "dead", "fire", "sun"}, slain = {"", "hawthorn", "dirge", "kiln", "vesper"};
        int[] steps = {9, 5, 7, 7, 5}, falls = {0, 4, 5, 5, 4};
        for (int q = 0; q < was.length; q++) for (int at = 1; at <= steps[q] + 1; at++) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i <= q; i++) {
                int step = i < q || at > steps[q] ? -1 : at;
                b.append("s ").append(was[i]).append(' ').append(step).append("\nj ").append(was[i]).append(" 1\n");
                if (i > 0 && (step < 0 || step > falls[i])) b.append("f freed.").append(slain[i]).append('\n');
            }
            String old = b.toString();
            tale = tale();
            tale.read(Tale.carried(old));
            String now = tale.write();
            assertEquals(old, now, Tale.carried(now));
            assertFalse(now, now.contains("spring"));
            assertEquals(q == 0 && at <= steps[0] ? at : -1, tale.step("road"));
            if (q == 4 && at > falls[4]) {
                for (Quests.Quest o : Quests.all()) if (o.main) assertEquals(old, -1, tale.step(o.id));
                assertTrue(tale.owesMorning());
                continue;
            }
            for (int i = 1; i < 4; i++) assertEquals(old, old.contains("f freed." + slain[i]), tale.flag("freed." + slain[i]));
            tale.already();
            if (tale.step("road") < 0) assertEquals(old, 1, tale.step("coat"));
            play(at % 2, false);
            assertTrue(tale.flag("dawn"));
        }
        // A morning that had come has come.
        tale.read(Tale.carried("s road -1\ns spring -1\ns dead -1\ns fire -1\ns sun -1\nf freed.hawthorn\nf freed.dirge\nf freed.kiln\nf freed.vesper\nf dawn\n"));
        assertFalse(tale.owesMorning());
        assertEquals(-1, tale.step("sun"));
    }

    /** The Queen thanked people for the morning while Vesper flew. Whoever was thanked too early has a dragon to fly against again. */
    @Test
    public void noGreatQuestIsPastADragonThatIsAlive() {
        for (Quests.Quest q : Quests.all()) for (int i = 1; i <= q.steps.size(); i++) {
            if (!q.main || !q.step(i).great()) continue;
            String d = q.step(i).deed + "." + q.step(i).to;
            StringBuilder before = new StringBuilder();
            for (int k = 1; k < i; k++) if (q.step(k).great()) before.append("\nf ").append(q.step(k).deed).append('.').append(q.step(k).to);
            for (int at : new int[]{i, i + 1, -1}) {
                Tale t = tale();
                t.read("s " + q.id + " " + at + "\nj " + q.id + " " + i + "\nj " + q.id + " " + (i + 1) + before);
                assertEquals(q.id + " " + at, i, t.step(q.id));
                if (at != i) assertFalse(t.journal.contains(q.id + " " + (i + 1)));
                StringBuilder all = new StringBuilder("s " + q.id + " " + at);
                for (Quests.Step s : q.steps) if (s.great()) all.append("\nf ").append(s.deed).append('.').append(s.to);
                t.read(all.toString());
                assertEquals(q.id + " " + at + ", and " + d, at, t.step(q.id));
            }
        }
        // And nobody has anything to say meanwhile that would end it.
        tale.read("s road -1\ns coat -1\ns dead -1\ns fire -1\ns siege -1\ns sun 6\nf felled.sorrel\nf felled.hald\nf felled.fenn\nf felled.orla\nf felled.amaranth\nf freed.dirge\nf freed.kiln");
        for (People.Person p : People.all()) for (int i = 0; i < 9 && p.news(tale) != null; i++) say(p.news(tale), 0);
        assertEquals(6, tale.step("sun"));
    }

    /** Two of us hear the same at once, or one goes away as soon as he has it in his hand and asks again: it is given once. */
    @Test
    public void whatIsSaidIsGivenOnce() {
        for (People.Person p : People.all()) for (People.Say s : p.says) {
            if (!s.when.once) continue;
            final List<String> got = new ArrayList<String>();
            Tale t = new Tale();
            final Tale.Hands all = tale().hands;
            t.hands = new Tale.Hands() {
                public void give(String id, int n) {
                    got.add(id);
                }

                public void take(String id) {
                }

                public void act(String what, String which) {
                    got.add(which);
                }

                public void moved(Quests.Quest q, int step) {
                }

                public int items(String id) {
                    return all.items(id);
                }
            };
            for (String[] w : s.when.names()) if (w[0].isEmpty()) {
                if (w[1].equals("done")) t.read(t.write() + "s " + w[2] + " -1\n");
                else if (w[1].equals("is")) t.raise(w[2]);
            }
            if (!s.when.holds(t)) continue;
            int gives = 0;
            for (int i = 0; i < s.nodes.size(); i++) if (s.nodes.get(i).effects != null) for (String e : s.nodes.get(i).effects) if (e.matches("(give|do):.*")) gives++;
            for (int i = 0; i < s.nodes.size(); i++) for (int two = 0; two < 2; two++) t.said(s, i, -1);
            assertEquals(s.id + " " + got, gives, got.size());
        }
    }

    /** Whoever beats her without having looked at the last beach has what lay there all the same, and once. */
    @Test
    public void nothingIsLostByTheShortWay() {
        tale.read("s road -1\ns sun 1");
        tale.heard("felled", "amaranth");
        assertEquals(5, tale.step("sun"));
        assertEquals(1, items());
        tale.read("s road -1\ns sun 2");
        tale.heard("cleared", "camp westering 1");
        assertEquals(1, items());
    }

    private int items() {
        int n = bag.containsKey("got charm.cuckoo") ? 1 : 0;
        bag.clear();
        return n;
    }

    /** The ledger has two ends, and whoever was away has what belongs to the one it came to. */
    @Test
    public void theLedgerEndsOneWay() {
        for (int way = 0; way < 2; way++) {
            tale = tale();
            tale.read("s road -1\ns tuesday 2");
            bag.put("ledger", 1);
            if (way == 1) tale.run(new String[]{"take:item.ledger", "+burnt", "step:tuesday=3"});
            for (int i = 0; i < 9 && People.of("reeve").news(tale) != null; i++) say(People.of("reeve").news(tale), 0);
            assertEquals(-1, tale.step("tuesday"));
            assertEquals(java.util.Arrays.asList(way == 1 ? "charm.magpie" : "ends.160", "point.1"), Handed.due(tale, places).get("finish:tuesday"));
        }
    }

    /** One country, one story: what one of us does, both have done, once, and nobody is handed anything for hearing of it. */
    @Test
    public void whatOneDoesBothHaveDone() {
        play(0, false);
        final List<String> handed = new ArrayList<String>();
        final Tale friend = new Tale();
        friend.hands = new Tale.Hands() {
            @Override
            public void give(String id, int n) {
                handed.add(id);
            }

            @Override
            public void take(String id) {
                handed.add(id);
            }

            @Override
            public void act(String what, String which) {
                handed.add(which);
            }

            @Override
            public void moved(Quests.Quest q, int step) {
            }

            @Override
            public int items(String id) {
                return 0;
            }
        };
        friend.begin("road");
        handed.clear();
        tale.raise("bought.smith.weapon.floe");
        assertFalse(friend.join(tale).isEmpty());
        assertTrue(handed.isEmpty());
        for (Quests.Quest q : Quests.all()) assertEquals(q.id, tale.step(q.id), friend.step(q.id));
        for (String j : tale.journal) assertTrue(j, friend.journal.contains(j));
        assertTrue(friend.flag("dawn"));
        assertFalse(friend.flag("bought.smith.weapon.floe"));
        String now = friend.write();
        assertTrue(friend.join(tale).isEmpty());
        assertEquals(now, friend.write());
    }

    /** Whoever was away has what the story gave meanwhile, and has it once; what was bought or found by the way stays whose it is. */
    @Test
    public void whoeverWasAwayMissesNothingAndGetsNothingTwice() {
        for (int i = 1; i <= 40; i++) places.mark("chest " + i, 0, 0, 0, 0, 0);
        assertTrue(Handed.due(tale(), places).isEmpty());
        tale.begin("road");
        tale.run(Things.of(places, "kit.bow").effects);
        tale.run(Things.of(places, "chest.1").effects);
        Map<String, List<String>> first = Handed.due(tale, places);
        assertEquals(java.util.Arrays.asList("weapon.gatekeeper", "ends.20"), first.get("chest.1"));
        // Something to begin with, whatever the others chose.
        assertTrue(first.get("step:road=2").get(0).startsWith("weapon."));
        java.util.Set<String> had = new java.util.HashSet<String>(first.keySet());
        assertTrue(Handed.missed(first, had).isEmpty());
        tale.raise("bought.smith.weapon.floe");
        tale.raise("got.scarecrow");
        assertEquals(first, Handed.due(tale, places));
        tale.run(Things.of(places, "chest.40").effects);
        assertEquals(java.util.Arrays.asList("weapon.kitestring"), Handed.missed(Handed.due(tale, places), had));
        had.addAll(Handed.due(tale, places).keySet());
        assertTrue(Handed.missed(Handed.due(tale, places), had).isEmpty());
    }

    /** At the end of it all, each reward was there once, and none of the story's own errands is among them. */
    @Test
    public void theWholeStoryIsHandedOnOnce() {
        play(0, false);
        Map<String, List<String>> due = Handed.due(tale, places);
        for (String s : new String[]{"finish:tuesday", "finish:bees", "finish:lamp", "step:fire=8", "quest:hunt=2"}) assertTrue(s + " of " + due.keySet(), due.containsKey(s));
        for (List<String> l : due.values()) for (String id : l) assertFalse(id, id.startsWith("item."));
        assertEquals(5, Handed.level(tale));
        assertEquals(0, Handed.level(tale()));
        Tale friend = new Tale();
        tale.raise("got.oak");
        friend.join(tale);
        assertFalse(friend.flag("got.oak"));
        assertEquals(due, Handed.due(friend, places));
    }

    /** Whoever is behind catches up, and never pulls the other one back. */
    @Test
    public void theOneAheadStaysAhead() {
        Tale ahead = tale(), behind = tale();
        ahead.begin("road");
        ahead.go("road", 5);
        behind.begin("road");
        assertTrue(ahead.join(behind).isEmpty());
        assertEquals(5, ahead.step("road"));
        assertEquals(java.util.Collections.singletonList("road"), behind.join(ahead));
        assertEquals(5, behind.step("road"));
    }

    @Test
    public void itIsKept() {
        play(0, false);
        Tale other = tale();
        other.read(tale.write());
        assertEquals(tale.write(), other.write());
        other.read("s road\nj\ns nonsense 4\nrubbish\ns road 3");
        assertEquals(3, other.step("road"));
        // And what a later version has put there is there when that one comes back.
        assertTrue(other.write(), other.write().contains("s nonsense 4\n"));
    }

    /** Whoever talks has somebody who talks back, and everybody else looks at a place or at nothing. */
    @Test
    public void nobodyTalksToNobody() {
        for (People.Person p : People.all()) {
            if (p.with.isEmpty() || p.with.matches("-?[0-9.]+ -?[0-9.]+")) continue;
            assertNotNull(p.id + " with " + p.with, People.of(p.with));
            assertEquals(p.id, People.of(p.with).with);
        }
    }

    @Test
    public void everyLineFits() {
        for (People.Person p : People.all()) {
            if (p.busy()) continue;
            for (People.Say s : p.says) nodes(p.id + " " + s.id, s.nodes);
            for (People.Small s : p.small) {
                assertFalse(p.id, s.lines.isEmpty());
                nodes(p.id, s.lines);
            }
            assertFalse(p.id + " has nothing for an ordinary evening", p.small.isEmpty() && p.says.isEmpty());
            for (People.Say s : p.says) for (People.Node n : s.nodes) assertTrue(p.id + ": nobody is called " + n.by, n.by == null || People.of(n.by) != null);
            // Those who fight us bring their own bodies, and so do the captain's people in their yard. Runa has hers, and comes in to Kiln with it.
            assertEquals(p.id + " stands nowhere", p.id.startsWith("lord.") && !p.id.equals("lord.kiln") || p.id.startsWith("hold."), p.stands.isEmpty());
        }
        for (Quests.Quest q : Quests.all()) {
            assertTrue(q.name, Letters.QUILL.width(q.name) <= 200);
            for (Quests.Step s : q.steps) {
                assertTrue(s.words, Letters.PLAIN.wrap(s.words, 130).size() <= 3);
                assertFalse(s.words, s.journal.isEmpty());
                letters(s.words);
                letters(s.journal);
            }
        }
    }

    private void nodes(String who, List<People.Node> l) {
        for (People.Node n : l) {
            if (n.line != null) {
                assertTrue(who + ": " + n.line, Letters.PLAIN.wrap(n.line, WIDE).size() <= LINES);
                assertEquals(who + ": a star too many in " + n.line, 0, n.line.replaceAll("[^*]", "").length() % 2);
                assertFalse(who + ": " + n.line, n.line.contains("(") || n.line.trim().isEmpty());
                letters(n.line);
            }
            if (n.answers != null) {
                java.util.Set<String> asked = new java.util.HashSet<String>();
                for (People.Answer a : n.answers) asked.add(a.words);
                assertTrue(who, asked.size() <= 3);
                for (People.Answer a : n.answers) {
                    assertEquals(who + ": " + a.words, 1, Letters.PLAIN.wrap(a.words, WIDE - 24).size());
                    letters(a.words);
                    nodes(who, a.back);
                }
            }
        }
    }

    private static void letters(String s) {
        for (char c : s.toCharArray()) assertTrue("no letter for " + c + " in " + s, c == ' ' || c == '*' || Letters.PLAIN.has(c));
    }

    @Test
    public void nothingRefersToWhatIsNotThere() {
        List<When> all = new ArrayList<When>();
        for (People.Person p : People.all()) {
            for (People.Stand s : p.stands) all.add(s.when);
            for (People.Say s : p.says) {
                all.add(s.when);
                for (People.Node n : s.nodes) if (n.answers != null) for (People.Answer a : n.answers) all.add(a.when);
            }
            for (People.Small s : p.small) all.add(s.when);
        }
        for (Things.Thing t : Things.all(places)) {
            all.add(t.when);
            all.add(t.open);
        }
        for (When w : all) for (String[] n : w.names()) if ("=<>".contains(n[1]) || n[1].equals("done")) assertTrue(w.words, Quests.has(n[2]));
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) if (s.where.startsWith("who:")) for (String id : s.where.substring(4).split(",")) assertNotNull(s.where, People.of(id));
    }

    /** Everything there is has its picture, and nothing is drawn as a question mark. */
    @Test
    public void everythingIsDrawn() {
        java.util.List<String> l = new java.util.ArrayList<String>();
        for (Weapon w : Weapons.all()) l.add("weapon." + w.id);
        for (Spell o : Spell.values()) l.add("spell." + o.id);
        for (Charm o : Charm.values()) l.add("charm." + o.id);
        for (Armour o : Armour.values()) l.add("armour." + o.id);
        for (Skill o : Skill.values()) l.add("skill." + o.id);
        for (Items.Item o : Items.all()) l.add("item." + o.id);
        for (Quests.Quest q : Quests.all()) l.add("quest." + q.id);
        for (int i = 0; i < 5; i++) l.add("dragon." + i);
        for (String o : l) org.junit.Assert.assertTrue("nobody drew " + o, com.hoard.engine.glass.Icons.has(o));
    }

    /** What becomes of everybody: once each, short enough to read, whatever was done. */
    @Test
    public void everybodyComesToSomething() {
        for (int k = 0; k < 2; k++) {
            final boolean all = k == 1;
            com.hoard.rpg.story.Facts f = new com.hoard.rpg.story.Facts() {
                public int step(String quest) {
                    return all ? -1 : 0;
                }

                public boolean flag(String name) {
                    return all;
                }

                public int items(String id) {
                    return 0;
                }
            };
            java.util.List<String[]> l = com.hoard.rpg.story.After.of(f, "Ember");
            java.util.Set<String> names = new java.util.HashSet<String>();
            for (String[] a : l) {
                org.junit.Assert.assertTrue(a[0] + " twice", names.add(a[0]));
                org.junit.Assert.assertTrue(a[1], com.hoard.engine.glass.Letters.PLAIN.wrap(a[1], 280).size() < 3);
                org.junit.Assert.assertTrue(a[0] + " is not to be seen", com.hoard.rpg.story.Scene.of(a[2]).steps.size() > 2);
            }
            org.junit.Assert.assertTrue(l.size() > 14);
        }
    }

    /** Whoever mutters is somebody, says something short, and there is something for everybody at the start and at the end. */
    @Test
    public void everybodyMutters() {
        java.util.Set<String> who = new java.util.HashSet<String>();
        for (com.hoard.rpg.story.Heard h : com.hoard.rpg.story.Heard.all()) {
            org.junit.Assert.assertNotNull(h.who, com.hoard.rpg.story.People.of(h.who));
            org.junit.Assert.assertTrue(h.words, com.hoard.engine.glass.Letters.PLAIN.wrap(h.words, 150).size() < 5);
            for (String[] n : h.when.names()) if (n[1].equals("done")) Quests.of(n[2]);
            // A word in brackets is a gesture. One that nobody knows is taken out without a sound.
            if (h.how != null) org.junit.Assert.assertTrue(h.who + ": " + h.how, java.util.Arrays.asList(com.hoard.rpg.story.People.HOWS).contains(h.how));
            who.add(h.who);
        }
        org.junit.Assert.assertTrue(who.size() > 18);
    }

    /** What is said is read while standing in front of somebody: two breaths, and no more of it at a time. And the Queen never shortens a word. */
    @Test
    public void nobodyTalksTooLong() throws java.io.IOException {
        String who = "";
        java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(StoryTest.class.getResourceAsStream("/assets/hoard/words/people.txt"), "UTF-8"));
        for (String l; (l = in.readLine()) != null; ) {
            if (l.startsWith("# ")) who = l;
            if (l.isEmpty() || "#@?~!>*/=".indexOf(l.charAt(0)) >= 0) continue;
            String says = l.replaceAll("\\([a-z]+\\)|\\*", "").replaceAll("^ *\\[[^]]+\\]", "").trim();
            org.junit.Assert.assertTrue(who + ": " + says, says.length() <= 112);
            if (who.startsWith("# queen ") && !l.trim().startsWith("[")) org.junit.Assert.assertFalse(says, says.matches(".*(n't|'m|'d|'ll|'ve)\\b.*"));
        }
    }

    /** Whoever leaves while it is hatching still has an egg to put in the fire, and an old save that lost it is given its dragon. */
    @Test
    public void nobodyLosesTheDragonByLeaving() {
        tale = tale();
        tale.begin("road");
        tale.go("road", 7);
        tale.heard("opened", "hearth 3");
        tale.heard("reached", "hearth 3");
        Tale later = new Tale();
        later.read(tale.write());
        assertEquals(7, later.step("road"));
        assertEquals(false, later.lostEgg(0));
        later.heard("hatched", "Ember");
        assertEquals(8, later.step("road"));
        assertEquals(true, later.lostEgg(0));
        assertEquals(false, later.lostEgg(1));
    }

    /** Whoever leaves during the ending is owed a morning until it has come, and is not owed two. */
    @Test
    public void nobodyLosesTheMorningByLeaving() {
        tale = tale();
        assertEquals(false, tale.owesMorning());
        tale.raise("freed.vesper");
        // Nor does it come while nobody has said who is to sit there.
        assertEquals(false, tale.owesMorning());
        tale.raise("crown.none");
        Tale later = new Tale();
        later.read(tale.write());
        assertEquals(true, later.owesMorning());
        later.raise("dawn");
        assertEquals(false, later.owesMorning());
    }
}
