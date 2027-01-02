package com.hoard.rpg;

import com.hoard.engine.land.Places;
import com.hoard.rpg.story.Gifts;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Tale;
import com.hoard.rpg.story.Things;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Nobody plays in the order we had in mind. Here a hundred people wander about, each doing whatever can be done in an order of their
 * own, going away in the middle of a sentence and leaving the game now and then. Whatever they do, what they have begun can be ended, and
 * nothing is given twice.
 */
public class StuckTest {
    private static final int PEOPLE = 100, DEEDS = 4000;
    private static final Places PLACES = new Places();

    static {
        for (int i = 1; i <= 10; i++) PLACES.mark("hearth " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 7; i++) PLACES.mark("stones " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 11; i++) PLACES.mark("shrine " + i, 0, 0, 0, 0, 0);
    }

    /** One of them, with a bag. */
    private static final class Walker implements Tale.Hands {
        final Random dice;
        final Map<String, Integer> bag = new HashMap<String, Integer>(), had = new TreeMap<String, Integer>();
        final Set<String> open = new HashSet<String>(), done = new HashSet<String>(), gave = new HashSet<String>(), wrong = new TreeSet<String>();
        Tale tale = new Tale();
        int ends;

        Walker(long seed) {
            dice = new Random(seed);
            tale.hands = this;
            tale.begin("road");
            for (String f : Guests.deal(dice)) tale.raise(f);
            tale.raise("sup.set");
        }

        @Override
        public void give(String id, int n) {
            String what = id.substring(id.indexOf('.') + 1);
            if (id.startsWith("item.")) bag.put(what, items(what) + n);
            else if (id.equals("ends")) ends += n;
            else if (!id.equals("point") && !id.equals("flask")) {
                Integer before = had.put(id, 1);
                if (before != null) wrong.add(id + " is given twice");
            }
        }

        @Override
        public void take(String id) {
            String what = id.substring(id.indexOf('.') + 1);
            if (items(what) < 1) wrong.add(id + " is taken from somebody who has none");
            bag.put(what, items(what) - 1);
        }

        @Override
        public void act(String what, String which) {
            if (which.equals("learn")) tale.heard("learned", "x");
            if (which.equals("organ")) open("dirge");
            if (which.equals("forge")) open.add("hall");
            if (which.matches("(felled|freed)\\..*")) tale.heard("judged", which.substring(which.indexOf('.') + 1));
            if (which.equals("west")) open("vesper");
        }

        private void open(String lair) {
            open.add("lair " + lair);
            tale.heard("opened", "lair " + lair);
        }

        @Override
        public void moved(Quests.Quest q, int step) {
        }

        @Override
        public int items(String id) {
            Integer n = bag.get(id);
            return n == null ? 0 : n;
        }

        /** Whoever has given us something has given it, even if it is only something learned. */
        private void run(String who, String[] effects) {
            boolean gives = false;
            for (String e : effects) gives |= e.startsWith("give:");
            if (gives && !gave.add(who)) wrong.add(who + " gives the same again");
            tale.run(effects);
        }

        private void run(People.Say s, int node, int answer) {
            People.Node n = s.nodes.get(node);
            for (String e : answer < 0 ? n.effects : n.answers.get(answer).effects) if (e.startsWith("give:") && !gave.add(s.id)) {
                wrong.add(s.id + " gives the same again");
                break;
            } else if (e.startsWith("give:")) break;
            tale.said(s, node, answer);
        }

        /** Everything that could be done now. */
        private List<Runnable> can() {
            List<Runnable> l = new ArrayList<Runnable>();
            for (final People.Person p : People.all()) {
                if (p.where(tale) == null || p.busy() || p.id.startsWith("lord.")) continue;
                final People.Say s = p.news(tale);
                if (s != null) l.add(() -> talk(s));
            }
            for (final Things.Thing t : Things.all(PLACES))
                if (t.effects.length > 0 && t.when.holds(tale) && t.open.holds(tale)) l.add(() -> {
                    run(t.id, t.effects);
                    if (t.id.startsWith("chest.") || t.id.startsWith("hearth.")) tale.heard("opened", t.spot.mark);
                    if (t.id.equals("hearth.3") && tale.step("road") == 7) tale.heard("hatched", "Ember");
                });
            // No camp and no dragon before there is a sword to do it with.
            if (tale.step("road") == 0 || tale.step("road") == 1) return l;
            for (final Haunts.Camp c : Haunts.all()) if (c.named && !done.contains(c.name)) l.add(() -> {
                done.add(c.name);
                tale.heard("cleared", c.name);
            });
            for (final String who : Lords.ALL) if (Lords.there(tale, who, open)) l.add(() -> great(who));
            if (tale.step("siege") > 1 && tale.step("siege") < 5) l.add(() -> tale.heard("held", tale.step("siege") == 2 ? "causeway" : tale.step("siege") == 3 ? "gate" : "court"));
            for (final String d : new String[]{"hawthorn", "vesper"})
                if (!done.contains(d) && (d.equals("hawthorn") || open.contains("lair " + d))) l.add(() -> {
                    done.add(d);
                    tale.heard("freed", d);
                });
            if (tale.step("road") == 2) l.add(() -> tale.heard("killed", "goblin cutter/road"));
            for (final Quests.Quest q : tale.going()) {
                final Quests.Step s = q.step(tale.step(q.id));
                if (s.deed.equals("reached")) l.add(() -> tale.heard("reached", s.to));
            }
            if (tale.step("fires") == 1) l.add(() -> tale.heard("fires", ""));
            if (items("ledger") > 0) l.add(() -> tale.run(new String[]{"take:item.ledger", "+burnt", "step:tuesday=3"}));
            if (tale.owesMorning()) l.add(() -> tale.raise("dawn"));
            return l;
        }

        private void great(String who) {
            String next = Lords.next(tale, who);
            if (next.equals("met") || next.equals("judge")) {
                // One in ten is asked nothing: whoever was to ask has been cut off.
                if (next.equals("judge") && dice.nextInt(10) == 0) tale.heard(Lords.over(who), who);
                else {
                    People.Say s = People.of("lord." + who).news(tale);
                    if (s == null) wrong.add(who + " is down and has nothing to say");
                    else talk(s);
                }
            } else if (next.equals("fight")) tale.raise("down." + who);
            else tale.heard(Lords.over(who), who);
        }

        private void talk(People.Say s) {
            // One in six has something better to do, half way through. One can only go while there is something to read: what happens after the last word happens at once.
            int until = dice.nextInt(6) == 0 ? dice.nextInt(s.nodes.size()) : s.nodes.size();
            for (int i = 0; i < s.nodes.size(); i++) {
                People.Node n = s.nodes.get(i);
                if (i >= until && n.effects == null) return;
                if (n.effects != null) run(s, i, -1);
                if (n.answers == null) continue;
                List<People.Answer> open = new ArrayList<People.Answer>();
                for (People.Answer a : n.answers) if (a.when.holds(tale)) open.add(a);
                if (open.isEmpty()) wrong.add("nothing to answer in " + s.id);
                else run(s, i, n.answers.indexOf(open.get(dice.nextInt(open.size()))));
            }
            tale.said(s, s.nodes.size(), -1);
        }

        /** The great quests always have somebody waiting where the glass points. */
        private void led() {
            for (Quests.Quest q : tale.going()) {
                Quests.Step s = q.step(tale.step(q.id));
                if (!q.main || !s.where.startsWith("who:")) continue;
                People.Person p = People.of(s.where.substring(4));
                if (p.where(tale) == null) wrong.add(q.id + " " + tale.step(q.id) + " points at " + p.id + ", who is not there");
                else if (p.news(tale) == null) wrong.add(q.id + " " + tale.step(q.id) + " points at " + p.id + ", who has nothing to say");
            }
        }

        private boolean over() {
            for (Quests.Quest q : Quests.all()) if (q.main ? tale.step(q.id) >= 0 : tale.step(q.id) > 0) return false;
            return tale.flag("dawn");
        }

        Walker wander() {
            for (int i = 0; i < DEEDS && !over(); i++) {
                List<Runnable> l = can();
                l.get(dice.nextInt(l.size())).run();
                led();
                if (dice.nextInt(20) > 0) continue;
                String kept = tale.write();
                tale = new Tale();
                tale.hands = this;
                tale.read(kept);
                if (!kept.equals(tale.write())) wrong.add("the story is not the same after it has been put away");
            }
            for (Quests.Quest q : Quests.all()) {
                int at = tale.step(q.id);
                if (q.main ? at >= 0 : at > 0) wrong.add(q.id + " can stick at step " + at + (at > 0 ? ", \"" + q.step(at).words + "\"" : ""));
            }
            return this;
        }
    }

    @Test
    public void whateverIsBegunCanBeEndedInAnyOrder() {
        Map<String, Integer> wrong = new TreeMap<String, Integer>();
        for (int i = 0; i < PEOPLE; i++) for (String w : new Walker(i).wander().wrong) wrong.put(w, wrong.containsKey(w) ? wrong.get(w) + 1 : 1);
        assertTrue("so many of " + PEOPLE + " people came to grief: " + wrong, wrong.isEmpty());
    }

    /** What one meets off the way is given once each. It must be something, and something the story does not give as well. */
    @Test
    public void whatIsFoundOffTheWayIsNewToUs() {
        Set<String> given = new HashSet<String>();
        for (String[] e : all()) for (String g : e) if (thing(g)) given.add(g);
        List<String> wrong = new ArrayList<String>();
        for (String id : asides()) {
            assertNotNull(id, Gifts.of(id));
            assertTrue(id + " gives nothing", Gifts.of(id).length > 0);
            for (String g : Gifts.of(id)) if (thing(g) && !given.add(g)) wrong.add(id + ": " + g);
        }
        assertTrue("had already: " + wrong, wrong.isEmpty());
    }

    /** Everything that is given is something that there is. */
    @Test
    public void everyGiftExists() {
        List<String[]> l = all();
        for (String id : asides()) l.add(Gifts.of(id));
        Collection<String> items = new HashSet<String>();
        for (Items.Item i : Items.all()) items.add(i.id);
        for (String[] e : l)
            for (String g : e) {
                if (!g.startsWith("give:") && !g.startsWith("take:")) continue;
                String[] w = g.substring(5).split("\\.");
                String what = w.length > 1 ? w[1] : "";
                boolean is = w[0].equals("weapon") ? Weapons.has(what) : w[0].equals("charm") ? Charm.of(what) != null : w[0].equals("spell") ? Spell.of(what) != null
                        : w[0].equals("armour") ? Armour.of(what).id.equals(what) : w[0].equals("item") ? items.contains(what)
                        : (w[0].equals("ends") || w[0].equals("point") || w[0].equals("flask")) && what.matches("[1-9]\\d*");
                assertTrue("there is no such thing: " + g, is);
            }
    }

    /**
     * What the story itself hands out, and what the great ones spill, is enough for everything on every shelf well before the end; and at
     * least for something to begin with. Whatever small foes drop is for the smith.
     */
    @Test
    public void everyPriceCanBePaid() {
        Walker w = new Walker(1);
        for (String[] e : all()) for (String g : e) if (g.startsWith("give:ends.")) w.ends += Integer.parseInt(g.substring(10));
        for (Haunts.Camp c : Haunts.all()) for (Haunts.One o : c.all) if (Foe.of(o.kind).boss) w.ends += Foe.of(o.kind).coins;
        for (String d : new String[]{"hawthorn", "dirge", "kiln"}) w.ends += Foe.of(d).coins;
        int all = 0;
        Set<String> seen = new HashSet<String>();
        for (Shops.Ware v : Shops.all()) {
            assertTrue(v.id, v.cost > 0);
            assertTrue(v.id + " is on two shelves", seen.add(v.id));
            for (String[] n : v.when.names()) assertTrue(v.id + " waits for " + v.when.words, n[0].isEmpty() && n[1].equals("is") && n[2].matches("freed\\.(hawthorn|dirge|kiln)|felled\\.sorrel"));
            if (!v.id.equals("rest")) all += v.cost;
        }
        assertTrue("everything costs " + all + " and there are only " + w.ends, all <= w.ends);
        for (String shop : new String[]{"smith", "chandler", "inn"}) {
            int least = 9999;
            for (Shops.Ware v : Shops.in(shop)) if (v.when.words.isEmpty()) least = Math.min(least, v.cost);
            assertTrue(shop + " has nothing for a beginner", least <= 100);
        }
    }

    /** What anybody's words and anybody's hands ask of the game is something that it knows how to do, and every shop has a shelf. */
    @Test
    public void everythingAskedForIsUnderstood() {
        Set<String> does = new HashSet<String>(java.util.Arrays.asList("osric", "hearth", "learn", "organ", "forge", "west", "annis", "dawn", "felled.sorrel", "felled.hald", "felled.fenn", "felled.orla", "felled.amaranth", "freed.kiln", "freed.dirge", "hold.good", "hold.bad", "wear.coat"));
        for (String[] e : all())
            for (String g : e) {
                if (g.startsWith("+")) continue;
                String what = g.substring(0, g.indexOf(':')), to = g.substring(g.indexOf(':') + 1);
                if (what.equals("begin") || what.equals("finish")) assertTrue(g, Quests.has(to));
                else if (what.equals("step")) {
                    String q = to.substring(0, to.indexOf('='));
                    assertTrue(g, Quests.has(q) && Quests.of(q).step(Integer.parseInt(to.substring(to.indexOf('=') + 1))) != null);
                } else if (what.equals("do")) assertTrue(g, to.startsWith("shop.") ? !Shops.in(to.substring(5)).isEmpty() : does.contains(to));
                else if (what.equals("spawn")) assertEquals("road", to);
                else assertTrue(g, what.matches("give|take|count|tell"));
            }
    }

    private static boolean thing(String effect) {
        return effect.matches("give:(weapon|charm|armour|spell)\\..*");
    }

    private static List<String> asides() {
        return java.util.Arrays.asList("cart", "upset", "hen", "rope", "thief", "ogre", "oak", "scarecrow", "choir", "notches", "boat", "supper", "grave", "lanterns", "duel knight", "chalk", "table", "lodger", "knight");
    }

    /** All that anything or anybody does. */
    private static List<String[]> all() {
        List<String[]> l = new ArrayList<String[]>();
        for (Things.Thing t : Things.all(PLACES)) l.add(t.effects);
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) l.add(s.effects);
        for (People.Person p : People.all()) {
            for (People.Small s : p.small) l.add(s.after);
            for (People.Say s : p.says)
                for (People.Node n : s.nodes) {
                    if (n.effects != null) l.add(n.effects);
                    if (n.answers != null) for (People.Answer a : n.answers) l.add(a.effects);
                }
        }
        return l;
    }
}
