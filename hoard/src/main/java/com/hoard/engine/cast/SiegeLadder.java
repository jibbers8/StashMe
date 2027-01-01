package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Pose;

/** Nine blocks of somebody's roof beams, with gold hooks on it. It comes up out of the dark by itself, as it seems from above, and lays its chin on the wall. The ground is where its feet are; who holds it there one does not see. */
public final class SiegeLadder extends Body {
    private final int pole;

    public SiegeLadder() {
        super("siege ladder");
        com.hoard.engine.model.Model.Bone b = model.root("hip", 0, 0, 0);
        pole = b.index;
        Coat wood = Coat.wood(Coat.ramp(0x6E5038)), iron = Coat.plate(Gilded.GOLD);
        int tall = 164;
        for (int i = -1; i <= 1; i += 2) {
            for (int y = 0; y < tall; y += 41) b.box(i * 7 - 1, y, -1, 2, 41, 3, (y / 41 + i) % 2 == 0 ? wood : wood.shade(-1));
            b.box(i * 7 - 1.5, tall - 3, -9, 3, 3, 12, iron).box(i * 7 - 1.5, tall - 9, -9, 3, 7, 2, iron);
            b.box(i * 7 - 1.5, 0, -1.5, 3, 4, 4, iron.shade(-1));
        }
        for (int y = 6; y < tall - 4; y += 9) b.box(-7, y, 0, 14, 2, 2, y % 27 == 6 ? wood.shade(1) : wood);
        for (int y = 30; y < tall; y += 48) b.over(-8.5, y, -1.5, 3, 4, 4, .2, Coat.cloth(Gilded.WINE)).over(5.5, y + 6, -1.5, 3, 4, 4, .2, Coat.cloth(Gilded.WINE));
        model.mark("tip", b, 0, tall, 0);
        ready();
        size = new Size(1, 10.2, 9).part("hip", -9, 0, -3, 18, tall, 6, 1);
        act(new Act("raise", .1, .2, 1.6, 0, 0)).holds(.001, .02).key(.001, 'l', "hip 74 0 0").key(.7, 's', "hip 34 0 0").key(1.3, 'i', "hip -3 0 0").key(1.42, 'o', "hip 1.4 0 0").key(1.58, 's', "hip 0 0 0");
    }

    /** It leans. */
    @Override
    protected void live(Pose p, Motion m, State s) {
        turn(p, pole, -7, 0, 0);
    }

    /** Struck at the top, it rocks, and everybody on it says something. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        turn(p, pole, 3 * m.struck, 0, wave(m.struck * 2) * 2.4 * m.struck);
    }
}
