package com.riftfall.entity;

import com.riftfall.run.Combat;
import com.riftfall.run.Fight;
import com.riftfall.run.Run;
import com.riftfall.run.RunPlayer;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Any enemy in the Rift. Belongs to a {@link Fight}; one that has lost its fight removes itself. */
public class EntityRiftMob extends EntityCreature implements IMob, IEntityAdditionalSpawnData {
    private static final int DW_FLAGS = 20;
    public static final int F_WINDUP = 1, F_FROZEN = 2, F_BURNING = 4, F_CHILLED = 8, F_HEXED = 16, F_BLEEDING = 32, F_SHIELD = 64, F_WARDED = 128,
            F_STUNNED = 256, F_RUSH = 512, F_DOWN = 1024, F_ALOFT = 2048, F_HOLLOW = 1 << 24;
    /** Four bits say which attack is winding up, eight say how many ticks it takes. */
    private static final int MOVE_SHIFT = 12, TICKS_SHIFT = 16;
    /** Everything has its own way of dying, and this long to do it. */
    public static final int DEATH_TICKS = 34;

    public MobKind kind = MobKind.HUSK;
    public final Set<EliteTrait> traits = EnumSet.noneOf(EliteTrait.class);
    public float sizeMul = 1f;

    // Server state
    public Run run;
    public Fight fight;
    public float damage;
    public double speedMul = 1;
    public MobBrain brain;
    public float shield;
    public int wardTicks;
    public boolean champion;
    public boolean noSplit;
    /** The other one of Your Replacement: worth nothing, and gone at a touch. */
    public boolean hollow;
    /** Kept by the fight: ticks since anybody was near it or hit it, ticks since anybody hit it, and what it had left then. */
    public int apart, unhurt;
    public float lastLeft;
    /** Ticks left of the entrance. Kept on both sides. */
    public int arriving;
    /** Ticks left of being spurred on by a loudspeaker. */
    public int urged;
    /** Set while an ultimate lands, which is the one thing a boss cannot brace for. */
    public boolean unbraced;
    /** Ticks since it last stepped through, and until it comes out where the smoke is. */
    private int sinceStep, stepping;
    private double stepX, stepZ;

    // Status effects
    public int burnStacks, burnTicks, chillStacks, chillTicks, frozenTicks, stunTicks, bleedTicks, bleedStacks, hexTicks;
    public RunPlayer burnOwner, bleedOwner;
    /** Earliest tick each player may land another weapon hit, which is how attack speed works here. */
    public final Map<UUID, Integer> nextHit = new HashMap<UUID, Integer>();

    public EntityRiftMob(World w) {
        super(w);
        isImmuneToFire = true;
        experienceValue = 0;
        // These rooms are all stairs, and the wide ones catch on the corner of the next step.
        stepHeight = 1;
        enablePersistence();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_FLAGS, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48);
    }

    public void setup(Run run, Fight fight, MobKind kind, float healthMul, float damageMul, double speedMul) {
        this.run = run;
        this.fight = fight;
        this.kind = kind;
        this.damage = kind.damage * damageMul;
        this.speedMul = speedMul;
        applySize();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(kind.health * healthMul);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(kind.speed);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(kind.cost >= 4 || kind.boss() || kind == MobKind.ANCHOR || kind == MobKind.DUMMY || kind.hangs() ? 1 : kind.cost >= 2.5f ? .5 : 0);
        setHealth(getMaxHealth());
        if (getNavigator() instanceof PathNavigateGround) ((PathNavigateGround) getNavigator()).setAvoidsWater(true);
        brain = createBrain();
    }

    protected MobBrain createBrain() {
        return new MobBrain(this);
    }

    /** Turns this into an elite carrying the given traits. */
    public void empower(Set<EliteTrait> t) {
        traits.addAll(t);
        sizeMul = 1.2f;
        applySize();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(getMaxHealth() * (t.size() > 1 ? 3.2 : 2.3));
        setHealth(getMaxHealth());
        damage *= traits.contains(EliteTrait.BRUTAL) ? 1.4f : 1.15f;
        if (traits.contains(EliteTrait.SWIFT)) speedMul *= 1.35;
        if (traits.contains(EliteTrait.SHIELDED)) shield = getMaxHealth() * .35f;
    }

    /** The one a room is about has to outlast its company. */
    public void lead(double health) {
        champion = true;
        shield *= health;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(getMaxHealth() * health);
        setHealth(getMaxHealth());
    }

    public boolean elite() {
        return !traits.isEmpty();
    }

    private void applySize() {
        setSize(kind.width * sizeMul, kind.height * sizeMul);
    }

    public void resize(float mul) {
        sizeMul = mul;
        applySize();
    }

    @Override
    protected PathNavigate getNewNavigator(World w) {
        return new RiftNavigator(this, w);
    }

    /** The game lets a walker cross water at a tenth of its pace. One that has fallen in should still be coming. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && (isInWater() || isInLava())) moveFlying(strafe, forward, .1f);
        super.moveEntityWithHeading(strafe, forward);
    }

    /**
     * Shoulders that fill a whole block catch on every corner between two stairs, so for walking the widest of the narrow ones
     * draw them in. What can be hit stays the size it looks.
     */
    @Override
    public void moveEntity(double x, double y, double z) {
        double in = width < 1 ? Math.max(0, (width - .78) / 2) : 0;
        if (in == 0) {
            super.moveEntity(x, y, z);
            return;
        }
        setEntityBoundingBox(getEntityBoundingBox().expand(-in, 0, -in));
        super.moveEntity(x, y, z);
        setEntityBoundingBox(getEntityBoundingBox().expand(in, 0, in));
    }

    // ---- damage

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (worldObj.isRemote || isDead || getHealth() <= 0) return false;
        if (src == DamageSource.outOfWorld) {
            setDead();
            return false;
        }
        Entity e = src.getEntity();
        // Vanilla melee is the only outside damage that counts. Everything else goes through Combat directly.
        if (run == null || !(e instanceof EntityPlayerMP) || src.getSourceOfDamage() != e) return false;
        RunPlayer rp = run.player(e.getUniqueID());
        return rp != null && Combat.melee(run, rp, this, amount);
    }


    /** Removes health without invulnerability frames. Shields and wards apply first. Returns the health lost. */
    public float hurtDirect(EntityPlayerMP by, float amount) {
        return hurtDirect(by, amount, false);
    }

    /** One that is quiet wears it down without making it start: a fire that has been burning for a while is no news. */
    public float hurtDirect(EntityPlayerMP by, float amount, boolean quiet) {
        if (isDead || getHealth() <= 0 || amount <= 0) return 0;
        if (brain != null && brain.untouchable()) return 0;
        if (wardTicks > 0) amount *= .4f;
        // Still on its way in. It can be hit, but not done with before it has been seen.
        if (arriving > 0 && !kind.boss()) amount *= .5f;
        if (brain != null) amount *= brain.guard(by);
        if (shield > 0) {
            float s = Math.min(shield, amount);
            shield -= s;
            amount -= s;
            if (shield <= 0) com.riftfall.run.Cue.SHELL.on(this);
            if (amount <= 0) return 0;
        }
        amount = Math.min(brain == null ? amount : brain.bear(amount), getHealth());
        setHealth(getHealth() - amount);
        if (quiet) worldObj.setEntityState(this, burnTicks > 0 ? SMOULDER : BLEED);
        else worldObj.setEntityState(this, (byte) 2);
        if (getHealth() > 0 && !quiet && ticksExisted - spoke >= (kind.boss() ? 25 : 8) && run != null && run.voice(2)) {
            spoke = ticksExisted;
            worldObj.playSoundAtEntity(this, MobFx.voice(kind, MobFx.HURT), kind.boss() ? 1.6f : .7f, pitchOf());
        }
        if (getHealth() <= 0) onDeath(by == null ? DamageSource.magic : DamageSource.causePlayerDamage(by));
        return amount;
    }

    @Override
    public void onDeath(DamageSource src) {
        boolean first = !dead;
        super.onDeath(src);
        if (!first || worldObj.isRemote || run == null) return;
        if (brain != null) brain.fell();
        // A boss goes in its own time, and has more to say than this.
        if (!kind.boss() && run.voice(4)) worldObj.playSoundAtEntity(this, MobFx.voice(kind, MobFx.DEATH), 1.2f, pitchOf());
        if (!hollow) Combat.onKill(run, this, src.getEntity());
    }

    /** Big ones are lower, and no two are quite the same. */
    private float pitchOf() {
        return (sizeMul > 1.1f ? .85f : sizeMul < .9f ? 1.25f : 1) * (.93f + rand.nextFloat() * .14f);
    }

    /** What is told of it besides the usual: that it is burning or bleeding, and that everything is to stop for a moment as it goes. */
    private static final byte SMOULDER = 40, BLEED = 41, HOLD = 42;
    private int spoke = -99, hold;
    /** Client only: what is eating it, how much longer that shows, and for how long it has been dead. */
    public int soreColor, sore, gone;

    /** The one that ends the room stays on its feet a moment longer, so that it can be seen to have been hit. */
    public void hold(int ticks) {
        hold = ticks;
        worldObj.setEntityState(this, (byte) (HOLD + Math.min(15, ticks)));
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == SMOULDER || id == BLEED) {
            soreColor = id == SMOULDER ? 0xF0A030 : 0xD03A3A;
            sore = 4;
        } else if (id > HOLD && id <= HOLD + 15) hold = id - HOLD;
        else super.handleStatusUpdate(id);
    }

    @Override
    protected void onDeathUpdate() {
        gone++;
        if (hold > 0) {
            hold--;
            return;
        }
        deathTime++;
        motionX *= .8;
        motionZ *= .8;
        if (worldObj.isRemote) MobFx.dying(this, rand);
        else if (deathTime >= deathTicks()) setDead();
    }

    public int deathTicks() {
        return DEATH_TICKS;
    }

    /** What is falling apart should not stop a sword meant for the one behind it. */
    @Override
    public boolean canBeCollidedWith() {
        return !isDead && getHealth() > 0 && !flag(F_ALOFT);
    }

    // ---- ticking

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (arriving > 0) arriving--;
        updateArmSwingProgress();
        if (worldObj.isRemote) {
            if (sore > 0) sore--;
            clientEffects();
            if (getHealth() > 0) MobFx.living(this, rand);
            return;
        }
        if (fight == null || run == null || run.ended()) {
            setDead();
            return;
        }
        if (getHealth() <= 0) return;
        tickStatus();
        if (wardTicks > 0) wardTicks--;
        if (urged > 0) urged--;
        if (traits.contains(EliteTrait.MOLTEN) && ticksExisted % 24 == 0 && arriving <= 0) run.fireZone(null, posX, posZ, 1.4, 60, damage * .35f);
        if (traits.contains(EliteTrait.FRIGID) && ticksExisted % 20 == 0)
            for (RunPlayer p : run.fighters())
                if (p.entity().getDistanceToEntity(this) < 5) p.entity().addPotionEffect(new PotionEffect(2, 30, 1, true, false));
        if (traits.contains(EliteTrait.PHASING) && !kind.boss()) step();
        fight.contain(this);
        updateFlags();
    }

    private void tickStatus() {
        WorldServer w = (WorldServer) worldObj;
        if (burnTicks > 0) {
            burnTicks--;
            if (burnTicks % 10 == 0) {
                w.spawnParticle(EnumParticleTypes.FLAME, posX, posY + height * .6, posZ, 3 + burnStacks, width * .4, height * .3, width * .4, .01);
                Combat.burnTick(run, this);
            }
            if (burnTicks == 0) burnStacks = 0;
        }
        if (isDead || getHealth() <= 0) return;
        if (bleedTicks > 0) {
            bleedTicks--;
            if (bleedTicks % 15 == 0) {
                w.spawnParticle(EnumParticleTypes.REDSTONE, posX, posY + height * .6, posZ, 6, width * .4, height * .3, width * .4, 0);
                Combat.bleedTick(run, this);
            }
            if (bleedTicks == 0) bleedStacks = 0;
        }
        if (chillTicks > 0 && --chillTicks == 0) chillStacks = 0;
        if (frozenTicks > 0) frozenTicks--;
        if (stunTicks > 0) stunTicks--;
        if (hexTicks > 0) hexTicks--;
        // Something that cannot move is never asked what it wants to do, see isMovementBlocked. But whatever it was at is off, and a loudspeaker still wants to.
        if (brain == null || fight == null) return;
        if (frozenTicks > 0 || stunTicks > 0) brain.interrupted();
        else if (kind == MobKind.ANCHOR && arriving <= 0) brain.tick();
    }

    @Override
    protected void updateAITasks() {
        if (brain == null || fight == null) return;
        double chill = chillStacks > 0 ? 1 - .1 * Math.min(5, chillStacks) : 1;
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(kind.speed * speedMul * chill * (urged > 0 ? 1.15 : 1));
        if (frozenTicks > 0 || stunTicks > 0) {
            getNavigator().clearPathEntity();
            motionX = motionZ = 0;
            return;
        }
        if (arriving > 0 || stepping > 0) {
            getNavigator().clearPathEntity();
            motionX = motionZ = 0;
            return;
        }
        brain.tick();
        // On its way somewhere and going nowhere: take the corners square for a while, and hop over whatever has caught it.
        if (!isCollidedHorizontally || getNavigator().noPath()) snagged = 0;
        else {
            if (++snagged == 4) ((RiftNavigator) getNavigator()).careful();
            if (snagged % 8 == 0 && onGround) getJumpHelper().setJumping();
        }
    }

    /** Drifting: smoke shows where it is about to be, and it comes out of that already swinging. Never in the middle of something else. */
    private void step() {
        if (stepping > 0) {
            if (frozenTicks > 0 || stunTicks > 0) stepping = 0;
            else if (--stepping == 0) {
                setPositionAndUpdate(stepX, fight.floorY(stepX, stepZ), stepZ);
                worldObj.playSoundAtEntity(this, "riftfall:mob.gust", .7f, 1.5f);
                brain.goAtOnce();
            } else if (stepping % 3 == 0)
                ((WorldServer) worldObj).spawnParticle(EnumParticleTypes.SMOKE_LARGE, stepX, fight.floorY(stepX, stepZ) + height / 2, stepZ, 8, .3, height / 3, .3, .01);
            return;
        }
        if (arriving > 0 || ++sinceStep < 110 || !brain.idle()) return;
        RunPlayer t = run.nearest(posX, posZ, 40);
        if (t == null) return;
        for (int i = 0; i < 12; i++) {
            double a = rand.nextDouble() * Math.PI * 2;
            stepX = t.entity().posX + Math.cos(a) * 4;
            stepZ = t.entity().posZ + Math.sin(a) * 4;
            if (!fight.standable(stepX, stepZ)) continue;
            sinceStep = 0;
            stepping = 11;
            return;
        }
    }

    private int snagged;

    /** A plain jump falls just short from a bench to the side of a stair, so one that is caught puts more into it. */
    @Override
    protected float getJumpUpwardsMotion() {
        return snagged > 8 ? .5f : super.getJumpUpwardsMotion();
    }

    public boolean chilled() {
        return chillStacks > 0 || frozenTicks > 0;
    }

    public void blinkNear(double x, double z, double dist) {
        for (int i = 0; i < 12; i++) {
            double a = rand.nextDouble() * Math.PI * 2;
            double nx = x + Math.cos(a) * dist, nz = z + Math.sin(a) * dist;
            if (!fight.standable(nx, nz)) continue;
            WorldServer w = (WorldServer) worldObj;
            w.spawnParticle(EnumParticleTypes.SMOKE_LARGE, posX, posY + height / 2, posZ, 14, .3, height / 3, .3, .02);
            setPositionAndUpdate(nx, fight.floorY(nx, nz), nz);
            w.spawnParticle(EnumParticleTypes.SMOKE_LARGE, nx, posY + height / 2, nz, 14, .3, height / 3, .3, .02);
            worldObj.playSoundAtEntity(this, "riftfall:mob.gust", .7f, 1.5f);
            return;
        }
    }

    // ---- client-visible flags

    public boolean flag(int f) {
        return (dataWatcher.getWatchableObjectInt(DW_FLAGS) & f) != 0;
    }

    /** Which attack is under way or was last made. Numbers are private to each enemy, see {@link MobBrain}. */
    public int move() {
        return dataWatcher.getWatchableObjectInt(DW_FLAGS) >> MOVE_SHIFT & 15;
    }

    public int windupTicks() {
        return Math.max(1, dataWatcher.getWatchableObjectInt(DW_FLAGS) >> TICKS_SHIFT & 255);
    }

    /** Whether what it had begun will come to nothing, as far as this side can tell. Agrees with {@link MobBrain#interrupted}. */
    public boolean brokenOff() {
        if (getHealth() <= 0) return true;
        if (kind.boss()) return false;
        return flag(F_FROZEN) || flag(F_STUNNED) && (kind.cost < 2.5f || !flag(F_WINDUP | F_RUSH));
    }

    private void updateFlags() {
        int f = 0;
        if (brain != null && brain.windup > 0) f |= F_WINDUP;
        if (frozenTicks > 0) f |= F_FROZEN;
        if (burnTicks > 0) f |= F_BURNING;
        if (chillStacks > 0) f |= F_CHILLED;
        if (hexTicks > 0) f |= F_HEXED;
        if (bleedTicks > 0) f |= F_BLEEDING;
        if (shield > 0) f |= F_SHIELD;
        if (wardTicks > 0) f |= F_WARDED;
        if (stunTicks > 0) f |= F_STUNNED;
        if (hollow) f |= F_HOLLOW;
        if (brain != null) {
            if (brain.rushing()) f |= F_RUSH;
            if (brain.down > 0) f |= F_DOWN;
            if (brain.aloft) f |= F_ALOFT;
            f |= (brain.move & 15) << MOVE_SHIFT | Math.min(255, brain.windupTotal) << TICKS_SHIFT;
        }
        dataWatcher.updateObject(DW_FLAGS, f);
    }

    private void clientEffects() {
        if (flag(F_HEXED) && rand.nextInt(3) == 0)
            worldObj.spawnParticle(EnumParticleTypes.SPELL_MOB_AMBIENT, posX + (rand.nextDouble() - .5) * width, posY + height + .2, posZ + (rand.nextDouble() - .5) * width, .54, .48, .69);
        if (flag(F_FROZEN) && rand.nextInt(2) == 0)
            worldObj.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, posX + (rand.nextDouble() - .5) * width * 1.4, posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - .5) * width * 1.4, 0, 0, 0);
    }

    // ---- entity plumbing

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeByte(kind.ordinal());
        b.writeFloat(sizeMul);
        b.writeBoolean(champion);
        b.writeByte(arriving);
        b.writeByte(traits.size());
        for (EliteTrait t : traits) b.writeByte(t.ordinal());
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        kind = MobKind.values()[b.readByte()];
        sizeMul = b.readFloat();
        champion = b.readBoolean();
        arriving = b.readByte();
        int n = b.readByte();
        for (int i = 0; i < n; i++) traits.add(EliteTrait.values()[b.readByte()]);
        applySize();
    }

    public String displayName() {
        StringBuilder s = new StringBuilder();
        for (EliteTrait t : traits) s.append(t.label).append(' ');
        return s.append(kind.label).toString();
    }

    @Override
    public String getName() {
        return displayName();
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected boolean isMovementBlocked() {
        return super.isMovementBlocked() || !worldObj.isRemote && (frozenTicks > 0 || stunTicks > 0 || arriving > 0 || kind == MobKind.ANCHOR);
    }

    @Override
    public void fall(float distance, float mul) {}

    @Override
    public boolean canBePushed() {
        return kind != MobKind.ANCHOR && !kind.boss() && getHealth() > 0;
    }

    @Override
    protected boolean canDropLoot() {
        return false;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect e) {
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    public float getEyeHeight() {
        return height * .85f;
    }

    @Override
    protected float getSoundPitch() {
        return super.getSoundPitch() * MathHelper.clamp_float(1.25f - .2f * sizeMul, .5f, 1.6f);
    }

    @Override
    protected String getLivingSound() {
        // An announcement is heard once, when the words begin.
        return arriving > 0 || kind == MobKind.ANCHOR && Tannoy.talking(this) ? null : MobFx.voice(kind, MobFx.SAY);
    }

    @Override
    protected String getHurtSound() {
        return MobFx.voice(kind, MobFx.HURT);
    }

    @Override
    protected String getDeathSound() {
        return MobFx.voice(kind, MobFx.DEATH);
    }

    @Override
    protected void playStepSound(net.minecraft.util.BlockPos pos, net.minecraft.block.Block block) {
        String s = MobFx.voice(kind, MobFx.STEP);
        if (s != null) playSound(s, kind.cost >= 4 ? .5f : .18f, (kind.cost >= 2.5f ? .6f : 1) * (.9f + rand.nextFloat() * .2f));
    }
}
