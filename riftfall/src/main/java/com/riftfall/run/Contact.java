package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Fx;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.entity.player.EntityPlayerMP;

/** Tells everybody that something of a player's has landed: where, how hard, with what, and how well it went. */
final class Contact {
    /** In one tick, from one player. The rest of a crowd is told by its numbers. */
    private static final int WEAPON = 8, SKILL = 4;

    private Contact() {}

    /** On the side of the enemy that faces fromX, fromZ. */
    static void on(RunPlayer p, EntityRiftMob m, double fromX, double fromY, double fromZ, float weight, int what, int flags) {
        boolean kill = (flags & Fx.KILL) != 0;
        if (!spend(p, (what >= Fx.SKILLS ? SKILL : WEAPON) + (kill ? 3 : 0))) return;
        double dx = fromX - m.posX, dz = fromZ - m.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), k = Math.min(m.width / 2, d);
        double y = Math.max(m.posY + m.height * .25, Math.min(m.posY + m.height * .85, fromY));
        send(p, m.posX + dx / d * k, y, m.posZ + dz / d * k, weight, what, flags);
    }

    static void on(RunPlayer p, EntityRiftMob m, float weight, int what, int flags) {
        EntityPlayerMP e = p.entity();
        on(p, m, e.posX, e.posY + 1.2, e.posZ, weight, what, flags);
    }

    /** From an ability rather than from the weapon itself. */
    static void skill(RunPlayer p, EntityRiftMob m, Ability a, float weight, int flags) {
        on(p, m, weight, Fx.SKILLS + a.ordinal(), flags | Fx.FAR);
    }

    static void send(RunPlayer p, double x, double y, double z, float weight, int what, int flags) {
        Show.at(p.run, Fx.IMPACT, x, y, z).size(weight, what < 0 ? what : what + Fx.FLAGS * flags).facing(p.entity().rotationYaw, 0).color(p.entity().getEntityId()).send();
    }

    private static boolean spend(RunPlayer p, int most) {
        if (p.contactAt != p.run.time) {
            p.contactAt = p.run.time;
            p.contacts = 0;
        }
        return p.contacts++ < most;
    }
}
