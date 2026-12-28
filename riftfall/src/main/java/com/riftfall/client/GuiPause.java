package com.riftfall.client;

import com.riftfall.client.weapon.Kick;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Scaling;
import com.riftfall.core.Words;

import net.minecraft.client.gui.GuiOptions;

/** Escape, during a run. */
final class GuiPause extends Page {
    private static final float X = 14, WIDE = 150;

    GuiPause() {
        super(null, null, null);
    }

    private abstract static class Line extends Btn {
        Line(int i, String label, int color) {
            super(X, 76 + i * 21, WIDE, 18, label, color);
        }
    }

    @Override
    void arrange() {
        btns.add(new Main(X, 70, WIDE, 23, "Back to it", null) {
            @Override
            void press() {
                GuiPause.this.back();
            }
        });
        Btn build = new Line(1, "What you carry", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiBuild(false));
            }
        };
        build.enabled = ClientState.build != null;
        btns.add(build);
        btns.add(new Btn(X, 76 + 2 * 21, 72, 18, "Options", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiOptions(GuiPause.this, mc.gameSettings));
            }
        });
        // How much of all this the camera takes part in goes with the options, though Minecraft has nowhere to put it.
        btns.add(new Btn(X + 78, 76 + 2 * 21, 72, 18, shaken(), Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                Feel.shake = Feel.shake > .9f ? 0 : Feel.shake > .4f ? 1 : .5f;
                Settings.save();
                Kick.jolt(1.5f, .6f);
                GuiPause.this.initGui();
            }
        });
        btns.add(new Line(3, "I'm stuck", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(null);
                Flow.act("unstick", 0, 0, "");
            }
        });
        btns.add(new Line(4, "Give up", Draw.DANGER) {
            @Override
            void press() {
                giveUp();
            }
        });
        btns.add(new Line(5, mc.isIntegratedServerRunning() ? "Save and quit" : "Leave", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                quit();
            }
        });
    }

    private static String shaken() {
        return Feel.shake > .9f ? "Shake: all" : Feel.shake > .4f ? "Shake: half" : Feel.shake > 0 ? "Shake: little" : "Shake: none";
    }

    private boolean host() {
        return mc.isIntegratedServerRunning() && ClientState.state != null && ClientState.state.party.size() > 1;
    }

    private void giveUp() {
        ask(new Ask("Give up?", ClientState.state != null && ClientState.state.party.size() > 1 ? "You clock off and keep " + kept() + ". The others carry on without you."
                : "The shift ends here. You keep " + kept() + ", and nothing else.", new Answer(0, 2, "Give up", Draw.DANGER) {
            @Override
            void press() {
                mc.displayGuiScreen(null);
                Flow.act("abandon", 0, 0, "");
            }
        }, never(1, 2, "Keep going")));
    }

    private static String kept() {
        int n = ClientState.state == null ? 0 : ClientState.state.seeds;
        // Past the last boss the shift is won, whatever happens next.
        boolean won = ClientState.state != null && ClientState.state.floor >= Scaling.STORY_FLOORS;
        return (won ? "the seeds you have earned: " : Math.round(Scaling.Outcome.DEATH.multiplier * 100) + "% of the seeds you have earned: ") + n;
    }

    private void quit() {
        if (!host()) {
            Flow.title();
            return;
        }
        ask(new Ask("You are the host", "This is your game, so everyone else stops too. The shift is saved from the start of this floor.", new Answer(0, 2, "Save and quit", Draw.DANGER) {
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
        float k = Draw.titleScale("On a break", 200, 1.5f), px = scale();
        Draw.titleFit("On a break", X + Draw.titleWidth("On a break", k) / 2, 14, 200, 1.5f, Draw.TALLOW, 1, age() / 12);
        // It has shut its eyes too, more or less.
        Draw.eye(X + Draw.titleWidth("On a break", k) + 16, 26, 16 * Math.max(1, Math.round(px)) / px, age() < 20 ? 1 - age() / 20 : age() % 140 > 128 ? .3f : 0, mx - X - 180, my - 26, false, 1);
        if (st != null) {
            Draw.text(c.label + ", " + Menu.floor(st.floor), X, 44, 1, Draw.TALLOW, 1);
            Draw.text(Draw.time(st.time) + "   " + st.kills + " seen to" + (st.heat > 0 ? "   " + st.heat + (st.heat == 1 ? " complaint" : " complaints") : ""), X, 56, .9f, Draw.ASH, 1);
        }
        if (mc.isIntegratedServerRunning()) Draw.text("You come back at the start of this floor.", X, 203, .8f, Draw.ASH, 1);
        if (Flow.address != null) Draw.text("Friends join at " + Flow.address, X, 214, .9f, Draw.TALLOW, 1);
        if (c == null) return;
        float x = 248, y = 76;
        Draw.frame(x - 12, y - 12, 176, 152);
        String[] what = {st.skills[0].label, st.skills[1].label, st.skills[2].label, "Dash", "The map", "Choose a graft"};
        String[] does = {Words.verb(st.skills[0]), Words.verb(st.skills[1]), Words.verb(st.skills[2]), "nothing can touch you meanwhile", "and what you carry", "when one is waiting"};
        for (int i = 0; i < 6; i++) {
            float ky = y + i * 21.5f;
            if (i < 3) Icons.ability(st.skills[i], x, ky, 16);
            Draw.fitted(what[i], x + (i < 3 ? 21 : 0), ky, i < 3 ? 95 : 116, 1, Draw.TALLOW);
            Draw.fitted(does[i], x + (i < 3 ? 21 : 0), ky + 10, i < 3 ? 95 : 116, .8f, Draw.ASH);
            String cap = Hints.name(i < 3 ? Keys.SKILLS[i] : i == 3 ? Keys.DASH : i == 4 ? Keys.BUILD : Keys.REWARDS);
            Draw.key(cap, x + 152 - Draw.keyWidth(cap), ky + 1);
            if (i < 3 && within(mx, my, x, ky, 152, 18)) tip(java.util.Arrays.asList(st.skills[i].label, st.skills[i].text), Draw.BRASS);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
