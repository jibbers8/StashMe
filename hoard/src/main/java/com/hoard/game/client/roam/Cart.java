package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** A pedlar with a wheel off. Lend him a back and he is on his way sooner than he meant to be. */
final class Cart extends Play {
    private static final String[] SAYS = {"It was four wheels when I bought it. I've checked.", "Don't mind me. I live here now.", "If you were a wheel, where would you be?"};
    private Body man, cart;
    private Stuff wheel;
    private int said;
    private float back;

    Cart() {
        super("cart");
        least = 5;
        most = 45;
        leash = 80;
    }

    @Override
    void set() {
        man = put("pedlar", 2.4, -1.4, 40);
        cart = put("cart", 0, 0, 70);
        cart.held = true;
        cart.girth = 1.5;
        cart.m.extra = 1;
        wheel = null;
        said = 0;
        back = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        man.watches = beat > 0 && beat < 6 && man.far(p) < 9;
        switch (beat) {
            case 0:
            case 1:
                if (man.there()) man.toward(cart);
                if (when(2, dt)) man.act("kick");
                if (when(2.5, dt)) cart.noise("guard", .6, .8);
                if (when(4, dt)) man.act("sigh");
                if (t > 9) t = 0;
                if (beat == 1 && man.far(p) < 8) {
                    man.toward(p.posX, p.posZ).say(SAYS[0]).act("wave");
                    beat(2);
                }
                return;
            case 2:
                man.toward(p.posX, p.posZ);
                if (t > 9 + said * 8 && said < 2 && man.far(p) < 12) man.say(SAYS[++said]).act("shrug");
                // Nobody came. He has thought of something else to do with a wheel.
                if (t > 75 || t > 20 && man.far(p) > 40) beat(9);
                return;
            case 3:
                if (when(.3, dt)) man.say("Up. Up a bit. Don't let go. People always let go.").go(cart.x + Math.cos(Math.toRadians(cart.yaw)) * -1.8, cart.z - Math.sin(Math.toRadians(cart.yaw)) * 1.8, 3.4);
                if (t > 1.6) cart.m.extra = Math.max(0, cart.m.extra - dt / 1.4f);
                if (cart.m.extra <= 0 && (man.there() || t > 4)) {
                    man.stop().toward(cart).act("work");
                    cart.noise("anvil", .7, .7);
                    beat(5);
                }
                return;
            case 5:
                if (when(1, dt)) cart.noise("anvil", .7, .8);
                if (when(1.8, dt)) {
                    man.toward(p.posX, p.posZ).say("There! Good as it was. Here, you've earned one of these.").act("glad");
                    gift("cart");
                }
                // It has all its wheels again. It remembers what they are for.
                if (t > 4.6f) {
                    back = Math.min(5.4f, back + dt * 1.5f);
                    if (when(4.7, dt)) cart.noise("tree.creak", .5, 1.4);
                    if (when(5.8, dt)) man.toward(cart).act("point");
                    if (when(6.2, dt)) man.say("That's the brake, that was.");
                }
                rolling(dt);
                if (t > 8.4f) {
                    man.say("Stop! STOP! It never does.");
                    end();
                    beat(6);
                }
                return;
            case 6:
                rolling(dt);
                man.go(cart.x, cart.z, back > 0 ? 5.6 : 2);
                if (when(6, dt)) man.say("Thank you! Come back! Not you!");
                return;
            case 9:
                if (when(.1, dt)) man.go(cart.x - 1.6, cart.z, 1.6);
                if (when(4, dt)) {
                    man.say("Right. We'll walk.");
                    man.go(sx(-60, 4), sz(-60, 4), 2.2);
                    end();
                }
                if (t > 4) {
                    // He bowls it along like a boy with a hoop.
                    if (wheel == null) wheel = new Stuff("wheel", man.x, man.y, man.z, man.yaw);
                    double r = Math.toRadians(man.yaw);
                    wheel.x = man.x - Math.sin(r) * 1.1;
                    wheel.z = man.z + Math.cos(r) * 1.1;
                    wheel.y = man.y;
                    wheel.yaw = man.yaw;
                    wheel.pose.clear().turn("wheel", -man.m.walked * 85, 0, 0).settle();
                }
                return;
            default:
        }
    }

    /** Down the road, by itself, tail first. */
    private void rolling(float dt) {
        if (back <= 0) return;
        double r = Math.toRadians(cart.yaw), sx = Math.sin(r), cz = Math.cos(r), nx = cart.x + sx * back * dt, nz = cart.z - cz * back * dt, ny = floor(nx, nz);
        // Downhill, and round whatever is in the way.
        double one = floor(cart.x + Math.sin(r + .5) * 4, cart.z - Math.cos(r + .5) * 4), other = floor(cart.x + Math.sin(r - .5) * 4, cart.z - Math.cos(r - .5) * 4);
        cart.yaw += Math.max(-24, Math.min(24, (other - one) * 30)) * dt;
        if (ny > cart.y + 1.2 || beat == 6 && t > 40) {
            back = 0;
            cart.m.forward = 0;
            cart.noise("guard", 1, .7);
            return;
        }
        cart.x = nx;
        cart.z = nz;
        cart.y += (ny - cart.y) * Math.min(1, dt * 9);
        float was = cart.m.walked;
        cart.m.walked -= back * dt;
        cart.m.forward = -back;
        if ((int) was != (int) cart.m.walked) cart.noise("step.wood", .7, .7);
    }

    @Override
    void show(Stage s, float dt) {
        if (wheel != null) wheel.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return (beat == 1 || beat == 2) && cart.far(p) < 3.2 ? "Lift the cart" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        beat(3);
        Passing.ask("flag", "helped.cart");
        cart.noise("tree.creak", .5, 1.3);
    }

    @Override
    void struck(Body b) {
        if (b == cart) return;
        b.stop().mood(Motion.COWER).say("Take it! It's all rubbish! I'd be the first to say so!");
        if (!over) end();
        beat(11);
    }
}
