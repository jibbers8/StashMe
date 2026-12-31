package com.hoard.game.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** Lays the page out again after the size of things has changed, once whoever changed it has finished. */
final class Resize {
    private Resize() {
    }

    static void soon() {
        final Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution s = new ScaledResolution(mc);
        if (mc.currentScreen != null) mc.currentScreen.onResize(mc, s.getScaledWidth(), s.getScaledHeight());
    }
}
