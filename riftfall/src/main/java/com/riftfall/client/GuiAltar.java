package com.riftfall.client;

import com.riftfall.client.stage.TradeHall;
import com.riftfall.core.Ability;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Stat;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.Arrays;

import org.lwjgl.input.Keyboard;

/** Who goes down. Six people, one of them in the light, and a button. */
final class GuiAltar extends Page {
    private static final float DESK = 144;
    private static final PlayerClass[] ALL = PlayerClass.values();
    private static final String[] HARD = {"Easy to pick up", "Takes a floor or two", "Takes practice"};

    private PlayerClass viewed = Menu.now.cls;
    private int hover = -1, open = Menu.now.open();
    private float hired = -100, copied = -100, turned;
    /** Asking twice covers a friend who has gone to make tea. */
    private boolean insist;

    GuiAltar() {
        this(null);
    }

    /** With somebody already in the light. */
    GuiAltar(PlayerClass who) {
        super(null, "Who is on shift?", Menu.inHub() ? "Title" : "Leave");
        if (who != null) viewed = who;
    }

    @Override
    void refreshed() {
        Menu m = Menu.now;
        int fresh = m.open() & ~open;
        open = m.open();
        if (fresh != 0) {
            hired = age();
            hall().hire(Integer.numberOfTrailingZeros(fresh));
            play("riftfall:grow", .8f, 1.2f);
        }
        if (m.inRun && !Curtain.isDown()) {
            mc.displayGuiScreen(null);
            return;
        }
        if (m.everyoneReady()) insist = false;
        rebuild();
    }

    private void view(PlayerClass c) {
        if (viewed == c) return;
        viewed = c;
        turned = age();
        insist = false;
        play("riftfall:blink", .7f, .9f + c.ordinal() * .06f);
        if (Menu.now.owned(c)) Flow.act("class", 0, 0, c.name());
        rebuild();
    }

    // ---- layout

    @Override
    void arrange() {
        final Menu m = Menu.now;
        Btn go;
        if (!m.owned(viewed)) {
            go = new Main(308, DESK + 6, 104, 29, "Take on", m.bronze < viewed.unlockCost ? "you have " + m.bronze + " of " + viewed.unlockCost : viewed.unlockCost + " seeds") {
                @Override
                void press() {
                    Flow.act("class", 0, 0, viewed.name());
                }
            };
            go.enabled = m.bronze >= viewed.unlockCost;
        } else if (!m.leader) {
            final boolean ready = m.you() != null && m.you().ready;
            go = new Main(308, DESK + 6, 104, 29, ready ? "Ready" : "Ready?", ready ? "click to change your mind" : "tell the others") {
                @Override
                void press() {
                    Flow.act("ready", ready ? 0 : 1, 0, "");
                }
            };
        } else {
            int w = Pact.totalHeat(m.pacts);
            go = new Main(308, DESK + 6, 104, 29, insist ? "Go anyway" : "Go down", insist ? "not everyone is ready" : m.anyoneBelow() ? "somebody is still down there" : m.party.size() > 1 && !m.everyoneReady() ? "somebody is not ready" : w > 0 ? w + (w == 1 ? " complaint, +" : " complaints, +") + w * 8 + "% seeds" : null) {
                @Override
                void press() {
                    descend();
                }
            };
            go.enabled = !m.anyoneBelow();
        }
        btns.add(go);
        String[] names = {"Seedling", "Complain", "Other ways", "Records"};
        String[] tips = {"Plant your seeds. What grows comes down with you.", "Ask for a worse shift, for more seeds.", "Today's shift, or one you name.", "What you have found, and how far you got."};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Btn b = new Btn(308 + i % 2 * 53, DESK + 40 + i / 2 * 17, 51, 15, names[i], Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    GuiScreen up = GuiAltar.this;
                    mc.displayGuiScreen(k == 0 ? new GuiSeedling(up) : k == 1 ? new GuiWeights(up) : k == 2 ? new GuiWays(up) : new GuiRecords(up));
                }
            };
            b.enabled = m.leader || i % 3 == 0;
            b.tip = Arrays.asList(names[i], b.enabled ? tips[i] : "Your party's leader decides this.");
            btns.add(b);
        }
        if (Flow.address != null) {
            btns.add(new Btn(378, DESK + 74, 34, 15, age() - copied < 30 ? "Copied" : "Copy", Draw.BRASS) {
                @Override
                void press() {
                    setClipboardString(Flow.address);
                    copied = age();
                    rebuild();
                }
            });
        } else if (m.hub && m.leader && mc.isIntegratedServerRunning()) {
            btns.add(new Btn(308, DESK + 74, 104, 15, "Bring friends", Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    Flow.share();
                    rebuild();
                }
            });
        }
    }

    private void descend() {
        final Menu m = Menu.now;
        if (!m.everyoneReady() && !insist) {
            insist = true;
            rebuild();
            return;
        }
        begin(this, "start", "");
    }

    /** Starts a shift from any page, asking first if that would end one already under way. */
    static void begin(final Page on, final String how, final String seed) {
        Menu m = Menu.now;
        if (m.savedCls == null) {
            Flow.descend(how, seed);
            return;
        }
        on.ask(new Ask("Still down there", "Your " + m.savedCls.label + " is waiting on " + Menu.floor(m.savedFloor) + ". Starting again leaves them there" + (m.savedWorth > 0 ? ", for " + m.savedWorth + " seeds." : "."),
                new Answer(0, 3, "Continue", Draw.BRASS) {
                    @Override
                    void press() {
                        Flow.descend("resume", "");
                    }
                }, new Answer(1, 3, "Start again", Draw.DANGER) {
                    @Override
                    void press() {
                        Flow.descend(how, seed);
                    }
                }, on.never(2, 3, "Not yet")));
    }

    // ---- painting

    @Override
    void backdrop(int mouseX, int mouseY) {
        TradeHall h = hall();
        float ax = aspect(), fx = (float) mouseX / width, fy = (float) mouseY / height;
        int was = hover;
        hover = asking() || keyed() ? -1 : h.at(fx, fy, ax, LIFT);
        if (hover >= 0 && hover != was && hover != viewed.ordinal()) play("riftfall:blink", .25f, 1.2f);
        Draw.begin();
        Draw.rect(0, 0, width, height, 0xFF060908);
        h.tick(step, viewed.ordinal(), hover, open);
        h.draw(ax, LIFT, fx * 2 - 1);
        Draw.begin();
        float desk = oy + (DESK - 10) * s;
        Draw.gradient(0, 0, width, 34 * s, Draw.argb(Draw.SOOT, .8f), Draw.argb(Draw.SOOT, .8f), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0));
        Draw.gradient(0, desk, width, 10 * s, Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, 0), Draw.argb(Draw.SOOT, .9f), Draw.argb(Draw.SOOT, .9f));
        Draw.rect(0, desk + 10 * s, width, height, Draw.argb(Draw.SOOT, .9f));
        Draw.rect(0, desk + 10 * s, width, 1 * s, 0xFF000000 | Draw.BRONZE);
    }

    @Override
    void content(float mx, float my) {
        Menu m = Menu.now;
        seeds(m.bronze);
        names();
        PlayerClass c = viewed;
        boolean own = m.owned(c);
        // Who
        float k = Draw.titleScale(c.label, 128, 1);
        Draw.titleFit(c.label, 10 + Draw.titleWidth(c.label, k) / 2, DESK + 7, 128, 1, own ? Draw.TALLOW : Draw.ASH, 1, own ? (age() - turned) / 8 : 0);
        float y = Draw.paragraph(c.tagline, 10, DESK + 27, 124, .9f, Draw.ASH) + 3;
        y = Draw.paragraph(c.plays, 10, y, 124, .9f, Draw.TALLOW);
        for (int i = 0; i < 3; i++) {
            Draw.rect(10 + i * 8, H - 14, 6, 6, 0xFF000000 | Draw.STONE);
            Draw.rect(11 + i * 8, H - 13, 4, 4, 0xFF000000 | (i < c.difficulty ? 0xEA8A1F : Draw.SOOT));
        }
        Draw.text(HARD[Math.max(0, Math.min(2, c.difficulty - 1))], 37, H - 15, .9f, Draw.ASH, 1);
        // With what
        Draw.rect(142, DESK + 8, 1, 76, 0xFF000000 | Draw.STONE);
        Draw.text(c.weapon.label, 150, DESK + 7, 1, Draw.BRASS, 1);
        Draw.paragraph(c.passive, 150, DESK + 16, 148, .8f, Draw.TALLOW);
        for (int i = 0; i < 3; i++) {
            Ability a = c.abilities[i];
            float ay = DESK + 34 + i * 18.5f;
            Icons.ability(a, 150, ay, 16);
            Draw.fitted(a.label, 170, ay, 96, 1, i == 2 ? Draw.BRASS : Draw.TALLOW);
            Draw.right(i == 2 ? "earned" : Stat.trim(a.cooldown / 20f) + "s", 297, ay + 1, .8f, FAINT);
            Draw.fitted(c.briefs[i], 170, ay + 9.5f, 127, .8f, Draw.ASH);
            if (within(mx, my, 150, ay - 1, 148, 19)) tip(Arrays.asList(a.label, a.text, i == 2 ? "Fills as you fight." : "Ready again after " + Stat.trim(a.cooldown / 20f) + " seconds."), Draw.BRASS);
        }
        Draw.rect(302, DESK + 8, 1, 76, 0xFF000000 | Draw.STONE);
        if (Flow.address != null) {
            Draw.text("Friends join at", 309, DESK + 74, .7f, Draw.ASH, 1);
            Draw.fitted(Flow.address, 309, DESK + 82, 66, .85f, Draw.TALLOW);
        }
        if (!m.note.isEmpty()) Draw.centered(m.note, W / 2f, 38, 1, Draw.DANGER, 1);
        float h = age() - hired;
        if (h < 60) Draw.titleFit(viewed.label + " taken on", W / 2f, 92 - h * .1f, 300, 1.5f, Draw.TALLOW, Draw.clamp(Math.min(h / 4, (60 - h) / 15), 0, 1), h / 14);
    }

    /** Trades under their feet; friends stand in front. */
    private void names() {
        Menu m = Menu.now;
        TradeHall h = hall();
        for (int i = 0; i < ALL.length; i++) {
            PlayerClass c = ALL[i];
            float cx = (h.place(i, aspect()) * width - ox) / s, foot = Math.min(DESK - 26, (h.foot(i, aspect(), LIFT) * height - oy) / s + 1);
            boolean own = m.owned(c), on = c == viewed;
            if (!on) {
                // One word to a line: they stand closer together than some of them are long.
                float line = foot;
                for (String word : c.label.split(" ")) {
                    Draw.centered(word, cx, line, .9f, i == hover ? Draw.BRASS : own ? Draw.TALLOW : Draw.ASH, i == hover ? 1 : .8f);
                    line += 9;
                }
                if (!own) Draw.centered(c.unlockCost + " seeds", cx, line, .75f, m.bronze >= c.unlockCost ? Draw.BRASS : FAINT, 1);
            }
            if (m.party.size() < 2) continue;
            float top = foot - 17;
            for (Menu.Mate p : m.party) {
                if (p.cls != c) continue;
                String t = p.you ? "You" : p.name;
                float w = Draw.width(t, .9f) + 14;
                Draw.slab(cx - w / 2, top, w, 11, .8f);
                Draw.text(t, cx - w / 2 + 3, top + 2, .9f, p.you ? Draw.BRASS : Draw.TALLOW, 1);
                int lit = p.below ? Draw.DANGER : p.ready || p.leader ? Draw.BRASS : Draw.STONE;
                Draw.rect(cx + w / 2 - 9, top + 3, 5, 5, 0xFF000000 | Draw.SOOT);
                Draw.rect(cx + w / 2 - 8, top + 4, 3, 3, 0xFF000000 | lit);
                top -= 12;
            }
        }
    }

    // ---- input

    @Override
    void clicked(float mx, float my, int button) {
        if (button != 0 || asking() || my > DESK - 4) return;
        for (Btn b : btns) if (b.over(mx, my)) return;
        int i = hall().at((mx * s + ox) / width, (my * s + oy) / height, aspect(), LIFT);
        if (i >= 0) view(ALL[i]);
    }

    @Override
    void enter() {
        if (asking()) return;
        for (Btn b : btns) if (b instanceof Main) {
            Draw.click(b.enabled ? 1 : .5f);
            if (b.enabled) b.press();
            return;
        }
    }

    /** Left and right walk along the row until the keyboard is taken down to the buttons. */
    @Override
    void move(int dx, int dy) {
        if (!asking() && !keyed() && dx != 0) {
            view(ALL[(viewed.ordinal() + dx + ALL.length) % ALL.length]);
            return;
        }
        if (!asking() && !keyed()) {
            focus(backIsFirst() && dy > 0 ? 1 : 0);
            return;
        }
        int before = focus;
        super.move(dx, dy);
        if (!asking() && dy < 0 && focus == before) focus(-1);
    }

    private boolean backIsFirst() {
        return btns.size() > 1;
    }

    @Override
    protected void keyTyped(char typed, int code) throws IOException {
        int n = code - Keyboard.KEY_1;
        if (!asking() && n >= 0 && n < ALL.length) view(ALL[n]);
        else super.keyTyped(typed, code);
    }
}
