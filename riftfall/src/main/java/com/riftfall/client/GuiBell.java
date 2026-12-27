package com.riftfall.client;

import com.riftfall.client.stage.BellScene;
import com.riftfall.core.MetaUpgrade;

import net.minecraft.client.gui.GuiScreen;

import java.util.Arrays;

/** Casting bronze back on to the great bell. It hangs in the middle and gets more complete. */
final class GuiBell extends Page {
    private static final float TOP = 28, ROW = 29.5f, WIDE = 140;
    private int cast = Menu.now.ranks();
    private final BellScene scene = new BellScene(null, Menu.stage(cast), 0);

    GuiBell(GuiScreen up) {
        super(up, "The bell", "Back");
    }

    @Override
    void refreshed() {
        int n = Menu.now.ranks();
        if (n > cast) {
            boolean piece = Menu.stage(n) > Menu.stage(cast);
            scene.stage(Menu.stage(n));
            scene.strike();
            play("riftfall:toll", piece ? 1f : .5f, piece ? .9f : 1.2f);
        }
        cast = n;
        rebuild();
    }

    @Override
    void arrange() {
        for (MetaUpgrade u : MetaUpgrade.values()) {
            int i = u.ordinal();
            btns.add(new Piece(i < 7 ? 6 : W - 6 - WIDE, TOP + (i < 7 ? i : i - 7) * ROW, u));
        }
    }

    private final class Piece extends Btn {
        private final MetaUpgrade u;
        private final int level, cost;

        Piece(float x, float y, MetaUpgrade u) {
            super(x, y, WIDE, ROW - 2, u.label, Draw.BRASS);
            this.u = u;
            level = Menu.now.upgrades[u.ordinal()];
            cost = u.cost(level);
            enabled = cost >= 0 && Menu.now.bronze >= cost;
            tip = Arrays.asList(u.label, u.text, cost < 0 ? "All of it is back." : "Next piece: " + cost + " bronze.");
        }

        @Override
        void press() {
            Flow.act("buy", u.ordinal(), 0, "");
        }

        @Override
        void draw(boolean hover) {
            boolean full = cost < 0;
            Draw.plate(x, y, w, h, full || enabled && hover);
            Icons.upgrade(u, x + 6, y + 6, 16);
            Draw.fitted(u.label, x + 26, y + 5, 74, 1, full ? Draw.BRASS : enabled ? Draw.TALLOW : Draw.ASH);
            for (int i = 0; i < u.maxLevel; i++) {
                float px = x + w - 7 - (u.maxLevel - i) * 6;
                Draw.rect(px, y + 17, 5, 5, 0xFF000000 | Draw.SOOT);
                Draw.rect(px + 1, y + 18, 3, 3, 0xFF000000 | (i < level ? Draw.BRASS : Draw.STONE));
            }
            Draw.fitted(u.text, x + 26, y + 16, w - 36 - u.maxLevel * 6, .8f, Draw.ASH);
            if (!full) Draw.right(Integer.toString(cost), x + w - 7, y + 5, 1, enabled ? Draw.BRASS : FAINT);
        }
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF080C0B);
        scene.tick(step, (2f * mouseX / width - 1) * .4f, 0);
        scene.draw(aspect());
        Draw.begin();
        float edge = ox + (WIDE + 20) * s;
        Draw.gradient(0, 0, edge, height, Draw.argb(Draw.SOOT, .85f), Draw.argb(Draw.SOOT, .1f), Draw.argb(Draw.SOOT, .1f), Draw.argb(Draw.SOOT, .85f));
        Draw.gradient(width - edge, 0, edge, height, Draw.argb(Draw.SOOT, .1f), Draw.argb(Draw.SOOT, .85f), Draw.argb(Draw.SOOT, .85f), Draw.argb(Draw.SOOT, .1f));
    }

    @Override
    void content(float mx, float my) {
        bronze(Menu.now.bronze);
        int n = Menu.now.ranks(), all = Menu.allRanks();
        String[] state = {"Mostly missing", "A shoulder and a crown", "Half a bell", "Nearly round", "Whole, if cracked"};
        Draw.slab(152, 188, 116, 42, .8f);
        Draw.centered(state[Menu.stage(n)], 210, 193, .9f, Draw.TALLOW, 1);
        Draw.bar(160, 204, 100, 10, (float) n / all, Draw.BRONZE_LIGHT);
        Draw.centered(n + " of " + all + " cast", 210, 218, .9f, Draw.ASH, 1);
        if (Menu.now.runs == 0) Draw.centered("Bring bronze up and cast it here.", 210, 176, .9f, Draw.TALLOW, 1);
    }
}
