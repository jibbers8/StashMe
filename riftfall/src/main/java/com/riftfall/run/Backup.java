package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.world.RiftTeleporter;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;

import java.util.ArrayList;

/**
 * Everything a player had before entering the Rift. It is stored in the same file as the inventory it replaces,
 * so a crash can never leave one saved without the other.
 */
final class Backup {
    private static final String KEY = "riftfallBackup";

    private Backup() {}

    static boolean exists(EntityPlayerMP p) {
        return Profile.persisted(p).hasKey(KEY);
    }

    static void take(EntityPlayerMP p) {
        if (exists(p)) throw new IllegalStateException(p.getName() + " already has a stored inventory");
        p.closeScreen();
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("inv", p.inventory.writeToNBT(new NBTTagList()));
        t.setInteger("slot", p.inventory.currentItem);
        t.setInteger("dim", p.dimension);
        t.setDouble("x", p.posX);
        t.setDouble("y", p.posY);
        t.setDouble("z", p.posZ);
        t.setFloat("yaw", p.rotationYaw);
        t.setFloat("health", p.getHealth());
        t.setFloat("absorb", p.getAbsorptionAmount());
        NBTTagCompound food = new NBTTagCompound();
        p.getFoodStats().writeNBT(food);
        t.setTag("food", food);
        t.setInteger("mode", p.theItemInWorldManager.getGameType().getID());
        t.setFloat("xp", p.experience);
        t.setInteger("xpTotal", p.experienceTotal);
        t.setInteger("xpLevel", p.experienceLevel);
        NBTTagList fx = new NBTTagList();
        for (PotionEffect e : p.getActivePotionEffects()) fx.appendTag(e.writeCustomPotionEffectToNBT(new NBTTagCompound()));
        t.setTag("effects", fx);
        Profile.persisted(p).setTag(KEY, t);

        p.inventory.clear();
        p.clearActivePotions();
        p.extinguish();
        p.setAbsorptionAmount(0);
        p.experience = 0;
        p.experienceTotal = 0;
        p.experienceLevel = 0;
        p.setGameType(WorldSettings.GameType.ADVENTURE);
    }

    static void restore(EntityPlayerMP p) {
        if (!exists(p)) return;
        NBTTagCompound t = Profile.persisted(p).getCompoundTag(KEY);
        p.closeScreen();
        p.clearActivePotions();
        p.extinguish();
        p.setGameType(WorldSettings.GameType.getByID(t.getInteger("mode")));

        // From one floor of the Rift straight to another part of it: nobody watches a world being changed for a room next door.
        if (Hub.on()) Hub.park(p);
        else home(p, t);

        p.inventory.clear();
        p.inventory.readFromNBT(t.getTagList("inv", 10));
        p.inventory.currentItem = t.getInteger("slot");
        p.getFoodStats().readNBT(t.getCompoundTag("food"));
        p.setHealth(Math.max(1f, t.getFloat("health")));
        p.setAbsorptionAmount(t.getFloat("absorb"));
        p.experience = t.getFloat("xp");
        p.experienceTotal = t.getInteger("xpTotal");
        p.experienceLevel = t.getInteger("xpLevel");
        p.playerNetServerHandler.sendPacket(new net.minecraft.network.play.server.S1FPacketSetExperience(p.experience, p.experienceTotal, p.experienceLevel));
        NBTTagList fx = t.getTagList("effects", 10);
        for (PotionEffect e : read(fx)) p.addPotionEffect(e);
        Profile.persisted(p).removeTag(KEY);
        p.inventoryContainer.detectAndSendChanges();
        p.sendContainerToPlayer(p.inventoryContainer);
        p.playerNetServerHandler.sendPacket(new net.minecraft.network.play.server.S09PacketHeldItemChange(p.inventory.currentItem));
    }

    private static void home(EntityPlayerMP p, NBTTagCompound t) {
        int dim = t.getInteger("dim");
        MinecraftServer s = MinecraftServer.getServer();
        if (dim == Riftfall.dimension || s.worldServerForDimension(dim) == null) dim = 0;
        RiftTeleporter.send(p, dim, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"));
    }

    private static ArrayList<PotionEffect> read(NBTTagList l) {
        ArrayList<PotionEffect> out = new ArrayList<PotionEffect>();
        for (int i = 0; i < l.tagCount(); i++) {
            PotionEffect e = PotionEffect.readCustomPotionEffectFromNBT(l.getCompoundTagAt(i));
            if (e != null) out.add(e);
        }
        return out;
    }
}
