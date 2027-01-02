package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Somebody you can talk to. The body, the face, hair, clothes and gestures all come from here in pieces, and {@link People} says who has
 * which. Faces are read from a pace away, so the eyes shut, the brows go up and down and the chin moves.
 */
public class Person extends Human {
    /** A line on the end of a rod, the rod, and how far the rod bows before the line begins. */
    int line = -1, rodR = -1;
    float slack;
    static final int PALE = 0xDDA883, FAIR = 0xCF9670, TAN = 0xB57C54, BROWN = 0xA06C4A, DARK_SKIN = 0x80543A;
    protected Coat skin;
    protected int[] flesh;
    /** How big the chest is, how thick an arm, how long each half of it, how high the shoulders are and how far out. */
    protected int w, h, d, thick;
    protected double half, up, out;
    /** Gestures are written for somebody whose shoulder is 8.5 up, and made bigger or smaller to fit. */
    protected double k;
    /** Which hand is free to talk with: "R" or "L", and which side that is. */
    private String free = "R";
    /** Which leg bears it when nothing happens, -1 the left to 1 the right, and how far its eyes are shut of an evening, 0 to 1. */
    protected float poise, heavy;
    /** Has something standing on its head, and keeps that level whatever the rest of it does. */
    protected boolean level;

    protected Person(String name, int flesh) {
        super(name);
        this.flesh = Coat.ramp(flesh, .7);
        skin = Coat.skin(this.flesh);
        hunch = 1;
        readyHunch = 5;
        restless = 1;
    }

    // ---- the body

    /** high: the hips; w, h, d: the chest; thick: an arm; stoop: how far forward the head is. */
    protected Person shape(double high, int w, int h, int d, int thick, double stoop) {
        this.w = w;
        this.h = h;
        this.d = d;
        this.thick = thick;
        out = w / 2.0 + thick / 2.0;
        up = h - thick / 2.0;
        half = (h + 1.6) / 2.0;
        k = up / 8.5;
        joints(high, w * .26, 2, out, up, half, half, h, -stoop);
        return this;
    }

    /** Legs so thick in these, and boots so high up the shin. */
    protected Person legs(int thick, Coat hose, Coat boots, int bootHigh) {
        double high = hipBone.y, l = (high - 1.5) / 2;
        int n = (int) Math.ceil(l);
        both("leg", b -> b.box(-thick / 2.0, -n, -thick / 2.0, thick, n + 1, thick, hose));
        both("shin", b -> {
            b.box(-thick / 2.0, -n, -thick / 2.0, thick, n, thick, hose.shade(-1));
            if (bootHigh > 0) b.over(-thick / 2.0, -n, -thick / 2.0, thick, bootHigh, thick, .4, boots).over(-thick / 2.0, bootHigh - n - 1, -thick / 2.0, thick, 1, thick, .6, boots.shade(1));
        });
        both("foot", b -> b.box(-thick / 2.0 - .2, -1.5, -thick / 2.0 - 2, thick, 3, thick + 2, boots).over(-thick / 2.0 - .2, -1.5, -thick / 2.0 - 2, thick, 1, thick + 2, .2, boots.shade(-2)));
        return this;
    }

    /** What is on the chest, and what is on the hips. */
    protected Person top(Coat shirt, Coat hips) {
        chestBone.box(-w / 2.0, 0, -d / 2.0, w, h, d, shirt);
        hipBone.box(-w / 2.0 + .5, -2, -d / 2.0 + .1, w - 1, 5, d, hips);
        chestBone.box(-1.5, h - .5, -1.5, 3, 1, 3, skin.shade(-1));
        return this;
    }

    /** Sleeves, down to the wrist, or rolled to the elbow, and bare hands. */
    protected Person sleeves(Coat sleeve, boolean rolled) {
        int n = (int) Math.ceil(half);
        both("arm", b -> b.box(-thick / 2.0, -n, -thick / 2.0, thick, n + thick / 2, thick, sleeve));
        both("fore", b -> {
            b.box(-thick / 2.0, -n + 1, -thick / 2.0, thick, n, thick, rolled ? skin : sleeve);
            if (rolled) b.over(-thick / 2.0, -1, -thick / 2.0, thick, 2, thick, .5, sleeve.shade(1));
            else b.over(-thick / 2.0, -n + 1, -thick / 2.0, thick, 2, thick, .35, sleeve.shade(1));
        });
        int s = Math.max(3, thick);
        both("hand", b -> b.box(-s / 2.0, -s / 2.0, -s / 2.0, s, s, s, skin.on(Paint.NORTH, 0, 0, s == 3 ? new String[]{"...", "1.1"} : new String[]{"....", "1.1.", "1.1."})));
        return this;
    }

    /** Thumbs, for whoever has nothing on over their hands. After the sleeves. */
    protected Person thumbs() {
        double s = Math.max(3, thick) / 2.0;
        both("hand", b -> b.box(-s - .5, -.9, -s + .3, 1, 2, 1, skin.shade(1)));
        return this;
    }

    protected Person belt(Coat leather, int buckle) {
        hipBone.over(-w / 2.0 + .5, 1.2, -d / 2.0 + .1, w - 1, 2, d, .55, leather.ink("b", buckle).on(Paint.NORTH, (w - 1) / 2 - 1, 0, "bb", "bb"));
        return this;
    }

    /** An apron from the belt down, and a bib if up is more than 0. */
    protected Person apron(Coat cloth, int wide, int down, int bib) {
        if (bib > 0) chestBone.over(-wide / 2.0 + 1, 0, -d / 2.0 - .4, wide - 2, bib, 1, .15, cloth).box(-wide / 2.0 + 1, bib, -d / 2.0 - .3, 1, h - bib, 1, cloth.shade(-1)).box(wide / 2.0 - 2, bib, -d / 2.0 - .3, 1, h - bib, 1, cloth.shade(-1));
        Model.Bone a = (model.has("skirt") ? model.get("skirt") : hipBone).bone("apron", 0, model.has("skirt") ? 0 : 1.5, model.has("skirt") ? -.8 : -d / 2.0 - .7);
        a.over(-wide / 2.0, -down, -.5, wide, down, 1, .1, cloth);
        hipBone.over(-w / 2.0 + .5, 2, -d / 2.0 + .1, w - 1, 1, d, .75, cloth.shade(-1));
        return this;
    }

    /** A long skirt or a gown. */
    protected Person gown(Coat cloth, int down) {
        skirts(cloth, w, d + 1, down);
        return this;
    }

    // ---- the face

    /** Ages of {@link #face} from 3 on: nobody grows old like anybody else. Fine bones; a hawk; dry as paper; merry; out in all weathers; stern; worn thin. */
    static final int OLD = 3, FINE = 4, KEEN = 5, DRY = 6, MERRY = 7, WEATHERED = 8, STERN = 9, WORN = 10, KINDS = 8;

    /**
     * For each of those its face, its lips, and its brows: how high, how long, how far their outer ends hang, how far they stand out. s and t are soft
     * shades, h a light one. What is old is where the shadow lies, not lines: at this size a line is a brick.
     */
    private static final Object[][] AGED = {
            {new String[]{"........", "........", "........", ".ss..ss.", ".we..ew.", ".s....s.", "s.kkkk.s", "........"}, "llll", 5.3, 3, 4., 0.},
            {new String[]{"........", "........", "........", ".we..ew.", ".we..ew.", ".ss..ss.", "h.kkkk.h", "........"}, ".ll.", 6., 2, 9., -.1},
            {new String[]{"........", "........", "........", ".ss..ss.", ".we..ew.", "hh....hh", "s.kkkk.s", ".s....s."}, "llll", 5.1, 3, -9., .15},
            {new String[]{"........", "........", "........", ".ss..ss.", "swe..ews", "ttt..ttt", "tskkkkst", "s......s"}, "llll", 6.2, 2, 15., -.1},
            {new String[]{"........", "........", "........", ".we..ew.", "swe..ews", "srr..rrs", ".rkkkkr.", "........"}, "llll", 6.1, 3, 12., .5},
            {new String[]{"........", "........", "........", "ssssssss", "swe..ews", ".rs..sr.", "s.kkkk.s", "s......s"}, "llll", 5., 3, 2., .45},
            {new String[]{"........", "........", "...ss...", ".ts..st.", ".we..ew.", ".s....s.", "..kkkk..", "s......s"}, "llll", 5.2, 3, -5., .3},
            {new String[]{"........", "........", "........", "tssttsst", ".we..ew.", "tts..stt", "ttkkkktt", ".s....s."}, ".lll", 5.5, 2, 13., 0.},
    };

    private static int between(int a, int b, double k) {
        int r = 0xFF;
        for (int i = 16; i >= 0; i -= 8) r = r << 8 | (int) Math.round((a >> i & 255) * (1 - k) + (b >> i & 255) * k);
        return r;
    }

    /** Eyes this colour under brows this colour. age 0 a child, 1 young, 2 not, 3 old, and one of its own way of being that from 4 on. */
    protected Person face(int eye, int brow, int age, int noseWide, int noseLong) {
        int[] f = flesh;
        boolean old = age >= OLD;
        Object[] own = old ? AGED[age - OLD] : null;
        // Here no blotches, which at this size are bricks: lighter at the forehead and darker at the chin, and the rest is what age has put there.
        int[] down = {between(f[3], f[4], .55), between(f[3], f[4], .3), f[3], f[3], f[3], f[3], between(f[3], f[2], .2), between(f[3], f[2], .6)};
        Coat calm = skin.side(Paint.NORTH, (s, x, y, z, u, v, w, h) -> h == 8 ? down[v] : v == 0 ? f[3] : down[6]), face = calm.ink("wekrmbsth", 0xF2EEE2, eye, 0x2A1714, blush(f[3]), 0x4A211C, brow, between(f[3], f[2], .55), between(f[3], f[2], 1), between(f[3], f[4], .6));
        // Eyes are two pixels high, so that they can be read from across a room; most of the old ones' have come down a little.
        String[] rows = old ? (String[]) own[0] : age == 0 ? new String[]{"........", "........", "........", ".we..ew.", ".we..ew.", "r......r", "..kkkk..", "........"}
                : age == 2 ? new String[]{"........", "........", "........", ".we..ew.", ".we..ew.", ".s....s.", "s.kkkk.s", "........"}
                : new String[]{"........", "........", "........", ".we..ew.", ".we..ew.", "........", "..kkkk..", "........"};
        headBone.box(-4, 0, -4.5, 8, 8, 8, face.on(Paint.NORTH, 0, 0, rows));
        nose(age, noseWide, noseLong);
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 3.6 : -4.6, 2.6, -1.4, 1, 3, 2, skin.shade(-1));
        // The chin hangs from behind, so that when it drops the mouth opens in front of the dark that is painted there.
        Model.Bone jaw = headBone.bone("jaw", 0, 1.5, 1).joined();
        jaw.box(-2, -1.5, -5.8, 4, 2, 2, calm.ink("l", age == 0 || age == FINE ? blush(f[3]) : old ? between(f[1], f[2], .5) : f[1]).on(Paint.NORTH, 0, 0, old ? (String) own[1] : "llll"));
        int tall = rows[3].contains("e") ? 2 : 1;
        Model.Bone lids = headBone.bone("lids", 0, tall == 1 ? 4 : 5, -4.6).joined();
        lids.over(-3, -tall, 0, 2, tall, 1, .06, skin.shade(-1)).over(1, -tall, 0, 2, tall, 1, .06, skin.shade(-1));
        Coat hair = Coat.flat(Coat.ramp(brow));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone b = headBone.side(i, "brow", 2, old ? (Double) own[2] : 5.8, -4.7).joined();
            b.box(-1.2, -.5, -.4 - (old ? (Double) own[5] : 0), old ? (Integer) own[3] : 2, 1, 1, hair);
            if (old) b.turned(0, 0, -(Double) own[4]);
        }
        model.mark("eyes", headBone, 0, 4.5, -5).mark("mouth", headBone, 0, 1.5, -5.6);
        return this;
    }

    private void nose(int age, int wide, int high) {
        Coat light = skin.shade(1);
        switch (age) {
            case KEEN:
                // A hawk's: out at the bridge, and down.
                headBone.box(-.5, 3.4, -5.5, 1, 2, 1, skin).box(-.5, 1.9, -6.1, 1, 3, 1, light);
                return;
            case DRY:
                headBone.box(-.5, 2.6, -5.2, 1, 3, 1, skin).box(-.5, 2, -6, 1, 3, 1, 14, 0, 0, light);
                return;
            case MERRY:
                headBone.box(-.5, 3.4, -5.2, 1, 2, 1, skin).box(-1, 2, -6.1, 2, 2, 2, Coat.skin(Coat.ramp(between(flesh[3], blush(flesh[3]), .6), .7)));
                return;
            case WEATHERED:
                headBone.box(-1, 3.2, -5.2, 2, 2, 1, skin).box(-1.5, 2.1, -5.7, 3, 1, 1, skin).box(-1, 2.2, -6, 2, 2, 1, Coat.skin(Coat.ramp(blush(flesh[3]), .7)));
                return;
            case STERN:
                // Somebody broke that once.
                headBone.box(-.2, 3.3, -5.3, 1, 1, 1, 0, 0, 14, skin).box(-.9, 2.1, -5.7, 2, 1, 1, 0, 0, -8, light).box(-.7, 2.7, -5.5, 1, 1, 1, 0, 0, -8, skin);
                return;
            default:
                headBone.box(-wide / 2.0, 2.2, -5.5, wide, high, 1, light).box(-wide / 2.0, 2.2, -5.5 - (age == OLD ? .6 : .3), wide, Math.max(1, high - 1), 1, skin);
        }
    }

    /** What the face says at rest. right, left: each corner of the mouth, 1 up, -1 down, 0 neither; brows: degrees their outer ends hang. After the face. */
    protected Person set(int right, int left, double brows) {
        if (right != 0) headBone.box(2, right > 0 ? 1.7 : .3, -4.72, 1, 1, 1, Coat.flat(flesh).shade(-2));
        if (left != 0) headBone.box(-3, left > 0 ? 1.7 : .3, -4.72, 1, 1, 1, Coat.flat(flesh).shade(-2));
        both("brow", b -> b.turned(0, 0, -brows));
        return this;
    }

    protected Person freckles() {
        Coat c = Coat.flat(flesh).shade(-1);
        for (int i = -1; i <= 1; i += 2) headBone.box(i * 2.6 - .5, 2, -4.62, 1, 1, 1, c).box(i * 1.5 - .5, 2.7, -4.6, 1, 1, 1, c);
        return this;
    }

    private static int blush(int c) {
        return 0xFF000000 | Math.min(255, (c >> 16 & 255) + 14) << 16 | (int) ((c >> 8 & 255) * .8) << 8 | (int) ((c & 255) * .82);
    }

    /** A cap of hair to so far down the back, with a fringe drawn in front of it: '_' leaves the face bare. */
    protected Person hair(Coat c, int back, String... fringe) {
        String[] rows = new String[4];
        for (int i = 0; i < 4; i++) rows[i] = i < fringe.length ? fringe[i] : "________";
        headBone.over(-4, 4, -4.5, 8, 4, 8, .4, c.on(Paint.NORTH, 0, 0, rows).side(Paint.DOWN, NOTHING));
        if (back > 0) headBone.over(-4, 8 - back, 0, 8, back, 4, .55, c.shade(-1).torn(1));
        return this;
    }

    /** Long at the back, and moving. */
    protected Person tresses(Coat c, int wide, int down) {
        Model.Bone t = headBone.bone("tress", 0, 3, 3.6).joined();
        t.over(-wide / 2.0, -down, -.5, wide, down + 2, 2, .1, c.torn(2));
        return this;
    }

    /** On the chin, this wide and this long, and down the cheeks. */
    protected Person beard(Coat c, int wide, int down, boolean cheeks) {
        Model.Bone j = model.get("jaw"), b = j.bone("beard", 0, -.6, -4.6).joined();
        b.over(-wide / 2.0, -down, -1.4, wide, down, 2, .15, c.torn(down > 3 ? 2 : 1));
        if (cheeks) headBone.box(-4.4, .4, -4.9, 2, 3, 4, c.shade(-1)).box(2.4, .4, -4.9, 2, 3, 4, c.shade(-1));
        headBone.box(-2.5, 1.9, -5.6, 5, 1, 1, c.shade(1));
        return this;
    }

    // ---- how they stand

    protected float[] at(double x, double y, double z, double yaw, double pitch, double roll, double elbow) {
        return hand(x, y, z, yaw, pitch, roll, elbow);
    }

    /** Arms at the sides. */
    protected float[] hang(int side) {
        return at(side * (out + .7), up - 2 * half + .5, -.8, 0, -8, 0, 0);
    }

    protected float[] onHip(int side) {
        return at(side * (w / 2.0 + 1), .6, -1, -50 * side, -20, 0, 40 * side);
    }

    /** A thumb behind the belt. */
    protected float[] inBelt(int side) {
        return at(side * (w / 2.0 - 1.8), .9, -d / 2.0 - 1.9, 40 * side, -30, 0, 30 * side);
    }

    protected float[] clasped(int side) {
        return at(side * 1.1, 1.6, -d / 2.0 - 2, 50 * side, 0, 0, 0);
    }

    protected float[] behindBack(int side) {
        return at(side * 1.6, .8, d / 2.0 + 1.6, 60 * side, -30, 0, 30 * side);
    }

    protected float[] folded(int side) {
        return at(-side * (w / 2.0 - 1.8), up - 4 + (side > 0 ? .5 : 0), -d / 2.0 - (side > 0 ? 2.4 : 1.6), 85 * side, 0, 0, 20 * side);
    }

    /** After the last box: hands kept here, and everybody's gestures. busy: the hand that is holding something, 1 the right, -1 the left, 0 neither. */
    protected Person stand(float[] right, float[] left, int busy) {
        ready();
        legs(3, 1.5);
        // It does not put down what it is holding because it is frightened.
        arms(right, busy > 0 ? right : at(out + 1, 4, -6, 0, 30, 0, 0), busy > 0 ? right : hang(1), left, busy < 0 ? left : at(-out - 1, 4, -6, 0, 30, 0, 0), busy < 0 ? left : hang(-1));
        free = busy > 0 ? "L" : "R";
        if (model.has("skirt")) {
            int down = (int) (hipBone.y - 3);
            if (model.has("train")) hangSkirts(down);
            else dangle("skirt", 0, -down, 0, 46, 4, 300, 58);
        } else if (model.has("apron")) dangle("apron", 0, -6, 0, 60, 5, 320, 50);
        if (model.has("tress")) dangle("tress", 0, -5, 0, 70, 6, 300, 40);
        if (model.has("beard")) dangle("beard", 0, -4, 0, 90, 7, 300, 24);
        if (model.has("cloak")) hangCloak(8);
        size = new Size(.7, (hipBone.y + h + 10) / 16, (hipBone.y + h + 6.5) / 16);
        gestures(busy != 0);
        return this;
    }

    /** A place for the hand that is free, mirrored if that is the left. */
    private String mine(double x, double y, double z, double yaw, double pitch, double roll) {
        int s = free.equals("R") ? 1 : -1;
        return "hand" + free + "@ " + s * x + " " + y + " " + z + " " + s * yaw + " " + pitch + " " + s * roll;
    }

    /** The other one, if it is not holding anything. */
    private String other(boolean busy, double x, double y, double z, double yaw, double pitch, double roll) {
        return busy ? "#still 0" : "handL@ " + -x + " " + y + " " + z + " " + -yaw + " " + pitch + " " + -roll;
    }

    protected final void gestures(boolean busy) {
        int s = free.equals("R") ? 1 : -1;
        double o = out / k;
        act(new Act("nod", 9, 9, .8, 0, 0)).walking().key(.14, "head 5 0 0").key(.3, "head -15 0 0 | chest -2 0 0").key(.46, "head 1 0 0").key(.6, "head -8 0 0 | chest 0 0 0");
        act(new Act("shrug", 9, 9, 1.3, 0, 0)).big(k).walking().holds(.1, .3)
                .key(.3, 'o', mine(o + 2.4, 4.4, -4, -40, 24, 80) + " | " + other(busy, o + 2.4, 4.4, -4, -40, 24, 80) + " | armR+ 0 1.3 0 | armL+ 0 1.3 0 | head 4 0 " + -11 * s + " | chest 3 0 0")
                .key(.75, mine(o + 2.6, 4.8, -4, -44, 28, 84) + " | " + other(busy, o + 2.6, 4.8, -4, -44, 28, 84) + " | armR+ 0 1.4 0 | armL+ 0 1.4 0 | head 2 0 " + -13 * s);
        act(new Act("point", 9, 9, 1.6, 0, 0)).big(k).walking().holds(.1, .3)
                .key(.22, mine(4, 6, -4, 20, 30, 0) + " | chest 0 " + -4 * s + " 0")
                .key(.42, 'o', mine(o - 1.6, 8.6, -10.4, 4, 6, 0) + " | chest -4 " + 14 * s + " 0 | head 2 " + -10 * s + " 0")
                .key(.62, mine(o - 1.6, 8.2, -9.6, 4, 2, 0))
                .key(.8, mine(o - 1.6, 8.8, -10.6, 4, 8, 0))
                .key(1.2, mine(o - 1.6, 8.6, -10.2, 4, 5, 0) + " | chest -4 " + 12 * s + " 0");
        Clip c = act(new Act("laugh", 9, 9, 1.9, 0, 0)).big(k).walking().holds(.12, .35)
                .key(.2, 'o', "chest 10 0 0 | head 14 0 0 | jaw -20 0 0 | " + mine(2, 3, -4.4, 60, 0, 0));
        for (int i = 0; i < 6; i++) c.key(.36 + i * .19, "chest " + (i % 2 == 0 ? 4 : 10 - i) + " 0 " + (i % 4 - 1.5) + " | hip+ 0 " + (i % 2 == 0 ? -.8 : .3) + " 0 | head " + (i % 2 == 0 ? 6 : 14 - i) + " 0 " + (i - 2.5) * 1.5 + " | jaw " + (i % 2 == 0 ? -12 : -24) + " 0 0");
        act(new Act("sigh", 9, 9, 2, 0, 0)).walking().holds(.2, .4)
                .key(.55, 's', "chest 7 0 0 | chest+ 0 .5 0 | head 7 0 0 | armR+ 0 .7 0 | armL+ 0 .7 0")
                .key(1.15, 's', "chest -8 0 0 | chest+ 0 -.5 0 | head -14 0 0 | armR+ 0 -.6 0 | armL+ 0 -.6 0 | hip+ 0 -.4 0 | jaw -10 0 0")
                .key(1.6, "chest -7 0 0 | head -11 0 0 | jaw 0 0 0");
        c = act(new Act("wave", 9, 9, 1.7, 0, 0)).big(k).walking().holds(.12, .3).key(.28, 'o', mine(o + 3, 13.6, -3.4, -14, 80, 0) + " | chest 2 0 " + 4 * s + " | head 4 0 " + -6 * s);
        for (int i = 0; i < 4; i++) c.key(.46 + i * .22, mine(o + (i % 2 == 0 ? 4.6 : 1.8), 14, -3.4, 0, 84, i % 2 == 0 ? -30 : 24));
        act(new Act("glad", 9, 9, 1.5, 0, 0)).big(k).walking().holds(.08, .3)
                .key(.16, "hip+ 0 -1.4 0 | chest -4 0 0")
                .key(.32, 'o', "hip+ 0 1.4 0 | chest 6 0 0 | head 8 0 0 | jaw -12 0 0 | " + mine(1.4, 7, -5.4, 40, 50, 0) + " | " + other(busy, 1.4, 7, -5.4, 40, 50, 0))
                .key(.5, 'i', "hip+ 0 -.7 0 | chest 2 0 0")
                .key(.7, "hip+ 0 .5 0 | head 6 0 " + 6 * s)
                .key(1.1, "hip+ 0 0 0 | head 5 0 " + 4 * s);
        act(new Act("sorry", 9, 9, 1.9, 0, 0)).big(k).walking().holds(.2, .4)
                .key(.45, 's', "chest -7 0 0 | head -16 " + 10 * s + " 0 | " + mine(1.2, 1.4, -4.4, 50, 0, 0) + " | " + other(busy, 1.2, 1.2, -4, 50, 0, 0))
                .key(.95, "head -14 " + -8 * s + " " + 5 * s)
                .key(1.4, "head -6 0 " + 6 * s + " | chest -5 0 0");
        act(new Act("cross", 9, 9, 1.7, 0, 0)).big(k).walking().holds(.1, .3)
                .key(.18, 'o', "chest 5 0 0 | head 6 0 0 | " + mine(w / 2.0 / k + 1, .8, -1, -50, -20, 0) + " | " + other(busy, w / 2.0 / k + 1, .8, -1, -50, -20, 0))
                .key(.42, 'o', "chest -9 0 0 | head -2 0 0 | hip+ 0 -.4 -.8 | jaw -14 0 0")
                .key(.62, "head -1 9 0").key(.8, "head -1 -9 0").key(.98, "head -1 7 0").key(1.2, "head 0 0 0 | chest -6 0 0");
        rest(s);
        dial("still");
    }

    /** And a second thing besides their work, so that nobody does the same over and over: one of five, always the same for the same one. s: 1 if the free hand is the right, -1 the left. */
    private void rest(int s) {
        switch (Math.floorMod(model.name.hashCode() * 31 >> 4, 5)) {
            case 0:
                // The back of the neck.
                act(new Act("rest", 9, 9, 2.4, 0, 0)).big(k).holds(.25, .35)
                        .key(.5, 's', mine(2.6, 12.4, -1, 70, 60, 0) + " | head -12 0 " + 6 * s + " | chest -3 0 0")
                        .key(.9, mine(2, 12.8, -.6, 76, 60, 0) + " | head -14 0 " + 9 * s).key(1.3, mine(3, 12.2, -1, 66, 60, 0) + " | head -12 0 " + 4 * s)
                        .key(1.8, 's', "head 8 0 " + -5 * s + " | chest 3 0 0");
                break;
            case 1:
                // It was early, this morning.
                act(new Act("rest", 9, 9, 2.6, 0, 0)).big(k).holds(.25, .35)
                        .key(.6, 's', "chest 8 0 0 | chest+ 0 .5 0 | head 10 0 0 | jaw -16 0 0 | " + mine(1.6, 11, -6.4, 50, 64, 0))
                        .key(1.2, 's', "chest 10 0 0 | chest+ 0 .6 0 | head 14 0 " + 4 * s + " | jaw -28 0 0").key(1.7, 's', "chest -3 0 0 | head -6 0 0 | jaw 0 0 0 | " + mine(2, 6, -6, 30, 30, 0)).key(2, "head -4 12 0").key(2.3, "head 0 -8 0");
                break;
            case 2:
                // Something that was said yesterday, and what ought to have been said to it.
                act(new Act("rest", 9, 9, 3, 0, 0)).big(k).holds(.25, .35)
                        .key(.5, 's', mine(1.4, 10.4, -6, 34, 66, 0) + " | head -8 " + -14 * s + " 5 | chest -2 0 0").key(1.4, 's', mine(1.5, 10.2, -6, 34, 64, 0) + " | head -4 " + -18 * s + " 7")
                        .key(1.8, 'o', "head 8 " + 10 * s + " 0 | " + mine(3.6, 10.4, -8, 10, 50, 0)).key(2.3, 's', "head 2 " + 6 * s + " 0 | chest 2 0 0 | " + mine(4, 8, -7, 10, 40, 0));
                break;
            case 3:
                // A stone in one shoe, or a foot gone to sleep.
                act(new Act("rest", 9, 9, 2.4, 0, 0)).big(k).holds(.25, .3)
                        .key(.4, 's', "head -20 0 0 | chest -4 0 0 | hip+ " + 1.2 * s + " -.3 0 | foot" + (s > 0 ? "L" : "R") + "@ 0 1.6 -3 0 -26").key(.7, "foot" + (s > 0 ? "L" : "R") + "@ 0 .2 -3.4 0 0")
                        .key(.95, "foot" + (s > 0 ? "L" : "R") + "@ 0 1.8 -3 0 -30").key(1.2, "foot" + (s > 0 ? "L" : "R") + "@ 0 .2 -3.4 0 0").key(1.7, 's', "head 4 0 0 | chest 2 0 0 | hip+ 0 0 0 | foot" + (s > 0 ? "L" : "R") + "@ 0 0 -1 0 0");
                break;
            default:
                // What the weather means to do.
                act(new Act("rest", 9, 9, 3, 0, 0)).big(k).holds(.25, .35)
                        .key(.6, 's', "head 16 " + -14 * s + " 0 | chest 5 0 0 | " + mine(3.4, 14.4, -6.4, 70, 10, 0)).key(1.5, 's', "head 18 " + 16 * s + " 0 | chest 5 " + 8 * s + " 0 | " + mine(3.2, 14.6, -6.4, 70, 10, 0)).key(2.2, 's', "head -4 0 0 | chest -2 0 0");
        }
    }

    /** What they do when nobody is talking to them. Said once for each, after {@link #stand}. */
    protected Person works(double long_, Object... keys) {
        Clip c = act(new Act("work", 9, 9, long_, 0, 0)).big(k).holds(.3, .3);
        for (int i = 0; i < keys.length; i += 2) c.key(((Number) keys[i]).doubleValue(), 's', (String) keys[i + 1]);
        return this;
    }

    /** Nobody stands on both legs alike: one bears, the other is put out in front, and the shoulders go the other way from the hips. */
    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        if (poise == 0) return;
        float still = m.mood == Motion.STAND || m.mood == Motion.TALK ? 1 : 1 - Ease.soft(m.moodIn), k = poise * still * (1 - s.going) * (1 - s.ready) * (1 - s.dead) * (1 - s.rooted);
        if (k == 0) return;
        float much = Math.abs(k);
        move(p, hip, k * 1.1, -.35 * much, 0);
        turn(p, hip, 0, k * 6, k * 3);
        turn(p, chest, 0, -k * 3, -k * 4.5);
        turn(p, head, 0, -k * 2, k * 2);
        foot(s, k > 0 ? footL : footR, -k * .9f, 0, -1.9f * much, 0);
    }

    private int stowed = -1, taken = -1, tool;

    /** Something worn at the belt that is in the hand while it is working: the same thing twice, and only ever one of them to be seen. */
    protected Person takes(String worn, String inHand) {
        stowed = model.get(worn).index;
        taken = model.get(inHand).index;
        tool = dial("tool");
        return this;
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // Whatever a rod does, its line hangs down.
        if (line >= 0) p.set[line * 9] = slack + .05f * wave(m.time * .33) - s.aim[handR * 8 + 4] - p.set[rodR * 9];
        if (level) for (int i = 0; i < 3; i += 2) p.set[head * 9 + i] = (-p.set[chest * 9 + i] - p.set[hip * 9 + i]) * (1 - s.dead);
        if (heavy > 0 && lids >= 0) p.set[lids * 9 + 7] = Math.max(heavy, p.set[lids * 9 + 7]);
        if (stowed < 0) return;
        boolean out = s.dial(tool) > .4f;
        for (int i = 6; i < 9; i++) p.set[(out ? stowed : taken) * 9 + i] = .001f;
    }
}
