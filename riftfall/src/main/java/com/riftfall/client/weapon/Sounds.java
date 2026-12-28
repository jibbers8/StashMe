package com.riftfall.client.weapon;

import com.riftfall.core.Ability;
import com.riftfall.core.Blow;
import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

import java.util.Random;

/** Sounds that belong to a movement, played by each client as it draws the movement so the two never drift apart. */
final class Sounds {
    private static final Random RAND = new Random();

    private Sounds() {}

    static void at(double x, double y, double z, String name, float volume, float pitch) {
        Minecraft.getMinecraft().theWorld.playSound(x, y, z, "riftfall:" + name, volume, pitch * (.92f + RAND.nextFloat() * .16f), false);
    }

    private static void of(Entity e, String name, float volume, float pitch) {
        at(e.posX, e.posY + 1.2, e.posZ, name, volume, pitch);
    }

    static void swing(Entity e, WeaponType t, Blow b, boolean rang) {
        if (rang) of(e, "true", .45f, t.kind == WeaponType.Kind.MELEE ? 1.35f - b.weight * .5f : 1);
        switch (t) {
            case TWIN_FANGS: of(e, "swing_light", .45f, 1.25f); break;
            case OATHBLADE: of(e, "swing", .6f, b.form == Blow.Form.LINE ? 1.25f : 1.05f); break;
            case FROSTBRAND: of(e, "swing_light", .6f, .8f); break;
            case STORM_MACE: of(e, "swing", .6f, .85f); break;
            case WORLDSPLITTER: of(e, "swing_heavy", .7f, 1.1f); break;
            case SOUL_SCYTHE: of(e, "reap", .7f, 1); break;
            case GRAVEHAMMER: of(e, "swing_heavy", .8f, .72f); break;
            case GALEBOW: of(e, "swing_heavy", .5f, 1.3f); break;
            default:
        }
    }

    static void second(Entity e, WeaponType t, int move) {
        if (move == Arms.SECOND) {
            if (t == WeaponType.GALEBOW) of(e, "draw", .7f, 1);
            else if (t == WeaponType.OATHBLADE) of(e, "swing_light", .5f, .7f);
            else if (t == WeaponType.GRAVEHAMMER || t == WeaponType.STORM_MACE) of(e, "swing_heavy", .5f, .6f);
        } else if (move == Arms.LET_GO && t == WeaponType.GRAVEHAMMER) of(e, "swing_heavy", .9f, .8f);
    }

    /** nth counts what has landed this tick. The first is heard, the second half as loud, and any more are one low thump between them. */
    static void impact(double x, double y, double z, float weight, WeaponType t, Ability a, int nth, boolean crit) {
        if (nth > 2) return;
        if (nth == 2) {
            at(x, y, z, "hit_heavy", .6f, .62f);
            return;
        }
        float v = nth == 0 ? 1 : .5f;
        if (crit && nth == 0) at(x, y, z, "true", .6f, .8f);
        if (a != null) {
            skill(x, y, z, weight, a, v);
            return;
        }
        if (t == null) {
            at(x, y, z, "clank", .5f * v, 1);
            return;
        }
        switch (t) {
            case GALEBOW: at(x, y, z, "thunk", (weight > .6f ? 1 : .75f) * v, weight > .8f ? .82f : weight > .6f ? .92f : 1.1f); break;
            case STARWAND: at(x, y, z, "star", .5f * v, 1.2f); break;
            case VOID_REPEATER: at(x, y, z, "hit", .3f * v, 1.5f); break;
            case CINDER_STAFF: at(x, y, z, "hit", .5f * v, .8f); break;
            default:
                if (weight > .7f) at(x, y, z, "hit_heavy", .9f * v, t == WeaponType.GRAVEHAMMER ? .8f : 1.05f);
                else if (weight > .3f) at(x, y, z, t == WeaponType.STORM_MACE ? "zap" : "hit", .8f * v, 1);
                else at(x, y, z, "hit", .5f * v, 1.35f);
        }
        if (nth > 0) return;
        // And what it is made of.
        String edge = t == WeaponType.WORLDSPLITTER ? "edge_wood" : t == WeaponType.FROSTBRAND ? "edge_ice" : t == WeaponType.SOUL_SCYTHE ? "edge_wet" : t == WeaponType.TWIN_FANGS ? "edge_snip" : null;
        if (edge != null) at(x, y, z, edge, .35f, 1);
    }

    /** Most skills have already said what they are. This is only them arriving. */
    private static void skill(double x, double y, double z, float weight, Ability a, float v) {
        switch (a) {
            case VOLLEY:
            case VAULT:
            case ARROW_STORM: at(x, y, z, "thunk", .7f * v, 1.05f); break;
            case SHADOWSTEP:
            case DEATH_BLOSSOM: at(x, y, z, "edge_wet", .6f * v, 1.1f); break;
            case CHAIN_LIGHTNING:
            case TEMPEST: at(x, y, z, "zap", .35f * v, 1.3f); break;
            default: at(x, y, z, weight > .7f ? "hit_heavy" : "hit", .7f * v, .95f);
        }
    }

    /** Lower for each one that went with it. */
    static void kill(double x, double y, double z, int nth) {
        if (nth < 4) at(x, y, z, "cut", nth == 0 ? .9f : .35f, 1 - .06f * nth);
    }
}
