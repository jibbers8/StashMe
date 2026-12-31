package com.hoard.engine.glass;

/** The quill, twice the size. */
public final class Big {
    private Big() {
    }

    public static void draw(Canvas c, String s, float x, float y, int colour) {
        lay(new Twice(c, x, y), s, colour, 0);
    }

    public static void rimmed(Canvas c, String s, float x, float y, int colour) {
        lay(new Twice(c, x, y), s, colour, Inks.alpha(0xFF120D16, (colour >>> 24) / 255f * .85f));
    }

    private static void lay(Canvas c, String s, int colour, int rim) {
        Letters.QUILL.draw(c, s, 0, 0, colour, Inks.FLAME, rim);
    }

    /** Whatever is drawn on this lands on the other, twice the size. */
    private static final class Twice extends Canvas {
        private final Canvas to;
        private final float x, y;

        Twice(Canvas to, float x, float y) {
            this.to = to;
            this.x = x;
            this.y = y;
        }

        @Override
        protected void put(Pic p, float px, float py, float w, float h, int u, int v, int uw, int vh, int colour) {
            to.part(p, x + px * 2, y + py * 2, w * 2, h * 2, u, v, uw, vh, colour);
        }

        @Override
        protected void cut(float px, float py, float w, float h) {
            to.clip(x + px * 2, y + py * 2, w * 2, h * 2);
        }

        @Override
        public void unclip() {
            to.unclip();
        }

        @Override
        public float grain() {
            return to.grain() * 2;
        }
    }
}
