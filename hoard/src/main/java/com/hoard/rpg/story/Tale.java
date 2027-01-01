package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How far one person's story has got: which quests are going on, what has been said, what has been done. The server has the true one and
 * the client a copy. It knows nothing of Minecraft; whatever reaches out of the story goes through {@link Hands}.
 */
public final class Tale implements Facts {
    /** What the story does to the world. */
    public interface Hands {
        void give(String id, int n);

        void take(String id);

        /** "do:", "spawn:" and "tell:". */
        void act(String what, String which);

        /** A quest has begun, moved on or ended. */
        void moved(Quests.Quest q, int step);

        int items(String id);
    }

    private final Map<String, Integer> steps = new LinkedHashMap<String, Integer>(), counts = new LinkedHashMap<String, Integer>();
    private final Set<String> flags = new LinkedHashSet<String>();
    /** Quests a later version of the game has and this one does not, as they stood: carried along for when the later one comes back. */
    private final Map<String, String> strange = new LinkedHashMap<String, String>();
    /** Each line of the journal that has been written, "road 3", the oldest first. */
    public final List<String> journal = new ArrayList<String>();
    /** The one the glass points at. */
    public String followed = "";
    public Hands hands;

    @Override
    public int step(String quest) {
        Integer n = steps.get(quest);
        return n == null ? 0 : n;
    }

    @Override
    public boolean flag(String name) {
        return flags.contains(name);
    }

    @Override
    public int items(String id) {
        return hands == null ? 0 : hands.items(id);
    }

    /** All that begin with this, without it. */
    public List<String> flags(String with) {
        List<String> l = new ArrayList<String>();
        for (String f : flags) if (f.startsWith(with)) l.add(f.substring(with.length()));
        return l;
    }

    public int count(String quest) {
        Integer n = counts.get(quest);
        return n == null ? 0 : n;
    }

    /** Those going on now, the main one first. */
    public List<Quests.Quest> going() {
        List<Quests.Quest> l = new ArrayList<Quests.Quest>();
        for (Quests.Quest q : Quests.all()) if (step(q.id) > 0) l.add(q);
        return l;
    }

    /** The one to show: what we chose to follow, or the main one. Null when there is nothing to do. */
    public Quests.Quest now() {
        if (step(followed) > 0) return Quests.of(followed);
        List<Quests.Quest> l = going();
        return l.isEmpty() ? null : l.get(0);
    }

    // ---- moving on

    /** Past the great hearth without anything having hatched in it: such a save was left at the wrong moment, and is given its dragon. */
    public boolean lostEgg(int stage) {
        int r = step("road");
        return stage == 0 && (r < 0 || r > 7);
    }

    /** It has been settled who sits in the high seat, and the morning has not come. */
    public boolean owesMorning() {
        return flag("freed.vesper") && !flag("dawn") && (flag("crown.mine") || flag("crown.maud") || flag("crown.none"));
    }

    /** What is to become of whoever is beaten, and the one of the two that is taken for granted if nobody was asked. */
    private static final String[][] JUDGED = {{"sorrel", "sorrel.hanged", "sorrel.spared"}, {"kiln", "kiln.loose", "kiln.slain"}, {"dirge", "dead.sworn", "dead.freed"}};

    /** Those who have been judged and of whom nobody has said that it is done: "felled.sorrel", "freed.kiln". */
    public List<String> waiting() {
        List<String> l = new ArrayList<String>();
        for (String w : flags("judged.")) if (!flag("felled." + w) && !flag("freed." + w)) l.add((w.equals("kiln") || w.equals("dirge") ? "freed." : "felled.") + w);
        return l;
    }

    public void raise(String flag) {
        flags.add(flag);
    }

    public void begin(String quest) {
        if (step(quest) == 0) go(quest, 1);
    }

    /** Only ever forwards. */
    public void go(String quest, int step) {
        int was = step(quest);
        if (was < 0 || step <= was) return;
        Quests.Quest q = Quests.of(quest);
        if (q.step(step) == null) {
            finish(quest);
            return;
        }
        steps.put(quest, step);
        counts.remove(quest);
        journal.add(quest + " " + step);
        if (hands != null) hands.moved(q, step);
        // Whoever does the great thing first has what he would have been given on the way to it.
        for (int i = was + 1; i <= step; i++) run(q.step(i).effects);
    }

    public void finish(String quest) {
        if (step(quest) < 0) return;
        steps.put(quest, -1);
        counts.remove(quest);
        if (followed.equals(quest)) followed = "";
        if (hands != null) hands.moved(Quests.of(quest), -1);
    }

    /** Something was done in the world. True if the story is any different for it. */
    public boolean heard(String deed, String to) {
        boolean any = false;
        boolean great = deed.equals("freed") || deed.equals("felled");
        if (deed.equals("cleared")) any = flags.add("cleared." + to.replaceFirst("^camp ", "").replace(' ', '.'));
        if (great || deed.equals("held") || deed.equals("judged")) any = flags.add(deed + "." + to);
        if (great) for (String[] j : JUDGED) if (j[0].equals(to) && !flag(j[1])) flags.add(j[2]);
        for (Quests.Quest q : Quests.all()) {
            int at = step(q.id);
            if (at < 0) continue;
            // Whoever goes and does the great thing first has done what led up to it.
            if (great) {
                if (at == 0 && q.main && waits(q, deed, to)) at = 1;
                any |= at > 0 && ahead(q, at);
                continue;
            }
            if (at == 0) continue;
            for (int i = Math.max(1, at); i <= q.steps.size(); i++) {
                Quests.Step s = q.step(i);
                if (!s.is(deed, to)) break;
                any = true;
                if (s.many > 1 && count(q.id) + 1 < s.many) counts.put(q.id, count(q.id) + 1);
                else go(q.id, i + 1);
                break;
            }
        }
        // What was done before anybody asked for it counts when they do.
        return any | already();
    }

    /** What begins when others are over, whoever forgot to say so. */
    private static final String[][] AFTER = {{"coat", "road"}, {"fire", "coat"}, {"dead", "coat"}, {"siege", "fire", "dead"}, {"sun", "siege"}};

    private static boolean waits(Quests.Quest q, String deed, String to) {
        for (Quests.Step s : q.steps) if (s.is(deed, to)) return true;
        return false;
    }

    /** As far on as the last of the great ones in it that are beaten, one after another: whoever is still sitting there is not passed by. */
    private boolean ahead(Quests.Quest q, int at) {
        int to = 0;
        for (int i = at; i <= q.steps.size(); i++) {
            Quests.Step s = q.step(i);
            if (!s.great()) continue;
            if (!flag(s.deed + "." + s.to)) break;
            to = i + 1;
        }
        if (to == 0) return false;
        go(q.id, to);
        return true;
    }

    /** A camp may have been cleared, or a dragon killed, before the quest that wants it began. */
    public boolean already() {
        boolean any = false;
        for (String[] a : AFTER) {
            boolean all = step(a[0]) == 0;
            for (int i = 1; i < a.length; i++) all &= step(a[i]) < 0;
            if (!all) continue;
            begin(a[0]);
            any = true;
        }
        for (Quests.Quest q : Quests.all()) {
            Quests.Step s = q.step(step(q.id));
            if (s == null) continue;
            if (ahead(q, step(q.id))) {
                any = true;
                continue;
            }
            if (s.deed.equals("held") && flag("held." + s.to) || s.deed.equals("cleared") && flag("cleared." + s.to.replaceFirst("^camp ", "").replace(' ', '.')) || s.deed.equals("learned") && flag(s.where.replace(' ', '.'))) {
                go(q.id, step(q.id) + 1);
                any = true;
            }
        }
        return any;
    }

    /**
     * One country, one story: whatever a friend's tale knows and this one does not is written into this one. Nothing is handed over for it and
     * nothing happens, for it has happened already. What was bought, or found by the way, one of us bought or found. The quests that are further on now come back.
     */
    public List<String> join(Tale o) {
        List<String> on = new ArrayList<String>();
        for (Map.Entry<String, Integer> e : o.steps.entrySet()) {
            String q = e.getKey();
            int mine = step(q), theirs = e.getValue();
            if (mine < 0) continue;
            if (theirs < 0 || theirs > mine) {
                steps.put(q, theirs);
                counts.remove(q);
                if (theirs < 0 && followed.equals(q)) followed = "";
                on.add(q);
            }
            if (theirs == step(q) && o.count(q) > count(q)) counts.put(q, o.count(q));
        }
        for (String f : o.flags) if (!f.startsWith("bought.") && !f.startsWith("got.")) flags.add(f);
        for (String j : o.journal) if (!journal.contains(j)) journal.add(j);
        return on;
    }

    /**
     * Somebody is being talked to, and this far he has got: each thing that happens is told as we come to it. Two of us may be hearing it at
     * once, and what it gives it gives to both, so it is given once. True when it is over.
     */
    public boolean said(People.Say s, int node, int answer) {
        if (node >= s.nodes.size()) {
            if (s.when.once) raise("said." + s.id);
            return true;
        }
        People.Node n = s.nodes.get(node);
        if (!s.when.holds(this) || s.when.once && flag("said." + s.id)) return false;
        if (n.effects != null) {
            // What is said only once has been said as soon as anything came of it, whether or not one stays for the last word.
            if (s.when.once) raise("said." + s.id);
            run(n.effects);
        } else if (n.answers != null && answer >= 0 && answer < n.answers.size() && n.answers.get(answer).when.holds(this)) run(n.answers.get(answer).effects);
        return false;
    }

    /** Whatever people and things do: see the top of people.txt. */
    public void run(String[] effects) {
        for (String e : effects) {
            if (e.startsWith("+")) {
                raise(e.substring(1));
                continue;
            }
            int at = e.indexOf(':');
            String what = e.substring(0, at), to = e.substring(at + 1);
            if (what.equals("give")) {
                String[] w = to.split("\\.");
                boolean many = w[w.length - 1].matches("\\d+");
                int n = many ? Integer.parseInt(w[w.length - 1]) : 1;
                if (hands != null) hands.give(many ? to.substring(0, to.lastIndexOf('.')) : to, n);
                if (w[0].equals("item")) heard("took", "item." + w[1]);
            } else if (what.equals("take")) {
                if (hands != null) hands.take(to);
            } else if (what.equals("step")) go(to.substring(0, to.indexOf('=')), Integer.parseInt(to.substring(to.indexOf('=') + 1)));
            else if (what.equals("begin")) begin(to);
            else if (what.equals("finish")) finish(to);
            else if (what.equals("count")) heard(to, "");
            else if (what.equals("tell")) heard(to.substring(0, to.indexOf(',')), to.substring(to.indexOf(',') + 1));
            else if (hands != null) hands.act(what, to);
        }
        already();
    }

    /**
     * A tale from before the realm, as it would stand now. Of its five great quests the first is the same; what Hawthorn took is a hunt by the
     * way; the other three have people in them whom nobody had met. Whoever has killed a dragon has killed it, and finds its lord still sitting
     * there. Whoever has seen the morning has seen it, and everything is settled.
     */
    public static String carried(String s) {
        if (!s.contains("s road ") || s.contains("f realm\n")) return s;
        StringBuilder b = new StringBuilder();
        boolean road = s.contains("s road -1\n"), over = s.contains("f freed.vesper\n") || s.contains("f dawn\n"), green = s.contains("f freed.hawthorn\n");
        for (String l : s.split("\n")) if (!l.matches("([sc] (spring|dead|fire|sun) |j (spring|dead|fire|sun) |w (spring|dead|fire|sun)$).*")) b.append(l).append('\n');
        b.append("f realm\n");
        if (s.contains("f freed.dirge\n")) b.append("f dead.freed\nf old.dirge\n");
        if (s.contains("f freed.kiln\n")) b.append("f kiln.slain\nf old.kiln\n");
        if (green) b.append("s hunt ").append(s.contains("s spring -1\n") || over ? -1 : Quests.of("hunt").steps.size()).append('\n');
        if (over) {
            for (String q : new String[]{"coat", "fire", "dead", "siege", "sun"}) b.append("s ").append(q).append(" -1\n");
            for (String w : new String[]{"sorrel", "hald", "fenn", "orla", "amaranth"}) b.append("f felled.").append(w).append('\n');
            b.append("f freed.vesper\nf prince.kind\nf crown.maud\n");
        } else if (road) b.append("s coat 1\nj coat 1\n");
        return b.toString();
    }

    // ---- kept as one line of words, for saving and for sending

    public String write() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Integer> e : steps.entrySet()) b.append("s ").append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        for (Map.Entry<String, String> e : strange.entrySet()) b.append("s ").append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        for (Map.Entry<String, Integer> e : counts.entrySet()) b.append("c ").append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        for (String f : flags) b.append("f ").append(f).append('\n');
        for (String j : journal) b.append("j ").append(j).append('\n');
        if (!followed.isEmpty()) b.append("w ").append(followed).append('\n');
        return b.toString();
    }

    public void read(String s) {
        steps.clear();
        strange.clear();
        counts.clear();
        flags.clear();
        journal.clear();
        followed = "";
        for (String l : s.split("\n")) {
            if (l.length() < 3) continue;
            String r = l.substring(2);
            int sp = r.lastIndexOf(' ');
            try {
                switch (l.charAt(0)) {
                    case 's':
                        // A quest that this version of the game does not have does nothing in it, and a step is forgotten.
                        if (!Quests.has(r.substring(0, sp))) strange.put(r.substring(0, sp), r.substring(sp + 1));
                        else steps.put(r.substring(0, sp), Math.min(Integer.parseInt(r.substring(sp + 1)), Quests.of(r.substring(0, sp)).steps.size()));
                        break;
                    case 'c':
                        counts.put(r.substring(0, sp), Integer.parseInt(r.substring(sp + 1)));
                        break;
                    case 'f':
                        flags.add(r);
                        break;
                    case 'j':
                        journal.add(r);
                        break;
                    case 'w':
                        followed = r;
                        break;
                    default:
                }
            } catch (RuntimeException e) {
                // One bad line is not worth losing the rest for.
            }
        }
        // No great quest is past somebody who is still sitting there: the Queen once thanked people for a morning that had not come, and then there was nothing left to do.
        for (Quests.Quest q : Quests.all()) for (int i = 1; q.main && i <= q.steps.size(); i++) {
            Quests.Step d = q.step(i);
            if (!d.great() || flag(d.deed + "." + d.to) || step(q.id) >= 0 && step(q.id) <= i) continue;
            steps.put(q.id, i);
            counts.remove(q.id);
            for (int k = i + 1; k <= q.steps.size(); k++) journal.remove(q.id + " " + k);
        }
    }
}
