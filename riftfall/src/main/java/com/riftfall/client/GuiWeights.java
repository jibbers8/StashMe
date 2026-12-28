package com.riftfall.client;

import com.riftfall.core.Pact;

import net.minecraft.client.gui.GuiScreen;

/** Things you can ask the city to be annoyed about. Each rank is an eye in the row, and each one opened looks at you. */
final class GuiWeights extends Page {
    private static final float TOP = 56, WIDE = 200, TALL = 40;

    /** Ranks as far as the eyes have opened. */
    private final float[] wide = new float[Pact.values().length];

    GuiWeights(GuiScreen up) {
        super(up, "Complaints", out(up));
    }

    @Override
    void arrange() {
        Menu m = Menu.now;
        for (final Pact p : Pact.values()) {
            float x = x(p), y = y(p);
            final int rank = m.pacts[p.ordinal()];
            Btn less = new Btn(x + WIDE - 60, y + 18, 16, 16, "-", Draw.BRASS) {
                @Override
                void press() {
                    Flow.act("pact", p.ordinal(), rank - 1, "");
                }
            };
            Btn more = new Btn(x + WIDE - 22, y + 18, 16, 16, "+", Draw.BRASS) {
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
        if (heat == 0) Draw.centered("File one and the city takes it out on you. It pays in seeds for the trouble.", W / 2f, 29, 1, Draw.ASH, 1);
        else Draw.centered(heat + (heat == 1 ? " complaint on file: " : " complaints on file: ") + heat * 8 + "% more seeds" + (heat < Pact.GREETING ? "." : ", and four cuttings to begin with."), W / 2f, 29, 1, Draw.BRASS, 1);
        if (!Menu.now.leader) Draw.centered("Your party's leader files these.", W / 2f, 41, .9f, Draw.ASH, 1);
        float px = scale(), size = 16 * Math.max(1, Math.round(px * .7f)) / px;
        for (Pact p : Pact.values()) {
            float x = x(p), y = y(p);
            int rank = pacts[p.ordinal()], i = p.ordinal();
            wide[i] += (rank - wide[i]) * Math.min(1, step * .35f);
            Draw.plate(x, y, WIDE, TALL, rank > 0);
            Icons.pact(p, x + 8, y + 12, 16);
            Draw.fitted(p.label, x + 30, y + 6, 104, 1, rank > 0 ? Draw.BRASS : Draw.TALLOW);
            Draw.paragraph(p.text, x + 30, y + 16, 106, Draw.wrap(p.text, 106, .8f).size() > 2 ? .68f : .8f, Draw.ASH);
            for (int k = 0; k < p.maxRank; k++) {
                float ex = x + WIDE - 33 + (k - (p.maxRank - 1) / 2f) * (size + 1), ey = y + 9;
                Draw.eye(ex, ey, size, Draw.blinks(i * 3 + k) ? 0 : Draw.clamp(wide[i] - k, 0, 1), mx - ex, my - ey, true, rank > k ? 1 : .55f);
            }
            Draw.centered(rank + "/" + p.maxRank, x + WIDE - 33, y + 22, .9f, rank > 0 ? Draw.BRASS : Draw.ASH, 1);
        }
    }
}
