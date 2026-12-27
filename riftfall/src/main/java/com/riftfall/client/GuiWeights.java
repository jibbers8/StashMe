package com.riftfall.client;

import com.riftfall.core.Pact;

import net.minecraft.client.gui.GuiScreen;

/** Difficulty for those who ask for it. */
final class GuiWeights extends Page {
    private static final float TOP = 58, WIDE = 200, TALL = 38;

    GuiWeights(GuiScreen up) {
        super(up, "Weights", "Back");
    }

    @Override
    void arrange() {
        Menu m = Menu.now;
        for (final Pact p : Pact.values()) {
            float x = x(p), y = y(p);
            final int rank = m.pacts[p.ordinal()];
            Btn less = new Btn(x + WIDE - 60, y + 11, 16, 16, "-", Draw.BRASS) {
                @Override
                void press() {
                    Flow.act("pact", p.ordinal(), rank - 1, "");
                }
            };
            Btn more = new Btn(x + WIDE - 22, y + 11, 16, 16, "+", Draw.BRASS) {
                @Override
                void press() {
                    Flow.act("pact", p.ordinal(), rank + 1, "");
                }
            };
            less.enabled = m.leader && rank > 0;
            more.enabled = m.leader && rank < p.maxRank;
            btns.add(less);
            btns.add(more);
        }
    }

    private static float x(Pact p) {
        return 6 + p.ordinal() % 2 * (WIDE + 8);
    }

    private static float y(Pact p) {
        return TOP + p.ordinal() / 2 * (TALL + 4);
    }

    @Override
    void content(float mx, float my) {
        int[] pacts = Menu.now.pacts;
        int heat = Pact.totalHeat(pacts);
        Draw.centered(heat == 0 ? "None hung. Each one makes it worse down there, and pays for it." : "Weight " + heat + ": " + heat * 8 + "% more bronze.", W / 2f, 34, 1, heat == 0 ? Draw.ASH : Draw.BRASS, 1);
        if (!Menu.now.leader) Draw.centered("Your party's leader hangs these.", W / 2f, 45, .9f, Draw.ASH, 1);
        for (Pact p : Pact.values()) {
            float x = x(p), y = y(p);
            int rank = pacts[p.ordinal()];
            Draw.plate(x, y, WIDE, TALL, rank > 0);
            Icons.pact(p, x + 8, y + 11, 16);
            Draw.fitted(p.label, x + 30, y + 6, 106, 1, rank > 0 ? Draw.BRASS : Draw.TALLOW);
            Draw.paragraph(p.text, x + 30, y + 16, 106, Draw.wrap(p.text, 106, .8f).size() > 2 ? .68f : .8f, Draw.ASH);
            Draw.centered(rank + "/" + p.maxRank, x + WIDE - 33, y + 15, .9f, rank > 0 ? Draw.BRASS : Draw.ASH, 1);
        }
    }
}
