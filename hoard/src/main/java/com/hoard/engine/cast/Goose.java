package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Going somewhere else, high up, in good company. On the ground it owns the ground ("hiss"). Half of them eat; the other half stand there like posts and see to it that they can. */
public final class Goose extends Waterfowl {
    private final int neck2;

    public Goose() {
        super("goose");
        walkSpeed = .7f;
        runSpeed = 2.4f;
        walkStride = .6f;
        runStride = 1.1f;
        walkLift = 2;
        beat = 2.4f;
        sweep = 38;
        level = -2;
        int[] grey = Coat.ramp(0x8C8272, .8), dark = Coat.ramp(0x4E463E), white = Coat.ramp(0xE8E4D8, .5), bill = Coat.ramp(0xD88A4C, .8);
        Coat body = Coat.fur(grey), pale = Coat.fur(white), quill = Coat.fur(dark), horn = Coat.flat(bill);
        Model.Bone hip = model.root("hip", 0, 6.6, .6);
        hip.box(-3, -3, -4, 6, 5, 8, body.bottom(1, pale)).box(-2, -2.4, -5.4, 4, 4, 2, body.shade(1)).box(-2, -2, 3.4, 4, 3, 2, pale);
        Model.Bone n = hip.bone("neck", 0, .8, -4.6).turned(-18, 0, 0);
        n.box(-1, -.8, -1, 2, 5, 2, body.shade(1));
        Model.Bone n2 = n.bone("neck2", 0, 3.8, 0).turned(14, 0, 0);
        n2.box(-1, -.4, -1, 2, 4, 2, body);
        Model.Bone h = n2.bone("head", 0, 3.2, 0).turned(4, 0, 0);
        h.box(-1.5, 0, -2.4, 3, 3, 4, body.ink("e", 0x14100E).flank(1, 1, "e"));
        h.box(-1, .4, -4.8, 2, 1, 3, horn).box(-.5, 1.2, -3.4, 1, 1, 1, horn);
        h.bone("jaw", 0, .4, -2.2).joined().box(-1, -.7, -2.2, 2, 1, 3, horn.shade(-1));
        hip.bone("tail", 0, 1, 4.8).turned(-12, 0, 0).box(-1.5, -.5, 0, 3, 1, 3, quill.edge(pale));
        wing(hip, 3.3, 1.6, -3.4, 7, 7, 5, body.shade(-1), quill);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 1.5, -2, .8), shin = leg.bone("shin", 0, -2, .6);
            leg.box(-1, -2, -1, 2, 3, 2, pale);
            shin.box(-.5, -2, -.5, 1, 2, 1, horn.shade(-1));
            shin.bone("foot", 0, -2, -.6).box(-1, -.6, -2.6, 2, 1, 3, horn.shade(-1));
        }
        model.mark("eyes", h, 0, 1.5, -2.4).mark("mouth", h, 0, .5, -4.8);
        bird(2.6, .8);
        neck2 = n2.index;
        afloat(3);
        size = new Size(.6, 1.1, .95);
        act(new Act("hiss", 9, 9, 1.8, 0, 0)).walking().holds(.15, .3).key(.3, 'o', "neck -52 0 0 | neck2 -10 0 0 | head 44 0 0 | jaw -30 0 0 | #wings .5").key(1.3, "neck -56 10 0 | head 48 0 0 | jaw -34 0 0 | #wings .6 | #flap .3").key(1.55, "neck 0 0 0 | neck2 0 0 0 | head 0 0 0 | jaw 0 0 0 | #wings 0 | #flap 0");
        act(new Act("honk", 9, 9, .7, 0, 0)).walking().holds(.05, .2).key(.12, 'o', "neck 8 0 0 | head 10 0 0 | jaw -40 0 0").key(.28, "jaw 0 0 0").key(.4, 'o', "jaw -36 0 0").key(.55, "jaw 0 0 0 | neck 0 0 0 | head 0 0 0");
    }

    private static boolean posted(Motion m) {
        return m.seed % 2 == 0;
    }

    @Override
    protected float pecks(Motion m, State s) {
        return posted(m) ? 0 : 1;
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float air = m.grounded || m.swimming ? 0 : 1 - s.dead, post = posted(m) ? Beast.idle(m, s) * (1 - air) * (m.mood == Motion.SLEEP ? 1 - m.moodIn : 1) : 0;
        // On guard: all of it one line, and the neck longer than one thought.
        move(p, neck, 0, .9 * post, 0);
        turn(p, neck, 18 * post, 0, 0);
        move(p, neck2, 0, .9 * post, 0);
        turn(p, neck2, -14 * post, 0, 0);
        turn(p, head, -4 * post, 0, 0);
        // Flying, it is a straight line from its bill to its tail.
        turn(p, neck, -66 * air, 0, 0);
        turn(p, neck2, -14 * air, 0, 0);
        turn(p, head, 84 * air + wave(m.time * beat) * 2 * air, 0, 0);
    }
}
