package com.riftfall.client;

import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** The two pages that can be looked at in the middle of a run: where you are, and what you have. */
abstract class RunPage extends RiftScreen {
    static final int W = 420, H = 236;
    private final boolean onMap;

    /** turned: reached from the other page, not from the game. */
    RunPage(boolean onMap, boolean turned) {
        super(W, H, false, turned);
        this.onMap = onMap;
    }

    private static final class Tab extends Btn {
        private final Class<? extends GuiScreen> page;
        private final String key;

        Tab(float x, String label, String key, boolean on, Class<? extends GuiScreen> page) {
            super(x, 3, 104, 17, label, Draw.BRASS);
            this.page = page;
            this.key = key;
            selected = on;
        }

        @Override
        void press() {
            if (!selected) turn(page == GuiMap.class);
        }

        @Override
        void draw(boolean hover) {
            float k = Draw.fit(label, w - 30, 1);
            int c = Draw.mix(Draw.ASH, Draw.BRASS, wake);
            Draw.centered(label, x + w / 2 - 5, y + 4, k, c, 1);
            float kx = x + w / 2 - 5 + Draw.width(label, k) / 2 + 5;
            Draw.text(key, kx, y + 4, k, FAINT, 1);
            // The line under the page you are on is full. Under the hand, the other one fills from the left.
            Draw.rect(x + 4, y + 15, w - 8, 1, 0xFF000000 | Draw.STONE);
            if (wake > 0) Draw.rect(x + 4, y + 14.5, (w - 8) * wake, 1.5, 0xFF000000 | Draw.BRASS);
        }
    }

    static void turn(boolean map) {
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(map ? new GuiMap(true) : new GuiBuild(true));
    }

    @Override
    void layout() {
        btns.add(new Tab(W / 2f - 106, "The map", Keys.name(Keys.BUILD), onMap, GuiMap.class));
        btns.add(new Tab(W / 2f + 2, "What you carry", Keys.name(mc.gameSettings.keyBindInventory), !onMap, GuiBuild.class));
    }

    /** The run in one line, either side of the tabs. */
    @Override
    void paint(float mx, float my) {
        ClientState.State st = ClientState.state;
        if (st == null) return;
        Draw.fitted(st.title, 6, 7, 96, 1, Draw.TALLOW);
        float x = W - 4;
        x = count("hud/gold", Integer.toString(st.gold), x);
        x = count("hud/kills", Integer.toString(st.kills), x);
        x = count("hud/time", Draw.time(st.time), x);
        if (st.heat > 0 && x > 340) count("hud/weight", Integer.toString(st.heat), x);
    }

    private static float count(String icon, String n, float x) {
        x -= Draw.width(n, .9f);
        Draw.text(n, x, 8, .9f, Draw.TALLOW, 1);
        Icons.named(icon, x - 12, 7, 10);
        return x - 17;
    }

    static void heading(String s, int n, float x, float y, float w) {
        Draw.text(s, x, y, Draw.BRONZE_LIGHT);
        float from = x + Draw.width(s, 1) + 4, to = x + w;
        if (n >= 0) {
            String t = Integer.toString(n);
            Draw.right(t, to, y, 1f, Draw.ASH);
            to -= Draw.width(t, 1) + 4;
        }
        if (to > from) Draw.rect(from, y + 4, to - from, 1, Draw.argb(Draw.STONE, .9f));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return fighting();
    }

    /** Each key goes to its own page, and out again from there. */
    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        boolean map = code == Keys.BUILD.getKeyCode(), bag = code == mc.gameSettings.keyBindInventory.getKeyCode();
        if (map && onMap || bag && !onMap || code == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(null);
        else if (map || bag || code == Keyboard.KEY_TAB) {
            Draw.click(1.2f);
            turn(!onMap);
        } else super.keyTyped(typed, code);
    }
}
