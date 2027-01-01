package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.game.client.Music;
import com.hoard.game.client.ui.Window;

/** She has let go of it, and the sun goes down. Then it is dark, and there is somebody at home who has to be told. */
final class Nightfall extends Freed {
    private static final float SUNSET = 12, NIGHT = 11;
    private final Shot sea, sky;
    private boolean out;

    Nightfall() {
        super("vesper");
        sea = Ending.shot("sight sea", 90, 3, .5f);
        sky = Ending.shot("sight vale", 92, -34, 3);
        shots.clear();
    }

    @Override
    public void look(Stage s, float step) {
        hurry(step);
        s.hands.clear();
        s.roll = s.hurt = s.grey = 0;
        s.bars = 1;
        float dark;
        if (t < SUNSET) {
            Sky.night = Camera.smooth(t / (SUNSET + 2)) * .8f;
            Ending.from(s, sea, t / SUNSET, 3, 1);
            dark = Math.max(1 - t * .7f, (t - SUNSET + 1.2f) / 1.2f);
        } else {
            float k = (t - SUNSET) / NIGHT;
            Sky.night = .8f + .2f * Camera.smooth(k * 2);
            Ending.from(s, sky, k, 16, .5f);
            dark = Math.max(1 - (t - SUNSET) / 1.6f, (t - SUNSET - NIGHT + 1.4f) / 1.4f);
        }
        s.dark = Math.max(0, Math.min(1, dark));
    }

    @Override
    public void draw(Window w, float step) {
        int y = w.high - w.high / 4;
        Ending.line(w, "She let go of it, and it went down, the way it used to.", Ending.about(t, 3, 9), y);
        Ending.line(w, "Nobody under twelve had ever seen the dark. Nobody knew what to say to them.", Ending.about(t, SUNSET + 2, SUNSET + NIGHT - 1), y);
        hint(w, t > 1 && t < 6);
    }

    @Override
    protected void end() {
        if (out) return;
        out = true;
        Sky.coming = "";
        up();
        Music.only(null);
    }

    @Override
    public boolean over() {
        return t > SUNSET + NIGHT;
    }
}
