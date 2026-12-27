package com.riftfall.core;

/**
 * The beat of a weapon. The server and the wielder's own client each run one from the same presses, so the client can
 * swing at once and the server still decides. Holding the button keeps the chain going. Pressing again just as a blow
 * finishes rings the next one true, which hits harder; pressing early spoils that, so timing beats mashing.
 */
public final class Cadence {
    /** Bits returned by {@link #tick}. */
    public static final int STARTED = 1, LANDED = 2, ENDED = 4;
    /** How late a press may be and still ring true. */
    public static final int LATE = 3;

    private Blow[] chain;
    private int grace;
    private int next, t, idle = 1000;
    private boolean held, queued, spoiled, onBeat;

    /** The blow under way, or null. */
    public Blow now;
    /** Its place in the chain, and its timing after attack speed. */
    public int step, hit, length;
    public boolean rang;

    public void set(WeaponType type) {
        if (chain == type.chain) return;
        chain = type.chain;
        grace = type.grace;
        reset();
    }

    public void reset() {
        now = null;
        next = 0;
        idle = 1000;
        held = queued = spoiled = onBeat = rang = false;
    }

    /** How early a press may be: a third of the blow, so quick weapons need quick fingers. */
    public static int early(int length) {
        return Math.max(1, Math.min(4, length / 3));
    }

    public void press() {
        held = true;
        queued = true;
        if (now != null) {
            if (length - t > early(length)) spoiled = true;
            else if (!spoiled) onBeat = true;
        } else if (idle <= LATE && !spoiled) onBeat = true;
    }

    public void release() {
        held = false;
    }

    public boolean held() {
        return held;
    }

    /** Drops the blow under way but keeps the place in the chain, so a second action can be woven in. */
    public void cut() {
        if (now == null) return;
        now = null;
        idle = 0;
        queued = false;
    }

    /** Presses made while something else was going on do not count. */
    public void forget() {
        queued = onBeat = false;
    }

    /** Jumps the chain, for the server's word on a disagreement or a move that sets one up. */
    public void next(int n) {
        next = n % chain.length;
        if (now == null) idle = Math.min(idle, LATE + 1);
    }

    /** Ticks since the current blow began. */
    public int elapsed() {
        return t;
    }

    /** haste is the attack speed bonus as a fraction. may is false while another action has the hands busy. */
    public int tick(float haste, boolean may) {
        int out = 0;
        if (now != null) {
            t++;
            if (t == hit) out |= LANDED;
            if (t >= length) {
                now = null;
                idle = 0;
                out |= ENDED;
            }
        } else if (idle < 1000) idle++;
        if (now != null || !may) return out;
        if (idle > grace) next = 0;
        if (!held && !queued) return out;
        // A held button carries straight on; only a fresh press can ring true.
        rang = onBeat && idle <= LATE + 2;
        queued = onBeat = spoiled = false;
        step = next;
        now = chain[step];
        next = (step + 1) % chain.length;
        float k = 1 / (1 + Math.max(-.5f, haste));
        length = Math.max(3, Math.round(now.length * k));
        hit = Math.max(1, Math.min(length - 1, Math.round(now.hit * k)));
        t = 0;
        return out | STARTED;
    }
}
