package com.hoard.engine.gl;

/** How much work the picture may be, for the options menu. Everything here can be changed while playing; what the card cannot do is left out by itself. */
public final class Quality {
    /** What was last asked of {@link #all}, or -1 if nobody has said yet: then the renderer picks what suits the machine. */
    int level = -1;
    /** 0 none but what is baked into the land, 1 near and soft, 2 near and far, fine enough for single pixels, 3 the same and far as well. Rich only. */
    public int shadows = 2;
    /** 0 sky only, 1 the land is mirrored in still water. Rich only. */
    public int water = 1;
    /** Mist lying in the low ground, with the sun coming through it. Rich only. */
    public boolean mist = true;
    /** Light spilling from what is bright. Rich only. */
    public boolean bloom = true;
    /** 0 jagged, 1 smoothed after drawing, 2 or 4 that many samples a pixel as well. */
    public int smooth = 4;
    /** How big the picture is before it is stretched to fit, .5 to 1. Rich only, unless it is as small as that. */
    public float scale = 1;
    /** Blocks we can see across at full height: 1536 is everything. */
    public float far = 1536;
    /** How far things keep all their blocks, 1 is usual. */
    public float detail = 1;

    /** All of it at once: 0 low, 1 middle, 2 high. */
    public Quality all(int level) {
        this.level = level;
        shadows = level;
        water = level > 0 ? 1 : 0;
        mist = level > 0;
        bloom = true;
        smooth = level == 0 ? 1 : level == 1 ? 2 : 4;
        scale = level == 0 ? .75f : 1;
        far = level == 0 ? 768 : 1536;
        detail = level == 0 ? .6f : level == 1 ? .85f : 1;
        return this;
    }

    /** Next to nothing: for a machine that cannot even do the least of {@link #all}. But the castle stays where it is on the horizon: in its coarsest cubes the far land costs next to nothing, and it is what one walks by. */
    public Quality bare() {
        shadows = water = smooth = 0;
        mist = bloom = false;
        scale = .5f;
        far = Math.min(far, 448);
        detail = .25f;
        return this;
    }

    /** Low where there is no graphics card at work at all, high where there is a good one, otherwise the middle. -Dhoard.quality=0, 1 or 2 has the last word. */
    static int usual() {
        Integer told = Integer.getInteger("hoard.quality");
        if (told != null) return Math.max(0, Math.min(2, told));
        String card = String.valueOf(org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER)).toLowerCase(java.util.Locale.ROOT);
        if (card.contains("llvmpipe") || card.contains("softpipe") || card.contains("swiftshader") || card.contains("gdi generic") || card.contains("basic render")) return 0;
        return usual(card);
    }

    /** By the name the card gives itself, in small letters. */
    static int usual(String card) {
        if (card.contains("intel") && !card.contains("arc")) return card.contains("iris") || card.contains("xe") ? 1 : 0;
        // Those that are part of the processor say "graphics" and no number of a card of their own, or a small one ("vega 8", "780m").
        if (card.contains("radeon") && card.contains("graphics") && !card.matches(".*\\b(rx|pro|r9|hd) ?\\w*\\d.*") || card.contains("arc(tm) graphics") || card.contains("radeon") && card.matches(".*\\b\\d{3}m\\b.*")) return 1;
        // And the small old ones.
        if (card.matches(".*geforce (gt|mx) ?\\d.*")) return 1;
        return 2;
    }
}
