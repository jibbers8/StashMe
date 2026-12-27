package com.riftfall.world;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import java.util.Arrays;

import com.riftfall.core.FloorLayout;

/**
 * One cell of a floor, filled in memory and then written to the world in one go.
 * Setting blocks one at a time makes the game work out the light again for each of them, which took a second or two per
 * room. Here the light is spread once, at the end, by the same rules the game uses, so later changes still agree with it.
 */
final class RoomCanvas {
    private static final int W = FloorLayout.CELL, HALF = W / 2;
    /** Whole chunk sections, so that each can be written and sent as a unit. */
    static final int LOW = 48, HIGH = 95;
    private static final int H = HIGH - LOW + 1;
    private static final IBlockState AIR = Blocks.air.getDefaultState();

    private final World world;
    private final int x0, z0;
    private final IBlockState[] cells = new IBlockState[W * W * H];
    private final byte[] opacity = new byte[W * W * H], light = new byte[W * W * H];

    RoomCanvas(World world, BlockPos center) {
        this.world = world;
        x0 = center.getX() - HALF;
        z0 = center.getZ() - HALF;
        Arrays.fill(cells, AIR);
    }

    private static int at(int x, int y, int z) {
        return (y * W + z) * W + x;
    }

    /** World coordinates. Anything outside the cell is left out. */
    void set(int x, int y, int z, IBlockState s) {
        x -= x0;
        y -= LOW;
        z -= z0;
        if (x >= 0 && z >= 0 && y >= 0 && x < W && z < W && y < H) cells[at(x, y, z)] = s;
    }

    IBlockState get(int x, int y, int z) {
        x -= x0;
        y -= LOW;
        z -= z0;
        return x >= 0 && z >= 0 && y >= 0 && x < W && z < W && y < H ? cells[at(x, y, z)] : AIR;
    }

    void write() {
        int cx0 = x0 >> 4, cz0 = z0 >> 4, cx1 = x0 + W - 1 >> 4, cz1 = z0 + W - 1 >> 4;
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) blocks(world.getChunkFromChunkCoords(cx, cz));
        measure();
        byte[] sky = new byte[light.length];
        openSky(sky);
        spread(sky);
        byte[] lamps = light.clone();
        spread(lamps);
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) {
                Chunk c = world.getChunkFromChunkCoords(cx, cz);
                light(c, sky, lamps);
                c.setLightPopulated(true);
                c.setModified(true);
                send(c);
            }
    }

    private void blocks(Chunk c) {
        ExtendedBlockStorage[] sections = c.getBlockStorageArray();
        int[] tops = c.getHeightMap();
        int ax = Math.max(0, x0 - c.xPosition * 16), bx = Math.min(16, x0 + W - c.xPosition * 16);
        int az = Math.max(0, z0 - c.zPosition * 16), bz = Math.min(16, z0 + W - c.zPosition * 16);
        for (int s = LOW >> 4; s <= HIGH >> 4; s++) {
            if (sections[s] == null) {
                sections[s] = new ExtendedBlockStorage(s << 4, true);
                // Until something is built beside it, everything here stands under the open sky.
                Arrays.fill(sections[s].getSkylightArray().getData(), (byte) 0xFF);
            }
            for (int y = 0; y < 16; y++)
                for (int z = az; z < bz; z++)
                    for (int x = ax; x < bx; x++) {
                        IBlockState now = cells[at(c.xPosition * 16 + x - x0, (s << 4) + y - LOW, c.zPosition * 16 + z - z0)];
                        if (sections[s].get(x, y, z) != now) sections[s].set(x, y, z, now);
                    }
        }
        for (Object o : c.getTileEntityMap().keySet().toArray()) {
            BlockPos p = (BlockPos) o;
            if (p.getX() >= x0 && p.getX() < x0 + W && p.getZ() >= z0 && p.getZ() < z0 + W) world.removeTileEntity(p);
        }
        for (int z = az; z < bz; z++)
            for (int x = ax; x < bx; x++) {
                int top = H - 1;
                while (top >= 0 && cells[at(c.xPosition * 16 + x - x0, top, c.zPosition * 16 + z - z0)].getBlock().getLightOpacity() == 0) top--;
                tops[z << 4 | x] = top < 0 ? 0 : top + LOW + 1;
            }
    }

    private void measure() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 0, i = 0; y < H; y++)
            for (int z = 0; z < W; z++)
                for (int x = 0; x < W; x++, i++) {
                    Block b = cells[i].getBlock();
                    if (b == Blocks.air) continue;
                    opacity[i] = (byte) Math.min(15, b.getLightOpacity());
                    light[i] = (byte) b.getLightValue(world, p.set(x0 + x, LOW + y, z0 + z));
                }
    }

    private void openSky(byte[] sky) {
        for (int z = 0; z < W; z++)
            for (int x = 0; x < W; x++)
                for (int y = H - 1, v = 15; y >= 0 && v > 0; y--) {
                    int i = at(x, y, z), o = opacity[i];
                    v -= o == 0 && v < 15 ? 1 : o;
                    if (v > 0) sky[i] = (byte) v;
                }
    }

    /** Brightest first, so that each cell is settled the first time it is reached. */
    private void spread(byte[] v) {
        int[][] ring = new int[16][];
        int[] n = new int[16];
        for (int i = 0; i < v.length; i++) n[v[i]]++;
        for (int l = 0; l < 16; l++) ring[l] = new int[l == 0 ? 0 : n[l] + 64];
        Arrays.fill(n, 0);
        for (int i = 0; i < v.length; i++) if (v[i] > 1) ring[v[i]][n[v[i]]++] = i;
        for (int l = 15; l > 1; l--)
            for (int k = 0; k < n[l]; k++) {
                int i = ring[l][k];
                if (v[i] != l) continue;
                int x = i % W, z = i / W % W, y = i / (W * W);
                for (int d = 0; d < 6; d++) {
                    int j;
                    if (d == 0 && x > 0) j = i - 1;
                    else if (d == 1 && x < W - 1) j = i + 1;
                    else if (d == 2 && z > 0) j = i - W;
                    else if (d == 3 && z < W - 1) j = i + W;
                    else if (d == 4 && y > 0) j = i - W * W;
                    else if (d == 5 && y < H - 1) j = i + W * W;
                    else continue;
                    int to = l - Math.max(1, opacity[j]);
                    if (to <= v[j]) continue;
                    v[j] = (byte) to;
                    if (n[to] == ring[to].length) ring[to] = Arrays.copyOf(ring[to], n[to] * 2 + 64);
                    ring[to][n[to]++] = j;
                }
            }
    }

    private void light(Chunk c, byte[] sky, byte[] lamps) {
        for (int s = LOW >> 4; s <= HIGH >> 4; s++) {
            ExtendedBlockStorage e = c.getBlockStorageArray()[s];
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        int lx = c.xPosition * 16 + x - x0, lz = c.zPosition * 16 + z - z0;
                        if (lx < 0 || lz < 0 || lx >= W || lz >= W) continue;
                        int i = at(lx, (s << 4) + y - LOW, lz);
                        e.setExtSkylightValue(x, y, z, sky[i]);
                        e.setExtBlocklightValue(x, y, z, lamps[i]);
                    }
        }
    }

    private void send(Chunk c) {
        if (!(world instanceof WorldServer)) return;
        int mask = 0;
        for (int s = LOW >> 4; s <= HIGH >> 4; s++) mask |= 1 << s;
        S21PacketChunkData packet = null;
        for (EntityPlayer p : world.playerEntities) {
            // Players who have not been sent this chunk at all will get the finished one.
            if (!(p instanceof EntityPlayerMP) || !((WorldServer) world).getPlayerManager().isPlayerWatchingChunk((EntityPlayerMP) p, c.xPosition, c.zPosition)) continue;
            if (packet == null) packet = new S21PacketChunkData(c, false, mask);
            ((EntityPlayerMP) p).playerNetServerHandler.sendPacket(packet);
        }
    }

    /** Lets light cross into a neighbour that was built earlier. */
    static void blend(World w, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (BlockPos p : BlockPos.getAllInBox(new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1))) {
            w.checkLightFor(EnumSkyBlock.BLOCK, p);
            w.checkLightFor(EnumSkyBlock.SKY, p);
        }
    }
}
