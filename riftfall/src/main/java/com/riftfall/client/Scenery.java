package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockFurniture;
import com.riftfall.block.BlockProp;
import com.riftfall.block.TileCasting;
import com.riftfall.client.render.RenderCasting;
import com.riftfall.core.Furniture;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.TRSRTransformation;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import com.google.common.base.Function;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Knows what stands and hangs near the player, a chunk at a time, and swings whatever hangs. The blocks for those have empty
 * models, so that a rope is one list of vertices turning about its top and not a chunk to be built again sixty times a second.
 */
public final class Scenery {
    private static final int LOW = 3, HIGH = 5, RANGE = 3;
    /** Swinging blocks, and the models that are drawn in their place. */
    private static final String[] MODELS = {"swing_rope", "swing_bell", "furniture/swing_candle_hoop", "furniture/swing_chain", "furniture/swing_hook", "furniture/swing_sally"};
    private static final int ROPE = 0, BELL = 1, HOOP = 2, SALLY = 5;
    /** After the lists above, which it is made from. */
    static final Scenery INSTANCE = new Scenery();

    /** Everything of interest in one chunk. Coordinates are kept as block positions. */
    static final class Patch {
        final int x, z;
        int seen;
        List<Hanging> hanging = new ArrayList<Hanging>();
        /** By what they mean to {@link Ambience}. */
        final List<List<BlockPos>> marks = new ArrayList<List<BlockPos>>();

        Patch(int x, int z) {
            this.x = x;
            this.z = z;
            for (int i = 0; i < Mark.values().length; i++) marks.add(new ArrayList<BlockPos>());
        }

        List<BlockPos> of(Mark m) {
            return marks.get(m.ordinal());
        }
    }

    enum Mark {FLAME, WATER, MOLTEN, NEST, FURNACE, DAYLIGHT, KEEPER, TIMBER, FIXTURE}

    /** A run of hanging blocks, one above the next, turning about the top of the highest. */
    private static final class Hanging {
        BlockPos top;
        int[] what;
        int list = -1, light;
        double ax, az, vx, vz;
        boolean seen;
    }

    private final Map<Long, Patch> patches = new HashMap<Long, Patch>();
    private final IBakedModel[] models = new IBakedModel[MODELS.length];
    private final int[] kinds = new int[Furniture.values().length];
    private int cursor;

    private Scenery() {
        java.util.Arrays.fill(kinds, -1);
        kinds[Furniture.CANDLE_HOOP.ordinal()] = HOOP;
        kinds[Furniture.CHAIN.ordinal()] = 3;
        kinds[Furniture.HOOK.ordinal()] = 4;
        kinds[Furniture.SALLY.ordinal()] = SALLY;
    }

    static void preInit() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileCasting.class, new RenderCasting());
        // A pool is always full, whatever the game thinks its level is.
        StateMap still = new StateMap.Builder().ignore(BlockLiquid.LEVEL).build();
        ModelLoader.setCustomStateMapper(Riftfall.deep, still);
        ModelLoader.setCustomStateMapper(Riftfall.molten, still);
    }

    static Iterable<Patch> near() {
        return INSTANCE.patches.values();
    }

    // ---- models

    private static ResourceLocation model(String name) {
        return new ResourceLocation(Riftfall.ID, "block/" + name);
    }

    private static IBakedModel bake(String name, Function<ResourceLocation, TextureAtlasSprite> sprites) {
        try {
            return ModelLoaderRegistry.getModel(model(name)).bake(TRSRTransformation.identity(), DefaultVertexFormats.BLOCK, sprites);
        } catch (java.io.IOException x) {
            return null;
        }
    }

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre e) {
        for (String[] all : new String[][]{MODELS, Keeper.MODELS})
            for (String name : all)
                try {
                    for (ResourceLocation t : ModelLoaderRegistry.getModel(model(name)).getTextures()) e.map.registerSprite(t);
                } catch (java.io.IOException x) {
                    Riftfall.LOG.warn("No model for " + name);
                }
        for (String s : RenderCasting.SHEETS) e.map.registerSprite(new ResourceLocation(Riftfall.ID, "blocks/" + s));
    }

    @SubscribeEvent
    public void onBake(ModelBakeEvent e) {
        final TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        Function<ResourceLocation, TextureAtlasSprite> sprites = new Function<ResourceLocation, TextureAtlasSprite>() {
            @Override
            public TextureAtlasSprite apply(ResourceLocation l) {
                return map.getAtlasSprite(l.toString());
            }
        };
        for (int i = 0; i < MODELS.length; i++) models[i] = bake(MODELS[i], sprites);
        IBakedModel[] parts = new IBakedModel[Keeper.MODELS.length];
        for (int i = 0; i < parts.length; i++) parts[i] = bake(Keeper.MODELS[i], sprites);
        Keeper.bake(parts);
        forget();
        RenderCasting.stale++;
    }

    // ---- looking around

    private void forget() {
        for (Patch p : patches.values()) for (Hanging h : p.hanging) drop(h);
        patches.clear();
    }

    private static void drop(Hanging h) {
        if (h.list >= 0) GLAllocation.deleteDisplayLists(h.list);
        h.list = -1;
    }

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload e) {
        if (!e.world.isRemote) return;
        // Lists can only be freed by the thread that draws, which is the one this comes from on the client.
        if (Minecraft.getMinecraft().isCallingFromMinecraftThread()) forget();
        else patches.clear();
    }

    static boolean here(Minecraft mc) {
        return mc.theWorld != null && mc.thePlayer != null && mc.theWorld.provider.getDimensionId() == Riftfall.dimension;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused()) return;
        if (!here(mc)) {
            if (!patches.isEmpty()) forget();
            return;
        }
        int px = (int) Math.floor(mc.thePlayer.posX) >> 4, pz = (int) Math.floor(mc.thePlayer.posZ) >> 4, now = ClientState.tick;
        for (Iterator<Patch> i = patches.values().iterator(); i.hasNext(); ) {
            Patch p = i.next();
            if (Math.abs(p.x - px) <= RANGE + 1 && Math.abs(p.z - pz) <= RANGE + 1) continue;
            for (Hanging h : p.hanging) drop(h);
            i.remove();
        }
        int side = RANGE * 2 + 1, looked = 0;
        // New ground at once, nearest or not, and one old patch a tick in case something has changed there.
        for (int i = 0; i < side * side && looked < 3; i++) {
            int x = px - RANGE + i % side, z = pz - RANGE + i / side;
            if (patches.containsKey(key(x, z)) || !mc.theWorld.getChunkFromChunkCoords(x, z).isLoaded()) continue;
            look(mc.theWorld, x, z);
            looked++;
        }
        if (looked == 0) {
            cursor = (cursor + 1) % (side * side);
            look(mc.theWorld, px - RANGE + cursor % side, pz - RANGE + cursor / side);
        }
        sway(mc, now);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private int kind(IBlockState s) {
        Block b = s.getBlock();
        if (b instanceof BlockFurniture) {
            Furniture f = BlockFurniture.type(s);
            return f == null ? -1 : kinds[f.ordinal()];
        }
        if (b != Riftfall.prop) return -1;
        BlockProp.Type t = s.getValue(BlockProp.TYPE);
        return t == BlockProp.Type.ROPE ? ROPE : t == BlockProp.Type.BELL ? BELL : -1;
    }

    private void look(WorldClient w, int cx, int cz) {
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        if (!c.isLoaded()) return;
        Patch old = patches.get(key(cx, cz)), p = new Patch(cx, cz);
        Map<BlockPos, Hanging> before = new HashMap<BlockPos, Hanging>();
        if (old != null) for (Hanging h : old.hanging) before.put(h.top, h);
        ExtendedBlockStorage[] sections = c.getBlockStorageArray();
        int[] run = new int[(HIGH - LOW + 1) * 16];
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int n = 0, top = 0;
                for (int y = (HIGH + 1) * 16 - 1; y >= LOW * 16; y--) {
                    ExtendedBlockStorage s = sections[y >> 4];
                    int k = -1;
                    if (s != null && !s.isEmpty()) {
                        IBlockState state = s.get(x, y & 15, z);
                        Block b = state.getBlock();
                        if (b != net.minecraft.init.Blocks.air) {
                            k = kind(state);
                            mark(p, s, state, b, cx * 16 + x, y, cz * 16 + z, c.getHeightValue(x, z));
                        }
                    }
                    if (k >= 0) {
                        if (n == 0) top = y;
                        run[n++] = k;
                    }
                    if ((k < 0 || y == LOW * 16) && n > 0) {
                        BlockPos at = new BlockPos(cx * 16 + x, top, cz * 16 + z);
                        int[] what = java.util.Arrays.copyOf(run, n);
                        Hanging h = before.remove(at);
                        if (h == null || !java.util.Arrays.equals(h.what, what)) {
                            if (h != null) drop(h);
                            h = new Hanging();
                            h.top = at;
                            h.what = what;
                        }
                        int light = 0;
                        for (int i = 0; i < n; i += 2) light = light * 31 + w.getCombinedLight(at.down(i), 0);
                        if (light != h.light) drop(h);
                        h.light = light;
                        p.hanging.add(h);
                        n = 0;
                    }
                }
            }
        for (Hanging h : before.values()) drop(h);
        p.seen = ClientState.tick;
        patches.put(key(cx, cz), p);
    }

    private void mark(Patch p, ExtendedBlockStorage s, IBlockState state, Block b, int x, int y, int z, int height) {
        Mark m = null;
        if (b == Riftfall.prop) {
            if (state.getValue(BlockProp.TYPE) == BlockProp.Type.CANDLES) m = Mark.FLAME;
        } else if (b == Riftfall.deep || b == Riftfall.shallow) m = Mark.WATER;
        else if (b == Riftfall.molten) m = Mark.MOLTEN;
        else if (b instanceof BlockFurniture) {
            Furniture f = BlockFurniture.type(state);
            if (f == Furniture.NEST) m = Mark.NEST;
            else if (f == Furniture.FURNACE) m = Mark.FURNACE;
            else if (f == Furniture.TALLYMAN) m = Mark.KEEPER;
            else if (f != null && f.light > 12) m = Mark.FLAME;
        } else if (b == Riftfall.block) m = Mark.FIXTURE;
        else if (b == Riftfall.trim) {
            if (y > 66 && (x + z) % 5 == 0) m = Mark.TIMBER;
        }
        if (m != null) p.of(m).add(new BlockPos(x, y, z));
        // Floor that daylight falls straight onto.
        if (height == y + 1 && y < 76 && b.isOpaqueCube()) p.of(Mark.DAYLIGHT).add(new BlockPos(x, y + 1, z));
    }

    // ---- swinging

    /** Something was struck here, or with a force of 0, brushed against. */
    void swing(BlockPos p, int force) {
        Minecraft mc = Minecraft.getMinecraft();
        for (Patch c : patches.values()) for (Hanging h : c.hanging) {
            if (h.top.getX() != p.getX() || h.top.getZ() != p.getZ() || p.getY() > h.top.getY() || p.getY() <= h.top.getY() - h.what.length) continue;
            double push = force == 0 ? .012 : .05 * force;
            h.vx += (mc.theWorld.rand.nextDouble() - .5) * push;
            h.vz += (mc.theWorld.rand.nextDouble() - .5) * push;
        }
    }

    /** Anything loud enough moves the ropes. */
    @SubscribeEvent
    public void onSound(PlaySoundEvent e) {
        if (e.name == null || e.sound == null || !(e.name.contains("explode") || e.name.equals("toll") || e.name.equals("crack") || e.name.contains("thunder"))) return;
        if (!Minecraft.getMinecraft().isCallingFromMinecraftThread()) return;
        double x = e.sound.getXPosF(), z = e.sound.getZPosF();
        for (Patch c : patches.values()) for (Hanging h : c.hanging) push(h, x, z, 14, .09);
        RenderCasting.push(.02);
    }

    private static void push(Hanging h, double x, double z, double range, double force) {
        double dx = h.top.getX() + .5 - x, dz = h.top.getZ() + .5 - z, d = Math.sqrt(dx * dx + dz * dz) + .01;
        if (d > range) return;
        force *= (1 - d / range) / d;
        h.vx += dx * force;
        h.vz += dz * force;
    }

    private void sway(Minecraft mc, int now) {
        List<Entity> movers = new ArrayList<Entity>();
        for (Entity e : mc.theWorld.loadedEntityList) {
            double vx = e.posX - e.lastTickPosX, vz = e.posZ - e.lastTickPosZ;
            if (e instanceof EntityLivingBase && vx * vx + vz * vz > .002) movers.add(e);
        }
        for (Patch c : patches.values())
            for (Hanging h : c.hanging) {
                double x = h.top.getX() + .5, z = h.top.getZ() + .5, low = h.top.getY() - h.what.length;
                for (int i = 0; i < movers.size(); i++) {
                    Entity e = movers.get(i);
                    double dx = x - e.posX, dz = z - e.posZ;
                    if (dx * dx + dz * dz < .8 && e.posY + e.height > low && e.posY < h.top.getY()) {
                        h.vx += (e.posX - e.lastTickPosX) * .35;
                        h.vz += (e.posZ - e.lastTickPosZ) * .35;
                    }
                }
                // Longer ropes swing slower. A draught never quite lets them hang still.
                double k = .16 / (2 + h.what.length), wind = .0011 * Math.sin(now * .05 + x * .7 + z * .3);
                h.vx = (h.vx - h.ax * k + wind) * .97;
                h.vz = (h.vz - h.az * k + wind * .6) * .97;
                h.ax += h.vx;
                h.az += h.vz;
                double most = 1.4;
                if (Math.abs(h.ax) > most) h.ax = Math.signum(h.ax) * most;
                if (Math.abs(h.az) > most) h.az = Math.signum(h.az) * most;
            }
        RenderCasting.tick();
    }

    // ---- drawing

    @SubscribeEvent
    public void onDraw(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!here(mc) || patches.isEmpty()) return;
        Entity v = mc.getRenderViewEntity();
        if (v == null) return;
        float t = e.partialTicks;
        double cx = v.lastTickPosX + (v.posX - v.lastTickPosX) * t, cy = v.lastTickPosY + (v.posY - v.lastTickPosY) * t, cz = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * t;
        Frustum view = new Frustum();
        view.setPosition(cx, cy, cz);

        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        mc.entityRenderer.enableLightmap();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableFog();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, .1f);
        GlStateManager.disableCull();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        int built = 0;
        for (Patch p : patches.values())
            for (Hanging h : p.hanging) {
                int x = h.top.getX(), y = h.top.getY() + 1, z = h.top.getZ(), n = h.what.length;
                if (!view.isBoxInFrustum(x - 1, y - n - 1, z - 1, x + 2, y + 1, z + 2)) continue;
                if (h.list < 0) {
                    if (built++ > 24) continue;
                    build(mc, h);
                }
                GlStateManager.pushMatrix();
                GlStateManager.translate(x + .5 - cx, y - cy, z + .5 - cz);
                // What the bottom moves by, not the angle, is kept in ax and az.
                double turn = 57.3 / Math.max(1.5, n);
                GlStateManager.rotate((float) ((h.ax + h.vx * t) * turn), 0f, 0f, 1f);
                GlStateManager.rotate((float) (-(h.az + h.vz * t) * turn), 1f, 0f, 0f);
                GlStateManager.callList(h.list);
                GlStateManager.popMatrix();
            }
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
        Keeper.draw(mc, patches.values(), cx, cy, cz);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        Ambience.INSTANCE.draw(mc, cx, cy, cz, t);
        GlStateManager.disableFog();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private void build(Minecraft mc, Hanging h) {
        BlockRendererDispatcher d = mc.getBlockRendererDispatcher();
        h.list = GLAllocation.generateDisplayLists(1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        w.setTranslation(-h.top.getX() - .5, -h.top.getY() - 1, -h.top.getZ() - .5);
        for (int i = 0; i < h.what.length; i++) {
            if (models[h.what[i]] == null) continue;
            BlockPos p = h.top.down(i);
            IBlockState s = mc.theWorld.getBlockState(p);
            // The block may have gone since it was seen. The next look will find that out.
            if (s.getBlock() == net.minecraft.init.Blocks.air) continue;
            d.getBlockModelRenderer().renderModel(mc.theWorld, models[h.what[i]], s, p, w, false);
        }
        w.setTranslation(0, 0, 0);
        GL11.glNewList(h.list, GL11.GL_COMPILE);
        t.draw();
        GL11.glEndList();
    }
}
