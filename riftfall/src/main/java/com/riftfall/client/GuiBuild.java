package com.riftfall.client;

import com.riftfall.client.ClientState.BoonView;
import com.riftfall.client.ClientState.BuildView;
import com.riftfall.client.stage.TradeHall;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Patron;
import com.riftfall.core.Relic;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Everything the player has become: who they are, and under each of the six bells what that bell has given them. */
final class GuiBuild extends RunPage {
    /** The left column has the person in it. The beam and all that hangs from it have the rest. */
    private static final float LEFT = 6, LEFT_W = 116, X = 132, WIDE = 284, BEAM = 24, BELL = 30, HANG = 71, FLOOR = 143;
    private static final float HALF = 136, RIGHT = X + 148;
    private final Pane stats = new Pane(RIGHT, 157, HALF, 76);

    GuiBuild(boolean turned) {
        super(false, turned);
        if (ClientState.state != null) Page.hall().cut(ClientState.state.cls.ordinal());
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        if (ClientState.state != null) {
            int c = ClientState.state.cls.ordinal();
            TradeHall h = Page.hall();
            h.portrait = true;
            h.side = (LEFT + LEFT_W / 2 - vw / 2f) * s / (width / 2f);
            h.tick(step, c, -1, 1 << c);
            h.draw((float) mc.displayWidth / mc.displayHeight, .2f, 0);
            h.side = 0;
        }
        Draw.begin();
        int soot = Draw.argb(Draw.SOOT, .9f), clear = Draw.argb(Draw.SOOT, 0), veil = Draw.argb(Draw.SOOT, .86f);
        Draw.gradient(0, 0, width, 30 * s, soot, soot, clear, clear);
        float edge = ox + (X - 14) * s, soft = 26 * s;
        Draw.gradient(edge - soft, 0, soft, height, clear, veil, veil, clear);
        Draw.rect(edge, 0, width - edge, height, veil);
        Draw.gradient(0, oy + 140 * s, edge, 60 * s, clear, clear, soot, soot);
        Draw.rect(0, oy + 200 * s, edge, height - oy - 200 * s, soot);
    }

    @Override
    void paint(float mx, float my) {
        super.paint(mx, my);
        ClientState.State st = ClientState.state;
        BuildView b = ClientState.build;
        if (st != null) abilities(st, mx, my);
        if (b == null) return;
        paintWeapon(this, b, LEFT, 168, LEFT_W, mx, my);
        bells(b, mx, my);

        heading("Chords within reach", -1, X, 146, HALF);
        paintChords(b, X, 157, HALF, mx, my);
        heading("Relics", b.relics.size(), X, 187, HALF);
        paintRelics(this, b, X, 198, HALF, 38, mx, my);
        heading("Altogether", -1, RIGHT, 146, HALF);
        stats(b);
    }

    private void abilities(ClientState.State st, float mx, float my) {
        float w = (LEFT_W - 4) / 3, icon = Icons.snap(16, px());
        for (int i = 0; i < 3; i++) {
            float x = LEFT + i * (w + 2), y = 207;
            boolean over = Page.within(mx, my, x, y, w, 25);
            Draw.plate(x, y, w, 25, over);
            Icons.ability(st.cls.abilities[i], x + 4, y + 12.5f - icon / 2, icon);
            String key = Keys.name(Keys.SKILLS[i]);
            Draw.fittedCentered(key, x + 4 + icon + (w - icon - 7) / 2, y + 9, w - icon - 9, 1, i == 2 ? Draw.BRASS : Draw.TALLOW);
            if (!over) continue;
            List<String> t = new ArrayList<String>();
            Hud.describe(t, st.cls, i);
            tip(t, Draw.BRASS);
        }
    }

    /** Six bells on one beam. The ones that have answered are lit and have a rope down, with what they gave tied along it. */
    private void bells(BuildView b, float mx, float my) {
        int n = Patron.values().length;
        float each = WIDE / n;
        int[] heard = Hud.heard();
        // Big enough to see, and small enough that the fullest rope clears the floor.
        int most = 0;
        for (Patron p : Patron.values()) most = Math.max(most, given(b, p));
        int cols = most <= 3 ? 1 : most <= 6 ? 2 : 3;
        float cell = most <= 2 ? 35 : cols == 1 ? 24 : cols == 2 ? 23 : 15.5f;
        while ((most + cols - 1) / cols * cell > FLOOR - HANG && cell > 8) cell -= .5f;

        for (Patron p : Patron.values()) {
            int i = p.ordinal(), own = given(b, p), all = heard == null ? 0 : heard[i];
            float cx = X + each * (i + .5f);
            boolean over = Page.within(mx, my, cx - each / 2, BEAM, each, HANG - BEAM);
            float swing = all == 0 ? 0 : (over ? .16f : .035f) * (float) Math.sin(age() * (over ? .3f : .07f) + i * 1.7f);
            if (all > 0) Draw.picture(Draw.GLOW, cx - 30, BELL - 12, 60, 60, p.color, .10f + .04f * Math.min(4, all));
            if (own > 0) Draw.rope(cx, HANG - 4, Math.min(FLOOR - HANG + 2, (own + cols - 1) / cols * cell + 4));
            Draw.bell(cx, BELL, .55f, swing, swing * -1.8f, p, null, all > 0);
            if (all == 0) Draw.picture(Draw.GLOW, cx - 26, BELL - 9, 52, 52, Draw.SOOT, .55f);
            Draw.fittedCentered(p.godName, cx, 62, each - 4, .8f, all > 0 ? Draw.mix(p.color, Draw.TALLOW, .35f) : FAINT);
            if (over) {
                List<String> t = new ArrayList<String>(Arrays.asList(p.godName + ", " + p.epithet, p.trade));
                t.add(all == 0 ? "Has given you nothing yet." : all == 1 ? "One boon." : all + " boons.");
                tip(t, p.color);
            }
            int k = 0;
            for (int j = 0; j < b.boons.size(); j++) {
                BoonView v = b.boons.get(j);
                if (v.boon.patron != p) continue;
                int inRow = Math.min(cols, own - k / cols * cols);
                boon(v, cx - inRow * cell / 2 + k % cols * cell, HANG + k / cols * cell, cell - 1, mx, my);
                k++;
            }
        }
        Draw.beam(X - 6, BEAM, WIDE + 12, .625f);
        if (heard == null) Draw.centered("Nothing hangs here yet. Win a fight and one of them will answer.", X + WIDE / 2, 100, .8f, Draw.ASH, 1);
    }

    /** Tied to this bell's rope. A chord hangs from the first of its two bells, and wears the mark of the other. */
    private static int given(BuildView b, Patron p) {
        int n = 0;
        for (int i = 0; i < b.boons.size(); i++) if (b.boons.get(i).boon.patron == p) n++;
        return n;
    }

    private void boon(BoonView v, float x, float y, float size, float mx, float my) {
        boolean over = Page.within(mx, my, x, y, size, size);
        float icon = Icons.snap(size - 5, px());
        Draw.rect(x, y, size, size, 0xFF000000 | (over ? Draw.BRONZE_LIGHT : Draw.mix(v.boon.rarity.color, Draw.SOOT, .35f)));
        Draw.rect(x + 1, y + 1, size - 2, size - 2, 0xFF000000 | (over ? Draw.BRONZE_DARK : Draw.SOOT));
        Icons.boon(v.boon, x + (size - icon) / 2, y + (size - 2 - icon) / 2 + .5f, icon);
        studs(x + 1, y + size - 3, size - 2, v.level, v.boon.maxLevel);
        if (v.boon.isDuo()) {
            float m = Math.max(8, size * .42f);
            Draw.rect(x + size - m, y, m, m, 0xFF000000 | Draw.SOOT);
            Draw.crest(v.boon.patron2, x + size - m, y, m, v.boon.patron2.color, 1);
        }
        if (over) tip(tooltip(v.boon, v.level), v.boon.isDuo() ? v.boon.rarity.color : v.boon.patron.color);
    }

    /** The number in a column of its own, so that the eye can run down it. Two columns once there are too many for one. */
    private void stats(BuildView b) {
        int n = b.stats.size(), rows = (int) (stats.h / 10), cols = n > rows ? 2 : 1;
        float w = (HALF - 4) / cols, num = cols == 1 ? 30 : 23, k = cols == 1 ? .9f : .8f, y = stats.open();
        if (n == 0) Draw.text("As you came down.", RIGHT, y + 1, .85f, Draw.ASH, 1);
        int tall = Math.max(rows, (n + cols - 1) / cols);
        for (int i = 0; i < n; i++) {
            String line = b.stats.get(i);
            int cut = line.indexOf(' ');
            String v = cut < 0 ? "" : line.substring(0, cut);
            float x = RIGHT + i / tall * w, ly = y + i % tall * 10 + 1;
            Draw.right(v, x + num, ly, Draw.fit(v, num, k), v.startsWith("-") ? 0xE08A78 : Draw.BRASS);
            String name = line.substring(cut + 1);
            Draw.text(name, x + num + 4, ly, Math.min(k, (w - num - 7) / Math.max(1, Draw.width(name, 1))), Draw.TALLOW, 1);
        }
        stats.close(y + (cols == 1 ? n : tall) * 10);
    }

    /** The chords this build is closest to, and what each is still short of. */
    private void paintChords(BuildView b, float x, float y, float w, float mx, float my) {
        int[] heard = Hud.heard();
        Boon first = heard == null ? null : nearest(b, heard, null), second = first == null ? null : nearest(b, heard, first);
        if (first == null) {
            Draw.paragraph("Two boons each from two different bells, and a chord may be offered.", x, y + 2, w, .8f, Draw.ASH);
            return;
        }
        chord(b, first, heard, x, y, w, mx, my);
        if (second != null) chord(b, second, heard, x, y + 13, w, mx, my);
    }

    private static Boon nearest(BuildView b, int[] heard, Boon not) {
        Boon best = null;
        int most = 0;
        for (Boon c : Boons.all()) {
            if (!c.isDuo() || c == not || holds(b, c)) continue;
            int n = Math.min(2, heard[c.patron.ordinal()]) + Math.min(2, heard[c.patron2.ordinal()]);
            if (n > most) {
                most = n;
                best = c;
            }
        }
        return most < 2 ? null : best;
    }

    private static boolean holds(BuildView b, Boon c) {
        for (int i = 0; i < b.boons.size(); i++) if (b.boons.get(i).boon == c) return true;
        return false;
    }

    private void chord(BuildView b, Boon c, int[] heard, float x, float y, float w, float mx, float my) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 13;
        int a = Math.min(2, heard[c.patron.ordinal()]), z = Math.min(2, heard[c.patron2.ordinal()]);
        boolean open = a + z == 4;
        if (over) Draw.rect(x, y, w, 13, 0xFF000000 | Draw.BRONZE_DARK);
        Draw.crest(c.patron, x, y, 12, a > 0 ? c.patron.color : Draw.STONE, 1);
        Draw.crest(c.patron2, x + 12, y, 12, z > 0 ? c.patron2.color : Draw.STONE, 1);
        for (int i = 0; i < 4; i++) {
            boolean lit = i < 2 ? i < a : i - 2 < z;
            int color = i < 2 ? c.patron.color : c.patron2.color;
            Draw.rect(x + 28 + i * 6, y + 4, 5, 5, 0xFF000000 | Draw.SOOT);
            Draw.rect(x + 29 + i * 6, y + 5, 3, 3, 0xFF000000 | (lit ? color : Draw.STONE));
        }
        Draw.fitted(c.name, x + 56, y + 3, w - 58, .9f, open ? Draw.BRASS : over ? Draw.TALLOW : Draw.ASH);
        if (over) {
            List<String> t = tooltip(c, 1);
            t.add(open ? "It may be offered from now on." : "Needs two boons each from " + c.patron.godName + " and " + c.patron2.godName + ".");
            tip(t, c.rarity.color);
        }
    }

    // Pieces shared with the summary screen.

    static void paintWeapon(RiftScreen g, BuildView b, float x, float y, float w, float mx, float my) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 36;
        Draw.plate(x, y, w, 36, over);
        Draw.text(b.cls.label, x + 36, y + 8, Draw.BRONZE_LIGHT);
        ItemStack s = b.weapon;
        if (s == null) return;
        Draw.item(s, x + 6, y + 6, 1.5f);
        Draw.fitted(s.getDisplayName(), x + 36, y + 19, w - 44, 1f, Draw.TALLOW);
        if (over) {
            List<String> t = new ArrayList<String>();
            t.add(s.getDisplayName());
            ((ItemRiftWeapon) s.getItem()).addInformation(s, Minecraft.getMinecraft().thePlayer, t, false);
            g.tip(t, Draw.BRASS);
        }
    }

    /** Grouped by bell, chords last. */
    static void paintBoons(RiftScreen g, Pane p, BuildView b, float mx, float my) {
        if (b.boons.isEmpty()) {
            Draw.text("No bell has answered yet", p.x, p.y + 2, .85f, Draw.ASH, 1f);
            return;
        }
        // Large if there is room for all of it, and otherwise small.
        float px = g.s * Math.max(1, Math.round((float) g.mc.displayWidth / g.width)), icon = Icons.snap(24, px);
        if (hang(g, p, b, icon, 0, false, 0, 0) > p.h) icon = Icons.snap(16, px);
        float y = p.open();
        p.close(hang(g, p, b, icon, y, true, mx, my));
    }

    /** Returns the y below the last row. Only measures unless asked to draw. */
    private static float hang(RiftScreen g, Pane p, BuildView b, float icon, float y, boolean draw, float mx, float my) {
        float cell = icon + 4, tall = cell + 5, right = p.x + p.w - 4, x = p.x;
        int bells = Patron.values().length;
        for (int group = 0; group <= bells; group++) {
            Patron who = group < bells ? Patron.values()[group] : null;
            boolean first = true;
            for (int i = 0; i < b.boons.size(); i++) {
                BoonView v = b.boons.get(i);
                if ((v.boon.isDuo() ? null : v.boon.patron) != who) continue;
                float need = cell + (first ? 14 : 0);
                if (x > p.x && x + need > right) {
                    x = p.x;
                    y += tall;
                }
                if (first) {
                    if (draw && who != null) Draw.crest(who, x, y + cell / 2 - 6, 12, who.color, 1);
                    else if (draw) Draw.text("&", x + 4, y + cell / 2 - 4, Draw.BRASS);
                    x += 14;
                    first = false;
                }
                if (draw) {
                    boolean over = p.over(mx, my) && mx >= x && mx < x + cell - 1 && my >= y && my < y + cell + 3;
                    Draw.rect(x, y, cell - 1, cell - 1, 0xFF000000 | (over ? Draw.BRONZE : Draw.SOOT));
                    Draw.rect(x, y, cell - 1, 1, 0xFF000000 | v.boon.rarity.color);
                    Icons.boon(v.boon, x + (cell - 1 - icon) / 2, y + (cell - icon) / 2, icon);
                    studs(x, y + cell - 1, cell - 1, v.level, v.boon.maxLevel);
                    if (over) g.tip(tooltip(v.boon, v.level), v.boon.isDuo() ? v.boon.rarity.color : v.boon.patron.color);
                }
                x += cell;
            }
            if (!first) x += 5;
        }
        return y + tall;
    }

    /** One stud a level under the picture, all lit when there is nothing left to gain. */
    private static void studs(float x, float y, float w, int level, int max) {
        float gap = 1, each = (w - gap * (max - 1)) / max;
        int color = level >= max ? Draw.BRASS : Draw.BRONZE_LIGHT;
        for (int i = 0; i < max; i++) Draw.rect(x + i * (each + gap), y, each, 2, 0xFF000000 | (i < level ? color : Draw.STONE));
    }

    /** The mark of the bell that gave a boon, or of both. */
    static void crests(Boon b, float x, float y, boolean known) {
        Draw.crest(b.patron, x, y, 12, known ? b.patron.color : Draw.STONE, 1);
        if (b.isDuo()) Draw.crest(b.patron2, x + 11, y, 12, known ? b.patron2.color : Draw.STONE, 1);
    }

    static void paintRelics(RiftScreen g, BuildView b, float x, float y, float w, float h, float mx, float my) {
        int n = b.relics.size();
        if (n == 0) {
            Draw.text("None yet", x, y, .85f, Draw.ASH, 1f);
            return;
        }
        // Shrink the icons until every relic fits.
        float cell = 20;
        while (cell > 8 && (int) (w / cell) * (int) (h / cell) < n) cell -= 1;
        int cols = (int) (w / cell);
        for (int i = 0; i < n; i++) {
            Relic r = b.relics.get(i);
            float cx = x + i % cols * cell, cy = y + i / cols * cell;
            boolean over = mx >= cx && mx < cx + cell && my >= cy && my < cy + cell;
            Draw.rect(cx, cy, cell - 1, cell - 1, 0xFF000000 | (over ? Draw.BRONZE : Draw.SOOT));
            Draw.rect(cx, cy + cell - 2, cell - 1, 1, 0xFF000000 | r.rarity.color);
            float size = Math.min(16, cell * .85f);
            Icons.relic(r, cx + (cell - 1 - size) / 2, cy + (cell - 2 - size) / 2, size);
            if (over) g.tip(Arrays.asList(r.name, r.rarity.label + " relic", r.text), r.rarity.color);
        }
    }

    static List<String> tooltip(Boon b, int level) {
        List<String> t = new ArrayList<String>();
        t.add(b.name);
        String who = b.isDuo() ? b.patron.godName + " and " + b.patron2.godName : b.patron.godName + ", " + b.patron.epithet;
        t.add(b.rarity.label + (b.maxLevel > 1 ? " - level " + level + " of " + b.maxLevel : ""));
        t.add(b.describe(level));
        t.add(who);
        return t;
    }

    @Override
    void wheel(int dir, float mx, float my) {
        stats.wheel(dir);
    }
}
