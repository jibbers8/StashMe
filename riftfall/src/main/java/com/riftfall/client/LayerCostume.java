package com.riftfall.client;

import com.riftfall.client.stage.Worn;
import com.riftfall.core.PlayerClass;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The clothes from the class screen, worn over the player's own skin for as long as they are in a run. */
public final class LayerCostume implements LayerRenderer<AbstractClientPlayer> {
    private final RenderPlayer renderer;

    LayerCostume(RenderPlayer renderer) {
        this.renderer = renderer;
    }

    /** What a player is dressed as, going by the dyed leather every run hands out, or null. */
    public static PlayerClass trade(EntityPlayer p) {
        ItemStack s = p.inventory.armorInventory[2];
        if (s == null || s.getItem() != Items.leather_chestplate || !s.hasTagCompound() || !s.getTagCompound().getBoolean("Unbreakable")) return null;
        int dye = ((ItemArmor) s.getItem()).getColor(s);
        for (PlayerClass c : PlayerClass.values()) if (c.color == dye) return c;
        return null;
    }

    @Override
    public void doRenderLayer(AbstractClientPlayer p, float swing, float amount, float partial, float age, float yaw, float pitch, float scale) {
        if (Undress.trade == null || p.isInvisible()) return;
        ModelBiped m = renderer.getMainModel();
        Worn.draw(Undress.trade, m, p.isSneaking(), age, amount);
    }

    @Override
    public boolean shouldCombineTextures() {
        // Clothes flash red with whoever is in them.
        return true;
    }

    /** Takes the leather off while a dressed player is drawn. It is still worn, and still there afterwards. */
    static final class Undress {
        private static PlayerClass trade;
        private ItemStack[] kept;

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void before(RenderPlayerEvent.Pre e) {
            restore(e.entityPlayer);
            trade = trade(e.entityPlayer);
            if (trade == null) return;
            kept = e.entityPlayer.inventory.armorInventory;
            e.entityPlayer.inventory.armorInventory = new ItemStack[kept.length];
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void after(RenderPlayerEvent.Post e) {
            restore(e.entityPlayer);
            trade = null;
        }

        private void restore(EntityPlayer p) {
            if (kept != null) p.inventory.armorInventory = kept;
            kept = null;
        }
    }
}
