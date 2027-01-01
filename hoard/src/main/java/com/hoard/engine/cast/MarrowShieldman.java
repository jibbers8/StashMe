package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** House Marrow does not make walls of stone. Black iron from his knees to his eyes, with the white hammer on it, and he leans on it and walks. */
public final class MarrowShieldman extends Soldier {
    static final int[] IRON = Coat.ramp(0x4C5058, 1.05), EMBER = Coat.ramp(0xB8432A), WHITE = Coat.ramp(0xDAD3C4);

    public MarrowShieldman() {
        super("marrow shieldman");
        restless = .3f;
        hunch = 4;
        readyHunch = 11;
        walkSpeed = 1.3f;
        runSpeed = 3.6f;
        readyKnees = 2.4f;
        wears(this, 8);
        face(0xB07A58, 0x3E3020, 0x7A3A1E, false, 5);
        helm(this);
        Coat black = Coat.plate(IRON).ink("ksr", 0xE6E0D2, 0xC24A2C, 0x777C84);
        String[] rows = new String[24];
        for (int i = 0; i < rows.length; i++) {
            String in = i >= 6 && i < 6 + 2 * HAMMER.length ? HAMMER[(i - 6) / 2] : ".......";
            StringBuilder b = new StringBuilder("r");
            // Twice as large as it is anywhere else.
            for (int j = 0; j < 6; j++) b.append(in.charAt(j)).append(in.charAt(j));
            rows[i] = i == 0 || i == 23 ? "rrrrrrrrrrrrrr" : b.append("r").toString();
        }
        Model.Bone d = model.get("handL").bone("shield", 0, 0, 0);
        d.front(-7, -13, -3, 1, black, rows).box(-7, -13, -2.4, 1, 24, 1, Coat.plate(IRON).shade(-1)).box(6, -13, -2.4, 1, 24, 1, Coat.plate(IRON).shade(-1)).box(-3, -.5, -2, 6, 1, 1, Coat.leather(DARK));
        d.box(-7.4, 9.6, -3.5, 15, 2, 1, Coat.plate(IRON).shade(1)).box(-7.4, -13.4, -3.5, 15, 2, 1, Coat.plate(IRON).shade(1));
        // A smith's hammer with a longer handle, and nothing knightly about it.
        Model.Bone s = shaft(11, 5, Coat.shaft(Coat.ramp(0x5E4632)));
        s.box(-1.5, -3.5, -14, 3, 7, 4, Coat.plate(STEEL)).box(-2, -4.5, -14.5, 4, 2, 5, Coat.plate(STEEL).shade(1)).box(-1, 3, -13.4, 2, 2, 3, Coat.plate(STEEL).shade(-1)).box(-1, -1, 4, 2, 2, 2, Coat.cloth(EMBER));
        model.mark("tip", s, 0, 0, -14).mark("root", s, 0, 0, -4);
        shielded();
        hangSkirts(8);
        sized(1.95, 2);
        smash(.72, 1.45, 2.7, .8);
        bash(.95, 1.8, 2.1, 1.3);
        cheer();
    }

    /** Black over red, the apron of the house in front, and as much iron as he can carry, which is his own and he made it. */
    static void wears(Soldier o, int down) {
        Coat iron = Coat.plate(IRON), red = Coat.cloth(Coat.ramp(0x7E3222)), hide = Coat.leather(Coat.ramp(0x3A302C));
        o.dress(hide, iron.shade(-1), 6, red, Coat.mail(Coat.ramp(0x565A62)), Coat.leather(Coat.ramp(0x4E3A2E)), down);
        o.chestBone.over(-4.5, 1, -2.5, 9, 9, 5, .6, iron.ink("ks", 0xDAD3C4, 0xB8432A).on(Paint.NORTH, 1, 0, HAMMER)).over(-4.5, 0, -2.5, 9, 1, 5, .8, Coat.plate(Coat.ramp(0xA8623C)));
        o.hipBone.over(-4, 1, -2.5, 8, 2, 5, .75, Coat.leather(DARK).ink("b", 0xA9AEB0).on(Paint.NORTH, 2, 0, "bbbb", "b..b"));
        o.model.get("skirt").over(-3, -down - 1, -.9, 6, down + 1, 1, .1, hide.ink("o", 0x1A1210).on(Paint.NORTH, 1, 3, "o...", "", "...o", ".o..").torn(1));
        o.both("leg", b -> b.box(-2.3, -6.4, -2.8, 5, 3, 3, iron.shade(1)));
        o.pauldrons(iron.band(2, 1, Coat.plate(Coat.ramp(0xA8623C))), 6, .5);
    }

    /** Open below, for the beard, and a bar down the nose. */
    static void helm(Soldier o) {
        Coat iron = Coat.plate(IRON);
        o.headBone.over(-4, 5, -4.5, 8, 4, 8, .6, iron).box(-.5, 2, -5.8, 1, 5, 1, iron.shade(2)).over(-4, 1, -1, 8, 4, 5, .55, iron.shade(-1)).over(-4, 4.8, -4.5, 8, 1, 8, .8, Coat.plate(Coat.ramp(0xA8623C))).box(-3, 9.5, -3.5, 6, 1, 6, iron.shade(1));
        o.headBone.box(-.5, 9.6, -4.4, 1, 2, 8, Coat.cloth(EMBER));
    }
}
