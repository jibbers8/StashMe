package com.riftfall.client;

import com.riftfall.client.stage.CityScene;

import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraftforge.fml.client.GuiModList;

/** The city, whoever is about to go down into it, and the way in. */
final class GuiTitle extends RiftScreen {
    private static final float X = 14;
    private final Flow.Glance g = Flow.glance();
    private final String note;
    private long touched;

    GuiTitle(String note) {
        super(Page.W, Page.H, false, true);
        this.note = note;
        if (Page.city == null || !Page.city.titled()) Page.city = new CityScene(g.savedCls != null ? g.savedCls : g.cls, g.stage, .34f);
        Page.city.stage(g.stage);
        Page.city.shifts(g.runs + 1);
    }

    /** One of the smaller ways out: words, and a line under them when touched. */
    private abstract static class Word extends Btn {
        Word(float x, float y, String label) {
            super(x, y, Draw.width(label, 1) + 8, 14, label, Draw.BRONZE_LIGHT);
        }

        @Override
        void draw(boolean hover) {
            Draw.text(label, x + 4, y + 3, 1, hover ? Draw.BRASS : Draw.TALLOW, hover ? 1 : .82f);
            if (hover) Draw.rect(x + 4, y + 13, w - 8, 1, 0xFF000000 | Draw.BRONZE_LIGHT);
        }
    }

    private void word(float x, float y, String label, final GuiScreen to) {
        btns.add(new Word(x, y, label) {
            @Override
            void press() {
                mc.displayGuiScreen(to);
            }
        });
    }

    @Override
    void layout() {
        btns.add(new Page.Main(X, 82, 148, 28, "Play", null) {
            @Override
            void press() {
                enter();
            }
        });
        float y = 116;
        if (g.savedCls != null) {
            btns.add(new Btn(X, y, 148, 24, "Continue", Draw.BRASS) {
                @Override
                void press() {
                    Flow.resume();
                }

                @Override
                void draw(boolean hover) {
                    Draw.plate(x, y, w, h, hover);
                    Draw.centered("Continue", x + w / 2, y + 4, 1, hover ? Draw.BRASS : Draw.TALLOW, 1);
                    Draw.fittedCentered(g.savedCls.label + ", " + Menu.floor(g.savedFloor) + ", " + Draw.time(g.savedTime), x + w / 2, y + 14, w - 12, .75f, Draw.ASH);
                }
            });
            y += 30;
        }
        btns.add(new Btn(X, y, 148, 18, "Play with friends", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                mc.displayGuiScreen(new GuiFriends(GuiTitle.this));
            }
        });
        y = Math.max(y + 25, 168);
        word(X, y, "Singleplayer", new GuiSelectWorld(this));
        word(X + 82, y, "Multiplayer", new GuiMultiplayer(this));
        word(X, y + 16, "Options", new GuiOptions(this, mc.gameSettings));
        word(X + 82, y + 16, "Mods", new GuiModList(this));
        btns.add(new Word(X, y + 32, "Quit") {
            @Override
            void press() {
                mc.shutdown();
            }
        });
        Btn old = new Word(X + 82, y + 32, "Old title") {
            @Override
            void press() {
                MenuEvents.keepOldTitle();
                mc.displayGuiScreen(new GuiMainMenu());
            }
        };
        old.tip = java.util.Arrays.asList("Old title", "Minecraft's own, with Realms and languages on it.");
        btns.add(old);
    }

    @Override
    void enter() {
        Flow.play();
    }

    /** There is nowhere further back than this. */
    @Override
    void back() {}

    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF080C0B);
        Page.city.tick(step, 2f * mouseX / width - 1, 2f * mouseY / height - 1);
        Page.city.draw((float) mc.displayWidth / mc.displayHeight);
        // Enough dark under the words, and no edge to it.
        float w = Math.min(width, ox + 230 * s);
        Draw.gradient(0, 0, w, height, Draw.argb(Draw.SOOT, .82f), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, .82f));
    }

    @Override
    void paint(float mx, float my) {
        float in = Draw.clamp((age() - 3) / 12, 0, 1);
        Draw.title("Riftfall", X + 74, 22, Math.min(2, 148 / Draw.titleWidth("Riftfall", 1)), Draw.BRASS, in);
        Draw.rect(X, 57, 148 * in, 1, 0xFF000000 | Draw.BRONZE);
        Draw.fitted("Nobody ever told it to stop.", X, 63, 148, 1, Draw.TALLOW);
        if (note != null && !note.isEmpty()) {
            float w = Math.min(392, Draw.width(note, 1));
            Draw.slab(X - 5, 220, w + 10, 15, .85f);
            Draw.fitted(note, X, 224, 392, 1, Draw.TALLOW);
        }
    }

    /** It can be poked in the eye. It would rather not be. */
    @Override
    void clicked(float mx, float my, int button) {
        float x = (mx * s + ox) / width, y = (my * s + oy) / height;
        if (button != 0 || mx < X + 150 || System.currentTimeMillis() - touched < 350 || !Page.city.overEye(x, y, (float) mc.displayWidth / mc.displayHeight)) return;
        touched = System.currentTimeMillis();
        Page.city.nudge();
        play("riftfall:groan", .5f, .55f);
        play("riftfall:creak", .4f, .7f);
    }
}
