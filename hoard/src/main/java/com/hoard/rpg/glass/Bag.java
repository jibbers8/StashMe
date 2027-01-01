package com.hoard.rpg.glass;

import com.hoard.rpg.Charm;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;
import com.hoard.rpg.story.Tale;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All a page needs to know of us, and how it asks for a change. Filled in again whenever anything is different. */
public final class Bag {
    public interface Asks {
        /** equip, wear, charm, ready, learn, unlearn, upgrade: see "kit.do". */
        void ask(String what, String id, int slot);

        void buy(String shop, String id);

        void follow(String quest);

        /** Off to another hearth. */
        void go(int hearth);

        /** Falls asleep beside this hearth, and has it out with a dragon that is dead once more. */
        default void dream(String dragon, int hearth) {
        }
    }

    public final Map<String, Integer> weapons = new LinkedHashMap<String, Integer>();
    public String[] hand = {"", ""}, worn = {"", "", ""}, ready = {"", "", ""};
    public int held, points, ends, flasks, flasksMost;
    public String armour = "quilt";
    public final List<String> armours = new ArrayList<String>();
    public final Collection<Charm> charms = new ArrayList<Charm>();
    public final Collection<Spell> spells = new ArrayList<Spell>();
    public final Collection<Skill> skills = new ArrayList<Skill>();
    public Tale tale = new Tale();
    /** Where we are and which way we face, for the map. */
    public double x, z;
    public float yaw;
    /** What our dragon is called, and how far it has grown; 0 while there is none. */
    public String dragon = "";
    public int stage;
    /** Where the quest is, or null. */
    public double[] way;
    public Asks asks;

    public int level(String weapon) {
        Integer n = weapons.get(weapon);
        return n == null ? 0 : n;
    }
}
