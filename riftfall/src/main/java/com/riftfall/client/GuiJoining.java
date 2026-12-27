package com.riftfall.client;

import com.riftfall.client.stage.CityScene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;

import java.io.IOException;

import org.lwjgl.input.Keyboard;

/** Minecraft's connecting screen with our coat on: a sign, and an eye on the other side of it that has not decided about you. */
final class GuiJoining extends GuiConnecting {
    private final String where;
    private final long since = Minecraft.getSystemTime();
    private long last = since;

    GuiJoining(GuiScreen up, Minecraft mc, String where) {
        super(up, mc, new ServerData("Riftfall", where, false));
        this.where = where;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        long now = Minecraft.getSystemTime();
        if (Page.city == null) Page.city = new CityScene(null, 0, 0);
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF080C0B);
        Page.city.tick(Math.min(5, (now - last) / 50f), 0, 0);
        last = now;
        Page.city.draw((float) mc.displayWidth / mc.displayHeight);
        Draw.begin();
        Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, .55f));
        float age = (now - since) / 50f, s = Math.max(.5f, Math.min(width / 424f, height / 240f)), cx = width / 2f, cy = height / 2f;
        Draw.frame(cx - 120 * s, cy - 44 * s, 240 * s, 104 * s);
        // It opens a crack every so often to see whether you are still there.
        float px = Draw.px();
        Draw.eye(cx, cy - 44 * s, 16 * Math.max(1, Math.round(px * 1.5f * s)) / px, age % 80 > 50 ? .35f : 0, mouseX - cx, mouseY - cy + 44 * s, false, 1);
        Draw.titleFit("Asking to be let in", cx, cy - 26 * s, 210 * s, s, Draw.TALLOW, 1, age % 40 / 26);
        Draw.fittedCentered(where, cx, cy + 6 * s, 210 * s, s, Draw.BRASS);
        Draw.fittedCentered("Escape or click to give up", cx, cy + 30 * s, 210 * s, s, Draw.ASH);
        Draw.end();
    }

    private void giveUp() throws IOException {
        Draw.click(.8f);
        if (!buttonList.isEmpty()) actionPerformed(buttonList.get(0));
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) giveUp();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        giveUp();
    }
}
