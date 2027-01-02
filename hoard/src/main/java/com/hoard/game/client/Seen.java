package com.hoard.game.client;

import com.hoard.engine.M4;
import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Size;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Pose;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Told;
import com.hoard.game.foe.Ways;

import net.minecraft.util.MathHelper;

/**
 * One foe as we see it. The server says twenty times a second how it is; this fills in what lies between, keeps its {@link Motion}, and
 * lets our own blows show the very frame they land. Seen a little late, as anything smoothed must be, except for what it is about to do to
 * us: that runs on time, so that what looks like the moment to get out of the way is the moment to get out of the way.
 */
final class Seen implements EntityFoe.Glimpse {
    private static final int KEPT = 32;
    final EntityFoe foe;
    final Role role;
    final Pose pose;
    final Motion motion = new Motion();
    final Stage.Actor actor;
    /** Frames since it was taken out of the world. */
    int gone;
    private final Told.State[] past = new Told.State[KEPT];
    private int first, count;
    private Told.State now;
    double x, y, z;
    float yaw;
    private double lastX, lastY, lastZ, goX, goY, goZ;
    private boolean placed;
    /** Whatever it has between its teeth. */
    Stage.Actor held;
    float sinceRing;
    com.hoard.engine.cast.wyrm.Course course;
    java.util.List<com.hoard.engine.land.Places.Place> channels;
    private Bound bound;

    /** What he is chained with, if this is Kiln. */
    Bound bound() {
        if (bound == null) bound = new Bound();
        return bound;
    }

    /** Ticks it is behind everybody else because a blow of ours has stopped it. */
    private double behind;
    private float stopped;
    private int blows;
    /** What he does with his hands while he talks to us, or null. Only ours: nobody else need know. */
    com.hoard.engine.cast.Act says;
    /** Seconds it is white for: two frames. */
    private static final float WHITE = .05f;
    private String jolted;
    private float jolt, joltHard, joltYaw;
    /** Seconds since it was first drawn, and how many of them it takes to be all there. */
    private float came = -1;
    private static final float COMES = 1.3f;
    private float sinceFelt = 9, sinceStruck = 99, flash, steps, glint, lead;

    Seen(EntityFoe foe) {
        this.foe = foe;
        role = Roles.of(foe.look());
        pose = new Pose(role.model());
        actor = new Stage.Actor(pose);
        actor.scale = foe.kind.scale;
        motion.seed = foe.getEntityId() * 7919;
        motion.moodIn = 0;
        boolean great = role instanceof Part.Has;
        motion.ground = (right, ahead) -> {
            // From further off nobody sees what a goblin's left foot stands on.
            if (!great && foe.getDistanceSqToEntity(net.minecraft.client.Minecraft.getMinecraft().thePlayer) > 28 * 28) return 0;
            if (!great) {
                right *= foe.kind.scale;
                ahead *= foe.kind.scale;
            }
            double a = Math.toRadians(yaw), px = x - Math.sin(a) * ahead - Math.cos(a) * right, pz = z + Math.cos(a) * ahead - Math.sin(a) * right;
            if (!great) return Ways.step(foe.worldObj, px, y, pz);
            return (float) MathHelper.clamp_double(Ways.under(foe.worldObj, px, y + .6, pz, 2) - y, -1.5, 1.5);
        };
        foe.glimpse = this;
    }

    void told(Told.State s) {
        if (count == KEPT) {
            first = (first + 1) % KEPT;
            count--;
        }
        past[(first + count++) % KEPT] = s;
        now = s;
    }

    private Told.State at(int i) {
        return past[(first + i) % KEPT];
    }

    boolean ready() {
        return count > 0;
    }

    @Override
    public Told.State now() {
        return now;
    }

    /** The beat of its wings: we are blown out from under it, off our feet and no worse. */
    void buffet(float reach) {
        net.minecraft.client.entity.EntityPlayerSP p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (p == null || p.noClip) return;
        double dx = p.posX - x, dz = p.posZ - z, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), a = Math.toRadians(yaw);
        for (int i = 0; i < 26; i++) {
            double b = Math.toRadians(yaw + Dust.off(65)), r = 5 + Dust.R.nextDouble() * 5, px = x - Math.sin(b) * r, pz = z + Math.cos(b) * r;
            Dust.mote("smoke", px, y + .2 + Dust.R.nextDouble() * .5, pz, -Math.sin(b) * 9, .5 + Dust.R.nextDouble(), Math.cos(b) * 9, .5, 1.1, Dust.ground(px, y, pz), .4, 0, -.2, 2.2, .8);
        }
        if (d > reach) return;
        // Forwards of it, whichever side we were on: that is where it wants us, and where we want to be.
        double wx = dx / d * .6 - Math.sin(a), wz = dz / d * .6 + Math.cos(a), l = Math.max(.1, Math.sqrt(wx * wx + wz * wz)), far = Math.min(8, Math.max(2.5, reach + 1 - d));
        Fight.I.push(wx / l * far, wz / l * far);
        p.motionY = Math.max(p.motionY, .24);
        Feel.rattle(.35f);
    }

    @Override
    public float hurtAgo() {
        return sinceStruck;
    }

    // ---- what our own hands do to it

    @Override
    public void hold(float seconds) {
        stopped = Math.max(stopped, seconds);
    }

    @Override
    public void feel(double wayX, double wayZ, float strength, float holdSeconds) {
        hold(holdSeconds);
        Pup.I.hit(foe);
        sinceFelt = 0;
        sinceStruck = 0;
        if (!spotted) spot(x, y + foe.height * .6, z);
        spotted = false;
        struck(strength, MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wayX, wayZ)) - yaw));
    }

    @Override
    public void jolt(String part, double wayX, double wayZ, float strength) {
        String bone = part;
        if (role instanceof Part.Has) for (Part p : ((Part.Has) role).parts()) if (p.name.equals(part)) bone = p.bone;
        // A dragon's neck, trunk and legs are drawn as one skin and flinch by themselves: turned here they would come apart.
        if (role instanceof Part.Has && bone != null && !bone.matches("(head|jaw|horn|plate|wing|tail).*")) return;
        // Everything hangs from the hip, and its feet would leave the ground.
        if ("hip".equals(bone)) bone = "chest";
        if (bone == null || !pose.model.has(bone)) return;
        jolted = bone;
        jolt = 0;
        joltHard = Math.min(1, .35f + strength * .65f);
        joltYaw = (float) Math.toRadians(MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wayX, wayZ)) - yaw));
    }

    /** The part that was hit is knocked the way the blow went, and shivers back. By the clock on the wall, or a stopped world would hide it. */
    private void jolted() {
        if (jolted == null) return;
        jolt += Feel.real;
        if (jolt > .4f) {
            jolted = null;
            return;
        }
        float k = joltHard * (float) (Math.exp(-jolt * 11) * Math.cos(jolt * 34)) * (role instanceof Part.Has ? 5 : 8);
        pose.turn(jolted, -Math.cos(joltYaw) * k, 0, Math.sin(joltYaw) * k).settle();
    }

    private void struck(float hard, float way) {
        motion.struck = Math.min(1, Math.max(motion.struck * .5f, hard));
        motion.struckYaw = way;
        flash = WHITE;
    }

    /** A blow that cannot be parried is coming. */
    void glint() {
        glint = .45f;
    }

    void broke() {
        flash = WHITE;
        if (!open()) return;
        // The knees of something that size.
        Dust.puff(x, y, z, 1.6 + foe.width * .5, Dust.ground(x, y, z));
        Noises.at("foe.glint", x, y + 1.6, z, 1.2f, .55f);
        Noises.at(foe.kind.voice + ".hurt", x, y + 2, z, 1.2f, .7f);
    }

    private double spotX, spotY, spotZ;
    private boolean spotted;

    /** Seconds it stands in ice for. */
    private float frozen;

    /** It stands still in the cold, and may not stir. */
    boolean iced() {
        return frozen > 0 && !foe.isDead;
    }

    void freeze(float seconds) {
        frozen = seconds;
    }

    /** Where the blow went in. */
    void spot(double x, double y, double z) {
        spotX = x;
        spotY = y;
        spotZ = z;
        spotted = true;
    }

    // ---- every frame

    /** @param clock in ticks of the server; dt in seconds */
    void show(Stage s, double clock, float dt, float farther) {
        double back = dt * 20;
        if (stopped > 0) {
            stopped -= dt;
            behind += back;
            back = 0;
        }
        double t = clock - behind;
        while (count > 2 && at(1).tick <= t) {
            first = (first + 1) % KEPT;
            count--;
        }
        Told.State a = at(0), b = count > 1 ? at(1) : a;
        // The server stopped it as well. We have had that already.
        if (behind > 0 && back > 0) behind = Math.max(0, behind - (a.held && b.held ? 1 : back * .22));
        float k = b == a ? 0 : (float) MathHelper.clamp_double((t - a.tick) / Math.max(1, b.tick - a.tick), 0, 1.25);
        double ty = a.y + (b.y - a.y) * k;
        x = a.x + (b.x - a.x) * k;
        z = a.z + (b.z - a.z) * k;
        // The corner of its box is still on the step it is coming down from, and all the rest of it over nothing: down with it.
        if (a.ground && b.ground && !(role instanceof Part.Has)) {
            double off = ty - Ways.under(foe.worldObj, x, ty + .3, z, 2);
            if (off > .1 && off < 1.15) ty -= off;
        }
        // We may have walked into where it was a moment ago. Nobody wants to see the inside of a goblin.
        // A dragon does not step aside for our eyes: it is we who are kept out of it, see push.
        double ex = x - s.x, ez = z - s.z, e = Math.sqrt(ex * ex + ez * ez), room = foe.width / 2 + .8;
        if (!(role instanceof Part.Has) && e < room && e > .01 && s.y > ty - .5 && s.y < ty + foe.height + 1) {
            x = s.x + ex / e * room;
            z = s.z + ez / e * room;
        }
        yaw = a.yaw + MathHelper.wrapAngleTo180_float(b.yaw - a.yaw) * k;
        // It turns to whoever is ending it, by the same watch as everything else in that.
        if (end >= 0) yaw += MathHelper.wrapAngleTo180_float(endYaw - yaw) * com.hoard.engine.cast.Ease.soft(end / .3f) * (1 - com.hoard.engine.cast.Ease.soft((end - 2.6f) / .6f));
        boolean leapt = placed && (Math.abs(x - lastX) > 4 || Math.abs(ty - lastY) > 6 || Math.abs(z - lastZ) > 4);
        // Up a step is a stride, not a jump.
        if (!placed || leapt || !a.ground && !b.ground) y = ty;
        else {
            y += (ty - y) * (1 - Math.exp(-dt * 16));
            if (Math.abs(ty - y) > 1.1) y = ty - Math.signum(ty - y) * 1.1;
        }
        if (dt > 0) {
            float ease = (float) (1 - Math.exp(-dt * 14));
            if (placed && !leapt) {
                goX += ((x - lastX) / dt - goX) * ease;
                goY += ((ty - lastY) / dt - goY) * ease;
                goZ += ((z - lastZ) / dt - goZ) * ease;
            } else goX = goY = goZ = 0;
            motion.turning += (MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(b.yaw - a.yaw) * 20, -720, 720) - motion.turning) * ease;
        }
        lastX = x;
        lastY = ty;
        lastZ = z;
        placed = true;
        fill(a, b, k, stopped > 0 ? 0 : dt);
        foe.setPosition(x, y, z);
        foe.lastTickPosX = foe.prevPosX = x;
        foe.lastTickPosY = foe.prevPosY = y;
        foe.lastTickPosZ = foe.prevPosZ = z;
        foe.rotationYaw = foe.prevRotationYaw = foe.renderYawOffset = foe.prevRenderYawOffset = yaw;
        foe.setHealth(Math.max(.5f, now.health * foe.kind.health));

        if (farther > (foe.kind.id.equals("vesper") ? 260 : 120)) return;
        // Shaking on the spot while it is stopped is what sells a heavy blow.
        double shake = stopped > 0 && motion.struck > .3f ? .035 * motion.struck : 0;
        // Ice that is about to give says so.
        if (frozen > 0 && frozen < .45f) shake = Math.max(shake, .03 * (1 - frozen / .45));
        actor.at(x + Dust.off(shake), y, z + Dust.off(shake), yaw);
        if (foe.kind.id.equals("vesper")) Sunward.swim(this);
        // A swarm has fewer lights in it for every blow, and a troll less stone on him.
        if (foe.kind.id.equals("will o wisps") || foe.kind.id.equals("stone troll")) motion.bare = 1 - foe.health01();
        role.pose(pose, motion);
        jolted();
        felt(s);
        dress(s, dt);
        if (role instanceof Part.Has) Wyrms.dress(this, s, dt);
        else if (role instanceof com.hoard.engine.cast.Hald) Halds.dress(this, s, dt);
        else if (foe.kind.way == com.hoard.rpg.Foe.Way.LORD || foe.kind.id.equals("gilded mirror")) Halls.dress(this, s, dt);
        // Right against a dragon one would see nothing but leg. At a finisher we stand at her head, and that has to stay whole.
        if (role instanceof Bulk) actor.near = Reckon.on() ? .8f : role instanceof Part.Has ? 2.2f : 1.8f;
        // His hammer's head is as big as we are, and comes down right where we stand.
        else if (role instanceof com.hoard.engine.cast.Hald) actor.near = Reckon.on() ? .8f : 2.1f;
        // Nor does one fight with the back of a friend in one's face.
        else if (foe.ours()) actor.near = 1.5f;
        // Whoever turns up a good way off comes out of the haze, as the country does. Nearer than that he has come from somewhere.
        if (came < 0) came = farther > 30 && !(role instanceof Part.Has) ? 0 : COMES;
        else came = Math.min(COMES, came + dt);
        actor.gone = 1 - came / COMES;
        s.actors.add(actor);
        // Without shadows, or off the ground, nothing else says where it stands.
        if ((s.quality.shadows == 0 || !now.ground) && farther < 60) {
            double g = Ways.floor(foe.worldObj, x, y + .5, z, 14);
            s.marks.add(0, new Stage.Mark("glow", x, g + .01, z, foe.width * 1.7f, 0, 0, 0, 0, (float) (.5 * Math.max(.25, 1 - Math.max(0, y - g) / 14)), 0));
        }
    }

    private void fill(Told.State a, Told.State b, float k, float dt) {
        Motion m = motion;
        m.time += dt;
        sinceFelt += dt;
        sinceStruck += dt;
        double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r);
        // While a move carries it along, the move says where its feet are.
        boolean carried = b.act != null && b.act.moved(b.act.end) != 0;
        m.forward = carried ? 0 : (float) (goX * fx + goZ * fz);
        m.left = carried ? 0 : (float) (goX * fz - goZ * fx);
        m.up = (float) goY;
        m.walked += Math.sqrt(goX * goX + goZ * goZ) * dt;
        m.grounded = b.ground || !b.wet && Math.abs(goY) < 2.5;
        m.swimming = b.wet && !b.ground;
        m.lookYaw = a.lookYaw + (b.lookYaw - a.lookYaw) * k;
        m.lookPitch = a.lookPitch + (b.lookPitch - a.lookPitch) * k;
        if (b.act != null) says = null;
        if (end >= 0) ending();
        else if (says != null) saying(dt);
        // What it is doing.
        else if (b.act != m.act || b.act != null && b.actTime < m.actTime - .35f) {
            if (m.act != null) {
                m.was = m.act;
                m.wasTime = m.actTime;
                m.wasLeft = 1;
            }
            m.act = b.act;
            m.actTime = 0;
            lead = 0;
        }
        if (end < 0 && says == null && m.act != null && dt > 0) {
            // Caught up with the server over the first part of it, so that the blow falls when it falls.
            float to = b.act == a.act && a.actTime <= b.actTime ? a.actTime + (b.actTime - a.actTime) * k : b.actTime * k;
            lead = Math.min(.085f, lead + dt * .3f);
            m.actTime = Math.max(m.actTime, Math.min(m.act.end, to + lead * b.rate));
        }
        if (m.was != null) {
            m.wasTime += dt;
            m.wasLeft -= dt * 6;
            if (m.wasLeft <= 0) {
                m.was = null;
                m.wasLeft = 0;
            }
        }
        // Being struck: what we did ourselves has been shown already.
        if (b.blows != blows) {
            blows = b.blows;
            Pup.I.hit(foe);
            if (sinceFelt > .45f) {
                struck(b.blowHard, b.blowYaw);
                sinceStruck = 0;
            }
        }
        m.struck = Math.max(0, m.struck - dt * 2.6f);
        // By the clock on the wall: while the blow holds the world still, what it hit should be seen.
        flash = Math.max(0, flash - Math.max(dt, Feel.real));
        glint = Math.max(0, glint - dt);
        if (frozen > 0 && (frozen -= dt) <= 0) {
            frozen = 0;
            for (int i = 0; i < 14; i++) Dust.chip(x + Dust.off(foe.width * .5), y + Dust.R.nextDouble() * foe.height, z + Dust.off(foe.width * .5), Dust.off(2.4), 1 + Dust.R.nextDouble() * 2, Dust.off(2.4), .05 + Dust.R.nextDouble() * .07, 0xCFF2FF, .6, .7);
            Noises.at("break", x, y + 1, z, .5f, 1.6f);
        }
        // Thrown open by a parry it reels, but keeps its feet.
        float down = Math.max(a.broken + (b.broken - a.broken) * k, b.open * .4f);
        m.broken += (down - m.broken) * Math.min(1, dt * 18);
        if (end >= 0) m.broken *= Math.max(0, 1 - end / .2f);
        m.alert += (b.alert - m.alert) * Math.min(1, dt * 7);
        m.guard += ((b.guard ? 1 : 0) - m.guard) * Math.min(1, dt * 13);
        m.aim += (b.aim - m.aim) * Math.min(1, dt * 20);
        m.extra = b.extra;
        m.lost = b.lost;
        m.dead = b.dying < 0 ? -1 : a.dying < 0 ? b.dying : a.dying + (b.dying - a.dying) * k;
        if (m.mood != b.mood) {
            m.moodIn -= dt * (b.alert > .9f ? 7 : 3);
            if (m.moodIn <= 0) {
                m.moodIn = 0;
                m.mood = b.mood;
            }
        } else m.moodIn = Math.min(1, m.moodIn + dt * 2);
    }

    /** What its body has just done to the world: a great foot put down, a tail across the ground. */
    private void felt(Stage s) {
        for (int i = 0; i < motion.felt.size(); i++) {
            Motion.Felt f = motion.felt.get(i);
            double[] at = world(new float[]{f.right, f.up, -f.ahead});
            if (role instanceof Part.Has && Wyrms.felt(this, s, f, at)) continue;
            double g = Ways.floor(foe.worldObj, at[0], at[1] + .5, at[2], 3);
            if (at[1] - g > 1.5 || f.what.equals("beat")) continue;
            Dust.puff(at[0], g, at[2], f.strength * 1.3, Dust.ground(at[0], g, at[2]));
            Noises.at(foe.kind.voice + (f.what.contains("land") || f.strength > 1.8f ? ".land" : ".step"), at[0], g, at[2], Math.min(2, .5f + f.strength), .95f + Dust.R.nextFloat() * .1f);
        }
        motion.felt.clear();
    }

    /** What is on it besides its own paint: the flash of a blow, what a spell has left, the shine of being open, the glint before a blow that cannot be parried. */
    private void dress(Stage s, float dt) {
        Blow.Prime p = now.prime;
        float pulse = .5f + .5f * MathHelper.sin(motion.time * 9);
        actor.flash = 0;
        actor.rim = 0;
        actor.struckWide = 0;
        // A warm light where it was hit, for three frames. Its own picture is never lost.
        if (flash > 0 && !(role instanceof Part.Has) && sinceStruck < 1) {
            colour(.74f, .67f, .56f, .45f);
            actor.struckX = spotX;
            actor.struckY = spotY;
            actor.struckZ = spotZ;
            actor.struckWide = .30f + .05f * foe.kind.weight;
        }
        // A dragon that is broken shows it by itself, in its cracks and its eyes.
        else if (now.broken > 0 && role instanceof Bulk) actor.flash = 0;
        // Down on its knees, and one place on it that shines: that says it better than gold all over.
        else if (now.broken > 0 && open()) actor.flash = 0;
        else if (now.broken > 0 && foe.kind.grand()) {
            // It glows out of the seams of it, rather than over all of it.
            colour(1, .68f, .20f, 1);
            actor.rim = .62f + .38f * pulse;
        }
        // White to begin with, and then as blue as the inside of a glacier, until it gives.
        else if (frozen > 0) colour(.50f + .3f * Math.max(0, frozen - .9f), .78f, 1, .52f + .3f * Math.max(0, frozen - .9f));
        else if (p == Blow.Prime.CHILLED) colour(.55f, .85f, 1, .3f);
        else if (p == Blow.Prime.BURNING) colour(1, .45f, .12f, .04f + .05f * pulse);
        else if (p == Blow.Prime.CHARGED) {
            // It runs about in the cracks of it and jumps now and then. All of it alight would only be a paper cut-out.
            colour(.78f, .68f, 1, 1);
            double beat = motion.time * 2.3 + foe.getEntityId() * .37, jump = beat - Math.floor(beat);
            actor.rim = .2f + .5f * (float) Math.exp(-jump * 7);
        }
        double w = foe.width * .55, h = foe.height;
        if (p != Blow.Prime.NONE && Dust.R.nextFloat() < dt * 26) {
            double px = x + Dust.off(w), py = y + Dust.R.nextDouble() * h, pz = z + Dust.off(w);
            if (p == Blow.Prime.BURNING) Dust.mote("flame", px, py, pz, Dust.off(.2), 1 + Dust.R.nextDouble(), Dust.off(.2), .34, -.35, 0xFF9A3C, .95, 1.6, -1, .2, .5);
            else if (p == Blow.Prime.CHILLED) Dust.mote("flake", px, py, pz, Dust.off(.3), -.4, Dust.off(.3), .14, 0, 0xCFF2FF, .9, .8, .5, .2, .8);
            else Dust.mote("spark", px, py, pz, Dust.off(2), Dust.off(2), Dust.off(2), .2, -.3, 0xC9B4FF, 1, 1.8, 0, .5, .22);
        }
        float[] light = role instanceof com.hoard.engine.cast.GildedLamp && motion.dead < 0 ? pose.mark("light") : null;
        if (light != null) {
            // Whoever carries a lamp lights the others by it, and the walls.
            double[] l = world(light);
            float beat = 1 + .08f * (float) Math.sin(motion.time * 11) + .05f * (float) Math.sin(motion.time * 23);
            s.lamps.add(new Stage.Lamp(l[0], l[1], l[2], 1.9f * beat, 1.1f * beat, .42f * beat, 10));
            s.motes.add(new Stage.Mote("glow", l[0], l[1], l[2], 2.1f * beat, 0, 1, .66f, .26f, .55f, 1.6f));
        }
        if (p == Blow.Prime.BURNING) s.lamps.add(new Stage.Lamp(x, y + .2, z, .7f, .32f, .1f, 3.5f));
        if (now.broken > 0 && foe.kind.grand() && Reckon.near(net.minecraft.client.Minecraft.getMinecraft().thePlayer, foe)) com.hoard.game.client.ui.Glass.hint("{key.attack}  Finish it");
        if (now.broken > 0 && open()) mark(s, dt);
        else if (now.broken > 0 && Dust.R.nextFloat() < dt * 9) {
            double a = motion.time * 4 + Dust.R.nextDouble();
            Dust.mote("star", x + Math.cos(a) * w, y + h + .15, z + Math.sin(a) * w, 0, .2, 0, foe.kind.grand() ? .2 : .13, -.1, foe.kind.grand() ? 0xFFD36A : 0xE8E4DC, foe.kind.grand() ? 1 : .7, foe.kind.grand() ? 1.4 : .5, 0, 0, .4);
        }
        if (glint > 0) {
            float[] at = pose.mark("tip");
            if (at == null) at = pose.mark("eyes");
            double[] g = at == null ? new double[]{x, y + h * .85, z} : world(at);
            float k = glint > .33f ? (.45f - glint) / .12f : glint / .33f, wide = 1;
            if (at == null && role instanceof Bulk) {
                // The middle of a dragon is inside it: on its head, and out of that towards us.
                double[] head = bone("head");
                double mx = head[0] + head[3] * 1.7, my = head[1] + head[4] * 1.7, mz = head[2] + head[5] * 1.7, toX = s.x - mx, toY = s.y - my, toZ = s.z - mz, far = Math.max(.1, Math.sqrt(toX * toX + toY * toY + toZ * toZ)), out = Math.min(far * .6, 2) / far;
                g = new double[]{mx + toX * out, my + toY * out, mz + toZ * out};
                wide = 1.7f;
            }
            // Whatever is drawn back is behind the one who draws it. In front of him, then, and as big to the eye as it would be there.
            double ox = g[0] - s.x, oy = g[1] - s.y, oz = g[2] - s.z, d = Math.max(.01, Math.sqrt(ox * ox + oy * oy + oz * oz)), c = Math.max(Math.min(1, 1.2 / d), (d - foe.width - .8) / d);
            s.motes.add(new Stage.Mote("star", s.x + ox * c, s.y + oy * c, s.z + oz * c, 1.5f * k * wide * (float) c, 20 + glint * 90, 1, .16f, .1f, 1, 2.6f));
            s.motes.add(new Stage.Mote("glow", s.x + ox * c, s.y + oy * c, s.z + oz * c, 1.9f * k * wide * (float) c, 0, 1, .1f, .06f, .8f, 1.6f));
            s.lamps.add(new Stage.Lamp(g[0], g[1], g[2], 1.4f * k, .1f, .05f, 5));
        }
        if (!now.ground || role instanceof Part.Has) return;
        boolean big = foe.kind.weight >= 4;
        steps += Math.sqrt(goX * goX + goZ * goZ) * dt;
        if (steps < (big ? foe.height * .55 : .95)) return;
        steps = 0;
        Noises.at(foe.kind.voice + ".step", x, y, z, big ? 1 : .35f, .95f + Dust.R.nextFloat() * .12f);
        if (big) Dust.puff(x, y, z, .5 + foe.width * .4, Dust.ground(x, y, z));
    }

    private void colour(float r, float g, float b, float much) {
        actor.flashRed = r;
        actor.flashGreen = g;
        actor.flashBlue = b;
        actor.flash = much;
    }

    /** Seconds into the end of it, or -1. Whoever ends it reads this watch too, so that the two of them can never come apart. */
    float end = -1;
    /** Seconds the watch stands still, for the weight of the blow. */
    float endHeld;
    private float endYaw, shine;
    private int weak = -1;

    /** Whether it has an ending of its own, and a place where that goes in. */
    boolean open() {
        if (weak < 0) weak = pose.mark("weak") == null ? 0 : 1;
        return weak > 0;
    }

    /** Somebody who stands there has taken hold of it. */
    void end(double px, double pz) {
        if (end >= 0 || !open()) return;
        end = endHeld = 0;
        endYaw = (float) Math.toDegrees(Math.atan2(-(px - x), pz - z));
    }

    private void saying(float dt) {
        Motion m = motion;
        if (m.act != says) {
            if (m.act != null) {
                m.was = m.act;
                m.wasTime = m.actTime;
                m.wasLeft = 1;
            }
            m.act = says;
            m.actTime = 0;
        }
        m.actTime += dt;
        if (m.actTime < says.end) return;
        m.was = says;
        m.wasTime = says.end;
        m.wasLeft = 1;
        m.act = says = null;
    }

    private void ending() {
        Motion m = motion;
        com.hoard.engine.cast.Act a = com.hoard.engine.cast.Roles.act(foe.kind.id, "end");
        if (m.act != a) {
            if (m.act != null) {
                m.was = m.act;
                m.wasTime = m.actTime;
                m.wasLeft = 1;
            }
            m.act = a;
        }
        if (endHeld > 0) endHeld -= Feel.real;
        else end += Math.min(.12f, Feel.real);
        m.actTime = Math.min(end, a.end);
        if (end >= a.end) end = -1;
    }

    /** One clear light at the weak place, and a ring that closes on it. */
    private void mark(Stage s, float dt) {
        float[] at = pose.mark("weak");
        if (at == null || end >= 0) return;
        double[] p = world(at);
        double r = Math.toRadians(yaw), px = p[0] - Math.sin(r) * .16, pz = p[2] + Math.cos(r) * .16;
        shine += dt;
        double beat = .5 + .5 * Math.sin(shine * 7);
        // It does not fly and has no age: one in every picture, however slowly the world goes.
        s.motes.add(new Stage.Mote("star", px, p[1], pz, (float) (.34 + .16 * beat), 0, 1, .914f, .69f, 1, 2.2f));
        if (shine > .9f) {
            shine = 0;
            Dust.mote("ring", px, p[1], pz, 0, 0, 0, 1.3, -2.4, 0xFFC860, .9, 1.6, 0, 0, .5);
        }
    }

    /** Where one of its bones is now, in the world, and which way it points: x y z of each. Null if there is none called that. */
    double[] bone(String name) {
        com.hoard.engine.model.Model.Bone b = pose.model.get(name);
        if (b == null) return null;
        float[] m = pose.at[b.index];
        float g = pose.model.grain, l = (float) Math.max(1e-6, Math.sqrt(m[8] * m[8] + m[9] * m[9] + m[10] * m[10]));
        double[] a = world(new float[]{m[12] / g, m[13] / g, m[14] / g}), c = world(new float[]{m[12] / g - m[8] / l, m[13] / g - m[9] / l, m[14] / g - m[10] / l});
        return new double[]{a[0], a[1], a[2], c[0] - a[0], c[1] - a[1], c[2] - a[2]};
    }

    /** One of its parts has come off, and goes that way. */
    void partOff(String name, double[] way) {
        flash = WHITE;
        if (!(role instanceof Part.Has)) return;
        for (Part p : ((Part.Has) role).parts()) if (p.name.equals(name)) {
            Bits.off(actor, p.bone, way, foe.kind.made, 40);
            double[] at = bone(p.bone);
            if (at != null) Flying.burst(at[0], at[1], at[2], 40, 6, 6, .08, .16, 0x5C4634, 0xBCA98C, 0xE08FA6, 0x9BD94E);
            return;
        }
    }

    private float[][] bulk;
    private final com.hoard.engine.cast.Room room = new com.hoard.engine.cast.Room();

    /** Nobody walks through a dragon, or under one: it takes up room, and whoever is where it wants to be goes somewhere else, quickly but not at once. */
    void push(net.minecraft.entity.player.EntityPlayer p) {
        if (!placed || !(role instanceof Bulk) || course != null || p.noClip || Reckon.on() || motion.dead > 6 || Pup.riding()) return;
        double dx = p.posX - x, dz = p.posZ - z;
        if (dx * dx + dz * dz > 400 || Math.abs(p.posY - y) > 12) return;
        bulk = ((Bulk) role).bulk(pose, bulk);
        float[] me = own(p.posX, p.posY, p.posZ);
        float[] was = own(p.prevPosX, p.posY, p.prevPosZ);
        room.look(((Bulk) role).bulks(), bulk, me[0], me[1], me[2], Fight.I.low() ? .9f : 1.8f, was[0], was[2], .05f);
        if (room.deep <= 0) return;
        double a = Math.toRadians(yaw), cos = Math.cos(a), sin = Math.sin(a);
        // We cannot go further in,
        float right = (float) (-p.motionX * cos - p.motionZ * sin), back = (float) (p.motionX * sin - p.motionZ * cos), lessX = room.less(right, back, true), lessZ = room.less(right, back, false);
        p.motionX -= -cos * lessX + sin * lessZ;
        p.motionZ -= -sin * lessX - cos * lessZ;
        // and are eased out, with our feet still on the ground: to move something along the flat tells it that it is in the air.
        double mx = room.moveX * actor.scale, mz = room.moveZ * actor.scale;
        boolean ground = p.onGround, down = p.isCollidedVertically;
        float fell = p.fallDistance;
        p.moveEntity(-cos * mx + sin * mz, 0, -sin * mx - cos * mz);
        p.onGround = ground;
        p.isCollidedVertically = down;
        p.fallDistance = fell;
    }

    /** Where a place in its own space, in blocks, is in the world. */
    double[] world(float[] at) {
        float[] m = M4.turn(M4.identity(), 1, (float) Math.toRadians(180 - yaw)), o = M4.point(m, at[0] * actor.scale, at[1] * actor.scale, at[2] * actor.scale, new float[3]);
        return new double[]{x + o[0], y + o[1], z + o[2]};
    }

    private float[] own(double wx, double wy, double wz) {
        float[] m = M4.turn(M4.identity(), 1, (float) -Math.toRadians(180 - yaw)), o = M4.point(m, (float) (wx - x), (float) (wy - y), (float) (wz - z), new float[3]);
        for (int i = 0; i < 3; i++) o[i] /= actor.scale;
        return o;
    }

    @Override
    public EntityFoe.Touch touch(double ax, double ay, double az, double bx, double by, double bz, double thick) {
        if (!placed || motion.dead >= 0) return null;
        // Nowhere near?
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.max(1e-9, dx * dx + dy * dy + dz * dz), k = MathHelper.clamp_double(((x - ax) * dx + (y + foe.height / 2 - ay) * dy + (z - az) * dz) / l, 0, 1);
        double ox = ax + dx * k - x, oy = ay + dy * k - y - foe.height / 2, oz = az + dz * k - z, r = Math.max(foe.width, foe.height) * (role instanceof Part.Has ? 3 : 1.1) + thick + (course != null ? 80 : 1);
        if (ox * ox + oy * oy + oz * oz > r * r) return null;
        float[] a = own(ax, ay, az), b = own(bx, by, bz);
        String part = null;
        float along = 2;
        Size size = role.size();
        if (role instanceof Part.Has) {
            Part[] all = ((Part.Has) role).parts();
            for (int i = 0; i < all.length; i++) {
                if (all[i].breaks > 0 && (motion.lost >> i & 1) != 0) continue;
                float t = all[i].touch(pose, a[0], a[1], a[2], b[0], b[1], b[2], (float) thick);
                if (t < along) {
                    along = t;
                    part = all[i].name;
                }
            }
        } else if (!size.parts.isEmpty()) {
            float[] how = {2};
            Size.Part p = size.hit(pose, a, b, (float) thick, how);
            if (p != null) {
                part = p.bone;
                along = how[0];
            }
        } else {
            // No boxes of its own to say: the box it stands in.
            float w = foe.width / 2 + (float) thick, in = 0, out = 1;
            float[] low = {-w, (float) -thick, -w}, high = {w, foe.height + (float) thick, w};
            for (int i = 0; i < 3 && in <= out; i++) {
                float d = b[i] - a[i];
                if (Math.abs(d) < 1e-6f) {
                    if (a[i] < low[i] || a[i] > high[i]) in = 2;
                    continue;
                }
                float t = (low[i] - a[i]) / d, u = (high[i] - a[i]) / d;
                in = Math.max(in, Math.min(t, u));
                out = Math.min(out, Math.max(t, u));
            }
            if (in <= out) {
                along = in;
                part = a[1] + (b[1] - a[1]) * in > foe.height * .7 ? "head" : "body";
            }
        }
        if (part == null || along > 1) return null;
        return new EntityFoe.Touch(part, ax + dx * along, ay + dy * along, az + dz * along, along);
    }
}
