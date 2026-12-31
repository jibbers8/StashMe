package com.hoard.game.fight;

import com.hoard.game.Hoard;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.world.LandBlock;
import com.hoard.rpg.Spell;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** What spells do to the world, on the server. Where they go and whom they touch, our own eyes have seen already ("spell"). */
final class Magic {
    /** Stone that stands up for a while. */
    private static final class Risen {
        final World w;
        final List<BlockPos> at = new ArrayList<BlockPos>();
        int left;

        Risen(World w, int left) {
            this.w = w;
            this.left = left;
        }
    }

    private static final List<Risen> RISEN = new ArrayList<Risen>();

    private Magic() {
    }

    /** One spell has touched one foe. */
    static void touched(Fighter f, Spell s, EntityFoe to, NBTTagCompound t) {
        float much = Math.max(.1f, Math.min(2.5f, t.getFloat("much")));
        float harm = 0, poise = 0, shove = 0;
        Blow.Prime prime = Blow.Prime.NONE;
        switch (s) {
            case LANCE: harm = 22; poise = 18; shove = 7; prime = Blow.Prime.BURNING; break;
            case RIME: harm = 8; poise = 10; shove = 2; prime = Blow.Prime.CHILLED; break;
            case CHAIN: harm = 14; poise = 12; shove = 1; prime = Blow.Prime.CHARGED; break;
            case UPTHRUST: harm = 14; poise = 26; break;
            case HOOK: harm = 4; poise = 10; break;
            case WARD: harm = 12; poise = 40; shove = 12; break;
            case STARFALL: harm = 95; poise = 110; shove = 13; prime = Blow.Prime.BURNING; break;
            case DOUBLE: harm = 26; poise = 34; shove = 9; break;
            default:
        }
        Blow b = new Blow(f.p, harm * much, poise * much, shove);
        b.at = Combat.vec(t, "a");
        b.way = Combat.vec(t, "w");
        b.part = t.getString("part");
        b.by = s.id;
        b.prime = prime;
        b.heavy = s == Spell.STARFALL || s == Spell.DOUBLE;
        if (s == Spell.LANCE && b.part.toLowerCase(java.util.Locale.ROOT).contains("head")) {
            b.critical = true;
            b.harm *= 1.5f;
        }
        Blow.Outcome o = Combat.strike(to, b);
        if (o == Blow.Outcome.MISSED || o == Blow.Outcome.KILLED) return;
        if (s == Spell.UPTHRUST) to.throwUp(10.5f);
        if (s == Spell.HOOK) to.pull(new Vec3(f.p.posX, f.p.posY, f.p.posZ));
        if (s == Spell.CHAIN) to.hold(.3f);
    }

    /** The ground stands up, so many high and two across, and lies down again. */
    static void rise(World w, double x, double y, double z, int high, int ticks) {
        Risen r = new Risen(w, ticks);
        int bx = (int) Math.floor(x - .5), by = (int) Math.floor(y + .01), bz = (int) Math.floor(z - .5);
        for (int i = 0; i < high; i++)
            for (int j = 0; j < 4; j++) {
                BlockPos p = new BlockPos(bx + (j & 1), by + i, bz + (j >> 1));
                if (!w.isAirBlock(p)) continue;
                w.setBlockState(p, Hoard.LAND.getDefaultState().withProperty(LandBlock.SORT, 1), 2);
                r.at.add(p);
            }
        RISEN.add(r);
    }

    static void tick() {
        for (Iterator<Risen> i = RISEN.iterator(); i.hasNext(); ) {
            Risen r = i.next();
            if (--r.left > 0) continue;
            i.remove();
            for (BlockPos p : r.at) if (r.w.getBlockState(p).getBlock() == Hoard.LAND) r.w.setBlockToAir(p);
        }
    }

    static void forget() {
        RISEN.clear();
    }

    static void cuckoo(Fighter f) {
    }
}
