package com.riftfall.client;

import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.City;
import com.riftfall.core.RewardType;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.entity.MobKind;
import com.riftfall.world.Palette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The network map: this room and what is behind its doors, the line from here to the boss, and the line down with its nine stops. */
final class GuiMap extends RunPage {
    private static final float X = 4, Y = 26, SW = 284, SH = 206, LINE = 303, SIDE = 318, SIDE_W = 98, ROW = 22;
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
        way(m);
        RoomMap map = RoomMap.whole(m, st, X + 14, Y + 9, SW - 28, SH - 72, 58, scale());
        List<RoomView> open = new ArrayList<RoomView>();
        for (RoomView r : m.rooms) if (r.seen == 1) open.add(r);
        RoomView over = mx >= X && mx < X + SW ? map.at(mx, my) : null, listed = ways.over(mx, my) ? row(open, my) : null;
        RoomView lit = over != null ? over : listed;
        map.draw(lit, true);

        depth(st.floor, mx, my);
        RoomView here = m.room(st.room);
        card(lit != null ? lit : here, lit == null || lit == here, Y);
        ways(open, lit);
    }

    private void card(RoomView r, boolean here, float y) {
        Draw.slab(SIDE - 4, y, SIDE_W + 4, 80, .8f);
        if (r == null) return;
        Draw.roomMark(r.type, SIDE + 1, y + 7, 18, Draw.mix(r.type.color, Draw.TALLOW, .3f));
        Draw.fitted(r.type.label, SIDE + 24, y + 6, SIDE_W - 26, 1.1f, Draw.TALLOW);
        Draw.text(here ? "You are here" : r.cleared ? "Finished with" : r.seen < 2 ? "Through a door" : "Not finished", SIDE + 24, y + 18, .8f, here ? Draw.BRASS : Draw.ASH, 1);
        Draw.paragraph(about(r, here), SIDE + 2, y + 31, SIDE_W - 6, .85f, Draw.ASH);
        if (r.reward == RewardType.NONE || r.cleared) return;
        RoomMap.reward(r, SIDE + 2, y + 62, 13);
        List<String> l = Draw.wrap(reward(r), SIDE_W - 21, .85f);
        for (int i = 0; i < l.size() && i < 2; i++) Draw.text(l.get(i), SIDE + 19, y + (l.size() > 1 ? 61 : 65) + i * 9, .85f, Draw.TALLOW, 1);
    }

    private static String about(RoomView r, boolean here) {
        switch (r.type) {
            case START: return "Where the lift let you out. It has gone back up without you.";
            case COMBAT: return r.cleared ? "Quiet now." : here ? "The doors open when they are down." : "Residents. They have been told about you.";
            case ELITE: return r.cleared ? "Quieter now." : here ? "The doors open when it is down." : "Something worse is in there. It pays better.";
            case TREASURE: return "Somebody never came back for this. Take one thing.";
            case SHOP: return "Buys, sells and counts. Does not haggle.";
            case REST: return "Clean water. It will do one thing for you.";
            case EVENT: return "It has something to offer, and says what it costs first.";
            case FORGE: return "Your weapon and some credit go in. Your weapon comes out.";
            case SECRET: return "Kept for staff. Take one thing before somebody minds.";
            default: return "It has the way down. You need the way down.";
        }
    }

    private static String reward(RoomView r) {
        String s = DoorSigns.whole(r);
        // The heading has already said what sort of room it is.
        s = s.startsWith(r.type.label + " for ") ? s.substring(r.type.label.length() + 5) : s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---- from here to the boss

    /** Every step of the floor in a row: what was chosen, where you are, what can be chosen next, and how many choices there are after that. */
    private void way(ClientState.MapView m) {
        int n = m.steps, at = m.been.size() - 1;
        if (n < 2) return;
        float left = X + 22, gap = (SW - 44f) / (n - 1), y = Y + SH - 45;
        Draw.rect(left, y - 1.5, gap * (n - 1), 3, 0xFF000000 | Draw.STONE);
        Draw.rect(left, y - 1.5, gap * at, 3, 0xFFEA8A1F);
        if (at > 0) Draw.rect(left + (gap * at - 5) * Draw.beat(), y - 1.5, 5, 3, 0xFFFFE08A);
        for (int i = 0; i < n; i++) {
            float x = left + i * gap;
            if (i == n - 1) {
                int c = at == i ? Draw.BRASS : Draw.DANGER;
                Draw.rect(x - 12, y - 1, 24, 2, 0xFF000000 | c);
                Draw.rect(x - 1, y - 12, 2, 24, 0xFF000000 | c);
                Draw.roundel(x, y, 9, 0xFF000000 | c, 0xFF000000 | Draw.SOOT);
                Draw.roomMark(RoomType.BOSS, x - 6, y - 6, 12, at == i ? 0xFFF4D8 : 0xFF8A72);
            } else if (i <= at) {
                ClientState.Taken t = m.been.get(i);
                Draw.roundel(x, y, i == at ? 9.5 : 8, 0xFF000000 | (i == at ? 0xFFE08A : 0xEA8A1F), 0xFF000000 | Draw.SOOT);
                Draw.roomMark(t.type, x - 6, y - 6, 12, i == at ? 0xFFF4D8 : Draw.mix(t.type.color, Draw.TALLOW, .4f));
            } else Draw.roundel(x, y, 5, 0xFF7D8C84, 0xFF000000 | Draw.SOOT);
        }
        int more = n - 1 - at;
        String s = more <= 0 ? "This is the bottom of it." : more == 1 ? "The boss is next." : more - 1 + (more == 2 ? " more room" : " more rooms") + ", then the boss";
        Draw.centered(s, X + SW / 2, Y + SH - 62, .85f, Draw.ASH, 1);
    }

    // ---- the doors on from here

    private RoomView row(List<RoomView> open, float my) {
        int i = (int) Math.floor((my - ways.y + ways.scroll) / ROW);
        return i >= 0 && i < open.size() ? open.get(i) : null;
    }

    private void ways(List<RoomView> open, RoomView lit) {
        heading("Next doors", open.size(), SIDE, 111, SIDE_W);
        if (open.isEmpty()) {
            Draw.paragraph("There is no other way but down.", SIDE, 124, SIDE_W, .85f, Draw.ASH);
            return;
        }
        float y = ways.open();
        for (RoomView r : open) {
            boolean on = r == lit, danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
            if (on) Draw.rect(SIDE - 3, y, SIDE_W + 3, ROW - 1, Draw.argb(Draw.STONE, .9f));
            if (on) Draw.rect(SIDE - 3, y, 2, ROW - 1, 0xFF000000 | Draw.BRASS);
            Draw.roomMark(r.type, SIDE, y + 5, 12, danger ? Draw.DANGER : on ? Draw.TALLOW : Draw.ASH);
            List<String> l = Draw.wrap(DoorSigns.whole(r), SIDE_W - (r.reward != RewardType.NONE ? 34 : 18), .85f);
            for (int i = 0; i < l.size() && i < 2; i++) Draw.text(l.get(i), SIDE + 16, y + (l.size() > 1 ? 2.5f : 7) + i * 9, .85f, on ? Draw.BRASS : Draw.TALLOW, 1);
            if (r.reward != RewardType.NONE) RoomMap.reward(r, SIDE + SIDE_W - 16, y + 4, 13);
            y += ROW;
        }
        ways.close(y);
    }

    // ---- how far down

    /** The line down, with a stop for every floor, and thorns on every third, where the great ones are. Sap has come as far as you have. */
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
            boolean boss = Scaling.great(f), done = f < floor, over = Math.abs(mx - LINE) <= 9 && Math.abs(my - y) <= gap / 2;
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
            if (over) tip(Arrays.asList("Floor " + (f + 1), City.floor(f), f == floor ? "You are here." : done ? "Behind you, and above." : "At the bottom: " + MobKind.bossOf(f).label.split(", ")[0] + "."), Draw.BRASS);
        }
    }

    @Override
    void wheel(int dir, float mx, float my) {
        ways.wheel(dir);
    }
}
