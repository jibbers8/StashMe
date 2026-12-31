package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * An old man waiting for a coach. Left alone it draws up one leg and does nothing at all, until it does ("stab"): then one can see the fish
 * go all the way down. When it does not like something it is all neck.
 */
public final class Heron extends Bird {
    private final int neck2, neck3, lump;

    public Heron() {
        super("heron");
        walkSpeed = .55f;
        runSpeed = 1.6f;
        walkStride = .95f;
        runStride = 1.4f;
        walkDown = .72f;
        walkLift = 5;
        beat = 1.15f;
        sweep = 34;
        upright = 22;
        level = -2;
        int[] grey = Coat.ramp(0x8496A6, .8), white = Coat.ramp(0xE2E4DC, .5), slate = Coat.ramp(0x39424E, .9), bill = Coat.ramp(0xE0A84A, .8), shank = Coat.ramp(0x8A7A4C, .8);
        Coat cloak = Coat.fur(grey), pale = Coat.fur(white), dark = Coat.fur(slate), horn = Coat.flat(bill), stilt = Coat.flat(shank);
        Model.Bone hip = model.root("hip", 0, 14.6, 1);
        hip.box(-2, -2, -4, 4, 4, 8, cloak.bottom(1, pale)).box(-1.5, -2.4, -5, 3, 4, 2, pale);
        // Long loose feathers on its breast, that the wind moves.
        hip.bone("bib", 0, -1.8, -4.6).box(-1, -4, -.5, 2, 4, 1, pale.torn(2));
        Model.Bone n = hip.bone("neck", 0, .6, -4).turned(-58, 0, 0);
        n.box(-1, -.6, -1, 2, 5, 2, pale.flank(0, 0, "", ".1", "", ".1"));
        Model.Bone n2 = n.bone("neck2", 0, 4, 0).turned(84, 0, 0);
        n2.box(-1, -.6, -1, 2, 5, 2, pale.ink("k", slate[2]).on(Paint.NORTH, 0, 0, "k.", "", ".k", "", "k."));
        Model.Bone n3 = n2.bone("neck3", 0, 4, 0).turned(-58, 0, 0);
        n3.box(-1, -.6, -1, 2, 5, 2, pale.ink("k", slate[2]).on(Paint.NORTH, 0, 0, ".k", "", "k.", "", ".k"));
        Model.Bone h = n3.bone("head", 0, 4.2, 0).turned(10, 0, 0);
        h.box(-1, -.6, -2.6, 2, 2, 4, pale.ink("ek", 0xF0C848, slate[2]).flank(0, 0, "kkkk", ".e..").on(Paint.UP, 0, 0, "kk", "kk", "kk", "kk"));
        h.box(-.5, 0, -7.6, 1, 1, 5, horn);
        h.bone("jaw", 0, 0, -2.4).joined().box(-.5, -1, -4.6, 1, 1, 5, horn.shade(-1));
        h.bone("plume", 0, 1, 1).joined().turned(-24, 0, 0).box(-.5, -.5, 0, 1, 1, 5, dark);
        // What has just been swallowed.
        n3.bone("lump", 0, 4, 0).box(-1.5, -1.5, -1.5, 3, 3, 3, pale.shade(-1));
        hip.bone("tail", 0, 1, 3.6).turned(-14, 0, 0).box(-1.5, -.5, 0, 3, 1, 3, cloak.shade(-1));
        wing(hip, 2.4, 1.8, -3, 7, 8, 5, cloak, dark);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 1, -1.6, .6), shin = leg.bone("shin", 0, -5.8, 1.2);
            leg.box(-1, -2, -1, 2, 3, 2, pale).box(-.5, -5.8, -.5, 1, 5, 1, stilt);
            shin.box(-.5, -6.4, -.5, 1, 7, 1, stilt);
            shin.bone("foot", 0, -6.4, -1.2).box(-.5, -.8, -2.6, 1, 1, 4, stilt).box(-1.5, -.8, -1.6, 1, 1, 1, stilt).box(.5, -.8, -1.6, 1, 1, 1, stilt);
        }
        model.mark("eyes", h, 0, .5, -2).mark("mouth", h, 0, 0, -7.6);
        bird(2.6, 1.4);
        neck2 = n2.index;
        neck3 = n3.index;
        lump = model.get("lump").index;
        dangle("bib", 0, -4, 0, 60, 5, 200, 30);
        size = new Size(.6, 1.7, 1.5);
        act(new Act("stab", 9, 9, 4.6, 0, 0)).holds(.4, .5)
                .key(.9, "hip -10 0 0 | neck 12 0 0 | neck2 16 0 0 | neck3 -26 0 0 | head -46 0 0")
                .key(1.7, "hip -14 0 0 | neck 14 0 0 | neck2 20 0 0 | neck3 -30 0 0 | head -46 0 0")
                .key(1.79, 'i', "hip -46 0 0 | hip+ 0 -2 0 | neck -34 0 0 | neck2 -72 0 0 | neck3 40 0 0 | head -26 0 0 | jaw -24 0 0")
                .key(1.95, "jaw -6 0 0")
                .key(2.4, "hip 0 0 0 | hip+ 0 0 0 | neck 0 0 0 | neck2 0 0 0 | neck3 10 0 0 | head 0 0 0")
                .key(2.6, 'o', "neck 10 0 0 | neck2 -10 0 0 | neck3 30 0 0 | head 44 0 0 | jaw -30 0 0")
                .key(2.75, "head 56 0 0 | jaw -10 0 0").key(2.9, 'o', "head 40 0 0 | jaw -34 0 0").key(3.05, "head 56 0 0 | jaw 0 0 0 | lump+ 0 0 0")
                .key(3.9, 'l', "neck3 20 0 0 | head 20 0 0 | lump+ 0 -11 0")
                .key(4.1, "neck 0 0 0 | neck2 0 0 0 | neck3 0 0 0 | head 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float air = m.grounded || m.swimming ? 0 : 1 - s.dead, up = m.alert * (1 - air) * (1 - s.dead);
        // In the air its neck is folded back on its shoulders.
        turn(p, neck, -44 * air + 30 * up, 0, 0);
        turn(p, neck2, 122 * air - 52 * up, 0, 0);
        turn(p, neck3, -96 * air + 28 * up, 0, 0);
        turn(p, head, 30 * air, 0, 0);
        // Left alone, on one leg, and now and then the other.
        float k = (1 - air) * (1 - s.dead) * (1 - s.going) * (1 - s.rooted) * (1 - m.alert) * (m.mood == Motion.SLEEP ? 1 - m.moodIn : 1), turns = m.time * .045f + m.seed * .173f, f = turns - (float) Math.floor(turns);
        if (k > 0) oneLeg(p, s, (int) Math.floor(turns) & 1, k * Ease.over(f, .06f, .14f) * (1 - Ease.over(f, .9f, .98f)));
    }

    private void oneLeg(Pose p, State s, int up, float k) {
        int side = up == 0 ? 1 : -1;
        move(p, hip, -.9 * side * k, 0, 0);
        turn(p, hip, 0, 0, side * 2 * k);
        s.lift[up] += 7 * k;
        s.aim[up * 8 + 2] += 1.5f * k;
        s.aim[up * 8 + 4] -= .9f * k;
        s.aim[(1 - up) * 8] -= -.8f * side * k;
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // In the air the wind lays them along it.
        if (!m.grounded) p.set[model.get("bib").index * 9 + 7] = .3f;
        // Only there while there is something on its way down.
        float y = p.set[lump * 9 + 4], k = y < -.05f && y > -10.8f ? 1 : .001f;
        for (int i = 6; i < 9; i++) p.set[lump * 9 + i] = k;
        // From the middle of its neck on it follows the bend.
        if (y < -4) p.set[lump * 9 + 5] += Math.max(-4, y + 4) * .4f;
    }

    @Override
    protected void roost(Pose p, State s, float k) {
        turn(p, neck, 26 * k, 0, 0);
        turn(p, neck2, 30 * k, 0, 0);
        turn(p, neck3, -44 * k, 0, 0);
        oneLeg(p, s, 1, k);
    }
}
