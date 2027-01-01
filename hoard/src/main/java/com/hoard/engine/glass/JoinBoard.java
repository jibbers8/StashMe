package com.hoard.engine.glass;

import java.util.List;

/** The page on the title: who has left a door open near by, and a line for an address. */
public final class JoinBoard extends Board {
    public interface Acts {
        /** Whose doors are open, by name. */
        List<String> found();

        /** And where the door of that one is. */
        String where(int found);

        /** What this key puts on the line at once, or null if it is an ordinary one. */
        String pasted(int code);

        /** There is nothing to listen for any more. */
        void deaf();

        /** It is dark: now. */
        void knock(String address);
    }

    private final Acts acts;
    private String typed, to;
    /** Into the dark, and then we knock. */
    private float out = -1;
    /** What stands there is from last time, and gives way to the first letter. */
    private boolean old = true;

    public JoinBoard(String last, Acts acts) {
        typed = last == null ? "" : last;
        this.acts = acts;
    }

    private void go(String address) {
        if (address.trim().isEmpty()) {
            host.noise("ui.deny", .8f, 1);
            return;
        }
        acts.deaf();
        host.noise("ui.open", .8f, 1);
        if (out >= 0) return;
        to = address.trim();
        out = 0;
    }

    @Override
    protected void draw() {
        float in = in();
        c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
        int pw = 230, ph = 172, x = (w - pw) / 2, y = (h - ph) / 2;
        c.push(0, 8 * (1 - in), in);
        c.pic(Sheets.vellum(pw, ph, 32), x, y);
        Letters.QUILL.middle(c, "Whose country?", w / 2, y + 12, Inks.WAX);
        Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
        List<String> l = acts.found();
        if (l.isEmpty()) {
            String dots = "...".substring(0, 1 + (int) (time * 2) % 3);
            Letters.PLAIN.draw(c, "Listening for an open door near by" + dots, x + 20, y + 44, Inks.INK_FAINT);
            Letters.PLAIN.draw(c, "A friend opens theirs with Escape,", x + 20, y + 58, Inks.INK_FAINT);
            Letters.PLAIN.draw(c, "Let friends in.", x + 20, y + 69, Inks.INK_FAINT);
        }
        for (int i = 0; i < l.size() && i < 3; i++) {
            final int k = i;
            String id = "found" + i;
            int ly = y + 40 + i * 19;
            boolean hot = spot(id, x + 14, ly - 3, pw - 28, 18, () -> go(acts.where(k)));
            float m = warm(id);
            if (m > .05f) c.pic(Sheets.flame(time, i), x + 20, ly, Inks.alpha(-1, m));
            Letters.QUILL.draw(c, Letters.QUILL.head(l.get(i), pw - 54), x + 34, ly, hot ? Inks.INK : Inks.INK_SOFT);
        }
        Letters.PLAIN.draw(c, "Or an address:", x + 20, y + 103, Inks.INK_SOFT);
        boolean line = spot("line", x + 18, y + 113, pw - 36, 16, () -> go(typed));
        c.fill(x + 18, y + 128, pw - 36, 1, line ? Inks.WAX : Inks.INK_FAINT);
        // Of a long one the end is to be seen, where one writes.
        Letters.PLAIN.draw(c, Letters.PLAIN.tail(typed, pw - 44) + (time % 1 < .55f ? "|" : ""), x + 20, y + 117, Inks.INK);
        boolean knock = spot("knock", x + 30, y + ph - 30, 70, 19, () -> go(typed)), back = spot("back", x + pw - 100, y + ph - 30, 70, 19, () -> {
            back();
            host.close();
        });
        Letters.QUILL.middle(c, "Knock", x + 65, y + ph - 27, knock ? Inks.INK : Inks.INK_SOFT);
        Letters.QUILL.middle(c, "Back", x + pw - 65, y + ph - 27, back ? Inks.INK : Inks.INK_SOFT);
        c.pop();
        if (on == null && time > .1f) look(l.isEmpty() ? "line" : "found0");
        if (out < 0) return;
        out += step * 4;
        c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, Math.min(1, out)));
        if (out > 1.1f && to != null) {
            String there = to;
            to = null;
            acts.knock(there);
        }
    }

    @Override
    protected boolean bows() {
        return out < 0;
    }

    @Override
    public boolean key(char letter, int code) {
        if (code == 14) {
            old = false;
            if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
            return true;
        }
        String all = acts.pasted(code);
        if (all == null) return write(letter);
        for (char k : all.toCharArray()) write(k);
        return true;
    }

    private boolean write(char k) {
        if (k <= ' ' || k > '~' || !old && typed.length() > 60) return false;
        typed = old ? "" + k : typed + k;
        old = false;
        look("line");
        return true;
    }

    @Override
    public boolean back() {
        acts.deaf();
        return false;
    }
}
