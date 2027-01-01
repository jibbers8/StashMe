package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Two goblins, a rope and a hat. It is a toll. They have thought about everything except somebody paying it. */
final class Rope extends Play {
    private Body left, right;
    private Stuff hat;
    private float slack, cut;
    private double side;
    private boolean passed;

    Rope() {
        super("rope");
        least = 7;
        most = 40;
    }

    @Override
    void set() {
        left = put("goblin cutter", -3, 0, -60);
        right = put("goblin cutter", 3, 0, 60);
        hat = new Stuff("bowl", x, y, z, yaw);
        slack = 1;
        cut = 0;
        passed = false;
        side = 0;
    }

    private double across(EntityPlayerSP p) {
        double r = Math.toRadians(yaw);
        return (p.posX - x) * -Math.sin(r) + (p.posZ - z) * Math.cos(r);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double far = far(p), now = across(p);
        boolean over = !passed && beat > 1 && beat < 5 && side > 0 && now <= 0 && far < 14;
        side = now;
        left.watches = right.watches = beat > 0 && beat < 6 && far < 18;
        slack += ((beat > 0 && beat < 5 ? 0 : 1) - slack) * Math.min(1, dt * 4);
        if (beat < 5 && beat > 0) {
            left.toward(p.posX, p.posZ);
            right.toward(p.posX, p.posZ);
        }
        switch (beat) {
            case 1:
                if (when(.1, dt)) left.noise("goblin.alert", 1, 1.1);
                if (far < 11) {
                    left.say("That's a rope.");
                    beat(2);
                }
                return;
            case 2:
                if (when(2.6, dt)) right.say("You can't come past a rope. It's a rope.").act("point");
                if (when(6.2, dt)) left.say("There's a hat.");
                if (when(9, dt)) right.say("For the money.");
                break;
            case 3:
                // Nobody has ever got as far as this.
                if (when(1.4, dt)) left.say("He paid.");
                if (when(3.4, dt)) right.say("Is he allowed to do that?");
                if (when(6, dt)) left.say("What do we do now?");
                if (when(8.4, dt)) {
                    right.say("Dunno. Give him the hat?");
                    gift("rope");
                }
                if (when(10.6, dt)) away();
                return;
            case 4:
                if (when(.1, dt)) right.say("Oi! That's round! You can't go round!");
                if (when(2.8, dt)) left.say("You said nobody'd go round.");
                if (when(5.6, dt)) right.say("Get a longer rope, then!").act("point");
                if (when(8, dt)) away();
                return;
            case 5:
                cut = Math.min(1, cut + dt * 3);
                if (when(1, dt)) left.say("Now it's two ropes.");
                if (when(3.2, dt)) right.say("That's twice the money!");
                if (when(5.4, dt)) away();
                return;
            default:
                return;
        }
        if (over) {
            passed = true;
            beat(4);
        } else if (far > 45) away();
    }

    /** They take the rope. They forget the hat. */
    private void away() {
        go(left.mood(Motion.STAND), -46, 30, 3);
        go(right, -44, 32, 3.1);
        end();
        beat(6);
    }

    @Override
    void swept(double[] a, double[] b) {
        if (beat < 1 || beat > 4 || cut > 0) return;
        for (int i = 0; i <= 8; i++) {
            double k = i / 8.0, px = a[0] + (b[0] - a[0]) * k, py = a[1] + (b[1] - a[1]) * k, pz = a[2] + (b[2] - a[2]) * k, r = Math.toRadians(yaw);
            double depth = (px - x) * -Math.sin(r) + (pz - z) * Math.cos(r), out = (px - x) * Math.cos(r) + (pz - z) * Math.sin(r);
            if (Math.abs(depth) > .45 || Math.abs(out) > 2.8 || py < y - .3 || py > y + 1.7) continue;
            cut = .01f;
            Noises.at("cloth", px, py, pz, 1, 1.5f);
            beat(5);
            return;
        }
    }

    @Override
    boolean empty() {
        // The hat.
        return false;
    }

    @Override
    void show(Stage s, float dt) {
        hat.show(s);
        if (beat > 5) return;
        double[] a = left.at("handR", 0, 0, 0), b = right.at("handL", 0, 0, 0);
        int n = 13;
        double[] at = new double[n * 3];
        float[] wide = new float[n], much = new float[n];
        for (int i = 0; i < n; i++) {
            double k = i / (n - 1.0), sag = Math.sin(k * Math.PI) * (.15 + slack * .9);
            // Cut, each half hangs from whoever still has hold of it.
            double drop = cut > 0 ? Math.min(k, 1 - k) * 2 * cut : 0;
            at[i * 3] = a[0] + (b[0] - a[0]) * k;
            at[i * 3 + 2] = a[2] + (b[2] - a[2]) * k;
            at[i * 3 + 1] = Math.max(y + .06, (a[1] + (b[1] - a[1]) * k) * (1 - drop) + (y + .06) * drop - sag);
            wide[i] = .07f;
            much[i] = cut > 0 && i == n / 2 ? 0 : 1;
        }
        s.ribbons.add(new Stage.Ribbon(at, wide, much, .62f, .5f, .33f, 0));
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 2 && far(p) < 2.6 ? "Put something in the hat" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        Noises.at("ui.coin", x, y, z, 1, 1);
        beat(3);
    }

    @Override
    void struck(Body b) {
        rouse(left);
        rouse(right);
        if (!over) end();
        beat(6);
    }
}
