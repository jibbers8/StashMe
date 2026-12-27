package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/**
 * The view from the top landing: one street of the city, as clean and as regular as the day it was opened, and at the end of
 * it what it has all been in aid of. Every balcony is in flower. Nobody ever told it to stop.
 */
public final class CityScene {
    private static final int BAYS = 8, STOREYS = 4;
    private static final float BAY = 3.25f, NEAR = 2.2f, WALL = 5.5f, STOREY = 2.7f, FAR = NEAR - BAYS * BAY, LAMP_X = 3.5f, LAMP_Y = 4.15f;
    private static final float EYE_Y = 7.6f, EYE_Z = FAR + .9f, FLOOR = 3;
    private static final float WHO_X = 1.32f, WHO_Z = 2.35f, POT_X = .18f, POT_Z = 1.95f, SIGN_X = 1.3f, SIGN_Y = 5.72f, SIGN_Z = 1.5f;

    private static Mesh street, veins, windows, lampHead, stare, stem, lids, iris;
    private static final Mesh[] HEAD = new Mesh[5], DIGIT = new Mesh[10];

    private final Figure who;
    private final float shift;
    private int stage, shifts;
    private float time, mouseX, mouseY, fresh, flinch, blink, watch;
    private boolean near;

    /** Who is about to go down, how much of the Seedling there is, and how far right of the middle the street lies. */
    public CityScene(PlayerClass who, int stage, float shift) {
        this.who = who == null ? null : new Figure(who);
        this.stage = stage;
        this.shift = shift;
        if (who != null) Shaft.rider = who;
    }

    /** Whether this is the one behind the front page, and not a close look at the Seedling. */
    public boolean titled() {
        return who != null;
    }

    public void stage(int n) {
        stage = Math.max(0, Math.min(4, n));
    }

    /** Which shift this will be. It is on the sign. */
    public void shifts(int n) {
        shifts = n;
    }

    /** Something has got its attention: it flinches, and then every window has a look. */
    public void nudge() {
        flinch = 1;
        fresh = 1;
    }

    /** dt in ticks, the mouse from -1 to 1 across the window and down it. */
    public void tick(float dt, float mx, float my) {
        time += dt;
        float k = Math.min(1, dt * .12f);
        mouseX += (mx - mouseX) * k;
        mouseY += (my - mouseY) * k;
        flinch = Math.max(0, flinch - dt / 70);
        fresh = Math.max(0, fresh - dt / 24);
        // Blinks when it likes, and stays shut a moment longer than is comfortable.
        float t = time % 173;
        blink = flinch > .86f ? 1 : Math.max(0, 1 - Math.abs(t - 6) / 5);
        float w = time % 1240;
        watch += ((flinch > 0 && flinch < .82f || w > 860 && w < 960 ? 1 : 0) - watch) * Math.min(1, dt * .2f);
        if (who != null) {
            who.lookX = mouseX - .66f;
            who.lookY = mouseY;
            who.tick(dt, near || time % 700 > 420 && time % 700 < 510);
        }
    }

    private float bob() {
        return .02f * (float) Math.sin(time * .035f);
    }

    private void view(float aspect) {
        boolean close = who == null;
        // A narrow window keeps the width and gains vault.
        float h = .5f * Math.max(1, (close ? 1.3f : 1.6f) / aspect);
        Stage.open(h * aspect, h, shift, close ? .15f : 0, close ? 0x0F1A17 : 0x1C3029, close ? .05f : .019f);
        if (close) Stage.look(mouseX * .1f, 4.35f + bob(), 5.1f, mouseX * 1.2f, 4 + mouseY * .6f);
        else Stage.look(mouseX * .22f, 4.72f + bob() - mouseY * .08f, 6, mouseX * .9f, 1.2f + mouseY * .5f);
    }

    /** Whether a place in the window, both 0 to 1, is on the eye at the end of the street. Also notices a hand over the worker. */
    public boolean overEye(float fx, float fy, float aspect) {
        view(aspect);
        float x = Stage.screenX(0, EYE_Y, EYE_Z), y = Stage.screenY(0, EYE_Y, EYE_Z), r = Math.abs(Stage.screenX(5, EYE_Y, EYE_Z) - x);
        Stage.close();
        return Math.hypot(fx - x, (fy - y) / aspect) < r;
    }

    private void hands(float aspect) {
        float x = Stage.screenX(WHO_X, 4, WHO_Z), top = Stage.screenY(WHO_X, 5.2f, WHO_Z), half = Math.abs(Stage.screenX(WHO_X + .55f, 4, WHO_Z) - x), mx = (mouseX + 1) / 2, my = (mouseY + 1) / 2;
        near = Math.abs(mx - x) < half && my > top;
    }

    public void draw(float aspect) {
        build();
        view(aspect);
        float beat = Stage.beat(time);
        // The street carries its own light; only what moves needs lamps.
        Stage.ambient(1, 1, 1);
        street.draw();
        for (int i = 0; i < BAYS; i++) {
            // It starts under the eye and comes this way, and the windows go up as it passes.
            float late = (BAYS - 1 - i) * 4.5f, b = Stage.beat(time, late), z = NEAR - (i + .5f) * BAY;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, z);
            float w = .42f + .58f * b;
            Stage.ambient(w * (1 - .3f * watch), w * (1 - .55f * watch), w * .8f * (1 - .5f * watch));
            windows.draw();
            Stage.ambient(.35f + .9f * b, .3f + .7f * b, .3f + .6f * b);
            veins.draw();
            GlStateManager.popMatrix();
        }
        Stage.ambient(.9f, .95f, .9f);
        lamps();
        if (watch > .02f) stares();
        flower(beat);

        // In front, everything is lit by what is really there.
        Stage.ambient(.2f, .25f, .24f);
        Stage.lamp(0, SIGN_X - .4f, 5.5f, 3.5f, 0xFFD9A0, 1.5f, 2.3f);
        Stage.lamp(1, -1.4f, 5.8f, -.6f, 0xFFB060, 1.4f + .5f * beat, 3.2f);
        Stage.lamp(2, 3, 4.4f, 1.4f, 0x7FD0B4, 1.3f, 2.2f);
        Stage.lamp(3, -.2f, 4.9f, 4.7f, 0xF4EAD0, who == null ? 2.2f : 1.15f, 2.9f);
        landing();
        GlStateManager.pushMatrix();
        GlStateManager.translate(who == null ? 0 : POT_X, FLOOR, POT_Z);
        Seedling.draw(stage, time, fresh);
        GlStateManager.popMatrix();
        if (who != null) {
            hands(aspect);
            who.draw(WHO_X, FLOOR, WHO_Z, -24, 1, time, true);
        }

        Stage.glowing(true);
        glows(beat);
        Stage.glowing(false);
        Stage.close();
    }

    /** Two rows of them, all minding the same thing. */
    private void lamps() {
        float yaw = mouseX * 34, pitch = 8 + mouseY * 16;
        for (int i = 1; i < BAYS; i++) for (int s = -1; s <= 1; s += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(s * (LAMP_X - .62f), LAMP_Y, NEAR - i * BAY);
            GlStateManager.rotate(yaw + s * -6, 0, 1, 0);
            GlStateManager.rotate(pitch, 1, 0, 0);
            lampHead.draw();
            GlStateManager.popMatrix();
        }
    }

    private static float windowY(int f) {
        return f * STOREY + .75f;
    }

    /** Somebody in at every window after all. */
    private void stares() {
        float dy = -mouseY * .16f, dz = mouseX * .2f;
        for (int i = 0; i < BAYS; i++) for (int f = 1; f < STOREYS; f++) for (int s = -1; s <= 1; s += 2) {
            float open = Math.max(0, Math.min(1, watch * 2.2f - ((i * 5 + f * 3 + s) & 7) * .15f));
            if (open <= 0) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(s * (WALL - .06f), windowY(f) + .8f + dy, NEAR - (i + .5f) * BAY + s * -dz);
            GlStateManager.rotate(-s * 90, 0, 1, 0);
            GlStateManager.scale(1, open, 1);
            stare.draw();
            GlStateManager.popMatrix();
        }
    }

    private void flower(float beat) {
        stem.draw();
        float sway = (float) Math.sin(time * .023f), back = flinch > .5f ? (flinch - .5f) * 2 : 0;
        GlStateManager.pushMatrix();
        GlStateManager.translate(sway * .12f, EYE_Y + .1f * (float) Math.sin(time * .031f), EYE_Z - back * .8f);
        GlStateManager.rotate(mouseX * 15, 0, 1, 0);
        GlStateManager.rotate(mouseY * 9 - 4 - back * 8, 1, 0, 0);
        GlStateManager.pushMatrix();
        GlStateManager.rotate(sway * 1.6f + time * .012f, 0, 0, 1);
        float k = 1 + .012f * (float) Math.sin(time * .065f) + .03f * beat - .16f * back;
        GlStateManager.scale(k * 1.12f, k * 1.12f, 1);
        HEAD[stage].draw();
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.translate(mouseX * .34f, -mouseY * .26f, 0);
        iris.draw();
        GlStateManager.popMatrix();
        float shut = Math.max(blink, who == null ? .62f : .16f + .06f * (float) Math.sin(time * .019f));
        for (int s = -1; s <= 1; s += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, s * 1.6f, 0);
            GlStateManager.scale(1, -s * shut * (s > 0 ? 1 : .8f), 1);
            lids.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    private static Mesh landing;

    private void landing() {
        if (who == null) {
            ledge.draw();
            return;
        }
        landing.draw();
        for (int i = 0, n = shifts; i < 4; i++, n /= 10) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(SIGN_X + .38f - i * .22f, SIGN_Y + .09f, SIGN_Z + .16f);
            DIGIT[n % 10].draw();
            GlStateManager.popMatrix();
        }
    }

    private void glows(float beat) {
        float open = 1 - blink * .8f, dim = who == null ? .4f : 1;
        Stage.glow(mouseX * .3f, EYE_Y, EYE_Z + .8f, 9, 0xFFA040, (.22f + .14f * beat) * dim);
        Stage.glow(mouseX * .5f, EYE_Y, EYE_Z + 1, 2.6f, 0xFFD070, (.34f + .2f * beat) * open * dim);
        for (int i = 1; i < BAYS; i++) for (int s = -1; s <= 1; s += 2) Stage.glow(s * (LAMP_X - .62f), LAMP_Y, NEAR - i * BAY + .2f, .85f, 0xFFC870, .26f * dim);
        // Sap on its way up the line, a slug at a time.
        float t = ((time % 96) + 96) % 96 / 36;
        if (t < 1.15f) for (int i = 0; i < 7; i++) {
            float z = FAR + (t - i * .02f) * -FAR;
            if (z > FAR && z < NEAR) for (int s = -1; s <= 1; s += 2) Stage.glow(s * .72f, .15f, z, .75f - i * .07f, 0xFF6A3A, .5f - i * .06f);
        }
        for (int i = 0; i < 4; i++) Stage.shaft(-3.6f + i * 2.3f, 13, -4 - i * 4.6f, 1.9f, 13, 9 - i, 0xBFE8B0, .075f + .03f * (float) Math.sin(time * .017f + i * 2));
        Random r = new Random(8);
        for (int i = 0; i < 90; i++) {
            float sp = .004f + r.nextFloat() * .012f, ph = r.nextFloat() * 60, x = (r.nextFloat() - .5f) * 10, y = r.nextFloat() * 11, z = NEAR - 2 - (r.nextFloat() * 20 + time * sp * .4f) % 21;
            float dx = .5f * (float) Math.sin(time * .011f + ph), dy = .4f * (float) Math.sin(time * .008f + ph * 2);
            Stage.mote(x + dx, y + dy, z, .045f, i % 5 == 0 ? 0xFFC060 : 0xD4E8A0, .5f + .45f * (float) Math.sin(time * .05f + ph));
        }
        Seedling.glows(stage, who == null ? 0 : POT_X, FLOOR, POT_Z, time, fresh);
        if (who != null) {
            who.glows(WHO_X, FLOOR, WHO_Z, -24, 1, time, 1);
            Stage.glow(SIGN_X, SIGN_Y + .24f, SIGN_Z + .3f, .7f, 0xFFB040, .22f);
        }
    }

    // ---- building it

    private static Mesh ledge;

    /** What reaches a place in the street: the lamp nearest to it, the eye, and a little green from overhead. */
    private static void bake(float x, float y, float z, float nx, float ny, float nz, float[] rgb) {
        float up = Math.max(0, Math.min(1, y / 12)), r = .27f + .05f * up, g = .38f + .14f * up, b = .37f + .08f * up;
        if (ny > .5f) {
            g += .1f;
            r += .05f;
        }
        for (int s = -1; s <= 1; s += 2) {
            float i = Math.max(0, Math.min(BAYS - 1, Math.round((NEAR - z) / BAY)));
            float dx = s * (LAMP_X - .62f) - x, dy = LAMP_Y - y, dz = NEAR - i * BAY - z, d2 = dx * dx + dy * dy + dz * dz, d = (float) Math.sqrt(d2) + .01f;
            float k = Math.max(.12f, (nx * dx + ny * dy + nz * dz) / d) * 1.5f / (1 + d2 * .22f);
            r += k;
            g += k * .82f;
            b += k * .56f;
        }
        float dy = EYE_Y - y, dz = EYE_Z + 2.5f - z, d2 = x * x + dy * dy + dz * dz, d = (float) Math.sqrt(d2) + .01f;
        float k = Math.max(.1f, (nx * -x + ny * dy + nz * dz) / d) * 3 / (1 + d2 * .018f);
        rgb[0] = Math.min(1.25f, r + k);
        rgb[1] = Math.min(1.25f, g + k * .74f);
        rgb[2] = Math.min(1.1f, b + k * .4f);
    }

    /** A flat piece on the wall at side s, z from z0 to z1. */
    private static void onWall(Mesh m, Tile t, int s, float out, float z0, float z1, float y0, float y1) {
        float x = s * (WALL - out);
        m.quad(t, -s, 0, 0, x, y1, z0, x, y1, z1, x, y0, z1, x, y0, z0);
    }

    private static void build() {
        if (street != null) return;
        final Random r = new Random(3);
        Mesh m = Mesh.room().light(new Mesh.Light() {
            @Override
            public void at(float x, float y, float z, float nx, float ny, float nz, float[] rgb) {
                bake(x, y, z, nx, ny, nz, rgb);
            }
        });
        float len = NEAR - FAR + 4, top = STOREYS * STOREY;
        m.pave(Tile.SETTS, -WALL, 0, NEAR + 4, 2 * WALL, 0, 0, 0, 0, -len, 0, 1, 0);
        m.pave(Tile.OVERGROWN, -.62f, .03f, NEAR + 4, 1.24f, 0, 0, 0, 0, -len, 0, 1, 0);
        for (int s = -1; s <= 1; s += 2) {
            m.pave(Tile.WALL, s * WALL, top, NEAR + 4, 0, 0, -len, 0, -top, 0, -s, 0, 0);
            m.box(Tile.COPPER, s * .72f - .11f - .05f, 0, FAR, .08f, .1f, len).box(Tile.COPPER, s * .72f + .08f, 0, FAR, .08f, .1f, len);
            for (int i = -1; i < BAYS; i++) bay(m, s, NEAR - i * BAY, r);
        }
        // Overhead the columns meet, and they have not left a gap you could swear was sky.
        for (int i = -1; i < BAYS; i++) {
            float z = NEAR - i * BAY;
            for (int s = -1; s <= 1; s += 2) m.dye(0xFFFFFF).limb(Tile.TRUNK, Mesh.curve(6, Mesh.p(s * 5.3f, 8.6f, z, 1), Mesh.p(s * 4.5f, 11, z, .85f), Mesh.p(s * 2.6f, 12.9f, z, .7f), Mesh.p(0, 13.6f, z, .6f)));
            for (int k = 0; k < 9; k++) {
                float x = (k - 4) * 1.35f, y = 14.1f - x * x * .125f + (k * 5 + i * 3 & 3) * .18f;
                m.dye((k + i & 1) == 0 ? 0xFFFFFF : 0xC8DCC0).box(Tile.CANOPY, x - .75f, y, z - BAY + .2f + (k & 1) * .4f, 1.5f, 1.1f, BAY - .5f);
                if ((k * 7 + i * 5 & 3) == 0) m.box(Tile.CANOPY, x - .4f, y - .45f, z - BAY * .7f, .8f, .5f, 1.1f);
            }
        }
        m.dye(0xFFFFFF).box(Tile.WALL_LEAFY, -WALL, 0, FAR - .6f, 2 * WALL, 14, .5f);
        street = m;

        windows = Mesh.room();
        veins = Mesh.room();
        for (int s = -1; s <= 1; s += 2) {
            for (int f = 1; f < STOREYS; f++) onWall(windows, Tile.PANE, s, .04f, -.8f, .8f, windowY(f), windowY(f) + 1.6f);
            onWall(windows, Tile.PANE, s, .04f, -1.1f, 1.1f, .3f, 2.1f);
            veins.dye(0xFFFFFF).box(Tile.SAPSKIN, s * .72f - .08f, .01f, -BAY / 2, .16f, .07f, BAY);
            for (int i = 0; i < 3; i++) veins.limb(Tile.FLESH, Mesh.p(s * .8f, .03f, -1 + i, .1f), Mesh.p(s * 1.6f, .03f, -.7f + i * .8f, .08f), Mesh.p(s * 2.3f, .04f, -.9f + i * .9f, .06f));
        }

        lampHead = Mesh.room();
        for (int i = 0; i < 6; i++) lampHead.push().turn(0, 0, i * 60).at(0, .16f, -.05f).turn(24, 0, 0).dye(0xFFFFFF).leaf(Tile.SOLAR, .42f, .3f, Mesh.OVAL, -24, 8).pop();
        lampHead.box(Tile.VERDIGRIS, -.17f, -.17f, -.2f, .34f, .34f, .26f).glow(true).decal(Tile.IRIS, -.23f, -.23f, .1f, .46f, .46f).glow(false);

        stare = Mesh.room().glow(true).decal(Tile.IRIS, -.62f, -.62f, 0, 1.24f, 1.24f).glow(false);

        flowers();
        foreground();
    }

    /** One bay of front, and there is only the one. They made it once and then they made it again. */
    private static void bay(Mesh m, int s, float z, Random r) {
        float mid = z - BAY / 2, in = s * WALL;
        // A column that was poured, up to the first floor, and then was not.
        m.dye(0xFFFFFF).push().at(s * 5.3f, 0, z).stem(Tile.PILLAR, 1, 2.6f).at(0, 2.5f, 0).stem(Tile.TRUNK, 1.02f, 6.4f).pop();
        m.box(Tile.COPPER, s * 5.3f - .56f, 2.4f, z - .56f, 1.12f, .16f, 1.12f);
        for (int k = 0; k < 3; k++) m.limb(Tile.BARK, Mesh.p(s * 5, 2.6f, z + .3f - k * .3f, .3f), Mesh.p(s * (4.75f - k * .06f), 1.2f, z + .5f - k * .5f, .24f), Mesh.p(s * (4.4f - k * .2f), .06f, z + .8f - k * .8f, .16f));
        m.box(Tile.CORNICE, in - (s > 0 ? .3f : 0), 2.42f, z - BAY + .5f, .3f, .34f, BAY - 1);
        m.box(Tile.SIGN, in - (s > 0 ? .2f : 0), 2.12f, mid - .9f, .2f, .36f, 1.8f);
        for (int f = 0; f < STOREYS; f++) {
            float y = windowY(f), a = f == 0 ? 1.1f : .8f, y0 = f == 0 ? .3f : y, y1 = f == 0 ? 2.1f : y + 1.6f, x = s > 0 ? in - .14f : in;
            m.box(Tile.CERAMIC, x, y0, mid - a - .14f, .14f, y1 - y0, .14f).box(Tile.CERAMIC, x, y0, mid + a, .14f, y1 - y0, .14f).box(Tile.CERAMIC, s > 0 ? in - .2f : in, y1, mid - a - .2f, .2f, .16f, 2 * a + .4f);
            if (f == 0) continue;
            float b = y - .55f, x0 = s > 0 ? in - .85f : in;
            m.box(Tile.CERAMIC, x0, b, mid - 1.25f, .85f, .14f, 2.5f).box(Tile.COPPER, s * (WALL - .85f) - .05f, b - .04f, mid - 1.28f, .1f, .22f, 2.56f);
            // Planted, watered and cut to the same height by nobody.
            m.box(Tile.FOLIAGE, s * (WALL - .7f) - .2f, b + .14f, mid - 1.15f, .4f, .42f, 2.3f);
            for (int k = 0; k < 5; k++) m.dye(k % 2 == 0 ? 0xE8604A : 0xF0B050).box(Tile.PAD, s * (WALL - .82f) - .09f, b + .4f + k % 2 * .08f, mid - 1 + k * .46f, .18f, .16f, .18f);
            for (int k = 0; k < 4; k++) {
                float vz = mid - 1.05f + k * .6f, l = .34f + (k * 3 & 3) * .16f, vx = s * (WALL - .92f);
                m.dye(k % 2 == 0 ? 0x6FA048 : 0x4E8440).quad(Tile.IVY, -s, 0, 0, vx, b + .3f, vz, vx, b + .3f, vz + .6f, vx, b + .3f - l, vz + .6f, vx, b + .3f - l, vz);
            }
            m.dye(0xFFFFFF);
        }
        // Box hedge, with a ball on it, and a lamp.
        m.box(Tile.CANOPY, s * 4.05f - .4f, 0, z - BAY + .55f, .8f, .8f, BAY - 1.1f).push().at(s * 4.05f, 1.15f, mid).ball(Tile.FOLIAGE, .46f, .46f, .46f).pop();
        m.box(Tile.CERAMIC, s * 3.45f - .1f, 0, z - BAY, .2f, .16f, BAY);
        for (int k = 0; k < 4; k++) m.dye(k % 2 == 0 ? 0x8FBF5A : 0x5E9446).push().at(s * (k == 3 ? 4.8f : .42f), .02f, z - .5f - k * .8f).tuft(k == 3 ? Tile.FERN : Tile.GRASS, k, k == 3 ? 1.1f : .55f).pop();
        m.dye(0xFFFFFF);
        m.dye(0xFFFFFF);
        // The first pair would be in your face.
        if (z > NEAR - .1f) return;
        m.dye(0xB8D0A0).limb(Tile.STEM, Mesh.curve(6, Mesh.p(s * LAMP_X, 0, z, .22f), Mesh.p(s * (LAMP_X + .06f), 2.4f, z, .17f), Mesh.p(s * (LAMP_X - .05f), 4.3f, z, .14f), Mesh.p(s * (LAMP_X - .4f), 4.75f, z, .12f), Mesh.p(s * (LAMP_X - .62f), LAMP_Y + .2f, z - .08f, .1f)));
        m.dye(0xFFFFFF).box(Tile.VERDIGRIS, s * LAMP_X - .2f, 0, z - .2f, .4f, .5f, .4f);
        for (int k = 0; k < 2; k++) m.push().at(s * LAMP_X, 2.2f + k * .7f, z).turn(0, k * 180, 0).turn(-48, 0, 0).dye(0x8FC060).leaf(Tile.LEAF, .6f, .3f, Mesh.OVAL, 40, 16).pop();
        m.dye(0xFFFFFF);
    }

    private static void flowers() {
        stem = Mesh.room().light(new Mesh.Light() {
            @Override
            public void at(float x, float y, float z, float nx, float ny, float nz, float[] rgb) {
                bake(x, y, z, nx, ny, nz, rgb);
            }
        });
        stem.limb(Tile.TRUNK, Mesh.curve(5, Mesh.p(0, -.2f, FAR + 1.2f, 2.2f), Mesh.p(.4f, 3, FAR + .5f, 1.6f), Mesh.p(0, EYE_Y, FAR + .2f, 1.3f)));
        for (int i = 0; i < 9; i++) {
            float a = (i - 4) * .36f, c = (float) Math.sin(a), d = (float) Math.cos(a);
            stem.limb(Tile.BARK, Mesh.curve(5, Mesh.p(c * .6f, 1.9f, FAR + 1.2f, .7f), Mesh.p(c * 2.2f, .7f, FAR + 1.6f + d, .5f), Mesh.p(c * 4, .12f, FAR + 2 + d * 3, .34f), Mesh.p(c * 5, .02f, FAR + 3 + d * 5, .2f)));
        }
        // Leaves you could live in, and somebody will have.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) stem.push().at(s * .4f, 1.4f + i * 1.3f, FAR + 1.4f).turn(0, 0, s * -(76 - i * 14)).turn(10, 0, 0).dye(i % 2 == 0 ? 0x6FA048 : 0x8FBF5A).leaf(Tile.LEAF, 4.4f - i * .6f, 1.9f, Mesh.OVAL, -30, 14).pop();

        for (int g = 0; g < 5; g++) {
            Mesh h = HEAD[g] = Mesh.room();
            // Panels all round, as designed. What you have grown up top is turning them back into petals.
            for (int i = 0; i < 18; i++) {
                boolean soft = i * 7 % 18 < g * 4;
                h.push().turn(0, 0, i * 20 + 10).at(0, 1.9f, -.5f).turn(-8, 0, 0).dye(soft ? 0xD84A34 : 0xD8DCCC).leaf(soft ? Tile.PETAL : Tile.LINEN, 3.7f, 1.6f, Mesh.OVAL, -18, 8);
                if (!soft) h.at(0, .1f, .07f).dye(0xFFFFFF).leaf(Tile.SOLAR, 3.2f, 1.2f, Mesh.OVAL, -16, 8);
                h.pop();
            }
            for (int i = 0; i < 18; i++) {
                boolean soft = i * 5 % 18 < g * 4;
                h.push().turn(0, 0, i * 20).at(0, 1.8f, -.2f).turn(-3, 0, 0).dye(soft ? 0xFF7A4A : 0xF4F0DC).leaf(soft ? Tile.PETAL : Tile.LINEN, 2.7f, 1.1f, Mesh.OVAL, -10, 10);
                if (!soft) h.at(0, .1f, .07f).dye(0xFFFFFF).leaf(Tile.SOLAR, 2.2f, .75f, Mesh.OVAL, -9, 10);
                h.pop();
            }
            for (int i = 0; i < 14; i++) h.push().turn(0, 0, i * 25.7f).at(0, 1.62f, -.1f).turn(8, 0, 0).dye(0xFFC060).leaf(Tile.PETAL, 1, .6f, Mesh.OVAL, 26, 12).pop();
            // The rim is in front of the lids and hides where they go.
            h.dye(0xFFFFFF);
            for (int i = 0; i < 16; i++) h.push().turn(0, 0, i * 22.5f).box(i % 2 == 0 ? Tile.COPPER : Tile.CERAMIC, -.36f, 1.5f, -.25f, .72f, .42f, .95f).pop();
        }
        iris = Mesh.room();
        iris.push().at(0, 0, .2f).glow(true).decal(Tile.IRIS, -.95f, -.95f, .02f, 1.9f, 1.9f).glow(false).pop();
        iris.dye(0x8A5030).box(Tile.SEEDS, -1.6f, -1.1f, -.3f, 3.2f, 2.2f, .45f).box(Tile.SEEDS, -1.1f, -1.6f, -.3f, 2.2f, 3.2f, .44f);
        lids = Mesh.room().dye(0xE0DCC8);
        for (int i = 0; i < 4; i++) {
            float w = .75f + .3f * i - (i == 3 ? .05f : 0);
            lids.box(Tile.CERAMIC, -w, i * .4f, .26f + i * .03f, 2 * w, .41f, .1f);
        }
        lids.dye(0xFFFFFF).box(Tile.COPPER, -1.55f, 1.54f, .24f, 3.1f, .1f, .26f);
    }

    /** The landing the lift goes from. Everyone's last look at the place before they go and see what holds it up. */
    private static void foreground() {
        ledge = Mesh.room();
        ledge.pave(Tile.PLATES, -4, FLOOR, 5, 8, 0, 0, 0, 0, -3.7f, 0, 1, 0).box(Tile.COPPER, -4, FLOOR - .3f, 1.2f, 8, .32f, .16f);
        Mesh m = landing = Mesh.room();
        m.pave(Tile.PLATES, -4, FLOOR, 5, 8, 0, 0, 0, 0, -3.7f, 0, 1, 0).box(Tile.COPPER, -4, FLOOR - .3f, 1.2f, 8, .32f, .16f);
        for (int i = 0; i < 7; i++) if (i != 5) m.box(Tile.VERDIGRIS, -3.6f + i * 1.02f - .05f, FLOOR, 1.25f, .1f, .92f, .1f);
        m.box(Tile.COPPER, -4, FLOOR + .9f, 1.22f, 5, .1f, .16f).box(Tile.VERDIGRIS, -4, FLOOR + .45f, 1.27f, 5, .06f, .06f);
        // The rail has been claimed.
        for (int i = 0; i < 9; i++) m.dye(0xFFFFFF).limb(Tile.BARK, Mesh.p(-3.8f + i * .52f, FLOOR + .84f + i % 2 * .2f, 1.18f + i % 2 * .22f, .09f), Mesh.p(-3.8f + (i + 1) * .52f, FLOOR + .84f + (i + 1) % 2 * .2f, 1.18f + (i + 1) % 2 * .22f, .09f)).push().at(-3.6f + i * .52f, FLOOR + .98f, 1.3f).turn(0, i * 70, 0).turn(-38, 0, 0).dye(i % 2 == 0 ? 0x7FB052 : 0xA6CE62).leaf(Tile.LEAF, .3f, .17f, Mesh.OVAL, 50, 18).pop();
        // The gate post, half cast and half grown, and the sign that has been keeping count.
        m.dye(0xFFFFFF).box(Tile.VERDIGRIS, 2.2f, FLOOR, 1.3f, .2f, 1.7f, .2f).box(Tile.COPPER, 2.14f, FLOOR + 1.6f, 1.24f, .32f, .12f, .32f);
        m.limb(Tile.BARK, Mesh.curve(6, Mesh.p(2.3f, FLOOR + 1.6f, 1.4f, .2f), Mesh.p(2.42f, 5.3f, 1.4f, .18f), Mesh.p(2.3f, 6.15f, 1.42f, .16f), Mesh.p(1.9f, 6.5f, 1.45f, .13f), Mesh.p(1.1f, 6.46f, 1.48f, .1f)));
        for (int s = -1; s <= 1; s += 2) m.limb(Tile.STEM, Mesh.p(SIGN_X + s * .42f, 6.5f, SIGN_Z, .04f), Mesh.p(SIGN_X + s * .42f, 6.2f, SIGN_Z + .05f, .04f));
        m.box(Tile.VERDIGRIS, SIGN_X - .56f, SIGN_Y, SIGN_Z, 1.12f, .5f, .13f).box(Tile.DARK, SIGN_X - .48f, SIGN_Y + .06f, SIGN_Z + .1f, .96f, .38f, .05f).box(Tile.COPPER, SIGN_X - .58f, SIGN_Y + .47f, SIGN_Z - .02f, 1.16f, .06f, .2f).box(Tile.DARK, SIGN_X - .38f, SIGN_Y + .53f, SIGN_Z, .76f, .2f, .17f);
        for (int i = 0; i < 5; i++) m.push().at(1.2f + i * .28f, 6.44f, 1.5f).turn(0, i * 100, 0).turn(-110, 0, 0).dye(i % 2 == 0 ? 0x7FB052 : 0x5A9040).leaf(Tile.LEAF, .3f, .17f, Mesh.OVAL, 30, 18).pop();
        m.dye(0xFFFFFF).glow(true).decal(Tile.DIGITS, SIGN_X - .3f, SIGN_Y + .545f, SIGN_Z + .19f, .6f, .16f, 0, 25, 20, 5).glow(false);
        for (int d = 0; d < 10; d++) DIGIT[d] = Mesh.room().glow(true).decal(Tile.DIGITS, -.09f, 0, 0, .18f, .3f, d % 5 * 6, d / 5 * 12, 6, 10).glow(false);
    }
}
