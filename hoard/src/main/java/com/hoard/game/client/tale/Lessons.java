package com.hoard.game.client.tale;

import com.hoard.game.client.Mine;
import com.hoard.game.client.ui.Choices;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.rpg.Family;
import com.hoard.rpg.Spell;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MathHelper;

import org.lwjgl.input.Keyboard;

/** Tells what a key does at the moment it would help, one at a time, and never again once it has been used a few times. */
final class Lessons {
    private static final class Lesson {
        final String id, words;
        final String[] keys;
        /** Presses until it is known; how long it must be held for one to count, in ticks. */
        final int times, held;
        int done, down, shown, told;

        Lesson(String id, int times, int held, String words, String... keys) {
            this.id = id;
            this.times = times;
            this.held = held;
            this.words = words;
            this.keys = keys;
        }
    }

    private static final Lesson[] ALL = {
            new Lesson("walk", 1, 16, "{key.forward} {key.left} {key.back} {key.right}  Walk", "key.forward", "key.left", "key.back", "key.right"),
            new Lesson("drink", 1, 0, "{key.hoard.drink}  Drink, and mend", "key.hoard.drink"),
            new Lesson("strike", 3, 0, "{key.attack}  Strike", "key.attack"),
            new Lesson("shoot", 2, 8, "Hold {key.attack}  Draw, and let go", "key.attack"),
            new Lesson("shove", 1, 0, "{key.use}  Shove it off", "key.use"),
            new Lesson("guard", 1, 6, "Hold {key.use}  Raise the shield", "key.use"),
            new Lesson("sneak", 1, 24, "Hold {key.hoard.sneak}  Creep up. The first blow counts twice", "key.hoard.sneak"),
            new Lesson("sprint", 1, 14, "Hold {key.hoard.sprint}  Sprint", "key.hoard.sprint"),
            new Lesson("prime", 2, 0, "{key.attack}  It burns. Strike it", "key.attack"),
            new Lesson("spell", 2, 0, "{SPELL}  Cast", "key.hoard.spell1", "key.hoard.spell2", "key.hoard.spell3"),
            new Lesson("heavy", 2, 11, "Hold {key.attack}  A heavy blow", "key.attack"),
            new Lesson("parry", 1, 0, "{key.use}  Raise it late, and the blow turns back"),
            new Lesson("swap", 1, 0, "{key.hoard.first} {key.hoard.second}  Change weapons", "key.hoard.first", "key.hoard.second"),
            new Lesson("dragon", 1, 0, "{key.hoard.dragon}  Set your dragon on the one you look at", "key.hoard.dragon"),
            new Lesson("pack", 1, 0, "{key.hoard.pack}  See what you have", "key.hoard.pack"),
            new Lesson("still", 1, 0, "Lost? Stand still, and you are shown the way"),
            new Lesson("map", 1, 0, "{key.hoard.map}  The map", "key.hoard.map"),
    };
    private static int still, wait, road = -1, since;
    private static Lesson now;
    private static float lastHealth;
    private static int hurt = 999, fought = 999;

    private Lessons() {
    }

    static void tick(EntityPlayerSP p) {
        if (!Choices.hints) return;
        EntityFoe near = null;
        double far = 99;
        for (Object o : p.worldObj.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            double d = p.getDistanceToEntity(e);
            if (!e.isDead && e.health01() > 0 && e.knowsUs() && d < far) {
                near = e;
                far = d;
            }
        }
        if (p.getHealth() < lastHealth - .5f) hurt = 0;
        lastHealth = p.getHealth();
        hurt++;
        fought = near != null && far < 24 ? 0 : fought + 1;
        if (wait > 0) wait--;
        if (road != Ours.TALE.step("road")) {
            road = Ours.TALE.step("road");
            since = 0;
        } else since++;
        Lesson best = null;
        for (Lesson l : ALL) {
            if (Choices.knows(l.id)) continue;
            if (count(l)) continue;
            if (best == null && wants(l, p, near, far)) best = l;
        }
        // One that has been shown stays a moment, so that nothing flickers from one to the next.
        if (now != null && best != now && !Choices.knows(now.id) && now.shown < 30 && now.shown > 0 && (near == null || far > 5)) best = now;
        if (best != now) {
            now = best;
            if (now != null) now.shown = 0;
        }
        // Whatever is within reach comes before anything we might teach.
        if (now == null || wait > 0 || Glass.hinted()) return;
        now.shown++;
        if (now.id.equals("still") && now.shown > 90) Choices.learned("still");
        // Ten seconds of it altogether, and it has been read. Only how to drink is worth telling again.
        if (!now.id.equals("drink") && ++now.told > 200) Choices.learned(now.id);
        String w = now.words;
        // On the road it is a pleasure; with somebody after us it is the way out.
        if (now.id.equals("sprint") && near != null) w = "Hold {key.hoard.sprint}  Run clear. In a fight it costs wind";
        if (now.id.equals("guard") && !Mine.KIT.weapon().shield()) w = "Hold {key.use}  Raise your guard";
        if (now.id.equals("prime") && near != null) {
            Blow.Prime on = near.prime();
            if (on == Blow.Prime.CHILLED) w = (Mine.KIT.weapon().family.melee() ? "Hold " : "") + "{key.attack}  It is frozen. Break it";
            else if (on == Blow.Prime.CHARGED) w = "{key.attack}  It is charged. Strike it";
        }
        if (now.id.equals("spell")) for (int i = 2; i >= 0; i--) if (Mine.canCast(i)) w = "{key.hoard.spell" + (i + 1) + "}  " + Mine.KIT.ready(i).name;
        Glass.hint(w);
    }

    /** Whether they have just shown that they know it. Counts from the first time it was shown: in reach of somebody nothing is, and that is where one strikes. */
    private static boolean count(Lesson l) {
        boolean down = false;
        for (String k : l.keys) {
            KeyBinding b = key(k);
            if (b == null) continue;
            // Of two bindings on one key, as Minecraft's own sneaking and ours are, only one is ever told. So the keyboard is asked as well.
            int c = b.getKeyCode();
            if (b.isKeyDown() || c > 0 && c < Keyboard.KEYBOARD_SIZE && Minecraft.getMinecraft().inGameHasFocus && Keyboard.isKeyDown(c)) down = true;
        }
        if (down) l.down++;
        boolean full = l.held == 0 ? l.down == 1 && down : l.down == l.held && down;
        if (!down) l.down = 0;
        if (!full || l.shown == 0 && !l.id.equals("walk") && !l.id.equals("pack") && !l.id.equals("map")) return false;
        if (++l.done < l.times) return false;
        Choices.learned(l.id);
        wait = 14;
        return true;
    }

    private static KeyBinding key(String name) {
        for (KeyBinding k : Minecraft.getMinecraft().gameSettings.keyBindings) if (k.getKeyDescription().equals(name)) return k;
        return null;
    }

    /** Whether there is somebody close by who has not seen us, and who is asleep or looks the other way. */
    private static boolean unaware(EntityPlayerSP p) {
        for (Object o : p.worldObj.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            double d = p.getDistanceToEntity(e);
            if (e.isDead || e.health01() <= 0 || e.knowsUs() || e.mild() || e.kind.boss || d > 18 || !p.canEntityBeSeen(e)) continue;
            double to = Math.toDegrees(Math.atan2(-(p.posX - e.posX), p.posZ - e.posZ));
            if (e.sleeps() || Math.abs(MathHelper.wrapAngleTo180_double(to - e.rotationYaw)) > 100) return true;
        }
        return false;
    }

    private static boolean wants(Lesson l, EntityPlayerSP p, EntityFoe near, double far) {
        boolean armed = !Mine.KIT.bare(), fight = near != null && far < 24;
        Family f = armed ? Mine.KIT.weapon().family : null;
        // In the saddle those keys are the dragon's.
        if (com.hoard.game.client.Pup.riding() && !l.id.equals("drink")) return false;
        // Nor is a great fight a school.
        if (near != null && near.kind.boss && !l.id.equals("drink") && !l.id.equals("spell")) return false;
        // With somebody in our face there is no time to read. Except for one word: to drink, to strike what burns, and after a blow how to stop the next.
        boolean brief = l.id.equals("drink") || l.id.equals("prime") || hurt < 60 && (l.id.equals("guard") || l.id.equals("shove"));
        if (near != null && far < 5 && !brief) return false;
        switch (l.id) {
            case "walk":
                still = p.motionX * p.motionX + p.motionZ * p.motionZ < 1e-4 ? still + 1 : 0;
                return still > 24;
            case "drink": return p.getHealth() < p.getMaxHealth() * .45f && Mine.KIT.flasks > 0;
            case "strike": return armed && f != Family.BOW && near != null && far < (f == Family.STAFF ? 20 : 13);
            case "shoot": return f == Family.BOW && near != null && far < 30;
            case "shove": return armed && !f.melee() && near != null && far < 9;
            case "guard": return armed && f.melee() && near != null && far < 11 && Choices.knows("strike");
            case "prime": return armed && near != null && far < 16 && near.prime() != null && near.prime() != Blow.Prime.NONE;
            case "parry": return f == Family.SWORD && Choices.knows("guard") && near != null && far < 11;
            case "sneak": return armed && f.melee() && (near == null || far > 24) && unaware(p);
            // On the open road first, where there is time to like it.
            case "sprint": return Choices.knows("walk") && !fight && p.moveForward > 0 && since > 200 || armed && near != null && far < 12 && hurt < 100 && Choices.knows("strike");
            case "spell": return near != null && far < 16 && (Mine.canCast(0) || Mine.canCast(1) || Mine.canCast(2));
            case "heavy": return armed && f.melee() && near != null && far < 11 && Choices.knows("strike") && Choices.knows("guard");
            case "swap": return fight && !Mine.KIT.hand[0].isEmpty() && !Mine.KIT.hand[1].isEmpty() && Choices.knows("strike");
            case "dragon": return fight && Ours.stage > 0;
            // The satchel at the edge says it, and at a better moment. It stays in the list so that the key is still counted: the map waits for it.
            case "pack": return false;
            case "still": return fought > 200 && Ours.TALE.step("road") > 3 && since > 380;
            case "map": return fought > 200 && Ours.TALE.step("road") > 5 && Choices.knows("pack");
            default: return false;
        }
    }
}
