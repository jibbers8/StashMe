package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LinesOfTest {
    private static final House[] ALL = {House.CROWN, House.MARROW, House.FENN, House.LEAVINGS, House.GILDED};

    /** Whoever can be there has something to say to everything that can happen to them, and it fits over a head. */
    @Test
    public void nobodyIsLeftWithoutAWord() {
        for (House h : ALL) for (String what : new String[]{"pass", "bride", "coffin", "ram", "home", "like", "cross", "hold", "draw", "terms", "yes", "turned", "bow", "won", "thanks", "caught", "take", "gift"}) {
            for (int n = -3; n < 9; n++) {
                String s = Lines.of(what, h, n);
                assertFalse(h + " has nothing to say to " + what, s.isEmpty());
                assertFalse(s, s.contains("(") || s.contains("{"));
                assertTrue(s, s.length() <= 96);
            }
        }
        for (String k : new String[]{"coat crown", "coat marrow", "coat leavings", "fetch leavings"}) assertTrue(k, Lines.of(k).size() > 1);
        for (String s : new String[]{"smith", "chandler", "innkeep"}) assertEquals(s, 1, Lines.of("dear " + s).size());
    }

    /** What is told is whole, and never that somebody has robbed himself. */
    @Test
    public void whatIsToldAtTheInnCanBeSaid() {
        for (News.Kind k : News.Kind.values()) for (House by : ALL) for (House to : ALL) for (int odd = 0; odd < 400; odd += 3) {
            boolean alone = k == News.Kind.COFFIN || k == News.Kind.OURS;
            if (alone != (by == to)) continue;
            String s = Lines.rumour(new News(k, by, to, odd % 5 == 0 ? null : Hold.values()[odd % 6], odd % 4 == 0 ? "" : "salt", 1, odd));
            assertFalse(k + "", s.isEmpty());
            assertFalse(s, s.contains("{") || s.contains("}") || s.contains("null"));
            assertTrue(s, s.length() <= 126);
            assertTrue(s, Character.isUpperCase(s.charAt(0)));
            if (alone) continue;
            for (House h : ALL) {
                int i = s.toLowerCase().indexOf(Lines.called(h).toLowerCase());
                assertFalse(s, i >= 0 && s.toLowerCase().indexOf(Lines.called(h).toLowerCase(), i + 3) >= 0);
            }
        }
    }
}
