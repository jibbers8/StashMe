package com.hoard.engine.cast;

import java.util.HashMap;
import java.util.Map;

/** Finds the {@link Role} of a kind by its name: "goblin cutter" is played by a class called GoblinCutter in this package or one below. */
public final class Roles {
    private static final String[] WHERE = {"", "wyrm.", "goblin.", "goblins.", "dead.", "beast.", "beasts.", "folk.", "people.", "armour.", "foe.", "gilded.", "giant.", "giants.", "critter.", "undead."};
    private static final Map<String, Role> ALL = new HashMap<String, Role>();
    private static final Map<String, Act> ACTS = new HashMap<String, Act>();

    private Roles() {
    }

    /** For whoever would rather say it outright. */
    public static synchronized void put(String kind, Role r) {
        ALL.put(kind, r);
    }

    /** Whether somebody has made a body for this kind yet. */
    public static boolean has(String kind) {
        return !(of(kind) instanceof StandIn);
    }

    public static synchronized Role of(String kind) {
        Role r = ALL.get(kind);
        if (r != null) return r;
        StringBuilder b = new StringBuilder();
        for (String w : kind.split(" ")) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        for (int i = 0; i < WHERE.length && r == null; i++) try {
            r = (Role) Class.forName("com.hoard.engine.cast." + WHERE[i] + b).getConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            r = null;
        } catch (NoClassDefFoundError e) {
            r = null;
        } catch (Exception e) {
            throw new IllegalStateException(kind + " could not be made ready", e);
        }
        ALL.put(kind, r == null ? r = new StandIn(kind) : r);
        return r;
    }

    /** One of the things a kind can do. If its role has not learned it, something plain with the usual timing. */
    public static synchronized Act act(String kind, String name) {
        String key = kind + "/" + name;
        Act a = ACTS.get(key);
        if (a != null) return a;
        for (Act o : of(kind).acts()) if (o.name.equals(name)) a = o;
        if (a == null) a = new Act(name, .6, .75, 1.3, 2.4, 100);
        ACTS.put(key, a);
        return a;
    }
}
