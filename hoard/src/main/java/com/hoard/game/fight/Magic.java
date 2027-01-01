package com.hoard.game.fight;

import com.hoard.game.Hoard;
import com.hoard.game.foe.Camps;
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
    static void touched(Fighter f, Spell s, EntityFoe to, NBTTagCompound t, float much) {
        much = Math.max(.1f, much);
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
        // What burns, and what throws sparks, does so for whatever stands beside them too.
        if (s == Spell.STARFALL) Camps.jolt(to.worldObj, to.posX, to.posY + .2, to.posZ, 3.2);
        else if (prime == Blow.Prime.BURNING || prime == Blow.Prime.CHARGED) Camps.spark(to.worldObj, to.posX, to.posY + .2, to.posZ, 1.1 + to.width / 2);
        b.heavy = s == Spell.STARFALL || s == Spell.DOUBLE;
        if (s == Spell.LANCE && b.part.toLowerCase(java.util.Locale.ROOT).contains("head")) {
            b.critical = true;
            b.harm *= 1.5f;
        }
        Blow.Outcome o = Combat.strike(to, b);
        if (o == Blow.Outcome.MISSED || o == Blow.Outcome.KILLED) return;
        if (s == Spell.UPTHRUST) to.throwUp(f.p, 10.5f);
        if (s == Spell.HOOK) to.pull(f.p, new Vec3(f.p.posX + f.p.getLookVec().xCoord * 1.6, f.p.posY, f.p.posZ + f.p.getLookVec().zCoord * 1.6));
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
                // A friend may stand there, and nobody is walled in. Whoever raises it under himself is above these already.
                if (i < 2 && !w.getEntitiesWithinAABB(net.minecraft.entity.player.EntityPlayer.class, new net.minecraft.util.AxisAlignedBB(p, p.add(1, 1, 1))).isEmpty()) continue;
                w.setBlockState(p, Hoard.LAND.getDefaultState().withProperty(LandBlock.SORT, 1), 2);
                r.at.add(p);
                // Should the world end while it stands, the block itself still knows when it was to go.
                w.scheduleUpdate(p, Hoard.LAND, ticks + 2);
            }
        RISEN.add(r);
        // Under a fire it is a shovel.
        Camps.jolt(w, x, y, z, 1.2);
    }

    static void tick() {
        lances();
        domes();
        patches();
        for (Iterator<Risen> i = RISEN.iterator(); i.hasNext(); ) {
            Risen r = i.next();
            if (--r.left > 0) continue;
            i.remove();
            for (BlockPos p : r.at) if (r.w.getBlockState(p).getBlock() == Hoard.LAND) r.w.setBlockToAir(p);
        }
    }

    /** One of several has left. The ground he raised lies down by itself in its time. */
    static void forget(net.minecraft.entity.player.EntityPlayer p) {
        for (Iterator<Dome> i = DOMES.iterator(); i.hasNext(); ) if (i.next().f.p == p) i.remove();
        for (Iterator<Patch> i = PATCHES.iterator(); i.hasNext(); ) if (i.next().f.p == p) i.remove();
    }

    static void forget() {
        // Or it would stand there for ever.
        for (Risen r : RISEN) for (BlockPos p : r.at) if (r.w.getBlockState(p).getBlock() == Hoard.LAND) r.w.setBlockToAir(p);
        RISEN.clear();
        DOMES.clear();
        PATCHES.clear();
        THROWN.clear();
    }

    /** When things are nearly over, he turns up by himself, once in a while. */
    static void cuckoo(Fighter f) {
        if (f.now < f.cuckooAt) return;
        f.cuckooAt = f.now + 20 * 60;
        Second.send(f, 1);
    }

    // ---- grass that burns

    private static final class Patch {
        final Fighter f;
        final Vec3 at;
        final float wide;
        int left = 90;

        Patch(Fighter f, Vec3 at, float wide) {
            this.f = f;
            this.at = at;
            this.wide = wide;
        }
    }

    private static final List<Patch> PATCHES = new ArrayList<Patch>();

    static void burn(Fighter f, Vec3 at, float wide) {
        PATCHES.add(new Patch(f, at, wide));
        Camps.spark(f.p.worldObj, at.xCoord, at.yCoord, at.zCoord, wide * .8);
    }

    /** When each of us last cast anything, as far as has been looked at here. */
    private static final java.util.Map<Fighter, Integer> THROWN = new java.util.WeakHashMap<Fighter, Integer>();

    /** A lance that strikes wood and not grass tells nobody where it went. But it goes where he was looking. */
    private static void lances() {
        net.minecraft.server.MinecraftServer s = net.minecraft.server.MinecraftServer.getServer();
        if (s == null || s.getConfigurationManager() == null) return;
        for (net.minecraft.entity.player.EntityPlayerMP p : s.getConfigurationManager().getPlayerList()) {
            if (!com.hoard.game.world.HoardWorld.is(p.worldObj)) continue;
            Fighter f = Fighter.of(p);
            Integer was = THROWN.put(f, f.lastCast);
            if (was == null || was == f.lastCast || f.lately.peekLast() != Spell.LANCE) continue;
            Camps.aimed(p.worldObj, new Vec3(p.posX, p.posY + p.getEyeHeight(), p.posZ), p.getLookVec(), 40);
        }
    }

    private static void patches() {
        for (Iterator<Patch> i = PATCHES.iterator(); i.hasNext(); ) {
            Patch p = i.next();
            if (--p.left <= 0) i.remove();
            else if (p.left % 12 == 0) for (EntityFoe e : Combat.near(p.f.p.worldObj, p.at.xCoord, p.at.yCoord + .4, p.at.zCoord, p.wide * .8, null)) {
                Blow b = new Blow(p.f.p, 3, 2, 0);
                b.by = "fire";
                b.at = new Vec3(e.posX, e.posY + .4, e.posZ);
                b.way = new Vec3(0, .2, 0);
                b.prime = Blow.Prime.BURNING;
                Combat.strike(e, b);
            }
        }
    }

    // ---- the dome

    private static final class Dome {
        final Fighter f;
        final double x, y, z;
        int left, ate;

        Dome(Fighter f, int left) {
            this.f = f;
            x = f.p.posX;
            y = f.p.posY + .8;
            z = f.p.posZ;
            this.left = left;
        }
    }

    static final double WARD = 3.4;
    private static final List<Dome> DOMES = new ArrayList<Dome>();

    static void ward(Fighter f, float much) {
        DOMES.add(new Dome(f, Math.round(110 * much)));
    }

    /** Whether something of theirs that flies has just been stopped by a dome. */
    static boolean eats(World w, double x, double y, double z) {
        for (Dome d : DOMES) {
            double dx = x - d.x, dy = y - d.y, dz = z - d.z;
            if (d.f.p.worldObj != w || dx * dx + dy * dy + dz * dz > WARD * WARD) continue;
            d.ate++;
            tell(d, "ate", new Vec3(x, y, z));
            return true;
        }
        return false;
    }

    private static void tell(Dome d, String what, Vec3 at) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setInteger("on", d.ate);
        Combat.put(t, "a", at);
        com.hoard.game.net.Wire.to(d.f.p, "off", t);
        com.hoard.game.coop.Near.others(d.f.p, "off", t);
    }

    private static void domes() {
        for (Iterator<Dome> i = DOMES.iterator(); i.hasNext(); ) {
            Dome d = i.next();
            if (--d.left > 0) continue;
            i.remove();
            tell(d, "ward", new Vec3(d.x, d.y, d.z));
            // Everything it ate, all at once, the other way.
            Combat.around(d.f, d.x, d.y, d.z, 5.5, "ward", 12 + Math.min(8, d.ate) * 9, 45, 13, null);
        }
    }
}
