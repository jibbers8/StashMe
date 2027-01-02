package com.hoard.rpg;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.land.Places;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;
import com.hoard.rpg.story.Things;
import com.hoard.rpg.story.When;

import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/** The lists refer to one another by name, and a name that is spelt wrong is not found by the compiler. It is found here. */
public class ListsTest {
    /** The narrowest the right-hand page of the pack gets, in the glass's own pixels: a window of 427 by 240. */
    private static final int PAGE = 198;
    private final List<String> wrong = new ArrayList<String>();

    @After
    public void none() {
        assertTrue(wrong.size() + ": " + wrong, wrong.isEmpty());
    }

    private void check(boolean is, String what) {
        if (!is) wrong.add(what);
    }

    @Test
    public void whoeverLivesInACampExists() {
        for (Haunts.Camp c : Haunts.all()) {
            check(!c.all.isEmpty(), c.name + " is empty");
            for (int i = 0; i < c.all.size(); i++) {
                Haunts.One o = c.all.get(i);
                String who = c.name + ", " + i + " " + o.kind;
                // Foe.of gives a goblin for a name it does not know, so nobody would ever see that it was wrong.
                check(Foe.known(o.kind), who + ": no such foe");
                check(o.walks == null || o.walks.length >= 4 && o.walks.length % 2 == 0, who + " walks to half a place");
                if (o.friend < 0) continue;
                check(o.friend < c.all.size() && o.friend != i && c.all.get(o.friend).friend == i, who + " talks to somebody who does not talk back");
            }
        }
    }

    @Test
    public void whateverAFoeDoesItCanBeSeenDoing() {
        for (Foe f : Foe.all()) {
            Role r = Roster.role(f.id);
            if (r == null) {
                wrong.add("nobody looks like " + f.id);
                continue;
            }
            // Those who hold a mirror up for Amaranth hold a mirror up, and that is all they do.
            check(!f.moves.isEmpty() || f.id.equals("gilded mirror"), f.id + " does nothing");
            check(f.health > 0 && f.poise > 0 && f.run >= f.walk && f.stand < f.sight, f.id + " cannot be right");
            for (Foe.Move m : f.moves) {
                String who = f.id + ", " + m.act;
                Act a = Roster.act(r, m.act);
                check(a != null, who + ": no such act");
                check(m.from < m.to, who + " is never near enough");
                check(m.then == null || f.move(m.then) != null, who + " goes on to " + m.then + ", which it cannot do");
                check(m.chance <= .8f, who + " never ends");
                if (a == null) continue;
                // Nobody can answer what they had no time to see. What follows on another blow has been seen coming with it.
                boolean follows = false;
                for (Foe.Move b : f.moves) follows |= m.act.equals(b.then);
                check(m.harm == 0 || follows || a.strike >= .3f, who + " comes after only " + a.strike + " s");
                check(a.strike <= a.spent && a.spent <= a.end, who + " goes backwards");
                // From full health, nobody is dead of one blow.
                check(m.harm < 100, who + " kills at once");
            }
        }
    }

    /** Going round one of the great ones is not a place to be safe in, and not one to be surprised in either. */
    @Test
    public void whoeverGoesRoundALordIsAnswered() {
        for (Foe f : Foe.all()) if (f.way == Foe.Way.LORD) {
            boolean answered = false;
            for (Foe.Move m : f.moves) if (m.about > 0) {
                Act a = Roster.act(Roster.role(f.id), m.act);
                answered = true;
                check(a != null && a.strike >= (m.harm < 20 ? .4f : .6f), f.id + ", " + m.act + " is not to be seen coming by somebody who stands beside it");
                check(m.often > 0, f.id + ", " + m.act + " never comes");
            }
            check(answered, f.id + " lets himself be walked round");
        }
    }

    @Test
    public void everyCampThatIsWaitedForIsThere() {
        List<When> all = new ArrayList<When>();
        for (Things.Thing t : Things.all(places())) {
            all.add(t.when);
            all.add(t.open);
        }
        for (People.Person p : People.all()) for (People.Say s : p.says) all.add(s.when);
        for (When w : all) for (String[] n : w.names()) if (n[1].equals("cleared")) camp("camp " + n[2].replace('.', ' '));
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) {
            if (s.deed.equals("cleared")) camp(s.to);
            if (s.deed.equals("freed")) check(Foe.known(s.to), q.id + " waits for " + s.to);
        }
    }

    private void camp(String name) {
        Haunts.Camp c = Haunts.of(name);
        check(c != null && c.named, "no such camp: " + name);
    }

    /** Everything one can be shown has a name and something to be said for it, in letters that there are, and it stays on its page. */
    @Test
    public void everythingSaysWhatItIs() {
        for (Weapon w : Weapons.all()) {
            words("weapon " + w.id, w.name, w.says, 4);
            check(!w.how.isEmpty() && Letters.QUILL.wrap(w.how, PAGE).size() <= 2, w.id + ", how: " + w.how);
            letters(Letters.QUILL, w.how);
        }
        for (Spell s : Spell.values()) words("spell " + s.id, s.name, s.says, 4);
        for (Charm c : Charm.values()) words("charm " + c.id, c.name, c.says, 4);
        for (Armour a : Armour.values()) words("armour " + a.id, a.name, a.says, 4);
        for (Skill s : Skill.values()) words("skill " + s.id, s.name, s.says, 4);
        for (Items.Item i : Items.all()) words("item " + i.id, i.name, i.says, 4);
        for (Foe f : Foe.all()) words("foe " + f.id, f.name, f.name, 2);
    }

    private void words(String what, String name, String says, int lines) {
        check(!name.trim().isEmpty() && !says.trim().isEmpty(), what + " says nothing");
        check(Letters.QUILL.wrap(name, PAGE - 20).size() <= 2, what + " has too long a name: " + name);
        int l = Letters.PLAIN.wrap(says, PAGE).size();
        check(l <= lines, what + " takes " + l + " lines: " + says);
        letters(Letters.QUILL, name);
        letters(Letters.PLAIN, says);
    }

    private void letters(Letters in, String s) {
        for (char c : s.toCharArray()) check(c == ' ' || c == '*' || in.has(c), "no letter for " + c + " in " + s);
    }

    /** Whatever lies about to be taken is drawn as something there is, and whoever stands about has a body. */
    @Test
    public void everybodyAndEverythingHasALook() {
        for (Things.Thing t : Things.all(places())) {
            if (t.look.startsWith("weapon.")) check(Weapons.has(t.look.substring(7)), t.id + " looks like " + t.look);
            else if (t.look.startsWith("item.")) check(!Items.of(t.look.substring(5)).says.isEmpty(), t.id + " looks like " + t.look);
            else check(t.look.matches("none|chest|egg|box|osric|tub|candles|brazier|hat|fence|post coat|post bare"), t.id + " looks like " + t.look);
            check(!t.words.isEmpty() && Letters.PLAIN.width(t.words) < 200, t.id + ": " + t.words);
        }
        for (People.Person p : People.all()) check(Roster.role(p.id.split("/")[0].replace("lord.", "")) != null, p.id + " has no body");
    }

    /** ".2" is not read as a number, only "0.2" is; it then becomes a part of the mark's name, and whoever should stand there stands nowhere. */
    @Test
    public void everySpotIsReadAsItWasMeant() {
        for (Things.Thing t : Things.all(places())) spot(t.id, t.spot);
        for (People.Person p : People.all()) for (People.Stand s : p.stands) spot(p.id, s.spot);
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) spot(q.id, Spot.of(s.where));
    }

    private void spot(String who, Spot s) {
        check(!s.mark.isEmpty() && !s.mark.matches(".*( [-+.]|\\.\\d| \\S+ -?\\d+ -?\\d+$).*"), who + " is at \"" + s.mark + "\"");
    }

    /** Whoever can be fought can be heard coming, and every sound that is promised is in the mod. A name that is missing is only silence. */
    @Test
    public void everybodyCanBeHeard() throws java.io.IOException {
        java.io.InputStream in = ListsTest.class.getResourceAsStream("/assets/hoard/sounds.json");
        java.util.Scanner r = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A");
        String all = r.next();
        r.close();
        for (Foe f : Foe.all())
            for (String s : (f.way == Foe.Way.DRAGON ? "hurt die step land wing inhale" : "alert attack hurt die idle step").split(" ")) check(all.contains("\"" + f.voice + "." + s + "\""), f.id + " makes no sound: " + f.voice + "." + s);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"hoard:([^\"]+)\"").matcher(all);
        while (m.find()) check(ListsTest.class.getResource("/assets/hoard/sounds/" + m.group(1) + ".ogg") != null, "no such file: " + m.group(1));
    }

    private static Places places() {
        Places p = new Places();
        for (int i = 1; i <= 10; i++) p.mark("hearth " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 7; i++) p.mark("stones " + i, 0, 0, 0, 0, 0);
        for (int i = 1; i <= 11; i++) p.mark("shrine " + i, 0, 0, 0, 0, 0);
        return p;
    }
}
