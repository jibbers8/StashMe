package com.riftfall.client;

import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;

import net.minecraft.client.gui.GuiScreen;

/** Planting what was carried up. */
final class GuiSeedling extends Page {
    GuiSeedling(GuiScreen up) {
        super(up, "The Seedling", "Back");
    }

    @Override
    void arrange() {
        int i = 0;
        for (final Unlock u : Unlocks.all()) {
            Btn b = new Btn(6 + i % 3 * 137, 26 + i / 3 * 17, 134, 15, u.label + " " + u.cost, Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    Flow.act("buy", 0, 0, u.id);
                }
            };
            b.enabled = !Menu.now.grown.contains(u.id) && Menu.now.bronze >= u.cost && u.ready(Menu.now);
            btns.add(b);
            i++;
        }
    }

    @Override
    void content(float mx, float my) {
        seeds(Menu.now.bronze);
    }
}
