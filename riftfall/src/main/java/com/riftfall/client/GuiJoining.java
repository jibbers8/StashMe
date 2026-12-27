package com.riftfall.client;

import com.riftfall.client.stage.BellScene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;

import java.io.IOException;

import org.lwjgl.input.Keyboard;

/** Minecraft's connecting screen with our coat on. */
final class GuiJoining extends GuiConnecting {
    private final String where;
    private long last = Minecraft.getSystemTime();

    GuiJoining(GuiScreen up, Minecraft mc, String where) {
        super(up, mc, new ServerData("Riftfall", where, false));
        this.where = where;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        long now = Minecraft.getSystemTime();
        if (Page.bell == null) Page.bell = new BellScene(null, 0, 0);
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF080C0B);
        Page.bell.tick(Math.min(5, (now - last) / 50f), 0, 0);
        last = now;
        Page.bell.draw((float) mc.displayWidth / mc.displayHeight);
        Draw.begin();
        Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, .6f));
        float s = Math.max(.5f, Math.min(width / 424f, height / 240f));
        Draw.titleFit("Knocking", width / 2f, height / 2f - 26 * s, width - 20, s, Draw.BRASS, 1);
        Draw.fittedCentered(where, width / 2f, height / 2f, width - 20, s, Draw.TALLOW);
        Draw.fittedCentered("Escape or click to give up", width / 2f, height / 2f + 24 * s, width - 20, s, Draw.ASH);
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
