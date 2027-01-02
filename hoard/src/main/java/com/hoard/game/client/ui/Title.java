package com.hoard.game.client.ui;

import com.hoard.engine.gl.Renderer;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.LookBoard;
import com.hoard.engine.glass.TitleBoard;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.client.Client;
import com.hoard.game.client.Eyes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;

import java.util.ArrayList;
import java.util.List;

/** The title: the country itself, seen from its finest places one after another, with nobody in it yet. */
public final class Title extends Show {
    private static final float EACH = 26, FADE = 1.6f;
    /** Kept from one showing to the next, so that coming back from the settings does not start it again. */
    private static float at;
    private static int which;
    /** The country is put together behind this, the first time; how dark it is, and how long that has taken. */
    private static float veil = 1, waited;
    private float dark;
    private static final Stage STAGE = new Stage();
    private static List<Places.Place> sights;
    static boolean minecrafts;
    /** How the last game played stands: the country behind the title is that one. */
    private static com.hoard.rpg.story.Tale sky;

    public Title() {
        super(Choices.strange() ? both() : new TitleBoard(Books.all(), new Acts()));
        sky = null;
    }

    /** Back from a page that belongs to it. */
    private static void again(boolean books) {
        Title t = new Title();
        if (t.board instanceof TitleBoard) ((TitleBoard) t.board).awake(books);
        Minecraft.getMinecraft().displayGuiScreen(t);
    }

    /** Before anything else, the first time. */
    private static Board both() {
        return new LookBoard("Rich", "Soft light, mist, water like glass.", "Classic", "Whole cubes, hard pixels, clear air.", new LookBoard.Pick() {
            @Override
            public void pick(int side) {
                Choices.first(side);
                Minecraft.getMinecraft().displayGuiScreen(new Title());
            }
        });
    }

    /** For a page that belongs to the title, like the settings. */
    Title(Board b) {
        super(b);
    }

    private static final class Acts implements TitleBoard.Acts {
        private final int last = Books.last();

        @Override
        public void play(final int book) {
            Glass.later(new Runnable() {
                @Override
                public void run() {
                    Client.begin(Books.FOLDERS[book]);
                }
            });
        }

        @Override
        public void burn(int book) {
            Books.burn(book);
            again(true);
        }

        @Override
        public void settings() {
            final Minecraft mc = Minecraft.getMinecraft();
            mc.displayGuiScreen(new Title(Choices.board(new Runnable() {
                @Override
                public void run() {
                    again(false);
                }
            })));
        }

        @Override
        public void join() {
            Minecraft.getMinecraft().displayGuiScreen(new Title(Doors.join()));
        }

        @Override
        public void minecraft() {
            minecrafts = true;
            Minecraft.getMinecraft().displayGuiScreen(new GuiMainMenu());
        }

        @Override
        public void quit() {
            Pane.done();
            Minecraft.getMinecraft().shutdown();
        }

        @Override
        public int last() {
            return last;
        }
    }

    private static List<Places.Place> sights() {
        if (sights != null) return sights;
        List<Places.Place> l = new ArrayList<Places.Place>(Hoard.places().like("sight "));
        Places.Place first = Hoard.places().one("start");
        // The view from the hill road is the first there is, in the title as in the game.
        if (first != null) l.add(0, new Places.Place("sight start", first.x, first.y, first.z, first.yaw, 0));
        return sights = l;
    }

    @Override
    protected Stage stage() {
        return STAGE;
    }

    @Override
    protected void behind(float step) {
        List<Places.Place> l = sights();
        if (l.isEmpty()) return;
        // While the two are being compared the picture keeps nearly still.
        at = board instanceof LookBoard ? EACH * .5f : there() ? at + step : 0;
        if (at > EACH) {
            at = 0;
            which = (which + 1) % l.size();
        }
        Places.Place p = l.get(which % l.size());
        float t = at / EACH;
        dark = Math.max(0, Math.max(1 - at / FADE, 1 - (EACH - at) / FADE));
        if (l.size() == 1) dark = 0;
        if (there()) veil = Math.max(0, veil - step / FADE);
        else waited += step;
        dark = Math.max(dark, veil);
        if (freeAt != p) {
            freeAt = p;
            freeLeft = free(p, -1);
            freeRight = free(p, 1);
        }
        double side = Math.toRadians(p.yaw), along = freeLeft + (freeRight - freeLeft) * t;
        Stage s = STAGE;
        s.clear();
        s.width = mc.displayWidth;
        s.height = mc.displayHeight;
        s.time += step;
        s.x = p.x + Math.cos(side) * along;
        s.z = p.z + Math.sin(side) * along;
        s.y = Math.max(p.y + 1.9, floor(s.x, s.z, p.y) + 1.7) + .5 * t;
        // What there is to see stands to the right, clear of the words; side by side with itself it stands in the middle.
        s.yaw = p.yaw + (t - .5f) * 5 - (board instanceof LookBoard || board.halves() ? 0 : 11);
        s.pitch = -1.5f + (float) Math.sin(s.time * .13) * .4f;
        s.roll = 0;
        s.fov = 62;
        s.dark = 0;
        if (sky == null) sky = Books.tale();
        com.hoard.game.client.tale.Sky.set(s, sky);
        com.hoard.game.client.Banners.title(s, sky);
        if (board instanceof TitleBoard) Choices.judge(step);
        else Choices.settle(3);
        Glass.dress(s);
        // Nothing can be measured here, so the two are compared as this card is likely to draw them.
        if (board instanceof LookBoard && Spare.calm() && Spare.on() && Choices.work < Renderer.usual()) {
            float far = Math.max(s.quality.far, Renderer.usual() > 0 ? 960 : 0);
            s.quality.all(Renderer.usual()).far = far;
        }
        Eyes.look(s);
    }

    /** Whether there is a country to be seen. Nobody is kept waiting for it for ever. */
    private static boolean there() {
        return veil < 1 || Eyes.shut || Eyes.built() || waited > 12;
    }

    @Override
    protected void veiled() {
        if (there()) Spare.keep(board.halves());
        if (dark <= 0) return;
        Window w = Window.GLASS.begin();
        w.fill(0, 0, w.wide, w.high, com.hoard.engine.glass.Inks.alpha(com.hoard.engine.glass.Inks.NIGHT, dark));
        w.end();
    }

    private Places.Place freeAt;
    private double freeLeft, freeRight;

    /** How far one can slide that way from there, with nothing in one's face. */
    private static double free(Places.Place p, int way) {
        LandFile f = Hoard.land();
        double a = Math.toRadians(p.yaw), cos = Math.cos(a), sin = Math.sin(a), far = 0;
        for (double d = 0; d <= 4; d += .25) {
            for (double side = -.6; side <= .61; side += .3) for (double ahead = -.3; ahead < 2.4; ahead += .45) {
                double x = p.x + cos * (d * way + side) - sin * ahead, z = p.z + sin * (d * way + side) + cos * ahead, y = p.y + 1.9;
                for (int up = 0; up < 2; up++) {
                    Vox v = Vox.of(f.cell((int) Math.floor(x), (int) Math.floor(y + up * .9), (int) Math.floor(z)));
                    if (v != Vox.AIR) return Math.max(0, far - .5) * way;
                }
            }
            far = d;
        }
        return 3 * way;
    }

    private static double floor(double x, double z, double near) {
        LandFile f = Hoard.land();
        int y = (int) near + 6;
        while (y > near - 12 && !Vox.of(f.cell((int) x, y, (int) z)).solid) y--;
        return y + 1;
    }

    @Override
    public void close() {
        if (board instanceof TitleBoard || board instanceof LookBoard) return;
        again(false);
    }
}
