package com.hoard.rpg.story;

/** How things stand, for whoever has to decide by it. */
public interface Facts {
    /** 0: not begun. -1: done with. Otherwise the step it is at. */
    int step(String quest);

    boolean flag(String name);

    /** How many of a thing we have with us. */
    int items(String id);
}
