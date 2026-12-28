package com.riftfall.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.*;

public class CoreTest {
    private static final int[] NO_PACTS = new int[Pact.values().length];

    /** Every room that would be seen on one walk down a floor, choosing doors at random: those taken and those only offered. */
    private static List<Room> met(FloorLayout l, Random rand) {
        List<Room> all = new java.util.ArrayList<Room>();
        Room here = l.start();
        all.add(here);
        while (here != l.boss()) {
            List<Room> on = l.open(here), ways = new java.util.ArrayList<Room>();
            all.addAll(on);
            for (Room r : on) if (r.type != RoomType.SECRET) ways.add(r);
            Room next = ways.get(rand.nextInt(ways.size()));
            for (Room r : new java.util.ArrayList<Room>(l.standing())) if (r != next) l.close(r);
            here = next;
        }
        return all;
    }

    private static List<Room> met(long seed, int floor) {
        return met(FloorGenerator.generate(seed, floor), new Random(seed * 31 + floor));
    }

    /** Six to ten rooms with one to three doors on from each, and then the boss. */
    @Test
    public void everyWalkEndsAtTheBoss() {
        boolean[] lengths = new boolean[12], choices = new boolean[4];
        for (long seed = 0; seed < 3000; seed++) {
            for (int floor = 0; floor < 10; floor++) {
                String where = "seed " + seed + " floor " + floor;
                FloorLayout l = FloorGenerator.generate(seed, floor);
                Random rand = new Random(seed + floor);
                int n = l.steps.size() - 2, quiet = 0;
                lengths[n] = true;
                assertTrue(where + " has " + n + " rooms", n >= 6 && n <= 10);
                Room here = l.start();
                for (int step = 0; here != l.boss(); step++) {
                    assertEquals(where, step, here.depth);
                    List<Room> on = l.open(here), ways = new java.util.ArrayList<Room>();
                    Set<String> behind = new HashSet<String>();
                    int calm = 0;
                    for (Room r : on) {
                        int d = (r.entry + 2) % 4;
                        assertSame(where, r, l.neighbor(here, d));
                        assertSame(where, here, l.neighbor(r, r.entry));
                        assertTrue(where + " one-way door", here.doors[d] && r.doors[r.entry]);
                        assertEquals(where, r.type == RoomType.SECRET, here.hidden[d]);
                        assertEquals(where, r.type == RoomType.SECRET, r.hidden[r.entry]);
                        assertTrue(where + " room overflows its cell", Math.max(r.halfX, r.halfZ) + 4 < FloorLayout.CELL / 2);
                        assertTrue(where + " leaves its ground", r.gx > 0 && r.gz > 0 && r.gx < 24 && r.gz < 24);
                        if (r.reward == RewardType.BOON) assertNotNull(where, r.patron);
                        if (r.type == RoomType.SECRET) continue;
                        ways.add(r);
                        if (!r.type.fight) calm++;
                        assertTrue(where + " offers the same twice", behind.add(r.type + " " + r.reward + " " + r.patron));
                    }
                    for (int d = 0; d < 4; d++) assertEquals(where + " door into nothing", here.doors[d], d == here.entry || l.neighbor(here, d) != null);
                    assertEquals(where, here.exits(), ways.size());
                    assertTrue(where + " has " + ways.size() + " ways on", ways.size() >= 1 && ways.size() <= 3);
                    choices[ways.size()] = true;
                    boolean last = step == n - 1;
                    if (last) assertEquals(where + " no breath before the boss", ways.size(), calm);
                    else {
                        assertTrue(where + " quiet and nothing else", ways.size() == 1 && ways.get(0) == l.boss() || calm < ways.size());
                        assertTrue(where + " two quiet offers running", calm <= 1 && (calm == 0 || quiet == 0));
                    }
                    quiet = calm;
                    if (step == 0) for (Room r : ways) assertEquals(where, RewardType.BOON, r.reward);
                    here = ways.get(rand.nextInt(ways.size()));
                    // Anything else goes once somebody has chosen, and what comes next has to have room to stand.
                    for (Room r : new java.util.ArrayList<Room>(l.standing())) if (r != here) l.close(r);
                }
                assertEquals(where + " more than one way into the boss", 1, l.boss().doorCount());
            }
        }
        for (int n = 6; n <= 10; n++) assertTrue("no floor of " + n, lengths[n]);
        for (int n = 1; n <= 3; n++) assertTrue("never " + n + " doors", choices[n]);
    }

    @Test
    public void floorsAreDeterministic() {
        for (long seed = 0; seed < 200; seed++) {
            List<Room> a = met(seed, 4), b = met(seed, 4);
            assertEquals(a.size(), b.size());
            for (int i = 0; i < a.size(); i++) {
                assertEquals(a.get(i).type, b.get(i).type);
                assertEquals(a.get(i).decorSeed, b.get(i).decorSeed);
                assertEquals(a.get(i).gx * 100 + a.get(i).gz, b.get(i).gx * 100 + b.get(i).gz);
            }
        }
    }

    @Test
    public void boonOffersAreDistinctAndEligible() {
        Random rand = new Random(5);
        for (int run = 0; run < 3000; run++) {
            Build b = new Build(PlayerClass.VANGUARD, null);
            for (int i = 0; i < 40; i++) {
                List<Boon> offer = Boons.offer(rand, b, Patron.values()[rand.nextInt(6)], 3, .3f);
                assertEquals(3, new HashSet<Boon>(offer).size());
                for (Boon x : offer) assertTrue(Boons.eligible(x, b));
                b.addBoon(offer.get(rand.nextInt(3)).id);
            }
        }
    }

    @Test
    public void duosNeedBothPatrons() {
        Build b = new Build(PlayerClass.SHADE, null);
        Boon duo = Boons.get("thermal_shock");
        b.addBoon("ember_touch");
        b.addBoon("kindling");
        b.addBoon("rime_edge");
        assertFalse(Boons.eligible(duo, b));
        b.addBoon("brittle");
        assertTrue(Boons.eligible(duo, b));
    }

    /** Two of each system is not enough: what the hybrid works on has to be there as well. */
    @Test
    public void hybridsComeWithTheirParts() {
        Build b = new Build(PlayerClass.VANGUARD, null);
        for (String id : new String[]{"scorched_earth", "combustion", "tailwind", "quickened", "ironhide", "vitality"}) b.addBoon(id);
        assertFalse("nothing sends out lightning", Boons.eligible(Boons.get("plasma"), b));
        assertFalse("nothing shakes the ground", Boons.eligible(Boons.get("rolling_thunder"), b));
        b.addBoon("aftershock");
        assertTrue(Boons.eligible(Boons.get("rolling_thunder"), b));
        Random rand = new Random(11);
        for (int n = 0; n < 600; n++) {
            Build x = new Build(PlayerClass.values()[n % 6], n % 2 == 0 ? null : new HashSet<String>());
            for (int i = 0; i < 40; i++) {
                List<Boon> crossed = Boons.crossed(x, null), offer = Boons.offer(rand, x, null, 3, .3f, crossed.isEmpty() ? new String[0] : new String[]{crossed.get(0).id});
                if (!crossed.isEmpty()) assertTrue("a hybrid that is due comes", offer.contains(crossed.get(0)));
                int duos = 0;
                for (Boon o : offer) {
                    if (!o.isDuo()) continue;
                    duos++;
                    assertTrue(o.id, x.open(o.id) && x.patronCount(o.patron) >= 2 && x.patronCount(o.patron2) >= 2);
                    assertNull(o.id, Synergy.missing(x, o.wants()));
                    boolean part = o.parts().length == 0;
                    for (String id : o.parts()) part |= x.owns(id);
                    assertTrue(o.id, part);
                }
                assertTrue(duos <= 1);
                assertEquals(3, new HashSet<Boon>(offer).size());
                x.addBoon(offer.get(rand.nextInt(3)).id);
            }
        }
    }

    /** Whoever has unlocked nothing still gets three of everything for a whole shift, down to the last boss. */
    @Test
    public void lockedThingsStayOut() {
        Set<String> none = new HashSet<String>();
        Random rand = new Random(4);
        for (int n = 0; n < 400; n++) {
            Build b = new Build(PlayerClass.values()[n % 3], none);
            b.setWeapon(new Weapon(b.cls.weapon, Rarity.COMMON, 0));
            for (int i = 0; i < 55; i++) {
                List<Patron> doors = new java.util.ArrayList<Patron>();
                for (Patron p : Patron.values()) if (b.followed() < Boons.FOLLOWED || b.patronCount(p) > 0) doors.add(p);
                List<Boon> o = Boons.offer(rand, b, doors.get(rand.nextInt(doors.size())), 3, 0);
                assertEquals("offer " + i, 3, new HashSet<Boon>(o).size());
                for (Boon x : o) assertTrue(x.id, b.open(x.id));
                b.addBoon(o.get(rand.nextInt(3)).id);
            }
            for (int i = 0; i < 19; i++) {
                List<Relic> r = Relics.offer(rand, b, 3, 0, i % 3 == 2 ? Rarity.EPIC : Rarity.RARE);
                assertEquals("piece " + i, 3, new HashSet<Relic>(r).size());
                for (Relic x : r) assertTrue(x.id, b.open(x.id));
                b.addRelic(r.get(0).id);
            }
            assertTrue(b.open(Weapon.drop(rand, b, 3, 1).type.name()));
        }
    }

    /** A build that has its three systems is left alone by the rest, unless it asks for one of them by name. */
    @Test
    public void threeSystemsAreEnough() {
        Random rand = new Random(6);
        int strange = 0, all = 0;
        for (int n = 0; n < 300; n++) {
            Build b = new Build(PlayerClass.VANGUARD, null);
            for (String id : new String[]{"ember_touch", "rime_edge", "ironhide"}) b.addBoon(id);
            for (int i = 0; i < 20; i++) {
                for (Boon x : Boons.offer(rand, b, null, 3, 0)) {
                    all++;
                    if (b.patronCount(x.patron) == 0) strange++;
                }
                b.addBoon(Boons.offer(rand, b, Patron.EMBER, 1, 0).get(0).id);
            }
        }
        assertTrue(strange + " of " + all, strange * 12 < all);
        assertSame(Patron.VOID, Boons.offer(rand, new Build(PlayerClass.VANGUARD, null), Patron.VOID, 1, 0).get(0).patron);
    }

    @Test
    public void unlocksHoldRealThings() {
        Set<String> seen = new HashSet<String>(), places = new HashSet<String>(Arrays.asList(FloorGenerator.BOUNTY, FloorGenerator.SECRET));
        for (String e : FloorGenerator.EVENTS) if (e != null) places.add(e);
        Set<Integer> affordable = new HashSet<Integer>();
        for (Unlock u : Unlocks.all()) {
            boolean own = u.kind != Unlock.Kind.GRAFTS;
            assertEquals(u.id, u.kind == Unlock.Kind.HELP, u.holds.isEmpty());
            for (String h : u.holds) {
                boolean real = false;
                switch (u.kind) {
                    case GRAFTS:
                        real = Boons.get(h) != null;
                        own |= real && !Boons.get(h).isDuo();
                        break;
                    case PROPERTY: real = Relics.get(h) != null; break;
                    case TOOL: real = WeaponType.valueOf(h) != null; break;
                    case SKILLS: real = PlayerClass.byName(h).name().equals(h); break;
                    case PLACES: real = places.remove(h); break;
                    default:
                }
                assertTrue(u.id + " holds " + h, real && seen.add(h));
                if (u.kind != Unlock.Kind.SKILLS) {
                    assertFalse(h + " is not there yet", Unlocks.open(new HashSet<String>(), h));
                    assertTrue(h, Unlocks.open(new HashSet<String>(Arrays.asList(u.id)), h));
                }
            }
            assertTrue(u.id + " has nothing in it that comes up by itself", own);
            assertTrue(u.id + " costs " + u.cost, u.cost >= 20 && u.cost <= 150 && u.cost % 5 == 0);
            Tally all = new Tally();
            assertEquals(u.id, u.deed == Unlock.Deed.NONE, u.ready(all));
            if (u.ready(all)) affordable.add(u.cost);
            all.runs = all.wins = all.kills = all.bestFloor = all.maxHeat = all.grafts = all.property = 99999;
            all.felled = -1;
            assertTrue(u.id, u.ready(all));
        }
        assertTrue("places nobody can grow: " + places, places.isEmpty());
        assertTrue("a first shift pays for something", affordable.contains(20));
        int n = Unlocks.all().size();
        assertTrue(n + " in all", n >= 28 && n <= 32);
        // Nobody is asked to find more than there is to be found.
        int grafts = 0, property = 0;
        for (Boon b : Boons.all()) if (Unlocks.open(new HashSet<String>(), b.id)) grafts++;
        for (Relic r : Relics.all()) if (Unlocks.open(new HashSet<String>(), r.id)) property++;
        for (Unlock u : Unlocks.all()) {
            if (u.deed == Unlock.Deed.FOUND) assertTrue(u.id, u.needs < grafts * 3 / 4);
            if (u.deed == Unlock.Deed.PROPERTY) assertTrue(u.id, u.needs < property * 3 / 4);
        }
        Set<String> cover = new HashSet<String>(Arrays.asList("cover_SHADE"));
        assertTrue(Unlocks.open(cover, PlayerClass.VANGUARD, Ability.SHADOWSTEP));
        assertFalse(Unlocks.open(cover, PlayerClass.VANGUARD, Ability.DEATH_BLOSSOM));
        assertFalse(Unlocks.open(null, PlayerClass.VANGUARD, Ability.FIREBALL));
    }

    /** Places nobody has grown are nowhere, a new one is on the first floors, and neither changes the rest of the floor. */
    @Test
    public void placesAreGrown() {
        Set<String> none = new HashSet<String>(), all = new HashSet<String>(Arrays.asList(FloorGenerator.BOUNTY, FloorGenerator.SECRET));
        for (String e : FloorGenerator.EVENTS) if (e != null) all.add(e);
        List<String> nothing = java.util.Collections.<String>emptyList(), due = Arrays.asList("POOL", "BOUNTY", "RAFFLE", "SECRET");
        for (long seed = 0; seed < 400; seed++)
            for (int floor = 0; floor < 9; floor++) {
                String where = "seed " + seed + " floor " + floor;
                List<Room> with = FloorGenerator.generate(seed, floor).rooms, without = FloorGenerator.generate(seed, floor, none, nothing).rooms, fresh = FloorGenerator.generate(seed, floor, all, due).rooms;
                Set<Integer> events = new HashSet<Integer>(), first = new HashSet<Integer>();
                for (int i = 0; i < without.size(); i++) {
                    Room r = without.get(i);
                    assertTrue(where, r.type != RoomType.SECRET && r.objective != Objective.BOUNTY);
                    assertEquals(where, with.get(i).type, r.type);
                    assertEquals(where, with.get(i).shape, r.shape);
                    assertEquals(where, with.get(i).decorSeed, r.decorSeed);
                    if (r.type != RoomType.EVENT) continue;
                    assertNull(where, FloorGenerator.EVENTS[r.event]);
                    assertTrue(where + " helps twice in the same way", events.add(r.event));
                }
                boolean bounty = false, secret = false;
                for (Room r : fresh) {
                    if (r.type == RoomType.EVENT) first.add(r.event);
                    bounty |= r.objective == Objective.BOUNTY;
                    secret |= r.type == RoomType.SECRET;
                }
                if (floor == 0) assertTrue(where, first.contains(1) && bounty && secret);
                if (floor == 1) assertTrue(where, first.contains(6));
            }
    }

    /** From epic up a weapon does something, once, and only what its kind can; and a find is never behind the one in hand. */
    @Test
    public void goodWeaponsAct() {
        Random rand = new Random(8);
        Build b = new Build(PlayerClass.VANGUARD, null);
        b.setWeapon(new Weapon(WeaponType.OATHBLADE, Rarity.COMMON, 9));
        for (int n = 0; n < 4000; n++) {
            Weapon w = Weapon.drop(rand, b, n % 9, 1);
            assertTrue(w.level >= 9);
            for (int tier = w.rarity.ordinal(); ; tier++) {
                int acts = 0;
                for (Affix a : w.affixes) {
                    if (a.acts()) acts++;
                    assertFalse(a.describe().isEmpty());
                }
                assertEquals(Weapon.affixCount(w.rarity), new HashSet<Affix>(w.affixes).size());
                assertEquals(w.rarity.ordinal() >= Rarity.EPIC.ordinal() ? 1 : 0, acts);
                if (acts > 0) assertTrue("named after it", w.affixes.get(0).acts());
                assertFalse(w.type.chain.length == 1 && w.acts(Affix.INFECTIOUS));
                if (tier >= Rarity.LEGENDARY.ordinal()) break;
                // As the repair stand does it.
                w.rarity = Rarity.values()[tier + 1];
                Affix.fill(rand, w);
            }
        }
    }

    @Test
    public void relicOffersNeverRepeatOwned() {
        Random rand = new Random(9);
        Build b = new Build(PlayerClass.RANGER, null);
        int total = Relics.all().size();
        for (int i = 0; i < total; i++) {
            List<Relic> o = Relics.offer(rand, b, 3, 0, Rarity.RARE);
            assertEquals(Math.min(3, total - i), o.size());
            for (Relic r : o) assertFalse(b.has(r.id));
            b.addRelic(o.get(0).id);
        }
        assertTrue(Relics.offer(rand, b, 3, 0, Rarity.COMMON).isEmpty());
    }

    @Test
    public void statsAreCappedWithEverythingOwned() {
        Build b = new Build(PlayerClass.VANGUARD, null);
        for (Boon x : Boons.all()) b.setBoon(x.id, 99);
        for (Relic r : Relics.all()) b.addRelic(r.id);
        b.setWeapon(new Weapon(WeaponType.TWIN_FANGS, Rarity.LEGENDARY, 20));
        assertTrue(b.stat(Stat.ARMOR) <= .7f);
        assertTrue(b.stat(Stat.DODGE) <= .45f);
        assertTrue(b.maxHealth() >= 4);
        for (Ability a : Ability.values()) if (a.slot < 2) assertTrue(b.cooldown(a) > 20);
    }

    @Test
    public void textHasNoUnfilledPlaceholders() {
        for (Boon b : Boons.all())
            for (int l = 1; l <= b.maxLevel; l++) {
                assertFalse(b.id, b.describe(l).contains("{"));
                assertFalse(b.id, b.describeUpgrade(l - 1).contains("{"));
            }
    }

    @Test
    public void difficultyAndPayoutOnlyRise() {
        for (int f = 1; f < 30; f++) {
            assertTrue(Scaling.mobHealth(f, 1, NO_PACTS) > Scaling.mobHealth(f - 1, 1, NO_PACTS));
            assertTrue(Scaling.mobDamage(f, NO_PACTS) > Scaling.mobDamage(f - 1, NO_PACTS));
        }
        assertTrue(Scaling.shards(20, 3, 1, 0, Scaling.Outcome.EXTRACTED) > Scaling.shards(20, 3, 1, 0, Scaling.Outcome.DEATH));
        assertTrue(Scaling.shards(20, 3, 1, 5, Scaling.Outcome.DEATH) > Scaling.shards(20, 3, 1, 0, Scaling.Outcome.DEATH));
    }

    @Test
    public void shapesMatchMinecraftYaw() {
        Shape south = Shape.line(0, 0, 0, 10, 1);
        assertTrue(south.contains(0, 5));
        assertFalse(south.contains(0, -5));
        assertFalse(south.contains(2, 5));
        Shape west = Shape.cone(0, 0, 90, 6, 45);
        assertTrue(west.contains(-5, 1));
        assertFalse(west.contains(5, 0));
        assertFalse(west.contains(-7, 0));
        Shape ring = Shape.ring(3, 3, 2, 4);
        assertFalse(ring.contains(3, 3));
        assertTrue(ring.contains(6, 3));
    }

    /** Every door leads to every other, every reward can be reached, and a room is never mostly out of bounds. */
    @Test
    public void everyRoomCanBeWalked() {
        java.util.Set<RoomShape> seen = java.util.EnumSet.noneOf(RoomShape.class);
        for (long seed = 0; seed < 40; seed++)
            for (int floor = 0; floor < 9; floor++)
                for (Room r : met(seed, floor)) {
                    RoomPlan p = new RoomPlan(r, Scaling.act(floor));
                    seen.add(r.shape);
                    walks(r, p, r.shape + " seed " + seed + " floor " + floor);
                }
        for (RoomShape s : RoomShape.values()) {
            if (s == RoomShape.STAFF_ROOM) continue;
            if (!s.city()) {
                assertTrue("every plan is used, but not " + s, seen.contains(s));
                continue;
            }
            // Not part of a run yet, so every way of building it is tried here instead.
            for (int k = 0; k < 256; k++) {
                Room r = new Room(0, 0, 0);
                r.shape = s;
                r.type = RoomType.COMBAT;
                r.turn = k % 4;
                r.variant = k / 4 % 8;
                r.decorSeed = k * 7919L;
                r.halfX = r.turn % 2 == 0 ? s.length : s.width;
                r.halfZ = r.turn % 2 == 0 ? s.width : s.length;
                for (int d = 0; d < 4; d++) r.doors[d] = k / 32 >> d % 3 == 0 || d == k % 4 || d == (k + 1 + k / 8 % 3) % 4;
                walks(r, new RoomPlan(r, 0), s + " try " + k);
            }
        }
    }

    private static void walks(Room r, RoomPlan p, String where) {
        boolean[][] reach = p.reach();
        for (int d = 0; d < 4; d++)
            if (r.doors[d]) {
                int x = Room.DX[d] * r.halfX, z = Room.DZ[d] * r.halfZ;
                assertEquals(where + " doorstep", 0, p.floor(x, z));
                assertTrue(where + " door " + d + " is cut off", reach[x + RoomPlan.R][z + RoomPlan.R]);
            }
        assertTrue(where + " focus", reach[p.focusX + RoomPlan.R][p.focusZ + RoomPlan.R]);
        int all = 0, got = 0;
        for (int x = -RoomPlan.R; x <= RoomPlan.R; x++)
            for (int z = -RoomPlan.R; z <= RoomPlan.R; z++)
                if (p.walkable(x, z)) {
                    all++;
                    if (reach[x + RoomPlan.R][z + RoomPlan.R]) got++;
                }
        assertTrue(where + " reaches " + got + " of " + all, got >= all * .94);
    }

    /** Nobody should walk in with a stair or a wall against their nose: level floor, a clear view ahead, and something to look at. */
    @Test
    public void everyDoorOpensOntoARoom() {
        for (RoomShape s : RoomShape.values())
            for (int k = 0; k < 64 && s != RoomShape.STAFF_ROOM; k++) {
                Room r = new Room(0, 0, 0);
                r.shape = s;
                r.type = s.ordinal() < 15 ? RoomType.COMBAT : s.ordinal() < 18 ? RoomType.BOSS : RoomType.EVENT;
                r.turn = k % 4;
                r.variant = k / 4 % 8;
                r.decorSeed = k * 7919L;
                r.halfX = r.turn % 2 == 0 ? s.length : s.width;
                r.halfZ = r.turn % 2 == 0 ? s.width : s.length;
                java.util.Arrays.fill(r.doors, true);
                RoomPlan p = new RoomPlan(r, s.ordinal() < 15 ? s.ordinal() / 5 : s.ordinal() < 18 ? s.ordinal() - 15 : k % 3);
                for (int d = 0; d < 4; d++) {
                    String where = s + " turn " + r.turn + " variant " + r.variant + " door " + d;
                    int dx = Room.DX[d], dz = Room.DZ[d], half = dx != 0 ? r.halfX : r.halfZ;
                    for (int i = 0; i < 5; i++)
                        for (int side = -1; side <= 1; side++) {
                            int x = dx * (half - i) + dz * side, z = dz * (half - i) + dx * side;
                            if (i < 4) assertTrue(where + " landing " + i, p.floor(x, z) == 0 && p.walkable(x, z) && !RoomPlan.step(p.at(x, 0, z)));
                            assertFalse(where + " view " + i, RoomPlan.solid(p.at(x, 1, z)) || RoomPlan.step(p.at(x, 1, z)));
                        }
                    boolean seen = false;
                    for (int side = -1; side <= 1 && !seen; side++) {
                        double x = dx * (half - .5) + dz * side, z = dz * (half - .5) + dx * side;
                        for (Casting c : p.castings)
                            for (double t = .1; t < 1; t += .2) {
                                double along = Math.sin(c.tilt) * c.height * t;
                                seen |= clear(p, x, z, c.x + Math.cos(c.lean) * along, c.y + Math.cos(c.tilt) * c.height * t, c.z + Math.sin(c.lean) * along, c.radius + .7);
                            }
                        for (double up = .5; up < 6; up += .7) seen |= clear(p, x, z, p.focusX, p.floor(p.focusX, p.focusZ) + up, p.focusZ, .8);
                    }
                    assertTrue(where + " sees nothing", seen);
                }
            }
    }

    /** From every door to every other without once having to jump: up only by steps, and never under anything lower than a head. */
    @Test
    public void nobodyHasToJump() {
        for (RoomShape s : RoomShape.values())
            for (int k = 0; k < 96 && s != RoomShape.STAFF_ROOM; k++) {
                Room r = new Room(0, 0, 0);
                r.shape = s;
                r.type = s.ordinal() < 15 ? RoomType.COMBAT : s.ordinal() < 18 ? RoomType.BOSS : RoomType.EVENT;
                r.turn = k % 4;
                r.variant = k / 4 % 8;
                r.decorSeed = k * 6151L + 3;
                r.halfX = r.turn % 2 == 0 ? s.length : s.width;
                r.halfZ = r.turn % 2 == 0 ? s.width : s.length;
                java.util.Arrays.fill(r.doors, true);
                RoomPlan p = new RoomPlan(r, s.ordinal() < 15 ? s.ordinal() / 5 : s.ordinal() < 18 ? s.ordinal() - 15 : k % 3);
                for (int from = 0; from < 4; from++) {
                    Set<Integer> seen = flood(p, Room.DX[from] * r.halfX, 0, Room.DZ[from] * r.halfZ);
                    for (int to = 0; to < 4; to++) {
                        int at = ((Room.DX[to] * r.halfX + 32) * 64 + 32) * 64 + Room.DZ[to] * r.halfZ + 32;
                        assertTrue(s + " turn " + r.turn + " variant " + r.variant + " door " + from + " to " + to, seen.contains(at));
                    }
                }
            }
    }

    /** Everywhere somebody can get to from the floor of one place without jumping. */
    private static Set<Integer> flood(RoomPlan p, int fromX, int fromY, int fromZ) {
        Set<Integer> seen = new HashSet<Integer>();
        java.util.Deque<int[]> open = new java.util.ArrayDeque<int[]>();
        open.add(new int[]{fromX, fromY * 2, fromZ});
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (!seen.add(((c[0] + 32) * 64 + c[1] / 2 + 32) * 64 + c[2] + 32)) continue;
            for (int d = 0; d < 4; d++) {
                int x = c[0] + Room.DX[d], z = c[2] + Room.DZ[d];
                // Heights in half blocks: a step is climbed by its low half first, and only from the front.
                for (int y = c[1] + 2; y >= c[1] - 6; y--) {
                    int under = p.at(x, Math.floorDiv(y - 1, 2), z);
                    boolean stands = y % 2 == 0 && (RoomPlan.solid(under) || RoomPlan.step(under));
                    if (!stands) continue;
                    int feet = Math.floorDiv(y, 2);
                    boolean up = y > c[1];
                    if (up && !(RoomPlan.step(under) && front(under) == d)) break;
                    if (RoomPlan.solid(p.at(x, feet, z)) || RoomPlan.step(p.at(x, feet, z)) || RoomPlan.solid(p.at(x, feet + 1, z)) || RoomPlan.solid(p.at(c[0], Math.max(feet, Math.floorDiv(c[1], 2)) + 1, c[2]))) break;
                    open.add(new int[]{x, y, z});
                    break;
                }
            }
        }
        return seen;
    }

    /** Everything in the Staff Room can be walked up to, and nobody can walk out of it. */
    @Test
    public void everythingInTheStaffRoomIsInReach() {
        Room r = StaffRoom.room();
        RoomPlan p = new RoomPlan(r, 0);
        Set<Integer> seen = flood(p, (int) Math.round(StaffRoom.ARRIVE_X), 0, (int) Math.round(StaffRoom.ARRIVE_Z));
        for (StaffRoom.Spot s : StaffRoom.SPOTS) {
            boolean any = false;
            for (int k : seen) {
                double x = k / 4096 - 32 - s.x, z = k % 64 - 32 - s.z;
                any |= x * x + z * z < s.near * s.near * .8;
            }
            assertTrue(s.what + " " + s.kind + " is out of reach", any);
        }
        for (int k : seen) {
            int x = k / 4096 - 32, z = k % 64 - 32;
            assertTrue("a way out at " + x + ", " + z, Math.abs(x) < r.halfX && Math.abs(z) < r.halfZ);
        }
        // There and back.
        for (double[] at : new double[][]{{StaffRoom.LIFT_U, StaffRoom.LIFT_V}, {3, 0}, {StaffRoom.DUMMY_X, StaffRoom.DUMMY_Z}}) {
            int x = (int) at[0], z = (int) Math.round(at[1]), y = p.floor(x, z);
            assertTrue("standing at " + x + ", " + z, seen.contains(((x + 32) * 64 + y + 32) * 64 + z + 32));
            assertTrue("back from " + x + ", " + z, flood(p, x, y, z).contains((((int) Math.round(StaffRoom.ARRIVE_X) + 32) * 64 + 32) * 64 + (int) Math.round(StaffRoom.ARRIVE_Z) + 32));
        }
    }

    /** The way a step climbs. */
    private static int front(int m) {
        return m >= RoomPlan.SLATE_STEP ? m - RoomPlan.SLATE_STEP : m >= RoomPlan.OAK_STEP ? m - RoomPlan.OAK_STEP : m - RoomPlan.STEP;
    }

    /** Whether anything solid lies between the eyes of somebody at this spot by a door and a thing of the given radius. */
    private static boolean clear(RoomPlan p, double x, double z, double tx, double ty, double tz, double radius) {
        double eye = 1.62, n = Math.sqrt((tx - x) * (tx - x) + (ty - eye) * (ty - eye) + (tz - z) * (tz - z));
        for (double t = 0; t < n - radius; t += .1) {
            double k = t / n;
            if (RoomPlan.solid(p.at((int) Math.round(x + (tx - x) * k), (int) Math.floor(eye + (ty - eye) * k), (int) Math.round(z + (tz - z) * k)))) return false;
        }
        return true;
    }

    /** The biggest enemies are two blocks wide. Nearly all of the open floor has to be somewhere one could be put down and walk from. */
    @Test
    public void bigEnemiesHaveRoom() {
        for (long seed = 0; seed < 24; seed++)
            for (int floor = 0; floor < 9; floor++)
                for (Room r : met(seed, floor)) {
                    if (!r.type.fight) continue;
                    RoomPlan p = new RoomPlan(r, Scaling.act(floor));
                    int all = 0, got = 0;
                    for (int x = 1 - r.halfX; x < r.halfX; x++)
                        for (int z = 1 - r.halfZ; z < r.halfZ; z++) {
                            boolean open = true;
                            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) open &= p.walkable(x + a, z + b) && Math.abs(p.floor(x + a, z + b) - p.floor(x, z)) <= 1;
                            if (!open) continue;
                            all++;
                            if (p.berth(x, z)) got++;
                        }
                    assertTrue(r.shape + " seed " + seed + " floor " + floor + " has room in " + got + " of " + all, all > 120 && got >= all * .97);
                }
    }

    // ---- weapons

    /** Damage of plain blows landed in ten minutes with one way of pressing: 0 holds, 1 mashes, 2 presses on the beat. */
    private static float[] fight(WeaponType type, int way, float haste) {
        Cadence c = new Cadence();
        c.set(type);
        float dealt = 0;
        int landed = 0, rang = 0;
        for (int t = 0; t < 12000; t++) {
            if (way == 0 && t == 0) c.press();
            if (way == 1 && t % 2 == 0) {
                c.press();
                c.release();
            }
            if (way == 2 && (t == 0 || c.now != null && c.elapsed() == c.length - 1)) {
                c.press();
                c.release();
            }
            int e = c.tick(haste, true);
            if ((e & Cadence.LANDED) == 0) continue;
            landed++;
            if (c.rang) rang++;
            dealt += c.now.power * (c.rang ? 1.2f : 1);
        }
        return new float[]{dealt * type.damage / 600, landed, rang};
    }

    @Test
    public void timingBeatsMashing() {
        for (WeaponType t : WeaponType.values()) {
            if (t.kind != WeaponType.Kind.MELEE) continue;
            float[] hold = fight(t, 0, 0), mash = fight(t, 1, 0), beat = fight(t, 2, 0);
            assertEquals(t + " mashing is no faster than holding", hold[1], mash[1], 2);
            assertEquals(t + " mashing never rings true", 0, mash[2], 0);
            assertTrue(t + " on the beat rings true", beat[2] >= beat[1] - 1);
            assertTrue(t + " timing wins", beat[0] > mash[0] * 1.15f);
        }
    }

    /** Nobody should be able to collect the lot: one from every boss, and half as many again for whoever chooses the harder doors. */
    @Test
    public void relicsStayScarce() {
        int total = 0;
        for (long seed = 0; seed < 500; seed++)
            for (int floor = 0; floor < Scaling.STORY_FLOORS; floor++) {
                int n = 0;
                for (Room r : FloorGenerator.generate(seed, floor).rooms) if (r.relic || r.reward == RewardType.RELIC) n++;
                assertTrue("seed " + seed + " floor " + floor + " has " + n, n >= 1 && n <= 2);
                total += n;
            }
        assertTrue("relics in a run " + total / 500f, total / 500f >= 12 && total / 500f <= 14.5);
    }

    @Test
    public void wavesAskTwoThingsAtOnce() {
        for (int act = 0; act < Scaling.ACTS; act++) {
            int n = 0, open = 0;
            // The first wave of an act's first floor is the least anybody has to spend.
            float least = Scaling.waveBudget(act * Scaling.FLOORS_PER_ACT, 1, new int[Pact.values().length]) * Scaling.climb(0, 9);
            for (Waves.Recipe r : Waves.all()) {
                if (r.act != act) continue;
                n++;
                assertTrue(r.name + " is all of one kind", new HashSet<String>(r.kinds).size() >= 2);
                assertTrue(r.name + " is too many", r.kinds.size() <= Scaling.alive(act * Scaling.FLOORS_PER_ACT, 1));
                // Within reach by the second or third room, if not the first.
                assertTrue(r.name + " costs " + r.cost, r.cost <= least * 1.2f);
                if (r.cost <= least) open++;
            }
            assertTrue("act " + act + " has " + n, n >= 5 && open >= 3);
        }
    }

    @Test
    public void wavesNeverRepeatAtOnce() {
        Random r = new Random(4);
        for (int act = 0; act < Scaling.ACTS; act++) {
            Waves.Recipe last = null;
            for (int i = 0; i < 500; i++) {
                float budget = 4 + r.nextInt(12);
                boolean easy = act == 0 && r.nextBoolean();
                Waves.Recipe now = Waves.pick(r, act, budget, easy, last);
                if (now == null) {
                    // Only ever for want of money, and then the wave is filled up at random instead.
                    assertTrue("nothing for " + budget + " in act " + act, budget < 7);
                    continue;
                }
                assertTrue(now != last && now.act == act && now.cost <= budget && (!easy || now.easy));
                last = now;
            }
        }
        assertNull(Waves.pick(r, 0, 1, false, null));
    }

    @Test
    public void openingIsWritten() {
        for (int step = 1; step <= 3; step++)
            for (int wave = 0; wave < 2; wave++) {
                List<String> w = Waves.opening(0, step, wave);
                assertTrue(w.size() >= 3 && w.size() <= 4);
            }
        assertNull(Waves.opening(0, 4, 0));
        assertNull(Waves.opening(0, 1, 2));
        assertNull(Waves.opening(0, 0, 0));
        assertNull(Waves.opening(1, 1, 0));
    }

    @Test
    public void roomsFillUpButNotWithoutEnd() {
        for (int floor = 0; floor < 30; floor++)
            for (int party = 1; party <= 4; party++) {
                int most = Scaling.alive(floor, party);
                assertTrue(most >= 7 && most <= 18);
                assertTrue(Scaling.stragglers(floor, party) < most / 2f);
                assertTrue(Scaling.attackers(floor, party) < most);
            }
        // What costs more is tougher to begin with, so leading a room adds less to it.
        assertTrue(Scaling.lead(4, 4) < Scaling.lead(4, 2));
        assertEquals(Scaling.lead(4, 2), Scaling.lead(4, 1), 1e-4f);
    }

    @Test
    public void oldSavesKnowFewerComplaints() {
        assertEquals(0, Pact.totalHeat(new int[0]));
        assertEquals(2 * Pact.FEROCITY.heat, Pact.totalHeat(new int[]{2}));
        int[] all = new int[Pact.values().length + 1];
        Arrays.fill(all, 1);
        int sum = 0;
        for (Pact p : Pact.values()) sum += p.heat;
        assertEquals(sum, Pact.totalHeat(all));
    }

    @Test
    public void enemiesTakeTurns() {
        assertEquals(2, Scaling.attackers(0, 1));
        assertEquals(4, Scaling.attackers(Scaling.STORY_FLOORS - 1, 1));
        assertEquals(3, Scaling.attackers(0, 2));
        int[] filed = NO_PACTS.clone();
        filed[Pact.FEROCITY.ordinal()] = 2;
        assertEquals(4, Scaling.attackers(0, 1, filed));
    }

    @Test
    public void weaponsStayInBand() {
        for (WeaponType t : WeaponType.values()) {
            if (t.kind != WeaponType.Kind.MELEE) continue;
            float dps = fight(t, 0, 0)[0];
            assertTrue(t + " deals " + dps, dps >= 10 && dps <= 18);
            assertTrue(t + " speeds up", fight(t, 0, .5f)[0] > dps * 1.35f);
            for (Blow b : t.chain) assertTrue(t + " lands before it ends", b.hit > 0 && b.hit < b.length);
        }
    }

    @Test
    public void chainsRestartWhenDropped() {
        Cadence c = new Cadence();
        c.set(WeaponType.OATHBLADE);
        c.press();
        c.release();
        assertEquals(Cadence.STARTED, c.tick(0, true));
        for (int i = 0; i < 12; i++) c.tick(0, true);
        c.press();
        c.tick(0, true);
        assertEquals("second blow follows", 1, c.step);
        c.release();
        for (int i = 0; i < 60; i++) c.tick(0, true);
        c.press();
        c.tick(0, true);
        assertEquals("back to the first", 0, c.step);
    }

    @Test
    public void blowsHitTheirShape() {
        Blow thrust = WeaponType.FROSTBRAND.chain[0], sweep = WeaponType.SOUL_SCYTHE.chain[0], slam = WeaponType.GRAVEHAMMER.chain[0];
        // Yaw 0 faces +z.
        assertTrue(thrust.touches(0, 4.5, .3, 0, 1));
        assertFalse(thrust.touches(0, -1.5, .3, 0, 1));
        assertFalse(thrust.touches(1.5, 3, .3, 0, 1));
        assertTrue(sweep.touches(4, 0, .3, 0, 1));
        assertFalse(sweep.touches(0, -3, .3, 0, 1));
        assertTrue("yaw 90 faces -x", thrust.touches(-4, 0, .3, 90, 1));
        assertTrue(slam.touches(0, 2.4, .3, 0, 1));
        assertFalse("a slam goes over what is behind you", slam.touches(0, -1, .3, 0, 1));
        assertTrue(WeaponType.WORLDSPLITTER.chain[2].touches(0, -3, .3, 0, 1));
    }

    /** Each pair of systems makes one hybrid, and nothing on a card is left unfilled at any level. */
    @Test
    public void boonsSayWhatTheyDo() {
        Set<Boon> hybrids = new HashSet<Boon>();
        for (Patron a : Patron.values())
            for (Patron b : Patron.values()) {
                Boon c = Boons.hybrid(a, b);
                if (a == b) assertNull(c);
                else {
                    assertNotNull(a + " and " + b, c);
                    assertSame(c, Boons.hybrid(b, a));
                    hybrids.add(c);
                }
            }
        assertEquals(15, hybrids.size());
        Set<String> names = new HashSet<String>();
        for (Boon b : Boons.all()) {
            assertTrue("two called " + b.name, names.add(b.name));
            for (int l = 0; l < b.maxLevel; l++) {
                assertFalse(b.id, b.describe(l + 1).contains("{"));
                assertFalse(b.id, b.describeUpgrade(l).contains("{"));
                // An upgrade that shows no change is not one.
                if (l > 0) assertTrue(b.id + " level " + (l + 1), b.describeUpgrade(l).contains(">"));
            }
        }
        for (Relic r : Relics.all()) assertTrue("two called " + r.name, names.add(r.name));
    }

    @Test
    public void cardsKnowWhatGoesWithWhat() {
        Build b = new Build(PlayerClass.VANGUARD, null);
        Boon wick = Boons.get("kindling");
        assertEquals("nothing burns yet", Tag.BURN, Synergy.missing(b, wick.wants()));
        b.addBoon("ember_touch");
        assertNull(Synergy.missing(b, wick.wants()));
        assertTrue(Synergy.partners(b, wick.id, wick.gives(), wick.wants()).contains(Boons.get("ember_touch").name));
        // Two from Solar and one from Current: another from Current opens the hybrid between them.
        b.addBoon("kindling");
        b.addBoon("conductor");
        assertSame(Boons.get("plasma"), Synergy.opens(b, Boons.get("static_charge")));
        assertNull(Synergy.opens(b, Boons.get("hex")));
        assertFalse(Boons.eligible(Boons.get("plasma"), b));
        b.addBoon("static_charge");
        assertTrue(Boons.eligible(Boons.get("plasma"), b));
    }

    /** Four together should be about as long about a room, or a boss, as one is alone: what the party adds is shared by the party. */
    @Test
    public void partiesTakeAboutAsLong() {
        for (int f = 0; f < 9; f++)
            for (int n = 2; n <= 4; n++) {
                float body = Scaling.mobHealth(f, n, NO_PACTS) / Scaling.mobHealth(f, 1, NO_PACTS);
                float room = body * Scaling.waveBudget(f, n, NO_PACTS) / Scaling.waveBudget(f, 1, NO_PACTS) / n;
                float boss = body * Scaling.bossHealth(n) / n;
                assertTrue("a room for " + n + " takes " + room, room > .85f && room < 1.25f);
                assertTrue("a boss for " + n + " takes " + boss, boss > .8f && boss < 1.1f);
            }
    }

    @Test
    public void bossesHitHarderTheDeeperTheyAre() {
        assertTrue(Scaling.bossDamage(0) < .7f);
        for (int f = 1; f < 9; f++) assertTrue(Scaling.bossDamage(f) > Scaling.bossDamage(f - 1));
    }

    /** Holding out comes after having met what there is to hold out against. */
    @Test
    public void nobodyHoldsOutFirst() {
        for (int seed = 0; seed < 300; seed++)
            for (Room r : FloorGenerator.generate(seed, 0).rooms)
                assertTrue("seed " + seed, r.objective != Objective.SURVIVE || r.depth >= 3);
    }

    @Test
    public void everythingHasPlainWords() {
        for (Ability a : Ability.values()) assertTrue(a.name(), Words.verb(a).startsWith("to "));
        for (WeaponType t : WeaponType.values()) {
            assertFalse(t.name(), Words.attack(t).equals("to hit") || Words.other(t).equals("for something else"));
            float dps = Words.perSecond(new Weapon(t, Rarity.COMMON, 1));
            assertTrue(t.name() + " " + dps, dps > 8 && dps < 24);
        }
        for (int floor = 0; floor < 20; floor++)
            for (int shifts = 0; shifts < 20; shifts++) assertFalse(City.arrival(floor, "Sam", shifts).contains("%s"));
        assertNotEquals("nobody is new twice", City.arrival(0, "Sam", 0), City.arrival(0, "Sam", 6));
        assertEquals("Killed by an Overgrown Out of Order, for 9.", Words.killed("Overgrown Out of Order", 9.2f));
        assertEquals("Killed by Please Wait.", Words.killed("Please Wait", 0));
    }
}
