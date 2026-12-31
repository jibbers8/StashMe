package com.hoard.game.client.roam;

/** The ones that are given once. */
final class Plays {
    private static final Play[] ALL = {new Cart(), new Upset(), new Deer()};

    private Plays() {
    }

    static Play[] all() {
        return ALL;
    }
}
