package com.riftfall.world;

import com.riftfall.Riftfall;

import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class RiftWorldProvider extends WorldProvider {
    @Override
    protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.sky, 0f);
        dimensionId = Riftfall.dimension;
        // The sky channel carries a second, colder light: daylight falling through broken roofs. RiftLight gives it its colour.
        hasNoSky = false;
    }

    @Override
    protected void generateLightBrightnessTable() {
        // A raised floor: unlit corners read as gloomy rather than black, since telegraphs matter more than mood.
        for (int i = 0; i <= 15; i++) {
            float f = 1f - i / 15f;
            lightBrightnessTable[i] = (1f - f) / (f * 3f + 1f) * .78f + .22f;
        }
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new VoidChunkProvider(worldObj);
    }

    @Override
    public boolean isSurfaceWorld() {
        return false;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return false;
    }

    // There is a sky, but no weather in it.
    @Override
    public void calculateInitialWeather() {}

    @Override
    public void updateWeather() {}

    @Override
    public boolean canDoLightning(Chunk c) {
        return false;
    }

    @Override
    public boolean canDoRainSnowIce(Chunk c) {
        return false;
    }

    @Override
    public BlockPos getSpawnCoordinate() {
        return new BlockPos(0, 64, 0);
    }

    @Override
    public float calculateCelestialAngle(long time, float partial) {
        return .5f;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Vec3 getFogColor(float angle, float partial) {
        return new Vec3(.03, .045, .042);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isSkyColored() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean doesXZShowFog(int x, int z) {
        return false;
    }

    @Override
    public String getDimensionName() {
        return "The Rift";
    }

    @Override
    public String getInternalNameSuffix() {
        return "_riftfall";
    }
}
