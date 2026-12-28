package com.riftfall.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import java.io.IOException;

import org.lwjgl.input.Keyboard;

/** The same shift for everyone today, or one you name yourself. */
final class GuiWays extends Page {
    private static final float WIDE = 192, TOP = 40;
    private GuiTextField seed;
    private String typed = "";

    GuiWays(GuiScreen up) {
        super(up, "Other ways down", out(up));
    }

    @Override
    void arrange() {
        boolean can = Menu.now.leader;
        Main day = new Main(28, 150, WIDE - 32, 26, "Go today", null) {
            @Override
            void press() {
                GuiAltar.begin(GuiWays.this, "daily", "");
            }
        };
        day.enabled = can;
        btns.add(day);
        if (seed != null) typed = seed.getText();
        boolean typing = seed != null && seed.isFocused();
        seed = new GuiTextField(0, Draw.font(), 240, 122, 140, 10);
        seed.setEnableBackgroundDrawing(false);
        seed.setTextColor(Draw.TALLOW);
        seed.setMaxStringLength(32);
        seed.setText(typed);
        seed.setFocused(typing);
        Main go = new Main(232, 150, WIDE - 32, 26, "Go here", null) {
            @Override
            void press() {
                GuiAltar.begin(GuiWays.this, "start", seed.getText().trim());
            }
        };
        go.enabled = can;
        btns.add(go);
    }

    @Override
    void content(float mx, float my) {
        Draw.frame(8, TOP - 4, WIDE + 8, 152, false);
        Draw.frame(212, TOP - 4, WIDE + 8, 152);
        Draw.titleFit("Today's shift", 108, TOP + 10, 160, 1, Draw.TALLOW, 1, (age() - 4) / 10);
        Draw.titleFit("A named one", 312, TOP + 10, 160, 1, Draw.TALLOW, 1, (age() - 6) / 10);
        Draw.paragraph("The same rooms for everyone in the world, new at midnight UTC. Compare notes.", 26, TOP + 34, WIDE - 28, 1, Draw.TALLOW);
        if (!Menu.now.daily.isEmpty()) Draw.centered(Menu.now.daily, 108, 126, 1, Draw.ASH, 1);
        Draw.paragraph("Any word or number. The same one always leads to the same rooms.", 230, TOP + 34, WIDE - 28, 1, Draw.TALLOW);
        Draw.plate(232, 117, 160, 18, seed.isFocused());
        seed.drawTextBox();
        Draw.begin();
        if (seed.getText().isEmpty() && !seed.isFocused()) Draw.text("leave empty for any", 240, 122, FAINT);
        Draw.centered(Menu.now.leader ? "Going down as the " + Menu.now.cls.label + "." : "Only your party's leader can start a shift.", W / 2f, 206, 1, Draw.ASH, 1);
    }

    @Override
    void enter() {
        if (seed.isFocused() && Menu.now.leader) GuiAltar.begin(this, "start", seed.getText().trim());
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        super.initGui();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        seed.updateCursorCounter();
    }

    @Override
    void clicked(float mx, float my, int button) {
        if (!asking()) seed.mouseClicked((int) mx, (int) my, button);
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        boolean leaves = code == Keyboard.KEY_TAB || code == Keyboard.KEY_UP || code == Keyboard.KEY_DOWN;
        if (seed.isFocused() && !asking() && !leaves && code != Keyboard.KEY_ESCAPE && code != Keyboard.KEY_RETURN) {
            seed.textboxKeyTyped(c, code);
            return;
        }
        if (leaves) seed.setFocused(false);
        super.keyTyped(c, code);
    }
}
