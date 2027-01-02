package com.hoard.rpg;

import com.hoard.engine.land.Places;
import com.hoard.rpg.story.After;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.Gifts;
import com.hoard.rpg.story.Heard;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Things;
import com.hoard.rpg.story.When;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertTrue;

/** The small language of people.txt, things.txt, quests.txt and asides.txt. A word of it that is spelt wrong does nothing and says nothing; here it is found. */
public class WordsTest {
    private static final List<String> DOES = Arrays.asList("osric", "hearth", "learn", "organ", "forge", "west", "annis", "dawn", "felled.sorrel", "felled.hald", "felled.fenn", "felled.orla", "felled.amaranth", "freed.kiln", "freed.dirge", "shop.smith", "shop.chandler", "shop.inn", "hold.good", "hold.bad", "wear.coat");
    /** The places off the way, and the rest that one can have been to. */
    private static final List<String> BEEN = Arrays.asList("boat", "chalk", "choir", "door", "duel", "grave", "lanterns", "notches", "oak", "scarecrow", "supper", "table", "lodger");
    private final Set<String> wrong = new TreeSet<String>();

    private void check(boolean is, String what) {
        if (!is) wrong.add(what);
    }

    private void none() {
        assertTrue(wrong.size() + ": " + wrong, wrong.isEmpty());
    }

    /** All there is that does something, by who or what does it. */
    private static Map<String, String[]> effects() {
        Map<String, String[]> l = new LinkedHashMap<String, String[]>();
        for (Things.Thing t : Things.all(places())) l.put(t.id, t.effects);
        for (People.Person p : People.all()) {
            for (People.Say s : p.says) for (int i = 0; i < s.nodes.size(); i++) {
                People.Node n = s.nodes.get(i);
                if (n.effects != null) l.put(s.id + " " + i, n.effects);
                if (n.answers != null) for (People.Answer a : n.answers) l.put(s.id + " " + a.words + " " + a.when.words, a.effects);
            }
            for (int i = 0; i < p.small.size(); i++) l.put(p.id + " by the way " + i, p.small.get(i).after);
        }
        for (Quests.Quest q : Quests.all()) for (int i = 0; i < q.steps.size(); i++) l.put(q.id + " " + (i + 1), q.steps.get(i).effects);
        for (String g : new String[]{"cart", "upset", "hen", "rope", "thief", "ogre", "oak", "scarecrow", "choir", "notches", "boat", "supper", "grave", "lanterns", "duel knight", "chalk", "table", "lodger", "knight", "trust"}) l.put("aside " + g, Gifts.of(g));
        return l;
    }

    private static boolean step(String deed, String to) {
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) if (s.is(deed, to)) return true;
        return false;
    }

    @Test
    public void everythingThatIsToHappenCan() {
        for (Map.Entry<String, String[]> o : effects().entrySet()) {
            check(o.getValue() != null, o.getKey() + " gives nothing");
            if (o.getValue() != null) for (String e : o.getValue()) check(known(e), o.getKey() + ": " + e);
        }
        none();
    }

    private static boolean known(String e) {
        if (e.startsWith("+")) return e.matches("\\+[a-z]+(\\.[a-z0-9]+)*");
        int at = e.indexOf(':');
        if (at < 0) return false;
        String what = e.substring(0, at), to = e.substring(at + 1);
        if (what.equals("begin") || what.equals("finish")) return Quests.has(to);
        if (what.equals("step")) {
            int is = to.indexOf('=');
            return is > 0 && Quests.has(to.substring(0, is)) && Quests.of(to.substring(0, is)).step(Integer.parseInt(to.substring(is + 1))) != null;
        }
        if (what.equals("count")) return step(to, "");
        if (what.equals("tell")) return to.contains(",") && step(to.substring(0, to.indexOf(',')), to.substring(to.indexOf(',') + 1));
        if (what.equals("do")) return DOES.contains(to);
        if (what.equals("spawn")) return to.equals("road");
        return (what.equals("give") || what.equals("take") && to.startsWith("item.")) && thing(to);
    }

    /** Whether hero.Story and hero.Kit would know what to do with "weapon.floe", "item.sample.3", "ends.40", "flask.1". */
    private static boolean thing(String id) {
        String[] w = id.split("\\.");
        if (w.length < 2) return false;
        if (w[0].equals("ends") || w[0].equals("point") || w[0].equals("flask")) return w.length == 2 && w[1].matches("[1-9]\\d*");
        if (w.length > 2 && !(w[0].equals("item") && w.length == 3 && w[2].matches("[1-9]\\d*"))) return false;
        return w[0].equals("weapon") ? Weapons.has(w[1]) : w[0].equals("charm") ? Charm.of(w[1]) != null : w[0].equals("spell") ? Spell.of(w[1]) != null : w[0].equals("armour") ? Armour.of(w[1]).id.equals(w[1]) : w[0].equals("item") && !Items.of(w[1]).says.isEmpty();
    }

    /** Nobody waits for something that nothing ever makes true. */
    @Test
    public void whateverIsWaitedForCanHappen() {
        Set<String> raised = new TreeSet<String>();
        for (String[] l : effects().values()) if (l != null) for (String e : l) if (e.startsWith("+")) raised.add(e.substring(1));
        // Done by the game itself: hero.Story, game.roam.Roads.
        raised.addAll(Arrays.asList("dawn", "burnt", "knight.helped", "knight.paid", "got.knight"));
        for (String d : new String[]{"hawthorn", "dirge", "kiln", "vesper"}) raised.add("freed." + d);
        for (String w : Beaten.LORDS) raised.addAll(Arrays.asList("felled." + w, "down." + w));
        raised.addAll(Arrays.asList("judged.kiln", "down.kiln", "down.dirge", "old.kiln", "old.dirge"));
        for (String b : BEEN) raised.add("been." + b);
        // Done in the captain's yard: game.foe.Inside.
        raised.add("hold.in");
        for (Garrison.Errand e : Garrison.errands()) raised.add(e.flag());
        // Dealt at Lord Fenn's table.
        raised.addAll(Arrays.asList("sup.set", "sup.rude"));
        for (String w : Guests.ALL) raised.addAll(Arrays.asList("sup.is." + w, "sup.knows." + w));
        for (int i = 1; i <= 10; i++) raised.add("hearth." + i);
        for (Map.Entry<String, When> o : whens().entrySet()) for (String[] n : o.getValue().names()) {
            String kind = n[1], name = n[2], who = o.getKey() + ": " + o.getValue().words;
            if (kind.equals("done")) check(Quests.has(name), who);
            else if ("=<>".contains(kind)) check(Quests.has(name) && n[3].matches("\\d+") && Integer.parseInt(n[3]) <= Quests.of(name).steps.size(), who);
            else if (kind.equals("has")) check(name.startsWith("item.") && thing(name), who);
            else if (kind.equals("cleared")) check(Haunts.of("camp " + name.replace('.', ' ')) != null, who);
            else check(kind.equals("is") && (Quests.has(name) || raised.contains(name) || Asked.flag(name)), who);
        }
        final Set<String> asked = new TreeSet<String>();
        for (int k = 0; k < 2; k++) {
            final boolean yes = k == 1;
            After.of(new Facts() {
                public int step(String q) {
                    asked.add(q);
                    return yes ? -1 : 0;
                }

                public boolean flag(String f) {
                    asked.add(f);
                    return yes;
                }

                public int items(String id) {
                    return 0;
                }
            }, "Ember");
        }
        for (String a : asked) check(Quests.has(a) || raised.contains(a), "after.txt: " + a);
        none();
    }

    private static Map<String, When> whens() {
        Map<String, When> l = new LinkedHashMap<String, When>();
        for (Things.Thing t : Things.all(places())) {
            l.put(t.id, t.when);
            l.put(t.id + " opens", t.open);
        }
        for (People.Person p : People.all()) {
            for (int i = 0; i < p.stands.size(); i++) l.put(p.id + " stands " + i, p.stands.get(i).when);
            for (int i = 0; i < p.small.size(); i++) l.put(p.id + " by the way " + i, p.small.get(i).when);
            for (People.Say s : p.says) {
                l.put(s.id, s.when);
                for (People.Node n : s.nodes) if (n.answers != null) for (People.Answer a : n.answers) l.put(s.id + " " + a.words, a.when);
            }
        }
        for (Shops.Ware w : Shops.all()) l.put(w.shop + " " + w.id, w.when);
        for (com.hoard.rpg.story.Evening.Scene s : com.hoard.rpg.story.Evening.scenes()) l.put("evening " + s.name, s.when);
        for (int i = 0; i < Heard.all().size(); i++) l.put("heard " + i, Heard.all().get(i).when);
        return l;
    }

    /** hero.Kit puts a thing where it belongs by its name alone, without its kind: two of one name, and somebody gets the wrong one. */
    @Test
    public void noTwoThingsShareAName() {
        Map<String, String> by = new HashMap<String, String>();
        for (Weapon w : Weapons.all()) own(by, w.id, "weapon");
        for (Spell s : Spell.values()) own(by, s.id, "spell");
        for (Charm c : Charm.values()) own(by, c.id, "charm");
        for (Armour a : Armour.values()) own(by, a.id, "armour");
        for (Items.Item i : Items.all()) own(by, i.id, "item");
        // What people say is remembered by who and when, so nobody may have two things for the same moment: the second is never heard.
        for (People.Person p : People.all()) {
            Set<String> ids = new TreeSet<String>();
            for (People.Say s : p.says) check(ids.add(s.id), p.id + " has two things to say at \"" + s.when.words + "\"");
        }
        none();
    }

    private void own(Map<String, String> by, String id, String kind) {
        String was = by.put(id, kind);
        check(was == null, id + " is a " + was + " and a " + kind);
    }

    /** With what lies in the chests, what the story pays and one visit to each camp there is enough for most of what is on the shelves, and early on for the dearest thing on it. */
    @Test
    public void whatIsForSaleCanBePaidFor() {
        int all = 0, early = 0, costs = 0, first = 0;
        for (Haunts.Camp c : Haunts.all()) {
            if (!c.named) continue;
            for (Haunts.One o : c.all) {
                all += Foe.of(o.kind).coins;
                if (c.name.contains("rustwood")) early += Foe.of(o.kind).coins;
            }
        }
        for (Map.Entry<String, String[]> o : effects().entrySet()) for (String e : o.getValue()) {
            if (!e.startsWith("give:ends.")) continue;
            int n = Integer.parseInt(e.substring(10));
            if (o.getKey().startsWith("aside ")) continue;
            all += n;
            if (o.getKey().matches("chest\\.(1|2|4|10|12|14)")) early += n;
        }
        List<String> shelf = new ArrayList<String>();
        for (Shops.Ware w : Shops.all()) {
            check(w.cost > 0, w.id + " costs " + w.cost);
            check(w.id.equals("rest") || w.id.equals("flask") || w.id.startsWith("flask.") || thing(w.id), w.shop + " sells " + w.id);
            check(shelf.indexOf(w.shop + " " + w.id) < 0, w.shop + " sells " + w.id + " twice");
            shelf.add(w.shop + " " + w.id);
            costs += w.cost;
            if (w.when == When.ALWAYS) first = Math.max(first, w.cost);
        }
        for (String d : new String[]{"hawthorn", "dirge", "kiln"}) all += Foe.of(d).coins;
        System.out.println("ends: " + all + " to be had, " + costs + " on the shelves; before Hawthorn " + early + ", and the dearest thing then " + first);
        check(all >= costs * .75, "all there is costs " + costs + ", and there are " + all);
        check(early >= first, "before Hawthorn there are " + early + ", and something costs " + first);
        none();
    }

    /**
     * To stand among the stones is a deed, and so is to choose a skill, and the game has one word for both: a story may wait for certain stones,
     * and not for anything learned at all.
     */
    @Test
    public void aSkillIsNotASpell() {
        for (Skill s : Skill.values()) check(!step("learned", s.id), s.id);
        none();
    }

    /** The same as in the other tests: whoever asks first fills the list for all of them. */
    private static Places places() {
        Places p = new Places();
        for (int i = 1; i <= 10; i++) p.mark("hearth " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 7; i++) p.mark("stones " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 11; i++) p.mark("shrine " + i, 0, 0, 0, 0, 0);
        return p;
    }
}
