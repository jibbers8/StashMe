package com.hoard.game.world;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.DimensionManager;

import java.util.Collections;
import java.util.List;

/** The country as a Minecraft world: a kind of world of its own, whose overworld is read out of the baked land and never written back. */
public final class HoardWorld extends WorldType {
    public static HoardWorld TYPE;

    private HoardWorld() {
        super("hoard");
    }

    public static void register() {
        TYPE = new HoardWorld();
        DimensionManager.unregisterDimension(0);
        DimensionManager.unregisterProviderType(0);
        DimensionManager.registerProviderType(0, Provider.class, true);
        DimensionManager.registerDimension(0, 0);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Unkept());
    }

    /** Minecraft writes down every chunk it lets go of, asked or not, and then reads that rather than the country: a book begun with an older country would keep the old ground under the new picture. Here nothing is written, and what an older one has written is not read. */
    public static final class Unkept {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void loaded(net.minecraftforge.event.world.WorldEvent.Load e) {
            if (e.world.isRemote || !is(e.world) || !(e.world.getChunkProvider() instanceof net.minecraft.world.gen.ChunkProviderServer)) return;
            net.minecraft.world.gen.ChunkProviderServer p = (net.minecraft.world.gen.ChunkProviderServer) e.world.getChunkProvider();
            // Somebody else's machine throws out whoever is in the air for four seconds, and we ride dragons.
            ((net.minecraft.world.WorldServer) e.world).getMinecraftServer().setAllowFlight(true);
            p.chunkLoader = new Nothing(e.world.getSaveHandler().getWorldDirectory());
            for (Object o : p.loadedChunks) if (!(o instanceof LandChunk)) Hoard.LOG.warn("Some of the country had been read from the save before we could say no");
        }
    }

    /** One of Minecraft's own sort, for Forge asks such a one where the save lies each time it saves. */
    private static final class Nothing extends net.minecraft.world.chunk.storage.AnvilChunkLoader {
        Nothing(java.io.File save) {
            super(save);
        }

        @Override
        public boolean chunkExists(World w, int x, int z) {
            return false;
        }

        @Override
        public Chunk loadChunk(World w, int x, int z) {
            return null;
        }

        @Override
        public Object[] loadChunk__Async(World w, int x, int z) {
            return null;
        }

        @Override
        public void saveChunk(World w, Chunk c) {
        }

        @Override
        public boolean writeNextIO() {
            return false;
        }
    }

    public static boolean is(World w) {
        return w != null && w.provider.getDimensionId() == 0 && w.getWorldInfo().getTerrainType() == TYPE;
    }

    @Override
    public boolean getCanBeCreated() {
        return false;
    }

    @Override
    public IChunkProvider getChunkGenerator(World world, String options) {
        return new Chunks(world);
    }

    /** The ordinary overworld in any other kind of world. */
    public static final class Provider extends WorldProviderSurface {
        @Override
        public BlockPos getRandomizedSpawnPoint() {
            return is(worldObj) ? start() : super.getRandomizedSpawnPoint();
        }

        @Override
        public BlockPos getSpawnPoint() {
            return is(worldObj) ? start() : super.getSpawnPoint();
        }

        @Override
        public boolean canCoordinateBeSpawn(int x, int z) {
            return is(worldObj) || super.canCoordinateBeSpawn(x, z);
        }

        @Override
        public float calculateCelestialAngle(long time, float partial) {
            return is(worldObj) ? .2f : super.calculateCelestialAngle(time, partial);
        }

        @Override
        public boolean canDoLightning(Chunk c) {
            return !is(worldObj) && super.canDoLightning(c);
        }

        @Override
        public boolean canDoRainSnowIce(Chunk c) {
            return !is(worldObj) && super.canDoRainSnowIce(c);
        }
    }

    public static BlockPos start() {
        Places.Place p = Hoard.places().one("start");
        return new BlockPos(p.x, p.y, p.z);
    }

    private static final class LandChunk extends Chunk {
        LandChunk(World w, int x, int z) {
            super(w, x, z);
        }

        /** The country is the same every time, so there is nothing to keep. */
        @Override
        public boolean needsSaving(boolean all) {
            return false;
        }
    }

    private static final class Chunks implements IChunkProvider {
        private final World world;

        Chunks(World world) {
            this.world = world;
        }

        @Override
        public Chunk provideChunk(int cx, int cz) {
            Chunk c = new LandChunk(world, cx, cz);
            LandFile land = Hoard.land();
            char solid = (char) Block.BLOCK_STATE_IDS.get(Hoard.LAND.getDefaultState()), wet = (char) Block.BLOCK_STATE_IDS.get(Hoard.WATER.getDefaultState());
            ExtendedBlockStorage[] all = c.getBlockStorageArray();
            for (int s = 0; s < Land.HEIGHT / 16; s++) {
                if (!land.any(cx, s, cz)) continue;
                ExtendedBlockStorage e = new ExtendedBlockStorage(s * 16, true);
                char[] data = e.getData();
                short[] cells = land.cells(cx, s, cz);
                for (int i = 0; i < 4096; i++) {
                    Vox v = Vox.of(cells[i]);
                    if (v.solid) data[i] = solid;
                    else if (v.look == Vox.Look.WATER) data[i] = wet;
                }
                e.removeInvalidBlocks();
                java.util.Arrays.fill(e.getSkylightArray().getData(), (byte) 0xFF);
                all[s] = e;
            }
            java.util.Arrays.fill(c.getBiomeArray(), (byte) BiomeGenBase.plains.biomeID);
            c.setTerrainPopulated(true);
            c.setLightPopulated(true);
            return c;
        }

        @Override
        public Chunk provideChunk(BlockPos p) {
            return provideChunk(p.getX() >> 4, p.getZ() >> 4);
        }

        @Override
        public boolean chunkExists(int x, int z) {
            return true;
        }

        @Override
        public void populate(IChunkProvider p, int x, int z) {
        }

        @Override
        public boolean populateChunk(IChunkProvider p, Chunk c, int x, int z) {
            return false;
        }

        @Override
        public boolean saveChunks(boolean all, IProgressUpdate progress) {
            return true;
        }

        @Override
        public void saveExtraData() {
        }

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
            return "Hoard";
        }

        @Override
        public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos p) {
            return Collections.emptyList();
        }

        @Override
        public BlockPos getStrongholdGen(World w, String what, BlockPos p) {
            return null;
        }

        @Override
        public int getLoadedChunkCount() {
            return 0;
        }

        @Override
        public void recreateStructures(Chunk c, int x, int z) {
        }
    }
}
