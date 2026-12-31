package com.hoard.engine.gl;

import com.hoard.engine.M4;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import java.nio.FloatBuffer;

/**
 * Draws a {@link Stage}. It leaves the framebuffer that was bound when it was called holding the finished picture, and touches nothing
 * of Minecraft's: whoever calls it saves and restores what the game had set.
 */
public final class Renderer {
    /** The programs for one of the two looks. */
    private static final class Look {
        final Shader land, cut, landFade, cutFade, body, bits, water, sky, end;

        Look(boolean rich) {
            String d = rich ? "RICH" : "";
            land = new Shader("land", d, Mesher.ATTRIBUTES);
            cut = new Shader("land", d + " CUT", Mesher.ATTRIBUTES);
            landFade = new Shader("land", d + " FADE", Mesher.ATTRIBUTES);
            cutFade = new Shader("land", d + " CUT FADE", Mesher.ATTRIBUTES);
            water = new Shader("water", d, Waters.ATTRIBUTES);
            sky = new Shader("sky", d);
            body = new Shader("body", d, Bodies.ATTRIBUTES);
            bits = new Shader("bits", d, Effects.ATTRIBUTES);
            end = new Shader("end", d);
        }

        void close() {
            for (Shader s : new Shader[]{land, cut, landFade, cutFade, body, bits, water, sky, end}) s.close();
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
    /** Where the picture is made before it goes to the screen. */
    private Target scene;
    private int copied, copiedWidth, copiedHeight;

    public Renderer(LandFile land) {
        this.land = land;
        ground = new Ground(land, tiles);
        waters = new Waters(land.surface);
        shine = new Shine(land);
        effects = new Effects(land, shine);
    }

    public void close() {
        ground.close();
        waters.close();
        tiles.close();
        bodies.close();
        effects.close();
        if (rich != null) rich.close();
        if (classic != null) classic.close();
        if (scene != null) scene.close();
        if (copied != 0) GL11.glDeleteTextures(copied);
    }

    /** Hands over whatever has been made since the last frame, and says whether that was all that can be seen from here. For pictures and films. */
    public boolean ready(Stage s) {
        ground.follow(s.x, s.z, s.quality.far, s.quality.detail, 0, Integer.MAX_VALUE);
        return ground.settled();
    }

    /** What the last picture took. */
    public String count() {
        return ground.draws + waters.draws + " draws, " + (ground.quads + waters.quads) * 2 / 1000 + "k triangles";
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
        for (int k = 0; k < lamps; k++) {
            int best = 0;
            for (int i = 1; i < n; i++) if (worth[i] > worth[best]) best = i;
            worth[best] = -1;
            Stage.Lamp l = s.lamps.get(best);
            lampAt.put((float) (l.x - s.x)).put((float) (l.y - s.y)).put((float) (l.z - s.z)).put(Math.max(.1f, l.reach));
            lampColour.put(l.red).put(l.green).put(l.blue);
        }
        lampAt.position(32).flip();
        lampColour.position(24).flip();
    }

    private Shader light(Shader s, Stage t) {
        return air.give(s.use(), t.y - Land.SEA, far).set("uTime", t.time).set("uLamps", (float) lamps).vectors("uLampAt", lampAt).threes("uLampColour", lampColour);
    }

    private Shader land(Shader s, Stage t) {
        return light(s, t).matrix("uSee", both).sampler("uTiles", 0).set("uSpring", (float) (t.springX - t.x), (float) (t.springZ - t.z), t.springFar)
                .set("uEye", (float) (t.x % 4096), (float) t.y, (float) (t.z % 4096)).set("uDawn", 0);
    }

    private float far;
    private boolean fine;

    public void draw(Stage s) {
        int to = Target.bound();
        if (s.width < 1 || s.height < 1) return;
        far = s.quality.far;
        fine = s.rich && canRich;
        if (fine && rich == null) rich = new Look(true);
        if (!fine && classic == null) classic = new Look(false);
        Look look = fine ? rich : classic;
        float dt = Float.isNaN(lastTime) ? 0 : Math.max(0, Math.min(.1f, s.time - lastTime));
        lastTime = s.time;
        ground.follow(s.x, s.z, far, s.quality.detail, dt, 3 << 20);
        ground.draws = ground.quads = waters.draws = waters.quads = 0;
        air.set(s, fine);
        shine.frame();
        lamps(s);
        if (fine) {
            if (scene == null || scene.width != s.width || scene.height != s.height) {
                if (scene != null) scene.close();
                scene = new Target(s.width, s.height, Target.Colour.HALVES, true);
            }
            scene.into();
        } else GL11.glViewport(0, 0, s.width, s.height);

        GL11.glClearColor(0, 0, 0, 1);
        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);

        M4.perspective(projection, (float) Math.toRadians(s.fov), s.width / (float) s.height, .1f, 7000);
        M4.identity(view);
        M4.turn(view, 2, (float) Math.toRadians(s.roll));
        M4.turn(view, 0, (float) Math.toRadians(s.pitch));
        M4.turn(view, 1, (float) Math.toRadians(s.yaw + 180));
        M4.times(projection, view, both);
        for (int c = 0; c < 4; c++) for (int r = 0; r < 4; r++) back[c * 4 + r] = view[r * 4 + c];

        seen.of(both);

        for (Shader l : new Shader[]{look.landFade, look.cutFade, look.cut, look.land}) land(l, s);
        GL11.glBindTexture(Tiles.KIND, tiles.texture);
        ground.draw(Ground.SOLID, look.land, look.landFade, seen, s.x, s.y, s.z, 1e9f);
        GL11.glDisable(GL11.GL_CULL_FACE);
        ground.draw(Ground.CUT, look.cut, look.cutFade, seen, s.x, s.y, s.z, 1e9f);
        if (fine) ground.draw(Ground.BUSH, look.cut, look.cutFade, seen, s.x, s.y, s.z, 80);
        GL11.glBindTexture(Tiles.KIND, 0);

        light(look.body, s).matrix("uSee", both).sampler("uPicture", 0);
        for (Stage.Actor a : s.actors) {
            shine.at(a.x, a.y + .9 * a.scale, a.z, lit);
            look.body.set("uLight", lit[0], lit[1]).set("uGlow", lit[2], lit[3], lit[4]);
            bodies.draw(look.body, a, s.x, s.y, s.z);
        }
        light(look.bits, s).matrix("uSee", both).sampler("uPicture", 0);
        effects.chips(s);
        light(look.sky, s).matrix("uBack", back).set("uWide", (float) Math.tan(Math.toRadians(s.fov) / 2) * s.width / s.height, (float) Math.tan(Math.toRadians(s.fov) / 2));
        sheet();
        waters.draw(light(look.water, s).matrix("uSee", both), seen, s.x, s.y, s.z);
        light(look.bits, s);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1, -4);
        effects.marks(s);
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
        end(s, look, fine, to);
        Shader.none();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        Shader.check("drawing");
    }

    /** From our own picture, or what is already on the screen, to the screen. */
    private void end(Stage s, Look look, boolean fine, int to) {
        if (!fine && s.hurt + s.grey + s.punch + s.flash + s.bars + s.dark <= 0) return;
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        if (fine) {
            Target.bind(to);
            GL11.glViewport(0, 0, s.width, s.height);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, scene.colour);
        } else copy(s.width, s.height);
        look.end.use().sampler("uPicture", 0).set("uFlash", s.flashRed, s.flashGreen, s.flashBlue, Math.min(1, s.flash)).set("uHurt", s.hurt).set("uGrey", Math.min(1, s.grey))
                .set("uPunch", s.punch).set("uBars", s.bars).set("uDark", Math.min(1, s.dark)).set("uWide", s.width / (float) s.height);
        sheet();
        GL11.glDepthMask(true);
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

    /** One triangle over the whole picture. */
    private static void sheet() {
        GL11.glBegin(GL11.GL_TRIANGLES);
        GL11.glVertex2f(-1, -1);
        GL11.glVertex2f(3, -1);
        GL11.glVertex2f(-1, 3);
        GL11.glEnd();
    }
}
