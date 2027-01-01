package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The Forge Guard's plate, still on duty. The men went home when the fire did; there is only a draught in it now. */
public class HollowArmour extends Plated {
    static final int[] BLACKED = Coat.ramp(0x5A6474, .95), COPPER = Coat.ramp(0xA8623C), FROST = Coat.ramp(0xBCD6E6, .7);
    static final int DRAUGHT = 0x5CC8FF;
    /** Snow that has lain for a while. */
    static final Coat RIME = Coat.fur(Coat.ramp(0xBFD3E2, .55)).edge(Coat.flat(Coat.ramp(0xD6E6EE, .5)));

    public HollowArmour() {
        super("hollow armour");
        restless = .15f;
        breath = .4f;
        // All that steel and nobody in it: it goes along level, like something carried.
        bob = .25f;
        runBob = .5f;
        sway = .1f;
        twist = 2;
        walkLift = 1.3f;
        Coat plate = Coat.plate(BLACKED), trim = Coat.plate(COPPER), rime = RIME, cloth = Coat.cloth(Coat.ramp(0x7A3428, .85));
        joints(13, 2.8, 3, 6.4, 8, 5.5, 5.5, 11, -.5);
        // Nothing at the waist but light.
        hipBone.box(-1.5, 1, -1.5, 3, 4, 3, Coat.glow(DRAUGHT, 90));
        hipBone.box(-4.5, -2, -3, 9, 3, 6, plate.band(0, 1, trim));
        tassets(plate, 5, 5);
        Model.Bone f = hipBone.bone("skirt", 0, 0, -3.4), t = hipBone.bone("train", 0, 0, 3.4);
        f.over(-2, -9, -.5, 4, 9, 1, .05, cloth.ink("g", COPPER[4]).on(Paint.NORTH, 1, 2, "gg", "gg", ".g", "g.").torn(3));
        t.over(-4, -9, -.5, 8, 9, 1, .05, cloth.shade(-1).torn(4));
        both("leg", b -> b.box(-2, -5, -2, 4, 5, 4, plate).box(-2.5, -6.5, -2.8, 5, 3, 5, plate.shade(1)).box(-1, -6, -3.4, 2, 2, 1, trim));
        both("shin", b -> b.box(-2, -5, -2, 4, 5, 4, plate.on(Paint.NORTH, 1, 0, "55", "55", "55")).box(-2.5, -5.5, -2.5, 5, 2, 5, plate.shade(-1).band(0, 1, trim)));
        both("foot", b -> b.box(-2, -1.5, -5, 4, 3, 7, plate.on(Paint.UP, 0, 0, "1111", "....", "1111", "....")).box(-1, -1.5, -6, 2, 2, 1, plate));
        // The breastplate, with the light coming up out of the neck.
        chestBone.box(-5, 1, -3.5, 10, 9, 7, plate.side(Paint.UP, Coat.flat(Coat.ramp(0x141A24))).side(Paint.DOWN, Coat.glow(DRAUGHT, 60)));
        chestBone.box(-2.5, 9.6, -2, 5, 1, 4, Coat.glow(DRAUGHT, 110));
        chestBone.over(-4, 4, -4.5, 8, 5, 1, .2, plate.shade(1)).box(-.5, 1, -4.6, 1, 9, 1, trim).box(-3, 0, -3.2, 6, 1, 6, plate.shade(-1));
        chestBone.over(-5, 9.4, -3.5, 10, 1, 7, .4, trim.open());
        // What holds the helm up. It stands higher the more it is about to do.
        draught = chestBone.bone("draught", 0, 10.4, -.3).joined().box(-2, 0, -2, 4, 5, 4, Coat.glow(DRAUGHT, 150)).box(-1, 0, -2.4, 2, 5, 1, Coat.glow(0xD6F2FF, 220)).index;
        // The mark of the forge: a hammer.
        chestBone.box(-1.5, 6, -5, 3, 2, 1, trim.shade(1));
        pauldrons(plate.band(2, 1, trim), 6, .5);
        both("arm", b -> b.box(-1.5, -3.6, -1.5, 3, 4, 3, plate.shade(-1)).box(-1, -5, -1, 2, 1, 2, Coat.glow(DRAUGHT, 100)));
        both("fore", b -> b.box(-2, -5, -2, 4, 5, 4, plate.band(4, 1, trim)).box(-2, -.6, -1.4, 4, 2, 3, plate.shade(1)));
        both("hand", b -> b.box(-2, -2, -2, 4, 4, 4, plate.shade(-1).on(Paint.NORTH, 0, 0, "5555", "1.1.", "4.4.")));
        // The helm floats where a head would be, and turns a moment late.
        helm(plate, trim);
        // Frost, on everything that faces up.
        headBone.box(-2.4, 8.8, 0, 3, 1, 3, rime);
        model.get("armL").box(-1.6, 2.6, -2.6, 3, 1, 5, 0, 0, 10, rime).box(-2.6, 2.2, -1, 1, 1, 3, 0, 0, 10, rime);
        chestBone.box(2, 10.6, 1.4, 3, 1, 2, rime);
        greatsword(24, 5, Coat.plate(STEEL).patches(6, true, rime), trim, Coat.leather(DARK));
        model.mark("eyes", headBone, 0, 4.5, -5).mark("mouth", headBone, 0, 2, -5).mark("weak", chestBone, 0, 6, -4.6);
        ready();
        legs(4.5, 2);
        // By the drill book: the blade up across the front, both hands on it in the middle, one shoulder towards whoever it is.
        arms(hand(7, -1, -3, 8, -34, 0), hand(2, 5, -9.4, -30, 50, 0), hand(2, 4, -8.5, -28, 54, 0), hand(-6.5, -1.5, -2, 0, 0, 0), hand(-5, 3, -7, 0, 20, 0), hand(-6, 2, -4, 0, 0, 0));
        readyTurn = -22;
        limbs.get(footL).readyFront = 3.5f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.6f;
        limbs.get(footL).readyOut = .8f;
        twoHands("bladeR", 0, 0, 6, 1);
        blade = model.get("bladeR").index;
        armL = model.get("armL").index;
        dangle("skirt", 0, -9, 0, 40, 4, 300, 56);
        dangle("train", 0, -9, 0, 36, 4, 300, 62);
        behind(.09, "head");
        size = new Size(.85, 2, 1.75).part("head", -4.5, 0, -5, 9, 10, 9, 1.4).part("chest", -5.5, 0, -4.5, 11, 11, 9, 1).part("hip", -4.5, -13, -3.5, 9, 14, 7, .8);
        chop(.8, 1.6, 2.9, 1, 14, .6);
        sweep(.7, 1.5, 3, 1, .5);
        thrust(.72, 1.45, 3.7, 1, 1.3);
        ended(1);
    }

    private final int draught, blade, armL;

    /** Its helm goes up on the draught as it draws back, and claps down with the blow. */
    @Override
    protected void after(Pose p, Motion m, State s) {
        // The shaft has to be where the right hand has just gone before the left can find it.
        p.settle(blade);
        super.after(p, m, s);
        lend(this, p, m, s, blade, armL, handL, 6, 11, 2.5f);
        float k = Bones.winding(m);
        Bones.grow(p, draught, k > 0 ? 1 : 0, k * (1 + .06f * wave(m.time * 8)), k > 0 ? 1 : 0);
        move(p, head, 0, 3.4f * k, 0);
    }

    /** There is nobody in the sleeve, so the shoulder itself can come a little way to where the hand has to be: on the shaft, this far down it. What is out of reach even so it takes hold of close under the other fist. */
    static void lend(Human who, Pose p, Motion m, State s, int shaft, int arm, int hand, float half, float reach, float most) {
        float much = Ease.clamp(s.ready + s.dial(who.dial("grip"))) * (1 - s.dead) * (1 - Ease.clamp(m.broken));
        if (much <= 0) return;
        float[] c = p.at[who.chest];
        com.hoard.engine.model.Model.Bone b = who.model.bones.get(arm);
        float[] at = com.hoard.engine.M4.point(c, b.x, b.y, b.z, s.point);
        float x = at[0], y = at[1], z = at[2];
        float[] l = p.at[shaft];
        float all = (reach + most) * (reach + most), ox = l[12] - x, oy = l[13] - y, oz = l[14] - z, on = ox * l[8] + oy * l[9] + oz * l[10], in = on * on - ox * ox - oy * oy - oz * oz + all;
        half = Math.max(2 + half * .36f, Math.min(half, -on + (float) Math.sqrt(Math.max(0, in))));
        at = com.hoard.engine.M4.point(l, 0, 0, half, s.point);
        x = at[0] - x;
        y = at[1] - y;
        z = at[2] - z;
        float far = (float) Math.sqrt(x * x + y * y + z * z), by = Math.max(0, Math.min(most, far - reach)) * much / far;
        move(p, arm, (c[0] * x + c[1] * y + c[2] * z) * by, (c[4] * x + c[5] * y + c[6] * z) * by, (c[8] * x + c[9] * y + c[10] * z) * by);
        who.hold(p, s, hand, shaft, 0, 0, half, much);
    }

    private void helm(Coat plate, Coat trim) {
        Coat dark = Coat.flat(Coat.ramp(0x10151E));
        headBone.box(-3, 1.5, -3.5, 6, 6, 6, dark);
        headBone.box(-4, 1, -4.5, 8, 7, 8, plate.ink("egk", DRAUGHT & 0xFFFFFF | 0xE0000000, COPPER[3], 0x0C1018).on(Paint.NORTH, 0, 0, "...gg...", "...gg...", "kkkggkkk", "eekggkee", "...gg...", ".k.gg.k.", ".k.gg.k.").side(Paint.DOWN, Coat.glow(DRAUGHT, 80)));
        headBone.box(-3, 8, -3.5, 6, 1, 6, plate.shade(1));
        headBone.box(-.5, 8.4, -4, 1, 2, 7, trim);
        headBone.over(-4, .6, -4.5, 8, 1, 8, .3, trim.open());
        headBone.box(-1, .5, -5.4, 2, 3, 1, plate.shade(1));
    }

    @Override
    protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.live(p, m, s);
        float loose = (1 - s.dead) * (1 + 2 * m.broken);
        move(p, head, Ease.drift(m.time * .3f, m.seed) * .3 * loose, wave(m.time * .19 + m.seed * .3) * .5 * loose + 3 * m.broken, 0);
        turn(p, head, 0, m.broken * wave(m.time * .7) * 60, 0);
        opened(p, m, 1);
    }
}
