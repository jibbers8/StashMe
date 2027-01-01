package com.hoard.engine.land;

/** Something with cells in it, whether it is still being made ({@link Volume}) or has been baked ({@link LandFile}). */
public interface Land {
    int SIZE = 1024, HEIGHT = 256, SEA = 62;
    /** Nobody on foot comes nearer than this to where the map ends. */
    int EDGE = 5;

    /** What is here: a {@link Vox} in the low byte and a {@link Form} in the next. Air outside. */
    int cell(int x, int y, int z);

    /**
     * How it is lit, four bits each: evening sun, sky, red, green, blue, and the sun of the morning that comes at the end. Only kept
     * for cells next to something, which is all that is ever drawn. Anywhere else, ask {@link Light}.
     */
    int light(int x, int y, int z);
}
