package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * An open cart on two high wheels, for an {@link Ox}, with a lamp on a pole at its front corner. {@link Motion#extra} says what is on it: one of
 * {@link #LOADS}, and 0 for nothing. Rolls by how far it has been pulled.
 */
public final class Wain extends Thing {
    public static final String[] LOADS = {"", "toll", "wax", "salt", "eels", "fish", "wood", "bride"};
    private final int left, right;
    private final int[] loads = new int[LOADS.length];

    public Wain() {
        super("wain");
        Coat plank = Coat.wood(Coat.ramp(0x8C6440)), dark = Coat.wood(Coat.ramp(0x54402E)), iron = Coat.plate(Coat.ramp(0x5E626C));
        Model.Bone b = model.root("hip", 0, 11, 2).bone("body", 0, 0, 0);
        b.box(-9, 0, -15, 18, 2, 32, plank).box(-11, -1.4, -1, 22, 2, 2, dark);
        // Rails, and between them one can see what there is.
        for (int i = -1; i <= 1; i += 2) {
            b.box(i * 8.5 - .5, 7, -15, 1, 2, 32, plank.shade(1));
            for (int k = 0; k < 5; k++) b.box(i * 8.5 - .5, 2, -14.5 + k * 7.5, 1, 5, 1, dark);
            b.box(i * 5.5 - 1, .2, -40, 2, 2, 26, dark);
        }
        b.box(-8, 7, 16, 16, 2, 1, plank.shade(1)).box(-8, 2, 16, 1, 5, 1, dark).box(7, 2, 16, 1, 5, 1, dark).box(-.5, 2, 16, 1, 5, 1, dark).box(-9, 2, -16, 18, 5, 1, plank);
        // The lamp, high enough to be seen over a hill.
        b.box(-8.5, 2, -16.5, 1, 24, 1, dark).box(-8.5, 25, -20.5, 1, 1, 5, iron);
        Model.Bone l = b.bone("lamp", -8, 25, -20);
        l.box(-.5, -2, -.5, 1, 2, 1, iron).box(-2, -3, -2, 4, 1, 4, iron).box(-1.5, -7, -1.5, 3, 4, 3, Coat.flat(0xFFF0B860, 0xFFF8CC78, 0xFFFFD88A, 0xFFFFE29C, 0xFFFFEEB4, 0xFFFFF6CC)).box(-2, -8, -2, 4, 1, 4, iron);
        model.mark("light", l, 0, -5, 0);
        wheel(b.bone("wheelR", 11, 0, 0), 0, plank, iron);
        wheel(b.bone("wheelL", -11, 0, 0), -1, plank, iron);

        stow(b, 0, 2, 0);
        // A bench with a good blanket over it, and boughs along the rails: somebody has gone to some trouble.
        Coat box = Coat.wood(Coat.ramp(0x6A4630)).edge(iron);
        Model.Bone x = b.bone("bride", 0, 2, 0);
        Coat rug = Coat.cloth(Coat.ramp(0x9A3A42)).edge(Coat.cloth(Coat.ramp(0xE0B860))), leaf = Coat.fur(Coat.ramp(0x4E7A48)).torn(2);
        x.box(-7, 0, -4, 14, 6, 7, rug).box(-7, 6, 1.6, 14, 7, 2, rug).box(-5, 0, 7, 10, 6, 7, box);
        for (int i = -1; i <= 1; i += 2) for (int k = 0; k < 4; k++) x.box(i * 8.5 - 1.5, 6 + k % 2, -14 + k * 7.6, 3, 3, 7, leaf).box(i * 8.5 - 1 + k % 2, 8.4, -12 + k * 7.6, 2, 2, 2, Coat.cloth(Coat.ramp(k % 2 == 0 ? 0xF0E4D8 : 0xE8A0A8)));
        ready();
        left = model.get("wheelL").index;
        right = model.get("wheelR").index;
        for (int i = 1; i < LOADS.length; i++) loads[i] = model.get(LOADS[i]).index;
        dangle("lamp", 0, -6, 0, 20, 2, 320, 50);
        size = new Size(1.5, 1.9, 1.5);
    }

    /** What there is to be had at the six holdings, each on a bone of its name: on a cart, or on the ground beside a fire. */
    static void stow(Model.Bone b, double ox, double oy, double oz) {
        Coat dark = Coat.wood(Coat.ramp(0x54402E)), iron = Coat.plate(Coat.ramp(0x5E626C)), rope = Coat.cloth(Coat.ramp(0xC2A876));
        Coat box = Coat.wood(Coat.ramp(0x6A4630)).edge(iron), cream = Coat.cloth(Coat.ramp(0xE6DCC4, .6)), wax = Coat.bone(Coat.ramp(0xEADCA8, .6)), barrel = Coat.wood(Coat.ramp(0x7A5A3A)).band(2, 1, iron), wicker = Coat.mail(Coat.ramp(0xB08A4E)), silver = Coat.plate(Coat.ramp(0x9FB4BC));
        Model.Bone x = b.bone("toll", ox, oy, oz);
        x.box(-6, 0, -10, 12, 8, 9, box).box(-1, 3, -11, 2, 3, 1, Coat.plate(Coat.ramp(0xC89A3E))).box(-7, 0, 2, 7, 6, 8, box).box(1, 0, 2, 6, 5, 9, 0, 12, 0, box);
        x = b.bone("wax", ox, oy, oz);
        for (int i = 0; i < 4; i++) for (int k = 0; k < 2; k++) {
            double z = -12 + i * 6.6, at = -7 + k * 7.4;
            x.box(at, 0, z, 6, 9, 5, wax.shade(i + k & 1)).over(at, 4, z, 6, 1, 5, .3, rope);
            for (int n = 0; n < 3; n++) x.box(at + 1 + n * 2, 9, z + 1 + n % 2 * 2, 1, 1, 1, dark);
        }
        x = b.bone("salt", ox, oy, oz);
        for (int i = 0; i < 7; i++) x.box(-7.4 + i % 2 * 7, i < 4 ? 0 : 5, -13 + i / 2 % 2 * 11 + (i < 4 ? 0 : 3), 8, 5, 10, 0, (i * 37 % 11) - 5, 0, cream.shade(-(i & 1))).box(-4.4 + i % 2 * 7, i < 4 ? 2 : 7, -14.2 + i / 2 % 2 * 11 + (i < 4 ? 0 : 3), 2, 2, 2, rope);
        x = b.bone("eels", ox, oy, oz);
        for (int i = 0; i < 4; i++) x.box(-7.5 + i % 2 * 8, 0, -12 + i / 2 * 11, 7, 11, 7, barrel).box(-8 + i % 2 * 8, 2, -12.5 + i / 2 * 11, 8, 7, 8, barrel);
        x = b.bone("fish", ox, oy, oz);
        for (int i = 0; i < 4; i++) {
            double at = -7.5 + i % 2 * 8, z = -12 + i / 2 * 12;
            x.box(at, 0, z, 7, 6, 9, wicker);
            for (int n = 0; n < 4; n++) x.box(at + .8 + n * 1.5, 5.4, z + 1 + n * 29 % 3, 1, 2, 6, 0, n * 17 % 9 - 4, 0, silver);
        }
        x = b.bone("wood", ox, oy, oz);
        Coat bark = Coat.shaft(Coat.ramp(0x5C4636)), cut = Coat.flat(Coat.ramp(0xD2AC74));
        for (int row = 0; row < 3; row++) for (int i = 0; i < 4 - row; i++) x.box(-7.6 + row * 2 + i * 4, row * 3.6, -14 + (row * 5 + i * 7) % 4, 4, 4, 30, bark.side(com.hoard.engine.model.Paint.NORTH, cut).side(com.hoard.engine.model.Paint.SOUTH, cut));
    }

    private static final java.util.Map<String, Model> ARMFULS = new java.util.HashMap<String, Model>();

    /** As much of it as one can carry, standing on the ground. */
    public static synchronized Model armful(String what) {
        Model m = ARMFULS.get(what);
        if (m != null) return m;
        ARMFULS.put(what, m = new Model("armful " + what, 16));
        Model.Bone b = m.root("root", 0, 0, 0);
        Coat dark = Coat.wood(Coat.ramp(0x54402E)), iron = Coat.plate(Coat.ramp(0x5E626C)), rope = Coat.cloth(Coat.ramp(0xC2A876)), brass = Coat.plate(Coat.ramp(0xC89A3E));
        if (what.equals("toll")) b.box(-7, 0, -4, 14, 9, 8, Coat.wood(Coat.ramp(0x6A4630)).edge(iron)).box(-1.5, 3, -5, 3, 4, 1, brass).over(-7, 6, -4, 14, 1, 8, .4, iron);
        else if (what.equals("wax")) {
            Coat wax = Coat.bone(Coat.ramp(0xEADCA8, .6));
            for (int i = 0; i < 3; i++) {
                b.box(-8 + i * 5.4, 0, -3, 5, 11, 6, wax.shade(i % 2));
                for (int n = 0; n < 3; n++) b.box(-7 + i * 5.4 + n * 1.4, 11, -2 + n % 2 * 2, 1, 1, 1, dark);
            }
            b.over(-8, 5, -3, 16, 1, 6, .4, rope);
        } else if (what.equals("salt")) b.box(-7, 0, -4, 14, 6, 9, Coat.cloth(Coat.ramp(0xE6DCC4, .6))).box(-5.5, 5.5, -3, 11, 2, 7, Coat.cloth(Coat.ramp(0xD8CDB2, .6))).box(6.5, 1.5, -1, 3, 3, 3, rope);
        else if (what.equals("eels")) b.box(-5, 0, -6, 10, 12, 12, Coat.wood(Coat.ramp(0x7A5A3A)).band(2, 1, iron)).box(-6, 2, -5, 12, 8, 10, Coat.wood(Coat.ramp(0x7A5A3A)).band(2, 1, iron));
        else if (what.equals("fish")) {
            b.box(-7, 0, -4, 14, 6, 9, Coat.mail(Coat.ramp(0xB08A4E)));
            for (int n = 0; n < 5; n++) b.box(-6 + n * 2.5, 5, -3, 2, 2, 7, 0, n * 17 % 21 - 10, 0, Coat.plate(Coat.ramp(0x9FB4BC)));
        } else {
            Coat bark = Coat.shaft(Coat.ramp(0x5C4636)), cut = Coat.flat(Coat.ramp(0xD2AC74));
            for (int row = 0; row < 3; row++) for (int i = 0; i < 3 - row; i++) b.box(-11 + (row * 5 + i * 7) % 3, row * 3.7, -6 + row * 2 + i * 4, 21, 4, 4, bark.side(com.hoard.engine.model.Paint.EAST, cut).side(com.hoard.engine.model.Paint.WEST, cut));
        }
        return m.done();
    }

    /** What the number is for that, in {@link Motion#extra}. */
    public static int load(String what) {
        for (int i = 0; i < LOADS.length; i++) if (LOADS[i].equals(what)) return i;
        return 0;
    }

    private static void wheel(Model.Bone b, double x, Coat wood, Coat iron) {
        b.cut(x, -11, -11, 1, wood.ink("ih", 0x6E727C, 0x54402E),
                "       iiiiiiii       ",
                "     iii444444iii     ",
                "    ii4444444444ii    ",
                "   i444  33  33444i   ",
                "  i443   33  33 344i  ",
                " ii43    3333    34ii ",
                " i43 3   3333   3 34i ",
                "ii4  333  33  333  4ii",
                "i44   333 33 333   44i",
                "i4      33hh33      4i",
                "i4 33333hhhhhh33333 4i",
                "i4 33333hhhhhh33333 4i",
                "i4      33hh33      4i",
                "i44   333 33 333   44i",
                "ii4  333  33  333  4ii",
                " i43 3   3333   3 34i ",
                " ii43    3333    34ii ",
                "  i443   33  33 344i  ",
                "   i444  33  33444i   ",
                "    ii4444444444ii    ",
                "     iii444444iii     ",
                "       iiiiiiii       ");
        b.box(x - .8, -1.5, -1.5, 3, 3, 3, iron);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        float turn = (float) (m.walked / .69 % (2 * Math.PI)), jolt = Math.min(1, Math.abs(m.forward));
        p.set[left * 9] -= turn;
        p.set[right * 9] -= turn;
        float t = m.walked * 1.1f;
        turn(p, hip, wave(t * .6) * 1 * jolt, 0, wave(t * .41) * 1.5 * jolt);
        move(p, hip, 0, Math.abs(wave(t)) * .3 * jolt, 0);
        int on = Math.round(m.extra);
        for (int i = 1; i < loads.length; i++) if (i != on) for (int k = 6; k < 9; k++) p.set[loads[i] * 9 + k] = .001f;
    }
}
