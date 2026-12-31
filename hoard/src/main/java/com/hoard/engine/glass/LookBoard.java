package com.hoard.engine.glass;

/** The first thing the game ever asks: the same place seen both ways, side by side, and one of them to be picked. */
public final class LookBoard extends Board {
    public interface Pick {
        /** 0 for the left one, 1 for the right. */
        void pick(int side);
    }

    private final Pick pick;
    private final String[] names, says;
    private int picked = -1;
    private float since;

    public LookBoard(String left, String leftSays, String right, String rightSays, Pick pick) {
        names = new String[]{left, right};
        says = new String[]{leftSays, rightSays};
        this.pick = pick;
    }

    /** The two are the picture itself; this only tells them apart. */
    @Override
    public boolean halves() {
        return true;
    }

    /** It goes into the dark by itself. */
    @Override
    protected boolean bows() {
        return false;
    }

    @Override
    protected void draw() {
        if (time <= step) look("0");
        if (picked >= 0) {
            since += step;
            if (since > .55f) {
                pick.pick(picked);
                return;
            }
        }
        int mid = w / 2;
        for (int i = 0; i < 2; i++) {
            final int k = i;
            spot("" + i, i * mid, 0, mid, h, () -> {
                if (picked >= 0) return;
                picked = k;
                host.noise("ui.open", .8f, 1);
            });
            float warm = picked >= 0 ? picked == i ? 1 : 0 : warm("" + i);
            // The one that is not looked at waits in the dusk.
            c.fill(i * mid, 0, mid, h, Inks.alpha(Inks.NIGHT, .46f * (1 - warm)));
            int x = i * mid + mid / 2, y = h - 78 - Math.round(3 * warm);
            for (int j = 0; j < 8; j++) c.fill(i * mid, h - 88 + j * 11, mid, 11, Inks.alpha(Inks.NIGHT, .07f * j));
            Big.rimmed(c, names[i], x - Letters.QUILL.width(names[i]), y, warm > .5f ? Inks.FLAME : Inks.PALE);
            Letters.PLAIN.rimmed(c, says[i], x - Letters.PLAIN.width(says[i]) / 2f, y + 36, warm > .5f ? Inks.PALE : Inks.DIM);
        }
        c.fill(mid - 1, 0, 1, h, 0xFF17111A);
        c.fill(mid, 0, 1, h, Inks.PALE);
        String ask = "How would you like to see it?", later = "Settings can change it back at any time.";
        int len = Letters.QUILL.width(ask);
        for (int i = 0; i < 5; i++) c.fill(mid - len / 2 - 22 + i * 3, 13, len + 44 - i * 6, 21, 0x40120D16);
        Letters.QUILL.draw(c, ask, mid - len / 2, 16, Inks.PALE);
        Letters.PLAIN.rimmed(c, later, mid - Letters.PLAIN.width(later) / 2f, h - 16, Inks.DIM);
        if (time < 1) c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, 1 - time));
        if (picked >= 0) c.fill(0, 0, w, h, Inks.alpha(Inks.NIGHT, Math.min(1, since * 2)));
    }
}
