package com.hoard.engine.cast;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Something that can be on the stage: what it is made of and how it moves. One of each is shared by everybody of its kind, so it keeps
 * nothing about any one of them. Anything it needs to know is in the {@link Motion}.
 */
public interface Role {
    /** Built once, then the same one every time. */
    Model model();

    /** Sets the pose for this moment, from clear to settled. Called for every one of them, every frame: no garbage, no looking things up by name if it can be helped. */
    void pose(Pose p, Motion m);

    /** The things it can do. The fight takes its timing from these and so does the pose, so what is seen and what hurts are the same. */
    Act[] acts();

    /** How much room it takes and where it can be hit. */
    default Size size() {
        return Size.PERSON;
    }
}
