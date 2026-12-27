package com.riftfall.run;

import com.riftfall.core.Fx;
import com.riftfall.net.Net;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

/** Asks every player in a run to draw something. Set what matters and call {@link #send}. */
final class Show {
    private final Run run;
    private final NBTTagCompound t = new NBTTagCompound();

    private Show(Run run, Fx kind, double x, double y, double z) {
        this.run = run;
        t.setByte("k", (byte) kind.ordinal());
        t.setFloat("x", (float) x);
        t.setFloat("y", (float) y);
        t.setFloat("z", (float) z);
    }

    static Show at(Run run, Fx kind, double x, double y, double z) {
        return new Show(run, kind, x, y, z);
    }

    /** On the floor under a point. */
    static Show ground(Run run, Fx kind, double x, double z) {
        return new Show(run, kind, x, run.floorY(x, z), z);
    }

    /** At someone, and moving with them. */
    static Show on(Run run, Fx kind, Entity e) {
        Show f = new Show(run, kind, e.posX, e.posY, e.posZ);
        f.t.setInteger("e", e.getEntityId());
        return f;
    }

    Show size(double a, double b) {
        t.setFloat("a", (float) a);
        t.setFloat("b", (float) b);
        return this;
    }

    Show facing(float yaw, float pitch) {
        t.setFloat("yaw", yaw);
        t.setFloat("pitch", pitch);
        return this;
    }

    Show to(double x, double y, double z) {
        t.setFloat("bx", (float) x);
        t.setFloat("by", (float) y);
        t.setFloat("bz", (float) z);
        return this;
    }

    Show ticks(int n) {
        t.setShort("t", (short) n);
        return this;
    }

    Show color(int rgb) {
        t.setInteger("c", rgb);
        return this;
    }

    void send() {
        for (RunPlayer p : run.present()) Net.send(p.entity(), Net.FX, t);
    }
}
