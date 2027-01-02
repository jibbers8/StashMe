package com.hoard.rpg.glass;

import com.hoard.engine.glass.Board;
import com.hoard.engine.glass.Icons;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Keys;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Sheets;
import com.hoard.engine.glass.Sketches;
import com.hoard.engine.land.Places;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Holds;
import com.hoard.rpg.House;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;
import com.hoard.rpg.story.Quests;

import java.util.ArrayList;
import java.util.List;

/** What we have on us: six leaves in one cover. Everything in it is one click from where it belongs. */
public final class PackBoard extends Board {
    public static final int ARMS = 0, CHARMS = 1, SPELLS = 2, SKILLS = 3, JOURNAL = 4, MAP = 5;
    private static final String[] NAMES = {"Arms", "Charms", "Spells", "Skills", "Journal", "Map"};
    private static final int CELL = 21;
    private static int last;
    /** The leaf with something new on it that nobody has looked at yet, or -1. */
    private static int due = -1;

    private final Bag bag;
    private ChartView chart;
    private int page;
    private float turned = 9;
    /** Which of the two hands, three charms or three keys is being filled. */
    private int slot;
    private String asked = "", read = "";
    private float learned = 9;
    private Skill justLearned;
    /** The leaf itself, inside its margins. */
    private int x, y, pw, ph;
    private boolean overMap;
    /** Where closing it leads, if not back into the game: to the fire we took it out at. */
    public Runnable after;

    /** Something has come that is on this leaf: the pack opens there next. Of several at once the first one counts. -1 forgets it. */
    public static void next(int page) {
        if (due < 0 || page < 0) due = page;
    }

    public PackBoard(Bag bag, Chart chart, Places places, int page) {
        this.bag = bag;
        this.chart = chart == null ? null : new ChartView(chart, places);
        this.page = page >= 0 ? page : due >= 0 ? due : last;
        if (this.page == due) due = -1;
        slot = this.page == ARMS ? bag.held : 0;
    }

    /** The map has been drawn while we were reading. */
    public void dry(Chart drawn, Places places) {
        if (chart == null) chart = new ChartView(drawn, places);
    }

    private void turn(int k) {
        k = (k + NAMES.length) % NAMES.length;
        if (k == page) return;
        page = last = k;
        if (k == due) due = -1;
        slot = k == ARMS ? bag.held : 0;
        turned = 0;
        asked = "";
        on = null;
        host.noise("ui.page", .7f, 1);
    }

    /** How many of the newest lines of the journal have been turned over, and in whose. */
    private int older;
    private String olderOf = "";
    private boolean wasMap;
    private float sized = 9;

    @Override
    protected void draw() {
        last = page;
        turned += step;
        learned += step;
        boolean map = page == MAP;
        int sw = map ? w - 12 : Math.min(w - 12, 372), sh = map ? h - 12 : Math.min(h - 12, 228), sx = (w - sw) / 2, sy = (h - sh) / 2;
        float in = in();
        c.fill(0, 0, w, h, Inks.alpha(0xFF120C14, .45f * in));
        c.push(0, 14 * (1 - in), in);
        // The map wants a larger leaf than the rest: one is laid over the other.
        if (time <= step) wasMap = map;
        if (map != wasMap) sized = 0;
        wasMap = map;
        sized += step;
        if (fall(sized) > 0) {
            int ow = map ? Math.min(w - 12, 372) : w - 12, oh = map ? Math.min(h - 12, 228) : h - 12;
            c.pic(Sheets.vellum(ow, oh, 40 + (map ? 0 : 1)), (w - ow) / 2, (h - oh) / 2, Inks.alpha(-1, fall(sized)));
        }
        c.pic(Sheets.vellum(sw, sh, 40 + (map ? 1 : 0)), sx, sy, Inks.alpha(-1, rise(sized)));
        tabs(sx, sy, sw);
        // For whoever has only the mouse in hand.
        int cx = Math.min(w - 14, sx + sw - 8), cy = Math.max(1, sy - 5);
        boolean out = spot("shut", cx, cy, 13, 13, this::shut);
        c.pic(Sheets.wax(13, 13, 5), cx, cy);
        for (int i = 0; i < 5; i++) {
            c.fill(cx + 4 + i, cy + 4 + i, 1, 1, out ? 0xFFFFF0D8 : 0xFFE8B8A0);
            c.fill(cx + 8 - i, cy + 4 + i, 1, 1, out ? 0xFFFFF0D8 : 0xFFE8B8A0);
        }
        x = sx + 14;
        y = sy + 36;
        pw = sw - 28;
        ph = sh - 48;
        float t = 1 - (float) Math.pow(1 - Math.min(1, turned * 7), 3);
        c.push(8 * (1 - t), 0, t);
        switch (page) {
            case ARMS: arms(); break;
            case CHARMS: charms(); break;
            case SPELLS: spells(); break;
            case SKILLS: skills(); break;
            case JOURNAL: journal(); break;
            default: map(); break;
        }
        c.pop();
        c.pop();
    }

    private void tabs(int sx, int sy, int sw) {
        int all = 0;
        for (String s : NAMES) all += Letters.QUILL.width(s);
        // In the large hand if there is room for it.
        boolean large = all + 6 * 12 + 44 < sw;
        Letters f = large ? Letters.QUILL : Letters.PLAIN;
        if (!large) {
            all = 0;
            for (String s : NAMES) all += f.width(s);
        }
        float gap = Math.min(18, (sw - 60 - all) / 5f), tx = sx + sw / 2f - (all + gap * 5) / 2;
        Keys.draw(c, "Q", tx - 19, sy + 11, .8f, false);
        for (int i = 0; i < NAMES.length; i++) {
            final int k = i;
            int l = f.width(NAMES[i]);
            boolean hot = spot("tab" + i, tx - gap / 2, sy + 6, l + gap, 22, () -> turn(k));
            f.draw(c, NAMES[i], tx, sy + (large ? 11 : 14), i == page ? Inks.WAX : hot ? Inks.INK : Inks.INK_FAINT);
            if (i == page) c.fill(tx, sy + 26, l, 2, Inks.WAX);
            if (i == SKILLS && bag.points > 0) c.pic(Marks.of("dot"), tx + l + 1, sy + 9 - (int) (time * 2) % 2);
            tx += l + gap;
        }
        Keys.draw(c, "E", tx - gap + 8, sy + 11, .8f, false);
        c.fill(sx + 10, sy + 28, sw - 20, 1, Inks.VELLUM_EDGE);
    }

    /** Where the left half stops. */
    private int half() {
        return Math.max(7 * CELL + 6, pw * 47 / 100);
    }

    private void rightLine() {
        int l = x + half() + 4;
        c.fill(l, y - 2, 1, ph + 2, 0x60836A54);
    }

    private String hovering(String start) {
        return on != null && on.startsWith(start) ? on.substring(start.length()) : null;
    }

    // ---- arms

    private void arms() {
        rightLine();
        int size = 28;
        for (int i = 0; i < 2; i++) {
            final int k = i;
            int px = x + i * (size + 8);
            spot("slot" + i, px, y, size, size, () -> {
                slot = k;
                host.noise("ui.click", .5f, 1);
            });
            Parts.place(c, bag.hand[i].isEmpty() ? null : "weapon." + bag.hand[i], px, y, size, "" + (i + 1), slot == i, warm("slot" + i));
        }
        int ax = x + half() - size - 6;
        spot("worn", ax, y, size, size, null);
        Parts.place(c, "armour." + bag.armour, ax, y, size, null, false, warm("worn"));
        int cols = (half() - 2) / CELL, i = 0, gy = y + size + 13;
        for (final String id : bag.weapons.keySet()) {
            int gx = x + i % cols * CELL, yy = gy + i / cols * CELL;
            i++;
            spot("w:" + id, gx, yy, CELL - 1, CELL - 1, () -> equip(slot, id), () -> equip(1 - slot, id));
            Parts.thing(c, "weapon." + id, gx, yy, CELL - 1, warm("w:" + id), id.equals(bag.hand[0]) || id.equals(bag.hand[1]), false);
        }
        int rows = Math.max(1, (i + cols - 1) / cols), ry = Math.max(gy + rows * CELL + 4, y + ph - CELL - 14);
        Letters.PLAIN.draw(c, "To wear", x, ry, Inks.INK_FAINT);
        i = 0;
        for (final String id : bag.armours) {
            int gx = x + i++ * CELL;
            spot("a:" + id, gx, ry + 12, CELL - 1, CELL - 1, () -> {
                bag.asks.ask("wear", id, 0);
                host.noise("ui.equip", .8f, .9f);
            });
            Parts.thing(c, "armour." + id, gx, ry + 12, CELL - 1, warm("a:" + id), id.equals(bag.armour), false);
        }
        String wid = hovering("w:"), aid = hovering("a:");
        if ("worn".equals(on)) aid = bag.armour;
        if (aid != null) {
            Armour a = Armour.of(aid);
            page(null, "armour." + a.id, a.name, a.keeps < .1f ? "Keeps out the draught" : a.keeps < .2f ? "Keeps out some of it" : "Keeps out a good deal", a.says, null, aid.equals(bag.armour) ? "" : "Click to put it on");
            return;
        }
        String s = hovering("slot");
        if (wid == null) wid = bag.hand[s == null ? slot : Integer.parseInt(s)];
        if (wid.isEmpty()) {
            Parts.words(c, "Nothing in that hand yet. Nothing wrong with that, except for the goblins.", rx(), y, rw(), Inks.INK_SOFT);
            return;
        }
        Weapon v = Weapons.of(wid), now = Weapons.of(bag.hand[slot]);
        boolean other = !wid.equals(bag.hand[slot]) && !bag.hand[slot].isEmpty();
        String foot = wid.equals(bag.hand[0]) || wid.equals(bag.hand[1]) ? wid.equals(bag.hand[bag.held]) ? "In your hand now" : "On your back" : "Click: hand " + (slot + 1) + ". Right click: hand " + (2 - slot) + ".";
        foot(foot);
        weapon(v, bag.level(wid), other ? Compare.words(now, bag.level(now.id), v, bag.level(wid)) : null, other ? "Next to " + now.name : null, y + ph - 2 - Letters.PLAIN.wrap(foot, rw()).size() * 11);
    }

    private void equip(int to, String id) {
        if (bag.hand[to].equals(id)) return;
        bag.asks.ask("equip", id, to);
        host.noise("ui.equip", 1, 1);
    }

    private int rx() {
        return x + half() + 14;
    }

    private int rw() {
        return pw - half() - 14;
    }

    private void foot(String s) {
        List<String> l = Letters.PLAIN.wrap(s, rw());
        for (int i = 0; i < l.size(); i++) Letters.PLAIN.draw(c, l.get(i), rx(), y + ph - 9 - (l.size() - 1 - i) * 11, Inks.INK_FAINT);
    }

    /** What there is no room for above `low` is left out, the least first: how it is next to the other, the three bars, and last of all what it says for itself. */
    private void weapon(Weapon v, int level, String compare, String to, int low) {
        int at = y - 1, rx = rx(), rw = rw();
        at += Parts.title(c, v.name, rx, at, rw - 20, Inks.INK);
        c.pic(Icons.of("weapon." + v.id), rx + rw - 17, y - 2);
        Letters.PLAIN.draw(c, v.family.name, rx, at, Inks.INK_FAINT);
        Parts.pips(c, level, rx + rw - 30, at + 2, Weapon.MOST);
        at += 14;
        Letters f = rw < 130 ? Letters.PLAIN : Letters.QUILL;
        for (String s : f.wrap(v.how, rw)) {
            f.draw(c, s, rx, at, Inks.WAX);
            at += f.line - (f == Letters.QUILL ? 2 : 0);
        }
        at += 2;
        if (at + 11 * Letters.PLAIN.wrap(v.says, rw).size() <= low) at += Parts.words(c, v.says, rx, at, rw, Inks.INK_SOFT) + 5;
        String[] w = {"Quick", "Long", "Heavy"};
        int[] n = {v.quick, v.reach, v.heavy};
        if (at + 30 <= low) for (int i = 0; i < 3; i++) {
            Letters.PLAIN.draw(c, w[i], rx, at, Inks.INK_SOFT);
            for (int k = 0; k < 5; k++) c.fill(rx + 36 + k * 10, at + 2, 8, 4, k < n[i] ? Inks.INK_SOFT : 0x40836A54);
            at += 10;
        }
        at += 4;
        if (compare != null && at + 11 + 11 * Letters.PLAIN.wrap(compare, rw).size() <= low) {
            Letters.PLAIN.draw(c, to, rx, at, Inks.INK_FAINT);
            at += 11;
            at += Parts.words(c, compare, rx, at, rw, Inks.WAX);
        } else if (at + 11 * Letters.PLAIN.wrap(Compare.heavy(v), rw).size() <= low) Parts.words(c, Compare.heavy(v), rx, at, rw, Inks.INK_FAINT);
    }

    private void page(String over, String icon, String name, String under, String says, String more, String foot) {
        int at = y - 1, rx = rx(), rw = rw();
        at += Parts.title(c, name, rx, at, rw - 20, Inks.INK);
        c.pic(Icons.of(icon), rx + rw - 17, y - 2);
        if (under != null) {
            Letters.PLAIN.draw(c, under, rx, at, Inks.INK_FAINT);
            at += 14;
        }
        at += Parts.words(c, says, rx, at, rw, Inks.INK_SOFT) + 6;
        if (more != null) Parts.words(c, more, rx, at, rw, Inks.WAX);
        if (foot != null) foot(foot);
    }

    // ---- charms and spells: three places, and all there are to put in them

    private void three(String[] now, String kind, String[] keys, String what) {
        rightLine();
        int size = 28, gap = 10, from = x + (half() - 3 * size - 2 * gap) / 2 - 2;
        if (kind.equals("charm")) {
            // On a string.
            for (int i = 0; i < half() - 14; i++) {
                float k = i / (half() - 15f) * 2 - 1;
                c.fill(x + 4 + i, y + 2 + Math.round((1 - k * k) * 8), 1, 1, 0xFF6E5138);
            }
        }
        for (int i = 0; i < 3; i++) {
            final int k = i;
            int px = from + i * (size + gap), py = y + (kind.equals("charm") ? 7 + (i == 1 ? 3 : 0) : 2);
            spot("slot" + i, px, py, size, size, () -> {
                slot = k;
                host.noise("ui.click", .5f, 1);
            }, () -> {
                bag.asks.ask(what, "", k);
                host.noise("ui.equip", .6f, .8f);
            });
            Parts.place(c, now[i].isEmpty() ? null : kind + "." + now[i], px, py, size, keys == null ? null : keys[i], slot == i, warm("slot" + i));
        }
    }

    private void put(String what, String[] now, String id) {
        // Used where it is already, it comes off again; otherwise it goes to the place chosen, or an empty one before that.
        for (int i = 0; i < 3; i++) if (now[i].equals(id)) {
            if (i == slot && what.equals("charm")) {
                bag.asks.ask(what, "", i);
                host.noise("ui.equip", .6f, .8f);
            } else {
                bag.asks.ask(what, id, slot);
                host.noise("ui.equip", 1, 1);
            }
            return;
        }
        int to = slot;
        if (!now[slot].isEmpty()) for (int i = 2; i >= 0; i--) if (now[i].isEmpty()) to = i;
        bag.asks.ask(what, id, to);
        host.noise("ui.equip", 1, 1);
        slot = to;
    }

    private static boolean in(String[] l, String id) {
        return id.equals(l[0]) || id.equals(l[1]) || id.equals(l[2]);
    }

    private void charms() {
        three(bag.worn, "charm", null, "charm");
        int cols = 6, gx0 = x + (half() - 6 - cols * CELL) / 2, gy = y + 50, i = 0;
        for (final Charm v : Charm.values()) {
            int gx = gx0 + i % cols * CELL, yy = gy + i / cols * CELL;
            i++;
            boolean ours = bag.charms.contains(v);
            if (ours) spot("c:" + v.id, gx, yy, CELL - 1, CELL - 1, () -> put("charm", bag.worn, v.id));
            Parts.thing(c, ours ? "charm." + v.id : null, gx, yy, CELL - 1, ours ? warm("c:" + v.id) : 0, in(bag.worn, v.id), false);
        }
        Letters.PLAIN.draw(c, bag.charms.size() + " on hand", x, y + ph - 9, Inks.INK_FAINT);
        String id = hovering("c:"), s = hovering("slot");
        if (id == null) id = bag.worn[s == null ? slot : Integer.parseInt(s)];
        Charm v = Charm.of(id);
        if (v == null) {
            Parts.words(c, bag.charms.isEmpty() ? "Charms go on a string round your neck, three at a time. You haven't any. People leave them in the oddest places." : "There is room here for another.", rx(), y, rw(), Inks.INK_SOFT);
            return;
        }
        page(null, "charm." + v.id, v.name, null, v.says, null, in(bag.worn, id) ? id.equals(bag.worn[slot]) ? "Click to take it off" : "Worn" : "Click to wear it");
    }

    private void spells() {
        String[] keys = {host.key("key.hoard.spell1"), host.key("key.hoard.spell2"), host.key("key.hoard.spell3")};
        three(bag.ready, "spell", keys, "ready");
        int cols = 4, each = 27, gx0 = x + (half() - 6 - cols * each) / 2, gy = y + 48, i = 0;
        for (final Spell v : Spell.values()) {
            int gx = gx0 + i % cols * each, yy = gy + i / cols * each;
            i++;
            boolean ours = bag.spells.contains(v);
            if (ours) spot("s:" + v.id, gx, yy, each - 3, each - 3, () -> put("ready", bag.ready, v.id));
            Parts.thing(c, ours ? "spell." + v.id : null, gx, yy, each - 3, ours ? warm("s:" + v.id) : 0, in(bag.ready, v.id), false);
        }
        String id = hovering("s:"), s = hovering("slot");
        if (id == null) id = bag.ready[s == null ? slot : Integer.parseInt(s)];
        Spell v = Spell.of(id);
        // What two of them make of each other is the one thing worth writing down.
        if (gy + 2 * each + 44 < y + ph) {
            int at = gy + 2 * each + 8;
            String[] m = {"Chill it, then strike hard", "Burn it, then bring lightning", "Charge it, then chill it", "Burn it, then chill it"}, d = {"it shatters", "it goes off", "it stops dead", "steam, to hide in"};
            for (int k = 0; k < 4 && at + 11 < y + ph; k++) {
                c.pic(Marks.of("prime" + (k == 0 ? 2 : k == 2 ? 3 : 1)), x, at - 1);
                Letters.PLAIN.draw(c, m[k], x + 11, at, Inks.INK_FAINT);
                at += 11;
            }
        }
        if (v == null) {
            Parts.words(c, bag.spells.isEmpty() ? "No spells yet. The old stones know some. One has to stand among them and be patient." : "There is room here for another.", rx(), y, rw(), Inks.INK_SOFT);
            return;
        }
        String key = "";
        for (int k = 0; k < 3; k++) if (id.equals(bag.ready[k])) key = keys[k];
        page(null, "spell." + v.id, v.name, (v.cost <= 20 ? "Hardly any" : v.cost <= 30 ? "Some" : v.cost <= 45 ? "A good deal of" : "Nearly all your") + " Focus", v.says, null, key.isEmpty() ? "Click to have it on " + keys[slot] : "Ready on " + key);
    }

    // ---- skills

    private void skills() {
        int cw = pw / 3, size = 22, row = Math.min(31, (ph - 60) / 4), top = y + 17;
        String hid = hovering("k:");
        for (Skill.Branch b : Skill.Branch.values()) {
            int cx = x + b.ordinal() * cw + cw / 2 - 1;
            Letters.QUILL.middle(c, b.name, cx, y - 3, Inks.INK_SOFT);
            int known = 0;
            for (Skill s : bag.skills) if (s.branch == b) known++;
            for (final Skill s : Skill.values()) {
                if (s.branch != b) continue;
                boolean left = s.ordinal() % 2 == 0, ours = bag.skills.contains(s), open = s.open(bag.skills);
                int gx = cx + (left ? -size - 5 : 5), gy = top + s.row * row;
                if (left) {
                    // The stem they grow from: inked as far as we have got.
                    boolean far = known >= s.needs();
                    if (s.row > 0) c.fill(cx, gy - (row - size) - 1 - size / 2, 1, row, far ? Inks.INK_SOFT : 0x50836A54);
                    c.fill(cx - 5, gy + size / 2 - 1, 11, 1, far ? Inks.INK_SOFT : 0x50836A54);
                }
                final String id = "k:" + s.id;
                spot(id, gx, gy, size, size, () -> learn(s, open));
                float m = warm(id);
                boolean can = open && bag.points > 0;
                if (ours) {
                    c.pic(Sheets.wax(size, size, 11 + s.ordinal()), gx, gy);
                    c.pic(Icons.of("skill." + s.id), gx + 3, gy + 3 - Math.round(m));
                } else Parts.thing(c, "skill." + s.id, gx, gy, size, Math.max(m, can ? .4f + .4f * (float) Math.sin(time * 3.4f) : 0), false, !open);
                if (id.equals(asked)) Parts.ring(c, gx - 2, gy - 2, size + 4, Inks.WAX);
                if (s == justLearned && learned < .7f) {
                    int r = Math.round(learned * 40);
                    c.push(0, 0, 1 - learned / .7f);
                    Parts.ring(c, gx - r / 2, gy - r / 2, size + r, Inks.FLAME_DEEP);
                    c.fill(gx + 1, gy + 1, size - 2, size - 2, Inks.alpha(0xFFFFF0C0, 1 - learned * 2));
                    c.pop();
                }
            }
        }
        int fy = y + ph - 34;
        c.fill(x, fy - 4, pw, 1, 0x60836A54);
        Skill s = hid == null ? null : Skill.of(hid);
        if (s != null) {
            Letters.QUILL.draw(c, s.name, x, fy, Inks.INK);
            boolean ours = bag.skills.contains(s), open = s.open(bag.skills);
            String t = ours ? "Known" : !open ? "First, " + s.needs() + " others of " + s.branch.name : bag.points < 1 ? "You need something learned first" : ("k:" + s.id).equals(asked) ? "Click again to learn it" : "Click to learn it";
            Weapon now = Weapons.of(bag.hand[bag.held]);
            if (s.edge() && !("k:" + s.id).equals(asked) && (ours || open && bag.points > 0) && now != null && (now.family == com.hoard.rpg.Family.BOW || now.family == com.hoard.rpg.Family.STAFF)) t = "Not with what you are holding";
            Letters.PLAIN.draw(c, t, x + pw - Letters.PLAIN.width(t), fy + 3, open && bag.points > 0 ? Inks.WAX : Inks.INK_FAINT);
            Parts.words(c, s.says, x, fy + 16, pw, Inks.INK_SOFT);
        } else {
            String t = bag.points == 0 ? "Something new is learned from people, and off the road." : bag.points == 1 ? "There is one thing you could learn." : "There are " + bag.points + " things you could learn.";
            Letters.PLAIN.draw(c, t, x, fy + 4, bag.points > 0 ? Inks.WAX : Inks.INK_FAINT);
        }
    }

    private void learn(Skill s, boolean open) {
        String id = "k:" + s.id;
        if (!open || bag.points < 1) {
            if (!bag.skills.contains(s)) host.noise("ui.deny", .7f, 1);
            return;
        }
        if (!id.equals(asked)) {
            asked = id;
            host.noise("ui.click", .6f, 1);
            return;
        }
        asked = "";
        justLearned = s;
        learned = 0;
        bag.asks.ask("learn", s.id, 0);
        host.noise("level", 1, 1);
    }

    @Override
    protected void chosen(String id) {
        if (!id.equals(asked)) asked = "";
    }

    // ---- the journal

    private void journal() {
        rightLine();
        List<Quests.Quest> l = new ArrayList<Quests.Quest>(bag.tale.going()), done = new ArrayList<Quests.Quest>();
        for (Quests.Quest q : Quests.all()) if (bag.tale.step(q.id) < 0) done.add(q);
        Quests.Quest follow = bag.tale.now();
        if (read.isEmpty() || bag.tale.step(read) == 0) read = follow != null ? follow.id : done.isEmpty() ? "" : done.get(done.size() - 1).id;
        int n = l.size() + done.size(), each = Math.min(18, ph / Math.max(1, n)), at = y;
        l.addAll(done);
        for (final Quests.Quest q : l) {
            boolean over = bag.tale.step(q.id) < 0;
            String id = "q:" + q.id;
            spot(id, x - 4, at - 1, half() + 4, each, () -> {
                read = q.id;
                if (!over) {
                    bag.asks.follow(q.id);
                    host.noise("ui.click", .7f, 1);
                } else host.noise("ui.page", .6f, 1);
            });
            float m = warm(id);
            if (q.id.equals(read)) c.fill(x - 4, at - 1, half() + 4, each - 1, 0x30A07F54);
            if (q == follow) c.pic(Sheets.flame(time, 2), x - 2, at + each / 2 - 8);
            else if (over) c.pic(Marks.of("done"), x - 1, at + each / 2 - 4);
            Letters.PLAIN.draw(c, q.name, x + 11 + Math.round(m * 2), at + each / 2 - 4, over ? Inks.INK_FAINT : q.main ? Inks.INK : Inks.INK_SOFT);
            at += each;
        }
        // In the margin, if there is any left: ours, drawn from life.
        Sketches.Sketch d = bag.stage > 0 ? Sketches.of("dragon " + bag.stage) : null;
        boolean houses = y + ph - at > 24;
        if (d != null && y + ph - at > (houses ? 96 : 72)) {
            int foot = y + ph - (houses ? 26 : 2);
            List<String> words = Letters.PLAIN.wrap(d.words, half() - 46);
            c.big(d.pic, x + 2, foot - 30, 2, -1);
            Letters.PLAIN.draw(c, bag.dragon, x + 42, foot - 19 - words.size() * 5, Inks.WAX);
            for (int i = 0; i < words.size(); i++) Letters.PLAIN.draw(c, words.get(i), x + 42, foot - 8 - words.size() * 5 + i * 11, Inks.INK_FAINT);
        }
        if (houses) realm(y + ph - 17);
        String show = hovering("q:");
        Quests.Quest q = Quests.has(show == null ? read : show) ? Quests.of(show == null ? read : show) : null;
        if (q == null) return;
        int rx = rx(), rw = rw(), ry = y - 1;
        ry += Parts.title(c, q.name, rx, ry, rw - 20, Inks.INK);
        c.pic(Icons.of("quest." + q.id), rx + rw - 17, y - 2);
        int s = bag.tale.step(q.id);
        if (s > 0) ry += Parts.words(c, q.step(s).words(bag.tale) + ".", rx, ry, rw, Inks.WAX) + 4;
        else ry += Parts.words(c, "Done with.", rx, ry, rw, Inks.INK_FAINT) + 4;
        // What the squire wrote, the newest first, for as far as the leaf goes.
        if (!q.id.equals(olderOf)) {
            olderOf = q.id;
            older = 0;
        }
        int skip = older, seen = 0;
        boolean more = false;
        List<String> lines = bag.tale.journal;
        for (int i = lines.size() - 1; i >= 0; i--) {
            String[] a = lines.get(i).split(" ");
            if (!a[0].equals(q.id)) continue;
            Quests.Step st = q.step(Integer.parseInt(a[1]));
            if (st == null || st.journal.isEmpty()) continue;
            if (skip-- > 0) continue;
            int tall = Letters.PLAIN.wrap(st.journal, rw).size() * 11;
            if (seen > 0 && ry + tall > y + ph - 12) {
                more = true;
                break;
            }
            seen++;
            ry += Parts.words(c, st.journal, rx, ry, rw, Integer.parseInt(a[1]) == s ? Inks.INK : Inks.INK_FAINT) + 5;
        }
        // The rest is on the next leaf.
        final int shown = Math.max(1, seen);
        if (more) {
            boolean hot = spot("earlier", rx - 2, y + ph - 11, 44, 12, () -> older += shown);
            Letters.PLAIN.draw(c, "Earlier", rx, y + ph - 9, hot ? Inks.WAX : Inks.INK_FAINT);
        }
        if (older > 0) {
            boolean hot = spot("later", rx + rw - 38, y + ph - 11, 38, 12, () -> older = 0);
            Letters.PLAIN.draw(c, "Latest", rx + rw - Letters.PLAIN.width("Latest"), y + ph - 9, hot ? Inks.WAX : Inks.INK_FAINT);
        }
    }

    /** Who sits where: the five shields in a row, and a line about the one pointed at. */
    private void realm(int top) {
        int n = 0;
        for (House o : House.values()) {
            if (o == House.OURS) continue;
            int at = x + 2 + n++ * 21;
            String id = "house:" + o.name();
            spot(id, at - 3, top - 3, 20, 21, () -> {
            });
            House now = o == House.CROWN && bag.tale.flag("crown.mine") ? House.OURS : o;
            c.pic(Cloth.shield(Holds.fallen(o, bag.tale) ? null : now), at, top - Math.round(warm(id) * 2));
        }
        for (House o : House.values()) {
            if (!("house:" + o.name()).equals(on)) continue;
            String a = o == House.CROWN ? Holds.says(o, bag.tale) : o.name + ". " + Holds.says(o, bag.tale);
            List<String> l = Letters.PLAIN.wrap(a, half() - 8);
            int high = l.size() * 11 + 6, up = top - high - 5;
            c.fill(x - 3, up, half() + 2, high, 0xFF5A4030);
            c.fill(x - 2, up + 1, half(), high - 2, 0xFFEBD8AA);
            for (int i = 0; i < l.size(); i++) Letters.PLAIN.draw(c, l.get(i), x + 2, up + 4 + i * 11, Inks.INK);
        }
    }

    // ---- the map

    private void map() {
        if (chart == null) {
            Letters.PLAIN.middle(c, "Still drying.", x + pw / 2, y + ph / 2, Inks.INK_FAINT);
            return;
        }
        int mx0 = x - 4, my0 = y - 4, mw = pw + 8, mh = ph + 8;
        overMap = mx >= mx0 && my >= my0 && mx < mx0 + mw && my < my0 + mh;
        chart.draw(c, bag, mx0, my0, mw, mh, time);
        c.clip(mx0, my0, mw, mh);
        hearths(mx0, my0, mw, mh);
        chart.us(c, bag, mx0, my0, mw, mh, time);
        if (Math.min(turned, time) < 4) {
            String how = "Pull it about. The wheel goes nearer.";
            Letters.PLAIN.draw(c, how, mx0 + mw - 6 - Letters.PLAIN.width(how), my0 + mh - 14, Inks.INK_SOFT, -1, 0xD0E8D4A4);
        }
        c.unclip();
        border(mx0, my0, mw, mh);
    }

    private void hearths(int x, int y, int w, int h) {
        int over = 0;
        float ox = 0, oy = 0;
        for (int i = 1; i <= 10; i++) {
            Places.Place p = chart.places.one("hearth " + i);
            if (p == null || !bag.tale.flag("hearth." + i)) continue;
            // One that lies off the leaf waits at its edge.
            float gx = Math.max(x + 8, Math.min(x + w - 8, chart.glassX(x, w, p.x))), gy = Math.max(y + 12, Math.min(y + h - 8, chart.glassY(y, h, p.z)));
            boolean hot = Math.abs(mx - gx) < 9 && Math.abs(my - gy + 2) < 9;
            ChartView.hearth(c, gx, gy, time, i, hot);
            if (!hot) continue;
            over = i;
            ox = gx;
            oy = gy;
        }
        if (over > 0) ChartView.slip(c, HearthPage.NAMES[over], ox, oy, x, y, w, h, 0xFF2A1C1E);
    }

    private void border(int x, int y, int w, int h) {
        c.fill(x, y, w, 1, Inks.VELLUM_EDGE);
        c.fill(x, y + h - 1, w, 1, Inks.VELLUM_EDGE);
        c.fill(x, y, 1, h, Inks.VELLUM_EDGE);
        c.fill(x + w - 1, y, 1, h, Inks.VELLUM_EDGE);
    }

    /** One walks over the map with the keys one walks with. */
    @Override
    public boolean repeats(int code) {
        return super.repeats(code) || page == MAP && (code == 17 || code == 30 || code == 31 || code == 32);
    }

    // ---- hands

    @Override
    public boolean click(float x, float y, int button) {
        if (super.click(x, y, button)) return true;
        if (page == MAP && overMap && chart != null) chart.take(x, y);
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
        if (page == MAP && chart != null) chart.wheel(up, c, mx, my, x - 4, y - 4, pw + 8, ph + 8);
        else turn(page - up);
    }

    @Override
    public void go(int way) {
        if (page == MAP && chart != null) {
            float d = 24 / chart.times;
            chart.atX += way == LEFT ? -d : way == RIGHT ? d : 0;
            chart.atZ += way == UP ? -d : way == DOWN ? d : 0;
            return;
        }
        super.go(way);
    }

    @Override
    public boolean back() {
        if (after == null) return false;
        after.run();
        return true;
    }

    private void shut() {
        if (!back()) host.close();
    }

    @Override
    public boolean key(char letter, int code) {
        if (code == 15 || host.is("key.hoard.pack", letter, code)) {
            shut();
            return true;
        }
        if (host.is("key.hoard.map", letter, code)) {
            if (page == MAP) shut();
            else turn(MAP);
            return true;
        }
        if (letter == 'q' || letter == 'Q') turn(page - 1);
        else if (letter == 'e' || letter == 'E') turn(page + 1);
        else if (letter >= '1' && letter <= '3' && page <= SPELLS) {
            int n = letter - '1';
            if (page == ARMS && n > 1) return true;
            String id = hovering(page == ARMS ? "w:" : page == CHARMS ? "c:" : "s:");
            slot = n;
            if (id != null) {
                if (page == ARMS) equip(n, id);
                else {
                    bag.asks.ask(page == CHARMS ? "charm" : "ready", id, n);
                    host.noise("ui.equip", 1, 1);
                }
            }
        } else return false;
        return true;
    }
}
