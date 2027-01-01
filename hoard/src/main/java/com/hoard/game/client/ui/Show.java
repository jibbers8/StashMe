package com.hoard.game.client.ui;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Board;
import com.hoard.game.client.Noises;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** Puts a {@link Board} in front of the player and passes it the mouse and the keys. */
public class Show extends GuiScreen implements Board.Host {
    public final Board board;
    private long last;

    static {
        Glass.TELLERS.add((n, partial) -> {
            String k = Controls.name("key.hoard.pack");
            n.packKey = k.equals("none") || k.equals("?") ? null : k;
        });
    }

    public Show(Board board) {
        this.board = board;
        board.host = this;
        allowUserInput = false;
    }

    public static void open(Board b) {
        Minecraft.getMinecraft().displayGuiScreen(b == null ? null : new Show(b));
    }

    /** The page that is up, or null. */
    public static Board now() {
        GuiScreen s = Minecraft.getMinecraft().currentScreen;
        return s instanceof Show ? ((Show) s).board : null;
    }

    private float was = -1;

    /** With friends in the country it does not wait for us: whoever is struck while reading has the page out of the way at once. */
    @Override
    public void updateScreen() {
        if (mc.thePlayer == null || board instanceof com.hoard.rpg.glass.NameBoard) return;
        float now = mc.thePlayer.getHealth();
        if (was >= 0 && now < was - .4f && !mc.isGamePaused()) close();
        was = now;
    }

    private float x() {
        return Mouse.getX() * (float) width / mc.displayWidth;
    }

    private float y() {
        return height - Mouse.getY() * (float) height / mc.displayHeight;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        if (board instanceof com.hoard.rpg.glass.PackBoard) Glass.hud.opened();
    }

    /** The page before this one, on its way out, and when it was last drawn. */
    private static Board parting;
    private static long drawn;

    /** What has just been closed goes on being seen for a moment: over the game, which is the player's again already, or under the page that has come instead. */
    static void parting(Window w, float step) {
        if (parting == null) return;
        long t = System.nanoTime();
        // Forgotten somewhere, where nobody drew it: then it has been gone for a long time.
        boolean late = t - drawn > 3e9;
        drawn = t;
        if (!late) parting.frame(w, -1, -1, step);
        if (late || parting.gone()) parting = null;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        // However it came to be closed: what was set is set.
        if (board instanceof com.hoard.engine.glass.SettingsBoard) {
            Choices.save();
            Controls.save();
        }
        if (board.bow()) {
            parting = board;
            drawn = System.nanoTime();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        long t = System.nanoTime();
        float step = last == 0 ? 0 : (t - last) / 1e9f;
        last = t;
        if (!(this instanceof Title && Spare.still(board.halves()))) {
            behind(Glass.steady(step));
            if (board.halves() && stage() != null) Halves.draw(stage());
            veiled();
        }
        Window w = Window.GLASS.begin();
        try {
            parting(w, Glass.steady(step));
            board.frame(w, x(), y(), Glass.steady(step));
            if (board instanceof com.hoard.engine.glass.TitleBoard) Glass.aside(w, step);
        } finally {
            w.end();
        }
    }

    /** The picture of the country that is behind the page. */
    protected Stage stage() {
        return Glass.stage();
    }

    /** Whatever is to be seen behind the page. */
    protected void behind(float step) {
    }

    /** Whatever goes over all of that, both halves of it, but under the page. */
    protected void veiled() {
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        this.button = button;
        // One of ours may lie on a button at the side of the mouse.
        if (button > 1 && board.key((char) 0, button - 100)) return;
        // Told whole pixels, but the mouse knows better, if this is where it is.
        boolean here = Math.abs(x() - mouseX) < 2 && Math.abs(y() - mouseY) < 2;
        board.click(here ? x() : mouseX + .5f, here ? y() : mouseY + .5f, button);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        board.drop();
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long since) {
        board.drag(x(), y());
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) board.wheel(d > 0 ? 1 : -1);
    }

    /** The last key to have gone down on this page. */
    private int pressed = -1;
    /** Or the button, if that came later: -1 if it was a key. */
    private int button = -1;

    @Override
    public boolean held() {
        return button >= 0 ? Mouse.isButtonDown(button) : pressed > 0 && Keyboard.isKeyDown(pressed);
    }

    @Override
    protected void keyTyped(char letter, int code) throws IOException {
        // Held since before there was a page: whoever still walks does not call his dragon "wwww".
        if (!Keyboard.isRepeatEvent()) {
            pressed = code;
            button = -1;
        } else if (code != pressed) return;
        // A key held down means itself once: whoever leans on the one that opened a page would shut it again, or talk past
        // everything somebody has to say and give the first answer to it. Only the arrows go on, rubbing out, and whoever is writing a name.
        if (Keyboard.isRepeatEvent() && !(board instanceof com.hoard.rpg.glass.NameBoard) && !board.repeats(code)) return;
        if (board.key(letter, code)) return;
        // Held down, it says yes once.
        if (Keyboard.isRepeatEvent() && (code == Keyboard.KEY_RETURN || code == Keyboard.KEY_NUMPADENTER || code == Keyboard.KEY_SPACE)) return;
        switch (code) {
            case Keyboard.KEY_ESCAPE:
                if (!board.back()) close();
                break;
            case Keyboard.KEY_UP: case Keyboard.KEY_W: board.go(Board.UP); break;
            case Keyboard.KEY_DOWN: case Keyboard.KEY_S: board.go(Board.DOWN); break;
            case Keyboard.KEY_LEFT: case Keyboard.KEY_A: board.go(Board.LEFT); break;
            case Keyboard.KEY_RIGHT: case Keyboard.KEY_D: board.go(Board.RIGHT); break;
            case Keyboard.KEY_RETURN: case Keyboard.KEY_NUMPADENTER: case Keyboard.KEY_SPACE: board.use(); break;
            default: break;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return board.stops();
    }

    @Override
    public void noise(String name, float volume, float pitch) {
        Noises.near(name, volume, pitch);
    }

    @Override
    public void close() {
        Noises.near("ui.close", .7f, 1);
        mc.displayGuiScreen(null);
        if (mc.currentScreen == null) mc.setIngameFocus();
    }

    @Override
    public String key(String control) {
        return Controls.name(control);
    }

    @Override
    public boolean is(String control, char letter, int code) {
        net.minecraft.client.settings.KeyBinding k = Controls.find(control);
        return k != null && code != 0 && k.getKeyCode() == code;
    }
}
