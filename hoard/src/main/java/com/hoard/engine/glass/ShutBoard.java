package com.hoard.engine.glass;

import java.util.List;

/** When a friend's country would not have us, or has gone from under our feet. */
public final class ShutBoard extends Board {
    private final String why;

    /** @param why in Minecraft's words, which are for whoever wrote Minecraft */
    public ShutBoard(String why) {
        this.why = plain(why);
    }

    public static String plain(String why) {
        return has(why, "refused", "onnection timed out", "connect timed out", "Unknown host", "UnknownHost", "no further information", "unreachable") ? "Nobody answered. Is the address right, and is their game open to friends?"
                : has(why, "Server closed", "Kicked by an operator") ? "The country you were in has been closed for the night."
                : why.isEmpty() || has(why, "Timed out", "closed", "reset", "End of stream", "Broken pipe", "aborted") ? "The line to your friend's country has gone. It may have been the wind. Knock again." : why;
    }

    private static boolean has(String s, String... any) {
        for (String a : any) if (s.contains(a)) return true;
        return false;
    }

    @Override
    protected void draw() {
        int pw = 210;
        List<String> l = Letters.PLAIN.wrap(why, pw - 34);
        // Another mod's reasons may take longer.
        int room = Math.max(3, Math.min(l.size(), (h - 90) / 11)), ph = 71 + room * 11, x = (w - pw) / 2, y = (h - ph) / 2;
        float in = in();
        // We come out of the dark.
        if (!leaving()) c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, Math.max(0, 1 - time * 2.5f)));
        c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
        c.push(0, 8 * (1 - in), in);
        c.pic(Sheets.vellum(pw, ph, 33), x, y);
        Letters.QUILL.middle(c, "The door is shut", w / 2, y + 12, Inks.WAX);
        Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
        for (int i = 0; i < l.size() && i < room; i++) Letters.PLAIN.middle(c, Letters.PLAIN.head(l.get(i), pw - 20), w / 2, y + 40 + i * 11, Inks.INK_SOFT);
        boolean hot = spot("back", w / 2 - 40, y + ph - 26, 80, 18, () -> host.close());
        Letters.QUILL.middle(c, "Very well", w / 2, y + ph - 24, hot ? Inks.INK : Inks.INK_SOFT);
        c.pop();
        if (on == null) look("back");
    }
}
