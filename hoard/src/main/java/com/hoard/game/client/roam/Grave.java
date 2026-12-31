package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Somebody has been busy. It has our name on it, and tomorrow's date. It always has. */
final class Grave extends Aside {
    private Stuff words;

    Grave() {
        super("grave");
        finds = 7;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.grave.stone") != null;
    }

    @Override
    void set() {
        Places.Place m = spot("aside.grave.stone");
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.add(java.util.Calendar.DATE, 1);
        String[] months = {"JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE", "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"};
        words = new Stuff("stone:" + net.minecraft.client.Minecraft.getMinecraft().thePlayer.getName().toUpperCase() + ":" + c.get(java.util.Calendar.DATE) + " " + months[c.get(java.util.Calendar.MONTH)], m.x, m.y, m.z, m.yaw);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat == 1 && when(2.2, dt)) Passing.cue("odd");
        if (beat == 1 && when(3.4, dt)) finish();
        if (beat == 1 && t > 4) beat(0);
    }

    @Override
    void show(Stage s, float dt) {
        words.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        // Down in it, of course. Everybody would.
        return !done && beat == 0 && Math.hypot(p.posX - x, p.posZ - z) < 1.6 && p.posY < words.y - 1 ? "See if it fits" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        p.rotationPitch = -80;
        com.hoard.game.client.ui.Glass.say("It fits.");
        beat(1);
    }
}
