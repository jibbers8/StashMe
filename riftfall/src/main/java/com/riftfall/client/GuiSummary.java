package com.riftfall.client;

import com.riftfall.client.ClientState.BuildView;
import com.riftfall.core.Scaling;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;

import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class GuiSummary extends RiftScreen {
    private static final String[] LABELS = {"Floor reached", "Rooms cleared", "Seen to", "Damage dealt", "Time", "Complaints"};

    private final Scaling.Outcome outcome;
    private final int floor, rooms, kills, time, shards, heat;
    private final float damage;
    private final String seed, killedBy;
    private final BuildView build;
    /** What this shift made it possible to grow. */
    private final List<Unlock> opened = new ArrayList<Unlock>();
    private int counted;
    private float landed = -1;
    private Menu seen = Menu.now;
    private final Pane boons = new Pane(272, 101, 138, 57);

    GuiSummary(NBTTagCompound t) {
        super(Page.W, Page.H, false);
        outcome = ClientState.pick(Scaling.Outcome.values(), t.getInteger("outcome"));
        floor = t.getInteger("floor");
        rooms = t.getInteger("rooms");
        kills = t.getInteger("kills");
        time = t.getInteger("time");
        shards = t.getInteger("shards");
        heat = t.getInteger("heat");
        damage = t.getFloat("damage");
        seed = t.getString("seed");
        killedBy = t.getString("killedBy");
        build = new BuildView(t);
        for (String id : ClientState.strings(t, "opened")) if (Unlocks.get(id) != null) opened.add(Unlocks.get(id));
    }

    @Override
    public void initGui() {
        // Whoever was in the light on the page before this one is not who was down there.
        Page.hall().cut(build.cls.ordinal());
        super.initGui();
    }

    @Override
    void layout() {
        if (Menu.now != null) for (Unlock u : new ArrayList<Unlock>(opened)) if (Menu.now.grown.contains(u.id)) opened.remove(u);
        final boolean hub = Menu.inHub();
        Btn again = new Page.Main(143, 204, 134, 27, "Again", null) {
            @Override
            void press() {
                again();
            }
        };
        again.enabled = Menu.now != null;
        again.selected = true;
        btns.add(again);
        Btn change = new Btn(20, 208, 112, 20, hub ? "Staff Room" : "Change trade", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(hub ? null : new GuiAltar());
            }
        };
        change.enabled = Menu.now != null;
        btns.add(change);
        Btn last = new Btn(288, 208, 112, 20, hub ? "The Seedling" : "Done", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(hub ? new GuiSeedling(GuiSummary.this) : null);
            }
        };
        last.enabled = !hub || Menu.now != null;
        btns.add(last);
        if (Menu.now == null) return;
        int n = Math.min(opened.size(), opened.size() > 3 ? 2 : 3);
        for (int i = 0; i < n; i++) btns.add(new News(opened.get(i), 200 - n * 17 + i * 17 - (opened.size() > n ? 9 : 0)));
        btns.add(new Seeds());
    }

    private void again() {
        Menu m = Menu.now;
        if (m == null) return;
        if (m.leader && m.party.size() < 2) {
            Flow.descend("start", "");
            return;
        }
        // With company, "again" is a vote: everybody meets where they can see each other.
        if (!m.leader) Flow.act("ready", 1, 0, "");
        mc.displayGuiScreen(new GuiAltar());
    }

    /** The menu that comes with the seeds already counted arrives just after this screen does. */
    @Override
    public void updateScreen() {
        if (Menu.now != seen) {
            seen = Menu.now;
            rebuild();
        }
    }

    @Override
    void enter() {
        again();
    }

    @Override
    void back() {
        mc.displayGuiScreen(null);
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        int c = build.cls.ordinal();
        com.riftfall.client.stage.TradeHall h = Page.hall();
        h.portrait = true;
        h.hold(c, build.tool());
        h.tick(step, c, -1, 1 << c | (Menu.now == null ? 7 : Menu.now.open()));
        h.draw((float) mc.displayWidth / mc.displayHeight, 0, 0);
        Draw.begin();
        Draw.gradient(0, 0, width, 56 * s, Draw.argb(Draw.SOOT, .9f), Draw.argb(Draw.SOOT, .9f), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0));
    }

    private int color() {
        return outcome == Scaling.Outcome.VICTORY ? Draw.BRASS : outcome == Scaling.Outcome.EXTRACTED ? Draw.VERDIGRIS_LIGHT : Draw.DANGER;
    }

    /** Each number starts a little after the one before and eases into place. */
    private float count(int row) {
        float t = Draw.clamp((age() - 8 - row * 4) / 22, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private String value(int row) {
        float f = count(row);
        switch (row) {
            case 0: return Integer.toString(Math.round((floor + 1) * f));
            case 1: return Integer.toString(Math.round(rooms * f));
            case 2: return Integer.toString(Math.round(kills * f));
            case 3: return thousands(Math.round(damage * f));
            case 4: return Draw.time(Math.round(time * f));
            default: return Integer.toString(Math.round(heat * f));
        }
    }

    private static String thousands(int n) {
        String s = Integer.toString(n);
        for (int i = s.length() - 3; i > 0; i -= 3) s = s.substring(0, i) + "," + s.substring(i);
        return s;
    }

    @Override
    void paint(float mx, float my) {
        int c = color();
        boolean won = outcome == Scaling.Outcome.VICTORY, out = outcome == Scaling.Outcome.EXTRACTED;
        String head = won ? "Shift complete" : out ? "Clocked off" : "Taken into care";
        String line = won ? "The city wishes to thank you. It would like you to stay." : out ? "You kept everything you carried." : killedBy.isEmpty() ? "You have been planted." : killedBy;
        float in = Math.min(1, age() / 10);
        Draw.titleFit(head, vw / 2f, 5, 360, 1.5f, won ? Draw.TALLOW : c, in, age() / 16);
        Draw.centered(line, vw / 2f, 33, Draw.fit(line, vw - 16, 1f), Draw.ASH, in);

        Draw.frame(2, 44, 154, 158, false);
        Draw.frame(262, 44, 156, 158);
        for (int i = 0; i < LABELS.length; i++) {
            float y = 55 + i * 13.5f, a = Draw.clamp((age() - 6 - i * 4) / 6, 0, 1);
            Draw.rect(16, y + 10, 126, 1, Draw.argb(Draw.STONE, a));
            Draw.text(LABELS[i], 17, y, 1f, Draw.ASH, a);
            String v = value(i);
            Draw.text(v, 141 - Draw.width(v, 1), y, 1f, Draw.TALLOW, a);
        }
        seeds();
        if (!seed.isEmpty()) Draw.right("#" + seed, 408, 92, Draw.fit("#" + seed, 62, .7f), FAINT);
        int n = opened.size();
        if (n > 0 && Menu.now != null) {
            int shown = Math.min(n, n > 3 ? 2 : 3);
            float a = Draw.clamp((age() - 26) / 6, 0, 1), top = 200 - shown * 17 - (n > shown ? 9 : 0);
            Draw.gradient(vw / 2f - 49, top - 18, 98, 18, 0, 0, Draw.argb(Draw.SOOT, .8f * a), Draw.argb(Draw.SOOT, .8f * a));
            Draw.centered("New on the Seedling", vw / 2f, top - 10, .9f, Draw.VERDIGRIS_LIGHT, a);
            if (n > shown) Draw.centered("and " + (n - shown) + " more", vw / 2f, 192, .8f, Draw.ASH, a);
        }

        Draw.text("Grafts", 272, 91, .9f, Draw.ASH, 1);
        Draw.text("Lost property", 272, 160, .9f, Draw.ASH, 1);
        GuiBuild.paintWeapon(this, build, 270, 52, 140, mx, my);
        GuiBuild.paintBoons(this, boons, build, mx, my);
        GuiBuild.paintRelics(this, build, 272, 170, 136, 24, mx, my);
    }

    /** They go in one at a time, and it can be heard. */
    private void seeds() {
        float f = 1 - (float) Math.pow(1 - Draw.clamp((age() - 16) / 30, 0, 1), 2);
        int n = Math.round(shards * f);
        if (n != counted && age() > 16) {
            if (n == shards) {
                landed = age();
                play("riftfall:chime", .7f, 1.25f);
            } else if (n / Math.max(1, shards / 14) != counted / Math.max(1, shards / 14)) play("riftfall:press", .22f, 1 + .8f * f);
            counted = n;
        }
        if (shards == 0 && landed < 0 && age() > 16) landed = age() - 9;
        float hit = landed < 0 ? 0 : Math.max(0, 1 - (age() - landed) / 9);
        if (hit > 0) Draw.picture(Draw.GLOW, 70, 122, 90, 60, Draw.BRASS, hit);
        Draw.plate(11, 139, 136, 22, landed >= 0);
        Icons.named("hud/bronze", 17, 142, 16);
        boolean less = outcome == Scaling.Outcome.DEATH && shards > 0;
        Draw.text("Seeds", 37, less ? 143 : 146, Draw.TALLOW);
        if (less) Draw.fitted("the city kept a share", 37, 152, 62, .7f, Draw.ASH);
        String s = "+" + n;
        float k = 1.4f + .5f * hit;
        Draw.text(s, 139 - Draw.width(s, k), 150 - 4.2f * k, k, landed >= 0 ? Draw.BRASS : Draw.TALLOW, 1f);
    }

    /** What the seeds are for: how near they bring the next thing, and a way to it. */
    private final class Seeds extends Btn {
        Seeds() {
            super(11, 163, 136, 33, "", Draw.BRASS);
        }

        @Override
        void press() {
            mc.displayGuiScreen(new GuiSeedling(GuiSummary.this, Menu.now.goal()));
        }

        @Override
        void draw(boolean hover) {
            Menu m = Menu.now;
            Unlock g = m.goal();
            if (wake > .02f) Draw.rect(x, y, w, h, Draw.argb(Draw.STONE, .5f * wake));
            float have = Math.max(0, m.bronze - shards + counted);
            Draw.fitted((int) have + " in all", x + 4, y + 3, 60, .85f, Draw.ASH);
            int ripe = m.ripeCount();
            if (ripe > 0 && landed >= 0) Draw.right(ripe + (ripe == 1 ? " is ripe" : " are ripe"), x + w - 4, y + 3, .85f, Draw.mix(Draw.BRASS, 0xFFF6D2, .5f + .5f * (float) Math.sin(age() * .2f)));
            if (g == null) {
                Draw.fitted("Nothing left to grow", x + 4, y + 14, w - 8, .9f, Draw.VERDIGRIS_LIGHT);
                return;
            }
            boolean able = g.ready(m);
            String of = able ? (int) Math.min(have, g.cost) + "/" + g.cost : g.progress(m) + "/" + g.needs;
            if (g.deed == Unlock.Deed.BOSS && !able) of = "";
            Draw.fitted(able ? g.label : Menu.deed(g), x + 4, y + 14, w - 12 - Draw.width(of, .85f), .9f, Draw.TALLOW);
            Draw.right(of, x + w - 4, y + 14, .85f, Draw.BRASS);
            Draw.bar(x + 4, y + 25, w - 8, 5, able ? have / g.cost : (float) g.progress(m) / g.needs, able ? 0xF0A030 : Draw.ASH);
        }
    }

    /** Something that was out of reach this morning. */
    private final class News extends Btn {
        private final Unlock u;

        News(Unlock u, float y) {
            super(161, y, 98, 15, u.label, Draw.BRASS);
            this.u = u;
            tip = new ArrayList<String>(Arrays.asList(u.label, u.text, u.cost + " seeds"));
        }

        @Override
        void press() {
            mc.displayGuiScreen(new GuiSeedling(GuiSummary.this, u));
        }

        @Override
        void draw(boolean hover) {
            float in = Draw.clamp((age() - 28 - (y - 150) * .4f) / 5, 0, 1);
            if (in <= 0) return;
            Draw.plate(x, y, w, h, wake);
            Thing.in(u).get(0).draw(x + 4, y + 3.5f, 8, 1);
            Draw.fitted(label, x + 15, y + 4.5f, w - 23 - Draw.width(Integer.toString(u.cost), .8f), .8f, Draw.mix(Draw.TALLOW, Draw.BRASS, wake));
            Draw.right(Integer.toString(u.cost), x + w - 5, y + 4.5f, .8f, Draw.BRASS);
        }
    }

    @Override
    void wheel(int dir, float mx, float my) {
        boons.wheel(dir);
    }
}
