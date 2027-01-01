package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** An ogre has lain down on the bridge. Somebody small is being very brave, very quietly, about his purse. */
final class Ogre extends Play {
    private Body ogre, thief;
    private Stuff purse;
    private float breath;

    Ogre() {
        super("ogre");
        least = 8;
        most = 42;
    }

    @Override
    void set() {
        ogre = put("ogre", 0, 0, 90).mood(Motion.SLEEP);
        ogre.m.moodIn = 1;
        ogre.m.mood = Motion.SLEEP;
        ogre.girth = 1.1;
        thief = put("goblin cutter", 1, 9, 0);
        thief.girth = 0;
        purse = new Stuff("purse", sx(-.6, 1.5), y, sz(-.6, 1.5), yaw + 30);
        purse.y = floor(purse.x, purse.z);
        breath = 1;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double far = Math.min(far(p), thief.far(p));
        if (beat < 5 && (breath -= dt) < 0) {
            breath = 5.2f;
            ogre.noise("ogre.snore", 1.6, 1);
        }
        boolean loud = far < 3.2 && !p.isSneaking() || far(p) < 4.5 && p.isSprinting();
        switch (beat) {
            case 1:
                // On the tips of his toes, one step for every snore.
                thief.go(purse.x, purse.z, breath > 3.4f ? 1 : .15);
                if (thief.far(purse.x, purse.z) < .6) {
                    thief.stop().toward(p.posX, p.posZ);
                    beat(2);
                }
                if (loud) beat(4);
                return;
            case 2:
                thief.watches = true;
                if (when(.4, dt)) thief.act("work");
                if (when(1.2, dt)) thief.say("Shh.");
                if (when(4, dt)) thief.say("I said shh. I heard you think.");
                if (loud) beat(4);
                else if (t > 6.5f) beat(3);
                return;
            case 3:
                if (when(.1, dt)) thief.watches = false;
                go(thief, 1.5, 40, breath > 3.4f ? 1.3 : .3);
                // Nobody's any the wiser, least of all the ogre.
                if (loud) beat(4);
                else if (t > 16) {
                    cast.remove(thief);
                    purse.gone = true;
                    end();
                    beat(8);
                }
                return;
            case 4:
                if (when(.1, dt)) {
                    thief.say("Oh no.");
                    Noises.at("pot.break", thief.x, thief.y, thief.z, 1.2f, 1);
                }
                if (when(.7, dt)) {
                    ogre.mood(Motion.STAND);
                    ogre.noise("ogre.alert", 1.6, .9);
                }
                if (when(1.6, dt)) {
                    thief.noise("goblin.flee", 1.4, 1);
                    go(thief, 2, 60, 6.4);
                }
                // He does not see us at all. He has only ever looked for one thing at a time.
                if (when(2.6, dt)) ogre.say("PURSE.");
                if (when(2.8, dt)) {
                    go(ogre, 2, 60, 3.6);
                    end();
                    beat(5);
                }
                return;
            case 5:
                if (when(6, dt)) ogre.say("COME BACK. I ONLY WANT TO HIT YOU.");
                return;
            default:
        }
    }

    @Override
    void show(Stage s, float dt) {
        if (beat > 1 && beat < 5 && thief.m.moodIn < .5f || beat == 3 || beat == 8) {
            double[] h = thief.at("handL", 0, -2, 0);
            purse.x = h[0];
            purse.y = h[1] - .25;
            purse.z = h[2];
        } else if (beat > 4) purse.y += (floor(purse.x, purse.z) - purse.y) * Math.min(1, dt * 8);
        if (beat != 8) purse.show(s);
    }

    @Override
    boolean empty() {
        return purse.gone;
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 5 && !purse.gone && Math.hypot(p.posX - purse.x, p.posZ - purse.z) < 2.4 ? "Look after his purse for him" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        purse.gone = true;
        gift("ogre");
    }

    @Override
    void struck(Body b) {
        rouse(ogre);
        thief.noise("goblin.flee", 1.4, 1);
        go(thief, 2, 60, 6.4);
        if (!over) end();
        beat(5);
    }
}
