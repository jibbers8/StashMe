package com.riftfall.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Decides what each step of a floor offers. A floor opens with a choice of grafts, takes a breath before its boss, and in between never offers two quiet rooms
 * running or the same thing behind two doors. The same (seed, floor) always yields the same offers, whichever doors are taken.
 */
public final class FloorGenerator {
    private FloorGenerator() {}

    /** What a Help Point can be, by the name it is unlocked under. Those without one are always there. */
    static final String[] EVENTS = {null, "RAFFLE", "PARCEL", null, "EXCHANGE", null, "POOL", null};
    /** The other two kinds of place that have to be grown: a fight over one marked champion, and a room behind a wall. */
    static final String BOUNTY = "BOUNTY", SECRET = "SECRET";

    /** With every kind of place in it. */
    public static FloorLayout generate(long runSeed, int floor) {
        return generate(runSeed, floor, null, Collections.<String>emptyList());
    }

    /**
     * places are the ones somebody in the party has grown, or null for all of them; what is left out changes nothing else
     * about the floor. due have not been seen yet, and the first floors make sure that they are.
     */
    public static FloorLayout generate(long runSeed, int floor, Set<String> places, List<String> due) {
        return new Maker(mix(runSeed, floor), floor, places, due).make();
    }

    static long mix(long seed, int floor) {
        long z = seed + (floor + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    private static final class Maker {
        private final long seed;
        private final int floor;
        private final Set<String> places;
        private final List<String> due;
        private final Random rand;
        private final List<Room> rooms = new ArrayList<Room>();
        private final List<List<Room>> steps = new ArrayList<List<Room>>();
        private final List<Patron> patrons = new ArrayList<Patron>(Arrays.asList(Patron.values()));
        private int patron;

        Maker(long seed, int floor, Set<String> places, List<String> due) {
            this.seed = seed;
            this.floor = floor;
            this.places = places;
            this.due = due;
            rand = new Random(seed);
        }

        FloorLayout make() {
            int n = Scaling.rooms(floor, rand.nextInt(2));
            Collections.shuffle(patrons, rand);
            Room start = add(step(), RoomType.START);
            start.cleared = true;

            // The first doors: which system to begin with.
            List<Room> first = step();
            for (int i = 2 + rand.nextInt(2); i > 0; i--) boon(add(first, RoomType.COMBAT));

            // Where the quiet rooms are offered, with a fight or two between any two of them, and the best of them on every floor.
            Map<Integer, RoomType> quiet = new HashMap<Integer, RoomType>();
            List<RoomType> deck = new ArrayList<RoomType>(Arrays.asList(RoomType.TREASURE, RoomType.EVENT));
            Collections.shuffle(deck, rand);
            List<RoomType> more = Arrays.asList(RoomType.SHOP, rand.nextBoolean() ? RoomType.FORGE : RoomType.EVENT);
            Collections.shuffle(more, rand);
            deck.addAll(more);
            // Short floors only have the one.
            if (wanted() >= 0) Collections.swap(deck, 0, deck.indexOf(RoomType.EVENT));
            int loose = (n - 3) % 2;
            for (int d = 2 + (loose == 1 && rand.nextBoolean() ? 1 : 0); d < n - 1 && !deck.isEmpty(); d += 2) quiet.put(d, deck.remove(0));
            // And where something worse is, for whoever wants paying better.
            List<Integer> hard = new ArrayList<Integer>();
            for (int d = floor == 0 ? 3 : 2; d < n; d++) hard.add(d);
            Collections.shuffle(hard, rand);
            hard = hard.subList(0, Math.min(hard.size(), 2 + (n > 8 ? 1 : 0)));
            // One relic to half the floors besides the boss's, with the champion or in the lockers, so that owning one still says something.
            boolean spare = rand.nextBoolean(), champion = spare && rand.nextBoolean(), guarded = champion;

            boolean single = false, altar = false;
            for (int d = 2; d < n; d++) {
                List<Room> s = step();
                int roll = rand.nextInt(100), many = roll < 20 ? 1 : roll < 62 ? 2 : 3;
                // What is not a fight is never the only way on, and neither is the worst of them.
                int must = (quiet.containsKey(d) ? 1 : 0) + (hard.contains(d) ? 1 : 0);
                if (must > 0) many = Math.max(many, must + 1);
                if (many == 1 && single) many = 2;
                // The lockers have a front and a back, and nothing can leave by the back.
                if (altar) many = Math.min(many, 2);
                // One of these two leaves a side free for the way into a room behind the wall.
                if (floor == 0 && (d == 3 || d == 4) && must < 2 && due.contains(SECRET)) many = Math.min(many, 2);
                altar = quiet.get(d) == RoomType.TREASURE;
                single = many == 1;
                if (quiet.containsKey(d)) {
                    Room q = add(s, quiet.get(d));
                    if (q.type == RoomType.TREASURE) q.relic = spare && !champion;
                }
                Set<RewardType> paid = new HashSet<RewardType>();
                if (hard.contains(d)) {
                    Room e = add(s, RoomType.ELITE);
                    if (guarded) e.reward = RewardType.RELIC;
                    else if (rand.nextBoolean()) boon(e);
                    else e.reward = RewardType.TEMPER;
                    guarded = false;
                    paid.add(e.reward);
                }
                while (s.size() < many) {
                    Room r = add(s, RoomType.COMBAT);
                    do {
                        int p = rand.nextInt(100);
                        r.reward = p < 40 ? RewardType.BOON : p < 62 ? RewardType.GOLD : p < 81 ? RewardType.VITALITY : RewardType.TEMPER;
                    } while (!paid.add(r.reward));
                    if (r.reward == RewardType.BOON) boon(r);
                    int o = rand.nextInt(100);
                    // Nobody is asked to hold out before they have been shown what against.
                    r.objective = o < 50 || o >= 86 && (d < 4 || !open(BOUNTY)) || o < 68 && floor == 0 && d < 3 ? Objective.SLAY : o < 68 ? Objective.SURVIVE : o < 86 ? Objective.ANCHORS : Objective.BOUNTY;
                    if (floor == 0 && d == 4 && due.contains(BOUNTY)) r.objective = Objective.BOUNTY;
                }
                Collections.shuffle(s, rand);
            }

            // A breath, and the last chance to spend anything.
            List<Room> last = step();
            add(last, RoomType.REST);
            add(last, RoomType.SHOP);
            if (rand.nextInt(3) == 0) add(last, RoomType.FORGE);
            Room boss = add(step(), RoomType.BOSS);
            boss.reward = RewardType.RELIC;

            shape();
            doors();
            events();
            boolean hidden = rand.nextInt(100) < 45 && open(SECRET);
            if (floor == 0 && due.contains(SECRET)) secret(sureStep(n));
            else if (hidden) secret(2 + rand.nextInt(n - 3));
            return new FloorLayout(floor, seed, steps, rooms);
        }

        private boolean open(String place) {
            return places == null || places.contains(place);
        }

        /** The Help Point this floor has to have, one to a floor for as many as are due, or -1. */
        private int wanted() {
            int seen = 0;
            for (int i = 0; i < EVENTS.length; i++) if (EVENTS[i] != null && due.contains(EVENTS[i]) && seen++ == floor) return i;
            return -1;
        }

        /** What each Help Point is: never the same twice on a floor, and one that is due comes first. */
        private void events() {
            List<Integer> left = new ArrayList<Integer>();
            for (int i = 0; i < EVENTS.length; i++) if (EVENTS[i] == null || open(EVENTS[i])) left.add(i);
            int first = wanted();
            for (Room r : rooms) {
                if (r.type != RoomType.EVENT) continue;
                r.event = left.remove(first >= 0 && left.contains(first) ? left.indexOf(first) : r.variant % left.size());
                first = -1;
            }
        }

        private List<Room> step() {
            List<Room> s = new ArrayList<Room>();
            steps.add(s);
            return s;
        }

        private Room add(List<Room> step, RoomType t) {
            Room r = new Room(rooms.size(), 0, 0);
            r.type = t;
            r.depth = steps.size() - 1;
            r.variant = rand.nextInt(8);
            r.turn = rand.nextInt(4);
            r.decorSeed = rand.nextLong();
            rooms.add(r);
            step.add(r);
            return r;
        }

        /** They take turns, so no two doors of one room ever belong to the same system. */
        private void boon(Room r) {
            r.reward = RewardType.BOON;
            r.patron = patrons.get(patron++ % patrons.size());
        }

        /** Gives every fight the place that was offered longest ago, so that no two doors lead to the same one. */
        private void shape() {
            List<RoomShape> places = new ArrayList<RoomShape>(Arrays.asList(floor == 0 ? RoomShape.terraces() : RoomShape.fights(Scaling.act(floor))));
            Collections.shuffle(places, rand);
            for (List<Room> s : steps)
                for (Room r : s) {
                    if (r.type == RoomType.BOSS) r.shape = RoomShape.arena(floor);
                    else if (!r.type.fight) r.shape = quiet(r.type);
                    else {
                        r.shape = places.remove(rand.nextInt(2));
                        places.add(r.shape);
                    }
                }
        }

        private RoomShape quiet(RoomType t) {
            return floor == 0 ? RoomShape.terrace(t) : RoomShape.quiet(t);
        }

        /** Which side each way on is, counted from the way in until it is known where that is. */
        private void doors() {
            for (int i = 0; i + 1 < steps.size(); i++)
                for (Room r : steps.get(i)) {
                    List<Room> on = new ArrayList<Room>(steps.get(i + 1));
                    Integer[] sides = {1, 2, 3};
                    Collections.shuffle(Arrays.asList(sides), rand);
                    for (int k = 0; k < on.size(); k++) r.next[sides[k]] = on.get(k);
                }
        }

        /** The step at which most of the rooms have a side to spare, so that it hardly matters which is taken. */
        private int sureStep(int n) {
            int best = 2;
            double most = -1;
            for (int s = 2; s < n; s++) {
                double free = 0;
                for (Room r : steps.get(s)) if (r.shape != RoomShape.APSE && steps.get(s + 1).size() < 3) free += 1.0 / steps.get(s).size();
                if (free > most) {
                    most = free;
                    best = s;
                }
            }
            return best;
        }

        /** Off one of the rooms of a step, on a side that has nothing else. */
        private void secret(int step) {
            for (Room r : steps.get(step)) {
                if (r.shape == RoomShape.APSE) continue;
                for (int d = 1; d < 4; d++) {
                    if (r.next[d] != null) continue;
                    Room s = new Room(rooms.size(), 0, 0);
                    s.type = RoomType.SECRET;
                    s.depth = step;
                    s.variant = rand.nextInt(8);
                    s.turn = rand.nextInt(4);
                    s.decorSeed = rand.nextLong();
                    s.shape = quiet(s.type);
                    rooms.add(s);
                    r.next[d] = s;
                    break;
                }
            }
        }
    }

    /** Turns a room so that it is entered from a given side, or from none, and gives it its doors. */
    static void settle(Room r, int entry) {
        Room[] on = r.next.clone();
        r.entry = entry;
        int turn = entry < 0 ? 0 : entry;
        for (int d = 0; d < 4; d++) {
            r.next[(d + turn) % 4] = on[d];
            r.doors[(d + turn) % 4] = on[d] != null || d == 0 && entry >= 0;
            r.hidden[(d + turn) % 4] = on[d] != null && on[d].type == RoomType.SECRET || d == 0 && r.type == RoomType.SECRET;
        }
        // An altar is met from the front.
        if (r.shape == RoomShape.APSE) for (int i = 0; i < 4 && (r.doors[(r.turn + 1) % 4] || !r.doors[(r.turn + 3) % 4]); i++) r.turn = (r.turn + 1) % 4;
        r.halfX = r.turn % 2 == 0 ? r.shape.length : r.shape.width;
        r.halfZ = r.turn % 2 == 0 ? r.shape.width : r.shape.length;
    }
}
