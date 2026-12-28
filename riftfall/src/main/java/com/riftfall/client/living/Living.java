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
        /** x, y, z and width of a soft glow round something lit. */
        final List<double[]> glows = new ArrayList<double[]>();
        /** Where day comes down through the roof: x, y of the floor, z, how wide, and how far off the top of it is. */
        final List<double[]> shafts = new ArrayList<double[]>();
        /** Or null. */
        final Water water;

        Body(RoomPlan plan, double x, double z) {
            this.plan = plan;
            this.x = x;
            this.z = z;
            water = Water.in(plan, x, z);
            for (Prop p : plan.props) {
                if (p.awake()) {
                    Actor n = Actor.of(p, x + p.x, 64 + p.y, z + p.z);
                    n.along = (float) (Math.min(10.5, Math.hypot(p.x, p.z)) + Math.max(0, p.y + n.chest()));
                    actors.add(n);
                }
                double a = Math.toRadians(p.yaw);
                if (p.sort == Prop.Sort.SCONCE && !p.dead) glows.add(new double[]{x + p.x - Math.sin(a) * .35, 64 + p.y, z + p.z + Math.cos(a) * .35, 1.2});
                else if (p.sort == Prop.Sort.LAMP && !p.dead) glows.add(new double[]{x + p.x, 64 + p.y + 3.2, z + p.z, 1.5});
                else if (p.sort == Prop.Sort.SKYLIGHT) shafts.add(new double[]{x + p.x, 64 + p.y, z + p.z, p.size, p.tx - p.x, p.ty > p.y ? p.ty - p.y : 24, p.tz - p.z});
            }
        }
    }

    private Program skin, flora;
    private boolean broken;
    private int sheet = -1;
    private final Map<Theme, Integer> skins = new HashMap<Theme, Integer>();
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

    /** A flytrap has seen somebody. The server says which one, and where it means to bite. */
    public void bite(NBTTagCompound t) {
        double x = t.getDouble("x"), z = t.getDouble("z");
        for (Body b : bodies.values())
            for (Actor a : b.actors)
                if (a instanceof Actor.Flytrap && Math.abs(a.x - x) < .3 && Math.abs(a.z - z) < .3) ((Actor.Flytrap) a).bite(t.getDouble("bx"), t.getDouble("bz"), t.getInteger("ticks"), t.getInteger("chew"));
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
        return Theme.values()[Math.max(0, Math.min(Theme.values().length - 1, ClientState.theme()))];
    }

    /** Whether the city is what the player is standing in. */
    public static boolean here() {
        Minecraft mc = Minecraft.getMinecraft();
        return BlockLiving.wrapped && !INSTANCE.broken && mc.theWorld != null && mc.thePlayer != null && mc.theWorld.provider.getDimensionId() == Riftfall.dimension && ClientState.theme() >= 0;
    }

    /** Whether everything round the player has its skin on, or there is none to put on. */
    public static boolean dressed() {
        if (!here()) return !BlockLiving.wrapped || INSTANCE.broken;
        int x = (int) Math.floor(Minecraft.getMinecraft().thePlayer.posX) >> 4, z = (int) Math.floor(Minecraft.getMinecraft().thePlayer.posZ) >> 4;
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            Patch p = INSTANCE.patches.get(key(x + a, z + b));
            if (p == null || !p.known) return false;
        }
        return true;
    }

    // ---- looking at the world

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload e) {
        if (e.world.isRemote && Minecraft.getMinecraft().isCallingFromMinecraftThread()) forget();
    }

    private void forget() {
        for (Patch p : patches.values()) p.free();
        patches.clear();
        for (Body b : bodies.values()) if (b.water != null) b.water.free();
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

        boolean fight = ClientState.state != null && ClientState.state.fight;
        lastAlarm = alarm;
        alarm += ((fight ? 1 : 0) - alarm) * .08f;
        lastHeart = heart;
        heart += fight ? .068f : .036f;
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - mc.thePlayer.posX) > 60 || Math.abs(b.z - mc.thePlayer.posZ) > 60) continue;
            for (int i = 0; i < b.actors.size(); i++) b.actors.get(i).tick(w);
            if (b.water != null) b.water.tick(w);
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
        for (Body b : bodies.values()) if (b.water != null && !now.containsValue(b)) b.water.free();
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
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - cx * 16 - 8) > 60 || Math.abs(b.z - cz * 16 - 8) > 60) continue;
            for (Prop q : b.plan.props) {
                double x = b.x + q.x - cx * 16, z = b.z + q.z - cz * 16;
                if (!q.awake() && x >= 0 && x < 16 && z >= 0 && z < 16) grow.add(new Object[]{q, x, 64 + q.y, z});
            }
        }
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
            if (v != glow) flora.set("uGlow", glow = v);
        }

        void draw(Buffer b, Place at) {
            flora.matrix("uPlace", at.m);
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
        java.nio.IntBuffer b = org.lwjgl.BufferUtils.createIntBuffer(w * h);
        b.put(i.getRGB(0, 0, w, h, null, 0, w)).flip();
        GlStateManager.bindTexture(id);
        // Every pixel is meant to be seen as one.
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mips ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
        if (mips) {
            // As far as one pixel to a block, and no further, or surfaces would run into each other.
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 4);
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
                sheet = load("flora", false);
            }
            if (!skins.containsKey(t)) skins.put(t, load(t.sheet, true));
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

    private static void bind(int texture) {
        GlStateManager.setActiveTexture(GL13_0);
        GlStateManager.bindTexture(texture);
    }

    private static final int GL13_0 = 33984;

    /** Two beats close together, then a rest. */
    private static float beat(float t) {
        t -= Math.floor(t);
        return (float) (Math.exp(-t * t * 160) + Math.exp(-(t - 1) * (t - 1) * 160) + .6 * Math.exp(-(t - .24) * (t - .24) * 160));
    }

    /** How far a beat gets in a second, and how far apart they are. */
    private static final float SPEED = 9.5f, APART = 46;
    private double hx, hz;
    private final Sight sight = new Sight();
    /** Triangles in the last frame, leaving out what moves about. */
    private int drew;

    private float pulse() {
        return now / 20 * SPEED % APART;
    }

    /** How lately the beat passed something this far along: 1 as it arrives, and fading. The shaders have the same sum. */
    float pulsed(float along) {
        float d = pulse() - along;
        return d < 0 ? 0 : (float) Math.exp(-d * .30f);
    }

    private void light(Program p, Theme t) {
        p.set("uHeart", hx - ex, 64 - ey, hz - ez);
        p.set("uPulse", pulse());
        p.set("uSheet", 0);
        p.set("uLight", 1);
        p.set("uFog", t.fog);
        p.set("uHaze", t.haze);
        p.set("uCalm", t.calm);
        if (lit == null) Water.dark(p);
        else lit.light(p, ex, ey, ez);
        p.set("uPoolTime", now / 20 % 10000);
    }

    /** All that can be seen of it, and the nearest that is big enough to light what is round it. */
    private final List<Water> wet = new ArrayList<Water>();
    private Water lit;

    private void waters(double ex, double ez) {
        wet.clear();
        lit = null;
        for (Body b : bodies.values()) {
            if (b.water == null || b.water.off(ex, ez) > 75) continue;
            if (sight.sees(b.x - 18, b.z - 18, b.x + 18, b.z + 18, 0)) wet.add(b.water);
            if (b.water.lights() && (lit == null || b.water.off(ex, ez) < lit.off(ex, ez))) lit = b.water;
        }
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
        double near = 1e9;
        for (Body b : bodies.values()) {
            double d = Math.max(Math.abs(b.x - ex), Math.abs(b.z - ez));
            if (d < near) {
                near = d;
                hx = b.x;
                hz = b.z;
            }
        }
        sight.look(ClientState.map, ex, ez);
        waters(ex, ez);
        drew = 0;
        mid = v instanceof EntityLivingBase ? v.height * .5 : 0;

        // Everything below sets its own light, so the game's must not be left half on.
        mc.entityRenderer.enableLightmap();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        Buffer.begin();
        bind(skins.get(th));
        skin.use();
        light(skin, th);
        skin.set("uAlarm", lastAlarm + (alarm - lastAlarm) * t);
        walls(view);

        flora.use();
        bind(sheet);
        GlStateManager.disableCull();
        light(flora, th);
        flora.set("uHurt", 0, 0, 0, 0);
        flora.set("uGlow", pen.glow = 1);
        plants(view);
        flora.set("uWall", 0, 0, 0);
        air(ex, ey, ez, now);
        try {
            Water.draw(wet, th, now / 20 % 10000, ex, ey, ez, mid);
        } catch (java.io.IOException x) {
            Riftfall.LOG.error("The water cannot be drawn on this machine", x);
            broken = true;
        }

        Buffer.end();
        GL20.glUseProgram(before);
        bind(0);
        GlStateManager.enableCull();
        GlStateManager.color(1, 1, 1, 1);
        if (ClientState.inHub()) for (Body b : bodies.values()) for (int i = 0; i < b.actors.size(); i++) {
            Actor a = b.actors.get(i);
            a.solid(a.x - ex, a.y - ey, a.z - ez, t, now);
        }
    }

    /** For the frame being drawn. */
    private float t, now, beat;
    private double ex, ey, ez, mid;

    private void walls(Frustum view) {
        skin.set("uTime", now / 20 % 100000);
        skin.set("uBeat", beat);
        skin.set("uYou", 0, mid, 0);
        for (int i = 0; i < hits.length; i++) skin.set("uHit[" + i + "]", hits[i][0] - ex, hits[i][1] - ey, hits[i][2] - ez, (now - hits[i][3]) / 20);
        for (Patch p : patches.values()) {
            if (p.skin == null || !sight.sees(p.x * 16, p.z * 16, p.x * 16 + 16, p.z * 16 + 16, 1) || !view.isBoxInFrustum(p.x * 16 - 1, Skin.LOW, p.z * 16 - 1, p.x * 16 + 17, Skin.LOW + Skin.HIGH, p.z * 16 + 17)) continue;
            skin.set("uOrigin", p.x * 16 - ex, -ey, p.z * 16 - ez);
            skin.set("uWorld", p.x * 16 & 255, 0, p.z * 16 & 255);
            p.skin.draw();
            drew += p.skin.count / 3;
        }
    }

    private void plants(Frustum view) {
        flora.set("uTime", now / 20 % 100000);
        flora.set("uYou", 0, mid, 0);
        flora.set("uMoves", 0f);
        flora.set("uWall", 0, 0, 0);
        for (Patch p : patches.values()) {
            if (p.flora == null || !sight.sees(p.x * 16, p.z * 16, p.x * 16 + 16, p.z * 16 + 16, 12) || !view.isBoxInFrustum(p.x * 16 - 12, Skin.LOW, p.z * 16 - 12, p.x * 16 + 28, Skin.LOW + Skin.HIGH, p.z * 16 + 28)) continue;
            root.clear().move(p.x * 16 - ex, -ey, p.z * 16 - ez);
            flora.set("uWorld", p.x * 16 & 255, 0, p.z * 16 & 255);
            pen.draw(p.flora, root);
            drew += p.flora.count / 3;
        }
        flora.set("uMoves", 1f);
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - ex) > 90 || Math.abs(b.z - ez) > 90) continue;
            for (int i = 0; i < b.actors.size(); i++) {
                Actor a = b.actors.get(i);
                double r = a.radius() * a.p.size;
                if (!sight.sees(a.x, a.z, a.x, a.z, r) || !view.isBoxInFrustum(a.x - r, a.y - r, a.z - r, a.x + r, a.y + r + 3, a.z + r)) continue;
                root.clear().y(-Math.toRadians(a.p.yaw));
                flora.set("uWall", root.nx(0, 0, 1), root.nz(0, 0, 1), a.p.sort.wall ? .9f : 0);
                flora.set("uWorld", a.x - Math.floor(a.x / 256) * 256, a.y, a.z - Math.floor(a.z / 256) * 256);
                flora.set("uLitAll", Math.min(1, a.block + a.p.sort.lure), Math.min(1, a.sky + .16f), 1, 0);
                a.draw(pen, root.clear().move(a.x - ex, a.y - ey, a.z - ez).y(-Math.toRadians(a.p.yaw)).scale(a.p.size), t, now);
            }
        }
    }

    /** Everything that glows and every shaft of daylight near a place, for {@link com.riftfall.client.Ambience} to draw. */
    public void shining(double x, double z, List<double[]> glows, List<double[]> shafts) {
        for (Body b : bodies.values()) {
            if (Math.abs(b.x - x) > 60 || Math.abs(b.z - z) > 60) continue;
            glows.addAll(b.glows);
            for (Actor a : b.actors) a.shine(glows);
            shafts.addAll(b.shafts);
        }
    }

    private static final int AIR = 14;
    private Buffer motes;

    /** Pollen, and seeds with somewhere to be. One small box of them over and over, drifting past. */
    private void air(double ex, double ey, double ez, float now) {
        if (motes == null) {
            Geo g = new Geo();
            java.util.Random q = new java.util.Random(5);
            g.bend(1, 1);
            for (int i = 0; i < 26; i++) {
                g.push();
                g.at().move(q.nextDouble() * AIR, q.nextDouble() * AIR, q.nextDouble() * AIR);
                double k = i % 5 == 0 ? .022 : .012;
                g.skin(Geo.SKIN, i % 5 == 0 ? 0xE8E4C8 : 0xA8B090).block(-k, -k, -k, k, k, k);
                g.pop();
            }
            motes = g.upload();
        }
        flora.set("uLitAll", 0, .55, 1, 0);
        double dx = now * .011, dy = Math.sin(now * .004) * 1.5 + now * .002, dz = now * .007;
        for (int i = 0; i < 8; i++) {
            double x = Math.floor((ex - dx) / AIR - .5 + (i & 1)) * AIR + dx, y = Math.floor((ey - dy) / AIR - .5 + (i >> 1 & 1)) * AIR + dy, z = Math.floor((ez - dz) / AIR - .5 + (i >> 2)) * AIR + dz;
            flora.set("uWorld", (i & 1) * 37, (i >> 1 & 1) * 11, (i >> 2) * 53);
            pen.draw(motes, root.clear().move(x - ex, y - ey, z - ez));
        }
    }
}
