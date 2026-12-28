package com.riftfall.run;

import com.riftfall.core.Affix;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.City;
import com.riftfall.core.Pact;
import com.riftfall.core.Patron;
import com.riftfall.core.Rarity;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Scaling;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Stat;
import com.riftfall.core.Synergy;
import com.riftfall.core.Tag;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.Weapon;
import com.riftfall.core.WeaponType;
import com.riftfall.core.Words;
import com.riftfall.item.ItemRiftWeapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Builds every choice a player can be offered. */
final class Offers {
    private static final int GOLD = 0xFFD84A, HEAL = 0xFF5A6E, STEEL = 0xB0B0B0, PLAIN = 0xD8D8D8, DANGER = 0xE0304A, LEAF = 0x8CCB6E, WATER = 0x8FD0E0, LIGHT = 0xFFE9A8;
    /** Ends a price on its way to the client, which draws an icon in place of the word. Players only ever read "credit". */
    private static final String PRICE = " gold";

    static final class Stock {
        final String kind;
        final String id;
        final Weapon weapon;
        final int price;
        boolean sold;

        Stock(String kind, String id, Weapon weapon, int price) {
            this.kind = kind;
            this.id = id;
            this.weapon = weapon;
            this.price = price;
        }
    }

    /** What one Meter has in this visit to the floor. */
    static final class Shelf {
        List<Stock> stock;
        /** One carton a visit, whatever else is asked for. */
        Stock juice;
        /** How often it has been asked for something else. Each time costs twice the last. */
        int asked;
        boolean fed;
    }

    private Offers() {}

    // ---- cards

    private static Choice.Card boonCard(Choice c, RunPlayer p, Boon b, Runnable r) {
        int lvl = p.build.level(b.id);
        String who = b.isDuo() ? b.patron.godName + " & " + b.patron2.godName : b.patron.godName;
        Choice.Card x = c.card(b.name, b.rarity.color, r)
                .tag((lvl > 0 ? "Level " + (lvl + 1) + ", " : b.isDuo() ? "" : b.rarity.label + ", ") + (b.isDuo() ? "Hybrid, " + who : who))
                .icon("boon/" + b.id)
                .patron(b.patron, b.patron2)
                .level(lvl + 1, b.maxLevel)
                .line(b.describeUpgrade(lvl));
        Boon hybrid = Synergy.opens(p.build, b);
        if (hybrid != null) x.opens = hybrid.id;
        return fits(x, p, b.id, b.gives(), b.wants());
    }

    private static Choice.Card relicCard(Choice c, RunPlayer p, Relic r, Runnable a) {
        return fits(c.card(r.name, r.rarity.color, a).tag(r.rarity.label + ", lost property").icon("relic/" + r.id).line(r.text).story(r.story), p, r.id, r.gives(), r.wants());
    }

    /** Says what the player already has that this goes with, or what it would be waiting for. */
    private static Choice.Card fits(Choice.Card x, RunPlayer p, String id, Set<Tag> gives, Set<Tag> wants) {
        x.with.addAll(Synergy.partners(p.build, id, gives, wants));
        Tag t = Synergy.missing(p.build, wants);
        if (t != null) x.missing = t.label;
        return x;
    }

    private static Choice.Card weaponCard(Choice c, RunPlayer p, Weapon w, Runnable a) {
        Weapon now = p.build.weapon();
        // Side by side only for the same weapon: 3 a hit from a quick one is worth as much as 20 from a slow one.
        String damage = w.type == now.type ? Stat.trim(now.damage()) + (w.damage() < now.damage() ? "<" : ">") + Stat.trim(w.damage()) + " damage"
                : "About " + Math.round(Words.perSecond(now)) + (Words.perSecond(w) < Words.perSecond(now) ? "<" : ">") + Math.round(Words.perSecond(w)) + " damage a second, " + w.type.tempo().toLowerCase();
        Choice.Card x = c.card(w.fullName(), w.rarity.color, a).tag(w.rarity.label + " weapon").icon(ItemRiftWeapon.stack(w)).line(damage);
        // Nobody has to be told what the one in their hand does.
        if (w.type != now.type) x.line(w.type.trait);
        x.swap = "Replaces your " + now.fullName();
        for (Affix f : w.affixes) x.line(f.describe());
        return x;
    }

    // ---- what has to be shown

    /**
     * What this offer shows if it can: a hybrid the build has just grown into, or something from a pack grown on the Seedling
     * since the last shift. patron is null for any, and grafts is false for lost property.
     */
    private static String[] due(RunPlayer p, Patron patron, boolean grafts) {
        List<String> l = new ArrayList<String>();
        if (grafts) for (Boon b : Boons.crossed(p.build, patron)) if (!p.crossed.contains(b.id)) l.add(b.id);
        for (String id : p.fresh) if (Unlocks.get(id).kind == (grafts ? Unlock.Kind.GRAFTS : Unlock.Kind.PROPERTY)) l.addAll(Unlocks.get(id).holds);
        return l.toArray(new String[l.size()]);
    }

    /** One look at one thing out of a new pack is enough. */
    private static void shown(RunPlayer p, List<String> ids) {
        for (java.util.Iterator<String> it = p.fresh.iterator(); it.hasNext(); )
            if (!java.util.Collections.disjoint(Unlocks.get(it.next()).holds, ids)) it.remove();
    }

    private static List<Relic> relics(RunPlayer p, int count, float luck, Rarity min) {
        List<Relic> found = Relics.offer(p.rand, p.build, count, luck, min, due(p, null, false));
        List<String> ids = new ArrayList<String>();
        for (Relic r : found) ids.add(r.id);
        shown(p, ids);
        return found;
    }

    private static Weapon weapon(RunPlayer p, int floor, float luck) {
        Weapon w = Weapon.drop(p.rand, p.build, floor, luck);
        for (String id : p.fresh)
            if (Unlocks.get(id).kind == Unlock.Kind.TOOL) {
                shown(p, Unlocks.get(id).holds);
                return Weapon.roll(p.rand, WeaponType.valueOf(Unlocks.get(id).holds.get(0)), w.rarity, w.level);
            }
        return w;
    }

    /** The graft of this system that did most to bring a hybrid about. */
    private static String parent(RunPlayer p, Boon hybrid, Patron of) {
        String any = "";
        for (String id : p.build.boons().keySet()) {
            Boon b = Boons.get(id);
            if (b.isDuo() || b.patron != of) continue;
            boolean feeds = java.util.Arrays.asList(hybrid.parts()).contains(id);
            for (Tag t : hybrid.wants()) feeds |= b.gives().contains(t);
            if (feeds) return b.name;
            if (any.isEmpty()) any = b.name;
        }
        return any.isEmpty() ? of.godName : any;
    }

    // ---- earned rewards

    static Choice pending(final RunPlayer p, final RunPlayer.Pending x) {
        boolean boon = x.type.equals("boon") || x.type.equals("greatboon") || x.type.equals("greeting");
        float luck = p.build.stat(Stat.LUCK) + (x.type.equals("greatboon") ? 3 : 0);
        if (x.options == null) {
            x.options = new ArrayList<String>();
            if (boon) {
                List<Boon> l = Boons.offer(p.rand, p.build, x.patron, x.type.equals("greeting") ? 4 : 3, luck, due(p, x.patron, true));
                java.util.Collections.shuffle(l, p.rand);
                for (Boon b : l) if (!b.isDuo()) x.options.add(b.id);
                // There is never more than one, and it stands between the others.
                for (Boon b : l)
                    if (b.isDuo()) {
                        x.options.add(x.options.size() / 2, b.id);
                        p.crossed.add(b.id);
                    }
                shown(p, x.options);
            } else {
                Rarity min = x.type.equals("bossrelic") ? Rarity.EPIC : x.type.equals("relic") ? Rarity.RARE : Rarity.COMMON;
                for (Relic r : relics(p, 3, luck, min)) x.options.add(r.id);
                java.util.Collections.shuffle(x.options, p.rand);
            }
        }
        if (!anythingLeft(p, x, boon)) {
            // Nothing they do not already have: any system may offer instead, and if none has anything left, it is paid in credit.
            if (boon && x.patron == null) return null;
            x.type = "greatboon";
            x.patron = null;
            x.options = null;
            return pending(p, x);
        }
        final Choice c;
        Boon hybrid = null;
        if (boon) for (String id : x.options) if (Boons.get(id) != null && Boons.get(id).isDuo() && Boons.eligible(Boons.get(id), p.build)) hybrid = Boons.get(id);
        if (hybrid != null) c = new Choice("Something has crossed", parent(p, hybrid, hybrid.patron) + " and " + parent(p, hybrid, hybrid.patron2) + " have taken to each other", Rarity.DUO.color);
        else if (boon) c = new Choice(x.patron == null ? "Choose a graft" : x.patron.godName + ", " + x.patron.epithet,
                x.patron == null ? City.cuttings(p.run.floor()) : "\"" + x.patron.quote + "\"", x.patron == null ? LEAF : x.patron.color);
        else c = new Choice(x.type.equals("heirloom") ? "Heirloom Variety" : "Lost Property", x.type.equals("heirloom") ? "Take one down with you" : "Take one. Nobody is coming back for it.", RewardType.RELIC.color);
        c.shut = "Later";
        for (final String id : x.options) {
            if (boon) {
                Boon b = Boons.get(id);
                if (b == null || !Boons.eligible(b, p.build)) continue;
                boonCard(c, p, b, new Runnable() {
                    @Override
                    public void run() {
                        p.pending.remove(x);
                        p.gainBoon(id);
                        soon(p);
                    }
                });
            } else {
                Relic r = Relics.get(id);
                if (r == null || p.build.has(id)) continue;
                relicCard(c, p, r, new Runnable() {
                    @Override
                    public void run() {
                        p.pending.remove(x);
                        p.gainRelic(id);
                        soon(p);
                    }
                });
            }
        }
        if (boon)
            c.foot("Other grafts (" + p.rerolls + ")", LEAF, new Runnable() {
                @Override
                public void run() {
                    p.rerolls--;
                    x.options = null;
                    next(p);
                }
            }).enabled(p.rerolls > 0);
        final int pay = boon ? 20 + p.run.floor() * 4 : 40 + p.run.floor() * 6;
        c.foot("Take " + pay + " credit instead", GOLD, new Runnable() {
            @Override
            public void run() {
                p.pending.remove(x);
                p.gold += pay;
                next(p);
            }
        });
        return c;
    }

    private static boolean anythingLeft(RunPlayer p, RunPlayer.Pending x, boolean boon) {
        for (String id : x.options) {
            if (boon ? Boons.get(id) != null && Boons.eligible(Boons.get(id), p.build) : Relics.get(id) != null && !p.build.has(id)) return true;
        }
        return false;
    }

    /** The next one, once the last has been cut off and has had time to fall. */
    private static void soon(final RunPlayer p) {
        p.moreAt = p.run.time + 15;
        p.run.later(15, new Runnable() {
            @Override
            public void run() {
                if (!p.present() || p.choice != null || p.downed) return;
                next(p);
                p.bloom();
            }
        });
    }

    /** Shows the oldest reward still waiting. One that has nothing to offer is paid out on the spot. */
    static void next(RunPlayer p) {
        while (!p.pending.isEmpty()) {
            Choice c = pending(p, p.pending.peek());
            if (c != null) {
                p.open(c);
                return;
            }
            p.pending.poll();
            int pay = 60 + p.run.floor() * 10;
            p.gold += pay;
            RunManager.tell(p.entity(), "There is nothing left you do not already have. " + pay + " credit instead.");
        }
    }

    // ---- the Meter

    static Choice shop(final RunPlayer p, final Room room) {
        Shelf at = p.shelves.get(room.index);
        if (at == null) p.shelves.put(room.index, at = new Shelf());
        final Shelf shelf = at;
        if (shelf.stock == null) {
            List<Stock> stock = shelf.stock = new ArrayList<Stock>();
            float luck = p.build.stat(Stat.LUCK);
            // A relic every other time. Otherwise there is something to feed a weapon.
            List<Relic> found = p.rand.nextBoolean() ? relics(p, 1, luck, Rarity.COMMON) : new ArrayList<Relic>();
            for (Relic r : found) stock.add(new Stock("relic", r.id, null, price(p, 80 + 45 * r.rarity.ordinal())));
            if (found.isEmpty()) stock.add(new Stock("whetstone", null, null, price(p, 40 + 12 * p.build.weapon().level)));
            for (Boon b : Boons.offer(p.rand, p.build, null, 2, luck)) stock.add(new Stock("boon", b.id, null, price(p, 60 + 35 * Math.min(b.rarity.ordinal(), 3))));
            Weapon w = weapon(p, p.run.floor() + 1, luck + .5f);
            stock.add(new Stock("weapon", null, w, price(p, 60 + 35 * w.rarity.ordinal())));
            int dear = p.run.pacts[Pact.USURY.ordinal()];
            for (int i = 0; i < dear; i++) stock.remove(p.rand.nextInt(stock.size()));
            if (dear == 0 && shelf.juice == null) shelf.juice = new Stock("heal", null, null, price(p, 35 + p.run.floor() * 4));
            if (shelf.juice != null) stock.add(shelf.juice);
        }
        Choice c = new Choice(RoomType.SHOP.label, "You have " + p.gold + " credit", RoomType.SHOP.color);
        c.shut = "Done";
        for (final Stock s : shelf.stock) {
            // Feeding what is in the hand does not leave what is on the shelf behind.
            if (s.weapon != null) s.weapon.level = Math.max(s.weapon.level, s.sold ? 0 : p.build.weapon().level);
            Runnable buy = new Runnable() {
                @Override
                public void run() {
                    if (s.sold || p.gold < s.price) return;
                    p.gold -= s.price;
                    s.sold = true;
                    if (s.kind.equals("relic")) p.gainRelic(s.id);
                    else if (s.kind.equals("boon")) p.gainBoon(s.id);
                    else if (s.kind.equals("weapon")) p.setWeapon(s.weapon);
                    else if (s.kind.equals("whetstone")) {
                        p.build.weapon().level++;
                        p.setWeapon(p.build.weapon());
                    } else p.healPercent(.4f);
                    Cue.BOUGHT.on(p.entity());
                    p.open(shop(p, room));
                }
            };
            Choice.Card card;
            boolean owned = false;
            if (s.kind.equals("relic")) {
                card = relicCard(c, p, Relics.get(s.id), buy);
                owned = p.build.has(s.id);
            } else if (s.kind.equals("boon")) {
                card = boonCard(c, p, Boons.get(s.id), buy);
                owned = !Boons.eligible(Boons.get(s.id), p.build);
            } else if (s.kind.equals("weapon")) card = weaponCard(c, p, s.weapon, buy);
            else if (s.kind.equals("whetstone")) card = c.card("Plant Food", STEEL, buy).icon("choice/feed").line("One weapon level, for whatever you are holding.");
            else card = c.card("Carton of Juice", HEAL, buy).icon("choice/wine").line("Restore 40% of your health. Best before: yes.");
            if (s.sold && !s.kind.equals("heal") && !s.kind.equals("whetstone")) card.taken();
            if (s.sold || owned) card.cost(s.sold ? "Sold" : "Owned", false);
            else card.cost(s.price + PRICE, p.gold >= s.price);
        }
        final int feed = price(p, 70 + 15 * p.run.floor()), other = price(p, 25 + 10 * p.run.floor()) << Math.min(12, shelf.asked);
        c.card("Feed a Graft", LEAF, new Runnable() {
            @Override
            public void run() {
                p.open(feed(p, room, shelf, feed, 0));
            }
        }).icon("choice/listen").line("Raise one graft by a level. You choose which.").cost(shelf.fed ? "Fed" : feed + PRICE, !shelf.fed && p.gold >= feed).enabled(!hungry(p).isEmpty());
        c.foot("Other stock", GOLD, new Runnable() {
            @Override
            public void run() {
                if (p.gold < other) return;
                p.gold -= other;
                shelf.asked++;
                shelf.stock = null;
                p.run.world().playSoundAtEntity(p.entity(), "random.orb", .5f, .8f);
                p.open(shop(p, room));
            }
        }).line("Everything on the shelves is changed for something else. Asking again costs twice as much.").cost(other + PRICE, p.gold >= other);
        return c;
    }

    /** Grafts that have a level left in them, oldest first. */
    private static List<String> hungry(RunPlayer p) {
        List<String> up = new ArrayList<String>();
        for (String id : p.build.boons().keySet()) if (p.build.level(id) < Boons.get(id).maxLevel) up.add(id);
        return up;
    }

    private static Choice feed(final RunPlayer p, final Room room, final Shelf shelf, final int price, final int from) {
        final int page = 6;
        final List<String> up = hungry(p);
        Choice c = new Choice("Feed a Graft", "Whichever you point at", LEAF);
        for (final String id : up.subList(from, Math.min(up.size(), from + page)))
            boonCard(c, p, Boons.get(id), new Runnable() {
                @Override
                public void run() {
                    if (shelf.fed || p.gold < price) return;
                    p.gold -= price;
                    shelf.fed = true;
                    p.gainBoon(id);
                    p.run.world().playSoundAtEntity(p.entity(), "random.levelup", .5f, 1.6f);
                    p.open(shop(p, room));
                }
            });
        if (up.size() > page)
            c.foot("The others", LEAF, new Runnable() {
                @Override
                public void run() {
                    p.open(feed(p, room, shelf, price, from + page < up.size() ? from + page : 0));
                }
            });
        c.foot("Back", PLAIN, new Runnable() {
            @Override
            public void run() {
                p.open(shop(p, room));
            }
        });
        return c;
    }

    private static int price(RunPlayer p, float base) {
        return Math.round(base * (p.build.has("merchants_seal") ? .7f : 1));
    }

    // ---- the drinking fountain

    static Choice rest(final RunPlayer p, final Room room) {
        Choice c = new Choice("Drinking Fountain", City.say(p.run.floor(), p.name, "One thing each. Other people are thirsty.", "One thing each. We are thirsty too."), RoomType.REST.color);
        boolean dry = p.run.pacts[Pact.AUSTERITY.ordinal()] > 0;
        c.card("Drink", HEAL, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.healPercent(Scaling.fountainHeal(p.run.floor()));
            }
        }).icon("choice/wash").line(dry ? "Not a drop. Somebody complained." : "Restore " + Math.round(100 * Scaling.fountainHeal(p.run.floor())) + "% of your health.").enabled(!dry);

        final List<String> up = hungry(p);
        c.card("Water a Graft", LEAF, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                String id = up.get(p.rand.nextInt(up.size()));
                p.gainBoon(id);
                p.run.title(p, Boons.get(id).name, "Level " + p.build.level(id), Boons.get(id).rarity.color);
            }
        }).icon("choice/listen").line("Raise one of your grafts, chosen at random, by a level.").enabled(!up.isEmpty());

        c.card("Soak Your Feet", WATER, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.build.addExtra(Stat.MAX_HEALTH, 2);
                p.build.addExtra(Stat.DAMAGE, .06f);
                p.changed();
            }
        }).icon("choice/kneel").line("+6% damage and +2 max health for the rest of the shift.");
        return c;
    }

    // ---- the repair stand

    static Choice forge(final RunPlayer p, final Room room) {
        final Weapon w = p.build.weapon();
        // One level is on the house, and one more can be paid for. The room's own number stands for the first, its complement for the second.
        final int paid = ~room.index;
        final boolean free = !p.claimed.contains(room.index), full = p.claimed.contains(paid);
        final int temper = free ? 0 : price(p, 35 + 20 * w.level), reforge = price(p, 40), ascend = price(p, 80 + 60 * w.rarity.ordinal());
        final Rarity next = Rarity.values()[Math.min(Rarity.LEGENDARY.ordinal(), w.rarity.ordinal() + 1)];
        Choice c = new Choice("The Repair Stand", w.fullName() + "  -  " + p.gold + " credit", STEEL);
        c.shut = "Done";
        c.card("Let It Lick", STEEL, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(free ? room.index : paid);
                p.gold -= temper;
                w.level++;
                forged(p, room, w);
            }
        }).tag("One level up").icon("choice/harden").line(full ? "It is full." : better(w, 1, w.rarity) + " damage.").cost(full ? "" : free ? "Free once" : temper + PRICE, !full && p.gold >= temper);
        c.card("Let It Chew", LEAF, new Runnable() {
            @Override
            public void run() {
                p.gold -= reforge;
                w.affixes.clear();
                Affix.fill(p.rand, w);
                forged(p, room, w);
            }
        }).tag("Different properties").icon("choice/melt").line(w.affixes.isEmpty() ? "It has no properties to lose." : "Trade " + properties(w) + " for others.").cost(reforge + PRICE, p.gold >= reforge).enabled(!w.affixes.isEmpty());
        c.card("Let It Swallow", Rarity.LEGENDARY.color, new Runnable() {
            @Override
            public void run() {
                p.gold -= ascend;
                w.rarity = Rarity.values()[w.rarity.ordinal() + 1];
                Affix.fill(p.rand, w);
                forged(p, room, w);
            }
        }).tag("One rarity up").icon("choice/recast").line(w.rarity == Rarity.LEGENDARY ? "It cannot be made any better." : w.rarity.label + ">" + next.label + ": " + better(w, 0, next) + " damage, and another property.").cost(ascend + PRICE, p.gold >= ascend).enabled(w.rarity.ordinal() < Rarity.LEGENDARY.ordinal());
        return c;
    }

    private static String better(Weapon w, int levels, Rarity r) {
        return Stat.trim(w.damage()) + ">" + Stat.trim(new Weapon(w.type, r, w.level + levels).damage());
    }

    private static String properties(Weapon w) {
        StringBuilder b = new StringBuilder();
        for (Affix a : w.affixes) b.append(b.length() == 0 ? "" : ", ").append(a.acts() ? a.describe().toLowerCase().charAt(0) + a.describe().substring(1) : a.describe());
        return b.toString();
    }

    private static void forged(RunPlayer p, Room room, Weapon w) {
        p.setWeapon(w);
        Cue.FORGED.on(p.entity());
        p.open(forge(p, room));
    }

    // ---- lockers

    static Choice cache(final RunPlayer p, final Room room) {
        boolean secret = room.type == RoomType.SECRET;
        Choice c = new Choice(secret ? "The Staff Room" : RoomType.TREASURE.label, secret ? City.say(p.run.floor(), p.name, "Take one thing, before somebody minds", "Take one. You work here now, %s.") : "Take one", secret ? RoomType.SECRET.color : RoomType.TREASURE.color);
        List<Relic> relics = secret || room.relic ? relics(p, 2, p.build.stat(Stat.LUCK), secret ? Rarity.EPIC : Rarity.RARE) : new ArrayList<Relic>();
        for (final Relic r : relics)
            relicCard(c, p, r, new Runnable() {
                @Override
                public void run() {
                    p.claimed.add(room.index);
                    p.gainRelic(r.id);
                }
            });
        if (relics.isEmpty()) {
            final int purse = 80 + p.run.floor() * 12;
            c.card("Loose Change", GOLD, new Runnable() {
                @Override
                public void run() {
                    p.claimed.add(room.index);
                    p.gold += purse;
                }
            }).icon("choice/change").line("Gain " + purse + " credit. Found down the back of somebody.");
            final List<String> up = hungry(p);
            if (!up.isEmpty()) {
                java.util.Collections.sort(up);
                // The same one however often the door is opened.
                final String id = up.get(new java.util.Random(room.decorSeed).nextInt(up.size()));
                c.card("Grow Lamp", Boons.get(id).rarity.color, new Runnable() {
                    @Override
                    public void run() {
                        p.claimed.add(room.index);
                        p.gainBoon(id);
                    }
                }).icon("choice/lamp").line("Raise " + Boons.get(id).name + " to level " + (p.build.level(id) + 1) + ".");
            }
        }
        final Weapon w = weapon(p, p.run.floor() + (secret ? 5 : 2), p.build.stat(Stat.LUCK) + 1);
        weaponCard(c, p, w, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.setWeapon(w);
            }
        });
        return c;
    }

    // ---- the way down

    static Choice portal(final RunPlayer p) {
        final Run run = p.run;
        boolean won = run.floor() == Scaling.STORY_FLOORS - 1;
        int keep = Run.seeds(run.roomsCleared, run.elites, run.bosses, run.heat(), run.victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.EXTRACTED);
        int die = Run.seeds(run.roomsCleared, run.elites, run.bosses, run.heat(), Scaling.Outcome.DEATH);
        Choice c = new Choice(won ? "There are more stairs" : "The stairs go on", run.everyone().size() > 1 ? "You decide for the whole party" : "Down, or home?", RoomType.EXIT.color);
        c.card(won ? "Keep Going" : "Go Down", DANGER, new Runnable() {
            @Override
            public void run() {
                run.descend();
            }
        }).icon("choice/descend").line(won ? "The city has grown some more floors. You have already won, whatever happens down there."
                : "Go deeper. Die there, and only 60% of your seeds come back up (" + die + " so far).");
        c.card(run.victorious ? "Go Home" : "Clock Off", 0x5FD66B, new Runnable() {
            @Override
            public void run() {
                run.end(run.victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.EXTRACTED, 20);
            }
        }).icon("choice/climb").line("Leave now with " + keep + " seeds.");
        return c;
    }

    // ---- help points

    static Choice mystery(final RunPlayer p, final Room room) {
        final Run run = p.run;
        final int f = run.floor();
        switch (room.event) {
            case 0: {
                Choice c = new Choice("Donation Point", City.say(f, p.name, "Give what you can. Every part helps.", "Give what you can, %s. We have already weighed you."), DANGER);
                once(c, p, room, "A Little off the Top", DANGER, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.MAX_HEALTH, -4);
                        p.changed();
                        reward(p, "relic");
                    }
                }).icon("choice/vigour").line("Lose 4 max health for good. Gain a piece of lost property.");
                once(c, p, room, "A Pint or So", HEAL, new Runnable() {
                    @Override
                    public void run() {
                        bleed(p, .3f);
                        reward(p, "boon");
                    }
                }).icon("choice/blood").line("Lose 30% of your health. Gain a graft.");
                return c;
            }
            case 1: {
                Choice c = new Choice("Raffle", City.say(f, p.name, "Every ticket wins something. Some of them win you.", "You have already been entered, %s."), GOLD);
                wager(c, p, room, 40);
                wager(c, p, room, Math.max(40, p.gold));
                return c;
            }
            case 2: {
                Choice c = new Choice("Unclaimed Parcel", City.say(f, p.name, "It has been asking after you.", "It is addressed to you, %s. The writing is yours."), 0xE8C48C);
                once(c, p, room, "Open It", 0xE8C48C, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.ARMOR, -.08f);
                        p.changed();
                        reward(p, "bossrelic");
                    }
                }).icon("choice/coffin").line("Gain a piece of lost property, epic or better. Lose 8% armor for the rest of the shift.");
                return c;
            }
            case 3: {
                Choice c = new Choice("The Last Shift", City.say(f, p.name, "They got this far. They have leaves now.", "They got this far. One of them is still saying your name."), PLAIN);
                once(c, p, room, "Take Their Tool", STEEL, new Runnable() {
                    @Override
                    public void run() {
                        final Weapon w = weapon(p, run.floor() + 4, 1.5f);
                        Choice d = new Choice("The Last Shift", "They had better ones back then", w.rarity.color);
                        weaponCard(d, p, w, new Runnable() {
                            @Override
                            public void run() {
                                p.setWeapon(w);
                            }
                        });
                        d.foot("Leave it with them", PLAIN, NOTHING);
                        p.open(d);
                    }
                }).icon("choice/take").line("See what they carried.");
                once(c, p, room, "Plant Them Properly", LEAF, new Runnable() {
                    @Override
                    public void run() {
                        p.healPercent(.35f);
                        p.ult = 100;
                    }
                }).icon("choice/bury").line("Restore 35% of your health and fill your ultimate.");
                return c;
            }
            case 4: {
                Choice c = new Choice("Exchange Counter", City.say(f, p.name, "Returns accepted. No receipt, no anaesthetic.", "We would like some of it back, %s."), 0xC4935A);
                final List<String> have = new ArrayList<String>(p.build.boons().keySet());
                once(c, p, room, "Hand One Over", 0xC4935A, new Runnable() {
                    @Override
                    public void run() {
                        String lost = have.get(p.rand.nextInt(have.size()));
                        p.build.setBoon(lost, 0);
                        p.changed();
                        run.title(p, Boons.get(lost).name + " is gone", "", 0xC4935A);
                        reward(p, "greatboon");
                    }
                }).icon("choice/trade").line("Lose one graft at random. Choose a new one with far better odds of rarity.").enabled(!have.isEmpty());
                return c;
            }
            case 5: {
                Choice c = new Choice("Please Hold", City.say(f, p.name, "Three departments are free to take your call.", "Three departments have been trying to reach you, %s."), LIGHT);
                List<Patron> all = new ArrayList<Patron>(java.util.Arrays.asList(Patron.values()));
                // The same three however often it is picked up.
                java.util.Collections.shuffle(all, new java.util.Random(room.decorSeed + p.build.cls.ordinal()));
                for (final Patron x : all.subList(0, 3))
                    once(c, p, room, x.godName, x.color, new Runnable() {
                        @Override
                        public void run() {
                            p.pending.addFirst(new RunPlayer.Pending("boon", x));
                            next(p);
                        }
                    }).patron(x, null).tag(x.epithet).line(x.trade);
                return c;
            }
            case 6: {
                Choice c = new Choice("The Wishing Pool", City.say(f, p.name, "There is credit at the bottom, and a lid at the top.", "Everybody who reached in is still reaching."), WATER);
                once(c, p, room, "Reach In", GOLD, new Runnable() {
                    @Override
                    public void run() {
                        bleed(p, .25f);
                        run.gold(p, 90 + run.floor() * 10);
                    }
                }).icon("choice/dive").line("Lose 25% of your health. Gain about " + (90 + run.floor() * 10) + " credit.");
                once(c, p, room, "Make a Wish", WATER, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.COOLDOWN, .1f);
                        p.changed();
                    }
                }).icon("choice/leave").line("Skills recover 10% faster for the rest of the shift.");
                return c;
            }
            default: {
                Choice c = new Choice("Outdoor Gym", City.say(f, p.name, "The machines are pleased to see anybody.", "The machines have kept you a place, %s. It is still warm."), LEAF);
                training(c, p, room, "Treadmill", "footwork", Stat.MOVE_SPEED, .06f);
                training(c, p, room, "Eye Test", "precision", Stat.CRIT_CHANCE, .06f);
                training(c, p, room, "Rowing Machine", "endurance", Stat.MAX_HEALTH, 5);
                return c;
            }
        }
    }

    private static final Runnable NOTHING = new Runnable() {
        @Override
        public void run() {}
    };

    private static Choice.Card once(Choice c, final RunPlayer p, final Room room, String title, int color, final Runnable r) {
        return c.card(title, color, new Runnable() {
            @Override
            public void run() {
                if (p.claimed.add(room.index)) r.run();
            }
        });
    }

    private static void training(Choice c, final RunPlayer p, Room room, String name, String picture, final Stat s, final float v) {
        once(c, p, room, name, LEAF, new Runnable() {
            @Override
            public void run() {
                p.build.addExtra(s, v);
                p.changed();
            }
        }).icon("choice/" + picture).line(s.format(v) + " for the rest of the shift.");
    }

    private static void wager(Choice c, final RunPlayer p, Room room, final int stake) {
        once(c, p, room, "Put In " + stake, GOLD, new Runnable() {
            @Override
            public void run() {
                p.gold -= stake;
                boolean win = p.rand.nextFloat() < .5f + Math.min(.15f, p.build.stat(Stat.LUCK) * .1f);
                if (win) p.gold += stake * 2 + stake / 2;
                p.run.title(p, win ? "You have won" : "Not this time", win ? "+" + (stake + stake / 2) + " credit" : "Thank you for your contribution.", win ? GOLD : DANGER);
            }
        }).icon("choice/bet").line("Even odds, or a little better with luck. Win back two and a half times your stake.").cost(stake + PRICE, p.gold >= stake);
    }

    private static void reward(RunPlayer p, String type) {
        p.pending.addFirst(new RunPlayer.Pending(type, null));
        next(p);
    }

    private static void bleed(RunPlayer p, float f) {
        p.entity().setHealth(Math.max(1, p.entity().getHealth() - p.entity().getMaxHealth() * f));
    }
}
