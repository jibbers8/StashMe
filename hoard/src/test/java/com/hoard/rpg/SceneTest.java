package com.hoard.rpg;

import com.hoard.rpg.story.Scene;

import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class SceneTest {
    @Test
    public void allOfThemCanBeRead() {
        int n = 0;
        File[] all = new File(getClass().getResource("/assets/hoard/words/scenes").getPath()).listFiles();
        for (File f : all) if (f.getName().endsWith(".txt")) {
            Scene s = Scene.of(f.getName().substring(0, f.getName().length() - 4));
            assertTrue(f + " is empty", s.steps.size() > 0);
            assertTrue(f + " goes on for " + s.long_, s.long_ < 90);
            for (Scene.Step o : s.steps) if (o.verb.equals("title")) assertTrue(f + " announces " + o.word(0), Lord.of(o.word(0)) != null);
            n++;
        }
        assertTrue("there are scenes", n > 0);
    }

    @Test
    public void oneThingAfterAnother() {
        Scene s = Scene.of("shot face hald for 2; say hald \"Sit; down.\" for 1.5; go 1 2 ~.3 -> me for 3; dark 1");
        assertEquals(4, s.steps.size());
        assertEquals("Sit; down.", s.steps.get(1).said.get(0));
        assertEquals(3.5f, s.steps.get(2).at, .001);
        assertEquals(6.5f, s.steps.get(3).at, .001);
        Scene.Where w = new Scene.Where(s.steps.get(2).head);
        assertTrue(w.eyes && w.who.equals("here") && w.ahead == 1 && w.up == .3);
    }

    @Test
    public void whatIsWrongIsSaid() {
        for (String s : new String[]{"shout hald \"hey\"", "shot nose hald", "cam 1 2 3", "say hald hello", "go 1 x 3 -> me", "say hald \"hello", "shot over me for 2"}) {
            try {
                Scene.of(s);
            } catch (IllegalArgumentException e) {
                continue;
            }
            fail(s);
        }
    }
}
