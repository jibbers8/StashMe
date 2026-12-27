package com.riftfall.client;

import com.riftfall.client.ClientState.BoonView;
import com.riftfall.client.ClientState.BuildView;
import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Patron;
import com.riftfall.core.Relic;
import com.riftfall.core.RewardType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.lwjgl.input.Keyboard;

/** The map, and everything the player has become. Boons hang in rows under the bell that gave them. */
final class GuiBuild extends RiftScreen {
    private static final int MID = 148, MID_W = 166, RIGHT = 324, RIGHT_W = 90;
    private final Pane boons = new Pane(MID, 57, MID_W, 92), stats = new Pane(RIGHT, 57, RIGHT_W, 169);

    GuiBuild() {
        super(420, 236, true);
    }

    @Override
    void layout() {}

    @Override
    void paint(float mx, float my) {
        ClientState.State s = ClientState.state;
        if (s != null) {
            Draw.fitted(s.title, 8, 6, 132, 1f, Draw.TALLOW);
            float x = 8;
            x = count("hud/time", Draw.time(s.time), x);
            x = count("hud/kills", Integer.toString(s.kills), x);
            x = count("hud/gold", Integer.toString(s.gold), x);
            if (s.heat > 0) count("hud/weight", Integer.toString(s.heat), x);
        }
        Draw.plate(8, 32, 132, 126, false);
        if (ClientState.map != null) {
            RoomView r = RoomMap.draw(ClientState.map, s == null ? -1 : s.room, 14, 35, 120, 1, mx, my);
            if (r != null) {
                List<String> t = new ArrayList<String>();
                t.add(r.type.label);
                if (r.reward != RewardType.NONE && !r.cleared) t.add("Reward: " + r.reward.label);
                t.add(r.cleared ? "Cleared" : r.seen < 2 ? "Unexplored" : "Visited");
                tip(t, r.type.color);
            }
        }
        if (s != null) {
            float icon = Icons.snap(16, px());
            for (int i = 0; i < 3; i++) {
                float y = 162 + i * 22;
                boolean over = mx >= 8 && mx < 140 && my >= y && my < y + 21;
                Draw.plate(8, y, 132, 21, over);
                Icons.ability(s.cls.abilities[i], 12 + (16 - icon) / 2, y + 10.5f - icon / 2, icon);
                String key = Keys.name(Keys.SKILLS[i]);
                float k = Math.min(30, Draw.width(key, 1));
                Draw.fitted(s.cls.abilities[i].label, 33, y + 7, 94 - k, 1f, i == 2 ? Draw.BRASS : Draw.TALLOW);
                Draw.right(key, 133, y + 7, Draw.fit(key, 30, 1f), Draw.ASH);
                if (over) {
                    List<String> t = new ArrayList<String>();
                    Hud.describe(t, s.cls, i);
                    tip(t, Draw.BRASS);
                }
            }
        }

        BuildView b = ClientState.build;
        if (b == null) {
            Draw.text("Nothing yet.", MID, 8, Draw.ASH);
            return;
        }
        paintWeapon(this, b, MID, 6, 264, mx, my);
        heading("Boons", b.boons.size(), MID, 46, MID_W);
        paintBoons(this, boons, b, mx, my);
        paintChords(b, MID, 152, MID_W, mx, my);
        heading("Relics", b.relics.size(), MID, 181, MID_W);
        paintRelics(this, b, MID, 192, MID_W, 34, mx, my);

        heading("Altogether", -1, RIGHT, 46, RIGHT_W);
        float y = stats.open();
        for (int i = 0; i < b.stats.size(); i++, y += 10) {
            // "+12% Damage": the number in a column of its own, so that the eye can run down it.
            String line = b.stats.get(i);
            int cut = line.indexOf(' ');
            String n = cut < 0 ? "" : line.substring(0, cut);
            Draw.right(n, RIGHT + 27, y + 1, Draw.fit(n, 27, .85f), n.startsWith("-") ? 0xE08A78 : Draw.BRASS);
            Draw.fitted(line.substring(cut + 1), RIGHT + 31, y + 1, RIGHT_W - 34, .85f, Draw.TALLOW);
        }
        stats.close(y);
    }

    private static float count(String icon, String n, float x) {
        Icons.named(icon, x, 18, 10);
        Draw.text(n, x + 12, 19, .9f, Draw.ASH, 1f);
        return x + 18 + Draw.width(n, .9f);
    }

    private static void heading(String s, int n, float x, float y, float w) {
        Draw.text(s, x, y, Draw.BRONZE_LIGHT);
        float from = x + Draw.width(s, 1) + 4, to = x + w;
        if (n >= 0) {
            String t = Integer.toString(n);
            Draw.right(t, to, y, 1f, Draw.ASH);
            to -= Draw.width(t, 1) + 4;
        }
        Draw.rect(from, y + 4, to - from, 1, Draw.argb(Draw.BRONZE_DARK, .8f));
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

    /** Screen pixels to one unit of the canvas. */
    float px() {
        return s * Math.max(1, Math.round((float) mc.displayWidth / width));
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
        (stats.over(mx, my) ? stats : boons).wheel(dir);
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE || code == Keys.BUILD.getKeyCode() || code == mc.gameSettings.keyBindInventory.getKeyCode()) mc.displayGuiScreen(null);
    }
}
