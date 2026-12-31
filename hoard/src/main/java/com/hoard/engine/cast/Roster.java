package com.hoard.engine.cast;

import java.util.HashMap;
import java.util.Map;

/** Finds the {@link Role} for a name: "goblin cutter" is the class GoblinCutter, here or in one of the packages below. One of each is made, the first time it is asked for. */
public final class Roster {
    private Roster() {
    }

    private static final String[] WHERE = {"", "people.", "wyrm.", "beasts."};
    private static final Map<String, Role> MADE = new HashMap<String, Role>();

    /** Null if there is nobody of that name. */
    public static synchronized Role role(String name) {
        if (MADE.containsKey(name)) return MADE.get(name);
        StringBuilder b = new StringBuilder();
        for (String w : name.split("[ .]")) if (!w.isEmpty()) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        Role r = null;
        for (String w : WHERE) {
            try {
                Class<?> c = Class.forName("com.hoard.engine.cast." + w + b);
                if (!Role.class.isAssignableFrom(c)) continue;
                r = (Role) c.newInstance();
                break;
            } catch (ClassNotFoundException e) {
                // Then it is in the next place.
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(name, e);
            }
        }
        if (r == null) r = People.find(name);
        MADE.put(name, r);
        return r;
    }

    public static Act act(Role r, String name) {
        for (Act a : r.acts()) if (a.name.equals(name)) return a;
        return null;
    }
}
