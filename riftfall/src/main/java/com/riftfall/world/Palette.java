package com.riftfall.world;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockBronze;
import com.riftfall.block.BlockProp;
import com.riftfall.core.RoomPlan;

import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockStone;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;

import java.util.Random;

/** What each act is built from. Lists repeat an entry to make it commoner. */
public enum Palette {
    UNDERCROFT("The Undercroft") {
        @Override
        void fill() {
            floor = new IBlockState[]{brick(0), brick(0), brick(2), stone(BlockStone.EnumType.ANDESITE), Blocks.cobblestone.getDefaultState()};
            path = new IBlockState[]{stone(BlockStone.EnumType.ANDESITE_SMOOTH), stone(BlockStone.EnumType.ANDESITE_SMOOTH), brick(2)};
            base = new IBlockState[]{Blocks.mossy_cobblestone.getDefaultState(), brick(1), Blocks.cobblestone.getDefaultState()};
            wall = new IBlockState[]{brick(0), brick(0), brick(0), brick(1), brick(2)};
            pillar = brick(0);
            trim = brick(3);
            accent = bronze(BlockBronze.Type.GREEN);
            beam = Blocks.planks.getStateFromMeta(5);
            hazard = Blocks.water.getDefaultState();
            gate = Blocks.iron_bars.getDefaultState();
            slab = Blocks.stone_slab.getStateFromMeta(5);
            stairs = Blocks.stone_brick_stairs;
            plank = Blocks.planks.getStateFromMeta(1);
            rock = new IBlockState[]{Blocks.stone.getDefaultState(), Blocks.stone.getDefaultState(), Blocks.cobblestone.getDefaultState(), stone(BlockStone.EnumType.ANDESITE), Blocks.mossy_cobblestone.getDefaultState()};
        }
    },
    CASTING_FLOOR("The Casting Floor") {
        @Override
        void fill() {
            floor = new IBlockState[]{Blocks.brick_block.getDefaultState(), Blocks.brick_block.getDefaultState(), clay(EnumDyeColor.BROWN), clay(EnumDyeColor.GRAY)};
            path = new IBlockState[]{clay(EnumDyeColor.GRAY), clay(EnumDyeColor.GRAY), clay(EnumDyeColor.BLACK)};
            base = new IBlockState[]{clay(EnumDyeColor.BLACK), clay(EnumDyeColor.BLACK), Blocks.nether_brick.getDefaultState()};
            wall = new IBlockState[]{Blocks.brick_block.getDefaultState(), Blocks.brick_block.getDefaultState(), Blocks.brick_block.getDefaultState(), Blocks.nether_brick.getDefaultState()};
            pillar = Blocks.nether_brick.getDefaultState();
            trim = bronze(BlockBronze.Type.PLAIN);
            accent = bronze(BlockBronze.Type.BAND);
            beam = Blocks.nether_brick.getDefaultState();
            hazard = Blocks.lava.getDefaultState();
            gate = Blocks.nether_brick_fence.getDefaultState();
            slab = Blocks.stone_slab.getStateFromMeta(4);
            stairs = Blocks.nether_brick_stairs;
            plank = Blocks.planks.getStateFromMeta(5);
            rock = new IBlockState[]{Blocks.coal_block.getDefaultState(), clay(EnumDyeColor.BLACK), clay(EnumDyeColor.GRAY), Blocks.cobblestone.getDefaultState()};
        }
    },
    BELFRY("The Belfry, Inverted") {
        @Override
        void fill() {
            floor = new IBlockState[]{stone(BlockStone.EnumType.DIORITE_SMOOTH), stone(BlockStone.EnumType.DIORITE), stone(BlockStone.EnumType.ANDESITE), stone(BlockStone.EnumType.ANDESITE_SMOOTH)};
            path = new IBlockState[]{stone(BlockStone.EnumType.DIORITE_SMOOTH), stone(BlockStone.EnumType.DIORITE_SMOOTH), stone(BlockStone.EnumType.DIORITE)};
            base = new IBlockState[]{stone(BlockStone.EnumType.ANDESITE), brick(0)};
            wall = new IBlockState[]{brick(0), stone(BlockStone.EnumType.ANDESITE_SMOOTH), stone(BlockStone.EnumType.ANDESITE_SMOOTH), brick(2)};
            pillar = stone(BlockStone.EnumType.DIORITE_SMOOTH);
            trim = bronze(BlockBronze.Type.GREEN);
            accent = bronze(BlockBronze.Type.BAND);
            beam = Blocks.planks.getStateFromMeta(5);
            hazard = Blocks.air.getDefaultState();
            gate = Blocks.iron_bars.getDefaultState();
            slab = Blocks.stone_slab.getStateFromMeta(0);
            stairs = Blocks.stone_brick_stairs;
            plank = Blocks.planks.getStateFromMeta(1);
            rock = new IBlockState[]{Blocks.stone.getDefaultState(), stone(BlockStone.EnumType.ANDESITE), Blocks.cobblestone.getDefaultState()};
        }
    };

    public final String title;
    protected IBlockState[] floor, path, base, wall, rock;
    protected Block stairs;
    protected IBlockState plank;
    /** Shafts of columns, and what caps them. */
    public IBlockState pillar, trim;
    /** Inlays and bands. */
    public IBlockState accent;
    public IBlockState beam;
    /** Fills channels in the floor. Air means an open drop. */
    public IBlockState hazard;
    public IBlockState gate;
    public IBlockState slab;

    Palette(String title) {
        this.title = title;
        fill();
    }

    abstract void fill();

    private int px, py, pz;

    /** Says where the next blocks are going. Building only ever happens on the server thread. */
    Palette at(int x, int y, int z) {
        px = x;
        py = y;
        pz = z;
        return this;
    }

    /** The block for a material in a room plan. */
    public IBlockState of(byte m, Random r) {
        switch (m) {
            case RoomPlan.FLOOR: return floor(r);
            case RoomPlan.PATH: return path(r);
            case RoomPlan.BASE: return base(r);
            case RoomPlan.WALL: return wall(r);
            case RoomPlan.PILLAR: return pillar;
            case RoomPlan.TRIM: return trim;
            case RoomPlan.ACCENT: return accent;
            case RoomPlan.BEAM: return beam;
            case RoomPlan.ROCK: return rock(r);
            case RoomPlan.CLAY: return r.nextInt(5) == 0 ? Blocks.hardened_clay.getDefaultState() : clay(EnumDyeColor.ORANGE);
            case RoomPlan.BRONZE: return bronze(r.nextInt(12) == 0 ? BlockBronze.Type.GREEN : BlockBronze.Type.PLAIN);
            case RoomPlan.GREEN: return bronze(r.nextInt(7) == 0 ? BlockBronze.Type.PLAIN : BlockBronze.Type.GREEN);
            case RoomPlan.LIGHT: return Blocks.sea_lantern.getDefaultState();
            case RoomPlan.BARS: return Blocks.iron_bars.getDefaultState();
            case RoomPlan.LIQUID: return hazard.getBlock() == Blocks.air ? Blocks.water.getDefaultState() : hazard;
            case RoomPlan.SLAB: return slab;
            case RoomPlan.BARRIER: return Blocks.barrier.getDefaultState();
            case RoomPlan.PLANK: return plank;
            case RoomPlan.FIRE: return Blocks.lava.getDefaultState();
            case RoomPlan.CANDLES: return prop(BlockProp.Type.CANDLES);
            case RoomPlan.ROPE: return prop(BlockProp.Type.ROPE);
            case RoomPlan.CRACK: return prop(BlockProp.Type.CRACK);
            case RoomPlan.SHARDS: return prop(BlockProp.Type.SHARDS);
            case RoomPlan.BELL: return prop(BlockProp.Type.BELL);
            case RoomPlan.GREAT_BELL: return prop(BlockProp.Type.GREAT_BELL);
            case RoomPlan.COFFIN: return prop(BlockProp.Type.COFFIN);
            case RoomPlan.MOULD: return prop(BlockProp.Type.MOULD);
            case RoomPlan.HANDBELLS: return prop(BlockProp.Type.HANDBELLS);
            default:
                // Steps, in the order of Room.DX and DZ.
                return stairs.getDefaultState().withProperty(BlockStairs.FACING,
                        new EnumFacing[]{EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST}[m - RoomPlan.STEP]);
        }
    }

    private static IBlockState prop(BlockProp.Type t) {
        return Riftfall.prop.of(t);
    }

    static IBlockState bronze(BlockBronze.Type t) {
        return Riftfall.bronze.of(t);
    }

    private static IBlockState brick(int variant) {
        return Blocks.stonebrick.getDefaultState().withProperty(BlockStoneBrick.VARIANT, BlockStoneBrick.EnumType.byMetadata(variant));
    }

    private static IBlockState stone(BlockStone.EnumType t) {
        return Blocks.stone.getDefaultState().withProperty(BlockStone.VARIANT, t);
    }

    private static IBlockState clay(EnumDyeColor c) {
        return Blocks.stained_hardened_clay.getDefaultState().withProperty(BlockColored.COLOR, c);
    }

    /** Picks from a list by place as well as chance, so materials come in patches with ragged edges and not as confetti. */
    private IBlockState any(IBlockState[] a, Random r) {
        double n = Math.sin(px * .43 + pz * .19 + 1.7) + Math.sin(pz * .37 - py * .53) + Math.sin((px - pz) * .23 + py * .41 + 4);
        double t = (n / 3 + 1) / 2 * .8 + r.nextDouble() * .2;
        // Towards the front of the list, where the common blocks are.
        return a[Math.min(a.length - 1, (int) (Math.max(0, t - .25) / .75 * a.length))];
    }

    public IBlockState floor(Random r) {
        return any(floor, r);
    }

    public IBlockState path(Random r) {
        return any(path, r);
    }

    public IBlockState base(Random r) {
        return any(base, r);
    }

    public IBlockState rock(Random r) {
        return any(rock, r);
    }

    public IBlockState wall(Random r) {
        return any(wall, r);
    }
}
