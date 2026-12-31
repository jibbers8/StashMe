package com.hoard.game.client.ui;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Sheets;

import net.minecraft.client.Minecraft;

/** The world held still, and three things one might want while it is. */
final class PauseBoard extends Board {
    private final String[] ids = {"on", "settings", "leave"}, words = {"Carry on", "Settings", "Save and leave"};
    private float leaving = -1;
    private boolean gone;

    @Override
    protected void draw() {
        float in = in();
        c.fill(0, 0, w, h, Inks.alpha(0xFF150D16, .5f * in));
        int pw = 150, ph = 118, x = (w - pw) / 2, y = (h - ph) / 2;
        c.push(0, 8 * (1 - in), in);
        c.pic(Sheets.vellum(pw, ph, 31), x, y);
        String t = "A moment's peace";
        Letters.QUILL.middle(c, t, w / 2, y + 12, Inks.WAX);
        Sheets.rule(c, x + 14, y + 31, pw - 29, Inks.INK_FAINT);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            int ly = y + 42 + i * 21, lw = Letters.QUILL.width(words[i]);
            boolean hot = spot(ids[i], x + 12, ly - 4, pw - 24, 20, () -> act(k));
            float m = warm(ids[i]);
            if (m > .05f) c.pic(Sheets.flame(time, i), (w - lw) / 2 - 13, ly, Inks.alpha(-1, m));
            Letters.QUILL.draw(c, words[i], (w - lw) / 2, ly, hot ? Inks.INK : Inks.INK_SOFT);
        }
        c.pop();
        if (on == null && time > .1f) look("on");
        if (leaving >= 0) {
            leaving += step * 2.4f;
            c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, leaving));
            if (leaving > 1.1f && !gone) {
                gone = true;
                leaving = 1.05f;
                Glass.later(Glass::leave);
            }
        }
    }

    @Override
    protected boolean bows() {
        return leaving < 0;
    }

    private void act(int k) {
        host.noise("ui.click", .6f, 1);
        final Minecraft mc = Minecraft.getMinecraft();
        if (k == 0) host.close();
        else if (k == 1) mc.displayGuiScreen(new Show(Choices.board(() -> Show.open(new PauseBoard()))));
        else leaving = 0;
    }
}
