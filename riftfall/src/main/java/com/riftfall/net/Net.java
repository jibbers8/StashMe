package com.riftfall.net;

import com.riftfall.Riftfall;
import com.riftfall.run.RunManager;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** One typed NBT message each way. Everything a client sends is a request; the server decides. */
public final class Net {
    // Server to client
    public static final int STATE = 0, MAP = 1, BUILD = 2, CHOICE = 3, CLOSE = 4, MENU = 5, TELEGRAPH = 6, NUMBER = 7,
            TITLE = 8, SUMMARY = 9, END = 10, BEAM = 11, SWING = 20, ARMS = 21, FX = 22, TRAP = 23, HURT = 24;
    // Client to server
    public static final int PICK = 0, DISMISS = 1, SKILL = 2, DASH = 3, PENDING = 4, ACTION = 5, HANDS = 20;

    private static SimpleNetworkWrapper channel;

    private Net() {}

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(Riftfall.ID);
        channel.registerMessage(ClientHandler.class, ToClient.class, 0, Side.CLIENT);
        channel.registerMessage(ServerHandler.class, ToServer.class, 1, Side.SERVER);
    }

    public static void send(EntityPlayerMP p, int type, NBTTagCompound tag) {
        if (p != null && p.playerNetServerHandler != null) channel.sendTo(new ToClient(type, tag), p);
    }

    public static void toServer(int type, NBTTagCompound tag) {
        channel.sendToServer(new ToServer(type, tag));
    }

    public abstract static class Packet implements IMessage {
        int type;
        NBTTagCompound tag;

        Packet() {}

        Packet(int type, NBTTagCompound tag) {
            this.type = type;
            this.tag = tag == null ? new NBTTagCompound() : tag;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            type = buf.readByte();
            tag = ByteBufUtils.readTag(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(type);
            ByteBufUtils.writeTag(buf, tag);
        }
    }

    public static class ToClient extends Packet {
        public ToClient() {}

        ToClient(int type, NBTTagCompound tag) {
            super(type, tag);
        }
    }

    public static class ToServer extends Packet {
        public ToServer() {}

        ToServer(int type, NBTTagCompound tag) {
            super(type, tag);
        }
    }

    public static class ClientHandler implements IMessageHandler<ToClient, IMessage> {
        @Override
        public IMessage onMessage(ToClient m, MessageContext ctx) {
            if (m.tag != null) Riftfall.proxy.handleClient(m.type, m.tag);
            return null;
        }
    }

    public static class ServerHandler implements IMessageHandler<ToServer, IMessage> {
        @Override
        public IMessage onMessage(final ToServer m, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            if (m.tag == null) return null;
            p.getServerForPlayer().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    RunManager.onPacket(p, m.type, m.tag);
                }
            });
            return null;
        }
    }
}
