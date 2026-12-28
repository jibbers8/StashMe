package com.riftfall.world;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.block.TileCasting;
import com.riftfall.core.Casting;
import com.riftfall.core.Flesh;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Furniture;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;
import com.riftfall.core.RoomType;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Puts a {@link RoomPlan} into the world, and builds the ways between rooms. */
public final class RoomBuilder {
    /** Players stand at this height at every door. */
    public static final int Y = 64;
    private static final int DOOR = 2;
    private static final int HALF = FloorLayout.CELL / 2;

    private final World world;
    private final BlockPos center;
    private final Room room;
    private final Palette pal;
    private final Random rand;
    private final RoomCanvas out;
    private final Map<BlockPos, Casting> cast = new HashMap<BlockPos, Casting>();

    private RoomBuilder(World world, BlockPos center, Room room, Palette pal) {
        this.world = world;
        this.center = center;
        this.room = room;
        this.pal = pal;
        this.rand = new Random(room.decorSeed);
        this.out = new RoomCanvas(world, center);
    }

    public static BlockPos center(BlockPos origin, Room r) {
        return origin.add(r.gx * FloorLayout.CELL + HALF, 0, r.gz * FloorLayout.CELL + HALF);
    }

    /** A block that exists only under built rooms, used to find leftovers from a crashed session. */
    private static BlockPos marker(BlockPos center) {
        return new BlockPos(center.getX(), RoomCanvas.LOW, center.getZ());
    }

    public static boolean isBuilt(World w, BlockPos center) {
        return !w.isAirBlock(marker(center));
    }

    public static void clear(World w, BlockPos center) {
        new RoomCanvas(w, center).write();
    }

    public static void build(World w, BlockPos center, Room r, RoomPlan plan, Palette pal) {
        long start = System.nanoTime();
        RoomBuilder b = new RoomBuilder(w, center, r, pal);
        b.out.set(center.getX(), RoomCanvas.LOW, center.getZ(), Blocks.bedrock.getDefaultState());
        b.run(plan);
        b.out.write();
        for (Map.Entry<BlockPos, Casting> e : b.cast.entrySet()) {
            TileCasting t = new TileCasting();
            t.casting = e.getValue();
            w.setTileEntity(e.getKey(), t);
            // The chunk has been sent already, and it does not carry this.
            w.markBlockForUpdate(e.getKey());
        }
        for (int d = 0; d < 4; d++) if (r.doors[d]) b.meetNeighbour(d);
        Riftfall.LOG.debug("Built " + r.shape + " in " + (System.nanoTime() - start) / 1000000 + " ms");
    }

    /** The two halves of a passage are lit separately, so the light has to be joined where they touch. */
    private void meetNeighbour(int d) {
        BlockPos next = center.add(Room.DX[d] * FloorLayout.CELL, 0, Room.DZ[d] * FloorLayout.CELL);
        if (!isBuilt(world, next)) return;
        int in = Room.DX[d] > 0 || Room.DZ[d] > 0 ? HALF - 1 : -HALF;
        int x = center.getX() + Math.abs(Room.DX[d]) * in, z = center.getZ() + Math.abs(Room.DZ[d]) * in, sx = Math.abs(Room.DZ[d]) * DOOR, sz = Math.abs(Room.DX[d]) * DOOR;
        RoomCanvas.blend(world, x - sx, Y - 2, z - sz, x + sx, Y + 2, z + sz);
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
        out.set(center.getX() + x, Y + dy, center.getZ() + z, s);
    }

    private void run(RoomPlan plan) {
        for (int y = RoomPlan.LOW; y <= RoomPlan.HIGH; y++)
            for (int x = -RoomPlan.R; x <= RoomPlan.R; x++)
                for (int z = -RoomPlan.R; z <= RoomPlan.R; z++) {
                    int m = plan.at(x, y, z);
                    if (m != RoomPlan.AIR) set(x, y, z, pal.of(m));
                }
        for (Casting c : plan.castings) cast(c);
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            if (pal.city()) throat(d);
            else doorway(d);
            passage(d);
            int off = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 1;
            for (int side = -DOOR; side <= DOOR; side++)
                for (int y = 0; y < 4; y++) along(d, off, side, y, room.hidden[d] ? pal.of(RoomPlan.WALL) : Blocks.air.getDefaultState());
        }
        BlockRift.Type t = fixture(room.type);
        if (t != null) set(plan.focusX, plan.floorOr(plan.focusX, plan.focusZ, 0), plan.focusZ, Riftfall.block.of(t));
    }

    /** The block that draws a big casting hides inside its crown, which is solid whatever the rest of it is. */
    private void cast(Casting c) {
        double up = c.ladle ? .1 : .96, away = Math.sin(c.tilt) * c.height * up;
        BlockPos p = center.add(Math.round(c.x + Math.cos(c.lean) * away), Y + Math.floor(c.y + Math.cos(c.tilt) * c.height * up), Math.round(c.z + Math.sin(c.lean) * away));
        out.set(p.getX(), p.getY(), p.getZ(), Riftfall.casting.getDefaultState());
        Casting k = new Casting();
        k.x = c.x + .5 + center.getX() - p.getX();
        k.y = c.y + Y - p.getY();
        k.z = c.z + .5 + center.getZ() - p.getZ();
        k.radius = c.radius;
        k.height = c.height;
        k.tilt = c.tilt;
        k.lean = c.lean;
        k.chip = c.chip;
        k.metal = c.metal;
        k.ladle = c.ladle;
        k.swings = c.swings;
        cast.put(p, k);
    }

    /** Worn sill, moulded jambs, an arched head with a carved stone in it and a small bell every visitor passes under. */
    private void doorway(int d) {
        int off = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 1;
        boolean hidden = room.hidden[d];
        // Steps turned over, thick against the jambs.
        int left = Room.DX[d] != 0 ? 0 : 3, right = Room.DX[d] != 0 ? 2 : 1;
        for (int i = off; i <= off + 1; i++) {
            // Bricked up one block deep, which is all that breaking it open takes away.
            boolean blind = hidden && i == off;
            for (int side = -DOOR - 1; side <= DOOR + 1; side++) {
                boolean jamb = Math.abs(side) == DOOR + 1;
                for (int y = -2; y <= 6; y++) {
                    int m = y == -2 ? RoomPlan.BASE : y == -1 ? i == off ? RoomPlan.TILE : RoomPlan.PATH
                            : blind ? RoomPlan.WALL
                            : jamb ? y == 0 ? RoomPlan.PLINTH : y == 4 ? RoomPlan.CORNICE : y > 4 ? RoomPlan.WALL : RoomPlan.PILLAR
                            : y < 4 ? RoomPlan.AIR
                            : y == 4 ? Math.abs(side) == DOOR ? RoomPlan.COVE + (side < 0 ? left : right) : RoomPlan.AIR
                            : y == 5 ? side == 0 ? RoomPlan.ACCENT : RoomPlan.PLINTH : RoomPlan.CORNICE;
                    if (i > off && y == -1) continue;
                    along(d, i, side, y, m);
                }
            }
        }
        if (!hidden) along(d, off, 0, 4, RoomPlan.BELL);
    }

    /** A plain frame with the valve set in it. */
    private void throat(int d) {
        int off = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 1;
        for (int i = off - 1; i <= off + 2; i++) {
            boolean lip = i == off - 1 || i == off + 2;
            for (int side = -DOOR - 4; side <= DOOR + 4; side++)
                for (int y = -2; y <= 8; y++) {
                    int a = Math.abs(side);
                    if (a <= DOOR && y >= 0 && y < 5) {
                        if (i >= off) along(d, i, side, y, room.hidden[d] && i == off ? RoomPlan.WALL : RoomPlan.AIR);
                    } else if (y < 0) {
                        if (i >= off && a <= DOOR + 2) along(d, i, side, y, y == -1 ? RoomPlan.PATH : RoomPlan.BASE);
                    } else if (lip ? a <= DOOR + 1 && y < 7 : true)
                        living(d, i, side, y, a == DOOR + 1 && y < 5 || y == 5 && a <= DOOR + 1 ? y == 4 ? Flesh.METAL : Flesh.TRUNK : Flesh.green(i + d * 40, y, side) > .45 ? Flesh.CANOPY : Flesh.SHELL);
                }
        }
    }

    private void living(int d, int i, int side, int y, Flesh f) {
        along(d, i, side, y, RoomPlan.LIVE + f.ordinal());
    }

    /** From one terrace to the next, under cover, though not all of the cover is still there. */
    private void skyway(int d, int i, int drop, int free) {
        boolean rib = i % 5 == 0, crack = i % 10 == 7 || i % 10 == 8;
        for (int s = -4; s <= 4; s++) {
            int a = Math.abs(s);
            for (int y = -2; y < 7; y++) {
                boolean air = y >= 0 && (a < 3 && y < 4 || a < 2 && y < 5);
                if (air || a == 4 && (y < 0 || y > 4)) continue;
                boolean bare = !rib && crack && s < 0;
                if (y > 3 && crack && s < 1 && a < 2) continue;
                living(d, i, s, y - drop, y == -2 ? Flesh.GROWTH : y == -1 ? a < 2 ? Flesh.PATH : a == 2 ? bare ? Flesh.MOSS : Flesh.OVERGROWN : Flesh.GROWTH
                        : y > 3 ? rib ? Flesh.TRUNK : bare || Flesh.green(i + d * 40, y, s) < .42 ? Flesh.GROWTH : Flesh.CANOPY : rib ? Flesh.TRUNK : Flesh.green(i + d * 40, y, s) > .52 ? Flesh.CANOPY : y == 0 ? Flesh.PLINTH : bare ? y == 1 ? Flesh.SPLIT : Flesh.GROWTH : Flesh.SHELL);
            }
        }
    }

    private void along(int d, int i, int side, int y, int m) {
        along(d, i, side, y, pal.of(m));
    }

    private void along(int d, int i, int side, int y, Furniture f, int facing) {
        along(d, i, side, y, RoomPlan.THINGS + f.ordinal() * 4 + (facing & 3));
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

    /** From this room's door to the edge of its cell, where the neighbour's half meets it a block or two down and dead centre. */
    private void passage(int d) {
        int from = (Room.DX[d] != 0 ? room.halfX : room.halfZ) + 2;
        double sway = rand.nextDouble() * 6;
        // The city only has half steps, so it goes down by one where the others go by two.
        int deep = pal.city() ? 1 : 2;
        for (int i = from; i <= HALF; i++) {
            // Cells are even-sized, so only the positive side owns the shared boundary plane.
            if (i == HALF && (Room.DX[d] > 0 || Room.DZ[d] > 0)) continue;
            int drop = Math.min(deep, i - from), free = Math.min(i - from, HALF - i);
            // Some rooms have walls thick enough to reach out here, and would stand right across it.
            for (int s = -DOOR; s <= DOOR; s++) for (int y = 0; y < 5; y++) along(d, i, s, y - drop, RoomPlan.AIR);
            switch (pal) {
                case UNDERCROFT: crack(d, i, drop, free, sway, i > from + 3); break;
                case CASTING_FLOOR: flue(d, i, drop); break;
                case SUN_TERRACES: skyway(d, i, drop, free); break;
                default: bridge(d, i, drop, free);
            }
            // Down from the sill by steps rather than ledges.
            if (i > from && i <= from + deep) for (int s = -1; s <= 1; s++) along(d, i, s, -drop, (pal == Palette.BELFRY || pal.city() ? RoomPlan.OAK_STEP : RoomPlan.STEP) + (d + 2 & 3));
        }
    }

    /** Which way to face to look towards higher side numbers. */
    private static int across(int d) {
        return Room.DX[d] != 0 ? 2 : 1;
    }

    /** Where the ground split when the bell went through. The parish shored it up with what was left of the pews. */
    private void crack(int d, int i, int drop, int free, double sway, boolean level) {
        int shift = (int) Math.round(Math.sin(i * .55 + sway) * Math.min(1, free / 2.0));
        int wide = 2, tall = free < 1 ? 4 : 5 + Math.min(3, free);
        for (int y = -drop - 2; y <= tall + 1; y++)
            for (int s = -wide - 3; s <= wide + 3; s++) {
                int half = wide - Math.max(0, (y + drop - 3) / 2), a = Math.abs(s);
                boolean inside = y >= -drop && y < tall && a <= Math.max(0, half);
                if (!inside && (a > half + 2 || y > tall)) continue;
                along(d, i, s + shift, y, inside ? RoomPlan.AIR : y == -drop - 1 && a <= wide ? a <= 1 ? RoomPlan.PATH : RoomPlan.DIRT : y < -drop + 1 && rand.nextInt(3) == 0 ? RoomPlan.DIRT : RoomPlan.ROCK);
            }
        int way = across(d), side = i % 8 < 4 ? 1 : -1;
        if (i % 4 == 0 && free > 0 && level) {
            // A frame of roof timbers every few paces, but none over the steps, where it would be at head height.
            for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 3; y++) along(d, i, s * wide + shift, y - drop, RoomPlan.POLE);
            for (int s = -wide; s <= wide; s++) along(d, i, s + shift, 3 - drop, Room.DX[d] != 0 ? RoomPlan.BEAM_Z : RoomPlan.BEAM_X);
        } else if (i % 4 == 2) along(d, i, side * wide + shift, 1 - drop, Furniture.SCONCE, side > 0 ? way + 2 : way);
        else if (rand.nextInt(3) > 0) {
            Furniture[] left = {Furniture.SILT, Furniture.BUCKET, Furniture.BOOTS, Furniture.WREATH, Furniture.TALLOW, Furniture.ROPE_COIL, Furniture.UMBRELLAS, Furniture.REEDS};
            along(d, i, side * wide + shift, -drop, left[rand.nextInt(left.length)], side > 0 ? way + 2 : way);
        }
        if (i % 4 != 0 && free > 1 && rand.nextInt(3) > 0) along(d, i, shift, tall - 1, Furniture.ROOTS, rand.nextInt(4));
    }

    /** A brick flue with iron ribs, and the fire still showing through the mouths in its sides. */
    private void flue(int d, int i, int drop) {
        boolean rib = i % 4 == 0;
        int way = across(d), left = Room.DX[d] != 0 ? 0 : 3, right = Room.DX[d] != 0 ? 2 : 1;
        for (int y = -2; y <= 6; y++)
            for (int s = -5; s <= 5; s++) {
                int a = Math.abs(s), half = y < 0 ? -1 : y < 3 ? 3 : y == 3 ? 2 : y == 4 ? 1 : -1;
                int m = a <= half ? RoomPlan.AIR : y == -2 ? RoomPlan.BASE : y == -1 ? a <= 1 ? RoomPlan.PATH : a == 2 ? RoomPlan.HOOP : RoomPlan.FLOOR
                        : y >= 5 ? RoomPlan.VAULT : y == 0 ? RoomPlan.PLINTH : y < 3 ? RoomPlan.LOW_WALL : RoomPlan.BASE;
                if (y >= 3 && y <= 4 && a == half + 1) m = RoomPlan.COVE + (s < 0 ? left : right);
                if (a > half + 2 && y > -1 && y < 5) continue;
                along(d, i, s, y - drop, m);
            }
        if (rib) for (int s = -1; s <= 1; s += 2) {
            for (int y = 0; y < 3; y++) along(d, i, 3 * s, y - drop, RoomPlan.STANCHION);
            along(d, i, s, 4 - drop, Room.DX[d] != 0 ? RoomPlan.GIRDER_Z : RoomPlan.GIRDER_X);
            along(d, i, 0, 4 - drop, Room.DX[d] != 0 ? RoomPlan.GIRDER_Z : RoomPlan.GIRDER_X);
        }
        else if (i % 4 == 2) for (int s = -1; s <= 1; s += 2) along(d, i, 4 * s, 1 - drop, Furniture.FURNACE, s > 0 ? way + 2 : way);
        else if (rand.nextInt(3) == 0) {
            int s = rand.nextBoolean() ? 3 : -3;
            Furniture[] left0 = {Furniture.COKE, Furniture.BUCKET, Furniture.INGOTS, Furniture.TROLLEY, Furniture.ROPE_COIL};
            along(d, i, s, -drop, left0[rand.nextInt(left0.length)], s > 0 ? way + 2 : way);
        }
        // The bend at each end leaves a gap over the step.
        if (drop < 2) for (int s = -2; s <= 2; s++) along(d, i, s, 6 - drop, RoomPlan.VAULT);
    }

    /** Boards laid on ropes, with a rope to hold and small bells that say how hard the wind is blowing. */
    private void bridge(int d, int i, int drop, int free) {
        int wide = free < 2 ? 2 : 1;
        for (int s = -wide; s <= wide; s++) along(d, i, s, -drop - 1, RoomPlan.DECK);
        for (int s = -1; s <= 1; s += 2) {
            int edge = s * (wide + 1);
            along(d, i, edge, -drop - 1, Room.DX[d] != 0 ? RoomPlan.BEAM_X : RoomPlan.BEAM_Z);
            if (i % 3 != 0) continue;
            along(d, i, edge, -drop, RoomPlan.POLE);
            along(d, i, edge, 1 - drop, i % 2 == 0 ? RoomPlan.CANDLES : RoomPlan.THINGS + Furniture.NEST.ordinal() * 4);
            for (int y = -drop - 2; y > -drop - 4; y--) along(d, i, edge, y, RoomPlan.ROPE);
            along(d, i, edge, -drop - 4, RoomPlan.BELL);
        }
        if (i % 6 == 4) for (int y = -drop - 2; y > -drop - 9; y--) along(d, i, 0, y, y == -drop - 2 ? RoomPlan.HOOP : RoomPlan.THINGS + Furniture.CHAIN.ordinal() * 4);
    }
}
