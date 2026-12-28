package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemMeshDefinition;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Everything about weapons that has to be registered on the client. */
public final class Weapons {
    private Weapons() {}

    /** One picture per rarity for the slot. What is held is a Mesh, and nothing to do with the item's model. */
    public static void models(WeaponType t, ItemRiftWeapon item) {
        final ModelResourceLocation[] slot = new ModelResourceLocation[Look.TIERS];
        for (int i = 0; i < Look.TIERS; i++) {
            slot[i] = new ModelResourceLocation(Riftfall.ID + ":" + (i == 0 ? t.id() : t.id() + "_" + i), "inventory");
            ModelBakery.registerItemVariants(item, slot[i]);
        }
        ModelLoader.setCustomMeshDefinition(item, new ItemMeshDefinition() {
            @Override
            public ModelResourceLocation getModelLocation(ItemStack s) {
                return slot[Look.tier(s)];
            }
        });
    }

    /** The thing itself instead of its picture, held at the origin with the haft up +y and light set up by the caller. For figures in menus. */
    public static void draw(ItemStack s, float scale) {
        Look k = Look.of(((ItemRiftWeapon) s.getItem()).type);
        k.draw(null, Look.tier(s), k.scale * scale);
        if (k == Look.GALEBOW) Props.bow(null, k.scale * scale);
    }

    /** Only the outline of it, in whatever colour the caller has set up. */
    public static void shape(ItemStack s, float scale) {
        Mesh.shape = true;
        Look k = Look.of(((ItemRiftWeapon) s.getItem()).type);
        k.draw(null, Look.tier(s), k.scale * scale);
        Mesh.shape = false;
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
