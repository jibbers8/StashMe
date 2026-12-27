package com.riftfall.client.living;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockLiving;
import com.riftfall.client.ClientState;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Prop;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * The city, drawn. Blocks of {@link BlockLiving} are left out of the chunks and wrapped here instead, together with
 * everything the room plans say grows on them. Skins are made on other threads and only redone when their blocks change.
 */
public final class Living {
    public static final Living INSTANCE = new Living();
    private static final int RANGE = 5;
    private static final String[] SKINS = {"shell", "growth", "ground", "soft", "metal", "skin"};
    private static final String[] NAMES = {"uPlate", "uGrowth", "uGround", "uSoft", "uMetal", "uSkin"};
    private static final int[] UNITS = {0, 2, 3, 4, 5, 6};

    private static final class Patch {
        final int x, z;
        int seen, made;
        boolean known, working;
        Buffer skin, flora;

        Patch(int x, int z) {
            this.x = x;
            this.z = z;
        }

        void free() {
            if (skin != null) skin.free();
            if (flora != null) flora.free();
            skin = flora = null;
        }
    }

    /** What another thread has finished. */
    private static final class Done {
        Patch patch;
        Skin skin;
        Geo flora;
        java.nio.ByteBuffer floraData;
        int print;
    }

    /** One room as the client knows it. */
    private static final class Body {
        final RoomPlan plan;
        final double x, z;
        final List<Actor> actors = new ArrayList<Actor>();
        /** x, y, z, how far it reaches, red, green, blue. */
        final List<double[]> lights = new ArrayList<double[]>();

        Body(RoomPlan plan, double x, double z) {
            this.plan = plan;
            this.x = x;
            this.z = z;
            for (Prop p : plan.props) {
                if (p.awake()) actors.add(Actor.of(p, x + p.x, 64 + p.y, z + p.z));
                float[] l = p.sort.light;
                double a = Math.toRadians(p.yaw);
                if (l != null && !p.dead) lights.add(new double[]{x + p.x - Math.sin(a) * l[5], 64 + p.y + l[4] * p.size, z + p.z + Math.cos(a) * l[5], l[3], l[0], l[1], l[2]});
            }
        }
    }

    private Program skin, flora;
    private boolean broken;
    private int veins = -1, sheet = -1;
    private final Map<Theme, int[]> skins = new HashMap<Theme, int[]>();
    private final Map<Long, Patch> patches = new HashMap<Long, Patch>();
    private final Map<Long, Body> bodies = new HashMap<Long, Body>();
    private final ConcurrentLinkedQueue<Done> done = new ConcurrentLinkedQueue<Done>();
    private final byte[] kinds = new byte[65536];
    private final int[] order;
    private ExecutorService hands;
    private int cursor, working, bodyPrint;
    private float alarm, lastAlarm, heart, lastHeart;
    private final double[][] hits = new double[4][4];
    private int nextHit;
    private ClientState.MapView map;

    private Living() {
        java.util.Arrays.fill(kinds, (byte) -1);
        List<int[]> o = new ArrayList<int[]>();
        for (int x = -RANGE; x <= RANGE; x++) for (int z = -RANGE; z <= RANGE; z++) o.add(new int[]{x, z});
        java.util.Collections.sort(o, new java.util.Comparator<int[]>() {
            @Override
            public int compare(int[] a, int[] b) {
                return a[0] * a[0] + a[1] * a[1] - b[0] * b[0] - b[1] * b[1];
            }
        });
        order = new int[o.size() * 2];
        for (int i = 0; i < o.size(); i++) {
            order[i * 2] = o.get(i)[0];
            order[i * 2 + 1] = o.get(i)[1];
        }
        for (double[] h : hits) h[3] = -1000;
    }

    /** An entity only in name. The game draws it before all others, which is exactly when the walls are wanted. */
    public static final class Hook extends Entity {
        public Hook(World w) {
            super(w);
            ignoreFrustumCheck = true;
        }

        @Override
        protected void entityInit() {}

        @Override
        public void onUpdate() {}

        @Override
        public boolean isInRangeToRender3d(double x, double y, double z) {
            return true;
        }

        @Override
        public boolean shouldRenderInPass(int pass) {
            return pass == 0;
        }

        @Override
        protected void readEntityFromNBT(NBTTagCompound t) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound t) {}
    }

    public static void preInit() {
        BlockLiving.wrapped = GLContext.getCapabilities().OpenGL20;
        RenderingRegistry.registerEntityRenderingHandler(Hook.class, new IRenderFactory<Hook>() {
            @Override
            public Render<? super Hook> createRenderFor(RenderManager m) {
                return new Render<Hook>(m) {
                    @Override
                    public void doRender(Hook e, double x, double y, double z, float yaw, float t) {
                        INSTANCE.draw(t);
                    }

                    @Override
                    public void doRenderShadowAndFire(Entity e, double x, double y, double z, float yaw, float t) {}

                    @Override
                    protected ResourceLocation getEntityTexture(Hook e) {
                        return null;
                    }
                };
            }
        });
    }

    Theme theme() {
        return Theme.values()[ClientState.state == null ? 0 : Math.max(0, Math.min(Theme.values().length - 1, ClientState.state.theme))];
    }

    /** Whether the city is what the player is standing in. */
    public static boolean here() {
        Minecraft mc = Minecraft.getMinecraft();
        return BlockLiving.wrapped && !INSTANCE.broken && mc.theWorld != null && mc.thePlayer != null && mc.theWorld.provider.getDimensionId() == Riftfall.dimension && ClientState.state != null && ClientState.state.theme >= 0;
    }

    // ---- looking at the world

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload e) {
        if (e.world.isRemote && Minecraft.getMinecraft().isCallingFromMinecraftThread()) forget();
    }

    private void forget() {
        for (Patch p : patches.values()) p.free();
        patches.clear();
        bodies.clear();
        map = null;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private int kind(int id) {
        if (id == 0) return 0;
        int k = kinds[id];
        if (k >= 0) return k;
        IBlockState s = Block.BLOCK_STATE_IDS.getByValue(id);
        if (s == null) k = 0;
        else if (s.getBlock() instanceof BlockLiving) k = s.getValue(BlockLiving.KIND) + (((BlockLiving) s.getBlock()).half ? 17 : 1);
        else k = s.getBlock().isOpaqueCube() ? Skin.OTHER : 0;
        kinds[id] = (byte) k;
        return k;
    }

    /** Changes when the city's own blocks do, and not when a gate or a chest does. */
    private int print(WorldClient w, int cx, int cz) {
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        if (!c.isLoaded()) return 0;
        int h = 1;
        for (int s = Skin.LOW >> 4; s < Skin.LOW + Skin.HIGH >> 4; s++) {
            ExtendedBlockStorage e = c.getBlockStorageArray()[s];
            if (e == null || e.isEmpty()) {
                h = h * 31 + 7;
                continue;
            }
            char[] d = e.getData();
            for (int i = 0; i < 4096; i++) if (d[i] != 0) h = h * 31 + kind(d[i]) * 4099 + i;
            byte[] l = e.getBlocklightArray().getData();
            for (int i = 0; i < l.length; i += 5) h = h * 17 + l[i];
        }
        return h == 0 ? 1 : h;
    }

    private Skin.Look look(WorldClient w, int cx, int cz) {
        Skin.Look o = new Skin.Look();
        o.cx = cx;
        o.cz = cz;
        for (int a = 0; a < 3; a++)
            for (int b = 0; b < 3; b++) {
                Chunk c = w.getChunkFromChunkCoords(cx + a - 1, cz + b - 1);
                for (int s = 0; s < Skin.HIGH >> 4; s++) {
                    ExtendedBlockStorage e = c.isLoaded() ? c.getBlockStorageArray()[s + (Skin.LOW >> 4)] : null;
                    if (e == null) {
                        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) java.util.Arrays.fill(o.light, Skin.Look.at(a * 16, s * 16 + y, b * 16 + z), Skin.Look.at(a * 16, s * 16 + y, b * 16 + z) + 16, (byte) 0xF0);
                        continue;
                    }
                    char[] d = e.getData();
                    NibbleArray bl = e.getBlocklightArray(), sl = e.getSkylightArray();
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        int at = Skin.Look.at(a * 16 + x, s * 16 + y, b * 16 + z), id = d[y << 8 | z << 4 | x];
                        o.kind[at] = (byte) kind(id);
                        o.light[at] = (byte) ((sl == null ? 15 : sl.get(x, y, z)) << 4 | bl.get(x, y, z));
                    }
                }
            }
        o.sun = theme().sunWay;
        return o;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        final Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused()) return;
        if (!here()) {
            if (!patches.isEmpty()) forget();
            return;
        }
        WorldClient w = mc.theWorld;
        boolean hooked = false;
        for (Object o : w.weatherEffects) hooked |= o instanceof Hook;
        if (!hooked) w.weatherEffects.add(new Hook(w));

        if (ClientState.map != map) learn();
        int px = (int) Math.floor(mc.thePlayer.posX) >> 4, pz = (int) Math.floor(mc.thePlayer.posZ) >> 4;
        for (Iterator<Patch> i = patches.values().iterator(); i.hasNext(); ) {
            Patch p = i.next();
            if (Math.abs(p.x - px) <= RANGE + 1 && Math.abs(p.z - pz) <= RANGE + 1) continue;
            p.free();
            i.remove();
        }
        // The nearest new ground first, then a few old patches in turn in case they have changed.
        int started = 0, checked = 0, n = order.length / 2;
        for (int i = 0; i < n && started < 2 && working < 4; i++) {
            Patch p = patches.get(key(px + order[i * 2], pz + order[i * 2 + 1]));
            if (p != null && p.known || p != null && p.working) continue;
            if (check(w, px + order[i * 2], pz + order[i * 2 + 1])) started++;
            if (++checked > 12) break;
        }
        for (int i = 0; i < 6 && working < 4; i++) {
            cursor = (cursor + 1) % n;
            check(w, px + order[cursor * 2], pz + order[cursor * 2 + 1]);
        }

        boolean fight = ClientState.state.fight;
        lastAlarm = alarm;
        alarm += ((fight ? 1 : 0) - alarm) * .08f;
        lastHeart = heart;
        heart += fight ? .068f : .036f;
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - mc.thePlayer.posX) > 60 || Math.abs(b.z - mc.thePlayer.posZ) > 60) continue;
            for (int i = 0; i < b.actors.size(); i++) b.actors.get(i).tick(w);
        }
    }

    /** Rooms that have been built since the last time, whether or not anybody has been in them. */
    private void learn() {
        map = ClientState.map;
        Map<Long, Body> now = new HashMap<Long, Body>();
        if (map != null) for (ClientState.RoomView r : map.rooms) {
            if (r.body == null) continue;
            long k = r.body.decorSeed * 31 + r.x * 7 + r.z;
            Body b = bodies.get(k);
            if (b == null) b = new Body(new RoomPlan(r.body, 0), map.ox + r.x * FloorLayout.CELL + FloorLayout.CELL / 2 + .5, map.oz + r.z * FloorLayout.CELL + FloorLayout.CELL / 2 + .5);
            now.put(k, b);
        }
        if (now.keySet().equals(bodies.keySet())) return;
        bodies.clear();
        bodies.putAll(now);
        bodyPrint++;
    }

    /** Looks at one chunk and has its skin made if that is needed. */
    private boolean check(WorldClient w, final int cx, final int cz) {
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        if (!c.isLoaded()) return false;
        Patch p = patches.get(key(cx, cz));
        if (p == null) patches.put(key(cx, cz), p = new Patch(cx, cz));
        if (p.working) return false;
        int h = bodyPrint * 77;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) h = h * 131 + print(w, cx + a, cz + b);
        if (p.known && p.made == h) return false;
        final Done d = new Done();
        d.patch = p;
        d.print = h;
        final Skin.Look l = look(w, cx, cz);
        final List<Object[]> grow = new ArrayList<Object[]>();
        List<float[]> shade = new ArrayList<float[]>();
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - cx * 16 - 8) > 60 || Math.abs(b.z - cz * 16 - 8) > 60) continue;
            for (Prop q : b.plan.props) {
                double x = b.x + q.x - cx * 16, z = b.z + q.z - cz * 16;
                if (x > -20 && x < 36 && z > -20 && z < 36) {
                    double yaw = Math.toRadians(q.yaw);
                    if (q.sort == Prop.Sort.AWNING) shade.add(new float[]{(float) (x + 16 - Math.sin(yaw) * 2.2), (float) (q.y + 17), (float) (z + 16 + Math.cos(yaw) * 2.2), 2.1f * q.size, .62f});
                    else if (q.sort == Prop.Sort.SUN_TREE) shade.add(new float[]{(float) x + 16, (float) (q.y + 16 + 5.2 * q.size), (float) z + 16, 2.3f * q.size, .70f});
                    else if (q.sort == Prop.Sort.PLANTER) shade.add(new float[]{(float) x + 16, (float) q.y + 16.6f, (float) z + 16, .95f * q.size, .8f});
                    else if (q.sort == Prop.Sort.SHRUB) shade.add(new float[]{(float) x + 16, (float) q.y + 16.5f, (float) z + 16, .6f * q.size, .5f});
                }
                if (!q.awake() && x >= 0 && x < 16 && z >= 0 && z < 16) grow.add(new Object[]{q, x, 64 + q.y, z});
            }
        }
        l.shade = shade.toArray(new float[shade.size()][]);
        p.working = true;
        working++;
        if (hands == null) hands = Executors.newFixedThreadPool(Math.max(1, Math.min(3, Runtime.getRuntime().availableProcessors() - 1)), new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "Riftfall skins");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            }
        });
        hands.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    d.skin = new Skin(l);
                    if (!grow.isEmpty()) {
                        Geo g = new Geo();
                        for (Object[] o : grow) Flora.grow(g, (Prop) o[0], (Double) o[1], (Double) o[2], (Double) o[3]);
                        d.flora = g;
                        d.floraData = g.pack(new Geo.Light() {
                            @Override
                            public void at(float x, float y, float z, float nx, float ny, float nz, float[] out) {
                                l.lit(x + 16, y - Skin.LOW, z + 16, nx, ny, nz, out);
                            }
                        });
                    }
                } catch (RuntimeException x) {
                    Riftfall.LOG.error("Could not make the skin of chunk " + cx + ", " + cz, x);
                    d.skin = null;
                }
                done.add(d);
            }
        });
        return true;
    }

    // ---- being hit

    /** The wall flinches where it is struck. */
    public void hit(double x, double y, double z) {
        hits[nextHit] = new double[]{x, y, z, ClientState.now()};
        nextHit = (nextHit + 1) % hits.length;
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        MovingObjectPosition o = Minecraft.getMinecraft().objectMouseOver;
        if (e.button != 0 || !e.buttonstate || !here() || o == null || o.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (Minecraft.getMinecraft().theWorld.getBlockState(o.getBlockPos()).getBlock() instanceof BlockLiving) hit(o.hitVec.xCoord, o.hitVec.yCoord, o.hitVec.zCoord);
    }

    // ---- drawing

    /** What actors draw themselves with. */
    final class Pen {
        private final Place[] spare = new Place[12];
        private int next;
        private float glow = 1;

        Pen() {
            for (int i = 0; i < spare.length; i++) spare[i] = new Place();
        }

        /** Good until a dozen more have been asked for. */
        Place copy(Place o) {
            next = (next + 1) % spare.length;
            return spare[next].set(o);
        }

        void glow(float v) {
            if (v != glow) brush.set("uGlow", glow = v);
        }

        void draw(Buffer b, Place at) {
            brush.matrix("uPlace", at.m);
            b.draw();
        }
    }

    private final Pen pen = new Pen();
    private final Place root = new Place();

    private static int load(String name, boolean mips) throws java.io.IOException {
        InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(Riftfall.ID, "textures/living/" + name + ".png")).getInputStream();
        BufferedImage i;
        try {
            i = TextureUtil.readBufferedImage(in);
        } finally {
            in.close();
        }
        int id = GL11.glGenTextures(), w = i.getWidth(), h = i.getHeight();
        int[] rgb = i.getRGB(0, 0, w, h, null, 0, w);
        java.nio.IntBuffer b = org.lwjgl.BufferUtils.createIntBuffer(rgb.length);
        b.put(rgb).flip();
        GlStateManager.bindTexture(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mips ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        if (mips) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 5);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_GENERATE_MIPMAP, GL11.GL_TRUE);
        } else {
            // Swatches lie side by side, so only a few steps down before they would run into each other.
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 3);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_GENERATE_MIPMAP, GL11.GL_TRUE);
        }
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, b);
        return id;
    }

    private boolean ready(Theme t) {
        if (broken) return false;
        try {
            if (skin == null) {
                skin = new Program("living", "aPos", "aNorm", "aSkinA", "aSkinB", "aLit");
                flora = new Program("flora", "aPos", "aNorm", "aUv", "aTint", "aLit", "aWall");
                skinDepth = new Program("living", "living_depth", true, "aPos", "aNorm", "aSkinA", "aSkinB", "aLit");
                floraDepth = new Program("flora", "flora_depth", true, "aPos", "aNorm", "aUv", "aTint", "aLit", "aWall");
                brush = flora;
                veins = load("veins", true);
                sheet = load("flora", false);
            }
            if (!skins.containsKey(t)) {
                int[] id = new int[SKINS.length];
                for (int i = 0; i < id.length; i++) id[i] = load(t.skins + "_" + SKINS[i], true);
                skins.put(t, id);
            }
            return true;
        } catch (java.io.IOException x) {
            // Plain blocks are better than nothing at all.
            Riftfall.LOG.error("The city cannot be wrapped on this machine", x);
            broken = true;
            BlockLiving.wrapped = false;
            Minecraft.getMinecraft().renderGlobal.loadRenderers();
            return false;
        }
    }

    private static void bind(int unit, int texture) {
        if (unit > 7) {
            // The game only keeps track of eight, so this one is put back the way it was behind its back.
            int was = GL11.glGetInteger(org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE);
            org.lwjgl.opengl.GL13.glActiveTexture(GL13_0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            org.lwjgl.opengl.GL13.glActiveTexture(was);
            return;
        }
        GlStateManager.setActiveTexture(GL13_0 + unit);
        GlStateManager.bindTexture(texture);
    }

    private static final int GL13_0 = 33984;

    /** Two beats close together, then a rest. */
    private static float beat(float t) {
        t -= Math.floor(t);
        return (float) (Math.exp(-t * t * 160) + Math.exp(-(t - 1) * (t - 1) * 160) + .6 * Math.exp(-(t - .24) * (t - .24) * 160));
    }

    void light(Program p, Theme t, double eye, boolean cast) {
        p.set("uShadowMap", 8);
        p.set("uShadowOn", cast ? 1f : 0f);
        if (cast) p.matrix("uShadow", shadow.to);
        for (int i = 0; i < LAMPS; i++) {
            double[] l = eye == 0 ? null : lamps[i];
            if (l == null) p.set("uLampAt[" + i + "]", 0, -900, 0, 1);
            else {
                p.set("uLampAt[" + i + "]", l[0] - ex, l[1] - ey, l[2] - ez, l[3]);
                p.set("uLampHue[" + i + "]", l[4], l[5], l[6]);
            }
        }
        p.set("uLight", 1);
        p.set("uSun", t.sun);
        p.set("uSunDir", t.sunWay);
        p.set("uSky", t.sky);
        p.set("uFog", t.fog);
        p.set("uHaze", t.haze);
        p.set("uEyeY", (float) eye);
    }

    private void take() {
        for (Done d; (d = done.poll()) != null; ) {
            working--;
            Patch p = d.patch;
            p.working = false;
            p.known = true;
            p.made = d.print;
            if (patches.get(key(p.x, p.z)) != p) continue;
            p.free();
            if (d.skin != null && d.skin.indices > 0) p.skin = new Buffer(d.skin.data, d.skin.index, d.skin.indices, Buffer.SKIN);
            if (d.flora != null && d.flora.corners > 0) p.flora = new Buffer(d.floraData, d.flora.index(), d.flora.corners, Buffer.FLORA);
        }
    }

    private void draw(float t) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity v = mc.getRenderViewEntity();
        if (v == null || !here()) return;
        Theme th = theme();
        if (!ready(th)) return;
        take();
        double ex = v.lastTickPosX + (v.posX - v.lastTickPosX) * t, ey = v.lastTickPosY + (v.posY - v.lastTickPosY) * t, ez = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * t;
        Frustum view = new Frustum();
        view.setPosition(ex, ey, ez);
        int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        now = ClientState.now();
        beat = beat(lastHeart + (heart - lastHeart) * t);
        this.t = t;
        this.ex = ex;
        this.ey = ey;
        this.ez = ez;
        mid = v instanceof EntityLivingBase ? v.height * .5 : 0;

        // Everything below sets its own light, so the game's must not be left half on.
        mc.entityRenderer.enableLightmap();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        Buffer.begin();
        boolean cast = shadow.begin(th.sunWay, ex, ey, ez);
        if (cast) {
            GlStateManager.disableCull();
            skins(skinDepth, null);
            brush = floraDepth;
            brush.use();
            bind(0, sheet);
            plants(null);
            brush = flora;
            shadow.end();
        }

        GlStateManager.enableCull();
        int[] id = skins.get(th);
        for (int i = 0; i < id.length; i++) bind(UNITS[i], id[i]);
        bind(7, veins);
        bind(8, cast ? shadow.map() : 0);
        gather();
        skin.use();
        for (int i = 0; i < NAMES.length; i++) skin.set(NAMES[i], UNITS[i]);
        skin.set("uVein", 7);
        light(skin, th, ey, cast);
        skin.set("uVeinGlow", th.vein);
        skin.set("uTrace", th.trace);
        skin.set("uDeep", th.deep);
        skin.set("uAlarm", lastAlarm + (alarm - lastAlarm) * t);
        skins(skin, view);

        flora.use();
        bind(0, sheet);
        GlStateManager.disableCull();
        flora.set("uSheet", 0);
        light(flora, th, ey, cast);
        flora.set("uHurt", 0, 0, 0, 0);
        flora.set("uGlow", pen.glow = 1);
        plants(view);
        flora.set("uWall", 0, 0, 0);
        air(ex, ey, ez, now);

        Buffer.end();
        GL20.glUseProgram(before);
        for (int i = 8; i >= 2; i--) bind(i, 0);
        GlStateManager.setActiveTexture(GL13_0);
        GlStateManager.bindTexture(0);
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
    }

    private final Shadow shadow = new Shadow();
    private final Finish finish = new Finish();
    private Program skinDepth, floraDepth, brush;
    /** For the frame being drawn. */
    private float t, now, beat;
    private double ex, ey, ez, mid;

    /** @param view what can be seen, or null for everything near enough to throw a shadow */
    private boolean out(Frustum view, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (view != null) return !view.isBoxInFrustum(x0, y0, z0, x1, y1, z1);
        return x1 < ex - 44 || x0 > ex + 44 || z1 < ez - 44 || z0 > ez + 44;
    }

    private void skins(Program k, Frustum view) {
        k.use();
        k.set("uTime", now / 20 % 100000);
        k.set("uBeat", beat);
        k.set("uYou", 0, mid, 0);
        for (int i = 0; i < hits.length; i++) k.set("uHit[" + i + "]", hits[i][0] - ex, hits[i][1] - ey, hits[i][2] - ez, (now - hits[i][3]) / 20);
        for (Patch p : patches.values()) {
            if (p.skin == null || out(view, p.x * 16 - 1, Skin.LOW, p.z * 16 - 1, p.x * 16 + 17, Skin.LOW + Skin.HIGH, p.z * 16 + 17)) continue;
            k.set("uOrigin", p.x * 16 - ex, -ey, p.z * 16 - ez);
            k.set("uWorld", p.x * 16 & 255, 0, p.z * 16 & 255);
            p.skin.draw();
        }
    }

    private void plants(Frustum view) {
        brush.set("uTime", now / 20 % 100000);
        brush.set("uYou", 0, mid, 0);
        brush.set("uMoves", 0f);
        brush.set("uWall", 0, 0, 0);
        for (Patch p : patches.values()) {
            if (p.flora == null || out(view, p.x * 16 - 5, Skin.LOW, p.z * 16 - 5, p.x * 16 + 21, Skin.LOW + Skin.HIGH, p.z * 16 + 21)) continue;
            root.clear().move(p.x * 16 - ex, -ey, p.z * 16 - ez);
            brush.set("uWorld", p.x * 16 & 255, 0, p.z * 16 & 255);
            pen.draw(p.flora, root);
        }
        brush.set("uMoves", 1f);
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - ex) > 90 || Math.abs(b.z - ez) > 90) continue;
            for (int i = 0; i < b.actors.size(); i++) {
                Actor a = b.actors.get(i);
                double r = a.radius() * a.p.size;
                if (out(view, a.x - r, a.y - r, a.z - r, a.x + r, a.y + r + 3, a.z + r)) continue;
                root.clear().y(-Math.toRadians(a.p.yaw));
                brush.set("uWall", root.nx(0, 0, 1), root.nz(0, 0, 1), a.p.sort.wall ? .6f : 0);
                brush.set("uWorld", a.x - Math.floor(a.x / 256) * 256, a.y, a.z - Math.floor(a.z / 256) * 256);
                brush.set("uLitAll", a.block, a.sky, 1, a.sun);
                a.draw(pen, root.clear().move(a.x - ex, a.y - ey, a.z - ez).y(-Math.toRadians(a.p.yaw)).scale(a.p.size), t, now);
            }
        }
    }

    // ---- light that comes from things in the room

    private static final int LAMPS = 10;
    private final double[][] lamps = new double[LAMPS][];

    /** The lights that matter most from where the player is. */
    private void gather() {
        double[] worth = new double[LAMPS];
        java.util.Arrays.fill(worth, 1e9);
        java.util.Arrays.fill(lamps, null);
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - ex) > 60 || Math.abs(b.z - ez) > 60) continue;
            for (double[] l : b.lights) {
                double w = Math.sqrt((l[0] - ex) * (l[0] - ex) + (l[1] - ey) * (l[1] - ey) + (l[2] - ez) * (l[2] - ez)) - l[3] * 1.5;
                for (int i = 0; i < LAMPS; i++) if (w < worth[i]) {
                    for (int k = LAMPS - 1; k > i; k--) {
                        worth[k] = worth[k - 1];
                        lamps[k] = lamps[k - 1];
                    }
                    worth[i] = w;
                    lamps[i] = l;
                    break;
                }
            }
        }
    }

    /** Runs last of everything in the world, so that it has the whole picture. */
    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public void onPicture(net.minecraftforge.client.event.RenderWorldLastEvent e) {
        if (here() && skin != null) finish.draw(theme());
    }

    private static final int AIR = 14;
    private Buffer motes;

    /** Pollen, and seeds with somewhere to be. One small box of them over and over, drifting past. */
    private void air(double ex, double ey, double ez, float now) {
        if (motes == null) {
            Geo g = new Geo();
            java.util.Random q = new java.util.Random(5);
            g.bend(1, 1);
            for (int i = 0; i < 46; i++) {
                g.push();
                g.at().move(q.nextDouble() * AIR, q.nextDouble() * AIR, q.nextDouble() * AIR).y(q.nextDouble() * 6.3).x(q.nextDouble() * .8 - .4);
                if (i % 5 == 0) {
                    g.skin(Geo.STEM, 0xFFF8E0).tube(new double[][]{{0, 0, 0, .012}, {0, .16, 0, .006}}, 3);
                    for (int k = 0; k < 7; k++) {
                        g.push();
                        g.at().move(0, .16, 0).y(k * .898).x(-.7);
                        g.skin(Geo.PETAL, 0xFFFFFF).glow(.25).leaf(.13, .03, Geo.LANCE, 2, -.4, 0);
                        g.pop();
                    }
                } else {
                    double s = .012 + q.nextDouble() * .014;
                    g.skin(Geo.GLOW, 0xFFD890).glow(.7).box(s, s, s, 0);
                }
                g.pop();
            }
            motes = g.upload();
        }
        flora.set("uLitAll", 0, 1, 1, .8);
        double dx = now * .011, dy = Math.sin(now * .004) * 1.5 + now * .002, dz = now * .007;
        for (int i = 0; i < 8; i++) {
            double x = Math.floor((ex - dx) / AIR - .5 + (i & 1)) * AIR + dx, y = Math.floor((ey - dy) / AIR - .5 + (i >> 1 & 1)) * AIR + dy, z = Math.floor((ez - dz) / AIR - .5 + (i >> 2)) * AIR + dz;
            flora.set("uWorld", (i & 1) * 37, (i >> 1 & 1) * 11, (i >> 2) * 53);
            pen.draw(motes, root.clear().move(x - ex, y - ey, z - ez));
        }
    }

    /** For the sky, which is drawn with the same shader but long before the rest. */
    boolean sky(Theme t, Buffer b, float turn, double eye, float now, float[] haze) {
        if (!ready(t)) return false;
        int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        Buffer.begin();
        flora.use();
        flora.set("uWall", 0, 0, 0);
        bind(0, sheet);
        flora.set("uSheet", 0);
        light(flora, t, 0, false);
        flora.set("uHaze", haze);
        flora.set("uTime", now / 20);
        flora.set("uYou", 0, -900, 0);
        flora.set("uHurt", 0, 0, 0, 0);
        flora.set("uGlow", 1f);
        flora.set("uMoves", 1f);
        flora.set("uLitAll", 0, 1, 1, 1);
        flora.set("uWorld", 0, 0, 0);
        root.clear().move(0, -eye, 0).y(turn);
        flora.matrix("uPlace", root.m);
        b.draw();
        Buffer.end();
        GL20.glUseProgram(before);
        pen.glow = 1;
        return true;
    }
}
