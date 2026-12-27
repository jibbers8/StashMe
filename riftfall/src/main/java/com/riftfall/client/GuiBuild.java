package com.riftfall.client;

import com.riftfall.client.ClientState.BoonView;
import com.riftfall.client.ClientState.BuildView;
import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.Boon;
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

/** Large map and the current build. */
final class GuiBuild extends RiftScreen {
    private final Pane boons = new Pane(178, 62, 130, 104), stats = new Pane(316, 62, 96, 164);

    GuiBuild() {
        super(420, 236, true);
    }

    @Override
    void layout() {}

    @Override
    void paint(float mx, float my) {
        ClientState.State s = ClientState.state;
        if (s != null) {
            Draw.fitted(s.title, 8, 7, 162, 1f, Draw.TALLOW);
            Draw.text("Time " + Draw.time(s.time) + "   Kills " + s.kills + (s.heat > 0 ? "   Weight " + s.heat : ""), 8, 222, .9f, Draw.ASH, 1f);
        }
        Draw.plate(8, 19, 162, 162, false);
        if (ClientState.map != null) {
            RoomView r = RoomMap.draw(ClientState.map, s == null ? -1 : s.room, 14, 25, 150, 1, mx, my);
            if (r != null) {
                List<String> t = new ArrayList<String>();
                t.add(r.type.label);
                if (r.reward != RewardType.NONE && !r.cleared) t.add("Reward: " + r.reward.label);
                t.add(r.cleared ? "Cleared" : r.seen < 2 ? "Unexplored" : "Visited");
                tip(t, r.type.color);
            }
        }
        if (s != null) {
            for (int i = 0; i < 3; i++) {
                float x = 8 + i * 55;
                boolean over = mx >= x && mx < x + 52 && my >= 186 && my < 216;
                Draw.plate(x, 186, 52, 30, over);
                Icons.ability(s.cls.abilities[i], x + 5, 190, 12.8f);
                String key = Keys.name(Keys.SKILLS[i]);
                Draw.right(key, x + 47, 192, Draw.fit(key, 25, 1f), Draw.ASH);
                Draw.fittedCentered(s.cls.abilities[i].label, x + 26, 205, 44, .8f, i == 2 ? Draw.BRASS : Draw.TALLOW);
                if (over) {
                    List<String> t = new ArrayList<String>();
                    Hud.describe(t, s.cls, i);
                    tip(t, Draw.BRASS);
                }
            }
        }

        BuildView b = ClientState.build;
        if (b == null) {
            Draw.text("No build yet.", 178, 8, Draw.ASH);
            return;
        }
        paintWeapon(this, b, 178, 6, 234, mx, my);
        Draw.text("Boons", 178, 50, Draw.BRONZE_LIGHT);
        Draw.right(Integer.toString(b.boons.size()), 306, 50, 1f, Draw.ASH);
        paintBoons(this, boons, b, mx, my);
        Draw.text("Relics", 178, 172, Draw.BRONZE_LIGHT);
        paintRelics(this, b, 178, 183, 128, 42, mx, my);

        Draw.text("Stats", 316, 50, Draw.BRONZE_LIGHT);
        float y = stats.open();
        for (int i = 0; i < b.stats.size(); i++, y += 9) {
            String line = b.stats.get(i);
            Draw.text(line, 316, y, Draw.fit(line, 92, .85f), Draw.TALLOW, 1f);
        }
        stats.close(y);
    }

    // Pieces shared with the summary screen.

    static void paintWeapon(RiftScreen g, BuildView b, float x, float y, float w, float mx, float my) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 36;
        Draw.plate(x, y, w, 36, over);
        Draw.text(b.cls.label, x + 34, y + 7, Draw.BRONZE_LIGHT);
        ItemStack s = b.weapon;
        if (s == null) return;
        Draw.item(s, x + 7, y + 6, 1.5f);
        Draw.fitted(s.getDisplayName(), x + 34, y + 19, w - 42, 1f, Draw.TALLOW);
        if (over) {
            List<String> t = new ArrayList<String>();
            t.add(s.getDisplayName());
            ((ItemRiftWeapon) s.getItem()).addInformation(s, Minecraft.getMinecraft().thePlayer, t, false);
            g.tip(t, Draw.BRASS);
        }
    }

    static void paintBoons(RiftScreen g, Pane p, BuildView b, float mx, float my) {
        boolean inside = p.over(mx, my);
        float y = p.open();
        for (int i = 0; i < b.boons.size(); i++, y += 13) {
            BoonView v = b.boons.get(i);
            boolean over = inside && my >= y && my < y + 13;
            if (over) Draw.rect(p.x, y, p.w - 4, 12, 0xFF000000 | Draw.BRONZE_DARK);
            crests(v.boon, p.x + 1, y, true);
            String lvl = v.boon.maxLevel > 1 ? Draw.roman(v.level) : "";
            float in = v.boon.isDuo() ? 25 : 15;
            Draw.fitted(v.boon.name, p.x + in, y + 2, p.w - 25 - in, 1f, over ? Draw.BRASS : Draw.TALLOW);
            Draw.right(lvl, p.x + p.w - 8, y + 2, 1f, v.level >= v.boon.maxLevel ? Draw.BRASS : Draw.ASH);
            if (over) g.tip(tooltip(v.boon, v.level), v.boon.patron.color);
        }
        if (b.boons.isEmpty()) Draw.text("None yet", p.x, y, .85f, Draw.ASH, 1f);
        p.close(y);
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
            Icons.relic(r, cx + (cell - 1) / 2 - Math.min(8, cell * .4f), cy + (cell - 1) / 2 - Math.min(8, cell * .4f), Math.min(16, cell * .8f));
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
