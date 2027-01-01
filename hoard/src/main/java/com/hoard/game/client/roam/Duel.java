package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** A knight and a wolf, eleven years into the same moment. Both can be let out of it. One of them has to be first. */
final class Duel extends Aside {
    private Body knight, wolf, cub;
    private Stuff iceK, iceW;
    private float freeK, freeW;
    private int first;
    /** Whether this is the one who was left. */
    private boolean second;

    Duel() {
        super("duel");
        finds = 10;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.duel.knight") != null && spot("aside.duel.wolf") != null;
    }

    @Override
    void set() {
        Places.Place k = spot("aside.duel.knight"), w = spot("aside.duel.wolf");
        boolean both = Passing.flag("aside.duel.both");
        second = false;
        // For his sister. Games from before she was told ask now.
        if ((both || Passing.flag("aside.duel.knight first")) && !Passing.flag("aside.duel.knight")) Passing.ask("flag", "aside.duel.knight");
        first = Passing.flag("aside.duel.knight first") ? 1 : done ? 2 : 0;
        knight = new Body("gilded knight", k.x, k.y, k.z, k.yaw);
        wolf = new Body("ice wolf", w.x, w.y, w.z, w.yaw);
        iceK = new Stuff("ice", k.x, k.y, k.z, k.yaw);
        iceW = new Stuff("ice", w.x, w.y, w.z, w.yaw);
        freeK = freeW = 0;
        for (Body b : new Body[]{knight, wolf}) {
            b.held = true;
            b.girth = .9;
            // Whatever they were about to do, they still are.
            b.m.alert = 1;
            b.act(b == wolf ? "pounce" : "thrust");
            b.m.actTime = b == wolf ? .62f : .6f;
        }
        cub = null;
        // Whoever was let out went home. The other one is still waiting for the end of it.
        if (first != 1 && !both) cast.add(knight);
        if (first != 2 && !both) cast.add(wolf);
        if (first == 1 || both) freeK = 1;
        if (first == 2 || both) freeW = 1;
    }

    private void still(Body b, float dt) {
        b.m.time -= dt;
        if (b.m.act != null) b.m.actTime -= dt;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (freeK == 0) still(knight, dt);
        if (freeW == 0) still(wolf, dt);
        if (first == 0 || done) return;
        if (first == 1) knight(dt, p);
        else wolf(dt, p);
    }

    private void steam(Body b, float dt) {
        if (Math.random() < dt * 40) Passing.mote("smoke", b.x + Passing.off(.7), b.y + Math.random() * 1.6, b.z + Passing.off(.7), Passing.off(.3), .7, Passing.off(.3), .5, .9, 0xE6F2FA, .5, .1, -.1, .4, 1.8);
        if (Math.random() < dt * 30) Passing.chip(b.x + Passing.off(.6), b.y + .5 + Math.random(), b.z + Passing.off(.6), Passing.off(2), 1.6, Passing.off(2), .09, 0x9CCFE2, 1.1);
    }

    private void knight(float dt, EntityPlayerSP p) {
        freeK = Math.min(1, t / 1.8f);
        if (t < 1.8f) {
            still(knight, dt);
            steam(knight, dt);
            return;
        }
        if (when(1.85, dt)) {
            knight.held = false;
            knight.act("thrust");
            knight.m.actTime = knight.m.act == null ? 0 : knight.m.act.strike;
        }
        if (when(3.4, dt)) {
            knight.watches = true;
            knight.say("Is it still the evening?").toward(p.posX, p.posZ);
        }
        // He looks at his sword, and at her. It would be very easy now. He finds that it is not.
        if (when(7, dt)) {
            knight.watches = false;
            knight.toward(wolf).act("shrug");
        }
        if (when(9.4, dt)) knight.say(second ? "I was standing in somebody's nursery." : "No. Let her finish.");
        if (when(12, dt)) {
            Passing.ask("flag", second ? "aside.duel.both" : "aside.duel.knight first");
            Passing.ask("flag", "aside.duel.knight");
            // He will not be needing it.
            gift("duel knight");
            finish();
            done = false;
        }
        if (t > 12.4) {
            Places.Place home = spot(mark);
            if (knight.there()) knight.go(knight.x + (knight.x - wolf.x) * 5, knight.z + (knight.z - wolf.z) * 5, 1.3);
            if (knight.far(home.x, home.z) > 26 || t > 45) {
                cast.remove(knight);
                done = true;
            }
        }
    }

    private void wolf(float dt, EntityPlayerSP p) {
        freeW = Math.min(1, t / 1.8f);
        if (t < 1.8f) {
            still(wolf, dt);
            steam(wolf, dt);
            return;
        }
        Places.Place den = spot("aside.duel.den");
        if (when(1.85, dt)) {
            wolf.held = false;
            wolf.noise("wolf.idle", 1, .9);
        }
        if (when(2.6, dt)) wolf.m.act = null;
        if (when(3, dt)) wolf.watches = true;
        // She has a good look at us. Then at him. Then she remembers that she had left something in the oven.
        if (when(5, dt)) wolf.watches = false;
        if (when(5.2, dt)) {
            if (den != null) wolf.go(den.x, den.z, 3.4);
            wolf.m.alert = 0;
        }
        if (when(8.4, dt) && den != null) {
            cub = new Body("ice wolf", den.x, den.y, den.z, den.yaw);
            cub.actor.scale = .42f;
            cub.girth = 0;
            cub.watches = true;
            cast.add(cub);
            cub.noise("pup.chirp", .8, 1.5);
        }
        if (cub != null && t > 9) {
            wolf.toward(cub);
            if (cub.there() && t < 16) cub.go(wolf.x + Math.cos(t * 1.3) * 1.6, wolf.z + Math.sin(t * 1.3) * 1.6, 3);
            if (when(14, dt)) {
                Passing.ask("flag", "wolves.know");
                if (second) Passing.ask("flag", "aside.duel.both");
                finish();
                done = false;
            }
            if (t > 16) {
                double a = Math.atan2(wolf.z - knight.z, wolf.x - knight.x);
                if (wolf.there()) wolf.go(wolf.x + Math.cos(a) * 30, wolf.z + Math.sin(a) * 30, 2.6);
                cub.go(wolf.x, wolf.z, 3.2);
                if (t > 34 && wolf.far(p) > 18 || t > 60) {
                    cast.remove(wolf);
                    cast.remove(cub);
                    done = true;
                }
            }
        }
    }

    @Override
    void show(Stage s, float dt) {
        ice(s, iceK, freeK, first != 1 || !done);
        ice(s, iceW, freeW, first != 2 || !done);
    }

    private static void ice(Stage s, Stuff i, float gone, boolean any) {
        if (!any || gone >= 1) return;
        i.actor.gone = gone;
        i.actor.scale = 1 - gone * .25f;
        i.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (beat == 1 || Passing.flag("aside.duel.both")) return null;
        if (done) {
            Body left = first == 1 ? wolf : knight;
            return left.far(p) > 2.8 ? null : first == 1 ? "Thaw her" : "Thaw him";
        }
        double k = knight.far(p), w = wolf.far(p);
        return Math.min(k, w) > 2.8 ? null : k < w ? "Thaw him" : "Thaw her";
    }

    @Override
    void pressed(EntityPlayerSP p) {
        second = done;
        first = second ? 3 - first : knight.far(p) < wolf.far(p) ? 1 : 2;
        done = false;
        Passing.aside("duel", false);
        Noises.at("shatter", x, y + 1, z, .8f, .7f);
        beat(1);
    }

    @Override
    void struck(Body b) {
        if (b == knight && freeK >= 1) b.say("I have been hit by a wolf for eleven years. Do go on.");
    }
}
