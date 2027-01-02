package com.hoard.game.client.tale;

import com.hoard.game.client.Mine;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Items;
import com.hoard.rpg.Spell;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;
import com.hoard.rpg.glass.PackBoard;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Tale;

import net.minecraft.nbt.NBTTagCompound;

/** Our story as the client knows it: a copy of the server's, and the news of what has just changed in it. */
public final class Ours {
    public static final Tale TALE = new Tale();
    /** What we called it, and how grown it is: 0 none yet, 1 to 4. */
    public static String dragon = "";
    public static int stage;
    /** Goes up whenever the tale is any different. */
    static int turn;

    public static int turn() {
        return turn;
    }

    static {
        TALE.hands = new Tale.Hands() {
            @Override
            public void give(String id, int n) {
            }

            @Override
            public void take(String id) {
            }

            @Override
            public void act(String what, String which) {
            }

            @Override
            public void moved(Quests.Quest q, int step) {
            }

            @Override
            public int items(String id) {
                return Mine.KIT.items(id);
            }
        };
    }

    private Ours() {
    }

    static void listen() {
        Wire.onClient("tale", t -> {
            TALE.read(t.getString("tale"));
            dragon = t.getString("name");
            stage = t.getInteger("stage");
            if (t.hasKey("seen")) Bags.seen(t.getByteArray("seen"));
            if (t.hasKey("trod")) Bags.trod = t.getByteArray("trod");
            turn++;
            com.hoard.game.client.Music.spring(TALE.flag("freed.hawthorn"));
        });
        Wire.onClient("got", t -> got(t.getString("id"), t.getInteger("n")));
        Wire.onClient("quest", t -> {
            int step = t.getInteger("step");
            Quests.Quest q = Quests.of(t.getString("quest"));
            if (step < 0) {
                Glass.note(icon(q), q.name + ", done");
                Noises.near("ui.quest.done", 1, 1);
            } else {
                if (step == 1 && !q.main) Glass.note(icon(q), q.name);
                Noises.near("ui.quest", 1, 1);
            }
        });
        Wire.onClient("woke", t -> {
            com.hoard.game.client.Ride.down();
            com.hoard.game.client.ui.Curtain.drop();
            Glass.say(t.getBoolean("won") ? "I woke up. My arm aches. I think I was hitting the bench." : "I woke up. The fire's still going. It was only a dream.");
        });
        Wire.onClient("freed", t -> freed(t.getString("who"), t.getBoolean("again")));
    }

    /** What there is to be seen as soon as nobody is talking any more: who, and whether it is for the second time. */
    private static final java.util.List<Object[]> NEXT = new java.util.ArrayList<Object[]>();

    /** As soon as nobody is talking any more. */
    static void then(Runnable what) {
        NEXT.add(new Object[]{what});
    }

    static void tick() {
        com.hoard.game.client.ui.Hold.Scene now = com.hoard.game.client.ui.Hold.now();
        if (NEXT.isEmpty() || now != null && !(now instanceof Acted && ((Acted) now).shuts())) return;
        Object[] n = NEXT.remove(0);
        if (n[0] instanceof Runnable) {
            ((Runnable) n[0]).run();
            return;
        }
        freed((String) n[0], (Boolean) n[1]);
    }

    /** A friend may have done it, at the other end of the country, while we are in a fight: then we keep our eyes and hands, and have the country at once. */
    private static void freed(String who, boolean again) {
        // Somebody is still speaking, and what he says is why it happens.
        if (com.hoard.game.client.ui.Hold.now() instanceof Talk) {
            NEXT.add(new Object[]{who, again});
            return;
        }
        // First who sits down, if we are there; and when that has been seen, the night.
        if (who.equals("dawn") && !again) {
            com.hoard.engine.land.Places.Place seat = com.hoard.game.Hoard.places().one("throne");
            net.minecraft.entity.Entity us = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
            String crown = TALE.flag("crown.mine") ? "crown.mine" : TALE.flag("crown.none") ? "crown.none" : "crown.maud";
            if (seat != null && us != null && Math.hypot(us.posX - seat.x, us.posZ - seat.z) < 50) Acted.play(crown);
            NEXT.add(new Object[]{"night", false});
            return;
        }
        if (who.equals("vesper") || who.equals("dawn") || who.equals("night")) {
            if (com.hoard.game.client.ui.Show.now() != null) com.hoard.game.client.ui.Show.open(null);
            com.hoard.game.client.ui.Hold.take(who.equals("vesper") ? new Nightfall() : new Ending(again));
            return;
        }
        com.hoard.engine.land.Places.Place l = com.hoard.game.Hoard.places().one("lair " + who) == null ? com.hoard.game.Hoard.places().one("seat " + who) : com.hoard.game.Hoard.places().one("lair " + who);
        net.minecraft.entity.Entity me = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (l != null && me != null && Math.hypot(me.posX - l.x, me.posZ - l.z) > 120 && com.hoard.game.client.Music.hunted())
            Glass.say(who.equals("hawthorn") ? "It smells of flowers. Somebody has done it." : who.equals("sorrel") ? "The roads are open. Somebody has done it." : who.equals("dirge") ? "Lanterns, going up. Somebody has done it." : "There's a fire on the mountain. Somebody has done it.");
        else {
            if (com.hoard.game.client.ui.Show.now() != null) com.hoard.game.client.ui.Show.open(null);
            com.hoard.game.client.ui.Hold.take(new Freed(who));
        }
    }

    public static String icon(Quests.Quest q) {
        return "quest." + q.id;
    }

    private static void got(String id, int n) {
        String kind = id.contains(".") ? id.substring(0, id.indexOf('.')) : id, what = id.substring(id.indexOf('.') + 1);
        Noises.near(kind.equals("item") ? "ui.take" : kind.equals("point") ? "level" : "ui.take", 1, 1);
        if (kind.equals("weapon")) {
            Weapon w = Weapons.of(what);
            PackBoard.next(PackBoard.ARMS);
            Glass.found(id, w.name, w.how + "|" + w.says, w.family.name);
        } else if (kind.equals("charm")) {
            Charm c = Charm.of(what);
            PackBoard.next(PackBoard.CHARMS);
            Glass.found(id, c.name, c.says, "Charm");
        } else if (kind.equals("armour")) {
            Armour a = Armour.of(what);
            PackBoard.next(PackBoard.ARMS);
            Glass.found(id, a.name, a.says, "Armour");
        } else if (kind.equals("spell")) {
            Spell s = Spell.of(what);
            String key = "Spell";
            for (int i = 0; i < 3; i++) if (what.equals(Mine.KIT.ready[i])) key = Controls.words("Spell, on {key.hoard.spell" + (i + 1) + "}");
            PackBoard.next(PackBoard.SPELLS);
            Glass.found(id, s.name, s.says, key);
        } else if (kind.equals("flask")) Glass.found("item.flask", "Another Flask", "One more swallow between hearths.", "Flask");
        else if (kind.equals("point")) {
            PackBoard.next(PackBoard.SKILLS);
            Glass.found("item.point", "You could learn something", Controls.words("There is a skill to choose: {key.hoard.pack}"), "");
        } else if (what.equals("egg") || what.equals("pipe") || what.equals("longcandle")) Glass.found(id, Items.of(what).name, Items.of(what).says, "");
        else Glass.took("item", what, Items.of(what).name, n);
    }

    static void send(String about, String... pairs) {
        NBTTagCompound t = new NBTTagCompound();
        for (int i = 0; i + 1 < pairs.length; i += 2) t.setString(pairs[i], pairs[i + 1]);
        Wire.toServer(about, t);
    }

    static void clear() {
        NEXT.clear();
        Bags.forget();
        PackBoard.next(-1);
        Sky.clear();
        Freed.after = false;
        TALE.read("");
        com.hoard.game.client.Music.fresh();
        dragon = "";
        stage = 0;
        turn++;
    }
}
