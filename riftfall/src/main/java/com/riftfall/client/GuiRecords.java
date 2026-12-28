package com.riftfall.client;

import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Scaling;
import com.riftfall.core.Unlocks;

import net.minecraft.client.gui.GuiScreen;

import java.util.Arrays;

/** What has been found, and how far down anybody got. The city keeps everything. */
final class GuiRecords extends Page {
    private static final int TOP = 46;
    private final Pane codex = new Pane(8, TOP, 404, 184);
    private boolean ledger;

    GuiRecords(GuiScreen up) {
        super(up, "Records", "Back");
    }

    @Override
    void arrange() {
        for (int i = 0; i < 2; i++) {
            final boolean l = i == 1;
            Btn b = new Btn(W / 2f - 82 + i * 84, 25, 80, 16, l ? "Your file" : "Found", Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    ledger = l;
                    rebuild();
                }
            };
            b.selected = ledger == l;
            btns.add(b);
        }
    }

    @Override
    void content(float mx, float my) {
        Draw.slab(4, TOP - 3, 412, 190, .7f);
        if (ledger) paintLedger();
        else paintCodex(mx, my);
    }

    @Override
    void wheel(int dir, float mx, float my) {
        if (!ledger) codex.wheel(dir);
    }

    @Override
    void move(int dx, int dy) {
        if (dy != 0 && !ledger) codex.wheel(dy);
        else super.move(dx, dy);
    }

    private void paintCodex(float mx, float my) {
        boolean inside = codex.over(mx, my);
        float y = codex.open() + 2;
        for (Patron p : Patron.values()) {
            Draw.crest(p, 9, y - 3, 14, p.color, 1);
            Draw.text(p.godName, 26, y, Draw.TALLOW);
            Draw.text(p.epithet, 30 + Draw.width(p.godName, 1), y + 1, .8f, Draw.ASH, 1f);
            Draw.right("\"" + p.quote + "\"", 404, y + 1, .8f, FAINT);
            y = boons(p, y + 13, mx, my, inside) + 5;
        }
        Draw.text("Hybrids", 10, y, Draw.TALLOW);
        Draw.text("two grafts from each of two systems, and they take to each other", 14 + Draw.width("Hybrids", 1), y + 1, .8f, Draw.ASH, 1f);
        y = boons(null, y + 12, mx, my, inside) + 5;
        Draw.text("Lost property", 10, y, Draw.TALLOW);
        y += 12;
        int i = 0;
        for (Relic r : Relics.all()) {
            float cx = 10 + i % 3 * 131, cy = y + i / 3 * 18;
            boolean known = Menu.now.relics.contains(r.id), over = inside && hit(mx, my, cx, cy, 128, 17);
            Draw.rect(cx, cy, 128, 16, 0xFF000000 | (over ? Draw.STONE : Draw.SOOT));
            if (known) {
                Icons.relic(r, cx, cy, 16);
                Draw.fitted(r.name, cx + 19, cy + 4, 106, 1f, r.rarity.color);
            } else {
                Draw.text("???", cx + 19, cy + 4, FAINT);
            }
            if (over) tip(known ? GuiBuild.tooltip(r)
                    : Arrays.asList("???", r.rarity.label + ", lost property", "Nobody has handed it in yet."), known ? r.rarity.color : Draw.ASH);
            i++;
        }
        codex.close(y + (i + 2) / 3 * 18);
    }

    private float boons(Patron p, float y, float mx, float my, boolean inside) {
        int i = 0;
        for (Boon b : Boons.all()) {
            if (b.isDuo() ? p != null : b.patron != p) continue;
            float cx = 10 + i % 3 * 131, cy = y + i / 3 * 13;
            boolean known = Menu.now.boons.contains(b.id), over = inside && hit(mx, my, cx, cy, 128, 12);
            Draw.rect(cx, cy, 128, 11, 0xFF000000 | (over ? Draw.STONE : Draw.SOOT));
            GuiBuild.crests(b, cx + 1, cy - .5f, known);
            float in = b.isDuo() ? 26 : 16;
            Draw.fitted(known ? b.name : "???", cx + in, cy + 2, 126 - in, 1f, known ? b.rarity.color : FAINT);
            if (over) tip(known ? GuiBuild.tooltip(b, 1) : Arrays.asList("???", b.rarity.label + (b.isDuo() ? "" : " graft"), "Not found yet."),
                    known ? b.patron.color : Draw.ASH);
            i++;
        }
        return y + (i + 2) / 3 * 13;
    }

    private static boolean hit(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void paintLedger() {
        int classes = 0;
        for (PlayerClass c : PlayerClass.values()) if (Menu.now.owned(c)) classes++;
        record(0, "Shifts", Integer.toString(Menu.now.runs));
        record(1, "Finished", Integer.toString(Menu.now.wins));
        record(2, "Success", Menu.now.runs == 0 ? "-" : Math.round(Menu.now.wins * 100f / Menu.now.runs) + "%");
        record(3, "Seen to", Integer.toString(Menu.now.kills));
        record(4, "Deepest floor", Menu.now.runs == 0 ? "-" : Menu.now.bestFloor + (Menu.now.bestFloor > Scaling.STORY_FLOORS ? "" : " / " + Scaling.STORY_FLOORS));
        record(5, "Most complaints, and won", Integer.toString(Menu.now.maxHeat));
        record(6, "Trades taken on", classes + " / " + PlayerClass.values().length);
        record(7, "Leaves grown", Menu.now.grown.size() + " / " + Unlocks.all().size());
        record(8, "Seeds", Integer.toString(Menu.now.bronze));
        progress(180, "Grafts found", Menu.now.boons.size(), Boons.all().size());
        progress(206, "Lost property found", Menu.now.relics.size(), Relics.all().size());
    }

    private static void record(int i, String label, String value) {
        float x = 8 + i % 3 * 136, y = TOP + i / 3 * 44, w = 132, h = 41;
        Draw.plate(x, y, w, h, false);
        Draw.centered(value, x + w / 2, y + 8, Draw.fit(value, w - 16, 1.8f), Draw.BRASS, 1f);
        Draw.centered(label, x + w / 2, y + 27, Draw.fit(label, w - 12, .9f), Draw.ASH, 1f);
    }

    private static void progress(float y, String label, int n, int of) {
        Draw.text(label, 10, y, Draw.TALLOW);
        Draw.right(n + " / " + of, 410, y, 1f, Draw.ASH);
        Draw.bar(8, y + 11, 404, 9, (float) n / Math.max(1, of), 0xEA8A1F);
    }
}
