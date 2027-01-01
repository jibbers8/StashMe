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
            // What they stuck in the ground before our gate, and did not come back for.
            case "siege": return f.flag("done:siege") ? NOBODY : new House[]{House.GILDED};
            default: return NOBODY;
        }
    }

    /** Where it sits, in the land's own marks: the last that is there is the one. */
    public static String[] marks(House h) {
        switch (h) {
            case CROWN: return new String[]{"region highwick"};
            case MARROW: return new String[]{"lair kiln", "seat hald"};
            case FENN: return new String[]{"lair dirge", "seat fenn"};
            case LEAVINGS: return new String[]{"camp rustwood 1", "seat sorrel"};
            case GILDED: return new String[]{"lair vesper", "seat amaranth"};
            default: return new String[0];
        }
    }

    /** Whether nobody of that house sits there any longer. Kilnhall has Runa, and a captain who is paid has his coat. */
    public static boolean fallen(House h, Facts f) {
        return h == House.FENN ? f.flag("felled.fenn") : h == House.LEAVINGS ? f.flag("felled.sorrel") && !f.flag("sorrel.spared") : h == House.GILDED && (f.flag("felled.amaranth") || f.flag("dawn"));
    }

    /** How it stands with a house, in a line, as he would put it in his journal. */
    public static String says(House h, Facts f) {
        switch (h) {
            case CROWN:
                return f.flag("crown.mine") ? "I sit there. It is a hard chair." : f.flag("crown.maud") ? "Queen Maud sits. I stand by her." : f.flag("crown.none") ? "An empty chair, and everybody argues." : "Queen Maud. Four thousand candles.";
            case MARROW: return f.flag("felled.hald") ? "Runa has the keys." : "Lord Hald. He takes knees for coal.";
            case FENN: return f.flag("felled.fenn") ? "Nobody is at the table." : "Lord Edric, who drowned and did not stop.";
            case LEAVINGS:
                return f.flag("sorrel.hanged") ? "The Captain hangs. His men went home." : f.flag("sorrel.spared") ? "The Captain is on our wall, and paid." : "Captain Sorrel, who walked off the wall.";
            case GILDED: return fallen(h, f) ? "Nobody sits there any more." : f.flag("done:siege") ? "Amaranth. He was Prince Alder." : "Gold, and nobody in it. So they say.";
            default: return "";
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
