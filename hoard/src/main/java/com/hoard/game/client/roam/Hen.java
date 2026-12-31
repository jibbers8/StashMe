package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** A duel between two hedge-mages, to the death or thereabouts. It is about a hen. Nobody has asked the hen. */
final class Hen extends Play {
    private static final String[] SAYS = {"She laid in MY hat!", "It was MY hat!", "She only comes to you for the crumbs!", "I read to her!"};
    private Body one, two, hen;
    private int shots;
    private final double[] bolt = new double[8];
    private float flies = 1, grown;

    Hen() {
        super("hen");
        least = 8;
        most = 46;
    }

    @Override
    void set() {
        one = put("hedge mage", -5, 0, -90);
        two = put("hedge mage", 5, 0, 90);
        hen = put("chicken", 0, .4, 30).mood(Motion.EAT);
        one.toward(two);
        two.toward(one);
        shots = 0;
        flies = 1;
        grown = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat == 1) {
            float each = 3.4f;
            int n = (int) (t / each);
            Body from = n % 2 == 0 ? one : two, to = from == one ? two : one;
            double k = t - n * each;
            if (when(n * each + .1, dt)) {
                from.act("bolt");
                if (n > 0 && n <= SAYS.length) from.say(SAYS[n - 1]);
            }
            if (when(n * each + 1, dt)) {
                // They are neither of them what they were, and that was not much.
                boolean last = n == 5;
                double[] h = from.at("handR", 0, 0, 0);
                bolt[0] = h[0];
                bolt[1] = h[1];
                bolt[2] = h[2];
                bolt[3] = last ? hen.x : to.x + Passing.off(1.6) + (to.x - from.x) * .5;
                bolt[4] = last ? hen.y + .4 : to.y + 2 + Passing.off(1);
                bolt[5] = last ? hen.z : to.z + Passing.off(1.6) + (to.z - from.z) * .5;
                bolt[6] = n % 2;
                flies = 0;
                from.noise("staff.bolt", 1, 1.2);
                if (!last && n % 3 == 1) to.act("blink");
                shots++;
            }
            if (shots == 6 && flies >= 1) {
                hen.noise("spell.double", 1, .8);
                for (int i = 0; i < 26; i++) Passing.mote("star", hen.x + Passing.off(.6), hen.y + .5 + Passing.off(.5), hen.z + Passing.off(.6), Passing.off(2.4), 1 + Passing.off(1.6), Passing.off(2.4), .22, 0, 0xFFE28A, 1, 1.5, .5, .8, 1.3);
                hen.mood(Motion.STAND);
                beat(2);
            }
        }
        if (beat == 2) {
            grown = Math.min(1, grown + dt * 1.3f);
            hen.actor.scale = 1 + 3.4f * grown * (1 + .12f * (float) Math.sin(t * 14) * Math.max(0, 1.6f - t));
            if (when(1, dt)) hen.act("flap");
            if (when(1.1, dt)) hen.noise("life.cluck", 2, .45);
            if (when(2, dt)) {
                one.say("She's yours.");
                hen.toward(one);
            }
            if (when(3.6, dt)) two.say("No, no. You had her first.");
            if (when(5, dt)) {
                hen.go(one.x, one.z, 2.6);
                go(one, -50, 12, 4.8);
                go(two, -48, 16, 4.9);
                two.noise("goblin.flee", .6, .7);
                hen.noise("life.cluck", 2, .4);
                end();
                beat(3);
            }
        }
        // It is only that she has never been so fond of anybody.
        if (beat == 3 && t > .5f) hen.go(two.x, two.z, 3.6);
        if (beat == 4) {
            if (when(.6, dt)) one.say("Well. That's that, then.").toward(p.posX, p.posZ);
            if (when(3, dt)) two.say("You can come round and see her. Tuesdays.");
            if (when(4, dt)) gift("hen");
            if (when(6, dt)) {
                go(one, -50, 8, 1.6);
                go(two, 50, 8, 1.6);
                end();
            }
            if (t > 1 && hen.far(p) > 2) hen.go(p.posX, p.posZ, 3);
        }
        if (flies < 1) {
            flies = (float) Math.min(1, flies + dt * 2.2);
            double bx = bolt[0] + (bolt[3] - bolt[0]) * flies, by = bolt[1] + (bolt[4] - bolt[1]) * flies, bz = bolt[2] + (bolt[5] - bolt[2]) * flies;
            for (int i = 0; i < 2; i++) Passing.mote("spark", bx, by, bz, Passing.off(.6), Passing.off(.6), Passing.off(.6), .24, -.2, bolt[6] == 0 ? 0x8CE0FF : 0xFF9AD8, 1, 1.6, 0, .5, .45);
        }
    }

    @Override
    void show(Stage s, float dt) {
        if (flies < 1) s.lamps.add(new Stage.Lamp(bolt[0] + (bolt[3] - bolt[0]) * flies, bolt[1] + (bolt[4] - bolt[1]) * flies, bolt[2] + (bolt[5] - bolt[2]) * flies, bolt[6] == 0 ? .4f : 1, .7f, 1, 6));
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 1 && hen.far(p) < 2.2 ? "Pick up the hen" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        hen.act("flap");
        hen.noise("life.cluck", 1, 1);
        one.watches = two.watches = true;
        beat(4);
    }

    @Override
    void struck(Body b) {
        if (b == hen) {
            hen.act("flap");
            hen.noise("life.cluck", 1.4, 1.2);
            return;
        }
        rouse(one);
        rouse(two);
        if (!over) end();
        beat(5);
    }
}
