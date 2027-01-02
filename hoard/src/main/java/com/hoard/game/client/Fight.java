package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Swings;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Fighter;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Armour;
import com.hoard.rpg.Charm;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovementInputFromOptions;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Our own part in a fight: what the keys mean at this moment, what the hands are in the middle of, and whom the blade has just touched. It
 * lives from frame to frame, not from tick to tick. What it decides it shows at once, and tells the server.
 */
public final class Fight {
    static final Fight I = new Fight();
    /** How long a press waits for its turn, and how long a press may last and still be a light blow. */
    private static final float WAITS = .38f, TAP = .13f;
    /** For how long a press may be down and still be a click. Most are about a tenth of a second. */
    private static final float CLICK = .2f;
    /** For how long after a bow is full it is a perfect shot. */
    static final float PERFECT = .24f;

    final Minecraft mc = Minecraft.getMinecraft();

    // ---- the weapon
    Move move;
    /** Seconds into it, at the weapon's own pace; how much of a blow it is; how long the hand still sticks in whoever it met. */
    float t, much = 1, stuck;
    private float lastT;
    int step = -1;
    private float idle = 9;
    private boolean landed, stepped, scraped, done;
    private final Set<Integer> touched = new HashSet<Integer>();
    /** Whom the blade has just reached, and when in the move it will be deep enough to feel it. */
    private final Map<EntityFoe, Float> reached = new HashMap<EntityFoe, Float>();
    /** This blow is a critical one whatever it meets; leaves this on whoever it meets; reaches so much further. */
    boolean sure;
    private Blow.Prime carry = Blow.Prime.NONE;
    private float further = 1;
    /** Drawn back for the heavy one, and for how long; what it was going to be if let go at once. */
    boolean drawing;
    float draw;
    private boolean full;
    private float defied = 1;
    private boolean attack, attackWas, fresh;
    /** The button has been down since there was a screen or a talk in the way: that press was meant for them. */
    private boolean shut;
    /** The very press that began this blow is still down. Any other press waits for its turn and never holds back a blow that is under way. */
    private boolean ours;
    /** The button has been down since a bow was first drawn with it. */
    private boolean bends;
    private float queued;
    /** Pressing in time, how well the blow under way rings for it, how many there have been, when it began and when the next may at the soonest. */
    private final com.hoard.rpg.Rhythm rhythm = new com.hoard.rpg.Rhythm();
    int ring;
    private int turn;
    private float began, freeAt = -9;
    /** The last press had none just before it. */
    boolean calm;
    float hitAt = -99, killedAt = -99;
    /** Where the moves start from. */
    final Hand right = new Hand(), left = new Hand();
    /** The bow: since the string was let go, and whether the next arrow is on it. */
    float loosed = 9;
    private boolean quick;
    /** Seconds for which everything is quicker. */
    float haste;
    /** Bolts waiting round our head, and until the next one. */
    int waiting;
    private float nextWaits;
    /** Who has been marked by going through them, and until when. */
    final Map<Integer, Float> marked = new HashMap<Integer, Float>();
    private final Map<Integer, Float> cut = new HashMap<Integer, Float>();
    private int cuts, cutTurn = -1;

    // ---- what only some weapons know
    /** Candlewright: how high the flame stands, 0 to 10, and since it was last fed. */
    float flame;
    private float fed;
    /** The Miller's Arm: how often round without stopping, and how fast it is each time. */
    private int turns;
    private static final float[] SPIN = {.6f, .8f, 1, 1.25f, 1.5f, 1.7f};
    /** Patience: how much of what they did to us goes back with it. */
    private float stored;
    /** Flint and Steel: when the last blow began, how many have been in time, and whether this one is. */
    private float beatAt = -9;
    private int beats;
    boolean onBeat;
    private boolean ticked;
    static final float BEAT = .34f;
    /** Fetch: when it last came home, when the button was last pressed, and how often one has caught it in time. */
    float homeAt = -9, pressedAt = -9;
    int catches;
    /** Chandelier: since the last one was lit. */
    private float lit = 9;
    /** Being carried along: blocks a tick, and for how many ticks more; whether that is on ice. */
    private double glideX, glideZ;
    private int glideFor;
    private boolean ice;

    // ---- the guard
    boolean guard;
    float guarded;
    private boolean useWas;
    /** When it was last asked for, and whether that has been answered already; whether the shield was away when it went up. */
    private float usedAt = -9;
    private boolean answered, bare;
    /** For how long the other end of a bow or a staff is still wanted. */
    private float stave;
    /** Seconds since it went up, since something struck it, and since a parry. */
    float guardFor, knocked = 9, parried = 9;
    float winded;

    // ---- our feet
    float slide = -1;
    /** Where the slide goes. */
    private double slideX, slideZ;
    /** Running, and how far into it we are, 0 to 1. It goes on, as Minecraft's does, until we stop going forward, whether the key is still down or not. */
    private boolean sprints, runWas, sneakWas, forwardWas, jumpWas, stepped2;
    float run;
    /** When forward was last pressed, since when nobody we run past counts twice, and when we last slid. */
    private float forwardAt = -9, brushedAt = -9, slidAt = -9;
    /** Out of breath: not again before there is a little of it back. */
    private boolean spent;
    /** He has begun to run and has not stopped going forward: after a blow he goes on with it, even if he only touched the key. */
    private boolean going;
    private final Set<Integer> through = new HashSet<Integer>();
    private double pushX, pushZ, feetX, feetZ;
    private double fell;
    private boolean grounded = true;
    float landedAgo = 9, landedHard, jumpedAt = -9, runs, low;
    /** Where we are being carried, or null. */
    double[] towed;
    /** Faster than the eye. */
    private boolean leaps;
    /** Whom the view is being brought round to, and for how long still. */
    private EntityFoe turnTo;
    private float turning;
    private int towedFor;
    double lift;

    // ---- the rest
    float dying = -1;
    /** Down on our knees, where a friend can still pull us up: seconds left, or -1; how far we are up already, 0 to 1, and who is at it; how long ago we last heard about it. */
    float kneels = -1, pulled;
    String puller = "";
    private float unheard;
    /** Seconds into changing weapons, or less than 0; what we see in our hand until it is out of sight. */
    float swap = -1;
    String shown = "";
    int swapTo;
    /** The weapon that was asked for in the middle of a blow, or -1. */
    private int wish = -1;
    float drink = -1;
    private boolean drinkWas, firstWas, secondWas, inspectWas, drunk;
    float inspect = -1;
    float hurtAgo = 9, hurtSide;
    float last;

    private Fight() {
    }

    static void register() {
        Keys.register();
        Mine.listen();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(I);
        Wire.onClient("struck", t -> I.struck(t));
        Wire.onClient("off", t -> Offs.off(t.getString("what"), t.getDouble("ax"), t.getDouble("ay"), t.getDouble("az"), t.getInteger("on")));
        Wire.onClient("die", t -> I.die());
        Wire.onClient("wake", t -> I.wake());
        Wire.onClient("stay", t -> com.hoard.game.client.ui.Glass.say(t.getBoolean("sea") ? "There is no hearth out here." : "Not while something is after me."));
        Wire.onClient("down", t -> I.down(t));
        Wire.onClient("raised", t -> I.raised());
        Wire.onClient("luck", t -> I.luck());
    }

    Weapon weapon() {
        return Mine.KIT.weapon();
    }

    /** How fast the hands are. */
    float pace() {
        Weapon w = weapon();
        float k = move == null ? w.pace : w.pace(move);
        if (move != null && move.weapon != null) {
            if (w.is("candlewright")) k = 1 + .035f * flame;
            else if (w.is("miller")) k = t < move.open ? SPIN[Math.min(5, turns)] : .8f;
        }
        return k * (haste > 0 ? 1.28f : 1);
    }

    /** How far this one goes just now. */
    double reach(Move m) {
        return weapon().reach(m) * further * (weapon().is("candlewright") ? 1 + .045f * flame : 1);
    }

    boolean knows(Skill s) {
        return Mine.KIT.knows(s);
    }

    boolean wears(Charm c) {
        return Mine.KIT.wears(c);
    }

    float drawn() {
        return !drawing ? 0 : weapon().is("kitestring") ? .30f + .16f * nextWaits / .1f : weapon().is("threestring") ? Math.min(1, draw / SNAP) : Math.min(1, draw / weapon().full());
    }

    /** A bow held at its best moment. */
    boolean perfect() {
        return drawing && weapon().family == Family.BOW && full && (weapon().is("longwait") || draw < weapon().full() + PERFECT);
    }

    boolean sprinting() {
        return sprints;
    }

    boolean sliding() {
        return slide >= 0;
    }

    /** Head down and going: one gets under things like that. */
    boolean low() {
        return slide >= 0 || sprints;
    }

    private void clear() {
        move = null;
        drawing = guard = false;
        step = -1;
        slide = swap = drink = inspect = wish = -1;
        sprints = spent = going = bends = false;
        stave = 0;
        run = 0;
        dying = kneels = -1;
        winded = queued = haste = turning = 0;
        pushX = pushZ = 0;
        towed = null;
        waiting = turns = beats = catches = glideFor = 0;
        flame = stored = down = 0;
        put = false;
        shown = "";
        marked.clear();
        cut.clear();
        reached.clear();
        Feel.clear();
        Fx.clear();
        Flights.clear();
        Spells.clear();
        Reckon.clear();
        Mine.clear();
    }

    // ---- every frame

    /** Before anybody is put on the stage: how much time has gone by. */
    void begin() {
        Feel.begin();
    }

    /** After everybody is on it: we strike, and are drawn. */
    void frame(Stage s) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        Flights.s = s;
        Feel.walk(s, p);
        float dt = Feel.dt;
        low += ((slide >= 0 ? .75f : p.isSneaking() && !Pup.riding() ? .42f : 0) - low) * (1 - (float) Math.exp(-Feel.real * (p.isSneaking() ? 10 : 16)));
        s.y -= low;
        if (turning > 0 && turnTo != null) {
            turning -= Feel.real;
            face(p, turnTo, .3f);
        }
        // What is clicked meanwhile is not owed to anybody afterwards.
        if (Reckon.on() || Pup.riding() || dying >= 0) {
            sawDown = downs;
            sawUp = ups;
            attackWas = Keys.down(mc.gameSettings.keyBindAttack);
        }
        if (Reckon.on()) Reckon.frame(s, p, dt);
        else keys(s, p, dt);
        advance(s, p, dt);
        Spells.frame(s, p, dt);
        Flights.step(dt);
        Fx.step(dt);
        Hands.I.frame(s, this, dt);
        marks(s);
        Flights.set(s);
        Spells.set(s);
        Fx.set(s);
        if (dying >= 0) fall(s);
        Feel.view(s);
        Reckon.view(s);
    }

    /** How often the button went down and up by Minecraft's own count, and how often we noticed. */
    private int downs, ups, sawDown, sawUp;
    private float restful;

    /**
     * Where a frame takes longer than a click, looking at the button once a frame sees one long press where there were three short ones, or
     * nothing at all. What was missed is made up for, one a frame.
     */
    private boolean clicked(boolean down, float dt) {
        restful = down || attackWas ? 0 : restful + dt;
        if (!Keys.free() || restful > .4f) {
            sawDown = downs;
            sawUp = ups;
        } else if (down && attackWas && ups > sawUp) down = false;
        else if (!down && !attackWas && downs > sawDown) down = true;
        if (down && !attackWas) sawDown++;
        if (!down && attackWas) sawUp++;
        return down;
    }

    private void keys(Stage s, EntityPlayerSP p, float dt) {
        // On our dragon's back its teeth and its breath are what the hands command.
        boolean rides = Pup.riding();
        boolean pressed = Keys.down(mc.gameSettings.keyBindAttack);
        if (!Keys.free() || rides) shut = true;
        else if (!pressed) shut = false;
        if (shut) {
            sawDown = downs;
            sawUp = ups;
        }
        attack = !rides && clicked(pressed && !shut, dt);
        boolean use = !rides && Keys.down(mc.gameSettings.keyBindUseItem), sneakKey = !rides && Keys.down(Keys.SNEAK), drinkKey = Keys.down(Keys.DRINK);
        boolean first = Keys.down(Keys.FIRST), second = Keys.down(Keys.SECOND), look = Keys.down(Keys.INSPECT), jump = !rides && Keys.down(mc.gameSettings.keyBindJump);
        if (dying >= 0) {
            attackWas = attack;
            sprint(false);
            return;
        }
        if (Candle.held()) {
            // Four feet of candle and two hands to hold it: no blade, no shield, no flask, no spell. The button that strikes sets it down.
            if (attack && !attackWas) Candle.letGo(p);
            // One that has gone out is only in the way of somebody in a hurry.
            if (Keys.down(Keys.SPRINT) && p.movementInput.moveForward > 0 || drinkKey && !drinkWas || use && !useWas) Candle.stow();
            queued = 0;
            fresh = ours = bends = false;
            if (drawing || move != null) stop();
            if (guard) guard(false, false);
            feet(p, rides, sneakKey);
            attackWas = attack;
            useWas = use;
            sneakWas = sneakKey;
            jumpWas = jump;
            drinkWas = drinkKey;
            firstWas = first;
            secondWas = second;
            inspectWas = look;
            return;
        }
        Family family = weapon().family;
        if (attack && !attackWas) {
            // After the contact it waits for as long as the blow still takes, however slow the weapon is.
            queued = move != null && !move.falls && t >= move.strike ? Math.max(WAITS, (move.open - t) / pace() + Math.max(0, stuck) + .1f) : WAITS;
            fresh = true;
            calm = Feel.now() - pressedAt > .3f;
            pressedAt = Feel.now();
            if (move != null) rhythm.press(com.hoard.rpg.Rhythm.of(weapon()), (t - move.open) / pace(), Math.min(.04f, Feel.real));
        }
        if (!attack) fresh = ours = bends = false;
        if (first && !firstWas) swap(0);
        if (second && !secondWas) swap(1);
        if (wish >= 0 && (move == null || t >= move.spent)) swap(wish);
        if (drinkKey && !drinkWas && drink < 0 && Mine.KIT.flasks > 0 && Mine.health() < Mine.maxHealth() - .5f) {
            drink = 0;
            drunk = false;
            Noises.near("drink", 1, 1);
        } else if (drinkKey && !drinkWas && drink < 0) Noises.near("ui.deny", .7f, Mine.KIT.flasks > 0 ? 1 : .8f); // none left, or nothing to mend
        if (look && !inspectWas && move == null && !drawing && !guard) inspect = 0;
        if (jump && !jumpWas) {
            if (p.onGround) jumpedAt = Feel.now();
            else if (knows(Skill.AIRSTEP) && !stepped2 && !p.isInWater()) airstep(p);
        }

        feet(p, rides, sneakKey);

        // A guard that is only still held does not throw away the blow that was struck out of it: it has to be asked for anew, or come back after.
        boolean press = use && !useWas, early = move != null && t < move.strike * .7f;
        if (press) {
            usedAt = Feel.now();
            answered = false;
        }
        // With both buttons down the one that went down last is meant, where a blow is worked by holding.
        boolean holds = attack && lasts(weapon()) && (!use || pressedAt > usedAt);
        boolean may = winded <= 0 && swap < 0 && (move == null || t >= move.spent || early) && (drink < 0 || drunk) && !Spells.busy();
        stave = press ? .25f : Math.max(0, stave - Feel.real);
        if (family == Family.BOW || family == Family.STAFF) {
            // No shield, but the other end of whatever we hold; and it will turn a blow if it is in time. It breaks off a draw, and waits for an arrow that is just leaving.
            if (stave > 0 && may && (move == null || t >= move.open || !move.id.equals(family == Family.BOW ? "bow.stave" : "staff.shove"))) {
                stave = 0;
                play(Moves.of(family == Family.BOW ? "bow.stave" : "staff.shove"), 1);
                guard(true, false);
            } else if (guard && (move == null || t > move.spent)) guard(false, false);
        } else if (use && !guard && may && (press || !drawing && !early && !holds && queued <= 0)) guard(true, true);
        else if (guard && (!use || winded > 0)) guard(false, true);
        else if (guard && bare && !Flights.out("shield")) {
            bare = false;
            tell(true);
        }

        // What is worked by holding goes on when a blow has broken it off, without being asked again; and a bow is drawn again from the beginning.
        if ((holds || bends && family == Family.BOW && !use && !weapon().is("threestring")) && !guard && move == null && !drawing && winded <= 0) queued = Math.max(queued, .12f);
        if (queued > 0) {
            queued -= dt;
            if (Reckon.ready(p) && swap < 0 && (move == null || t >= move.strike)) {
                queued = 0;
                fresh = false;
                Reckon.begin(s, p);
            } else if (ready()) strike(p);
        }
        if (drawing && !attack) {
            // A screen, somebody who begins to speak, or the back of our dragon has not let go of anything.
            if (Keys.free() && !rides) let(p);
            else stop();
        }
        candles(p);

        attackWas = attack;
        useWas = use;
        sneakWas = sneakKey;
        jumpWas = jump;
        drinkWas = drinkKey;
        firstWas = first;
        secondWas = second;
        inspectWas = look;
    }

    private static boolean lasts(Weapon w) {
        return w.is("miller") || w.is("snuffer") || w.is("chandelier") || w.is("dowser") || w.is("kitestring");
    }

    /** Whether the hands may begin something new. */
    private boolean ready() {
        return !drawing && (move == null ? Feel.now() >= freeAt || killed() || parried < .75f : t >= move.open || killed() && t >= move.spent) && swap < 0 && (drink < 0 || drink > .55f) && !Spells.busy();
    }

    /** With "And Another Thing", just after a kill. */
    private boolean killed() {
        return knows(Skill.FOLLOW) && Feel.now() - killedAt < 1.1f;
    }

    private static String named(Family f) {
        return f.name().toLowerCase(Locale.ROOT);
    }

    /** What a press means just now. */
    private void strike(EntityPlayerSP p) {
        queued = 0;
        Weapon w = weapon();
        Family f = w.family;
        if (guard) guard(false, true);
        if (f == Family.BOW || w.is("dowser")) {
            drawing = true;
            bends = attack && f == Family.BOW;
            draw = !quick || w.is("dowser") || w.is("kitestring") || w.is("threestring") ? 0 : w.is("poacher") ? w.full() - .1f : w.full() * (w.is("longwait") ? .5f : .85f);
            quick = full = false;
            inspect = drink = -1;
            Hands.I.hold(right, left);
            Hands.I.fresh();
            if (f == Family.BOW && !w.is("kitestring")) {
                if (w.is("longwait")) Noises.arm(w.id, "wind", 0, 1, pace());
                else Noises.near("bow.draw", 1, w.is("threestring") ? 1.5f : w.pace);
            }
            return;
        }
        if (f == Family.STAFF) {
            List<Move> chain = Moves.chain(w);
            step = w.is("chandelier") ? Math.min(6, waiting) : idle < .6f || move != null ? (step + 1) % chain.size() : 0;
            in(chain.get(step), 1, chain.size(), move != null || idle < .6f);
            return;
        }
        String n = named(f);
        double height = p.posY - floor(p);
        if (parried < .75f && knows(Skill.RIPOSTE)) {
            parried = 9;
            play(Moves.of(f == Family.SWORD ? "sword.riposte" : n + ".heavy"), 1.15f);
            sure = true;
            return;
        }
        if (!p.onGround && !p.isInWater() && w.is("longdrop")) {
            // What goes up with it comes down with it.
            step = 1;
            in(Moves.of("longdrop.2"), 1, 2, true);
            p.motionY = Math.min(p.motionY, -.55);
            Noises.arm(w.id, "fall", 0, 1, 1);
            return;
        }
        if (!p.onGround && !p.isInWater()) {
            if (Feel.now() - jumpedAt < .22f && knows(Skill.LAUNCH)) {
                play(Moves.of(n + ".launch"), 1);
                p.motionY = Math.max(p.motionY, .58);
                return;
            }
            if (knows(Skill.PLUNGE) && p.rotationPitch > 25 && height > .7) {
                play(Moves.of(n + ".plunge"), 1);
                p.motionY = Math.min(p.motionY, -.85);
                Noises.near("swing.heavy", 1, .8f);
                return;
            }
        }
        if (runs > 3 && knows(Skill.STRIDE)) {
            runs = 0;
            play(Moves.of(n + ".dashcut"), 1.5f);
            push(-Math.sin(Math.toRadians(p.rotationYaw)) * 2.4, Math.cos(Math.toRadians(p.rotationYaw)) * 2.4);
            return;
        }
        if (run > .6f && knows(Skill.DASHCUT) && p.onGround) {
            run = 0;
            play(Moves.of(n + ".dashcut"), 1);
            return;
        }
        if (f == Family.KNIVES) {
            EntityFoe e = ahead(p, 3.4);
            if (e != null && marked.containsKey(e.getEntityId()) && behind(p, e) && !(w.is("wasps") && Flights.away(0))) {
                marked.remove(e.getEntityId());
                play(Moves.of("knives.open"), 1);
                sure = true;
                return;
            }
        }
        List<Move> chain = Moves.chain(w);
        boolean on = killed(), goes = idle < .55f || move != null;
        step = goes ? (step + 1) % chain.size() : 0;
        float much = 1;
        if (w.is("fetch")) {
            if (Flights.out("shield")) {
                // Nothing left but a short blade, and nothing in front of us.
                play(Moves.of(step % 2 == 0 ? "fetch.jab.1" : "fetch.jab.2"), 1);
                return;
            }
            catches = calm && Feel.now() - homeAt < .2f ? Math.min(5, catches + 1) : 0;
            step = 0;
            much = 1 + .18f * catches;
        } else if (w.is("wasps")) {
            step = !Flights.away(0) && (step != 1 || Flights.away(1)) ? 0 : !Flights.away(1) ? 1 : -1;
            if (step < 0) {
                // Both are out. The press waits for the first of them.
                queued = .1f;
                step = 1;
                return;
            }
        } else if (w.is("longdrop")) step = 0;
        else if (w.is("miller")) turns = goes ? turns + 1 : 0;
        else if (w.is("flintsteel")) {
            float gap = Feel.now() - beatAt;
            onBeat = gap > .27f && gap < .43f;
            if (onBeat) beats++;
            else {
                // Too fast is only too fast. It is the one who tried and was late who hears about it.
                if (gap >= .43f && gap < 1) Noises.arm(w.id, "miss", 0, .6f, 1);
                beats = 0;
            }
            beatAt = Feel.now();
            ticked = false;
            much = onBeat ? 1.7f : 1;
        }
        in(chain.get(step), much, chain.size(), goes);
        ours = attack;
        if (w.is("candlewright")) this.much = 1 + .08f * flame;
        if (w.is("flintsteel") && onBeat && step == 2) carry = Blow.Prime.BURNING;
        if (w.is("floe") && step == 2) carry = Blow.Prime.CHILLED;
        if (w.is("patience")) Noises.arm(w.id, "raise", 0, 1, 1);
        if (on) {
            killedAt = -99;
            further = 1.35f;
            if (!w.is("patience") && !w.is("longdrop")) t = lastT = move.strike * .45f;
            push(-Math.sin(Math.toRadians(p.rotationYaw)) * .8, Math.cos(Math.toRadians(p.rotationYaw)) * .8);
        }
        if (w.is("squire") && step == 2) push(-Math.sin(Math.toRadians(p.rotationYaw)) * .7, Math.cos(Math.toRadians(p.rotationYaw)) * .7);
    }

    /** One of the row, and whether it was asked for in time. */
    private void in(Move m, float much, int of, boolean goes) {
        com.hoard.rpg.Rhythm.Beat b = com.hoard.rpg.Rhythm.of(weapon());
        int r = rhythm.begin(b, step, of, goes);
        play(m, much);
        if (r == 0) return;
        ring = r;
        // What leaves the hand takes it along.
        if (!m.family.melee()) this.much *= 1 + b.more(r);
        Hands.I.glint();
        Noises.near("true", .5f + .15f * r, r == 1 ? 1 : r == 2 ? 1.1225f : 1.3348f);
        Feel.kick(0, 0, r * .25f);
    }

    /** The Chandelier goes when all seven are lit, or when nobody lights any more. */
    private void candles(EntityPlayerSP p) {
        lit += Feel.dt;
        if (waiting == 0 || !weapon().is("chandelier") || Flights.releasing()) return;
        if (waiting < 7 && (lit < .40f || attack || move != null && t < move.spent)) return;
        Noises.arm("chandelier", "all", 0, 1, 1);
        Feel.kick(0, -.5f * waiting * .3f, 0);
        Flights.release(p);
    }

    /** Carries us so many blocks in so many ticks. */
    void glide(double x, double z, int ticks, boolean onIce) {
        glideX = x / ticks * .454;
        glideZ = z / ticks * .454;
        glideFor = ticks;
        ice = onIce;
    }

    /** Whether we stand where it cannot see us. */
    static boolean behind(Entity p, EntityFoe e) {
        double yaw = Math.toRadians(e.renderYawOffset), dx = p.posX - e.posX, dz = p.posZ - e.posZ, l = Math.max(.01, Math.sqrt(dx * dx + dz * dz));
        return (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / l < .1;
    }

    /** Whom this blow has touched already. */
    Set<Integer> met() {
        return touched;
    }

    /** There, at once, facing them. */
    void leap(double x, double y, double z, EntityFoe to) {
        tow(x, y + .8, z);
        leaps = true;
        turnTo = to;
        turning = .16f;
    }

    /** The guard goes down because the hand is wanted elsewhere. */
    void lower() {
        guard(false, false);
    }

    void play(Move m, float much) {
        Hands.I.hold(right, left);
        move = m;
        this.much = much;
        t = lastT = 0;
        ring = 0;
        turn++;
        began = Feel.now();
        freeAt = -9;
        stuck = 0;
        landed = stepped = scraped = done = sure = false;
        carry = Blow.Prime.NONE;
        further = 1;
        touched.clear();
        reached.clear();
        drawing = ours = false;
        idle = 0;
        drink = inspect = -1;
        Hands.I.fresh();
    }

    void stop() {
        if (move == null && !drawing) return;
        Hands.I.hold(right, left);
        Hands.I.fresh();
        move = null;
        drawing = false;
    }

    /** The button is up, and what was drawn back goes. */
    private void let(EntityPlayerSP p) {
        Family f = weapon().family;
        Weapon w = weapon();
        float k = Math.min(1, draw / w.full());
        // Three String goes by itself as soon as it can; the beam burns for a moment at least.
        if (w.is("threestring") || w.is("dowser") && draw < .28f) return;
        if (w.is("kitestring")) {
            drawing = false;
            loosed = 0;
            return;
        }
        if (f == Family.BOW) {
            if (draw < .08f) return;
            boolean best = perfect();
            drawing = false;
            Flights.arrow(p, k, best);
            loosed = 0;
            if (w.is("longwait")) shoved(p, best ? -.9 : -.3);
            if (best) {
                Feel.kick(0, w.is("longwait") ? -3.4f : -1.1f, .8f);
                if (w.is("longwait")) Feel.rattle(.4f);
                Feel.nudge(0, 0, .05f);
                Feel.punch = Math.max(Feel.punch, .25f);
            } else Feel.kick(0, -.5f * k, 0);
            play(Moves.of(best ? "bow.perfect" : "bow.loose"), 1);
            stepped = true;
            Noises.arm(w.id, best && w.is("poacher") ? "perfect" : "loose", 0, 1, 1);
            return;
        }
        if (f == Family.STAFF) {
            drawing = false;
            if (w.is("crook")) {
                if (draw > .2f) play(Moves.of("crook.hook"), 1);
                return;
            }
            Flights.release(p);
            Hands.I.hold(right, left);
            Hands.I.fresh();
            return;
        }
        drawing = false;
        float more = defied * (1 + (full ? .1f : 0));
        defied = 1;
        if (w.is("candlewright")) more *= .8f + .06f * flame;
        play(w.is("fetch") && Flights.out("shield") ? Moves.of("fetch.jab.1") : Moves.heavy(w), (.72f + .38f * k) * more);
        // The ice itself chills, and it is through them before it is in the ground.
        if (w.is("floe") && p.onGround) carry = Blow.Prime.CHILLED;
        step = -1;
    }

    private void advance(Stage s, EntityPlayerSP p, float dt) {
        float real = Feel.real;
        idle = move == null && !drawing ? idle + dt : 0;
        winded = Math.max(0, winded - dt);
        haste = Math.max(0, haste - dt);
        loosed += dt;
        if (!drawing && nextWaits > 0) nextWaits -= dt;
        guarded += ((guard ? 1 : 0) - guarded) * (1 - (float) Math.exp(-dt * (guard ? 26 : 13)));
        guardFor = guard ? guardFor + dt : 0;
        knocked += dt;
        parried += dt;
        hurtAgo += dt;
        landedAgo += dt;
        for (int i = 0; i < Mine.REST.length; i++) Mine.REST[i] = Math.max(0, Mine.REST[i] - dt);
        for (Iterator<Float> i = marked.values().iterator(); i.hasNext(); ) if (i.next() < Feel.now()) i.remove();
        if (runs > 1 && !com.hoard.game.client.ui.Choices.knows("sprint")) com.hoard.game.client.ui.Choices.learned("sprint");
        runs = sprints && p.onGround ? runs + dt : p.onGround ? Math.max(0, runs - dt * 4) : runs;
        if (slide >= 0) slide += dt;
        run = sprints ? Math.min(1, run + dt * 5) : Math.max(0, run - dt * 4);
        if (run > .5f || slide >= 0) brush(p);
        feetX = p.posX;
        feetZ = p.posZ;
        if (inspect >= 0 && ((inspect += dt) > 3.2f || move != null || drawing || guard || swap >= 0)) inspect = -1;
        if (drink >= 0) {
            drink += dt;
            if (drink > .5f && !drunk) {
                drunk = true;
                Wire.toServer("drink", null);
                Feel.flash(.5f, 1, .6f, .12f, .25f);
                if (wears(Charm.KETTLE)) Offs.off("kettle", p.posX, p.posY + 1, p.posZ, -1);
            }
            if (drink > .85f) drink = -1;
        }
        if (move != null || drawing || guard || attack || Spells.busy()) drawn(true);
        // For a talk as well: down out of the picture, and up again when it is over.
        down = put || Candle.held() || com.hoard.game.client.ui.Hold.on() ? Math.min(1, down + dt * 4) : Math.max(0, down - dt * 9);
        if (swap >= 0) {
            swap += dt;
            if (swap > .13f && !shown.equals(Mine.KIT.hand[swapTo])) {
                shown = Mine.KIT.hand[swapTo];
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("to", swapTo);
                Wire.toServer("swap", tag);
                Mine.KIT.held = swapTo;
                Noises.near("ui.equip", .5f, 1.1f);
                Noises.arm(shown, "draw", 0, 1, 1);
            }
            if (swap > .34f) swap = -1;
        } else if (!shown.equals(Mine.KIT.hand[Mine.KIT.held])) {
            shown = Mine.KIT.hand[Mine.KIT.held];
            stop();
        }
        if (weapon().is("flintsteel") && !ticked && Feel.now() - beatAt > BEAT - .04f) {
            ticked = true;
            // Now.
            Hands.I.glint();
            Noises.arm("flintsteel", "tick", 0, .4f, 1);
        }
        fed += dt;
        if (flame > 0 && fed > 1.3f) {
            flame = Math.max(0, flame - dt * 5);
            if (flame == 0) Noises.arm("candlewright", "out", 0, .5f, 1);
        }
        if (move == null) turns = turns > 0 && idle > .55f ? 0 : turns;
        if (drawing) hold(s, p, dt);
        if (move == null || Reckon.on()) return;
        // Stuck in somebody: the hand stays while the world goes on, then drags itself through.
        if (stuck > 0) {
            stuck -= real;
            return;
        }
        Move m = move;
        lastT = t;
        t += dt * pace();
        Weapon mine = weapon();
        List<Move> own = Moves.chain(mine);
        boolean chain = step >= 0 && step < own.size() && m == own.get(step), again = mine.is("miller") || mine.is("chandelier") || mine.is("snuffer");
        // Held down, these go on by themselves.
        if (again && chain && attack && t >= m.open - .05f) queued = Math.max(queued, .12f);
        // A quick one strikes at once and is drawn back only afterwards; a slower one waits a moment to see whether this is a click at all.
        boolean quickly = chain && own.get(0).strike < .08f;
        if (ours && attack && chain && !again && !m.falls && !(mine.is("wasps") && Flights.away(1)) && m.family.melee() && (quickly ? t >= m.open : !landed && t >= m.strike * .8f)) {
            boolean click = Feel.now() - pressedAt < (quickly ? CLICK + .04f : CLICK);
            if (click && !quickly) {
                t = m.strike * .8f;
                return;
            }
            if (!click) {
                Hands.I.hold(right, left);
                Hands.I.fresh();
                drawing = true;
                Wire.toServer("wind", null);
                // Patience has been on its way up for most of a second already, and does not begin again.
                draw = quickly ? 0 : Math.max(0, t - CLICK);
                full = false;
                defied = m.id.equals("patience.1") ? much : 1;
                move = null;
                return;
            }
        }
        if (mine.is("crook") && chain && attack && queued <= 0 && t >= m.open && Feel.now() - pressedAt > CLICK) {
            Hands.I.hold(right, left);
            Hands.I.fresh();
            drawing = true;
            draw = 0;
            full = false;
            move = null;
            return;
        }
        if (m.falls) {
            if (t < 8) {
                p.motionY = Math.max(-1.6, p.motionY - dt * 2.2);
                if (t > .3f) t = .3f;
                Hands.I.falling(p);
                if (!p.onGround && !p.isInWater()) {
                    if (t > .1f && m.weapon == null) sweep(s, p, m);
                    return;
                }
                t = lastT = 9;
                arrive(p, m);
            }
        }
        if (!stepped && t >= m.strike * .8f) {
            stepped = true;
            stepIn(p, m);
            Swings.Swing w = Swings.of(m.id);
            if (!m.falls && !(mine.is("fetch") && m.reach > 10) && !mine.is("wasps")) Noises.arm(mine.id, m.heavy ? "heavy" : "swing", w == null || Math.abs(w.yaw) < .3f ? 0 : w.yaw < 0 ? -1 : 1, 1, (mine.is("miller") || mine.is("candlewright") ? pace() : 1) * (.96f + Fx.R.nextFloat() * .08f));
        }
        // What goes into the ground bursts it when it is there, at the end of the stroke, and not before the blade has been through everybody: see below.
        boolean ground = m.id.equals("great.heavy") || m.id.equals("gatekeeper.2") || m.id.equals("woodsplitter.2") || m.id.startsWith("patience.");
        if (!done && !ground && t >= (m.family.melee() ? (m.strike + m.spent) / 2 : m.spent)) {
            done = true;
            leave(s, p, m);
        }
        // The Heron does not stay to see what it did.
        if (mine.is("heron") && m.weapon != null && lastT < m.spent + .02f && t >= m.spent + .02f) shoved(p, m.heavy ? -1.2 : m.step > .6f ? -.9 : -.75);
        boolean flies = m.family == Family.BOW && !m.id.endsWith("stave") || m.family == Family.STAFF && !m.id.endsWith("shove") || mine.is("fetch") && m.reach > 10 || (chain || m.id.equals("knives.heavy")) && mine.is("wasps");
        if (!flies && t >= m.strike && lastT < m.spent + .03f) sweep(s, p, m);
        if (!done && ground && t >= m.spent) {
            done = true;
            leave(s, p, m);
        }
        if (t >= m.end) {
            if (mine.is("miller") && turns > 3) shoved(p, .7);
            turns = 0;
            move = null;
            idle = 0;
        }
    }

    /** With the button still down: a heavy blow drawn back, a bow drawn, a staff burning. */
    private void hold(Stage s, EntityPlayerSP p, float dt) {
        Weapon w = weapon();
        float full = w.full();
        draw += dt * pace();
        if (w.family.melee() && draw > TAP || w.is("longwait")) Feel.wide = Math.min(Feel.wide, (w.is("longwait") ? -14 : -4) * drawn());
        if (w.is("dowser")) {
            Flights.beam(s, p, dt);
            Noises.arm(w.id, "beam", 0, 1, 1);
            return;
        }
        if (w.is("kitestring")) {
            // One stitch after another.
            if ((nextWaits -= dt * pace()) > 0) return;
            nextWaits += .1f;
            Flights.dart(p);
            Noises.arm(w.id, "loose", 0, .8f, .96f + Fx.R.nextFloat() * .1f);
            Feel.kick(Fx.R.nextBoolean() ? .16f : -.16f, -.16f, 0);
            return;
        }
        if (w.is("threestring")) {
            if (draw < SNAP) return;
            drawing = false;
            Flights.fan(p);
            loosed = 0;
            play(Moves.of("threestring.1"), 1);
            stepped = true;
            Noises.arm(w.id, "loose", 0, 1, 1);
            Feel.kick(0, -2.4f, 1.2f);
            Feel.nudge(0, 0, .14f);
            Feel.rattle(.24f);
            shoved(p, -1.4);
            return;
        }
        if (!this.full && draw >= full) {
            this.full = true;
            if (w.is("longwait")) Noises.arm(w.id, "ready", 0, 1, 1);
            else if (w.family == Family.BOW) Noises.near("bow.ready", 1, 1);
            else Noises.near("focus.full", .5f, 1.5f);
            Hands.I.glint();
        }
        // Time holds its breath with us.
        if (w.is("longwait") && this.full && draw > full + .1f) Feel.slow(.4f, .12f, .1f);
    }

    /** How long Three String takes to be drawn, which nobody has to wait for. */
    private static final float SNAP = .15f;

    /** Pushed along the way we look, or back from it. */
    private void shoved(EntityPlayerSP p, double far) {
        double yaw = Math.toRadians(p.rotationYaw);
        if (p.onGround || far < 0) push(-Math.sin(yaw) * far, Math.cos(yaw) * far);
    }

    /** Brings our eyes round to somebody. */
    static void face(EntityPlayerSP p, EntityFoe e, float much) {
        face(p, e.posX, e.posY + e.height * .62, e.posZ, much);
    }

    static void face(EntityPlayerSP p, double x, double y, double z, float much) {
        double dx = x - p.posX, dy = y - p.posY - p.getEyeHeight(), dz = z - p.posZ;
        float yaw = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.rotationYaw), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))) - p.rotationPitch;
        float k = 1 - (float) Math.exp(-Feel.real * 60 * much);
        p.rotationYaw += yaw * k;
        p.rotationPitch += pitch * k;
        p.prevRotationYaw += yaw * k;
        p.prevRotationPitch += pitch * k;
    }

    // ---- what a move does besides cutting

    private void leave(Stage s, EntityPlayerSP p, Move m) {
        Weapon w = weapon();
        double yaw = Math.toRadians(p.rotationYaw), ax = -Math.sin(yaw), az = Math.cos(yaw);
        if (w.is("fetch") && m.reach > 10) Flights.shield(s, p, m, much, catches);
        if (w.is("wasps") && m.weapon != null) Flights.bee(p, m);
        if (w.is("candlewright") && m.id.equals("candlewright.heavy")) {
            if (flame >= 2) Flights.wave(p, m, .25f + .19f * flame, flame);
            Noises.arm(w.id, "flare", 0, .5f + flame * .05f, 1);
            flame = 0;
        }
        if (w.is("gatekeeper") && m.id.equals("gatekeeper.2") && p.onGround) {
            double g = Fx.ground(p.posX + ax * 1.9, p.posY + 1, p.posZ + az * 1.9, 4);
            if (!Double.isNaN(g)) slam(p.posX + ax * 1.9, g, p.posZ + az * 1.9, 1.1f);
            Noises.arm(w.id, "slam", 0, 1, 1);
        }
        if (w.is("woodsplitter") && m.id.equals("woodsplitter.2") && p.onGround || m.id.startsWith("patience.") && p.onGround) {
            double g = Fx.ground(p.posX + ax * 2.3, p.posY + 1, p.posZ + az * 2.3, 4);
            if (!Double.isNaN(g)) {
                boolean one = w.is("patience");
                slam(p.posX + ax * 2.3, g, p.posZ + az * 2.3, one ? 1.7f : .9f);
                if (one) {
                    // It is felt all round.
                    Fx.mark("ring", p.posX + ax * 2.3, g, p.posZ + az * 2.3, 1.5, 46, 0, 0xE8DCC0, .8, .8, .4);
                    for (EntityFoe e : foes(p, 7)) if (!touched.contains(e.getEntityId()) && e.getDistance(p.posX + ax * 2.3, g + .5, p.posZ + az * 2.3) < 4 + e.width / 2) {
                        double dx = e.posX - p.posX, dz = e.posZ - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                        touched.add(e.getEntityId());
                        hit(m, e, new EntityFoe.Touch("legR", e.posX, e.posY + .4, e.posZ, 0), dx / l, .4, dz / l, .3f, e.kind.weight <= 2 ? 5 : 0, false, Blow.Prime.NONE, false);
                    }
                    Noises.arm(w.id, "toll", 0, 1, 1);
                } else {
                    Flights.crack(p.posX + ax * 2.3, g, p.posZ + az * 2.3, ax, az, 5, .8f, false);
                    Noises.arm(w.id, "split", 0, 1, 1);
                }
            }
        }
        if (m.id.equals("knives.heavy") && w.is("wasps")) Flights.wasp(s, p);
        if (w.is("crook") && m.weapon != null) Flights.bolt(p, m, m.id.equals("crook.hook"));
        if (w.is("chandelier") && m.weapon != null && waiting < 7) {
            Noises.arm(w.id, "light", waiting, 1, 1);
            waiting++;
            lit = 0;
            Flights.kindled(waiting - 1);
        }
        if (m.id.equals("great.heavy") && p.onGround) {
            // It goes into the ground, and the ground passes it on.
            double g = Fx.ground(p.posX + ax * 2.3, p.posY + 1, p.posZ + az * 2.3, 4);
            if (!Double.isNaN(g)) {
                slam(p.posX + ax * 2.3, g, p.posZ + az * 2.3, much);
                Flights.crack(p.posX + ax * 2.3, g, p.posZ + az * 2.3, ax, az, w.is("woodsplitter") ? 13 : 4.5, much, w.is("woodsplitter"));
                if (w.is("floe")) {
                    Offs.frost(p.posX + ax * 2.3, g, p.posZ + az * 2.3, 4.2);
                    for (EntityFoe e : foes(p, 6)) if (e.getDistance(p.posX + ax * 2.3, g + .5, p.posZ + az * 2.3) < 4.2 + e.width / 2 && !touched.contains(e.getEntityId())) prime(e, Blow.Prime.CHILLED);
                    carry = Blow.Prime.CHILLED;
                }
            }
        }
    }

    static void prime(EntityFoe e, Blow.Prime p) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("foe", e.getEntityId());
        t.setByte("prime", (byte) p.ordinal());
        Wire.toServer("prime", t);
    }

    /** Something very heavy meets the ground. */
    static void slam(double x, double g, double z, float much) {
        Fx.mark("crack", x, g, z, 2.6 + much, 0, Fx.R.nextInt(4) * 90, 0x140E0A, .85, 0, 14);
        Fx.mark("ring", x, g, z, .8, 20 * much, 0, 0xE8D0A8, .5, .4, .3);
        Fx.dust(x, g, z, 1.4 * much, 3.4);
        Fx.crumbs(x, g, z, (int) (22 * much), 5.5, 2.6);
        Noises.at("land", x, g, z, 1.3f, .7f);
        Feel.rattle(.55f * much);
        Feel.kick(0, 1.4f * much, .4f);
    }

    /** Blade first, out of the air. */
    private void arrive(EntityPlayerSP p, Move m) {
        float from = (float) Math.min(14, Math.max(0, plungedFrom - p.posY)), more = 1 + from * (weapon().is("longdrop") ? .11f : .05f);
        fell = 0;
        double yaw = Math.toRadians(p.rotationYaw), x = p.posX - Math.sin(yaw) * 1.2, z = p.posZ + Math.cos(yaw) * 1.2, reach = 2.6 + (weapon().is("longdrop") ? from * .38 : from * .12);
        double g = Fx.ground(x, p.posY + 1, z, 3);
        slam(x, Double.isNaN(g) ? p.posY : g, z, Math.min(1.9f, more));
        Feel.stop(.07f);
        for (EntityFoe e : foes(p, reach + 3)) {
            double dx = e.posX - x, dz = e.posZ - z, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            if (touched.contains(e.getEntityId()) || l - e.width / 2 > reach || Math.abs(e.posY - p.posY) > 2.5) continue;
            touched.add(e.getEntityId());
            hit(m, e, new EntityFoe.Touch("chest", e.posX - dx / l * e.width / 2, e.posY + e.height * .5, e.posZ - dz / l * e.width / 2, 0), dx / l, .5, dz / l, more * (float) Math.max(.5, 1 - l / reach * .5), 5, true);
        }
        plungedFrom = -999;
        if (weapon().is("longdrop")) {
            Noises.hush("longdrop");
            Noises.arm("longdrop", "slam", 0, 1, 1);
        }
    }

    private double plungedFrom = -999;

    // ---- the blade and what it meets

    private void stepIn(EntityPlayerSP p, Move m) {
        float ahead = p.movementInput == null ? 0 : p.movementInput.moveForward;
        double far = m.step;
        Weapon mine = weapon();
        EntityFoe near = ahead(p, m.reach + 1.6);
        if (near != null) far = Math.min(m.step * 1.7 + .3, Math.max(0, near.getDistanceToEntity(p) - near.width / 2 - (mine.is("heron") && m.weapon != null ? m.reach - .8 : 1.5)));
        else if (ahead <= 0) far *= .3;
        if (ahead < 0 || m.step == 0 || !p.onGround) far = 0;
        double yaw = Math.toRadians(p.rotationYaw), sin = -Math.sin(yaw), cos = Math.cos(yaw);
        if (m.weapon != null && mine.is("floe") && p.onGround) {
            // Whichever way we are going, only much further.
            double side = p.movementInput == null ? 0 : p.movementInput.moveStrafe, l = Math.sqrt(ahead * ahead + side * side), x = l < .01 ? sin : (sin * ahead + cos * side) / l, z = l < .01 ? cos : (cos * ahead - sin * side) / l;
            far = l < .01 ? m.step * .4 : ahead > 0 && near != null ? Math.min(m.step, Math.max(.4, near.getDistanceToEntity(p) - near.width / 2 - 1.2)) : m.step;
            glide(x * far, z * far, 8, true);
            Noises.arm(mine.id, "slide", 0, 1, 1);
        } else if (m.id.equals("gatekeeper.heavy") && p.onGround) glide(sin * m.step, cos * m.step, 9, false);
        else if (mine.is("miller") && m.weapon != null && p.onGround) {
            // It goes where it is going, and so do we.
            far = near != null ? Math.min(far, m.step) : m.step * (.7 + .1 * Math.min(5, turns));
            push(sin * far, cos * far);
        } else push(sin * far, cos * far);
        if (m.id.equals("longdrop.1")) {
            lift = .76;
            jumpedAt = -9;
            Noises.arm(mine.id, "up", 0, 1, 1);
            Feel.kick(0, -3, 0);
            Fx.dust(p.posX, p.posY, p.posZ, 1.2, 3);
        }
        if (m.weapon != null && mine.is("snuffer")) {
            Flights.breathe(p, m.spent - m.strike);
            Noises.arm(mine.id, "breath", 0, 1, 1);
        }
        Swings.Swing w = Swings.of(m.id);
        if (w != null) Feel.kick(w.yaw * .7f * much, w.pitch * .7f * much, w.roll * much);
    }

    /** Carries us so many blocks. */
    void push(double x, double z) {
        if (Pup.riding()) {
            Ride.I.shoved(x, z);
            return;
        }
        pushX += x;
        pushZ += z;
    }

    /** Whoever is most in front of us, no further than this. */
    EntityFoe ahead(EntityPlayerSP p, double reach) {
        return ahead(p, reach, .72);
    }

    EntityFoe ahead(EntityPlayerSP p, double reach, double narrow) {
        Vec3 look = p.getLook(1);
        EntityFoe best = null;
        double most = narrow;
        for (EntityFoe e : foes(p, reach + 1)) {
            double dx = e.posX - p.posX, dy = e.posY + e.height * .5 - p.posY - p.getEyeHeight(), dz = e.posZ - p.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (l - e.width / 2 > reach) continue;
            double k = (dx * look.xCoord + dy * look.yCoord + dz * look.zCoord) / Math.max(.01, l) + (narrow < .8 ? .2 / (1 + l) : 0);
            if (k > most) {
                most = k;
                best = e;
            }
        }
        return best;
    }

    List<EntityFoe> foes(Entity from, double reach) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (Entity e : mc.theWorld.loadedEntityList)
            if (e instanceof EntityFoe && !e.isDead && !((EntityFoe) e).ours() && !((EntityFoe) e).kneels() && ((EntityFoe) e).health() > 0 && e.getDistanceToEntity(from) < reach + e.width) l.add((EntityFoe) e);
        return l;
    }

    /**
     * Everybody some part of whom may be that near. A dragon is a good deal longer than it is wide, and hers that lies round the sun is eighty
     * blocks of it: whoever stands at her last crest is nowhere near her middle. For those who then look closely at what they touch.
     */
    List<EntityFoe> reachable(Entity from, double reach) {
        List<EntityFoe> l = foes(from, reach);
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityFoe) || e.isDead || ((EntityFoe) e).kind.way != com.hoard.rpg.Foe.Way.DRAGON || ((EntityFoe) e).health() <= 0 || l.contains(e)) continue;
            if (e.getDistanceToEntity(from) < reach + (((EntityFoe) e).kind.id.equals("vesper") ? 95 : 20)) l.add((EntityFoe) e);
        }
        return l;
    }

    /** Its boxes as they are drawn at this moment; or the one Minecraft has, if nobody has drawn it yet. */
    static EntityFoe.Touch touch(EntityFoe e, double[] a, double[] b, double thick) {
        if (e.glimpse != null) return e.touch(a[0], a[1], a[2], b[0], b[1], b[2], thick);
        AxisAlignedBB box = e.getEntityBoundingBox().expand(thick, thick, thick);
        Vec3 from = new Vec3(a[0], a[1], a[2]), to = new Vec3(b[0], b[1], b[2]);
        if (box.isVecInside(from)) return new EntityFoe.Touch("chest", a[0], a[1], a[2], 0);
        MovingObjectPosition m = box.calculateIntercept(from, to);
        return m == null ? null : new EntityFoe.Touch(m.hitVec.yCoord > e.posY + e.height * .72 ? "head" : "chest", m.hitVec.xCoord, m.hitVec.yCoord, m.hitVec.zCoord, m.hitVec.distanceTo(from) / Math.max(1e-6, from.distanceTo(to)));
    }

    /** The swing that has struck a barrel already: one is enough for each. */
    private int crackTurn = -1;

    /** Whether the blade goes through a barrel between here and there. The server knows which of them has oil in it. */
    private void barrel(double[] a, double[] b) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        int n = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / .25);
        for (int i = 1; i <= n && crackTurn != turn; i++) {
            double k = i / (double) n, x = a[0] + dx * k, y = a[1] + dy * k, z = a[2] + dz * k;
            com.hoard.engine.land.Vox v = Fx.cell(x, y, z);
            if (v == com.hoard.engine.land.Vox.BARREL) {
                crackTurn = turn;
                NBTTagCompound t = new NBTTagCompound();
                put(t, "a", Math.floor(x) + .5, Math.floor(y) + .5, Math.floor(z) + .5);
                Wire.toServer("crack", t);
            } else if (v.solid) return;
        }
    }

    /**
     * Follows the blade from where it was last frame to where it is now. What is tested is the line on the screen the blade covers, out as far
     * as it reaches. It is felt a moment after it is touched, when the blade is well into them: a cut that stops at the skin is no cut.
     */
    private void sweep(Stage s, EntityPlayerSP p, Move m) {
        Weapon w = weapon();
        double reach = reach(m), thick = m.thick;
        Swings.Swing swing = Swings.of(m.id);
        float from = Math.max(m.strike, lastT), to = Math.min(m.spent, t);
        double[] a = new double[3], b = new double[3];
        if (from < to || m.falls && t < 8) {
            List<EntityFoe> all = reachable(p, reach + 2);
            int n = Math.max(1, (int) Math.ceil((to - from) / .007f));
            Hand h = new Hand();
            float middle = (m.strike + m.spent) / 2;
            for (int i = 1; i <= n; i++) {
                float at = from + (to - from) * i / n;
                for (int hand = 0; hand < 2; hand++) {
                    if (swing == null || m.falls) {
                        if (hand == 1) break;
                        look(s, .3, 0, -.2, a);
                        look(s, reach, 0, -.5, b);
                    } else {
                        if (swing.lead != 0 && (swing.lead < 0) != (hand == 1)) continue;
                        (hand == 0 || swing.left == null ? swing.right : swing.left).at(at, h);
                        line(s, h, reach, a, b);
                    }
                    if (Passing.struck != null) Passing.struck.swung(a, b, thick);
                    if (crackTurn != turn) {
                        barrel(a, b);
                        if (at >= middle && at - (to - from) / n < middle + .01f) barrel(look(s, .2, 0, 0, new double[3]), look(s, reach, 0, 0, new double[3]));
                    }
                    for (EntityFoe e : all) {
                        if (touched.contains(e.getEntityId()) || reached.containsKey(e)) continue;
                        EntityFoe.Touch q = touch(e, a, b, thick);
                        // Whoever is right in the middle of the view as the blade goes through it is struck, wherever the blade is to a finger's breadth.
                        if (q == null && at >= middle && at - (to - from) / n < middle + .01f) q = touch(e, look(s, .2, 0, 0, new double[3]), look(s, reach, 0, 0, new double[3]), thick * 1.3);
                        if (q == null || !clear(s, q)) continue;
                        reached.put(e, Math.min(m.spent, at + (w.is("briar") ? .05f : m.heavy ? .024f : .017f)));
                    }
                }
            }
        }
        for (Iterator<Map.Entry<EntityFoe, Float>> i = reached.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<EntityFoe, Float> e = i.next();
            if (t < e.getValue() && t < m.spent && t < 8) continue;
            i.remove();
            touched.add(e.getKey().getEntityId());
            meet(s, p, m, e.getKey(), swing, reach, thick);
        }
        if (!landed && !scraped && t >= (m.strike + m.spent) / 2 && reached.isEmpty()) scrape(s, m);
    }

    /** Where exactly, and which way it was going. */
    private void meet(Stage s, EntityPlayerSP p, Move m, EntityFoe e, Swings.Swing swing, double reach, double thick) {
        double[] a = new double[3], b = new double[3], wasA = new double[3], was = new double[3];
        double yaw = Math.toRadians(p.rotationYaw), wx = -Math.sin(yaw), wy = -.1, wz = Math.cos(yaw);
        EntityFoe.Touch q = null;
        if (swing != null && t < 8 && !m.falls) {
            Hand h = new Hand();
            com.hoard.game.client.arms.Track k = swing.lead < 0 && swing.left != null ? swing.left : swing.right;
            float now = Math.min(t, m.spent);
            k.at(now, h);
            line(s, h, reach, a, b);
            k.at(now - .02f, h);
            line(s, h, reach, wasA, was);
            q = touch(e, a, b, thick);
            double x = b[0] - was[0], y = b[1] - was[1], z = b[2] - was[2], l = Math.max(1e-6, Math.sqrt(x * x + z * z));
            double out = .85, over = l < .05 ? 0 : .75;
            wx = x / l * over - Math.sin(yaw) * out;
            wz = z / l * over + Math.cos(yaw) * out;
            wy = MathHelper.clamp_double(y / l * .5, -.6, .7);
            l = Math.sqrt(wx * wx + wz * wz);
            wx /= l;
            wz /= l;
        }
        if (q == null) q = touch(e, new double[]{s.x, s.y, s.z}, new double[]{e.posX, e.posY + e.height * .55, e.posZ}, .2);
        if (q == null) q = new EntityFoe.Touch("chest", e.posX - wx * e.width / 2, e.posY + e.height * .6, e.posZ - wz * e.width / 2, 0);
        float up = (m.id.endsWith(".launch") || m.id.equals("longdrop.1")) && e.kind.weight <= 3 ? 8.5f : m.id.equals("gatekeeper.2") && e.kind.weight <= 2 ? 3.5f : 0, more = much;
        boolean wasSure = sure;
        Weapon w = weapon();
        if (w.is("heron") && m.weapon != null && Math.sqrt((q.x - s.x) * (q.x - s.x) + (q.y - s.y) * (q.y - s.y) + (q.z - s.z) * (q.z - s.z)) > m.reach - 1.5) {
            // The last of it, and only the last of it.
            sure = true;
            more *= 1.25f;
            Noises.arm(w.id, "tip", 0, 1, 1);
            Fx.mote("star").at(q.x, q.y, q.z).size(1.5, -8).turn(20, 0).colour(0xE8F8FF).glow(2.8, 1).life(.13).fade(0);
        }
        if (w.is("cutpurses") && behind(p, e)) {
            sure = true;
            Noises.arm(w.id, "purse", 0, 1, 1);
            for (int i = 0; i < 4; i++) Fx.chip(0xF0C040, .09).at(q.x, q.y, q.z).going(Fx.spread(3), 2 + Fx.R.nextDouble() * 2, Fx.spread(3)).glow(.6, 1);
        }
        if (w.is("flintsteel") && onBeat && m.weapon != null) {
            Noises.arm(w.id, "spark", 0, 1, 1 + .06f * Math.min(6, beats));
            spark(q.x, q.y, q.z, step == 2 ? 26 : 9);
        }
        hit(m, e, q, wx, wy, wz, more, up, true);
        sure = wasSure;
        if (w.is("briar") && m.id.equals("briar.heavy")) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("foe", e.getEntityId());
            Wire.toServer("herd", tag);
        }
        if (m.id.endsWith("shove") || m.id.endsWith("stave")) Feel.kick(0, -.8f, 0);
    }

    private static void spark(double x, double y, double z, int many) {
        Fx.lamp(x, y, z, 0xFFB050, 1 + many * .06, 6, .12);
        for (int i = 0; i < many; i++) Fx.mote("ember").at(x, y, z).going(Fx.spread(8), Fx.R.nextDouble() * 5 - 1, Fx.spread(8)).size(.12, -.12).air(14, 1).colour(i % 3 == 0 ? 0xFFF0C0 : 0xFFA838).glow(2.8, 1).life(.2 + Fx.R.nextDouble() * .3).bounce();
        if (many > 20) Fx.mote("star").at(x, y, z).size(2.2, -12).colour(0xFFE0A0).glow(3, 1).life(.1).fade(0);
    }

    /** The line in the world that lies under the blade in the view: from the hand out to as far as it reaches. */
    private static void line(Stage s, Hand h, double reach, double[] a, double[] b) {
        float[] d = h.along();
        double wide = Math.tan(Math.toRadians(s.fov / 2)) / Math.tan(Math.toRadians(31));
        double x = h.x + d[0] * 1.25, y = h.y + d[1] * 1.25, z = h.z + d[2] * 1.25;
        out(s, h.x * wide, h.y * wide, h.z, .5, a);
        out(s, x * wide, y * wide, z, reach, b);
    }

    /** From the eye towards a place in the space of the eye, so many blocks. */
    static void out(Stage s, double x, double y, double z, double far, double[] to) {
        double l = far / Math.sqrt(x * x + y * y + z * z);
        turn(s, x * l, y * l, z * l, to);
    }

    /** A place in the space of the eye (x right, y up, z behind), in the world. */
    static double[] turn(Stage s, double x, double y, double z, double[] to) {
        return com.hoard.game.client.arms.Slash.turn(s, x, y, z, to);
    }

    static double[] look(Stage s, double far, double right, double up, double[] to) {
        return turn(s, right, up, -far, to);
    }

    private boolean clear(Stage s, EntityFoe.Touch q) {
        return clear(new Vec3(s.x, s.y, s.z), new Vec3(q.x, q.y, q.z));
    }

    boolean clear(Vec3 a, Vec3 b) {
        return com.hoard.game.foe.Ways.blow(mc.theWorld, a.xCoord, a.yCoord, a.zCoord, b.xCoord, b.yCoord, b.zCoord);
    }

    /**
     * It lands. Everything that makes it feel like something happens here, in this frame. hand: the blade itself is in them, so the hand is
     * held as well.
     */
    void hit(Move m, EntityFoe e, EntityFoe.Touch q, double wx, double wy, double wz, float much, float up, boolean hand) {
        hit(m, e, q, wx, wy, wz, much, up, hand, carry, sure);
    }

    void hit(Move m, EntityFoe e, EntityFoe.Touch q, double wx, double wy, double wz, float much, float up, boolean hand, Blow.Prime leaves, boolean sure) {
        Weapon w = weapon();
        boolean head = q.part.toLowerCase(Locale.ROOT).contains("head"), broken = e.isBroken(), beam = m.id.equals("dowser.1"), melee = m.family.melee();
        // Running into somebody sets nothing off.
        Blow.Prime prime = m.id.equals("shoulder") ? Blow.Prime.NONE : e.prime();
        int rings = hand && m == move ? ring : 0;
        com.hoard.rpg.Rhythm.Beat beat = com.hoard.rpg.Rhythm.of(w);
        if (beat == null) rings = 0;
        float weight = (m.heavy ? 1 : .45f) * much * (1 + .22f * rings) * (m.family == Family.GREAT ? 1.35f : m.family == Family.KNIVES ? .75f : 1);
        if (beam) weight = .12f;
        boolean good = sure || broken && m.heavy || head && !melee, kills = e.health() <= w.harm(m, Mine.KIT.level()) * much * (rings > 0 ? 1 + beat.more(rings) : 1) * (good ? 1.6f : 1);
        float hold = m.stop * (1 + .2f * rings) * (kills ? 1.6f : 1) * (prime != Blow.Prime.NONE ? 1.5f : 1);

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foe", e.getEntityId());
        tag.setString("move", m.id);
        tag.setString("part", q.part);
        tag.setFloat("much", much);
        if (hand) {
            tag.setInteger("n", turn);
            tag.setFloat("at", began);
            if (rings > 0) tag.setByte("ring", (byte) rings);
        }
        if (up > 0) tag.setFloat("up", up);
        if (sure) tag.setBoolean("crit", true);
        if (leaves != Blow.Prime.NONE) tag.setByte("prime", (byte) leaves.ordinal());
        put(tag, "a", q.x, q.y, q.z);
        put(tag, "w", wx, wy, wz);
        // The beam is not asked: it touches ten times a second, and the server says when something has gone off.
        if (prime != Blow.Prime.NONE && !beam) tag.setByte("off", (byte) prime.ordinal());
        Wire.toServer("blow", tag);

        if (e.glimpse instanceof Seen) ((Seen) e.glimpse).spot(q.x, q.y, q.z);
        if (!beam || Fx.R.nextInt(3) == 0) e.feel(q.part, wx, wz, Math.min(1, weight), hold);
        if (hold > 0) e.hold(hold);
        String flesh = e.kind.made;
        if (beam) return;
        Fx.hit(q.x, q.y, q.z, wx, wy, wz, flesh, weight, good);
        Noises.at("hit." + flesh + (m.heavy ? ".heavy" : ""), q.x, q.y, q.z, .8f, (m.heavy ? .92f : 1) + Fx.R.nextFloat() * .1f);
        if (!m.id.equals("shoulder")) Noises.arm(w.id, m.heavy ? "hit.heavy" : "hit", 0, 1, .96f + Fx.R.nextFloat() * .08f);
        if (good) Noises.at("hit.critical", q.x, q.y, q.z, 1, 1);
        if (rings > 0) {
            Fx.mote("star").at(q.x, q.y, q.z).size(.7 + .5 * rings, -6).turn(Fx.R.nextInt(45), 0).colour(0xFFE9B0).glow(2.2 + .3 * rings, 1).life(.09 + .02 * rings).fade(0);
            if (rings > 2 && !landed) {
                Fx.lamp(q.x, q.y, q.z, 0xFFE0A0, 1.8, 7, .14);
                Fx.mote("ring").at(q.x, q.y, q.z).size(.3, 13).colour(0xFFE9B0).glow(1.8, .9).life(.16);
                Feel.rattle(.3f);
                Feel.punch = Math.max(Feel.punch, .3f);
                if (!good) Noises.at("hit.critical", q.x, q.y, q.z, .55f, 1.12f);
            }
        }
        if (w.is("candlewright") && hand && !landed && !m.id.equals("candlewright.heavy")) {
            flame = Math.min(10, flame + 1);
            fed = 0;
            for (int i = 0; i < 3 + flame; i++) Fx.mote("ember").at(q.x, q.y, q.z).going(wx * 3 + Fx.spread(3), 1 + Fx.R.nextDouble() * 3, wz * 3 + Fx.spread(3)).size(.12, -.12).air(4, 2).colour(i % 3 == 0 ? 0xFFF0B0 : 0xFF9A38).glow(2.4, 1).life(.25 + Fx.R.nextDouble() * .3);
        }
        if (kills) {
            killedAt = Feel.now();
        }
        if (prime != Blow.Prime.NONE) {
            Offs.off(prime.name().toLowerCase(Locale.ROOT), q.x, q.y, q.z, e.getEntityId());
            if (prime == Blow.Prime.CHARGED && wears(Charm.FORK)) haste = 4;
        }
        if (hand) {
            if (!landed) {
                // The hand sticks for the first of them; the rest go by in the same breath.
                stuck = hold;
                if (m.heavy || kills) {
                    Feel.stop(hold * .8f);
                    Feel.punch = Math.max(Feel.punch, .35f * weight);
                    Feel.rattle(.28f * weight);
                }
                Swings.Swing v = Swings.of(m.id);
                float side = v == null ? 0 : Math.signum(v.yaw);
                Feel.kick(side * -1.1f * weight, -.7f * weight, side * 1.4f * weight);
                Feel.nudge(0, 0, .035f * weight);
            } else stuck = Math.min(.12f, stuck + .018f);
            landed = true;
        } else if (good && !melee) {
            Feel.stop(.035f);
            if (knows(Skill.EYE)) quick = true;
        }
        if (w.is("briar") && m.family == Family.KNIVES) briar(e);
        hitAt = Feel.now();
        Mine.target = e;
    }

    /** Eight without an answer, and the ninth opens all of them again. */
    private void briar(EntityFoe e) {
        cut.put(e.getEntityId(), Feel.now() + 12);
        // A lash is one, however many it catches.
        if (cutTurn == turn) return;
        cutTurn = turn;
        cuts++;
        if (cuts >= 6 && cuts < 9) {
            Hands.I.glint();
            Noises.near("true", .5f, .8f + .1f * (cuts - 5));
        }
        if (cuts < 9) return;
        cuts = 0;
        Move m = Moves.of("knives.open");
        for (Map.Entry<Integer, Float> c : new HashMap<Integer, Float>(cut).entrySet()) {
            Entity o = mc.theWorld.getEntityByID(c.getKey());
            if (!(o instanceof EntityFoe) || o.isDead || c.getValue() < Feel.now()) continue;
            EntityFoe f = (EntityFoe) o;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("foe", f.getEntityId());
            tag.setString("move", m.id);
            tag.setFloat("much", 1);
            tag.setBoolean("crit", true);
            put(tag, "a", f.posX, f.posY + f.height * .6, f.posZ);
            put(tag, "w", 0, .4, 0);
            Wire.toServer("blow", tag);
            f.feel(Fx.spread(1), Fx.spread(1), .8f, .1f);
            for (int i = 0; i < 6; i++) Fx.mote("slash").at(f.posX + Fx.spread(f.width * .6), f.posY + f.height * (.2 + Fx.R.nextDouble() * .7), f.posZ + Fx.spread(f.width * .6)).size(1.1, -2).turn(Fx.R.nextInt(360), 0).colour(0xE0304A).glow(1.6, 1).life(.16 + i * .02);
            Fx.hit(f.posX, f.posY + f.height * .6, f.posZ, 0, .5, 0, f.kind.made, 1, true);
        }
        Noises.arm("briar", "nine", 0, 1, 1);
        cut.clear();
    }

    static void put(NBTTagCompound t, String key, double x, double y, double z) {
        t.setDouble(key + "x", x);
        t.setDouble(key + "y", y);
        t.setDouble(key + "z", z);
    }

    /** Nobody was there, but a wall was. */
    private void scrape(Stage s, Move m) {
        scraped = true;
        if (!m.family.melee()) return;
        double[] b = look(s, Math.min(2.6, m.reach * .75), 0, 0, new double[3]);
        MovingObjectPosition q = mc.theWorld.rayTraceBlocks(new Vec3(s.x, s.y, s.z), new Vec3(b[0], b[1], b[2]), false, true, false);
        if (q == null || q.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        double x = q.hitVec.xCoord, y = q.hitVec.yCoord, z = q.hitVec.zCoord;
        Fx.splinter(q, m.heavy ? 14 : 7, true);
        Noises.at("hit." + (Fx.ground(Fx.cell(q.getBlockPos().getX() + .5, q.getBlockPos().getY() + .5, q.getBlockPos().getZ() + .5)) == 0x77726C ? "stone" : "wood"), x, y, z, .7f, 1.1f);
        Feel.kick(0, -.5f, .5f);
        Feel.rattle(m.heavy ? .3f : .12f);
        stuck = .03f;
    }

    /** What shows over somebody we have gone through. */
    private void marks(Stage s) {
        for (Map.Entry<Integer, Float> m : marked.entrySet()) {
            Entity e = mc.theWorld.getEntityByID(m.getKey());
            if (!(e instanceof EntityFoe) || e.isDead) continue;
            double yaw = Math.toRadians(((EntityFoe) e).renderYawOffset), x = e.lastTickPosX + (e.posX - e.lastTickPosX) * part(), z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * part();
            boolean open = behind(mc.thePlayer, (EntityFoe) e);
            float beat = (float) Math.sin(Feel.now() * 9) * .06f;
            // On its back, where it counts.
            s.motes.add(new Stage.Mote("slash", x + Math.sin(yaw) * (e.width / 2 + .12), e.posY + e.height * .62, z - Math.cos(yaw) * (e.width / 2 + .12), (open ? .75f : .5f) + beat, 45, 1, open ? .25f : .5f, .25f, open ? 1 : .6f, open ? 2.4f : 1.2f));
        }
    }

    private static float part() {
        return Feel.partial;
    }

    // ---- guard, run, change

    private void guard(boolean up, boolean hands) {
        guard = up;
        if (up) {
            drink = -1;
            if (hands) {
                // The shield may cut a blow short, but the next is no sooner for it.
                float left = move != null && t >= move.strike && t < move.open ? Feel.now() + (move.open - t) / pace() : freeAt;
                stop();
                freeAt = left;
                queued = 0;
                Noises.near("ui.equip", .4f, .8f);
            }
            inspect = -1;
            guardFor = 0;
            bare = Flights.out("shield");
        }
        tell(up);
        if (up) answered = true;
    }

    /** What the server has to know about it: one that only comes back because the button is still down turns nothing. */
    private void tell(boolean up) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("up", up);
        if (up && (answered || Feel.now() - usedAt > .4f)) tag.setBoolean("again", true);
        if (up && bare) tag.setBoolean("bare", true);
        Wire.toServer("guard", tag);
    }

    /** How much faster than walking: as much as in Minecraft. */
    private static final double SPRINT = 1.3;

    /** Running as Minecraft has it: the key, or forward twice, and then until we stop going forward. Sneaking out of it is a slide, for whoever knows how. */
    private void feet(EntityPlayerSP p, boolean rides, boolean sneakKey) {
        boolean forward = !rides && Keys.down(mc.gameSettings.keyBindForward) && !Keys.down(mc.gameSettings.keyBindBack), twice = false;
        if (forward && !forwardWas) {
            twice = Feel.now() - forwardAt < .35f;
            forwardAt = Feel.now();
        }
        forwardWas = forward;
        boolean key = !rides && Keys.down(Keys.SPRINT);
        // To run is to change one's mind: a blow that is not on its way yet, or has done what it was for, is dropped for it.
        // Two small steps are not a change of mind: they only cut short what is over.
        if (forward && move != null && !move.falls && !Reckon.on() && ((key && !runWas || twice) && t >= move.open || key && !runWas && t < move.strike * .7f)) stop();
        runWas = key;
        if (Mine.stamina <= 1) spent = true;
        else if (Mine.stamina > 24) spent = false;
        boolean can = forward && !spent && !guard && !drawing && winded <= 0 && (drink < 0 || drunk) && dying < 0 && kneels < 0 && slide < 0 && !Spells.busy() && !Reckon.on() && p.ridingEntity == null && (move == null || t >= move.spent + .05f);
        if (sneakKey && !sneakWas && weapon().is("wasps") && Flights.fetch(p)) sneakWas = true;
        else if (sneakKey && !sneakWas && run > .6f && knows(Skill.SLIDE) && p.onGround && Feel.now() - slidAt > 1.1f) {
            double yaw = Math.toRadians(p.rotationYaw);
            slideX = -Math.sin(yaw);
            slideZ = Math.cos(yaw);
            slide = 0;
            slidAt = Feel.now();
            through.clear();
            Noises.near("dodge", 1, .85f);
            Feel.kick(0, .8f, 1.2f);
            Fx.dust(p.posX, p.posY, p.posZ, .7, 1.6);
        }
        if (slide >= 0 && (!sneakKey || slide > .75f || !p.onGround)) slide = -1;
        if (twice) Keys.stands();
        if (!forward || sneakKey || Keys.sneaks() || guard || spent || rides || dying >= 0) going = false;
        else if (key || twice) going = true;
        // On into the next one without a stop: whoever still holds the key runs again as soon as he may, and whoever only touched it once the blow is over, unless he is still at it.
        sprint(can && !sneakKey && !Keys.sneaks() && (sprints || twice || key || going && move == null && idle > .3f && ahead(p, 4) == null));
    }

    private void sprint(boolean on) {
        if (on == sprints) return;
        sprints = on;
        if (on) inspect = -1;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("on", on);
        Wire.toServer("run", tag);
    }

    /** Off the ground at a run, one goes further, as in Minecraft. */
    @SubscribeEvent
    public void leaps(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) {
        if (e.entity != mc.thePlayer || !sprints || !HoardWorld.is(e.entity.worldObj)) return;
        double yaw = Math.toRadians(e.entity.rotationYaw);
        e.entity.motionX -= Math.sin(yaw) * .16;
        e.entity.motionZ += Math.cos(yaw) * .16;
    }

    /** Whoever we go through, or into, on our way. */
    private void brush(EntityPlayerSP p) {
        double bx = p.posX - feetX, bz = p.posZ - feetZ, l2 = bx * bx + bz * bz;
        if (l2 > 4) return;
        if (Feel.now() - brushedAt > 1.6f) {
            through.clear();
            brushedAt = Feel.now();
        }
        for (EntityFoe e : foes(p, 3)) {
            if (through.contains(e.getEntityId()) || Math.abs(e.posY - p.posY) > 1.6) continue;
            double k = l2 < 1e-6 ? 0 : MathHelper.clamp_double(((e.posX - feetX) * bx + (e.posZ - feetZ) * bz) / l2, 0, 1), dx = feetX + bx * k - e.posX, dz = feetZ + bz * k - e.posZ;
            double near = e.width / 2 + (weapon().family == Family.KNIVES ? 1.1 : .55);
            if (dx * dx + dz * dz > near * near) continue;
            through.add(e.getEntityId());
            double way = Math.sqrt(l2), wx = slide >= 0 ? slideX : way < 1e-3 ? 0 : bx / way, wz = slide >= 0 ? slideZ : way < 1e-3 ? 0 : bz / way;
            if (slide >= 0 && e.kind.weight <= 3) {
                hit(Moves.of("shoulder"), e, new EntityFoe.Touch("legR", e.posX, e.posY + .3, e.posZ, 0), wx, .3, wz, .9f, 4.5f, false, Blow.Prime.NONE, false);
                Feel.rattle(.25f);
            } else if (knows(Skill.SHOULDER) && e.kind.weight <= 2) {
                hit(Moves.of("shoulder"), e, new EntityFoe.Touch("chest", e.posX - wx * e.width / 2, e.posY + e.height * .6, e.posZ - wz * e.width / 2, 0), wx, .2, wz, 1.2f, 0, false, Blow.Prime.NONE, false);
                Feel.stop(.04f);
                Feel.kick(0, 1.4f, 1);
                Feel.rattle(.3f);
            }
            if (weapon().family == Family.KNIVES) {
                marked.put(e.getEntityId(), Feel.now() + 6);
                Noises.at("hit.critical", e, .5f, 1.5f);
                Fx.mote("slash").at(e.posX, e.posY + e.height * .6, e.posZ).size(1.6, -4).turn(45, 0).colour(0xFF4050).glow(2, 1).life(.18);
                if (weapon().is("flintsteel")) {
                    prime(e, Blow.Prime.BURNING);
                    for (int i = 0; i < 16; i++) Fx.mote("ember").at(e.posX, e.posY + e.height * .5, e.posZ).going(Fx.spread(6), 1 + Fx.R.nextDouble() * 4, Fx.spread(6)).size(.13, -.1).air(12, 1).colour(0xFFB040).glow(2.4, 1).life(.4).bounce();
                    Noises.at("burning", e, 1, 1.2f);
                }
            }
        }
    }

    private void airstep(EntityPlayerSP p) {
        stepped2 = true;
        p.motionY = .5;
        p.fallDistance = 0;
        fell = 0;
        double yaw = Math.toRadians(p.rotationYaw);
        if (p.movementInput != null) {
            p.motionX += -Math.sin(yaw) * p.movementInput.moveForward * .1 + Math.cos(yaw) * p.movementInput.moveStrafe * .1;
            p.motionZ += Math.cos(yaw) * p.movementInput.moveForward * .1 + Math.sin(yaw) * p.movementInput.moveStrafe * .1;
        }
        jumpedAt = Feel.now();
        Fx.mark("ring", p.posX, p.posY, p.posZ, .5, 14, 0, 0xCFE8FF, .8, 1.2, .3);
        for (int i = 0; i < 10; i++) Fx.mote("feather").at(p.posX + Fx.spread(.5), p.posY, p.posZ + Fx.spread(.5)).going(Fx.spread(2), -1.5 - Fx.R.nextDouble() * 2, Fx.spread(2)).size(.2, 0).air(2, 2).colour(0xF0F6FF).glow(.7, .9).turn(Fx.R.nextInt(360), Fx.spread(300)).life(.6);
        Noises.near("dodge", .8f, 1.35f);
        Feel.kick(0, 1.2f, 0);
    }

    /** Put away: asked for by the number of what we hold already, and how far down it is by now. */
    private boolean put;
    float down;

    /** Whether our hands are empty because we wanted them to be. */
    public static boolean sheathed() {
        return I.put && I.down > .7f;
    }

    /** The same, from the moment we wanted it. */
    public static boolean putDown() {
        return I.put;
    }

    /** As if we had asked for it ourselves. */
    public static void putAway() {
        if (I.put || Mine.KIT.bare() || I.dying >= 0) return;
        I.stop();
        I.put = true;
        I.inspect = -1;
    }

    /** Whether what we hold has gone out of the picture, or has never been in it. */
    public static boolean lowered() {
        return I.down >= 1;
    }

    /** Whatever begins with the weapon draws it, and loses no time by that. */
    private void drawn(boolean aloud) {
        if (!put) return;
        put = false;
        if (aloud) Noises.arm(weapon().id, "draw", 0, .8f, 1);
    }

    /** As if we had thought of it ourselves. */
    void arms(boolean out) {
        if (out) drawn(true);
        else if (!put && move == null && !drawing && !guard && swap < 0) {
            put = true;
            inspect = -1;
            Noises.near("ui.equip", .5f, .8f);
        }
    }

    void swap(int to) {
        boolean wished = wish >= 0;
        wish = -1;
        if (Mine.KIT.hand[to].isEmpty() || dying >= 0 || Reckon.on()) return;
        if (Mine.KIT.held == to) {
            // Back to the one we have, before the other was in our hand.
            if (swap >= 0) {
                if (swap < .13f) swap = -1;
                return;
            }
            if (wished) return;
            if (put) drawn(true);
            else if (move == null && !drawing && !guard) {
                put = true;
                inspect = -1;
                Noises.near("ui.equip", .5f, .8f);
            }
            return;
        }
        put = false;
        if (move != null && t < move.spent && t > move.strike) {
            wish = to;
            return;
        }
        stop();
        if (guard) guard(false, false);
        waiting = 0;
        swap = 0;
        swapTo = to;
        step = -1;
    }

    // ---- what the server says has happened to us

    private void struck(NBTTagCompound tag) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        String how = tag.getString("how");
        double wx = tag.getDouble("wx"), wz = tag.getDouble("wz");
        double yaw = Math.toRadians(p.rotationYaw), side = -Math.cos(yaw) * wx - Math.sin(yaw) * wz, ahead = -Math.sin(yaw) * wx + Math.cos(yaw) * wz;
        boolean heavy = tag.getBoolean("heavy");
        Entity by = mc.theWorld.getEntityByID(tag.getInteger("by"));
        double[] at = {p.posX - Math.sin(yaw) * .9, p.posY + 1.35, p.posZ + Math.cos(yaw) * .9};
        if (how.equals("perfect") || how.equals("parried")) {
            boolean perfect = how.equals("perfect");
            if (!com.hoard.game.client.ui.Choices.knows("parry")) com.hoard.game.client.ui.Choices.learned("parry");
            parried = 0;
            knocked = 0;
            Fx.clash(at[0], at[1], at[2], wx, wz, perfect);
            Noises.near(perfect ? "parry.perfect" : "parry", 1, 1);
            Feel.kick(0, perfect ? -2.4f : -1.2f, side > 0 ? 1.2f : -1.2f);
            Feel.stop(perfect ? .09f : .045f);
            if (perfect) {
                Feel.slow(.28f, .55f, .3f);
                Feel.flash(1, .95f, .8f, .28f, .12f);
                Feel.punch = .7f;
                Music.duck(.4, .2);
            }
            if (by instanceof EntityFoe) Mine.target = (EntityFoe) by;
        } else if (how.equals("guarded")) {
            knocked = 0;
            Fx.clash(at[0], at[1], at[2], wx, wz, false);
            Noises.near("guard", 1, heavy ? .85f : 1);
            Feel.kick((float) side * -1.2f, -1.6f, (float) side * 2);
            Feel.nudge(0, 0, -.07f);
            Feel.rattle(heavy ? .5f : .25f);
            push(wx * (heavy ? .8 : .3), wz * (heavy ? .8 : .3));
        } else if (how.equals("hurt")) {
            Friends.I.torn();
            float harm = tag.getFloat("harm"), w = Math.min(1.5f, .45f + harm / 28);
            hurtAgo = 0;
            hurtSide = (float) side;
            if (wx * wx + wz * wz > 1e-4) {
                float way = (float) Math.toDegrees(Math.atan2(-side, -ahead));
                // The jolt of the picture says it as well, unless they have turned that off; whoever is before our eyes needs no pointing at.
                if (Math.abs(way) > 40) com.hoard.game.client.ui.Glass.struck(way);
            }
            cuts = 0;
            if (flame > 0) {
                // Out.
                for (int i = 0; i < 8; i++) {
                    double[] f0 = Hands.I.end();
                    Fx.mote("smoke_" + i % 3).at(f0[0], f0[1], f0[2]).going(Fx.spread(1), .8 + Fx.R.nextDouble(), Fx.spread(1)).size(.3, .9).colour(0x55504C).glow(0, .7).life(.6).fade(.9);
                }
                Noises.arm("candlewright", "out", 0, 1, 1);
                flame = 0;
            }
            catches = 0;
            Feel.hurt = Math.min(1, Feel.hurt + .35f + harm / 60);
            Feel.hurtX = (float) -side;
            Feel.hurtY = (float) -ahead;
            // Thrown the way the blow went, and turned by it.
            Feel.kick((float) side * 3.4f * w, (float) (-ahead * 2.6) * w, (float) side * 5 * w);
            Feel.nudge((float) side * .12f * w, -.05f * w, (float) ahead * -.12f * w);
            Feel.rattle(.32f + harm / 70);
            Feel.stop(.03f + harm / 900);
            float shove = tag.getFloat("shove") * .13f * (weapon().family == Family.GREAT && (move != null || drawing) ? weapon().is("patience") ? 0 : .3f : 1);
            push(wx * shove, wz * shove);
            Noises.near("hurt", 1, .95f + Fx.R.nextFloat() * .1f);
            if (tag.getBoolean("open")) {
                winded = 1.3f;
                Noises.near("break", 1, 1);
            }
            Family f = weapon().family;
            if (weapon().is("patience") && (drawing || move != null && t < move.strike)) {
                // It remembers.
                if (drawing) defied = Math.min(2.6f, defied + .7f);
                else much = Math.min(2.2f, much + .7f);
                Hands.I.glint();
                for (int i = 0; i < 10; i++) {
                    double[] f0 = Hands.I.end();
                    Fx.mote("ember").at(f0[0], f0[1], f0[2]).going(Fx.spread(3), Fx.spread(3), Fx.spread(3)).size(.14, -.1).colour(0xFFC060).glow(2.4, 1).life(.5);
                }
                Noises.near("focus.full", 1, .8f);
            }
            boolean keeps = f == Family.GREAT || wears(Charm.PEBBLE);
            if (!keeps && (drawing || f == Family.STAFF && move != null) && (harm > 9 || f == Family.STAFF)) {
                // It is gone, and the button is still down: that has to be heard, or one waits for a blow that never comes.
                if (drawing && f.melee()) Noises.near("ui.deny", .5f, 1);
                stop();
                waiting = 0;
                // The button is still down: a bow is drawn again, from the beginning.
                if (attack && f == Family.BOW) queued = .4f;
            }
            if (harm > 14 && !wears(Charm.PEBBLE) && !knows(Skill.BREATH)) Spells.stop();
        }
    }

    private void down(NBTTagCompound t) {
        if (kneels < 0) {
            sink();
            Feel.greyTo = .6f;
            Noises.near("hurt", 1, .7f);
        }
        kneels = t.getFloat("left");
        pulled = t.getFloat("pull");
        puller = t.getString("who");
        unheard = 0;
    }

    /** With a friend's hand under our arm. */
    private void raised() {
        dying = kneels = -1;
        Feel.greyTo = 0;
        Feel.hurt = 0;
        Feel.flash(1, .85f, .55f, .35f, .5f);
        Feel.release();
        Noises.near("hearth", 1, 1.15f);
    }

    private void die() {
        boolean knelt = kneels >= 0;
        sink();
        kneels = -1;
        // We are half way to the ground already.
        if (knelt) dying = .33f;
        // The colours stay until it is dark. It goes like a candle, not like an old photograph.
        Feel.greyTo = Math.max(Feel.greyTo, .25f);
        Noises.near("die", 1, 1);
        Music.duck(2.2, 0);
    }

    private void sink() {
        dying = 0;
        move = null;
        drawing = guard = false;
        waiting = 0;
        Reckon.clear();
        Spells.stop();
        Feel.slow(.3f, 1.2f, .5f);
        Feel.hurt = 1;
        Feel.hurtX = Feel.hurtY = 0;
        Feel.rattle(.6f);
    }

    /** On our side, in the grass, and it gets dark. */
    private void fall(Stage s) {
        dying += Feel.dt;
        float k = Math.min(1, dying / .7f);
        k = k * k * (3 - 2 * k);
        if (kneels >= 0) {
            kneels = Math.max(0, kneels - Feel.real);
            // It comes and goes, and a little less of it the further we are up again.
            float sway = (float) Math.sin(dying * 1.3) * (1 - pulled);
            s.y -= (.66 - .3 * pulled) * k;
            s.roll += (4 + 3 * sway) * k;
            s.pitch += (9 + 2 * sway) * k * (1 - pulled);
            // In case nobody ever says how it ended.
            if ((unheard += Feel.real) > 6) raised();
            return;
        }
        s.y -= 1.28 * k;
        s.roll += 62 * k;
        s.pitch += (8 - s.pitch) * k * .8f;
        if (dying > 1.6f) Feel.darkTo = 1;
        // In case nobody ever says that we are up again.
        if (dying > 9) wake();
    }

    /** How often we have fallen since the game was started. */
    private int falls;

    private void wake() {
        // Said once, to whoever may not know that it can be otherwise.
        if (dying >= 0 && ++falls == 2 && com.hoard.game.client.ui.Choices.hard == 1) com.hoard.game.client.ui.Glass.note("quest.road", "Too rough? Esc, Settings, Feel: Squire is kinder");
        dying = -1;
        Feel.greyTo = 0;
        Feel.dark = 1;
        Feel.darkTo = 0;
        Feel.hurt = 0;
        Feel.release();
        Noises.near("hearth", 1, 1);
        // We are at the hearth, and it has not flown there with us on its back.
        if (Pup.riding()) Ride.I.off(true);
    }

    private void luck() {
        Feel.slow(.2f, 1.2f, .5f);
        Feel.flash(1, .9f, .6f, .5f, .5f);
        Noises.near("reckoning.end", 1, 1.4f);
    }

    // ---- our feet

    /** A foot comes down. */
    void footfall(EntityPlayerSP p, float speed) {
        Noises.step(p, p.isSneaking() ? .18f : Math.min(1, .5f + speed * .09f), .94f + Fx.R.nextFloat() * .12f);
        if (p.isInWater()) {
            double top = Math.floor(p.posY) + 1.02, l = Math.max(.01, Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ)), x = p.motionX / l, z = p.motionZ / l;
            Fx.mote("ripple").at(p.posX, top, p.posZ).size(.4, 2.4).colour(0xCFE4EA).glow(.2, .5).life(.6);
            // Thrown up in front of the shin.
            for (int i = 0; i < 4 + speed * 2; i++)
                Fx.mote("drop").at(p.posX + x * .5 + Fx.spread(.3), top, p.posZ + z * .5 + Fx.spread(.3)).going(x * (1 + speed * .35) + Fx.spread(1.4), 1 + Fx.R.nextDouble() * (.8 + speed * .4), z * (1 + speed * .35) + Fx.spread(1.4)).size(.07 + Fx.R.nextDouble() * .09, 0).air(17, .1).colour(i % 3 == 0 ? 0xFFFFFF : 0x9FDCEB).glow(.2, .9).life(.6);
        } else if (runs > 3 && knows(Skill.STRIDE)) Fx.dust(p.posX, p.posY, p.posZ, .4, .8);
    }

    static double floor(EntityPlayerSP p) {
        double g = Fx.ground(p.posX, p.posY + .5, p.posZ, 24);
        return Double.isNaN(g) ? p.posY - 24 : g;
    }

    /** Pulled along a line to there, and let go just short of it. */
    void tow(double x, double y, double z) {
        towed = new double[]{x, y, z};
        towedFor = 14;
    }

    @SubscribeEvent
    public void wheel(MouseEvent e) {
        if (e.button >= 0 && e.button - 100 == mc.gameSettings.keyBindAttack.getKeyCode()) {
            if (e.buttonstate) downs++;
            else ups++;
        }
        if (!HoardWorld.is(mc.theWorld) || e.dwheel == 0 || !Keys.free()) return;
        e.setCanceled(true);
        if (com.hoard.game.client.ui.Choices.wheel) swap(1 - Mine.KIT.held);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || mc.theWorld != null && mc.thePlayer != null) return;
        if (last > 0) {
            last = 0;
            clear();
            Feel.release();
        }
    }

    @SubscribeEvent
    public void walk(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        last = 1;
        if (e.phase == TickEvent.Phase.END) {
            if (p.movementInput instanceof Steps) p.movementInput.sneak = ((Steps) p.movementInput).sneaks;
            landing(p);
            return;
        }
        if (!(p.movementInput instanceof Steps)) p.movementInput = new Steps();
        p.stepHeight = 1.05f;
        p.setSprinting(false);
        double fast = !sprints ? 1 : SPRINT * (runs > 3 && knows(Skill.STRIDE) ? 1.14 : 1) * (Mine.KIT.wears(Armour.RUSTLEAF) ? 1.1 : Mine.KIT.wears(Armour.PLATE) ? .93 : 1);
        p.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.1301 * fast * (Candle.held() ? Candle.pace(p) : light(weapon())) * Halls.wades(p));
        if (dying >= 0) {
            p.motionX = p.motionZ = 0;
            return;
        }
        if (p.ridingEntity != null) return;
        if (move != null && move.falls && plungedFrom < -900) plungedFrom = p.posY;
        if (lift > 0) {
            p.motionY = lift;
            p.onGround = false;
            lift = 0;
        }
        if (towed != null) {
            double dx = towed[0] - p.posX, dy = towed[1] - p.posY - .8, dz = towed[2] - p.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (--towedFor <= 0 || l < (leaps ? .5 : 1.7)) {
                towed = null;
                leaps = false;
                p.motionX *= .35;
                p.motionZ *= .35;
                p.motionY = Math.max(.12, Math.min(.42, p.motionY));
            } else {
                double v = leaps ? Math.min(6, l) : Math.min(1.35, l * .4);
                p.motionX = dx / l * v;
                p.motionY = dy / l * v + (leaps ? 0 : .04);
                p.motionZ = dz / l * v;
            }
            fell = 0;
            return;
        }
        if (Reckon.on()) {
            Reckon.walk(p);
            return;
        }
        if (slide >= 0) {
            double k = .5 - slide * .4;
            p.motionX = slideX * k;
            p.motionZ = slideZ * k;
            Fx.dust(p.posX, p.posY, p.posZ, .35, .8);
        } else if (!p.onGround && !p.isInWater() && p.movementInput.moveForward > 0) {
            // As fast through the air as over the ground.
            double yaw = Math.toRadians(p.rotationYaw);
            double more = .0262 * fast - .02;
            p.motionX -= Math.sin(yaw) * more;
            p.motionZ += Math.cos(yaw) * more;
        }
        if (p.isInWater() && p.onGround && !p.isInsideOfMaterial(net.minecraft.block.material.Material.water)) {
            // Wading is heavy going, but it is not swimming. Left to itself water would hold us to the same crawl whether we walk or run.
            double f = p.movementInput.moveForward, a = p.movementInput.moveStrafe, l = Math.sqrt(f * f + a * a), yaw = Math.toRadians(p.rotationYaw), v = Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
            double most = .1301 * fast * (Candle.held() ? Candle.pace(p) : light(weapon())) * 2.16 * (Mine.KIT.wears(Armour.DROWNED) ? 1 : com.hoard.rpg.Rise.WADES), k = most * Math.min(1, l) / Math.max(.01, l);
            // Whoever is thrown goes on being thrown.
            double soon = v > most * 1.15 ? .12 : .5;
            p.motionX += ((a * Math.cos(yaw) - f * Math.sin(yaw)) * k - p.motionX) * soon;
            p.motionZ += ((f * Math.cos(yaw) + a * Math.sin(yaw)) * k - p.motionZ) * soon;
        } else if (p.isInWater() && Mine.KIT.wears(Armour.DROWNED)) {
            p.motionX *= 1.22;
            p.motionZ *= 1.22;
        }
        if (glideFor > 0) {
            glideFor--;
            if (p.onGround) {
                p.motionX += glideX * (ice ? 1 : 1.05);
                p.motionZ += glideZ * (ice ? 1 : 1.05);
                if (ice) {
                    double g = Fx.ground(p.posX, p.posY + .5, p.posZ, 2);
                    if (!Double.isNaN(g)) Fx.mark("splat", p.posX + Fx.spread(.2), g, p.posZ + Fx.spread(.2), 1.5, 0, Fx.R.nextInt(4) * 90, 0xD4F0FF, .8, .5, 2.4);
                    for (int i = 0; i < 3; i++) Fx.mote("flake").at(p.posX + Fx.spread(.4), p.posY + .1, p.posZ + Fx.spread(.4)).going(-p.motionX * 6 + Fx.spread(1), 1 + Fx.R.nextDouble() * 1.6, -p.motionZ * 6 + Fx.spread(1)).size(.16, 0).air(4, 1).colour(0xE8FAFF).glow(1, .9).turn(Fx.R.nextInt(360), 200).life(.4);
                } else Fx.dust(p.posX, p.posY, p.posZ, .6, 1.4);
            }
        }
        if (pushX != 0 || pushZ != 0) {
            // What is left after each tick is a little over half, so this much now comes to the whole of it.
            double k = p.onGround ? .46 : .2;
            p.motionX += pushX * k;
            p.motionZ += pushZ * k;
            pushX = pushZ = 0;
        }
    }

    /** How fast one walks with it. */
    private static float light(Weapon w) {
        return w.is("cutpurses") ? 1.08f : w.is("heron") || w.is("wasps") || w.is("kitestring") ? 1.04f : w.is("patience") || w.is("gatekeeper") || w.is("longwait") ? .92f : w.is("longdrop") || w.is("woodsplitter") ? .96f : 1;
    }

    boolean fallen() {
        return dying >= 0;
    }

    /** Whatever we were falling from, it does not count. */
    void stands() {
        fell = 0;
        grounded = true;
    }

    private void landing(EntityPlayerSP p) {
        if (Pup.riding()) {
            stands();
            return;
        }
        if (p.onGround && !grounded) {
            float v = (float) fell;
            if (v > .35f) {
                landedAgo = 0;
                landedHard = Math.min(1.4f, v / .8f);
                Feel.kick(0, 1.5f * landedHard, 0);
                Feel.nudge(0, -.16f * landedHard, 0);
                Fx.dust(p.posX, p.posY, p.posZ, Math.min(1.5, v), 1.2 + v);
                if (v > .8f && wears(Charm.BOOTNAIL)) {
                    Wire.toServer("land", null);
                    Offs.off("bootnail", p.posX, p.posY, p.posZ, -1);
                } else if (v > 1.15f && !(move != null && move.falls)) {
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setFloat("harm", (v - 1.15f) * 75);
                    Wire.toServer("fall", tag);
                    Feel.hurt = .8f;
                    Feel.hurtX = Feel.hurtY = 0;
                    Feel.rattle(.7f);
                    Noises.near("hurt", 1, .9f);
                }
            }
        }
        if (p.onGround || p.isInWater()) stepped2 = false;
        grounded = p.onGround;
        fell = p.onGround || p.isInWater() ? 0 : Math.max(0, -p.motionY);
    }

    /** What the keys do to our feet: our own key to creep with, and slower while the hands are busy. */
    private final class Steps extends MovementInputFromOptions {
        /** What the key says, for everybody but the edge. */
        boolean sneaks;

        Steps() {
            super(mc.gameSettings);
        }

        @Override
        public void updatePlayerMoveState() {
            super.updatePlayerMoveState();
            if (sneak && mc.thePlayer.ridingEntity == null) {
                moveForward /= .3f;
                moveStrafe /= .3f;
                sneak = false;
            }
            float k = 1;
            // Everything that asks Minecraft whether we creep, here and on the server, has its answer from this.
            sneak = Keys.sneaks() && dying < 0 && !Reckon.on() && !Pup.riding() && slide < 0;
            if (dying >= 0 || Reckon.on() || Pup.riding()) {
                k = 0;
                jump = false;
            } else if (guard && weapon().family.melee()) k = weapon().is("gatekeeper") ? .78f : .55f;
            else if (drawing) k = weapon().is("longwait") ? 0 : weapon().is("kitestring") ? .75f : weapon().is("dowser") ? .65f : weapon().family == Family.GREAT ? .5f : weapon().family == Family.STAFF ? .5f : .6f;
            else if (move != null && weapon().is("patience") && t < move.open) k = t < move.strike ? .45f : 0;
            else if (move != null && (weapon().is("miller") || weapon().is("floe") || weapon().is("heron") || weapon().is("candlewright")) && t < move.open) k = weapon().is("miller") ? .4f : .92f;
            else if (move != null && t < move.spent + .05f) k = move.family == Family.GREAT ? .55f : move.family == Family.KNIVES ? .92f : .78f;
            else if (drink >= 0 && !drunk) k = .7f;
            else if (Spells.busy()) k = .8f;
            // Whoever strikes at a run is slowed by it and does not stand still at once.
            if (move != null && !drawing && !guard) k += (1 - k) * run * .8f;
            if (moveForward < 0) k *= .82f;
            if (sneak) k = Math.min(k, .42f);
            moveForward *= k;
            moveStrafe *= k;
            // Minecraft holds back whoever sneaks at every edge, and this country goes down a block at a time. Only a real drop is an edge.
            sneaks = sneak;
            if (sneak && easy(mc.thePlayer)) sneak = false;
        }

        /** Whether it is no more than a step down, whichever way we are going. */
        private boolean easy(EntityPlayerSP p) {
            if (!p.onGround) return false;
            double yaw = Math.toRadians(p.rotationYaw), x = -Math.sin(yaw) * moveForward + Math.cos(yaw) * moveStrafe, z = Math.cos(yaw) * moveForward + Math.sin(yaw) * moveStrafe;
            x = Math.signum(x) * .75;
            z = Math.signum(z) * .75;
            return step(p, x, 0) && step(p, 0, z) && step(p, x, z);
        }

        private boolean step(EntityPlayerSP p, double x, double z) {
            double g = Fx.ground(p.posX + x, p.posY + 1.2, p.posZ + z, 4);
            return !Double.isNaN(g) && g > p.posY - 1.3;
        }
    }
}
