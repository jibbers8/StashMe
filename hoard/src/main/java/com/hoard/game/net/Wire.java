package com.hoard.game.net;

import com.hoard.game.Hoard;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Map;

/**
 * Everything either side has to tell the other: a word for what it is about and a tag of details. Listeners are always called on the
 * game's own thread. Say who listens for what once, when the mod starts.
 */
public final class Wire {
    public interface ToServer {
        void got(EntityPlayerMP from, NBTTagCompound t);
    }

    public interface ToClient {
        void got(NBTTagCompound t);
    }

    private static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(Hoard.ID);
    private static final Map<String, ToServer> SERVER = new HashMap<String, ToServer>();
    private static final Map<String, ToClient> CLIENT = new HashMap<String, ToClient>();

    private Wire() {
    }

    public static void register() {
        NET.registerMessage(ServerSide.class, Note.class, 0, Side.SERVER);
        NET.registerMessage(ClientSide.class, Note.class, 1, Side.CLIENT);
    }

    public static void onServer(String about, ToServer who) {
        if (SERVER.put(about, who) != null) throw new IllegalStateException("two listen for " + about);
    }

    public static void onClient(String about, ToClient who) {
        if (CLIENT.put(about, who) != null) throw new IllegalStateException("two listen for " + about);
    }

    public static void toServer(String about, NBTTagCompound t) {
        NET.sendToServer(new Note(about, t));
    }

    public static void to(EntityPlayerMP p, String about, NBTTagCompound t) {
        NET.sendTo(new Note(about, t), p);
    }

    /** Everybody in the country. */
    public static void toAll(WorldServer w, String about, NBTTagCompound t) {
        NET.sendToDimension(new Note(about, t), w.provider.getDimensionId());
    }

    public static final class Note implements IMessage {
        private String about;
        private NBTTagCompound tag;

        public Note() {
        }

        Note(String about, NBTTagCompound tag) {
            this.about = about;
            this.tag = tag == null ? new NBTTagCompound() : tag;
        }

        @Override
        public void fromBytes(ByteBuf b) {
            about = ByteBufUtils.readUTF8String(b);
            tag = ByteBufUtils.readTag(b);
            if (tag == null) tag = new NBTTagCompound();
        }

        @Override
        public void toBytes(ByteBuf b) {
            ByteBufUtils.writeUTF8String(b, about);
            ByteBufUtils.writeTag(b, tag);
        }
    }

    /** Whether every number in it is one that can be reckoned with. */
    private static boolean fine(NBTTagCompound t) {
        for (Object k : t.getKeySet()) {
            net.minecraft.nbt.NBTBase b = t.getTag((String) k);
            if (b instanceof NBTTagCompound ? !fine((NBTTagCompound) b) : (b.getId() == 5 || b.getId() == 6) && !com.hoard.rpg.Asked.fine(t.getDouble((String) k))) return false;
        }
        return true;
    }

    public static final class ServerSide implements IMessageHandler<Note, IMessage> {
        @Override
        public IMessage onMessage(final Note n, final MessageContext c) {
            final EntityPlayerMP p = c.getServerHandler().playerEntity;
            final ToServer who = SERVER.get(n.about);
            if (who == null) Hoard.LOG.warn("nobody on the server listens for " + n.about);
            // What is not a number, or is beyond all numbers, was never on anybody's hands or feet.
            else if (!fine(n.tag)) Hoard.LOG.warn("refused a note about " + n.about + ": no such number");
            else p.getServerForPlayer().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    who.got(p, n.tag);
                }
            });
            return null;
        }
    }

    public static final class ClientSide implements IMessageHandler<Note, IMessage> {
        @Override
        public IMessage onMessage(final Note n, MessageContext c) {
            final ToClient who = CLIENT.get(n.about);
            if (who == null) Hoard.LOG.warn("nobody on the client listens for " + n.about);
            else Hoard.proxy.soon(new Runnable() {
                @Override
                public void run() {
                    who.got(n.tag);
                }
            });
            return null;
        }
    }
}
