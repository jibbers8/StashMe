package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Nub. Not that sort of goblin. There is a hat, and it is clean. */
public final class GoblinCook extends Goblin {
    public GoblinCook() {
        super("goblin.cook", Coat.ramp(0x9BA368, .72));
        // He stands up straight. One does, in an apron.
        hunch = 4;
        readyHunch = 4;
        runHunch = 16;
        knees = .3f;
        readyKnees = .5f;
        restless = 1.3f;
        Coat sack = Coat.cloth(Coat.ramp(0x8C7A58)), linen = Coat.cloth(Coat.ramp(0xD8CCAE, .8));
        bottom(7.5, 8, 6, sack, sack.shade(-1), 2.4);
        trunk(8, 7, 6, skin);
        chestBone.over(-4, 0, -3, 8, 7, 6, .3, sack.torn(1));
        // He tastes everything twice.
        chestBone.box(-3.5, -.6, -4.4, 7, 5, 2, sack).over(-3, -.6, -4.6, 6, 7, 2, .2, linen);
        Model.Bone a = hipBone.bone("flap", 0, 1.5, -5), b = hipBone.bone("tails", 0, 1, 3.4);
        a.over(-3.5, -7, -.5, 7, 7, 1, .1, linen.patches(5, true, Coat.flat(Coat.ramp(0x9A5A34))));
        b.over(-1, -5, -.5, 2, 5, 1, .1, linen.torn(1));
        arms(5.2, 5.5, 4, 4.2, sack);
        chin = 6;
        tusk = 1;
        scowl = -14;
        raised = 1;
        lobe = 2;
        face = new String[]{".........", "..5...5..", ".wk1.1kw.", ".ww1.1ww.", "3.......3", "5.1...1.5"};
        head(7, -1, 1, -12, 4);
        headBone.over(-4, 6.6, -5, 8, 2, 7, .4, linen).over(-4, 8.8, -5, 8, 4, 7, .8, linen.shade(1)).box(-2, 13, -3, 5, 2, 5, 0, 0, -8, linen.shade(1));
        Coat iron = Coat.plate(IRON);
        Model.Bone l = model.get("handR").bone("ladle", 0, 0, 0);
        l.box(-.5, -.5, -11, 1, 1, 14, Coat.shaft(Coat.ramp(0x7A5A38))).box(-1.5, -2, -14, 3, 2, 3, iron).box(-1, -.6, -13.5, 2, 1, 2, Coat.flat(Coat.ramp(0x9A6A2E)));
        model.mark("tip", l, 0, 0, -13).mark("eyes", headBone, 0, 4, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        arms(hand(6, 4, -5, 10, 60, 0), hand(6, 4, -6, 10, 60, 0), hand(6, 4, -5, 10, 60, 0), hand(-5.4, .4, -1, 50, -20, 0, -30), hand(-5, 3, -6, 0, 20, 0), hand(-6, 0, -1, 0, 0, 0));
        loose();
        size = new Size(.75, 1.6, 1.15);
        String ladle = "handR@ ";
        act(new Act("nod", 9, 9, .7, 0, 0)).walking().key(.12, "head 8 0 0").key(.26, "head -14 0 0").key(.4, "head 4 0 0").key(.52, "head -8 0 0");
        act(new Act("shrug", 9, 9, 1.2, 0, 0)).walking().holds(.1, .3).key(.28, 'o', "handL@ -8 5 -5 30 24 -80 | " + ladle + "8 6 -5 -30 50 0 | armR+ 0 1.2 0 | armL+ 0 1.2 0 | head 4 0 12").key(.8, "head 2 0 14");
        act(new Act("point", 9, 9, 1.5, 0, 0)).walking().holds(.1, .3).key(.36, 'o', ladle + "4 8 -8 0 10 0 | chest -4 12 0 | head 0 -8 0").key(.6, ladle + "4 7.6 -7.4 0 4 0").key(.8, ladle + "4 8.2 -8.2 0 12 0").key(1.1, ladle + "4 8 -8 0 8 0");
        Clip c = act(new Act("laugh", 9, 9, 1.7, 0, 0)).walking().holds(.1, .3).key(.18, 'o', "chest 14 0 0 | head 14 0 0 | jaw -34 0 0");
        for (int i = 0; i < 6; i++) c.key(.32 + i * .17, "hip+ 0 " + (i % 2 == 0 ? 1.2 : -.6) + " 0 | head " + (i % 2 == 0 ? 6 : 16) + " 0 " + (i % 4 - 1.5) * 4 + " | jaw " + (i % 2 == 0 ? -14 : -38) + " 0 0");
        act(new Act("sigh", 9, 9, 1.8, 0, 0)).walking().holds(.2, .4).key(.5, 's', "chest 8 0 0 | head 8 0 0").key(1.1, 's', "chest -10 0 0 | head -14 0 0 | jaw -12 0 0 | " + ladle + "6 1 -4 10 20 0");
        c = act(new Act("wave", 9, 9, 1.6, 0, 0)).walking().holds(.1, .3);
        for (int i = 0; i < 5; i++) c.key(.26 + i * .22, "handL@ " + (i % 2 == 0 ? -9 : -6) + " 12 -3 0 80 " + (i % 2 == 0 ? 30 : -24) + " | chest 0 0 -4 | hip+ 0 " + i % 2 + " 0");
        c = act(new Act("glad", 9, 9, 1.4, 0, 0)).walking().holds(.08, .3);
        for (int i = 0; i < 4; i++) c.key(.2 + i * .24, "hip+ 0 " + (i % 2 == 0 ? 2.4 : -1.4) + " 0 | head 10 0 " + (i % 2 == 0 ? 8 : -8) + " | " + ladle + "7 11 -2 0 80 0 | handL@ -7 11 -2 0 80 0 | jaw -26 0 0");
        act(new Act("sorry", 9, 9, 1.8, 0, 0)).walking().holds(.2, .4).key(.45, 's', "chest -8 0 0 | head -16 10 0 | " + ladle + "2 2 -5 40 40 0 | handL@ -1 2 -5 -40 0 0").key(1, "head -14 -10 4");
        act(new Act("cross", 9, 9, 1.5, 0, 0)).walking().holds(.1, .3).key(.2, 'o', "chest 8 0 0 | " + ladle + "7 10 -3 0 90 0").key(.4, 'i', "chest -8 0 0 | " + ladle + "4 7 -8 0 30 0 | jaw -30 0 0").key(.6, ladle + "6 9 -4 0 80 0").key(.8, 'i', ladle + "4 7 -8 0 30 0 | jaw -36 0 0").key(1.05, "head -6 0 0 | jaw -8 0 0");
        // Stirs, tastes, has an opinion.
        act(new Act("work", 9, 9, 3.2, 0, 0)).holds(.25, .3).key(.3, 's', ladle + "3 5 -7 0 -50 0 | head -14 0 0 | chest -6 0 0").key(.6, ladle + "0 5 -8 20 -50 0").key(.9, ladle + "3 5 -9 0 -50 0").key(1.2, ladle + "4 5 -7 0 -50 0").key(1.5, ladle + "1 5 -8 20 -50 0")
                .key(2, 's', ladle + "4 7 -4 60 10 0 | head 4 -10 0 | chest 0 0 0 | jaw -24 0 0").key(2.4, "jaw -2 0 0 | head 10 0 0").key(2.8, "head 2 14 12");
    }
}
