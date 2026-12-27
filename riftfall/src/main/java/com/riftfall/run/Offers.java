package com.riftfall.run;

import com.riftfall.core.Affix;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.MetaUpgrade;
import com.riftfall.core.Pact;
import com.riftfall.core.Patron;
import com.riftfall.core.Rarity;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.core.Stat;
import com.riftfall.core.Synergy;
import com.riftfall.core.Tag;
import com.riftfall.core.Weapon;
import com.riftfall.item.ItemRiftWeapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Builds every choice a player can be offered. */
final class Offers {
    private static final int GOLD = 0xFFD84A, HEAL = 0xFF5A6E, STEEL = 0xB0B0B0, PLAIN = 0xD8D8D8;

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

    private Offers() {}

    // ---- cards

    private static Choice.Card boonCard(Choice c, RunPlayer p, Boon b, Runnable r) {
        int lvl = p.build.level(b.id);
        String who = b.isDuo() ? b.patron.godName + " & " + b.patron2.godName : b.patron.godName;
        Choice.Card x = c.card(b.name, b.rarity.color, r)
                .tag((lvl > 0 ? "Level " + (lvl + 1) + ", " : b.isDuo() ? "" : b.rarity.label + ", ") + (b.isDuo() ? "Chord, " + who : who))
                .icon("boon/" + b.id)
                .patron(b.patron, b.patron2)
                .level(lvl + 1, b.maxLevel)
                .line(b.describeUpgrade(lvl));
        Boon chord = Synergy.opens(p.build, b);
        if (chord != null) x.opens = chord.id;
        return fits(x, p, b.id, b.gives(), b.wants());
    }

    private static Choice.Card relicCard(Choice c, RunPlayer p, Relic r, Runnable a) {
        return fits(c.card(r.name, r.rarity.color, a).tag(r.rarity.label + " relic").icon("relic/" + r.id).line(r.text), p, r.id, r.gives(), r.wants());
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
        // Side by side only for the same weapon: 3 a hit from the rod is worth as much as 20 from the maul.
        String damage = w.type == now.type ? Stat.trim(now.damage()) + (w.damage() < now.damage() ? "<" : ">") + Stat.trim(w.damage()) + " damage"
                : Stat.trim(w.damage()) + " damage, " + w.type.tempo().toLowerCase();
        Choice.Card x = c.card(w.fullName(), w.rarity.color, a).tag(w.rarity.label + " weapon").icon(ItemRiftWeapon.stack(w)).line(damage).line(w.type.trait);
        for (Affix f : w.affixes) x.line(f.stat.format(f.amount));
        return x;
    }

    // ---- earned rewards

    static Choice pending(final RunPlayer p, final RunPlayer.Pending x) {
        boolean boon = x.type.equals("boon") || x.type.equals("greatboon");
        float luck = p.build.stat(Stat.LUCK) + (x.type.equals("greatboon") ? 3 : 0);
        if (x.options == null) {
            x.options = new ArrayList<String>();
            if (boon) for (Boon b : Boons.offer(p.rand, p.build, x.patron, 3, luck)) x.options.add(b.id);
            else {
                Rarity min = x.type.equals("bossrelic") ? Rarity.EPIC : x.type.equals("relic") ? Rarity.RARE : Rarity.COMMON;
                for (Relic r : Relics.offer(p.rand, p.build, 3, luck, min)) x.options.add(r.id);
            }
        }
        if (!anythingLeft(p, x, boon)) {
            // Nothing they do not already have: the bells answer instead, and if they are all rung out, it is paid in gold.
            if (boon && x.patron == null) return null;
            x.type = "greatboon";
            x.patron = null;
            x.options = null;
            return pending(p, x);
        }
        final Choice c;
        if (boon) c = new Choice(x.patron == null ? "All six are listening" : x.patron.godName + ", " + x.patron.epithet,
                x.patron == null ? "Ring one" : "\"" + x.patron.quote + "\"", x.patron == null ? 0xF0CF8A : x.patron.color);
        else c = new Choice(x.type.equals("heirloom") ? "Heirloom" : "Left Behind", "Take one", Rarity.LEGENDARY.color);

        for (final String id : x.options) {
            if (boon) {
                Boon b = Boons.get(id);
                if (b == null || !Boons.eligible(b, p.build)) continue;
                boonCard(c, p, b, new Runnable() {
                    @Override
                    public void run() {
                        p.pending.remove(x);
                        p.gainBoon(id);
                        next(p);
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
                        next(p);
                    }
                });
            }
        }
        if (p.build.meta(MetaUpgrade.REROLL) > 0 && boon)
            c.foot("Reroll (" + p.rerolls + ")", 0x9CCBD9, new Runnable() {
                @Override
                public void run() {
                    p.rerolls--;
                    x.options = null;
                    next(p);
                }
            }).enabled(p.rerolls > 0);
        final int pay = boon ? 20 + p.run.floor() * 4 : 40 + p.run.floor() * 6;
        c.foot("Take " + pay + " gold instead", GOLD, new Runnable() {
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
            RunManager.tell(p.entity(), "You have it all already. " + pay + " gold instead.");
        }
    }

    // ---- merchant

    static Choice shop(final RunPlayer p, final Room room) {
        List<Stock> stock = p.stock.get(room.index);
        if (stock == null) {
            stock = new ArrayList<Stock>();
            float luck = p.build.stat(Stat.LUCK);
            // A relic every other time. Otherwise there is a stone to sharpen things on.
            List<Relic> found = p.rand.nextBoolean() ? Relics.offer(p.rand, p.build, 1, luck, Rarity.COMMON) : new ArrayList<Relic>();
            for (Relic r : found) stock.add(new Stock("relic", r.id, null, price(p, 80 + 45 * r.rarity.ordinal())));
            if (found.isEmpty()) stock.add(new Stock("whetstone", null, null, price(p, 40 + 12 * p.build.weapon().level)));
            for (Boon b : Boons.offer(p.rand, p.build, null, 2, luck)) stock.add(new Stock("boon", b.id, null, price(p, 60 + 35 * Math.min(b.rarity.ordinal(), 3))));
            Weapon w = Weapon.drop(p.rand, p.run.floor() + 1, luck + .5f);
            stock.add(new Stock("weapon", null, w, price(p, 60 + 35 * w.rarity.ordinal() + 8 * w.level)));
            stock.add(new Stock("heal", null, null, price(p, 35 + p.run.floor() * 4)));
            p.stock.put(room.index, stock);
        }
        Choice c = new Choice("The Tallyman", "You have " + p.gold + " gold", RoomType.SHOP.color);
        for (final Stock s : stock) {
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
                    p.run.world().playSoundAtEntity(p.entity(), "random.levelup", .5f, 1.6f);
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
            else if (s.kind.equals("whetstone")) card = c.card("Sexton's Whetstone", STEEL, buy).icon("choice/harden").line("One weapon level, for whatever you are holding.");
            else card = c.card("Communion Wine", HEAL, buy).icon("choice/wine").line("Restore 40% of your health. Technically stolen.");
            if (s.sold || owned) card.cost(s.sold ? "Sold" : "Owned", false);
            else card.cost(s.price + " gold", p.gold >= s.price);
        }
        return c;
    }

    private static int price(RunPlayer p, float base) {
        float f = base * (1 + .35f * p.run.pacts[Pact.USURY.ordinal()]) * (p.build.has("merchants_seal") ? .7f : 1);
        return Math.round(f);
    }

    // ---- sanctuary

    static Choice rest(final RunPlayer p, final Room room) {
        Choice c = new Choice("The Font", "You may do one thing here", RoomType.REST.color);
        c.card("Wash", HEAL, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.healPercent(.45f);
            }
        }).icon("choice/wash").line("Restore 45% of your health.");

        final List<String> up = new ArrayList<String>();
        for (String id : p.build.boons().keySet()) if (p.build.level(id) < Boons.get(id).maxLevel) up.add(id);
        c.card("Listen", 0xF0CF8A, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                String id = up.get(p.rand.nextInt(up.size()));
                p.gainBoon(id);
                p.run.title(p, Boons.get(id).name, "Level " + p.build.level(id), Boons.get(id).rarity.color);
            }
        }).icon("choice/listen").line("Raise one of your boons, chosen at random, by a level.").enabled(!up.isEmpty());

        c.card("Kneel", 0x7FC4B0, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.build.addExtra(Stat.MAX_HEALTH, 2);
                p.build.addExtra(Stat.DAMAGE, .06f);
                p.changed();
            }
        }).icon("choice/kneel").line("+6% damage and +2 max health for the rest of the run.");
        return c;
    }

    // ---- forge

    static Choice forge(final RunPlayer p, final Room room) {
        final Weapon w = p.build.weapon();
        final boolean free = !p.claimed.contains(room.index);
        final int temper = free ? 0 : price(p, 35 + 15 * w.level), reforge = price(p, 40), ascend = price(p, 80 + 60 * w.rarity.ordinal());
        final Rarity next = Rarity.values()[Math.min(Rarity.LEGENDARY.ordinal(), w.rarity.ordinal() + 1)];
        Choice c = new Choice("The Crucible", w.fullName() + "  -  " + p.gold + " gold", STEEL);
        c.card("Harden", STEEL, new Runnable() {
            @Override
            public void run() {
                p.claimed.add(room.index);
                p.gold -= temper;
                w.level++;
                forged(p, room, w);
            }
        }).icon("choice/harden").line(better(w, 1, w.rarity) + " damage. One weapon level.").cost(free ? "Free once" : temper + " gold", p.gold >= temper);
        c.card("Melt Down", 0x7FC4B0, new Runnable() {
            @Override
            public void run() {
                p.gold -= reforge;
                w.affixes = Affix.roll(p.rand, Weapon.affixCount(w.rarity));
                forged(p, room, w);
            }
        }).icon("choice/melt").line(w.affixes.isEmpty() ? "It has no properties to lose." : "Trade " + properties(w) + " for others.").cost(reforge + " gold", p.gold >= reforge).enabled(!w.affixes.isEmpty());
        c.card("Recast", Rarity.LEGENDARY.color, new Runnable() {
            @Override
            public void run() {
                p.gold -= ascend;
                w.rarity = Rarity.values()[w.rarity.ordinal() + 1];
                for (Affix a : Affix.roll(p.rand, Affix.values().length))
                    if (w.affixes.size() < Weapon.affixCount(w.rarity) && !w.affixes.contains(a)) w.affixes.add(a);
                forged(p, room, w);
            }
        }).icon("choice/recast").line(w.rarity == Rarity.LEGENDARY ? "It cannot be made any better." : w.rarity.label + ">" + next.label + ": " + better(w, 0, next) + " damage, and another property.").cost(ascend + " gold", p.gold >= ascend).enabled(w.rarity.ordinal() < Rarity.LEGENDARY.ordinal());
        return c;
    }

    private static String better(Weapon w, int levels, Rarity r) {
        return Stat.trim(w.damage()) + ">" + Stat.trim(new Weapon(w.type, r, w.level + levels).damage());
    }

    private static String properties(Weapon w) {
        StringBuilder b = new StringBuilder();
        for (Affix a : w.affixes) b.append(b.length() == 0 ? "" : ", ").append(a.stat.format(a.amount));
        return b.toString();
    }

    private static void forged(RunPlayer p, Room room, Weapon w) {
        p.setWeapon(w);
        p.run.world().playSoundAtEntity(p.entity(), "random.anvil_use", .7f, 1.1f);
        p.open(forge(p, room));
    }

    // ---- caches

    static Choice cache(final RunPlayer p, final Room room) {
        boolean secret = room.type == RoomType.SECRET;
        Choice c = new Choice(secret ? "Walled Up, With Reason" : "The Offertory", "Take one", secret ? RoomType.SECRET.color : RoomType.TREASURE.color);
        List<Relic> relics = secret || room.relic ? Relics.offer(p.rand, p.build, 2, p.build.stat(Stat.LUCK), secret ? Rarity.EPIC : Rarity.RARE) : new ArrayList<Relic>();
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
            c.card("The Plate", GOLD, new Runnable() {
                @Override
                public void run() {
                    p.claimed.add(room.index);
                    p.gold += purse;
                }
            }).icon("choice/dive").line("Gain " + purse + " gold. Nobody has counted it lately.");
            final List<String> up = new ArrayList<String>();
            for (String id : p.build.boons().keySet()) if (p.build.level(id) < Boons.get(id).maxLevel) up.add(id);
            if (!up.isEmpty()) {
                java.util.Collections.sort(up);
                // The same one however often the lid is opened.
                final String id = up.get(new java.util.Random(room.decorSeed).nextInt(up.size()));
                c.card("Votive Candle", Boons.get(id).rarity.color, new Runnable() {
                    @Override
                    public void run() {
                        p.claimed.add(room.index);
                        p.gainBoon(id);
                    }
                }).icon("choice/listen").line("Raise " + Boons.get(id).name + " to level " + (p.build.level(id) + 1) + ".");
            }
        }
        final Weapon w = Weapon.drop(p.rand, p.run.floor() + (secret ? 5 : 2), p.build.stat(Stat.LUCK) + 1);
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
        int keep = Scaling.shards(run.roomsCleared, run.elites, run.bosses, run.heat(), run.victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.EXTRACTED);
        int die = Scaling.shards(run.roomsCleared, run.elites, run.bosses, run.heat(), Scaling.Outcome.DEATH);
        Choice c = new Choice(won ? "The last piece" : "The rope is still there", "This decides for the whole party", 0xC4935A);
        c.card(won ? "Keep Going" : "Climb Down", 0xE0304A, new Runnable() {
            @Override
            public void run() {
                run.descend();
            }
        }).icon("choice/descend").line(won ? "The hole goes on. You have already won, whatever happens down there."
                : "Go deeper. Die there, and only 60% of your bronze comes back up (" + die + " so far).");
        c.card(run.victorious ? "Bring It Home" : "Climb Out", 0x5FD66B, new Runnable() {
            @Override
            public void run() {
                run.end(run.victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.EXTRACTED, 20);
            }
        }).icon("choice/climb").line("Leave now with " + keep + " bronze.");
        return c;
    }

    // ---- mysteries

    static Choice mystery(final RunPlayer p, final Room room) {
        final Run run = p.run;
        switch (room.variant) {
            case 0: {
                Choice c = new Choice("The Poor Box", "It wants what you can spare.", 0xE0304A);
                once(c, p, room, "Give your vigour", 0xE0304A, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.MAX_HEALTH, -4);
                        p.changed();
                        reward(p, "relic");
                    }
                }).icon("choice/vigour").line("Lose 4 max health for good. Gain a relic.");
                once(c, p, room, "Give your blood", HEAL, new Runnable() {
                    @Override
                    public void run() {
                        bleed(p, .3f);
                        reward(p, "boon");
                    }
                }).icon("choice/blood").line("Lose 30% of your health. Gain a boon.");
                return c;
            }
            case 1: {
                Choice c = new Choice("Dicing Monks", "\"Even odds. Well. Even enough.\"", GOLD);
                wager(c, p, room, 40);
                wager(c, p, room, Math.max(40, p.gold));
                return c;
            }
            case 2: {
                Choice c = new Choice("A Nailed Coffin", "The nails were hammered in from the inside.", 0x8A7BB0);
                once(c, p, room, "Open it", 0x8A7BB0, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.ARMOR, -.08f);
                        p.changed();
                        reward(p, "bossrelic");
                    }
                }).icon("choice/coffin").line("Gain an epic or better relic. Lose 8% armor for the rest of the run.");
                return c;
            }
            case 3: {
                Choice c = new Choice("Last Year's Party", "Somebody from the parish. They got this far.", PLAIN);
                once(c, p, room, "Take their weapon", STEEL, new Runnable() {
                    @Override
                    public void run() {
                        final Weapon w = Weapon.drop(p.rand, run.floor() + 4, 1.5f);
                        Choice d = new Choice("Last Year's Party", "Better than what they gave you.", w.rarity.color);
                        weaponCard(d, p, w, new Runnable() {
                            @Override
                            public void run() {
                                p.setWeapon(w);
                            }
                        });
                        d.foot("Leave it", PLAIN, NOTHING);
                        p.open(d);
                    }
                }).icon("choice/take").line("See what they carried.");
                once(c, p, room, "Lay them to rest", 0x9CCBD9, new Runnable() {
                    @Override
                    public void run() {
                        p.healPercent(.35f);
                        p.ult = 100;
                    }
                }).icon("choice/bury").line("Restore 35% of your health and fill your ultimate.");
                return c;
            }
            case 4: {
                Choice c = new Choice("The Black Font", "Your reflection is better at this than you are.", 0xC4935A);
                final List<String> have = new ArrayList<String>(p.build.boons().keySet());
                once(c, p, room, "Trade places", 0xC4935A, new Runnable() {
                    @Override
                    public void run() {
                        String lost = have.get(p.rand.nextInt(have.size()));
                        p.build.setBoon(lost, 0);
                        p.changed();
                        run.title(p, Boons.get(lost).name + " is gone", "", 0xC4935A);
                        reward(p, "greatboon");
                    }
                }).icon("choice/trade").line("Lose one boon at random. Choose a new one with far better odds of rarity.").enabled(!have.isEmpty());
                return c;
            }
            case 5: {
                Choice c = new Choice("Three Ropes", "Pull one. Only one.", 0xF0CF8A);
                List<Patron> all = new ArrayList<Patron>(java.util.Arrays.asList(Patron.values()));
                java.util.Collections.shuffle(all, p.rand);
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
                Choice c = new Choice("The Flooded Vault", "Coins on the bottom. It is colder than it looks.", 0x8A7BB0);
                once(c, p, room, "Dive", GOLD, new Runnable() {
                    @Override
                    public void run() {
                        bleed(p, .25f);
                        run.gold(p, 90 + run.floor() * 10);
                    }
                }).icon("choice/dive").line("Lose 25% of your health. Gain about " + (90 + run.floor() * 10) + " gold.");
                once(c, p, room, "Leave it be", 0x9CCBD9, new Runnable() {
                    @Override
                    public void run() {
                        p.build.addExtra(Stat.COOLDOWN, .1f);
                        p.changed();
                    }
                }).icon("choice/leave").line("Skills recover 10% faster for the rest of the run.");
                return c;
            }
            default: {
                Choice c = new Choice("The Ringing Chamber", "The ropes still hang here. Somebody has been oiling them.", 0xC9A36A);
                training(c, p, room, "Footwork", Stat.MOVE_SPEED, .06f);
                training(c, p, room, "Precision", Stat.CRIT_CHANCE, .06f);
                training(c, p, room, "Endurance", Stat.MAX_HEALTH, 5);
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

    private static void training(Choice c, final RunPlayer p, Room room, String name, final Stat s, final float v) {
        once(c, p, room, name, 0xC9A36A, new Runnable() {
            @Override
            public void run() {
                p.build.addExtra(s, v);
                p.changed();
            }
        }).icon("choice/" + name.toLowerCase(java.util.Locale.ENGLISH)).line(s.format(v) + " for the rest of the run.");
    }

    private static void wager(Choice c, final RunPlayer p, Room room, final int stake) {
        once(c, p, room, "Bet " + stake, GOLD, new Runnable() {
            @Override
            public void run() {
                p.gold -= stake;
                boolean win = p.rand.nextFloat() < .5f + Math.min(.15f, p.build.stat(Stat.LUCK) * .1f);
                if (win) p.gold += stake * 2 + stake / 2;
                p.run.title(p, win ? "Won the toss" : "Lost the toss", win ? "+" + (stake + stake / 2) + " gold" : "\"Better luck next time.\"", win ? GOLD : 0xE0304A);
            }
        }).icon("choice/bet").line("Even odds, or a little better with luck. Win back two and a half times your stake.").cost(stake + " gold", p.gold >= stake);
    }

    private static void reward(RunPlayer p, String type) {
        p.pending.addFirst(new RunPlayer.Pending(type, null));
        next(p);
    }

    private static void bleed(RunPlayer p, float f) {
        p.entity().setHealth(Math.max(1, p.entity().getHealth() - p.entity().getMaxHealth() * f));
    }
}
