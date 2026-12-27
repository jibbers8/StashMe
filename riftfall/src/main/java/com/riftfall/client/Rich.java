package com.riftfall.client;

import net.minecraft.client.gui.FontRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Rules text with its numbers and named effects picked out in colour, so a card can be read by skimming. It is broken
 * into lines once, at a width, and costs nothing to draw after that.
 */
final class Rich {
    static final float LINE = 9.5f;
    private static final String[] WORDS = {"burn", "chill", "freez", "frozen", "lightning", "bolt", "bleed", "hex", "crit", "shield"};
    private static final int[] COLORS = {0xF08A50, 0x9CCBD9, 0x9CCBD9, 0x9CCBD9, 0xE9CF5B, 0xE9CF5B, 0xE06A58, 0xB5A8D2, Draw.BRASS, 0x8FB9C4};
    private static final int PLAIN = -1;

    private static final class Piece {
        final String text;
        final int line, color;
        final float x;

        Piece(String text, int line, float x, int color) {
            this.text = text;
            this.line = line;
            this.x = x;
            this.color = color;
        }
    }

    private final List<Piece> pieces = new ArrayList<Piece>();
    private int lines;

    /** width is what the text may take up once it is drawn at this scale. Each string starts a line of its own. */
    Rich(List<String> text, float width, float scale) {
        for (int i = 0; i < text.size(); i++) add(text.get(i), Math.max(24, width / scale));
    }

    int lines() {
        return lines;
    }

    float height(float scale) {
        return lines * LINE * scale;
    }

    private void add(String s, float width) {
        FontRenderer f = Draw.font();
        float x = 0, space = f.getCharWidth(' ');
        lines++;
        // A weapon's own tooltip comes with vanilla's color codes, which last until the next one and not just for a word.
        String code = "";
        for (String word : s.split(" ")) {
            if (word.isEmpty()) continue;
            int mark = word.lastIndexOf('\u00a7');
            if (mark < 0 && color(word) == PLAIN) word = code + word;
            else if (mark >= 0 && mark + 1 < word.length()) code = word.substring(mark, mark + 2);
            boolean worse = word.indexOf('<') > 0;
            if (worse) word = word.replace('<', '>');
            int arrow = word.indexOf('>');
            // An old number and the new one, which reads better with an arrow between them. "<" marks a change for the worse.
            String shown = arrow > 0 ? word.replace('>', '\u00bb') : word;
            float w = f.getStringWidth(shown);
            if (x > 0 && x + space + w > width) {
                lines++;
                x = 0;
            } else if (x > 0) x += space;
            int end = shown.length();
            while (end > 0 && ".,:;".indexOf(shown.charAt(end - 1)) >= 0) end--;
            if (arrow > 0 && arrow < end) {
                x = put(shown.substring(0, arrow), x, Draw.ASH);
                x = put(shown.substring(arrow, arrow + 1), x, Draw.ASH);
                x = put(shown.substring(arrow + 1, end), x, worse ? 0xE08A78 : Draw.VERDIGRIS_LIGHT);
            } else x = put(shown.substring(0, end), x, color(shown.substring(0, end)));
            if (end < shown.length()) x = put(code + shown.substring(end), x, PLAIN);
        }
    }

    private float put(String s, float x, int color) {
        if (s.isEmpty()) return x;
        pieces.add(new Piece(s, lines - 1, x, color));
        return x + Draw.font().getStringWidth(s);
    }

    private static int color(String w) {
        if (w.isEmpty()) return PLAIN;
        char c = w.charAt(0);
        if (c >= '0' && c <= '9' || (c == '+' || c == '-') && w.length() > 1) return Draw.BRASS;
        String low = w.toLowerCase(Locale.ENGLISH);
        for (int i = 0; i < WORDS.length; i++) if (low.startsWith(WORDS[i])) return COLORS[i];
        return PLAIN;
    }

    /** Draws at most this many lines, all in the one colour if flat. Returns the y below the last. */
    float draw(float x, float y, float scale, int rgb, boolean flat, int most) {
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (p.line < most) Draw.text(p.text, x + p.x * scale, y + p.line * LINE * scale, scale, flat || p.color == PLAIN ? rgb : p.color, 1f);
        }
        return y + Math.min(lines, most) * LINE * scale;
    }
}
