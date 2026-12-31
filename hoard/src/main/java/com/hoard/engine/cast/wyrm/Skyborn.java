package com.hoard.engine.cast.wyrm;

/** Our dragon grown: the sky is its own, and there is a fire in it. Eight pixels to a block, as the other great ones are. */
public final class Skyborn extends Kin {
    public Skyborn() {
        super(age());
    }

    private static Age age() {
        Age a = new Age();
        a.name = "skyborn";
        a.age = 4;
        a.grain = 8;
        a.high = 37;
        a.chest = new int[]{22, 23, 24};
        a.waist = new int[]{15, 16, 12};
        a.hips = new int[]{18, 18, 17};
        a.skull = new int[]{14, 11, 13};
        a.snout = new int[]{10, 7, 13};
        a.front = new int[]{19, 17, 4, 10, 8};
        a.back = new int[]{18, 16, 9, 11, 7};
        a.foot = new int[]{13, 13};
        a.necks = 9;
        a.link = 6;
        a.thick = 16;
        a.thin = 9;
        a.tails = 14;
        a.tailLink = 8;
        a.tailThick = 13;
        a.arm = 28;
        a.fore = 36;
        a.near = new double[]{42, 39, 34, 28};
        a.far = new double[]{52, 43, 32, 20};
        a.headY = 76;
        a.headZ = -60;
        return a;
    }
}
