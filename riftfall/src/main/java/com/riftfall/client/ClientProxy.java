package com.riftfall.client;

import com.riftfall.CommonProxy;
import com.riftfall.Riftfall;
import com.riftfall.block.BlockBronze;
import com.riftfall.block.BlockProp;
import com.riftfall.block.BlockRift;
import com.riftfall.client.render.RenderRiftBolt;
import com.riftfall.client.render.RenderRiftMob;
import com.riftfall.client.render.RenderRiftOrb;
import com.riftfall.client.weapon.Weapons;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.EntityRiftOrb;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

import java.util.Map;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        IRenderFactory<EntityRiftMob> mobs = new IRenderFactory<EntityRiftMob>() {
            @Override
            public Render<? super EntityRiftMob> createRenderFor(RenderManager m) {
                return new RenderRiftMob(m);
            }
        };
        RenderingRegistry.registerEntityRenderingHandler(EntityRiftMob.class, mobs);
        RenderingRegistry.registerEntityRenderingHandler(EntityRiftBoss.class, mobs);
        RenderingRegistry.registerEntityRenderingHandler(EntityRiftBolt.class, new IRenderFactory<EntityRiftBolt>() {
            @Override
            public Render<? super EntityRiftBolt> createRenderFor(RenderManager m) {
                return new RenderRiftBolt(m);
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(EntityRiftOrb.class, new IRenderFactory<EntityRiftOrb>() {
            @Override
            public Render<? super EntityRiftOrb> createRenderFor(RenderManager m) {
                return new RenderRiftOrb(m);
            }
        });

        for (Map.Entry<WeaponType, ItemRiftWeapon> e : Riftfall.WEAPONS.entrySet()) Weapons.models(e.getKey(), e.getValue());
        Item block = Item.getItemFromBlock(Riftfall.block);
        for (BlockRift.Type t : BlockRift.Type.values()) model(block, t.ordinal(), "rift_block_" + t.getName());
        Item bronze = Item.getItemFromBlock(Riftfall.bronze), prop = Item.getItemFromBlock(Riftfall.prop);
        for (BlockBronze.Type t : BlockBronze.Type.values())
            ModelLoader.setCustomModelResourceLocation(bronze, t.ordinal(), new ModelResourceLocation(Riftfall.ID + ":rift_bronze", "tile=0,type=" + t.getName()));
        for (BlockProp.Type t : BlockProp.Type.values()) model(prop, t.ordinal(), "rift_prop_" + t.getName());
        Scenery.preInit();
        com.riftfall.client.living.Living.preInit();
    }

    private static void model(Item item, int meta, String name) {
        ModelResourceLocation l = new ModelResourceLocation(Riftfall.ID + ":" + name, "inventory");
        ModelLoader.setCustomModelResourceLocation(item, meta, l);
        ModelBakery.registerItemVariants(item, l);
    }

    @Override
    public void init() {
        Keys.register();
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new RiftLight());
        MinecraftForge.EVENT_BUS.register(new Bearing());
        Weapons.init();
        MinecraftForge.EVENT_BUS.register(Feel.INSTANCE);
        MenuEvents.register();
        MinecraftForge.EVENT_BUS.register(Scenery.INSTANCE);
        MinecraftForge.EVENT_BUS.register(Ambience.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.riftfall.client.living.Living.INSTANCE);
    }

    @Override
    public void swing(BlockPos p, int force) {
        Scenery.INSTANCE.swing(p, force);
    }

    @Override
    public void handleClient(final int type, final NBTTagCompound tag) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                // A bad packet should cost one HUD update, not the whole game.
                try {
                    ClientState.handle(type, tag);
                } catch (RuntimeException e) {
                    Riftfall.LOG.error("Could not handle packet type " + type, e);
                }
            }
        });
    }
}
