package com.riftfall.client;

import com.riftfall.client.ClientState.BuildView;
import com.riftfall.core.Scaling;

import net.minecraft.nbt.NBTTagCompound;

final class GuiSummary extends RiftScreen {
    private static final String[] LABELS = {"Floor reached", "Rooms cleared", "Laid down", "Damage dealt", "Time", "Weight"};

    private final Scaling.Outcome outcome;
    private final int floor, rooms, kills, time, shards, heat;
    private final float damage;
    private final String seed;
    private final BuildView build;
    private Menu seen = Menu.now;
    private final Pane boons = new Pane(270, 100, 142, 58);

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
        build = new BuildView(t);
        Page.hall().cut(build.cls.ordinal());
    }

    @Override
    void layout() {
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
        Btn change = new Btn(20, 208, 112, 20, "Change class", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiAltar());
            }
        };
        change.enabled = Menu.now != null;
        btns.add(change);
        btns.add(new Btn(288, 208, 112, 20, hub ? "Title" : "Done", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                if (hub) Flow.title();
                else mc.displayGuiScreen(null);
            }
        });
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

    /** The menu that comes with the bronze already counted arrives just after this screen does. */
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
        if (Menu.inHub()) mc.displayGuiScreen(new GuiAltar());
        else mc.displayGuiScreen(null);
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        int c = build.cls.ordinal();
        com.riftfall.client.stage.TradeHall h = Page.hall();
        h.portrait = true;
        h.tick(step, c, -1, 1 << c | (Menu.now == null ? 7 : Menu.now.open()));
        h.draw((float) mc.displayWidth / mc.displayHeight, .3f, 0);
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
        String head = won ? "The bell rings" : out ? "Climbed out" : "Laid to rest";
        String line = won ? "First time in four hundred years. It needs tuning." : out ? "You kept everything you carried." : "The sexton keeps a share for his trouble.";
        float in = Math.min(1, age() / 10);
        Draw.titleFit(head, vw / 2f, 5, 360, 1.5f, c, in);
        Draw.centered(line, vw / 2f, 33, 1f, Draw.ASH, in);

        Draw.slab(6, 46, 146, 154, .8f);
        Draw.slab(264, 46, 150, 154, .8f);
        for (int i = 0; i < LABELS.length; i++) {
            float y = 52 + i * 17, a = Draw.clamp((age() - 6 - i * 4) / 6, 0, 1);
            Draw.rect(12, y + 11, 134, 1, Draw.argb(Draw.BRONZE_DARK, a));
            Draw.text(LABELS[i], 14, y, 1f, Draw.ASH, a);
            String v = value(i);
            Draw.text(v, 144 - Draw.width(v, 1), y, 1f, Draw.TALLOW, a);
        }
        float f = count(LABELS.length + 1);
        Draw.plate(11, 156, 136, 24, f >= 1);
        Draw.text("Bronze", 20, 164, Draw.TALLOW);
        String n = "+" + Math.round(shards * f);
        Draw.text(n, 139 - Draw.width(n, 1.6f), 161, 1.6f, f >= 1 ? Draw.BRASS : Draw.TALLOW, 1f);
        if (Menu.now != null && f >= 1) Draw.fitted(Menu.now.bronze + " in hand now", 14, 185, 80, .9f, Draw.ASH);
        if (!seed.isEmpty()) Draw.right("Seed " + seed, 145, 186, Draw.fit("Seed " + seed, 66, .8f), FAINT);

        Draw.text("Boons", 270, 90, .85f, Draw.ASH, 1);
        Draw.text("Relics", 270, 161, .85f, Draw.ASH, 1);
        GuiBuild.paintWeapon(this, build, 268, 50, 142, mx, my);
        GuiBuild.paintBoons(this, boons, build, mx, my);
        GuiBuild.paintRelics(this, build, 268, 172, 142, 26, mx, my);
    }

    @Override
    void wheel(int dir, float mx, float my) {
        boons.wheel(dir);
    }
}
