package com.hoard.game.client.ui;

import com.hoard.engine.glass.Hud;
import com.hoard.engine.glass.Inks;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * What our blows cost them, in numbers that jump out of the wound. The server says how much, so that it is the truth with everything in it.
 * How large one is says how much of somebody it was, its colour what did it. What goes on by itself, like a fire, is one number that grows.
 */
final class Tally {
    private static final class Number {
        final Hud.Word word = new Hud.Word();
        int on;
        String by = "";
        boolean small;
        float much;
        double x, y, z;
    }

    private static final List<Number> ALL = new ArrayList<Number>();
    /** To which side the last one went. The next goes to the other. */
    private static int side = 1;

    private Tally() {
    }

    static void register() {
        Wire.onClient("cost", Tally::cost);
    }

    static void clear() {
        ALL.clear();
    }

    static int colour(Blow.Prime p, int or) {
        return p == Blow.Prime.BURNING ? 0xFFFF9A3C : p == Blow.Prime.CHILLED ? 0xFF9BE2F8 : p == Blow.Prime.CHARGED ? 0xFFFFF27A : or;
    }

    /** What does harm without a hand: fire, cold, lightning, or anything else. */
    private static int own(String by) {
        if (by.equals("burn") || by.equals("erupt") || by.equals("blast") || by.equals("tallow") || by.equals("dragon") || by.equals("lance") || by.equals("starfall")) return 0xFFFFB878;
        if (by.equals("shatter") || by.equals("stop") || by.equals("rime")) return 0xFFC2ECF8;
        return by.equals("arc") || by.equals("chain") ? 0xFFFFF6AE : 0xFFD8CDB4;
    }

    private static void cost(NBTTagCompound t) {
        Blow.Prime had = Blow.Prime.values()[Math.max(0, Math.min(3, t.getByte("had")))];
        boolean hand = t.getBoolean("hand"), heavy = t.getBoolean("heavy"), good = t.getBoolean("good"), end = t.getBoolean("end"), great = good || end || had != Blow.Prime.NONE;
        if (Choices.numbers == 0 || Choices.numbers == 1 && !great) return;
        float harm = t.getFloat("harm");
        int on = t.getInteger("on");
        String by = t.getString("by");
        boolean small = !hand && !great && harm < 9;
        Number n = null;
        if (small) for (Number o : ALL) if (o.small && o.on == on && o.by.equals(by) && o.word.age < .55f) n = o;
        if (n == null) {
            n = new Number();
            n.on = on;
            n.by = by;
            n.small = small;
            side = -side;
            n.word.aside = side * (34 + (float) Math.random() * 30);
            ALL.add(n);
            if (ALL.size() > 20) ALL.remove(0);
        } else n.word.age *= .35f;
        n.much += harm;
        n.x = t.getDouble("ax");
        n.y = t.getDouble("ay") + .25;
        n.z = t.getDouble("az");
        // A scratch on an ogre is small, however good the sword.
        Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(on);
        float part = e instanceof EntityFoe ? Math.min(1, harm / Math.max(1, ((EntityFoe) e).kind.health)) : .2f;
        float size = small ? .62f : .8f + .5f * (float) Math.sqrt(part) + (heavy ? .15f : 0) + (great ? .25f : 0) + (end ? .5f : 0);
        n.word.size = Math.max(n.word.size, t.getBoolean("last") && !small ? size + .2f : size);
        n.word.life = small ? .8f : great || t.getBoolean("last") ? 1.15f : .85f;
        n.word.since = 0;
        n.word.colour = colour(had, end ? 0xFFFF6A4A : good ? Inks.FLAME : hand ? Inks.PALE : own(by));
        n.word.text = Math.max(1, Math.round(n.much)) + (good || end ? "!" : "");
    }

    /** Puts them where they are on the glass now. */
    static void fill(List<Hud.Word> words, float step) {
        for (Iterator<Number> i = ALL.iterator(); i.hasNext(); ) {
            Number n = i.next();
            n.word.age += step;
            n.word.since += step;
            if (n.word.age >= n.word.life) {
                i.remove();
                continue;
            }
            float[] at = Glass.see(n.x, n.y, n.z);
            if (at[2] < .3f || at[2] > 48) continue;
            n.word.x = at[0];
            n.word.y = at[1];
            words.add(n.word);
        }
    }
}
