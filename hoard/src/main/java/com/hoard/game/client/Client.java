package com.hoard.game.client;

import com.hoard.game.Common;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;

public final class Client extends Common {
    @Override
    public void before() {
        // Neither is ever drawn by Minecraft, so there is no model for it to look for.
        net.minecraft.client.renderer.block.statemap.StateMapperBase none = new net.minecraft.client.renderer.block.statemap.StateMapperBase() {
            @Override
            protected net.minecraft.client.resources.model.ModelResourceLocation getModelResourceLocation(net.minecraft.block.state.IBlockState s) {
                return new net.minecraft.client.resources.model.ModelResourceLocation("minecraft:stone", "normal");
            }
        };
        net.minecraftforge.client.model.ModelLoader.setCustomStateMapper(com.hoard.game.Hoard.LAND, none);
        net.minecraftforge.client.model.ModelLoader.setCustomStateMapper(com.hoard.game.Hoard.WATER, none);
    }

    @Override
    public void during() {
        MinecraftForge.EVENT_BUS.register(new Hands());
        com.hoard.game.client.ui.Glass.register();
    }

    @Override
    public void after() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.entityRenderer = new Eyes(mc);
        com.hoard.game.client.ui.Glass.ready();
    }

    /** Goes into the country, making it first if this is the first time. */
    public static void begin(String folder) {
        Minecraft mc = Minecraft.getMinecraft();
        WorldSettings s = new WorldSettings(11, WorldSettings.GameType.ADVENTURE, false, false, HoardWorld.TYPE);
        s.enableCommands();
        mc.launchIntegratedServer(folder, "Hoard", s);
    }
}
