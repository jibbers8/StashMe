package com.hoard.game.client.arms;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.arms.Sleeves;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.rpg.Weapon;

import java.util.List;

/** Puts both arms and whatever they hold on the stage, for a weapon of any family. */
public final class Hands {
    /** How far down a two-handed grip the left hand is, and how far up its shaft a staff is held. */
    private static final float BELOW = .36f, UP = .40f, STAFF = .46f;
    private static final float[] CHEEK = {.115f, -.27f, -.56f};
    private final Rig rig = new Rig();
    private final Hand one = new Hand(), two = new Hand();

    /** How far a bow is drawn, 0 to 1; whether there is an arrow on it; and how hard the string still shakes. */
    public float draw, twang;
    public boolean arrow;
    /** The left hand is busy with something of its own: it holds nothing and is not on the weapon. */
    public boolean free;
    /** Nothing in the left hand though there might be: the shield is out there somewhere. */
    public boolean thrown;
    /** The same for the right one. */
    public boolean gone;
    /** How big the flame on Candlewright is, 1 as it was made; how hard the whips are pulled out straight, 0 to 1. */
    public float flame = 1;
    /** How hard either whip is pulled, the right one first. */
    public final float[] taut = new float[2];
    private final Whip rightWhip = new Whip(1), leftWhip = new Whip(-1);
    /** The off hand has a flask in it. The bow keeps its own hand, and drinks with the other. */
    public boolean flask;
    /** A shield stays on the arm of a hand that is busy with something else. */
    private final Hand strap = new Hand();
    /** How much further than by itself whatever hangs on it swings; how far what needs two hands is lifted, 0 to 1. */
    public float swings = 1, lifted;
    /** Seconds, for what hangs and swings. */
    public float time;
    /** Where the lit end of a staff is, or the head of an arrow, in the space of the eye. */
    public final float[] tip = new float[3];

    public void fill(List<Stage.Actor> out, Weapon w, String armour, Hand right, Hand left) {
        Model mine = Arsenal.of(w.id);
        rig.elbows(-.62, -1, .22, .62, -1, .22);
        if (flask) rig.held(out, 4, Arsenal.of("flask"), w.family == com.hoard.rpg.Family.BOW ? right : left, Rig.SIZE);
        switch (w.family) {
            case GREAT:
                rig.held(out, 0, mine, right, Rig.SIZE);
                rig.arm(out, Sleeves.of(armour, 1), right, 1);
                // To lift it the other hand goes up the wood, and comes down it again with the blow. Up a blade nobody puts his hand.
                if (!free) along(left, right, -BELOW + (w.is("woodsplitter") || w.is("longdrop") ? BELOW + .30f : .2f) * lifted);
                break;
            case KNIVES:
                if (w.is("briar")) {
                    lash(out, 0, mine, right, rightWhip);
                    rig.arm(out, Sleeves.of(armour, 1), right, 1);
                    if (!flask && !free) lash(out, 1, mine, left, leftWhip);
                    break;
                }
                if (!gone) rig.held(out, 0, mine, right, Rig.SIZE);
                rig.arm(out, Sleeves.of(armour, 1), right, 1);
                if (!flask && !thrown) rig.held(out, 1, Arsenal.of(w.id + ".off"), left, Rig.SIZE);
                break;
            case STAFF: {
                along(one, right, -UP);
                Pose p = rig.posed(0, mine);
                if (mine.has("stone")) {
                    // It hangs; nothing on a staff should be as stiff as the staff.
                    if (w.id.equals("snuffer")) p.turn("stone", Math.sin(time * 2.1) * 6 * swings, 0, Math.sin(time * 1.7) * 9 * swings);
                    else p.turn("stone", 0, time * 50, 0).move("stone", 0, Math.sin(time * 2.4) * .5, 0);
                }
                rig.held(out, p, one, Rig.SIZE);
                place(tip, one, p.mark("tip"));
                rig.arm(out, Sleeves.of(armour, 1), right, 1);
                break;
            }
            case BOW:
                bow(out, mine, w.is("threestring"), armour, right, left);
                return;
            default:
                if (w.is("candlewright")) {
                    Pose p = rig.posed(0, mine);
                    // It never stands still.
                    double lick = Math.sin(time * 23) * .06 + Math.sin(time * 37) * .04;
                    p.grow("flame", (.8 + .2 * flame) * (1 - lick), flame * (1 + lick), 1).turn("flame", 0, 0, Math.sin(time * 9) * 3);
                    rig.held(out, p, right, Rig.SIZE);
                } else rig.held(out, 0, mine, right, Rig.SIZE);
                rig.arm(out, Sleeves.of(armour, 1), right, 1);
                if (w.is("gatekeeper") && !free) {
                    // The other hand flat against the back of it.
                    float[] y = right.along(), x = right.edge(), z = Rig.cross(x, y);
                    left.set(right);
                    for (int i = 0; i < 3; i++) {
                        float to = -.25f * x[i] - .10f * y[i] + .12f * z[i];
                        if (i == 0) left.x += to;
                        else if (i == 1) left.y += to;
                        else left.z += to;
                    }
                    left.open = 1;
                }
                if (!thrown && w.shield()) {
                    strap.set(left);
                    if (free) {
                        strap.x -= .13f;
                        strap.y -= .20f;
                        strap.z += .30f;
                        strap.az = -40;
                        strap.el = 66;
                        strap.roll = 0;
                    }
                    rig.held(out, 1, Arsenal.of(w.is("fetch") ? "fetch.shield" : "shield"), strap, Rig.SIZE);
                }
        }
        rig.arm(out, Sleeves.of(armour, -1), left, -1);
    }

    /** A whip: every length of it lies the way the hand pointed a moment before the length before it did, and hangs when nobody pulls. */
    private static final class Whip {
        static final int MANY = 13;
        final int side;
        final float[] az = new float[40], el = new float[40], when = new float[40];
        final Pose[] poses = new Pose[MANY];
        int next, had;

        Whip(int side) {
            this.side = side;
        }

        float[] ago(float time, float t) {
            for (int i = 1; i <= had; i++) {
                int j = (next - i + 40) % 40;
                if (when[j] <= time - t || i == had) {
                    int l = (j + 1) % 40;
                    if (i == 1 || when[l] <= when[j]) return new float[]{az[j], el[j]};
                    float k = Math.max(0, Math.min(1, (time - t - when[j]) / (when[l] - when[j])));
                    return new float[]{az[j] + (az[l] - az[j]) * k, el[j] + (el[l] - el[j]) * k};
                }
            }
            return new float[]{0, 0};
        }
    }

    private void lash(List<Stage.Actor> out, int slot, Model mine, Hand h, Whip w) {
        Pose p = rig.posed(slot, mine);
        p.grow("coil0", 0, 0, 0);
        rig.held(out, p, h, Rig.SIZE);
        if (w.had > 0 && time < w.when[(w.next + 39) % 40]) w.had = 0;
        w.az[w.next] = h.az;
        w.el[w.next] = h.el;
        w.when[w.next] = time;
        w.next = (w.next + 1) % 40;
        w.had = Math.min(40, w.had + 1);
        float[] y = h.along();
        two.set(h);
        two.x += y[0] * 5 / 16f * Rig.SIZE;
        two.y += y[1] * 5 / 16f * Rig.SIZE;
        two.z += y[2] * 5 / 16f * Rig.SIZE;
        for (int i = 0; i < Whip.MANY; i++) {
            float[] was = w.ago(time, (i + 1) * .0065f);
            float loose = 1 - taut[w.side > 0 ? 0 : 1], sag = Math.min(1, (i + 1) / 3.5f) * loose, k = i / (float) Whip.MANY;
            two.az = was[0] + loose * w.side * (float) (18 + 14 * Math.sin(time * 1.7 + i * .5));
            two.el = was[1] + (-84 - was[1]) * sag + (1 - loose) * -6 * k + loose * (float) Math.sin(time * 2.3 - i * .7) * 5;
            two.roll = i * 40;
            Model m = Arsenal.of(i == Whip.MANY - 1 ? "thong.end" : "thong");
            if (w.poses[i] == null) w.poses[i] = new Pose(m);
            float size = Rig.SIZE * (1.25f - .35f * k);
            rig.held(out, w.poses[i].clear(), two, size);
            y = two.along();
            two.x += y[0] * 7 / 16f * size;
            two.y += y[1] * 7 / 16f * size;
            two.z += y[2] * 7 / 16f * size;
        }
    }

    /** Where a mark is, once what it is on has been put in a hand. */
    private static float[] place(float[] to, Hand h, float[] mark) {
        to[0] = h.x + mark[0] * Rig.SIZE;
        to[1] = h.y + mark[1] * Rig.SIZE;
        to[2] = h.z + mark[2] * Rig.SIZE;
        return to;
    }

    /** The other hand on the same shaft. */
    public static Hand along(Hand to, Hand h, float far) {
        float[] y = h.along();
        to.set(h);
        to.x += y[0] * far;
        to.y += y[1] * far;
        to.z += y[2] * far;
        return to;
    }

    private void bow(List<Stage.Actor> out, Model m, boolean three, String armour, Hand right, Hand left) {
        // One arm straight out and under, the other bent back to the ear.
        rig.elbows(-.50, -1.25, -.10, .62 + .4 * draw, -1 + .25 * draw, .22 + .2 * draw);
        Pose p = rig.posed(0, m);
        double bend = 7 + 15 * draw + Math.sin(twang * 70) * 5 * Math.exp(-twang * 14);
        for (int i = 0; i < 3; i++) p.turn("up" + i, bend * (i == 0 ? .7 : 1), 0, 0).turn("down" + i, -bend * (i == 0 ? .7 : 1), 0, 0);
        rig.held(out, p, left, Rig.SIZE);
        rig.arm(out, Sleeves.of(armour, -1), left, -1);
        float[] y = left.along(), x = left.edge(), z = Rig.cross(x, y);
        float[] top = place(new float[3], left, p.mark("up")), low = place(new float[3], left, p.mark("down")), nock = new float[3];
        // Where the string is held: straight between its ends, or as far back as the hand has it.
        float back = draw < .02f ? (float) (Math.sin(twang * 90) * .03 * Math.exp(-twang * 11)) : 0;
        for (int i = 0; i < 3; i++) nock[i] = (top[i] + low[i]) / 2 + z[i] * back;
        // Back to the cheek, a little under and beside the eye, so that the arrow points where we look.
        for (int i = 0; i < 3; i++) nock[i] += (CHEEK[i] - nock[i]) * draw;
        // Three of them side by side on the tips, and all but one in the fingers that pull them.
        int beside = three ? 1 : 0;
        for (int k = -beside; k <= beside; k++) {
            float wide = k * .058f, held = wide * (1 - .8f * draw);
            line(out, k == 0 ? 1 : k < 0 ? 8 : 10, shifted(nock, x, held), shifted(top, x, wide));
            line(out, k == 0 ? 2 : k < 0 ? 9 : 11, shifted(nock, x, held), shifted(low, x, wide));
        }
        if (arrow && !flask) {
            // Laid from the string to the side of the grip.
            aim(one, nock, new float[]{left.x + .07f, left.y + .105f, left.z});
            along(two, one, .5f * Rig.SIZE);
            rig.held(out, 3, Arsenal.of("arrow"), two, Rig.SIZE);
            along(two, one, 1.2f * Rig.SIZE);
            tip[0] = two.x;
            tip[1] = two.y;
            tip[2] = two.z;
        }
        if (draw > .02f) {
            right.x = nock[0];
            right.y = nock[1] - .07f * draw;
            right.z = nock[2] + .03f;
            right.az = -10;
            right.el = 86;
        }
        rig.raised = false;
        rig.arm(out, Sleeves.of(armour, 1), right, 1);
        rig.raised = true;
    }

    private static float[] shifted(float[] at, float[] way, float by) {
        return new float[]{at[0] + way[0] * by, at[1] + way[1] * by, at[2] + way[2] * by};
    }

    private void line(List<Stage.Actor> out, int slot, float[] a, float[] b) {
        float l = aim(one, a, b);
        Pose p = rig.posed(slot, Arsenal.of("string"));
        p.grow("grip", .22, l / Rig.SIZE, .22);
        rig.held(out, p, one, Rig.SIZE);
    }

    /** Points from one place to another; gives how far that is. */
    private static float aim(Hand h, float[] a, float[] b) {
        float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        h.x = a[0];
        h.y = a[1];
        h.z = a[2];
        h.az = (float) Math.toDegrees(Math.atan2(dx, -dz));
        h.el = (float) Math.toDegrees(Math.asin(dy / Math.max(1e-5, l)));
        h.roll = 0;
        return l;
    }
}
