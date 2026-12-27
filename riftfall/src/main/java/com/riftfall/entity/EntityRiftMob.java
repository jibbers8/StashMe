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
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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
    public static final int F_WINDUP = 1, F_FROZEN = 2, F_BURNING = 4, F_CHILLED = 8, F_HEXED = 16, F_BLEEDING = 32, F_SHIELD = 64, F_WARDED = 128;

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

    // Status effects
    public int burnStacks, burnTicks, chillStacks, chillTicks, frozenTicks, stunTicks, bleedTicks, bleedStacks, hexTicks;
    public RunPlayer burnOwner, bleedOwner;
    /** Earliest tick each player may land another weapon hit, which is how attack speed works here. */
    public final Map<UUID, Integer> nextHit = new HashMap<UUID, Integer>();

    public EntityRiftMob(World w) {
        super(w);
        isImmuneToFire = true;
        experienceValue = 0;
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
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(kind.cost >= 4 || kind.boss() || kind == MobKind.ANCHOR ? 1 : kind.cost >= 2.5f ? .5 : 0);
        setHealth(getMaxHealth());
        if (getNavigator() instanceof PathNavigateGround) ((PathNavigateGround) getNavigator()).setAvoidsWater(true);
        brain = createBrain();
        equip();
    }

    protected MobBrain createBrain() {
        return new MobBrain(this);
    }

    private void equip() {
        switch (kind) {
            case BONE_ARCHER: setCurrentItemOrArmor(0, new ItemStack(Items.bow)); break;
            case NULL_SEER: setCurrentItemOrArmor(0, new ItemStack(Items.ender_eye)); break;
            case GRAVEKNIGHT:
                setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
                setCurrentItemOrArmor(4, new ItemStack(Items.iron_helmet));
                setCurrentItemOrArmor(3, new ItemStack(Items.chainmail_chestplate));
                break;
            case ASHEN_GUARD:
                setCurrentItemOrArmor(0, new ItemStack(Items.golden_sword));
                setCurrentItemOrArmor(3, new ItemStack(Items.golden_chestplate));
                break;
            case DREADNOUGHT:
                setCurrentItemOrArmor(0, new ItemStack(Items.diamond_axe));
                setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
                setCurrentItemOrArmor(3, new ItemStack(Items.diamond_chestplate));
                break;
            default:
        }
    }

    /** Turns this into an elite carrying the given traits. */
    public void empower(Set<EliteTrait> t) {
        traits.addAll(t);
        sizeMul = 1.2f;
        applySize();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(getMaxHealth() * (t.size() > 1 ? 3.2 : 2.3));
        setHealth(getMaxHealth());
        damage *= traits.contains(EliteTrait.BRUTAL) ? 1.6f : 1.2f;
        if (traits.contains(EliteTrait.SWIFT)) speedMul *= 1.35;
        if (traits.contains(EliteTrait.SHIELDED)) shield = getMaxHealth() * .35f;
    }

    public boolean elite() {
        return !traits.isEmpty();
    }

    private void applySize() {
        setSize(kind.width * kind.scale * sizeMul, kind.height * kind.scale * sizeMul);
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
        if (isDead || getHealth() <= 0 || amount <= 0) return 0;
        if (wardTicks > 0) amount *= .4f;
        if (shield > 0) {
            float s = Math.min(shield, amount);
            shield -= s;
            amount -= s;
            if (shield <= 0) worldObj.playSoundAtEntity(this, "dig.glass", 1f, .8f);
            if (amount <= 0) return 0;
        }
        amount = Math.min(amount, getHealth());
        setHealth(getHealth() - amount);
        worldObj.setEntityState(this, (byte) 2);
        if (getHealth() <= 0) onDeath(by == null ? DamageSource.magic : DamageSource.causePlayerDamage(by));
        return amount;
    }

    @Override
    public void onDeath(DamageSource src) {
        boolean first = !dead;
        super.onDeath(src);
        if (first && !worldObj.isRemote && run != null) Combat.onKill(run, this, src.getEntity());
    }

    // ---- ticking

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        updateArmSwingProgress();
        if (worldObj.isRemote) {
            clientEffects();
            return;
        }
        if (fight == null || run == null || run.ended()) {
            setDead();
            return;
        }
        if (getHealth() <= 0) return;
        tickStatus();
        if (wardTicks > 0) wardTicks--;
        if (traits.contains(EliteTrait.MOLTEN) && ticksExisted % 24 == 0 && onGround) run.fireZone(null, posX, posZ, 1.4, 60, damage * .35f);
        if (traits.contains(EliteTrait.FRIGID) && ticksExisted % 20 == 0)
            for (RunPlayer p : run.fighters())
                if (p.entity().getDistanceToEntity(this) < 5) p.entity().addPotionEffect(new PotionEffect(2, 30, 1, true, false));
        if (traits.contains(EliteTrait.PHASING) && ticksExisted % 110 == 0 && !kind.boss()) {
            RunPlayer t = run.nearest(posX, posZ, 40);
            if (t != null) blinkNear(t.entity().posX, t.entity().posZ, 4);
        }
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
    }

    @Override
    protected void updateAITasks() {
        if (brain == null || fight == null) return;
        double chill = chillStacks > 0 ? 1 - .1 * Math.min(5, chillStacks) : 1;
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(kind.speed * speedMul * chill);
        if (frozenTicks > 0 || stunTicks > 0) {
            getNavigator().clearPathEntity();
            motionX = motionZ = 0;
            return;
        }
        brain.tick();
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
            worldObj.playSoundAtEntity(this, "mob.endermen.portal", .7f, 1f);
            return;
        }
    }

    // ---- client-visible flags

    public boolean flag(int f) {
        return (dataWatcher.getWatchableObjectInt(DW_FLAGS) & f) != 0;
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
        dataWatcher.updateObject(DW_FLAGS, f);
    }

    private void clientEffects() {
        if (flag(F_HEXED) && rand.nextInt(3) == 0)
            worldObj.spawnParticle(EnumParticleTypes.SPELL_WITCH, posX + (rand.nextDouble() - .5) * width, posY + height + .2, posZ + (rand.nextDouble() - .5) * width, 0, 0, 0);
        if (flag(F_FROZEN) && rand.nextInt(2) == 0)
            worldObj.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, posX + (rand.nextDouble() - .5) * width * 1.4, posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - .5) * width * 1.4, 0, 0, 0);
        if (kind == MobKind.ANCHOR && rand.nextInt(6) == 0)
            worldObj.spawnParticle(EnumParticleTypes.NOTE, posX + (rand.nextDouble() - .5), posY + 1.8, posZ + (rand.nextDouble() - .5), rand.nextDouble() * .15 + .3, 0, 0);
    }

    // ---- entity plumbing

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeByte(kind.ordinal());
        b.writeFloat(sizeMul);
        b.writeBoolean(champion);
        b.writeByte(traits.size());
        for (EliteTrait t : traits) b.writeByte(t.ordinal());
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        kind = MobKind.values()[b.readByte()];
        sizeMul = b.readFloat();
        champion = b.readBoolean();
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
        return super.isMovementBlocked() || !worldObj.isRemote && (frozenTicks > 0 || stunTicks > 0 || kind == MobKind.ANCHOR);
    }

    @Override
    public void fall(float distance, float mul) {}

    @Override
    public boolean canBePushed() {
        return kind != MobKind.ANCHOR && !kind.boss();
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
        return super.getSoundPitch() * MathHelper.clamp_float(1.25f - .2f * kind.scale * sizeMul, .5f, 1.6f);
    }

    @Override
    protected String getLivingSound() {
        return voice("say", "mob.zombie.say");
    }

    @Override
    protected String getHurtSound() {
        return voice("hurt", "mob.zombie.hurt");
    }

    @Override
    protected String getDeathSound() {
        return voice("death", "mob.zombie.death");
    }

    private String voice(String what, String fallback) {
        boolean say = what.equals("say");
        switch (kind.look) {
            case SKELETON:
            case GRAVEWARDEN: return "mob.skeleton." + what;
            case CREEPER: return say ? null : "mob.creeper." + (what.equals("hurt") ? "say" : what);
            case SPIDER: return what.equals("death") ? "mob.spider.death" : "mob.spider.say";
            case BLAZE: return say ? "mob.blaze.breathe" : what.equals("hurt") ? "mob.blaze.hit" : "mob.blaze.death";
            case GOLEM:
            case FORGEMASTER: return say ? null : "mob.irongolem." + (what.equals("hurt") ? "hit" : "death");
            case ENDERMAN: return what.equals("say") ? "mob.endermen.idle" : "mob.endermen." + (what.equals("hurt") ? "hit" : "death");
            case ENDERMITE:
            case SILVERFISH: return "mob.silverfish." + (what.equals("death") ? "kill" : what.equals("hurt") ? "hit" : "say");
            case SOVEREIGN: return what.equals("say") ? "mob.wither.idle" : "mob.wither." + what;
            case ANCHOR: return say ? null : "dig.glass";
            case WITCH: return say ? "mob.villager.idle" : "mob.villager." + (what.equals("hurt") ? "hit" : "death");
            default: return fallback;
        }
    }
}
