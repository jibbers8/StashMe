package com.hoard.rpg;

import com.hoard.rpg.Siege.Stage;
import com.hoard.rpg.story.Tale;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class SiegeTest {
    private static final String[] WON = {"sorrel.spared", "felled.hald", "dead.sworn", "kiln.loose"};

    private static Tale tale(String... flags) {
        Tale t = new Tale();
        for (String f : flags) t.raise(f);
        return t;
    }

    @Test
    public void everybodyInItIsSomebody() {
        for (Stage s : Stage.values())
            for (int n = 1; n <= 4; n++) {
                for (String k : Siege.ours(s, tale(WON))) assertTrue(k, Foe.known(k));
                for (String[] w : Siege.waves(s, n)) for (String k : w) assertTrue(k, Foe.known(k));
                for (int i = 0; i < Siege.ladders(s, n); i++) for (String k : Siege.crew(s, i)) assertTrue(k, Foe.known(k));
            }
    }

    @Test
    public void whoeverOneHasWonIsThereAndNobodyElse() {
        for (Stage s : new Stage[]{Stage.NIGHT, Stage.WALL, Stage.GATE, Stage.COURT}) {
            List<String> none = Siege.ours(s, tale()), all = Siege.ours(s, tale(WON));
            for (String k : none) assertTrue(k, k.startsWith("crown"));
            assertTrue(s + ": " + all, all.size() > none.size() && all.size() <= Siege.MOST);
            assertFalse(Siege.ours(s, tale("sorrel.hanged")).toString().contains("leaving"));
            assertTrue(s.name(), Siege.ours(s, tale("dead.sworn")).contains("fenn knight"));
        }
    }

    @Test
    public void whereOnePutThemTheyAre() {
        assertTrue(Siege.ours(Stage.COURT, tale("sorrel.spared", "felled.hald", "plan.court")).size() > Siege.ours(Stage.COURT, tale("sorrel.spared", "felled.hald", "plan.wall")).size());
        assertTrue(Siege.ours(Stage.WALL, tale("sorrel.spared", "felled.hald", "plan.wall")).size() > Siege.ours(Stage.WALL, tale("sorrel.spared", "felled.hald", "plan.court")).size());
    }

    @Test
    public void moreOfUsMeansMoreOfThemButNeverACrowd() {
        for (Stage s : Stage.values())
            for (int n = 1; n < 4; n++) {
                assertTrue(Siege.atOnce(s, n + 1) > Siege.atOnce(s, n));
                assertTrue(Siege.atOnce(s, 4) + Siege.MOST <= 24);
            }
    }

    @Test
    public void theQuestFindsItsStage() {
        assertNull(Siege.at(0));
        assertNull(Siege.at(1));
        assertEquals(Stage.NIGHT, Siege.at(2));
        assertEquals(Stage.GATE, Siege.at(3));
        assertEquals(Stage.COURT, Siege.at(4));
        assertEquals(Stage.HALL, Siege.at(5));
        assertNull(Siege.at(6));
        assertNull(Siege.at(-1));
    }

    @Test
    public void allOfThemAreLitBeforeTheFirstLadder() {
        assertEquals(0, Siege.lit(0, 0), 0);
        assertEquals(1, Siege.lit(73, Siege.NIGHT), .01);
        assertTrue(Siege.left(0) > 100 && Siege.left(Siege.NIGHT) == 0);
    }
}
