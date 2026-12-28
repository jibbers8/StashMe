package com.riftfall.client;

import com.riftfall.client.weapon.Controls;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Keys, told one at a time when they would help and never again once used. Nothing here stops play or asks to be dismissed.
 */
final class Hints {
    private static final int MOVE = 0, SKILLS = 1, DASH = 2, ULTIMATE = 3, BUILD = 4, PAUSE = 5, REWARD = 6, SECOND = 7, PARRY = 8, TIMED = 9;
    /** Ticks a hint about how to fight better may be up in all before it is taken as read. */
    private static final int ENOUGH = 500;
    private static int current = -1, since, quiet;
    private static float shown, walked;
    private static double lastX, lastZ;
    private static boolean swung, charged, fought, owed;
    /** What had been done with the hands when last looked at, and how long each of the finer points has been up. */
    private static int trueBlows, seconds, parrying;
    private static final int[] TOLD = new int[10];
    private static List<String> words = new ArrayList<String>();

    private Hints() {}

    static String name(KeyBinding k) {
        int c = k.getKeyCode();
        return c == -100 ? "Left click" : c == -99 ? "Right click" : c == -98 ? "Middle click" : GameSettings.getKeyDisplayString(c);
    }

    private static boolean known(int h) {
        return (Settings.learnt & 1 << h) != 0;
    }

    static void tick(Minecraft mc) {
        ClientState.State s = ClientState.state;
        if (s == null || mc.thePlayer == null || Curtain.isDown()) {
            current = -1;
            shown = 0;
            walked = 0;
            swung = charged = fought = owed = false;
            return;
        }
        walked += Math.abs(mc.thePlayer.posX - lastX) + Math.abs(mc.thePlayer.posZ - lastZ) < 3 ? Math.abs(mc.thePlayer.posX - lastX) + Math.abs(mc.thePlayer.posZ - lastZ) : 0;
        lastX = mc.thePlayer.posX;
        lastZ = mc.thePlayer.posZ;
        WeaponType held = held(mc);
        // Only the button that does something with what is in the hand.
        swung |= mc.currentScreen == null && held != null && (held.kind == WeaponType.Kind.BOW ? mc.gameSettings.keyBindUseItem : mc.gameSettings.keyBindAttack).isKeyDown();
        if (owed && s.pending == 0) learn(REWARD);
        owed = s.pending > 0;
        fought |= s.fight;
        // Anything done unprompted needs no telling.
        if (walked > 5 && swung) learn(MOVE);
        if (ClientState.cooldown(0) > 0 || ClientState.cooldown(1) > 0) learn(SKILLS);
        if (s.dash < s.dashMax) learn(DASH);
        if (charged && s.ult < .5f) learn(ULTIMATE);
        charged |= s.ult >= 1;
        if (mc.currentScreen instanceof RunPage) learn(BUILD);
        if (Controls.seconds > seconds && s.fight && held != WeaponType.OATHBLADE) learn(SECOND);
        seconds = Controls.seconds;
        if (Controls.trueBlows >= trueBlows + 3) learn(TIMED);
        if (Controls.riposting(mc)) learn(PARRY);
        if (parrying > 0) parrying--;
        if (held == WeaponType.OATHBLADE && s.fight && !known(PARRY) && threatened(mc)) parrying = 60;
        boolean melee = held != null && held.kind == WeaponType.Kind.MELEE;

        int want = !Settings.hints || mc.currentScreen != null || s.downed ? -1
                : !known(MOVE) ? MOVE
                : s.pending > 0 && !s.fight && !known(REWARD) ? REWARD
                : s.ult >= 1 && !known(ULTIMATE) ? ULTIMATE
                : s.fight && !known(SKILLS) ? SKILLS
                : s.fight && !known(DASH) ? DASH
                : s.fight && parrying > 0 && !known(PARRY) ? PARRY
                : s.fight && held != null && held != WeaponType.OATHBLADE && held.kind != WeaponType.Kind.BOW && !known(SECOND) ? SECOND
                : s.fight && melee && !known(TIMED) ? TIMED
                : fought && !s.fight && s.pending == 0 && !known(BUILD) ? BUILD
                : fought && !s.fight && s.pending == 0 && known(BUILD) && !known(PAUSE) ? PAUSE : -1;
        if (want != current && (want < 0 || quiet <= 0)) {
            if (current >= 0) quiet = 24;
            current = want;
            since = 0;
            if (want >= 0) words = say(want, s);
        }
        quiet--;
        if (current < 0) return;
        since++;
        if (current >= SECOND && ++TOLD[current] > ENOUGH) learn(current);
        // These two only inform, so having been on screen long enough is learning them.
        if (since > 150 && (current == BUILD || current == PAUSE)) learn(current);
    }

    private static WeaponType held(Minecraft mc) {
        ItemStack s = mc.thePlayer.getHeldItem();
        return s != null && s.getItem() instanceof ItemRiftWeapon ? ((ItemRiftWeapon) s.getItem()).type : null;
    }

    /** Somebody within reach is about to land a blow. */
    private static boolean threatened(Minecraft mc) {
        for (net.minecraft.entity.Entity e : mc.theWorld.loadedEntityList)
            if (e instanceof EntityRiftMob && ((EntityRiftMob) e).flag(EntityRiftMob.F_WINDUP) && e.getDistanceToEntity(mc.thePlayer) < 4 + e.width / 2) return true;
        return false;
    }

    private static void learn(int h) {
        if (known(h)) return;
        Settings.learnt |= 1 << h;
        Settings.save();
    }

    /** Alternates keys and words, starting with a key. */
    private static List<String> say(int h, ClientState.State s) {
        GameSettings g = Minecraft.getMinecraft().gameSettings;
        WeaponType held = held(Minecraft.getMinecraft()), w = held == null ? s.cls.weapon : held;
        List<String> l = new ArrayList<String>();
        switch (h) {
            case MOVE:
                add(l, name(g.keyBindForward) + name(g.keyBindLeft) + name(g.keyBindBack) + name(g.keyBindRight), "to walk",
                        name(w.kind == WeaponType.Kind.BOW ? g.keyBindUseItem : g.keyBindAttack), w.kind == WeaponType.Kind.BOW ? "held, to draw"
                                : w == WeaponType.CINDER_STAFF ? "held, to puff fire" : w == WeaponType.VOID_REPEATER ? "held, to spray" : w == WeaponType.STARWAND ? "held, to call fireflies" : "to hit");
                break;
            case SKILLS: add(l, name(Keys.SKILL1), s.skills[0].label, name(Keys.SKILL2), s.skills[1].label); break;
            case DASH: add(l, name(Keys.DASH), "to dash. Nothing can touch you while you do"); break;
            case SECOND: add(l, name(g.keyBindUseItem), second(w)); break;
            case PARRY: add(l, name(g.keyBindUseItem), "just before a blow lands, to stop it dead"); break;
            case TIMED: add(l, name(g.keyBindAttack), "again just as a blow ends: the next hits 20% harder"); break;
            case ULTIMATE: add(l, name(Keys.ULTIMATE), s.skills[2].label + ". You have earned it"); break;
            case REWARD: add(l, name(Keys.REWARDS), "to take what is held out to you"); break;
            case BUILD: add(l, name(Keys.BUILD), "for the map, and what you carry"); break;
            default: add(l, "Esc", "for a break, or to stop and come back later");
        }
        return l;
    }

    /** The other button, in no more words than can be read in a fight. */
    private static String second(WeaponType w) {
        switch (w) {
            case WORLDSPLITTER: return "to throw the axe";
            case TWIN_FANGS: return "to dart through somebody";
            case CINDER_STAFF: return "to empty the bellows";
            case STORM_MACE: return "to set off every charge you left";
            case FROSTBRAND: return "to send ice along the floor";
            case SOUL_SCYTHE: return "to rake them in";
            case GRAVEHAMMER: return "held, then let go, to bring it down";
            case VOID_REPEATER: return "for a fog that eats shots";
            case STARWAND: return "to fling your fireflies outward";
            default: return "for the other thing it does";
        }
    }

    private static void add(List<String> l, String... s) {
        for (String x : s) l.add(x);
    }

    static void draw(Minecraft mc, ScaledResolution r) {
        shown = Draw.clamp(shown + (current >= 0 && quiet <= 0 || current >= 0 && since > 2 ? .08f : -.08f), 0, 1);
        if (shown <= .02f || words.isEmpty() || mc.gameSettings.hideGUI) return;
        // Under the fight rather than in it.
        boolean busy = ClientState.state != null && ClientState.state.fight;
        float f = r.getScaleFactor(), s = Math.max(1, Math.round(Math.min(mc.displayWidth / 424f, mc.displayHeight / 240f)) - (busy ? 1 : 0)) / f, w = 0;
        for (int i = 0; i < words.size(); i++) w += part(words.get(i), i);
        w -= 12;
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.round(r.getScaledWidth() / 2f), Math.round(busy ? Math.max(r.getScaledHeight() * .66f, Math.min(r.getScaledHeight() * .82f, r.getScaledHeight() - 78)) : r.getScaledHeight() * .66f), 0);
        GlStateManager.scale(s, s, 1);
        float x = -w / 2;
        // Swings up into place edge on, like everything else here that has something to tell you.
        GlStateManager.scale(1, Math.min(1, shown * 1.6f), 1);
        Draw.plate(x - 9, -6, w + 18, 26, false);
        for (int i = 0; i < words.size(); i++) {
            String t = words.get(i);
            if (i % 2 == 0) Draw.key(t, x, .5f);
            else Draw.text(t, x, 3, 1, Draw.TALLOW, 1);
            x += part(t, i);
        }
        GlStateManager.popMatrix();
        Draw.end();
    }

    private static float part(String s, int i) {
        return i % 2 == 0 ? Draw.keyWidth(s) + 5 : Draw.width(s, 1) + 12;
    }
}
