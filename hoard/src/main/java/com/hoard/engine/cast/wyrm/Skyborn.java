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
        a.high = 26;
        a.chest = new int[]{18, 20, 21};
        a.waist = new int[]{13, 14, 12};
        a.hips = new int[]{16, 15, 15};
        a.skull = new int[]{13, 10, 12};
        a.snout = new int[]{9, 6, 13};
        a.front = new int[]{13, 11, 4, 8, 6};
        a.back = new int[]{13, 11, 7, 9, 6};
        a.foot = new int[]{10, 11};
        a.necks = 8;
        a.link = 6;
        a.thick = 13;
        a.thin = 8;
        a.tails = 13;
        a.tailLink = 8;
        a.tailThick = 11;
        a.arm = 23;
        a.fore = 30;
        a.near = new double[]{36, 33, 29, 24};
        a.far = new double[]{44, 36, 27, 17};
        a.headY = 56;
        a.headZ = -52;
        return a;
    }
}
