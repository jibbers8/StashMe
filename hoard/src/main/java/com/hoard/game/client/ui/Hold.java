package com.hoard.game.client.ui;

import com.hoard.engine.gl.Stage;

/** The moments the game takes hold of the camera: a talk, the opening, a hoard going home. One at a time. */
public final class Hold {
    /** Somebody who has hold of it. */
    public interface Scene {
        /** Every frame, after everybody is on the stage: move the eye, draw the bars. */
        void look(Stage s, float step);

        /** Over everything else on the glass. */
        void draw(Window w, float step);

        void tick();

        /** Whether it is over. */
        boolean over();
    }

    private static Scene now;

    /** Where the scene looked from in the last picture, or null if we have our own eyes. */
    public static double[] eye;

    /** Whom we have come to talk to, x y z, and where we stand ourselves, x z; or null while nobody is being talked to. */
    public static double[] talked;

    private Hold() {
    }

    public static void take(Scene s) {
        now = s;
    }

    public static void let() {
        now = null;
    }

    public static boolean on() {
        return now != null;
    }

    public static Scene now() {
        return now;
    }

    static void tick() {
        if (now == null) return;
        now.tick();
        if (now != null && now.over()) now = null;
    }

    static void draw(Window w, float step) {
        if (now != null) now.draw(w, step);
    }

    /** Called by the eyes, last. */
    public static void look(Stage s, float step) {
        eye = null;
        talked = null;
        if (now == null) return;
        now.look(s, step);
        eye = new double[]{s.x, s.y, s.z};
    }
}
