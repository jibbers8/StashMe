package com.hoard.rpg.quarrel;

import com.hoard.rpg.Holds;
import com.hoard.rpg.House;
import com.hoard.rpg.story.Facts;

import java.util.ArrayList;
import java.util.List;

/**
 * What the houses want from each other, and how it goes on, a second at a time, whether anybody looks or not. Who has which of the six holdings, who is
 * on the road and why, what each house thinks of us, and what there is to tell. The same beginning and the same seconds come to the same end.
 * <p>
 * Nobody the story needs is ever in it, and when the story has something to say itself the roads are empty.
 */
public final class Quarrel {
    /** Where the players are. */
    public interface Watch {
        /** Blocks from there to the nearest of us; a great many if there is nobody. */
        double far(double x, double z);
    }

    /** How near one of us has to be for it to count as seen; and how far off nobody can tell that somebody was not there a moment ago. */
    public static final double SEEN = 45, UNSEEN = 130;
    /** So many parties at once, at the most, and not counting those who are only walking home. */
    public static final int MOST = 2;
    private static final House[] ALL = {House.CROWN, House.MARROW, House.FENN, House.LEAVINGS, House.GILDED};
    private static final int WORST = -3, BEST = 3, GUARD = 3;

    private long seed;
    public int clock;
    private int next = 75, ids;
    /** Who has each of them, and how many are there. */
    private final House[] has = new House[Hold.values().length];
    private final int[] guard = new int[has.length];
    /** When each last changed hands. */
    private final int[] since = new int[has.length];
    private final int[] regard = new int[ALL.length];
    public final List<Party> parties = new ArrayList<Party>();
    /** The newest last. */
    public final List<News> news = new ArrayList<News>();
    /** What was done last, and how the last meetings went, so that nothing comes three times running. */
    private String lately = "", ways = "";

    public Quarrel(long seed) {
        this.seed = seed;
        for (Hold h : Hold.values()) {
            has[h.ordinal()] = h.first;
            guard[h.ordinal()] = GUARD;
        }
    }

    // ---- what one may ask

    public House has(Hold h) {
        return has[h.ordinal()];
    }

    public int guard(Hold h) {
        return guard[h.ordinal()];
    }

    /** -3 to 3: what they think of us. */
    public int regard(House h) {
        int i = index(h);
        return i < 0 ? 0 : regard[i];
    }

    public Party party(int id) {
        for (Party p : parties) if (p.id == id) return p;
        return null;
    }

    private static int index(House h) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i] == h) return i;
        return -1;
    }

    /** Where a house sends its people out from, and where they bring what they have got. */
    public static String hall(House h) {
        switch (h) {
            case CROWN: return "gate";
            case MARROW: return "kiln";
            case FENN: return "fen";
            case LEAVINGS: return "hollow";
            default: return "light";
        }
    }

    /** Whether the story wants the country to itself. */
    public static boolean hush(Facts f) {
        return f.step("road") >= 0 || f.step("siege") > 0 || f.flag("freed.vesper") && !f.flag("dawn");
    }

    /** Whether anybody of that house is on the road, as the story stands. A house with its own land still shut keeps what it has and stays at home. */
    public static boolean walks(House h, Facts f) {
        switch (h) {
            case CROWN: return true;
            case LEAVINGS: return !Holds.fallen(h, f);
            case MARROW: return f.flag("felled.sorrel");
            case FENN: return f.flag("felled.sorrel") && !Holds.fallen(h, f) && !f.flag("freed.dirge");
            case GILDED: return f.step("siege") < 0 && !Holds.fallen(h, f);
            default: return false;
        }
    }

    /** Whether these two are on one side by now. */
    public static boolean friends(House a, House b, Facts f) {
        if (a == b || f.flag("dawn")) return true;
        boolean paid = f.flag("sorrel.spared") && (a == House.LEAVINGS || b == House.LEAVINGS), runa = f.flag("felled.hald") && (a == House.MARROW || b == House.MARROW);
        return (paid || runa) && (a == House.CROWN || b == House.CROWN);
    }

    /** What something costs at that counter now, that was priced when the roads were quiet: what they make it of comes from somewhere. */
    public int price(String shop, int cost, Facts f) {
        Hold[] from = shop.equals("smith") ? new Hold[]{Hold.TIMBER, Hold.BRIDGE} : shop.equals("chandler") ? new Hold[]{Hold.CROSS, Hold.SALT} : shop.equals("inn") ? new Hold[]{Hold.LANDING, Hold.FALLS} : new Hold[0];
        if (from.length == 0 || f.step("road") >= 0) return cost;
        double k = 1;
        for (Hold h : from) {
            k += friends(has(h), House.CROWN, f) ? -.05 : .08;
            // A cart that never came is felt for a while.
            for (News n : news) if (clock - n.when < 900 && n.hold == h && (n.kind == News.Kind.ROBBED || n.kind == News.Kind.OURS)) k += .04;
        }
        double c = cost * Math.max(.88, Math.min(1.24, k));
        return Math.max(1, (int) Math.round(cost < 30 ? c : Math.round(c / 5) * 5));
    }

    // ---- a second of it

    public void tick(Facts f, Watch w) {
        clock++;
        boolean hush = hush(f);
        for (int i = 0; i < guard.length; i++) if (guard[i] < GUARD && clock % 240 == i && !Holds.fallen(has[i], f)) guard[i]++;
        // Nobody stays cross for ever, and nobody grateful.
        if (clock % 1200 == 0) for (int i = 0; i < regard.length; i++) regard[i] -= Integer.signum(regard[i]);
        double[] at = new double[4];
        for (int i = parties.size() - 1; i >= 0; i--) {
            Party p = parties.get(i);
            p.since++;
            p.track.at(p.at, at);
            double far = w.far(at[0], at[2]);
            if (far < SEEN && !p.is(Party.SEEN)) {
                p.marks |= Party.SEEN;
                next = Math.max(next, clock + 150 + roll(120));
            }
            boolean gone = p.men <= 0 && p.state != Party.State.LEFT || p.state == Party.State.THERE && p.since > 4 || p.state == Party.State.LEFT && p.since > 90 || hush || !walks(p.house, f) && p.state == Party.State.WALK;
            if (gone && far > UNSEEN * (p.state == Party.State.LEFT || p.state == Party.State.THERE ? .5 : 1) && p.held <= 0) {
                parties.remove(i);
                Party o = party(p.with);
                if (o != null && o.with == p.id) o.go(Party.State.WALK, Party.Way.NONE, -1);
                continue;
            }
            if (p.held > 0) {
                p.held--;
                continue;
            }
            if (p.state == Party.State.WALK) walk(p, f);
            else if (p.state == Party.State.MEET) meet(p, f);
            else if (p.state == Party.State.CLAIM) claim(p, f);
        }
        if (!hush) {
            greet(f);
            if (clock >= next) leave(f, w);
        } else next = Math.max(next, clock + 60);
    }

    private void walk(Party p, Facts f) {
        if (p.men <= 0) {
            drop(p);
            return;
        }
        p.at += Party.PACE;
        double end = p.track.far - (p.errand == Party.Errand.CLAIM ? 5 : 0);
        if (p.at < end) return;
        p.at = end;
        if (p.errand == Party.Errand.CLAIM) {
            Hold h = Party.hold(p.to);
            House o = has(h);
            if (o == p.house) p.go(Party.State.THERE, Party.Way.NONE, -1);
            // Between friends it is paid for, or it is not for sale.
            else if (friends(o, p.house, f)) p.go(Party.State.CLAIM, roll(5) < 3 ? Party.Way.BARGAIN : Party.Way.PASS, -1);
            else if (Holds.fallen(o, f) || guard(h) <= 0) p.go(Party.State.CLAIM, Party.Way.PASS, -1);
            else p.go(Party.State.CLAIM, pick(p.turn == 1 ? 55 : 15, p.turn == 1 ? 25 : 60), -1);
            return;
        }
        p.go(Party.State.THERE, Party.Way.NONE, -1);
        if (p.errand == Party.Errand.BRIDE) tell(News.Kind.BRIDE, p.house, House.CROWN == p.house ? House.MARROW : House.CROWN, null, "bride");
        else if (p.errand == Party.Errand.COFFIN) tell(News.Kind.COFFIN, p.house, p.house, Party.hold(p.from), "coffin");
        else if (p.errand == Party.Errand.RAM) tell(News.Kind.RAM, p.house, has(Party.hold(p.from)), Party.hold(p.from), "ram");
    }

    /** The cart stands where it stood when nobody was left with it. */
    private void drop(Party p) {
        p.go(p.errand.cart && !p.load.isEmpty() ? Party.State.LEFT : Party.State.THERE, Party.Way.NONE, -1);
    }

    /** Whoever comes towards somebody of another house stops. */
    private void greet(Facts f) {
        double[] a = new double[4], b = new double[4];
        for (Party p : parties) for (Party o : parties) {
            if (p.id >= o.id || p.house == o.house || p.state != Party.State.WALK || o.state != Party.State.WALK || p.men <= 0 || o.men <= 0 || (p.met & 1 << (o.id & 31)) != 0 || p.held > 0 || o.held > 0) continue;
            p.track.at(p.at, a);
            o.track.at(o.at, b);
            double dx = b[0] - a[0], dz = b[2] - a[2];
            if (dx * dx + dz * dz > (Party.APART + 2) * (Party.APART + 2)) continue;
            p.met |= 1 << (o.id & 31);
            o.met |= 1 << (p.id & 31);
            // One who comes up behind another has nothing to say to his back.
            double ya = Math.toRadians(a[3]), yb = Math.toRadians(b[3]);
            if (Math.sin(ya) * Math.sin(yb) + Math.cos(ya) * Math.cos(yb) > .3) continue;
            Party.Way w = how(p, o, f);
            p.go(Party.State.MEET, w, o.id);
            o.go(Party.State.MEET, w, p.id);
        }
    }

    private Party.Way how(Party p, Party o, Facts f) {
        if (p.errand.mild() || o.errand.mild() || friends(p.house, o.house, f)) return Party.Way.PASS;
        boolean about = about(p, o) || about(o, p);
        return about ? pick(25, 65) : pick(35, 25);
    }

    /** Whether one is out for what the other has: his holding, his load, or his ram back. */
    private boolean about(Party p, Party o) {
        Hold h = Party.hold(p.errand == Party.Errand.RAM ? p.from : p.to);
        return h != null && (p.errand == Party.Errand.CLAIM || p.errand == Party.Errand.RAM) && has(h) == o.house;
    }

    /** So many in a hundred bargain and so many draw; the others pass. But never a third time running what the last two did. */
    private Party.Way pick(int bargain, int draw) {
        for (int i = 0; ; i++) {
            int n = roll(100);
            Party.Way w = n < bargain ? Party.Way.BARGAIN : n < bargain + draw ? Party.Way.DRAW : Party.Way.PASS;
            char c = w.name().charAt(0);
            if (i < 6 && ways.endsWith("" + c + c)) continue;
            ways = end(ways + c, 2);
            return w;
        }
    }

    private static String end(String s, int n) {
        return s.substring(Math.max(0, s.length() - n));
    }

    /** How long each way of meeting takes, when nobody is there to see that it takes longer. */
    public static final int PASS = 7, BARGAIN = 20, DRAW = 24;

    private void meet(Party p, Facts f) {
        Party o = party(p.with);
        if (o == null || o.state != Party.State.MEET || o.with != p.id) {
            p.go(Party.State.WALK, Party.Way.NONE, -1);
            return;
        }
        // The one who set out first speaks for both.
        if (p.id > o.id || o.held > 0) return;
        if (p.men <= 0 || o.men <= 0) settle(p.men > 0 ? p : o, p.men > 0 ? o : p);
        else if (p.way == Party.Way.PASS && p.since >= PASS) part(p, o);
        else if (p.way == Party.Way.BARGAIN && p.since >= BARGAIN) {
            // Something goes over from one cart to the other, or there is a hand on it and both go on.
            Party from = p.load.isEmpty() ? o : p, to = from == p ? o : p;
            if (!from.load.isEmpty() && to.load.isEmpty() && to.errand.cart) {
                to.load = from.load;
                from.load = "";
            }
            tell(News.Kind.TERMS, p.house, o.house, null, from.load.isEmpty() ? to.load.isEmpty() ? "way" : to.load : from.load);
            part(p, o);
        } else if (p.way == Party.Way.DRAW && p.since >= DRAW) {
            int a = p.men * 2 + roll(5) + (p.errand == Party.Errand.CLAIM ? 1 : 0), b = o.men * 2 + roll(5) + (o.errand == Party.Errand.CLAIM ? 1 : 0);
            Party won = a >= b ? p : o, lost = won == p ? o : p;
            won.men = Math.max(1, won.men - roll(3));
            settle(won, lost);
        }
    }

    private void part(Party p, Party o) {
        p.go(Party.State.WALK, Party.Way.NONE, -1);
        o.go(Party.State.WALK, Party.Way.NONE, -1);
    }

    /** It is over between these two, one way or another. What the losers had goes with the winners, if they have a cart to put it on. */
    public void settle(Party won, Party lost) {
        lost.men = 0;
        String had = lost.load;
        Hold from = Party.hold(lost.from);
        if (won.men > 0) {
            if (!had.isEmpty() && won.errand.cart && won.load.isEmpty()) {
                won.load = had;
                lost.load = "";
            }
            tell(News.Kind.ROBBED, won.house, lost.house, from, had.isEmpty() ? "way" : had);
            won.go(Party.State.WALK, Party.Way.NONE, -1);
        } else drop(won);
        drop(lost);
    }

    private void claim(Party p, Facts f) {
        Hold h = Party.hold(p.to);
        int i = h.ordinal();
        House was = has[i];
        if (p.men <= 0) {
            tell(News.Kind.HELD, was, p.house, h, "");
            drop(p);
        } else if (p.way == Party.Way.DRAW && p.since >= DRAW || p.way == Party.Way.DRAW && guard[i] <= 0) {
            boolean won = guard[i] <= 0 || p.men * 2 + roll(6) >= guard[i] * 2 + 1 + roll(5);
            if (won) {
                p.men = guard[i] <= 0 ? p.men : Math.max(1, p.men - roll(3));
                take(h, p, News.Kind.TAKEN);
            } else {
                guard[i] = Math.max(1, guard[i] - roll(3));
                p.men = 0;
            }
        } else if (p.way == Party.Way.BARGAIN && p.since >= BARGAIN) {
            // They have paid for it, and the others go home with their things.
            home(h, was, f);
            take(h, p, News.Kind.BOUGHT);
        } else if (p.way == Party.Way.PASS && p.since >= PASS + 4) {
            if (Holds.fallen(was, f) || guard[i] <= 0) take(h, p, News.Kind.FOUND);
            else {
                // Turned away, and that is a long walk back. Nobody need see the end of it.
                tell(News.Kind.HELD, was, p.house, h, "");
                Party o = add(p.house, Party.Errand.HOME, p.to, hall(p.house), 1);
                o.men = p.men;
                o.marks = p.marks;
                parties.remove(p);
            }
        }
    }

    private void take(Hold h, Party p, News.Kind how) {
        int i = h.ordinal();
        tell(how, p.house, has[i], h, "");
        has[i] = p.house;
        guard[i] = Math.max(2, Math.min(GUARD, p.men));
        since[i] = clock;
        parties.remove(p);
    }

    private void home(Hold h, House who, Facts f) {
        if (walks(who, f) && Track.between(h.id, hall(who)) != null) add(who, Party.Errand.HOME, h.id, hall(who), 0);
    }

    private Party add(House h, Party.Errand e, String from, String to, int turn) {
        Party p = new Party(++ids, h, e, from, to, turn);
        parties.add(p);
        return p;
    }

    private void tell(News.Kind k, House by, House to, Hold h, String what) {
        news.add(new News(k, by, to, h, what, clock, roll(1 << 16)));
        while (news.size() > 6) news.remove(0);
    }

    // ---- who sets out next

    private void leave(Facts f, Watch w) {
        int out = 0;
        for (Party p : parties) if (p.errand != Party.Errand.HOME) out++;
        next = clock + 30;
        if (out >= MOST) return;
        List<Object[]> could = new ArrayList<Object[]>();
        int sum = 0;
        for (House h : ALL) {
            if (!walks(h, f)) continue;
            for (Hold o : Hold.values()) {
                House its = has(o);
                if (its == h) {
                    sum += could(could, h, Party.Errand.TITHE, o.id, hall(h), 5, w);
                    sum += could(could, h, Party.Errand.COFFIN, o.id, hall(h), 1, w);
                } else if (friends(h, its, f)) {
                    if (since[o.ordinal()] == 0 || clock - since[o.ordinal()] > 900) sum += could(could, h, Party.Errand.CLAIM, hall(h), o.id, 2, w);
                } else {
                    boolean fallen = Holds.fallen(its, f);
                    // Nobody goes for what was settled only just now, and nobody takes the last thing somebody has unless he is not there to mind.
                    int want = clock - since[o.ordinal()] < 600 && since[o.ordinal()] > 0 ? 0 : fallen ? 14 : count(its) < 2 && its != House.LEAVINGS ? 1 : 4;
                    if (count(h) == 0) want *= 2;
                    sum += could(could, h, Party.Errand.CLAIM, hall(h), o.id, want, w);
                    if (!fallen && walks(its, f)) sum += could(could, h, Party.Errand.RAM, o.id, hall(h), 2, w);
                }
            }
            if (h != House.LEAVINGS && h != House.GILDED) for (House o : ALL)
                if (o != h && (o == House.CROWN || h == House.CROWN) && o != House.LEAVINGS && o != House.GILDED && walks(o, f)) sum += could(could, h, Party.Errand.BRIDE, hall(h), hall(o), 2, w);
        }
        if (sum <= 0) return;
        int n = roll(sum);
        for (Object[] c : could) {
            if ((n -= (Integer) c[4]) >= 0) continue;
            Party.Errand e = (Party.Errand) c[1];
            Party p = add((House) c[0], e, (String) c[2], (String) c[3], roll(3));
            if (e == Party.Errand.TITHE) p.load = Party.hold(p.from).yields;
            lately = end(lately + code(p.house, e), 6);
            next = clock + 130 + roll(190);
            return;
        }
    }

    private static String code(House h, Party.Errand e) {
        return "" + h.name().charAt(0) + e.ordinal() + (char) ('a' + e.ordinal());
    }

    private int could(List<Object[]> l, House h, Party.Errand e, String from, String to, int want, Watch w) {
        Track t = want <= 0 ? null : Track.between(from, to);
        if (t == null || lately.endsWith(code(h, e)) || lately.endsWith("" + (char) ('a' + e.ordinal())) && e != Party.Errand.TITHE) return 0;
        // Nobody appears before our eyes.
        double[] a = new double[4], b = new double[4];
        t.at(0, a);
        if (w.far(a[0], a[2]) < UNSEEN * .75) return 0;
        want *= 2;
        for (Party p : parties) {
            if (p.from.equals(from) && p.at < 60) return 0;
            // The more so if it comes to something: towards each other on the same road.
            if (p.house == h) continue;
            p.track.at(Math.min(p.track.far, p.at + 90), a);
            double d = t.near(a[0], a[2]);
            t.at(d, b);
            double ya = Math.toRadians(a[3]), yb = Math.toRadians(b[3]);
            if (Math.hypot(a[0] - b[0], a[2] - b[2]) < 8 && Math.sin(ya) * Math.sin(yb) + Math.cos(ya) * Math.cos(yb) < -.3) want *= 7;
        }
        // And the more so if one of us might see something of it.
        for (double d = 40; d < t.far; d += 30) {
            t.at(d, a);
            if (w.far(a[0], a[2]) > 50) continue;
            want *= 2;
            break;
        }
        l.add(new Object[]{h, e, from, to, want});
        return want;
    }

    private int count(House h) {
        int n = 0;
        for (House o : has) if (o == h) n++;
        return n;
    }

    // ---- what we have to do with it

    private void mind(House h, int by) {
        int i = index(h);
        if (i >= 0) regard[i] = Math.max(WORST, Math.min(BEST, regard[i] + by));
    }

    /** One of us has struck one of them. That is thought of once. */
    public void struck(Party p) {
        if (p.is(Party.STRUCK)) return;
        p.marks |= Party.STRUCK;
        mind(p.house, -1);
    }

    /** Or one of those at a holding. */
    public void struck(Hold h) {
        mind(has(h), -1);
    }

    /** So many of those at a holding are left. */
    public void left(Hold h, int men) {
        guard[h.ordinal()] = Math.max(0, Math.min(GUARD, men));
    }

    /** One of us has fought beside them. True the first time. */
    public boolean helped(Party p) {
        if (p.is(Party.HELPED) || p.is(Party.STRUCK)) return false;
        p.marks |= Party.HELPED;
        mind(p.house, 1);
        return true;
    }

    public void helped(Hold h) {
        mind(has(h), 1);
    }

    /** What was on the cart is ours now: what it was, or nothing. Whose it was hears of it if anybody was there to see; as is for whom we were taken, or null. */
    public String robbed(Party p, boolean seen, House as) {
        String had = p.load;
        if (had.isEmpty()) return "";
        p.load = "";
        p.marks |= Party.ROBBED;
        // That is one thing they have against us, and not two if they draw for it.
        if (seen) struck(p);
        tell(as == null ? News.Kind.OURS : News.Kind.ROBBED, as == null ? p.house : as, p.house, Party.hold(p.from), had);
        return had;
    }

    /** We have brought them something. */
    public void brought(House h) {
        mind(h, 1);
    }

    // ---- as it is written down

    /** SplitMix: the same numbers everywhere, for ever. */
    private int roll(int n) {
        long z = seed += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return (int) (((z ^ z >>> 31) & 0x7FFFFFFFFFFFFFFFL) % n);
    }

    public String write() {
        StringBuilder b = new StringBuilder("1;" + seed + ";" + clock + ";" + next + ";" + ids + ";" + lately + ";" + ways + "\n");
        for (Hold h : Hold.values()) b.append("h;").append(h.id).append(';').append(has(h).name()).append(';').append(guard(h)).append(';').append(since[h.ordinal()]).append('\n');
        for (int i = 0; i < ALL.length; i++) b.append("r;").append(ALL[i].name()).append(';').append(regard[i]).append('\n');
        for (Party p : parties) b.append("p;").append(p.id).append(';').append(p.house.name()).append(';').append(p.errand.name()).append(';').append(p.from).append(';').append(p.to).append(';').append(p.turn).append(';')
                .append(Math.round(p.at * 100) / 100.).append(';').append(p.men).append(';').append(p.load).append(';').append(p.state.name()).append(';').append(p.way.name()).append(';').append(p.with).append(';').append(p.met).append(';').append(p.since).append(';').append(p.marks).append('\n');
        for (News n : news) b.append("n;").append(n.kind.name()).append(';').append(n.by.name()).append(';').append(n.to.name()).append(';').append(n.hold == null ? "" : n.hold.id).append(';').append(n.what).append(';').append(n.when).append(';').append(n.odd).append('\n');
        return b.toString();
    }

    /** As it was. A line that makes no sense is left out: a country written by another version of this still has its roads. */
    public void read(String s) {
        List<Party> l = new ArrayList<Party>();
        List<News> heard = new ArrayList<News>();
        for (String line : s.split("\n")) {
            String[] w = line.split(";", -1);
            try {
                if (w[0].equals("1")) {
                    seed = Long.parseLong(w[1]);
                    clock = Integer.parseInt(w[2]);
                    next = Integer.parseInt(w[3]);
                    ids = Integer.parseInt(w[4]);
                    lately = w[5];
                    ways = w[6];
                } else if (w[0].equals("h")) {
                    int i = Party.hold(w[1]).ordinal();
                    has[i] = House.valueOf(w[2]);
                    guard[i] = Integer.parseInt(w[3]);
                    since[i] = Integer.parseInt(w[4]);
                } else if (w[0].equals("r")) regard[index(House.valueOf(w[1]))] = Integer.parseInt(w[2]);
                else if (w[0].equals("p")) {
                    Party p = new Party(Integer.parseInt(w[1]), House.valueOf(w[2]), Party.Errand.valueOf(w[3]), w[4], w[5], Integer.parseInt(w[6]));
                    if (p.track == null) continue;
                    p.at = Math.max(0, Math.min(p.track.far, Double.parseDouble(w[7])));
                    p.men = Integer.parseInt(w[8]);
                    p.load = w[9];
                    p.state = Party.State.valueOf(w[10]);
                    p.way = Party.Way.valueOf(w[11]);
                    p.with = Integer.parseInt(w[12]);
                    p.met = Integer.parseInt(w[13]);
                    p.since = Integer.parseInt(w[14]);
                    p.marks = Integer.parseInt(w[15]);
                    // The same one goes on: whoever holds on to him is not left with a stranger.
                    Party had = party(p.id);
                    if (had != null && had.errand == p.errand && had.from.equals(p.from) && had.to.equals(p.to)) {
                        had.at = p.at;
                        had.men = p.men;
                        had.load = p.load;
                        had.state = p.state;
                        had.way = p.way;
                        had.with = p.with;
                        had.met = p.met;
                        had.since = p.since;
                        had.marks = p.marks;
                        p = had;
                    }
                    l.add(p);
                } else if (w[0].equals("n")) heard.add(new News(News.Kind.valueOf(w[1]), House.valueOf(w[2]), House.valueOf(w[3]), Party.hold(w[4]), w[5], Integer.parseInt(w[6]), Integer.parseInt(w[7])));
            } catch (RuntimeException e) {
                // Left out.
            }
        }
        parties.clear();
        parties.addAll(l);
        news.clear();
        news.addAll(heard);
    }
}
