package com.riftfall.client;

import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

import org.lwjgl.input.Keyboard;

/** Minecraft's own options, except that Escape goes back to the page they were opened from. Theirs drops whoever presses it into the game. */
final class GuiSettings extends GuiOptions {
    private final GuiScreen up;

    GuiSettings(GuiScreen up) {
        super(up, up.mc.gameSettings);
        this.up = up;
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code != Keyboard.KEY_ESCAPE) {
            super.keyTyped(typed, code);
            return;
        }
        mc.gameSettings.saveOptions();
        mc.displayGuiScreen(up);
    }
}
