package com.hoard.engine.cast;

/** What one of them is up to at this moment, already smoothed between ticks. */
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

    /** What it does when nobody is troubling it, and 0 to 1: how far it has got into that. */
    public int mood;
    public float moodIn;
    public static final int STAND = 0, SIT = 1, SLEEP = 2, EAT = 3, TALK = 4, DANCE = 5, COWER = 6, DEAD_STILL = 7;
    /** 0 to 1: a shield held up; a bow drawn, or whatever is about to be thrown held ready. */
    public float guard, aim;
    /** 0 to 1: how open its mouth is. -1 to 1: cross to surprised. */
    public float mouth, brow;

    /** 0 to 1: how much of what it wears has been knocked off it: a troll's rock, a knight's plate. */
    public float bare;

    /** What the body remembers between one moment and the next: where its feet are in their step, how its cloth is swinging. Its own business. */
    Object own;
}
