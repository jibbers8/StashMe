package com.riftfall.client;

import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.Patron;
import com.riftfall.net.Net;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.lwjgl.input.Keyboard;

/**
 * Any decision the server puts to the player, held out from a pipe that has begun to grow. A graft comes as a cutting: its system's own bloom
 * on a stem, with the graft in the middle of it and a label underneath. Anything else is a sign on two roots. What the hand is on opens and
 * leans in; what is taken is snipped off.
 */
final class GuiChoice extends RiftScreen {
    private static final float[] TEXT_SCALES = {1f, .9f, .8f, .7f, .6f, .5f};
    /** What has to be on an enemy before a graft that works on it does anything. */
    private static final List<String> ELEMENTS = Arrays.asList("Burn", "Chill", "lightning", "Bleed", "Hex");
    /** Size of the notes along the bottom of a card, and how far apart they sit. */
    private static final float NOTE = .8f, NOTE_LINE = 9f;
    private static final int PIPE_Y = 34, BOTTOM = 208;
    /** Ticks the cutting has to fall once the server has closed the choice. */
    private static final float SNIPPED = 9;

    private static final class Card {
        /** Only a weapon is shown as itself. Anything else names a picture. */
        ItemStack icon;
        String title, tag, cost, picture;
        int color, level, levels;
        boolean on, idle;
        List<String> lines, story, tooltip;
        /** Null unless a system makes this offer. A hybrid has both. */
        Patron patron, patron2;
        /** What it would do for this build: at most two lines, each with its colour. */
        final List<String> notes = new ArrayList<String>();
        final List<Integer> noteColors = new ArrayList<Integer>();
        /** Swinging on its stem, and how far awake it is. */
        float angle, speed, wake;

        // Laid out. The plate is what the text sits on; the rest is above it.
        float x, y, w, h, plateY, scale;
        /** Its tag has been left out, and whether its story has. */
        boolean bare, untold;
        List<String> titleLines;
        Rich text, tale, terms;
        int textLines, notesShown;
        float art, titleScale;

        Card(NBTTagCompound t) {
            if (t.hasKey("icon", 10)) icon = ItemStack.loadItemStackFromNBT(t.getCompoundTag("icon"));
            title = t.getString("title");
            tag = t.getString("tag");
            cost = t.getString("cost");
            color = t.getInteger("color") & 0xFFFFFF;
            on = t.getBoolean("on");
            lines = ClientState.strings(t, "lines");
            String s = t.getString("story");
            story = s.isEmpty() ? null : Arrays.asList(s);
            patron = patron(t.getString("patron"));
            patron2 = patron == null ? null : patron(t.getString("patron2"));
            picture = t.getString("ico");
            level = t.getInteger("lvl");
            levels = t.getInteger("max");
            Boon hybrid = Boons.get(t.getString("opens"));
            if (hybrid != null) note("Opens a hybrid: " + hybrid.name, hybrid.rarity.color);
            List<String> with = ClientState.strings(t, "with");
            if (!with.isEmpty()) note("Goes with " + with.get(0) + (with.size() > 1 ? " and " + (with.size() - 1) + " more" : ""), Draw.VERDIGRIS_LIGHT);
            else if (t.hasKey("missing")) {
                String m = t.getString("missing");
                // Without the one thing it works on it is a dead card. Anything else only makes it better.
                idle = ELEMENTS.contains(m);
                note(idle ? "Does nothing yet: you have no " + m : "Works best with " + m, idle ? 0xE8A878 : Draw.ASH);
            }
            if (t.hasKey("swap")) {
                notes.add(0, t.getString("swap"));
                noteColors.add(0, 0xE8A878);
            }
        }

        private void note(String s, int color) {
            notes.add(s);
            noteColors.add(color);
        }

        private static Patron patron(String name) {
            for (Patron p : Patron.values()) if (p.name().equals(name)) return p;
            return null;
        }

        boolean over(float mx, float my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }

        void say(float volume) {
            if (patron == null) {
                Draw.sound("stem", volume, 1f);
                return;
            }
            Draw.sound("chime", volume, patron.pitch);
            if (patron2 != null) Draw.sound("chime", volume, patron2.pitch);
        }

        void tick(float dt, boolean held) {
            // A hybrid is half awake before anybody touches it.
            wake += ((held ? 1 : patron2 != null ? .45f : 0) - wake) * Math.min(1, dt * .4f);
            while (dt > 0) {
                float d = Math.min(.25f, dt);
                dt -= d;
                // Never quite still: it is holding on to something that would rather be let go of.
                if (Math.abs(angle) < .02f && Math.abs(speed) < .012f) speed = speed < 0 ? -.012f : .012f;
                speed += (-.08f * (float) Math.sin(angle) - (held ? .03f : .05f) * speed) * d;
                angle += speed * d;
            }
        }
    }

    private final int id, color;
    private final String title, sub, shut;
    private final boolean closable;
    private final List<Card> cards, footer;
    private boolean compact;
    private float pipeLeft, pipeWidth;
    /** Set after picking, until the server answers or it is clear that it will not. */
    private float waitUntil = -1;
    private float closeAt = -1, lastSaid = -10, cutAt;
    /** Set until a hybrid among a few cards has been heard. */
    private boolean crossed;
    private int taken = -1, hovered = -1;
    /** What the arrow keys are on, footer after cards, until the mouse moves. */
    private int aim = -1;
    private float lastX = -999, lastY;
    /** Since when it has been resting on one card. A page opens under the hand, which does not mean that anything has been asked. */
    private float restedAt;
    private boolean asked;

    GuiChoice(NBTTagCompound t) {
        super(420, 236, false);
        id = t.getInteger("id");
        title = t.getString("title");
        sub = t.getString("sub");
        color = t.getInteger("color") & 0xFFFFFF;
        closable = t.getBoolean("closable");
        shut = t.getString("shut").isEmpty() ? "Leave it" : t.getString("shut");
        cards = read(t.getTagList("cards", 10));
        footer = read(t.getTagList("footer", 10));
        for (int i = 0; i < cards.size(); i++) cards.get(i).speed = (i % 2 == 0 ? 1 : -1) * (.02f + .006f * i);
        for (Card c : cards) crossed |= c.patron2 != null && cards.size() <= 4;
    }

    private static List<Card> read(NBTTagList l) {
        List<Card> out = new ArrayList<Card>();
        for (int i = 0; i < l.tagCount(); i++) out.add(new Card(l.getCompoundTagAt(i)));
        return out;
    }

    /** The server is done with this choice. */
    void finish() {
        if (taken >= 0) closeAt = age() + SNIPPED;
        else mc.displayGuiScreen(null);
    }

    @Override
    void layout() {
        int n = cards.size();
        compact = n > 4;
        int perRow = compact ? (n + 1) / 2 : Math.max(1, n), rows = compact ? 2 : 1;
        float gap = 8, w = Math.min(compact ? 134 : 128, (vw - 4 - gap * (perRow - 1)) / perRow), bottom = compact && footer.isEmpty() ? vh - 2 : BOTTOM, h = (bottom - PIPE_Y - gap * (rows - 1)) / rows;
        pipeWidth = 0;
        for (int row = 0; row * perRow < n; row++) {
            List<Card> in = cards.subList(row * perRow, Math.min(n, (row + 1) * perRow));
            float[] wide = widths(in, w, gap);
            float all = (in.size() - 1) * gap;
            for (float f : wide) all += f;
            pipeWidth = Math.max(pipeWidth, Math.min(vw, all + 24));
            float x = (vw - all) / 2;
            for (int i = 0; i < in.size(); i++) {
                Card c = in.get(i);
                c.x = x;
                c.y = PIPE_Y + row * (h + gap);
                c.w = wide[i];
                c.h = h;
                c.plateY = c.y + (compact ? 11 : c.patron == null ? 26 : 74);
                flow(c);
                x += wide[i] + gap;
            }
        }
        pipeLeft = (vw - pipeWidth) / 2;

        int f = footer.size();
        float fw = f == 0 ? 0 : Math.min(130, (vw - 12 - 6f * (f - 1)) / f), x = (vw - f * fw - 6 * (f - 1)) / 2;
        for (int i = 0; i < f; i++) {
            final int index = n + i;
            final Card c = footer.get(i);
            Btn b = new Btn(x + i * (fw + 6), 215, fw, 18, (index < 9 ? index + 1 + ". " : "") + c.title, Draw.BRASS) {
                @Override
                void press() {
                    pick(index);
                }

                @Override
                void draw(boolean hover) {
                    back();
                    float price = c.cost.isEmpty() ? 0 : Draw.isPrice(c.cost) ? Draw.width(c.cost.substring(0, c.cost.indexOf(' ')), 1) + 18 : Draw.width(c.cost, 1) + 6;
                    float k = Draw.fit(label, w - 10 - price, 1), all = Draw.width(label, k) + price, left = x + (w - all) / 2;
                    int ink = enabled ? Draw.mix(Draw.TALLOW, Draw.BRASS, wake) : FAINT;
                    Draw.text(label, left, y + 9 - 4 * k, k, ink, 1);
                    if (price > 0) Draw.cost(c.cost, left + all - price / 2 + 3, y + 5, 1, enabled ? Draw.BRASS : FAINT);
                    eye(x + w - 7, y + 1);
                }
            };
            b.enabled = c.on;
            if (!c.lines.isEmpty()) {
                b.tip = new ArrayList<String>();
                b.tip.add(c.title);
                b.tip.addAll(c.lines);
            }
            btns.add(b);
        }
        if (!closable) return;
        float cap = Draw.keyWidth("Esc"), all = cap + Draw.width(shut, 1) + 6;
        btns.add(new Btn(vw - all - 4, 2, all + 2, 15, shut, Draw.BRASS) {
            @Override
            void press() {
                leave();
            }

            @Override
            void draw(boolean hover) {
                Draw.text(label, x + 1, y + 4, 1, Draw.mix(Draw.ASH, Draw.TALLOW, wake), 1);
                Draw.key("Esc", x + w - Draw.keyWidth("Esc") - 1, y + 1);
            }
        });
    }

    /** Whatever is on offer is still there afterwards. */
    private void leave() {
        if (closeAt >= 0) mc.displayGuiScreen(null);
        if (closeAt >= 0 || !closable) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("id", id);
        Net.toServer(Net.DISMISS, t);
        mc.displayGuiScreen(null);
    }

    /** On a full wall of small cards, the ones with more to say get more of the row, so that nothing has to be written small. */
    private float[] widths(List<Card> row, float even, float gap) {
        float[] out = new float[row.size()];
        Arrays.fill(out, even);
        if (!compact) return out;
        float room = Math.min(vw - 4 - gap * (row.size() - 1), row.size() * 176), least = 108, sum = 0;
        float[] need = new float[row.size()];
        for (int i = 0; i < need.length; i++) {
            for (String s : row.get(i).lines) need[i] += Draw.width(s, 1) + 20;
            sum += need[i] = Math.max(1, need[i]);
        }
        for (int i = 0; i < out.length; i++) out[i] = least + (room - least * out.length) * need[i] / sum;
        return out;
    }

    /** Height above the title inside the plate. On a small card the picture goes next to the name; a cutting has it in the flower. */
    private float head(Card c) {
        return compact ? 8 : c.patron != null ? 11 : c.art + 15;
    }

    private static boolean tagless(Card c) {
        return c.bare || c.tag.isEmpty();
    }

    private float titleHeight(Card c) {
        return c.titleLines.size() * 10 + (tagless(c) ? 0 : 9) + (c.levels > 1 && !compact ? 9 : 0);
    }

    private float textTop(Card c) {
        float y = head(c) + titleHeight(c);
        return compact ? Math.max(8 + c.art, y) + 5 : y + 6;
    }

    /** The largest text at which these lines fit, or the smallest there is and false. */
    private static boolean fill(Card c, List<String> lines, float inner, float room) {
        for (float k : TEXT_SCALES) {
            c.scale = k;
            c.text = new Rich(lines, inner, k);
            if (c.text.height(k) <= room) return true;
        }
        return false;
    }

    /** Lays out what is on a card. */
    private void flow(Card c) {
        c.art = Icons.snap(!compact && c.patron == null ? 48 : 24, scale());
        float inner = c.w - 16, plate = c.y + c.h - c.plateY, price = compact && !c.cost.isEmpty() ? 29 : 0;
        float line = compact ? inner - c.art - 5 - price : inner;
        // One long word is made smaller rather than broken in two.
        c.titleScale = 1;
        for (String word : c.title.split(" ")) c.titleScale = Math.min(c.titleScale, Draw.fit(word, line, 1f));
        // Where height is short, a name that nearly fits on one line does.
        if (compact) c.titleScale = Math.min(c.titleScale, Math.max(Draw.fit(c.title, line, 1f), .85f));
        c.titleLines = Draw.wrap(c.title, line + .5f, c.titleScale);
        // The last word of a long name is what it is.
        while (c.titleLines.size() > 2 && c.titleScale > .65f) c.titleLines = Draw.wrap(c.title, line + .5f, c.titleScale -= .05f);
        if (c.titleLines.size() > 2) c.titleLines = new ArrayList<String>(c.titleLines.subList(0, 2));
        c.notesShown = compact ? Math.min(1, c.notes.size()) : c.notes.size();
        float under = (compact || c.cost.isEmpty() ? 6 : 19) + (c.notesShown == 0 ? 0 : c.notesShown * NOTE_LINE + 3);
        c.bare = false;
        float room = plate - textTop(c) - under;
        boolean cut = !fill(c, c.lines, inner, room);
        // Under a long name on a small card, what it does is worth more than what sort of thing it is.
        if (compact && c.titleLines.size() > 1 && c.levels <= 1 && !c.tag.isEmpty() && c.scale < .8f) {
            c.bare = true;
            room = plate - textTop(c) - under;
            cut = !fill(c, c.lines, inner, room);
        }
        // Rather than stop in the middle of a sentence, the longest of them is left for whoever asks. Never the first, which is what it is about.
        List<String> less = new ArrayList<String>(c.lines);
        while (less.size() > 1 && c.text.height(c.scale) > room) {
            int most = 1;
            for (int i = 2; i < less.size(); i++) if (less.get(i).length() > less.get(most).length()) most = i;
            less.remove(most);
            fill(c, less, inner, room);
        }
        c.textLines = Math.max(1, Math.min(c.text.lines(), (int) (room / (Rich.LINE * c.scale))));
        float left = room - c.text.height(c.scale) - 5;
        // The words it uses come first, if there is somewhere to put them. Who lost it comes last, and only if there is nothing better to do with the space.
        List<String> meaning = Terms.of(c.lines), brief = Terms.of(c.lines, true);
        c.terms = null;
        for (int n = meaning.size(); n > 0 && c.terms == null && !cut; n--) {
            Rich t = new Rich(brief.subList(0, n), inner, .8f);
            if (t.height(.8f) <= left) c.terms = t;
        }
        if (c.terms != null) left -= c.terms.height(.8f) + 5;
        c.tale = c.story == null || cut ? null : new Rich(c.story, inner, .8f);
        if (c.tale != null && c.tale.height(.8f) > left) c.tale = null;
        boolean told = c.tale != null || c.story == null;
        c.tooltip = null;
        c.untold = !told;
        // If all that is missing is who lost it, that goes under the heading and not over somebody else's card.
        if (cut || c.scale < .7f || c.notesShown < c.notes.size() || !meaning.isEmpty()) {
            c.tooltip = new ArrayList<String>();
            c.tooltip.add(c.title);
            c.tooltip.addAll(c.lines);
            c.tooltip.addAll(c.notes);
            c.tooltip.addAll(meaning);
            if (c.story != null) for (String s : c.story) c.tooltip.add("\u00a77" + s);
        }
    }

    @Override
    void paint(float mx, float my) {
        if (mx != lastX || my != lastY) {
            asked |= lastX != -999;
            aim = -1;
        }
        lastX = mx;
        lastY = my;
        float px = scale();
        if (crossed && age() > 5) {
            // Both of its systems at once, and something taking root.
            for (Card c : cards) if (c.patron2 != null) c.say(1);
            Draw.sound("grow", 1f, .8f);
            crossed = false;
        }
        Draw.titleFit(title, vw / 2f, 1, closable ? vw - 2 * (Draw.keyWidth("Esc") + Draw.width(shut, 1) + 18) : vw - 12, 1.15f, color == 0 ? Draw.TALLOW : color, Math.min(1, age() / 4), age() / 12);
        Card told = hovered < 0 || hovered >= cards.size() || !cards.get(hovered).untold || cards.get(hovered).tooltip != null ? null : cards.get(hovered);
        if (told == null) Draw.fittedCentered(sub, vw / 2f, 22, vw - 16, 1f, Draw.ASH);
        else Draw.fittedCentered(told.story.get(0), vw / 2f, 22, vw - 16, 1f, Draw.mix(told.color, Draw.TALLOW, .5f));

        if (taken >= 0 && closeAt < 0 && age() > waitUntil) taken = -1;
        int over = aim >= 0 && aim < cards.size() ? aim : -1;
        if (aim < 0) for (int i = 0; i < cards.size(); i++) if (cards.get(i).over(mx, my)) over = i;
        if (over != hovered && over >= 0 && taken < 0 && cards.get(over).on) {
            Card c = cards.get(over);
            c.speed += c.speed < 0 ? -.05f : .05f;
            // Sweeping the mouse along the row should be a tune, not a racket.
            if (age() - lastSaid > 3) {
                c.say(.35f);
                lastSaid = age();
            }
        }
        if (over != hovered) restedAt = age();
        hovered = over;
        float k = Math.max(1, Math.round(px * (compact ? .5f : .75f))) / px;
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            c.tick(step, (i == over || i == taken) && c.on);
            paintCard(c, i, k, over >= 0 && i != over && taken < 0);
        }
        // Drawn last, so that whatever hangs from it goes in behind.
        for (int row = 0; row < (compact ? 2 : 1); row++) if (!cards.isEmpty()) Draw.conduit(pipeLeft, PIPE_Y + row * (cards.get(0).h + 8), pipeWidth, k);
        if (over < 0 || cards.get(over).tooltip == null || !asked && aim < 0 || age() < restedAt + 7) return;
        Card c = cards.get(over);
        // Beside it, and never on what is being read.
        tip(c.tooltip, c.color, c.x + c.w / 2 < vw / 2f ? c.x + c.w - 4 : Math.max(-8, c.x - 200), c.y + 6);
    }

    private void paintCard(Card c, int index, float pipe, boolean passed) {
        boolean flower = !compact && c.patron != null, gone = index == taken;
        float cx = c.x + c.w / 2, from = c.y + 16 * pipe - 3, h = c.y + c.h - c.plateY, since = age() - cutAt;
        // Up out of the pipe one after another, down when it is wanted, and all the way down when it is taken.
        float rise = Draw.clamp((age() - index * 1.5f) / 6, 0, 1), drop = c.wake * 3 - (1 - rise) * (1 - rise) * 14 + (gone ? Math.max(0, since - 3) * Math.max(0, since - 3) * 2.2f : 0);
        float sway = Draw.clamp(c.angle * 26, -5, 5), y = c.plateY + drop;
        int sap = c.on ? c.patron == null ? 0xFBB03A : c.patron.color : 0;
        if (flower) {
            float cy = c.y + 47 + drop;
            if (gone && since > 1) Draw.stem(cx, from, cx + sway * 2, from + 8, sway, 4, 3, sap, 1);
            else Draw.stem(cx, from, cx + sway, cy, -sway * 1.5 - 2, 4, 3, sap, 1);
        } else {
            for (int side = -1; side <= 1; side += 2) {
                float at = cx + side * (c.w / 2 - 14);
                if (gone && since > 1) Draw.stem(at, from, at + sway, from + 5, side, 3, 2, sap, 1);
                else Draw.stem(at, from, at + sway * .5f, y + 4, side * 2 + sway * .4f, 3, 2, sap, 1);
            }
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.round(sway * .5f * scale()) / scale(), Math.round(drop * scale()) / scale(), 0);
        y = c.plateY;
        if (c.on) Draw.plate(c.x, y, c.w, h, c.wake);
        else Draw.plateOff(c.x, y, c.w, h);
        if (c.on && c.wake > .1f) Draw.runner(c.x + 1, y + 1, c.w - 2, h - 2, age() * .008f, 16, Draw.argb(0xFFF6D2, c.wake));

        int titleColor = c.on ? Draw.mix(c.color, Draw.TALLOW, .25f) : 0xA4A698, tagColor = c.on ? Draw.mix(c.color, Draw.ASH, .5f) : FAINT;
        float ty = y + head(c), tx = c.x + 8 + c.art + 5, wide = c.w - 16 - c.art - 5;
        if (flower) {
            float px = scale(), size = 64 * Math.max(1, Math.round(px)) / px;
            int open = !c.on || rise < 1 ? 0 : c.wake > .45f ? 2 : 1;
            Draw.bloom(c.patron, c.patron2, open, cx + sway * .5f, c.y + 49, size, !c.on ? 0x6A6E68 : c.idle ? 0xA8A89E : 0xFFFFFF, 1);
            if (open > 0) picture(c, cx + sway * .5f - c.art / 2, c.y + 49 - c.art / 2);
        } else picture(c, compact ? c.x + 8 : cx - c.art / 2, y + (compact ? 8 : 10));
        // A short name next to the picture sits level with its middle.
        if (compact) ty += Math.max(0, (c.art - titleHeight(c)) / 2);
        for (int i = 0; i < c.titleLines.size(); i++, ty += 10) {
            if (compact) Draw.text(c.titleLines.get(i), tx, ty, c.titleScale, titleColor, 1f);
            else Draw.centered(c.titleLines.get(i), cx, ty, c.titleScale, titleColor, 1f);
        }
        if (!tagless(c)) {
            if (compact) Draw.fitted(c.tag, tx, ty, c.levels > 1 ? wide - c.levels * 7 - 2 : wide, .8f, tagColor);
            else Draw.fittedCentered(c.tag, cx, ty, c.w - 16, .8f, tagColor);
            ty += 9;
        }
        if (c.levels > 1) Draw.levels(compact ? c.x + c.w - 9 - c.levels * 7 : cx - c.levels * 3.5f, compact ? ty - 8 : ty + 1, c.level - 1, c.on ? c.level : 0, c.levels);
        ty = y + textTop(c);
        Draw.rect(c.x + 8, ty - 3, c.w - 16, 1, Draw.argb(c.on ? Draw.mix(Draw.STONE, c.color, .35f) : Draw.STONE, .8f));
        float below = c.text.draw(c.x + 8, ty, c.scale, c.on ? Draw.TALLOW : 0xA4A698, !c.on, c.textLines);
        if (c.terms != null) below = c.terms.draw(c.x + 8, below + 5, .8f, c.on ? 0xB9B7A4 : 0xA4A698, !c.on, 9);
        if (c.tale != null) c.tale.draw(c.x + 8, below + 5, .8f, FAINT, true, 9);

        boolean priced = !c.cost.isEmpty(), money = Draw.isPrice(c.cost);
        float ny = y + h - (priced && !compact ? 19 : 6) - c.notesShown * NOTE_LINE;
        for (int i = 0; i < c.notesShown; i++, ny += NOTE_LINE) Draw.fitted(c.notes.get(i), c.x + 8, ny, c.w - 16, NOTE, c.on ? c.noteColors.get(i) : FAINT);
        int costColor = c.on ? Draw.BRASS : money ? 0xE88A74 : Draw.ASH;
        if (priced && compact) {
            float cw = money ? Draw.width(c.cost.substring(0, c.cost.indexOf(' ')), .9f) + 11 : Draw.width(c.cost, .9f);
            Draw.cost(c.cost, c.x + c.w - 9 - cw / 2, y + 9, .9f, costColor);
        } else if (priced) {
            Draw.rect(c.x + 8, y + h - 18, c.w - 16, 1, Draw.argb(Draw.STONE, .8f));
            Draw.cost(c.cost, cx, y + h - 14, 1f, costColor);
        }
        if (index < 9 && compact) Draw.text(Integer.toString(index + 1), c.x + 5, y + 4, .8f, Draw.mix(Draw.ASH, Draw.BRASS, c.wake), 1f);
        else if (index < 9) Draw.key(Integer.toString(index + 1), c.x + 5, y - 6);
        if (!flower && c.on && c.wake > .15f) {
            float px = scale(), size = 16 * Math.max(1, Math.round(px * .7f)) / px, ex = c.x + c.w - 10, ey = y + 1;
            Draw.eye(ex, ey, size, Draw.blinks(index) ? .2f : c.wake, aim >= 0 ? 0 : lastX - ex, aim >= 0 ? 0 : lastY - ey, false, 1);
        }
        // The rest step back.
        if (passed) Draw.rect(c.x + 1, y + 1, c.w - 2, h - 2, Draw.argb(Draw.SOOT, .3f));
        GlStateManager.popMatrix();
    }

    private static void picture(Card c, float x, float y) {
        if (!c.picture.isEmpty()) Icons.named(c.picture, x, y, c.art, !c.on ? 0x8E928A : c.idle ? 0xA8A89E : 0xFFFFFF, 1f);
        else if (c.icon != null) Draw.item(c.icon, x, y, c.art / 16);
        else if (c.patron != null) Draw.crest(c.patron, c.patron2, x, y, c.art, 1f);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return fighting();
    }

    @Override
    void clicked(float mx, float my, int button) {
        if (button != 0) return;
        for (int i = 0; i < cards.size(); i++) if (cards.get(i).over(mx, my)) pick(i);
    }

    private void pick(int i) {
        if (age() < waitUntil || closeAt >= 0) return;
        boolean card = i < cards.size();
        if (!(card ? cards.get(i) : footer.get(i - cards.size())).on) {
            Draw.click(.5f);
            return;
        }
        waitUntil = age() + 20;
        if (card) {
            taken = i;
            cutAt = age();
            Draw.sound("split", .35f, 1.7f);
            cards.get(i).say(1f);
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("id", id);
        t.setInteger("i", i);
        Net.toServer(Net.PICK, t);
    }

    @Override
    public void updateScreen() {
        if (closeAt >= 0 && age() >= closeAt) mc.displayGuiScreen(null);
    }

    /** Along the cards, then what is under them. */
    private void aim(int by) {
        int n = cards.size() + footer.size();
        for (int i = 1; i <= n; i++) {
            int k = ((aim < 0 ? by > 0 ? -1 : cards.size() : aim) + by * i + 2 * n) % n;
            if (!(k < cards.size() ? cards.get(k) : footer.get(k - cards.size())).on) continue;
            aim = k;
            focus(k < cards.size() ? -1 : k - cards.size());
            return;
        }
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            leave();
            return;
        }
        int row = compact ? (cards.size() + 1) / 2 : cards.size();
        if (code == Keyboard.KEY_LEFT) aim(-1);
        else if (code == Keyboard.KEY_RIGHT || code == Keyboard.KEY_TAB) aim(1);
        else if (code == Keyboard.KEY_DOWN) aim(aim < 0 ? 1 : aim < cards.size() ? Math.min(row, cards.size() + footer.size() - 1 - aim) : 0);
        else if (code == Keyboard.KEY_UP) aim(aim < 0 ? 1 : -Math.min(row, aim));
        else if ((code == Keyboard.KEY_RETURN || code == Keyboard.KEY_NUMPADENTER) && aim >= 0 && !guarded()) pick(aim);
        int i = typed - '1';
        if (i >= 0 && i < Math.min(9, cards.size() + footer.size()) && !guarded()) pick(i);
    }
}
