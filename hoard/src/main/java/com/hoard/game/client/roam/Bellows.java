package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Candle;
import com.hoard.game.client.Passing;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Foe;

import net.minecraft.client.entity.EntityPlayerSP;

/** Those who have come up into the high hall after the light, and stand round it by the wall. They ought to be at the bellows. */
final class Bellows extends Aside {
    private static final double[][] STAND = {{-2.1, .9}, {-1.1, 2.2}, {.5, 2.5}, {1.9, 1.7}, {2.6, .1}, {-3.1, 2.6}, {3.4, 2.4}};
    private static final String[] WHO = {"townsman 24", "townswoman 23", "townsman 22", "townswoman 20", "townsman 23", "townswoman 27", "townsman 21"};
    private static final String[] CALLS = {"Bellows!", "Who is at the bellows?"}, ANSWERS = {"No, my lord.", "Nobody, my lord. We're up here."},
            // For whoever has his back to them, which is where one has it with him in front.
            TURNED = {"Nobody?", "They've all come up. All of them."};
    private static Bellows one;
    private Body lord;
    private int calls;
    private float since = 99;

    Bellows() {
        super("bellows");
        mark = "seat hald";
        finds = 0;
        one = this;
    }

    static void register() {
        Wire.onClient("bellows", t -> {
            if (one.lord == null || one.calls >= CALLS.length) return;
            one.calls++;
            one.since = 0;
        });
    }

    @Override
    void set() {
        calls = 0;
        since = 99;
        lord = new Body("townsman 1", x, y, z, yaw);
        lord.hidden = lord.held = lord.loud = true;
        lord.girth = 0;
        lord.carries = 60;
        cast.add(lord);
    }

    private static boolean wanted() {
        return Passing.flag("light.stands") && !Passing.flag("freed.kiln");
    }

    /** Turned to the light. */
    private static float round(Body b, double[] c) {
        return (float) Math.toDegrees(Math.atan2(b.x - c[0], c[2] - b.z));
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (wanted() != cast.size() > 1) {
            while (cast.size() > 1) cast.remove(1);
            double[] c = Candle.before();
            // Somebody has just set it down: then they come in after it. Otherwise they have been here for some time.
            boolean come = c != null && t > 3 && Math.hypot(p.posX - c[0], p.posZ - c[2]) < 14;
            if (wanted() && c != null) for (int i = 0; i < STAND.length; i++) {
                double wx = c[0] + STAND[i][0], wz = c[2] + STAND[i][1];
                Body b = new Body(WHO[i], come ? x + (i % 2) * 2 - 1 : wx, c[1], come ? z + 27.6 + i * .8 : wz, 180);
                b.held = !come;
                b.loud = true;
                b.girth = come ? 0 : .5;
                b.carries = 60;
                b.mood(Motion.STAND);
                // Up the steps in the middle, and round the foot of the rib.
                if (come) b.go(c[0] - 6 - i % 3 * .6, c[2] + 1.5 - i % 2, 1.9 + .25 * (i * 5 % 3));
                else b.yaw = b.face = round(b, c);
                cast.add(b);
            }
        }
        for (int i = 1; i < cast.size(); i++) {
            Body b = cast.get(i);
            if (!b.held) {
                if (!b.there()) continue;
                double[] c = Candle.before();
                if (c != null && b.girth == 0) {
                    b.girth = .1;
                    b.go(c[0] + STAND[i - 1][0], c[2] + STAND[i - 1][1], 1.9 + .25 * (i * 5 % 3));
                    continue;
                }
                b.face = c == null ? b.yaw : round(b, c);
                if (Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(b.face - b.yaw)) < 4) b.held = true;
                b.girth = .5;
            }
            // The light first, and then whatever makes the noise.
            b.watches = Passing.beset(40);
            if (!b.busy() && Math.random() < dt * .03) b.act("nod");
        }
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && ((EntityFoe) o).kind.way == Foe.Way.LORD) {
            lord.x = ((EntityFoe) o).posX;
            lord.y = ((EntityFoe) o).posY + 1.2;
            lord.z = ((EntityFoe) o).posZ;
        }
        float was = since;
        since += dt;
        if (was < .2f && since >= .2f) lord.say(CALLS[calls - 1]);
        if (was < 2.6f && since >= 2.6f && cast.size() > 1) {
            Body b = cast.get(calls);
            double r = Math.toRadians(p.rotationYaw), dx = b.x - p.posX, dz = b.z - p.posZ;
            if (dz * Math.cos(r) - dx * Math.sin(r) > .7 * Math.hypot(dx, dz)) b.say(ANSWERS[calls - 1]);
            else lord.say(TURNED[calls - 1]);
        }
    }

    @Override
    void show(Stage s, float dt) {
    }
}
