package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * By night all corners. By day it hangs by its feet, which are where one puts it, wrapped up in itself (SLEEP), and if somebody passes with a
 * light it looks out from under one wing and shuts it again ("peep").
 */
public final class Bat extends Bird {
    public Bat() {
        super("bat");
        walkSpeed = .2f;
        runSpeed = .6f;
        walkStride = .2f;
        runStride = .3f;
        beat = 6.5f;
        sweep = 50;
        rake = 14;
        upright = 30;
        level = 24;
        int[] brown = Coat.ramp(0x6E5040, 1), skin = Coat.ramp(0x4A3640, 1), pink = Coat.ramp(0xB4786C);
        Coat fur = Coat.fur(brown), web = Coat.flat(skin).ink("b", skin[4]).flank(0, 0, "bbbbb", "..b..", ".b..b"), ear = Coat.flat(skin).ink("p", pink[3]);
        Model.Bone hip = model.root("hip", 0, 3, 0);
        hip.box(-1.5, -1.5, -2, 3, 3, 4, fur.bottom(1, fur.shade(1)));
        Model.Bone n = hip.bone("neck", 0, .2, -1.8);
        n.box(-1, -1, -.6, 2, 2, 1, fur.shade(1));
        Model.Bone h = n.bone("head", 0, .2, -.4);
        h.box(-1.5, -1.4, -2.4, 3, 3, 3, fur.ink("kn", 0x120C0C, pink[2]).on(Paint.NORTH, 0, 0, "...", "k.k", ".n."));
        h.bone("jaw", 0, -.8, -1.4).joined().box(-.5, -.8, -1.4, 1, 1, 2, ear.shade(1));
        for (int i = -1; i <= 1; i += 2) h.side(i, "ear", 1, 1.4, -1).joined().turned(0, 0, i * -14).front(-1, 0, 0, 1, ear, " .", "p.", "p.");
        hip.bone("tail", 0, 0, 1.8).box(-1, -.5, 0, 2, 1, 2, web.torn(1));
        wing(hip, 1.9, 1.4, -2, 5, 6, 5, web, web);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", .8, -.8, 1.4), shin = leg.bone("shin", 0, -1, .3);
            leg.over(-.5, -1, -.5, 1, 1, 1, -.1, fur);
            shin.over(-.5, -1, -.5, 1, 1, 1, -.2, ear);
            shin.bone("foot", 0, -1, -.3).over(-.5, -.4, -.8, 1, 1, 1, -.1, ear);
        }
        model.mark("eyes", h, 0, .3, -2.4).mark("mouth", h, 0, -.6, -2.4);
        bird(.6, .4);
        size = new Size(.4, .4, .3);
        act(new Act("peep", 9, 9, 2.6, 0, 0)).walking().holds(.2, .4).key(.5, "wingR 0 50 -20 | head 0 -46 0").key(1.5, 'l', "wingR 0 50 -20 | head 0 -46 0 | jaw 0 0 0").key(1.75, "jaw -34 0 0").key(2, "jaw 0 0 0 | wingR 0 0 0 | head 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float air = m.grounded ? 0 : 1 - s.dead;
        if (air > 0) {
            // It never went anywhere in a straight line.
            float t = m.time + m.seed * .1f;
            move(p, hip, wave(t * 1.7) * 2.6 + wave(t * 2.9) * 1.2, wave(t * 2.3) * 2.4, wave(t * 1.3) * 1.6);
            turn(p, hip, wave(t * 2.3 + .2) * 14, 0, wave(t * 1.7 + .25) * 24);
        }
    }

    @Override
    protected void roost(Pose p, State s, float k) {
        // Head down, and nothing holding it but its toes.
        float sway = wave(s.time * .24) * 3 * k;
        move(p, hip, 0, -2 * model.bones.get(hip).y * k, 0);
        turn(p, hip, (-90 - upright) * k, 0, sway);
        turn(p, neck, 34 * k, 0, 0);
        turn(p, wingR, 0, -10 * k, 0);
        turn(p, wingL, 0, 10 * k, 0);
        for (int i = 0; i < limbs.size(); i++) {
            Model.Bone leg = model.bones.get(limbs.get(i).a);
            s.lift[i] = 0;
            s.aim[i * 8] = Ease.mix(s.aim[i * 8], leg.x, k);
            s.aim[i * 8 + 1] = Ease.mix(s.aim[i * 8 + 1], -.6f, k);
            s.aim[i * 8 + 2] = Ease.mix(s.aim[i * 8 + 2], -.6f, k);
            s.aim[i * 8 + 4] += (float) Math.PI * k;
        }
    }
}
