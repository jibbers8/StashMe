package com.riftfall.client;

import com.riftfall.client.ClientState.BuildView;
import com.riftfall.core.Scaling;

import net.minecraft.nbt.NBTTagCompound;

import java.io.IOException;

import org.lwjgl.input.Keyboard;

final class GuiSummary extends RiftScreen {
    private static final String[] LABELS = {"Floor reached", "Rooms cleared", "Laid down", "Damage dealt", "Time", "Weight"};

    private final Scaling.Outcome outcome;
    private final int floor, rooms, kills, time, shards, heat;
    private final float damage;
    private final String seed;
    private final BuildView build;
    private final Pane boons = new Pane(214, 94, 150, 80);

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
        btns.add(new Btn(140, 212, 100, 19, "Continue", color()) {
            @Override
            void press() {
                mc.displayGuiScreen(null);
            }
        });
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
        if (!seed.isEmpty()) Draw.fitted("Seed " + seed, 18, 189, 178, .85f, FAINT);

        GuiBuild.paintWeapon(this, build, 214, 53, 150, mx, my);
        GuiBuild.paintBoons(this, boons, build, mx, my);
        GuiBuild.paintRelics(this, build, 214, 180, 150, 28, mx, my);
    }

    @Override
    void wheel(int dir, float mx, float my) {
        boons.wheel(dir);
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE || code == Keyboard.KEY_RETURN) mc.displayGuiScreen(null);
    }
}
