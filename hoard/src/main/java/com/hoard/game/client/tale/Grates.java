package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Terrain;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;

import java.util.ArrayList;
import java.util.List;

/** Candles in the hearths, for as long as nobody in the country has a fire but House Marrow. {@code engine/gl/Fires} draws what burns there afterwards. */
final class Grates implements Eyes.Prop {
    private static final double SEEN = 46;
    private final List<Stage.Actor> all = new ArrayList<Stage.Actor>();
    private Places of;

    static void register() {
        Eyes.PROPS.add(new Grates());
    }

    private void stand(Places places) {
        of = places;
        all.clear();
        for (Places.Place p : places.all) {
            if (!p.name.equals("fire") || p.size < .8f || Terrain.kept((int) p.x, (int) p.z) || Hoard.land().surface.kind((int) p.x, (int) p.z) == Terrain.COLD) continue;
            Stage.Actor a = new Stage.Actor(new Pose(Props.of("grate")).clear().settle());
            a.scale = Math.min(1.25f, .8f + .25f * p.size);
            all.add(a.at(p.x, p.y - .2, p.z, 0));
        }
    }

    @Override
    public void set(Stage s, float partial) {
        if (of != Hoard.places()) stand(Hoard.places());
        // They are snuffed in the moment the wood catches.
        if (s.fires > .3f || Ours.TALE.flag("freed.kiln")) return;
        for (Stage.Actor a : all) if ((a.x - s.x) * (a.x - s.x) + (a.z - s.z) * (a.z - s.z) < SEEN * SEEN) s.actors.add(a);
    }
}
