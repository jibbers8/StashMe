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

/** Everything the player has become: who they are, and what has grown out of them, a stem for each of the six systems. */
final class GuiBuild extends RunPage {
    /** The left column has the person in it. The rest is what they carry, a row to a system. */
    private static final float LEFT = 6, LEFT_W = 116, X = 132, WIDE = 284, TOP = 25, ROW = 19.5f, NODES = X + 64;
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
            if (ClientState.build != null) h.hold(c, ClientState.build.tool());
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
        stems(b, mx, my);

        heading("Hybrids within reach", -1, X, 146, HALF);
        paintHybrids(b, X, 157, HALF, mx, my);
        heading("Lost property", b.relics.size(), X, 187, HALF);
        paintRelics(this, b, X, 198, HALF, 38, mx, my);
        heading("Altogether", -1, RIGHT, 146, HALF);
        stats(b);
    }

    private void abilities(ClientState.State st, float mx, float my) {
        float w = (LEFT_W - 4) / 3, icon = Icons.snap(16, scale());
        for (int i = 0; i < 3; i++) {
            float x = LEFT + i * (w + 2), y = 207;
            boolean over = Page.within(mx, my, x, y, w, 25);
            Draw.plate(x, y, w, 25, over);
            Icons.ability(st.skills[i], x + 4, y + 12.5f - icon / 2, icon);
            String key = Keys.name(Keys.SKILLS[i]);
            Draw.fittedCentered(key, x + 4 + icon + (w - icon - 7) / 2, y + 9, w - icon - 9, 1, i == 2 ? Draw.BRASS : Draw.TALLOW);
            if (!over) continue;
            List<String> t = new ArrayList<String>();
            Hud.describe(t, st.skills[i]);
            tip(t, Draw.BRASS);
        }
    }

    /** Rooted in the figure on the left, and as long as what is on them. Whatever is under the hand has sap sent out to it. */
    private void stems(BuildView b, float mx, float my) {
        int[] all = Hud.heard();
        float fromX = LEFT + LEFT_W * .6f, fromY = 88;
        for (int pass = 0; pass < 2; pass++)
            for (Patron p : Patron.values()) {
                int i = p.ordinal(), own = given(b, p), n = all == null ? 0 : all[i];
                float y = TOP + ROW * i, mid = y + 8, grown = Draw.clamp((age() - 2 - i) / 7, 0, 1);
                boolean over = Page.within(mx, my, X - 4, y, WIDE + 4, ROW - 1);
                if (pass == 0) {
                    if (n == 0) Draw.stem(X - 14, mid, X - 2, mid, 0, 1.5, 1, 0, .8f);
                    else {
                        Draw.stem(fromX, fromY + i * 1.5f, fromX + (X - 6 - fromX) * grown, fromY + (mid - fromY) * grown, (2.5f - i) * 2.4f, 3, 2.5, p.color, 1);
                        if (grown >= 1) Draw.stem(X - 6, mid, Math.max(NODES - 4, NODES + (own - .5f) * cell(own)), mid, 0, 2.5, 1.5, p.color, 1);
                    }
                    continue;
                }
                Draw.disc(X + 6, mid, 9, 0xFF000000 | Draw.SOOT);
                Draw.crest(p, X, y + 2, 12, n > 0 ? p.color : Draw.STONE, 1);
                Draw.rect(X + 17, y + 3, Math.min(42, Draw.width(p.godName, .9f)) + 3, 10, 0xF0000000 | Draw.SOOT);
                Draw.fitted(p.godName, X + 18, y + 4, 42, .9f, n > 0 ? Draw.mix(p.color, Draw.TALLOW, over ? .7f : .35f) : FAINT);
                float x = NODES, cell = cell(own);
                boolean on = false;
                if (grown >= 1) for (int j = 0; j < b.boons.size(); j++) {
                    BoonView v = b.boons.get(j);
                    if (v.boon.patron != p) continue;
                    on |= graft(v, x, y, 18, mx, my);
                    x += cell;
                }
                if (own < n) Draw.text("and " + (n - own) + (n - own == 1 ? " hybrid" : " hybrids"), x + 3, y + 4, .8f, Draw.ASH, 1);
                if (n == 0 && all != null) Draw.text("nothing yet", NODES, y + 4, .8f, 0x4A5A54, 1);
                if (!over || on) continue;
                List<String> t = new ArrayList<String>(Arrays.asList(p.godName + ", " + p.epithet, p.trade));
                t.add(n == 0 ? "Has not taken to you yet." : n == 1 ? "One graft." : n + " grafts.");
                tip(Terms.with(t), p.color);
            }
        if (all == null) {
            Draw.slab(X + 66, 66, 212, 34, .9f);
            Draw.centered("Nothing has grown on you yet.", X + 172, 72, 1, Draw.TALLOW, 1);
            Draw.centered("Win a fight and something will be held out.", X + 172, 85, .9f, Draw.ASH, 1);
        }
    }

    /** Closer together once they would run off the end. */
    private static float cell(int n) {
        return Math.min(20, (X + WIDE - NODES) / Math.max(1, n));
    }

    /** On this system's own stem. A hybrid is on the first of its two, and wears the mark of the other. */
    private static int given(BuildView b, Patron p) {
        int n = 0;
        for (int i = 0; i < b.boons.size(); i++) if (b.boons.get(i).boon.patron == p) n++;
        return n;
    }

    private boolean graft(BoonView v, float x, float y, float size, float mx, float my) {
        boolean over = Page.within(mx, my, x, y, size, size);
        float icon = Icons.snap(size - 5, scale());
        Draw.rect(x, y, size, size, 0xFF000000 | (over ? Draw.BRASS : Draw.mix(v.boon.rarity.color, Draw.SOOT, .35f)));
        Draw.rect(x + 1, y + 1, size - 2, size - 2, 0xFF000000 | (over ? Draw.STONE : Draw.SOOT));
        Icons.boon(v.boon, x + (size - icon) / 2, y + (size - 2 - icon) / 2 + .5f, icon);
        marks(x + 1, y + size - 3, size - 2, v.level, v.boon.maxLevel);
        if (v.boon.isDuo()) {
            float m = Math.max(8, size * .42f);
            Draw.rect(x + size - m, y, m, m, 0xFF000000 | Draw.SOOT);
            Draw.crest(v.boon.patron2, x + size - m, y, m, v.boon.patron2.color, 1);
        }
        if (over) tip(tooltip(v.boon, v.level), v.boon.isDuo() ? v.boon.rarity.color : v.boon.patron.color);
        return over;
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

    /** The hybrids this build is closest to, and what each is still short of. */
    private void paintHybrids(BuildView b, float x, float y, float w, float mx, float my) {
        int[] heard = Hud.heard();
        Boon first = heard == null ? null : nearest(b, heard, null), second = first == null ? null : nearest(b, heard, first);
        if (first == null) {
            Draw.paragraph("Two grafts each from two different systems, and a hybrid may be offered.", x, y + 2, w, .8f, Draw.ASH);
            return;
        }
        hybrid(b, first, heard, x, y, w, mx, my);
        if (second != null) hybrid(b, second, heard, x, y + 13, w, mx, my);
    }

    private static Boon nearest(BuildView b, int[] heard, Boon not) {
        Boon best = null;
        int most = 0;
        Patron[] all = Patron.values();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                int n = Math.min(2, heard[i]) + Math.min(2, heard[j]);
                if (n <= most) continue;
                Boon c = Boons.hybrid(all[i], all[j]);
                if (c == null || c == not || holds(b, c)) continue;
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

    private void hybrid(BuildView b, Boon c, int[] heard, float x, float y, float w, float mx, float my) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 13;
        int a = Math.min(2, heard[c.patron.ordinal()]), z = Math.min(2, heard[c.patron2.ordinal()]);
        boolean open = a + z == 4;
        if (over) Draw.rect(x, y, w, 13, 0xFF000000 | Draw.STONE);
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
            t.add(open ? "It may be offered from now on." : "Needs two grafts each from " + c.patron.godName + " and " + c.patron2.godName + ".");
            tip(t, c.rarity.color);
        }
    }

    // Pieces shared with the summary screen.

    static void paintWeapon(RiftScreen g, BuildView b, float x, float y, float w, float mx, float my) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 36;
        Draw.plate(x, y, w, 36, over);
        Draw.fitted(b.cls.label, x + 36, y + 8, w - 42, 1f, Draw.BRONZE_LIGHT);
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

    /** Grouped by system, hybrids last. */
    static void paintBoons(RiftScreen g, Pane p, BuildView b, float mx, float my) {
        if (b.boons.isEmpty()) {
            Draw.text("Nothing took", p.x, p.y + 2, .85f, Draw.ASH, 1f);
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
        int systems = Patron.values().length;
        for (int group = 0; group <= systems; group++) {
            Patron who = group < systems ? Patron.values()[group] : null;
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
                    Draw.rect(x, y, cell - 1, cell - 1, 0xFF000000 | (over ? Draw.STONE : Draw.SOOT));
                    Draw.rect(x, y, cell - 1, 1, 0xFF000000 | v.boon.rarity.color);
                    Icons.boon(v.boon, x + (cell - 1 - icon) / 2, y + (cell - icon) / 2, icon);
                    marks(x, y + cell - 1, cell - 1, v.level, v.boon.maxLevel);
                    if (over) g.tip(tooltip(v.boon, v.level), v.boon.isDuo() ? v.boon.rarity.color : v.boon.patron.color);
                }
                x += cell;
            }
            if (!first) x += 5;
        }
        return y + tall;
    }

    /** A leaf-green mark for each level under the picture, and sap once there is nothing left to gain. */
    private static void marks(float x, float y, float w, int level, int max) {
        float gap = 1, each = (w - gap * (max - 1)) / max;
        int color = level >= max ? Draw.BRASS : 0x79B04E;
        for (int i = 0; i < max; i++) Draw.rect(x + i * (each + gap), y, each, 2, 0xFF000000 | (i < level ? color : Draw.STONE));
    }

    /** The mark of the system a graft is from, or of both. */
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
            Draw.rect(cx, cy, cell - 1, cell - 1, 0xFF000000 | (over ? Draw.STONE : Draw.SOOT));
            Draw.rect(cx, cy + cell - 2, cell - 1, 1, 0xFF000000 | r.rarity.color);
            float size = Math.min(16, cell * .85f);
            Icons.relic(r, cx + (cell - 1 - size) / 2, cy + (cell - 2 - size) / 2, size);
            if (over) g.tip(tooltip(r), r.rarity.color);
        }
    }

    /** Whose it was belongs at the end of this. */
    static List<String> tooltip(Relic r) {
        return Terms.with(new ArrayList<String>(Arrays.asList(r.name, r.rarity.label + ", lost property", r.text, "\u00a77" + r.story)));
    }

    static List<String> tooltip(Boon b, int level) {
        List<String> t = new ArrayList<String>();
        t.add(b.name);
        String who = b.isDuo() ? b.patron.godName + " and " + b.patron2.godName : b.patron.godName + ", " + b.patron.epithet;
        t.add(b.rarity.label + (b.maxLevel > 1 ? " - level " + level + " of " + b.maxLevel : ""));
        t.add(b.describe(level));
        t.add(who);
        return Terms.with(t);
    }

    @Override
    void wheel(int dir, float mx, float my) {
        stats.wheel(dir);
    }
}
