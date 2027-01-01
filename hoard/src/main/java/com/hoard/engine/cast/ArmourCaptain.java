package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The Captain of the Forge Guard: twice the plate, a grate where the heart goes, and an anvil for a crest. He has not been relieved. */
public final class ArmourCaptain extends Plated {
    public ArmourCaptain() {
        super("armour captain");
        restless = .15f;
        breath = .5f;
        walkStride = 1.9f;
        runStride = 3.4f;
        walkSpeed = 1.5f;
        runSpeed = 4.6f;
        // Square, upright, feet apart. It is the others who have to come to him.
        readyHunch = 5;
        readyKnees = 2.4f;
        // Every step of his is put down, and the whole of him goes over onto it.
        bob = 1.9f;
        sway = 1.7f;
        twist = 9;
        walkLift = 3;
        runLift = 5;
        Coat plate = Coat.plate(HollowArmour.BLACKED), trim = Coat.plate(HollowArmour.COPPER), rime = HollowArmour.RIME, cloth = Coat.cloth(Coat.ramp(0x8A3A2A, .9));
        int cold = HollowArmour.DRAUGHT;
        joints(17, 3.6, 4, 9, 11, 7, 7, 15, -1.5);
        hipBone.box(-2, 1, -2, 4, 5, 4, Coat.glow(cold, 90));
        hipBone.box(-6, -2.5, -4, 12, 4, 8, plate.band(0, 1, trim));
        hipBone.box(-2, -2, -5, 4, 3, 1, trim.shade(1));
        tassets(plate.band(6, 1, trim), 7, 7);
        Model.Bone f = hipBone.bone("skirt", 0, 0, -4.6), t = hipBone.bone("train", 0, 0, 4.4);
        f.over(-2.5, -12, -.5, 5, 12, 1, .05, cloth.ink("g", HollowArmour.COPPER[4]).on(Paint.NORTH, 1, 3, "ggg", "ggg", ".g.", ".g.", "ggg").torn(3));
        t.over(-5, -12, -.5, 10, 12, 1, .05, cloth.shade(-1).torn(4));
        both("leg", b -> b.box(-3, -7, -3, 6, 7, 6, plate).box(-3.5, -9, -4, 7, 4, 7, plate.shade(1)).box(-1, -8.6, -5, 2, 3, 1, trim));
        both("shin", b -> b.box(-3, -6.5, -3, 6, 7, 6, plate.on(Paint.NORTH, 2, 0, "55", "55", "55", "55")).box(-3.5, -7, -3.5, 7, 3, 7, plate.shade(-1).band(0, 1, trim)));
        both("foot", b -> b.box(-3, -1.5, -6, 6, 3, 9, plate.on(Paint.UP, 0, 0, "111111", "......", "111111", "......", "111111")).box(-2, -1.5, -7, 4, 2, 1, plate));
        chestBone.box(-7, 1, -5, 14, 13, 9, plate.side(Paint.UP, Coat.flat(Coat.ramp(0x141A24))).side(Paint.DOWN, Coat.glow(cold, 60)));
        chestBone.box(-3, 13.4, -3, 6, 1, 5, Coat.glow(cold, 110));
        // A forge door in his chest, with the cold behind it.
        chestBone.box(-4, 4, -6, 8, 7, 1, trim).box(-3, 5, -6.3, 6, 5, 1, bars(cold));
        // Somebody works the bellows when he draws back: it comes out between the bars.
        blast = chestBone.bone("blast", 0, 7.5, -5.8).joined().box(2, -2.5, -4, 1, 5, 4, Coat.glow(cold, 170)).box(0, -2.5, -6, 1, 5, 6, Coat.glow(cold, 190)).box(-2, -2.5, -5, 1, 5, 5, Coat.glow(cold, 170)).box(0, -.5, -7, 1, 3, 1, Coat.glow(0xD6F2FF, 230)).index;
        chestBone.box(-6.5, 11, -5.6, 13, 2, 1, plate.shade(1)).box(-5, 0, -4.4, 10, 1, 8, plate.shade(-1));
        chestBone.over(-7, 13.2, -5, 14, 1, 9, .5, trim.open());
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone a = model.get(i > 0 ? "armR" : "armL");
            a.box(-4, -.5, -4.5, 9, 5, 9, 0, 0, i * -10, plate.band(4, 1, trim)).box(-3, -2.6, -4, 8, 3, 8, 0, 0, i * -6, plate.shade(-1).band(2, 1, trim));
            for (int j = 0; j < 3; j++) a.box(i * 1 - 1 + i * j * 1.5, 4 - j * .4, -3.5 + j * 2.5, 2, 3 - j % 2, 2, 0, 0, i * -14, plate.shade(1));
        }
        both("arm", b -> b.box(-2, -5, -2, 4, 5, 4, plate.shade(-1)).box(-1.5, -6.6, -1.5, 3, 2, 3, Coat.glow(cold, 100)));
        both("fore", b -> b.box(-3, -6.5, -3, 6, 7, 6, plate.band(6, 1, trim).band(1, 1, plate.shade(-2))).box(-3, -1, -2, 6, 3, 4, plate.shade(1)));
        both("hand", b -> b.box(-2.5, -2.5, -2.5, 5, 5, 5, plate.shade(-1).on(Paint.NORTH, 0, 0, "55555", "1.1.1", "4.4.4")));
        cloak(cloth.ink("g", HollowArmour.COPPER[3]).on(Paint.SOUTH, 0, 0, "g"), 13, 13, 5, 9, 4);
        // The helm: a slot, a grille, and the anvil.
        headBone.box(-4, 1.5, -4.5, 8, 8, 8, Coat.flat(Coat.ramp(0x10151E)));
        headBone.box(-5, 1, -5.5, 10, 9, 10, plate.ink("ek", cold & 0xFFFFFF | 0xE0000000, 0x0C1018).on(Paint.NORTH, 0, 0, "....55....", "....55....", "kkkk55kkkk", "keek55keek", "....55....", "k.k.55.k.k", "k.k.55.k.k", "k.k.55.k.k", "....55....").side(Paint.DOWN, Coat.glow(cold, 80)));
        headBone.over(-5, .4, -5.5, 10, 1, 10, .4, trim.open()).box(-1, 0, -6.4, 2, 5, 1, plate.shade(1));
        headBone.box(-2.5, 10, -3, 5, 2, 7, trim).box(-1.5, 12, -2, 3, 2, 5, trim.shade(-1)).box(-2.5, 14, -5, 5, 3, 9, trim).box(-1.5, 14.6, -8, 3, 2, 3, trim.shade(1)).box(-2, 14.4, 4, 4, 2, 2, trim.shade(-1));
        headBone.box(-2, 17, -3, 4, 1, 5, rime);
        for (int i = -1; i <= 1; i += 2) headBone.box(i * 5.6 - .5, 3, -2, 1, 6, 5, trim.shade(-1));
        model.get("armL").box(-3.4, 4.2, -3.6, 4, 1, 7, 0, 0, 10, rime).box(-1, 4.6, -1, 2, 1, 3, 0, 0, 10, rime);
        halberd(plate, trim, rime);
        model.mark("eyes", headBone, 0, 5, -6).mark("mouth", headBone, 0, 2, -6).mark("heart", chestBone, 0, 7, -7).mark("weak", chestBone, 0, 7, -7);
        ready();
        legs(6, 3);
        // At ease the halberd stands on the floor beside him and he only keeps it company. Roused, he bars the way with it.
        arms(hand(10.5, -.3, -5, 0, 88, 0), hand(4, 6.5, -11.5, -34, 40, 0), hand(2.5, 9, -11, -34, 50, 0), hand(-9, -2.4, -1.6, 0, 0, 0), hand(-6.6, 4, -9.2, 0, 20, 0), hand(-8, 2.6, -5.3, 0, 0, 0));
        readyTurn = -6;
        limbs.get(footL).readyFront = 2;
        limbs.get(footR).readyFront = -2;
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 2.6f;
        twoHands("bladeR", 0, 0, 10, 1);
        shaft = model.get("bladeR").index;
        armL = model.get("armL").index;
        dangle("skirt", 0, -12, 0, 40, 4, 300, 56);
        dangle("train", 0, -12, 0, 36, 4, 300, 62);
        hangCloak(9);
        behind(.07, "head");
        size = new Size(1.15, 2.7, 2.4).part("head", -5.5, 0, -6, 11, 13, 11, 1.4).part("chest", -8, 0, -6, 16, 15, 11, 1).part("hip", -6, -17, -4.5, 12, 19, 9, .8);
        chop(.95, 1.9, 4, 1.32, 14, .8);
        sweep(.82, 1.8, 4.2, 1.32, .7);
        thrust(.8, 1.65, 4.8, 1.32, 1.5);
        plunge(1.05, 2.2, 3, 1.32, 4, 2, 32);
        roar(1.32);
        ended(1.32);
    }

    @Override
    protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.live(p, m, s);
        opened(p, m, 1.3);
        // Off the floor with it, if he is going anywhere.
        s.aim[handR * 8 + 1] += 2.5f * s.going * (1 - s.ready) * (1 - s.dead);
    }

    private final int blast, shaft, armL;
    private int point;

    @Override
    protected void after(Pose p, Motion m, State s) {
        // The shaft has to be where the right hand has just gone before the left can find it.
        p.settle(shaft);
        super.after(p, m, s);
        HollowArmour.lend(this, p, m, s, shaft, armL, handL, 10, 14, 3.3f);
        float k = Bones.winding(m), gust = k * (1 + .14f * wave(m.time * 6.7));
        Bones.grow(p, blast, k > 0 ? 1 : 0, .6f + .5f * k, k > 0 ? gust : 0);
        Bones.grow(p, point, k, k, k);
    }

    private static Paint bars(int cold) {
        Coat iron = Coat.plate(HollowArmour.BLACKED);
        Paint light = Coat.glow(cold, 200);
        return (f, x, y, z, u, v, w, h) -> (u % 2 == 0 ? light : iron).at(f, x, y, z, u, v, w, h);
    }

    private void halberd(Coat plate, Coat trim, Coat rime) {
        Model.Bone s = model.get("handR").bone("blade", 0, 0, 0);
        Coat steel = Coat.plate(STEEL), wood = Coat.shaft(Coat.ramp(0x4A3830));
        s.box(-1, -1, -26, 2, 2, 44, wood).over(-1, -1, -4, 2, 2, 7, .3, Coat.leather(DARK)).box(-1.5, -1.5, 17, 3, 3, 3, trim).over(-1, -1, -30, 2, 2, 12, .4, trim);
        // An axe with a beard on the edge side, a spike behind, and a point.
        s.cut(-1, -13, -34, 2, steel.ink("e", STEEL[5]),
                "     000    ",
                "    00000   ",
                "   000000000",
                "111111111111",
                "444444444444",
                "4444444444  ",
                "444444444   ",
                "4444444444  ",
                "e44444444444",
                "ee44444444ee",
                " eeeeeeeeee ");
        s.box(-1, -1, -40, 2, 2, 11, steel).box(-.5, -.5, -44, 1, 1, 4, steel.shade(1)).box(-1.4, -9, -29, 3, 3, 3, trim);
        s.box(-1, -1.8, -33, 2, 1, 3, rime);
        // And it gathers on the point.
        point = s.bone("gather", 0, 0, -42).joined().over(-.5, -.5, -4, 1, 1, 6, .15, Coat.glow(0xD6F2FF, 230)).over(-1, -1, -1, 2, 2, 2, .2, Coat.glow(HollowArmour.DRAUGHT, 170)).index;
        model.mark("tip", s, 0, -8, -33).mark("root", s, 0, -2, -22);
    }
}
