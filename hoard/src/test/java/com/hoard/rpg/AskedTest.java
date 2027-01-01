package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AskedTest {
    /** All that the scenes by the way ask for, as they ask for it. */
    @Test
    public void whatTheScenesNeed() {
        for (String s : new String[]{"trust", "aside.oak", "aside.chalk.turned", "aside.duel.knight first", "helped.cart", "play.deer", "play.thief", "found.mill", "wolves.know"}) assertTrue(s, Asked.flag(s));
        for (String s : new String[]{"aside oak", "aside door"}) assertTrue(s, Asked.found(s));
        Asked a = new Asked();
        for (String s : new String[]{"wolf", "wolf", "wolf", "goblin cutter", "goblin cutter", "ogre"}) assertTrue(s, a.rouse(s, 5));
    }

    @Test
    public void andNothingOfTheStorys() {
        for (String s : new String[]{"freed.hawthorn", "dawn", "chest.1", "got.oak", "bought.smith.weapon.floe", "said.x", "", "aside.", "aside.oak\nf freed.kiln", "play.x\n"}) assertFalse(s, Asked.flag(s));
        for (String s : new String[]{"", "oak", "lodger", "aside oak\nf dawn", "aside oak:1:2"}) assertFalse(s, Asked.found(s));
    }

    @Test
    public void nobodyCallsAnArmyOrADragon() {
        Asked a = new Asked();
        for (String s : new String[]{"hawthorn", "vesper", "troll", ""}) assertFalse(s, a.rouse(s, 0));
        for (int i = 0; i < 6; i++) assertTrue(a.rouse("wolf", 0));
        assertFalse(a.rouse("wolf", 1));
        assertTrue(a.rouse("wolf", 16));
        assertFalse(a.rouse("wolf", 17));
    }

    @Test
    public void numbers() {
        assertTrue(Asked.fine(0) && Asked.fine(-4000) && Asked.fine(3e7));
        for (double d : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 1e300}) assertFalse("" + d, Asked.fine(d));
    }
}
