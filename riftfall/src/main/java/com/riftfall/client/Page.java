package com.riftfall.client;

import com.riftfall.client.stage.CityScene;
import com.riftfall.client.stage.TradeHall;
import com.riftfall.core.PlayerClass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.util.List;

/** A menu that fills the window: a scene, a heading, a way back, and one thing to decide. */
abstract class Page extends RiftScreen {
    static final int W = 420, H = 236;
    /** How far the trades' picture is slid up to leave room for writing, in halves of the window. */
    static final float LIFT = .37f;
    private static TradeHall hall;
    static CityScene city;

    /** Where Back goes. Null means out of the menus altogether. */
    final GuiScreen up;
    private final String heading, backLabel;
    private Ask ask;
    /** Whether the server is about to know that the note has been read. */
    private static boolean told;

    /** A question that has to be answered before anything else. */
    static final class Ask {
        final String title, text;
        final Btn[] answers;

        Ask(String title, String text, Btn... answers) {
            this.title = title;
            this.text = text;
            this.answers = answers;
        }
    }

    Page(GuiScreen up, String heading, String backLabel) {
        super(W, H, false, true);
        this.up = up;
        this.heading = heading;
        this.backLabel = backLabel;
    }

    /** What the way back is called: the page it came from, or whatever is behind all of them. */
    static String out(GuiScreen up) {
        return up != null ? "Back" : Menu.inHub() ? "Staff Room" : "Leave";
    }

    /** Fill btns with everything but the way back. */
    abstract void arrange();

    abstract void content(float mx, float my);

    /** Whether something is going on that has to be let finish, so there is no way back just now. */
    boolean busy() {
        return false;
    }

    /** The server has said something new. */
    void refreshed() {
        rebuild();
    }

    static TradeHall hall() {
        Menu m = Menu.now;
        if (hall == null) hall = new TradeHall(m == null ? 0 : m.cls.ordinal(), m == null ? 7 : m.open());
        hall.portrait = false;
        // Everybody has in their hand what they would take down today.
        if (m != null) for (PlayerClass c : PlayerClass.values()) hall.hold(c.ordinal(), m.kit(c).tool);
        return hall;
    }

    static void forgetScenes() {
        hall = null;
        city = null;
    }

    @Override
    final void layout() {
        if (Menu.now != null && Menu.now.refund == 0) told = false;
        if (ask == null && Menu.now != null && Menu.now.refund > 0 && !told) ask = refund(Menu.now.refund);
        if (ask != null) {
            for (Btn b : ask.answers) btns.add(b);
            return;
        }
        if (backLabel != null && !busy()) btns.add(new Btn(6, 4, 16 + Draw.width(backLabel, 1), 16, "< " + backLabel, Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                Page.this.back();
            }
        });
        arrange();
    }

    @Override
    final void paint(float mx, float my) {
        if (heading != null) {
            // The city notices which page it is, a letter at a time.
            Draw.titleFit(heading, W / 2f, 4, 200, 1, Draw.TALLOW, 1, (age() - 3) / 11);
        }
        content(ask == null ? mx : -999, my);
        if (ask == null) return;
        Draw.rect(-ox / s, -oy / s, width / s, height / s, Draw.argb(Draw.SOOT, .72f));
        Draw.frame(74, 66, 272, 112);
        Draw.titleFit(ask.title, W / 2f, 80, 240, 1, Draw.TALLOW, 1, 1);
        List<String> l = Draw.wrap(ask.text, 236, 1);
        for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), W / 2f, 105 + i * 11, 1, Draw.TALLOW, 1);
    }

    final void ask(Ask a) {
        ask = a;
        rebuild();
        // The last answer is always the one that changes nothing.
        focus = a == null ? -1 : a.answers.length - 1;
    }

    /** For whoever comes back from before the Seedling grew what it grows now. */
    private Ask refund(int n) {
        return new Ask("The Seedling has changed", "Its old upgrades are gone, and the " + n + " seeds you put into them are back. It grows new tools, skills and things to find now.", new Answer(0, 1, "Good", Draw.BRASS) {
            @Override
            void press() {
                told = true;
                Flow.act("noted", 0, 0, "");
                ask(null);
            }
        });
    }

    final boolean asking() {
        return ask != null;
    }

    /** One of n answers along the bottom of a question. */
    abstract static class Answer extends Btn {
        Answer(int i, int n, String label, int color) {
            super(W / 2f - (n * 82 - 4) / 2f + i * 82, 148, 78, 20, label, color);
        }
    }

    final Answer never(int i, int n, String label) {
        return new Answer(i, n, label, Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                ask(null);
            }
        };
    }

    @Override
    void back() {
        if (ask != null) {
            // Going back is an answer too, and it is always the last one.
            Btn last = ask.answers[ask.answers.length - 1];
            last.press();
        } else if (up != null) mc.displayGuiScreen(up);
        else mc.displayGuiScreen(null);
    }

    /** The trades waiting behind a page about something else. */
    @Override
    void backdrop(int mouseX, int mouseY) {
        Menu m = Menu.now;
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        hall().tick(step, m == null ? 0 : m.cls.ordinal(), -1, m == null ? 7 : m.open());
        hall().draw(aspect(), LIFT, 0);
        dim(.74f);
    }

    final void dim(float a) {
        Draw.begin();
        Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, a));
    }

    final float aspect() {
        return (float) mc.displayWidth / mc.displayHeight;
    }

    /** What there is to plant. */
    final void seeds(int n) {
        Icons.named("hud/bronze", W - 22, 4, 16);
        Draw.right(Integer.toString(n), W - 25, 8, 1, Draw.BRASS);
    }

    /** The one thing a page is for. It is never quite asleep. */
    abstract static class Main extends Btn {
        private final String under;

        Main(float x, float y, float w, float h, String label, String under) {
            super(x, y, w, h, label, Draw.BRASS);
            this.under = under;
        }

        @Override
        void draw(boolean hover) {
            if (enabled) {
                float breath = .1f + .05f * (float) Math.sin(Minecraft.getSystemTime() / 420.0) + .16f * wake;
                Draw.rect(x - 2, y - 2, w + 4, h + 4, Draw.argb(Draw.BRASS, breath));
                Draw.plate(x, y, w, h, true);
                Draw.runner(x + 1, y + 1, w - 2, h - 2, Draw.beat(), 14 + 10 * wake, 0xFFFFF6D2);
            } else Draw.plateOff(x, y, w, h);
            boolean two = under != null && !under.isEmpty();
            float k = Math.min(two ? .8f : 1, (w - 16) / Math.max(1, Draw.titleWidth(label, 1)));
            Draw.titleFit(label, x + w / 2, two ? y + 4 : y + h / 2 - 8 * k, w - 12, k, enabled ? Draw.TALLOW : FAINT, 1, enabled ? 1 : 0);
            if (two) Draw.fittedCentered(under, x + w / 2, y + h - 10, w - 12, .8f, enabled ? Draw.TALLOW : FAINT);
            eye(x + w - 9, y + 1);
        }
    }

    static boolean within(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
