package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.game.client.Music;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Window;

import net.minecraft.client.Minecraft;

/** How it begins: a line in the dark, the evening, and then us, getting up out of the road. Any key and it is over. */
final class Opening implements Hold.Scene {
    private static final float DARK = 2.6f, LOOK = 4.4f, ALL = DARK + LOOK;
    private float t;
    private boolean told;

    private final long began = System.nanoTime();

    static void begin() {
        com.hoard.game.client.ui.Curtain.lift();
        Hold.take(new Opening());
    }

    @Override
    public void look(Stage s, float step) {
        t += step;
        // The line stays until there is something to open one's eyes to.
        if (t > 1.4f && t - step <= 1.4f && !com.hoard.game.client.Eyes.shut && !com.hoard.game.client.Eyes.built() && System.nanoTime() - began < 15e9) t = 1.4f;
        float k = Math.max(0, Math.min(1, (t - DARK) / LOOK)), e = Camera.smooth(k);
        // Sir Osric first; and then what there is instead of him.
        com.hoard.engine.land.Places.Place knight = com.hoard.game.Hoard.places().one("kit knight");
        if (knight != null) {
            float to = (float) Math.toDegrees(Math.atan2(-(knight.x - s.x), knight.z - s.z));
            s.yaw += net.minecraft.util.MathHelper.wrapAngleTo180_float(to - s.yaw) * (1 - Camera.smooth((k - .32f) / .6f)) * .85f;
        }
        double yaw = Math.toRadians(s.yaw);
        // On our back in the road, the sky first; then up, and the vale comes over the edge of the hill.
        double back = Camera.clear(s.x, s.y, s.z, s.x + Math.sin(yaw) * 2.4, s.y - .6, s.z - Math.cos(yaw) * 2.4);
        double away = Math.min(back, 2.2) * (1 - e);
        s.x += Math.sin(yaw) * away;
        s.z -= Math.cos(yaw) * away;
        s.y -= 1.12 * (1 - Camera.smooth((k - .3f) / .7f));
        s.pitch += -24 * (1 - Camera.smooth(k / .45f)) + 9 * (float) Math.sin(Math.min(1, k / .7f) * Math.PI);
        s.roll += 13 * (1 - e) + (float) Math.sin(k * Math.PI * 3) * 1.4f * (1 - k);
        s.fov += 8 * (1 - e);
        // Eyes: open a crack, shut again, open.
        float lids = t < DARK ? 1 : Math.max(0, Math.max(1 - (t - DARK) * 2.6f, (float) Math.sin(Math.max(0, Math.min(1, (t - DARK - .5f) / .55f)) * Math.PI) * .85f));
        s.dark = Math.max(s.dark, lids);
        s.hands.clear();
        s.bars = 1 - Camera.smooth((k - .75f) / .25f);
    }

    @Override
    public void draw(Window w, float step) {
        String a = "It has been evening for eleven years.";
        float in = Math.max(0, Math.min(1, Math.min((t - .25f) * 2.4f, (DARK + .3f - t) * 2.2f)));
        if (in > 0) Letters.QUILL.middle(w, a, w.wide / 2, w.high / 2 - 8, Inks.alpha(Inks.PALE, in));
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        // Whoever wants to be off, may be.
        if (t > .6f && t < ALL - .8f && (mc.gameSettings.keyBindForward.isKeyDown() || mc.gameSettings.keyBindJump.isKeyDown() || mc.gameSettings.keyBindAttack.isKeyDown() || org.lwjgl.input.Mouse.isButtonDown(0)) && t < DARK + 1) t = Math.max(t, DARK + LOOK * .55f);
        if (!told && t > ALL - .3f) {
            told = true;
            Glass.say("Sir Osric said to stay with the horses. There aren't any horses.");
        }
    }

    @Override
    public boolean over() {
        return t >= ALL;
    }
}
