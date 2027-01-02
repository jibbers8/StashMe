package com.hoard.engine.gl;

import com.hoard.engine.M4;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws a {@link Stage}. It leaves the framebuffer that was bound when it was called holding the finished picture, and touches nothing
 * of Minecraft's: whoever calls it saves and restores what the game had set.
 */
public final class Renderer {
    /** The programs for one of the two looks, for a card and settings like these. */
    private final class Look {
        final String key;
        final Shader land, cut, landFade, cutFade, body, bits, water, sky, cloud, vesper, lantern, end;
        /** Only for the rich one. */
        final Shader landShade, cutShade, bodyShade, landMirror, cutMirror, bodyMirror, waterMirror, mist, blur, veil, glow, soft;
        private final List<Shader> made = new ArrayList<Shader>();

        Look(boolean rich, boolean shadow, boolean samples) {
            key = rich + " " + shadow + " " + samples;
            String d = rich ? "RICH" + (shadow ? " SHADOW" : "") : "", c = d + (samples ? " SAMPLES" : "");
            land = make("land", d, Mesher.ATTRIBUTES);
            cut = make("land", c + " CUT", Mesher.ATTRIBUTES);
            landFade = make("land", d + " FADE", Mesher.ATTRIBUTES);
            cutFade = make("land", c + " CUT FADE", Mesher.ATTRIBUTES);
            water = make("water", d, Waters.ATTRIBUTES);
            sky = make("sky", d);
            cloud = make("cloud", d, Clouds.ATTRIBUTES);
            vesper = make("vesper", d, Vesper.ATTRIBUTES);
            lantern = make("lantern", d, Lanterns.ATTRIBUTES);
            body = make("body", d, Bodies.ATTRIBUTES);
            bits = make("bits", d, Effects.ATTRIBUTES);
            end = make("end", d);
            landShade = shadow ? make("land", "DEPTH", Mesher.ATTRIBUTES) : null;
            cutShade = shadow ? make("land", "DEPTH CUT", Mesher.ATTRIBUTES) : null;
            bodyShade = shadow ? make("body", "DEPTH", Bodies.ATTRIBUTES) : null;
            landMirror = rich ? make("land", "RICH MIRROR", Mesher.ATTRIBUTES) : null;
            cutMirror = rich ? make("land", "RICH MIRROR CUT", Mesher.ATTRIBUTES) : null;
            bodyMirror = rich ? make("body", "RICH MIRROR", Bodies.ATTRIBUTES) : null;
            waterMirror = rich ? make("water", "RICH MIRROR", Waters.ATTRIBUTES) : null;
            mist = rich ? make("mist", d) : null;
            blur = rich ? make("blur", d) : null;
            veil = rich ? make("veil", d) : null;
            glow = rich ? make("glow", d) : null;
            soft = rich ? make("soft", d) : null;
        }

        private Shader make(String name, String defines, String... attributes) {
            try {
                Shader s = new Shader(name, defines, attributes);
                made.add(s);
                return s;
            } catch (IllegalStateException e) {
                close();
                throw e;
            }
        }

        void close() {
            for (Shader s : made) s.close();
            made.clear();
        }
    }

    private final LandFile land;
    private final Tiles tiles = new Tiles();
    public final Ground ground;
    public final Bodies bodies = new Bodies();
    private final Waters waters;
    private final Shine shine;
    private final Air air = new Air();
    private final Planes seen = new Planes();
    private float lastTime = Float.NaN;
    private final Effects effects;
    private Look rich, classic;
    private boolean canRich = Target.canFloat();
    private final float[] projection = new float[16], view = new float[16], back = new float[16], both = new float[16];
    private final float[] lit = new float[5];
    private final FloatBuffer lampAt = BufferUtils.createFloatBuffer(32), lampColour = BufferUtils.createFloatBuffer(24);
    private int lamps;
    /** Where the picture is made before it goes to the screen, and what that was made for. */
    private Picture picture;
    private String pictureKey;
    /** So many pixels were too many for the card: from there on it goes without whatever can be spared, and if that is not enough at half the size. */
    private int tooMany = Integer.MAX_VALUE;
    private boolean halved;
    private Shadows shadows;
    private int shadowLevel;
    /** Smooth is what the shaders do for the edges of leaves when there are samples. */
    private boolean canShadow = true, canSmooth = true;
    /** How many pictures running it has been the one look and the other: what only the other needs goes after a while, but not while the two are shown side by side. */
    private int plainFor, richFor;
    private final Lowlands lowlands;
    private final Clouds clouds = new Clouds();
    private final Vesper vesper = new Vesper();
    private final Lanterns lanterns;
    /** The height of the water that is mirrored, and how much of the mirror is there: it fades while it changes from one to another. */
    private float mirrored, mirrorThere;
    private final FloatBuffer rings = BufferUtils.createFloatBuffer(48);
    private int copied, copiedWidth, copiedHeight;
    /** What the plain look is drawn into when even that has to be spared most of its pixels, or what its samples are put together in, or null. */
    private Target little;
    /** Where the plain look has its samples, or null. */
    private Target edges;
    /** So many pixels were too many for that. */
    private int roughFrom = Integer.MAX_VALUE;

    public Renderer(LandFile land) {
        this.land = land;
        ground = new Ground(land, tiles);
        waters = new Waters(land.surface);
        lowlands = new Lowlands(land.surface);
        lanterns = new Lanterns(land.surface);
        shine = new Shine(land);
        effects = new Effects(land, shine);
        // Whoever sends us his log tells us with this on what it did not work.
        System.out.println("[hoard] " + GL11.glGetString(GL11.GL_VENDOR) + ", " + GL11.glGetString(GL11.GL_RENDERER) + ", " + GL11.glGetString(GL11.GL_VERSION) + "; " + GL11.glGetInteger(org.lwjgl.opengl.EXTTextureArray.GL_MAX_ARRAY_TEXTURE_LAYERS_EXT) + " layers, "
                + GL11.glGetInteger(org.lwjgl.opengl.GL20.GL_MAX_VERTEX_UNIFORM_COMPONENTS) + " numbers, " + Target.mostSamples() + " samples, frames " + Target.way() + ", level " + usual());
    }

    public void close() {
        ground.close();
        waters.close();
        tiles.close();
        bodies.close();
        effects.close();
        if (rich != null) rich.close();
        if (classic != null) classic.close();
        if (picture != null) picture.close();
        if (shadows != null) shadows.close();
        lowlands.close();
        clouds.close();
        vesper.close();
        lanterns.close();
        if (little != null) little.close();
        if (edges != null) edges.close();
        if (copied != 0) GL11.glDeleteTextures(copied);
        for (int q : new int[]{wet, query}) if (q != 0) GL15.glDeleteQueries(q);
    }

    /** Which of the three levels of {@link Quality} suits this machine. */
    public static int usual() {
        if (usual < 0) usual = Quality.usual();
        return usual;
    }

    private static int usual = -1;

    /** How far up it is worth trying at all: plain Intel may yet do the middle one, and nothing that has no card can. */
    public static int most() {
        return usual() > 0 ? 2 : String.valueOf(GL11.glGetString(GL11.GL_RENDERER)).toLowerCase(java.util.Locale.ROOT).contains("intel") ? 1 : 0;
    }

    /** After a jump, whether everything within 160 blocks is there and as fine as it will be. It only comes nearer to that while pictures are drawn. */
    public boolean built() {
        return ground.built();
    }

    /** For counting: how much land has been built since the start, and how much work it was. */
    String landWork() {
        return ground.pieces + " pieces of land in " + ground.work.get() / 1000 + " ms of work";
    }

    /** Hands over whatever has been made since the last frame, and says whether that was all that can be seen from here. For pictures and films. */
    public boolean ready(Stage s) {
        ground.follow(s.x, s.z, s.quality.far, s.quality.detail, 0, Integer.MAX_VALUE);
        return ground.settled();
    }

    /** Everything on its way in or out is there or gone, shadows too. For pictures that are not part of a film. */
    void settle() {
        // Nor does it wait to be told that there is water about.
        soaked = true;
        dry = asked = false;
        mirrorThere = mirrored = 0;
        ground.settle();
        if (shadows != null) shadows.again();
    }

    /** For the viewer: while this is set each part of the picture is counted by itself. Null in the game. */
    StringBuilder cost;
    private int query, costDraws, costQuads;
    private String costOf;

    /** What was drawn until now goes down to the last part named, and what follows to this one. */
    private void part(String name) {
        if (cost == null) return;
        int d = ground.draws + waters.draws + clouds.draws, q = ground.quads + waters.quads + clouds.quads;
        if (costOf != null) {
            GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
            int n = GL15.glGetQueryObjecti(query, GL15.GL_QUERY_RESULT);
            cost.append(String.format("  %-8s %4d draws %5dk triangles %5.2f times each pixel%n", costOf, d - costDraws, (q - costQuads) * 2 / 1000, n / (float) (picture == null ? 1280 * 720 : picture.width * picture.height)));
        }
        costOf = name;
        costDraws = d;
        costQuads = q;
        if (name == null) return;
        if (query == 0) query = GL15.glGenQueries();
        GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, query);
    }

    /** What the last picture took. */
    public String count() {
        return ground.draws + waters.draws + clouds.draws + " draws, " + (ground.quads + waters.quads + clouds.quads) * 2 / 1000 + "k triangles";
    }

    /** What is worth lighting with, when there are more than we can afford: the bright, the near, the far-reaching. */
    private void lamps(Stage s) {
        int n = s.lamps.size();
        float[] worth = new float[n];
        lampAt.clear();
        lampColour.clear();
        lamps = Math.min(8, n);
        for (int i = 0; i < n; i++) {
            Stage.Lamp l = s.lamps.get(i);
            double d = Math.sqrt((l.x - s.x) * (l.x - s.x) + (l.y - s.y) * (l.y - s.y) + (l.z - s.z) * (l.z - s.z));
            worth[i] = (float) ((l.red + l.green + l.blue + .01) * l.reach / (4 + Math.max(0, d - l.reach)));
        }
        // The last one taken is dark by the time the best one left out is worth as much, so that they change places unseen.
        float[] order = worth.clone();
        java.util.Arrays.sort(order);
        float last = n > 8 ? Math.min(1, (order[n - 8] - order[n - 9]) / Math.max(1e-6f, .25f * order[n - 8])) : 1;
        for (int k = 0; k < lamps; k++) {
            int best = 0;
            for (int i = 1; i < n; i++) if (worth[i] > worth[best]) best = i;
            worth[best] = -1;
            float in = k == 7 ? last : 1;
            Stage.Lamp l = s.lamps.get(best);
            lampAt.put((float) (l.x - s.x)).put((float) (l.y - s.y)).put((float) (l.z - s.z)).put(Math.max(.1f, l.reach));
            // A fire as red as it is painted would turn grey stone pink: what it gives is nearer to yellow. Red and blue magic stays as it is.
            boolean fire = l.red > l.green && l.green > .25f * l.red;
            lampColour.put(in * l.red * (fire ? .85f : 1)).put(in * (fire ? Math.max(l.green, l.red * .68f) : l.green)).put(in * (fire ? Math.max(Math.min(l.blue, l.red * .45f), l.red * .36f) : l.blue));
        }
        lampAt.position(32).flip();
        lampColour.position(24).flip();
    }

    /** How much of the light of whatever burns or flashes gets to where we are. */
    private static float lampsHere(Stage s) {
        float sum = 0;
        for (Stage.Lamp l : s.lamps) {
            double d = Math.sqrt((l.x - s.x) * (l.x - s.x) + (l.y - s.y) * (l.y - s.y) + (l.z - s.z) * (l.z - s.z));
            float near = (float) Math.max(0, 1 - d / Math.max(.1f, l.reach));
            sum += near * near * (l.red + l.green + l.blue) / 3;
        }
        return sum;
    }

    private Fires fires;

    /** Where the hearths and chimneys are. Without this none of them burns. */
    public Renderer burn(Places places) {
        fires = new Fires(land, places);
        forge = places.one("lair kiln");
        return this;
    }

    private Places.Place forge;
    private float beams;
    private final java.nio.FloatBuffer beam = org.lwjgl.BufferUtils.createFloatBuffer(12), beamWay = org.lwjgl.BufferUtils.createFloatBuffer(12), beamLight = org.lwjgl.BufferUtils.createFloatBuffer(9);

    /** The hall the giants left is dark, but it has a hole in its roof for the smoke and flues that lie along the evening, and what comes in there shows how big it is. */
    private void hall(Stage s) {
        beams = 0;
        if (forge == null) return;
        double e = s.x - forge.x, n = s.z - forge.z;
        // It comes up as one climbs in from the lower hall in the south.
        if (Math.abs(e) > 34 || n < -30 || n > 31 || s.y < forge.y - 6 || s.y > forge.y + 34) return;
        beams = (float) Math.min(1, (31 - n) / 7);
        beam.clear();
        beamWay.clear();
        beamLight.clear();
        put(s, 0, 0, 3, 7.4f, 0, 1, 0, .8f, .034f, .05f, .078f);
        // Two of the four flues. The mouth of each is 32 blocks west of the middle and 11 up; the light meets the floor where the sun's height says.
        float[] sun = com.hoard.engine.land.Light.EVENING;
        for (int i = 0; i < 2; i++) {
            float k = 11 / sun[1];
            put(s, -32 - sun[0] * k, 0, (i == 0 ? -4 : 8) - sun[2] * k, 3.6f, sun[0], sun[1], sun[2], .55f, .07f, .048f, .034f);
        }
        beam.flip();
        beamWay.flip();
        beamLight.flip();
        // What is thrown back from the snow under the hole: just enough to find the walls by.
        s.lamps.add(new Stage.Lamp(forge.x, forge.y + 13, forge.z + 3, .52f * beams, .7f * beams, 1.05f * beams, 50));
    }

    private void put(Stage s, double east, double up, double south, float wide, float x, float y, float z, float much, float r, float g, float b) {
        beam.put((float) (forge.x + east - s.x)).put((float) (forge.y + up - s.y)).put((float) (forge.z + south - s.z)).put(wide);
        beamWay.put(x).put(y).put(z).put(much * beams);
        beamLight.put(r).put(g).put(b);
    }

    /** See {@link Stage.Mood}. */
    private void mood(Shader s, Stage t) {
        Stage.Mood m = t.mood;
        s.set("uShaftWay", way[0], way[1], way[2], m.shaft).set("uBankHigh", m.mistHigh, 6 * m.mist / Math.max(1, m.mistWide)).set("uPassing", (float) (m.shadowX - t.x), (float) (m.shadowZ - t.z), m.shadowWide, m.shadow).set("uGustMuch", m.gust)
                .set("uWindow", (float) (panes[0] - t.x), (float) (panes[1] - t.y), (float) (panes[2] - t.z), panes[3] > 0 ? m.window : 0).set("uAirTime", t.time % 6283).set("uOutside", air.outside);
        s.set("uBeams", beams);
        if (beams > 0) s.vectors("uBeam", beam).vectors("uBeamWay", beamWay).threes("uBeamLight", beamLight);
        if (m.window > 0) s.set("uPanes", (float) panes[3], (float) panes[4], (float) panes[5], (float) panes[6]);
        if (m.shaft > 0) s.set("uShaft", (float) (m.shaftX - t.x), (float) (m.shaftY - t.y), (float) (m.shaftZ - t.z), m.shaftWide).set("uShaftLight", shaftLight);
        if (m.mist > 0) s.set("uBank", (float) (m.mistX - t.x), (float) (m.mistY - t.y), (float) (m.mistZ - t.z), m.mistWide).set("uPale", pale);
        if (m.gust > 0) s.set("uGust", (float) (m.gustX - t.x), (float) (m.gustZ - t.z), m.gustEast, m.gustSouth);
    }

    /** The lit window: its middle, half its size (0 if there is no glass there), the tile of lit glass and the way out into the open. */
    private final double[] panes = new double[9];
    private double paneX, paneY = -1, paneZ;

    /** All the glass that belongs to the pane somebody named, or to the nearest one within two blocks. */
    private void window(Stage.Mood m) {
        if (m.windowX == paneX && m.windowY == paneY && m.windowZ == paneZ) return;
        paneX = m.windowX;
        paneY = m.windowY;
        paneZ = m.windowZ;
        java.util.Arrays.fill(panes, 0);
        panes[0] = paneX;
        panes[1] = paneY;
        panes[2] = paneZ;
        int x = (int) Math.floor(paneX), y = (int) Math.floor(paneY), z = (int) Math.floor(paneZ), near = 99, bx = 0, by = 0, bz = 0;
        for (int i = -2; i < 3; i++) for (int j = -2; j < 3; j++) for (int k = -2; k < 3; k++) {
            int d = i * i + j * j + k * k;
            if (d < near && glass(x + i, y + j, z + k)) {
                near = d;
                bx = x + i;
                by = y + j;
                bz = z + k;
            }
        }
        if (near == 99) return;
        // Along the wall it is in, and up.
        boolean east = glass(bx + 1, by, bz) || glass(bx - 1, by, bz) || !glass(bx, by, bz + 1) && !glass(bx, by, bz - 1) && open(bx, by, bz - 1) + open(bx, by, bz + 1) > open(bx - 1, by, bz) + open(bx + 1, by, bz);
        int u = east ? 1 : 0, w = 1 - u, a0 = 0, a1 = 0, y0 = by, y1 = by;
        while (a1 < 3 && glass(bx + u * (a1 + 1), by, bz + w * (a1 + 1))) a1++;
        while (a0 > -3 && glass(bx + u * (a0 - 1), by, bz + w * (a0 - 1))) a0--;
        while (y1 < by + 4 && glass(bx, y1 + 1, bz)) y1++;
        while (y0 > by - 4 && glass(bx, y0 - 1, bz)) y0--;
        panes[0] = bx + .5 + u * (a0 + a1) / 2.0;
        panes[1] = (y0 + y1 + 1) / 2.0;
        panes[2] = bz + .5 + w * (a0 + a1) / 2.0;
        panes[3] = .5 + u * (a1 - a0) / 2.0;
        panes[4] = (y1 - y0 + 1) / 2.0;
        panes[5] = .5 + w * (a1 - a0) / 2.0;
        panes[6] = tiles.layer(Vox.PANE_LIT.ordinal(), 2, false, bx, by, bz) & 4095;
        // The side with more sky over it is outside.
        int out = 0;
        for (int side = -1; side < 2; side += 2) {
            int free = 0;
            for (int d = 1; d < 6 && open(bx + w * side * d, by, bz + u * side * d) > 0; d++) {
                int up = by;
                while (up < by + 24 && open(bx + w * side * d, up, bz + u * side * d) > 0) up++;
                free += up - by;
            }
            out += side * free;
        }
        panes[7] = w * Math.signum(out) * 1.2;
        panes[8] = u * Math.signum(out) * 1.2;
    }

    private boolean glass(int x, int y, int z) {
        if (y < 0 || y > 255) return false;
        Vox v = Vox.of(land.cell(x, y, z));
        return v == Vox.PANE_DARK || v == Vox.PANE_LIT;
    }

    private int open(int x, int y, int z) {
        return y >= 0 && y < 256 && Vox.of(land.cell(x, y, z)) == Vox.AIR ? 1 : 0;
    }

    private final float[] way = new float[3], shaftLight = new float[3], pale = new float[3];

    /** How much it is night in the water, how long we have stood still, and where. */
    private float other, stood;
    private double stoodX, stoodZ;

    /** Whoever stands quite still at the Mirrormere for a while and looks down into it sees the night that has not come. A step, and it is gone. */
    private void other(Stage s, float dt) {
        boolean stays = Math.abs(s.x - stoodX) + Math.abs(s.z - stoodZ) < .5;
        stood = stays ? stood + dt : 0;
        if (!stays) {
            stoodX = s.x;
            stoodZ = s.z;
        }
        double down = Math.toRadians(s.pitch), l = down > .06 ? Math.min(40, (s.y - 76) / Math.tan(down)) : 0, a = Math.toRadians(s.yaw);
        int x = (int) Math.floor(s.x - Math.sin(a) * l), z = (int) Math.floor(s.z + Math.cos(a) * l);
        boolean mere = l > 0 && x > 340 && x < 570 && z > 390 && z < 660 && s.y > 76 && s.y < 84 && Math.abs(land.surface.water(x, z) - 76) < 3;
        float want = stood > 9 && mere && s.night == 0 && s.dawn == 0 ? 1 : 0;
        other += (want - other) * (1 - (float) Math.exp(-dt * (want > other ? .3f : 1.8f)));
        if (want == 0 && other < .004f) other = 0;
        if (s.mood.night > 0) other = Math.max(other, Math.min(1, s.mood.night));
    }

    /** The falling star of {@link Stage.Mood#star}. It is drawn 300 blocks off, so the hills of the horizon hide it. */
    private static void star(Stage s) {
        double x = s.mood.starX - s.x, z = s.mood.starZ - s.z, l = Math.max(1, Math.hypot(x, z));
        x /= l;
        z /= l;
        for (int i = 0; i < 44; i++) {
            float t = s.mood.star - i * .0085f;
            if (t < 0) break;
            double to = (1 - t) * 150, up = 40 + (1 - t) * 130;
            float k = (1 - i / 44f) * Math.min(1, Math.min(t * 8, (1 - s.mood.star) * 6));
            s.motes.add(new Stage.Mote("glow", s.x + x * 300 - z * to, s.y + up, s.z + z * 300 + x * to, i == 0 ? 10 : 4.5f * k + .7f, 0, 1, .95f, .85f, i == 0 ? k : k * k * .6f, 2.2f));
        }
    }

    /** The sun stands low, but light that comes down through a gap in the clouds comes down. */
    private void shaft() {
        float flat = (float) Math.max(.001, Math.sqrt(air.sun[0] * air.sun[0] + air.sun[2] * air.sun[2]));
        way[0] = air.sun[0] / flat * .72f;
        way[1] = .694f;
        way[2] = air.sun[2] / flat * .72f;
        for (int c = 0; c < 3; c++) {
            shaftLight[c] = air.sunColour[c];
            pale[c] = fine ? air.skyColour[c] * .75f + air.sunColour[c] * .05f : air.skyColour[c] * .8f + air.sunColour[c] * .25f;
        }
    }

    /** Two squares on whole eighths of a block, smaller and fainter the higher it is. */
    private void foot(Stage s, Stage.Actor a) {
        double dx = a.x - s.x, dz = a.z - s.z;
        if (a.gone > .5f || dx * dx + dz * dz > 48 * 48) return;
        float wide = Math.min(6, bodies.wide(a.pose) * a.scale);
        if (wide < .3f) return;
        int x = (int) Math.floor(a.x), z = (int) Math.floor(a.z), y = (int) Math.floor(a.y + .2), down = 0;
        for (; down < 24 && y - down > 0; down++) {
            Vox v = Vox.of(land.cell(x, y - down, z));
            if (v.look == Vox.Look.WATER) return;
            if (v.solid) break;
        }
        if (down == 24 || y - down <= 0) return;
        float k = 1 - down / 24f;
        double px = Math.round(a.x * 8) / 8., pz = Math.round(a.z * 8) / 8.;
        for (int i = 0; i < 2; i++)
            s.marks.add(new Stage.Mark("dot", px, y - down + 1, pz, Math.max(.25f, Math.round(wide * (i == 0 ? 1 : .65f) * (.5f + .5f * k) * 8) / 8f), 0, 0, 0, .02f, .24f * k, 0));
    }

    private Shader light(Shader s, Stage t) {
        mood(s.use(), t);
        air.give(s.use(), t.y - Land.SEA, far).set("uTime", t.time).set("uLamps", (float) lamps).vectors("uLampAt", lampAt).threes("uLampColour", lampColour);
        return shadows == null ? s : shadows.give(s, t.x, t.y, t.z);
    }

    private Shader land(Shader s, Stage t, float[] see) {
        return light(s, t).set("uThin", thin(t), thin(t) * .6f).matrix("uSee", see).sampler("uTiles", 0).set("uSpring", (float) (t.springX - t.x), (float) (t.springZ - t.z), t.springFar).set("uTurned", t.spring).set("uFires", t.fires).set("uHush", t.hush).set("uEmbers", tiles.layer(Vox.EMBERS.ordinal(), 2, false, 0, 0, 0) & 4095).sampler("uCountry", 3)
                .set("uEye", (float) (t.x % 4096), (float) t.y, (float) (t.z % 4096));
    }

    private float far;
    private boolean fine, under;
    private static final float CLOSE = .15f, DISTANT = 7000;

    /** Gets everything that depends on the settings ready. What the card turns out not to be able to do is left out from then on. */
    private Look prepare(Stage s) {
        Quality q = s.quality;
        if (q.level < 0) {
            float far = q.far;
            q.all(usual()).far = Math.min(q.far, far);
        }
        far = q.far;
        fine = s.rich && canRich;
        if (fine) plainFor = 0;
        else richFor = 0;
        poor = !canRich;
        if (!fine) {
            if (++plainFor > 200 || !canRich) noPicture();
            plain(s);
            boolean many = edges != null && canSmooth;
            if (classic == null || !classic.key.equals("false false " + many)) {
                if (classic != null) classic.close();
                classic = null;
                if (many) try {
                    classic = new Look(false, false, true);
                } catch (IllegalStateException e) {
                    System.err.println("[hoard] no smooth leaves: " + e.getMessage());
                    canSmooth = false;
                }
                if (classic == null) classic = new Look(false, false, false);
            }
            return classic;
        }
        if (++richFor > 200) noPlain();
        int level = canShadow ? q.shadows : 0;
        if (level != shadowLevel) {
            if (shadows != null) shadows.close();
            shadows = null;
            shadowLevel = level;
            if (level > 0)
                try {
                    shadows = new Shadows(level);
                } catch (IllegalStateException e) {
                    System.err.println("[hoard] no shadows: " + e.getMessage());
                    canShadow = false;
                    shadowLevel = 0;
                }
        }
        int w = Math.max(16, Math.round(s.width * q.scale)), h = Math.max(16, Math.round(s.height * q.scale)), size = w * h;
        if (size >= tooMany) {
            q.smooth = Math.min(q.smooth, 1);
            q.water = 0;
            q.mist = q.bloom = false;
            if (halved) {
                w = Math.max(16, w / 2);
                h = Math.max(16, h / 2);
            }
        }
        String key = w + " " + h + " " + q.smooth + " " + q.water + " " + q.mist + " " + q.bloom;
        if (!key.equals(pictureKey)) {
            if (picture != null) picture.close();
            picture = null;
            pictureKey = key;
            try {
                picture = new Picture(w, h, q);
                dry = false;
            } catch (IllegalStateException e) {
                System.err.println("[hoard] no room for so big a picture: " + e.getMessage());
                pictureKey = null;
                if (size < tooMany) {
                    tooMany = size;
                    halved = false;
                } else if (!halved) halved = true;
                else canRich = false;
                return prepare(s);
            }
        }
        boolean many = picture.samples > 0 && canSmooth;
        if (rich == null || !rich.key.equals("true " + (shadows != null) + " " + many)) {
            if (rich != null) rich.close();
            rich = richest(shadows != null, many);
            if (rich == null) canRich = false;
            if (shadows != null && !canShadow) {
                shadows.close();
                shadows = null;
                shadowLevel = 0;
            }
            if (rich == null) return prepare(s);
        }
        return rich;
    }

    /** There are drivers that refuse what all the others take. So first it goes without smooth leaves, then without shadows, then without both. Null if it will not have the rich look at all, and then there is still the plain one. */
    private Look richest(boolean dark, boolean many) {
        for (int i = 0; i < 4; i++) {
            boolean d = i < 2, m = (i & 1) == 0;
            if (d && !dark || m && !many) continue;
            try {
                Look l = new Look(true, d, m);
                if (dark && !d) canShadow = false;
                if (many && !m) canSmooth = false;
                return l;
            } catch (IllegalStateException e) {
                System.err.println("[hoard] no rich look" + (d ? " with shadows" : "") + (m ? " with smooth leaves" : "") + ": " + e.getMessage());
            }
        }
        return null;
    }

    private void noPicture() {
        if (picture != null) picture.close();
        picture = null;
        pictureKey = null;
        if (shadows != null) shadows.close();
        shadows = null;
        shadowLevel = 0;
    }

    private void noPlain() {
        if (little != null) little.close();
        if (edges != null) edges.close();
        little = edges = null;
    }

    /** The plain look goes straight to the screen, unless it is to be smaller than that, or to have samples. */
    private void plain(Stage s) {
        Quality q = s.quality;
        boolean tiny = q.scale < .6f && Target.can();
        int w = tiny ? Math.max(16, Math.round(s.width * q.scale)) : s.width, h = tiny ? Math.max(16, Math.round(s.height * q.scale)) : s.height;
        int samples = tiny || q.smooth < 2 || !Target.canSamples() ? 0 : Math.min(q.smooth, Target.mostSamples());
        if (!tiny && samples < 2 || w * h >= roughFrom) {
            noPlain();
            return;
        }
        if (little != null && little.width == w && little.height == h && (edges == null ? 0 : edges.samples) == samples) return;
        noPlain();
        try {
            little = new Target(w, h, Target.Colour.BYTES, tiny);
            if (!tiny) edges = new Target(w, h, Target.Colour.BYTES, true, samples);
        } catch (IllegalStateException e) {
            // Then it stays as big as it is, and as jagged.
            noPlain();
            roughFrom = w * h;
        }
    }

    /** Whether the rich look has been tried on this card and could not be had. */
    public static boolean poor() {
        return poor;
    }

    private static boolean poor;

    /** How much of the ground round us has something solid high over our heads, 0 to 1. A hall with holes in its roof is still a hall. */
    private float roof(Stage s) {
        int over = 0;
        for (int i = 0; i < 25; i++) if (land.surface.ground((int) s.x + (i % 5 - 2) * 3, (int) s.z + (i / 5 - 2) * 3) > s.y + 3) over++;
        return over / 25f;
    }

    public void draw(final Stage s) {
        int to = Target.bound();
        if (s.width < 1 || s.height < 1) return;
        final Look look = prepare(s);
        float passed = Float.isNaN(lastTime) ? 0 : Math.max(0, Math.min(1, s.time - lastTime)), dt = Math.min(.1f, passed);
        lastTime = s.time;
        ground.follow(s.x, s.z, far, s.quality.detail, passed, 3 << 20);
        ground.draws = ground.quads = waters.draws = waters.quads = clouds.draws = clouds.quads = 0;
        shine.frame();
        boolean arrived = air.where(land.surface, s, dt);
        shine.at(s.x, s.y, s.z, lit);
        air.adapt(lit[1], roof(s), Math.max(lit[2], Math.max(lit[3], lit[4])) + lampsHere(s), dt, arrived);
        air.bare = fine && picture.mist == null;
        air.set(s, fine);
        int ex = (int) Math.floor(s.x), ez = (int) Math.floor(s.z), top = land.surface.water(ex, ez);
        under = top > 0 && s.y < top + 1 - Waters.SINK && s.y > top - land.surface.depth(ex, ez);
        if (under) air.drown(fine);
        else if (s.deep > 0) air.deepen(s.deep, fine);
        int motes = s.motes.size(), others = s.lamps.size();
        if (fires != null) {
            fires.put(s);
            hall(s);
            fires.spray(s, waters.feet);
            fires.gust(s);
        }
        shaft();
        if (s.mood.window > 0) {
            window(s.mood);
            float k = s.mood.window * (.93f + .07f * (float) (Math.sin(s.time * 7) * Math.sin(s.time * 3.1)));
            s.lamps.add(new Stage.Lamp(panes[0] + panes[7], panes[1], panes[2] + panes[8], 1.1f * k, .75f * k, .35f * k, 7));
            s.motes.add(new Stage.Mote("glow", panes[0] + panes[7] * .5, panes[1], panes[2] + panes[8] * .5, 3.2f, 0, 1, .55f, .22f, .14f * k, 1.4f));
        }
        if (s.mood.star > 0 && s.mood.star < 1) star(s);
        other(s, dt);
        lamps(s);

        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glFrontFace(GL11.GL_CCW);
        GL11.glClearColor(0, 0, 0, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);

        M4.perspective(projection, (float) Math.toRadians(s.fov), s.width / (float) s.height, CLOSE, DISTANT);
        M4.identity(view);
        M4.turn(view, 2, (float) Math.toRadians(s.roll));
        M4.turn(view, 0, (float) Math.toRadians(s.pitch));
        M4.turn(view, 1, (float) Math.toRadians(s.yaw + 180));
        M4.times(projection, view, both);
        for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) back[c * 4 + r] = view[r * 4 + c];
        seen.of(both);

        if (fine) {
            part("shadow");
            if (shadows != null) shade(s, look, dt);
            part("mirror");
            mirror(s, look, dt);
            picture.drawn.into();
        } else if (little != null) (edges != null ? edges : little).into();
        else {
            Target.bind(to);
            GL11.glViewport(0, 0, s.width, s.height);
        }
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        if (shadows != null && fine) shadows.bind();

        texture(3, lowlands.texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        part("land");
        for (Shader l : new Shader[]{look.landFade, look.cutFade, look.cut, look.land}) land(l, s, both);
        GL11.glBindTexture(Tiles.KIND, tiles.texture);
        ground.draw(Ground.SOLID, look.land, look.landFade, seen, s.x, s.y, s.z, 1e9f);
        GL11.glDisable(GL11.GL_CULL_FACE);
        boolean cover = fine ? picture.samples > 0 : edges != null;
        if (cover) GL11.glEnable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
        look.cut.use();
        ground.draw(Ground.CUT, look.cut, look.cutFade, seen, s.x, s.y, s.z, 1e9f);
        look.cut.use();
        if (fine) ground.draw(Ground.BUSH, look.cut, look.cutFade, seen, s.x, s.y, s.z, thin(s));
        if (cover) GL11.glDisable(GL13.GL_SAMPLE_ALPHA_TO_COVERAGE);
        GL11.glBindTexture(Tiles.KIND, 0);

        part("sky");
        bodies(light(look.body, s).matrix("uSee", both), s, seen);
        light(look.bits, s).matrix("uSee", both).sampler("uPicture", 0);
        effects.chips(s);
        float wide = (float) Math.tan(Math.toRadians(s.fov) / 2) * s.width / s.height, high = (float) Math.tan(Math.toRadians(s.fov) / 2);
        light(look.sky, s).matrix("uBack", back).set("uWide", wide, high).set("uStars", under ? 0 : s.stars).set("uSunSize", SUN * s.sun);
        Picture.sheet();
        if (!under) above(s, look, both, seen);
        part("water");
        water(s, look);
        part("mist");
        if (fine && picture.mist != null && !under) mist(s, look, wide, high);

        light(look.bits, s).matrix("uSee", both).sampler("uPicture", 0);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1, -4);
        // Where no shadows are drawn, a dark patch under everybody says where they stand, and where what flies will come down.
        int marked = s.marks.size();
        if (!fine || shadows == null) for (Stage.Actor a : s.actors) foot(s, a);
        effects.marks(s);
        s.marks.subList(marked, s.marks.size()).clear();
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        effects.airy(s);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);

        if (!s.hands.isEmpty()) {
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            M4.perspective(projection, (float) Math.toRadians(62), s.width / (float) s.height, .02f, 20);
            M4.times(projection, view, both);
            shine.at(s.x, s.y, s.z, lit);
            light(look.body, s).matrix("uSee", both).set("uLight", lit[0], lit[1]).set("uGlow", lit[2], lit[3], lit[4]);
            for (Stage.Actor a : s.hands) bodies.hold(look.body, a, back);
        }
        if (shadows != null && fine) Shadows.unbind();
        // What the fires put there goes again: the stage belongs to whoever filled it.
        s.motes.subList(motes, s.motes.size()).clear();
        s.lamps.subList(others, s.lamps.size()).clear();
        part("finish");
        end(s, look, to);
        part(null);
        Shader.none();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        Shader.check("drawing");
    }

    /** Half as wide as the sun is, as far away as it is. */
    private static final float SUN = .125f;

    /** What is in the sky and has a shape. */
    private void above(Stage s, Look look, float[] see, Planes planes) {
        if (s.vesper > 0 && s.night < 1) {
            light(look.vesper, s).matrix("uSee", see).set("uSunSize", SUN * s.sun).set("uThere", s.vesper);
            vesper.draw(s.time);
        }
        clouds.draw(light(look.cloud, s).matrix("uSee", see).set("uCell", Clouds.WIDE, Clouds.HIGH, Clouds.WIDE).set("uSunThere", Math.min(1, s.sun)), planes, s.x, s.y, s.z, s.time);
        if (s.lanterns > 0) {
            light(look.lantern, s).matrix("uSee", see).matrix("uBack", back).set("uOrigin", (float) -s.x, (float) -s.y, (float) -s.z).set("uRise", s.lanterns).set("uDay", s.dawn)
                    .set("uPixel", (float) Math.tan(Math.toRadians(s.fov) / 2) / s.height);
            lanterns.draw();
        }
    }

    /** Leaf cards and grass are gone at this distance: just before the pieces they are in give way to coarser ones. */
    private static float thin(Stage s) {
        return 120 * s.quality.detail;
    }

    /** Everybody who may be seen through these planes, with a shader that is in use. */
    private void bodies(Shader b, Stage s, Planes planes) {
        b.sampler("uPicture", 0);
        for (Stage.Actor a : s.actors) {
            if (!planes.ball((float) (a.x - s.x), (float) (a.y - s.y), (float) (a.z - s.z), bodies.reach(a))) continue;
            shine.at(a.x, a.y + .9 * a.scale, a.z, lit);
            b.set("uLight", lit[0], lit[1]).set("uGlow", lit[2], lit[3], lit[4]);
            bodies.draw(b, a, s.x, s.y, s.z);
        }
    }

    private void shade(final Stage s, final Look look, float dt) {
        shadows.keep(air.sun, s.x, s.y, s.z, ground.changes, dt, new Shadows.Drawer() {
            @Override
            public void draw(float[] see, Planes planes, double x, double y, double z) {
                GL11.glBindTexture(Tiles.KIND, tiles.texture);
                look.landShade.use().matrix("uSee", see);
                ground.draw(Ground.SOLID, look.landShade, null, planes, x, y, z, 1e9f);
                GL11.glDisable(GL11.GL_CULL_FACE);
                look.cutShade.use().matrix("uSee", see).sampler("uTiles", 0).set("uThin", 1e6f, 9e5f).set("uSpring", 0, 0, 0);
                ground.draw(Ground.CUT, look.cutShade, null, planes, x, y, z, 1e9f);
                GL11.glEnable(GL11.GL_CULL_FACE);
                GL11.glBindTexture(Tiles.KIND, 0);
            }
        }, s.actors.isEmpty() ? null : new Shadows.Drawer() {
            @Override
            public void draw(float[] see, Planes planes, double x, double y, double z) {
                look.bodyShade.use().matrix("uSee", see).sampler("uPicture", 0);
                GL11.glDisable(GL11.GL_CULL_FACE);
                for (Stage.Actor a : s.actors)
                    if (planes.ball((float) (a.x - x), (float) (a.y - y), (float) (a.z - z), bodies.reach(a))) bodies.draw(look.bodyShade, a, x, y, z);
                GL11.glEnable(GL11.GL_CULL_FACE);
            }
        });
    }

    /** The height of the water that fills most of the view, or 0. */
    private float level(Stage s) {
        int[] at = new int[24];
        float[] worth = new float[24];
        int n = 0;
        for (int a = -4; a <= 4; a++) {
            double t = Math.toRadians(s.yaw + a * 11), dx = -Math.sin(t), dz = Math.cos(t);
            for (float d = 2; d < 420; d *= 1.3f) {
                int w = land.surface.water((int) (s.x + dx * d), (int) (s.z + dz * d));
                double x = s.x + dx * d, z = s.z + dz * d;
                if (x < 0 || z < 0 || x >= Land.SIZE || z >= Land.SIZE) w = Land.SEA;
                if (w == 0 || w + 1 > s.y) continue;
                int i = 0;
                while (i < n && at[i] != w) i++;
                if (i == at.length) continue;
                if (i == n) at[n++] = w;
                worth[i] += 1 / (1 + d * .02f);
            }
        }
        int best = -1;
        for (int i = 0; i < n; i++) {
            if (Math.abs(at[i] + 1 - Waters.SINK - mirrored) < .1f) worth[i] *= 1.6f;
            if (best < 0 || worth[i] > worth[best]) best = i;
        }
        return best < 0 ? 0 : at[best] + 1 - Waters.SINK;
    }

    private final float[] over = new float[16];
    private int wet;
    /** dry: not one pixel of water was to be seen when it was last counted. */
    private boolean asked, soaked, dry;
    /** From where, and which way, the water was looked for that is being counted, and that has been. */
    private double[] askedFrom = new double[6], countedFrom = new double[6];
    private final Planes mirrorSeen = new Planes();

    private void mirror(Stage s, Look look, float dt) {
        // No use in a mirror that a hill stands in front of: how much water was seen a frame or two ago says whether to make one.
        if (asked && GL15.glGetQueryObjecti(wet, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            int many = GL15.glGetQueryObjecti(wet, GL15.GL_QUERY_RESULT);
            soaked = many > 40 * Math.max(1, picture.samples);
            dry = many == 0;
            double[] f = countedFrom;
            countedFrom = askedFrom;
            askedFrom = f;
            asked = false;
        }
        if (picture.mirror == null) return;
        float want = soaked ? level(s) : 0;
        if (want == 0 && mirrorThere <= 0) return;
        if (want != 0 && Math.abs(want - mirrored) > .01f && (mirrorThere -= dt * 4) <= 0 || mirrored == 0) {
            mirrored = want;
            mirrorThere = dt == 0 ? 1 : 0;
        } else if (want == 0) mirrorThere = Math.max(0, mirrorThere - dt * 4);
        else if (Math.abs(want - mirrored) < .01f) mirrorThere = dt == 0 ? 1 : Math.min(1, mirrorThere + dt * 4);
        float h = (float) (mirrored - s.y);
        if (h > -.02f) return;
        System.arraycopy(both, 0, over, 0, 16);
        M4.move(over, 0, 2 * h, 0);
        M4.scale(over, 1, -1, 1);
        mirrorSeen.of(over);
        picture.mirror.into();
        texture(3, lowlands.texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glFrontFace(GL11.GL_CW);
        // In the water it may be another hour than out here.
        float night = s.night, dawn = s.dawn, dragon = s.vesper, many = s.stars;
        if (other > 0) {
            s.night = Math.max(night, other);
            s.dawn = dawn * (1 - other);
            s.vesper = dragon * (1 - other);
            s.stars = many + (2 - many) * other;
            air.set(s, true);
        }
        land(look.cutMirror, s, over).set("uUnder", h);
        land(look.landMirror, s, over).set("uUnder", h);
        GL11.glBindTexture(Tiles.KIND, tiles.texture);
        ground.draw(Ground.SOLID, look.landMirror, null, mirrorSeen, s.x, s.y, s.z, 400, mirrored);
        GL11.glDisable(GL11.GL_CULL_FACE);
        look.cutMirror.use();
        ground.draw(Ground.CUT, look.cutMirror, null, mirrorSeen, s.x, s.y, s.z, 260, mirrored);
        waters.draw(light(look.waterMirror, s).sampler("uCountry", 3).matrix("uSee", over).set("uEye", (float) s.x, (float) s.y, (float) s.z).set("uUnder", h), mirrorSeen, s.x, s.y, s.z, true);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glBindTexture(Tiles.KIND, 0);
        bodies(light(look.bodyMirror, s).matrix("uSee", over).set("uUnder", h), s, mirrorSeen);
        above(s, look, over, mirrorSeen);
        GL11.glFrontFace(GL11.GL_CCW);
        if (other > 0) {
            s.night = night;
            s.dawn = dawn;
            s.vesper = dragon;
            s.stars = many;
            air.set(s, true);
        }
    }

    private static void texture(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    private void water(Stage s, Look look) {
        rings.clear();
        int many = 0;
        for (int i = s.rings.size() - 1; i >= 0 && many < 12; i--) {
            Stage.Ring r = s.rings.get(i);
            float age = s.time - r.began;
            if (age < 0 || age > 5) continue;
            rings.put((float) (r.x - s.x)).put((float) (r.z - s.z)).put(age).put(r.hard);
            many++;
        }
        rings.position(48).flip();
        if (fine) {
            // What is behind the water is only asked for where there is water; but a picture without mist is given on from here.
            // Whoever has turned since it was counted may have some before him now, and would see the last picture in it.
            if (!dry || !s.floods.isEmpty() || turned(s) || under || picture.mist == null) picture.drawn.give(picture.kept, true, true);
            texture(1, picture.kept.colour);
            texture(2, picture.kept.depth);
            texture(3, lowlands.texture);
            // Unit 0 is where the tiles are, so what is mirrored goes last.
            texture(7, picture.mirror == null ? 0 : picture.mirror.colour);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }
        Shader w = light(look.water, s).matrix("uSee", both).set("uEye", (float) s.x, (float) s.y, (float) s.z).sampler("uTiles", 0)
                .set("uLayers", tiles.layer(Vox.WATER.ordinal(), 0, false, 0, 0, 0) & 4095, 0)
                .vectors("uRings", rings).set("uRingCount", (float) many).set("uClip", CLOSE, DISTANT).set("uOther", other).set("uSunThere", Math.min(1, s.sun)).set("uBackRight", back[0], back[2]);
        if (fine) w.sampler("uBehind", 1).sampler("uDeep", 2).sampler("uCountry", 3).sampler("uMirror", 7)
                .set("uMirrored", (float) (mirrored - s.y), picture.mirror == null || mirrored > s.y - .02 ? 0 : mirrorThere, 1f / picture.width, 1f / picture.height);
        else {
            w.sampler("uCountry", 3);
            texture(3, lowlands.texture);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        }
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glBindTexture(Tiles.KIND, tiles.texture);
        boolean ask = fine && cost == null && !asked;
        if (ask) {
            if (wet == 0) wet = GL15.glGenQueries();
            GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, wet);
            double[] from = {s.x, s.y, s.z, s.yaw, s.pitch, s.fov};
            System.arraycopy(from, 0, askedFrom, 0, 6);
        }
        waters.draw(w, seen, s.x, s.y, s.z, false);
        for (Stage.Flood f : s.floods) waters.flood(w, f, s.x, s.y, s.z);
        if (ask) {
            GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
            asked = true;
        }
        GL11.glBindTexture(Tiles.KIND, 0);
        GL11.glDisable(GL11.GL_BLEND);
        if (fine) for (int i : new int[]{7, 3, 2, 1, 0}) texture(i, 0);
    }

    private boolean turned(Stage s) {
        double[] f = countedFrom;
        return Math.abs(s.x - f[0]) + Math.abs(s.y - f[1]) + Math.abs(s.z - f[2]) > 1.5 || Math.abs(s.yaw - f[3]) + Math.abs(s.pitch - f[4]) + Math.abs(s.fov - f[5]) > 2;
    }

    /** What lies between us and everything there is so far. */
    private void mist(Stage s, Look look, float wide, float high) {
        picture.drawn.give(picture.kept, false, true);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        Target a = picture.mist[0], b = picture.mist[1];
        a.into();
        texture(1, lowlands.texture);
        texture(0, picture.kept.depth);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        Shader m = light(look.mist, s).sampler("uDeep", 0).sampler("uCountry", 1).matrix("uBack", back).set("uWide", wide, high).set("uEye", (float) s.x, (float) s.y, (float) s.z)
                .set("uClip", CLOSE, DISTANT).set("uMist", air.mist);
        if (shadows != null) shadows.give(m, s.x, s.y, s.z);
        Picture.sheet();
        look.blur.use().sampler("uPicture", 0).sampler("uDeep", 1).set("uClip", CLOSE, DISTANT);
        texture(1, picture.kept.depth);
        for (int i = 0; i < 2; i++) {
            (i == 0 ? b : a).into();
            texture(0, (i == 0 ? a : b).colour);
            look.blur.set("uStep", i == 0 ? 1f / a.width : 0, i == 0 ? 0 : 1f / a.height);
            Picture.sheet();
        }
        picture.drawn.into();
        texture(0, a.colour);
        look.veil.use().sampler("uPicture", 0).sampler("uDeep", 1).set("uClip", CLOSE, DISTANT).set("uSize", (float) a.width, (float) a.height);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        Picture.sheet();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        texture(1, 0);
        texture(0, 0);
    }

    /** From our own picture, or what is already on the screen, to the screen. */
    private void end(Stage s, Look look, int to) {
        if (!fine && little == null && s.hurt + s.grey + s.punch + s.flash + s.bars + s.dark <= 0) return;
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        if (fine) {
            picture.drawn.give(picture.kept, true, false);
            glow(look.glow);
            if (picture.last != null) picture.last.into();
            else {
                Target.bind(to);
                GL11.glViewport(0, 0, s.width, s.height);
            }
            texture(1, picture.glow.length > 0 ? picture.glow[0].colour : 0);
            texture(0, picture.kept.colour);
        } else if (little != null) {
            if (edges != null) edges.give(little, true, false);
            Target.bind(to);
            GL11.glViewport(0, 0, s.width, s.height);
            texture(0, little.colour);
        } else copy(s.width, s.height);
        look.end.use().sampler("uPicture", 0).sampler("uGlow", 1).set("uFlash", s.flashRed, s.flashGreen, s.flashBlue, Math.min(1, s.flash)).set("uHurt", s.hurt).set("uHurtWay", s.hurtX, s.hurtY).set("uGrey", Math.min(1, s.grey))
                .set("uPunch", s.punch).set("uBars", s.bars).set("uDark", Math.min(1, s.dark)).set("uWide", s.width / (float) s.height)
                .set("uBloom", fine && picture.glow.length > 0 ? 1 : 0).set("uOpen", air.open).set("uTintDark", air.tintDark).set("uTintLight", air.tintLight);
        Picture.sheet();
        if (fine && picture.last != null) {
            Target.bind(to);
            GL11.glViewport(0, 0, s.width, s.height);
            texture(0, picture.last.colour);
            look.soft.use().sampler("uPicture", 0).set("uStep", 1f / picture.width, 1f / picture.height);
            Picture.sheet();
        }
        if (fine) texture(1, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glDepthMask(true);
    }

    /** What spills from bright things: halved again and again, then laid back over itself, so that it reaches far and costs little. */
    private void glow(Shader g) {
        Target[] t = picture.glow;
        if (t.length == 0) return;
        g.use().sampler("uPicture", 0);
        for (int i = 0; i < t.length; i++) {
            Target from = i == 0 ? picture.kept : t[i - 1];
            t[i].into();
            texture(0, from.colour);
            g.set("uFirst", i == 0 ? 1 : 0).set("uStep", 1f / from.width, 1f / from.height).set("uMuch", 1);
            Picture.sheet();
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        g.set("uFirst", 0);
        for (int i = t.length - 2; i >= 0; i--) {
            t[i].into();
            texture(0, t[i + 1].colour);
            g.set("uStep", 1f / t[i + 1].width, 1f / t[i + 1].height).set("uMuch", .85f);
            Picture.sheet();
        }
        GL11.glDisable(GL11.GL_BLEND);
    }

    /** What is on the screen now, as a texture. For the plain look, which draws straight to it. */
    private void copy(int w, int h) {
        if (copied == 0) copied = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copied);
        if (copiedWidth != w || copiedHeight != h) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
            GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, 0, 0, w, h, 0);
            copiedWidth = w;
            copiedHeight = h;
        } else GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
    }
}
