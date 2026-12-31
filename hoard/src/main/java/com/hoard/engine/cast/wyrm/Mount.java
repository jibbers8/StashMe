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
        a.high = 28;
        a.chest = new int[]{16, 17, 18};
        a.waist = new int[]{12, 13, 11};
        a.hips = new int[]{14, 14, 14};
        a.skull = new int[]{12, 10, 11};
        a.snout = new int[]{8, 5, 10};
        a.front = new int[]{13, 12, 4, 7, 5};
        a.back = new int[]{13, 12, 8, 8, 5};
        a.foot = new int[]{9, 10};
        a.necks = 7;
        a.link = 5;
        a.thick = 11;
        a.thin = 8;
        a.tails = 11;
        a.tailLink = 6;
        a.tailThick = 10;
        a.arm = 20;
        a.fore = 25;
        a.near = new double[]{28, 26, 23, 19};
        a.far = new double[]{30, 25, 19, 12};
        a.headY = 56;
        a.headZ = -40;
        return a;
    }
}
