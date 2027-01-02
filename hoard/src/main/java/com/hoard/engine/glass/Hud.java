package com.hoard.engine.glass;

import java.util.ArrayList;
import java.util.List;

/**
 * What is on the glass while one plays. The game fills in the {@link #now} of things every frame and this draws it, easing whatever
 * jumped. Health is a bar of sealing wax; Focus is a candle lying beside it, longer as it fills and always burning at the end.
 */
public final class Hud {
    /** Somebody who can be hurt, where they are on the glass. */
    public static final class Foe {
        public String name = "";
        public float x, y, health = 1, poise = 1, alpha = 1;
        /** 0 nothing, 1 burning, 2 chilled, 3 charged. */
        public int prime;
        public boolean broken, boss;
        /** What is on his shield, if he is of a house that has one: beside his bar. */
        public Pic arms;
    }

    /** A number or a word that rises out of a blow. */
    public static final class Word {
        public String text;
        public float x, y, age, life = .8f;
        public int colour;
        public boolean large;
        /** A number thrown out of a blow: how large, how fast sideways, and how long since it last grew. 0 for a word that only rises. */
        public float size, aside, since;
    }

    public static final class Now {
        public float health = 20, most = 20, focus, stamina = 1;
        public int flasks, flasksMost = 5, coins;
        public final String[] spells = new String[3], spellKeys = {"Q", "R", "F"}, weapons = new String[2];
        /** How far each has got to being ready again, and whether there is Focus for it. */
        public final float[] ready = {1, 1, 1}, cost = new float[3];
        public int held;
        public String drink = "C", dragonKey = "G";
        /** What opens the pack, or null if nobody has said. */
        public String packKey;
        /** Its icon, or null while there is none; and how nearly it is ready to do what it does. */
        public String dragon;
        public float dragonReady = 1;
        /** What it would do if it were asked now, in a word. */
        public String dragonDoes = "";
        /** We have begun something that it could end now. */
        public boolean dragonEnds;
        public String quest = "", questStep = "", questIcon = "quest.road";
        /** Where to go, on the glass, and how far it is in blocks; less than 0 for nowhere. */
        public float wayX, wayY, wayFar = -1;
        public boolean wayInside;
        public final List<Foe> foes = new ArrayList<Foe>();
        public final List<Word> words = new ArrayList<Word>();
        /** What the crosshair is on: 0 nothing, 1 somebody, 2 a weak point or someone to reckon with. */
        public int aim;
        public float draw;
        public boolean calm = true, shapes;
        /** Somebody awake and near means us harm. */
        public boolean fight;
        /** For how many seconds we have stood still: one who does not know where to go stops, and then is told. */
        public float still;
        /** Going down, or down: then there is only the dark and a line of words. */
        public boolean dying;
        /** On our knees and not out: seconds left, or -1; how far somebody is pulled up, us by that friend or a friend by us, 0 to 1. */
        public float left = -1, pull;
        public String puller = "";
        /** Health just lost that can still be won back, 0 to 1. */
        public float owed;
        /** Over whose heads there is a light, because they have something to say: x, y, how much of it. */
        public final List<float[]> tips = new ArrayList<float[]>();
        /** What somebody is saying as we go by, over their head, and how much of it there is to see. */
        public String heard;
        public float heardX, heardY, heardSeen;
        /** Called out, and meant to be heard over a fight. */
        public boolean heardLoud;
        /** Shouted across a fight: that is not read over a head that is never still, but in one place. */
        public boolean cried;
        /** How large the glass is, for whoever fills this in. */
        public int wide, high;
        public String hint, hintKey;
        /** 0 to 1: how much of all this there is to see. */
        public float seen = 1;
    }

    private static final class Note {
        final String icon, text;
        float age;

        Note(String icon, String text) {
            this.icon = icon;
            this.text = text;
        }
    }

    public final Now now = new Now();
    private final List<Note> notes = new ArrayList<Note>();
    private String place = "", under = "", oldHint;
    /** Whether this name is told large, and how long ago the last one was. */
    private boolean grand;
    private float sinceGrand = 99;
    private float crafty;
    private float placeAge = 99, hintSeen, health = 1, lost = 1, lostWait, focus, stamina = 1, staminaSeen, questAge, coinsAge = 99, time, bossSeen, bossHealth = 1, bossLost = 1, wasHealth = 1, jolt, drunk;
    private int coins = -1, wasFlasks = -1;
    private float coinsShown;
    private String questWas = "", bossName = "";
    private final float[] wasReady = {1, 1, 1}, flash = new float[3];
    private float held = 0;

    public void note(String icon, String text) {
        for (Note n : notes) if (n.text.equals(text) && n.age < 1) return;
        notes.add(0, new Note(icon, text));
        while (notes.size() > 5) notes.remove(notes.size() - 1);
    }

    /** Somewhere we have never been is told large, and what people say about it; but not two of those on each other's heels. Everywhere else has its name said, and no more. */
    public void place(String name, String line, boolean first) {
        grand = first && sinceGrand > 75;
        place = name;
        under = line == null ? "" : line;
        placeAge = 0;
    }

    /** We have been carried somewhere else: the name of where we were is not told again. */
    public void away() {
        placeAge = 99;
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    public void draw(Canvas c, float step) {
        time += step;
        Now n = now;
        int w = c.wide, h = c.high;
        narrow = w < 480;
        across = w;
        for (Foe f : n.foes) if (!f.boss) foe(c, f);
        for (float[] t : n.tips) {
            Pic f = Sheets.flame(time, (int) t[0] & 3);
            c.pic(f, t[0] - f.w / 2f, t[1] - f.h + (float) Math.sin(time * 2.2f) * 1.5f, Inks.alpha(-1, t[2]));
        }
        // Only over a head that is really in the picture: not at the edge of it, on account of somebody two floors up.
        if (n.heard != null && n.heardSeen > .03f && (n.heardLoud || !n.fight && bossSeen < .05f) && named < .3f && n.heardX > 24 && n.heardX < w - 24 && n.heardY > 52 && n.heardY < h - 62) {
            List<String> l = Letters.PLAIN.wrap(n.heard, 150);
            float y = n.heardY - l.size() * 11;
            // Not across the bar of a great foe.
            if (bossSeen < .05f || y > 42) for (int i = 0; i < l.size(); i++, y += 11) {
                float x = Math.round(Math.max(4, Math.min(w - 4 - Letters.PLAIN.width(l.get(i)), n.heardX - Letters.PLAIN.width(l.get(i)) / 2f)));
                Letters.PLAIN.draw(c, l.get(i), x, Math.round(Math.max(4, y)), Inks.alpha(Inks.PALE, n.heardSeen), Inks.alpha(Inks.FLAME, n.heardSeen), Inks.alpha(0xFF120D16, n.heardSeen * .85f));
            }
        }
        if (n.heard != null && n.cried && n.heardSeen > .03f && named < .3f && (n.fight || bossSeen >= .05f)) {
            float y = bossSeen >= .05f ? 44 : 30;
            for (String l : Letters.PLAIN.wrap(n.heard, 210)) {
                Letters.PLAIN.draw(c, l, Math.round((w - Letters.PLAIN.width(l)) / 2f), y, Inks.alpha(Inks.PALE, n.heardSeen), Inks.alpha(Inks.FLAME, n.heardSeen), Inks.alpha(0xFF120D16, n.heardSeen * .85f));
                y += 11;
            }
        }
        for (Word d : n.words) word(c, d);
        c.push(0, 0, n.seen);
        quiet(step);
        if (told > .02f) {
            c.push(0, 0, told);
            way(c);
            c.pop();
        }
        aim(c, w / 2, h / 2);
        c.push(0, 0, body);
        ours(c, 8, h - 9, step);
        c.pop();
        wind(c, 8, h - 38, step);
        coins(c, 8, h - 9, step);
        c.push(0, 0, arms);
        hands(c, w - 8, h - 8, step);
        c.pop();
        quest(c, step);
        boss(c, w, step);
        pack(c, w - 8, h - 96 - lift(), step);
        notes(c, w, h, step);
        hint(c, w, h, step);
        warned(c, w, h, step);
        struck(c, w, h, step);
        c.pop();
        place(c, w, h, step);
        found(c, w, h, step);
        said(c, w, h, step);
        dying(c, w, h, step);
    }

    // ---- when there is nothing to say

    /** How much there is to see of our wax and candle, of what is in our hands, and of where we were going. */
    private float body = 1, arms = 1, told = 1;
    private float sinceBody, sinceArms;
    private String hadArms = "";
    /** As it was the frame before, to know whether any of it has changed. */
    private float hadHealth, hadFocus;
    private final boolean[] hadReady = new boolean[4];

    /** Whether there is anything to spend the candle on. Before that it would only be one more thing to wonder about. */
    private boolean craft() {
        return now.spells[0] != null || now.spells[1] != null || now.spells[2] != null;
    }

    /** Nobody after us, nothing broken, nothing changed: then the glass is empty and there is only the country. Running does not count. */
    private void quiet(float step) {
        Now n = now;
        sinceBody += step;
        sinceArms += step;
        // A scratch is told once and not all the way home. Half dead is another matter; and whoever stops is shown how he is.
        boolean bad = n.health < n.most * .5f || n.owed > .001f, less = n.health < n.most * .995f || n.focus < .98f && craft();
        if (n.fight || !n.foes.isEmpty() || bad || less && n.still > 2.5f || Math.abs(n.health - hadHealth) > .01f || n.focus < hadFocus - .004f || n.flasks != wasFlasks) sinceBody = 0;
        hadHealth = n.health;
        hadFocus = n.focus;
        String have = n.held + n.weapons[0] + n.weapons[1] + n.spells[0] + n.spells[1] + n.spells[2] + n.dragon;
        // Something just used, not something still resting: that can take a minute, and nobody is waiting for it once the fight is over.
        boolean used = false;
        for (int i = 0; i < 4; i++) {
            boolean ready = i == 3 ? n.dragon == null || n.dragonReady >= 1 : n.spells[i] == null || n.ready[i] >= 1;
            if (hadReady[i] && !ready) used = true;
            hadReady[i] = ready;
        }
        if (n.fight || !n.foes.isEmpty() || used || n.draw > 0 || !have.equals(hadArms)) sinceArms = 0;
        hadArms = have;
        body = toward(body, sinceBody < 5, step);
        arms = toward(arms, sinceArms < 6, step);
        // Where to go: for a while after it is new, and to whoever stops.
        told = toward(told, !n.fight && (questAge < 16 || n.still > 2.5f), step);
    }

    /** Quickly there, and slowly gone. */
    private static float toward(float now, boolean seen, float step) {
        return seen ? Math.min(1, now + step * 5) : Math.max(0, now - step * .8f);
    }

    // ---- ours

    private void ours(Canvas c, int x, int bottom, float step) {
        Now n = now;
        float share = n.most <= 0 ? 0 : Math.max(0, Math.min(1, n.health / n.most));
        if (share < wasHealth - .001f) {
            lostWait = .55f;
            jolt = 1;
        }
        wasHealth = share;
        health += (share - health) * Math.min(1, step * 22);
        jolt = Math.max(0, jolt - step * 4);
        if ((lostWait -= step) < 0) lost += (share - lost) * Math.min(1, step * 6);
        lost = Math.max(lost, health);
        focus += (n.focus - focus) * Math.min(1, step * 12);

        int len = candle(), y = bottom - 24;
        int sx = jolt > .5f ? 1 : 0;
        x += sx;
        channel(c, x, y, len, 11);
        int in = len - 6;
        float full = health * in, was = lost * in;
        c.fill(x + 3, y + 2, was, 7, Inks.TALLOW);
        c.fill(x + 3, y + 8, was, 1, Inks.TALLOW_SHADE);
        // What could still be won back glows.
        if (n.owed > .001f) c.fill(x + 3 + full, y + 2, Math.min(in - full, n.owed * in), 7, Inks.mix(0xFFE08A5A, 0xFFF7C08A, .5f + .5f * (float) Math.sin(time * 9)));
        boolean low = share < .3f;
        int red = low ? Inks.mix(Inks.WAX, Inks.RED, .5f + .5f * (float) Math.sin(time * 7)) : Inks.WAX;
        c.fill(x + 3, y + 2, full, 7, red);
        c.fill(x + 3, y + 2, full, 2, Inks.WAX_LIGHT);
        c.fill(x + 3, y + 8, full, 1, Inks.WAX_DARK);
        // Beads of wax that have run down over the iron, as far as there is wax to run.
        for (int i = 0; i < in / 9; i++) {
            int bx = 5 + i * 9 + (int) (Sheets.at(i, 3, 5) * 5), far = Sheets.at(i, 4, 5) > .72f ? 3 : Sheets.at(i, 4, 5) > .45f ? 1 : 0;
            if (far == 0 || bx + 2 > full) continue;
            c.fill(x + bx, y + 9, 2, far, Inks.WAX);
            c.fill(x + bx + 1, y + 9 + far - 1, 1, 1, Inks.WAX_LIGHT);
        }
        if (full > 2) c.fill(x + 2 + full, y + 2, 1, 7, Inks.WAX_LIGHT);

        // Focus: a candle on its side in an iron holder.
        crafty = toward(crafty, craft(), step);
        c.push(0, 3 * (1 - crafty), crafty);
        int fy = y + 16, flen = Math.round(8 + focus * (len - 26));
        c.fill(x, fy - 1, 5, 9, 0xFF0F0C13);
        c.fill(x + 1, fy, 3, 7, Inks.IRON_LIGHT);
        c.fill(x + 1, fy, 3, 1, Inks.IRON_EDGE);
        c.fill(x + 5, fy + 1, len - 10, 1, 0x70120D16);
        c.fill(x + 5, fy + 6, len - 10, 1, 0x70120D16);
        c.fill(x + 5, fy + 2, len - 10, 4, 0x50120D16);
        for (int i = 0; i < 3; i++) if (n.spells[i] != null && n.cost[i] > 0 && n.cost[i] > focus) c.fill(x + 5 + 8 + n.cost[i] * (len - 26), fy + 2, 1, 4, 0x80F3E9D2);
        c.fill(x + 5, fy + 1, flen + 1, 6, 0xFF17111A);
        c.fill(x + 5, fy + 2, flen, 4, Inks.TALLOW);
        c.fill(x + 5, fy + 2, flen, 1, 0xFFFFF9E6);
        c.fill(x + 5, fy + 5, flen, 1, Inks.TALLOW_SHADE);
        for (int i = 0; i < flen / 14; i++) c.fill(x + 12 + i * 14 + (i & 1) * 3, fy + 5, 2, i % 3 == 0 ? 3 : 2, Inks.TALLOW_SHADE);
        float full01 = focus > .985f ? 1 : 0;
        if (full01 > 0) c.fill(x + 5, fy + 2, flen, 1, Inks.FLAME);
        c.pic(Sheets.flame(time, 1), x + 5 + flen - 3, fy - 5);
        c.pop();

        // Flasks stand on the bar.
        if (wasFlasks >= 0 && n.flasks < wasFlasks) drunk = 1;
        wasFlasks = n.flasks;
        drunk = Math.max(0, drunk - step * 2.5f);
        int at = x + len + 6;
        for (int i = 0; i < n.flasksMost; i++) {
            boolean there = i < n.flasks;
            c.pic(Marks.of(there ? "flask" : "flask.empty"), at + i * 9, y - (i == n.flasks && drunk > 0 ? Math.round(drunk * 3) : 0));
        }
        if (low && n.flasks > 0 && !n.dying) Keys.draw(c, n.drink, at + n.flasksMost * 9 + 2, y, .6f + .4f * (float) Math.sin(time * 6), false);

    }

    private boolean winded;
    private float windSeen;

    /** Stamina: a green rush over the wax. It comes with the rest in a fight; on the road only when it is running out, and then alone, until there is breath again. */
    private void wind(Canvas c, int x, int y, float step) {
        float s = now.stamina;
        stamina += (s - stamina) * Math.min(1, step * 20);
        staminaSeen += ((s < .995f ? 1 : 0) - staminaSeen) * Math.min(1, step * (s < .995f ? 16 : 3));
        winded = s < (winded ? .9f : .4f);
        windSeen = toward(windSeen, winded, step);
        float a = staminaSeen * Math.max(body, windSeen);
        if (a <= .02f) return;
        c.push(0, 0, a);
        c.fill(x + 1, y, 62, 4, 0xC0120D16);
        c.fill(x + 2, y + 1, 60 * stamina, 2, s < .22f ? Inks.RED : Inks.MOSS);
        c.fill(x + 2, y + 1, 60 * stamina, 1, s < .22f ? 0xFFF39A78 : 0xFFC4CF78);
        c.pop();
    }

    private int coinsAt;

    /** What has come into the purse, or gone out of it: by itself, so that two coins off the road do not bring everything else with them. */
    private void coins(Canvas c, int x, int bottom, float step) {
        Now n = now;
        if (coins < 0) {
            coins = n.coins;
            coinsShown = n.coins;
        }
        if (coins != n.coins) {
            coins = n.coins;
            // Beside the candle if that is there, else in its place; and it stays where it began.
            if (coinsAge > 4.5f) coinsAt = body > .3f || n.fight ? x + candle() + 6 : x;
            coinsAge = 0;
        }
        coinsAge += step;
        if (coinsAt == x && body > .3f) coinsAt = x + candle() + 6;
        float d = n.coins - coinsShown;
        coinsShown = Math.abs(d) < .6f ? n.coins : coinsShown + d * Math.min(1, step * 9);
        float a = Math.min(1, coinsAge * 8) * Math.max(0, Math.min(1, 4.5f - coinsAge));
        if (a > .02f) {
            c.pic(Marks.of("coin"), coinsAt, bottom - 10, Inks.alpha(-1, a));
            Letters.PLAIN.rimmed(c, "" + Math.round(coinsShown), coinsAt + 11, bottom - 8, Inks.alpha(Inks.PALE, a));
        }
    }

    /** An iron trough for a bar to run in. */
    private static void channel(Canvas c, int x, int y, int len, int high) {
        c.fill(x + 1, y, len - 2, high, 0xFF0F0C13);
        c.fill(x, y + 1, len, high - 2, 0xFF0F0C13);
        c.fill(x + 1, y + 1, len - 2, 1, Inks.IRON_LIGHT);
        c.fill(x + 3, y + 2, len - 6, high - 4, 0xFF241A22);
        for (int i = 0; i < 2; i++) {
            int e = i == 0 ? x + 1 : x + len - 3;
            c.fill(e, y + 1, 2, high - 2, Inks.IRON_LIGHT);
            c.fill(e, y + 1, 1, high - 3, Inks.IRON_EDGE);
            c.fill(e, y + high - 2, 2, 1, Inks.IRON);
        }
    }

    // ---- what is in our hands and what we can cast

    private void hands(Canvas c, int right, int bottom, float step) {
        Now n = now;
        held += (n.held - held) * Math.min(1, step * 16);
        // The one in hand in its slot; the other small and dark above it, without one: a second frame with its picture hidden told nobody anything.
        for (int k = 0; k < 2; k++) {
            int i = k == 0 ? 1 - n.held : n.held;
            if (n.weapons[i] == null) continue;
            boolean front = i == n.held;
            Pic p = Icons.of("weapon." + n.weapons[i]);
            if (!front) {
                c.pic(p, right - 21, bottom - 43, 0xE08A8090);
                continue;
            }
            int x = right - 26 + Math.round(Math.abs(held - n.held) * 6), y = bottom - 26;
            slot(c, x, y, 26, Inks.FLAME_DEEP);
            c.pic(p, x + 5, y + 5);
        }
        int x = right - 26 - 14 - 3 * 25;
        for (int i = 0; i < 3; i++) {
            if (n.spells[i] == null) continue;
            int sx = x + i * 25, y = bottom - 22;
            boolean enough = n.focus + .001f >= n.cost[i], ready = n.ready[i] >= 1 && enough;
            if (ready && wasReady[i] < 1) flash[i] = 1;
            wasReady[i] = ready ? 1 : 0;
            flash[i] = Math.max(0, flash[i] - step * 2.6f);
            slot(c, sx, y, 22, ready ? Inks.mix(0xFFB98A3A, 0xFFFFF6D0, flash[i]) : 0);
            Pic p = Icons.of("spell." + n.spells[i]);
            if (ready) c.pic(p, sx + 3, y + 3);
            else {
                c.pic(p, sx + 3, y + 3, 0xFF4A4454);
                int up = Math.round(16 * Math.min(n.ready[i], enough ? 1 : n.focus / Math.max(.01f, n.cost[i])));
                c.part(p, sx + 3, y + 3 + 16 - up, 16, up, 0, 16 - up, 16, up, 0xFFA79DA6);
                if (up > 0 && up < 16) c.fill(sx + 3, y + 3 + 16 - up, 16, 1, 0x90FFE28A);
            }
            if (flash[i] > 0) c.fill(sx + 2, y + 2, 18, 18, Inks.alpha(0xFFFFF0C0, flash[i] * .6f));
            // Long ones would lie across each other: then the middle one stands on the two beside it.
            boolean wide = n.spellKeys[1] != null && n.spells[1] != null && (n.spells[0] != null && Keys.width(n.spellKeys[0]) + Keys.width(n.spellKeys[1]) > 48 || n.spells[2] != null && Keys.width(n.spellKeys[2]) + Keys.width(n.spellKeys[1]) > 48);
            Keys.draw(c, n.spellKeys[i], sx + 11 - Keys.width(n.spellKeys[i]) / 2, y - 7 - (wide && i == 1 ? 12 : 0), ready ? 1 : .55f, false);
        }
        if (n.dragon != null) {
            int sx = right - 26, y = bottom - 26 - 17 - 26;
            slot(c, sx + 2, y, 22, n.dragonEnds ? 0xFFFFC94E : n.dragonReady >= 1 ? 0xFF6E9A4A : 0);
            c.pic(Icons.of(n.dragon), sx + 5, y + 3, n.dragonReady >= 1 ? -1 : 0xFF6A6070);
            Keys.draw(c, n.dragonKey, sx - 9, y + 5, n.dragonReady >= 1 ? 1 : .55f, false);
            if (!n.dragonDoes.isEmpty()) {
                int len = Letters.PLAIN.width(n.dragonDoes);
                Letters.PLAIN.rimmed(c, n.dragonDoes, lift() > 0 ? right - len : sx - 13 - len, lift() > 0 ? y - 10 : y + 7, n.dragonReady >= 1 ? Inks.PALE : Inks.DIM);
            }
        }
    }

    private boolean narrow;
    private int across;

    /** How long our candle is: by how much there is of us, as long as it does not run into what we can cast. */
    private int candle() {
        return Math.max(70, Math.min(Math.min(150, across - 234), Math.round(now.most * 4.4f)));
    }

    /** On a narrow glass the word for what our dragon would do stands over it, or whatever is said in the middle would run into it; and everything above goes up as far. */
    private int lift() {
        return narrow && now.dragon != null && !now.dragonDoes.isEmpty() ? 12 : 0;
    }

    public static void slot(Canvas c, int x, int y, int size, int rim) {
        c.pic(Sheets.iron(size, size, false), x, y);
        c.pic(Sheets.well(size - 4, size - 4), x + 2, y + 2);
        if (rim != 0) {
            c.fill(x + 1, y, size - 2, 1, rim);
            c.fill(x + 1, y + size - 1, size - 2, 1, rim);
            c.fill(x, y + 1, 1, size - 2, rim);
            c.fill(x + size - 1, y + 1, 1, size - 2, rim);
        }
    }

    // ---- theirs

    private void foe(Canvas c, Foe f) {
        if (f.alpha <= .02f) return;
        c.push(0, 0, f.alpha);
        int x = Math.round(f.x) - 17, y = Math.round(f.y);
        // How steady they stand is only worth a line once it has been shaken.
        boolean shaken = f.broken || f.poise < .985f;
        c.fill(x - 1, y - 1, 36, shaken ? 7 : 5, 0xD0120D16);
        c.fill(x, y, 34, 3, 0xFF33222A);
        c.fill(x, y, 34 * f.health, 3, Inks.WAX);
        c.fill(x, y, 34 * f.health, 1, Inks.WAX_LIGHT);
        if (f.broken) {
            boolean on = (int) (time * 8) % 2 == 0;
            c.fill(x, y + 4, 34, 1, on ? 0xFFFFFFFF : Inks.FLAME_DEEP);
            c.fill(x - 2, y - 2, 38, 1, Inks.FLAME);
            c.fill(x - 2, y + 6, 38, 1, Inks.FLAME);
            c.fill(x - 2, y - 1, 1, 7, Inks.FLAME);
            c.fill(x + 35, y - 1, 1, 7, Inks.FLAME);
        } else if (shaken) c.fill(x, y + 4, 34 * f.poise, 1, 0xFFE9DDBE);
        if (f.prime > 0) {
            Pic m = Marks.of("prime" + f.prime);
            if (now.shapes) c.big(m, x + 17 - m.w, y - 22 - ((int) (time * 5) & 1), 2, -1);
            else c.pic(m, x + 13, y - 11 - ((int) (time * 5) & 1));
        }
        c.pop();
    }

    private void word(Canvas c, Word d) {
        if (d.size > 0) {
            // Out of the wound, over, and down: large for an instant, like anything that has just been struck.
            float t = d.age, pop = Math.max(0, 1 - d.since / .13f), gone = Math.min(1, (d.life - t) * 5);
            float x = d.x + d.aside * (1 - (float) Math.exp(-t * 3.2f)) / 3.2f, y = d.y - 62 * t + 78 * t * t;
            Letters.QUILL.stamp(c, d.text, x, y, d.size * (1 + .75f * pop * pop), Inks.alpha(pop > .6f ? 0xFFFFFFFF : d.colour, gone), Inks.alpha(0xFF120D16, gone * .9f));
            return;
        }
        float a = Math.min(1, (d.life - d.age) * 4), up = ease(d.age / d.life) * 14;
        Letters l = d.large ? Letters.QUILL : Letters.PLAIN;
        l.draw(c, d.text, Math.round(d.x - l.width(d.text) / 2f), d.y - up, Inks.alpha(d.colour, a), -1, Inks.alpha(0xFF120D16, a * .85f));
    }

    private void boss(Canvas c, int w, float step) {
        Foe b = null;
        for (Foe f : now.foes) if (f.boss) b = f;
        bossSeen += ((b != null ? 1 : 0) - bossSeen) * Math.min(1, step * 3);
        if (b != null) {
            if (!b.name.equals(bossName) || bossSeen < .05f) bossAge = 0;
            bossAge += step;
            if (!b.name.equals(bossName)) {
                bossName = b.name;
                bossHealth = bossLost = b.health;
            }
            bossHealth += (b.health - bossHealth) * Math.min(1, step * 18);
            bossLost = Math.max(bossHealth, bossLost + (b.health - bossLost) * Math.min(1, step * 1.6f));
        }
        if (bossSeen < .02f) return;
        int len = Math.min(260, w - 130), x = (w - len) / 2, y = 24;
        // Once one knows who it is, the name goes and the bar moves up into its place.
        float known = Math.max(0, Math.min(1, (bossAge - 9) / 1.5f));
        c.push(0, -6 * (1 - bossSeen) - Math.round(13 * known * known * (3 - 2 * known)), bossSeen);
        if (known < 1) Letters.QUILL.rimmed(c, bossName, x + (len - Letters.QUILL.width(bossName)) / 2, y - 17, Inks.alpha(Inks.PALE, 1 - Math.min(1, known * 1.6f)));
        channel(c, x, y, len, 9);
        // While there is any of it left, some is to be seen.
        float left = b != null && b.health > 0 ? Math.max(2, (len - 6) * bossHealth) : (len - 6) * bossHealth;
        c.fill(x + 3, y + 2, (len - 6) * bossLost, 5, Inks.TALLOW);
        c.fill(x + 3, y + 2, left, 5, Inks.WAX);
        c.fill(x + 3, y + 2, left, 1, Inks.WAX_LIGHT);
        c.fill(x + 3, y + 6, left, 1, Inks.WAX_DARK);
        if (b != null) {
            int pl = len / 2;
            boolean shaken = b.broken || b.poise < .985f;
            if (shaken) c.fill(x + (len - pl) / 2 - 1, y + 10, pl + 2, 4, 0xD0120D16);
            boolean on = b.broken && (int) (time * 8) % 2 == 0;
            float far = b.broken ? pl : pl * b.poise;
            if (shaken) c.fill(x + (len - far) / 2, y + 11, far, 2, b.broken ? on ? 0xFFFFFFFF : Inks.FLAME_DEEP : Inks.TALLOW);
            if (b.prime > 0) c.pic(Marks.of("prime" + b.prime), x + len + 3, y);
            if (b.arms != null) c.pic(b.arms, x - b.arms.w - 3, y - 3);
        }
        c.pop();
    }

    // ---- words

    private void aim(Canvas c, int x, int y) {
        int k = now.aim == 2 ? Inks.FLAME : now.aim == 1 ? 0xFFF08A6A : Inks.PALE;
        int open = now.draw > 0 ? Math.round(6 - 4 * now.draw) : 0;
        float a = now.aim > 0 || now.draw > 0 ? 1 : .35f + .65f * arms;
        c.fill(x - 1, y - 1, 3, 3, Inks.alpha(0xFF120D16, .56f * a));
        c.fill(x, y, 1, 1, Inks.alpha(k, a));
        if (now.draw > 0 || now.aim == 2) for (int i = 0; i < 4; i++) {
            int dx = i == 0 ? -1 : i == 1 ? 1 : 0, dy = i == 2 ? -1 : i == 3 ? 1 : 0, far = 3 + open;
            c.fill(x + dx * far - 1 + Math.min(0, dx), y + dy * far - 1 + Math.min(0, dy), 3 + Math.abs(dx), 3 + Math.abs(dy), 0x90120D16);
            c.fill(x + dx * far + Math.min(0, dx), y + dy * far + Math.min(0, dy), 1 + Math.abs(dx), 1 + Math.abs(dy), now.draw >= 1 ? Inks.FLAME : k);
        }
    }

    private void way(Canvas c) {
        Now n = now;
        if (n.wayFar < 0) return;
        float a = n.wayInside ? Math.min(1, (n.wayFar - 5) / 8) * (Math.hypot(n.wayX - c.wide / 2f, n.wayY - c.high / 2f) < 24 ? .45f : 1) : Math.min(.9f, (n.wayFar - 4) / 4);
        // Not through the name of a place.
        if (n.wayY < c.high * .36f) a *= 1 - named;
        if (a <= .02f) return;
        c.push(0, 0, a);
        Pic p = Marks.of("way");
        c.pic(p, n.wayX - p.w / 2f, n.wayY - p.h / 2f);
        if (n.wayInside && n.wayFar > 12) {
            String far = Math.round(n.wayFar) + "";
            Letters.PLAIN.rimmed(c, far, n.wayX - Letters.PLAIN.width(far) / 2, n.wayY + p.h / 2f + 1, Inks.PALE);
        }
        c.pop();
    }

    private float named;

    private void quest(Canvas c, float step) {
        if (now.questStep.isEmpty()) return;
        if (!now.questStep.equals(questWas)) {
            questWas = now.questStep;
            questAge = 0;
        }
        questAge += step;
        float in = ease(questAge * 2.2f), calm = Math.max(0, Math.min(1, (questAge - 9) / 2)), out = 1 - bossSeen;
        // The name of a place has the top of the picture to itself.
        named += ((grand && placeAge > 0 && placeAge < 4.6f && !place.isEmpty() ? 1 : 0) - named) * Math.min(1, step * 6);
        out *= (1 - named) * told;
        if (out < .02f) return;
        c.push(-20 * (1 - in), 0, in * out);
        c.pic(Icons.of(now.questIcon), 7, 7, Inks.alpha(-1, 1 - calm * .35f));
        int at = 27;
        // First the name goes, then the step moves up to where it was.
        if (calm < .4f) Letters.PLAIN.rimmed(c, now.quest, at, 7, Inks.alpha(Inks.FLAME, 1 - calm * 2.5f));
        float y = 18 - Math.max(0, calm - .4f) / .6f * 7;
        for (String s : Letters.PLAIN.wrap(now.questStep, Math.min(170, c.wide / 3))) {
            Letters.PLAIN.rimmed(c, s, at, y, Inks.alpha(Inks.PALE, 1 - calm * .3f));
            y += 11;
        }
        c.pop();
    }

    /** How many things lie in the pack that nobody has looked at; how long since the last; how much of the mark for it there is to see. */
    private int fresh;
    private float freshAge, packSeen, bossAge;

    /** The pack has been opened: there is nothing more to tell about it. */
    public void opened() {
        fresh = 0;
    }

    /** A satchel and the key that opens it, when something has gone into it that one can wear, wield or learn: for a while, and again to whoever stops. Never in a fight. */
    private void pack(Canvas c, int right, int y, float step) {
        Now n = now;
        boolean clear = finds.isEmpty() && n.seen > .5f && !n.fight && !n.dying && n.left < 0;
        if (clear && fresh > 0) freshAge += step;
        packSeen = toward(packSeen, clear && fresh > 0 && n.packKey != null && (freshAge < 12 || n.still > 2.5f), step);
        if (packSeen <= .02f || n.packKey == null) return;
        int key = Keys.width(n.packKey), x = right - 15 - key - 4;
        c.push(0, 0, packSeen);
        float hop = freshAge < .5f ? (float) Math.sin(freshAge * 2 * Math.PI) * 3 : 0;
        Keys.draw(c, n.packKey, x, y + 3, 1, false);
        c.pic(Marks.of("pack"), right - 14, y + 2 - Math.max(0, Math.round(hop)));
        c.pic(Sheets.flame(time, 2), right - 5, y - 3);
        c.pop();
    }

    private String small;
    private float smallAge;

    public void small(String words) {
        small = words;
        smallAge = 0;
    }

    private void notes(Canvas c, int w, int h, float step) {
        if (small != null) {
            smallAge += step;
            if (smallAge > 11) small = null;
            else {
                int line = 8;
                for (String s : Letters.PLAIN.wrap(small, Math.min(190, w / 2 - 20))) {
                    Letters.PLAIN.rimmed(c, s, w - 8 - Letters.PLAIN.width(s), line, Inks.alpha(Inks.DIM, Math.min(1, Math.min(smallAge * 2, 11 - smallAge))));
                    line += 11;
                }
            }
        }
        float y = h - 96 - lift() - 20 * packSeen;
        for (int i = 0; i < notes.size(); i++) {
            Note n = notes.get(i);
            n.age += step;
            if (n.age > 5) {
                notes.remove(i--);
                continue;
            }
            float in = ease(n.age * 4), a = Math.min(in, (5 - n.age) * 2);
            int len = Letters.PLAIN.width(n.text);
            c.push(24 * (1 - in), 0, a);
            c.fill(w - 8 - len - 24, y - 1, len + 26, 18, 0x70120D16);
            c.fill(w - 8 - len - 24, y - 1, 2, 18, Inks.FLAME_DEEP);
            c.pic(Icons.of(n.icon), w - 8 - len - 21, y);
            Letters.PLAIN.rimmed(c, n.text, w - 8 - len - 2, y + 5, Inks.PALE);
            c.pop();
            y -= 20 * in;
        }
    }

    /** How much higher than one line it stands. */
    private int hintHigh;

    private void hint(Canvas c, int w, int h, float step) {
        if (now.hint != null) oldHint = now.hint;
        hintSeen += ((now.hint != null ? 1 : 0) - hintSeen) * Math.min(1, step * (now.hint != null ? 9 : 7));
        if (hintSeen < .02f || oldHint == null) return;
        // Between what stands in the two corners; a second line goes on top, for below is ours.
        List<String> l = Letters.PLAIN.even(oldHint, w - 90);
        int len = 0;
        for (String s : l) len = Math.max(len, Letters.PLAIN.width(s));
        hintHigh = (l.size() - 1) * 14;
        int x = (w - len) / 2, y = h - 56 - hintHigh;
        c.push(0, 5 * (1 - hintSeen), hintSeen);
        for (int i = 0; i < 6; i++) c.fill(x - 14 + i * 2, y - 5, len + 28 - i * 4, 19 + hintHigh, 0x24120D16);
        for (int i = 0; i < l.size(); i++) Letters.PLAIN.rimmed(c, l.get(i), (w - Letters.PLAIN.width(l.get(i))) / 2, y + i * 14, Inks.PALE);
        c.pop();
    }

    private float warnedAge = 99, warnedWay;

    /** See Glass.warn. */
    public void warn(float way) {
        warnedWay = way;
        warnedAge = 0;
    }

    /** Three red strokes at that edge of the picture, the longest outermost. */
    private void warned(Canvas c, int w, int h, float step) {
        warnedAge += step;
        if (warnedAge > .9f) return;
        float a = Math.min(1, (.9f - warnedAge) * 4);
        for (int i = 0; i < 3; i++) {
            int len = 72 - i * 20;
            boolean back = Math.abs(warnedWay) > 135;
            float x = back ? (w - len) / 2f : warnedWay < 0 ? 3 + i * 6 : w - 6 - i * 6, y = back ? h - 6 - i * 6 : (h - len) / 2f, wide = back ? len : 3, tall = back ? 3 : len;
            c.fill(x - 1, y - 1, wide + 2, tall + 2, Inks.alpha(0xFF120D16, a * .7f));
            c.fill(x, y, wide, tall, Inks.alpha(Inks.WAX_LIGHT, a));
        }
    }

    private float struckAge = 99, struckWay;

    /** See Glass.struck. */
    public void struck(float way) {
        struckWay = way;
        struckAge = 0;
    }

    /** A wedge round the middle that points to where it came from: up is ahead, down is behind. It is told by its place, and not by its colour. */
    private void struck(Canvas c, int w, int h, float step) {
        struckAge += step;
        if (struckAge > .8f) return;
        float a = Math.min(1, (.8f - struckAge) * 3);
        double at = Math.toRadians(struckWay);
        for (int pass = 0; pass < 2; pass++) for (int k = 0; k < 5; k++) {
            float far = 44 + k * 3, x = w / 2f + (float) Math.sin(at) * far, y = h / 2f - (float) Math.cos(at) * far, half = 5 - k + (pass == 0 ? 1 : 0);
            c.fill(x - half, y - half, half * 2, half * 2, Inks.alpha(pass == 0 ? 0xFF120D16 : Inks.PALE, a * (pass == 0 ? .5f : .85f)));
        }
    }

    private void place(Canvas c, int w, int h, float step) {
        sinceGrand += step;
        // Not while somebody else has the picture.
        if (now.seen < .9f) {
            // Told again afterwards, if there was not time to read it.
            if (placeAge < 3) placeAge = 0;
            return;
        }
        if (now.dying || now.left >= 0) {
            placeAge = 99;
            return;
        }
        // Nor over the name of somebody great. It comes afterwards, if there was not time to read it.
        if (bossSeen > .05f) {
            placeAge = placeAge < 3 ? 0 : 99;
            return;
        }
        boolean busy = now.fight;
        // Nor beside what has just been found: that was first.
        if (placeAge == 0 && (busy || !finds.isEmpty() && finds.get(0).age > 0)) return;
        // It gets out of the way of whoever is coming.
        if (busy && placeAge < 4.3f) placeAge = 4.3f;
        placeAge += step;
        if (placeAge > 5 || place.isEmpty()) return;
        if (!grand) {
            if (placeAge > 3.4f) return;
            Letters.QUILL.rimmed(c, place, (w - Letters.QUILL.width(place)) / 2f, Math.max(50, h / 7), Inks.alpha(Inks.PALE, .85f * Math.min(1, Math.min(placeAge * 2, (3.4f - placeAge) * 1.5f))));
            return;
        }
        sinceGrand = 0;
        float a = Math.min(1, Math.min(placeAge * 1.6f, (5 - placeAge) * 1.2f));
        boolean large = Letters.QUILL.width(place) * 2 < w - 16;
        int len = Letters.QUILL.width(place) * (large ? 2 : 1), y = Math.max(24, h / 9);
        c.push(0, 0, a);
        if (large) Big.rimmed(c, place, (w - len) / 2f, y, Inks.PALE);
        else Letters.QUILL.rimmed(c, place, (w - len) / 2f, y + 12, Inks.PALE);
        int far = Math.round((len + 30) * ease(placeAge * .9f)) / 2 * 2 + 1;
        Sheets.rule(c, (w - far) / 2, y + 34, far, 0xFF120D16);
        Sheets.rule(c, (w - far) / 2, y + 33, far, Inks.PALE);
        if (!under.isEmpty()) {
            float b = Math.max(0, Math.min(1, (placeAge - .5f) * 2));
            Letters.PLAIN.spread(c, under, w / 2f, y + 41, w - 40, Inks.alpha(Inks.DIM, b));
        }
        c.pop();
    }

    // ---- something worth stopping for

    private static final class Find {
        String icon, name, says, kind;
        float age;
        boolean again;
    }

    private final List<Find> finds = new ArrayList<Find>();

    /** Something that is not just picked up but found: shown large, one at a time, with what it does. What stands before a bar in that is how to use it, and large. */
    public void found(String icon, String name, String says, String kind) {
        Find f = new Find();
        f.icon = icon;
        f.name = name;
        f.says = says;
        f.kind = kind;
        finds.add(f);
        if (icon.startsWith("weapon.") || icon.startsWith("charm.") || icon.startsWith("armour.") || icon.startsWith("spell.") || icon.equals("item.point")) {
            fresh++;
            freshAge = 0;
        }
    }

    private void found(Canvas c, int w, int h, float step) {
        if (finds.isEmpty()) return;
        Find f = finds.get(0);
        // It waits its turn: not over the name of a place, nor over a talk, nor over somebody with a knife.
        if (f.age == 0 && (now.fight || now.seen < .5f || grand && placeAge < 3.5f && !place.isEmpty())) return;
        // As long as it takes to read what of it is shown: of a weapon the first sentence, of anything else all.
        int cut = f.says.indexOf('|'), letters = f.name.length() + (cut < 0 ? f.says.length() : cut + first(f.says.substring(cut + 1)).length());
        float life = Math.max(3.5f, Math.min(7.5f, 2 + letters * .05f));
        if ((now.fight || now.seen < .5f) && f.age < life - .3f) {
            // Cut short before anybody can have read it: once more when the fight is over, or the talk. It does not hang over anybody's face.
            f.again = f.age < life - 1.5f;
            f.age = life - .3f;
        }
        f.age += step;
        if (f.age > life) {
            if (f.again) {
                f.again = false;
                f.age = 0;
            } else finds.remove(0);
            return;
        }
        int text = Math.min(190, w / 2 - 80), tall = 0;
        Letters head = Letters.QUILL.width(f.name) > text ? Letters.PLAIN : Letters.QUILL;
        // On a very narrow glass the name has to do; the rest is in the pack.
        int bar = f.says.indexOf('|');
        List<String> how = bar < 0 ? new ArrayList<String>() : (text < 110 ? Letters.PLAIN : Letters.QUILL).wrap(f.says.substring(0, bar), text);
        List<String> says = text < 110 ? new ArrayList<String>() : Letters.PLAIN.wrap(bar < 0 ? f.says : first(f.says.substring(bar + 1)), text);
        int len = Letters.PLAIN.width(f.kind);
        List<String> names = head.wrap(f.name, text);
        for (String s : names) len = Math.max(len, head.width(s));
        int more = (names.size() - 1) * 11;
        for (String s : how) len = Math.max(len, (text < 110 ? Letters.PLAIN : Letters.QUILL).width(s));
        for (String s : says) len = Math.max(len, Letters.PLAIN.width(s));
        tall = 30 + more + says.size() * 11 + how.size() * 15 + (how.isEmpty() ? 0 : 3);
        float in = ease(f.age * 2.6f), a = Math.min(in, (life - f.age) * 2.5f);
        int wide = 46 + len + 12, x = Math.max(w / 2 + 12, w - wide - 14), y = Math.min(h / 2 - 20, h - 104 - lift() - Math.max(44, tall) - 20 * Math.min(3, notes.size()));
        y = Math.max(44, y);
        c.push(14 * (1 - in), 0, a);
        for (int i = 0; i < 5; i++) c.fill(x - 10 + i * 4, y - 4, wide + 20 - i * 8, Math.max(44, tall) + 6, 0x30120D16);
        float pop = f.age < .3f ? 1 - f.age / .3f : 0;
        c.big(Icons.of(f.icon), x + 4, y + 2 - Math.round(pop * 6), 2, -1);
        if (f.age < .5f) c.big(Icons.of(f.icon), x + 4, y + 2 - Math.round(pop * 6), 2, Inks.alpha(0xFFFFF0B0, 1 - f.age * 2));
        // Light turning behind it for a moment.
        for (int i = 0; i < 8; i++) {
            double t = i * Math.PI / 4 + f.age * .7;
            float far = 20 + ease(f.age * 2) * 6, k = Math.max(0, 1 - f.age / 1.6f);
            c.fill(Math.round(x + 20 + (float) Math.cos(t) * far), Math.round(y + 18 + (float) Math.sin(t) * far), 2, 2, Inks.alpha(Inks.FLAME, k));
        }
        Letters.PLAIN.rimmed(c, f.kind, x + 46, y, Inks.FLAME_DEEP);
        for (int i = 0; i < names.size(); i++) head.rimmed(c, names.get(i), x + 46, y + 10 + i * 11, Inks.PALE);
        int at = y + 28 + more;
        // How it is used, in as many words as there is time for, before anything else about it.
        for (String s : how) {
            (text < 110 ? Letters.PLAIN : Letters.QUILL).rimmed(c, s, x + 46, at, Inks.FLAME);
            at += 15;
        }
        if (!how.isEmpty()) at += 3;
        for (String s : says) {
            Letters.PLAIN.rimmed(c, s, x + 46, at, Inks.DIM);
            at += 11;
        }
        c.pop();
    }

    private static String first(String s) {
        int stop = s.indexOf(". ");
        return stop < 0 ? s : s.substring(0, stop + 1);
    }

    private static final String[] FELL = {"That was the wrong end of it.", "It had looked slower from further off.", "Nobody saw. That is something.", "The ground here is softer than it looks. Slightly.", "Again, then.",
            "You have been outlived by your boots.", "One learns. One lies down, and one learns.", "Sir Osric did it louder."};
    private float down;
    private int fell = (int) (System.nanoTime() >> 20 & 7);
    private boolean wasDown;

    /** One bar: how much of it there is. */
    private void bar(Canvas c, int x, int y, int wide, float much, int colour) {
        c.fill(x - 1, y - 1, wide + 2, 5, 0xB0120D16);
        c.fill(x, y, Math.round(wide * Math.max(0, Math.min(1, much))), 3, colour);
    }

    private void kneeling(Canvas c, int w, int h) {
        if (now.left < 0) {
            if (now.pull > 0) bar(c, w / 2 - 40, h - 68, 80, now.pull, 0xFFFFE6B8);
            return;
        }
        String t = "On your knees", s = now.puller.isEmpty() ? "A friend can still pull you up" : now.puller + " has hold of you", n = String.valueOf((int) Math.ceil(now.left));
        Big.rimmed(c, t, (w - Letters.QUILL.width(t) * 2) / 2f, h / 2 - 54, 0xFFE8C4A8);
        List<String> l = Letters.PLAIN.wrap(s, w - 24);
        for (int i = 0; i < l.size(); i++) Letters.PLAIN.rimmed(c, l.get(i), (w - Letters.PLAIN.width(l.get(i))) / 2, h / 2 - 20 - (l.size() - 1 - i) * 11, Inks.PALE);
        bar(c, w / 2 - 60, h / 2 - 4, 120, now.left / 20, now.left < 6 ? 0xFFE0603C : 0xFFF0A848);
        if (now.pull > 0) bar(c, w / 2 - 60, h / 2 + 3, 120, now.pull, 0xFFFFE6B8);
        else Letters.PLAIN.rimmed(c, n, (w - Letters.PLAIN.width(n)) / 2, h / 2 + 5, Inks.PALE);
    }

    private void dying(Canvas c, int w, int h, float step) {
        kneeling(c, w, h);
        if (now.dying && !wasDown) fell = (fell + 1) % FELL.length;
        wasDown = now.dying;
        down = now.dying ? down + step : Math.max(0, Math.min(3, down) - step * 6);
        float a = Math.max(0, Math.min(1, (down - .9f) * 1.4f));
        if (a <= 0) return;
        c.push(0, 0, a);
        int y = h * 3 / 5;
        for (String l : Letters.QUILL.wrap(FELL[fell], w - 40)) {
            Letters.QUILL.rimmed(c, l, (w - Letters.QUILL.width(l)) / 2, y, 0xFFE8C4A8);
            y += 15;
        }
        c.pop();
    }

    // ---- a line of words at the foot of the picture

    private String said = "";
    private float saidAge, saidLife;

    /** Something thought, or overheard. One at a time, and the last one wins. */
    public void say(String words) {
        said = words;
        saidAge = 0;
        saidLife = 2.2f + words.length() * .05f;
    }

    private void said(Canvas c, int w, int h, float step) {
        saidAge += step;
        if (said.isEmpty() || saidAge > saidLife) return;
        float a = Math.min(1, Math.min(saidAge * 4, (saidLife - saidAge) * 3));
        List<String> l = Letters.PLAIN.even(said, Math.min(260, w - 90));
        c.push(0, 0, a);
        for (int i = 0; i < l.size(); i++) Letters.PLAIN.rimmed(c, l.get(i), (w - Letters.PLAIN.width(l.get(i))) / 2, h - (hintSeen > .1f ? 64 + hintHigh : 50) - (l.size() - i) * 12, Inks.PALE);
        c.pop();
    }
}
