package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** The same pedlar, further on. He has found the brake. */
final class Upset extends Play {
    private Body man, cart;

    Upset() {
        super("upset");
        mark = "play cart 2";
        least = 4;
        most = 42;
    }

    @Override
    boolean may() {
        return Passing.flag("helped.cart");
    }

    @Override
    void set() {
        cart = put("cart", 0, 0, 60);
        cart.held = true;
        cart.actor.roll = 180;
        cart.y += 1.5;
        // He sits on top of it, which was the bottom.
        man = put("pedlar", 0, 0, 0).mood(Motion.SIT);
        man.held = true;
        man.y = y + 1.05;
        man.girth = 1.6;
        cart.girth = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        man.watches = true;
        // One wheel has not noticed yet.
        cart.m.walked += dt * .8f;
        if (beat == 1 && man.far(p) < 10) {
            man.say("I found the brake.").act("wave");
            beat(2);
        }
        if (beat == 2 && when(4.5, dt)) man.say("We're open. Everything's half price. Everything's half.");
        if (beat == 2 && man.far(p) > 45) end();
        if (beat == 3) {
            if (when(.2, dt)) man.say("That one hums at night. I'd sooner it hummed at yours.").act("glad");
            if (when(1.2, dt)) {
                gift("upset");
                end();
            }
            if (when(9, dt)) man.say("Go on. I'm waiting for a hill.").act("shrug");
        }
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 2 && !over && man.far(p) < 3.4 ? "Take something off his hands" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        beat(3);
    }

    @Override
    void struck(Body b) {
        man.say("I've been hit by better. I've been hit by this cart.");
    }
}
