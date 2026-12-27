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
import java.util.List;

import org.lwjgl.input.Keyboard;

/**
 * Any decision the server puts to the player. Offers hang from an oak headstock: a boon as its patron's bell with the
 * inscription underneath, anything else as a plate on two ropes.
 */
final class GuiChoice extends RiftScreen {
    private static final float[] TEXT_SCALES = {1f, .9f, .8f, .7f, .6f, .5f};
    /** Size of the notes along the bottom of a card, and how far apart they sit. */
    private static final float NOTE = .75f, NOTE_LINE = 8.5f;
    private static final int BEAM_Y = 34, BOTTOM = 208;
    /** Ticks a struck bell keeps the screen open after the server has closed it. */
    private static final float RING_OUT = 9;

    /** A bell and the clapper inside it. Angles are in radians from straight down. */
    private static final class Swing {
        float angle, speed, clapper, clapperSpeed;

        void tick(float dt, boolean held) {
            while (dt > 0) {
                float d = Math.min(.25f, dt);
                dt -= d;
                // While the hand is on it a bell is kept moving, or it would have stopped before the text is read.
                if (held && Math.abs(angle) < .02f && Math.abs(speed) < .035f) speed = speed < 0 ? -.035f : .035f;
                speed += (-.08f * (float) Math.sin(angle) - (held ? .012f : .06f) * speed) * d;
                angle += speed * d;
                clapperSpeed += (-.045f * (float) Math.sin(clapper) - .03f * clapperSpeed) * d;
                clapper += clapperSpeed * d;
                float gap = clapper - angle;
                if (Math.abs(gap) > .35f) {
                    clapper = angle + Math.signum(gap) * .35f;
                    clapperSpeed = speed - (clapperSpeed - speed) * .3f;
                }
            }
        }

        void push(float by) {
            speed += speed < 0 ? -by : by;
        }
    }

    private static final class Card {
        /** Only a weapon is shown as itself. Anything else names a picture. */
        ItemStack icon;
        String title, tag, cost, picture;
        int color, level, levels;
        boolean on;
        List<String> lines, tooltip;
        /** Null unless a patron makes this offer. A chord has both. */
        Patron patron, patron2;
        /** What it would do for this build: at most two lines, each with its colour. */
        final List<String> notes = new ArrayList<String>();
        final List<Integer> noteColors = new ArrayList<Integer>();
        final Swing swing = new Swing();

        // Laid out. The plate is what the text sits on; the rest hangs above it.
        float x, y, w, h, plateY, scale;
        List<String> titleLines;
        Rich text;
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
            patron = patron(t.getString("patron"));
            patron2 = patron == null ? null : patron(t.getString("patron2"));
            picture = t.getString("ico");
            level = t.getInteger("lvl");
            levels = t.getInteger("max");
            Boon chord = Boons.get(t.getString("opens"));
            if (chord != null) note("Opens a chord: " + chord.name, chord.rarity.color);
            List<String> with = ClientState.strings(t, "with");
            if (!with.isEmpty()) note("Goes with " + with.get(0) + (with.size() > 1 ? " and " + (with.size() - 1) + " more" : ""), Draw.VERDIGRIS_LIGHT);
            else if (t.hasKey("missing")) note("Waiting for " + t.getString("missing"), Draw.ASH);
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

        void ring(float volume) {
            if (patron == null) {
                Draw.ring("rope", volume, 1f);
                return;
            }
            Draw.ring("bell", volume, patron.pitch);
            if (patron2 != null) Draw.ring("bell", volume, patron2.pitch);
        }
    }

    private final int id, color;
    private final String title, sub;
    private final boolean closable;
    private final List<Card> cards, footer;
    private boolean compact;
    private float beamLeft, beamWidth;
    /** Set after picking, until the server answers or it is clear that it will not. */
    private float waitUntil = -1;
    private float closeAt = -1, lastRing = -10;
    private boolean struck;
    private int hovered = -1;

    GuiChoice(NBTTagCompound t) {
        super(420, 236, false);
        id = t.getInteger("id");
        title = t.getString("title");
        sub = t.getString("sub");
        color = t.getInteger("color") & 0xFFFFFF;
        closable = t.getBoolean("closable");
        cards = read(t.getTagList("cards", 10));
        footer = read(t.getTagList("footer", 10));
        for (int i = 0; i < cards.size(); i++) cards.get(i).swing.speed = (i % 2 == 0 ? 1 : -1) * (.02f + .006f * i);
    }

    private static List<Card> read(NBTTagList l) {
        List<Card> out = new ArrayList<Card>();
        for (int i = 0; i < l.tagCount(); i++) out.add(new Card(l.getCompoundTagAt(i)));
        return out;
    }

    /** The server is done with this choice. */
    void finish() {
        if (struck) closeAt = age() + RING_OUT;
        else mc.displayGuiScreen(null);
    }

    @Override
    void layout() {
        int n = cards.size();
        compact = n > 4;
        int perRow = compact ? (n + 1) / 2 : Math.max(1, n), rows = compact ? 2 : 1;
        float gap = 8, w = Math.min(compact ? 134 : 128, (vw - 4 - gap * (perRow - 1)) / perRow), bottom = compact && footer.isEmpty() ? vh - 2 : BOTTOM, h = (bottom - BEAM_Y - gap * (rows - 1)) / rows;
        beamWidth = Math.min(vw, perRow * w + (perRow - 1) * gap + 24);
        beamLeft = (vw - beamWidth) / 2;
        for (int i = 0; i < n; i++) {
            int row = i / perRow, inRow = Math.min(perRow, n - row * perRow);
            float left = (vw - inRow * w - (inRow - 1) * gap) / 2;
            Card c = cards.get(i);
            c.x = left + (i % perRow) * (w + gap);
            c.y = BEAM_Y + row * (h + gap);
            c.w = w;
            c.h = h;
            c.plateY = c.y + (compact ? 14 : c.patron == null ? 26 : 74);
            flow(c);
        }

        int f = footer.size();
        float fw = f == 0 ? 0 : Math.min(130, (vw - 12 - 6f * (f - 1)) / f), x = (vw - f * fw - 6 * (f - 1)) / 2;
        for (int i = 0; i < f; i++) {
            final int index = n + i;
            Card c = footer.get(i);
            String label = (index < 9 ? index + 1 + ". " : "") + c.title + (c.cost.isEmpty() ? "" : "  (" + c.cost + ")");
            Btn b = new Btn(x + i * (fw + 6), 215, fw, 18, label, Draw.BRASS) {
                @Override
                void press() {
                    pick(index);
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
    }

    /** Beside a bell or on a small card the picture goes next to the name. A tall plate has room for it on top. */
    private boolean beside(Card c) {
        return compact || c.patron != null;
    }

    /** Height above the title inside the plate. */
    private float head(Card c) {
        return beside(c) ? 8 : c.art + 15;
    }

    private float titleHeight(Card c) {
        return c.titleLines.size() * 10 + (c.tag.isEmpty() ? 0 : 9) + (c.levels > 1 && !compact ? 7 : 0);
    }

    private float textTop(Card c) {
        float y = head(c) + titleHeight(c);
        return beside(c) ? Math.max(8 + c.art, y) + 5 : y + 6;
    }

    /** Picks the largest text size at which the card's text fits. */
    private void flow(Card c) {
        float scale = s * Math.max(1, Math.round((float) mc.displayWidth / width));
        c.art = Icons.snap(compact ? 24 : c.patron != null ? 28 : 48, scale);
        float inner = c.w - 16, plate = c.y + c.h - c.plateY, price = compact && !c.cost.isEmpty() ? 29 : 0;
        float line = beside(c) ? inner - c.art - 5 - price : inner;
        // One long word is made smaller rather than broken in two.
        c.titleScale = 1;
        for (String word : c.title.split(" ")) c.titleScale = Math.min(c.titleScale, Draw.fit(word, line, 1f));
        // Where height is short, a name that nearly fits on one line does.
        if (compact) c.titleScale = Math.min(c.titleScale, Math.max(Draw.fit(c.title, line, 1f), .85f));
        c.titleLines = Draw.wrap(c.title, line + .5f, c.titleScale);
        if (c.titleLines.size() > 2) c.titleLines = new ArrayList<String>(c.titleLines.subList(0, 2));
        c.notesShown = compact ? Math.min(1, c.notes.size()) : c.notes.size();
        float room = plate - textTop(c) - (compact || c.cost.isEmpty() ? 6 : 19) - (c.notesShown == 0 ? 0 : c.notesShown * NOTE_LINE + 3);
        boolean cut = false;
        for (float k : TEXT_SCALES) {
            c.scale = k;
            c.text = new Rich(c.lines, inner, k);
            cut = c.text.height(k) > room;
            if (!cut) break;
        }
        c.textLines = Math.max(1, Math.min(c.text.lines(), (int) (room / (Rich.LINE * c.scale))));
        c.tooltip = null;
        if (cut || c.scale < .7f || c.notesShown < c.notes.size()) {
            c.tooltip = new ArrayList<String>();
            c.tooltip.add(c.title);
            c.tooltip.addAll(c.lines);
            c.tooltip.addAll(c.notes);
        }
    }

    @Override
    void paint(float mx, float my) {
        float in = Math.min(1, age() / 5);
        Draw.titleFit(title, vw / 2f, 1, vw - 12, 1.15f, color, in);
        Draw.fittedCentered(sub, vw / 2f, 22, vw - 16, 1f, Draw.ASH);

        if (struck && closeAt < 0 && age() > waitUntil) struck = false;
        int over = -1;
        for (int i = 0; i < cards.size(); i++) if (cards.get(i).over(mx, my)) over = i;
        if (over != hovered && over >= 0 && !struck && cards.get(over).on) {
            Card c = cards.get(over);
            c.swing.push(.07f);
            // Sweeping the mouse along the row should be a peal, not a racket.
            if (age() - lastRing > 3) {
                c.ring(.35f);
                lastRing = age();
            }
        }
        hovered = over;
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            c.swing.tick(step, i == over && c.on);
            paintCard(c, i, i == over && c.on);
        }
        // Drawn last, so that crowns and ropes disappear behind the wood.
        float k = compact ? .5f : .75f;
        for (int row = 0; row < (compact ? 2 : 1); row++) if (!cards.isEmpty()) Draw.beam(beamLeft, BEAM_Y + row * (cards.get(0).h + 8), beamWidth, k);
        if (over >= 0 && cards.get(over).tooltip != null) tip(cards.get(over).tooltip, cards.get(over).color);
    }

    private void paintCard(Card c, int index, boolean lit) {
        float cx = c.x + c.w / 2, beam = c.y + (compact ? 8 : 12), y = c.plateY, sway = 0, h = c.y + c.h - c.plateY;
        boolean onRopes = compact || c.patron == null;
        if (onRopes) {
            float drop = y + 5 - beam;
            sway = Draw.clamp(c.swing.angle * drop * .6f, -4, 4);
            rope(c.x + 14, beam, drop, sway);
            rope(c.x + c.w - 14, beam, drop, sway);
        } else Draw.bell(cx, beam, 1f, c.swing.angle, c.swing.clapper, c.patron, c.patron2, lit);

        GlStateManager.pushMatrix();
        GlStateManager.translate(sway, 0, 0);
        if (c.on) Draw.plate(c.x, y, c.w, h, lit);
        else Draw.plateOff(c.x, y, c.w, h);

        int titleColor = c.on ? Draw.mix(c.color, Draw.TALLOW, .25f) : 0x8C8E82, tagColor = c.on ? Draw.mix(c.color, Draw.ASH, .5f) : FAINT;
        boolean beside = beside(c);
        float ty = y + head(c), tx = c.x + 8 + c.art + 5, wide = c.w - 16 - c.art - 5;
        picture(c, beside ? c.x + 8 : cx - c.art / 2, y + (beside ? 8 : 10));
        // A short name next to the picture sits level with its middle.
        if (beside) ty += Math.max(0, (c.art - titleHeight(c)) / 2);
        for (int i = 0; i < c.titleLines.size(); i++, ty += 10) {
            if (beside) Draw.text(c.titleLines.get(i), tx, ty, c.titleScale, titleColor, 1f);
            else Draw.centered(c.titleLines.get(i), cx, ty, c.titleScale, titleColor, 1f);
        }
        if (!c.tag.isEmpty()) {
            if (beside) Draw.fitted(c.tag, tx, ty, compact && c.levels > 1 ? wide - c.levels * 7 - 2 : wide, .75f, tagColor);
            else Draw.fittedCentered(c.tag, cx, ty, c.w - 16, .8f, tagColor);
            ty += 9;
        }
        if (c.levels > 1) Draw.levels(compact ? c.x + c.w - 9 - c.levels * 7 : beside ? tx : cx - c.levels * 3.5f, compact ? ty - 8 : ty, c.level - 1, c.on ? c.level : 0, c.levels);
        ty = y + textTop(c);
        Draw.rect(c.x + 8, ty - 3, c.w - 16, 1, Draw.argb(Draw.BRONZE_DARK, .8f));
        c.text.draw(c.x + 8, ty, c.scale, c.on ? Draw.TALLOW : 0x8C8E82, !c.on, c.textLines);

        boolean priced = !c.cost.isEmpty();
        float ny = y + h - (priced && !compact ? 19 : 6) - c.notesShown * NOTE_LINE;
        for (int i = 0; i < c.notesShown; i++, ny += NOTE_LINE) Draw.fitted(c.notes.get(i), c.x + 8, ny, c.w - 16, NOTE, c.on ? c.noteColors.get(i) : FAINT);
        int costColor = c.on ? Draw.BRASS : c.cost.endsWith(" gold") ? 0xB06A5C : Draw.ASH;
        if (priced && compact) {
            float cw = c.cost.endsWith(" gold") ? Draw.width(c.cost.substring(0, c.cost.length() - 5), .9f) + 11 : Draw.width(c.cost, .9f);
            Draw.cost(c.cost, c.x + c.w - 9 - cw / 2, y + 9, .9f, costColor);
        }
        else if (priced) {
            Draw.rect(c.x + 8, y + h - 18, c.w - 16, 1, Draw.argb(Draw.BRONZE_DARK, .8f));
            Draw.cost(c.cost, cx, y + h - 14, 1f, costColor);
        }
        if (index < 9) Draw.text(Integer.toString(index + 1), compact ? c.x + 6 : c.x + c.w - 10, y + 5, .7f, lit ? Draw.BRASS : Draw.ASH, 1f);
        GlStateManager.popMatrix();
    }

    private static void picture(Card c, float x, float y) {
        if (!c.picture.isEmpty()) Icons.named(c.picture, x, y, c.art, c.on ? 0xFFFFFF : 0x6A6E68, 1f);
        else if (c.icon != null) Draw.item(c.icon, x, y, c.art / 16);
        else if (c.patron != null) Draw.crest(c.patron, x, y, c.art, c.patron.color, 1f);
    }

    private static void rope(float x, float y, float h, float sway) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate((float) -Math.toDegrees(Math.atan2(sway, h)), 0f, 0f, 1f);
        Draw.rope(0, 0, h);
        GlStateManager.popMatrix();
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
            struck = true;
            cards.get(i).swing.push(.22f);
            cards.get(i).ring(1f);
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

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            if (closeAt >= 0) mc.displayGuiScreen(null);
            if (closeAt >= 0 || !closable) return;
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("id", id);
            Net.toServer(Net.DISMISS, t);
            mc.displayGuiScreen(null);
            return;
        }
        int i = typed - '1';
        if (i >= 0 && i < Math.min(9, cards.size() + footer.size()) && !guarded()) pick(i);
    }
}
