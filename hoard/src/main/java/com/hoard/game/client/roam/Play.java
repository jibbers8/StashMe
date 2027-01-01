package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Passing;
import com.hoard.game.foe.Ways;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/**
 * Something that goes on by itself: where, who is in it, what they do one thing after another, and how it ends. It is set where we cannot
 * see it, waits until we can see it well, and ends whether we lend a hand or walk on. Once it has been played it is over for good.
 */
abstract class Play {
    /** Its name, which is also the mark it is played at and what is written down when it is over. */
    final String id;
    /** The mark in the country it is played at. */
    String mark;
    final List<Body> cast = new ArrayList<Body>();
    /** The middle of the scene, and the way from there to where it is watched from. */
    double x, y, z;
    float yaw;
    /** What is going on, and for how long. */
    int beat;
    float t;
    /** Whether what one of us does to it is done for the friends beside us as well. */
    boolean shared = true;
    /** It has begun, for the eye; it is over and only waits to be forgotten. */
    boolean begun, over;
    /** How near and how far we may be when it begins, and how far it lets us go before it takes itself away. */
    double least = 12, most = 55, leash = 110;
    /** How many seconds after the last play, and by how many blocks it goes before one that is nearer. */
    double after = Hand.BETWEEN, dear = 0;

    Play(String id) {
        this.id = id;
        mark = "play " + id;
    }

    /** Whether the story allows it. */
    boolean may() {
        return true;
    }

    /** Where, if the country has no mark for it: x z yaw each. */
    double[] stages() {
        return new double[0];
    }

    /** Puts everybody in their places. */
    abstract void set();

    /** What they do until the curtain goes up, and after it. */
    abstract void play(float dt, EntityPlayerSP p);

    /** We have struck one of them. */
    void struck(Body b) {
    }

    /** Our blade has gone from here to there, whatever was in between. */
    void swept(double[] a, double[] b) {
    }

    /** Things that are not anybody. */
    void show(Stage s, float dt) {
    }

    /** Whether there is nothing left lying there that somebody might still see. */
    boolean empty() {
        return true;
    }

    /** It is being taken away half done: whatever must not be lost. */
    void left() {
    }

    /** Whether it can be spoken to, and what the key would do; null for nothing. */
    String hint(EntityPlayerSP p) {
        return null;
    }

    void pressed(EntityPlayerSP p) {
    }

    // ---- for the plays themselves

    void at(Places.Place p) {
        x = p.x;
        y = p.y;
        z = p.z;
        yaw = p.yaw;
    }

    /** So far to the right of the scene as it is seen, and so far away from us. */
    double sx(double right, double away) {
        double r = Math.toRadians(yaw);
        return x + Math.cos(r) * right + Math.sin(r) * away;
    }

    double sz(double right, double away) {
        double r = Math.toRadians(yaw);
        return z + Math.sin(r) * right - Math.cos(r) * away;
    }

    /** Somebody, standing there, turned so far round from facing us. */
    Body put(String kind, double right, double away, float turned) {
        double px = sx(right, away), pz = sz(right, away);
        Body b = new Body(kind, px, floor(px, pz), pz, yaw + turned);
        cast.add(b);
        return b;
    }

    double floor(double px, double pz) {
        // From under the lowest bough: from inside one it would go on up, and somebody would be sitting in the crown of the tree.
        int high = 4;
        while (high > 0 && (Ways.solid(Body.world(), px, y + high + .5, pz) || Ways.solid(Body.world(), px, y + high - .5, pz) && high > 1)) high--;
        return Ways.floor(Body.world(), px, y + high, pz, 10 + high);
    }

    Body go(Body b, double right, double away, double pace) {
        return b.go(sx(right, away), sz(right, away), pace);
    }

    void beat(int n) {
        beat = n;
        t = 0;
    }

    /** True in the one moment when so many seconds of this beat have gone by. */
    boolean when(double seconds, float dt) {
        return t >= seconds && t - dt < seconds;
    }

    double far(EntityPlayerSP p) {
        return Math.sqrt((p.posX - x) * (p.posX - x) + (p.posZ - z) * (p.posZ - z));
    }

    /** It turns into the real thing, where it stands. */
    void rouse(Body b) {
        rouse(b, null);
    }

    /** once: by this name, and then never again, whoever asks. */
    void rouse(Body b, String once) {
        if (b.hidden) return;
        Passing.rouse(b.kind, b.x, b.y, b.z, b.yaw, once);
        b.hidden = true;
        cast.remove(b);
        Hand.leaving(b);
    }

    void gift(String id) {
        Passing.ask("gift", id);
    }

    void end() {
        over = true;
        Hand.done(this);
    }
}
