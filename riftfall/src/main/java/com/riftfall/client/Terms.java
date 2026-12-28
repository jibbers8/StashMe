package com.riftfall.client;

import com.riftfall.core.Status;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** What the words with a capital mean. A card may say that something Bleeds without anybody ever having been told what that does. */
final class Terms {
    /** Each status, the gist of it for where there is only room for that, and the ways of writing it. */
    private static final Object[][] KNOWN = {
            {Status.BURN, "keeps hurting. Stacks to 8.", "burn"},
            {Status.CHILL, "slows them. The fifth Freezes.", "chill"},
            {Status.FROZEN, "cannot move or hit you.", "freez", "frozen"},
            {Status.BLEED, "keeps hurting. Stacks to 5.", "bleed"},
            {Status.HEX, "takes 25% more damage.", "hex"},
            {Status.STUN, "cannot move or hit you.", "stun"}};

    private Terms() {}

    /** A line for each one used in this text, in the order above. */
    /** In full, unless there are so many that nobody would get to the end. */
    static List<String> of(Collection<String> text) {
        List<String> all = of(text, false);
        return all.size() > 2 ? of(text, true) : all;
    }

    static List<String> of(Collection<String> text, boolean brief) {
        List<String> out = new ArrayList<String>();
        StringBuilder all = new StringBuilder();
        for (String s : text) all.append(s.toLowerCase(Locale.ROOT)).append('\n');
        for (Object[] k : KNOWN) {
            Status t = (Status) k[0];
            for (int i = 2; i < k.length; i++)
                if (all.indexOf((String) k[i]) >= 0) {
                    out.add(t.label + ": " + (brief ? k[1] : t.text));
                    break;
                }
        }
        return out;
    }

    static List<String> with(List<String> tip) {
        List<String> more = of(tip);
        // A story stays last.
        int at = tip.size();
        while (at > 0 && tip.get(at - 1).startsWith("\u00a77")) at--;
        tip.addAll(at, more);
        return tip;
    }
}
