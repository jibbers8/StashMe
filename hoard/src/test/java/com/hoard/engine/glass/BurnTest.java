package com.hoard.engine.glass;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** A saved game is the one thing here that cannot be got back, so it must not go by a slip of the finger. */
public class BurnTest {
    private final List<Integer> burnt = new ArrayList<Integer>(), played = new ArrayList<Integer>();

    private TitleBoard board() {
        List<TitleBoard.Book> books = new ArrayList<TitleBoard.Book>();
        for (int i = 0; i < 3; i++) {
            TitleBoard.Book b = new TitleBoard.Book();
            b.empty = i == 2;
            b.dragon = "Ember";
            b.place = "The square";
            b.played = "2 hours";
            books.add(b);
        }
        TitleBoard b = new TitleBoard(books, new TitleBoard.Acts() {
            @Override
            public void play(int book) {
                played.add(book);
            }

            @Override
            public void burn(int book) {
                burnt.add(book);
            }

            @Override
            public void settings() {
            }

            @Override
            public void minecraft() {
            }

            @Override
            public void quit() {
            }

            @Override
            public int last() {
                return 0;
            }
        }).awake(true);
        b.host = new Board.Host() {
            @Override
            public void noise(String name, float volume, float pitch) {
            }

            @Override
            public void close() {
            }

            @Override
            public String key(String control) {
                return "E";
            }
        };
        return b;
    }

    private static float[] burn(Board b) {
        for (Object[] s : Ruler.spots(b)) if (((String) s[0]).startsWith("burn")) return new float[]{(Float) s[1], (Float) s[2]};
        throw new AssertionError("nothing to burn with");
    }

    private static void frames(Board b, Ruler r, float[] at) {
        for (int i = 0; i < 10; i++) b.frame(r, at[0], at[1], .05f);
    }

    @Test
    public void twoClicksInARowBurnNothing() throws Exception {
        TitleBoard b = board();
        Ruler r = new Ruler(427, 240);
        frames(b, r, new float[]{0, 0});
        float[] at = burn(b);
        b.click(at[0], at[1], 0);
        b.click(at[0], at[1], 0);
        frames(b, r, at);
        b.click(at[0], at[1], 0);
        // Nor does a key that is pressed over and over.
        b.use();
        assertEquals(0, burnt.size());
        Thread.sleep(1100);
        b.click(at[0], at[1], 0);
        assertEquals("one that was meant", 1, burnt.size());
        assertEquals(0, played.size());
    }

    @Test
    public void escapeThinksBetterOfIt() throws Exception {
        TitleBoard b = board();
        Ruler r = new Ruler(427, 240);
        frames(b, r, new float[]{0, 0});
        float[] at = burn(b);
        b.click(at[0], at[1], 0);
        Thread.sleep(1100);
        b.back();
        frames(b, r, at);
        b.click(at[0], at[1], 0);
        assertEquals("asked again from the beginning", 0, burnt.size());
    }
}
