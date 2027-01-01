package com.hoard.rpg;

import com.hoard.rpg.story.Gifts;
import com.hoard.rpg.story.Wayside;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The knight against the tree, and the handcart. */
public class WaysideTest {
    private final Set<String> flags = new HashSet<String>();

    private Wayside.Knight knight() {
        return Wayside.knight(flags::contains);
    }

    @Test
    public void helpedHeIsAtTheCastle() {
        assertFalse("there is nothing to give him", Wayside.gives(flags::contains, 0));
        assertTrue(Wayside.gives(flags::contains, 1));
        flags.add("knight.helped");
        assertFalse("he has had one", Wayside.gives(flags::contains, 3));
        assertEquals(Wayside.Knight.WAITS, knight());
        flags.add("play.knight");
        assertEquals(Wayside.Knight.WAITS, knight());
        flags.add("got.knight");
        assertEquals(Wayside.Knight.HOME, knight());
    }

    @Test
    public void walkedPastHeLeavesHisHelmet() {
        assertEquals(Wayside.Knight.TREE, knight());
        flags.add("play.knight");
        assertEquals(Wayside.Knight.HELMET, knight());
        assertFalse("it is too late", Wayside.gives(flags::contains, 3));
    }

    /** The ring begins the counting of the forty, unless that is over. */
    @Test
    public void hisRingIsOnlyForWhoeverIsStillCounting() {
        List<String> all = Arrays.asList(Wayside.brings(Gifts.of("knight"), false));
        assertTrue(all.contains("give:item.ring") && all.contains("begin:forty") && all.contains("give:charm.cork"));
        assertEquals(Arrays.asList("give:charm.cork"), Arrays.asList(Wayside.brings(Gifts.of("knight"), true)));
    }

    @Test
    public void everyThirdFlaskStays() {
        int gone = 0;
        for (int i = 1; i <= 9; i++) {
            if (!Wayside.stays(true, i)) gone++;
            assertFalse(Wayside.stays(false, i));
        }
        assertEquals(6, gone);
    }

    @Test
    public void theHandcartHasThreeThings() {
        List<Shops.Ware> l = Shops.in(Wayside.CART);
        assertEquals(3, l.size());
        for (Shops.Ware w : l) assertTrue(w.id, w.once() || w.id.startsWith("charm."));
    }

    /** Neither of them is behind anything that is shut. */
    @Test
    public void bothStandWhereOneCanGo() {
        for (double[] a : new double[][]{{842.5, 524.5}, {571.5, 650.5}, {524.5, 505.5}}) for (Locks l : Locks.values()) assertFalse(l.in(a[0], a[1]));
    }
}
