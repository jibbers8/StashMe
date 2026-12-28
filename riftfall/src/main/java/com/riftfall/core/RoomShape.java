package com.riftfall.core;

/** Every place a room can be. Half extents are given for the long axis first; see {@link RoomPlan} for the plans. */
public enum RoomShape {
    // The Undercroft
    WELL(16, 16), DROWNED_NAVE(16, 12), FALLEN_BELL(16, 16), BURIAL_STAIR(16, 15), RINGING_TOWER(16, 16),
    // The Casting Floor
    CASTING_PIT(16, 16), RUNNERS(16, 15), LADLE(16, 16), MOULD_YARD(16, 14), WEIGHHOUSE(16, 12),
    // The Belfry, Inverted
    BELL_FRAME(16, 16), STRIKE_WHEEL(16, 16), STANDING_WAVE(16, 16), SPIRE(16, 16), FALLEN_ROOF(16, 14),
    // One arena for each boss
    GRAVE_BOWL(17, 17), POURING_FLOOR(17, 17), INSIDE_THE_BELL(17, 17),
    // Quiet rooms
    SHAFT(8, 8), APSE(8, 7), FONT(10, 10), COUNTING_ROOM(8, 7), CUPOLA(8, 8), ASKEW(8, 8), HOLLOW(6, 6),
    // ---- the living city
    // The Sun Terraces
    SUNNING_COURT(16, 16), PARADE(16, 11), ARRAY(16, 16), HANGING_STEPS(16, 16), OLD_ONE(16, 16), CISTERN(16, 16),
    // and its quiet rooms
    LANDING(8, 8), LOCKERS(8, 7), FOUNTAIN(10, 10), KIOSK(8, 7), POTTING_SHED(7, 6), HELP_POINT(8, 8), KNOTHOLE(6, 6),
    // and what is at the bottom of them
    BOWLING_GREEN(17, 17),
    // Where everybody is between shifts. No floor has one.
    STAFF_ROOM(13, 14);

    public final int length, width;

    RoomShape(int length, int width) {
        this.length = length;
        this.width = width;
    }

    /** Whether it belongs to the living city, which is planned and drawn quite differently. */
    public boolean city() {
        return ordinal() >= SUNNING_COURT.ordinal();
    }

    /** Where there is fighting in the Sun Terraces. */
    static RoomShape[] terraces() {
        return new RoomShape[]{SUNNING_COURT, PARADE, ARRAY, HANGING_STEPS, OLD_ONE, CISTERN};
    }

    static RoomShape terrace(RoomType t) {
        switch (t) {
            case START: return LANDING;
            case TREASURE: return LOCKERS;
            case REST: return FOUNTAIN;
            case SHOP: return KIOSK;
            case FORGE: return POTTING_SHED;
            case SECRET: return KNOTHOLE;
            default: return HELP_POINT;
        }
    }

    /** Where the boss of a floor is met. */
    static RoomShape arena(int floor) {
        return floor == 0 ? BOWLING_GREEN : values()[GRAVE_BOWL.ordinal() + Scaling.act(floor)];
    }

    static RoomShape[] fights(int act) {
        RoomShape[] v = values(), out = new RoomShape[5];
        System.arraycopy(v, act * 5, out, 0, 5);
        return out;
    }

    static RoomShape quiet(RoomType t) {
        switch (t) {
            case START: return SHAFT;
            case TREASURE: return APSE;
            case REST: return FONT;
            case SHOP: return COUNTING_ROOM;
            case FORGE: return CUPOLA;
            case SECRET: return HOLLOW;
            default: return ASKEW;
        }
    }
}
