package com.hoard.engine.cast.wyrm;

import com.hoard.engine.cast.Act;

/** What one dragon remembers from one frame to the next. Everything is in pixels, in the space of its own body, which moves: see {@link Beast}. */
final class Kept {
    boolean fresh = true;
    float time, dt;
    /** Every string as it is pulled now, as it was the frame before, and what is left of a jump that is being smoothed away. */
    final float[] c = new float[Pull.MANY], last = new float[Pull.MANY], off = new float[Pull.MANY];
    float offAge = 1, offFor = .25f;
    Act act;
    float actTime;
    int mood;
    boolean dying;
    /** What it is doing that has something to tell the world, and how far in it was the frame before. */
    Track cues;
    float cuesFrom, cuesTo;

    /** Blocks walked when last seen, how far round the gait has come, blocks a second, and how much it is moving at all. */
    float walked, gait, speed, going, turn;
    /** When each foot goes, in turns of the gait, on its way from one gait to the next. */
    final float[] when = new float[4];
    /** 0 on the ground, 1 in the air; and where the wings are in their beat, and how hard they beat. */
    float air, beat, effort;
    float lookYaw, lookPitch;

    /** Feet: where each stands, where the step it is taking began, how far through that step it is (less than 0 is standing), and its turn. */
    final float[] fx = new float[4], fy = new float[4], fz = new float[4], fw = new float[4];
    final float[] gx = new float[4], gy = new float[4], gz = new float[4], gw = new float[4], step = {-1, -1, -1, -1};
    /** Where each really is this frame, and how far its heel is up. */
    final float[] bx = new float[4], by = new float[4], bz = new float[4], heel = new float[4];
    /** As much of the heel as comes from walking alone. */
    final float[] roll = new float[4];
    /** How much each was being told where to go, and where it stood when that began. */
    final float[] told = new float[4], tx = new float[4], ty = new float[4], tz = new float[4];

    /** Which way each bone of the tail points and how fast that is changing. */
    float[] tail, tailGoes;
    /** How far the wing tips trail behind the wings, and how fast that is changing; left and right. */
    final float[] lag = new float[6], lagGoes = new float[6], lift = new float[6];
    /** For one that swims: where its front has been, a block apart, x y z in pixels, the newest first; and how long ago the newest was put there, in pixels. */
    float[] trail;
    float trailAge;
    /** Room for anything one kind wants. */
    final float[] own = new float[16];

    // Workings, so that nothing is made each frame.
    final float[] m = new float[16], n = new float[16], p = new float[3], q = new float[3], r = new float[3], s = new float[3], t = new float[3], u = new float[3], v = new float[3];
    final float[] curve = new float[33 * 3], joints = new float[14 * 3];
    final float[][] w = new float[24][6];
}
