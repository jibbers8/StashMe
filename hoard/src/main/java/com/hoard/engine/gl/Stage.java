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
    /** Spring, running outwards: from where, and how far it has got. */
    public float springX, springZ, springFar;

    /** The same change coming up everywhere at once, patch by patch: 0 autumn, 1 spring. */
    public float spring;
    /** Whether anything will burn in the cold north: 0 until Kiln is dead, then up to 1. */
    public float fires;
    /** How far every flame in the land is held down, 0 to 1: at 1 they lie low and blue and give next to no light. Back to 0 with every frame. */
    public float hush;
    /** How far the eye is down in water that is not the country's: 0 to 1, and back to 0 with every frame. Green and dim, but one sees across a hall. */
    public float deep;
    /** What somebody who arranges this evening may do to the light and the air of a place. */
    public final Mood mood = new Mood();

    /**
     * A few smooth handles on the light and the air. Each is gone with every frame unless it is set again, so ease it in and out yourself:
     * how much goes from 0 to 1 and over three or four seconds nobody will see it begin. One of each at a time. The same in both looks.
     */
    public static final class Mood {
        double shaftX, shaftY, shaftZ, shadowX, shadowZ, gustX, gustZ, mistX, mistY, mistZ, windowX, windowY, windowZ;
        double starX, starZ;
        float night, star, shaftWide, shaft, shadowWide, shadow, gustEast, gustSouth, gust, mistWide, mistHigh, mist, window;

        /** Light through a gap in the cloud onto this spot of ground, from the side the sun is on. Wide is its radius: 6 for a grave, 30 for a hill. */
        public void shaft(double x, double y, double z, float wide, float much) {
            shaftX = x;
            shaftY = y;
            shaftZ = z;
            shaftWide = Math.max(1, wide);
            shaft = much;
        }

        /** The shadow of a cloud on the land, 40 to 150 blocks in radius. It is for you to move, 4 to 8 blocks a second. */
        public void shadow(double x, double z, float wide, float much) {
            shadowX = x;
            shadowZ = z;
            shadowWide = Math.max(8, wide);
            shadow = much;
        }

        /** A gust, with the middle of its front here, going towards there. It is 50 blocks across; move it 9 to 14 blocks a second. Grass and leaves go down before it and some fly with it. */
        public void gust(double x, double z, double toX, double toZ, float much) {
            double l = Math.max(1e-6, Math.sqrt((toX - x) * (toX - x) + (toZ - z) * (toZ - z)));
            gustX = x;
            gustZ = z;
            gustEast = (float) ((toX - x) / l);
            gustSouth = (float) ((toZ - z) / l);
            gust = much;
        }

        /** Mist lying in a hollow: its middle, on the ground, how far it reaches and how high it lies. 1 is so thick that one cannot see across it. */
        public void mist(double x, double y, double z, float wide, float high, float much) {
            mistX = x;
            mistY = y;
            mistZ = z;
            mistWide = Math.max(1, wide);
            mistHigh = Math.max(.5f, high);
            mist = much;
        }

        /** In all the water round us it is night: the stars are in it and the lamps along the shore, and it lies still. Whatever stands on the shore stands in it too. */
        public void night(float much) {
            night = much;
        }

        /** A star that falls slowly down the sky and is lost behind this place, however far that is. How far it has got goes from 0 to 1, in about three seconds. */
        public void star(double x, double z, float fallen) {
            starX = x;
            starZ = z;
            star = fallen;
        }

        /** One lit window: the middle of the block of glass, shutter or lattice that is to shine. */
        public void window(double x, double y, double z, float much) {
            windowX = x;
            windowY = y;
            windowZ = z;
            window = much;
        }

        void clear() {
            night = star = shaft = shadow = gust = mist = window = 0;
        }
    }

    // ---- the sky. All of these go from 0 to 1 and may be moved as slowly or quickly as the story wants.

    /** 0 is the evening that never ends, 1 the sun gone and the sky dark. */
    public float night;
    /** From the dark to a morning with the sun in the east. Only means something once night is 1. */
    public float dawn;
    /** How many of the stars there ever will be are out. A few are from the start, low in the east. */
    public float stars = .18f;
    /** The ghosts of the country rising as lanterns, 0 on the ground, 1 all in their places among the stars, where they stay. Give it about forty seconds. */
    public float lanterns;
    /** Whether the dragon is round the sun: 0 when she is somewhere nearer. */
    public float vesper = 1;
    /** How big the sun is, 1 as usual: it grows as we fly to it. */
    public float sun = 1;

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
        /** Above 0: that colour lies in fine cracks all over it and nowhere else, and this is by how much they glow. */
        public float rim;
        /** Where in the world it was struck and how wide a patch round that takes the colour. With no width, all of it does. */
        public double struckX, struckY, struckZ;
        public float struckWide;
        /** 0 is all there, 1 is gone: eaten away pixel by pixel. */
        public float gone;
        /** Whatever of it is nearer to our eyes than this many blocks goes to pieces. 0 for nothing. */
        public float near;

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
        /** In our own hands: everything else thins out when it is right in our face, this does not. */
        public boolean held;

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

    /** A ring running out over water, from a foot, a fish, a stone, a drop: where and when it began, and how hard, .2 for a drop to 1 for a body. Keep one here for about four seconds. */
    public static final class Ring {
        public final double x, z;
        public final float began, hard;

        public Ring(double x, double z, float began, float hard) {
            this.x = x;
            this.z = z;
            this.began = began;
            this.hard = hard;
        }
    }

    /**
     * Water that stands where the map has none, and may rise and fall: a square of it with a height for every corner of its net, in rows from
     * north to south. What of it lies under the ground is not seen, so it ends wherever it is let down into the floor.
     */
    public static final class Flood {
        /** Its north-west corner, and how wide one mesh is. */
        public double x, z;
        public float mesh;
        /** Meshes along each side, and (n + 1) * (n + 1) heights in the world. */
        public int n;
        public float[] high;
        /** For each corner how white it is there, 0 to 1. */
        public float[] white;
    }

    public final List<Flood> floods = new ArrayList<Flood>();
    public final List<Ring> rings = new ArrayList<Ring>();
    public final List<Mote> motes = new ArrayList<Mote>();
    public final List<Chip> chips = new ArrayList<Chip>();
    public final List<Ribbon> ribbons = new ArrayList<Ribbon>();
    public final List<Mark> marks = new ArrayList<Mark>();
    /** What warns of something: over every other mark. */
    public final List<Mark> warnings = new ArrayList<Mark>();

    // ---- what a blow or a spell does to the whole picture, 0 to 1 unless said

    /** Red at the edges. */
    public float hurt;
    /** Which edge of the picture it came from, right and up; nought for all round. */
    public float hurtX, hurtY;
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
        hush = 0;
        deep = 0;
        mood.clear();
        actors.clear();
        hands.clear();
        lamps.clear();
        motes.clear();
        ribbons.clear();
        marks.clear();
        warnings.clear();
        chips.clear();
        rings.clear();
        floods.clear();
    }
}
