package com.hoard.rpg;

import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Tale;

import java.util.Arrays;
import java.util.List;

/** For the walkers of the tests: what there is to be done about each of the great ones, as their fights do it. */
final class Lords {
    static final List<String> ALL = Arrays.asList("sorrel", "hald", "kiln", "fenn", "dirge", "orla", "amaranth");

    private Lords() {
    }

    static boolean dragon(String who) {
        return who.equals("kiln") || who.equals("dirge");
    }

    static String over(String who) {
        return (dragon(who) ? "freed" : "felled");
    }

    /** Whether he is where he is to be found: one has come in where he sits, or he has come out. */
    static boolean there(Tale t, String who, java.util.Collection<String> opened) {
        if (t.flag(over(who) + "." + who) || t.step("road") >= 0 && t.step("road") < 2) return false;
        switch (who) {
            case "sorrel": return true;
            case "fenn": return t.flag("felled.sorrel");
            case "hald": return opened.contains("hall");
            case "kiln": return t.flag("felled.hald");
            case "dirge": return opened.contains("lair dirge");
            case "orla": return t.step("siege") == 5;
            default: return t.step("siege") < 0;
        }
    }

    /** "met": he has something to say first. "fight": he is beaten, now. "judge": he is down, and waits. "over": it has been said, and is done. */
    static String next(Tale t, String who) {
        if (t.flag("judged." + who)) return "over";
        if (t.flag("down." + who)) return "judge";
        return People.of("lord." + who).news(t) != null ? "met" : "fight";
    }
}
