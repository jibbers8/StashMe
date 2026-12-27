package com.riftfall.world;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class VoidChunkProvider implements IChunkProvider {
    private final World world;

    public VoidChunkProvider(World world) {
        this.world = world;
    }

    @Override
    public Chunk provideChunk(int x, int z) {
        Chunk c = new Chunk(world, x, z);
        Arrays.fill(c.getBiomeArray(), (byte) BiomeGenBase.sky.biomeID);
        return c;
    }

    @Override
    public Chunk provideChunk(BlockPos pos) {
        return provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    @Override
    public void populate(IChunkProvider p, int x, int z) {}

    @Override
    public boolean populateChunk(IChunkProvider p, Chunk c, int x, int z) {
        return false;
    }

    @Override
    public boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    @Override
    public void saveExtraData() {}

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "RiftVoid";
    }

    @Override
    public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return Collections.emptyList();
    }

    @Override
    public BlockPos getStrongholdGen(World w, String name, BlockPos pos) {
        return null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(Chunk c, int x, int z) {}
}
