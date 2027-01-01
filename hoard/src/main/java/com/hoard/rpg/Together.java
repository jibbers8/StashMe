package com.hoard.rpg;

/** What one of us has left on a foe and another sets off: it is more than either could have done. */
public final class Together {
    /** So many times as far and as hard as alone; on the one it was on, so much more; and what each of the two gets for it. */
    public static final float REACH = 1.5f, HARM = 1.5f, MORE = 16, FOCUS = 8;

    private Together() {
    }

    /** Names, or null for nobody in particular. */
    public static boolean is(String left, String set) {
        return left != null && set != null && !left.equals(set);
    }
}
