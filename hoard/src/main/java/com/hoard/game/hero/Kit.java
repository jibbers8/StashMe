package com.hoard.game.hero;

import com.hoard.game.net.Wire;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * What we carry, wear and know. The server's is the truth and is kept on the page "kit"; the client has one like it in
 * {@code client.Mine}, sent whole whenever anything changes. Change it on the server, then call {@link #changed()}.
 */
public final class Kit {
    /** id to how often the smith has seen it. */
    public final Map<String, Integer> weapons = new LinkedHashMap<String, Integer>();
    /** The two we carry, "" for none, and which of them is out. */
    public final String[] hand = {"", ""};
    public int held;
    public String armour = "quilt";
    public final Set<String> armours = new LinkedHashSet<String>();
    public final Set<Charm> charms = EnumSet.noneOf(Charm.class);
    public final String[] worn = {"", "", ""};
    public final Set<Spell> spells = EnumSet.noneOf(Spell.class);
    public final String[] ready = {"", "", ""};
    public final Set<Skill> skills = EnumSet.noneOf(Skill.class);
    public int points;
    /** Candle-ends, which are what money is here. */
    public int ends;
    public int flasks = 3, flasksMost = 3;
    public final Map<String, Integer> items = new LinkedHashMap<String, Integer>();
    /** What a later version of the game has put there and this one does not know, "charm.x", with its level: carried along, so that it is there when the later one comes back. */
    private final Map<String, Integer> strange = new LinkedHashMap<String, Integer>();
    private EntityPlayerMP owner;

    /** The one the fight goes by: there is only ever one. */
    public static Kit of(EntityPlayerMP p) {
        return com.hoard.game.fight.Fighter.of(p).kit;
    }

    public static Kit load(EntityPlayerMP p) {
        Kit k = new Kit();
        NBTTagCompound t = Hero.of(p).page("kit");
        if (t.hasKey("hand")) k.read(t);
        else {
            k.armours.add("quilt");
        }
        k.owner = p;
        return k;
    }

    // ---- asking

    public Weapon weapon() {
        return Weapons.of(hand[held]);
    }

    /** Nothing in the hand but the hand. */
    public boolean bare() {
        return hand[held].isEmpty();
    }

    public int level() {
        return level(hand[held]);
    }

    public int level(String weapon) {
        Integer n = weapons.get(weapon);
        return n == null ? 0 : n;
    }

    public Armour armour() {
        return Armour.of(armour);
    }

    public boolean wears(Charm c) {
        return c.id.equals(worn[0]) || c.id.equals(worn[1]) || c.id.equals(worn[2]);
    }

    public boolean wears(Armour a) {
        return a.id.equals(armour);
    }

    public boolean knows(Skill s) {
        return skills.contains(s);
    }

    public Spell ready(int slot) {
        return Spell.of(ready[slot]);
    }

    // ---- changing, on the server

    /** A weapon, a charm, a spell, a suit of armour or anything else, by its id. What fits an empty place goes straight into it. */
    public void gain(String id) {
        Spell s = Spell.of(id);
        Charm c = Charm.of(id);
        if (Weapons.has(id)) {
            if (!weapons.containsKey(id)) weapons.put(id, 0);
            if (hand[0].isEmpty()) hand[0] = id;
            else if (hand[1].isEmpty() && !hand[0].equals(id)) hand[1] = id;
        } else if (s != null) {
            spells.add(s);
            for (int i = 0; i < 3; i++) if (ready[i].isEmpty() && !isReady(id)) ready[i] = id;
        } else if (c != null) {
            charms.add(c);
            for (int i = 0; i < 3; i++) if (worn[i].isEmpty() && !wears(c)) worn[i] = id;
        } else if (Armour.of(id).id.equals(id)) armours.add(id);
        else items.put(id, items(id) + 1);
    }

    private boolean isReady(String id) {
        return id.equals(ready[0]) || id.equals(ready[1]) || id.equals(ready[2]);
    }

    public int items(String id) {
        Integer n = items.get(id);
        return n == null ? 0 : n;
    }

    /** False, and nothing is taken, if there are not that many. */
    public boolean spend(String id, int n) {
        if (items(id) < n) return false;
        if (items(id) == n) items.remove(id);
        else items.put(id, items(id) - n);
        return true;
    }

    /** Puts a weapon in one of the two places. If it is in the other, they change places. */
    public void equip(int slot, String id) {
        if (slot < 0 || slot > 1 || !weapons.containsKey(id)) return;
        if (hand[1 - slot].equals(id)) hand[1 - slot] = hand[slot];
        hand[slot] = id;
        if (hand[held].isEmpty()) held = slot;
    }

    public void wear(String id) {
        if (armours.contains(id)) armour = id;
    }

    public void charm(int slot, String id) {
        if (slot < 0 || slot > 2 || !id.isEmpty() && !charms.contains(Charm.of(id))) return;
        for (int i = 0; i < 3; i++) if (!id.isEmpty() && worn[i].equals(id)) worn[i] = worn[slot];
        worn[slot] = id;
    }

    public void ready(int slot, String id) {
        if (slot < 0 || slot > 2 || !id.isEmpty() && !spells.contains(Spell.of(id))) return;
        for (int i = 0; i < 3; i++) if (!id.isEmpty() && ready[i].equals(id)) ready[i] = ready[slot];
        ready[slot] = id;
    }

    public boolean learn(String id) {
        Skill s = Skill.of(id);
        if (s == null || points < 1 || !s.open(skills)) return false;
        points--;
        skills.add(s);
        return true;
    }

    /** Everything that has been learned is given back, to be learned differently. */
    public void unlearn() {
        points += skills.size();
        skills.clear();
    }

    /** What the smith wants for making it better than this, in candle-ends. Less once there is fire again. */
    public static int price(int level, boolean fire) {
        int n = 60 + 70 * level + 25 * level * level;
        return fire ? n * 3 / 5 : n;
    }

    public boolean upgrade(String id, boolean fire) {
        int n = level(id);
        if (!weapons.containsKey(id) || n >= Weapon.MOST || ends < price(n, fire)) return false;
        ends -= price(n, fire);
        weapons.put(id, n + 1);
        return true;
    }

    /** Keeps it, and tells the client. */
    public void changed() {
        NBTTagCompound t = Hero.of(owner).page("kit");
        for (Object k : t.getKeySet().toArray()) t.removeTag((String) k);
        write(t);
        Wire.to(owner, "kit", (NBTTagCompound) t.copy());
    }

    // ---- as a tag

    public void write(NBTTagCompound t) {
        t.setTag("weapons", counts(weapons));
        t.setString("hand", hand[0]);
        t.setString("other", hand[1]);
        t.setInteger("held", held);
        t.setString("armour", armour);
        t.setTag("armours", list(armours));
        t.setTag("charms", ids(charms));
        t.setTag("worn", list(java.util.Arrays.asList(worn)));
        t.setTag("spells", ids(spells));
        t.setTag("ready", list(java.util.Arrays.asList(ready)));
        t.setTag("skills", ids(skills));
        t.setInteger("points", points);
        t.setInteger("ends", ends);
        t.setInteger("flasks", flasks);
        t.setInteger("flasksMost", flasksMost);
        t.setTag("items", counts(items));
        if (!strange.isEmpty()) t.setTag("strange", counts(strange));
    }

    public void read(NBTTagCompound t) {
        counts(t.getCompoundTag("weapons"), weapons);
        hand[0] = t.getString("hand");
        hand[1] = t.getString("other");
        held = t.getInteger("held") & 1;
        armour = t.getString("armour");
        armours.clear();
        armours.addAll(strings(t, "armours"));
        charms.clear();
        counts(t.getCompoundTag("strange"), strange);
        for (String s : strings(t, "charms")) if (Charm.of(s) != null) charms.add(Charm.of(s));
        else strange.put("charm." + s, 1);
        spells.clear();
        for (String s : strings(t, "spells")) if (Spell.of(s) != null) spells.add(Spell.of(s));
        else strange.put("spell." + s, 1);
        skills.clear();
        int lost = 0;
        for (String s : strings(t, "skills")) if (Skill.of(s) != null) skills.add(Skill.of(s));
        // One that a later version has done away with gives its point back.
        else lost++;
        three(t, "worn", worn);
        three(t, "ready", ready);
        points = t.getInteger("points") + lost;
        ends = t.getInteger("ends");
        flasks = t.getInteger("flasks");
        flasksMost = t.getInteger("flasksMost");
        counts(t.getCompoundTag("items"), items);
        // What a later version has done away with leaves our hands empty, and nothing worse.
        for (java.util.Iterator<Map.Entry<String, Integer>> i = weapons.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<String, Integer> w = i.next();
            if (Weapons.has(w.getKey())) continue;
            strange.put("weapon." + w.getKey(), w.getValue());
            i.remove();
        }
        for (java.util.Iterator<Map.Entry<String, Integer>> i = strange.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<String, Integer> o = i.next();
            String id = o.getKey().substring(o.getKey().indexOf('.') + 1);
            if (o.getKey().startsWith("weapon.") && Weapons.has(id)) weapons.put(id, Math.max(o.getValue(), level(id)));
            else if (o.getKey().startsWith("charm.") && Charm.of(id) != null) charms.add(Charm.of(id));
            else if (o.getKey().startsWith("spell.") && Spell.of(id) != null) spells.add(Spell.of(id));
            else continue;
            i.remove();
        }
        for (int i = 0; i < 2; i++) if (!weapons.containsKey(hand[i])) hand[i] = "";
        for (int i = 0; i < 3; i++) {
            if (Charm.of(worn[i]) == null) worn[i] = "";
            if (Spell.of(ready[i]) == null) ready[i] = "";
        }
        if (!armours.isEmpty() && !armours.contains(armour)) armour = armours.iterator().next();
        if (hand[held].isEmpty()) held = 1 - held;
    }

    private static void three(NBTTagCompound t, String key, String[] into) {
        NBTTagList l = t.getTagList(key, 8);
        for (int i = 0; i < 3; i++) into[i] = i < l.tagCount() ? l.getStringTagAt(i) : "";
    }

    private static Collection<String> strings(NBTTagCompound t, String key) {
        NBTTagList l = t.getTagList(key, 8);
        Collection<String> r = new java.util.ArrayList<String>();
        for (int i = 0; i < l.tagCount(); i++) r.add(l.getStringTagAt(i));
        return r;
    }

    private static NBTTagList list(Iterable<String> all) {
        NBTTagList l = new NBTTagList();
        for (String s : all) l.appendTag(new NBTTagString(s));
        return l;
    }

    private static NBTTagList ids(Collection<?> all) {
        NBTTagList l = new NBTTagList();
        for (Object o : all) l.appendTag(new NBTTagString(((Enum<?>) o).name().toLowerCase(java.util.Locale.ROOT)));
        return l;
    }

    private static NBTTagCompound counts(Map<String, Integer> m) {
        NBTTagCompound t = new NBTTagCompound();
        for (Map.Entry<String, Integer> e : m.entrySet()) t.setInteger(e.getKey(), e.getValue());
        return t;
    }

    private static void counts(NBTTagCompound t, Map<String, Integer> into) {
        into.clear();
        for (Object k : t.getKeySet()) into.put((String) k, t.getInteger((String) k));
    }
}
