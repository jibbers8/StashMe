package com.riftfall.client;

import com.riftfall.core.Status;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** What the words with a capital mean. A card may say that something Bleeds without anybody ever having been told what that does. */
final class Terms {
    /** Each status with the ways of writing it. */
    private static final Object[][] KNOWN = {
            {Status.BURN, "burn"}, {Status.CHILL, "chill"}, {Status.FROZEN, "freez", "frozen"}, {Status.BLEED, "bleed"}, {Status.HEX, "hex"}, {Status.STUN, "stun"}};

    private Terms() {}

    /** A line for each one used in this text, in the order above. */
    static List<String> of(Collection<String> text) {
        List<String> out = new ArrayList<String>();
        StringBuilder all = new StringBuilder();
        for (String s : text) all.append(s.toLowerCase(Locale.ROOT)).append('\n');
        for (Object[] k : KNOWN) {
            Status t = (Status) k[0];
            for (int i = 1; i < k.length; i++)
                if (all.indexOf((String) k[i]) >= 0) {
                    out.add(t.label + ": " + t.text);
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
