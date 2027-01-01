package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.ui.Glass;
import com.hoard.rpg.Haunts;
import com.hoard.rpg.story.Wayside;
import com.hoard.game.Hoard;

import net.minecraft.client.entity.EntityPlayerSP;

/** The thirty-ninth of the forty, sitting against a tree off the wood road. He wants one thing, and it is ours. */
final class Knight extends Play {
    static final double X = 808.5, Z = 534.5;
    private Body man;
    /** His last one. It is dark under there, and somebody might come. */
    private Stuff candle;
    private double lit, was;
    /** Whether he has asked us for a flask while we had one. */
    private boolean asked;

    Knight() {
        super("knight");
        least = 5;
        most = 34;
        leash = 1e9;
        // He only sits there, so he can be soon after something else; and something comes of him.
        after = 60;
        dear = 45;
    }

    @Override
    boolean may() {
        return Wayside.knight(Passing::flag) == Wayside.Knight.TREE;
    }

    @Override
    double[] stages() {
        return new double[]{X, Z, 180};
    }

    @Override
    void set() {
        man = put("townsman 3 5", 0, 0, 0).mood(Motion.SIT);
        man.girth = .5;
        man.carries = 44;
        asked = false;
        double a = sx(.9, .5), b = sz(.9, .5);
        candle = new Stuff("candle", a, floor(a, b), b, 0);
        lit = 0;
        was = 1e9;
    }

    @Override
    boolean empty() {
        return candle == null;
    }

    @Override
    void show(Stage s, float dt) {
        // He leaves it burning for whoever is next.
        candle.show(s);
        if ((lit -= dt) > 0) return;
        lit = .12;
        Passing.lamp(candle.x, candle.y + .7, candle.z, 0xFFB060, .9 + Math.random() * .2, 8, .26);
        Passing.mote("glow", candle.x, candle.y + .45, candle.z, 0, .1, 0, .9, 0, 0xFFC070, .3, 1, 0, 0, .3);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double far = man.far(p);
        // Carried off is not the same as having gone.
        boolean carried = far - was > 6;
        was = far;
        man.watches = beat > 0 && far < 14;
        if (beat == 2 && carried) {
            later();
            return;
        }
        switch (beat) {
            case 1:
                if (when(.5, dt)) man.say("Squire. Over here. By the tree with the knight on it.");
                if (far < 5.5) {
                    man.say("One of the forty. The thirty-ninth, by the look of it.");
                    beat(2);
                } else if (far > 90) later();
                return;
            case 2:
                if (when(4.2, dt)) man.say("I won't ask for much. I've asked the tree and it was no help.");
                if (when(9, dt)) asked = Passing.flasks() > 0;
                if (when(9, dt)) man.say(asked ? "You wouldn't have a flask? Mine was in front of me when I was hit." : "Your flasks are empty. So is mine. Well. I'll be here.");
                if (far < 30) return;
                // Nobody is left to die because we had nothing to give him. He is if we had, and heard him ask, and went.
                if (!asked || Passing.fallen() || far > 60) {
                    if (far > 60) later();
                } else {
                    man.say("Quite right. Don't stop for anybody. I always said so.");
                    end();
                    beat(5);
                }
                return;
            case 3:
                if (when(1.2, dt)) {
                    Noises.at("drink", man.x, man.y + 1, man.z, .8f, .9f);
                    man.act("glad");
                }
                if (when(2.4, dt)) man.say("Ah. That's been near a candle.");
                if (when(6, dt)) man.mood(Motion.STAND).say("Go on ahead. I'll be along. I've one good leg and most of a plan.");
                if (when(9.5, dt)) {
                    man.go(sx(-6, -40), sz(-6, -40), 1.1);
                    end();
                }
                return;
            default:
        }
    }

    /** It was not the time. He is still there when we come by again. */
    private void later() {
        begun = asked = false;
        beat(0);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 2 && man.far(p) < 2.8 && Wayside.gives(Passing::flag, Passing.flasks()) ? "Give him a flask" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        if (beat != 2) return;
        Passing.ask("sip", "knight");
        beat(3);
    }

    @Override
    void struck(Body b) {
        b.say("I've had that already, thank you.");
    }

    /** Where he ends up. It is only set out once we have been away from it. */
    abstract static class After extends Aside {
        private boolean watched;

        After(String id) {
            super(id);
        }

        abstract boolean now(Wayside.Knight k);

        abstract double[] place();

        @Override
        boolean built() {
            double[] at = place();
            EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
            if (!now(Wayside.knight(Passing::flag))) {
                watched = true;
                return false;
            }
            if (watched && Math.hypot(at[0] - p.posX, at[1] - p.posZ) < shows + 10) return false;
            watched = false;
            return true;
        }

        @Override
        double away(EntityPlayerSP p) {
            return Math.hypot(place()[0] - p.posX, place()[1] - p.posZ);
        }

        @Override
        void here() {
            double[] at = place();
            x = at[0];
            z = at[1];
            y = at[2];
            yaw = (float) at[3];
            cast.clear();
            beat(0);
            set();
        }

        /** Nobody's to find: no crows over it, and it is not on the map. */
        @Override
        void look(EntityPlayerSP p) {
        }
    }

    static final class Home extends After {
        private Body man;

        Home() {
            super("knight.home");
            shows = 60;
        }

        @Override
        boolean now(Wayside.Knight k) {
            return k == Wayside.Knight.WAITS || k == Wayside.Knight.HOME;
        }

        @Override
        double[] place() {
            return new double[]{524.5, 505.5, 112, -90};
        }

        @Override
        void set() {
            man = put("townsman 3 5", 0, 0, 0);
            man.girth = .5;
        }

        @Override
        void play(float dt, EntityPlayerSP p) {
            double far = man.far(p);
            man.watches = far < 8;
            if (far < 8) man.toward(p.posX, p.posZ);
            if (beat == 0 && far < 7) {
                boolean first = Wayside.knight(Passing::flag) == Wayside.Knight.WAITS;
                man.say(first ? "Squire! I got here. The stairs were the worst of it." : "They've put me down as thirty-nine. I said, leave it blank.");
                man.act(first ? "wave" : "nod");
                beat(first ? 1 : 4);
            }
            if (beat == 2) {
                if (when(4.8, dt)) man.say("And the cork out of your flask. I think it does something.");
                if (when(9.6, dt)) man.say("I'd count, if I were you.");
                if (t > 13) beat(4);
            }
            if (beat == 4 && far > 25) beat(0);
        }

        @Override
        String hint(EntityPlayerSP p) {
            return beat == 1 && man.far(p) < 3.2 ? "Hold out your hand" : null;
        }

        @Override
        void pressed(EntityPlayerSP p) {
            man.say("My ring. It goes with the others. She'll want to count.").act("nod");
            gift("knight");
            beat(2);
        }
    }

    static final class Helmet extends After {
        private Stuff helm;

        Helmet() {
            super("knight.helmet");
            shows = 70;
        }

        @Override
        boolean now(Wayside.Knight k) {
            return k == Wayside.Knight.HELMET;
        }

        @Override
        double[] place() {
            return new double[]{X, Z, Haunts.ground(Hoard.land(), (int) X, (int) Z), 155};
        }

        @Override
        void set() {
            helm = new Stuff("helmet", x, floor(x, z), z, 205);
        }

        @Override
        void play(float dt, EntityPlayerSP p) {
        }

        @Override
        void show(Stage s, float dt) {
            helm.show(s);
        }

        @Override
        String hint(EntityPlayerSP p) {
            return far(p) < 2.2 && t > 4 ? "Look inside" : null;
        }

        @Override
        void pressed(EntityPlayerSP p) {
            beat(0);
            Glass.say("There's a name in it, and under that: if found, keep going.");
        }
    }
}
