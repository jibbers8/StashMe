package com.riftfall;

import com.riftfall.block.BlockBronze;
import com.riftfall.block.BlockProp;
import com.riftfall.block.BlockRift;
import com.riftfall.block.ItemBlockRift;
import com.riftfall.block.ItemBlockTyped;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.EntityRiftOrb;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;
import com.riftfall.run.CommandRift;
import com.riftfall.run.RunEvents;
import com.riftfall.run.RunManager;
import com.riftfall.world.RiftWorldProvider;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.EnumMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Riftfall.ID, name = "Riftfall", version = Riftfall.VERSION, acceptedMinecraftVersions = "[1.8.9]")
public class Riftfall {
    public static final String ID = "riftfall";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogManager.getLogger("Riftfall");

    @Mod.Instance(ID)
    public static Riftfall instance;

    @SidedProxy(clientSide = "com.riftfall.client.ClientProxy", serverSide = "com.riftfall.CommonProxy")
    public static CommonProxy proxy;

    public static int dimension;
    public static boolean commandStart;

    public static final CreativeTabs TAB = new CreativeTabs(ID) {
        @Override
        public Item getTabIconItem() {
            return WEAPONS.get(WeaponType.OATHBLADE);
        }
    };
    public static final Map<WeaponType, ItemRiftWeapon> WEAPONS = new EnumMap<WeaponType, ItemRiftWeapon>(WeaponType.class);
    public static BlockRift block;
    public static BlockBronze bronze;
    public static BlockProp prop;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Configuration cfg = new Configuration(e.getSuggestedConfigurationFile());
        dimension = cfg.getInt("dimensionId", "general", -88, -4096, 4096, "Dimension the runs take place in. Change it if another mod uses this id.");
        commandStart = cfg.getBoolean("commandStart", "general", true, "Whether /rift opens the altar menu anywhere. If false, players must craft a Bell Frame.");
        if (cfg.hasChanged()) cfg.save();

        block = new BlockRift();
        GameRegistry.registerBlock(block, ItemBlockRift.class, "rift_block");
        bronze = new BlockBronze();
        GameRegistry.registerBlock(bronze, ItemBlockTyped.Bronze.class, "rift_bronze");
        prop = new BlockProp();
        GameRegistry.registerBlock(prop, ItemBlockTyped.Prop.class, "rift_prop");
        for (WeaponType t : WeaponType.values()) {
            ItemRiftWeapon item = new ItemRiftWeapon(t);
            WEAPONS.put(t, item);
            GameRegistry.registerItem(item, t.id());
        }
        EntityRegistry.registerModEntity(EntityRiftMob.class, "rift_mob", 0, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityRiftBoss.class, "rift_boss", 1, this, 96, 2, true);
        EntityRegistry.registerModEntity(EntityRiftBolt.class, "rift_bolt", 2, this, 80, 2, true);
        EntityRegistry.registerModEntity(EntityRiftOrb.class, "rift_orb", 3, this, 48, 3, true);
        Net.init();
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        DimensionManager.registerProviderType(dimension, RiftWorldProvider.class, false);
        DimensionManager.registerDimension(dimension, dimension);
        GameRegistry.addRecipe(new ItemStack(block, 1, BlockRift.Type.ALTAR.ordinal()),
                "LDL", "OEO", "OOO", 'L', new ItemStack(Items.dye, 1, 4), 'D', Items.diamond, 'O', Blocks.obsidian, 'E', Items.ender_pearl);
        MinecraftForge.EVENT_BUS.register(new RunEvents());
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        RunManager.reset();
        e.registerServerCommand(new CommandRift());
    }
}
