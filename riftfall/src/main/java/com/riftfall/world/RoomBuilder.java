package com.riftfall.world;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockProp;
import com.riftfall.block.BlockRift;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;
import com.riftfall.core.RoomType;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Puts a {@link RoomPlan} into the world, and builds the ways between rooms. */
public final class RoomBuilder {
    /** Players stand at this height at every door. */
    public static final int Y = 64;
    private static final int DOOR = 2;
    private static final int HALF = FloorLayout.CELL / 2;
    private static final int BOTTOM = Y + RoomPlan.LOW, TOP = Y + RoomPlan.HIGH;

    private final World world;
    private final BlockPos center;
    private final Room room;
    private final Palette pal;
    private final Random rand;

    private RoomBuilder(World world, BlockPos center, Room room, Palette pal) {
        this.world = world;
        this.center = center;
        this.room = room;
        this.pal = pal;
        this.rand = new Random(room.decorSeed);
    }

    public static BlockPos center(BlockPos origin, Room r) {
        return origin.add(r.gx * FloorLayout.CELL + HALF, 0, r.gz * FloorLayout.CELL + HALF);
    }

    /** A block that exists only under built rooms, used to find leftovers from a crashed session. */
    private static BlockPos marker(BlockPos center) {
        return new BlockPos(center.getX(), 1, center.getZ());
    }

    public static boolean isBuilt(World w, BlockPos center) {
        return !w.isAirBlock(marker(center));
    }

    public static void clear(World w, BlockPos center) {
        IBlockState air = Blocks.air.getDefaultState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = TOP; y >= BOTTOM; y--)
            for (int x = -HALF; x < HALF; x++)
                for (int z = -HALF; z < HALF; z++) {
                    p.set(center.getX() + x, y, center.getZ() + z);
                    if (!w.isAirBlock(p)) w.setBlockState(new BlockPos(p), air, 2);
                }
        w.setBlockState(marker(center), air, 2);
    }

    public static void build(World w, BlockPos center, Room r, RoomPlan plan, Palette pal) {
        if (isBuilt(w, center)) clear(w, center);
        w.setBlockState(marker(center), Blocks.bedrock.getDefaultState(), 2);
        new RoomBuilder(w, center, r, pal).run(plan);
    }

    public static void setGates(World w, BlockPos center, Room r, Palette pal, boolean closed) {
        for (int d = 0; d < 4; d++) if (r.doors[d] && !r.hidden[d]) fillDoor(w, center, r, d, closed ? pal.gate : Blocks.air.getDefaultState());
    }

    public static void fillDoor(World w, BlockPos center, Room r, int d, IBlockState s) {
        int off = (Room.DX[d] != 0 ? r.halfX : r.halfZ) + 1;
        for (int side = -DOOR; side <= DOOR; side++)
            for (int y = 0; y < 4; y++) {
                int x = Room.DX[d] * off + (Room.DZ[d] != 0 ? side : 0);
                int z = Room.DZ[d] * off + (Room.DX[d] != 0 ? side : 0);
                w.setBlockState(new BlockPos(center.getX() + x, Y + y, center.getZ() + z), s, 2);
            }
    }

    /** Which bricked-up door a block belongs to, or -1. */
    public static int hiddenDoorAt(BlockPos center, Room r, BlockPos p) {
        for (int d = 0; d < 4; d++) {
            if (!r.hidden[d]) continue;
            int off = (Room.DX[d] != 0 ? r.halfX : r.halfZ) + 1;
            int dx = p.getX() - center.getX(), dz = p.getZ() - center.getZ();
            int along = dx * Room.DX[d] + dz * Room.DZ[d];
            int across = Room.DX[d] != 0 ? dz : dx;
            if (along == off && Math.abs(across) <= DOOR) return d;
        }
        return -1;
    }

    private void set(int x, int dy, int z, IBlockState s) {
        world.setBlockState(new BlockPos(center.getX() + x, Y + dy, center.getZ() + z), s, 2);
    }

    private void run(RoomPlan plan) {
        for (int y = RoomPlan.LOW; y <= RoomPlan.HIGH; y++)
            for (int x = -RoomPlan.R; x <= RoomPlan.R; x++)
                for (int z = -RoomPlan.R; z <= RoomPlan.R; z++) {
                    byte m = plan.at(x, y, z);
                    if (m != RoomPlan.AIR) set(x, y, z, pal.at(x, y, z).of(m, rand));
                }
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            doorway(d);
            passage(d);
            fillDoor(world, center, room, d, room.hidden[d] ? Blocks.stonebrick.getStateFromMeta(2) : Blocks.air.getDefaultState());
        }
        BlockRift.Type t = fixture(room.type);
        if (t != null) set(plan.focusX, plan.floorOr(plan.focusX, plan.focusZ, 0), plan.focusZ, Riftfall.block.of(t));
    }

    /** A sill, bronze jambs and a double lintel with a small bell in it that every visitor passes under. */
    private void doorway(int d) {
        int off = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 1;
        for (int side = -DOOR - 1; side <= DOOR + 1; side++) {
            boolean jamb = Math.abs(side) == DOOR + 1;
            for (int y = -2; y <= 6; y++) {
                IBlockState s = y == -2 ? pal.base(rand) : y == -1 ? pal.trim : y == 6 ? side == 0 ? pal.accent : null
                        : jamb ? pal.trim : y == 4 ? pal.accent : y == 5 ? pal.trim : null;
                if (room.hidden[d] && s != null) s = pal.wall(rand);
                if (s != null) along(d, off, side, y, s);
            }
        }
    }

    private void along(int d, int i, int side, int y, IBlockState s) {
        set(Room.DX[d] * i + (Room.DZ[d] != 0 ? side : 0), y, Room.DZ[d] * i + (Room.DX[d] != 0 ? side : 0), s);
    }

    private static BlockRift.Type fixture(RoomType t) {
        switch (t) {
            case SHOP: return BlockRift.Type.SHOP;
            case REST: return BlockRift.Type.FONT;
            case EVENT: return BlockRift.Type.MYSTERY;
            case FORGE: return BlockRift.Type.FORGE;
            case TREASURE:
            case SECRET: return BlockRift.Type.CACHE;
            default: return null;
        }
    }

    /** From this room's door to the edge of its cell, where the neighbour's half meets it two blocks down and dead centre. */
    private void passage(int d) {
        int from = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 2;
        double sway = rand.nextDouble() * 6;
        for (int i = from; i <= HALF; i++) {
            // Cells are even-sized, so only the positive side owns the shared boundary plane.
            if (i == HALF && (Room.DX[d] > 0 || Room.DZ[d] > 0)) continue;
            int drop = Math.min(2, i - from), free = Math.min(i - from, HALF - i);
            switch (pal) {
                case UNDERCROFT: crack(d, i, drop, free, sway); break;
                case CASTING_FLOOR: flue(d, i, drop); break;
                default: bridge(d, i, drop, free);
            }
        }
    }

    /** Where the ground split when the bell went through. Narrow at the top, and never quite straight. */
    private void crack(int d, int i, int drop, int free, double sway) {
        int shift = (int) Math.round(Math.sin(i * .55 + sway) * Math.min(2, free / 2.0));
        int wide = free < 2 ? 2 : 1 + rand.nextInt(2), tall = free < 1 ? 4 : 5 + Math.min(4, free) + rand.nextInt(2);
        IBlockState air = Blocks.air.getDefaultState();
        for (int y = -drop - 2; y <= tall + 1; y++)
            for (int s = -wide - 3; s <= wide + 3; s++) {
                int half = wide - Math.max(0, (y - 3) / 2), a = Math.abs(s);
                boolean inside = y >= -drop && y < tall && a <= Math.max(0, half);
                if (!inside && (a > half + 2 || y > tall)) continue;
                along(d, i, s + shift, y, inside ? air : y == -drop - 1 && a <= wide ? rand.nextInt(3) == 0 ? pal.path(rand) : pal.rock(rand) : pal.rock(rand));
            }
        if (i % 4 == 1) along(d, i, shift + (i % 8 == 1 ? wide : -wide), -drop, prop(BlockProp.Type.CANDLES));
        else if (rand.nextInt(6) == 0) along(d, i, shift, -drop, prop(rand.nextInt(3) == 0 ? BlockProp.Type.SHARDS : BlockProp.Type.CRACK));
    }

    /** A round brick flue with ribs, and the fire still showing through gratings in its sides. */
    private void flue(int d, int i, int drop) {
        boolean rib = i % 4 == 0;
        for (int y = -2; y <= 6; y++)
            for (int s = -4; s <= 4; s++) {
                int a = Math.abs(s);
                int half = y < 0 ? -1 : y < 3 ? 3 : y == 3 ? 2 : y == 4 ? 1 : -1;
                if (rib) half = Math.min(half, y == 0 ? 2 : half - (y > 2 ? 1 : 0));
                if (a <= half) {
                    along(d, i, s, y - drop, Blocks.air.getDefaultState());
                    continue;
                }
                if (a > (y < 0 ? 4 : half + 2) && y < 5) continue;
                along(d, i, s, y - drop, y == -1 && a <= 1 ? pal.accent : rib && y >= 0 ? pal.trim : y == -1 ? pal.path(rand) : pal.wall(rand));
            }
        if (i % 4 == 2)
            for (int s = -1; s <= 1; s += 2) {
                along(d, i, 4 * s, 1 - drop, pal.of(RoomPlan.BARS, rand));
                along(d, i, 5 * s, 1 - drop, pal.of(RoomPlan.FIRE, rand));
            }
        // The bend at each end leaves a gap over the step.
        if (drop < 2) for (int s = -2; s <= 2; s++) along(d, i, s, 5 - drop + 1, pal.wall(rand));
    }

    /** Planks on ropes. */
    private void bridge(int d, int i, int drop, int free) {
        int wide = free < 2 ? 2 : 1;
        for (int s = -wide; s <= wide; s++)
            if (Math.abs(s) < wide || free < 2 || rand.nextInt(5) > 0) along(d, i, s, -drop - 1, pal.of(rand.nextInt(4) == 0 ? RoomPlan.BEAM : RoomPlan.PLANK, rand));
        for (int s = -1; s <= 1; s += 2) {
            along(d, i, s * (wide + 1), -drop - 1, pal.of(RoomPlan.BEAM, rand));
            if (i % 3 == 0) {
                along(d, i, s * (wide + 1), -drop, Blocks.dark_oak_fence.getDefaultState());
                if (i % 2 == 0) along(d, i, s * (wide + 1), 1 - drop, prop(BlockProp.Type.CANDLES));
                for (int y = -drop - 2; y > -drop - 4; y--) along(d, i, s * (wide + 1), y, prop(BlockProp.Type.ROPE));
                along(d, i, s * (wide + 1), -drop - 4, prop(BlockProp.Type.BELL));
            }
        }
    }

    private static IBlockState prop(BlockProp.Type t) {
        return Riftfall.prop.of(t);
    }
}
