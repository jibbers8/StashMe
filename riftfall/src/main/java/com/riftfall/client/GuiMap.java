package com.riftfall.client;

import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.City;
import com.riftfall.core.Patron;
import com.riftfall.core.RewardType;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.world.Palette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The network map: this floor, what is behind the doors nobody has opened yet, and the line down with its nine stops. */
final class GuiMap extends RunPage {
    private static final float X = 4, Y = 26, SW = 284, SH = 206, LINE = 303, SIDE = 318, SIDE_W = 98;
    private final Pane ways = new Pane(SIDE, 122, SIDE_W, 110);

    GuiMap(boolean turned) {
        super(true, turned);
    }

    /** The room is still there behind it. Nothing stops for a map. */
    @Override
    void backdrop(int mouseX, int mouseY) {
        Draw.begin();
        Draw.rect(0, 0, width, height, Draw.argb(Draw.SOOT, .74f));
        int soot = Draw.argb(Draw.SOOT, .85f), clear = Draw.argb(Draw.SOOT, 0);
        Draw.gradient(0, 0, width, oy + 34 * s, soot, soot, clear, clear);
    }

    @Override
    void paint(float mx, float my) {
        super.paint(mx, my);
        ClientState.State st = ClientState.state;
        ClientState.MapView m = ClientState.map;
        Draw.frame(X, Y, SW, SH, false);
        if (m == null || st == null) return;

        String title = City.floor(st.floor);
        Draw.titleFit(title, X + SW / 2, Y + SH - 25, SW - 60, 1, Draw.ASH, .4f);
        RoomMap map = RoomMap.whole(m, st, X + 14, Y + 11, SW - 28, SH - 38, 74, scale());
        List<RoomView> open = new ArrayList<RoomView>();
        for (RoomView r : m.rooms) if (r.seen == 1) open.add(r);
        RoomView over = mx >= X && mx < X + SW ? map.at(mx, my) : null, listed = ways.over(mx, my) ? row(open, my) : null;
        RoomView lit = over != null ? over : listed;
        map.draw(lit, true);

        depth(st.floor, mx, my);
        RoomView here = st.room >= 0 && st.room < m.rooms.size() ? m.rooms.get(st.room) : null;
        card(lit != null ? lit : here, lit == null || lit == here, Y);
        ways(open, lit);
    }

    private void card(RoomView r, boolean here, float y) {
        Draw.slab(SIDE - 4, y, SIDE_W + 4, 80, .8f);
        if (r == null) return;
        Draw.roomMark(r.type, SIDE + 1, y + 7, 18, Draw.mix(r.type.color, Draw.TALLOW, .3f));
        Draw.fitted(r.type.label, SIDE + 24, y + 6, SIDE_W - 26, 1.1f, Draw.TALLOW);
        Draw.text(here ? "You are here" : r.cleared ? "Finished with" : r.seen < 2 ? "Not opened" : "Not finished", SIDE + 24, y + 18, .8f, here ? Draw.BRASS : Draw.ASH, 1);
        Draw.paragraph(about(r, here), SIDE + 2, y + 31, SIDE_W - 6, .85f, Draw.ASH);
        if (r.reward == RewardType.NONE || r.cleared) return;
        RoomMap.reward(r, SIDE + 2, y + 62, 13);
        Draw.fitted(pays(r), SIDE + 19, y + 65, SIDE_W - 23, .9f, Draw.TALLOW);
    }

    private static String about(RoomView r, boolean here) {
        switch (r.type) {
            case START: return "Where the lift let you out. It has gone back up without you.";
            case COMBAT: return r.cleared ? "Quiet now." : here ? "The doors open when they are down." : "Residents. They have been told about you.";
            case ELITE: return r.cleared ? "Quieter now." : here ? "The doors open when it is down." : "Something worse is in there. It pays better.";
            case TREASURE: return "Somebody never came back for this. Take one thing.";
            case SHOP: return "Buys, sells and counts. Does not haggle.";
            case REST: return "Clean water. It will do one thing for you.";
            case EVENT: return "The city is not sure what this is either.";
            case FORGE: return "Your weapon and some credit go in. Your weapon comes out.";
            case SECRET: return "Not on the public map. You did not see this.";
            case EXIT: return "The way down, and whoever is minding it.";
            default: return "It has the way down. You need the way down.";
        }
    }

    private static String pays(RoomView r) {
        if (r.reward == RewardType.BOON) for (Patron p : Patron.values()) if (p.color == r.color) return "Graft: " + p.godName;
        return r.reward.label;
    }

    // ---- doors nobody has opened

    private RoomView row(List<RoomView> open, float my) {
        int i = (int) Math.floor((my - ways.y + ways.scroll) / 18);
        return i >= 0 && i < open.size() ? open.get(i) : null;
    }

    private void ways(List<RoomView> open, RoomView lit) {
        heading("Unopened", open.size(), SIDE, 111, SIDE_W);
        if (open.isEmpty()) {
            Draw.paragraph("You have been everywhere that has a door. The city thanks you for your interest.", SIDE, 124, SIDE_W, .85f, Draw.ASH);
            return;
        }
        float y = ways.open();
        for (RoomView r : open) {
            boolean on = r == lit, danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
            if (on) Draw.rect(SIDE - 3, y, SIDE_W + 3, 17, Draw.argb(Draw.STONE, .9f));
            if (on) Draw.rect(SIDE - 3, y, 2, 17, 0xFF000000 | Draw.BRASS);
            Draw.roomMark(r.type, SIDE, y + 2.5, 12, danger ? Draw.DANGER : on ? Draw.TALLOW : Draw.ASH);
            Draw.fitted(r.type.label, SIDE + 17, y + 5, SIDE_W - 36, .95f, on ? Draw.BRASS : Draw.TALLOW);
            if (r.reward != RewardType.NONE) RoomMap.reward(r, SIDE + SIDE_W - 17, y + 2, 13);
            y += 18;
        }
        ways.close(y);
    }

    // ---- how far down

    /** The line down, with a stop for every floor and something with thorns at every third. Sap has come as far as you have. */
    private void depth(int floor, float mx, float my) {
        int n = Scaling.STORY_FLOORS, first = floor / n * n;
        float gap = 22.5f, top = Y + 12, at = top + (floor - first) * gap;
        Draw.rect(LINE - 2.5, Y, 5, SH, 0xFF000000 | Draw.SOOT);
        Draw.rect(LINE - 1.5, Y, 3, SH, 0xFF000000 | Draw.STONE);
        Draw.rect(LINE - 1.5, Y, 3, at - Y, 0xFFEA8A1F);
        Draw.rect(LINE - 1.5, Y + (at - Y - 5) * Draw.beat(), 3, 5, 0xFFFFE08A);
        for (int i = 0; i < n; i++) {
            int f = first + i;
            float y = top + i * gap;
            boolean boss = Scaling.isBossFloor(f), done = f < floor, over = Math.abs(mx - LINE) <= 9 && Math.abs(my - y) <= gap / 2;
            if (f == floor) {
                float px = scale();
                Draw.disc(LINE, y, 10, 0xFF000000 | Draw.SOOT);
                Draw.eye(LINE, y, 16 * Math.max(1, Math.round(px)) / px, Draw.blinks(3) ? .2f : 1, mx - LINE, my - y, false, 1);
            } else if (boss) {
                int c = done ? 0xEA8A1F : Draw.DANGER;
                // Thorns, so that it can be told from a distance.
                Draw.rect(LINE - 10, y - 1, 20, 2, 0xFF000000 | c);
                Draw.rect(LINE - 1, y - 10, 2, 20, 0xFF000000 | c);
                Draw.roundel(LINE, y, 8, 0xFF000000 | c, 0xFF000000 | Draw.SOOT);
                Draw.roomMark(RoomType.BOSS, LINE - 6, y - 6, 12, over ? 0xFFF4D8 : done ? Draw.BRASS : 0xFF8A72);
            } else Draw.roundel(LINE, y, over ? 5.5 : 4.5, 0xFF000000 | (done ? Draw.BRASS : 0x7D8C84), 0xFF000000 | (done ? 0xEA8A1F : Draw.SOOT));
            if (over) tip(Arrays.asList("Floor " + (f + 1), City.floor(f), f == floor ? "You are here." : done ? "Behind you, and above." : boss ? "Something is waiting there for you." : "Not yet."), Draw.BRASS);
        }
    }

    @Override
    void wheel(int dir, float mx, float my) {
        ways.wheel(dir);
    }
}
