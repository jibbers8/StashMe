package com.hoard.game.client.ui;

import com.hoard.engine.glass.Big;
import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;

import net.minecraft.client.Minecraft;

/** Falling. It says one thing, and lets us up again as soon as we want. */
final class DeathBoard extends Board {
    private static final String[] SAID = {"That was the wrong end of it.", "It had looked slower from further off.", "The horses would have been fine company.", "Nobody saw. That is something.",
            "The ground here is softer than it looks. Slightly.", "Again, then.", "You have been outlived by your boots.", "One learns. One lies down, and one learns."};
    private static int turn = (int) (System.nanoTime() / 1000 & 7);
    private final String line = SAID[turn++ & 7];
    private float up = -1;

    @Override
    protected void draw() {
        float dark = Math.min(1, time * .6f);
        c.fill(0, 0, w, h, Inks.alpha(0xFF1A080C, dark * .82f));
        float in = Math.max(0, Math.min(1, time * 1.2f - .7f));
        String t = "You fell";
        c.push(0, 0, in);
        Big.rimmed(c, t, (w - Letters.QUILL.width(t) * 2) / 2f, h / 2 - 34, 0xFFE8C4A8);
        Letters.PLAIN.rimmed(c, line, (w - Letters.PLAIN.width(line)) / 2f, h / 2 + 2, Inks.DIM);
        c.pop();
        float late = Math.max(0, Math.min(1, time * 1.5f - 1.8f));
        c.push(0, 0, late);
        String g = "Get up";
        int lw = Letters.QUILL.width(g);
        boolean hot = spot("up", (w - lw) / 2 - 20, h / 2 + 26, lw + 40, 22, () -> {
            if (up < 0) up = 0;
        });
        Letters.QUILL.rimmed(c, g, (w - lw) / 2f, h / 2 + 31, hot ? 0xFFFFF0C8 : 0xFFD9C3A0);
        c.pop();
        if (on == null) look("up");
        if (up >= 0) {
            up += step * 2.6f;
            c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, up));
            if (up > 1) {
                Curtain.drop();
                Minecraft.getMinecraft().thePlayer.respawnPlayer();
                host.close();
            }
        }
    }

    @Override
    public boolean back() {
        if (time > 1 && up < 0) up = 0;
        return true;
    }

    @Override
    public boolean stops() {
        return false;
    }
}
