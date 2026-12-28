package com.riftfall.client.weapon;

import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;

/** What the player's own hands have been seen to do, for whoever is explaining the controls. Counts only go up. */
public final class Lesson {
    /** Plain blows, blows begun just as the last one landed, second actions, and blows caught on a raised arm. */
    public static int blows, timed, seconds, caught;
    private static float last = -1;
    private static boolean riposte;

    private Lesson() {}

    /** The weapon in hand, or null. */
    public static WeaponType held(Minecraft mc) {
        return Controls.active(mc) ? Hands.of(mc.thePlayer).type : null;
    }

    public static void tick(Minecraft mc) {
        if (!Controls.active(mc)) return;
        Hands h = Hands.of(mc.thePlayer);
        float age = h.age();
        // The clock going backwards is a new move, even if it is the same one again.
        if (h.move >= 0 && (age < last || last < 0)) {
            if (h.move == Arms.SECOND) seconds++;
            else if (h.blow() != null) {
                blows++;
                if (h.rang) timed++;
            }
        }
        last = h.move < 0 ? -1 : age;
        if (h.riposte && !riposte) caught++;
        riposte = h.riposte;
    }
}
