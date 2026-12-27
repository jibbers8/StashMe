package com.riftfall.client.weapon;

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
        Minecraft.getMinecraft().theWorld.playSound(x, y, z, "riftfall:" + name, volume, pitch * (.96f + RAND.nextFloat() * .08f), false);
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

    static void impact(double x, double y, double z, float weight, WeaponType t) {
        if (t == null) at(x, y, z, "clank", .5f, 1);
        else if (weight > .7f) at(x, y, z, "hit_heavy", .9f, t == WeaponType.GRAVEHAMMER ? .8f : 1.05f);
        else if (weight > .3f) at(x, y, z, t == WeaponType.STORM_MACE ? "hit_bronze" : "hit", .8f, 1);
        else at(x, y, z, "hit", .5f, 1.35f);
    }
}
