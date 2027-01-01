package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.client.ui.Window;
import com.hoard.rpg.glass.TalkBoard;
import com.hoard.rpg.story.People;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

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

    /** The talk that somebody is in, or null. */
    static Talk with(Folk.One o) {
        return now != null && now.who == o && Hold.now() == now && now.out < 0 ? now : null;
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

    /** Before them, a little to one side, wherever there is most room. */
    private void place(Stage s) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        double ey = who.eyes(), dx = p.posX - who.x, dz = p.posZ - who.z, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        dx /= d;
        dz /= d;
        // Room for a hat, for those who have one that needs it.
        // And further off from whoever is larger than people are.
        double big = who.lord == null ? 1 : Math.max(1, who.lord.foe().height / 1.95);
        double best = -1, hat = who.who.id.equals("wizard") ? 1 : 0;
        for (int side = -1; side <= 1; side += 2) {
            double a = Math.toRadians(24) * side, cx = dx * Math.cos(a) - dz * Math.sin(a), cz = dx * Math.sin(a) + dz * Math.cos(a), far = (2.15 + hat * .35) * big;
            double free = Camera.clear(who.x + cx * .4, ey, who.z + cz * .4, who.x + cx * far, ey + .06, who.z + cz * far) + .4;
            if (free <= best + .1) continue;
            best = free;
            far = Math.max(1.1, Math.min(far, free));
            Camera c = new Camera().at(who.x + cx * far, ey + .06, who.z + cz * far);
            // They stand to one side of the picture and a little above its middle; the words are below.
            double off = .3 * side * big;
            c.towards(who.x + cz * off, ey - .2 * big + hat * .2, who.z - cx * off);
            c.fov = 48;
            to = c;
            // The same seen from straight before them, a step further off, with their face in the upper half.
            double wide = Math.max(1.3, Math.min(2.9, Camera.clear(who.x + dx * .4, ey, who.z + dz * .4, who.x + dx * 2.9, ey - .1, who.z + dz * 2.9) + .4));
            plain = new Camera().at(who.x + dx * wide, ey - .1, who.z + dz * wide);
            plain.towards(who.x, ey - .62 * wide / 2.9 - hat * .1, who.z);
            plain.fov = 50;
        }
    }

    @Override
    public void look(Stage s, float step) {
        if (to == null || t < .05f || turned) place(s);
        turned = false;
        if (out < 0) t += step;
        else out += step;
        if (!begun && t > .3f) {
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
        // It is on its way down.
        if (com.hoard.game.client.Fight.lowered() || t > .4f) s.hands.clear();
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
