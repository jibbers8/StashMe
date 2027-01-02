package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.client.ui.Window;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.glass.TalkBoard;
import com.hoard.rpg.story.People;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.world.World;

import java.util.List;

/** Talking to somebody, where they stand: the eye comes in to them, their face does the rest, and it all goes on around us. */
final class Talk implements Hold.Scene, TalkBoard.Acts {
    private static Talk now;
    final TalkBoard board;
    /** Whom we came to, and whoever of those about has the word just now. */
    private final Folk.One whose;
    private Folk.One who;
    private final String id;
    private final List<People.Node> nodes;
    private float t, out = -1, mouth, brow, brows;
    /** Where we are being looked at from: whoever talks to us, talks to this. */
    Camera to;
    /** Where it is asked from what shall become of somebody, and how near we are to that. */
    private Camera plain;
    private float grave;
    private boolean begun, over, turned;
    private int letters;
    private String after = "";

    Talk(Folk.One who, String id, List<People.Node> nodes) {
        this.who = whose = who;
        this.id = id;
        this.nodes = nodes;
        board = new TalkBoard(who.who.name, nodes, Ours.TALE, this);
        now = this;
    }

    /** Whether anybody at all is talking to us. */
    static boolean any() {
        return now != null && Hold.now() == now && now.out < 0;
    }

    /** The talk that somebody is in, or null. */
    static Talk with(Folk.One o) {
        return now != null && now.who == o && Hold.now() == now && now.out < 0 ? now : null;
    }

    /** Whether there is more to be said. */
    boolean going() {
        return !over;
    }

    // ---- what is being said

    @Override
    public void said(int node, int answer) {
        if (id.equals("small")) {
            if (node < nodes.size() && nodes.get(node).effects != null) does(nodes.get(node).effects);
            return;
        }
        net.minecraft.nbt.NBTTagCompound n = new net.minecraft.nbt.NBTTagCompound();
        n.setString("who", whose.who.id);
        n.setString("say", id);
        n.setInteger("node", node);
        n.setInteger("answer", answer);
        com.hoard.game.net.Wire.toServer("talk", n);
        if (node < nodes.size() && answer < 0) does(nodes.get(node).effects);
    }

    @Override
    public void speaks(String id) {
        Folk.One o = id == null ? whose : null;
        if (o == null) for (Folk.One f : Folk.here()) if (f.who.id.equals(id)) o = f;
        // Somebody who is nowhere to be seen is only heard.
        if (o == null || o == who) return;
        who.motion.mouth = 0;
        who = o;
        brow = brows = 0;
        turned = true;
    }

    private void does(String[] effects) {
        if (effects != null) for (String e : effects) if (e.startsWith("do:shop.")) after = e.substring(8);
    }

    @Override
    public void how(String how) {
        if (how.equals("glad")) brows = .55f;
        else if (how.equals("sorry")) brows = .25f;
        else if (how.equals("cross")) brows = -1;
        else {
            if (how.equals("laugh")) brows = .8f;
            who.act(how);
        }
        if (how.equals("sorry")) who.act("sigh");
    }

    @Override
    public void letter(char c) {
        mouth = "aeiouAEIOU".indexOf(c) >= 0 ? .9f : "mbpMBP .,".indexOf(c) >= 0 ? 0 : .35f;
        if (Character.isLetter(c) && letters++ % 3 == 0) Noises.at("talk." + Voices.of(who.who.id), who.x, who.y + 1.5, who.z, 1, Voices.pitch(who.who.id) * (.94f + .12f * ((c * 7919 & 15) / 15f)));
    }

    @Override
    public void done() {
        over = true;
        if (after.isEmpty()) Show.open(null);
        else Bags.shop(after, whose);
    }

    // ---- what is seen

    /** Whoever of those at one table with the one who has the word is not that one himself: whom he listens to. Null for everybody else. */
    static Folk.One heard(Folk.One o) {
        if (now == null || now.out >= 0 || now.who == o || Hold.now() != now || !o.down() || !now.who.down()) return null;
        return Math.abs(o.x - now.who.x) + Math.abs(o.z - now.who.z) < 16 ? now.who : null;
    }

    /** How much of the way from his face to there is free, 0 to 1: of walls, tables and chairs, and of everybody else. */
    private double free(double ey, double x, double y, double z) {
        World w = Minecraft.getMinecraft().theWorld;
        double dx = x - who.x, dy = y - ey, dz = z - who.z, l = Math.sqrt(dx * dx + dy * dy + dz * dz), rx = -dz / l, rz = dx / l;
        for (double d = .3; d < l + .15; d += .1) {
            double px = who.x + dx / l * d, py = ey + dy / l * d, pz = who.z + dz / l * d;
            for (int side = -1; side <= 1; side++) {
                double wide = side * Math.min(.2, .06 + d * .08);
                if (d > .6 && Ways.solid(w, px + rx * wide, py, pz + rz * wide) || Ways.solid(w, px, py, pz)) return Math.max(0, d - .2) / l;
            }
            for (Folk.One o : Folk.here()) if (o != who && (o.x - px) * (o.x - px) + (o.z - pz) * (o.z - pz) < .2 && py > o.y && py < o.eyes() + .4) return Math.max(0, d - .5) / l;
        }
        return 1;
    }

    /** Before them, a little to one side, wherever nothing is between us and their face. */
    private void place(Stage s) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        double ey = who.eyes(), dx = p.posX - who.x, dz = p.posZ - who.z, yaw = Math.atan2(-dx, dz);
        // Who sits does not turn round for us; so we come round to where his face is.
        if (who.down() || fallen()) {
            double to = Math.toRadians(who.yaw), off = Math.IEEEremainder(yaw - to, Math.PI * 2);
            yaw = to + Math.max(-.6, Math.min(.6, off));
        }
        // Room for a hat, for those who have one that needs it; and further off from whoever is larger than people are.
        double big = who.lord == null ? 1 : Math.max(1, who.lord.foe().height / 1.95), hat = who.who.id.equals("wizard") ? 1 : 0, far = (2.15 + hat * .35) * big, best = -9;
        for (int i = 0; i < ROUND.length; i++) for (int up = 0; up < 2; up++) {
            double a = yaw + Math.toRadians(ROUND[i]), cx = -Math.sin(a), cz = Math.cos(a), cy = ey + ((who.down() ? .26 : .06) + up * .45) * big;
            double free = free(ey, who.x + cx * far, cy, who.z + cz * far), at = Math.max(1, far * free);
            double worth = Math.min(1, at / (1.7 * big)) * 3 + free - Math.abs(Math.abs(ROUND[i]) - 24) / 60.0 - up * .3;
            if (worth <= best + .02) continue;
            best = worth;
            int side = ROUND[i] < 0 ? -1 : 1;
            Camera c = new Camera().at(who.x + cx * at, ey + (cy - ey) * at / far, who.z + cz * at);
            // They stand to one side of the picture and a little above its middle; the words are below.
            double off = .3 * side * big * Math.min(1, at / far);
            c.towards(who.x + cz * off, ey - (who.down() ? .4 : .31) * big * Math.min(1, at / far) + hat * .2, who.z - cx * off);
            c.fov = 48;
            to = c;
        }
        // The same seen from straight before them, a step further off, with their face in the upper half.
        double cx = -Math.sin(yaw), cz = Math.cos(yaw), wide = Math.max(1.3, 2.9 * big * free(ey, who.x + cx * 2.9 * big, ey - .1, who.z + cz * 2.9 * big));
        plain = new Camera().at(who.x + cx * wide, ey - .1, who.z + cz * wide);
        plain.towards(who.x, ey - .62 * wide / 2.9 - hat * .1, who.z);
        plain.fov = 50;
        // The council is seen whole before anybody has said anything in it.
        if (t < .05f && !id.equals("small") && whose.at("council 5")) {
            Places.Place table = Hoard.places().one("council table");
            if (table != null) whole = new Camera().at(table.x + .9, table.y + 3.5, table.z + 2.4).towards(whose.x + .1, whose.eyes() - .9, whose.z + 1);
        }
    }

    /** One of the great ones who has been beaten, and looks wherever he likes now. */
    private boolean fallen() {
        return who.lord != null && Ours.TALE.flag("down." + who.lord.foe().kind.id);
    }

    /** Degrees to one side of straight before somebody, the best first. */
    private static final int[] ROUND = {-24, 24, -38, 38, -10, 10, -55, 55};
    /** A whole room and everybody in it, if that is where it begins. */
    private Camera whole;

    @Override
    public void look(Stage s, float step) {
        if (to == null || t < .05f || turned) place(s);
        turned = false;
        EntityPlayerSP us = Minecraft.getMinecraft().thePlayer;
        if (out < 0 && us != null) Hold.talked = new double[]{whose.x, whose.y, whose.z, us.posX, us.posZ};
        if (out < 0) t += step;
        else out += step;
        float first = whole == null ? 0 : 2.6f;
        if (!begun && t > .3f + first) {
            begun = true;
            board.start();
        }
        // For what cannot be taken back the eye goes round until it is straight before them, and it gets quiet and dark.
        grave += ((board.weighs() && out < 0 ? 1 : 0) - grave) * Math.min(1, step * 1.6f);
        float k = out < 0 ? Camera.smooth(t / .55f) : 1 - Camera.smooth(out / .4f);
        Camera c = new Camera().at(to.x, to.y, to.z);
        c.yaw = to.yaw + (float) Math.sin(t * .5) * .5f;
        c.pitch = to.pitch + (float) Math.sin(t * .37) * .35f;
        c.fov = to.fov - Math.min(2.5f, t * .12f);
        if (whole != null && t < first + 1.4f) {
            // From over the table, slowly nearer, and then in to her.
            float in = Camera.smooth((t - first) / 1.4f), near = t * .11f;
            Camera w = new Camera().at(whole.x, whole.y - near * .3, whole.z - near);
            c.x = w.x + (c.x - w.x) * in;
            c.y = w.y + (c.y - w.y) * in;
            c.z = w.z + (c.z - w.z) * in;
            c.yaw = whole.yaw + net.minecraft.util.MathHelper.wrapAngleTo180_float(c.yaw - whole.yaw) * in;
            c.pitch = whole.pitch + (c.pitch - whole.pitch) * in;
            c.fov = 62 + (c.fov - 62) * in;
        }
        if (grave > .004f && plain != null) {
            float g = Camera.smooth(grave);
            c.x += (plain.x - c.x) * g;
            c.y += (plain.y - c.y) * g;
            c.z += (plain.z - c.z) * g;
            c.yaw += net.minecraft.util.MathHelper.wrapAngleTo180_float(plain.yaw - c.yaw) * g;
            c.pitch += (plain.pitch - c.pitch) * g;
            c.fov += (plain.fov - c.fov) * g;
        }
        c.ease(s, k);
        // What he has to say now is between him and us.
        if (k > .5f && fallen()) com.hoard.game.client.Pup.away(s);
        // It is on its way down.
        if (com.hoard.game.client.Fight.lowered() || t > .4f) s.hands.clear();
        // All the candles in the room, for as long as the room is what one looks at.
        if (whose.at("council")) s.lamps.add(new Stage.Lamp(whose.x, whose.y + 3.4, whose.z + 2.6, 1.5f * k, 1.05f * k, .62f * k, 8));
        // A candle's worth of light on whoever is talking, from beside the eye, so that nobody has to be guessed at.
        double lx = to.x - who.x, lz = to.z - who.z;
        s.lamps.add(new Stage.Lamp(who.x + lx * .75 - lz * .45, to.y + .5, who.z + lz * .75 + lx * .45, .36f * k, .26f * k, .17f * k, 3.6f));
        s.bars = Math.max(s.bars, k * .5f * (1 - grave * .6f));
        if (grave > .004f) s.grey = Math.max(s.grey, grave * .35f);
        float ease = Math.min(1, step * 22);
        if (!board.speaking()) mouth = 0;
        who.motion.mouth += (mouth - who.motion.mouth) * ease;
        brow += (brows - brow) * Math.min(1, step * 7);
        who.motion.brow = brow;
    }

    @Override
    public void draw(Window w, float step) {
    }

    @Override
    public void tick() {
        if (begun && out < 0) {
            if (board.weighs()) com.hoard.game.client.Music.duck(1.5, .06);
            else com.hoard.game.client.Music.spoken();
        }
        // Somebody has struck him while he talked, and that is the end of talking.
        if (who.lord != null && out < 0 && (!who.lord.here() || who.lord.foe().knowsUs())) {
            if (Show.now() == board) Show.open(null);
            out = 0;
        }
        // Left in the middle of it.
        if (begun && out < 0 && (over || Show.now() != board) && Minecraft.getMinecraft().currentScreen == null) out = 0;
        if (over && out < 0 && Show.now() != board && !(Show.now() instanceof com.hoard.rpg.glass.ShopPage)) out = 0;
    }

    @Override
    public boolean over() {
        return out > .4f;
    }
}
