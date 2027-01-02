package com.hoard.rpg.glass;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Sheets;
import com.hoard.rpg.story.Facts;
import com.hoard.rpg.story.People;

import java.util.ArrayList;
import java.util.List;

/** What somebody is saying to us, a line at a time, and what we may say back. It stands under their face, on nothing but the dusk. */
public class TalkBoard extends Board {
    public interface Acts {
        /** We have come to something that happens, or given an answer. */
        void said(int node, int answer);

        /** How it is being said now: "glad", "nod". */
        void how(String how);

        /** Somebody else has the word, by id, or null for the one we came to. */
        void speaks(String who);

        /** A letter has just been spoken. */
        void letter(char c);

        void done();
    }

    private final String first;
    private String name;
    private final List<People.Node> nodes;
    private final Facts facts;
    private final Acts acts;
    private int at = -1, row;
    private List<People.Node> back;
    private People.Node line;
    private List<People.Answer> open;
    private float said, wait;
    private int told, hows;
    private boolean over;
    private float in, asked;
    /** For a question that is answered once and for good: which answer is being given just now, or -1, and how much of it has been. */
    private boolean weighty;
    private int giving = -1;
    private float given;

    public TalkBoard(String name, List<People.Node> nodes, Facts facts, Acts acts) {
        this.name = first = name;
        this.nodes = nodes;
        this.facts = facts;
        this.acts = acts;
    }

    /** Begins. Not done by itself, so that whoever shows it can be ready first. */
    public void start() {
        next();
    }

    private void next() {
        if (over) return;
        open = null;
        if (back != null && ++row < back.size()) {
            say(back.get(row));
            return;
        }
        back = null;
        while (++at < nodes.size()) {
            People.Node n = nodes.get(at);
            if (n.effects != null) acts.said(at, -1);
            else if (n.line != null) {
                say(n);
                return;
            } else {
                ask(n);
                return;
            }
        }
        over = true;
        acts.said(nodes.size(), -1);
        acts.done();
    }

    private void say(People.Node n) {
        line = n;
        People.Person by = n.by == null ? null : People.of(n.by);
        name = by == null ? first : by.name;
        acts.speaks(n.by);
        said = 0;
        wait = 0;
        told = 0;
        hows = 0;
    }

    private void ask(People.Node n) {
        open = new ArrayList<People.Answer>();
        for (People.Answer a : n.answers) if (a.when.holds(facts)) open.add(a);
        asked = 0;
        weighty = Verdict.is(open);
        giving = -1;
        given = 0;
        if (open.isEmpty()) next();
        // Here nothing is chosen for us.
        else look(weighty ? null : "answer0");
    }

    private void answer(int i) {
        if (open == null || i >= open.size() || asked < .35f) return;
        if (weighty && given < 1) {
            if (giving != i) given = 0;
            giving = asked < Verdict.THINK ? -1 : i;
            look("answer" + i);
            return;
        }
        People.Answer a = open.get(i);
        if (!weighty && given < 1 && Verdict.grave(a)) {
            if (giving != i) given = 0;
            giving = i;
            look("answer" + i);
            return;
        }
        host.noise(weighty || Verdict.grave(a) ? "ui.verdict" : "ui.click", 1, 1);
        acts.said(at, nodes.get(at).answers.indexOf(a));
        open = null;
        back = a.back;
        row = -1;
        next();
    }

    private boolean full() {
        return line == null || told >= line.line.length();
    }

    /** Whether the next thing is ours to say. */
    private boolean ours() {
        return (back == null || row + 1 >= back.size()) && at + 1 < nodes.size() && nodes.get(at + 1).answers != null;
    }

    /** On with it: first to the end of the line, then to the next one. */
    private void on() {
        // It has not begun yet.
        if (at < 0) return;
        if (open != null) use();
        else if (!full()) {
            said = 9999;
            speak();
        } else next();
    }

    private void speak() {
        while (line != null && told < line.line.length() && told < said) {
            while (hows < line.how.size() && line.at.get(hows) <= told) {
                String how = line.how.get(hows++);
                // Somebody says nothing, for as long as it takes. Whoever is in a hurry need not wait for it.
                if (!how.equals("still")) acts.how(how);
                else if (said < 9999) {
                    said = told - 44;
                    return;
                }
            }
            char c = line.line.charAt(told++);
            if (said < 9999) {
                acts.letter(c);
                // A breath where there is a stop.
                boolean end = told < line.line.length() && line.line.charAt(told) == ' ';
                if (end && (c == '.' || c == '?' || c == '!')) said -= 9;
                else if (end && c == ',') said -= 4;
            }
        }
    }

    @Override
    protected void draw() {
        in = in();
        if (!leaving() && line != null && in > .5f) {
            said += step * 44;
            speak();
        }
        if (!leaving() && line != null && full()) {
            wait += step;
            if (open == null && wait > .12f && ours()) {
                at++;
                ask(nodes.get(at));
            }
        }
        if (open != null && weighty) {
            weigh();
            return;
        }
        int wide = Math.min(300, w - 58), x = Math.max(20, (w - wide) / 2 - w / 14), top = h - 74;
        // Dusk gathers at the foot of the picture, enough to read against.
        for (int i = 0; i < 32; i++) c.fill(0, h - 126 + i * 4, w, 4, Inks.alpha(0xFF0E0A12, in * Math.min(.84f, i * .036f)));
        c.push(0, 6 * (1 - in), in);
        Letters.QUILL.rimmed(c, name, x, top - 20, Inks.FLAME);
        Sheets.rule(c, x, top - 4, Math.min(wide, Letters.QUILL.width(name) + 40), Inks.alpha(Inks.PALE, .5f));
        float y = top + 3, end = 0;
        if (line != null) {
            // Laid out whole, then shown as far as it has got, so that no word jumps to the next line while it is being said.
            int left = full() ? 9999 : told;
            for (String s : Letters.PLAIN.wrap(line.line, wide)) {
                String part = part(s, left);
                Letters.PLAIN.draw(c, part, x, y, Inks.PALE, Inks.FLAME, 0xFF120D16);
                left -= s.length() + 1;
                end = Letters.PLAIN.width(part);
                y += 12;
                if (left <= 0) break;
            }
        }
        if (open != null) {
            asked += step;
            burns();
            y = top + 3 + 12 * Math.max(1, line == null ? 0 : Letters.PLAIN.wrap(line.line, wide).size()) + 3;
            // Up as far as it takes for all of them to be on the glass.
            float over = Math.max(0, y + open.size() * 13 - (h - 6));
            y -= over;
            if (over > 0) c.fill(x - 14, y - 2, wide + 20, open.size() * 13 + 4, 0xB0100B14);
            for (int i = 0; i < open.size(); i++) {
                final int n = i;
                float a = Math.max(0, Math.min(1, asked * 6 - i * .5f));
                String id = "answer" + i;
                boolean on = spot(id, x - 14, y - 2, wide + 20, 13, () -> answer(n));
                float k = warm(id);
                c.push(6 * (1 - a) + 3 * k, 0, a);
                if (on) c.pic(Sheets.flame(time, 3), x - 13, y - 5);
                float burnt = giving == i ? Math.min(1, given) : 0;
                Letters.PLAIN.draw(c, open.get(i).words, x, y, Inks.mix(Inks.mix(Inks.DIM, 0xFFFFFFFF, k), Inks.FLAME, burnt), Inks.FLAME, 0xFF120D16);
                if (Verdict.grave(open.get(i))) Verdict.line(c, time, x, y + 10, Letters.PLAIN.width(open.get(i).words), k, burnt);
                c.pop();
                y += 13;
            }
            if (given >= 1 && !leaving() && giving >= 0) answer(giving);
        } else if (full() && wait > .3f) {
            String key = host.key("key.hoard.talk");
            c.push(0, 0, Math.min(1, (wait - .3f) * 4));
            // After the last word, or under it if the glass ends there.
            boolean room = x + end + 8 + com.hoard.engine.glass.Keys.width(key) < w - 4;
            com.hoard.engine.glass.Keys.draw(c, key, Math.round(room ? x + end + 8 : x), Math.round(room ? y - 14 : y) + (int) (time * 2.4f) % 2, 1, false);
            c.pop();
        }
        c.pop();
    }

    /** How much of the answer that is being given has been. */
    private void burns() {
        boolean still = giving >= 0 && host.held() && ("answer" + giving).equals(on);
        float was = given;
        if (still) given += step / Verdict.BURNS;
        else if ((given -= step * 2.2f) <= 0) {
            given = 0;
            giving = -1;
        }
        if (still && was == 0) host.noise("ui.verdict.hold", 1, 1);
    }

    /** One question, and its two or three answers next to each other. One of them is given by holding on to it until it has burnt through, and letting go takes it back. */
    private void weigh() {
        asked += step;
        burns();
        Verdict v = new Verdict(c, w, h, time, in * Math.min(1, asked * 1.1f), asked);
        v.question(line == null ? "" : line.line);
        int n = open.size();
        v.answers(open);
        for (int i = 0; i < n; i++) {
            final int k = i;
            String id = "answer" + i;
            int x = v.left(i, n), wide = v.wide(n);
            spot(id, x, v.top() - 8, wide, h - v.top() - 10, () -> answer(k));
            v.answer(open.get(i).words, i, n, warm(id), giving == i ? given : 0, giving >= 0 && giving != i ? given : 0);
        }
        v.hint(giving >= 0);
        if (given >= 1 && !leaving()) answer(giving);
    }

    /** Whether we are being asked for something that cannot be taken back. */
    public boolean weighs() {
        return !over && open != null && weighty;
    }

    /** The first so many letters, with a star put back if that leaves one open. */
    private static String part(String s, int n) {
        if (n >= s.length()) return s;
        String p = s.substring(0, Math.max(0, n));
        return p.replaceAll("[^*]", "").length() % 2 == 1 ? p + "*" : p;
    }

    @Override
    public boolean click(float x, float y, int button) {
        if (open != null) return button == 0 && super.click(x, y, button);
        on();
        return true;
    }

    @Override
    public boolean key(char letter, int code) {
        if (open != null && letter >= '1' && letter <= '9') {
            answer(letter - '1');
            return true;
        }
        // E, space or enter.
        if (code == 57 || code == 28 || host.is("key.hoard.talk", letter, code)) {
            on();
            return true;
        }
        return false;
    }

    @Override
    public boolean stops() {
        return false;
    }

    /** Whether somebody's mouth ought to be moving. */
    public boolean speaking() {
        return !over && open == null && !full();
    }
}
