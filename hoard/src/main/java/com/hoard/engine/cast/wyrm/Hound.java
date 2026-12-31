package com.hoard.engine.cast.wyrm;

/** Our dragon at the second age: as big as a wolfhound, all legs and good intentions, and there is spring in it. */
public final class Hound extends Kin {
    public Hound() {
        super(age());
    }

    private static Age age() {
        Age a = new Age();
        a.name = "hound";
        a.age = 2;
        a.grain = 16;
        a.high = 18;
        a.chest = new int[]{10, 11, 12};
        a.waist = new int[]{7, 8, 7};
        a.hips = new int[]{9, 9, 9};
        a.skull = new int[]{10, 8, 8};
        a.snout = new int[]{6, 4, 5};
        // Upper, lower, foot; how thick above and below.
        a.front = new int[]{8, 8, 3, 5, 3};
        a.back = new int[]{8, 8, 5, 5, 3};
        a.foot = new int[]{6, 7};
        a.necks = 4;
        a.link = 4;
        a.thick = 7;
        a.thin = 5;
        a.tails = 9;
        a.tailLink = 4;
        a.tailThick = 6;
        a.arm = 9;
        a.fore = 11;
        a.near = new double[]{13, 12, 10};
        a.far = new double[]{12, 10, 7};
        a.headY = 32;
        a.headZ = -21;
        return a;
    }
}
