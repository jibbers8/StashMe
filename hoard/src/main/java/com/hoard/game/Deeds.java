package com.hoard.game;

import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.List;

/**
 * Things that have happened, on the server, told to whoever cares: quests, the dragon at our side, the music, the country itself. The one
 * who does a thing tells it here and never asks who is listening.
 */
public final class Deeds {
    public interface Ear {
        /**
         * @param what  one of the words below
         * @param which what it was done to or with: the kind of foe, the name of a place, a thing or a person
         */
        void heard(EntityPlayerMP who, String what, String which);
    }

    public static final String KILLED = "killed", BROKE = "broke", RECKONED = "reckoned", PARRIED = "parried", TOOK = "took", REACHED = "reached", TALKED = "talked", LEARNED = "learned",
            RESTED = "rested", DIED = "died", GREW = "grew", CLEARED = "cleared", FREED = "freed", OPENED = "opened",
            /** One of the great ones of the realm is beaten, see Beaten.LORDS. */
            FELLED = "felled",
            /** Somebody who lies before us has been told what is to become of him, and it can be done: whoever has him in hand tells FELLED or FREED when it is. */
            JUDGED = "judged",
            /** A piece of ground that was fought for is ours: "causeway", "gate" or "court", on the night of the siege. */
            HELD = "held";

    private static final List<Ear> EARS = new ArrayList<Ear>();

    private Deeds() {
    }

    public static void listen(Ear e) {
        EARS.add(e);
    }

    public static void tell(EntityPlayerMP who, String what, String which) {
        for (Ear e : EARS) e.heard(who, what, which);
    }
}
