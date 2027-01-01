package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The big one that goes in front: all shoulders, and a jaw that could hold the door by itself. The shield was somebody's front door, and still has the knocker on it. */
public final class GoblinShield extends Goblin {
    public GoblinShield() {
        super("goblin shield", PINE);
        restless = 1.4f;
        walkSpeed = 1.3f;
        runSpeed = 3.6f;
        runStride = 1.7f;
        walkStride = 1.05f;
        readyKnees = 1.2f;
        hunch = 20;
        readyHunch = 26;
        runHunch = 32;
        bob = 1.1f;
        sway = 1.5f;
        Coat hide = Coat.leather(HIDE), dark = Coat.leather(DARK_HIDE), sack = Coat.cloth(Coat.ramp(0x8C7A58));
        bottom(8, 10, 6, dark, sack.shade(-1), 3.2);
        loincloth(hide, 6, 5, 3);
        hipBone.over(-5, 1, -3, 10, 2, 6, .5, hide.ink("ij", 0xA9AEB0, 0x5E6266).on(Paint.NORTH, 3, 0, "iij", "ijj"));
        trunk(13, 8, 7, skin.on(Paint.NORTH, 4, 3, ".1.1.", ".....", "1.0.1"));
        // A mail shirt that stops where he does not, and a fur tied over the shoulders.
        chestBone.over(-6.5, 3, -3.5, 13, 5, 7, .35, Coat.mail(IRON).torn(2));
        chestBone.over(-5.5, 5.5, .6, 11, 4, 4, .5, Coat.fur(Coat.ramp(0x6B4A34)));
        arms(7.8, 6.5, 5, 5, hide);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = model.get(i > 0 ? "armR" : "armL");
            arm.over(-1, -4, -1, 2, 5, 2, .7, skin);
            arm.over(-1.5, -1, -2, 3, 3, 4, .7, Coat.plate(IRON).patches(5, true, Coat.flat(Coat.ramp(0x7A4A30))));
            arm.box(1.8, 1.2, -.5, 2, 1, 1, Coat.bone(TOOTH));
            model.get(i > 0 ? "foreR" : "foreL").over(-1, -4, -1, 2, 4, 2, .6, dark.band(1, 1, Coat.flat(IRON)));
        }
        // Wider than it is high, no neck, no ears to speak of, and two teeth it can nearly see.
        skull = 11;
        crown = 5;
        chin = 12;
        tusk = 4;
        lobe = 2;
        eyeRow = 1;
        ridge = -5.8;
        eyeIn = 1.5;
        face = new String[]{"..5.....5..", "11yk0.0ky11", "11yy1.1yy11", "322.....223", "5..1...1..5"};
        head(7, -3, 1, -14, 2);
        // The stewpot. There is still some stew.
        Coat pot = Coat.plate(Coat.ramp(0x50545C)).ink("st", 0x8A5A2C, 0x6E8A3A);
        headBone.over(-4.5, 6, -6, 9, 5, 8, .5, pot.on(Paint.NORTH, 6, 3, "s", "s").on(Paint.EAST, 2, 2, "s", "t", "s"));
        headBone.over(-4.5, 5.9, -6, 9, 1, 8, 1, pot.shade(1));
        headBone.over(-3.5, 11, -5, 7, 1, 6, .3, pot);
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 5.2 : -7.2, 9, -3, 2, 1, 2, pot.shade(2));

        Coat plank = Coat.wood(Coat.ramp(0x84592F)), band = Coat.plate(Coat.ramp(0x5C5F66));
        Model.Bone door = model.get("handL").bone("door", 0, 0, 0);
        door.box(-1, -.5, -1.5, 2, 1, 1, band);
        String[] gaps = new String[22];
        java.util.Arrays.fill(gaps, "...k...k...k..");
        Coat boards = plank.ink("kdh", 0x2A1C14, 0x3A2618, 0x1A1210).on(Paint.NORTH, 0, 0, gaps).on(Paint.SOUTH, 0, 0, gaps);
        door.box(-7, -12, -3.5, 14, 22, 2, boards.on(Paint.NORTH, 4, 13, ".d..h", "d..h.", "..h..").on(Paint.NORTH, 9, 1, "hd", ".h", ".d"));
        door.box(-7.3, 4, -4.1, 15, 2, 1, band.on(Paint.NORTH, 1, 0, "5..5..5..5..5"));
        door.box(-7.3, -9, -4.1, 15, 2, 1, band.on(Paint.NORTH, 1, 0, "5..5..5..5..5"));
        Coat brass = Coat.plate(Coat.ramp(0xC08A34));
        door.box(-1.5, 1, -4.6, 3, 2, 1, brass);
        Model.Bone ring = door.bone("ring", 0, 1.6, -5.2);
        ring.front(-1.5, -3, -.5, 1, brass, "...", ". .", "...");

        Model.Bone spear = model.get("handR").bone("spear", 0, 0, 0);
        spear.box(-.5, -.5, -14, 1, 1, 25, Coat.shaft(Coat.ramp(0x7A5A38)));
        spear.over(-.5, -.5, -14, 1, 1, 2, .3, Coat.cloth(RUST));
        spear.cut(-.5, -1.5, -20, 1, Coat.plate(IRON).ink("w", 0xDCE0E0), "  w3332", "ww43333", "  w3322");
        model.mark("tip", spear, 0, 0, -20).mark("root", spear, 0, 0, -8).mark("eyes", headBone, 0, 4, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1.6f;
        limbs.get(footL).readyFront = 3;
        limbs.get(footR).readyFront = -2;
        arms(hand(8, -2, -2, 0, 72, 0), hand(8.5, 4, 1, 12, 8, 0), hand(9, 1, 1, 10, 20, 0),
                hand(-8.5, 3, -4, 8, 18, 0), hand(-4.5, 4.5, -7.5, 4, 22, 0), hand(-7, 4, -6, 6, 26, 0));
        loose();
        dangle("ringL", 0, -2.5, 0, 12, 1.4, 420, 70);
        behind(.03, "head");
        size = new Size(1, 1.6, 1.25).part("head", -6, 0, -7, 12, 12, 9, 1.4).part("chest", -6.5, 0, -4, 13, 9, 9, 1).part("hip", -5, -7, -3, 10, 10, 6, .9).part("doorL", -7, -12, -4, 14, 22, 3, 0);

        // The spear goes up like a mast, so that one sees it over the pot; then it is level, and then it comes. Out over the edge of the door, all his weight behind it.
        act(new Act("stab", .6, .74, 1.3, 2.7, 30).going(.5, .72, .5))
                .key(.28, "chest 4 -14 0 | hip 0 -6 0 | hip+ .5 0 2.5 | head -6 14 0 | handR@ 11.5 9 -1 -10 104 0 | handL@ -5 4.5 -7.5 14 22 0")
                .key(.5, "chest 6 -28 0 | hip 0 -10 0 | hip+ .6 -1.4 3.4 | head -8 28 0 | handR@ 12 11 3 -2 8 0 | handL@ -2.5 5 -7.5 18 22 0 | footL@ 0 .5 -1")
                .key(.62, 'i', "chest -10 28 0 | hip -5 12 0 | hip+ 0 -1.6 -3 | head 12 -24 0 | handR@ 4 8 -10 -24 20 0 | handL@ -9 4 -2 34 26 0 | footL@ 0 0 -10 | footR@ 0 0 0")
                .key(.74, 'o', "chest -12 34 0 | hip -6 14 0 | hip+ 0 -1.8 -3.6 | head 12 -30 0 | handR@ 3.5 7.6 -11 -30 18 0 | handL@ -9.5 4 -1 40 26 0 | footR@ 0 0 -3 -20")
                .key(.95, 's', "chest -10 26 0 | hip -5 10 0 | hip+ 0 -1.6 -2.6 | head 10 -22 0 | handR@ 4.5 5 -8 -20 16 0 | handL@ -9 3 -2 34 22 0 | footR@ 0 0 -5 0");
        // Up comes the door, until one sees his knees under it. Then you have it in the face.
        act(new Act("bash", .7, .86, 1.45, 2, 65).going(.58, .84, 1.1))
                .key(.3, "chest 6 14 0 | hip 0 8 0 | hip+ 0 -1 3 | head -6 -12 0 | handL@ -4 8.5 -6 -8 12 8 | handR@ 9 2 3 -20 30 0 | footL@ 0 0 2")
                .key(.56, "chest 12 20 0 | hip 0 10 0 | hip+ 0 -1.6 4 | head -10 -18 0 | handL@ -3.6 12 -5.6 -14 22 14 | handR@ 9 1 4 -20 40 0 | footR@ 0 1 -4")
                .key(.72, 'i', "chest -16 -20 0 | hip -8 -10 0 | hip+ 0 -1 -4 | head 16 18 0 | handL@ -2 5.5 -12 8 38 0 | handR@ 9 2 5 -30 40 0 | footR@ 0 0 -20 | footL@ 0 0 0")
                .key(.86, 'o', "chest -20 -28 0 | hip -10 -14 0 | hip+ 0 -1.6 -4.6 | head 20 26 0 | handL@ -1.5 6 -12.6 14 44 0 | footL@ 0 0 -9 -20")
                .key(1.1, 's', "chest -14 -18 0 | hip -7 -8 0 | hip+ 0 -1.4 -2.4 | head 14 16 0 | handL@ -3 5 -9 8 28 0 | footL@ 0 0 -17.6 0");
        // Beats on the door with the shaft.
        act(new Act("taunt", 9, 9, 1.5, 0, 0)).holds(.15, .3)
                .key(.25, "chest 6 -16 0 | head 10 10 0 | handR@ 10 7 0 30 60 0 | handL@ -5 5 -7 0 26 0 | jaw -12 0 0")
                .key(.4, 'i', "chest -8 8 0 | hip+ 0 -1 0 | head 12 -4 6 | handR@ 6 6 -6 60 40 0 | jaw -34 0 0")
                .key(.62, 'o', "chest 4 -14 0 | hip+ 0 0 0 | head 10 8 -4 | handR@ 10 7 0 30 60 0 | jaw -26 0 0")
                .key(.78, 'i', "chest -8 8 0 | hip+ 0 -1 0 | head 12 -4 8 | handR@ 6 6 -6 60 40 0 | jaw -36 0 0")
                .key(1.1, 'o', "chest 10 -6 0 | hip+ 0 1 0 | head 22 4 -4 | handR@ 10 9 -1 0 80 0 | handL@ -9 6 -4 20 16 0 | jaw -42 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Left alone he rolls that neck, slowly, one way and then the other.
        float k0 = idle(m, s), a = Ease.sometimes(m.time, m.seed, 6.5f, 2.4f);
        if (a >= 0) turn(p, head, 10 * wave(a / 2) * k0, 0, 20 * wave(a) * k0);
        // Behind the door.
        if (m.guard > 0) {
            float k = m.guard * (1 - s.rooted);
            aim(s, handL, new float[]{-2.3f, 5.5f, -8}, k, 0, 24, 0);
            aim(s, handR, new float[]{9, 5, 2}, k, 14, 4, 0);
            move(p, hip, 0, -1.6 * k, 1 * k);
        }
    }
}
