package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.world.RiftWorldProvider;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AchievementEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class RunEvents {
    private static RunPlayer find(Entity e) {
        return e instanceof EntityPlayerMP ? RunManager.find((EntityPlayerMP) e) : null;
    }

    private static boolean inRift(World w) {
        return !w.isRemote && w.provider.getDimensionId() == Riftfall.dimension;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) RunManager.tick();
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) RunManager.onLogin((EntityPlayerMP) e.player);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.player instanceof EntityPlayerMP) RunManager.onLogout((EntityPlayerMP) e.player);
    }

    /** "Taking Inventory", in the chat, for being handed a weapon. The city has its own things to say. */
    @SubscribeEvent
    public void achieved(AchievementEvent e) {
        if (find(e.entityPlayer) != null || e.entityPlayer.worldObj.provider instanceof RiftWorldProvider) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void attacked(LivingAttackEvent e) {
        // Nothing may happen to anybody between shifts.
        if (Hub.on() && e.entity instanceof EntityPlayerMP && RunManager.runOf(e.entity.getUniqueID()) == null) {
            e.setCanceled(true);
            return;
        }
        RunPlayer p = find(e.entity);
        if (p != null && p.present() && Combat.negate(p.run, p, e.source)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        RunPlayer p = find(e.entity);
        if (p != null && p.present()) e.ammount = Combat.incoming(p.run, p, e.source, e.ammount);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void died(LivingDeathEvent e) {
        RunPlayer p = find(e.entity);
        if (p == null || !p.present()) return;
        e.setCanceled(true);
        e.entityLiving.setHealth(1);
        p.run.onLethal(p);
    }

    @SubscribeEvent
    public void healed(LivingHealEvent e) {
        RunPlayer p = find(e.entity);
        if (p != null && !p.healingNow()) e.setCanceled(true);
    }

    @SubscribeEvent
    public void swing(AttackEntityEvent e) {
        RunPlayer p = find(e.entityPlayer);
        if (p == null) return;
        // Blows are worked out in Arms. Vanilla's own attack, if anything still sends one, is just a press of the button.
        e.setCanceled(true);
        if (!p.downed) p.arms.tap();
    }

    @SubscribeEvent
    public void click(PlayerInteractEvent e) {
        RunPlayer p = find(e.entityPlayer);
        if (p != null && e.pos != null && e.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR) p.run.breakHidden((EntityPlayerMP) e.entityPlayer, e.pos);
    }

    /** The weapon is bound to its owner. Handing it straight back beats letting it vanish until the next check. */
    @SubscribeEvent
    public void toss(ItemTossEvent e) {
        RunPlayer p = find(e.player);
        if (p == null) return;
        e.setCanceled(true);
        e.player.inventory.addItemStackToInventory(e.entityItem.getEntityItem());
        ((EntityPlayerMP) e.player).sendContainerToPlayer(e.player.inventoryContainer);
    }

    @SubscribeEvent
    public void breaking(BlockEvent.BreakEvent e) {
        if ((inRift(e.world) || Hub.on()) && !allowed(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void placing(BlockEvent.PlaceEvent e) {
        if ((inRift(e.world) || Hub.on()) && !allowed(e.player)) e.setCanceled(true);
    }

    private static boolean allowed(EntityPlayer p) {
        return p != null && p.capabilities.isCreativeMode && find(p) == null;
    }

    @SubscribeEvent
    public void explosion(ExplosionEvent.Detonate e) {
        if (inRift(e.world)) e.getAffectedBlocks().clear();
    }

    /** Nothing lives in the Rift except what a run put there. This also drops anything a crash left behind. */
    @SubscribeEvent
    public void joined(EntityJoinWorldEvent e) {
        if (!inRift(e.world)) return;
        if (e.entity instanceof EntityRiftMob ? ((EntityRiftMob) e.entity).run == null : e.entity instanceof EntityLiving || e.entity instanceof EntityItem)
            e.setCanceled(true);
    }
}
