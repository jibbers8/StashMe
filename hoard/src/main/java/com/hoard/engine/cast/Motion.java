package com.hoard.engine.cast;

import java.util.ArrayList;
import java.util.List;

/**
 * What one of them is up to at this moment, already smoothed between ticks. One of these belongs to one creature for its whole life:
 * never share or copy it. Angles go as Minecraft has them: to the right and down are more than 0.
 */
public final class Motion {
    /** Seconds it has been here, for breathing and fidgeting; and a number that is its own, so that no two do it together. */
    public float time;
    public int seed;
    /** Blocks it has walked. Feet go by this, so they do not slide. */
    public float walked;
    /** Blocks a second: forwards (less than 0 is backing off), to its left, and up. */
    public float forward, left, up;
    /** Degrees a second it is turning. */
    public float turning;
    public boolean grounded = true, swimming;
    /** Where it is looking, in degrees, away from the way its body faces. */
    public float lookYaw, lookPitch;
    /** What it is doing and for how many seconds, or null. A little after it ends, {@link #was} fades out. */
    public Act act, was;
    public float actTime, wasTime;
    /** 0 to 1: how much of the old one is left. */
    public float wasLeft;
    /** 1 just after a blow, falling to 0, and which way the blow went, in degrees from the way its body faces. */
    public float struck, struckYaw;
    /** 0 to 1: its poise is gone and it is reeling. */
    public float broken;
    /** 0 to 1: it has noticed us and is ready. */
    public float alert;
    /** Seconds since it died, or less than 0. */
    public float dead = -1;
    /** 0 to 1: how grown, how hot, how open. Each kind says what it means by it. */
    public float extra;

    /** What it is about when it is not fighting, and 0 to 1 how far it has settled into that. */
    public static final int STAND = 0, SIT = 1, SLEEP = 2, EAT = 3, TALK = 4, DANCE = 5, COWER = 6;
    public int mood;
    public float moodIn = 1;

    /** The parts that have been broken off it: a bit for each, in the order of {@link Role}'s own list of them. */
    public int lost;
    /** The ground round its feet, or null for flat. */
    public Footing ground;
    /** Belongs to the role: what it has to remember from one frame to the next so that a neck swings and a foot stays where it was put. */
    public Object kept;
    /** What its body has just done to the world, for whoever makes the dust and the noise: read them, then clear it. */
    public final List<Felt> felt = new ArrayList<Felt>();

    public interface Footing {
        /** How high the ground is above its own feet, in blocks, so far to its right and so far ahead of it. */
        float height(float right, float ahead);
    }

    /** A foot put down, a tail across the ground, a jaw shut. */
    public static final class Felt {
        public final String what;
        /** In blocks: to its right, above its own feet, and ahead. */
        public final float right, up, ahead;
        /** 1 is an ordinary step of one its size. */
        public final float strength;

        public Felt(String what, float right, float up, float ahead, float strength) {
            this.what = what;
            this.right = right;
            this.up = up;
            this.ahead = ahead;
            this.strength = strength;
        }
    }
}
