package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Somebody's hunting dog, a long time ago, before the marsh had an idea about it. It has no eyes, and its face opens. */
public final class LeechHound extends Beast {
    private final int up, right, left;

    public LeechHound() {
        super("leech hound");
        walkSpeed = 1.5f;
        runSpeed = 6.2f;
        walkStride = 1.3f;
        runStride = 3;
        walkDown = .66f;
        runDown = .34f;
        walkLift = 2;
        runLift = 3;
        crouch = 2;
        stalk = 8;
        restless = 1.6f;
        // Wet black, so that it is a hole in the marsh with a light along the top; and what is under the black is raw.
        int[] wet = Coat.ramp(0x343C44, 1.1), raw = Coat.ramp(0xC58474, .8), gum = Coat.ramp(0xC23C46, .9);
        int shine = 0xFFB4CCD0, glint = 0xFF7D929C;
        Coat skin = Coat.flat(wet).ink("sg", shine, glint).top(1, Coat.flat(glint)), belly = Coat.flat(raw), tooth = Coat.flat(Coat.ramp(0xF0E2BE));
        // Ribs: a dark line and a lit one, and raw where the hide has gone from between them.
        Coat ribs = skin.bottom(1, belly).ink("r", raw[2]).flank(2, 2, "1.1.1.", "1.1.1.", "1.1.r.", "1.r.r.");
        Model.Bone hipB = model.root("hip", 0, 13, 7);
        hipB.box(-2.5, -3, -3, 5, 6, 5, skin.on(Paint.UP, 2, 0, "s", "s", "g")).box(-1.5, 0, -8, 3, 3, 6, skin.bottom(1, belly));
        Model.Bone chestB = hipB.bone("chest", 0, 1.5, -7).turned(-8, 0, 0);
        chestB.box(-2.5, -4.5, -8, 5, 8, 8, ribs.on(Paint.UP, 2, 1, "s", "s", ".", "s", "s")).box(-1.5, -5.5, -7, 3, 1, 5, belly);
        // Every bone in its back.
        for (int k = 0; k < 4; k++) chestB.box(-.5, 3.2, -7.4 + k * 2, 1, 1, 1, Coat.flat(wet).shade(1));
        for (int k = 0; k < 3; k++) hipB.box(-.5, 2.7, -6.6 + k * 2, 1, 1, 1, Coat.flat(wet).shade(1));
        // And along them a torn sail: it is all that shows of the thing over the grass, going this way and that.
        int[] high = {4, 7, 8, 6}, less = {6, 4, 2};
        Coat sail = Coat.flat(raw).ink("dt", raw[1], 0xFFE4CFA8);
        for (int k = 0; k < 4; k++) chestB.box(-.5, 3.4, -7.9 + k * 2, 1, high[k], 1, 14, 0, 0, Coat.flat(wet).shade(1).top(1, Coat.flat(Coat.ramp(0xE4CFA8)))).box(-.5, 3.4, -6.9 + k * 2, 1, high[k] - 2, 1, 14, 0, 0, sail);
        for (int k = 0; k < 3; k++) hipB.box(-.5, 3, -5.9 + k * 2, 1, less[k], 1, 20, 0, 0, Coat.flat(wet).shade(1).top(1, Coat.flat(Coat.ramp(0xE4CFA8)))).box(-.5, 3, -4.9 + k * 2, 1, Math.max(1, less[k] - 2), 1, 20, 0, 0, sail);
        Model.Bone neckB = chestB.bone("neck", 0, 1.5, -7).turned(46, 0, 0);
        neckB.box(-1.5, -2, -7, 3, 4, 9, skin.bottom(1, belly));
        // Somebody's, once.
        Coat strap = Coat.leather(Coat.ramp(0xA83A30)).ink("b", 0xD8A840);
        neckB.over(-1.5, -2, -3.4, 3, 4, 2, .6, strap.flank(0, 1, "b."));
        neckB.bone("tag", 0, -2.6, -2.4).box(-1, -2, -.5, 2, 2, 1, Coat.plate(Coat.ramp(0xC9973A)));
        Model.Bone h = neckB.bone("head", 0, 0, -6.5).turned(-50, 0, 0);
        h.box(-2, -2, -3.4, 4, 4, 5, skin);
        // What there is instead of a face: a gullet with teeth all round it, and four long petals that shut over it to a point.
        h.box(-2, -2, -3.7, 4, 4, 1, Coat.flat(gum).ink("kt", 0x16090D, 0xF0E4C4).on(Paint.NORTH, 0, 0, "t..t", ".kk.", ".kk.", "t..t"));
        Coat out = skin, tipped = Coat.flat(raw), in = Coat.flat(gum).ink("tk", 0xF0E4C4, 0x6A1424);
        Model.Bone t = h.bone("mawT", 0, 1.6, -3.4), b = h.bone("jaw", 0, -1.6, -3.4), r = h.bone("mawR", 1.6, 0, -3.4), l = h.bone("mawL", -1.6, 0, -3.4);
        Coat lid = out.side(Paint.DOWN, in.on(Paint.DOWN, 0, 0, "t..t", ".kk.", "t..t", ".kk.", "t..t"));
        t.box(-2, 0, -5, 4, 1, 5, lid.on(Paint.UP, 1, 0, "..", "s.", "s.", "..", "s.")).box(-1, -.7, -8, 2, 1, 3, tipped.side(Paint.DOWN, Coat.flat(gum))).box(-1.8, -1, -4.6, 1, 1, 1, tooth).box(.8, -1, -4.6, 1, 1, 1, tooth).box(-.5, -1.5, -7.8, 1, 1, 1, tooth);
        Coat floor = Coat.flat(raw).side(Paint.UP, in.on(Paint.UP, 0, 0, "t..t", ".kk.", "t..t", ".kk.", "t..t"));
        b.box(-2, -1, -5, 4, 1, 5, floor).box(-1, -.4, -8, 2, 1, 3, floor).box(-1.8, 0, -4.6, 1, 1, 1, tooth).box(.8, 0, -4.6, 1, 1, 1, tooth);
        r.box(0, -1.5, -5, 1, 3, 5, out.side(Paint.WEST, in)).box(-.8, -1, -7.4, 1, 2, 3, tipped.side(Paint.WEST, in)).box(-1, -.5, -4.4, 1, 1, 1, tooth);
        l.box(-1, -1.5, -5, 1, 3, 5, out.side(Paint.EAST, in)).box(-.2, -1, -7.4, 1, 2, 3, tipped.side(Paint.EAST, in)).box(0, -.5, -4.4, 1, 1, 1, tooth);
        for (int i = -1; i <= 1; i += 2) {
            // Its ears are the only thing left that is a dog's.
            h.side(i, "ear", 1.6, 1.8, .4).joined().turned(0, 0, -34).box(0, -.5, -1, 4, 1, 2, skin.shade(-1)).box(3, -1.4, -1, 1, 1, 2, belly);
            Model.Bone arm = chestB.side(i, "arm", 2.4, -2, -5);
            arm.box(-1, -5.5, -1.5, 2, 7, 3, skin.on(Paint.EAST, 1, 1, "g", "s", "g"));
            Model.Bone fore = arm.bone("fore", 0, -5, .6);
            fore.box(-.5, -6, -.5, 1, 6, 1, belly.shade(-1)).box(-1, -1, -1, 2, 2, 2, skin);
            foot(fore.bone("paw", 0, -5.6, 0), skin, belly);
            Model.Bone leg = hipB.side(i, "leg", 2.2, -1, 0);
            leg.box(-1, -5, -2, 2, 7, 4, skin.on(Paint.EAST, 1, 1, "s.", "gs", ".g"));
            Model.Bone shin = leg.bone("shin", 0, -5, -1.4);
            shin.box(-.5, -7, -.5, 1, 7, 1, belly.shade(-1)).box(-.5, -2, 0, 1, 2, 2, skin);
            foot(shin.bone("foot", 0, -6.4, 1.6), skin, belly);
        }
        Model.Bone tail = hipB.bone("tail", 0, 2, 2).turned(16, 0, 0);
        tail.box(-1, -1, 0, 2, 2, 6, skin);
        Model.Bone tail2 = tail.bone("tail2", 0, 0, 6);
        tail2.box(-.5, -.5, 0, 1, 1, 6, belly.shade(-1));
        tail2.bone("tail3", 0, 0, 6).box(-.5, -.5, 0, 1, 1, 4, belly).box(-1, -1, 4, 2, 2, 2, Coat.flat(gum).ink("k", 0x16090D).on(Paint.SOUTH, 0, 0, "k.", ".k"));
        // It has some of its own.
        leech(chestB, "leechA", 2.6, 1, -2, raw);
        leech(hipB, "leechB", -2.6, .5, -1.5, raw);
        leech(chestB, "leechC", -2.6, -1, -4.5, raw);
        model.mark("tip", h, 0, 0, -11).mark("mouth", h, 0, 0, -6).mark("eyes", h, 0, 1, -5);
        ready();
        up = t.index;
        right = model.get("mawR").index;
        left = model.get("mawL").index;
        legs(3, 1.5);
        dangle("tail", 0, 0, 5, 90, 7, 90, 60);
        dangle("tail2", 0, 0, 6, 60, 5, 90, 60);
        dangle("tail3", 0, 0, 6, 45, 4, 80, 70);
        dangle("earR", 4, 0, 0, 120, 7, 200, 60);
        dangle("earL", 4, 0, 0, 120, 7, 200, 60);
        dangle("tag", 0, -2, 0, 150, 6, 300, 60);
        for (String x : new String[]{"leechA", "leechB", "leechC"}) dangle(x, 0, -3, 0, 60, 4, 260, 70);
        behind(.03, "neck");
        behind(.05, "head");
        for (int i = 0; i < limbs.size(); i++) limbs.get(i).readyOut = 1;
        size = new Size(.85, 1.1, .9).part("head", -3.5, -3.5, -9, 7, 7, 10, 1.7).part("neck", -3, -3, -7, 6, 6, 8, 1.2).part("chest", -4, -6, -8, 8, 11, 9, 1).part("hip", -3, -4, -8, 6, 8, 11, 1);
        // The flaps open while it is still only looking at you. Then it is on you, and shaking.
        act(new Act("latch", .55, .7, 1.35, 2.1, 50).going(.4, .6, 1.3))
                .key(.2, "hip+ 0 -2 2 | chest 2 0 0 | neck 24 0 0 | head -14 0 0 | jaw -14 0 0")
                .key(.4, "hip+ 0 -3 4 | hip 4 0 0 | chest 4 0 0 | neck 34 0 0 | head -24 0 8 | jaw -72 0 0 | tail 30 0 0")
                .key(.55, 'i', "hip+ 0 -.6 -3 | hip 0 0 0 | chest -6 0 0 | neck -26 0 0 | head 26 0 0 | jaw -80 0 0 | pawR@ 0 0 -20 | pawL@ 0 0 -17 | footR@ 0 0 0 | footL@ 0 0 0")
                .key(.62, 'l', "jaw 4 0 0 | neck -30 0 0")
                .key(.72, 's', "hip+ 0 -1 -2 | neck -28 26 0 | head 20 24 24 | jaw 2 0 0 | footR@ 0 0 -20.8 | footL@ 0 0 -6")
                .key(.84, 's', "neck -26 -26 0 | head 20 -24 -24 | footL@ 0 0 -20.8 | pawR@ 0 0 -20.8 | pawL@ 0 0 -20.8")
                .key(.95, 's', "hip+ 0 -1 0 | neck -20 14 0 | head 16 12 14 | jaw -20 0 0");
        // Up on its hind legs with everything open, and down on you.
        act(new Act("rear", .8, .92, 1.6, 2.3, 80).going(.66, .84, .7))
                .key(.2, "hip+ 0 -2 1 | hip 4 0 0 | chest 0 0 0 | neck 6 0 0 | head 0 0 0 | jaw -20 0 0")
                .key(.5, 'o', "hip+ 0 -1 5 | hip 38 0 0 | chest 12 0 0 | neck 6 0 0 | head -20 0 0 | jaw -70 0 0 | pawR@ 0 11 -2 0 40 | pawL@ 0 13 -1 0 40 | tail 40 0 0 | tail2 20 0 0")
                .key(.68, "hip+ 0 -.4 5.4 | hip 43 0 0 | chest 14 0 4 | neck 8 0 -4 | head -22 0 -6 | jaw -80 0 0 | pawR@ 0 13 -2 0 50 | pawL@ 0 14 0 0 50")
                .key(.82, 'i', "hip+ 0 -2 -5 | hip -6 0 0 | chest -10 0 0 | neck -22 0 0 | head 24 0 0 | jaw -74 0 0 | pawR@ 1 0 -15 0 0 | pawL@ -1 0 -14 0 0 | footR@ 0 0 -2 | footL@ 0 0 -3 | tail 0 0 0 | tail2 0 0 0")
                .key(.9, 'l', "jaw 4 0 0 | hip+ 0 -3.6 -5 | neck -26 0 0").key(1.2, 's', "hip+ 0 -2.6 -2 | hip -3 0 0 | neck -18 0 0 | head 16 0 0 | jaw -8 0 0 | footR@ 0 0 -11.2 | footL@ 0 0 -9 | pawR@ 0 0 -11.2 | pawL@ 0 0 -11.2");
        // Everything it has had today, at whoever is furthest away.
        act(new Act("spit", .75, .85, 1.4, 12, 8))
                .key(.3, "hip+ 0 -1 2 | hip 6 0 0 | chest 4 0 0 | neck 10 0 0 | head 0 0 0 | jaw -6 0 0")
                .key(.6, "hip+ 0 -2 3 | hip 10 0 0 | chest 8 0 0 | neck 34 0 0 | head -10 0 0 | jaw 0 0 0")
                .key(.76, 'i', "hip+ 0 -1 -3 | hip -2 0 0 | chest -6 0 0 | neck -30 0 0 | head 30 0 0 | jaw -76 0 0 | tail 40 0 0")
                .key(.95, 's', "hip+ 0 -2 -2 | neck -26 0 0 | head 22 0 0 | jaw -60 0 0");
    }

    private static void leech(Model.Bone on, String name, double x, double y, double z, int[] raw) {
        on.bone(name, x, y, z).box(-.5, -1, -.5, 1, 1, 1, Coat.flat(raw).shade(-2)).box(-1, -3, -1, 2, 2, 2, Coat.flat(Coat.ramp(0x7A3A3C))).box(-.5, -4, -.5, 1, 1, 1, Coat.flat(raw));
    }

    private static void foot(Model.Bone b, Coat skin, Coat claw) {
        b.box(-1, -1.5, -2, 2, 2, 3, skin).box(-1.5, -1.5, -3, 1, 1, 2, claw).box(.5, -1.5, -3, 1, 1, 2, claw);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // It smells you by opening its face a little, and trying one side and then the other.
        float k = (1 - s.rooted) * (1 - s.dead), sniff = Ease.sometimes(m.time, m.seed, 1.7f, .7f);
        if (sniff >= 0) {
            float w = wave(sniff * 1.5f) * (1 - sniff) * k;
            turn(p, jaw, -Math.abs(w) * 26, 0, 0);
            turn(p, head, 0, w * 12, 0);
        }
        turn(p, jaw, -(8 + 5 * wave(m.time * 1.3)) * s.ready * k, 0, 0);
        turn(p, model.get("tail").index, 0, wave(m.time * .6 + m.seed) * 14 * k, 0);
        // Nothing in it is stiff. It lands like something poured, and rocks for a while.
        Ogre.Heft h = Ogre.Heft.of(m, s, 2.1f, .2f);
        float sink = h.sink * (1 - s.dead), to = h.swing * k;
        move(p, hip, 0, 5.5 * sink, 0);
        turn(p, chest, 14 * sink, 12 * to, 0);
        turn(p, neck, 16 * sink, 12 * to, 0);
        turn(p, hip, 0, -10 * to, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // Four flaps, one hinge each: whatever opens one opens them all.
        float open = Math.max(0, -p.set[jaw * 9]);
        p.set[up * 9] += open;
        p.set[right * 9 + 1] -= open * 1.05f;
        p.set[left * 9 + 1] += open * 1.05f;
    }

    /** It does not flinch. It curls round whatever hit it and uncurls again, from the tail to the face, and the face comes open. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        float k = m.struck;
        m.struck = 0;
        super.react(p, m, s);
        m.struck = k;
        if (k <= 0 || s.dead > 0) return;
        float t = 1 - k, e = k * (2 - k), right = (float) Math.sin(Math.toRadians(m.struckYaw)), on = (float) Math.cos(Math.toRadians(m.struckYaw)), way = Math.abs(right) > .25f ? Math.signum(right) : (m.seed & 1) == 0 ? 1 : -1;
        move(p, hip, right * 3.2 * k * k, -2 * k * k, -on * 2.4 * k * k);
        turn(p, hip, 0, way * -20 * e * curl(t), 0);
        turn(p, chest, on * -6 * k * k, way * 26 * e * curl(t - .08f), -way * 8 * k * k);
        turn(p, neck, 10 * k * k, way * 32 * e * curl(t - .18f), 0);
        turn(p, head, 0, way * 30 * e * curl(t - .28f), way * 18 * e * curl(t - .2f));
        turn(p, jaw, -58 * Ease.soft(k * 1.6f), 0, 0);
    }

    private static float curl(float t) {
        return wave(Math.max(-.25f, t) * 1.15f + .25f);
    }
}
