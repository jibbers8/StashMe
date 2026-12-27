package com.riftfall.core;

import java.util.ArrayDeque;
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
    private static final int[] NO_META = new int[MetaUpgrade.values().length];

    @Test
    public void everyFloorIsSolvable() {
        for (long seed = 0; seed < 4000; seed++) {
            for (int floor = 0; floor < 10; floor++) {
                FloorLayout l = FloorGenerator.generate(seed, floor);
                String where = "seed " + seed + " floor " + floor;
                Map<RoomType, Integer> count = new EnumMap<RoomType, Integer>(RoomType.class);
                for (Room r : l.rooms) {
                    Integer c = count.get(r.type);
                    count.put(r.type, c == null ? 1 : c + 1);
                    assertSame(where, r, l.at(r.gx, r.gz));
                    for (int d = 0; d < 4; d++) {
                        if (!r.doors[d]) continue;
                        Room n = l.neighbor(r, d);
                        assertNotNull(where + " door into nothing", n);
                        assertTrue(where + " one-way door", n.doors[(d + 2) % 4]);
                        assertEquals(where, r.hidden[d], n.hidden[(d + 2) % 4]);
                    }
                    assertTrue(where + " room overflows its cell", Math.max(r.halfX, r.halfZ) + 4 < FloorLayout.CELL / 2);
                    if (r.reward == RewardType.BOON) assertNotNull(where, r.patron);
                }
                boolean boss = Scaling.isBossFloor(floor);
                assertEquals(where, Integer.valueOf(1), count.get(boss ? RoomType.BOSS : RoomType.EXIT));
                assertEquals(where, Integer.valueOf(1), count.get(RoomType.START));
                assertEquals(where, Integer.valueOf(1), count.get(RoomType.SHOP));
                assertEquals(where, Integer.valueOf(1), count.get(RoomType.REST));
                assertTrue(where, count.get(RoomType.COMBAT) != null && count.get(RoomType.COMBAT) >= 2);
                assertEquals(where + " exit must have one door", 1, l.last().doorCount());

                Set<Room> seen = new HashSet<Room>();
                Deque<Room> open = new ArrayDeque<Room>();
                open.add(l.start());
                seen.add(l.start());
                while (!open.isEmpty()) {
                    Room r = open.poll();
                    for (int d = 0; d < 4; d++)
                        if (r.doors[d] && !r.hidden[d] && seen.add(l.neighbor(r, d))) open.add(l.neighbor(r, d));
                }
                for (Room r : l.rooms) if (r.type != RoomType.SECRET) assertTrue(where + " unreachable " + r.type, seen.contains(r));
            }
        }
    }

    @Test
    public void floorsAreDeterministic() {
        for (long seed = 0; seed < 200; seed++) {
            FloorLayout a = FloorGenerator.generate(seed, 4), b = FloorGenerator.generate(seed, 4);
            assertEquals(a.rooms.size(), b.rooms.size());
            for (int i = 0; i < a.rooms.size(); i++) {
                assertEquals(a.rooms.get(i).type, b.rooms.get(i).type);
                assertEquals(a.rooms.get(i).decorSeed, b.rooms.get(i).decorSeed);
            }
        }
    }

    @Test
    public void boonOffersAreDistinctAndEligible() {
        Random rand = new Random(5);
        for (int run = 0; run < 3000; run++) {
            Build b = new Build(PlayerClass.VANGUARD, NO_META);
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
        Build b = new Build(PlayerClass.SHADE, NO_META);
        Boon duo = Boons.get("thermal_shock");
        b.addBoon("ember_touch");
        b.addBoon("kindling");
        b.addBoon("rime_edge");
        assertFalse(Boons.eligible(duo, b));
        b.addBoon("brittle");
        assertTrue(Boons.eligible(duo, b));
    }

    @Test
    public void relicOffersNeverRepeatOwned() {
        Random rand = new Random(9);
        Build b = new Build(PlayerClass.RANGER, NO_META);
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
        Build b = new Build(PlayerClass.VANGUARD, NO_META);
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
                for (Room r : FloorGenerator.generate(seed, floor).rooms) {
                    RoomPlan p = new RoomPlan(r, Scaling.act(floor));
                    String where = r.shape + " seed " + seed + " floor " + floor;
                    boolean[][] reach = p.reach();
                    seen.add(r.shape);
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
        assertEquals("every plan is used", RoomShape.values().length, seen.size());
    }

    /** Nobody should walk in with a stair or a wall against their nose: level floor, a clear view ahead, and something to look at. */
    @Test
    public void everyDoorOpensOntoARoom() {
        for (RoomShape s : RoomShape.values())
            for (int k = 0; k < 64; k++) {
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

    /** Whether anything solid lies between the eyes of somebody at this spot by a door and a thing of the given radius. */
    private static boolean clear(RoomPlan p, double x, double z, double tx, double ty, double tz, double radius) {
        double eye = 1.62, n = Math.sqrt((tx - x) * (tx - x) + (ty - eye) * (ty - eye) + (tz - z) * (tz - z));
        for (double t = 0; t < n - radius; t += .1) {
            double k = t / n;
            if (RoomPlan.solid(p.at((int) Math.round(x + (tx - x) * k), (int) Math.floor(eye + (ty - eye) * k), (int) Math.round(z + (tz - z) * k)))) return false;
        }
        return true;
    }

    /** The biggest enemies are two blocks wide. Wherever one may be put down, it has to be able to walk to the doors. */
    @Test
    public void nothingIsTooBigToLeave() {
        for (long seed = 0; seed < 24; seed++)
            for (int floor = 0; floor < 9; floor++)
                for (Room r : FloorGenerator.generate(seed, floor).rooms) {
                    if (!r.type.fight) continue;
                    RoomPlan p = new RoomPlan(r, Scaling.act(floor));
                    Set<Integer> seen = new HashSet<Integer>();
                    java.util.Deque<int[]> open = new java.util.ArrayDeque<int[]>();
                    for (int d = 0; d < 4; d++) if (r.doors[d]) open.add(new int[]{Room.DX[d] * (r.halfX - 2), 0, Room.DZ[d] * (r.halfZ - 2)});
                    while (!open.isEmpty()) {
                        int[] c = open.poll();
                        if (!seen.add(key(c[0], c[1], c[2]))) continue;
                        for (int d = 0; d < 4; d++) {
                            int x = c[0] + Room.DX[d], z = c[2] + Room.DZ[d];
                            for (int y = c[1] + 1; y >= c[1] - 1; y--)
                                if (fits(p, x, y, z, true) && (y <= c[1] || fits(p, c[0], y, c[2], false))) {
                                    open.add(new int[]{x, y, z});
                                    break;
                                }
                        }
                    }
                    for (int x = 1 - r.halfX; x < r.halfX; x++)
                        for (int z = 1 - r.halfZ; z < r.halfZ; z++) {
                            int f = p.floor(x, z);
                            boolean room = true, out = false;
                            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) room &= p.walkable(x + a, z + b) && Math.abs(p.floor(x + a, z + b) - f) <= 1;
                            if (!room) continue;
                            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int y = f - 1; y <= f + 1; y++) out |= seen.contains(key(x - a, y, z - b));
                            assertTrue(r.shape + " seed " + seed + " floor " + floor + " is a trap at " + x + "," + f + "," + z, out);
                        }
                }
    }

    private static int key(int x, int y, int z) {
        return ((x + 32) * 64 + y + 20) * 64 + z + 32;
    }

    /** Whether something two blocks wide and three high fits here, and if asked, has something to stand on. */
    private static boolean fits(RoomPlan p, int x, int y, int z, boolean standing) {
        boolean ground = !standing;
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) {
                for (int k = 0; k < 3; k++) if (RoomPlan.solid(p.at(x + a, y + k, z + b)) || p.at(x + a, y + k, z + b) == RoomPlan.LIQUID) return false;
                int under = p.at(x + a, y - 1, z + b);
                if (standing && under == RoomPlan.LIQUID) return false;
                ground |= RoomPlan.solid(under) || RoomPlan.step(under);
            }
        return ground;
    }

    /** Each pair of bells makes one chord, and nothing on a card is left unfilled at any level. */
    @Test
    public void boonsSayWhatTheyDo() {
        Set<Boon> chords = new HashSet<Boon>();
        for (Patron a : Patron.values())
            for (Patron b : Patron.values()) {
                Boon c = Boons.chord(a, b);
                if (a == b) assertNull(c);
                else {
                    assertNotNull(a + " and " + b, c);
                    assertSame(c, Boons.chord(b, a));
                    chords.add(c);
                }
            }
        assertEquals(15, chords.size());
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
        Build b = new Build(PlayerClass.VANGUARD, NO_META);
        Boon wick = Boons.get("kindling");
        assertEquals("nothing burns yet", Tag.BURN, Synergy.missing(b, wick.wants()));
        b.addBoon("ember_touch");
        assertNull(Synergy.missing(b, wick.wants()));
        assertTrue(Synergy.partners(b, wick.id, wick.gives(), wick.wants()).contains(Boons.get("ember_touch").name));
        // Two from Kate and one from Fulgar: another from Fulgar opens the chord between them.
        b.addBoon("kindling");
        b.addBoon("conductor");
        assertSame(Boons.get("plasma"), Synergy.opens(b, Boons.get("static_charge")));
        assertNull(Synergy.opens(b, Boons.get("hex")));
        assertFalse(Boons.eligible(Boons.get("plasma"), b));
        b.addBoon("static_charge");
        assertTrue(Boons.eligible(Boons.get("plasma"), b));
    }
}
