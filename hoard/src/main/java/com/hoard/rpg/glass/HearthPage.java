package com.hoard.rpg.glass;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Sheets;
import com.hoard.engine.land.Places;

import java.util.ArrayList;
import java.util.List;

/** Sitting by a fire. We are mended already; what else would one like to do here? */
public final class HearthPage extends Board {
    /** What each of them is called on the map, from one. */
    public static final String[] NAMES = {"", "The wood road", "Underwick square", "The castle hall", "The deep wood", "Old Sorrow", "The Sallows", "The barrows", "The Giants' Stair", "Kilnhall doors", "The last beach"};

    public interface Acts {
        void pack(int page);

        void burn();

        /** Whether it is evening, in a country that has mornings again. */
        boolean evening();

        /** Until it is the other one. */
        void sit();
    }

    private final Bag bag;
    private ChartView chart;
    private final Acts acts;
    private final int here;
    private boolean going, crossed;
    /** Asked of whom we want to dream; and the one we shall. */
    private boolean whom;
    /** Asked whether we mean to take all our skills back. */
    private boolean sure;
    private String dream = "";
    private boolean sits;
    private static final String[][] DREAMS = {{"hawthorn", "Hawthorn"}, {"dirge", "Dirge"}, {"kiln", "Kiln"}};
    private float went = -1, since;
    private int to;
    private int cx0, cy0, cw, ch;

    public HearthPage(Bag bag, Chart chart, Places places, int here, Acts acts) {
        this.bag = bag;
        this.chart = chart == null ? null : new ChartView(chart, places);
        this.here = here;
        this.acts = acts;
    }

    /** The map has been drawn while we were reading. */
    public void dry(Chart drawn, Places places) {
        if (chart == null) chart = new ChartView(drawn, places);
    }

    private int lit() {
        int n = 0;
        for (int i = 1; i < NAMES.length; i++) if (i != here && bag.tale.flag("hearth." + i)) n++;
        return n;
    }

    /** Not when it went into the dark, on the way to another hearth. */
    @Override
    protected boolean bows() {
        return went < 1;
    }

    @Override
    protected void draw() {
        since += step;
        float in = crossed ? rise(since) * in() : in();
        // The one we came from is still there while the other comes.
        if (crossed && fall(since) > 0) ghost(() -> {
            if (going) menu(fall(since));
            else map(fall(since));
        });
        if (going) map(in);
        else menu(in);
        if (went >= 0) {
            went += step * 2.6f;
            c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, went));
            if (went > 1.1f && sits) {
                went = 2;
                sits = false;
                acts.sit();
                host.close();
            } else if (went > 1.1f && !dream.isEmpty()) {
                went = 2;
                bag.asks.dream(dream, here);
                dream = "";
                host.close();
            } else if (went > 1.1f && to > 0) {
                went = 2;
                bag.asks.go(to);
                to = 0;
                host.close();
            }
        }
    }

    private void menu(float in) {
        final List<String> l = new ArrayList<String>();
        boolean beaten = false;
        for (String[] d : DREAMS) beaten |= com.hoard.rpg.Beaten.DREAMS && bag.tale.flag("freed." + d[0]);
        if (whom) {
            for (String[] d : DREAMS) if (bag.tale.flag("freed." + d[0])) l.add("Dream of " + d[1]);
            l.add("Stay awake");
            list(l, in, "An old fight");
            return;
        }
        if (sure) {
            l.add("Leave them be");
            l.add("Yes, all of them");
            list(l, in, "All your skills?");
            return;
        }
        l.add("Go on");
        if (lit() > 0 && chart != null) l.add("To another hearth");
        if (bag.points > 0) l.add("Learn something");
        if (!bag.skills.isEmpty()) l.add("Take back your skills");
        l.add("See to your things");
        if (bag.tale.flag("dawn")) l.add(acts.evening() ? "Sit until morning" : "Sit until evening");
        if (beaten) l.add("Dream of an old fight");
        if (bag.tale.step("tuesday") == 2 && bag.tale.items("ledger") > 0) l.add("Drop the ledger in");
        list(l, in, NAMES[here]);
    }

    private void list(List<String> l, float in, String title) {
        int pw = 176, ph = 52 + l.size() * 20, x = (w - pw) / 2, y = Math.max(8, h * 11 / 20 - ph / 2);
        c.push(0, 8 * (1 - in), in);
        c.pic(Sheets.vellum(pw, ph, 60 + l.size()), x, y);
        Letters.QUILL.middle(c, title, w / 2, y + 11, Inks.WAX);
        Sheets.rule(c, x + 14, y + 29, pw - 29, Inks.INK_FAINT);
        for (int i = 0; i < l.size(); i++) {
            final String s = l.get(i);
            int ly = y + 38 + i * 20, lw = Letters.QUILL.width(s);
            boolean hot = spot(s, x + 10, ly - 3, pw - 20, 19, () -> act(s));
            float m = warm(s);
            if (m > .05f) c.pic(Sheets.flame(time, i), (w - lw) / 2 - 13, ly, Inks.alpha(-1, m));
            Letters.QUILL.draw(c, s, (w - lw) / 2, ly, hot ? Inks.INK : Inks.INK_SOFT);
        }
        c.pop();
        if (on == null && since > .1f) look(l.get(0));
    }

    private void act(String s) {
        host.noise("ui.click", .6f, 1);
        if (went >= 0) return;
        if (s.equals("Go on")) host.close();
        else if (s.equals("Dream of an old fight") || s.equals("Stay awake")) {
            whom = !whom;
            on = null;
        } else if (s.startsWith("Dream of ")) {
            for (String[] d : DREAMS) if (s.endsWith(d[1])) dream = d[0];
            went = 0;
            host.noise("hearth", 1, .8f);
        } else if (s.startsWith("Sit until")) {
            sits = true;
            went = 0;
            host.noise("hearth", 1, .8f);
        } else if (s.equals("Take back your skills") || s.equals("Leave them be")) {
            sure = !sure;
            on = null;
        } else if (s.equals("Yes, all of them")) {
            // For nothing, and as often as we like.
            bag.asks.ask("unlearn", "", 0);
            bag.points += bag.skills.size();
            bag.skills.clear();
            acts.pack(PackBoard.SKILLS);
        }
        else if (s.equals("To another hearth")) {
            going = crossed = true;
            since = 0;
            host.noise("ui.page", .7f, 1);
            on = null;
        } else if (s.equals("Learn something")) acts.pack(PackBoard.SKILLS);
        else if (s.equals("See to your things")) acts.pack(PackBoard.ARMS);
        else {
            host.noise("spell.lance", .5f, .7f);
            acts.burn();
            since = .2f;
        }
    }

    private void map(float in) {
        int sw = w - 12, sh = h - 12, x = 6, y = 6;
        c.fill(0, 0, w, h, Inks.alpha(0xFF120C14, .45f * in));
        c.push(0, 12 * (1 - in), in);
        c.pic(Sheets.vellum(sw, sh, 41), x, y);
        cx0 = x + 10;
        cy0 = y + 28;
        cw = sw - 20;
        ch = sh - 38;
        String name = "Where to?";
        chart.draw(c, bag, cx0, cy0, cw, ch, time);
        c.clip(cx0, cy0, cw, ch);
        String[] tag = new String[2];
        float[] tx = new float[2], ty = new float[2];
        for (int i = 1; i < NAMES.length; i++) {
            Places.Place p = chart.places.one("hearth " + i);
            if (p == null || !bag.tale.flag("hearth." + i)) continue;
            final int k = i;
            float gx = chart.glassX(cx0, cw, p.x), gy = chart.glassY(cy0, ch, p.z);
            // One that lies off the leaf waits at its edge.
            gx = Math.max(cx0 + 8, Math.min(cx0 + cw - 8, gx));
            gy = Math.max(cy0 + 12, Math.min(cy0 + ch - 8, gy));
            String id = "h" + i;
            boolean hot = i != here && spot(id, gx - 11, gy - 13, 22, 22, () -> {
                if (went >= 0) return;
                to = k;
                went = 0;
                host.noise("hearth", 1, 1);
            });
            if (hot) {
                name = NAMES[i];
                c.fill(gx - 8, gy + 5, 17, 1, Inks.WAX);
                c.fill(gx - 6, gy + 7, 13, 1, Inks.WAX);
            }
            ChartView.hearth(c, gx, gy, time, i, hot);
            if (hot || i == here) {
                tag[hot ? 1 : 0] = i == here ? "Here" : NAMES[i];
                tx[hot ? 1 : 0] = gx;
                ty[hot ? 1 : 0] = gy;
            }
        }
        // On slips of paper of their own, over whatever else is written there.
        for (int i = 0; i < 2; i++) {
            if (tag[i] == null) continue;
            ChartView.slip(c, tag[i], tx[i], ty[i], cx0, cy0, cw, ch, i == 1 ? Inks.WAX : 0xFF2A1C1E);
        }
        if (since < 4) {
            String how = "Pull it about. The wheel goes nearer.";
            Letters.PLAIN.draw(c, how, cx0 + cw - 6 - Letters.PLAIN.width(how), cy0 + ch - 14, Inks.INK_SOFT, -1, 0xD0E8D4A4);
        }
        c.unclip();
        Letters.QUILL.middle(c, name, w / 2, y + 9, Inks.WAX);
        String back = "[Esc] Back";
        boolean out = spot("back", x + 8, y + 6, Letters.PLAIN.width(back) + 8, 18, this::back);
        Letters.PLAIN.draw(c, back, x + 12, y + 11, out ? Inks.WAX : Inks.INK_FAINT);
        c.pop();
    }

    @Override
    public boolean click(float x, float y, int button) {
        if (super.click(x, y, button)) return true;
        if (going) chart.take(x, y);
        return true;
    }

    @Override
    public void drag(float x, float y) {
        if (chart != null) chart.move(x, y);
    }

    @Override
    public void drop() {
        if (chart != null) chart.dragging = false;
    }

    @Override
    public void wheel(int up) {
        if (going) chart.wheel(up, c, mx, my, cx0, cy0, cw, ch);
    }

    @Override
    public boolean back() {
        if ((whom || sure) && went < 0) {
            whom = sure = false;
            on = null;
            return true;
        }
        if (!going || went >= 0) return went >= 0;
        going = false;
        since = 0;
        on = null;
        return true;
    }

    @Override
    public boolean stops() {
        return false;
    }
}
