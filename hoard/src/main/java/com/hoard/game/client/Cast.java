package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.EntityFoe;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Puts everybody who is in the world on the stage. (Stand-ins.) */
final class Cast {
    private Cast() {
    }

    private static Model model;

    static Model stand() {
        if (model != null) return model;
        model = new Model("stand-in", 16);
        Paint skin = (f, x, y, z, u, v, w, h) -> (x * 7 + y * 13 + z * 5 & 7) == 0 ? 0xFF5E7A3A : 0xFF6F8F45, rag = (f, x, y, z, u, v, w, h) -> (y & 3) == 0 ? 0xFF4A3426 : 0xFF5C4230;
        Model.Bone hip = model.root("hip", 0, 9, 0);
        Model.Bone chest = hip.box(-4, 0, -3, 8, 3, 6, rag).bone("chest", 0, 3, 0).box(-5, 0, -3, 10, 7, 6, rag);
        chest.bone("head", 0, 7, -1).box(-4, 0, -5, 8, 7, 8, (f, x, y, z, u, v, w, h) -> f == Paint.NORTH && v == 3 && (u == 1 || u == 6) ? 0x80FFD040 : skin.at(f, x, y, z, u, v, w, h))
                .box(4, 3, -1, 4, 2, 1, skin).box(-8, 3, -1, 4, 2, 1, skin);
        for (int i = -1; i <= 1; i += 2) {
            chest.bone(i < 0 ? "armL" : "armR", i * 6.5, 6, 0).box(-1.5, -9, -1.5, 3, 10, 3, skin);
            hip.bone(i < 0 ? "legL" : "legR", i * 2.5, 0, 0).box(-1.5, -9, -1.5, 3, 9, 3, rag);
        }
        return model.done();
    }

    static void fill(Stage s, World w, float partial) {
        for (Entity e : w.loadedEntityList) {
            if (!(e instanceof EntityFoe)) continue;
            EntityFoe f = (EntityFoe) e;
            Pose p = new Pose(stand());
            float walk = f.limbSwing - f.limbSwingAmount * (1 - partial), much = Math.min(1, f.limbSwingAmount) * 45;
            p.turn("legL", Math.sin(walk * .9) * much, 0, 0).turn("legR", -Math.sin(walk * .9) * much, 0, 0).turn("armL", -Math.sin(walk * .9) * much, 0, 0).turn("armR", Math.sin(walk * .9) * much, 0, 0);
            p.settle();
            Stage.Actor a = new Stage.Actor(p).at(f.lastTickPosX + (f.posX - f.lastTickPosX) * partial, f.lastTickPosY + (f.posY - f.lastTickPosY) * partial,
                    f.lastTickPosZ + (f.posZ - f.lastTickPosZ) * partial, f.renderYawOffset);
            a.flash = f.hurtTime > 5 ? .8f : 0;
            a.gone = f.deathTime > 0 ? Math.min(1, (f.deathTime + partial) / 18) : 0;
            s.actors.add(a);
        }
    }
}
