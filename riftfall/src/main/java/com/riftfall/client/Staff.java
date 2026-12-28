package com.riftfall.client;

import com.riftfall.client.living.Living;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Scaling;
import com.riftfall.core.StaffRoom;
import com.riftfall.core.StaffRoom.Spot;
import com.riftfall.core.StaffRoom.Station;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.MobKind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.input.Mouse;

/** What can be done in the Staff Room, and what is said in it. Where everything stands is {@link StaffRoom}'s business. */
public final class Staff {
    /** The middle of the room, from the corner the map is measured from. */
    private static final double MIDDLE = 22.5;
    private static final int NONE = -1;
    private static Spot at;
    /** How far the sign has come up, and what is on it. */
    private static float shown;
    private static String title = "", line = "", key = "", keyed = "";
    private static int color;
    /** What was said back, and when. */
    private static String said = "";
    private static Station by;
    private static int saidAt = -1000, kettle, street;
    private static boolean mouse, away = true, ready, insist;
    private static int saved;

    private static final String[] KETTLE = {"It has just boiled.", "It has always just boiled.", "You pour it. It is the right colour. It is looking at you.", "Two sugars. You did not say.", "It would like you to stop asking."};
    private static final String[] STREET = {"It says PULL. It does not say what.", "It has been pulled.", "Somebody out there is pushing.", "No. They have stopped."};

    private Staff() {}

    // ---- what the room shows

    public static int stage() {
        return Menu.now == null ? 0 : Menu.stage(Menu.now.grown.size());
    }

    private static boolean ripe;

    public static boolean ripe() {
        return ripe;
    }

    /** Which trade this player is now, or -1. */
    public static int trade() {
        return Menu.now == null ? NONE : Menu.now.cls.ordinal();
    }

    public static boolean owned(int trade) {
        return Menu.now == null ? trade < 3 : Menu.now.owned(PlayerClass.values()[trade]);
    }

    public static WeaponType weapon(int i) {
        return WeaponType.values()[i % WeaponType.values().length];
    }

    private static int tools;

    public static boolean has(int weapon) {
        return (tools >> weapon & 1) != 0;
    }

    public static int tool() {
        return Menu.now == null ? NONE : Menu.now.kit(Menu.now.cls).tool.ordinal();
    }

    public static boolean felled(int floor) {
        return Menu.now != null && Menu.now.felled(floor);
    }

    /** Whether a piece of lost property has ever been found. */
    public static boolean found(String relic) {
        return Menu.now != null && Menu.now.relics.contains(relic);
    }

    /** Goes up whenever anything on show may have changed. */
    public static int news() {
        return Menu.now == null ? 0 : System.identityHashCode(Menu.now);
    }

    public static int complaints() {
        int n = 0;
        if (Menu.now != null) for (int i : Menu.now.pacts) n += i;
        return n;
    }

    public static int shifts() {
        return Menu.now == null ? 0 : Menu.now.runs;
    }

    /** In the room, with nothing to hit anything with. */
    public static boolean idle() {
        return ClientState.inHub() && ClientState.state == null;
    }

    public static boolean practising() {
        return ClientState.inHub() && ClientState.state != null;
    }

    /** How many things have been grown, which is how many bulbs there are. */
    public static int bulbs() {
        return Menu.now == null ? 0 : Menu.now.grown.size();
    }

    private static final List<Relic> PROPERTY = new ArrayList<Relic>();

    /** What has been handed in, the same order every time. */
    public static List<Relic> property() {
        return PROPERTY;
    }

    private static Menu looked;

    private static void look() {
        if (looked == Menu.now) return;
        looked = Menu.now;
        ripe = looked != null && looked.ripe();
        PROPERTY.clear();
        for (Relic r : Relics.all()) if (found(r.id)) PROPERTY.add(r);
        tools = 0;
        if (looked != null) for (WeaponType w : WeaponType.values()) if (Unlocks.open(looked.known(), w.name())) tools |= 1 << w.ordinal();
    }

    static boolean dressed(Minecraft mc) {
        return Living.dressed();
    }

    // ---- each tick

    static void tick(Minecraft mc) {
        look();
        Tannoy.tick(mc);
        EntityPlayer p = mc.thePlayer;
        if (!ClientState.inHub() || Menu.now == null || p == null || mc.currentScreen != null || Curtain.isDown()) {
            at = null;
            shown = Math.max(0, shown - .2f);
            mouse = Mouse.isButtonDown(1);
            if (!ClientState.inHub()) away = true;
            return;
        }
        double x = p.posX - ClientState.map.ox - MIDDLE, y = p.posY + p.getEyeHeight() - 64, z = p.posZ - ClientState.map.oz - MIDDLE;
        lift(x, z);
        Spot s = facing(p, x, y, z);
        if (s != at) insist = false;
        at = s;
        if (at != null) read(at);
        shown = Draw.clamp(shown + (at != null ? .16f : -.16f), 0, 1);
        boolean down = Mouse.isButtonDown(1);
        // With something in your hands the same button is for using that.
        if (down && !mouse && mc.inGameHasFocus && !practising()) use();
        mouse = down;
    }

    /** Whatever is nearest to the middle of the view and close enough to touch. */
    private static Spot facing(EntityPlayer p, double x, double y, double z) {
        Vec3 v = p.getLookVec();
        Spot best = null;
        double most = .80;
        for (Spot s : StaffRoom.SPOTS) {
            double dx = s.x - x, dy = s.y - y, dz = s.z - z, flat = Math.sqrt(dx * dx + dz * dz), d = Math.sqrt(flat * flat + dy * dy);
            if (flat > s.near || s.what == Station.DUMMY && practising() || s.what == Station.PERSON && !here(s.kind)) continue;
            double c = (dx * v.xCoord + dy * v.yCoord + dz * v.zCoord) / d;
            // Close to, a big thing is in view long before the middle of it is.
            if (s.what == Station.SEEDLING || s.what == Station.DOWN) c = Math.max(c, (dx * v.xCoord + dz * v.zCoord) / flat / Math.sqrt(1 - v.yCoord * v.yCoord + 1e-6) - .02);
            if (c > most) {
                most = c;
                best = s;
            }
        }
        return best;
    }

    /** Whether one of the trades is about: taken on, and not you. */
    public static boolean here(int trade) {
        return trade != trade() && owned(trade);
    }

    /** Walking into it is all it takes. */
    private static void lift(double x, double z) {
        boolean in = Math.abs(x - StaffRoom.LIFT_U) < 1.6 && z < StaffRoom.LIFT_V + 1.35;
        double off = Math.hypot(x - StaffRoom.LIFT_U, z - StaffRoom.LIFT_V);
        Menu m = Menu.now;
        if (!m.leader) {
            boolean want = off < (ready ? 4.5 : 3.2);
            if (want != ready) Flow.act("ready", want ? 1 : 0, 0, "");
            ready = want;
            return;
        }
        ready = false;
        if (off > 3.2) away = true;
        // Stood in it early, the leader goes as soon as the last of the others turns up.
        if (!in || !away || !m.everyoneReady()) return;
        away = false;
        down();
    }

    private static void down() {
        if (Menu.now.anyoneBelow()) {
            say("Somebody is still down there.");
            by = Station.DOWN;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (Menu.now.savedCls != null) mc.displayGuiScreen(new GuiLift());
        else {
            Draw.sound("doors", .8f, .9f);
            Flow.descend("start", "");
        }
    }

    // ---- using things

    /** With the inventory's key, or the button on the right. */
    static void use() {
        Minecraft mc = Minecraft.getMinecraft();
        Menu m = Menu.now;
        if (at == null || m == null || mc.currentScreen != null || Curtain.isDown()) return;
        switch (at.what) {
            case DOWN:
                if (!m.leader) return;
                if (!m.everyoneReady() && !insist) insist = true;
                else down();
                break;
            case SEEDLING: open(new GuiSeedling(null)); break;
            case TRADE: case PERSON: open(new GuiAltar(PlayerClass.values()[at.kind])); break;
            case TOOL:
                if (!has(at.kind)) {
                    Draw.sound("blink", .5f, .7f);
                    say(how(weapon(at.kind)));
                } else if (tool() != at.kind) {
                    Draw.sound("catch", .8f, 1);
                    Flow.act("tool", 0, 0, weapon(at.kind).name());
                }
                break;
            case DESK: if (m.leader) open(new GuiWeights(null)); else say("Your party's leader decides this."); break;
            case BOARD: if (m.leader) open(new GuiWays(null)); else say("Your party's leader decides this."); break;
            case RECORDS: case LOST: open(new GuiRecords(null)); break;
            case KETTLE:
                Draw.sound("mob.spit", .5f, 1.3f);
                say(KETTLE[Math.min(KETTLE.length - 1, kettle++)]);
                break;
            case STREET:
                Draw.sound("boss.care.knock", .6f, 1);
                say(STREET[Math.min(STREET.length - 1, street++)]);
                break;
            case STRAY:
                Draw.sound("mob.lid", .6f, 1.2f);
                say("Occupied.");
                break;
            default:
        }
    }

    private static void open(GuiScreen g) {
        Draw.sound("press", .6f, 1);
        Minecraft.getMinecraft().displayGuiScreen(g);
    }

    static void say(String s) {
        said = s;
        by = at == null ? null : at.what;
        saidAt = ClientState.tick;
    }

    /** What stands between the player and a tool. */
    private static String how(WeaponType w) {
        for (Unlock u : Unlocks.all()) if (u.holds.contains(w.name())) return u.ready(Menu.now) ? "It can be grown, for " + u.cost + " seeds." : u.deed == Unlock.Deed.BOSS ? "Put an end to whoever runs floor " + u.needs + " first." : "It is not in season yet.";
        return "";
    }

    private static void sign(String t, String l, String k) {
        title = t;
        line = l;
        key = k;
    }

    /** Written afresh every tick, since what it says may have just been done. */
    private static void read(Spot s) {
        Menu m = Menu.now;
        color = Draw.TALLOW;
        keyed = Hints.name(Minecraft.getMinecraft().gameSettings.keyBindInventory);
        switch (s.what) {
            case DOWN:
                if (!m.leader) sign("The way down", ready ? "You are ready. It is waiting for the others." : "Stand by it when you are ready.", "");
                else if (!m.everyoneReady()) sign("The way down", waiting(m), insist ? "Really go" : "Go without waiting");
                else if (m.savedCls != null) sign("The way down", "Your " + m.savedCls.label + " is still on " + Menu.floor(m.savedFloor) + ".", "Go down");
                else sign("The way down", complaints() > 0 ? complaints() + (complaints() == 1 ? " complaint" : " complaints") + " noted. Walk in." : "Walk in, and mind the city.", "Go down");
                break;
            case SEEDLING: sign("The Seedling", ripe ? m.bronze + " seeds, and something is ready to grow" : m.bronze + (m.bronze == 1 ? " seed" : " seeds") + " to plant", "See to it"); break;
            case TRADE: case PERSON: {
                PlayerClass c = PlayerClass.values()[s.kind];
                if (c == m.cls) sign(c.label, "You, at the moment", "Your kit");
                else if (m.owned(c)) sign(c.label, c.tagline, "Change places");
                else sign("Position vacant", m.bronze >= c.unlockCost ? "Somebody could start today, for " + c.unlockCost + " seeds" : c.unlockCost + " seeds, and somebody could start", "Look at the application");
                break;
            }
            case TOOL: {
                WeaponType w = weapon(s.kind);
                if (!has(s.kind)) {
                    color = Draw.ASH;
                    sign("An empty hook", how(w), "");
                } else if (tool() == s.kind) sign(w.label, "Goes down with your " + m.cls.label, "");
                else sign(w.label, w.trait, "Take it down with you");
                break;
            }
            case DUMMY: sign("Line Manager", "On a spring since the reorganisation. Step up and hit it.", ""); break;
            case DESK: sign("Complaints", complaints() == 0 ? "Everything is satisfactory. Is it?" : complaints() + " on file. Each is worth more seeds.", "Complain"); break;
            case BOARD: sign("Notices", "Today's shift, and ones with names", "Read"); break;
            case RECORDS: sign("Records", m.runs == 0 ? "Nobody has clocked on yet" : m.runs + (m.runs == 1 ? " shift" : " shifts") + ", " + m.kills + " seen to", "Look yourself up"); break;
            case TROPHY:
                if (felled(s.kind)) sign(MobKind.bossOf(s.kind).label.split(", ")[0], "Floor " + (s.kind + 1) + ". Put an end to.", "");
                else {
                    color = Draw.ASH;
                    sign("Reserved", "For whoever runs floor " + (s.kind + 1) + "." + (s.kind < m.bestFloor ? " They know you now." : ""), "");
                }
                break;
            case LOST: sign("Lost property", m.relics.size() + " of " + Relics.all().size() + " handed in", "Look through it"); break;
            case KETTLE: sign("The urn", "Tea", "Pour"); break;
            case STREET: sign("The street", "Nobody uses it", "Pull"); break;
            case STRAY: sign("Locker 7", "There is no seventh trade", "Knock"); break;
            default:
        }
        if (s.what == by && ClientState.tick - saidAt < 60) line = said;
    }

    private static String waiting(Menu m) {
        StringBuilder b = new StringBuilder("Waiting for ");
        boolean any = false;
        for (Menu.Mate x : m.party) if (!x.you && !x.ready) {
            b.append(any ? ", " : "").append(x.name);
            any = true;
        }
        return b.append(any ? "." : "nobody.").toString();
    }

    // ---- the last shift

    static void told(NBTTagCompound last) {
        Tannoy.last = last;
    }

    /** It has been asked to keep staff informed. */
    private static final class Tannoy {
        private static NBTTagCompound last = new NBTTagCompound();
        private static final Random RAND = new Random();
        private static final String[] IDLE = {"Would the owner of a small green hatchback please stop watering it.", "Tea is at four. It has been four for some time.", "Staff are reminded that the plant can hear them.",
                "There is no floor ten. Please stop asking the lift.", "Whoever has been feeding locker seven: thank you.", "The fire drill has been cancelled. It got away.", "Lost property is not a buffet."};
        private static String words = "";
        private static int since = -1000, next = 60, previous = NONE;
        private static boolean been;

        static void tick(Minecraft mc) {
            if (!ClientState.inHub() || Menu.now == null || Curtain.isDown() || mc.currentScreen != null) {
                if (!ClientState.inHub()) {
                    been = false;
                    next = 50;
                    since = -1000;
                }
                return;
            }
            if (--next > 0) return;
            words = been ? idle() : welcome(Menu.now);
            been = true;
            since = ClientState.tick;
            next = 1300 + RAND.nextInt(1400);
            Draw.sound("tannoy", .35f, 1.1f);
        }

        private static String idle() {
            int i;
            do i = RAND.nextInt(IDLE.length); while (i == previous);
            return IDLE[previous = i];
        }

        private static String welcome(Menu m) {
            if (!last.hasKey("floor")) return m.runs == 0 ? "Welcome to the depot. There is tea. The way down is at the far end." : "Welcome back. Nothing has been moved, except by itself.";
            int o = last.getInteger("outcome"), floor = last.getInteger("floor") + 1;
            String by = last.getString("by");
            if (o == Scaling.Outcome.VICTORY.ordinal()) return "The bottom has been reached by a member of staff. Nobody is to tell the plants.";
            if (o == Scaling.Outcome.EXTRACTED.ordinal()) return "A member of staff has clocked off early, with all of their fingers.";
            if (by.isEmpty()) return "An incident on floor " + floor + " has been put down to nobody in particular.";
            by = by.startsWith("The ") ? "the " + by.substring(4) : by.matches("The.*|Please.*|Your.*|Matron|Out.*|Hot.*|Last.*") ? by : (by.matches("[AEIOU].*") ? "an " : "a ") + by;
            String[] l = {"The incident on floor " + floor + " was caused by " + by + ". It has been spoken to.", "Staff are reminded that " + by + " is not a way home.", "Flowers may be left on floor " + floor + ". " + by.substring(0, 1).toUpperCase() + by.substring(1) + " ate the last ones."};
            return l[(m.runs + floor) % l.length];
        }
    }

    /** Whether the tannoy is in the middle of saying something. */
    public static boolean speaking() {
        return ClientState.tick - Tannoy.since < 40;
    }

    // ---- painting

    static void draw(Minecraft mc, ScaledResolution r) {
        if (!ClientState.inHub() || Menu.now == null || mc.gameSettings.hideGUI || mc.currentScreen != null) return;
        float f = r.getScaleFactor(), s = Math.max(1, Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f))) / f, w = r.getScaledWidth() / s, h = r.getScaledHeight() / s;
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.scale(s, s, 1);
        String seeds = Integer.toString(Menu.now.bronze);
        if (!practising()) {
            Icons.named("hud/bronze", w - 20, 6, 12);
            Draw.right(seeds, w - 24, 8, 1, Draw.TALLOW);
        }
        if (practising()) Draw.centered(ClientState.state.objective, w / 2, 8, 1, Draw.TALLOW, 1);
        else caption(w, h);
        if (shown > .02f) board(w, h);
        GlStateManager.popMatrix();
        Draw.end();
    }

    private static void caption(float w, float h) {
        int age = ClientState.tick - Tannoy.since;
        if (age < 0 || age > 170) return;
        float a = Math.min(1, Math.min(age / 6f, (170 - age) / 20f));
        List<String> l = Draw.wrap(Tannoy.words, Math.min(300, w - 40), 1);
        for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), w / 2, 14 + i * 11, 1, com.riftfall.core.City.VOICE, a);
    }

    /** What it is, a line about it, and the key that does something. */
    private static void board(float w, float h) {
        float kw = key.isEmpty() ? 0 : Draw.keyWidth(keyed) + 5 + Draw.width(key, 1), wide = Math.max(Math.max(Draw.width(title, 1), Math.min(260, Draw.width(line, .9f))), kw);
        List<String> l = Draw.wrap(line, 264, .9f);
        float tall = 15 + l.size() * 10 + (key.isEmpty() ? 0 : 16), y = Math.min(h - tall - (practising() ? 62 : 14), h * .66f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.round(w / 2), Math.round(y), 0);
        GlStateManager.scale(1, Math.min(1, shown * 1.3f), 1);
        Draw.plate(-wide / 2 - 9, -6, wide + 18, tall + 10, false);
        Draw.centered(title, 0, 0, 1, color == Draw.TALLOW ? Draw.BRASS : color, 1);
        for (int i = 0; i < l.size(); i++) Draw.centered(l.get(i), 0, 12 + i * 10, .9f, Draw.TALLOW, 1);
        if (!key.isEmpty()) {
            float x = -kw / 2, ky = 13 + l.size() * 10;
            Draw.key(keyed, x, ky);
            Draw.text(key, x + Draw.keyWidth(keyed) + 5, ky + 3, 1, Draw.TALLOW, 1);
        }
        GlStateManager.popMatrix();
    }
}
