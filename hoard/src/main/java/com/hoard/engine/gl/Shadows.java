package com.hoard.engine.gl;

import com.hoard.engine.M4;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

/**
 * What the sun sees. The land near us and further off are each drawn from the sun once and kept until we have walked some way, since
 * neither moves; whoever is about gets a picture of their own every frame. Each is laid on a grid that is fixed in the world, so a
 * shadow's edge does not creep when its picture is made again.
 */
final class Shadows {
    /** One picture: how far it reaches each way, how far we may walk before it is made again. */
    static final class Map {
        final int size;
        final float reach, slack;
        final Target target;
        /** Its middle, in the world. */
        double x, y, z;
        boolean made;
        int changes;
        float since;
        /** From places seen from its middle to it, and to 0-1 for looking up. */
        final float[] see = new float[16], look = new float[16];

        Map(int size, float reach, float slack) {
            this.size = size;
            this.reach = reach;
            this.slack = slack;
            target = new Target(size, size, Target.Colour.NONE, true);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, target.depth);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL14.GL_COMPARE_R_TO_TEXTURE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_FUNC, GL11.GL_LEQUAL);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_DEPTH_TEXTURE_MODE, GL11.GL_LUMINANCE);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        }
    }

    /** How far towards the sun something can be and still throw a shadow here, and how far behind us one can fall. */
    static final float AHEAD = 440, BEHIND = 200;
    final Map near, wide, moving;
    /** Across, up and towards the sun. */
    private final float[] right = new float[3], up = new float[3], sun = new float[3];
    private final Planes planes = new Planes();
    private final float[] shift = new float[16];

    /**
     * The wide one is made only if asked for: past the near one the land remembers its own shade corner by corner, which costs nothing,
     * and at that distance the eye cannot tell.
     */
    Shadows(int level) {
        near = level > 1 ? make(2048, 64, 12) : make(1024, 44, 9);
        wide = level > 2 ? make(2048, 184, 40) : null;
        moving = make(level > 1 ? 1024 : 512, 28, 0);
    }

    private final java.util.List<Map> made = new java.util.ArrayList<Map>();

    /** If there is no room for one of them, the others go too. */
    private Map make(int size, float reach, float slack) {
        try {
            Map m = new Map(size, reach, slack);
            made.add(m);
            return m;
        } catch (IllegalStateException e) {
            close();
            throw e;
        }
    }

    void close() {
        for (Map m : made) m.target.close();
        made.clear();
    }

    void again() {
        near.made = false;
        if (wide != null) wide.made = false;
    }

    private void aim(float[] to) {
        if (to[0] == sun[0] && to[1] == sun[1] && to[2] == sun[2]) return;
        System.arraycopy(to, 0, sun, 0, 3);
        float l = (float) Math.sqrt(sun[0] * sun[0] + sun[2] * sun[2]);
        right[0] = sun[2] / l;
        right[1] = 0;
        right[2] = -sun[0] / l;
        up[0] = sun[1] * right[2];
        up[1] = sun[2] * right[0] - sun[0] * right[2];
        up[2] = -sun[1] * right[0];
        near.made = false;
        if (wide != null) wide.made = false;
    }

    private static double dot(float[] a, double x, double y, double z) {
        return a[0] * x + a[1] * y + a[2] * z;
    }

    /** Puts its middle on the grid point nearest to here. */
    private void centre(Map m, double x, double y, double z) {
        double cell = m.reach * 2 / m.size, a = Math.round(dot(right, x, y, z) / cell) * cell, b = Math.round(dot(up, x, y, z) / cell) * cell, c = Math.round(dot(sun, x, y, z));
        m.x = right[0] * a + up[0] * b + sun[0] * c;
        m.y = right[1] * a + up[1] * b + sun[1] * c;
        m.z = right[2] * a + up[2] * b + sun[2] * c;
        float k = 1 / m.reach, deep = 2 / (AHEAD + BEHIND), mid = (AHEAD - BEHIND) / 2;
        for (int i = 0; i < 3; i++) {
            m.see[i * 4] = right[i] * k;
            m.see[i * 4 + 1] = up[i] * k;
            m.see[i * 4 + 2] = -sun[i] * deep;
            m.see[i * 4 + 3] = 0;
        }
        m.see[12] = m.see[13] = 0;
        m.see[14] = mid * deep;
        m.see[15] = 1;
    }

    interface Drawer {
        /** Draws what throws a shadow, seen from these places with this matrix. */
        void draw(float[] see, Planes planes, double x, double y, double z);
    }

    /** Makes again what has to be. At most one of the two kept ones in a frame. */
    void keep(float[] sun, double x, double y, double z, int changes, float dt, Drawer land, Drawer bodies) {
        aim(sun);
        near.since += dt;
        if (wide != null) wide.since += dt;
        if (stale(near, x, y, z, changes)) make(near, x, y, z, changes, land);
        else if (wide != null && stale(wide, x, y, z, changes)) make(wide, x, y, z, changes, land);
        if (wide != null && !wide.made) make(wide, x, y, z, changes, land);
        if (bodies == null) moving.made = false;
        else make(moving, x, y, z, 0, bodies);
    }

    private static boolean stale(Map m, double x, double y, double z, int changes) {
        double dx = x - m.x, dy = y - m.y, dz = z - m.z;
        return !m.made || dx * dx + dy * dy + dz * dz > m.slack * m.slack || changes != m.changes && m.since > .3f;
    }

    private void make(Map m, double x, double y, double z, int changes, Drawer d) {
        centre(m, x, y, z);
        m.changes = changes;
        m.since = 0;
        m.made = true;
        m.target.into();
        GL11.glDepthMask(true);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(1.5f, 2);
        d.draw(m.see, planes.of(m.see), m.x, m.y, m.z);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
    }

    /** Hands them to a shader that includes shade.glsl, for places seen from here. Textures go on units 4, 5 and 6. */
    Shader give(Shader s, double x, double y, double z) {
        give(s, near, "uShadeNear", x, y, z);
        give(s, moving, "uShadeMoving", x, y, z);
        if (wide != null) give(s, wide, "uShadeWide", x, y, z);
        return s.sampler("uNear", 4).sampler("uMiddle", 5).sampler("uMoving", 6).set("uShades", near.reach / (near.reach - near.slack), wide == null ? 0 : wide.reach / (wide.reach - wide.slack), moving.made ? 1 : 0, 0);
    }

    void bind() {
        GL13.glActiveTexture(GL13.GL_TEXTURE4);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, near.target.depth);
        GL13.glActiveTexture(GL13.GL_TEXTURE5);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, wide == null ? near.target.depth : wide.target.depth);
        GL13.glActiveTexture(GL13.GL_TEXTURE6);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, moving.target.depth);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    static void unbind() {
        for (int i = 6; i >= 4; i--) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private void give(Shader s, Map m, String name, double x, double y, double z) {
        // Seen from its middle, then from here, then from -1..1 to 0..1.
        System.arraycopy(m.see, 0, shift, 0, 16);
        M4.move(shift, (float) (x - m.x), (float) (y - m.y), (float) (z - m.z));
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 3; r++) m.look[c * 4 + r] = shift[c * 4 + r] * .5f + (c == 3 ? .5f : 0);
            m.look[c * 4 + 3] = shift[c * 4 + 3];
        }
        s.matrix(name, m.look);
    }
}
