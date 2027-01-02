package com.hoard.game.client.arms;

import com.hoard.rpg.Weapons;

import static com.hoard.game.client.arms.Swings.add;
import static com.hoard.game.client.arms.Swings.at;
import static com.hoard.game.client.arms.Swings.k;
import static com.hoard.game.client.arms.Swings.like;
import static com.hoard.game.client.arms.Swings.mirror;
import static com.hoard.game.client.arms.Swings.other;
import static com.hoard.game.client.arms.Swings.still;

/** What every weapon has of its own to show: how it is carried, held up and drawn back, and the moves nobody else makes. */
final class Carried {
    private Carried() {
    }

    static Hand rest(String w, boolean r) {
        switch (w) {
            case "candlewright":
                // The other hand keeps the draught off.
                return r ? new Hand(.55, -.50, -.86, 38, 34, 36) : new Hand(-.47, -.45, -.76, 26, 70, 40).open(.8);
            case "gatekeeper":
                return r ? new Hand(.86, -.86, -.86, 64, 78, 0) : new Hand(.60, -1.04, -.66, 64, 78, 0).open(1);
            case "heron":
                // As one fences, with the other hand where nobody can cut it.
                return r ? new Hand(.52, -.47, -.80, 16, 26, 0) : new Hand(-.72, -1.1, -.30, -30, 40, 0);
            case "fetch":
                return r ? new Hand(.64, -.60, -.86, 44, 22, 36) : new Hand(-.56, -.47, -.80, -16, 78, 0);
            case "woodsplitter":
                return r ? new Hand(.47, -.62, -.84, 36, 34, 60) : null;
            case "miller":
                return r ? new Hand(.46, -.68, -.92, 40, 16, 30) : null;
            case "patience":
                return r ? new Hand(.44, -.60, -.86, 44, 12, 62) : null;
            case "floe":
                return r ? new Hand(.42, -.60, -.80, 66, 8, 14) : null;
            case "longdrop":
                return r ? new Hand(.45, -.66, -.84, 30, 28, 90) : null;
            case "cutpurses":
                return r ? new Hand(.47, -.43, -.78, -4, 42, 60) : new Hand(-.52, -.47, -.72, 24, -38, 60);
            case "wasps":
                // By the wrong end, ready to go.
                return r ? new Hand(.50, -.43, -.76, 10, 74, 84) : new Hand(-.50, -.46, -.76, -10, 74, -84);
            case "briar":
                return r ? new Hand(.56, -.42, -.82, 24, 20, 0) : new Hand(-.56, -.45, -.82, -24, 20, 0);
            case "flintsteel":
                // Close together, as if to light something.
                return r ? new Hand(.38, -.50, -.80, -26, 34, 30) : new Hand(-.36, -.52, -.80, 26, 34, -30);
            case "threestring":
                return r ? null : new Hand(-.40, -.44, -.84, 90, 112, -90);
            case "kitestring":
                return r ? null : new Hand(-.42, -.40, -.84, 90, 100, -90);
            case "longwait":
                return r ? null : new Hand(-.62, -.46, -.96, 90, 100, -90);
            default:
                return null;
        }
    }

    static Hand guard(String w, boolean r) {
        switch (w) {
            case "candlewright":
                return r ? new Hand(.40, -.36, -.74, -58, 34, 40) : new Hand(-.40, -.40, -.62, 20, 80, 30).open(1);
            case "gatekeeper":
                // All of it, in front of all of us. One looks out between the bars.
                return r ? new Hand(.05, -.36, -.76, 2, 88, 0) : new Hand(-.18, -.44, -.70, 2, 88, 0).open(1);
            case "heron":
                return r ? new Hand(.36, -.40, -.74, -50, 40, 20) : new Hand(-.72, -1.1, -.30, -30, 40, 0);
            default:
                return null;
        }
    }

    static Hand drawn(String w, boolean r) {
        switch (w) {
            case "gatekeeper":
                // Aside and low: whoever waits for his moment has to see it come.
                return r ? new Hand(.74, -.76, -.90, 30, 74, 0) : new Hand(.48, -.88, -.84, 30, 74, 0).open(1);
            case "dowser":
                // Held out to the side, or its stream would run straight away from us and be hidden behind the fork of it.
                return r ? new Hand(.60, -.50, -.74, 14, 27, 0) : new Hand(.50, -.72, -.46, 14, 27, 0);
            case "heron":
                return r ? new Hand(.42, -.34, -.70, -4, 4, 40) : new Hand(-.62, -.50, -.66, -20, 60, 30).open(1);
            case "fetch":
                return r ? new Hand(.64, -.56, -.80, 34, 30, 40) : new Hand(-.60, -.22, -.62, -58, 62, 50);
            case "candlewright":
                return r ? new Hand(.55, -.24, -.80, 60, 62, 34) : new Hand(-.40, -.38, -.78, 4, 70, 30).open(1);
            case "patience":
                return r ? new Hand(.50, -.46, -.98, 4, 48, 80) : null;
            case "briar":
                return r ? new Hand(.48, -.20, -.76, 56, 70, 0) : new Hand(-.44, -.22, -.84, -56, 76, 0);
            case "flintsteel":
                // Flint above, steel below, as one strikes a light.
                return r ? new Hand(.50, -.24, -.76, -10, 40, 80) : new Hand(-.46, -.38, -.86, -4, 26, -80);
            default:
                return null;
        }
    }

    private static Hand rest(String w, int hand) {
        return Swings.rest(Weapons.of(w), hand == 0);
    }

    static void moves() {
        swords();
        greats();
        knives();
        others();
    }

    private static void swords() {
        // An eight lying on its side, the hand hardly moving, the flame doing the work.
        Hand c = rest("candlewright", 0), by = rest("candlewright", 1);
        double[][] still = {at(0, by), at(.27, by), at(.54, by)};
        add("candlewright.1", -.7, .3, 1, new double[][]{at(0, c), k(.035, .40, -.30, -.86, 50, 58), k(.055, .42, -.28, -.86, 56, 56), k(.085, .34, -.29, -.92, 30, 44), k(.11, .24, -.31, -.96, -2, 32), k(.13, .16, -.33, -.94, -44, 16), k(.15, .12, -.35, -.92, -74, 4),
                k(.23, .10, -.36, -.90, -80, 2), at(.54, c)}, still);
        add("candlewright.2", .7, -.2, -1, new double[][]{at(0, c), k(.03, .12, -.38, -.90, -62, 0), k(.05, .10, -.38, -.90, -68, 0), k(.085, .18, -.34, -.94, -38, 14), k(.11, .26, -.31, -.96, -4, 28), k(.13, .34, -.29, -.92, 38, 38), k(.15, .40, -.28, -.88, 66, 44),
                k(.23, .42, -.28, -.86, 74, 44), at(.54, c)}, still);
        like("candlewright.heavy", "sword.heavy", 0, 0, 0, 0, 0, 1);

        Hand r = rest("gatekeeper", 0), d = Swings.drawn(Weapons.of("gatekeeper"), true);
        // All three from the right and across the lower half: whoever it is meant for is to be seen over the top of it.
        add("gatekeeper.1", 0, 2.6, .8, new double[][]{at(0, r), k(.10, .74, -.74, -.78, 46, 80, 0), k(.21, .52, -.68, -.72, 28, 82, 0), k(.27, .36, -.64, -.80, 18, 84, 0), k(.32, .22, -.60, -.96, 8, 85, 0), k(.38, .10, -.60, -1.14, 0, 86, 0),
                k(.46, .05, -.61, -1.14, -4, 85, 0), k(.62, .30, -.68, -.94, 16, 82, 0), at(1.05, r)}, null);
        add("gatekeeper.2", 0, 5.4, -.8, new double[][]{at(0, r), k(.16, .70, -.52, -.70, 34, 98, -8), k(.34, .62, -.14, -.66, 26, 122, -14), k(.41, .60, -.10, -.68, 26, 124, -14), k(.46, .46, -.20, -.84, 18, 92, -10), k(.50, .30, -.38, -1.02, 10, 52, -6),
                k(.54, .18, -.56, -1.10, 4, 18, 0), k(.58, .12, -.70, -1.08, 0, -4, 0), k(.96, .13, -.70, -1.04, 0, -3, 0), at(1.5, r)}, null);
        add("gatekeeper.heavy", 0, 1, 0, new double[][]{at(0, d), k(.06, .40, -.66, -.74, 14, 84, 0), k(.12, .18, -.60, -.96, 4, 85, 0), k(.20, .14, -.62, -.94, 3, 84, 2), k(.29, .08, -.60, -.97, 1, 85, -2), k(.38, .12, -.62, -.95, 3, 84, 2), k(.46, .06, -.58, -1.12, 0, 85, 0),
                k(.60, .08, -.60, -1.08, 2, 84, 0), k(.80, .36, -.70, -.88, 18, 82, 0), at(1.2, r)}, null);

        r = rest("heron", 0);
        Hand l = rest("heron", 1);
        double[][] away = {at(0, l), at(.13, l), at(.5, l)};
        add("heron.1", .5, .5, -.6, new double[][]{at(0, r), k(.035, .46, -.36, -.52, 2, 14, 0), k(.06, .40, -.32, -.58, -2, 10, 0), k(.085, .24, -.42, -.98, -9, 17, 20), k(.10, .21, -.41, -1.06, -9, 17, 20), k(.14, .22, -.41, -1.02, -9, 17, 20), k(.21, .42, -.44, -.72, 6, 22, 10), at(.5, r)}, away);
        add("heron.2", -.4, -.6, .6, new double[][]{at(0, r), k(.035, .50, -.50, -.50, -4, 20, 90), k(.06, .44, -.48, -.58, -4, 18, 90), k(.085, .30, -.52, -.94, -14, 24, 80), k(.10, .27, -.51, -1.02, -14, 24, 80), k(.14, .28, -.51, -.99, -14, 24, 80), k(.21, .42, -.46, -.72, 6, 22, 60), at(.5, r)}, away);
        double[][] flung = {at(0, l), k(.10, -.66, -.46, -.60, -70, 30, 0, 1), k(.30, -.70, -.50, -.60, -76, 28, 0, 1), at(.62, l)};
        add("heron.3", .6, 1.6, -1.6, new double[][]{at(0, r), k(.05, .46, -.32, -.54, 3, 9, 40), k(.08, .42, -.31, -.56, 2, 9, 40), k(.11, .20, -.38, -1.14, -7, 13, 10), k(.13, .14, -.36, -1.34, -5.5, 12, 0), k(.19, .14, -.36, -1.34, -5.5, 12, 0), k(.32, .42, -.42, -.80, 8, 20, 0), at(.62, r)}, flung);
// All the way out, and both feet with it.
        add("heron.heavy", .8, 2.4, -2.2, new double[][]{at(0, drawn("heron", true)), k(.06, .46, -.32, -.54, 2, 8, 40), k(.10, .20, -.36, -1.10, -7, 13, 15), k(.13, .12, -.33, -1.46, -4.5, 10.5, 0), k(.26, .12, -.33, -1.46, -4.5, 10.5, 0), k(.42, .42, -.42, -.80, 8, 20, 0), at(.85, r)}, flung);

        like("fetch.1", "sword.throw", 0, 0, 0, 0, 0, 1);
        other("fetch.1", .70, -.76, -.78, 52, 14, 40);
        like("fetch.heavy", "sword.throw", 0, 0, 0, 0, 0, 1.2);
        other("fetch.heavy", .70, -.76, -.78, 52, 14, 40);
        like("fetch.jab.1", "sword.1", .02, -.08, 0, 0, 0, .8);
        like("fetch.jab.2", "sword.2", .02, -.08, 0, 0, 0, .8);
    }

    private static void greats() {
        Hand r = rest("woodsplitter", 0);
        // Off the shoulder and into the block, where it stays until it is worked loose.
        add("woodsplitter.1", -.3, 3.2, .5, new double[][]{at(0, r), k(.08, .49, -.58, -.80, 32, 40, 70), k(.17, .55, -.14, -.66, 20, 86, 80), k(.235, .56, .09, -.60, 16, 112, 82), k(.27, .55, .12, -.60, 15, 116, 82), k(.298, .38, .12, -.76, 9, 98, 82), k(.319, .24, .0, -.98, 5, 56, 82),
                k(.337, .15, -.22, -1.06, 1, 24, 82), k(.359, .09, -.44, -1.04, -3, 5, 82), k(.387, .06, -.61, -1.0, -5, -7, 82), k(.42, .06, -.585, -1.0, -5, -3, 80), k(.46, .06, -.605, -.99, -5, -6, 82), k(.55, .07, -.60, -.97, -4, -5, 82), k(.64, .13, -.52, -.90, 7, 11, 58), k(.73, .09, -.57, -.90, -9, 1, 94),
                k(1.02, .465, -.645, -.83, 37, 29, 58), at(1.14, r)}, null);
        // Pulled out, and the whole of it round: down past the hip, up behind, a moment at the top, and through the floor. It is one turn, so what goes up does not stop to come down.
        add("woodsplitter.2", -.4, 5.4, .8, new double[][]{k(0, .20, -.62, -.84, 8, 4, 78), k(.07, .36, -.60, -.70, 14, -36, 80), k(.14, .72, -.48, -.50, 16, -100, 84), k(.21, .86, -.16, -.42, 14, -168, 86), k(.28, .67, .17, -.46, 11, -208, 88), k(.335, .43, .29, -.50, 8, -226, 88), k(.3814, .26, .22, -.74, 5, -254, 88),
                k(.407, .14, .08, -.98, 1, -296, 88), k(.4286, .05, -.14, -1.06, -3, -328, 88), k(.454, -.01, -.36, -1.04, -7, -347, 88), k(.4915, -.04, -.56, -1.0, -9, -360, 88), k(.535, -.02, -.49, -1.0, -8, -350, 83), k(.60, -.04, -.55, -.99, -9, -359, 88), k(.67, -.035, -.535, -.98, -9, -356, 87), k(.92, -.03, -.54, -.97, -8, -356, 88),
                k(1.05, .06, -.50, -.88, 0, -348, 68), k(1.27, .465, -.65, -.83, 37, -332, 58), k(1.40, r.x, r.y, r.z, r.az, r.el - 360, r.roll)}, null);
        // Out to the right, across, round behind us and out to the right again: the next one begins where this one ends.
        r = rest("miller", 0);
        double[] ys = {0, -.05, .04, -.02, .06, .02}, tilts = {0, 5, -4, 7, -6, 10};
        for (int i = 0; i < 6; i++) {
            double y = ys[i], tilt = tilts[i];
            add("miller." + (i + 1), i == 5 ? -3.4 : -1.8, .3, i == 5 ? 4 : 2.2, new double[][]{k(0, .60, -.34 + y, -.66, 102, 16 + tilt, 0), k(.14, .66, -.30 + y, -.62, 112, 18 + tilt, 0), k(.20, .54, -.31 + y, -.80, 70, 16 + tilt * .7, 0), k(.29, .06, -.36, -1.06, 0, 12, 0),
                    k(.38, -.46, -.42 - y, -.88, -70, 6 - tilt, 0), k(.42, -.62, -.46 - y, -.56, -120, 4 - tilt, 0), k(.46, .0, -.66, -.24, -190, 8, 0), k(.50, .60, -.34, -.62, -254, 16, 0), k(.72, .62, -.44, -.70, -272, 14, 10), k(1.05, r.x, r.y, r.z, r.az - 360, r.el, r.roll)}, null);
        }
        r = rest("patience", 0);
        add("patience.1", 0, 6.5, .8, new double[][]{at(0, r), k(.24, .50, -.54, -.92, 26, 32, 72), k(.50, .50, -.46, -.98, 8, 46, 80), k(.74, .51, -.38, -.94, 7, 54, 82), k(.86, .49, .18, -.52, 12, 126, 82), k(.90, .49, .24, -.48, 12, 134, 82), k(.94, .38, .16, -.72, 9, 100, 82), k(.965, .25, .02, -.98, 5, 58, 82),
                k(.99, .15, -.22, -1.06, 1, 22, 82), k(1.02, .07, -.46, -1.04, -4, 2, 82), k(1.06, .04, -.64, -1.0, -6, -8, 82), k(1.54, .04, -.64, -.98, -6, -7, 82), k(1.82, .24, -.56, -.80, 14, 14, 76), at(2.1, r)}, null);
        like("patience.heavy", "great.heavy", 0, .04, 0, 0, 0, 1.3);
        like("floe.1", "great.1", 0, -.14, 0, -9, 0, .7);
        like("floe.2", "great.2", 0, -.12, 0, -10, 0, .7);
        like("floe.3", "great.1", .04, -.08, 10, -6, 8, 1.25);
        like("longdrop.1", "great.launch", 0, 0, 0, 0, 0, 1.4);
        r = rest("longdrop", 0);
        // It is swung down only when the ground is there to be hit.
        add("longdrop.2", 0, 0, 0, new double[][]{at(0, r), k(.10, .46, .0, -.62, 14, 108, 82), k(.22, .48, .16, -.52, 12, 130, 82), k(8.8, .48, .16, -.52, 12, 130, 82), k(9.0, .22, .0, -.98, 5, 52, 82), k(9.03, .10, -.40, -1.06, -3, 6, 82), k(9.06, .05, -.62, -1.0, -6, -8, 82), k(9.36, .05, -.62, -.98, -6, -7, 82), at(9.8, r)}, null);
    }

    private static void knives() {
        for (int i = 1; i <= 5; i++) like("cutpurses." + i, "knives." + i, -.05, .02, 0, 0, 0, i == 5 ? 1 : .8);

        Hand r = rest("wasps", 0);
        double[][] flick = {at(0, r), k(.03, .50, -.16, -.52, 14, 116, 84), k(.05, .36, -.12, -.76, 2, 78, 84), k(.07, .20, -.20, -1.02, -6, 16, 84, 1), k(.12, .13, -.32, -1.02, -10, -12, 70, 1), k(.20, .20, -.40, -.92, -6, 4, 70, .6), at(.42, r)};
        add("wasps.1", -.5, -.3, .8, flick, null);
        add("wasps.2", .5, -.3, -.8, still(r, .42), mirror(flick)).lead(-1);

        r = rest("briar", 0);
        // The hand goes first. The rest of it comes after.
        double[][] lash = {at(0, r), k(.07, .54, -.26, -.68, 46, 56, 0), k(.12, .54, -.14, -.68, 62, 80, 0), k(.155, .52, -.10, -.70, 52, 52, 0), k(.18, .32, -.16, -.92, 22, 26, 0), k(.205, .10, -.23, -1.02, -4, 10, 0), k(.235, -.10, -.30, -1.0, -34, 0, 0), k(.27, -.22, -.36, -.92, -62, -8, 0), k(.38, -.24, -.44, -.84, -66, -14, 0), at(.8, r)};
        add("briar.1", -1.4, .3, 1.4, lash, null);
        add("briar.2", 1.4, .3, -1.4, still(r, .8), mirror(lash)).lead(-1);
        double[][] both = {at(0, r), k(.09, .54, -.22, -.66, 60, 70, 0), k(.16, .54, -.10, -.66, 64, 88, 0), k(.20, .46, -.10, -.76, 40, 46, 0), k(.235, .22, -.20, -1.0, 10, 14, 0), k(.265, .06, -.26, -1.06, -8, 4, 0), k(.31, -.05, -.32, -1.02, -26, -2, 0), k(.40, .10, -.40, -.74, 0, 14, 0), k(.60, .44, -.44, -.62, 20, 22, 0), at(1.02, r)};
        add("briar.3", 0, 1.6, 0, both, mirror(both)).lead(0);
        Hand d = Swings.drawn(Weapons.of("briar"), true);
        double[][] yank = {at(0, d), k(.05, .54, -.08, -.64, 52, 60, 0), k(.085, .36, -.16, -.88, 26, 26, 0), k(.12, .16, -.22, -1.06, 0, 8, 0), k(.18, .10, -.24, -1.08, -6, 6, 0), k(.24, .14, -.24, -1.02, -4, 8, 0), k(.32, .42, -.40, -.52, 14, 24, 0), k(.54, .48, -.42, -.56, 18, 22, 0), at(.92, r)};
        add("briar.heavy", 0, 2, 0, yank, mirror(yank)).lead(0);

        r = rest("flintsteel", 0);
        double[][] one = {at(0, r), k(.03, .58, -.26, -.72, 40, 44, 30), k(.055, .56, -.24, -.74, 44, 42, 30), k(.08, .30, -.24, -.94, 10, 28, 20), k(.10, .06, -.26, -1.02, -20, 16, 10), k(.13, -.16, -.32, -.94, -54, 4, 0), k(.22, -.16, -.40, -.88, -58, 0, 0), at(.5, r)};
        add("flintsteel.1", -.7, .2, .7, one, null);
        add("flintsteel.2", .7, .2, -.7, still(r, .5), mirror(one)).lead(-1);
        // Struck on each other, right in their face.
        double[][] clap = {at(0, r), k(.045, .60, -.18, -.62, 50, 46, 30), k(.07, .56, -.16, -.70, 44, 42, 30), k(.095, .30, -.18, -.96, 4, 28, 30), k(.115, .10, -.19, -1.06, -30, 22, 30), k(.13, .055, -.19, -1.08, -42, 20, 30), k(.17, .08, -.20, -1.06, -38, 22, 30), k(.34, .26, -.34, -.92, -28, 30, 30), at(.64, r)};
        add("flintsteel.3", 0, 1.2, 0, clap, mirror(clap)).lead(0);
    }

    private static void others() {
        for (int i = 1; i <= 3; i++) like("crook." + i, "staff." + i, 0, 0, 0, 0, 0, 1);
        // Out, a turn of the wrist as it catches, and back to the hip with whoever is on it.
        Hand c = rest("crook", 0);
        add("crook.hook", 0, 2.4, -1.2, new double[][]{at(0, c), k(.05, .46, -.34, -.72, 20, 64, 0), k(.08, .40, -.30, -.84, 4, 44, 0), k(.11, .34, -.28, -1.06, -6, 22, 0), k(.14, .34, -.28, -1.08, -6, 22, 40), k(.20, .40, -.34, -.84, 4, 30, 70), k(.32, .52, -.44, -.62, 22, 44, 80),
                k(.50, .54, -.48, -.64, 28, 42, 60), at(.84, c)}, null);
        Hand r = rest("chandelier", 0), l = rest("chandelier", 1);
        // The staff stands, and the hand goes up past it each time, as one lights a row of them.
        for (int i = 0; i < 7; i++) {
            double x = -.30 + i * .07;
            add("chandelier." + (i + 1), 0, -.35, 0, new double[][]{at(0, r), k(.05, .50, -.44, -.84, 30, 60, 0), k(.10, .50, -.42, -.84, 28, 64, 0), k(.17, .52, -.46, -.84, 34, 54, 0), at(.44, r)},
                    new double[][]{at(0, l), k(.045, x, -.16, -.80, 10, 86, 20, 1), k(.08, x + .02, -.10, -.80, 10, 90, 20, 1), k(.17, x, -.28, -.78, 12, 78, 20, 1), at(.44, l)});
        }
        // The cone goes out over them, and then down.
        r = rest("snuffer", 0);
        l = rest("snuffer", 1);
        add("snuffer.1", 0, 2.6, 0, new double[][]{at(0, r), k(.10, .44, -.20, -.66, 14, 60, 0), k(.16, .46, -.14, -.86, 8, 40, 0), k(.26, .48, -.11, -1.02, 5, 28, 0), k(.38, .48, -.08, -1.04, 5, 32, 0), k(.42, .28, -.22, -1.08, -5, 6, 0), k(.50, .28, -.30, -1.06, -5, -2, 0), k(.80, .32, -.34, -1.0, -2, 6, 0), at(1.24, r)},
                new double[][]{at(0, l), k(.16, -.30, -.26, -.86, 30, 60, 0, 1), k(.38, -.12, -.24, -.72, 20, 70, 0, .4), k(.43, -.36, -.30, -.96, -10, 50, 0, 1), k(.80, -.42, -.44, -.80, 6, 60, 10, 1), at(1.24, l)});
    }
}
