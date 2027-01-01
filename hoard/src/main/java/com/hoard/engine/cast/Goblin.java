package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** What all goblins have: a head too big for them, ears that say what they think, long hands, bandy legs and somebody else's clothes. */
abstract class Goblin extends Biped {
    static final int[] MOSS = Coat.ramp(0x7F9A3E, .72), OLIVE = Coat.ramp(0x98904A, .72), PINE = Coat.ramp(0x5F8A54, .72), ASH = Coat.ramp(0x84937A, .72);
    static final int[] HIDE = Coat.ramp(0x6E4A2E), DARK_HIDE = Coat.ramp(0x5C4234), RUST = Coat.ramp(0x9C4A2A), TOOTH = Coat.ramp(0xD9CFA6), IRON = Coat.ramp(0x7E8288), ROPE = Coat.ramp(0xA88A54);
    static final int EYE = 0xFFD23C;

    /** Set before {@link #head}, so that no two kinds have the same one. How wide and high the skull is, how wide the jaw, how long the tusks; degrees the brows slope inwards, less than 0 for a mild one. */
    protected int skull = 9, crown = 6, chin = 8, tusk = 2;
    protected double scowl = 11;
    /** Its face from the front, as wide and high as the skull: y and k are the eyes. They begin so many rows down and so far from the middle, and are so many rows high. */
    protected String[] face = {"..5...5..", "111...111", "1yk0.0ky1", "1yy1.1yy1", "322...223", "5.1...1.5"};
    protected int eyeRow = 2, eyeRows = 2;
    protected double eyeIn = 1;
    /** How far back the brows sit: a little further under a hat with a brim. */
    protected double ridge = -6.2;
    /** How much higher than usual: brows that hang at the sides would lie over the eyes. */
    protected double raised;
    /** How high an ear is where it starts. */
    protected int lobe = 3;

    protected Model.Bone hipBone, chestBone, headBone;
    protected final Coat skin;
    protected final int[] tone;

    /** tall: pixels its legs are longer; wide: pixels its chest is wider and deeper. */
    protected Goblin(String name, int[] tone) {
        super(name);
        this.tone = tone;
        skin = Coat.skin(tone);
        level = false;
        restless = 2.4f;
        breath = 1.3f;
        hunch = 16;
        readyHunch = 24;
        runHunch = 34;
        knees = 1;
        readyKnees = 2;
        runKnees = 1.2f;
        walkSpeed = 1.7f;
        runSpeed = 5.2f;
        walkStride = .95f;
        runStride = 1.9f;
        walkLift = 2.4f;
        runLift = 4.5f;
        bob = .9f;
        sway = 1;
        twist = 11;
        swing = 3;
        runSwing = 4.5f;
        walkDown = .6f;
        runDown = .42f;
    }

    /** Hips, legs and feet. Two bones and an ankle, up to the hips at this height. */
    protected void bottom(double high, int wide, int deep, Coat cloth, Coat legs, double apart) {
        Model.Bone hip = hipBone = model.root("hip", 0, high, 0);
        hip.box(-wide / 2.0, -1, -deep / 2.0, wide, 4, deep, cloth);
        double thigh = (high - 1.5) * .53, shin = high - 1.5 - thigh;
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", apart, .5, 0);
            leg.box(-1.5, -Math.ceil(thigh), -1.5, 3, (int) Math.ceil(thigh) + 1, 3, legs);
            Model.Bone low = leg.bone("shin", 0, -thigh - .5, 0);
            low.box(-1, -Math.ceil(shin), -1, 2, (int) Math.ceil(shin) + 1, 2, skin.shade(-1));
            low.over(-1, -Math.ceil(shin) + .5, -1, 2, 2, 2, .35, Coat.cloth(Coat.ramp(0x8A7A5C)));
            Model.Bone foot = low.bone("foot", 0, -shin, 0);
            foot.box(-1.5, -1.5, -4, 3, 2, 5, skin.on(Paint.UP, 0, 0, "...", "1.1").on(Paint.NORTH, 0, 0, "4.4", "616"));
        }
    }

    /** Ragged tails hanging from the belt, before and behind, that swing. */
    protected void loincloth(Coat cloth, int wide, int long_, double front) {
        Model.Bone a = hipBone.bone("flap", 0, 1, -front - .3);
        a.over(-wide / 2.0, -long_, -.5, wide, long_, 1, .05, cloth.torn(2));
        Model.Bone b = hipBone.bone("tails", 0, 1, front + .3);
        b.over(-wide / 2.0 - .5, -long_ - 1, -.5, wide + 1, long_ + 1, 1, .05, cloth.shade(-1).torn(3));
    }

    /** Trunk, from the belt to the shoulders. */
    protected void trunk(int wide, int tall, int deep, Coat front) {
        chestBone = hipBone.bone("chest", 0, 2, 0);
        chestBone.box(-wide / 2.0, 0, -deep / 2.0, wide, tall, deep, front);
    }

    /** Arms: long, thin, with fists as big as its knees. */
    protected void arms(double out, double up, double upper, double lower, Coat sleeve) {
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = chestBone.side(i, "arm", out, up, 0);
            arm.box(-1, -upper, -1, 2, (int) Math.round(upper) + 1, 2, skin);
            arm.over(-1, -2, -1, 2, 3, 2, .4, sleeve);
            Model.Bone fore = arm.bone("fore", 0, -upper, 0);
            fore.box(-1, -lower + 1, -1, 2, (int) Math.round(lower), 2, skin.shade(-1));
            Model.Bone hand = fore.bone("hand", 0, -lower, 0);
            hand.box(-1.5, -1.5, -1.5, 3, 3, 3, skin.on(Paint.NORTH, 0, 0, "555", "131", "...").on(Paint.EAST, 0, 1, "1.1"));
        }
    }

    /** Head, on a neck that sticks forward: brow, long nose, jaw with teeth that do not fit in it, ears. */
    protected void head(double y, double z, double earOut, double droop, double nose) {
        Model.Bone h = headBone = chestBone.bone("head", 0, y, z);
        chestBone.box(-1.5, y - 1, z - 1, 3, 2, 4, skin.shade(-2));
        Coat paint = skin.ink("ykwmr", EYE & 0xFFFFFF | 0xB0000000, 0x1B1712, 0x40E8E0B0, 0x3A1F1C, 0x9B5A40);
        // Its skull. The eyes sit under the brow, so they are dark all round and shine.
        double eyes = 1 + crown - eyeRow;
        h.box(-skull / 2.0, 1, -6, skull, crown, 8, paint.on(Paint.NORTH, 0, 0, face)
                .on(Paint.SOUTH, 0, 0, ".1.....1.").on(Paint.UP, 2, 2, "1...1", ".....", "..1.."));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone brow = h.side(i, "brow", .4, eyes + .1 + raised, ridge).joined().turned(0, 0, scowl);
            brow.box(0, -.2, -1, Math.max(3, (skull - 1) / 2), 1, 2, skin.shade(1));
        }
        // The nose comes straight out and then thinks better of it.
        int n = (int) nose;
        h.box(-1, 2, -6 - n, 2, 2, n, skin.shade(1).on(Paint.UP, 0, 0, "5.", ".."));
        h.box(-1.5, 1, -6 - n, 3, 2, 2, skin.shade(1).on(Paint.NORTH, 0, 0, ".5.", "0.0").on(Paint.DOWN, 0, 0, "0.0"));
        // The jaw is wider than what it shuts against, and further forward.
        Model.Bone jaw = h.bone("jaw", 0, 1.5, 0).joined();
        StringBuilder gum = new StringBuilder();
        for (int i = 2; i < chin; i++) gum.append('m');
        String g = gum.toString();
        double c = chin / 2.0;
        jaw.box(-c, -1.7, -6.8, chin, 2, 7, paint.on(Paint.UP, 1, 1, g, g, g, g, g, g).on(Paint.UP, chin / 2 - 1, 3, "rr", "rr").on(Paint.NORTH, 0, 0, "55", "..2").on(Paint.NORTH, -2, 0, "55").on(Paint.NORTH, -3, 1, "2"));
        Coat tooth = Coat.flat(TOOTH);
        jaw.box(.4 - c, -.1, -6.7, 1, tusk, 1, tooth).box(c - 1.4, -.1, -6.7, 1, tusk, 1, tooth).box(-2, .3, -6.6, 1, 1, 1, tooth).box(1, .3, -6.6, 1, 1, 1, tooth.shade(-1));
        Model.Bone lids = h.bone("lids", 0, eyes, -6.1).joined();
        lids.over(-eyeIn - 3, -eyeRows, 0, 3, eyeRows, 1, .02, skin.shade(-1)).over(eyeIn, -eyeRows, 0, 3, eyeRows, 1, .02, skin.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", skull / 2.0 - .5, 4, -1.5).joined().turned(0, -24, droop);
            Coat in = skin.ink("p", Coat.ramp(0xA8705A)[3]).on(Paint.NORTH, 0, 1, ".pp.", ".ppp");
            ear.box(0, -1.5, -.5, 4, lobe, 1, in);
            Model.Bone tip = ear.bone("tip", 4, .3, 0).joined().turned(0, 0, -10);
            tip.box(0, -1, -.5, 3, 2, 1, skin.ink("p", Coat.ramp(0x8E5A48)[2]).on(Paint.NORTH, 0, 1, ".pp")).box(3, -.5, -.5, (int) earOut, 1, 1, skin.shade(-1));
        }
    }

    /** After {@link #ready()}: the things all of them have that swing. */
    protected void loose() {
        for (String s : new String[]{"R", "L"}) {
            dangle("ear" + s, 4, .3, 0, 420, 14, 60, 42);
            dangle("tip" + s, 4, 0, 0, 260, 10, 80, 50);
        }
        if (model.has("flap")) {
            dangle("flap", 0, -5, 0, 40, 4, 260, 55);
            dangle("tails", 0, -6, 0, 40, 4, 260, 60);
        }
    }

    /** How much it is left to itself: 1 when it stands about with nobody to look at. For habits. */
    protected final float idle(Motion m, State s) {
        return (1 - Math.max(m.alert, s.ready)) * (1 - s.rooted) * (1 - s.dead) * (1 - m.broken) * (m.mood == Motion.STAND ? 1 : 1 - m.moodIn);
    }

    /** Ears go back when it is angry and down when it has had enough. */
    @Override
    protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.live(p, m, s);
        float prick = Ease.sometimes(m.time, m.seed, 2.3f, .3f), k = prick < 0 ? 0 : wave(prick / 2);
        turn(p, model.get("earR").index, 0, -22 * m.alert - 18 * k, -8 * m.alert - 30 * m.broken + 10 * k);
        turn(p, model.get("earL").index, 0, 22 * m.alert, 8 * m.alert + 30 * m.broken);
    }
}
