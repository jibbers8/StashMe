package com.hoard.engine.glass;

/** One thing that can be set: either one of a few names, or somewhere between none and all. */
public abstract class Option {
    public final String id, label, says;
    /** What it can be, or null if it is a slider. */
    public final String[] names;

    protected Option(String id, String label, String says, String... names) {
        this.id = id;
        this.label = label;
        this.says = says;
        this.names = names.length == 0 ? null : names;
    }

    /** Which of the names, or 0 to 1. */
    public abstract float get();

    public abstract void set(float v);

    /** What it is for, in a line. */
    public String says() {
        return says;
    }

    /** What a slider says beside itself. */
    public String shown() {
        return Math.round(get() * 100) + "";
    }
}
