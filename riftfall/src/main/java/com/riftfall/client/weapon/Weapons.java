package com.riftfall.client.weapon;

import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemMeshDefinition;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Everything about weapons that has to be registered on the client. */
public final class Weapons {
    private Weapons() {}

    /** One slot model per finish, and the true-size models the hands use. */
    public static void models(WeaponType t, ItemRiftWeapon item) {
        final ModelResourceLocation[] slot = new ModelResourceLocation[Look.TIERS];
        for (int i = 0; i < Look.TIERS; i++) {
            slot[i] = Look.part(Look.finish(t.id(), i));
            ModelBakery.registerItemVariants(item, slot[i], Look.part(Look.finish(Look.heldName(t), i)));
        }
        if (t == WeaponType.GALEBOW) ModelBakery.registerItemVariants(item, Look.part("fowling_arrow"));
        ModelLoader.setCustomMeshDefinition(item, new ItemMeshDefinition() {
            @Override
            public ModelResourceLocation getModelLocation(ItemStack s) {
                return slot[Look.tier(s)];
            }
        });
    }

    public static void init() {
        Moves.register();
        Body.install();
        MinecraftForge.EVENT_BUS.register(new Controls());
        MinecraftForge.EVENT_BUS.register(new FirstPerson());
        MinecraftForge.EVENT_BUS.register(new Gauge());
        MinecraftForge.EVENT_BUS.register(new Listener());
    }

    public static final class Listener {
        @SubscribeEvent
        public void onBake(ModelBakeEvent e) {
            Look.reloaded();
        }

        @SubscribeEvent
        public void onWorldLast(RenderWorldLastEvent e) {
            WeaponFx.render(Minecraft.getMinecraft(), e.partialTicks);
        }

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load e) {
            if (!e.world.isRemote) return;
            Hands.clear();
            WeaponFx.clear();
        }
    }
}
