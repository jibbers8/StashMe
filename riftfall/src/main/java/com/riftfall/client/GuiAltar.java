package com.riftfall.client;

import com.riftfall.client.stage.TradeHall;
import com.riftfall.core.Ability;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Stat;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.WeaponType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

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
    /** What is being chosen: 0 the tool, 1 and 2 the skills, or -1. And which of them the hand is on, or was last. */
    private int picking = -1;
    private Pick looked;

    GuiAltar() {
        this(null);
    }

    /** With somebody already in the light. */
    GuiAltar(PlayerClass who) {
        super(null, "Who is on shift?", out(null));
        if (who == null || who == viewed) return;
        viewed = who;
        // Asking for somebody by name is choosing them, as it is when they are picked out here.
        if (Menu.now.owned(who)) Flow.act("class", 0, 0, who.name());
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
        picking = -1;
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
        if (picking >= 0) drawer();
        else if (m.owned(viewed)) for (int i = 0; i < 3; i++) btns.add(new Row(i));
        String[] names = {"Seedling", "Complain", "Other ways", "Records"};
        String[] tips = {"What your seeds can buy: tools, skills, grafts and lost property to find.", "Ask for a worse shift, for more seeds.", "Today's shift, or one you name.", "What you have found, and how far you got."};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            Btn b = new Btn(308 + i % 2 * 53, DESK + 40 + i / 2 * 17, 51, 15, names[i], Draw.BRONZE_LIGHT) {
                @Override
                void press() {
                    GuiScreen up = GuiAltar.this;
                    picking = -1;
                    mc.displayGuiScreen(k == 0 ? new GuiSeedling(up) : k == 1 ? new GuiWeights(up) : k == 2 ? new GuiWays(up) : new GuiRecords(up));
                }

                @Override
                void draw(boolean hover) {
                    super.draw(hover);
                    int n = k == 0 ? Menu.now.ripeCount() : 0;
                    if (n > 0) ripe(x + w, y, n);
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
        on.ask(new Ask("Still down there", "Your " + m.savedCls.label + " is waiting on " + Menu.floor(m.savedFloor) + ". Starting again ends that shift" + (m.savedWorth > 0 ? ", for " + m.savedWorth + " seeds." : "."),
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
        if (picking < 0) who(c, own);
        // With what
        if (picking >= 0) {
            Draw.text(ASK[picking], 10, DESK + 7, 1, Draw.BRASS, 1);
            if (looked != null) looked.about();
        } else {
            Draw.rect(142, DESK + 8, 1, 76, 0xFF000000 | Draw.STONE);
            boolean plain = !own || asking();
            if (plain) for (int i = 0; i < 3; i++) line(c, i, 0, false);
            line(c, 3, 0, false);
            if (within(mx, my, 150, DESK + 70, 148, 19)) tip(told(c.abilities[2]), Draw.BRASS);
            else if (!own) for (int i = 0; i < 2; i++) if (within(mx, my, 150, DESK + 33 + i * 18.5f, 148, 18)) tip(told(c.abilities[i]), Draw.BRASS);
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

    private void who(PlayerClass c, boolean own) {
        float k = Draw.titleScale(c.label, 128, 1);
        Draw.titleFit(c.label, 10 + Draw.titleWidth(c.label, k) / 2, DESK + 7, 128, 1, own ? Draw.TALLOW : Draw.ASH, 1, own ? (age() - turned) / 8 : 0);
        float y = Draw.paragraph(c.tagline, 10, DESK + 27, 124, .9f, Draw.ASH) + 3;
        y = Draw.paragraph(c.plays, 10, y, 124, .9f, Draw.TALLOW);
        for (int i = 0; i < 3; i++) {
            Draw.rect(10 + i * 8, H - 14, 6, 6, 0xFF000000 | Draw.STONE);
            Draw.rect(11 + i * 8, H - 13, 4, 4, 0xFF000000 | (i < c.difficulty ? 0xEA8A1F : Draw.SOOT));
        }
        Draw.text(HARD[Math.max(0, Math.min(2, c.difficulty - 1))], 37, H - 15, .9f, Draw.ASH, 1);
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

    // ---- what they take with them

    private static final String[] ASK = {"Start with which tool?", "First skill", "Second skill"};

    private static List<String> told(Ability a) {
        return Arrays.asList(a.label, a.text, a.slot == 2 ? "Fills as you fight." : "Ready again after " + Stat.trim(a.cooldown / 20f) + " seconds.");
    }

    /** A line of what they carry. It lies there like writing until the hand is on it, and then it turns out to be a button. */
    private final class Row extends Btn {
        private final int what;

        Row(int what) {
            super(146, what == 0 ? DESK + 5 : DESK + 14.5f + what * 18.5f, 154, what == 0 ? 11 : 18.5f, "", Draw.BRASS);
            this.what = what;
            Menu.Kit k = Menu.now.kit(viewed);
            tip = new ArrayList<String>(what == 0 ? Arrays.asList(k.tool.label, k.tool.trait, Keys.hands(k.tool)[0], Keys.hands(k.tool)[1]) : told(k.skills[what - 1]));
            tip.add("\u00a77Click to change it.");
        }

        @Override
        void press() {
            pick(what);
        }

        @Override
        void draw(boolean hover) {
            if (wake > .02f) {
                Draw.rect(x, y, w, h, Draw.argb(Draw.STONE, .55f * wake));
                Draw.rect(x, y, 1, h, Draw.argb(Draw.BRASS, wake));
            }
            line(viewed, what, wake, choice(what));
        }
    }

    /** 0 is the tool, 1 to 2 the skills and 3 the one they keep, with what only they can do. */
    private static void line(PlayerClass c, int what, float wake, boolean choice) {
        Menu.Kit k = Menu.now.kit(c);
        if (what == 0) {
            Draw.fitted(k.tool.label, 150, DESK + 7, 130, 1, k.tool == c.weapon ? Draw.BRASS : Draw.VERDIGRIS_LIGHT);
            if (choice) Icons.named("choice/trade", 288, DESK + 6, 8, 0xFFFFFF, .7f + .3f * wake);
            return;
        }
        Ability a = k.skills[what - 1];
        PlayerClass own = Unlocks.owner(a);
        float y = DESK + 15.5f + what * 18.5f, edge = choice ? 286 : 297;
        if (what == 3) Draw.paragraph(c.passive, 150, DESK + 16, 148, .8f, Draw.TALLOW);
        Icons.ability(a, 150, y, 16);
        Draw.fitted(a.label, 170, y, 96, 1, what == 3 ? Draw.BRASS : own == c ? Draw.TALLOW : Draw.VERDIGRIS_LIGHT);
        Draw.right(what == 3 ? "earned" : Stat.trim(a.cooldown / 20f) + "s", edge, y + 1, .8f, FAINT);
        if (choice) Icons.named("choice/trade", 288, y, 8, 0xFFFFFF, .7f + .3f * wake);
        Draw.fitted(own.briefs[a.slot], 170, y + 9.5f, 127, .8f, Draw.ASH);
    }

    /** Whether it is worth saying that there is something else to take. The first trades' tools have always been for everybody, so those alone do not count. */
    private boolean choice(int what) {
        if (what > 2) return false;
        Set<String> known = Menu.now.known();
        if (what == 0) {
            for (WeaponType w : WeaponType.values()) if (Unlocks.by(w.name()) != null && known.contains(Unlocks.by(w.name()).id)) return true;
            return Menu.now.kit(viewed).tool != viewed.weapon;
        }
        for (PlayerClass c : ALL) if (c != viewed && Unlocks.open(known, viewed, c.abilities[what - 1])) return true;
        return false;
    }

    private void pick(int what) {
        picking = what;
        looked = null;
        play("riftfall:stem", .5f, what < 0 ? .9f : 1.2f);
        rebuild();
    }

    /** Everything it could be, their own first, and what has to happen before the rest of it can be. */
    private void drawer() {
        List<Pick> l = new ArrayList<Pick>();
        if (picking == 0) {
            for (WeaponType w : WeaponType.values()) l.add(w == viewed.weapon ? 0 : l.size(), new Pick(w, null));
        } else for (PlayerClass c : ALL) l.add(c == viewed ? 0 : l.size(), new Pick(null, c.abilities[picking - 1]));
        // What can be had, before what cannot.
        List<Pick> sorted = new ArrayList<Pick>();
        for (Pick p : l) if (p.can) sorted.add(p);
        for (Pick p : l) if (!p.can) sorted.add(p);
        float gap = Math.min(26, 290f / sorted.size());
        String was = looked == null ? null : looked.name;
        looked = null;
        for (int i = 0; i < sorted.size(); i++) {
            Pick p = sorted.get(i).at(10 + i * gap);
            btns.add(p);
            if (was == null ? p.on : p.name.equals(was)) looked = p;
        }
        btns.add(new Btn(258, DESK + 3, 40, 14, "Done", Draw.BRONZE_LIGHT) {
            @Override
            void press() {
                pick(-1);
            }
        });
    }

    private final class Pick extends Btn {
        final WeaponType tool;
        final Ability skill;
        final Thing thing;
        final String name;
        final boolean can, on;
        /** What stands in the way: something to grow, or a trade to take on. */
        private final Unlock grow;
        private final PlayerClass hire;

        Pick(WeaponType tool, Ability skill) {
            this(tool, skill, 0);
        }

        private Pick(WeaponType tool, Ability skill, float x) {
            super(x, DESK + 20, 24, 24, "", Draw.BRASS);
            this.tool = tool;
            this.skill = skill;
            thing = tool != null ? Thing.of(tool) : Thing.of(skill);
            name = tool != null ? tool.name() : skill.name();
            Menu m = Menu.now;
            Menu.Kit k = m.kit(viewed);
            can = tool != null ? tool == viewed.weapon || Unlocks.open(m.known(), name) : Unlocks.open(m.known(), viewed, skill);
            on = tool != null ? k.tool == tool : k.skills[skill.slot] == skill;
            grow = can ? null : tool != null ? Unlocks.by(name) : Unlocks.by(skill);
            PlayerClass from = null;
            if (!can && grow == null) for (PlayerClass c : ALL) if (c.weapon == tool) from = c;
            hire = from;
            selected = on;
        }

        Pick at(float x) {
            return new Pick(tool, skill, x);
        }

        @Override
        void press() {
            if (can) {
                if (!on) {
                    Flow.act(tool != null ? "tool" : "skill", 0, 0, name);
                    play("riftfall:chime", .6f, 1.2f);
                }
            } else if (grow != null) {
                Settings.goal = grow.id;
                Settings.save();
                mc.displayGuiScreen(new GuiSeedling(GuiAltar.this));
            } else if (hire != null) view(hire);
        }

        @Override
        void draw(boolean hover) {
            if (hover) looked = this;
            if (can) back();
            else {
                Draw.plateOff(x, y, w, h);
                if (wake > .02f) Draw.rect(x + 1, y + 1, w - 2, h - 2, Draw.argb(Draw.STONE, .4f * wake));
            }
            thing.draw(x + 4, y + 4, 16, can ? 1 : .34f + .3f * wake);
            if (!can) Icons.named("hud/lock", x + w - 9, y + h - 9, 8);
            if (looked == this) Draw.rect(x + 8, y + h + 1, 8, 2, 0xFF000000 | (can ? Draw.BRASS : Draw.ASH));
        }

        /** Everything about it, underneath. */
        void about() {
            float y = DESK + 50;
            Draw.text(thing.name, 10, y, 1, can ? Draw.BRASS : Draw.ASH, 1);
            String whose = tool != null ? tool == viewed.weapon ? "their own" : "" : (Unlocks.owner(skill) == viewed ? "their own, " : Unlocks.owner(skill).label + ", ") + Stat.trim(skill.cooldown / 20f) + "s";
            Draw.right(whose, 298, y + 1, .8f, FAINT);
            y = Draw.paragraph(tool != null ? tool.trait : skill.text, 10, y + 11, 288, .85f, can ? Draw.TALLOW : Draw.ASH);
            if (can) {
                if (tool == null) return;
                Draw.fitted(Keys.hands(tool)[0], 10, y, 288, .8f, Draw.ASH);
                Draw.fitted(Keys.hands(tool)[1], 10, y + 8, 288, .8f, Draw.ASH);
                return;
            }
            Icons.named("hud/lock", 9, y + 3, 8);
            String deed = grow == null || grow.ready(Menu.now) ? "" : Menu.deed(grow) + ", then ";
            String say = grow != null ? deed + (deed.isEmpty() ? "Grow" : "grow") + " \"" + grow.label + "\" on the Seedling, " + grow.cost + " seeds." : hire != null ? "Take on the " + hire.label + "." : "";
            Draw.fitted(say, 20, y + 3, 278, .85f, 0xE8A08A);
        }
    }

    /** How many things are waiting on the Seedling. */
    private static void ripe(float cx, float cy, int n) {
        float k = .5f + .5f * (float) Math.sin(Minecraft.getSystemTime() / 260.0);
        Draw.picture(Draw.GLOW, cx - 11, cy - 11, 22, 22, Draw.BRASS, .35f + .35f * k);
        float w = n > 9 ? 13 : 9;
        Draw.rect(cx - w / 2 - 1, cy - 4, w + 2, 9, 0xFF0B0C0B);
        Draw.rect(cx - w / 2, cy - 5, w, 11, 0xFF0B0C0B);
        Draw.rect(cx - w / 2, cy - 4, w, 9, 0xFFC93A2E);
        Draw.centered(Integer.toString(n), cx + .4f, cy - 3, .8f, 0xFFF1C4, 1);
    }

    // ---- input

    @Override
    void back() {
        if (picking >= 0 && !asking()) pick(-1);
        else super.back();
    }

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
