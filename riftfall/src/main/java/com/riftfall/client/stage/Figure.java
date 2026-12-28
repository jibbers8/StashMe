package com.riftfall.client.stage;

import com.riftfall.Riftfall;
import com.riftfall.client.weapon.Weapons;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.WeaponType;

import net.minecraft.client.renderer.GlStateManager;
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
    private static final float[][] BUILD = {{1.03f, 1}, {1.02f, 1.1f}, {1, .97f}, {1.02f, .94f}, {.94f, 1.08f}, {.95f, .98f}};
    /** How far each tool is turned to show its face, by WeaponType. */
    private static final float[] SHOWN = {48, 55, 62, 40, 50, 50, 50, 55, 50, 58, 50};
    private static ItemStack[] weapons;

    final PlayerClass cls;
    /** What they have in the other hand, which need not be their own. */
    WeaponType tool;
    /** 0 waiting, 1 fully at their business, and how long they have been at it in ticks. */
    float act, doing;
    /** 0 asleep on their feet, 1 here. */
    float awake = 1;
    /** 1 with a chair under them. */
    float sit;
    /** Where they are looking when nothing else is on, -1 to 1 across and down. */
    float lookX, lookY;
    private float turned;
    private final float[][] idle = new float[LIMBS][6], busy = new float[LIMBS][6], pose = new float[LIMBS][6];
    private float lift, sink, spin;
    private int face;

    Figure(PlayerClass cls) {
        this.cls = cls;
        tool = cls.weapon;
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
        lift = sink = spin = 0;
        float a = doing, k = ease(act);
        face = awake < .5f ? Costume.BLINK : t % 91 < 4 || t % 233 < 3 ? Costume.BLINK : look > .55f ? Costume.ASIDE : Costume.AWAKE;
        // Weight on one leg, then the other.
        for (int i = 0; i < 2; i++) {
            float[][] p = i == 0 ? idle : busy;
            set(p[LEG_R], 0, .1f, .05f);
            set(p[LEG_L], 0, -.1f, -.05f);
            set(p[HEAD], .04f + breath * .02f + lookY * .22f, look * .3f - lookX * .7f, slow * .03f);
            set(p[ARM_R], -.12f, 0, .08f + breath * .025f);
            set(p[ARM_L], -.06f, 0, -.08f - breath * .025f);
        }
        if (awake < .5f) idle[HEAD][0] = .38f + breath * .05f;
        boolean pleased = false;
        switch (cls) {
            case VANGUARD: {
                // Stands the way you stand on a moving tram. There is no tram.
                float ride = sin(t * .09f) * .035f + sin(t * .23f) * .012f;
                for (int i = 0; i < 2; i++) {
                    float[][] p = i == 0 ? idle : busy;
                    set(p[LEG_R], ride * .6f, .22f, .13f);
                    set(p[LEG_L], -ride * .6f, -.22f, -.13f);
                    p[BODY][2] = ride;
                    p[HEAD][2] = -ride * 1.4f;
                }
                set(idle[ARM_L], .5f, 0, .32f);
                set(idle[ARM_R], -.2f, 0, .16f);
                // Tears one off, looks at it, and holds it out to you. It is valid.
                float down = ease(a / 8), tear = ease((a - 11) / 3) * (1 - ease((a - 15) / 5)), give = ease((a - 17) / 8);
                set(busy[ARM_L], -.75f * down - .75f * give - .3f * tear, .75f * down - .72f * give, -.05f - .1f * tear);
                set(busy[ARM_R], -.2f, 0, .16f);
                set(busy[HEAD], .42f * down * (1 - give) + .06f * give, .12f * give, .1f * give);
                pleased = give > .7f;
                break;
            }
            case BERSERKER: {
                set(idle[ARM_R], -.35f, 0, .26f + breath * .03f);
                set(idle[ARM_L], -.12f + .03f * slow, 0, -.16f);
                idle[HEAD][2] -= .05f;
                // The arm wants to show her something. It is the same thing every spring.
                float raise = ease(a / 14), settle = ease((a - 30) / 14);
                for (int i = 0; i < 2; i++) {
                    float[][] p = i == 0 ? idle : busy;
                    p[LEG_R][2] = .13f;
                    p[LEG_L][2] = -.13f;
                }
                set(busy[ARM_R], -.3f, 0, .3f);
                set(busy[ARM_L], -1.32f * raise + .1f * settle, -.22f * raise, -.12f - .08f * sin(a * .07f) * settle);
                set(busy[HEAD], .14f * raise, -.55f * raise * (1 - .5f * settle), .16f * settle);
                sink = .3f * raise;
                pleased = a > 34;
                break;
            }
            case RANGER: {
                set(idle[ARM_R], -.25f, 0, .12f);
                set(idle[ARM_L], -.35f, 0, -.3f);
                idle[HEAD][0] -= .08f;
                // Breathes on whatever it is that you are behind, and wipes it.
                float lean = ease(a / 8), wipe = ease((a - 17) / 14), done = ease((a - 36) / 8);
                set(busy[ARM_L], -1.5f * lean + .75f * done, (.55f - 1.15f * wipe) * lean * (1 - done), -.1f + .25f * sin(wipe * 3.14f));
                set(busy[ARM_R], -.2f, 0, .16f);
                set(busy[HEAD], .16f * lean - .2f * done, (-.2f + .35f * wipe) * lean * (1 - done), .1f * done);
                set(busy[BODY], .13f * lean * (1 - done), 0, 0);
                pleased = done > .4f;
                break;
            }
            case SHADE: {
                set(idle[ARM_R], -.55f, -.3f, .06f);
                set(idle[ARM_L], -.7f, .45f, -.04f);
                idle[HEAD][2] = -.09f;
                set(idle[LEG_L], .05f, -.25f, -.02f);
                // Look at the light. And over here. Good.
                float up = ease(a / 9) * (1 - ease((a - 62) / 8)), side = sin((a - 12) * .12f) * ease((a - 12) / 6);
                set(busy[ARM_L], -.7f * (1 - up) - 1.42f * up, .45f * (1 - up) + (.05f - .3f * side) * up, 0);
                set(busy[ARM_R], -.55f, -.3f, .06f);
                set(busy[HEAD], .1f * up + .1f * (float) Math.max(0, Math.sin((a - 66) * .4f)) * ease((a - 66) / 3), -.12f * side, -.16f * up);
                pleased = a > 68;
                break;
            }
            case PYROMANCER: {
                set(idle[ARM_R], -.35f, 0, .14f);
                set(idle[ARM_L], -.2f, 0, -.2f - breath * .03f);
                idle[HEAD][2] = .06f * sin(t * .037f);
                // Waves. So do they.
                float up = ease(a / 9);
                set(busy[ARM_R], -.3f, 0, .16f);
                set(busy[ARM_L], -2.5f * up, 0, .5f * up + .28f * up * sin(a * .33f) * (1 - ease((a - 54) / 10)));
                set(busy[HEAD], -.16f * up, 0, -.08f * up);
                pleased = a > 12;
                break;
            }
            default: {
                set(idle[ARM_R], -.2f, 0, .16f);
                // One hand in a pocket. Current has to have somewhere to go.
                set(idle[ARM_L], .16f, 0, .1f);
                idle[HEAD][2] = .1f + .03f * slow;
                set(idle[LEG_R], .04f, .18f, .1f);
                // A dead bulb. Shakes it, holds it up, and it is not dead any more.
                float up = ease(a / 8), shake = a > 8 && a < 20 ? sin(a * 1.6f) * .12f : 0, high = ease((a - 20) / 7);
                set(busy[ARM_L], -1.25f * up - 1.15f * high + shake, .3f * up * (1 - high), -.05f + shake + .5f * high);
                set(busy[ARM_R], -.2f, 0, .16f);
                set(busy[HEAD], .2f * up * (1 - high) - .28f * high, -.3f * up, .1f);
                pleased = a > 27;
            }
        }
        if (pleased && k > .6f) face = Costume.PLEASED;
        for (int i = 0; i < LIMBS; i++) for (int j = 0; j < 6; j++) pose[i][j] = idle[i][j] + (busy[i][j] - idle[i][j]) * k;
        if (sit > 0) {
            // All the way back into it, with their legs out in front.
            for (int i = LEG_R; i <= LEG_L; i++) {
                pose[i][0] = -1.45f;
                pose[i][1] = i == LEG_R ? .22f : -.22f;
                pose[i][2] = 0;
            }
            for (int i = 0; i < LIMBS; i++) pose[i][4] += 4.5f;
        }
        // Bending at the knee is not something these people can do, so the legs spread instead.
        float drop = (sink - lift) * k;
        for (int i = 0; i < LEG_R; i++) pose[i][4] += drop + (i == HEAD ? -breath * .12f : i == BODY ? 0 : -breath * .08f);
        pose[LEG_R][4] += drop;
        pose[LEG_L][4] += drop;
        pose[LEG_R][2] += Math.max(0, drop) * .09f;
        pose[LEG_L][2] -= Math.max(0, drop) * .09f;
        // The arms and head ride on the shoulders when the back bends, and it all turns about the hips.
        float lean = pose[BODY][0], roll = pose[BODY][2];
        if (lean != 0 || roll != 0) for (int i = 0; i < LEG_R; i++) {
            float up = 12 - Costume.PIVOT[i][1];
            pose[i][5] -= (float) Math.sin(lean) * up;
            pose[i][3] += (float) Math.sin(roll) * up;
            pose[i][4] += (2 - (float) Math.cos(lean) - (float) Math.cos(roll)) * up + (float) Math.sin(roll) * Costume.PIVOT[i][0];
        }
    }

    private static ItemStack weapon(WeaponType t) {
        if (weapons == null) {
            weapons = new ItemStack[WeaponType.values().length];
            for (WeaponType x : WeaponType.values()) weapons[x.ordinal()] = new ItemStack(Riftfall.WEAPONS.get(x));
        }
        return weapons[t.ordinal()];
    }

    /** Feet at the point, facing the camera at yaw 0. y is up and a block is one unit. */
    void draw(float x, float y, float z, float yaw, float scale, float time, boolean armed) {
        pose(time * (.35f + .65f * awake));
        float k = ease(act);
        float[] build = BUILD[cls.ordinal()];
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(yaw + spin * k, 0, 1, 0);
        float s = scale / 16;
        GlStateManager.scale(s * build[1], -s * build[0], -s * build[1]);
        GlStateManager.translate(0, -24.05f, 0);
        turned = spin * k;
        Costume.of(cls).draw(pose, face, time, Math.min(1, act * (1 - act) * 4) * .5f, act);
        if (act > 0) inHand(k);
        if (armed) weapon();
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
        Stage.bind();
    }

    /** The ordinary hand, so whatever a weapon looks like in the run it looks like here. */
    private void weapon() {
        GlStateManager.pushMatrix();
        Costume.enter(pose[ARM_R]);
        GlStateManager.scale(16, 16, 16);
        // In the fist, forward and up, and turned to show its face: held straight ahead, half of them are a line.
        GlStateManager.translate(-.0625f, .5625f, 0);
        GlStateManager.rotate(SHOWN[tool.ordinal()] * (1 - .6f * ease(act)), 0, 1, 0);
        GlStateManager.rotate(-125, 1, 0, 0);
        Stage.lit(true);
        Weapons.draw(weapon(tool), 1);
        GlStateManager.popMatrix();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableCull();
        Stage.lit(true);
        Stage.bind();
    }

    // ---- what the left hand has in it

    private static final Mesh TICKET = Mesh.model(), PETALS = Mesh.model(), BLADE = Mesh.model(), TORCH = Mesh.model(), BULB = Mesh.model(), LIT = Mesh.model();

    private static void build() {
        if (!TICKET.isEmpty()) return;
        TICKET.dye(0xFFFFFF).decal(Tile.TICKET, -2.2f, -2, 0, 4.4f, 4.4f, 0, 0, 16, 16);
        for (int i = 0; i < 7; i++) PETALS.push().turn(0, i * 51.4f, 0).at(0, 0, .5f).turn(i % 2 == 0 ? -62 : -46, 0, 0).dye(i % 2 == 0 ? 0xFF4A34 : 0xFF7A5A).leaf(Tile.PETAL, i % 2 == 0 ? 5.4f : 4, 3.2f, Mesh.OVAL, 34, 20).pop();
        PETALS.glow(true).dye(0xFFC24A).box(Tile.WHITE, -.8f, -2, -.8f, 1.6f, 2, 1.6f).glow(false);
        BLADE.dye(0x3A3A34).box(Tile.RUBBER, -.7f, -2, -.7f, 1.4f, 4, 1.4f).dye(0xC8CCC4).box(Tile.PLATED, -.5f, -4, -.5f, 1, 2.2f, 1).box(Tile.PLATED, -4.4f, -5, -.7f, 8.8f, 1.2f, 1.4f).dye(0x23282A).box(Tile.RUBBER, -4.8f, -6, -.3f, 9.6f, 1.1f, .6f);
        TORCH.dye(0xC8CCC4).box(Tile.PLATED, -.6f, -.6f, -3, 1.2f, 1.2f, 5).glow(true).dye(0xFFFBE4).box(Tile.WHITE, -.5f, -.5f, -3.3f, 1, 1, .4f).glow(false);
        BULB.dye(0xFFFFFF).box(Tile.COPPER, -.8f, -1.6f, -.8f, 1.6f, 1.8f, 1.6f).dye(0x8FA8A4).push().at(0, -3.6f, 0).ball(Tile.GLASS, 1.9f, 2.1f, 1.9f).pop();
        LIT.dye(0xFFFFFF).box(Tile.COPPER, -.8f, -1.6f, -.8f, 1.6f, 1.8f, 1.6f).glow(true).dye(0xFFF2B4).push().at(0, -3.6f, 0).ball(Tile.WHITE, 1.9f, 2.1f, 1.9f).pop().glow(false);
    }

    private boolean bulb() {
        return doing > 27 && (doing > 34 || (int) doing % 3 != 0);
    }

    private void inHand(float k) {
        build();
        float a = doing;
        GlStateManager.pushMatrix();
        Costume.enter(pose[ARM_L]);
        GlStateManager.translate(1, 10.4f, 0);
        switch (cls) {
            case VANGUARD:
                if (a > 14) {
                    GlStateManager.translate(-.4f, 1.6f, -1);
                    GlStateManager.rotate(90, 1, 0, 0);
                    GlStateManager.rotate(8 * sin(a * .12f), 0, 0, 1);
                    TICKET.draw();
                }
                break;
            case BERSERKER: {
                float open = ease((a - 18) / 10) * k;
                if (open > .02f) {
                    GlStateManager.translate(.2f, 2.2f, -.6f);
                    GlStateManager.rotate(172, 1, 0, 0);
                    GlStateManager.scale(open, open * (.7f + .3f * open), open);
                    PETALS.draw();
                }
                break;
            }
            case RANGER:
                GlStateManager.translate(0, .6f, -1.4f);
                GlStateManager.rotate(180, 1, 0, 0);
                GlStateManager.scale(k, k, k);
                BLADE.draw();
                break;
            case SHADE:
                GlStateManager.translate(0, .8f, 0);
                GlStateManager.rotate(90, 1, 0, 0);
                GlStateManager.scale(k, k, k);
                TORCH.draw();
                break;
            case STORMCALLER:
                GlStateManager.translate(0, 1, -.8f);
                GlStateManager.rotate(180, 1, 0, 0);
                GlStateManager.scale(k, k, k);
                (bulb() ? LIT : BULB).draw();
                break;
            default:
        }
        GlStateManager.popMatrix();
    }

    // ---- light

    private final float[] at = new float[3];

    /** A place on a limb, in the scene, with the same arguments as draw. */
    private void find(int limb, float lx, float ly, float lz, float x, float y, float z, float yaw, float scale) {
        float[] p = pose[limb], b = BUILD[cls.ordinal()];
        double c = Math.cos(p[0]), s = Math.sin(p[0]), py = ly * c - lz * s, pz = ly * s + lz * c, px = lx;
        c = Math.cos(p[1]);
        s = Math.sin(p[1]);
        double qx = px * c + pz * s, qz = pz * c - px * s;
        c = Math.cos(p[2]);
        s = Math.sin(p[2]);
        double rx = qx * c - py * s + p[3], ry = qx * s + py * c + p[4], rz = qz + p[5];
        float k = scale / 16;
        rx *= k * b[1];
        ry = (24.05 - ry) * k * b[0];
        rz *= -k * b[1];
        double r = Math.toRadians(yaw + turned);
        at[0] = x + (float) (rx * Math.cos(r) + rz * Math.sin(r));
        at[1] = y + (float) ry;
        at[2] = z + (float) (rz * Math.cos(r) - rx * Math.sin(r));
    }

    /** Light the figure gives off. Call between Stage.glowing(true) and (false), with the same arguments as draw. */
    void glows(float x, float y, float z, float yaw, float scale, float time, float bright) {
        float u = scale / 16, k = ease(act), beat = Stage.beat(time);
        for (Costume.Lamp l : Costume.of(cls).lamps) {
            find(l.limb, l.x, l.y, l.z, x, y, z, yaw, scale);
            Stage.glow(at[0], at[1], at[2], l.size * u, l.rgb, bright * ((1 - l.beat) * .34f + l.beat * (.14f + .5f * beat)));
        }
        if (k < .01f) return;
        float a = doing;
        if (cls == PlayerClass.RANGER) {
            // A round of breath, and the stripe that comes out of it.
            float on = ease((a - 7) / 7) * (1 - ease((a - 24) / 6)) * k;
            find(HEAD, 0, -3, -9, x, y, z, yaw, scale);
            float wipe = ease((a - 17) / 14);
            Stage.sprite(Tile.FOG, at[0] + .16f * wipe, at[1], at[2], .85f * (1 - .5f * wipe), .75f, 0, 0xDDEFF0, .8f * on);
            float gleam = ease((a - 28) / 4) * (1 - ease((a - 36) / 12)) * k;
            Stage.sprite(Tile.BEAM, at[0], at[1], at[2], .16f, .9f, 28, 0xFFFFFF, .75f * gleam);
            Stage.sprite(Tile.BEAM, at[0] + .14f, at[1], at[2], .06f, .9f, 28, 0xFFFFFF, .75f * gleam);
        } else if (cls == PlayerClass.SHADE) {
            find(ARM_L, 1, 15, 0, x, y, z, yaw, scale);
            float side = sin((a - 12) * .12f), flare = k * (1 - ease((a - 60) / 6)) * (.75f + .25f * (1 - Math.abs(side)));
            Stage.glow(at[0], at[1], at[2], .75f, 0xFFF6D8, .8f * flare);
            Stage.glow(at[0], at[1], at[2], .2f, 0xFFFFFF, flare);
            Stage.sprite(Tile.BEAM, at[0], at[1], at[2], .05f, 2.4f * flare, 90, 0xFFF6D8, .5f * flare);
        } else if (cls == PlayerClass.STORMCALLER && bulb()) {
            find(ARM_L, 1, 14.6f, -.8f, x, y, z, yaw, scale);
            Stage.glow(at[0], at[1], at[2], 1.1f, 0xFFE08A, .62f * k);
            Stage.glow(at[0], at[1], at[2], .3f, 0xFFF8D8, .8f * k);
        } else if (cls == PlayerClass.BERSERKER) {
            find(ARM_L, 1, 13, -.6f, x, y, z, yaw, scale);
            Stage.glow(at[0], at[1], at[2], .6f, 0xFF8A4A, .3f * k * ease((a - 18) / 10));
        }
    }
}
