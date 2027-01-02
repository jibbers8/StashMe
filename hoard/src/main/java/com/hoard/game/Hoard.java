package com.hoard.game;

import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.world.HoardWorld;
import com.hoard.game.world.LandBlock;
import com.hoard.game.world.LandWater;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

@Mod(modid = Hoard.ID, name = "Hoard", version = Hoard.VERSION, acceptedMinecraftVersions = "[1.8.9]")
public final class Hoard {
    public static final String ID = "hoard", VERSION = "0.1.0";
    public static final Logger LOG = LogManager.getLogger("Hoard");
    @Mod.Instance(ID)
    public static Hoard instance;
    @SidedProxy(serverSide = "com.hoard.game.Common", clientSide = "com.hoard.game.client.Client")
    public static Common proxy;

    public static final LandBlock LAND = new LandBlock();
    public static final LandWater WATER = new LandWater();
    private static volatile LandFile land;
    private static volatile Places places;

    /** The country itself, which both sides read and nobody changes. */
    public static LandFile land() {
        LandFile l = land;
        return l != null ? l : read();
    }

    private static synchronized LandFile read() {
        if (land == null) try {
            Places p = Places.read(Hoard.class.getResourceAsStream("/assets/hoard/land/places.txt"));
            // The nave will do, in a country that has no organ in it yet.
            Places.Place nave = p.one("lair dirge");
            if (p.one("organ") == null && nave != null) p.mark("organ", nave.x, nave.y, nave.z, nave.yaw, 0);
            places = p;
            // Last, for nobody waits at the door once it is there.
            land = LandFile.read(Hoard.class.getResourceAsStream("/assets/hoard/land/country.land"));
        } catch (IOException e) {
            throw new IllegalStateException("The country is missing from the mod", e);
        }
        return land;
    }

    public static Places places() {
        land();
        return places;
    }

    @Mod.EventHandler
    public void before(FMLPreInitializationEvent e) {
        GameRegistry.registerBlock(LAND, null, "land");
        GameRegistry.registerBlock(WATER, null, "water");
        EntityRegistry.registerModEntity(EntityFoe.class, "foe", 0, this, 128, 1, false);
        EntityRegistry.registerModEntity(com.hoard.game.fight.Second.class, "double", 7, this, 128, 1, true);
        com.hoard.game.net.Wire.register();
        com.hoard.game.fight.Fights.register();
        com.hoard.game.foe.Foes.register();
        com.hoard.game.hero.Story.register();
        com.hoard.game.roam.Roads.register();
        com.hoard.game.coop.Near.register();
        com.hoard.game.hero.Light.register();
        Hardness.register();
        Scenes.register();
        proxy.before();
    }

    @Mod.EventHandler
    public void during(FMLInitializationEvent e) {
        HoardWorld.register();
        proxy.during();
    }

    @Mod.EventHandler
    public void after(FMLPostInitializationEvent e) {
        proxy.after();
    }
}
