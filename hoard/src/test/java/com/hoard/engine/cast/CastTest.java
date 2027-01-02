package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

import org.junit.Test;

import java.lang.management.ManagementFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Everybody can be made, everything they do can be done from beginning to end, and nobody ends up nowhere. */
public class CastTest {
    static final String[] EVERYBODY = {
            "goblin cutter", "goblin shield", "goblin archer", "goblin drummer", "goblin lobber", "goblin miner", "wolf", "ice wolf", "boar", "ogre", "bones", "bones archer", "drowned",
            "candle wight", "leech hound", "will o wisps", "frost imp", "hollow armour", "armour captain", "stone troll", "gilded knight", "gilded archer", "gilded champion", "sun cultist",
            "gilded pike", "gilded lamp", "crown guard", "crown bowman", "leaving billman", "leaving bowman", "marrow shieldman", "marrow hammerman", "fenn spear", "fenn knight", "fenn aunt", "fenn bride", "fenn captain", "fenn fiddler", "fenn pedlar", "fenn steward", "fenn tides", "fenn.aunt", "fenn.bride", "fenn.captain", "fenn.fiddler", "fenn.pedlar", "fenn.steward", "fenn.tides", "siege ladder", "portcullis", "kiln bars",
            "hedge mage", "crow", "deer", "stag", "horse", "sheep", "chicken", "cat", "hare", "fox", "owl", "heron", "frog", "duck", "duckling", "goose", "swallow", "fish", "moths", "queen", "wizard", "reeve", "child", "smith", "chandler", "innkeep", "goblin.cook", "beekeeper",
            "ferryman", "ghost.knight", "ghost.queue", "ghost.wilf", "sexton", "miner", "penn", "keeper", "groom", "townsman 1", "townsman 5", "townswoman 1", "townswoman 5",
            "hald", "pell", "runa", "picket", "davy", "wenna", "guest 1", "guest 2", "sorrel", "orla", "fenn", "amaranth", "gilded mirror", "forty", "hold.dob", "hold.coyle", "hold.pim", "hold.ned", "hold.nell", "hold.hobb", "hold.sim", "hold.ada", "hold.davy", "hold.tam", "hold.jem", "hero coat sword", "hero quilt sword", "hero plate great", "hero rustleaf bow", "hero chandler staff", "hero drowned knives", "hero slag sword candlewright"};

    private static void sound(String who, Pose p, float far) {
        for (int b = 0; b < p.at.length; b++)
            for (int i = 0; i < 16; i++) {
                float v = p.at[b][i];
                assertTrue(who + ": " + p.model.bones.get(b).name + " is at " + v, v == v && Math.abs(v) < (i < 12 ? 40 : far));
            }
    }

    @Test
    public void everybodyIsHere() {
        for (String n : EVERYBODY) {
            Role r = Roster.role(n);
            assertNotNull(n, r);
            Size s = r.size();
            assertTrue(n, s.width > 0 && s.height > 0 && s.eyes <= s.height);
            for (Size.Part p : s.parts) assertTrue(n + " has no " + p.bone, r.model().has(p.bone));
        }
    }

    @Test
    public void everyActCanBeDone() {
        for (String n : EVERYBODY) {
            Role r = Roster.role(n);
            Pose p = new Pose(r.model());
            Act last = null;
            for (Act a : r.acts()) {
                assertTrue(n + " " + a.name, a.end > 0);
                Motion m = new Motion();
                m.was = last;
                m.wasTime = .2f;
                for (float t = 0; t <= a.end; t += 1 / 30f) {
                    m.time = 5 + t;
                    m.act = a;
                    m.actTime = t;
                    m.wasLeft = Math.max(0, 1 - t * 6);
                    r.pose(p, m);
                    sound(n + ", " + a.name, p, 500);
                }
                last = a;
            }
        }
    }

    @Test
    public void whateverHappensToThem() {
        for (String n : EVERYBODY) {
            Role r = Roster.role(n);
            Pose p = new Pose(r.model());
            Motion m = new Motion();
            for (int i = 0; i < 400; i++) {
                m.time = i / 30f;
                m.mood = i / 50;
                m.moodIn = i % 50 / 50f;
                m.forward = i % 90 / 12f;
                m.left = i % 40 / 10f - 2;
                m.turning = i % 60 * 6 - 180;
                m.lookYaw = i % 70 * 5 - 170;
                m.struck = Math.max(0, 1 - i % 30 / 10f);
                m.struckYaw = i * 37 % 360;
                m.broken = i > 200 && i < 260 ? 1 : 0;
                m.grounded = i % 100 < 70;
                m.dead = i > 360 ? (i - 360) / 30f : -1;
                r.pose(p, m);
                sound(n, p, 500);
            }
        }
    }

    /** Forty of them on the screen at sixty pictures a second must leave nothing behind for the collector. */
    @Test
    public void movingLeavesNothingBehind() {
        com.sun.management.ThreadMXBean told = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long me = Thread.currentThread().getId();
        for (String n : EVERYBODY) {
            Role r = Roster.role(n);
            Pose p = new Pose(r.model());
            Motion m = new Motion();
            Act a = r.acts().length == 0 ? null : r.acts()[0];
            long before = 0, each = Long.MAX_VALUE;
            // Until the machine has made its own code of it, it leaves a little of its own; on a busy one that takes longer. What is really left behind is left every time.
            for (int i = 0; i < 9200 && each >= 40; i++) {
                if (i >= 1200 && i % 1000 == 200) {
                    if (i > 1200) each = (told.getThreadAllocatedBytes(me) - before) / 1000;
                    before = told.getThreadAllocatedBytes(me);
                }
                m.time = i / 60f;
                m.act = a != null && i % 120 < 60 ? a : null;
                m.actTime = i % 120 / 60f;
                m.forward = i % 200 / 50f;
                r.pose(p, m);
            }
            assertTrue(n + " leaves " + each + " bytes a picture", each < 40);
        }
    }

    @Test
    public void nobodyIsMadeTwice() {
        assertEquals(Roster.role("wolf"), Roster.role("wolf"));
    }
}
