package com.hoard.rpg.story;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** Reads a list in assets/hoard/words, a line at a time, leaving out the notes to ourselves. */
final class Texts {
    private Texts() {
    }

    static List<String> read(String name) {
        List<String> all = new ArrayList<String>();
        try {
            InputStream in = Texts.class.getResourceAsStream("/assets/hoard/words/" + name + ".txt");
            if (in == null) throw new IOException("not there");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String l; (l = r.readLine()) != null; ) if (!l.startsWith("/") && !l.trim().isEmpty()) all.add(l);
            r.close();
        } catch (IOException e) {
            throw new IllegalStateException("The words are missing from the mod: " + name, e);
        }
        return all;
    }

    /** Cut at the bars, each part trimmed, and at least so many of them. */
    static String[] parts(String l, int least) {
        String[] a = l.split("\\|", -1);
        String[] r = new String[Math.max(least, a.length)];
        for (int i = 0; i < r.length; i++) r[i] = i < a.length ? a[i].trim() : "";
        return r;
    }

    static String[] words(String l) {
        return l.trim().isEmpty() ? new String[0] : l.trim().split("\\s+");
    }
}
