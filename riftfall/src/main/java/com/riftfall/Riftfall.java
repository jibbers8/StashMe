package com.riftfall;

import com.riftfall.block.BlockBronze;
import com.riftfall.block.BlockCasting;
import com.riftfall.block.BlockFurniture;
import com.riftfall.block.BlockGlimmer;
import com.riftfall.block.BlockLiving;
import com.riftfall.block.BlockMasonry;
import com.riftfall.block.BlockMotto;
import com.riftfall.block.BlockPool;
import com.riftfall.block.BlockProp;
import com.riftfall.block.BlockRift;
import com.riftfall.block.BlockShallow;
import com.riftfall.block.BlockSteps;
import com.riftfall.block.BlockTrim;
import com.riftfall.block.ItemBlockRift;
import com.riftfall.block.ItemBlockTyped;
import com.riftfall.block.TileCasting;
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

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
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
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Riftfall.ID, name = "Riftfall", version = Riftfall.VERSION, acceptedMinecraftVersions = "[1.8.9]")
public class Riftfall {
    public static final String ID = "riftfall";
    public static final String VERSION = "1.5.0";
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
    /** What each act is built of, and steps to match. The last steps are oak. */
    public static final BlockMasonry[] stone = new BlockMasonry[BlockMasonry.ACTS.length];
    public static final BlockSteps[] steps = new BlockSteps[BlockSteps.MATERIALS.length];
    public static BlockTrim trim;
    public static final BlockMotto[] motto = new BlockMotto[6];
    public static BlockFurniture[] furniture;
    public static BlockPool deep, molten;
    public static BlockShallow shallow, wade;
    public static BlockCasting casting;
    public static BlockLiving living, livingHalf;
    public static BlockGlimmer glimmer;

    /** Vanilla stops any creature's health at 1024, which the second and third bosses are well past. */
    private static void liftHealthCap() {
        try {
            Field f = ReflectionHelper.findField(RangedAttribute.class, "maximumValue", "field_111118_b");
            if (f.getDouble(SharedMonsterAttributes.maxHealth) < 1e6) f.setDouble(SharedMonsterAttributes.maxHealth, 1e6);
        } catch (Exception x) {
            LOG.warn("Could not raise the health limit; later bosses will be weaker than they should be", x);
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        liftHealthCap();
        Configuration cfg = new Configuration(e.getSuggestedConfigurationFile());
        dimension = cfg.getInt("dimensionId", "general", -88, -4096, 4096, "Dimension the runs take place in. Change it if another mod uses this id.");
        commandStart = cfg.getBoolean("commandStart", "general", true, "Whether /rift opens the menu anywhere. If false, players must craft a City Planter.");
        if (cfg.hasChanged()) cfg.save();

        block = new BlockRift();
        GameRegistry.registerBlock(block, ItemBlockRift.class, "rift_block");
        bronze = new BlockBronze();
        GameRegistry.registerBlock(bronze, ItemBlockTyped.Bronze.class, "rift_bronze");
        prop = new BlockProp();
        GameRegistry.registerBlock(prop, ItemBlockTyped.Prop.class, "rift_prop");
        scenery();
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

    /** Blocks that only rooms use. They have no items: nobody carries them out. */
    private static void scenery() {
        for (int i = 0; i < stone.length; i++) stone[i] = add(new BlockMasonry(i), "rift_stone_" + BlockMasonry.ACTS[i]);
        for (int i = 0; i < steps.length; i++) steps[i] = add(new BlockSteps(stone[Math.min(i, 2)].getDefaultState(), i), "rift_steps_" + BlockSteps.MATERIALS[i]);
        for (int i = 0; i < motto.length; i++) motto[i] = add(new BlockMotto(), "rift_motto_" + i);
        trim = add(new BlockTrim(), "rift_trim");
        furniture = new BlockFurniture[BlockFurniture.blocks()];
        for (int i = 0; i < furniture.length; i++) furniture[i] = add(new BlockFurniture(i), "rift_furniture_" + i);
        deep = add(new BlockPool(Material.water, "deep"), "rift_deep");
        molten = add(new BlockPool(Material.lava, "molten"), "rift_molten");
        shallow = add(new BlockShallow(false), "rift_shallow");
        wade = add(new BlockShallow(true), "rift_wade");
        casting = add(new BlockCasting(), "rift_casting");
        living = add(new BlockLiving(false), "rift_living");
        livingHalf = add(new BlockLiving(true), "rift_living_half");
        glimmer = add(new BlockGlimmer(), "rift_glimmer");
        GameRegistry.registerTileEntity(TileCasting.class, ID + ":casting");
    }

    private static <T extends Block> T add(T b, String name) {
        b.setCreativeTab(null);
        GameRegistry.registerBlock(b, null, name);
        return b;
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
