package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Shops;
import com.hoard.rpg.story.Wayside;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;

import java.util.List;

/** Three goblins have found a cart, and a woman in front of it. She does not sell on the road. She will, once. */
final class Handcart extends Play {
    private static final double[][] STAND = {{-3.1, -5.6}, {.2, -7}, {3.1, -5.2}};
    private static final String[] NAMES = {"Another Flask", "Jar of Yesterday", "A Thought, Second Hand"};
    private Body her, cart;
    private final Body[] them = new Body[3];
    private final Stuff[] shelf = new Stuff[3];
    private Stuff table;
    private float quiet;
    private boolean fought;
    private int told;

    Handcart() {
        super(Wayside.CART);
        least = 6;
        most = 30;
        leash = 1e9;
        // Everybody has a purse of their own.
        shared = false;
    }

    /** She sells once in a game: not to somebody with nothing in his purse. */
    @Override
    boolean may() {
        return Passing.ends() >= 150;
    }

    @Override
    double[] stages() {
        return new double[]{571.5, 650.5, 180};
    }

    private static List<Shops.Ware> wares() {
        return Shops.in(Wayside.CART);
    }

    @Override
    void set() {
        cart = put("cart", 0, -1.2, 80);
        cart.held = true;
        cart.girth = 1.5;
        her = put("townswoman 2", 1.1, -2.8, 0).mood(Motion.COWER);
        her.carries = 50;
        fought = Passing.flag("roused.handcart.0");
        for (int i = 0; i < 3; i++) them[i] = fought ? null : put("goblin cutter", STAND[i][0], STAND[i][1], 180);
        java.util.Arrays.fill(shelf, null);
        table = null;
        quiet = 0;
        told = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double far = far(p);
        switch (beat) {
            case 1:
                if (fought) {
                    beat(2);
                    return;
                }
                if (when(.3, dt)) them[1].say("It's a cart. We found it.").act("point");
                if (when(3, dt)) her.say("I was pulling it.");
                if (when(5.4, dt)) them[0].say("She came with it.");
                if (when(8, dt)) them[2].say("I want the wheels.");
                if (far < 14) {
                    for (Body b : them) b.watches = true;
                    them[1].say("This one's in front of it as well.");
                    beat(5);
                } else if (far > 90) later();
                return;
            case 5:
                // Long enough to hear it out.
                if (when(1.5, dt)) fight();
                return;
            case 2:
                // Until there has been nobody left to be afraid of for a while.
                quiet = Passing.fallen() || Passing.any(x, z, 34) ? 0 : quiet + dt;
                if (far > 90) later();
                else if (t > 2 && quiet > 1.6f && far < 24) {
                    her.mood(Motion.STAND).toward(p.posX, p.posZ).say("Three of them, and they couldn't agree on the wheels.");
                    her.watches = true;
                    beat(3);
                }
                return;
            case 3:
                if (when(3.4, dt)) her.say("I don't sell on the road. I'm selling on the road. Once.");
                if (when(4.4, dt)) {
                    her.act("work");
                    Noises.at("tree.creak", x, y + 1, z, .7f, 1.5f);
                    String[] looks = {"flask", "jar", "book"};
                    table = new Stuff("stall", sx(0, -4.6), 0, sz(0, -4.6), yaw);
                    table.y = floor(table.x, table.z);
                    for (int i = 0; i < 3; i++) {
                        double a = sx(-1 + i, -4.6), b = sz(-1 + i, -4.6);
                        shelf[i] = new Stuff(looks[i], a, table.y + .8125, b, yaw);
                    }
                }
                if (when(8, dt)) her.say("When you go, I go. So look properly.");
                if (t > 5) {
                    her.toward(p.posX, p.posZ);
                    int n = at(p), sold = 0;
                    if (n >= 0 && (told & 1 << n) == 0 && t > 11) {
                        told |= 1 << n;
                        her.say(wares().get(n).says);
                    }
                    for (int i = 0; i < 3; i++) if (shelf[i].gone = Passing.has(wares().get(i))) sold++;
                    if (sold == 3 && t > 12 || far > 45) {
                        her.say(sold == 3 ? "That's the lot. I'll have to go and be somebody else." : "Right. Shop's shut.");
                        end();
                        beat(4);
                    }
                }
                return;
            case 4:
                for (Stuff o : shelf) o.gone = true;
                if (when(2.6, dt)) table = null;
                if (when(3, dt)) her.go(sx(4, -60), sz(4, -60), 1.5);
                if (t > 3) {
                    // And the cart comes with her.
                    double dx = her.x - cart.x, dz = her.z - cart.z, d = Math.hypot(dx, dz), on = d - 2.2;
                    if (on > 0) {
                        cart.x += dx / d * on;
                        cart.z += dz / d * on;
                        cart.y = Ways.floor(Body.world(), cart.x, cart.y + 1, cart.z, 4);
                        cart.m.walked += on;
                        cart.yaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - cart.yaw), -120 * dt, 120 * dt);
                    }
                }
                return;
            default:
        }
    }

    private void later() {
        begun = false;
        beat(0);
        fought = Passing.flag("roused.handcart.0");
    }

    private void fight() {
        if (fought) return;
        fought = true;
        for (int i = 0; i < 3; i++) if (them[i] != null) rouse(them[i], "handcart." + i);
        beat(2);
    }

    /** Which of the three we are standing at, or -1. */
    private int at(EntityPlayerSP p) {
        int best = -1;
        double near = 2.1;
        for (int i = 0; i < 3; i++) {
            if (shelf[i] == null || shelf[i].gone) continue;
            double d = Math.hypot(p.posX - shelf[i].x, p.posZ - shelf[i].z);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        return best;
    }

    @Override
    void show(Stage s, float dt) {
        if (table != null) table.show(s);
        for (Stuff o : shelf) if (o != null) o.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        int n = beat == 3 ? at(p) : -1;
        if (n < 0) return null;
        Shops.Ware w = wares().get(n);
        return NAMES[n] + ", " + w.cost + " candle-ends" + (Passing.ends() < w.cost ? " (you have " + Passing.ends() + ")" : "");
    }

    @Override
    void pressed(EntityPlayerSP p) {
        int n = at(p);
        if (n < 0) return;
        Shops.Ware w = wares().get(n);
        if (Passing.ends() < w.cost) {
            her.say("That's not a price, that's a hope.").act("shrug");
            return;
        }
        Noises.at("ui.coin", shelf[n].x, shelf[n].y + .5, shelf[n].z, 1, 1);
        Passing.buy(w);
        her.say("Mind it. There isn't another.").act("nod");
    }

    @Override
    void struck(Body b) {
        if ((beat < 2 || beat == 5) && b != her && b != cart) fight();
        else if (b == her) her.say("They at least asked first.");
    }
}
