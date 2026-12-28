package com.riftfall.world;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockBronze;
import com.riftfall.block.BlockFurniture;
import com.riftfall.block.BlockMasonry.Kind;
import com.riftfall.block.BlockMotto;
import com.riftfall.block.BlockProp;
import com.riftfall.block.BlockSteps;
import com.riftfall.block.BlockTrim;
import com.riftfall.core.Flesh;
import com.riftfall.core.Furniture;
import com.riftfall.core.RoomPlan;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;

/** What each act is built from. */
public enum Palette {
    UNDERCROFT("The Undercroft"), CASTING_FLOOR("The Casting Floor"), BELFRY("The Belfry, Inverted"), SUN_TERRACES("The Sun Terraces"), STAFF_ROOM("The Staff Room");

    /** In the order of Room.DX and DZ. */
    private static final EnumFacing[] WAYS = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};
    private static final int OAK = 3;

    public final String title;
    /** Closes a room while there is a fight in it. */
    public final IBlockState gate;
    /** Looked up once for each material. Building only ever happens on the server thread. */
    private final IBlockState[] known = new IBlockState[RoomPlan.THINGS + Furniture.values().length * 4];

    Palette(String title) {
        this.title = title;
        gate = city() ? Blocks.barrier.getDefaultState() : name().startsWith("CASTING") ? Blocks.nether_brick_fence.getDefaultState() : Blocks.iron_bars.getDefaultState();
    }

    /** What a floor is built from. The living city has the first one, and the old floors the rest until it reaches them. */
    public static Palette on(int floor) {
        return floor == 0 ? SUN_TERRACES : values()[com.riftfall.core.Scaling.act(floor)];
    }

    /** The living city, rather than the old floors. */
    public boolean city() {
        return ordinal() >= 3;
    }

    /** The block for a material in a room plan. */
    public IBlockState of(int m) {
        if (known[m] == null) known[m] = find(m);
        return known[m];
    }

    private static IBlockState live(Flesh f, boolean half) {
        return (half ? Riftfall.livingHalf : Riftfall.living).of(f);
    }

    /** What the parts every plan shares are made of here. */
    private static IBlockState body(int m) {
        if (m >= RoomPlan.GLIMMER && m < RoomPlan.GLIMMER + 16) return Riftfall.glimmer.getStateFromMeta(m - RoomPlan.GLIMMER);
        if (m >= RoomPlan.LIVE_HALF && m < RoomPlan.GLIMMER) return live(Flesh.of(m - RoomPlan.LIVE_HALF), true);
        if (m >= RoomPlan.LIVE && m < RoomPlan.LIVE_HALF) return live(Flesh.of(m - RoomPlan.LIVE), false);
        if (m >= RoomPlan.OAK_STEP && m < RoomPlan.SLATE_STEP) return live(Flesh.PATH, true);
        if (m >= RoomPlan.SLATE_STEP && m < RoomPlan.SLATE_STEP + 4) return live(Flesh.MOSS, true);
        if (RoomPlan.step(m)) return live(Flesh.PATH, true);
        switch (m) {
            case RoomPlan.FLOOR: return live(Flesh.GROUND, false);
            case RoomPlan.PATH: return live(Flesh.PATH, false);
            case RoomPlan.PLANK:
            case RoomPlan.DECK:
            case RoomPlan.TILE: return live(Flesh.METAL, false);
            case RoomPlan.BASE: return live(Flesh.SPLIT, false);
            case RoomPlan.ROCK:
            case RoomPlan.PILLAR: return live(Flesh.GROWTH, false);
            case RoomPlan.RIB: return live(Flesh.VESSEL, false);
            case RoomPlan.DIRT: return live(Flesh.MOSS, false);
            case RoomPlan.SHALLOW: return Riftfall.wade.getDefaultState();
            case RoomPlan.ACCENT: return live(Flesh.METAL, false);
            case RoomPlan.WALL:
            case RoomPlan.LOW_WALL:
            case RoomPlan.PLINTH:
            case RoomPlan.CORNICE:
            case RoomPlan.VAULT: return live(Flesh.SHELL, false);
            default: return null;
        }
    }

    private IBlockState find(int m) {
        IBlockState b = city() ? body(m) : null;
        if (b != null) return b;
        if (m >= RoomPlan.THINGS) return BlockFurniture.of(RoomPlan.thing(m), m & 3);
        if (m >= RoomPlan.MOTTO) {
            int line = (m - RoomPlan.MOTTO) / RoomPlan.MOTTO_LONG;
            return Riftfall.motto[ordinal() * 2 + line / BlockMotto.LINES].of(line % BlockMotto.LINES, (m - RoomPlan.MOTTO) % RoomPlan.MOTTO_LONG);
        }
        if (m >= RoomPlan.SLATE_STEP) return steps(OAK + 1, m - RoomPlan.SLATE_STEP, false);
        if (m >= RoomPlan.OAK_STEP) return steps(OAK, m - RoomPlan.OAK_STEP, false);
        if (m >= RoomPlan.OAK_COVE) return steps(OAK, m - RoomPlan.OAK_COVE, true);
        if (m >= RoomPlan.COVE) return steps(ordinal(), m - RoomPlan.COVE, true);
        if (m >= RoomPlan.STEP && m < RoomPlan.STEP + 4) return steps(ordinal(), m - RoomPlan.STEP, false);
        switch (m) {
            case RoomPlan.AIR: return Blocks.air.getDefaultState();
            case RoomPlan.FLOOR: return stone(Kind.FLOOR);
            case RoomPlan.PATH: return stone(Kind.PATH);
            case RoomPlan.BASE: return stone(Kind.BASE);
            case RoomPlan.WALL: return stone(Kind.WALL);
            case RoomPlan.PILLAR: return stone(Kind.PILLAR);
            case RoomPlan.TILE:
            case RoomPlan.TRIM: return stone(Kind.TILE);
            case RoomPlan.ROCK: return stone(Kind.ROCK);
            case RoomPlan.LOW_WALL: return stone(Kind.LOW);
            case RoomPlan.PLINTH: return stone(Kind.PLINTH);
            case RoomPlan.CORNICE: return stone(Kind.CORNICE);
            case RoomPlan.CARVED: return stone(Kind.CARVED);
            case RoomPlan.VAULT: return stone(Kind.VAULT);
            case RoomPlan.RIB: return stone(Kind.RIB);
            case RoomPlan.GRAVE: return stone(Kind.GRAVE);
            case RoomPlan.DIRT: return stone(Kind.DIRT);
            case RoomPlan.PANEL: return stone(Kind.PANEL);
            case RoomPlan.ACCENT: return bronze(BlockBronze.Type.BAND);
            case RoomPlan.CLAY: return bronze(BlockBronze.Type.CLAY);
            case RoomPlan.BRONZE: return bronze(BlockBronze.Type.PLAIN);
            case RoomPlan.GREEN: return bronze(BlockBronze.Type.GREEN);
            case RoomPlan.HOOP: return bronze(BlockBronze.Type.HOOP);
            case RoomPlan.LETTERS: return bronze(BlockBronze.Type.LETTERS);
            case RoomPlan.LIP: return bronze(BlockBronze.Type.LIP);
            case RoomPlan.SKIN: return bronze(BlockBronze.Type.SKIN);
            case RoomPlan.LIQUID: return (this == CASTING_FLOOR ? Riftfall.molten : Riftfall.deep).getDefaultState();
            case RoomPlan.FIRE: return Riftfall.molten.getDefaultState();
            case RoomPlan.SHALLOW: return Riftfall.shallow.getDefaultState();
            case RoomPlan.BARRIER: return Blocks.barrier.getDefaultState();
            case RoomPlan.SLAB: return trim(BlockTrim.Type.values()[ordinal()]);
            case RoomPlan.BARS:
            case RoomPlan.SLAB_TOP: return trim(BlockTrim.Type.values()[4 + ordinal()]);
            case RoomPlan.OAK_SLAB: return trim(BlockTrim.Type.SLAB_OAK);
            case RoomPlan.OAK_TOP: return trim(BlockTrim.Type.TOP_OAK);
            case RoomPlan.BEAM:
            case RoomPlan.BEAM_X: return trim(BlockTrim.Type.BEAM_X);
            case RoomPlan.BEAM_Z: return trim(BlockTrim.Type.BEAM_Z);
            case RoomPlan.POST: return trim(BlockTrim.Type.POST);
            case RoomPlan.GIRDER_X: return trim(BlockTrim.Type.GIRDER_X);
            case RoomPlan.GIRDER_Z: return trim(BlockTrim.Type.GIRDER_Z);
            case RoomPlan.STANCHION: return trim(BlockTrim.Type.STANCHION);
            case RoomPlan.POLE: return trim(BlockTrim.Type.POLE);
            case RoomPlan.PLANK:
            case RoomPlan.DECK: return trim(BlockTrim.Type.DECK);
            case RoomPlan.CANDLES: return prop(BlockProp.Type.CANDLES);
            case RoomPlan.ROPE: return prop(BlockProp.Type.ROPE);
            case RoomPlan.CRACK: return prop(BlockProp.Type.CRACK);
            case RoomPlan.SHARDS: return prop(BlockProp.Type.SHARDS);
            case RoomPlan.BELL: return prop(BlockProp.Type.BELL);
            case RoomPlan.GREAT_BELL: return prop(BlockProp.Type.GREAT_BELL);
            case RoomPlan.COFFIN: return prop(BlockProp.Type.COFFIN);
            case RoomPlan.MOULD: return prop(BlockProp.Type.MOULD);
            case RoomPlan.HANDBELLS: return prop(BlockProp.Type.HANDBELLS);
            default: throw new IllegalArgumentException("No block for material " + m);
        }
    }

    private static IBlockState steps(int material, int way, boolean over) {
        return Riftfall.steps[material].getDefaultState().withProperty(BlockStairs.FACING, WAYS[way])
                .withProperty(BlockSteps.HALF, over ? BlockStairs.EnumHalf.TOP : BlockStairs.EnumHalf.BOTTOM);
    }

    private IBlockState stone(Kind k) {
        return Riftfall.stone[ordinal()].of(k);
    }

    private static IBlockState trim(BlockTrim.Type t) {
        return Riftfall.trim.of(t);
    }

    private static IBlockState prop(BlockProp.Type t) {
        return Riftfall.prop.of(t);
    }

    private static IBlockState bronze(BlockBronze.Type t) {
        return Riftfall.bronze.of(t);
    }
}
