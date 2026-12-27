package com.riftfall.client.stage;

import com.riftfall.Riftfall;
import com.riftfall.core.PlayerClass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;

import static com.riftfall.client.stage.Costume.ARM_L;
import static com.riftfall.client.stage.Costume.ARM_R;
import static com.riftfall.client.stage.Costume.BODY;
import static com.riftfall.client.stage.Costume.HEAD;
import static com.riftfall.client.stage.Costume.LEG_L;
import static com.riftfall.client.stage.Costume.LEG_R;
import static com.riftfall.client.stage.Costume.LIMBS;

/** One of the six, standing about. Each has a way of waiting and one thing they do when they notice you. */
final class Figure {
    /** Height, then width, against the plain model. */
    private static final float[][] BUILD = {{1.02f, 1}, {1.03f, 1.12f}, {1, .97f}, {1.05f, .92f}, {.93f, 1.12f}, {.93f, .98f}};
    private static final Mesh BIRD = new Mesh(2, false), ROPE = new Mesh(2, false), WING = new Mesh(2, false);
    private static final float[] SHOWN = {48, 55, 62, 40, 50, 50};
    private static ItemStack[] weapons;

    final PlayerClass cls;
    /** 0 waiting, 1 fully at their business, and how long they have been at it in ticks. */
    float act, doing;
    /** 0 lost in the dark, 1 here. Locked figures stand still. */
    float awake = 1;
    private float turned;
    private final float[][] idle = new float[LIMBS][6], busy = new float[LIMBS][6], pose = new float[LIMBS][6];
    private float lift, sink, spin, pull, bird;

    Figure(PlayerClass cls) {
        this.cls = cls;
    }

    /** dt in ticks. */
    void tick(float dt, boolean noticed) {
        act += (noticed ? 1 : -1) * dt / 7;
        act = Math.max(0, Math.min(1, act));
        doing = noticed ? doing + dt : act > 0 ? doing + dt : 0;
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static float sin(float t) {
        return (float) Math.sin(t);
    }

    private static void rest(float[][] p) {
        for (int i = 0; i < LIMBS; i++) {
            p[i][0] = p[i][1] = p[i][2] = 0;
            System.arraycopy(Costume.PIVOT[i], 0, p[i], 3, 3);
        }
    }

    private static void set(float[] limb, float x, float y, float z) {
        limb[0] = x;
        limb[1] = y;
        limb[2] = z;
    }

    private void pose(float time) {
        float t = time + cls.ordinal() * 37, breath = sin(t * .075f), slow = sin(t * .021f), look = sin(t * .013f + 1) * sin(t * .031f);
        rest(idle);
        rest(busy);
        lift = sink = spin = pull = bird = 0;
        float a = doing, k = ease(act);
        // Weight on one leg, then the other.
        for (int i = 0; i < 2; i++) {
            float[][] p = i == 0 ? idle : busy;
            set(p[LEG_R], 0, .1f, .05f);
            set(p[LEG_L], 0, -.1f, -.05f);
            set(p[HEAD], .04f + breath * .02f, look * .3f, slow * .03f);
            set(p[ARM_R], -.12f, 0, .08f + breath * .025f);
            set(p[ARM_L], -.06f, 0, -.08f - breath * .025f);
        }
        switch (cls) {
            case VANGUARD: {
                set(idle[ARM_L], .5f, 0, .32f);
                set(idle[ARM_R], -.2f, 0, .12f);
                // Presents arms, holds it a moment too long, and stands easy.
                float up = ease(a / 9) * (1 - ease((a - 46) / 12));
                set(busy[ARM_R], -.2f - 1.35f * up, -.42f * up, .12f);
                set(busy[ARM_L], .5f, 0, .32f);
                set(busy[HEAD], -.12f * up, 0, 0);
                lift = .6f * up;
                break;
            }
            case BERSERKER: {
                set(idle[ARM_R], -.35f, 0, .26f + breath * .03f);
                set(idle[ARM_L], -.3f, .3f, -.5f);
                idle[LEG_R][2] = .12f;
                idle[LEG_L][2] = -.12f;
                // Takes the weight of it, twice, the way you would before starting a day's work.
                float heft = ease(a / 7), bounce = Math.abs(sin(a * .16f)) * heft;
                set(busy[ARM_R], -1.05f * heft - .35f * bounce - .2f, -.55f * heft, .1f);
                set(busy[ARM_L], -1.2f * heft - .3f * bounce, .75f * heft, .1f);
                set(busy[BODY], .06f * bounce, 0, 0);
                set(busy[HEAD], .16f * heft, -.1f, .1f * sin(a * .08f));
                busy[LEG_R][2] = .16f;
                busy[LEG_L][2] = -.16f;
                sink = .5f * bounce;
                break;
            }
            case RANGER: {
                set(idle[ARM_R], -.2f, 0, .1f);
                set(idle[ARM_L], -.45f, .3f, .1f);
                idle[HEAD][0] -= .08f;
                // Holds the arm out. Something has been waiting for that.
                float out = ease(a / 8), landed = ease((a - 14) / 5);
                float give = landed * (1 - ease((a - 19) / 8));
                set(busy[ARM_L], -1.42f * out + .16f * give, -.35f * out, 0);
                set(busy[ARM_R], -.15f, 0, .12f);
                set(busy[HEAD], .12f * landed - .22f * out * (1 - landed), -.62f * out, .08f * landed * sin(a * .05f));
                bird = a;
                break;
            }
            case SHADE: {
                set(idle[ARM_R], -.5f, -.35f, .06f);
                set(idle[ARM_L], -.5f, .35f, -.06f);
                idle[HEAD][0] = .3f + breath * .02f;
                // Would rather you did not see this.
                float away = ease(a / 14);
                spin = 148 * away;
                set(busy[HEAD], .42f, -.25f * (1 - ease((a - 40) / 20)), 0);
                set(busy[ARM_R], -.75f, -.5f, .05f);
                set(busy[ARM_L], -1.1f - .35f * ease((a - 16) / 12) * (1 - ease((a - 60) / 14)), .65f, .05f);
                break;
            }
            case PYROMANCER: {
                set(idle[ARM_R], -.35f, 0, .12f);
                set(idle[ARM_L], -.25f, .25f, -.1f);
                idle[HEAD][0] += .05f;
                // Brings the wick up close, licks two fingers, pinches it straight.
                float near = ease(a / 9), pinch = ease((a - 12) / 6);
                set(busy[ARM_R], -.35f - .5f * near, .12f * near, .3f * near + .1f);
                set(busy[ARM_L], -1.15f * near - .25f * pinch + .05f * sin(a * .5f) * pinch, .95f * near, .1f);
                set(busy[HEAD], .16f * near, .32f * near, -.06f * near);
                set(busy[BODY], .05f * near, 0, 0);
                break;
            }
            default: {
                set(idle[ARM_R], -.2f, 0, .1f);
                set(idle[ARM_L], -.3f, .1f, -.12f);
                idle[HEAD][2] = .1f + .03f * slow;
                // Handstroke and backstroke, counting.
                float reach = ease(a / 8), c = a < 10 ? 0 : (a - 10) * .13f;
                pull = .5f - .5f * (float) Math.cos(c);
                float arms = -2.75f + 1.85f * pull;
                set(busy[ARM_R], arms * reach, -.28f, 0);
                set(busy[ARM_L], arms * reach, .28f, 0);
                set(busy[HEAD], (-.34f + .5f * pull) * reach, 0, 0);
                set(busy[BODY], .1f * pull * reach, 0, 0);
                sink = 1.1f * pull * reach;
                lift = .5f * (1 - pull) * reach;
            }
        }
        for (int i = 0; i < LIMBS; i++) for (int j = 0; j < 6; j++) pose[i][j] = idle[i][j] + (busy[i][j] - idle[i][j]) * k;
        // Bending at the knee is not something these people can do, so the legs spread instead.
        float drop = (sink - lift) * k;
        for (int i = 0; i < LEG_R; i++) pose[i][4] += drop + (i == HEAD ? -breath * .12f : i == BODY ? 0 : -breath * .08f);
        pose[LEG_R][4] += drop;
        pose[LEG_L][4] += drop;
        pose[LEG_R][2] += Math.max(0, drop) * .09f;
        pose[LEG_L][2] -= Math.max(0, drop) * .09f;
        // The arms and head ride on the shoulders when the back bends.
        float lean = pose[BODY][0];
        if (lean != 0) for (int i = 0; i < LEG_R; i++) {
            float up = 12 - Costume.PIVOT[i][1];
            pose[i][5] -= (float) Math.sin(lean) * up;
            pose[i][4] += (1 - (float) Math.cos(lean)) * up;
        }
    }

    private static ItemStack weapon(PlayerClass c) {
        if (weapons == null) {
            weapons = new ItemStack[PlayerClass.values().length];
            for (PlayerClass x : PlayerClass.values()) weapons[x.ordinal()] = new ItemStack(Riftfall.WEAPONS.get(x.weapon));
        }
        return weapons[c.ordinal()];
    }

    /** Feet at the point, facing the camera at yaw 0. y is up and a block is one unit. */
    void draw(float x, float y, float z, float yaw, float scale, float time, boolean armed) {
        pose(time * awake);
        float k = ease(act);
        float[] build = BUILD[cls.ordinal()];
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(yaw + spin * k, 0, 1, 0);
        float s = scale / 16;
        GlStateManager.scale(s * build[1], -s * build[0], -s * build[1]);
        GlStateManager.translate(0, -24.05f, 0);
        turned = spin * k;
        Costume c = Costume.of(cls);
        c.draw(pose, true, time, Math.min(1, act * (1 - act) * 4) * .5f);
        extras(time, k);
        if (armed) weapon();
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
        Stage.bind();
    }

    /** The ordinary hand, so whatever a weapon looks like in the run it looks like here. */
    private void weapon() {
        // The ringer has both hands full while she rings.
        if (cls == PlayerClass.STORMCALLER && act > .3f) return;
        GlStateManager.pushMatrix();
        Costume.enter(pose[ARM_R]);
        GlStateManager.scale(16, 16, 16);
        // Turned to show its face: held straight ahead, half of them are a line.
        GlStateManager.translate(-.0625f, .5625f, 0);
        GlStateManager.rotate(SHOWN[cls.ordinal()] * (1 - .6f * ease(act)), 0, 1, 0);
        GlStateManager.translate(.0625f, -.5625f, 0);
        GlStateManager.translate(-.0625f, .4375f, .0625f);
        Minecraft.getMinecraft().getRenderItem().renderItem(weapon(cls), ItemCameraTransforms.TransformType.THIRD_PERSON);
        GlStateManager.popMatrix();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableCull();
        Stage.lit(true);
    }

    private void extras(float time, float k) {
        if (cls == PlayerClass.RANGER && bird > 0 && act > 0) bird(time, k);
        if (cls == PlayerClass.STORMCALLER && act > 0) {
            if (ROPE.isEmpty()) {
                ROPE.dye(0xFFFFFF).box(Tile.ROPE, -.45f, -60, -.45f, .9f, 60, .9f).box(Tile.SALLY, -1.1f, -5, -1.1f, 2.2f, 14, 2.2f).box(Tile.ROPE, -.45f, 9, -.45f, .9f, 9, .9f);
            }
            GlStateManager.pushMatrix();
            // Falls from the ceiling, then goes up and down with the hands.
            GlStateManager.translate(0, -7.2f + 12.5f * pull * k - 70 * (1 - ease(doing / 7)) - 70 * (1 - k), -5.4f - 4.2f * sin(pull * 3.14f));
            ROPE.draw();
            GlStateManager.popMatrix();
        }
    }

    private void bird(float time, float k) {
        if (BIRD.isEmpty()) {
            Costume.pigeon(BIRD, 0x98A2B0, false);
            WING.dye(0x707B8B).box(Tile.PLUME, 0, -.2f, -1.6f, 4.6f, .5f, 4).dye(0x3C434D).box(Tile.PLUME, 4.4f, -.15f, -1, 2.6f, .4f, 3.6f);
        }
        // Comes in high from the side, brakes, lands. Leaves the way it came.
        float in = ease((bird - 2) / 13), off = 1 - k;
        float far = Math.max(1 - in, off);
        float[] arm = pose[ARM_L];
        float reach = 8.4f, ax = arm[3] + 1.2f + sin(-arm[1]) * reach * 0, ay = arm[4] - (float) -Math.cos(arm[0]) * reach, az = arm[5] + (float) Math.sin(arm[0]) * reach;
        ax += (float) Math.sin(-arm[1]) * (float) Math.sin(arm[0]) * -reach * .9f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(ax + far * 26, ay - 2.4f - far * 20 - 5 * (float) Math.sin(far * Math.PI), az - far * 6);
        GlStateManager.rotate(-68 + 40 * far, 0, 1, 0);
        float flap = Math.max(far > .02f ? 1 : 0, 1 - ease((bird - 17) / 5));
        GlStateManager.rotate(-34 * Math.min(1, far * 5), 1, 0, 0);
        float nod = flap > .1f ? 0 : Math.max(0, sin(time * .22f)) * 5;
        GlStateManager.rotate(nod, 1, 0, 0);
        BIRD.draw();
        for (int s = -1; s <= 1; s += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(s * 1.5f, -5, .2f);
            GlStateManager.scale(s, 1, 1);
            float beat = sin(time * 1.5f) * 58 * flap;
            GlStateManager.rotate(flap > .1f ? -beat : 78, 0, 0, 1);
            GlStateManager.rotate(flap > .1f ? 0 : 14, 0, 1, 0);
            WING.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    /** Candle flames the figure carries. Call between Stage.glowing(true) and (false), with the same arguments as draw. */
    void flames(float x, float y, float z, float yaw, float scale, float time, float bright) {
        Costume c = Costume.of(cls);
        double r = Math.toRadians(yaw + turned);
        float[] build = BUILD[cls.ordinal()];
        float s = scale / 16;
        for (int i = 0; i < c.wicks.size(); i++) {
            Costume.Wick w = c.wicks.get(i);
            float[] p = pose[w.limb];
            // Heads only nod and tilt a little, so small angles will do.
            float wx = p[3] + w.x - w.y * sin(p[2]) + w.z * sin(p[1]), wy = p[4] + w.y - w.z * sin(p[0]) + w.x * sin(p[2]), wz = p[5] + w.z + w.y * sin(p[0]) - w.x * sin(p[1]);
            float lx = wx * s * build[1], ly = (24.05f - wy) * s * build[0], lz = -wz * s * build[1];
            float gx = x + (float) (lx * Math.cos(r) + lz * Math.sin(r)), gz = z + (float) (lz * Math.cos(r) - lx * Math.sin(r));
            Stage.flame(gx, y + ly, gz, w.size * s, time, w.seed, bright);
            Stage.glow(gx, y + ly + w.size * s * .4f, gz, w.size * s * 3.4f, 0xF7A63C, bright * (.34f + .05f * sin(time * .8f)));
        }
    }

    float[][] pose() {
        return pose;
    }
}
