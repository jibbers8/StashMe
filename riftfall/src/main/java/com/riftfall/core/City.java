package com.riftfall.core;

import java.util.Random;

/**
 * What the city says, and what it calls its floors. It is kind, tireless and wrong, and it gets colder on the way down: first it
 * welcomes you, then you are a pest, and by the end it has learnt your name. {@code %s} is where the name goes.
 */
public final class City {
    /** The colour its announcements are written in. */
    public static final int VOICE = 0xBFD9A8;

    private static final String[] FLOORS = {"The Sun Terraces", "The Residences", "The Food Hall", "The Line", "The Park", "The Hive", "The Nursery", "The Works", "The Core"};
    /** Several for each of the first floors, which are seen the most. They are told in order, so the later ones know that you have been before. */
    private static final String[][] ARRIVALS = {
            {"Good morning! Everything here is for you. Please do not touch it.",
             "Good morning! Have we met? The mat says we have met.",
             "You again. We had only just finished watering you.",
             "Welcome back, %s. Your last one came up lovely.",
             "The terraces are open. So is everything growing on them.",
             "We have kept the lift warm, %s. It asked us to."},
            {"Your flat is ready. The last tenant is still part of it.",
             "Residents are reminded that the walls are also residents.",
             "Your neighbours have voted, %s. You are staying."},
            {"Lunch is served. Please form a line, and then a portion.",
             "Today's special is whoever is reading this sign.",
             "You left without finishing, %s. So did it."},
            {"The next tram is delayed by a person on the track. It is you.",
             "Please mind the gap. It has started to mind you."},
            {"Pests have been seen in the park. Two legs, no leaves.",
             "Do keep to the path, %s. It has been moved for you."},
            {"We asked everybody what to do about you. Everybody agreed.",
             "Everybody here has the same idea, %s. It is about you."},
            {"We have grown another %s. This one listens."},
            {"The pumps have matched your heartbeat, %s. Try not to run."},
            {"Nobody ever told us to stop, %s. You could just not mention it."},
    };
    private static final String[] AGAIN = {
            "We grew you some more floors, %s. You seemed to like them.",
            "You already switched us off, %s. We noticed. We minded.",
            "There is no need to keep coming down, %s. We can come up.",
    };
    private static final String[][] CUTTINGS = {
            {"It takes in about a minute. Please do not scratch."},
            {"Side effects include belonging."},
            {"One of these has already chosen you. Choose it back."},
    };
    private static final String[][] SHIFT_OVER = {
            {"Never mind. We will find you somewhere sunny to lie down.", "You did very well. You will do even better as soil."},
            {"The pest has been dealt with. Thank you for your patience.", "Please stay where you are. You are about to be useful."},
            {"We kept a space for you, %s. We have kept one for everybody.", "There, %s. That is what being looked after feels like."},
    };
    /**
     * What a flowered loudspeaker says while it stands, warm floors first. Each is short enough to be read over a fight.
     */
    public static final String[][] LOUDSPEAKER = {
            {"This is a public announcement. This is a public announcement.",
             "Would the owner of a small red bicycle please come and collect its teeth.",
             "Lost children are reminded that they are not lost. We know exactly where they are.",
             "The swimming pool is now open. The swimming pool is now closed. The swimming pool is full.",
             "Today is a Tuesday. It will be a Tuesday until further notice."},
            {"Staff announcement. There are people in the building.",
             "Do not feed the visitors. The visitors are the feed.",
             "If you see somebody without leaves, tell a member of staff, or a hedge.",
             "Please do not hit the loudspeakers. We can hear you perfectly well.",
             "This announcement has been going on for eleven years. Thank you for listening."},
            {"Somebody left a voice down here, %s. We have been trying it on.",
             "Your mother called, %s. We told her you had settled in.",
             "You may switch us off, %s. The next one will say this again.",
             "We are not angry, %s. We are load-bearing.",
             "Nobody is coming, %s. We have cancelled the trams."},
    };

    private City() {}

    private static int band(int floor) {
        return Math.min(2, floor / Scaling.FLOORS_PER_ACT);
    }

    /** What a floor is called. Past the ninth they come round again, and are counted. */
    public static String floor(int floor) {
        return FLOORS[floor % FLOORS.length] + (floor < FLOORS.length ? "" : " +" + (floor - FLOORS.length + 1));
    }

    /** Said over the public address as a party arrives. shifts is how often this one has been down before. */
    public static String arrival(int floor, String name, int shifts) {
        String[] s = floor < ARRIVALS.length ? ARRIVALS[floor] : AGAIN;
        // Once they have all been heard the first is left out: nobody is new twice.
        int n = floor >= ARRIVALS.length ? (floor - ARRIVALS.length) % s.length : shifts < s.length || s.length == 1 ? Math.min(shifts, s.length - 1) : 1 + (shifts - 1) % (s.length - 1);
        return to(s[n], name);
    }

    /** What is written over three cuttings when no one system is offering them. */
    public static String cuttings(int floor) {
        return CUTTINGS[band(floor)][0];
    }

    /** Once everybody is down. */
    public static String over(int floor, Random r, String name) {
        String[] s = SHIFT_OVER[band(floor)];
        return to(s[r.nextInt(s.length)], name);
    }

    /** One line for a loudspeaker. A different n gives a different line, until they run out. */
    public static String loudspeaker(int floor, int n, String name) {
        String[] s = LOUDSPEAKER[band(floor)];
        return to(s[Math.floorMod(n, s.length)], name);
    }

    /** What is announced when a boss dies. */
    public static String fell(int floor) {
        if (floor % Scaling.STORY_FLOORS == 4) return "Boat nine is in";
        if (floor % Scaling.STORY_FLOORS == 6) return "The nursery is asleep";
        if (floor % FLOORS.length == 1) return "The meeting is closed";
        if (floor % FLOORS.length == 3) return "The 8:15 has arrived";
        String[] s = {"The kitchen is closed", "The hive is quiet", "It has stopped"};
        if (floor == 0) return "The grass may do as it likes";
        if (floor == 7) return "The pressure is off";
        return s[Scaling.act(floor)];
    }

    /** Says one thing on the way down and a colder one once the floors stop being friendly. */
    static String pick(int floor, String warm, String cold) {
        return floor < 5 ? warm : cold;
    }

    public static String to(String line, String name) {
        return line.replace("%s", name);
    }

    /** One of two lines, by depth, with the name of whoever is listening put in. */
    public static String say(int floor, String name, String warm, String cold) {
        return to(pick(floor, warm, cold), name);
    }
}
