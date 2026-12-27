package com.riftfall.client;

import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.MetaUpgrade;
import com.riftfall.core.Pact;
import com.riftfall.core.Patron;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Scaling;
import com.riftfall.core.Stat;
import com.riftfall.net.Net;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.lwjgl.input.Keyboard;

/** The bell frame: go down, cast bronze back onto the great bell, look things up. */
final class GuiAltar extends RiftScreen {
    private enum Tab { DESCEND("Descend"), RECAST("Recast"), CODEX("Codex"), LEDGER("Ledger");
        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private static final int TOP = 28;

    private int bronze, unlocked, maxHeat, runs, wins, kills, bestFloor;
    private int[] upgrades, pacts;
    private PlayerClass cls;
    /** Class being looked at, which may be one that is still locked. */
    private PlayerClass viewed;
    private List<String> party;
    private boolean leader, resume, inRun;
    private String daily;
    private Set<String> knownBoons, knownRelics;

    private Tab tab = Tab.DESCEND;
    private GuiTextField seed;
    private String seedText = "";
    private boolean confirmAbandon;
    private float lastAction = -100, bellAngle, bellSpeed;
    private final Pane codex = new Pane(8, TOP, 404, 202);

    GuiAltar(NBTTagCompound t) {
        super(420, 236, true);
        read(t);
        viewed = cls;
    }

    void refresh(NBTTagCompound t) {
        PlayerClass before = cls;
        int cast = ranks();
        read(t);
        if (cls != before) viewed = cls;
        if (ranks() > cast) {
            boolean piece = stage(ranks()) > stage(cast);
            bellSpeed += piece ? .09f : .035f;
            Draw.ring("toll", piece ? 1f : .5f, piece ? 1f : 1.2f);
        }
        rebuild();
    }

    private void read(NBTTagCompound t) {
        bronze = t.getInteger("shards");
        unlocked = t.getInteger("unlocked");
        maxHeat = t.getInteger("maxHeat");
        runs = t.getInteger("runs");
        wins = t.getInteger("wins");
        kills = t.getInteger("kills");
        bestFloor = t.getInteger("bestFloor");
        upgrades = ClientState.ints(t, "upgrades", MetaUpgrade.values().length);
        pacts = ClientState.ints(t, "pacts", Pact.values().length);
        cls = PlayerClass.byName(t.getString("cls"));
        party = ClientState.strings(t, "party");
        leader = t.getBoolean("leader");
        resume = t.getBoolean("resume");
        inRun = t.getBoolean("inRun");
        daily = t.getString("daily");
        knownBoons = new HashSet<String>(ClientState.strings(t, "codexBoons"));
        knownRelics = new HashSet<String>(ClientState.strings(t, "codexRelics"));
    }

    private int ranks() {
        int n = 0;
        for (int l : upgrades) n += l;
        return n;
    }

    private static int allRanks() {
        int n = 0;
        for (MetaUpgrade u : MetaUpgrade.values()) n += u.maxLevel;
        return n;
    }

    /** How much of the great bell is back, 0 to 4. */
    private static int stage(int ranks) {
        return Math.min(4, ranks * 4 / allRanks());
    }

    private boolean owned(PlayerClass c) {
        return c.unlockCost == 0 || (unlocked & 1 << c.ordinal()) != 0;
    }

    private void act(String action, int i, int v, String s) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("a", action);
        t.setInteger("i", i);
        t.setInteger("v", v);
        t.setString("s", s);
        Net.toServer(Net.ACTION, t);
        lastAction = age();
    }

    private void leave(String action, String s) {
        act(action, 0, 0, s);
        mc.displayGuiScreen(null);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        super.initGui();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (age() - lastAction < 15) ClientState.ignoreMenuUntil = ClientState.tick + 15;
    }

    // ---- layout

    @Override
    void layout() {
        for (int i = 0; i < Tab.values().length; i++) {
            final Tab t = Tab.values()[i];
            Btn b = new Btn(8 + i * 70, 3, 67, 18, t.label, Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    tab = t;
                    confirmAbandon = false;
                    rebuild();
                }
            };
            b.selected = tab == t;
            btns.add(b);
        }
        if (seed != null) seedText = seed.getText();
        boolean typing = seed != null && seed.isFocused();
        seed = null;
        if (tab == Tab.DESCEND) {
            seed = new GuiTextField(0, Draw.font(), 48, 175, 138, 10);
            seed.setEnableBackgroundDrawing(false);
            seed.setTextColor(Draw.TALLOW);
            seed.setMaxStringLength(32);
            seed.setText(seedText);
            seed.setFocused(typing);
            layoutDescend();
        } else if (tab == Tab.RECAST) layoutRecast();
    }

    private void layoutDescend() {
        PlayerClass[] all = PlayerClass.values();
        for (int i = 0; i < all.length; i++) {
            final PlayerClass c = all[i];
            ClassButton b = new ClassButton(8, TOP + i * 23, c);
            btns.add(b);
        }
        if (!owned(viewed)) {
            Btn b = new Btn(130, 149, 140, 17, "Hire for " + viewed.unlockCost + " bronze", Draw.BRASS) {
                @Override
                void press() {
                    act("class", 0, 0, viewed.name());
                }
            };
            b.enabled = bronze >= viewed.unlockCost && !inRun;
            btns.add(b);
        }

        boolean editable = !inRun && leader;
        for (final Pact p : Pact.values()) {
            float y = TOP + 13 + p.ordinal() * 15.5f;
            final int rank = pacts[p.ordinal()];
            Btn less = new Btn(368, y, 12, 12, "-", Draw.BRASS) {
                @Override
                void press() {
                    act("pact", p.ordinal(), rank - 1, "");
                }
            };
            Btn more = new Btn(400, y, 12, 12, "+", Draw.BRASS) {
                @Override
                void press() {
                    act("pact", p.ordinal(), rank + 1, "");
                }
            };
            less.enabled = editable && rank > 0;
            more.enabled = editable && rank < p.maxRank;
            btns.add(less);
            btns.add(more);
        }

        Btn start = new Btn(8, 193, 128, 21, "Descend", Draw.BRASS) {
            @Override
            void press() {
                leave("start", seed == null ? "" : seed.getText().trim());
            }
        };
        start.enabled = !inRun && leader && owned(viewed);
        Btn day = new Btn(140, 193, 88, 21, "Today's Toll", Draw.BRASS) {
            @Override
            void press() {
                leave("daily", "");
            }
        };
        day.enabled = start.enabled;
        day.tip = new ArrayList<String>(Arrays.asList("Today's Toll", "The same way down for everyone, until midnight UTC."));
        if (!daily.isEmpty()) day.tip.add(daily);
        Btn go = new Btn(232, 193, 88, 21, "Resume", Draw.BRASS) {
            @Override
            void press() {
                leave("resume", "");
            }
        };
        go.enabled = resume;
        go.tip = Arrays.asList("Resume", resume ? "Return to the run you left." : "There is no saved run.");
        Btn quit = new Btn(324, 193, 88, 21, confirmAbandon ? "Really abandon?" : "Abandon", Draw.DANGER) {
            @Override
            void press() {
                if (confirmAbandon) act("abandon", 0, 0, "");
                confirmAbandon = !confirmAbandon;
                rebuild();
            }
        };
        quit.enabled = inRun || resume;
        quit.tip = Arrays.asList("Abandon", "End the current run for good.");
        btns.add(start);
        btns.add(day);
        btns.add(go);
        btns.add(quit);
    }

    private void layoutRecast() {
        for (final MetaUpgrade u : MetaUpgrade.values()) {
            int i = u.ordinal(), row = i < 7 ? i : i - 7;
            btns.add(new UpgradeButton(i < 7 ? 8 : 266, TOP + row * 29 + (i < 7 ? 0 : 14.5f), u));
        }
    }

    private final class ClassButton extends Btn {
        private final PlayerClass c;

        ClassButton(float x, float y, PlayerClass c) {
            super(x, y, 114, 22, c.label, Draw.BRASS);
            this.c = c;
            selected = viewed == c;
        }

        @Override
        void press() {
            viewed = c;
            if (owned(c) && c != cls && !inRun) act("class", 0, 0, c.name());
            rebuild();
        }

        @Override
        void draw(boolean hover) {
            boolean own = owned(c);
            Draw.plate(x, y, w, h, hover || selected);
            Draw.fitted(c.label, x + 7, y + 4, own ? 72 : 80, 1f, !own ? Draw.ASH : selected ? Draw.BRASS : Draw.TALLOW);
            Draw.fitted(c.tagline, x + 7, y + 12.5f, w - 13, .6f, own ? Draw.ASH : FAINT);
            if (!own) Draw.right(Integer.toString(c.unlockCost), x + w - 7, y + 4, 1f, bronze >= c.unlockCost ? Draw.BRASS : Draw.ASH);
            else if (c == cls) Draw.right("Chosen", x + w - 7, y + 5, .7f, Draw.VERDIGRIS_LIGHT);
        }
    }

    private final class UpgradeButton extends Btn {
        private final MetaUpgrade u;
        private final int level, cost;

        UpgradeButton(float x, float y, MetaUpgrade u) {
            super(x, y, 146, 28, u.label, Draw.BRONZE_LIGHT);
            this.u = u;
            level = upgrades[u.ordinal()];
            cost = u.cost(level);
            enabled = cost >= 0 && bronze >= cost;
        }

        @Override
        void press() {
            act("buy", u.ordinal(), 0, "");
        }

        @Override
        void draw(boolean hover) {
            boolean full = cost < 0;
            Draw.plate(x, y, w, h, full || enabled && hover);
            Draw.item(Draw.stack(u.icon), x + 6, y + 6, 1f);
            Draw.fitted(u.label, x + 26, y + 5, 62, 1f, full ? Draw.BRASS : enabled ? Draw.TALLOW : Draw.ASH);
            for (int i = 0; i < u.maxLevel; i++) {
                float px = x + 90 + i * 6;
                Draw.rect(px, y + 6, 5, 5, 0xFF000000 | Draw.SOOT);
                Draw.rect(px + 1, y + 7, 3, 3, 0xFF000000 | (i < level ? Draw.BRASS : Draw.STONE));
            }
            Draw.fitted(u.text, x + 26, y + 16, w - 34, .75f, Draw.ASH);
            if (!full) Draw.right(Integer.toString(cost), x + w - 7, y + 5, 1f, enabled ? Draw.BRASS : FAINT);
        }
    }

    // ---- painting

    @Override
    void paint(float mx, float my) {
        line(24);
        Draw.right("bronze", vw - 9, 8, 1f, Draw.ASH);
        Draw.right(Integer.toString(bronze), vw - 13 - Draw.width("bronze", 1), 8, 1f, Draw.BRASS);
        switch (tab) {
            case DESCEND: paintDescend(mx, my); break;
            case RECAST: paintRecast(); break;
            case CODEX: paintCodex(mx, my); break;
            case LEDGER: paintLedger(); break;
            default:
        }
    }

    private void line(float y) {
        Draw.rect(6, y, vw - 12, 1, 0xFF000000 | Draw.BRONZE_DARK);
    }

    private void paintRecast() {
        int n = ranks(), all = allRanks(), stage = stage(n);
        bellSpeed += (-.02f * (float) Math.sin(bellAngle) - .02f * bellSpeed) * step;
        bellAngle += bellSpeed * step;
        Draw.greatBell(stage, 210, 42, 1f, bellAngle);
        Draw.beam(162, TOP + 2, 96, .75f);
        String[] state = {"Mostly missing", "A shoulder and a crown", "Half a bell", "Nearly round", "Whole, if cracked"};
        Draw.centered(state[stage], 210, 150, .9f, Draw.TALLOW, 1f);
        Draw.bar(162, 164, 96, 10, (float) n / all, Draw.BRONZE_LIGHT);
        Draw.centered(n + " of " + all + " cast", 210, 179, .85f, Draw.ASH, 1f);
        Draw.rule(210, 194, 90, 1);
        List<String> l = Draw.wrap("Whatever you cast back on comes down with you.", 92, .75f);
        for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), 210, 206 + i * 7.5f, .75f, Draw.ASH, 1f);
    }

    private void paintDescend(float mx, float my) {
        PlayerClass c = viewed;
        float x = 130, w = 140, y = TOP + 1;
        Draw.text(c.label, x, y, 1.2f, Draw.BRASS, 1f);
        Draw.right(c.weapon.label, x + w, y + 2, .75f, Draw.ASH);
        y = Draw.paragraph(c.tagline, x, y + 13, w, .75f, Draw.ASH) + 3;
        y = Draw.paragraph(EnumChatFormatting.GOLD + "Always  " + EnumChatFormatting.RESET + c.passive, x, y, w, .75f, Draw.TALLOW) + 3;
        for (int i = 0; i < c.abilities.length; i++) {
            Ability a = c.abilities[i];
            Draw.item(Hud.icon(a), x, y, .7f);
            Draw.text(a.label, x + 14, y, .8f, i == 2 ? Draw.BRASS : Draw.TALLOW, 1f);
            Draw.right(i == 2 ? "Ultimate" : Stat.trim(a.cooldown / 20f) + "s", x + w, y, .7f, Draw.ASH);
            y = Math.max(y + 13, Draw.paragraph(a.text, x + 14, y + 8, w - 14, .7f, Draw.ASH)) + 2;
        }

        int heat = Pact.totalHeat(pacts);
        x = 280;
        Draw.text("Weights", x, TOP + 1, Draw.BRONZE_LIGHT);
        Draw.right(heat == 0 ? "none hung" : heat + " hung, +" + heat * 8 + "% bronze", 412, TOP + 2, .8f, heat > 0 ? Draw.BRASS : Draw.ASH);
        for (Pact p : Pact.values()) {
            float py = TOP + 13 + p.ordinal() * 15.5f;
            int rank = pacts[p.ordinal()];
            boolean over = mx >= x && mx < 412 && my >= py && my < py + 14;
            if (over) {
                Draw.rect(x - 3, py - 1, 88, 14, 0xFF000000 | Draw.BRONZE_DARK);
                tip(Arrays.asList(p.label, p.text, "Weighs " + p.heat + " per rank."), Draw.BRASS);
            }
            Draw.text(p.label, x, py + 2, rank > 0 ? Draw.BRASS : Draw.ASH);
            Draw.centered(rank + "/" + p.maxRank, 390, py + 2, .9f, rank > 0 ? Draw.TALLOW : Draw.ASH, 1f);
        }

        line(166);
        Draw.text("Seed", 10, 175, Draw.ASH);
        Draw.plate(40, 170, 150, 18, seed != null && seed.isFocused());
        if (seed != null) {
            seed.drawTextBox();
            Draw.begin();
            if (seed.getText().isEmpty() && !seed.isFocused()) Draw.text("random", 48, 175, FAINT);
        }
        StringBuilder names = new StringBuilder(party.size() > 1 ? "Party: " : "Going alone");
        if (party.size() > 1)
            for (int i = 0; i < party.size(); i++) names.append(i == 0 ? "" : ", ").append(party.get(i));
        Draw.fitted(names.toString(), 198, 175, 214, 1f, Draw.TALLOW);

        String note = inRun ? "You are already down there." : !leader ? "Only the party leader can start." : !owned(viewed) ? "The " + viewed.label + " wants paying first."
                : "Going down as the " + cls.label + ".";
        Draw.centered(note, vw / 2f, 222, .9f, Draw.ASH, 1f);
    }

    private void paintCodex(float mx, float my) {
        boolean inside = codex.over(mx, my);
        float y = codex.open();
        for (Patron p : Patron.values()) {
            Draw.crest(p, 9, y - 3, 14, p.color, 1);
            Draw.text(p.godName, 26, y, Draw.TALLOW);
            Draw.text(p.epithet, 30 + Draw.width(p.godName, 1), y + 1, .8f, Draw.ASH, 1f);
            Draw.right("\"" + p.quote + "\"", 404, y + 1, .7f, FAINT);
            y = boons(p, y + 13, mx, my, inside) + 5;
        }
        Draw.text("Chords", 10, y, Draw.TALLOW);
        Draw.text("two boons from each bell, and they ring together", 14 + Draw.width("Chords", 1), y + 1, .8f, Draw.ASH, 1f);
        y = boons(null, y + 12, mx, my, inside) + 5;
        Draw.text("Relics", 10, y, Draw.TALLOW);
        y += 12;
        int i = 0;
        for (Relic r : Relics.all()) {
            float cx = 10 + i % 3 * 131, cy = y + i / 3 * 18;
            boolean known = knownRelics.contains(r.id), over = inside && hit(mx, my, cx, cy, 128, 17);
            Draw.rect(cx, cy, 128, 16, 0xFF000000 | (over ? Draw.BRONZE_DARK : Draw.SOOT));
            if (known) {
                Draw.item(Draw.stack(r.icon), cx + 1, cy + .5f, .9f);
                Draw.fitted(r.name, cx + 19, cy + 4, 106, 1f, r.rarity.color);
            } else {
                Draw.text("???", cx + 19, cy + 4, FAINT);
            }
            if (over) tip(known ? Arrays.asList(r.name, r.rarity.label + " relic", r.text)
                    : Arrays.asList("???", r.rarity.label + " relic", "Not found yet."), known ? r.rarity.color : Draw.ASH);
            i++;
        }
        codex.close(y + (i + 2) / 3 * 18);
    }

    private float boons(Patron p, float y, float mx, float my, boolean inside) {
        int i = 0;
        for (Boon b : Boons.all()) {
            if (b.isDuo() ? p != null : b.patron != p) continue;
            float cx = 10 + i % 3 * 131, cy = y + i / 3 * 13;
            boolean known = knownBoons.contains(b.id), over = inside && hit(mx, my, cx, cy, 128, 12);
            Draw.rect(cx, cy, 128, 11, 0xFF000000 | (over ? Draw.BRONZE_DARK : Draw.SOOT));
            GuiBuild.crests(b, cx + 1, cy - .5f, known);
            float in = b.isDuo() ? 26 : 16;
            Draw.fitted(known ? b.name : "???", cx + in, cy + 2, 126 - in, 1f, known ? b.rarity.color : FAINT);
            if (over) tip(known ? GuiBuild.tooltip(b, 1) : Arrays.asList("???", b.rarity.label + " boon", "Not found yet."),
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
        for (PlayerClass c : PlayerClass.values()) if (owned(c)) classes++;
        record(0, "Descents", Integer.toString(runs));
        record(1, "Bells brought home", Integer.toString(wins));
        record(2, "Success", runs == 0 ? "-" : Math.round(wins * 100f / runs) + "%");
        record(3, "Laid down", Integer.toString(kills));
        record(4, "Deepest floor", runs == 0 ? "-" : bestFloor + (bestFloor > Scaling.STORY_FLOORS ? "" : " / " + Scaling.STORY_FLOORS));
        record(5, "Heaviest win", Integer.toString(maxHeat));
        record(6, "Classes hired", classes + " / " + PlayerClass.values().length);
        record(7, "Pieces cast", ranks() + " / " + allRanks());
        record(8, "Bronze", Integer.toString(bronze));
        progress(180, "Boons heard", knownBoons.size(), Boons.all().size());
        progress(206, "Relics found", knownRelics.size(), Relics.all().size());
    }

    private static void record(int i, String label, String value) {
        float x = 8 + i % 3 * 136, y = TOP + i / 3 * 49, w = 132, h = 45;
        Draw.plate(x, y, w, h, false);
        Draw.centered(value, x + w / 2, y + 10, Draw.fit(value, w - 16, 1.8f), Draw.BRASS, 1f);
        Draw.centered(label, x + w / 2, y + 30, .9f, Draw.ASH, 1f);
    }

    private static void progress(float y, String label, int n, int of) {
        Draw.text(label, 10, y, Draw.TALLOW);
        Draw.right(n + " / " + of, 410, y, 1f, Draw.ASH);
        Draw.bar(8, y + 11, 404, 9, (float) n / Math.max(1, of), Draw.BRONZE_LIGHT);
    }

    // ---- input

    @Override
    void wheel(int dir, float mx, float my) {
        if (tab == Tab.CODEX) codex.wheel(dir);
    }

    @Override
    void clicked(float mx, float my, int button) {
        if (seed != null) seed.mouseClicked((int) mx, (int) my, button);
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(null);
        else if (seed != null && seed.isFocused()) seed.textboxKeyTyped(typed, code);
        else if (code == mc.gameSettings.keyBindInventory.getKeyCode()) mc.displayGuiScreen(null);
    }

    @Override
    public void updateScreen() {
        if (seed != null) seed.updateCursorCounter();
    }
}
