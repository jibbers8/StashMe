package com.hoard.rpg;

import com.hoard.rpg.story.Facts;

/**
 * Who holds a place, as the story stands, and so whose cloth hangs there. A mark in the land says {@code banner <seat> <how>}, and how is hang,
 * pole, fly or shield. Where two hold it together they hang by turns.
 */
public final class Holds {
    private static final House[] NOBODY = {};

    private Holds() {
    }

    /** The houses whose cloth hangs at this seat, by turns; none if nobody holds it any longer. */
    public static House[] of(String seat, Facts f) {
        switch (seat) {
            case "highwick": case "throne":
                // After the last page it is whoever sits there. An empty seat has no cloth over it, and nobody minds.
                if (f.flag("crown.mine")) return new House[]{House.OURS};
                if (f.flag("crown.none")) return seat.equals("throne") ? NOBODY : new House[]{House.CROWN};
                return new House[]{House.CROWN};
            case "wall": return wall(f);
            case "kilnhall":
                // Runa keeps the door and the name. What hangs beside it is the other half of a bargain.
                return f.flag("felled.hald") ? new House[]{House.MARROW, House.CROWN} : new House[]{House.MARROW};
            case "sallows": return f.flag("felled.fenn") || f.flag("freed.dirge") ? NOBODY : new House[]{House.FENN};
            case "rustwood":
                if (!f.flag("felled.sorrel")) return new House[]{House.LEAVINGS};
                return f.flag("sorrel.spared") ? new House[]{House.CROWN, House.LEAVINGS} : NOBODY;
            case "westering": return f.flag("felled.amaranth") || f.flag("dawn") ? NOBODY : new House[]{House.GILDED};
            default: return NOBODY;
        }
    }

    /** Everybody one has won, beside one on the wall. */
    private static House[] wall(Facts f) {
        java.util.List<House> l = new java.util.ArrayList<House>();
        l.add(f.flag("crown.mine") ? House.OURS : House.CROWN);
        if (f.flag("sorrel.spared")) l.add(House.LEAVINGS);
        if (f.flag("felled.hald")) l.add(House.MARROW);
        return l.toArray(new House[0]);
    }
}
