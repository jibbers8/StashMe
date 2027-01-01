package com.hoard.game.client.tale;

/** How people sound when they talk, which is more a matter of murmuring than of words: one of a few throats, and how high. */
final class Voices {
    private Voices() {
    }

    static String of(String who) {
        if (who.startsWith("ghost.")) return "ghost";
        if (who.startsWith("goblin")) return "goblin";
        if (who.startsWith("child")) return "high";
        switch (who) {
            case "queen": case "chandler": case "beekeeper": case "penn": case "sexton": case "smith": case "reeve": case "groom":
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
            default: return .92f + (who.hashCode() & 15) / 15f * .18f;
        }
    }
}
