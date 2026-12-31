package com.hoard.engine.cast.wyrm;

/** Our dragon at the third age: as big as a horse and prouder than one, saddled, with the cold lights of the dead down its sides. */
public final class Mount extends Kin {
    public Mount() {
        super(age());
    }

    private static Age age() {
        Age a = new Age();
        a.name = "mount";
        a.age = 3;
        a.grain = 16;
        a.high = 33;
        a.chest = new int[]{14, 18, 19};
        a.waist = new int[]{9, 11, 13};
        a.hips = new int[]{12, 13, 13};
        a.skull = new int[]{11, 9, 11};
        a.snout = new int[]{7, 5, 11};
        a.front = new int[]{16, 15, 4, 6, 4};
        a.back = new int[]{16, 15, 9, 8, 4};
        a.foot = new int[]{8, 9};
        a.necks = 8;
        a.link = 5;
        a.thick = 10;
        a.thin = 6;
        a.tails = 12;
        a.tailLink = 6;
        a.tailThick = 7;
        a.arm = 20;
        a.fore = 25;
        a.near = new double[]{28, 26, 23, 19};
        a.far = new double[]{30, 25, 19, 12};
        a.headY = 69;
        a.headZ = -38;
        return a;
    }
}
