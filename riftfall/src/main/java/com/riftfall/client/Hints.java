package com.riftfall.client;

import com.riftfall.client.weapon.Lesson;
import com.riftfall.core.WeaponType;
import com.riftfall.core.Words;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What the buttons do, told one thing at a time when it would help and never again once it has been done. Nothing here stops play or asks to be
 * dismissed. What saves a life comes first and only when it is needed; the rest is spread out, one lesson to a fight.
 */
final class Hints {
    private static final int MOVE = 0, SKILLS = 1, DASH = 2, ULTIMATE = 3, BUILD = 4, PAUSE = 5, TIMING = 8, PARRY = 9, TRAP = 10;
    /** The other button does something else on every weapon, so each has a bit of its own from here up. */
    private static final int OTHER = 16;
    /** Taught in this order, a fight each. */
    private static final int[] LESSONS = {SKILLS, OTHER, TIMING};
    /** Blows that have to be timed before it counts as understood. */
    private static final int TIMES = 3;
    /** How long a lesson stays up in a fight. It comes back in a later one if nothing came of it. */
    private static final int PATIENCE = 170;

    private static int current = -1, since, quiet;
    private static float shown, walked;
    private static double lastX, lastZ;
    private static boolean charged, fought, fighting;
    /** Fights so far this shift, and whether this one has had its lesson. */
    private static int fights;
    private static boolean taught;
    /** Ticks this fight has spent on telling them to dash. Anybody who will not be told is left in peace until the next. */
    private static int warned;
    /** When something was last about to land on the player, or did, and when a trap was last seen to lean. */
    private static int danger = -1000, trap = -1000;
    private static int blows, timed, seconds, caught;
    private static WeaponType first;
    /** One line to a row, each a key and then words, over and over. An empty key is left out. */
    private static List<String[]> words = new ArrayList<String[]>();

    private Hints() {}

    static String name(KeyBinding k) {
        int c = k.getKeyCode();
        return c == -100 ? "Left click" : c == -99 ? "Right click" : c == -98 ? "Middle click" : GameSettings.getKeyDisplayString(c);
    }

    private static boolean known(int h) {
        return (Settings.learnt & 1 << h) != 0;
    }

    /** A flytrap near by has seen somebody. */
    static void trap(double x, double z) {
        Entity p = Minecraft.getMinecraft().thePlayer;
        if (p != null && Math.hypot(p.posX - x, p.posZ - z) < 12) trap = ClientState.tick;
    }

    static void tick(Minecraft mc) {
        Lesson.tick(mc);
        ClientState.State s = ClientState.state;
        if (s == null || ClientState.inHub() || mc.thePlayer == null || Curtain.isDown() || s.fell) {
            current = -1;
            shown = 0;
            walked = 0;
            fights = 0;
            charged = fought = fighting = false;
            first = null;
            count();
            return;
        }
        double step = Math.abs(mc.thePlayer.posX - lastX) + Math.abs(mc.thePlayer.posZ - lastZ);
        if (step < 3) walked += step;
        lastX = mc.thePlayer.posX;
        lastZ = mc.thePlayer.posZ;
        WeaponType w = Lesson.held(mc);
        if (w == null) w = first == null ? s.cls.weapon : first;
        if (first == null) first = w;
        if (s.fight && !fighting) {
            fights++;
            taught = false;
            warned = 0;
        }
        fighting = s.fight;
        fought |= s.fight;
        int now = ClientState.tick;
        if (s.fight && (mc.thePlayer.hurtTime > 0 || WorldFx.threatened(mc.thePlayer.posX, mc.thePlayer.posZ))) danger = now;

        // Anything done unprompted needs no telling. The wrong button is not the right one, whatever it does.
        boolean right = Words.rightHanded(w);
        boolean main = right ? Lesson.seconds > seconds : Lesson.blows > blows, other = right ? Lesson.blows > blows : Lesson.seconds > seconds;
        if (walked > 5 && main) learn(MOVE);
        if (other) learn(OTHER + w.ordinal());
        if (Lesson.timed - timed >= TIMES) learn(TIMING);
        if (Lesson.caught > caught) learn(PARRY);
        if (ClientState.cooldown(0) > 0 || ClientState.cooldown(1) > 0) learn(SKILLS);
        if (s.dash < s.dashMax) learn(DASH);
        if (charged && s.ult < .5f) learn(ULTIMATE);
        charged |= s.ult >= 1;
        if (mc.currentScreen instanceof RunPage) learn(BUILD);

        int want = !Settings.hints || mc.currentScreen != null || s.downed ? -1 : s.fight ? inFight(mc, s, w, now) : between(s, w);
        if (want != current && (want < 0 || quiet <= 0)) {
            if (current >= 0) quiet = 24;
            current = want;
            since = 0;
        }
        quiet--;
        if (current < 0) return;
        words = say(current, s, w);
        since++;
        // These only inform, so having been on screen long enough is learning them.
        if (since > 150 && (current == BUILD || current == PAUSE || current == TRAP)) learn(current);
        if (s.fight && lesson(current) && since > PATIENCE) taught = true;
    }

    /** Starts counting from here, so that what was done on one shift is not taken for practice on the next. */
    private static void count() {
        blows = Lesson.blows;
        timed = Lesson.timed;
        seconds = Lesson.seconds;
        caught = Lesson.caught;
    }

    private static boolean lesson(int h) {
        return h == SKILLS || h == TIMING || h >= OTHER;
    }

    private static int inFight(Minecraft mc, ClientState.State s, WeaponType w, int now) {
        // Long enough to be read once it has begun, though the danger itself is gone in a second.
        if (!known(DASH) && now - danger < 90 && warned++ < 2 * PATIENCE) return DASH;
        if (s.ult >= 1 && !known(ULTIMATE)) return ULTIMATE;
        if (!known(MOVE)) return MOVE;
        if (w == WeaponType.OATHBLADE && !known(PARRY) && known(OTHER + w.ordinal()) && fights > 2 && (current == PARRY && since < 70 || winding(mc))) return PARRY;
        if (!known(TRAP) && now - trap < 160) return TRAP;
        if (taught) return -1;
        // It has been picked up on the way and nobody has said what it does.
        if (w != first && !known(OTHER + w.ordinal())) return OTHER + w.ordinal();
        for (int i = 0; i < LESSONS.length; i++) {
            int h = LESSONS[(Math.max(1, fights) - 1 + i) % LESSONS.length];
            if (h == TIMING && !Words.timed(w)) continue;
            if (h == OTHER) h += w.ordinal();
            if (known(h)) continue;
            return h;
        }
        return -1;
    }

    private static int between(ClientState.State s, WeaponType w) {
        // The way to a graft has a sign of its own, and one thing at a time is enough.
        if (s.pending > 0) return -1;
        return !known(MOVE) ? MOVE : w != first && !known(OTHER + w.ordinal()) ? OTHER + w.ordinal() : !fought ? -1 : !known(BUILD) ? BUILD : !known(PAUSE) ? PAUSE : -1;
    }

    /** Whether something close enough to hit is about to. */
    private static boolean winding(Minecraft mc) {
        List<Entity> all = mc.theWorld.loadedEntityList;
        for (int i = 0; i < all.size(); i++) {
            Entity e = all.get(i);
            if (e instanceof EntityRiftMob && ((EntityRiftMob) e).flag(EntityRiftMob.F_WINDUP) && e.getDistanceSqToEntity(mc.thePlayer) < 16) return true;
        }
        return false;
    }

    private static void learn(int h) {
        if (known(h)) return;
        Settings.learnt |= 1 << h;
        Settings.save();
        // One thing understood is enough for one fight.
        if (lesson(h) && fighting) taught = true;
    }

    private static List<String[]> say(int h, ClientState.State s, WeaponType w) {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        boolean right = Words.rightHanded(w);
        String attack = name(right ? g.keyBindUseItem : g.keyBindAttack), use = name(right ? g.keyBindAttack : g.keyBindUseItem);
        if (h >= OTHER) return w == first ? rows(row(use, Words.other(w))) : rows(row(attack, Words.attack(w)), row(use, Words.other(w)));
        switch (h) {
            case MOVE: return walked > 5 ? rows(row(attack, Words.attack(w))) : rows(row(name(g.keyBindForward) + name(g.keyBindLeft) + name(g.keyBindBack) + name(g.keyBindRight), "to walk", attack, Words.attack(w)));
            case SKILLS: return rows(row(name(Keys.SKILL1), Words.verb(s.skills[0])), row(name(Keys.SKILL2), Words.verb(s.skills[1])));
            case DASH: return rows(row(name(Keys.DASH), "to dash out of the red"), row("", "Nothing can touch you while you do."));
            case ULTIMATE: return rows(row(name(Keys.ULTIMATE), Words.verb(s.skills[2]) + ". It is ready"));
            case TIMING: return rows(row(attack, "again as the bar turns white: 20% harder"), row("", "It is just under the crosshair. " + Math.min(TIMES, Lesson.timed - timed) + " of " + TIMES));
            case PARRY: return rows(row(use, "just as they strike, to catch the blow"));
            case TRAP: return rows(row("", "Flytraps bite anyone. Lead them past it."));
            case BUILD: return rows(row(name(Keys.BUILD), "for the map, and what you carry"));
            default: return rows(row("Esc", "for a break, or to stop and come back later"));
        }
    }

    private static String[] row(String... s) {
        return s;
    }

    private static List<String[]> rows(String[]... r) {
        return Arrays.asList(r);
    }

    // ---- drawing

    /** Canvas units for signs that sit in the game rather than on a page, in whole pixels whatever the size of everything else. */
    static float size(Minecraft mc, ScaledResolution r) {
        int n = Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f));
        // A size down while there is something to be fought behind it.
        return Math.max(1, fighting && n > 2 ? n - 1 : n) / (float) r.getScaleFactor();
    }

    /** How much of the screen over the health is taken. */
    static float tall() {
        Minecraft mc = Minecraft.getMinecraft();
        return shown <= .02f || words.isEmpty() ? 0 : (words.size() * 15 + 11) * size(mc, new ScaledResolution(mc)) * Math.min(1, shown * 1.6f);
    }

    static void draw(Minecraft mc, ScaledResolution r) {
        // Off the floor while there is something on it to be read, unless that is what it is about.
        boolean fold = Prompt.showing() || current != DASH && current != PARRY && mc.thePlayer != null && WorldFx.threatened(mc.thePlayer.posX, mc.thePlayer.posZ);
        shown = Draw.clamp(shown + (current >= 0 && !fold && (quiet <= 0 || since > 2) ? .08f : -.08f), 0, 1);
        if (shown <= .02f || words.isEmpty() || mc.gameSettings.hideGUI) return;
        sign(words, r.getScaledWidth() / 2f, Hud.above(r.getScaledHeight()) - 2, size(mc, r), Math.min(1, shown * 1.6f));
    }

    /** A plate with one or more rows on it. bottom is where it stands. It swings up into place edge on, like everything else that has something to tell you. */
    static void sign(List<String[]> rows, float cx, float bottom, float s, float open) {
        float w = 0, tall = rows.size() * 15 + 9;
        for (String[] l : rows) w = Math.max(w, width(l));
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.round(cx), Math.round(bottom), 0);
        GlStateManager.scale(s, s * open, 1);
        Draw.plate(-w / 2 - 9, -tall, w + 18, tall, false);
        float y = -tall + 5;
        for (String[] l : rows) {
            float x = -width(l) / 2;
            for (int i = 0; i < l.length; i++) {
                if (l[i].isEmpty()) continue;
                if (i % 2 == 0) Draw.key(l[i], x, y);
                else Draw.text(l[i], x, y + 3, 1, l[0].isEmpty() ? Draw.ASH : Draw.TALLOW, 1);
                x += part(l, i);
            }
            y += 15;
        }
        GlStateManager.popMatrix();
        Draw.end();
    }

    private static float width(String[] l) {
        float w = 0;
        for (int i = 0; i < l.length; i++) w += part(l, i);
        return w;
    }

    private static float part(String[] l, int i) {
        if (l[i].isEmpty()) return 0;
        return i % 2 == 0 ? Draw.keyWidth(l[i]) + 5 : Draw.width(l[i], 1) + (i < l.length - 1 ? 12 : 0);
    }
}
