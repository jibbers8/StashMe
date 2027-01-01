package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Furious, about nothing in particular, for as long as anyone can remember. Scratches the ground behind her, one foot, the same foot, the other, and looks what that has brought up. */
public final class Chicken extends Bird {
    public Chicken() {
        super("chicken");
        walkSpeed = .8f;
        runSpeed = 2.8f;
        walkStride = .5f;
        runStride = .95f;
        walkLift = 2;
        runLift = 2.5f;
        beat = 7;
        sweep = 40;
        int[] brown = Coat.ramp(0xB06A36, .85), gold = Coat.ramp(0xD8A04C, .75), black = Coat.ramp(0x3E3436, .9), red = Coat.ramp(0xC23A32), yellow = Coat.ramp(0xD8A53C);
        // Feathers lie like slates: a pale edge under each.
        Coat feather = Coat.flat(brown).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> {
            int a = f == Paint.EAST || f == Paint.WEST ? z : x, b = f == Paint.UP || f == Paint.DOWN ? z : y, odd = Math.floorMod(Math.floorDiv(b, 2), 2);
            return Math.floorMod(b, 2) == 0 ? Math.floorMod(a + odd, 2) == 0 ? gold[3] : brown[2] : brown[Math.floorMod(a + odd, 2) == 0 ? 4 : 3];
        });
        Coat neckC = Coat.fur(gold), comb = Coat.flat(red);
        Model.Bone hip = model.root("hip", 0, 6, 0);
        hip.box(-2.5, -2.5, -3, 5, 5, 6, feather).box(-2, -3, -2, 4, 1, 4, neckC).box(-2, -1.5, -4, 4, 3, 1, feather).box(-1.5, 1, 2.6, 3, 2, 2, feather);
        Model.Bone n = hip.bone("neck", 0, 1.6, -2.6).turned(10, 0, 0);
        n.box(-1.5, -1.4, -1.5, 3, 3, 3, neckC.torn(1)).box(-1, 1, -1, 2, 3, 2, neckC);
        Model.Bone h = n.bone("head", 0, 3.6, 0).turned(-10, 0, 0);
        h.box(-1.5, 0, -2, 3, 3, 3, neckC.ink("ekr", 0xE8C23A, 0x1A1412, red[3]).on(Paint.EAST, 1, 0, "ke", "rr").on(Paint.WEST, 0, 0, "ek", "rr"));
        h.box(-.5, 1, -4, 1, 1, 2, Coat.flat(yellow)).box(-.5, -1, -2.6, 1, 2, 1, comb);
        h.cut(-.5, 2.6, -2.6, 1, comb, ". . .", ".....");
        h.bone("jaw", 0, 1, -2).joined().box(-.5, -.8, -1.6, 1, 1, 2, Coat.flat(yellow).shade(-1));
        Model.Bone t = hip.bone("tail", 0, 2, 3.4).turned(-46, 0, 0);
        t.box(-.5, -1, 0, 1, 3, 5, Coat.plate(black)).box(-1.4, -1, 0, 1, 2, 4, Coat.plate(black).shade(1)).box(.4, -1, 0, 1, 2, 4, Coat.plate(black).shade(1));
        wing(hip, 2.8, 1.6, -2, 4, 2, 4, feather, neckC.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 1.3, -2, 0), shin = leg.bone("shin", 0, -1.6, .6);
            Coat y = Coat.flat(yellow);
            leg.box(-1, -1.6, -1, 2, 2, 2, neckC);
            shin.over(-.5, -2, -.5, 1, 2, 1, -.1, y);
            shin.bone("foot", 0, -2, -.6).box(-1.5, -.4, -2.2, 1, 1, 2, y).box(.5, -.4, -2.2, 1, 1, 2, y).box(-.5, -.4, -1, 1, 1, 3, y.shade(-1));
        }
        model.mark("eyes", h, 0, 2, -2).mark("mouth", h, 0, 1, -4);
        bird(2, 1.4);
        size = new Size(.45, .85, .75);
        act(new Act("flap", 9, 9, .8, 0, 0)).walking().holds(.05, .2).key(.08, 'o', "#wings 1 | #flap 1 | hip 14 0 0 | hip+ 0 1 0 | neck 10 0 0 | jaw -24 0 0").key(.6, "#wings 1 | #flap 1 | hip 16 0 0 | hip+ 0 1.4 0 | jaw -24 0 0");
    }

    /** 0 to 1 as she scratches, or less than 0. */
    private static float scratch(Motion m) {
        return m.mood == Motion.EAT ? Ease.sometimes(m.time, m.seed + 17, 5.5f, 1.5f) : -1;
    }

    @Override
    protected float pecks(Motion m, State s) {
        return 1 - Beast.swell(scratch(m), 6);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float f = scratch(m), free = Beast.idle(m, s) * m.moodIn;
        if (f < 0 || free <= 0) return;
        float k = Beast.swell(f, 6) * free, q = Math.min(2.999f, f * 3), u = q - (int) q;
        int foot = (int) q == 1 ? 1 : 0;
        // Forward in the air, and back along the ground with all she has.
        float reach = u < .4f ? Ease.mix(0, -1.7f, Ease.soft(u / .4f)) : u < .7f ? Ease.mix(-1.7f, 2, Ease.soft((u - .4f) / .3f)) : Ease.mix(2, 0, Ease.soft((u - .7f) / .3f));
        s.aim[foot * 8 + 2] += reach * k;
        s.lift[foot] += (u < .4f ? 2 * (float) Math.sin(Math.PI * u / .4f) : u > .7f ? 1.4f * (float) Math.sin(Math.PI * (u - .7f) / .3f) : 0) * k;
        move(p, hip, (foot == 0 ? -.7 : .7) * k, -.3 * k, 0);
        turn(p, hip, -12 * k, (foot == 0 ? 7 : -7) * k * (float) Math.sin(Math.PI * u), 0);
        turn(p, head, 10 * k, 0, 0);
    }
}
