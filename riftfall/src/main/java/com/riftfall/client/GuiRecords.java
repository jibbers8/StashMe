package com.riftfall.client;

import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.entity.MobKind;

import net.minecraft.client.gui.GuiScreen;

import java.util.Arrays;
import java.util.List;

/** What has been found, and how far down anybody got. The city keeps everything. */
final class GuiRecords extends Page {
    private static final int TOP = 46;
    private final Pane codex = new Pane(8, TOP, 404, 184);
    private boolean ledger;

    GuiRecords(GuiScreen up) {
        super(up, "Records", out(up));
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
            } else if (away(r.id)) {
                Icons.named("hud/lock", cx + 4, cy + 4, 8);
                Draw.fitted(Unlocks.by(r.id).label, cx + 19, cy + 4, 106, 1, FAINT);
            } else {
                Draw.text("???", cx + 19, cy + 4, Draw.ASH);
            }
            if (over) tip(known ? GuiBuild.tooltip(r)
                    : away(r.id) ? why(Unlocks.by(r.id)) : Arrays.asList("???", r.rarity.label + ", lost property", "Nobody has handed it in yet."), known ? r.rarity.color : Draw.ASH);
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
            boolean away = !known && away(b.id);
            if (away) Icons.named("hud/lock", cx + 118, cy + 1.5f, 8);
            Draw.fitted(known ? b.name : away ? Unlocks.by(b.id).label : "???", cx + in, cy + 2, (away ? 114 : 126) - in, 1f, known ? b.rarity.color : away ? FAINT : Draw.ASH);
            if (over) tip(known ? GuiBuild.tooltip(b, 1) : away ? why(Unlocks.by(b.id)) : Arrays.asList("???", b.rarity.label + (b.isDuo() ? "" : " graft"), "It is out there. Not found yet."),
                    known ? b.patron.color : Draw.ASH);
            i++;
        }
        return y + (i + 2) / 3 * 13;
    }

    /** Whether it cannot turn up at all until something has been grown. */
    private static boolean away(String id) {
        return !Unlocks.open(Menu.now.grown, id);
    }

    private static List<String> why(Unlock u) {
        String deed = u.ready(Menu.now) ? "" : Menu.deed(u) + ". ";
        return Arrays.asList(u.label, "Not in the city yet.", deed + (deed.isEmpty() ? "Grow this" : "Then grow this") + " on the Seedling, for " + u.cost + " seeds.");
    }

    private static boolean hit(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void paintLedger() {
        int classes = 0;
        for (PlayerClass c : PlayerClass.values()) if (Menu.now.owned(c)) classes++;
        int out = 0;
        for (Unlock u : Unlocks.all()) if (Menu.now.grown.contains(u.id)) out++;
        record(0, "Shifts", Integer.toString(Menu.now.runs));
        record(1, "Finished", Integer.toString(Menu.now.wins));
        record(2, "Success", Menu.now.runs == 0 ? "-" : Math.round(Menu.now.wins * 100f / Menu.now.runs) + "%");
        record(3, "Seen to", Integer.toString(Menu.now.kills));
        record(4, "Deepest floor", Menu.now.runs == 0 ? "-" : Menu.now.bestFloor + (Menu.now.bestFloor > Scaling.STORY_FLOORS ? "" : " / " + Scaling.STORY_FLOORS));
        record(5, "Most complaints, and won", Integer.toString(Menu.now.maxHeat));
        record(6, "Trades taken on", classes + " / " + PlayerClass.values().length);
        record(7, "Grown on the Seedling", out + " / " + Unlocks.all().size());
        record(8, "Seeds", Integer.toString(Menu.now.bronze));
        int felled = 0;
        for (int i = 0; i < Scaling.STORY_FLOORS; i++) {
            float x = 10 + i % 3 * 134, y = 152 + i / 3 * 12;
            boolean done = Menu.now.felled(i);
            if (done) felled++;
            Draw.rect(x, y, 131, 11, 0xFF000000 | Draw.SOOT);
            Draw.roomMark(RoomType.BOSS, x + 1, y, 11, done ? Draw.BRASS : Draw.STONE);
            Draw.fitted(MobKind.bossOf(i).label.split(",")[0], x + 15, y + 2, 98, 1, done ? Draw.TALLOW : FAINT);
            Draw.right(Integer.toString(i + 1), x + 127, y + 2.5f, .8f, done ? Draw.BRASS : FAINT);
        }
        Draw.text("Put an end to", 10, 141, Draw.TALLOW);
        Draw.right(felled + " / " + Scaling.STORY_FLOORS, 410, 141, 1, Draw.ASH);
        progress(191, "Grafts found", Menu.now.boons.size(), Boons.all().size());
        progress(211, "Lost property found", Menu.now.relics.size(), Relics.all().size());
    }

    private static void record(int i, String label, String value) {
        float x = 8 + i % 3 * 136, y = TOP + i / 3 * 31, w = 132, h = 29;
        Draw.plate(x, y, w, h, false);
        Draw.centered(value, x + w / 2, y + 4, Draw.fit(value, w - 16, 1.4f), Draw.BRASS, 1f);
        Draw.centered(label, x + w / 2, y + 18, Draw.fit(label, w - 12, .9f), Draw.ASH, 1f);
    }

    private static void progress(float y, String label, int n, int of) {
        Draw.text(label, 10, y, Draw.TALLOW);
        Draw.right(n + " / " + of, 410, y, 1f, Draw.ASH);
        Draw.bar(8, y + 11, 404, 8, (float) n / Math.max(1, of), 0xEA8A1F);
    }
}
