package com.hoard.game;

/** What differs between a client and a server. */
public class Common {
    public void before() {
    }

    public void during() {
    }

    public void after() {
    }

    /** On the client: done on the game's own thread, as soon as it can be. Nobody sends a server what is meant for a client. */
    public void soon(Runnable r) {
    }
}
