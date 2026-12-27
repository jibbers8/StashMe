package com.riftfall.client.render;

import com.riftfall.client.Draw;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

/**
 * Bosses and the cracked bell, built from boxes on a 256x256 sheet of 64x64 material tiles. Feet stand at y = 24,
 * up is negative, the front faces -z and the right arm is on the -x side.
 */
abstract class BossModel extends ModelBase {
    // Every sheet fills the tiles, left to right and top to bottom, with its own materials. See tools/riftart/bosses.py.
    static final float PI = (float) Math.PI, RAD = PI / 180;

    BossModel() {
        textureWidth = 256;
        textureHeight = 256;
    }

    final ModelRenderer part(ModelRenderer parent, float x, float y, float z) {
        ModelRenderer r = new ModelRenderer(this, 0, 0);
        r.setRotationPoint(x, y, z);
        if (parent != null) parent.addChild(r);
        return r;
    }

    static void box(ModelRenderer r, int tile, float x, float y, float z, float w, float h, float d) {
        r.cubeList.add(new CastBox(r, tile, x, y, z, w, h, d));
    }

    /** The one painted box of each sheet: 10x10x10, on an ordinary unwrap in the corner of tile 8. */
    static void painted(ModelRenderer r, float x, float y, float z) {
        r.setTextureOffset(0, 128).addBox(x, y, z, 10, 10, 10);
    }

    /** A box centred on its own pivot, turned by fixed angles. */
    final ModelRenderer chunk(ModelRenderer parent, int tile, float x, float y, float z, float w, float h, float d, float rx, float ry, float rz) {
        ModelRenderer r = part(parent, x, y, z);
        box(r, tile, -w / 2, -h / 2, -d / 2, w, h, d);
        turn(r, rx, ry, rz);
        return r;
    }

    /**
     * Pieces standing in a ring, each hinged at its top edge. Piece 0 is at the front. A negative tilt stands the
     * lower edge out. Uneven gives every piece a slightly different set. Pieces before first are left out.
     */
    final ModelRenderer[] ring(ModelRenderer parent, int tile, int first, int n, float rx, float rz, float y, float w, float h, float d, float tilt, float uneven) {
        ModelRenderer[] all = new ModelRenderer[n];
        for (int i = first; i < n; i++) {
            float a = i * 2 * PI / n, j = uneven * (i * 7 % 5 - 2) / 2;
            all[i] = part(parent, -MathHelper.sin(a) * rx, y + j * 3, -MathHelper.cos(a) * rz);
            box(all[i], tile, -w / 2, 0, -d / 2, w, h, d);
            turn(all[i], tilt + j * .5f, a, j * .5f);
        }
        return all;
    }

    static void turn(ModelRenderer r, float x, float y, float z) {
        r.rotateAngleX = x;
        r.rotateAngleY = y;
        r.rotateAngleZ = z;
    }

    static float pose(float idle, float raised, float struck, Anim a, float blow) {
        return Anim.pose(idle, raised, struck, a.windup, blow);
    }

    static float health(Entity e) {
        EntityLivingBase l = (EntityLivingBase) e;
        return Math.max(0, Math.min(1, l.getHealth() / Math.max(1, l.getMaxHealth())));
    }

    static void glowOn() {
        Draw.fullLight();
        GlStateManager.disableLighting();
    }

    static void glowOff() {
        GlStateManager.enableLighting();
        Draw.restoreLight();
    }

    /** The Sexton: a tall stooped man in cut turf, with a handbell where his head should be. */
    static final class Gravewarden extends BossModel {
        private static final int TURF = 0, EARTH = 1, WOOD = 2, ROPE = 3, BRASS = 4, BELL = 6, IRON = 11, FLAPS = 6;
        private final ModelRenderer body, torso, chest, neck, head, clapper, armR, foreR, armL, foreL, spade, legR, shinR, legL, shinL, tail;
        private final ModelRenderer[] flaps = new ModelRenderer[FLAPS], hems = new ModelRenderer[FLAPS];

        Gravewarden() {
            body = part(null, 0, -4, 4);
            box(body, EARTH, -4, -3, -2.5f, 8, 6, 5);
            torso = part(body, 0, -2, 0);
            box(torso, EARTH, -3.5f, -15, -2.5f, 7, 16, 5);
            ring(torso, TURF, 0, 6, 5.5f, 4.5f, -7, 6, 8, 1.5f, -.22f, .16f);
            chest = part(torso, 0, -14, 0);
            box(chest, EARTH, -4.5f, -12, -3, 9, 13, 6);
            ring(chest, TURF, 0, 6, 6.2f, 4.8f, -4, 6.5f, 8, 1.5f, -.24f, .2f);
            ring(chest, TURF, 0, 6, 5.6f, 4, -11, 6.5f, 8, 1.5f, -.3f, .14f);
            chunk(chest, TURF, -6.5f, -12, 0, 7, 2, 8, 0, .1f, -.3f);
            chunk(chest, TURF, 5.5f, -12.5f, .5f, 6, 2, 7, .1f, -.2f, .22f);
            chunk(chest, TURF, 0, -11.5f, 3, 6, 2, 6, -.5f, 0, .05f);

            for (int i = 0; i < FLAPS; i++) {
                float a = i * 2 * PI / FLAPS;
                ModelRenderer hinge = part(body, -MathHelper.sin(a) * 5.5f, -1, -MathHelper.cos(a) * 4.2f);
                hinge.rotateAngleY = a;
                flaps[i] = part(hinge, 0, 0, 0);
                box(flaps[i], TURF, -3.2f, 0, -.8f, 6.4f, 8, 1.6f);
                hems[i] = part(flaps[i], i % 2 == 0 ? .4f : -.4f, 7, -.7f);
                box(hems[i], TURF, -3.4f, 0, -.8f, 6.8f, 6 + i * 5 % 4, 1.6f);
            }

            neck = part(chest, 0, -11, -1);
            box(neck, WOOD, -1.5f, -9, -1.5f, 3, 9, 3);
            head = part(neck, 0, -8, 0);
            box(head, BELL, -1, -1.5f, -3, 2, 3, 5);
            box(head, BELL, -4, -7, -10.5f, 8, 3, 8);
            painted(head, -5, -4, -11.5f);
            box(head, BELL, -6.5f, 6, -13, 13, 2, 13);
            box(head, BRASS, -7, 8, -13.5f, 14, 1.5f, 14);
            box(head, BELL, -1.5f, -10, -8, 3, 3, 3);
            box(head, ROPE, -3.5f, -16, -7.5f, 1.8f, 7, 2);
            box(head, ROPE, 1.7f, -16, -7.5f, 1.8f, 7, 2);
            box(head, ROPE, -3.5f, -18, -7.7f, 7, 2.2f, 2.4f);
            clapper = part(head, 0, -2, -6.5f);
            box(clapper, BELL, -.8f, 0, -.8f, 1.6f, 13, 1.6f);
            box(clapper, BRASS, -2.5f, 12, -2.5f, 5, 4.5f, 5);
            box(clapper, BELL, -1, 16.5f, -1, 2, 2.5f, 2);

            armR = part(chest, -7.5f, -10, 0);
            box(armR, EARTH, -1.75f, -1, -1.75f, 3.5f, 19, 3.5f);
            chunk(armR, TURF, -.8f, 2, 0, 6, 7, 6.5f, .08f, .1f, .16f);
            chunk(armR, TURF, -.5f, 8.5f, 0, 5.4f, 6, 5.8f, -.06f, -.15f, .08f);
            foreR = part(armR, 0, 17, 0);
            box(foreR, WOOD, -1.4f, -1, -1.4f, 2.8f, 18, 2.8f);
            chunk(foreR, TURF, 0, 3, 0, 4.6f, 6, 4.8f, .1f, .1f, 0);
            hand(foreR, 17);

            armL = part(chest, 7.5f, -10, 0);
            box(armL, EARTH, -1.75f, -1, -1.75f, 3.5f, 11, 3.5f);
            chunk(armL, TURF, .8f, 2, 0, 6, 7, 6.5f, .05f, 0, -.2f);
            foreL = part(armL, 0, 9, 0);
            box(foreL, WOOD, -1.4f, -1, -1.4f, 2.8f, 10, 2.8f);
            chunk(foreL, TURF, 0, 2.5f, 0, 4.6f, 5, 4.8f, -.1f, .2f, 0);
            hand(foreL, 9);

            // Bell rope, worn as a coil from the left shoulder to the right hip.
            for (int c = 0; c < 2; c++) {
                ModelRenderer coil = part(chest, .5f, -1 - c, 0);
                turn(coil, .1f - c * .16f, 0, .72f + c * .12f);
                ring(coil, ROPE, 0, 8, 10.2f + c * .7f, 7.6f + c * .5f, c * 1.8f, 8, 2, 2, 0, .1f);
            }
            tail = part(chest, -6, 8, 5);
            box(tail, ROPE, -1, 0, -1, 2, 15, 2);
            chunk(tail, ROPE, 0, 15, 0, 3.4f, 3.4f, 3.4f, .4f, .4f, 0);

            spade = part(foreR, 0, 18.5f, 0);
            box(spade, WOOD, -1, -17, -1, 2, 26, 2);
            box(spade, WOOD, -3.5f, -19, -1.2f, 7, 2.2f, 2.4f);
            box(spade, IRON, -1.6f, 4, -1.6f, 3.2f, 5, 3.2f);
            box(spade, IRON, -3.2f, 8, -.8f, 6.4f, 12, 1.4f);
            box(spade, IRON, -2.2f, 20, -.6f, 4.4f, 2.5f, 1);

            legR = part(null, -3.2f, -3, 4);
            shinR = leg(legR);
            legL = part(null, 3.2f, -3, 4);
            shinL = leg(legL);
        }

        private static void hand(ModelRenderer f, float y) {
            box(f, WOOD, -2, y - 1, -2.2f, 4, 3.5f, 4.4f);
            box(f, WOOD, -2.2f, y + .5f, -3, 1.2f, 3, 1.6f);
            box(f, WOOD, 1, y + .5f, -3, 1.2f, 3, 1.6f);
        }

        private ModelRenderer leg(ModelRenderer l) {
            box(l, EARTH, -1.9f, 0, -1.9f, 3.8f, 14, 3.8f);
            ModelRenderer s = part(l, 0, 13, 0);
            box(s, EARTH, -1.6f, 0, -1.6f, 3.2f, 12, 3.2f);
            chunk(s, TURF, 0, 5, 0, 4.4f, 5, 4.6f, .05f, .2f, .05f);
            box(s, WOOD, -2.4f, 10.5f, -5.5f, 4.8f, 3.5f, 8.5f);
            return s;
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            Anim a = Anim.of((EntityRiftMob) e);
            float blow = a.blow(swingProgress), breath = MathHelper.sin(age * .05f), walk = limbSwing * .4f, stride = MathHelper.cos(walk) * limbAmount;
            body.rotateAngleY = pose(0, .4f, -.3f, a, blow);
            body.rotationPointY = -4 + Math.abs(stride) * 1.2f + 2.5f * blow;
            torso.rotateAngleX = pose(.18f + breath * .015f, -.12f, .5f, a, blow);
            chest.rotateAngleX = pose(.36f + breath * .025f, .02f, .55f, a, blow);
            chest.rotateAngleZ = stride * .05f;
            neck.rotateAngleX = pose(.5f - breath * .03f, .35f, .7f, a, blow);
            float lean = torso.rotateAngleX + chest.rotateAngleX;
            head.rotateAngleX = -(lean + neck.rotateAngleX) + .12f + pitch * RAD * .5f + .25f * blow;
            head.rotateAngleY = Math.max(-.9f, Math.min(.9f, yaw * RAD));
            head.rotateAngleZ = stride * .08f;
            clapper.rotateAngleX = .1f * breath + MathHelper.sin(walk * 2) * limbAmount * .3f + .3f * a.windup - .35f * blow;
            clapper.rotateAngleZ = MathHelper.sin(walk - .7f) * limbAmount * .35f + MathHelper.sin(age * 1.4f) * .32f * blow;

            armR.rotateAngleX = pose(-.02f + stride * .1f + breath * .02f, -2.7f, -1.15f, a, blow);
            armR.rotateAngleZ = pose(.14f, .1f, -.2f, a, blow);
            foreR.rotateAngleX = pose(-1.12f - stride * .15f, -.5f, -.15f, a, blow);
            // At rest the spade stands upright whatever the arm does.
            spade.rotateAngleX = pose(-(lean + armR.rotateAngleX + foreR.rotateAngleX), -.35f, .25f, a, blow);
            armL.rotateAngleX = pose(-.5f - stride * .5f - breath * .03f, .3f, .5f, a, blow);
            armL.rotateAngleZ = pose(-.12f, -.6f, -.35f, a, blow);
            foreL.rotateAngleX = pose(-.7f, -.9f, -.2f, a, blow);
            tail.rotateAngleX = -lean + MathHelper.sin(age * .07f) * .06f + limbAmount * .3f;
            tail.rotateAngleZ = MathHelper.cos(age * .05f) * .06f - stride * .15f;

            for (int i = 0; i < FLAPS; i++) {
                float sway = MathHelper.sin(age * .06f + i * 1.7f) * .03f, kick = Math.max(0, MathHelper.cos(walk + (i < 3 ? 0 : PI))) * limbAmount;
                flaps[i].rotateAngleX = -.14f - kick * .35f + sway - .12f * blow;
                hems[i].rotateAngleX = .05f - kick * .15f + sway * 2 - .1f * blow;
            }
            legR.rotateAngleX = stride * .7f - .3f * blow;
            legL.rotateAngleX = -stride * .7f + .3f * blow;
            shinR.rotateAngleX = Math.max(0, MathHelper.sin(walk)) * limbAmount * .8f + .3f * blow;
            shinL.rotateAngleX = Math.max(0, -MathHelper.sin(walk)) * limbAmount * .8f;
        }

        @Override
        public void render(Entity e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            body.render(scale);
            legR.render(scale);
            legL.render(scale);
        }
    }

    /** The Founder: a clay bell mould on three iron legs, with a crane for an arm. */
    static final class Forgemaster extends BossModel {
        private static final int CLAY = 0, SOOT = 1, MOLTEN = 4, BRONZE = 6, STRAP = 7, SLAG = 9, HOOP = 10, SIDES = 8, LEGS = 3;
        private static final float[] TOP = {-32, -23, -11}, TALL = {10, 13, 12}, RADIUS = {10.5f, 12, 14.2f}, WIDE = {9.4f, 11.2f, 14}, TILT = {-.12f, -.16f, -.34f}, JAG = {-1.5f, 1.2f, -.6f};
        private final ModelRenderer mould, crane, jib, boom, ladle, melt, pool, stream;
        private final ModelRenderer[] legs = new ModelRenderer[LEGS], thighs = new ModelRenderer[LEGS], shins = new ModelRenderer[LEGS],
                halves = new ModelRenderer[TOP.length * 2];

        Forgemaster() {
            mould = part(null, 0, 8, 0);
            box(mould, SOOT, -8, -31, -8, 16, 32, 16);
            for (int c = 0; c < TOP.length; c++) {
                ring(mould, CLAY, 1, SIDES, RADIUS[c], RADIUS[c], TOP[c], WIDE[c], TALL[c], 3, TILT[c], .06f);
                // The front stave is in two pieces with the crack between them.
                for (int side = 0; side < 2; side++) {
                    ModelRenderer h = halves[c * 2 + side] = part(mould, 0, TOP[c], -RADIUS[c]);
                    float half = WIDE[c] / 2, cut = JAG[c];
                    if (side == 0) box(h, CLAY, -half, 0, -1.5f, half + cut, TALL[c], 3);
                    else box(h, CLAY, cut, 0, -1.5f, half - cut, TALL[c], 3);
                    h.rotateAngleX = TILT[c];
                }
            }
            ring(mould, HOOP, 0, SIDES, 13.6f, 13.6f, -24.5f, 11.6f, 3, 1.6f, 0, 0);
            ring(mould, HOOP, 0, SIDES, 15.8f, 15.8f, -12, 13.4f, 3.5f, 1.8f, 0, 0);
            ring(mould, CLAY, 0, SIDES, 8.6f, 8.6f, -36.5f, 7.6f, 6, 2.6f, .16f, .1f);
            for (int s = -1; s <= 1; s += 2) {
                chunk(mould, SOOT, s * 15, -20, 0, 2.5f, 7, 3, 0, 0, s * -.15f);
                chunk(mould, SOOT, s * 17, -20, 0, 2, 3, 7, 0, 0, s * -.15f);
            }

            painted(mould, -5, -40, -5);

            crane = part(mould, 7, -30, 8);
            box(crane, SOOT, -3.5f, -4, -3.5f, 7, 5, 7);
            box(crane, SOOT, -2, -15, -2, 4, 12, 4);
            chunk(crane, HOOP, 0, -15, 0, 6, 4, 6, 0, PI / 4, 0);
            jib = part(crane, 0, -15, 0);
            box(jib, SOOT, -1.5f, -1.5f, -20, 3, 3, 28);
            box(jib, SLAG, -4, -3.5f, 6, 8, 8, 7);
            box(jib, HOOP, -4.5f, -1, 7.5f, 9, 3, 4);
            chunk(jib, SOOT, 0, 4, -6, 1.6f, 1.6f, 14, -.6f, 0, 0);
            boom = part(jib, 0, 0, -20);
            chunk(boom, HOOP, 0, 0, 0, 5, 4, 4, PI / 4, 0, 0);
            box(boom, SOOT, -1.2f, -1.2f, -15, 2.4f, 2.4f, 15);
            ladle = part(boom, 0, 0, -14.5f);
            box(ladle, STRAP, -.7f, 0, -.7f, 1.4f, 7, 1.4f);
            box(ladle, BRONZE, -5.5f, 6.5f, -1, 11, 1.6f, 2);
            for (int s = -1; s <= 1; s += 2) {
                box(ladle, BRONZE, s * 5 - .7f, 7, -1, 1.4f, 5, 2);
                chunk(ladle, BRONZE, s * 4.5f, 14, 0, 1.6f, 8, 9, 0, 0, s * .12f);
                chunk(ladle, BRONZE, 0, 14, s * 4.5f, 9, 8, 1.6f, s * -.12f, 0, 0);
            }
            box(ladle, SOOT, -4, 17, -4, 8, 1.5f, 8);
            chunk(ladle, BRONZE, 0, 11, -6.2f, 4, 1.4f, 4, -.3f, 0, 0);

            for (int i = 0; i < LEGS; i++) {
                float at = angle(i);
                legs[i] = part(null, -MathHelper.sin(at) * 9, 6, -MathHelper.cos(at) * 9);
                chunk(legs[i], HOOP, 0, 0, 0, 7, 7, 7, 0, 0, PI / 4);
                thighs[i] = part(legs[i], 0, 0, 0);
                box(thighs[i], SOOT, -2.5f, -2.5f, -12, 5, 5, 12);
                chunk(thighs[i], HOOP, 0, 0, -12, 6, 6, 6, PI / 4, 0, 0);
                shins[i] = part(thighs[i], 0, 0, -12);
                box(shins[i], SOOT, -2, 0, -2, 4, 13, 4);
                ModelRenderer foot = part(shins[i], 0, 12, 0);
                box(foot, SOOT, -1.6f, 0, -1.6f, 3.2f, 9, 3.2f);
                box(foot, SOOT, -3.5f, 8, -4, 7, 2.5f, 7);
                foot.rotateAngleX = .5f;
            }

            melt = part(null, 0, 0, 0);
            box(melt, MOLTEN, -5, -30, -10.3f, 10, 29, 2.2f);
            pool = part(null, 0, 0, 0);
            box(pool, MOLTEN, -2, -40.3f, -2, 4, 1, 4);
            box(pool, MOLTEN, -7, -33.5f, -7, 14, 1, 14);
            stream = part(null, 0, 0, 0);
            box(stream, MOLTEN, -3.8f, 12, -3.8f, 7.6f, 1, 7.6f);
        }

        /** Two legs in front, one behind, so nothing hides the crack. */
        private static float angle(int leg) {
            return leg == 0 ? 1.05f : leg == 1 ? -1.05f : PI;
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            Anim a = Anim.of((EntityRiftMob) e);
            float blow = a.blow(swingProgress), breath = MathHelper.sin(age * .045f), walk = limbSwing * .4f, rock = MathHelper.sin(walk) * limbAmount;
            mould.rotateAngleX = pose(breath * .012f, -.2f, .42f, a, blow) + MathHelper.cos(walk * 2) * limbAmount * .04f;
            mould.rotateAngleZ = rock * .11f + MathHelper.sin(age * 1.1f) * .02f * a.windup;
            mould.rotationPointY = 8 + breath * .4f - Math.abs(rock) * 1.5f + 2 * blow;

            float hurt = 1 - health(e), open = .35f + hurt * .6f + (hurt >= .5f ? 1.3f + .15f * MathHelper.sin(age * .12f) : 0);
            for (int i = 0; i < halves.length; i++) {
                halves[i].rotationPointX = (i % 2 == 0 ? -1 : 1) * open;
                halves[i].rotateAngleY = (i % 2 == 0 ? 1 : -1) * open * .05f;
            }

            crane.rotateAngleY = pose(-.25f + MathHelper.sin(age * .03f) * .12f, -.9f, .2f, a, blow) - yaw * RAD * .3f;
            jib.rotateAngleX = pose(-.3f + breath * .03f, -1, .1f, a, blow);
            boom.rotateAngleX = pose(.55f, .3f, .35f, a, blow);
            ladle.rotateAngleX = -(mould.rotateAngleX + jib.rotateAngleX + boom.rotateAngleX) + pose(0, -.25f, 1.25f, a, blow) + rock * .25f;
            ladle.rotateAngleZ = -mould.rotateAngleZ + MathHelper.sin(age * .06f) * .08f + rock * .2f;

            for (int i = 0; i < LEGS; i++) {
                float t = walk + i * 2 * PI / LEGS, lift = Math.max(0, MathHelper.sin(t)) * limbAmount;
                legs[i].rotateAngleY = angle(i) + MathHelper.cos(t) * limbAmount * .28f * (i == 1 ? 1 : -1);
                thighs[i].rotateAngleX = -.5f - lift * .45f + .12f * blow;
                shins[i].rotateAngleX = .32f + lift * .2f;
            }
        }

        @Override
        public void render(Entity e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            mould.render(scale);
            for (int i = 0; i < LEGS; i++) legs[i].render(scale);
            glowOn();
            GlStateManager.pushMatrix();
            mould.postRender(scale);
            melt.render(scale);
            pool.render(scale);
            crane.postRender(scale);
            jib.postRender(scale);
            boom.postRender(scale);
            ladle.postRender(scale);
            stream.render(scale);
            GlStateManager.popMatrix();
            glowOff();
        }
    }

    /** The Tongue: a bell's clapper swinging on a rope that goes up out of sight. */
    static final class Sovereign extends BossModel {
        private static final int IRON = 0, FACE = 2, ROPE = 3, BRONZE = 6, STRAP = 7, LONG = 7, SHORT = 5;
        private final ModelRenderer line, swing, struck;
        private final ModelRenderer[] armR = new ModelRenderer[LONG], armL = new ModelRenderer[SHORT];

        Sovereign() {
            line = part(null, 0, -52, 0);
            for (int i = 0; i < 9; i++) chunk(line, ROPE, 0, -12 - i * 23, 0, 2.6f, 24, 2.6f, 0, i * .5f, 0);
            chunk(line, ROPE, 0, -2, 0, 5, 5, 5, .4f, .3f, .5f);
            chunk(line, ROPE, .5f, -5, 0, 4, 3.5f, 4, -.3f, .8f, .2f);

            swing = part(null, 0, -52, 0);
            // Strap, buckle, and the eye of the shaft below them.
            box(swing, STRAP, -3, -1.5f, -3.2f, 6, 1.6f, 6.4f);
            chunk(swing, STRAP, 0, 1.5f, -3, 6, 6, 1.4f, -.12f, 0, .04f);
            chunk(swing, STRAP, 0, 1.5f, 3, 6, 6, 1.4f, .12f, 0, -.04f);
            painted(swing, -5, 3, -5);
            chunk(swing, IRON, 0, 13.6f, 0, 7.5f, 2.5f, 7.5f, 0, PI / 4, 0);

            // Drawn out under the hammer, so no two lengths are quite in line.
            float[] thick = {5, 4.4f, 4.8f, 5.2f, 6, 7.2f};
            for (int i = 0; i < thick.length; i++)
                chunk(swing, IRON, i % 2 == 0 ? .2f : -.25f, 16.5f + i * 5.8f, 0, thick[i], 6.6f, thick[i], i % 2 == 0 ? .03f : -.03f, i * .42f, i % 3 == 0 ? .05f : -.03f);
            chunk(swing, BRONZE, 0, 32, 0, 6.6f, 2, 6.6f, 0, PI / 4, 0);
            chunk(swing, BRONZE, 0, 46.5f, 0, 10, 2.5f, 10, 0, PI / 8, 0);

            // The ball, then the flight below it.
            box(swing, IRON, -7.5f, 48.5f, -7.5f, 15, 15, 15);
            box(swing, IRON, -9.5f, 51, -6, 19, 10, 12);
            box(swing, IRON, -6, 51, -9.5f, 12, 10, 19);
            box(swing, IRON, -5.5f, 46.5f, -5.5f, 11, 19, 11);
            chunk(swing, IRON, 0, 66.5f, 0, 6, 4, 6, 0, PI / 4, 0);
            chunk(swing, IRON, 0, 69.5f, 0, 3.6f, 4, 3.6f, 0, .2f, 0);
            struck = part(null, 0, 56, 0);
            for (int s = -1; s <= 1; s += 2) {
                box(struck, FACE, -4.5f, -3.5f, s * 9.6f - .5f, 9, 7, 1);
                box(struck, FACE, -3, -5.2f, s * 8.8f - .6f, 6, 10.4f, 1.2f);
            }

            for (int i = 0; i < 3; i++) ring(swing, ROPE, 0, 6, 3.8f, 3.8f, 17.5f + i * 2.1f, 4.6f, 2.2f, 2, 0, .12f);
            arm(armR, -4.5f, 2.8f);
            arm(armL, 4.5f, 2.4f);
        }

        private void arm(ModelRenderer[] a, float x, float thick) {
            for (int i = 0; i < a.length; i++) {
                a[i] = part(i == 0 ? swing : a[i - 1], i == 0 ? x : 0, i == 0 ? 20 : 6, 0);
                float t = thick - i * .1f;
                box(a[i], ROPE, -t / 2, -.6f, -t / 2, t, 7.2f, t);
                // Broken strands standing off the lay.
                if (i % 2 == 1) chunk(a[i], ROPE, t * .6f, 3, 0, .7f, 4, .7f, .2f, 0, -.6f);
            }
            ModelRenderer h = part(a[a.length - 1], 0, 8, 0);
            chunk(h, ROPE, 0, 0, 0, 6, 4, 4.5f, .3f, .2f, .5f);
            chunk(h, ROPE, 0, .8f, 0, 4.4f, 6, 4, -.3f, .5f, -.4f);
            chunk(h, ROPE, 0, 0, .3f, 4, 4.4f, 6, .5f, -.4f, .2f);
            for (int i = 0; i < 4; i++) chunk(h, ROPE, i * 1.4f - 2.1f, 6, i % 2 - .5f, .9f, 5 + i * 3 % 4, .9f, i % 2 == 0 ? .2f : -.15f, 0, (1.5f - i) * .22f);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            Anim a = Anim.of((EntityRiftMob) e);
            float blow = a.blow(swingProgress), travel = MathHelper.sin(limbSwing * .35f) * limbAmount;
            float idle = MathHelper.sin(age * .06f) * .05f + travel * .32f;
            swing.rotateAngleX = pose(idle, .5f, -.6f, a, blow);
            swing.rotateAngleZ = MathHelper.cos(age * .043f) * .035f + MathHelper.cos(limbSwing * .35f) * limbAmount * .08f;
            swing.rotateAngleY = MathHelper.sin(age * .025f) * .12f + a.windup * .25f;
            swing.rotationPointY = line.rotationPointY = -52 + MathHelper.sin(age * .06f) * .8f - 2 * a.windup;
            line.rotateAngleX = swing.rotateAngleX * .16f;
            line.rotateAngleZ = swing.rotateAngleZ * .16f;
            // When it dies the rope has parted.
            line.showModel = ((EntityLivingBase) e).deathTime == 0;
            reach(armR, 1, age, travel, a, blow);
            reach(armL, -1, age + 23, travel, a, blow);
        }

        /** Ropes have no elbows: each length follows the one above it a little late. */
        private void reach(ModelRenderer[] arm, int side, float age, float travel, Anim a, float blow) {
            for (int i = 0; i < arm.length; i++) {
                float late = MathHelper.sin(age * .06f - i * .55f), first = i == 0 ? 1 : 0;
                arm[i].rotateAngleX = pose(late * .06f - travel * .1f + (i > 1 ? -.07f : 0) - first * (swing.rotateAngleX * .8f), -.32f - first * 1.2f, .05f - first * 1.5f, a, blow);
                arm[i].rotateAngleZ = side * pose((first > 0 ? .5f : -.05f) + late * .03f, first > 0 ? .8f : -.02f, first > 0 ? .15f : .03f, a, blow);
            }
        }

        @Override
        public void render(Entity e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            line.render(scale);
            swing.render(scale);
            GlStateManager.pushMatrix();
            swing.postRender(scale);
            glowOn();
            struck.render(scale);
            glowOff();
            GlStateManager.popMatrix();
        }
    }

    /** A cracked bell in a small oak frame. It shakes harder the nearer it is to breaking. */
    static final class Anchor extends BossModel {
        private static final int BRONZE = 0, DARK = 1, GLOW = 4, OAK = 7, BAND = 10;
        private final ModelRenderer frame, bell, clapper, crack;

        Anchor() {
            frame = part(null, 0, 0, 0);
            for (int s = -1; s <= 1; s += 2) {
                box(frame, OAK, s * 9.5f - 1.75f, 20.5f, -9, 3.5f, 3.5f, 18);
                chunk(frame, OAK, s * 9.5f, 7, 0, 3, 28, 3, 0, 0, s * .03f);
                chunk(frame, OAK, s * 9.5f, 14, -4.6f, 2, 15, 2, -.5f, 0, 0);
                chunk(frame, OAK, s * 9.5f, 14, 4.6f, 2, 15, 2, .5f, 0, 0);
                chunk(frame, BAND, s * 9.5f, -5.5f, 0, 4, 2, 5.5f, 0, 0, 0);
            }
            chunk(frame, OAK, 0, 21.5f, 6, 17, 2.5f, 2.5f, .1f, 0, .02f);
            bell = part(null, 0, -7, 0);
            box(bell, OAK, -12, -2.2f, -2.4f, 24, 4.4f, 4.8f);
            box(bell, BAND, -3.5f, -2.8f, -2.9f, 1.6f, 5.6f, 5.8f);
            box(bell, BAND, 1.9f, -2.8f, -2.9f, 1.6f, 5.6f, 5.8f);
            box(bell, BRONZE, -1.5f, 2, -1.5f, 3, 3, 3);
            box(bell, BRONZE, -3.6f, 4.5f, -3.6f, 7.2f, 2.5f, 7.2f);
            chunk(bell, BRONZE, 0, 5.8f, 0, 7.2f, 2.3f, 7.2f, 0, PI / 4, 0);
            ring(bell, BRONZE, 0, 8, 4.1f, 4.1f, 6.6f, 4, 9, 1.4f, -.1f, 0);
            ring(bell, BAND, 0, 8, 4.9f, 4.9f, 8, 4.4f, 1.4f, 1, 0, 0);
            ModelRenderer[] lip = ring(bell, BRONZE, 1, 8, 5, 5, 14.8f, 5.4f, 5.4f, 1.8f, -.42f, 0);
            // A piece has already gone, and the one beside it is going.
            lip[7].isHidden = true;
            lip[1].rotateAngleZ = .12f;
            box(bell, DARK, -3.2f, 7, -3.2f, 6.4f, 9, 6.4f);
            ModelRenderer front = part(bell, 0, 14.8f, -5);
            front.rotateAngleX = -.42f;
            box(front, BRONZE, -2.7f, 0, -.9f, 2.2f, 5.4f, 1.8f);
            box(front, BRONZE, .7f, 0, -.9f, 2, 4, 1.8f);
            crack = part(null, 0, 0, 0);
            chunk(crack, GLOW, .4f, 14, -5.1f, .8f, 4.5f, .8f, -.1f, 0, .3f);
            chunk(crack, GLOW, .5f, 10.8f, -4.9f, .7f, 3.6f, .8f, -.1f, 0, -.45f);
            chunk(crack, GLOW, -.2f, 8.2f, -4.6f, .6f, 2.6f, .8f, -.1f, 0, .35f);
            clapper = part(null, 0, 8, 0);
            box(clapper, BRONZE, -.7f, 0, -.7f, 1.4f, 11, 1.4f);
            box(clapper, BRONZE, -1.9f, 10, -1.9f, 3.8f, 3.6f, 3.8f);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            float worn = 1 - health(e), power = .05f + .28f * worn * worn + .08f * worn;
            bell.rotateAngleX = MathHelper.sin(age * .55f) * power;
            bell.rotateAngleZ = MathHelper.sin(age * 2.3f) * .05f * worn;
            clapper.rotateAngleX = MathHelper.sin(age * .55f - 1.1f) * Math.min(.45f, power * 1.8f) - bell.rotateAngleX;
            frame.rotateAngleZ = MathHelper.sin(age * 2.3f) * .025f * worn;
            frame.rotationPointX = MathHelper.sin(age * 3.1f) * .5f * worn * worn;
        }

        @Override
        public void render(Entity e, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
            frame.render(scale);
            bell.render(scale);
            GlStateManager.pushMatrix();
            bell.postRender(scale);
            clapper.render(scale);
            glowOn();
            crack.render(scale);
            glowOff();
            GlStateManager.popMatrix();
        }
    }
}
