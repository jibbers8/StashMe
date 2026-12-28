package com.riftfall.client;

import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Rarity;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.RoomType;
import com.riftfall.core.Stat;
import com.riftfall.core.Unlock;
import com.riftfall.core.Weapon;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One thing that can be come across, whatever kind it is: its picture, its name and what it does. */
final class Thing {
    private static final Map<String, List<Thing>> INSIDE = new HashMap<String, List<Thing>>();
    private static final Map<WeaponType, ItemStack> TOOLS = new EnumMap<WeaponType, ItemStack>(WeaponType.class);

    final String name, text;
    /** What sort of thing, in a word or two. */
    final String sort;
    final int color;
    private final String icon;
    private final ItemStack tool;
    /** For a tool, what each hand does. */
    final String[] hands;

    private Thing(String name, String text, String sort, int color, String icon, ItemStack tool, String... hands) {
        this.name = name;
        this.text = text;
        this.sort = sort;
        this.color = color;
        this.icon = icon;
        this.tool = tool;
        this.hands = hands;
    }

    static Thing of(WeaponType w) {
        return new Thing(w.label, w.trait, "tool", Draw.BRASS, null, stack(w), w.primary, w.secondary);
    }

    static Thing of(Ability a) {
        return new Thing(a.label, a.text, "ready every " + Stat.trim(a.cooldown / 20f) + "s", Draw.BRASS, Icons.key(a), null);
    }

    private static Thing of(Boon b) {
        return new Thing(b.name, b.describe(1), b.isDuo() ? b.patron.godName + " and " + b.patron2.godName : b.patron.godName, b.isDuo() ? b.rarity.color : b.patron.color, "boon/" + b.id, null);
    }

    private static Thing of(Relic r) {
        return new Thing(r.name, r.text, r.rarity.label, r.rarity == Rarity.COMMON ? Draw.TALLOW : r.rarity.color, "relic/" + r.id, null);
    }

    static ItemStack stack(WeaponType w) {
        ItemStack s = TOOLS.get(w);
        if (s == null) TOOLS.put(w, s = ItemRiftWeapon.stack(new Weapon(w, Rarity.COMMON, 1)));
        return s;
    }

    /** What comes out when this is grown. */
    static List<Thing> in(Unlock u) {
        List<Thing> l = INSIDE.get(u.id);
        if (l != null) return l;
        l = new ArrayList<Thing>();
        for (String h : u.holds)
            if (u.kind == Unlock.Kind.TOOL && named(WeaponType.values(), h) != null) l.add(of((WeaponType) named(WeaponType.values(), h)));
            else if (u.kind == Unlock.Kind.SKILLS && named(PlayerClass.values(), h) != null) {
                for (Ability a : ((PlayerClass) named(PlayerClass.values(), h)).abilities) if (a.slot < 2) l.add(of(a));
            } else if (Boons.get(h) != null) l.add(of(Boons.get(h)));
            else if (Relics.get(h) != null) l.add(of(Relics.get(h)));
        // Anything else is not a thing that can be held, so it says what it is itself, once, with whatever picture there is of it.
        if (l.isEmpty()) l.add(new Thing(u.label, u.text, u.kind == Unlock.Kind.HELP ? "from now on" : "", Draw.VERDIGRIS_LIGHT, picture(u), null));
        INSIDE.put(u.id, l);
        return l;
    }

    private static Enum<?> named(Enum<?>[] all, String name) {
        for (Enum<?> e : all) if (e.name().equals(name)) return e;
        return null;
    }

    /** Places whose picture goes by another name: what is on their own cards. */
    private static final String[][] PLACES = {{"RAFFLE", "choice/bet"}, {"POOL", "choice/dive"}, {"EXCHANGE", "choice/trade"}, {"PARCEL", "choice/coffin"}, {"BOUNTY", "ELITE"}};

    /** An icon, or the name of a kind of room, whose mark it then gets. */
    private static String picture(Unlock u) {
        for (String[] x : PLACES) if (u.holds.contains(x[0])) return x[1];
        List<String> ids = new ArrayList<String>(u.holds);
        ids.add(u.id);
        for (String id : ids)
            for (String in : new String[] {"help/", "choice/", ""}) if (Icons.exists(in + id.toLowerCase(Locale.ROOT))) return in + id.toLowerCase(Locale.ROOT);
        for (String id : ids) if (named(RoomType.values(), id.toUpperCase(Locale.ROOT)) != null) return id.toUpperCase(Locale.ROOT);
        return RoomType.EVENT.name();
    }

    /** x and y are the top left corner. dim is how much of its colour it has, 0 to 1. */
    void draw(float x, float y, float size, float dim) {
        if (tool == null) {
            int c = (int) (255 * Draw.clamp(dim, 0, 1));
            RoomType room = (RoomType) named(RoomType.values(), icon);
            if (room != null) Draw.roomMark(room, x, y, size, Draw.mix(0, room.color, Draw.clamp(dim, 0, 1)));
            else Icons.named(icon, x, y, size, c << 16 | c << 8 | c, 1);
        } else {
            Draw.item(tool, x, y, size / 16, dim);
            // The parts of it that give light do not care how dark it is, so they are put behind smoked glass.
            if (dim < 1) Draw.rect(x, y, size, size, Draw.argb(0x0E1311, .75f * (1 - dim)));
        }
    }

    boolean tool() {
        return tool != null;
    }

    List<String> tip() {
        return Arrays.asList(name, sort, text);
    }
}
