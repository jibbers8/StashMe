package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** On the skyline: wolves take a deer, and are not the only ones who have been waiting for it. */
final class Deer extends Play {
    private Body one, two;
    private Body[] wolves, crows;

    Deer() {
        super("deer");
        least = 16;
        most = 62;
    }

    @Override
    void set() {
        one = put("deer", 0, 0, 80);
        two = put("deer", 4, 1.5, 120);
        one.mood(Motion.EAT);
        two.mood(Motion.EAT);
        wolves = new Body[]{put("wolf", 7, 20, 0), put("wolf", -5, 22, 0), put("wolf", 10, 24, 0)};
        crows = new Body[0];
        for (Body b : cast) b.girth = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        boolean near = one.far(p) < 15;
        for (Body w : wolves) w.watches = near;
        switch (beat) {
            case 1:
                if (when(.2, dt)) {
                    one.mood(Motion.STAND).act("start");
                    one.noise("life.deer", 2, 1);
                    go(wolves[0], 6, 8, 2.2);
                    go(wolves[1], -5, 9, 2.2);
                    go(wolves[2], 9, 11, 2.2);
                }
                if (when(1, dt)) two.mood(Motion.STAND).act("start");
                if (t > 3.4f || near) {
                    go(one, -26, -2, 7.4);
                    go(two, 30, 8, 8.4);
                    for (Body w : wolves) w.noise("wolf.alert", 2, 1);
                    beat(2);
                }
                return;
            case 2:
                for (int i = 0; i < 3; i++) wolves[i].go(one.x + i, one.z - i, 8.4 + i * .4);
                Body first = wolves[0].far(one) < wolves[1].far(one) ? wolves[0] : wolves[1];
                if (first.far(one) < 2.4 || t > 5) {
                    first.act("pounce");
                    first.noise("wolf.attack", 2, 1);
                    one.fall();
                    one.noise("life.deer", 2, .8);
                    Passing.puff(one.x, one.y, one.z, 1);
                    beat(3);
                }
                return;
            case 3:
                if (when(1, dt)) for (int i = 0; i < 3; i++) {
                    double a = i * 2.1 + .5;
                    wolves[i].go(one.x + Math.cos(a) * 1.4, one.z + Math.sin(a) * 1.4, 1.6);
                }
                if (t > 1.2f) for (Body w : wolves) if (w.there()) w.toward(one).mood(Motion.EAT);
                // The other one stops where it is safe, and looks back. Then it has to go on being a deer.
                if (when(3, dt)) two.stop().act("back");
                if (when(7, dt)) go(two, 60, 20, 2.4);
                if (when(4, dt)) {
                    crows = new Body[4];
                    for (int i = 0; i < 4; i++) {
                        double a = Math.toRadians(yaw) + 1 + i * .7, b = i * 1.57 + .9, cx = one.x + Math.cos(b) * (3.6 + i % 2), cz = one.z + Math.sin(b) * (3.6 + i % 2);
                        Body c = crows[i] = new Body("crow", one.x + Math.cos(a) * 46, one.y + 22 + i * 2, one.z + Math.sin(a) * 46, 0);
                        c.girth = 0;
                        cast.add(c.fly(cx, floor(cx, cz), cz, 8));
                    }
                    crows[0].noise("life.caw", 2, 1);
                }
                if (when(9, dt)) {
                    wolves[1].act("howl");
                    wolves[1].noise("wolf.howl", 4, 1);
                }
                for (Body c : crows) if (!c.flies && c.there()) c.toward(one);
                if (t > 14) {
                    double r = Math.toRadians(wolves[0].yaw);
                    crows[2].go(wolves[0].x + Math.sin(r) * 1.25, wolves[0].z - Math.cos(r) * 1.25, .9);
                    if (crows[2].there() && !crows[2].flies || t > 22) beat(4);
                }
                if (near) beat(6);
                return;
            case 4:
                // By the tail. It has thought about this.
                if (when(.4, dt)) crows[2].toward(wolves[0]).act("caw");
                if (when(.7, dt)) {
                    wolves[0].mood(Motion.STAND).act("bite");
                    wolves[0].toward(crows[2]);
                    wolves[0].noise("wolf.hurt", 2, 1.2);
                    crows[2].fly(crows[2].x + 5, crows[2].y + 3, crows[2].z + 4, 6);
                    crows[2].noise("life.caw", 2, 1.2);
                    crows[1].go(one.x, one.z, 2.4);
                }
                if (when(1.6, dt)) wolves[0].go(crows[2].x, crows[2].z, 5);
                if (when(3, dt)) {
                    // And that is what the others were waiting for.
                    double r = Math.toRadians(yaw);
                    crows[1].fly(crows[1].x + Math.cos(r) * 60, crows[1].y + 24, crows[1].z + Math.sin(r) * 60, 8);
                    crows[1].noise("life.caw", 2, .9);
                }
                if (when(5, dt)) wolves[0].go(one.x + 1, one.z + 1, 1.2);
                if (near || t > 24) beat(6);
                return;
            case 6:
                // They have had what they came for. They go as if it had been their own idea.
                if (when(.1, dt)) {
                    for (int i = 0; i < 3; i++) go(wolves[i].mood(Motion.STAND), 5 + i * 3, 60, near ? 5.5 : 2);
                    end();
                }
                if (when(3, dt)) for (Body c : crows) if (!c.flies) c.go(one.x + Passing.off(.8), one.z + Passing.off(.8), 1.2).mood(Motion.EAT);
                if (near) for (Body c : crows) if (!c.flies && c.far(p) < 5) c.fly(c.x + (c.x - p.posX) * 14, c.y + 26, c.z + (c.z - p.posZ) * 14, 8);
                return;
            default:
        }
    }

    @Override
    void struck(Body b) {
        if (b.kind.equals("wolf") && beat > 0) for (Body w : wolves) rouse(w);
        if (!over) end();
        beat(7);
    }
}
