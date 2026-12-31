package com.hoard.engine.gl;

import com.hoard.engine.M4;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Light;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/**
 * Draws a {@link Stage}. It leaves the framebuffer that was bound when it was called holding the finished picture, and touches nothing
 * of Minecraft's: whoever calls it saves and restores what the game had set.
 */
public final class Renderer {
    private final Land land;
    private final Tiles tiles = new Tiles();
    public final Ground ground;
    public final Bodies bodies = new Bodies();
    private final Shader landShader = new Shader("land", Ground.ATTRIBUTES), bodyShader = new Shader("body", Bodies.ATTRIBUTES);
    private final float[] projection = new float[16], view = new float[16], both = new float[16];

    public Renderer(Land land) {
        this.land = land;
        ground = new Ground(land, tiles);
    }

    public void close() {
        ground.close();
    }

    public void draw(Stage s) {
        ground.follow(s.x, s.z, Math.min(s.far, 192), 8);
        GL11.glViewport(0, 0, s.width, s.height);
        GL11.glClearColor(.93f, .58f, .36f, 1);
        GL11.glDepthMask(true);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);

        M4.perspective(projection, (float) Math.toRadians(s.fov), s.width / (float) s.height, .05f, s.far * 1.5f);
        M4.identity(view);
        M4.turn(view, 2, (float) Math.toRadians(s.roll));
        M4.turn(view, 0, (float) Math.toRadians(s.pitch));
        M4.turn(view, 1, (float) Math.toRadians(s.yaw + 180));
        M4.times(projection, view, both);

        landShader.use().matrix("uSee", both).sampler("uTiles", 0).set("uSun", Light.EVENING).set("uTime", s.time).set("uFar", Math.min(s.far, 192));
        landShader.set("uSpring", (float) (s.springX - s.x), (float) (s.springZ - s.z), s.springFar).set("uEye", (float) (s.x % 4096), (float) s.y, (float) (s.z % 4096));
        GL11.glBindTexture(Tiles.KIND, tiles.texture);
        ground.draw(0, landShader, s.x, s.y, s.z);
        GL11.glDisable(GL11.GL_CULL_FACE);
        ground.draw(1, landShader, s.x, s.y, s.z);
        ground.draw(2, landShader, s.x, s.y, s.z);
        GL11.glBindTexture(Tiles.KIND, 0);

        bodyShader.use().matrix("uSee", both).sampler("uPicture", 0).set("uSun", Light.EVENING);
        for (Stage.Actor a : s.actors) {
            float sun = Light.reach(land, a.x, a.y + 1, a.z, Light.EVENING, 300);
            int l = land.light((int) Math.floor(a.x), (int) Math.floor(a.y + .1), (int) Math.floor(a.z));
            bodyShader.set("uLight", sun, (l >> 4 & 15) / 15f).set("uGlow", (l >> 8 & 15) / 15f, (l >> 12 & 15) / 15f, (l >> 16 & 15) / 15f);
            bodies.draw(bodyShader, a, s.x, s.y, s.z);
        }
        if (!s.hands.isEmpty()) {
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            M4.perspective(projection, (float) Math.toRadians(62), s.width / (float) s.height, .02f, 20);
            float sun = Light.reach(land, s.x, s.y, s.z, Light.EVENING, 300);
            int l = land.light((int) Math.floor(s.x), (int) Math.floor(s.y), (int) Math.floor(s.z));
            bodyShader.matrix("uSee", projection).set("uLight", sun, (l >> 4 & 15) / 15f).set("uGlow", (l >> 8 & 15) / 15f, (l >> 12 & 15) / 15f, (l >> 16 & 15) / 15f);
            for (Stage.Actor a : s.hands) bodies.draw(bodyShader, a, 0, 0, 0);
        }
        Shader.none();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        Shader.check("drawing");
    }
}
