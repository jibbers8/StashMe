package com.hoard.engine.glass;

import java.util.List;

/** Everything that can be set, a few at a time, changed at once and never asking to be sure. */
public class SettingsBoard extends Board {
    public static final class Group {
        public final String name;
        /** What there is on this page, for as long as no one line of it is looked at. */
        public final String says;
        public final List<Option> options;

        public Group(String name, List<Option> options) {
            this(name, "", options);
        }

        public Group(String name, String says, List<Option> options) {
            this.name = name;
            this.says = says;
            this.options = options;
        }
    }

    /** One of the game's keys. */
    public interface KeyLine {
        String label();

        String key();

        void set(int code);

        /** Back to what it was at first. */
        void usual();

        /** What else is on the same key, or null. */
        String clash();
    }

    private final List<Group> groups;
    private final List<KeyLine> keys;
    private final Runnable done;
    private int group, scroll, rows = 1;
    private String dragging;
    private KeyLine asking;
    /** How far down its grip the bar beside the keys is held. */
    private float held;

    public SettingsBoard(List<Group> groups, List<KeyLine> keys, Runnable done) {
        this.groups = groups;
        this.keys = keys;
        this.done = done;
    }

    private int tabs() {
        return groups.size() + 1;
    }

    private String tab(int i) {
        return i < groups.size() ? groups.get(i).name : "Keys";
    }

    /** Whether the way the world looks is what is being chosen, so that it can be shown both ways at once. */
    @Override
    public boolean halves() {
        return comparing();
    }

    public boolean comparing() {
        return peek > .02f;
    }

    /** How far the leaf has got out of the way of the picture, and how long the choice has been looked at. */
    private float peek, looked;

    private float left;

    @Override
    protected void draw() {
        int pw = Math.min(w - 16, 330), ph = Math.min(h - 16, 218), x = (w - pw) / 2, y = (h - ph) / 2;
        left = x;
        float in = in();
        boolean look = on != null && on.startsWith("look/") && group < groups.size();
        looked = look ? looked + step : 0;
        peek += ((looked > .3f ? 1 : 0) - peek) * Math.min(1, step * 9);
        c.push(0, 10 * (1 - in), in * (1 - peek));
        c.pic(Sheets.vellum(pw, ph, 11), x, y);
        int tx = x + 14;
        for (int i = 0; i < tabs(); i++) {
            final int k = i;
            String s = tab(i);
            int tw = Letters.QUILL.width(s);
            boolean hot = spot("tab" + i, tx - 4, y + 7, tw + 8, 20, () -> turn(k));
            int ink = i == group ? Inks.WAX : hot ? Inks.INK : Inks.INK_FAINT;
            Letters.QUILL.draw(c, s, tx, y + 11, ink);
            if (i == group) c.fill(tx, y + 26, tw, 2, Inks.WAX);
            tx += tw + 14;
        }
        c.fill(x + 10, y + 28, pw - 20, 1, Inks.VELLUM_EDGE);
        String says = group < groups.size() ? options(x + 14, y + 36, pw - 28, ph - 72) : keys(x + 14, y + 35, pw - 28, ph - 70);
        String out = "Done";
        int ow = Letters.QUILL.width(out) + 24;
        List<String> lines = Letters.PLAIN.wrap(says, pw - ow - 34);
        for (int i = 0; i < lines.size(); i++) Letters.PLAIN.draw(c, lines.get(i), x + 14, y + ph - 14 - lines.size() * 6 + i * 11, Inks.INK_SOFT);
        boolean hot = spot("done", x + pw - ow - 10, y + ph - 27, ow, 20, () -> back());
        c.pic(Sheets.wax(ow, 20, 5), x + pw - ow - 10, y + ph - 27, hot ? -1 : 0xFFE0D4D4);
        Letters.QUILL.draw(c, out, x + pw - ow + 2, y + ph - 23, hot ? 0xFFFFF3DC : 0xFFF0D8BC);
        c.pop();
        if (comparing()) {
            // Only the row itself stays, and the same place twice over: as it is on one side, as it could be on the other.
            c.push(0, 0, peek);
            c.fill(w / 2 - 1, 0, 1, h, 0xFF17111A);
            c.fill(w / 2, 0, 1, h, Inks.PALE);
            Option o = null;
            if (group < groups.size()) for (Option q : groups.get(group).options) if (q.id.equals("look")) o = q;
            if (o != null) {
                Letters.QUILL.rimmed(c, o.names[0], w / 2 - 12 - Letters.QUILL.width(o.names[0]), 12, Math.round(o.get()) == 0 ? Inks.FLAME : Inks.PALE);
                Letters.QUILL.rimmed(c, o.names[1], w / 2 + 12, 12, Math.round(o.get()) == 1 ? Inks.FLAME : Inks.PALE);
                c.pic(Sheets.vellum(pw, 30, 12), x, rowAt - 10);
                row(o, x + 14, rowAt, pw - 28, 22, true);
            }
            c.pop();
        }
    }

    private void turn(int k) {
        group = k;
        scroll = 0;
        asking = null;
        host.noise("ui.page", .6f, 1);
    }

    private String options(int x, int y, int pw, int ph) {
        List<Option> l = groups.get(group).options;
        String says = groups.get(group).says;
        int each = Math.min(22, ph / Math.max(1, l.size()));
        for (final Option o : l) {
            if (on != null && on.startsWith(o.id + "/")) says = o.says();
            if (o.id.equals("look")) rowAt = y;
            row(o, x, y, pw, each, false);
            y += each;
        }
        return says;
    }

    private int rowAt;

    private void row(final Option o, int x, int y, int pw, int each, boolean only) {
        int cw = 150, cx = x + pw - cw;
        boolean any = on != null && on.startsWith(o.id + "/");
        if (any && !only) c.fill(x - 4, y - 3, pw + 8, each - 3, 0x28A07F54);
        Letters.PLAIN.draw(c, o.label, x, y + 3, any ? Inks.INK : Inks.INK_SOFT);
        if (o.names != null) {
            int now = Math.round(o.get()), bw = (cw - 2 * (o.names.length - 1)) / o.names.length;
            for (int i = 0; i < o.names.length; i++) {
                final int k = i;
                int bx = cx + i * (bw + 2);
                boolean hot = spot(o.id + "/" + i, bx, y - 2, bw, 16, () -> {
                    o.set(k);
                    host.noise("ui.click", .6f, 1);
                });
                c.fill(bx, y - 1, bw, 13, i == now ? Inks.INK : hot ? 0x50836A54 : 0x24836A54);
                if (i == now) c.fill(bx, y + 11, bw, 1, Inks.WAX);
                if (hot && i != now) c.fill(bx, y + 11, bw, 1, Inks.INK_SOFT);
                Letters.PLAIN.middle(c, o.names[i], bx + bw / 2, y + 2, i == now ? Inks.VELLUM_LIGHT : Inks.INK_SOFT);
            }
        } else {
            final int sx = cx, sw = cw - 30;
            boolean hot = spot(o.id + "/s", sx - 3, y - 2, sw + 6, 16, () -> {
                dragging = o.id;
                slide(o, sx, sw);
            });
            if (o.id.equals(dragging)) slide(o, sx, sw);
            float v = o.get();
            c.fill(sx, y + 5, sw, 3, Inks.INK);
            c.fill(sx + 1, y + 6, (sw - 2) * v, 1, Inks.WAX_LIGHT);
            int k = sx + Math.round((sw - 7) * v);
            c.pic(Sheets.wax(9, 11, 3), k - 1, y + 1, hot || o.id.equals(dragging) ? -1 : 0xFFDCCCCC);
            Letters.PLAIN.draw(c, o.shown(), cx + cw - Letters.PLAIN.width(o.shown()), y + 3, Inks.INK_SOFT);
        }
    }

    private void slide(Option o, int sx, int sw) {
        o.set(Math.max(0, Math.min(1, (mx - sx - 3) / (sw - 7))));
    }

    @Override
    public void drop() {
        if (dragging != null) host.noise("ui.click", .5f, 1);
        dragging = null;
    }

    @Override
    public void go(int way) {
        if ((way == LEFT || way == RIGHT) && on != null && on.endsWith("/s")) {
            for (Group g : groups) for (Option o : g.options) if (on.equals(o.id + "/s")) {
                o.set(Math.max(0, Math.min(1, o.get() + (way == LEFT ? -.05f : .05f))));
                return;
            }
        }
        if ((way == UP || way == DOWN) && on != null && on.startsWith("key") && on.length() > 3 && Character.isDigit(on.charAt(3))) {
            // The list goes along when the next one is not to be seen.
            int to = Integer.parseInt(on.substring(3)) + (way == DOWN ? 2 : -2);
            if (to >= 0 && to < keys.size() && (to / 2 < scroll || to / 2 >= scroll + rows)) {
                scroll += way == DOWN ? 1 : -1;
                look("key" + to);
                return;
            }
        }
        super.go(way);
    }

    private String keys(int x, int y, int pw, int ph) {
        rows = ph / 17;
        int cols = 2, cw = pw / cols;
        int most = Math.max(0, (keys.size() + cols - 1) / cols - rows);
        scroll = Math.max(0, Math.min(most, scroll));
        String says = asking != null ? "Press the key you want. Delete puts back the first one." : "Choose one, then press the key you want for it.";
        for (int i = 0; i < rows * cols && i + scroll * cols < keys.size(); i++) {
            final KeyLine k = keys.get(i + scroll * cols);
            int kx = x + i % cols * cw, ky = y + i / cols * 17;
            boolean hot = spot("key" + (i + scroll * cols), kx - 3, ky - 2, cw - 4, 16, () -> {
                asking = k;
                host.noise("ui.click", .6f, 1);
            });
            if (hot || asking == k) c.fill(kx - 3, ky - 2, cw - 4, 16, asking == k ? 0x50A82C26 : 0x28A07F54);
            String clash = k.clash();
            // Said as well as coloured, in full where there is room.
            String twice = clash == null || asking == k ? "" : Letters.PLAIN.width(k.label() + " (twice)") < cw - 18 - Keys.width(k.key()) ? " (twice)" : " (2)";
            Letters.PLAIN.draw(c, k.label() + twice, kx, ky + 3, clash != null ? Inks.WAX : Inks.INK_SOFT);
            if (asking == k) Letters.PLAIN.draw(c, "press", kx + cw - 12 - Letters.PLAIN.width("press"), ky + 3, Inks.WAX);
            else Keys.draw(c, k.key(), kx + cw - 12 - Keys.width(k.key()), ky, 1, false);
            if (hot && clash != null) says = "The same key as " + clash + ".";
        }
        if (most > 0) {
            int bar = rows * 17;
            c.fill(x + pw - 1, y, 1, bar, 0x50836A54);
            final int top = y, grip = bar * rows / (most + rows);
            boolean hot = spot("bar", x + pw - 8, y, 14, bar, () -> {
                dragging = "bar";
                // Taken hold of beside the grip, that comes to the hand.
                float at = top + bar * scroll / (float) (most + rows);
                held = my >= at && my < at + grip ? my - at : grip / 2f;
            });
            if ("bar".equals(dragging)) scroll = Math.max(0, Math.min(most, Math.round((my - held - top) * (most + rows) / bar)));
            hot |= "bar".equals(dragging);
            c.fill(x + pw - 2, y + bar * scroll / (most + rows), 3, grip, hot ? Inks.WAX : Inks.INK_SOFT);
        }
        return says;
    }

    @Override
    public void wheel(int up) {
        scroll -= up;
    }

    @Override
    public boolean click(float x, float y, int button) {
        if (asking != null && button > 0) {
            asking.set(button - 100);
            asking = null;
            host.noise("ui.click", .6f, 1);
            return true;
        }
        if (asking != null) {
            KeyLine was = asking;
            boolean hit = super.click(x, y, button);
            // Clicking on the one that is asking gives it the left button.
            if (asking == was) {
                if (hit) was.set(-100);
                asking = null;
            }
            return hit;
        }
        return super.click(x, y, button);
    }

    @Override
    public boolean key(char letter, int code) {
        if (asking == null) return false;
        // Delete is the way back. 1 is Esc, and changes nothing.
        if (code == 211) asking.usual();
        else if (code != 1) asking.set(code);
        asking = null;
        host.noise("ui.click", .6f, 1);
        return true;
    }

    @Override
    public boolean back() {
        if (asking != null) {
            asking = null;
            return true;
        }
        done.run();
        return true;
    }
}
