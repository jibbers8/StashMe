package com.hoard.engine.gl;

import com.hoard.engine.model.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * One moment, as it is to be drawn: where we look from and everybody who is on. The game fills it in every frame, the renderer only
 * reads it. Neither knows anything else about the other.
 */
public final class Stage {
    /** The eye, in blocks. */
    public double x, y, z;
    /** Degrees, as Minecraft has them: yaw 0 looks south (+z), 90 west; pitch 90 looks down. Fov is up and down. */
    public float yaw, pitch, roll, fov = 70;
    public int width, height;
    /** Seconds since we came in. Everything that moves by itself goes by this. */
    public float time;
    /** Real light, or what Minecraft would draw. See docs/ART.md. */
    public boolean rich = true;
    /** How much work the picture may be. The options menu sets it and it stays. */
    public Quality quality = new Quality();
    /** Blocks we can see across. */
    public float far = 512;
    /** Spring, running outwards: from where, and how far it has got. */
    public float springX, springZ, springFar;

    public final List<Actor> actors = new ArrayList<Actor>();
    /** In our own hands: placed in the space of the eye (x right, y up, z behind us), drawn over everything else. */
    public final List<Actor> hands = new ArrayList<Actor>();
    public final List<Lamp> lamps = new ArrayList<Lamp>();

    /** Somebody or something, standing somewhere. */
    public static final class Actor {
        public final Pose pose;
        public double x, y, z;
        /** Degrees, turned and leant before being put down there. */
        public float yaw, pitch, roll, scale = 1;
        /** Shines this colour this much over its own paint: for the moment after a blow. */
        public float flashRed = 1, flashGreen = 1, flashBlue = 1, flash;
        /** 0 is all there, 1 is gone: eaten away pixel by pixel. */
        public float gone;

        public Actor(Pose pose) {
            this.pose = pose;
        }

        public Actor at(double x, double y, double z, float yaw) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            return this;
        }
    }

    /** A light that comes and goes: a spell, a torch in a hand, a breath of fire. */
    public static final class Lamp {
        public final double x, y, z;
        public final float red, green, blue, reach;

        public Lamp(double x, double y, double z, float red, float green, float blue, float reach) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.reach = reach;
        }
    }

    // ---- what magic, dust and blood are made of. Whoever makes an effect keeps its own list of what is alive and puts it here each frame.

    /** Small square pictures that always face us: sparks, dust, embers, leaves, runes. Named after a file in assets/hoard/motes. */
    public static final class Mote {
        public final String picture;
        public final double x, y, z;
        /** Across, in blocks, and how it is turned, in degrees. */
        public final float size, turn;
        public final float red, green, blue, alpha;
        /** 0 is lit like the land it is over, 1 shines by itself, more than 1 blooms. */
        public final float glow;

        public Mote(String picture, double x, double y, double z, float size, float turn, float red, float green, float blue, float alpha, float glow) {
            this.picture = picture;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.turn = turn;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
            this.glow = glow;
        }
    }

    /** A band through these places, for the path of a blade, a bolt of lightning, a beam or a tail of fire. */
    public static final class Ribbon {
        /** Along its middle, x y z each, oldest first. */
        public final double[] at;
        /** One for each place: how wide it is there, and how much of it there is. */
        public final float[] width, alpha;
        public final float red, green, blue, glow;
        /** If set, x y z for each place: which way its width runs. If not, it turns to face us. */
        public float[] across;
        /** A picture in assets/hoard/motes stretched along it, or null for plain. */
        public String picture;

        public Ribbon(double[] at, float[] width, float[] alpha, float red, float green, float blue, float glow) {
            this.at = at;
            this.width = width;
            this.alpha = alpha;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.glow = glow;
        }
    }

    /** A picture lying on whatever ground is there: scorches, cracks, blood, a spell circle, frost. */
    public static final class Mark {
        public final String picture;
        public final double x, y, z;
        public final float size, turn, red, green, blue, alpha, glow;

        public Mark(String picture, double x, double y, double z, float size, float turn, float red, float green, float blue, float alpha, float glow) {
            this.picture = picture;
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.turn = turn;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
            this.glow = glow;
        }
    }

    /** A little solid cube, for what flies off things: splinters, crumbs of stone, bone, clods, sparks of ice. */
    public static final class Chip {
        /** Its middle. */
        public final double x, y, z;
        /** Along an edge, in blocks: 1/16 is one pixel of a tile. Turns are in degrees. */
        public final float size, yaw, pitch, roll, red, green, blue;
        /** 0 is lit like the land it is over, 1 shines by itself, more than 1 blooms. */
        public final float glow;

        public Chip(double x, double y, double z, float size, float yaw, float pitch, float roll, float red, float green, float blue, float glow) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.yaw = yaw;
            this.pitch = pitch;
            this.roll = roll;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.glow = glow;
        }
    }

    public final List<Mote> motes = new ArrayList<Mote>();
    public final List<Chip> chips = new ArrayList<Chip>();
    public final List<Ribbon> ribbons = new ArrayList<Ribbon>();
    public final List<Mark> marks = new ArrayList<Mark>();

    // ---- what a blow or a spell does to the whole picture, 0 to 1 unless said

    /** Red at the edges. */
    public float hurt;
    /** How far the colour has drained: slow time, dying. */
    public float grey;
    /** The picture pulled outward from the middle for an instant: a heavy blow, a dash. */
    public float punch;
    public float flashRed, flashGreen, flashBlue, flash;
    /** Black bars, for the few moments the game takes hold of the camera. */
    public float bars;
    /** Everything fades to black. */
    public float dark;

    public void clear() {
        actors.clear();
        hands.clear();
        lamps.clear();
        motes.clear();
        ribbons.clear();
        marks.clear();
        chips.clear();
    }
}
