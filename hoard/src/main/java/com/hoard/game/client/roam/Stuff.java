package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.ramp;

/** Things that stand about in the {@link Play}s and are nobody. Sixteen pixels to a block, x to the right, -z ahead. */
public final class Stuff {
    private static final int[] OAK = ramp(0x6B4A2C), ASH = ramp(0x8E7350), IRON = ramp(0x5A5E6A), DARK = ramp(0x2C2830), FELT = ramp(0x6E4A34), STRAW = ramp(0xC2A250), SACK = ramp(0x9A8458), RED = ramp(0x8E2F28), LINEN = ramp(0xCFC4A4), BONE = ramp(0xD8CBA0), WAX = ramp(0xE9DDBE);
    private static final Map<String, Model> MADE = new HashMap<String, Model>();
    final Pose pose;
    final Stage.Actor actor;
    double x, y, z;
    float yaw, pitch, roll;
    boolean gone;

    Stuff(String what, double x, double y, double z, float yaw) {
        pose = new Pose(of(what)).clear().settle();
        actor = new Stage.Actor(pose);
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    /** Something made on the spot. With yaw 180 its x and z are those of the world. */
    Stuff(Model made, double x, double y, double z, float yaw) {
        pose = new Pose(made).clear().settle();
        actor = new Stage.Actor(pose);
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    void show(Stage s) {
        if (gone) return;
        actor.at(x, y, z, yaw);
        actor.pitch = pitch;
        actor.roll = roll;
        s.actors.add(actor);
    }

    /** A clod of chalk for every one of these blocks, x y z from the middle, eight pixels to a block. */
    static Model chalk(String name, java.util.List<double[]> at) {
        Model m = new Model(name, 8);
        Model.Bone r = m.root("root", 0, 0, 0);
        Coat white = Coat.flat(ramp(0xDDD8C8));
        for (double[] a : at) r.over(a[0] * 8 - 4, a[1] * 8 - 7, a[2] * 8 - 4, 8, 8, 8, .15, white);
        return m.done();
    }

    public static Model of(String what) {
        Model m = MADE.get(what);
        if (m == null) MADE.put(what, m = make(what).done());
        return m;
    }

    private static Model make(String what) {
        Model m = new Model(what, what.startsWith("stone:") ? 40 : 16);
        Model.Bone r = m.root("root", 0, 0, 0);
        Coat oak = Coat.wood(OAK), ash = Coat.wood(ASH), iron = Coat.plate(IRON), dark = Coat.flat(DARK);
        if (what.equals("cart")) {
            // A pedlar's: two wheels, two shafts, and rather more on it than it was made for.
            Model.Bone b = r.bone("bed", 0, 13, 0);
            b.box(-9, 0, -14, 18, 2, 28, oak).box(-10, 2, -14, 1, 6, 28, ash).box(9, 2, -14, 1, 6, 28, ash).box(-9, 2, 13, 18, 6, 1, ash).box(-9, 2, -14, 18, 4, 1, ash);
            for (int i = -1; i <= 1; i += 2) b.box(i * 8 - 1, 0, -34, 2, 2, 22, ash).box(i * 9.5 - .5, -1, -1.5, 1, 3, 3, iron);
            Coat sack = Coat.cloth(SACK), red = Coat.cloth(RED);
            b.box(-7, 2, -2, 7, 8, 9, 0, 12, 0, sack).box(1, 2, 2, 7, 6, 8, 0, -8, 0, Coat.cloth(ramp(0x5C6B4A))).box(-5, 2, -11, 11, 5, 7, 0, 4, 0, oak).box(-4, 7, -10, 9, 1, 5, 0, 4, 0, iron);
            b.box(-6, 9, 3, 12, 3, 5, 0, -6, 8, red).box(-1, 8, -4, 4, 9, 4, 6, 0, 10, Coat.wood(ramp(0x7A5A38)));
            // Pots on a line, for the noise.
            for (int i = 0; i < 3; i++) b.box(10, 1 - i % 2, -10 + i * 8, 2, 4, 4, Coat.plate(ramp(i == 1 ? 0xA8683A : 0x6A6E78))).box(10.5, 5 - i % 2, -8.5 + i * 8, 1, 2, 1, dark);
            wheel(b.bone("wheelR", 11.5, -2, 0), ash, iron);
            wheel(b.bone("wheelL", -11.5, -2, 0), ash, iron);
        } else if (what.equals("wheel")) wheel(r.bone("wheel", 0, 11, 0), ash, iron);
        else if (what.equals("hat")) {
            r.box(-5, 0, -5, 10, 1, 10, Coat.cloth(FELT)).box(-3, 1, -3, 6, 4, 6, Coat.cloth(FELT)).over(-3, 1, -3, 6, 1, 6, .3, Coat.flat(RED));
        } else if (what.equals("bowl")) {
            // The hat the other way up.
            r.box(-3, 0, -3, 6, 1, 6, Coat.cloth(FELT)).box(-4, 1, -4, 8, 3, 1, Coat.cloth(FELT)).box(-4, 1, 3, 8, 3, 1, Coat.cloth(FELT)).box(-4, 1, -3, 1, 3, 6, Coat.cloth(FELT)).box(3, 1, -3, 1, 3, 6, Coat.cloth(FELT));
            r.box(-6, 4, -6, 12, 1, 2, Coat.cloth(FELT)).box(-6, 4, 4, 12, 1, 2, Coat.cloth(FELT)).box(-6, 4, -4, 2, 1, 8, Coat.cloth(FELT)).box(4, 4, -4, 2, 1, 8, Coat.cloth(FELT));
            r.bone("coins", 0, 1, 0).box(-2, 0, -2, 2, 1, 2, Coat.flat(ramp(0xD9A441, 1.1))).box(0, 0, 0, 2, 1, 2, Coat.flat(ramp(0xD9A441, 1.1)));
        } else if (what.equals("coffin")) {
            r.box(-6, 0, -16, 12, 9, 32, oak).box(-7, 1, -8, 14, 7, 10, oak);
            for (int i = 0; i < 3; i++) r.over(-6, 0, -14 + i * 13, 12, 9, 1, .4, iron);
            Model.Bone lid = r.bone("lid", -6, 9, 0);
            lid.box(0, 0, -16, 12, 2, 32, oak.shade(1)).box(-1, 0, -8, 14, 2, 10, oak.shade(1)).box(5, 2, -12, 2, 1, 14, iron).box(2, 2, -8, 8, 1, 2, iron);
            // Whoever is in it, as far as he comes out.
            Model.Bone h = r.bone("him", 0, 4, -10);
            Coat bone = Coat.flat(BONE).ink("k", 0x14100F).ink("t", 0xEDE3C0);
            h.box(-3, 0, -3, 6, 5, 6, bone.on(Paint.NORTH, 0, 0, "......", ".kk.kk", ".kk.kk", "..kk..", ".tktk.")).box(-2, -1, -2.6, 4, 1, 4, bone).box(-1, -3, 0, 2, 2, 2, bone);
        } else if (what.equals("purse")) {
            r.box(-2.5, 0, -2, 5, 4, 4, Coat.leather(RED)).box(-1, 4, -1, 2, 2, 2, Coat.leather(RED)).box(-1.5, 3.6, -1.5, 3, 1, 3, Coat.flat(ramp(0xD9A441)));
        } else if (what.equals("scarecrow")) {
            Coat straw = Coat.fur(STRAW), coat = Coat.cloth(ramp(0x3E4A5A)).torn(1), sack = Coat.cloth(SACK).ink("k", 0x1B1510);
            // On a pole as high as that he can see over the corn, and we can see him.
            r.box(-1, 0, -1, 2, 42, 2, ash);
            Model.Bone b = r.bone("body", 0, 27, 0);
            b.box(-5, 0, -3, 10, 12, 6, coat).box(-6, -5, -3.5, 12, 6, 7, coat.torn(3)).box(-2, -8, -1.5, 4, 4, 3, straw);
            for (int i = -1; i <= 1; i += 2) {
                Model.Bone a = b.side(i, "arm", 5, 10.5, 0);
                a.box(0, -1.5, -1.5, 9, 3, 3, coat).box(9, -1, -1, 3, 2, 2, straw).box(11, -2, -.5, 2, 1, 1, straw).box(11, 1, -.5, 2, 1, 1, straw);
                a.box(1, -5, -.5, 7, 4, 1, coat.torn(3));
            }
            Model.Bone h = b.bone("head", 0, 12, 0);
            h.box(-3.5, 0, -3.5, 7, 7, 7, sack.on(Paint.NORTH, 0, 0, ".......", ".......", ".kk.kk.", ".kk.kk.", ".......", ".k.k.k.", "..k.k..")).box(-3, -1.5, -3, 6, 2, 6, straw);
            h.box(-6, 6, -6, 12, 1, 12, Coat.fur(ramp(0x7A6236))).box(-3, 7, -3, 6, 4, 6, 6, 0, 4, Coat.fur(ramp(0x7A6236))).over(-3, 7, -3, 6, 1, 6, .3, Coat.flat(RED));
        } else if (what.equals("helmet")) {
            // Put down, or fallen; it is hard to say. The moss has not got to it yet.
            Coat steel = Coat.plate(ramp(0x8E97A3, 1.1));
            r.box(-5, 0, -5, 10, 8, 10, steel.ink("k", 0x14100F).on(Paint.NORTH, 0, 2, "..........", ".kkkk.kkkk", "..........", "...k..k...", "...k..k...")).box(-4, 8, -4, 8, 2, 8, steel).box(-.5, 9, -4, 1, 2, 9, iron).box(-1, 10, -1, 2, 4, 7, Coat.cloth(RED)).box(-5.5, 0, -6, 11, 1, 2, iron);
        } else if (what.equals("stall")) {
            // The tail of the cart, on two barrels' worth of legs, and her second best cloth.
            r.box(-25, 11, -6, 50, 2, 12, oak).over(-20, 11, -6, 40, 2, 12, .4, Coat.cloth(LINEN)).box(-20, 6, -6.5, 40, 5, 1, Coat.cloth(LINEN)).box(-20, 5, -6.6, 40, 1, 1, Coat.cloth(RED));
            for (int i = 0; i < 4; i++) r.box(i % 2 * 42 - 23, 0, i / 2 * 8 - 5, 3, 11, 2, oak);
        } else if (what.equals("flask")) {
            Coat glass = Coat.flat(ramp(0x9E3430, 1.1));
            r.box(-3, 0, -3, 6, 6, 6, glass).box(-2, 6, -2, 4, 2, 4, glass).box(-1, 8, -1, 2, 2, 2, oak).over(-3, 3, -3, 6, 1, 6, .3, iron);
        } else if (what.equals("jar")) {
            // There is a small evening in it. It is not this one.
            r.box(-3.5, 0, -3.5, 7, 1, 7, iron).box(-3, 1, -3, 6, 7, 6, Coat.glow(0x7FA8D8, 90)).box(-1, 3, -1, 2, 2, 2, Coat.glow(0xFFD88A, 255)).box(-3.5, 8, -3.5, 7, 2, 7, oak);
        } else if (what.equals("book")) {
            r.box(-4, 0, -5, 8, 1, 10, Coat.cloth(RED)).box(-3.5, 1, -4.5, 7, 2, 9, Coat.cloth(LINEN)).box(-4, 3, -5, 8, 1, 10, Coat.cloth(RED)).box(1, 1, -6, 1, 1, 2, Coat.cloth(STRAW));
        } else if (what.equals("leaf")) {
            // A door's.
            r.box(0, 0, -1, 15, 31, 2, Coat.wood(ramp(0x4E6A62))).box(0, 4, -1.5, 13, 2, 3, iron).box(0, 24, -1.5, 13, 2, 3, iron).box(12, 14, -2.5, 2, 2, 5, Coat.plate(ramp(0xB98A3A)));
            for (int i = 1; i < 4; i++) r.box(i * 4 - .5, 0, -1.2, 1, 31, 2, Coat.flat(ramp(0x34463F)));
        } else if (what.equals("key")) {
            Coat brass = Coat.flat(ramp(0xB98A3A, 1.1));
            r.box(-2, 0, 2, 4, 1, 1, brass).box(-2, 0, 5, 4, 1, 1, brass).box(-2, 0, 3, 1, 1, 2, brass).box(1, 0, 3, 1, 1, 2, brass).box(-.5, 0, -4, 1, 1, 6, brass).box(.5, 0, -4, 2, 1, 1, brass).box(.5, 0, -2, 1, 1, 1, brass);
        } else if (what.equals("lantern")) {
            r.box(-2.5, 0, -2.5, 5, 1, 5, iron).box(-2.5, 7, -2.5, 5, 1, 5, iron).box(-1.5, 8, -1.5, 3, 1, 3, iron).box(-.5, 9, -.5, 1, 3, 1, dark);
            for (int i = 0; i < 4; i++) r.box(i % 2 * 4 - 2.5, 1, i / 2 * 4 - 2.5, 1, 6, 1, iron);
            r.bone("flame", 0, 1, 0).box(-1, 0, -1, 2, 2, 2, Coat.flat(WAX)).box(-1, 2, -1, 2, 3, 2, Coat.glow(0xFFC46A, 255));
        } else if (what.equals("boat")) {
            Coat hull = Coat.wood(ramp(0x4A5A5E)), in = Coat.wood(ramp(0x7A6A4C));
            r.box(-8, 0, -18, 16, 6, 36, in).box(-9, 1, -18, 1, 9, 36, hull).box(8, 1, -18, 1, 9, 36, hull).box(-8, 1, 18, 16, 9, 1, hull);
            r.box(-7, 1, -21, 14, 9, 3, hull).box(-4, 1, -25, 8, 10, 4, hull).box(-1, 2, -28, 2, 8, 3, hull).box(-8, 8, 6, 16, 1, 5, in).box(-8, 8, -9, 16, 1, 5, in).box(-9.5, 10, -18, 2, 1, 36, ash).box(7.5, 10, -18, 2, 1, 36, ash);
            for (int i = -1; i <= 1; i += 2) r.side(i, "oar", 9, 11, 0).box(-6, -.5, -.5, 28, 1, 1, ash).box(22, -1.5, -.5, 8, 3, 1, ash);
        } else if (what.equals("ice")) {
            Paint cold = (f, x, y, z, u, v, w, h) -> {
                int k = Coat.pick(x >> 1, y >> 1, z >> 1, 9);
                return k < 1 ? 0xFFE9FAFF : k < 4 ? 0xFF9CCFE2 : k < 7 ? 0xFF7DB6D0 : 0xFF5E98BA;
            };
            // Up to the chest, and standing up here and there where it ran.
            r.box(-9, 0, -8, 18, 9, 16, cold).box(-7, 9, -7, 14, 6, 13, cold).box(-10, 0, -5, 3, 14, 6, cold).box(6, 0, -9, 4, 17, 5, cold).box(-4, 15, 1, 8, 5, 5, cold).box(4, 0, 6, 5, 11, 4, cold);
        } else if (what.equals("notch")) r.box(-.5, -3, -.4, 1, 6, 1, Coat.flat(ramp(0xD8B27C))).box(-.5, -5, -.4, 1, 1, 1, Coat.flat(ramp(0xA8743A)));
        else if (what.equals("candle")) r.box(-1, 0, -1, 2, 5, 2, Coat.flat(WAX)).box(-2, 0, -2, 4, 1, 4, iron).bone("flame", 0, 5, 0).box(-.5, 0, -.5, 1, 2, 1, Coat.glow(0xFFD070, 255));
        else if (what.equals("sack")) r.box(-5, 0, -4, 10, 11, 8, 0, 0, 0, Coat.cloth(SACK)).box(-3, 11, -2, 6, 3, 4, Coat.cloth(SACK)).box(-2, 13, -5, 1, 7, 2, 24, 0, 20, iron).box(3, 9, 0, 2, 6, 2, -10, 0, -24, Coat.flat(BONE)).over(-3, 10, -2, 6, 1, 4, .4, Coat.leather(RED));
        else if (what.equals("button")) r.box(-1, 0, -1, 2, 1, 2, Coat.flat(ramp(0xD9B45A, 1.1)).ink("k", 0x3A2A14).on(Paint.UP, 0, 0, "k.", ".k"));
        else if (what.equals("nut")) r.box(-1, 0, -1, 2, 2, 2, Coat.flat(ramp(0x8A5428))).box(-1, 2, -1, 2, 1, 2, Coat.flat(ramp(0x5A4430)));
        else if (what.equals("drum")) {
            r.box(-6, 0, -5, 12, 11, 10, oak).box(-5, 0, -6, 10, 11, 12, oak).over(-6, 1, -6, 12, 1, 12, .2, iron).over(-6, 8, -6, 12, 1, 12, .2, iron).box(-6, 11, -5, 12, 1, 10, Coat.leather(ramp(0xC8A878))).box(-5, 11, -6, 10, 1, 12, Coat.leather(ramp(0xC8A878)));
        } else if (what.startsWith("stone:")) {
            String[] w = what.split(":");
            int row = -4;
            for (int i = 1; i < w.length; i++) for (String l : wrap(w[i])) {
                carve(r, l, row);
                row -= 8;
            }
        } else r.box(-2, 0, -2, 4, 1, 3, Coat.flat(LINEN));
        return m;
    }

    // ---- cut into stone

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_";
    /** Three wide and five high, a row in every three bits. */
    private static final int[] CUT = {
            0b010101111101101, 0b110101110101110, 0b011100100100011, 0b110101101101110, 0b111100110100111, 0b111100110100100, 0b011100101101011, 0b101101111101101, 0b111010010010111, 0b001001001101010, 0b101101110101101, 0b100100100100111, 0b101111111101101,
            0b110101101101101, 0b010101101101010, 0b110101110100100, 0b010101101111011, 0b110101110101101, 0b011100010001110, 0b111010010010010, 0b101101101101111, 0b101101101101010, 0b101101111111101, 0b101101010101101, 0b101101010010010, 0b111001010100111,
            0b010101101101010, 0b010110010010111, 0b110001010100111, 0b110001010001110, 0b101101111001001, 0b111100110001110, 0b011100110101010, 0b111001010010010, 0b010101010101010, 0b010101011001110, 0b000000000000111};

    /** No line longer than the stone is wide. */
    private static java.util.List<String> wrap(String s) {
        java.util.List<String> l = new java.util.ArrayList<String>();
        while (s.length() > 9) {
            int at = s.lastIndexOf(' ', 9);
            if (at < 1) at = 9;
            l.add(s.substring(0, at).trim());
            s = s.substring(at).trim();
        }
        l.add(s);
        return l;
    }

    private static void carve(Model.Bone r, String s, int top) {
        Coat dark = Coat.flat(ramp(0x24222A));
        int from = -(s.length() * 4 - 1) / 2;
        for (int i = 0; i < s.length(); i++) {
            int n = LETTERS.indexOf(s.charAt(i));
            if (n < 0) continue;
            for (int k = 0; k < 15; k++) if ((CUT[n] >> 14 - k & 1) == 1) r.box(-(from + i * 4 + k % 3) - 1, top - k / 3, -.5, 1, 1, 1, dark);
        }
    }

    private static void wheel(Model.Bone w, Coat ash, Coat iron) {
        w.box(-1.5, -2, -2, 3, 4, 4, iron);
        for (int i = 0; i < 4; i++) w.box(-.5, -10, -1, 1, 20, 2, i * 45, 0, 0, ash);
        // Eight pieces of rim, shod.
        for (int i = 0; i < 8; i++) {
            Model.Bone p = w.bone("rim" + i, 0, 0, 0).turned(i * 45, 0, 0);
            p.box(-1, 8.6, -4.5, 2, 2, 9, ash).box(-1, 10.4, -4.6, 2, 1, 9, iron);
        }
    }
}
