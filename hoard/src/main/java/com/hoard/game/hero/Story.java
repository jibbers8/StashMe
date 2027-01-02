package com.hoard.game.hero;

import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.coop.Country;
import com.hoard.game.fight.Fighter;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Foes;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Shops;
import com.hoard.rpg.Spell;
import com.hoard.rpg.story.Handed;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;
import com.hoard.rpg.story.Tale;
import com.hoard.rpg.story.Things;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * One player's story, on the server: it hears what is done and what is said, moves the {@link Tale} on, hands things over, and keeps the
 * page "journal". The client is sent the whole tale whenever it is any different.
 */
public final class Story implements Tale.Hands {
    private static final Map<String, Story> ALL = new HashMap<String, Story>();
    private final EntityPlayerMP p;
    public final Tale tale = new Tale();
    private String sent = "";
    private boolean kit, quiet;
    /** Has come in, and been given what he had missed. Until then nobody counts him among those who are here. */
    private boolean here;
    private int ticks;
    /** Seconds that somebody who has been judged has been waiting. */
    private int judged;
    /** The ending has been sent for since we came in: it is not begun a second time while it runs. */
    private boolean ending;

    private Story(EntityPlayerMP p) {
        this.p = p;
        NBTTagCompound t = page();
        tale.read(Tale.carried(t.getString("tale")));
        tale.hands = this;
        if (tale.step("road") == 0) {
            tale.raise("realm");
            tale.begin("road");
        }
        // A game begun for trying something out starts with a sword in it, and no story in the way.
        if (System.getProperty("drive.dir") != null && !Boolean.getBoolean("hoard.story") && tale.step("road") == 1) {
            tale.go("road", 5);
            kit().gain("squire");
            kit = true;
        }
    }

    public static Story of(EntityPlayerMP p) {
        Story s = ALL.get(p.getName());
        if (s == null || s.p != p) {
            // The same one of us in another body has not just come in.
            boolean here = s != null && s.here;
            ALL.put(p.getName(), s = new Story(p));
            s.here = here;
        }
        return s;
    }

    private NBTTagCompound page() {
        return Hero.of(p).page("journal");
    }

    private Kit kit() {
        return Kit.of(p);
    }

    // ---- what goes on

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new Ears());
        Deeds.listen((who, what, which) -> of(who).heard(what, which));
        Wire.onServer("talk", (p, t) -> of(p).said(t.getString("who"), t.getString("say"), t.getInteger("node"), t.getInteger("answer")));
        Wire.onServer("touch", (p, t) -> of(p).touched(t.getString("id")));
        Wire.onServer("follow", (p, t) -> {
            String q = t.getString("id");
            if (!q.isEmpty() && Quests.of(q) == null) return;
            of(p).tale.followed = q;
            of(p).tell();
        });
        Wire.onServer("here", (p, t) -> {
            of(p).page().setString("place", t.getString("name"));
            if (t.getString("flag").startsWith("named.")) of(p).tale.raise(t.getString("flag"));
        });
        // The dark has lifted and there is something to see: three seconds from now it is the world as usual.
        Wire.onServer("up", (p, t) -> {
            Fighter.of(p).settle(60);
            of(p).resume();
        });
        Wire.onServer("name", (p, t) -> of(p).hatched(t.getString("name")));
        Wire.onServer("dawn", (p, t) -> {
            of(p).tale.raise("dawn");
            of(p).tell();
        });
        Wire.onServer("hearth", (p, t) -> of(p).hearth(t.getInteger("n"), t.getString("do")));
        Wire.onServer("shop", (p, t) -> of(p).buy(t.getString("shop"), t.getString("id")));
    }

    public static final class Ears {
        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase == TickEvent.Phase.END && e.player instanceof EntityPlayerMP && HoardWorld.is(e.player.worldObj)) of((EntityPlayerMP) e.player).tick();
        }

        @SubscribeEvent
        public void in(PlayerEvent.PlayerLoggedInEvent e) {
            if (!(e.player instanceof EntityPlayerMP) || !HoardWorld.is(e.player.worldObj)) return;
            Story s = of((EntityPlayerMP) e.player);
            s.sent = "";
            // A country from before it had pages of its own takes them from whoever asks first. That is to be the one it belongs to.
            if (com.hoard.game.coop.Near.host(s.p)) for (String page : new String[]{"camps", "dragons"}) Country.page(s.p, page);
            // Candle-ends that were still in the air when we left have landed.
            NBTTagCompound g = Hero.of(s.p).page("purse");
            if (g.getInteger("air") > 0) {
                s.kit().ends += g.getInteger("air");
                g.setInteger("air", 0);
                s.kit = true;
            }
            java.util.List<Story> others = s.others();
            // Nothing they have just done is left out.
            for (Story o : others) o.tell();
            s.late(others.isEmpty() ? null : others.get(0));
            // These four changed places once: whoever had opened the one chest would never find what had been in the other.
            for (String[] w : new String[][]{{"chest.3", "cutpurses"}, {"chest.11", "chandelier"}, {"chest.23", "longwait"}, {"chest.40", "kitestring"}})
                if (s.tale.flag(w[0]) && !s.kit().weapons.containsKey(w[1])) {
                    s.kit().weapons.put(w[1], 0);
                    s.kit = true;
                }
            // And this one lay in a chest before it was to be had for the last beach.
            if ((s.tale.step("sun") < 0 || s.tale.step("sun") > 2) && s.kit().charms.add(com.hoard.rpg.Charm.CUCKOO)) s.kit = true;
            s.here = true;
            if (s.tale.lostEgg(s.stage())) s.hatched("");
            // Left behind by an older game, which did not ask who was dead when it hatched.
            else if (s.stage() > 0 && s.stage() < s.due()) Hero.of(s.p).page("dragon").setInteger("stage", s.due());
            s.tell();
            Fighter.of(s.p).settle(1200);
            Places.Place at = Hoard.places().one("start");
            // The first thing there is to see is the wagon, and what is behind it.
            if (at != null && s.tale.step("road") == 1 && s.page().getInteger("seconds") == 0) s.p.playerNetServerHandler.setPlayerLocation(at.x, s.p.posY, at.z, at.yaw, 4);
            else s.free();
        }

        @SubscribeEvent
        public void out(PlayerEvent.PlayerLoggedOutEvent e) {
            if (e.player instanceof EntityPlayerMP) com.hoard.game.foe.Lairs.left((EntityPlayerMP) e.player);
            ALL.remove(e.player.getName());
        }
    }

    private void tick() {
        if (!here) return;
        ticks++;
        if (ticks % 20 == 0) page().setInteger("seconds", page().getInteger("seconds") + 1);
        // Whoever finds another way to the castle has come down the road as well.
        Places.Place hall = ticks % 5 == 0 && tale.step("road") == 4 ? Hoard.places().one("hearth 3") : null;
        if (hall != null && near(hall.x, hall.y, hall.z, 9)) tale.go("road", 5);
        // A friend put the egg in the fire: there is one for each of us.
        if (ticks % 20 == 0 && tale.lostEgg(stage())) hatched("");
        if (ticks % 5 == 0) for (Quests.Quest q : tale.going()) {
            Quests.Step s = q.step(tale.step(q.id));
            if (!s.deed.equals(Deeds.REACHED)) continue;
            Places.Place at = Hoard.places().one(s.to);
            // A fire on the road is reached from as far off as it catches.
            if (at == null || near(at.x, at.y, at.z, s.to.startsWith("hearth ") && !s.to.equals("hearth 3") ? 13 : 9)) {
                Deeds.tell(p, Deeds.REACHED, s.to);
                break;
            }
            // Past it by another way, and on to what comes after it: nobody has to go back for a place.
            int to = 0;
            for (int i = tale.step(q.id) + 1; q.step(i) != null && q.step(i).deed.equals(Deeds.REACHED); i++) {
                Places.Place on = Hoard.places().one(q.step(i).to);
                if (on != null && near(on.x, on.y, on.z, 9)) to = i;
            }
            if (to == 0) continue;
            tale.go(q.id, to);
            Deeds.tell(p, Deeds.REACHED, q.step(to).to);
            break;
        }
        if (!coming.isEmpty() || !ambushers.isEmpty()) next();
        // Somebody has been judged, and whoever had him in hand has let go of him: then it is done all the same.
        java.util.List<String> waiting = ticks % 20 == 0 ? tale.waiting() : java.util.Collections.<String>emptyList();
        if (ticks % 20 == 0) judged = waiting.isEmpty() || waiting.contains("freed.kiln") && com.hoard.game.foe.Lairs.ending("kiln") ? 0 : judged + 1;
        if (judged > 20) {
            judged = 0;
            for (String w : waiting) done(w);
        }
        if (ticks % 5 == 0 && tale.step("fires") == 1) for (Places.Place b : Hoard.places().like("beacon ")) {
            String lit = b.name.replace(' ', '.');
            if (tale.flag(lit) || p.getDistanceSq(b.x, b.y, b.z) > 14 * 14) continue;
            tale.raise(lit);
            tale.heard("fires", "");
        }
        if (ticks % 5 == 0) tell();
        if (ticks % 40 == 0 && tale.step("road") == 2 && !Fighter.of(p).settling()) ambush(true);
        if (ticks % 10 == 0 && p.onGround && !Fighter.of(p).settling()) for (Places.Place h : Hoard.places().like("hearth ")) {
            // Passing one is enough for it to catch, and for us to wake up beside it if the worst should happen.
            if (tale.flag("hearth." + h.name.substring(7)) || !near(h.x, h.y, h.z, 13) || h.name.equals("hearth 3") && tale.step("road") > 0) continue;
            if (shut(h)) continue;
            Fighter.of(p).camp(h.x, h.y, h.z, h.yaw + 180);
            tale.raise("hearth." + h.name.substring(7));
            save();
            tell();
        }
        if (ticks % 20 == 0) {
            // What the map remembers. The client works out the same thing for itself as it goes.
            byte[] seen = page().getByteArray("seen");
            if (seen.length == 0) seen = new byte[com.hoard.rpg.glass.Chart.ACROSS * com.hoard.rpg.glass.Chart.ACROSS / 8];
            if (com.hoard.rpg.glass.Chart.walk(seen, p.posX, p.posZ, 72)) page().setByteArray("seen", seen);
            byte[] trod = page().getByteArray("trod"), more = p.onGround ? com.hoard.rpg.glass.Chart.tread(trod, p.posX, p.posZ) : trod;
            if (more != trod) page().setByteArray("trod", more);
        }
    }

    private boolean near(double x, double y, double z, double far) {
        return Math.abs(p.posY - y) < 6 && (p.posX - x) * (p.posX - x) + (p.posZ - z) * (p.posZ - z) < far * far;
    }

    private void heard(String what, String which) {
        if (what.equals(Foes.COINS)) {
            kit().ends += Integer.parseInt(which);
            NBTTagCompound g = Hero.of(p).page("purse");
            g.setInteger("air", Math.max(0, g.getInteger("air") - Integer.parseInt(which)));
            kit().changed();
            return;
        }
        tale.heard(what, which);
        if (what.equals(Deeds.FREED) || what.equals(Deeds.FELLED)) freed(which);
        tell();
    }

    /** "felled.sorrel": it is over with him, and each of us is told. */
    private void done(String what) {
        int dot = what.indexOf('.');
        for (net.minecraft.entity.player.EntityPlayer o : new java.util.ArrayList<net.minecraft.entity.player.EntityPlayer>(p.worldObj.playerEntities)) if (o instanceof EntityPlayerMP) Deeds.tell((EntityPlayerMP) o, what.substring(0, dot), what.substring(dot + 1));
    }

    /** Whoever else plays in this country, and has come in. */
    private java.util.List<Story> others() {
        java.util.List<Story> l = new java.util.ArrayList<Story>();
        for (net.minecraft.entity.player.EntityPlayer o : p.worldObj.playerEntities) if (o != p && o instanceof EntityPlayerMP && of((EntityPlayerMP) o).here) l.add(of((EntityPlayerMP) o));
        return l;
    }

    /**
     * Comes in. The story stands where it stands for the country; what it has handed out while we were away we are given now, once. What we have
     * besides is our own, and what the others have is theirs. o: somebody who is there already, or null.
     */
    private void late(Story o) {
        // A country we have written, and we have not been anywhere: it is what is left of a book that was burnt or lost.
        if (o == null && page().getInteger("seconds") == 0 && Country.of(p.worldObj).story().getString("by").equals(p.getName())) Country.of(p.worldObj).anew();
        NBTTagCompound c = Country.of(p.worldObj).story();
        boolean fresh = page().getInteger("seconds") == 0;
        if (!page().hasKey("handed")) had(fresh ? java.util.Collections.<String>emptySet() : Handed.due(tale, Hoard.places()).keySet());
        // Nobody has been here since but us, or nobody ever.
        if (!c.hasKey("tale") || c.getString("by").equals(p.getName())) return;
        Tale country = new Tale();
        country.read(Tale.carried(c.getString("tale")));
        tale.join(country);
        Kit k = kit();
        java.util.Set<String> had = had();
        Map<String, java.util.List<String>> due = Handed.due(tale, Hoard.places());
        boolean bare = k.weapons.isEmpty();
        java.util.List<String> missed = Handed.missed(due, had);
        // A few things are shown one by one; all there is would take all evening.
        quiet = missed.size() > 5;
        for (String id : missed) {
            if (id.startsWith("ends.")) k.ends += Integer.parseInt(id.substring(5));
            else {
                boolean many = id.matches(".*\\.\\d+");
                given(many ? id.substring(0, id.lastIndexOf('.')) : id, many ? Integer.parseInt(id.substring(id.lastIndexOf('.') + 1)) : 1);
            }
        }
        quiet = false;
        had(due.keySet());
        if (bare && tale.step("road") != 1 && k.bare()) k.gain("squire");
        if (bare && !k.bare()) k.weapons.put(k.hand[0], Handed.level(tale));
        if (bare) {
            // And the rest of them one step behind it, as they would have come to somebody who was here.
            int least = Math.max(0, Handed.level(tale) - 1);
            for (java.util.Map.Entry<String, Integer> w : k.weapons.entrySet()) if (w.getValue() < least) w.setValue(least);
        }
        // A letter, an egg, a pipe: they are carried for the story, by all of us or by nobody.
        NBTTagCompound items = c.getCompoundTag("items");
        k.items.clear();
        for (Object key : items.getKeySet()) k.items.put((String) key, items.getInteger((String) key));
        kit = true;
        NBTTagCompound d = Hero.of(p).page("dragon");
        if (stage() == 0 && c.getInteger("stage") > 0) d.setString("name", "Ember");
        if (stage() < c.getInteger("stage")) d.setInteger("stage", c.getInteger("stage"));
        if (o == null) return;
        if (!fresh || tale.step("road") == 1) return;
        // Beside them, where there is room, and turned to them.
        double x = o.p.posX, y = o.p.posY, z = o.p.posZ;
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(o.p.rotationYaw + 90 + i * 45), px = x - Math.sin(a) * 1.8, pz = z + Math.cos(a) * 1.8, py = floor(px, y, pz);
            if (Math.abs(py - y) > 1.2 || com.hoard.game.foe.Ways.solid(p.worldObj, px, py + .5, pz) || com.hoard.game.foe.Ways.solid(p.worldObj, px, py + 1.5, pz)) continue;
            x = px;
            y = py;
            z = pz;
            break;
        }
        p.playerNetServerHandler.setPlayerLocation(x, y, z, (float) Math.toDegrees(Math.atan2(-(o.p.posX - x), o.p.posZ - z)), 0);
        page().setInteger("seconds", 1);
        NBTTagCompound bed = Hero.of(o.p).page("fight");
        if (bed.hasKey("x")) Fighter.of(p).camp(bed.getDouble("x"), bed.getDouble("y"), bed.getDouble("z"), bed.getFloat("yaw"));
    }

    /** Keeps it and sends it, if there is anything new in it. */
    private void tell() {
        boolean carried = kit;
        if (kit) {
            kit = false;
            kit().changed();
        }
        String s = tale.write();
        if (carried || !s.equals(sent)) country(s);
        if (s.equals(sent)) return;
        sent = s;
        page().setString("tale", s);
        // One country, one story: the others have it from here, and each tells his own client in his own time.
        for (Story o : others()) for (String q : o.tale.join(tale)) o.moved(Quests.of(q), o.tale.step(q));
        // Whoever is here has been given whatever there was to be given.
        java.util.Set<String> due = Handed.due(tale, Hoard.places()).keySet();
        had(due);
        for (Story o : others()) o.had(due);
        StringBuilder f = new StringBuilder();
        for (String d : new String[]{"hawthorn", "dirge", "kiln", "vesper"}) if (tale.flag("freed." + d)) f.append(d).append(' ');
        page().setString("freed", f.toString().trim());
        NBTTagCompound t = new NBTTagCompound();
        t.setString("tale", s);
        t.setString("name", Hero.of(p).page("dragon").getString("name"));
        t.setInteger("stage", stage());
        if (page().hasKey("seen")) t.setByteArray("seen", page().getByteArray("seen"));
        if (page().hasKey("trod")) t.setByteArray("trod", page().getByteArray("trod"));
        Wire.to(p, "tale", t);
    }

    /** Writes down for the country how it stands. */
    private void country(String s) {
        NBTTagCompound c = Country.of(p.worldObj).story(), items = new NBTTagCompound();
        c.setString("tale", s);
        c.setString("by", others().isEmpty() ? p.getName() : "");
        c.setInteger("stage", Math.max(c.getInteger("stage"), stage()));
        for (Map.Entry<String, Integer> i : kit().items.entrySet()) items.setInteger(i.getKey(), i.getValue());
        c.setTag("items", items);
    }

    /** What the story has handed to us, by name: see {@link Handed}. */
    private java.util.Set<String> had() {
        return new java.util.LinkedHashSet<String>(java.util.Arrays.asList(page().getString("handed").split("\n")));
    }

    private void had(java.util.Set<String> also) {
        java.util.Set<String> all = had();
        all.addAll(also);
        all.remove("");
        page().setString("handed", String.join("\n", all));
    }

    /** Something met by the way, which is for whoever met it. */
    public void gift(String[] effects) {
        for (String e : effects) {
            String id = e.substring(e.indexOf(':') + 1);
            boolean many = id.matches(".*\\.\\d+");
            given(many ? id.substring(0, id.lastIndexOf('.')) : id, many ? Integer.parseInt(id.substring(id.lastIndexOf('.') + 1)) : 1);
        }
        tell();
    }

    /** Something off the way has been come upon: "aside oak". Nothing is said about it; from now on it is on the map. */
    public void found(String mark) {
        if (tale.flag("found." + mark)) return;
        tale.raise("found." + mark);
        // What people in the town go by: "been.oak".
        tale.raise("been." + mark.split(":")[0].replace("aside ", ""));
        tell();
    }

    /** The same for what does not stay where it is: it is drawn where it was when we came upon it. */
    public void found(String mark, double x, double z) {
        for (String f : tale.flags("found.")) if (f.startsWith(mark + ":")) return;
        found(mark + ":" + (int) x + ":" + (int) z);
    }

    // ---- talking and touching

    private void said(String who, String say, int node, int answer) {
        People.Person o = People.of(who);
        if (o == null) return;
        if (say.equals("small")) {
            tell();
            return;
        }
        for (People.Say s : o.says) {
            if (!s.id.equals(say)) continue;
            if (answer < 0) com.hoard.game.foe.Seats.heard(p, who, node);
            if (tale.said(s, node, answer)) Deeds.tell(p, Deeds.TALKED, who);
            tell();
            return;
        }
    }

    private void touched(String id) {
        Things.Thing t = Things.of(Hoard.places(), id);
        if (t == null || !t.when.holds(tale) || !t.open.holds(tale)) return;
        Places.Place at = Hoard.places().one(t.spot.mark);
        if (at != null && !near(at.x + t.spot.dx, at.y, at.z + t.spot.dz, 12)) return;
        if (t.id.startsWith("hearth.")) rest(t.spot);
        tale.run(t.effects);
        if (t.id.startsWith("chest.") || t.id.startsWith("hearth.")) Deeds.tell(p, Deeds.OPENED, t.spot.mark);
        tell();
    }

    // ---- hearths

    private void rest(Spot s) {
        Places.Place h = Hoard.places().one(s.mark);
        if (h == null) return;
        // On the near side of it, looking into it.
        double yaw = Math.toDegrees(Math.atan2(-(h.x - p.posX), h.z - p.posZ));
        Fighter.of(p).rest(p.posX, p.posY, p.posZ, (float) yaw);
        tale.raise("hearth." + s.mark.substring(7));
        Deeds.tell(p, Deeds.RESTED, s.mark);
        save();
    }

    private void hearth(int n, String what) {
        if (what.equals("burn") && tale.items("ledger") > 0) {
            tale.run(new String[]{"take:item.ledger", "+burnt", "step:tuesday=3"});
            tell();
        }
        if (!what.equals("go") || !tale.flag("hearth." + n)) return;
        Places.Place h = Hoard.places().one("hearth " + n);
        if (h == null) return;
        double a = Math.toRadians(h.yaw);
        double x = h.x - Math.sin(a) * 2.4, z = h.z + Math.cos(a) * 2.4;
        p.playerNetServerHandler.setPlayerLocation(x, floor(x, h.y, z), z, h.yaw + 180, 0);
        rest(Spot.of("hearth " + n));
        tell();
    }

    /** The land is made anew with every version, and may have risen over where we lay down. */
    private void free() {
        if (p.posX < 0 || !com.hoard.game.foe.Ways.solid(p.worldObj, p.posX, p.posY + .5, p.posZ) && !com.hoard.game.foe.Ways.solid(p.worldObj, p.posX, p.posY + 1.5, p.posZ)) return;
        p.playerNetServerHandler.setPlayerLocation(p.posX, floor(p.posX, p.posY, p.posZ), p.posZ, p.rotationYaw, 0);
    }

    /** Out of a dream, beside the hearth it was dreamt at. */
    public static void wake(EntityPlayerMP p, int n) {
        of(p).hearth(n, "go");
    }

    /** The nearest thing to stand on here, looking up a little and then down. */
    private double floor(double x, double y, double z) {
        return com.hoard.game.foe.Ways.floor(p.worldObj, x, y + 1, z, 6) + .05;
    }

    /** Written down now, not when Minecraft next thinks of it. */
    private void save() {
        page().setString("tale", tale.write());
        WorldServer w = p.getServerForPlayer();
        w.getMinecraftServer().getConfigurationManager().saveAllPlayerData();
        w.getSaveHandler().saveWorldInfoWithPlayer(w.getWorldInfo(), w.getMinecraftServer().getConfigurationManager().getHostPlayerData());
        // The country after the tale: what a tale knows can be written into the country, see Lairs.agree.
        w.getMapStorage().saveAllData();
    }

    // ---- shops

    private void buy(String shop, String id) {
        Shops.Ware w = Shops.of(shop, id);
        Kit k = kit();
        int cost = w == null ? 0 : com.hoard.game.foe.Parties.price(p, shop, w.cost);
        if (w == null || k.ends < cost || !w.when.holds(tale) || Shops.had(w, k.weapons.keySet(), k.charms, k.armours) || tale.flag("bought." + shop + "." + id)) return;
        k.ends -= cost;
        if (w.once()) tale.raise("bought." + shop + "." + id);
        if (id.equals("rest")) Fighter.of(p).rest(p.posX, p.posY, p.posZ, p.rotationYaw);
        else given(id, 1);
        k.changed();
        tell();
    }

    // ---- the dragon

    private int stage() {
        return Hero.of(p).page("dragon").getInteger("stage");
    }

    /** How old it ought to be: one age for having hatched, one for Captain Sorrel, and one for each of the two whom the great houses leant on. */
    private int due() {
        int n = 1;
        for (String w : new String[]{"felled.sorrel", "freed.dirge", "freed.kiln"}) if (tale.flag(w)) n++;
        return n;
    }

    private void hatched(String name) {
        name = name.trim();
        NBTTagCompound d = Hero.of(p).page("dragon");
        d.setString("name", name.isEmpty() ? "Ember" : name.substring(0, Math.min(14, name.length())));
        if (stage() == 0) {
            d.setInteger("stage", due());
            Deeds.tell(p, "hatched", d.getString("name"));
        }
        sent = "";
        save();
        tell();
    }

    /** Whoever left before the morning had come has it now. */
    private void resume() {
        if (ending || !tale.owesMorning()) return;
        ending = true;
        NBTTagCompound t = new NBTTagCompound();
        t.setString("who", "dawn");
        t.setBoolean("again", true);
        Wire.to(p, "freed", t);
    }

    private void freed(String who) {
        int s = stage();
        if (s > 0 && s < due()) {
            Hero.of(p).page("dragon").setInteger("stage", due());
            Deeds.tell(p, Deeds.GREW, String.valueOf(due()));
        }
        sent = "";
        // Of the lords only the captain changes anything one could see from a hill.
        if (com.hoard.rpg.Foe.known(who) && java.util.Arrays.asList(com.hoard.rpg.Beaten.LORDS).contains(who) && !who.equals("sorrel")) {
            save();
            return;
        }
        // Not before he himself has gone, or lies there.
        if (!com.hoard.game.foe.Lairs.ending(who)) show(who);
        save();
    }

    /** What happened to him before our eyes is over, and now it is the country's turn. */
    public void shown(String who) {
        show(who);
        save();
    }

    /** Something happens to the whole country at once, and we are to see it. */
    private void show(String who) {
        // With friends in nothing waits for us while we look: whoever is in the middle of a fight elsewhere is let alone for so long.
        if (!others().isEmpty()) Fighter.of(p).settle(who.equals("vesper") ? 1200 : 600);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("who", who);
        Wire.to(p, "freed", t);
    }

    // ---- what the tale does to the world

    /** Nobody has to race for anything: whatever the story hands one of us, it hands to each of us. */
    @Override
    public void give(String id, int n) {
        for (Story o : others()) o.given(id, n);
        given(id, n);
    }

    private void given(String id, int n) {
        Kit k = kit();
        String kind = id.contains(".") ? id.substring(0, id.indexOf('.')) : id, what = id.substring(id.indexOf('.') + 1);
        // Bought already, and then found: somebody will want the second one.
        if (kind.equals("weapon") && k.weapons.containsKey(what) || kind.equals("charm") && k.charms.contains(com.hoard.rpg.Charm.of(what))) {
            int paid = 120;
            for (Shops.Ware w : Shops.all()) if (w.id.equals(kind + "." + what)) paid = w.cost;
            given("ends", paid);
            return;
        }
        if (kind.equals("ends")) {
            Foes.spill(p, p.posX - Math.sin(Math.toRadians(p.rotationYaw)) * 1.5, p.posY + .8, p.posZ + Math.cos(Math.toRadians(p.rotationYaw)) * 1.5, n);
            return;
        }
        if (kind.equals("point")) k.points += n;
        else if (kind.equals("flask")) {
            k.flasksMost += n;
            k.flasks += n;
        } else {
            boolean had = k.weapons.containsKey(what);
            int best = k.weapons.isEmpty() ? 0 : java.util.Collections.max(k.weapons.values());
            for (int i = 0; i < n; i++) k.gain(what);
            // What is found late on the road is not worse than what has been to the smith all the way, or nobody would try it.
            if (!had && k.weapons.containsKey(what)) k.weapons.put(what, Math.max(0, Math.max(Handed.level(tale), best) - 1));
        }
        kit = true;
        if (quiet) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setString("id", id);
        t.setInteger("n", n);
        Wire.to(p, "got", t);
    }

    @Override
    public void take(String id) {
        for (Story o : others()) o.taken(id);
        taken(id);
    }

    private void taken(String id) {
        kit().spend(id.substring(id.indexOf('.') + 1), 1);
        kit = true;
    }

    @Override
    public int items(String id) {
        return kit().items(id);
    }

    @Override
    public void moved(Quests.Quest q, int step) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("quest", q.id);
        t.setInteger("step", step);
        Wire.to(p, "quest", t);
        if (q.id.equals("siege") && step < 0) show("siege");
    }

    /**
     * One, and then when that has been thought about, two more: out of the trees, behind the wagon. And as many again as there ought
     * still to be, should they have been lost: by leaving the game in the middle of it, or by our dying of it.
     */
    private final java.util.List<EntityFoe> coming = new java.util.ArrayList<EntityFoe>(), ambushers = new java.util.ArrayList<EntityFoe>();
    private int comeIn, laugh;

    /** The next of them, if it is time or there is nobody left to wait for. None of them gives up and goes home: they have seen the wagon. */
    private void next() {
        boolean fighting = false;
        if (laugh > 0) laugh--;
        for (java.util.Iterator<EntityFoe> i = ambushers.iterator(); i.hasNext(); ) {
            EntityFoe f = i.next();
            if (f.isDead || f.health() <= 0) i.remove();
            else {
                fighting = true;
                if (laugh == 0 && !f.knowsUs() && (ticks % 40 == 0 || ambushers.size() == 1)) f.hunt(p);
            }
        }
        if (coming.isEmpty()) return;
        boolean first = tale.count("road") == 0;
        // Time to try a swing before the first, and to breathe after him.
        comeIn = Math.min(comeIn - 1, first ? fighting ? 400 : 170 : fighting ? 100 : tale.count("road") == 1 ? 70 : 24);
        if (comeIn > 0) return;
        comeIn = first ? 400 : 100;
        EntityFoe f = coming.remove(0);
        if (f == null || f.isDead) return;
        double[] at = first ? before() : null;
        if (at != null) f.setPosition(at[0], at[1], at[2]);
        Places.Place s = Hoard.places().one("start");
        f.home(s.x + 4, s.y, s.z, 90);
        ambushers.add(f);
        // The first of them cannot keep it to himself, and has to be looked round for. The others have learned from that.
        if (first && ambushers.size() == 1 && tale.count("road") == 0 && laugh == 0) {
            f.sound("laugh", 1);
            laugh = 24;
        } else f.hunt(p);
    }

    /** The first of them comes from where we are looking: a place behind a tree, or whatever else there is. Null if there is none. */
    private double[] before() {
        net.minecraft.world.World w = p.worldObj;
        for (int d = 12; d < 22; d += 2) for (int a = 0; a < 9; a++) {
            double r = Math.toRadians(p.rotationYaw + (a % 2 == 0 ? 1 : -1) * (a + 1) / 2 * 9), x = p.posX - Math.sin(r) * d, z = p.posZ + Math.cos(r) * d, y = p.posY - 3;
            while (y < p.posY + 5 && !(com.hoard.game.foe.Ways.solid(w, x, y - .5, z) && !com.hoard.game.foe.Ways.solid(w, x, y + .5, z) && !com.hoard.game.foe.Ways.solid(w, x, y + 1.5, z))) y++;
            if (y >= p.posY + 5) continue;
            y = Math.floor(y);
            boolean seen = false;
            for (double h = .4; h < 2; h += .6) seen |= w.rayTraceBlocks(new net.minecraft.util.Vec3(p.posX, p.posY + 1.6, p.posZ), new net.minecraft.util.Vec3(x, y + h, z), false, true, false) == null;
            if (!seen) return new double[]{x, y + .1, z};
        }
        return null;
    }

    private void ambush(boolean lost) {
        // They come once, however many of us there are.
        for (Story o : others()) if (!o.coming.isEmpty() || !o.ambushers.isEmpty()) return;
        int here = 0;
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && ((EntityFoe) o).tag.equals("road") && !((EntityFoe) o).isDead) here++;
        if (lost && here > 0) return;
        coming.clear();
        ambushers.clear();
        laugh = 0;
        Places.Place s = Hoard.places().one("start");
        // Down the road, where it comes out of the trees behind us.
        int[][] at = {{15, -3}, {22, -4}, {25, -5}};
        for (int i = tale.count("road"); i < at.length; i++) {
            Places.Place m = Hoard.places().one("start foe " + (i + 1));
            double x = m == null ? s.x + at[i][0] : m.x, z = m == null ? s.z + at[i][1] : m.z;
            // The wood lies higher than the road does.
            double y = s.y - 3;
            while (y < s.y + 9 && !(com.hoard.game.foe.Ways.solid(p.worldObj, x, y - .5, z) && !com.hoard.game.foe.Ways.solid(p.worldObj, x, y + .5, z) && !com.hoard.game.foe.Ways.solid(p.worldObj, x, y + 1.5, z))) y++;
            coming.add(Foes.put(p.worldObj, "goblin cutter", x, y + .1, z, "road"));
        }
        // What it says about the thing we have just picked up is read first.
        comeIn = lost ? 30 : 170;
    }

    @Override
    public void act(String what, String which) {
        if (what.equals("spawn") && which.equals("road")) ambush(false);
        if (which.equals("learn")) {
            Spell last = null;
            for (Spell s : kit().spells) last = s;
            Deeds.tell(p, Deeds.LEARNED, last == null ? "" : last.id);
        }
        // For all of us, as it is with everything that is over.
        if (which.startsWith("felled.") || which.startsWith("freed.")) Deeds.tell(p, Deeds.JUDGED, which.substring(which.indexOf('.') + 1));
        if (which.equals("dawn")) {
            ending = true;
            show("dawn");
            for (Story o : others()) {
                o.ending = true;
                o.show("dawn");
            }
        }
        if (which.equals("annis")) com.hoard.game.Scenes.play(p, "annis.post");
        if (which.equals("hold.good") || which.equals("hold.bad")) com.hoard.game.foe.Inside.answered(p, which.equals("hold.good"));
        if (which.equals("wear.coat")) {
            kit().wear("coat");
            kit = true;
            com.hoard.game.foe.Inside.wear(p);
        }
        if (which.equals("organ")) Deeds.tell(p, Deeds.OPENED, "lair dirge");
        if (which.equals("west")) Deeds.tell(p, Deeds.OPENED, "lair vesper");
    }

    /** On the far side of something that is still shut, and we are on this one. */
    private boolean shut(Places.Place h) {
        for (com.hoard.rpg.Locks l : com.hoard.rpg.Locks.values()) if (!l.open(tale) && l.in(h.x, h.z) && !l.in(p.posX, p.posZ)) return true;
        return false;
    }
}
