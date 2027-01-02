package com.hoard.game.client.tale;

/** How people sound when they talk, which is more a matter of murmuring than of words: one of a few throats, and how high. */
final class Voices {
    private Voices() {
    }

    static String of(String who) {
        if (who.startsWith("ghost.") || who.equals("hester") || who.equals("lord.fenn") || who.startsWith("fenn.") || who.equals("lord.dirge")) return "ghost";
        if (who.startsWith("goblin")) return "goblin";
        if (who.startsWith("child")) return "high";
        switch (who) {
            case "annis": case "queen": case "chandler": case "beekeeper": case "penn": case "sexton": case "smith": case "reeve": case "groom": case "runa": case "lord.kiln": case "picket": case "lord.orla":
                return "high";
            default:
                return who.startsWith("townswoman") ? "high" : "low";
        }
    }

    static float pitch(String who) {
        if (who.startsWith("child")) return 1.45f;
        switch (who) {
            case "queen": return .94f;
            case "smith": return .78f;
            case "sexton": case "penn": return .84f;
            case "chandler": return 1.12f;
            case "wizard": return 1.12f;
            case "ferryman": return .78f;
            case "innkeep": return .92f;
            case "ghost.queue": return 1.25f;
            case "pell": return 1.06f;
            case "runa": case "lord.kiln": return .74f;
            case "picket": return .82f;
            case "hester": case "lord.dirge": return 1.02f;
            case "townswoman 3": case "lord.orla": return .8f;
            case "wat": case "lord.sorrel": return 1.02f;
            case "lord.hald": return .6f;
            case "lord.fenn": return .84f;
            case "lord.amaranth": return .96f;
            case "fenn.aunt": return 1.12f;
            case "fenn.bride": return 1.3f;
            case "fenn.captain": return .74f;
            case "fenn.fiddler": return 1.04f;
            case "fenn.pedlar": return 1.2f;
            case "fenn.steward": return .9f;
            case "fenn.tides": return .98f;
            default: return .92f + (who.hashCode() & 15) / 15f * .18f;
        }
    }
}
