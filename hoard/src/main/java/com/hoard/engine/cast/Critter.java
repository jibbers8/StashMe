package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

/** What the small ones on four legs have in common: how their legs are put together. */
abstract class Critter extends Beast {
    protected Critter(String name) {
        super(name);
    }

    /** One pair in front, so far out, from so high on the chest, so far along: two bones this long and a paw. */
    protected void front(Model.Bone chest, double x, double y, double z, double upper, double lower, int thick, int paw, Coat top, Coat sock) {
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = chest.side(i, "arm", x, y, z);
            int n = (int) Math.ceil(upper), l = (int) Math.ceil(lower);
            arm.box(-thick / 2.0, -n, -thick / 2.0, thick, n + 1, thick, top);
            Model.Bone fore = arm.bone("fore", 0, -upper, 0);
            fore.box(-.5, -l, -.5, 1, l, 1, sock);
            fore.bone("paw", 0, -lower, 0).box(-.5 * Math.min(2, thick), -.8, -paw + .6, Math.min(2, thick), 1, paw, sock);
        }
    }

    /** And behind: a thigh that is most of it, a shank that runs back, a foot that lies flat. */
    protected void hind(Model.Bone hip, double x, double y, double z, double upper, double lower, int thick, int deep, int paw, Coat top, Coat sock) {
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", x, y, z);
            int n = (int) Math.ceil(upper), l = (int) Math.ceil(lower);
            leg.box(-thick / 2.0, -n, -deep / 2.0, thick, n + 2, deep, top);
            Model.Bone shin = leg.bone("shin", 0, -upper, -.6);
            shin.box(-.5, -l, -.4, 1, l + 1, 1, sock);
            shin.bone("foot", 0, -lower, .8).box(-.5, -.8, -paw + 1, 1, 1, paw, sock);
        }
    }
}
