package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

/** What is in our own hands. (A stand-in.) */
public final class Hands {
    private static Model sword;

    private static Model sword() {
        if (sword != null) return sword;
        Paint steel = (f, x, y, z, u, v, w, h) -> x == 0 ? 0xFFDCE4EC : (y & 7) == 3 ? 0xFF8E98A6 : 0xFFAEB8C4, grip = (f, x, y, z, u, v, w, h) -> (y & 1) == 0 ? 0xFF4A2E1E : 0xFF5E3C28, gold = (f, x, y, z, u, v, w, h) -> 0xFFC89A3C;
        sword = new Model("stand-in sword", 16);
        sword.root("grip", 0, 0, 0).box(-1, -3, -1, 2, 6, 2, grip).box(-4, 3, -1, 8, 2, 2, gold).box(-2, 5, -.5, 4, 18, 1, steel).box(-1, 23, -.5, 2, 2, 1, steel).box(-1.5, -5, -1.5, 3, 2, 3, gold);
        return sword.done();
    }

    static void fill(Stage s, float partial) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        float t = p.getSwingProgress(partial), k = (float) Math.sin(Math.sqrt(t) * Math.PI);
        Pose q = new Pose(sword());
        q.turn("grip", -20 - 70 * k, 0, 18 + 60 * k).settle();
        s.hands.add(new Stage.Actor(q).at(.55 - .45 * k, -.55 + .15 * k, -.9, 180));
    }
}
