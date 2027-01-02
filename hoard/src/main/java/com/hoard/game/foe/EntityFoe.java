package com.hoard.game.foe;

import com.hoard.rpg.Crowd;
import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Roles;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Footing;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/**
 * Anything that fights us: its body, its health and what it is in the middle of. What it makes up its mind to do is {@link Mind}, how it
 * gets there is {@link Legs}. Only the server knows all this; what the client sees of it comes through {@link Told}.
 */
public class EntityFoe extends EntityLiving implements IEntityAdditionalSpawnData {
    public Foe kind = Foe.of("goblin cutter");
    /** Given by whoever it matters to, such as a quest; passed on when it dies. */
    public String tag = "";
    /** The camp it belongs to, if any, and which of them it is there. */
    String camp;
    int seat;
    /** Somebody in particular, who has a name and a body of his own, or "". */
    public String face = "";
    Mind mind;
    Legs legs;
    Band band;
    double homeX, homeY, homeZ;
    float homeYaw;

    // ---- what it is in the middle of
    Foe.Move move;
    Act act;
    float actTime;
    boolean lunging;
    /** A great one in the middle of a run of blows: the next begins before this one has wholly ended. */
    private boolean goesOn;
    double lungeX, lungeZ;
    private double leap = 1;
    private boolean struckUs;
    float poise;
    private int poiseWait;
    /** Ticks until a quick blow may put it off its stride again. */
    private int steady;
    private int broken, brokenFor;
    /** It has been finished since it went down. */
    private boolean had;
    /** Once it has been down it holds firm for a while. */
    final Footing foot = new Footing();
    private int flinch, held;
    /** Ticks it stands thrown open for by a perfect parry: our chance. */
    private int open;
    /** How many times it has been knocked out of what it was doing lately. Enough, and it gets out of the way instead. */
    private int temper, temperWait, stubborn;
    private Blow.Prime prime = Blow.Prime.NONE;
    /** Whose doing that is, by name, or null. */
    public String primer;
    private int primeLeft, chillLeft;
    private float chill = 1;
    Entity lure;
    int lureLeft;
    float walked;
    /** For the client: how it looks. */
    int mood, blows;
    float blowHard, blowYaw;
    boolean guard, aware;
    float aim;
    float lookYaw, lookPitch;
    int lost;
    float extra;
    float dying = -1;
    boolean safe;
    /** Not here at all for the moment: under the ground, or nowhere. */
    boolean away;
    /** The one who last hurt it. */
    EntityPlayerMP by;
    /** Set on the client by whoever draws it. */
    public Glimpse glimpse;

    /** What the rest of the client may ask of it. */
    public interface Glimpse {
        Told.State now();

        Touch touch(double ax, double ay, double az, double bx, double by, double bz, double thick);

        void feel(double wayX, double wayZ, float strength, float holdSeconds);

        void hold(float seconds);

        /** Which part of it the blow met, by the name {@link Touch} gave: that part gives a jolt of its own. */
        void jolt(String part, double wayX, double wayZ, float strength);

        float hurtAgo();
    }

    /** Where a blade or an arrow met it. */
    public static final class Touch {
        /** The bone. */
        public final String part;
        public final double x, y, z;
        /** 0 to 1 along the line that was asked about. */
        public final double along;

        public Touch(String part, double x, double y, double z, double along) {
            this.part = part;
            this.x = x;
            this.y = y;
            this.z = z;
            this.along = along;
        }
    }

    public EntityFoe(World w) {
        super(w);
        become("goblin cutter");
        preventEntitySpawning = true;
        // Up a whole block in its stride: the country is made of them.
        stepHeight = 1.05f;
        if (!w.isRemote) {
            legs = new Legs(this);
            mind = new Mind(this);
        }
    }

    /** Makes it this kind. */
    public EntityFoe become(String id) {
        kind = Foe.of(id);
        setSize(kind.wide, kind.tall);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(kind.health);
        setHealth(kind.health);
        poise = kind.poise;
        if (kind.way == Foe.Way.DRAGON && !worldObj.isRemote) mind = Lairs.mind(this);
        if (kind.way == Foe.Way.LORD && !worldObj.isRemote) mind = Seats.mind(this);
        if (kind.way == Foe.Way.THING && !worldObj.isRemote) mind = new Still(this);
        return this;
    }

    public void home(double x, double y, double z, float yaw) {
        homeX = x;
        homeY = y;
        homeZ = z;
        homeYaw = yaw;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        // Its own weight is reckoned in Legs.
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    // ---- for whoever has something for it to do, on the server. Each gives it back, so that they can be said one after another

    /** Who it stands with: two who stand with different ones go for each other, as well as for us. Null, and nobody but us is any trouble to it. */
    String side;
    /** It is off duty: it has seen us and does not care. */
    boolean peace;
    /** What a client knows of that: how it was when it came. */
    private boolean mild;

    public boolean mild() {
        return worldObj.isRemote ? mild : peace;
    }

    /** It stands beside us. Nothing we do touches it, nothing it does touches us, and nobody counts it among his troubles. */
    private boolean ours;

    public EntityFoe ally() {
        ours = true;
        return side("ours").atPeace();
    }

    /** Nobody of ours stands where one of us is trying to. */
    private void makesWay() {
        for (EntityPlayer p : worldObj.playerEntities) {
            double dx = posX - p.posX, dz = posZ - p.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if (d > 1.5 || Math.abs(posY - p.posY) > 1.5 || p.isSpectator()) continue;
            if (d < .05) dx = d = 1;
            double k = (1.5 - d) * 1.4;
            legs.thrownX += dx / d * k;
            legs.thrownZ += dz / d * k;
        }
    }

    /** Whether it is one of ours, on either side. */
    public boolean ours() {
        return ours;
    }

    /** More than 0: it stands in a battle, and minds whoever is this near its place, and not only whoever is near us. See {@link Mind#foe}. */
    double field;
    /** What its blows are worth to others of its kind, as against what they are worth to us: two soldiers ought to be at it for a while. */
    float among = 1;

    /** On the road with others: where it is to be just now, x y z, which way to face there, and how fast they are all going. Null for anybody with a place of his own. */
    double[] march;
    /** Whom it looks at as it goes, or null. */
    Entity eyes;

    /** On a ladder: x and y of its foot, x and y of its head, z, and how fast. Null when it has the ground under it. */
    double[] rungs;

    /** Starts up it from so far up already. */
    void climbs(double x, double y, double topX, double top, double z, float yaw, double speed) {
        rungs = new double[]{x, y, topX, top, z, speed};
        rotationYaw = rotationYawHead = renderYawOffset = yaw;
        onGround = false;
    }

    /** Hand over hand, and there is nothing else it can do meanwhile. Whoever is struck there comes off. */
    private void rung() {
        if (flinch > 0 || broken > 0 || held > 0) {
            rungs = null;
            drop();
            legs.still();
            legs.vx = Math.sin(Math.toRadians(rotationYaw)) * 4;
            legs.vz = -Math.cos(Math.toRadians(rotationYaw)) * 4;
            return;
        }
        if (act == null) begin("climb");
        actTime += .05f;
        if (actTime > act.end - .01f) actTime -= act.end - .01f;
        double up = Math.min(rungs[3], posY + rungs[5] * slow() / 20), k = (up - rungs[1]) / (rungs[3] - rungs[1]);
        setPosition(rungs[0] + (rungs[2] - rungs[0]) * k, up, rungs[4]);
        if (up < rungs[3] - .01) return;
        // Over the top, with a shove behind him.
        double a = Math.toRadians(rotationYaw);
        drop();
        setPosition(posX - Math.sin(a) * 1.9, rungs[3] + .1, posZ + Math.cos(a) * 1.9);
        legs.still();
        rungs = null;
    }

    public EntityFoe side(String with) {
        side = with;
        return this;
    }

    /** It does not mind us until it is struck, or one of its friends near by is. With a side it may still have others to fight. */
    public EntityFoe atPeace() {
        peace = true;
        return this;
    }

    public boolean peaceful() {
        return peace;
    }

    /** That is over: for it, and for everybody of its kind who is near. */
    public void provoke(Entity who) {
        for (EntityFoe f : Foes.all())
            if (f.peace && (f == this || f.getDistanceSqToEntity(this) < 20 * 20 && (side != null ? side.equals(f.side) : f.kind.voice.equals(kind.voice)))) {
                f.peace = false;
                if (who != null) f.mind.rouse(who, f == this ? 0 : 1);
            }
    }

    /** What it does while nobody is about: one of the moods in {@link com.hoard.engine.cast.Motion}, such as SLEEP, SIT, EAT, TALK, DANCE. */
    public EntityFoe job(int mood) {
        this.mood = mind.job = mood;
        return this;
    }

    /**
     * Lies asleep. Feet near by wake it, and so does a {@link Foes#racket}.
     *
     * @param deep 1 as anybody sleeps, more and it takes more to wake it
     */
    public EntityFoe asleep(double deep) {
        mind.deep = Math.max(.2, deep);
        return job(com.hoard.engine.cast.Motion.SLEEP);
    }

    /** Walks from one of these to the next and round again: x y z each. */
    public EntityFoe walks(double... round) {
        mind.round = round.length < 3 ? null : round;
        return this;
    }

    /** Stands and talks to that one. */
    public EntityFoe with(EntityFoe friend) {
        mind.friend = friend;
        return job(com.hoard.engine.cast.Motion.TALK);
    }

    /** Off with something, to there, with whoever that is after it. When it has got away that is run, once; if it is killed first, never. */
    public EntityFoe runOff(Entity from, double x, double y, double z, Runnable away) {
        mind.runOff(from, x, y, z, away);
        return this;
    }

    /** What it is after at the moment, or null. */
    public Entity after() {
        return mind.target;
    }

    // ---- what anybody may ask

    public String kind() {
        return kind.id;
    }

    public String title() {
        com.hoard.rpg.story.People.Person p = face.isEmpty() ? null : com.hoard.rpg.story.People.of(face);
        return p == null ? kind.name : p.name;
    }

    /** Whose body it has: its kind's, or its own. */
    public String look() {
        return face.isEmpty() ? kind.id : face;
    }

    public boolean boss() {
        return kind.boss;
    }

    public float health01() {
        return worldObj.isRemote ? told() == null ? 1 : told().health : getHealth() / kind.health;
    }

    public float poise01() {
        return worldObj.isRemote ? told() == null ? 1 : told().poise : Math.max(0, poise / kind.poise);
    }

    public float health() {
        return worldObj.isRemote ? health01() * kind.health : getHealth();
    }

    public float healthMost() {
        return kind.health;
    }

    public float poise() {
        return poise01() * kind.poise;
    }

    public Blow.Prime prime() {
        return worldObj.isRemote ? told() == null ? Blow.Prime.NONE : told().prime : prime;
    }

    public boolean isBroken() {
        return worldObj.isRemote ? told() != null && told().broken > 0 : broken > 0;
    }

    public boolean broken() {
        return isBroken();
    }

    /** Has been told where somebody is, and goes there. */
    public void hunt(Entity who) {
        mind.rouse(who, 2);
    }

    /** How many times over the first blow on it counts, now. On the server. */
    public int ambushed() {
        return com.hoard.rpg.Ambush.times(aware || mind.at == Mind.At.HOME, peace, broken > 0, kind.way);
    }

    public boolean knowsUs() {
        return !ours && (worldObj.isRemote ? told() != null && told().alert > .5f : aware && !elsewhere());
    }

    /** It is in a fight, and that is no business of ours: whoever stands by is not struck. */
    boolean elsewhere() {
        return peace && !(mind.target instanceof EntityPlayer);
    }

    /** Whether it lies asleep, on either side. */
    public boolean sleeps() {
        return com.hoard.engine.cast.Motion.SLEEP == (worldObj.isRemote ? told() == null ? 0 : told().mood : mood);
    }

    /** Seconds since it was last struck, on the client. */
    public float hurtAgo() {
        return glimpse == null ? 999 : glimpse.hurtAgo();
    }

    private Told.State told() {
        return glimpse == null ? null : glimpse.now();
    }

    /** On the client: the first of its boxes that a line this thick runs into, as it is being drawn at this moment, or null. */
    public Touch touch(double ax, double ay, double az, double bx, double by, double bz, double thick) {
        return glimpse == null || isDead ? null : glimpse.touch(ax, ay, az, bx, by, bz, thick);
    }

    /** On the client: it is over with him, and no blade of ours finds him any more. So it is with whoever has held up a mirror and has none left. */
    public boolean kneels() {
        Told.State s = glimpse == null ? null : glimpse.now();
        return s != null && (s.mood == com.hoard.engine.cast.Motion.YIELD || (s.lost & 1) != 0 && kind.id.equals("gilded mirror"));
    }

    /** On the client, at the moment our own blow meets it: it gives way at once, before the server has said a word. */
    public void feel(double wayX, double wayZ, float strength, float holdSeconds) {
        if (glimpse != null) glimpse.feel(wayX, wayZ, strength, holdSeconds);
    }

    /** The same, and it is known where. */
    public void feel(String part, double wayX, double wayZ, float strength, float holdSeconds) {
        feel(wayX, wayZ, strength, holdSeconds);
        if (glimpse != null) glimpse.jolt(part, wayX, wayZ, strength);
    }

    // ---- what a fight may do to it, on the server (hold: on either side)

    /** It stops dead for this long, in the middle of whatever it is doing. */
    public void hold(float seconds) {
        if (worldObj.isRemote) {
            if (glimpse != null) glimpse.hold(seconds);
        } else held = Math.max(held, Math.round(seconds * 20));
    }

    /** Somebody has taken hold of it to end it: it turns to him and is his, for everybody who is looking. */
    public void taken(EntityPlayer by, float seconds) {
        hold(seconds);
        // Being held does not stop a dragon's time, and she would get up in the middle of it.
        if (kind.way == Foe.Way.DRAGON && broken > 0) broken = Math.max(broken, Math.min(brokenFor, Math.round(seconds * 20)));
        if (kind.way == Foe.Way.DRAGON) return;
        rotationYaw = rotationYawHead = renderYawOffset = (float) Math.toDegrees(Math.atan2(-(by.posX - posX), by.posZ - posZ));
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("px", by.posX);
        t.setDouble("pz", by.posZ);
        Foes.tell(this, "ending", t);
    }

    /** It has had that, and is still there: on its feet, and angry. */
    public void outlived() {
        if (kind.way == Foe.Way.DRAGON || isDead) return;
        if (broken > 0) {
            broken = 0;
            poise = kind.poise;
            stubborn = 20;
            mind.upAgain();
        }
        // As long as it takes him to get up, so that no blow begins behind it.
        held = 36;
    }

    /** Cold and lightning at once: it does not move at all. False if it stands too firm for that. */
    public boolean freeze(int ticks) {
        int n = dying >= 0 || broken > 0 || kind.way == Foe.Way.DRAGON ? 0 : foot.stops(kind.grand(), ticks);
        if (n == 0) return false;
        drop();
        held = Math.max(held, n);
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("for", n / 20f);
        Foes.tell(this, "frozen", t);
        return true;
    }

    /** Put off its balance, by something that is no blow. */
    public boolean stagger(int ticks) {
        int n = dying >= 0 || broken > 0 || kind.grand() ? 0 : foot.stops(false, ticks);
        if (n == 0) return false;
        drop();
        flinch = Math.max(flinch, n);
        return true;
    }

    /** Somebody has gone out of its sight all at once. The great ones are not so easily put off. */
    public void loses(Entity who) {
        if (!kind.grand()) mind.loses(who);
    }

    public boolean held() {
        return held > 0;
    }

    /** Its mark came over from somebody else. */
    public boolean passed;

    public void prime(Blow.Prime p, float seconds) {
        if (p != Blow.Prime.NONE) passed = false;
        prime = p;
        primer = null;
        primeLeft = p == Blow.Prime.NONE ? 0 : Math.round(seconds * 20);
    }

    public void throwUp(EntityPlayerMP who, float speed) {
        if (kind.weight >= 5) return;
        if (who != null) legs.lifted(who);
        legs.vy = speed / (1 + kind.weight * .22);
        onGround = false;
        setPosition(posX, posY + .05, posZ);
        drop();
        flinch = Math.max(flinch, 14);
    }

    /** Out of the air and into the ground: what is to happen when it gets there. */
    private Runnable lands;

    void down(Runnable when) {
        if (kind.weight >= 5) return;
        held = 0;
        legs.vy = -34;
        legs.vx = legs.vz = 0;
        flinch = Math.max(flinch, 24);
        drop();
        lands = when;
    }

    /** Dragged towards there. */
    public void pull(EntityPlayerMP who, Vec3 to) {
        double dx = to.xCoord - posX, dz = to.zCoord - posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        // It loses a quarter of its way each tick, or a twentieth in the air.
        double v = Math.min(26, d * 5.6) / (1 + Math.max(0, kind.weight - 1) * .45);
        if (kind.weight >= 5) v = 0;
        legs.shove(dx / d * v, dz / d * v);
        if (kind.weight < 4) {
            if (who != null) legs.lifted(who);
            legs.vy = Math.max(legs.vy, 3);
            drop();
            flinch = Math.max(flinch, 12);
        }
    }

    /** Everything it does is this much slower, 1 being as usual, for so long. */
    public void chill(float factor, float seconds) {
        chill = kind.boss ? (1 + factor) / 2 : factor;
        chillLeft = Math.round(seconds * 20);
    }

    /** It goes for that instead of us. */
    public void distract(Entity to, float seconds) {
        lure = to;
        lureLeft = Math.round(seconds * 20);
    }

    boolean flinching() {
        return flinch > 0;
    }

    boolean acting() {
        return act != null;
    }

    float slow() {
        return chillLeft > 0 ? chill : 1;
    }

    /** Leaves off in the middle, and is still the one whose turn it is. */
    void breakOff() {
        act = null;
        move = null;
        lunging = false;
        aim = 0;
    }

    /** Stops whatever it is doing. */
    void drop() {
        act = null;
        move = null;
        lunging = false;
        aim = 0;
        if (band != null) band.done(this);
    }

    /**
     * Struck by a blow whose numbers are already settled. It gives way as much as its weight lets it, breaks when its poise is gone, and
     * dies when its health is.
     */
    public Blow.Outcome take(Blow b) {
        if (safe && !isDead && !worldObj.isRemote && dying < 0 && mind.tapped(b)) return Blow.Outcome.HURT;
        if (isDead || worldObj.isRemote || dying >= 0 || safe || ours && b.from instanceof EntityPlayer) return Blow.Outcome.MISSED;
        if (b.from instanceof EntityPlayerMP) by = (EntityPlayerMP) b.from;
        double wx = b.way == null ? b.from == null ? 0 : posX - b.from.posX : b.way.xCoord, wz = b.way == null ? b.from == null ? 1 : posZ - b.from.posZ : b.way.zCoord, l = Math.max(1e-4, Math.sqrt(wx * wx + wz * wz));
        wx /= l;
        wz /= l;
        mind.struck(b);
        if (band != null && b.from instanceof EntityPlayer) band.hammered(b);
        if (peace && b.from instanceof EntityPlayer) provoke(b.from);
        if (mind.slips(b, wx, wz)) return Blow.Outcome.MISSED;
        double push = com.hoard.rpg.Bowl.speed(b.shove, kind.weight, broken > 0);
        if (guard && broken == 0 && flinch == 0 && !b.unstoppable && !b.reckoning && facing(-wx, -wz) > .3) {
            mind.guarded(b);
            if (!b.heavy) {
                if (foot.gives()) poise -= b.poise * .35f / Crowd.poise(friends());
                poiseWait = 50;
                legs.shove(wx * push * .5, wz * push * .5);
                if (poise > 0) {
                    mark(b, wx, wz, .25f);
                    return Blow.Outcome.GUARDED;
                }
            } else {
                // Knocked aside: the harm is less, but now it is open.
                b.harm *= .5f;
                flinch = Math.max(flinch, 22);
                drop();
            }
        }
        // While it is still getting up out of the ground most of it is not there to be struck.
        if (act != null && move == null && act.name.equals("rise")) b.harm *= .5f;
        // The more of us there are, the less of it each blow is worth. What we read over its head stays what we struck.
        setHealth(Math.max(0, getHealth() - b.harm / Crowd.health(friends())));
        hurtTime = 6;
        mark(b, wx, wz, Math.min(1, (b.heavy ? .8f : .45f) + b.harm / kind.health * .6f));
        mind.hurt(b);
        if (b.heavy) Foes.racket(worldObj, posX, posY, posZ, 9);
        if (getHealth() <= 0) {
            die(b, wx, wz);
            return Blow.Outcome.KILLED;
        }
        // In the middle of a blow that this one does not stop it has its feet planted, or it would only be hitting the air it was pushed out of.
        double give = (move != null || kind.way == Foe.Way.LORD && !b.melee) && broken == 0 && !gives(b) ? .25 : 1;
        legs.shove(wx * push * give, wz * push * give);
        if (b.from instanceof EntityPlayerMP && com.hoard.rpg.Bowl.flies(push * give, kind.weight)) legs.thrown((EntityPlayerMP) b.from, com.hoard.rpg.Bowl.lift(push * give, kind.weight, b.heavy));
        if (broken == 0) {
            if (foot.gives()) poise -= b.poise / Crowd.poise(friends());
            poiseWait = 50;
            if (poise <= 0) shatter();
            else if (stubborn == 0 && (b.heavy || steady == 0) && gives(b)) {
                flinch = Math.max(flinch, b.heavy ? 12 : 6);
                // Not again at once: in between it gets to do something about it.
                steady = 16;
                drop();
                temperWait = 50;
                if (++temper >= (kind.weight == 1 ? 2 : 4) && kind.weight > 0) {
                    temper = 0;
                    stubborn = 34;
                    mind.enough();
                }
            }
            sound("hurt", 1);
        } else sound("hurt", 1);
        return Blow.Outcome.HURT;
    }

    /** How many of us are near enough to be in this fight. */
    int friends() {
        int n = 0;
        for (EntityPlayer p : worldObj.playerEntities) if (!p.isDead && p.getHealth() > 0 && p.getDistanceSqToEntity(this) < 40 * 40) n++;
        return n;
    }

    private void mark(Blow b, double wx, double wz, float hard) {
        blows++;
        blowHard = hard;
        blowYaw = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wx, wz)) - rotationYaw);
    }

    /** Whether this blow knocks it out of what it is doing. */
    private boolean gives(Blow b) {
        // Once it is past the half of its swing only something heavy stops it: hammering away is not an answer to everything.
        if (move != null && actTime > act.strike * .2f && actTime < act.spent && (!b.heavy || b.poise < move.steady)) return false;
        // What comes from across the hall does not hold one of the great ones where he is, or he would never get here.
        if (kind.way == Foe.Way.LORD && !b.melee && b.from != null && b.from.getDistanceSqToEntity(this) > 4.5 * 4.5) return false;
        if (kind.weight <= 1) return true;
        if (kind.weight <= 3) return b.heavy || act == null && b.poise >= 9;
        return kind.weight == 4 && b.heavy && act == null;
    }

    /** Its poise is gone. */
    void shatter() {
        poise = 0;
        open = 0;
        had = false;
        broken = brokenFor = Math.round(kind.down * 20);
        foot.broke(kind.grand(), broken);
        // Down, and not frozen on its feet as well.
        held = 0;
        flinch = 0;
        drop();
        sound("hurt", .7f);
        Foes.tell(this, "broke", null);
        if (by != null) Deeds.tell(by, Deeds.BROKE, which());
        mind.brokenUp();
    }

    /** It has been finished and still lives: one to each time it goes down. */
    public void finished() {
        had = true;
        if (broken > 0) broken = foot.finished(kind.grand(), broken);
        held = 0;
    }

    /** Whether a finisher may begin: it is down, and has not had one yet. */
    public boolean open() {
        // We are told a little late, so the last two ticks are not offered.
        if (worldObj.isRemote) return kind.grand() && told() != null && told().broken >= .25f;
        return kind.grand() && broken > 0 && !had;
    }

    /** Knocked back from its own blow, by a parry. */
    void recoil(boolean perfect, EntityPlayer from) {
        double dx = posX - from.posX, dz = posZ - from.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), v = (perfect ? 8 : 5) / (1 + kind.weight * .4);
        boolean dragon = kind.way == Foe.Way.DRAGON;
        if (!dragon || perfect) drop();
        // Turning one of her blows aside is a thing to be proud of, but there is a great deal more of her behind it.
        if (foot.gives()) poise -= kind.poise * (perfect ? .6f : .33f) * (dragon ? .4f : 1);
        if (band != null) band.hammering = 0;
        poiseWait = 60;
        blows++;
        blowHard = perfect ? 1 : .7f;
        blowYaw = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - rotationYaw);
        legs.shove(dx / l * v, dz / l * v);
        flinch = dragon ? 0 : perfect ? 26 : 15;
        open = perfect ? 25 : 0;
        if (dragon && perfect && poise > 0) begin("reel");
        if (poise <= 0) {
            if (from instanceof EntityPlayerMP) by = (EntityPlayerMP) from;
            shatter();
        }
    }

    private void die(Blow b, double wx, double wz) {
        drop();
        // What it dies of, for how it goes down.
        Blow.Prime of = b.had != Blow.Prime.NONE ? b.had : b.prime != Blow.Prime.NONE ? b.prime : prime;
        prime = Blow.Prime.NONE;
        if (band != null) band.fell(this);
        if (mind.lastGasp(b)) return;
        EntityPlayerMP who = by != null ? by : b.from instanceof EntityPlayerMP ? (EntityPlayerMP) b.from : null;
        NBTTagCompound t = new NBTTagCompound();
        double force = Math.min(16, 3 + b.shove * .7 + (b.heavy ? 3 : 0) + (b.reckoning ? 5 : 0));
        t.setFloat("wx", (float) (wx * force));
        t.setFloat("wy", (float) (b.way == null ? 0 : b.way.yCoord * force) + 2.6f);
        t.setFloat("wz", (float) (wz * force));
        t.setBoolean("heavy", b.heavy || b.reckoning);
        t.setBoolean("reckoning", b.reckoning);
        t.setInteger("who", who == null ? -1 : who.getEntityId());
        t.setString("by", b.by);
        t.setString("part", b.part == null ? "" : b.part);
        t.setByte("prime", (byte) of.ordinal());
        if (b.at != null) {
            t.setDouble("ax", b.at.xCoord);
            t.setDouble("ay", b.at.yCoord);
            t.setDouble("az", b.at.zCoord);
        }
        Foes.tell(this, "fell", t);
        sound("die", 1);
        // Nobody races for it: whoever is near enough to have been in it is paid as well.
        if (who != null) for (EntityPlayer o : worldObj.playerEntities) if (o instanceof EntityPlayerMP && (o == who || o.getDistanceSqToEntity(this) < 40 * 40)) Foes.reward((EntityPlayerMP) o, this);
        if (who != null) Deeds.tell(who, Deeds.KILLED, which());
        Camps.fell(this, who);
        setDead();
    }

    String which() {
        return tag.isEmpty() ? kind.id : kind.id + "/" + tag;
    }

    /** 1 if it faces that way, -1 if it is behind it. */
    double facing(double x, double z) {
        double a = Math.toRadians(rotationYaw), l = Math.max(1e-6, Math.sqrt(x * x + z * z));
        return (-Math.sin(a) * x + Math.cos(a) * z) / l;
    }

    public void sound(String what, float pitch) {
        if (kind.way == Foe.Way.DRAGON) {
            // They are not chatty. Nobody that size cries out at every scratch.
            if (what.equals("attack") || what.equals("roar") || what.equals("breath") || what.equals("alert") || what.equals("hurt") && ticksExisted < quiet) return;
            quiet = ticksExisted + 45;
        }
        // Only the goblins have a cry of their own for running away.
        if (what.equals("flee") && !kind.voice.equals("goblin")) what = "hurt";
        // A giant's son, but he was brought up at a table.
        boolean deep = kind.id.equals("hald") && !what.equals("step");
        Foes.noise(worldObj, (deep ? "human" : kind.voice) + "." + what, posX, posY + height * .8, posZ, kind.weight >= 4 || kind.way == Foe.Way.RANGED && what.equals("attack") ? 2 : 1, pitch * (deep ? .66f : 1) * (.92f + rand.nextFloat() * .16f));
    }

    // ---- doing something

    /** Starts one of its moves. What it is aimed at is wherever the one it is fighting is. */
    void begin(Foe.Move m) {
        begin(m.act);
        act = Roles.act(look(), m.act, m.lunge);
        move = m;
        goesOn = mind.runs() && m.then != null && mind.likely(m);
        if (m.red) Foes.tell(this, "glint", null);
        sound(kind.voice.equals("wight") && m.act.equals("wail") ? "wail" : "attack", 1);
    }

    /** Starts something that hurts nobody: a taunt, a roar. */
    void begin(String name) {
        act = Roles.act(look(), name);
        move = null;
        goesOn = false;
        actTime = 0;
        struckUs = false;
        lunging = false;
    }

    /** What it has in its hand is heard going through the air, whether it finds anybody or not: the cry tells when he begins, this when it comes. */
    private void swings() {
        // A dragon's are in its body, a shot has its own, and a boar is all running.
        if (kind.way == Foe.Way.DRAGON || move.shot != null || kind.voice.equals("boar")) return;
        boolean teeth = kind.voice.equals("wolf") || kind.voice.equals("imp"), great = kind.weight >= 4;
        Foes.noise(worldObj, teeth ? "jaws" : great ? "swing.heavy" : "swing.light", posX, posY + height * .6, posZ, great ? 1.5f : .6f, (great ? .7f : 1.1f) * (.93f + rand.nextFloat() * .14f));
    }

    private void act() {
        float before = actTime;
        actTime += .05f * slow();
        lunge(before);
        if (move != null) {
            Entity at = mind.target;
            // It follows us round while it draws back, and is committed just before it lets go.
            float commit = move.settles(act.strike);
            if (at != null && actTime < commit) {
                // At where we shall be if we simply go on walking. Whoever stops, turns or throws himself aside is not there.
                double lead = kind.way == Foe.Way.DRAGON ? 0 : Math.min(.45, act.strike - actTime) * .9;
                double x = at.posX + Shots.goingX(at) * lead, z = at.posZ + Shots.goingZ(at) * lead;
                if (move.past > 0) {
                    // Not at us but by us, on the side of the hand that has the sword in it.
                    double dx = x - posX, dz = z - posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                    x += dz / l * move.past;
                    z -= dx / l * move.past;
                }
                turn(yawTo(x, z), move.track * slow());
            }
            if (before < act.strike && actTime >= act.strike) {
                swings();
                mind.strikes(move);
            }
            if (act == null || move == null) return;
            if (actTime >= act.strike && before < Math.max(act.spent, act.strike + .05f) && !struckUs && move.shot == null) {
                for (EntityPlayer p : worldObj.playerEntities) {
                    if (p instanceof EntityPlayerMP && reaches(p)) hit((EntityPlayerMP) p);
                    // One of us has turned it aside: there is no blow any more for the others to get in the way of.
                    if (act == null || move == null) return;
                }
                if (!struckUs && at instanceof EntityFoe && ((EntityFoe) at).against(this) && reaches((EntityFoe) at)) {
                    struckUs = true;
                    ((EntityFoe) at).take(towards((EntityFoe) at));
                }
                // A hammer comes down on whoever stands there, and not on one alone.
                if (struckUs && move.ring > 0) for (EntityFoe f : Foes.all()) if (f != at && f.against(this) && f.getDistanceSqToEntity(this) < move.ring * move.ring) f.take(towards(f));
                if (lure != null && lureLeft > 0 && getDistanceToEntity(lure) < act.reach + 1) {
                    struckUs = true;
                    lure.attackEntityFrom(DamageSource.causeMobDamage(this), move.harm);
                }
            }
        }
        if (act != null && actTime >= (goesOn && mind.goes(move) ? Math.min(act.end, act.spent + .3f) : act.end)) {
            Foe.Move was = move;
            act = null;
            move = null;
            lunging = false;
            mind.finished(was, goesOn);
        }
    }

    /** Goes forward as far as its body does in the time that has just gone by: through the air as far as it has to, on foot no further than up to us. */
    private void lunge(float before) {
        float now = act.moved(actTime), was = act.moved(before);
        lunging = Math.abs(now - was) > 1e-4f;
        if (!lunging) return;
        Entity at = mind.target;
        double much = now - was, a = Math.toRadians(rotationYaw), left = at == null || move == null ? 99 : Math.sqrt(Legs.sq(at.posX - posX, at.posZ - posZ)) - width / 2 - .3;
        if (act.flies()) {
            if (was == 0) leap = left > 40 ? 1 : Math.max(.45, Math.min(1.4, (left - .5) / Math.max(.5, act.moved(act.end))));
            much *= leap;
            // It comes down in front of us, not on our shoulders.
            much = Math.min(much, Math.max(0, left - .5));
        } else if (much > 0) {
            // Whoever has a face stays at arm's length: with a hat in our eyes there is nothing left to read.
            if (move == null || move.past == 0) much = Math.min(much, Math.max(0, left - clear()));
            if (!Ways.straight(worldObj, posX, posY, posZ, posX - Math.sin(a) * .8, posZ + Math.cos(a) * .8, 0, 1, true)) much = 0;
        }
        lungeX = -Math.sin(a) * much * 20;
        lungeZ = Math.cos(a) * much * 20;
    }

    /** How far its breast stays from ours. Whoever bends over us to strike needs a little more of it, and Hald's face is nowhere near. */
    private double clear() {
        if (mind instanceof Lord) return height > 2.4f && height < 3 ? 1.3 : .95;
        return height > 1.7f && height < 2.3f ? .95 : .4;
    }

    /** Whether the blow it is striking now would land on somebody: near enough, in front, level with it, and nothing in between. */
    private boolean reaches(EntityPlayer p) {
        if (ours || elsewhere() || p.isSpectator() || p.capabilities.disableDamage && !p.capabilities.isCreativeMode || !p.isEntityAlive()) return false;
        if (mind.touches(p)) return Ways.blow(worldObj, posX, posY + 2.5, posZ, p.posX, p.posY + 1, p.posZ);
        double dx = p.posX - posX, dz = p.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz) - .3;
        if (d > act.reach * kind.scale) return false;
        if (p.posY > posY + height + .5 || p.posY + p.height < posY - .6) return false;
        double a = Math.abs(MathHelper.wrapAngleTo180_float(yawTo(p.posX, p.posZ) - rotationYaw - mind.toward(move)));
        // Close to, a body is a wide thing to swing at.
        double more = Math.toDegrees(Math.atan2(.3, Math.max(.3, d + .3)));
        if (a > act.wide / 2 + more) return false;
        return Ways.blow(worldObj, posX, posY + Math.min(height * .7, 1.4), posZ, p.posX, p.posY + 1, p.posZ);
    }

    /** Whether these two have a quarrel. */
    boolean against(EntityFoe o) {
        return o != this && side != null && o.side != null && !side.equals(o.side);
    }

    private boolean reaches(EntityFoe o) {
        double dx = o.posX - posX, dz = o.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz) - o.width / 2;
        if (o.isDead || o.dying >= 0 || o.away || d > act.reach * kind.scale || o.posY > posY + height + .5 || o.posY + o.height < posY - .6) return false;
        return facing(dx, dz) > .4 && Ways.blow(worldObj, posX, posY + Math.min(height * .7, 1.4), posZ, o.posX, o.posY + o.height * .5, o.posZ);
    }

    private Blow towards(EntityFoe o) {
        Blow b = blow(move, among);
        b.poise *= among;
        double dx = o.posX - posX, dz = o.posZ - posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        b.way = new Vec3(dx / l, 0, dz / l);
        b.at = new Vec3(o.posX - dx / l * o.width / 2, o.posY + o.height * .6, o.posZ - dz / l * o.width / 2);
        return b;
    }

    private void hit(EntityPlayerMP p) {
        struckUs = true;
        Blow b = blow(move, 1);
        double dx = p.posX - posX, dz = p.posZ - posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        b.way = new Vec3(dx / l, 0, dz / l);
        b.at = new Vec3(p.posX - dx / l * .3, p.posY + 1.1, p.posZ - dz / l * .3);
        Blow.Outcome o = Combat.strike(p, b);
        mind.landed(o, b, p);
        if (o == Blow.Outcome.PARRIED) recoil(b.critical, p);
    }

    Blow blow(Foe.Move m, float much) {
        int hard = com.hoard.game.Hardness.now();
        Blow b = new Blow(this, m.harm * much * (hard == 0 ? .6f : hard == 1 ? 1 : 1.25f), m.poise, m.shove);
        b.unstoppable = m.red;
        b.heavy = m.harm >= 25;
        b.by = kind.id + " " + m.act;
        return b;
    }

    private int quiet;

    float yawTo(double x, double z) {
        return (float) Math.toDegrees(Math.atan2(-(x - posX), z - posZ));
    }

    /** Turns towards that way, no faster than this many degrees a second. */
    void turn(float to, float speed) {
        float d = MathHelper.wrapAngleTo180_float(to - rotationYaw), most = speed / 20;
        if (kind.way == Foe.Way.DRAGON) {
            heave(d, most);
            return;
        }
        // Eases in, so that heads and shoulders do not snap round.
        rotationYaw += MathHelper.clamp_float(d * .45f, -most, most);
    }

    /** How fast a great body is turning, in degrees a tick, and when it last wanted to. */
    private float spin;
    /** Degrees a tick it may turn at most: less while somebody is up against it, so that what he stands beside goes by no faster than he can walk. */
    float mayTurn = 99;
    private int spun;

    /** It gathers way and loses it again: tons do not start round, or stop, in a twentieth of a second. */
    private void heave(float d, float most) {
        most = Math.min(most, mayTurn);
        // Right behind it, left and right are as good as each other: it goes on the way it was going.
        if (Math.abs(d) > 130 && Math.abs(spin) > .6f && d * spin < 0) d = -d;
        float brakes = MathHelper.sqrt_float(1.5f * Math.abs(d)), wants = Math.signum(d) * Math.min(Math.min(most, brakes), Math.abs(d) * .4f);
        spin += MathHelper.clamp_float(wants - spin, -.95f, .95f);
        rotationYaw += spin;
        spun = ticksExisted;
    }

    /** Every tick for a dragon: what is left of its turning runs out by itself. */
    void coast() {
        if (spun == ticksExisted || spin == 0) return;
        spin = Math.abs(spin) < .3f ? 0 : spin * .62f;
        rotationYaw += spin;
    }

    // ---- one tick

    @Override
    public void onUpdate() {
        if (worldObj.isRemote) {
            // Moved about by whoever draws it: see client.Seen.
            ticksExisted++;
            if (hurtTime > 0) hurtTime--;
            return;
        }
        super.onUpdate();
        renderYawOffset = rotationYawHead = rotationYaw;
    }

    @Override
    public void onLivingUpdate() {
        if (worldObj.isRemote || isDead) return;
        if (dying >= 0) {
            dying += .05f;
            legs.stop();
            if (kind.way != Foe.Way.DRAGON && !away) legs.tick();
            mind.dying();
            return;
        }
        if (primeLeft > 0 && --primeLeft == 0) prime = Blow.Prime.NONE;
        if (chillLeft > 0) chillLeft--;
        if (lureLeft > 0 && (--lureLeft == 0 || lure.isDead)) {
            lure = null;
            lureLeft = 0;
        }
        if (stubborn > 0) stubborn--;
        if (steady > 0) steady--;
        if (temperWait > 0 && --temperWait == 0) temper = 0;
        foot.tick();
        if (held > 0) {
            held--;
            // Nobody holds one of the great ones still, least of all while the time it lies there is running out.
            if (kind.way != Foe.Way.DRAGON) return;
        }
        if (broken > 0) {
            if (--broken == 0) {
                poise = kind.poise;
                stubborn = 20;
                mind.upAgain();
            }
        } else if (poiseWait > 0) poiseWait--;
        else if (poise < kind.poise) poise = Math.min(kind.poise, poise + kind.poise / 40);
        if (flinch > 0) flinch--;
        if (open > 0) open--;
        if (kind.way == Foe.Way.THING) {
            if (act != null && (actTime += .05f) >= act.end) act = null;
            return;
        }
        if (rungs != null) {
            rung();
            return;
        }
        if (act != null) act();
        mind.tick();
        if (ours) makesWay();
        if (isDead || kind.way == Foe.Way.DRAGON) return;
        legs.tick();
        if (lands != null && onGround) {
            Runnable l = lands;
            lands = null;
            l.run();
        }
        if (!away) unbury();
    }

    /** Ticks its middle has been inside something. */
    private int buried;

    /** Nobody lives inside a hill. If somebody has been put there all the same, up he comes, and we want to hear about it. */
    private void unbury() {
        if (!Ways.solid(worldObj, posX, posY + height * .5, posZ)) {
            buried = 0;
            return;
        }
        if (++buried < 10) return;
        buried = 0;
        String was = which() + " was inside something at " + (int) Math.floor(posX) + " " + String.format("%.1f", posY) + " " + (int) Math.floor(posZ);
        int x = (int) Math.floor(posX), z = (int) Math.floor(posZ);
        for (int y = 1; y <= 24; y++) {
            int s = Ways.stand(worldObj, x, z, (int) Math.round(posY * 8) + y * 8, 1, 1, width > 1 ? 1 : 0, (int) Math.ceil(height));
            if (s == Ways.NO) continue;
            Hoard.LOG.warn("fault: " + was + ", lifted to " + s / 8.0);
            setPosition(x + .5, s / 8.0, z + .5);
            legs.still();
            return;
        }
        Hoard.LOG.warn("fault: " + was + ", with no way up; sent home");
        setPosition(homeX, homeY, homeZ);
        legs.still();
    }

    /** 0 to 1: how far down it still is. It gets up in the last third of a second. */
    float down() {
        return broken <= 0 ? 0 : Math.min(1, Math.min(broken / 8f, (brokenFor - broken + 1) / 4f));
    }

    // ---- what Minecraft would do to it and may not

    @Override
    public boolean attackEntityFrom(DamageSource s, float much) {
        if (worldObj.isRemote || isDead) return false;
        if (s == DamageSource.outOfWorld) {
            setDead();
            return true;
        }
        if (s.getEntity() instanceof EntityPlayerMP) {
            Blow b = new Blow(s.getEntity(), 10, 10, 4);
            b.melee = true;
            b.by = "hand";
            return Combat.strike(this, b) != Blow.Outcome.MISSED;
        }
        return false;
    }

    /** Minecraft sweeps up whatever has no health after a second. The great ones take longer than that, and what is left of them stays. */
    @Override
    protected void onDeathUpdate() {
        if (dying < 0) super.onDeathUpdate();
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void fall(float distance, float times) {
    }

    @Override
    public boolean isOnLadder() {
        return false;
    }

    @Override
    protected void playStepSound(net.minecraft.util.BlockPos p, net.minecraft.block.Block b) {
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    /** Where it is comes to the client by its own road. */
    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps, boolean jumped) {
    }

    @Override
    public void setVelocity(double x, double y, double z) {
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound t) {
        // Who lives where is known to Camps, which puts them back.
        return false;
    }

    @Override
    public void writeSpawnData(ByteBuf b) {
        ByteBufUtils.writeUTF8String(b, kind.id);
        b.writeBoolean(peace);
        b.writeBoolean(ours);
        ByteBufUtils.writeUTF8String(b, face);
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        become(ByteBufUtils.readUTF8String(b));
        mild = b.readBoolean();
        ours = b.readBoolean();
        face = ByteBufUtils.readUTF8String(b);
    }

    @Override
    public String getName() {
        return kind.name;
    }

    Told.State told(int tick) {
        Told.State s = new Told.State();
        s.tick = tick;
        s.x = posX;
        s.y = posY;
        s.z = posZ;
        s.yaw = rotationYaw;
        s.lookYaw = lookYaw;
        s.lookPitch = lookPitch;
        s.walked = walked;
        s.ground = onGround;
        s.wet = isInWater();
        s.held = held > 0;
        s.act = act;
        s.actTime = actTime;
        s.rate = slow();
        s.health = getHealth() / kind.health;
        s.poise = Math.max(0, poise / kind.poise);
        s.prime = prime;
        s.broken = down();
        s.open = Math.min(1, open / 5f);
        s.alert = aware ? elsewhere() && !ours ? .5f : 1 : mind.notice * .5f;
        s.mood = mood;
        s.guard = guard && flinch == 0 && broken == 0;
        s.aim = aim;
        s.blows = blows;
        s.blowHard = blowHard;
        s.blowYaw = blowYaw;
        s.lost = lost;
        s.extra = extra;
        s.dying = dying;
        return s;
    }
}
