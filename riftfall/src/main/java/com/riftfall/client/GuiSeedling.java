package com.riftfall.client;

import com.riftfall.core.Unlock;
import com.riftfall.core.Unlock.Deed;
import com.riftfall.core.Unlock.Kind;
import com.riftfall.core.Unlocks;

import net.minecraft.client.gui.GuiScreen;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Planting what was carried up. Everything there is to grow hangs on the plant from the start with its contents showing: brown is waiting for
 * something to be done, green for seeds, lit is ripe, and what has opened is out there from now on.
 */
final class GuiSeedling extends Page {
    private static final int HUSK = 0, SHUT = 1, RIPE = 2, OPEN = 3;
    private static final int LEAF = 0x9CC75A;
    /** Ticks for the sap to get up to it, and then between one thing coming out and the next. */
    private static final float CLIMB = 24, EACH = 11;

    private final Seedling plant = new Seedling(Menu.now.grown);
    private final Map<String, Rich> texts = new HashMap<String, Rich>();
    /** What the hand is on, and for how long the last one keeps its place on the page after that. */
    private Seedling.Pod lit, shown;
    private float shownFor;
    private float seeds = Menu.now.bronze;

    /** What has just been paid for, when that was, when it burst, and when it was put away again. */
    private Seedling.Pod growing;
    private float paid, burst, closing;
    private boolean sure;
    private int out;
    private Unlock first;

    GuiSeedling(GuiScreen up) {
        this(up, null);
    }

    /** With the page already open at something. */
    GuiSeedling(GuiScreen up, Unlock on) {
        super(up, "The Seedling", out(up));
        first = on;
    }

    @Override
    boolean busy() {
        return growing != null;
    }

    @Override
    void refreshed() {
        if (growing != null && !sure && Menu.now.grown.contains(growing.u.id)) sure = true;
        else if (growing == null) plant.grow(Menu.now.grown);
        rebuild();
    }

    @Override
    public void onGuiClosed() {
        plant.close();
    }

    // ---- what hangs there

    private static int how(Unlock u) {
        Menu m = Menu.now;
        return m.grown.contains(u.id) ? OPEN : !u.ready(m) ? HUSK : m.bronze >= u.cost ? RIPE : SHUT;
    }

    private final class PodBtn extends Btn {
        final Seedling.Pod p;

        PodBtn(Seedling.Pod p) {
            super(p.x - p.w / 2, p.y - 16, p.w, p.h - 2, "", Draw.BRASS);
            this.p = p;
        }

        @Override
        void press() {
            int how = how(p.u);
            if (how == RIPE) {
                growing = p;
                paid = age();
                burst = closing = -1;
                sure = false;
                out = 0;
                seeds = Menu.now.bronze;
                play("riftfall:press", .8f, .8f);
                play("riftfall:stem", .9f, .9f);
                Flow.act("buy", 0, 0, p.u.id);
                GuiSeedling.this.rebuild();
            } else if (how != OPEN) {
                // Not yet, but it can be the one that is being saved for.
                Settings.goal = p.u.id.equals(Settings.goal) ? "" : p.u.id;
                Settings.save();
                play("riftfall:blink", .8f, 1.4f);
            } else play("riftfall:blink", .6f, .8f);
        }

        @Override
        void draw(boolean hover) {
            if (hover) lit = p;
            drawPod(p, wake);
        }
    }

    @Override
    void arrange() {
        if (growing != null) return;
        for (Seedling.Pod p : plant.pods) btns.add(new PodBtn(p));
        if (first == null) return;
        for (int i = 0; i < btns.size(); i++) if (btns.get(i) instanceof PodBtn && ((PodBtn) btns.get(i)).p.u == first) focus(i);
        first = null;
    }

    /** One case with its pictures in, and what it is waiting for underneath. */
    private void drawPod(Seedling.Pod p, float wake) {
        int how = growing == p && burst < 0 ? RIPE : how(p.u);
        boolean goal = p.u == Menu.now.goal() && how != RIPE;
        float t = age(), breath = .5f + .5f * (float) Math.sin(t * .14f + p.x), k = 1;
        if (how == RIPE) Draw.picture(Draw.GLOW, p.x - 30, p.y - 25, 60, 50, Draw.BRASS, .3f + .22f * breath + .2f * wake);
        else if (wake > .02f) Draw.picture(Draw.GLOW, p.x - 28, p.y - 23, 56, 46, how == HUSK ? Draw.ASH : LEAF, .3f * wake);
        if (growing == p) {
            float g = (t - paid) / CLIMB;
            // It has to hold on until the sap gets there.
            k = 1 + (g > .6f ? .12f * (g - .6f) / .4f : 0) + (g > .75f ? .03f * (float) Math.sin(t * 3) : 0);
        }
        Draw.pod(p.u.kind, how, p.x, p.y, k * p.size, how == HUSK ? Draw.mix(0xB8B8B8, 0xFFFFFF, wake) : 0xFFFFFF, 1);
        float dim = how == OPEN || how == RIPE ? 1 : (how == SHUT ? .74f : .42f) + .26f * wake;
        fill(p.u, p.x, p.y, p.size, dim);
        if (how != OPEN) tag(p, how, wake);
        if (goal) flag(p.x + Math.min(17, p.w / 2 - 3), p.y - 15);
    }

    /** The pictures of what is inside, as large as they come out clean. */
    private void fill(Unlock u, float cx, float cy, float k, float dim) {
        List<Thing> l = Thing.in(u);
        int n = l.size();
        if (u.kind == Kind.SKILLS) {
            float size = Icons.within(k > .85f ? 16.5f : 16.5f * k, scale());
            for (int i = 0; i < n; i++) l.get(i).draw(cx + (i * 21.4f - 10.7f) * k - size / 2, cy - size / 2, size, dim);
        } else if (n == 1) {
            float size = l.get(0).tool() ? 21 * k : Icons.within(18 * k, scale());
            l.get(0).draw(cx - size / 2, cy + (u.kind == Kind.HELP ? 1 : 0) - size / 2, size, dim);
        } else {
            int cols = (n + 1) / 2;
            // Rather a little over each other than too small to tell apart.
            float size = Icons.within(Math.min(12, 36f / cols), scale()), across = Math.min(size, 34 * k / cols), down = Math.min(size, 11 * k);
            for (int i = 0; i < n; i++) {
                int row = i / cols, in = Math.min(cols, n - row * cols);
                l.get(i).draw(cx + (i % cols - (in - 1) / 2f) * across - size / 2, cy + (row - .5f) * down - size / 2, size, dim);
            }
        }
    }

    /** What it costs, or what has to be done, small enough to be read past. */
    private void tag(Seedling.Pod p, int how, float wake) {
        Unlock u = p.u;
        Menu m = Menu.now;
        String s = how == HUSK ? brief(u) : Integer.toString(u.cost);
        // As small as it has to be where they hang close together.
        float extra = how == HUSK ? 6 : 15, f = Math.min(.8f, (p.w - 2 - extra) / Draw.width(s, 1)), size = Draw.width(s, f) + extra, x = Math.round(p.x - size / 2), y = Math.round(p.y + 11 * p.size);
        Draw.rect(x - 1, y - 1, size + 2, 11, 0xFF000000 | 0x0B0C0B);
        Draw.rect(x, y, size, 9, 0xFF000000 | (how == RIPE ? 0x6B4519 : Draw.SLATE));
        float done = how == HUSK ? (float) u.progress(m) / u.needs : Math.min(1, (float) m.bronze / u.cost);
        if (how != RIPE) {
            Draw.rect(x, y + 8, size, 1, 0xFF000000 | Draw.STONE);
            Draw.rect(x, y + 8, size * done, 1, 0xFF000000 | (how == HUSK ? Draw.ASH : Draw.BRONZE_LIGHT));
        }
        if (how != HUSK) Icons.named("hud/bronze", x + 1.5f, y + .5f, 8);
        Draw.text(s, x + (how == HUSK ? 3 : 11.5f), y + 1.2f + (.8f - f) * 4, f, how == RIPE ? 0xFFF1C4 : how == SHUT ? Draw.mix(0xCFC7AE, Draw.TALLOW, wake) : Draw.mix(Draw.ASH, Draw.TALLOW, wake), 1);
    }

    /** What it takes, in the space there is; how far along that is shows in the line beneath it. */
    private static String brief(Unlock u) {
        switch (u.deed) {
            case FLOOR: return "Floor " + u.needs;
            case BOSS: return "Boss " + u.needs;
            case WINS: if (u.needs == 1) return "Bottom";
                return u.needs + " times";
            case FOUND: case PROPERTY: return "Find " + u.needs;
            case SHIFTS: return u.needs == 1 ? "1 shift" : u.needs + " shifts";
            default: return u.progress(Menu.now) + "/" + u.needs;
        }
    }

    /** Tied to whatever is being saved for. */
    private void flag(float x, float y) {
        float w = (float) Math.sin(age() * .12f) * .8f;
        Draw.rect(x - 1, y - 1, 3, 13, 0xFF0B0C0B);
        Draw.rect(x + 1, y - 1, 10, 8, 0xFF0B0C0B);
        Draw.rect(x, y, 1, 11, 0xFF000000 | Draw.BRONZE_LIGHT);
        Draw.rect(x + 1, y, 4, 6, 0xFFE2463A);
        Draw.rect(x + 5, y + (w > 0 ? 1 : 0), 4, 5, 0xFFB92F28);
    }

    // ---- the page

    @Override
    void backdrop(int mouseX, int mouseY) {
        super.backdrop(mouseX, mouseY);
        dim(.55f);
    }

    @Override
    void content(float mx, float my) {
        Menu m = Menu.now;
        lit = null;
        float to = m.bronze - (growing != null && !sure ? growing.u.cost : 0);
        seeds = Math.abs(to - seeds) < 1 ? to : seeds + (to - seeds) * Math.min(1, step * .16f);
        if (growing != null) advance();
        Draw.picture(Draw.GLOW, W / 2f - 150, 10, 300, 220, 0x3E7365, .16f + .1f * plant.share());
        plant.draw(step, shown != null && shownFor > .5f && growing == null ? shown : null, growing != null ? growing.x : mx, growing != null ? growing.y : my);
        if (growing != null && burst < 0) plant.trail(growing, Math.min(1, (age() - paid) / CLIMB), true);
        for (Seedling.Sign n : plant.signs) sign(n);
        seeds(Math.round(seeds));
        if (growing == null || burst < 0) planter();
        if (growing != null) for (Seedling.Pod p : plant.pods) drawPod(p, 0);
    }

    private void sign(Seedling.Sign at) {
        Kind k = at.kind;
        float wide = Draw.width(k.label, 1), back = wide + (at.first ? 26 : 0);
        // Leaves grow across here.
        Draw.rect(at.left ? at.x - 1 : at.x - back, at.y - 2, back + 1, 10, Draw.argb(Draw.SOOT, .72f));
        if (!at.first) {
            Draw.text(k.label, at.left ? at.x : at.x - wide, at.y - 1, 1, FAINT, 1);
            return;
        }
        List<Unlock> l = Unlocks.of(k);
        int n = 0;
        for (Unlock u : l) if (Menu.now.grown.contains(u.id)) n++;
        String s = n + "/" + l.size();
        Draw.text(k.label, at.left ? at.x : at.x - wide, at.y - 1, 1, Draw.TALLOW, .92f);
        Draw.text(s, at.left ? at.x + wide + 5 : at.x - wide - 5 - Draw.width(s, .8f), at.y, .8f, n == l.size() ? LEAF : Draw.ASH, 1);
    }

    /** What to do next, on the front of what it is planted in. */
    private void planter() {
        Menu m = Menu.now;
        float x = 105, w = 210;
        Draw.plate(x, 211, w, 23, false);
        if (growing != null) return;
        int ripe = m.ripeCount();
        Unlock g = m.goal();
        if (g == null) {
            Draw.centered("All of it is out. It has started on the light fittings.", W / 2f, 219, Draw.fit("All of it is out. It has started on the light fittings.", w - 12, 1), LEAF, 1);
            return;
        }
        if (ripe > 0 && !(Settings.goal.equals(g.id) && !m.ripe(g))) {
            Draw.fittedCentered(ripe == 1 ? "One thing is ripe. Click it." : ripe + " things are ripe. Click one.", W / 2f, 214, w - 12, 1, Draw.BRASS);
            Draw.fittedCentered("Nothing here makes you stronger. It gives you more to find.", W / 2f, 224, w - 12, .8f, Draw.ASH);
            return;
        }
        boolean able = g.ready(m), fresh = m.grown.isEmpty() && !Settings.goal.equals(g.id);
        String s = able ? (Settings.goal.equals(g.id) ? "Saving for " : "Next: ") + g.label : "First: " + Menu.deed(g);
        Draw.fitted(s, x + 7, 214, w - 62, 1, Draw.TALLOW);
        String of = able ? Math.min(m.bronze, g.cost) + " / " + g.cost : progress(g);
        if (able) Icons.named("hud/bronze", x + w - 9 - Draw.width(of, 1) - 11, 213.5f, 8);
        Draw.right(of, x + w - 8, 214, 1, Draw.BRASS);
        if (fresh) Draw.fittedCentered("Seeds buy more to find, and never more strength.", W / 2f, 224.5f, w - 14, .8f, Draw.ASH);
        else Draw.bar(x + 7, 225, w - 14, 5, able ? (float) m.bronze / g.cost : (float) g.progress(m) / g.needs, able ? 0xF0A030 : Draw.ASH);
    }

    /** How far along the deed is, or nothing if it is all or nothing. */
    private static String progress(Unlock u) {
        return u.deed == Deed.BOSS || u.needs == 1 ? "" : u.progress(Menu.now) + " of " + u.needs;
    }

    // ---- everything about one of them

    @Override
    void paintOver(float mx, float my) {
        if (growing != null) {
            show(mx, my);
            return;
        }
        if (asking()) return;
        if (lit != null) {
            if (lit != shown) shownFor = Math.min(shownFor, .6f);
            shown = lit;
        }
        shownFor = Draw.clamp(shownFor + (lit != null ? step : -step) * .3f, 0, 1);
        if (shown != null && shownFor > .02f) about(shown, shownFor);
    }

    /** Whether what is inside is only the thing itself, so that it would say everything twice. */
    private static boolean itself(Unlock u) {
        return Thing.in(u).get(0).text.equals(u.text);
    }

    /** On the other half of the page, so that it never covers what it is about. */
    private void about(Seedling.Pod p, float in) {
        Unlock u = p.u;
        Menu m = Menu.now;
        List<Thing> l = Thing.in(u);
        int how = how(u);
        // Long lists come right up to what they are about, or they would not fit on the page.
        float edge = Math.abs(p.x - W / 2f) - p.w / 2 - 8, w = l.size() > 4 ? Draw.clamp(edge + W / 2f - 6, 196, 300) : 196;
        float x = (p.side == 0 ? W - 6 - w : 6) + (1 - in) * (p.side == 0 ? 8 : -8), left = x + 12, wide = w - 24;
        float icon = l.get(0).tool() ? 32 : 16, scale = .9f, foot = how == OPEN || how == RIPE ? 31 : 36;
        boolean itself = itself(u), alone = l.size() == 1;
        List<String> about = itself ? Collections.<String>emptyList() : Draw.wrap(u.text, wide, .9f);
        float rest = 11 + 18 + about.size() * 9 + 4 + foot, h = height(l, wide, icon, scale);
        while (rest + h > (scale > .85f ? 184 : 226) && scale > .65f) h = height(l, wide, icon, scale -= .1f);
        float tall = rest + h, y = Math.max(Math.min(24, (H - tall) / 2), Math.min(p.y - tall / 2, 208 - tall));
        Draw.rect(x + 3, y + 3, w, tall, Draw.argb(0, .5f * in));
        Draw.frame(x, y, w, tall, false);
        float at = y + 11;
        float k = Draw.titleScale(u.label, wide, 1);
        Draw.titleFit(u.label, left + Draw.titleWidth(u.label, k) / 2, at, wide, 1, how == OPEN ? Draw.TALLOW : how == RIPE ? Draw.BRASS : Draw.ASH, 1, how == OPEN ? 1 : 0);
        at += 18;
        for (String s : about) {
            Draw.text(s, left, at, .9f, Draw.ASH, 1);
            at += 9;
        }
        at += 4;
        for (Thing t : l) {
            float size = Icons.within(icon, scale());
            Draw.rect(left - 1, at - 1, icon + 2, icon + 2, 0xFF000000 | Draw.SOOT);
            t.draw(left + (icon - size) / 2, at + (icon - size) / 2, size, 1);
            // One thing on its own has the heading for a name.
            if (!alone) Draw.fitted(t.name, left + icon + 6, at, wide - icon - 6 - (t.sort.isEmpty() || t.tool() ? 0 : Draw.width(t.sort, .7f) + 4), 1, t.color);
            if (!alone && !t.tool()) Draw.right(t.sort, left + wide, at + 1.5f, .7f, FAINT);
            Rich r = text(t, wide - icon - 6, scale);
            r.draw(left + icon + 6, at + (alone ? 1 : 10), scale, Draw.TALLOW, false, 99);
            at += Math.max(icon, 10 + r.height(scale)) + 4;
            for (int i = 0; i < t.hands.length; i++) {
                for (String s : hand(t, i, wide)) {
                    Draw.text(s, left, at - 1, .85f, Draw.ASH, 1);
                    at += 9;
                }
                at += 2;
            }
        }
        foot(u, how, left, y + tall - foot, wide);
    }

    private float height(List<Thing> l, float wide, float icon, float scale) {
        float h = 0;
        for (Thing t : l) {
            h += Math.max(icon, 10 + text(t, wide - icon - 6, scale).height(scale)) + 4;
            for (int i = 0; i < t.hands.length; i++) h += hand(t, i, wide).size() * 9 + 2;
        }
        return h;
    }

    private static List<String> hand(Thing t, int i, float wide) {
        return Draw.wrap((i == 0 ? "Attack: " : "Use: ") + t.hands[i], wide, .85f);
    }

    private Rich text(Thing t, float width, float scale) {
        String key = t.name + scale;
        Rich r = texts.get(key);
        if (r == null) texts.put(key, r = new Rich(Collections.singletonList(t.text), width, scale));
        return r;
    }

    /** What stands between the player and this, and nothing else. */
    private void foot(Unlock u, int how, float x, float y, float w) {
        Menu m = Menu.now;
        Draw.rect(x, y - 1, w, 1, 0xFF000000 | Draw.STONE);
        if (how == OPEN) {
            Draw.centered(u.kind == Kind.SKILLS || u.kind == Kind.TOOL ? "Grown. Choose it before a shift." : "Grown. Out there from now on.", x + w / 2, y + 7, Math.min(1, w / Draw.width("Grown. Choose it before a shift.", 1)), LEAF, 1);
            return;
        }
        String left, right;
        float done;
        if (how == RIPE) {
            left = "Click to grow it";
            right = Integer.toString(u.cost);
            Draw.rect(x, y + 2, w, 17, Draw.argb(Draw.BRASS, .1f + .08f * (float) Math.sin(age() * .2f)));
            Draw.text(left, x + 5, y + 7, 1, Draw.BRASS, 1);
            Icons.named("hud/bronze", x + w - Draw.width(right, 1) - 25, y + 3, 16);
            Draw.right(right, x + w - 5, y + 7, 1, Draw.BRASS);
            return;
        }
        if (how == HUSK) {
            left = Menu.deed(u);
            right = progress(u);
            done = (float) u.progress(m) / u.needs;
        } else {
            left = (u.cost - m.bronze) + " more seeds";
            right = m.bronze + " of " + u.cost;
            done = (float) m.bronze / u.cost;
        }
        Draw.fitted(left, x, y + 3, w - Draw.width(right, .9f) - 6, 1, how == HUSK ? 0xE8A08A : Draw.TALLOW);
        Draw.right(right, x + w, y + 3.5f, .9f, Draw.ASH);
        Draw.bar(x, y + 13, w, 5, done, how == HUSK ? Draw.ASH : 0xF0A030);
        Draw.fittedCentered(how == HUSK ? "and then " + u.cost + " seeds" : u.id.equals(Settings.goal) ? "This is what you are saving for" : "Click to save up for this", x + w / 2, y + 19.5f, w, .7f, FAINT);
    }

    // ---- the best moment between shifts

    private void advance() {
        float t = age() - paid;
        if (burst < 0) {
            if (t > 120 && !sure) {
                // The server would not have it. Nothing was taken.
                growing = null;
                rebuild();
                return;
            }
            if (t < CLIMB || !sure) return;
            burst = age();
            plant.grow(Menu.now.grown);
            play("riftfall:split", 1, .9f);
            play("riftfall:grow", 1, 1);
            if (growing.u.id.equals(Settings.goal)) {
                Settings.goal = "";
                Settings.save();
            }
            return;
        }
        int n = Thing.in(growing.u).size();
        while (out < n && age() - burst > 9 + out * EACH) {
            play("riftfall:chime", .8f, .8f + .5f * out / Math.max(1, n - 1));
            play("riftfall:press", .4f, 1.3f);
            out++;
        }
        if (closing >= 0 && age() - closing > 7) {
            growing = null;
            shown = null;
            shownFor = 0;
            rebuild();
        }
    }

    private void show(float mx, float my) {
        if (burst < 0) return;
        Unlock u = growing.u;
        List<Thing> l = Thing.in(u);
        float t = age() - burst, gone = closing < 0 ? 1 : 1 - Draw.clamp((age() - closing) / 7, 0, 1), dark = Draw.clamp((t - 2) / 9, 0, 1) * gone;
        Draw.rect(-ox / s, -oy / s, width / s, height / s, Draw.argb(Draw.SOOT, .88f * dark));
        // Light behind where they will be, turning slowly.
        Draw.picture(Draw.GLOW, W / 2f - 210, -10, 420, 250, growing.side == 0 ? 0x68A045 : 0xF0A030, .3f * dark);
        petals(t, gone);
        if (t < 8) Draw.picture(Draw.GLOW, growing.x - 20 - t * 14, growing.y - 20 - t * 12, 40 + t * 28, 40 + t * 24, 0xFFF1C4, 1 - t / 8);
        Draw.titleFit(u.label, W / 2f, 26, 380, 2, Draw.TALLOW, dark, (t - 4) / 14);
        Draw.fittedCentered(itself(u) ? "" : u.kind.text, W / 2f, 60, 380, 1, dark > .1f ? Draw.mix(Draw.SOOT, Draw.ASH, dark) : 0);
        int n = l.size(), cols = n > 4 ? 3 : n, rows = (n + cols - 1) / cols;
        float cell = Math.min(cols == 1 ? 240 : 190, 408f / cols), high = rows > 1 ? 70 : 120, top = 78 + (rows > 1 ? 0 : 8);
        for (int i = 0; i < n; i++) {
            float a = t - 6 - i * EACH;
            if (a <= 0) continue;
            Thing x = l.get(i);
            int in = Math.min(cols, n - i / cols * cols);
            float cx = W / 2f + (i % cols - (in - 1) / 2f) * cell, y = top + i / cols * high, f = Math.min(1, a / 8), e = 1 - (1 - f) * (1 - f) * (1 - f);
            // It overshoots, and settles.
            float size = (rows > 1 ? 32 : x.tool() ? 64 : 48) * (a < 8 ? .3f + .85f * e : 1.15f - .15f * Math.min(1, (a - 8) / 3)), ix = growing.x + (cx - growing.x) * e, iy = growing.y + (y + (rows > 1 ? 14 : 28) - growing.y) * e - (float) Math.sin(f * Math.PI) * 22;
            if (gone < 1) size *= gone;
            Draw.picture(Draw.GLOW, ix - size * 1.2, iy - size * 1.2, size * 2.4, size * 2.4, x.color, (a < 8 ? .7f : .34f + .3f * Math.max(0, 1 - (a - 8) / 8)) * gone);
            if (a >= 11 && gone == 1) size = x.tool() ? size : Icons.within(size, scale());
            x.draw(ix - size / 2, iy - size / 2, size, 1);
            float said = Draw.clamp((a - 7) / 4, 0, 1) * gone;
            if (said <= .05f) continue;
            float ty = y + (rows > 1 ? 33 : 60), wide = cell - (rows > 1 ? 6 : 14);
            // What is the only thing in there has already been named, in letters as large as it is.
            if (x.tool() || n == 1) ty -= 9;
            else Draw.centered(x.name, cx, ty, Draw.fit(x.name, wide, 1.0f), x.color, said);
            List<String> lines = Draw.wrap(x.text, wide, rows > 1 ? .75f : .9f);
            if (x.tool()) {
                Draw.centered("Attack: " + x.hands[0], cx, ty + 36, Draw.fit("Attack: " + x.hands[0], 390, .8f), Draw.ASH, said);
                Draw.centered("Use: " + x.hands[1], cx, ty + 46, Draw.fit("Use: " + x.hands[1], 390, .8f), Draw.ASH, said);
            }
            for (int j = 0; j < lines.size(); j++) Draw.centered(lines.get(j), cx, ty + 11 + j * (rows > 1 ? 7.4f : 9.5f), rows > 1 ? .75f : .9f, Draw.TALLOW, said * .9f);
        }
        if (t > 14 + n * EACH && closing < 0) {
            String s = u.kind == Kind.TOOL || u.kind == Kind.SKILLS ? "It is waiting at \"Who is on shift?\"" : "Click to go on";
            Draw.centered(s, W / 2f, 222, 1, Draw.ASH, .6f + .4f * (float) Math.sin(age() * .15f));
        }
    }

    /** What it was wrapped in. */
    private void petals(float t, float gone) {
        if (t > 46) return;
        int[] cols = growing.u.kind == Kind.GRAFTS ? new int[] {0xC94A38, 0xE8745A, 0xFFAB86} : growing.u.kind == Kind.PROPERTY ? new int[] {0xB48A50, 0xEAD09A, 0xC94A38} : new int[] {0x43793A, 0x9CC75A, 0xFBB03A};
        for (int i = 0; i < 44; i++) {
            double a = i * 2.399, v = 2.2 + i * 37 % 29 / 7.0, drag = (1 - Math.pow(.9, t)) / .1;
            double x = growing.x + Math.cos(a) * v * drag * 1.5, y = growing.y + Math.sin(a) * v * drag - 6 + t * t * .035;
            float size = 2 + i % 3;
            // Flat side, thin side, as they turn over.
            double w = size * (.35 + .65 * Math.abs(Math.sin(t * .3 + i)));
            Draw.rect(x - w / 2, y - size / 2, w, size, Draw.argb(cols[i % 3], Math.min(1, (46 - t) / 12) * gone));
        }
    }

    /** First everything at once, then away. */
    private void hurry() {
        if (growing == null || burst < 0 || closing >= 0) return;
        float all = 14 + Thing.in(growing.u).size() * EACH;
        if (age() - burst < all) {
            burst = age() - all;
            if (out < Thing.in(growing.u).size()) play("riftfall:chime", .8f, 1.3f);
            out = Thing.in(growing.u).size();
            return;
        }
        closing = age();
        play("riftfall:blink", .5f, 1);
    }

    @Override
    void clicked(float mx, float my, int button) {
        if (button == 0) hurry();
    }

    @Override
    void enter() {
        hurry();
    }

    @Override
    void back() {
        if (growing != null) hurry();
        else super.back();
    }
}
