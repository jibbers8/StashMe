package com.hoard.rpg;

import com.hoard.engine.land.Places;
import com.hoard.rpg.story.Gifts;
import com.hoard.rpg.story.Handed;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;
import com.hoard.rpg.story.Tale;
import com.hoard.rpg.story.Things;
import com.hoard.rpg.story.Wayside;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Somebody who does whatever comes into his head, in any order, but only what the country lets him: nothing behind a lock, no chest before
 * its camp, no dragon before its door is open. He walks away in the middle of talks and leaves the game now and then. Wherever he has got
 * to there must be a way on, nobody may hand him the same thing twice, and the glass may not send him to somebody who is not there.
 */
public class WandererTest {
    /** Where things were on 1 January, to the block. What matters is only which side of a {@link Locks lock} each is on. */
    private static final String AT = "start 700 470; camp rustwood 1 800 430; camp rustwood 2 880 520; lair hawthorn 905 640; hearth 1 662 480; hearth 4 790 522; hearth 5 892 600; hearth 6 480 792; hearth 7 562 940; hearth 8 530 302; hearth 9 522 190; "
            + "hearth 10 150 502; stones 1 620 430; stones 2 760 560; stones 3 900 440; stones 4 460 850; stones 5 600 960; stones 6 420 300; stones 7 190 430; kit sword 695 472; kit staff 697 472; kit bow 698 472; kit knight 700 475; shrine 1 669 486; "
            + "shrine 2 644 532; shrine 3 719 575; shrine 4 801 678; shrine 5 570 640; shrine 6 546 780; shrine 7 343 370; shrine 8 239 427; shrine 9 592 380; shrine 10 324 558; shrine 11 894 562; door gate 541 500; door keep 493 489; chest 1 496 484; "
            + "chest 2 496 479; door hall 508 512; hearth 3 496 510; door chapel 512 516; person orla 523 521; person groom 516 486; person guard 1 529 503; person guard 2 543 502; person guard 3 491 492; person guard 4 520 509; door tower 478 477; "
            + "person tull 473 479; chest 3 471 481; person hob 593 524; person wenna 590 530; door inn 589 533; chest 4 583 526; person marrow 606 554; door smithy 602 554; person pim 573 539; door chandler 577 535; person folk 1 579 552; "
            + "person folk 2 593 555; person folk 3 604 532; person folk 4 604 519; person folk 5 597 511; person folk 6 623 542; person folk 7 631 541; person folk 8 618 547; person folk 9 582 564; person folk 10 582 573; person folk 11 588 570; "
            + "person folk 12 603 568; person folk 13 563 542; person folk 14 564 547; person folk 15 551 543; hearth 2 594 550; person folk 16 584 546; person folk 17 591 540; person folk 18 596 551; person folk 19 552 562; person osric 541 558; "
            + "door ferry 550 555; chest 10 795 424; chest 11 892 521; camp rustwood 3 781 683; chest 12 779 669; camp rustwood 4 850 380; chest 13 852 381; person bracken 852 560; chest 14 861 563; door barrow 1 394 820; chest 20 367 820; "
            + "camp sallows 1 380 820; door barrow 2 654 790; chest 21 627 790; camp sallows 2 640 790; door barrow 3 700 886; chest 22 700 913; camp sallows 3 700 900; chest 23 408 752; camp sallows 4 415 757; door orrin 564 905; organ 481 905; "
            + "person quill 583 901; lair dirge 516 905; chest 30 427 241; chest 31 450 236; chest 32 453 259; camp cold 1 440 247; door forge 565 160; lair kiln 565 88; door light 112 520; person tam 114 520; chest 40 105 523; lair vesper 56 560; "
            + "door west 52 560; chest 50 444 630; camp secret 1 731 414; chest 51 722 415; squire's bed 520 481; person folk 19 544 565; home 3 609 532; home 5 593 511; home 12 608 566; beacon 1 514 471; beacon 2 560 260; beacon 3 640 90; beacon 4 330 200; beacon 5 850 380; beacon 6 112 520; camp westering 1 78 556; "
            + "dial evenhall 96 598; post evenhall 123 605; glass evenhall 133 572; sight evenhall 161 592; seat sorrel 880 520; sorrel box 904 525; person picket 858 523; seat hald 565 88; person runa 568 157; person mab 574 149; seat fenn 415 757; door fenn 424 757; seat orla 496 516; council 1 493 514; council 2 493 516; council 3 499 514; council 4 499 516; council 5 496 519; "
            + "throne 496 525; person pell 500 508; person wat 526 498; person hester 519 497; seat amaranth 84 560; door evenhall 98 560; siege way 1 566 500; siege way 2 534 500; siege way 3 506 512; "
            + "kiln folk 1 599 126; kiln folk 2 599 134; kiln folk 3 594 141; kiln folk 4 583 134; kiln folk 5 571 139; kiln folk 6 559 131; kiln folk 7 543 148; kiln folk 8 539 148; kiln folk 9 567 145; kiln folk 10 550 129; kiln folk 11 593 145; kiln folk 12 532 133; kiln folk 13 562 168; kiln folk 14 568 171; kiln folk 15 555 163; kiln folk 16 572 126";
    private static final String[] DRAGONS = {"hawthorn", "vesper"}, MAIN = {"road", "coat", "fire", "dead", "siege", "sun"};
    /** Asked of us only for a while. Whoever hurries past never hears of them: known, and to be told here if it becomes more. */
    private static final List<String> PASSING = Arrays.asList("stove", "laces", "lamp"), LOST = Arrays.asList("armour.drowned", "charm.rabbit", "charm.hourglass");
    private static final Places PLACES = new Places();

    static {
        for (String s : AT.split("; ")) {
            int b = s.lastIndexOf(' '), a = s.lastIndexOf(' ', b - 1);
            PLACES.mark(s.substring(0, a), Integer.parseInt(s.substring(a + 1, b)), 80, Integer.parseInt(s.substring(b + 1)), 0, 0);
        }
    }

    private static final class Wanderer implements Tale.Hands {
        final Random r;
        final Tale tale = new Tale();
        final Map<String, Integer> bag = new HashMap<String, Integer>(), had = new HashMap<String, Integer>();
        /** What he has tried since anything was last any different, and how often. */
        final Map<String, Integer> tried = new HashMap<String, Integer>();
        final Set<String> opened = new TreeSet<String>(), slain = new TreeSet<String>(), nobody = new TreeSet<String>();
        /** Does only what the glass tells him to, for as long as it does. */
        final boolean hurries;
        /** Whether there is somebody else at all. What comes of the knight by the road is for whoever is there, so he is left out. */
        boolean shares;
        String doing = "", before = "";
        /** Somebody else in the same country, and here at the moment. */
        Wanderer friend;
        /** All he ever got of everything. */
        final Map<String, Integer> sum = new java.util.TreeMap<String, Integer>();

        Wanderer(long seed, boolean hurries) {
            r = new Random(seed);
            this.hurries = hurries;
            tale.hands = this;
            tale.begin("road");
        }

        boolean can(String mark) {
            Spot s = Spot.of(mark);
            return can(s);
        }

        boolean can(Spot s) {
            Places.Place p = PLACES.one(s.mark);
            assertTrue("nothing is called " + s.mark, p != null);
            for (Locks l : Locks.values()) if (!l.open(tale) && l.in(p.x + s.dx, p.z + s.dz)) return false;
            return true;
        }

        /** Whatever could be done at this moment. */
        List<String> all() {
            List<String> l = new ArrayList<String>();
            for (People.Person p : People.all()) {
                Spot at = p.where(tale);
                if (at != null && matters(p.news(tale)) && can(at)) l.add("talk " + p.id);
            }
            for (Things.Thing t : Things.all(PLACES)) if (!t.words.equals("-") && t.when.holds(tale) && t.open.holds(tale) && can(t.spot) && !(t.id.startsWith("hearth.") && opened.contains(t.spot.mark))) l.add("touch " + t.id);
            for (Haunts.Camp c : Haunts.all()) if (c.named && !tale.flag("cleared." + c.name.substring(5).replace(' ', '.')) && can(c.name)) l.add("clear " + c.name);
            for (String d : DRAGONS) if (!slain.contains(d) && can("lair " + d) && (d.equals("hawthorn") || opened.contains("lair " + d))) l.add("slay " + d);
            for (String who : Lords.ALL) if (Lords.there(tale, who, opened) && can(who.equals("dirge") || who.equals("kiln") ? "lair " + who : "seat " + who)) l.add("great " + who);
            if (tale.step("siege") > 1 && tale.step("siege") < 5) l.add("hold");
            for (Quests.Quest q : tale.going()) {
                Quests.Step s = q.step(tale.step(q.id));
                for (int i = 1; q.main && i < tale.step(q.id); i++) if (q.step(i).great()) assertTrue(q.id + " is past " + q.step(i).to + ", who is alive", tale.flag(q.step(i).deed + "." + q.step(i).to));
                if (s.deed.equals("reached") && can(s.to)) l.add("reach " + s.to);
            }
            if (tale.step("road") == 2) l.add("goblin");
            if (tale.step("road") == 7 && opened.contains("hearth 3")) l.add("hatch");
            if (tale.owesMorning()) l.add("dawn");
            if (tale.step("fires") == 1) l.add("fires");
            if (tale.step("road") < 0 && !hurries) {
                if (items("ledger") > 0) l.add("burn");
                if (Wayside.gives(tale::flag, 3) && !shares) l.add("sip");
                if (Wayside.knight(tale::flag) == Wayside.Knight.WAITS) l.add("knight");
            }
            return l;
        }

        /** Whether anything can come of listening to it. */
        boolean matters(People.Say s) {
            if (s == null) return false;
            boolean any = s.when.once;
            for (People.Node n : s.nodes) {
                any |= n.effects != null && !n.effects[0].startsWith("do:");
                if (n.answers != null) for (People.Answer a : n.answers) any |= a.effects.length > 0;
            }
            return any;
        }

        /** Whether the main story wants this now. */
        boolean wanted(String a) {
            for (String m : MAIN) {
                if (tale.step(m) <= 0) continue;
                Quests.Step s = Quests.of(m).step(tale.step(m));
                if (a.startsWith("talk ") && (s.where.equals("who:" + a.substring(5)) || a.equals("talk queen") || a.equals("talk wizard"))) return true;
                if ((a.startsWith("slay ") && s.to.equals(a.substring(5)) || a.startsWith("great ") && s.to.equals(a.substring(6))) || a.startsWith("clear ") && s.to.equals(a.substring(6))) return true;
                if (a.startsWith("touch ") && !a.startsWith("touch chest") && Things.of(PLACES, a.substring(6)).spot.mark.equals(Spot.of(s.where).mark)) return true;
            }
            return a.startsWith("reach") || a.equals("hold") || a.equals("goblin") || a.equals("hatch") || a.equals("dawn");
        }

        /** One thing. False if there is nothing left that makes any difference. */
        boolean step() {
            List<String> l = all();
            for (java.util.Iterator<String> i = l.iterator(); i.hasNext(); ) {
                Integer n = tried.get(i.next());
                if (n != null && n > 40) i.remove();
            }
            if (hurries) {
                List<String> w = new ArrayList<String>();
                for (String a : l) if (wanted(a)) w.add(a);
                if (!w.isEmpty()) l = w;
            }
            if (l.isEmpty()) return false;
            doing = l.get(r.nextInt(l.size()));
            act(doing);
            if (r.nextInt(25) == 0) tale.read(tale.write());
            String now = tale.write();
            if (now.equals(before)) tried.put(doing, tried.containsKey(doing) ? tried.get(doing) + 1 : 1);
            else tried.clear();
            before = now;
            pointed();
            return true;
        }

        void act(String a) {
            String to = a.substring(a.indexOf(' ') + 1);
            if (a.startsWith("talk ")) talk(People.of(to));
            else if (a.startsWith("great ")) great(to);
            else if (a.equals("hold")) tale.heard("held", tale.step("siege") == 2 ? "causeway" : tale.step("siege") == 3 ? "gate" : "court");
            else if (a.startsWith("touch ")) {
                Things.Thing t = Things.of(PLACES, to);
                if (to.startsWith("hearth.")) tale.raise(to);
                tale.run(t.effects);
                if (to.startsWith("chest.") || to.startsWith("hearth.")) open(t.spot.mark);
            } else if (a.startsWith("clear ")) tale.heard("cleared", to);
            else if (a.startsWith("slay ")) {
                slain.add(to);
                tale.heard("killed", to);
                tale.heard("freed", to);
            } else if (a.startsWith("reach ")) tale.heard("reached", to);
            else if (a.equals("goblin")) tale.heard("killed", "goblin cutter/road");
            else if (a.equals("hatch")) tale.heard("hatched", "Ember");
            else if (a.equals("dawn")) tale.raise("dawn");
            else if (a.equals("fires")) tale.heard("fires", "");
            else if (a.equals("burn")) tale.run(new String[]{"take:item.ledger", "+burnt", "step:tuesday=3"});
            else if (a.equals("sip")) tale.raise("knight.helped");
            else if (a.equals("knight")) {
                tale.raise("got.knight");
                tale.raise("knight.paid");
                tale.run(Wayside.brings(Gifts.of("knight"), tale.step("forty") < 0));
            } else throw new AssertionError(a);
        }

        /** Somebody sits there: first he says something, then he is beaten, then he is judged, and then it is over. */
        void great(String who) {
            String next = Lords.next(tale, who);
            if (next.equals("met") || next.equals("judge")) talk(People.of("lord." + who));
            else if (next.equals("fight")) tale.raise("down." + who);
            else {
                slain.add(who);
                tale.heard(Lords.over(who), who);
            }
        }

        /** As the game does it: each thing that happens is told to the server as we come to it. */
        void talk(People.Person p) {
            People.Say s = p.news(tale);
            int leaves = r.nextInt(4) == 0 ? r.nextInt(s.nodes.size() + 1) : 999;
            for (int i = 0; i < s.nodes.size(); i++) {
                if (i == leaves) return;
                People.Node n = s.nodes.get(i);
                if (n.effects != null) tale.said(s, i, -1);
                if (n.answers == null) continue;
                List<People.Answer> open = new ArrayList<People.Answer>();
                for (People.Answer a : n.answers) if (a.when.holds(tale)) open.add(a);
                if (!open.isEmpty()) tale.said(s, i, n.answers.indexOf(open.get(r.nextInt(open.size()))));
            }
            if (leaves == s.nodes.size()) return;
            tale.said(s, s.nodes.size(), -1);
            tale.heard("talked", p.id);
        }

        void open(String what) {
            opened.add(what);
            tale.heard("opened", what);
        }

        /** Whoever the glass points at is there, and not behind what is still shut. */
        void pointed() {
            for (Quests.Quest q : tale.going()) {
                String w = q.step(tale.step(q.id)).where;
                Spot s = w.startsWith("who:") ? null : Spot.of(w);
                // It may be any of several.
                if (w.startsWith("who:")) for (String id : w.substring(4).split(",")) {
                    Spot at = People.of(id.trim()).where(tale);
                    if (at != null && (s == null || !can(s))) s = at;
                }
                if (s == null) nobody.add(q.id + " " + tale.step(q.id) + " sends us to " + w + ", who is gone");
                else if (q.main && !can(s)) nobody.add(q.id + " " + tale.step(q.id) + " sends us to " + s.mark + ", which is shut");
            }
        }

        @Override
        public void give(String id, int n) {
            given(id, n);
            if (friend != null) friend.given(id, n);
        }

        /** As hero.Story has it: what one of us is handed, each of us is. */
        void given(String id, int n) {
            sum.put(id, sum.containsKey(id) ? sum.get(id) + n : n);
            String k = id.startsWith("item.") || id.equals("ends") || id.equals("point") || id.equals("flask") ? id + " from " + doing : id;
            had.put(k, had.containsKey(k) ? had.get(k) + 1 : 1);
            // Whoever talks to us has more than one thing to give, but a thing that lies there is taken once.
            if (had.get(k) > 1 && !k.contains("from talk")) throw new AssertionError(k + " twice, by " + doing);
            if (id.startsWith("item.")) bag.put(id.substring(5), items(id.substring(5)) + n);
        }

        @Override
        public void take(String id) {
            if (friend != null) friend.taken(id);
            taken(id);
        }

        void taken(String id) {
            String w = id.substring(id.indexOf('.') + 1);
            assertTrue(doing + " takes " + id + ", which we do not have", items(w) > 0);
            bag.put(w, items(w) - 1);
        }

        @Override
        public void act(String what, String which) {
            if (which.equals("learn")) tale.heard("learned", "x");
            if (which.equals("organ")) open("lair dirge");
            if (which.equals("forge")) opened.add("hall");
            if (which.matches("(felled|freed)\\..*")) tale.heard("judged", which.substring(which.indexOf('.') + 1));
            if (which.equals("west")) open("lair vesper");
        }

        @Override
        public void moved(Quests.Quest q, int step) {
        }

        @Override
        public int items(String id) {
            Integer n = bag.get(id);
            return n == null ? 0 : n;
        }

        /** What was given under this name, and by whom. */
        Map<String, Integer> given(String kind) {
            Map<String, Integer> l = new java.util.TreeMap<String, Integer>();
            for (Map.Entry<String, Integer> e : had.entrySet()) if (e.getKey().startsWith(kind)) l.put(e.getKey(), e.getValue());
            return l;
        }

        /** How many of those who ask only for a while never got to. Each of them gives a point, but not the stove. */
        int lost() {
            int n = 0;
            for (String q : PASSING) if (!q.equals("stove") && tale.step(q) == 0) n++;
            return n;
        }

        /** Points, so many in all. */
        int points() {
            int n = 0;
            for (int i : given("point ").values()) n += i;
            return n;
        }
    }

    private static List<Wanderer> many;

    /** A good many of them, who have all been everywhere. Done once for all of these tests. */
    private static synchronized List<Wanderer> many() {
        if (many != null) return many;
        List<Wanderer> l = new ArrayList<Wanderer>();
        for (int i = 0; i < 80; i++) l.add(wander(i, i % 3 == 0));
        return many = l;
    }

    private static Wanderer wander(long seed, boolean hurries) {
        Wanderer w = new Wanderer(seed, hurries);
        int n = 0;
        while (w.step()) assertTrue("seed " + seed + " goes round and round: " + w.doing, n++ < 20000);
        for (Quests.Quest q : Quests.all()) {
            int s = w.tale.step(q.id);
            if (s == 0 && PASSING.contains(q.id)) continue;
            assertEquals("seed " + seed + (hurries ? ", in a hurry" : "") + ": " + q.id + " is stuck at " + s + ", with " + w.bag + " and nothing left to do", -1, s);
        }
        return w;
    }

    /** Whatever he does first, in the end everything he was asked to do is done. */
    @Test
    public void thereIsAlwaysAWayOn() {
        Set<String> nobody = new TreeSet<String>();
        for (Wanderer w : many()) nobody.addAll(w.nobody);
        assertTrue(nobody.toString(), nobody.isEmpty());
    }

    /** What the story has to give does not depend on the order, and comes once. */
    @Test
    public void everythingIsGivenOnceWhateverComesFirst() {
        Set<String> all = new TreeSet<String>();
        List<Wanderer> w = many();
        for (Wanderer o : w) {
            for (String k : o.had.keySet()) if (!k.contains(" from ")) all.add(k);
        }
        int most = 0;
        for (Wanderer o : w) most = Math.max(most, o.points() + o.lost());
        for (Wanderer o : w) {
            for (String k : all) {
                // One chooses one of three to begin with.
                if (k.equals("weapon.squire") || k.equals("weapon.poacher") || k.equals("weapon.crook")) continue;
                // One or the other, for what became of the ledger.
                if (k.equals("charm.magpie") || k.equals("charm.cork")) continue;
                int n = o.had.containsKey(k) ? o.had.get(k) : 0;
                assertTrue(k + " " + n + " times", n == 1 || n == 0 && LOST.contains(k));
            }
            int first = 0;
            for (String k : new String[]{"weapon.squire", "weapon.poacher", "weapon.crook"}) if (o.had.containsKey(k)) first += o.had.get(k);
            assertEquals("the first weapon", 1, first);
            int lost = o.lost();
            assertEquals("points, with " + lost + " never asked for, of " + o.given("point "), most, o.points() + lost);
        }
    }

    /**
     * Two in one country, who take turns, and one of them is away for a part of it. What was handed out meanwhile he is given when he comes
     * back, and in the end both have the same.
     */
    @Test
    public void whoeverWasAwayHasTheSameInTheEnd() {
        for (int i = 0; i < 30; i++) {
            Random r = new Random(i);
            Wanderer a = new Wanderer(1000 + i, false), b = new Wanderer(2000 + i, false);
            a.shares = b.shares = true;
            int n = 0, goes = 5 + r.nextInt(60), comes = goes + 5 + r.nextInt(120);
            Set<String> had = new TreeSet<String>();
            while (true) {
                boolean here = n < goes || n >= comes;
                if (n == comes) {
                    // As hero.Story.late does it.
                    b.tale.join(a.tale);
                    Map<String, List<String>> due = Handed.due(b.tale, PLACES);
                    for (String id : Handed.missed(due, had)) {
                        boolean many = id.matches(".*\\.\\d+");
                        b.doing = "talk of what he missed";
                        b.given(many ? id.substring(0, id.lastIndexOf('.')) : id, many ? Integer.parseInt(id.substring(id.lastIndexOf('.') + 1)) : 1);
                    }
                    b.bag.clear();
                    b.bag.putAll(a.bag);
                    b.opened.addAll(a.opened);
                    b.slain.addAll(a.slain);
                }
                a.friend = here ? b : null;
                b.friend = here ? a : null;
                Wanderer one = here && r.nextBoolean() ? b : a, other = one == a ? b : a;
                if (here) other.doing = "talk of a friend's";
                boolean any = one.step();
                if (here) {
                    other.tale.join(one.tale);
                    other.opened.addAll(one.opened);
                    other.slain.addAll(one.slain);
                    other.tried.clear();
                    had.addAll(Handed.due(one.tale, PLACES).keySet());
                }
                if (!any && n >= comes) break;
                assertTrue("game " + i + " goes round and round", n++ < 20000);
            }
            for (Quests.Quest q : Quests.all()) {
                assertEquals("game " + i + ", " + q.id, a.tale.step(q.id), b.tale.step(q.id));
                if (!PASSING.contains(q.id)) assertEquals("game " + i + ": " + q.id + " is stuck", -1, a.tale.step(q.id));
            }
            Set<String> ids = new TreeSet<String>(a.sum.keySet());
            ids.addAll(b.sum.keySet());
            int first = 0;
            for (String id : new String[]{"weapon.squire", "weapon.poacher", "weapon.crook"}) {
                first += b.sum.containsKey(id) ? b.sum.get(id) : 0;
                ids.remove(id);
            }
            assertEquals("game " + i + ": something to begin with", 1, first);
            for (String id : ids) if (!id.startsWith("item.")) assertEquals("game " + i + ", away from " + goes + " to " + comes + ": " + id, a.sum.get(id), b.sum.get(id));
        }
    }
}
