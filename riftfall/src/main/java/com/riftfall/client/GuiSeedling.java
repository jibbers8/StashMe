package com.riftfall.client;

import com.riftfall.core.MetaUpgrade;

import net.minecraft.client.gui.GuiScreen;

import java.util.Arrays;
import java.util.List;

/** Planting what was carried up. The Seedling stands in the middle with a branch out to every upgrade, and grows as it is paid. */
final class GuiSeedling extends Page {
    private static final float TOP = 26, ROW = 29.5f, WIDE = 138, PLANT_X = 144, PLANT_Y = 18;
    private static final String[] STATE = {"It has noticed you", "It has taken", "Holding up a wall", "Holding up the street", "In full flower"};
    private int planted = Menu.now.ranks();
    private final Seedling plant = new Seedling(Menu.now.upgrades, TOP + (ROW - 2) / 2 - PLANT_Y, ROW);

    GuiSeedling(GuiScreen up) {
        super(up, "The Seedling", "Back");
    }

    @Override
    void refreshed() {
        int n = Menu.now.ranks();
        if (n > planted) {
            boolean stage = Menu.stage(n) > Menu.stage(planted);
            plant.grow(Menu.now.upgrades);
            play("riftfall:grow", stage ? 1 : .6f, stage ? .8f : 1);
        }
        planted = n;
        rebuild();
    }

    @Override
    public void onGuiClosed() {
        plant.close();
    }

    @Override
    void arrange() {
        for (MetaUpgrade u : MetaUpgrade.values()) {
            int i = u.ordinal();
            btns.add(new Shoot(Seedling.left(i) ? 6 : W - 6 - WIDE, TOP + Seedling.row(i) * ROW, u));
        }
    }

    private final class Shoot extends Btn {
        private final MetaUpgrade u;
        private final int level, cost;
        private final List<String> lines;
        private final float scale;

        Shoot(float x, float y, MetaUpgrade u) {
            super(x, y, WIDE, ROW - 2, u.label, Draw.BRASS);
            this.u = u;
            level = Menu.now.upgrades[u.ordinal()];
            cost = u.cost(level);
            enabled = cost >= 0 && Menu.now.bronze >= cost;
            tip = Arrays.asList(u.label, u.text, cost < 0 ? "Fully grown." : "The next leaf costs " + cost + (cost == 1 ? " seed." : " seeds."));
            // Two short lines read better than one that has been cut off.
            float k = Draw.width(u.text, .8f) <= WIDE - 32 ? .8f : .7f;
            lines = Draw.wrap(u.text, WIDE - 32, k);
            scale = k;
        }

        @Override
        void press() {
            Flow.act("buy", u.ordinal(), 0, "");
        }

        @Override
        void draw(boolean hover) {
            boolean full = cost < 0;
            if (full) Draw.plate(x, y, w, h, true);
            else if (enabled) back();
            else Draw.plate(x, y, w, h, false);
            Icons.upgrade(u, x + 5, y + 6, 16);
            String price = full ? "" : Integer.toString(cost);
            boolean two = lines.size() > 1;
            float top = y + (two ? 3.5f : 4.5f);
            Draw.fitted(u.label, x + 25, top, w - 34 - Draw.width(price, 1), 1, full ? Draw.BRASS : enabled ? Draw.mix(Draw.TALLOW, Draw.BRASS, wake) : Draw.ASH);
            Draw.right(price, x + w - 6, top, 1, enabled ? Draw.BRASS : FAINT);
            for (int i = 0; i < Math.min(2, lines.size()); i++) Draw.text(lines.get(i), x + 25, y + (two ? 11.5f + i * 5.8f : 15), scale, Draw.ASH, 1);
            // The leaves it has grow out of the top of the sign.
            Draw.levels(x + 24, y - 3, level, 0, u.maxLevel);
            if (!full) eye(x + w - 7, y);
        }
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        super.backdrop(mouseX, mouseY);
        Draw.gradient(0, 0, width, height, Draw.argb(0x0B1A14, .7f), Draw.argb(0x0B1A14, .7f), Draw.argb(Draw.SOOT, .85f), Draw.argb(Draw.SOOT, .85f));
    }

    @Override
    void content(float mx, float my) {
        seeds(Menu.now.bronze);
        int n = Menu.now.ranks(), all = Menu.allRanks(), on = -1;
        for (int i = 0; i < btns.size(); i++) if (btns.get(i) instanceof Shoot && (keyed() ? i == focus : btns.get(i).over(mx, my))) on = ((Shoot) btns.get(i)).u.ordinal();
        float glow = 90 + 50f * n / all;
        Draw.picture(Draw.GLOW, W / 2f - glow, 110 - glow, glow * 2, glow * 2, 0xEA8A1F, .10f + .12f * n / all + .03f * Draw.pulse(100));
        plant.draw(PLANT_X, PLANT_Y, step, on, mx, my);
        Draw.centered(Menu.now.runs == 0 && n == 0 ? "Bring seeds up. It will do the rest." : STATE[Menu.stage(n)], W / 2f, 206, .9f, Draw.TALLOW, 1);
        Draw.bar(160, 216, 100, 8, (float) n / all, 0x7DB34C);
        Draw.centered(n + " of " + all + " leaves", W / 2f, 226, .9f, Draw.ASH, 1);
    }
}
