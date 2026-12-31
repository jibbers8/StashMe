package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * One goblin with another on its shoulders, going somewhere. The one on top has the stick and says where; the one below has the legs
 * ("argue").
 */
public final class Pickaback extends Goblin {
    private final int rider, crown, whip, reins, mouth;

    public Pickaback() {
        super("pickaback", OLIVE);
        walkSpeed = 1.3f;
        hunch = 22;
        Coat rag = Coat.cloth(Coat.ramp(0x5E6A4E)), hide = Coat.leather(HIDE), blue = Coat.cloth(Coat.ramp(0x4A6478));
        bottom(8, 7, 5, rag, rag.shade(-1), 2.2);
        loincloth(rag, 4, 4, 2.5);
        trunk(8, 7, 6, skin);
        chestBone.over(-4, 0, -3, 8, 6, 6, .3, blue.torn(2));
        arms(4.8, 6, 4, 4, blue);
        head(7, -2.5, 2, 6, 4);

        // The other one: half the size and twice the opinion.
        Coat green = Coat.skin(MOSS), vest = Coat.leather(RUST);
        Model.Bone r = chestBone.bone("rider", 0, 9.4, 1).turned(24, 0, 0);
        r.box(-2.5, 0, -2, 5, 6, 4, vest).over(-2.5, 0, -2, 5, 1, 4, .3, Coat.leather(DARK_HIDE)).over(-2.5, 4, -2, 5, 2, 4, .4, Coat.cloth(Coat.ramp(0xC8843A)));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = r.side(i, "shank", 2.8, .8, -.6).turned(0, i * -14, 0);
            leg.box(-1, -1, -6, 2, 2, 6, rag.shade(1)).box(-1, -7, -6.4, 2, 7, 2, green.shade(-1)).box(-1, -8, -8.4, 2, 2, 4, green);
        }
        Model.Bone a = r.bone("whipArm", 3.4, 5, 0);
        a.box(-1, -1, -5, 2, 2, 6, green).box(-1.5, -1.5, -7, 3, 3, 3, green.shade(1)).box(-.5, -.5, -20, 1, 1, 14, Coat.shaft(Coat.ramp(0x8A6A42))).box(-1, -1, -21, 2, 1, 2, Coat.flat(Coat.ramp(0x6E8A3E)));
        Model.Bone l = r.bone("reinArm", -3.4, 5, 0);
        l.box(-1, -1, -5, 2, 2, 6, green).box(-1.5, -1.5, -7, 3, 3, 3, green.shade(1));
        Model.Bone h = r.bone("crown", 0, 6, -.6).turned(-14, 0, 0);
        Coat face = green.ink("yk", EYE & 0xFFFFFF, 0x1B1712);
        h.box(-3.5, 0, -4, 7, 5, 6, face.on(Paint.NORTH, 0, 0, "..5.5..", "11...11", "yk0.0ky", "11...11")).box(-.5, 1, -7, 1, 2, 3, green.shade(1));
        // A pot, which is its helmet.
        h.over(-3.5, 4, -4, 7, 3, 6, .5, Coat.plate(IRON).ink("r", 0x7A4A30).patches(5, true, Coat.flat(Coat.ramp(0x7A4A30)))).box(-1, 4.4, 2.4, 2, 1, 4, Coat.leather(DARK_HIDE));
        for (int i = -1; i <= 1; i += 2) h.side(i, "lug", 3.2, 2.4, -.6).joined().turned(0, -20, 12).box(0, -1, -.5, 3, 2, 1, green).box(3, -.5, -.5, 2, 1, 1, green.shade(-1));
        h.bone("chin", 0, .6, 0).joined().box(-3, -1.4, -4.4, 6, 2, 4, green.shade(1).on(Paint.NORTH, 0, 0, "5.55.5"));
        model.mark("eyes", headBone, 0, 3.5, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        // Hands round the ankles of what it is carrying.
        arms(hand(3.6, 4, -6.6, 20, 40, 0), hand(3.6, 4, -6.6, 20, 40, 0), hand(3.6, 4, -6.6, 20, 40, 0));
        loose();
        dangle("lugR", 3, 0, 0, 300, 14, 60, 40);
        dangle("lugL", 3, 0, 0, 300, 14, 60, 40);
        rider = r.index;
        crown = h.index;
        whip = a.index;
        reins = l.index;
        mouth = model.get("chin").index;
        size = new Size(.8, 2.1, 1.4);
        act(new Act("argue", 9, 9, 3.4, 0, 0)).holds(.1, .4)
                .key(.3, "crown 0 0 0 | whipArm 60 0 0 | chin -20 0 0").key(.42, 'i', "whipArm -30 -30 0 | head -14 0 0 | chin 0 0 0 | hip+ 0 -.6 0").key(.6, "whipArm 60 0 0 | head 0 0 0 | hip+ 0 0 0 | chin -20 0 0").key(.72, 'i', "whipArm -30 -30 0 | head -16 0 0 | chin 0 0 0 | hip+ 0 -.6 0")
                // Then it goes the other way out of spite.
                .key(1, "whipArm 10 -40 0 | crown 0 -40 0 | chin -24 0 0 | head 10 0 0").key(1.3, 'o', "head 16 50 0 | jaw -24 0 0 | chest 0 24 0 | rider 0 0 14 | whipArm 40 0 0 | crown 10 0 -10").key(1.8, "head 14 54 0 | jaw -10 0 0 | rider 0 0 22 | crown 10 20 -20").key(2.2, "head 14 50 0 | jaw -26 0 0 | rider 0 0 16 | whipArm 60 20 0 | chin -30 0 0").key(2.6, 'i', "whipArm -34 10 0 | head -16 20 0 | jaw 0 0 0 | chin 0 0 0 | hip+ 0 -.8 0").key(3, "hip+ 0 0 0 | head 0 0 0 | chest 0 0 0 | rider 0 0 0 | whipArm 0 0 0 | crown 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float t = m.time + m.seed * .37f, k = 1 - s.dead, b = wave(s.cycle * 2) * s.going, look = Ease.drift(t * .5f, m.seed + 3);
        // Carried, it lags a little behind every step, and every so often it has a better idea about the way.
        move(p, rider, 0, -Math.abs(b) * .5 * k, 0);
        turn(p, rider, b * 3 * k, 0, wave(s.cycle + .1) * -7 * s.going * k);
        turn(p, crown, -b * 4 * k, look * 44 * k, 0);
        float idea = Ease.sometimes(t, m.seed, 4.3f, 1.4f), up = idea < 0 ? 0 : Ease.over(idea, 0, .16f) * (1 - Ease.over(idea, .8f, 1));
        turn(p, whip, (34 * up + 6) * k, (look * 40 - 10) * k, 0);
        if (idea >= 0) turn(p, mouth, -Math.abs(wave(idea * 4)) * 24 * up, 0, 0);
        turn(p, reins, -36 * k, -20 * k, 0);
    }
}
