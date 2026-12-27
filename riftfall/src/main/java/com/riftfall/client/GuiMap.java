package com.riftfall.client;

import com.riftfall.client.ClientState.RoomView;
import com.riftfall.core.Patron;
import com.riftfall.core.RewardType;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.world.Palette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The floor on a sheet of its own, what is behind the doors nobody has opened yet, and how far down this is. */
final class GuiMap extends RunPage {
    private static final float X = 4, Y = 26, SW = 284, SH = 206, ROPE = 303, SIDE = 318, SIDE_W = 98;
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
        Draw.sheet(X, Y, SW, SH);
        if (m == null || st == null) return;

        String title = Palette.values()[Scaling.act(st.floor)].title;
        Draw.titleFit(title, X + SW / 2, Y + SH - 23, SW - 60, .9f, Draw.TALLOW, .2f);
        RoomMap map = RoomMap.whole(m, st, X + 12, Y + 9, SW - 24, SH - 34, 74, px());
        List<RoomView> open = new ArrayList<RoomView>();
        for (RoomView r : m.rooms) if (r.seen == 1) open.add(r);
        RoomView over = mx >= X && mx < X + SW ? map.at(mx, my) : null, listed = ways.over(mx, my) ? row(open, my) : null;
        RoomView lit = over != null ? over : listed;
        map.draw(lit, true);
        Draw.sheetRim(X, Y, SW, SH, 9);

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
            case START: return "Where you came down. The rope only goes one way.";
            case COMBAT: return r.cleared ? "Quiet now." : here ? "The door is shut until they are down." : "Somebody is in there.";
            case ELITE: return r.cleared ? "Quieter now." : here ? "The door is shut until it is down." : "Something worse is in there. It pays better.";
            case TREASURE: return "A plate, left out. Take one thing.";
            case SHOP: return "Buys, sells and counts. Does not haggle.";
            case REST: return "Clean water. It will do one thing for you.";
            case EVENT: return "Nobody agrees on what this is.";
            case FORGE: return "Your weapon and some gold go in. Your weapon comes out.";
            case SECRET: return "Somebody went to the trouble of bricks.";
            case EXIT: return "The way down, and whoever is minding it.";
            default: return "It has the rope. You need the rope.";
        }
    }

    private static String pays(RoomView r) {
        if (r.reward == RewardType.BOON) for (Patron p : Patron.values()) if (p.color == r.color) return "Boon of " + p.godName;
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
            Draw.paragraph("You have been everywhere that has a door.", SIDE, 124, SIDE_W, .85f, Draw.ASH);
            return;
        }
        float y = ways.open();
        for (RoomView r : open) {
            boolean on = r == lit, danger = r.type == RoomType.BOSS || r.type == RoomType.ELITE;
            if (on) Draw.rect(SIDE - 3, y, SIDE_W + 3, 17, Draw.argb(Draw.BRONZE_DARK, .8f));
            Draw.roomMark(r.type, SIDE, y + 2.5, 12, danger ? Draw.DANGER : on ? Draw.TALLOW : Draw.ASH);
            Draw.fitted(r.type.label, SIDE + 17, y + 5, SIDE_W - 36, .95f, on ? Draw.BRASS : Draw.TALLOW);
            if (r.reward != RewardType.NONE) RoomMap.reward(r, SIDE + SIDE_W - 17, y + 2, 13);
            y += 18;
        }
        ways.close(y);
    }

    // ---- how far down

    /** One knot in the rope a floor, a skull's worth of trouble every third. */
    private void depth(int floor, float mx, float my) {
        int n = Scaling.STORY_FLOORS, first = floor / n * n;
        float gap = 22.5f, top = Y + 12;
        Draw.rope(ROPE, Y, SH);
        // Below here nobody has been.
        float at = top + (floor - first) * gap;
        Draw.rect(ROPE - 2, at + 8, 4, Y + SH - at - 8, Draw.argb(Draw.SOOT, .72f));
        for (int i = 0; i < n; i++) {
            int f = first + i;
            float y = top + i * gap;
            boolean boss = Scaling.isBossFloor(f), done = f < floor;
            if (f == floor) {
                Draw.bell(ROPE, y - 9, .36f, .12f * (float) Math.sin(age() * .12f), .2f * (float) Math.sin(age() * .12f - .6f), null, null, true);
            } else if (boss) {
                Draw.rect(ROPE - 7, y - 7, 14, 14, 0xFF000000 | Draw.SOOT);
                Draw.roomMark(RoomType.BOSS, ROPE - 6, y - 6, 12, done ? Draw.BRONZE : Draw.mix(Draw.DANGER, Draw.SOOT, .15f));
            } else {
                Draw.rect(ROPE - 3, y - 2.5, 6, 5, 0xFF000000 | Draw.SOOT);
                Draw.rect(ROPE - 2, y - 1.5, 4, 3, 0xFF000000 | (done ? Draw.BRASS : Draw.BRONZE));
            }
            if (Math.abs(mx - ROPE) > 9 || Math.abs(my - y) > gap / 2) continue;
            tip(Arrays.asList("Floor " + (f + 1), Palette.values()[Scaling.act(f)].title, f == floor ? "You are here." : done ? "Behind you, and above." : boss ? "Something has been waiting for you." : "Not yet."), Draw.BRASS);
        }
    }

    @Override
    void wheel(int dir, float mx, float my) {
        ways.wheel(dir);
    }
}
