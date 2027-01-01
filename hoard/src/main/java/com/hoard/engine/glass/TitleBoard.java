package com.hoard.engine.glass;

import java.util.List;

/** The first thing anybody sees: the name, and as few words as will do, over the country itself. */
public class TitleBoard extends Board {
    /** One of the three books a game is kept in. */
    public static final class Book {
        public boolean empty = true;
        /** There is one, and it cannot be read: nobody begins another on top of it without having burnt it. */
        public boolean torn;
        public String dragon = "", dragonIcon = "dragon.egg", place = "", played = "", when = "";
        public final boolean[] freed = new boolean[4];
    }

    public interface Acts {
        void play(int book);

        void burn(int book);

        void settings();

        /** Into the country of a friend. */
        default void join() {
        }

        void minecraft();

        void quit();

        /** The one last played, or -1. */
        int last();
    }

    private final List<Book> books;
    private final Acts acts;
    private boolean choosing;
    private long lit;
    private int burning = -1;
    private float crossing = 9;
    private float leaving = -1, turned;
    private Runnable then;
    private int hop;

    public TitleBoard(List<Book> books, Acts acts) {
        this.books = books;
        this.acts = acts;
    }

    /** We have only been in the settings, or burnt a book: nothing has to come out of the dark. */
    public TitleBoard awake(boolean books) {
        time = 2.5f;
        choosing = books;
        return this;
    }

    @Override
    protected boolean bows() {
        return leaving < 0;
    }

    /** Fades to the dark, then does this. */
    private void leave(Runnable r) {
        if (then != null) return;
        host.noise("ui.open", .8f, 1);
        then = r;
        leaving = 0;
    }

    @Override
    protected void draw() {
        // The left side is dark enough to read by, in stripes that thin out.
        float in = Math.min(1, time * .7f) * in();
        for (int i = 0; i < 110; i++) c.fill(i * 2, 0, 2, h, Inks.alpha(0xFF150D16, in * .6f * (1 - i / 110f) * (1 - i / 110f)));
        turned += step;
        crossing += step;
        if (fall(crossing) > 0) ghost(() -> {
            c.push(0, 0, fall(crossing));
            if (choosing) menu();
            else books();
            c.pop();
        });
        c.push(0, 0, rise(crossing) * in());
        if (choosing) books();
        else menu();
        c.pop();
        float dark = Math.max(0, 1 - time * .55f);
        if (leaving >= 0) {
            leaving += step * 1.7f;
            dark = Math.max(dark, leaving);
        }
        if (dark > 0) c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, dark));
        if (leaving >= 1.05f && then != null) {
            Runnable r = then;
            leaving = 1;
            then = null;
            r.run();
        }
    }

    private void menu() {
        int x = Math.max(18, w / 14), y = Math.max(16, h / 9);
        float in = Math.max(0, Math.min(1, time * .9f - .5f));
        c.push(0, 0, in);
        c.pic(Logo.HOARD, x, y);
        // Whoever goes on looking at it is told once more.
        boolean still = time > 60;
        boolean over = acts.last() >= 0 && acts.last() < books.size() && books.get(acts.last()).freed[3];
        String day = still ? "It still is." : over ? "It is Wednesday." : "It has been evening for eleven years.";
        Letters.PLAIN.rimmed(c, day, x + 2, y + Logo.HOARD.h + 5, Inks.alpha(0xFFE8CFA4, Math.min(1, Math.abs(time - 60) / 1.5f)));
        c.pop();
        final int last = acts.last();
        y = Math.max(y + Logo.HOARD.h + 30, h * 5 / 11);
        int i = 0;
        if (last >= 0) line(i++, "continue", "Continue", x, y, () -> leave(() -> acts.play(last)));
        boolean room = false;
        for (Book b : books) room |= !b.empty;
        final boolean any = room;
        line(i++, "new", any ? "Games" : "New game", x, y, () -> {
            if (!any) leave(() -> acts.play(0));
            else {
                choosing = true;
                turned = crossing = 0;
                on = null;
                host.noise("ui.page", .7f, 1);
            }
        });
        line(i++, "join", "Join a friend", x, y, acts::join);
        line(i++, "settings", "Settings", x, y, acts::settings);
        line(i, "quit", "Quit", x, y, () -> leave(acts::quit));
        if (on == null) look(last >= 0 ? "continue" : "new");
        String mc = "Minecraft's own menu";
        int mw = Letters.PLAIN.width(mc);
        boolean hot = spot("minecraft", w - mw - 12, h - 18, mw + 8, 14, acts::minecraft);
        c.push(0, 0, in);
        Letters.PLAIN.rimmed(c, mc, w - mw - 8, h - 15, hot ? Inks.PALE : 0x90D8C4A0);
        c.pop();
    }

    private void line(int i, String id, String words, int x, int y, Runnable act) {
        float in = Math.max(0, Math.min(1, (time - 1.1f - i * .09f) * 3)), k = warm(id);
        y += i * 20;
        boolean hot = spot(id, x - 4, y - 4, Letters.QUILL.width(words) + 30, 20, act);
        c.push(-8 * (1 - in), 0, in);
        if (k > .05f) {
            c.push(0, 0, Math.min(1, k * 1.5f));
            c.fill(x + 1, y + 7, 3, 6, Inks.TALLOW);
            c.fill(x + 3, y + 7, 1, 6, Inks.TALLOW_SHADE);
            c.fill(x - 1, y + 13, 7, 1, Inks.IRON_LIGHT);
            c.pic(Sheets.flame(time, i), x - 1, y - 1);
            c.pop();
        }
        Letters.QUILL.rimmed(c, words, x + Math.round(k * 12), y, hot ? 0xFFFFF0C8 : 0xFFD9C3A0);
        c.pop();
    }

    private void books() {
        float in = 1 - (float) Math.pow(1 - Math.min(1, turned * 3.5f), 3);
        int bw = Math.min(124, (w - 50) / 3), bh = Math.min(150, h - 74), x = (w - bw * 3 - 20) / 2, y = (h - bh) / 2 + 4;
        c.push(0, 0, in);
        c.fill(0, 0, w, h, 0x70150D16);
        String ask = burning >= 0 ? "Burn this one? It cannot be unburnt." : "Three books. Take one down.";
        Letters.QUILL.rimmed(c, ask, (w - Letters.QUILL.width(ask)) / 2, y - 24, Inks.PALE);
        c.pop();
        for (int i = 0; i < books.size(); i++) {
            float late = 1 - (float) Math.pow(1 - Math.max(0, Math.min(1, turned * 3.5f - i * .18f)), 3);
            c.push(0, 24 * (1 - late), late);
            book(i, x + i * (bw + 10), y, bw, bh);
            c.pop();
        }
        String b = "Back";
        boolean hot = spot("back", w / 2 - 24, y + bh + 6, 48, 18, () -> back());
        Letters.QUILL.rimmed(c, b, (w - Letters.QUILL.width(b)) / 2, y + bh + 9, hot ? 0xFFFFF0C8 : 0xFFD9C3A0);
        if (on == null) look("book" + Math.max(0, acts.last()));
    }

    private void book(final int i, int x, int y, int bw, int bh) {
        final Book b = books.get(i);
        String id = "book" + i;
        boolean hot = spot(id, x, y, bw, bh - 18, () -> {
            if (burning >= 0) burning = -1;
            else if (b.torn) host.noise("ui.deny", .8f, 1);
            else leave(() -> acts.play(i));
        });
        int up = Math.round(warm(id) * 4);
        if (burning >= 0 && burning != i) c.push(0, 0, .35f);
        else c.push(0, -up, 1);
        c.pic(Sheets.vellum(bw, bh, 20 + i), x, y, hot || burning == i ? -1 : 0xFFD8CCC4);
        String n = i == 0 ? "I" : i == 1 ? "II" : "III";
        Letters.QUILL.draw(c, n, x + (bw - Letters.QUILL.width(n)) / 2, y + 9, Inks.WAX);
        Sheets.rule(c, x + 12, y + 27, (bw - 24) / 2 * 2 + 1, Inks.INK_FAINT);
        if (b.empty) {
            Letters.PLAIN.middle(c, "Nothing written yet", x + bw / 2, y + bh / 2 - 12, Inks.INK_FAINT);
            Letters.QUILL.middle(c, "Begin", x + bw / 2, y + bh / 2 + 4, hot ? Inks.WAX : Inks.INK_SOFT);
        } else {
            if (b.torn) {
                int row = y + 40;
                for (String s : Letters.PLAIN.wrap("The pages have stuck together. It cannot be read. Burnt, it is kept beside the others.", bw - 22)) Letters.PLAIN.middle(c, s, x + bw / 2, (row += 11) - 11, Inks.INK_SOFT);
            } else {
                c.pic(Icons.of(b.dragonIcon), x + bw / 2 - 8, y + 34);
                // It may be called something long, and then it is written small.
                boolean large = Letters.QUILL.width(b.dragon) <= bw - 12;
                (large ? Letters.QUILL : Letters.PLAIN).middle(c, large ? b.dragon : Letters.PLAIN.head(b.dragon, bw - 10), x + bw / 2, y + (large ? 53 : 57), Inks.INK);
                Letters.PLAIN.middle(c, b.place, x + bw / 2, y + 73, Inks.INK_SOFT);
                Letters.PLAIN.middle(c, b.played, x + bw / 2, y + 85, Inks.INK_FAINT);
            }
            // A seal for each hoard that has gone home.
            for (int k = 0; k < 4 && !b.torn; k++) {
                int sx = x + bw / 2 - 34 + k * 18;
                if (b.freed[k]) c.pic(Sheets.wax(14, 13, 40 + k), sx, y + bh - 47);
                else {
                    c.fill(sx + 3, y + bh - 45, 8, 1, 0x60836A54);
                    c.fill(sx + 3, y + bh - 37, 8, 1, 0x60836A54);
                    c.fill(sx + 2, y + bh - 44, 1, 7, 0x60836A54);
                    c.fill(sx + 11, y + bh - 44, 1, 7, 0x60836A54);
                }
            }
            String s = burning == i ? "Burn it" : "burn";
            int sw = Letters.PLAIN.width(s) + 14;
            boolean over = spot("burn" + i, x + (bw - sw) / 2, y + bh - 25, sw, 18, () -> {
                if (burning == i) {
                    // A second click that was only the other half of the first does not count.
                    if (System.nanoTime() - lit < 1000000000L) return;
                    acts.burn(i);
                    burning = -1;
                    host.noise("ui.deny", .8f, 1);
                } else {
                    burning = i;
                    lit = System.nanoTime();
                    host.noise("ui.click", .6f, 1);
                }
            });
            if (burning == i) c.pic(Sheets.wax(sw, 15, 9), x + (bw - sw) / 2, y + bh - 24);
            Letters.PLAIN.middle(c, s, x + bw / 2, y + bh - 20, burning == i ? 0xFFFFF0D8 : over ? Inks.WAX : Inks.INK_FAINT);
        }
        c.pop();
    }

    @Override
    public boolean back() {
        if (burning >= 0) burning = -1;
        else if (choosing) {
            choosing = false;
            crossing = 0;
            on = null;
            host.noise("ui.page", .7f, 1);
        }
        return true;
    }
}
