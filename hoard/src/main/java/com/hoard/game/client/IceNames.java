package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.world.HoardWorld;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

/**
 * The winter before he had the dragon, Lord Hald buried sixty-two. The ground was too hard for anybody's spade but his, and after the first few for
 * his as well: the rest are in the ice, and he has cut a name for each. It can only be read where there is a flame behind one's hand.
 */
final class IceNames implements Eyes.Prop {
    private static final String[] WHO = ("EDDA|TOM PELL|OLD HEW|MARGET|THE BAIRN|WILLA|JON STULL|ANNIS|BRAN|SISELY|ROB PENN|HOB|MAUD|PIERS|TIB|GRETE|WAT|JOAN|LITTLE WAT|ELSPET|ADAM|"
            + "MIRREN|COLL|DUNCAN|NAN|PETER|AGNES|THE SMITH|KIT|ROSE|ALEC|HANNE|SIM|BETT|DAVY|ISOT|MOLL|GARTH|ELLIN|NED|SUSANNA|ROLF|HER SISTER|OSWIN|PAUL|JENNET|TAM|IDA|FINN|ALSE|CUT HIS OWN|"
            + "MARTIN|EMMOT|HAL|LETTICE|ABEL|CECILY|UNA|JORY|TILDA|THE PEDLAR|INGRID MARROW").split("\\|");
    /** Strokes on a grid four wide and six high, from the bottom left: two figures a corner, a space between strokes. */
    private static final Map<Character, String> LETTERS = new HashMap<Character, String>();

    static {
        String all = "A:002640 1333;B:00063645443303 334230 0030;C:45361605011030 3041;D:0006264542200 0;E:40000646 0333;F:000646 0333;G:453616050110304143 4323;H:0006 4046 0343;I:2026;J:4641301001;K:0006 4603 0340;L:060040;M:0006234640;N:00064046;"
                + "O:103041453616050110;P:000636454433 3303;Q:103041453616050110 2240;R:00063645443303 2340;S:4536160504134231 3010 1001;T:0646 2620;U:06011030 30414 6;V:062046;W:0610233046;X:0046 0640;Y:062346 2320;Z:06460040";
        for (String s : all.split(";")) LETTERS.put(s.charAt(0), s.substring(2));
        // Those that would not go into two figures a corner as they stand above.
        LETTERS.put('D', "0006264542200000");
        LETTERS.put('S', "453616050413334231301001");
        LETTERS.put('U', "0601103041 4146");
    }

    static void register() {
        Eyes.PROPS.add(new IceNames());
    }

    @Override
    public void set(Stage s, float partial) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || Hoard.places() == null || !HoardWorld.is(mc.theWorld)) return;
        Places.Place m = Hoard.places().one("ice names");
        if (m == null || Math.abs(s.x - m.x) > 30 || s.z > m.z + 20 || s.z < m.z - m.size - 20) return;
        int across = WHO.length / 2 / 3 + 1;
        for (int i = 0; i < WHO.length; i++) {
            boolean west = i % 2 == 0;
            int n = i / 2, row = n % 3, col = n / 3;
            double step = (m.size - 2) / across, z = m.z - 1.4 - (col + .5) * step + (row - 1) * .35 + .18 * Math.sin(i * 2.7), x = west ? 551.02 : 555.98, y = m.y + (m.z - z) * .5 + 1.0 + row * .62 + .09 * Math.sin(i * 1.9);
            double[] l = Candle.near(x, y, z, 6.2);
            if (l == null) continue;
            float k = (float) Math.min(1, Math.max(0, (6.2 - l[4]) / 3.2) * (.35 + .65 * l[3]));
            write(s, WHO[i], x, y, z, west, .052, k * (.88f + .12f * (float) Math.sin(s.time * 7 + i)), i);
        }
    }

    private static void write(Stage s, String name, double x, double y, double z, boolean west, double size, float much, int seed) {
        // On the west wall one reads towards the north, on the east wall towards the south.
        double way = west ? -1 : 1, at = -name.length() * 2.9;
        for (int c = 0; c < name.length(); c++, at += 5.8) {
            String l = LETTERS.get(name.charAt(c));
            if (l == null) continue;
            for (String stroke : l.split(" ")) {
                int n = stroke.length() / 2;
                if (n < 2) continue;
                double[] p = new double[n * 3];
                float[] wide = new float[n], there = new float[n], over = new float[n * 3];
                for (int i = 0; i < n; i++) {
                    // Cut with a chisel, by somebody whose hands were cold.
                    double u = stroke.charAt(i * 2) - '0' + .22 * Math.sin(seed * 5 + c * 3 + i * 7), v = stroke.charAt(i * 2 + 1) - '0' + .22 * Math.sin(seed * 3 + c * 5 + i * 11);
                    p[i * 3] = x;
                    p[i * 3 + 1] = y + v * size;
                    p[i * 3 + 2] = z + way * (at + u) * size;
                    wide[i] = (float) (size * .62);
                    there[i] = much;
                }
                for (int i = 0; i < n; i++) {
                    int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
                    double dy = p[b * 3 + 1] - p[a * 3 + 1], dz = p[b * 3 + 2] - p[a * 3 + 2], h = Math.max(1e-6, Math.hypot(dy, dz));
                    over[i * 3 + 1] = (float) (dz / h);
                    over[i * 3 + 2] = (float) (-dy / h);
                }
                Stage.Ribbon r = new Stage.Ribbon(p, wide, there, 1, .74f, .38f, .55f + .9f * much);
                r.across = over;
                s.ribbons.add(r);
            }
        }
    }
}
