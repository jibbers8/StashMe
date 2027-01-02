package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Candle;
import com.hoard.game.client.Passing;
import com.hoard.rpg.Gale;

import net.minecraft.client.entity.EntityPlayerSP;

/**
 * Whoever kept the giants' lamps, when they were kept. He went up once more to see to them and sat down for a minute, and the minute is not over.
 * A flame near him, and he gets up; and then he walks on the side the wind is on.
 */
final class Lampman extends Aside {
    private static final float THAW = 4.5f;
    private Body him;
    private float warm, white = 1, cold;
    private float lone;
    private boolean walks, outSaid, loneSaid;
    private final double[] stands = new double[3];

    Lampman() {
        super("lampman");
        mark = "long seat";
        finds = 5;
        shows = 80;
        shared = true;
    }

    @Override
    void set() {
        Candle.BODIES.remove(stands);
        walks = outSaid = loneSaid = false;
        lone = 0;
        warm = 0;
        white = 1;
        him = null;
        // Once it is over up there he has gone home.
        if (Passing.flag("felled.hald") || Passing.step("fire") > 3 && !done) return;
        Places.Place door = spot("long lamp 5");
        if (done && door != null) {
            him = new Body("lampman", door.x + 1.6, door.y - 2.5, door.z + 1.2, 180);
            white = 0;
        } else {
            him = new Body("lampman", x, y, z, yaw).mood(Motion.SIT);
            him.held = true;
        }
        him.carries = 18;
        cast.add(him);
    }

    private static boolean lit(String n) {
        return Passing.flag("lamp." + n);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (him == null) return;
        if (done && !walks) {
            him.watches = him.far(p) < 8;
            return;
        }
        double[] l = Candle.near(him.x, him.y + 1, him.z, 4.4);
        if (!walks) {
            warm = Math.max(0, Math.min(THAW + 20, warm + (l != null ? dt : beat == 0 ? -dt * .3f : 0)));
            white = Math.max(0, Math.min(1, 1 - warm / THAW));
            if (l != null && Math.random() < dt * 5 * white) Passing.mote("drop", him.x + Passing.off(.3), him.y + 1.1, him.z + Passing.off(.3), 0, -.4, 0, .07, 0, 0xCFE6F4, .8, 0, 6, 1, .5);
            switch (beat) {
                case 0:
                    if (l == null && him.far(p) < 3.2 && (lone += dt) > 2 && !loneSaid) {
                        loneSaid = true;
                        him.say("You haven't got a light on you.");
                    }
                    if (warm > THAW * .5f) {
                        him.say("Don't move it. Please.");
                        him.watches = true;
                        beat(1);
                    }
                    break;
                case 1:
                    if (warm > THAW) {
                        him.mood(Motion.STAND);
                        him.held = false;
                        him.toward(p.posX, p.posZ);
                        him.noise("tree.creak", .4, 1.5);
                        beat(2);
                    }
                    break;
                case 2:
                    if (when(1.4, dt)) him.say("Forty winters I lit these. I sat down for a minute.");
                    if (t > 5.2) beat(3);
                    break;
                case 3:
                    if (!lit("4")) {
                        if (when(.2, dt)) {
                            Places.Place lamp = spot("long lamp 4");
                            if (lamp != null) him.toward(lamp.x, lamp.z);
                            him.act("point");
                            him.say("That one. My hands won't.");
                        }
                        if (t > 12) t = .1f;
                        return;
                    }
                    him.say("There. That's the top one. You could always see that one from home.");
                    beat(4);
                    break;
                case 4:
                    if (t > 4) {
                        him.say("I'll take the wind. You take the light.");
                        walks = true;
                        beat(5);
                        Passing.ask("flag", "aside.lampman");
                    }
                    break;
                default:
            }
            return;
        }
        beside(p, dt);
    }

    /** Between us and where it comes from, as near as one can walk without treading on anybody. */
    private void beside(EntityPlayerSP p, float dt) {
        double[] w = Gale.way(p.posX, p.posZ);
        Places.Place end = spot("long lamp 5");
        boolean there = end != null && p.posZ < end.z + 6 || w == null;
        if (there && end != null) {
            if (beat != 7) {
                beat(7);
                him.go(end.x + 1.6, end.z + 1.2, 2.2);
            }
            if (when(2.5, dt)) him.say(lit("5") ? "All five. Go on in. I'll stop out here and look at it." : "Light the last one for me. Then go on in.");
            Candle.BODIES.remove(stands);
            him.watches = true;
            return;
        }
        if (beat == 7) beat(6);
        double a = Math.toRadians(p.rotationYaw), h = Math.hypot(w[0], w[2]), bx = p.posX - Math.sin(a) * .5 - w[0] / h * 1.25, bz = p.posZ + Math.cos(a) * .5 - w[2] / h * 1.25, d = Math.hypot(bx - him.x, bz - him.z);
        if (him.far(p) > 26) {
            // He does not run after anybody.
            him.stop();
            him.toward(p.posX, p.posZ);
        } else if (d > .22) him.go(bx, bz, Math.min(4.4, 1.2 + d * 2.2));
        else him.stop().toward(him.x - Math.sin(a), him.z + Math.cos(a));
        double wind = Gale.at(Candle.seconds(p.worldObj), him.x, him.z);
        him.m.brow = (float) wind;
        stands[0] = him.x;
        stands[1] = him.y;
        stands[2] = him.z;
        if (!Candle.BODIES.contains(stands)) Candle.BODIES.add(stands);
        boolean burns = Candle.burns();
        cold = burns ? 0 : cold + dt;
        if (!burns && !outSaid && cold > 1.5 && Candle.mode() != Candle.AWAY) {
            outSaid = true;
            him.say("It's only out. There's one behind us.");
        }
        if (burns && when(16, dt)) him.say("Slowly. It doesn't mind slowly.");
        if (burns && when(34, dt)) him.say("I've knelt in there. You don't look as if you will.");
    }

    @Override
    void show(Stage s, float dt) {
        if (him == null) return;
        // Snow on his hat, on his shoulders and in his lap; it goes from the top down.
        for (int i = 0; i < 3; i++) {
            float k = Math.max(0, Math.min(1, white * 1.8f - (2 - i) * .4f));
            him.pose.grow("snow" + i, .7 + .3 * k, Math.max(.001, k), .7 + .3 * k);
            int bone = him.pose.model.get("snow" + i).index;
            if (k < .03f) him.pose.hide(bone);
            else him.pose.settle(bone);
        }
        him.actor.flash = .16f * white;
        him.actor.flashRed = .72f;
        him.actor.flashGreen = .84f;
        him.actor.flashBlue = 1;
    }

    @Override
    void left() {
        Candle.BODIES.remove(stands);
    }
}
