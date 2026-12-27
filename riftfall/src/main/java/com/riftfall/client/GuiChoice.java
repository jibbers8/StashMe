package com.riftfall.client;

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
        ItemStack icon;
        String title, tag, cost;
        int color;
        boolean on;
        List<String> lines, tooltip;
        /** Null unless a patron makes this offer. A chord has both. */
        Patron patron, patron2;
        final Swing swing = new Swing();

        // Laid out. The plate is what the text sits on; the rest hangs above it.
        float x, y, w, h, plateY, scale;
        List<String> titleLines;
        final List<String> text = new ArrayList<String>();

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
        float gap = 8, w = Math.min(compact ? 134 : 128, (vw - 4 - gap * (perRow - 1)) / perRow), h = (BOTTOM - BEAM_Y - gap * (rows - 1)) / rows;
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

    /** Height above the title inside the plate. */
    private float head(Card c) {
        return compact ? 6 : c.patron == null ? 46 : 9;
    }

    private float textTop(Card c) {
        float y = head(c) + c.titleLines.size() * 10 + (c.tag.isEmpty() && !(compact && !c.cost.isEmpty()) ? 0 : 9);
        return compact ? Math.max(c.patron == null ? 27 : 31, y + 2) : y + 6;
    }

    /** Picks the largest text size at which the card's text fits. */
    private void flow(Card c) {
        float inner = c.w - 16, plate = c.y + c.h - c.plateY;
        c.titleLines = Draw.wrap(c.title, compact ? inner - 24 : inner, 1f);
        if (c.titleLines.size() > 2) c.titleLines = new ArrayList<String>(c.titleLines.subList(0, 2));
        float room = plate - textTop(c) - (compact || c.cost.isEmpty() ? 6 : 17);
        boolean cut = false;
        for (float k : TEXT_SCALES) {
            c.scale = k;
            c.text.clear();
            for (String l : c.lines) c.text.addAll(Draw.wrap(l, inner, k));
            cut = c.text.size() * 9.5f * k > room;
            if (!cut) break;
        }
        while (c.text.size() > 1 && c.text.size() * 9.5f * c.scale > room) c.text.remove(c.text.size() - 1);
        c.tooltip = null;
        if (cut) {
            c.tooltip = new ArrayList<String>();
            c.tooltip.add(c.title);
            c.tooltip.addAll(c.lines);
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

        int titleColor = c.on ? Draw.mix(c.color, Draw.TALLOW, .25f) : FAINT, tagColor = c.on ? Draw.mix(c.color, Draw.ASH, .5f) : FAINT;
        float ty = y + head(c);
        if (compact) {
            if (c.patron != null) Draw.bell(c.x + 19, y + 7, .4f, c.swing.angle, c.swing.clapper, c.patron, c.patron2, lit);
            else Draw.item(c.icon, c.x + 9, y + 9, 1f);
            for (int i = 0; i < c.titleLines.size(); i++, ty += 10) Draw.text(c.titleLines.get(i), c.x + 34, ty, titleColor);
            if (!c.tag.isEmpty()) Draw.text(c.tag, c.x + 34, ty, .75f, tagColor, 1f);
            Draw.right(c.cost, c.x + c.w - 9, ty - 1, Draw.fit(c.cost, 48, .9f), c.on ? Draw.BRASS : Draw.ASH);
        } else {
            if (c.patron == null) Draw.item(c.icon, cx - 16, y + 9, 2f);
            for (int i = 0; i < c.titleLines.size(); i++, ty += 10) Draw.centered(c.titleLines.get(i), cx, ty, 1f, titleColor, 1f);
            if (!c.tag.isEmpty()) Draw.centered(c.tag, cx, ty, .8f, tagColor, 1f);
        }
        ty = y + textTop(c);
        for (int i = 0; i < c.text.size(); i++) Draw.text(c.text.get(i), c.x + 8, ty + i * 9.5f * c.scale, c.scale, c.on ? Draw.TALLOW : FAINT, 1f);
        if (!compact && !c.cost.isEmpty()) Draw.fittedCentered(c.cost, cx, y + h - 14, c.w - 30, 1f, c.on ? Draw.BRASS : Draw.ASH);
        if (index < 9) Draw.text(Integer.toString(index + 1), c.x + c.w - 10, y + 5, .7f, lit ? Draw.BRASS : Draw.ASH, 1f);
        GlStateManager.popMatrix();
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
