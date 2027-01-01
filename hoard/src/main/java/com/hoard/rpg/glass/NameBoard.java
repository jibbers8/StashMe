package com.hoard.rpg.glass;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Sheets;

import java.util.function.Consumer;

/** What will you call it? One can write, or take one of the names it looks as if it might answer to. */
public final class NameBoard extends Board {
    private static final String[] NAMES = {"Ember", "Toast", "Kipper", "Soot", "Lady Biscuit", "Trouble"};
    private static final int MOST = 14;
    private final Consumer<String> done;
    private String name = "";

    public NameBoard(Consumer<String> done) {
        this.done = done;
    }

    @Override
    protected void draw() {
        float in = in();
        int pw = 252, ph = 98, x = (w - pw) / 2, y = h - ph - 12;
        c.push(0, 12 * (1 - in), in);
        c.pic(Sheets.vellum(pw, ph, 23), x, y);
        Letters.PLAIN.middle(c, "What will you call it?", w / 2, y + 10, Inks.INK_SOFT);
        String shown = name.isEmpty() ? "" : name;
        int len = Letters.QUILL.width(shown);
        Letters.QUILL.draw(c, shown, w / 2 - len / 2, y + 26, Inks.INK);
        if (time % 1 < .55f) c.fill(w / 2 - len / 2 + len + 1, y + 26, 1, 13, Inks.WAX);
        Sheets.rule(c, w / 2 - 75, y + 42, 151, Inks.INK_FAINT);
        int at = x + 14, row = y + 50;
        for (final String n : NAMES) {
            int l = Letters.PLAIN.width(n) + 12;
            if (at + l > x + pw - 12) {
                at = x + 14;
                row += 15;
            }
            boolean hot = spot(n, at, row, l, 14, () -> {
                name = n;
                host.noise("ui.page", 1, 1);
            });
            c.fill(at, row, l - 2, 13, hot ? 0x50836A54 : 0x20836A54);
            Letters.PLAIN.middle(c, n, at + l / 2 - 1, row + 3, hot ? Inks.INK : Inks.INK_SOFT);
            at += l;
        }
        if (!name.trim().isEmpty()) {
            String t = "That's you, then";
            int l = Letters.PLAIN.width(t) + 20;
            boolean hot = spot("done", x + pw - l - 10, y + ph - 22, l, 17, this::finish);
            c.pic(Sheets.wax(l, 17, 8), x + pw - l - 10, y + ph - 22, hot ? -1 : 0xFFE0D4D4);
            Letters.PLAIN.draw(c, t, x + pw - l, y + ph - 17, hot ? 0xFFFFF3DC : 0xFFF0D8BC);
        }
        c.pop();
    }

    private void finish() {
        if (name.trim().isEmpty()) return;
        host.noise("ui.quest.done", 1, 1);
        done.accept(name.trim());
    }

    @Override
    public boolean key(char letter, int code) {
        if (code == 14) {
            if (!name.isEmpty()) name = name.substring(0, name.length() - 1);
            return true;
        }
        if (code == 28 || code == 156) {
            if (name.trim().isEmpty()) return false;
            finish();
            return true;
        }
        if (letter >= ' ' && Letters.QUILL.has(letter) || letter == ' ') {
            if (name.length() < MOST && !(letter == ' ' && name.isEmpty())) name += letter;
            return true;
        }
        return false;
    }

    /** There is no getting out of it, but whoever cannot think of anything is helped. It is for good, so Enter or the seal has to say so. */
    @Override
    public boolean back() {
        if (name.trim().isEmpty()) {
            name = "Ember";
            host.noise("ui.page", 1, 1);
        }
        return true;
    }

    @Override
    public boolean stops() {
        return false;
    }
}
