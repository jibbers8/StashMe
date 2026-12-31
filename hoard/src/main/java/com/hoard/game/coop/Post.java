package com.hoard.game.coop;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Shots;
import com.hoard.game.foe.Told;
import com.hoard.game.net.Wire;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.List;

/**
 * What {@link Told} hands across at the machine the country is on, for those who play at another: the same news, twenty times a second,
 * packed small, and only about whoever they could see. It comes out at the other end as the very same thing.
 */
public final class Post {
    private static final double SIGHT = 150, DRAGONS = 280;
    private static final int GROUND = 1, WET = 2, HELD = 4, GUARD = 8, BROKEN = 16, DYING = 32, ACTS = 64;

    private Post() {
    }

    /** Whether anybody plays at this machine, so that there is somebody to hand the news to. */
    public static boolean here(World w) {
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && Near.here((EntityPlayerMP) p)) return true;
        return false;
    }

    /** To everybody who plays elsewhere. */
    public static void send(World w, List<EntityFoe> all, Told.News n) {
        for (EntityPlayer o : w.playerEntities) {
            if (!(o instanceof EntityPlayerMP) || Near.here((EntityPlayerMP) o)) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setByteArray("b", pack(all, n, o));
            Wire.to((EntityPlayerMP) o, "news", t);
        }
    }

    private static byte[] pack(List<EntityFoe> all, Told.News n, Entity to) {
        ByteBuf b = Unpooled.buffer(64 + all.size() * 80);
        b.writeInt(n.tick);
        int many = 0, at = b.writerIndex();
        b.writeShort(0);
        for (int i = 0; i < n.who.length; i++) {
            Told.State s = n.how[i];
            double dx = s.x - to.posX, dz = s.z - to.posZ, far = all.get(i).boss() ? DRAGONS : SIGHT;
            if (dx * dx + dz * dz > far * far) continue;
            b.writeInt(n.who[i]);
            write(b, all.get(i).kind.id, s);
            many++;
        }
        b.setShort(at, many);
        many = 0;
        at = b.writerIndex();
        b.writeShort(0);
        for (Shots.Seen s : n.shots) {
            double dx = s.x - to.posX, dz = s.z - to.posZ;
            if (dx * dx + dz * dz > SIGHT * SIGHT) continue;
            b.writeInt(s.id);
            ByteBufUtils.writeUTF8String(b, s.kind);
            for (double v : new double[]{s.x, s.y, s.z, s.vx, s.vy, s.vz}) b.writeFloat((float) v);
            many++;
        }
        b.setShort(at, many);
        byte[] r = new byte[b.readableBytes()];
        b.readBytes(r);
        return r;
    }

    private static void write(ByteBuf b, String kind, Told.State s) {
        b.writeByte((s.ground ? GROUND : 0) | (s.wet ? WET : 0) | (s.held ? HELD : 0) | (s.guard ? GUARD : 0) | (s.broken != 0 || s.open != 0 ? BROKEN : 0) | (s.dying >= 0 ? DYING : 0) | (s.act != null ? ACTS : 0));
        for (double v : new double[]{s.x, s.y, s.z}) b.writeFloat((float) v);
        for (float v : new float[]{s.yaw, s.lookYaw, s.lookPitch, s.walked, s.health, s.poise, s.alert, s.aim, s.extra}) b.writeFloat(v);
        ByteBufUtils.writeUTF8String(b, kind);
        act(b, kind, s.act);
        if (s.act != null) {
            b.writeFloat(s.actTime);
            b.writeFloat(s.rate);
        }
        if (s.broken != 0 || s.open != 0) {
            b.writeFloat(s.broken);
            b.writeFloat(s.open);
        }
        if (s.dying >= 0) b.writeFloat(s.dying);
        b.writeByte(s.prime.ordinal());
        b.writeByte(s.mood);
        b.writeInt(s.lost);
        b.writeInt(s.blows);
        b.writeFloat(s.blowHard);
        b.writeFloat(s.blowYaw);
    }

    /** By its number among what that kind can do, or by all there is to know about it if the kind has never learned it. */
    private static void act(ByteBuf b, String kind, Act a) {
        if (a == null) {
            b.writeByte(255);
            return;
        }
        Act[] all = Roles.of(kind).acts();
        for (int i = 0; i < all.length && i < 254; i++) if (all[i] == a) {
            b.writeByte(i);
            return;
        }
        b.writeByte(254);
        ByteBufUtils.writeUTF8String(b, a.name);
        b.writeFloat(a.moved(a.end));
    }

    private static Act act(ByteBuf b, String kind) {
        int n = b.readUnsignedByte();
        if (n == 255) return null;
        if (n == 254) return Roles.act(kind, ByteBufUtils.readUTF8String(b), b.readFloat());
        Role r = Roles.of(kind);
        return n < r.acts().length ? r.acts()[n] : null;
    }

    private static Told.State read(ByteBuf b, int tick) {
        Told.State s = new Told.State();
        s.tick = tick;
        int f = b.readUnsignedByte();
        s.ground = (f & GROUND) != 0;
        s.wet = (f & WET) != 0;
        s.held = (f & HELD) != 0;
        s.guard = (f & GUARD) != 0;
        s.x = b.readFloat();
        s.y = b.readFloat();
        s.z = b.readFloat();
        s.yaw = b.readFloat();
        s.lookYaw = b.readFloat();
        s.lookPitch = b.readFloat();
        s.walked = b.readFloat();
        s.health = b.readFloat();
        s.poise = b.readFloat();
        s.alert = b.readFloat();
        s.aim = b.readFloat();
        s.extra = b.readFloat();
        s.act = act(b, ByteBufUtils.readUTF8String(b));
        if ((f & ACTS) != 0) {
            s.actTime = b.readFloat();
            s.rate = b.readFloat();
        }
        if ((f & BROKEN) != 0) {
            s.broken = b.readFloat();
            s.open = b.readFloat();
        }
        if ((f & DYING) != 0) s.dying = b.readFloat();
        s.prime = Blow.Prime.values()[b.readUnsignedByte() & 3];
        s.mood = b.readUnsignedByte();
        s.lost = b.readInt();
        s.blows = b.readInt();
        s.blowHard = b.readFloat();
        s.blowYaw = b.readFloat();
        return s;
    }

    /** On the client that is somewhere else. */
    public static Told.News open(byte[] letter) {
        ByteBuf b = Unpooled.wrappedBuffer(letter);
        int tick = b.readInt(), n = b.readUnsignedShort();
        int[] who = new int[n];
        Told.State[] how = new Told.State[n];
        for (int i = 0; i < n; i++) {
            who[i] = b.readInt();
            how[i] = read(b, tick);
        }
        Shots.Seen[] shots = new Shots.Seen[b.readUnsignedShort()];
        for (int i = 0; i < shots.length; i++) {
            int id = b.readInt();
            shots[i] = new Shots.Seen(id, ByteBufUtils.readUTF8String(b), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
        }
        return new Told.News(tick, who, how, shots);
    }
}
