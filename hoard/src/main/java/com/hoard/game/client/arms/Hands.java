package com.hoard.game.client.arms;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.arms.Sleeves;
import com.hoard.rpg.Weapon;

import java.util.List;

/** Puts both arms and whatever they hold on the stage, for a weapon of any family. */
public final class Hands {
    private Hands() {
    }

    /** more: how far a bow is drawn, or how hard a staff burns. */
    public static void fill(List<Stage.Actor> out, Rig rig, Weapon w, String armour, Hand right, Hand left, float more) {
        switch (w.family) {
            default:
                rig.held(out, 0, Arsenal.of(w.id), right, Rig.SIZE);
                rig.arm(out, Sleeves.of(armour, 1), right, 1);
                rig.held(out, 1, Arsenal.of("shield"), left, Rig.SIZE);
                rig.arm(out, Sleeves.of(armour, -1), left, -1);
        }
    }
}
