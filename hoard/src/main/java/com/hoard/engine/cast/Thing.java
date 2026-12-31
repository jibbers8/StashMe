package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

/** Not alive, but in the middle of something: what people carry, pull across a road or put down in front of them. */
abstract class Thing extends Body {
    protected Thing(String name) {
        super(name);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
    }

    /** It rocks. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        turn(p, hip, 0, 0, wave(m.struck * 2) * 2 * m.struck);
    }
}
