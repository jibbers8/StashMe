package com.riftfall.client;

import com.riftfall.Riftfall;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.network.LanServerDetector;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Keyboard;

/** Let them into your game, or ask to be let into theirs. */
final class GuiFriends extends Page {
    private static final float LEFT = 12, RIGHT = 216, WIDE = 192, TOP = 34;
    private final LanServerDetector.LanServerList found = new LanServerDetector.LanServerList();
    private List<LanServerDetector.LanServer> games = new ArrayList<LanServerDetector.LanServer>();
    private LanServerDetector.ThreadLanServerFind search;
    private GuiTextField field;
    private String typed = Settings.address;

    GuiFriends(GuiScreen up) {
        super(up, "Play with friends", "Title");
        try {
            search = new LanServerDetector.ThreadLanServerFind(found);
            search.setDaemon(true);
            search.start();
        } catch (IOException e) {
            Riftfall.LOG.warn("Cannot listen for games on this network", e);
        }
    }

    @Override
    void arrange() {
        btns.add(new Main(LEFT + 16, 150, WIDE - 32, 26, "Let them in", null) {
            @Override
            void press() {
                Flow.host();
            }
        });
        if (field != null) typed = field.getText();
        boolean typing = field != null && field.isFocused();
        field = new GuiTextField(0, Draw.font(), (int) RIGHT + 22, 159, 116, 10);
        field.setEnableBackgroundDrawing(false);
        field.setTextColor(Draw.TALLOW);
        field.setMaxStringLength(120);
        field.setText(typed);
        field.setFocused(typing);
        for (int i = 0; i < Math.min(3, games.size()); i++) {
            final LanServerDetector.LanServer l = games.get(i);
            btns.add(new Btn(RIGHT + 14, TOP + 42 + i * 21, WIDE - 28, 18, l.getServerMotd(), Draw.BRASS) {
                @Override
                void press() {
                    Flow.join(GuiFriends.this, l.getServerIpPort());
                }
            });
        }
        btns.add(new Btn(RIGHT + 146, 154, 32, 18, "Join", Draw.BRASS) {
            @Override
            void press() {
                join();
            }
        });
    }

    private void join() {
        String at = field.getText().trim();
        if (at.isEmpty()) field.setFocused(true);
        else Flow.join(this, at);
    }

    @Override
    void content(float mx, float my) {
        Draw.frame(LEFT - 4, TOP - 4, WIDE + 8, 156, false);
        Draw.frame(RIGHT - 4, TOP - 4, WIDE + 8, 156);
        Draw.titleFit("Host", LEFT + WIDE / 2, TOP + 9, 150, 1, Draw.TALLOW, 1, (age() - 4) / 10);
        Draw.titleFit("Join", RIGHT + WIDE / 2, TOP + 9, 150, 1, Draw.TALLOW, 1, (age() - 6) / 10);
        float y = Draw.paragraph("Opens your game to anyone on the same network, up to four of you. The address is on the next screen.", LEFT + 14, TOP + 32, WIDE - 28, 1, Draw.TALLOW);
        Draw.paragraph("From further away they need your public address, and that port let through your router.", LEFT + 14, y + 6, WIDE - 28, .85f, Draw.ASH);
        if (games.isEmpty()) {
            int dots = (int) (age() / 10) % 4;
            Draw.centered("Listening" + "...".substring(0, dots), RIGHT + WIDE / 2, TOP + 50, 1, Draw.ASH, 1);
            Draw.centered("Games open on this network show here.", RIGHT + WIDE / 2, TOP + 64, .85f, FAINT, 1);
        }
        Draw.text("Or an address", RIGHT + 16, 142, .85f, Draw.ASH, 1);
        Draw.plate(RIGHT + 14, 154, 130, 18, field.isFocused());
        field.drawTextBox();
        Draw.begin();
        if (field.getText().isEmpty() && !field.isFocused()) Draw.text("192.168.1.20:25565", RIGHT + 22, 159, FAINT);
        Draw.centered("Everyone needs Riftfall installed. Nobody needs the same trade.", W / 2f, 204, .9f, Draw.ASH, 1);
    }

    @Override
    void enter() {
        if (field.isFocused()) join();
        else Flow.host();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        super.initGui();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (search != null) search.interrupt();
        search = null;
    }

    @Override
    public void updateScreen() {
        field.updateCursorCounter();
        if (!found.getWasUpdated()) return;
        games = new ArrayList<LanServerDetector.LanServer>(found.getLanServers());
        found.setWasNotUpdated();
        rebuild();
    }

    @Override
    void clicked(float mx, float my, int button) {
        field.mouseClicked((int) mx, (int) my, button);
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (field.isFocused() && code != Keyboard.KEY_ESCAPE && code != Keyboard.KEY_RETURN && code != Keyboard.KEY_TAB && code != Keyboard.KEY_UP && code != Keyboard.KEY_DOWN) {
            field.textboxKeyTyped(c, code);
            return;
        }
        if (code == Keyboard.KEY_TAB || code == Keyboard.KEY_UP || code == Keyboard.KEY_DOWN) field.setFocused(false);
        super.keyTyped(c, code);
    }
}
