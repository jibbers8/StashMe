package com.hoard.rpg;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;
import com.hoard.rpg.story.Things;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/** Whoever lives somewhere has to be able to stand there: every camp, everybody who wanders, the great lairs, and the three on the road at the start. */
public class HauntsTest {
    /** Made once for all of these: it takes a while. */
    private static final Country country = new Country().build(0, 0, Land.SIZE - 1, Land.SIZE - 1);
    private final Land land = country.v;
    private final Places places = country.places;
    private final List<String> wrong = new ArrayList<String>();

    @Test
    public void nobodyLivesInsideAHill() {
        Haunts.place(land, places);
        for (Haunts.Camp camp : Haunts.all()) {
            if (camp.x < 1) {
                wrong.add(camp.name + " is nowhere");
                continue;
            }
            boolean open = camp.name.startsWith("wild");
            for (Haunts.One o : camp.all) {
                Places.Place by = o.by == null ? null : places.one(o.by);
                double mx = by == null ? camp.x : by.x, mz = by == null ? camp.z : by.z, y = by == null ? camp.y : by.y;
                Foe f = Foe.of(o.kind);
                room(camp.name + ", " + o.kind, mx + o.dx, open && by == null ? Double.NaN : y, mz + o.dz, f);
                for (int i = 0; o.walks != null && i < o.walks.length; i += 2) room(camp.name + ", where its " + o.kind + " walks", mx + o.walks[i], open ? Double.NaN : y, mz + o.walks[i + 1], f);
                if (o.bait != null) room(camp.name + ", where its bait runs to", camp.x + o.bait[0], Double.NaN, camp.z + o.bait[1], f);
            }
        }
        Places.Place s = places.one("start");
        for (int[] a : new int[][]{{15, -4}, {24, 5}, {27, -7}}) room("the road at the start", s.x + a[0], Double.NaN, s.z + a[1], Foe.of("goblin cutter"));
        for (String lair : new String[]{"hawthorn", "dirge", "kiln"}) {
            Places.Place p = places.one("lair " + lair);
            int all = 0, free = 0, far = (int) p.size;
            for (int x = -far; x <= far; x++)
                for (int z = -far; z <= far; z++) {
                    if (x * x + z * z > far * far * .5) continue;
                    all++;
                    for (int y = -4; y <= 4; y++) if (stands((int) p.x + x, (int) p.y + y, (int) p.z + z, 3)) {
                        free++;
                        break;
                    }
                }
            if (free < all * .75) wrong.add("lair " + lair + ": only " + free * 100 / all + "% of its floor is free");
        }
        for (String w : wrong) System.out.println("  " + w);
        assertTrue(wrong.size() + " have nowhere to stand: " + wrong, wrong.isEmpty());
    }

    /** Whoever is put into a wall is lifted until there is room, and that is on the roof. */
    @Test
    public void nobodyStandsInAWall() {
        for (People.Person p : People.all()) for (People.Stand s : p.stands) {
            Places.Place m = places.one(s.spot.mark);
            if (m == null) continue;
            int x = (int) Math.floor(m.x + s.spot.dx), y = (int) Math.floor(m.y + .01), z = (int) Math.floor(m.z + s.spot.dz);
            if (top(x, y, z) > 15 || top(x, y + 1, z) > 0) wrong.add(p.id + " at " + s.spot.mark + " " + s.spot.dx + " " + s.spot.dz + ": in a wall");
            else if (top(x, y, z) == 0 && top(x, y - 1, z) == 0 && top(x, y - 2, z) == 0) wrong.add(p.id + " at " + s.spot.mark + " " + s.spot.dx + " " + s.spot.dz + ": on nothing");
        }
        assertTrue(wrong.toString(), wrong.isEmpty());
    }

    /** What has no name is back whenever we have rested. Wherever it lives on a stage, or walks over it, nothing is ever played there. */
    @Test
    public void everyStageIsFree() {
        Haunts.place(land, places);
        List<double[]> stages = new ArrayList<double[]>();
        for (Places.Place p : places.like("play ")) stages.add(new double[]{p.x, p.z});
        assertTrue("only " + stages.size(), stages.size() > 8);
        // The knight under his tree and the handcart have no mark of their own.
        stages.add(new double[]{808.5, 534.5});
        stages.add(new double[]{571.5, 650.5});
        for (double[] s : stages) for (Haunts.Camp c : Haunts.all()) {
            if (c.named) continue;
            if (Haunts.near(c, s[0], s[1])) wrong.add(c.name + " lives at " + s[0] + " " + s[1]);
            for (Haunts.One o : c.all) for (int i = 0; o.by == null && o.walks != null && i < o.walks.length; i += 2)
                if (Math.hypot(c.x + o.walks[i] - s[0], c.z + o.walks[i + 1] - s[1]) < 12) wrong.add(c.name + " walks over " + s[0] + " " + s[1]);
        }
        assertTrue(wrong.toString(), wrong.isEmpty());
    }

    /** Every mark that the words speak of is somewhere: a quest that points nowhere, or a chest at no mark, is lost without a sound. */
    @Test
    public void everythingIsSomewhere() {
        List<String> none = new ArrayList<String>();
        for (Things.Thing t : Things.all(places)) if (places.one(t.spot.mark) == null) none.add(t.id + " at " + t.spot.mark);
        for (People.Person p : People.all()) for (People.Stand s : p.stands) if (places.one(s.spot.mark) == null) none.add(p.id + " at " + s.spot.mark);
        for (Quests.Quest q : Quests.all()) for (Quests.Step s : q.steps) {
            if (!s.where.startsWith("who:") && places.one(Spot.of(s.where).mark) == null) none.add(q.id + " at " + s.where);
            if (s.deed.equals("reached") && places.one(s.to) == null) none.add(q.id + " to " + s.to);
        }
        for (Haunts.Camp c : Haunts.all()) for (Haunts.One o : c.all) if (o.by != null && places.one(o.by) == null) none.add(c.name + " by " + o.by);
        assertTrue("nowhere: " + none, none.isEmpty());
    }

    /** As it is looked for in the game: the nearest free cell within a few steps, a little higher or a little lower. */
    private void room(String who, double px, double py, double pz, Foe f) {
        double at = Double.isNaN(py) ? Haunts.ground(land, (int) Math.floor(px), (int) Math.floor(pz)) : py;
        for (int r = 0; r < 5; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = (int) Math.floor(px) + dx, z = (int) Math.floor(pz) + dz;
                    for (int y = (int) Math.floor(at) + 2; y >= at - 4; y--) if (stands(x, y, z, (int) Math.ceil(f.tall)) && (f.wet || Vox.of(land.cell(x, y, z)) != Vox.WATER)) return;
                }
        wrong.add(who + " at " + (int) px + " " + (int) at + " " + (int) pz);
    }

    /** Whether feet can be in this cell with so many cells of room for the rest. */
    private boolean stands(int x, int y, int z, int high) {
        if (top(x, y, z) > 4 || top(x, y, z) == 0 && top(x, y - 1, z) == 0) return false;
        for (int i = 1; i < high; i++) if (top(x, y + i, z) > 0) return false;
        return true;
    }

    private int top(int x, int y, int z) {
        int c = land.cell(x, y, z), t = 0;
        if (!Vox.of(c).solid) return 0;
        int[] b = Form.of(c).boxes;
        for (int i = 4; i < b.length; i += 6) t = Math.max(t, b[i]);
        return t;
    }
}
