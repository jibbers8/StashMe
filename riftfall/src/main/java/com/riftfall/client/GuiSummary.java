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
    private final Pane boons = new Pane(214, 94, 150, 78);

    GuiSummary(NBTTagCompound t) {
        super(380, 232, true);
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
    }

    @Override
    void layout() {
        final boolean hub = Menu.inHub();
        Btn again = new Btn(16, 211, 128, 21, "Again", Draw.BRASS) {
            @Override
            void press() {
                again();
            }
        };
        again.enabled = Menu.now != null;
        again.selected = true;
        btns.add(again);
        Btn change = new Btn(150, 211, 104, 21, "Change class", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiAltar());
            }
        };
        change.enabled = Menu.now != null;
        btns.add(change);
        btns.add(new Btn(260, 211, 104, 21, hub ? "Title" : "Done", Draw.BRONZE_LIGHT) {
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
        if (!Menu.inHub()) {
            super.backdrop(mouseX, mouseY);
            return;
        }
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        int c = build.cls.ordinal();
        Page.hall().tick(step, c, -1, Menu.now.open());
        Page.hall().draw((float) mc.displayWidth / mc.displayHeight, .1f, 0);
        Draw.begin();
        Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, .55f));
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
        Draw.titleFit(head, vw / 2f, 0, 360, 1.5f, c, in);
        Draw.rule(vw / 2f, 25, 200, in);
        Draw.centered(line, vw / 2f, 35, 1f, Draw.ASH, in);

        for (int i = 0; i < LABELS.length; i++) {
            float y = 53 + i * 17, a = Draw.clamp((age() - 6 - i * 4) / 6, 0, 1);
            Draw.rect(16, y + 11, 182, 1, Draw.argb(Draw.BRONZE_DARK, a));
            Draw.text(LABELS[i], 21, y, 1f, Draw.ASH, a);
            String v = value(i);
            Draw.text(v, 193 - Draw.width(v, 1), y, 1f, Draw.TALLOW, a);
        }
        float f = count(LABELS.length + 1);
        Draw.plate(16, 156, 182, 26, f >= 1);
        Draw.text("Bronze", 25, 165, Draw.TALLOW);
        String n = "+" + Math.round(shards * f);
        Draw.text(n, 189 - Draw.width(n, 1.6f), 162, 1.6f, f >= 1 ? Draw.BRASS : Draw.TALLOW, 1f);
        if (Menu.now != null && f >= 1) Draw.fitted(Menu.now.bronze + " in hand. The bell could use it.", 18, 186, 178, .9f, Draw.ASH);
        if (!seed.isEmpty()) Draw.fitted("Seed " + seed, 18, 197, 178, .85f, FAINT);

        GuiBuild.paintWeapon(this, build, 214, 53, 150, mx, my);
        GuiBuild.paintBoons(this, boons, build, mx, my);
        GuiBuild.paintRelics(this, build, 214, 178, 150, 28, mx, my);
    }

    @Override
    void wheel(int dir, float mx, float my) {
        boons.wheel(dir);
    }
}
