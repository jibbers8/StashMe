package com.hoard.rpg.story;

import com.hoard.engine.land.Places;
import com.hoard.rpg.Weapon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the story has handed out so far, by name: "chest.10", "finish:tuesday", "step:fire=7", "quest:spring=5". Whoever was away when it was given is given it
 * when he comes back, once, for his own save remembers the names. What was bought, forged, picked up by the way or won is not in it.
 */
public final class Handed {
    private Handed() {
    }

    /** All of it, for a tale that stands where this one does: the name, and what one is given for it ("weapon.floe", "point.1"). */
    public static Map<String, List<String>> due(Tale t, Places places) {
        Map<String, List<String>> all = new LinkedHashMap<String, List<String>>();
        for (Things.Thing h : Things.all(places)) put(all, t, h.effects, null);
        for (People.Person p : People.all()) for (People.Say s : p.says) for (People.Node n : s.nodes) {
            String said = s.when.once ? "said." + s.id : null;
            put(all, t, n.effects, said);
            if (n.answers != null) for (People.Answer a : n.answers) put(all, t, a.effects, null);
        }
        for (Quests.Quest q : Quests.all()) for (int i = 1; i <= q.steps.size(); i++) if (reached(t, q.id, i)) put(all, "quest:" + q.id + "=" + i, q.step(i).effects);
        return all;
    }

    private static boolean reached(Tale t, String quest, int step) {
        return t.step(quest) < 0 || t.step(quest) >= step;
    }

    /** By whatever these effects leave behind in the tale one can tell whether they have happened. */
    private static void put(Map<String, List<String>> all, Tale t, String[] effects, String said) {
        if (effects == null) return;
        String name = null;
        for (String e : effects) {
            boolean there = false;
            if (e.startsWith("+")) there = t.flag(e.substring(1));
            else if (e.startsWith("finish:")) there = t.step(e.substring(7)) < 0;
            else if (e.startsWith("step:")) {
                int at = e.indexOf('=');
                there = reached(t, e.substring(5, at), Integer.parseInt(e.substring(at + 1)));
            } else continue;
            if (!there) return;
            if (name == null) name = e.startsWith("+") ? e.substring(1) : e;
        }
        if (name == null && said != null && t.flag(said)) name = said;
        if (name != null) put(all, name, effects);
    }

    private static void put(Map<String, List<String>> all, String name, String[] effects) {
        // Of two ways to the same end one is as good as the other.
        if (all.containsKey(name)) return;
        List<String> l = new ArrayList<String>();
        // Items belong to the story itself, and are carried by everybody or nobody.
        for (String e : effects) if (e.startsWith("give:") && !e.startsWith("give:item.")) l.add(e.substring(5));
        if (!l.isEmpty()) all.put(name, l);
    }

    /** What somebody has missed who has had those already. */
    public static List<String> missed(Map<String, List<String>> due, java.util.Collection<String> had) {
        List<String> l = new ArrayList<String>();
        for (Map.Entry<String, List<String>> e : due.entrySet()) if (!had.contains(e.getKey())) l.addAll(e.getValue());
        return l;
    }

    /** How good the first weapon is of somebody who begins here: once better for the road behind him, and once for each of the great matters after it. */
    public static int level(Tale t) {
        int n = 0;
        for (Quests.Quest q : Quests.all()) if (q.main && t.step(q.id) < 0) n++;
        return Math.min(Weapon.MOST, n);
    }
}
