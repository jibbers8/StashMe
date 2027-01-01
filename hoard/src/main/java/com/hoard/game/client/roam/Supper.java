package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Mine;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.ui.Glass;

import net.minecraft.client.entity.EntityPlayerSP;

/** They will not sit down with somebody at the door who has a weapon in his hand. Nobody would. */
final class Supper extends Aside {
    private float here;
    private boolean sat, spoke;
    /** How long somebody has stood there with a weapon in his hand; and whether they have all gone up, and only the table is left. */
    private float waits;
    private boolean gone;

    Supper() {
        super("supper");
        finds = 12;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.supper.7") != null && spot("aside.supper.yours") != null;
    }

    @Override
    void set() {
        here = 0;
        waits = 0;
        sat = spoke = false;
        gone = Passing.flag("freed.dirge");
        if (gone) return;
        for (int i = 1; i <= 7; i++) {
            Places.Place m = spot("aside.supper." + i);
            Body b = new Body(i == 5 ? "child" : i % 2 == 0 ? "townswoman " + (i + 10) : "townsman " + (i + 16), m.x, m.y - (i == 5 ? .3 : .45), m.z, m.yaw);
            b.held = true;
            b.girth = 0;
            b.mood(Motion.TABLE);
            b.m.mood = Motion.TABLE;
            b.m.moodIn = 1;
            b.actor.gone = 1;
            cast.add(b);
        }
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (gone) {
            if (sat && when(1.6, dt)) Glass.say("They have left you some.");
            if (sat && when(5.4, dt) && !done) finish();
            return;
        }
        boolean welcome = far(p) < 6.4 && Passing.sheathed();
        // One hears them stop, and after a while is told what it is they mind.
        float before = waits;
        waits = far(p) < 6.4 && !welcome && !done && !Passing.fallen() && !Passing.beset(20) ? waits + dt : 0;
        if (before <= 1 && waits > 1) Noises.at("aside.supper.up", x, y + 1, z, .35f, 1.1f);
        if (waits > 5) Glass.hint((Mine.KIT.held == 0 ? "{key.hoard.first}" : "{key.hoard.second}") + "  Put it away");
        float was = here;
        here = Math.max(0, Math.min(1, here + (welcome ? dt / 2.2f : -dt * 2)));
        if (welcome && was == 0) {
            Passing.aside("supper", true);
            Noises.at("aside.supper.sit", x, y + 1, z, 1, 1);
            spoke = false;
            t = 0;
        }
        if (!welcome && was == 1) {
            Passing.aside("supper", false);
            Noises.at("aside.supper.up", x, y + 1, z, 1, 1);
            sat = false;
        }
        for (int i = 0; i < cast.size(); i++) {
            Body b = cast.get(i);
            b.actor.gone = Math.max(0, Math.min(1, 1.3f - here * 1.6f + i * .04f));
            // You can see the wall through them, if you are rude enough to look.
            if (here > .5f) b.actor.gone = Math.max(b.actor.gone, .42f);
            b.watches = i == 4 || sat && t < 8;
            b.actor.flash = .09f;
            b.actor.flashRed = .35f;
            b.actor.flashGreen = .7f;
            b.actor.flashBlue = 1;
            if (here > .9f && !b.busy() && Math.random() < dt * .12) b.act(i % 3 == 0 ? "laugh" : "nod");
        }
        if (sat && !spoke && when(1.6, dt)) {
            spoke = true;
            cast.get(4).say(done ? "You came back." : "You're late. We kept you some.");
        }
        if (sat && when(5.4, dt) && !done) finish();
    }

    @Override
    void show(Stage s, float dt) {
        if (here <= 0) return;
        s.lamps.add(new Stage.Lamp(x, y + 1.6, z, .45f * here, .75f * here, .9f * here, 9));
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (gone) return !done && !sat && far(p, spot("aside.supper.yours")) < 2.4 ? "Sit down for a minute" : null;
        return here >= 1 && !sat && far(p, spot("aside.supper.yours")) < 2.4 ? "Sit down with them" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        sat = true;
        t = 0;
        Noises.at("step.wood", p.posX, p.posY, p.posZ, .8f, .7f);
    }

    @Override
    void left() {
        Passing.aside("supper", false);
    }
}
