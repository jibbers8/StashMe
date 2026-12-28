package com.riftfall.client;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.gui.GuiOptions;

/** Escape, in the Staff Room. Every way out of it that is not the lift. */
final class GuiBreak extends Page {
    private static final float X = 14, WIDE = 150;
    private float copied = -100;

    GuiBreak() {
        super(null, null, null);
    }

    private abstract static class Line extends Btn {
        Line(int i, String label, int color) {
            super(X, 77 + i * 21, WIDE, 18, label, color);
        }
    }

    @Override
    void arrange() {
        btns.add(new Main(X, 70, WIDE, 23, "Back to it", null) {
            @Override
            void press() {
                back();
            }
        });
        btns.add(new Line(1, "Options", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiOptions(GuiBreak.this, mc.gameSettings));
            }
        });
        Btn b = new Line(2, Flow.address == null ? "Bring friends" : age() - copied < 30 ? "Copied" : "Copy the address", Flow.address == null ? Draw.BRONZE_LIGHT : Draw.BRASS) {
            @Override
            void press() {
                if (Flow.address == null) Flow.share();
                else {
                    setClipboardString(Flow.address);
                    copied = age();
                }
                rebuild();
            }
        };
        b.enabled = Menu.now != null && Menu.now.leader && mc.isIntegratedServerRunning();
        btns.add(b);
        btns.add(new Line(3, mc.isIntegratedServerRunning() ? "Save and quit" : "Leave", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                quit();
            }
        });
    }

    private void quit() {
        if (!mc.isIntegratedServerRunning() || Menu.now == null || Menu.now.party.size() < 2) {
            Flow.title();
            return;
        }
        ask(new Ask("You are the host", "This is your game, so everyone else has to leave as well.", new Answer(0, 2, "Save and quit", Draw.DANGER) {
            @Override
            void press() {
                Flow.title();
            }
        }, never(1, 2, "Stay")));
    }

    @Override
    void back() {
        if (asking()) super.back();
        else mc.displayGuiScreen(null);
    }

    @Override
    void enter() {
        if (!asking()) back();
    }

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.gradient(0, 0, width, height, Draw.argb(Draw.SOOT, .93f), Draw.argb(Draw.SOOT, .25f), Draw.argb(Draw.SOOT, .25f), Draw.argb(Draw.SOOT, .93f));
    }

    @Override
    void content(float mx, float my) {
        Menu m = Menu.now;
        if (m == null) return;
        PlayerClass c = m.cls;
        float k = Draw.titleScale("The Staff Room", 220, 1.5f);
        Draw.titleFit("The Staff Room", X + Draw.titleWidth("The Staff Room", k) / 2, 14, 220, 1.5f, Draw.TALLOW, 1, age() / 12);
        Draw.text(c.label + ", between shifts", X, 44, 1, Draw.TALLOW, 1);
        Draw.text(m.bronze + (m.bronze == 1 ? " seed" : " seeds") + (m.savedCls == null ? "" : ". Your " + m.savedCls.label + " is still on " + Menu.floor(m.savedFloor)), X, 56, .9f, Draw.ASH, 1);
        if (Flow.address != null) Draw.text("Friends join at " + Flow.address, X, 166, .9f, Draw.TALLOW, 1);
        else Draw.text("Friends on the same network can come too.", X, 166, .8f, Draw.ASH, 1);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return Flow.address == null;
    }
}
