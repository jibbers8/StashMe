package com.riftfall.entity;

import net.minecraft.world.World;

/** What waits at the end of a floor. Tracked from further off, bigger than anything that has to fit through a door, and slower to go. */
public class EntityRiftBoss extends EntityRiftMob {
    /** Which half of the fight it is in. The body looks different in the second. */
    private static final int DW_PHASE = 21;
    public static final int DEATH = 116;
    private static final float[] CHEF = {3.3f, 6.6f}, QUEEN = {3.4f, 5.6f}, CARETAKER = {3.5f, 8.2f}, OTHER = {3.3f, 6}, SWAN = {3.6f, 6.4f}, MATRON = {3.4f, 7.2f};
    private static final float[] SETTEE = {4.4f, 7.4f};
    private static final float[] CAR = {4.8f, 7.6f};
    private static final float[] KEEPER = {3.6f, 6.6f}, WORKS = {5, 7.6f};
    /** What can be hit: as much of it as stands up. What walks and finds its way is only as wide as MobKind says. */

    public EntityRiftBoss(World w) {
        super(w);
        ignoreFrustumCheck = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_PHASE, (byte) 1);
    }

    @Override
    protected MobBrain createBrain() {
        return BossBrain.of(this);
    }

    public int phase() {
        return dataWatcher.getWatchableObjectByte(DW_PHASE);
    }

    void phase(int p) {
        dataWatcher.updateObject(DW_PHASE, (byte) p);
    }

    /** From the middle of it to the outside. */
    public double girth() {
        return body()[0] / 2;
    }

    private float[] body() {
        switch (kind) {
            case GRAVEWARDEN: return CHEF;
            case FORGEMASTER: return QUEEN;
            case SOVEREIGN: return CARETAKER;
            case SWAN: return SWAN;
            case MATRON: return MATRON;
            case RESIDENTS: return SETTEE;
            case TRAM: return CAR;
            case GROUNDSKEEPER: return KEEPER;
            case PUMP: return WORKS;
            default: return OTHER;
        }
    }

    /** For whatever keeps time: when the last beat was, how long until the next, and whether that one could be heard. Client only. */
    public int beatAt = -1, tempo = 28;
    public boolean hushed;
    /** Beats since it began what it is doing. */
    public int beats;
    private static final byte BEAT = 64, HUSH = 32, BEGIN = 64 + 16;

    /** Ticks between beats, 16 to 31. Told at once, so that what is seen is on the beat and not near it. */
    void beat(int tempo, boolean hush) {
        worldObj.setEntityState(this, (byte) (BEAT + tempo - 16 + (hush ? HUSH : 0)));
    }

    /** What it does next began on the beat just gone. */
    void begin() {
        worldObj.setEntityState(this, BEGIN);
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id < BEAT) {
            super.handleStatusUpdate(id);
            return;
        }
        if (id == BEGIN) {
            beats = 0;
            return;
        }
        beats++;
        hushed = (id & HUSH) != 0;
        tempo = 16 + (id & 15);
        beatAt = ticksExisted;
    }

    /** What is bolted down only turns its head. */
    @Override
    protected float updateDistance(float yaw, float dist) {
        if (kind != MobKind.PUMP) return super.updateDistance(yaw, dist);
        renderYawOffset = rotationYaw;
        return dist;
    }

    @Override
    protected void setSize(float w, float h) {
        // The game asks for a size once before there is a kind to ask about.
        if (kind == null || !kind.boss()) super.setSize(w, h);
        else super.setSize(body()[0] * sizeMul, body()[1] * sizeMul);
    }

    @Override
    public void moveEntity(double x, double y, double z) {
        double in = Math.max(0, (body()[0] - kind.width) / 2);
        // Asked for in the middle of a tick it is narrow already, see below.
        if (getEntityBoundingBox().maxX - getEntityBoundingBox().minX < kind.width + .1) in = 0;
        setEntityBoundingBox(getEntityBoundingBox().expand(-in, 0, -in));
        super.moveEntity(x, y, z);
        setEntityBoundingBox(getEntityBoundingBox().expand(in, 0, in));
    }

    /** It thinks and walks narrow, or it would never plan a way past a pillar. */
    @Override
    public void onLivingUpdate() {
        if (worldObj.isRemote || brain == null) {
            super.onLivingUpdate();
            return;
        }
        if (arriving > 0 && getHealth() > 0) ((BossBrain) brain).arriving(kind.arrive - arriving);
        float wide = width;
        width = kind.width;
        try {
            super.onLivingUpdate();
        } finally {
            width = wide;
        }
        setPosition(posX, posY, posZ);
    }

    /** It looks out from about where its middle is, not from up among whatever hangs from the ceiling. */
    @Override
    public float getEyeHeight() {
        return 3.4f;
    }

    @Override
    public int deathTicks() {
        return DEATH;
    }

    @Override
    protected void onDeathUpdate() {
        super.onDeathUpdate();
        if (!worldObj.isRemote && !isDead && brain != null) ((BossBrain) brain).dying(deathTime);
    }

    /** Too tall to be heard from its feet. */
    @Override
    protected float getSoundVolume() {
        return 2;
    }
}
