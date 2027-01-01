package com.hoard.engine.glass;

import java.util.ArrayList;
import java.util.List;

/** The world held still, unless there are friends in it, and what one might want while it is. */
public final class PauseBoard extends Board {
    public interface Acts {
        /** Whether the country is ours. In somebody else's the door is theirs. */
        boolean ours();

        /** Whether ours stands open. */
        boolean open();

        /** Opens it. False if that did not go. */
        boolean let();

        /** What a friend has to type whose game does not find ours by itself. */
        String address();

        /** Whether this is a moment to look into the pack. */
        boolean pack();

        /** "settings", "pack", "home", and "leave", which is asked when it is dark already. */
        void act(String id);
    }

    private final Acts acts;
    private boolean stuck;
    private float leaving = -1;
    private boolean gone;

    public PauseBoard(Acts acts) {
        this.acts = acts;
    }

    private int more() {
        return acts.open() ? 24 : stuck ? 12 : 0;
    }

    @Override
    protected void draw() {
        float in = in();
        c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
        int more = more();
        if (time <= step) wasMore = more;
        if (more != wasMore) {
            old = wasMore;
            grown = 0;
        }
        wasMore = more;
        grown += step;
        // The smaller leaf is still there while the larger one is laid over it.
        if (fall(grown) > 0) ghost(() -> leaf(in * fall(grown), in, old));
        leaf(in * rise(grown), in, more);
        if (on == null && time > .1f) look("on");
        if (leaving >= 0) {
            leaving += step * 2.4f;
            c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, leaving));
            if (leaving > 1.1f && !gone) {
                gone = true;
                leaving = 1.05f;
                acts.act("leave");
            }
        }
    }

    private int wasMore, old;
    private float grown = 9;

    private void leaf(float seen, float in, int more) {
        boolean ours = acts.ours();
        List<String[]> l = new ArrayList<String[]>();
        l.add(new String[]{"on", "Carry on"});
        if (ours) l.add(new String[]{"friends", "Let friends in"});
        l.add(new String[]{"settings", "Settings"});
        if (acts.pack()) l.add(new String[]{"pack", "Pack"});
        l.add(new String[]{"home", "Back to the last hearth"});
        l.add(new String[]{"leave", ours ? "Save and leave" : "Leave"});
        int pw = Math.min(186, w - 8), ph = 55 + l.size() * 21 + more, x = (w - pw) / 2, y = (h - ph) / 2;
        c.push(0, 8 * (1 - in), seen);
        c.pic(Sheets.vellum(pw, ph, 31), x, y);
        Letters.QUILL.middle(c, "A moment's peace", w / 2, y + 12, Inks.WAX);
        Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
        int ly = y + 21;
        for (int i = 0; i < l.size(); i++) {
            final String id = l.get(i)[0], words = l.get(i)[1];
            ly += 21;
            if (id.equals("friends") && more == 24) {
                Letters.PLAIN.middle(c, "Your door is open. They find it", w / 2, ly, Inks.INK_SOFT);
                Letters.PLAIN.middle(c, "by themselves, or at", w / 2, ly + 11, Inks.INK_SOFT);
                Letters.PLAIN.middle(c, acts.address(), w / 2, ly + 22, Inks.WAX);
                ly += 24;
                continue;
            }
            int lw = Letters.QUILL.width(words);
            boolean hot = spot(id, x + 12, ly - 4, pw - 24, 20, () -> act(id));
            float m = warm(id);
            if (m > .05f) c.pic(Sheets.flame(time, i), (w - lw) / 2 - 13, ly, Inks.alpha(-1, m));
            Letters.QUILL.draw(c, words, (w - lw) / 2, ly, hot ? Inks.INK : Inks.INK_SOFT);
            if (id.equals("friends") && more > 0) {
                Letters.PLAIN.middle(c, "It would not open. Try again.", w / 2, ly + 18, Inks.WAX);
                ly += more;
            }
        }
        c.pop();
    }

    @Override
    protected boolean bows() {
        return leaving < 0;
    }

    private void act(String id) {
        host.noise(id.equals("friends") && stuck ? "ui.deny" : "ui.click", .6f, 1);
        if (id.equals("on")) host.close();
        else if (id.equals("friends")) {
            stuck = !acts.let();
            // That line is gone now.
            if (!stuck) on = null;
        } else if (id.equals("leave")) leaving = 0;
        else {
            // For whoever has got in somewhere and cannot get out. Not out of a fight.
            acts.act(id);
            if (id.equals("home")) host.close();
        }
    }
}
