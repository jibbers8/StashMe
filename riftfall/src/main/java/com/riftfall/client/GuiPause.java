package com.riftfall.client;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.gui.GuiOptions;

/** Escape, during a run. */
final class GuiPause extends Page {
    private static final float X = 14, WIDE = 150;

    GuiPause() {
        super(null, null, null);
    }

    private abstract static class Line extends Btn {
        Line(int i, String label, int color) {
            super(X, 74 + i * 25, WIDE, 21, label, color);
        }
    }

    @Override
    void arrange() {
        btns.add(new Line(0, "Back to it", Draw.BRASS) {
            @Override
            void press() {
                GuiPause.this.back();
            }
        });
        Btn build = new Line(1, "What you carry", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiBuild());
            }
        };
        build.enabled = ClientState.build != null;
        btns.add(build);
        btns.add(new Line(2, "Options", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiOptions(GuiPause.this, mc.gameSettings));
            }
        });
        btns.add(new Line(3, "Give up", Draw.DANGER) {
            @Override
            void press() {
                giveUp();
            }
        });
        btns.add(new Line(4, mc.isIntegratedServerRunning() ? "Save and quit" : "Leave", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                quit();
            }
        });
    }

    private boolean host() {
        return mc.isIntegratedServerRunning() && ClientState.state != null && ClientState.state.party.size() > 1;
    }

    private void giveUp() {
        ask(new Ask("Give up?", ClientState.state != null && ClientState.state.party.size() > 1 ? "You climb out and keep a share of the bronze. The others carry on without you."
                : "The run ends here. You keep a share of the bronze, and nothing else.", new Answer(0, 2, "Give up", Draw.DANGER) {
            @Override
            void press() {
                mc.displayGuiScreen(null);
                Flow.act("abandon", 0, 0, "");
            }
        }, never(1, 2, "Keep going")));
    }

    private void quit() {
        if (!host()) {
            Flow.title();
            return;
        }
        ask(new Ask("They are your guests", "This is your game, so everyone else stops too. The run is saved from the start of this floor.", new Answer(0, 2, "Save and quit", Draw.DANGER) {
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
        Draw.gradient(0, 0, width, height, Draw.argb(Draw.SOOT, .93f), Draw.argb(Draw.SOOT, .45f), Draw.argb(Draw.SOOT, .45f), Draw.argb(Draw.SOOT, .93f));
    }

    @Override
    void content(float mx, float my) {
        ClientState.State st = ClientState.state;
        PlayerClass c = st == null ? null : st.cls;
        Draw.title("Resting", X + Draw.titleWidth("Resting", 1.5f) / 2, 14, 1.5f, Draw.BRASS, 1);
        if (st != null) {
            Draw.text(c.label + ", " + Menu.floor(st.floor), X, 44, 1, Draw.TALLOW, 1);
            Draw.text(Draw.time(st.time) + "   " + st.kills + " laid down" + (st.heat > 0 ? "   weight " + st.heat : ""), X, 56, .9f, Draw.ASH, 1);
        }
        if (mc.isIntegratedServerRunning()) Draw.text("You come back at the start of this floor.", X, 201, .8f, Draw.ASH, 1);
        if (Flow.address != null) Draw.text("Friends join at " + Flow.address, X, 213, .9f, Draw.TALLOW, 1);
        if (c == null) return;
        float x = 248, y = 74;
        Draw.slab(x - 10, y - 10, 172, 148, .75f);
        String[] what = {c.abilities[0].label, c.abilities[1].label, c.abilities[2].label, "Dash", "What you carry", "Choose a reward"};
        for (int i = 0; i < 6; i++) {
            float ky = y + i * 22;
            if (i < 3) Icons.ability(c.abilities[i], x, ky, 16);
            Draw.fitted(what[i], x + (i < 3 ? 21 : 0), ky + 4, i < 3 ? 95 : 116, 1, Draw.TALLOW);
            String k = Hints.name(i < 3 ? Keys.SKILLS[i] : i == 3 ? Keys.DASH : i == 4 ? Keys.BUILD : Keys.REWARDS);
            float w = Math.max(16, Draw.width(k, 1) + 9);
            Draw.plate(x + 152 - w, ky, w, 16, false);
            Draw.centered(k, x + 152 - w / 2, ky + 4, 1, Draw.BRASS, 1);
            if (i < 3 && within(mx, my, x, ky, 152, 18)) tip(java.util.Arrays.asList(c.abilities[i].label, c.abilities[i].text), Draw.BRASS);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
